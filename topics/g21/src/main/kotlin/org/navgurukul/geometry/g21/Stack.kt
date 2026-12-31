package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// One of these shrinks. A stack of cards and a frame of four sticks, pushed over together: the cards keep what they cover, the frame does not.

private val EVENING = down(Color(0xFF3A2146), Color(0xFF63304F), Color(0xFF8C4A4E))

/** Two things on two shelves whose tops are pushed across by the same amount. */
internal class Shelves(val b: Double, val tall: Double, val stick: Double, push: Double = 0.0) {
    /** Where the finger wants the tops, and where they are: the cards follow with a little swing. */
    var aim by mutableFloatStateOf(push.toFloat()); var push by mutableFloatStateOf(push.toFloat()); private var speed = 0f; var held = false
    var cards by mutableIntStateOf(20)
    val stands get() = sqrt((stick * stick - push * push).coerceAtLeast(0.0))
    val rests get() = aim == push && speed == 0f
    fun pass(dt: Float, still: Boolean) { if (still || dt <= 0f) { if (still) { push = aim; speed = 0f }; return }; var left = dt; while (left > 0) { val h = min(left, 0.008f); speed += ((aim - push) * 210f - speed * 17f) * h; push += speed * h; left -= h }; if (abs(aim - push) < 0.004f && abs(speed) < 0.03f) { push = aim; speed = 0f } }
}
/** Which of the two are out, and what is written beside them. */
internal class Told(val cards: Boolean = true, val frame: Boolean = true, val stands: Boolean = false, val sides: Boolean = true, val home: Boolean = true, val covers: Boolean = false, val narrow: Boolean = false, /** What is written on the cards; the frame can be told before them. */ val cardsToo: Boolean = true)

private val hold = Path()
private fun DrawScope.plank(y: Float, u: Float) { drawRect(Color.Black.copy(alpha = 0.22f), Offset(0f, y + 12 * u), Size(size.width, 9 * u)); drawRect(Color(0xFFA8683A), Offset(0f, y), Size(size.width, 13 * u)); drawRect(Color(0xFFD19458), Offset(0f, y), Size(size.width, 3.5f * u)); drawRect(Color(0xFF7D4524), Offset(0f, y + 10.5f * u), Size(size.width, 2.5f * u)) }

/** An evening lamp over a shelf that has room above it. */
private fun DrawScope.lamp(w: Float, room: Float, u: Float, glow: Brush?) { if (glow == null) return; val c = Offset(w * 0.5f, room - 34 * u); drawCircle(glow, c.y, c); drawLine(Color(0xFF2A1530), Offset(c.x, 0f), c - Offset(0f, 20 * u), 2.4f * u); hold.rewind(); hold.moveTo(c.x - 8 * u, c.y - 22 * u); hold.lineTo(c.x + 8 * u, c.y - 22 * u); hold.quadraticTo(c.x + 14 * u, c.y - 8 * u, c.x + 30 * u, c.y); hold.lineTo(c.x - 30 * u, c.y); hold.quadraticTo(c.x - 14 * u, c.y - 8 * u, c.x - 8 * u, c.y - 22 * u); drawPath(hold, Color(0xFFD9822B)); drawOval(Color(0xFFFFF1C2), c - Offset(20 * u, 3 * u), Size(40 * u, 7 * u)) }
/** Its light, which ends before the top of the scene does; none when there is no room for a lamp. */
private fun glowOf(w: Float, room: Float, u: Float): Brush? = if (room < 90 * u) null else Brush.radialGradient(listOf(Color(0x66FFD98A), Color(0x2EFFD98A), Color(0x00FFD98A)), Offset(w * 0.5f, room - 34 * u), room - 34 * u)
/** The stack: [n] cards, each a little further across than the one below. With [narrow] every card is shorter than the one under it. */
internal fun DrawScope.stack(v: V, b: Double, tall: Double, push: Double, n: Int, u: Float, narrow: Boolean = false) { val th = v.u * tall.toFloat() / n; val thin = th < 5 * u
    for (i in 0 until n) { val f = (i + 0.5) / n; val x = push * f; val wide = if (narrow) b * (1 - f) else b; val x0 = if (narrow) push * f else x; val p = v.at(x0, tall * (i + 1) / n); val s = Size(v.u * wide.toFloat(), th); val c = if (i % 2 == 0) Color(0xFFFFF6E0) else Color(0xFFF2C27C)
        if (thin) drawRect(c, p, Size(s.width, th + 0.4f)) else { drawRoundRect(Color(0xFF8A4B22), p, s, CornerRadius(2.5f * u)); drawRoundRect(c, p + Offset(1.2f * u, 1f * u), Size(max(0.1f, s.width - 2.4f * u), th - 1.8f * u), CornerRadius(1.8f * u)) } }
    if (thin) { val ps = if (narrow) listOf(P(0.0, 0.0), P(b, 0.0), P(push, tall)) else leaning(b, tall, push); hold.lay(v, ps); drawPath(hold, Color(0xFF8A4B22), style = Stroke((if (n > 60) 1.8f else 1f) * u)) } }
/** Four sticks with pins in their corners. */
internal fun DrawScope.frame(v: V, b: Double, stands: Double, push: Double, u: Float) { val ps = leaning(b, stands, push); hold.lay(v, ps); drawPath(hold, Color(0xFF9FD8F2).copy(alpha = 0.34f)); val q = ps.map(v::at)
    for (i in 0..3) { val a = q[i]; val c = q[(i + 1) % 4]; drawLine(Color(0xFF7A4A10), a, c, 10 * u, StrokeCap.Round); drawLine(Color(0xFFF0B63E), a, c, 6.5f * u, StrokeCap.Round); drawLine(Color(0xFFFFE3A0), a + Offset(-1f * u, -1.4f * u), c + Offset(-1f * u, -1.4f * u), 1.6f * u, StrokeCap.Round) }
    for (p in q) { drawCircle(Color(0xFF7A4A10), 7 * u, p); drawCircle(Color(0xFFFFF1CC), 4 * u, p); drawCircle(Color(0xFF7A4A10), 1.6f * u, p) } }
private fun DrawScope.stands(set: GeoSetter, v: V, x: Double, high: Double, u: Float, text: String, d: Dashes) { val a = v.at(x, 0.0); val b = v.at(x, high); drawLine(Hue.upLight, a, b, 2.4f * u, pathEffect = d.fine); drawLine(Hue.upLight, b - Offset(9 * u, 0f), b + Offset(9 * u, 0f), 2.4f * u); label(set, text, mix(a, b, 0.5f), u, Hue.up, size = 15f) }

@Composable
internal fun BoxWithConstraintsScope.ShelfScene(stage: Stage, s: Shelves, most: Double, told: Told, enabled: Boolean, step: Any?, back: Boolean = true, onMove: () -> Unit = {}) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val tilt = rememberTilt()
    val two = told.cards && told.frame; val highs = (if (told.cards) s.tall else 0.0) + (if (told.frame) s.stick else 0.0); val wide = s.b + most
    val u = min((w - 58 * d) / wide.toFloat(), (h - (if (two) 74 else 60) * d) / highs.toFloat()).coerceAtMost(30 * d); val x0 = (w - u * wide.toFloat()) / 2 + 8 * d
    // What is left over is shared: above, and under the lower shelf.
    val spare = (h - u * highs.toFloat() - (if (two) 74 else 60) * d) / 2; val y1 = spare + 34 * d + u * (if (told.cards) s.tall else s.stick).toFloat(); val y2 = y1 + 28 * d + u * s.stick.toFloat(); val v1 = remember(u, x0, y1) { V(Offset(x0, y1), u) }; val v2 = remember(u, x0, y2, two) { if (two) V(Offset(x0, y2), u) else V(Offset(x0, y1), u) }
    val room = y1 - u * (if (told.cards) s.tall else s.stick).toFloat() - 26 * d; val glow = remember(w, room, two) { if (two) null else glowOf(w, room, d) }
    val awake = rememberAwake(); val t by rememberFrames(true, awake) { dt -> if (enabled && !s.held && !stage.moving) tilt.value?.roll?.let { r -> if (abs(r) > 14) { val n = (s.aim + dt * (r.toFloat() / 10f)).coerceIn(0f, most.toFloat()); if (n != s.aim) { s.aim = n; onMove() } } }; s.pass(dt, stage.still) }
    val grab = remember { floatArrayOf(0f, 0f) }
    Canvas(Modifier.fillMaxSize().testTag("shelves").wakes(awake).semantics { contentDescription = listOfNotNull(if (told.cards) "${s.cards} cards in a stack, ${nice(s.b)} wide" + (if (told.home) " and ${nice(s.tall)} tall" else "") else null, if (told.frame) "A frame of four sticks, ${nice(s.b)} and ${nice(s.stick)} long" else null, "The tops are pushed ${tenth(s.aim.toDouble())} across").joinToString(". ") + "." }.fingerFor(step, onDown = { p -> grab[0] = p.x; grab[1] = s.aim; s.held = enabled; true },
        onMove = { p, _ -> if (enabled) { val was = (s.aim * 2).toInt(); s.aim = (grab[1] + (p.x - grab[0]) / u).coerceIn(if (back) 0f else grab[1], most.toFloat()); if (abs(s.aim - Math.round(s.aim)) < 0.12f) s.aim = Math.round(s.aim).toFloat(); if ((s.aim * 2).toInt() != was) { sounds.note(300.0 + 24 * s.aim, 30, 0.05f); buzz() }; onMove() } }, onUp = { _, _ -> s.held = false; onMove() })) {
        if (!two) lamp(w, room, d, glow)
        val p = s.push.toDouble(); val white = Color.White.copy(alpha = 0.55f)
        fun home(v: V, b: Double, tall: Double) { hold.lay(v, box(b, tall)); drawPath(hold, white, style = Stroke(1.8f * d, pathEffect = dashes.fine)) }
        if (told.cards) { plank(v1.o.y, d); if (told.home && s.aim > 0.3f) if (told.narrow) { hold.lay(v1, listOf(P(0.0, 0.0), P(s.b, 0.0), P(0.0, s.tall))); drawPath(hold, white, style = Stroke(1.8f * d, pathEffect = dashes.fine)) } else home(v1, s.b, s.tall); stack(v1, s.b, s.tall, p, s.cards, d, told.narrow)
            val top = v1.at(if (told.narrow) p else p + s.b, s.tall); if (enabled) grip(if (told.narrow) top + Offset(0f, -6 * d) else mix(v1.at(p, s.tall), top, 0.5f) + Offset(0f, -4 * d), Offset(1f, 0f), d, Hue.up, 0.5f + 0.5f * sin(t * 3))
            if (told.sides) { val m = mix(v1.at(s.b, 0.0), top, 0.55f); label(set, tenth(if (told.narrow) hypot(p - s.b, s.tall) else hypot(p, s.tall)), m + Offset(22 * d, 0f), d, Hue.ink) }
            if (told.stands && told.cardsToo) stands(set, v1, if (told.narrow) p else if (p > s.b) p else (p + s.b) / 2, s.tall, d, nice(s.tall), dashes); if (told.covers && told.cardsToo) label(set, "covers ${nice(if (told.narrow) s.b * s.tall / 2 else s.b * s.tall)}", v1.at((s.b + p * 0.4) / 2, if (told.narrow) s.tall * 0.12 else s.tall * 0.2), d, Hue.cover, Color(0xFFFFEBD2), 16f)
            label(set, "${nice(s.b)}", v1.at(s.b / 2, 0.0) + Offset(0f, 11 * d), d, Hue.along, size = 15f) }
        if (told.frame) { plank(v2.o.y, d); if (told.home && s.aim > 0.3f) home(v2, s.b, s.stick); frame(v2, s.b, s.stands, p, d); val top = v2.at(p + s.b, s.stands); if (enabled && !told.cards) grip(mix(v2.at(p, s.stands), top, 0.5f), Offset(1f, 0f), d, Hue.up, 0.5f + 0.5f * sin(t * 3))
            if (told.sides) label(set, nice(s.stick), mix(v2.at(s.b, 0.0), top, 0.55f) + Offset(22 * d, 0f), d, Hue.ink)
            if (told.stands && s.stands > 0.8) stands(set, v2, (p + s.b) / 2, s.stands, d, nice(Math.round(s.stands * 10) / 10.0), dashes); if (told.covers && s.stands > 2) label(set, "covers ${nice(Math.round(s.b * s.stands * 10) / 10.0)}", v2.at((s.b + p * 0.4) / 2, s.stands * 0.2), d, Hue.cover, Color(0xFFFFEBD2), 16f)
            label(set, "${nice(s.b)}", v2.at(s.b / 2, 0.0) + Offset(0f, 11 * d), d, Hue.along, size = 15f) }
    } }

/** What was bet about the two, for the app's ear. */
private fun shrinks(answer: String, slant: String) = Q(Make.SAME, 0.35, answer, mapOf(Bug.SLANT to slant), Task.Pair(Lying(8.0, 8.0, 10.0, 6.0), Lying(8.0, 8.0, 8.0, 6.0), true), "", "", emptyList(), 2)

@Composable
internal fun StackWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val last = remember { Make.of(if (stage.depth >= 2) Make.SAME else Make.PUSH, stage.rng, stage.world) }
    when (stage.depth) {
        1 -> when (at) { 0 -> Pushing(stage) { at = 1 }; else -> AskView(stage, last) { stage.done(Keep.stack(8.0, 10.0)) } }
        2 -> when (at) { 0 -> Pushing(stage) { at = 1 }; 1 -> FarOut(stage) { at = 2 }; else -> AskView(stage, last) { stage.done(Keep.stack(8.0, 10.0)) } }
        else -> when (at) { 0 -> StandUp(stage) { at = 1 }; 1 -> Narrow(stage) { at = 2 }; else -> AskView(stage, last) { stage.done(Keep.frame) } } } }

/** Both start upright and are pushed 6 across. */
@Composable
private fun Pushing(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(8.0, 10.0, 10.0) }; var bet by remember { mutableStateOf("") }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    LaunchedEffect(s.push, step) { if (step == 1 && s.push >= 5.99f && s.rests) { s.aim = 6f; step = 2; sounds.good() } }
    val say = when (step) { 0 -> "We will push both tops across. Which will then cover 'less'?"; 1 -> "Push the tops 'across', as far as they go."; 2 -> (if (bet == "frame") "Yes, the 'frame'." else "Only the 'frame' shrinks.") + " Its sides are still 10, but it 'stands' only 8."
        3 -> "All 20 cards are still there. They 'cover' 80, and 'stand' 10 tall."; else -> if (s.cards == 20) "But the edge has steps. What if the cards were 'thinner'?" else if (s.cards == 40) "40 cards, half as thick. Thinner still?" else "The steps have melted into a 'straight' side. It 'covers' 80, as before." }
    Place(say, EVENING, light = true, high = 130, pad = { when (step) { 0 -> Reach { for ((id, n) in listOf("frame" to "The frame", "cards" to "The cards", "both" to "Both", "neither" to "Neither")) Pick(n) { bet = id; stage.answered(shrinks("frame", "neither"), id, guess = 0.25, stage = 2, turned = 0.0, look = lookAt(box(8.0, 10.0))); step = 1; sounds.pop() } }
        1 -> Reach { Pick("Push") { s.aim = min(6f, s.aim + 1.5f) }; Pick("Back", enabled = s.aim > 0) { s.aim = max(0f, s.aim - 1.5f) } }
        2 -> { Reach { Sum("8 × 8 = 'covers 64'") }; Go("And the cards?") { step = 3 } }; 3 -> { Sum("8 × 10 = 'covers 80'"); Go("Go on") { step = 4 } }
        else -> if (s.cards < 80) Go("Thinner cards") { s.cards *= 2; sounds.note(300.0 + 4 * s.cards, 200, 0.2f) } else { Sum("8 × 10 = 'covers 80'"); Go("Go on", onClick = onDone) } } }) {
        ShelfScene(stage, s, 6.0, Told(stands = step >= 2, covers = step >= 2, cardsToo = step >= 3), step == 1, step) } }

/** A stack pushed past its own base. Is it still the same? Slide it home and see. */
@Composable
private fun FarOut(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(6.0, 8.0, 10.0).also { it.cards = 32 } }; var step by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; val sounds = LocalSounds.current
    val q = remember { Q(Make.PUSH, 0.44, "48", mapOf(Bug.SLANT to "72", Bug.EDGES to "36"), Task.Push(6.0, Slant(9.0, 8.0, hypot(9.0, 8.0)), false), "", "", emptyList(), 2) }
    LaunchedEffect(s.push, step) { if (step == 0 && s.push >= 8.99f && s.rests) { step = 1; stage.asked() } else if (step == 2 && s.push < 0.02f && s.rests) { step = 3; sounds.good() } }
    val say = when (step) { 0 -> "Push this stack 'further': until its top stands past its own base."; 1 -> "Its top now hangs clear of the 'base'. How much does it 'cover'?"; 2 -> (if (said == "48") "You say 48. " else "You say $said. ") + "Slide every card 'home' and look."; else -> if (said == "48") "'6 × 8 = 48', leaning or not. Its 'height' may even stand outside it." else "Upright it is '6 × 8 = 48', and no card came or went." }
    Place(say, EVENING, light = true, high = 130, pad = { when (step) { 0 -> Reach { Pick("Push") { s.aim = min(9f, s.aim + 3f) } }; 1 -> Keys(typed, { typed = it }) { t -> said = t; stage.answered(q, t, right(t, "48"), stage = 2, turned = 0.0, look = lookAt(leaning(6.0, 8.0, 9.0))); step = 2 }; 2 -> Reach { Pick("Slide back") { s.aim = max(0f, s.aim - 3f) } }; else -> { Sum("6 × 8 = 'covers 48'"); Go("Go on", onClick = onDone) } } }) {
        ShelfScene(stage, s, 9.0, Told(frame = false, stands = step == 1, sides = step == 1), step == 0 || step == 2, step) } }

/** Depth 3: they look alike, leaning. Stand them up: which is taller? */
@Composable
private fun StandUp(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(8.0, 8.0, 10.0, 6.0).also { it.cards = 40 } }; var bet by remember { mutableStateOf("") }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    val q = remember { Q(Make.SAME, 0.45, "frame", mapOf(Bug.SLANT to "same"), Task.Pair(Lying(8.0, 8.0, 8.0, 6.0), Lying(8.0, 8.0, 8.0, 6.0), true), "", "", emptyList(), 3) }
    LaunchedEffect(s.push, step) { if (step == 1 && s.push < 0.02f && s.rests) { step = 2; sounds.good() } }
    val say = when (step) { 0 -> "Cards above, sticks below. Stood upright, which will 'cover' more?"; 1 -> "Push both 'upright' and see."; else -> (if (bet == "frame") "Yes. " else "") + "Only the 'frame' gained: its 10 now 'stands' straight up." }
    Place(say, EVENING, light = true, high = 130, pad = { when (step) { 0 -> Reach { for ((id, n) in listOf("cards" to "The cards", "frame" to "The frame", "same" to "Both the same")) Pick(n) { bet = id; stage.answered(q, id, guess = 0.33, stage = 3, turned = 0.0, look = lookAt(leaning(8.0, 8.0, 6.0))); step = 1; sounds.pop() } }
        1 -> Reach { Pick("Push back") { s.aim = max(0f, s.aim - 1.5f) } }; else -> { Reach { Sum("Cards 8 × 8 = '64'"); Sum("Frame 8 × 10 = '80'") }; Go("Go on", onClick = onDone) } } }) {
        ShelfScene(stage, s, 6.0, Told(stands = step == 2, covers = step == 2, sides = step < 2, home = false), step == 1, step) } }

/** Each card shorter than the one below: a triangle, whose tip can be pushed anywhere. */
@Composable
private fun Narrow(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(8.0, 9.0, 10.0).also { it.cards = 36 } }; var step by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val far = 11.0
    val q = remember { Q(Make.TRI, 0.44, "36", mapOf(Bug.HALF to "72", Bug.FOOT to num(11.0 * 9 / 2)), Task.Tri(8.0, 9.0, far, null, null), "", "", emptyList(), 3) }
    LaunchedEffect(s.push, step) { if (step == 0 && s.push >= far - 0.01 && s.rests) { step = 1; stage.asked() } }
    val say = when (step) { 0 -> "Every card is 'shorter' than the one below. Push the tip past the 'base'."; 1 -> "'8 wide' below, '9 tall', and nothing at the tip. How much does it 'cover'?"; else -> if (said == "36") "'36': half of 8 × 9. Every card slides home, and the box is 'half' full." else "Every card slides 'home': it fills 'half' of the 8 × 9 box. That is '36'." }
    Place(say, EVENING, light = true, high = 130, pad = { when (step) { 0 -> Reach { Pick("Push") { s.aim = min(far.toFloat(), s.aim + 4f) } }; 1 -> Keys(typed, { typed = it }) { t -> said = t; stage.answered(q, t, right(t, "36"), stage = 3, turned = 0.0, look = lookAt(tri(8.0, 9.0, far))); if (t == "36") sounds.good(); step = 2; s.aim = 0f }; else -> { Sum("8 × 9 ÷ 2 = 'covers 36'"); Go("Go on", onClick = onDone) } } }) {
        ShelfScene(stage, s, far, Told(frame = false, stands = step == 1, sides = false, narrow = true, home = step < 2), step == 0, step); if (step == 2) HalfBox(s) } }
/** The straight box round a stack that has come home. */
@Composable
private fun BoxWithConstraintsScope.HalfBox(s: Shelves) { val d = LocalDensity.current.density; val dashes = remember(d) { Dashes(d) }; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val wide = 19.0; val u = min((w - 58 * d) / wide.toFloat(), (h - 60 * d) / 9f).coerceAtMost(30 * d); val x0 = (w - u * wide.toFloat()) / 2 + 8 * d; val y = (h - u * 9 - 60 * d) / 2 + 34 * d + u * 9
    Canvas(Modifier.fillMaxSize()) { if (s.push > 0.3f) return@Canvas; hold.lay(V(Offset(x0, y), u), listOf(P(8.0, 0.0), P(8.0, 9.0), P(0.0, 9.0))); drawPath(hold, Color.White.copy(alpha = 0.10f)); strokes(hold, d, Color.White.copy(alpha = 0.4f)); drawPath(hold, Color.White.copy(alpha = 0.8f), style = Stroke(2 * d, pathEffect = dashes.fine)) } }

// ---------------------------------------------------------------- repairs

/** `slant-height`: the sides stay 8 and 10 all the way down, while the inside goes. */
@Composable
internal fun Flatten(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(8.0, 10.0, 10.0) }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    LaunchedEffect(s.push, step) { if (step == 0 && s.push >= 9.99f && s.rests) { step = 1; sounds.thud() } }
    val say = when (step) { 0 -> if (s.aim < 1) "If sides were all, it would always cover '80'. Push it 'flat'." else "The sides are still 8 and 10. Watch what it 'covers', and push on."; else -> "Its sides are still 8 and 10, yet it covers 'nothing'. A side is no 'height'." }
    Place(say, EVENING, light = true, high = 130, pad = { Reach { Sum("8 × 10 sides", size = 16); Sum("8 × ${tenth(s.stands)} high = 'covers ${tenth(8 * s.stands)}'", size = 16) }; if (step == 0) Reach { Pick("Push") { s.aim = min(10f, if (s.aim >= 8f) 10f else s.aim + 2f) } } else Go("Go on", onClick = onDone) }) {
        ShelfScene(stage, s, 10.0, Told(cards = false, stands = true), step == 0, step) } }

/** `longer-more`: the edge grew, and the cards can be counted. */
@Composable
internal fun CountCards(stage: Stage, onDone: () -> Unit) { val s = remember { Shelves(8.0, 9.0, 10.0).also { it.cards = 12 } }; var bet by remember { mutableStateOf("") }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    LaunchedEffect(s.push, step) { if (step == 0 && s.push >= 7.99f && s.rests) step = 1 else if (step == 2 && s.push < 0.02f && s.rests) { step = 3; sounds.good() } }
    val say = when (step) { 0 -> "'12 cards'. Push the top across, and watch the 'edge' get longer."; 1 -> "The edge grew from 9 to '12'. How many cards does it cover now?"; 2 -> (if (bet == "12") "Still 12, you say. " else "$bet, you say. ") + "Slide them 'home' and see."; else -> "'12 cards', as before. A longer 'edge' does not mean it 'covers' more." }
    Place(say, EVENING, light = true, high = 130, pad = { when (step) { 0 -> Reach { Pick("Push") { s.aim = min(8f, s.aim + 2.7f) } }; 1 -> Reach { for (n in listOf("Fewer", "12", "More than 12")) Pick(n) { bet = n; step = 2; sounds.pop() } }; 2 -> Reach { Pick("Slide back") { s.aim = max(0f, s.aim - 2.7f) } }; else -> { Sum("12 cards = '12 cards'"); Go("Go on", onClick = onDone) } } }) {
        ShelfScene(stage, s, 8.0, Told(frame = false), step == 0 || step == 2, step) } }
