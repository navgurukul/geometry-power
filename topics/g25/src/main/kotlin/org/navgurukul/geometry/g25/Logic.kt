package org.navgurukul.geometry.g25

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tan

// The facts this topic stands on, with no screen in them. In the code 'spoke' is the radius, 'width' the diameter and 'rim' the distance round.

/** The wrong rules. Their ids are kept on phones for ever. */
internal object Bug {
    const val OVAL = "oval-fits"; const val INSIDE = "inside-is-on"; const val SPOKE = "spoke-is-width"; const val ACROSS = "any-across"
    const val CHORD = "width-not-chord"; const val TWICE = "twice-across"; const val THREE = "three-exactly"; const val ADDS = "rim-adds"
    val ALL = listOf(OVAL, INSIDE, SPOKE, ACROSS, CHORD, TWICE, THREE, ADDS)
}

/** "188.5", "8", "0.42": no more figures than [places], and no empty ones. */
internal fun nice(v: Double, places: Int = 1): String { val m = 10.0.pow(places); val n = (abs(v) * m).roundToLong(); val f = (n % m.toLong()).toString().padStart(places, '0').trimEnd('0')
    return (if (v < 0 && n > 0) "−" else "") + n / m.toLong() + if (f.isEmpty() || places == 0) "" else ".$f" }
/** How a sum ends: "= 14" when that is all of it, "≈ 113.1" when it was rounded. */
internal fun gives(v: Double, places: Int = 1): String { val m = 10.0.pow(places); return (if (abs(v * m - (v * m).roundToLong()) < 1e-6) "= " else "≈ ") + nice(v, places) }
/** What someone typed, as a number: 188.5, 3.14 × 60, 22/7 × 60 and 60π are all fine. Null when it can't be read. */
internal fun read(text: String): Double? = Exact.parse(text.replace("÷", "/"))?.toDouble()?.takeIf { it.isFinite() && it >= 0 }

/** Rim, width and spoke of a circle, each from another. */
internal object Ring {
    fun rim(width: Double) = PI * width
    fun width(rim: Double) = rim / PI
    /** Straight across between two places on the rim that are [deg] apart, seen from the centre. */
    fun chord(spoke: Double, deg: Double) = 2 * spoke * sin(norm(deg).let { min(it, 360 - it) } / 2 * PI / 180)
    /** How far apart, in degrees, two places on the rim lie when they are [chord] from each other. Null when no two are. */
    fun apart(spoke: Double, chord: Double): Double? = (chord / (2 * spoke)).let { if (it > 1 + 1e-9 || it < 0) null else 2 * asin(min(1.0, it)) * 180 / PI }
    /** How high a rope lifts all round when it is made [more] longer, whatever it lay round. */
    fun lift(more: Double) = more / (2 * PI)
    /** How many widths long a chain of [n] equal straight steps is, from rim to rim inside the circle. */
    fun inside(n: Int) = n * sin(PI / n)
    /** The same for a chain of [n] equal straight sides that touch the circle from outside. */
    fun outside(n: Int) = n * tan(PI / n)
}

// ---------------------------------------------------------------- round a fire

/** How a place by the fire feels. */
internal enum class Feel { COLD, FINE, HOT }
internal object Fire {
    /** The good distance, in metres, and how far off it still feels good. */
    const val GOOD = 1.5; const val EASE = 0.1
    fun feel(far: Double, good: Double = GOOD) = if (far > good + EASE + 1e-9) Feel.COLD else if (far < good - EASE - 1e-9) Feel.HOT else Feel.FINE
    /** Evenly spaced places along ink, about [gap] apart and never more than [most]. */
    fun along(strokes: List<List<P>>, gap: Double = 0.4, most: Int = 22): List<P> { val long = strokes.sumOf { s -> s.zipWithNext { a, b -> a far b }.sum() }; if (long < 1e-6) return emptyList()
        val step = max(gap, long / most); val out = ArrayList<P>(); var need = step / 2
        for (s in strokes) for ((a, b) in s.zipWithNext()) { var from = 0.0; val d = a far b; while (d - from >= need) { from += need; out += a + (b - a) * (from / d); need = step }; need -= d - from }
        return out.take(most) }
    fun long(strokes: List<List<P>>) = strokes.sumOf { s -> s.zipWithNext { a, b -> a far b }.sum() }
    /** Ink that covers the ground inside instead of going round it: much of it lies close to the fire. */
    fun filled(strokes: List<List<P>>, good: Double = GOOD): Boolean { val ps = along(strokes, 0.1, 400); return ps.size > 12 && ps.count { it.len < good * 0.6 } > ps.size * 0.25 }
    /** The share of all directions that has ink in it. */
    fun round(ps: List<P>): Double { val seen = BooleanArray(36); for (p in ps) seen[(norm(p.dir) / 10).toInt() % 36] = true
        return (0 until 36).count { seen[it] || seen[(it + 1) % 36] || seen[(it + 35) % 36] } / 36.0 }
}

// ---------------------------------------------------------------- outlines that are round, or only nearly

internal enum class Kind(val say: String, val smooth: Boolean = true) { CIRCLE("a circle"), OVAL("an oval"), EGG("an egg shape"), SOFT3("a soft triangle", false), SOFT4("a soft square") }
internal object Loops {
    const val N = 240
    /** The outline of a kind, about 2 across, going round anticlockwise. [squash]: the short way of an oval over its long way. */
    fun of(kind: Kind, squash: Double = 0.7): List<P> = when (kind) {
        Kind.CIRCLE -> List(N) { P.polar(1.0, it * 360.0 / N) }
        Kind.OVAL -> List(N) { val a = it * 2 * PI / N; P(cos(a), squash * sin(a)) }
        Kind.EGG -> List(N) { val a = it * 2 * PI / N; P(cos(a), 0.78 * sin(a) * (1 - 0.22 * cos(a))) }
        Kind.SOFT4 -> List(N) { val a = it * 2 * PI / N; fun bend(v: Double) = sign(v) * abs(v).pow(0.52)
        P(bend(cos(a)), bend(sin(a))) * 0.94 }
        Kind.SOFT3 -> soft3() }
    /** Three arcs, each drawn from the corner facing it: 2 wide whichever way it is measured. */
    private fun soft3(): List<P> { val c = List(3) { P.polar(2 / 3.0.pow(0.5), 90 + 120.0 * it) }; val each = N / 3
        return (0 until 3).flatMap { k -> val from = c[k]; val far = c[(k + 2) % 3]; List(each) { spin(from, far, 60.0 * it / each) } } }
    /** How wide it is when it lies between two boards square-on to direction [deg]. */
    fun wide(ps: List<P>, deg: Double): Double { val u = P.polar(1.0, deg); return ps.maxOf { it dot u } - ps.minOf { it dot u } }
    /** How much nearer the rim comes to [c] in one place than in another. 0 only for a circle, and only at its centre. */
    fun uneven(ps: List<P>, c: P) = ps.maxOf { it far c } - ps.minOf { it far c }
    /** The best place for a centre, and how uneven the rim still is from there. */
    fun best(ps: List<P>): Pair<P, Double> { var at = org.navgurukul.geometry.core.geo.centroid(ps); var low = uneven(ps, at); var step = 0.4
        while (step > 1e-4) { var moved = false; for (k in 0 until 8) { val q = at + P.polar(step, k * 45.0); val u = uneven(ps, q); if (u < low - 1e-12) { at = q; low = u; moved = true } }; if (!moved) step /= 2 }
        return at to low }
}

/**
 * A wheel of any bulging outline [ps] that rolls to the right without slipping, on an axle through [hole]. Everything is worked out once for every degree of turning.
 */
internal class Roller(val ps: List<P>, val hole: P) {
    private val rise = DoubleArray(361); private val move = DoubleArray(361)
    /** How far it gets in one full turn. */
    val rim = ps.indices.sumOf { ps[it] far ps[(it + 1) % ps.size] }
    init { val at = DoubleArray(ps.size + 1); for (i in ps.indices) at[i + 1] = at[i] + (ps[i] far ps[(i + 1) % ps.size])
        val qs = ps.map { it - hole }; var first = -1; var before = 0.0; var laps = 0.0
        for (d in 0..360) { val c = cos(d * PI / 180); val s = sin(d * PI / 180); var low = 1e9; var i = 0
            // Turned clockwise by d: (x, y) goes to (xc + ys, yc − xs).
            for (k in qs.indices) { val y = qs[k].y * c - qs[k].x * s; if (y < low - 1e-12) { low = y; i = k } }
            if (first < 0) { first = i; before = at[i] }; if (at[i] < before - rim / 2) laps += rim; before = at[i]
            rise[d] = -low; move[d] = at[i] + laps - at[first] - (qs[i].x * c + qs[i].y * s) } }
    private fun look(t: DoubleArray, deg: Double): Double { val d = norm(deg); val i = d.toInt().coerceIn(0, 359); return t[i] + (t[i + 1] - t[i]) * (d - i) }
    /** How high the axle stands after turning by [deg]. */
    fun high(deg: Double) = look(rise, deg)
    /** How far the axle has come, from above the first place that touched the ground. */
    fun along(deg: Double) = look(move, deg) + rim * kotlin.math.floor(deg / 360) - move[0]
    val top get() = rise.max(); val low get() = rise.min()
    /** How much a cup on the axle rises and falls. */
    val bob get() = top - low
}
