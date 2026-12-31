package org.navgurukul.geometry.g17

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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// The look: places and their colours, steel poles, clamps, cloth, and the frame round every screen.

/** The colours of one place. */
internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color) { val dark get() = ink.red > 0.6f; val soft get() = ink.copy(alpha = 0.84f) }
internal object Hue {
    /** A fair seen from above: raked sand. */ val fair = Tone(Color(0xFFF8DDB4), Color(0xFFEBBB82), Color(0xFF3B2414), Color(0xFFA3123F), Color(0xFF0E5A61), Color.White)
    /** A builder's yard at noon. */ val yard = Tone(Color(0xFFF6CB5B), Color(0xFFE3A32B), Color(0xFF2C1D05), Color(0xFF7D1D00), Color(0xFF2C1D05), Color(0xFFFFE9AE))
    /** A landing pad. */ val pad = Tone(Color(0xFF5C6A76), Color(0xFF3A4550), Color(0xFFFFFFFF), Color(0xFFFFE14D), Color(0xFFFFE14D), Color(0xFF2A2C05))
    /** A living room. */ val room = Tone(Color(0xFFFAD5D6), Color(0xFFF2B9BE), Color(0xFF45162A), Color(0xFF0A5560), Color(0xFF8A1F47), Color.White)
    /** A leather-topped bench. */ val bench = Tone(Color(0xFF85523A), Color(0xFF5A3322), Color(0xFFFFF4E4), Color(0xFFFFCB7A), Color(0xFFFFCB7A), Color(0xFF3A1E08))
    /** Drawing film at dusk. */ val film = Tone(Color(0xFF4B3560), Color(0xFF2B1B3B), Color(0xFFFFF4EA), Color(0xFFFFC79E), Color(0xFFFFC79E), Color(0xFF331A08))
    /** The fair's mown field. */ val field = Tone(Color(0xFFB9DA8B), Color(0xFF8ABB58), Color(0xFF1C3010), Color(0xFF7E0F3B), Color(0xFF1C3010), Color.White)
    /** A glass shop. */ val glass = Tone(Color(0xFFDDF3EF), Color(0xFFABDCD6), Color(0xFF0B3337), Color(0xFF9A2B00), Color(0xFF0A565E), Color.White)

    val steel = Color(0xFF12717A); val deep = Color(0xFF083F47); val shine = Color(0xFF8FE0DF); val cream = Color(0xFFFFF6E3); val brass = Color(0xFFE6AE3A); val brassDark = Color(0xFF7A4D06)
    val rose = Color(0xFFE88FA2); val roseDark = Color(0xFFA3123F); val good = Color(0xFF1E8A4C); val bad = Color(0xFFC23B12); val chalk = Color(0xFFFFFFFF); val dark = Color(0xFF231811); val bus = Color(0xFFF4A81D)
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g17")
/** Where things are in the scene tagged "scene", for tests: [at] turns a place of the plane into its pixels. */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame round every screen

/** Words above, the scene over the whole width in the middle, buttons in reach below. [low] keeps room for buttons, so the scene does not jump. */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", low: Int = 0, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.top, t.low)))) { val font = LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (93 * font).dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Say(task, style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, t.soft), glow = t.glow) }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp).heightIn(min = low.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }

/** The one main action. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 52.dp), color = if (on) t.key else t.ink.copy(alpha = 0.12f), shape = RoundedCornerShape(26.dp), border = null, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 24.dp, vertical = 9.dp), display(21.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.62f))) }
/** Something to say, pick or do on the side. */
@Composable internal fun Card(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Int = 17, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 50.dp), color = if (picked) Color(0xFFFFE6A6) else if (on) Color(0xFFFFFDF8) else Color(0x80FFFDF8), shape = RoundedCornerShape(12.dp), border = if (picked) Hue.brassDark else Color(0x26000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), sans(size.sp, Hue.dark, FontWeight.SemiBold, TextAlign.Center)) }
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 8, content: @Composable RowScope.() -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }

/** A button for one of the six parts, with a little clamp that closes. [size]: written once the part is known. */
@Composable internal fun PartChip(p: Part, tight: Boolean, name: String, size: String?, modifier: Modifier = Modifier, on: Boolean = true, says: String? = null, tick: Boolean = false, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 48.dp).semantics { contentDescription = says ?: ((if (tight) "Loosen $name" else "Tighten $name") + (size?.let { ", $it" } ?: "")) }, color = if (tight) Hue.steel else if (on) Hue.cream else Hue.cream.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), border = if (tight) Hue.deep else Color(0x40000000), borderWidth = if (tight) 2.dp else 1.dp, enabled = on) {
    Row(Modifier.padding(horizontal = 6.dp, vertical = 6.dp).clearAndSetSemantics {}, Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Canvas(Modifier.size(22.dp)) { partIcon(p.pole, tight, tick) }
        // With big letters a size must still stand on one line.
        val soft = ((if (size != null && size.length > 3) 1f else 1.08f) / LocalDensity.current.fontScale).coerceAtMost(1f).let { if (size != null) it else 1f }; Geo(if (size != null) "$name = $size" else name, style = display(((if (size != null && size.length > 2) 16 else 18) * soft).sp, if (tight) Color.White else Hue.dark, FontWeight.Bold)) } }
private fun DrawScope.partIcon(pole: Boolean, tight: Boolean, tick: Boolean) { val w = size.width; val c = if (tight) Hue.brass else Color(0xFF8A7B66); val s = w * 0.12f
    if (tick) { drawLine(Hue.brass, Offset(w * 0.15f, w * 0.55f), Offset(w * 0.4f, w * 0.8f), s * 1.3f, StrokeCap.Round); drawLine(Hue.brass, Offset(w * 0.4f, w * 0.8f), Offset(w * 0.88f, w * 0.22f), s * 1.3f, StrokeCap.Round); return }
    if (pole) { drawLine(if (tight) Hue.shine else c, Offset(0f, w / 2), Offset(w, w / 2), s * 1.5f, StrokeCap.Round); val g = if (tight) w * 0.16f else w * 0.3f; for (k in -1..1 step 2) drawLine(c, Offset(w * 0.32f, w / 2 + k * g), Offset(w * 0.68f, w / 2 + k * g), s * 1.6f, StrokeCap.Round) }
    else { val v = Offset(w * 0.12f, w * 0.85f); drawLine(if (tight) Hue.shine else c, v, Offset(w * 0.95f, w * 0.85f), s * 1.5f, StrokeCap.Round); drawLine(if (tight) Hue.shine else c, v, Offset(w * 0.62f, w * 0.1f), s * 1.5f, StrokeCap.Round); drawArc(c, -56f, 56f, tight, v - Offset(w * 0.5f, w * 0.5f), Size(w, w), style = if (tight) androidx.compose.ui.graphics.drawscope.Fill else Stroke(s, cap = StrokeCap.Round)) } }

// ------------------------------------------------------------------------------------------------ time

/** A number that glides. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) { var v by mutableDoubleStateOf(from); private set; var busy by mutableStateOf(false); private set; private var job: Job? = null; val f get() = v.toFloat()
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 700, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * smooth(k) }; v = to; busy = false; then() } } }
@Composable internal fun rememberEase(from: Double, still: Boolean, vararg keys: Any?): Ease { val s = rememberCoroutineScope(); return remember(*keys) { Ease(from, still, s) } }
internal fun smooth(k: Double) = k.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k
/** Part [k] of the time between [from] and [to]. */
internal fun Ease.between(from: Double, to: Double) = smooth((v - from) / (to - from))

/** A hard plate that glides from one place to another, turning (and turning over) on the way as a real one would. */
internal class Glide(val from: List<P>, val to: List<P>) { private val move: Move? = carry(from, to, slack = 1e-3)
    fun at(k: Double): List<P> = if (k <= 0) from else if (k >= 1) to else move?.let { m -> from.map { m.part(it, k) } } ?: from.indices.map { mix(from[it], to[it], k) } }

/** The tight part to lay two frames together on: best a pole that no tight corner faces, so that the corner matches too. */
internal fun keyOf(s: Collection<Part>): Part = s.firstOrNull { it.pole && s.none { k -> !k.pole && k.i == it.i } } ?: s.firstOrNull { it.pole } ?: s.firstOrNull() ?: Part.AB
/** The frame [u], with the same letters, laid on the place of [home]: its part [key] exactly where that part of [home] lies. */
internal fun layOn(u: Tri, home: List<P>, key: Part): List<P> { val (i, j) = if (key.pole) (key.i + 1) % 3 to (key.i + 2) % 3 else key.i to (key.i + 1) % 3; val k = 3 - i - j; val left = signedArea(home) > 0; val d = (home[j] - home[i]).dir; val ccw = (j - i + 3) % 3 == 1
    val r = u[Part.poleOf(i, j)]; val s = u[Part.poleOf(i, k)]; val deg = u[Part.corner(i)]; val out = arrayOfNulls<P>(3); val at = if (key.pole) home[i] + (home[j] - home[i]) * ((home[i] far home[j]) - r).div(2 * (home[i] far home[j])) else home[i]
    out[i] = at; out[j] = at + P.polar(r, d); out[k] = at + P.polar(s, d + if (left == ccw) deg else -deg); return out.map { it!! } }

// ------------------------------------------------------------------------------------------------ steel

internal fun unit(o: Offset): Offset { val l = o.getDistance(); return if (l < 1e-4f) Offset.Zero else o / l }
internal fun heading(o: Offset) = (atan2(o.y, o.x) * 180 / PI).toFloat()
/** A pole. Loose ones are two pale tubes, striped, that slide in one another; tight ones are solid, with a brass clamp in the middle. */
internal fun DrawScope.pole(plot: Plot, a: P, b: P, tight: Boolean, w: Dp = 9.dp, steel: Color = Hue.steel, alpha: Float = 1f, clamp: Boolean = tight) { val s = plot.at(a); val e = plot.at(b); val d = unit(e - s); val n = Offset(-d.y, d.x); val t = w.toPx(); val len = (e - s).getDistance(); val edge = lerp(steel, Color.Black, 0.45f)
    val drop = Offset(0f, t * 0.35f); drawLine(Color.Black.copy(alpha = 0.16f * alpha), s + drop, e + drop, t, StrokeCap.Round)
    if (tight) { drawLine(edge.copy(alpha = alpha), s, e, t, StrokeCap.Round); drawLine(steel.copy(alpha = alpha), s, e, t * 0.74f, StrokeCap.Round); val up = if (n.y < 0) n else -n; drawLine(Color.White.copy(alpha = 0.55f * alpha), s + up * (t * 0.17f), e + up * (t * 0.17f), t * 0.14f, StrokeCap.Round) }
    else { drawLine(edge.copy(alpha = 0.75f * alpha), s, e, t * 0.92f, StrokeCap.Round); drawLine(Hue.cream.copy(alpha = alpha), s, e, t * 0.62f, StrokeCap.Round); val step = t * 1.55f; var x = step * 0.6f; while (x + step * 0.45f < len) { drawLine(steel.copy(alpha = 0.72f * alpha), s + d * x, s + d * (x + step * 0.45f), t * 0.62f, StrokeCap.Butt); x += step } }
    if (clamp) clampOn((s + e) / 2f, d, t, alpha)
    plot.ink.line(s, e, t / 2) }
internal fun DrawScope.clampOn(m: Offset, d: Offset, t: Float, alpha: Float = 1f) { drawLine(Hue.brassDark.copy(alpha = alpha), m - d * (t * 0.8f), m + d * (t * 0.8f), t * 1.9f, StrokeCap.Butt); drawLine(Hue.brass.copy(alpha = alpha), m - d * (t * 0.62f), m + d * (t * 0.62f), t * 1.6f, StrokeCap.Butt); drawCircle(Hue.brassDark.copy(alpha = alpha), t * 0.34f, m); drawCircle(Hue.cream.copy(alpha = alpha), t * 0.17f, m) }
/** A corner. Loose: a plain hinge. Tight: a brass plate bolted across it, as wide as the corner, and longer in a thin one, where the poles would hide it. */
internal fun DrawScope.hinge(plot: Plot, a: P, v: P, b: P, tight: Boolean, w: Dp = 9.dp, steel: Color = Hue.steel, alpha: Float = 1f, r: Dp = 25.dp) { val c = plot.at(v); val t = w.toPx(); val from = heading(plot.at(a) - c); var by = heading(plot.at(b) - c) - from; while (by > 180) by -= 360; while (by < -180) by += 360
    if (tight) { val q = min(r.toPx() * (1 + 0.02f * (50 - abs(by)).coerceAtLeast(0f)), min((plot.at(a) - c).getDistance(), (plot.at(b) - c).getDistance()) * 0.5f); val o = c - Offset(q, q); val z = Size(2 * q, 2 * q); val flat = abs(abs(by) - 90) < 0.05f
        if (flat) { val x = unit(plot.at(a) - c) * (q * 0.8f); val y = unit(plot.at(b) - c) * (q * 0.8f); rotate(0f) { val mid = c + (x + y) / 2f; drawLine(Hue.brass.copy(alpha = alpha), c + y / 2f, c + x + y / 2f, q * 0.8f, StrokeCap.Butt); drawLine(Hue.brassDark.copy(alpha = alpha), c + x, c + x + y, 2.dp.toPx(), StrokeCap.Square); drawLine(Hue.brassDark.copy(alpha = alpha), c + y, c + x + y, 2.dp.toPx(), StrokeCap.Square); drawCircle(Hue.brassDark.copy(alpha = alpha), t * 0.2f, mid) } }
        else { drawArc(Hue.brass.copy(alpha = alpha), from, by, true, o, z); drawArc(Hue.brassDark.copy(alpha = alpha), from, by, false, o, z, style = Stroke(2.dp.toPx())); val m = (from + by / 2) * (PI / 180).toFloat(); drawCircle(Hue.brassDark.copy(alpha = alpha), t * 0.2f, c + Offset(cos(m), sin(m)) * (q * 0.7f)) }
        plot.ink.arc(c, q * 0.6f, from, by, q * 0.4f) } }
/** The knuckle on top of a corner. */
internal fun DrawScope.knob(plot: Plot, v: P, tight: Boolean, w: Dp = 9.dp, steel: Color = Hue.steel, alpha: Float = 1f, grip: Boolean = false) { val c = plot.at(v); val t = w.toPx(); if (grip) { drawCircle(Color.White.copy(alpha = 0.38f), t * 1.9f, c); drawCircle(Color.White.copy(alpha = 0.7f), t * 1.9f, c, style = Stroke(1.5.dp.toPx())) }
    drawCircle(lerp(steel, Color.Black, 0.5f).copy(alpha = alpha), t * 0.92f, c); drawCircle((if (tight) Hue.brass else Hue.cream).copy(alpha = alpha), t * 0.62f, c); drawCircle(lerp(steel, Color.Black, 0.5f).copy(alpha = alpha), t * 0.22f, c); plot.ink.dot(c, t) }
/** The whole frame: plates under poles under knuckles. */
internal fun DrawScope.frame(plot: Plot, ps: List<P>, tight: Set<Part>, w: Dp = 9.dp, steel: Color = Hue.steel, alpha: Float = 1f, grips: Boolean = false) {
    for (i in 0..2) hinge(plot, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], Part.corner(i) in tight, w, steel, alpha)
    for (i in 0..2) pole(plot, ps[(i + 1) % 3], ps[(i + 2) % 3], Part.entries[i] in tight, w, steel, alpha)
    for (i in 0..2) knob(plot, ps[i], Part.corner(i) in tight, w, steel, alpha, grips) }

/** Striped cloth of any shape, already cut. Made once for its place; drawing it makes nothing new. */
internal class Cloth(ps: List<Offset>, private val gap: Float, private val one: Color = Hue.rose, private val two: Color = Color(0xFFFFF1DC), along: Offset? = null) { val path = Path().apply { ps.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    private val box = path.getBounds(); private val d = unit(along ?: ps.indices.map { ps[(it + 1) % ps.size] - ps[it] }.maxBy { it.getDistance() }).let { Offset(-it.y, it.x) }; private val lines = ArrayList<Offset>(); private val edge = Stroke(2.dp.value * gap / 9, join = StrokeJoin.Round)
    init { val c = box.center; val r = (box.bottomRight - box.topLeft).getDistance() / 2 + gap; val n = Offset(-d.y, d.x); var x = -(floor(r / (2 * gap)) * 2 * gap); while (x <= r) { lines += c + n * x - d * r; lines += c + n * x + d * r; x += 2 * gap } }
    fun draw(s: DrawScope, alpha: Float = 1f) = with(s) { clipPath(path) { drawRect(two.copy(alpha = alpha), box.topLeft, box.size); for (i in lines.indices step 2) drawLine(one.copy(alpha = alpha), lines[i], lines[i + 1], gap) }; drawPath(path, lerp(one, Color.Black, 0.45f).copy(alpha = 0.7f * alpha), style = edge) } }

/** The bus from above: marigold, with a roof rack that carries [load] (0 to 1) of the poles. */
internal fun DrawScope.bus(at: Offset, u: Float, load: Float) { val l = 74 * u; val h = 34 * u; val o = at - Offset(l / 2, h / 2)
    drawRoundRect(Color.Black.copy(alpha = 0.2f), o + Offset(2 * u, 5 * u), Size(l, h), CornerRadius(9 * u)); for (x in listOf(0.18f, 0.78f)) for (y in 0..1) drawRoundRect(Hue.dark, o + Offset(l * x - 6 * u, if (y == 0) -2.5f * u else h - 2.5f * u), Size(12 * u, 5 * u), CornerRadius(2 * u))
    drawRoundRect(Color(0xFFB87206), o, Size(l, h), CornerRadius(9 * u)); drawRoundRect(Hue.bus, o + Offset(1.5f * u, 1.5f * u), Size(l - 3 * u, h - 3 * u), CornerRadius(8 * u)); drawRoundRect(Color(0xFF27424E), o + Offset(l - 14 * u, 4 * u), Size(8 * u, h - 8 * u), CornerRadius(3 * u)); drawLine(Color(0x99FFFFFF), o + Offset(l - 11 * u, 8 * u), o + Offset(l - 9 * u, h * 0.5f), 1.6f * u, StrokeCap.Round)
    for (k in 0..3) drawLine(Color(0xFF8A5503), o + Offset((9 + 14 * k) * u, 6 * u), o + Offset((9 + 14 * k) * u, h - 6 * u), 1.8f * u, StrokeCap.Round); for (y in 0..1) drawLine(Color(0xFF8A5503), o + Offset(6 * u, if (y == 0) 6 * u else h - 6 * u), o + Offset(54 * u, if (y == 0) 6 * u else h - 6 * u), 1.8f * u, StrokeCap.Round)
    if (load > 0) for (k in 0..2) { val y = o.y + (11 + 6 * k) * u; drawLine(Hue.deep.copy(alpha = load), Offset(o.x + (4 + 3 * k) * u, y), Offset(o.x + (58 - 5 * k) * u, y), 4.4f * u, StrokeCap.Round); drawLine(Hue.steel.copy(alpha = load), Offset(o.x + (4 + 3 * k) * u, y), Offset(o.x + (58 - 5 * k) * u, y), 3 * u, StrokeCap.Round) } }

/** The fair from above: raked rings, tent tops in the corners, a string of flags. All made once. */
@Composable internal fun FairGround(modifier: Modifier = Modifier, flags: Boolean = true) = Box(modifier.fillMaxSize().drawWithCache { val r = Random(4); val u = 1.dp.toPx(); val dots = List(90) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }; val hues = listOf(Color(0xFFD94C62), Color(0xFFFFF4DC), Color(0xFF12717A), Color(0xFFF4A81D)); val rope = Path(); val cut = hues.map { Path() }; val n = 13; var last = Offset.Zero
    for (i in 0..n) { val x = size.width * i / n; val y = (6 + 13 * sin(PI * i / n * 3).let { it * it }).toFloat() * u; if (i == 0) rope.moveTo(x, y) else rope.lineTo(x, y); if (i > 0) cut[i % 4].apply { val a = last + (Offset(x, y) - last) * 0.15f; val b = last + (Offset(x, y) - last) * 0.85f; moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo((a.x + b.x) / 2, (a.y + b.y) / 2 + 17 * u); close() }; last = Offset(x, y) }
    onDrawBehind { for (k in 1..7) drawCircle(Color.White.copy(alpha = 0.14f - 0.017f * k), k * 46 * u, Offset(size.width * 0.5f, size.height * 0.56f), style = Stroke(5 * u)); dots.forEachIndexed { i, o -> drawCircle(if (i % 3 == 0) Color(0x33FFFFFF) else Color(0x1F6B3A12), (1f + i % 4 * 0.5f) * u, o) }
        tent(Offset(size.width + 14 * u, size.height - 62 * u), 46 * u, hues[0], hues[1]); tent(Offset(-14 * u, size.height * 0.4f), 38 * u, hues[2], hues[1])
        if (flags) { drawPath(rope, Color(0x99603A18), style = Stroke(1.6f * u)); cut.forEachIndexed { i, p -> drawPath(p, hues[i]) } } } })
internal fun DrawScope.tent(c: Offset, r: Float, one: Color, two: Color) { drawCircle(Color(0x26000000), r, c + Offset(0f, r * 0.09f)); for (k in 0 until 12) drawArc(if (k % 2 == 0) one else two, k * 30f, 30f, true, c - Offset(r, r), Size(2 * r, 2 * r)); drawCircle(lerp(one, Color.Black, 0.3f), r * 0.1f, c) }

/** Middle of a figure. */
internal val List<P>.middle get() = centroid(this)
internal fun List<P>.moved(by: P) = map { it + by }
/** "8 and 5", "8, 5 and 7". */
internal fun listed(l: List<String>) = if (l.size < 2) l.joinToString("") else l.dropLast(1).joinToString(", ") + " and " + l.last()
/** One rung up a ladder of notes. */
internal fun org.navgurukul.geometry.kit.Sounds.rung(k: Int) = note(330.0 * Math.pow(2.0, k / 6.0))
internal val COUNT = listOf("no", "one", "two", "three", "four", "five", "six")
