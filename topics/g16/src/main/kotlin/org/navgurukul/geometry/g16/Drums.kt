package org.navgurukul.geometry.g16

import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import kotlin.math.abs
import kotlin.random.Random

// The game's rules: ribbons on a floor of 13 by 13 crosses, a row of dancers, and the one change that mends the row.

internal enum class Lie { UPRIGHT, LEVEL, RISING, FALLING; val slanted get() = this == RISING || this == FALLING }
/** A ribbon across the floor. Upright and level ones stand at [c] halves of a step from the middle; slanted ones cross the middle line [c] whole steps up. */
internal data class Rib(val lie: Lie, val c: Int, val nailed: Boolean = false) {
    /** One point of it, and the direction it runs in. */
    val at get() = when (lie) { Lie.UPRIGHT -> P(c / 2.0, 0); Lie.LEVEL -> P(0, c / 2.0); else -> P(0, c) }
    val way get() = when (lie) { Lie.UPRIGHT -> P(0, 1); Lie.LEVEL -> P(1, 0); Lie.RISING -> P(1, 1).unit; Lie.FALLING -> P(1, -1).unit }
    val move: Move get() = Move.flip(at, at + way)
    /** Pushed by [k] of its own smallest steps: halves, or wholes when it is slanted. */
    fun pushed(k: Int) = copy(c = c + k)
    val onFloor get() = if (lie.slanted) abs(c) <= 6 else abs(c) <= 11
    /** How far a push of [k] is, in steps. */
    fun steps(k: Int) = if (lie.slanted) k.toDouble() else k / 2.0
}

/** One change to the floor. Ribbons are counted from 0 here and from 1 on the screen. */
internal sealed interface Change { fun on(ribs: List<Rib>): List<Rib>; val says: String
    /** Up and to the right is above 0. */
    data class Push(val i: Int, val k: Int, val slanted: Boolean = false) : Change { override fun on(ribs: List<Rib>) = ribs.mapIndexed { j, r -> if (j == i) r.pushed(k) else r }; override val says get() = "push ${i + 1} by ${num(if (slanted) k.toDouble() else k / 2.0)}" }
    data class Swap(val i: Int, val j: Int) : Change { override fun on(ribs: List<Rib>) = ribs.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }; override val says get() = "swap ${i + 1} and ${j + 1}" }
    data class Take(val i: Int) : Change { override fun on(ribs: List<Rib>) = ribs.filterIndexed { j, _ -> j != i }; override val says get() = "take ${i + 1} away" }
}

/** What differs between where the last dancer is and where she should be. [by]: the steps from her to the mark. */
internal class Miss(val hand: Boolean, val facing: Boolean, val by: P) { val home get() = !hand && !facing && by.len < 1e-6 }

internal class Board(val leader: P, /** Degrees she faces, 90 is up. */ val facing: Double, val ribs: List<Rib>, /** All the moves that would bring her to the mark, as one. */ val goal: Move, val mend: Change, val level: Int) {
    val changes = Drums.changes(ribs, level)
    val stand get() = Move.spin(P.O, facing - 90) then Move.slide(leader)
    /** Every dancer in turn, the leader first. */
    fun row(rs: List<Rib> = ribs) = rs.runningFold(stand) { m, r -> m then r.move }
    fun after(c: Change?) = Drums.total(c?.on(ribs) ?: ribs)
    fun miss(rs: List<Rib>): Miss { val a = stand then Drums.total(rs); val b = stand then goal; return Miss(a.over != b.over, face(a) far face(b) > 1e-6, b.apply(P.O) - a.apply(P.O)) }
    fun solves(c: Change) = after(c).same(goal)
    private infix fun P.far(o: P) = (o - this).len
    companion object { fun face(m: Move) = m.apply(P(0, 1)) - m.apply(P.O) }
}

internal object Drums {
    const val HALF = 6.0
    fun total(ribs: List<Rib>) = ribs.fold(Move.STAY) { m, r -> m then r.move }
    /** What one may do at this level: only pushes at first, then swaps, then taking a ribbon away as well. */
    fun changes(ribs: List<Rib>, level: Int): List<Change> = buildList {
        ribs.forEachIndexed { i, r -> if (!r.nailed) for (k in if (r.lie.slanted) -3..3 else -6..6) if (k != 0 && r.pushed(k).onFloor) add(Change.Push(i, k, r.lie.slanted)) }
        if (level >= 2) for (i in ribs.indices) for (j in i + 1 until ribs.size) add(Change.Swap(i, j))
        if (level >= 4) for (i in ribs.indices) add(Change.Take(i)) }
    /** Everyone on the floor, each on a spot of her own, and nobody on a ribbon she is copied over. */
    fun fair(spots: List<P>, ribs: List<Rib>) = spots.all { abs(it.x) <= HALF + 0.01 && abs(it.y) <= HALF + 0.01 } && spots.indices.all { i -> (i + 1 until spots.size).all { (spots[i] far spots[it]) > 1.9 } } && ribs.indices.all { (spots[it] far spots[it + 1]) > 1.9 }
    /** For the first floors: nobody at the edge, and nobody on any ribbon. */
    private fun roomy(spots: List<P>, ribs: List<Rib>) = spots.all { p -> abs(p.x) <= 5.01 && abs(p.y) <= 5.01 && ribs.all { abs((p - it.at) cross it.way) > 0.9 } }
    /** The board worked out in the design notes, used when no better one is found. */
    val CHECKED = listOf(Rib(Lie.UPRIGHT, -2), Rib(Lie.RISING, 0, nailed = true), Rib(Lie.UPRIGHT, 4)).let { rs -> Change.Push(0, 4).let { c -> Board(P(0, 5), 60.0, rs, total(c.on(rs)), c, 3) } }
    /** How many floors the last search tried. */ var tried = 0; private set

    fun make(rng: Random, level: Int): Board { val lv = level.coerceIn(1, 5)
        for (t in 1..900) { tried = t; board(rng, lv)?.let { return it } }; return CHECKED }
    private fun rib(rng: Random, lie: Lie) = Rib(lie, if (lie.slanted) rng.nextInt(-4, 5) else rng.nextInt(-9, 10))
    private fun board(rng: Random, level: Int): Board? { val side = if (rng.nextBoolean()) Lie.UPRIGHT else Lie.LEVEL; val cross = if (side == Lie.UPRIGHT) Lie.LEVEL else Lie.UPRIGHT; fun slant() = if (rng.nextBoolean()) Lie.RISING else Lie.FALLING
        val lies = when (level) { 1 -> listOf(side, side); 2 -> listOf(side, slant()).shuffled(rng); 3 -> listOf(side, slant(), side); 4 -> if (rng.nextBoolean()) listOf(side, slant(), cross).shuffled(rng) else listOf(side, side, slant()).shuffled(rng); else -> listOf(side, slant(), if (rng.nextBoolean()) side else cross, slant()).shuffled(rng) }
        // On the first floors the three spots are chosen first, well apart, and the ribbons run halfway between them.
        val row = if (level > 1) null else (-5..5).shuffled(rng).let { all -> val a = all[0]; val b = all.first { abs(it - a) > 2 }; val c = all.firstOrNull { abs(it - a) > 2 && abs(it - b) > 2 } ?: return null; listOf(a, b, c) }
        var ribs = row?.let { listOf(Rib(side, it[0] + it[1]), Rib(side, it[1] + it[2])) } ?: lies.map { rib(rng, it) }; if (ribs.toSet().size < ribs.size) return null
        // Side by side, a push of one ribbon does what the opposite push of the other does: so one of the two is nailed.
        val nails = when (level) { 1, 3, 4 -> 1; 5 -> 2; else -> 0 }; val held = ribs.indices.shuffled(rng).take(nails).toSet(); ribs = ribs.mapIndexed { i, r -> r.copy(nailed = i in held) }
        val leader = row?.let { val o = rng.nextInt(-5, 6); if (side == Lie.UPRIGHT) P(it[0], o) else P(o, it[0]) } ?: P(rng.nextInt(-6, 7), rng.nextInt(-6, 7)); val facing = 45.0 * rng.nextInt(8); val spots = ribs.runningFold(leader) { p, r -> r.move.apply(p) }; if (!fair(spots, ribs) || level == 1 && !roomy(spots, ribs) || spots.indices.any { i -> (i + 1 until spots.size).any { (spots[i] far spots[it]) < if (level < 5) 2.8 else 2.2 } }) return null
        val now = total(ribs); val all = changes(ribs, level); val ends = all.map { total(it.on(ribs)) }
        val good = all.indices.filter { i -> val c = all[i]; val want = when (level) { 2 -> true; 4 -> c is Change.Take || rng.nextInt(4) == 0; 5 -> true; else -> c is Change.Push }; want && !ends[i].same(now) && ends.indices.none { it != i && ends[it].same(ends[i]) } && c.on(ribs).let { rs -> fair(rs.runningFold(leader) { p, r -> r.move.apply(p) }, rs) } && (now.apply(leader) far ends[i].apply(leader)) > if (level == 1) 1.9 else 0.9 }
        if (good.isEmpty()) return null; val kinds = good.groupBy { all[it]::class }.values.toList(); val pick = kinds.random(rng).random(rng)
        return Board(leader, facing, ribs, ends[pick], all[pick], level) }

    // The last level turned round: the row is right, and the learner spoils it.
    /** The push that brings this floor back to [goal], of any size that stays on the floor, or null when no push can. */
    fun mendingPush(ribs: List<Rib>, goal: Move): Change.Push? { for ((i, r) in ribs.withIndex()) for (k in if (r.lie.slanted) -12..12 else -22..22) if (r.pushed(k).onFloor && total(ribs.map { it }.let { rs -> Change.Push(i, k).on(rs) }).same(goal)) return Change.Push(i, k, r.lie.slanted); return null }
    /** A floor that is right as it stands, on which some changes can be mended by a push and some cannot, swaps among both. */
    fun spoil(rng: Random): Board { for (t in 1..600) { val side = if (rng.nextBoolean()) Lie.UPRIGHT else Lie.LEVEL; val ribs = listOf(rib(rng, side), rib(rng, side), rib(rng, if (rng.nextBoolean()) Lie.RISING else Lie.FALLING)).let { if (rng.nextBoolean()) it else listOf(it[2], it[0], it[1]) }
            val leader = P(rng.nextInt(-6, 7), rng.nextInt(-6, 7)); if (ribs.toSet().size < 3 || !fair(ribs.runningFold(leader) { p, r -> r.move.apply(p) }, ribs)) continue; val goal = total(ribs)
            val swaps = changes(ribs, 4).filterIsInstance<Change.Swap>().map { mendingPush(it.on(ribs), goal) != null }; if (swaps.any { it } && swaps.any { !it }) return Board(leader, 45.0 * rng.nextInt(8), ribs, goal, Change.Take(0), 6) }
        val rs = listOf(Rib(Lie.UPRIGHT, -2), Rib(Lie.UPRIGHT, 2), Rib(Lie.RISING, 0)); return Board(P(-4, 1), 45.0, rs, total(rs), Change.Take(0), 6) }
}
/** The direction someone faces, 90 up. */
internal fun Move.facing() = Board.face(this).dir
internal fun turnedBy(p: P, deg: Double) = spin(p, P.O, deg)
