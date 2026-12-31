package org.navgurukul.geometry.g15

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Written
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans

// The look: one colour set for each place, the frame round every screen, its buttons, and everything that is drawn more than once.
// Real things are warm. What is only in the glass is ice blue and see-through. The mirror is silver, with short strokes on its blind side.

/** The colours of one place. */
internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color, val dark: Boolean = false) { val soft = ink.copy(alpha = 0.82f); val brush = Brush.verticalGradient(listOf(top, low)) }
internal object Hue {
    /** A power cut. */ val night = Tone(Color(0xFF16262C), Color(0xFF0A1417), Color(0xFFEFF6F2), Color(0xFFFFCB66), Color(0xFFFFC14D), Color(0xFF2B1B00), true)
    /** A desk with blotting paper. */ val desk = Tone(Color(0xFFF4CB62), Color(0xFFE5AA3B), Color(0xFF2B1F05), Color(0xFF9C2512), Color(0xFF21365A), Color.White)
    /** A harbour in the morning. */ val sea = Tone(Color(0xFFDDF4F0), Color(0xFF93D3D8), Color(0xFF0A3340), Color(0xFFAE2F16), Color(0xFF0B4A5C), Color.White)
    /** A post office counter. */ val post = Tone(Color(0xFFF3E6D0), Color(0xFFE0C9A2), Color(0xFF33240F), Color(0xFF17499A), Color(0xFF17499A), Color.White)
    /** The phone's own screen, switched off. */ val off = Tone(Color.Black, Color.Black, Color(0xFFB9BEC4), Color(0xFFFFFFFF), Color(0xFF2B2F35), Color(0xFFF2F4F6), true)
    /** A tailor's shop, seen from the side. */ val tailor = Tone(Color(0xFF4A3346), Color(0xFF2C1E2C), Color(0xFFFFF1E6), Color(0xFFFFBE8A), Color(0xFFFFB071), Color(0xFF35170A), true)
    /** Fields by a river. */ val land = Tone(Color(0xFFEDF4CF), Color(0xFFC9DE98), Color(0xFF26330F), Color(0xFF99330F), Color(0xFF2F5D1E), Color.White)
    /** The palace hall. */ val hall = Tone(Color(0xFF13463F), Color(0xFF082421), Color(0xFFF7F3E2), Color(0xFFF5D27A), Color(0xFFF3CF74), Color(0xFF2C2205), true)
    /** The table under a carrom board. */ val wood = Tone(Color(0xFFDCEAE4), Color(0xFFB4CDC3), Color(0xFF17322A), Color(0xFF9C2512), Color(0xFF7A3F1D), Color.White)
    /** A quiet page for questions. */ val page = Tone(Color(0xFFF6F0F6), Color(0xFFE4D8E7), Color(0xFF2D1B33), Color(0xFF8A1C6C), Color(0xFF6B2A7A), Color.White)
    /** The barber's. */ val barber = Tone(Color(0xFFFCEBE5), Color(0xFFF1CDC3), Color(0xFF3A1714), Color(0xFFB3261E), Color(0xFFB3261E), Color.White)

    val warm = Color(0xFFFFC14D); val twin = Color(0xFF8FE3F5); val silver = Color(0xFFD5E9EE); val good = Color(0xFF9BE37C); val miss = Color(0xFFFF8A73)
    /** The same meanings on light ground. */
    val warmDeep = Color(0xFFC24A00); val twinDeep = Color(0xFF00718F); val glassDeep = Color(0xFF5C7C89); val goodDeep = Color(0xFF2E7D1F); val missDeep = Color(0xFFB3261E)
}
internal val Tone.real get() = if (dark) Hue.warm else Hue.warmDeep
internal val Tone.twin get() = if (dark) Hue.twin else Hue.twinDeep
internal val Tone.good get() = if (dark) Hue.good else Hue.goodDeep
internal val Tone.miss get() = if (dark) Hue.miss else Hue.missDeep

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g15")
/** Where things are in the scene now on screen, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame and its buttons

/** Words above, the scene from side to side in the middle, buttons in reach below. Words and buttons keep room, so the scene never jumps. */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", low: Int = 122, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(t.brush)) { val dens = LocalDensity.current; val font = dens.fontScale; val tall = LocalConfiguration.current.screenHeightDp > 660
    // Big letters may need another line. Room once taken is kept, so the scene does not move under a finger.
    var room by remember { mutableIntStateOf(0) }; val least = max((if (font > 1.15f && tall) 98 else 76) * font, with(dens) { room.toDp().value })
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).onSizeChanged { room = max(room, it.height) }.heightIn(min = least.dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Say(tied(task), style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow); if (under.isNotEmpty()) Say(tied(under), style = sans(16.sp, t.soft), glow = t.glow) }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) { val s = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); scene(s) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp).heightIn(min = low.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }

/** An address or the name of a mirror stays on one line. */
private val ONE_PIECE = Regex("""\(−?[\d.]+, −?[\d.]+\)|[xy] = −?[\dx.]+( [+−] \d+)?|\d cm\b|\d m\b""")
internal fun tied(s: String) = ONE_PIECE.replace(s) { it.value.replace(' ', '\u00A0') }

/** One finger for a scene with steps: when [step] changes under it, that stroke is over. (The kit's own way swallows the next touch when the step changes with the very last move.) */
internal fun Modifier.strokes(step: Any?, onDown: (Offset) -> Boolean, onMove: (at: Offset, by: Offset) -> Unit = { _, _ -> }, onUp: (at: Offset, tapped: Boolean) -> Unit = { _, _ -> }): Modifier = composed { val now = rememberUpdatedState(step); val mine = remember { arrayOfNulls<Any?>(1) }; val live = remember { booleanArrayOf(false) }
    finger(onDown = { o -> mine[0] = now.value; live[0] = onDown(o); live[0] }, onMove = { at, by -> if (live[0]) { if (now.value == mine[0]) onMove(at, by) else { live[0] = false; onUp(at, false) } } }, onUp = { at, tapped -> if (live[0]) { live[0] = false; onUp(at, tapped && now.value == mine[0]) } }) }

/** The drawing itself. */
@Composable internal fun BoxScope.Scene(says: String, seen: Seen, hands: Modifier = Modifier, draw: DrawScope.() -> Unit) = Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(seen) }.then(hands)) { draw() }

/** The one main action. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 54.dp), color = if (on) t.key else t.ink.copy(alpha = 0.13f), shape = RoundedCornerShape(28.dp), border = null, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 26.dp, vertical = 10.dp), display(21.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.62f))) }
/** Something to say or pick. */
@Composable internal fun Card(t: Tone, text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Int = 17, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 50.dp), color = if (t.dark) (if (picked) Color(0xFFFFE9B0) else Color(0xFFF3F6F4).copy(alpha = if (on) 1f else 0.45f)) else if (picked) Color(0xFFFFE9B0) else Color.White.copy(alpha = if (on) 1f else 0.5f),
    shape = RoundedCornerShape(16.dp), border = if (picked) t.key else Color(0x26000000), borderWidth = if (picked) 2.dp else 1.dp, enabled = on) { Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), sans(size.sp, Color(0xFF1E1A24), FontWeight.SemiBold, TextAlign.Center)) }
/** Side by side; with big letters the last ones go to a second line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(7.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What has been done so far, in words or numbers that change under the finger. */
@Composable internal fun Plate(t: Tone, text: String, modifier: Modifier = Modifier, ink: Color = t.ink) = Box(modifier.heightIn(min = 42.dp).widthIn(min = 130.dp, max = 214.dp).background(if (t.dark) Color(0x2EFFFFFF) else Color(0xB3FFFFFF), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp), Alignment.Center) { Geo(text, style = display(19.sp, ink).copy(textAlign = TextAlign.Center)) }

/** A number being typed, with what it is counted in. */
@Composable internal fun Typed(t: Tone, typed: String, unit: String) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Written(typed); Geo(unit, style = sans(20.sp, t.ink, FontWeight.SemiBold)) }

internal enum class Icon { LEFT, RIGHT, UP, DOWN, ANTI, CLOCK }
private fun DrawScope.icon(i: Icon, color: Color) { val r = 8.5.dp.toPx(); val w = 2.8.dp.toPx(); val pen = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun tip(at: Offset, d: Offset) { val n = Offset(-d.y, d.x); val a = at - d * (r * 0.75f) + n * (r * 0.7f); val b = at - d * (r * 0.75f) - n * (r * 0.7f); drawPath(Path().apply { moveTo(a.x, a.y); lineTo(at.x, at.y); lineTo(b.x, b.y) }, color, style = pen) }
    if (i.ordinal < 4) { val d = listOf(Offset(-1f, 0f), Offset(1f, 0f), Offset(0f, -1f), Offset(0f, 1f))[i.ordinal]; drawLine(color, center - d * r, center + d * r, w, StrokeCap.Round); tip(center + d * r, d) }
    else { val s = if (i == Icon.CLOCK) 1f else -1f; drawArc(color, if (s > 0) -210f else 30f, 240f * s, false, center - Offset(r, r), Size(2 * r, 2 * r), style = pen); val a = (30.0 * PI / 180).toFloat(); val e = center + Offset(cos(a) * r * s, sin(a) * r); tip(e + Offset(-0.12f * r * s, 0.25f * r), Offset(-0.35f * s, 0.93f)) } }
/** A round button. Holding it repeats, a little faster each time. */
@Composable internal fun Key(t: Tone, says: String, icon: Icon, on: Boolean = true, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (!on) t.ink.copy(alpha = 0.10f) else if (down) t.glow else Color(0xFFFDFEFB), CircleShape).border(1.dp, Color(0x26000000), CircleShape).semantics { contentDescription = says; role = Role.Button; if (on) onClick { tap.f(); true } }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true; try { val up = withTimeoutOrNull(380) { waitForUpOrCancellation() != null }; if (up == true) tap.f(); var wait = 160L
            if (up == null) while (live.f) { tap.f(); wait = (wait * 0.85).toLong().coerceAtLeast(45); if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }, Alignment.Center) { val c = if (on) Color(0xFF1C2B30) else t.ink.copy(alpha = 0.45f); Canvas(Modifier.size(24.dp)) { icon(icon, c) } } }
/** Four arrows in a row, along the page: x to the right, y up. */
@Composable internal fun Nudges(t: Tone, what: String, on: Boolean = true, onStep: (P) -> Unit) = Line(8) { Key(t, "$what left", Icon.LEFT, on) { onStep(P(-1, 0)) }; Key(t, "$what up", Icon.UP, on) { onStep(P(0, 1)) }; Key(t, "$what down", Icon.DOWN, on) { onStep(P(0, -1)) }; Key(t, "$what right", Icon.RIGHT, on) { onStep(P(1, 0)) } }

/** A brass wheel with numbers. Roll it with a finger, or tap above or below the middle. */
@Composable internal fun Wheel(t: Tone, says: String, value: Int, range: IntRange, on: Boolean = true, onValue: (Int) -> Unit) { val now = latest(value); val set = latest(onValue); var slip by remember { mutableFloatStateOf(0f) }; val geo = rememberGeo(); val buzz = rememberBuzz(); val live = latest(on); val row = with(LocalDensity.current) { 38.dp.toPx() }
    fun step(by: Int) { val v = (now.f + by).coerceIn(range); if (v != now.f) { set.f(v); now.f = v; buzz() } }
    Box(Modifier.size(72.dp, 114.dp)) {
        Canvas(Modifier.fillMaxSize().testTag(says).semantics { contentDescription = "$says, ${num(value.toDouble())}"; progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), range.last - range.first - 1); setProgress { v -> step(v.roundToInt() - now.f); true } }
            .finger(onDown = { live.f }, onMove = { _, by -> slip += by.y; while (slip > row * 0.6f && now.f < range.last) { step(1); slip -= row }; while (slip < -row * 0.6f && now.f > range.first) { step(-1); slip += row }; slip = slip.coerceIn(-row * 0.7f, row * 0.7f) },
                onUp = { at, tapped -> slip = 0f; if (tapped) { if (at.y < size40(row)) step(1) else if (at.y > 2 * size40(row)) step(-1) } })) {
            drawRoundRect(WHEEL, cornerRadius = CornerRadius(14.dp.toPx())); drawRoundRect(Color(0xFFFFF8E2), Offset(6.dp.toPx(), row), Size(size.width - 12.dp.toPx(), row), CornerRadius(8.dp.toPx()))
            clipRect { for (k in -2..2) { val v = value + k; if (v !in range) continue; val y = size.height / 2 - k * row + slip; val far = (abs(y - size.height / 2) / (1.6f * row)).coerceIn(0f, 1f); geo(geo, num(v.toDouble()), Offset(size.width / 2, y), display(if (k == 0) 25.sp else 20.sp, Color(0xFF3A2606).copy(alpha = (1 - far * 0.72f) * if (on) 1f else 0.6f))) } }
            drawRoundRect(Color(0x66553A08), style = Stroke(1.5.dp.toPx()), cornerRadius = CornerRadius(14.dp.toPx())) }
        val d = LocalDensity.current; QuietSpot("$says up", with(d) { Offset(36.dp.toPx(), 19.dp.toPx()) }, 44.dp, on && value < range.last) { step(1) }; QuietSpot("$says down", with(d) { Offset(36.dp.toPx(), 95.dp.toPx()) }, 44.dp, on && value > range.first) { step(-1) } } }
private fun size40(row: Float) = row
private val WHEEL = Brush.verticalGradient(listOf(Color(0xFFB98A34), Color(0xFFF1D58E), Color(0xFFFBEBBB), Color(0xFFF1D58E), Color(0xFFB98A34)))

// ------------------------------------------------------------------------------------------------ time

/** A number that glides to where it is sent. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) { var v by mutableDoubleStateOf(from); private set; val f get() = v.toFloat(); var busy by mutableStateOf(false); private set; private var job: Job? = null
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 700, even: Boolean = false, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * if (even) k else smooth(k) }; v = to; busy = false; then() } } }
@Composable internal fun rememberEase(from: Double, still: Boolean, vararg keys: Any?): Ease { val s = rememberCoroutineScope(); return remember(*keys) { Ease(from, still, s) } }
internal fun smooth(k: Double) = k.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k
/** 0 to 1 and back, slowly, for what wants to be touched. It rests with the scene, and at once when less movement is asked for. */
@Composable internal fun rememberBreath(still: Boolean, awake: Awake, on: Boolean = true): State<Float> { val t = if (still || !on) remember { mutableFloatStateOf(0f) } else rememberFrames(awake = awake); return remember(t) { derivedStateOf { 0.5f - 0.5f * cos(t.value * 3.4f) } } }

// ------------------------------------------------------------------------------------------------ things

/** One flat piece of a thing: filled, or drawn with a pen [wide]. Measured in hundredths of the thing's size, y down, pointing right. */
internal class Bit(d: String, val color: Long, wide: Float = 0f) { val path: Path by lazy { PathParser().parsePathString(d).toPath() }; val pen = if (wide > 0) Stroke(wide, cap = StrokeCap.Round, join = StrokeJoin.Round) else null }
internal class Thing(vararg val bits: Bit)
/** Draws a thing at [at], [size] pixels long, turned [deg] anticlockwise, face down when [over]. With a [tint] it is only a picture in the glass. */
internal fun DrawScope.put(g: Thing, at: Offset, size: Float, deg: Double = 0.0, over: Boolean = false, tint: Color? = null, alpha: Float = 1f) = withTransform({ translate(at.x, at.y); rotate(-deg.toFloat(), Offset.Zero); scale(size / 100, if (over) -size / 100 else size / 100, Offset.Zero) }) {
    for (b in g.bits) { val own = Color(b.color); val c = if (tint == null) own else lerp(lerp(tint, Color.Black, 0.55f), lerp(tint, Color.White, 0.35f), own.luminance().coerceIn(0f, 1f)); if (b.pen != null) drawPath(b.path, c, alpha, b.pen) else drawPath(b.path, c, alpha) } }
internal fun DrawScope.put(g: Thing, plot: Plot, o: Pose, size: Float, tint: Color? = null, alpha: Float = 1f) { val c = plot.at(o.at); put(g, c, size, o.deg, o.over, tint, alpha); plot.ink.dot(c, size * 0.4f) }

internal object Things {
    val torch = Thing(Bit("M-46 -9H6L28 -17H37Q41 -17 41 -13V13Q41 17 37 17H28L6 9H-46Q-50 9 -50 5V-5Q-50 -9 -46 -9Z", 0xFFB9C4C6), Bit("M28 -17H37Q41 -17 41 -13V13Q41 17 37 17H28Z", 0xFFFFE9A8), Bit("M-34 -9H-22V9H-34Z", 0xFFE4572E), Bit("M-12 0H-4", 0xFF44585E, 7f))
    val shoe = Thing(Bit("M-40 -13C-28 -21 -6 -14 8 -18C28 -23 46 -14 46 0C46 14 30 20 10 17C-6 15 -28 20 -40 13C-47 7 -47 -7 -40 -13Z", 0xFF9A7355), Bit("M-34 -8C-26 -13 -12 -10 -6 -9C-2 -4 -2 4 -6 9C-14 10 -26 13 -34 8C-38 4 -38 -4 -34 -8Z", 0xFF4B352B), Bit("M6 -7L10 7M14 -7L18 7", 0xFFE9D7C3, 3f))
    /** With a float on one side only, so that its twin can be told from it. */
    val boat = Thing(Bit("M-20 0V34M10 0V34", 0xFF7A4B22, 5f), Bit("M-34 34Q-30 28 -24 28H18Q28 29 32 34Q28 39 18 40H-24Q-30 40 -34 34Z", 0xFFF2D9A6), Bit("M-44 -13Q-47 0 -44 13Q-6 21 18 14Q38 8 50 0Q38 -8 18 -14Q-6 -21 -44 -13Z", 0xFFE2532B), Bit("M-36 -7Q-38 0 -36 7Q-6 13 14 8Q26 4 32 0Q26 -4 14 -8Q-6 -13 -36 -7Z", 0xFFF9E4BD), Bit("M-18 -10V10M6 -9V9", 0xFFB5652B, 5f))
    val person = Thing(Bit("M-9 -62L-10 -3H4L1 -62ZM-1 -62L4 -3H17L10 -62Z", 0xFF4E3B63), Bit("M-10 -4H6Q8 0 6 0H-10ZM4 -4H19Q22 0 19 0H4Z", 0xFF2A1D25), Bit("M-15 -56L-13 -122Q-11 -132 0 -133Q11 -132 12 -122L16 -56Q0 -52 -15 -56Z", 0xFFE0623C), Bit("M-1 -118L4 -80L14 -72", 0xFFC98A5E, 7f), Bit("M-4 -136H5V-128H-4Z", 0xFFC98A5E), Bit("M-12 -147C-12 -157 -6 -160 1 -160C9 -160 13 -154 13 -149L16 -144L12 -142C12 -137 8 -133 2 -133C-6 -133 -12 -138 -12 -147Z", 0xFFD79B6E), Bit("M-14 -140C-19 -156 -8 -162 2 -161C9 -160 12 -157 12 -154C4 -156 -2 -153 -4 -146C-5 -140 -9 -138 -14 -140ZM-22 -148A6 6 0 1 0 -10 -148A6 6 0 1 0 -22 -148Z", 0xFF2A1A18), Bit("M8 -150H8.5", 0xFF1D1210, 3f))
    val house = Thing(Bit("M-30 0H30V40H-30Z", 0xFFF4E2C4), Bit("M-42 2L0 -38L42 2Z", 0xFFB5432A), Bit("M-8 14H10V40H-8Z", 0xFF6C3B22), Bit("M-23 12H-14V22H-23Z", 0xFF5B8FA8))
    val plants = Thing(Bit("M-44 30H44V40H-44Z", 0xFF8A5A33), Bit("M-28 30V6M0 30V-2M28 30V6", 0xFF3E7A2C, 5f), Bit("M-28 12Q-46 6 -40 -10Q-26 -6 -28 12ZM-28 14Q-12 8 -16 -8Q-30 -4 -28 14ZM0 6Q-18 0 -13 -18Q2 -12 0 6ZM0 8Q16 2 12 -16Q-2 -10 0 8ZM28 12Q10 6 16 -10Q30 -6 28 12ZM28 14Q46 8 40 -8Q26 -4 28 14Z", 0xFF4E9A35))
    /** Someone with a bucket, from above. */
    val walker = Thing(Bit("M14 24A15 15 0 1 0 44 24A15 15 0 1 0 14 24Z", 0xFF5F7C8A), Bit("M19 24A10 10 0 1 0 39 24A10 10 0 1 0 19 24Z", 0xFF9FE0EE), Bit("M-30 0A30 30 0 1 0 30 0A30 30 0 1 0 -30 0Z", 0xFFE0623C), Bit("M-17 0A17 17 0 1 0 17 0A17 17 0 1 0 -17 0Z", 0xFF2A1A18))
    private val metal = 0xFFFFC14DL
    val key = Thing(Bit("M-46 0A15 15 0 1 0 -16 0A15 15 0 1 0 -46 0ZM-16 0H45M26 0V18M42 0V13", 0xFF6B4300, 13f), Bit("M-46 0A15 15 0 1 0 -16 0A15 15 0 1 0 -46 0ZM-16 0H45M26 0V18M42 0V13", metal, 8f))
    private val spoon = Thing(Bit("M-10 0H46", 0xFF8C98A0, 9f), Bit("M-48 0C-48 -20 -16 -18 -8 0C-16 14 -48 16 -48 0Z", 0xFFB4C0C7), Bit("M-42 -2C-40 -12 -22 -11 -17 -1C-24 6 -40 8 -42 -2Z", 0xFFE4ECEF))
    private val bat = Thing(Bit("M16 0H47", 0xFF33415C, 9f), Bit("M-48 -9Q-48 -13 -44 -13H8Q18 -12 20 -5V5Q18 12 8 13H-44Q-48 13 -48 9Z", 0xFFE8BE7A), Bit("M-40 6H4", 0xFFB9853E, 4f))
    private val tag = Thing(Bit("M-46 -20H16L44 0L16 20H-46Z", 0xFFE8505B), Bit("M20 0A6 6 0 1 0 32 0A6 6 0 1 0 20 0Z", 0xFFFFF4E6), Bit("M-36 -8H6M-36 7H-10", 0xFFFFF4E6, 6f))
    private val guitar = Thing(Bit("M6 0H42", 0xFF5B3115, 9f), Bit("M36 -8V8M45 -7V-1", 0xFF5B3115, 6f), Bit("M-48 0C-48 -26 -20 -26 -14 -14C-8 -20 12 -16 12 0C12 16 -8 20 -14 14C-20 26 -48 26 -48 0Z", 0xFFD9812E), Bit("M-20 0A8 8 0 1 0 -4 0A8 8 0 1 0 -20 0Z", 0xFF4A2410), Bit("M-38 -7V7", 0xFF4A2410, 5f))
    private val leaf = Thing(Bit("M-46 6L-28 2", 0xFF3E6B1F, 6f), Bit("M-34 2C-24 -34 16 -30 46 -4C18 26 -18 28 -34 2Z", 0xFF63A63A), Bit("M-28 2Q4 -4 36 -4M-8 -1L4 -16M4 -2L14 12", 0xFF2F6417, 4f))
    private val phone = Thing(Bit("M-40 -21H40Q46 -21 46 -15V15Q46 21 40 21H-40Q-46 21 -46 15V-15Q-46 -21 -40 -21Z", 0xFF27303B), Bit("M-34 -15H40V15H-34Z", 0xFF7FB3E6), Bit("M26 -8H32", 0xFF10151C, 8f))
    private val hammer = Thing(Bit("M-46 0H24", 0xFFB5733A, 10f), Bit("M22 -24H38V16H22Z", 0xFF6A7682), Bit("M24 -24Q26 -36 40 -40Q36 -30 38 -24Z", 0xFF6A7682))
    private val brush = Thing(Bit("M-46 0H8", 0xFFC93F4C, 8f), Bit("M6 -8H22V8H6Z", 0xFFB4C0C7), Bit("M22 -9Q42 -12 48 6Q34 12 22 9Z", 0xFF2E5AAC))
    private val bird = Thing(Bit("M30 -10L50 -4L31 1Z", 0xFFF2A32C), Bit("M-48 -8L-24 0Q-20 20 6 20Q34 18 34 -6Q32 -20 18 -20Q6 -20 2 -8Q-16 -10 -48 -8Z", 0xFF2F7FB8), Bit("M-20 2Q-6 -6 8 0Q2 14 -20 2Z", 0xFF174E77), Bit("M20 -9H20.5", 0xFFFFFFFF, 6f))
    private val bus = Thing(Bit("M-46 -20H34Q46 -18 46 -2V14H-46Z", 0xFFE0A21B), Bit("M-38 -13H-22V-1H-38ZM-16 -13H0V-1H-16ZM6 -13H22V-1H6ZM28 -12H34Q40 -10 40 -1H28Z", 0xFFCFE8F2), Bit("M-34 14A9 9 0 1 0 -16 14A9 9 0 1 0 -34 14ZM16 14A9 9 0 1 0 34 14A9 9 0 1 0 16 14Z", 0xFF2A2A30))
    fun of(t: Toy) = when (t) { Toy.KEY -> key; Toy.SPOON -> spoon; Toy.BAT -> bat; Toy.TAG -> tag; Toy.GUITAR -> guitar; Toy.LEAF -> leaf; Toy.PHONE -> phone; Toy.HAMMER -> hammer; Toy.BRUSH -> brush; Toy.BIRD -> bird; Toy.BUS -> bus }
}

// ------------------------------------------------------------------------------------------------ light, mirrors and threads

/** A mirror from [a] to [b]: silver, with short strokes on the side that cannot be seen into, [blind]. */
internal fun DrawScope.mirror(plot: Plot, a: P, b: P, blind: P, dark: Boolean = true, wide: Float = 1f, alpha: Float = 1f) { val s = plot.at(a); val e = plot.at(b); val l = (e - s).getDistance(); if (l < 1f) return; val d = (e - s) / l; val n = plot.at(a + blind) - s; val u = n / n.getDistance(); val w = 5.5.dp.toPx() * wide; val gap = 11.dp.toPx(); val c = if (dark) Hue.silver else Hue.glassDeep
    var k = gap / 2; while (k < l) { val p = s + d * k + u * w * 0.4f; drawLine(c.copy(alpha = 0.5f * alpha), p, p + u * 8.dp.toPx() - d * 5.dp.toPx(), 1.6.dp.toPx(), StrokeCap.Round); k += gap }
    drawLine(c.copy(alpha = alpha), s, e, w, StrokeCap.Round); drawLine(Color.White.copy(alpha = (if (dark) 1f else 0.7f) * alpha), s - u * w * 0.22f, e - u * w * 0.22f, w * 0.28f, StrokeCap.Round); plot.ink.line(s, e, w / 2) }
/** The same across the whole drawing. */
internal fun DrawScope.mirror(plot: Plot, g: Glass, blind: Int, dark: Boolean = true) { val far = plot.steps(size.maxDimension) + 12; val c = g.along(plot.bounds.mid); mirror(plot, g.on(c - far), g.on(c + far), g.n * blind.toDouble(), dark) }

/** A beam of light along [ps], as far as share [upTo] of its way. */
internal fun DrawScope.beam(plot: Plot, ps: List<P>, upTo: Double = 1.0, color: Color = Color(0xFFFFE7A3), ghost: Boolean = false) { var left = ps.zipWithNext().sumOf { (a, b) -> a far b } * upTo
    for ((a, b) in ps.zipWithNext()) { if (left <= 0) return; val l = a far b; val e = if (left >= l) b else a + (b - a) * (left / l); left -= l; val s = plot.at(a); val t = plot.at(e)
        if (ghost) drawLine(color.copy(alpha = 0.85f), s, t, 2.5.dp.toPx(), StrokeCap.Round, DASH.on(density)) else { drawLine(color.copy(alpha = 0.13f), s, t, 20.dp.toPx(), StrokeCap.Round); drawLine(color.copy(alpha = 0.30f), s, t, 9.dp.toPx(), StrokeCap.Round); drawLine(color, s, t, 3.dp.toPx(), StrokeCap.Round) }; plot.ink.line(s, t, 2.dp.toPx()) } }
/** Dashes, made once for each kind of screen. */
internal class Dashes(private val on: Float, private val off: Float) { private var d = 0f; private var e: PathEffect? = null; fun on(density: Float): PathEffect { if (d != density || e == null) { d = density; e = PathEffect.dashPathEffect(floatArrayOf(on * density, off * density)) }; return e!! } }
internal val DASH = Dashes(6f, 7f)

/** The thread from a thing to its twin, or to where someone thinks it is, with a bead where it meets the mirror. */
internal fun DrawScope.thread(plot: Plot, g: Glass, a: P, b: P, t: Tone, square: Boolean = false, color: Color = t.ink) { val x = crossing(g, a, b); side(plot, a, x ?: b, color.copy(alpha = 0.9f), 2.dp); if (x != null) { side(plot, x, b, color.copy(alpha = 0.9f), 2.dp, dash = true); if (square) corner(plot, a, x, x + g.run, t.good, fill = false, size = 13.dp); dot(plot, x, t.glow, 5.dp) } }
/** Where the straight way from [a] to [b] goes through the mirror; null when both are on one side. */
internal fun crossing(g: Glass, a: P, b: P): P? { val s = g.off(a); val e = g.off(b); return if (s * e >= 0) null else a + (b - a) * (s / (s - e)) }
/** The corner a thread makes with the mirror, 90 when it is square to it. */
internal fun lean(g: Glass, a: P, b: P): Double = atan2(abs(g.off(a) - g.off(b)), abs(g.along(b) - g.along(a))) * 180 / PI

/** A soft light round something: it breathes to say "take me", and stays while held. */
internal fun DrawScope.halo(at: Offset, r: Float, color: Color, more: Float = 0f) { drawCircle(color.copy(alpha = 0.10f + 0.12f * more), r * (1.15f + 0.25f * more), at); drawCircle(color.copy(alpha = 0.16f), r, at) }
/** A dashed ring: a place for something that is not there. */
internal fun DrawScope.ghostRing(at: Offset, r: Float, color: Color) = drawCircle(color, r, at, style = Stroke(2.dp.toPx(), pathEffect = DASH.on(density)))
/** Chalk: a rough bright mark across the mirror. */
internal fun DrawScope.chalk(plot: Plot, g: Glass, at: P, held: Boolean, breath: Float, color: Color = Color.White) { val c = plot.at(at); val n = (plot.at(at + g.n) - c).let { it / it.getDistance() }; val k = 15.dp.toPx(); halo(c, 16.dp.toPx(), color, if (held) 1f else breath); drawLine(color.copy(alpha = 0.5f), c - n * k, c + n * k, 7.dp.toPx(), StrokeCap.Round); drawLine(color, c - n * k, c + n * k, 3.5.dp.toPx(), StrokeCap.Round); drawCircle(color, 6.dp.toPx(), c); plot.ink.dot(c, 14.dp.toPx()) }

/** Draws as if the page had been lifted over the mirror: [t] = 0 lies as it was, 1 lies face down on the other side. */
internal inline fun DrawScope.folded(plot: Plot, g: Glass, t: Double, draw: DrawScope.() -> Unit) { val o = plot.at(g.at); val a = -g.run.dir.toFloat(); val k = cos(PI * t).toFloat().let { if (abs(it) < 0.02f) 0.02f else it }; withTransform({ rotate(a, o); scale(1f, k, o); rotate(-a, o) }) { draw() } }

/** Half the plane, on the side [way] of a mirror, as an area to paint or to clip to. */
internal fun half(plot: Plot, g: Glass, way: Int, far: Double): Path { val c = g.on(g.along(plot.bounds.mid)); val u = g.run.unit * far; val n = g.n * (way * far); return Path().apply { listOf(c - u, c + u, c + u + n, c - u + n).map(plot::at).forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() } }

/** A floor of broken tiles, set in cement, as in many old houses. It has no lines to count along. Made once for each view. */
internal class Chips(plot: Plot, size: Size, density: Float, colours: List<Color>, seed: Int = 3, private val each: Int = 95) { private val paths = colours.map { it to Path() }
    init { val r = Random(seed); val d = size.maxDimension * 0.75f; val c = plot.at(plot.bounds.mid); for ((_, p) in paths) repeat(each) { val x = c.x - d + r.nextFloat() * 2 * d; val y = c.y - d + r.nextFloat() * 2 * d; val k = (3 + 6 * r.nextFloat()) * density; val a = r.nextFloat() * 6.28f; for (i in 0..3) { val b = a + i * 1.57f + r.nextFloat() * 0.7f; val l = k * (0.6f + 0.5f * r.nextFloat()); val o = Offset(x + cos(b) * l, y + sin(b) * l); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; p.close() } }
    fun draw(s: DrawScope, alpha: Float = 1f) { for ((c, p) in paths) s.drawPath(p, c, alpha) } }
