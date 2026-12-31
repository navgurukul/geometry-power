package org.navgurukul.geometry.core.math

import kotlin.math.abs
import kotlin.math.sqrt

/** A polynomial in any letters with exact coefficients: the normal form used to compare two expressions. */
class Poly private constructor(val terms: Map<Map<String, Int>, Rat>) {
    operator fun plus(o: Poly): Poly = of((terms.keys + o.terms.keys).associateWith { (terms[it] ?: Rat.ZERO) + (o.terms[it] ?: Rat.ZERO) })
    operator fun unaryMinus() = Poly(terms.mapValues { -it.value })
    operator fun minus(o: Poly) = this + (-o)
    operator fun times(k: Rat) = of(terms.mapValues { it.value * k })
    operator fun times(o: Poly): Poly {
        val out = HashMap<Map<String, Int>, Rat>()
        for ((m, a) in terms) for ((n, b) in o.terms) {
            val k = (m.keys + n.keys).associateWith { (m[it] ?: 0) + (n[it] ?: 0) }
            out[k] = (out[k] ?: Rat.ZERO) + a * b
        }
        return of(out)
    }
    override fun equals(other: Any?) = other is Poly && terms == other.terms
    override fun hashCode() = terms.hashCode()

    val isZero get() = terms.isEmpty()
    val constant get() = terms.keys.all { it.isEmpty() }
    val const get() = terms[emptyMap()] ?: Rat.ZERO
    fun letters() = terms.keys.flatMap { it.keys }.toSet()
    fun degree(x: String) = terms.keys.maxOfOrNull { it[x] ?: 0 } ?: 0
    fun coef(x: String, power: Int): Rat = terms[if (power == 0) emptyMap() else mapOf(x to power)] ?: Rat.ZERO
    /** Coefficients c0, c1, c2… when [x] is the only letter. */
    fun coefs(x: String): List<Rat>? = if ((letters() - x).isNotEmpty()) null else (0..degree(x)).map { coef(x, it) }

    /** Written the usual way: highest power first. */
    fun toExpr(): Expr {
        if (isZero) return num(0)
        val sorted = terms.entries.sortedWith(compareByDescending<Map.Entry<Map<String, Int>, Rat>> { it.key.values.sum() }.thenBy { it.key.keys.sorted().joinToString("") })
        val parts = sorted.map { (m, c) ->
            val vars = m.toSortedMap().map { (x, p) -> if (p == 1) Expr.Var(x) else Expr.Pow(Expr.Var(x), num(p)) }
            val size = c.abs()
            val body: Expr = when {
                vars.isEmpty() -> Expr.Num(size)
                size.isOne -> if (vars.size == 1) vars[0] else Expr.Mul(vars)
                else -> Expr.Mul(listOf<Expr>(Expr.Num(size)) + vars)
            }
            if (c.sign < 0) Expr.Neg(body) else body
        }
        return if (parts.size == 1) parts[0] else Expr.Add(parts)
    }

    companion object {
        fun of(t: Map<Map<String, Int>, Rat>) = Poly(t.filterValues { !it.isZero })
        fun const(r: Rat) = of(mapOf(emptyMap<String, Int>() to r))
        fun letter(x: String) = of(mapOf(mapOf(x to 1) to Rat.ONE))
        val ONE = const(Rat.ONE)
    }
}

/** Null when it isn't a polynomial (a letter under a line, a root of a letter…). */
fun Expr.poly(): Poly? = try { when (this) {
    is Expr.Num -> Poly.const(v)
    is Expr.Var -> Poly.letter(name)
    is Expr.Add -> terms.fold(Poly.const(Rat.ZERO) as Poly?) { a, t -> val p = t.poly(); if (a == null || p == null) null else a + p }
    is Expr.Mul -> factors.fold(Poly.ONE as Poly?) { a, t -> val p = t.poly(); if (a == null || p == null) null else a * p }
    is Expr.Neg -> e.poly()?.let { -it }
    is Expr.Div -> { val a = top.poly(); val b = bottom.poly(); if (a == null || b == null || !b.constant || b.isZero) null else a * (Rat.ONE / b.const) }
    is Expr.Pow -> { val b = base.poly(); val n = exp.exact(); if (b == null || n == null || !n.isInt || n.n !in 0..12) (if (b != null && b.constant) exact()?.let { Poly.const(it) } else null) else (1..n.n.toInt()).fold(Poly.ONE) { a, _ -> a * b } }
    is Expr.Root, is Expr.Call -> exact()?.let { Poly.const(it) }
} } catch (_: ArithmeticException) { null }

/** Do two expressions always have the same value? Exact for polynomials, otherwise tried at many points. */
fun same(a: Expr, b: Expr): Boolean {
    val p = a.poly(); val q = b.poly()
    if (p != null && q != null) return p == q
    val names = (a.letters() + b.letters()).toList()
    var tried = 0
    for (k in 0 until 60) {
        val at = names.mapIndexed { i, x -> x to (((k * 37 + i * 53) % 97) / 9.7 - (if (k % 2 == 0) 0.0 else 4.9)) }.toMap()
        val u = a.eval(at); val v = b.eval(at)
        if (u == null && v == null) continue
        if (u == null || v == null) continue // a value one of them doesn't allow is the topic's business, not a difference here
        if (abs(u - v) > 1e-6 * (1 + abs(u) + abs(v))) return false
        tried++
        if (tried >= 12) return true
    }
    return tried >= 3
}

/** An equation or inequality. [rel] is one of = < > ≤ ≥. */
data class Equation(val left: Expr, val right: Expr, val rel: Char = '=') {
    fun show() = "${left.show()} $rel ${right.show()}"
    fun diff(): Poly? { val a = left.poly(); val b = right.poly(); return if (a == null || b == null) null else a - b }

    /** What is true of [x]: exact where the roots are fractions. */
    fun solve(x: String = "x"): Solutions? {
        if (rel != '=') return null
        val c = diff()?.coefs(x) ?: return null
        return when (c.size) {
            0, 1 -> if (c.isEmpty() || c[0].isZero) Solutions.All else Solutions.None
            2 -> Solutions.Some(listOf(-c[0] / c[1]), listOf((-c[0] / c[1]).toDouble()))
            3 -> {
                val (c0, b, a) = c
                val disc = b * b - 4.r * a * c0
                if (disc.sign < 0) return Solutions.None
                val root = Expr.Root(Expr.Num(disc)).exact()
                if (root != null) {
                    val rs = listOf((-b - root) / (2.r * a), (-b + root) / (2.r * a)).distinct().sorted()
                    Solutions.Some(rs, rs.map { it.toDouble() })
                } else {
                    val s = sqrt(disc.toDouble())
                    Solutions.Some(null, listOf((-b.toDouble() - s) / (2 * a.toDouble()), (-b.toDouble() + s) / (2 * a.toDouble())).sorted())
                }
            }
            else -> null
        }
    }

    /** True when both say the same thing about the letters, e.g. 2x + 4 = 10 and x = 3. */
    fun sameAs(o: Equation): Boolean {
        val p = diff(); val q = o.diff()
        if (p == null || q == null || p.isZero || q.isZero) return p != null && q != null && p.isZero && q.isZero && rel == o.rel
        val key = p.terms.keys.first()
        val k = q.terms[key]?.let { it / p.terms.getValue(key) }
        if (k == null || p * k != q) {
            val x = (p.letters() + q.letters()).singleOrNull() ?: return false
            return rel == '=' && o.rel == '=' && solve(x) != null && solve(x) == o.solve(x)
        }
        return if (rel == '=') o.rel == '=' else o.rel == if (k.sign > 0) rel else flip(rel)
    }

    companion object {
        fun flip(r: Char) = when (r) { '<' -> '>'; '>' -> '<'; '≤' -> '≥'; '≥' -> '≤'; else -> r }
        fun parse(text: String): Equation {
            val t = text.replace("<=", "≤").replace(">=", "≥")
            val at = t.indexOfFirst { it in "=<>≤≥" }
            if (at < 0) throw ParseError("An equation needs an = sign", t.length)
            return Equation(Expr.parse(t.substring(0, at)), Expr.parse(t.substring(at + 1)), t[at])
        }
        fun parseOrNull(text: String) = try { parse(text) } catch (_: ParseError) { null } catch (_: ArithmeticException) { null }
    }
}

sealed interface Solutions {
    data object All : Solutions
    data object None : Solutions
    /** [exact] is null when the roots aren't fractions. */
    data class Some(val exact: List<Rat>?, val approx: List<Double>) : Solutions
}
