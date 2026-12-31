package org.navgurukul.geometry.g18

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.grow
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

// Everything that can be right or wrong in "Bigger, same shape", without a screen: the true rule, the wrong ones, and the questions.

/** The wrong ideas, by the ids that are saved on phones. */
internal object Bug {
    const val ADD = "add-same"; const val ONE = "one-way-only"; const val SHAPE = "count-from-shape"; const val HOME = "home-is-nail"
    const val MIDDLE = "press-is-middle"; const val CORNERS = "corners-grow"; const val BACK = "scale-backwards"; const val ZOOMS = "zooms-add"
    val ALL = listOf(ADD, ONE, SHAPE, HOME, MIDDLE, CORNERS, BACK, ZOOMS)
}

// ------------------------------------------------------------------------------------------------ numbers as we write them

private const val PARTS = "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞"
private val PART_OF = listOf(1 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 1 to 6, 5 to 6, 1 to 8, 3 to 8, 5 to 8, 7 to 8)
internal val Int.r get() = Rat.of(this)
internal fun rat(n: Int, d: Int) = Rat.of(n, d)
internal val HALF = rat(1, 2)
/** 7½, ⅔, 15, −2: one way of writing each number, so two answers can be compared. */
internal fun num(v: Rat): String { if (v.sign < 0) return "−" + num(-v)
    val whole = v.n / v.d; val rest = (v.n % v.d).toInt(); if (rest == 0) return "$whole"
    val i = PART_OF.indexOf(rest to v.d.toInt()); val part = if (i >= 0) "${PARTS[i]}" else "$rest/${v.d}"
    return if (whole == 0L) part else if (i >= 0) "$whole$part" else "$whole $part" }
internal fun num(v: Double): String = Exact.rat(v, 60)?.let { num(it) } ?: Exact.of(Math.round(v * 10) / 10.0).about(1)
/** A length that is still changing: 6⅔ when it is just that, else 6.7. */
internal fun soft(v: Double): String { for (d in 1..4) { val n = Math.round(v * d); if (abs(v - n / d.toDouble()) < 1e-3) return num(rat(n.toInt(), d)) }; return "${Math.round(v * 10) / 10.0}".replace("-", "−") }
/** "about 1.4", "1½", "1.4": how many times, honest about rounding. */
internal fun roughly(v: Double) = (if (listOf(1, 2, 3, 4, 10).any { abs(v * it - Math.round(v * it)) < 1e-6 }) "" else "about ") + soft(v)
/** ×2, ×1½. */
internal fun times(k: Rat) = "×${num(k)}"
/** An address: how far across, how far up. */
internal fun place(p: P) = "(${num(p.x)}, ${num(p.y)})"
internal operator fun P.times(k: Rat) = this * k.toDouble()

// ------------------------------------------------------------------------------------------------ the rule, and what people do instead

/** Where a spot goes, and where each wrong rule sends it. */
internal object Rule {
    fun truth(c: P, p: P, k: Double) = grow(p, c, k)
    fun oneWay(c: P, p: P, k: Double) = P(c.x + k * (p.x - c.x), p.y)
    fun fromShape(c: P, p: P, k: Double) = p + (p - c) * k
    fun homeIsNail(p: P, k: Double) = p * k
    fun toMiddle(c: P, p: P, k: Double, middle: P) = middle + (p - c) * k
    /** The same number of steps further out for everybody, straight away from the nail. */
    fun add(c: P, p: P, by: Double): P { val d = (p - c).len; return if (d < 1e-9) c else c + (p - c) * ((d + by).coerceAtLeast(0.0) / d) }

    fun side(a: Rat, a2: Rat, b: Rat) = b * a2 / a
    fun sideByAdding(a: Rat, a2: Rat, b: Rat) = b + (a2 - a)
    fun sideBackwards(a: Rat, a2: Rat, b: Rat) = b * a / a2
}

// ------------------------------------------------------------------------------------------------ questions

/** A question of this topic. [stage]: how deep it goes, 1 looks to 4 proof. */
internal sealed class Quest : Problem { abstract val stage: Int
    /** Each helps a little more. None holds the answer. */
    abstract val hints: List<String> }

private fun bugs(answer: String, vararg said: Pair<String, String?>): Map<String, String> = said.filter { (_, s) -> s != null && s != answer }.associate { (b, s) -> b to s!! }

/** Everything goes [k] times as far from the nail [c]. Where does [p] land? */
internal class GrowSpot(val c: P, val p: P, val k: Rat, val grid: Boolean) : Quest() {
    override val family = "grow-spot"; override val stage = 2
    val q = Rule.truth(c, p, k.toDouble()); override val answer = place(q)
    override val difficulty = 0.15 + (if (c != P.O) 0.20 else 0.0) + (if (k.d != 1L) 0.20 else 0.0) + (if (!grid) 0.10 else 0.0)
    /** Only places that can be tapped: the paper runs from 0 to 12 both ways, and with lines on it the pin sits on their crossings. */
    private fun onPaper(at: P) = place(at).takeIf { at.x in 0.0..12.0 && at.y in 0.0..12.0 && (!grid || at.x % 1.0 == 0.0 && at.y % 1.0 == 0.0) }
    override val bugAnswers = bugs(answer, Bug.SHAPE to onPaper(Rule.fromShape(c, p, k.toDouble())), Bug.HOME to onPaper(Rule.homeIsNail(p, k.toDouble())), Bug.ONE to onPaper(Rule.oneWay(c, p, k.toDouble())))
    override val hints get() = listOf("Start counting at the 'nail', not at the spot.", "How far across and how far up is the spot from the 'nail'?")
}

/** Two pictures of one shape: side [a] became [a2]. What did [b] become? */
internal class OtherSide(val a: Rat, val b: Rat, val k: Rat, val turned: Boolean, val form: Outline, val pair: Pair<String, String>) : Quest() {
    override val family = "other-side"; override val stage = 2
    val a2 = a * k; val b2 = b * k; override val answer = num(Rule.side(a, a2, b))
    override val difficulty = 0.15 + (if (k.d != 1L) 0.25 else 0.0) + (if (k < 1.r) 0.15 else 0.0) + (if (turned) 0.15 else 0.0)
    override val bugAnswers = bugs(answer, Bug.ADD to Rule.sideByAdding(a, a2, b).takeIf { it.sign > 0 }?.let { num(it) }, Bug.BACK to num(Rule.sideBackwards(a, a2, b)), Bug.ONE to num(b))
    override val hints get() = listOf("Look at the pair you know. How many 'times' as long?", "Do the same to the other side.")
}

/** Side [a] became [a2]. How many times as long is that? */
internal class NameNumber(val a: Rat, val k: Rat, val turned: Boolean, val form: Outline, val other: Rat, val pair: Pair<String, String>) : Quest() {
    override val family = "name-number"; override val stage = 2
    val a2 = a * k; override val answer = num(a2 / a)
    override val difficulty = 0.15 + (if (k.d != 1L) 0.20 else 0.0) + (if (k < 1.r) 0.25 else 0.0) + (if (turned) 0.10 else 0.0)
    override val bugAnswers = bugs(answer, Bug.ADD to (a2 - a).takeIf { it.sign > 0 }?.let { num(it) }, Bug.SHAPE to (k - 1.r).takeIf { it.sign > 0 }?.let { num(it) }, Bug.BACK to num(1.r / k))
    override val hints get() = listOf("How many 'times' does the old side fit along the new one?", "New length ÷ old length.")
}

/** Old and new are both drawn. Where was the nail? */
internal class FindNail(val ps: List<P>, val c: P, val k: Rat) : Quest() {
    override val family = "find-nail"; override val stage = 3
    val qs = ps.map { Rule.truth(c, it, k.toDouble()) }
    /** Worked out from the two drawings alone. */
    val nail: P = carry(ps, qs, mayFlip = false, mayGrow = true)!!.centre!!.let { P(Math.round(it.x * 60) / 60.0, Math.round(it.y * 60) / 60.0) }
    override val answer = place(nail)
    val off = !holds(ps, c) && !holds(qs, c) && ps.none { it.near(c) } && qs.none { it.near(c) }
    val overlap = ps.any { holds(qs, it) } || qs.any { holds(ps, it) }
    override val difficulty = 0.35 + (if (k < 1.r) 0.15 else 0.0) + (if (off) 0.15 else 0.0) + (if (overlap) 0.15 else 0.0)
    override val bugAnswers = bugs(answer, Bug.HOME to place(P.O), Bug.MIDDLE to place(P(6, 6)))
    override val hints get() = listOf("Think of a thread through a corner and its 'twin'.", "What must be true of the threads through 'two' pairs of twins?")
}

internal enum class How { TRUE, ONE_WAY, BORDER, CORNER }
/** Is the second a true copy of the first? [ps] and [qs] are level; the screen turns them. */
internal class SameOrSpoilt(val how: How, val ps: List<P>, val qs: List<P>, val small: Boolean, val tilt: Double) : Quest() {
    override val family = "same-or-spoilt"; override val stage = if (how == How.BORDER) 2 else 1
    /** A border round a square is a true copy, so it is looked up and never assumed. */
    val same = carry(ps, qs, mayGrow = true, anyOrder = true, slack = 1e-4) != null
    override val answer = if (same) TRUE else SPOILT
    override val difficulty = 0.20 + (if (how == How.BORDER) 0.25 else 0.0) + (if (small) 0.15 else 0.0) + 0.15 * tilt
    override val bugAnswers = bugs(answer, Bug.ADD to TRUE.takeIf { how == How.BORDER }, Bug.ONE to TRUE.takeIf { how == How.ONE_WAY })
    override val hints get() = listOf("Is the new one longer all over, or only 'one way'?", "Is every side the 'same number' of times as long?")
    val box get() = ps.size == 4 && how != How.CORNER
    /** The corners of the second that lie where ×[k] puts them. */
    private fun kept(k: Double) = ps.indices.filter { (ps[it] * k).near(qs[it]) }
    /** How big a true copy is laid on the second: with a pulled corner, as big as all its other corners say; else as big as fits inside, both ways alike. */
    val fit: Double = if (how == How.CORNER) listOf(1.5, 2.0).maxBy { kept(it).size } else { val wide = { s: List<P> -> s.maxOf { it.x } - s.minOf { it.x } }; val high = { s: List<P> -> s.maxOf { it.y } - s.minOf { it.y } }; minOf(wide(qs) / wide(ps), high(qs) / high(ps)) }
    /** A corner that this copy shares with the second. */
    val shared: Int = if (how == How.CORNER) kept(fit).first() else 0
    companion object { const val TRUE = "true copy"; const val SPOILT = "spoilt" }
}

/** A map says "1 cm is [s] km". A thread along a road is [cm] long. With [zoom], the map was made bigger after that was written. */
internal class MapWay(val s: Rat, val cm: Rat, val toMap: Boolean, val ratio: Boolean, val zoom: Rat) : Quest() {
    override val family = "map-way"; override val stage = if (zoom != 1.r) 3 else 2
    /** What 1 cm on the glass stands for now. */
    val now = s / zoom; val km = cm * now
    override val answer = if (toMap) num(cm) else num(km)
    override val difficulty = 0.20 + (if (toMap) 0.20 else 0.0) + (if (ratio) 0.20 else 0.0) + (if (zoom != 1.r) 0.15 else 0.0)
    /** Backwards: divides where it should multiply. On a zoomed map: thinks 1 cm now stands for more, not less. */
    override val bugAnswers = bugs(answer, Bug.BACK to num(if (zoom != 1.r) (if (toMap) km / (s * zoom) else cm * s * zoom) else if (toMap) km * s else cm / s))
    val scale get() = if (ratio) "1 : ${spaced(s * 100000.r)}" else "1 cm is ${num(s)} km"
    override val hints get() = listOfNotNull(if (ratio) "What does '1 cm' on this map stand for, when 1 km is 100 000 cm?" else null, if (zoom != 1.r) "The land did not grow, so what does 1 cm on the copy stand for?" else null, if (toMap) "How many centimetres does it take to make that many kilometres?" else "Lay out the centimetres one by one, each worth the same.")
}
internal fun spaced(n: Rat): String = "${n.n / n.d}".reversed().chunked(3).joinToString(" ").reversed()

/** One zoom, then another; or which zoom undoes one. */
internal class TwoZooms(val k1: Rat, val k2: Rat?) : Quest() {
    override val family = "two-zooms"; override val stage = 3
    val undo get() = k2 == null
    override val answer = num(if (k2 == null) 1.r / k1 else k1 * k2)
    override val difficulty = 0.30 + (if (k1 < 1.r || k2 != null && k2 < 1.r) 0.20 else 0.0) + (if (k1.d != 1L || k2 != null && k2.d != 1L) 0.15 else 0.0) + (if (undo) 0.10 else 0.0)
    /** Someone who adds takes ×0.8 for "20% less", and puts 20% back. */
    override val bugAnswers = bugs(answer, Bug.ZOOMS to (if (k2 == null) 2.r - k1 else k1 + k2).takeIf { it.sign > 0 }?.let { num(it) })
    override val hints get() = if (undo) listOf("Take a line 12 long. How long is it after the first zoom?", "What brings it back to 12?") else listOf("Take a line 1 long. How long is it after the first zoom?", "Now zoom 'that' length.")
}

internal enum class Claim(val says: String, val truth: String, val why: String) {
    CORNERS("Every corner is just as wide in the copy.", "always", "Every side keeps its direction, so every corner stays as wide as it was."),
    PARALLEL("Each side of the copy is parallel to its twin, or in line with it.", "always", "Going 'out' from the nail never turns a side."),
    ONE_STILL("Exactly one spot stays where it was.", "always", "Only the nail has no way to go."),
    LENGTHS("Some side stays as long as it was.", "never", "Every length is multiplied, and the number is not 1."),
    STILL_INSIDE("The spot that stays still lies inside the shape.", "sometimes", "You may put the nail 'anywhere', inside or outside.") }
/** Always, sometimes or never? The copy is bigger or smaller, never the same size. */
internal class WhatKeeps(val claim: Claim, val picture: Boolean) : Quest() {
    override val family = "what-keeps"; override val stage = 3; override val answer = claim.truth
    override val difficulty = 0.30 + (if (claim.truth == "sometimes") 0.20 else 0.0) + (if (!picture) 0.15 else 0.0)
    override val bugAnswers = bugs(answer, Bug.CORNERS to "never".takeIf { claim == Claim.CORNERS })
    /** Without a picture the first hint brings one. */
    override val hints get() = if (picture) listOf("Try to spoil it: put the 'nail' inside the shape, then outside.", "Now try a number below '1', and one above.") else listOf("Here is a copy. Carry the 'nail', and change the number.", "Try to spoil it: a nail inside, a nail outside.")
    companion object { val SAYS = listOf("always", "sometimes", "never") }
}

/** A question asked in the middle of a lesson, reported under the nearest family. */
internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

// ------------------------------------------------------------------------------------------------ shapes to copy

/** Outlines with one side along the bottom and one side going up. */
internal enum class Outline { FRAME, ROOM, SAIL, HOUSE;
    /** [a] is the bottom side, [b] the upright one on the left. Anticlockwise, from the corner between them. */
    fun corners(a: Double, b: Double): List<P> = when (this) { FRAME -> listOf(P.O, P(a, 0.0), P(a, b), P(0.0, b)); SAIL -> listOf(P.O, P(a, 0.0), P(0.0, b))
        ROOM -> listOf(P.O, P(a, 0.0), P(a, b * 0.45), P(a * 0.5, b * 0.45), P(a * 0.5, b), P(0.0, b)); HOUSE -> listOf(P.O, P(a, 0.0), P(a, b), P(a / 2, b + minOf(a, b) * 0.5), P(0.0, b)) } }

/** Shapes with no two sides alike, so it is clear which corner is which. On whole numbers. */
private val SHAPES = listOf(listOf(P(0, 0), P(3, 0), P(1, 2)), listOf(P(0, 0), P(2, 0), P(3, 2), P(0, 1)), listOf(P(0, 0), P(3, 1), P(2, 3), P(1, 2)), listOf(P(0, 0), P(2, 1), P(1, 3)), listOf(P(0, 1), P(1, 0), P(3, 1), P(2, 3), P(0, 2)), listOf(P(0, 0), P(2, 0), P(2, 1), P(1, 1), P(1, 3), P(0, 3)))

// ------------------------------------------------------------------------------------------------ making questions

internal object Make {
    private val KS = listOf(HALF, rat(3, 2), 2.r, 3.r)
    private val LONG = listOf(HALF, rat(2, 3), rat(3, 4), rat(3, 2), 2.r, rat(5, 2), 3.r)

    fun growSpot(rng: Random, home: Boolean, whole: Boolean, grid: Boolean): GrowSpot {
        repeat(400) { val c = if (home) P.O else P(rng.nextInt(0, 9), rng.nextInt(0, 9)); val p = P(rng.nextInt(1, 13), rng.nextInt(1, 13)); val k = KS.filter { (it.d == 1L) == whole }.random(rng)
            if (!home && c == P.O || c.x == p.x || c.y == p.y || (p far c) < 2) return@repeat
            val q = GrowSpot(c, p, k, grid); if (q.q.x !in 0.0..12.0 || q.q.y !in 0.0..12.0 || q.q.x % 1.0 != 0.0 || q.q.y % 1.0 != 0.0) return@repeat
            // Somewhere to go wrong, and by eye far enough from the truth to be told apart.
            if (q.bugAnswers.isEmpty() || !grid && listOf(Rule.fromShape(c, p, k.toDouble()), Rule.homeIsNail(p, k.toDouble()), Rule.oneWay(c, p, k.toDouble()), p).any { it != q.q && (it far q.q) < 3.0 }) return@repeat
            return q }
        return if (home) GrowSpot(P.O, if (whole) P(4, 2) else P(6, 8), if (whole) 2.r else HALF, grid) else GrowSpot(P(1, 1), if (whole) P(4, 5) else P(9, 9), if (whole) 2.r else HALF, grid) }

    /** a and b from 2 to 12, and lengths in the copy that are whole or half. */
    fun sides(rng: Random, whole: Boolean, small: Boolean): Triple<Rat, Rat, Rat> {
        val ks = LONG.filter { (it.d == 1L) == whole && (it < 1.r) == small }.ifEmpty { LONG.filter { it.d != 1L && it < 1.r } }
        repeat(400) { val k = ks.random(rng); val a = rng.nextInt(2, 13); val b = rng.nextInt(2, 13); val big = maxOf(a, b); val low = minOf(a, b)
            if (a == b || big > 4 * low || (a.r * k).d > 2 || (b.r * k).d > 2 || (big.r * k) > 20.r || low.r * k < rat(3, 2)) return@repeat; return Triple(a.r, b.r, k) }
        return if (small) Triple(6.r, 4.r, HALF) else if (whole) Triple(4.r, 6.r, 2.r) else Triple(4.r, 10.r, rat(3, 2)) }
    fun otherSide(rng: Random, whole: Boolean, small: Boolean, turned: Boolean, world: World): OtherSide { val (a, b, k) = sides(rng, whole, small); return OtherSide(a, b, k, turned, Outline.entries.random(rng), pair(rng, world, k > 1.r)) }
    fun nameNumber(rng: Random, whole: Boolean, small: Boolean, turned: Boolean, world: World): NameNumber { val (a, b, k) = sides(rng, whole, small); return NameNumber(a, k, turned, Outline.entries.random(rng), b, pair(rng, world, k > 1.r)) }

    /** [off]: the nail lies outside both shapes. A nail in a shape lies in its copy too, so then the two always overlap. */
    fun findNail(rng: Random, small: Boolean, off: Boolean, lap: Boolean): FindNail { val overlap = lap || !off
        repeat(900) { val k = if (small) HALF else listOf(rat(3, 2), 2.r, 3.r).random(rng); val s = SHAPES.random(rng); val by = if (small) 2 else 1; val turn = rng.nextInt(4); fun quarter(p: P) = when (turn) { 0 -> p; 1 -> P(-p.y, p.x); 2 -> -p; else -> P(p.y, -p.x) }
            val at = P(rng.nextInt(0, 13), rng.nextInt(0, 13)); val ps = s.map { quarter(it) * by.toDouble() + at }; val c = P(rng.nextInt(0, 13), rng.nextInt(0, 13))
            if (c == P(6, 6) || ps.any { it.x !in 0.0..12.0 || it.y !in 0.0..12.0 }) return@repeat
            val qs = ps.map { Rule.truth(c, it, k.toDouble()) }; if (qs.any { it.x !in 0.0..12.0 || it.y !in 0.0..12.0 }) return@repeat
            val q = FindNail(ps, c, k); if (q.off != off || q.overlap != overlap || ps.indices.any { ps[it] far qs[it] in 0.01..0.9 }) return@repeat
            return q }
        return FindNail(listOf(P(2, 2), P(4, 2), P(3, 4)), P(1, 1), 2.r) }

    private val BOXES = listOf(P(8, 2), P(6, 2), P(2, 6), P(3, 9), P(9, 3), P(10, 3), P(2, 8))
    fun sameOrSpoilt(rng: Random, how: How, small: Boolean, tilt: Double): SameOrSpoilt {
        fun box(w: Double, h: Double, at: P = P.O) = listOf(at, at + P(w, 0.0), at + P(w, h), at + P(0.0, h))
        val k = listOf(1.5, 2.0).random(rng); val (w, h) = BOXES.random(rng); val square = how == How.BORDER && rng.nextInt(4) == 0; val s = SHAPES.random(rng).map { it * 2.0 }
        return when (how) { How.TRUE -> if (rng.nextBoolean()) SameOrSpoilt(how, box(w, h), box(w * k, h * k), false, tilt) else SameOrSpoilt(how, s, s.map { it * k }, false, tilt)
            // Stretched along its longer side only: 1.4 times counts as small.
            How.ONE_WAY -> { val by = if (small) 1.4 else 2.0; if (rng.nextBoolean()) SameOrSpoilt(how, box(w, h), if (w > h) box(w * by, h) else box(w, h * by), small, tilt) else SameOrSpoilt(how, s, s.map { P(it.x * by, it.y) }, small, tilt) }
            // The same amount all round. A thin border on a long box changes it least.
            How.BORDER -> { val e = if (small) 0.5 else 1.5; val (u, v) = if (square) P(4, 4) else P(w, h); SameOrSpoilt(how, box(u, v), box(u + 2 * e, v + 2 * e, P(-e, -e)), small, tilt) }
            How.CORNER -> { val m = s.reduce(P::plus) / s.size.toDouble(); val out = s.maxOf { it far m }; val i = s.indices.filter { s[it] far m > 0.8 * out }.random(rng); val far = if (small) 1.4 else 1.8; // a corner far from the middle, so that it shows
                SameOrSpoilt(how, s, s.mapIndexed { j, p -> (if (j == i) m + (p - m) * far else p) * k }, small, tilt) } } }

    fun mapWay(rng: Random, toMap: Boolean, ratio: Boolean, zoomed: Boolean): MapWay {
        repeat(400) { val s = listOf(2, 5, 10, 25).random(rng).r; val z = if (zoomed) listOf(rat(3, 2), 2.r).random(rng) else 1.r; val cm = rat(rng.nextInt(4, 25), 2)
            val q = MapWay(s, cm, toMap, ratio, z); if (q.km.d > 2 || q.now.d > 2 || q.cm > 12.r || q.cm < 2.r || q.bugAnswers.isEmpty()) return@repeat; return q }
        return MapWay(5.r, 4.r, toMap, ratio, if (zoomed) 2.r else 1.r) }

    fun twoZooms(rng: Random, below: Boolean, whole: Boolean, undo: Boolean): TwoZooms {
        if (undo) return TwoZooms(if (below) HALF else if (whole) listOf(2.r, 3.r).random(rng) else rat(3, 2), null)
        repeat(100) { val a = KS.random(rng); val b = KS.random(rng); val q = TwoZooms(a, b); if ((a < 1.r || b < 1.r) != below || (a.d == 1L && b.d == 1L) != whole || a == b && a == 2.r || q.bugAnswers.isEmpty()) return@repeat; return q }
        return if (below) TwoZooms(HALF, 3.r) else if (whole) TwoZooms(2.r, 3.r) else TwoZooms(rat(3, 2), 2.r) }

    private val FAMILIES = listOf("grow-spot", "other-side", "name-number", "find-nail", "same-or-spoilt", "map-way", "two-zooms", "what-keeps")
    fun of(family: String, rng: Random, world: World): Quest { fun yes() = rng.nextBoolean()
        return when (family) { "grow-spot" -> growSpot(rng, yes(), yes(), rng.nextInt(3) > 0); "other-side" -> yes().let { w -> otherSide(rng, w, !w && yes(), rng.nextInt(3) == 0, world) }; "name-number" -> yes().let { w -> nameNumber(rng, w, !w && yes(), rng.nextInt(3) == 0, world) }
            "find-nail" -> findNail(rng, rng.nextInt(3) == 0, yes(), rng.nextInt(3) == 0); "same-or-spoilt" -> How.entries.random(rng).let { sameOrSpoilt(rng, it, it != How.TRUE && yes(), rng.nextInt(0, 11) / 10.0) }
            "map-way" -> mapWay(rng, yes(), rng.nextInt(3) == 0, rng.nextInt(3) == 0); "two-zooms" -> twoZooms(rng, yes(), yes(), rng.nextInt(3) == 0); else -> WhatKeeps(Claim.entries.random(rng), yes()) } }
    /** The nearest to [want] of a few of one family. Another family if this one has nothing near. */
    fun near(rng: Random, want: Double, world: World): Quest { var best: Quest? = null
        for (f in FAMILIES.shuffled(rng)) { repeat(8) { val q = of(f, rng, world); if (best.let { it == null || abs(q.difficulty - want) < abs(it.difficulty - want) - 1e-9 }) best = q }; if (abs(best!!.difficulty - want) < 0.09) break }
        return best!! }

    private val SHOWS = mapOf(Bug.ADD to "other-side", Bug.ONE to "other-side", Bug.SHAPE to "grow-spot", Bug.HOME to "grow-spot", Bug.MIDDLE to "find-nail", Bug.CORNERS to "what-keeps", Bug.BACK to "other-side", Bug.ZOOMS to "two-zooms")
    /** A question in which the wrong idea [bug] gives an answer of its own, none of the hardest. */
    fun showing(bug: String, rng: Random, world: World): Quest { val family = SHOWS.getValue(bug)
        repeat(400) { val q = of(family, rng, world); if (bug in q.bugAnswers && q.difficulty < (if (bug == Bug.MIDDLE) 0.7 else 0.56) && (q !is TwoZooms || !q.undo) && (q !is GrowSpot || q.grid) && (q !is OtherSide || bug != Bug.BACK || q.k < 1.r)) return q }
        return when (bug) { Bug.SHAPE, Bug.HOME -> GrowSpot(P(1, 1), P(3, 2), 3.r, true); Bug.MIDDLE -> FindNail(listOf(P(2, 2), P(4, 2), P(3, 4)), P(1, 1), 2.r); Bug.CORNERS -> WhatKeeps(Claim.CORNERS, true); Bug.ZOOMS -> TwoZooms(2.r, 3.r); Bug.BACK -> OtherSide(6.r, 4.r, HALF, false, Outline.FRAME, "poster" to "label"); else -> OtherSide(4.r, 6.r, 2.r, false, Outline.FRAME, "label" to "poster") } }

    private val PAIRS = mapOf(Life.ART to ("sketch" to "wall painting"), Life.PHONE to ("photo" to "screen picture"), Life.SHOP to ("label" to "poster"), Life.BUILD to ("pattern" to "cut piece"), Life.TRAVEL to ("small map" to "wall map"), Life.GAMES to ("sticker" to "board"), Life.SCIENCE to ("slide" to "screen picture"), Life.SPORT to ("badge" to "banner"), Life.FARM to ("plan" to "big plan"))
    /** What was copied, and what it became. Names that fit whichever way the size went. */
    fun pair(rng: Random, world: World, bigger: Boolean): Pair<String, String> { val (s, b) = PAIRS.getValue(world.pick(rng, PAIRS.keys)); return if (bigger) s to b else b to s }
}
