package org.navgurukul.geometry.g18

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.math.Rat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// The rules of the places where the learner works, without a screen: the broken crop tool, the quilt, the road, the leaning phone, the tiles.

// ------------------------------------------------------------------------------------------------ the game: a crop tool that can only zoom

/** Steps across the photo, and how far a head reaches from its middle. The edge of a zoomed photo always runs a third of a step, a half or more beside a dot, so a head that reaches just a third is wholly in or wholly out whenever it looks so. */
internal const val WIDE = 12.0
internal const val HEAD = 1.0 / 3
/** Heads are drawn with this radius, and nothing of them comes further out than [HEAD]: five sixths of it. */
internal const val DRAWN = 0.4
private const val TINY = 1e-6

/** The part of the world that fills the frame: its lowest left corner and its width, in steps of the first photo. */
internal data class Frame(val lo: P, val w: Double) {
    /** Zoom [k] times with the finger on the dot [d] of the screen. What lies under the finger stays there. */
    fun press(d: P, k: Rat): Frame { val n = w / k.toDouble(); return Frame(lo + d * ((w - n) / WIDE), n) }
    /** Where a place of the world is on the screen. */
    fun lands(p: P) = (p - lo) * (WIDE / w)
    fun whole(p: P) = p.x >= lo.x + HEAD - TINY && p.x <= lo.x + w - HEAD + TINY && p.y >= lo.y + HEAD - TINY && p.y <= lo.y + w - HEAD + TINY
    fun gone(p: P) = p.x <= lo.x - HEAD + TINY || p.x >= lo.x + w + HEAD - TINY || p.y <= lo.y - HEAD + TINY || p.y >= lo.y + w + HEAD - TINY
    companion object { val ALL = Frame(P.O, WIDE) }
}

/** What went wrong: who, one of the family or not, and past which side they stand (or, for a stranger, near which side they still show). */
internal class Miss(val who: Int, val family: Boolean, val side: String)

/** One photo. [cards] may be used, each once when [once]; there are [presses] presses. [key] is one way to win. */
internal class Board(val level: Int, val family: List<P>, val strangers: List<P>, val cards: List<Rat>, val key: List<Pair<P, Rat>>) {
    val presses get() = key.size; val once get() = level == 5
    fun wins(f: Frame) = family.all(f::whole) && strangers.all(f::gone)
    fun misses(f: Frame): List<Miss> { fun side(p: P): String { val q = f.lands(p); val r = HEAD * WIDE / f.w; val over = listOf("on the left" to r - q.x, "on the right" to q.x - (WIDE - r), "at the bottom" to r - q.y, "at the top" to q.y - (WIDE - r)); return over.maxBy { it.second }.first }
        return family.indices.filter { !f.whole(family[it]) }.map { Miss(it, true, side(family[it])) } + strangers.indices.filter { !f.gone(strangers[it]) }.map { Miss(it, false, side(strangers[it])) } }
    val middle: P get() = family.reduce(P::plus) / family.size.toDouble()
    /** The frame the key leads to. */
    val goal: Frame get() = key.fold(Frame.ALL) { f, (d, k) -> f.press(d, k) }
}

internal object Boards {
    val ZOOMS = listOf(Rat.of(3, 2), Rat.of(2), Rat.of(3))
    /** Every dot that wins with one press of [k] from [from]. */
    fun solve(b: Board, k: Rat, from: Frame = Frame.ALL): List<P> { val out = ArrayList<P>(); for (x in 0..12) for (y in 0..12) { val d = P(x, y); if (b.wins(from.press(d, k))) out += d }; return out }

    /** Level 6: of all dots that let everybody in with ×½, the share after which one more press can still win. */
    fun openings(b: Board): Double { var open = 0; var good = 0; for (x in 0..12) for (y in 0..12) { val f = Frame.ALL.press(P(x, y), HALF); if (b.family.all(f::whole)) { open++; if (canWin(b, f)) good++ } }; return if (open == 0) 0.0 else good.toDouble() / open }
    /** Columns in which somebody of the family would already be cut off at the left or the right are passed over: it is asked for up to 169 openings. */
    fun canWin(b: Board, from: Frame): Boolean { val left = b.family.minOf { it.x } - HEAD + 0.01; val right = b.family.maxOf { it.x } + HEAD - 0.01
        return ZOOMS.any { k -> (0..12).any { x -> val f = from.press(P(x, 0), k); f.lo.x <= left && f.lo.x + f.w >= right && (0..12).any { y -> b.wins(from.press(P(x, y), k)) } } } }

    /** The board of the design, worked out by hand: only ×2 on (11, 5) or (12, 5) wins. */
    private fun known(level: Int) = Board(level, listOf(P(7, 8), P(11, 3), P(10, 8), P(7, 5)), listOf(P(5, 5), P(6, 10), P(9, 9), P(11, 1), P(8, 10), P(9, 2)), if (level == 1) listOf(Rat.of(2)) else ZOOMS, listOf(P(12, 5) to Rat.of(2)))

    fun make(level: Int, rng: Random, most: Int = 3000): Board = if (level == 6) far(rng, 2 * most) else near(level, rng, most)

    private fun apart(ps: List<P>) = ps.indices.all { i -> (0 until i).all { abs(ps[i].x - ps[it].x) + abs(ps[i].y - ps[it].y) >= 2 } }
    /** Built from its answer: a dot, a card, four heads inside, six just outside. Kept when no other card works and pressing the family's middle fails. */
    private fun near(level: Int, rng: Random, most: Int): Board { val k = if (level == 5) Rat.of(3) else ZOOMS.random(rng); val all = (1..11).flatMap { x -> (1..11).map { P(x, it) } }
        repeat(most) { val d = P(rng.nextInt(13), rng.nextInt(13)); val f = Frame.ALL.press(d, k); val ins = all.filter(f::whole); if (ins.size < 4) return@repeat
            val outs = all.filter { f.gone(it) && it.x >= f.lo.x - 2 && it.x <= f.lo.x + f.w + 2 && it.y >= f.lo.y - 2 && it.y <= f.lo.y + f.w + 2 }; if (outs.size < 6) return@repeat
            val family = ins.shuffled(rng).take(4); val strangers = outs.shuffled(rng).take(6); if (!apart(family + strangers)) return@repeat
            val b = Board(level, family, strangers, when (level) { 1 -> listOf(k); 5 -> ZOOMS.take(2); else -> ZOOMS }, if (level == 5) listOf(d to ZOOMS[0], d to ZOOMS[1]) else listOf(d to k))
            if (ZOOMS.any { z -> z != k && solve(b, z).isNotEmpty() } || solve(b, k).size !in 1..4) return@repeat
            if (ZOOMS.any { z -> b.wins(Frame.ALL.press(b.middle, z)) || b.wins(Frame.ALL.press(P(Math.round(b.middle.x).toInt(), Math.round(b.middle.y).toInt()), z)) }) return@repeat
            return b }
        return if (level == 5) Board(5, listOf(P(5, 4), P(3, 5), P(5, 6), P(4, 7)), listOf(P(2, 2), P(1, 7), P(7, 2), P(1, 5), P(6, 7), P(5, 9)), ZOOMS.take(2), listOf(P(2, 5) to ZOOMS[0], P(2, 5) to ZOOMS[1])) else known(level) }
    /** One of the family stands past the edge of the photo: first zoom out by ½, then in. */
    private fun far(rng: Random, most: Int): Board { val cards = listOf(HALF) + ZOOMS
        repeat(most) { val d1 = P(rng.nextInt(13), rng.nextInt(13)); val d2 = P(rng.nextInt(13), rng.nextInt(13)); val k = ZOOMS.random(rng); val f = Frame.ALL.press(d1, HALF).press(d2, k)
            val near = (Math.floor(f.lo.x).toInt() - 2..Math.ceil(f.lo.x + f.w).toInt() + 2).flatMap { x -> (Math.floor(f.lo.y).toInt() - 2..Math.ceil(f.lo.y + f.w).toInt() + 2).map { P(x, it) } }
            val wide = Frame.ALL.press(d1, HALF); fun seen(p: P): Boolean { return Frame.ALL.whole(p) }; fun past(p: P): Boolean { return Frame.ALL.gone(p) && wide.whole(p) }
            val home = near.filter { f.whole(it) && seen(it) }; val aunt = near.filter { f.whole(it) && past(it) && (it.x in 1.0..11.0 || it.y in 1.0..11.0) }; if (home.size < 3 || aunt.isEmpty()) return@repeat
            val family = home.shuffled(rng).take(3) + aunt.random(rng); val strangers = near.filter { f.gone(it) && (seen(it) || past(it)) }.shuffled(rng).take(6); if (strangers.size < 6 || strangers.count(::seen) < 3 || !apart(family + strangers)) return@repeat
            val b = Board(6, family, strangers, cards, listOf(d1 to HALF, d2 to k)); val count = ZOOMS.sumOf { solve(b, it, wide).size }; if (count !in 1..5) return@repeat
            val m = wide.lands(b.middle); if (ZOOMS.any { b.wins(wide.press(m, it)) || b.wins(wide.press(P(Math.round(m.x).toInt(), Math.round(m.y).toInt()), it)) } || openings(b) < 0.6) return@repeat
            return b }
        return Board(6, listOf(P(5, 3), P(10, 7), P(6, 4), P(13, 2)), listOf(P(1, 8), P(15, 4), P(16, 0), P(3, 11), P(9, 11), P(16, 2)), cards, listOf(P(6, 2) to HALF, P(8, 0) to Rat.of(2))) }
}
/** Pressing a dot, as a question for the app: which spot must stay still, so that just this part fills the photo? */
internal fun Board.asked(): Told { val (d, _) = key.last(); val m = goal.let { P(Math.round(middle.x).toInt(), Math.round(middle.y).toInt()) }
    return Told("find-nail", 0.35 + 0.08 * level, place(d), if (presses == 1 && m != d) mapOf(Bug.MIDDLE to place(m)) else emptyMap()) }

// ------------------------------------------------------------------------------------------------ the quilt

/** One quilt block: a strip on the left, and pieces of one width beside it, one above the other. The strip's width [left] must become [to]. */
internal class Quilt(val left: Rat, val right: Rat, val hs: List<Rat>, val to: Rat) {
    val k = to / left; val high = hs.reduce(Rat::plus)
    /** Width and height of each piece, the strip first. */
    val pieces: List<Pair<Rat, Rat>> = listOf(left to high) + hs.map { right to it }
    fun times(i: Int) = pieces[i].let { (w, h) -> w * k to h * k }
    fun adding(i: Int) = (to - left).let { d -> pieces[i].let { (w, h) -> w + d to h + d } }
    companion object { fun make(rng: Random) = Quilt(4.r, 6.r, listOf(2.r, 3.r, 5.r).shuffled(rng), 6.r) }
}
/** The four pieces as they were cut. */
internal class Sewn(val cuts: List<Pair<Rat, Rat>>) { val leftHigh = cuts[0].second; val rightHigh = cuts.drop(1).map { it.second }.reduce(Rat::plus); val level = leftHigh == rightHigh; val even = cuts.drop(1).map { it.first }.toSet().size == 1
    /** Lies flat: no side has cloth to spare. */
    val flat = level && even
    fun same(q: Quilt) = cuts.indices.all { cuts[it] == q.times(it) } }

// ------------------------------------------------------------------------------------------------ a road and a thread along it

/** A winding road as many short steps of one length, each with its direction. A thread laid along it can be unbent without getting longer. */
internal class Road(val start: P, private val dirs: DoubleArray, val long: Double) {
    val n get() = dirs.size; private val step = long / n
    /** The first [part] of the thread. [bend] is 1 as it lies on the road and 0 when it is pulled straight, level, from [from]. */
    fun thread(bend: Double = 1.0, from: P = start, part: Double = 1.0): List<P> { val out = ArrayList<P>(n + 1); var p = from; out += p; val m = (n * part).toInt()
        for (i in 0 until m) { p += P.polar(step, dirs[i] * bend); out += p }; val rest = n * part - m; if (rest > 1e-6 && m < n) out += p + P.polar(step * rest, dirs[m] * bend); return out }
    /** Places where it turns most, to lay the thread by tapping: shares of the way, the last one the end. */
    val bends: List<Double> by lazy { val turn = (4 until n - 4).filter { i -> val a = dirs[i + 1] - dirs[i]; val b = dirs[i] - dirs[i - 1]; a * b < 0 || a == 0.0 && b != 0.0 }.map { it.toDouble() / n }; (turn.fold(emptyList<Double>()) { l, t -> if (l.isEmpty() && t > 0.12 || l.isNotEmpty() && t - l.last() > 0.12) l + t else l }.filter { it < 0.9 } + 1.0) }
    companion object {
        /** [long] in marks, inside the map from ([x0], [y0]) to ([x1], [y1]). It never comes near itself. */
        fun make(rng: Random, long: Double, x0: Double, y0: Double, x1: Double, y1: Double, n: Int = 72): Road {
            repeat(4000) { val h = rng.nextDouble(-35.0, 35.0); val a = rng.nextDouble(45.0, 82.0); val f = rng.nextDouble(1.1, 1.9); val s = rng.nextDouble(0.0, 6.28); val a2 = rng.nextDouble(8.0, 28.0); val f2 = rng.nextDouble(2.2, 3.4)
                val dirs = DoubleArray(n) { val u = (it + 0.5) / n; h + a * sin(2 * PI * f * u + s) + a2 * sin(2 * PI * f2 * u + 1.7 * s) }
                val r0 = Road(P.O, dirs, long); val ps = r0.thread(); val lo = P(ps.minOf { it.x }, ps.minOf { it.y }); val hi = P(ps.maxOf { it.x }, ps.maxOf { it.y }); if (hi.x - lo.x > x1 - x0 || hi.y - lo.y > y1 - y0 || hi.x - lo.x > 0.85 * long) return@repeat
                for (i in ps.indices step 3) for (j in i + n / 5..n step 3) if (ps[i] far ps[j] < 0.55) return@repeat
                return Road(P(x0 - lo.x + rng.nextDouble() * (x1 - x0 - hi.x + lo.x), y0 - lo.y + rng.nextDouble() * (y1 - y0 - hi.y + lo.y)), dirs, long) }
            return Road(P((x0 + x1) / 2 - long * 0.4, (y0 + y1) / 2), DoubleArray(n) { 40 * sin(2 * PI * it / n) }, long) }
    }
}

// ------------------------------------------------------------------------------------------------ leaning

/** Leaning a sheet away by [deg] makes it look shorter; this is how many times too tall it may be drawn to look right then. */
internal fun hides(deg: Double) = 1 / cos(deg.coerceIn(0.0, 80.0) * PI / 180)
internal fun leanFor(k: Double) = acos(1 / k) * 180 / PI

// ------------------------------------------------------------------------------------------------ one triangle out of many

/** One tile in a triangle cut into rows from its corner C. [row] counts from 1. An [up] tile stands like the first one; the others are turned half round. */
internal data class Cell(val row: Int, val i: Int, val up: Boolean) {
    /** Corners matching C, A and B of the first tile. */
    fun corners(u: P, v: P): List<P> { val a = row - 1 - i; val o = u * a.toDouble() + v * i.toDouble(); return if (up) listOf(o, o + u, o + v) else listOf(o + v, o + v - u, o) }
    companion object { fun row(r: Int) = List(r) { Cell(r, it, true) } + List(r - 1) { Cell(r, it, false) } }
}
