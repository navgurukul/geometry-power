package org.navgurukul.geometry.g34

import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.math.Rat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The wrong rules, by the ids that are saved on phones. */
internal object Bug { const val HALF = "half-for-third"; const val NO = "no-third"; const val SLANT = "slant-height"; const val SKIN = "skin-for-filling"; const val ADDS = "adds-lengths"; const val WIDTH = "width-as-radius"; const val SHEET = "same-skin"; const val TALL = "taller-more"
    val ALL = listOf(HALF, NO, SLANT, SKIN, ADDS, WIDTH, SHEET, TALL) }

internal enum class Sort(val word: String) { BOX("box"), WEDGE("prism"), SLAB("block"), CAN("can"), TENT("tent"), CONE("cone"), BALL("ball"), BOWL("bowl")
    ; val round get() = this == CAN || this == CONE || this == BALL || this == BOWL
    val pointed get() = this == TENT || this == CONE }

/**
 * A solid kept as numbers. BOX and TENT: a floor of [a] by [b], [h] high. WEDGE: a floor with three sides, [a] wide and [b] deep, [slope] being its two other sides, and [h] from end to end.
 * SLAB: any floor, its [outline] on squared paper. CAN and CONE: [a] from the middle to the rim. BALL and BOWL (half a ball): only [a]. [slope] of a pointed one runs up the middle of a side.
 */
internal class Body(val sort: Sort, val a: Int, val b: Int = a, val h: Int = a, val slope: Int = 0, val outline: List<P> = emptyList(), /** How far the tip stands from above the middle. */ val lean: Int = 0) {
    val floor: Exact = when (sort) { Sort.BOX, Sort.TENT -> Exact.of(a * b); Sort.WEDGE -> Exact.of(Rat.of(a * b, 2)); Sort.SLAB -> Exact.of(twice(outline)) / 2; else -> Exact.PI * a * a }
    /** The straight-sided solid on the same floor, as tall as this. */
    val straight: Exact = when (sort) { Sort.BALL -> floor * (2 * a); Sort.BOWL -> floor * a; else -> floor * h }
    val filling: Exact = when (sort) { Sort.TENT, Sort.CONE -> straight / 3; Sort.BALL, Sort.BOWL -> straight * 2 / 3; else -> straight }
    /** The side walls alone: what a label, a cloth or a paper coat would cover. A BOWL's is its round outside, a BALL's all of it. */
    val coat: Exact = when (sort) { Sort.BOX -> Exact.of(2 * (a + b) * h); Sort.WEDGE -> Exact.of((a + 2 * slope) * h); Sort.SLAB -> Exact.ZERO; Sort.CAN -> Exact.PI * (2 * a * h); Sort.TENT -> Exact.of(2 * a * slope); Sort.CONE -> Exact.PI * (a * slope); Sort.BALL -> Exact.PI * (4 * a * a); Sort.BOWL -> Exact.PI * (2 * a * a) }
    /** All round, with floor and lid where it has them. */
    val skin: Exact = when (sort) { Sort.BOX, Sort.WEDGE, Sort.CAN -> coat + floor * 2; Sort.TENT, Sort.CONE -> coat + floor; else -> coat }
    val tall get() = when (sort) { Sort.BALL -> 2 * a; Sort.BOWL -> a; else -> h }
    /** Someone who adds the sizes written on it. */
    fun added(width: Boolean = false): Exact = when (sort) { Sort.BOX, Sort.TENT, Sort.WEDGE -> Exact.of(a + b + h); Sort.SLAB -> floor + h; else -> Exact.of((if (width) 2 * a else a) + h) }
    /** The same solid with its width taken for its reach. */
    fun doubled() = Body(sort, 2 * a, h = h) }
/** Twice the area inside whole-number corners: always whole. */
internal fun twice(ps: List<P>): Int = abs(ps.indices.sumOf { i -> val p = ps[i]; val q = ps[(i + 1) % ps.size]; p.x * q.y - p.y * q.x }).let { Math.round(it).toInt() }

/** A box with a bead inside, [x] from the left wall, [y] from the front wall and [z] from the floor. Sheets from the edges to the bead make six rooms, each a tent on one wall. */
internal data class Rooms(val w: Int, val d: Int, val h: Int, val x: Double, val y: Double, val z: Double) {
    val all get() = w * d * h
    /** Floor room and ceiling room. */ val red get() = w * d * z / 3 to w * d * (h - z) / 3
    /** Left room and right room. */ val blue get() = d * h * x / 3 to d * h * (w - x) / 3
    /** Front room and back room. */ val yellow get() = w * h * y / 3 to w * h * (d - y) / 3
    val each get() = listOf(red, blue, yellow) }

/** Something to pour from: standing on its floor or its tip, mouth up. Sizes in centimetres, fillings in cubic centimetres. A BOWL is half a ball, so [h] is [r]. */
internal class Vessel(val sort: Sort, val r: Double, val h: Double) {
    constructor(sort: Sort, r: Int, h: Int) : this(sort, r.toDouble(), h.toDouble())
    fun reach(z: Double): Double = when (sort) { Sort.CONE -> r * (z / h).coerceIn(0.0, 1.0); Sort.BOWL -> sqrt(max(0.0, r * r - (r - z) * (r - z))); else -> r }
    val full: Double = upTo(h)
    /** Filling up to height [z] while it stands straight. */
    fun upTo(z: Double): Double { val q = z.coerceIn(0.0, h); return when (sort) { Sort.CONE -> PI * r * r * h / 3 * (q / h) * (q / h) * (q / h); Sort.BOWL -> PI * q * q * (3 * r - q) / 3; else -> PI * r * r * q } }
    /** How high [v] stands in it. */
    fun level(v: Double): Double { val s = (v / full).coerceIn(0.0, 1.0); return when (sort) { Sort.CONE -> h * cbrt(s); Sort.BOWL -> { var lo = 0.0; var hi = h; repeat(26) { val m = (lo + hi) / 2; if (upTo(m) < v) lo = m else hi = m }; hi }; else -> h * s } }
    /** Tipped by [deg] towards the right: how high the low side of the mouth is above the middle of the floor. */
    fun lip(deg: Double) = h * cos(deg * PI / 180) - r * sin(deg * PI / 180)
    /** What lies below a level [up] above the middle of the floor while it is tipped by [deg]. */
    fun under(deg: Double, up: Double): Double { if (deg < 0.05) return upTo(up); val c = cos(deg * PI / 180); val s = sin(deg * PI / 180); var sum = 0.0
        for (i in 0 until SLICES) { val z = (i + 0.5) * h / SLICES; val q = reach(z); val from = (z * c - up) / s; sum += if (from >= q) 0.0 else if (from <= -q) PI * q * q else q * q * acos(from / q) - from * sqrt(q * q - from * from) }
        return sum * h / SLICES }
    /** The most it can hold when tipped by [deg]: any more runs over its lip. */
    fun keeps(deg: Double): Double = if (deg <= 0.0) full else min(full, under(deg, lip(deg)))
    /** How high the water stands above the middle of the floor. */
    fun surface(deg: Double, v: Double): Double { if (deg < 0.05) return level(v); var lo = -r - h; var hi = lip(deg).coerceAtLeast(lo); if (v >= under(deg, hi)) return hi; repeat(24) { val m = (lo + hi) / 2; if (under(deg, m) < v) lo = m else hi = m }; return hi }
    /** The tip at which the last drop leaves, in degrees. */
    val dry: Double by lazy { var d = 5.0; while (d < 90 && keeps(d) > full * 0.0015) d += 0.5; d }
    private companion object { const val SLICES = 48 } }

/** One sheet rolled up: [rim] goes round, [tall] stands. What it holds, in cubic centimetres. */
internal fun rolled(rim: Double, tall: Double) = rim * rim * tall / (4 * PI)
internal fun rollReach(rim: Double) = rim / (2 * PI)

/** Half a ball lying on its flat side, cut level [z] above the floor: how far the cut reaches from its middle. */
internal fun domeReach(r: Double, z: Double) = sqrt(max(0.0, r * r - z * z))

/** 7 as "7", 4.5 as "4.5", 13.333 as "13.3", with "about" left to the caller. */
internal fun tidy(v: Double, places: Int = 1): String { val p = if (places == 0) 1.0 else if (places == 1) 10.0 else 100.0; val r = Math.round(v * p) / p; return if (r == Math.rint(r)) "${r.toLong()}" else "$r" }
internal fun ease(t: Double): Double { val x = t.coerceIn(0.0, 1.0); return x * x * (3 - 2 * x) }
internal fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
internal fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Why a drawing is no floor. */
internal enum class Flaw { OPEN, CROSSED, SMALL }
/** A drawing as a floor: [outline] lies about its own middle and has a whole number of square centimetres inside. When it is none, [flaw] says why. */
internal class Ground(val outline: List<P>, val flaw: Flaw? = null)
/** The floor someone drew with the line [ink], which was read as [d]. A figure with straight sides and a round one are made neat; any other keeps the way it was drawn. */
internal fun floorOf(d: Drawn, ink: List<P>): Ground { fun no(f: Flaw) = Ground(emptyList(), f)
    if (d is Drawn.Dot || ink.size < 3) return no(Flaw.SMALL); val size = ink.maxOf { a -> ink[0] far a }; if (size < 1) return no(Flaw.SMALL)
    // The loose ends are cut off where the end of the line comes nearest to its beginning.
    val n = ink.size; var from = 0; var to = n - 1; for (i in 0..n / 8) for (j in n * 3 / 4 until n) if ((ink[i] far ink[j]) < (ink[from] far ink[to]) - 1e-9) { from = i; to = j }; val loop = ink.subList(from, to + 1); val long = rim(loop)
    if (loop.size < 3 || d is Drawn.Line || !d.closed && (ink[from] far ink[to]) > 0.2 * long) return no(Flaw.OPEN)
    val neat = d.tidy().takeIf { t -> d.closed && d.sure > 0.9 && t.size > 2 && loop.all { p -> t.indices.minOf { off(p, t[it], t[(it + 1) % t.size]) } < 0.045 * long / PI } }
    val ps = (neat ?: loop).let { if (it.size <= 12) it else even(it, 36) }; if (crosses(ps)) return no(Flaw.CROSSED)
    val area = abs(twiceSigned(ps)) / 2; if (area < 4 || area < long * long * 0.02) return no(Flaw.SMALL); val f = sqrt(Math.round(area) / area); val m = middle(ps); return Ground(ps.map { P((it.x - m.x) * f, (it.y - m.y) * f) }) }
/** How far [p] is from the piece of line from [a] to [b]. */
private fun off(p: P, a: P, b: P): Double { val d = b - a; val l = d.x * d.x + d.y * d.y; val t = if (l < 1e-12) 0.0 else (((p.x - a.x) * d.x + (p.y - a.y) * d.y) / l).coerceIn(0.0, 1.0); return p far P(a.x + d.x * t, a.y + d.y * t) }
/** [n] points spread evenly along a closed line. */
private fun even(ps: List<P>, n: Int): List<P> { val step = rim(ps) / n; val out = ArrayList<P>(n); var i = 0; var gone = 0.0; for (k in 0 until n) { val want = k * step; while (i < ps.size - 1 && gone + (ps[i] far ps[(i + 1) % ps.size]) < want) { gone += ps[i] far ps[(i + 1) % ps.size]; i++ }; val a = ps[i]; val b = ps[(i + 1) % ps.size]; val l = a far b; val t = if (l < 1e-9) 0.0 else ((want - gone) / l).coerceIn(0.0, 1.0); out += P(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) }; return out }
/** The middle of the area of an outline. */
internal fun middle(ps: List<P>): P { var x = 0.0; var y = 0.0; val t = twiceSigned(ps); for (i in ps.indices) { val p = ps[i]; val q = ps[(i + 1) % ps.size]; val c = p.x * q.y - p.y * q.x; x += (p.x + q.x) * c; y += (p.y + q.y) * c }; return P(x / (3 * t), y / (3 * t)) }
/** Whether an outline runs over itself. */
internal fun crosses(ps: List<P>): Boolean { fun side(a: P, b: P, c: P) = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
    for (i in ps.indices) for (j in i + 2 until ps.size) { if (i == 0 && j == ps.size - 1) continue; val a = ps[i]; val b = ps[i + 1]; val c = ps[j]; val e = ps[(j + 1) % ps.size]; if (side(a, b, c) * side(a, b, e) < 0 && side(c, e, a) * side(c, e, b) < 0) return true }
    return false }
internal fun rim(ps: List<P>) = ps.indices.sumOf { ps[it] far ps[(it + 1) % ps.size] }
/** What a solid holds whose top has shrunk to [k] of its floor. */
internal fun pinched(floor: Double, h: Double, k: Double) = floor * h * (1 + k + k * k) / 3
