package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// One metre more rope: round a ball, round a stadium, round the Earth. The same gap opens under all three.

private enum class Lift { BET, UP, HOUSE, SUM, LAST }
/** What the rope goes round, and how wide it is in cm. */
private val ROUND3 = listOf("a ball" to 22.0, "a stadium" to 20_000.0, "the Earth" to 1_274_200_000.0)
private const val METRE = 100.0; private const val HIGHEST = 60f

@Composable
internal fun RopeWay(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val truth = Ring.lift(METRE)
    var phase by remember { mutableStateOf(Lift.BET) }; var at by remember { mutableIntStateOf(0) }; val bets = remember { mutableStateListOf(0f, 0f, 0f) }; var touched by remember { mutableStateOf(false) }; val up by rememberRun(if (phase >= Lift.UP) 1 else null, stage.still, 1700)
    var side by remember { mutableFloatStateOf(1f) }; var corners by remember { mutableIntStateOf(4) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var ask by remember { mutableStateOf(false) }
    val q = remember { Make.scene(Make.GROWS, 0.65, nice(truth), mapOf(Bug.ADDS to "50"), stage = 3) }
    val wide = remember { val w = Ring.width(METRE); val bugs = mapOf(Bug.TWICE to 50.0, Bug.THREE to METRE / 3, Bug.SPOKE to 2 * w); Q(Make.BACK, 0.45, nice(w), bugs.mapValues { nice(it.value) }, Task.Back(METRE, false, 1, "cm", "a rope", false), "", w, "cm", "100 ÷ π ${gives(w)}", stage = 3, bugs = bugs) }
    LaunchedEffect(phase) { if (phase == Lift.BET || phase == Lift.SUM) stage.asked() }
    if (ask) { val next = remember { Make.of(stage.rng, Make.GROWS, stage.world, 0.55) }; AskView(stage, next) { stage.done(Keepsake("Make a rim longer, and it gets wider by the extra ÷ π, however big it was before.", "ΔC = πΔd", "One metre more lifts a rope ${nice(truth)} cm, round a ball or round the Earth.")) }; return }
    fun set(v: Float) { bets[at] = v.coerceIn(0f, HIGHEST); touched = true }
    fun go() { if (at < 2) { at++; touched = false } else { val b = bets[2].toDouble(); stage.answered(q, if (abs(b - truth) <= 3) q.answer else if (abs(b - 50) <= 5) "50" else nice(b, 0), guess = 0.1, stage = 3); phase = Lift.UP } }
    val words = when (phase) { Lift.BET -> listOf("A rope fits tight round 'a ball'. Now 1 m more rope: how high does it 'lift'?", "And round a 'stadium', 200 m wide? The same 1 m more.", "And round 'the whole Earth'? The same 1 m more.")[at]
        Lift.UP -> if (up < 1f) "One metre more for each…" else if (abs(bets[2] - truth) <= 3) "All of them lift '16 cm', just as you said of the Earth." else "All of them lift '16 cm'. A kitten gets under, even round the Earth."
        Lift.HOUSE -> if (side > 0.02f) "Seen from above: only the 'corners' of the rope are extra. Shrink the house." else "The corners make one circle, '1 m' round. The house does not matter."
        Lift.SUM -> "That circle is '100 cm' round. How 'wide' is it?"
        Lift.LAST -> if (given == wide.answer) "Yes, '${nice(wide.truth!!)} cm' wide. Half of that is on each side: '${nice(truth)} cm'." else "A circle '$given cm' wide is ${nice(PI * (read(given) ?: 0.0))} cm round, not 100. It is '${nice(wide.truth!!)} cm' wide." }
    Place(words, Grounds.high, high = if (phase == Lift.SUM) 230 else 126, pad = { when (phase) {
        Lift.BET -> Reach { Pick("Lower") { set(if (touched) bets[at] - 4 else 0f) }; Pick("Higher") { set(bets[at] + 4) }; Go(if (at < 2) "Next rope" else "Add 1 metre", touched) { go() } }
        Lift.UP -> if (up >= 1f) { Go("But why?") { phase = Lift.HOUSE } }
        Lift.HOUSE -> { Reach { Pick("Smaller house", enabled = side > 0.02f) { side = (side - 0.25f).coerceAtLeast(0f) }; Pick(if (corners == 4) "More corners" else if (corners < 12) "Still more" else "Four again", enabled = side > 0.02f) { corners = when (corners) { 4 -> 6; 6 -> 12; else -> 4 } } }; if (side <= 0.02f) Go("Go on") { phase = Lift.SUM; sound.good() } }
        Lift.SUM -> Keys(typed, { typed = it }, "cm") { val v = read(it)!!; given = wide.given(v); stage.answered(wide, given, correct = wide.right(v), hints = 1, stage = 3); if (wide.right(v)) sound.good() else sound.thud(); phase = Lift.LAST }
        Lift.LAST -> { Sum("${wide.rule},  ÷ 2 ${gives(truth)}", 17); Go("Go on") { ask = true } } } }) {
        val size = constraints.box(); val path = remember { Path() }; val ground = size.height * 0.76f; val u = (ground - 26 * k.d) / HIGHEST; val col = size.width / 3
        Canvas(Modifier.fillMaxSize().testTag("ropes").wakes(awake).semantics { contentDescription = when (phase) { Lift.BET, Lift.UP -> "Three ropes: round a ball, a stadium and the Earth. " + if (phase == Lift.BET) "You lift this one ${nice(bets[at].toDouble(), 0)} centimetres" else "All three have lifted 16 centimetres"; else -> "A house with $corners corners from above, and a rope round it" } }
            .fingerFor(phase to at, onDown = { phase == Lift.BET || phase == Lift.HOUSE }, onMove = { _, by -> if (phase == Lift.BET) set(bets[at] - by.y / u) else if (phase == Lift.HOUSE) side = (side - (abs(by.x) + abs(by.y)) * (if (by.y - by.x > 0) 1 else -1) / (size.width * 0.6f)).coerceIn(0f, 1f).let { if (it < 0.05f) 0f else it } },
                onUp = { p, tapped -> if (tapped && phase == Lift.BET) set((ground - p.y) / u) })) { val time = t
            if (phase <= Lift.UP) { sky(k, ground)
                for (i in 0..2) { val x = col * (i + 0.5f); val lift = if (phase == Lift.BET) bets[i] else bets[i] + (truth.toFloat() - bets[i]) * ease(part(up, i * 0.15f, 0.7f + i * 0.15f)); val live = phase == Lift.UP || i == at; val l = col * i
                    clipRect(l, 0f, l + col, size.height) { land(k, i, x, ground, u, col, if (live) 1f else 0.45f); if (phase == Lift.UP || i <= at) { ropeAt(k, i, x, ground, u, col, lift, if (live) Hue.rim else Hue.rim.copy(alpha = 0.6f)) } else ropeAt(k, i, x, ground, u, col, 0f, Hue.rim.copy(alpha = 0.4f)) }
                    if (phase == Lift.UP && up >= 0.98f || phase == Lift.BET && lift >= 1f) { val y = ground - lift * u; span(k, Offset(l + col * 0.93f, ground), Offset(l + col * 0.93f, y), Hue.deep, 2.6f); tag(k, "${nice(lift.toDouble(), 0)} cm", Offset(l + col * 0.60f, y - 20 * k.d), Hue.deep, 14f) }
                    if (live && phase == Lift.BET) { val y = ground - lift * u; drawCircle(Color.White, 13 * k.d, Offset(x, y)); drawCircle(Hue.go, 10 * k.d, Offset(x, y)); for (s in listOf(-1, 1)) drawLine(Color.White, Offset(x - 3 * k.d, y + s * 3 * k.d), Offset(x, y + s * 6 * k.d), 2 * k.d, StrokeCap.Round).also { drawLine(Color.White, Offset(x + 3 * k.d, y + s * 3 * k.d), Offset(x, y + s * 6 * k.d), 2 * k.d, StrokeCap.Round) } }
                    if (phase == Lift.UP) kitten(k, Offset(l + col * (if (stage.still) 0.47f else 0.05f + 0.42f * ease(part(up, 0.75f, 1f))), ground), 11.5f * u, if (stage.still) 0f else time, i) 
                    tag(k, ROUND3[i].first, Offset(x, ground + (size.height - ground) * 0.62f), Hue.ink, 14f, if (live) Hue.cream else Hue.cream.copy(alpha = 0.6f)); if (i > 0) drawLine(Color.White.copy(alpha = 0.7f), Offset(l, 0f), Offset(l, size.height), 2 * k.d) } }
            else house(k, path, if (phase == Lift.HOUSE) side else 0f, corners, phase, truth) } } }

private fun DrawScope.sky(k: Kit25, ground: Float) { for ((x, y, s) in listOf(Triple(0.14f, 0.12f, 1f), Triple(0.60f, 0.07f, 0.8f), Triple(0.88f, 0.20f, 1.1f))) { val c = Offset(size.width * x, ground * y); for (i in -1..1) drawCircle(Color.White.copy(alpha = 0.75f), (13 - 3 * abs(i)) * s * k.d, c + Offset(i * 13 * s * k.d, abs(i) * 3 * k.d)) } }
/** What lies under the rope, all at one scale of centimetres: only the ball looks round from so near. */
private fun DrawScope.land(k: Kit25, i: Int, x: Float, ground: Float, u: Float, col: Float, a: Float) { val h = size.height
    if (i == 0) { drawRect(Color(0xFFDCEBC4).copy(alpha = a), Offset(x - col, ground + 11f * u), Size(2 * col, h)); val r = 11f * u; val c = Offset(x, ground + r); drawCircle(Color.White, r, c); drawCircle(Hue.ink.copy(alpha = a), r, c, style = k.pen(2f)); for (j in 0 until 5) { val q = c.toward(j * 72.0 + 18, r * 0.66f); drawCircle(Hue.ink.copy(alpha = 0.8f * a), r * 0.2f, q) }; drawCircle(Hue.ink.copy(alpha = 0.8f * a), r * 0.24f, c) }
    else if (i == 1) { drawRect(Color(0xFFD4A27A).copy(alpha = a), Offset(x - col, ground), Size(2 * col, h)); for (j in 0..8) { val y = ground + j * 9 * k.d; drawLine(Color(0xFFB07E55).copy(alpha = a), Offset(x - col, y), Offset(x + col, y), 1.4f * k.d); for (m in -4..4) drawLine(Color(0xFFB07E55).copy(alpha = a), Offset(x + (m + (j % 2) * 0.5f) * 26 * k.d, y), Offset(x + (m + (j % 2) * 0.5f) * 26 * k.d, y + 9 * k.d), 1.4f * k.d) } }
    else { drawRect(Color(0xFF6FAE5A).copy(alpha = a), Offset(x - col, ground), Size(2 * col, h)); drawRect(Color(0xFF8A5A3A).copy(alpha = a), Offset(x - col, ground + 10 * k.d), Size(2 * col, h)); for (j in -8..8) drawLine(Color(0xFF4C8A3C).copy(alpha = a), Offset(x + j * 8 * k.d, ground + k.d), Offset(x + (j + 0.4f) * 8 * k.d, ground - 6 * k.d), 1.8f * k.d, StrokeCap.Round) } }
private fun DrawScope.ropeAt(k: Kit25, i: Int, x: Float, ground: Float, u: Float, col: Float, lift: Float, color: Color) { if (i == 0) { val r = (11f + lift) * u; val c = Offset(x, ground + 11f * u); drawCircle(color, r + 2 * k.d, c, style = k.pen(5f)) } else drawLine(color, Offset(x - col, ground - lift * u - 2 * k.d), Offset(x + col, ground - lift * u - 2 * k.d), 5 * k.d) }
/** A kitten, [h] pixels to the tips of its ears, its feet at [at]. */
private fun DrawScope.kitten(k: Kit25, at: Offset, h: Float, t: Float, i: Int) { val c = listOf(Color(0xFFE48B3A), Color(0xFF5C5560), Color(0xFFF2E6D8))[i]; val y = at.y; val x = at.x; val w = h * 1.05f; val step = sin(t * 9f + i) * h * 0.05f
    for ((s, a) in listOf(-0.30f to step, -0.18f to -step, 0.20f to step, 0.32f to -step)) drawLine(c, Offset(x + s * w, y - h * 0.35f), Offset(x + s * w + a, y), h * 0.12f, StrokeCap.Round)
    drawOval(c, Offset(x - 0.42f * w, y - h * 0.66f), Size(0.84f * w, h * 0.42f)); val hx = x + 0.44f * w; val hy = y - h * 0.66f; drawCircle(c, h * 0.22f, Offset(hx, hy)); val p = k.path; for (s in listOf(-1, 1)) { p.rewind(); p.moveTo(hx + s * h * 0.20f, hy - h * 0.06f); p.lineTo(hx + s * h * 0.17f, hy - h * 0.34f); p.lineTo(hx + s * h * 0.02f, hy - h * 0.18f); p.close(); drawPath(p, c) }
    drawCircle(Hue.ink, h * 0.032f, Offset(hx + h * 0.05f, hy - h * 0.02f)); drawCircle(Hue.ink, h * 0.032f, Offset(hx + h * 0.16f, hy - h * 0.02f)); p.rewind(); p.moveTo(x - 0.40f * w, y - h * 0.48f); p.quadraticTo(x - 0.66f * w, y - h * 0.55f, x - 0.58f * w, y - h * (0.86f + 0.05f * sin(t * 4f + i))); drawPath(p, c, style = k.pen((h * 0.10f / k.d).coerceAtLeast(2f).let { Math.round(it).toFloat() })) }

/** A house of [n] equal walls from above, [side] of its full size, with a rope 16 cm (not to size with the house) off every wall. Straight parts are rose; what turns round a corner is orange. */
private fun DrawScope.house(k: Kit25, path: Path, side: Float, n: Int, phase: Lift, truth: Double) { val c = Offset(size.width / 2, size.height / 2); val room = min(size.width, size.height) / 2 - 20 * k.d; val gap = room * 0.52f; val r = (room - gap) * side; val lawn = Color(0xFFCBE3B2)
    drawRect(lawn); val turn = if (n == 4) 57.0 else 12.0; fun corner(i: Int) = c.toward(turn + i * 360.0 / n, r)
    if (side > 0.02f) { path.rewind(); for (i in 0 until n) corner(i).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }; path.close(); drawPath(path, Color(0xFFC46A4A)); drawPath(path, Color(0xFF8E4430), style = k.pen(3f)); for (i in 0 until n) drawLine(Color(0xFF8E4430), c, corner(i), 2 * k.d) }
    for (i in 0 until n) { val p = corner(i); val q = corner(i + 1); val out = turn + (i + 0.5) * 360 / n; if (side > 0.02f) { drawLine(Hue.rim, p.toward(out, gap), q.toward(out, gap), 5 * k.d, StrokeCap.Round); for (x in listOf(p, q)) drawLine(Hue.ink.copy(alpha = 0.25f), x, x.toward(out, gap), 1.5f * k.d) }; bow(p, gap, out - 360.0 / n, 360.0 / n, Hue.go, k.pen(6f)) }
    if (side <= 0.02f) { drawLine(Hue.across, c.toward(20.0, gap), c.toward(200.0, gap), 3.4f * k.d, StrokeCap.Round); tag(k, if (phase == Lift.LAST) "${nice(2 * truth)} cm" else "?", c, Hue.across); tag(k, "1 m round", c + Offset(0f, gap), Hue.go) } }
