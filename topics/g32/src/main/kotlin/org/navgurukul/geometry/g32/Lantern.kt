package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Lantern paper: each panel its own colour, cream lines printed round the edge, one gold line that must go on across every side. */
private val PAPERS = listOf(Color(0xFFD6336C), Color(0xFF2B7BB9), Color(0xFF2F9E6E), Color(0xFF8E44AD), Color(0xFFE0622B), Color(0xFF1C9AA8), Color(0xFFB03A48))
private val GOLD = Color(0xFFFFD35C)

/** The gold line on a panel, from one side's middle to another's: straight, or a quarter circle. */
private fun goldPath(o: List<Offset>, from: Int, to: Int, path: Path) { fun x(k: Int) = when (k) { 1 -> 1.0; 3 -> 0.0; else -> 0.5 }
    fun y(k: Int) = when (k) { 0 -> 0.0; 2 -> 1.0; else -> 0.5 }
    val s = o.at(x(from), y(from)); val e = o.at(x(to), y(to)); path.rewind(); path.moveTo(s.x, s.y); if (abs(from - to) == 2) { path.lineTo(e.x, e.y); return }; val c = 0.55; val p = o.at(mix(x(from), 0.5, c), mix(y(from), 0.5, c)); val q = o.at(mix(x(to), 0.5, c), mix(y(to), 0.5, c)); path.cubicTo(p.x, p.y, q.x, q.y, e.x, e.y) }

/** A lantern in the works: how the panels are turned, and where the light is. */
internal class Glow(val sheet: Sheet, val f: Folder) { var turns by mutableStateOf(sheet.spun); val spin = FloatArray(7); var beat by mutableIntStateOf(0); var light by mutableFloatStateOf(-1f); var run by mutableStateOf<Sheet.Run?>(null)
    /** The two sides where the light stopped last time: they glow on the open sheet. */
    var scar by mutableStateOf<Pair<Int, Int>?>(null)
    fun twist(p: Int, by: Int, still: Boolean) { turns = turns.mapIndexed { i, t -> if (i == p) (t + by).mod(4) else t }; if (!still) spin[p] -= by * 90f; beat++ }
    val spinning get(): Boolean { beat; return spin.any { it != 0f } }
    fun settle(dt: Float) { for (i in spin.indices) if (spin[i] != 0f) { val s = spin[i]; spin[i] = if (abs(s) < 1.5f) 0f else s - s * min(1f, dt * 14) }; beat++ } }

/** The sheet and what it folds into. In [play] a tap or a twist turns a panel; otherwise a finger turns the lantern. */
@Composable internal fun BoxWithConstraintsScope.LanternBench(g: Glow, play: Boolean, hour: Hour, onTurn: () -> Unit, onSeven: (Int) -> Unit = {}, seven: Mat? = null, awake: org.navgurukul.geometry.kit.Awake) { val size = constraints.box(); val px = dp(1.dp); val f = g.f; val path = remember { Path() }; val piece = remember { Path() }; val gold = remember { Path() }; val measure = remember { PathMeasure() }; val buzz = rememberBuzz(); val sounds = LocalSounds.current
    var held by remember { mutableIntStateOf(-1) }; var from by remember { mutableFloatStateOf(0f) }; var hand by remember { mutableFloatStateOf(0f) }
    rememberFrames(on = f.busy || g.spinning) { f.step(it); g.settle(it) }
    val time = rememberFrames(awake = awake)
    // The stars twinkle by themselves, so that the lantern need not be painted again for them.
    Canvas(Modifier.fillMaxSize()) { stars(size, time.value, hour) }
    val mat = seven ?: f.mat; val lying = remember(seven) { seven?.let { Folder(it, f.eye.turn, 90.0, true) } }
    fun faces() = (lying ?: f).faces()
    fun view() = (lying ?: f).sight(size)
    fun hit(at: Offset): Int { val v = view(); val fs = faces(); return order(v, fs).asReversed().firstOrNull { holds(fs[it].map(v::at), at) } ?: -1 }
    fun mid(p: Int): Offset { val v = view(); return faces()[p].map(v::at).reduce(Offset::plus) / 4f }
    fun angle(p: Int, at: Offset): Float { val d = at - mid(p); return (atan2(-d.y, d.x) * 180 / PI).toFloat() }
    fun turn(p: Int, by: Int) { g.twist(p, by, f.still); buzz(); sounds.pop(); onTurn() }
    Canvas(Modifier.fillMaxSize().testTag("lantern").wakes(awake).semantics { contentDescription = "A lantern sheet of ${mat.cells.size} panels" }.fingerFor(Triple(play, g, seven), { at -> held = if (play || seven != null) hit(at) else -1; if (held >= 0) from = angle(held, at); hand = 0f; true }, { at, by -> if (play && held >= 0 && g.sheet.line.containsKey(held)) { var d = angle(held, at) - from; while (d > 180) d -= 360; while (d < -180) d += 360; hand = d } else if (!play && seven == null) { f.eye.turn -= by.x / px * 0.5; f.eye.lift = (f.eye.lift + by.y / px * 0.35).coerceIn(-45.0, 88.0) } },
        { _, tapped -> val p = held; held = -1; val h = hand; hand = 0f; if (p >= 0) { if (seven != null) { if (tapped) onSeven(p) } else if (play && g.sheet.line.containsKey(p)) { if (tapped) turn(p, 1) else { val q = (h / 90f).roundToInt(); if (q != 0) { g.spin[p] = h; g.turns = g.turns.mapIndexed { i, t -> if (i == p) (t + q).mod(4) else t }; g.spin[p] = h - q * 90f; g.beat++; buzz(); sounds.pop(); onTurn() } else { g.spin[p] = h; g.beat++ } } } } })) {
        g.beat; val v = view(); val fs = faces(); val run = g.run.takeIf { seven == null }; val lit = run?.steps?.map { it.first }.orEmpty(); val got = g.light; val all = seven == null && run != null && run.closed && lit.size == g.sheet.line.size && got >= lit.size
        if (all) { val c = Offset(size.width / 2, size.height / 2); drawCircle(Color(0x33FFC35C), size.width * 0.62f, c); drawCircle(Color(0x40FFC35C), size.width * 0.44f, c) }
        val joined = if (f.folded.size == 5 && !f.busy && seven == null) mat.outer.toSet() else emptySet()
        panels(v, mat, fs, LANTERN, path, joined, shadow = false, tint = { p -> val at = lit.indexOf(p); val on = at >= 0 && got > at; PAPERS[p % 7].let { if (on || all) lerp(it, Color(0xFFFFE3A0), 0.34f) else lerp(it, Color(0xFF160B2E), 0.34f) } }) { p, o, out ->
            path.shape(listOf(o.at(.07, .07), o.at(.93, .07), o.at(.93, .93), o.at(.07, .93))); drawPath(path, Color(0x4DFFF1D0), style = Stroke(1.3f * px)); for ((x, y) in DOTS) drawCircle(Color(0x59FFF1D0), 1.7f * px, o.at(x, y))
            val ends = if (seven != null) null else g.sheet.ends(p, g.turns[p]); if (ends != null) { val s = (g.spin[p] + if (held == p) hand else 0f) * PI / 180; val o2 = if (s == 0.0) o else listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 1.0).map { (x, y) -> o.at(0.5 + (x - .5) * cos(s) - (y - .5) * sin(s), 0.5 + (x - .5) * sin(s) + (y - .5) * cos(s)) }
                goldPath(o2, ends.first, ends.second, gold); drawPath(gold, Color(0x73160B2E), style = Stroke(11 * px, cap = StrokeCap.Butt)); drawPath(gold, lerp(GOLD, Color(0xFF6E4A2A), if (run == null) 0.12f else 0.45f), style = Stroke(7 * px, cap = StrokeCap.Butt))
                val at = lit.indexOf(p); if (run != null && at >= 0 && got > at) { val (_, i, u) = run.steps[at]; goldPath(o, i, u, gold); measure.setPath(gold, false); val l = measure.length; piece.rewind(); measure.getSegment(0f, l * (got - at).coerceIn(0f, 1f), piece, true); drawPath(piece, Color(0x80FFF0B0), style = Stroke(16 * px, cap = StrokeCap.Round)); drawPath(piece, Color(0xFFFFF6D0), style = Stroke(6.5f * px, cap = StrokeCap.Round)); if (got - at < 1f) { val tip = measure.getPosition(l * (got - at)); drawCircle(Color(0x59FFE79A), 19 * px, tip); drawCircle(Color.White, 6 * px, tip) } } } }
        if (play && seven == null) g.scar?.let { (a, b) -> for (s in listOf(a, b)) { val o = fs[s / 4].map(v::at); val (p, q) = lip(o[s % 4], o[(s % 4 + 1) % 4], o.reduce(Offset::plus) / 4f, 5 * px); drawLine(Color(0x80FF5A3C), p, q, 13 * px, StrokeCap.Round); drawLine(Color(0xFFFFB39E), p, q, 4 * px, StrokeCap.Round) } }
        if (run?.stop != null && got >= lit.size) for (s in listOf(run.stop.first, run.stop.second)) { if (outward(fs[s / 4]).dot(v.toward) > -2) { val at = lipMid(v, fs, s, 3 * px); val r = (11 + 3 * sin(time.value * 5)) * px; drawCircle(Color(0x66FF5A3C), r * 1.8f, at); drawCircle(Color(0xFFFF6A4A), r, at, style = Stroke(3.4f * px)) } }
    }
    if (seven != null) for (p in seven.cells.indices) key(p) { Ghost("Panel ${p + 1} at ${seven.cells[p].let { "${it.first}, ${it.second}" }}", { mid(p) }) { onSeven(p) } } else if (play) for (p in g.sheet.gold) key(p) { Ghost("Panel ${p + 1} at ${mat.cells[p].let { "${it.first}, ${it.second}" }}: gold from ${g.sheet.ends(p, g.turns[p])!!.let { (a, b) -> "${WAYS[minOf(a, b)]} to ${WAYS[maxOf(a, b)]}" }}", { mid(p) }) { turn(p, 1) } } }
private val LANTERN = Card(Color(0xFF8E44AD), Color(0xFF8E44AD), Color(0xFFFFF1D0), Color(0xFFFFF1D0), Color(0xFFFFE9C2), Color(0x99FFF1D0))
private val WAYS = listOf("below", "right", "above", "left")
private val DOTS = listOf(.2 to .2, .8 to .2, .8 to .8, .2 to .8)
private val SKY = Random(7).let { r -> List(46) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
private fun DrawScope.stars(size: Size, t: Float, hour: Hour) { for ((i, s) in SKY.withIndex()) { val a = 0.25f + 0.2f * sin(t * 1.3f + i); drawCircle(hour.ink.copy(alpha = a), (0.7f + s.third * 1.2f) * 1.dp.toPx(), Offset(s.first * size.width, s.second * size.height * 1.2f - size.height * 0.15f)) } }

private enum class Play2 { TEAR, PLAN, FOLD, DARK, LIT, FRIEND, SHOWN }
/** Diwali eve: turn the panels of a flat sheet so that, folded, one gold line runs through all of them and closes. */
@Composable internal fun LanternGame(stage: Stage) { val hour = Hour.DIWALI; val rng = stage.rng; val sounds = LocalSounds.current; val awake = rememberAwake(); val scene = remember { stage.scene() }
    var level by remember { mutableIntStateOf((1 + stage.level() * 3.4).toInt().coerceIn(1, 4)) }; var wins by remember { mutableIntStateOf(0) }; var lit by remember { mutableIntStateOf(0) }; var folds by remember { mutableIntStateOf(0) }; /** Folds since a lantern last glowed, and folds in all. */ var dim by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; var size by remember { mutableIntStateOf(0) }
    fun glow(s: Sheet) = Glow(s, Folder(s.mat, (stage.pose().tilt - 0.5) * 60, 88.0, stage.still))
    var g by remember { mutableStateOf(glow(Lanterns.make(level, rng))) }; var seven by remember { mutableStateOf<Mat?>(null) }; var now by remember { mutableStateOf(Play2.PLAN) }; var note by remember { mutableStateOf("") }; var touched by remember { mutableStateOf(false) }; var theirs by remember { mutableStateOf(false) }; var cells by remember { mutableStateOf(emptyList<Cell>()) }
    fun next() { note = ""; folds = 0; touched = false; theirs = false; cells = emptyList(); val kind = when { level == 5 -> 1; level >= 6 -> 2; else -> 0 }
        if (kind == 1) { val cells = Lanterns.seven(rng); seven = Mat(Lanterns.settled(cells).let { l -> l }); now = Play2.TEAR } else if (kind == 2) now = Play2.FRIEND else { g = glow(Lanterns.make(min(level, 4), rng)); now = Play2.PLAN }; stage.asked() }
    /** The learner's own mat gets a gold line, and a friend who only matches what touches on paper turns the panels. */
    fun print() { val m = Mat(Lanterns.settled(cells)); g = glow(Lanterns.mixed(m, Lanterns.line(m, Lanterns.loops(m, 6).random(rng)), rng)); g.turns = Lanterns.hurried(g.sheet, rng); theirs = true; now = Play2.SHOWN }
    fun tear(p: Int) { val m = seven ?: return; val left = m.cells - m.cells[p]; if (Shapes.joined(left) && Shapes.closes(left)) { seven = null; val s = Mat(Lanterns.settled(left)); g = glow(Lanterns.mixed(s, Lanterns.line(s, Lanterns.loops(s, 6).random(rng)), rng)); now = Play2.PLAN; note = "Off it comes, and the other six close. Now the 'gold line'."; sounds.good() } else { sounds.thud(); note = if (!Shapes.joined(left)) "Without that one the sheet falls into two parts. Another?" else "Without that one, two panels still want the same place. Another?" } }
    /** The first fold of a sheet says whether its maker saw which sides meet: the side where the light stops, or any side it crosses. */
    fun report() { val m = g.sheet.mat; val r = g.sheet.run(g.turns); val won = g.sheet.wins(g.turns); val s = if (won || r.stop == null) r.steps.map { it.first * 4 + it.third }.filter { it in m.outer }.maxByOrNull { m.step[it] } ?: return else r.stop.first; if (s !in m.outer) return; val q = Make.meets(m.cells, s); val t = q.task as Task.Meets
        val given = if (won || r.stop == null) q.answer else { val near = m.nearest(s); val gold = near != null && g.sheet.ends(near / 4, g.turns[near / 4])?.toList()?.contains(near % 4) == true; if (near != null && gold && near != m.meets[s]) t.name(near) else "open" }; stage.answered(q, given, correct = won || r.stop == null, guess = 0.1, look = g.f.look(), stage = 2) }
    fun fold() { if (folds == 0 && !theirs) report(); folds++; tries++; dim++; note = ""; g.run = g.sheet.run(g.turns); g.light = 0f; g.f.foldAll(gap = 0.13); now = Play2.FOLD; awake.stir() }
    fun open() { g.scar = g.run?.stop?.let { it.first to it.second }; g.light = -1f; g.run = null; g.f.foldAll(0.0, 0.05); now = Play2.PLAN; touched = false }
    LaunchedEffect(now, g) { if (now == Play2.PLAN || now == Play2.SHOWN) { if (stage.still) { g.f.eye.lift = 88.0 } else g.f.eye.go(g.f.eye.turn, 88.0, 500) } }
    LaunchedEffect(now, g.f.busy) { if (now != Play2.FOLD || g.f.busy && g.light <= 0f && !stage.still) { if (now == Play2.FOLD && !stage.still) g.f.eye.go(g.f.eye.turn + 18, 32.0, 700) } }
    LaunchedEffect(now) { if (now == Play2.LIT) { val e = g.f.eye; val to = Math.floor(e.turn / 90) * 90 + 34; if (stage.still) { e.turn = to; e.lift = 26.0 } else e.go(to, 26.0, 800) } else if (now == Play2.DARK) g.run?.stop?.let { (s, t) -> g.f.look(g.f.before(s, t), 600) } }
    val run = g.run; rememberFrames(on = now == Play2.FOLD && !g.f.busy) { dt -> val n = run!!.steps.size.toFloat(); awake.stir(); if (stage.still) g.light = n else { g.light = min(n, g.light + dt * 1.9f); val (p, _, to) = run.steps[min(run.steps.size - 1, g.light.toInt())]; val o = org.navgurukul.geometry.core.geo.centroid3(g.f.faces()[p]); val c = g.f.faces().flatten().let { it.reduce(org.navgurukul.geometry.core.geo.V3::plus) / it.size.toDouble() }; val d = o - c; if (abs(d.x) + abs(d.y) > 0.2) { var by = (atan2(d.x, -d.y) * 180 / PI + 20 - g.f.eye.turn) % 360; if (by > 180) by -= 360; if (by < -180) by += 360; g.f.eye.turn += by * min(1f, dt * 3.4f) }; val up = if (d.z > 0.2) 48.0 else if (d.z < -0.2) -22.0 else 20.0; g.f.eye.lift += (up - g.f.eye.lift) * min(1f, dt * 3.4f); check(to in 0..3) }
        if (g.light >= n) { if (run.closed && run.steps.size == g.sheet.line.size) { now = Play2.LIT; dim = 0; if (!theirs) { wins++; lit++; size = g.sheet.line.size }; sounds.good() } else { now = Play2.DARK; sounds.thud() } } }
    val n = g.sheet.line.size; val say = when (now) { Play2.TEAR -> note.ifEmpty { "One panel too many! Tear off the one that lets the other six 'close'." }
        Play2.PLAN -> note.ifEmpty { if (folds > 0) (if (g.scar == null) "It closed too soon. Turn panels until all $n are in 'one' line." else "The two glowing sides 'meet' when folded: gold on 'both', or on neither.") else if (lit == 0) "Tap a panel to turn it. Folded up, the gold must make 'one closed line'." else if (level == 2) "Five panels now. The gold must make 'one closed line' when folded." else "All in 'one closed line', through every panel with gold." }
        Play2.FOLD -> "Light it up."
        Play2.DARK -> if (theirs) (if (run?.stop == null) "It fooled ${scene.who}! The gold closed 'too soon', in a ring of ${run?.steps?.size}." else "It fooled ${scene.who}! These two sides 'meet' too, and nobody looked there.") else if (run?.closed == true) "It closed too soon: a small ring of ${run.steps.size}. All $n panels must be in 'one' line." else "The light 'stops' here: those two sides meet, and only one has gold."
        Play2.LIT -> if (theirs) "${scene.who} lit it. A mat with fewer corners of 'three' panels is harder." else if (wins == 1) "'One line', all the way round. The lantern glows!" else listOf("Every panel in 'one line'. Hang it up!", "The light runs right round, and 'home' again.", "'One line' through all $n. Beautiful.")[wins % 3]
        Play2.FRIEND -> if (cells.size < 6) "Now make one for ${scene.who}. Draw a mat of 'six' squares that closes." else if (!Shapes.joined(cells)) "Every square must be joined to the others by a whole 'side'." else if (!Shapes.closes(cells)) "This mat does not 'close'. Move a square." else "It closes. The gold line is printed on it, and ${scene.who} turns the panels."
        Play2.SHOWN -> "${scene.who} matched folds, and corners of 'three' panels. Is that enough?" }
    Place(say, hour, high = 84, pad = { when (now) { Play2.TEAR -> Sum("7 panels: one must go", hour)
        Play2.PLAN -> Reach { if (folds >= 2) Pick(if (dim >= 3) "Easier sheet" else "Another sheet") { if (dim >= 3) { level = max(1, min(level, 4) - 1); dim = 1 }; next() }; if (tries >= 5 && folds >= 1) Pick("That's enough") { stage.done(Keep.lantern(lit, size, tries)) }; Go("Fold it", enabled = touched && !g.f.busy) { fold() } }
        Play2.FOLD -> Sum("${if (run == null) 0 else min(run.steps.size, g.light.toInt().coerceAtLeast(0))} of $n panels lit", hour)
        Play2.DARK -> if (theirs) Reach { Pick("That's enough") { stage.done(Keep.lantern(lit, size, tries)) }; Go("Another for ${scene.who}") { next() } } else Go("Unfold and mend") { open() }
        Play2.LIT -> Reach { if (wins >= 2) Pick("That's enough") { stage.done(Keep.lantern(lit, size, tries)) }; Go("Next lantern") { if (!theirs && (folds == 1 || level < 2)) level = min(6, level + 1); next() } }
        Play2.FRIEND -> Reach { Pick("Clear", enabled = cells.isNotEmpty()) { cells = emptyList() }; Go("Print it", enabled = cells.size == 6 && Shapes.joined(cells) && Shapes.closes(cells)) { print() } }
        Play2.SHOWN -> Go("Fold it", enabled = !g.f.busy) { fold() } } }) { if (now == Play2.FRIEND) Workbench(cells, { cells = it }, null, hour, emptySet(), edit = true) else LanternBench(g, now == Play2.PLAN && !g.f.busy , hour, { touched = true; note = "" }, ::tear, seven.takeIf { now == Play2.TEAR }, awake) }
}
