package org.navgurukul.geometry.g05

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** A white salt flat just before the sun: cool above, warm below, brass and two inks. */
internal object Dawn {
    val ink = Color(0xFF22313D); val soft = Color(0xFF52636F); val glow = Color(0xFF8A4B00)
    val high = Color(0xFFD3E0EA); val low = Color(0xFFF9E3D2); val ground = Brush.verticalGradient(listOf(high, Color(0xFFECEBEA), low))
    val mist = Color(0xFFF1F5F8); val shade = Color(0xFFC9D7E2)
    val road = Color(0xFF6A7D8C); val roadEdge = Color(0xFF4B5C69); val dash = Color(0xFFDCE6EC)
    val sand = Color(0xFFD8C1AB); val rut = Color(0xFF80614C)
    val brass = Color(0xFFC48D2C); val brassLight = Color(0xFFF8DE98); val brassDark = Color(0xFF6B470E)
    val one = Color(0xFF0B7580); val two = Color(0xFFC2452A); val gap = Color(0xFFD61F69)
    val paper = Color(0xFFFFFCF5)
    /** The ink of a kind of corner. The second kind always carries stripes as well. */
    fun kind(k: Int) = if (k == 0) one else two
}

// ------------------------------------------------------------------------------------------------ directions and views

internal const val RADF = (PI / 180).toFloat()
/** One step in direction [deg], anticlockwise from the right, on a screen whose y goes down. */
internal fun ray(deg: Double) = Offset(cos(deg * RADF).toFloat(), -sin(deg * RADF).toFloat())
internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal infix fun Offset.dot(o: Offset) = x * o.x + y * o.y
internal fun dirOf(o: Offset) = norm(atan2(-o.y, o.x) * 180.0 / PI)
/** The short way from one direction to another, −180 to 180. */
internal fun step(from: Double, to: Double): Double = norm(to - from).let { if (it > 180) it - 360 else it }
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: Double, b: Double, k: Float) = a + (b - a) * k
internal fun ramp(x: Float, a: Float, b: Float): Float { val k = ((x - a) / (b - a)).coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

/** What part of the land is on screen: its middle, and pixels to a metre. */
internal class View(val mid: P, val k: Float) {
    fun plot(size: Size): Plot { val h = P(size.width / 2.0 / k, size.height / 2.0 / k); return Plot(Rect(Offset.Zero, size), Span(mid - h, mid + h)) }
    companion object {
        /** Everything in [ps] with [pad] pixels round it. */
        fun of(ps: List<P>, size: Size, pad: Float): View { val s = Span.of(ps); return View(s.mid, min((size.width - 2 * pad) / max(s.w, 1e-6), (size.height - 2 * pad) / max(s.h, 1e-6)).toFloat()) }
        /** From [a] to [b] as from a rising balloon: what matters stays in sight all the way. */
        fun fly(a: View, b: View, z: Float): View { if (z <= 0f) return a; if (z >= 1f) return b; val k = a.k * (b.k / a.k).pow(z); val w = if (abs(b.k / a.k - 1) < 0.01f) z else (1 / k - 1 / a.k) / (1 / b.k - 1 / a.k); return View(a.mid + (b.mid - a.mid) * w.toDouble(), k) }
    }
}

/**
 * A number that springs to where it is sent, or walks there at an even pace. [goal] is where it is going, [at] where it is drawn.
 */
@Stable
internal class Ease(start: Double, private val scope: CoroutineScope, private val still: Boolean) {
    private val a = Animatable(start.toFloat(), 0.001f); private var job: Job? = null
    var goal by mutableStateOf(start); private set
    val at get() = a.value.toDouble()
    val f get() = a.value
    val busy get() = a.isRunning
    fun to(v: Double, damp: Float = 0.62f, stiff: Float = 420f, then: () -> Unit = {}) { goal = v; job?.cancel(); job = scope.launch { if (still) a.snapTo(v.toFloat()) else a.animateTo(v.toFloat(), spring(damp, stiff, 0.001f)); then() } }
    fun walk(v: Double, ms: Int = 900, then: () -> Unit = {}) { goal = v; job?.cancel(); job = scope.launch { if (still) a.snapTo(v.toFloat()) else a.animateTo(v.toFloat(), tween(ms, easing = FastOutSlowInEasing)); then() } }
    fun set(v: Double) { goal = v; job?.cancel(); job = scope.launch { a.snapTo(v.toFloat()) } }
}
@Composable internal fun rememberEase(start: Double, still: Boolean, vararg key: Any?): Ease { val s = rememberCoroutineScope(); return remember(*key) { Ease(start, s, still) } }

/**
 * How a road and two tracks over it should lie, from the look the app asks for. The road stays within [most] degrees of upright, so that left and right mean something.
 * Give back what was drawn with [lookOf].
 */
internal fun Stage.bearing(t1: Double, t2: Double = t1, most: Double = 42.0): Double { val z = zed(90.0, t1, t2); val f = pose().posing(z, rng, closed = false); val b = (f(z[2]) - f(z[1])).dir
    val up = if (b > 180) b - 180 else b; return if (up in 90 - most..90 + most) up else 90 + most * (0.35 + 0.65 * rng.nextDouble()) * if (up > 90) 1 else -1 }
private fun zed(b: Double, t1: Double, t2: Double): List<P> { val c = P.polar(4.0, b); return listOf(P.polar(3.0, b + t1), P.O, c, c + P.polar(3.0, b + t2 + 180)) }
internal fun lookOf(bearing: Double, t1: Double, t2: Double = t1, marked: Boolean = true, others: Int = 0) = Look.of(zed(bearing, t1, t2), marked = if (marked) 1.0 else 0.0, others = others, closed = false)

// ------------------------------------------------------------------------------------------------ drawing the land

/** One path for every small shape: emptied, filled and drawn at once, so that no path is made on a frame. */
internal val NIB = Path()
internal inline fun shaped(fill: Path.() -> Unit): Path { NIB.rewind(); NIB.fill(); return NIB }
private val DASHES = HashMap<Long, PathEffect>()
/** Dashes of [on] pixels with [off] between them, made once for each size. */
internal fun dashes(on: Float, off: Float): PathEffect = DASHES.getOrPut((on.toRawBits().toLong() shl 32) or (off.toRawBits().toLong() and 0xffffffffL)) { PathEffect.dashPathEffect(floatArrayOf(on, off)) }

/** Where a line through [c] in direction [d] enters and leaves the picture, in pixels along it. */
internal fun DrawScope.within(c: Offset, d: Offset, m: Float = 24f): Pair<Float, Float>? { var from = -1e7f; var to = 1e7f
    for (i in 0..1) { val s = if (i == 0) c.x else c.y; val v = if (i == 0) d.x else d.y; val hi = (if (i == 0) size.width else size.height) + m; if (abs(v) < 1e-6f) { if (s < -m || s > hi) return null } else { val p = (-m - s) / v; val q = (hi - s) / v; from = max(from, min(p, q)); to = min(to, max(p, q)) } }
    return if (to > from) from to to else null }

/**
 * A line of the learner's world through [c], running [left] pixels in direction [deg] and [right] pixels the other way; null runs out of the picture.
 * [thin] makes it finer, for a view from high up.
 */
internal fun DrawScope.lane(skin: Skin, c: Offset, deg: Double, u: Float, left: Float? = null, right: Float? = null, thin: Float = 1f, alpha: Float = 1f, lit: Float = 0f) {
    val d = ray(deg); val (from, to) = within(c, d) ?: return; val a = max(from, -(right ?: 1e7f)); val b = min(to, left ?: 1e7f); if (b <= a) return
    val n = Offset(d.y, -d.x); val p = c + d * a; val q = c + d * b; val round = StrokeCap.Round
    if (lit > 0f) drawLine(Color(0xFFFFC23D).copy(alpha = 0.55f * lit * alpha), p, q, 22 * u * thin, round)
    fun each(every: Float, from0: Float, draw: (Offset) -> Unit) { var s = kotlin.math.ceil((a - from0) / every) * every + from0; var guard = 0; while (s < b && guard++ < 400) { draw(c + d * s); s += every } }
    when (skin) {
        Skin.TRACKS -> { drawLine(Dawn.sand.copy(alpha = 0.92f * alpha), p, q, 11 * u * thin, round); for (s in -1..1 step 2) drawLine(Dawn.rut.copy(alpha = alpha), p + n * (3.6f * u * thin * s), q + n * (3.6f * u * thin * s), 2.1f * u * thin, round); if (thin > 0.7f) each(15 * u, 7 * u) { drawCircle(Dawn.rut.copy(alpha = 0.45f * alpha), 1.3f * u, it) } }
        Skin.LANES -> drawLine(Color.White.copy(alpha = alpha), p, q, 4.6f * u * thin, round)
        Skin.ROWS -> { drawLine(Color(0xFF6E4A2C).copy(alpha = alpha), p, q, 9 * u * thin, round); drawLine(Color(0xFF3F8F2F).copy(alpha = alpha), p, q, 2.6f * u * thin, round); if (thin > 0.7f) { var i = 0; each(11 * u, 0f) { val s = if (i++ % 2 == 0) 1f else -1f; drawOval(Color(0xFF5DB03A).copy(alpha = alpha), it + n * (3f * u * s) - Offset(3.4f * u, 2.6f * u), Size(6.8f * u, 5.2f * u)) } } }
        Skin.BAYS -> { drawLine(Color(0xFFFFD34D).copy(alpha = alpha), p, q, 5f * u * thin, round) }
        Skin.STRIPES -> drawLine(Color(0xFF2B3A8C).copy(alpha = alpha), p, q, 6.5f * u * thin, round)
        Skin.SHELVES -> { drawLine(Color(0xFF5C381C).copy(alpha = alpha), p + Offset(0f, 1.6f * u), q + Offset(0f, 1.6f * u), 10 * u * thin, StrokeCap.Butt); drawLine(Color(0xFFC98B4E).copy(alpha = alpha), p, q, 8 * u * thin, StrokeCap.Butt); drawLine(Color(0xFFE6B57C).copy(alpha = alpha), p - n * (2.2f * u * thin), q - n * (2.2f * u * thin), 1.6f * u * thin, StrokeCap.Butt) }
    } }
/** The line that crosses the others: a road, a kerb, a ladder. */
internal fun DrawScope.crossing(skin: Skin, c: Offset, deg: Double, u: Float, thin: Float = 1f, alpha: Float = 1f) { val d = ray(deg); val (a, b) = within(c, d) ?: return; val n = Offset(d.y, -d.x); val p = c + d * a; val q = c + d * b
    fun line(color: Color, w: Float, off: Float = 0f, dash: Boolean = false) { val o = n * (off * u * thin); val ink = color.copy(alpha = color.alpha * alpha); if (!dash) { drawLine(ink, p + o, q + o, w * u * thin, StrokeCap.Butt); return }
        var s = kotlin.math.floor(a / (17 * u)) * 17 * u; var guard = 0; while (s < b && guard++ < 400) { val e = min(s + 9 * u, b); if (e > a) drawLine(ink, c + d * max(s, a) + o, c + d * e + o, w * u * thin, StrokeCap.Butt); s += 17 * u } } // the dashes lie on the road: they do not swim when the view moves
    when (skin) { Skin.TRACKS -> { line(Dawn.roadEdge, 15f); line(Dawn.road, 12.4f); line(Dawn.dash, 1.7f, dash = true) }
        Skin.LANES -> { line(Color(0xFF7A1F14), 8f); line(Color(0xFFFFE08A), 6f) }
        Skin.ROWS -> { line(Color(0xFF7A5434), 14f); line(Color(0xFF4C9BC4), 9.5f); line(Color(0xFFB5DDF0), 1.4f, dash = true) }
        Skin.BAYS -> { line(Color(0xFF20262C), 13f); line(Color(0xFFB9BFC4), 10.5f); line(Color(0xFFE6E9EB), 1.6f, -3.6f) }
        Skin.STRIPES -> { line(Color(0xFF8A6A1E), 14f); line(Color(0xFFF3D47B), 11.5f); line(Color(0xFF8A6A1E), 1f, -3.4f, true) }
        Skin.SHELVES -> { var s = kotlin.math.ceil(a / (17 * u)) * 17 * u + 8 * u; var guard = 0; while (s < b && guard++ < 300) { val m = c + d * s; drawLine(Color(0xFF7D8A93).copy(alpha = alpha), m - n * (6 * u * thin), m + n * (6 * u * thin), 2.6f * u * thin); s += 17 * u }; for (o in listOf(-6.5f, 6.5f)) { line(Color(0xFF4F5B63), 4f, o); line(Color(0xFFB9C6CE), 2f, o) } } } }
private val GROUNDS = Skin.entries.associateWith { when (it) { Skin.TRACKS -> Dawn.ground; Skin.LANES -> Brush.verticalGradient(listOf(Color(0xFFC2573F), Color(0xFFAA4431))); Skin.ROWS -> Brush.verticalGradient(listOf(Color(0xFFC79A6B), Color(0xFFB08152)))
    Skin.BAYS -> Brush.verticalGradient(listOf(Color(0xFF56616B), Color(0xFF454E57))); Skin.STRIPES -> Brush.verticalGradient(listOf(Color(0xFFFBF4E4), Color(0xFFF2E6CD))); Skin.SHELVES -> Brush.verticalGradient(listOf(Color(0xFFDCE8DC), Color(0xFFC6D8CB))) } }
internal val Skin.ground: Brush get() = GROUNDS.getValue(this)
internal val Skin.dark get() = this == Skin.LANES || this == Skin.BAYS
internal val Skin.words get() = if (dark) Color(0xFFFFF8EE) else Dawn.ink
internal val Skin.glows get() = if (dark) Color(0xFFFFE08A) else Dawn.glow

/** Where on the line through [c] an arrow is seen: [prefer] pixels along if that is inside the picture and clear of the corner, otherwise near an edge. */
internal fun DrawScope.perch(c: Offset, deg: Double, prefer: Float, u: Float): Offset { val (a, b) = within(c, ray(deg), -22 * u) ?: return c + ray(deg) * prefer; val s = prefer.coerceIn(a, b); return c + ray(deg) * (if (abs(s) >= 30 * u) s else if (prefer < 0) b else a) }

/** The same number of arrowheads on lines says: promised never to meet. They point one way on all of them. */
internal fun DrawScope.promise(at: Offset, deg: Double, u: Float, skin: Skin = Skin.TRACKS, alpha: Float = 1f) { val d = ray(if (norm(deg - 83.7) < 180) deg - 180 else deg); val n = Offset(d.y, -d.x); val t = at + d * (5 * u); val k = 9f * u
    for ((c, w) in listOf((if (skin.dark) Color(0xFF20262C) else Color.White) to 7.5f, (if (skin.dark) Color(0xFF8FE3FF) else Color(0xFF1B4FC4)) to 3.6f)) drawPath(shaped { moveTo(t.x - d.x * k + n.x * k * 0.75f, t.y - d.y * k + n.y * k * 0.75f); lineTo(t.x, t.y); lineTo(t.x - d.x * k - n.x * k * 0.75f, t.y - d.y * k - n.y * k * 0.75f) }, c.copy(alpha = alpha), style = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

/** A corner filled with its ink. Kind 1 corners are striped as well, so nobody has to go by colour. */
internal fun DrawScope.fan(at: Offset, from: Double, by: Double, r: Float, kind: Int, u: Float, color: Color = Dawn.kind(kind), alpha: Float = 1f, stripes: Boolean = kind == 1) { if (abs(by) < 0.05 || alpha <= 0.01f) return
    val box = Size(r * 2, r * 2); val tl = at - Offset(r, r); drawArc(color.copy(alpha = 0.30f * alpha), -from.toFloat(), -by.toFloat(), true, tl, box)
    if (stripes) { val n = max(2, (abs(by) / 11).toInt()); for (i in 0 until n) { val d = ray(from + by * (i + 0.5) / n); drawLine(color.copy(alpha = 0.55f * alpha), at + d * (r * 0.42f), at + d * (r * 0.92f), 1.8f * u, StrokeCap.Round) } }
    drawArc(color.copy(alpha = alpha), -from.toFloat(), -by.toFloat(), false, tl, box, style = Stroke(2.6f * u)) }
/** The bare part of a corner that something else did not fill. */
internal fun DrawScope.bare(at: Offset, from: Double, by: Double, r: Float, u: Float, alpha: Float = 1f) { if (abs(by) < 0.05) return; val n = max(1, (abs(by) / 2.2).toInt()); drawArc(Dawn.gap.copy(alpha = 0.28f * alpha), -from.toFloat(), -by.toFloat(), true, at - Offset(r, r), Size(r * 2, r * 2))
    for (i in 0..n) { val d = ray(from + by * i / n); drawLine(Dawn.gap.copy(alpha = 0.9f * alpha), at + d * (r * 0.30f), at + d * r, 1.5f * u, StrokeCap.Round) } }

private val LAMP = Color(0xFFFFE9AE)
/** Words on a small lit plate. */
internal fun DrawScope.plate(set: GeoSetter, text: String, at: Offset, size: Float = 19f, fill: Color = LAMP, edge: Color = Dawn.brassDark, ink: Color = Dawn.ink, alpha: Float = 1f) { if (text.isEmpty() || alpha <= 0.02f) return
    val b = set.set(text, display(size.sp, ink.copy(alpha = alpha))); val w = b.w + 13.dp.toPx(); val h = b.h + 11.dp.toPx(); val c = Offset(at.x.coerceIn(w / 2 + 2, max(w / 2 + 2, this.size.width - w / 2 - 2)), at.y.coerceIn(h / 2 + 2, max(h / 2 + 2, this.size.height - h / 2 - 2))); val o = c - Offset(w / 2, h / 2)
    drawRoundRect(fill.copy(alpha = fill.alpha * alpha), o, Size(w, h), CornerRadius(h * 0.36f)); if (edge.alpha > 0f) drawRoundRect(edge.copy(alpha = edge.alpha * alpha), o, Size(w, h), CornerRadius(h * 0.36f), style = Stroke(1.6.dp.toPx())); b.draw(this, c - Offset(b.w / 2, b.h / 2)) }
/** The number of a narrow gap, whose open side runs along [edge]. It stands beside that side, [way] round from it (1 anticlockwise, -1 clockwise): never over the arm, the track or the gap itself. */
internal fun DrawScope.gapPlate(set: GeoSetter, deg: Double, at: Offset, edge: Double, way: Int, u: Float, alpha: Float = 1f) = plate(set, "${neat(abs(deg))}°", at + ray(edge) * (70 * u) + ray(edge + 90 * way) * (31 * u), 19f, Dawn.gap, Color.Transparent, Color.White, alpha)
/** How far out in a corner of [deg] degrees a plate must sit to stay between its sides. */
internal fun seat(deg: Double, u: Float, half: Float = 24f, least: Float = 50f, most: Float = 100f) = (half / sin(abs(deg).coerceAtMost(180.0) * PI / 360).toFloat()).coerceIn(least, most) * u

/** How far out the arc of a corner of [deg] degrees is drawn: a narrow corner further out, or the lines themselves would cover it. */
internal fun arc(deg: Double, u: Float) = seat(deg, u, 16f, 38f, 60f)

/**
 * The keeper: two flat brass arms on one stiff hinge. [road] and [arm] are where its arms point; [k1] and [k2] stretch them (below 0: through the hinge and out on the other side). [knob] shows where to pull.
 */
internal fun DrawScope.keeper(at: Offset, road: Double, arm: Double, u: Float, long: Float = 76f, k1: Float = 1f, k2: Float = 1f, alpha: Float = 1f, knob: Boolean = false, held: Boolean = false) {
    fun blade(deg: Double, k: Float) { val d = ray(deg) * (if (k < 0) -1f else 1f); val l = long * u * abs(k); val n = Offset(d.y, -d.x)
        fun spot(s: Float, w: Float) = at + d * s + n * (w * u)
        val p = shaped { spot(0f, 6f).let { moveTo(it.x, it.y) }; spot(l - 5 * u, 4f).let { lineTo(it.x, it.y) }; spot(l, 0f).let { lineTo(it.x, it.y) }; spot(l - 5 * u, -4f).let { lineTo(it.x, it.y) }; spot(0f, -6f).let { lineTo(it.x, it.y) }; close() }
        translate(0f, 2.5f * u) { drawPath(p, Color.Black.copy(alpha = 0.20f * alpha)) }; drawPath(p, Dawn.brass.copy(alpha = alpha)); drawLine(Dawn.brassLight.copy(alpha = alpha), at + d * (12 * u) - Offset(0f, 0f), at + d * (l - 9 * u), 2.6f * u, StrokeCap.Round); drawPath(p, Dawn.brassDark.copy(alpha = alpha), style = Stroke(1.5f * u, join = StrokeJoin.Round)) }
    blade(road, k1); blade(arm, k2)
    if (knob) { val e = at + ray(arm) * (long * u * k2); drawCircle(Dawn.brass.copy(alpha = if (held) 0.45f else 0.25f), (if (held) 25 else 21) * u, e); drawCircle(Color.White, 13 * u, e); drawCircle(Dawn.brass, 10.5f * u, e); drawCircle(Dawn.brassLight, 4.5f * u, e) }
    drawCircle(Dawn.brassDark.copy(alpha = alpha), 10 * u, at); drawCircle(Dawn.brassLight.copy(alpha = alpha), 8 * u, at); drawCircle(Dawn.brassDark.copy(alpha = alpha), 3 * u, at) }
/** A soft ring that says "take this". */
internal fun DrawScope.beckon(at: Offset, u: Float, t: Float, color: Color = Dawn.brass) { val k = (t * 0.55f) % 1f; drawCircle(color.copy(alpha = 0.55f * (1 - k)), (15 + 20 * k) * u, at, style = Stroke(2.4f * u)) }

/** A small cart from above, two bullocks in front, going the way [deg]. */
internal fun DrawScope.cart(at: Offset, deg: Double, u: Float, color: Color = Dawn.two, alpha: Float = 1f) { val d = ray(deg); val n = Offset(d.y, -d.x)
    fun p(s: Float, w: Float) = at + d * (s * u) + n * (w * u)
    fun c(k: Color) = k.copy(alpha = alpha)
    drawLine(c(Color(0x55000000)), p(-6f, 0f) + Offset(0f, 2 * u), p(6f, 0f) + Offset(0f, 2 * u), 13 * u, StrokeCap.Round); for (s in -1..1 step 2) drawLine(c(Dawn.ink), p(-5f, 6.6f * s), p(3f, 6.6f * s), 2.6f * u, StrokeCap.Round); drawLine(c(Color(0xFF8A5A2B)), p(-6.5f, 0f), p(4.5f, 0f), 9.5f * u, StrokeCap.Square); drawLine(c(color), p(-5f, 0f), p(3f, 0f), 6.5f * u, StrokeCap.Square); drawLine(c(Color(0xFF8A5A2B)), p(5f, 0f), p(13f, 0f), 1.6f * u)
    for (s in -1..1 step 2) { drawLine(c(Color(0xFFFFFFFF)), p(9f, 3.1f * s), p(14.5f, 3.1f * s), 4.4f * u, StrokeCap.Round); drawCircle(c(Color(0xFF7A675A)), 1.9f * u, p(17f, 3.1f * s)) } }
/** A little flag, planted where someone says the tracks meet. */
internal fun DrawScope.flag(at: Offset, u: Float, color: Color = Dawn.gap, alpha: Float = 1f, wave: Float = 0f) { val top = at - Offset(0f, 34 * u); drawOval(Color.Black.copy(alpha = 0.18f * alpha), at - Offset(7 * u, 2.5f * u), Size(14 * u, 5 * u)); drawLine(Dawn.ink.copy(alpha = alpha), at, top, 2.6f * u, StrokeCap.Round); val s = sin(wave * 2.2f) * 2 * u
    drawPath(shaped { moveTo(top.x, top.y); quadraticTo(top.x + 11 * u, top.y + 2 * u + s, top.x + 23 * u, top.y + 6 * u - s); quadraticTo(top.x + 11 * u, top.y + 10 * u + s, top.x, top.y + 15 * u); close() }, color.copy(alpha = alpha)) }

// ------------------------------------------------------------------------------------------------ mist

/** A clear place in the mist: its middle and how far round, in pixels. */
internal class Clear(val at: Offset, val r: Float)
/** Mist over everything below it, but for some clear places. [thick] from 0 (gone) to 1. It drifts while [t] runs. */
@Composable
internal fun Mist(thick: () -> Float, t: () -> Float, modifier: Modifier = Modifier, color: Color = Dawn.mist, shade: Color = Dawn.shade, holes: DrawScope.() -> List<Clear>) { val puff = remember(shade) { Brush.radialGradient(listOf(shade.copy(alpha = 0.75f), shade.copy(alpha = 0f)), Offset.Zero, 1f) }; val open = remember { Brush.radialGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent, center = Offset.Zero, radius = 1f) }
    Canvas(modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) { val a = thick(); if (a <= 0.01f) return@Canvas; val s = t(); val d = density
        drawRect(color.copy(alpha = MIST * a))
        for (i in 0 until 9) { val x = size.width * (((i * 0.37f + 0.02f * sin(s * 0.21f + i)) % 1f) * 1.2f - 0.1f); val r = min((64 + 13 * (i % 4)) * d, size.height * 0.4f); val y = r * 0.64f + (size.height - r * 1.28f) * ((i * 0.23f + 0.07f + 0.012f * cos(s * 0.17f + i * 2)) % 1f); translate(x, y) { scale(r * 1.7f, r * 0.62f, Offset.Zero) { drawCircle(puff, 1f, Offset.Zero, alpha = 0.8f * a) } } }
        for (h in holes()) { val r = h.r * (1f + 0.02f * sin(s * 0.8f + h.at.x)); translate(h.at.x, h.at.y) { scale(r, r, Offset.Zero) { drawCircle(open, 1f, Offset.Zero, blendMode = BlendMode.DstOut) } } } } }

// ------------------------------------------------------------------------------------------------ the frame round every scene

/** What a scene is about, for tests that play it. */
internal val Shown = SemanticsPropertyKey<Any>("Shown")
internal fun SemanticsPropertyReceiver.shows(what: Any) { this[Shown] = what }

/** How much the thickest mist hides. */
private const val MIST = 0.965f
/** Words on top (their place never changes size, or the scene would jump under a finger), then the scene in all the room that is left, then what a thumb can press. */
@Composable
internal fun Vale(say: String, more: String? = null, ground: Brush = Dawn.ground, ink: Color = Dawn.ink, glow: Color = Dawn.glow, lines: Int = 3, /** The words are short enough to stand on three lines with big letters too: the picture gets the room. */ tight: Boolean = false, foot: Dp = 0.dp, fog: (() -> Float)? = null, mist: Color = Dawn.mist, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(w: Dp, h: Dp) -> Unit) {
    val big = LocalDensity.current.fontScale
    fun Modifier.misted() = if (fog == null) this else drawBehind { drawRect(mist.copy(alpha = MIST * fog())) }
    Column(Modifier.fillMaxSize().background(ground), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().misted().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 2.dp).testTag("words").heightIn(min = ((if (lines <= 1) 30 else if (lines == 2) 54 else if (big > 1.15f && !tight) 111 else 80) * big).dp) /* big letters break into more lines */.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold).copy(lineBreak = LineBreak.Paragraph), glow = glow)
            if (more != null) Say(more, style = sans(16.sp, ink.copy(alpha = 0.86f), FontWeight.Medium).copy(lineBreak = LineBreak.Paragraph), glow = glow) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), Alignment.Center) { scene(maxWidth, maxHeight) }
        Column(Modifier.fillMaxWidth().misted().padding(start = 14.dp, end = 14.dp, bottom = 12.dp).heightIn(min = if (big > 1.15f) foot * 1.12f else foot), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Row2(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier, Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically, content = content)
/** Big letters: buttons then give up their side room, so that three still fit in a row. */
@Composable private fun roomy() = LocalDensity.current.fontScale > 1.15f
/** The main button. While it waits it is a pale outline, and the words above say for what. */
@Composable internal fun Go(text: String, on: Boolean = true, dark: Boolean = false, small: Boolean = false, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 54.dp).widthIn(min = if (small || roomy()) 96.dp else 140.dp), color = if (on) Ella.purple else if (dark) Color(0x26FFFFFF) else Color(0x18203040), shape = RoundedCornerShape(28.dp), border = if (on && dark) Color(0x66FFFFFF) else null, enabled = on) {
    T(text, sans(20.sp, if (on) Ella.white else if (dark) Color(0xB3FFFFFF) else Dawn.ink.copy(alpha = 0.55f), FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = if (small || roomy()) 13.dp else 24.dp, vertical = 12.dp)) }
/** A choice on a card. */
@Composable internal fun Card(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Float = 17f, says: String? = null, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 52.dp).widthIn(min = 56.dp).let { if (says != null) it.semantics { contentDescription = says } else it }, color = if (picked) Color(0xFFFFE3A1) else if (on) Dawn.paper else Dawn.paper.copy(alpha = 0.6f), shape = RoundedCornerShape(16.dp), border = if (picked) Dawn.brassDark else Color(0x33203040), borderWidth = if (picked) 2.dp else 1.dp, enabled = on) {
    Say(text, Modifier.padding(horizontal = 11.dp, vertical = 9.dp), sans(size.sp, Dawn.ink, if (picked) FontWeight.Bold else FontWeight.SemiBold, TextAlign.Center), Dawn.glow) }
/** A line of symbols that came out of what was just done. */
@Composable internal fun Sum(text: String, size: Float = 23f, dark: Boolean = false) = Box(Modifier.heightIn(min = 44.dp).background(if (dark) Color(0x33FFFFFF) else Color(0xE6FFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 7.dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.Center) { Say(text, style = display(size.sp, if (dark) Color(0xFFFFF8EE) else Dawn.ink), glow = if (dark) Color(0xFFFFE08A) else Dawn.glow) }
