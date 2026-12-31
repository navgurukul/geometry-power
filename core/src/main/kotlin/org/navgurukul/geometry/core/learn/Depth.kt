package org.navgurukul.geometry.core.learn

/**
 * How deeply someone thinks about a topic (after van Hiele), as chances over four stages:
 * 1 LOOKS "it is a square because it looks like one"; 2 PROPERTIES "it has four equal sides and square corners";
 * 3 LINKS "so every square is a rectangle"; 4 PROOF "it must be so, because…".
 */
data class Depth(val chances: List<Double> = START, val seen: Int = 0,
    /** For each stage: if that is where they are, how much better they must know the topic than the app's middling belief says. A shallow thinker who gets this much right must know it well, and the other way round. */
    private val know: List<Double> = List(4) { 0.0 }) {
    /** The deepest stage they have more likely than not reached. */
    val at: Int get() = (PROOF downTo LOOKS).first { it == LOOKS || sureAtLeast(it) >= 0.5 }
    fun sureAtLeast(stage: Int) = chances.drop((stage - 1).coerceIn(0, 4)).sum()
    /** Logits lost, on average, on a question that needs stage [need]. */
    fun bite(need: Double) = chances.indices.sumOf { chances[it] * bite(need, it + 1) }
    /** How unsure the app is about [bite]. */
    fun doubt(need: Double): Double { val m = bite(need); return chances.indices.sumOf { val d = bite(need, it + 1) - m; chances[it] * d * d } }

    /** [ease] is how likely (in logits) someone deep enough was to be right, [unsure] the variance of that. */
    fun after(e: Evidence, ease: Double = 1.0, unsure: Double = 1.0, need: Double = e.stage?.toDouble() ?: 0.0): Depth {
        if (e.stage == null || e.hints > 0) return this
        val s = chances.mapIndexed { i, c -> val p = e.guess + (1 - e.guess) * sigmoid((ease + know[i] - bite(need, i + 1)) / Math.sqrt(1 + Math.PI * unsure / 8)); c * if (e.correct) p else 1 - p }
        // Each stage explains the answer in its own way: too deep a question, or too little known. Both stories are kept up to date.
        val all = unsure * Surprise(ease - bite(need), unsure + doubt(need), e.guess, e.correct).push
        val k = know.mapIndexed { i, v -> 0.97 * v + unsure * Surprise(ease + v - bite(need, i + 1), unsure, e.guess, e.correct).push - all }; val mid = k.indices.sumOf { k[it] * chances[it] }
        // People change, so a little of what was believed always fades back to the usual start.
        return Depth(norm(s).mapIndexed { i, c -> 0.99 * c + 0.01 * START[i] }, seen + 1, k.map { (it - mid).coerceIn(-4.0, 4.0) })
    }
    /** People deepen with teaching, a little at a time. */
    fun rise(by: Double) = copy(chances = chances.mapIndexed { i, c -> c * (if (i < 3) 1 - by else 1.0) + if (i > 0) chances[i - 1] * by else 0.0 })

    /** The same evidence, read with what other topics suggest: someone who proves things about lines will not start at looks for triangles. [others] come with how closely each is tied to this one. */
    fun leaning(others: List<Pair<Depth, Double>>): Depth {
        val ws = others.map { (d, w) -> w * d.seen / (d.seen + 4.0) }; val sum = ws.sum(); if (sum <= 0) return this
        val said = (0..3).map { i -> others.indices.sumOf { ws[it] * blur(others[it].first.chances)[i] } / sum }; val a = 0.85 * sum / (sum + 0.7)
        return copy(chances = norm(chances.mapIndexed { i, c -> c / START[i] * ((1 - a) * START[i] + a * said[i]) }))
    }

    internal fun numbers() = chances + know + seen.toDouble()

    companion object {
        internal fun of(v: List<Double>) = Depth(v.take(4), v[8].toInt(), v.subList(4, 8))
        const val LOOKS = 1; const val PROPERTIES = 2; const val LINKS = 3; const val PROOF = 4
        /** Logits lost for each stage a question lies above the learner. A guess. */
        const val BITE = 1.5
        // Most middle school students are reported at the first stage, or the second at most. The exact split is a guess.
        val START = listOf(0.45, 0.33, 0.16, 0.06)
        private fun bite(need: Double, stage: Int) = BITE * (need - stage).coerceAtLeast(0.0)
        private fun norm(v: List<Double>) = v.map { maxOf(it, 1e-4) }.let { s -> val t = s.sum(); s.map { it / t } }
        private fun blur(c: List<Double>) = c.indices.map { i -> 0.7 * c[i] + 0.15 * (c.getOrNull(i - 1) ?: c[i]) + 0.15 * (c.getOrNull(i + 1) ?: c[i]) }
    }
}
