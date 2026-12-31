package org.navgurukul.geometry.g09

import kotlin.math.sqrt
import kotlin.random.Random

// The Goat Who Liked Sugar Cane, as pure rules. A yard is safe for the goat when no three canes left in it close.

/** What lies in the yard, and how many canes the goat has time to eat. */
internal data class Yard(val canes: List<Int>, val bites: Int, val level: Int = 3) {
    val ways: List<Set<Int>> by lazy { Yards.ways(canes, bites) }
    fun left(eaten: Set<Int>) = canes.indices.filter { it !in eaten }.map { canes[it] }
}

/** The first night in a yard, as an answer: which canes were left. */
internal class Night(val yard: Yard) : Q(Fam.CLOSE, 0.25 + 0.1 * yard.level, Third.text(yard.left(yard.ways[0])),
    listOf(Bug.ANY, Bug.FLAT, Bug.MATCH, Bug.STEP).mapNotNull { b -> Yards.ways(yard.canes, yard.bites, b).singleOrNull()?.takeIf { it !in yard.ways }?.let { b to Third.text(yard.left(it)) } }.toMap(), 3)
/** A cane blows in: every length that would still be safe. */
internal class Blown(val lying: List<Int>) : Q(Fam.CLOSE, 0.7, Third.text(Yards.safeToAdd(lying)), mapOf(Bug.FLAT to Third.text(Yards.safeToAdd(lying, Bug.FLAT)), Bug.ANY to "none").filterValues { it != Third.text(Yards.safeToAdd(lying)) }, 3)

internal object Yards {
    const val LAST = 6; const val LONGEST = 15
    private val SIZES = listOf(4 to 1, 5 to 1, 6 to 2, 7 to 3)
    val classic = Yard(listOf(3, 14, 13, 10, 4, 6), 2)

    /** Put in order, only neighbours need checking: if two and the next one up never close, nothing further apart does either. */
    fun safe(canes: List<Int>): Boolean { val s = canes.sorted(); return (0..s.size - 3).none { s[it] + s[it + 1] > s[it + 2] } }
    fun trios(canes: List<Int>): List<List<Int>> { val out = ArrayList<List<Int>>(); for (i in canes.indices) for (j in i + 1 until canes.size) for (k in j + 1 until canes.size) out += listOf(canes[i], canes[j], canes[k]).sorted(); return out }
    fun safeBy(canes: List<Int>, bug: String) = trios(canes).none { closesBy(bug, it[0], it[1], it[2]) }
    /** The neighbour checks, smallest first. */
    fun checks(canes: List<Int>) = canes.sorted().windowed(3)

    /** Of four or more canes in order, the pair to show beside the best one against the last: truly shorter together, even when two canes are alike. */
    fun nextBest(sorted: List<Int>): Pair<Int, Int> { val n = sorted.size; return n - 4 to if (sorted[n - 4] < sorted[n - 3]) n - 2 else n - 3 }

    /** Every way to eat exactly [bites] canes and be safe, by the true rule or a wrong one. */
    fun ways(canes: List<Int>, bites: Int, bug: String? = null): List<Set<Int>> = picks(canes.size, bites).filter { e -> val left = canes.indices.filter { it !in e }.map { canes[it] }; if (bug == null) safe(left) else safeBy(left, bug) }
    private fun picks(n: Int, k: Int): List<Set<Int>> = if (k == 0) listOf(emptySet()) else if (n < k) emptyList() else picks(n - 1, k) + picks(n - 1, k - 1).map { it + (n - 1) }

    /** A yard that needs exactly its bites, has one or two answers, each leaving a flat three, and where eating the longest or the shortest fails. */
    fun make(rng: Random, level: Int): Yard { val (n, k) = SIZES[(level - 1).coerceIn(0, 3)]; repeat(300) { val c = List(n) { rng.nextInt(3, LONGEST + 1) }; if (sound(c, k)) return Yard(c, k, level) }; return spareYard(level) }
    fun sound(c: List<Int>, k: Int): Boolean { if (c.groupingBy { it }.eachCount().values.max() > 2 || k > 0 && ways(c, k - 1).isNotEmpty()) return false; val w = ways(c, k); if (w.size !in 1..2) return false
        val order = c.indices.sortedBy { c[it] }; if (order.take(k).toSet() in w || order.takeLast(k).toSet() in w) return false
        // Two canes of one length are the same bite, but only one of them is in the list.
        return w.all { e -> trios(c.indices.filter { it !in e }.map { c[it] }).any { flat(it[0], it[1], it[2]) } } && w.none { e -> val kept = c.indices.filter { it !in e }.map { c[it] }.sorted(); kept == order.drop(k).map { c[it] } || kept == order.dropLast(k).map { c[it] } } }
    /** Checked yards, one a level, for when the dice are stubborn. */
    val SPARE = listOf(Yard(listOf(7, 9, 12, 5), 1, 1), Yard(listOf(3, 12, 7, 4, 9), 1, 2), classic, Yard(listOf(4, 5, 14, 3, 10, 11, 11), 3, 4))
    private fun spareYard(level: Int) = SPARE[(level - 1).coerceIn(0, 3)]

    /** The herder's choice: of the threes that close, the one with the most room inside; null when he has none. */
    fun pen(canes: List<Int>): List<Int>? = trios(canes).filter { closes(it) }.maxByOrNull { room(it) }
    /** How far a goat in the middle is from the canes: the radius of the biggest circle that fits. */
    fun room(t: List<Int>) = room(t[0].toDouble(), t[1].toDouble(), t[2].toDouble())
    fun room(a: Double, b: Double, c: Double): Double { val s = (a + b + c) / 2; return if (spare(a, b, c) <= 1e-9) 0.0 else sqrt((s - a) * (s - b) * (s - c) / s) }

    /** Lengths 1 to 15 that could join a safe yard and leave it safe. */
    fun safeToAdd(lying: List<Int>, bug: String? = null) = (1..LONGEST).filter { x -> if (bug == null) safe(lying + x) else safeBy(lying + x, bug) }
    private val WINDY = listOf(listOf(2, 3, 10), listOf(3, 4, 12), listOf(2, 5, 11), listOf(1, 4, 9), listOf(3, 5, 13), listOf(4, 5, 14), listOf(2, 4, 13))
    fun blown(rng: Random) = Blown(WINDY.random(rng))

    /** The largest safe sets of different lengths from 1 to [top]. */
    fun most(top: Int): List<List<Int>> { var best = emptyList<List<Int>>()
        fun grow(s: List<Int>) { if (s.size > (best.firstOrNull()?.size ?: 0)) best = listOf(s) else if (s.isNotEmpty() && s.size == best[0].size) best = best + listOf(s)
            for (x in (s.lastOrNull() ?: 0) + 1..top) if (s.size < 2 || s[s.size - 2] + s.last() <= x) grow(s + x) }
        grow(emptyList()); return best }
}
