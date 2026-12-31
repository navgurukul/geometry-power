package org.navgurukul.geometry.core.math

/** What the app understood about one line of a learner's own working. */
sealed interface StepVerdict {
    /** True, and closer to the answer. */
    data class Good(val finished: Boolean) : StepVerdict
    /** True, but no simpler than before. Never marked wrong. */
    data object TrueButNoCloser : StepVerdict
    /** Not the same equation any more. [bug] names the wrong rule that gives exactly this line, if one does. */
    data class Broken(val bug: String?, val testValue: Rat?, val leftValue: Rat?, val rightValue: Rat?) : StepVerdict
    data class Unreadable(val message: String) : StepVerdict
}

/**
 * Follows any correct route, not one fixed list of steps. When a line is wrong it replays the well-known wrong rules on
 * the line before it and sees which one lands exactly on what the learner wrote.
 */
object Steps {
    fun check(before: Equation, typed: String, x: String = "x"): StepVerdict {
        val after = try { Equation.parse(typed) } catch (e: ParseError) { return StepVerdict.Unreadable(e.message ?: "") }
            catch (_: ArithmeticException) { return StepVerdict.Unreadable("Those numbers are too big") }
        return check(before, after, x)
    }

    fun check(before: Equation, after: Equation, x: String = "x"): StepVerdict {
        if (before.sameAs(after)) return when {
            solved(after, x) -> StepVerdict.Good(true)
            size(after) < size(before) -> StepVerdict.Good(false)
            else -> StepVerdict.TrueButNoCloser
        }
        val v = (after.solve(x) as? Solutions.Some)?.exact?.firstOrNull()
        val at = v?.let { mapOf(x to it) }
        return StepVerdict.Broken(bug(before, after, x), v, at?.let { before.left.exact(it) }, at?.let { before.right.exact(it) })
    }

    fun solved(e: Equation, x: String) =
        (e.left == Expr.Var(x) && e.right.letters().isEmpty() && simple(e.right)) || (e.right == Expr.Var(x) && e.left.letters().isEmpty() && simple(e.left))

    private fun simple(e: Expr) = e is Expr.Num || (e is Expr.Neg && e.e is Expr.Num) || (e is Expr.Div && e.exact()?.let { r -> e.top.exact()?.isInt == true && !r.isInt } == true)

    /** Counts what is left to deal with, so "closer" has a meaning. */
    fun size(e: Equation): Int { fun go(t: Expr): Int = when (t) {
        is Expr.Num -> 1; is Expr.Var -> 2; is Expr.Neg -> go(t.e); is Expr.Add -> t.terms.sumOf { go(it) } + t.terms.size
        is Expr.Mul -> t.factors.sumOf { go(it) } + 1; is Expr.Div -> go(t.top) + go(t.bottom) + 2
        is Expr.Pow -> go(t.base) + go(t.exp) + 1; is Expr.Root -> go(t.e) + 2; is Expr.Call -> t.args.sumOf { go(it) } + 2 }
        return go(e.left) + go(e.right) + if (e.left.letters().isNotEmpty() && e.right.letters().isNotEmpty()) 2 else 0 }

    /** The wrong rules for linear equations ax + b = cx + d, each as the line it would produce. */
    fun buggyLines(e: Equation, x: String): List<Pair<String, Equation>> {
        val l = e.left.poly()?.coefs(x); val r = e.right.poly()?.coefs(x)
        if (l == null || r == null || l.size > 2 || r.size > 2) return expandBugs(e)
        val a = l.getOrElse(1) { Rat.ZERO }; val b = l.getOrElse(0) { Rat.ZERO }; val c = r.getOrElse(1) { Rat.ZERO }; val d = r.getOrElse(0) { Rat.ZERO }
        fun eq(p: Rat, q: Rat, s: Rat, t: Rat) = Equation((Poly.letter(x) * p + Poly.const(q)).toExpr(), (Poly.letter(x) * s + Poly.const(t)).toExpr(), e.rel)
        val out = mutableListOf<Pair<String, Equation>>()
        if (!b.isZero) { out += "moved-without-changing-sign" to eq(a, Rat.ZERO, c, d + b); out += "changed-one-side-only" to eq(a, Rat.ZERO, c, d) }
        if (!c.isZero) { out += "moved-without-changing-sign" to eq(a + c, b, Rat.ZERO, d); out += "changed-one-side-only" to eq(a, b, Rat.ZERO, d) }
        if (!d.isZero && c.sign != 0) out += "moved-without-changing-sign" to eq(a, b + d, c, Rat.ZERO)
        if (!a.isZero && !a.isOne) {
            if (!b.isZero) { out += "divided-one-term-only" to eq(Rat.ONE, b, c / a, d / a); out += "divided-one-term-only" to eq(Rat.ONE, b / a, c, d) }
            if (b.isZero && c.isZero) {
                out += "subtracted-the-multiplier" to eq(Rat.ONE, Rat.ZERO, Rat.ZERO, d - a)
                if (!d.isZero) out += "divided-the-wrong-way" to eq(Rat.ONE, Rat.ZERO, Rat.ZERO, a / d)
                out += "lost-the-minus" to eq(Rat.ONE, Rat.ZERO, Rat.ZERO, -(d / a))
                out += "multiplied-instead-of-dividing" to eq(Rat.ONE, Rat.ZERO, Rat.ZERO, d * a)
            }
        }
        if (!a.isZero && !b.isZero && c.isZero) out += "joined-unlike-terms" to eq(a + b, Rat.ZERO, Rat.ZERO, d)
        return expandBugs(e) + out
    }

    /** 3(x + 2) read as 3x + 2, and −(x − 2) read as −x − 2. */
    private fun expandBugs(e: Equation): List<Pair<String, Equation>> {
        fun half(t: Expr): Expr = when {
            t is Expr.Mul && t.factors.size == 2 && t.factors[1] is Expr.Add -> (t.factors[1] as Expr.Add).let { s -> Expr.Add(listOf<Expr>(Expr.Mul(listOf(t.factors[0], s.terms[0]))) + s.terms.drop(1)) }
            t is Expr.Add -> Expr.Add(t.terms.map { half(it) })
            t is Expr.Neg && t.e is Expr.Mul -> Expr.Neg(half(t.e))
            else -> t
        }
        fun sign(t: Expr): Expr = when {
            t is Expr.Neg && t.e is Expr.Add -> Expr.Add(listOf<Expr>(Expr.Neg(t.e.terms[0])) + t.e.terms.drop(1))
            t is Expr.Neg && t.e is Expr.Mul && t.e.factors.size == 2 && t.e.factors[1] is Expr.Add ->
                (t.e.factors[1] as Expr.Add).let { s -> Expr.Add(listOf<Expr>(Expr.Neg(Expr.Mul(listOf(t.e.factors[0], s.terms[0])))) + s.terms.drop(1).map { Expr.Mul(listOf(t.e.factors[0], it)) }) }
            t is Expr.Add -> Expr.Add(t.terms.map { sign(it) })
            else -> t
        }
        val h = Equation(half(e.left), half(e.right), e.rel); val s = Equation(sign(e.left), sign(e.right), e.rel)
        return listOfNotNull(("multiplied-first-term-only" to h).takeIf { h != e }, ("minus-reached-first-term-only" to s).takeIf { s != e })
    }

    fun bug(before: Equation, after: Equation, x: String): String? = buggyLines(before, x).firstOrNull { (_, line) -> !line.sameAs(before) && line.sameAs(after) }?.first
}
