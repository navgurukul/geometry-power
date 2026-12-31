package org.navgurukul.geometry.g24

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// A right triangle in any pose, never squashed: its three sides, its corners, and who is called what from where.

/** Corner 0 is the marked one, 1 the square one, 2 the far end. */
internal class Bare(val pts: List<P>, val a: Double) { val look = Look.of(pts, closed = true)
    companion object { /** One whose marked corner is [a]°, posed for this learner's eye and sometimes mirrored. */
        fun of(stage: Stage, a: Double): Bare { val flat = rightAngled(10.0, a); val ps = if (stage.rng.nextBoolean()) flat.map { P(-it.x, it.y) } else flat; return Bare(stage.pose().pose(ps, stage.rng), a) } } }
/** The same triangle on the screen. */
internal class Laid(private val b: Bare, area: Size, left: Float, top: Float, right: Float, bottom: Float) { val pts: List<Offset>; val k: Float
    init { val x0 = b.pts.minOf { it.x }; val x1 = b.pts.maxOf { it.x }; val y0 = b.pts.minOf { it.y }; val y1 = b.pts.maxOf { it.y }; val w = area.width - left - right; val h = area.height - top - bottom; k = min(w / (x1 - x0), h / (y1 - y0)).toFloat()
        pts = b.pts.map { Offset(left + w / 2 + ((it.x - (x0 + x1) / 2) * k).toFloat(), top + h / 2 - ((it.y - (y0 + y1) / 2) * k).toFloat()) } }
    val middle = (pts[0] + pts[1] + pts[2]) / 3f
    fun ends(r: Role) = when (r) { Role.ADJ -> pts[0] to pts[1]; Role.OPP -> pts[1] to pts[2]; Role.HYP -> pts[0] to pts[2] }
    fun mid(r: Role) = ends(r).let { (a, c) -> (a + c) / 2f }
    /** One pixel straight out of the triangle across side [r]. */
    fun out(r: Role): Offset { val (a, c) = ends(r); val u = c - a; val n = Offset(-u.y, u.x) / u.getDistance(); return if (((middle - a).let { it.x * n.x + it.y * n.y }) > 0) -n else n }
    fun beside(r: Role, px: Float) = mid(r) + out(r) * px
    /** The side a tap at [o] means, or null when it is nearer than none. */
    fun side(o: Offset, near: Float): Role? = Role.entries.map { r -> val (a, c) = ends(r); r to gap(o, a, c) }.minBy { it.second }.takeIf { it.second <= near }?.first
    private fun gap(p: Offset, a: Offset, c: Offset): Float { val u = c - a; val t = (((p - a).x * u.x + (p - a).y * u.y) / (u.x * u.x + u.y * u.y)).coerceIn(0f, 1f); return (p - (a + u * t)).getDistance() } }

/** The corner at [o] between the lines to [p] and [q], [r] dp out. */
internal fun DrawScope.corner(path: Path, o: Offset, p: Offset, q: Offset, r: Float, color: Color, fill: Boolean = true, w: Float = 2.8f) { val a = atan2((p - o).y, (p - o).x); var by = atan2((q - o).y, (q - o).x) - a; while (by > PI) by -= (2 * PI).toFloat(); while (by < -PI) by += (2 * PI).toFloat(); val k = dp(r); path.rewind(); if (fill) path.moveTo(o.x, o.y)
    for (i in 0..16) { val t = a + by * i / 16; val e = o + Offset(cos(t), sin(t)) * k; if (i == 0 && !fill) path.moveTo(e.x, e.y) else path.lineTo(e.x, e.y) }
    if (fill) { path.close(); drawPath(path, color.copy(alpha = 0.32f)); path.rewind(); for (i in 0..16) { val t = a + by * i / 16; val e = o + Offset(cos(t), sin(t)) * k; if (i == 0) path.moveTo(e.x, e.y) else path.lineTo(e.x, e.y) } }; drawPath(path, color, style = Stroke(dp(w), cap = StrokeCap.Round)) }
/** Where the size of that corner is written: along its middle line, further out when the corner is narrow. */
internal fun DrawScope.inside(o: Offset, p: Offset, q: Offset, r: Float): Offset { val u = (p - o) / (p - o).getDistance(); val v = (q - o) / (q - o).getDistance(); val m = u + v; val l = max(m.getDistance(), 1e-3f); val half = kotlin.math.acos((l / 2).coerceIn(0f, 1f)); return o + m / l * max(dp(r), dp(17f) / max(sin(half), 0.2f)) }
/** The small square of a square corner. */
internal fun DrawScope.squareMark(path: Path, o: Offset, p: Offset, q: Offset, color: Color, r: Float = 15f) { val u = (p - o) / (p - o).getDistance() * dp(r); val v = (q - o) / (q - o).getDistance() * dp(r); path.rewind(); (o + u).let { path.moveTo(it.x, it.y) }; (o + u + v).let { path.lineTo(it.x, it.y) }; (o + v).let { path.lineTo(it.x, it.y) }; drawPath(path, color, style = Stroke(dp(2.6f), join = StrokeJoin.Miter)) }
/** The whole triangle: paper, its three sides, the square mark. [lit]: sides in their own colour, seen from the marked corner. */
internal fun DrawScope.bare(path: Path, l: Laid, paper: Color, line: Color, lit: Set<Role> = emptySet(), dark: Boolean = false, w: Float = 4f) { path.again(3, true) { l.pts[it] }; drawPath(path, paper); drawPath(path, line, style = Stroke(dp(w), join = StrokeJoin.Round)); for (r in lit) { val (a, c) = l.ends(r); drawLine(Color.White.copy(alpha = if (dark) 0.25f else 0.7f), a, c, dp(w + 8f), StrokeCap.Round); drawLine(Hue.of(r, dark), a, c, dp(w + 2.4f), StrokeCap.Round) }; squareMark(path, l.pts[1], l.pts[0], l.pts[2], line) }
/** Words beside a side, their plate just clear of it. */
internal fun DrawScope.beside(set: GeoSetter, l: Laid, r: Role, text: String, back: Color, ink: Color = Color.White, size: Int = 16, off: Float = 20f) { val n = l.out(r); val wide = dp(text.length * size * 0.29f); label(set, text, l.mid(r) + n * (if (off < 0) dp(off) - abs(n.x) * wide else dp(off) + abs(n.x) * wide), back, ink, size) }
/** Words that run along a side, just outside it, turned with it so that a long word needs no more room than a short one. Never upside down. */
internal fun DrawScope.alongside(set: GeoSetter, l: Laid, r: Role, text: String, back: Color, ink: Color = Color.White, size: Int = 15, off: Float = 20f) { val b = set.set(text, display(size.sp, ink)); val (p, q) = l.ends(r); var a = Math.toDegrees(atan2(q.y - p.y, q.x - p.x).toDouble()); while (a > 90.5) a -= 180; while (a <= -89.5) a += 180; val o = l.beside(r, dp(off)); val w = b.w + dp(13f); val h = b.h + dp(9f)
    withTransform({ rotate(a.toFloat(), o) }) { drawRoundRect(back, o - Offset(w / 2, h / 2), Size(w, h), CornerRadius(dp(6f))); b.draw(this, o - Offset(b.w / 2, b.h / 2)) } }
