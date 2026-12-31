package org.navgurukul.geometry.core.learn

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

fun sigmoid(x: Double) = 1 / (1 + exp(-x))
fun logit(p: Double) = ln(p / (1 - p))
/** Chance that a standard normal is below [z]. */
fun phi(z: Double): Double {
    val t = 1 / (1 + 0.2316419 * abs(z))
    val tail = 0.3989422804 * exp(-z * z / 2) * t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))))
    return if (z >= 0) 1 - tail else tail
}

/** One thing a learner did that says something about what they know. */
data class Evidence(
    val topic: String, val family: String, val difficulty: Double, val correct: Boolean, val ms: Long, val hints: Int = 0,
    /** What each wrong rule would have answered here, by bug id, and what the learner answered. Same text form for all. */
    val given: String? = null, val rightAnswer: String? = null, val bugAnswers: Map<String, String> = emptyMap(),
    /** Chance of being right without knowing, e.g. 0.25 for four choices. */
    val guess: Double = 0.0,
    /** How sure the learner said they were, 0 to 1, when asked. */
    val sure: Double? = null,
    /** Unaided and unlike the practice. Used to judge how well a way of teaching worked. */
    val probe: Boolean = false,
    /** How the figure looked, when the question was about one: Look.of(…) of what was really drawn. */
    val look: Look? = null,
    /** How deep one must think to answer, 1 to 4 (see [Depth]). */
    val stage: Int? = null,
    /** Degrees a figure had to be turned in the mind to answer. */
    val turned: Double? = null,
) {
    /** The same without what is no number at all, such as the look of a broken figure: one of those would spoil every belief it touched. */
    internal fun clean(hard: () -> Double) = if (ms >= 0 && listOfNotNull(difficulty, guess, sure, turned).all { it.isFinite() } && look?.all?.all { it.isFinite() } != false) this
        else copy(ms = ms.coerceAtLeast(0), difficulty = if (difficulty.isFinite()) difficulty else hard(), guess = if (guess.isFinite()) guess else 0.0, sure = sure?.takeIf { it.isFinite() }, turned = turned?.takeIf { it.isFinite() }, look = look?.takeIf { l -> l.all.all { it.isFinite() } })
}

/**
 * What one right or wrong answer says, when several beliefs share the blame. [ease] is the log-odds of success they add up
 * to and [unsure] its variance. A belief that moves the log-odds by g per unit then moves by (its variance)·g·[push], and
 * its variance falls by (its variance·g)²·[tight].
 */
internal class Surprise(ease: Double, unsure: Double, guess: Double, correct: Boolean) {
    private val know = sigmoid(ease); private val p = (guess + (1 - guess) * know).coerceIn(1e-4, 1 - 1e-4)
    // The slope is what makes a lucky guess count for little.
    private val slope = (1 - guess) * know * (1 - know); private val said = slope * slope / (p * (1 - p))
    val push = slope * ((if (correct) 1.0 else 0.0) - p) / (p * (1 - p)) / (1 + said * unsure)
    val tight = said / (1 + said * unsure)
}

/**
 * What the app believes about one topic for one learner: ability with an honest uncertainty (a Kalman-style update of a
 * logistic model), and how fast it fades (a power curve whose half-life grows when something is recalled after a gap).
 */
data class Skill(
    val ability: Double = -1.0, val spread: Double = 1.4, val days: Double = 0.0, val last: Double = Double.NaN,
    val tries: Int = 0, val right: Int = 0,
    /** Correct without help after at least [GAP] days away: the only thing the app calls remembered. */
    val kept: Int = 0,
) {
    fun recall(now: Double) = if (last.isNaN() || days <= 0) 1.0 else (1 + 19.0 / 81 * (now - last).coerceAtLeast(0.0) / days).pow(-0.5)
    fun at(now: Double) = ability + FADE * ln(recall(now).coerceAtLeast(0.05))
    fun chance(now: Double, hard: Double, guess: Double = 0.0): Double {
        // Averages over the uncertainty rather than trusting the middle value.
        val m = (at(now) - hard) / sqrt(1 + Math.PI * spread / 8)
        return guess + (1 - guess) * sigmoid(m)
    }
    /** How sure the app is that ability is above [level]. */
    fun sureAbove(now: Double, level: Double) = phi((at(now) - level) / sqrt(spread))

    /** Teaching is meant to change what someone knows, so the app becomes a little hopeful and much less sure. */
    fun taught() = copy(ability = ability + 0.25, spread = (spread + 0.45).coerceAtMost(2.0))

    /** [murk] is how unsure the app is about [hard] itself: a look, a turn or a depth it cannot yet price. The murkier, the less the answer says about the topic. */
    fun after(e: Evidence, hard: Double, now: Double, memory: Double, murk: Double = 0.0): Skill {
        val r = recall(now); val here = at(now)
        val know = sigmoid(here - hard); val p = e.guess + (1 - e.guess) * know
        val y = if (!e.correct) 0.0 else (1 - 0.25 * e.hints).coerceAtLeast(0.25)
        val weight = if (e.hints > 0) 0.7 else 1.0
        // The slope is what makes a lucky guess count for little.
        val slope = (1 - e.guess) * know * (1 - know)
        val says = weight * slope * slope / (p * (1 - p)).coerceAtLeast(1e-4); val share = 1 / (1 + says * (spread + murk)); val v = spread - spread * spread * says * share
        // Getting it right after a gap shows the fading was not real loss, so ability starts again from its full value.
        val moved = ((if (e.correct) ability - (ability - here) * 0.15 * e.hints.coerceAtMost(3) else here) + spread * share * weight * slope * (y - p) / (p * (1 - p)).coerceAtLeast(1e-4)).coerceIn(-4.0, 5.0)
        val gap = if (last.isNaN()) 0.0 else now - last
        val unaided = e.correct && e.hints == 0
        val held = when {
            days <= 0 -> (if (unaided) 1.2 else 0.5) * memory
            unaided -> days * (1 + exp(2.1) * days.pow(-0.2) * (exp(1.4 * (1 - r)) - 1))
            e.correct -> days
            else -> maxOf(0.3, minOf(days, 0.6 * days.pow(0.6)))
        }
        return Skill(moved, (v + 0.03).coerceIn(0.08, 2.0), held.coerceAtMost(720.0), now, tries + 1, right + if (e.correct) 1 else 0,
            kept + if (unaided && gap >= GAP) 1 else 0)
    }

    companion object { const val FADE = 1.6; const val GAP = 0.6 }
}
