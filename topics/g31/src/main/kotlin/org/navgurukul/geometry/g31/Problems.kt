package org.navgurukul.geometry.g31

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.inside
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

// The nine families. Every answer, and what every wrong idea would answer, is worked out here.

/** The two (or three) that a place should be fair to, from the learner's own world. */
internal enum class Duo(val life: Life, val one: String, val two: String, val three: String, val spot: String) {
    FIELD(Life.SPORT, "Asha", "Dev", "Meena", "the ball"), TAXI(Life.TRAVEL, "taxi A", "taxi D", "taxi M", "you"), STALL(Life.SHOP, "stall A", "stall D", "stall M", "you"), TOWER(Life.PHONE, "tower A", "tower D", "tower M", "your phone"), PUMP(Life.FARM, "pump A", "pump D", "pump M", "you");
    companion object { fun of(rng: Random, world: World) = world.pick(rng, entries.map { it.life }).let { l -> entries.first { it.life == l } } }
}
internal enum class Job(val id: String) { SIREN("corners"), TANK("walls"), TRAY("balance"), LONGEST(""), TOTAL("") }

internal sealed interface Task {
    /** Who is nearer to [ball]? [star]: a fair place already found. */
    class Nearer(val a: P, val d: P, val ball: P, val star: P?, val duo: Duo) : Task { val tie = abs((ball far a) - (ball far d)) < 1e-9 }
    class Tick(val a: P, val d: P, val dots: List<P>, val star: P?, val drawn: Boolean, val duo: Duo) : Task { val fits = dots.indices.filter { abs((dots[it] far a) - (dots[it] far d)) < 1e-9 }; fun name(i: Int) = "PQRSTU"[i].toString() }
    /** Two roads part at O. One climbs [a] for every [b] along the other. You stand [k]·[c] from O on the other. A string runs from you to a post of the climbing road. */
    class Wall(val a: Int, val b: Int, val c: Int, val k: Int) : Task { val you = P(k * c, 0); private val u = P(b, a) / c.toDouble(); /** How many posts further the one straight across from you is. */ val across = if (a < b) 2 else 4; val step = k * a * a / (across.toDouble() * b); val foot = k * b.toDouble()
        /** Posts along the climbing road, by how many steps from the square-on one. */
        val posts = (-6..5).filter { foot + it * step > 0.25 * k * c }.takeLast(9); fun post(j: Int) = u * (foot + j * step)
        fun reach(j: Int) = post(j) far you
        val ends = P.O to u * (foot + (posts.last() + 0.6) * step) }
    /** Fair to the floor and the left wall of a room: where does that line come out? */
    class Room(val w: Int, val h: Int) : Task { /** Every metre on the far walls: along the top, then down the right side. */ val pegs: List<P> = (1..w).map { P(it, h) } + (h - 1 downTo 1).map { P(w, it) }; fun name(i: Int) = if (i < w) "${i + 1} along" else "${h - 1 - (i - w)} up" }
    class Halve(val deg: Int) : Task
    /** Three on whole steps. [centre] is null when they stand in a row. [shown]: false when only their addresses are given. */
    class Three(val ps: List<P>, val centre: P?, val shown: Boolean, val duo: Duo) : Task
    /** Three walls of whole metres. [high]: the height on wall [on] when the area is not given. */
    class Round(val ps: List<P>, val sides: List<Int>, val area: Int, val r: Int, val on: Int, val high: Int?) : Task
    /** A card hangs together along the line from a corner to the middle of the far side, [m] cm long. */
    class Balance(val tri: List<P>, val m: Int, val fromCorner: Boolean) : Task
    class Pieces(val tri: List<P>) : Task
    class Count(val d: Int, val r: Int, val duo: Duo) : Task { val truth = if (2 * r > d) 2 else if (2 * r == d) 1 else 0
        /** How far from AD the places lie, and the places, with A and D on the level line through O. */ val up = sqrt(maxOf(0.0, r.toDouble() * r - d * d / 4.0)); val places = when (truth) { 2 -> listOf(P(0.0, up), P(0.0, -up)); 1 -> listOf(P.O); else -> emptyList() } }
    /** Three marked places in a triangle of towns: fair to the corners, fair to the walls, and the balance point, in the order [order]. */
    class Which(val job: Job, val ps: List<P>, val order: List<String>) : Task { fun place(id: String) = when (id) { "corners" -> spot(ps[0], ps[1], ps[2])!!; "walls" -> inside(ps[0], ps[1], ps[2]).c; else -> centroid(ps) } }
}

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, /** How deep it goes, 1 to 4. */ val stage: Int, /** The chance of being right by luck. */ val luck: Double) : Problem {
    fun bug(given: String) = if (given == answer) null else bugAnswers.entries.firstOrNull { it.value == given }?.key }

internal object Make {
    val ALL = listOf("nearer", "tick-all", "to-the-line", "split-corner", "three-fair", "widest-round", "balance", "how-many", "which-job")
    const val BOTH = "both"; const val FIRST = "one first"; const val NONE = "none"; const val WIDE = "the wide piece"; const val TIP = "the corner piece"; const val SAME = "the same"
    /** Half of what the picture shows, in metres from the middle. */ const val HALF = 42.0

    /** The tilt of a figure is chosen when it is asked, and reported as its look, so it is not counted in here. */
    private fun q(family: String, hard: Double, answer: String, task: Task, stage: Int, luck: Double, vararg bugs: Pair<String, String>?) = Q(family, hard.coerceIn(0.0, 1.0), answer, bugs.filterNotNull().filter { it.second != answer }.toMap(), task, stage, luck)

    fun near(rng: Random, want: Double, world: World): Q { val some = List(18) { of(rng, ALL.random(rng), world) }; return some.filter { abs(it.difficulty - want) < 0.07 }.randomOrNull(rng) ?: some.minBy { abs(it.difficulty - want) } }
    /** One of [family] near [want]. */
    fun of(rng: Random, family: String, world: World, want: Double): Q = List(8) { of(rng, family, world) }.minBy { abs(it.difficulty - want) }

    fun of(rng: Random, family: String, world: World = World()): Q = when (family) {
        "nearer" -> nearer(rng, world); "tick-all" -> tick(rng, world); "to-the-line" -> wall(rng); "split-corner" -> if (rng.nextInt(3) < 2) room(rng) else halve(rng); "three-fair" -> three(rng, world)
        "widest-round" -> round(rng); "balance" -> if (rng.nextInt(3) < 2) balance(rng) else pieces(rng); "how-many" -> count(rng, world); else -> which(rng) }

    private fun nearer(rng: Random, world: World): Q { val g = rng.nextInt(15, 28); val a = P(-g, 0); val d = P(g, 0); val side = if (rng.nextBoolean()) 1 else -1; val duo = Duo.of(rng, world)
        if (rng.nextInt(3) == 0) { val y = side * rng.nextInt(9, 33); val star = if (rng.nextBoolean()) P(0, -side * rng.nextInt(9, 25)) else null
            return q("nearer", 0.30 + (if (star != null) 0.05 else 0.0), BOTH, Task.Nearer(a, d, P(0, y), star, duo), if (star == null) 1 else 2, 0.33, if (star == null) Bug.SPOT to FIRST else Bug.SIDE to FIRST) }
        while (true) { val p = P(rng.nextInt(-37, 38), rng.nextInt(-33, 34)); val x = p far a; val y = p far d; if (minOf(x, y) < 7 || maxOf(x, y) / minOf(x, y) !in 1.5..2.6) continue; val out = abs(p.x) > g
            return q("nearer", 0.05 + if (out) 0.15 else 0.0, if (x < y) "A" else "D", Task.Nearer(a, d, p, null, duo), 1, 0.33) } }

    private fun tick(rng: Random, world: World): Q { while (true) { val g = rng.nextInt(14, 23); val a = P(-g, 0); val d = P(g, 0); val side = if (rng.nextBoolean()) 1 else -1; val star = rng.nextInt(3) < 2; val n = rng.nextInt(2, 5)
        val ys = ArrayList<Int>(); fun add(from: Int, to: Int, s: Int) { val y = s * rng.nextInt(from, to); if (ys.all { abs(it - y) >= 9 }) ys += y }
        val s0 = side * rng.nextInt(9, 24)
        if (star) { add(9, 36, side); repeat(n - 1) { add(9, 36, -side) }; if (ys.any { abs(it - s0) < 9 }) continue } else { ys += 0; add(10, 36, side); add(10, 36, -side); if (n == 4) add(10, 36, side) }
        if (ys.size != if (star) n else maxOf(3, n)) continue
        val dots = ys.mapTo(ArrayList()) { P(0, it) }; var tries = 0
        while (dots.size < 6 && tries++ < 200) { val p = P(rng.nextInt(-34, 35), rng.nextInt(-36, 37)); val x = p far a; val y = p far d; if (maxOf(x, y) / minOf(x, y).coerceAtLeast(0.1) < 1.5 || minOf(x, y) < 8 || dots.any { it far p < 9 } || star && (p far P(0, s0)) < 9) continue; dots += p }
        if (dots.size < 6) continue; dots.shuffle(rng); val drawn = rng.nextBoolean(); val t = Task.Tick(a, d, dots, if (star) P(0, s0) else null, drawn, Duo.of(rng, world)); fun names(f: (P) -> Boolean) = dots.indices.filter { f(dots[it]) }.joinToString(" ") { t.name(it) }
        return q("tick-all", 0.15 + 0.10 * (ys.size - 2) + if (drawn) 0.0 else 0.15, names { it.x == 0.0 }, t, if (star) 2 else 1, 0.03, if (star) Bug.SIDE to names { it.x == 0.0 && it.y * side > 0 } else Bug.SPOT to names { it.len == 0.0 }) } }

    private fun wall(rng: Random): Q { val (t, hard) = listOf(Triple(3, 4, 5) to 0.30, Triple(4, 3, 5) to 0.32, Triple(5, 12, 13) to 0.40, Triple(8, 15, 17) to 0.40).random(rng); val (a, b, c) = t; val k = rng.nextInt(1, 60 / c + 1); val w = Task.Wall(a, b, c, k)
        return q("to-the-line", hard + if (rng.nextBoolean()) 0.0 else 0.02, num(w.reach(0)), w, 2, 0.12, Bug.SLANT to num(k * c * a / b.toDouble())) }

    private fun room(rng: Random): Q { val h = rng.nextInt(4, 11); val w = rng.nextInt(h + 3, minOf(21, h * 2 + 5)); return q("split-corner", 0.25 + if (w < h * 1.7) 0.05 else 0.0, "$h along", Task.Room(w, h), 2, 0.06, Bug.FAR to "$w along") }
    private fun halve(rng: Random): Q { val deg = 2 * rng.nextInt(20, 71); return q("split-corner", 0.35, "${deg / 2}°", Task.Halve(deg), 2, 0.12) }

    /** Whole steps at the same distance from a whole step. */
    private val RINGS = listOf(25, 50, 65, 85).map { n -> (-9..9).flatMap { x -> (-9..9).mapNotNull { y -> P(x, y).takeIf { x * x + y * y == n } } } }
    const val PAGE = 20
    private fun three(rng: Random, world: World): Q { val duo = Duo.of(rng, world); val shown = rng.nextInt(3) < 2
        if (rng.nextInt(6) == 0) while (true) { val v = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); if (v.len < 3) continue; val p = P(rng.nextInt(1, PAGE), rng.nextInt(1, PAGE)); val (i, j) = listOf(1 to 2, 1 to 3, 2 to 3).random(rng); val ps = listOf(p, p + v * j.toDouble(), p + v * i.toDouble()); if (ps.any { it.x !in 1.0..PAGE - 1.0 || it.y !in 1.0..PAGE - 1.0 }) continue
            return q("three-fair", 0.55 + if (shown) 0.0 else 0.15, NONE, Task.Three(ps, null, shown, duo), 3, 0.1, average(ps)) }
        val want = rng.nextInt(4); val even = want != 2 && rng.nextBoolean() // a square corner's average is never on whole steps here. 0, 1: the centre outside; 2: a square corner; 3: inside
        while (true) { val ring = RINGS.random(rng); val o = P(rng.nextInt(2, PAGE - 1), rng.nextInt(2, PAGE - 1)); val ps = List(3) { ring.random(rng) + o }; if (ps.any { it.x !in 1.0..PAGE - 1.0 || it.y !in 1.0..PAGE - 1.0 } || ps[0] far ps[1] < 4 || ps[1] far ps[2] < 4 || ps[2] far ps[0] < 4) continue
            val most = (0..2).maxOf { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }; val out = most > 90.01; val square = abs(most - 90) < 0.01; if (most > 150 || out != want < 2 || square != (want == 2)) continue
            if (even && average(ps) == null) continue
            return q("three-fair", 0.45 + (if (out) 0.15 else 0.0) + if (shown) 0.0 else 0.15, said(o), Task.Three(ps, o, shown, duo), 3, 0.02, if (out) Bug.INSIDE to NONE else null, average(ps)) } }
    private fun average(ps: List<P>) = centroid(ps).takeIf { abs(it.x - round(it.x)) < 1e-9 && abs(it.y - round(it.y)) < 1e-9 }?.let { Bug.CENTRE to said(it) }

    /** Yards whose walls, ground and widest round tank are all whole numbers, and not too thin to draw. */
    val YARDS: List<Triple<List<Int>, Int, Int>> = (3..30).flatMap { a -> (a..30).flatMap { b -> (b..30).mapNotNull { c -> if (a + b <= c) return@mapNotNull null; val t = (a + b + c) * (b + c - a) * (a + c - b) * (a + b - c); val s = sqrt(t.toDouble()).toInt(); val whole = (s - 1..s + 1).firstOrNull { it * it == t } ?: return@mapNotNull null
        if (whole % 4 != 0 || whole / 2 % (a + b + c) != 0) return@mapNotNull null; val r = whole / 2 / (a + b + c); val ps = triangle(a.toDouble(), b.toDouble(), c.toDouble()); if (r !in 1..6 || (0..2).any { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) < 25 }) null else Triple(listOf(a, b, c), whole / 4, r) } } }
    private fun round(rng: Random): Q { while (true) { val (s, area, r) = YARDS.random(rng); val m = s.shuffled(rng); val ps = triangle(m[1].toDouble(), m[2].toDouble(), m[0].toDouble()); val square = s[0] * s[0] + s[1] * s[1] == s[2] * s[2]; val sides = listOf(m[0], m[1], m[2]) // from corner 0 to 1, 1 to 2, 2 to 0
        val on = (0..2).filter { 2 * area % sides[it] == 0 }.randomOrNull(rng); val hide = on != null && rng.nextInt(3) < 2; val high = if (hide) 2 * area / sides[on!!] else null; if (high != null && high % 3 == 0 && high / 3 == r) continue
        return q("widest-round", 0.50 + (if (square) 0.0 else 0.10) + if (hide) 0.15 else 0.0, "$r", Task.Round(ps, sides, area, r, on ?: 0, high), 3, 0.08, if (high != null && high % 3 == 0) Bug.CENTRE to "${high / 3}" else null) } }

    /** A triangle that is neither thin nor nearly equal-sided, about 20 across. */
    fun odd(rng: Random): List<P> { while (true) { val ps = listOf(P(0, 0), P(rng.nextInt(14, 21), rng.nextInt(-3, 4)), P(rng.nextInt(1, 17), rng.nextInt(10, 19))); val low = (0..2).minOf { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }; val s = (0..2).map { ps[it] far ps[(it + 1) % 3] }; if (low > 34 && s.max() / s.min() > 1.18) return ps } }
    private fun balance(rng: Random): Q { val m = 3 * rng.nextInt(3, 21); val corner = rng.nextBoolean(); return q("balance", 0.25 + if (corner) 0.10 else 0.0, "${if (corner) 2 * m / 3 else m / 3}", Task.Balance(odd(rng), m, corner), 2, 0.05, Bug.HALVES to num(m / 2.0)) }
    private fun pieces(rng: Random) = q("balance", 0.45, WIDE, Task.Pieces(odd(rng)), 3, 0.33, Bug.HALVES to SAME)

    private fun count(rng: Random, world: World): Q { val duo = Duo.of(rng, world); val d = 2 * rng.nextInt(10, 26); return when (rng.nextInt(4)) {
        0 -> q("how-many", 0.60, "1", Task.Count(d, d / 2, duo), 3, 0.33)
        1 -> { val r = rng.nextInt((d * 0.3).toInt() + 1, (d / 2.2).toInt() + 1); q("how-many", 0.60, "0", Task.Count(d, r, duo), 3, 0.33) }
        // Someone who thinks only the middle is fair finds no place this far out; someone who looks on one side finds one.
        else -> { val r = rng.nextInt((d * 0.56).toInt() + 1, (d * 0.92).toInt()); q("how-many", 0.45, "2", Task.Count(d, r, duo), 3, 0.33, Bug.SPOT to "0", Bug.SIDE to "1") } } }

    fun longest(p: P, ps: List<P>) = ps.maxOf { it far p }
    fun total(p: P, ps: List<P>) = ps.sumOf { it far p }
    private fun which(rng: Random): Q { val job = Job.entries.random(rng); val hard = rng.nextBoolean(); while (true) { val base = rng.nextDouble(9.0, 20.0); val ps = listOf(P(0.0, 0.0), P(base, 0.0), P(rng.nextDouble(0.05, 0.95) * base, rng.nextDouble(5.0, 20.0))); val as3 = (0..2).map { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }; val most = as3.max(); if (as3.min() < 22 || most > 124 || most in 84.0..97.0) continue
        if (job == Job.LONGEST && hard != most > 90) continue
        val t = Task.Which(job, ps, listOf("corners", "walls", "balance").shuffled(rng)); val c = t.order.map(t::place); val far = 0.06 * (0..2).maxOf { ps[it] far ps[(it + 1) % 3] }; if (c[0] far c[1] < far || c[1] far c[2] < far || c[2] far c[0] < far) continue
        val answer = when (job) { Job.SIREN, Job.TANK, Job.TRAY -> job.id
            Job.LONGEST -> if (most < 90) "corners" else NONE
            Job.TOTAL -> NONE }
        // "None" must be clearly so: the best place lies well away from all three, and saves something real.
        if (answer == NONE) { val best = if (job == Job.TOTAL) leastTotal(ps) else leastLongest(ps); val cost: (P) -> Double = { p -> if (job == Job.TOTAL) total(p, ps) else longest(p, ps) }; if (c.any { it far best < far * 0.6 } || c.any { cost(it) < cost(best) * (if (job == Job.TOTAL) 1.03 else 1.04) }) continue }
        return q("which-job", 0.40 + if (answer == NONE) 0.20 else 0.0, answer, t, 3, 0.25, if (job == Job.TOTAL || job == Job.LONGEST && answer == NONE) Bug.LEAST to "corners" else null, Bug.CENTRE to "balance") } }

    /** The figure's own points, for turning it. */
    fun points(t: Task): List<P> = when (t) { is Task.Nearer -> listOf(t.a, t.d); is Task.Tick -> listOf(t.a, t.d); is Task.Wall -> listOf(P.O, t.you, t.ends.second); is Task.Room -> listOf(P(0, 0), P(t.w, 0), P(t.w, t.h), P(0, t.h)); is Task.Halve -> listOf(P(10, 0), P.O, P.polar(10.0, t.deg.toDouble())); is Task.Three -> t.ps; is Task.Round -> t.ps; is Task.Balance -> t.tri; is Task.Pieces -> t.tri; is Task.Count -> listOf(P(-t.d / 2, 0), P(t.d / 2, 0)); is Task.Which -> t.ps }
}

// ---------------------------------------------------------------- what is said

internal fun both(s: Collection<String>) = s.toList().let { if (it.size < 2) it.joinToString("") else it.dropLast(1).joinToString(", ") + " and " + it.last() }
private fun String.cap() = replaceFirstChar { it.uppercase() }

internal fun asks(q: Q): String = when (val t = q.task) {
    is Task.Nearer -> when (t.duo) { Duo.FIELD -> "Asha and Dev run equally fast. Who reaches the ball 'first'?"; Duo.TOWER -> "Your phone picks the 'nearer' tower. Which one?"; else -> "Open ground, no streets. Which ${t.duo.one.substringBefore(' ')} is 'nearer' to you?" }
    is Task.Tick -> if (t.star != null) "The star is as far from A as from D. Tap 'every' dot that is fair like that." else "Tap 'every' dot that is as far from A as from D."
    is Task.Wall -> "You stand at the post. How far are you from the 'slanting' road?"
    is Task.Room -> "Chalk the line of places equally far from the 'floor' and the 'left wall'."
    is Task.Halve -> "Turn the chalk line. Every place on it must be equally far from 'both walls'."
    is Task.Three -> (if (t.shown) "" else t.ps.zip("ADM".toList()).joinToString(", ", postfix = ". ") { (p, n) -> "$n ${said(p)}" }) + "Which place is equally far from 'all three'?"
    is Task.Round -> "The widest round tank for this yard. How far is its 'middle' from each wall?"
    is Task.Balance -> "Where on this line does the card 'balance'?"
    is Task.Pieces -> "It balances on this edge. Which piece is 'heavier'?"
    is Task.Count -> "Mark 'every' place that is exactly ${t.r} m from both ${t.duo.one} and ${t.duo.two}."
    is Task.Which -> when (t.job) { Job.SIREN -> "Where does one siren reach all three towns at the 'same moment'?"; Job.TANK -> "Where is the middle of the 'widest round' tank between these roads?"; Job.TRAY -> "A card of this shape must lie flat on one 'fingertip'. Where?"
        Job.LONGEST -> "Where does a school make the 'longest' walk as short as can be?"; Job.TOTAL -> "Where does a shop make the three walks 'added up' shortest?" } }

internal fun does(q: Q): String = when (val t = q.task) { is Task.Nearer -> if (t.duo == Duo.FIELD) "Tap a runner, or 'Both at once'." else "Tap one, or 'Both the same'."; is Task.Tick -> "Tap a dot again to take it back."; is Task.Wall -> "Move the string from post to post."; is Task.Room -> "Pull the chalk's end round the far walls."; is Task.Halve -> "Pull the end of the line."
    is Task.Three -> "Move the ${if (t.duo == Duo.FIELD) "ball" else "flag"}. There may be no such place."; is Task.Round -> t.high?.let { "The height on the ${t.sides[t.on]} m wall is $it m." } ?: "The ground is ${t.area} square metres."; is Task.Balance -> "${t.m} cm, to the 'middle' of the far side."; is Task.Pieces -> "Tap a piece, or 'The same'."
    is Task.Count -> "Tap to set flags. There may be 'none'."; is Task.Which -> "Tap P, Q or R to see how it was found." }

internal fun hints(q: Q): List<String> = when (val t = q.task) {
    is Task.Nearer -> listOf("Who gets there first?", "In your mind, lay both ways side by side.")
    is Task.Tick -> listOf("Try one dot: how far to A, how far to D?", "Is there another, far from this one?", "Which dots stand in one row, 'square-on' to AD?")
    is Task.Wall -> listOf("Distance means the 'shortest' way.", "Which post makes the string shortest?")
    is Task.Room -> listOf("Go 1 m out. How far is each wall?", "How high up does the line come out?")
    is Task.Halve -> listOf("From the line, how far is each wall?", "Fold one wall onto the other.")
    is Task.Three -> listOf("Forget M. Where are A and D both happy?", "Now D and M. Where do the two lines cross?")
    is Task.Round -> listOf("Cut the yard into three slices.", "All three slices have the 'same' height.")
    is Task.Balance -> listOf("It is nearer the wide end than the corner.", "Three equal parts. Which mark is it?")
    is Task.Pieces -> listOf("Weight far from the edge pulls harder.", "Cut both pieces into small equal cards.")
    is Task.Count -> listOf("Fair to both: a whole line of places.", "Is half the gap longer or shorter than that?")
    is Task.Which -> when (t.job) { Job.SIREN -> listOf(WHAT, "The sound needs the 'same' way to every town."); Job.TANK -> listOf(WHAT, "The round tank must just touch 'all three' roads."); Job.TRAY -> listOf(WHAT, "A card balances along each 'corner-to-middle' line.")
        Job.LONGEST -> listOf("From each place, which town walks 'furthest'?", "Is one corner wide? Then look at the side facing it."); Job.TOTAL -> listOf("Equal walks need not be 'short' walks.", "Could a step towards one town save more than it costs?") } }
private const val WHAT = "Fair to 'what': corners, walls, or weight?"

/** After the answer: what is so, and what the learner's answer would mean here. */
internal fun after(q: Q, given: String): Pair<String, String> { val right = given == q.answer; val bug = q.bug(given); return when (val t = q.task) {
    is Task.Nearer -> { val x = num(t.ball far t.a, 0); val y = num(t.ball far t.d, 0); val tie = "Each of them is $x m away: 'both' the same."; val not = "${(if (q.answer == "A") t.duo.one else t.duo.two).cap()} is 'nearer': ${if (q.answer == "A") "$x m, not $y" else "$y m, not $x"}."
        if (t.tie) tie to (if (right) "" else "Far from the middle, and still fair.") else not to "" }
    is Task.Tick -> { val must = q.answer.split(" ").toSet(); val had = given.split(" ").filter { it.isNotEmpty() }.toSet(); val more = had - must; val lost = must - had
        (if (more.isNotEmpty()) more.first().let { n -> val p = t.dots["PQRSTU".indexOf(n)]; "$n is ${num(p far t.a, 0)} m from A but ${num(p far t.d, 0)} m from D." } else if (lost.isNotEmpty()) "${both(lost)} ${if (lost.size > 1) "are" else "is"} just as fair." else "Yes: ${both(must)}.") to "All fair places lie on 'one straight line'." }
    is Task.Wall -> (if (right) "Yes, ${q.answer} m. The 'shortest' string meets the road square-on." else "The shortest string is ${q.answer} m, not $given m. It meets the road 'square-on'.") to (if (bug != null) "Yours meets the other road at a 'slant'." else "")
    is Task.Room -> (if (right) "Yes. As far up as along, and 'fair' all the way." else t.pegs.indices.first { t.name(it) == given }.let { t.pegs[it] / 2.0 }.let { "Halfway along your line you are ${num(it.y)} m up, but ${num(it.x)} m from the left wall." }) to (if (right) "" else "The fair line ends '${t.h} m along' the ceiling.")
    is Task.Halve -> (if (right) "Yes: the line that 'halves' the corner." else "The fair line 'halves' the corner: ${q.answer} on each side.") to "Both strings to the walls are 'equal'."
    is Task.Three -> { val c = t.centre; if (c == null) "They stand in 'one row'. No place is fair to all three." to (if (right) "" else "The two fair lines never meet.") else { val r = num(c far t.ps[0]); (if (right) "Yes, ${q.answer}: $r steps from each." else "${q.answer} is fair: $r steps from each of them.") to (if (right) "One ring through all three." else if (bug == Bug.INSIDE) "It lies 'outside' their triangle." else if (given == Make.NONE) "Not in one row, so their fair lines cross." else runs(given, t.ps)) } }
    is Task.Round -> { val e = t.sides.sum(); "Half × $e × 'r' = ${t.area}, so r is '${q.answer}'." to (if (bug == Bug.CENTRE) "A third of the height is for 'balance'." else if (t.high != null) "The ground is half × ${t.sides[t.on]} × ${t.high} = ${t.area}." else "Three slices, all as high as 'r', fill the yard.") }
    is Task.Balance -> (if (right) (if (t.fromCorner) "It holds, 'two thirds' of the way from the corner." else "It holds. A 'third' of the way up from the wide side.") else if (t.fromCorner) "It tips. It balances 'two thirds' of the way from the corner: ${q.answer} cm." else "It tips. The balance point is a 'third' of the way up: ${q.answer} cm from the far side.") to (if (bug != null) "Halfway is too near the thin corner." else "")
    is Task.Pieces -> (if (right) "Yes: 5 small cards against 4." else "Count the small equal cards: 5 in the 'wide' piece, 4 in the other.") to "The 4 lie further out, so they pull as hard."
    is Task.Count -> when (t.truth) { 2 -> "Half the gap is ${num(t.d / 2.0)} m. With ${t.r} m each, they meet on 'both sides'."; 1 -> "${t.r} + ${t.r} = ${t.d}. They only just meet, in the 'middle'."; else -> "${t.r} + ${t.r} is less than ${t.d}. They 'never' meet." } to (if (right) "" else if (bug == Bug.SIDE) "There is a twin on the 'other' side." else if ("elsewhere" in given) given.substringAfter("and ").substringBefore(' ').let { n -> "${if (n == "1") "One flag is" else "$n flags are"} not ${t.r} m from both." } else if (given == "0") (if (t.truth == 1) "So there is 'one' such place." else "So there are 'two' such places.") else "Two of your flags mark the same place.")
    is Task.Which -> when (t.job) { Job.SIREN -> "Equally far from the three 'corners': all hear it together."; Job.TANK -> "Equally far from the three 'walls': the round tank touches them all."; Job.TRAY -> "Where the corner-to-middle lines cross, the 'weight' is balanced."
        Job.LONGEST -> if (q.answer == Make.NONE) "None of them: 'halfway' along the longest side is kinder." else "No corner is wide here, so the place fair to all 'corners' is best."; Job.TOTAL -> "None of them. A place 'S' makes the walks shorter." } to (when (t.job) { Job.LONGEST, Job.TOTAL -> costs(t, given, q.answer); else -> "" }) } }
private fun runs(given: String, ps: List<P>): String { val v = given.trim('(', ')').replace("−", "-").split(", ").mapNotNull { it.toDoubleOrNull() }; if (v.size != 2) return ""; val p = P(v[0], v[1]); return "From $given it is ${both(ps.map { num(it far p) })}." }
internal fun best(t: Task.Which): P = if (t.job == Job.TOTAL) leastTotal(t.ps) else leastLongest(t.ps)
private fun costs(t: Task.Which, given: String, answer: String): String { val cost: (P) -> Double = { if (t.job == Job.TOTAL) Make.total(it, t.ps) else Make.longest(it, t.ps) }; val word = if (t.job == Job.TOTAL) "All three" else "Longest walk"; val low = num(cost(best(t))); val id = if (given == answer || given == Make.NONE) (if (answer == Make.NONE) "corners" else "balance") else given
    return "$word: $low km there, ${num(cost(t.place(id)))} at '${"PQR"[t.order.indexOf(id)]}'." }
