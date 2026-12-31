package org.navgurukul.geometry.g30

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import kotlin.math.abs

/** "No two windows match": one set of hands, three windows. Three visits to the same wall, each with another job. */
@Composable internal fun EveryWindow(stage: Stage) { var ending by remember { mutableStateOf<Keepsake?>(null) }; val k = ending; val q = remember { when (stage.depth.coerceIn(1, 3)) { 1 -> Make.arc(stage.rng, short = true, crowded = false); 2 -> Make.of(stage.rng, Make.CUT, stage.world, 0.3); else -> Make.of(stage.rng, Make.HOLDS, stage.world, 0.5, listOf(Bug.ENDS, Bug.FAR, Bug.HALVERS).random(stage.rng)) } }
    if (k != null) Question(stage, q, "Back to the wall") { _, _ -> stage.done(k) } else when (stage.depth.coerceIn(1, 3)) { 1 -> ThreeEqual(stage) { ending = it }; 2 -> Halving(stage) { ending = it }; else -> TwoFair(stage) { ending = it } } }

// ------------------------------------------------------------------ depth 1: three equal gaps

@Composable private fun ThreeEqual(stage: Stage, end: (Keepsake) -> Unit) { val pose = remember { posed(stage, Make.gap(132.0)) }; val w = pose.window; var beat by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val key = remember { stage.rng.nextInt() }
    val eye = remember { Desk(w, listOf("C"), dots = listOf("C")).apply { pick(Tool.DOT) } }; val desk = remember { Desk(w, listOf("C", "D"), strict = true) }; val now = if (beat < 2) eye else desk
    val shown = remember(beat) { when (beat) { 1 -> outcomes(Goal.SIDES, w, eye.steps, "C", key, false); 3 -> { val v = judge(Goal.SIDES, w, desk.steps); outcomes(Goal.SIDES, w, desk.steps, v.what, key, v.always) }; else -> emptyList() } }; val run by rememberRun(if (shown.isEmpty()) null else beat, stage.still, 2800)
    val from = desk.steps.filterIsInstance<Swing>().map { it.pin }.toSet(); val same = desk.steps.all { it is Swing && it.by == taken("A", "B") }; val crossed = from.containsAll(setOf("A", "B")) && desk.marks.size > 2 && same; val ok = beat == 3
    LaunchedEffect(crossed) { if (crossed) sounds.good() }
    val say = when { beat == 0 -> "Put a 'dot' that makes three 'equal' gaps with A and B."; beat == 1 -> "Rehana copied your hand in three windows. Your hand gave no 'reason'."
        ok -> "One opening, two swings. It fits 'every' window."
        desk.held == null -> "Pull from A to B. The compass will 'keep' that gap."; from.isEmpty() -> if (desk.pinOn == null) "Stand the pin on A or on B." else "Now pull the pencil round. The 'opening' cannot change."
        crossed -> "They cross at a place 'one opening' from A and from B."; from.size == 1 -> if (desk.pinOn == from.first()) "This arc is 'one opening' from ${from.first()} all along. Carry the 'same' opening to ${other(from.first())}." else "Swing it 'round' here too."
        else -> "Swing far enough round for the arcs to 'cross'." }
    val sums = @Composable { if (beat >= 2 && from.isNotEmpty()) Reach { if (ok) Sum("AB = BC = CA", true) else { if ("A" in from) Sum(if (crossed) "AC = AB" else "arc from A: AB"); if ("B" in from) Sum(if (crossed) "BC = AB" else "arc from B: AB") } } }
    Place(say, if (beat == 0) "Tap the paper, and again to move it." else if (beat == 2) desk.note else "", high = 124, pad = { when (beat) { 0 -> Go("Open the shutters", eye.steps.isNotEmpty()) { beat = 1; sounds.thud() }; 1 -> Go("Take the compass") { beat = 2 }
        2 -> { sums(); if (crossed) Go("Open the shutters") { beat = 3; sounds.good() } else Tools(desk, listOf(Tool.COMPASS), hand = false) }
        else -> { sums(); Go("Go on") { end(Keepsake("Every place on an arc is one opening from its pin. Two swings with the gap itself make three equal gaps.", "AB = BC = CA", "It fitted three windows, and nobody measured.")) } } } }) {
        Bench(shown, { run }, maxHeight) { DeskView(now, tools = beat == 0 || beat == 2 && !crossed, compass = beat == 2, says = "Paper with two marks", over = { plot -> if (crossed) desk.marks.firstOrNull { it !in w.marks }?.let { c -> star(plot.at(w["A"]), plot.at(w["B"]), plot.at(desk.at(c)), 0.166f, stone = Hue.glow.copy(alpha = 0.5f), light = Hue.paper) } }) } } }
private fun other(m: String) = if (m == "A") "B" else "A"

// ------------------------------------------------------------------ depth 2: pull them wider

@Composable private fun Halving(stage: Stage, end: (Keepsake) -> Unit) { val t = remember { Twins(posed(stage, Make.gap(136.0)).window, 0.62) }; val start = remember { Twins(t.w, 0.62) }; val next = remember { posed(stage, Make.gap(118.0)).window }; val order = remember { listOf(0, 1, 2).shuffled(stage.rng) }; var beat by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<Int?>(null) }; val key = remember { stage.rng.nextInt() }; val sounds = LocalSounds.current
    if (beat == 6) { Workshop(stage, Goal.HALF, next, "Now 'halve' this gap, for every window.", hints = listOf("Which two marks can the 'pin' stand on?", "'One' opening from both, then the lath."), key = key) { _, shown -> end(Keepsake(if (shown) "Equal swings from both ends cross on one straight line. That line halves the gap." else "Join two places fair to both ends: the line halves the gap, square-on.", "AC = BC,  AM = MB,  ⟂", "Any opening will do, if it stays the same and the arcs meet.")) }; return }
    val far = t.widest > 0.95 && beat == 1; val kissed = beat == 2 && t.least <= 0.5001; val slid = beat == 5 && abs(t.cut - 0.5) > 0.07; val fold by rememberRun(if (beat == 4) 1 else null, stage.still, 1700)
    LaunchedEffect(far, kissed) { if (far || kissed) sounds.good() }
    val say = when (beat) { 0 -> "Which 'path' will the crossing take, as both open wider?"; 1 -> if (!far) "Now pull a 'pencil' away from its pin." else if (order[bet!!] == 2) "Path ${bet!! + 1}, as you said: dead 'straight', however wide they open." else "Not path ${bet!! + 1}. The crossing runs dead 'straight', however wide they open."
        2 -> if (!kissed) "Now bring them closer, until the arcs only just 'touch'." else if (t.kiss) "They 'kiss' exactly halfway. Any closer, and they never meet." else if (t.ps.isEmpty()) "Now they 'never' meet: together they are shorter than the gap." else "They cross again, on the same 'straight' line."
        3 -> "Two crossings are enough to lay the 'lath'. What if you fold along it?"; 4 -> "A lands on B. The line 'halves' the gap, square-on."; else -> if (!slid) "Now widen the 'blue' compass alone." else "The line 'slides' off the middle. Both openings must stay the same." }
    Place(say, high = 124, pad = { when (beat) { 0 -> { Reach { for (i in 0..2) Pick("Path ${i + 1}", on = bet == i, tight = true) { bet = i } }; Go("Try it", bet != null) { beat = 1; t.forget() } }
        1 -> { if (far) Go("Now closer") { beat = 2; t.open(true, 0.9 * t.d); t.forget() } else Reach { Openers(t) } }; 2 -> { Reach { Openers(t); if (kissed) Go("Lay the lath") { t.open(true, 0.76 * t.d); beat = 3 } } }
        3 -> Go("Fold the paper") { beat = 4; sounds.pop() }; 4 -> { Reach { Sum("AM = MB"); Sum("line ⟂ AB") }; Go("Unfold it") { t.linked = false; t.trail.clear(); beat = 5 } }
        else -> { Reach { if (!slid) Openers(t) else Go("My turn") { beat = 6 } } } } }) {
        TwinView(t, beat, tools = beat == 1 && !far || beat == 2 || beat == 5, lath = beat in 3..5, chalk = beat in 1..3, fold = { fold.takeIf { beat == 4 } ?: 0f }, tags = if (beat == 0) pathTags(t, order) else emptyList()) { plot -> if (beat <= 1) paths(plot, start, order, bet, if (beat == 0) 1f else 0.45f) } } }

// ------------------------------------------------------------------ depth 3: one recipe, two more jobs

@Composable private fun TwoFair(stage: Stage, end: (Keepsake) -> Unit) { val corner = remember { posed(stage, Make.corner(if (stage.rng.nextBoolean()) stage.rng.nextDouble(44.0, 54.0) else stage.rng.nextDouble(66.0, 74.0), 198.0, 92.0, stage.rng.nextBoolean())).window }; val square = remember { posed(stage, Make.line(if (stage.rng.nextBoolean()) 0.0 else 84.0, Make.beside(stage.rng))).window }; var job by remember { mutableIntStateOf(0) }; val key = remember { stage.rng.nextInt() }; var helped by remember { mutableStateOf(false) }
    if (job == 0) Workshop(stage, Goal.CORNER, corner, "Find the line that 'folds' one arm onto the other.", "The other windows have other arms.", listOf("Which two places on the arms are 'fair' to O?", "Swing from O across 'both' arms first.", "Then swing the same opening from each of those two."), key, "One more job", good = "Two fair marks, then a place 'fair to both': the arms fold together.") { _, s -> helped = helped || s; job = 1 }
    else Workshop(stage, Goal.SQUARE, square, "Now a line through P, 'square-on' to AB.", "Does your last recipe help?", listOf("Which two places on AB are 'fair' to P?", "Swing from P so that it cuts AB 'twice'.", "Then find a place fair to those two."), key + 1, good = "The same recipe: two 'fair marks', then a place fair to both.") { _, s -> helped = helped || s
        end(Keepsake("Make two fair marks. Then find a place fair to both. One recipe halves a corner and makes a square-on line.", "∠XOR = ∠ROY,  PQ ⟂ AB", if (helped) "You saw it work in windows of every shape." else "Your own strokes held in windows of every shape.")) } }
