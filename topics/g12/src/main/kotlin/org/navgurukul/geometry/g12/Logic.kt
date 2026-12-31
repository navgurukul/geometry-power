package org.navgurukul.geometry.g12

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.kit.Keepsake
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Everything here is worked out, never typed: how four pinned bars move, which promises make a parallelogram, and how one can be broken.

internal object Bug {
    const val LEANS = "leans-together"; const val NEXT = "neighbour-same"; const val HALVED = "corner-halved"; const val THREADS = "same-threads"
    const val TWO = "two-facts-do"; const val ONE = "one-fourth"; const val TALLER = "taller-longer"; const val ANY = "any-cut-halves"
    val ALL = listOf(LEANS, NEXT, HALVED, THREADS, TWO, ONE, TALLER, ANY)
}
internal object Fam {
    const val LEAN = "lean-corners"; const val OTHER = "other-corner"; const val HALVES = "thread-halves"; const val CORNER = "thread-corner"
    const val MUST = "must-be"; const val FOURTH = "fourth-spot"; const val HALF = "half-way"; const val SEW = "sew"
}
/** What goes into the Rule Book. The example is the one the learner made. */
internal object Keep {
    /** For someone who has met the half turn, but not yet neighbours that make 180° or diagonals. */
    fun first(example: String) = Keepsake("Half a turn and it fits. So opposite sides are parallel and equal, and opposite corners are equal.", "AB ∥ DC, AB = DC, ∠A = ∠C", example)
    /** For someone who has only seen what the four middles do. */
    fun inside(example: String) = Keepsake("Take any shape with four sides and join the middles of its sides, one to the next. That makes a parallelogram, unless all four middles stand in one row.", "", example)
    fun fits(example: String = "") = Keepsake("Half a turn and it fits. Opposite sides are parallel and equal, opposite corners match, and neighbours make 180°. The diagonals cut each other in half.", "AB ∥ DC, AB = DC, ∠A = ∠C, AM = MC, BM = MD", example)
    fun middles(example: String = "") = Keepsake("In a triangle, the line joining two middles is parallel to the third side, and half of it.", "MN ∥ AB, MN = ½AB", example)
}

internal fun rad(deg: Double) = deg * PI / 180
internal fun deg(rad: Double) = rad * 180 / PI
/** 7, 7.5 or 11.4: whole where it is whole, else one place. */
internal fun tidy(v: Double): String { val t = round(v * 10) / 10; return if (abs(t - round(t)) < 1e-9) "${round(t).toLong()}" else "$t" }

/** Four corners ABCD from two sides and the corner at A, going round anticlockwise with AB level. */
internal fun para(ab: Double, ad: Double, corner: Double): List<P> { val d = P.polar(ad, corner); return listOf(P.O, P(ab, 0.0), P(ab, 0.0) + d, d) }
internal fun middle(ps: List<P>) = (ps[0] + ps[2]) / 2.0

/**
 * Bars joined by pins. A and D stand still on the box, [base] apart. The arms AB and DC swing on them, [arm] and [right] long, and the tray lies on the arms, pinned at B and at C, [hole] apart.
 * Centimetres, y up. An arm that stands upright leans 0°.
 */
internal class Rig(val base: Double = 12.0, val arm: Double = 10.0, val hole: Double = 12.0, val right: Double = arm) {
    /** Where all four pins are when the left arm leans [lean] degrees to the right; null when the bars cannot reach. */
    fun at(lean: Double): Pins? { val b = P(arm * sin(rad(lean)), arm * cos(rad(lean))); val d = P(base, 0.0); val way = d - b; val l = way.len; if (l > hole + right || l < abs(hole - right) || l < 1e-9) return null
        val x = (hole * hole - right * right + l * l) / (2 * l); val h = sqrt(max(0.0, hole * hole - x * x)); val u = way / l
        val c = listOf(b + u * x + u.left * h, b + u * x - u.left * h).maxBy { it.y }; return Pins(P.O, b, c, d) }
    /** How far the left arm can lean to the left and to the right, whole degrees and at most [most], before a bar would have to stretch or the tray would stand on end. */
    fun reach(most: Int = 45): Pair<Double, Double> { fun go(s: Int): Double { var x = 0; while (x < most && at(s * (x + 1.0))?.let { abs(it.tilt) < 40 } == true) x++; return (s * x).toDouble() }; return go(-1) to go(1) }
    /** The one lean at which the tray lies level, when it does so only for a moment. */
    val levelAt get() = deg(asin((base - hole) / 2 / arm))
}
internal class Pins(val a: P, val b: P, val c: P, val d: P) {
    /** How far the tray leans from level, in degrees: above 0 when its right end is up. */
    val tilt = deg(atan2(c.y - b.y, c.x - b.x))
    val all get() = listOf(a, b, c, d)
}
/** A trunk to be finished: the pins of its base are [base] cm apart and its left arm is [arm] cm long. What must the other arm be, and how far apart the tray's pins? */
internal class Order(val base: Int, val arm: Int) { val arms = listOf(arm - 2, arm, arm + 1, base).distinct().sorted(); val pins = listOf(arm, base - 1, base, base + 1).distinct().sorted()
    fun rig(right: Int, hole: Int) = Rig(base.toDouble(), arm.toDouble(), hole.toDouble(), right.toDouble())
    /** What to change first when it tips, or null when every arm and pin is as it must be. */
    fun wrong(right: Int, hole: Int): String? = if (right != arm) "arm" else if (hole != base) "pins" else null
    companion object { val ALL = listOf(Order(12, 9), Order(11, 9), Order(12, 10), Order(11, 8)); /** Tipping that anyone can see. Every wrong trunk comes to it. */ const val TIPS = 4.0 } }
/** The lean that brings the tip of the arm as near as it can be to a finger pulling it to [tip]. */
internal fun leanTo(tip: P) = deg(atan2(tip.x, max(tip.y, 0.5)))

// ---- What half a turn does ----

/** Parts of a parallelogram ABCD whose diagonals cross at M, by name: "AB" a side, "DAB" the corner at A, "AM" half a thread. Half a turn about M carries each onto another. */
internal object HalfTurn {
    private val TO = mapOf('A' to 'C', 'B' to 'D', 'C' to 'A', 'D' to 'B', 'M' to 'M')
    val SIDES = listOf("AB", "BC", "CD", "DA"); val CORNERS = listOf("DAB", "ABC", "BCD", "CDA"); val HALVES = listOf("AM", "BM", "CM", "DM")
    /** One name for each part, however it is written. */
    fun name(part: String): String = (SIDES + CORNERS + HALVES).first { it == part || it == part.reversed() }
    fun image(part: String): String = name(part.map { TO.getValue(it) }.joinToString(""))
    /** The match as it is written, both in the order in which one lands on the other: "AB = CD". */
    fun says(part: String): String { val to = part.map { TO.getValue(it) }.joinToString(""); return if (part.length == 3) "∠${part[1]} = ∠${to[1]}" else if ('M' in part) "$part = M${to[0]}" else "$part = $to" }
}

/** A figure [ps] and its [twin], which has already been spun half a turn about [pin]. The two lie clear of each other. */
internal class Spun(val ps: List<P>, val pin: P) { val twin = lands(pin)
    /** Where the copy lands with the pin at [at]: every corner misses its twin by twice as much as the pin was off. */
    fun lands(at: P) = ps.map { at * 2.0 - it }
    companion object { fun make(ps: List<P>, r: Random): Spun { val c = centroid(ps); val way = P.polar(1.0, 90.0 + r.nextInt(-32, 33)); return Spun(ps, c + way * (ps.maxOf { (it - c) dot way } + 1.2 + 0.6 * r.nextDouble())) } }
}

// ---- Promises ----

/** The nine things someone may promise about a four-sided figure ABCD whose diagonals cross at M. */
internal enum class Promise(val sign: String, val words: String, val fact: String) {
    PAR_AB("AB ∥ DC", "AB and DC are parallel", "AB ∥ DC"), PAR_AD("AD ∥ BC", "AD and BC are parallel", "AD ∥ BC"),
    SAME_AB("AB = DC", "AB and DC are equal", "AB = DC"), SAME_AD("AD = BC", "AD and BC are equal", "AD = BC"),
    CORNER_A("∠A = ∠C", "corners A and C are equal", "∠DAB = ∠BCD"), CORNER_B("∠B = ∠D", "corners B and D are equal", "∠ABC = ∠CDA"),
    HALF_AC("AM = MC", "BD cuts AC in half", "M mid AC"), HALF_BD("BM = MD", "AC cuts BD in half", "M mid BD"),
    THREADS("AC = BD", "AC and BD are equal", "AC = BD");
    /** 0 when it is kept; else about how far off it is, in the units of the figure. */
    fun off(q: DoubleArray): Double { fun x(i: Int): Double { return q[2 * i] }; fun y(i: Int): Double { return q[2 * i + 1] }
        fun len(i: Int, j: Int): Double { val a = x(j) - x(i); val b = y(j) - y(i); return sqrt(a * a + b * b) }
        fun cross(i: Int, j: Int, k: Int, l: Int) = (x(j) - x(i)) * (y(l) - y(k)) - (y(j) - y(i)) * (x(l) - x(k))
        fun corner(p: Int, v: Int, n: Int): Double { val ax = x(p) - x(v); val ay = y(p) - y(v); val bx = x(n) - x(v); val by = y(n) - y(v); return atan2(ax * by - ay * bx, ax * bx + ay * by) }
        /** How far the middle of ij lies from the line kl. */
        fun halved(i: Int, j: Int, k: Int, l: Int): Double { val mx = (x(i) + x(j)) / 2 - x(k); val my = (y(i) + y(j)) / 2 - y(k); return 2 * ((x(l) - x(k)) * my - (y(l) - y(k)) * mx) / len(k, l) }
        return when (this) {
            PAR_AB -> 10 * cross(0, 1, 3, 2) / len(0, 1) / len(3, 2); PAR_AD -> 10 * cross(0, 3, 1, 2) / len(0, 3) / len(1, 2)
            SAME_AB -> len(0, 1) - len(3, 2); SAME_AD -> len(0, 3) - len(1, 2)
            CORNER_A -> 10 * (corner(1, 0, 3) - corner(3, 2, 1)); CORNER_B -> 10 * (corner(2, 1, 0) - corner(0, 3, 2))
            HALF_AC -> halved(0, 2, 1, 3); HALF_BD -> halved(1, 3, 0, 2); THREADS -> len(0, 2) - len(1, 3) } }
}

internal object Tray {
    /**
     * The pairs of promises that leave no choice. One pair of sides equal with one pair of corners equal is NOT among them, although small dot grids show no example that breaks it.
     * No single promise is ever enough. LogicTest looks for a breaker of every pair here, and finds one for every pair that is not.
     */
    val FORCED: Set<Set<Promise>> = with(Promise.entries.associateBy { it.name }) { fun p(a: String, b: String): Set<Promise> { return setOf(getValue(a), getValue(b)) }
        val out = hashSetOf(p("PAR_AB", "PAR_AD"), p("SAME_AB", "SAME_AD"), p("CORNER_A", "CORNER_B"), p("HALF_AC", "HALF_BD"), p("PAR_AB", "SAME_AB"), p("PAR_AD", "SAME_AD"), p("CORNER_A", "HALF_BD"), p("CORNER_B", "HALF_AC"))
        for (a in listOf("PAR_AB", "PAR_AD")) for (b in listOf("CORNER_A", "CORNER_B", "HALF_AC", "HALF_BD")) out += p(a, b); out }
    fun must(ps: Set<Promise>) = FORCED.any { ps.containsAll(it) }
    val PAIRS: List<Set<Promise>> = Promise.entries.let { e -> e.flatMap { a -> e.filter { it > a }.map { setOf(a, it) } } }

    /** How far from being a parallelogram: 0 when half a turn brings it back onto itself, about 1 when it misses by a whole side. */
    fun miss(q: List<P>) = (q[0] + q[2] - q[1] - q[3]).len / (q.indices.sumOf { q[it] far q[(it + 1) % 4] } / 4)
    /** Clearly no parallelogram, also for the eye. */
    fun spoiled(q: List<P>) = miss(q) > 0.15
    /** Still a figure one can look at: it bulges outward, no corner is a needle, and no side has shrunk away. */
    fun fair(q: List<P>, least: Double = 2.0, sharp: Double = 18.0): Boolean { val s = if (signedArea(q) > 0) 1 else -1
        for (i in 0..3) { val u = q[(i + 1) % 4] - q[i]; val v = q[(i + 3) % 4] - q[i]; if (u.len < least) return false; val a = s * deg(atan2(u cross v, u dot v)); if (a < sharp || a > 180 - sharp) return false }; return true }

    private fun flat(q: List<P>) = DoubleArray(8) { if (it % 2 == 0) q[it / 2].x else q[it / 2].y }
    fun kept(q: List<P>, ps: Collection<Promise>, slack: Double = 1e-6) = flat(q).let { f -> ps.all { abs(it.off(f)) < slack } }
    /**
     * Corner [held] is carried to [to] and every promise in [ps] stays true. A corner nobody touches moves no further from where it was in [from] than the promises make it. So whatever
     * was never promised is free to go wrong. Null when it cannot be done with a fair figure.
     */
    fun pull(from: List<P>, held: Int, to: P, ps: Collection<Promise>, least: Double = 2.0): List<P>? { val rest = (0..3).filter { it != held }; val want = ps.toList(); val x0 = DoubleArray(6) { from[rest[it / 2]].let { p -> if (it % 2 == 0) p.x else p.y } }; var best: List<P>? = null; var low = 1e300
        fun put(x: DoubleArray): DoubleArray { val q = DoubleArray(8); q[2 * held] = to.x; q[2 * held + 1] = to.y; for (i in 0..2) { q[2 * rest[i]] = x[2 * i]; q[2 * rest[i] + 1] = x[2 * i + 1] }; return q }
        for (start in starts(from)) { var x = DoubleArray(6) { start[rest[it / 2]].let { p -> if (it % 2 == 0) p.x else p.y } }; var fine = true
            for (round in 0 until 30) { val f = put(x).let { q -> DoubleArray(want.size) { want[it].off(q) } }; val col = Array(6) { j -> val y = x.copyOf(); y[j] += 1e-5; val q = put(y); DoubleArray(want.size) { (want[it].off(q) - f[it]) / 1e-5 } }
                val r = DoubleArray(want.size) { t -> f[t] + (0..5).sumOf { col[it][t] * (x0[it] - x[it]) } }; fun g(a: Int, b: Int): Double { return (0..5).sumOf { col[it][a] * col[it][b] } + if (a == b) 1e-9 else 0.0 }
                val l = if (want.size == 1) doubleArrayOf(r[0] / g(0, 0)) else { val k = g(0, 0) * g(1, 1) - g(0, 1) * g(1, 0); if (abs(k) < 1e-12) { fine = false; break }; doubleArrayOf((r[0] * g(1, 1) - r[1] * g(0, 1)) / k, (g(0, 0) * r[1] - g(1, 0) * r[0]) / k) }
                val next = DoubleArray(6) { j -> x0[j] - want.indices.sumOf { col[j][it] * l[it] } }; val step = (0..5).maxOf { abs(next[it] - x[it]) }; if (step.isNaN()) { fine = false; break }
                x = if (step > 3) DoubleArray(6) { x[it] + (next[it] - x[it]) * 3 / step } else next; if (step < 1e-10) break }
            if (!fine) continue; val q = put(x); if (want.any { abs(it.off(q)) > 1e-6 }) continue; val ps4 = List(4) { P(q[2 * it], q[2 * it + 1]) }; if (!fair(ps4, least)) continue
            val far = (0..5).sumOf { (x[it] - x0[it]).let { d -> d * d } }; if (far < low - 1e-9) { low = far; best = ps4 } }
        return best }
    /** Where the search begins: as it stands, and with one corner thrown over to the other side, which is how a leaning frame becomes one with two arms leaning together. */
    private fun starts(q: List<P>): List<List<P>> { val (a, b, c, d) = q; fun over(p: P, s: P, e: P) = mid(s, e).let { m -> flip(p, m, m + (e - s).left) }
        return listOf(q, listOf(a, b, over(d, a, b), d), listOf(a, b, c, over(c, a, b)), listOf(a, b, over(b, a, d), d), listOf(a, over(c, a, d), c, d)) }

    /**
     * Pulling at random seldom breaks one pair of equal sides together with one pair of equal corners, or with one diagonal cut in half, so these are built.
     * Corners: two sides and a corner that is not between them fit two different triangles; put those together along the side they share. Diagonals: two equal sides on either side of BD, both leaning the same way.
     */
    private fun made(ps: Set<Promise>, r: Random): List<P>? { val same = (ps intersect setOf(Promise.SAME_AB, Promise.SAME_AD)).singleOrNull() ?: return null; val with = (ps - same).singleOrNull() ?: return null; val ab = same == Promise.SAME_AB
        return when (with) { Promise.CORNER_A, Promise.CORNER_B -> { val turn = 60 + 6 * r.nextDouble(); val k = 10 * cos(rad(turn)); val e = 0.28 + 0.08 * r.nextDouble(); val v = P.O; val s = P(10, 0); val t = P.polar(k * (1 + e), turn); val l = s far t; val x = ((k * (1 - e)).let { it * it } - 100 + l * l) / (2 * l); val u = (t - s) / l; val w = s + u * x - u.left * sqrt(max(0.0, (k * (1 - e)).let { it * it } - x * x))
                if (with == Promise.CORNER_A) (if (ab) listOf(v, s, w, t) else listOf(v, t, w, s)) else if (ab) listOf(s, v, t, w) else listOf(t, v, s, w) }
            Promise.HALF_AC, Promise.HALF_BD -> { val p = 1.3 + 0.6 * r.nextDouble(); val h = 4 + r.nextDouble(); val (a, b, c, d) = listOf(P(p, h), P.O, P(10 + p, -h), P(10, 0)); if (with == Promise.HALF_AC) (if (ab) listOf(a, b, c, d) else listOf(a, d, c, b)) else if (ab) listOf(b, a, d, c) else listOf(d, a, b, c) }
            else -> null } }
    /** A figure that keeps every promise in [ps] and is plainly no parallelogram; null when there is none. */
    fun breaker(ps: Set<Promise>, rng: Random, tries: Int = 400): List<P>? { made(ps, rng)?.takeIf { kept(it, ps) && miss(it) > 0.22 && fair(it, 2.4, 28.0) }?.let { return it }; var best: List<P>? = null; var score = 0.0
        repeat(tries) { i -> val q = if (i % 2 == 0) para(9.0, 7.0, 68.0) else List(4) { P.polar(4 + 3 * rng.nextDouble(), 90.0 * it + 60 * rng.nextDouble()) }; val k = rng.nextInt(4)
            val out = pull(q, k, q[k] + P.polar(1 + 6 * rng.nextDouble(), 360 * rng.nextDouble()), ps, 2.5) ?: return@repeat; val m = miss(out); if (m > 0.22 && fair(out, 2.5, 28.0)) { val s = minOf(m, 0.7); if (s > score) { score = s; best = out } }; if (score > 0.4) return best }
        return best }
}

// ---- A finger's shape and the middles of its sides ----

internal fun middles(ps: List<P>) = ps.indices.map { mid(ps[it], ps[(it + 1) % ps.size]) }
/** True when the four middles lie in one row, as well as an eye can tell: the only way to flatten the shape inside. With a larger [slack] also when they nearly do. */
internal fun inOneRow(ps: List<P>, slack: Double = 1e-3) = middles(ps).let { m -> abs(signedArea(m)) < slack * m.indices.sumOf { m[it] far m[(it + 1) % 4] }.let { it * it } }
/**
 * Where corner [i] goes when a finger takes it to [to]. The middles stand in one row exactly when the two diagonals run the same way; a corner within [near] of that slips onto it, so that
 * a shape is either quite flat or plainly not.
 */
internal fun slip(ps: List<P>, i: Int, to: P, near: Double): P { val o = ps[(i + 2) % 4]; val v = ps[(i + 1) % 4] - ps[(i + 3) % 4]; if (v.len < 1e-6) return to; val f = foot(to, o, o + v); return if ((f far to) <= near && (f far o) > 4 * near) f else to }
/** The four corners that have [dots] as the middles of their sides, going round from corner [a]. It closes exactly when the dots make a parallelogram. */
internal fun around(dots: List<P>, a: P): List<P> { val b = dots[0] * 2.0 - a; val c = dots[1] * 2.0 - b; return listOf(a, b, c, dots[2] * 2.0 - c) }
/** Where the first corner may go so that all four stay on a page [w] by [h], [pad] from its edges. The first and third corner move with it, the other two against it. */
internal fun leash(dots: List<P>, a: P, w: Double, h: Double, pad: Double): Pair<P, P> { val on = around(dots, a); fun low(of: (P) -> Double): Double { return -minOf(of(on[0]), of(on[2])) + pad }; fun high(of: (P) -> Double): Double { return maxOf(of(on[1]), of(on[3])) }
    val lo = P(maxOf(low { it.x }, high { it.x } - (w - pad)), maxOf(low { it.y }, high { it.y } - (h - pad))); val hi = P(minOf(w - pad - maxOf(on[0].x, on[2].x), minOf(on[1].x, on[3].x) - pad), minOf(h - pad - maxOf(on[0].y, on[2].y), minOf(on[1].y, on[3].y) - pad))
    return (a + P(minOf(lo.x, 0.0), minOf(lo.y, 0.0))) to (a + P(maxOf(hi.x, 0.0), maxOf(hi.y, 0.0))) }
/** Shapes whose middles are given and whose corners are gone, in dp: two diagonals of about 220 that cross anywhere but in the middle. */
internal fun lost(r: Random): List<P> { val x = 0.34 + 0.32 * r.nextDouble(); val y = if (r.nextBoolean()) 0.26 + 0.10 * r.nextDouble() else 0.64 + 0.10 * r.nextDouble(); val u = P.polar(205.0 + r.nextInt(30), 0.0); val v = P.polar(205.0 + r.nextInt(30), 68.0 + r.nextInt(44)); return listOf(u * -x, v * -y, u * (1 - x), v * (1 - y)) }
/** The most open of a few places [from] may be moved to, so that no two corners or dots come to lie on each other. */
internal fun open(dots: List<P>, from: P, leash: Pair<P, P>, r: Random): P = List(9) { leash.first + P(r.nextDouble() * (leash.second.x - leash.first.x), r.nextDouble() * (leash.second.y - leash.first.y)) }.maxBy { a -> val all = around(dots, a) + dots; minOf(all.indices.minOf { i -> (0 until i).minOfOrNull { all[i] far all[it] } ?: 999.0 }, (a far from) / 2) }
/** Four places tapped in any order, taken round so that no two sides cross. */
internal fun round(ps: List<P>): List<P> { val (a, b, c, d) = ps; return listOf(ps, listOf(a, b, d, c), listOf(a, c, b, d)).firstOrNull(::simple) ?: ps }
/** Whether [p] makes a corner of its own beside the places in [had]: not on top of one, and not in a row with two of them. In dp. */
internal fun freshCorner(had: List<P>, p: P): Boolean = had.none { (it far p) < 30 } && had.indices.all { i -> (0 until i).all { j -> val (s, e) = listOf(had[i], had[j]); val l = s far e; abs((e - s) cross (p - s)) / l > 13 } }

// ---- A tunnel ----

/** A and B, C from where both were seen, and the pegs [m] and [n] half-way to them. Turned any way but level. AB is 100 long. */
internal class Lost(tilt: Double, x: Double, down: Double) { val a = P.O; val b = P.polar(100.0, tilt); val c = b * x + P.polar(down, tilt - 90); val m = mid(a, c); val n = mid(b, c)
    enum class Miss { WAY, SHORT, LONG }
    /** What is not so about a flag at [at]: it is off to one side, or less or more than two tapes away. */
    fun miss(at: P): Miss { val t = n - m; return if (abs(at cross t) / t.len > abs(at.len - 2 * t.len)) Miss.WAY else if (at.len < 2 * t.len) Miss.SHORT else Miss.LONG }
    companion object { fun make(r: Random) = Lost((if (r.nextBoolean()) 1 else -1) * (10.0 + r.nextInt(18)), 0.3 + 0.4 * r.nextDouble(), 62.0 + r.nextInt(24)) } }


/** A hill, longer than wide, that nobody can see through. */
internal class Hill(val at: P, val rx: Double, val ry: Double) {
    fun holds(p: P) = ((p.x - at.x) / rx).let { it * it } + ((p.y - at.y) / ry).let { it * it } < 1
    /** Whether someone at [p] can see [q] past the hill. */
    fun clear(p: P, q: P): Boolean { val a = P((p.x - at.x) / rx, (p.y - at.y) / ry); val b = P((q.x - at.x) / rx, (q.y - at.y) / ry); return org.navgurukul.geometry.core.geo.gapToPiece(P.O, a, b) >= 1 - 1e-9 }
}
