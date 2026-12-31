package org.navgurukul.geometry.core.learn

import org.navgurukul.geometry.core.geo.P
import kotlin.math.exp

/** What a drag seems to be for. After the ways of dragging seen by Arzarello and others (2002). */
enum class Drag {
    /** Roaming, to see what happens. */ WANDERING,
    /** Back and forth over the same places, to see whether something holds. */ TESTING,
    /** Straight to a place, slowing down to land on it. */ AIMING,
    /** Much time, little movement. */ STUCK,
    /** Hardly moved. */ STILL
}

/** Reads one drag from its path alone. A hint for when to nudge and when to stay quiet; never shown, never a verdict. */
data class Hand(val chances: List<Double>) {
    val most get() = Drag.entries[chances.indices.maxBy { chances[it] }]
    fun chance(d: Drag) = chances[d.ordinal]

    companion object {
        /** [trail] holds (milliseconds, x, y). [size] is the width of the play area in the same units as x and y. */
        fun read(trail: List<Triple<Number, Number, Number>>, size: Double = 320.0): Hand {
            val ps = trail.map { P(it.second, it.third) / size }; val ts = trail.map { it.first.toDouble() / 1000 }
            if (ps.size < 2) return Hand(listOf(0.01, 0.01, 0.01, 0.01, 0.96))
            val time = (ts.last() - ts.first()).coerceAtLeast(0.02); val path = ps.zipWithNext { a, b -> a far b }.sum(); val span = maxOf(ps.maxOf { it.x } - ps.minOf { it.x }, ps.maxOf { it.y } - ps.minOf { it.y })
            // The path in even steps, so slow and fast parts count the same, with the time each step ended.
            val step = 0.03; val way = ArrayList<P>().apply { add(ps[0]) }; val at = ArrayList<Double>().apply { add(ts[0]) }
            for (i in ps.indices) if (ps[i] far way.last() >= step) { way += ps[i]; at += ts[i] }
            val legs = way.zipWithNext { a, b -> b - a }
            val straight = if (path < 1e-9) 0.0 else (ps.first() far ps.last()) / path
            val back = legs.zipWithNext().count { (a, b) -> (a dot b) < -0.4 * a.len * b.len }.toDouble()
            // How much of the way goes over ground covered before.
            val again = if (way.size < 8) 0.0 else way.indices.count { i -> (0 until i - 5).any { way[it] far way[i] < 1.2 * step } } / (way.size - 6.0).coerceAtLeast(1.0)
            // Time spent not getting anywhere.
            val idle = at.zipWithNext { a, b -> (b - a).takeIf { it > 0.45 } ?: 0.0 }.sum().let { (it + (ts.last() - at.last())) / time }
            val lands = if (legs.size < 4) 0.5 else { val cut = legs.size * 2 / 3; val early = (at[cut] - at[0]) / cut; val late = (at.last() - at[cut]) / (legs.size - cut); (late / (early + late).coerceAtLeast(1e-6)) }
            val long = (time / 4).coerceAtMost(1.5); val tiny = exp(-span / 0.05); val roam = (path / 1.2).coerceAtMost(1.5)
            val s = doubleArrayOf(
                0.6 + 2.2 * roam - 2.5 * straight - 3.5 * again - 1.5 * idle - 3 * tiny,
                -0.6 + 4.0 * again + 0.7 * minOf(back, 4.0) - 2.0 * straight - 2.0 * idle - 3 * tiny,
                -1.6 + 4.5 * straight + 1.5 * (lands - 0.5) - 0.8 * minOf(back, 3.0) - 1.5 * roam - 1.5 * idle * long - 3 * tiny,
                -2.4 + 3.5 * idle * long + 1.2 * long - 1.2 * roam - 3.0 * (span - 0.1).coerceAtLeast(0.0),
                -2.5 + 6.0 * tiny - 2.6 * long)
            val top = s.max(); val e = s.map { exp((it - top) * 1.3) + 0.005 }; val sum = e.sum(); return Hand(e.map { it / sum })
        }
    }
}
