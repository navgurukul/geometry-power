package org.navgurukul.geometry.g02

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Everything here is plain Kotlin: what a turn is called, how problems are made, what each wrong rule would answer, and the owl's rules.
// Degrees never reach the learner. They go anticlockwise, from level right, as in core/geo.

/** Ids of the wrong rules. They are saved on phones: never rename one. */
internal object Bug {
    const val ARM = "arm-length"; const val ARC = "arc-size"; const val GAP = "gap-at-ends"; const val LEVEL = "from-level"
    const val SQUARE = "turned-square"; const val SHORT = "short-way"; const val NONE = "no-corner"; const val WRAPS = "whole-turns-lost"
    val ALL = listOf(ARM, ARC, GAP, LEVEL, SQUARE, SHORT, NONE, WRAPS)
}

/** The six names. */
internal enum class Name(val word: String, /** With "a" or "an", to put in a sentence. */ val one: String) {
    ACUTE("acute", "an acute angle"), RIGHT("right", "a right angle"), OBTUSE("obtuse", "an obtuse angle"),
    STRAIGHT("straight", "a straight angle"), REFLEX("reflex", "a reflex angle"), FULL("full turn", "a full turn")
}
internal const val NO_ANGLE = "no angle"
internal const val NOT_RIGHT = "not right"

/** The name of a turn, whichever way it goes. Null for no turn at all, or for more than a full one. */
internal fun nameOf(turn: Double): Name? { val t = abs(turn); val e = 1e-6
    return when { t < e || t > 360 + e -> null; t < 90 - e -> Name.ACUTE; t <= 90 + e -> Name.RIGHT; t < 180 - e -> Name.OBTUSE; t <= 180 + e -> Name.STRAIGHT; t < 360 - e -> Name.REFLEX; else -> Name.FULL } }
internal fun nameOf(turn: Int) = nameOf(turn.toDouble())

/** Where a turn stands, for someone who listens instead of looking: told by quarters of the ring, never by its name, which may be what is asked for. */
internal fun whereOf(turn: Double): String { val t = abs(turn); val e = 0.5
    return when { t < e -> "not turned yet"; t < 90 - e -> "less than a quarter of the way round"; t <= 90 + e -> "a quarter of the way round"; t < 180 - e -> "between a quarter and half of the way round"; t <= 180 + e -> "half of the way round"
        t < 360 - e -> "more than half of the way round"; t <= 360 + e -> "once round"; t < 450 - e -> "once round and less than a quarter"; t <= 450 + e -> "once round and a quarter"; t < 540 - e -> "once round and between a quarter and half"; t <= 540 + e -> "once round and half"; else -> "once round and more than half" } }

/** A line let go within a hair of a square corner or a straight line lies exactly on it, so that nobody is told 'obtuse' about what they see as 'right'. But a line whose turn is truly [want] stays as it is: what is true is never made false. */
internal fun restAt(x: Double, want: Name) = if (nameOf(x) == want) x else listOf(90.0, 180.0).firstOrNull { abs(x - it) < 4 } ?: x

/** Degrees from the nearest level or upright line, 0 to 45. */
internal fun offLevel(s: Double) = norm(s).rem(90.0).let { minOf(it, 90 - it) }
/** The short way round between two directions, 0 to 180. */
internal fun apart(a: Double, b: Double) = norm(a - b).let { minOf(it, 360 - it) }
/** The small signed step from one direction to another: above 0 is anticlockwise. */
internal fun stepFrom(a: Double, b: Double): Double { val d = norm(b - a); return if (d > 180) d - 360 else d }

/** A drawn turn: [t] degrees from a start line at [s], with arms [a] and an arc of radius [r], both in dp. [way] is 1 for anticlockwise, −1 for clockwise. */
internal data class Corner(val t: Int, val a: Int, val r: Int, val s: Double = 0.0, val way: Int = 1) {
    val end get() = s + way * t
    /** How long the arc is, and how far apart the tips are: two things that are not the turn. */
    val arc get() = r * t * PI / 180
    val gap get() = 2 * a * sin(minOf(t, 360 - t) * PI / 360)
    /** First tip, corner, last tip. */
    val ps get() = listOf(P.polar(a.toDouble(), s), P.O, P.polar(a.toDouble(), end))
    /** How it sits on the page, for the app. [others] is how many more lines are drawn near it. */
    fun look(room: Double = 0.0, others: Int = 0) = Look.of(ps, room = room, others = others, closed = false)
    /** The same turn put into [look]. The turn, the arms and the arc are kept. */
    fun sat(look: Look, rng: Random): Corner { val on = look.posing(ps, rng, closed = false); val v = on(P.O); return copy(s = (on(ps[0]) - v).dir) }
}

/** A problem of this topic. [need] is how deep the question goes: 1 looks, 2 what is true, 3 how truths link. */
internal sealed class Ask2 : Problem { abstract val need: Int; abstract val guess: Double
    /** The wrong rule this answer fits, if any: for the words shown afterwards. */
    fun slip(given: String) = bugAnswers.entries.firstOrNull { it.value == given && given != answer }?.key }

private val LETTERS = listOf("A", "B", "C", "D")
internal fun letter(i: Int) = LETTERS[i]

/** Which of these turned the most? */
internal data class MostTurn(val corners: List<Corner>) : Ask2() {
    override val family = "most-turn"; override val need = 1; override val guess = 1.0 / corners.size
    private fun top(by: (Corner) -> Double) = letter(corners.indices.maxBy { by(corners[it]) })
    val best = corners.indices.maxBy { corners[it].t }
    override val answer = letter(best)
    override val bugAnswers = mapOf(Bug.ARM to top { it.a.toDouble() }, Bug.ARC to top { it.arc }, Bug.GAP to top { it.gap })
    /** How far the winner is ahead. */
    val ahead = corners.map { it.t }.sortedDescending().let { it[0] - it[1] }
    val lures = bugAnswers.values.count { it != answer }
    override val difficulty = (0.1 + 0.15 * lures + 0.25 * maxOf(0.0, 1 - (ahead - 15) / 30.0) + if (corners.size == 4) 0.2 else 0.0).coerceIn(0.0, 1.0)
}

/** Which of these turned just as much as the model? */
internal data class SameTurn(val model: Corner, val options: List<Corner>, /** A lens lies between the model and the options. This is the option for someone who thinks that a bigger drawing is a bigger turn; −1 when there is no lens. */ val fooled: Int = -1) : Ask2() {
    override val family = "same-turn"; override val need = 2; override val guess = 1.0 / options.size
    val best = options.indexOfFirst { it.t == model.t }
    override val answer = letter(best)
    /** The one with the same arms and another turn. */
    val twin = options.indexOfFirst { it.a == model.a && it.t != model.t }
    override val bugAnswers = if (fooled >= 0) mapOf(Bug.ARM to letter(fooled)) else if (twin < 0) emptyMap() else mapOf(Bug.ARM to letter(twin))
    val turned = apart(model.s, options[best].s)
    val closest = options.filter { it.t != model.t }.minOf { abs(it.t - model.t) }
    override val difficulty = (0.15 + 0.25 * turned / 180 + 0.3 * (45 - closest) / 30.0 + (if (options[best].a >= 2 * model.a || model.a >= 2 * options[best].a) 0.1 else 0.0) + if (model.t > 180) 0.2 else 0.0).coerceIn(0.0, 1.0)
}

/** What is this turn called? With [square] it only asks whether it is a right angle. */
internal data class NameIt(val c: Corner, val square: Boolean = false) : Ask2() {
    override val family = "name-it"; override val need = 2; override val guess = if (square) 0.5 else 1.0 / 7
    val name = nameOf(c.t)!!
    override val answer = if (!square) name.word else if (name == Name.RIGHT) Name.RIGHT.word else NOT_RIGHT
    private fun say(n: Name?) = if (square) (if (n == Name.RIGHT) Name.RIGHT.word else NOT_RIGHT) else n?.word ?: NO_ANGLE
    val tilt = offLevel(c.s) / 45
    override val bugAnswers = buildMap {
        if (square) put(Bug.SQUARE, if (c.t == 90 && offLevel(c.s) < 0.5) Name.RIGHT.word else NOT_RIGHT)
        // Reads where the second line points, counted from level the way the arc goes, and forgets the start line.
        nameOf(norm(c.way * c.end))?.let { put(Bug.LEVEL, say(it)) }
        // A full turn has no other side: nothing is left of it.
        if (c.t in 181..359) put(Bug.SHORT, say(nameOf(360 - c.t)))
        if (!square && (c.t == 180 || c.t == 360)) put(Bug.NONE, NO_ANGLE)
    }
    private val near = if (name in listOf(Name.RIGHT, Name.STRAIGHT, Name.FULL) && !square) 0.0 else if (c.t == 90) 0.4 else ((60 - minOf(abs(c.t - 90), abs(c.t - 180))) / 45.0).coerceIn(0.0, 1.0)
    override val difficulty = (0.1 + 0.2 * tilt + (if (name == Name.REFLEX) 0.25 else 0.0) + (if (name == Name.STRAIGHT || name == Name.FULL) 0.2 else 0.0) + 0.3 * near).coerceIn(0.0, 1.0)
}

/** A line starts at [s] and turns [eighths] eighths of a full turn. Where does it stop? [posts]: eight posts to stop at, or an open ring. */
internal data class StopThere(val s: Int, val eighths: Int, val way: Int, val posts: Boolean) : Ask2() {
    override val family = "stop-there"; override val need = 2; override val guess = if (posts) 1.0 / 8 else 0.0
    val t = eighths * 45
    val end = norm(s + way * t.toDouble()).roundToInt() % 360
    override val answer = "$end"
    override val bugAnswers = buildMap {
        put(Bug.LEVEL, "${norm(way * t.toDouble()).roundToInt() % 360}")
        if (t in 181..359) put(Bug.SHORT, "${norm(s + way * (360.0 - t)).roundToInt() % 360}")
    }
    override val difficulty = (0.1 + 0.2 * offLevel(s.toDouble()) / 45 + (if (eighths > 4) 0.25 else 0.0) + (if (eighths % 2 != 0) 0.25 else 0.0) + if (posts) 0.0 else 0.2).coerceIn(0.0, 1.0)
    /** What to write down for a line that turned [u] degrees the arrow's way. The turn is judged, not only the place: a nudge is no full turn, though both end near the start line. */
    fun read(u: Double, slack: Double): String = if (abs(u - t) <= slack + 1e-9) answer else miss(u, slack)
    /** The same for a turn that was not right: a wrong rule's place when it lies within half of [slack] of one. Never the answer. */
    fun miss(u: Double, slack: Double): String { val at = norm(s + way * u); val own = "${at.roundToInt() % 360}"
        return bugAnswers.values.firstOrNull { it != answer && apart(at, it.toDouble()) <= slack / 2 } ?: if (own == answer) "turned ${u.roundToInt()}" else own }
}

/** Several turns in a row, in notches (twelfths), clockwise above 0, from post [from]. Where does it stop, or with [total]: how far did it turn in all? */
internal data class TurnsAdd(val from: Int, val turns: List<Int>, val total: Boolean) : Ask2() {
    override val family = "turns-add"; override val need = 3; override val guess = if (total) 0.0 else 1.0 / 12
    val sum = turns.sumOf { abs(it) }
    val end = (from + turns.sum()).mod(12)
    override val answer = if (total) "$sum" else "post $end"
    private fun short(k: Int) = minOf(abs(k), 12 - abs(k)) * if (k < 0) -1 else 1
    override val bugAnswers = buildMap {
        if (total && sum > 12 && sum % 12 != 0) put(Bug.WRAPS, "${sum % 12}")
        if (turns.any { abs(it) > 6 }) put(Bug.SHORT, if (total) "${turns.sumOf { abs(short(it)) }}" else "post ${(from + turns.sumOf(::short)).mod(12)}")
    }
    override val difficulty = (0.2 + 0.15 * (turns.size - 2) + (if (turns.any { it > 0 } && turns.any { it < 0 }) 0.15 else 0.0) + (if (sum > 12) 0.2 else 0.0) + if (turns.any { it % 3 != 0 }) 0.15 else 0.0).coerceIn(0.0, 1.0)
}

/** What a film's caption says: which way, and how much. Used in "The film with no middle". */
internal data class Film(/** Degrees, anticlockwise above 0. */ val turn: Int) : Ask2() {
    override val family = if (abs(turn) > 360) "turns-add" else "name-it"; override val need = 3; override val guess = 1.0 / 8
    val left = turn > 0
    val rounds = abs(turn) / 360
    val rest = abs(turn) % 360
    override val answer = say(left, rounds, nameOf(rest)!!)
    override val bugAnswers = buildMap {
        if (rest > 180) put(Bug.SHORT, say(left, rounds, nameOf(360 - rest)!!))
        if (rounds > 0) put(Bug.WRAPS, say(left, 0, nameOf(rest)!!))
    }
    override val difficulty = (0.3 + (if (rest > 180) 0.25 else 0.0) + 0.2 * rounds).coerceIn(0.0, 1.0)
    companion object { fun say(left: Boolean, rounds: Int, n: Name) = (if (left) "left" else "right") + ", " + (if (rounds > 0) "a full turn and " else "") + n.one }
}

/** What a turn of [t] degrees (anticlockwise above 0, less than two rounds) is in the words of a caption. */
internal fun captionOf(t: Int): String { val rounds = abs(t) / 360; val n = nameOf(abs(t) % 360); val side = if (t > 0) "left" else "right"; return if (n == null) (if (rounds == 0) NO_ANGLE else "$side, a full turn") else Film.say(t > 0, rounds, n) }

/** The other way about: the notes of a lost film say what was danced, and the learner dances it. [made] is what they did, or 0 while they are asked. */
internal data class Notes(val left: Boolean, val rounds: Int, val name: Name, val made: Int = 0) : Ask2() {
    override val family = if (rounds > 0) "turns-add" else "name-it"; override val need = 3; override val guess = 0.1
    override val answer = Film.say(left, rounds, name)
    val given = captionOf(made)
    override val bugAnswers = buildMap {
        if (rounds > 0) put(Bug.WRAPS, Film.say(left, 0, name))
        // They stopped past a straight line, and the side they left out is the one the notes name.
        val rest = abs(made) % 360; if (given != answer && (made > 0) == left && abs(made) / 360 == rounds && rest > 180 && nameOf(360 - rest) == name) put(Bug.SHORT, given) }
    override val difficulty = (0.35 + (if (name == Name.REFLEX) 0.2 else 0.0) + 0.2 * rounds).coerceIn(0.0, 1.0)
    companion object { fun make(rng: Random) = listOf(0 to Name.REFLEX, 1 to Name.ACUTE, 1 to Name.RIGHT, 1 to Name.OBTUSE).random(rng).let { (r, n) -> Notes(rng.nextBoolean(), r, n) } }
}

/** Who turned more, before anybody has turned? */
internal data class Riders(val near: String, val far: String) : Ask2() {
    override val family = "most-turn"; override val need = 1; override val guess = 1.0 / 3; override val difficulty = 0.35
    override val answer = SAME; override val bugAnswers = mapOf(Bug.ARM to far, Bug.GAP to far)
    companion object { const val SAME = "the same" }
}

/** The same two children rode one after the other, and their paths came out equally long. Who turned more? The one near the pole: a path there bends sooner. */
internal data class EqualPaths(val near: String, val far: String) : Ask2() {
    override val family = "most-turn"; override val need = 2; override val guess = 1.0 / 3; override val difficulty = 0.55
    override val answer = near
    // Longer lines, or tips further apart: the child at the edge. A longer arc: the two are equal, so neither.
    override val bugAnswers = mapOf(Bug.ARM to far, Bug.GAP to far, Bug.ARC to Riders.SAME)
    companion object { const val FAR = 90.0
        /** How far the one near the pole must turn for a path as long as [FAR] degrees at the edge. */ fun near(edge: Double, near: Double) = FAR * edge / near }
}

/** Will a lens open a corner wider? "yes" or "no", before looking. */
internal data class LensBet(val t: Int) : Ask2() { override val family = "same-turn"; override val need = 1; override val guess = 0.5; override val difficulty = 0.3; override val answer = "no"; override val bugAnswers = mapOf(Bug.ARM to "yes") }

/** Ella calls [want]; the learner stops a line there. [s] is where the start line lies, and the line turns [way]. */
internal data class Called(val want: Name, val s: Double, /** Where they stopped: the turn from the start line, or null while asking. */ val stopped: Double? = null, val way: Int = 1) : Ask2() {
    override val family = "name-it"; override val need = 2; override val guess = when (want) { Name.REFLEX -> 0.5; Name.ACUTE, Name.OBTUSE -> 0.25; else -> 0.05 }
    override val answer = want.word
    val given get() = nameOf(stopped ?: 0.0)?.word ?: NO_ANGLE
    /** Someone who reads the line's place from level, or takes the short side, would call this stop right. */
    override val bugAnswers = buildMap { val t = stopped ?: return@buildMap; if (given == want.word) return@buildMap
        if (nameOf(norm(way * (s + way * t))) == want) put(Bug.LEVEL, given)
        if (t > 180 && nameOf(360 - t) == want) put(Bug.SHORT, given) }
    override val difficulty = (0.15 + 0.2 * offLevel(s) / 45 + if (want == Name.REFLEX) 0.25 else 0.1).coerceIn(0.0, 1.0)
}

// ------------------------------------------------------------------------------------------------ making problems

internal object Make {
    /** Clearly the biggest, so no wrong rule has two answers. */
    private fun clear(v: List<Double>, by: Double) = v.sortedDescending().let { it[0] >= it[1] * by }
    private fun tilt(rng: Random) = if (rng.nextInt(5) == 0) rng.nextInt(4) * 90.0 else rng.nextInt(72) * 5.0

    fun mostTurn(rng: Random, n: Int = 3 + rng.nextInt(2)): MostTurn { repeat(200) {
            val cs = List(n) { val t = 15 + 5 * rng.nextInt(31); val a = 24 + 2 * rng.nextInt(34); Corner(t, a, (9 + rng.nextInt(28)).coerceAtMost((a * 0.8).toInt()), tilt(rng)) }
            if (ok(cs)) return MostTurn(cs) }
        return MostTurn(PROBE) }
    /** One turn is clearly ahead, and each wrong rule has one clear pick. */
    fun ok(cs: List<Corner>): Boolean { val ts = cs.map { it.t }.sortedDescending(); return ts[0] - ts[1] >= 15 && clear(cs.map { it.a.toDouble() }, 1.15) && clear(cs.map { it.arc }, 1.15) && clear(cs.map { it.gap }, 1.12) }
    /** The first probe of the brief: every wrong rule picks another corner. */
    val PROBE = listOf(Corner(150, 26, 9, 20.0), Corner(30, 90, 14, 200.0), Corner(80, 60, 10, 305.0), Corner(50, 46, 36, 100.0))

    fun sameTurn(rng: Random): SameTurn {
        val t = if (rng.nextInt(3) == 0) 195 + 5 * rng.nextInt(24) else 30 + 5 * rng.nextInt(27); val a = 30 + 2 * rng.nextInt(26); val g = 15 + 5 * rng.nextInt(7)
        fun arc(arm: Int) = (10 + rng.nextInt(16)).coerceAtMost((arm * 0.7).toInt())
        // One miss is g away, above or below; the other two are at least as far.
        val all = (3..15).flatMap { listOf(it * 5, -it * 5) }.filter { abs(it) >= g && t + it in 15..345 && (t + it) % 180 != 0 }
        val first = all.filter { abs(it) == all.minOf(::abs) }.random(rng); val off = (listOf(first) + (all - first).shuffled(rng).take(2)).shuffled(rng).map { t + it }
        val far = if (a >= 50) 24 + rng.nextInt(4) else 70 + 2 * rng.nextInt(9)
        val twin = Corner(off[0], a, arc(a), tilt(rng)); val rest = off.drop(1).map { val b = 28 + 2 * rng.nextInt(28); Corner(it, if (b == a) b + 2 else b, arc(b), tilt(rng)) }
        return SameTurn(Corner(t, a, arc(a), tilt(rng)), (rest + twin + Corner(t, far, arc(far), tilt(rng))).shuffled(rng)) }

    /**
     * The pages with a lens that makes everything twice as big. FRONT: the corner lies there. What does the lens show? BACK: paper hides the corner, and only the lens on its point is free. What lies there?
     * BESIDE: the lens lies next to the point, so it shows only a piece of each line.
     */
    enum class Glass { FRONT, BACK, BESIDE }
    /** A corner for such a page. Beside a wide one, a lens cannot catch both lines and leave out the point; half of a narrow one is hard to draw. */
    fun under(how: Glass, rng: Random, way: Int = if (rng.nextBoolean()) 1 else -1) = Corner((if (how == Glass.BACK) listOf(80, 100, 120, 140) else listOf(40, 50, 60, 70)).random(rng), 150, 24, way = way)
    /** [k] is the corner on the cloth. The options are its own turn, the turn of someone who thinks that a lens doubles turns as well, and one more, for an eye that needs [gap] degrees to tell two apart. */
    fun glass(k: Corner, how: Glass, gap: Double, rng: Random): SameTurn { val w = (maxOf(20.0, gap) / 5 + 0.999).toInt() * 5; val front = how == Glass.FRONT
        val fool = if (front) minOf(2 * k.t, 165) else k.t / 2
        fun apart(x: Int) = minOf(abs(x - k.t), abs(x - fool))
        // The third lies as near to the true one as this eye allows: an option that nobody would take is none.
        val all = (15..165 step 5).filter { it != 90 }; val third = listOf(w, 20).firstNotNullOfOrNull { far -> all.filter { apart(it) >= far }.minByOrNull { abs(it - k.t) } } ?: all.maxBy(::apart)
        val ts = listOf(k.t, fool, third).shuffled(rng); return SameTurn(k.copy(a = if (front) 26 else 150, r = if (front) 9 else 24), ts.map { Corner(it, if (front) 50 else 44, if (front) 18 else 13, k.s, k.way) }, fooled = ts.indexOf(fool)) }

    fun nameIt(rng: Random, square: Boolean = rng.nextInt(5) == 0): NameIt {
        val t = if (square) (if (rng.nextBoolean()) 90 else listOf(60, 65, 70, 75, 105, 110, 115, 120).random(rng)) else when (rng.nextInt(9)) { 0, 1 -> 15 + 5 * rng.nextInt(13); 2 -> 90; 3, 4 -> 105 + 5 * rng.nextInt(13); 5 -> 180; 6, 7 -> 195 + 5 * rng.nextInt(31); else -> 360 }
        return NameIt(Corner(t, 60 + rng.nextInt(50), 18 + rng.nextInt(14), tilt(rng), if (rng.nextBoolean()) 1 else -1), square) }

    fun stopThere(rng: Random): StopThere { val posts = rng.nextBoolean(); return StopThere(if (posts) 45 * rng.nextInt(8) else 5 * rng.nextInt(72), 1 + rng.nextInt(8), if (rng.nextBoolean()) 1 else -1, posts) }

    fun turnsAdd(rng: Random): TurnsAdd { val quarters = rng.nextInt(3) == 0; val n = 2 + rng.nextInt(3); val both = rng.nextBoolean(); val total = rng.nextBoolean()
        val ks = List(n) { (if (quarters) 3 * (1 + rng.nextInt(3)) else 1 + rng.nextInt(11)) * if (both && !total && rng.nextBoolean()) -1 else 1 }
        // A ribbon that is wound the same way all along can be read; one that unwinds cannot. So totals only ever go one way.
        return TurnsAdd(rng.nextInt(12), ks, total) }

    private val families = listOf(::mostTurnAny, ::sameTurn, ::nameItAny, ::stopThere, ::turnsAdd)
    private fun mostTurnAny(rng: Random) = mostTurn(rng)
    private fun nameItAny(rng: Random) = nameIt(rng)
    /** A family at random, then the one of 40 tries that lies nearest to [want]. */
    fun near(rng: Random, want: Double): Ask2 { val make = families.random(rng); return List(40) { make(rng) }.minBy { abs(it.difficulty - want) } }

    /** A gentle question on which someone with this wrong rule would slip: for the end of a repair. */
    fun check(bug: String, rng: Random): Ask2 {
        // The rule must slip here, and be the one that the words afterwards talk about.
        fun slips(p: Ask2) = p.bugAnswers[bug].let { it != null && it != p.answer && p.slip(it) == bug }
        val make: (Random) -> Ask2 = when (bug) { Bug.ARM, Bug.ARC, Bug.GAP -> { r -> mostTurn(r, 3) }; Bug.LEVEL, Bug.NONE -> { r -> nameIt(r, false) }; Bug.SQUARE -> { r -> nameIt(r, true) }; Bug.SHORT -> { r -> nameIt(r, false) }; else -> { r -> turnsAdd(r).copy(total = true, turns = List(3) { 3 * (1 + r.nextInt(3)) }) } }
        fun fair(p: Ask2) = slips(p) && (p !is MostTurn || p.ahead >= 30) && (bug != Bug.SHORT || (p as NameIt).name == Name.REFLEX) && (bug != Bug.LEVEL || (p as NameIt).name in listOf(Name.ACUTE, Name.OBTUSE))
        repeat(400) { val p = make(rng); if (fair(p)) return p }
        return when (bug) { Bug.ARM, Bug.ARC, Bug.GAP -> MostTurn(PROBE); Bug.LEVEL -> NameIt(Corner(70, 90, 26, 60.0)); Bug.SQUARE -> NameIt(Corner(90, 90, 26, 30.0), true); Bug.SHORT -> NameIt(Corner(230, 90, 26, 200.0)); Bug.NONE -> NameIt(Corner(180, 90, 26, 30.0)); else -> TurnsAdd(0, listOf(9, 6, 3), true) }
    }
}

/** How to say a turn of so many eighths. */
internal fun sayEighths(k: Int) = when (k) { 1 -> "half a right angle"; 2 -> "a right angle"; 3 -> "one and a half right angles"; 4 -> "half a turn"; 5 -> "two and a half right angles"; 6 -> "three right angles"; 7 -> "three and a half right angles"; else -> "a full turn" }

// ------------------------------------------------------------------------------------------------ the owl

/**
 * One night of calls. Each of [calls] is how far clockwise the next frog is from the last one, in degrees. The owl starts looking straight ahead.
 * Its neck stops at [STOP] either way, so a place is reached one way or the other, and what matters is the neck, not only the place.
 * [ribbon] is how much turning the night can take, in degrees; null when nobody listens.
 */
internal data class Night(val calls: List<Int>, val ribbon: Int?, /** False when the ring has no posts. */ val posts: Boolean = true, /** Calls given in words instead of a drawn corner. */ val words: Set<Int> = emptySet()) {
    /** Where each frog sits: degrees clockwise from straight ahead, 0 to 359. */
    val places = calls.runningFold(0) { p, k -> (p + k).mod(360) }.drop(1)
    val best: List<Int> by lazy { plans(places).minBy { cost(it) } }
    val least by lazy { cost(best) }
    companion object {
        const val STOP = 270
        /** Necks that look at place [p]. */
        fun necks(p: Int) = listOf(p, p - 360).filter { abs(it) <= STOP }
        /** Every way through the night: the neck at each frog. Always at least one, because every place has a neck. */
        fun plans(places: List<Int>): List<List<Int>> = places.fold(listOf(emptyList())) { all, p -> all.flatMap { done -> necks(p).map { done + it } } }
        fun cost(necks: List<Int>): Int { var at = 0; return necks.sumOf { n -> abs(n - at).also { at = n } } }
        /** Always the shorter turn that the neck allows. When both are as short, the luckier one. */
        fun lazy(places: List<Int>): Int { var ends = mapOf(0 to 0)
            for (p in places) { val next = HashMap<Int, Int>(); for ((n, c) in ends) { val ways = necks(p); val d = ways.minOf { abs(it - n) }; for (w in ways) if (abs(w - n) == d) next[w] = minOf(next[w] ?: Int.MAX_VALUE, c + d) }; ends = next }
            return ends.values.min() }
        /** Worth a night's thought: one quietest way, not found by always turning the shorter way, and at least one reflex card. [clear] is how much quieter it must be than the next best. */
        fun good(places: List<Int>, clear: Int = 1): Boolean { val c = plans(places).map(::cost).sorted(); val ks = steps(places); return c.size > 1 && c[1] >= c[0] + clear && lazy(places) >= c[0] + clear && ks.any { it > 180 } }
        fun steps(places: List<Int>): List<Int> { var at = 0; return places.map { p -> (p - at).mod(360).also { at = p } } }
        /** The night checked by hand in the brief. */
        val KNOWN = listOf(180, 60, 210, 300)

        /** Nights grow: quarter turns, any notch, four calls, five, calls in words, and last a ring with no posts. */
        fun make(rng: Random, grade: Int, /** How far off this eye may be, for a ring with no posts. */ slack: Double = 8.0): Night {
            if (grade <= 1) { val ks = listOf(90, 180, 270).shuffled(rng).take(2).let { if ((it[0] + it[1]) % 360 == 0) listOf(90, 180) else it }; return Night(ks, null) }
            if (grade == 2) { repeat(400) { val ps = (1..11).shuffled(rng).take(3).map { it * 30 }; val ks = steps(ps); if (ks.any { it > 180 } && ks.count { it % 90 == 0 } <= 1) return Night(ks, plans(ps).minOf(::cost) + 60) }; return Night(listOf(120, 210, 90), plans(listOf(120, 330, 60)).minOf(::cost) + 60) }
            val n = if (grade == 3) 4 else if (grade == 6) 4 else 5
            if (grade >= 6) { repeat(400) { val ps = (6..66).shuffled(rng).take(n).map { it * 5 }; val ks = steps(ps); if (ps.all { it % 30 != 0 } && ps.all { a -> ps.all { b -> a == b || apart(a.toDouble(), b.toDouble()) >= 2.5 * slack } } && ks.all { it in 25..335 && abs(it - 180) >= 10 } && good(ps, 30)) return Night(ks, plans(ps).minOf(::cost), posts = false) }
                return Night(listOf(175, 235, 215, 100), plans(listOf(175, 50, 265, 5)).minOf(::cost), posts = false) }
            repeat(400) { val ps = (1..11).shuffled(rng).take(n).map { it * 30 }; val ks = steps(ps); if (good(ps, 30) && (grade < 5 || ks.any { it % 90 == 0 })) return Night(ks, plans(ps).minOf(::cost), words = if (grade == 5) ks.indices.filter { ks[it] % 90 == 0 }.toSet() else emptySet()) }
            return Night(steps(KNOWN), plans(KNOWN).minOf(::cost)) }
    }
}
/** A frog's call as a problem: the owl starts at the last frog. Post 0 is straight ahead and posts go clockwise. */
internal data class Call(val last: Int, val k: Int, val posts: Boolean) : Ask2() {
    override val family = "stop-there"; override val need = 2; override val guess = if (posts) 1.0 / 11 else 0.0
    val end = (last + k).mod(360)
    override val answer = "$end"
    override val bugAnswers = buildMap { if (last != 0) put(Bug.LEVEL, "${k.mod(360)}"); if (k > 180) put(Bug.SHORT, "${(last + 360 - k).mod(360)}") }
    override val difficulty = (0.15 + 0.2 * offLevel(last.toDouble()) / 45 + (if (k > 180) 0.25 else 0.0) + (if (k % 90 != 0) 0.2 else 0.0) + if (posts) 0.0 else 0.2).coerceIn(0.0, 1.0)
    fun read(at: Double, slack: Double) = if (apart(at, end.toDouble()) <= slack + 1e-9) answer else bugAnswers.values.filter { it != answer }.firstOrNull { apart(at, it.toDouble()) <= slack / 2 } ?: "${at.roundToInt().mod(360)}"
}

// ------------------------------------------------------------------------------------------------ the two transfer tasks

/** Two clocks run between the same hours. [wall] and [wrist] are the lengths of their minute hands in cm. */
internal data class Clocks(val from: Int, val to: Int, val wall: Int, val wrist: Int) { val turn = (to - from).mod(12) * 30
    fun tip(hand: Int) = 2 * PI * hand * turn / 360
    companion object { fun make(rng: Random): Clocks { val f = listOf(12, 1, 2, 11, 10).random(rng); return Clocks(f, (f + listOf(1, 2, 4, 5, 7, 8, 9, 10).random(rng)).let { (it - 1) % 12 + 1 }, 12 + rng.nextInt(5), 1) } } }

/** A bolt turned clockwise by [rights] right angles at a time, mark up at the start. Never a whole number of turns in all, and always more than one. */
internal data class Bolt(val rights: List<Int>) { val sum = rights.sum()
    /** 0 up, 1 right, 2 down, 3 left. */
    val end = sum % 4
    companion object { val SIDES = listOf("up", "right", "down", "left")
        val ALL = (1..3).flatMap { a -> (1..3).map { b -> listOf(4, a, b) } }.filter { it.sum() % 2 == 1 }
        fun make(rng: Random) = Bolt(ALL.random(rng).shuffled(rng)) } }
