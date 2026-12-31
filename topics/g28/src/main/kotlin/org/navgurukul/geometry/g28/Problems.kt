package org.navgurukul.geometry.g28

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** What a question shows. Every figure stands on a ring of radius 1, before it is turned. */
internal sealed interface Task {
    /** A corner at P, on the long side. The middle corner is told and the rim corner asked, or the other way round. */
    data class Half(val c: Double, val p: Double, val askMiddle: Boolean) : Task
    /** Two places that look at A and B. [across]: Q stands on the other side of the string. */
    data class Two(val e: Double, val p: Double, val q: Double, val across: Boolean) : Task
    /** P on the short side of AB, whose small middle corner is [c]. [back]: P's corner is told and the middle's big corner asked. */
    data class Short(val c: Double, val p: Double, val back: Boolean) : Task
    /** A long chord AB, and P on the ring. The corner at A is [a]. [hidden]: nobody says that AB goes through the middle, and it does not: it looks at [arc] degrees. */
    data class Across(val a: Double, val arc: Double, val hidden: Boolean) : Task
    /** Four corners of a figure, told by their sizes: does one ring take them all? With [find] they do stand on a ring, and the corner opposite A is asked. */
    data class Four(val sizes: List<Double>, val ps: List<P>, val find: Boolean) : Task
    /** The corner between the string AB and the spoke OA is [a]. [short]: P stands on the short side. [back]: P's corner is told instead. */
    data class Spoke(val a: Double, val p: Double, val short: Boolean, val back: Boolean) : Task
    /** [n] marks, evenly round a rim. The corner at mark 0 looks at [g] gaps, from mark [from]. [askGaps]: its size is told and the gaps are asked. */
    data class Marks(val n: Int, val g: Int, val from: Int, val askGaps: Boolean) : Task
}

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, /** What is round here: "a drum skin". */ val thing: String, val stage: Int, val key: Int) : Problem {
    /** Yes-or-no questions and those that may have no answer. */
    val choices: List<String> get() = when (val t = task) { is Task.Four -> if (t.find) emptyList() else listOf(YES, NO); is Task.Across -> listOf(CANT); else -> emptyList() }
    val typed get() = choices.size < 2
    val unit get() = if (task is Task.Marks && task.askGaps) " gaps" else "°"
    /** What an answer says about the rule behind it, in the words the app keeps. */
    fun heard(said: String): String { val t = task; val n = said.toDoubleOrNull() ?: return said
        // Nobody's rule says how much wider: any bigger number at the nearer place is that idea, unless it is the middle's corner, the other side's, or no corner of a triangle at all.
        return if (t is Task.Two && !t.across && Bug.NEAR in bugAnswers && n > t.e && n < 180 && abs(n - (180 - t.e)) > 0.5 && abs(n - 2 * t.e) > 0.5) WIDER else nice(n) }
    fun bug(given: String) = bugAnswers.entries.firstOrNull { it.value == given }?.key

    fun ask(depth: Int): String { val deep = depth >= 3; return when (val t = task) {
        is Task.Half -> if (t.askMiddle) (if (deep) "A, B and P lie on the rim of $thing. How big is h'∠AOB'?" else "P stands on the rim of $thing. How big is the corner at the h'middle', O?") else if (deep) "A, B and P lie on the rim of $thing. How big is r'∠APB'?" else "P is on the rim of $thing, O in the h'middle'. How big is r'P's corner'?"
        is Task.Two -> if (t.across) "P and Q look at A and B from r'both sides'. How big is the corner at r'Q'?" else if (deep) "All four points lie on one ring. How big is r'∠AQB'?" else "Q stands on the same ring, near B. How big is the corner at r'Q'?"
        is Task.Short -> if (t.back) "P stands on the short side. How big is the h'big' corner at the middle?" else if (deep) "P lies on the s'short arc' AB. How big is r'∠APB'?" else "P stands on the s'short side' of AB. How big is the corner at r'P'?"
        is Task.Across -> if (t.hidden) "AB is a string across $thing. How big is the corner at r'B'?" else "AB goes through O, the h'middle' of $thing. How big is the corner at r'B'?"
        is Task.Four -> if (t.find) "Four corners stand on one ring. How big is the one at r'C'?" else "Can s'one ring' go through all four corners?"
        is Task.Spoke -> if (t.back) "O is the h'middle'. How big is the corner between AB and OA?" else "O is the h'middle'. How big is the corner at r'P'?"
        is Task.Marks -> "${t.n} marks lie evenly round $thing. " + if (t.askGaps) "How many s'gaps' does P look at?" else "How big is the corner at r'P'?" } }

    val hints: List<String> get() = when (val t = task) {
        is Task.Half -> listOf("Does P stand on the rim, or in the middle?", "Which corner takes all of the s'piece of rim' from A to B, and which half?")
        is Task.Two -> if (t.across) listOf("Which piece of rim does P look at? And Q?", "Together they look at the s'whole rim'. What would a corner at the middle need for that?") else listOf("Which piece of rim does Q look at?", "What else looks at that s'same piece'?")
        is Task.Short -> listOf("Follow P's two arms. Which piece of rim lies between their ends, s'away' from P?", "The middle needs its h'big' corner to see all of that piece.")
        is Task.Across -> listOf("Are you 'told' that AB goes through the middle?", "What does P look at, if it does?")
        is Task.Four -> if (t.find) listOf("What do the corners at A and C look at, s'together'?", "The whole rim takes 360° at the middle. How much on the rim?") else listOf("Take two corners that lie 'opposite' each other.", "On a ring, what would those two look at together?")
        is Task.Spoke -> listOf("Draw the spoke OB, too. Which sides are h'equal'?", "Find the corner at O first.")
        is Task.Marks -> listOf("How big is 'one gap', seen from the middle?", "From the rim it looks half as big.") }

    /** The sum behind the answer, as it can be written. */
    val sum: String get() = when (val t = task) {
        is Task.Half -> if (t.askMiddle) "∠AOB = 2 × ${deg(t.c / 2)} = ${deg(t.c)}" else "∠APB = ${deg(t.c)} ÷ 2 = ${deg(t.c / 2)}"
        is Task.Two -> if (t.across) "∠APB + ∠AQB = 180°" else "∠APB = ∠AQB = ${deg(t.e)}"
        is Task.Short -> if (t.back) "2 × ${deg(180 - t.c / 2)} = ${deg(360 - t.c)}" else "(360° − ${deg(t.c)}) ÷ 2 = ${deg(180 - t.c / 2)}"
        is Task.Across -> if (t.hidden) "180° − ${deg(t.a)} − ∠P = ?" else "180° − 90° − ${deg(t.a)} = ${deg(90 - t.a)}"
        is Task.Four -> if (t.find) "180° − ${deg(t.sizes[0])} = ${deg(180 - t.sizes[0])}" else "${deg(t.sizes[0])} + ${deg(t.sizes[2])} = ${deg(t.sizes[0] + t.sizes[2])}"
        is Task.Spoke -> { val c = 180 - 2 * t.a; val e = if (t.short) 180 - c / 2 else c / 2; if (t.back && t.short) "(180° − ${deg(c)}) ÷ 2 = ${deg(t.a)}" else if (t.back) "(180° − 2 × ${deg(e)}) ÷ 2 = ${deg(t.a)}" else if (t.short) "(360° − ${deg(c)}) ÷ 2 = ${deg(e)}" else "(180° − 2 × ${deg(t.a)}) ÷ 2 = ${deg(e)}" }
        is Task.Marks -> if (t.askGaps) "${deg(180.0 * t.g / t.n)} ÷ ${deg(180.0 / t.n)} = ${t.g}" else "${t.g} × ${deg(360.0 / t.n)} ÷ 2 = ${deg(180.0 * t.g / t.n)}" }

    /** Why it is so, in one or two short sentences, while the picture shows it. */
    val why: String get() = when (val t = task) {
        is Task.Half -> "The h'middle' takes all of s'the piece', ${deg(t.c)}. P on the r'rim' takes half, ${deg(t.c / 2)}."
        is Task.Two -> if (t.across) "Together P and Q look at s'the whole rim', so they make r'180°'." else "P and Q look at s'the same piece' of rim, so both corners are r'${deg(t.e)}'."
        is Task.Short -> "P looks the s'long way round', h'${deg(360 - t.c)}' at the middle. It takes half: r'${deg(180 - t.c / 2)}'."
        is Task.Across -> if (t.hidden) "Nobody said AB goes through the h'middle'. Here it misses: P is not 90°." else "P looks at s'half the rim', 180°. So its corner is r'90°'."
        is Task.Four -> { val s = t.sizes[0] + t.sizes[2]; if (t.find) "A and C look at s'the whole rim' together, so they make r'180°'." else if (abs(s - 180) < 1e-6) "Opposite corners make r'180°' together, so s'one ring' takes all four." else "On a ring, A and C would make r'180°'. Here it is ${deg(s)}: D is left out." }
        is Task.Spoke -> { val c = 180 - 2 * t.a; if (t.back && t.short) "P looks at ${deg(360 - c)} of rim. That leaves h'${deg(c)}' at O, and A and B share ${deg(180 - c)}." else if (t.back) "O has twice P's corner, h'${deg(c)}'. OA = OB, so A and B share the other ${deg(180 - c)}." else if (t.short) "OA = OB, so ∠OBA is ${deg(t.a)} too. O gets h'${deg(c)}', and P looks at the rest." else "OA = OB, so ∠OBA is ${deg(t.a)} too. That leaves h'${deg(c)}' at O." }
        is Task.Marks -> "One gap is ${deg(360.0 / t.n)} at the h'middle', and ${deg(180.0 / t.n)} from the r'rim'. P looks at s'${t.g} gap${if (t.g == 1) "" else "s"}'." }

    /** What the answer they gave would mean in this picture. */
    fun means(given: String): String = when (bug(given)) {
        Bug.OTHER -> if (task is Task.Half && task.askMiddle) "That is half of P's corner. But it is P that takes half: h'O takes all'." else if (task is Task.Spoke && task.back) "Then P's corner would be the bigger one. But P takes only half." else "That is twice the corner at O. But O takes h'all' of the piece, and P only half."
        Bug.SAME -> when { task is Task.Spoke && task.back -> "That gives O the same corner as P. But O takes h'all' of the piece, P only half."; task is Task.Half && task.askMiddle || task is Task.Short && task.back -> "That is P's corner. The h'middle' takes all of the piece, P only half."
            task is Task.Short || task is Task.Spoke && task.short -> "That is the corner at O. P looks at s'the other piece', and takes half of it."; task is Task.Marks && task.askGaps -> "From the h'middle', yes. From the rim every gap looks half as big."; else -> "That is what the h'middle' takes: all of the piece. P on the rim takes half." }
        Bug.SUM -> "Corners 'in a triangle' add up like that. These two grow and shrink together."
        Bug.SMALL -> if (task is Task.Short && task.back) "That is the h'small' corner at O. Follow P's arms: it looks at s'the other piece'." else "That is half of the h'small' middle corner. Follow P's arms: it looks at s'the other piece'."
        Bug.NEAR -> "Q is nearer to B, yes. But it sees AB at a slant, and that makes AB look narrower."
        Bug.OPP -> if (task !is Task.Four) "Q looks at s'the other piece' of rim, not at P's piece." else if (task.find) "C looks at s'the other piece' of rim, not at A's piece." else "Opposite corners need not be equal on a ring. Ask what they make 'together'."
        Bug.THROUGH -> "That would be so if AB went through the h'middle'. Does anybody say so?"
        Bug.FOUR -> "Any s'three' corners have a ring. The fourth one has to be lucky."
        else -> when (task) { is Task.Four -> if (task.find) "Follow the arms of C's corner. Which piece of rim is 'between them'?" else "Look at two 'opposite' corners once more."; is Task.Across -> if (given == CANT) "There is enough to tell: AB goes 'through O'." else "Look again at what we are 'told' about AB."; is Task.Spoke -> "Start from the triangle AOB: it has h'two equal sides'."; else -> "Follow the arms of the corner to the rim. How big is s'that piece'?" } }

    companion object { const val YES = "yes"; const val NO = "no"; const val CANT = "can't tell"; const val WIDER = "wider" }
}

internal object Make {
    const val HALF = "rim-or-middle"; const val TWO = "two-places"; const val SHORT = "short-side"; const val ACROSS = "through-middle"; const val FOUR = "four-fit"; const val SPOKE = "from-spoke"; const val MARKS = "equal-marks"
    val ALL = listOf(HALF, TWO, SHORT, ACROSS, FOUR, SPOKE, MARKS)

    private fun q(family: String, difficulty: Double, answer: String, bugs: Map<String, String?>, task: Task, stage: Int, thing: String, rng: Random) =
        Q(family, difficulty.coerceIn(0.0, 1.0), answer, bugs.mapNotNull { (k, v) -> v?.takeIf { it != answer }?.let { k to it } }.toMap(), task, thing, stage, rng.nextInt(1 shl 20))
    private fun even(rng: Random, lo: Int, hi: Int, vararg not: IntRange, step: Int = 2): Double { val all = (lo..hi step step).filter { x -> not.none { x in it } }; return all.random(rng).toDouble() }
    /** A place on the ring at least [shy] degrees from both ends of the piece it looks at, which is [c] long about direction 0. [near]: just past end B. */
    private fun place(rng: Random, c: Double, shy: Double, near: Boolean): Double { val room = 360 - c - 2 * shy; return if (near) c / 2 + shy + rng.nextDouble() * min(8.0, room) else c / 2 + shy + rng.nextDouble() * room }

    fun half(rng: Random, thing: String, askMiddle: Boolean, outside: Boolean, bug: String? = null): Q { val c = if (askMiddle) even(rng, 40, 168, 56..64, 116..124, step = 4) else even(rng, if (bug == null) 40 else 54, 170, 56..64, 116..124).let { if (bug == Bug.OTHER && it > 90) even(rng, 54, 88, 56..64) else it }
        var p = 180.0; for (i in 0 until 60) { p = place(rng, c, 26.0, outside); if (Seen(c, p).holdsMiddle != outside) break }; val out = !Seen(c, p).holdsMiddle; val e = c / 2
        val d = 0.10 + (if (askMiddle) 0.15 else 0.0) + (if (out) 0.15 else 0.0)
        return if (askMiddle) q(HALF, d, nice(c), listOf(Bug.OTHER, Bug.SAME, Bug.SUM).associateWith { b -> Rule.middleBy(b, e)?.let(::nice) }, Task.Half(c, p, true), 2, thing, rng)
        else q(HALF, d, nice(e), listOf(Bug.OTHER, Bug.SAME, Bug.SUM).associateWith { b -> Rule.rimBy(b, c)?.let(::nice) }, Task.Half(c, p, false), 2, thing, rng) }

    fun two(rng: Random, thing: String, across: Boolean, close: Boolean): Q { val e = if (across) even(rng, 32, 148, 80..100, step = 1) else even(rng, 24, 140, 86..94, step = 1); val c = 2 * e
        // P well away from the ends, Q near B when it is close, or across the string.
        val p = if (across) 180 + (rng.nextDouble() - 0.5) * (360 - c) * 0.4 else c / 2 + (360 - c) * (0.55 + 0.2 * rng.nextDouble()); val q = if (across) (rng.nextDouble() - 0.5) * c * (if (close) 0.68 else 0.3) else c / 2 + (360 - c) * (if (close) 0.13 else 0.27)
        return q(TWO, 0.15 + (if (across) 0.25 else 0.0) + (if (close) 0.15 else 0.0), nice(if (across) 180 - e else e), if (across) mapOf(Bug.OPP to nice(e)) else mapOf(Bug.NEAR to Q.WIDER), Task.Two(e, norm(p), norm(q), across), 2, thing, rng) }

    fun short(rng: Random, thing: String, back: Boolean): Q { val c = even(rng, 62, 168, 68..76, 114..126); val p = (rng.nextDouble() - 0.5) * c * 0.5; val e = 180 - c / 2
        return q(SHORT, 0.40 + if (back) 0.15 else 0.0, nice(if (back) 360 - c else e), if (back) mapOf(Bug.SMALL to nice(c), Bug.SAME to nice(e)) else mapOf(Bug.SMALL to Rule.rimBy(Bug.SMALL, c)?.let(::nice), Bug.SAME to nice(c)), Task.Short(c, p, back), 3, thing, rng) }

    fun across(rng: Random, thing: String, hidden: Boolean): Q { val a = even(rng, 14, if (hidden) 62 else 76, 40..50, step = 1); val arc = if (hidden) 180 + listOf(-1, 1).random(rng) * (20 + rng.nextDouble() * 8) else 180.0
        return q(ACROSS, 0.25 + if (hidden) 0.20 else 0.0, if (hidden) Q.CANT else nice(90 - a), if (hidden) mapOf(Bug.THROUGH to nice(90 - a)) else emptyMap(), Task.Across(a, arc, hidden), if (hidden) 3 else 2, thing, rng) }

    fun four(rng: Random, thing: String, find: Boolean, neat: Boolean, bug: String? = null): Q { repeat(200) {
        val a = 5.0 * (11 + rng.nextInt(15)); if (abs(a - 90) < 6 && (find || !neat)) return@repeat; val b = 5.0 * (11 + rng.nextInt(15)); if (abs(b - 90) < 6 && find) return@repeat
        if (find) { val cs = listOf(a, b, 180 - a, 180 - b); val ps = onRing(cs, rng) ?: return@repeat; return q(FOUR, 0.35, nice(180 - a), mapOf(Bug.OPP to nice(a)), Task.Four(cs, ps, true), 3, thing, rng) }
        val fit = bug != Bug.FOUR && (neat || rng.nextBoolean()) && !(neat && bug == null && rng.nextInt(3) > 0)
        // Neat and failing: a leaning box, opposite corners equal. Neat and fitting: slants that match.
        val cs = if (neat && !fit) (if (abs(a - 90) < 6) return@repeat else listOf(a, 180 - a, a, 180 - a)) else if (neat) listOf(a, a, 180 - a, 180 - a) else if (fit) listOf(a, b, 180 - a, 180 - b) else { val off = listOf(-30, -20, -15, 15, 20, 30).random(rng); val c = 180 - a + off; listOf(a, b, c, 360 - a - b - c) }
        if (cs.any { it < 45 || it > 140 } || neat && fit && abs(a - 90) < 6) return@repeat; val same = cs[0] == cs[2] && cs[1] == cs[3]
        val ps = (if (fit) onRing(cs, rng) else boxOf(cs, rng)) ?: return@repeat
        return q(FOUR, 0.35 + if (neat && !fit) 0.15 else 0.0, if (fit) Q.YES else Q.NO, if (fit) mapOf(Bug.OPP to if (same) null else Q.NO) else mapOf(Bug.FOUR to Q.YES, Bug.OPP to if (same) Q.YES else null), Task.Four(cs, ps, false), 3, thing, rng) }
        val cs = listOf(70.0, 110.0, 70.0, 110.0); return q(FOUR, 0.5, Q.NO, mapOf(Bug.FOUR to Q.YES, Bug.OPP to Q.YES), Task.Four(cs, boxOf(cs, Random(1))!!, false), 3, thing, rng) }

    fun spoke(rng: Random, thing: String, back: Boolean, short: Boolean): Q { val a = if (back) 90 - even(rng, if (short) 36 else 24, 72, 28..32, 42..48, 58..62, step = 4) else even(rng, 14, if (short) 56 else 66, 28..32, 42..48, 58..62, step = 1); val c = 180 - 2 * a; val e = if (back && short) 90 + a else 90 - a
        val p = if (short) (rng.nextDouble() - 0.5) * c * 0.4 else generateSequence { place(rng, c, 40.0, false) }.take(60).firstOrNull { x -> listOf(-1, 1).all { apart(x, 180 + it * c / 2) >= 14 } } ?: 180.0; val d = 0.50 + (if (back) 0.15 else 0.0) + (if (short) 0.15 else 0.0)
        val bugs = if (back) mapOf(Bug.SAME to nice((180 - e) / 2), Bug.OTHER to (90 - e / 4).takeIf { !short }?.takeIf { it == Math.floor(it) }?.let(::nice)) else if (short) mapOf(Bug.SMALL to nice(c / 2), Bug.SAME to nice(c)) else mapOf(Bug.OTHER to Rule.rimBy(Bug.OTHER, c)?.let(::nice), Bug.SAME to nice(c))
        return q(SPOKE, d, nice(if (back) a else if (short) 180 - c / 2 else e), bugs, Task.Spoke(a, p, short, back), if (back || short) 4 else 3, thing, rng) }

    fun marks(rng: Random, thing: String, wide: Boolean, askGaps: Boolean): Q { val n = listOf(9, 10, 12, 18, 20).random(rng); val gs = (if (wide) n / 2 + 1..n - 2 else 2..(n - 1) / 2).toList(); val g = gs.random(rng); val from = 1 + rng.nextInt(n - 1 - g); val e = 180.0 * g / n
        val bugs = if (askGaps) mapOf(Bug.SAME to (g / 2.0).takeIf { it == Math.floor(it) }?.let(::nice)) else mapOf(Bug.SAME to nice(2 * e), Bug.SMALL to if (wide) nice(180.0 * (n - g) / n) else null)
        return q(MARKS, 0.25 + (if (wide) 0.20 else 0.0) + (if (askGaps) 0.15 else 0.0), nice(if (askGaps) g.toDouble() else e), bugs, Task.Marks(n, g, from, askGaps), if (wide) 3 else 2, thing, rng) }

    /** Something round from the learner's own world, small or big. */
    fun round(rng: Random, world: World) = world.thing(Form.CIRCLE, rng).name

    fun of(rng: Random, family: String, world: World, want: Double = 0.3, bug: String? = null): Q { val th = round(rng, world); val hard = rng.nextDouble() < want + 0.15; val more = rng.nextDouble() < want
        return when (family) { HALF -> half(rng, th, bug == null && more, hard, bug); TWO -> two(rng, th, if (bug != null) bug == Bug.OPP else more, hard); SHORT -> short(rng, th, bug == null && more); ACROSS -> across(rng, th, bug == Bug.THROUGH || bug == null && more)
            FOUR -> four(rng, th, if (bug != null) bug == Bug.OPP else !more && rng.nextBoolean(), bug != Bug.OPP && (hard || bug == Bug.FOUR), bug); SPOKE -> spoke(rng, th, more, hard); else -> marks(rng, th, if (bug != null) bug == Bug.SMALL else more, bug == null && hard) } }
    /** A question near [want], of any family that can be had so hard or so easy. */
    fun near(rng: Random, want: Double, world: World): Q { val all = List(28) { of(rng, ALL[it % ALL.size], world, if (it < 14) want else rng.nextDouble()) }; val best = all.minOf { abs(it.difficulty - want) }; return all.filter { abs(it.difficulty - want) <= best + 0.06 }.random(rng) }
    /** A question in which this wrong rule gives itself away. */
    fun forBug(rng: Random, bug: String, world: World): Q { val f = when (bug) { Bug.SMALL -> SHORT; Bug.NEAR, Bug.OPP -> TWO; Bug.THROUGH -> ACROSS; Bug.FOUR -> FOUR; else -> HALF }
        return generateSequence { of(rng, f, world, 0.3, bug) }.take(80).firstOrNull { bug in it.bugAnswers } ?: half(rng, round(rng, world), false, false) }
}
