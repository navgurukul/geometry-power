package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min

/** What a first try at a wall says about the learner. A recipe that fits the first window alone is the work of the eye. */
internal class WallProblem(val board: Board, given: List<Step>, /** Another recipe that fits the first window alone, when one was looked for: see [lureOf]. */ tempts: List<Step>? = null) : Problem { override val family = Make.MISS; override val difficulty = listOf(0.35, 0.45, 0.55, 0.65, 0.7)[board.level.coerceIn(1, 5) - 1]; override val answer = Boards.code(board.key)
    private val lure: String? = if (Boards.hit(board, given) == null && Boards.hit(board, given, 1) != null) Boards.code(given) else tempts?.let { Boards.code(it) }
    override val bugAnswers: Map<String, String> = if (lure == null || lure == answer) emptyMap() else mapOf(Bug.EYE to lure)
    val guess get() = if (board.level == 1) 0.33 else 0.02 }

/** A recipe that lands on the gold in the first window and misses in another. Slow on a big wall: never on the drawing thread. */
internal fun lureOf(board: Board, alive: () -> Boolean = { true }): List<Step>? = if (board.level == 2 || board.level == 4) Boards.all(board, board.strokes, 1, alive = alive).firstOrNull { Boards.hit(board, it) == null } else null

/** Slow work away from the drawing thread. The answer is fetched from the drawing thread, so what is on the screen is never changed from outside it. */
private suspend fun <T> aside(work: (alive: () -> Boolean) -> T): T = coroutineScope { val job = async(Dispatchers.Default) { work { isActive } }; while (!job.isCompleted) delay(40); job.await() }

/** A speck of gold leaf. */
internal fun DrawScope.speck(c: Offset, r: Float, color: Color = Color(0xFFF2B01E), edge: Color = Hue.brassDark) { eight(c, r, r * 0.46f, edge); eight(c, r * 0.74f, r * 0.34f, color) }

/** The wall: three windows with their marks and their gold. When [cut] runs, the strokes are done in each, one after another. */
@Composable private fun WallView(b: Board, steps: List<Step>?, cut: () -> Float, picked: Int, gold: Boolean, modifier: Modifier, onTap: ((Int) -> Unit)?) = BoxWithConstraints(modifier.fillMaxWidth()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val rs = arches(size, 3, dp); val set = rememberGeo(); val style = display(13.sp, Hue.cream)
    val mades = remember(b, steps) { steps?.let { s -> b.windows.map { Made(it, s) } } }
    // Each letter on the side of its mark with the most room.
    val sides = remember(b) { b.windows.mapIndexed { i, w -> w.marks.mapValues { (n, p) -> val by = 34.0; val c = listOf(P(0.0, -by), P(0.0, by), P(-by, 0.0), P(by, 0.0)).maxBy { d -> val q = p + d; (w.marks.filterKeys { it != n }.values + b.gold[i]).minOf { it far q }.coerceAtMost(if (q.x in 24.0..304.0 && q.y in 20.0..308.0) 60.0 else 5.0) }; Offset((c.x / by * 9).toFloat(), (-c.y / by * 10).toFloat()) } } }
    Canvas(Modifier.fillMaxSize()) { val t = cut(); for ((i, r) in rs.withIndex()) { val m = mades?.get(i); val s = if (m == null) 0f else ((t - i * 0.25f) / 0.45f).coerceIn(0f, 1f); val near = m?.let { Boards.nearest(it, b.gold[i]) }; val hit = m != null && m.broke == null && near != null && near.second < 0.6
            windowed(r, 1f, if (hit && s >= 1f) 1f else 0f, picked == i) { q -> val w = min(q.width, q.height * 0.86f); val plot = Plot(Rect(Offset(q.center.x - w / 2, q.bottom - w * 1.02f), Size(w, w)), SHEET); val ink = if (hit && s >= 1f) Color(0xFF5A3410) else Hue.cream
                if (m != null && s > 0f) clipPath(arch(q)) { for (k in m.steps.indices) { val g = ((s * m.steps.size) - k).coerceIn(0f, 1f); if (g <= 0f) break; m.ring(k)?.let { swung(plot, it.o, 0.0, 360.0 * g, ink.copy(alpha = 0.75f), width = 1.5.dp) }; m.rule(k)?.let { run(plot, it.a, it.b, q, Hue.seaText, 1.7.dp, by = g) } } }
                for ((n, p) in b.windows[i].marks) { val c = plot.at(p); drawCircle(ink, 3 * dp, c); geo(set, n, c + sides[i].getValue(n) * dp, if (hit && s >= 1f) display(13.sp, Color(0xFF5A3410)) else style) }
                if (gold) speck(plot.at(b.gold[i]), 7.5f * dp); if (s >= 1f && !hit && near != null) { drawLine(Color(0xFFFF8FB4), plot.at(b.gold[i]), plot.at(near.first), 2.4f * dp, StrokeCap.Round); drawCircle(Color(0xFFFF8FB4), 3 * dp, plot.at(near.first)) } } } }
    for ((i, r) in rs.withIndex()) { val m = mades?.get(i); val say = "Window ${i + 1}" + if (m == null) "" else if (Boards.nearest(m, b.gold[i])?.let { it.second < 0.6 } == true) ", on the gold" else ", beside the gold"; if (onTap != null) Spot(say, r.center, (r.width / dp).dp) { onTap(i) } else QuietSpot(say, r.center, (r.width / dp).dp) { } } }

/** "One Recipe, Every Window": strokes whose crossing lands on the gold in all three windows, wherever the marks lie. */
@Composable internal fun Game(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 5).toInt().coerceIn(1, 5)) }; var round by remember { mutableIntStateOf(0) }; val board = remember(round) { if (level == 2 && round == 0) Boards.FIRST else Boards.pick(level, stage.rng) }; var won by remember { mutableIntStateOf(0) }; var hide by remember { mutableStateOf(false) }
    if (hide) { HideGold(stage) { hide = false; round++ }; return }
    val letters = listOf("P", "Q", "R", "S", "T", "U", "V", "W"); val desk = remember(round) { Desk(board.windows[0], letters, most = board.strokes, strict = true, clear = listOf(board.gold[0])) }; val trials = remember(round) { board.windows.mapIndexed { i, w -> Desk(w, letters, strict = true, trial = true, clear = listOf(board.gold[i])) } }; var at by remember(round) { mutableIntStateOf(0) }; var tries by remember(round) { mutableIntStateOf(0) }; var tested by remember(round) { mutableStateOf<List<Step>?>(null) }; val sounds = LocalSounds.current
    LaunchedEffect(round) { stage.asked() }
    var lure by remember(round) { mutableStateOf<List<Step>?>(null) }; LaunchedEffect(round) { lure = aside { alive -> lureOf(board, alive) } }
    val t = tested; val win = remember(t) { t != null && Boards.hit(board, t) != null }; val here = remember(t) { t != null && Boards.hit(board, t, 1) != null }; val run by rememberRun(if (t == null) null else tries, stage.still, 3000); val now = if (at == 0) desk else trials[at]; val left = board.strokes - desk.steps.size
    val best = remember { mutableStateOf(0) }
    fun open() { val s = desk.steps; tested = s; tries++; val ok = Boards.hit(board, s) != null; if (tries == 1) { val p = WallProblem(board, s, lure); stage.answered(p, if (ok) p.answer else Boards.code(s), ok, 0, p.guess, stage = 3) }; if (ok) { won++; best.value = maxOf(best.value, level); sounds.good() } else sounds.thud(); at = 0 }
    fun enough() { stage.done(if (won > 0) Keepsake("One recipe can fit every window, if each opening is taken from the marks.", if (win && t != null) desk.called.let { n -> Boards.code(t) { n[it] ?: it } } else "same strokes, every window", "You found ${if (won == 1) "a recipe" else "$won recipes"} that held in all three windows.") else Keepsake("What fits one window by luck may miss in the next. Compare the gaps in all of them.", "", "You tried your strokes in three windows at once.")) }
    val say = when { t != null && win -> "On the gold in 'every' window. ${if (level < 5) "" else "That was a hard wall."}".trim(); t != null && here -> "On the gold in window 1 only. Which 'other' gap was as long there?"; t != null -> "The threads show how far it 'missed'."
        level == 1 && round == 0 -> "Make two strokes cross on the 'gold' in all three windows."; else -> "Use ${Q.count(board.strokes)} strokes to cross on the 'gold', in every window." }
    val under = if (t != null) (if (win && t.size == 2) Q.cap(Boards.code(t)) + "." else "") else now.note.ifEmpty { if (at > 0) "Window ${at + 1}: try an opening here, free." else if (left == 0) "That was the last stroke." else if (now.held == null && now.steps.isEmpty()) if (round == 0) now.help else "Tap a window to try openings there." else (board.strokes - left + 1).let { n -> if (now.tool == Tool.LATH) "Stroke $n of ${board.strokes}: from one mark to another." else "Dashed: where stroke $n of ${board.strokes} 'would' go." } }
    Place(say, under, high = 176, pad = { if (t != null) { Reach { if (win) { Pick("Enough for now", tight = true) { enough() }; if (won >= 2) Pick("Hide my own gold", tight = true) { hide = true } } else { Pick("Enough for now", tight = true) { enough() }; Pick("Another wall", tight = true) { round++ } } }
            if (win) Go(if (level < 5) "Next wall" else "Another wall") { if (tries <= 2) level = if (level < 5) level + 1 else 4; round++ } else Go("Change it") { tested = null } }
        else { if (at == 0) Tools(desk, listOf(Tool.COMPASS, Tool.LATH), hand = false) else Reach { if (now.held != null) Pick("New opening", tight = true) { now.loosen() }; Pick("Back to window 1", tight = true) { desk.bring(now); at = 0 } }; Go("Try every window", at == 0 && left < board.strokes && (left == 0 || desk.steps.size >= 2)) { open() } } }) {
        val tall = maxHeight; Column(Modifier.fillMaxSize()) { WallView(board, t, { run }, if (t == null) at else -1, true, Modifier.panesHigh(tall), if (t != null) null else { i -> if (i != at) { val from = now; at = i; (if (i == 0) desk else trials[i]).bring(from) } })
            Box(Modifier.weight(1f)) { DeskView(now, tools = t == null, compass = t == null, ghost = true, says = "Window ${at + 1}, large. The gold lies at the star", over = { plot -> val g = plot.at(board.gold[at]); drawCircle(Hue.glow.copy(alpha = 0.35f), 19 * density, g); speck(g, 12 * density); plot.ink.dot(g, 13 * density)
                if (t != null && !win) Boards.nearest(desk.made, board.gold[0])?.takeIf { it.second > 0.6 }?.let { drawLine(Hue.miss, g, plot.at(it.first), 3 * density, StrokeCap.Round) } }) } } } }

/** The learner hides the gold on a crossing of their own; the phone looks for a shorter recipe that holds in every window. */
@Composable private fun HideGold(stage: Stage, end: () -> Unit) { val board = remember { Boards.pick(4, stage.rng) }; val desk = remember { Desk(board.windows[0], listOf("P", "Q", "R", "S", "T", "U", "V", "W"), most = 4, strict = true) }; var mine by remember { mutableStateOf<Board?>(null) }; var found by remember { mutableStateOf<List<Step>?>(null) }; var over by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; var pick by remember { mutableStateOf<String?>(null) }
    val spots = desk.marks.filter { '.' in it }.take(6); val n = desk.steps.size
    LaunchedEffect(mine) { val b = mine ?: return@LaunchedEffect; found = aside { alive -> Boards.shorter(b, n, alive) }; over = true; sounds.good() }
    val b = mine; val s = found; val name = { id: String -> desk.called[id]?.ifEmpty { null } ?: id }
    Place(if (over && s != null) "The phone needs only ${Q.count(s.size)}: " + Boards.say(s[0], name) + "; " + Boards.say(s[1], name) + (if (s.size > 2) "; and one more." else ".") else if (over) "The phone found 'no' shorter way. $n strokes it is." else if (b != null) "The phone is looking for a shorter way." else "Draw up to four strokes, then hide the 'gold' on a crossing.",
        if (over) "" else if (pick != null) "The gold is on ${name(pick!!)}." else if (n >= 2 && spots.isNotEmpty()) "Choose a crossing by its 'letter'." else desk.note.ifEmpty { desk.help }, high = 176, pad = { if (over) Go("Back to the walls", onClick = end) else if (b == null) { Tools(desk, hand = false); if (n >= 2 && spots.isNotEmpty()) Reach { for (id in spots) Pick(name(id), on = pick == id, says = "Hide it on ${name(id)}", tight = true) { pick = id }; Go("Hide it", pick != null && pick in spots) { val ms = board.windows.map { Made(it, desk.steps) }; val gold = ms.map { it.at[pick!!] }; mine = Board(6, if (gold.any { it == null }) listOf(board.windows[0]) else board.windows, if (gold.any { it == null }) listOf(gold[0]!!) else gold.map { it!! }, n, desk.steps) } } } }) {
        DeskView(desk, tools = b == null, compass = b == null, ghost = true, named = if (n >= 2) spots else emptyList(), says = "Three marks and your strokes", over = { plot -> val g = (pick ?: return@DeskView).let { desk.made.at[it] } ?: return@DeskView; speck(plot.at(g), 13 * density)
            if (over && s != null) { val m = Made(board.windows[0], s); for (i in s.indices) { m.ring(i)?.let { swung(plot, it.o, 0.0, 360.0, Hue.good, width = 3.dp) }; m.rule(i)?.let { run(plot, it.a, it.b, plot.rect, Hue.good, 3.dp) } } } }) } }
