package org.navgurukul.geometry.g13

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// The look of this topic: seas, sweets, turf, stone yards and tiles, the foam fans that carry the idea, and the buttons.

internal object Hue {
    val ink = Color(0xFF10314A); val foamEdge = Color(0xFF2B7F98); val coral = Color(0xFFD8432B); val coralWash = Color(0xFFFFD9CF); val sand = Color(0xFFF3D797); val sandDeep = Color(0xFFB9863B)
    val gold = Color(0xFFFFC43D); val leaf = Color(0xFF2E7D4F); val good = Color(0xFF1E7A46); val pale = Color(0xFFFFFFFF)
}
/** A place: the colours of its ground, of its words and of the words that stand out. */
internal enum class Ground(val top: Color, val low: Color, val ink: Color, val glow: Color) {
    SEA(Color(0xFFDDF5F0), Color(0xFF5FC0CC), Color(0xFF10314A), Color(0xFFA83316)), OIL(Color(0xFFFFE6A3), Color(0xFFFFCF5E), Color(0xFF3A2413), Color(0xFFA3123B)), MARBLE(Color(0xFFFBF0EE), Color(0xFFEBD5D2), Color(0xFF3A2016), Color(0xFF9A3B00)),
    TURF(Color(0xFFC9EBAF), Color(0xFF86C96D), Color(0xFF153A1E), Color(0xFFA40E5B)), YARD(Color(0xFFE4E3F1), Color(0xFFBDBBD8), Color(0xFF27244A), Color(0xFF9C3A14)), SHOP(Color(0xFFF7F8FB), Color(0xFFDCE3F0), Color(0xFF17285A), Color(0xFF0E6E6E)), NIGHT(Color(0xFF141B3D), Color(0xFF2B2F63), Color(0xFFF4F1FF), Color(0xFFFFD36B)), DAWN(Color(0xFFFFE0C2), Color(0xFFF7B79B), Color(0xFF3B1F33), Color(0xFF9A2747));
    val dark get() = this == NIGHT }

// ---------------------------------------------------------------------------------------------------- plane and screen

/** One step in direction [deg], anticlockwise from the right, as the screen has it. */
internal fun ray(deg: Double) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun ease(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
/** The part of a movement between [from] and [to], both 0 to 1. */
internal fun part(t: Float, from: Float, to: Float) = ease((t - from) / (to - from))
/** Where the plane lies on the screen: [c] is at [o], one step is [u] pixels. */
internal class View(val o: Offset, val c: P, val u: Float) { fun at(p: P) = Offset(o.x + ((p.x - c.x) * u).toFloat(), o.y - ((p.y - c.y) * u).toFloat())
    fun back(q: Offset) = P(c.x + (q.x - o.x) / u, c.y - (q.y - o.y) / u)
    companion object { /** All of [ps] in [box], [pad] pixels clear, at most [most] pixels to a step. */ fun fit(ps: List<P>, box: Rect, pad: Float, most: Float = 1e6f): View { val l = ps.minOf { it.x }; val r = ps.maxOf { it.x }; val b = ps.minOf { it.y }; val t = ps.maxOf { it.y }
        val k = min(most.toDouble(), min((box.width - 2 * pad) / max(r - l, 1e-6), (box.height - 2 * pad) / max(t - b, 1e-6))); return View(box.center, P((l + r) / 2, (b + t) / 2), k.toFloat().coerceAtLeast(1e-4f)) } } }
/** A kit plot that agrees with [v], so that the kit can find free places for numbers. */
internal fun plotOf(v: View): Plot { val r = 2000f; val s = r / v.u.toDouble(); return Plot(square(v.o, r), Span(v.c - P(s, s), v.c + P(s, s))) }
internal fun Plot.sides(ps: List<P>, half: Float = 3f) { for (i in ps.indices) ink.line(at(ps[i]), at(ps[(i + 1) % ps.size]), half) }
internal fun square(c: Offset, r: Float) = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
internal fun pathOf(ps: List<Offset>, closed: Boolean = true) = Path().apply { ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
internal fun wedge(tip: Offset, from: Double, by: Double, r: Float) = Path().apply { moveTo(tip.x, tip.y); arcTo(square(tip, r), -from.toFloat(), -by.toFloat(), false); close() }
internal fun dashes(u: Float, on: Float = 7f, off: Float = 5f) = PathEffect.dashPathEffect(floatArrayOf(on * u, off * u))

/** 0 to 1 once, in [ms], from when [key] changes and [on] is true. At its end at once when the phone asks for less movement. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int, on: Boolean = true): State<Float> { val a = remember(key) { Animatable(if (still && on) 1f else 0f) }
    LaunchedEffect(key, on) { if (on) { if (still) a.snapTo(1f) else a.animateTo(1f, tween(ms, easing = LinearEasing)) } }; return a.asState() }

// ---------------------------------------------------------------------------------------------------- foam, sand and labels

/**
 * One turn at a corner, as a fan of foam: from the line that runs straight on to the next shore. A swing back is striped, and never white,
 * so that it can be told without its colour.
 */
internal fun DrawScope.foam(c: Offset, from: Double, by: Double, r: Float, u: Float, alpha: Float = 1f) { if (abs(by) < 0.4) return; val p = wedge(c, from, by.coerceIn(-359.9, 359.9), r)
    if (by > 0) { drawPath(p, Brush.radialGradient(listOf(Color.White.copy(alpha = 0.98f * alpha), Color.White.copy(alpha = 0.90f * alpha), Color(0xFFD9F3F5).copy(alpha = 0.88f * alpha)), c, r))
        val n = max(1, (by / 13).toInt()); for (i in 0 until n) { val a = from + (i + 0.5) * by / n; drawCircle(Color.White.copy(alpha = 0.95f * alpha), (3.0f + 1.4f * ((i * 7) % 3) / 2) * u, c + ray(a) * (r - 0.5f * u)) }
        drawArc(Hue.foamEdge.copy(alpha = 0.45f * alpha), -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.2f * u))
        for (a in listOf(from, from + by)) drawLine(Hue.foamEdge.copy(alpha = 0.75f * alpha), c, c + ray(a) * r, 1.3f * u) }
    else { drawPath(p, Hue.coralWash.copy(alpha = 0.92f * alpha)); clipPath(p) { var x = -r; while (x < r) { drawLine(Hue.coral.copy(alpha = 0.75f * alpha), c + Offset(x - r, r), c + Offset(x + r, -r), 2.2f * u); x += 6.5f * u } }; drawPath(p, Hue.coral.copy(alpha = alpha), style = Stroke(1.8f * u, join = StrokeJoin.Round)) } }
/** Sand filling an inside corner. */
internal fun DrawScope.sandy(c: Offset, from: Double, by: Double, r: Float, u: Float, alpha: Float = 1f) { if (by < 0.4) return; val p = wedge(c, from, by.coerceAtMost(359.9), r); drawPath(p, Brush.radialGradient(listOf(Color(0xFFFFEBB8).copy(alpha = alpha), Hue.sand.copy(alpha = alpha), Color(0xFFE8C06C).copy(alpha = alpha)), c, r))
    clipPath(p) { val g = Random(7); repeat(26) { val q = c + ray(g.nextDouble() * 360) * (r * g.nextFloat()); drawCircle(Hue.sandDeep.copy(alpha = 0.55f * alpha), 0.9f * u, q) } }; drawPath(p, Hue.sandDeep.copy(alpha = alpha), style = Stroke(1.5f * u, join = StrokeJoin.Round)) }
/** An empty place: pale, slanting strokes, a dashed rim. */
internal fun DrawScope.empty(c: Offset, from: Double, by: Double, r: Float, u: Float, color: Color = Hue.coral, alpha: Float = 1f) { if (by < 0.3) return; val p = wedge(c, from, by.coerceAtMost(359.9), r); drawPath(p, Color.White.copy(alpha = 0.6f * alpha))
    clipPath(p) { var x = -r; while (x < r) { drawLine(color.copy(alpha = 0.4f * alpha), c + Offset(x - r, r), c + Offset(x + r, -r), 1.5f * u); x += 7.5f * u } }; drawPath(p, color.copy(alpha = alpha), style = Stroke(1.8f * u, pathEffect = dashes(u, 5f, 4f))) }

/** A small label on a pale ground, its middle at [at]. It keeps inside the drawing. */
internal fun DrawScope.stamp(set: GeoSetter, text: String, at: Offset, u: Float, ink: Color = Hue.ink, ground: Color = Color.White, size: Float = 16f, alpha: Float = 1f, ring: Color? = null) { if (alpha <= 0.02f) return; val b = set.set(text, display(size.sp, ink.copy(alpha = alpha))); val w = b.w + 12 * u; val h = max(b.up + b.down + 7 * u, 22 * u)
    val c = Offset(at.x.coerceIn(w / 2 + 2 * u, max(w / 2 + 2 * u, this.size.width - w / 2 - 2 * u)), at.y.coerceIn(h / 2 + 2 * u, max(h / 2 + 2 * u, this.size.height - h / 2 - 2 * u))); val o = c - Offset(w / 2, h / 2)
    drawRoundRect(ground.copy(alpha = 0.94f * alpha * ground.alpha), o, Size(w, h), CornerRadius(h / 2)); if (ring != null) drawRoundRect(ring.copy(alpha = alpha), o, Size(w, h), CornerRadius(h / 2), style = Stroke(1.8f * u)); geo(set, text, c, display(size.sp, ink.copy(alpha = alpha))) }
/** Plain letters or a number, no ground. */
internal fun DrawScope.write(set: GeoSetter, text: String, at: Offset, ink: Color = Hue.ink, size: Float = 15f, alpha: Float = 1f) { if (alpha > 0.02f) geo(set, text, at, display(size.sp, ink.copy(alpha = alpha))) }
/** How far from the tip a label [half] pixels wide each way still fits between the arms. */
internal fun seat(deg: Double, half: Float, least: Float, most: Float) = (half / sin((deg / 2).coerceIn(4.0, 90.0) * PI / 180)).toFloat().coerceIn(least, max(least, most))

/**
 * Places for the numbers of one picture. Each number takes the first of its own places that is free: not on another number, not on one of [dots],
 * not over the edge. [u] is a dp of the scene, [l] a dp of the letters, which may be bigger.
 */
internal class Seats(private val size: Size, private val u: Float, private val l: Float, private val dots: List<Offset> = emptyList()) { val got = ArrayList<Rect>()
    private fun box(e: Offset, wide: Float) = Rect(e.x - wide * l, e.y - 11 * l, e.x + wide * l, e.y + 11 * l)
    private fun inside(e: Offset, wide: Float) = Offset(e.x.coerceIn(wide * l, max(wide * l, size.width - wide * l)), e.y.coerceIn(13 * l, max(13 * l, size.height - 13 * l)))
    fun free(e: Offset, wide: Float = 21f): Boolean { val b = box(e, wide); return got.none { it.overlaps(b) } && dots.none { b.inflate(9 * u).contains(it) } }
    /** Out from [c] in direction [dir], [first] pixels away; if that is taken, a little further out or to one side. */
    fun take(c: Offset, dir: Double, first: Float, wide: Float = 21f): Offset { var best: Offset? = null
        for (out in OUT) for (s in SIDE) { val e = inside(c + ray(dir + s) * (first + out * u), wide); if (best == null) best = e; if (free(e, wide)) { got += box(e, wide); return e } }
        return best!!.also { got += box(it, wide) } }
    private companion object { val OUT = floatArrayOf(0f, 9f, 18f, 28f, 40f, 52f); val SIDE = doubleArrayOf(0.0, 16.0, -16.0, 32.0, -32.0, 50.0, -50.0) } }
internal fun DrawScope.seats(u: Float, dots: List<Offset> = emptyList()) = Seats(size, u, density * fontScale.coerceAtLeast(1f), dots)

// ---------------------------------------------------------------------------------------------------- the sea

/** Small waves that drift. [t] in seconds. */
internal fun DrawScope.waves(t: Float, u: Float) { val line = Stroke(1.7f * u, cap = StrokeCap.Round)
    for (i in 0 until 26) { val f = WAVES[4 * i + 2] * 6.28f; val s = sin(t * 0.9f + f); val l = (9 + 7 * WAVES[4 * i + 3]) * u; val x = WAVES[4 * i] * size.width + s * 4 * u; val y = WAVES[4 * i + 1] * size.height + sin(t * 0.5f + f) * 2 * u
        CREST.rewind(); CREST.moveTo(x - l, y); CREST.quadraticTo(x - l / 2, y - 4 * u, x, y); CREST.quadraticTo(x + l / 2, y - 4 * u, x + l, y); drawPath(CREST, Color.White, 0.30f + 0.16f * s, line) } }
/** Four numbers for every wave: across, down, when it swells and how long it is. */
private val WAVES = Random(5).let { r -> FloatArray(26 * 4) { r.nextFloat() } }
private val CREST = Path()

/** What grows on an island: palms and stones at fixed places. */
internal class Growth(ps: List<P>, seed: Int) { val palms: List<Pair<P, Double>>; val dots: List<P>
    init { val r = Random(seed); val far = reach(ps); val l = ps.minOf { it.x }; val b = ps.minOf { it.y }; val got = ArrayList<Pair<P, Double>>(); val ds = ArrayList<P>()
        repeat(160) { val p = P(l + r.nextDouble() * far, b + r.nextDouble() * far); val inside = org.navgurukul.geometry.core.geo.holds(ps, p); val d = if (inside) ps.indices.minOf { org.navgurukul.geometry.core.geo.gapToPiece(p, ps[it], ps[(it + 1) % ps.size]) } else 0.0
            if (inside && d > far * 0.13 && got.size < 7 && got.none { (q, _) -> q far p < far * 0.13 }) got += p to 0.8 + 0.5 * r.nextDouble() else if (inside && d > 3 && ds.size < 40) ds += p }
        palms = got; dots = ds } }
/** An island from above: shallows, sand, grass and palms. [ps] on the screen is [at]; [k] shrinks what stands on it. */
internal fun DrawScope.island(ps: List<P>, g: Growth?, u: Float, k: Float = 1f, alpha: Float = 1f, at: (P) -> Offset) { val land = landOf(ps.map(at)) { at(heartOf(ps)) }; val p = land.edge
    if (k > 0.03f) { drawPath(p, Color(0xFFA9E6E2).copy(alpha = 0.55f * alpha), style = Stroke(38 * u * min(1f, k + 0.2f), join = StrokeJoin.Round)); drawPath(p, Color(0xFFD5F6EE).copy(alpha = 0.65f * alpha), style = Stroke(20 * u * min(1f, k + 0.2f), join = StrokeJoin.Round)) }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFBE7B7), Color(0xFFEFCB84)), land.top, land.low + 1f), alpha = alpha)
    clipPath(p) { drawPath(land.grass, Color(0xFF9CCB6B).copy(alpha = alpha), style = Stroke(16 * u * k, join = StrokeJoin.Round)); drawPath(land.grass, Color(0xFF9CCB6B).copy(alpha = alpha)); drawPath(land.wood, Color(0xFF7DB757).copy(alpha = 0.8f * alpha), style = Stroke(10 * u * k, join = StrokeJoin.Round)); drawPath(land.wood, Color(0xFF7DB757).copy(alpha = 0.8f * alpha))
        g?.dots?.forEach { drawCircle(Hue.sandDeep.copy(alpha = 0.35f * alpha), 1.1f * u * k, at(it)) }; g?.palms?.forEach { (q, s) -> palm(at(q), (9 * s).toFloat() * u * k, alpha) } }
    drawPath(p, Color(0xFF9C6B2A).copy(alpha = alpha), style = Stroke(2.4f * u, join = StrokeJoin.Round)) }
/** The paths of an island, kept while it lies still: they are drawn again whenever a boat passes. */
private class Land(o: List<Offset>, c: Offset) { val edge = pathOf(o); val grass = pathOf(o.map { c + (it - c) * 0.76f }); val wood = pathOf(o.map { c + (it - c) * 0.62f }); val top = o.minOf { it.y }; val low = o.maxOf { it.y } }
private val LANDS = LinkedHashMap<List<Offset>, Land>()
private fun landOf(o: List<Offset>, middle: () -> Offset): Land = LANDS[o] ?: Land(o, middle()).also { if (LANDS.size > 12) LANDS.clear(); LANDS[o] = it }
private val HEARTS = LinkedHashMap<List<P>, P>()
/** [heart], kept, because islands are drawn every frame. */
internal fun heartOf(ps: List<P>): P = HEARTS[ps] ?: heart(ps).also { if (HEARTS.size > 40) HEARTS.clear(); HEARTS[ps] = it }
internal fun DrawScope.palm(c: Offset, r: Float, alpha: Float = 1f) { if (r < 1f) return; drawCircle(Color(0xFF173B1D).copy(alpha = 0.22f * alpha), r * 1.05f, c + Offset(r * 0.4f, r * 0.5f))
    translate(c.x, c.y) { scale(r, r, Offset.Zero) { drawPath(FRONDS[0], Color(0xFF2F8B47), alpha); drawPath(FRONDS[1], Color(0xFF3FA358), alpha) } }
    drawCircle(Color(0xFF7A4E22).copy(alpha = alpha), r * 0.2f, c) }

/** The leaves of a palm one pixel big, every other one in each path. */
private val FRONDS = List(2) { odd -> Path().apply { for (i in odd until 7 step 2) { val a = i * 360.0 / 7 + 12; val tip = ray(a) * 1.15f; val m = ray(a + 24) * 0.7f; val n = ray(a - 16) * 0.55f; moveTo(0f, 0f); quadraticTo(m.x, m.y, tip.x, tip.y); quadraticTo(n.x, n.y, 0f, 0f) } } }

/** The boat from above, bow towards [head]. */
internal fun DrawScope.boat(c: Offset, head: Double, u: Float, wake: Float = 0f, halo: Float = 0f) { if (halo > 0) drawCircle(Color.White.copy(alpha = 0.35f * halo), 23 * u, c)
    rotate(-head.toFloat(), c) { translate(c.x, c.y) {
        if (wake > 0) for (s in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(-10 * u, s * 4 * u); quadraticTo(-24 * u, s * 7 * u, -(26 + 16 * wake) * u, s * 13 * u) }, Color.White.copy(alpha = 0.75f * wake), style = Stroke(2.2f * u, cap = StrokeCap.Round))
        val hull = Path().apply { moveTo(16 * u, 0f); quadraticTo(8 * u, -7.5f * u, -6 * u, -7 * u); lineTo(-13 * u, -5 * u); lineTo(-13 * u, 5 * u); lineTo(-6 * u, 7 * u); quadraticTo(8 * u, 7.5f * u, 16 * u, 0f); close() }
        translate(1.5f * u, 2.5f * u) { drawPath(hull, Color(0xFF0B3A4A).copy(alpha = 0.28f)) }; drawPath(hull, Color(0xFFB5502A)); drawPath(Path().apply { moveTo(12 * u, 0f); quadraticTo(6 * u, -4.8f * u, -5 * u, -4.4f * u); lineTo(-10.5f * u, -3 * u); lineTo(-10.5f * u, 3 * u); lineTo(-5 * u, 4.4f * u); quadraticTo(6 * u, 4.8f * u, 12 * u, 0f); close() }, Color(0xFFF2C98A))
        for (x in listOf(-6f, -1f)) drawLine(Color(0xFFA9713A), Offset(x * u, -4 * u), Offset(x * u, 4 * u), 1.4f * u); drawPath(Path().apply { moveTo(9.5f * u, 0f); lineTo(1.5f * u, -5.6f * u); lineTo(3.5f * u, 0f); lineTo(1.5f * u, 5.6f * u); close() }, Hue.coral); drawPath(hull, Color(0xFF5E2410), style = Stroke(1.3f * u, join = StrokeJoin.Round)) } } }

/**
 * All the turns of a way round, drawn at their corners, which [at] puts on the screen. [inward] runs to 1 as they gather into one disc and their numbers move outside.
 * [over] is drawn on the foam but under the numbers, which keep off [dots].
 */
internal fun DrawScope.fans(ps: List<P>, shown: List<Int>, r: Float, u: Float, set: GeoSetter?, inward: Float = 0f, only: (Int) -> Boolean = { true }, alpha: Float = 1f, dots: List<Offset> = emptyList(), over: DrawScope.() -> Unit = {}, at: (P) -> Offset) { val n = ps.size; val ts = turns(ps); fun dir(i: Int) = (ps[(i + 1) % n] - ps[i % n]).dir
    for (pass in 0..1) for (i in 0 until n) if (only(i) && (ts[i] < 0) == (pass == 1)) foam(at(ps[i]), dir(i + n - 1), ts[i], r, u, alpha)
    over(); if (set == null) return; val seats = seats(u, dots)
    // The widest fans choose first: their numbers lie on the foam itself. The narrow ones find room round them.
    for (i in (0 until n).filter(only).sortedBy { if (ts[it] < 0 && inward > 0.5f) -999.0 else -abs(ts[it]) }) fanLabel(set, at(ps[i]), dir(i + n - 1), ts[i], shown[i], r, u, inward, alpha, seats) }
internal fun DrawScope.fanLabel(set: GeoSetter, c: Offset, from: Double, by: Double, shown: Int, r: Float, u: Float, inward: Float = 0f, alpha: Float = 1f, seats: Seats = seats(u)) { val back = by < 0; val slim = !back && by < 44; val near = if (back) (if (inward > 0.5f) r * 0.62f else r + 16 * u) else if (slim) r + 13 * u else r * 0.62f
    val e = seats.take(c, from + by / 2, if (back) near else near + (r + 15 * u - near) * inward, if (abs(shown) < 100 && !back) 18f else 22f)
    if (back || slim || (e - c).getDistance() > r * 0.7f) stamp(set, deg(shown), e, u, if (back) Hue.coral else Hue.ink, size = 14f, alpha = alpha) else write(set, deg(shown), e, Hue.ink, 15f, alpha) }

// ---------------------------------------------------------------------------------------------------- other materials

/** A slab of peanut sweet. */
internal fun DrawScope.chikki(path: Path, seed: Int, u: Float, lift: Float = 0f, alpha: Float = 1f, lit: Boolean = false) { val b = path.getBounds(); if (b.isEmpty) return; translate((2 + lift * 0.4f) * u, (3.5f + lift) * u) { drawPath(path, Color(0xFF4B2208).copy(alpha = 0.22f * alpha)) }
    drawPath(path, Brush.linearGradient(if (lit) listOf(Color(0xFFFFC978), Color(0xFFF0A040)) else listOf(Color(0xFFE09A48), Color(0xFFBF7029)), b.topLeft, b.bottomRight), alpha = alpha)
    clipPath(path) { val r = Random(seed); repeat((b.width * b.height / (430 * u * u)).toInt().coerceAtMost(150)) { val c = Offset(b.left + r.nextFloat() * b.width, b.top + r.nextFloat() * b.height); rotate(r.nextFloat() * 180, c) { drawOval(Color(0xFF8A4A16).copy(alpha = 0.5f * alpha), c - Offset(4.6f * u, 2.4f * u), Size(10 * u, 6.6f * u)); drawOval(Color(0xFFF6DDAE).copy(alpha = alpha), c - Offset(5 * u, 3.2f * u), Size(9.4f * u, 6 * u)); drawLine(Color(0xFFD7AE6C).copy(alpha = alpha), c - Offset(3.4f * u, 0f), c + Offset(3 * u, 0f), 0.9f * u) } } }
    drawPath(path, Color(0xFF7A3E10).copy(alpha = alpha), style = Stroke(1.7f * u, join = StrokeJoin.Round)) }
/** A glazed tile. [tone] picks its colour; a pale line runs inside its rim. */
internal val GLAZE = listOf(Color(0xFF2F6DB5) to Color(0xFF17427A), Color(0xFFE9A23B) to Color(0xFF8E5607), Color(0xFF2FA39A) to Color(0xFF0F5B57), Color(0xFFD9694B) to Color(0xFF7E2B16), Color(0xFF7B6CC9) to Color(0xFF3E3288), Color(0xFF8DB255) to Color(0xFF48661C))
internal fun DrawScope.glazed(o: List<Offset>, tone: Int, u: Float, lift: Float = 0f, alpha: Float = 1f, floor: Boolean = false) { if (alpha <= 0f) return; val p = pathOf(o); val (c, d) = GLAZE[tone.mod(GLAZE.size)]; val b = p.getBounds()
    // A whole floor of tiles is drawn at once: no shadow and no clipping there.
    if (floor) { val m = o.reduce(Offset::plus) / o.size.toFloat(); drawPath(p, lerpWhite(c, 0.12f), alpha); drawPath(pathOf(o.map { m + (it - m) * 0.88f }), Color.White, 0.38f * alpha, Stroke(1.5f * u, join = StrokeJoin.Round)); drawPath(p, d, alpha, Stroke(1.6f * u, join = StrokeJoin.Round)); return }
    translate((1.5f + lift * 0.4f) * u, (2.5f + lift) * u) { drawPath(p, Color(0xFF1B1E3A).copy(alpha = (if (lift > 0) 0.26f else 0.16f) * alpha)) }
    drawPath(p, Brush.linearGradient(listOf(lerpWhite(c, 0.22f), c), b.topLeft, b.bottomRight), alpha = alpha); clipPath(p) { drawPath(p, Color.White.copy(alpha = 0.45f * alpha), style = Stroke(6 * u, join = StrokeJoin.Round)); drawPath(p, c.copy(alpha = alpha), style = Stroke(3 * u, join = StrokeJoin.Round)) }; drawPath(p, d.copy(alpha = alpha), style = Stroke(1.6f * u, join = StrokeJoin.Round)) }
internal fun lerpWhite(c: Color, t: Float) = androidx.compose.ui.graphics.lerp(c, Color.White, t)
/** A figure in the stuff it is made of. */
internal fun DrawScope.skinned(ps: List<P>, skin: Skin, v: View, u: Float, g: Growth?, alpha: Float = 1f) { val o = ps.map(v::at); when (skin) { Skin.ISLAND -> island(ps, g, u, 1f, alpha, v::at); Skin.SLAB -> chikki(pathOf(o), ps.size, u, 2f, alpha); Skin.TILE -> glazed(o, 2, u, 2f, alpha)
    Skin.FIELD -> { val p = pathOf(o); drawPath(p, Brush.verticalGradient(listOf(Color(0xFFB7DB7B), Color(0xFF8FC25A)), o.minOf { it.y }, o.maxOf { it.y } + 1f), alpha = alpha); clipPath(p) { val b = p.getBounds(); var x = b.left - b.height; while (x < b.right) { drawLine(Color(0xFF6BA03C).copy(alpha = 0.55f * alpha), Offset(x, b.bottom), Offset(x + b.height * 0.5f, b.top), 2f * u); x += 13 * u } }; drawPath(p, Color(0xFF7A5A2C).copy(alpha = alpha), style = Stroke(4 * u, join = StrokeJoin.Round)); o.forEach { drawCircle(Color(0xFF5B3F18).copy(alpha = alpha), 4 * u, it) } } } }
internal fun groundOf(s: Skin) = when (s) { Skin.ISLAND -> Ground.SEA; Skin.SLAB -> Ground.MARBLE; Skin.FIELD -> Ground.TURF; Skin.TILE -> Ground.SHOP }
/** An ant, for walks that are not at sea. */
internal fun DrawScope.ant(c: Offset, head: Double, u: Float) = rotate(-head.toFloat(), c) { translate(c.x, c.y) { val k = Color(0xFF3A1410); for (x in listOf(-3f, 0.5f, 4f)) for (s in listOf(-1f, 1f)) drawLine(k, Offset(x * u, 0f), Offset((x + (x - 0.5f) * 0.6f) * u, s * 7.5f * u), 1.5f * u, StrokeCap.Round); drawOval(k, Offset(-13 * u, -4.4f * u), Size(11 * u, 8.8f * u)); drawOval(k, Offset(-3 * u, -3 * u), Size(7 * u, 6 * u)); drawCircle(k, 4 * u, Offset(7.5f * u, 0f)); for (s in listOf(-1f, 1f)) drawLine(k, Offset(10 * u, s * 1.5f * u), Offset(15 * u, s * 5 * u), 1.2f * u, StrokeCap.Round) } }

// ---------------------------------------------------------------------------------------------------- the frame of a screen

/** Words on top, the scene edge to edge in the middle, buttons in reach. */
@Composable
internal fun Deck(words: String, ground: Ground, under: String = "", lines: Int = 2, backdrop: (DrawScope.() -> Unit)? = null, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.() -> Unit) { val dens = LocalDensity.current; val font = dens.fontScale
    // Big letters may need another line. Room once taken is kept, so the scene never moves under a finger because the words above got longer or shorter.
    var room by remember { mutableIntStateOf(0) }; val rows = lines + if (font > 1.15f && LocalConfiguration.current.screenHeightDp > 660) 1 else 0; val least = max(26 * rows * font, with(dens) { room.toDp().value })
    Column(Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(listOf(ground.top, ground.low))); backdrop?.invoke(this) }.padding(bottom = 12.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp).onSizeChanged { room = max(room, it.height) }.heightIn(min = least.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Say(words, Modifier.testTag("caption"), style = sans(19.sp, ground.ink, FontWeight.SemiBold, TextAlign.Center), glow = ground.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, ground.ink.copy(alpha = 0.85f), align = TextAlign.Center), glow = ground.glow) }
        // The scene has a layer of its own, so that a drifting sea behind it does not draw it again.
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp, bottom = 8.dp).graphicsLayer { }, content = scene)
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(9.dp), Alignment.CenterHorizontally, pad) } }

/** The one thing to do next. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 48.dp), color = if (enabled) Ella.purple else Color(0xFFD9D4E3), shape = RoundedCornerShape(30.dp), border = null, enabled = enabled) { T(text, display(20.sp, if (enabled) Color.White else Color(0xFF5E576B)), Modifier.padding(horizontal = 26.dp, vertical = 10.dp)) }
/** A choice or a small tool. */
@Composable internal fun Tab(text: String, says: String = text, on: Boolean = false, enabled: Boolean = true, wide: Dp = 0.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 48.dp).semantics { if (says != text) contentDescription = says }, color = if (on) Color(0xFFFFE9A8) else Color.White, shape = RoundedCornerShape(15.dp), border = if (on) Color(0xFF9A6A00) else Color(0x2610314A), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
    Say(text, Modifier.padding(horizontal = 14.dp, vertical = 12.dp).widthIn(min = maxOf(wide - 28.dp, 20.dp)), sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.45f), FontWeight.SemiBold, TextAlign.Center)) }
/** Room for one button that turns into another while a finger is still down: the scene above keeps its height. */
@Composable internal fun Steady(content: @Composable () -> Unit) = Box(Modifier.heightIn(min = (58 * LocalDensity.current.fontScale).dp), Alignment.Center) { content() }
@OptIn(ExperimentalLayoutApi::class) @Composable internal fun Bar(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }
/** A line of sums on a white strip. Long ones get smaller letters, but the strip stays as high as it was. A sum that may grow into a second row under a finger has that row from the start ([rows]). */
@Composable internal fun Sum(text: String, ground: Color = Color.White, ink: Color = Hue.ink, rows: Int = 1) { val big = LocalDensity.current.fontScale; val tall = if (rows > 1 || big > 1.15f && text.length > 32) 56 else 35; val s = if (text.length <= 22) 21 else if (text.length <= 32) 18 else 16; Box(Modifier.background(ground.copy(alpha = 0.93f), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 3.dp).heightIn(min = (tall * big).dp), Alignment.Center) { Geo(text, style = display(s.sp, ink)) } }

/** A number typed on keys, with its unit and a way to hand it in. */
@Composable internal fun Typing(value: String, unit: String, onValue: (String) -> Unit, max: Int = 4, extra: @Composable () -> Unit = {}, onDone: (Int) -> Unit) { val short = LocalDensity.current.fontScale > 1.2f
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.background(Color.White, RoundedCornerShape(15.dp)).border(2.dp, Ella.purple, RoundedCornerShape(15.dp)).widthIn(min = 84.dp).heightIn(min = 48.dp).padding(horizontal = 12.dp).semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $unit".replace("°", "degrees") }, Alignment.Center) { Geo(if (value.isEmpty()) (if (unit == "°") "?°" else "? $unit") else if (unit == "°") "$value°" else "$value $unit", style = display(if (unit == "°") 23.sp else 19.sp, if (value.isEmpty()) Ella.muted else Hue.ink)) }
        Go(if (short) "OK" else "Done", value.isNotEmpty()) { value.toIntOrNull()?.let(onDone) }; extra() }
    MathKeys(value, onValue, keys = DIGITS, max = max) }
private val DIGITS = listOf("1 2 3 4 5", "6 7 8 9 0 del")

/** A button that keeps going while it is held. */
@Composable internal fun Hold(text: String, says: String = text, enabled: Boolean = true, onStep: () -> Unit) { val go = latest(onStep); val live = latest(enabled); var down by remember { mutableStateOf(false) }
    Box(Modifier.background(if (down) Color(0xFFFFE9A8) else Color.White, RoundedCornerShape(15.dp)).border(1.dp, Color(0x2610314A), RoundedCornerShape(15.dp)).heightIn(min = 48.dp).semantics(mergeDescendants = true) { contentDescription = says; role = Role.Button; onClick { if (live.f) go.f(); true } }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); down = true
            try { val up = withTimeoutOrNull(360) { waitForUpOrCancellation() != null }; if (up == true) { if (live.f) go.f() }
                if (up == null) while (true) { if (live.f) go.f(); if (withTimeoutOrNull(60) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }.padding(horizontal = 14.dp, vertical = 12.dp), Alignment.Center) { Say(text, style = sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.45f), FontWeight.SemiBold)) } }

/** Shrinks an outline to a dot: the slow, one-finger way of a pinch. 1 is whole, 0 a dot. */
@Composable internal fun Squeeze(k: Float, onEnd: () -> Unit = {}, onK: (Float) -> Unit) { val set = latest(onK); val end = latest(onEnd); val now = latest(k); val d = LocalDensity.current.density
    Canvas(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp).testTag("squeeze").semantics { contentDescription = "Squeeze the shape. Left is whole, right is a dot"; progressBarRangeInfo = ProgressBarRangeInfo(1 - k, 0f..1f); setProgress { v -> set.f((1 - v).coerceIn(0f, 1f)); end.f(); true } }
        .pointerInput(Unit) { fun read(x: Float) { val a = 44 * d; val b = size.width - 40 * d; set.f(1 - ((x - a) / (b - a)).coerceIn(0f, 1f)) }
            awaitEachGesture { val f = awaitFirstDown(); f.consume(); read(f.position.x); while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == f.id } ?: break; if (!c.pressed) break; read(c.position.x); c.consume() }; end.f() } }) { val u = density; val y = size.height / 2; val a = 44 * u; val b = size.width - 40 * u; now.f
        drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(0f, y - 22 * u), Size(size.width, 44 * u), CornerRadius(22 * u)); drawLine(Hue.ink.copy(alpha = 0.28f), Offset(a, y), Offset(b, y), 5 * u, StrokeCap.Round); drawPath(pathOf(List(5) { Offset(20 * u, y) + ray(90.0 + 72 * it) * (12 * u) }), Color(0xFFEFCB84)); drawPath(pathOf(List(5) { Offset(20 * u, y) + ray(90.0 + 72 * it) * (12 * u) }), Color(0xFF9C6B2A), style = Stroke(1.6f * u)); drawCircle(Color(0xFF9C6B2A), 3.4f * u, Offset(size.width - 18 * u, y))
        val x = a + (b - a) * (1 - k); drawCircle(Color(0x33000000), 16 * u, Offset(x, y + 2 * u)); drawCircle(Ella.purple, 15 * u, Offset(x, y)); for (s in listOf(-1f, 1f)) drawPath(pathOf(listOf(Offset(x + s * 9 * u, y - 4.5f * u), Offset(x + s * 3.5f * u, y), Offset(x + s * 9 * u, y + 4.5f * u)), false), Color.White, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
internal fun near(a: Offset, b: Offset, r: Float) = (a - b).getDistance() < r
