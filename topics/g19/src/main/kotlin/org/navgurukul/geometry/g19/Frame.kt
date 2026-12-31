package org.navgurukul.geometry.g19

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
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
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

// The colours of each place, the frame round every screen, its buttons, and what several places draw.

/** The colours of one place: ground from top to bottom, ink, lit words, the main button and its letters. */
internal class Tone(val top: Color, val mid: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color, val foot: Color = ink) {
    val ground = Brush.verticalGradient(0f to top, 0.55f to mid, 1f to low); val soft get() = ink.copy(alpha = 0.86f); val dark get() = ink.red > 0.6f }
internal object Hue {
    /** A web between branches, the sun just coming. */ val dawn = Tone(Color(0xFF10332F), Color(0xFF2C6153), Color(0xFFE3B266), Color(0xFFFFFAEE), Color(0xFFFFD97A), Color(0xFFFFE08C), Color(0xFF1B2F28), Color(0xFF1B2F28))
    /** A street in the late afternoon. */ val street = Tone(Color(0xFFFFF3D9), Color(0xFFFFE6BC), Color(0xFFE9C08E), Color(0xFF41210F), Color(0xFFB02A18), Color(0xFFB5371F), Color.White)
    /** Clay banks and an indigo river. */ val bank = Tone(Color(0xFFF3E6CC), Color(0xFFEBD5AF), Color(0xFFDDBB8A), Color(0xFF332011), Color(0xFF1F4C93), Color(0xFF274F8F), Color.White)
    /** A paper cutter's table. */ val table = Tone(Color(0xFFEDE9F9), Color(0xFFDDD5F3), Color(0xFFC5BAE6), Color(0xFF271F4C), Color(0xFFA8214F), Color(0xFF46389C), Color.White)
    /** Graphite and thin light lines. */ val slate = Tone(Color(0xFF23292F), Color(0xFF1B2025), Color(0xFF12161A), Color(0xFFF1F6F3), Color(0xFF7FE3C4), Color(0xFF7FE3C4), Color(0xFF0E2A22))
    /** A steel works above a gorge. */ val works = Tone(Color(0xFF33353D), Color(0xFF26272E), Color(0xFF1B1B20), Color(0xFFFFF4E8), Color(0xFFFFB05C), Color(0xFFFF8F3C), Color(0xFF2A1303))
    /** Morning mist on leaves: single questions. */ val mist = Tone(Color(0xFFF0F6E8), Color(0xFFE0EDDC), Color(0xFFC4DBC6), Color(0xFF14342B), Color(0xFFAF3412), Color(0xFF1E5C4A), Color.White)
    /** A courtyard of rose stone. */ val yard = Tone(Color(0xFFF8E9F0), Color(0xFFEFD6E2), Color(0xFFDDB4C9), Color(0xFF3A1630), Color(0xFF7B1E63), Color(0xFF7B1E63), Color.White)

    val gold = Color(0xFFFFCF5C); val coral = Color(0xFFF2624A); val teal = Color(0xFF168C80); val plum = Color(0xFF6B3FB8); val sun = Color(0xFFF9B233); val night = Color(0xFF0E211D); val paper = Color(0xFFFFFDF6); val card = Color(0xFF1E2622)
    /** One colour for each corner of a triangle, dark enough on light ground; [LIT] for dark ground. Each corner also has its own number of arcs. */
    val CORNER = listOf(Color(0xFFD2401F), Color(0xFF0D7F74), Color(0xFF6A3BC0)); val LIT = listOf(Color(0xFFFFA184), Color(0xFF7FE3C4), Color(0xFFCDB4FF))
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g19")
/** What a scene shows, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame

/** Words above, the scene in the middle, buttons in reach below, all on one painted ground. The scene takes what is left; if that is less than [low] dp, everything scrolls. */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", low: Int = 220, back: (CacheDrawScope.() -> DrawResult)? = null, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) {
    val font = LocalDensity.current.fontScale
    Layout({
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp).heightIn(min = (78 * font).dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Say(knit(task), style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow)
            if (under.isNotEmpty()) Say(knit(under), style = sans(16.sp, t.soft), glow = t.glow) }
        BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), Alignment.TopStart) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 14.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad)
    }, Modifier.fillMaxSize().background(t.ground).then(if (back != null) Modifier.drawWithCache(back) else Modifier).verticalScroll(rememberScrollState())) { items, c ->
        val free = c.copy(minHeight = 0); val words = items[0].measure(free); val keys = items[2].measure(free); val high = max(c.minHeight - words.height - keys.height, low.dp.roundToPx()); val middle = items[1].measure(c.copy(minHeight = high, maxHeight = high))
        layout(c.maxWidth, words.height + high + keys.height) { words.place(0, 0); middle.place(0, words.height); keys.place(0, words.height + high) } }
}

/** The one main action: a slab with a thick lower edge. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, onTap: () -> Unit) = Press(onTap, Modifier.heightIn(min = 54.dp), if (on) lerp(t.key, Color.Black, 0.28f) else Color.Transparent, RoundedCornerShape(16.dp), null, enabled = on) {
    Box(Modifier.padding(bottom = if (on) 4.dp else 0.dp).background(if (on) t.key else Color(0xFF39453F).copy(alpha = 0.26f), RoundedCornerShape(16.dp)).heightIn(min = 50.dp).padding(horizontal = 26.dp, vertical = 9.dp), Alignment.Center) { Geo(text, style = display(22.sp, if (on) t.keyInk else if (t.dark && t.foot == t.ink) t.ink.copy(alpha = 0.7f) else Color(0xFF2B352F).copy(alpha = 0.8f))) } }
/** Something to say or pick. */
@Composable internal fun Card(text: String, picked: Boolean = false, on: Boolean = true, size: Int = 17, onTap: () -> Unit) = Press(onTap, Modifier.heightIn(min = 50.dp), color = if (picked) Color(0xFFFFE7A3) else Hue.paper.copy(alpha = if (on) 1f else 0.55f), shape = RoundedCornerShape(14.dp), border = if (picked) Hue.card else Color(0x2A000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), sans(size.sp, Hue.card, FontWeight.SemiBold, TextAlign.Center)) }
/** Side by side; what does not fit goes to a second line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(7.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What the finger has done so far, in numbers that change with it. */
@Composable internal fun Plate(text: String, modifier: Modifier = Modifier) = Box(modifier.heightIn(min = 40.dp).widthIn(min = 84.dp).background(Hue.card.copy(alpha = 0.88f), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 5.dp), Alignment.Center) { Geo(text, style = display(20.sp, Color(0xFFFFF7E2), FontWeight.Bold)) }

internal enum class Icon { LEFT, RIGHT, LESS, MORE, ANTI, CLOCK, FLIP, BACK }
/** A round button. Holding it repeats, a little faster each time. */
@Composable internal fun Key(says: String, icon: Icon, on: Boolean = true, repeats: Boolean = true, face: Color = Hue.paper, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); val runs = latest(repeats); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(50.dp).clip(CircleShape).background(if (!on) face.copy(alpha = 0.4f) else if (down) Hue.gold else face, CircleShape).border(1.dp, Color(0x33000000), CircleShape).semantics { contentDescription = says; role = Role.Button; if (on) onClick { tap.f(); true } else disabled() }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true
            try { val up = withTimeoutOrNull(380) { waitForUpOrCancellation() != null }; if (up == true || up == null && !runs.f) tap.f(); var wait = 170L
                if (up == null && runs.f) while (live.f) { tap.f(); wait = (wait * 0.88).toLong().coerceAtLeast(60); if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }, Alignment.Center) {
        Canvas(Modifier.size(24.dp)) { icon(icon, Hue.card.copy(alpha = if (on) 1f else 0.4f)) } } }
private fun DrawScope.icon(icon: Icon, c: Color) { val r = size.width * 0.38f; val w = 3.dp.toPx(); fun l(x: Float, y: Float, u: Float, v: Float) = drawLine(c, center + Offset(x, y) * r, center + Offset(u, v) * r, w, StrokeCap.Round)
    when (icon) { Icon.LESS -> l(-1f, 0f, 1f, 0f); Icon.MORE -> { l(-1f, 0f, 1f, 0f); l(0f, -1f, 0f, 1f) }
        Icon.LEFT, Icon.RIGHT -> { val s = if (icon == Icon.LEFT) -1f else 1f; l(-s, 0f, s, 0f); l(s, 0f, 0.25f * s, -0.75f); l(s, 0f, 0.25f * s, 0.75f) }
        Icon.BACK -> { drawArc(c, 180f, 200f, false, center - Offset(r, r * 0.7f), Size(2 * r, 2 * r), style = Stroke(w, cap = StrokeCap.Round)); l(-1f, 0.35f, -1.5f, -0.35f); l(-1f, 0.35f, -0.4f, -0.2f) }
        Icon.FLIP -> { l(0f, -1.15f, 0f, -0.7f); l(0f, -0.2f, 0f, 0.2f); l(0f, 0.7f, 0f, 1.15f); for (s in listOf(-1f, 1f)) { l(0.35f * s, 0f, 1.25f * s, 0f); l(1.25f * s, 0f, 0.8f * s, -0.45f); l(1.25f * s, 0f, 0.8f * s, 0.45f) } }
        else -> { val s = if (icon == Icon.CLOCK) 1f else -1f; val a = Path(); for (i in 0..14) { val d = Math.toRadians(-130.0 + 260.0 * i / 14); val o = center + Offset((s * kotlin.math.sin(d)).toFloat(), -kotlin.math.cos(d).toFloat()) * r; if (i == 0) a.moveTo(o.x, o.y) else a.lineTo(o.x, o.y) }; drawPath(a, c, style = Stroke(w, cap = StrokeCap.Round)); l(0.77f * s, 0.64f, 0.75f * s, -0.1f); l(0.77f * s, 0.64f, 1.35f * s, 0.25f) } } }
/** Less, what it says now, more. */
@Composable internal fun Stepper(text: String, less: String, more: String, canLess: Boolean = true, canMore: Boolean = true, onStep: (Int) -> Unit) = Line(8) { Key(less, Icon.LESS, canLess) { onStep(-1) }; Plate(text); Key(more, Icon.MORE, canMore) { onStep(1) } }
/** A number to write, with halves, thirds and quarters. */
@Composable internal fun Digits(value: String, says: String, unit: String = "", onValue: (String) -> Unit) { Plate(listOf(says, value.ifEmpty { "?" }, unit).filter { it.isNotEmpty() }.joinToString(" ")); MathKeys(value, onValue, Modifier.widthIn(max = 400.dp), listOf("1 2 3 4 5 6", "7 8 9 0 . /", "½ ⅓ ⅔ ¼ ¾ del"), 6) }
/** True or false for a number that was typed; null when it cannot be read, so ask again. */
internal fun judged(text: String, truth: Rat): Boolean? = when (Exact.of(truth).judge(text)) { Exact.Typed.UNREAD -> null; Exact.Typed.OFF -> false; else -> true }
/** What was typed, in the one form all answers have. */
internal fun tidy(text: String) = Exact.parse(text)?.rational?.let { num(it) } ?: text

// ------------------------------------------------------------------------------------------------ time

/** A number that glides to where it is sent. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) {
    var v by mutableDoubleStateOf(from); private set
    var busy by mutableStateOf(false); private set
    private var job: Job? = null
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 700, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * smooth(k) }; v = to; busy = false; then() } }
}
@Composable internal fun rememberEase(from: Double, still: Boolean, vararg keys: Any?): Ease { val s = rememberCoroutineScope(); return remember(*keys) { Ease(from, still, s) } }
internal fun smooth(k: Double) = k.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k
/** The part of a glide from 0 to 1 that lies between [a] and [b], again from 0 to 1. */
internal fun within(v: Double, a: Double, b: Double) = smooth((v - a) / (b - a))

// ------------------------------------------------------------------------------------------------ drawing

internal fun Color.dim(a: Float) = copy(alpha = alpha * a)
internal operator fun Offset.times(k: Double) = this * k.toFloat()
/** Words on a small plate, its middle at [at], kept inside the drawing. Gives back where it stands. */
internal fun DrawScope.pill(set: GeoSetter, text: String, at: Offset, back: Color = Hue.night.copy(alpha = 0.86f), ink: Color = Color(0xFFFFF7E2), size: Int = 17, edge: Color? = null): Rect { val b = set.set(text, display(size.sp, ink)); val w = (b.w + 14.dp.toPx()).coerceAtLeast(26.dp.toPx()); val h = b.h + 9.dp.toPx(); val m = 4.dp.toPx()
    val x = (at.x - w / 2).coerceIn(m, (this.size.width - w - m).coerceAtLeast(m)); val y = (at.y - h / 2).coerceIn(m, (this.size.height - h - m).coerceAtLeast(m)); val r = CornerRadius(h * 0.42f)
    drawRoundRect(back, Offset(x, y), Size(w, h), r); if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), r, style = Stroke(2.dp.toPx())); b.draw(this, Offset(x + (w - b.w) / 2, y + (h - b.h) / 2)); return Rect(Offset(x, y), Size(w, h)) }
internal fun DrawScope.dashed(a: Offset, b: Offset, color: Color, w: Float = 2f, on: Float = 6f, off: Float = 6f) = drawLine(color, a, b, w.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(on.dp.toPx(), off.dp.toPx())))
/** A soft ring round something to touch. */
internal fun DrawScope.ringOn(o: Offset, r: Float, color: Color = Hue.gold, w: Float = 3f) { drawCircle(Color.Black.copy(alpha = 0.35f), r.dp.toPx(), o, style = Stroke((w + 2).dp.toPx())); drawCircle(color, r.dp.toPx(), o, style = Stroke(w.dp.toPx())) }
/** A handle that says: pull me, along [u]. */
internal fun DrawScope.grab(o: Offset, u: Offset? = null, color: Color = Hue.gold, ink: Color = Hue.night) { drawCircle(color.copy(alpha = 0.28f), 22.dp.toPx(), o); drawCircle(ink, 14.5f.dp.toPx(), o); drawCircle(color, 12.5f.dp.toPx(), o); if (u != null) { val d = u / u.getDistance().coerceAtLeast(0.01f); val n = Offset(-d.y, d.x); val k = 7.dp.toPx(); val h = 3.4f.dp.toPx(); val w = 2.2f.dp.toPx(); drawLine(ink, o - d * k, o + d * k, w, StrokeCap.Round); for (s in listOf(-1f, 1f)) for (j in listOf(-1f, 1f)) drawLine(ink, o + d * (k * s), o + d * ((k - h) * s) + n * (h * j), w, StrokeCap.Round) } }
/** Refills one Path, so nothing new is made on each frame. */
internal inline fun Path.again(n: Int, closed: Boolean, at: (Int) -> Offset): Path { rewind(); for (i in 0 until n) { val o = at(i); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close(); return this }
/** A cut piece of card: a soft shadow, its colour, a fine edge. */
internal fun DrawScope.piece(path: Path, plot: Plot, ps: List<P>, fill: Color, edge: Color = lerp(fill, Color.Black, 0.45f), shade: Float = 4f, w: Float = 2.2f) { val s = shade.dp.toPx()
    if (shade > 0) drawPath(path.again(ps.size, true) { plot.at(ps[it]) + Offset(s * 0.5f, s) }, Color.Black.copy(alpha = 0.18f)); path.again(ps.size, true) { plot.at(ps[it]) }; drawPath(path, fill); drawPath(path, edge, style = Stroke(w.dp.toPx(), join = StrokeJoin.Round)); for (i in ps.indices) plot.ink.line(plot.at(ps[i]), plot.at(ps[(i + 1) % ps.size]), w.dp.toPx()) }
/** Fits [ps] into the middle of [area] with [pad] dp round it; the scale is never more than [most] pixels a step. */
internal fun DrawScope.fitted(ps: List<P>, area: Rect, pad: Float, most: Float = Float.MAX_VALUE) = fitIn(ps, area, pad.dp.toPx(), most)
internal fun fitIn(ps: List<P>, area: Rect, pad: Float, most: Float = Float.MAX_VALUE): Plot { val s = Span.of(ps); val r = Rect(area.left + pad, area.top + pad, max(area.left + pad + 1, area.right - pad), max(area.top + pad + 1, area.bottom - pad)); val k = min(min(r.width / max(s.w, 1e-6), r.height / max(s.h, 1e-6)), most.toDouble()); val m = s.mid; val h = P(r.width / k / 2, r.height / k / 2); return Plot(r, Span(m - h, m + h)) }
/** Sums and measures that must not be torn apart at the end of a line: 22 × 2, = 44, 16 m. */
internal fun knit(s: String) = s.replace(Regex(" ([×÷]) "), "\u00A0$1\u00A0").replace("= ", "=\u00A0").replace(Regex("(?<=[0-9½¼¾⅓⅔]) (?=(m|cm)\\b)"), "\u00A0")
/** Where a grip took hold, and how the figure stood then: a grip tells all it did since, not the last bit. */
internal class Held { private var from: List<P>? = null; var turn = 0.0; var size = 1.0
    fun take(from: List<P>, turn: Double, size: Double = 1.0) { if (this.from !== from) { this.from = from; this.turn = turn; this.size = size } } }
internal fun heading(o: Offset) = Math.toDegrees(atan2(o.y.toDouble(), o.x.toDouble())).toFloat()
