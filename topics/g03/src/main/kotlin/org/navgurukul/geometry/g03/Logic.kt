package org.navgurukul.geometry.g03

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Plain Kotlin only: what a tool reads, what each wrong rule would say, and how problems are made.
// Directions are in degrees, anticlockwise from the right, as in core/geo. Sizes of corners are whole degrees.

/** Ids of the wrong rules. They are saved on phones: never rename one. */
internal object Bug {
    const val OTHER = "other-scale"; const val END = "end-mark"; const val TEN = "starts-at-ten"; const val MARKS = "counts-marks"
    const val EDGE = "tool-edge"; const val TENS = "printed-only"; const val BIG = "big-tool"; const val ADDS = "always-adds"
    val ALL = listOf(OTHER, END, TEN, MARKS, EDGE, TENS, BIG, ADDS)
}

/** The small signed step from one direction to another: above 0 is anticlockwise. */
internal fun stepFrom(a: Double, b: Double): Double { val d = norm(b - a); return if (d > 180) d - 360 else d }
/** The short way round between two directions, 0 to 180. */
internal fun apart(a: Double, b: Double) = abs(stepFrom(a, b))
/** Degrees from the nearest level or upright line, 0 to 45. */
internal fun offLevel(d: Double) = norm(d).rem(90.0).let { minOf(it, 90 - it) }

// ---- tools

/**
 * A half-round tool whose first row starts at direction [turn] and runs anticlockwise; the second row starts at the other end and runs back.
 * [first] and [second] say what each row shows in direction [d].
 */
internal data class Tool(val turn: Double) {
    fun first(d: Double) = norm(d - turn + 1e-9).let { if (it > 359.99) 0.0 else it - 1e-9 }.coerceAtLeast(0.0)
    fun second(d: Double) = 180 - first(d)
}
/** How deep the tool's hole sits inside the corner, in tool widths from middle to rim, when someone puts the plastic edge on the point. */
internal const val EDGE_DEEP = 0.12
/** What the second arm crosses when the tool's edge, not its hole, is on the point and the edge lies along the first arm. */
internal fun edgeReading(t: Double): Double { val a = t * PI / 180; val s = EDGE_DEEP * sin(a) + sqrt(1 - EDGE_DEEP * EDGE_DEEP * cos(a) * cos(a)); return atan2(s * sin(a) - EDGE_DEEP, s * cos(a)) * 180 / PI }
/** The nearest number that is printed. */
internal fun nearTen(t: Int) = (t + 5) / 10 * 10
/** 47 as whole slats and thin pleats: "40° + 7° = 47°". */
internal fun inSlats(t: Int): String { val tens = t / 10 * 10; val ones = t % 10; return if (tens == 0) "$ones°" else if (ones == 0) "${tens / 10} × 10° = $t°" else "$tens° + $ones° = $t°" }
internal fun takeAway(r1: Int, r2: Int) = maxOf(r1, r2).let { b -> val s = minOf(r1, r2); "$b° − $s° = ${b - s}°" }

// ---- corners

/** A drawn corner: [t] degrees anticlockwise from its first arm, which points in direction [from]. [a] and [b] are how long the arms are, in dp. */
internal data class Corner(val t: Int, val from: Double = 0.0, val a: Int = 130, val b: Int = 112) {
    val end get() = from + t
    val ps get() = listOf(P.polar(a.toDouble(), from), P.O, P.polar(b.toDouble(), end))
    fun look(others: Int = 0) = Look.of(ps, room = ROOM, others = others, closed = false)
    /** The same corner put into [look]: turned, and with shorter arms when the look is a small one. Its size stays. */
    fun sat(look: Look, rng: Random): Corner { val on = look.posing(ps, rng, closed = false); val k = 1 - 0.45 * look.small
        return copy(from = norm((on(ps[0]) - on(P.O)).dir), a = (a * k).roundToInt().coerceAtLeast(56), b = (b * k).roundToInt().coerceAtLeast(56)) }
    val tilted get() = offLevel(from) / 45
    val uneven get() = abs(a - b) >= 25
    companion object { const val ROOM = 328.0 }
}

// ---- problems

private fun Boolean.by(k: Double) = if (this) k else 0.0

/** A problem of this topic. [need] is how deep it goes: 1 how it looks, 2 what is true, 3 how truths link. [truth] is the answer as a number of degrees. */
internal sealed class Ask3 : Problem {
    abstract val need: Int
    abstract val truth: Int
    override val answer get() = "$truth"
    /** The corner the question is about, or null when nothing is drawn. */
    open val corner: Corner? get() = null
    /** Answers this far off are still a careful reading. */
    open val within: Int get() = 0
    /** An estimate: judged by how good this learner's eye is. */
    open val byEye: Boolean get() = false
    /** How far the picture is turned from the usual level one. */
    open val turned: Double get() = corner?.let { offLevel(it.from) } ?: 0.0
    open val others: Int get() = 0
    open fun sat(look: Look, rng: Random): Ask3 = this
    /** The answer in the form that is reported: a reading next to a wrong rule's number counts as that number. */
    fun told(n: Int): String = if (byEye) "$n" else if (abs(n - truth) <= within) answer else (bugAnswers.entries.firstOrNull { (bug, says) -> abs(says.toInt() - n) <= (if (bug == Bug.TENS) 0 else within) }?.value ?: twin(n) ?: "$n") // only the printed number itself: whoever says one more has read the small marks
    /** The same slip read off the other row. */
    protected open fun twin(n: Int): String? = null
    /** The wrong rule this answer fits, if any, for the words shown afterwards. */
    fun slip(n: Int): String? = told(n).let { g -> bugAnswers.entries.firstOrNull { it.value == g && g != answer }?.key }
    /** Wrong rules whose answer can be told from the truth here. */
    protected fun wrong(vararg says: Pair<String, Int>) = says.filter { abs(it.second - truth) > within && it.second > 0 }.associate { it.first to "${it.second}" }
}

/** No tool: how wide is it? */
internal data class SayIt(val c: Corner) : Ask3() {
    override val family = "say-it"; override val need = 1; override val truth get() = c.t; override val corner get() = c; override val byEye get() = true
    override val bugAnswers get() = emptyMap<String, String>()
    private val far = listOf(0, 45, 90, 135, 180).minOf { abs(c.t - it) }
    override val difficulty get() = (0.05 + 0.3 * far / 22.5 + (c.t > 90).by(0.1) + 0.15 * c.tilted + c.uneven.by(0.1)).coerceIn(0.0, 1.0)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
}

/** A tool lies ready, with one arm on zero. [leftZero]: on the zero of the second row. [bare]: no numbers, only a mark every 15°. */
internal data class ReadTool(val c: Corner, val leftZero: Boolean = false, val bare: Boolean = false) : Ask3() {
    override val family = "read-tool"; override val need = 2; override val truth get() = c.t; override val corner get() = c
    /** Between the longer marks an eye may be one mark off. A tool without numbers is counted, not read. */
    override val within get() = if (bare || c.t % 5 == 0) 0 else 1
    val tool get() = Tool(if (leftZero) c.end - 180 else c.from)
    override val bugAnswers get() = if (bare) wrong(Bug.MARKS to c.t + 15) else wrong(Bug.OTHER to 180 - c.t, Bug.TEN to c.t + 10, Bug.TENS to nearTen(c.t))
    override val difficulty get() = (0.15 + leftZero.by(0.15) + (c.t % 10 != 0).by(0.15) + (c.t % 5 != 0).by(0.1) + (c.t > 90).by(0.1)).coerceIn(0.0, 1.0)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
}

/** The tool lies loose beside the corner. [hole]: its hole was on the point when the answer came, so nobody can blame the plastic edge. */
internal data class LayTool(val c: Corner, val hole: Boolean = false) : Ask3() {
    override val family = "lay-tool"; override val need = 2; override val truth get() = c.t; override val corner get() = c; override val within get() = 1
    override val bugAnswers get() = wrong(Bug.OTHER to 180 - c.t, Bug.TEN to c.t + 10, Bug.TENS to nearTen(c.t), Bug.EDGE to edgeReading(c.t.toDouble()).roundToInt()).filterKeys { it != Bug.EDGE || !hole }
    override val difficulty get() = (0.3 + 0.15 * c.tilted + (c.t % 10 != 0).by(0.15) + (c.t > 90).by(0.1) + (minOf(c.a, c.b) < 90).by(0.1)).coerceIn(0.0, 1.0)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
    companion object { /** On these sizes the four slips and the truth all give clearly different numbers, at least 3° apart. */
        val SIZES = (23..157).filter { t -> val all = (LayTool(Corner(t)).bugAnswers.values.map { it.toInt() } + t).sorted(); all.size == 5 && all.zipWithNext().all { (a, b) -> b - a >= 3 } } }
}

/** A stretch of the first row, from [r1] to [r2], covered by one laying of the tool. */
internal data class Span3(val r1: Int, val r2: Int) { val t get() = r2 - r1 }

/** The tool lies crooked and stays so: neither arm is on zero. With a [second] laying the corner is wider than the piece of tool, and is measured in two parts. [written]: the readings stand there as numbers, so nothing has to be read off. */
internal data class GapRead(val c: Corner, val one: Span3, val second: Span3? = null, val written: Boolean = false) : Ask3() {
    override val family = "gap-read"; override val need = 3; override val truth get() = one.t + (second?.t ?: 0); override val corner get() = c
    val tool get() = Tool(c.from - one.r1)
    /** An eye may be one small mark off at each arm. On the longer marks, or with the numbers written out, it is not. */
    override val within get() = if (written || listOf(one, second ?: one).all { it.r1 % 5 == 0 && it.r2 % 5 == 0 }) 0 else 2
    /** Where the tool lies for the second part. */
    val tool2 get() = second?.let { Tool(c.from + one.t - it.r1) }
    override val bugAnswers get() = if (second != null) wrong(Bug.END to one.r2 + second.r2) else wrong(Bug.END to one.r2, Bug.OTHER to abs(180 - one.r1 - one.r2))
    override fun twin(n: Int) = if (second == null && abs(n - (180 - one.r1)) <= within) "${one.r2}" else null
    override val difficulty get() = (0.45 + (one.r1 % 5 != 0 || one.r2 % 5 != 0).by(0.1) + (truth > 90).by(0.1) + (second != null).by(0.2)).coerceIn(0.0, 1.0)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
}

/** Draw a corner of this size on the arm that is there. [way]: 1 opens anticlockwise, −1 clockwise. [eye]: no tool. [fan]: open a paper fan without numbers this far, by its slats and pleats. */
internal data class DrawIt(val c: Corner, val way: Int = 1, val eye: Boolean = false, val fan: Boolean = false) : Ask3() {
    override val family = "draw-it"; override val need = 2; override val truth get() = c.t; override val corner get() = c; override val byEye get() = eye; override val within get() = if (fan) 1 else 2
    /** The direction of the arm that is given. */
    val arm get() = if (way > 0) c.from else c.end
    val tool get() = Tool(if (way > 0) arm else arm - 180)
    /** By eye there is no row to misread, so nothing can be said about one. A fan has no other row. */
    override val bugAnswers get() = if (eye) emptyMap() else if (fan) wrong(Bug.TEN to c.t - 10, Bug.TENS to nearTen(c.t)) else wrong(Bug.OTHER to 180 - c.t, Bug.TEN to c.t - 10, Bug.TENS to nearTen(c.t))
    override val difficulty get() = (0.25 + eye.by(0.15) + 0.15 * offLevel(arm) / 45 + (c.t > 90).by(0.1) + (way < 0).by(0.1)).coerceIn(0.0, 1.0)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
}

/** Draw a corner with a piece of tool that lost its zero: the first arm lies at mark [r1], so the second belongs at [r1] + the size. */
internal data class PieceDraw(val c: Corner, val r1: Int) : Ask3() {
    override val family = "draw-it"; override val need = 3; override val truth get() = c.t; override val corner get() = c; override val within get() = 2
    val tool get() = Tool(c.from - r1)
    /** Someone who puts the arm at the mark with the corner's own number draws only what lies between the two marks. */
    override val bugAnswers get() = wrong(Bug.END to abs(c.t - r1))
    override val difficulty get() = 0.6
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng))
}

/** A page corner, folded until [n] equal layers lie on each other. How wide is it now? */
internal data class Layers(val n: Int, val from: Double = 0.0) : Ask3() {
    override val family = "share-corner"; override val need = 2; override val truth get() = 90 / n; override val corner get() = Corner(truth, from, 128, 128)
    override val bugAnswers get() = emptyMap<String, String>()
    override val difficulty get() = 0.4
    companion object { /** How many layers paper can really be folded into, in halves and thirds, for a whole number of degrees. */ val SIZES = listOf(6, 9) }
}

/** Corners side by side. [missing] is the part to find, or null to ask for the whole. */
internal data class ShareCorner(val parts: List<Int>, val missing: Int? = null, val drawn: Boolean = true, val from: Double = 0.0) : Ask3() {
    override val family = "share-corner"; override val need = 2; val whole get() = parts.sum()
    override val truth get() = if (missing == null) whole else parts[missing]
    override val corner get() = if (drawn) Corner(whole, from, 128, 128) else null
    val shown get() = parts.filterIndexed { i, _ -> i != missing }
    override val bugAnswers get() = if (missing == null) emptyMap() else wrong(Bug.ADDS to whole + shown.sum())
    override val difficulty get() = (0.2 + 0.1 * (parts.size - 2) + (missing != null).by(0.2) + (!drawn).by(0.1)).coerceIn(0.0, 1.0)
    override val others get() = parts.size - 1
    override fun sat(look: Look, rng: Random) = corner?.let { copy(from = it.sat(look, rng).from) } ?: this
}

/** Corners of [a] and [b] degrees lie over each other inside a whole of [w]. Asks for the shared part, or for the whole. */
internal data class Overlap(val a: Int, val b: Int, val w: Int, val askWhole: Boolean = false, val drawn: Boolean = true, val from: Double = 0.0) : Ask3() {
    override val family = "overlap"; override val need = 3; val shared get() = a + b - w
    override val truth get() = if (askWhole) w else shared
    override val corner get() = if (drawn) Corner(w, from, 128, 128) else null
    override val bugAnswers get() = wrong(Bug.ADDS to a + b)
    override val difficulty get() = (0.65 + (!drawn).by(0.15) + askWhole.by(0.1)).coerceIn(0.0, 1.0)
    override val others get() = 2
    override fun sat(look: Look, rng: Random) = corner?.let { copy(from = it.sat(look, rng).from) } ?: this
}

/** One corner, two tools: the second is [k] times as wide. */
internal data class TwoTools(val c: Corner, val k: Double) : Ask3() {
    override val family = "two-tools"; override val need = 2; override val truth get() = c.t; override val corner get() = c
    override val bugAnswers get() = wrong(Bug.BIG to (k * c.t).roundToInt())
    override val difficulty get() = 0.3 + (k == 2.0).by(0.1)
    override fun sat(look: Look, rng: Random) = copy(c = c.sat(look, rng).copy(a = c.a, b = c.b))
}

internal object Make {
    private fun IntRange.of5(rng: Random) = (first + 4) / 5 * 5 + 5 * rng.nextInt((last - (first + 4) / 5 * 5) / 5 + 1)
    /** Unequal arms, long enough to be seen as arms. */
    private fun arms(rng: Random, lo: Int = 90, hi: Int = 150): Pair<Int, Int> { val x = rng.nextInt(lo, hi + 1); val y = rng.nextInt(lo, hi + 1); return if (abs(x - y) < 12) hi to lo + 10 else x to y }
    fun corner(rng: Random, t: Int, lo: Int = 90, hi: Int = 150): Corner { val (a, b) = arms(rng, lo, hi); return Corner(t, rng.nextInt(360).toDouble(), a, b) }

    fun say(rng: Random) = SayIt(corner(rng, rng.nextInt(10, 171)))
    /** Arms long enough to cross the rim of the tool. */
    fun read(rng: Random, bare: Boolean = rng.nextInt(5) == 0): ReadTool { while (true) { val t = if (bare) 15 * rng.nextInt(2, 11) else if (rng.nextInt(3) == 0) 5 * rng.nextInt(3, 34) else rng.nextInt(15, 166)
        // One mark beside a printed number, nobody can tell a careful reading from that number.
        if (t !in 80..100 && t % 10 != 1 && t % 10 != 9) return ReadTool(corner(rng, t, 142, 154), !bare && rng.nextBoolean(), bare) } }
    fun lay(rng: Random): LayTool = LayTool(corner(rng, LayTool.SIZES.random(rng), if (rng.nextInt(3) == 0) 60 else 116, 150))
    /** Whether the truth and both wrong readings are at least 8° apart from each other. */
    fun clear(s: Span3): Boolean { val x = s.t; val y = s.r2; val z = abs(180 - s.r1 - s.r2); return abs(x - y) >= 8 && abs(x - z) >= 8 && abs(y - z) >= 8 && z > 0 }
    fun span(rng: Random, fives: Boolean = false, r1: IntRange = 10..140, r2: Int = 170): Span3 { while (true) { val a = if (fives) r1.of5(rng) else r1.random(rng); if (a + 20 > r2) continue; val b = if (fives) (a + 20..r2).of5(rng) else rng.nextInt(a + 20, r2 + 1); val s = Span3(a, b); if (b <= r2 && clear(s)) return s } }
    /** A crooked laying for three people: no number on the tool, and no two at one arm, gives anybody's answer by chance. */
    fun three(rng: Random): Span3 { while (true) { val s = span(rng, fives = true); if (s.t in 35..110 && s.r2 <= 160 && lone(s)) return s } }
    fun lone(s: Span3): Boolean { val says = setOf(s.t, s.r2, abs(180 - s.r1 - s.r2)); return listOf(s.r1, 180 - s.r1, 180 - s.r2, abs(180 - 2 * s.r1), abs(180 - 2 * s.r2)).none { it in says } }
    /** A corner to draw with the broken piece. Both its own number and the right mark are on the piece, so both can be tried, and no arm on the wrong side of the first one gives the same slip. */
    fun piece(rng: Random): PieceDraw { val r1 = 5 * rng.nextInt(7, 11); val t = 5 * rng.nextInt(r1 / 5 + 4, (120 - r1) / 5 + 1); return PieceDraw(Corner(t, rng.nextInt(360).toDouble(), 156, 150), r1) }
    fun gap(rng: Random, fives: Boolean = rng.nextBoolean(), parts: Int = if (rng.nextInt(3) == 0) 2 else 1): GapRead { if (parts == 1) { val s = span(rng, fives); return GapRead(corner(rng, s.t, 142, 154), s) }
        while (true) { val s = span(rng, fives, 35..80, 120); val u = span(rng, fives, 35..80, 120); val t = s.t + u.t; if (t in 90..165 && t > 85) return GapRead(corner(rng, t, 142, 154), s, u) } }
    fun draw(rng: Random, eye: Boolean = rng.nextBoolean()): DrawIt { while (true) { val t = rng.nextInt(20, 161); if (t !in 80..100) return DrawIt(corner(rng, t, 142, 150), if (rng.nextBoolean()) 1 else -1, eye) } }
    fun share(rng: Random, n: Int = rng.nextInt(2, 5), missing: Boolean = rng.nextBoolean(), drawn: Boolean = rng.nextInt(3) > 0): ShareCorner { while (true) { val ps = List(n) { rng.nextInt(15, 90) }; if (ps.sum() in 45..175) return ShareCorner(ps, if (missing) rng.nextInt(n) else null, drawn, rng.nextInt(360).toDouble()) } }
    fun overlap(rng: Random, askWhole: Boolean = rng.nextBoolean(), drawn: Boolean = rng.nextInt(3) > 0): Overlap { while (true) { val o = rng.nextInt(15, 60); val x = rng.nextInt(15, 80); val y = rng.nextInt(15, 80); if (x + y + o <= 180) return Overlap(x + o, y + o, x + y + o, askWhole, drawn, rng.nextInt(360).toDouble()) } }
    fun two(rng: Random, k: Double = if (rng.nextBoolean()) 2.0 else 1.5): TwoTools = TwoTools(corner(rng, 2 * rng.nextInt(10, 41), 146, 152), k)

    private val all: List<Pair<ClosedFloatingPointRange<Double>, (Random) -> Ask3>> = listOf(
        0.05..0.80 to ::say, 0.15..0.80 to { r -> read(r) }, 0.30..0.80 to ::lay, 0.45..0.85 to { r -> gap(r) }, 0.25..0.75 to { r -> draw(r) }, 0.20..0.70 to { r -> share(r) }, 0.65..0.90 to { r -> overlap(r) }, 0.30..0.40 to { r -> two(r) })
    /** A problem close to the wanted difficulty, from any family that reaches it. */
    fun near(rng: Random, want: Double): Ask3 { val w = want.coerceIn(0.12, 0.9); val fit = all.filter { w in it.first.start - 0.08..it.first.endInclusive + 0.08 }; val make = fit.random(rng).second
        return List(80) { make(rng) }.sortedBy { abs(it.difficulty - want) }.take(4).random(rng) }
}

// ---- what an eye does

/** Whether an estimate may be called close. Less is close in a thin corner, or in one that is almost straight. */
internal fun close(n: Int, t: Int) = abs(n - t) <= (0.1 * (minOf(t, 180 - t) + 10)).coerceIn(2.0, 6.0)

/** One corner judged by eye. */
internal data class Seen(val truth: Int, val said: Int) { val off get() = said - truth }
/** How far this eye leans, on average, for narrow corners (below 90°) and for wide ones: above 0 is too big. */
internal data class Habit(val narrow: Double?, val wide: Double?, val miss: Double) {
    val say: String get() { val n = narrow ?: 0.0; val w = wide ?: 0.0; val big = 3.0
        return when { n >= big && w <= -big -> "You see narrow corners as 'wider' and wide corners as 'narrower'."
            n <= -big && w >= big -> "You see narrow corners as 'narrower' and wide corners as 'wider'."
            n >= big && w >= big -> "You see most corners as 'wider' than they are."
            n <= -big && w <= -big -> "You see most corners as 'narrower' than they are."
            n >= big -> "You see narrow corners as 'wider' than they are."
            n <= -big -> "You see narrow corners as 'narrower' than they are."
            w <= -big -> "You see wide corners as 'narrower' than they are."
            w >= big -> "You see wide corners as 'wider' than they are."
            else -> "Your eye does not lean to either side." } }
    companion object { fun of(all: List<Seen>): Habit { fun mean(xs: List<Seen>) = if (xs.isEmpty()) null else xs.sumOf { it.off }.toDouble() / xs.size
        return Habit(mean(all.filter { it.truth < 90 }), mean(all.filter { it.truth > 90 }), all.sumOf { abs(it.off) }.toDouble() / all.size.coerceAtLeast(1)) } }
}

// ---- proof of learning

/** A crane's log: the arm starts at mark [start], swings up to [top], and comes back [back]. */
internal data class Crane(val start: Int, val top: Int, val back: Int) {
    val stop get() = top - back
    val turned get() = top - start + back
    val between get() = stop - start
    /** Both questions as problems of the nearest families. */
    val all get() = ShareCorner(listOf(top - start, back), null, false)
    val gap get() = GapRead(Corner(between), Span3(start, stop))
    companion object { fun make(rng: Random): Crane { while (true) { val c = Crane(5 * rng.nextInt(3, 13), 5 * rng.nextInt(24, 35), 5 * rng.nextInt(6, 15)); if (c.between >= 30 && c.back % 10 == 0 && Make.clear(Span3(c.start, c.stop)) && c.stop != 90) return c } } }
}

/** Two flat plastic triangles: 30-60-90 and 45-45-90. Which corners can one of each make, side by side or one over the other? */
internal object Plastic {
    val ONE = listOf(30, 60, 90); val TWO = listOf(45, 90)
    /** Every way to make [t]: the corners used, and whether they lie side by side. */
    fun ways(t: Int): List<Triple<Int, Int, Boolean>> = ONE.flatMap { a -> TWO.flatMap { b -> listOf(Triple(a, b, true), Triple(a, b, false)) } }.filter { (a, b, beside) -> t > 0 && t == if (beside) a + b else abs(a - b) }
    val can = (1..180).filter { ways(it).isNotEmpty() }
    /** Four sizes to judge: one only an overlap makes, some that lying side by side makes, and one or two that nothing makes. */
    fun riddle(rng: Random): List<Int> = (listOf(15) + listOf(75, 105, 120, 135, 150).shuffled(rng).take(if (rng.nextBoolean()) 2 else 1)).let { yes -> (yes + listOf(20, 40, 65, 80, 100, 110, 125, 140).shuffled(rng).take(4 - yes.size)).shuffled(rng) }
    fun text(xs: Collection<Int>) = xs.sorted().joinToString(",").ifEmpty { "none" }
}
/** The plastic triangles as an answer to report: which of [sizes] can be made. */
internal data class PlasticAsk(val sizes: List<Int>) : Problem {
    override val family = "share-corner"; override val difficulty = 0.7
    override val answer = Plastic.text(sizes.filter { it in Plastic.can })
    /** Someone who only ever adds never finds the ones that need an overlap. */
    override val bugAnswers = mapOf(Bug.ADDS to Plastic.text(sizes.filter { s -> Plastic.ways(s).any { it.third } })).filter { it.value != answer }
}
