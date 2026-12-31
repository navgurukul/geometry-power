package org.navgurukul.geometry.g03

import kotlin.math.abs
import kotlin.random.Random

// The rules of the game "Keep the Washing Dry", without any drawing.
// A garden is a half round (or, later, a full one) with a mark every 5°. Places count anticlockwise from its right end.

internal enum class Kind(val word: String) { BED("the bed"), WASH("the washing"), CAT("the cat"), PATH("the path") }
/** A strip of garden as seen from the tap. In a full garden [to] may pass 360. */
internal data class Band(val kind: Kind, val from: Int, val to: Int) { val wide get() = to - from; fun has(p: Double) = p > from && p < to || p + 360 > from && p + 360 < to }

/** [round]: 180 or 360. [left]: the numbers count from the left wall. [rain]: every number but 90 is washed off. */
internal data class Garden(val level: Int, val bands: List<Band>, val nozzles: List<Int>, val round: Int = 180, val left: Boolean = false, val rain: Boolean = false) {
    val beds = bands.filter { it.kind == Kind.BED }
    val cells get() = round / 5
    /** What is written at a place. */
    fun mark(p: Int) = if (round == 360) Math.floorMod(p, 360) else if (left) 180 - p else p
    /** The two marks of a bed and its width, as the learner would write it. */
    fun sum(b: Band) = if (mark(b.to) < mark(b.from) && round == 360) "(360° − ${mark(b.from)}°) + ${mark(b.to)}° = ${b.wide}°" else takeAway(mark(b.from), mark(b.to))
    /** Different ways to share the nozzles out so that each bed is filled exactly. */
    val ways: Int by lazy { count(0, IntArray(beds.size)) }
    private fun count(i: Int, got: IntArray): Int { if (i == nozzles.size) return if (beds.indices.all { got[it] == beds[it].wide }) 1 else 0
        var n = count(i + 1, got); for (b in beds.indices) if (got[b] + nozzles[i] <= beds[b].wide) { got[b] += nozzles[i]; n += count(i + 1, got); got[b] -= nozzles[i] }; return n }
    /** One plan that works: where each nozzle starts, or null when it is spare. */
    fun solve(): List<Int?>? { val home = arrayOfNulls<Int>(nozzles.size)
        fun go(i: Int, got: IntArray): Boolean { if (i == nozzles.size) return beds.indices.all { got[it] == beds[it].wide }
            for (b in beds.indices) if (got[b] + nozzles[i] <= beds[b].wide) { got[b] += nozzles[i]; home[i] = b; if (go(i + 1, got)) return true; home[i] = null; got[b] -= nozzles[i] }
            return go(i + 1, got) }
        if (!go(0, IntArray(beds.size))) return null
        val next = beds.map { it.from }.toIntArray(); return nozzles.mapIndexed { i, n -> home[i]?.let { b -> next[b].also { next[b] += n } } } }
    fun pour(at: List<Int?>) = Poured(this, at)
    /** The problem a bed sets, for the report. */
    fun ask(b: Band): GapRead { val lo = if (left) 180 - b.to else b.from; return GapRead(Corner(b.wide), Span3(lo, lo + b.wide)) }
}

/** What the water did. */
internal class Poured(val g: Garden, val at: List<Int?>) {
    /** How often each 5° of garden got wet. */
    val wet = IntArray(g.cells)
    /** Degrees thrown over the wall. */
    var over = 0; private set
    init { at.forEachIndexed { i, s -> if (s != null) for (k in 0 until g.nozzles[i] / 5) { val c = s / 5 + k; if (g.round == 360) wet[c % g.cells]++ else if (c in wet.indices) wet[c]++ else over += 5 } } }
    fun kind(cell: Int) = g.bands.firstOrNull { it.has(cell * 5 + 2.5) }?.kind ?: Kind.PATH
    val dry = wet.indices.filter { kind(it) == Kind.BED && wet[it] == 0 }
    val twice = wet.indices.filter { wet[it] > 1 }
    val spoiled = wet.indices.filter { kind(it) != Kind.BED && wet[it] > 0 }.map(::kind).toSet()
    val won = dry.isEmpty() && twice.isEmpty() && spoiled.isEmpty() && over == 0
    /** How much water was meant for a bed: every nozzle that starts in it, or null when none does. */
    fun meant(b: Band): Int? = at.withIndex().filter { (_, s) -> s != null && b.has(s + 0.5) }.takeIf { it.isNotEmpty() }?.sumOf { (i, _) -> g.nozzles[i] }
    /** Told by what can be seen: the worst thing first. */
    val say: String get() = when {
        won -> if (g.beds.size > 1) "Every bed is wet, and nothing else." else "The bed is wet, and nothing else."
        Kind.CAT in spoiled -> "The water ran on and woke 'the cat'."
        Kind.WASH in spoiled -> "The water ran on over 'the washing'."
        over > 0 -> "The water went over 'the wall'."
        Kind.PATH in spoiled -> "The water ran on over 'the path'."
        twice.isNotEmpty() -> "One place got water 'twice'. That is a puddle now."
        else -> "${dry.size * 5}° of soil is still 'dry'."
    }
}

internal object Gardens {
    const val LAST = 7
    private val SIZES = (15..80 step 5).toList()
    /** Reading marks wrongly must not work by luck: it has to miss by 10° or more. No bed starts or ends at 90. */
    private fun fair(b: Band) = b.from != 90 && b.to != 90 && b.from >= 10 && abs(abs(180 - b.from - b.to) - b.wide) >= 10
    /** What stands on each dry strip: the washing on the widest, a cat where there is room to lie down, a path on the rest. */
    private fun dress(gaps: List<Int>, rng: Random): List<Kind> { val by = gaps.indices.shuffled(rng).sortedByDescending { gaps[it] }; val out = MutableList(gaps.size) { Kind.PATH }; out[by[0]] = Kind.WASH; if (by.size > 1 && gaps[by[1]] >= 20) out[by[1]] = Kind.CAT; return out }

    /** Beds of these widths with dry strips of at least 10° round them, in a half round. Null when they don't fit. */
    private fun lay(rng: Random, widths: List<Int>): List<Band>? { var spare = 180 - widths.sum() - 10 * (widths.size + 1); if (spare < 15) return null
        val gaps = IntArray(widths.size + 1) { 10 }; gaps[rng.nextInt(gaps.size)] += 15; spare -= 15; while (spare > 0) { gaps[rng.nextInt(gaps.size)] += 5; spare -= 5 }
        val kinds = dress(gaps.toList(), rng); var p = 0; val out = ArrayList<Band>(); for (i in gaps.indices) { out += Band(kinds[i], p, p + gaps[i]); p += gaps[i]; if (i < widths.size) { out += Band(Kind.BED, p, p + widths[i]); p += widths[i] } }; return out }

    /** [gap] gives how far apart sizes must stand for this learner's eye. */
    fun make(level: Int, rng: Random, gap: (Double) -> Double = { 12.0 }): Garden { while (true) { val g = when (level) {
        1 -> { val w = 5 * rng.nextInt(5, 17); val bs = lay(rng, listOf(w)) ?: continue; val b = bs[1]; Garden(1, bs, baits(rng, b, listOf(w), 3)) }
        2 -> { val two = SIZES.shuffled(rng).take(2); val bs = lay(rng, listOf(two.sum())) ?: continue; Garden(2, bs, baits(rng, bs[1], two, 4)) }
        5 -> { val w = 5 * rng.nextInt(6, 27); val bs = lay(rng, listOf(w)) ?: continue; val step = ((gap(w.toDouble()) + 4.99) / 5).toInt().coerceIn(3, 8) * 5; val others = listOf(w - 2 * step, w - step, w + step, w + 2 * step).filter { it in 15..165 }.shuffled(rng); if (others.size < 2) continue
            val three = (others.take(2) + w); if (three.sorted().zipWithNext().any { (a, b) -> b - a < step }) continue; Garden(5, bs, three.shuffled(rng), rain = true) }
        6 -> full(rng) ?: continue
        else -> { val ns = SIZES.shuffled(rng).take(5); val bs = lay(rng, listOf(ns[0] + ns[1], ns[2] + ns[3])) ?: continue; Garden(level.coerceIn(3, 4), bs, ns.shuffled(rng), left = level == 4) }
    }
        if (g.nozzles.toSet().size == g.nozzles.size && g.ways == 1 && (g.round == 360 || g.beds.all(::fair))) return g } }

    /** The right nozzles, and spares that would tempt someone who reads only one mark, or one mark from each row. */
    private fun baits(rng: Random, b: Band, right: List<Int>, n: Int): List<Int> { val first = right[0]; val tempt = listOf(b.to - (b.wide - first), abs(180 - b.from - b.to) - (b.wide - first)).filter { it in 15..120 && it !in right }
        val out = LinkedHashSet(right); for (t in tempt) if (out.size < n) out += t; while (out.size < n) out += SIZES.random(rng); return out.shuffled(rng) }

    /** A full garden: two beds, and one of them lies across the zero mark. */
    private fun full(rng: Random): Garden? { val ns = (20..80 step 5).toList().shuffled(rng).take(5); val a = ns[0] + ns[1]; val b = ns[2] + ns[3]; val start = 360 - 5 * rng.nextInt(3, (a / 5 - 2).coerceAtLeast(4)); val end = start + a; if (end < 375) return null
        val room = 360 - a - b; if (room < 50) return null; val g1 = 5 * rng.nextInt(3, room / 5 - 5); val b0 = end - 360 + g1; val b1 = b0 + b; if (start - b1 < 15) return null
        val mid = b1 + (start - b1) / 10 * 5; val cuts = if (mid - b1 >= 10 && start - mid >= 10) listOf(end - 360 to b0, b1 to mid, mid to start) else listOf(end - 360 to b0, b1 to start); val ks = dress(cuts.map { it.second - it.first }, rng); val dry = cuts.mapIndexed { i, (a, z) -> Band(ks[i], a, z) }
        return Garden(6, listOf(Band(Kind.BED, start, end), dry[0], Band(Kind.BED, b0, b1)) + dry.drop(1), ns.shuffled(rng), 360) }

    /** Level 7: a garden the learner lays out. Each bed must need two nozzles, or it is no puzzle. */
    fun own(edges: List<Int>, nozzles: List<Int>): Garden = Garden(7, listOf(Band(Kind.WASH, 0, edges[0]), Band(Kind.BED, edges[0], edges[1]), Band(Kind.CAT, edges[1], edges[2]), Band(Kind.BED, edges[2], edges[3]), Band(Kind.PATH, edges[3], 180)), nozzles)
    /** Whether one nozzle alone would do for a bed, which makes the garden too easy. */
    fun tooEasy(g: Garden) = g.beds.any { b -> b.wide in g.nozzles }
/** Whether these four nozzles can make a puzzle with one answer that needs two of them for each bed. */
    fun canBe(ns: List<Int>): Boolean = listOf(1, 2, 3).any { k -> val w1 = ns[0] + ns[k]; val w2 = ns.sum() - w1; w1 + w2 <= 150 && own(listOf(10, 10 + w1, 20 + w1, 20 + w1 + w2), ns).let { it.ways == 1 && !tooEasy(it) } }
    fun start(rng: Random): Pair<List<Int>, List<Int>> { while (true) { val ns = SIZES.shuffled(rng).take(4).sorted(); if (!canBe(ns)) continue; val e = listOf(5 * rng.nextInt(2, 6), 5 * rng.nextInt(10, 15), 5 * rng.nextInt(18, 23), 5 * rng.nextInt(28, 34)); if (own(e, ns).ways == 0) return e to ns } }
}
