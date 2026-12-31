package org.navgurukul.geometry.g21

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
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal object Hue {
    val ink = Color(0xFF2C211C); val deep = Color(0xFF7A3FA8)
    /** Along the base. */ val along = Color(0xFF1B63B0); val alongLight = Color(0xFF9CD0FF)
    /** Square-on to it. */ val up = Color(0xFFB8174F); val upLight = Color(0xFFFFA9C2)
    /** What is covered. */ val cover = Color(0xFF9A4708); val coverLight = Color(0xFFFFC98F)
    /** Earth fresh from the cut, and the same as paper. */ val clay = Color(0xFFE77B3C); val clayDark = Color(0xFFB34F18); val clayLight = Color(0xFFF7A56C)
    val stone = Color(0xFFBFB6A8); val stoneDark = Color(0xFF7D7365); val stoneLight = Color(0xFFDDD6CA)
    val grass = Color(0xFF6FAE3B); val grassDark = Color(0xFF47801F); val shoot = Color(0xFF9BD157)
    val paper = Color(0xFFFFF8EA)
}

/** Units on the screen: where [o] lies, how many pixels a unit takes, and how far the page is turned. y goes up. */
internal class V(val o: Offset, val u: Float, val turn: Double = 0.0) {
    private val c = cos(turn * PI / 180); private val s = sin(turn * PI / 180)
    fun at(x: Double, y: Double) = Offset((o.x + u * (x * c - y * s)).toFloat(), (o.y - u * (x * s + y * c)).toFloat())
    fun at(p: P) = at(p.x, p.y)
    fun back(q: Offset): P { val x = (q.x - o.x) / u.toDouble(); val y = (o.y - q.y) / u.toDouble(); return P(x * c + y * s, y * c - x * s) }
    /** The same point in the turned plane that [plot] uses. */
    fun r(p: P) = P(p.x * c - p.y * s, p.x * s + p.y * c)
    /** For the kit's marks and words, which know nothing of turned pages: give them points through [r]. */
    fun plot(size: Size) = Plot(Rect(Offset.Zero, size), Span(P(((0 - o.x) / u).toDouble(), ((o.y - size.height) / u).toDouble()), P(((size.width - o.x) / u).toDouble(), (o.y / u).toDouble())))
    companion object {
        /** Fits [ps] into the middle of [r], after turning; [most] pixels to a unit at the highest. */
        fun fit(ps: List<P>, r: Rect, turn: Double = 0.0, most: Float = 1e6f): V { val z = V(Offset.Zero, 1f, turn); val q = ps.map { z.at(it) }; val l = q.minOf { it.x }; val t = q.minOf { it.y }; val w = q.maxOf { it.x } - l; val h = q.maxOf { it.y } - t
            val u = min(most, min(r.width / w.coerceAtLeast(1e-3f), r.height / h.coerceAtLeast(1e-3f))); return V(Offset(r.center.x - (l + w / 2) * u, r.center.y - (t + h / 2) * u), u, turn) }
    }
}
/** How a figure is turned to stretch this learner's eye, in degrees; and how much of the room it takes. */
internal class Sat(val turn: Double, val small: Float)
internal fun Stage.sit(corners: List<P>): Sat { val k = pose(); val f = k.copy(small = 0.0).posing(corners, rng); return Sat((f(P(1, 0)) - f(P(0, 0))).dir, (1 - 0.35 * k.small).toFloat()) }
/** What was really drawn, for the app: the outline as it lies on the screen, in a place [wide] pixels across. */
internal fun V.look(ps: List<P>, wide: Float, marked: Double = 1.0, others: Int = 0) = Look.of(ps.map { at(it) }.map { P(it.x.toDouble(), -it.y.toDouble()) }, room = wide.toDouble(), marked = marked, others = others)
/** The same, when only the turn matters. */
internal fun lookAt(ps: List<P>, turn: Double = 0.0) = Look.of(ps.map { V(Offset.Zero, 1f, turn).r(it) })
/** How far the base is from lying level, 0 to 180. */
internal fun turned(turn: Double) = turn.mod(360.0).let { if (it > 180) 360 - it else it }

internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun Path.trace(ps: List<Offset>, closed: Boolean = true) = apply { rewind(); ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
internal fun Path.lay(v: V, ps: List<P>, closed: Boolean = true) = apply { rewind(); ps.forEachIndexed { i, q -> val p = v.at(q); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
internal class Dashes(u: Float) { val fine = PathEffect.dashPathEffect(floatArrayOf(5 * u, 5 * u)); val long = PathEffect.dashPathEffect(floatArrayOf(9 * u, 6 * u)) }

/** Words on a Canvas, on a small paper label, centred at [c] and kept on the screen. */
internal fun DrawScope.label(set: GeoSetter, text: String, c: Offset, u: Float, color: Color = Hue.ink, paper: Color = Color.White, size: Float = 15f) { val st = display(size.sp, color); val b = set.set(text, st); val w = b.w + 12 * u; val h = maxOf(b.h + 8 * u, 21 * u); val m = Offset(c.x.coerceIn(minOf(w / 2 + 3 * u, this.size.width / 2), maxOf(this.size.width - w / 2 - 3 * u, this.size.width / 2)), c.y.coerceIn(minOf(h / 2 + 2 * u, this.size.height / 2), maxOf(this.size.height - h / 2 - 2 * u, this.size.height / 2)))
    if (paper.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.12f), m + Offset(-w / 2, -h / 2 + 1.5f * u), Size(w, h), CornerRadius(8 * u)); drawRoundRect(paper, m - Offset(w / 2, h / 2), Size(w, h), CornerRadius(8 * u)) }; geo(set, text, m, st) }

/** Slanting lines inside [shape]: a part that is empty, or not there. */
internal fun DrawScope.strokes(shape: Path, u: Float, color: Color, gap: Float = 8f, wide: Float = 1.6f) { val b = shape.getBounds(); if (b.isEmpty) return
    clipPath(shape) { var x = b.left - b.height; while (x < b.right) { drawLine(color, Offset(x, b.bottom), Offset(x + b.height, b.top), wide * u); x += gap * u } } }

/** A length measured square-on: a dashed line from [a] to its foot [f], and the small square in the corner there. [along] points along the base. */
internal fun DrawScope.squareOn(v: V, a: P, f: P, along: P, u: Float, d: Dashes, color: Color = Hue.up, wide: Float = 2.6f) { val s = v.at(a); val e = v.at(f); drawLine(color, s, e, wide * u, StrokeCap.Butt, d.fine); val long = (s - e).getDistance(); if (long < 12 * u) return
    val k = min(12 * u, long * 0.4f) / v.u.toDouble(); val p = f + along.unit * k; val n = (a - f).unit * k; drawLine(color, v.at(p), v.at(p + n), 2 * u); drawLine(color, v.at(p + n), v.at(f + n), 2 * u) }

/** A bracket along a side with ends, [off] pixels outside it. */
internal fun DrawScope.span(a: Offset, b: Offset, off: Float, u: Float, color: Color) { val d = (b - a) / (b - a).getDistance().coerceAtLeast(0.1f); val n = Offset(-d.y, d.x) * off; val t = Offset(-d.y, d.x) * (5 * u); drawLine(color, a + n, b + n, 2 * u, StrokeCap.Round); drawLine(color, a + n - t, a + n + t, 2 * u, StrokeCap.Round); drawLine(color, b + n - t, b + n + t, 2 * u, StrokeCap.Round) }

/** A round grip with arrows: this can be pulled. [way] is the direction it moves in. */
internal fun DrawScope.grip(c: Offset, way: Offset, u: Float, color: Color = Hue.ink, glow: Float = 0f, both: Boolean = true) { if (glow > 0) drawCircle(color.copy(alpha = 0.16f), (19 + 5 * glow) * u, c); drawCircle(Color.White, 14 * u, c); drawCircle(color, 14 * u, c, style = Stroke(2.6f * u))
    fun head(d: Offset) { val n = Offset(-d.y, d.x); val tip = c + d * (9 * u); drawLine(color, tip, tip - d * (5 * u) + n * (4.5f * u), 2.4f * u, StrokeCap.Round); drawLine(color, tip, tip - d * (5 * u) - n * (4.5f * u), 2.4f * u, StrokeCap.Round) }
    drawLine(color, c - way * (if (both) 7 * u else 6 * u), c + way * (7 * u), 2.4f * u, StrokeCap.Round); head(way); if (both) head(-way) }

/** Paper lying on something: a soft shadow, its colour, a fine edge. */
internal fun DrawScope.sheet(shape: Path, u: Float, fill: Color, line: Color, lift: Float = 0f, wide: Float = 2.4f) { val c = drawContext.canvas; c.save(); c.translate((1.5f + 3 * lift) * u, (3 + 9 * lift) * u); drawPath(shape, Color.Black.copy(alpha = 0.16f - 0.04f * lift)); c.restore(); drawPath(shape, fill); drawPath(shape, line, style = Stroke(wide * u, join = StrokeJoin.Round)) }

internal fun down(a: Color, b: Color, c: Color) = Brush.verticalGradient(listOf(a, b, c))
