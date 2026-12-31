package org.navgurukul.geometry.g30

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import kotlin.random.Random

/** Steps that come out right in two windows and wrong in the third, because something that happens to be equal in two is not equal there. */
internal class Dark(val goal: Goal, val windows: List<Window>, val steps: List<Step>, /** Steps where the fault really comes in. */ val faulty: Set<Int>, /** The learner keeps the steps before this one. */ val redo: Int)
internal fun dark(r: Random, corner: Boolean): Dark { val flip = if (r.nextBoolean()) 1 else -1
    if (!corner) { fun w(d: Double, e: Double, at: Double) = Window(mapOf("A" to P(-d / 2, 0.0), "B" to P(d / 2, 0.0), "E" to P(-d / 2, 0.0) + P.polar(e, at * flip)), listOf(Rail("A", "B"))).map { it + MIDDLE }
        val ws = listOf(w(128.0, 128.0, 112.0), w(104.0, 104.0, 74.0), w(150.0, r.nextDouble(98.0, 106.0), 98.0)); val s = Plan(ws[2]).apply { val i = swing("A", taken("A", "B")); val j = swing("B", taken("A", "E")); val c = pair(i, j); lath(c[0], c[1]) }.steps; return Dark(Goal.HALF, ws, s, setOf(1), 1) }
    fun w(c: Double, x: Double, y: Double) = Make.corner(c, x, y, false).let { w -> if (flip < 0) Window(w.marks + ("Y" to w["O"] + P.polar(y, -c)), w.rails).map { it + P(0.0, 0.5 * y) } else w }
    val ws = listOf(w(48.0, 132.0, 132.0), w(76.0, 110.0, 110.0), w(r.nextDouble(54.0, 66.0), 168.0, r.nextDouble(74.0, 84.0))); return Dark(Goal.CORNER, ws, Recipe.cornerEnds(ws[2]), setOf(0, 1), 0) }
/** The window moved so that its marks and the crossings that matter lie in the middle of the paper. */
internal fun middled(w: Window, steps: List<Step>): Window { val m = Made(w, steps); val ps = w.ps + used(steps).mapNotNull { m.at[it] }; val c = P((ps.minOf { it.x } + ps.maxOf { it.x }) / 2, (ps.minOf { it.y } + ps.maxOf { it.y }) / 2); return w.map { it - c + MIDDLE } }
internal fun aboutStep(d: Dark, i: Int) = if (d.goal == Goal.HALF) when (i) { 0 -> "That swing keeps its word: all of it is as far from A as 'B' is."; 1 -> "AE is as long as AB in two windows. In the dark one it 'is not'."; else -> "The 'lath' only joins the crossings. Are they fair to A and to B?" }
    else when (i) { 0, 1 -> "X and Y are 'fair' pins only if the arms match. Here they do not."; else -> "The 'lath' is no trouble. Which marks is its crossing 'fair' to?" }

/** "Which step broke it?" Two windows bright, one dark. Go through the steps, find the one that has no reason, and do it better. */
@Composable internal fun DarkWindow(stage: Stage) { val corner = stage.depth >= 3; val d = remember { val raw = dark(stage.rng, corner); val pose = posed(stage, raw.windows[2]); val turn = pose.by; Dark(raw.goal, raw.windows.map { w -> middled(w.map { spin(it, MIDDLE, turn) }, raw.steps) }, raw.steps, raw.faulty, raw.redo) }; val key = remember { stage.rng.nextInt() }
    val q = remember { Make.of(stage.rng, Make.HOLDS, stage.world, 0.4, if (corner) listOf(Bug.FAR, Bug.HALVERS).random(stage.rng) else Bug.CHANGE) }; var at by remember { mutableIntStateOf(d.steps.size) }; var said by remember { mutableStateOf<Int?>(null) }; var part by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; var seen by remember { mutableStateOf(emptySet<Int>()) }
    if (part == 1) { Workshop(stage, d.goal, d.windows[2], if (corner) "Do it again, with two marks that 'are' fair to O." else "Do that step again, so that it 'must' be right.", if (corner) "" else "The first swing, from A, is still there.", if (corner) listOf("Swing from O across 'both' arms first.", "Then one opening from each of those two marks.") else listOf("What must be the 'same' at A and at B?", "Which opening did A get?"), key, start = d.steps.take(d.redo)) { _, _ -> part = 2 }; return }
    if (part == 2) { Question(stage, q, "Finish") { _, _ -> stage.done(Keepsake("A step is safe when it has a reason in every window, not when it looks right in one.", if (corner) "OP = OQ first, then PR = QR" else "AC = BC", "You found the step that held only where ${if (corner) "both arms were equal" else "AB and AE were equal"}.")) }; return }
    val what = remember { judge(d.goal, d.windows[2], d.steps).what }; val full = at == d.steps.size; val shown = remember(at) { d.windows.map { Shown(d.goal, Made(it, d.steps.take(at)), if (full) what else null) } }; val run by rememberRun(1, stage.still, 2400)
    val desk = remember(at) { Desk(d.windows[2], if (corner) listOf("R") else listOf("C", "D"), d.steps.take(at), only = used(d.steps)) }; val found = said != null && said in d.faulty
    val now = at - 1; val whole = remember { Desk(d.windows[2], if (corner) listOf("R") else listOf("C", "D"), d.steps, only = used(d.steps)) }; val told = remember { List(d.steps.size) { i -> told(d.steps, i) { n -> whole.called[n] ?: n } } }
    Place(said?.let { aboutStep(d, it) } ?: if (seen.isEmpty()) "The 'same' steps in three windows: why is one dark?" else "Which step is right in two windows only by 'luck'?", if (found) "" else if (seen.isEmpty() && said == null) "Go through its steps, below." else "Step ${now + 1}: ${told[now]}", high = 124, pad = {
        if (found) Go("Do it better") { part = 1 } else { Reach { for (i in d.steps.indices) Pick("${i + 1}", on = seen.isNotEmpty() && now == i, says = "Step ${i + 1}") { at = i + 1; seen = seen + i; said = null } }; Go("This step", seen.isNotEmpty() && said != now) { said = now; if (now in d.faulty) sounds.good() else sounds.pop() } } }) {
        Bench(shown, { run }, maxHeight, picked = 2) { DeskView(desk, tools = false, compass = false, says = "The dark window, large, after step $at", over = { plot -> if (found && !corner) { val w = desk.window; equalTick(plot, w["A"], w["B"], 1, Hue.one); unlike(plot, w["A"], w["E"]) }; if (found && corner) { val w = desk.window; val s = minOf(w["X"] far w["O"], w["Y"] far w["O"]); val long = if ((w["X"] far w["O"]) > s + 1) "X" else "Y"; val p = w["O"] + (w[long] - w["O"]).unit * s; excess(plot, p, w[long]) } }) } } }
private fun DrawScope.unlike(plot: Plot, a: P, b: P) { drawLine(Hue.miss, plot.at(a), plot.at(b), 3 * density); equalTick(plot, a, b, 2, Hue.miss) }
/** The piece by which one arm is longer than the other. */
private fun DrawScope.excess(plot: Plot, a: P, b: P) = drawLine(Hue.miss, plot.at(a), plot.at(b), 6 * density, StrokeCap.Round)
