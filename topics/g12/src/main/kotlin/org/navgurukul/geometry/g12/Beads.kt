package org.navgurukul.geometry.g12

import org.navgurukul.geometry.core.geo.P
import kotlin.math.abs
import kotlin.random.Random

// The rules of the bead cloth. A spot is one number, 6 × up + across, and a set of spots is the bits of one Long, so that a search over thousands of cloths stays quick.

internal const val WIDE = 6
internal fun spot(x: Int, y: Int) = y * WIDE + x
internal fun across(s: Int) = s % WIDE
internal fun up(s: Int) = s / WIDE
internal fun place(s: Int) = P(across(s).toDouble(), up(s).toDouble())
internal fun bits(ss: Iterable<Int>): Long { var b = 0L; for (s in ss) b = b or (1L shl s); return b }
internal fun Long.spots(): List<Int> { val out = ArrayList<Int>(java.lang.Long.bitCount(this)); var b = this; while (b != 0L) { val s = java.lang.Long.numberOfTrailingZeros(b); out += s; b = b and (b - 1) }; return out }
internal operator fun Long.contains(s: Int) = this shr s and 1L == 1L

/** One bead sewn: [from] was spun half a turn about the middle of [q] and [r] and landed on [at]. */
internal data class Stitch(val at: Int, val from: Int, val q: Int, val r: Int)
/** A cloth: beads already on, knots that take no bead, marks to fill, and how many beads there are to do it. */
internal data class Cloth(val beads: List<Int>, val knots: List<Int>, val marks: List<Int>, val most: Int)

internal object Sewing {
    fun inLine(a: Int, b: Int, c: Int) = (across(b) - across(a)) * (up(c) - up(a)) == (up(b) - up(a)) * (across(c) - across(a))
    /** Where [p] lands when it is spun over the middle of [q] and [r]: Q + R − P. Null off the cloth, or when the three stand in one row. */
    fun spun(p: Int, q: Int, r: Int): Int? { if (inLine(p, q, r)) return null; val x = across(q) + across(r) - across(p); val y = up(q) + up(r) - up(p); return if (x in 0 until WIDE && y in 0 until WIDE) spot(x, y) else null }
    /** The three spots that make a parallelogram with a, b and c, as far as they lie on the cloth. */
    fun fourths(a: Int, b: Int, c: Int): List<Stitch> = listOf(Triple(a, b, c), Triple(b, a, c), Triple(c, a, b)).mapNotNull { (p, q, r) -> spun(p, q, r)?.let { Stitch(it, p, q, r) } }

    /** Spots open after bead [d] joins [on], when [open] were open before. */
    fun grow(open: Long, on: Long, d: Int, knots: Long): Long { var out = open; val l = on.spots(); for (i in l.indices) for (j in 0 until i) { val a = l[i]; val b = l[j]; if (inLine(a, b, d)) continue; for (k in 0..2) { val s = (if (k == 0) spun(a, b, d) else if (k == 1) spun(b, a, d) else spun(d, a, b)) ?: continue; out = out or (1L shl s) } }
        return out and on.inv() and knots.inv() and (1L shl d).inv() }
    fun open(on: Collection<Int>, knots: Long): Long { var o = 0L; var s = 0L; for (b in on) { o = grow(o, s, b, knots); s = s or (1L shl b) }; return o and s.inv() }
    /** Every spot that some order of sewing can reach. */
    fun reach(on: Collection<Int>, knots: Long): Long { var s = bits(on); var o = open(on, knots); while (o != 0L) { val d = java.lang.Long.numberOfTrailingZeros(o); o = grow(o, s, d, knots); s = s or (1L shl d) }; return s }
    /** Every spot a bead could ever land on, however many there are: the first beads and the knots left out. */
    fun green(c: Cloth): Long = reach(c.beads, 0L) and bits(c.beads).inv() and bits(c.knots).inv()
    /** The three already there that hold a bead at [d]; null when no three do. */
    fun holds(d: Int, on: Long): Stitch? { val l = on.spots(); for (q in l) for (r in l) if (q < r) { val x = across(q) + across(r) - across(d); val y = up(q) + up(r) - up(d); if (x in 0 until WIDE && y in 0 until WIDE) { val p = spot(x, y); if (p in on && p != q && p != r && !inLine(p, q, r)) return Stitch(d, p, q, r) } }; return null }
    /** The beads of [laid] in an order in which each finds its three: first as they were laid, else in any order that works. The ones that never find partners are left over. */
    fun sew(c: Cloth, laid: List<Int>): Pair<List<Stitch>, List<Int>> { var on = bits(c.beads); val left = laid.toMutableList(); val done = ArrayList<Stitch>()
        while (true) { val s = left.firstNotNullOfOrNull { holds(it, on) } ?: break; done += s; on = on or (1L shl s.at); left.remove(s.at) }; return done to left }
    fun fills(c: Cloth, laid: List<Int>) = laid.size <= c.most && laid.none { it in c.knots || it in c.beads } && laid.containsAll(c.marks) && sew(c, laid).second.isEmpty()

    /** Every different set of [k] beads that can be sewn, with what is then open. */
    private fun layers(c: Cloth, k: Int): Map<Long, Long> { val knots = bits(c.knots); var now = mapOf(bits(c.beads) to open(c.beads, knots)); repeat(k) { val next = HashMap<Long, Long>(); for ((s, o) in now) for (d in o.spots()) { val t = s or (1L shl d); if (t !in next) next[t] = grow(o, s, d, knots) }; now = next }; return now }
    /** The fewest beads that fill all marks; null when more than [most]. */
    fun fewest(c: Cloth, most: Int = c.most): Int? { val want = bits(c.marks); val knots = bits(c.knots); var now = mapOf(bits(c.beads) to open(c.beads, knots)); for (k in 0..most) { if (now.keys.any { it and want == want }) return k; if (k == most) break
        val next = HashMap<Long, Long>(); for ((s, o) in now) { val miss = java.lang.Long.bitCount(want and s.inv()); if (miss > most - k) continue; for (d in (if (miss == most - k) o and want else o).spots()) { val t = s or (1L shl d); if (t !in next) next[t] = grow(o, s, d, knots) } }; now = next }; return null }
    fun answers(c: Cloth, k: Int = c.most): List<List<Int>> { val on = bits(c.beads); val want = bits(c.marks); return layers(c, k).keys.filter { it and want == want }.map { (it and on.inv()).spots() } }
    /** How often beads sewn at random, each by the rule, fill all marks with [k] beads. */
    fun luck(c: Cloth, k: Int = c.most): Double { val want = bits(c.marks); val knots = bits(c.knots); val memo = HashMap<Long, Double>()
        fun go(s: Long, o: Long, left: Int): Double { val miss = want and s.inv(); if (miss == 0L) return 1.0; val n = java.lang.Long.bitCount(miss); if (n > left || o == 0L) return 0.0; memo[s]?.let { return it }; var v = 0.0; for (d in (if (n == left) o and miss else o).spots()) v += go(s or (1L shl d), grow(o, s, d, knots), left - 1); return (v / java.lang.Long.bitCount(o)).also { memo[s] = it } }
        return go(bits(c.beads), open(c.beads, knots), k) }
    /** One game by someone who always takes a mark when it is open, and else the open spot nearest to a mark. */
    private fun greedy(c: Cloth, r: Random): Boolean { val want = bits(c.marks); val knots = bits(c.knots); var s = bits(c.beads); var o = open(c.beads, knots)
        repeat(c.most) { val miss = want and s.inv(); if (miss == 0L) return true; if (o == 0L) return false; val hit = o and miss; val from = if (hit != 0L) hit.spots() else { val m = miss.spots(); fun far(d: Int): Double { return m.minOf { place(it) far place(d) } }; val l = o.spots(); val low = l.minOf(::far); l.filter { far(it) < low + 1e-9 } }; val d = from.random(r); o = grow(o, s, d, knots); s = s or (1L shl d) }
        return want and s.inv() == 0L }
    fun greed(c: Cloth, r: Random, games: Int = 30) = (1..games).count { greedy(c, r) } / games.toDouble()

    /** Checked by hand: to reach the top right, first go bottom left. No other four spots can do it, and three beads cannot. */
    val CHECKED = Cloth(listOf(spot(0, 4), spot(2, 3), spot(3, 1)), listOf(spot(0, 0), spot(0, 3), spot(0, 5), spot(2, 2), spot(3, 4), spot(4, 1), spot(4, 2), spot(5, 3)), listOf(spot(1, 5), spot(4, 5)), 4)

    private fun three(r: Random): List<Int> { while (true) { val l = List(3) { r.nextInt(WIDE * WIDE) }; if (l.toSet().size == 3 && !inLine(l[0], l[1], l[2])) return l } }
    /** A cloth that needs exactly [k] beads: 1 to 4. For one bead, all three of its spots lie on the cloth and are open, and there is no mark. */
    fun make(k: Int, r: Random): Cloth {
        if (k <= 1) { repeat(2000) { val b = three(r); if (fourths(b[0], b[1], b[2]).size == 3 && b.indices.all { i -> (place(b[i]) far place(b[(i + 1) % 3])) in 1.4..4.3 } && abs((place(b[1]) - place(b[0])) cross (place(b[2]) - place(b[0]))) >= 2.0) return Cloth(b, emptyList(), emptyList(), 3) }
            return Cloth(listOf(spot(1, 1), spot(3, 2), spot(2, 4)), emptyList(), emptyList(), 3) }
        val (knots, marks, most) = when (k) { 2 -> Triple(4, 1, 0.18); 3 -> Triple(6, 2, 0.05); else -> Triple(8, 2, 0.03) }
        repeat(1000) { val b = three(r); val free = (0 until WIDE * WIDE).filter { it !in b }.shuffled(r); val h = free.take(knots); val near = (reach(b, bits(h)) and bits(b).inv()).spots(); if (near.size < marks) return@repeat; val c = Cloth(b, h.sorted(), near.shuffled(r).take(marks).sorted(), k)
            if (fewest(c) == k && luck(c) <= most && (k < 4 || greed(c, r) <= 0.1)) return c }
        return if (k == 4) CHECKED else if (k == 3) Cloth(CHECKED.beads, CHECKED.knots, listOf(spot(1, 5), spot(0, 1)), 3) else Cloth(CHECKED.beads, CHECKED.knots, listOf(spot(1, 5)), 2) }
    /** An order that nobody can sew, however many beads they have: the three beads only ever land some steps apart, and a mark lies between. */
    fun never(r: Random): Cloth { repeat(1000) { val b = three(r); val (o, p, q) = b.map(::place); if (abs((p - o) cross (q - o)) < 1.5) return@repeat; val clear = reach(b, 0L); val off = (0 until WIDE * WIDE).filter { it !in clear }; if (off.size < 8 || java.lang.Long.bitCount(clear) < 6) return@repeat
            val marks = listOf(off.random(r), (clear and bits(b).inv()).spots().random(r)).sorted(); val h = (0 until WIDE * WIDE).filter { it !in b && it !in marks }.shuffled(r).take(4).sorted(); return Cloth(b, h, marks, 4) }
        return Cloth(listOf(spot(0, 0), spot(2, 0), spot(0, 2)), listOf(spot(3, 3)), listOf(spot(4, 4), spot(3, 5)), 4) }
}
