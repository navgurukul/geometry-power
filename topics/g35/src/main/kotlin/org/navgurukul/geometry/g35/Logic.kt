package org.navgurukul.geometry.g35

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.math.Rat
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt
import kotlin.random.Random

// Everything that can be right or wrong when a thing grows, without a screen: the three rules, the wrong ones, legs, cuts, herds and drawn shapes.

/** The wrong ideas, by the ids that are saved on phones. */
internal object Bug {
    const val DOUBLE = "double-all"; const val SQUARE = "stop-at-square"; const val COUNT = "times-by-count"; const val EDGE = "edge-grows-too"
    const val BOXES = "boxes-only"; const val BACK = "back-straight"; const val STRONG = "strong-as-before"; const val CUBE = "always-cube"
    val ALL = listOf(DOUBLE, SQUARE, COUNT, EDGE, BOXES, BACK, STRONG, CUBE)
}

// ------------------------------------------------------------------------------------------------ numbers as we write them

internal val Int.r get() = Rat.of(this)
internal fun rat(n: Int, d: Int) = Rat.of(n, d)
internal val HALF = rat(1, 2); internal val ONE_AND_HALF = rat(3, 2)
private const val PARTS = "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞"
private val PART_OF = listOf(1 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 1 to 6, 5 to 6, 1 to 8, 3 to 8, 5 to 8, 7 to 8)
/** 7½, ⅔, 3⅜, 8000: one way of writing each number, so two answers can be compared. */
internal fun num(v: Rat): String { if (v.sign < 0) return "−" + num(-v)
    val whole = v.n / v.d; val rest = (v.n % v.d).toInt(); if (rest == 0) return "$whole"
    val i = PART_OF.indexOf(rest to v.d.toInt()); val part = if (i >= 0) "${PARTS[i]}" else "$rest/${v.d}"
    return if (whole == 0L) part else if (i >= 0) "$whole$part" else "$whole $part" }
/** The same for reading: 8,000. */
internal fun big(v: Rat): String = if (v.isInt && v.n >= 1000) "%,d".format(java.util.Locale.US, v.n) else num(v)
internal fun big(v: Int) = big(v.r)
/** A size that is still changing: 2, 2½, 2¼, else 2.3. */
internal fun soft(v: Double): String { for (d in intArrayOf(1, 2, 4)) { val n = Math.round(v * d); if (abs(v - n / d.toDouble()) < 2e-3) return num(rat(n.toInt(), d)) }; return "${Math.round(v * 10) / 10.0}" }
/** "twice as tall", "3 times as tall", "half as tall". */
internal fun asMuch(k: Rat, how: String) = when (k) { 2.r -> "twice as $how"; HALF -> "half as $how"; else -> "${num(k)} times as $how" }
/** "twice the paper", "9 times the paper". */
internal fun timesThe(k: Rat, what: String) = when (k) { 2.r -> "twice the $what"; HALF -> "half the $what"; else -> "${big(k)} times the $what" }

// ------------------------------------------------------------------------------------------------ the rule, and what people do instead

/** One small thing grows evenly, [k] times as tall, as long and as wide. */
internal object Grow {
    fun line(k: Rat) = k
    fun cover(k: Rat) = k * k
    fun fill(k: Rat) = k * k * k
    /** What one tile under the feet carries, times what it did. */
    fun load(k: Rat) = fill(k) / cover(k)
    /** The legs of the small elephant are a fifth of its clay. */
    val LEGS = rat(1, 5)
    /** The same with legs [w] times as thick again as the shape asks for: they weigh more, and stand on more tiles. */
    fun load(k: Rat, w: Rat) = fill(k) * (1.r - LEGS + LEGS * w * w) / (cover(k) * w * w)
    fun load(k: Double, w: Double) = k * (0.8 + 0.2 * w * w) / (w * w)
    /** However thick the legs, they press at least this hard: they must carry themselves. */
    fun legsAlone(k: Rat) = load(k) * LEGS
    /** Clay when the three stretches differ. */
    fun ways(up: Int, long: Int, wide: Int) = up * long * wide

    /** What each wrong rule says of a cover. Null where it says nothing special. */
    fun coverBy(bug: String, k: Rat, box: Boolean): Rat? = when (bug) { Bug.DOUBLE -> k; Bug.COUNT -> if (k > 1.r && k != 2.r) k * 2.r else null; Bug.BOXES -> if (box) null else k; Bug.EDGE, Bug.SQUARE -> cover(k); else -> null }
    /** The same for a filling. Three times 3 is also 3 squared, so then nobody can tell which rule it was. */
    fun fillBy(bug: String, k: Rat, box: Boolean): Rat? = when (bug) { Bug.DOUBLE -> k; Bug.SQUARE -> cover(k); Bug.COUNT -> if (k > 1.r && k != 3.r) k * 3.r else null; Bug.BOXES -> if (box) null else k; Bug.EDGE -> fill(k); else -> null }
    fun lineBy(bug: String, k: Rat): Rat = if (bug == Bug.EDGE) cover(k) else k
}

// ------------------------------------------------------------------------------------------------ a cube, cut

/** A cube of side [a], cut so many times across each way. */
internal data class Cuts(val a: Int, val x: Int = 0, val y: Int = 0, val z: Int = 0) {
    val pieces get() = (x + 1) * (y + 1) * (z + 1)
    /** Every cut opens two new faces, each as big as a face of the whole cube. */
    val outside get() = 2 * a * a * (x + y + z + 3)
    val was get() = 6 * a * a
    val even get() = x == y && y == z
    fun and(way: Int) = when (way) { 0 -> copy(x = x + 1); 1 -> copy(y = y + 1); else -> copy(z = z + 1) }
    fun has(way: Int) = when (way) { 0 -> x; 1 -> y; else -> z }
    companion object { /** The share of a cube of side [a] that heat has reached after going in [d] from every face. */
        fun warm(a: Double, d: Double) = 1 - ((a - 2 * d).coerceAtLeast(0.0) / a).let { it * it * it } }
}

// ------------------------------------------------------------------------------------------------ a shape drawn with a finger

/** A closed outline and what it takes: thread along its edge, squares of ground inside. [cell] is the side of one square. */
internal class Plot35(val ps: List<P>, val cell: Double) {
    val thread = perimeter(ps) / cell
    val ground = area(ps) / (cell * cell)
    /** How much edge for its size: 1 for a round one, more for a wild one. */
    val wild = perimeter(ps) / (2 * sqrt(Math.PI * area(ps)))
    fun grown(k: Double) = Plot35(ps.map { it * k }, cell)
    companion object {
        /** What a finger drew, thinned out and closed; null when it crosses itself or is too small to be a garden. */
        fun of(raw: List<P>, room: Double): List<P>? { if (raw.size < 8) return null
            val step = room / 60; val ps = ArrayList<P>(); for (p in raw) if (ps.isEmpty() || (ps.last() far p) >= step) ps += p
            while (ps.size > 3 && (ps.last() far ps.first()) < step) ps.removeAt(ps.size - 1)
            // A hand often runs a little past its own start: what sticks out behind the crossing is cut off.
            fun tidy(): List<P>? { for (cut in 0..ps.size / 6) for (head in 0..cut) { val q = ps.subList(head, ps.size - (cut - head)); if (q.size >= 6 && simple(q)) return q.toList() }; return null }
            val q = tidy() ?: return null; return if (area(q) < room * room * 0.03) null else q }
    }
}

// ------------------------------------------------------------------------------------------------ the herd

/** Elephants of one shape. [halves] are their sizes in halves of the small one, biggest first. */
internal data class Herd(val halves: List<Int>) {
    /** Kept in halves, quarters and eighths, so that everything is whole. [straw]: anyone more than 3 times as tall is hollow, and only its skin is clay. */
    fun needs(straw: Boolean) = Needs(halves.sum(), halves.sumOf { it * it }, halves.sumOf { clay(it, straw) })
    val text get() = halves.joinToString(", ") { num(rat(it, 2)) }
    val sizes get() = halves.map { rat(it, 2) }
    companion object { fun clay(h: Int, straw: Boolean) = if (straw && h > 6) 2 * h * h else h * h * h
        fun of(vararg sizes: Int) = Herd(sizes.map { it * 2 }.sortedDescending()) }
}
internal data class Needs(val g2: Int, val s4: Int, val b8: Int) { val garlands get() = rat(g2, 2); val sheets get() = rat(s4, 4); val bags get() = rat(b8, 8) }
/** Which numbers of the note can be read, and whether it says how many elephants. */
internal data class Clues(val garlands: Boolean, val sheets: Boolean, val bags: Boolean, val count: Int? = null) { val many get() = listOf(garlands, sheets, bags).count { it }
    fun fits(a: Needs, b: Needs) = (!garlands || a.g2 == b.g2) && (!sheets || a.s4 == b.s4) && (!bags || a.b8 == b.b8) }

/** What came in, in the rain: how much of each, for elephants nobody can read. */
/** [not]: a herd that is known to fit as well; then another one is wanted. */
internal class Order(val level: Int, val herd: Herd, val clues: Clues, val sizes: List<Int>, val straw: Boolean, val not: Herd? = null) {
    val needs = herd.needs(straw)
    fun wins(h: Herd) = h.text != not?.text && clues.fits(h.needs(straw), needs) && (clues.count == null || h.halves.size == clues.count)
    /** Every herd the note allows. */
    val fitting: List<Herd> by lazy { Herds.fitting(needs, clues, sizes, straw).filter { it.text != not?.text } }
    /** What a learner with a wrong rule would make, when that rule leaves one herd and not the true one. */
    fun bugs(): Map<String, String> { val out = LinkedHashMap<String, String>(); if (not != null) return out
        for ((bug, clay) in listOf<Pair<String, (Int) -> Int>>(Bug.DOUBLE to { h -> 4 * h }, Bug.SQUARE to { h -> 2 * h * h })) { val cover: (Int) -> Int = if (bug == Bug.DOUBLE) { h -> 2 * h } else { h -> h * h }
            val got = Herds.search(needs, clues, sizes, cover, clay, 2).singleOrNull() ?: continue; if (got.text != herd.text && !wins(got)) out[bug] = got.text }
        return out }
}

internal object Herds {
    const val MOST = 15
    private val WHOLE = listOf(2, 4, 6, 8, 10); private val HALVES = listOf(2, 3, 4, 5, 6, 8)
    /** The order worked through in the design: 10 garlands, 30 sheets, 100 bags. */
    val SURE = Order(3, Herd.of(4, 3, 2, 1), Clues(true, true, true), WHOLE, false)

    fun fitting(n: Needs, c: Clues, sizes: List<Int>, straw: Boolean, most: Int = Int.MAX_VALUE) = search(n, c, sizes, { it * it }, { Herd.clay(it, straw) }, most)
    /** Every herd of at most fifteen garlands that uses up what can be read, by any rule for cover and clay. */
    fun search(n: Needs, c: Clues, sizes: List<Int>, cover: (Int) -> Int, clay: (Int) -> Int, most: Int = Int.MAX_VALUE): List<Herd> { val big = sizes.sortedDescending(); val cov = big.map(cover); val cl = big.map(clay); val out = ArrayList<Herd>(); val now = ArrayList<Int>()
        val g0 = if (c.garlands) n.g2 else 2 * MOST; val s0 = if (c.sheets) n.s4 else Int.MAX_VALUE / 4; val b0 = if (c.bags) n.b8 else Int.MAX_VALUE / 4
        fun go(i: Int, g: Int, s: Int, b: Int) { if (out.size >= most) return
            if (now.isNotEmpty() && (!c.garlands || g == 0) && (!c.sheets || s == 0) && (!c.bags || b == 0) && (c.count == null || now.size == c.count)) out += Herd(now.toList())
            if (c.count != null && now.size >= c.count) return
            for (j in i until big.size) { val h = big[j]; if (h > g || cov[j] > s || cl[j] > b) continue; now += h; go(j, g - h, s - cov[j], b - cl[j]); now.removeAt(now.size - 1) } }
        go(0, g0, s0, b0); return out }

    /** A fresh order that only one herd fits. Built from its answer, so it can always be made. */
    fun make(level: Int, rng: Random): Order { if (level == 6) return twin(rng); val sizes = if (level == 4) HALVES else WHOLE; val straw = level == 5
        val many = when (level) { 1 -> 2; 2 -> 3; else -> 4 }
        repeat(200) { val n = if (level >= 3) many + rng.nextInt(2) else many; val hs = List(n) { sizes.random(rng) }.sortedDescending(); if (hs.sum() > 2 * MOST) return@repeat
            if (level <= 2 && hs.toSet().size < n || level >= 3 && hs.toSet().size < 3 || level == 4 && hs.none { it % 2 == 1 } || level == 5 && hs[0] <= 6) return@repeat
            val clues = when (level) { 1 -> Clues(false, false, true, 2); 2 -> Clues(true, false, true, 3); else -> Clues(true, true, true) }
            val o = Order(level, Herd(hs), clues, sizes, straw); if (fitting(o.needs, clues, sizes, straw, 2).size == 1) return o }
        return when (level) { 1 -> Order(1, Herd.of(3, 2), Clues(false, false, true, 2), WHOLE, false); 2 -> Order(2, Herd.of(4, 2, 1), Clues(true, false, true, 3), WHOLE, false); else -> SURE } }

    /** Level 6 turns it round: one herd is known, and just one other takes the same gold and the same garlands. Only their clay tells them apart. */
    fun twin(rng: Random): Order { repeat(400) { val h = Herd(List(2 + rng.nextInt(3)) { WHOLE.random(rng) }.sortedDescending()); if (h.halves.sum() <= 2 * MOST) twinOf(h)?.let { return it } }; return twinOf(Herd.of(3, 3))!! }
    fun twinOf(h: Herd): Order? { val two = fitting(h.needs(false), TWO, WHOLE, false, 3); return if (two.size == 2 && two.all { it.halves.size <= 5 }) Order(6, two.first { it.text != h.text }, TWO, WHOLE, false, h) else null }
    private val TWO = Clues(true, true, false)

    /** What can be said next from the numbers alone, never naming the whole herd. */
    fun nudges(o: Order): List<String> { val out = ArrayList<String>(); val n = o.needs; val c = o.clues; val tall = o.herd.halves.max(); val name = num(rat(tall, 2)); val biggest = "The biggest in ${if (o.not == null) "this herd" else "the other herd"} is '${name}'."
        if (o.not != null) { val b = num(rat(o.not.halves.max(), 2)); return listOf("One of size $b takes $b garlands, and $b × $b = '${num(rat(o.not.halves.max(), 2) * rat(o.not.halves.max(), 2))}' sheets.", if (tall == o.not.halves.max()) "Keep the one of size $b. What 'else' would take as much as the rest?" else "Try a biggest one that is 'not' $b, and see what is left.", biggest) }
        out += if (o.straw) "Bags for each sheet: a solid one as many as it is 'tall', a hollow one '1'." else if (c.sheets) "An elephant takes as many 'bags a sheet' as it is tall." else "Try the 'biggest' one first. How much clay does it leave?"
        val top = o.sizes.filter { Herd.clay(it, o.straw) <= n.b8 && (!c.garlands || it <= n.g2) && (!c.sheets || it * it <= n.s4) }
        if (c.sheets && !o.straw) { val per = n.bags / n.sheets; val low = floor(per.toDouble() + 1e-9).toInt(); if (low >= 1 && !per.isInt) out += "${big(n.bags)} ÷ ${num(n.sheets)} is over $low, so someone is 'taller than $low'." }
        val over = o.sizes.filter { Herd.clay(it, o.straw) > n.b8 }.minOrNull()
        out += if (over != null) "One of size ${num(rat(over, 2))} takes ${num(rat(Herd.clay(over, o.straw), 8))} bags: too many." else "One of size ${num(rat(top.max(), 2))} takes ${num(rat(Herd.clay(top.max(), o.straw), 8))} bags. Try it, and see what is left."
        out += biggest
        return out }
}

/** What happens when a herd is made from the clay that came: for each elephant how much of it there is, and whether it is dressed. */
internal class Made(val order: Order, val herd: Herd) { val n = order.needs; val got = herd.needs(order.straw); val c = order.clues
    val clay: List<Double>; val sheet: List<Boolean>; val garland: List<Boolean>
    init { var b = if (c.bags) n.b8 else Int.MAX_VALUE / 2; var s = if (c.sheets) n.s4 else Int.MAX_VALUE / 2; var g = if (c.garlands) n.g2 else Int.MAX_VALUE / 2
        clay = herd.halves.map { h -> val w = Herd.clay(h, order.straw); val f = minOf(1.0, b / w.toDouble()); b = maxOf(0, b - w); f }; sheet = herd.halves.map { h -> (s >= h * h).also { if (it) s -= h * h else s = 0 } }; garland = herd.halves.map { h -> (g >= h).also { if (it) g -= h else g = 0 } } }
    val wins = order.wins(herd)
    /** Why it is not the herd that was ordered, in what is short or left over. */
    val says: String get() { fun off(have: Int, used: Int, by: Int, what: String) = big(rat(kotlin.math.abs(have - used), by)).let { "'$it ${if (it == "1") what else what + "s"}'" }
        val right = listOfNotNull(if (c.bags) "clay" else null, if (c.sheets) "gold" else null); val so = if (right.isEmpty()) "" else "${right.joinToString(" and ").replaceFirstChar { it.uppercase() }} ${if (right.size == 1 ) "is" else "are"} right, but "
        fun bags(h: Herd) = big(h.needs(false).b8 / 8)
        return when { wins && order.not != null -> "Same garlands, same gold. But '${herd.text}' takes ${bags(herd)} bags, '${order.not.text}' takes ${bags(order.not)}."; herd.text == order.not?.text -> "That is '${herd.text}' again. Which 'other' herd takes as much?"; wins -> "Nothing left, nothing short: '${herd.text}'."; c.count != null && herd.halves.size != c.count -> "The note says '${c.count} elephants', and here ${if (herd.halves.size == 1) "is" else "are"} ${herd.halves.size}."
            c.bags && got.b8 > n.b8 -> "The clay runs out: ${off(n.b8, got.b8, 8, "bag")} short."; c.bags && got.b8 < n.b8 -> "All made, but ${off(n.b8, got.b8, 8, "bag")} of clay ${if (n.b8 - got.b8 == 8) "is" else "are"} left over."
            c.sheets && got.s4 > n.s4 -> "${if (c.bags) "Clay is right, but the" else "The"} gold is ${off(n.s4, got.s4, 4, "sheet")} short."; c.sheets && got.s4 < n.s4 -> "${if (c.bags) "Clay is right, but " else "All dressed, but "}${off(n.s4, got.s4, 4, "sheet")} of gold ${if (n.s4 - got.s4 == 4) "is" else "are"} left."
            got.g2 > n.g2 -> "$so${off(n.g2, got.g2, 2, "garland")} short."; else -> "$so${off(n.g2, got.g2, 2, "garland")} ${if (n.g2 - got.g2 == 2) "is" else "are"} left." } } }

/** Reads a typed number: null when it is none, true when it is right however it is written or rounded. */
internal fun isRight(typed: String, truth: Rat): Boolean? = when (Exact.of(truth).judge(typed)) { Exact.Typed.UNREAD -> null; Exact.Typed.OFF -> false; else -> true }
/** What was typed, in our own way of writing, so that it can be matched to a wrong rule. */
internal fun asWritten(typed: String): String = Exact.parse(typed)?.rational?.let { num(it) } ?: typed

/** The same for reading back to the learner: 8,000. */
internal fun readBack(typed: String): String = Exact.parse(typed)?.rational?.let { big(it) } ?: typed
