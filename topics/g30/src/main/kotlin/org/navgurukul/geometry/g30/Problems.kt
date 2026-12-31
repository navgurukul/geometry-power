package org.navgurukul.geometry.g30

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** What a question shows. Places are on a sheet 328 steps wide and high, before it is turned. */
internal sealed interface Task {
    /** A compass stands on A with its pencil at C, where the arc from A meets one from B. [dots] lie about. [wide]: a long piece of A's arc is drawn, in degrees each way. */
    class Arc(val a: P, val b: P, val dots: Map<String, P>, val wide: Double) : Task { val r = a far dots.getValue("C") }
    /** Two openings walked along a line of even ticks: [n] of [p] on, then [m] of [q] back. [ticks] is the last tick. */
    class Walk(val p: Int, val q: Int, val n: Int, val m: Int, val ticks: Int, /** What the learner stands on the line: something from their own world. */ val thing: String) : Task
    /** Openings [r1] at A and [r2] at B, a gap of [d]. */
    class Meet(val r1: Int, val r2: Int, val d: Int, val words: Boolean) : Task
    class Cut(val r1: Int, val r2: Int, val d: Int, val words: Boolean) : Task
    /** Somebody's steps, shown as [pages]: how many steps are done after each picture. */
    class Holds(val goal: Goal, val window: Window, val steps: List<Step>, val pages: List<Int>, val bug: String?) : Task
    class Make(val goal: Goal, val window: Window) : Task
    /** Step [hidden] is left out. */
    class Miss(val goal: Goal, val window: Window, val steps: List<Step>, val hidden: Int, val letters: List<String>) : Task
    /** Arcs, and the sides drawn between their marks. Which must be as big as [like], a side "OP" or a corner "POR"? */
    class Facts(val ps: Map<String, P>, val arcs: List<Sworn>, val sides: List<String>, val like: String, val among: List<String>) : Task
}
/** An arc from [pin] through [marks]. Arcs with the same [opening] were drawn without touching the compass. */
internal class Sworn(val pin: String, val marks: List<String>, val opening: Int)

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val stage: Int, val key: Int) : Problem {
    fun bug(given: String) = if (given == answer) null else bugAnswers.entries.firstOrNull { it.value == given }?.key
    val guess get() = when (task) { is Task.Meet, is Task.Cut -> 1 / 3.0; is Task.Holds -> 0.5; is Task.Walk -> 0.08; is Task.Arc -> 0.03; is Task.Facts -> 0.1; else -> 0.02 }

    /** The question itself. What it is about stands below it: [setting]. */
    fun ask(depth: Int): String { val deep = depth >= 3; return when (val t = task) {
        is Task.Arc -> if (depth <= 1) "'Locked' at AC, which other dots will the 'pencil' pass?" else if (deep) "Which dots lie on the 'circle' round A through C?" else "Tap every dot that is 'one opening' from A."
        is Task.Walk -> (if (t.thing == "tree") "Plant" else "Put") + " the '${t.thing}' where the last opening ends."
        is Task.Meet -> "How many times do the two circles 'meet'?"
        is Task.Cut -> "Where will the 'lath' through the crossings cut AB?"
        is Task.Holds -> when (t.goal) { Goal.SIDES -> if (deep) "Is 'AB = BC = CA' in every window?" else "Does this make 'three equal' gaps in every window?"; Goal.HALF -> "Does this line 'halve' the gap AB in every window?"; Goal.CORNER -> if (deep) "Does this halve '∠XOY' in every window?" else "Does this 'fold' one arm onto the other in every window?"; else -> if (deep) "Is this line '⟂ AB' in every window?" else "Is this line 'square-on' to AB in every window?" }
        is Task.Make -> wanted(t.goal, deep)
        is Task.Miss -> if (deep) "One 'swing' was rubbed out: which pin, which opening?" else "Put back the 'swing' that was rubbed out."
        is Task.Facts -> if (t.like.length == 2) "Which sides 'must' be as long as ${t.like}, by the arcs alone?" else "Which corners 'must' be as big as ∠${t.like}, by the arcs alone?" } }
    val setting: String get() = when (val t = task) {
        is Task.Arc -> ""
        is Task.Walk -> "${t.n} 'big' openings on" + if (t.m == 0) "." else ", then ${t.m} 'small' back."
        is Task.Meet -> if (t.words) "${t.r1} cm round A, ${t.r2} cm round B." else "'Red' swings round A, 'blue' round B."
        is Task.Cut -> if (t.words) "${t.r1} cm round A, ${t.r2} cm round B." else "'Red' swings round A, 'blue' round B."
        is Task.Make -> "It must work in 'every' window."
        is Task.Facts -> if (t.arcs.map { it.opening }.toSet().size > 1) "The striped arcs had 'another' opening." else "All the arcs have 'one' opening."
        else -> "" }
    val hints: List<String> get() = when (val t = task) {
        is Task.Arc -> listOf("Where are 'all' the places that far from A?", "Is each dot just as far from A as C is?")
        is Task.Walk -> listOf("How many ticks does each 'opening' span?", "Did the opening change on the way?")
        is Task.Meet -> listOf(if (t.words) "Picture both openings laid along AB." else "Tap each opening to lay it along AB.", "Do they 'overlap', just touch, or leave a gap?")
        is Task.Cut -> listOf("Is every crossing 'fair' to A and to B?", "Which end is the crossing nearer to?")
        is Task.Holds -> listOf("Which step has no 'reason'?", "Would it still work if a mark 'moved'?")
        is Task.Make -> if (t.goal == Goal.SIDES) listOf("Can the compass 'carry' a gap?", "Where are 'all' the places that far from A?") else if (t.goal == Goal.HALF) listOf("Which places are 'fair' to A and to B?", "Two fair places are enough for the 'lath'.") else listOf("Which are your two 'fair marks'?", "Did the 'opening' change on the way?")
        is Task.Miss -> listOf("What does each 'arc' promise?", "Which mark has no swing of its own yet?")
        is Task.Facts -> listOf("What does each 'arc' promise?", if (t.like.length == 2) "Was the compass 'opened again' in between?" else "Which two 'triangles' have three matching sides?") }

    companion object {
        const val YES = "yes"; const val NO = "no"; const val MID = "halfway"; const val NEAR_A = "nearer A"; const val NEAR_B = "nearer B"; const val EVERY = "every window"
        /** What a home-made construction says about the rule behind it. */
        fun say(bug: String?) = when (bug) { Bug.EYE -> "by eye"; Bug.ENDS -> "swings from the arm ends"; Bug.FAR -> "the middle of the far side"; Bug.HALVERS -> "both arms halved"; Bug.CHANGE -> "two openings"; else -> "not in every window" }
        fun wanted(g: Goal, deep: Boolean = false) = when (g) { Goal.SIDES -> if (deep) "Mark C so that 'AB = BC = CA'." else "Mark C, with 'three equal' gaps."; Goal.HALF -> "Draw the line that 'halves' the gap AB."; Goal.CORNER -> if (deep) "Draw the line that halves '∠XOY'." else "Draw the line that 'folds' one arm onto the other."
            Goal.SQUARE -> if (deep) "Draw the line through P with 'PQ ⟂ AB'." else "Draw the line through P, 'square-on' to AB."; Goal.BEYOND -> "Mark the dot straight 'beyond' B, as far as A is before it." }
        fun count(n: Int) = listOf("no", "one", "two", "three", "four", "five", "six", "seven").getOrElse(n) { "$n" }
        fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
    }
}

internal object Make {
    const val ARC = "on-arc"; const val WALK = "lay-off"; const val MEET = "will-they-meet"; const val CUT = "where-cut"; const val HOLDS = "holds-everywhere"; const val MAKE = "make-it"; const val MISS = "missing-swing"; const val FACTS = "arc-facts"
    val ALL = listOf(ARC, WALK, MEET, CUT, HOLDS, MAKE, MISS, FACTS)
    private fun q(family: String, d: Double, answer: String, bugs: Map<String, String?>, task: Task, stage: Int, r: Random) = Q(family, d.coerceIn(0.0, 1.0), answer, bugs.filterValues { it != null && it != answer }.mapValues { it.value!! }, task, stage, r.nextInt())
    fun letters(s: Collection<String>) = s.sorted().joinToString(" ")

    fun arc(r: Random, short: Boolean, crowded: Boolean): Q { while (true) { val a = P(r.nextDouble(130.0, 200.0), r.nextDouble(130.0, 200.0)); val rad = r.nextDouble(84.0, 112.0); val to = r.nextDouble() * 360; val c = a + P.polar(rad, to)
            val b = c + P.polar(r.nextDouble(70.0, 105.0), to + 180 + (if (r.nextBoolean()) 1 else -1) * r.nextDouble(30.0, 110.0)); if (!on(c, 26.0) || !on(b, 26.0) || (a far b) < 56 || abs((a far b) / rad - 1) < OFF) continue
            val dots = LinkedHashMap<String, P>(); dots["C"] = c; val more = 1 + r.nextInt(3); val wide = if (short) 15.0 else 58.0
            fun free(p: P) = on(p, 24.0) && (dots.values + a + b).all { (it far p) > 47 }
            val on = ArrayList<P>(); var k = 0; while (on.size < more && k++ < 200) { val p = a + P.polar(rad, to + r.nextDouble(20.0, 340.0)); if (free(p) && on.all { (it far p) > 47 }) on += p }; if (on.size < more) continue
            val off = ArrayList<P>(); k = 0; while (off.size < 5 - more && k++ < 400) { val f = (if (crowded) r.nextDouble(0.28, 0.36) else r.nextDouble(0.42, 0.52)) * if (r.nextBoolean()) 1 else -1; val p = a + P.polar(rad * (1 + f), r.nextDouble() * 360); if (free(p) && (on + off).all { (it far p) > 47 }) off += p }; if (off.size < 5 - more) continue
            for ((n, p) in listOf("D", "E", "F", "G", "H").zip((on + off).shuffled(r))) dots[n] = p
            val right = dots.filter { abs((it.value far a) - rad) < 1e-6 }.keys
            return q(ARC, 0.10 + (if (short) 0.15 else 0.0) + (if (crowded) 0.10 else 0.0), letters(right), mapOf(Bug.CROSS to "C"), Task.Arc(a, b, dots, wide), if (short) 2 else 1, r) } }
    /** Whatever is not on the ring is at least this share of the opening away from it. */
    const val OFF = 0.27
    private fun on(p: P, by: Double) = p.x in by..Boards.W - by && p.y in by..Boards.W - by

    private fun thing(w: World, r: Random) = when (w.pick(r, listOf(Life.TRAVEL, Life.FARM, Life.SPORT, Life.BUILD, Life.SCIENCE))) { Life.TRAVEL -> "ship"; Life.FARM -> "tree"; Life.SPORT -> "flag"; Life.BUILD -> "nail"; else -> "peg" }
    fun walk(r: Random, n: Int, m: Int, world: World): Q { while (true) { val p = r.nextInt(2, 6); val q = r.nextInt(1, p); if (m > 0 && (p % q == 0 && r.nextInt(3) > 0) || n * p > 15 || n * p - m * q < 1) continue
            return q(WALK, 0.10 + 0.05 * (n + m) + if (m > 0) 0.1 else 0.0, "${n * p - m * q}", emptyMap(), Task.Walk(p, q, n, m, max(n * p + 1, 10), thing(world, r)), if (m > 0) 2 else 1, r) } }

    /** Bars for two swings. [times] they cross; clear by 15% unless they only touch. */
    private fun bars(r: Random, times: Int, equal: Boolean): Triple<Int, Int, Int> { while (true) { val d = r.nextInt(8, 17); val a = r.nextInt(4, 15); val b = if (equal) a else r.nextInt(4, 15); if ((a == b) != equal || meetings(a, b, d) != times) continue
            if (times != 1 && (abs(a + b - d) < 0.15 * d || abs(d - abs(a - b)) < 0.15 * d)) continue; if (max(a, b) > 1.25 * d) continue; return Triple(a, b, d) } }
    fun meet(r: Random, times: Int, equal: Boolean, words: Boolean): Q { val (a, b, d) = bars(r, times, equal)
        return q(MEET, 0.20 + (if (!equal) 0.15 else 0.0) + (if (times == 1) 0.20 else 0.0), "$times", if (equal) mapOf(Bug.MEET to "2", Bug.GAP to if (a == d) "2" else "0") else emptyMap(), Task.Meet(a, b, d, words), 2, r) }
    fun cut(r: Random, equal: Boolean, words: Boolean): Q { while (true) { val (a, b, d) = bars(r, 2, equal); val x = cutAt(a.toDouble(), b.toDouble(), d.toDouble()) / d; if (!equal && (abs(x - 0.5) < 0.10 || x !in 0.08..0.92)) continue
            return q(CUT, 0.35 + (if (!equal) 0.20 else 0.0) + (if (words) 0.10 else 0.0), if (equal) Q.MID else if (x < 0.5) Q.NEAR_A else Q.NEAR_B, mapOf(Bug.CHANGE to Q.MID), Task.Cut(a, b, d, words), 3, r) } }

    // Windows to work in. Every crossing a schoolbook would use stays on the sheet, whichever way it is turned.
    private val MID = P(164, 164)
    fun gap(d: Double) = Window(mapOf("A" to MID - P(d / 2, 0.0), "B" to MID + P(d / 2, 0.0)), listOf(Rail("A", "B")))
    fun corner(deg: Double, l: Double, s: Double, flip: Boolean): Window { val o = MID - P(l * 0.46, l * 0.26); val near = P.polar(if (flip) s else l, 0.0); val far = P.polar(if (flip) l else s, deg); return Window(mapOf("O" to o, "X" to o + near, "Y" to o + far), listOf(Rail("O", "X"), Rail("O", "Y"))) }
    fun line(h: Double, at: Double, l: Double = 132.0): Window { val a = MID - P(l / 2, if (h > 1) h * 0.45 else 0.0); return Window(mapOf("A" to a, "B" to a + P(l, 0.0), "P" to a + P(l * at, h)), listOf(Rail("A", "B", Run.LINE))) }
    fun window(g: Goal, r: Random): Window = when (g) { Goal.SIDES -> gap(r.nextDouble(120.0, 150.0)); Goal.HALF -> gap(r.nextDouble(110.0, 150.0)); Goal.BEYOND -> { val w = gap(100.0); w.map { it - P(50, 0) } }
        Goal.CORNER -> { val l = r.nextDouble(180.0, 210.0); corner(if (r.nextBoolean()) r.nextDouble(42.0, 55.0) else r.nextDouble(65.0, 72.0), l, l / r.nextDouble(1.8, 2.3), r.nextBoolean()) }
        Goal.SQUARE -> line(if (r.nextInt(3) == 0) 0.0 else r.nextDouble(70.0, 100.0), beside(r)) }
    /** Where P stands along AB: clear of the middle, so that a crossing the learner makes does not fall on top of A or B. */
    fun beside(r: Random) = r.nextDouble(0.30, 0.36).let { if (r.nextBoolean()) it else 1 - it }
    /** Steps that are right everywhere ([bug] null), or follow one wrong rule. Null when that rule has nothing to say about this goal. */
    fun steps(g: Goal, w: Window, bug: String?, r: Random): List<Step>? = when (g) {
        Goal.SIDES -> when (bug) { null -> Recipe.sides(w); Bug.EYE -> { val d = w["B"] - w["A"]; Recipe.sidesByEye(w, P.polar(d.len * r.nextDouble(0.985, 1.015), d.dir + 60 + r.nextDouble(-1.0, 1.0))) }; else -> null }
        Goal.HALF -> { val d = w["A"] far w["B"]; when (bug) { null -> Recipe.half(w, if (r.nextBoolean()) taken("A", "B") else Guess(d * r.nextDouble(0.84, 0.92))); Bug.GAP -> Recipe.half(w, Guess(d * r.nextDouble(0.84, 0.92))); Bug.EYE -> Recipe.halfByEye(w); Bug.CHANGE -> { val a = d * r.nextDouble(0.64, 0.70); val b = d * r.nextDouble(0.86, 0.94); if (r.nextBoolean()) Recipe.half(w, Guess(a), Guess(b)) else Recipe.half(w, Guess(b), Guess(a)) }; else -> null } }
        Goal.CORNER -> { val s = min(w["X"] far w["O"], w["Y"] far w["O"]); when (bug) { null -> { val k = s * r.nextDouble(0.70, 0.9); Recipe.corner(w, k, if (r.nextBoolean()) k else k * r.nextDouble(0.85, 1.12)) }; Bug.EYE -> Recipe.cornerByEye(w); Bug.ENDS -> Recipe.cornerEnds(w); Bug.FAR -> Recipe.cornerFar(w); Bug.HALVERS -> Recipe.cornerHalvers(w); else -> null } }
        Goal.SQUARE -> { val h = org.navgurukul.geometry.core.geo.gap(w["P"], w["A"], w["B"]); when (bug) { null -> if (h < 1) Recipe.square(w, 66.0, r.nextDouble(90.0, 108.0)) else Recipe.square(w, kotlin.math.hypot(h, r.nextDouble(63.0, 69.0))); Bug.EYE -> Recipe.squareByEye(w); else -> null } }
        else -> null }
    /** Pictures of a recipe: a whole halving line is one picture when a recipe is long. */
    private fun pages(steps: List<Step>): List<Int> = if (steps.size <= 6) (1..steps.size).toList() else listOf(3, 6, 7)
    fun holds(r: Random, g: Goal, bug: String?): Q? { val w = window(g, r); val s = steps(g, w, bug, r) ?: return null; val ok = bug == null || bug == Bug.GAP; val pages = pages(s); val m = Made(w, s); val off = m.off(g).values.minOrNull() ?: 1.0
        if (m.broke != null || !onSheet(m)) return null
        val bugs = LinkedHashMap<String, String?>(); if (!ok) bugs[bug!!] = Q.YES else if (g == Goal.HALF && (s[0] as Swing).by is Guess) bugs[Bug.GAP] = Q.NO
        return q(HOLDS, 0.30 + 0.05 * (min(pages.size, 6) - 2) + if (!ok && off < 0.09) 0.20 else 0.0, if (ok) Q.YES else Q.NO, bugs, Task.Holds(g, w, s, pages, if (ok) null else bug), if (s.size > 3) 3 else 2, r) }
    /** Marks that later steps stand on must be on the sheet, however it is turned. */
    fun onSheet(m: Made): Boolean { val used = m.steps.flatMap { s -> when (s) { is Lath -> listOf(s.a, s.b); is Swing -> listOf(s.pin); else -> emptyList() } }; return used.all { (m.at.getValue(it) far MID) < 160 } }
    fun make(r: Random, g: Goal): Q { val w = window(g, r); val strokes = when (g) { Goal.SIDES -> 2; Goal.HALF -> 3; else -> 4 }; val bugs = when (g) { Goal.CORNER -> listOf(Bug.EYE, Bug.ENDS, Bug.FAR, Bug.HALVERS); Goal.HALF -> listOf(Bug.EYE, Bug.CHANGE); else -> listOf(Bug.EYE) }
        return q(MAKE, 0.35 + 0.10 * min(3, strokes - 2) + if (g == Goal.CORNER) 0.15 else 0.0, Q.EVERY, bugs.associateWith { Q.say(it) }, Task.Make(g, w), if (g == Goal.SIDES) 2 else 3, r) }

    fun miss(r: Random, g: Goal, other: Boolean): Q { while (true) { var w = window(g, r); val letters = if (g == Goal.CORNER) listOf("P", "R", "S", "T", "U", "V") else listOf("C", "D", "F", "G", "H"); val plan: Plan; val hidden: Int; val bugs = LinkedHashMap<String, String?>()
            fun say(s: Step, name: (String) -> String) = Boards.say(s, name)
            when (g) { Goal.SIDES -> { plan = Plan(w).apply { swing("A", taken("A", "B")); swing("B", taken("A", "B")) }; hidden = r.nextInt(2) }
                Goal.HALF -> { if (other) { val a = w["A"]; val b = w["B"]; val e = a + P.polar((a far b) * r.nextDouble(0.70, 0.86), (if (r.nextBoolean()) 1 else -1) * r.nextDouble(100.0, 150.0)); w = Window(w.marks + ("E" to e), w.rails) }; val o = if (other) taken("A", "E") else taken("A", "B")
                    plan = Plan(w).apply { val i = swing("A", o); val j = swing("B", o); val c = cross(i, j); lath(c[0], c[1]) }; hidden = if (other) 1 else r.nextInt(2); if (other) bugs[Bug.GAP] = say(Swing("B", taken("A", "B"))) { it } }
                else -> { val long = if ((w["X"] far w["O"]) > (w["Y"] far w["O"])) "X" else "Y"; val s = if (long == "X") "Y" else "X"; if (angle(w["X"], w["O"], w["Y"]) < 50) continue
                    plan = Plan(w).apply { val i = swing("O", taken("O", s)); val p = cross(if (long == "X") -1 else -2, i).last(); val a = swing(p, taken(p, s)); val b = swing(s, taken(p, s)); lath("O", farthest(cross(a, b), "O")) }; hidden = 1 + r.nextInt(2)
                    if (hidden == 1) bugs[Bug.ENDS] = say(Swing(long, taken("X", "Y"))) { it } } }
            if (!onSheet(Made(w, plan.steps))) continue; val named = names(Made(w, plan.steps), letters)
            return q(MISS, 0.40 + if (other || g == Goal.CORNER) 0.15 else 0.0, say(plan.steps[hidden]) { named[it] ?: it }, bugs, Task.Miss(g, w, plan.steps, hidden, letters), 3, r) } }
    /** Letters for the crossings that are there, in the order they came. */
    fun names(m: Made, letters: List<String>): Map<String, String> { val out = LinkedHashMap<String, String>(); for (n in m.window.marks.keys) out[n] = n; m.steps.forEach { if (it is Dot) out[it.name] = it.name }; m.shown.forEachIndexed { i, id -> out[id] = letters.getOrElse(i) { "" } }; return out }

    fun facts(r: Random, corner: Boolean, same: Boolean, wide: Boolean): Q { val s = r.nextDouble(126.0, 146.0); val half = r.nextDouble(36.0, 50.0); val t = if (same) s else s * if (r.nextBoolean()) r.nextDouble(1.05, 1.09) else r.nextDouble(0.92, 0.95)
        // A kite from two openings, or a rhombus from one. Named as a corner being halved, or as a gap being halved.
        val o = P(0, 0); val p = P.polar(s, half); val q = P.polar(s, -half); val far = meet(Circle(p, t), Circle(q, t)).maxBy { it.x }; val c = P(far.x / 2, 0.0) - MID
        val ps = if (!wide) mapOf("O" to o - c, "P" to p - c, "Q" to q - c, "R" to far - c) else mapOf("C" to o - c, "A" to p - c, "B" to q - c, "D" to far - c)
        val (n0, n1, n2, n3) = ps.keys.toList(); val arcs = if (!wide) listOf(Sworn(n0, listOf(n1, n2), 0), Sworn(n1, listOf(n3), if (same) 0 else 1), Sworn(n2, listOf(n3), if (same) 0 else 1)) else listOf(Sworn(n1, listOf(n0), 0), Sworn(n2, listOf(n0), 0), Sworn(n1, listOf(n3), if (same) 0 else 1), Sworn(n2, listOf(n3), if (same) 0 else 1))
        fun nm(a: String, b: String) = listOf(a, b).sorted().joinToString("")
        val s1 = nm(n0, n1); val s2 = nm(n0, n2); val t1 = nm(n1, n3); val t2 = nm(n2, n3); val spine = nm(n0, n3); val sides = listOf(s1, s2, t1, t2, spine)
        if (!corner) { val like = if (r.nextInt(3) > 0) s1 else t1; val twin = if (like == s1) s2 else t2; val all = listOf(s1, s2, t1, t2) - like; val right = if (same) all else listOf(twin)
            return q(FACTS, 0.55 + if (same) 0.1 else 0.0, letters(right), if (same) emptyMap() else mapOf(Bug.EYE to letters(all)), Task.Facts(ps, arcs, sides, like, sides - like), 3, r) }
        val like = "$n1$n0$n3"; val twin = "$n2$n0$n3"; val a = "$n1$n3$n0"; val b = "$n2$n3$n0"; val right = if (same) listOf(twin, a, b) else listOf(twin)
        return q(FACTS, 0.75 + if (same) 0.1 else 0.0, letters(right), if (same) emptyMap() else mapOf(Bug.EYE to letters(listOf(twin, a, b))), Task.Facts(ps, arcs, sides, like, listOf(twin, a, b)), 4, r) }
    /** Sides that the arcs of [t] promise to be as long as its [Task.Facts.like], or corners that follow. Worked out from the promises, not from lengths. */
    fun promised(t: Task.Facts): Set<String> { fun nm(a: String, b: String) = listOf(a, b).sorted().joinToString("")
        val open = HashMap<String, Int>(); for (a in t.arcs) for (m in a.marks) open[nm(a.pin, m)] = a.opening
        if (t.like.length == 2) return t.sides.filter { it != t.like && open[it] != null && open[it] == open[t.like] }.toSet()
        fun three(c: String): List<Any?> { val (x, v, y) = c.map { "$it" }; val spine = nm(v, y); return listOf(open[nm(v, x)], spine, open[nm(x, y)]) }
        val me = three(t.like); return t.among.filter { three(it) == me }.toSet() }

    fun of(r: Random, family: String, world: World, want: Double = 0.4, bug: String? = null): Q { val hard = r.nextDouble() < want + 0.15; val more = r.nextDouble() < want
        return when (family) { ARC -> arc(r, hard || bug != null, more && bug == null); WALK -> walk(r, 2 + r.nextInt(if (hard) 4 else 2), if (more) 1 + r.nextInt(3) else 0, world)
            MEET -> if (bug == Bug.MEET) meet(r, 0, true, false) else if (bug == Bug.GAP) meet(r, 2, true, false).let { q -> if ((q.task as Task.Meet).run { r1 == d }) of(r, family, world, want, bug) else q } else { val e = !hard || r.nextInt(3) == 0; val times = if (more) 1 else if (r.nextBoolean()) 2 else 0; meet(r, times, e, want > 0.45 && r.nextBoolean()) }
            CUT -> cut(r, bug == null && !hard, bug == null && more)
            HOLDS -> { while (true) { val g = if (bug == null || bug == Bug.EYE) (if (more) listOf(Goal.CORNER, Goal.SQUARE, Goal.CORNER) else listOf(Goal.SIDES, Goal.HALF)).random(r) else if (bug == Bug.CHANGE || bug == Bug.GAP) Goal.HALF else Goal.CORNER
                val b = bug ?: if (r.nextInt(5) < 2) null else (when (g) { Goal.CORNER -> listOf(Bug.EYE, Bug.ENDS, Bug.FAR, Bug.HALVERS); Goal.HALF -> listOf(Bug.EYE, Bug.CHANGE, Bug.GAP); else -> listOf(Bug.EYE) }).random(r); holds(r, g, b)?.let { return it } }; @Suppress("UNREACHABLE_CODE") error("") }
            MAKE -> make(r, if (bug in setOf(Bug.ENDS, Bug.FAR, Bug.HALVERS)) Goal.CORNER else if (bug == Bug.CHANGE) Goal.HALF else if (!hard) (if (more) Goal.HALF else Goal.SIDES) else if (more) Goal.CORNER else Goal.SQUARE)
            MISS -> { val g = if (bug == Bug.GAP) Goal.HALF else if (bug == Bug.ENDS) Goal.CORNER else if (!hard) listOf(Goal.SIDES, Goal.HALF).random(r) else listOf(Goal.HALF, Goal.CORNER).random(r); miss(r, g, g == Goal.HALF && (hard || bug == Bug.GAP)) }
            else -> facts(r, hard && bug == null, more && bug == null, r.nextBoolean()) } }
    /** A question near [want], of any family that can be had so hard or so easy. */
    fun near(r: Random, want: Double, world: World): Q { val all = List(32) { of(r, ALL[it % ALL.size], world, if (it < 16) want else r.nextDouble()) }; val best = all.minOf { abs(it.difficulty - want) }; return all.filter { abs(it.difficulty - want) <= best + 0.06 }.random(r) }
    /** A question in which this wrong rule gives itself away. */
    fun forBug(r: Random, bug: String, world: World): Q { val f = when (bug) { Bug.CROSS -> ARC; Bug.MEET, Bug.GAP -> MEET; Bug.CHANGE -> CUT; else -> HOLDS }; while (true) of(r, f, world, 0.3, bug).let { if (bug in it.bugAnswers) return it } }

}
