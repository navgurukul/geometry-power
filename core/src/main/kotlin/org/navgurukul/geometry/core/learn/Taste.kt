package org.navgurukul.geometry.core.learn

import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Learns which ways of teaching work for one learner (Bayesian linear regression with Thompson sampling). It is judged by
 * later unaided answers, never by taps or by what a learner says their "learning style" is.
 */
class Taste(val precision: Array<DoubleArray>, val pull: DoubleArray) {
    /** Where a learner is right now, which changes what helps. */
    data class Now(val novice: Double, val tired: Double, val interest: Double)

    fun mean(): DoubleArray = solve(chol(precision), pull)

    private fun draw(l: Array<DoubleArray>, m: DoubleArray, rng: Random): DoubleArray {
        val z = DoubleArray(SIZE) { gauss(rng) }
        // Solve Lᵀ·x = z, so x has covariance A⁻¹.
        for (i in SIZE - 1 downTo 0) { var v = z[i]; for (k in i + 1 until SIZE) v -= l[k][i] * z[k]; z[i] = v / l[i][i] }
        return DoubleArray(SIZE) { m[it] + CURIOUS * z[it] }
    }

    data class Pick(val approach: Approach, val chance: Double, val x: DoubleArray)

    /** [stale] holds a cost for approaches used just now. The chance of the choice is kept, so logs can be judged fairly later. */
    fun choose(topic: String, all: List<Approach>, now: Now, params: Params, stale: Map<String, Double>, rng: Random, depth: Int? = null): Pick {
        require(all.isNotEmpty())
        // Talk two stages above someone is noise to them, so those ways in stay shut. If that is all of them, the lowest is opened.
        val low = all.minOf { it.depth.first }; val options = if (depth == null) all else all.filter { it.depth.first <= maxOf(depth + 1, low) }
        fun fits(a: Approach) = if (depth == null || depth in a.depth || depth + 1 in a.depth) 0.0 else -0.08 * (depth - a.depth.last).coerceAtLeast(1)
        val xs = options.map { features(it, now) }
        val l = chol(precision); val m = solve(l, pull)
        fun best(): Int { val w = draw(l, m, rng); return options.indices.maxBy { i -> dot(w, xs[i]) + (params.approach["$topic|${options[i].id}"] ?: 0.0) + fits(options[i]) - (stale[options[i].id] ?: 0.0) } }
        // One choice in ten is made evenly: it keeps every approach in play and gives the logs clean evidence.
        val at = if (rng.nextDouble() < EVEN) rng.nextInt(options.size) else best()
        var same = 0.0
        repeat(DRAWS) { if (best() == at) same++ }
        return Pick(options[at], (1 - EVEN) * same / DRAWS + EVEN / options.size, xs[at])
    }

    /** [gain] is how much better a later unaided answer was than expected, −1 to 1. */
    fun learn(x: DoubleArray, gain: Double, weight: Double = 1.0): Taste {
        val k = weight / (NOISE * NOISE)
        return Taste(Array(SIZE) { i -> DoubleArray(SIZE) { j -> precision[i][j] + k * x[i] * x[j] } }, DoubleArray(SIZE) { pull[it] + k * x[it] * gain })
    }

    companion object {
        val SIZE = 1 + Trait.entries.size + 5
        const val NOISE = 0.45
        /** How far choices wander from the present best guess. */
        const val CURIOUS = 0.6
        const val DRAWS = 60
        const val EVEN = 0.10
        private const val PRIOR = 1 / (0.15 * 0.15)

        fun fresh(p: Params): Taste {
            val m = DoubleArray(SIZE); Trait.entries.forEach { m[1 + it.ordinal] = p.traits[it.name] ?: 0.0 }
            m[0] = 0.15
            // Where the research is firm: guidance helps beginners, discovery suits those further on, play helps when tired.
            m[SIZE - 4] = 0.10; m[SIZE - 3] = 0.08; m[SIZE - 2] = 0.06; m[SIZE - 1] = 0.04
            return Taste(Array(SIZE) { i -> DoubleArray(SIZE) { j -> if (i == j) PRIOR else 0.0 } }, DoubleArray(SIZE) { m[it] * PRIOR })
        }
        fun features(a: Approach, n: Now) = DoubleArray(SIZE).also { x ->
            x[0] = 1.0; a.traits.forEach { t -> x[1 + t.ordinal] = 1.0 }
            x[SIZE - 5] = n.novice
            if (Trait.GUIDED in a.traits) x[SIZE - 4] = n.novice
            if (Trait.DISCOVER in a.traits) x[SIZE - 3] = 1 - n.novice
            if (Trait.PLAY in a.traits) x[SIZE - 2] = n.tired
            if (Trait.STORY in a.traits) x[SIZE - 1] = n.interest
        }
        fun dot(a: DoubleArray, b: DoubleArray): Double { var s = 0.0; for (i in a.indices) s += a[i] * b[i]; return s }
        fun gauss(r: Random) = sqrt(-2 * Math.log(1 - r.nextDouble())) * Math.cos(2 * Math.PI * r.nextDouble())
        fun chol(a: Array<DoubleArray>): Array<DoubleArray> { val n = a.size; val l = Array(n) { DoubleArray(n) }
            for (i in 0 until n) for (j in 0..i) { var s = a[i][j]; for (k in 0 until j) s -= l[i][k] * l[j][k]; l[i][j] = if (i == j) sqrt(maxOf(s, 1e-9)) else s / l[j][j] }
            return l }
        fun solve(l: Array<DoubleArray>, b: DoubleArray): DoubleArray { val n = b.size; val y = DoubleArray(n)
            for (i in 0 until n) { var s = b[i]; for (k in 0 until i) s -= l[i][k] * y[k]; y[i] = s / l[i][i] }
            for (i in n - 1 downTo 0) { var s = y[i]; for (k in i + 1 until n) s -= l[k][i] * y[k]; y[i] = s / l[i][i] }
            return y }
    }
}
