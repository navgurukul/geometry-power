package org.navgurukul.geometry.g10

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Pure rules: the hanging bar, the problems and what each wrong rule makes of them. The train is in Track.kt, the pegs in PegRules.kt.

internal object Bug {
    const val BOTTOM = "bottom-two"; const val MEETS = "meets-pair"; const val SHARE = "no-sharing"; const val ONE = "one-answer"
    const val ROOF = "roof-only"; const val THREE = "three-not-two"; const val MIDDLE = "height-middle"; const val CARRY = "carry-over"
    val ALL = listOf(BOTTOM, MEETS, SHARE, ONE, ROOF, THREE, MIDDLE, CARRY)
}
internal object Fam {
    const val MATCH = "match-pair"; const val FILL = "fill-corner"; const val BOTH = "both-cases"; const val ISIT = "is-it"
    const val TOP = "from-top"; const val TWO = "two-in-one"; const val MARK = "mark-launch"; const val OFTEN = "how-often"
    val ALL = listOf(MATCH, FILL, BOTH, ISIT, TOP, TWO, MARK, OFTEN)
}

internal fun sinOf(deg: Double) = sin(deg * PI / 180)
internal fun cosOf(deg: Double) = cos(deg * PI / 180)
internal fun tanOf(deg: Double) = sinOf(deg) / cosOf(deg)

// ---------------------------------------------------------------------------------------------------- shapes

/**
 * A bar of even weight on two ropes from one hook, at rest. The hook A is at 0, 0 and y goes up. Whatever the ropes, the middle M of the bar
 * hangs straight below the hook, so AM is upright and as long as Apollonius says.
 */
internal class Hung(val ab: Double, val ac: Double, val bar: Double) {
    val drop = sqrt(max(0.0, (2 * ab * ab + 2 * ac * ac - bar * bar) / 4))
    private val t = acos(((drop * drop + bar * bar / 4 - ab * ab) / (drop * bar)).coerceIn(-1.0, 1.0))
    val a = P.O; val m = P(0.0, -drop); val b = m + P(-sin(t), cos(t)) * (bar / 2); val c = m + P(sin(t), -cos(t)) * (bar / 2)
    val ps = listOf(a, b, c)
    /** Whole degrees at A, B and C. The two at the bar are rounded and the top gets the rest, so they always make 180. */
    val deg: List<Int> = wholes(ps)
    /** How far the bar slants, in degrees; above 0 when B is the higher end. */
    val slant get() = 90 - t * 180 / PI
    /** How far from B each string from the hook reaches the bar. */
    val mid get() = bar / 2
    val square get() = (ab * ab + bar * bar - ac * ac) / (2 * bar)
    val halving get() = bar * ab / (ab + ac)
    fun on(fromB: Double) = b + (c - b) * (fromB / bar)
    val level get() = ab == ac
}

/** The three strings of a hanging bar, from B to C: which rule each keeps (0 to the middle, 1 square-on, 2 halving the corner at the hook) and how far from B it lands. */
internal fun fanned(h: Hung): List<Pair<Int, Double>> = listOf(0 to h.mid, 1 to h.square, 2 to h.halving).sortedBy { it.second }
/** The two parts of the corner at the hook when a string lands [x] from B. */
internal fun partsAt(h: Hung, x: Double): Pair<Int, Int> { val e = h.on(x); return angle(h.b, h.a, e).roundToInt() to angle(e, h.a, h.c).roundToInt() }
/** The sharper of the two corners that string makes with the bar. */
internal fun barAt(h: Hung, x: Double): Int { val t = angle(h.a, h.on(x), if (x > 0.5) h.b else h.c); return min(t, 180 - t).roundToInt() }

/** Whole degrees at the three points: the second and third are rounded, the first gets the rest. */
internal fun wholes(ps: List<P>): List<Int> { val b = angle(ps[0], ps[1], ps[2]).roundToInt(); val c = angle(ps[0], ps[2], ps[1]).roundToInt(); return listOf(180 - b - c, b, c) }

/** Two equal sides from the first point, [apex] degrees apart, the odd side level below. The longest side is [size]. */
internal fun iso(apex: Double, size: Double = 200.0): List<P> { val half = sinOf(apex / 2); val leg = size / max(1.0, 2 * half); return listOf(P(0.0, leg * cosOf(apex / 2)), P(-leg * half, 0.0), P(leg * half, 0.0)) }
/** The triangle ABC with these corners at B and C, BC level at the bottom, longest side [size]. */
internal fun tri(b: Double, c: Double, size: Double = 200.0): List<P> { val a = 180 - b - c; val k = size / max(sinOf(a), max(sinOf(b), sinOf(c))); return listOf(P.polar(k * sinOf(c), b), P.O, P(k * sinOf(a), 0.0)) }
/** The triangle ABC from its sides, BC level at the bottom. */
internal fun bySides(ab: Double, ac: Double, bc: Double): List<P> { val x = (ab * ab + bc * bc - ac * ac) / (2 * bc); return listOf(P(x, sqrt(max(0.0, ab * ab - x * x))), P.O, P(bc, 0.0)) }

/** Which two points lie lowest on the page, or null when nobody could say. */
internal fun lowest(ps: List<P>): Pair<Int, Int>? { val by = ps.indices.sortedBy { ps[it].y }; val tall = ps[by[2]].y - ps[by[0]].y; return if (ps[by[2]].y - ps[by[1]].y < 0.06 * tall) null else min(by[0], by[1]) to max(by[0], by[1]) }
/** Someone who only knows roofs: the side facing point [i] lies within 10° of level, and the point is above it. */
internal fun roof(ps: List<P>, i: Int): Boolean { val a = ps[i]; val b = ps[(i + 1) % 3]; val c = ps[(i + 2) % 3]; val d = (c - b).dir % 180; return min(d, 180 - d) <= 10.0 && a.y > max(b.y, c.y) }

private fun sorted(a: Char, b: Char) = "${minOf(a, b)}${maxOf(a, b)}"
/** Corners as they are reported: "B C". */
internal fun cornersText(names: Iterable<Char>) = names.sorted().joinToString(" ").ifEmpty { "none" }
/** Sides as they are reported: "AB AC", or "none". */
internal fun sidesText(sides: Iterable<String>) = sides.map { sorted(it[0], it[1]) }.sorted().joinToString(" ").ifEmpty { "none" }
/** The side facing point [i]. */
internal fun facing(names: String, i: Int) = sorted(names[(i + 1) % 3], names[(i + 2) % 3])

// ---------------------------------------------------------------------------------------------------- problems

private fun texts(vararg bugs: Pair<String, Any?>) = bugs.filter { it.second != null }.associate { it.first to "${it.second}" }
private fun fives(vararg n: Int) = n.all { it % 5 == 0 }
private fun Boolean.x(d: Double) = if (this) d else 0.0

/** One question, its answer, and what each wrong rule would say. */
internal sealed class Q(final override val family: String, d: Double, truth: Any, bugs: Map<String, String>) : Problem {
    final override val difficulty = d.coerceIn(0.0, 1.0); final override val answer = "$truth"; final override val bugAnswers = bugs.filterValues { it != "$truth" }
    /** How deep one must think, 1 to 4. */
    abstract val stage: Int
    abstract fun say(depth: Int): String
    /** One short line that shows the answer. */
    abstract val sum: String
    abstract val hints: List<String>
}
/** A question about a figure on the page. [ps] is where it really sits, because some wrong rules look only at that. */
internal sealed class Sat(family: String, d: Double, truth: Any, bugs: Map<String, String>, val ps: List<P>) : Q(family, d, truth, bugs) { /** The same question, turned. */ abstract fun at(ps: List<P>): Sat; abstract val tilt: Double
    /** A real thing that must not be turned: nobody hangs a shop sign on its side. */ open val stands: Boolean get() = false }

/** Two sides carry marks: which corners match? Or, with [arcs], two corners do: which sides? The first point is where the matching sides meet. */
internal class MatchPair(val apex: Int, val arcs: Boolean, override val tilt: Double, val names: String, ps: List<P> = iso(apex.toDouble()), private val met: String? = null) : Sat(Fam.MATCH,
    0.05 + 0.30 * tilt + arcs.x(0.15) + (apex > 90).x(0.10), if (arcs) sidesText(listOf(facing(names, 1), facing(names, 2))) else cornersText(names.drop(1).toList()),
    lowest(ps).let { low -> if (arcs) texts(Bug.BOTTOM to low?.let { (i, j) -> val top = 3 - i - j; sidesText((0..2).filter { it != top }.map { facing(names, it) }) })
        else texts(Bug.BOTTOM to low?.let { (i, j) -> cornersText(listOf(names[i], names[j])) }, Bug.MEETS to (met ?: cornersText(listOf(names[0], names[if (ps[1].y <= ps[2].y) 1 else 2])))) }, ps) {
    override val stage = if (arcs) 2 else 1
    override fun at(ps: List<P>) = MatchPair(apex, arcs, tilt, names, ps, met)
    /** Either corner may be paired with the odd one: the wrong rule is the same. */
    fun heard(given: String) = if (!arcs && names[0] in given && given.length == 3) MatchPair(apex, arcs, tilt, names, ps, given) else this
    override fun say(depth: Int) = if (arcs) (if (depth <= 1) "Two corners match. Which two 'sides' must match?" else "Two corners wear the same mark. Tap the two 'sides' that must match.") else if (depth <= 1) "Two sides match. Which two 'corners' match?" else "Two sides wear the same mark. Tap the two 'corners' that must match."
    override val sum get() = if (arcs) "∠${names[1]} = ∠${names[2]}, so ${side(2)} = ${side(1)}" else "${side(2)} = ${side(1)}, so ∠${names[1]} = ∠${names[2]}"
    /** The side facing point [i], named from the corner where the matching sides meet. */
    fun side(i: Int) = "${names[0]}${names[3 - i]}"
    override val hints get() = if (arcs) listOf("Which two corners wear the same mark?", "Look straight across from each.", "Would it look the same from behind?") else listOf("Which two sides wear the same mark?", "Look straight across from each.", "Would it look the same from behind?")
}
/** One corner of a triangle with two matching sides is told. [top]: the told corner lies between the matching sides. A [story] is about a real thing from [life], which stands the way such a thing stands. */
internal class FillCorner(val top: Boolean, val x: Int, override val tilt: Double, val story: String? = null, ps: List<P> = iso((if (top) x else 180 - 2 * x).toDouble()), val life: Life? = null) : Sat(Fam.FILL,
    0.15 + top.x(0.15) + (!fives(x)).x(0.10) + 0.15 * tilt, if (top) (180 - x) / 2 else 180 - 2 * x, texts(Bug.MEETS to x, Bug.SHARE to 180 - x), ps) {
    val apex = if (top) x else 180 - 2 * x; val base = (180 - apex) / 2; override val stage = 2
    override val stands get() = life != null && life != Life.COOKING
    override fun at(ps: List<P>) = FillCorner(top, x, tilt, story, ps, life)
    override fun say(depth: Int) = story ?: if (depth <= 1) "The marked sides are the same length. How big is the corner '?'" else "How many degrees is the corner marked '?'"
    override val sum get() = if (top) "(180° − $x°) ÷ 2 = $base°" else "180° − $x° − $x° = $apex°"
    override val hints get() = listOf("The marked sides meet at the odd corner.", if (top) "What is left of 180°? How many share it?" else "How many corners of $x° are there?", "Do all three make 180°?")
}
/** More than one triangle may fit: every way counts. */
internal sealed class Both(d: Double, truth: String, bugs: Map<String, String>) : Q(Fam.BOTH, d, truth, bugs) { /** Whoever is content with one way stops at one, whichever that is: the wrong idea is the same. */ abstract fun heard(given: String): Both }
/** Two sides match and one corner is told, but not which. */
internal class BothCorners(val x: Int, private val one: String? = null) : Both( 0.40 + (x >= 90).x(0.15) + (!fives(x)).x(0.10), waysText(ways(x)), texts(Bug.ONE to (one ?: waysText(listOf(ways(x)[0]))))) {
    val all = ways(x); override val stage = 3
    override fun heard(given: String) = if (all.any { waysText(listOf(it)) == given }) BothCorners(x, given) else this
    override fun say(depth: Int) = "Two sides match, and 'one' corner is $x°. How big are the other two?"
    override val sum get() = all.joinToString("   or   ") { w -> w.joinToString(" and ") { "$it°" } }
    override val hints get() = listOf("Is it the odd corner, or one of the pair?", "Try $x° at the hook, then at an end.", "Do all three make 180°?")
    companion object {
        /** The told corner as the odd one first; then as one of the pair, when two of it leave room for a third. */
        fun ways(x: Int): List<List<Int>> = listOf(listOf((180 - x) / 2, (180 - x) / 2)) + if (x < 90) listOf(listOf(min(x, 180 - 2 * x), max(x, 180 - 2 * x))) else emptyList()
        fun waysText(w: List<List<Int>>) = w.map { it.sorted().joinToString("+") }.distinct().sorted().joinToString(" or ")
    }
}
/** Two sides match, one side is [p] and another is [q]. How long can it be all round? */
internal class BothSides(val p: Int, val q: Int, private val one: String? = null) : Both(0.50 + (!fives(p, q)).x(0.10), BothCorners.waysText(listOf(listOf(2 * p + q), listOf(p + 2 * q))), texts(Bug.ONE to (one ?: "${2 * p + q}"))) {
    override val stage = 3
    override fun heard(given: String) = if (given == "${2 * p + q}" || given == "${p + 2 * q}") BothSides(p, q, given) else this
    override fun say(depth: Int) = "Two sides match. One is $p m, another $q m: how far is it 'all round'?"
    override val sum get() = "$p + $p + $q = ${2 * p + q}   or   $p + $q + $q = ${p + 2 * q}"
    override val hints get() = listOf("Which side comes twice?", "Could the 'other' length come twice instead?", "Do your three sides close up?")
}
/** Two corners are told. Which sides match, if any? */
internal class IsIt(val b: Int, val c: Int, override val tilt: Double, val names: String, ps: List<P> = tri(b.toDouble(), c.toDouble()), private val two: String? = null) : Sat(Fam.ISIT, 0.25 + (b != c && (180 - 2 * b == c || 180 - 2 * c == b)).x(0.15) + (b != c && 180 - 2 * b != c && 180 - 2 * c != b).x(0.10) + (b == 60 && c == 60).x(0.15) + 0.10 * tilt,
    sidesText(matched(b, c, names)), if (b == 60 && c == 60) texts(Bug.THREE to (two ?: sidesText(listOf(facing(names, 1), facing(names, 2)))), Bug.ROOF to roofs(ps, b, c, names)) else texts(Bug.ROOF to roofs(ps, b, c, names)), ps) {
    val a = 180 - b - c; val deg get() = listOf(a, b, c); val sides = matched(b, c, names); override val stage = if (b != c && sides.isNotEmpty()) 3 else 2
    override fun at(ps: List<P>) = IsIt(b, c, tilt, names, ps, two)
    /** All three match. Whoever is sure that it must be just two stops at two, whichever two those are. */
    fun heard(given: String) = if (sides.size == 3 && given.length == 5) IsIt(b, c, tilt, names, ps, given) else this
    override fun say(depth: Int) = "Tap 'every' side that matches another side. Or say that none do."
    override val sum get() = "$b° + $c° + $a° = 180°"
    override val hints get() = listOf("How big is the third corner?", "Which corners are the same size?", "Look straight across from each of them.")
    companion object {
        /** Sides that face corners of the same size. */
        fun matched(b: Int, c: Int, names: String): List<String> { val d = listOf(180 - b - c, b, c); return (0..2).filter { i -> (0..2).any { it != i && d[it] == d[i] } }.map { facing(names, it) } }
        /** What someone sees who only knows roofs: the matching pair counts when it leans on a level side. */
        fun roofs(ps: List<P>, b: Int, c: Int, names: String): String { val d = listOf(180 - b - c, b, c); val i = (0..2).firstOrNull { d[(it + 1) % 3] == d[(it + 2) % 3] && roof(ps, it) } ?: return "none"; return sidesText(listOf(facing(names, (i + 1) % 3), facing(names, (i + 2) % 3))) }
    }
}
internal enum class Line3(val words: String) { MID("goes to the 'middle'"), SQUARE("meets BC 'square-on'"), HALF("'halves' corner A") }
/** A line from A to the side BC. [ask]: where it lands, how far from B, at what angle, or how big half of A is. Lengths in cm. */
internal class FromTop(val line: Line3, val ask: Ask, val p: Int, val q: Int, val bc: Int, val apex: Int, override val tilt: Double, ps: List<P> = if (p == q) iso(apex.toDouble()) else bySides(p.toDouble(), q.toDouble(), bc.toDouble())) : Sat(Fam.TOP,
    0.25 + (p != q).x(0.15) + (line == Line3.HALF).x(0.10) + (ask != Ask.WHERE).x(0.15) + 0.10 * tilt, when (ask) { Ask.WHERE -> spot(line, p, q); Ask.FAR -> bc / 2; Ask.ANGLE -> 90; Ask.HALF -> apex / 2 },
    if (ask == Ask.WHERE && line != Line3.MID && p != q) texts(Bug.MIDDLE to "middle") else emptyMap(), ps) {
    enum class Ask { WHERE, FAR, ANGLE, HALF }
    val even = p == q; override val stage = if (even && ask != Ask.WHERE) 3 else 2
    override fun at(ps: List<P>) = FromTop(line, ask, p, q, bc, apex, tilt, ps)
    override fun say(depth: Int) = when (ask) { Ask.WHERE -> "This string ${line.words}. Slide it to where it lands."; Ask.FAR -> "This string ${line.words}. How far from B does it land?"; Ask.ANGLE -> "This string ${line.words}. At what angle does it meet BC?"; Ask.HALF -> "This string ${line.words}. How big is its corner with AB?" }
    /** Where the string really lands on the figure. */
    fun land(ps: List<P>): P = land(line, ps)
    override val sum get() = when (ask) { Ask.WHERE -> if (even) "AB = AC: all three strings are one" else if (line == Line3.MID) "the middle is the middle" else if (p < q) "nearer B, by the shorter side" else "nearer C, by the shorter side"; Ask.FAR -> "$bc ÷ 2 = ${bc / 2}"; Ask.ANGLE -> "180° ÷ 2 = 90°"; Ask.HALF -> "$apex° ÷ 2 = ${apex / 2}°" }
    override val hints get() = if (even) listOf("Do two sides match here?", "Would it look the same from behind?", "Then the three strings are 'one' line.") else listOf("Is AB as long as AC?", "Which end of BC is nearer to A?", "Does it go to the middle, or beside it?")
    companion object {
        fun land(line: Line3, ps: List<P>): P { val (a, b, c) = ps; return when (line) { Line3.MID -> (b + c) / 2.0; Line3.SQUARE -> foot(a, b, c); Line3.HALF -> { val p = a far b; val q = a far c; b + (c - b) * (p / (p + q)) } } }
        /** What a place on BC says, [t] of the way from B: the middle has a small catch, so nobody misses it by a hair. */
        fun said(t: Double) = if (t == 0.5) "middle" else if (t < 0.5) "near B" else "near C"
        const val CATCH = 0.035
        fun spot(line: Line3, p: Int, q: Int) = if (line == Line3.MID || p == q) "middle" else if (p < q) "near B" else "near C"
    }
}
/** D lies on BC, and AD = BD = AC. Only the corner B is told. */
internal class TwoInOne(val x: Int, val ask: Ask, override val tilt: Double, ps: List<P> = shape(x.toDouble())) : Sat(Fam.TWO, 0.50 + (ask == Ask.DAC).x(0.10) + (ask == Ask.BAC).x(0.15) + (!fives(x)).x(0.10) + 0.10 * tilt,
    when (ask) { Ask.ADC -> 2 * x; Ask.DAC -> 180 - 4 * x; Ask.BAC -> 180 - 3 * x }, if (ask == Ask.ADC) texts(Bug.MEETS to 180 - x) else emptyMap(), ps) {
    enum class Ask(val corner: String) { ADC("ADC"), DAC("DAC"), BAC("BAC") }
    override val stage = 3
    override fun at(ps: List<P>) = TwoInOne(x, ask, tilt, ps)
    override fun say(depth: Int) = "Three sticks are the same length. How big is ∠${ask.corner}?"
    /** Every step on the way, in order: a corner and its size. */
    val steps: List<Pair<String, Int>> get() = listOf("BAD" to x, "ADC" to 2 * x) + when (ask) { Ask.ADC -> emptyList(); Ask.DAC -> listOf("ACD" to 2 * x, "DAC" to 180 - 4 * x); Ask.BAC -> listOf("ACD" to 2 * x, "BAC" to 180 - 3 * x) }
    override val sum get() = when (ask) { Ask.ADC -> "$x° + $x° = ${2 * x}°"; Ask.DAC -> "180° − ${2 * x}° − ${2 * x}° = ${180 - 4 * x}°"; Ask.BAC -> "180° − $x° − ${2 * x}° = ${180 - 3 * x}°" }
    override val hints get() = listOf("Look at one small triangle at a time.", "In triangle ABD, which two corners match?", "∠ADC is as big as ∠ABD and ∠BAD together.")
    companion object { /** A, B, C, D with BD = AD = AC = 100. */ fun shape(x: Double): List<P> { val d = P(100.0, 0.0); return listOf(d + P.polar(100.0, 2 * x), P.O, d + P(200 * cosOf(2 * x), 0.0), d) } }
}
/** From the train: when the lamp stood at [m], a mark was made. Launch when the run since then equals the way to the lamp, or, [waiting], when it equals the way from the mark. */
internal class MarkLaunch(val m: Int, val waiting: Boolean, val chart: Boolean = true) : Q(Fam.MARK, 0.45 + waiting.x(0.15) + (!chart).x(0.10) + (!fives(m)).x(0.10), if (!waiting) 2 * m else if (m % 2 == 0) 90 + m / 2 else "${90 + m / 2}.5", texts(Bug.MEETS to 180 - m)) {
    override val stage = 3
    override fun say(depth: Int) = if (chart) (if (waiting) "The run is as long as the way from 'mark' to lamp. How big is '?'" else "The run is as long as the way from 'launch' to lamp. How big is '?'")
        else if (waiting) "The drone waits at the mark, at '$m°'. It flies as far as you ride on." else "You make the mark at '$m°'. The drone flies as far as you ride on."
    /** What stands over the number to type. */
    val lead get() = if (chart) "" else if (waiting) "Radio it at what angle?" else "Launch it at what angle?"
    override val sum get() = if (waiting) "180° − (180° − $m°) ÷ 2 = $answer°" else "$m° + $m° = ${2 * m}°"
    override val hints get() = listOf(if (chart) "Which two sides of the triangle match?" else "Draw it: the mark, the ${if (waiting) "radio call" else "launch"}, the lamp.", "They meet where the drone takes off.", "Outside is as big as the two far corners.")
}

/**
 * A sentence about triangles or frames that begins with "if". [at] gives the figures for which the "if" is true, one for each place from 0 to 1, so it can be pulled; [holds] tests the rest. [key]: a place where it holds that a finger could miss.
 * A finger moves it in [grid] steps from end to end, so that every measure on it is whole. [cases] are the places shown at the end, and [line] says what they show. The verdict comes from many figures, never from a table.
 */
internal enum class Says(val iff: String, val then: String, val why: String, val line: String, val grid: Int, val cases: List<Double>, val four: Boolean = false, val bug: Pair<String, String>? = null, val key: Double? = null, val at: (Double) -> List<P>, val holds: (List<P>) -> Boolean) {
    CORNERS_BACK("If two 'corners' match,", "two sides match.", "Matching corners bring matching sides, however you pull.", "∠B = ∠C, so AB = AC", 70, listOf(15 / 70.0, 35 / 70.0, 57 / 70.0), at = { tri(15 + 70 * it, 15 + 70 * it) }, holds = { twoSides(it) }),
    THREE_TWO("If all 'three' sides match,", "two sides match.", "Cover any side: the two left still match.", "AB = BC = AC, so AB = AC", 20, listOf(0.0, 0.5, 1.0), bug = Bug.THREE to "never", at = { iso(60.0, 100 + 100 * it) }, holds = { twoSides(it) }),
    PAIR_WIDE("If two corners match,", "each of them is 90° or more.", "Two corners of 90° already use up all 180°.", "90° + 90° = 180°: none left for A", 70, listOf(15 / 70.0, 42 / 70.0, 57 / 70.0), at = { tri(15 + 70 * it, 15 + 70 * it) }, holds = { ps -> val d = corners3(ps); (0..2).any { i -> (0..2).any { it != i && same(d[it], d[i]) && d[i] >= 90 } } }),
    ONE_WIDE("If two sides match,", "one corner is over 90°.", "It depends on how far the two sides open.", "120° is over 90°, 80° is not", 70, listOf(50 / 70.0, 30 / 70.0), at = { iso(20 + 140 * it) }, holds = { ps -> corners3(ps).any { it > 90 } }),
    MIDDLE("The square-on line from A", "lands in the middle of BC.", "Only when AB = AC.", "AB = AC: in the middle", 110, listOf(0.5, 15 / 110.0), bug = Bug.MIDDLE to "always", key = 0.5, at = { listOf(P(25 + 110 * it, 105.0), P.O, P(160.0, 0.0)) }, holds = { ps -> foot(ps[0], ps[1], ps[2]).near((ps[1] + ps[2]) / 2.0, 1e-6 * (ps[1] far ps[2])) }),
    FOUR("If all 'four' sides match,", "all four corners match.", "The frame can lean: the sides stay, the corners change.", "four equal sides, but 60° and 120°", 90, listOf(0.5, 15 / 90.0), four = true, bug = Bug.CARRY to "always", key = 0.5, at = { lean(45 + 90 * it) }, holds = { ps -> ps.indices.all { same(angle(ps[(it + 3) % 4], ps[it], ps[(it + 1) % 4]), 90.0) } }),
    SIDES_FRONT("If two 'sides' match,", "two corners match.", "The two corners facing them match, however you pull it.", "AB = AC, so ∠B = ∠C", 70, listOf(10 / 70.0, 30 / 70.0, 55 / 70.0), at = { iso(20 + 140 * it) }, holds = { ps -> val d = corners3(ps); (0..2).any { same(d[it], d[(it + 1) % 3]) } });
    fun make(r: Random) = at(if (key != null && r.nextInt(4) == 0) key else r.nextDouble())
    /** Where a finger leaves it that has pulled to [t]. The rare place where it holds has a small catch. */
    fun place(t: Double): Double = if (key != null && abs(t - key) < 0.025) key else (t.coerceIn(0.0, 1.0) * grid).roundToInt() / grid.toDouble()
    /** Always, sometimes or never, over 240 figures of its own making. */
    val truth: String by lazy { val r = Random(10); val n = (1..240).count { holds(make(r)) }; if (n == 240) "always" else if (n == 0) "never" else "sometimes" }
}
private fun corners3(ps: List<P>) = (0..2).map { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }
private fun twoSides(ps: List<P>) = (0..2).any { same(ps[it] far ps[(it + 1) % 3], ps[it] far ps[(it + 2) % 3]) }
internal fun same(a: Double, b: Double) = abs(a - b) < 1e-6 * max(1.0, max(abs(a), abs(b)))
/** A frame of four equal bars, leaning so that its lower left corner is [deg]. */
internal fun lean(deg: Double, side: Double = 150.0): List<P> { val up = P.polar(side, deg); return listOf(P.O, P(side, 0.0), P(side, 0.0) + up, up) }
internal class Often(val says: Says) : Q(Fam.OFTEN, 0.40 + (says.truth == "sometimes").x(0.15) + says.four.x(0.15), says.truth, texts(*listOfNotNull(says.bug).toTypedArray())) {
    override val stage = if (says.four) 4 else 3
    override fun say(depth: Int) = if (says == Says.MIDDLE) "Pull A. How often does the 'square-on' line land in the middle?" else "${says.iff} ${says.then} Pull it: how often?"
    override val sum get() = says.line
    override val hints get() = listOf("Pull it all the way, both ways.", "Can you think of one where it fails?", "One that fails spoils 'always'.")
    companion object { fun truthWord(t: String) = t.replaceFirstChar { it.uppercase() } }
}

/** What an answer would mean, right or not, in at most two short sentences. */
internal fun told(q: Q, given: String): String { val right = given == q.answer; val n = given.toIntOrNull()
    return when (q) {
        is MatchPair -> { val (a, b, c) = q.names.toList(); (if (right) "Yes: fold" else "Fold") + " it through $a, and '" + if (q.arcs) "${q.side(2)}' lands on '${q.side(1)}'." else "$b' lands on '$c'." + if (right) "" else " $a is the odd one." }
        is FillCorner -> if (right) "They fit: all three corners make a half turn, 180°." else if (q.top) "Two of $n° and one of ${q.x}° make ${2 * (n ?: 0) + q.x}°. They must make 180°." else "Two of ${q.x}° and one of $n° make ${2 * q.x + (n ?: 0)}°. They must make 180°."
        is BothCorners -> { val said = given.split(" or ").map { w -> w.split("+").mapNotNull { it.toIntOrNull() } }; val off = said.firstOrNull { it.sum() + q.x != 180 }; val odd = said.firstOrNull { w -> (w + q.x).toSet().size == 3 }
            if (right) (if (q.all.size == 2) "Both ways: the ${q.x}° at the hook, or at an end of the bar." else "Only one way: two corners of ${q.x}° would not fit.") else if (off != null) "${q.x}°, ${off.joinToString("° and ") + "°"} make ${off.sum() + q.x}°, not 180°. Here is what fits." else if (odd != null) "${q.x}°, ${odd.joinToString("° and ") + "°"}: no two of them match. Here is what fits." else "There is one more way: the ${q.x}° at the hook, or at an end." }
        is BothSides -> { val said = given.split(" or ").toSet(); val all = q.answer.split(" or ").toSet(); if (right) "Both ways: either length can come twice." else if (said.any { it in all } && said.all { it in all }) "There is one more way: either length can come 'twice'." else "The three sides are ${q.p}, ${q.p}, ${q.q}, or ${q.p}, ${q.q}, ${q.q}." }
        is IsIt -> "The third corner is ${q.a}°. " + if (q.sides.isEmpty()) "No two corners match, so no sides do." else if (q.sides.size == 3) "All three match, so all three sides do." else "The sides facing the two ${listOf(q.a, q.b, q.c).let { d -> d.first { x -> d.count { it == x } == 2 } }}° corners match."
        is FromTop -> if (q.even) "AB = AC, so the middle, square-on and halving lines are 'one' line." else if (q.line == Line3.MID) "This string goes to the middle, whatever the sides are." else "Nearer the 'shorter' side. Only equal sides bring it to the middle."
        is TwoInOne -> when (q.ask) { TwoInOne.Ask.ADC -> "AD = BD, so ∠BAD is ${q.x}° too. ∠ADC is both of them together."; TwoInOne.Ask.DAC -> "∠ADC is ${2 * q.x}°, and so is ∠ACD because AD = AC. That leaves ${180 - 4 * q.x}°."; TwoInOne.Ask.BAC -> "∠ACB is ${2 * q.x}° because AD = AC. With ${q.x}° at B, ${180 - 3 * q.x}° is left." }
        is MarkLaunch -> { val s = n ?: 0; if (right) "Two corners match, so the run and the flight are the same length." else if (s <= q.m) "At the mark the angle is ${q.m}°, and it only grows. It must be 'later'." else if (s >= 180) "The angle never gets to 180°. Two corners must match: ${if (q.waiting) "radio" else "launch"} at ${q.answer}°." else if (q.waiting) "Then the far corners are ${180 - s}° and ${s - q.m}°. They must match." else "Then it is ${q.m}° at the mark, ${s - q.m}° at the lamp. They must match." }
        is Often -> "'${Often.truthWord(q.answer)}'. ${q.says.why}" } }

// ---------------------------------------------------------------------------------------------------- making them

internal object Make {
    private val LETTERS = listOf("ABC", "PQR", "KLM", "DEF", "XYZ", "RST")
    private fun Random.even(from: Int, to: Int) = from + 2 * nextInt((to - from) / 2 + 1)
    private fun names(r: Random) = LETTERS.random(r).toList().shuffled(r).joinToString("")
    /** 0 to 1, so that difficulty can be met. */
    private fun tilt(r: Random) = (r.nextInt(11) / 10.0)
    /** A turn that leans the figure by about [tilt], standing on any of its sides. */
    fun turned(ps: List<P>, tilt: Double, r: Random): List<P> { val side = r.nextInt(3); val d = ps[(side + 1) % 3] - ps[side]; val by = -d.dir + (if (r.nextBoolean()) 45.0 else -45.0) * tilt + if (r.nextInt(3) == 0) 180.0 else 0.0; val c = centroid(ps); return ps.map { spin(it, c, by) } }

    fun one(fam: String, r: Random, world: World = World()): Q = when (fam) {
        Fam.MATCH -> { var a: Int; do a = r.nextInt(20, 141) while (a in 56..64); val t = tilt(r); MatchPair(a, r.nextInt(5) < 2, t, names(r), turned(iso(a.toDouble()), t, r)) }
        Fam.FILL -> { val top = r.nextBoolean(); var x: Int; do x = if (top) r.even(10, 160) else r.nextInt(10, 86) while (x == 60 || x == (180 - x) / 2 || x == 180 - 2 * x); if (r.nextInt(4) == 0) story(r, world)?.let { return it }; val t = tilt(r); FillCorner(top, x, t, null, turned(iso((if (top) x else 180 - 2 * x).toDouble()), t, r)) }
        Fam.BOTH -> if (r.nextInt(3) == 0) { var p: Int; var q: Int; do { p = r.nextInt(4, 21); q = r.nextInt(4, 21) } while (p == q || 2 * min(p, q) <= max(p, q)); BothSides(p, q) } else { var x: Int; do x = r.even(30, 124) while (x == 60); BothCorners(x) }
        Fam.ISIT -> { val (b, c) = when (r.nextInt(8)) { 0, 1 -> { var p: Int; do p = r.nextInt(20, 81) while (p == 60); p to p }; 2, 3 -> { var p: Int; do p = r.nextInt(20, 81) while (abs(p - 60) < 4); if (r.nextBoolean()) p to 180 - 2 * p else 180 - 2 * p to p }; 4 -> 60 to 60
            else -> { var p: Int; var q: Int; do { p = r.nextInt(20, 111); q = r.nextInt(20, 111) } while (180 - p - q < 20 || abs(p - q) < 4 || abs(180 - 2 * p - q) < 4 || abs(180 - p - 2 * q) < 4); p to q } }
            val t = tilt(r); IsIt(b, c, t, names(r), turned(tri(b.toDouble(), c.toDouble()), t, r)) }
        Fam.TOP -> { val line = Line3.entries.random(r); val t = tilt(r); if (r.nextInt(5) < 2) { val apex = r.even(40, 120); val bc = r.even(8, 28); val ask = when (line) { Line3.MID -> listOf(FromTop.Ask.ANGLE, FromTop.Ask.HALF); Line3.SQUARE -> listOf(FromTop.Ask.FAR, FromTop.Ask.HALF, FromTop.Ask.WHERE); Line3.HALF -> listOf(FromTop.Ask.FAR, FromTop.Ask.ANGLE, FromTop.Ask.WHERE) }.random(r); FromTop(line, ask, 10, 10, bc, apex, t, turned(iso(apex.toDouble()), t, r)) }
            else { while (true) { val p = r.nextInt(6, 31); val q = r.nextInt(6, 31); val bc = r.even(6, 30); if (max(p, q) < 1.25 * min(p, q) || p + q <= bc || abs(p - q) >= bc) continue; val ps = bySides(p.toDouble(), q.toDouble(), bc.toDouble()); val b = angle(ps[0], ps[1], ps[2]); val c = angle(ps[0], ps[2], ps[1]); if (min(b, c) < 20 || max(b, c) > 80) continue
                // Clear of the middle, or an honest eye could be wrong by a hair. And "where does the string to the middle land" is no question.
                val land = FromTop.land(line, ps).x / bc; if (line != Line3.MID && abs(land - 0.5) < 2 * FromTop.CATCH) continue
                val ask = if (line == Line3.MID) FromTop.Ask.FAR else FromTop.Ask.WHERE; return FromTop(line, ask, p, q, bc, wholes(ps)[0], t, turned(ps, t, r)) }; @Suppress("UNREACHABLE_CODE") error("") } }
        Fam.TWO -> { val x = r.nextInt(10, 45); val t = tilt(r); val c = TwoInOne.shape(x.toDouble()); val by = r.nextInt(4) * 90.0 + 45 * t; TwoInOne(x, TwoInOne.Ask.entries.random(r), t, c.map { spin(it, centroid(c), by) }) }
        Fam.MARK -> { val wait = r.nextInt(5) < 2; MarkLaunch(if (wait) r.even(12, 80).let { if (it == 60) 62 else it } else r.nextInt(12, 43), wait, r.nextInt(3) > 0) }
        else -> Often(Says.entries.random(r))
    }
    private val REACH = mapOf(Fam.MATCH to 0.05..0.60, Fam.FILL to 0.15..0.55, Fam.BOTH to 0.40..0.65, Fam.ISIT to 0.25..0.50, Fam.TOP to 0.25..0.65, Fam.TWO to 0.50..0.85, Fam.MARK to 0.45..0.80, Fam.OFTEN to 0.40..0.70)
    /** Near the difficulty asked for, from a family picked fairly among those that reach it. */
    fun near(r: Random, want: Double, world: World): Q { val off = REACH.mapValues { (_, d) -> max(0.0, max(d.start - want, want - d.endInclusive)) }; val best = off.values.min(); val fam = off.filter { it.value <= best + 0.06 }.keys.random(r); return (1..14).map { one(fam, r, world) }.minBy { abs(it.difficulty - want) } }

    private val REAL = setOf(Life.SHOP, Life.BUILD, Life.FARM, Life.SPORT)
    /** Real things with two matching sides, from the learner's own world. Their corners are true to life. */
    fun farm(r: Random) = story(r, World(), Life.FARM)!!
    fun story(r: Random, world: World, life: Life = world.pick(r, listOf(Life.SHOP, Life.BUILD, Life.FARM, Life.SPORT, Life.COOKING))): FillCorner? {
        val top = r.nextBoolean()
        fun x(from: Int, to: Int) = r.even(from, to).let { if (it == 60) 62 else it }
        fun base(a: Int) = (180 - a) / 2
        // A flag flies from an upright pole; a sign, a roof and a frame stand level; toast lies any way round.
        fun told(top: Boolean, x: Int, text: String): FillCorner { val p = iso((if (top) x else 180 - 2 * x).toDouble()); val by = if (life == Life.SPORT) -90.0 else if (life == Life.COOKING) r.nextInt(360).toDouble() else 0.0; return FillCorner(top, x, 0.0, text, p.map { spin(it, centroid(p), by) }, if (life in REAL) life else Life.COOKING) }
        return when (life) {
            Life.SHOP -> x(62, 84).let { a -> if (top) told(true, a, "Two chains of the 'same' length hold a sign, $a° apart. How big is '?'") else told(false, base(a), "Two chains of the 'same' length meet a sign at ${base(a)}°. How big is '?'") }
            Life.BUILD -> x(100, 130).let { a -> if (top) told(true, a, "Two roof slopes of the 'same' length meet at $a°. How big is '?'") else told(false, base(a), "Two roof slopes of the 'same' length each rise at ${base(a)}°. How big is '?'") }
            Life.FARM -> x(80, 98).let { a -> if (top) told(true, a, "Two legs of the 'same' length stand $a° apart. How big is '?'") else told(false, base(a), "Two legs of the 'same' length meet the ground at ${base(a)}°. How big is '?'") }
            Life.SPORT -> x(20, 40).let { a -> if (top) told(true, a, "A flag's two long edges are the 'same', and meet at $a°. How big is '?'") else told(false, base(a), "A flag's two 'same' edges each meet the pole at ${base(a)}°. How big is '?'") }
            else -> if (top) told(true, 90, "Half a slice of toast has 90° between two 'same' sides. How big is '?'") else null
        }
    }
    /** Checked for one repair each: a question where that wrong rule gives itself away. */
    fun check(bug: String, r: Random, world: World): Q = when (bug) {
        Bug.BOTTOM -> { val a = listOf(34, 40, 46, 100, 110).random(r); MatchPair(a, false, 0.5, names(r), onEnd(iso(a.toDouble()), r)) }
        Bug.MEETS -> { val a = listOf(30, 36, 44, 50, 70, 80).random(r); FillCorner(true, a, 0.5, null, turned(iso(a.toDouble()), 0.5, r)) }
        Bug.SHARE -> { val a = listOf(30, 50, 70, 80, 100).random(r); FillCorner(true, a, 0.4, null, turned(iso(a.toDouble()), 0.4, r)) }
        Bug.ONE -> BothCorners(listOf(30, 50, 70, 80, 40).random(r))
        Bug.ROOF -> { val p = listOf(35, 40, 50, 72).random(r); IsIt(p, p, 0.8, names(r), onEnd(tri(p.toDouble(), p.toDouble()), r)) }
        Bug.THREE -> Often(Says.THREE_TWO)
        Bug.MIDDLE -> { var q: Q; do q = one(Fam.TOP, r, world) while (Bug.MIDDLE !in q.bugAnswers); q }
        else -> Often(Says.FOUR)
    }
    /** Lying on one of its two matching sides, so the odd side is not at the bottom. */
    private fun onEnd(ps: List<P>, r: Random): List<P> { val s = if (r.nextBoolean()) ps[1] - ps[0] else ps[0] - ps[2]; val c = centroid(ps); return ps.map { spin(it, c, -s.dir + r.nextInt(-12, 13)) } }
}

// ---------------------------------------------------------------------------------------------------- judging a drawing

/** How the two sides that meet at each corner compare in a triangle someone drew. */
internal class Pairing(ps: List<P>, val apex: Int) { private val p = ps[apex] far ps[(apex + 1) % 3]; private val q = ps[apex] far ps[(apex + 2) % 3]; val long = max(p, q); val short = min(p, q); val off get() = (long - short) / long }
/** What each new drawing must be, besides having two sides the same. */
internal enum class Order(val ask: String, val not: String) { ANY("Draw a triangle with 'two sides the same'.", ""), NOT_BELOW("Not that one again! Draw one whose odd side is 'not' at the bottom.", "Two sides the same, yes. But its odd side lies at the bottom again."), SQUARE("Two sides the same again, now with a 'square' corner.", "Two sides the same, yes. But the corner between them is not square."), WIDE("Last one: two sides the same, and a corner 'wider' than square.", "Two sides the same, yes. But no corner is wider than square.") }
/** The same drawing with its nearly matching sides made truly the same, each end moved half way. */
internal fun evened(ps: List<P>, apex: Int): List<P> { val a = ps[apex]; val i = (apex + 1) % 3; val j = (apex + 2) % 3; val l = ((a far ps[i]) + (a far ps[j])) / 2; return ps.toMutableList().also { it[i] = a + (ps[i] - a).unit * l; it[j] = a + (ps[j] - a).unit * l } }
/** Whether [ps] meets [o] when its matching sides meet at [apex]. [slack] is for the square corner, in degrees. */
internal fun meets(o: Order, ps: List<P>, apex: Int, slack: Double): Boolean { val top = angle(ps[(apex + 1) % 3], ps[apex], ps[(apex + 2) % 3]); return when (o) { Order.ANY -> true; Order.NOT_BELOW -> !roof(ps, apex); Order.SQUARE -> abs(top - 90) <= slack; Order.WIDE -> top > 90 + min(slack, 6.0) } }
/** The three kinds of place for a third corner near [r] that make two sides match, when the side [a][b] is already there: [a][b] is the odd side, or the matching sides meet at [a], or at [b]. */
internal fun places(r: P, a: P, b: P): List<P> { val m = (a + b) / 2.0; val l = a far b; return listOf(foot(r, m, m + (b - a).left), a + (r - a).unit * l, b + (r - b).unit * l) }
/** Where a corner held at [h] is caught, because a finger is thick: only that corner moves, and by at most [near]. With [square], a place that makes a square corner between two matching sides catches from twice as far. */
internal fun caught(h: P, a: P, b: P, square: Boolean, near: Double): P { val m = (a + b) / 2.0; val n = (b - a).left
    if (square) listOf(m + n / 2.0, m - n / 2.0, a + n, a - n, b + n, b - n).minBy { it far h }.takeIf { it far h <= 2 * near }?.let { return it }
    return places(h, a, b).minBy { it far h }.takeIf { it far h <= near } ?: h }
/** What a drawing is good for: the corner where its matching sides meet, whether they match closely enough, and whether the order is met. Of all ways to see it, the kindest true one. */
internal class Judged3(val apex: Int, val close: Boolean, val met: Boolean)
internal fun judge(o: Order, ps: List<P>, slack: Double, near: (Double) -> Double): Judged3 { val all = (0..2).map { Pairing(ps, it) }; val best = all.minOf { it.off }; val close = all.filter { it.long - it.short <= near(it.long) && it.off <= best + 0.06 }.sortedBy { it.off }
    close.firstOrNull { meets(o, evened(ps, it.apex), it.apex, slack) }?.let { return Judged3(it.apex, close = true, met = true) }; return close.firstOrNull()?.let { Judged3(it.apex, close = true, met = false) } ?: Judged3(all.minBy { it.off }.apex, close = false, met = false) }
/** Made true: matching sides truly match, and for [Order.SQUARE] the corner is truly square. */
internal fun trued(o: Order, ps: List<P>, apex: Int): List<P> { val e = evened(ps, apex); if (o != Order.SQUARE) return e; val a = e[apex]; val i = (apex + 1) % 3; val j = (apex + 2) % 3; val l = a far e[i]; val m = ((e[i] - a).unit + (e[j] - a).unit).dir; val way = if (signedArea(listOf(a, e[i], e[j])) > 0) -45.0 else 45.0; return e.toMutableList().also { it[i] = a + P.polar(l, m + way); it[j] = a + P.polar(l, m - way) } }
/** [shape] laid over [ps]: just as big, the same way round, and with point [i] in the same direction. */
internal fun laidOver(shape: List<P>, ps: List<P>, i: Int): List<P> { val c = centroid(ps); val s = centroid(shape); var q = shape.map { it - s }; if (signedArea(q) * signedArea(ps) < 0) q = q.map { P(-it.x, it.y) }; val k = ps.maxOf { it far c } / q.maxOf { it.len }; val by = (ps[i] - c).dir - q[i].dir; return q.map { spin(it * k, P.O, by) + c } }
internal fun halfTop(p: Double, bar: Double) = asin((bar / 2 / p).coerceIn(-1.0, 1.0)) * 180 / PI

// ---------------------------------------------------------------------------------------------------- sticks between two wires

/** Equal sticks laid zigzag between two wires that meet at [wedge] degrees, starting one stick out. The k-th lands at k times the wedge. */
internal class Zigzag(val wedge: Int) { fun lands(k: Int) = k * wedge
    /** The last stick that still fits further out: the next would need two corners of 90° or more. */
    val most = (89 / wedge)
    /** Where every stick ends, the wires' meeting point first; one stick is 1 long. */
    fun points(n: Int = most): List<P> { val out = arrayListOf(P.O, P(1.0, 0.0)); for (k in 1..n) { val far = 2 * cosOf(k * wedge.toDouble()); val back = out[out.size - 2].len; out += P.polar(back + far, if (k % 2 == 1) wedge.toDouble() else 0.0) }; return out }
}

// ---------------------------------------------------------------------------------------------------- the reason, built from tiles

/** One tile of a reason. [needs] must stand before it. A decoy never helps: [why] says so. */
internal class Tile(val text: String, val needs: Set<Int> = emptySet(), val decoy: Boolean = false, val why: String = "")
/** Walk round the back: the same three points, read left to right and right to left. */
internal enum class Reasoned(val ask: String, val tiles: List<Tile>, val last: Int) {
    FRONT("The ropes match. Why 'must' the two corners? Build the reason.", listOf(Tile("AB = AC"), Tile("one hook, so one corner at A"), Tile("so front and back are one picture", setOf(0, 1), why = "True, but what makes it so? Put that first."), Tile("so ∠B = ∠C", setOf(2), why = "That is where we are going. What shows it?"),
        Tile("they look the same", decoy = true, why = "A bar that is 1° off looks the same too. Looking is not a reason."), Tile("the bar is level", decoy = true, why = "Tip it all: the corners stay, the level goes. So that is no reason.")), 3),
    BACK("We only know that the 'corners' match. Why 'must' the ropes?", listOf(Tile("∠B = ∠C"), Tile("one bar, so one length BC"), Tile("so front and back are one picture", setOf(0, 1), why = "True, but what makes it so? Put that first."), Tile("so AB = AC", setOf(2), why = "That is where we are going. What shows it?"),
        Tile("AB and AC look the same", decoy = true, why = "Looking is not a reason. What do we 'know'?")), 3);
    /** What stops tile [i] from being laid on top of [laid]; null when it may lie there. */
    fun stops(i: Int, laid: List<Int>): String? = tiles[i].let { t -> if (t.decoy || !laid.containsAll(t.needs)) t.why else null }
}
/** The names of rules that make triangle ABC the same as ACB when AB = AC is all that is given. */
internal val TURNED = listOf("SSS" to "AB = AC, AC = AB, and BC is shared", "SAS" to "AB = AC, the corner A is shared, AC = AB")
