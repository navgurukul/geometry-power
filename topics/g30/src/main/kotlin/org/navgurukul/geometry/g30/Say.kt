package org.navgurukul.geometry.g30

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import kotlin.math.abs

// What is said about each piece of work. Plain functions, so that LogicTest can read every sentence.

internal val MIDDLE = P(Boards.W / 2, Boards.W / 2)
/** A window turned as this learner's eye needs it, about the middle of the sheet. The degrees are given too, for steps that hold a direction. */
internal class Posed(val window: Window, val by: Double, val look: Look)
internal fun posed(stage: Stage, w: Window): Posed { val ps = w.ps; val f = stage.pose().posing(ps, stage.rng, closed = ps.size > 2); val a = (f(P(1, 0)) - f(P(0, 0))).dir; val g = w.map { spin(it, MIDDLE, a) }; return Posed(g, a, Look.of(g.ps, closed = ps.size > 2)) }
internal fun turned(steps: List<Step>, by: Double) = steps.map { if (it is Dot) Dot(it.name, it.from, P.polar(it.by.len, it.by.dir + by)) else it }
/** Crossings that a later step stands on. */
internal fun used(steps: List<Step>) = steps.flatMap { s -> when (s) { is Lath -> listOf(s.a, s.b); is Swing -> listOf(s.pin) + ((s.by as? Taken)?.let { listOf(it.a, it.b) } ?: emptyList()); else -> emptyList() } }.filter { '.' in it }.toSet()
internal fun lettersFor(g: Goal) = when (g) { Goal.CORNER -> listOf("P", "Q", "R", "S", "T", "U", "V"); Goal.SQUARE -> listOf("C", "D", "E", "F", "G", "H"); else -> listOf("C", "D", "E", "F", "G", "H") }

internal fun both(s: Collection<String>) = s.sorted().let { if (it.size < 2) it.joinToString("") else it.dropLast(1).joinToString(", ") + " and " + it.last() }
/** One step told as the hands do it. */
internal fun told(steps: List<Step>, i: Int, name: (String) -> String): String { val s = steps[i]; return when (s) {
    is Dot -> "Dot ${s.name}, put 'by eye'."
    is Lath -> "Lath through ${name(s.a)} and ${name(s.b)}."
    is Swing -> { val before = steps.take(i).filterIsInstance<Swing>().lastOrNull(); val by = s.by; if (by is Taken) "Pin on ${name(s.pin)}, opening '${listOf(name(by.a), name(by.b)).sorted().joinToString("")}'." else if (before == null) "Pin on ${name(s.pin)}, opened 'by hand'." else if (before.by == by) "Pin on ${name(s.pin)}, the 'same' opening." else "Pin on ${name(s.pin)}, opened 'again'." } } }
/** The picture on page [k] of somebody's steps. */
internal fun toldPage(t: Task.Holds, k: Int, name: (String) -> String): String { val from = if (k == 0) 0 else t.pages[k - 1]; if (t.pages[k] - from == 1) return told(t.steps, from, name)
    val pins = t.steps.subList(from, t.pages[k]).filterIsInstance<Swing>().map { name(it.pin) }; return if (k == 0) "Gap ${both(pins).replace(" and ", "")} halved: equal swings, then the 'lath'." else "Gap ${both(pins).replace(" and ", "")} halved in the same way." }

/** What a wrong rule missed. */
internal fun missed(goal: Goal, bug: String?): String = when (bug) {
    Bug.EYE -> "A mark put 'by eye' has no reason to fit another window."
    Bug.ENDS -> "X and Y are not equally far from O, so they are no 'fair' pins."
    Bug.FAR -> "The middle of XY is fair to X and Y, not to the two 'arms'."
    Bug.HALVERS -> "That crossing is fair to O, X and Y, but not to the two 'arms'."
    Bug.CHANGE -> "The 'opening' changed, so the crossings lie nearer one end."
    else -> when (goal) { Goal.SIDES -> "No mark here is 'one opening' from both ends."; Goal.HALF -> "Some mark on that line is not 'fair' to A and B."; Goal.BEYOND -> "None of these marks lies 'straight' beyond B."; Goal.CORNER -> "Some mark on that line is not 'fair' to both arms."; Goal.SQUARE -> "That line 'leans': it is not square-on in every window." } }
internal fun reached(goal: Goal) = when (goal) { Goal.SIDES -> "AB, BC and CA are 'one opening', in every window."; Goal.HALF -> "Both crossings are 'fair' to A and B, in every window."; Goal.CORNER -> "Every place on that line is 'fair' to both arms, in every window."
    Goal.SQUARE -> "P and the crossing are 'fair' to the same two marks: square-on."; Goal.BEYOND -> "Three equal-sided triangles stand round B: a 'straight' line." }

/** The same without a word about how, for a drawing that found its own way there. */
internal fun plain(goal: Goal) = when (goal) { Goal.HALF -> "A and B get 'equal' halves, in every window."; Goal.SQUARE -> "Your line is 'square-on' to AB, in every window."; else -> reached(goal) }
/** Whether the line [what] came from places fair to two marks, as the usual words about it say. There are other true ways: swings from A and from B through P make a square-on line too. */
internal fun fairly(goal: Goal, made: Made, what: String?): Boolean { val r = what?.takeIf { it.startsWith("s") }?.drop(1)?.toIntOrNull()?.let { made.rule(it) }; val w = made.window; val tiny = 1e-6
    fun fair(p: P, x: P, y: P) = abs((p far x) - (p far y)) < tiny
    return when (goal) { Goal.HALF -> r != null && fair(r.a, w["A"], w["B"]) && fair(r.b, w["A"], w["B"])
        Goal.SQUARE -> { val pins = made.steps.filterIsInstance<Swing>().mapNotNull { made.at[it.pin] }.filter { !it.near(w["P"], tiny) }; r != null && pins.any { x -> pins.any { y -> (x far y) > tiny && fair(r.a, x, y) && fair(r.b, x, y) } } }
        else -> true } }

/** After the answer: what is so, and what the learner's answer would mean. */
internal fun after(q: Q, given: String): Pair<String, String> { val right = given == q.answer; return when (val t = q.task) {
    is Task.Arc -> { val on = q.answer.split(" ").toSet(); val said = given.split(" ").toSet(); val lost = on - said; val more = said - on
        if (right) "The pencil passes ${both(on)}. Each is 'one opening' from A." to "" else if (lost.isNotEmpty()) "It passes ${both(lost)} too. 'Every' place on its way is one opening from A." to "" else "The pencil misses ${both(more)}. The gap from A is not 'one opening'." to "" }
    is Task.Walk -> (if (t.m == 0) "${t.n} × ${t.p} = ${t.n * t.p}. The opening 'carried' the same gap every time." else "${t.n} × ${t.p} on, ${t.m} × ${t.q} back: tick '${q.answer}'.") to ""
    is Task.Meet -> (when (q.answer) { "0" -> if (t.r1 + t.r2 < t.d) "Together, the openings are 'shorter' than the gap. The circles never meet." else "One circle lies 'inside' the other. They never meet."
        "1" -> if (t.r1 + t.r2 == t.d) "End to end, the openings 'just' fill the gap. They touch once, on AB." else "The smaller circle touches the big one from 'within', once."
        else -> "Along AB the openings 'overlap', so the circles cross once on each side." }) to ""
    is Task.Cut -> (when (q.answer) { Q.MID -> "The openings are 'equal', so both crossings are fair to A and B: halfway."; Q.NEAR_A -> "A has the 'smaller' opening, so the crossings lie nearer A."; else -> "B has the 'smaller' opening, so the crossings lie nearer B." }) to (if (q.answer == Q.MID) "The line is 'square-on' to AB." else "The line is still 'square-on' to AB.")
    is Task.Holds -> (if (q.answer == Q.YES) (if (t.goal == Goal.HALF && (t.steps[0] as? Swing)?.by is Guess) "Any opening does, if it is the 'same' at both ends and the arcs meet." else reached(t.goal)) else missed(t.goal, t.bug)) to ""
    is Task.Make -> (if (right) plain(t.goal) else missed(t.goal, q.bug(given))) to ""
    is Task.Miss -> (if (right) (if (t.goal == Goal.SIDES) "Now C is 'one opening' from A and from B, everywhere." else "Both pins sent the 'same' opening, so the line is fair again.") else "In other windows the last ${if (t.goal == Goal.SIDES) "mark" else "line"} slides off with that swing.") to if (right) "" else "It was: ${q.answer}."
    is Task.Facts -> { val must = q.answer.split(" ").toSet(); val said = given.split(" ").toSet(); val more = said - must; if (t.like.length == 2) (if (right) "The same opening drew them all. So they 'must' be equal." else if (more.isNotEmpty()) "${both(more)} may 'look' as long, but the compass was opened again." else "${both(must - said)} came from the 'same' opening too.") to ""
        else (if (right) "Three pairs of equal 'sides' make the two triangles twins." else if (more.isNotEmpty()) "${both(more.map { "∠$it" })} may 'look' as big, but no arc promises it." else "${both((must - said).map { "∠$it" })} must be as big too, by the same three 'sides'.") to "" } } }

/** Whether two numbers are the same for a hand that slides. */
internal fun close(a: Double, b: Double, by: Double) = abs(a - b) <= by
