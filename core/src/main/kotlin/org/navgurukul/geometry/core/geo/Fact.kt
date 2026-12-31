package org.navgurukul.geometry.core.geo

import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.gcd
import org.navgurukul.geometry.core.math.lcm
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt

private val NAME = Regex("[A-Za-z][0-9′']*")
/** The points in a name: "ABC" is A, B and C; "A1B′" is A1 and B′. */
fun letters(s: String): List<String> = NAME.findAll(s).map { it.value }.toList()
/** "5", "2.5", "5√2", or two decimals when nothing neat fits. */
fun neat(v: Number): String {
    if (v !is Double && v !is Float) return v.toString().replace("-", "−")
    val d = v.toDouble(); if (!d.isFinite()) return v.toString(); val sign = if (d <= -0.005) "−" else ""; val a = abs(d); val h = round(a * 100); val short = sign + BigDecimal(h).movePointLeft(2).stripTrailingZeros().toPlainString()
    if (abs(a * 100 - h) < 1e-6) return short
    val sq = round(a * a); if (sq in 2.0..1e6 && abs(a * a - sq) < 1e-7 * sq) { var out = 1; var n = sq.toInt(); var i = 2; while (i * i <= n) { while (n % (i * i) == 0) { n /= i * i; out *= i }; i++ }; return sign + (if (out > 1) "$out" else "") + "√$n" }
    for (k in 3..12) { val t = round(a * k); if (t > 0 && abs(a * k - t) < 1e-7) return "$sign${t.toInt()}/$k" }
    return short
}
private fun close(v: Double) = round(v * 1e6).toLong()
private fun list(xs: List<String>, and: String = "and") = if (xs.size < 2) xs.joinToString("") else xs.dropLast(1).joinToString(", ") + " $and " + xs.last()

/** A piece of a figure that a fact talks about, so the picture can make it glow. Two ways of naming the same piece are equal. */
sealed class Part {
    abstract val points: List<String>
    abstract val key: String
    abstract fun say(): String
    /** Its length, or its corner in degrees, or its area. */
    abstract fun size(f: Figure): Double
    override fun equals(other: Any?) = other is Part && key == other.key
    override fun hashCode() = key.hashCode()
    override fun toString() = say()
    companion object { /** "AB" is a side and "ABC" a corner with its tip at B. */ fun of(s: String): Part = letters(s).let { when (it.size) { 1 -> Dot(it[0]); 2 -> Side(it[0], it[1]); 3 -> Corner(it[0], it[1], it[2]); else -> Face(it) } } }
}
class Dot(val a: String) : Part() { override val points get() = listOf(a); override val key get() = a; override fun say() = a; override fun size(f: Figure) = 0.0 }
/** AB is BA. */
class Side(val a: String, val b: String) : Part() {
    constructor(ab: String) : this(letters(ab)[0], letters(ab)[1])
    override val points get() = listOf(a, b); override val key = if (a < b) "$a-$b" else "$b-$a"; override fun say() = a + b
    override fun size(f: Figure) = f[a] far f[b]
}
/** The corner at [v]: ∠AVB is ∠BVA, always from 0 to 180. */
class Corner(val a: String, val v: String, val b: String) : Part() {
    constructor(avb: String) : this(letters(avb)[0], letters(avb)[1], letters(avb)[2])
    override val points get() = listOf(a, v, b); override val key = if (a < b) "$a<$v>$b" else "$b<$v>$a"; override fun say() = "∠$a$v$b"
    override fun size(f: Figure) = angle(f[a], f[v], f[b])
}
/** A triangle or any polygon, whichever corner it starts from and whichever way round. */
class Face(override val points: List<String>) : Part() {
    constructor(abc: String) : this(letters(abc))
    override val key = "[" + rounds(points).minBy { it.joinToString(",") }.joinToString(",") + "]"
    override fun say() = (if (points.size == 3) "△" else "") + points.joinToString("")
    override fun size(f: Figure) = area(points.map { f[it] })
    companion object { fun rounds(p: List<String>) = p.indices.flatMap { i -> val r = p.drop(i) + p.take(i); listOf(r, listOf(r[0]) + r.drop(1).reversed()) } }
}
/** The circle with this centre (when it has a name) through these points. */
class Ring(val centre: String?, val through: List<String>) : Part() {
    override val points get() = listOfNotNull(centre) + through; override val key = "(" + centre + ":" + through.sorted().joinToString(",") + ")"
    override fun say() = if (centre != null) "circle with centre $centre" else "circle through " + list(through)
    override fun size(f: Figure) = circle(f)?.let { PI * it.r * it.r } ?: Double.NaN
    fun circle(f: Figure) = if (centre != null) Circle(f[centre], f[centre] far f[through[0]]) else around(f[through[0]], f[through[1]], f[through[2]])
}

/** Something that can be said about a figure. Two ways of writing the same fact are equal: ∠ABC = ∠CBA, AB ∥ CD and DC ∥ BA. [Fact.read] takes them as text. */
sealed class Fact {
    /** The same for every way of writing this fact. */
    abstract val key: String
    /** How far from true, one number for each thing it asks for, all 0 when true: angles in radians, lengths as a share of the longer one. */
    abstract fun offs(f: Figure): DoubleArray
    abstract fun say(): String
    /** The pieces it talks about, to glow. */
    abstract fun parts(): List<Part>
    /** How far from true in this figure. 0.01 is about half a degree, or one part in a hundred of a length. Infinite where it makes no sense, as when two corners lie on each other. */
    open fun off(f: Figure): Double { var m = 0.0; for (o in offs(f)) { if (o.isNaN()) return Double.POSITIVE_INFINITY; m = max(m, abs(o)) }; return m }
    fun holds(f: Figure, slack: Double = 1e-6) = off(f) <= slack
    fun points(): Set<String> = parts().flatMapTo(LinkedHashSet()) { it.points }
    /** For a screen reader: "angle A B C equals 40 degrees". */
    fun spoken(): String { var s = say(); for ((a, b) in SPOKEN) s = s.replace(a, b)
        return Regex("(?:[A-Z][0-9′']*){2,}").replace(s) { letters(it.value).joinToString(" ") }.replace("′", " dash").replace(Regex(" +"), " ").trim() }
    override fun equals(other: Any?) = other is Fact && key == other.key
    override fun hashCode() = key.hashCode()
    override fun toString() = say()

    companion object {
        private val SPOKEN = listOf("∠" to "angle ", "△" to "triangle ", "=" to "equals", "∥" to "is parallel to", "⟂" to "is square on to", "≅" to "is exactly the same as", "~" to "is the same shape as", "°" to " degrees", "√" to " root ", "+" to "plus", "×" to "times", ":" to " to ")
        /** Reads "AB = CD", "∠ABC = ∠DEF", "∠ABC = 40", "AB = 5√2", "AB ∥ CD", "AB ⟂ CD", "A-B-C" (in a row), "M mid AB", "O: A B C" (on a circle; "?: A B C D" with no named centre),
         * "ABC ≅ DEF", "ABC ~ DEF", "∠ABC + ∠CBD = 180", "∠ABC = 180 − ∠CBD", "∠AOB = 2∠ACB", "∠ACB = 1/2∠AOB", "AB/CD = EF/GH", "AB/CD = 1/2", "PA touches O", "ABCD parallelogram", "area ABC = area DEF".
         * Null when it is none of these, or names one point twice where it needs two. */
        fun read(text: String): Fact? = told(text)?.takeIf { f -> (f.parts() + listOfNotNull((f as? Midpoint)?.of)).all { it.points.size == it.points.distinct().size && it.points.all { p -> p[0].isUpperCase() } } && (f !is InRow || f.row.size == f.row.distinct().size) }
        private fun told(text: String): Fact? { val t = text.trim().replace("//", "∥").replace("||", "∥").replace("⊥", "⟂").replace("<", "∠").replace("°", "").replace("△", "")
            fun two(by: String) = t.split(by).takeIf { it.size == 2 }?.let { letters(it[0]) to letters(it[1]) }?.takeIf { it.first.isNotEmpty() && it.second.isNotEmpty() }
            fun lines(by: String) = two(by)?.takeIf { it.first.size == 2 && it.second.size == 2 }?.let { Side(it.first[0], it.first[1]) to Side(it.second[0], it.second[1]) }
            return when {
                "∥" in t -> lines("∥")?.let { Parallel(it.first, it.second) }
                "⟂" in t -> lines("⟂")?.let { SquareOn(it.first, it.second) }
                "≅" in t && "∠" in t -> two("≅")?.takeIf { it.first.size == 3 && it.second.size == 3 && t.count { c -> c == '∠' } == 2 }?.let { (a, b) -> SameAngle(Corner(a[0], a[1], a[2]), Corner(b[0], b[1], b[2])) }
                "≅" in t -> lines("≅")?.let { SameLength(it.first, it.second) } ?: two("≅")?.takeIf { it.first.size == it.second.size && it.first.size > 2 }?.let { Congruent(it.first, it.second) }
                "~" in t -> two("~")?.takeIf { it.first.size == it.second.size && it.first.size > 2 }?.let { Similar(it.first, it.second) }
                " mid " in t -> two(" mid ")?.takeIf { it.first.size == 1 && it.second.size == 2 }?.let { Midpoint(it.first[0], Side(it.second[0], it.second[1])) }
                " touches " in t -> two(" touches ")?.takeIf { it.first.size == 2 && it.second.size == 1 }?.let { Touches(Side(it.first[0], it.first[1]), it.second[0]) }
                t.endsWith(" parallelogram") -> letters(t.removeSuffix("parallelogram")).takeIf { it.size == 4 }?.let { Parallelogram(it) }
                t.startsWith("area ") -> t.split("=").map { it.trim() }.takeIf { it.size == 2 && it[1].startsWith("area ") }?.map { letters(it.removePrefix("area ")) }?.takeIf { it.all { p -> p.size > 2 } }?.let { SameArea(it[0], it[1]) }
                ":" in t && "=" !in t -> t.split(":").let { val c = it[0].trim(); val on = letters(it[1]); if (it.size == 2 && on.size >= (if (c == "?") 3 else 1) && (c == "?" || letters(c) == listOf(c))) OnCircle(c.takeIf { c != "?" }, on) else null }
                "-" in t && "=" !in t -> letters(t).takeIf { it.size > 2 }?.let { InRow(it) }
                "=" in t -> sums(t)
                else -> null } }
        private val TERM = Regex("([+-])\\s*(\\d*(?:/\\d+)?|½)\\s*[×*]?\\s*(∠?)\\s*([A-Z][^+-]*)|([+-])\\s*([^+-]+)")
        private val PIECE = Regex("∠?\\s*([A-Z][0-9′']*){2,3}")
        private fun piece(s: String): Part? = letters(s).let { if (!PIECE.matches(s.trim())) null else if (it.size == 2 && "∠" !in s) Side(it[0], it[1]) else if (it.size == 3 && "∠" in s) Corner(it[0], it[1], it[2]) else null }
        /** One side of "=": how many of each piece, and the plain number beside them. */
        private fun adds(s: String): Pair<List<Pair<Rat, Part>>, Exact>? { if (s.none { it.isUpperCase() }) return Exact.parse(s)?.let { emptyList<Pair<Rat, Part>>() to it }
            val t = s.replace("−", "-").trim().let { if (it[0] in "+-") it else "+$it" }; val out = ArrayList<Pair<Rat, Part>>(); var k = Exact.ZERO; var i = 0
            while (i < t.length) { val m = TERM.matchAt(t, i) ?: return null; i = m.range.last + 1; val (g, n, corner, name, sign, plain) = m.destructured; val minus = (g + sign) == "-"
                if (name.isEmpty()) k = (Exact.parse(plain) ?: return null).let { if (minus) k - it else k + it }
                else { val c = if (n.isEmpty()) Rat.ONE else if (n == "½") Rat.of(1, 2) else Rat.parse(n)?.takeIf { !it.isZero } ?: return null; out += (if (minus) -c else c) to (piece(corner + name) ?: return null) } }
            return out to k }
        private fun sums(t: String): Fact? { var (l, r) = t.split("=").takeIf { it.size == 2 }?.map { it.trim().replace(":", "/") } ?: return null
            if (l.none { it.isUpperCase() }) { val x = l; l = r; r = x }
            if (l.count { it.isUpperCase() } > 3 && "/" in l && (l[0] == '∠' || l[0].isUpperCase())) { val (a, b) = l.split("/").map { piece(it) ?: return null }.takeIf { it.size == 2 } ?: return null
                if (r.any { it.isUpperCase() }) { val (c, d) = r.split("/").map { piece(it) ?: return null }.takeIf { it.size == 2 } ?: return null; return if (a is Side && listOf(b, c, d).all { it is Side }) Ratio(a, b, c, d) else null }
                return Rat.parse(r)?.takeIf { it.sign > 0 && (a is Side) == (b is Side) }?.let { Ratio(a, b, it) } }
            val (a, ka) = adds(l) ?: return null; val (b, kb) = adds(r) ?: return null; if ((a + b).map { it.second is Side }.toSet().size != 1) return null
            var up = a.filter { it.first.sign > 0 } + b.filter { it.first.sign < 0 }.map { -it.first to it.second }; var down = b.filter { it.first.sign > 0 } + a.filter { it.first.sign < 0 }.map { -it.first to it.second }; var k = kb - ka
            if (up.isEmpty() || down.isNotEmpty() && k.sign < 0) { val x = up; up = down; down = x; k = -k }
            val (n, x) = up[0]; if (up.size == 1 && down.isEmpty() && (n.isOne || !n.isInt)) return (k / Exact.of(n)).let { if (x is Corner) AngleIs(x, it) else LengthIs(x as Side, it) }
            if (up.size == 1 && down.size == 1 && k.isZero) { val (m, y) = down[0]; return if (m != n) Ratio(x, y, m / n) else if (x is Side) SameLength(x, y as Side) else SameAngle(x as Corner, y as Corner) }
            val by = (up + down).fold(1) { v, (c, _) -> lcm(v, c.d.toInt()) }; fun many(ps: List<Pair<Rat, Part>>) = ps.map { (c, p) -> (c.n * by / c.d) to p }
            if ((many(up) + many(down)).any { it.first > 24 }) return null; fun all(ps: List<Pair<Rat, Part>>) = many(ps).flatMap { (c, p) -> List(c.toInt()) { p } }
            return SumIs(all(up), all(down), k * by) }
    }
}

private fun part(a: Double, b: Double) = (a - b) / max(max(abs(a), abs(b)), 1e-12)
private fun rad(deg: Double) = deg * PI / 180
private fun pair(a: String, b: String) = if (a < b) "$a|$b" else "$b|$a"
/** The key for "x is k times y", the same however it was put: as a ratio, a sum or an equality. */
private fun times(sort: Part, x: String, y: String, k: Rat) = if (k.isOne) (when (sort) { is Corner -> "ang="; is Face -> "area="; else -> "len=" }) + pair(x, y) else if (x < y || k.isZero) "times:$x,$y=$k" else "times:$y,$x=${Rat.ONE / k}"
private fun way(f: Figure, s: Side) = (f[s.b] - f[s.a]).let { val l = it.len; if (l < 1e-12) P(Double.NaN, Double.NaN) else it / l }

class SameLength(val x: Side, val y: Side) : Fact() { constructor(x: String, y: String) : this(Side(x), Side(y))
    override val key = "len=" + pair(x.key, y.key); override fun offs(f: Figure) = doubleArrayOf(part(x.size(f), y.size(f))); override fun say() = "$x = $y"; override fun parts() = listOf(x, y) }
class SameAngle(val x: Corner, val y: Corner) : Fact() { constructor(x: String, y: String) : this(Corner(x), Corner(y))
    override val key = "ang=" + pair(x.key, y.key); override fun offs(f: Figure) = doubleArrayOf(rad(x.size(f) - y.size(f))); override fun say() = "$x = $y"; override fun parts() = listOf(x, y) }
class AngleIs(val x: Corner, val deg: Number) : Fact() { constructor(x: String, deg: Number) : this(Corner(x), deg)
    override val key = "deg:${x.key}=${close(deg.toDouble())}"; override fun offs(f: Figure) = doubleArrayOf(rad(x.size(f) - deg.toDouble())); override fun say() = "$x = ${neat(deg)}°"; override fun parts() = listOf(x) }
class LengthIs(val x: Side, val len: Number) : Fact() { constructor(x: String, len: Number) : this(Side(x), len)
    override val key = "is:${x.key}=${close(len.toDouble())}"; override fun offs(f: Figure) = doubleArrayOf(part(x.size(f), len.toDouble())); override fun say() = "$x = ${neat(len)}"; override fun parts() = listOf(x) }
/** The whole lines through these sides, however far they run. */
class Parallel(val x: Side, val y: Side) : Fact() { constructor(x: String, y: String) : this(Side(x), Side(y))
    override val key = "par:" + pair(x.key, y.key); override fun offs(f: Figure) = doubleArrayOf(way(f, x) cross way(f, y)); override fun say() = "$x ∥ $y"; override fun parts() = listOf(x, y) }
/** The lines through these sides would cross at 90°. */
class SquareOn(val x: Side, val y: Side) : Fact() { constructor(x: String, y: String) : this(Side(x), Side(y))
    override val key = "sq:" + pair(x.key, y.key); override fun offs(f: Figure) = doubleArrayOf(way(f, x) dot way(f, y)); override fun say() = "$x ⟂ $y"; override fun parts() = listOf(x, y) }
/** In one straight row, met in this order (from either end). */
class InRow(val row: List<String>) : Fact() { constructor(row: String) : this(letters(row))
    override val key = "row:" + minOf(row.joinToString(","), row.reversed().joinToString(","))
    override fun offs(f: Figure) = DoubleArray(row.size - 2) { i -> val a = f[row[0]]; val z = f[row.last()]; val d = z - a; (d cross (f[row[i + 1]] - a)) / (d dot d) }
    override fun off(f: Figure): Double { for (i in 1 until row.size - 1) if ((f[row[i]] - f[row[i - 1]]) dot (f[row[i + 1]] - f[row[i]]) <= 0) return max(super.off(f), 1.0); return super.off(f) }
    override fun say() = if (row.size == 3) "${row[1]} is on the line between ${row[0]} and ${row[2]}" else list(row) + " are in one straight line, in this order"
    override fun parts() = listOf(Side(row[0], row.last())) + row.map { Dot(it) } }
class Midpoint(val m: String, val of: Side) : Fact() { constructor(m: String, of: String) : this(m, Side(of))
    override val key = "mid:$m:${of.key}"; override fun offs(f: Figure) = (f[m] - mid(f[of.a], f[of.b])).let { val l = of.size(f); doubleArrayOf(it.x / l, it.y / l) }
    override fun say() = "$m is the middle of $of"; override fun parts() = listOf(Dot(m), Side(of.a, m), Side(m, of.b)) }
/** All on one circle. [centre] is null when nobody has named it. */
class OnCircle(val centre: String?, val on: List<String>) : Fact() { constructor(centre: String?, on: String) : this(centre, letters(on))
    override val key = "ring:$centre:" + on.sorted().joinToString(",")
    override fun offs(f: Figure): DoubleArray { if (centre != null) { val c = f[centre]; val r = c far f[on[0]]; return DoubleArray(on.size - 1) { part(c far f[on[it + 1]], r) } }
        // Measured against the spread of the points, as a huge circle passes close to everything. Three different points in a straight row are on no circle.
        val ps = on.map { f[it] }; val most = ps.maxOf { it far ps[0] }; if (ps.take(3).distinct().size < minOf(3, ps.size)) return DoubleArray(maxOf(1, on.size - 3)) { Double.NaN }; val o = if (on.size < 3) null else around(ps[0], ps[1], ps[2])
        return DoubleArray(maxOf(1, on.size - 3)) { if (on.size < 3) 0.0 else if (o == null || o.r > 1e5 * most) 1.0 else if (on.size == 3) 0.0 else ((o.c far ps[it + 3]) - o.r) / most } }
    override fun say() = if (centre != null) list(on) + (if (on.size == 1) " is" else " are") + " on the circle with centre $centre" else list(on) + " are all on one circle"
    override fun parts() = listOf(Ring(centre, on)) + on.map { Dot(it) } }
/** Same shape and size, corners matched in the order written. */
class Congruent(val x: List<String>, val y: List<String>) : Fact() { constructor(x: String, y: String) : this(letters(x), letters(y))
    override val key = "same:" + matched(x, y); override fun say() = "${Face(x)} ≅ ${Face(y)}"; override fun parts() = listOf(Face(x), Face(y))
    override fun offs(f: Figure): DoubleArray { val d = gaps(f, x); val e = gaps(f, y); val m = max(d.max(), e.max()); return DoubleArray(d.size) { (d[it] - e[it]) / m } } }
/** Same shape, corners matched in the order written. */
class Similar(val x: List<String>, val y: List<String>) : Fact() { constructor(x: String, y: String) : this(letters(x), letters(y))
    override val key = "like:" + matched(x, y); override fun say() = "${Face(x)} ~ ${Face(y)}"; override fun parts() = listOf(Face(x), Face(y))
    override fun offs(f: Figure): DoubleArray { val d = gaps(f, x); val e = gaps(f, y); val s = d.sum(); val t = e.sum(); val m = max(d.max() / s, e.max() / t); return DoubleArray(d.size) { (d[it] / s - e[it] / t) / m } } }
private fun matched(x: List<String>, y: List<String>) = minOf(x.zip(y).map { "${it.first}>${it.second}" }.sorted().joinToString(","), y.zip(x).map { "${it.first}>${it.second}" }.sorted().joinToString(","))
private fun gaps(f: Figure, ps: List<String>): DoubleArray { val out = DoubleArray(ps.size * (ps.size - 1) / 2); var k = 0; for (i in ps.indices) for (j in 0 until i) out[k++] = f[ps[i]] far f[ps[j]]; return out }

/** [left] added up is [right] added up, and [plus] more: ∠A + ∠B + ∠C = 180°, ∠ACD = ∠A + ∠B, AB + CD = BC + DA. All corners or all sides. */
class SumIs(val left: List<Part>, val right: List<Part> = emptyList(), val plus: Number = 0) : Fact() {
    constructor(vararg parts: String, to: Number) : this(parts.map { Part.of(it) }, emptyList(), to)
    private val corners get() = left[0] is Corner
    override val key: String by lazy(LazyThreadSafetyMode.NONE) { val m = java.util.TreeMap<String, Int>(); for (p in left) m.merge(p.key, 1, Int::plus); for (p in right) m.merge(p.key, -1, Int::plus)
        m.values.removeAll { it == 0 }; val by = m.values.fold(0) { a, b -> gcd(a, b) }.coerceAtLeast(1) * if ((m.values.firstOrNull() ?: 1) < 0) -1 else 1; val k = plus.toDouble() / by; val e = m.entries.map { it.key to it.value / by }
        if (e.size == 1) (if (corners) "deg:" else "is:") + e[0].first + "=${close(k)}" else if (e.size == 2 && close(k) == 0L && e[1].second < 0) times(left[0], e[0].first, e[1].first, Rat.of(-e[1].second, e[0].second)) else "sum:" + e.joinToString(",") { "${it.second}${it.first}" } + "=${close(k)}" }
    override fun offs(f: Figure): DoubleArray { val a = left.sumOf { it.size(f) }; val b = right.sumOf { it.size(f) } + plus.toDouble(); return doubleArrayOf(if (corners) rad(a - b) else part(a, b)) }
    private fun add(ps: List<Part>) = ps.distinct().map { p -> val n = ps.count { it == p }; (if (n > 1) "$n × " else "") + p.say() }
    override fun say() = add(left).joinToString(" + ") + " = " + (add(right) + (if (plus.toDouble() == 0.0 && right.isNotEmpty()) emptyList() else listOf(neat(plus) + if (corners) "°" else ""))).joinToString(" + ")
    override fun parts() = (left + right).distinct() }
/** [a] is [k] times [b]; or, with [c] and [d], a/b is k times c/d. All sides, or two corners. */
class Ratio(val a: Part, val b: Part, val c: Part?, val d: Part?, val k: Rat = Rat.ONE) : Fact() {
    constructor(a: Part, b: Part, k: Rat) : this(a, b, null, null, k)
    constructor(a: String, b: String, up: Int, down: Int = 1) : this(Part.of(a), Part.of(b), Rat.of(up, down))
    constructor(a: String, b: String, c: String, d: String) : this(Part.of(a), Part.of(b), Part.of(c), Part.of(d))
    override val key: String by lazy(LazyThreadSafetyMode.NONE) { val m = java.util.TreeMap<String, Int>(); fun put(p: Part?, n: Int) { if (p != null) m.merge(p.key, n, Int::plus) }; put(a, 1); put(b, -1); put(c, -1); put(d, 1)
        m.values.removeAll { it == 0 }; val s = (m.values.firstOrNull() ?: 1) > 0; val e = m.entries.toList(); val r = if (s || k.isZero) k else Rat.ONE / k
        if (e.size == 2 && e.all { abs(it.value) == 1 } && e[0].value != e[1].value) times(a, e[0].key, e[1].key, r) else "ratio:" + e.joinToString(",") { "${if (s) it.value else -it.value}${it.key}" } + "=$r" }
    override fun offs(f: Figure) = doubleArrayOf(part(a.size(f) * (d?.size(f) ?: 1.0), k.toDouble() * b.size(f) * (c?.size(f) ?: 1.0)))
    override fun say() = if (c != null && d != null) "$a/$b = ${if (k.isOne) "" else "$k × "}$c/$d" else when { k.isOne -> "$a = $b"; k == Rat.of(2) -> "$a is twice $b"; k == Rat.of(1, 2) -> "$a is half of $b"; k.isInt -> "$a is $k times $b"; else -> "$a : $b = ${k.n} : ${k.d}" }
    override fun parts() = listOfNotNull(a, b, c, d) }
/** The line touches the circle round [centre], just meeting it, at the last point of [line] (PA touches at A unless [at] says otherwise). */
class Touches(val line: Side, val centre: String, val at: String = line.b) : Fact() { constructor(line: String, centre: String, at: String = letters(line)[1]) : this(Side(line), centre, at)
    override val key = "touch:$centre:$at:${line.key}"; override fun offs(f: Figure) = doubleArrayOf(way(f, line) dot way(f, Side(centre, at)))
    override fun say() = "$line just touches the circle with centre $centre at $at"; override fun parts() = listOf(line, Dot(at), Ring(centre, listOf(at))) }
class Parallelogram(val ps: List<String>) : Fact() { constructor(ps: String) : this(letters(ps))
    override val key = "pgram:" + Face(ps).key; override fun offs(f: Figure): DoubleArray { val m = (f[ps[0]] - f[ps[1]]) + (f[ps[2]] - f[ps[3]]); val l = max(f[ps[0]] far f[ps[2]], f[ps[1]] far f[ps[3]]); return doubleArrayOf(m.x / l, m.y / l) }
    override fun say() = ps.joinToString("") + " is a parallelogram"; override fun parts() = listOf(Face(ps)) }
class SameArea(val x: List<String>, val y: List<String>) : Fact() { constructor(x: String, y: String) : this(letters(x), letters(y))
    override val key = "area=" + pair(Face(x).key, Face(y).key); override fun offs(f: Figure) = doubleArrayOf(part(Face(x).size(f), Face(y).size(f)))
    override fun say() = "${Face(x)} and ${Face(y)} have the same area"; override fun parts() = listOf(Face(x), Face(y)) }
/** Any other claim, in the topic's own words: [far] says how far from true it is (0 = true). It can be tested by shaking, but the reasoner knows nothing about it. */
class Claim(val id: String, private val words: String, private val about: List<Part>, private val far: (Figure) -> Double) : Fact() {
    override val key = "claim:$id"; override fun offs(f: Figure) = doubleArrayOf(far(f)); override fun say() = words; override fun parts() = about }
