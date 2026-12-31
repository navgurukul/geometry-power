package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import org.navgurukul.geometry.kit.rememberBuzz

// Eight repairs in a potter's workshop. In each, the learner's own rule is taken at its word and then moved until it can't hold.

/** How a repair moves: [at] is where it starts, [goal] where the truth shows, [span] how much of the way must be seen. */
private class Turn27(val at: Double, val lo: Double, val hi: Double, val step: Double, val less: String, val more: String, val goal: Double, val catch: Double, val span: Double, val lessSays: String? = null, val moreSays: String? = null)
private val TURNS = mapOf(
    Bug.ANY to Turn27(27.0, -30.0, 32.0, 9.0, "↺", "↻", 0.0, 2.0, 34.0, "Swing the rod left", "Swing the rod right"), Bug.SQUARE to Turn27(-4.6, -6.6, 6.6, 1.0, "←", "→", 0.0, 0.25, 6.0, "Slide back", "Slide on"),
    Bug.FAR to Turn27(3.0, 3.0, 12.6, 1.0, "Pull in", "Push out", 12.0, 0.12, 9.0), Bug.FLAT to Turn27(26.0, 26.0, 360.0, 40.0, "Cover", "Uncover", 360.0, 14.0, 300.0),
    Bug.ACROSS to Turn27(0.0, 0.0, 9.0, 1.0, "Up", "Down", 5.0, 0.22, 4.5, "Centre up", "Centre down"), Bug.WHOLE to Turn27(24.0, 6.0, 24.0, 2.0, "Pull back", "Push out", 12.0, 0.45, 10.0),
    Bug.PARALLEL to Turn27(0.0, 0.0, 100.0, 14.0, "↺", "↻", 70.0, 2.4, 68.0, "Wheel it back", "Wheel it on"), Bug.THREE to Turn27(8.0, 0.0, 8.0, 1.0, "Push in", "Pull out", 0.0, 0.2, 7.5))

@Composable
internal fun Mend(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.of(stage.rng, Make.home(bug), stage.world, stage.level(), bug) }; AskView(stage, q) { stage.done(Keep.mended(bug)) } }
    else Shop(stage, if (bug in TURNS) bug else Bug.ANY) { ask = true } }

@Composable
private fun Shop(stage: Stage, bug: String, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = TURNS.getValue(bug); val wall = remember { Brush.verticalGradient(listOf(Color(0xFF2F6B66), Color(0xFF235450), Color(0xFF17403D))) }
    // Which way the thread's middle lies from the centre: any way at all, but where a button says left, right, up or down, those words must stay true.
    val m = remember { stage.rng.nextDouble().let { when (bug) { Bug.ANY, Bug.FAR, Bug.PARALLEL -> 360 * it; Bug.SQUARE -> 42 + 96 * it; else -> 62 + 56 * it } } }; var x by remember { mutableDoubleStateOf(turn.at) }; var low by remember { mutableDoubleStateOf(turn.at) }; var high by remember { mutableDoubleStateOf(turn.at) }; var hit by remember { mutableStateOf(false) }; var hot by remember { mutableStateOf(false) }; var last by remember { mutableDoubleStateOf(0.0) }
    val t by rememberFrames(!stage.still, awake); val there = x == turn.goal; val over = hit && high - low >= turn.span
    // The finger's own place is kept apart from the figure's: the true place catches what passes it, and a slow finger still gets away again.
    var aim by remember { mutableDoubleStateOf(turn.at) }
    fun go(to: Double) { val was = x; val from = aim; aim = to.coerceIn(turn.lo, turn.hi); x = if (abs(aim - turn.goal) <= turn.catch || (from - turn.goal) * (aim - turn.goal) < 0) turn.goal else aim; if (x == turn.goal) { if (was != x) { buzz(); if (!hit) sound.good() }; hit = true }; low = min(low, aim); high = max(high, aim) }
    fun nudge(by: Double) { val aim = x + by; go(if ((x - turn.goal) * (aim - turn.goal) < 0) turn.goal else aim) }
    val words = when (bug) {
        Bug.ANY -> if (over) "Only 'one' way cuts the thread in half: when the rod is also 'square-on'." else "'Swing' the rod about the 'centre'. How often does it cut the thread in half?"
        Bug.SQUARE -> if (over) "Only 'halfway' along are both parts equal. There the line runs through the 'centre'." else "The set square is always 'square-on' to the thread. Slide it: where are both parts 8?"
        Bug.FAR -> if (over) "The '24 cm' thread sits 5 cm out, the '10 cm' one 12 cm out. Longer is 'nearer'." else "Push this '25.3 cm' thread 'outwards'. Where is it 24 cm long, and where 10?"
        Bug.FLAT -> if (over) "The same rim all along! A small piece shows only a little of the bend, so it 'looks' flat." else "This bit of rim looks nearly 'straight', as if the plate were huge. Pull the cloth away."
        Bug.ACROSS -> if (there && over) "Now the ring lies on the rim: '26 cm' wide. The thread, 24, does 'not' run through the centre." else if (x == 0.0) "A plate as wide as the '24 cm' thread would be this ring. Move its centre down until it fits the 'rim'." else "The ring still holds the thread's ends. Go on until it lies on the 'rim'."
        Bug.WHOLE -> if (there && over) "The spoke meets the thread's end '12 cm' from its middle: only 'half' the thread. The spoke is 13." else "This triangle took the 'whole' thread, so its corner lies off the plate. Pull it back to the 'rim'."
        Bug.PARALLEL -> if (over) "It came to lie on the thread. 'Equal' threads are equally far out, '12 cm', whichever way they point." else "The thread and the stick are both '10 cm' long. 'Wheel' the stick round to the thread."
        else -> if (over) "In a 'row' there is no ring at all. Three places fix a ring only when they are 'not' in a row." else "Push the middle chip in, to the line of the other 'two'. Does the ring stay the same?" }
    Place(words, { Plain(wall) }, light = true, high = 126, pad = { Reach { Pick(turn.less, enabled = x > turn.lo + 1e-9, says = turn.lessSays) { nudge(-turn.step) }; Pick(turn.more, enabled = x < turn.hi - 1e-9, says = turn.moreSays) { nudge(turn.step) } }; Go("Go on", over, onDone) }) {
        val size = constraints.box(); val d = k.d; val u = when (bug) { Bug.WHOLE -> min((size.width - 34 * d) / 38f, (size.height - 24 * d) / 27f); Bug.THREE -> min((size.width - 40 * d) / 27f, (size.height - 56 * d) / 26f); Bug.ACROSS -> min((size.width - 34 * d) / 27f, (size.height - 20 * d) / 30.5f); Bug.ANY, Bug.SQUARE -> min(size.width - 34 * d, size.height - 30 * d) / 21f; else -> min(size.width - 34 * d, size.height - 30 * d) / 27f }
        val v = V(if (bug == Bug.WHOLE) Offset(17 * d + 13 * u, size.height / 2) else if (bug == Bug.THREE) Offset(size.width / 2, 13 * u + 27 * d + (size.height - 26 * u - 56 * d) * 0.35f) else Offset(size.width / 2, size.height / 2 + if (bug == Bug.ACROSS) 2 * u else 0f), u); val n = P.polar(1.0, m); val l = n.left
        fun move(q: Offset, by: Offset) { val p = v.back(q); val s = P(by.x / u.toDouble(), -by.y / u.toDouble()); when (bug) { Bug.ANY -> if (p.len > 1.5) { val a = p.dir; go(aim - swing(last, a).let { if (abs(it) > 60) 0.0 else it }); last = a }; Bug.PARALLEL -> if (p.len > 1.5) { val a = p.dir; go(aim - swing(last, a).let { if (abs(it) > 60) 0.0 else it }); last = a }; Bug.SQUARE -> go(aim - (s dot l)); Bug.FAR -> go(aim + (s dot n)); Bug.FLAT -> go(aim + (if (q.x < v.o.x) -by.x else by.x) / d * 1.15 + abs(by.y) / d * 0.4); Bug.ACROSS -> go(aim - (s dot n)); Bug.WHOLE -> go(aim + s.x); else -> go(aim + (s dot P(0, 1))) } }
        Canvas(Modifier.fillMaxSize().testTag("shop").wakes(awake).semantics { contentDescription = "A plate on the potter's table" }.fingerFor(Unit, onDown = { q -> hot = true; last = v.back(q).dir; true }, onMove = ::move, onUp = { _, _ -> hot = false })) {
            val dim = 0.5f + 0.5f * sin(t * 3); when (bug) {
                Bug.ANY -> { plate(k, v, 10.0); val out = 6.0; val a = n * out + l * 8.0; val b = n * out - l * 8.0; val g = m - x; val rod = P.polar(1.0, g); val c = rod * (out / cos(x * PI / 180)); if (hit && !there) found(k, v, v.o, v.at(n * 9.4)); rod(k, v.at(rod * -4.0), v.at(rod * 10.6), 7f); thread(k, v.at(a), v.at(b)); val one = a far c; val two = c far b; if (there) squareMark(k, v.at(c), m + 90, Hue.ink); parts(k, v.at(a), v.at(c), v.at(b), nice(one), nice(two), v.at(P.O), there); clip(k, v.at(a)); clip(k, v.at(b)); drawCircle(Hue.chalk, 5 * d, v.at(c)); drawCircle(Hue.ink, 5 * d, v.at(c), style = k.flat(1.6f)); home(k, v.o); handle(k, v.at(rod * 9.0), g + 90, dim); if (hit && abs(x) > 6) tag(k, "8 and 8", v.at(n * 8.1 + l * (if (x > 0) 2.7 else -2.7)), Hue.goldDark, 13f) }
                Bug.SQUARE -> { plate(k, v, 10.0); val out = 6.0; val a = n * out + l * 8.0; val b = n * out - l * 8.0; val c = n * out - l * x; val foot = c - n * 13.0; if (hit && !there) found(k, v, v.at(n * out), v.at(n * -7.0)); drawLine(if (there) Hue.goldDark else Hue.ink.copy(alpha = 0.7f), v.at(c), v.at(foot), 2.6f * d, StrokeCap.Round); setSquare(k, v, c, -n, l); thread(k, v.at(a), v.at(b)); parts(k, v.at(a), v.at(c), v.at(b), nice(a far c), nice(c far b), v.at(n * 9.0), there); clip(k, v.at(a)); clip(k, v.at(b)); if (hit) { home(k, v.o, color = if (there) Hue.gold else Hue.gold.copy(alpha = 0.6f)); if (abs(x) > 0.8) tag(k, "8 and 8", v.at(n * out).toward(m, 44 * d), Hue.goldDark, 13f) } }
                Bug.FAR -> { plate(k, v, 13.0); if (high >= 5.0 && abs(x - 5) > 0.7) mark(k, v, n, l, 5.0, "24"); if (high >= 12.0 && abs(x - 12) > 0.7) mark(k, v, n, l, 12.0, "10"); val h = Rim.thread(13.0, x) / 2; drawLine(Hue.goldDark, v.o, v.at(n * x), 2.4f * d); thread(k, v.at(n * x + l * h), v.at(n * x - l * h)); clip(k, v.at(n * x + l * h)); clip(k, v.at(n * x - l * h)); knot(k, v.at(n * x), hot, dim); home(k, v.o); tag(k, "${nice(2 * h)} cm", v.at(n * x + l * h * 0.62).toward(m + 180, 20 * d), Hue.thread, 15f); tag(k, "${nice(x)} out", v.at(n * (x * if (x > 8) 0.72 else 0.5)).toward(m - 90, 34 * d), Hue.goldDark, 14f) }
                Bug.FLAT -> { val o = V(v.o, 13 * u); if (x >= 359) face(k, o) else { val p = k.third; val from = 90 - x / 2; p.rewind(); p.moveTo(v.o.x, v.o.y); val c = max(3, (x / 5).toInt()); for (i in 0..c) { val e = v.o.toward(from + x * i / c, 13.6f * u); p.lineTo(e.x, e.y) }; p.close(); clipPath(p) { face(k, o) }; val cloth = k.other; cloth.rewind(); cloth.moveTo(v.o.x, v.o.y); val c2 = max(3, ((360 - x) / 5).toInt()); for (i in 0..c2) { val a = from + x + (360 - x) * i / c2; val e = v.o.toward(a, (14.0f + 0.35f * sin(i * 1.7f)) * u); cloth.lineTo(e.x, e.y) }; cloth.close(); drawPath(cloth, Color(0xFFB4452F)); clipPath(cloth) { for (i in 1..5) drawCircle(Color(0x33FFE0C0), i * 2.7f * u, v.o, style = k.flat(5f)) }; drawPath(cloth, Color(0xFF7C2A1B), style = k.pen(2.4f)); for (s in listOf(from, from + x)) handle(k, v.o.toward(s, 9 * u), if (s == from) s - 90 else s + 90, dim) }; if (x >= 359) drawCircle(Hue.threadLit, 13 * u, v.o, style = k.pen(3f)) else bow(v.o, 13 * u, 90 - x / 2, x, Hue.threadLit, k.pen(3f)) }
                Bug.ACROSS -> { val o = V(v.o, 13 * u); val h = Rim.half(13.0, 24.0); val s = remember27(m, h); sherd(k, o, s); val c = n * (5 - x); val a = n * 5.0 + l * 12.0; val b = n * 5.0 - l * 12.0; drawCircle(if (there) Hue.rimLight else Hue.threadLight, v.px(c far a), v.at(c), style = if (there) k.pen(4f) else k.dashed(2.8f)); thread(k, v.at(a), v.at(b)); chalk(k, v.at(n * 5.0), v.at(c), 2.4f); clip(k, v.at(a)); clip(k, v.at(b)); handle(k, v.at(c), m + 180, dim, if (there) Hue.gold else Hue.go); tag(k, "24 cm", v.at(n * 5.0 + l * 6.0).toward(m, 0f), Hue.thread, 14f); tag(k, "${nice(2 * (c far a))} cm wide", v.at(c).toward(m + 180, 34 * d), Hue.rim, 14f) }
                Bug.WHOLE -> { plate(k, v, 13.0); val mm = P(0, 5); val e = P(x, 5.0); drawLine(Hue.thread, v.at(P(-12, 5)), v.at(P(12, 5)), 4 * d, StrokeCap.Round); if (x > 12) drawLine(Hue.threadLight, v.at(P(12, 5)), v.at(e), 3 * d, StrokeCap.Round, k.dash); drawLine(if (x > 12.01) Hue.threadLight else Hue.rim, v.o, v.at(e), 3.4f * d, StrokeCap.Round); drawLine(Hue.goldDark, v.o, v.at(mm), 3 * d, StrokeCap.Round); squareMark(k, v.at(mm), 270.0, Hue.ink, 10f); knot(k, v.at(mm)); home(k, v.o); handle(k, v.at(e), 180.0, dim, if (there) Hue.gold else Hue.go); tag(k, "${nice(x)} cm", mix(v.at(mm), v.at(e), 0.5f) - Offset(0f, 20 * d), Hue.thread, 14f); tag(k, "5", mix(v.o, v.at(mm), 0.5f) - Offset(14 * d, 0f), Hue.goldDark, 14f); tag(k, "${nice(kotlin.math.hypot(x, 5.0))} cm", mix(v.o, v.at(e), 0.55f) + Offset(8 * d, 22 * d), Hue.rim, 14f) }
                Bug.PARALLEL -> { plate(k, v, 13.0); val (a, b) = lay(13.0, 10.0, m + 35 - 70); drawLine(Hue.thread, v.at(a), v.at(b), 5 * d, StrokeCap.Round); val g = m + 35 - x; bow(v.o, 12 * u, m + 35 - high, high, Hue.goldDark.copy(alpha = 0.55f), k.pen(2.6f)); val (c, e) = lay(13.0, 10.0, g); val f = P.polar(12.0, g); drawLine(Hue.goldDark, v.o, v.at(f), 2.4f * d); squareMark(k, v.at(f), g + 90, Hue.ink, 9f); rod(k, v.at(c), v.at(e)); knot(k, v.at(f), hot, dim); home(k, v.o); tag(k, "12 cm", v.at(P.polar(6.0, g)), Hue.goldDark, 14f) }
                else -> { slide(k, v, 90.0, x); Chips.width(24.0, x)?.let { w -> tag(k, if (w < 100) "${nice(w, 0)} cm wide" else "${nice(w / 100)} m wide", Offset(size.width / 2, size.height - 16 * d), Hue.rim, 16f) } } } } } }

private fun DrawScope.plate(k: Kit27, v: V, r: Double) { drawCircle(Color.Black.copy(alpha = 0.3f), v.px(r), v.o + Offset(0f, 5 * k.d)); drawCircle(Hue.body, v.px(r), v.o); drawCircle(Hue.rim, v.px(r * 0.985), v.o, style = k.flat(4f)); drawCircle(Hue.glaze.copy(alpha = 0.6f), v.px(r * 0.93), v.o, style = k.flat(1.8f)) }
/** The line where both parts were equal stays as a dashed mark, once it has been found. */
private fun DrawScope.found(k: Kit27, v: V, a: Offset, b: Offset) { drawLine(Hue.goldDark, a, b, 2.2f * k.d, StrokeCap.Round, k.dash) }
private fun DrawScope.mark(k: Kit27, v: V, n: P, l: P, out: Double, text: String) { val h = Rim.thread(13.0, out) / 2; drawLine(Hue.thread.copy(alpha = 0.55f), v.at(n * out + l * h), v.at(n * out - l * h), 2.4f * k.d, StrokeCap.Round, k.dash); tag(k, "$text cm", v.at(n * out - l * h * 0.62), Hue.thread, 13f) }
/** A carpenter's set square, its foot at [c], its long arm along [down]. */
private fun DrawScope.setSquare(k: Kit27, v: V, c: P, down: P, along: P) { val p = k.path.lay(v, listOf(c, c + down * 6.2, c + along * 3.6)); drawPath(p, Color(0xCCE8B45A)); drawPath(p, Hue.brassDark, style = k.pen(1.8f)); squareMark(k, v.at(c), down.dir.let { if (abs(swing(it + 90, along.dir)) < 1) it else it - 90 }, Hue.ink, 9f, 1.8f) }
private val PIECES = HashMap<Int, Sherd>()
private fun remember27(m: Double, h: Double): Sherd = PIECES.getOrPut((m * 100).toInt()) { if (PIECES.size > 4) PIECES.clear(); Sherd(m - h, 2 * h, 4, 0.56) }
