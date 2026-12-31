package org.navgurukul.geometry.g34

import kotlin.math.max
import kotlin.random.Random

/** A pot that tips only when it is full to the brim. Boxes and tents are [a] by [b] on the floor; round ones reach [a] from the middle. Its filling is kept in thirds, so that every sum is whole. Round ones count in 'discs': 1 out from the middle, 1 tall. */
internal data class Pot(val sort: Sort, val a: Int, val h: Int, val b: Int = a, /** Hangs with its tip down. */ val down: Boolean = false, /** Only its slope is written on it. */ val slope: Int = 0) {
    /** Three times floor × height: what a straight pot of these sizes would hold, in thirds. */
    val box get() = 3 * a * b * h
    val thirds get() = when (sort) { Sort.TENT, Sort.CONE -> a * b * h; Sort.BALL -> 4 * a * a * a; Sort.BOWL -> 2 * a * a * a; else -> box }
    val holds get() = thirds / 3
    /** What someone with this wrong rule thinks it holds, in thirds. */
    fun by(rule: String?): Int = when { !sort.pointed || rule == null -> thirds; rule == Bug.NO -> box; rule == Bug.HALF -> box / 2; rule == Bug.SLANT && slope > 0 -> a * b * slope; else -> thirds }
    val round get() = sort.round
    val wide get() = if (round) 2 * a else a
    val tall get() = when (sort) { Sort.BALL -> 2 * a; Sort.BOWL -> a; else -> h } }

/** What happened when it was poured: how many pots tipped, and how much (in thirds) reached the pot where it stopped. */
internal class Pour(val steps: List<Step>, /** What fell on the bell, in thirds. */ val fell: Int, val need: Int) { /** The bell is heavy: it needs every drop. */ val rings get() = fell == need
     class Step(val row: Int, val pot: Int, val got: Int, val tips: Boolean)
    /** The pot where the water stopped. */
    val stuck get() = steps.firstOrNull { !it.tips } }

/** Rows of hanging pots, four and three by turns. A bucket of [amounts] (in thirds) can go to any pot of the first row; a full pot tips into either of the two just below it. With two buckets the ways must meet. */
internal class Clock(val rows: List<List<Pot>>, val amounts: List<Int>, val level: Int, /** Another clock with as many pots in each row and as many buckets: its ways are ours. */ private val like: Clock? = null) {
    fun below(row: Int, i: Int): List<Int> = if (row + 1 >= rows.size) emptyList() else (if (rows[row].size > rows[row + 1].size) listOf(i - 1, i) else listOf(i, i + 1)).filter { it in rows[row + 1].indices }
    val ways: List<List<Int>> by lazy { if (like != null) return@lazy like.ways; fun go(w: List<Int>): List<List<Int>> = if (w.size == rows.size) listOf(w) else below(w.size - 1, w.last()).flatMap { go(w + it) }
        rows[0].indices.flatMap { go(listOf(it)) } }
    /** One way for each bucket. With two, they start apart and end together. */
    val plans: List<List<List<Int>>> by lazy { if (like != null) like.plans else if (amounts.size == 1) ways.map { listOf(it) } else ways.flatMap { u -> ways.filter { v -> meets(u, v) != null }.map { listOf(u, it) } } }
    /** The row where two ways come together, or null when they never do, start together or part again. */
    fun meets(u: List<Int>, v: List<Int>): Int? { val m = u.indices.firstOrNull { u[it] == v[it] } ?: return null; return if (m == 0 || (m until u.size).any { u[it] != v[it] }) null else m }
    /** Pours along [plan], believing [rule] about what the pots hold (null: what is true). A pot too big never tips; one too small spills the rest. */
    fun pour(plan: List<List<Int>>, rule: String? = null): Pour { val steps = ArrayList<Pour.Step>(); val m = if (plan.size == 1) 0 else meets(plan[0], plan[1]) ?: rows.size; val flow = amounts.toIntArray(); var fine = true
        for (r in rows.indices) { val joined = plan.size > 1 && r >= m; for (k in if (joined) listOf(0) else plan.indices) { if (joined && r == m) flow[0] += flow[1]; val i = plan[k][r]; val cap = rows[r][i].by(rule); val tips = flow[k] >= cap && fine; if (flow[k] > 0) steps += Pour.Step(r, i, flow[k], tips); if (!tips) fine = false; flow[k] = minOf(flow[k], cap) }
            if (!fine) return Pour(steps, 0, amounts.sum()) }
        return Pour(steps, if (plan.size == 1 || m < rows.size) flow[0] else 0, amounts.sum()) }
    fun winners(rule: String? = null) = plans.filter { pour(it, rule).rings }

    /** Another pot in that place: one that holds just as much as the bucket when this one does not, and one that does not when it does. */
    fun swapped(row: Int, i: Int, rng: Random): Clock { val was = rows[row][i]; val q = amounts.sum(); var next = was; for (k in 0 until 60) { next = offer(q, rng); if ((next.thirds == q) != (was.thirds == q)) break }; return Clock(rows.mapIndexed { r, l -> if (r == row) l.mapIndexed { j, p -> if (j == i) next else p } else l }, amounts, level, like ?: this) }
    companion object {
        /** Pots by what they hold, in thirds. */
        private fun boxes(): List<Pot> = (1..6).flatMap { a -> (a..6).flatMap { b -> (1..8).map { h -> Pot(Sort.BOX, a, h, b) } } }.filter { it.a * it.b >= 2 }
        private fun tents(): List<Pot> = (2..6).flatMap { a -> (a..6).flatMap { b -> (2..10).map { h -> Pot(Sort.TENT, a, h, b) } } }.filter { it.thirds % 3 == 0 }
        private val ROUNDS: List<Pot> by lazy { ((2..6).flatMap { r -> (1..12).map { h -> Pot(Sort.CAN, r, h) } } + (2..6).flatMap { r -> (2..12).map { h -> Pot(Sort.CONE, r, h) } } + listOf(3, 6).flatMap { listOf(Pot(Sort.BALL, it, 2 * it), Pot(Sort.BOWL, it, it)) }).filter { it.thirds % 3 == 0 && it.holds in 4..220 } }
        private val STRAIGHTS by lazy { boxes().filter { it.holds in 4..150 } }
        private val POINTED by lazy { tents().filter { it.holds in 4..150 } }
        fun shelf(level: Int): List<Pot> = when { level <= 1 -> STRAIGHTS; level == 2 -> STRAIGHTS.filter { it.a in 2..5 } + POINTED; else -> ROUNDS }
        private fun shape(level: Int) = if (level <= 1) listOf(4, 3, 4) else listOf(4, 3, 4, 3)
        /** What stays the same for every clock of a level: worked out once, for a clock may take many tries. */
        private class Frame(level: Int) { val shelf = shelf(level); val by = shelf.groupBy { it.thirds }; val shape = shape(level); val blank = Clock(shape.map { n -> List(n) { Pot(Sort.CAN, 1, 1) } }, List(if (level == 5) 2 else 1) { 1 }, level)
            /** Pots by what a wrong rule takes them to hold. */ val looks = listOf(Bug.NO, Bug.HALF).associateWith { rule -> shelf.filter { it.sort.pointed }.groupBy { it.by(rule) } } }
        private val FRAMES = arrayOfNulls<Frame>(6)
        private fun frame(level: Int) = FRAMES[level] ?: Frame(level).also { FRAMES[level] = it }

        /** Checked by hand: a bucket of 36 discs. */
        val SURE: Clock get() { fun can(r: Int, h: Int) = Pot(Sort.CAN, r, h)
            fun cone(r: Int, h: Int, down: Boolean = false) = Pot(Sort.CONE, r, h, down = down)
            val ball = Pot(Sort.BALL, 3, 6)
            return Clock(listOf(listOf(can(2, 9), cone(3, 4), cone(3, 12, true), can(6, 2)), listOf(cone(3, 8, true), cone(6, 1), ball), listOf(can(3, 4), cone(2, 9, true), cone(6, 3), Pot(Sort.BOWL, 3, 3)), listOf(ball, can(6, 1), cone(6, 2, true))), listOf(108), 3) }

        /**
         * A clock with exactly one way that rings, laid first; from level 2 also a false way that looks right to someone who forgets the third or takes a half, and on level 4 one of each. No wrong rule may lead to the true way.
         * Tries are counted, so it always ends. Level 5 has two buckets whose ways must meet. [slopes]: on level 4 some cones show only their slope, for those who can find the upright from it.
         */
        fun make(level: Int, rng: Random, slopes: Boolean = true, most: Int = 6000): Clock { repeat(most) { attempt(level.coerceIn(1, 5), rng, slopes)?.let { return it } }; return SURE }
        internal fun attempt(level: Int, rng: Random, slopes: Boolean = true): Clock? { val f = frame(level); val shelf = f.shelf; val shape = f.shape; val by = f.by; val blank = f.blank
            val q = (if (level == 5) listOf(12, 24, 36, 48) else if (level == 1) listOf(12, 16, 18, 24, 30, 36) else if (level == 2) listOf(12, 16, 20, 24, 30) else listOf(12, 18, 24, 36, 48, 72)).random(rng) * 3
            val amounts = if (level == 5) { val low = listOf(12, 18, 24).random(rng) * 3; listOf(low, listOf(12, 18, 24, 36).random(rng) * 3) } else listOf(q); if (level == 5 && amounts[0] == amounts[1]) return null
            val truth = blank.plans.random(rng); val rows = shape.map { n -> arrayOfNulls<Pot>(n) }; val used = HashSet<Pot>()
            fun pick(from: List<Pot>?): Pot? = from?.filter { it !in used }?.randomOrNull(rng)?.also { used += it }
            /** What stands there when everything has gone right so far. */
            fun flow(plan: List<List<Int>>, r: Int, k: Int): Int { val m = if (plan.size == 1) 0 else blank.meets(plan[0], plan[1])!!; return if (plan.size == 1) amounts[0] else if (r >= m) amounts.sum() else amounts[k] }
            for (r in shape.indices) for (k in truth.indices) { val i = truth[k][r]; if (rows[r][i] != null) continue; rows[r][i] = pick(by[flow(truth, r, k)]) ?: return null }
            for (rule in if (level == 1) emptyList() else if (level == 4) listOf(Bug.NO, Bug.HALF) else listOf(if (rng.nextBoolean()) Bug.NO else Bug.HALF)) { var lure = truth; while (lure == truth) lure = blank.plans.random(rng); var wrongs = 0
                for (r in shape.indices) for (k in lure.indices) { val i = lure[k][r]; if (rows[r][i] != null) continue; val want = flow(lure, r, k); val looks = f.looks.getValue(rule)[want]; val p = (if (wrongs == 0 || rng.nextInt(3) > 0) pick(looks) else null)?.also { wrongs++ } ?: pick(by[want]) ?: return null; rows[r][i] = p }
                if (wrongs == 0) return null }
            // The rest are near misses: too small, too big, by the factors a wrong rule would give.
            for (r in shape.indices) for (i in 0 until shape[r]) if (rows[r][i] == null) { val near = amounts.sum() * listOf(1, 1, 2, 2, 3)[rng.nextInt(5)] / listOf(1, 2, 3)[rng.nextInt(3)]; rows[r][i] = pick(by[near]) ?: pick(shelf) ?: return null }
            val hung = rows.mapIndexed { r, row -> row.map { p -> p!!.let { if (it.sort.pointed) it.copy(down = (it.a * 7 + it.h * 3 + r) % 2 == 0) else it } } }
            val some = if (level != 4 || !slopes) hung else hung.map { row -> row.map { p -> val s = Math.sqrt((p.a * p.a + p.h * p.h).toDouble()).toInt(); if (p.sort == Sort.CONE && s * s == p.a * p.a + p.h * p.h) p.copy(slope = s) else p } }
            val c = Clock(some, amounts, level, blank); val wins = c.winners(); if (wins.size != 1 || wins[0] != truth) return null
            if (level > 1) { val fooled = listOf(Bug.NO, Bug.HALF).map { c.winners(it) }; if (fooled.any { truth in it } || (if (level == 4) fooled.any { it.isEmpty() } else fooled.all { it.isEmpty() })) return null }
            return c }

        /** A clock to be hung by hand: three rows of round pots, none of them chosen with care. */
        fun draft(rng: Random): Clock { val q = listOf(12, 24, 36, 48).random(rng) * 3; repeat(400) { val c = Clock(listOf(4, 3, 4).map { n -> List(n) { offer(q, rng) } }, listOf(q), 6); if (c.winners().size != 1) return c }; return Clock(SURE.rows.take(3), listOf(108), 6) }
        internal fun offer(q: Int, rng: Random): Pot { val fits = ROUNDS.filter { it.thirds == q }; val near = ROUNDS.filter { it.thirds != q && it.thirds in q / 3..q * 3 }; return (if (rng.nextInt(5) < 2 && fits.isNotEmpty()) fits else near).random(rng).let { if (it.sort == Sort.CONE) it.copy(down = rng.nextBoolean()) else it } }

        /** How much of the time someone wins who picks a way with no thought at all. */
        fun luck(c: Clock) = c.winners().size / max(1, c.plans.size).toDouble()
    }
}
