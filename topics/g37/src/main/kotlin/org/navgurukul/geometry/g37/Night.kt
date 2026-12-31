package org.navgurukul.geometry.g37

import kotlin.random.Random

// One Goes Tonight: the engine of the game. A board is a top, some true stones and a number of places. One stone, nobody knows which, will be borrowed.

/** The top stands on [set], and on whatever is left when any single one of them is gone. */
internal fun Model.lasts(set: Collection<Int>, top: Int): Boolean { val m = maskOf(set); return set.isNotEmpty() && set.all { stands(m and bit(it).inv(), top) } }
/** All ways to take [k] of [xs]. */
internal fun <T> pick(xs: List<T>, k: Int): List<List<T>> = if (k == 0) listOf(emptyList()) else xs.indices.flatMap { i -> pick(xs.drop(i + 1), k - 1).map { listOf(xs[i]) + it } }

internal class Night(val model: Model, val top: Int, val stones: List<Int>, val places: Int) {
    val choices = pick(stones, places)
    val wins: List<Set<Int>> = choices.filter { model.lasts(it, top) }.map { it.toSet() }
    /** The first stone whose loss brings [set] down, or null when it lasts. */
    fun weak(set: Collection<Int>): Int? = set.firstOrNull { !model.stands(maskOf(set) and bit(it).inv(), top) }
    /** Always solvable, never with fewer stones than places, and every fall can be shown. */
    val fair get() = wins.isNotEmpty() && (1 until places).all { k -> pick(stones, k).none { model.lasts(it, top) } } && (0..places).all { k -> pick(stones, k).all { model.known(maskOf(it), top) } }
    /** The same board, however its stones are shuffled. */ val name get() = "${model.id} $top: $places of ${stones.sorted()}"
    override fun toString() = "${model.id}: ${model.facts[top]} on $places of ${stones.joinToString("; ") { model.facts[it].say() }}"

    companion object {
        /** Stones to choose from, places on the floor, and the largest share of choices that may win. Level 1 lays three down and asks which may go. */
        val LEVELS = listOf(Triple(3, 3, 1.0), Triple(4, 3, 0.5), Triple(5, 3, 0.31), Triple(6, 3, 0.16), Triple(6, 4, 0.2), Triple(7, 4, 0.15))
        /** Level 6 also has boards of seven stones and three places, where hardly any choice lasts: with four places alone there are only twelve. */ private val ALSO = Triple(7, 3, 0.1)
        fun shapes(level: Int) = if (level == 6) listOf(LEVELS[5], ALSO) else listOf(LEVELS[level - 1])
        private val kept = HashMap<Int, List<Night>>()
        /** Every fair board of a level, in a fixed order. */
        fun all(level: Int): List<Night> = synchronized(kept) { kept.getOrPut(level) { shapes(level).flatMap { (n, k) -> Model.ALL.flatMap { m -> m.stones.flatMap { top -> pick(m.stones - top + m.seen, n).map { Night(m, top, it, k) } } } }.filter { it.fits(level) } } }
        /** A fresh board, from a figure picked first, so that the ones with most to say do not come every time. None of [met] comes again while there are others. */
        fun make(rng: Random, level: Int, lately: String = "", met: Set<String> = emptySet()): Night { val (n, k) = shapes(level).random(rng); val ms = Model.ALL.filter { it.stones.size >= n && level in (OPEN[it.id] ?: 1..4) }
            repeat(60) { val m = ms.filter { it.id != lately }.ifEmpty { ms }.random(rng); repeat(30) { val top = m.stones.random(rng); val b = Night(m, top, (m.stones - top + m.seen).shuffled(rng).take(n), k); if (b.stones.size == n && b.name !in met && b.fits(level)) return b } }
            return all(level).let { bs -> bs.filter { it.name !in met }.ifEmpty { bs } }.random(rng) }
        /** Where each figure has boards at all. */ private val OPEN = mapOf("kite" to 1..2, "bow" to 1..5, "even" to 2..6, "tent" to 1..3, "lean" to 1..5, "wings" to 1..3, "posts" to 1..3)
    }
    /** Whether this board fits [level]. */
    fun fits(level: Int) = if (level == 1) loose && model.seen !in stones else shapes(level).any { stones.size == it.first && places == it.second && wins.size <= it.third * choices.size } && fair
    /** For level 1: with all three down it stands, and one or two of them, but not all, may go. */
    private val loose get() = model.stands(maskOf(stones), top) && spare.size in 1..2 && (0..3).all { k -> pick(stones, k).all { model.known(maskOf(it), top) } }
    /** Stones that may go, one at a time. */
    val spare: List<Int> get() = stones.filter { model.stands(maskOf(stones) and bit(it).inv(), top) }
}
