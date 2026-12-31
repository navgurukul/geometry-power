package org.navgurukul.geometry.g05

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Wrong rules, by their permanent ids. */
internal object Bug {
    const val LENGTH = "same-length"; const val TOUCH = "not-touching"; const val LEVEL = "level-only"; const val EQUAL = "all-equal"; const val ADD = "all-add"; const val PROVES = "any-equal-proves"; const val ANYWAY = "works-anyway"
    val ALL = listOf(LENGTH, TOUCH, LEVEL, EQUAL, ADD, PROVES, ANYWAY)
}

/**
 * The four corners where a track crosses the road, named by someone going up the road: ahead or behind, left or right. [kind] 0 corners are as big as the track's
 * reading, kind 1 corners are what is left of 180.
 */
internal enum class Place(val kind: Int, val ahead: Boolean, val left: Boolean) { AL(0, true, true), AR(1, true, false), BL(1, false, true), BR(0, false, false);
    /** Straight through the crossing. */
    val across get() = entries.first { it.ahead != ahead && it.left != left }
    /** Middle of the corner, in degrees anticlockwise from the road's direction, for a track that reads [t]. */
    fun middle(t: Double) = from(t) + by(t) / 2
    /** Where the corner starts and how far round it goes, anticlockwise, from the road's direction. */
    fun from(t: Double) = when (this) { AL -> 0.0; AR -> t - 180; BL -> t; BR -> 180.0 }
    fun by(t: Double) = if (kind == 0) t else 180 - t
}
/** What the corner at [p] says about the whole track: its corner ahead on the left. Two tracks never meet exactly when their readings are equal. */
internal fun reading(p: Place, corner: Int) = if (p.kind == 0) corner else 180 - corner
internal fun corner(p: Place, reading: Int) = if (p.kind == 0) reading else 180 - reading

/** Where two tracks meet: on the [left] of the road or not, how many metres [out] along the first one, and the corner they make there. */
internal class Meeting(val left: Boolean, val out: Double, val deg: Double) { val metres get() = out.roundToInt() }
/** The first track reads [t1], the second, [gap] metres further up the road, reads [t2]. Null when they never meet. */
internal fun meeting(t1: Double, t2: Double, gap: Double = 40.0): Meeting? { val d = t2 - t1; if (abs(d) < 1e-9) return null; return Meeting(d > 0, gap * sin(t2 * RAD) / sin(abs(d) * RAD), abs(d)) }
internal const val RAD = PI / 180
/** A corner of a road that is no trouble to draw or to read, and not close to square. */
internal fun fair(t: Int, least: Int = 25) = t in least..180 - least && abs(t - 90) > 10
private fun anyReading(rng: Random, least: Int = 25): Int { val t = rng.nextInt(least, 80); return if (rng.nextBoolean()) t else 180 - t }
/** 2674 as "2,674 m". */
internal fun metres(m: Double): String { val n = m.roundToInt(); return (if (n < 1000) "$n" else "${n / 1000},${"${n % 1000}".padStart(3, '0')}") + " m" }

// ------------------------------------------------------------------------------------------------ where the lines are

/** What the lines are, in the learner's own world. */
internal enum class Skin(val line: String, val lines: String, val cross: String, /** Metres between two of them, along what crosses them. */ val gap: Double, val lives: Set<Life>) {
    TRACKS("track", "tracks", "road", 40.0, setOf(Life.TRAVEL, Life.NATURE, Life.GAMES)),
    LANES("lane line", "lane lines", "finish tape", 1.22, setOf(Life.SPORT, Life.SCIENCE)),
    ROWS("row", "rows", "water channel", 0.6, setOf(Life.FARM, Life.COOKING)),
    BAYS("bay line", "bay lines", "kerb", 2.5, setOf(Life.SHOP, Life.MONEY)),
    STRIPES("stripe", "stripes", "ruler", 0.03, setOf(Life.ART, Life.MUSIC, Life.PHONE)),
    SHELVES("shelf", "shelves", "ladder", 0.35, setOf(Life.BUILD));
    /** A distance on a drawing in which neighbours are 40 apart, as it would be here. */
    fun away(d: Double): String { val m = d / 40 * gap; return if (m < 1) "${max(1, (m * 100).roundToInt())} cm" else if (m < 10) "${(m * 10).roundToInt() / 10.0} m".replace(".0 ", " ") else metres(m) }
    companion object { fun of(l: Life) = entries.first { l in it.lives } }
}

// ------------------------------------------------------------------------------------------------ the questions

internal sealed class Quest : Problem { abstract val skin: Skin }

/** How two corners at two crossings lie to each other. */
internal enum class Pair2(val step: Int) { CARRIED(0), ALTERNATE(1), COINTERIOR(2), OUTSIDE(3) }
internal fun pairOf(from: Place, to: Place, fromFirst: Boolean): Pair2 { fun inside(p: Place, first: Boolean) = p.ahead == first
    return if (from == to) Pair2.CARRIED else if (inside(from, fromFirst) && inside(to, !fromFirst)) (if (from.left == to.left) Pair2.COINTERIOR else Pair2.ALTERNATE) else Pair2.OUTSIDE }

/** The lines are promised parallel. One corner is known, another is asked for at the other crossing. */
internal data class OtherCorner(val a: Int, val from: Place, val to: Place, val fromFirst: Boolean, val extra: Boolean, override val skin: Skin = Skin.TRACKS) : Quest() {
    val pair = pairOf(from, to, fromFirst); val truth = if (from.kind == to.kind) a else 180 - a
    /** How the whole picture lies. */
    val t get() = reading(from, a)
    override val family = "other-corner"; override val difficulty = 0.10 + 0.08 * pair.step + if (extra) 0.15 else 0.0
    override val answer = "$truth"
    override val bugAnswers = mapOf(Bug.EQUAL to "$a", Bug.ADD to "${180 - a}").filterValues { it != answer }
}
/** Two corners are known. Will the lines ever meet? [long1] and [long2]: how much of each line is drawn. [bearing] is the way the road runs, so that a slant can be blamed. */
internal data class EverMeet(val p1: Place, val c1: Int, val p2: Place, val c2: Int, val long1: Int, val long2: Int, val bearing: Double = 70.0, override val skin: Skin = Skin.TRACKS) : Quest() {
    val t1 = reading(p1, c1); val t2 = reading(p2, c2); val never = t1 == t2
    /** The first corner, carried along to the same place at the other crossing, is this much too wide there (below 0: too narrow). */
    val spare get() = c1 - corner(p1, t2)
    override val family = "ever-meet"; override val difficulty = 0.25 + (if (p1.kind != p2.kind) 0.20 else 0.0) + (if (!alike) 0.15 else 0.0) + if (abs(t1 - t2) in 1..5) 0.20 else 0.0
    private val alike get() = abs(long1 - long2) <= 0.1 * max(long1, long2)
    /** Lies nearly level or nearly upright. */
    private val plain get() = norm(bearing + t1).let { d -> (d % 90).let { min(it, 90 - it) } <= 10 }
    private fun say(never: Boolean) = if (never) NEVER else MEET
    override val answer = say(never)
    override val bugAnswers get() = mapOf(Bug.LENGTH to say(alike), Bug.TOUCH to NEVER, Bug.LEVEL to say(never && plain), Bug.PROVES to say(c1 == c2))
    companion object { const val NEVER = "never"; const val MEET = "meet" }
}
/** How far must the second line be turned so that the two never meet? With [way], also which way round. */
internal data class TurnToFit(val p1: Place, val c1: Int, val p2: Place, val c2: Int, val way: Boolean, override val skin: Skin = Skin.TRACKS) : Quest() {
    val t1 = reading(p1, c1); val t2 = reading(p2, c2)
    /** Degrees anticlockwise. */
    val turn = t1 - t2
    override val family = "turn-to-fit"; override val difficulty = 0.35 + (if (p1.kind != p2.kind) 0.20 else 0.0) + if (way) 0.10 else 0.0
    fun say(by: Int) = "${abs(by)}" + if (way) (if (by > 0) " left" else " right") else ""
    override val answer = say(turn)
    override val bugAnswers: Map<String, String> = run { val s = if (p2.kind == 0) 1 else -1 // turning anticlockwise makes a kind 0 corner grow
        val to = if (p1.kind != p2.kind) Bug.PROVES to s * (c1 - c2) else Bug.ADD to s * (180 - c1 - c2)
        listOf(to).filter { it.second != 0 }.associate { it.first to say(it.second) }.filterValues { it != answer } }
}
/** One corner is known. Is another one settled by it? Only with the promise, or at the same crossing. [t2] is how the second line really lies. */
internal data class EnoughToKnow(val a: Int, val from: Place, val to: Place, val marks: Boolean, val same: Boolean, val t2: Int, override val skin: Skin = Skin.TRACKS) : Quest() {
    val known = marks || same; val worked = if (from.kind == to.kind) a else 180 - a
    override val family = "enough-to-know"; override val difficulty = 0.45 + (if (!marks) 0.15 else 0.0) + if (!same) 0.15 else 0.0
    override val answer = if (known) "$worked" else CANT
    override val bugAnswers = (if (!known) mapOf(Bug.ANYWAY to "$worked") else mapOf(Bug.EQUAL to "$a", Bug.ADD to "${180 - a}")).filterValues { it != answer }
    companion object { const val CANT = "can't tell" }
}
/** A path bends between two parallel lines and makes [p] with one and [q] with the other, both opening the same way. */
internal data class Bend(val p: Int, val q: Int, val lineGiven: Boolean, val findQ: Boolean, override val skin: Skin = Skin.TRACKS) : Quest() {
    val bend = p + q; val truth = if (findQ) q else bend
    override val family = "bend"; override val difficulty = 0.55 + (if (!lineGiven) 0.15 else 0.0) + if (findQ) 0.15 else 0.0
    override val answer = "$truth"
    override val bugAnswers = (if (findQ) mapOf(Bug.EQUAL to p, Bug.ADD to 180 - p - bend) else mapOf(Bug.EQUAL to max(p, q), Bug.ADD to 180 - p - q)).filter { it.value > 0 && abs(it.value - truth) >= 5 }.mapValues { "${it.value}" }
}
/** Which tracks can all send carts and never have two meet? [notes]: only small notes of the corners, no picture of the land. */
internal data class WhichFleet(val board: Board, val notes: Boolean, override val skin: Skin = Skin.TRACKS) : Quest() {
    override val family = "which-fleet"; override val difficulty = (0.30 + 0.10 * (board.tracks.size - 3) + (if (board.close) 0.15 else 0.0) + if (notes) 0.15 else 0.0).coerceAtMost(1.0)
    override val answer = board.fleets.first().sorted().joinToString("")
    override val bugAnswers = board.sameNumbers()?.let { mapOf(Bug.PROVES to it) }?.filterValues { it != answer } ?: emptyMap()
}

/** Makes fresh questions. */
internal object Make {
    private class Plan(val difficulty: Double, val make: (Random, Skin) -> Quest)
    private fun spot(rng: Random, kind: Int? = null) = Place.entries.filter { kind == null || it.kind == kind }.random(rng)

    fun other(rng: Random, pair: Pair2, extra: Boolean, skin: Skin = Skin.TRACKS): OtherCorner { val first = rng.nextBoolean(); val all = Place.entries.flatMap { a -> Place.entries.map { a to it } }
        // "Outside" keeps to pairs that both lie outside the two lines: one in and one out has no name and needs none.
        val (from, to) = all.filter { (a, b) -> pairOf(a, b, first) == pair && (pair != Pair2.OUTSIDE || a.ahead != first && b.ahead == first) }.random(rng)
        return OtherCorner(corner(from, anyReading(rng)), from, to, first, extra, skin) }
    fun ever(rng: Random, differ: Boolean, uneven: Boolean, near: Boolean, never: Boolean, skin: Skin = Skin.TRACKS): EverMeet { val a = spot(rng); val b = spot(rng, if (differ) 1 - a.kind else a.kind); var t = 64; var u = if (never) 64 else if (near) 60 else 40
        for (i in 0 until 60) { val x = anyReading(rng); val y = if (never) x else x + (if (rng.nextBoolean()) 1 else -1) * (if (near) rng.nextInt(2, 6) else rng.nextInt(8, 41)); if (fair(y)) { t = x; u = y; break } }
        val (l, m) = if (!uneven) 88 to 88 else if (rng.nextBoolean()) 56 to 104 else 104 to 56
        return EverMeet(a, corner(a, t), b, corner(b, u), l, m, skin = skin) }
    fun turn(rng: Random, differ: Boolean, way: Boolean, skin: Skin = Skin.TRACKS): TurnToFit { val a = spot(rng); val b = spot(rng, if (differ) 1 - a.kind else a.kind); var t = 64; var u = 58
        for (i in 0 until 60) { val x = anyReading(rng); val y = x + (if (rng.nextBoolean()) 1 else -1) * rng.nextInt(3, 26); if (fair(y)) { t = x; u = y; break } }
        return TurnToFit(a, corner(a, t), b, corner(b, u), way, skin) }
    fun enough(rng: Random, marks: Boolean, same: Boolean, skin: Skin = Skin.TRACKS): EnoughToKnow { val a = spot(rng); val b = Place.entries.filter { !same || it != a }.random(rng); var t = 64; var u = 58
        for (i in 0 until 60) { val x = anyReading(rng); val y = if (marks) x else x + (if (rng.nextBoolean()) 1 else -1) * rng.nextInt(4, 13); if (fair(y)) { t = x; u = y; break } }
        if (marks) u = t
        return EnoughToKnow(corner(a, t), a, b, marks, same, u, skin) }
    fun bend(rng: Random, lineGiven: Boolean, findQ: Boolean, skin: Skin = Skin.TRACKS): Bend { var p = 35; var q = 40
        for (i in 0 until 80) { val x = rng.nextInt(20, 76); val y = rng.nextInt(20, 76); if (abs(x - y) >= 5 && x + y <= 140 && abs(x + y - 90) > 4) { p = x; q = y; break } }
        return Bend(p, q, lineGiven, findQ, skin) }
    fun fleet(rng: Random, n: Int, close: Boolean, notes: Boolean, skin: Skin = Skin.TRACKS) = WhichFleet(if (notes) Boards.asked(rng, n, close) else readable(1f) { Boards.asked(rng, n, close) to 90.0 }.first, notes, skin)

    private val plans: List<Plan> = buildList { val yes = listOf(false, true)
        for (p in Pair2.entries) for (e in yes) add(Plan(0.10 + 0.08 * p.step + if (e) 0.15 else 0.0) { r, s -> other(r, p, e, s) })
        for (d in yes) for (u in yes) for (n in yes) add(Plan(0.25 + (if (d) 0.2 else 0.0) + (if (u) 0.15 else 0.0) + if (n) 0.1 else 0.0) { r, s -> ever(r, d, u, n, r.nextBoolean(), s) })
        for (d in yes) for (w in yes) add(Plan(0.35 + (if (d) 0.2 else 0.0) + if (w) 0.1 else 0.0) { r, s -> turn(r, d, w, s) })
        for (m in yes) for (o in yes) add(Plan(0.45 + (if (!m) 0.15 else 0.0) + if (!o) 0.15 else 0.0) { r, s -> enough(r, m, o, s) })
        for (l in yes) for (q in yes) add(Plan(0.55 + (if (!l) 0.15 else 0.0) + if (q) 0.15 else 0.0) { r, s -> bend(r, l, q, s) })
        for (n in 3..6) for (c in yes) for (w in yes) add(Plan(0.30 + 0.1 * (n - 3) + (if (c) 0.15 else 0.0) + if (w) 0.15 else 0.0) { r, _ -> fleet(r, n, c, w) }) }
    fun near(rng: Random, difficulty: Double, world: World): Quest { val skin = Skin.of(world.pick(rng, Life.entries)); val ws = plans.map { exp(-((it.difficulty - difficulty) / 0.07).let { d -> d * d }) + 1e-9 }
        var x = rng.nextDouble() * ws.sum(); for (i in plans.indices) { x -= ws[i]; if (x <= 0) return plans[i].make(rng, skin) }
        return plans.last().make(rng, skin) }
}

// ------------------------------------------------------------------------------------------------ the game

/** One track of a board: [t] is its reading on the first road, [lamp] the one corner that is lit, [s] metres up the road. [second]: seen only on the second road. */
internal data class Track(val name: String, val s: Double, val t: Int, val lamp: Place, val second: Boolean = false, /** On the second road too, for the one track that crosses both in the clear. */ val lamp2: Place? = null) { val shown get() = corner(lamp, t) }
/** Two carts that would meet: on which tracks, at which place, and how wide a corner the tracks make there. */
internal class Clash(val a: Track, val b: Track, val at: P, val out: Double, val left: Boolean, val deg: Int)
internal enum class Sent { MOST, FEWER, CLASH, NOBODY, WIDER }

/**
 * Tracks over a road, each with one lit corner. [plus] is what a second road adds to every reading, or null. In level 5 no lamp is lit at first; in level 6 one spare track may be turned.
 * The first road runs straight up from (0, 0).
 */
internal data class Board(val tracks: List<Track>, val level: Int, val plus: Int? = null) {
    fun by(name: Char) = tracks.first { it.name[0] == name }
    /** The number at a lamp: a track seen on the second road shows what it makes there. */
    fun shown(k: Track) = corner(k.lamp, onItsRoad(k))
    fun onItsRoad(k: Track) = k.t + if (k.second) plus ?: 0 else 0
    fun shown2(k: Track) = corner(k.lamp2!!, k.t + plus!!)
    /** Where the track crosses the road it is seen on. */
    fun foot(k: Track) = if (k.second) second + P.polar(k.s, 90.0 - plus!!) else P(0.0, k.s)
    /** Where track A crosses the second road, [ROADS] metres to the right along A. */
    val second get() = P.polar(ROADS, 90.0 + tracks[0].t + 180)
    /** The biggest groups with no two that meet. Tracks that never meet all lie one way, so a group is everyone with the same reading. */
    val fleets: List<Set<Char>> get() = groups(emptyMap()).let { g -> val most = g.maxOf { it.size }; g.filter { it.size == most } }
    private fun lie(k: Track, turned: Map<Char, Int>) = k.t + (turned[k.name[0]] ?: 0)
    private fun groups(turned: Map<Char, Int>) = tracks.groupBy { lie(it, turned) }.values.map { g -> g.map { it.name[0] }.toSet() }
    /** The nearest place where two carts of [sent] would meet. */
    fun clash(sent: Set<Char>, turned: Map<Char, Int> = emptyMap()): Clash? { val ks = tracks.filter { it.name[0] in sent }; var best: Clash? = null
        for (i in ks.indices) for (j in i + 1 until ks.size) { val a = ks[i]; val b = ks[j]; val x = lie(a, turned); val y = lie(b, turned); if (x == y) continue
            val p = foot(a); val q = foot(b); val m = meet(p, p + P.polar(1.0, 90.0 + x), q, q + P.polar(1.0, 90.0 + y)) ?: continue; val d = abs(x - y)
            val c = Clash(a, b, m, p far m, m.x < p.x, min(d, 180 - d)); if (best == null || c.out < best.out) best = c }
        return best }
    /** What a launch of [sent] comes to. */
    fun judge(sent: Set<Char>, turned: Map<Char, Int> = emptyMap()): Sent { if (sent.size < 2) return Sent.NOBODY; if (clash(sent, turned) != null) return Sent.CLASH
        if (level == 6) { val goal = turnGoal!!; return if (sent.size < goal.second.size + 1) Sent.FEWER else if (turned.entries.any { it.value != 0 && (it.key != goal.first.first || abs(it.value) > abs(goal.first.second)) }) Sent.WIDER else Sent.MOST }
        return if (sent.size == groups(turned).maxOf { it.size }) Sent.MOST else Sent.FEWER }
    /** Level 6: which track joins the fleet with the smallest turn, by how much (anticlockwise), and the fleet it joins. */
    val turnGoal: Pair<Pair<Char, Int>, Set<Char>>? get() { if (level != 6) return null; val f = fleets.first(); val t = by(f.first()).t; val k = tracks.filter { it.name[0] !in f }.minBy { abs(t - it.t) }; return (k.name[0] to t - k.t) to f }
    /** Some track lies only a few degrees off the fleet: too little for the eye. */
    val close: Boolean get() { val t = by(fleets.first().first()).t; return tracks.any { abs(it.t - t) in 1..5 } }
    /** Whom somebody would send who only matches equal numbers; null when that gives no single group. */
    fun sameNumbers(): String? { val g = tracks.groupBy { shown(it) }.values.sortedByDescending { it.size }; return if (g[0].size < 2 || g.size > 1 && g[1].size == g[0].size) null else g[0].map { it.name }.sorted().joinToString("") }
}

internal const val ROADS = 66.0
internal object Boards {
    const val MOST = 7
    /** From the brief: A, B and D go; the three 64s would clash; E misses by 3°. */
    val CHECKED = Board(listOf(Track("A", 0.0, 64, Place.AL), Track("B", 40.0, 64, Place.AR), Track("C", 80.0, 116, Place.AR), Track("D", 120.0, 64, Place.BR), Track("E", 160.0, 61, Place.BL)), 3)
    private fun lie(rng: Random): Int { val t = rng.nextInt(50, 78); return if (rng.nextBoolean()) t else 180 - t }
    private fun off(rng: Random, r: IntRange) = r.random(rng) * if (rng.nextBoolean()) 1 else -1
    private fun build(rng: Random, ts: List<Int>, level: Int, lamp: (Int) -> Place = { Place.entries.random(rng) }) = Board(ts.shuffled(rng).mapIndexed { i, t -> Track("${'A' + i}", 40.0 * i, t, lamp(i)) }, level)
    private fun ok(ts: List<Int>) = ts.all { it in 46..134 && abs(it - 90) > 8 }
    /** Matching equal numbers must not do: the fleet shows two numbers, and an outsider shows one of them. */
    private fun knotty(b: Board): Boolean { val f = b.fleets; if (f.size != 1) return false; val inside = b.tracks.filter { it.name[0] in f[0] }.map { b.shown(it) }.toSet(); val out = b.tracks.filter { it.name[0] !in f[0] }.map { b.shown(it) }; return inside.size == 2 && out.any { it in inside } }
    private inline fun search(spare: Board, make: () -> Board?, ok: (Board) -> Boolean): Board { repeat(200) { make()?.let { if (ok(it)) return it } }; return spare }

    fun make(level: Int, rng: Random): Board = when (level) {
        1 -> { val p = Place.entries.random(rng); search(Board(listOf(Track("A", 0.0, 64, p), Track("B", 40.0, 64, p), Track("C", 80.0, 78, p)), 1), { val t = lie(rng); listOf(t, t, t + off(rng, 10..25)).takeIf(::ok)?.let { build(rng, it, 1) { p } } }) { true } }
        2 -> search(Board(listOf(Track("A", 0.0, 64, Place.AL), Track("B", 40.0, 64, Place.AR), Track("C", 80.0, 116, Place.AR), Track("D", 120.0, 64, Place.BR)), 2), { val t = lie(rng); listOf(t, t, if (rng.nextBoolean()) t else t + off(rng, 10..25), if (rng.nextBoolean()) 180 - t else t + off(rng, 10..25)).takeIf(::ok)?.let { build(rng, it, 2) } }) { b -> b.fleets.size == 1 && b.tracks.filter { it.name[0] in b.fleets[0] }.map { it.shown }.toSet().size == 2 }
        3 -> search(CHECKED, { val t = lie(rng); listOf(t, t, t, 180 - t, t + off(rng, 2..4)).takeIf(::ok)?.let { build(rng, it, 3) } }, ::knotty)
        4 -> search(Board(CHECKED.tracks + Track("F", 200.0, 61, Place.AL), 4), { val t = lie(rng); val o = t + off(rng, 5..14); listOf(t, t, t, o, o, if (rng.nextBoolean()) 180 - t else t + off(rng, 2..4)).takeIf(::ok)?.let { build(rng, it, 4) } }) { b -> b.fleets.size == 1 && b.fleets[0].size == 3 && knotty(b) }
        5 -> search(Board(CHECKED.tracks.take(4), 5), { val t = lie(rng); listOf(t, t, if (rng.nextBoolean()) t else t + off(rng, 3..6), t + off(rng, 3..9)).takeIf(::ok)?.let { build(rng, it, 5) } }) { it.fleets.size == 1 }
        6 -> search(Board(CHECKED.tracks, 6), { val t = lie(rng); listOf(t, t, t, t + off(rng, 2..6), t + off(rng, 9..16)).takeIf(::ok)?.let { build(rng, it, 6) } }) { b -> b.fleets.size == 1 && b.tracks.map { it.t }.toSet().size == 3 && b.tracks.filter { it.name[0] in b.fleets[0] }.map { it.shown }.toSet().size == 2 }
        else -> search(Board(listOf(Track("A", 0.0, 64, Place.AL, lamp2 = Place.AL), Track("B", 40.0, 64, Place.AR), Track("C", 44.0, 64, Place.AR, true), Track("D", 88.0, 61, Place.AL, true)), 7, 30), { two(rng) }) { b -> b.fleets.size == 1 && 'A' in b.fleets[0] && b.tracks.any { it.second && it.name[0] in b.fleets[0] } && b.fleets[0].size < b.tracks.size }
    }
    /** A crosses both roads. B is seen on the first, C and D on the second, which leans away to the right and so adds to every reading. */
    private fun two(rng: Random): Board? { val t = lie(rng); val plus = rng.nextInt(22, 37); val s = List(3) { rng.nextInt(3) }.map { if (it > 0) t else t + off(rng, 3..12) }
        if (!ok(s + t) || (listOf(t, s[1], s[2]).any { it + plus !in 30..150 || abs(it + plus - 90) <= 8 })) return null
        fun p() = Place.entries.random(rng)
        return Board(listOf(Track("A", 0.0, t, p(), lamp2 = p()), Track("B", 40.0, s[0], p()), Track("C", 44.0, s[1], p(), true), Track("D", 88.0, s[2], p(), true)), 7, plus) }
    /** A board to ask about, with [n] tracks and, when [close], one that is only 2 to 4° off. */
    fun asked(rng: Random, n: Int, close: Boolean): Board { val spare = (if (close) CHECKED.tracks.filter { it.name in "ABE" } + CHECKED.tracks[2] + CHECKED.tracks[3] + Track("F", 200.0, 78, Place.BL) else listOf(CHECKED.tracks[0], CHECKED.tracks[1], CHECKED.tracks[2], Track("D", 0.0, 78, Place.BL), Track("E", 0.0, 104, Place.BR), Track("F", 0.0, 52, Place.AL))).take(n).mapIndexed { i, k -> k.copy(name = "${'A' + i}", s = 40.0 * i) }
        return search(Board(spare, 3), { val t = lie(rng); val f = if (n < 5) 2 else 3; val ts = ArrayList<Int>().apply { repeat(f) { add(t) } }
            while (ts.size < n) ts += if (ts.size == f && close) t + off(rng, 2..4) else if (ts.size == n - 1 && n > 3) 180 - t else t + off(rng, 10..25)
            ts.takeIf(::ok)?.let { build(rng, it, 3) } }) { b -> b.fleets.size == 1 && b.close == close && b.tracks.filter { it.name[0] in b.fleets[0] }.map { it.shown }.toSet().size == 2 } }
}

// ------------------------------------------------------------------------------------------------ a path that bends between two parallel lines

/** Corners along a zigzag from one parallel line to the other. Those that open one way add up to as much as those that open the other way. */
internal class Zigzag(val corners: List<Int>) { val fits get() = corners.filterIndexed { i, _ -> i % 2 == 0 }.sum() == corners.filterIndexed { i, _ -> i % 2 == 1 }.sum()
    /** Directions of the legs, anticlockwise from the lines' own direction, as the path goes from the first line to the last. */
    val legs: List<Double> get() { val out = ArrayList<Double>(); var d = corners[0].toDouble(); out += d; for (i in 1 until corners.size - 1) { d = if (i % 2 == 1) d + 180 - corners[i] else d - 180 + corners[i]; out += d }; return out }
    companion object { fun two(rng: Random): Zigzag { for (i in 0 until 200) { val p = rng.nextInt(20, 50); val x = rng.nextInt(20, 50); val y = rng.nextInt(20, 50); if (p != x && x != y && p != y && listOf(p + x, x + y).all { it in 45..95 && abs(it - 90) > 4 }) return Zigzag(listOf(p, p + x, x + y, y)) }; return Zigzag(listOf(30, 70, 65, 25)) } }
}

// ------------------------------------------------------------------------------------------------ proof tasks

/** Two lines run off a torn page, with slopes [low] and [high] degrees up to the right. Any line drawn across gives two corners that settle it. */
internal class Torn(val low: Int, val high: Int) { val never = low == high
    /** The lower one is steeper: they come together on the right. */
    val right = low > high
    val answer = if (never) EverMeet.NEVER else if (right) "right" else "left"
    /** The corners a line in direction [deg] (0..180, going up) makes with the two: ahead and to the left. */
    fun reads(deg: Double) = norm(low + 180 - deg) to norm(high + 180 - deg)
    companion object { fun make(rng: Random): Torn { val a = rng.nextInt(9, 25) * if (rng.nextInt(3) == 0) -1 else 1; val d = listOf(0, 3, -3, 4, -4).random(rng); return Torn(a, a + d) } }
}
/** A road turns at a corner of [c] degrees on its [left]. A second bend sets it right again, or sends it back the way it came. */
internal class TwoBends(val c: Int, val left: Boolean) {
    private fun after(h: Double, c: Int, left: Boolean) = if (left) h + 180 - c else h - 180 + c
    /** Which way the road runs, against how it ran at the start, after a second corner. 0 is just as before, 180 straight back. */
    fun ends(c2: Int, left2: Boolean) = norm(after(after(0.0, c, left), c2, left2))
    val same = c to !left; val back = 180 - c to left
    companion object { fun make(rng: Random) = TwoBends(listOf(115, 120, 125, 130, 140, 145, 150).random(rng), rng.nextBoolean()) }
}
/** A ladder across three shelves, two of them under a cloth. The first is level; one of the others leans by [off] degrees (above 0: its left end is up). */
internal class Leaning(val level: Int, val off: Int, val third: Boolean, val at2: Place, val at3: Place) {
    private val t2 = if (third) level else level - off; private val t3 = if (third) level - off else level
    val c2 = corner(at2, t2); val c3 = corner(at3, t3); val shelf = if (third) 3 else 2; val rolls = if (off > 0) "right" else "left"; val answer = "$shelf $rolls"
    /** Who takes all corners to be alike, wherever they sit: the shelf with another number leans, and its corner is read as if it sat in the first one's place. */
    val byNumbers: String? = (if (c2 == level && c3 != level) 3 to c3 else if (c3 == level && c2 != level) 2 to c2 else null)?.let { (k, c) -> "$k ${if (c < level) "right" else "left"}" }
    /** What the corner at the leaning shelf would be if that shelf were level. */
    val needs = corner(if (third) at3 else at2, level); val has = if (third) c3 else c2
    companion object { fun make(rng: Random) = Leaning(rng.nextInt(102, 116).let { if (rng.nextBoolean()) it else 180 - it }, rng.nextInt(2, 5) * if (rng.nextBoolean()) 1 else -1, rng.nextBoolean(), listOf(Place.BR, Place.AR, Place.BL).random(rng), listOf(Place.AR, Place.BL, Place.BR).random(rng)) }
}
/** How a corner is said on a ladder that stands against a shelf. */
internal fun Place.onLadder() = (if (ahead) "above it, " else "below it, ") + (if (left) "left" else "right") + " of the ladder"
/** A question asked in Prove, reported as the nearest of the families. */
internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem
