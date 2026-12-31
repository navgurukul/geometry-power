package org.navgurukul.geometry.g21

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.spin
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// The facts of this topic, with nothing drawn. A shape lies on its base: the base runs along y = 0 from x = 0, and the height goes up.

/** The wrong rules, by the names that are kept in the logs. */
internal object Bug {
    /** Base × the leaning side. */ const val SLANT = "slant-height"
    /** No halving. */ const val HALF = "no-half"
    /** Adds the edges. */ const val EDGES = "add-edges"
    /** Counts from the far end of the base to under the tip. */ const val FOOT = "base-to-foot"
    /** The height runs to the middle of the base. */ const val MIDDLE = "middle-line"
    /** The longer of two parallel sides, and no other. */ const val WALL = "one-wall"
    /** A longer edge covers more. */ const val LONGER = "longer-more"
    /** Adds the piece that was cut out. */ const val HOLE = "hole-added"
    val ALL = listOf(SLANT, HALF, EDGES, FOOT, MIDDLE, WALL, LONGER, HOLE)
}

/** One way to write a number: 12, 4.5, 101.54. The same text is used for answers and for what a wrong rule gives. */
internal fun num(x: Double): String { val r = Math.round(x * 100) / 100.0; return if (r == Math.rint(r)) "${r.toLong()}" else "$r" }
internal fun num(x: Int) = "$x"
/** The same for reading: 8,400 and 5½. */
internal fun nice(x: Double): String { val r = Math.round(x * 100) / 100.0; val n = Math.floor(abs(r)).toLong(); val f = abs(r) - n; val s = if (n >= 1000) "${n / 1000},${"${n % 1000}".padStart(3, '0')}" else "$n"
    return (if (r < 0) "−" else "") + if (abs(f - 0.5) < 1e-9) (if (n == 0L) "½" else "$s½") else if (f == 0.0) s else num(abs(r)) }
/** To one place, for a length that was measured. */
internal fun tenth(x: Double) = num(Math.round(x * 10) / 10.0)
/** What was typed, written one way; null when it cannot be read. */
internal fun tidy(text: String): String? = if (text.isEmpty()) null else Exact.parse(text)?.toDouble()?.let(::num)
internal fun right(typed: String, answer: String): Boolean = Exact.of(answer.toDouble()).judge(typed).let { it == Exact.Typed.SAME || it == Exact.Typed.ROUNDED }
internal fun same(a: Double, b: Double, by: Double = 1e-6) = abs(a - b) <= by

// ---------------------------------------------------------------- lengths that come out even

/** A leaning side whose three lengths are whole or end in a half: it goes [run] across and [h] up, and is [s] long. */
internal data class Slant(val run: Double, val h: Double, val s: Double)
internal object Even {
    /** For each whole height from 2 to 15, every leaning side that measures out exactly. */
    val by: Map<Int, List<Slant>> = (2..15).associateWith { h -> (1..60).mapNotNull { r2 -> val q = r2 * r2 + 4 * h * h; val s = Math.round(sqrt(q.toDouble())).toInt(); if (s * s == q) Slant(r2 / 2.0, h.toDouble(), s / 2.0) else null } }.filterValues { it.isNotEmpty() }
    val all = by.values.flatten()
}

// ---------------------------------------------------------------- shapes

internal fun box(b: Double, h: Double) = listOf(P(0.0, 0.0), P(b, 0.0), P(b, h), P(0.0, h))
internal fun leaning(b: Double, h: Double, run: Double) = listOf(P(0.0, 0.0), P(b, 0.0), P(b + run, h), P(run, h))
internal fun tri(b: Double, h: Double, foot: Double) = listOf(P(0.0, 0.0), P(b, 0.0), P(foot, h))
/** Four corners with the parallel sides [b] below and [c] above, pushed [off] across. [c] may be 0: then it is a triangle. */
internal fun trap(b: Double, c: Double, h: Double, off: Double) = if (c <= 0.0) tri(b, h, off) else listOf(P(0.0, 0.0), P(b, 0.0), P(off + c, h), P(off, h))
/** How far the tip stands out past the base. */
internal fun overhang(b: Double, foot: Double) = max(0.0, max(-foot, foot - b))

/** The smallest corner, in degrees. */
internal fun sharpest(ps: List<P>) = ps.indices.minOf { org.navgurukul.geometry.core.geo.angle(ps[(it + ps.size - 1) % ps.size], ps[it], ps[(it + 1) % ps.size]) }
/** Tall enough for its base and with no needle-thin corner: nobody should fail because they cannot see it. */
internal fun fair(ps: List<P>, b: Double, h: Double) = h >= b / 5 - 1e-9 && b >= h / 6 && sharpest(ps) >= 15.0

/** Ground between two walls [a] and [b] high, [w] apart, with a straight slope from top to top. */
internal data class Hill(val a: Double, val b: Double, val w: Double) {
    val mean get() = (a + b) / 2
    val holds get() = mean * w
    val slope get() = hypot(w, b - a)
    /** Where on the slope the ground is [level] high. */
    fun x(level: Double) = if (a == b) w / 2 else w * (level - a) / (b - a)
    /** The earth above a level cut, and the empty space below it. */
    fun cut(level: Double) = (if (b > a) (b - level) * (w - x(level)) else (a - level) * x(level)) / 2
    fun hollow(level: Double) = (if (b > a) (level - a) * x(level) else (level - b) * (w - x(level))) / 2
    /** Above 0: earth is left over. Below 0: ground lies bare. */
    fun left(level: Double) = (mean - level) * w
}

/** One leaning side of a sheet from its lower end to its upper end; [inner] is +1 when the sheet lies to its right. */
internal data class Edge(val low: P, val high: P, val inner: Int) {
    fun pin(t: Double) = low + (high - low) * t
    val straight get() = abs(high.x - low.x) < 1e-9
    /** Its corner that stands out: that one is cut off and turned over. */
    val corner get() = if ((high.x - low.x) * inner > 0) low else high
    val other get() = if (corner == low) high else low
    /** The piece that comes off when it is cut square-on through the pin. */
    fun piece(t: Double): List<P> { val m = pin(t); return listOf(corner, P(m.x, corner.y), m) }
    /** The way it swings: out round the outside, never across the sheet. */
    val way get() = (if (corner == low) -180.0 else 180.0) * inner
    fun turned(t: Double, k: Double): List<P> { val m = pin(t); return piece(t).map { spin(it, m, way * k) } }
    /** What the turned piece should fill: from the pin to the other end. */
    fun gap(t: Double): List<P> { val m = pin(t); return listOf(other, P(m.x, other.y), m) }
}
/** The two sides of a sheet that join its parallel sides. */
internal fun edges(b: Double, c: Double, h: Double, off: Double) = listOf(Edge(P(0.0, 0.0), P(off, h), 1), Edge(P(b, 0.0), P(off + c, h), -1))
/** A sheet can be straightened when each corner that comes off can be cut from the side it lies on, and the two do not meet. */
internal fun straightens(b: Double, c: Double, h: Double, off: Double): Boolean { val (l, r) = edges(b, c, h, off); val x0 = l.pin(0.5).x; val x1 = r.pin(0.5).x
    fun on(e: Edge, x: Double) = if (e.corner == e.low) x in -1e-9..b + 1e-9 else x in off - 1e-9..off + c + 1e-9
    return x1 > x0 + 1e-9 && (l.straight || on(l, x0)) && (r.straight || on(r, x1)) }

// ---------------------------------------------------------------- cutting across a shape

/** Where the edge of [ps] is crossed or touched by the piece from [a] to [b] when that piece lies inside: the two parts, or null when it does not go right across. */
internal fun split(ps: List<P>, a: P, b: P): Pair<List<P>, List<P>>? {
    fun at(p: P): Double? { for (i in ps.indices) { val s = ps[i]; val e = ps[(i + 1) % ps.size]; if (p.near(s, 1e-7)) return i.toDouble(); val d = e - s; val t = ((p - s) dot d) / (d dot d); if (t in 0.0..1.0 && p.near(s + d * t, 1e-7) && !p.near(e, 1e-7)) return i + t }; return null }
    val s = at(a) ?: return null; val t = at(b) ?: return null; if (s == t) return null
    for (k in 1..19) if (!org.navgurukul.geometry.core.geo.holds(ps, a + (b - a) * (k / 20.0))) return null
    for (i in ps.indices) org.navgurukul.geometry.core.geo.meetPieces(a, b, ps[i], ps[(i + 1) % ps.size])?.let { if (!it.near(a, 1e-6) && !it.near(b, 1e-6)) return null }
    fun walk(from: Double, p: P, to: Double, q: P): List<P> { val out = arrayListOf(p); var i = Math.floor(from).toInt() + 1; val end = if (to <= from) to + ps.size else to; while (i < end - 1e-9) { out += ps[i % ps.size]; i++ }; out += q; return out }
    // A corner that lies on a straight edge is no corner.
    fun plain(q: List<P>) = q.filterIndexed { i, p -> val u = p - q[(i + q.size - 1) % q.size]; val v = q[(i + 1) % q.size] - p; u.len > 1e-7 && v.len > 1e-7 && abs(u.unit cross v.unit) > 1e-7 }
    val one = plain(walk(s, a, t, b)); val two = plain(walk(t, b, s, a))
    return if (one.size < 3 || two.size < 3 || area(one) < 1e-6 || area(two) < 1e-6) null else one to two }

/** A piece whose amount can be read off: its base, its other parallel side (0 for a triangle), and its height. */
internal data class Easy(val b: Double, val c: Double, val h: Double) {
    val holds get() = (b + c) / 2 * h
    /** "4 × 6" or "6 × 6 ÷ 2" or "(3 + 5) ÷ 2 × 4". */
    val sum get() = if (c == 0.0) "${num(b)} × ${num(h)} ÷ 2" else if (same(b, c)) "${num(b)} × ${num(h)}" else "(${num(b)} + ${num(c)}) ÷ 2 × ${num(h)}"
    companion object {
        /** Triangles and four-cornered pieces with a parallel pair, measured along the level or upright sides they have. Null for any other piece. */
        fun of(ps: List<P>): Easy? { val n = ps.size; if (n !in 3..4) return null
            fun flat(d: P) = abs(d.y) < 1e-7 || abs(d.x) < 1e-7
            if (n == 3) { val i = (0..2).filter { flat(ps[(it + 1) % 3] - ps[it]) }.maxByOrNull { (ps[(it + 1) % 3] - ps[it]).let { d -> if (abs(d.y) < 1e-7) 1000 + d.len else d.len } } ?: return null; val a = ps[i]; val b = ps[(i + 1) % 3]; return Easy(a far b, 0.0, org.navgurukul.geometry.core.geo.gap(ps[(i + 2) % 3], a, b)) }
            val i = (0..1).filter { val u = ps[it + 1] - ps[it]; val v = ps[(it + 3) % 4] - ps[it + 2]; flat(u) && abs(u.unit cross v.unit) < 1e-7 }.maxByOrNull { if (abs(ps[it + 1].y - ps[it].y) < 1e-7) 1 else 0 } ?: return null
            val u = ps[i] far ps[i + 1]; val v = ps[i + 2] far ps[(i + 3) % 4]; return Easy(max(u, v), min(u, v), org.navgurukul.geometry.core.geo.gap(ps[i + 2], ps[i], ps[i + 1])) }
    }
}

/** The three ways in `three-cuts` to cut or build a four-cornered sheet: one swipe from corner to corner, one along a leaning side, and a twin beside it. */
internal enum class Way(val who: String) { ASHA("Asha"), DEV("Dev"), MEENA("Meena");
    fun sum(b: Double, c: Double, h: Double) = when (this) { ASHA -> "${num(c)} × ${num(h)} + ${num(b - c)} × ${num(h)} ÷ 2"; DEV -> "${num(c)} × ${num(h)} ÷ 2 + ${num(b)} × ${num(h)} ÷ 2"; MEENA -> "(${num(b)} + ${num(c)}) × ${num(h)} ÷ 2" }
    val letters get() = when (this) { ASHA -> "a × h + (b − a) × h ÷ 2"; DEV -> "a × h ÷ 2 + b × h ÷ 2"; MEENA -> "(a + b) × h ÷ 2" }
    fun worth(b: Double, c: Double, h: Double) = when (this) { ASHA -> c * h + (b - c) * h / 2; DEV -> c * h / 2 + b * h / 2; MEENA -> (b + c) * h / 2 } }
/** The straight cuts that tell something about the sheet [trap]: from which corner to where, and whose it is. */
internal class Chord(val a: P, val b: P, val way: Way?, val says: String)
internal fun chords(b: Double, c: Double, h: Double, off: Double) = listOf(
    Chord(P(off, h), P(b, 0.0), Way.DEV, "Cut from the top left corner to the bottom right corner"), Chord(P(off + c, h), P(0.0, 0.0), Way.DEV, "Cut from the top right corner to the bottom left corner"),
    Chord(P(off, h), P(b - c, 0.0), Way.ASHA, "Cut from the top left corner, along the right side"), Chord(P(off + c, h), P(c, 0.0), Way.ASHA, "Cut from the top right corner, along the left side"))
/** All straight cuts of any shape from a corner to a corner, or level or straight down from a corner to the edge. Both ends lie on whole or half numbers, so that every piece can still be measured. */
internal fun cuts(ps: List<P>): List<Pair<P, P>> { val out = ArrayList<Pair<P, P>>(); fun half(x: Double) = abs(x * 2 - Math.rint(x * 2)) < 1e-6
    fun add(a: P, b: P) { if (half(a.x) && half(a.y) && half(b.x) && half(b.y) && (a far b) > 1e-6 && out.none { (p, q) -> p.near(a) && q.near(b) || p.near(b) && q.near(a) } && split(ps, a, b) != null) out += a to b }
    for (i in ps.indices) { for (j in i + 1 until ps.size) add(ps[i], ps[j])
        for (d in listOf(P(1, 0), P(-1, 0), P(0, 1), P(0, -1))) ps.indices.mapNotNull { k -> org.navgurukul.geometry.core.geo.meetPieces(ps[i] + d * 1e-6, ps[i] + d * 1000.0, ps[k], ps[(k + 1) % ps.size]) }.minByOrNull { it far ps[i] }?.let { q -> add(ps[i], if (d.x == 0.0) P(ps[i].x, q.y) else P(q.x, ps[i].y)) } }
    return out }
/** The cut nearest to a finger's stroke, or null when none is near: its ends must lie close to the line that was swiped, and it must run the same way. */
internal fun <T> nearest(from: P, to: P, all: List<T>, ends: (T) -> Pair<P, P>): T? { val d = to - from; if (d.len < 1e-9) return null
    return all.map { val (a, b) = ends(it); val lean = abs(d.unit cross (b - a).unit); it to (org.navgurukul.geometry.core.geo.gap(a, from, to) + org.navgurukul.geometry.core.geo.gap(b, from, to)) / (b - a).len + 0.6 * lean }.filter { (_, off) -> off < 0.75 }.minByOrNull { it.second }?.first }

// ---------------------------------------------------------------- flags on a strip

/** Flags cut from a strip, one up and one down. [wide] along the strip and [long] across it. */
internal object Flags {
    /** How much strip [n] flags need when each fits beside the last one, upside down. */
    fun strip(n: Int, wide: Double) = (n + 1) * wide / 2
    /** How many can be cut from a strip [length] long. */
    fun fit(length: Double, wide: Double) = if (length + 1e-9 < wide) 0 else ((length - wide) / (wide / 2) + 1e-9).toInt() + 1
    fun flag(i: Int, wide: Double, long: Double, lean: Double = 0.0): List<P> { val x = i * wide / 2; return if (i % 2 == 0) listOf(P(0.0, x), P(0.0, x + wide), P(long, x + wide / 2 + lean)) else listOf(P(long, x + lean), P(long, x + wide + lean), P(0.0, x + wide / 2)) }
}

// ---------------------------------------------------------------- the slab and the door

/** A three-sided slab, by its sides. When it stands on one, its highest corner is [door] up. */
internal class Slab(val sides: List<Double>) {
    val double: Double = run { val (a, b, c) = sides; val s = (a + b + c) / 2; 2 * sqrt(s * (s - a) * (s - b) * (s - c)) }
    fun door(i: Int) = double / sides[i]
    /** Its corners, side [i] from (0, 0) along the floor and the tip where it falls. */
    fun on(i: Int): List<P> { val a = sides[i]; val b = sides[(i + 1) % 3]; val c = sides[(i + 2) % 3]; val h = door(i); val x = (a * a + c * c - b * b) / (2 * a); return listOf(P(0.0, 0.0), P(a, 0.0), P(x, h)) }
    /** From the tip to the middle of side [i]. */
    fun middle(i: Int) = on(i).let { it[2] far mid(it[0], it[1]) }
    companion object { /** All three doors come out whole: 120, 56 and 42. */ val ONE = Slab(listOf(70.0, 150.0, 200.0)) }
}

internal fun edgeOf(ps: List<P>) = perimeter(ps)

/** A house with a door: to be cut up in `three-cuts`. */
internal val HOUSE = listOf(P(0, 0), P(5, 0), P(5, 3), P(7, 3), P(7, 0), P(10, 0), P(10, 5), P(4, 8), P(0, 5))
internal const val HOUSE_HOLDS = 59.0
