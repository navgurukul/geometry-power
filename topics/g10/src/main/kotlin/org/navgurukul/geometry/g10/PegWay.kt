package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.min
import kotlin.math.sqrt

// Nobody makes a match. Pegs are claimed in turn, and whoever completes a triangle with two equal sides loses the round. The eye learns to see such triangles standing any way up; a thread settles every doubt.

private enum class Turn { YOURS, ELLA, CALL, THREAD, OVER }
/** How a round ended. [seen]: the learner spotted it. [slip]: it had lain there unseen. */
private class End(val m: Match, val byElla: Boolean, val seen: Boolean, val slip: Boolean = false)

@Composable
internal fun PegWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; var ask by remember { mutableStateOf(false) }; if (ask) { val q = remember { MatchPair(listOf(38, 46, 52, 98, 106).random(stage.rng), false, 0.7, "KLM") }; AskView(stage, q) { stage.done(Keep.pegs) }; return }
    var solved by remember { mutableStateOf(stage.depth <= 1) }; if (!solved) { PegRiddle(stage) { solved = true }; return }
    androidx.compose.runtime.key(round) { PegRound(stage, round, { round++ }) { ask = true } } }

/** For whoever knows the game already: which of four pegs could still be taken? A thread may be swung first, to find out. */
@Composable
private fun PegRiddle(stage: Stage, next: () -> Unit) { val q = remember { Pegs.riddle(stage.rng) }; var out by remember { mutableStateOf(emptySet<Int>()) }; var took by remember { mutableStateOf<Int?>(null) }; var thread by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf(emptyList<Int>()) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val made = took?.takeIf { it != q.safe }?.let { Pegs.among(q.taken + it).first() }; val right = took == q.safe; val run = rememberRun(took, stage.still || made == null, 1600)
    fun tap(i: Int) { if (right) return; if (thread) { picked = if (picked.size >= 2) listOf(i) else if (i in picked) emptyList() else picked + i; sounds.note(600.0, 50, 0.1f) } else if (i in q.lit && i !in out) { buzz(); took = i; if (i == q.safe) sounds.good() else { out = out + i; sounds.thud() } } }
    val say = if (thread) (if (picked.size < 2) "Tap a peg to hold the thread, then a peg for its end." else "The lit pegs are equally far from the first. Tap for a new thread.") else if (right) "Safe: no triangle with this peg has two sides the 'same'." else if (made != null) "A match: the thread swings across. Take another ringed peg." else "Three of the ringed pegs would make a match. Take the 'safe' one."
    Fair(say, if (thread || took != null) "" else "Match: two sides the same.", room = true, light = true, ground = { Teal() }, pad = { if (right) Go("Now play Ella", onClick = next) else Ticket(if (thread) "Back to the pegs" else "Swing a thread") { thread = !thread; took = null; picked = emptyList() } }) {
        val own = took?.let { listOf(it) } ?: emptyList(); PegBoard(q.taken.take(2) + own, q.taken.drop(2), picked, thread, made, { run.value }, true, false, ringed = q.lit.filter { it !in out && it != took }, tap = ::tap) } }

@Composable
private fun PegRound(stage: Stage, round: Int, again: () -> Unit, next: () -> Unit) { var mine by remember { mutableStateOf(emptyList<Int>()) }; var hers by remember { mutableStateOf(emptyList<Int>()) }; var turn by remember { mutableStateOf(if (round % 2 == 0) Turn.YOURS else Turn.ELLA) }; var end by remember { mutableStateOf<End?>(null) }; var picked by remember { mutableStateOf(emptyList<Int>()) }; var note by remember { mutableStateOf("") }
    val run = rememberRun(end, stage.still || end == null, 1600); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val skill = remember { (0.15 + 0.7 * stage.level()).coerceIn(0.1, 0.9) }; val claimed = mine + hers
    LaunchedEffect(turn, claimed.size) { if (turn != Turn.ELLA) return@LaunchedEffect; delay(if (stage.still) 60 else 750); hers = hers + Pegs.ella(claimed, skill, stage.rng); sounds.note(330.0, 110, 0.18f); turn = Turn.YOURS }
    fun over(e: End) { end = e; turn = Turn.OVER; picked = emptyList(); if (e.byElla && e.seen) sounds.good() else sounds.thud() }
    fun tap(i: Int) { when (turn) {
        Turn.YOURS -> if (i !in claimed) { note = ""; picked = emptyList(); val was = Pegs.among(claimed); if (was.isNotEmpty()) over(End(was.first(), byElla = true, seen = false, slip = true)) else { mine = mine + i; buzz(); sounds.note(440.0, 110, 0.18f); val m = Pegs.among(mine + hers); if (m.isNotEmpty()) over(End(m.first(), byElla = false, seen = false)) else turn = Turn.ELLA } }
        Turn.CALL -> if (i in claimed) { picked = if (i in picked) picked - i else picked + i; sounds.note(520.0, 60, 0.12f); if (picked.size == 3) { val m = Pegs.match(picked); if (m != null) over(End(m, byElla = true, seen = true)) else { note = if (flat(picked)) "Those three lie in one line. A triangle needs a bend." else "The thread does not reach: all 'three' sides are different."; turn = Turn.YOURS; sounds.thud() } } }
        Turn.THREAD -> { picked = if (picked.size >= 2) listOf(i) else if (i in picked) emptyList() else picked + i; sounds.note(600.0, 50, 0.1f) }
        else -> Unit } }
    val e = end; val say = if (e != null) (if (!e.byElla) "The thread swings across: two sides the 'same'. Ella's round." else if (e.seen) "Well seen: two sides the 'same'. Ella made it, so the round is yours." else "Ella had already made this match. Call it when you see one.")
        else note.ifEmpty { when (turn) { Turn.CALL -> "Tap the three pegs with two sides the 'same'."; Turn.THREAD -> if (picked.size < 2) "Tap a peg to hold the thread, then a peg for its end." else "The lit pegs are equally far from the first. Tap for a new thread."; Turn.ELLA -> "Ella is choosing her peg…"; else -> if (claimed.isEmpty()) "Take a peg. Whoever makes 'two sides the same' loses." else "Your turn. Take a peg, or call a match if Ella just made one." } }
    Fair(say, if (claimed.isEmpty() && e == null && note.isEmpty() && turn == Turn.YOURS) "All pegs count, yours and Ella's." else "", room = true, light = true, ground = { Teal() }, pad = { if (e != null) Tickets { Ticket("Another round", onClick = again); Go("Go on", onClick = next) } else Tickets { when (turn) { Turn.CALL, Turn.THREAD -> Ticket("Back to the game") { turn = Turn.YOURS; picked = emptyList() }
        else -> { Ticket("Match!", enabled = turn == Turn.YOURS && claimed.size >= 3) { note = ""; picked = emptyList(); turn = Turn.CALL }; Ticket("Swing a thread", enabled = turn == Turn.YOURS) { note = ""; picked = emptyList(); turn = Turn.THREAD } } } } }) {
        PegBoard(mine, hers, picked, turn == Turn.THREAD, e?.m, { run.value }, stage.depth >= 2, note.isNotEmpty() && picked.size == 3, tap = ::tap) } }
internal fun flat(p: List<Int>) = (Pegs.col(p[1]) - Pegs.col(p[0])) * (Pegs.row(p[2]) - Pegs.row(p[0])) == (Pegs.col(p[2]) - Pegs.col(p[0])) * (Pegs.row(p[1]) - Pegs.row(p[0]))

@Composable
private fun BoxWithConstraintsScope.PegBoard(mine: List<Int>, hers: List<Int>, picked: List<Int>, thread: Boolean, match: Match?, t: () -> Float, arcs: Boolean, off: Boolean, ringed: List<Int> = emptyList(), tap: (Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = min((w - 90 * d) / 3, (h - 76 * d) / 3).coerceAtMost(92 * d); val c = Offset(w / 2, h / 2)
    fun at(i: Int) = c + Offset((Pegs.col(i) - 1.5f) * s, (1.5f - Pegs.row(i)) * s)
    Canvas(Modifier.fillMaxSize().testTag("pegs").finger({ true }, onUp = { p, tapped -> if (tapped) (0 until Pegs.N).minBy { (at(it) - p).getDistance() }.takeIf { near(at(it), p, s * 0.55f) }?.let(tap) })) { val u = density; val half = 1.5f * s + 33 * u; val r = CornerRadius(22 * u)
        drawRoundRect(Color.Black.copy(alpha = 0.22f), c - Offset(half, half - 6 * u), Size(2 * half, 2 * half), r); drawRoundRect(Color(0xFF6E4A2C), c - Offset(half, half), Size(2 * half, 2 * half), r); drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2B8C8C), Color(0xFF1F7376))), c - Offset(half - 7 * u, half - 7 * u), Size(2 * half - 14 * u, 2 * half - 14 * u), CornerRadius(16 * u))
        if (match != null) { val k = t(); val a = at(match.apex); val b = at(match.b); val e = at(match.c); drawPath(pathOf(listOf(a, b, e)), Color(0x55FFE9A8)); if (arcs && k >= 1f) { val pg = page(); corner(pg, a.page(), b.page(), e.page(), Color(0xFFFFD84D), 2, size = 24.dp); corner(pg, a.page(), e.page(), b.page(), Color(0xFFFFD84D), 2, size = 24.dp) }
            drawLine(Color(0xFFFFE9A8), b, e, 2.4f * u, pathEffect = dash(6 * u, 6 * u)); yarn(a, b, u); val by = turnBetween(b - a, e - a).toFloat(); val f = part(k, 0.15f, 0.8f); val from = Math.toDegrees(kotlin.math.atan2((b - a).y, (b - a).x).toDouble()).toFloat(); val l = (b - a).getDistance(); drawArc(Color.White.copy(alpha = 0.8f), from, by * f, false, a - Offset(l, l), Size(2 * l, 2 * l), style = Stroke(2 * u, pathEffect = dash(4 * u, 5 * u))); val q = Math.toRadians((from + by * f).toDouble()); yarn(a, a + Offset((l * kotlin.math.cos(q)).toFloat(), (l * kotlin.math.sin(q)).toFloat()), u); if (k > 0.8f) { val pg = page(); val g = part(k, 0.8f, 1f); /* A peg may stand in the middle of the thread and hide the mark there. */ val to = if (Pegs.apart(match.apex, match.b).let { it == 4 || it == 8 }) 0.5f else 1f; marks(pg, a.page(), mix(a, b, to).page(), grow = g); marks(pg, a.page(), mix(a, e, to).page(), grow = g) } }
        val far = if (thread && picked.size == 2) Pegs.apart(picked[0], picked[1]) else 0; if (far > 0) { clipRect(c.x - half, c.y - half, c.x + half, c.y + half) { drawCircle(Color.White.copy(alpha = 0.75f), sqrt(far.toFloat()) * s, at(picked[0]), style = Stroke(2 * u, pathEffect = dash(5 * u, 5 * u))) }; yarn(at(picked[0]), at(picked[1]), u) }
        if (off && picked.size == 3) for (i in 0..2) drawLine(Color(0xFFFFB4A2), at(picked[i]), at(picked[(i + 1) % 3]), 2.6f * u, pathEffect = dash(6 * u, 5 * u))
        for (i in 0 until Pegs.N) peg(at(i), u, if (i in mine) 1 else if (i in hers) 2 else 0, i in picked || far > 0 && Pegs.apart(picked[0], i) == far); for (i in ringed) drawCircle(Color.White, 15 * u, at(i), style = Stroke(2.6f * u)) }
    for (i in 0 until Pegs.N) QuietSpot("Peg ${"ABCD"[Pegs.col(i)]}${Pegs.row(i) + 1}" + (if (i in mine) ", yours" else if (i in hers) ", Ella's" else ", free") + if (i in picked) ", chosen" else if (i in ringed) ", ringed" else "", at(i), 44.dp) { tap(i) } }
private fun DrawScope.yarn(a: Offset, b: Offset, u: Float) { drawLine(Color(0xFF7A1F3D), a, b, 5 * u, StrokeCap.Round); drawLine(Color(0xFFFF7FA3), a, b, 3 * u, StrokeCap.Round) }
/** A free peg is bare brass. Yours wears a round orange cap, Ella's a square purple one: shape as well as colour. */
private fun DrawScope.peg(at: Offset, u: Float, whose: Int, lit: Boolean) { if (lit) drawCircle(Color(0x99FFF1B8), 21 * u, at); drawCircle(Color.Black.copy(alpha = 0.25f), (if (whose == 0) 8 else 14) * u, at + Offset(2 * u, 4 * u))
    when (whose) { 0 -> { drawCircle(Hue.brassDark, 8.5f * u, at); drawCircle(Hue.brass, 7 * u, at); drawCircle(Color(0xFFFFEDB8), 2.4f * u, at - Offset(2 * u, 2 * u)) }; 1 -> { drawCircle(Color(0xFFA84300), 14 * u, at); drawCircle(Color(0xFFFF8A2A), 12 * u, at); drawCircle(Color(0xFFFFD0A6), 4 * u, at - Offset(3 * u, 3 * u)) }
        else -> { val r = CornerRadius(5 * u); drawRoundRect(Color(0xFF4B1D86), at - Offset(13.5f * u, 13.5f * u), Size(27 * u, 27 * u), r); drawRoundRect(Color(0xFFB07BF0), at - Offset(11.5f * u, 11.5f * u), Size(23 * u, 23 * u), r); drawCircle(Color(0xFFE9D7FF), 4 * u, at - Offset(3 * u, 3 * u)) } } }
/** Painted planks behind the board, drawn once. */
@Composable private fun Teal() = Canvas(Modifier.fillMaxSize()) { val u = density; drawRect(Color(0xFF174F57)); val n = 7; for (i in 0 until n) { drawRect(Color(0xFF1B5A62).copy(alpha = if (i % 2 == 0) 1f else 0.4f), Offset(size.width * i / n, 0f), Size(size.width / n, size.height)); drawLine(Color(0x55000000), Offset(size.width * i / n, 0f), Offset(size.width * i / n, size.height), 1.4f * u) } }
