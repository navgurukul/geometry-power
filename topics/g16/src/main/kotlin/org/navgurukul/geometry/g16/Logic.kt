package org.navgurukul.geometry.g16

import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// Moves done one after another: the wrong rules, the questions and how each wrong rule would answer them. No screens here.

internal object Bug {
    const val ORDER = "order-free"; const val FLIPS = "flips-stay-flip"; const val GAP = "gap-once"; const val UNDO = "undo-same-order"
    const val CANCEL = "turns-cancel"; const val OWN = "own-right"; const val CORNER = "one-corner-enough"
    val ALL = listOf(ORDER, FLIPS, GAP, UNDO, CANCEL, OWN, CORNER)
}

/** 3, 1.5, −2. */
internal fun num(v: Double): String { val r = Math.round(v * 10) / 10.0; val a = abs(r); return (if (r < 0) "−" else "") + if (a == Math.floor(a)) "${a.toInt()}" else "$a" }
internal fun say(p: P) = "(${num(p.x)}, ${num(p.y)})"
/** Any turn as −179 to 180. */
internal fun short(deg: Double) = norm(deg).let { if (it > 180 + 1e-9) it - 360 else it }
internal tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) abs(a) else gcd(b, a % b)
internal fun List<Move>.total() = fold(Move.STAY) { a, b -> a then b }
private fun whole(p: P) = P(Math.round(p.x * 2) / 2.0, Math.round(p.y * 2) / 2.0)
private val P.fits get() = abs(x) <= 6.01 && abs(y) <= 6.01
/** Leaves out what a wrong rule says when it happens to be true. */
private fun traps(answer: String, vararg said: Pair<String, String?>): Map<String, String> = said.filter { it.second != null && it.second != answer }.associate { it.first to it.second!! }

// ------------------------------------------------------------------------------------------------ one move, said in words

/** The one form in which a single move is written, for truths, wrong rules and what a learner builds. A spin is told by its turn; where its centre lies is not asked. */
internal fun one(m: Move): String = when (m.way) { Move.Way.FLIP -> "flip"; Move.Way.GLIDE -> "flip and slide"; else -> m.name() }
/** The same with its little word, quoted for [org.navgurukul.geometry.kit.Say]: a 'half turn', but 'slide 4 left'. */
internal fun aMove(name: String) = (if (listOf("flip", "half", "quarter", "three").any { name.startsWith(it) }) "a " else "") + "'$name'"
internal val HANDS = listOf("right hand", "left hand")
internal fun hand(over: Boolean) = HANDS[if (over) 1 else 0]

// ------------------------------------------------------------------------------------------------ ribbons in a row, ribbons through a peg

/** Where a chain of mirror copies stands. In a row, ribbons stand at places along a line; round a peg, they lie in directions. Each copy is made from the one before. */
internal object Chain {
    fun next(row: Boolean, line: Double, from: Double) = if (row) 2 * line - from else norm(2 * line - from)
    fun all(row: Boolean, lines: List<Double>, from: Double) = lines.runningFold(from) { at, l -> next(row, l, at) }
    fun last(row: Boolean, lines: List<Double>, from: Double) = all(row, lines, from).last()
}

// ------------------------------------------------------------------------------------------------ cards for walkers on a field: the gate is at +x, the tree at +y

internal enum class How { SLIDE, TURN, FLIP }
internal class Card(val how: How, val move: Move, val text: String, val pole: P? = null, val anti: Double = 0.0, val by: P = P.O, val level: Boolean = false) { override fun toString() = text }
internal object Deck {
    /** The second pole. */ val FAR = P(4, 0)
    fun slide(dx: Int, dy: Int): Card { val n = abs(dx + dy); val where = if (dx != 0) (if (dx > 0) "towards the gate" else "away from the gate") else if (dy > 0) "towards the tree" else "away from the tree"
        return Card(How.SLIDE, Move.slide(dx, dy), "$n ${if (n == 1) "step" else "steps"} $where", by = P(dx, dy)) }
    /** [name] tells two poles apart: "plain", "striped". */
    fun turn(anti: Int, pole: P = P.O, name: String = ""): Card { val much = when (abs(anti)) { 90 -> "quarter turn"; 180 -> "half turn"; else -> "${abs(anti)}° turn" }; val way = if (abs(anti) == 180) "" else if (anti > 0) " left" else " right"
        return Card(How.TURN, Move.spin(pole, anti.toDouble()), "a $much$way round the ${if (name.isEmpty()) "pole" else "$name pole"}", pole = pole, anti = anti.toDouble()) }
    /** The chalk line runs towards the gate when [level], else towards the tree. */
    fun flip(level: Boolean) = Card(How.FLIP, if (level) Move.flip(P.O, P(1, 0)) else Move.flip(P.O, P(0, 1)), "flip over the chalk line", level = level)
    fun walk(cards: List<Card>, from: P) = cards.runningFold(from) { p, c -> whole(c.move.apply(p)) }
    fun end(cards: List<Card>, from: P) = walk(cards, from).last()
    /** After a turn, a slide turns too: the walker takes "towards the gate" as "the way I would face now". */
    fun ownRight(cards: List<Card>, from: P): P { var t = 0.0; var p = from; for (c in cards) { p = if (c.how == How.SLIDE) p + spin(c.by, P.O, t) else c.move.apply(p); t += c.anti }; return whole(p) }
    /** True when the order makes no difference, wherever the walkers start. */
    fun swaps(a: Card, b: Card) = (a.move then b.move).same(b.move then a.move)
}

// ------------------------------------------------------------------------------------------------ the photo and its log

/** What a photo app can do to a photo. [move] turns the picture about its middle. */
internal enum class Act(val says: String, val move: Move) {
    FLIP("Flip sideways", Move.flip(P.O, P(0, 1))), RIGHT("Turn right", Move.spin(P.O, -90.0)), LEFT("Turn left", Move.spin(P.O, 90.0)), HALF("Half turn", Move.spin(P.O, 180.0));
    val undo get() = when (this) { RIGHT -> LEFT; LEFT -> RIGHT; else -> this }
    companion object {
        fun after(done: List<Act>) = done.map { it.move }.total()
        fun mends(done: List<Act>, back: List<Act>) = after(done + back).same(Move.STAY)
        /** The fewest taps on [tools] that bring a photo in this state home, or null when more than five are needed. */
        fun fewest(state: Move, tools: List<Act>): List<Act>? { var front = listOf(emptyList<Act>()); repeat(6) { front.firstOrNull { (state then after(it)).same(Move.STAY) }?.let { return it }; front = front.flatMap { f -> tools.map { f + it } } }; return null }
    }
}
internal fun List<Act>.says() = joinToString(", then ") { it.says }

// ------------------------------------------------------------------------------------------------ the questions

internal sealed interface Quest : Problem { /** How deep the question goes, 1 to 4. */ val stage: Int }
/** True when a learner's answer to this could show that they hold [bug]. */
internal fun Problem.shows(bug: String) = bugAnswers[bug] != null

/** A question asked in the middle of an activity, so that its answer can be reported in the same way. */
internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

/** Where does the last dancer stand, and in which hand is her scarf? */
internal class LastSpot(val row: Boolean, val lines: List<Double>, val from: Double, val middle: Boolean, tilted: Double) : Quest {
    override val family = "last-spot"; override val stage = 2; val all = Chain.all(row, lines, from); val over = lines.size % 2 == 1
    override val difficulty = 0.15 + (if (row) 0.0 else 0.10) + (if (lines.size > 2) 0.20 else 0.0) + (if (middle) 0.0 else 0.15) + 0.15 * tilted
    override val answer = write(all.last(), over)
    override val bugAnswers = traps(answer, Bug.ORDER to write(Chain.last(row, lines.reversed(), from), over), Bug.FLIPS to write(all.last(), true),
        Bug.GAP to if (lines.size == 2) write((from + lines[1] - lines[0]).let { if (row) it else norm(it) }, false) else null)
    /** How far she must be turned in the mind. */ val turned get() = if (row) 0.0 else abs(short(all.last() - from))
    fun write(at: Double, over: Boolean) = "${num(at)}${if (row) "" else "°"}, ${hand(over)}"
}

/** Two moves, one after the other: which single move does the same? Lines and poles sit on squared ground. */
internal class OneForTwo(val how: Kind, val first: Step, val second: Step, val shown: Boolean, val much: Double) : Quest {
    enum class Kind { SIDE, CROSS, POLE, POLES }
    /** [text] says it in words; [line] or [pole] is what to draw. */
    class Step(val move: Move, val text: String, val line: Pair<P, P>? = null, val pole: P? = null)
    override val family = "one-for-two"; override val stage = if (shown) 2 else 3; val truth = first.move then second.move
    override val difficulty = 0.35 + (if (how == Kind.CROSS || how == Kind.POLE) 0.10 else 0.0) + (if (how == Kind.POLES) 0.15 else 0.0) + if (shown) 0.0 else 0.20
    override val answer = one(truth)
    override val bugAnswers = traps(answer, Bug.GAP to when (how) { Kind.SIDE -> one(Move.slide(truth.step / 2.0)); Kind.CROSS -> one(Move.spin(P.O, much)); else -> null },
        Bug.FLIPS to if (first.move.over) "flip" else null, Bug.CANCEL to if (how == Kind.POLES) one(Move.STAY) else null)
}

/** Two cards: does the order matter? */
internal class Either(val a: Card, val b: Card, val from: P, val shown: Boolean) : Quest {
    override val family = "same-either-way"; override val stage = 2; val same = Deck.swaps(a, b); val poles = listOfNotNull(a.pole, b.pole).toSet().size > 1
    override val difficulty = 0.25 + (if (a.how == How.FLIP || b.how == How.FLIP) 0.15 else 0.0) + (if (poles) 0.15 else 0.0) + if (shown) 0.0 else 0.15
    override val answer = if (same) MEET else PART; override val bugAnswers = traps(answer, Bug.ORDER to MEET)
    companion object { const val MEET = "they meet"; const val PART = "they part" }
}

/** Follow two or three cards and stand where they lead. */
internal class AfterList(val cards: List<Card>, val from: P, val grid: Boolean) : Quest {
    override val family = "after-list"; override val stage = if (cards.size > 2) 2 else 1; val end = Deck.end(cards, from); val poles = cards.mapNotNull { it.pole }.toSet().size > 1
    private val turns = cards.withIndex().any { (i, c) -> c.how == How.SLIDE && cards.take(i).any { it.how == How.TURN } }
    override val difficulty = 0.15 + (if (cards.size > 2) 0.15 else 0.0) + (if (turns) 0.15 else 0.0) + (if (cards.any { it.how == How.FLIP }) 0.15 else 0.0) + if (grid) 0.0 else 0.10
    override val answer = say(end)
    override val bugAnswers = traps(answer, Bug.OWN to Deck.ownRight(cards, from).takeIf { it.fits }?.let(::say), Bug.ORDER to Deck.end(cards.reversed(), from).takeIf { it.fits }?.let(::say)).let { m -> if (m[Bug.OWN] == m[Bug.ORDER]) m - Bug.ORDER else m }
}

/** Undo a list. Any order that really brings the photo home is right. */
internal class TakeBack(val done: List<Act>, val shown: Boolean) : Quest {
    override val family = "take-back"; override val stage = 2; val back = done.map { it.undo }
    override val difficulty = 0.30 + (if (done.size > 2) 0.20 else 0.0) + (if (Act.FLIP in done) 0.15 else 0.0) + if (shown) 0.0 else 0.10
    override val answer = back.reversed().says(); override val bugAnswers = traps(answer, Bug.UNDO to back.says().takeIf { !Act.mends(done, back) })
}

/** Three letters on a shape: A, B, C. [to] is where they went. */
internal class FewestFlips(val shape: List<P>, val move: Move, tilted: Double) : Quest {
    override val family = "fewest-flips"; override val stage = 3; val to = move.apply(shape); val count = flips(move)
    override val difficulty = 0.30 + (if (abs(move.turn) > 1) 0.10 else 0.0) + (if (move.way == Move.Way.GLIDE) 0.20 else 0.0) + 0.15 * tilted
    override val answer = "$count"; override val bugAnswers = traps(answer, Bug.FLIPS to "1")
    companion object { fun flips(m: Move) = when (m.way) { Move.Way.STAY -> 0; Move.Way.FLIP -> 1; Move.Way.GLIDE -> 3; else -> 2 } }
}

/** Which one move carries the first shape on to the second? */
internal class NameIt(val shape: List<P>, val move: Move, tilted: Double, val what: String) : Quest {
    override val family = "name-it"; override val stage = 2; val to = move.apply(shape).map(::whole)
    override val difficulty = 0.25 + (if (move.way == Move.Way.SPIN) 0.20 else 0.0) + (if (move.way == Move.Way.GLIDE) 0.30 else 0.0) + 0.10 * tilted
    override val answer = one(move)
    /** The slide that brings A home and forgets the rest. */ val lure = Move.slide(to[0] - shape[0])
    override val bugAnswers = traps(answer, Bug.CORNER to one(lure))
}

/** The same turn, or two crossing flips in turn, over and over: how many prints until it closes? */
internal class RoundAgain(val deg: Int, val lines: Boolean, val what: String) : Quest {
    override val family = "round-again"; override val stage = 3; override val difficulty = 0.20 + (if (lines) 0.20 else 0.0) + if (360 % deg != 0) 0.25 else 0.0
    override val answer = "${if (lines) mirrored(deg) else turned(deg)}"; override val bugAnswers = traps(answer, Bug.GAP to if (lines) "${2 * turned(deg)}" else null)
    companion object { fun turned(d: Int) = 360 / gcd(360, d); fun mirrored(d: Int) = 2 * (180 / gcd(180, d)) }
}

/** A floor from the game: one change brings the last dancer home. */
internal class MendIt(val board: Board) : Quest {
    override val family = "mend"; override val stage = 3; override val answer = board.mend.says
    override val difficulty = (0.25 + 0.10 * (board.ribs.size - 2) + (if (board.ribs.any { it.nailed }) 0.10 else 0.0) + if (board.mend is Change.Push) 0.0 else 0.15).coerceAtMost(1.0)
    override val bugAnswers = traps(answer, Bug.GAP to (board.mend as? Change.Push)?.let { Change.Push(it.i, it.k * 2) }?.takeIf { it in board.changes }?.says)
}

// ------------------------------------------------------------------------------------------------ making questions

internal object Make {
    /** A shape no turn and no flip leaves as it was: sides of three clearly different lengths, on whole crosses. */
    fun shape(rng: Random, most: Int = 3): List<P> { repeat(400) { val a = P.O; val b = P(rng.nextInt(-most, most + 1), rng.nextInt(-most, most + 1)); val c = P(rng.nextInt(-most, most + 1), rng.nextInt(-most, most + 1))
        val s = listOf(a far b, b far c, c far a).sorted(); if (s[0] > 1.9 && s[1] - s[0] > 0.5 && s[2] - s[1] > 0.5 && abs(signedArea(listOf(a, b, c))) >= 3.0) return listOf(a, b, c) }; return listOf(P.O, P(1, 3), P(-2, 1)) }
    private fun half(rng: Random, lo: Int, hi: Int) = rng.nextInt(lo * 2, hi * 2 + 1) / 2.0

    fun row(rng: Random, n: Int, middle: Boolean, tilted: Double): LastSpot { repeat(500) { val from = rng.nextInt(-7, 8).toDouble(); val ls = List(n) { half(rng, -5, 5) }; val all = Chain.all(true, ls, from)
        val gap = from + ls[1] - ls[0]; if (all.all { abs(it) <= 7 && it == Math.rint(it) } && apart(all, if (n > 2) 3.0 else 4.0) && apart(ls, 1.0) && all.none { a -> ls.any { abs(a - it) < 0.9 } } && abs(all.last() - from) > 1.5 && (n > 2 || abs(gap) <= 7 && gap == Math.rint(gap))) return LastSpot(true, ls, from, middle, tilted) }
        return LastSpot(true, listOf(1.0, 4.0), 0.0, middle, tilted) }
    fun ring(rng: Random, n: Int, middle: Boolean, tilted: Double): LastSpot { repeat(500) { val from = 30.0 * rng.nextInt(12); val ls = List(n) { 15.0 * rng.nextInt(12) }; val all = Chain.all(false, ls, from)
        fun off(a: Double, l: Double) = abs(short(2 * (a - l))) / 2
        val g = abs(short(2 * (ls[1] - ls[0]))) / 2
        if (all.indices.all { i -> all.indices.all { j -> i == j || abs(short(all[i] - all[j])) > 44 } } && all.none { a -> ls.any { off(a, it) < 14 } } && ls.indices.all { i -> ls.indices.all { j -> i == j || off(ls[i], ls[j]) > 14 } } && (n > 2 || g < 76)) return LastSpot(false, ls.let { l -> if (n > 2) l else listOf(l[0], l[0] + short(2 * (l[1] - l[0])) / 2) }, from, middle, tilted) }
        return LastSpot(false, listOf(30.0, 75.0), 0.0, middle, tilted) }
    private fun apart(xs: List<Double>, by: Double) = xs.indices.all { i -> xs.indices.all { j -> i == j || abs(xs[i] - xs[j]) >= by - 1e-9 } }

    fun two(rng: Random, how: OneForTwo.Kind, shown: Boolean): OneForTwo { fun turn(d: Int) = "turn ${abs(d)}°" + if (abs(d) == 180) "" else if (d > 0) " anticlockwise" else " clockwise"
        when (how) {
            OneForTwo.Kind.SIDE -> { val upright = rng.nextBoolean(); val g = rng.nextInt(1, 5).toDouble(); val at = -Math.floor(g / 2); val s = if (rng.nextBoolean()) 1 else -1; fun line(v: Double) = if (upright) P(v, 0) to P(v, 1) else P(0, v) to P(1, v)
                val a = line(at * s); val b = line((at + g) * s); return OneForTwo(how, OneForTwo.Step(Move.flip(a.first, a.second), "flip over line 1", a), OneForTwo.Step(Move.flip(b.first, b.second), "flip over line 2", b), shown, g) }
            OneForTwo.Kind.CROSS -> { val g = listOf(15, 30, 45, 60, 75).random(rng); val s = if (rng.nextBoolean()) 1 else -1; val a = 15.0 * rng.nextInt(12); val b = a + g * s
                return OneForTwo(how, OneForTwo.Step(Move.flip(P.O, P.polar(1.0, a)), "flip over line 1", P.O to P.polar(1.0, a)), OneForTwo.Step(Move.flip(P.O, P.polar(1.0, b)), "flip over line 2", P.O to P.polar(1.0, b)), shown, (g * s).toDouble()) }
            OneForTwo.Kind.POLE -> { val ds = listOf(-180, -120, -90, -60, -45, -30, 30, 45, 60, 90, 120, 180); var a: Int; var b: Int; var left = 60; do { a = ds.random(rng); b = ds.random(rng) } while (left-- > 0 && abs(short((a + b).toDouble())) < 1); if ((a + b) % 360 == 0) { a = 90; b = 60 }
                return OneForTwo(how, OneForTwo.Step(Move.spin(P.O, a.toDouble()), turn(a), pole = P.O), OneForTwo.Step(Move.spin(P.O, b.toDouble()), turn(b), pole = P.O), shown, 0.0) }
            OneForTwo.Kind.POLES -> { val d = rng.nextInt(1, 4); val p = P(if (rng.nextBoolean()) d + 1 else -d - 1, 0); val half = rng.nextInt(4) == 0; val t = if (half) 180 else if (rng.nextBoolean()) 90 else -90
                return OneForTwo(how, OneForTwo.Step(Move.spin(P.O, t.toDouble()), turn(t), pole = P.O), OneForTwo.Step(Move.spin(p, -t.toDouble()), turn(if (half) 180 else -t), pole = p), shown, 0.0) } } }

    /** Two cards of a wanted kind. [mix]: 0 slides, 1 a slide and a turn, 2 turns round one pole, 3 a flip and a slide, 4 turns round two poles, 5 a flip and a turn. */
    fun cards(rng: Random, mix: Int): Pair<Card, Card> { fun slide() = (1 + rng.nextInt(4)).let { n -> val s = if (rng.nextBoolean()) n else -n; if (rng.nextInt(3) > 0) Deck.slide(s, 0) else Deck.slide(0, s) }
        val quarter = if (rng.nextBoolean()) 90 else -90
        val p = when (mix) { 0 -> { val a = slide(); var b = slide(); var left = 30; while (left-- > 0 && (b.by + a.by).len < 0.5 || b.text == a.text) b = slide(); a to b }; 1 -> slide() to Deck.turn(if (rng.nextInt(4) == 0) 180 else quarter); 2 -> Deck.turn(quarter) to Deck.turn(if (rng.nextBoolean()) 180 else -quarter)
            3 -> Deck.flip(rng.nextBoolean()) to slide(); 4 -> Deck.turn(quarter, P.O, "plain") to Deck.turn(if (rng.nextBoolean()) -quarter else quarter, Deck.FAR, "striped"); else -> Deck.flip(rng.nextBoolean()) to Deck.turn(quarter) }
        return if (rng.nextBoolean()) p else p.second to p.first }
    /** A start from which both orders stay on the field, and part exactly when the order matters. */
    fun start(rng: Random, a: Card, b: Card): P? { repeat(200) { val p = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val x = Deck.walk(listOf(a, b), p); val y = Deck.walk(listOf(b, a), p)
        if ((x + y).all { it.fits } && p.len > 1.4 && (listOf(a, b).none { it.pole == Deck.FAR } || (p far Deck.FAR) > 1.4) && (x.zipWithNext() + y.zipWithNext()).all { (u, v) -> (u far v) > 0.9 } && ((x.last() far y.last()) < 0.1) == Deck.swaps(a, b) && ((x.last() far y.last()).let { it < 0.1 || it > 1.4 })) return p }; return null }
    fun either(rng: Random, mix: Int, shown: Boolean): Either { repeat(40) { val (a, b) = cards(rng, mix); start(rng, a, b)?.let { return Either(a, b, it, shown) } }; return Either(Deck.slide(3, 0), Deck.turn(90), P(2, 0), shown) }

    fun after(rng: Random, n: Int, turnFirst: Boolean, flip: Boolean, grid: Boolean): AfterList { fun slide() = (2 + rng.nextInt(3)).let { k -> val s = if (rng.nextBoolean()) k else -k; if (rng.nextBoolean()) Deck.slide(s, 0) else Deck.slide(0, s) }
        repeat(400) { val turn = Deck.turn(if (rng.nextInt(5) == 0) 180 else if (rng.nextBoolean()) 90 else -90); val must = if (turnFirst) listOf(turn, slide()) else if (flip) listOf(slide(), Deck.flip(rng.nextBoolean())) else listOf(slide(), turn); val cs = must.toMutableList()
            if (n > 2) cs.add(rng.nextInt(3), if (flip && turnFirst) Deck.flip(rng.nextBoolean()) else if (rng.nextBoolean()) slide() else Deck.turn(if (rng.nextBoolean()) 90 else -90)); val from = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val w = Deck.walk(cs, from)
            if (cs.zipWithNext().any { (a, b) -> a.how == b.how } || !w.all { it.fits } || from.len < 1.4 || w.zipWithNext().any { (a, b) -> (a far b) < 0.9 } || (w.last() far from) < 1.4) return@repeat
            val q = AfterList(cs, from, grid); if (q.bugAnswers.isNotEmpty()) return q }
        return AfterList(listOf(Deck.turn(90), Deck.slide(3, 0)), P(2, 0), grid) }

    fun back(rng: Random, n: Int, flip: Boolean, shown: Boolean): TakeBack { repeat(200) { val pool = if (flip) Act.entries else Act.entries - Act.FLIP; val d = List(n) { pool.random(rng) }
        if (d.toSet().size < n || flip != (Act.FLIP in d) || d.zipWithNext().any { (a, b) -> a.undo == b }) return@repeat; if (flip && Act.mends(d, d.map { it.undo })) return@repeat; if (Act.after(d).same(Move.STAY)) return@repeat; return TakeBack(d, shown) }
        return TakeBack(if (flip) listOf(Act.FLIP, Act.RIGHT) else listOf(Act.HALF, Act.RIGHT), shown) }

    /** Two same shapes well apart, for counting flips. Any slant will do. */
    fun flips(rng: Random, way: Move.Way, tilted: Double): FewestFlips { repeat(600) { val s = shape(rng).let { q -> val t = rng.nextDouble(360.0) * tilted; val at = P(rng.nextDouble(-4.5, 4.5), rng.nextDouble(-4.5, 4.5)); q.map { spin(it, P.O, t) + at } }; val u = P.polar(1.0, rng.nextDouble(180.0)); val c = P(rng.nextDouble(-2.0, 2.0), rng.nextDouble(-2.0, 2.0))
        val m = when (way) { Move.Way.FLIP -> Move.flip(c, c + u); Move.Way.GLIDE -> Move.glide(c, c + u, rng.nextDouble(2.5, 6.0)); Move.Way.SLIDE -> Move.slide(u * rng.nextDouble(4.0, 8.0)); else -> Move.spin(c, rng.nextDouble(40.0, 180.0) * if (rng.nextBoolean()) 1 else -1) }
        if (clear(s, m.apply(s), 6.4)) return FewestFlips(s, m, tilted) }
        return shape(Random(1)).map { it * 0.8 - P(3, 2) }.let { FewestFlips(it, if (way == Move.Way.FLIP) Move.flip(P.O, P(0.1, 1)) else if (way == Move.Way.GLIDE) Move.glide(P.O, P(0, 1), 3.0) else if (way == Move.Way.SLIDE) Move.slide(5, 3) else Move.spin(P.O, 180.0), tilted) } }
    /** Both in sight and not lying over each other. */
    fun clear(a: List<P>, b: List<P>, room: Double): Boolean { if ((a + b).any { abs(it.x) > room || abs(it.y) > room }) return false; return listOf(a to b, b to a).any { (s, o) -> s.indices.any { i -> val p = s[i]; val n = (s[(i + 1) % s.size] - p).left.unit; val side = if (s.sumOf { (it - p) dot n } > 0) 1 else -1; o.all { side * ((it - p) dot n) < -0.7 } } } }

    fun name(rng: Random, way: Move.Way, tilted: Double, what: String): NameIt { repeat(1500) { val s = shape(rng, 4).let { q -> val at = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); q.map { it + at } }; val c = P(rng.nextInt(-4, 5) / 2.0, rng.nextInt(-4, 5) / 2.0); val upright = rng.nextBoolean(); val d = c + if (upright) P(0, 1) else P(1, 0)
        val m = when (way) { Move.Way.FLIP -> Move.flip(c, d); Move.Way.GLIDE -> Move.glide(c, d, rng.nextInt(2, 6).toDouble()); Move.Way.SLIDE -> Move.slide(rng.nextInt(-6, 7), rng.nextInt(-6, 7)); else -> Move.spin(c, listOf(90.0, -90.0, 180.0).random(rng)) }
        val to = m.apply(s); if (m.way != way || to.any { abs(it.x - Math.rint(it.x)) > 1e-6 || abs(it.y - Math.rint(it.y)) > 1e-6 } || !clear(s, to, 6.0) || way != Move.Way.SLIDE && abs((to[0] - s[0]).let { it.x } ) + abs((to[0] - s[0]).y) !in 1.0..9.0) return@repeat; return NameIt(s, m, tilted, what) }
        val s = listOf(P(-5, -4), P(-3, -1), P(-6, -2)); return NameIt(s, when (way) { Move.Way.FLIP -> Move.flip(P.O, P(0, 1)); Move.Way.GLIDE -> Move.glide(P.O, P(0, 1), 3.0); Move.Way.SLIDE -> Move.slide(7, 3); else -> Move.spin(P.O, 180.0) }, tilted, what) }

    val TURNS = listOf(30, 40, 45, 60, 72, 90, 120); val LONG = listOf(80, 100, 135, 144, 150, 160); val CROSSED = listOf(20, 30, 36, 45, 60, 90)

    private val FAMILIES = listOf("last-spot", "one-for-two", "same-either-way", "after-list", "take-back", "fewest-flips", "name-it", "round-again", "mend")
    /** One question of a family, its hard parts chosen by coin. */
    fun any(rng: Random, family: String, world: World): Quest { fun coin(p: Double = 0.5) = rng.nextDouble() < p
        val tilted = if (coin()) rng.nextDouble() else 0.0
        fun thing() = world.scene(world.pick(rng, listOf(Life.ART, Life.GAMES, Life.BUILD, Life.PHONE, Life.SHOP, Life.NATURE)), rng).life.let { when (it) { Life.ART -> "paper cut-out"; Life.GAMES -> "puzzle piece"; Life.BUILD -> "tile"; Life.PHONE -> "sticker"; Life.SHOP -> "price tag"; else -> "leaf" } }
        return when (family) {
            "last-spot" -> { val n = if (coin(0.35)) 3 else 2; if (coin()) row(rng, n, coin(), tilted) else ring(rng, n, coin(), tilted) }
            "one-for-two" -> two(rng, OneForTwo.Kind.entries.random(rng), coin())
            "same-either-way" -> either(rng, rng.nextInt(6), coin())
            "after-list" -> { val t = coin(); after(rng, if (coin(0.4)) 3 else 2, t, if (t) coin(0.3) else coin(), coin(0.7)) }
            "take-back" -> back(rng, if (coin()) 3 else 2, coin(0.75), coin())
            "fewest-flips" -> flips(rng, listOf(Move.Way.FLIP, Move.Way.SLIDE, Move.Way.SPIN, Move.Way.SPIN, Move.Way.GLIDE).random(rng), tilted)
            "name-it" -> name(rng, listOf(Move.Way.SLIDE, Move.Way.SPIN, Move.Way.SPIN, Move.Way.FLIP, Move.Way.GLIDE).random(rng), tilted, thing())
            "round-again" -> if (coin()) RoundAgain(CROSSED.random(rng), true, "copies") else RoundAgain((if (coin()) TURNS else LONG).random(rng), false, "prints")
            else -> MendIt(Drums.make(rng, 1 + rng.nextInt(5))) } }
    /** A question near the difficulty asked for: families in a random order, the first that comes close, else the closest seen. */
    fun near(rng: Random, difficulty: Double, world: World): Quest { var best: Quest? = null; fun off(q: Quest) = abs(q.difficulty - difficulty)
        for (f in FAMILIES.shuffled(rng)) { repeat(if (f == "mend") 1 else 7) { val q = any(rng, f, world); if (best == null || off(q) < off(best!!)) best = q }; if (off(best!!) < 0.06) return best!! }
        return best!! }
    /** A question that can show whether [bug] is still held. */
    fun showing(rng: Random, bug: String, world: World): Quest { val fams = when (bug) { Bug.ORDER -> listOf("same-either-way", "after-list"); Bug.FLIPS -> listOf("one-for-two", "last-spot"); Bug.GAP -> listOf("last-spot", "one-for-two"); Bug.UNDO -> listOf("take-back"); Bug.CANCEL -> listOf("one-for-two"); Bug.OWN -> listOf("after-list"); else -> listOf("name-it") }
        repeat(80) { val q = any(rng, fams.random(rng), world); if (q.shows(bug) && q.difficulty < 0.62) return q }
        return when (bug) { Bug.ORDER -> Either(Deck.slide(3, 0), Deck.turn(90), P(2, 0), true); Bug.FLIPS, Bug.GAP -> LastSpot(true, listOf(1.0, 4.0), 0.0, true, 0.0); Bug.UNDO -> TakeBack(listOf(Act.FLIP, Act.RIGHT), true); Bug.CANCEL -> two(rng, OneForTwo.Kind.POLES, true); Bug.OWN -> AfterList(listOf(Deck.turn(90), Deck.slide(3, 0)), P(2, 0), true); else -> name(rng, Move.Way.SPIN, 0.0, "tile") } }
}
/** The whole degrees between two crossing ribbons, 0 to 90. */
internal fun between(a: Double, b: Double) = abs(short(2 * (b - a)) / 2)
internal fun Double.near(o: Double, by: Double = 1e-6) = abs(this - o) <= by
internal val Double.r get() = roundToInt()

/** Bringing a shape home corner by corner, with a ribbon halfway between each corner and its place. */
internal object Three {
    fun halfway(p: P, q: P): Pair<P, P> = ((p + q) / 2.0).let { it to it + (q - p).left.unit }
    fun lay(from: List<P>, to: List<P>): List<Pair<P, P>> { val out = ArrayList<Pair<P, P>>(); var now = from; for (i in from.indices) if ((now[i] far to[i]) > 1e-6) { val l = halfway(now[i], to[i]); out += l; now = Move.flip(l.first, l.second).apply(now) }; return out }
}

/** Paths drawn by a finger: how alike two are, wherever they start and whatever their size. */
internal object Way {
    fun resample(ps: List<P>, n: Int): List<P> { val all = ps.zipWithNext { a, b -> a far b }.sum(); if (all < 1e-9) return List(n) { ps.first() }; val out = ArrayList<P>(n); var i = 0; var gone = 0.0
        for (k in 0 until n) { val want = all * k / (n - 1); while (i < ps.size - 2 && gone + (ps[i] far ps[i + 1]) < want) { gone += ps[i] far ps[i + 1]; i++ }; val d = ps[i] far ps[i + 1]; out += if (d < 1e-12) ps[i] else ps[i] + (ps[i + 1] - ps[i]) * ((want - gone) / d).coerceIn(0.0, 1.0) }; return out }
    /** A soft curve through a few points. */
    fun soft(c: List<P>, each: Int = 14): List<P> = resample(buildList { for (i in 0 until c.size - 1) { val a = c[maxOf(i - 1, 0)]; val b = c[i]; val d = c[i + 1]; val e = c[minOf(i + 2, c.size - 1)]; for (k in 0 until each) { val t = k / each.toDouble(); add((b * 2.0 + (d - a) * t + (a * 2.0 - b * 5.0 + d * 4.0 - e) * (t * t) + (b * 3.0 - a - d * 3.0 + e) * (t * t * t)) / 2.0) } }; add(c.last()) }, 48)
    private fun plain(ps: List<P>): List<P> { val q = resample(ps, 32); val c = q.fold(P.O) { a, b -> a + b } / 32.0; val r = Math.sqrt(q.sumOf { (it - c).let { d -> d dot d } } / 32).coerceAtLeast(1e-9); return q.map { (it - c) / r } }
    /** 0 when one is the other moved or resized; about 1 or more when they are different paths. */
    fun off(a: List<P>, b: List<P>) = plain(a).zip(plain(b)) { p, q -> p far q }.average()
    /** Which of these a shaky finger meant, or null when it cannot be told. */
    fun read(stroke: List<P>, options: List<List<P>>): Int? { if (stroke.size < 4 || stroke.zipWithNext { a, b -> a far b }.sum() < 1.2) return null; val d = options.map { off(stroke, it) }; val s = d.sorted(); return if (s[0] < 0.62 && s[1] - s[0] > 0.10) d.indexOf(s[0]) else null }
    /** Dance steps with no symmetry, about four steps long: x is towards the first ribbon, y along it. */
    val STEPS = listOf(listOf(P(-0.9, -2.0), P(-0.9, 1.2), P(0.4, 2.0), P(1.1, 0.6)), listOf(P(-1.3, -1.6), P(1.1, -1.2), P(-0.9, 0.6), P(1.2, 1.9)), listOf(P(1.0, -1.9), P(-0.9, -0.9), P(-1.0, 1.0), P(0.9, 1.0), P(0.6, 0.0)), listOf(P(0.0, -2.0), P(1.2, -0.6), P(-1.1, 0.4), P(-0.9, 2.0)))
}
