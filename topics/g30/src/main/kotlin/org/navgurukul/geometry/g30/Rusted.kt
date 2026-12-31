package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val UNIT = 26.0; private const val STUCK = 3.0
/** A gap that needs [n] steps in from each end, well inside the limits, for a compass stuck at 3. */
internal fun walkIn(r: Random, n: Int): Double { while (true) { val d = r.nextInt(7, 24).toDouble(); val left = d - 2 * STUCK * n; if (stepsIn(d, STUCK) == n && left in 2.0..5.0) return d } }

/** "The compass that won't open": 3 will never reach across 10. But equal steps in from both ends keep the same middle. */
@Composable internal fun Rusted(stage: Stage) { val w = remember { posed(stage, Make.gap(10 * UNIT)).window }; val desk = remember { Desk(w, listOf("C", "D", "E", "F"), most = 7, stuck = STUCK * UNIT) }; var part by remember { mutableIntStateOf(0) }; var hint by remember { mutableIntStateOf(0) }; var miss by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val q = remember { Make.meet(stage.rng, if (stage.rng.nextBoolean()) 0 else 1, equal = true, words = false) }; var bet by remember { mutableStateOf<Int?>(null) }; var gone by remember { mutableIntStateOf(0) }; val need = remember { stage.rng.nextInt(2, 4) }; val gap = remember { walkIn(stage.rng, need) }
    if (part == 3) { Question(stage, q, "Finish") { _, _ -> stage.done(Keepsake("A compass stuck at one opening still halves any gap: step in equally from both ends, and the middle stays.", "10 − 3 − 3 = 4", "3 could not reach across 10, but it could across what was left.")) }; return }
    if (part == 2) { WalkIn(stage, gap, need, bet, gone, { bet = it }, { gone = it }) { part = 3 }; return }
    val inner = desk.steps.filterIsInstance<Swing>().map { it.pin }.toSet() - setOf("A", "B"); val fair = desk.marks.any { val p = desk.at(it); gapToPiece(p, w["A"], w["B"]) > 1.0 && abs((p far w["A"]) - (p far w["B"])) < 1e-6 }; val pins = desk.steps.filterIsInstance<Swing>().map { it.pin }.toSet(); val ends = pins.containsAll(setOf("A", "B")); val v = remember(desk.steps) { judge(Goal.HALF, w, desk.steps) }; val laths = desk.steps.any { it is Lath }; val fold by rememberRun(if (part == 1) 1 else null, stage.still, 1700); val line = v.what?.takeIf { v.here < 1e-6 && it.startsWith("s") }?.drop(1)?.toIntOrNull()?.let { desk.made.rule(it) }
    val hints = listOf("What did your two arcs 'cut off' on AB?", "Is what is left still 'fair': the same middle?", "Stand the pin where an arc cuts AB.")
    val say = when { part == 1 -> "A lands on B: the rusty compass 'halved' it."; miss != null -> miss!!; !ends -> "Can a compass rusted 'stuck' at 3 halve a gap of 10?"; inner.isEmpty() -> "From the ends the arcs 'never' meet. But look what they cut off."; !laths && !fair -> if (inner.size == 1) "Do the same from the 'other' side of what is left." else "Are those two pins 'equally' far in, from A and from B?"; !laths -> "Now they 'cross': lay the lath."; else -> "Fold, and see if the lath 'halved' AB." }; LaunchedEffect(desk.steps) { miss = null }
    Place(say, if (part == 1) "What was left had the same 'middle'." else desk.note.ifEmpty { if (miss != null) "" else if (hint > 0) hints[hint - 1] else if (desk.steps.isEmpty()) desk.help else "" }, high = 176, pad = { if (part == 1) Go("A longer gap") { part = 2 } else { Tools(desk, listOf(Tool.COMPASS, Tool.LATH), hand = false, onDraw = { miss = null }); Reach { if (hint < hints.size) Pick(if (hint == 0) "A hint" else "One more", tight = true) { hint++; miss = null }; Go("Fold it", laths) { if (line != null) { part = 1; sounds.good() } else { miss = "That line is not 'fair' to A and B. Which crossings are?"; sounds.thud() } } } } }) {
        DeskView(desk, tools = part == 0, compass = part == 0, says = "A long gap AB and a compass stuck at a small opening", fold = { fold }, crease = line?.let { it.a to it.b }, flap = w["A"], onDraw = { miss = null }) } }

/** What is left between the pins after [n] steps in from each end; below 0 when they have passed each other. */
internal fun leftOver(d: Double, n: Int) = d - 2 * STUCK * n
/** Whether the two swings then cross. The pins may have passed each other, as long as they are not too far apart again. */
internal fun reaches(d: Double, n: Int) = abs(leftOver(d, n)).let { it > 1e-9 && it < 2 * STUCK - 1e-9 }
internal fun walked(d: Double, n: Int, need: Int): String { val left = leftOver(d, n); return when { reaches(d, n) && left > 0 -> "After $n step${if (n == 1) "" else "s"} from each end, ${nice(left)} is left. 3 + 3 reaches 'across'."
    reaches(d, n) -> "The pins 'passed' each other, and it still works: the middle never moved."
    n < need -> "After $n step${if (n == 1) "" else "s"} from each end, ${nice(left)} is left. 3 + 3 is 'too short'."
    else -> "The pins passed each other and stand ${nice(-left)} apart. 3 + 3 is 'too short' again." } }

/** How many steps in from each end, before two swings can cross? The learner bets, then the pins walk. */
@Composable private fun WalkIn(stage: Stage, d: Double, need: Int, bet: Int?, gone: Int, onBet: (Int) -> Unit, onGo: (Int) -> Unit, end: () -> Unit) { val b = bet ?: 0; val run by rememberRun(if (gone > 0) gone else null, stage.still, 700 * b + 900); val left = leftOver(d, b); val done = gone > 0; val ok = done && reaches(d, b); val sounds = LocalSounds.current
    // The gap slants, as the learner's other pictures do, but not so much that the walking legs would hide it.
    val lean = remember { short(posed(stage, Make.gap(10 * UNIT)).by * 2) / 2 * 0.36 }
    fun go(n: Int) { onBet(n); onGo(gone + 1); if (reaches(d, n)) sounds.good() else sounds.pop() }
    Place(if (!done) "How many steps in from 'each' end, before the arcs cross?" else walked(d, b, need), if (ok) "${nice(d)}" + " − 3 − 3".repeat(b) + " = ${nice(left)}" else if (!done) "The gap is ${nice(d)}, the opening still 3." else "", high = 72, pad = { Reach { if (!done) { for (i in 1..4) Pick("$i", on = bet == i, says = "$i step${if (i > 1) "s" else ""}") { onBet(i) }; Go("Walk in", bet != null) { go(b) } } else if (ok) Go("Go on") { end() } else if (b < need) Go("One more step") { go(b + 1) } else Go("One step less") { go(b - 1) } } }) { val names = rememberNames(); val u = 256.0 / d; val x = P.polar(1.0, lean); val a = MIDDLE - x * 128.0; val z = MIDDLE + x * 128.0
        Box(Modifier.fillMaxSize()) { Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A gap of ${nice(d)} and a compass stuck at 3" + if (done) ", after $b steps in from each end" else "" }) { val plot = sheetPlot(size, density); plot.ink.clear(); paper(paperRect()); side(plot, a, z, Hue.ink, 3.dp); val total = run * (b + 0.9f); val k = if (done) total.toInt().coerceAtMost(b) else 0; val f = if (done && k < b) total - k else 0f
                for (i in 1..k) for ((s, dir) in listOf(a to 1.0, z to -1.0)) { val c = s + x * (dir * STUCK * u * (i - 1)); swung(plot, Circle(c, STUCK * u), lean + if (dir > 0) -28.0 else 152.0, 56.0, if (dir > 0) Hue.one else Hue.two); mark(plot, c + x * (dir * STUCK * u), if (dir > 0) Hue.one else Hue.two, big = false) }
                val p = a + x * (STUCK * u * k); val q = z - x * (STUCK * u * k); val t = PI * (1 - f)
                if (done && k == b) { val ps = meet(Circle(p, STUCK * u), Circle(q, STUCK * u)); val s = lean + if (left > 0) 0.0 else 180.0; val h = ps.firstOrNull()?.let { abs(short((it - p).dir - s)) + 18 } ?: 60.0; val g = part(run, 0.82f, 1f); swung(plot, Circle(p, STUCK * u), s - h, 2 * h * g, Hue.one); swung(plot, Circle(q, STUCK * u), s + 180 - h, 2 * h * g, Hue.two); if (g >= 1f && ps.size == 2) { run(plot, ps[0], ps[1], plot.rect, Hue.lath, 3.dp); for (c in ps) found(plot, c) } }
                mark(plot, a); mark(plot, z); names(plot, names, listOfNotNull(near("A", a, lean + 180, Hue.one, 20f), near("B", z, lean, Hue.two, 20f), if (!done) onSide(nice(d), a, z, color = Hue.ink) else null, if (!done) near("3", a + x * (1.5 * u), lean + 270, Hue.one, 16f) else null), paper = Hue.paper)
                fun walk(s: P, dir: Double, col: Color) { if (done && k == b) return; val e = plot.at(s); val v = plot.at(s + x * (dir * STUCK * u)) - e; compass(e, if (f > 0f) e + v * cos(t).toFloat() - Offset(0f, sin(t).toFloat() * v.getDistance() * 0.6f) else e + v, true, grip = false, pencil = col) }
                walk(p, 1.0, Hue.one); if (done) walk(q, -1.0, Hue.two) } } } }
