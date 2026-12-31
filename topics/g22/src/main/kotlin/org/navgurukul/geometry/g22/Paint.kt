package org.navgurukul.geometry.g22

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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Three colours carry the idea all through: sea green and rose for the two sides at the corner, gold for the one that faces it. */
internal object Hue {
    val ink = Color(0xFF2B1B12); val cream = Color(0xFFFFF3DC); val deep = Color(0xFF6A3FA0); val deepLight = Color(0xFFFFE27A)
    val a = Color(0xFF00706B); val aLight = Color(0xFF7BE8D8); val aRim = Color(0xFF2BB3A3)
    val b = Color(0xFFB02A62); val bLight = Color(0xFFFFA3C4); val bRim = Color(0xFFE0608F)
    val c = Color(0xFF945200); val cLight = Color(0xFFFFCB52); val cRim = Color(0xFFF2B233)
    val syrup = Color(0xFFE08A1E); val syrupDark = Color(0xFFB05F0E); val syrupLight = Color(0xFFFFC765); val syrupPale = Color(0xFFFFDF9E)
    val tin = Color(0xFF57504D); val tinDark = Color(0xFF342D2B); val tinLight = Color(0xFF8C817B)
    val wood = Color(0xFFD9A05B); val woodDark = Color(0xFF8A5522); val woodLight = Color(0xFFF2C88D)
}
internal enum class Side(val rim: Color, val ink: Color, val light: Color) { A(Hue.aRim, Hue.a, Hue.aLight), B(Hue.bRim, Hue.b, Hue.bLight), C(Hue.cRim, Hue.c, Hue.cLight) }

internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = along(a, b, t)
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun mix(a: Span, b: Span, t: Double) = Span(mix(a.lo, b.lo, t), mix(a.hi, b.hi, t))
internal fun unit(o: Offset): Offset { val l = o.getDistance(); return if (l < 1e-4f) Offset.Zero else o / l }

/** Refills this path with [ps], so that no new one is made for every frame. */
internal fun Path.trace(ps: List<Offset>, closed: Boolean = true): Path { rewind(); ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close(); return this }
internal fun Path.trace(plot: Plot, ps: List<P>, closed: Boolean = true): Path { rewind(); ps.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close(); return this }

/** Words on a small plate, drawn by hand. Kept inside the picture. */
internal fun DrawScope.label(set: GeoSetter, text: String, at: Offset, u: Float, ink: Color, paper: Color? = Color.White, size: Float = 17f) { val st = display(size.sp, ink); val b = set.set(text, st); val hx = b.w / 2 + 7 * u; val hy = b.h / 2 + 5 * u
    val c = Offset(at.x.coerceIn(min(hx + 2 * u, this.size.width / 2), max(this.size.width - hx - 2 * u, this.size.width / 2)), at.y.coerceIn(min(hy + 2 * u, this.size.height / 2), max(this.size.height - hy - 2 * u, this.size.height / 2)))
    if (paper != null) drawRoundRect(paper, c - Offset(hx, hy), Size(2 * hx, 2 * hy), CornerRadius(9 * u)); geo(set, text, c, st) }
/** A label beside the middle of a side, on the far side from [off]. */
internal fun DrawScope.beside(set: GeoSetter, plot: Plot, p: P, q: P, off: P, text: String, u: Float, ink: Color, paper: Color? = Color.White, size: Float = 17f, gap: Float = 6f, at: Float = 0.5f) {
    val a = plot.at(p); val b = plot.at(q); val e = unit(b - a); val c = plot.at(off); var n = Offset(-e.y, e.x); val m = mix(a, b, at); if ((c - m).let { it.x * n.x + it.y * n.y } > 0) n = -n
    val w = set.set(text, display(size.sp, ink)); val far = abs(n.x) * (w.w / 2 + 7 * u) + abs(n.y) * (w.h / 2 + 5 * u) + gap * u; label(set, text, m + n * far, u, ink, paper, size) }

/** How far a label [w] by [h] in the middle of [at] lies from the line from [a] to [b]; 0 when it lies on it. */
internal fun clear(at: Offset, w: Float, h: Float, a: Offset, b: Offset): Float { var least = Float.MAX_VALUE; for (i in 0..40) { val p = mix(a, b, i / 40f); val x = max(0f, abs(p.x - at.x) - w / 2); val y = max(0f, abs(p.y - at.y) - h / 2); least = min(least, x * x + y * y) }; return sqrt(least) }
/** Where along the side from [a] to [b], and on which side of it, a label [w] by [h] keeps clear of all the other [lines] and inside [room], with none of them between it and its own side: as near to the middle as it can be. */
private fun turnTo(o: Offset, a: Offset, b: Offset) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
internal fun crosses(p: Offset, q: Offset, a: Offset, b: Offset) = turnTo(p, q, a) * turnTo(p, q, b) < 0 && turnTo(a, b, p) * turnTo(a, b, q) < 0
internal fun clearest(a: Offset, b: Offset, w: Float, h: Float, gap: Float, lines: List<Pair<Offset, Offset>>, room: Size): Offset { val e = unit(b - a); var best = (a + b) / 2f; var most = -1e9f
    for (far in GAPS) for (t in SPOTS) for (s in 0..1) { val n = if (s == 0) Offset(-e.y, e.x) else Offset(e.y, -e.x); val m = mix(a, b, t); val c = m + n * (abs(n.x) * w / 2 + abs(n.y) * h / 2 + gap * far); val out = max(0f, max(max(w / 2 - c.x, c.x + w / 2 - room.width), max(h / 2 - c.y, c.y + h / 2 - room.height)))
        val free = lines.minOf { clear(c, w, h, it.first, it.second) }; val v = (if (free <= 0.3f * gap) -9 * gap else min(free, 1.6f * gap)) - (if (lines.any { crosses(m, c, it.first, it.second) }) 5 * gap else 0f) - 8 * out - gap * abs(t - 0.5f) - 0.35f * gap * (far - 1); if (v > most) { most = v; best = c } }
    return best }
private val GAPS = floatArrayOf(1f, 2.5f, 4f); private val SPOTS = floatArrayOf(0.5f, 0.42f, 0.58f, 0.34f, 0.66f, 0.26f, 0.74f, 0.18f, 0.82f)

/** A square tin tray seen from above. [corners] as [squareOn] gives them: the first two lie on the side of the triangle. [full] of it is covered with jaggery, from that side outwards. */
internal fun DrawScope.tray(plot: Plot, corners: List<P>, side: Side, path: Path, u: Float, full: Float = 0f, hands: Double = 0.0, time: Float = 0f, still: Boolean = true, faint: Float = 1f) {
    val o = corners.map(plot::at); val rim = min(7 * u, (o[1] - o[0]).getDistance() * 0.16f)
    path.trace(o); drawContext.canvas.save(); drawContext.canvas.translate(1.5f * u, 4 * u); drawPath(path, Color.Black.copy(alpha = 0.28f * faint)); drawContext.canvas.restore()
    drawPath(path, Hue.tin.copy(alpha = faint)); clipPath(path) {
        // Light falls across the tin from one side.
        drawLine(Hue.tinLight.copy(alpha = 0.22f * faint), mix(o[3], o[0], 0.25f), mix(o[2], o[3], 0.35f), (o[1] - o[0]).getDistance() * 0.22f)
        val n = kotlin.math.floor(hands + 1e-6).toInt(); if (n in 2..20 && (o[1] - o[0]).getDistance() / hands > 9 * u) { val c = Color.White.copy(alpha = 0.13f * faint); for (i in 1..n) { val t = (i / hands).toFloat(); if (t < 0.995f) { drawLine(c, mix(o[0], o[1], t), mix(o[3], o[2], t), 1.2f * u); drawLine(c, mix(o[0], o[3], t), mix(o[1], o[2], t), 1.2f * u) } } }
        if (full > 0.001f) syrup(o, full, u, time, still, hands) }
    drawPath(path, side.rim.copy(alpha = faint), style = Stroke(rim * 2, join = StrokeJoin.Miter)).also { drawPath(path, lerp(side.rim, Color.Black, 0.45f).copy(alpha = faint), style = Stroke(1.4f * u, join = StrokeJoin.Miter)) }
}
/** Jaggery in a tray, as far as [full] of the way. Its front edge is alive while it moves. */
private fun DrawScope.syrup(o: List<Offset>, full: Float, u: Float, time: Float, still: Boolean, hands: Double) {
    val a = mix(o[0], o[3], full.coerceAtMost(1f)); val b = mix(o[1], o[2], full.coerceAtMost(1f)); val p = SCRATCH; p.rewind(); p.moveTo(o[0].x, o[0].y); p.lineTo(o[1].x, o[1].y); p.lineTo(b.x, b.y)
    val n = 14; val out = unit(o[3] - o[0]); val wave = if (still || full >= 0.999f) 0f else 2.2f * u
    for (i in 1 until n) { val t = i / n.toFloat(); val q = mix(b, a, t) + out * (wave * sin(t * 13f + time * 7f)); p.lineTo(q.x, q.y) }
    p.lineTo(a.x, a.y); p.close(); drawPath(p, Hue.syrup)
    clipPath(p) { val m = (o[0] + o[2]) / 2f; val w = (o[1] - o[0]).getDistance(); val shine = m + (o[3] - o[1]) * 0.22f; for (i in 0..4) drawCircle(Hue.syrupLight.copy(alpha = 0.13f), w * (0.50f - 0.09f * i), shine)
        val k = kotlin.math.floor(hands + 1e-6).toInt(); if (k in 1..20 && w / hands > 9 * u) { val c = Hue.syrupDark.copy(alpha = 0.5f); for (i in 1..k) { val t = (i / hands).toFloat(); if (t < 0.995f) { drawLine(c, mix(o[0], o[1], t), mix(o[3], o[2], t), 1.2f * u); drawLine(c, mix(o[0], o[3], t), mix(o[1], o[2], t), 1.2f * u) } } }
        for (i in 0..4) { val t = (0.17f + 0.37f * i) % 1f; val s = (0.31f + 0.23f * i) % 1f; val x = mix(mix(o[0], o[1], t), mix(o[3], o[2], t), s); val r = (1.6f + (i % 3)) * u * (if (still) 1f else 1f + 0.25f * sin(time * 1.6f + i)); drawCircle(Hue.syrupPale.copy(alpha = 0.7f), r, x, style = Stroke(1.1f * u)) } }
    if (full < 0.999f) drawLine(Hue.syrupLight, a, b, 2.4f * u) }
private val SCRATCH = Path()

/** What ran over, lying round three sides of the tray that stands on the line from [l] to [r]: it covers [far] hands beyond the rim, so just the true spare. */
internal fun DrawScope.puddle(plot: Plot, l: P, r: P, far: Double, path: Path, u: Float) { if (far < 0.004) return; val c = r.x - l.x; val d = plot.px(far); val a = plot.at(l); val b = plot.at(r); val t = plot.at(P(l.x, c)); val e = plot.at(P(r.x, c))
    path.rewind(); path.moveTo(a.x - d, a.y); path.lineTo(t.x - d, t.y); path.arcTo(Rect(t, d), 180f, 90f, false); path.lineTo(e.x, e.y - d); path.arcTo(Rect(e, d), 270f, 90f, false); path.lineTo(b.x + d, b.y); path.close()
    drawPath(path, Hue.syrupDark); drawContext.canvas.save(); drawContext.canvas.translate(0f, -1.5f * u); drawPath(path, Hue.syrup); drawContext.canvas.restore(); drawPath(path, Hue.syrupLight.copy(alpha = 0.7f), style = Stroke(1.6f * u)) }

/** The wooden block: grain, a brass edge on the two faces that meet in its true corner. */
internal fun DrawScope.block(corners: List<Offset>, path: Path, u: Float, fits: Boolean = false) { path.trace(corners); drawContext.canvas.save(); drawContext.canvas.translate(1.5f * u, 3 * u); drawPath(path, Color.Black.copy(alpha = 0.30f)); drawContext.canvas.restore()
    drawPath(path, Hue.wood); val (o, p, q, r) = corners; for (i in 1..4) { val t = i / 5f + 0.03f * (i % 2); drawLine(Hue.woodDark.copy(alpha = 0.35f), mix(o, r, t), mix(p, q, t + 0.02f), 1.3f * u) }
    drawPath(path, Hue.woodDark, style = Stroke(2 * u, join = StrokeJoin.Miter)); val c = if (fits) Color(0xFF3FA34D) else Hue.cRim; drawLine(c, o, mix(o, p, 0.96f), 4.5f * u); drawLine(c, o, mix(o, r, 0.96f), 4.5f * u); drawCircle(c, 2.6f * u, o) }
/** A square block of side [s] pixels lying loose, its true corner nearest to the way [turn] points (degrees, as on the screen). */
internal fun loose(at: Offset, s: Float, turn: Double): List<Offset> { val e = Offset(cos(turn * PI / 180).toFloat(), sin(turn * PI / 180).toFloat()); val n = Offset(-e.y, e.x); val o = at - e * (s / 2) - n * (s / 2); return listOf(o, o + e * s, o + e * s + n * s, o + n * s) }

/** A painted stick with its ends rounded and a light running along it. */
internal fun DrawScope.stick(a: Offset, b: Offset, color: Color, u: Float, wide: Float = 9f, faint: Float = 1f) { val w = wide * u; drawLine(Color.Black.copy(alpha = 0.22f * faint), a + Offset(1.5f * u, 3 * u), b + Offset(1.5f * u, 3 * u), w, StrokeCap.Round); drawLine(lerp(color, Color.Black, 0.35f).copy(alpha = faint), a, b, w, StrokeCap.Round); drawLine(color.copy(alpha = faint), a, b, w - 2.6f * u, StrokeCap.Round)
    val n = unit(b - a).let { Offset(it.y, -it.x) }.let { if (it.y > 0 || it.y == 0f && it.x > 0) -it else it }; drawLine(Color.White.copy(alpha = 0.45f * faint), a + n * (w * 0.2f), b + n * (w * 0.2f), 1.6f * u, StrokeCap.Round) }
/** An elastic: two thin strands, thinner the more it is pulled. */
internal fun DrawScope.elastic(a: Offset, b: Offset, color: Color, u: Float, wide: Float = 5f) { drawLine(Color.Black.copy(alpha = 0.18f), a + Offset(1.5f * u, 3 * u), b + Offset(1.5f * u, 3 * u), wide * u, StrokeCap.Round); drawLine(lerp(color, Color.Black, 0.25f), a, b, wide * u, StrokeCap.Round); drawLine(lerp(color, Color.White, 0.35f), a, b, wide * 0.35f * u, StrokeCap.Round) }
internal fun DrawScope.pin(c: Offset, u: Float, r: Float = 6f) { drawCircle(Color.Black.copy(alpha = 0.25f), r * u, c + Offset(1 * u, 2.5f * u)); drawCircle(Color(0xFF6E6A73), r * u, c); drawCircle(Color(0xFFD9D6DE), r * 0.62f * u, c); drawCircle(Color.White, r * 0.22f * u, c - Offset(1.5f * u, 1.5f * u)) }
/** A round handle that says "pull me", with two small heads along [way]. */
internal fun DrawScope.handle(c: Offset, way: Offset, u: Float, held: Boolean = false, color: Color = Color(0xFF9347DD)) { drawCircle(color.copy(alpha = 0.20f), (if (held) 25 else 20) * u, c); drawCircle(Color.White, 14 * u, c); drawCircle(color, 11.5f * u, c); val e = unit(way); val n = Offset(-e.y, e.x)
    for (s in listOf(1f, -1f)) { val t = c + e * (7.5f * s * u); val b = c + e * (3.2f * s * u); drawLine(Color.White, t, b + n * (4 * u), 2.2f * u, StrokeCap.Round); drawLine(Color.White, t, b - n * (4 * u), 2.2f * u, StrokeCap.Round) } }
internal fun dash(u: Float, on: Float = 7f, off: Float = 7f) = PathEffect.dashPathEffect(floatArrayOf(on * u, off * u))
/** The square mark in a corner that is known to be square, big enough to be seen on a picture with thick sides. */
internal fun DrawScope.squareMark(v: Offset, a: Offset, b: Offset, u: Float, color: Color, size: Float = 15f, path: Path = SCRATCH) { val s = min(size * u, min((a - v).getDistance(), (b - v).getDistance()) * 0.4f); val e = unit(a - v) * s; val n = unit(b - v) * s; path.rewind(); path.moveTo(v.x + e.x, v.y + e.y); path.lineTo(v.x + e.x + n.x, v.y + e.y + n.y); path.lineTo(v.x + n.x, v.y + n.y); drawPath(path, color, style = Stroke(2.6f * u, join = StrokeJoin.Miter)) }

/** Smoke-dark wood, with the light of the fire coming from below. */
internal val SHED = Brush.verticalGradient(listOf(Color(0xFF1F2A2C), Color(0xFF2A3331), Color(0xFF3B3329), Color(0xFF5A3A20)))
/** Boards of the counter, and the glow of the fire on them. */
private var glowFor = Size.Zero; private var glow: Brush? = null // made once for a place of one size, not for every frame
internal fun DrawScope.boards(u: Float) { val c = Color(0xFF0F1617).copy(alpha = 0.30f); val h = 74 * u; var y = 26 * u; var i = 0; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1.6f * u); val x = size.width * (0.22f + 0.31f * (i % 3)); drawLine(c, Offset(x, y), Offset(x, y + h), 1.6f * u); y += h; i++ }
    if (glow == null || glowFor != size) { glowFor = size; glow = Brush.radialGradient(listOf(Color(0x33FF9A3C), Color.Transparent), Offset(size.width / 2, size.height * 1.02f), size.width * 0.95f) }; drawRect(glow!!) }
