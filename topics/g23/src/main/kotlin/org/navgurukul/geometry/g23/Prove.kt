package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames


import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo

// The same idea in two places it was never shown in: a phone's screen, where down is plus, and a chess board.

/** Two fingers whose distance and middle are whole, with room on the screen for their addresses. */
internal val TOUCHES = listOf(S(40, 100) to S(100, 180), S(20, 70) to S(180, 190), S(170, 90) to S(110, 170), S(150, 90) to S(30, 180), S(50, 80) to S(170, 170))

@Composable internal fun ScreenEyes(stage: Stage) { val t = Hue.glass; val sounds = LocalSounds.current; val names = rememberNames(); val (a, b) = remember { TOUCHES.random(stage.rng) }; val far = remember { FarQ(a, b, true) }; val mid = remember { MiddleQ(a, b, false, true) }; val s = b - a
    var beat by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf(listOf("", "")) }; var at by remember { mutableIntStateOf(0) }; var odd by remember { mutableStateOf(false) }; var ok by remember { mutableStateOf(listOf<Boolean>()) }; val look = remember { Look.of(listOf(a.p, b.p), closed = false) }; var gave by remember { mutableStateOf("") }; val mine = Regex("""\((.+), (.+)\)""").matchEntire(gave)?.let { S(wholeOf(it.groupValues[1])!!, wholeOf(it.groupValues[2])!!) }?.takeIf { it.x in 0..212 && it.y in 0..252 }
    val say = when (beat) { 0 -> "A phone counts from its 'top left', and 'down is plus'. How far apart are the two fingers?"; 1 -> (if (ok[0]) "Yes: " else "") + "'${abs(s.x)} across', '${abs(s.y)} down'. ${s.x * s.x} + ${s.y * s.y} = ${s.sq}, which is '${far.answer} × ${far.answer}'."
        2 -> "A picture opens from the point 'halfway' between the fingers. Where is that?"; else -> (if (ok[1]) "Yes: " else "") + "'${sum(a.x, b.x)}' halved is ${mid.twice.x / 2}, '${sum(a.y, b.y)}' halved is ${mid.twice.y / 2}." }
    val under = when (beat) { 0 -> if (odd) "I could not read that. Write a number." else ""; 1 -> if (ok[0]) "Down or up, the step works the same." else "You wrote $gave. Down or up, the step works the same."; 2 -> ""; else -> if (ok[1]) "Your phone does this sum for every pinch." else if (mine != null) "The pale dot is your point, $gave." else "You wrote $gave." }
    fun give(right: Boolean) { ok = ok + right; if (right) sounds.good() else sounds.thud(); beat++; typed = listOf("", ""); at = 0; stage.asked() }
    Yard(t, say, under, pad = { when (beat) {
        0 -> { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Blank(t, typed[0]); Go(t, "Check", on = typed[0].isNotEmpty()) { val j = far.judge(typed[0]); if (j == Exact.Typed.UNREAD) odd = true else { val right = j != Exact.Typed.OFF; gave = typed[0]; stage.answered(far, if (right) far.answer else typed[0], right, look = look, stage = 3); give(right) } } }; Keys(typed[0], ROOT_KEYS, 6) { typed = listOf(it, ""); odd = false } }
        2 -> { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Boxes(t, typed, at, listOf("Across", "Down")) { at = it }; Go(t, "Check", on = typed.all { wholeOf(it) != null }) { val g = S(wholeOf(typed[0])!!, wholeOf(typed[1])!!); gave = "$g"; val fine = g * 2 == mid.twice; stage.answered(mid, "$g", fine, look = look, stage = 3); give(fine) } }; Keys(typed[at], WHOLE_KEYS) { v -> typed = typed.toMutableList().also { it[at] = v } } }
        1 -> Go(t, "Next") { beat = 2 }; else -> Go(t, "Done") { stage.done(Keepsake("Steps work on any even grid, even where down is plus.", "√(a² + b²),  (x₁ + x₂) ÷ 2", "$a and $b: ${far.answer} apart, middle ${mid.answer}")) } } }) { area ->
        // The screen: 220 wide and 260 high, counted downwards. The plane's up is minus the phone's down.
        val plot = remember(area) { Plot.fit(Span(P(-12, -262), P(222, 14)), area, 10f) }; fun q(x: S) = P(x.x, -x.y)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A phone screen with two touches, at $a and $b"; this[Shown] = Seen("PHONE$beat", plot::at, a, b) }) { val p = Plot(plot.rect, plot.bounds); val o = p.at(P(-10, 10)); val e = p.at(P(222, -262)); val r = 20.dp.toPx(); drawRoundRect(Color(0xFF17243A), o, Size(e.x - o.x, e.y - o.y), CornerRadius(r)); val i = p.at(P(0, 0)); val j = p.at(P(212, -252)); drawRoundRect(Color(0xFFFDFEFF), i, Size(j.x - i.x, j.y - i.y), CornerRadius(r * 0.55f))
            for (k in 1..10) { val c = Color(0xFF17243A).copy(alpha = if (k % 5 == 0) 0.22f else 0.09f); drawLine(c, p.at(P(20 * k, 0)), p.at(P(20 * k, -252)), 1.dp.toPx()) }; for (k in 1..12) drawLine(Color(0xFF17243A).copy(alpha = if (k % 5 == 0) 0.22f else 0.09f), p.at(P(0, -20 * k)), p.at(P(212, -20 * k)), 1.dp.toPx())
            val c = P(a.x + s.x, -a.y); if (beat == 1 || beat == 3) { rod(p, q(a), c, false, t, wide = 7.dp, every = 20.0); rod(p, c, q(b), true, t, wide = 7.dp, every = 20.0) }; flour(p, q(a), q(b), t.line, wide = 3.dp, grains = false)
            for (x in listOf(a, b)) { drawCircle(t.glow.copy(alpha = 0.18f), 22.dp.toPx(), p.at(q(x))); drawCircle(t.glow.copy(alpha = 0.4f), 12.dp.toPx(), p.at(q(x))); drawCircle(t.glow, 5.dp.toPx(), p.at(q(x))); p.ink.dot(p.at(q(x)), 12.dp.toPx()) }
            if (beat == 3) { if (!ok[1] && mine != null) { drawCircle(t.miss.copy(alpha = 0.35f), 9.dp.toPx(), p.at(q(mine))); drawCircle(t.miss, 9.dp.toPx(), p.at(q(mine)), style = Stroke(1.6.dp.toPx())) }; flower(p, P(mid.twice.x / 2.0, -mid.twice.y / 2.0)) }; drawCircle(Color(0xFFB3301C), 5.dp.toPx(), p.at(P(0, 0)))
            names(p, names, listOf(near("(0, 0)", P(2, -15), 0.0, t.ink, 15f), near("$a", q(a), if (a.x > b.x) 125.0 else 55.0, t.ink, 17f, "a"), near("$b", q(b), if (b.x > a.x) -125.0 else -55.0, t.ink, 17f, "b")) + if (beat == 3) listOf(near(mid.answer, P(mid.twice.x / 2.0, -mid.twice.y / 2.0), 0.0, t.glow, 17f, "m")) else emptyList(), Color(0xFFFDFEFF)) } } }

/** Can four knight's jumps make a rectangle that is no square? */
private object NoRectangle : Quest() { override val family = "name-it"; override val dots = true; override val ground = Ground.FLOOR; override val difficulty = .75; override val answer = "no"; override val bugAnswers = emptyMap<String, String>() }

@Composable internal fun KnightHome(stage: Stage) { val t = Hue.chess; val sounds = LocalSounds.current; val home = remember { S(stage.rng.nextInt(3, 5), stage.rng.nextInt(2, 4)) }; var path by remember { mutableStateOf(listOf(home)) }; var tries by remember { mutableIntStateOf(0) }; var no by remember { mutableStateOf("") }; var beat by remember { mutableIntStateOf(0) }; var right by remember { mutableStateOf(false) }; val set = rememberGeo(); val bloom = rememberEase()
    val steps = path.zipWithNext { a, b -> b - a }
    fun jump(s: S) { if (beat != 0 || s.x !in 0..7 || s.y !in 0..7) return; val by = s - path.last(); if (by.still) return; if (by.sq != 5) { no = "$by is not a knight's jump. It goes '2' one way and '1' the other."; sounds.thud(); return }; no = ""; path = path + s; sounds.pop(); if (path.size < 5) return
        val q = path.dropLast(1); val square = path.last() == home && squareOf(q.toSet()) != null && (path[1] - path[0]) dot (path[2] - path[1]) == 0; val st = path.zipWithNext { a, b -> b - a }
        if (tries == 0) { val first = SquareOnQ(home, st[0], false, true); stage.answered(first, if (st[1] dot st[0] == 0 && !square) st.joinToString(" ") else "${st[1]}", square, look = Look.of(ring(home, st[0], st[0].left).map { it.p }), stage = 3, turned = 90.0) }; tries++
        if (square) { beat = 2; sounds.good(); bloom.go(1.0, 1500) } else { beat = 1; sounds.thud() } }
    val say = when (beat) { 0 -> no.ifEmpty { if (path.size == 1) "Make 'four knight\'s jumps' and be home again. The path must be a 'square'." else "Jumps: '${steps.joinToString("  ")}'" }
        1 -> if (path.last() != home) "Four jumps, but not 'home'. Turn each jump a 'quarter' to get the next." else if (path.toSet().size < 4) "Home, but there and back again is no square." else "Home, but the path 'leans': the corner is ${degrees(-steps[0], steps[1])}."
        2 -> "A 'square'! Can four jumps also make a 'rectangle that is no square'?"; else -> (if (right) "Yes, you are right: 'no'. " else "It is 'not' possible. ") + "Every jump is '√5' long, so all four sides are equal." }
    Yard(t, say, if (beat == 0) (if (path.size == 1) "A knight jumps 2 one way and 1 the other." else if (no.isNotEmpty()) "" else "${5 - path.size} to go.") else if (beat == 2) steps.joinToString("  ") else if (beat == 3) "With square corners that is always a square." else "", pad = { when (beat) {
        0 -> Line { for (s in KNIGHT) Jump(t, s, on = (path.last() + s).let { it.x in 0..7 && it.y in 0..7 }) { jump(path.last() + s) } }
        1 -> Go(t, "Jump again") { path = listOf(home); beat = 0 }
        2 -> Line { fun say(x: String) { right = x == "no"; stage.answered(NoRectangle, x, guess = 0.5, stage = 4); beat = 3; if (right) sounds.good() else sounds.thud() }
            Card(t, "Yes, it can") { say("yes") }; Card(t, "No, never") { say("no") } }
        else -> Go(t, "Done") { stage.done(Keepsake("Turn a knight's jump three times and it is home again, by a square.", "(2, 1) → (−1, 2) → (−2, −1) → (1, −2)", "Every jump is √5 long")) } } }) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-0.7, -0.7), P(7.7, 7.7))) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A chess board with a knight"; this[Shown] = Seen("KNIGHT$beat", plot::at, home, path) }.finger(onDown = { o -> val s = plot.near(o); if (plot.back(o) far s.p < 0.72) jump(s); true })) { val p = Plot(plot.rect, plot.bounds); val u = p.px(1.0); val b = p.at(P(-0.5, 7.5)); val fr = u * 0.16f; drawRoundRect(Color(0xFF6B4426), b - Offset(fr, fr), Size(8 * u + 2 * fr, 8 * u + 2 * fr), CornerRadius(8.dp.toPx())); for (x in 0..7) for (y in 0..7) drawRect(if ((x + y) % 2 == 0) Color(0xFFB07B4A) else Color(0xFFF1DDB5), p.at(P(x - 0.5, y + 0.5)), Size(u + 0.5f, u + 0.5f))
            if (path.size > 1) for (i in 1 until path.size) { val e = path[i]; val d = path[i - 1]; flour(p, d.p, e.p, Color(0xFF8C1D40), wide = 4.dp, grains = false); drawCircle(Color(0xFF8C1D40), 5.dp.toPx(), p.at(d.p)) }
            if (beat >= 2) { val q = path.dropLast(1).map { it.p }; for (i in 0..3) squareMark(p, q[i], q[(i + 3) % 4] - q[i], q[(i + 1) % 4] - q[i], Color(0xFF1E6B3A), 0.4, bloom.f) }
            drawCircle(Color(0xFFF7B733), u * 0.44f, p.at(home.p), style = Stroke(3.dp.toPx())); knight(p.at(path.last().p), u * 0.8f) } } }
private val KNIGHT = listOf(S(2, 1), S(1, 2), S(-1, 2), S(-2, 1), S(-2, -1), S(-1, -2), S(1, -2), S(2, -1))
@Composable private fun Jump(t: Tone, s: S, on: Boolean, onTap: () -> Unit) = Card(t, "$s", on = on, size = 15, onTap = onTap)
/** A chess knight, [k] high, about [c]. */
private fun DrawScope.knight(c: Offset, k: Float) { fun at(x: Float, y: Float) = Offset(c.x + (x - 0.5f) * k, c.y + (y - 0.5f) * k)
    val path = Path().apply { val o = at(0.24f, 0.92f); moveTo(o.x, o.y); fun l(x: Float, y: Float) { val q = at(x, y); lineTo(q.x, q.y) }
        fun c(a: Float, b: Float, d: Float, e: Float, f: Float, g: Float) { val q = at(a, b); val r = at(d, e); val s = at(f, g); cubicTo(q.x, q.y, r.x, r.y, s.x, s.y) }
        c(0.24f, 0.70f, 0.44f, 0.62f, 0.46f, 0.46f); c(0.38f, 0.54f, 0.28f, 0.56f, 0.20f, 0.62f); l(0.12f, 0.52f); c(0.16f, 0.36f, 0.26f, 0.20f, 0.42f, 0.14f); l(0.44f, 0.03f); l(0.54f, 0.12f); c(0.80f, 0.18f, 0.88f, 0.46f, 0.82f, 0.92f); close() }
    drawPath(path, Color(0xFF241611)); drawPath(path, Color(0xFFF7E8C9), style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round)); drawCircle(Color(0xFFF7E8C9), k * 0.035f, at(0.42f, 0.29f)) }
