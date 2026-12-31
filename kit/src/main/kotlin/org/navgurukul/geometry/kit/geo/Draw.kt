package org.navgurukul.geometry.kit.geo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

/** A box in the plane, from its lowest left corner to its highest right one. */
data class Span(val lo: P, val hi: P) {
    val w get() = hi.x - lo.x
    val h get() = hi.y - lo.y
    val mid get() = (lo + hi) / 2.0
    fun has(p: P) = p.x in lo.x..hi.x && p.y in lo.y..hi.y
    /** Pulls a point back inside. */
    fun keep(p: P) = P(p.x.coerceIn(lo.x, hi.x), p.y.coerceIn(lo.y, hi.y))
    /** Bigger all round by [by] steps. */
    fun wider(by: Double) = Span(lo - P(by, by), hi + P(by, by))
    companion object {
        fun of(ps: Iterable<P>) = Span(P(ps.minOf { it.x }, ps.minOf { it.y }), P(ps.maxOf { it.x }, ps.maxOf { it.y }))
        fun of(c: Circle) = Span(c.c - P(c.r, c.r), c.c + P(c.r, c.r))
    }
}

/**
 * Where a piece of the plane sits on the screen: one scale both ways, so no figure is ever stretched, and y turned over so it grows up.
 * Cheap to make, so make it inside the draw block. Everything drawn through a plot is remembered in [ink] until [names] has used it, which is
 * how words know what to keep clear of: draw [names] last. A plot kept for longer than one drawing needs `plot.ink.clear()` at the start.
 */
class Plot(val rect: Rect, val bounds: Span) {
    /** Pixels in one step of the plane. */
    val scale = min(rect.width / max(bounds.w, 1e-9), rect.height / max(bounds.h, 1e-9)).toFloat()
    val ink = Ink()
    /** Points drawn as big beads: a corner there is marked further out, where it can be seen. */
    val beads = HashSet<P>()
    private val c = bounds.mid
    fun at(p: P) = Offset((rect.center.x + (p.x - c.x) * scale).toFloat(), (rect.center.y - (p.y - c.y) * scale).toFloat())
    fun back(o: Offset) = P(c.x + (o.x - rect.center.x) / scale, c.y - (o.y - rect.center.y) / scale)
    /** A length in pixels, and back. */
    fun px(steps: Double) = (steps * scale).toFloat()
    fun steps(px: Float) = px / scale.toDouble()
    /** The part of the plane that [area] of the screen shows. */
    fun seen(area: Rect = rect) = Span(back(Offset(area.left, area.bottom)), back(Offset(area.right, area.top)))
    companion object {
        /** Fits [ps] in the middle of [size] with [pad] pixels free all round (28dp leaves room for letters). [most] stops a tiny figure being blown up: pixels in one step. */
        fun fit(ps: Iterable<P>, size: Size, pad: Float, most: Float = Float.MAX_VALUE) = fit(Span.of(ps), size, pad, most)
        fun fit(span: Span, size: Size, pad: Float, most: Float = Float.MAX_VALUE): Plot {
            val r = Rect(pad, pad, max(pad + 1, size.width - pad), max(pad + 1, size.height - pad)); val s = Span(span.lo, P(max(span.hi.x, span.lo.x + 1e-6), max(span.hi.y, span.lo.y + 1e-6)))
            val k = min(r.width / s.w, r.height / s.h); return if (k <= most) Plot(r, s) else { val m = s.mid; val h = P(r.width / most / 2.0, r.height / most / 2.0); Plot(r, Span(m - h, m + h)) } }
    }
}

/** The usual inside of a figure: pale lilac, clean on white and on the app's green ground, and thin enough to read a number line through. */
val SOFT = Color(0xFFDCC2FF).copy(alpha = 0.48f)
/** The one set of pen widths. */
object Nib { val line = 3.dp; val thin = 2.dp; val mark = 2.5.dp; val point = 4.5.dp /* from middle to edge */; val clear = 5.dp }

private fun DrawScope.dashes(w: Float) = PathEffect.dashPathEffect(floatArrayOf(w * 2.1f, w * 2.7f))
private operator fun Offset.times(k: Double) = this * k.toFloat()
private fun unit(o: Offset): Offset { val l = o.getDistance(); return if (l < 1e-6f) Offset.Zero else o / l }
private fun left(o: Offset) = Offset(o.y, -o.x)

/** The piece from [a] to [b]. [upTo] below 1 draws only the start of it, for a line that grows. */
fun DrawScope.side(plot: Plot, a: P, b: P, color: Color = Ella.ink, width: Dp = Nib.line, dash: Boolean = false, upTo: Float = 1f) {
    if (upTo <= 0f) return
    val s = plot.at(a); val e = plot.at(b).let { s + (it - s) * upTo }; stroke(plot, s, e, color, width.toPx(), dash) }
private fun DrawScope.stroke(plot: Plot, s: Offset, e: Offset, color: Color, w: Float, dash: Boolean) {
    drawLine(color, s, e, w, StrokeCap.Round, if (dash) dashes(w) else null); plot.ink.line(s, e, w / 2) }

/** A soft wide band under a side, for "this one": draw it before the side. */
fun DrawScope.glow(plot: Plot, a: P, b: P, color: Color = Ella.sun, width: Dp = 16.dp) { val s = plot.at(a); val e = plot.at(b); drawLine(color.copy(alpha = color.alpha * 0.55f), s, e, width.toPx(), StrokeCap.Round); plot.ink.line(s, e, width.toPx() / 2) }

/** The whole line through [a] and [b]: it runs off the edges of the drawing. With [arrows] it stops just inside them, a head at each end. */
fun DrawScope.line(plot: Plot, a: P, b: P, color: Color = Ella.ink, width: Dp = Nib.line, arrows: Boolean = false, dash: Boolean = false) = endless(plot, a, b, color, width, arrows, dash, both = true)
/** From [a] through [b] and on past the edge. */
fun DrawScope.ray(plot: Plot, a: P, b: P, color: Color = Ella.ink, width: Dp = Nib.line, arrow: Boolean = false, dash: Boolean = false) = endless(plot, a, b, color, width, arrow, dash, both = false)
private fun DrawScope.endless(plot: Plot, a: P, b: P, color: Color, width: Dp, heads: Boolean, dash: Boolean, both: Boolean) {
    val s = plot.at(a); val d = unit(plot.at(b) - s); if (d == Offset.Zero) return
    val m = if (heads) 9.dp.toPx() else -width.toPx() * 2; val t = through(s, d, m, m, size.width - m, size.height - m) ?: return
    val from = if (both) t.start else max(0f, t.start); if (t.endInclusive <= from) return
    val p = s + d * from; val q = s + d * t.endInclusive
    stroke(plot, p, q, color, width.toPx(), dash); if (heads) { head(plot, q, d, color, width.toPx()); if (both) head(plot, p, -d, color, width.toPx()) } }
/** How far along from [s] in direction [d] the box is entered and left; null when missed. */
private fun through(s: Offset, d: Offset, l: Float, t: Float, r: Float, b: Float): ClosedFloatingPointRange<Float>? { var from = -1e6f; var to = 1e6f
    for ((x, v, lo, hi) in arrayOf(floatArrayOf(s.x, d.x, l, r), floatArrayOf(s.y, d.y, t, b))) { if (abs(v) < 1e-6f) { if (x < lo || x > hi) return null } else { val u = (lo - x) / v; val w = (hi - x) / v; from = max(from, min(u, w)); to = min(to, max(u, w)) } }
    return if (to > from) from..to else null }
/** An open arrowhead with its tip at [tip]. */
private fun DrawScope.head(plot: Plot, tip: Offset, d: Offset, color: Color, w: Float) { val k = max(9.dp.toPx(), w * 3); val n = left(d); val p = tip - d * k * 0.9f + n * k * 0.62f; val q = tip - d * k * 0.9f - n * k * 0.62f
    drawPath(Path().apply { moveTo(p.x, p.y); lineTo(tip.x, tip.y); lineTo(q.x, q.y) }, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)); plot.ink.line(p, tip, w / 2); plot.ink.line(tip, q, w / 2) }
/** An arrow from [a] to [b], for a slide, a step or a push. */
fun DrawScope.arrow(plot: Plot, a: P, b: P, color: Color = Ella.purple, width: Dp = Nib.line, dash: Boolean = false) { val s = plot.at(a); val e = plot.at(b); if ((e - s).getDistance() < 1f) return; stroke(plot, s, e, color, width.toPx(), dash); head(plot, e, unit(e - s), color, width.toPx()) }

/** A point. [open] leaves it hollow (not included, or wanted here); [grip] makes the bigger bead that says "pull me". */
fun DrawScope.dot(plot: Plot, p: P, color: Color = Ella.ink, r: Dp = Nib.point, open: Boolean = false, grip: Boolean = false, ground: Color = Ella.white) {
    val c = plot.at(p); val k = if (grip) 9.dp.toPx() else r.toPx()
    if (grip) { halo(plot, p, color); drawCircle(ground, k + 2.dp.toPx(), c); drawCircle(color, k, c) }
    else if (open) { drawCircle(ground, k, c); drawCircle(color, k, c, style = Stroke(Nib.mark.toPx())) }
    else drawCircle(color, k, c)
    plot.ink.dot(c, if (grip) 13.dp.toPx() else k) }

/** The soft ring round a bead. [more] makes it bigger, for a point that is being held. Goes under the lines. */
internal fun DrawScope.halo(plot: Plot, p: P, color: Color, more: Float = 0f) = drawCircle(color.copy(alpha = 0.18f), (15 + more).dp.toPx(), plot.at(p))
/** How big the arc in a corner is drawn: wider for thin corners so it can be seen, never past the middle of a short arm. [arm] in pixels. */
internal fun DrawScope.cornerSize(plot: Plot, v: P, deg: Double, arm: Float): Float { val bead = if (v in plot.beads) 11f else 0f; return min((19 + bead + 15 * (1 - deg / 75).coerceIn(0.0, 1.0)).toFloat().dp.toPx(), max(arm * 0.46f, (9 + bead * 1.5f).dp.toPx())) }
/** A pale solid tint, so a corner looks the same colour on any figure. */
private fun wash(c: Color) = lerp(Color.White, c.copy(alpha = 1f), 0.22f).copy(alpha = c.alpha)
/** 0.2° away from a true square corner is drawn as a square; any further and it would be a lie. */
private const val SQUARE = 0.2
/** The turn from arm a to arm b on the screen: where it starts, and how far round (clockwise is above 0, as Canvas has it). */
private fun sweep(plot: Plot, a: P, v: P, b: P, reflex: Boolean): Pair<Float, Float> { val o = plot.at(v); val from = heading(plot.at(a) - o); return from to swing(from, heading(plot.at(b) - o), reflex) }
internal fun heading(o: Offset) = (kotlin.math.atan2(o.y, o.x) * 180 / PI).toFloat()
/** The short way round from one heading to another, or the long way when [reflex]. A straight corner goes anticlockwise as you see it, so the order of the arms says which side is marked. */
internal fun swing(from: Float, to: Float, reflex: Boolean): Float { var by = norm((to - from).toDouble()).toFloat(); if (by > 179.7f) by -= 360; return if (!reflex) by else if (by > 0) by - 360 else by + 360 }
/**
 * Marks the corner at [v] between the arms to [a] and [b]: an arc over a soft wash, or a small square when it is square. Corners that are equal share
 * the same number of [arcs] (1 to 3). A straight corner is marked on the side you sweep going anticlockwise from a to b. Draw corners before the sides. [reflex] marks the way round the outside. [size] is how far out, when the usual size won't do.
 */
fun DrawScope.corner(plot: Plot, a: P, v: P, b: P, color: Color = Ella.purple, arcs: Int = 1, fill: Boolean = true, reflex: Boolean = false, square: Boolean = true, size: Dp? = null) {
    val o = plot.at(v); val pa = plot.at(a); val pb = plot.at(b); val arm = min((pa - o).getDistance(), (pb - o).getDistance()); if (arm < 2f) return
    val deg = angle(a, v, b); val w = Nib.mark.toPx()
    if (square && !reflex && abs(deg - 90) < SQUARE) { val k = min(size?.toPx() ?: (if (v in plot.beads) 25 else 14).dp.toPx(), max(arm * 0.4f, 7.dp.toPx())); val u = unit(pa - o) * k; val t = unit(pb - o) * k; val p = o + u; val q = o + u + t; val r = o + t
        if (fill) drawPath(poly(listOf(o, p, q, r)), wash(color))
        drawPath(Path().apply { moveTo(p.x, p.y); lineTo(q.x, q.y); lineTo(r.x, r.y) }, color, style = Stroke(w, join = StrokeJoin.Miter)); plot.ink.line(p, q, w / 2, Ink.ARC); plot.ink.line(q, r, w / 2, Ink.ARC); return }
    val r = size?.toPx() ?: cornerSize(plot, v, if (reflex) 360 - deg else deg, arm); val (from, by) = sweep(plot, a, v, b, reflex)
    if (fill) { val m = (from + by / 2) * (PI / 180).toFloat(); val s = 1.4.dp.toPx() / sin(abs(by) / 2 * PI / 180).toFloat().coerceAtLeast(0.05f); val u = if (abs(by) >= 180) Offset.Zero else Offset(cos(m), sin(m)) * min(s, r * 0.7f) // starts inside the arms, so it never paints over them
        drawPath(Path().apply { val p = o + u; moveTo(p.x, p.y); arcTo(Rect(o, r), from, by, false); close() }, wash(color)) }
    val gap = 4.5.dp.toPx(); repeat(arcs.coerceIn(1, 4)) { i -> val k = r + (i - (arcs - 1) * 0.35f) * gap; drawArc(color, from, by, false, o - Offset(k, k), Size(k * 2, k * 2), style = Stroke(w)); plot.ink.arc(o, k, from, by, w / 2) } }

/** 1 to 3 short strokes across a side: sides with the same number are equal. */
fun DrawScope.ticks(plot: Plot, a: P, b: P, n: Int = 1, color: Color = Ella.pink, at: Double = 0.5) { val s = plot.at(a); val e = plot.at(b); val d = unit(e - s); val u = left(d); val c = s + (e - s) * at; val h = 6.5.dp.toPx(); val g = 5.5.dp.toPx(); val w = Nib.mark.toPx()
    repeat(n) { i -> val m = c + d * ((i - (n - 1) / 2f) * g); drawLine(color, m - u * h, m + u * h, w, StrokeCap.Round); plot.ink.line(m - u * h, m + u * h, w / 2) } }
/** A direction and its opposite both give the same one, mostly rightwards. The change-over is at an odd slant that figures seldom have. */
internal fun oneWay(d: Offset) = if (norm(-heading(d) + 83.7) >= 180) -d else d
/** 1 to 3 chevrons along a side: lines with the same number are parallel. Heads always point the same way on parallel lines, whichever end is named first. */
fun DrawScope.arrows(plot: Plot, a: P, b: P, n: Int = 1, color: Color = Ella.blue, at: Double = 0.5) { val s = plot.at(a); val e = plot.at(b); val d = oneWay(unit(e - s)); val c = s + (e - s) * at
    val u = left(d); val k = 6.5.dp.toPx(); val g = 6.5.dp.toPx(); val w = Nib.mark.toPx() * 1.1f
    repeat(n) { i -> val t = c + d * ((i - (n - 1) / 2f) * g + k * 0.45f); val p = t - d * k * 0.9f + u * k; val q = t - d * k * 0.9f - u * k
        drawPath(Path().apply { moveTo(p.x, p.y); lineTo(t.x, t.y); lineTo(q.x, q.y) }, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)); plot.ink.line(p, t, w / 2); plot.ink.line(t, q, w / 2) } }

private fun poly(ps: List<Offset>, closed: Boolean = true) = Path().apply { ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
/** The soft inside of a figure. Draw it first. */
fun DrawScope.area(plot: Plot, ps: List<P>, color: Color = SOFT) { if (ps.size > 2) drawPath(poly(ps.map(plot::at)), color) }
/** A whole figure: its inside, then its sides with neat corners. [sharp] when it matters whether a corner is truly sharp: no rounded joins, so a corner that is rounded shows. */
fun DrawScope.shape(plot: Plot, ps: List<P>, color: Color = Ella.ink, fill: Color? = SOFT, width: Dp = Nib.line, dash: Boolean = false, sharp: Boolean = false) = path(plot, ps, color, width, dash, closed = true, fill = fill, sharp = sharp)
/** A line through many points: a trail, or a curve worked out point by point. */
fun DrawScope.path(plot: Plot, ps: List<P>, color: Color = Ella.ink, width: Dp = Nib.line, dash: Boolean = false, closed: Boolean = false, fill: Color? = null, sharp: Boolean = false) { if (ps.size < 2) return
    val o = ps.map(plot::at); val p = poly(o, closed); val w = width.toPx(); if (fill != null) drawPath(p, fill)
    drawPath(p, color, style = Stroke(w, miter = 14f, cap = if (sharp) StrokeCap.Butt else StrokeCap.Round, join = if (sharp) StrokeJoin.Miter else StrokeJoin.Round, pathEffect = if (dash) dashes(w) else null))
    for (i in 0 until if (closed) o.size else o.size - 1) plot.ink.line(o[i], o[(i + 1) % o.size], w / 2) }
/** Slanting strokes inside a figure, for a part that is meant (or counted twice) without leaning on colour. */
fun DrawScope.hatch(plot: Plot, ps: List<P>, color: Color = Ella.purple, gap: Dp = 8.dp, deg: Double = 45.0) { if (ps.size < 3) return
    val o = ps.map(plot::at); val c = Offset((o.minOf { it.x } + o.maxOf { it.x }) / 2, (o.minOf { it.y } + o.maxOf { it.y }) / 2); val far = o.maxOf { (it - c).getDistance() }; val g = gap.toPx(); val d = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat()); val n = left(d)
    clipPath(poly(o)) { var k = -ceil(far / g) * g; while (k <= far) { drawLine(color.copy(alpha = color.alpha * 0.55f), c + n * k - d * far, c + n * k + d * far, 1.5.dp.toPx()); k += g } } }

/** A circle. */
fun DrawScope.ring(plot: Plot, o: Circle, color: Color = Ella.ink, width: Dp = Nib.line, fill: Color? = null, dash: Boolean = false) { val c = plot.at(o.c); val r = plot.px(o.r); val w = width.toPx()
    if (fill != null) drawCircle(fill, r, c, style = Fill); drawCircle(color, r, c, style = Stroke(w, pathEffect = if (dash) dashes(w) else null)); plot.ink.arc(c, r, 0f, 360f, w / 2, Ink.LINE) }
/** Part of a circle: [by] degrees round from direction [from], anticlockwise as in the plane. */
fun DrawScope.arc(plot: Plot, o: Circle, from: Double, by: Double, color: Color = Ella.ink, width: Dp = Nib.line, dash: Boolean = false, fill: Color? = null) { val c = plot.at(o.c); val r = plot.px(o.r); val w = width.toPx(); val box = Size(r * 2, r * 2)
    if (fill != null) drawArc(fill, -from.toFloat(), -by.toFloat(), true, c - Offset(r, r), box)
    drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), box, style = Stroke(w, cap = StrokeCap.Round, pathEffect = if (dash) dashes(w) else null)); plot.ink.arc(c, r, -from.toFloat(), -by.toFloat(), w / 2, Ink.LINE) }

/** A measuring bracket beside a side, on the left going from [a] to [b] ([off] below 0 for the right). Gives back its two ends, to write the length on with [onSide]. */
fun DrawScope.measure(plot: Plot, a: P, b: P, off: Dp = 16.dp, color: Color = Ella.muted): Pair<P, P> { val s = plot.at(a); val e = plot.at(b); val n = left(unit(e - s)); val k = off.toPx(); val w = 1.75.dp.toPx(); val p = s + n * k; val q = e + n * k; val t = 5.dp.toPx()
    drawLine(color, p, q, w, StrokeCap.Round); for (m in listOf(p, q)) drawLine(color, m - n * t, m + n * t, w, StrokeCap.Round)
    plot.ink.line(p, q, w / 2); plot.ink.line(p - n * t, p + n * t, w / 2); plot.ink.line(q - n * t, q + n * t, w / 2); return plot.back(p) to plot.back(q) }

/** A round number of steps whose lines are at least [least] pixels apart: 1, 2, 5, 10, … */
fun Plot.roundStep(least: Float): Double { val s = steps(least); val ten = 10.0.pow(floor(log10(s))); return listOf(1, 2, 5, 10).first { it * ten >= s * 0.999 } * ten }
/** Squared paper behind a figure, over the whole drawing. Every fifth line is a little stronger. */
fun DrawScope.grid(plot: Plot, step: Double = 1.0, color: Color = Ella.purple) { val s = plot.seen(Rect(Offset.Zero, size))
    for (i in ceil(s.lo.x / step).toInt()..floor(s.hi.x / step).toInt()) { val x = plot.at(P(i * step, 0.0)).x; drawLine(color.copy(alpha = if (i % 5 == 0) 0.24f else 0.11f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()) }
    for (i in ceil(s.lo.y / step).toInt()..floor(s.hi.y / step).toInt()) { val y = plot.at(P(0.0, i * step)).y; drawLine(color.copy(alpha = if (i % 5 == 0) 0.24f else 0.11f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()) } }
/** The two number lines through zero, with numbers where there is room. Goes on top of [grid] and under the figure. */
fun DrawScope.axes(plot: Plot, set: GeoSetter, every: Double = plot.roundStep(30.dp.toPx()), color: Color = Ella.ink.copy(alpha = 0.55f), style: TextStyle = sans(12.sp, Ella.muted)) {
    val s = plot.seen(Rect(Offset.Zero, size)); val w = 1.75.dp.toPx(); val o = plot.at(P.O); val g = 5.dp.toPx()
    fun label(v: Double) = (if (v < 0) "−" else "") + abs(v).let { if (it == round(it)) "${it.toLong()}" else "${round(it * 1000) / 1000}" }
    if (o.y in 0f..size.height) { drawLine(color, Offset(0f, o.y), Offset(size.width, o.y), w); plot.ink.line(Offset(0f, o.y), Offset(size.width, o.y), w / 2, Ink.FAINT)
        for (i in ceil(s.lo.x / every).toInt()..floor(s.hi.x / every).toInt()) if (i != 0) { val x = plot.at(P(i * every, 0.0)).x; val b = set.set(label(i * every), style)
            val y = if (o.y + g + b.h < size.height) o.y + g else o.y - g - b.h; if (x - b.w / 2 > 1 && x + b.w / 2 < size.width - 1) { drawLine(color, Offset(x, o.y - g / 2), Offset(x, o.y + g / 2), w, StrokeCap.Round); b.draw(this, Offset(x - b.w / 2, y)); plot.ink.box(Rect(Offset(x - b.w / 2, y), Size(b.w, b.h)), Ink.FAINT) } } }
    if (o.x in 0f..size.width) { drawLine(color, Offset(o.x, 0f), Offset(o.x, size.height), w); plot.ink.line(Offset(o.x, 0f), Offset(o.x, size.height), w / 2, Ink.FAINT)
        for (i in ceil(s.lo.y / every).toInt()..floor(s.hi.y / every).toInt()) if (i != 0) { val y = plot.at(P(0.0, i * every)).y; val b = set.set(label(i * every), style)
            val x = if (o.x - g * 1.4f - b.w > 0) o.x - g * 1.4f - b.w else o.x + g * 1.4f; if (y - b.h / 2 > 1 && y + b.h / 2 < size.height - 1) { drawLine(color, Offset(o.x - g / 2, y), Offset(o.x + g / 2, y), w, StrokeCap.Round); b.draw(this, Offset(x, y - b.h / 2)); plot.ink.box(Rect(Offset(x, y - b.h / 2), Size(b.w, b.h)), Ink.FAINT) } } } }
