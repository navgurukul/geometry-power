package org.navgurukul.geometry.core.learn

import kotlin.math.abs
import kotlin.math.ln

/** How it is going, read from pace and results against this learner's own normal. Never shown as a label. */
enum class Flow { SMOOTH, STRETCHED, STUCK, GUESSING, BORED }

/** A small hidden Markov model: five states, nine things it can see (quick, usual or slow × right, wrong or helped). */
data class Mood(val belief: List<Double> = START, val pace: Double = Double.NaN, val sway: Double = 0.5) {
    val flow get() = Flow.entries[belief.indices.maxBy { belief[it] }]
    fun chance(f: Flow) = belief[f.ordinal]

    fun rapid(e: Evidence) = e.ms < 700 || !pace.isNaN() && ln(e.ms.coerceIn(300, 300_000) / 1000.0) - e.difficulty < pace - ln(10.0)

    fun after(e: Evidence): Mood {
        // Time is judged per problem size on a log scale: twice as long means the same for a fast and a slow reader.
        val t = ln(e.ms.coerceIn(300, 300_000) / 1000.0) - e.difficulty
        val z = if (pace.isNaN()) 0.0 else (t - pace) / sway
        val speed = if (z < -1) 0 else if (z > 1) 2 else 1
        val see = speed * 3 + if (!e.correct) 1 else if (e.hints > 0) 2 else 0
        val next = Flow.entries.map { to -> belief.indices.sumOf { belief[it] * MOVE[it][to.ordinal] } * SEEN[to.ordinal][see] }
        val sum = next.sum()
        val p = if (pace.isNaN()) t else pace + 0.12 * (t - pace)
        return Mood(next.map { it / sum }, p, (sway + 0.08 * (abs(t - p) * 1.25 - sway)).coerceIn(0.25, 1.2))
    }

    companion object {
        private val START = listOf(0.45, 0.35, 0.07, 0.05, 0.08)
        private val MOVE = List(5) { i -> List(5) { j -> if (i == j) 0.72 else 0.07 } }
        //                              quick: right wrong help | usual: right wrong help | slow: right wrong help
        private val SEEN = listOf(
            listOf(0.22, 0.03, 0.02, 0.50, 0.08, 0.04, 0.08, 0.02, 0.01),
            listOf(0.04, 0.04, 0.03, 0.24, 0.15, 0.15, 0.16, 0.11, 0.08),
            listOf(0.02, 0.10, 0.04, 0.05, 0.27, 0.14, 0.04, 0.20, 0.14),
            listOf(0.18, 0.55, 0.08, 0.05, 0.08, 0.02, 0.01, 0.02, 0.01),
            listOf(0.62, 0.10, 0.02, 0.18, 0.04, 0.01, 0.02, 0.005, 0.005))
    }
}

/** How well a learner's sureness matches being right. Drives when the app asks for a prediction first. */
data class Sureness(val said: Double = 0.0, val was: Double = 0.0, val count: Int = 0) {
    val over get() = if (count == 0) 0.0 else (said - was) / (count + 4)
    fun after(e: Evidence) = if (e.sure == null) this else Sureness(said * 0.97 + e.sure, was * 0.97 + if (e.correct) 1 else 0, count + 1)
}
