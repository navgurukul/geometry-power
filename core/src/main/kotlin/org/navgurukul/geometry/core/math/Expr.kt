package org.navgurukul.geometry.core.math

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** An algebra expression as a tree, so the app can read, draw, evaluate and compare what a learner writes. */
sealed interface Expr {
    data class Num(val v: Rat) : Expr
    data class Var(val name: String) : Expr
    data class Add(val terms: List<Expr>) : Expr
    /** [dot] is true when the multiplication was written with a sign, as in 3 × 4. */
    data class Mul(val factors: List<Expr>, val dot: Boolean = false) : Expr
    data class Neg(val e: Expr) : Expr
    data class Div(val top: Expr, val bottom: Expr) : Expr
    data class Pow(val base: Expr, val exp: Expr) : Expr
    data class Root(val e: Expr, val index: Int = 2) : Expr
    /** abs, log (base in [args] first) or a named function such as f(x). */
    data class Call(val name: String, val args: List<Expr>) : Expr

    companion object {
        fun parse(text: String): Expr = Parser(text).whole()
        fun parseOrNull(text: String): Expr? = try { parse(text) } catch (_: ParseError) { null } catch (_: ArithmeticException) { null }
    }
}

class ParseError(message: String, val at: Int) : Exception(message)

fun num(v: Int): Expr = Expr.Num(v.r)
fun num(v: Rat): Expr = Expr.Num(v)

/** Reads what people type: 3x, 2(x − 1), x², (x+1)/3, sqrt(8), √8, |x − 2|, log(2, 8), −x^2. */
private const val SUPER = "⁰¹²³⁴⁵⁶⁷⁸⁹"

private class Parser(raw: String) {
    private val s = raw.replace("−", "-").replace("–", "-").replace("×", "*").replace("·", "*").replace("÷", "/")
        .replace(Regex("[$SUPER]+")) { m -> "^(" + m.value.map { SUPER.indexOf(it) }.joinToString("") + ")" }
    private var i = 0

    fun whole(): Expr {
        val e = sum()
        skip()
        if (i < s.length) throw ParseError("I can't read '${s[i]}' here", i)
        return e
    }
    private fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }
    private fun peek(): Char { skip(); return if (i < s.length) s[i] else '\u0000' }
    private fun eat(c: Char): Boolean { if (peek() == c) { i++; return true }; return false }
    private fun need(c: Char) { if (!eat(c)) throw ParseError("'$c' is missing", i) }

    private fun sum(): Expr {
        val terms = mutableListOf(term())
        while (true) when {
            eat('+') -> terms += term().let { if (it is Expr.Neg) Expr.Add(listOf(it)) else it } // keeps 5 + (−2) as it was written
            eat('-') -> terms += Expr.Neg(term())
            else -> return if (terms.size == 1) terms[0] else Expr.Add(terms)
        }
    }
    private fun term(): Expr {
        if (eat('-')) return Expr.Neg(term()) // −2x is the opposite of 2x, so nobody has to see (−2)x
        var left = signed()
        while (true) when {
            eat('*') -> left = times(left, signed(), true)
            eat('/') -> left = Expr.Div(left, signed())
            startsFactor() -> left = times(left, power(), false)
            else -> return left
        }
    }
    private fun times(a: Expr, b: Expr, dot: Boolean): Expr =
        if (a is Expr.Mul && a.dot == dot) Expr.Mul(a.factors + b, dot) else Expr.Mul(listOf(a, b), dot)
    private fun startsFactor() = peek().let { it.isLetter() || it == '(' || it == '√' || it.isDigit() }
    private fun signed(): Expr = when {
        eat('-') -> Expr.Neg(signed())
        eat('+') -> signed()
        else -> power()
    }
    private fun power(): Expr {
        val b = atom()
        return if (eat('^')) Expr.Pow(b, if (eat('-')) Expr.Neg(power()) else power()) else b
    }
    private fun atom(): Expr {
        val c = peek()
        return when {
            c.isDigit() || c == '.' -> {
                val from = i
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                Expr.Num(Rat.parse(s.substring(from, i)) ?: throw ParseError("That number is not clear", from))
            }
            c == '(' -> { i++; val e = sum(); need(')'); e }
            c == '|' -> { i++; val e = sum(); need('|'); Expr.Call("abs", listOf(e)) }
            c == '√' -> { i++; Expr.Root(atom()) }
            c.isLetter() -> {
                for (w in listOf("sqrt", "cbrt", "abs", "log")) if (s.startsWith("$w(", i)) {
                    i += w.length + 1
                    val args = mutableListOf(sum())
                    while (eat(',')) args += sum()
                    need(')')
                    return when (w) {
                        "sqrt" -> Expr.Root(args[0]); "cbrt" -> Expr.Root(args[0], 3)
                        else -> Expr.Call(w, args)
                    }
                }
                i++; Expr.Var(c.toString())
            }
            c == '\u0000' -> throw ParseError("Something is missing at the end", i)
            else -> throw ParseError("I can't read '$c' here", i)
        }
    }
}

/** The value for given letters, or null where it has none (dividing by zero, root of a negative). */
fun Expr.eval(vars: Map<String, Double> = emptyMap()): Double? {
    fun go(e: Expr): Double = when (e) {
        is Expr.Num -> e.v.toDouble()
        is Expr.Var -> vars[e.name] ?: Double.NaN
        is Expr.Add -> e.terms.sumOf { go(it) }
        is Expr.Mul -> e.factors.fold(1.0) { a, f -> a * go(f) }
        is Expr.Neg -> -go(e.e)
        is Expr.Div -> { val b = go(e.bottom); if (b == 0.0) Double.NaN else go(e.top) / b }
        is Expr.Pow -> go(e.base).pow(go(e.exp))
        is Expr.Root -> { val v = go(e.e); if (v < 0 && e.index % 2 == 1) -(-v).pow(1.0 / e.index) else if (v < 0) Double.NaN else v.pow(1.0 / e.index) }
        is Expr.Call -> when (e.name) {
            "abs" -> abs(go(e.args[0]))
            "log" -> if (e.args.size == 2) ln(go(e.args[1])) / ln(go(e.args[0])) else ln(go(e.args[0])) / ln(10.0)
            else -> Double.NaN
        }
    }
    return go(this).takeIf { it.isFinite() }
}

/** Exact value for exact inputs; null if it isn't a fraction or has no value. */
fun Expr.exact(vars: Map<String, Rat> = emptyMap()): Rat? {
    fun go(e: Expr): Rat? = when (e) {
        is Expr.Num -> e.v
        is Expr.Var -> vars[e.name]
        is Expr.Add -> e.terms.fold(Rat.ZERO as Rat?) { a, t -> val v = go(t); if (a == null || v == null) null else a + v }
        is Expr.Mul -> e.factors.fold(Rat.ONE as Rat?) { a, t -> val v = go(t); if (a == null || v == null) null else a * v }
        is Expr.Neg -> go(e.e)?.let { -it }
        is Expr.Div -> { val a = go(e.top); val b = go(e.bottom); if (a == null || b == null || b.isZero) null else a / b }
        is Expr.Pow -> { val a = go(e.base); val b = go(e.exp); if (a == null || b == null || !b.isInt || abs(b.n) > 40 || (a.isZero && b.sign < 0)) null else a.pow(b.n.toInt()) }
        is Expr.Root -> go(e.e)?.let { v -> val p = iroot(v.n, e.index); val q = iroot(v.d, e.index); if (p == null || q == null) null else Rat.of(p, q) }
        is Expr.Call -> if (e.name == "abs") go(e.args[0])?.abs() else null
    }
    return try { go(this) } catch (_: ArithmeticException) { null }
}

private fun iroot(v: Long, k: Int): Long? {
    if (v < 0) return if (k % 2 == 1) iroot(-v, k)?.let { -it } else null
    val g = v.toDouble().pow(1.0 / k).toLong()
    return (g - 1..g + 1).firstOrNull { c -> c >= 0 && (1..k).fold(1L) { a, _ -> a * c } == v }
}

fun Expr.letters(): Set<String> = when (this) {
    is Expr.Num -> emptySet()
    is Expr.Var -> setOf(name)
    is Expr.Add -> terms.flatMap { it.letters() }.toSet()
    is Expr.Mul -> factors.flatMap { it.letters() }.toSet()
    is Expr.Neg -> e.letters()
    is Expr.Div -> top.letters() + bottom.letters()
    is Expr.Pow -> base.letters() + exp.letters()
    is Expr.Root -> e.letters()
    is Expr.Call -> args.flatMap { it.letters() }.toSet()
}

/** As the app shows it in plain text. Drawn maths uses the kit's MathView instead. */
fun Expr.show(): String {
    fun wrap(e: Expr) = if (e is Expr.Add || e is Expr.Neg) "(${e.show()})" else e.show()
    return when (this) {
        is Expr.Num -> v.toString()
        is Expr.Var -> name
        is Expr.Add -> terms.mapIndexed { i, t ->
            when {
                t is Expr.Add -> (if (i == 0) "" else " + ") + "(${t.show()})"
                i == 0 -> t.show()
                t is Expr.Neg -> " − ${wrap(t.e)}"
                t is Expr.Num && t.v.sign < 0 -> " − ${-t.v}"
                else -> " + ${t.show()}"
            }
        }.joinToString("")
        is Expr.Mul -> factors.mapIndexed { i, f ->
            val t = if (f is Expr.Num && f.v.sign < 0 && i > 0) "(${f.show()})" else if (f is Expr.Div && factors.size > 1) "(${f.show()})" else wrap(f)
            val sep = if (i > 0 && (dot || t.first().isDigit())) " × " else ""
            sep + t
        }.joinToString("")
        is Expr.Neg -> "−${if (e is Expr.Add || e is Expr.Neg) "(${e.show()})" else e.show()}"
        is Expr.Div -> {
            fun part(e: Expr) = if (e is Expr.Add || e is Expr.Mul || e is Expr.Neg || e is Expr.Div) "(${e.show()})" else e.show()
            "${part(top)}/${part(bottom)}"
        }
        is Expr.Pow -> {
            val b = if (base is Expr.Num && base.v.sign >= 0 && base.v.isInt || base is Expr.Var) base.show() else "(${base.show()})"
            val e = exp.show()
            if (e.all { it.isDigit() }) b + e.map { SUPER[it - '0'] }.joinToString("") else "$b^${if (exp is Expr.Num || exp is Expr.Var) e else "($e)"}"
        }
        is Expr.Root -> (if (index == 3) "∛" else "√") + if (e is Expr.Num || e is Expr.Var) e.show() else "(${e.show()})"
        is Expr.Call -> if (name == "abs") "|${args[0].show()}|" else "$name(${args.joinToString(", ") { it.show() }})"
    }
}
