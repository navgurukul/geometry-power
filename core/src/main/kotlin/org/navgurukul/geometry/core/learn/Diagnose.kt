package org.navgurukul.geometry.core.learn

/**
 * Finds which wrong rule is behind wrong answers. Each rule predicts its own answer, so an answer is evidence for the
 * rules that would give it and against the ones that would not. When a wrong rule would give the right answer by luck,
 * the app knows that being right there proves nothing.
 */
object Diagnose {
    private const val HOLDS = 0.80      // someone with the rule answers by it
    private const val OTHER = 0.05      // …or slips to some other particular answer
    private const val CHANCE = 0.04     // someone without it lands on exactly that wrong answer
    private const val RIGHT_ANYWAY = 0.12
    private const val RIGHT = 0.85

    fun update(belief: Double, e: Evidence, bug: String): Double {
        val says = e.bugAnswers[bug] ?: return belief
        val given = e.given ?: return belief
        if (says == e.rightAnswer) return belief
        val ratio = when {
            e.correct -> RIGHT_ANYWAY / RIGHT
            given == says -> HOLDS / CHANCE / maxOf(1, e.bugAnswers.values.count { it == given })
            else -> OTHER / (OTHER + 0.03)
        }
        val o = belief / (1 - belief) * ratio
        return (o / (1 + o)).coerceIn(0.01, 0.98)
    }

    /** Of several problems, the one whose answer would tell the live suspicions apart best. */
    fun <T> mostTelling(problems: List<T>, beliefs: Map<String, Double>, answers: (T) -> Pair<String, Map<String, String>>): T? = problems.maxByOrNull { p ->
        val (right, wrong) = answers(p)
        // Probability mass by answer: the more evenly it is split, the more we learn from seeing which one comes.
        val live = wrong.mapValues { beliefs[it.key] ?: 0.1 }
        val none = live.values.fold(1.0) { a, b -> a * (1 - b) }
        val by = HashMap<String, Double>().apply { put(right, none + 0.05); for ((bug, a) in wrong) merge(a, live.getValue(bug), Double::plus) }
        val sum = by.values.sum()
        by.values.sumOf { val q = it / sum; -q * Math.log(q) }
    }
}
