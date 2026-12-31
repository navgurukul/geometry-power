package org.navgurukul.geometry.g18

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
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
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

// The colours of each place, the frame round every screen, its buttons, and things several places draw: the nail, threads with marks, little plates.

/** The colours of one place. */
internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color) { val soft get() = ink.copy(alpha = 0.84f); val ground = Brush.verticalGradient(listOf(top, low)) }
internal object Hue {
    /** The side of a painted truck. */ val truck = Tone(Color(0xFF2B48C9), Color(0xFF172C8F), Color(0xFFFFFBF0), Color(0xFFFFD84A), Color(0xFFFFC928), Color(0xFF1B1F52))
    /** A tailor's table. */ val cloth = Tone(Color(0xFFE9F2D3), Color(0xFFCADDAB), Color(0xFF26351A), Color(0xFFA5134F), Color(0xFF8E1B4F), Color.White)
    /** A map on a phone. */ val map = Tone(Color(0xFFDDEDF3), Color(0xFFB9D6E3), Color(0xFF14323F), Color(0xFFA62414), Color(0xFF12536B), Color.White)
    /** A wall with pictures. */ val wall = Tone(Color(0xFF6B3FA6), Color(0xFF3F2070), Color(0xFFFFF8F2), Color(0xFFFFC98C), Color(0xFFFFB45E), Color(0xFF331759))
    /** Fresh cement. */ val floor = Tone(Color(0xFFE8EAEA), Color(0xFFC4CBCD), Color(0xFF223036), Color(0xFFA83C08), Color(0xFFC04A12), Color.White)
    /** A spotted table cloth. */ val party = Tone(Color(0xFFC02663), Color(0xFF861546), Color(0xFFFFF6EC), Color(0xFFFFE27D), Color(0xFFFFE27D), Color(0xFF571030))
    /** A sign painter's notebook. */ val book = Tone(Color(0xFFFFF6D6), Color(0xFFF6E3A6), Color(0xFF26316B), Color(0xFFB8155A), Color(0xFF26409E), Color.White)
    /** A copy shop. */ val shop = Tone(Color(0xFFE6F5EE), Color(0xFFB4DCCB), Color(0xFF153B31), Color(0xFF8A2E8F), Color(0xFF0F6B53), Color.White)

    val paper = Color(0xFFFFFCF3); val night = Color(0xFF14194A); val thread = Color(0xFFFFFFFF); val gold = Color(0xFFFFC928); val chalk = Color(0xFFFFF4B8); val pink = Color(0xFFE5277B); val blue = Color(0xFF2B55D4); val good = Color(0xFF2B8A3E); val red = Color(0xFFD93A24)
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g18")
/** What a scene shows, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame round every screen

/** Words above, the scene in the middle, buttons in reach below. The words keep their room, and [low] keeps room for the buttons, so the scene does not jump. */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", low: Int = 0, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(t.ground)) {
    val font = LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp).heightIn(min = (90 * font).dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Say(task, style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow)
        if (under.isNotEmpty()) Say(under, style = sans(16.sp, t.soft), glow = t.glow) }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp).heightIn(min = low.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad)
}

/** The one main action. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, onTap: () -> Unit) = Press(onTap, Modifier.heightIn(min = 54.dp), color = if (on) t.key else t.ink.copy(alpha = 0.13f), shape = RoundedCornerShape(18.dp), border = null, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 26.dp, vertical = 10.dp), display(22.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.66f))) }
/** Something to say, pick or try. */
@Composable internal fun Card(text: String, picked: Boolean = false, on: Boolean = true, size: Int = 17, onTap: () -> Unit) = Press(onTap, Modifier.heightIn(min = 50.dp), color = if (picked) Color(0xFFFFE9A8) else if (on) Color(0xFFFFFDF6) else Color(0xFFFFFDF6).copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), border = if (picked) Hue.night else Color(0x22000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 13.dp, vertical = 8.dp), sans(size.sp, Color(0xFF1E2130), FontWeight.SemiBold, TextAlign.Center)) }
/** Side by side; with big letters the last ones go to a second line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What the finger has done so far, in numbers that change with it. */
@Composable internal fun Plate(t: Tone, text: String, modifier: Modifier = Modifier) = Box(modifier.heightIn(min = 42.dp).widthIn(min = 96.dp).background(Color(0xFF10142E).copy(alpha = if (t.ink.red > 0.6f) 0.42f else 0.08f), RoundedCornerShape(8.dp)).border(1.5.dp, t.ink.copy(alpha = 0.22f), RoundedCornerShape(8.dp)).padding(horizontal = 13.dp, vertical = 5.dp), Alignment.Center) {
    Geo(text, style = display(20.sp, t.ink, FontWeight.Bold)) }

internal enum class Icon { LEFT, RIGHT, UP, DOWN, LESS, MORE }
/** A round button. Holding it repeats, a little faster each time. */
@Composable internal fun Key(t: Tone, says: String, icon: Icon, on: Boolean = true, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (!on) t.ink.copy(alpha = 0.10f) else if (down) t.glow else Color(0xFFFFFDF6), CircleShape).border(1.dp, Color(0x22000000), CircleShape).semantics { contentDescription = says; role = Role.Button; if (on) onClick { tap.f(); true } else disabled() }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true
            try { val up = withTimeoutOrNull(380) { waitForUpOrCancellation() != null }; if (up == true) tap.f(); var wait = 170L
                if (up == null) while (live.f) { tap.f(); wait = (wait * 0.88).toLong().coerceAtLeast(60); if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }, Alignment.Center) {
        val c = if (on) Color(0xFF1E2130) else t.ink.copy(alpha = 0.45f); Canvas(Modifier.size(22.dp)) { val r = size.width * 0.42f; val w = 3.dp.toPx()
            if (icon == Icon.LESS || icon == Icon.MORE) { drawLine(c, center - Offset(r, 0f), center + Offset(r, 0f), w, StrokeCap.Round); if (icon == Icon.MORE) drawLine(c, center - Offset(0f, r), center + Offset(0f, r), w, StrokeCap.Round) }
            else { val d = when (icon) { Icon.LEFT -> Offset(-1f, 0f); Icon.RIGHT -> Offset(1f, 0f); Icon.UP -> Offset(0f, -1f); else -> Offset(0f, 1f) }; val n = Offset(-d.y, d.x); val tip = center + d * r
                drawLine(c, center - d * r, tip, w, StrokeCap.Round); for (s in listOf(1f, -1f)) drawLine(c, tip, tip - d * (r * 0.8f) + n * (r * 0.75f * s), w, StrokeCap.Round) } } } }
/** Four arrows in a row: x to the right, y up. */
@Composable internal fun Nudges(t: Tone, what: String, on: Boolean = true, onStep: (P) -> Unit) = Line(8) { Key(t, "$what left", Icon.LEFT, on) { onStep(P(-1, 0)) }; Key(t, "$what up", Icon.UP, on) { onStep(P(0, 1)) }; Key(t, "$what down", Icon.DOWN, on) { onStep(P(0, -1)) }; Key(t, "$what right", Icon.RIGHT, on) { onStep(P(1, 0)) } }
/** Less, what it says now, more. */
@Composable internal fun Stepper(t: Tone, text: String, less: String, more: String, canLess: Boolean = true, canMore: Boolean = true, onStep: (Int) -> Unit) = Line(8) { Key(t, less, Icon.LESS, canLess) { onStep(-1) }; Plate(t, text); Key(t, more, Icon.MORE, canMore) { onStep(1) } }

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
/** Several things one after another inside one glide: how far the [i]th of [n] is, each overlapping the next a little. */
internal fun turnOf(v: Double, i: Int, n: Int, overlap: Double = 0.5): Double { val long = 1 / (n - (n - 1) * overlap); return smooth((v - i * long * (1 - overlap)) / long) }

// ------------------------------------------------------------------------------------------------ drawing

internal fun Color.dim(a: Float) = copy(alpha = alpha * a)
/** Squared paper from [lo] to [hi], numbered along the bottom and the left when [set] is given. */
internal fun DrawScope.squares(plot: Plot, lo: P, hi: P, set: GeoSetter?, line: Color, ink: Color, every: Int = 2) {
    for (x in lo.x.toInt()..hi.x.toInt()) drawLine(line.dim(if (x % 5 == 0) 1f else 0.6f), plot.at(P(x.toDouble(), lo.y)), plot.at(P(x.toDouble(), hi.y)), (if (x == 0) 2f else 1f).dp.toPx())
    for (y in lo.y.toInt()..hi.y.toInt()) drawLine(line.dim(if (y % 5 == 0) 1f else 0.6f), plot.at(P(lo.x, y.toDouble())), plot.at(P(hi.x, y.toDouble())), (if (y == 0) 2f else 1f).dp.toPx())
    if (set != null) { val st = sans(12.sp, ink, FontWeight.SemiBold); for (x in lo.x.toInt()..hi.x.toInt() step every) { val b = set.set("$x", st); b.draw(this, plot.at(P(x.toDouble(), lo.y)) + Offset(-b.w / 2, 7.dp.toPx())) }
        for (y in lo.y.toInt()..hi.y.toInt() step every) { val b = set.set("$y", st); b.draw(this, plot.at(P(lo.x, y.toDouble())) + Offset(-b.w - 5.dp.toPx(), -b.h / 2)) } } }

/** The nail that holds one spot still, seen a little from the side, its foot at [c]. [lift] from 1 (in the air) to 0 (driven in). */
internal fun DrawScope.nail(c: Offset, lift: Float = 0f, color: Color = Hue.red) { val u = 1.dp.toPx(); val o = c - Offset(0f, 46 * u * lift)
    drawOval(Color.Black.copy(alpha = 0.30f), c - Offset(8 * u, 3 * u), Size(18 * u, 8 * u))
    drawLine(Color(0xFF5B6275), o + Offset(0f, -12 * u), o, 4.5f * u, StrokeCap.Butt); drawLine(Color(0xFFDDE2EE), o + Offset(-0.8f * u, -12 * u), o + Offset(-0.8f * u, -1 * u), 1.6f * u)
    drawOval(lerp(color, Color.Black, 0.35f), o + Offset(-9 * u, -17 * u), Size(18 * u, 9 * u)); drawOval(color, o + Offset(-9 * u, -19 * u), Size(18 * u, 9 * u)); drawOval(Color.White.copy(alpha = 0.55f), o + Offset(-6 * u, -17.5f * u), Size(7 * u, 3 * u)); drawCircle(Color.White, 2.2f * u, c); drawCircle(Hue.night, 1.3f * u, c) }

/** A tight thread from [a] to [b], light with a dark edge so it shows on any picture. */
internal fun DrawScope.thread(plot: Plot, a: P, b: P, color: Color = Hue.thread, w: Float = 2.4f, edge: Color = Hue.night) { val s = plot.at(a); val e = plot.at(b); drawLine(edge.copy(alpha = 0.75f), s, e, (w + 2.4f).dp.toPx(), StrokeCap.Round); drawLine(color, s, e, w.dp.toPx(), StrokeCap.Round); plot.ink.line(s, e, w.dp.toPx()) }
/** Knots at every mark from [c] towards [to], [n] of them. */
internal fun DrawScope.knots(plot: Plot, c: P, to: P, n: Int, color: Color = Hue.gold, each: Double = 1.0) { val u = (to - c).unit; for (i in 1..n) { val o = plot.at(c + u * (i * each)); drawCircle(Hue.night, 4.6f.dp.toPx(), o); drawCircle(color, 3.2f.dp.toPx(), o) } }
/** Words on a small plate, its middle at [at], kept inside the drawing. Gives back where it stands. */
internal fun DrawScope.pill(set: GeoSetter, text: String, at: Offset, back: Color = Hue.night, ink: Color = Color.White, size: Int = 17, line: Color = Color.White): Rect { val b = set.set(text, display(size.sp, ink)); val w = (b.w + 15.dp.toPx()).coerceAtLeast(25.dp.toPx()); val h = b.h + 9.dp.toPx(); val m = 3.dp.toPx()
    val x = (at.x - w / 2).coerceIn(m, (this.size.width - w - m).coerceAtLeast(m)); val y = (at.y - h / 2).coerceIn(m, (this.size.height - h - m).coerceAtLeast(m)); val r = CornerRadius(h * 0.36f)
    drawRoundRect(back, Offset(x, y), Size(w, h), r); drawRoundRect(line.copy(alpha = 0.85f), Offset(x, y), Size(w, h), r, style = Stroke(1.4.dp.toPx())); b.draw(this, Offset(x + (w - b.w) / 2, y + (h - b.h) / 2)); return Rect(Offset(x, y), Size(w, h)) }
/** A cross in chalk. */
internal fun DrawScope.chalkMark(o: Offset, color: Color = Hue.chalk, r: Float = 9f) { val k = r.dp.toPx(); for ((w, c) in listOf(7.5f to Hue.night.copy(alpha = 0.7f), 4.2f to color)) { drawLine(c, o - Offset(k, k), o + Offset(k, k), w.dp.toPx(), StrokeCap.Round); drawLine(c, o + Offset(-k, k), o + Offset(k, -k), w.dp.toPx(), StrokeCap.Round) } }
/** A soft ring round something to touch. */
internal fun DrawScope.ringOn(o: Offset, r: Float, color: Color = Hue.gold, w: Float = 3f) { drawCircle(Hue.night.copy(alpha = 0.55f), r.dp.toPx(), o, style = Stroke((w + 2).dp.toPx())); drawCircle(color, r.dp.toPx(), o, style = Stroke(w.dp.toPx())) }
/** Refills one Path, so nothing new is made on each frame. */
internal inline fun Path.again(n: Int, closed: Boolean, at: (Int) -> Offset): Path { rewind(); for (i in 0 until n) { val o = at(i); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close(); return this }
internal fun DrawScope.shaped(path: Path, plot: Plot, ps: List<P>, fill: Color?, line: Color?, w: Float = 2.6f, closed: Boolean = true) { path.again(ps.size, closed) { plot.at(ps[it]) }; if (fill != null) drawPath(path, fill); if (line != null) drawPath(path, line, style = Stroke(w.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); for (i in ps.indices) if (closed || i > 0) plot.ink.line(plot.at(ps[i]), plot.at(ps[(i + ps.size - 1) % ps.size]), w.dp.toPx() / 2) }

/** The band of paint along the top of a truck: scallops, dots and small flowers. It belongs to every blue screen here. */
internal fun DrawScope.truckBand(h: Float, y: Float = 0f) { val n = (size.width / (h * 1.25f)).toInt().coerceAtLeast(6); val s = size.width / n; drawRect(Color(0xFFE5277B), Offset(0f, y), Size(size.width, h * 0.42f)); drawRect(Hue.gold, Offset(0f, y + h * 0.36f), Size(size.width, h * 0.1f))
    for (i in 0 until n) { val x = s * (i + 0.5f); drawArc(if (i % 2 == 0) Color(0xFFFF7A2F) else Color(0xFF18B6A6), 0f, 180f, true, Offset(x - s / 2, y + h * 0.05f), Size(s, h * 0.86f)); drawArc(Color.White, 0f, 180f, false, Offset(x - s / 2 + 1.5.dp.toPx(), y + h * 0.05f), Size(s - 3.dp.toPx(), h * 0.78f), style = Stroke(1.6.dp.toPx())); drawCircle(Hue.gold, h * 0.09f, Offset(x, y + h * 0.62f)); drawCircle(Color.White, h * 0.07f, Offset(s * i, y + h * 0.2f)) } }

/** A plot whose left bottom corner is [lo], [w] steps wide and as high as there is room, at most [most] steps. */
internal fun panel(area: Size, lo: P, w: Double, least: Double, most: Double, pad: Float): Pair<Size, Plot> { val s = min((area.width - 2 * pad) / w.toFloat(), (area.height - 2 * pad) / least.toFloat()).coerceAtLeast(1f); val h = ((area.height - 2 * pad) / s).toDouble().coerceIn(least, most); val size = Size((w * s).toFloat(), (h * s).toFloat()); return size to Plot(Rect(Offset.Zero, size), Span(lo, lo + P(w, h))) }
