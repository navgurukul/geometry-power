package org.navgurukul.geometry.g14

import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.carries
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.random.Random

// Everything here is pure: places, moves, the wrong rules, the problem families. The game's engine is in Dark.kt.

internal object Bug {
    /** Spins about the figure's own middle, wherever the pin is. */ const val MIDDLE = "own-middle"
    /** Spins about the figure's nearest corner. */ const val CORNER = "corner-pivot"
    /** Does not say, or hear, which way round. */ const val WAY = "way-ignored"
    /** Thinks the pin is halfway between a point and its twin. */ const val HALF = "half-way-pin"
    /** Measures the empty gap, not the trip of one point. */ const val GAP = "gap-counts"
    /** Uses the arrow of a slide as a mirror. */ const val MIRROR = "arrow-is-mirror"
    /** Lets the figure turn to face along the arrow. */ const val STEERS = "arrow-steers"
    /** Takes a round path for a turn. */ const val ROUND = "round-is-turn"
    val ALL = listOf(MIDDLE, CORNER, WAY, HALF, GAP, MIRROR, STEERS, ROUND)
}

// ------------------------------------------------------------------------------------------------ words for places and trips

/** 3, −2 or 1.5: a real minus sign, and one decimal only when it is needed. */
internal fun num(v: Double): String { val r = round(v * 10) / 10; val a = abs(r)
    return (if (r < 0) "−" else "") + if (a == floor(a)) "${a.toInt()}" else "$a" }
/** An address: across, then up. */
internal fun say(p: P) = "(${num(p.x)}, ${num(p.y)})"
internal fun say(ps: List<P>) = ps.joinToString(" ") { say(it) }
/** "3 right, 2 up" */
internal fun trip(v: P): String = listOfNotNull("${num(abs(v.x))} ${if (v.x > 0) "right" else "left"}".takeIf { abs(v.x) >= 0.05 }, "${num(abs(v.y))} ${if (v.y > 0) "up" else "down"}".takeIf { abs(v.y) >= 0.05 }).joinToString(", ").ifEmpty { "no trip" }
internal fun whole(p: P) = P(round(p.x) + 0.0, round(p.y) + 0.0)
internal fun onCross(p: P) = p.near(whole(p), 1e-6)
/** The way round, −180 to 180. */
internal fun short(deg: Double) = norm(deg).let { if (it > 180) it - 360 else it }

/** "quarter turn clockwise". Without [degrees], turns between the plain ones are said by comparing. Above 0 is anticlockwise. */
internal const val AMOUNT = "less than a quarter, anticlockwise"
internal fun amount(deg: Double, degrees: Boolean): String { val a = abs(deg); val way = if (deg > 0) "anticlockwise" else "clockwise"
    fun at(x: Int) = abs(a - x) < 0.01
    return when { a < 2.5 -> "not turned yet"; at(90) -> "quarter turn $way"; at(180) -> "half turn"; at(270) -> "three quarters $way"; at(360) -> "full turn: home again"
        degrees -> "${round(a).toInt()}° $way"; a < 90 -> "less than a quarter, $way"; a < 180 -> "past a quarter, $way"; a < 270 -> "past a half, $way"; else -> "nearly all round, $way" } }

/** A piece of furniture or kit from the learner's own world: it has a front, so one can see which way it faces. */
internal fun furniture(l: Life) = when (l) { Life.COOKING -> "fridge"; Life.SPORT -> "locker"; Life.MONEY -> "desk"; Life.SHOP -> "counter"; Life.MUSIC -> "piano"; Life.FARM -> "cart"; Life.GAMES -> "game table"; Life.TRAVEL -> "ticket desk"
    Life.BUILD -> "cupboard"; Life.PHONE -> "printer"; Life.NATURE -> "kennel"; Life.SCIENCE -> "lab bench"; Life.ART -> "paint chest" }
/** Something flat that can be pushed about on a sheet. */
internal fun flat(l: Life) = when (l) { Life.COOKING -> "tray mat"; Life.SPORT -> "team badge"; Life.MONEY -> "stamp"; Life.SHOP -> "label"; Life.MUSIC -> "poster"; Life.FARM -> "seed bed"; Life.GAMES -> "game piece"; Life.TRAVEL -> "map piece"
    Life.BUILD -> "tile"; Life.PHONE -> "sticker"; Life.NATURE -> "raft"; Life.SCIENCE -> "glass plate"; Life.ART -> "printing block" }

// ------------------------------------------------------------------------------------------------ figures with no symmetry

/** Cut-outs with corners on the crosses, no symmetry of any kind and their middle on a cross too, so every wrong rule lands on a cross. */
internal object Pieces {
    private val bank: Map<Int, List<List<P>>> by lazy { val rng = Random(1414); (3..5).associateWith { n -> val out = ArrayList<List<P>>(); var tries = 0
        while (out.size < 24 && tries++ < 60000) { val ps = List(n) { P(rng.nextInt(5), rng.nextInt(5)) }; if (ps.toSet().size < n || ps.sumOf { it.x }.toInt() % n != 0 || ps.sumOf { it.y }.toInt() % n != 0) continue
            val g = centroid(ps); if (ps.any { it.near(g) }) continue; val round = ps.sortedBy { (it - g).dir }; if (fine(round)) out += round }
        out.ifEmpty { listOf(listOf(P(0, 0), P(1, 0), P(2, 3))) } } }
    /** Plain to see, and clearly nobody's mirror image or half turn of itself. */
    fun fine(ps: List<P>): Boolean = simple(ps) && area(ps) >= 2.5 && ps.indices.all { (ps[it] far ps[(it + 1) % ps.size]) >= 1.4 } && corners(ps).all { it in 28.0..155.0 || it in 205.0..300.0 } && carries(ps, ps, slack = 0.13).size == 1
    fun any(rng: Random, n: Int = rng.nextInt(3, 6)): List<P> { val ps = bank.getValue(n).random(rng); val turn = Move.spin(P.O, 90.0 * rng.nextInt(4)); val over = if (rng.nextBoolean()) Move.flip(P.O, P(1, 0)) else Move.STAY; return (over then turn).apply(ps).map(::whole) }
    val all get() = bank.values.flatten()
}
internal fun low(ps: List<P>) = P(ps.minOf { it.x }, ps.minOf { it.y })
internal fun high(ps: List<P>) = P(ps.maxOf { it.x }, ps.maxOf { it.y })
internal fun wide(ps: List<P>) = high(ps) - low(ps)
internal fun shift(ps: List<P>, v: P) = ps.map { it + v }
/** The furthest a corner may lie from the middle of the sheet. */
internal const val EDGE = 6.0
private fun fits(ps: List<P>, by: Double = EDGE) = ps.all { abs(it.x) <= by + 1e-9 && abs(it.y) <= by + 1e-9 }

// ------------------------------------------------------------------------------------------------ the wrong rules, as moves

internal object Rule {
    fun middle(ps: List<P>, deg: Double) = Move.spin(centroid(ps), deg)
    fun corner(ps: List<P>, pin: P, deg: Double) = Move.spin(ps.minBy { it far pin }, deg)
    fun way(pin: P, deg: Double) = Move.spin(pin, -deg)
    /** Leaves a gap as long as the trip. Only for a level or upright trip, where there is one clear gap. */
    fun gap(ps: List<P>, by: P): Move? { val w = wide(ps); return if (abs(by.y) < 1e-9) Move.slide(by + by.unit * w.x) else if (abs(by.x) < 1e-9) Move.slide(by + by.unit * w.y) else null }
    /** The empty gap somebody reads off instead of the trip; null when there is none. */
    fun gapRead(ps: List<P>, by: P): P? { val w = wide(ps); val g = P(left(by.x, w.x), left(by.y, w.y))
        return g.takeIf { (abs(by.x) < 1e-9 || abs(by.x) > w.x) && (abs(by.y) < 1e-9 || abs(by.y) > w.y) } }
    private fun left(d: Double, w: Double) = if (abs(d) < 1e-9) 0.0 else (abs(d) - w) * (if (d < 0) -1 else 1)
    fun mirror(tail: P, by: P) = Move.flip(tail, tail + by)
    /** Turns to face along the arrow (things face right), then slides. */
    fun steers(ps: List<P>, by: P) = Move.spin(centroid(ps), short(by.dir)) then Move.slide(by)
}

// ------------------------------------------------------------------------------------------------ problems

/** A question asked inside an activity, told in the terms of the nearest family. */
internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

internal sealed class Quest(override val family: String) : Problem {
    protected fun rules(vararg r: Pair<String, String?>) = r.mapNotNull { (b, a) -> if (a == null || a == answer) null else b to a }.toMap()
    /** Whether this can show that wrong rule. */
    fun shows(bug: String) = bug in bugAnswers
}

/** Slide it: where do its corners land? The trip is an arrow starting at [tail]. Without the [grid] it is judged by eye. */
internal data class SlideTo(val ps: List<P>, val by: P, val which: List<Int>, val grid: Boolean, val tail: P, val thing: String) : Quest("slide-to") {
    val move = Move.slide(by); val all get() = which.size > 1
    override val difficulty = 0.10 + (if (by.x != 0.0 && by.y != 0.0) 0.15 else 0.0) + (if (by.x < 0 || by.y < 0) 0.10 else 0.0) + (if (all) 0.15 else 0.0) + (if (!grid) 0.15 else 0.0)
    override val answer = landed(move)
    private fun landed(m: Move) = say(which.map { m.apply(ps[it]) })
    private fun rule(m: Move?): String? { if (m == null) return null; val at = which.map { m.apply(ps[it]) }; return if (grid && at.any { !onCross(it) } || at.any { abs(it.x) > 9 || abs(it.y) > 9 }) null else say(at) }
    override val bugAnswers = rules(Bug.GAP to rule(Rule.gap(ps, by)), Bug.MIRROR to rule(Rule.mirror(tail, by)), Bug.STEERS to rule(Rule.steers(ps, by)))
    /** The wrong rules as moves, to look for a finger near one of their places. */
    val wrong get() = listOf(Bug.GAP to Rule.gap(ps, by), Bug.MIRROR to Rule.mirror(tail, by), Bug.STEERS to Rule.steers(ps, by)).filter { it.first in bugAnswers }
    /** All that must be on the sheet. */
    val scene get() = ps + move.apply(ps) + listOf(tail, tail + by) + wrong.flatMap { (_, m) -> which.map { m!!.apply(ps[it]) } }
}

/** Both are drawn: how far, and which way? */
internal data class ReadSlide(val ps: List<P>, val by: P, val letters: Boolean, val thing: String) : Quest("read-slide") {
    val image = shift(ps, by); val overlap = wide(ps).let { abs(by.x) < it.x && abs(by.y) < it.y }
    override val difficulty = 0.20 + (if (by.x != 0.0 && by.y != 0.0) 0.15 else 0.0) + (if (!letters) 0.20 else 0.0) + (if (overlap) 0.10 else 0.0)
    override val answer = trip(by)
    override val bugAnswers = rules(Bug.GAP to Rule.gapRead(ps, by)?.let(::trip))
}

/** Spin it round the pin: where does one corner land? */
internal data class SpinTo(val ps: List<P>, val pin: P, val deg: Double, val which: Int) : Quest("spin-to") {
    val move = Move.spin(pin, deg); val plain = abs(deg) % 90 < 1e-9; val off = pin !in ps && !holds(ps, pin)
    override val difficulty = 0.15 + (if (off) 0.25 else 0.0) + (if (abs(deg) != 180.0) 0.10 else 0.0) + (if (!plain) 0.20 else 0.0) + 0.15 * Look.of(ps).tilt
    override val answer = say(move.apply(ps[which]))
    val wrong get() = listOf(Bug.MIDDLE to Rule.middle(ps, deg), Bug.CORNER to Rule.corner(ps, pin, deg), Bug.WAY to Rule.way(pin, deg))
    override val bugAnswers = rules(*wrong.map { (b, m) -> b to say(m.apply(ps[which])) }.toTypedArray())
    val scene get() = ps + listOf(pin) + move.apply(ps) + wrong.map { it.second.apply(ps[which]) }
}

/** Both are drawn: where was the pin? [told] says how much it turned; [film] shows the sheet's dots with their short trails. */
internal data class FindPin(val ps: List<P>, val pin: P, val deg: Double, val told: Boolean, val film: Boolean) : Quest("find-pin") {
    val move = Move.spin(pin, deg); val image = move.apply(ps); val off = pin !in ps && !holds(ps, pin); val half = abs(deg) == 180.0
    override val difficulty = 0.35 + (if (off) 0.20 else 0.0) + (if (!half) 0.15 else 0.0) + (if (!told) 0.10 else 0.0) + (if (!film) 0.15 else 0.0)
    override val answer = say(pin)
    override val bugAnswers = rules(Bug.MIDDLE to say(centroid(ps)), Bug.HALF to if (half) null else say(whole(mid(ps[0], image[0]))))
    /** A tap is told as the wrong rule when it comes from that rule used on another corner, or on the twin's middle. */
    fun heard(at: P): String = when { at.near(pin) -> answer; Bug.MIDDLE in bugAnswers && (at.near(centroid(image)) || at.near(centroid(ps))) -> bugAnswers.getValue(Bug.MIDDLE)
        Bug.HALF in bugAnswers && ps.indices.any { (mid(ps[it], image[it]) far at) < 0.75 } -> bugAnswers.getValue(Bug.HALF); else -> say(at) }
    val scene get() = ps + image + listOf(pin)
}

/** One figure drawn twice: is there a slide, or a spin, that takes the first to the second? */
internal data class WhichMove(val from: List<P>, val to: List<P>, val how: How, val turn: Double = 0.0, val thing: String) : Quest("which-move") {
    enum class How { SLID, CARRIED, SPUN, FLIPPED, BENT }
    val found = carries(from, to, mayFlip = false, slack = 1e-4).firstOrNull()
    override val answer = when (found?.way) { Move.Way.SLIDE -> SLIDE; Move.Way.SPIN -> SPIN; else -> NEITHER }
    override val difficulty = 0.15 + (if (answer == NEITHER) 0.25 else 0.0) + (if (answer == SPIN && abs(turn) <= 30) 0.20 else 0.0) + (if (how == How.CARRIED) 0.10 else 0.0) + 0.15 * Look.of(from).tilt
    override val bugAnswers = rules(Bug.STEERS to SLIDE.takeIf { answer == SPIN }, Bug.ROUND to SPIN.takeIf { how == How.CARRIED }, Bug.MIRROR to SLIDE.takeIf { how == How.FLIPPED })
    companion object { const val SLIDE = "slide"; const val SPIN = "spin"; const val NEITHER = "neither" }
}

/** "Leans", not "is parallel": a side pushed along its own line lies on one line with its twin, and not everybody calls that parallel. */
internal enum class Claim(val words: String) { LENGTHS("Every side is as long as its twin."), PARALLEL("Every side 'leans' just as its twin does."), SAME_TRIP("Every corner travels 'equally far'."), STILL("Some point 'stays' where it was.") }
/** True always, sometimes or never? For every slide (that goes somewhere), or every spin (that is not a full turn). */
internal data class WhatStays(val spin: Boolean, val claim: Claim, val picture: Boolean) : Quest("what-stays") {
    override val answer = when (claim) { Claim.LENGTHS -> ALWAYS; Claim.PARALLEL, Claim.SAME_TRIP -> if (spin) SOMETIMES else ALWAYS; Claim.STILL -> if (spin) ALWAYS else NEVER }
    override val difficulty = 0.30 + (if (answer == SOMETIMES) 0.20 else 0.0) + (if (spin) 0.10 else 0.0) + (if (!picture) 0.15 else 0.0)
    override val bugAnswers = rules(Bug.STEERS to SOMETIMES.takeIf { !spin && (claim == Claim.PARALLEL || claim == Claim.SAME_TRIP) })
    companion object { const val ALWAYS = "always"; const val SOMETIMES = "sometimes"; const val NEVER = "never" }
}

/** What somebody was told to do with a thing. Whatever is null was left out. A slide has no pin. */
internal data class Order(val spin: Boolean, val much: Int?, val way: Int?, val pin: Boolean = true) {
    /** In how many places could it end up? 1, 2, or 0 for many. */
    val places: Int get() = if (!spin) (if (much != null && way != null) 1 else 0) else if (!pin || much == null) 0 else if (way == null && much != 180) 2 else 1
    val count get() = if (places == 0) EnoughSaid.MANY else "$places"
    /** Whether enough is said to draw the road it moves on. */
    val road get() = if (spin) pin else way != null
    fun words(thing: String): String = if (!spin) "Slide the $thing" + (much?.let { " $it squares" } ?: "") + (way?.let { " ${WAYS[it]}" } ?: "") + "."
        else "Turn the $thing" + (when (much) { null -> ""; 180 -> " a half turn"; else -> " a quarter turn" }) + (way?.let { if (it > 0) " anticlockwise" else " clockwise" } ?: "") + (if (pin) ", round the pin." else ".")
    companion object { val WAYS = listOf("to the right", "up", "to the left", "down"); val STEP = listOf(P(1, 0), P(0, 1), P(-1, 0), P(0, -1)) }
}
/** An order is given: one place, two, or many? */
internal data class EnoughSaid(val order: Order, val picture: Boolean, val who: String, val thing: String) : Quest("enough-said") {
    override val answer = order.count
    override val difficulty = 0.30 + (if (order.spin) 0.15 else 0.0) + (if (order.much == 180 && order.way == null) 0.20 else 0.0) + (if (!picture && order.road) 0.15 else 0.0)
    override val bugAnswers = rules(Bug.WAY to "1".takeIf { order.spin && order.pin && order.much == 90 && order.way == null })
    companion object { const val MANY = "many" }
}

internal object Make {
    private fun Random.sign() = if (nextBoolean()) 1 else -1
    private fun room(ps: List<P>, qs: List<P>, rng: Random): P? { val all = ps + qs; val l = low(all); val h = high(all); if (h.x - l.x > 2 * EDGE || h.y - l.y > 2 * EDGE) return null
        return P(rng.nextInt((-EDGE - l.x).toInt(), (EDGE - h.x).toInt() + 1), rng.nextInt((-EDGE - l.y).toInt(), (EDGE - h.y).toInt() + 1)) }
    private fun <T> until(most: Int = 400, good: (T) -> Boolean = { true }, make: () -> T?): T? { var spare: T? = null; repeat(most) { val x = make() ?: return@repeat; if (good(x)) return x; if (spare == null) spare = x }; return spare }

    fun slideTo(rng: Random, both: Boolean, back: Boolean, all: Boolean, grid: Boolean, thing: String, need: String? = null): SlideTo = until(good = { need?.let { b -> it.shows(b) } ?: (it.bugAnswers.size > 1) }) {
        val ps = Pieces.any(rng, if (all) rng.nextInt(3, 5) else rng.nextInt(3, 6)); val x = rng.nextInt(2, 7); val y = rng.nextInt(2, 6)
        val by = if (both) (if (back) listOf(P(-x, y), P(x, -y), P(-x, -y)).random(rng) else P(x, y)) else if (back) listOf(P(-x, 0), P(0, -y)).random(rng) else listOf(P(x, 0), P(0, y)).random(rng)
        val at = room(ps, shift(ps, by), rng) ?: return@until null; val qs = shift(ps, at); val im = shift(qs, by)
        // The arrow lies clear of the figure, so nobody thinks it belongs to one corner.
        val tail = until(60, { t: P -> clear(t, t + by, qs) && clear(t, t + by, im) }) { P(rng.nextInt(-6, 7), rng.nextInt(-6, 7)).takeIf { fits(listOf(it, it + by)) } } ?: return@until null
        if (!clear(tail, tail + by, qs)) return@until null
        SlideTo(qs, by, if (all) qs.indices.toList() else listOf(rng.nextInt(qs.size)), grid, tail, thing) } ?: SlideTo(listOf(P(1, 1), P(2, 1), P(3, 4)), P(-4, 0), listOf(2), grid, P(0, -2), thing)
    private fun clear(a: P, b: P, ps: List<P>) = !holds(ps, a) && !holds(ps, b) && ps.all { gapToPiece(it, a, b) >= 0.9 } && ps.indices.all { i -> val c = ps[i]; val d = ps[(i + 1) % ps.size]; gapToPiece(a, c, d) >= 0.9 && gapToPiece(b, c, d) >= 0.9 && org.navgurukul.geometry.core.geo.meetPieces(a, b, c, d) == null }

    fun readSlide(rng: Random, both: Boolean, letters: Boolean, overlap: Boolean, thing: String, need: String? = null): ReadSlide = until(good = { it.overlap == overlap && (overlap || need == null && rng.nextInt(4) == 0 || it.shows(Bug.GAP)) }) {
        val ps = Pieces.any(rng); val w = wide(ps); val x = (if (overlap) rng.nextInt(1, max(2, w.x.toInt())) else rng.nextInt(2, 9)) * rng.sign(); val y = (if (overlap) rng.nextInt(1, max(2, w.y.toInt())) else rng.nextInt(2, 8)) * rng.sign()
        val by = if (both) P(x, y) else if (rng.nextBoolean()) P(x, 0) else P(0, y); val at = room(ps, shift(ps, by), rng) ?: return@until null; ReadSlide(shift(ps, at), by, letters, thing) } ?: ReadSlide(listOf(P(1, 1), P(2, 1), P(3, 4)), P(-4, 0), letters, thing)

    /** [turn]: 180, 90, or 0 for one that is no quarter (steps of 15°, for the eye). */
    fun spinTo(rng: Random, off: Boolean, turn: Int, need: String? = null): SpinTo = until(good = { need?.let { b -> it.shows(b) } ?: (it.bugAnswers.size > 1) }) {
        val ps = Pieces.any(rng); val pin = pinFor(ps, off, rng) ?: return@until null; val deg = when (turn) { 180 -> 180.0; 90 -> 90.0 * rng.sign(); else -> listOf(30, 45, 60, 120, 135, 150).random(rng) * rng.sign().toDouble() }
        val im = Move.spin(pin, deg).apply(ps); val at = room(ps, im.map { P(floor(it.x), floor(it.y)) } + im.map { P(floor(it.x) + 1, floor(it.y) + 1) }, rng) ?: return@until null; val which = ps.indices.filter { !ps[it].near(pin) }.maxBy { rng.nextDouble() }
        SpinTo(shift(ps, at), pin + at, deg, which).takeIf { q -> q.off == off && (q.move.apply(q.ps[which]) far q.ps[which]) > 1.5 && fits(q.scene, 9.0) } } ?: SpinTo(listOf(P(1, 1), P(2, 1), P(3, 4)), P.O, if (turn == 0) 45.0 else turn.toDouble(), 2)
    private fun pinFor(ps: List<P>, off: Boolean, rng: Random): P? { val l = low(ps); val h = high(ps); val g = centroid(ps)
        return if (off) P(rng.nextInt(l.x.toInt() - 4, h.x.toInt() + 5), rng.nextInt(l.y.toInt() - 4, h.y.toInt() + 5)).takeIf { p -> !holds(ps, p) && ps.indices.all { gapToPiece(p, ps[it], ps[(it + 1) % ps.size]) >= 0.95 } }
        else (ps + (l.x.toInt()..h.x.toInt()).flatMap { x -> (l.y.toInt()..h.y.toInt()).map { P(x, it) } }.filter { holds(ps, it) }).filter { !it.near(g) }.random(rng) }

    fun findPin(rng: Random, off: Boolean, half: Boolean, told: Boolean, film: Boolean, need: String? = null): FindPin = until(good = { need?.let { b -> it.shows(b) } ?: (it.bugAnswers.isNotEmpty()) }) {
        val ps = Pieces.any(rng); val pin = pinFor(ps, off, rng) ?: return@until null; val deg = if (half) 180.0 else 90.0 * rng.sign(); val im = Move.spin(pin, deg).apply(ps).map(::whole); val at = room(ps + pin, im, rng) ?: return@until null
        FindPin(shift(ps, at), pin + at, deg, told, film).takeIf { it.off == off } } ?: FindPin(listOf(P(1, 1), P(2, 1), P(3, 4)), P.O, if (half) 180.0 else 90.0, told, film)

    fun whichMove(rng: Random, how: WhichMove.How, small: Boolean, thing: String): WhichMove = until { val ps = Pieces.any(rng, rng.nextInt(4, 6)); val g = centroid(ps); val v = P.polar(rng.nextDouble(4.0, 7.0), rng.nextDouble(360.0))
        val deg = (if (small) rng.nextInt(18, 31) else rng.nextInt(50, 181)) * rng.sign().toDouble(); val spun = Move.spin(g, deg) then Move.slide(v)
        val to = when (how) { WhichMove.How.SLID, WhichMove.How.CARRIED -> shift(ps, v); WhichMove.How.SPUN -> spun.apply(ps); WhichMove.How.FLIPPED -> (Move.flip(g, g + P.polar(1.0, rng.nextDouble(180.0))) then Move.slide(v)).apply(ps)
            WhichMove.How.BENT -> { val k = rng.nextInt(ps.size); (if (rng.nextBoolean()) Move.slide(v) else spun).apply(ps.mapIndexed { i, p -> if (i == k) p + P.polar(1.7, rng.nextDouble(360.0)) else p }) } }
        if (how == WhichMove.How.BENT && (!simple(to) || carries(ps, to, slack = 0.12).isNotEmpty() || corners(to).any { it < 25 } || !apart(ps, to))) return@until null
        if (how == WhichMove.How.FLIPPED && carries(ps, to, mayFlip = false, slack = 0.1).isNotEmpty()) return@until null
        val c = centroid(ps + to); if (!apart(ps, to)) return@until null
        WhichMove(shift(ps, -c), shift(to, -c), how, if (how == WhichMove.How.SPUN) deg else 0.0, thing) } ?: WhichMove(listOf(P(-5, 0), P(-4, 0), P(-3, 3)), listOf(P(3, 0), P(4, 0), P(5, 3)), WhichMove.How.SLID, 0.0, thing)
    private fun apart(a: List<P>, b: List<P>) = a.none { holds(b, it) } && b.none { holds(a, it) } && a.minOf { p -> b.minOf { it far p } } > 1.0 && perimeter(b) > 0

    fun enough(rng: Random, spin: Boolean, half: Boolean, picture: Boolean, world: World, need: String? = null): EnoughSaid { val l = world.pick(rng); val s = world.scene(l, rng)
        val o = if (need == Bug.WAY) Order(true, 90, null) else if (!spin) { val much = rng.nextInt(2, 6); val way = rng.nextInt(4); listOf(Order(false, much, way), Order(false, much, null), Order(false, null, way)).random(rng) }
            else if (half) Order(true, 180, null) else listOf(Order(true, 90, null), Order(true, 90, null), Order(true, 90, rng.sign()), Order(true, listOf(90, 180).random(rng), rng.sign(), pin = false), Order(true, null, rng.sign())).random(rng)
        return EnoughSaid(o, picture, s.who, furniture(l)) }

    private class Sort(val family: String, val d: Double, val make: (Random, World) -> Quest)
    private val yes = listOf(false, true)
    private fun thing(w: World, r: Random) = flat(w.pick(r))
    private val sorts: List<Sort> = buildList {
        for (both in yes) for (back in yes) for (all in yes) for (grid in yes) add(Sort("slide-to", 0.10 + (if (both) 0.15 else 0.0) + (if (back) 0.10 else 0.0) + (if (all) 0.15 else 0.0) + (if (!grid) 0.15 else 0.0)) { r, w -> slideTo(r, both, back, all, grid, thing(w, r)) })
        for (both in yes) for (letters in yes) for (over in yes) add(Sort("read-slide", 0.20 + (if (both) 0.15 else 0.0) + (if (!letters) 0.20 else 0.0) + (if (over) 0.10 else 0.0)) { r, w -> readSlide(r, both, letters, over, thing(w, r)) })
        for (off in yes) for (turn in listOf(180, 90, 0)) add(Sort("spin-to", 0.15 + (if (off) 0.25 else 0.0) + (if (turn != 180) 0.10 else 0.0) + (if (turn == 0) 0.20 else 0.0)) { r, _ -> spinTo(r, off, turn) })
        for (off in yes) for (half in yes) for (told in yes) for (film in yes) add(Sort("find-pin", 0.35 + (if (off) 0.20 else 0.0) + (if (!half) 0.15 else 0.0) + (if (!told) 0.10 else 0.0) + (if (!film) 0.15 else 0.0)) { r, _ -> findPin(r, off, half, told, film) })
        for (how in WhichMove.How.entries) for (small in yes) { if (small && how != WhichMove.How.SPUN) continue
            repeat(if (how == WhichMove.How.CARRIED) 4 else 1) { add(Sort("which-move", 0.18 + (if (how >= WhichMove.How.FLIPPED) 0.25 else 0.0) + (if (small) 0.20 else 0.0) + (if (how == WhichMove.How.CARRIED) 0.10 else 0.0)) { r, w -> whichMove(r, how, small, thing(w, r)) }) } }
        for (spin in yes) for (c in Claim.entries) for (pic in yes) { val q = WhatStays(spin, c, pic); add(Sort("what-stays", q.difficulty) { _, _ -> q }) }
        for (spin in yes) for (half in yes) for (pic in yes) { if (half && !spin) continue; add(Sort("enough-said", 0.30 + (if (spin) 0.15 else 0.0) + (if (half) 0.20 else 0.0) + (if (!pic) 0.15 else 0.0)) { r, w -> enough(r, spin, half, pic, w) }) }
    }
    /** A family that has something about this hard, then the closest it has. */
    fun near(rng: Random, want: Double, world: World): Quest { val by = sorts.groupBy { it.family }
        fun off(ss: List<Sort>) = ss.minOf { abs(it.d - want) }
        val near = by.values.filter { off(it) <= 0.10 }.ifEmpty { listOf(by.values.minBy { off(it) }) + by.values.filter { off(it) <= off(by.values.minBy(::off)) + 0.12 } }; val f = near.random(rng); val best = off(f)
        return f.filter { abs(it.d - want) <= best + 0.055 }.random(rng).make(rng, world) }
    /** A question that this wrong rule gets wrong. */
    fun showing(bug: String, rng: Random, world: World): Quest = when (bug) {
        Bug.MIDDLE -> spinTo(rng, true, 90, bug); Bug.CORNER -> spinTo(rng, true, 180, bug); Bug.WAY -> if (rng.nextBoolean()) enough(rng, true, false, true, world, bug) else spinTo(rng, true, 90, bug); Bug.HALF -> findPin(rng, true, false, true, false, bug)
        Bug.GAP -> readSlide(rng, false, true, false, thing(world, rng), bug); Bug.MIRROR -> slideTo(rng, false, rng.nextBoolean(), false, true, thing(world, rng), bug); Bug.STEERS -> slideTo(rng, false, true, false, true, thing(world, rng), bug); else -> whichMove(rng, WhichMove.How.CARRIED, false, thing(world, rng)) }
}

// ------------------------------------------------------------------------------------------------ the dots, the strings, the crane

/** Dots scattered evenly over ±[w] by ±[h], none nearer than [gap] to another. A net of small boxes finds the neighbours, so it is quick on any phone. */
internal fun scatter(w: Double, h: Double, gap: Double, rng: Random, tries: Int = 14): List<P> { val s = gap / 1.4143; val cols = (2 * w / s).toInt() + 1; val rows = (2 * h / s).toInt() + 1; val net = arrayOfNulls<P>(cols * rows); val out = ArrayList<P>()
    fun free(p: P): Boolean { val i = ((p.x + w) / s).toInt(); val j = ((p.y + h) / s).toInt(); for (y in max(0, j - 2)..min(rows - 1, j + 2)) for (x in max(0, i - 2)..min(cols - 1, i + 2)) net[y * cols + x]?.let { if ((it far p) < gap) return false }
        return true }
    repeat((4 * w * h / (gap * gap) * tries).toInt()) { val p = P(rng.nextDouble(-w, w), rng.nextDouble(-h, h)); if (free(p)) { out += p; net[((p.y + h) / s).toInt() * cols + ((p.x + w) / s).toInt()] = p } }; return out }

/** For three rows at once: C too is seen from the pin in a direction of its own, or its row would lie on another. */
internal fun spunThree(rng: Random, tall: Double = 6.4): Spun { fun apart(s: Spun) = listOf(s.a, s.b).all { angle(it, s.pin!!, s.c) in 14.0..166.0 }
    repeat(300) { val s = spun(rng, tall = tall); if (apart(s)) return s }; return Spun(P(-4, 1), P(-1, 4), P(-4, 4), P.O, Move.spin(P.O, -90.0)) }
/** Two points and their twins after one spin, in squares, for the strings: [a] and [b] lie well apart as seen from the pin, or their two rows of pins would nearly be one row. */
internal data class Spun(val a: P, val b: P, val c: P, val pin: P?, val move: Move) { val a2 = move.apply(a); val b2 = move.apply(b); val c2 = move.apply(c); val all get() = listOf(a, b, c, a2, b2, c2) + listOfNotNull(pin) }
internal fun spun(rng: Random, slid: Boolean = false, wide: Double = 6.4, tall: Double = 6.4): Spun { repeat(4000) { val ps = Pieces.any(rng, 3).let { shift(it, P(rng.nextDouble(-6.0, 4.0), rng.nextDouble(-6.0, 4.0))) }; val (a, b, c) = ps
    val s = if (slid) Spun(a, b, c, null, Move.slide(P.polar(rng.nextDouble(5.0, 7.5), rng.nextDouble(360.0)))) else { val pin = P(rng.nextInt(-3, 4), rng.nextInt(-3, 4)); Spun(a, b, c, pin, Move.spin(pin, rng.nextInt(60, 141) * (if (rng.nextBoolean()) 1.0 else -1.0))) }
    // After a slide the two rows must be seen to be two.
    if (slid && abs((b - a) dot s.move.step.unit) < 2.2) return@repeat
    if (s.all.any { abs(it.x) > wide || abs(it.y) > tall }) return@repeat; val im = listOf(s.a2, s.b2, s.c2); if (ps.any { p -> im.any { (it far p) < 2.2 } } || ps.any { holds(im, it) } || im.any { holds(ps, it) }) return@repeat
    if (s.pin != null && ((ps + im).any { (it far s.pin) < 2.4 } || holds(ps, s.pin) || holds(im, s.pin) || angle(a, s.pin, b).let { it < 35 || it > 145 })) return@repeat
    return s }
    return if (slid) Spun(P(-4, -2), P(-1, -2), P(-1, 1), null, Move.slide(P(4.0, 3.0))) else Spun(P(-4, 1), P(-1, 4), P(-4, 4), P.O, Move.spin(P.O, -90.0)) }

/** The hook swung from p to q, always as far from the mast. */
internal data class Crane(val p: P, val q: P) {
    val quarter = setOf(whole(mid(p, q) + (q - p).left / 2.0), whole(mid(p, q) - (q - p).left / 2.0)); val half = setOf(whole(mid(p, q)))
    companion object { fun words(ps: Collection<P>) = if (ps.isEmpty()) "none" else say(ps.sortedWith(compareBy({ it.x }, { it.y })))
        fun make(rng: Random): Crane { while (true) { val p = P(rng.nextInt(-4, 5), rng.nextInt(-4, 5)); val q = p + P(2 * rng.nextInt(-3, 4), 2 * rng.nextInt(-3, 4)); val c = Crane(p, q); if (p.x != q.x && p.y != q.y && abs(abs(p.x - q.x) - abs(p.y - q.y)) > 0 && (p far q) > 4.4 && (c.quarter + q).all { abs(it.x) <= 4 && abs(it.y) <= 4 }) return c } } } }

/** A cabin starts at one of the four ends of the wheel and goes a quarter of the way round. */
internal data class Wheel(val r: Int, val from: Int, val way: Int) { val start = P.polar(r.toDouble(), 90.0 * from).let(::whole); val end = P.polar(r.toDouble(), 90.0 * (from + way)).let(::whole); val slide = end - start
    companion object { fun make(rng: Random) = Wheel(rng.nextInt(2, 6) * 5, listOf(3, 3, 0, 2, 1).random(rng), if (rng.nextBoolean()) 1 else -1) } }
