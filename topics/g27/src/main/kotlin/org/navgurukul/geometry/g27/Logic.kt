package org.navgurukul.geometry.g27

import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.norm
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The facts this topic stands on, with no screen in them. A 'thread' is a chord, its 'knot' the middle of it, 'out' how far the knot lies
// from the centre, and 'gap' how far the rim rises past the knot.

/** The wrong rules. Their ids are kept on phones for ever. */
internal object Bug {
    const val ANY = "any-line-halves"; const val SQUARE = "square-is-enough"; const val FAR = "longer-farther"; const val FLAT = "short-looks-flat"
    const val ACROSS = "chord-is-across"; const val WHOLE = "whole-chord"; const val PARALLEL = "equal-only-parallel"; const val THREE = "three-always"
    val ALL = listOf(ANY, SQUARE, FAR, FLAT, ACROSS, WHOLE, PARALLEL, THREE)
}

/** "188.5", "8", "0.42": no more figures than [places], and no empty ones. */
internal fun nice(v: Double, places: Int = 1): String { val m = 10.0.pow(places); val n = (abs(v) * m).roundToLong(); val f = (n % m.toLong()).toString().padStart(places, '0').trimEnd('0')
    return (if (v < 0 && n > 0) "−" else "") + n / m.toLong() + if (f.isEmpty() || places == 0) "" else ".$f" }
/** What someone typed, as a number. Null when it can't be read. */
internal fun read(text: String): Double? = Exact.parse(text)?.toDouble()?.takeIf { it.isFinite() && it >= 0 }
/** The short way round from one direction to another: −180 to 180. */
internal fun swing(from: Double, to: Double): Double = norm(to - from).let { if (it > 180) it - 360 else it }
/** The same for lines, which have no front or back: −90 to 90. */
internal fun lean(from: Double, to: Double): Double = ((to - from) % 180 + 270) % 180 - 90

/** Everything a thread knows about its circle. */
internal object Rim {
    /** How far the knot of a thread lies from the centre. */
    fun out(r: Double, thread: Double) = sqrt(max(0.0, r * r - thread * thread / 4))
    /** How far the rim rises past the knot, on the near side. */
    fun gap(r: Double, thread: Double) = r - out(r, thread)
    fun thread(r: Double, out: Double) = 2 * sqrt(max(0.0, r * r - out * out))
    /** Half of what a thread spans, in degrees seen from the centre. */
    fun half(r: Double, thread: Double) = asin(min(1.0, thread / 2 / r)) * 180 / PI
    /** The whole circle from one thread and the gap over its knot. */
    fun width(thread: Double, gap: Double) = thread * thread / 4 / gap + gap
    /** How many degrees either side of its knot a thread reaches when it is [out] from the centre. */
    fun reach(r: Double, out: Double) = acos((out / r).coerceIn(-1.0, 1.0)) * 180 / PI
}

/**
 * A broken piece of a plate 1 in radius: its rim runs [by] degrees anticlockwise from [from], and the rest is a jagged break. [deep] is how near to the
 * centre the break comes. Corners go round anticlockwise.
 */
internal class Sherd(val from: Double, val by: Double, seed: Int = 1, val deep: Double = 0.46) {
    val rim: List<P>; val torn: List<P>
    init { val rng = Random(seed); val n = max(2, (by / 4).toInt()); rim = List(n + 1) { P.polar(1.0, from + by * it / n) }
        // The break: back from the far end of the rim to the near one, in and out, never as far in as the centre.
        val m = max(6, (by / 15).toInt()); torn = List(m) { i -> val t = (i + 1.0) / (m + 1); val a = from + by * (1 - t) + rng.nextDouble(-0.30, 0.30) * by / m; val side = sin(PI * t).pow(0.6); val inner = 1 - (1 - deep) * side
            P.polar((inner + (if (i % 2 == 0) 0.075 else -0.045) * side + rng.nextDouble(-0.05, 0.05) * side).coerceIn(0.22, 0.96), a) } }
    val outline = rim + torn
    val mid get() = P.polar(1.0, from + by / 2)
}

/** Three chips of a rim. The middle one lies [gap] off the line of the other two, which are [thread] apart: how wide is the ring through all three? None when they are in a row. */
internal object Chips {
    fun ring(thread: Double, gap: Double): Circle? = if (abs(gap) < 1e-3) null else around(P(-thread / 2, 0.0), P(0.0, gap), P(thread / 2, 0.0))
    fun width(thread: Double, gap: Double): Double? = if (abs(gap) < 1e-3) null else Rim.width(thread, abs(gap))
}

/** Eighteen nails, evenly round a ring. A thread that skips from every nail to the [k]th next leaves a round hole. */
internal object Nails { const val N = 18; const val R = 14.0
    fun thread(k: Int) = 2 * R * sin(PI * k / N)
    fun hole(k: Int) = R * cos(PI * k / N)
    /** Between two nails the short way round: 1 to 9. */
    fun skip(a: Int, b: Int) = (abs(a - b) % N).let { min(it, N - it) }
}

/**
 * A card with an arrow on it for finding the middle of a round dish: its bottom edge is [edge] wide and both ends touch the rim. The arrow starts [foot] from the middle
 * of that edge and leans [tilt] degrees from square-on. How far does its line pass from the centre, when the dish has radius [r]? 0 is a hit; the sign says which side.
 */
internal fun miss(r: Double, edge: Double, foot: Double, tilt: Double): Double { val d = Rim.out(r, edge); val a = tilt * PI / 180; return foot * cos(a) + d * sin(a) }

/** Rings through dots. */
internal object Rings {
    /** How many rings pass through all of [ps]: 0, 1, or null for no end of them. */
    fun count(ps: List<P>, slack: Double = 1e-6): Int? = when { ps.size < 3 -> null
        else -> { val o = widest(ps); if (o == null) 0 else if (ps.all { abs((it far o.c) - o.r) <= slack * o.r }) 1 else 0 } }
    /** The ring through three of them that lie least in a row. Null when all are in a row. */
    private fun widest(ps: List<P>): Circle? { var best: Circle? = null; for (i in ps.indices) for (j in 0 until i) for (k in 0 until j) { val o = around(ps[i], ps[j], ps[k]) ?: continue; if (o.r < (best?.r ?: 1e6)) best = o }; return best }
    /** The ring nearest to [o] that passes through one or two dots. */
    fun settle(o: Circle, ps: List<P>): Circle = when (ps.size) { 1 -> { val u = (o.c - ps[0]).let { if (it.len < 1e-6) P(0.0, 1.0) else it.unit }; Circle(ps[0] + u * o.r, o.r) }
        2 -> { val m = (ps[0] + ps[1]) / 2.0; val u = (ps[1] - ps[0]).unit.left; val c = m + u * ((o.c - m) dot u); Circle(c, c far ps[0]) }
        else -> o }
}
