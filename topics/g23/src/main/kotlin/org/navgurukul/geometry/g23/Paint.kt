package org.navgurukul.geometry.g23

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Ink
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// The look. A swept doorstep before dawn: wet dark earth, white rice flour, one oil lamp at (0, 0). Across is always a plain orange rod, up a striped blue one.

/** The colours of one place. [dayTop] and [dayLow]: what the ground turns into when the sun is up. */
internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color, val across: Color, val up: Color, val line: Color, val dark: Boolean, val dayTop: Color = top, val dayLow: Color = low) {
    val soft = ink.copy(alpha = 0.84f); val good = if (dark) Color(0xFFA6E27A) else Color(0xFF2F7A1E); val miss = if (dark) Color(0xFFFF9A86) else Color(0xFFB3301C)
    private val night = Brush.verticalGradient(listOf(top, low)); private val day = Brush.verticalGradient(listOf(dayTop, dayLow))
    fun ground(light: Float) = if (light <= 0f) night else if (light >= 1f) day else Brush.verticalGradient(listOf(lerp(top, dayTop, light), lerp(low, dayLow, light)))
    /** The plain colour behind the middle of the scene, for laying under a word. */
    fun paper(light: Float = 0f) = lerp(lerp(top, low, 0.5f), lerp(dayTop, dayLow, 0.5f), light)
}
internal object Hue {
    private val flour = Color(0xFFFFF8EA); private val earth = Color(0xFF2B1A1F)
    /** The doorstep an hour before dawn. */ val dawn = Tone(Color(0xFF1D1A2C), Color(0xFF3D2730), Color(0xFFFBF1E2), Color(0xFFFFC46B), flour, earth, Color(0xFFFF9838), Color(0xFF62A8FF), flour, true, Color(0xFF8A4430), Color(0xFF6E3426))
    /** The same step with only the lamp. */ val dark = Tone(Color(0xFF0B0D18), Color(0xFF191626), Color(0xFFF1ECE4), Color(0xFFFFC46B), flour, earth, Color(0xFFFF9838), Color(0xFF62A8FF), flour, true, Color(0xFF8A4430), Color(0xFF6E3426))
    /** First light: the sky shines pink on a washed floor. */ val blush = Tone(Color(0xFFFBE3D8), Color(0xFFEDB9AA), Color(0xFF3B1524), Color(0xFFA3123F), Color(0xFF8C1D40), Color.White, Color(0xFFC75000), Color(0xFF1F5FBF), Color(0xFF8C1D40), false)
    /** Noon on a lime-washed yard, with lines of red earth. */ val noon = Tone(Color(0xFFF8F4EA), Color(0xFFE5DCC8), Color(0xFF2E2016), Color(0xFFA2341A), Color(0xFFA2341A), Color.White, Color(0xFFC75000), Color(0xFF1F5FBF), Color(0xFFA2341A), false)
    /** A table with an open notebook. */ val desk = Tone(Color(0xFF5B7C74), Color(0xFF46645E), Color(0xFFF7FBF4), Color(0xFFFFE08A), Color(0xFFFDF8E8), Color(0xFF1D2B4F), Color(0xFFC75000), Color(0xFF1F5FBF), Color(0xFF26408B), true)
    /** The page itself, written in blue ink. */ val page = Tone(Color(0xFFFFFBEE), Color(0xFFF8F0DA), Color(0xFF1D2B4F), Color(0xFFA3123F), Color(0xFF26408B), Color.White, Color(0xFFC75000), Color(0xFF1F5FBF), Color(0xFF26408B), false)
    /** A school slate. */ val slate = Tone(Color(0xFF35434A), Color(0xFF273238), Color(0xFFF2F5F0), Color(0xFFFFE27A), Color(0xFFFFE27A), Color(0xFF2B2A12), Color(0xFFFFA857), Color(0xFF86C1FF), Color(0xFFF2F5F0), true)
    /** An orchard from above. */ val orchard = Tone(Color(0xFFEFF5D3), Color(0xFFCFDF9F), Color(0xFF25310F), Color(0xFF9A3412), Color(0xFF2F5A1C), Color.White, Color(0xFFC04A00), Color(0xFF1F5FBF), Color(0xFF7A2E10), false)
    /** Levelled sand on a building site. */ val site = Tone(Color(0xFFF7E8C9), Color(0xFFE6CC97), Color(0xFF33240E), Color(0xFF9C2F12), Color(0xFF23405E), Color.White, Color(0xFFC04A00), Color(0xFF1F5FBF), Color(0xFF23405E), false)
    /** The street of the game, before the sun. */ val street = Tone(Color(0xFF221A40), Color(0xFF3A2748), Color(0xFFFBF1E2), Color(0xFFFFC46B), flour, earth, Color(0xFFFF9838), Color(0xFF62A8FF), flour, true, Color(0xFF8E4631), Color(0xFF733827))
    /** The phone task: a cool plain page. */ val glass = Tone(Color(0xFFE9EEF6), Color(0xFFCBD6E6), Color(0xFF17243A), Color(0xFF9A2A6A), Color(0xFF22375C), Color.White, Color(0xFFC04A00), Color(0xFF1F5FBF), Color(0xFF22375C), false)
    /** The chess table. */ val chess = Tone(Color(0xFF2F4A3C), Color(0xFF1F3329), Color(0xFFF6F3E6), Color(0xFFFFD27A), Color(0xFFF6E7C1), Color(0xFF2A2010), Color(0xFFFFA04A), Color(0xFF7CB8FF), Color(0xFFFFD27A), true)
    val kumkum = Color(0xFFE5484D); val turmeric = Color(0xFFF7B733); val brass = Color(0xFFD9A441)
    fun of(g: Ground) = when (g) { Ground.FLOOR -> dawn; Ground.TREES -> orchard; Ground.SITE -> site }
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g23")
/** What is on the scene now, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)

// ------------------------------------------------------------------------------------------------ the frame

/** Words above, the ground from side to side in the middle, buttons within reach below. Words and buttons keep their room, so the ground never jumps. */
@Composable
internal fun Yard(t: Tone, say: String, under: String = "", light: Float = 0f, low: Int = 118, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(t.ground(light)).drawBehind { if (light > 0f) drawRect(Brush.radialGradient(listOf(Color(0xFFFFD08A).copy(alpha = 0.42f * light), Color.Transparent), Offset(size.width * 1.02f, size.height * 0.3f), size.height * 0.4f)) }) { val dens = LocalDensity.current; val font = dens.fontScale; val tall = LocalConfiguration.current.screenHeightDp > 660
    var room by remember { mutableIntStateOf(0) }; val least = max((if (font > 1.15f && tall) 96 else 76) * font, with(dens) { room.toDp().value }).coerceAtMost(170f)
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).onSizeChanged { room = max(room, it.height) }.heightIn(min = least.dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Say(tied(say), style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow); if (under.isNotEmpty()) Say(tied(under), style = sans(16.sp, t.soft), glow = t.glow) }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp).heightIn(min = low.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }

/** An address, a sum or a number with its unit stays on one line. */
private val ONE_PIECE = Regex("""\(−?[\d½]+, −?[\d½]+\)|[\d½]+ (?:across|back|up|down|m|cm)\b|√\d+ ≈ [\d.]+|−?[\d½]+ (?:[+−×÷=] (?:−?[\d½]+|\(−[\d½]+\)) ?)+""")
internal fun tied(s: String) = ONE_PIECE.replace(s) { m -> val v = m.value.trimEnd(); v.replace(' ', '\u00A0') + m.value.drop(v.length) }

@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 54.dp), color = if (on) t.key else t.ink.copy(alpha = 0.13f), shape = RoundedCornerShape(17.dp), border = null, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 24.dp, vertical = 10.dp), display(21.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.62f))) }
/** Something to pick or say: an outline of flour on dark ground, a white slip on light ground. */
@Composable internal fun Card(t: Tone, text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Int = 18, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 50.dp), color = if (picked) Hue.turmeric else if (t.dark) Color(0x24FFFFFF) else Color.White.copy(alpha = if (on) 0.92f else 0.5f), shape = RoundedCornerShape(14.dp),
    border = if (picked) Color.White else t.ink.copy(alpha = if (on) 0.5f else 0.2f), borderWidth = 1.5.dp, enabled = on) { Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), sans(size.sp, if (picked) Color(0xFF2B1A1F) else t.ink.copy(alpha = if (on) 1f else 0.55f), FontWeight.SemiBold, TextAlign.Center)) }
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(7.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }

private val WAYS = listOf("left" to S(-1, 0), "down" to S(0, -1), "up" to S(0, 1), "right" to S(1, 0))
/** Four arrows, for whoever would rather not drag. */
@Composable internal fun Arrows(t: Tone, what: String, on: Boolean = true, only: String = "left down up right", onStep: (S) -> Unit) = Line(10) { for ((w, s) in WAYS) if (w in only) Press({ onStep(s) }, Modifier.size(48.dp).semantics { contentDescription = "$what $w" }, color = if (t.dark) Color(0x24FFFFFF) else Color.White.copy(alpha = 0.92f), shape = CircleShape, border = t.ink.copy(alpha = if (on) 0.45f else 0.15f), borderWidth = 1.5.dp, enabled = on) {
    Canvas(Modifier.size(22.dp)) { val r = 8.dp.toPx(); val d = Offset(s.x.toFloat(), -s.y.toFloat()); val e = center + d * r; val m = Offset(-d.y, d.x); val pen = 2.6.dp.toPx(); val c = t.ink.copy(alpha = if (on) 1f else 0.4f); drawLine(c, center - d * r, e, pen, StrokeCap.Round); drawLine(c, e, e - d * (r * 0.75f) + m * (r * 0.7f), pen, StrokeCap.Round); drawLine(c, e, e - d * (r * 0.75f) - m * (r * 0.7f), pen, StrokeCap.Round) } } }

// ------------------------------------------------------------------------------------------------ the plate: across, up

/** Slanting strokes, the mark of "up": colour is never the only sign. */
private fun DrawScope.stripes(at: Offset, s: Size, color: Color, alpha: Float = 0.34f) = clipRect(at.x, at.y, at.x + s.width, at.y + s.height) { var x = at.x - s.height; val g = 9.dp.toPx(); while (x < at.x + s.width) { drawLine(color.copy(alpha = alpha), Offset(x, at.y + s.height), Offset(x + s.height, at.y), 3.dp.toPx()); x += g } }
private val slotAcross = Color(0xFFD96A00); private val slotUp = Color(0xFF2563C7)
private fun DrawScope.slot(at: Offset, s: Size, up: Boolean, on: Boolean) { val r = CornerRadius(11.dp.toPx()); val c = if (up) slotUp else slotAcross; drawRoundRect(c, at, s, r); if (up) stripes(at, s, Color.White, 0.18f); if (on) drawRoundRect(Color.White, at, s, r, Stroke(3.dp.toPx())) }

/** The step as two numbers. While [k] goes from 0 to 1, [from] becomes [to] by a quarter turn: each number crosses over, and one of them turns its sign. */
@Composable internal fun Plate(t: Tone, from: S, to: S = from, k: Float = 0f, modifier: Modifier = Modifier) { val set = org.navgurukul.geometry.kit.geo.rememberGeo(); val said = if (k > 0.5f) to else from
    Canvas(modifier.size(196.dp, 54.dp).semantics { contentDescription = "Step $said" }) { val s = Size(66.dp.toPx(), 46.dp.toPx()); val y = (size.height - s.height) / 2; val l = Offset(20.dp.toPx(), y); val r = Offset(size.width - 20.dp.toPx() - s.width, y); val st = display(30.sp, t.ink); geo(set, "(", Offset(8.dp.toPx(), size.height / 2), st); geo(set, ")", Offset(size.width - 8.dp.toPx(), size.height / 2), st); geo(set, ",", Offset(size.width / 2, size.height / 2 + 10.dp.toPx()), st)
        slot(l, s, false, false); slot(r, s, true, false); val cl = l + Offset(s.width / 2, s.height / 2); val cr = r + Offset(s.width / 2, s.height / 2); val num = display(27.sp, Color.White)
        if (k <= 0f || from == to) { geo(set, n(said.x), cl, num); geo(set, n(said.y), cr, num) } else { val lift = sin(k * PI).toFloat() * 13.dp.toPx(); val e = k * k * (3 - 2 * k); val a = cl + (cr - cl) * e - Offset(0f, lift); val b = cr + (cl - cr) * e + Offset(0f, lift); val big = display((27 + 4 * sin(k * PI)).toFloat().sp, Color.White)
            geo(set, n(if (k > 0.5f) to.y else from.x), a, big); geo(set, n(if (k > 0.5f) to.x else from.y), b, big) } } }

/** Boxes to fill for one address or step: orange for across, striped blue for up. Tap a box, then the keys. */
@Composable internal fun Boxes(t: Tone, typed: List<String>, at: Int, names: List<String> = listOf("Across", "Up"), onPick: (Int) -> Unit) { val set = org.navgurukul.geometry.kit.geo.rememberGeo(); val open = display(27.sp, t.ink)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Geo("(", style = open)
        typed.forEachIndexed { i, v -> Press({ onPick(i) }, Modifier.size(62.dp, 50.dp).semantics { contentDescription = "${names[i]}: ${v.ifEmpty { "empty" }}" }, color = Color.Transparent, shape = RoundedCornerShape(11.dp), border = null) { Canvas(Modifier.fillMaxSize()) { slot(Offset.Zero, size, i % 2 == 1, i == at); geo(set, v.ifEmpty { "?" }, center, display(if (v.length > 3) 21.sp else 25.sp, Color.White.copy(alpha = if (v.isEmpty()) 0.7f else 1f))) } }
            if (i == 0) Geo(",", style = open) }; Geo(")", style = open) } }
/** A dark line for one number. */
@Composable internal fun Blank(t: Tone, typed: String, unit: String = "") = Box(Modifier.heightIn(min = 52.dp).widthIn(min = 116.dp).background(if (t.dark) Color(0x2EFFFFFF) else Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 8.dp).semantics { contentDescription = if (typed.isEmpty()) "Nothing written yet" else "You wrote $typed" }, Alignment.Center) { Geo(typed.ifEmpty { "?" } + if (unit.isEmpty()) "" else " $unit", style = display(25.sp, if (typed.isEmpty()) t.soft else t.ink)) }
internal val WHOLE_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "− del"); internal val HALF_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "− ½ del"); internal val ROOT_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "√ . del"); internal val PART_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "− / . del")
/** Reads a whole or half number as its double: "−2½" is −5. Null when it is no such number. */
internal fun twiceOf(typed: String): Int? = org.navgurukul.geometry.core.geo.Exact.parse(typed)?.rational?.let { r -> if (2 % r.d == 0L && abs(r.n) < 1000) (r.n * 2 / r.d).toInt() else null }
internal fun wholeOf(typed: String): Int? = twiceOf(typed)?.takeIf { it % 2 == 0 }?.div(2)
@Composable internal fun Keys(value: String, keys: List<String>, max: Int = 4, onValue: (String) -> Unit) = MathKeys(value, { v -> if (v.count { it == '½' } < 2 && v.drop(1).none { it == '−' }) onValue(v) }, keys = keys, max = max)

// ------------------------------------------------------------------------------------------------ time

/** A number that glides to where it is sent. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) { var v by mutableDoubleStateOf(from); private set; val f get() = v.toFloat(); var busy by mutableStateOf(false); private set; private var job: Job? = null
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 700, even: Boolean = false, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * if (even) k else k * k * (3 - 2 * k) }; v = to; busy = false; then() } } }
@Composable internal fun rememberEase(from: Double = 0.0, vararg keys: Any?): Ease { val s = rememberCoroutineScope(); val still = LocalStill.current; return remember(*keys) { Ease(from, still, s) } }

// ------------------------------------------------------------------------------------------------ the ground

/** The floor with [reach] steps to each side of [mid], one scale both ways. */
@Composable internal fun rememberFloor(area: Size, reach: Double = 5.4, mid: P = P.O, high: Double = reach) = remember(area, reach, mid, high) { Plot(Rect(Offset.Zero, area), Span(mid - P(reach, high), mid + P(reach, high))) }
/** The same, but whenever the place to look at changes the view glides there. */
@Composable internal fun rememberPan(area: Size, reach: Double, mid: P, high: Double = reach): Plot { val want = Triple(mid, reach, high); val k = rememberEase(1.0); val from = remember { arrayOf(want, want) }; if (from[1] != want) { val v = k.v; val (a, b) = from; from[0] = Triple(a.first + (b.first - a.first) * v, a.second + (b.second - a.second) * v, a.third + (b.third - a.third) * v); from[1] = want; k.set(0.0) }
    LaunchedEffect(want) { if (k.v < 1.0) k.go(1.0, 650) }; val v = k.v; val (a, b) = from; return rememberFloor(area, a.second + (b.second - a.second) * v, a.first + (b.first - a.first) * v, a.third + (b.third - a.third) * v) }
/** The nearest dot that lies wholly inside: an arrow or a finger never carries anything off the floor. */
internal fun Span.hold(s: S) = S(s.x.coerceIn(ceil(lo.x - 1e-6).toInt(), floor(hi.x + 1e-6).toInt()), s.y.coerceIn(ceil(lo.y - 1e-6).toInt(), floor(hi.y + 1e-6).toInt()))
internal fun Plot.near(o: Offset): S = seen().hold(back(o).let { S(it.x.roundToInt(), it.y.roundToInt()) })
/** The side of the line with step [s] that its elbow, across and then up, leaves free. */
internal fun free(s: P) = if (s.x * s.y > 0) s.dir + 90 else s.dir - 90
/** The words of a step stand beside the middle of its line. At its end they would look like the address of that dot. */
internal fun stepBy(s: S, from: P, t: Tone, color: Color = t.ink, toward: Double = free(s.p), key: String = "step $s") = near("$s", from + s.p / 2.0, toward, color, 16f, key = key)

private val WHITE = Color(0xFFFFF8EA)
/** Marks of the broom, made once for each size. */
private class Swept(size: Size, d: Float) { val path = Path(); init { val r = Random(7); repeat(26) { val c = Offset(r.nextFloat() * size.width, size.height * (r.nextFloat() * 1.3f)); val q = (70 + 90 * r.nextFloat()) * d; for (i in 0..5) { val k = q + i * 5 * d; path.arcTo(Rect(c - Offset(k, k), Size(2 * k, 2 * k)), 215f + 20 * r.nextFloat(), 60f + 24 * r.nextFloat(), true) } } } }

/**
 * The scene: ground, dots, the lamp at (0, 0), and then [draw]. The lamp burns on a layer of its own, so its light can move without drawing all else again.
 * [dots] is how clearly the dots show. [axes]: the row and the column of the lamp, with numbers, to count along.
 */
@Composable internal fun BoxScope.Floor(t: Tone, plot: Plot, says: String, seen: Seen, light: Float = 0f, dots: Float = 1f, ground: Ground = Ground.FLOOR, lamp: Boolean = true, axes: Boolean = false, hands: Modifier = Modifier, draw: DrawScope.(Plot) -> Unit) { val d = LocalDensity.current.density; val still = LocalStill.current; val awake = rememberAwake()
    val swept = remember(plot.rect) { Swept(plot.rect.size, d) }; val set = org.navgurukul.geometry.kit.geo.rememberGeo(); val spots = remember(plot) { plot.seen().let { s -> (ceil(s.lo.x).toInt()..floor(s.hi.x).toInt()).flatMap { x -> (ceil(s.lo.y).toInt()..floor(s.hi.y).toInt()).map { plot.at(P(x, it)) } } } }
    if (lamp && ground == Ground.FLOOR && t.dark) { val time = rememberFrames(on = !still && light < 1f, awake = awake); val c = plot.at(P.O); val r = 150 * d; val halo = remember(c, r, light) { Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.34f * (1 - light)), Color(0xFFFF8A3C).copy(alpha = 0.12f * (1 - light)), Color.Transparent), c, r) }
        Canvas(Modifier.fillMaxSize()) { val k = 1f + 0.035f * sin(time.value * 7.3f) + 0.03f * sin(time.value * 11.9f + 1); withTransform({ scale(k, k, c) }) { drawCircle(halo, r, c) } } }
    Canvas(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { contentDescription = says; this[Shown] = seen }.then(hands)) {
        if (ground == Ground.FLOOR && t.dark) drawPath(swept.path, Color.White.copy(alpha = 0.022f + 0.03f * light), style = Stroke(1.4.dp.toPx()))
        val p = Plot(plot.rect, plot.bounds); if (axes) axes(p, t, set)
        if (dots > 0f) when (ground) { Ground.FLOOR -> { val c = if (t.dark) WHITE else t.ink; drawPoints(spots, PointMode.Points, c.copy(alpha = 0.13f * dots), 11.dp.toPx(), StrokeCap.Round); drawPoints(spots, PointMode.Points, c.copy(alpha = (if (t.dark) 0.72f else 0.55f) * dots), 5.dp.toPx(), StrokeCap.Round) }
            Ground.TREES -> { drawPoints(spots, PointMode.Points, Color(0x3325310F), 17.dp.toPx(), StrokeCap.Round); drawPoints(spots, PointMode.Points, Color(0xFF6E9A3C), 13.dp.toPx(), StrokeCap.Round); drawPoints(spots, PointMode.Points, Color(0xFFA9C964), 5.dp.toPx(), StrokeCap.Round) }
            Ground.SITE -> { drawPoints(spots, PointMode.Points, Color(0x4033240E), 9.dp.toPx(), StrokeCap.Square); drawPoints(spots, PointMode.Points, Color(0xFF8A5A2B), 6.dp.toPx(), StrokeCap.Square) } }
        if (lamp) lamp(p, light, ground); draw(p) } }

/** The row and the column of the lamp, with every second number. Words may lie on them if they must. */
private fun DrawScope.axes(plot: Plot, t: Tone, set: GeoSetter) { val o = plot.at(P.O); val s = plot.seen(); val c = t.ink.copy(alpha = 0.26f); drawLine(c, Offset(0f, o.y), Offset(size.width, o.y), 1.5.dp.toPx()); drawLine(c, Offset(o.x, 0f), Offset(o.x, size.height), 1.5.dp.toPx()); val st = sans(13.sp, t.ink.copy(alpha = 0.8f), FontWeight.SemiBold)
    for (i in ceil(s.lo.x).toInt()..floor(s.hi.x).toInt()) if (i != 0 && i % 2 == 0) { val at = plot.at(P(i, 0)) + Offset(0f, 13.dp.toPx()); if (at.x > 10.dp.toPx() && at.x < size.width - 10.dp.toPx()) { geo(set, n(i), at, st); plot.ink.dot(at, 9.dp.toPx()) } }
    for (i in ceil(s.lo.y).toInt()..floor(s.hi.y).toInt()) if (i != 0 && i % 2 == 0) { val at = plot.at(P(0, i)) - Offset(14.dp.toPx(), 0f); if (at.y > 10.dp.toPx() && at.y < size.height - 10.dp.toPx()) { geo(set, n(i), at, st); plot.ink.dot(at, 9.dp.toPx()) } } }

/** One path for every flame and one for every petal, filled anew each time: nothing is made while drawing. */
private val FLAME = Path(); private val PETAL = Path()
/** A small brass lamp seen from above, its flame leaning a little. Everything is counted from here. */
internal fun DrawScope.lamp(plot: Plot, light: Float = 0f, ground: Ground = Ground.FLOOR) { val c = plot.at(P.O); val r = 9.5.dp.toPx(); plot.ink.dot(c, r + 2.dp.toPx())
    if (ground == Ground.TREES) { drawCircle(Color(0xFF6B7D86), r, c); drawCircle(Color(0xFFBFD3DA), r * 0.72f, c); drawCircle(Color(0xFF3E4F58), r * 0.42f, c); return }
    if (ground == Ground.SITE) { drawCircle(Color(0xFF23405E), r, c); drawCircle(Color(0xFFF7E8C9), r * 0.62f, c); drawCircle(Color(0xFFB3301C), r * 0.32f, c); return }
    drawCircle(Color(0x55000000), r * 1.12f, c + Offset(1.5.dp.toPx(), 2.dp.toPx())); drawCircle(Color(0xFF9A6A1E), r, c); drawCircle(Hue.brass, r * 0.86f, c); drawCircle(Color(0xFF4A2B12), r * 0.56f, c); val a = 1 - 0.6f * light
    drawPath(FLAME.apply { rewind(); moveTo(c.x - r * 0.42f, c.y + r * 0.2f); cubicTo(c.x - r * 0.5f, c.y - r * 0.5f, c.x + r * 0.1f, c.y - r * 0.7f, c.x + r * 0.12f, c.y - r * 1.35f); cubicTo(c.x + r * 0.55f, c.y - r * 0.7f, c.x + r * 0.62f, c.y + r * 0.1f, c.x, c.y + r * 0.42f); close() }, Color(0xFFFFA62B).copy(alpha = a)); drawCircle(Color(0xFFFFF3C4).copy(alpha = a), r * 0.24f, c + Offset(0f, r * 0.02f)) }

// ------------------------------------------------------------------------------------------------ flour, rods, marks

private fun hash(i: Int) = ((i * 1103515245 + 12345) ushr 8 and 0xFFFF) / 65535f
/** A line of flour: thick in the middle, with grains lying beside it. */
internal fun DrawScope.flour(plot: Plot, a: P, b: P, color: Color = WHITE, upTo: Float = 1f, wide: Dp = 5.dp, alpha: Float = 1f, grains: Boolean = true) { if (upTo <= 0f) return; val s = plot.at(a); val e = s + (plot.at(b) - s) * upTo; val w = wide.toPx(); val l = (e - s).getDistance(); if (l < 0.5f) return
    drawLine(color.copy(alpha = 0.22f * alpha), s, e, w * 1.9f, StrokeCap.Round); drawLine(color.copy(alpha = alpha), s, e, w, StrokeCap.Round); plot.ink.line(s, e, w / 2); if (!grains) return
    val d = (e - s) / l; val m = Offset(-d.y, d.x); val g = 4.2.dp.toPx(); for (i in 0 until (l / g).toInt()) { val h = hash(i); val side = if (i % 2 == 0) 1f else -1f; drawCircle(color.copy(alpha = 0.75f * alpha), (0.5f + 0.7f * hash(i + 99)).dp.toPx(), s + d * ((i + h) * g) + m * (side * (w * 0.55f + h * 3.dp.toPx()))) } }
private class Dashes(private val on: Float, private val off: Float) { private var d = 0f; private var e: PathEffect? = null; fun on(density: Float): PathEffect { if (d != density || e == null) { d = density; e = PathEffect.dashPathEffect(floatArrayOf(on * density, off * density)) }; return e!! } }
private val DASH = Dashes(6f, 7f)
/** A line that is only thought of. */
internal fun DrawScope.thread(plot: Plot, a: P, b: P, color: Color, wide: Dp = 2.dp, dash: Boolean = true) { val s = plot.at(a); val e = plot.at(b); if ((e - s).getDistance() < 1f) return; drawLine(color, s, e, wide.toPx(), StrokeCap.Round, if (dash) DASH.on(density) else null); plot.ink.line(s, e, wide.toPx() / 2) }

/** One rod from [a] to [b]: plain orange for across, striped blue for up, with a notch at every whole step. */
internal fun DrawScope.rod(plot: Plot, a: P, b: P, up: Boolean, t: Tone, alpha: Float = 1f, wide: Dp = 8.dp, every: Double = 1.0) { val s = plot.at(a); val e = plot.at(b); val l = (e - s).getDistance(); if (l < 1f) return; val w = wide.toPx(); val c = if (up) t.up else t.across; val deg = (atan2(e.y - s.y, e.x - s.x) * 180 / PI).toFloat(); plot.ink.line(s, e, w / 2)
    withTransform({ translate(s.x, s.y); rotate(deg, Offset.Zero) }) { drawRoundRect(Color.Black.copy(alpha = 0.22f * alpha), Offset(0f, -w / 2 + 2.dp.toPx()), Size(l, w), CornerRadius(w / 2)); drawRoundRect(c.copy(alpha = alpha), Offset(0f, -w / 2), Size(l, w), CornerRadius(w / 2)); if (up) stripes(Offset(w * 0.3f, -w / 2), Size(max(0f, l - w * 0.6f), w), Color.White, 0.75f * alpha) else drawLine(Color.White.copy(alpha = 0.45f * alpha), Offset(w * 0.6f, -w * 0.2f), Offset(l - w * 0.6f, -w * 0.2f), w * 0.16f, StrokeCap.Round)
        val u = plot.px(every); var k = u; while (k < l - 0.3f * u) { drawLine(Color(0xFF1B1016).copy(alpha = 0.7f * alpha), Offset(k, -w * 0.62f), Offset(k, w * 0.62f), 1.8.dp.toPx()); k += u } } }
/** The elbow: across, then up, from [a]; turned as one stiff piece by [deg] about [about]. Once it rests after a quarter turn, the rod that now runs across is the orange one. */
internal fun DrawScope.elbow(plot: Plot, a: P, s: P, t: Tone, deg: Double = 0.0, about: P = a, alpha: Float = 1f, wide: Dp = 8.dp) { fun q(p: P) = if (deg == 0.0) p else org.navgurukul.geometry.core.geo.spin(p, about, deg)
    val o = q(a); val c = q(a + P(s.x, 0.0)); val e = q(a + s)
    val over = abs(abs(deg) - 90) < 0.5; rod(plot, o, c, over, t, alpha, wide); rod(plot, c, e, !over, t, alpha, wide); if (abs(s.x) > 1e-3 && abs(s.y) > 1e-3) { drawCircle(Color(0xFF1B1016).copy(alpha = alpha), wide.toPx() * 0.62f, plot.at(c)); drawCircle(Hue.brass.copy(alpha = alpha), wide.toPx() * 0.4f, plot.at(c)) } }
/** A round grip that says "pull me". */
internal fun DrawScope.cap(plot: Plot, p: P, t: Tone, held: Boolean = false, round: Boolean = false) { val c = plot.at(p); val r = 12.dp.toPx(); drawCircle(t.glow.copy(alpha = if (held) 0.38f else 0.22f), r * if (held) 1.9f else 1.6f, c); drawCircle(if (t.dark) WHITE else Color.White, r, c); drawCircle(if (t.dark) Color(0xFFC2541C) else t.key, r * 0.74f, c); plot.ink.dot(c, r)
    if (round) { val w = 2.2.dp.toPx(); val k = r * 0.36f; drawArc(Color.White, -40f, 250f, false, c - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(w, cap = StrokeCap.Round)); val e = c + Offset(cos(-0.7f) * k, sin(-0.7f) * k); drawLine(Color.White, e, e + Offset(-k * 0.95f, -k * 0.1f), w, StrokeCap.Round); drawLine(Color.White, e, e + Offset(k * 0.1f, -k * 0.95f), w, StrokeCap.Round) } }
/** A red flower put down to say "here". */
internal fun DrawScope.flower(plot: Plot, p: P, live: Boolean = true, color: Color = Hue.kumkum, small: Boolean = false) { val c = plot.at(p); val r = (if (small) 6 else 9).dp.toPx(); if (live) drawCircle(color.copy(alpha = 0.22f), r * 2.1f, c); for (i in 0..4) { val a = i * 2 * PI / 5 - PI / 2; drawCircle(color, r * 0.56f, c + Offset((cos(a) * r * 0.62f).toFloat(), (sin(a) * r * 0.62f).toFloat())) }; drawCircle(Hue.turmeric, r * 0.36f, c); plot.ink.dot(c, r * 1.1f) }
/** A place that is wanted. */
internal fun DrawScope.ring(plot: Plot, p: P, color: Color, r: Dp = 12.dp, dash: Boolean = true) { drawCircle(color, r.toPx(), plot.at(p), style = Stroke(2.4.dp.toPx(), pathEffect = if (dash) DASH.on(density) else null)); plot.ink.dot(plot.at(p), r.toPx()) }
/** Whole squares, [k] by [k], standing on a rod, filled up to [t]. They lie to the right of the way from [a] to [b]. */
internal fun DrawScope.tiles(plot: Plot, a: P, b: P, color: Color, t: Float, striped: Boolean = false) { val k = (a far b).roundToInt(); if (k == 0 || t <= 0f) return; val u = (b - a) / k.toDouble(); val v = -u.left; val total = k * k; val g = 1.4.dp.toPx()
    for (i in 0 until total) { val f = (t * total - i).coerceIn(0f, 1f); if (f <= 0f) break; val o = a + u * (i % k).toDouble() + v * (i / k).toDouble(); val c = listOf(o, o + u, o + u + v, o + v).map(plot::at); val l = c.minOf { it.x } + g; val h = c.minOf { it.y } + g; val s = Size(c.maxOf { it.x } - l - g, c.maxOf { it.y } - h - g); drawRoundRect(color.copy(alpha = 0.62f * f), Offset(l, h), s, CornerRadius(2.dp.toPx())); if (striped) stripes(Offset(l, h), s, Color.White, 0.3f * f) } }

/** A kolam grown round the figure [ps]: petals on every side, loops at the corners, a flower in the middle. All of it follows the true corners. [t] runs from 0 to 1. */
internal fun DrawScope.kolam(plot: Plot, ps: List<P>, t: Float, color: Color = WHITE, rich: Boolean = true, wide: Dp = 2.6.dp, most: Dp = 34.dp) { if (t <= 0f || ps.size < 3) return; val c = centroid(ps); val m = plot.at(c); val anti = org.navgurukul.geometry.core.geo.signedArea(ps) > 0; val w = wide.toPx(); val pen = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round); fun part(from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)
    val near = ps.indices.minOf { org.navgurukul.geometry.core.geo.gap(c, ps[it], ps[(it + 1) % ps.size]) }
    val i1 = part(0f, 0.35f); if (i1 > 0) for (i in ps.indices) flour(plot, c + (ps[i] - c) * 0.78, c + (ps[(i + 1) % ps.size] - c) * 0.78, color, i1, wide * 1.15f, 0.85f, grains = false)
    fun petal(from: Offset, dir: Offset, long: Float, fat: Float, k: Float) { if (k <= 0) return; val u = dir * (long * k); val v = Offset(-dir.y, dir.x) * (fat * k); drawPath(PETAL.apply { rewind(); moveTo(from.x, from.y); cubicTo(from.x + u.x * 0.3f + v.x, from.y + u.y * 0.3f + v.y, from.x + u.x * 0.8f + v.x * 0.8f, from.y + u.y * 0.8f + v.y * 0.8f, from.x + u.x, from.y + u.y); cubicTo(from.x + u.x * 0.8f - v.x * 0.8f, from.y + u.y * 0.8f - v.y * 0.8f, from.x + u.x * 0.3f - v.x, from.y + u.y * 0.3f - v.y, from.x, from.y) }, color, style = pen) }
    fun turned(o: Offset, deg: Float): Offset { val a = deg * PI.toFloat() / 180; return Offset(o.x * cos(a) - o.y * sin(a), o.x * sin(a) + o.y * cos(a)) }
    val step = plot.px(near * 0.42).coerceIn(minOf(9.dp, most).toPx(), most.toPx())
    for (i in ps.indices) { val a = ps[i]; val b = ps[(i + 1) % ps.size]; val out = (if (anti) (b - a).left * -1.0 else (b - a).left).unit; val dir = (plot.at(a + out) - plot.at(a)).let { it / it.getDistance() }; val from = plot.at((a + b) / 2.0) + dir * (w * 1.6f); val k = part(0.25f + 0.06f * i, 0.6f + 0.06f * i); for (d in listOf(0f, -38f, 38f)) petal(from, turned(dir, d), step * if (d == 0f) 1f else 0.82f, step * 0.34f, k)
        val u = (plot.at(a) - m).let { it / it.getDistance().coerceAtLeast(1f) }; val l = part(0.5f, 0.85f); if (l > 0) { drawCircle(color, step * 0.28f * l, plot.at(a) + u * (step * 0.28f * l + w), style = pen); drawCircle(Hue.turmeric.copy(alpha = l), wide.toPx(), plot.at(a) + u * (step * 0.28f * l + w)) } }
    if (rich) { val k = part(0.4f, 1f); for (i in 0 until 8) petal(m, turned(Offset(1f, 0f), i * 45f + (ps[1] - ps[0]).dir.toFloat() * -1f), plot.px(near * 0.55), plot.px(near * 0.14), k); drawCircle(Hue.kumkum.copy(alpha = k), wide.toPx() * 1.55f * k, m) } }

/** The sun at the lower edge, higher as [light] grows. */
internal fun DrawScope.sun(light: Float, waiting: Boolean) { val r = 30.dp.toPx(); val c = Offset(size.width - 54.dp.toPx(), size.height - 14.dp.toPx() - light * size.height * 0.62f); val a = if (waiting) 1f else (1 - light).coerceIn(0f, 1f); if (a <= 0f) return; drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD27A).copy(alpha = 0.55f * a), Color.Transparent), c, r * 2.4f), r * 2.4f, c); drawCircle(Color(0xFFFFC04D).copy(alpha = a), r, c); drawCircle(Color(0xFFFFE3A1).copy(alpha = a), r * 0.7f, c)
    if (waiting && light < 0.05f) { val w = 2.6.dp.toPx(); val t = c - Offset(0f, r * 1.75f); val k = 6.dp.toPx(); for (i in 0..1) { val y = t.y - i * k * 1.3f; drawLine(Color(0xFFFFE3A1), Offset(t.x - k, y + k), Offset(t.x, y), w, StrokeCap.Round); drawLine(Color(0xFFFFE3A1), Offset(t.x, y), Offset(t.x + k, y + k), w, StrokeCap.Round) } } }
/** The finger pulls the sun up; let go early and it sinks back. */
internal fun Ease.lift(by: Offset, high: Float) = set((v - by.y / (high * 0.62f)).coerceIn(0.0, 1.0))
internal fun Ease.drop(up: () -> Unit) = if (v > 0.35) go(1.0, 700) { up() } else go(0.0, 260)
/** How far, in degrees, a finger that moved [by] to reach [now] went round [about]. Against the clock is plus. */
internal fun Plot.round(about: P, now: Offset, by: Offset): Double { val a = back(now - by) - about; val b = back(now) - about; if (a.len < 0.5 || b.len < 0.5) return 0.0; var d = b.dir - a.dir; while (d > 180) d -= 360; while (d < -180) d += 360; return d }

/** The plain mark of a square corner at [at], between the directions [u] and [v]. */
internal fun DrawScope.squareMark(plot: Plot, at: P, u: P, v: P, color: Color, k: Double = 0.45, alpha: Float = 1f) { val a = plot.at(at + u.unit * k); val b = plot.at(at + u.unit * k + v.unit * k); val c = plot.at(at + v.unit * k); val w = 2.8.dp.toPx(); drawLine(color.copy(alpha = alpha), a, b, w, StrokeCap.Round); drawLine(color.copy(alpha = alpha), b, c, w, StrokeCap.Round); plot.ink.line(a, b, w / 2, Ink.ARC); plot.ink.line(b, c, w / 2, Ink.ARC) }
/** The size of the corner at [at], from [u] round to [v]. */
internal fun DrawScope.arcMark(plot: Plot, at: P, u: P, v: P, color: Color, r: Double = 0.8) { val o = plot.at(at); val k = plot.px(r); var by = org.navgurukul.geometry.core.geo.norm(v.dir - u.dir); if (by > 180) by -= 360; drawArc(color.copy(alpha = 0.25f), -u.dir.toFloat(), -by.toFloat(), true, o - Offset(k, k), Size(2 * k, 2 * k)); drawArc(color, -u.dir.toFloat(), -by.toFloat(), false, o - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(2.6.dp.toPx())); plot.ink.arc(o, k, -u.dir.toFloat(), -by.toFloat(), 2.dp.toPx()) }
