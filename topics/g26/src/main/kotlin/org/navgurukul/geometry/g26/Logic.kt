package org.navgurukul.geometry.g26

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.math.Rat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The facts this topic stands on, with no screen in them. 'Rim' is the distance round, 'cover' the area, 'reach' the radius.

/** The wrong rules. Their ids are kept on phones for ever. */
internal object Bug {
    const val RIM = "rim-for-inside"; const val WIDTH = "width-as-radius"; const val DOUBLE = "double-double"; const val SQUARE = "always-square"
    const val RING = "width-squared"; const val SWAP = "arc-for-slice"; const val OTHER = "other-slice"; const val ARC = "arc-only"
    val ALL = listOf(RIM, WIDTH, DOUBLE, SQUARE, RING, SWAP, OTHER, ARC)
}

private val THOUSANDS = Regex("\\d{4,}")
/** 7854 reads better as 7,854. */
internal fun pretty(text: String) = text.replace(THOUSANDS) { it.value.reversed().chunked(3).joinToString(",").reversed() }
/** "188.5", "8", "7,854": no more figures than [places], and no empty ones. */
internal fun nice(v: Double, places: Int = 1): String {
    val m = 10.0.pow(places); val n = (abs(v) * m).roundToLong(); val f = if (places == 0) "" else (n % m.toLong()).toString().padStart(places, '0').trimEnd('0')
    return (if (v < 0 && n > 0) "−" else "") + pretty("${n / m.toLong()}") + if (f.isEmpty()) "" else ".$f" }
/** 4½, 3, ½. */
internal fun halves(v: Double): String { val n = (v * 2).roundToInt(); return if (n % 2 == 0) "${n / 2}" else if (n == 1) "½" else "${n / 2}½" }
/** [n]/[d] of a π. */
internal fun pi(n: Number, d: Int = 1): Exact = Exact.PI * n * Exact.of(Rat.of(1, d))
/** Near enough: half a figure of rounding, and π taken as 3.14 or 22/7, but no wrong rule (LogicTest tries them all). */
internal fun close(v: Double, truth: Double, by: Double = 0.015) = abs(v - truth) <= by * abs(truth) + 1e-9
/** What was typed, as a number: 25π, 78.5, 22/7×25. Null when it can't be read. */
internal fun read(text: String): Double? = Exact.parse(text)?.toDouble()?.takeIf { it.isFinite() && it > 0 }

// ---------------------------------------------------------------- straightening

/** A rope cut from a round: the band from [lo] to [hi] out from the middle, over [turn] degrees about the direction [dir]. Straight, it lies in [lane], starting at [from]. */
internal class Strand(val lo: Double, val hi: Double, val turn: Double, val dir: Double, val lane: Int, val from: Double, val first: Boolean) {
    val rho = (lo + hi) / 2; val wide = hi - lo
    /** The length of its middle line, which neither stretches nor shrinks when it is bent. */
    val long = turn * PI / 180 * rho
    val covers = long * wide
}
/** A round thing, or a slice or ring of it, from [c] out to [b] over [turn] degrees from direction [start], cut into two like halves of [n] ropes each. Straight, longest beside shortest, they fill one box. */
internal class Unrolled(val c: Double, val b: Double, val start: Double, val turn: Double, val n: Int) {
    val wide = b - c; val long = turn * PI / 360 * (b + c); val covers = turn / 360 * PI * (b * b - c * c)
    val strands: List<Strand> = run { val w = wide / n
        fun band(k: Int, dir: Double, lane: Int, from: Double, first: Boolean) = Strand(c + k * w, c + (k + 1) * w, turn / 2, dir, lane, from, first)
        val a = List(n) { j -> band(n - 1 - j, start + turn / 4, j, 0.0, true) }; a + List(n) { j -> band(j, start + 3 * turn / 4, j, a[j].long, false) } }
}
/** The mat of the rope yard: 50 cm from middle to rim, five ropes, each 10 cm thick. */
internal object Mat { const val REACH = 50.0; const val N = 5; const val THICK = 10.0
    /** Half of rope [k], 1 in the middle to 5 at the rim. */
    fun long(k: Int) = PI * (k - 0.5) * THICK
    /** Half the rim: the end of every full lane. */
    val END = PI * REACH
    /** How far two half-ropes in one lane run past the end (below 0: how much stays bare). */
    fun over(a: Int, b: Int) = long(a) + long(b) - END }

/** A round of reach [r] cut into [n] equal slices, points up and points down in turn. */
internal class Stack(val r: Double, val n: Int) { val half = PI / n
    /** Each crust stands out this far beyond a straight line. */
    val bulge = r * (1 - cos(half))
    /** From one slice to the next along the row. */
    val step = r * sin(half)
    val long = n * step; val high = r * cos(half); val crusts = n / 2 }

// ---------------------------------------------------------------- the coil

/** A mosquito coil, 6 cm from its middle to its end. It burns evenly along its length, from the outside in, from 10 at night to 6 in the morning. */
internal object Coil { const val REACH = 6.0; const val HOURS = 8; const val BAND = 1.2
    /** How far the spark is from the middle after [h] hours. */
    fun at(h: Double) = REACH * sqrt((1 - h / HOURS).coerceIn(0.0, 1.0))
    /** When it is [d] cm from the middle. */
    fun hours(d: Double) = HOURS * (1 - (d / REACH) * (d / REACH))
    val LONG = PI * REACH * REACH / BAND; val ROW = LONG / HOURS
    /** Degrees round the spiral at [d] cm from the middle. */
    fun round(d: Double) = d / BAND * 360
    fun out(deg: Double) = deg / 360 * BAND
    fun clock(h: Double): String { val m = ((22 * 60 + h * 60).roundToInt()) % 1440; val hour = m / 60; val min = m % 60; return "${if (hour % 12 == 0) 12 else hour % 12}" + (if (min == 0) "" else ":" + "$min".padStart(2, '0')) + if (hour < 12) " am" else " pm" } }

// ---------------------------------------------------------------- the petal floor

/**
 * A round floor of petals, [rim] steps from the middle to the chalk. The first step is filled: one measure. A lamp of [lamps] stands so many steps out, and wants to be just where two colours meet.
 * [baskets] hold whole measures; [spare] of them stay behind. With [turn], the last two baskets share the outer ring, clockwise from a chalk ray, and meet at a lamp so many degrees round.
 */
internal data class Floor(val rim: Int, val lamps: List<Int>, val baskets: List<Int>, val spare: Int = 0, val turn: Int? = null) {
    val need get() = baskets.size - spare
    /** Measures from the middle out to each lamp and to the chalk. */
    val stops get() = lamps.map { it * it } + rim * rim
    val rings get() = (listOf(1) + stops).zipWithNext { a, b -> b - a }
    /** The measures lying there after each basket of [order], the white one included. */
    fun sums(order: List<Int>) = order.runningFold(1) { a, b -> a + b }
    fun lit(order: List<Int>): List<Boolean> { val s = sums(order); return lamps.map { it * it in s } + listOfNotNull(turn).map { order.size >= 2 && s[s.size - 3] == stops[stops.size - 2] && turnOf(order) == it } }
    /** Where the last two baskets meet, in degrees clockwise from the ray. */
    fun turnOf(order: List<Int>): Int { val (a, b) = order.takeLast(2); return (360.0 * a / (a + b)).roundToInt() }
    fun wins(order: List<Int>) = order.size == need && sums(order).last() == rim * rim && lit(order).all { it }
    /** The basket that runs over a lamp, and how many measures too many it is. Null when the lamp is lit or never reached. */
    fun buried(order: List<Int>, lamp: Int): Pair<Int, Int>? { val s = sums(order); val i = s.indexOfFirst { it > lamp * lamp }; return if (i <= 0 || lamp * lamp in s) null else i - 1 to s[i] - lamp * lamp }
    /** Someone who thinks a circle grows like its reach gives each lamp its share of the steps. */
    val byReach get() = lamps.map { rim * it } + rim * rim
    /** An order, written so that two orders with the same baskets in each ring read alike. */
    fun write(order: List<Int>): String { val s = sums(order); val goals = if (stops.all { it in s }) stops else if (byReach.all { it in s }) byReach else return order.joinToString(", ")
        var at = 0; return goals.mapIndexed { g, goal -> val part = ArrayList<Int>(); while (at < order.size && s[at] < goal) part += order[at++]; if (turn != null && g == goals.size - 1) part.joinToString(" then ") else part.sorted().joinToString("+") }.joinToString(" | ") }
}
internal object Floors {
    /** Worked out by hand, and the one to fall back on. */
    val sure = Floor(6, listOf(3, 5), listOf(2, 3, 4, 5, 9, 12))
    val sureTurn = Floor(6, listOf(4), listOf(4, 11, 5, 15), 0, 90)
    const val LAST = 5
    /** Floors that chance could not make since the start; tests watch it. */
    var fellBack = 0

    /** All ways to share [baskets] out so that the rings hold [rings] measures. What is left over is left over. */
    fun shares(baskets: List<Int>, rings: List<Int>): List<List<List<Int>>> { if (rings.isEmpty()) return listOf(emptyList()); val out = ArrayList<List<List<Int>>>()
        for (m in 1 until (1 shl baskets.size)) { val part = baskets.filterIndexed { i, _ -> m shr i and 1 == 1 }; if (part.sum() == rings[0]) for (rest in shares(baskets - part.toSet(), rings.drop(1))) out += listOf(part) + rest }; return out }
    fun orders(of: List<Int>, n: Int): Sequence<List<Int>> = if (n == 0) sequenceOf(emptyList()) else of.asSequence().flatMap { a -> orders(of - a, n - 1).map { listOf(a) + it } }
    /** A winning order, or null. */
    fun solve(f: Floor): List<Int>? = shares(f.baskets, f.rings).firstOrNull { it.sumOf { p -> p.size } == f.need }?.let { s -> val flat = s.flatten(); if (f.turn == null || f.turnOf(flat) == f.turn) flat else flat.dropLast(2) + flat.takeLast(2).reversed() }
    /** What the wrong rule of [Bug.DOUBLE] would pour. */
    fun byReach(f: Floor): List<Int>? = if (f.turn != null) null else shares(f.baskets, (listOf(1) + f.byReach).zipWithNext { a, b -> b - a }).firstOrNull { it.sumOf { p -> p.size } == f.need }?.flatten()?.takeIf { !f.wins(it) }

    fun fallback(level: Int) = if (level >= 5) sureTurn else sure
    fun make(rng: Random, level: Int): Floor { repeat(5000) { one(rng, level)?.let { return it } }; fellBack++; return fallback(level) }
    private fun split(rng: Random, total: Int, parts: Int): List<Int>? { val out = ArrayList<Int>(); var left = total; for (i in 1 until parts) { val most = left - (parts - i) * 2; if (most < 2) return null; out += rng.nextInt(2, most + 1); left -= out.last() }; return (out + left).takeIf { it.all { v -> v >= 1 } && it.toSet().size == it.size } }
    fun one(rng: Random, level: Int): Floor? {
        val rim = when (level) { 1 -> rng.nextInt(3, 6); 2 -> rng.nextInt(4, 7); 4 -> rng.nextInt(6, 8); else -> 6 }
        val two = level == 3 || level == 4; val inner = (2 until rim).shuffled(rng).take(if (two) 2 else 1).sorted()
        if (two && inner[1] - inner[0] < 1) return null
        val rings = (listOf(1) + inner.map { it * it } + rim * rim).zipWithNext { a, b -> b - a }
        val sizes = when (level) { 1 -> listOf(1, 2).shuffled(rng); 2 -> listOf(2, 2); 5 -> listOf(rng.nextInt(1, 4), 2); else -> List(3) { if (it == 0 && rings[0] < 5) 1 else 2 } }
        val parts = rings.mapIndexed { i, m -> split(rng, m, sizes[i]) ?: return null }; val used = parts.flatten(); if (used.toSet().size != used.size) return null
        val spare = if (level == 2 || level == 4) 1 else 0; val extra = List(spare) { rng.nextInt(2, used.max() + 1) }; val all = used + extra; if (all.toSet().size != all.size) return null
        if (level == 5) { val (a, b) = parts.last(); val deg = 360.0 * a / (a + b); if (abs(deg - deg.roundToInt()) > 1e-9 || deg.roundToInt() % 15 != 0 || a == b) return null; val f = Floor(rim, inner, all.shuffled(rng), 0, deg.roundToInt()); return if (shares(f.baskets, f.rings).size == 1) f else null }
        val f = Floor(rim, inner, all.shuffled(rng), spare); if (shares(f.baskets, f.rings).count { it.sumOf { p -> p.size } == f.need } != 1) return null
        if (level >= 3) { val wrong = shares(f.baskets, (listOf(1) + f.byReach).zipWithNext { a, b -> b - a }).filter { it.sumOf { p -> p.size } == f.need }; if (wrong.isEmpty()) return null
            // However its rings are ordered inside, the wrong plan must lose.
            if (wrong.any { w -> perms(w[0]).any { a -> perms(w[1]).any { b -> perms(w[2]).any { c -> f.wins(a + b + c) } } } }) return null }
        return f }
    private fun perms(l: List<Int>) = orders(l, l.size).toList()
}

/** The best even spread of petals: petal [i] of [n], as (share of the cover inside it, direction in turns). */
internal fun petal(i: Int, n: Int): Pair<Double, Double> = (i + 0.5) / n to (i * 0.6180339887498949) % 1.0
internal fun gcd(a: Int, b: Int): Int = if (b == 0) max(a, 1) else gcd(b, a % b)
