package org.navgurukul.geometry.core.learn

import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.l
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

// What surrounds the learner: how long they are likely to stay this time, and whether the phone is being shaken about.
// None of it goes into the log or into a saved copy: the hours someone keeps are nobody else's business.

/** One stay in the app: the hour of the day it began (0 to 23) and how long it lasted. */
data class Sitting(val hour: Int, val minutes: Double)

/** How much longer this sitting will last: a guess with an honest spread. The logarithm of a whole sitting is taken as normal with middle [m] and spread [s]; [gone] minutes of it are over. */
class Stay(private val m: Double, private val s: Double, val gone: Double = 0.0) {
    private fun lasts(t: Double) = phi(((m - ln(t.coerceAtLeast(0.01))) / s).coerceAtLeast(-4.0))
    /** The chance of at least [minutes] more. */
    fun room(minutes: Double) = (lasts(gone + minutes) / lasts(gone)).coerceIn(0.0, 1.0)
    /** They will stay at least this many minutes more, with this [chance]. */
    fun sure(chance: Double): Double { var lo = 0.0; var hi = 240.0; repeat(24) { val x = (lo + hi) / 2; if (room(x) > chance) lo = x else hi = x }; return (lo + hi) / 2 }
    val usual get() = sure(0.5)
}

/**
 * A learner's own habit of staying. Sittings that began near this hour count in full, those at other times a little, old ones less and less.
 * With few sittings the guess leans on how long they stay at any hour, and with none at all on a plain "some minutes, who knows".
 */
data class Around(val sittings: List<Sitting> = emptyList()) {
    /** [hour] runs from 0 to 24 with fractions; [gone] is how many minutes of this sitting are already over. */
    fun stay(hour: Double, gone: Double = 0.0): Stay {
        val xs = sittings.map { ln(it.minutes) }; val old = xs.indices.map { AGE.pow(xs.size - 1 - it) }; val near = sittings.map { nearness(it.hour + 0.5, hour) }
        val n0 = old.sum(); val all = (START * 1.5 + xs.indices.sumOf { old[it] * xs[it] }) / (1.5 + n0)
        val w = xs.indices.map { old[it] * near[it] }; val n = w.sum(); val m = (all * 1.5 + xs.indices.sumOf { w[it] * xs[it] }) / (1.5 + n)
        val v = (2 * WIDE * WIDE + xs.indices.sumOf { w[it] * (xs[it] - m) * (xs[it] - m) }) / (2 + n)
        // The next sitting varies as sittings do, and on top of that the app may be wrong about the middle.
        return Stay(m, sqrt(v + v / (1.5 + n)), gone.coerceAtLeast(0.0))
    }
    /** Glances of a few seconds are not sittings, and a phone left lying open is no four-hour lesson. */
    fun after(hour: Int, minutes: Double) = if (!minutes.isFinite() || minutes < 0.3) this else copy(sittings = (sittings + Sitting(hour.mod(24), minutes.coerceIn(0.5, 120.0))).takeLast(80))
    /** For the learner, in plain words, once there have been enough sittings near this hour to say it. */
    fun note(hour: Double): String? { if (sittings.count { nearness(it.hour + 0.5, hour) > 0.5 } < 5) return null; val t = Math.round(stay(hour).usual).toInt().coerceAtLeast(1)
        return "At this time of day you often stay about '${if (t == 1) "a minute" else "$t minutes"}'. I pick things that fit." }
    /** The learner says that is not so: what was seen near this hour is dropped. */
    fun forget(hour: Double) = copy(sittings = sittings.filter { nearness(it.hour + 0.5, hour) <= 0.5 })

    fun json() = Json.write(mapOf("v" to 1, "s" to sittings.map { listOf(it.hour, Math.round(it.minutes * 10) / 10.0) }))

    companion object {
        /** Before anything is known: about eight minutes, give or take a factor of two or three. A guess. */
        private val START = ln(8.0); private const val WIDE = 0.9; private const val AGE = 0.97
        private fun Double.pow(n: Int) = Math.pow(this, n.toDouble())
        private fun nearness(a: Double, b: Double): Double { val d = abs(a - b).mod(24.0).let { minOf(it, 24 - it) }; return 0.08 + 0.92 * exp(-d * d / (2 * 1.7 * 1.7)) }
        /** A damaged file only means the app has to learn the habit again. */
        fun read(json: String): Around? = try { Around(Json.obj(json).l("s").mapNotNull { r -> (r as? List<*>)?.map { (it as? Number)?.toDouble() }?.takeIf { it.size == 2 && it.all { x -> x != null && x.isFinite() && x >= 0 } }?.let { Sitting(it[0]!!.toInt().mod(24), it[1]!!.coerceIn(0.5, 120.0)) } }.takeLast(80)) } catch (_: RuntimeException) { null }
    }
}

/**
 * Whether the phone is being shaken by walking or by a bus, read from the pull of the earth alone. Holding still trembles by less than a fifth of a
 * degree and tilting on purpose is one smooth sweep, but a walk or a road swings the phone back and forth several times in a second.
 * Feed it a reading about 20 times a second. It keeps a chance, moved by each second or so of readings, so one bump decides nothing.
 */
class Shake {
    private class Reading(val ms: Long, val x: Double, val y: Double, val z: Double)
    private val now = ArrayList<Reading>(); private var last = 0L
    var chance = CALM; private set
    val moving get() = chance > 0.75

    /** [roll] and [pitch] in degrees, as in the kit's Tilt. */
    fun hear(ms: Long, roll: Double, pitch: Double) {
        if (!roll.isFinite() || !pitch.isFinite()) return
        val apart = ms - last
        // After a pause the old belief is worth less with every minute, and half a window is worth nothing.
        if (apart !in 0..400) { now.clear(); if (last != 0L) chance = CALM + (chance - CALM) * exp(-apart.coerceAtLeast(0) / 180_000.0) }
        last = ms; val r = roll * PI / 180; val p = pitch * PI / 180; now += Reading(ms, -sin(r), cos(r) * sin(p), cos(r) * cos(p))
        if (now.last().ms - now[0].ms < SPAN) return
        if (now.size >= 12) { val l = ln(wobble().coerceAtLeast(0.02)); fun bell(mid: Double, s: Double) = -(l - ln(mid)).let { it * it } / (2 * s * s) - ln(s)
            val stay = 0.92 * chance + 0.08 * (1 - chance); chance = sigmoid(logit(stay) + (bell(1.3, 0.7) - bell(0.1, 1.0)).coerceIn(-3.0, 3.0)).coerceIn(0.01, 0.99) }
        // Windows overlap, so that every reading once has neighbours on both sides.
        now.removeAll { it.ms < ms - 2 * NEAR }
    }

    /** How far, in degrees, the pull swings about its own path, counted in full only when it swings back and forth. */
    private fun wobble(): Double {
        val off = now.filter { it.ms - now[0].ms >= NEAR && now.last().ms - it.ms >= NEAR }.map { a -> val near = now.filter { abs(it.ms - a.ms) <= NEAR }; Triple(a.x - near.sumOf { it.x } / near.size, a.y - near.sumOf { it.y } / near.size, a.z - near.sumOf { it.z } / near.size) }
        fun Triple<Double, Double, Double>.dot(o: Triple<Double, Double, Double>) = first * o.first + second * o.second + third * o.third
        if (off.size < 4) return 0.0
        val main = off.maxBy { it.dot(it) }; val most = main.dot(main); if (most < 1e-12) return 0.0
        var side = 0; var turns = 0; for (o in off) { val k = o.dot(main) / most; if (abs(k) > 0.25) { val s = if (k > 0) 1 else -1; if (side != 0 && s != side) turns++; side = s } }
        return sqrt(off.sumOf { it.dot(it) } / off.size) * 180 / PI * (turns / 3.0).coerceAtMost(1.0).let { it * it }
    }
    companion object { private const val CALM = 0.08; private const val SPAN = 1500L; private const val NEAR = 250L
        /** The same angles from the pull itself, for tests. */
        internal fun angles(x: Double, y: Double, z: Double): Pair<Double, Double> { val g = sqrt(x * x + y * y + z * z); return asin((-x / g).coerceIn(-1.0, 1.0)) * 180 / PI to Math.atan2(y, z) * 180 / PI } }
}

/** This moment, as far as the phone can tell without asking: how long they will likely stay, and whether the phone is on the move. */
class Here(val stay: Stay? = null, val moving: Boolean = false) {
    /** The chance that something [minutes] long would be cut short. */
    fun cut(minutes: Double) = if (stay == null) 0.0 else 1 - stay.room(minutes)
}
