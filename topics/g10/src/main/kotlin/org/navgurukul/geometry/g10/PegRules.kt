package org.navgurukul.geometry.g10

import org.navgurukul.geometry.core.geo.P
import kotlin.random.Random

// Nobody Makes a Match: sixteen pegs, claimed in turn. Whoever completes a triangle with two equal sides loses. Whose pegs they are does not matter.

/** Three pegs with two equal sides: [apex] is where those sides meet. */
internal class Match(val apex: Int, val b: Int, val c: Int) { val pegs = setOf(apex, b, c)
    /** The odd side lies level. */
    val levelOdd get() = Pegs.row(b) == Pegs.row(c) }

/** A board in mid-game: [taken] pegs with no match among them, and four free ones picked out of which only [safe] makes none. */
internal class Riddle(val taken: List<Int>, val lit: List<Int>, val safe: Int)

internal object Pegs {
    const val N = 16
    fun col(i: Int) = i % 4
    fun row(i: Int) = i / 4
    /** Peg 0 is the lower left one; y goes up. */
    fun at(i: Int) = P(col(i), row(i))
    fun apart(i: Int, j: Int): Int { val x = col(i) - col(j); val y = row(i) - row(j); return x * x + y * y }
    private fun inRow(a: Int, b: Int, c: Int) = (col(b) - col(a)) * (row(c) - row(a)) == (col(c) - col(a)) * (row(b) - row(a))
    /** Every triangle on the board that has two equal sides. None of them has three. */
    val all: List<Match> = (0 until N).flatMap { a -> (0 until N).flatMap { b -> (b + 1 until N).mapNotNull { c -> if (a != b && a != c && !inRow(a, b, c) && apart(a, b) == apart(a, c)) Match(a, b, c) else null } } }
    private val masks = IntArray(all.size) { i -> all[i].pegs.fold(0) { m, p -> m or (1 shl p) } }
    fun mask(pegs: Collection<Int>) = pegs.fold(0) { m, p -> m or (1 shl p) }
    /** The matches among [pegs]. */
    fun among(pegs: Collection<Int>): List<Match> { val m = mask(pegs); return all.indices.filter { masks[it] and m == masks[it] }.map { all[it] } }
    fun safe(m: Int) = masks.none { it and m == it }
    fun riddle(r: Random): Riddle { while (true) { val taken = ArrayList<Int>(); for (p in (0 until N).shuffled(r)) if (taken.size < 4 && safe(mask(taken + p))) taken += p; if (taken.size < 4) continue
        val (ok, bad) = ((0 until N) - taken.toSet()).partition { safe(mask(taken + it)) }; if (ok.isEmpty() || bad.size < 3) continue; val one = ok.random(r); return Riddle(taken, (bad.shuffled(r).take(3) + one).shuffled(r), one) } }
    /** The three pegs, when they are a match. */
    fun match(three: Collection<Int>): Match? = all.firstOrNull { it.pegs == three.toSet() }
    /** Pegs as far from [centre] as [r2], a square distance: those a thread of that length passes. */
    fun ring(centre: Int, r2: Int) = (0 until N).filter { it != centre && apart(centre, it) == r2 }

    private val known = HashMap<Int, Boolean>()
    /** Whether whoever is to move can always make the other one complete a match. */
    fun wins(m: Int): Boolean = known.getOrPut(m) { (0 until N).any { p -> m and (1 shl p) == 0 && safe(m or (1 shl p)) && !wins(m or (1 shl p)) } }
    /** Ella's move. [skill] near 1 plays the endgame perfectly; lower down she sometimes does not look, which is the learner's chance. */
    fun ella(claimed: Collection<Int>, skill: Double, r: Random): Int { val m = mask(claimed); val free = (0 until N).filter { m and (1 shl it) == 0 }; val safe = free.filter { safe(m or (1 shl it)) }
        if (safe.isEmpty() || claimed.size >= 3 && r.nextDouble() > 0.55 + 0.45 * skill) return free.random(r)
        return (if (claimed.size >= 3 && r.nextDouble() < skill) safe.filter { !wins(m or (1 shl it)) } else emptyList()).ifEmpty { safe }.random(r) }
}
