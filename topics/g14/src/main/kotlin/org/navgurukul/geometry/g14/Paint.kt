package org.navgurukul.geometry.g14

import android.graphics.Paint as Pen
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

// The look, the frame round every screen, the light box with its paper and film, and the pin a film turns on.

/** The colours of one place. */
internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color) { val dark get() = ink.red > 0.6f; val soft get() = ink.copy(alpha = 0.82f); val brush = Brush.verticalGradient(listOf(top, low)) }
internal object Hue {
    /** A print shop's dark room, lit red. */ val shop = Tone(Color(0xFF571A1E), Color(0xFF2B0B11), Color(0xFFFFF1E4), Color(0xFFFFB59A), Color(0xFFFF8A5C), Color(0xFF33090A))
    /** A home seen from above. */ val home = Tone(Color(0xFFFBE7D6), Color(0xFFF3CFB6), Color(0xFF3B2320), Color(0xFFA8231C), Color(0xFFB5342A), Color.White)
    /** An empty room at night. */ val room = Tone(Color(0xFF34336F), Color(0xFF1D1B45), Color(0xFFF3F1FF), Color(0xFFFFD27A), Color(0xFFFFD27A), Color(0xFF33230A))
    /** A painted brick wall in the sun. */ val wall = Tone(Color(0xFF9FDDD5), Color(0xFF7FCBC4), Color(0xFF07363A), Color(0xFF97104F), Color(0xFF0B4F55), Color.White)
    /** A felt board. */ val felt = Tone(Color(0xFF70803F), Color(0xFF4C5A28), Color(0xFFFFFBEA), Color(0xFFFFE38F), Color(0xFFFFE38F), Color(0xFF2E3512))
    /** Behind the curtain. */ val stage = Tone(Color(0xFF1E1714), Color(0xFF0C0908), Color(0xFFFFF4DF), Color(0xFFFFCF70), Color(0xFFFFCF70), Color(0xFF2C1D05))
    /** Squared paper by a window. */ val sheet = Tone(Color(0xFFE2F1F8), Color(0xFFC6E0EC), Color(0xFF12303D), Color(0xFFB01457), Color(0xFFB01457), Color.White)
    /** A fair as the sun goes down. */ val fair = Tone(Color(0xFF23457F), Color(0xFFE79A76), Color(0xFFFFFFFF), Color(0xFFFFDD8C), Color(0xFFFFE3A3), Color(0xFF3A2208))
    /** A building site. */ val site = Tone(Color(0xFFF1E3B6), Color(0xFFDFC98A), Color(0xFF3A3010), Color(0xFF9A3B00), Color(0xFF3A3010), Color.White)

    val paper = Color(0xFFFFFBF0); val dot = Color(0xFF1C2246); val film = Color(0xFFD81F72); val blue = Color(0xFF1B62C4); val pin = Color(0xFFE23127); val good = Color(0xFF2E9E4F); val brass = Color(0xFFD9A441)
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g14")
/** Where things are on the screen of a scene, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame and its buttons

/**
 * Words above, the scene in the middle, buttons in reach below. Room once taken by words or buttons is kept, and [low] keeps room for buttons from the start.
 * [also] are sentences that may come while a finger is down: room for the longest is there before it is said, so the scene never moves under a finger.
 */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", pad: @Composable ColumnScope.() -> Unit, low: Int = 0, also: List<Pair<String, String>> = emptyList(), scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(t.brush)) { val dens = LocalDensity.current; val font = dens.fontScale; val tall = LocalConfiguration.current.screenHeightDp > 660
    var words by remember { mutableIntStateOf(0) }; var keys by remember { mutableIntStateOf(0) }; val least = max((if (font > 1.15f && tall) 91 else 76) * font, with(dens) { words.toDp().value })
    Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).onSizeChanged { words = max(words, it.height) }.heightIn(min = least.dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Alignment.CenterStart) {
        for ((a, b) in also) Lines(t, a, b, Modifier.alpha(0f).clearAndSetSemantics { }); Lines(t, task, under) }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) { val s = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); scene(s) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp).onSizeChanged { keys = max(keys, it.height) }.heightIn(min = max(low.toFloat(), with(dens) { keys.toDp().value }).dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }
@Composable private fun Lines(t: Tone, task: String, under: String, modifier: Modifier = Modifier) = Column(modifier, Arrangement.spacedBy(3.dp)) { Say(task, style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, t.soft), glow = t.glow) }
/** Something that slides or turns as one piece: it is drawn once, and only its layer moves. */
@Composable internal fun Carried(plot: Plot, move: () -> Move, draw: DrawScope.() -> Unit) = Canvas(Modifier.fillMaxSize().graphicsLayer { val m = move(); val o = plot.at(P.O); val s = plot.at(m.apply(P.O)); transformOrigin = TransformOrigin(o.x / size.width, o.y / size.height); translationX = s.x - o.x; translationY = s.y - o.y; rotationZ = -m.turn.toFloat() }) { draw() }
/** What lies still behind a scene. It has a layer of its own, so it is drawn once and not again for every step of a finger. */
@Composable internal fun Backdrop(modifier: Modifier = Modifier.fillMaxSize(), draw: DrawScope.() -> Unit) = Canvas(modifier.graphicsLayer { }) { draw() }

/** The one main action. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 54.dp), color = if (on) t.key else t.ink.copy(alpha = 0.13f), shape = RoundedCornerShape(28.dp), border = null, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 26.dp, vertical = 10.dp), display(22.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.6f))) }
/** Something to say or to pick. */
@Composable internal fun Card(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Int = 17, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 50.dp), color = if (picked) Color(0xFFFFE9B0) else if (on) Color(0xFFFFFEFA) else Color(0xFFFFFEFA).copy(alpha = 0.5f), shape = RoundedCornerShape(16.dp), border = if (picked) Hue.film else Color(0x22000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 13.dp, vertical = 8.dp), sans(size.sp, Color(0xFF241A1C), FontWeight.SemiBold, TextAlign.Center)) }
/** Buttons side by side. With big letters the last ones go to a second line rather than being squeezed. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable RowScope.() -> Unit) = androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What has been done so far, in words that change under the finger. Room is kept for [most], the longest it will say, so that the scene above stays put. */
@Composable internal fun Plate(t: Tone, text: String, modifier: Modifier = Modifier, most: String = "") = Box(modifier.heightIn(min = 42.dp).widthIn(min = 150.dp).background(if (t.dark) (if (t.low.red > 0.6f) Color(0x8C2A2145) else Color(0x33FFFFFF)) else Color(0xCCFFFFFF), RoundedCornerShape(12.dp)).border(1.dp, t.ink.copy(alpha = 0.18f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp), Alignment.Center) { if (most != "" && LocalDensity.current.fontScale > 1.05f) Geo(most, Modifier.alpha(0f).clearAndSetSemantics { }, display(20.sp, t.ink, FontWeight.Bold)); Geo(text, style = display(20.sp, t.ink, FontWeight.Bold)) }

internal enum class Icon { LEFT, RIGHT, UP, DOWN, ANTI, CLOCK, HALF }
internal fun DrawScope.icon(i: Icon, color: Color, r: Float = 9.dp.toPx(), at: Offset = center) { val w = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (i) {
        Icon.LEFT, Icon.RIGHT, Icon.UP, Icon.DOWN -> { val d = when (i) { Icon.LEFT -> Offset(-1f, 0f); Icon.RIGHT -> Offset(1f, 0f); Icon.UP -> Offset(0f, -1f); else -> Offset(0f, 1f) }; val n = Offset(-d.y, d.x); val tip = at + d * r; drawLine(color, at - d * r, tip, w.width, StrokeCap.Round); drawPath(Path().apply { val a = tip - d * (r * 0.75f) + n * (r * 0.7f); val b = tip - d * (r * 0.75f) - n * (r * 0.7f); moveTo(a.x, a.y); lineTo(tip.x, tip.y); lineTo(b.x, b.y) }, color, style = w) }
        Icon.HALF -> { drawArc(color, 180f, 180f, false, at - Offset(r, r * 0.6f), Size(2 * r, 2 * r), style = w); head(at + Offset(r, r * 0.4f), 90.0, color, r) }
        else -> scale(if (i == Icon.CLOCK) 1f else -1f, 1f, at) { drawArc(color, -150f, 240f, false, at - Offset(r, r), Size(2 * r, 2 * r), style = w); val a = 90.0; head(at + Offset(cos(a * PI / 180).toFloat(), sin(a * PI / 180).toFloat()) * r, 180.0, color, r) } } }
private fun onScreen(d: Double) = Offset(cos(d * PI / 180).toFloat(), sin(d * PI / 180).toFloat())
/** An open arrow head at [tip], going in screen direction [deg] (0 is right, 90 is down). */
private fun DrawScope.head(tip: Offset, deg: Double, color: Color, r: Float) { val p = tip - onScreen(deg - 38) * (r * 0.85f); val q = tip - onScreen(deg + 38) * (r * 0.85f); drawPath(Path().apply { moveTo(p.x, p.y); lineTo(tip.x, tip.y); lineTo(q.x, q.y) }, color, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }

/** A round button. Holding it repeats, a little faster each time. [lean] turns its picture, clockwise on the screen. */
@Composable internal fun Key(t: Tone, says: String, icon: Icon, on: Boolean = true, lean: Float = 0f, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (!on) t.ink.copy(alpha = 0.10f) else if (down) t.glow else Color(0xFFFFFEFA), CircleShape).border(1.dp, Color(0x22000000), CircleShape).semantics { contentDescription = says; role = Role.Button; if (on) onClick { tap.f(); true } }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true; try { val up = withTimeoutOrNull(380) { waitForUpOrCancellation() != null }; if (up == true) tap.f(); var wait = 160L
            if (up == null) while (live.f) { tap.f(); wait = (wait * 0.85).toLong().coerceAtLeast(45); if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }, Alignment.Center) { val c = if (on) Color(0xFF3A1A22) else t.ink.copy(alpha = 0.45f); Canvas(Modifier.size(24.dp)) { rotate(lean) { icon(icon, c) } } } }
/** Four arrows in a row: x to the right, y up. */
@Composable internal fun Nudges(t: Tone, what: String, on: Boolean = true, onStep: (P) -> Unit) = Line(8) { Key(t, "$what left", Icon.LEFT, on) { onStep(P(-1, 0)) }; Key(t, "$what up", Icon.UP, on) { onStep(P(0, 1)) }; Key(t, "$what down", Icon.DOWN, on) { onStep(P(0, -1)) }; Key(t, "$what right", Icon.RIGHT, on) { onStep(P(1, 0)) } }

// ------------------------------------------------------------------------------------------------ time

/** A number that glides. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) { var v by mutableDoubleStateOf(from); private set; var busy by mutableStateOf(false); private set; private var job: Job? = null; val f get() = v.toFloat()
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 700, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * smooth(k) }; v = to; busy = false; then() } } }
@Composable internal fun rememberEase(from: Double, still: Boolean, vararg keys: Any?): Ease { val s = rememberCoroutineScope(); return remember(*keys) { Ease(from, still, s) } }
internal fun smooth(k: Double) = k.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k

/**
 * A film on a pin. A finger pulls it round and lets it run on; near a quarter it settles there. [turn] goes past 180 and is what was really turned, anticlockwise above 0.
 */
@Stable internal class Turntable(private val still: Boolean, private val most: Double = 360.0, private val catch: Double = 7.0, private val every: Double = 90.0) {
    var pin by mutableStateOf<P?>(null); var turn by mutableDoubleStateOf(0.0); var held by mutableStateOf(false); private set; var live by mutableStateOf(false); private set
    private var speed = 0.0; private var last = 0.0; private var goal: Double? = null
    val move: Move get() = pin?.let { Move.spin(it, turn) } ?: Move.STAY
    /** How many quarters it stands at exactly, or null in between. */
    val quarters: Int? get() = (turn / 90).let { q -> round(q).toInt().takeIf { abs(q - round(q)) < 1e-6 } }
    fun hold() { held = true; live = true; goal = null; speed = 0.0; last = turn }
    fun pull(from: P, to: P, least: Double = 10.0) { val c = pin ?: return; if ((to far c) < least || (from far c) < least) return; turn = (turn + short((to - c).dir - (from - c).dir)).coerceIn(-most, most) }
    fun let() { held = false; if (still) { goal = rest(turn); turn = goal ?: turn; speed = 0.0; live = false } }
    fun glide(to: Double) { held = false; goal = to.coerceIn(-most, most); if (still) { turn = goal!!; live = false } else live = true }
    /** One press of a turn key: on to the next whole [by] in that direction, counted from where the film is already going, so quick presses add up. */
    fun nudge(by: Double) { val s = abs(by); val b = goal ?: turn; glide(if (by > 0) (kotlin.math.floor(b / s + 1e-6) + 1) * s else (kotlin.math.ceil(b / s - 1e-6) - 1) * s) }
    fun home() { held = false; speed = 0.0; goal = null; turn = 0.0; live = false }
    private fun rest(t: Double) = (round(t / every) * every).takeIf { abs(t - it) < catch }
    fun step(dt: Float) { if (dt <= 0f || !live) return; val d = dt.toDouble()
        if (held) { speed = speed * 0.7 + (turn - last) / d * 0.3; last = turn; return }
        val g = goal; if (g != null) { val gap = g - turn; if (abs(gap) < 0.3) { turn = g; goal = null; speed = 0.0; live = false } else turn += gap.sign * min(abs(gap), abs(gap) * (1 - exp(-9 * d)) + 25 * d); return }
        turn = (turn + speed * d).coerceIn(-most, most); speed *= exp(-3.2 * d); if (abs(speed) < 25) { goal = rest(turn); speed = 0.0; if (goal == null) live = false } }
}

// ------------------------------------------------------------------------------------------------ the light box

/** Dots printed on paper and on film, 336 steps across the box. The numbers are laid out once; a turned film is only a turned canvas. */
internal class Dots(val at: List<P>) { private var k = 0f; private var xy = FloatArray(0); private val pen = Pen(Pen.ANTI_ALIAS_FLAG).apply { strokeCap = Pen.Cap.ROUND; style = Pen.Style.STROKE }
    fun near(p: P) = at.minBy { it far p }
    fun draw(s: DrawScope, plot: Plot, m: Move, color: Color, alpha: Float = 1f, size: Float = 3.3f) = with(s) { if (alpha <= 0.01f) return@with; if (k != plot.scale) { k = plot.scale; xy = FloatArray(at.size * 2) { i -> val p = at[i / 2]; if (i % 2 == 0) plot.px(p.x) else -plot.px(p.y) } }
        pen.color = color.copy(alpha = color.alpha * alpha).toArgb(); pen.strokeWidth = size * plot.scale; moved(plot, m) { val o = plot.at(P.O); withTransform({ translate(o.x, o.y) }) { drawIntoCanvas { it.nativeCanvas.drawPoints(xy, pen) } } } }
    companion object { const val WIDE = 168.0; fun make(rng: Random) = Dots(scatter(WIDE + 66, 292.0, 11.0, rng)) } }

/** Draws as if everything had been moved by [m] (a slide or a spin). */
internal inline fun DrawScope.moved(plot: Plot, m: Move, draw: DrawScope.() -> Unit) { val o = plot.at(P.O); val s = plot.at(m.apply(P.O)); val turn = -m.turn.toFloat(); withTransform({ translate(s.x - o.x, s.y - o.y); rotate(turn, o) }) { draw() } }

/** The pane of the light box: as wide as the screen, as high as there is room. Its middle is (0, 0) and it is 336 steps wide. */
@Composable internal fun BoxScope.LightBox(area: Size, says: String, hands: (Plot) -> Modifier = { Modifier }, seen: (Plot) -> Any, over: @Composable BoxScope.(Plot) -> Unit = {}, draw: DrawScope.(Plot) -> Unit) { val d = LocalDensity.current; val u = d.density; val w = min(area.width - 24 * u, 460 * u); val h = min(area.height - 16 * u, w * 1.34f)
    val plot = remember(w, h) { boxPlot(Size(w, h)) }
    Box(Modifier.align(Alignment.Center).size(with(d) { w.toDp() }, with(d) { h.toDp() })) {
        Backdrop { val r = CornerRadius(12.dp.toPx())
            drawRoundRect(Color(0x55FFC9A8), Offset(-7.dp.toPx(), -7.dp.toPx()), Size(w + 14.dp.toPx(), h + 14.dp.toPx()), CornerRadius(19.dp.toPx())); drawRoundRect(Color(0xFFC9BDB8), Offset(-3.dp.toPx(), -3.dp.toPx()), Size(w + 6.dp.toPx(), h + 6.dp.toPx()), CornerRadius(15.dp.toPx()))
            drawRoundRect(Brush.radialGradient(listOf(Color.White, Hue.paper, Color(0xFFF6EBD8)), Offset(w / 2, h / 2), w * 0.78f), Offset.Zero, Size(w, h), r) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(seen(plot)) }.then(hands(plot))) { clipRect { draw(Plot(plot.rect, plot.bounds)) } }
        over(plot) } }
internal fun boxPlot(s: Size): Plot { val k = s.width / (2 * Dots.WIDE); val v = s.height / k / 2; return Plot(Rect(Offset.Zero, s), Span(P(-Dots.WIDE, -v), P(Dots.WIDE, v))) }

/** The film itself: a hint of blue, its edge, and printers' marks that show at a glance how it lies on the paper. */
internal fun DrawScope.filmSheet(plot: Plot, m: Move, alpha: Float = 1f) = moved(plot, m) { val v = plot.bounds.h / 2 - 10; val a = plot.at(P(-150.0, v)); val b = plot.at(P(150.0, -v)); drawRoundRect(Color(0xFF6FC3FF).copy(alpha = 0.10f * alpha), a, Size(b.x - a.x, b.y - a.y), CornerRadius(10.dp.toPx())); drawRoundRect(Color(0xFF2B7FC4).copy(alpha = 0.34f * alpha), a, Size(b.x - a.x, b.y - a.y), CornerRadius(10.dp.toPx()), style = Stroke(1.5.dp.toPx())); marks(plot, Hue.film.copy(alpha = 0.75f * alpha)) }
internal fun DrawScope.marks(plot: Plot, color: Color) { for (x in listOf(-132, 132)) for (y in listOf(-1, 1)) { val c = plot.at(P(x.toDouble(), y * (plot.bounds.h / 2 - 34))); val r = 6 * plot.scale; drawCircle(color, r, c, style = Stroke(1.4.dp.toPx())); drawLine(color, c - Offset(r * 1.7f, 0f), c + Offset(r * 1.7f, 0f), 1.4.dp.toPx()); drawLine(color, c - Offset(0f, r * 1.7f), c + Offset(0f, r * 1.7f), 1.4.dp.toPx()) } }
/** Crosses every [step], as on squared paper. */
internal fun DrawScope.crosses(plot: Plot, step: Double, color: Color, arm: Float = 2.6f.dp.toPx()) { val s = plot.bounds; var x = -Math.floor(-s.lo.x / step) * step; while (x <= s.hi.x) { var y = -Math.floor(-s.lo.y / step) * step; while (y <= s.hi.y) { val c = plot.at(P(x, y)); drawLine(color, c - Offset(arm, 0f), c + Offset(arm, 0f), 1.dp.toPx()); drawLine(color, c - Offset(0f, arm), c + Offset(0f, arm), 1.dp.toPx()); y += step }; x += step } }

/** A drawing pin from above. [lift] is how far it is held off the sheet, 0 to 1. */
internal fun DrawScope.pushPin(c: Offset, color: Color = Hue.pin, lift: Float = 0f, size: Float = 12f) { val r = size.dp.toPx() * (1 + 0.18f * lift); drawCircle(Color.Black.copy(alpha = 0.22f - 0.08f * lift), r * 1.05f, c + Offset(2.dp.toPx(), 3.dp.toPx()) * (1 + 3 * lift)); drawCircle(lerp(color, Color.Black, 0.28f), r, c); drawCircle(color, r * 0.86f, c - Offset(0f, r * 0.06f)); drawCircle(lerp(color, Color.White, 0.35f), r * 0.5f, c - Offset(r * 0.06f, r * 0.12f)); drawCircle(Color.White.copy(alpha = 0.85f), r * 0.15f, c - Offset(r * 0.32f, r * 0.38f)); drawCircle(Color(0xFF3B0A08), r * 0.13f, c) }

/** A flag on a pole: foot, top, tip, and where the cloth ends on the pole. */
internal fun flag(o: P, k: Double = 1.0) = listOf(o, o + P(0, 5) * k, o + P(3, 3.5) * k, o + P(0, 2) * k)
internal fun DrawScope.flagOn(plot: Plot, f: List<P>, cloth: Color, line: Color, full: Boolean, w: Float = 2.6f, dash: Boolean = false) { val q = f.map(plot::at); val p = Path().apply { moveTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y); close() }; val e = if (dash) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())) else null
    if (full) drawPath(p, cloth); drawPath(p, line, style = Stroke(w.dp.toPx(), join = StrokeJoin.Round, pathEffect = e)); drawLine(line, q[0], q[1], (w + 1).dp.toPx(), StrokeCap.Round, e); drawCircle(line, (w * 1.3f).dp.toPx(), q[0])
    for (i in 0..3) plot.ink.line(q[i], q[(i + 1) % 4], w.dp.toPx()) }
internal fun Color.dim(a: Float) = copy(alpha = alpha * a)
/** Plane direction of a step on the screen. */
internal fun dirOf(o: Offset) = norm(Math.toDegrees(kotlin.math.atan2(-o.y, o.x).toDouble()))

/** The finger on a pinned film: it sets the pin, carries it, or pulls the film round. [hover] is where a pin in the hand is now. */
@Stable internal class PinHand(val table: Turntable) { var hover by mutableStateOf<P?>(null); private var what = 0; private var last = P.O; private var first = P.O
    fun on(plot: Plot, mayMove: Boolean, mayTurn: Boolean = true, snap: (P) -> P = { it }, onPin: (P) -> Unit = {}) = Modifier.finger(
        onDown = { o -> val p = plot.back(o); last = p; first = p; val c = table.pin; what = if (c == null || mayMove && (c far p) < 26) 1 else if (mayTurn) 2 else 3; if (what == 1 && !mayMove) false else { if (what == 1 && c != null) table.glide(0.0); if (what == 2) table.hold(); true } },
        onMove = { o, _ -> val p = plot.back(o); if (what == 1) { if (hover != null || (p far first) > 8) hover = snap(plot.keep(p + P(0, 34))) } else if (what == 2) table.pull(last, p); last = p },
        onUp = { o, tapped -> val p = snap(plot.keep(plot.back(o))); if (what == 2) table.let(); if (what == 1 || tapped && mayMove) { val at = if (tapped) p else hover ?: p; hover = null; if (table.pin == null || !(what == 1 && tapped)) { table.home(); table.pin = at; onPin(at) } }; hover = null }) }
internal fun Plot.keep(p: P) = bounds.wider(-12.0).keep(p)
@Composable internal fun rememberTable(stage: org.navgurukul.geometry.kit.Stage, vararg keys: Any?, catch: Double = 7.0): Turntable { val t = remember(*keys) { Turntable(stage.still, catch = catch) }; org.navgurukul.geometry.kit.rememberFrames(on = t.live) { t.step(it) }; return t }

/** Puts something where the finger is. A tap means the very spot; once the finger really drags, the thing rides [lift] steps above it, in sight. */
internal fun Modifier.placing(plot: Plot, lift: Double, may: () -> Boolean, onDown: (P) -> Unit, onDrag: (P) -> Unit = onDown, onEnd: (tapped: Boolean) -> Unit = {}): Modifier = composed { val from = remember { arrayOf(Offset.Zero) }; val here = remember { arrayOf(Offset.Zero) }; val drags = remember { booleanArrayOf(false) }; val slop = LocalDensity.current.density * 8
    // New words can move the picture under a resting finger. That is no drag, so the finger is followed on the screen, not on the picture.
    onGloballyPositioned { here[0] = it.positionInRoot() }.finger(onDown = { from[0] = it + here[0]; drags[0] = false; if (may()) { onDown(plot.back(it)); true } else false }, onMove = { o, _ -> if ((o + here[0] - from[0]).getDistance() > slop) drags[0] = true; if (drags[0]) onDrag(plot.back(o) + P(0.0, lift)) }, onUp = { _, _ -> onEnd(!drags[0]) }) }
