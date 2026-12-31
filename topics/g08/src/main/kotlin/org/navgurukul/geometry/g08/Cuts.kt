package org.navgurukul.geometry.g08

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// Cut to Order, without any drawing: a pane, cuts from a corner to the far side, and slips that name corners of the pieces.

/**
 * A three-sided piece of glass, its corners in whole degrees, going round anticlockwise. [known]: which corners the maker has a number for without working
 * anything out. [outer]: for a corner where a cut landed, whether the pane's own side leads on to the next corner (true) or to the one before.
 */
internal class Slab(val ps: List<P>, val deg: List<Int>, val known: List<Boolean> = listOf(true, true, true), val outer: List<Boolean> = listOf(true, true, true)) {
    val key get() = deg.sorted().joinToString(".")
    /** Cut from corner [k], [x] degrees from the side that leads to the next corner. The first piece keeps that side. */
    fun cut(k: Int, x: Int): Pair<Slab, Slab>? { if (x <= 0 || x >= deg[k]) return null; val n = (k + 1) % 3; val m = (k + 2) % 3; val K = ps[k]; val D = meet(K, spin(ps[n], K, x.toDouble()), ps[n], ps[m]) ?: return null
        val left = known[k] || outer[k]; val right = known[k] || !outer[k]
        return Slab(listOf(K, ps[n], D), listOf(x, deg[n], 180 - x - deg[n]), listOf(left, known[n], false), listOf(outer[k], outer[n], false)) to
            Slab(listOf(K, D, ps[m]), listOf(deg[k] - x, x + deg[n], deg[m]), listOf(right, false, known[m]), listOf(outer[k], true, outer[m])) }
    /** The same piece lying another way. */
    fun lying(at: List<P>) = Slab(at, deg, known, outer)
    val shortest get() = (0..2).minOf { ps[it] far ps[(it + 1) % 3] }
    companion object { fun of(a: Int, b: Int, longest: Double = 300.0) = Slab(triangle(a, b, longest), listOf(a, b, 180 - a - b)) }
}
/** Which piece, from which of its corners, and how many degrees from the side to the next corner. */
internal data class Cut(val slab: Int, val corner: Int, val x: Int)
/** The pieces after these cuts: a cut piece makes way for its first part, and the second goes to the end. Null when a cut can't be made. */
internal fun Slab.after(cuts: List<Cut>): List<Slab>? { val out = arrayListOf(this); for (c in cuts) { val s = out.getOrNull(c.slab) ?: return null; val (p, q) = s.cut(c.corner, c.x) ?: return null; out[c.slab] = p; out += q }; return out }

/** What a piece must have: two or three inside corners. For the one at [outside], the slip tells the corner outside it instead. */
internal class Slip(val want: List<Int>, val outside: Int = -1) {
    fun fits(deg: List<Int>): Boolean { val left = deg.toMutableList(); return want.all { left.remove(it) } }
    /** The least that is wrong if this piece is sent: the corner asked for and the one it has. Null when it fits. */
    fun miss(deg: List<Int>): Pair<Int, Int>? { if (fits(deg)) return null
        val ways = PERMS3.map { p -> want.indices.map { want[it] to deg[p[it]] } }; return ways.minBy { w -> w.sumOf { (a, b) -> abs(a - b) } }.maxBy { (a, b) -> abs(a - b) } }
    fun off(deg: List<Int>) = PERMS3.minOf { p -> want.indices.sumOf { abs(want[it] - deg[p[it]]) } }
    val third get() = 180 - want.take(2).sum()
}
private val PERMS3 = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0))
private fun perms(n: Int): List<List<Int>> = if (n == 0) listOf(emptyList()) else perms(n - 1).flatMap { p -> (0..p.size).map { p.toMutableList().apply { add(it, n - 1) } } }
private val ORDERS = (0..4).map(::perms)

/** Who gets what: for each slip the piece sent, so that as many as possible fit, and the rest miss by as little as possible. */
internal fun share(slips: List<Slip>, pieces: List<List<Int>>): List<Int> = ORDERS[slips.size].minBy { o -> slips.indices.sumOf { i -> val s = slips[i]; val d = pieces[o[i]]; if (s.fits(d)) 0 else 1000 + s.off(d) } }
internal fun fills(slips: List<Slip>, pieces: List<List<Int>>) = ORDERS[slips.size].any { o -> slips.indices.all { slips[it].fits(pieces[o[it]]) } }

/** Every different set of pieces, from [cuts] cuts in steps of 5°, that fills all the slips. */
internal fun solutions(pane: List<Int>, cuts: Int, slips: List<Slip>, most: Int = Int.MAX_VALUE): Set<String> { val out = HashSet<String>()
    fun go(ps: List<List<Int>>, left: Int) { if (out.size >= most) return; if (left == 0) { if (fills(slips, ps)) out += ps.map { it.sorted().joinToString(".") }.sorted().joinToString(" "); return }
        for (i in ps.indices) for (k in 0..2) { val s = ps[i]; val n = s[(k + 1) % 3]; val m = s[(k + 2) % 3]; var x = 5; while (x < s[k]) { go(ps.toMutableList().also { it[i] = listOf(x, n, 180 - x - n); it += listOf(s[k] - x, x + n, m) }, left - 1); x += 5 } } }
    go(listOf(pane), cuts); return out }

/** One order: a pane, how many cuts, and the slips. [corner] at level 1 says where the cut starts. [blank] is a corner whose stamp is lost. [answer] is one plan that works. */
internal class Board(val level: Int, val pane: Slab, val slips: List<Slip>, val answer: List<Cut>, val corner: Int = -1, val blank: Int = -1) { val cuts get() = answer.size
    /** The same order with its pane lying another way: corners and cuts keep their places, so the answer still fills it. */
    fun lying(at: List<P>) = Board(level, pane.lying(at), slips, answer, corner, blank)
    /** For the app's own eyes: what the first snap says about knowing where a cut lands. */
    fun judged(pieces: List<Slab>, plan: List<Cut>): Triple<Problem, String, Boolean> { val won = fills(slips, pieces.map { it.deg }); val one = cuts == 1 && corner >= 0; val right = answer[0].x; val far = pane.deg[(corner.coerceAtLeast(0) + 1) % 3]
        val p = object : Problem { override val family = Fam.LANDS; override val difficulty = (0.40 + 0.08 * level).coerceAtMost(0.95); override val answer = if (one) "$right" else "every slip filled"
            // Someone who thinks the cut lands at a + x sets it so that a + x is the number on the slip.
            override val bugAnswers = if (one) mapOf(Bug.SUM to "${180 - right - 2 * far}").filterValues { v -> v.toInt() in 5 until pane.deg[corner] && v != answer } else emptyMap() }
        val given = if (one) "${plan[0].x}" else if (won) p.answer else "${share(slips, pieces.map { it.deg }).withIndex().count { (i, o) -> slips[i].fits(pieces[o].deg) }} of ${slips.size} filled"
        return Triple(p, given, won) } }

internal object Orders {
    const val LAST = 6
    /** The order every guess was tried on: of 2,178 plans in steps of 5°, one set of pieces fills it. */
    fun classic(level: Int = 3) = Slab.of(60, 40).let { p -> Board(level, p, listOf(Slip(listOf(50, 90)), Slip(listOf(35, 85)), Slip(listOf(55, 95))), checked) }
    // The top corner, 80°, loses 50° beside the 40°; the piece beside the 60° is then cut from where that cut landed, 35° beside the 60°.
    private val checked: List<Cut> by lazy { val pane = Slab.of(60, 40); val all = ArrayList<List<Cut>>(); for (a in cutsOf(listOf(pane))) { val s = pane.after(listOf(a))!!; for (b in cutsOf(s)) all += listOf(a, b) }
        all.first { val d = pane.after(it)!!.map { s -> s.deg }; fills(listOf(Slip(listOf(50, 90)), Slip(listOf(35, 85)), Slip(listOf(55, 95))), d) } }
    fun cutsOf(ps: List<Slab>) = ps.indices.flatMap { i -> (0..2).flatMap { k -> (5 until ps[i].deg[k] step 5).map { Cut(i, k, it) } } }

    /** Where a new line starts: half of its corner, to the nearest five. */
    fun first(deg: Int) = ((deg / 10.0).roundToInt() * 5).coerceIn(5, deg - 5)
    /** Throws cuts until a good board comes. It starts from its answer, so it can always be filled. */
    fun make(rng: Random, level: Int): Board { repeat(200) { attempt(rng, level.coerceIn(1, LAST))?.let { return it } }; return classic(level) }
    private fun attempt(rng: Random, level: Int): Board? { val a = rng.nextInt(8, 21) * 5; val b = rng.nextInt(8, 21) * 5; val c = 180 - a - b; if (c !in 40..100 || setOf(a, b, c).size < 3) return null; val pane = Slab.of(a, b); val n = if (level <= 2) 1 else if (level == LAST) 3 else 2; val cuts = ArrayList<Cut>()
        repeat(n) { val now = pane.after(cuts)!!; val good = cutsOf(now).filter { k -> val (p, q) = now[k.slab].cut(k.corner, k.x)!!; (p.deg + q.deg).all { it in 20..130 } && minOf(p.shortest, q.shortest) >= 48 }; cuts += good.randomOrNull(rng) ?: return null }
        val out = pane.after(cuts)!!; if (out.map { it.key }.distinct().size < out.size) return null
        val slips = out.map { s -> if (level == 1) Slip(s.deg) else { // Hide a corner that is still the pane's own, where there is one: it can be read off the glass.
            val hide = (0..2).filter { k -> pane.ps.indices.any { s.ps[k].near(pane.ps[it]) && s.deg[k] == pane.deg[it] } }.ifEmpty { listOf(0, 1, 2) }.random(rng); Slip((0..2).filter { it != hide }.map { s.deg[it] }.shuffled(rng)) } }.shuffled(rng).toMutableList()
        if (level == 4 || level == 5 && rng.nextBoolean()) { val i = slips.indices.random(rng); slips[i] = Slip(slips[i].want, rng.nextInt(2)) }
        if (n <= 2 && solutions(pane.deg, n, slips, 2).size != 1) return null
        // A single line must be moved before it fits: where it starts is never the answer.
        if (n == 1 && (0..2).any { k -> pane.cut(k, first(pane.deg[k]))!!.let { (p, q) -> fills(slips, listOf(p.deg, q.deg)) } }) return null
        val blank = if (level == 5) rng.nextInt(3) else -1; val sheet = if (blank < 0) pane else Slab(pane.ps, pane.deg, List(3) { it != blank })
        return Board(level, sheet, slips, cuts, if (level == 1) cuts[0].corner else -1, blank) }
}
