package org.navgurukul.geometry.g13

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.simple
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// Pure rules, no screens: outlines with corners of whole degrees, a boat that goes round them, loops, cuts, tiles and floors.
// The questions are in Problems.kt and the game's rules in Masons.kt.

internal object Bug {
    const val GROWS = "outside-grows"; const val MIDDLE = "middle-kept"; const val CUTS = "counts-cuts"; const val ALWAYS = "always-360"
    const val SWAP = "swap-in-out"; const val EQUAL = "equal-sides-enough"; const val DENT = "dent-small"; const val NEAT = "neat-only"
    val ALL = listOf(GROWS, MIDDLE, CUTS, ALWAYS, SWAP, EQUAL, DENT, NEAT)
}
internal object Fam {
    const val INSIDE = "inside-total"; const val MISSING = "missing-corner"; const val TURN = "turn-total"; const val REGULAR = "regular-corner"
    const val POST = "round-a-post"; const val SIDES = "equal-sides"; const val PAVE = "will-it-pave"
    val ALL = listOf(INSIDE, MISSING, TURN, REGULAR, POST, SIDES, PAVE)
}

/** Everything the inside corners of a shape with [n] sides make together. */
internal fun insideTotal(n: Int) = 180 * (n - 2)
internal fun deg(n: Int) = if (n < 0) "−${-n}°" else "$n°"
/** "70° + 110° − 50°". */
internal fun added(ns: List<Int>) = buildString { ns.forEachIndexed { i, n -> append(if (i == 0) deg(n) else if (n < 0) " − ${-n}°" else " + $n°") } }
/** A turn brought into −180 (left out) to 180. */
internal fun half(d: Double): Double { val x = norm(d); return if (x > 180) x - 360 else x }

/**
 * Whole degrees to show for sizes that really add to [total], so that what is written adds up too. Each is less than 1° from the truth:
 * all are rounded down, and what is missing goes to those that lost most.
 */
internal fun wholes(xs: List<Double>, total: Int): List<Int> {
    val low = xs.map { floor(it + 1e-7).toInt() }; val more = (total - low.sum()).coerceIn(0, xs.size)
    val first = xs.indices.sortedByDescending { xs[it] - low[it] }.take(more).toSet()
    return low.mapIndexed { i, v -> if (i in first) v + 1 else v }
}
/** How far a boat turns at each corner, going round with the land on its left. Below 0 where the shore runs in and it must swing back. */
internal fun turns(ps: List<P>): List<Double> = corners(ps).map { 180 - it }
internal fun wholeTurns(ps: List<P>) = wholes(turns(ps), 360)
internal fun wholeCorners(ps: List<P>) = wholeTurns(ps).map { 180 - it }

// ---------------------------------------------------------------------------------------------------- outlines

/** [total] shared among [m], each between [lo] and [hi], in steps of [step]. Always ends. */
internal fun share(total: Int, m: Int, lo: Int, hi: Int, step: Int, rng: Random): List<Int> {
    val k = total / step; val a = IntArray(m) { (k / m + if (it < k % m) 1 else 0) * step }
    repeat(8 * m) { val i = rng.nextInt(m); val j = rng.nextInt(m); val by = step * rng.nextInt(1, 5); if (i != j && a[i] - by >= lo && a[j] + by <= hi) { a[i] -= by; a[j] += by } }
    return a.toList().shuffled(rng)
}
/** Turns for a way round with [n] corners, in whole steps of [step]. With [dent], one of them goes back. */
internal fun turnsFor(n: Int, rng: Random, dent: Boolean, step: Int = 5, lo: Int = 15, hi: Int = 135): List<Int> {
    if (!dent) return share(360, n, min(lo, 360 / n / 2 / step * step).coerceAtLeast(step), hi, step, rng)
    val most = min(90, (n - 1) * hi - 360) / step; val back = step * rng.nextInt(min(3, most), most + 1)
    val rest = share(360 + back, n - 1, lo, hi, step, rng); val at = rng.nextInt(n); return rest.take(at) + -back + rest.drop(at)
}
/** Sides near [want] long that bring a walk in these directions back to its start; null when one would be shorter than [least]. */
internal fun closing(dirs: List<Double>, want: List<Double>, least: Double): List<Double>? {
    val us = dirs.map { P.polar(1.0, it) }; var off = P.O; for (i in us.indices) off += us[i] * want[i]
    val a = us.sumOf { it.x * it.x }; val b = us.sumOf { it.x * it.y }; val c = us.sumOf { it.y * it.y }; val d = a * c - b * b; if (abs(d) < 1e-6) return null
    val k = P((c * off.x - b * off.y) / d, (a * off.y - b * off.x) / d)
    return us.indices.map { want[it] - (us[it] dot k) }.takeIf { l -> l.all { it >= least } }
}
/** The outline that turns by [turns] at its corners, side i running from corner i to corner i + 1. */
internal fun walked(turns: List<Int>, sides: List<Double>): List<P> { val out = ArrayList<P>(); var at = P.O; var dir = 0.0
    for (i in turns.indices) { dir += turns[i]; out += at; at += P.polar(sides[i], dir) }; return out }
/** Clear enough to read: no side tiny, no corner almost touching a far side, not a sliver. */
internal fun roomy(ps: List<P>, side: Double = 0.2, clear: Double = 0.16): Boolean { val far = reach(ps); val n = ps.size
    for (i in ps.indices) { if ((ps[i] far ps[(i + 1) % n]) < side * far) return false
        for (j in ps.indices) if (j != i && (j + 1) % n != i && gapToPiece(ps[i], ps[j], ps[(j + 1) % n]) < clear * far) return false }
    return area(ps) > 0.2 * far * far }
internal fun reach(ps: List<P>) = ps.maxOf { a -> ps.maxOf { a far it } }
/** An outline with [n] corners of whole degrees, anticlockwise; with [dent], one corner points in. Always ends. */
internal fun isle(n: Int, rng: Random, dent: Boolean = false, step: Int = if (360 % (5 * n) == 0 || n <= 9) 5 else 1, turns: List<Int>? = null): List<P> {
    val side = if (n <= 5) 0.24 else if (n <= 8) 0.18 else 0.09
    repeat(if (turns == null) 60 else 1) { val ts = turns ?: turnsFor(n, rng, dent, step); var d = 0.0; val dirs = ts.map { t -> d += t; d }
        repeat(if (turns == null) 8 else 300) { val l = closing(dirs, List(n) { 0.55 + 0.9 * rng.nextDouble() }, 0.15)
            if (l != null) { val ps = walked(ts, l); if (simple(ps) && signedArea(ps) > 0 && roomy(ps, side, if (n > 9) 0.06 else 0.16)) return ps } } }
    fallbacks++
    // Not reached in tests: a plain outline that always works.
    return if (dent) { val r = regular(n - 1); val m = mid(r[0], r[1]) * 0.6; listOf(r[0], m) + r.drop(1) } else regular(n)
}
/** An outline that is nearly as high as it is wide, for scenes that need room inside. */
internal fun stout(n: Int, rng: Random): List<P> { var ps = isle(n, rng); repeat(80) { val w = ps.maxOf { it.x } - ps.minOf { it.x }; val h = ps.maxOf { it.y } - ps.minOf { it.y }; if (min(w, h) > 0.78 * max(w, h) && area(ps) > 0.5 * reach(ps) * reach(ps)) return ps; ps = isle(n, rng) }; return ps }
/** How often [isle] had to give up. For tests. */
internal var fallbacks = 0

/** [ps] moved and scaled so that its middle is at O and it is [wide] across at most, and [high] up. */
internal fun fitted(ps: List<P>, wide: Double, high: Double = wide): List<P> { val l = ps.minOf { it.x }; val r = ps.maxOf { it.x }; val b = ps.minOf { it.y }; val t = ps.maxOf { it.y }
    val k = min(wide / (r - l), high / (t - b)); val c = P((l + r) / 2, (b + t) / 2); return ps.map { (it - c) * k } }

/** Cuts any simple outline into n − 2 triangles from corner to corner: lists of three corner numbers. */
internal fun pieces(ps: List<P>): List<List<Int>> { val left = ps.indices.toMutableList(); val out = ArrayList<List<Int>>(); val way = if (signedArea(ps) > 0) 1 else -1
    if (convex(ps)) return (1 until ps.size - 1).map { listOf(0, it, it + 1) }
    while (left.size > 3) { val m = left.size
        val ear = left.indices.filter { i -> val a = ps[left[(i + m - 1) % m]]; val b = ps[left[i]]; val c = ps[left[(i + 1) % m]]
            ((b - a) cross (c - b)) * way > 1e-9 && left.none { j -> val p = ps[j]; p != a && p != b && p != c && within(p, a, b, c) } }
            .maxByOrNull { i -> thinnest(ps[left[(i + m - 1) % m]], ps[left[i]], ps[left[(i + 1) % m]]) } ?: 0
        out += listOf(left[(ear + m - 1) % m], left[ear], left[(ear + 1) % m]); left.removeAt(ear) }
    out += left.toList(); return out }
private fun within(p: P, a: P, b: P, c: P): Boolean { val x = (b - a) cross (p - a); val y = (c - b) cross (p - b); val z = (a - c) cross (p - c); return x >= -1e-9 && y >= -1e-9 && z >= -1e-9 || x <= 1e-9 && y <= 1e-9 && z <= 1e-9 }
private fun thinnest(a: P, b: P, c: P) = min(org.navgurukul.geometry.core.geo.angle(a, b, c), min(org.navgurukul.geometry.core.geo.angle(b, a, c), org.navgurukul.geometry.core.geo.angle(a, c, b)))
/** A place well inside an outline, far from every side, for a cut that starts in the middle. */
internal fun heart(ps: List<P>): P { val l = ps.minOf { it.x }; val r = ps.maxOf { it.x }; val b = ps.minOf { it.y }; val t = ps.maxOf { it.y }; var best = ps[0]; var far = -1.0
    for (i in 1..19) for (j in 1..19) { val p = P(l + (r - l) * i / 20, b + (t - b) * j / 20); if (!holds(ps, p)) continue; val d = ps.indices.minOf { gapToPiece(p, ps[it], ps[(it + 1) % ps.size]) }; if (d > far) { far = d; best = p } }
    return best }

/** A crooked tile for a floor, with sides long enough that every corner is free to be pulled. */
internal fun floorTile(rng: Random): List<P> { val all = List(24) { fitted(crooked(ODD.random(rng), rng).turnedBy(rng.nextDouble() * 360), 142.0) }; return all.firstOrNull { open(it, 50.0) } ?: all.maxBy { q -> q.indices.minOf { q[it] far q[(it + 1) % 4] } } }
/** Corner [i] on its way to [q]: there, or as far as it may go (a finger that runs past the edge takes the corner to the edge), or null when it can hardly move that way. */
internal fun asFarAs(ps: List<P>, i: Int, q: P, room: Double, least: Double = 26.0): P? { val wide = max(room, ps[i].len + 1e-6); if (mayMove(ps, i, q, wide, least)) return q; var a = 0.0; var b = 1.0; repeat(7) { val m = (a + b) / 2; if (mayMove(ps, i, ps[i] + (q - ps[i]) * m, wide, least)) a = m else b = m }; return (ps[i] + (q - ps[i]) * a).takeIf { it far ps[i] > 0.4 } }
/** Whether [q] may stand in for corner [i]: no shores cross, no corner gets too sharp to see, nothing runs too close. In steps of the scene, dp. */
internal fun mayMove(ps: List<P>, i: Int, q: P, room: Double, least: Double = 26.0): Boolean { if (q.len > room) return false
    val now = ps.toMutableList().also { it[i] = q }; return simple(now) && signedArea(now) > 0 && open(now, least) }
internal fun open(ps: List<P>, least: Double): Boolean { val n = ps.size; val cs = corners(ps)
    return cs.all { it in 18.0..342.0 } && ps.indices.all { (ps[it] far ps[(it + 1) % n]) >= least } && ps.indices.all { i -> ps.indices.all { j -> j == i || (j + 1) % n == i || gapToPiece(ps[i], ps[j], ps[(j + 1) % n]) >= least * 0.6 } } }

// ---------------------------------------------------------------------------------------------------- the boat

/**
 * A boat going once round an island, land on its left. It is pushed along a shore, stops at the corner, and there its bow must be swung
 * until it lies along the next shore. It starts and ends halfway along the first shore. Sizes are in dp.
 */
internal class Voyage(val ps: List<P>, private val out: Double = 12.0) {
    val n = ps.size; val turns = turns(ps)
    enum class Did { NOTHING, MOVED, CORNER, CLICK, HOME }
    /** Corners done. */ var met = 0; private set
    var s = side(0) / 2; private set
    var swing = 0.0; private set
    /** At a corner, with the bow free to swing. */ var turning = false; private set
    val home get() = met == n && s >= side(0) / 2 - 1e-6 && !turning
    private fun side(i: Int) = ps[i % n] far ps[(i + 1) % n]
    val shore get() = met % n
    /** The corner ahead, or the one it stands at. */ val next get() = (met + 1) % n
    fun along(i: Int) = (ps[(i + 1) % n] - ps[i % n]).dir
    val head get() = along(shore) + swing
    val at: P get() { val base = if (turning) ps[next] else ps[shore] + P.polar(s, along(shore)); return base + P.polar(out, head - 90) }
    /** The finger is at [to]: the boat follows as far as it can. */
    fun pull(to: P): Did { if (home) return Did.NOTHING
        if (turning) { val d = to - ps[next]; if (d.len < 9) return Did.NOTHING; val t = turns[next]; var a = half(d.dir - along(shore)); if (t > 0 && a < -110) a += 360; if (t < 0 && a > 110) a -= 360
            return swingTo(if (t > 0) a.coerceIn(-12.0, t) else a.coerceIn(t, 12.0)) }
        return sail((to - ps[shore]) dot P.polar(1.0, along(shore))) }
    private fun swingTo(a: Double): Did { val t = turns[next]; if (abs(a - swing) < 1e-9 && abs(t - a) > MAGNET) return Did.NOTHING; swing = a
        if (abs(t - a) > MAGNET) return Did.MOVED
        met++; swing = 0.0; turning = false; s = 0.0; return Did.CLICK }
    private fun sail(to: Double): Did { val end = if (met == n) side(0) / 2 else side(shore); val was = s; s = to.coerceIn(0.0, end)
        if (s < end - 1e-6) return if (s == was) Did.NOTHING else Did.MOVED
        if (met == n) return Did.HOME
        turning = true; swing = 0.0; return Did.CORNER }
    /** By itself: [dp] along the shore, or [deg] round at a corner. */
    fun step(dp: Double, deg: Double): Did = if (home) Did.NOTHING else if (turning) { val t = turns[next]; swingTo(if (t > 0) min(t, swing + deg) else max(t, swing - deg)) } else sail(s + dp)
    /** Straight to the next corner, or home. */
    fun on(): Did { var d = Did.NOTHING; if (turning) return d; d = sail(1e6); return d }
    fun finish() { while (!home) step(1e6, 1e6) }
    companion object { /** The last few degrees pull the bow in. */ const val MAGNET = 4.0 }
}

// ---------------------------------------------------------------------------------------------------- loops

/** A finger's line closed up, with points about [step] apart and its small shakes smoothed away. */
internal fun loop(raw: List<P>, step: Double = 10.0): List<P> { if (raw.size < 3) return emptyList(); val ps = raw + raw[0]; val out = ArrayList<P>(); var left = 0.0
    for ((a, b) in ps.zipWithNext()) { val l = a far b; var at = left; while (at < l) { out += a + (b - a) * (at / l); at += step }; left = at - l }
    if (out.size < 6) return emptyList()
    var q: List<P> = out; repeat(2) { q = q.indices.map { i -> (q[(i + q.size - 1) % q.size] + q[i] * 2.0 + q[(i + 1) % q.size]) / 4.0 } }
    return q.filterIndexed { i, p -> i == 0 || (p far q[i - 1]) > 1e-6 } }
/** How far a bead has turned when it reaches each point of the loop, starting from 0 on the first piece; the last number is for being home again. */
internal fun wound(ps: List<P>): List<Double> { val n = ps.size; val dirs = ps.indices.map { (ps[(it + 1) % n] - ps[it]).dir }; val out = ArrayList<Double>(); var a = 0.0; out += a
    for (i in 1..n) { a += half(dirs[i % n] - dirs[i - 1]); out += a }; return out }
/** Whole turns once round a loop, whichever way it was drawn. */
internal fun turnsOf(ps: List<P>): Int = Math.round(abs(wound(ps).last()) / 360).toInt()

/** A loop with |[k]| − 1 curls inside when [k] is above 1; with 1 − [k] curls outside when it is below −1, and then it winds the other way. Without curls ([k] = 1) it only waves in and out. About 100 steps across. */
internal fun curled(k: Int): List<P> = List(160) { val a = it * 2.25; if (k == 1) P.polar(38 * (1 + 0.24 * kotlin.math.cos(5 * a * PI / 180)), a) else (P.polar(1.0, a) + P.polar(CURL.getValue(k), k * a)) * (50 / (1 + CURL.getValue(k))) }
private val CURL = mapOf(-3 to 0.52, -2 to 0.74, 2 to 0.76, 3 to 0.58, 4 to 0.46)

internal enum class Ready(val says: String) { OVAL("an oval"), CURL("a curl"), TWIN("two curls"), EIGHT("a figure of eight"), BEAN("a bean"), STAR("a star");
    /** Points of the loop, about 100 steps across. */
    fun points(): List<P> = when (this) {
        OVAL -> List(90) { val a = it * 4.0; P.polar(1.0, a).let { p -> P(p.x * 50, p.y * 34) } }
        CURL -> List(120) { val a = it * 3.0; P.polar(20 + 38 * kotlin.math.cos((a) * PI / 180), a) + P(-20.0, 0.0) }
        TWIN -> curled(3)
        EIGHT -> List(120) { val a = it * 3 * PI / 180; P(50 * kotlin.math.sin(a + 0.4), 30 * kotlin.math.sin(2 * (a + 0.4))) }
        BEAN -> List(120) { val a = it * 3.0; P.polar(36 + 13 * kotlin.math.cos(2 * a * PI / 180) - 6 * kotlin.math.sin(a * PI / 180), a) }
        STAR -> star(5, 2) } }
/** A star drawn in one stroke: from each of [tips] places round a ring to the one [skip] further on. Once round it is [skip] full turns. */
internal fun star(tips: Int, skip: Int): List<P> { val r = regular(tips, r = 50.0); return List(tips) { r[it * skip % tips] } }

/** A bead on a loop: where it is and how far it has turned after [d] steps of the way. At a sharp corner it swings round within a few steps, never along the straight. */
internal class Track(val ps: List<P>) { private val n = ps.size; private val w = wound(ps); private val at = DoubleArray(n + 1).also { for (i in 0 until n) it[i + 1] = it[i] + (ps[i] far ps[(i + 1) % n]) }
    val long = at[n]; val first = (ps[1] - ps[0]).dir; val whole = Math.round(w[n] / 360).toInt()
    private fun leg(d: Double): Int { var i = 0; while (i < n - 1 && at[i + 1] <= d) i++; return i }
    fun place(d: Double): P { val i = leg(d); val l = at[i + 1] - at[i]; return ps[i] + (ps[(i + 1) % n] - ps[i]) * (if (l < 1e-9) 0.0 else ((d - at[i]) / l).coerceIn(0.0, 1.0)) }
    fun turned(d: Double): Double { if (d >= long) return w[n]; val i = leg(d); val span = min(7.0, (at[i + 1] - at[i]) / 2); if (span < 1e-9) return w[i]; val left = at[i + 1] - d; val gone = d - at[i]
        return if (left < span) w[i] + (w[i + 1] - w[i]) * (if (i == n - 1) 1.0 else 0.5) * (1 - left / span) else if (gone < span && i > 0) w[i] - (w[i] - w[i - 1]) * 0.5 * (1 - gone / span) else w[i] } }

// ---------------------------------------------------------------------------------------------------- the path of five-sided slabs

/** A path piece is written with L and R: each slab bends the way by 36°. */
internal object Way {
    const val BEND = 36; const val MOST = 7
    fun net(piece: String) = piece.count { it == 'L' } - piece.count { it == 'R' }
    /** Copies until the path comes home; null when it never does. */
    fun copies(piece: String): Int? { val b = abs(net(piece)); return if (b % 10 == 0) null else 10 / gcd(10, b) }
    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    /** From the middle of a slab to the middle of a side, when its corners are 1 from the middle. */
    private val flat = kotlin.math.cos(PI / 5)
    /** The slabs of [times] copies, one after the other, and where the way out of the last one is. */
    fun slabs(piece: String, times: Int): List<List<P>> { var at = P.O; var dir = 0.0; val out = ArrayList<List<P>>()
        repeat(times) { for (c in piece) { val o = at + P.polar(flat, dir); out += List(5) { o + P.polar(1.0, dir + 180 + 36 + 72.0 * it) }; dir += if (c == 'L') BEND else -BEND; at = o + P.polar(flat, dir) } }
        return out }
    fun end(piece: String, times: Int): Pair<P, Double> { var at = P.O; var dir = 0.0; repeat(times) { for (c in piece) { at += P.polar(flat, dir); dir += if (c == 'L') BEND else -BEND; at += P.polar(flat, dir) } }; return at to dir }
    fun all(most: Int = MOST): List<String> { var row = listOf(""); val out = ArrayList<String>(); repeat(most) { row = row.flatMap { listOf(it + "L", it + "R") }; out += row }; return out }
}

// ---------------------------------------------------------------------------------------------------- tiles and floors

/** Inside corner of a regular tile, in degrees; exact only when 360 ÷ n is whole. */
internal fun cornerOf(n: Int) = 180 - 360.0 / n
internal fun wholeCorner(n: Int): Int? = if (360 % n == 0) 180 - 360 / n else null
/** Regular tiles laid round one point fill it when their corners make 360: in shares of a half turn, (n − 2) / n each, they make 2. */
internal fun fills(set: List<Int>): Boolean = set.size >= 3 && abs(set.sumOf { (it - 2.0) / it } - 2) < 1e-9
/** Every set of regular tiles that fills a point: 17 of them. */
internal val EVERY: List<List<Int>> by lazy { val out = ArrayList<List<Int>>()
    fun go(set: List<Int>, from: Int, left: Double) { if (abs(left) < 1e-9 && set.size >= 3) { out += set; return }; if (set.size == 6) return
        for (n in from..42) { val c = (n - 2.0) / n; if (c > left + 1e-9) break; go(set + n, n, left - c) } }
    go(emptyList(), 3, 2.0); out }
/** The 16 whose corners are all whole degrees. */
internal val SETS: List<List<Int>> by lazy { EVERY.filter { s -> s.all { 360 % it == 0 } } }

/** A floor made of a few tiles repeated along two steps. */
internal class Paving(val tiles: List<List<P>>, val u: P, val v: P) {
    /** A tile where it lies: which of [tiles] it is, and a colour of three that its neighbours do not have when all tiles are alike. */
    class Placed(val ps: List<P>, val which: Int, val tone: Int)
    /** All tiles with a corner within [r] of [o], nearest first. */
    fun around(o: P, r: Double): List<Placed> { val d = u cross v; val k = ((r + tiles.maxOf(::reach)) / min(abs(d) / u.len, abs(d) / v.len)).toInt() + 2; val i0 = Math.round((o cross v) / d).toInt(); val j0 = Math.round((u cross o) / d).toInt()
        val out = ArrayList<Placed>(); for (i in i0 - k..i0 + k) for (j in j0 - k..j0 + k) for ((w, t) in tiles.withIndex()) { val m = u * i.toDouble() + v * j.toDouble(); val q = t.map { it + m }; if (q.any { (it far o) <= r }) out += Placed(q, w, (i - j).mod(3)) }
        return out.sortedBy { t -> (t.ps.reduce(P::plus) / t.ps.size.toDouble()) far o } }
    companion object {
        /** Any four-sided tile: half turns about the middles of its sides. Any triangle too, taken twice. */
        fun byHalfTurns(q: List<P>): Paving = if (q.size == 3) { val c = q[1] + q[2] - q[0]; Paving(listOf(q, listOf(q[1], c, q[2])), q[1] - q[0], q[2] - q[0]) } else Paving(listOf(q, q.map { q[0] + q[1] - it }), q[2] - q[0], q[3] - q[1])
        /** Two upright walls and a roof, from the left foot round: pairs stand base to base. */
        fun house(h: List<P>): Paving { val w = h[1] - h[0]; val under = h.map { h[0] + h[1] - it }; return Paving(listOf(h, under), w, h[4] - under[3]) }
        fun regular(n: Int, side: Double): Paving? = when (n) { 3 -> byHalfTurns(tile(3, side)); 4 -> tile(4, side).let { Paving(listOf(it), it[1] - it[0], it[3] - it[0]) }
            6 -> tile(6, side).let { t -> Paving(listOf(t), t[1] - t[5], t[2] - t[0]) }; else -> null } }
}
/** A regular tile with its first corner at O and its first side to the right, going round anticlockwise. */
internal fun tile(n: Int, side: Double): List<P> { var at = P.O; var d = 0.0; return List(n) { val p = at; at += P.polar(side, d); d += 360.0 / n; p } }
/** Turns [ps] half round about [m]. */
internal fun swung(ps: List<P>, m: P, by: Double = 180.0) = ps.map { org.navgurukul.geometry.core.geo.spin(it, m, by) }
/** A tile with four corners of [cs] degrees, in this order round. */
internal fun crooked(cs: List<Int>, rng: Random): List<P> = isle(4, rng, turns = cs.map { 180 - it })

/** Five equal sticks pinned in a ring. The lowest one lies still; whoever holds the top pin at [top] decides all the rest. */
internal fun ring5(a: P, b: P, top: P): List<P>? { val l = a far b; val r = meet(Circle(b, l), Circle(top, l)).maxByOrNull { (b - a) dot (it - a) } ?: return null; val s = meet(Circle(a, l), Circle(top, l)).minByOrNull { (b - a) dot (it - a) } ?: return null
    return listOf(a, b, r, top, s).takeIf { simple(it) && signedArea(it) > 0 } }
/** The same ring when the top corner is [deg] degrees and it stands evenly on its base. */
internal fun evenRing(l: Double, deg: Double): List<P>? { val h = l * kotlin.math.sin(deg / 2 * PI / 180); val y0 = l * kotlin.math.cos(deg / 2 * PI / 180); val x = l / 2 - h; val d = l * l - x * x; if (d < 0) return null; return ring5(P(-l / 2, 0.0), P(l / 2, 0.0), P(0.0, kotlin.math.sqrt(d) + y0)) }
