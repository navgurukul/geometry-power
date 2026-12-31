package org.navgurukul.geometry.g20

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
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal object Hue {
    val ink = Color(0xFF22303A); val deep = Color(0xFF0B5C70)
    /** The edge, and what is said about it. */ val edge = Color(0xFFB93A06); val edgeLight = Color(0xFFFFC27A)
    /** The inside. */ val inside = Color(0xFF2C6E1D); val insideLight = Color(0xFFC6F08C)
    val sand = Color(0xFFF7E8C6); val wet = Color(0xFFDDBF87); val mud = Color(0xFFB98F55)
    val bamboo = Color(0xFFF3C95B); val bambooDark = Color(0xFF8A5A12); val bambooLight = Color(0xFFFFEBAE); val fresh = Color(0xFFFF8A3D)
    val weed = Color(0xFF9CCB3E); val weedLight = Color(0xFFC5E66E); val weedDark = Color(0xFF5E9626); val weedLine = Color(0xFF3F6E16)
    val bank = Brush.verticalGradient(listOf(Color(0xFFFFF6DF), Color(0xFFF7E8C6), Color(0xFFEBD2A0)))
    val water = listOf(Color(0xFF66C3CB), Color(0xFF3C9DB2), Color(0xFF2A7F98))
    val brick = Color(0xFFC96F4A)
}

/** Metres on the screen: where [o] lies, how many pixels a metre takes, and how far the page is turned. y goes up. */
internal class V(val o: Offset, val u: Float, val turn: Double = 0.0) {
    private val c = cos(turn * PI / 180); private val s = sin(turn * PI / 180)
    fun at(x: Double, y: Double) = Offset((o.x + u * (x * c - y * s)).toFloat(), (o.y - u * (x * s + y * c)).toFloat())
    fun at(p: P) = at(p.x, p.y)
    fun at(p: At) = at(p.x.toDouble(), p.y.toDouble())
    fun back(q: Offset): P { val x = (q.x - o.x) / u.toDouble(); val y = (o.y - q.y) / u.toDouble(); return P(x * c + y * s, y * c - x * s) }
    /** The same point in the turned plane that [plot] uses. */
    fun r(p: P) = P(p.x * c - p.y * s, p.x * s + p.y * c)
    /** For the kit's words, which know nothing of turned pages: give them points through [r]. */
    fun plot(size: Size) = Plot(Rect(Offset.Zero, size), Span(P(((0 - o.x) / u).toDouble(), ((o.y - size.height) / u).toDouble()), P(((size.width - o.x) / u).toDouble(), (o.y / u).toDouble())))
    companion object {
        fun fit(ps: List<P>, r: Rect, turn: Double = 0.0, most: Float = 1e6f): V { val z = V(Offset.Zero, 1f, turn); val q = ps.map { z.at(it) }; val l = q.minOf { it.x }; val t = q.minOf { it.y }; val w = q.maxOf { it.x } - l; val h = q.maxOf { it.y } - t
            val u = min(most, min(r.width / w.coerceAtLeast(1e-3f), r.height / h.coerceAtLeast(1e-3f))); return V(Offset(r.center.x - (l + w / 2) * u, r.center.y - (t + h / 2) * u), u, turn) }
        fun box(l: Double, w: Double) = listOf(P(0.0, 0.0), P(l, 0.0), P(l, w), P(0.0, w))
        fun box(l: Int, w: Int) = box(l.toDouble(), w.toDouble())
    }
}
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun pathOf(ps: List<Offset>, closed: Boolean = true) = Path().apply { ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
internal fun Path.trace(ps: List<Offset>, closed: Boolean = true) = apply { rewind(); ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }

/** Water with sandy shores, made once for its size. Light glides over it while [t] runs. */
internal class Canal(val size: Size, val low: Float, private val u: Float) {
    private fun shore(y: Float, amp: Float, top: Boolean) = Path().apply { val n = 12; moveTo(0f, if (top) -4f else low + 60 * u); for (i in 0..n) { val x = size.width * i / n; val dy = amp * (sin(i * 1.9f + y) + 0.5f * sin(i * 3.1f)); if (i == 0) lineTo(x, y + dy) else { val px = size.width * (i - 0.5f) / n; quadraticTo(px, y + dy + amp * 0.6f, x, y + dy) } }; lineTo(size.width, if (top) -4f else low + 60 * u); close() }
    val top = shore(7 * u, 2.4f * u, true); val topWet = shore(13 * u, 2.6f * u, true); val bottom = shore(low - 7 * u, 2.4f * u, false); val bottomWet = shore(low - 13 * u, 2.6f * u, false)
    val brush = Brush.verticalGradient(Hue.water, 0f, low)
    val glints = Random(4).let { r -> List(16) { Triple(r.nextFloat() * size.width, (22 * u + r.nextFloat() * (low - 44 * u)), 0.5f + r.nextFloat()) } }
}
internal fun DrawScope.canal(c: Canal, u: Float, t: Float) {
    drawRect(c.brush, Offset.Zero, Size(size.width, c.low))
    for ((i, g) in c.glints.withIndex()) { val w = 13 * u * g.third; val x = g.first + 9 * u * sin(t * 0.5f + i); val y = g.second + 2 * u * sin(t * 0.8f + i * 2); drawArc(Color.White.copy(alpha = 0.16f + 0.10f * sin(t * 0.9f + i * 1.7f)), 200f, 140f, false, Offset(x - w, y), Size(2 * w, 7 * u), style = Stroke(1.6f * u, cap = StrokeCap.Round)) }
    drawPath(c.topWet, Hue.mud.copy(alpha = 0.55f)); drawPath(c.top, Color(0xFFF9ECCD)); bank(c)
}
/** The near bank. Drawn once more over a loop that is held so close that it would lie on the sand. */
internal fun DrawScope.bank(c: Canal) { drawPath(c.bottomWet, Hue.mud.copy(alpha = 0.55f)); drawPath(c.bottom, Color(0xFFF3DFB4)) }

/** Little leaves over a field of [l] by [w] metres, made once. They are shown through the shape of the loop. */
internal class Weed(v: V, l: Int, w: Int, x0: Int = 0, y0: Int = 0, seed: Int = 3) {
    val light = Path(); val dark = Path(); val lines = Path()
    init { val r = Random(seed); for (j in 0 until w) for (i in 0 until l) repeat(9) { k -> val c = v.at(x0 + i + r.nextDouble(), y0 + j + r.nextDouble()); val s = v.u * (0.045f + 0.045f * r.nextFloat()); (if (k % 2 == 0) light else dark).addOval(Rect(c.x - s * 1.25f, c.y - s, c.x + s * 1.25f, c.y + s)) }
        for (i in 0..l) { val a = v.at(x0 + i.toDouble(), y0.toDouble()); val b = v.at(x0 + i.toDouble(), y0 + w.toDouble()); lines.moveTo(a.x, a.y); lines.lineTo(b.x, b.y) }
        for (j in 0..w) { val a = v.at(x0.toDouble(), y0 + j.toDouble()); val b = v.at(x0 + l.toDouble(), y0 + j.toDouble()); lines.moveTo(a.x, a.y); lines.lineTo(b.x, b.y) } }
}
internal fun DrawScope.weed(shape: Path, w: Weed, u: Float, fade: Float = 1f, squares: Boolean = true) { if (fade <= 0f) return; drawPath(shape, Hue.weed.copy(alpha = fade))
    clipPath(shape) { drawPath(w.dark, Hue.weedDark.copy(alpha = 0.55f * fade)); drawPath(w.light, Hue.weedLight.copy(alpha = 0.9f * fade)); if (squares) drawPath(w.lines, Hue.weedLine.copy(alpha = 0.55f * fade), style = Stroke(1.3f * u)) } }

/** One bamboo rod from [a] to [b]: a joint at each third, and a breath of space at both ends, so rods can be counted. [lift]: how high it is off the water. */
internal fun DrawScope.rod(a: Offset, b: Offset, thick: Float, lift: Float = 0f, body: Color = Hue.bamboo, fade: Float = 1f) { val d = b - a; val len = d.getDistance(); if (len < 0.5f) return; val e = d / len; val cut = min(thick * 0.42f, len * 0.2f); val p = a + e * cut; val q = b - e * cut; val n = Offset(-e.y, e.x)
    val s = Offset(thick * (0.14f + 0.5f * lift), thick * (0.34f + 0.9f * lift)); drawLine(Color.Black.copy(alpha = 0.20f * fade), p + s, q + s, thick * (1.02f + 0.2f * lift), StrokeCap.Round)
    drawLine(Hue.bambooDark.copy(alpha = fade), p, q, thick, StrokeCap.Round); drawLine(body.copy(alpha = fade), p, q, thick * 0.70f, StrokeCap.Round); val h = n * (if (n.y > 0) -thick * 0.15f else thick * 0.15f); drawLine(Hue.bambooLight.copy(alpha = 0.85f * fade), p + h, q + h, thick * 0.15f, StrokeCap.Round)
    if (len > thick * 2.5f) for (k in 1..2) { val m = p + (q - p) * (k / 3f); drawLine(Hue.bambooDark.copy(alpha = 0.85f * fade), m - n * (thick * 0.36f), m + n * (thick * 0.36f), thick * 0.15f) } }
/** Rope where rods meet. */
internal fun DrawScope.knot(c: Offset, thick: Float, fade: Float = 1f) { drawCircle(Color(0xFF5A3A12).copy(alpha = fade), thick * 0.40f, c); drawCircle(Color(0xFFB98A4A).copy(alpha = fade), thick * 0.20f, c) }

/** For the small shapes of the duck: used and used again, on the one thread that draws. */
private val scratch = Path()
private fun three(a: Offset, b: Offset, c: Offset) = scratch.apply { rewind(); moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }
/** A duckling seen from above, swimming towards [deg] (0 right, clockwise on the screen). */
internal fun DrawScope.duck(c: Offset, deg: Float, s: Float) = rotate(deg, c) {
    drawOval(Color.Black.copy(alpha = 0.16f), c + Offset(-s * 0.95f, -s * 0.52f), Size(s * 1.9f, s * 1.24f))
    drawPath(three(c + Offset(-s * 0.75f, -s * 0.3f), c + Offset(-s * 1.25f, 0f), c + Offset(-s * 0.75f, s * 0.3f)), Color(0xFFF2B21B))
    drawOval(Color(0xFFFFD23F), c + Offset(-s, -s * 0.62f), Size(s * 1.8f, s * 1.24f)); drawOval(Color(0xFFF2B21B), c + Offset(-s * 0.72f, -s * 0.56f), Size(s * 0.95f, s * 0.42f)); drawOval(Color(0xFFF2B21B), c + Offset(-s * 0.72f, s * 0.14f), Size(s * 0.95f, s * 0.42f))
    drawPath(three(c + Offset(s * 1.12f, -s * 0.2f), c + Offset(s * 1.62f, 0f), c + Offset(s * 1.12f, s * 0.2f)), Color(0xFFE8590C)); drawCircle(Color(0xFFFFDD62), s * 0.46f, c + Offset(s * 0.82f, 0f))
    drawCircle(Hue.ink, s * 0.085f, c + Offset(s * 0.98f, -s * 0.24f)); drawCircle(Hue.ink, s * 0.085f, c + Offset(s * 0.98f, s * 0.24f)) }
internal fun heading(a: Offset, b: Offset) = (atan2(b.y - a.y, b.x - a.x) * 180 / PI).toFloat()

/** Words on a Canvas, on a small paper label, centred at [c]. */
internal fun DrawScope.label(set: GeoSetter, text: String, c: Offset, u: Float, color: Color = Hue.ink, paper: Color = Color.White, size: Float = 15f) { val b = set.set(text, display(size.sp, color)); val w = b.w + 12 * u; val h = maxOf(b.h + 7 * u, 20 * u); val x = c.x.coerceIn(minOf(w / 2 + 2 * u, this.size.width / 2), maxOf(this.size.width - w / 2 - 2 * u, this.size.width / 2)); val m = Offset(x, c.y)
    if (paper.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.10f), m + Offset(-w / 2, -h / 2 + 1.5f * u), Size(w, h), CornerRadius(9 * u)); drawRoundRect(paper, m - Offset(w / 2, h / 2), Size(w, h), CornerRadius(9 * u)) }; geo(set, text, m, display(size.sp, color)) }

/** A count at the right end of the bank. */
internal fun DrawScope.tag(set: GeoSetter, text: String, right: Float, y: Float, u: Float, color: Color) { val w = set.set(text, display(16.sp, color)).w + 12 * u; label(set, text, Offset(right - 10 * u - w / 2, y), u, color, size = 16f) }

/** The bank keeps the two kinds of amount apart: the edge as one long line of rods, the inside as squares, ten in a row. */
internal fun DrawScope.shelf(set: GeoSetter, r: Rect, u: Float, rods: Int, squares: Double, unit: Boolean = false, most: Int = 24, glow: Set<Int> = emptySet(), told: Boolean = true) {
    val left = r.left + 14 * u; val room = r.width - 28 * u - 86 * u; val one = min(12 * u, room / most); val y1 = r.top + 16 * u; val th = 7.5f * u
    for (i in 0 until rods) rod(Offset(left + i * one, y1), Offset(left + (i + 1) * one, y1), th, body = if (i in glow) Hue.fresh else Hue.bamboo)
    val side = min(13 * u, (r.height - 38 * u) / 3); val y2 = r.top + 32 * u; val n = squares.toInt(); val rest = squares - n
    for (i in 0 until n + if (rest > 0.02) 1 else 0) { val c = i % 10; val o = Offset(left + c * side + if (c >= 5) 4 * u else 0f, y2 + (i / 10) * side); val w = (side - 2 * u) * (if (i == n) rest.toFloat() else 1f); drawRoundRect(Hue.weedLine, o, Size(w, side - 2 * u), CornerRadius(2 * u)); if (w > 2 * u) drawRoundRect(Hue.weed, o + Offset(u, u), Size(w - 2 * u, side - 4 * u), CornerRadius(1.5f * u)) }
    if (told) { tag(set, if (unit) "$rods m" else "$rods rods", r.right, y1, u, Hue.edge); val whole = kotlin.math.abs(squares - Math.round(squares)) < 0.02; tag(set, if (!whole) "…" else "${Math.round(squares)} " + if (unit) "m²" else "squares", r.right, y2 + 1.35f * side, u, Hue.inside) } }

/** A mat of plain colour with a coloured hem: the inside and the edge, told apart by paint. */
internal fun DrawScope.mat(shape: Path, hem: Float, u: Float, fill: Color = Color(0xFFDDEDBE), line: Color = Hue.edge, shadow: Boolean = true) { if (shadow) { drawContext.canvas.save(); drawContext.canvas.translate(2 * u, 4 * u); drawPath(shape, Color.Black.copy(alpha = 0.12f)); drawContext.canvas.restore() }
    drawPath(shape, fill); drawPath(shape, line, style = Stroke(hem, join = StrokeJoin.Miter)) }
internal fun dash(u: Float, a: Float = 6f, b: Float = 5f) = PathEffect.dashPathEffect(floatArrayOf(a * u, b * u))
