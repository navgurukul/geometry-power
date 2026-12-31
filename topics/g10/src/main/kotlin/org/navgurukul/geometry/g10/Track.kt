package org.navgurukul.geometry.g10

import org.navgurukul.geometry.core.geo.P
import kotlin.math.abs
import kotlin.random.Random

// The rules of Parcel from the Train. The track is dead straight. The lamp stands beside it. All angles are between the track ahead and the way to the lamp, in whole degrees.
//
// The drone flies along the line of sight, but only as far as the train has run since the mark. The corner at the launch lies outside the triangle mark, launch, lamp, so it is the mark corner
// and the lamp corner together. The two sides that meet at the launch match when those two corners match: launch at double. If the drone waits at the mark instead, the matching sides meet there.

/** One lamp beside the track: [off] km from it. Places on the track are km from the point nearest the lamp, growing the way the train runs. */
internal class Line(val off: Double) {
    fun place(deg: Double) = -off / tanOf(deg)
    fun away(deg: Double) = off / sinOf(deg)
    fun run(from: Double, to: Double) = place(to) - place(from)
}

/** A round. [clear] are the stretches, in degrees, where the lamp can be seen. With [mark] given, only the launch is to be chosen. [waiting]: the drone gets off at the mark, and is radioed how far to fly. */
internal class Round(val level: Int, val clear: List<IntRange>, val mark: Int? = null, val waiting: Boolean = false, near: Double = 6.0) {
    fun seen(deg: Int) = clear.any { deg in it }
    val first get() = clear.first().first; val last get() = clear.last().last
    /** The launch that would match, seen or not; null when it is no whole number. */
    fun match(m: Int): Int? = if (waiting) (if (m % 2 == 0) 90 + m / 2 else null) else 2 * m
    val plans: List<Pair<Int, Int>> = (mark?.let { listOf(it) } ?: clear.flatten()).mapNotNull { m -> match(m)?.takeIf { seen(it) && seen(m) && it > m }?.let { m to it } }
    /** The lamp is a round number of km from where the drone of the first plan takes off. Nobody is told. */
    val line: Line = plans.firstOrNull().let { p -> Line(near * sinOf((p?.let { if (waiting) it.first else it.second } ?: 60).toDouble())) }
    fun trip(m: Int, s: Int) = Trip(this, m, s)
}
/** What happens when the mark is made at [m] and the drone sent at [s]. */
internal class Trip(val round: Round, val m: Int, val s: Int) {
    val run = round.line.run(m.toDouble(), s.toDouble())
    /** How far the lamp is from where the drone takes off. */
    val need = round.line.away((if (round.waiting) m else s).toDouble())
    val hit = round.match(m) == s
    /** The two corners that must match: at the mark (or the launch) and at the lamp. */
    val here = if (round.waiting) 180 - s else m; val lamp = s - m
    val over get() = run - need
}

internal object Rounds {
    /** Checked by hand and by script: only 34 → 68 and 35 → 70 work. */
    fun classic(level: Int = 3) = Round(level, listOf(18..23, 31..35, 50..57, 68..80), near = 6.0)
    const val LAST = 6
    fun make(r: Random, level: Int): Round { val near = (6 + r.nextInt(19)) / 2.0
        if (level <= 1) return Round(1, listOf(8..88), mark = r.nextInt(12, 43), near = near)
        val wait = level == 4; val k = when (level) { 2 -> 2; 4 -> 3; else -> 3 + r.nextInt(2) }
        repeat(200) { var d = r.nextInt(12, 23); val w = ArrayList<IntRange>(); repeat(k) { val l = r.nextInt(4, 9); w += d..d + l; d += l + r.nextInt(8, 19) }
            if (wait) { val a = r.nextInt(100, 119); w[k - 1] = a..a + r.nextInt(4, 9) }
            if (w.last().last > (if (wait) 140 else 88) || w.zipWithNext().any { (a, b) -> a.last + 5 > b.first }) return@repeat
            val b = Round(level, w, waiting = wait, near = near); if (b.plans.size in 1..3) return b }
        return if (wait) Round(4, listOf(20..26, 40..46, 104..112), waiting = true, near = near) else if (level == 2) Round(2, listOf(20..26, 46..53), near = near) else classic(level)
    }
}

/** Level five. The lamp is out tonight, but the guard's old notes tell where the lamp stood from six posts. One pair of them tells how far off it is. */
internal class Notes(val angles: List<Int>, val line: Line) {
    val pair: Pair<Int, Int> = angles.indices.flatMap { i -> angles.indices.map { i to it } }.single { (i, j) -> angles[j] == 2 * angles[i] }
    /** The km post at each note, one decimal. */
    val posts: List<Double> = angles.map { Math.round((line.place(it.toDouble()) - line.place(angles.first().toDouble()) + 20) * 10) / 10.0 }
    /** Flying from the later note as far as the train ran between the two. */
    fun over(i: Int, j: Int) = line.run(angles[i].toDouble(), angles[j].toDouble()) - line.away(angles[j].toDouble())
    companion object { fun make(r: Random): Notes { repeat(400) { val m = r.nextInt(15, 41); val all = sortedSetOf(m, 2 * m); while (all.size < 6) { val x = r.nextInt(12, 84); if (all.all { abs(it - x) >= 5 }) all += x }
        val l = all.toList(); if (l.count { 2 * it in all } == 1) return Notes(l, Line((6 + r.nextInt(13)) / 2.0 * sinOf(2.0 * m))) }; return Notes(listOf(14, 21, 33, 48, 66, 79), Line(5.0)) } }
}

/** Level six. The learner lays three tunnels over the track so that one plan is left for Ella, and only one. */
internal object Tunnels { val LENGTHS = listOf(14, 12, 10); val VIEW = 16..80; val START = listOf(20, 40, 62)
    /** Every plan still open. */
    fun plans(starts: List<Int>): List<Pair<Int, Int>> { fun dark(d: Int) = starts.indices.any { d in starts[it] until starts[it] + LENGTHS[it] }
        return VIEW.filter { 2 * it in VIEW && !dark(it) && !dark(2 * it) }.map { it to 2 * it } }
    fun clear(starts: List<Int>): List<IntRange> { val out = ArrayList<IntRange>(); var from = -1; for (d in VIEW.first..VIEW.last + 1) { val lit = d in VIEW && starts.indices.none { d in starts[it] until starts[it] + LENGTHS[it] }; if (lit && from < 0) from = d; if (!lit && from >= 0) { out += from until d; from = -1 } }; return out }
    /** Moves one tunnel, never over another or off the view. */
    fun move(starts: List<Int>, i: Int, to: Int): List<Int> { val at = to.coerceIn(VIEW.first, VIEW.last + 1 - LENGTHS[i]); val next = starts.toMutableList().also { it[i] = at }; val by = next.indices.sortedBy { next[it] }; return if (by.zipWithNext().any { (a, b) -> next[a] + LENGTHS[a] > next[b] }) starts else next }
}

/** The triangle of a trip for drawing: mark, launch and lamp in km, the train running up the page and the lamp to its right. */
internal fun Round.points(m: Int, s: Int): Triple<P, P, P> = Triple(P(0.0, line.place(m.toDouble())), P(0.0, line.place(s.toDouble())), P(line.off, 0.0))
