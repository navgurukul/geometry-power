package org.navgurukul.geometry.core.learn

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * What an eye can judge. [start] is a typical miss, [least] and [most] bound how far off still counts as right, all as shares; [floor] is the least slack in degrees or units.
 * For angles, adults miss by about 0.2 and nine-year-olds by far more (docs/topics/g03-measure.md), so a new learner starts wide. [most] keeps what counts as right honest all the same: 12° at a right angle, or a corner of 70° would pass for a square one; about a quarter
 * of a length, 30% of an area and 35% of what something holds, or "good eye" would be said of a guess that anyone can see is wrong.
 */
enum class Sense(val word: String, val start: Double, internal val least: Double, internal val most: Double, internal val floor: Double) {
    ANGLE("angles", 0.25, 0.06, 0.12, 3.0), LENGTH("lengths", 0.15, 0.08, 0.22, 0.0), AREA("areas", 0.20, 0.10, 0.26, 0.0), VOLUME("volumes", 0.30, 0.15, 0.30, 0.0)
}

/**
 * How one learner's eye leans, and how far its guesses spread: a normal model of the log error, all unknown. For angles the error is taken
 * against the distance to the nearest straight line plus 10°, because 5° off is a lot at 10° or 175° and little at 90°. An eye also bends towards 90°,
 * or away from it, so angles have a second number, [bend], learned together with [bias] from the same guesses.
 */
data class Gauge(val sense: Sense, private val m: Double = 0.0, private val k: Double = firmness(sense), private val a: Double = 3.0, private val b: Double = 3 * sense.start * sense.start, val seen: Int = 0,
                 /** Angles only. Above 0 when corners look nearer to 90° than they are: small ones too big, wide ones too small. Below 0, the other way. */
                 val bend: Double = 0.0, private val kx: Double = 0.0, private val kb: Double = BEND) {
    /** Above 0 when they see things as bigger than they are. 0.1 is about a tenth. For one size of angle ask [lean]. */
    val bias get() = m
    val spread get() = sqrt(b / a)
    /** How far off, as a share, they usually are at [truth]. */
    fun lean(truth: Double) = m + bend * side(sense, truth)
    /** How unsure the lean still is where the bend counts [h], as a share of the spread, squared. */
    private fun doubt(h: Double) = (kb - 2 * h * kx + h * h * k) / (k * kb - kx * kx)

    fun after(said: Double, truth: Double): Gauge {
        // A wild number is a slip of the finger, not of the eye, so it counts as a large miss and no more.
        val h = side(sense, truth); val x = (miss(sense, said, truth) - lean(truth)).coerceIn(-3.5 * spread - 0.1, 3.5 * spread + 0.1)
        // Eyes improve with practice, so only the last 20 or so really count. What goes is replaced by a new learner's doubt, or a run of equal corners would wear the bend away.
        val old = minOf(1.0, 20 / k); val k0 = k * old + firmness(sense) * (1 - old); val kx0 = kx * old; val kb0 = kb * old + BEND * (1 - old); val a0 = minOf(a, 12.0); val b0 = b * a0 / a
        val det = k0 * kb0 - kx0 * kx0; val toM = (kb0 - h * kx0) / det; val toBend = (h * k0 - kx0) / det; val q = 1 + toM + h * toBend
        return copy(m = m + x * toM / q, k = k0 + 1, a = a0 + 0.5, b = b0 + 0.5 * x * x / q, seen = seen + 1, bend = bend + x * toBend / q, kx = kx0 + h, kb = kb0 + h * h)
    }
    /** How far from [truth] an honest estimate by this learner may be. */
    fun slack(truth: Double): Double { val s = (0.5 * abs(lean(truth)) + 1.5 * spread).coerceIn(sense.least, sense.most)
        return if (sense == Sense.ANGLE) maxOf(s * size(truth), sense.floor) else abs(truth) * (exp(s) - 1) }
    /** How far apart choices must be for this eye to tell them apart. */
    fun gap(truth: Double) = 2 * slack(truth)
    /** For the learner, once it is really so. */
    fun note(): String? { if (seen < 6) return null
        /** Their lean at one size when it is clear, else 0. */
        fun clear(h: Double): Double { val x = m + bend * h; return if (abs(x) < 0.04 || abs(x) < 2.2 * spread * sqrt(doubt(h))) 0.0 else x }
        fun how(x: Double) = "${if (abs(x) < 0.15) "a little " else ""}'${if (x > 0) "bigger" else "smaller"}'"
        val all = clear(0.0); if (sense != Sense.ANGLE) return if (all == 0.0) null else "You often see ${sense.word} as ${how(all)} than they are."
        val small = clear(TYPICAL); val wide = clear(-TYPICAL)
        return when { small * wide > 0 -> "You often see angles as ${how(all.takeIf { it != 0.0 } ?: small)} than they are."; small * wide < 0 -> "You often see small angles as ${how(small)} than they are, and wide ones as ${how(wide)}."
            small != 0.0 -> "You often see small angles as ${how(small)} than they are."; wide != 0.0 -> "You often see wide angles as ${how(wide)} than they are."; else -> null } }
    /** After "That's not me": less of a lean, and much less sure of it. */
    fun doubted() = copy(m = m * 0.4, k = 2.0, seen = 0, bend = bend * 0.4, kx = 0.0, kb = BEND)
    internal fun numbers() = listOf(m, k, a, b, seen.toDouble()) + if (sense == Sense.ANGLE) listOf(bend, kx, kb) else emptyList()

    companion object {
        /** How firmly a new learner is thought to have no bend, and how much it counts at a small or a wide angle (40° or 140°). */
        private const val BEND = 3.0; private const val TYPICAL = 0.77
        private fun firmness(s: Sense) = if (s == Sense.ANGLE) 2.0 else 0.5
        fun fresh(s: Sense, p: Params = Params()): Gauge { val v = p.eye["${s.name}.spread"] ?: s.start; return Gauge(s, p.eye[s.name] ?: 0.0, b = 3 * v * v, bend = p.eye["${s.name}.bend"] ?: 0.0) }
        /** Reads five numbers, or eight; a save from before eyes could bend has five. Null when they make no sense. */
        internal fun of(s: Sense, v: List<Double>): Gauge? = if (v.size !in setOf(5, 8) || v.take(4).drop(1).any { it <= 0 }) null else Gauge(s, v[0], v[1], v[2], v[3], v[4].toInt()).let { g -> if (v.size == 8 && v[7] > 0 && v[1] * v[7] - v[6] * v[6] > 1e-6) g.copy(bend = v[5], kx = v[6], kb = v[7]) else g }
        /** How much the bend counts at an angle: 1 near 0°, nothing at 90°, −1 near 180°. Nothing is known beyond that. */
        private fun side(s: Sense, deg: Double) = if (s != Sense.ANGLE || abs(deg) > 180) 0.0 else cos(deg * PI / 180)
        private fun size(deg: Double) = norm180(deg).let { 10 + minOf(it, 180 - it) }
        private fun norm180(d: Double) = ((d % 180) + 180) % 180
        /** The error as a share: 0 is exact, above 0 is too big. */
        fun miss(s: Sense, said: Double, truth: Double) = (if (s == Sense.ANGLE) (said - truth) / size(truth) else ln(said.coerceAtLeast(1e-6) / truth.coerceAtLeast(1e-6))).coerceIn(-1.5, 1.5)
    }
}

/**
 * What it costs this learner to turn a figure in the mind: time per degree (a straight line, as in the classic
 * experiments) and mistakes per degree (logits). Degrees are taken the short way round.
 */
data class Turning(
    /** Seconds with no turning, and seconds more for each 100°. */
    val base: Double = 5.0, val rate: Double = 2.0,
    private val vb: Double = 6.0, private val vr: Double = 2.5, private val vbr: Double = 0.0,
    /** Logits lost for each 100°. */
    val slip: Double = 0.3, private val vs: Double = 0.2, val seen: Int = 0, private val usual: Double = 0.9,
) {
    /** Milliseconds this much turning adds for them. */
    fun cost(deg: Double) = rate * short(deg) * 1000
    /** Logits this much turning costs them. */
    fun load(deg: Double) = slip * short(deg)
    fun doubt(deg: Double) = vs * short(deg) * short(deg)
    /** Whether tracing paper should be offered: turning is slow for them, or goes wrong. */
    val helps get() = seen >= 4 && (rate > 3.5 || load(120.0) > 0.8)

    fun after(deg: Double, ms: Long, correct: Boolean, ease: Double = 1.0, unsure: Double = 1.0, guess: Double = 0.0): Turning {
        val x = short(deg); val s = Surprise(ease - slip * x, unsure + vs * x * x, guess, correct)
        // As in Sight: only turning more or less than usual can tell turning from knowing.
        val mid = usual + 0.05 * (x - usual); val apart = x - mid
        val next = copy(slip = (slip - vs * apart * s.push).coerceIn(-0.2, 3.0), vs = vs - vs * vs * apart * apart * s.tight + 0.001, seen = seen + if (x > 0.1) 1 else 0, usual = mid)
        if (!correct) return next   // wrong answers say nothing about how long turning takes
        val t = ms.coerceIn(300, 120_000) / 1000.0; val say = base + rate * x
        // Thinking times spread in proportion to their size; a long pause is probably not thinking.
        val noise = (0.35 * maxOf(say, 1.0)).let { it * it }; val miss = (t - say).coerceIn(-2.5 * sqrt(noise), 2.5 * sqrt(noise))
        val gb = vb + vbr * x; val gr = vbr + vr * x; val q = gb + gr * x + noise
        return next.copy(base = (base + gb / q * miss).coerceIn(0.5, 60.0), rate = (rate + gr / q * miss).coerceIn(0.0, 15.0), vb = vb - gb * gb / q + 0.02, vbr = vbr - gb * gr / q, vr = vr - gr * gr / q + 0.01)
    }
    fun note(): String? = if (helps) "Turning a figure in your head is hard work for you. Tracing paper helps." else null
    internal fun numbers() = listOf(base, rate, vb, vr, vbr, slip, vs, seen.toDouble(), usual)

    companion object {
        fun fresh(p: Params = Params()) = Turning(p.turning["base"] ?: 5.0, p.turning["rate"] ?: 2.0, slip = p.turning["slip"] ?: 0.3)
        internal fun of(v: List<Double>) = Turning(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7].toInt(), v[8])
        /** Hundreds of degrees, the short way round. */
        fun short(deg: Double) = (((deg % 360) + 360) % 360).let { minOf(it, 360 - it) } / 100
    }
}
