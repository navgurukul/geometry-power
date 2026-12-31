package org.navgurukul.geometry.g09

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Everything drawn here: a floury table and the arm on it, painted sticks with eyelets, sugar cane, the goat. [u] is always the pixels in one dp.

internal object Hue {
    val ink = Color(0xFF2E2521); val pale = Color(0xFF7A6A5E); val cream = Color(0xFFFFF8EC); val chalk = Color(0xFFFFF4E2)
    val tomato = Color(0xFFDD4F30); val tomatoDeep = Color(0xFFAE3216); val teal = Color(0xFF15857D); val tealDeep = Color(0xFF0A5450); val brass = Color(0xFFF2B432); val brassDeep = Color(0xFF9C6A0E); val steel = Color(0xFFB9C2C6); val steelDeep = Color(0xFF5E6B72); val leaf = Color(0xFF4F8A2E)
    val kitchen = Brush.verticalGradient(listOf(Color(0xFFFCF3E3), Color(0xFFF0DEC2))); val kitchenFlat = Color(0xFFF7E9D3)
    val floor = Brush.verticalGradient(listOf(Color(0xFFA84B31), Color(0xFF86341F))); val floorFlat = Color(0xFF983F28)
    val hall = Brush.verticalGradient(listOf(Color(0xFF124248), Color(0xFF06242A))); val hallFlat = Color(0xFF0C3339)
    val desk = Brush.verticalGradient(listOf(Color(0xFFECE5FA), Color(0xFFD5CAEF)))
    val wall = Brush.verticalGradient(listOf(Color(0xFFDFE9DA), Color(0xFFC0D2BE)))
    val sheet = Brush.verticalGradient(listOf(Color(0xFFEAF3F8), Color(0xFFCFE1EC))); val sheetFlat = Color(0xFFDDEAF2)
}
internal class Wood(val body: Color, val edge: Color, val shine: Color)
internal object Woods {
    val teal = Wood(Color(0xFF1F9A90), Color(0xFF0A5450), Color(0xFF9BE3DA)); val brass = Wood(Color(0xFFF2B432), Color(0xFF9C6A0E), Color(0xFFFFE9AE)); val tomato = Wood(Color(0xFFE1573A), Color(0xFF94290F), Color(0xFFFFB9A5))
    val cream = Wood(Color(0xFFF6E7CC), Color(0xFF9B8260), Color.White); val plum = Wood(Color(0xFF8C5BA3), Color(0xFF4E2C60), Color(0xFFDDBEEA))
    val three = listOf(teal, brass, tomato)
}

internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal fun unit(o: Offset): Offset { val l = o.getDistance(); return if (l < 1e-4f) Offset(1f, 0f) else o / l }
/** Square to the way from a to b, on the upper side of the screen. */
internal fun upper(a: Offset, b: Offset): Offset { val d = unit(b - a); val n = Offset(d.y, -d.x); return if (n.y > 0.001f || abs(n.y) <= 0.001f && n.x > 0) -n else n }
/** Direction on the screen for degrees anticlockwise from the right. */
internal fun ray(deg: Double) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
/** How far a run has got through the piece of it from [a] to [b], eased. */
internal fun part(t: Float, a: Float, b: Float) = ease((t - a) / (b - a))

/** Fits [ps] into a part of the screen. [most] stops a small figure being blown up: pixels in one step. */
internal fun plotIn(ps: Iterable<P>, r: Rect, pad: Float, most: Float = Float.MAX_VALUE): Plot { val q = Rect(r.left + pad, r.top + pad, max(r.left + pad + 1, r.right - pad), max(r.top + pad + 1, r.bottom - pad)); val s = Span.of(ps); val k = min(q.width / max(s.w, 1e-6), q.height / max(s.h, 1e-6)); val m = s.mid
    val e = if (k > most) most.toDouble() else k; val h = P(q.width / e / 2, q.height / e / 2); return Plot(q, Span(m - h, m + h)) }

// ---------------------------------------------------------------------------------------------------------------- words on the picture

/** Words on a small label. */
internal fun DrawScope.stamp(set: GeoSetter, text: String, at: Offset, u: Float, ink: Color = Hue.ink, ground: Color = Hue.cream, size: Float = 16f, edge: Color = Color.Transparent) {
    val b = set.set(text, display(size.sp, ink)); val h = b.h + 9 * u; val w = max(b.w + 13 * u, h); val r = CornerRadius(h / 2)
    val c = Offset(at.x.coerceIn(w / 2 + 2 * u, max(w / 2 + 2 * u, this.size.width - w / 2 - 2 * u)), at.y.coerceIn(h / 2 + 2 * u, max(h / 2 + 2 * u, this.size.height - h / 2 - 2 * u)))
    if (ground != Color.Transparent) { drawRoundRect(ground, c - Offset(w / 2, h / 2), Size(w, h), r); if (edge != Color.Transparent) drawRoundRect(edge, c - Offset(w / 2, h / 2), Size(w, h), r, style = Stroke(1.6f * u)) }
    b.draw(this, c - Offset(b.w / 2, b.h / 2)) }
/** A length on its stick, or beside it when the stick is too short to carry it. [out]: which way is free. */
internal fun DrawScope.length(set: GeoSetter, text: String, a: Offset, b: Offset, u: Float, out: Offset = upper(a, b), ink: Color = Hue.ink, ground: Color = Hue.cream, size: Float = 16f, at: Float = 0.5f) { val long = (b - a).getDistance(); val m = mix(a, b, at); stamp(set, text, if (long < 58 * u) m + unit(out) * (24 * u) else m, u, ink, ground, size) }

// ---------------------------------------------------------------------------------------------------------------- sticks

/** A painted stick with an eyelet at each end. Its length runs from eyelet to eyelet. */
internal fun DrawScope.stick(a: Offset, b: Offset, w: Wood, thick: Float, u: Float, alpha: Float = 1f, holes: Boolean = true, shade: Boolean = true) {
    if (shade) drawLine(Color.Black.copy(alpha = 0.20f * alpha), a + Offset(1.5f * u, 4 * u), b + Offset(1.5f * u, 4 * u), thick, StrokeCap.Round)
    drawLine(w.edge.copy(alpha = alpha), a, b, thick, StrokeCap.Round); drawLine(w.body.copy(alpha = alpha), a, b, thick - 2.6f * u, StrokeCap.Round)
    val n = upper(a, b) * (thick * 0.24f); drawLine(w.shine.copy(alpha = 0.6f * alpha), a + n, b + n, thick * 0.14f, StrokeCap.Round)
    if (holes) for (p in arrayOf(a, b)) { drawCircle(w.edge.copy(alpha = alpha), thick * 0.27f, p); drawCircle(Color(0xFFF3E9D8).copy(alpha = alpha), thick * 0.14f, p) } }
/** The brass pin that holds two eyelets together. */
internal fun DrawScope.pin(p: Offset, u: Float, r: Float = 6.5f) { drawCircle(Color.Black.copy(alpha = 0.22f), r * u, p + Offset(1 * u, 2 * u)); drawCircle(Hue.brassDeep, r * u, p); drawCircle(Hue.brass, (r - 1.6f) * u, p); drawCircle(Color.White.copy(alpha = 0.75f), r * 0.24f * u, p - Offset(r * 0.3f * u, r * 0.3f * u)) }
/** The end of a stick that wants to be pulled. */
internal fun DrawScope.grip(p: Offset, u: Float, c: Color, held: Boolean = false) { drawCircle(c.copy(alpha = if (held) 0.38f else 0.24f), (if (held) 25 else 20) * u, p); drawCircle(Color.White, 9.5f * u, p); drawCircle(c, 7 * u, p) }
private val DASHES = HashMap<Long, PathEffect>()
internal fun dots(on: Float, off: Float) = DASHES.getOrPut((on.toRawBits().toLong() shl 32) or (off.toRawBits().toLong() and 0xFFFFFFFFL)) { PathEffect.dashPathEffect(floatArrayOf(on, off)) }
/** A chalk swing: where a tip has been. */
internal fun DrawScope.chalkArc(c: Offset, r: Float, from: Double, to: Double, u: Float, color: Color = Hue.chalk) { val b = Size(r * 2, r * 2); val o = c - Offset(r, r); drawArc(color.copy(alpha = 0.85f), -from.toFloat(), -(to - from).toFloat(), false, o, b, style = Stroke(2.4f * u, cap = StrokeCap.Round, pathEffect = dots(7 * u, 5 * u))) }
/** What is missing or left over between two places on a line. */
internal fun DrawScope.bracket(a: Offset, b: Offset, off: Offset, u: Float, c: Color) { val p = a + off; val q = b + off; val t = unit(off) * (6 * u); drawLine(c, p, q, 2.6f * u, StrokeCap.Round); drawLine(c, p - t, p + t, 2.6f * u, StrokeCap.Round); drawLine(c, q - t, q + t, 2.6f * u, StrokeCap.Round) }

private val CROWN = Path().apply { moveTo(-13f, 0f); lineTo(-15f, -15f); lineTo(-7f, -8f); lineTo(0f, -19f); lineTo(7f, -8f); lineTo(15f, -15f); lineTo(13f, 0f); close() }
/** A crown, sitting on [at] and leaning away from the figure in direction [up]. */
internal fun DrawScope.crown(at: Offset, up: Offset, u: Float, k: Float = 1f, color: Color = Hue.brass) { if (k <= 0f) return; val turn = (kotlin.math.atan2(up.x, -up.y) * 180 / PI).toFloat()
    translate(at.x, at.y) { rotate(turn, Offset.Zero) { scale(k * u, k * u, Offset.Zero) { 
        drawPath(CROWN, Hue.brassDeep, style = Stroke(4f, join = StrokeJoin.Round)); drawPath(CROWN, color); drawLine(Hue.brassDeep, Offset(-12.5f, -3.4f), Offset(12.5f, -3.4f), 1.4f); for (x in -1..1) drawCircle(Hue.tomato, 2.1f, Offset(x * 14f, if (x == 0) -20f else -16f)) } } } }
/** The dotted thread from a corner to the side it faces. */
internal fun DrawScope.thread(from: Offset, a: Offset, b: Offset, u: Float, color: Color = Hue.brassDeep, k: Float = 1f) { val m = (a + b) / 2f; val s = from + unit(m - from) * (14 * u); val e = m - unit(m - from) * (9 * u); if ((m - from).getDistance() > 26 * u) drawLine(color, s, mix(s, e, k), 3 * u, StrokeCap.Round, dots(0.5f * u, 7 * u)) }
internal fun DrawScope.halo(a: Offset, b: Offset, u: Float, color: Color = Hue.brass, wide: Float = 24f) = drawLine(color.copy(alpha = 0.5f), a, b, wide * u, StrokeCap.Round)
/** One pen for all that is drawn at once: draw what [shape] or [pathOf] gives before asking for the next, and never keep it. A new path for each shape in each frame would be work for nothing. */
private val pen = Path()
internal inline fun shape(build: Path.() -> Unit): Path { val p = pen(); p.build(); return p }
internal fun pen(): Path { pen.rewind(); return pen }
internal fun pathOf(ps: List<Offset>, closed: Boolean = true) = shape { for (i in ps.indices) { val p = ps[i]; if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }

/** Three sticks standing closed on corners [ps], stick i facing corner i, with their lengths on them. */
internal fun DrawScope.frame(set: GeoSetter?, ps: List<Offset>, says: List<String?>, u: Float, thick: Float = 13f, woods: List<Wood> = Woods.three, alpha: Float = 1f, fill: Color = Hue.brass.copy(alpha = 0.20f)) { drawPath(pathOf(ps), fill); val mid = (ps[0] + ps[1] + ps[2]) / 3f
    for (i in 0..2) stick(ps[(i + 1) % 3], ps[(i + 2) % 3], woods[i], thick * u, u, alpha); for (p in ps) pin(p, u)
    if (set != null) for (i in 0..2) says[i]?.let { val a = ps[(i + 1) % 3]; val b = ps[(i + 2) % 3]; val m = (a + b) / 2f; /* In a thin triangle two middles nearly meet, and the numbers would lie on each other: they go outside. */ if ((ps[i] - a).getDistance() < 64 * u || (ps[i] - b).getDistance() < 64 * u) { val n = upper(a, b); val v = m - mid; stamp(set, it, m + (if (n.x * v.x + n.y * v.y < 0) -n else n) * (25 * u), u) } else length(set, it, a, b, u, m - mid) } }

// ---------------------------------------------------------------------------------------------------------------- the table

/** Flour lying on a table: wiping takes it off for good, so the clean wood is a record of where the hand has been. */
internal class Flour(val w: Int, val h: Int, private val seed: Int = 5) {
    val image = ImageBitmap(max(w, 1), max(h, 1)); private val canvas = Canvas(image); var tick by mutableIntStateOf(0); private set
    private val rub = Paint().apply { blendMode = BlendMode.Clear; style = PaintingStyle.Stroke; strokeCap = StrokeCap.Round; isAntiAlias = true }
    init { dust() }
    fun dust() { val r = Random(seed); val p = Paint(); canvas.drawRect(Rect(0f, 0f, w.toFloat(), h.toFloat()), p.apply { blendMode = BlendMode.Src; color = Color(0xFFF7F0E2) }); p.blendMode = BlendMode.SrcOver; val u = min(w, h) / 330f
        repeat(120) { p.color = (if (it % 3 == 0) Color(0xFFE6D9C2) else Color.White).copy(alpha = 0.16f + 0.14f * r.nextFloat()); canvas.drawCircle(Offset(r.nextFloat() * w, r.nextFloat() * h), (8 + 34 * r.nextFloat()) * u, p) }
        repeat(700) { p.color = (if (it % 2 == 0) Color(0xFFD9C8AC) else Color.White).copy(alpha = 0.75f); canvas.drawCircle(Offset(r.nextFloat() * w, r.nextFloat() * h), (0.5f + 0.9f * r.nextFloat()) * u, p) }; tick++ }
    /** Wipes from a to b, but only inside the ring the hand can be in. */
    fun wipe(a: Offset, b: Offset, wide: Float, ring: Path) { rub.strokeWidth = wide; canvas.save(); canvas.clipPath(ring); canvas.drawLine(a, b, rub); canvas.restore(); tick++ }
    fun clean(ring: Path) { canvas.drawPath(ring, Paint().apply { blendMode = BlendMode.Clear }); tick++ }
}
/** The ring between two circles. */
internal fun ringPath(c: Offset, near: Float, far: Float) = Path().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; addOval(Rect(c, far)); if (near > 0.5f) addOval(Rect(c, near)) }
private val WALNUT = Brush.verticalGradient(listOf(Color(0xFF6B4A36), Color(0xFF553725)))
/** Bare wood, seen from above. */
internal fun DrawScope.planks(r: Rect, u: Float) { drawRect(WALNUT, r.topLeft, r.size); val n = 5; for (i in 0 until n) { val y = r.top + r.height * i / n; if (i > 0) drawLine(Color(0xFF3F281A), Offset(r.left, y), Offset(r.right, y), 1.6f * u); for (j in 1..3) { val g = y + r.height / n * (j / 4f + 0.05f * sin(i * 3.1f + j)); drawLine(Color(0xFF7C5842).copy(alpha = 0.55f), Offset(r.left + r.width * (0.06f * ((i * 7 + j * 3) % 5)), g), Offset(r.right - r.width * (0.07f * ((i * 5 + j) % 6)), g + 2 * u), 1.1f * u) } } }

private val GLASS = HashMap<Color, Brush>()
/** Light from the upper left, made once for each colour, for a marble one pixel wide. */
private fun glass(c: Color) = GLASS.getOrPut(c) { Brush.radialGradient(listOf(lerp(c, Color.White, 0.55f), c, lerp(c, Color.Black, 0.35f)), Offset(-0.3f, -0.35f), 1.45f) }
/** A glass marble. */
internal fun DrawScope.marble(p: Offset, r: Float, c: Color, u: Float, alpha: Float = 1f) { drawCircle(Color.Black.copy(alpha = 0.20f * alpha), r, p + Offset(1.5f * u, 3 * u)); translate(p.x, p.y) { scale(r, r, Offset.Zero) { drawCircle(glass(c), 1f, Offset.Zero, alpha) } }; drawCircle(Color.White.copy(alpha = 0.9f * alpha), r * 0.2f, p - Offset(r * 0.38f, r * 0.42f)) }
internal val MARBLES = listOf(Color(0xFFDD4F30), Color(0xFF2F80C9), Color(0xFF4F9E3A), Color(0xFFB35BC0), Color(0xFFF0A31C))

/** A bar with a long slot in it, so what lies on the table still shows through. */
private val BAR = Path()
internal fun slotted(a: Offset, b: Offset, wide: Float, slot: Float, inset: Float) = BAR.apply { rewind(); fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; val d = unit(b - a); val deg = (kotlin.math.atan2(d.y, d.x) * 180 / PI).toFloat()
    fun pill(p: Offset, q: Offset, r: Float) { val n = Offset(-d.y, d.x) * r; moveTo(p.x + n.x, p.y + n.y); arcTo(Rect(p, r), deg + 90, 180f, false); lineTo(q.x - n.x, q.y - n.y); arcTo(Rect(q, r), deg - 90, 180f, false); close() }
    pill(a, b, wide / 2); if ((b - a).getDistance() > 2 * inset + slot) pill(a + d * inset, b - d * inset, slot / 2) }
/** The arm: a heavy slotted bar from the shoulder, a slimmer tomato one from the elbow, a ring for a hand. [stiff] 0 to 1: how hard it is being pulled past what it can do. */
internal fun DrawScope.arm(s: Offset, e: Offset, h: Offset, u: Float, stiff: Float = 0f, held: Boolean = false, alpha: Float = 1f) { fun c(x: Color) = x.copy(alpha = x.alpha * alpha)
    val hot = lerp(Color(0xFFF7EEDC), Color(0xFFFFC2AE), stiff); val low = Offset(2.5f * u, 5 * u); val bar = slotted(s, e, 24 * u, 12 * u, 21 * u)
    translate(low.x, low.y) { drawPath(bar, c(Color.Black.copy(alpha = 0.24f))) }; drawLine(c(Color.Black.copy(alpha = 0.24f)), e + low, h + low, 13 * u, StrokeCap.Round)
    drawCircle(c(Color(0xFF39454B)), 15.5f * u, s); drawPath(bar, c(hot)); drawPath(bar, c(Color(0xFF7A644C)), style = Stroke(1.8f * u))
    drawLine(c(Hue.tomatoDeep), e, h, 14 * u, StrokeCap.Round); drawLine(c(lerp(Hue.tomato, Color(0xFFFF8264), stiff)), e, h, 11 * u, StrokeCap.Round); val n = upper(e, h) * (2.8f * u); drawLine(c(Color(0xB3FFC9B8)), mix(e, h, 0.1f) + n, mix(e, h, 0.8f) + n, 1.7f * u, StrokeCap.Round)
    for ((p, r) in listOf(s to 9f, e to 8.5f)) { drawCircle(c(Hue.steelDeep), r * u, p); drawCircle(c(Hue.steel), (r - 2) * u, p); drawCircle(c(Hue.steelDeep), 2.2f * u, p) }
    if (held) drawCircle(c(Hue.brass.copy(alpha = 0.40f)), 24 * u, h); drawCircle(c(Hue.tealDeep), 10.5f * u, h, style = Stroke(5.5f * u)); drawCircle(c(Color(0xFF3FC0B4)), 10.5f * u, h, style = Stroke(3 * u)); drawCircle(c(Hue.ink), 2 * u, h) }
/** The yellow tape, a mark at every step. */
internal fun DrawScope.tape(a: Offset, b: Offset, step: Float, u: Float) { val l = (b - a).getDistance(); if (l < 2 * u) return; val d = unit(b - a); val n = Offset(-d.y, d.x) * (3.6f * u); drawLine(Hue.brassDeep, a, b, 9 * u, StrokeCap.Butt); drawLine(Color(0xFFFFD75E), a, b, 7 * u, StrokeCap.Butt); var x = step; while (x < l - 1) { val p = a + d * x; drawLine(Hue.ink.copy(alpha = 0.7f), p - n, p, 1.2f * u); x += step } }

// ---------------------------------------------------------------------------------------------------------------- the strip

/** A measuring tape laid flat, 0 to [top]. */
internal class Strip(val r: Rect, val top: Int, private val u: Float) { private val pad = 17 * u; val step = (r.width - 2 * pad) / top; fun x(v: Double) = r.left + pad + (step * v).toFloat(); fun at(v: Double) = Offset(x(v), r.top + 11 * u); fun value(x: Float) = ((x - r.left - pad) / step).toDouble() }
internal fun DrawScope.strip(s: Strip, set: GeoSetter, u: Float, every: Int = if (s.step < 15 * u) 2 else 1, ground: Color = Color(0xFFFFE08A), edge: Color = Hue.brassDeep) { val r = s.r; val c = CornerRadius(7 * u); drawRoundRect(Color.Black.copy(alpha = 0.14f), r.topLeft + Offset(1 * u, 3 * u), r.size, c); drawRoundRect(ground, r.topLeft, r.size, c); drawRoundRect(edge, r.topLeft, r.size, c, style = Stroke(1.4f * u))
    val gap = if (every == 1 && set.set("${s.top}", display(12.5f.sp, Hue.ink)).w > s.step - 5 * u) 2 else every; for (i in 0..s.top) { val x = s.x(i.toDouble()); drawLine(Hue.ink.copy(alpha = 0.65f), Offset(x, r.top), Offset(x, r.top + (if (i % 5 == 0) 9 else 6) * u), 1.3f * u); if (i % gap == 0) { val b = set.set("$i", display(12.5f.sp, Hue.ink)); b.draw(this, Offset(x - b.w / 2, r.bottom - b.h + 1.5f * u)) } } }
/** The part of the strip that has been reached or that works. Open ends are hollow: not included. */
internal fun DrawScope.band(s: Strip, lo: Double, hi: Double, u: Float, c: Color = Hue.teal, open: Boolean = false, ends: Boolean = true) { val y = s.r.top + 11 * u; drawLine(c.copy(alpha = 0.82f), Offset(s.x(lo), y), Offset(s.x(hi), y), 7 * u, StrokeCap.Butt); if (ends) for (v in doubleArrayOf(lo, hi)) { val p = Offset(s.x(v), y); drawCircle(c, 6.5f * u, p); if (open) drawCircle(Hue.cream, 3.9f * u, p) } }

// ---------------------------------------------------------------------------------------------------------------- cane and goat

private val CANE = Color(0xFF8E5A86); private val CANE_EDGE = Color(0xFF52304E); private val CANE_SHINE = Color(0xFFD9A9CF)
/** Sugar cane, one joint a hand-span long, so its length can be counted. */
internal fun DrawScope.cane(a: Offset, b: Offset, spans: Int, u: Float, alpha: Float = 1f, night: Float = 0f, thick: Float = 14f) { val d = unit(b - a); val n = upper(a, b); val dim = 0.34f * night; val t = thick * u
    fun c(x: Color) = lerp(x, Color(0xFF16213F), dim).copy(alpha = alpha)
    drawLine(Color.Black.copy(alpha = 0.2f * alpha), a + Offset(2 * u, 5 * u), b + Offset(2 * u, 5 * u), t, StrokeCap.Round); drawLine(c(CANE_EDGE), a, b, t, StrokeCap.Round); drawLine(c(CANE), a, b, t - 2.6f * u, StrokeCap.Round)
    drawLine(c(Color(0xFF7FA648)), mix(a, b, 0.72f), b, t - 2.6f * u, StrokeCap.Round); drawLine(c(CANE_SHINE).copy(alpha = 0.55f * alpha), a + n * (t * 0.22f), b + n * (t * 0.22f), t * 0.13f, StrokeCap.Round)
    for (i in 1 until spans) { val p = mix(a, b, i / spans.toFloat()); drawLine(c(Color(0xFFF0DDB8)), p - n * (t * 0.52f), p + n * (t * 0.52f), 2.6f * u, StrokeCap.Round); drawLine(c(CANE_EDGE), p + d * (1.8f * u) - n * (t * 0.5f), p + d * (1.8f * u) + n * (t * 0.5f), 1 * u) }
    // Leaves grow back along the cane, so its end stays where it is.
    for (k in -1..1 step 2) { val q = b - d * (4 * u); val tip = q - d * (24 * u) + n * (k * 13f * u); drawPath(shape { moveTo(q.x, q.y); val m = q - d * (8 * u) + n * (k * 13f * u); quadraticTo(m.x, m.y, tip.x, tip.y); val m2 = q - d * (13 * u) + n * (k * 5f * u); quadraticTo(m2.x, m2.y, q.x, q.y); close() }, c(Color(0xFF6E9B3A))) } }

/** What the goat is doing. */
internal enum class Mood { WAITING, MUNCHING, PENNED, FREE }
/** The goat, standing on [foot] and [tall] high. [step] drives legs and jaw; [face] is 1 when it looks to the right. */
internal fun DrawScope.goat(foot: Offset, tall: Float, mood: Mood, step: Float, face: Float = 1f, night: Float = 0f) { val k = tall / 118f
    fun c(x: Color) = lerp(x, Color(0xFF22305A), 0.22f * night)
    val coat = c(Color(0xFFFFFBF2)); val shade = c(Color(0xFFE3D6C1)); val dark = c(Color(0xFF4A3A33)); val pink = c(Color(0xFFF0A99B)); val walk = mood == Mood.FREE; val hop = if (walk) abs(sin(step * 9)) * 5f else 0f; val chew = if (mood == Mood.MUNCHING) sin(step * 22) * 2.6f else 0f; val low = if (mood == Mood.MUNCHING) 16f else if (mood == Mood.PENNED) 7f else 0f
    translate(foot.x, foot.y - hop * k) { scale(k * face, k, Offset.Zero) {
        for ((i, x) in listOf(-30f, 20f, -22f, 28f).withIndex()) { val s = if (walk) sin(step * 9 + (if (i % 3 == 0) 0f else 3.1f)) * 11f else 0f; val far = i < 2; drawLine(if (far) shade else coat, Offset(x, -42f), Offset(x + s, -6f), 9.5f, StrokeCap.Round); drawLine(dark, Offset(x + s * 1.02f, -7f), Offset(x + s * 1.1f + 1, -3f), 9f, StrokeCap.Butt) }
        drawPath(shape { moveTo(-40f, -62f); quadraticTo(-54f, -70f, -49f, -84f); quadraticTo(-40f, -76f, -33f, -68f); close() }, coat)
        drawPath(shape { moveTo(-42f, -54f); cubicTo(-46f, -76f, -16f, -76f, 8f, -73f); cubicTo(24f, -74f, 38f, -72f, 40f, -52f); cubicTo(41f, -33f, 20f, -31f, 0f, -32f); cubicTo(-24f, -29f, -41f, -33f, -42f, -54f); close() }, coat)
        drawPath(shape { moveTo(-39f, -46f); cubicTo(-34f, -34f, 26f, -36f, 38f, -46f); cubicTo(35f, -31f, 14f, -30f, 0f, -31f); cubicTo(-22f, -28f, -36f, -33f, -39f, -46f); close() }, shade)
        translate(0f, low) { drawPath(shape { moveTo(18f, -70f - low * 0.3f); cubicTo(30f, -84f, 32f, -92f, 36f, -101f); lineTo(56f, -92f); cubicTo(52f, -76f, 48f, -62f, 38f, -50f - low * 0.6f); close() }, coat)
            drawPath(shape { moveTo(40f, -106f); cubicTo(34f, -122f, 20f, -124f, 14f, -114f) }, dark, style = Stroke(6.5f, cap = StrokeCap.Round)); drawPath(shape { moveTo(46f, -108f); cubicTo(42f, -127f, 28f, -131f, 20f, -124f) }, c(Color(0xFF6B564B)), style = Stroke(6.5f, cap = StrokeCap.Round))
            drawPath(shape { moveTo(66f, -84f); quadraticTo(70f, -74f, 63f, -66f); quadraticTo(60f, -76f, 58f, -84f); close() }, shade)
            drawPath(shape { moveTo(56f, -86f + chew); cubicTo(66f, -80f + chew, 76f, -80f + chew, 79f, -87f + chew); lineTo(60f, -92f); close() }, shade)
            drawPath(shape { moveTo(34f, -98f); cubicTo(36f, -110f, 48f, -112f, 58f, -106f); cubicTo(68f, -101f, 80f, -97f, 82f, -91f); cubicTo(82f, -84f, 70f, -84f, 60f, -86f); cubicTo(46f, -85f, 34f, -88f, 34f, -98f); close() }, coat)
            drawPath(shape { moveTo(41f, -104f); cubicTo(30f, -106f, 20f, -100f, 18f, -92f); cubicTo(28f, -90f, 38f, -94f, 43f, -99f); close() }, shade); drawPath(shape { moveTo(38f, -102f); cubicTo(31f, -102f, 25f, -98f, 23f, -94f); cubicTo(30f, -94f, 36f, -96f, 40f, -99f); close() }, pink)
            if (mood == Mood.FREE) drawPath(shape { moveTo(53f, -100f); quadraticTo(57f, -105f, 61f, -99.5f) }, dark, style = Stroke(2.6f, cap = StrokeCap.Round)) else { drawCircle(dark, 3.6f, Offset(57f, -100f)); drawCircle(Color.White, 1.2f, Offset(58.2f, -101.3f)) }
            drawCircle(dark, 1.6f, Offset(78f, -92f)); if (mood == Mood.PENNED) drawPath(shape { moveTo(66f, -86.5f); quadraticTo(71f, -89f, 76f, -87f) }, dark, style = Stroke(1.8f, cap = StrokeCap.Round))
            if (mood == Mood.MUNCHING) drawPath(shape { moveTo(76f, -85f + chew); lineTo(92f, -90f + chew * 2) }, c(Color(0xFF6E9B3A)), style = Stroke(3f, cap = StrokeCap.Round)) }
        drawLine(Hue.tomato, Offset(31f, -80f + low * 0.7f), Offset(48f, -70f + low * 0.7f), 5f, StrokeCap.Round); drawCircle(Hue.brassDeep, 5.4f, Offset(43f, -65f + low * 0.7f)); drawCircle(Hue.brass, 4f, Offset(43f, -65f + low * 0.7f)) } } }
