package org.navgurukul.geometry.g08

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// A glazier's bench in daylight: coloured glass that throws its colour on the bench, a brass rule, and corners that break off with one ragged edge.
// Corner A is always amber, B rose, C blue, in every way in; letters or numbers say the same, so nobody needs the colours.

internal object Hue {
    val ink = Color(0xFF22303C); val pale = Color(0xFF5B6975); val ruby = Color(0xFFA31F4B); val sun = Color(0xFFFFD27A); val lead = Color(0xFF37414D)
    val brass = Color(0xFFD0A244); val brassLight = Color(0xFFF6DD98); val brassDark = Color(0xFF85601C); val cord = Color(0xFF8A6B4C)
    val bench = Brush.verticalGradient(listOf(Color(0xFFF0F3F7), Color(0xFFD7DEE7))); val benchFlat = Color(0xFFE4E9EF)
    val leaf = Color(0xFF2F7D4F); val bad = Color(0xFFC4315C)
}
internal enum class Tint(val glass: Color, val light: Color, val deep: Color) {
    AMBER(Color(0xFFF8B53A), Color(0xFFFFE2A0), Color(0xFF9A5B00)), ROSE(Color(0xFFF27F9C), Color(0xFFFFC9D5), Color(0xFF9E1F45)), BLUE(Color(0xFF62B4EA), Color(0xFFC2E5FB), Color(0xFF0E5A8F)),
    CLEAR(Color(0xFFCDE7E9), Color(0xFFF4FCFB), Color(0xFF5B868C)), GREEN(Color(0xFF6DC9A0), Color(0xFFC8F1DD), Color(0xFF14684A)), VIOLET(Color(0xFFAC9AEA), Color(0xFFDFD7FC), Color(0xFF4B3A9B));
    companion object { val ABC = listOf(AMBER, ROSE, BLUE); /** For points in the order A, C, B, as they go round when A and C stand on the rule. */ val ACB = listOf(AMBER, BLUE, ROSE) } }

/** One step in direction [deg], anticlockwise from the right, as the screen has it. */
internal fun ray(deg: Double) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun ease(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
/** The part of a movement from [from] to [to], both between 0 and 1. */
internal fun part(t: Float, from: Float, to: Float) = ease((t - from) / (to - from))

/** Where the plane lies on the screen: [o] is the plane's middle point [c], and one step is [u] pixels. */
internal class View(val o: Offset, val c: P, val u: Float) { fun at(p: P) = Offset(o.x + ((p.x - c.x) * u).toFloat(), o.y - ((p.y - c.y) * u).toFloat())
    fun back(q: Offset) = P(c.x + (q.x - o.x) / u, c.y - (q.y - o.y) / u)
    companion object { /** All of [ps] in the box, [pad] pixels clear, never more than [most] pixels to a step. */ fun fit(ps: List<P>, box: Rect, pad: Float, most: Float): View { val l = ps.minOf { it.x }; val r = ps.maxOf { it.x }; val b = ps.minOf { it.y }; val t = ps.maxOf { it.y }
        val k = min(most.toDouble(), min((box.width - 2 * pad) / max(r - l, 1e-6), (box.height - 2 * pad) / max(t - b, 1e-6))); return View(box.center, P((l + r) / 2, (b + t) / 2), k.toFloat()) } } }

internal fun pathOf(ps: List<Offset>, closed: Boolean = true) = Path().apply { ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
internal fun box(c: Offset, r: Float) = Rect(c.x - r, c.y - r, c.x + r, c.y + r)

/** Daylight from a window lies across the bench. One path, made once. */
internal fun DrawScope.daylight(u: Float) = withTransform({ translate(size.width * 0.16f, size.height * 0.06f); scale(u, u, Offset.Zero) }) { drawPath(LIGHT, Color.White.copy(alpha = 0.42f)) }
private val LIGHT = Path().apply { for (i in 0..1) for (j in 0..1) { val x = i * 128f + j * 60f; val y = j * 150f; moveTo(x, y); lineTo(x + 112, y - 22); lineTo(x + 166, y + 112); lineTo(x + 54, y + 134); close() } }

/**
 * A piece of coloured glass. It lies [lift] above the bench: its shadow and the colour it throws move away as it rises. The streaks of light on it stay where the
 * window is, so they slide over the glass when it is moved.
 */
internal fun DrawScope.glass(path: Path, tint: Tint, u: Float, lift: Float = 0f, alpha: Float = 1f, edge: Boolean = true) { if (alpha <= 0f) return; val b = path.getBounds(); if (b.isEmpty) return
    translate((3 + lift * 0.45f) * u, (5 + lift) * u) { drawPath(path, tint.glass.copy(alpha = 0.34f * alpha)); if (lift > 0) drawPath(path, Color.Black.copy(alpha = 0.10f * alpha)) }
    drawPath(path, Brush.linearGradient(listOf(tint.light, tint.glass, tint.glass), b.topLeft, b.bottomRight), alpha = 0.93f * alpha)
    clipPath(path) { val step = 118 * u; val from = ceil((b.left - b.bottom) / step).toInt() - 1; val to = ((b.right - b.top) / step).toInt() + 1
        for (k in from..to) { val x = k * step; drawLine(Color.White.copy(alpha = 0.30f * alpha), Offset(x + b.top - 9 * u, b.top - 9 * u), Offset(x + b.bottom + 9 * u, b.bottom + 9 * u), 13 * u); drawLine(Color.White.copy(alpha = 0.22f * alpha), Offset(x + 20 * u + b.top - 9 * u, b.top - 9 * u), Offset(x + 20 * u + b.bottom + 9 * u, b.bottom + 9 * u), 4 * u) }
        if (edge) drawPath(path, Color.White.copy(alpha = 0.7f * alpha), style = Stroke(5 * u, join = StrokeJoin.Round)) }
    if (edge) drawPath(path, tint.deep.copy(alpha = 0.9f * alpha), style = Stroke(1.7f * u, join = StrokeJoin.Round)) }

/** The ragged rim of one broken corner: how far out it reaches, from one straight edge to the other. */
internal class Rim(seed: Int, private val n: Int = 7) { private val out = Random(seed * 7919 + 13).let { r -> FloatArray(n + 1) { if (it % 2 == 0) 0.98f + r.nextFloat() * 0.07f else 0.84f + r.nextFloat() * 0.08f } }
    /** A corner of [deg] degrees with its tip at [tip], starting in direction [from] and going anticlockwise. */
    fun shard(tip: Offset, from: Double, deg: Double, r: Float) = Path().apply { moveTo(tip.x, tip.y); for (i in 0..n) { val p = tip + ray(from + deg * i / n) * (r * out[i]); lineTo(p.x, p.y) }; close() }
    fun line(tip: Offset, from: Double, deg: Double, r: Float) = Path().apply { for (i in 0..n) { val p = tip + ray(from + deg * i / n) * (r * out[i]); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } } }
internal val RIMS = List(6) { Rim(it + 1) }
/** A neat corner, for a shape that is only thought of. */
internal fun wedge(tip: Offset, from: Double, deg: Double, r: Float) = Path().apply { moveTo(tip.x, tip.y); arcTo(box(tip, r), -from.toFloat(), -deg.toFloat(), false); close() }

/** The white dot that marks a true corner. */
internal fun DrawScope.tip(at: Offset, u: Float, deep: Color = Hue.ink) { drawCircle(deep, 5.4f * u, at); drawCircle(Color.White, 3.7f * u, at) }

/** A brass rule whose straight edge runs from [a] to [b]. It lies on the right-hand side, going from a to b. */
internal fun DrawScope.rule(a: Offset, b: Offset, u: Float, alpha: Float = 1f) { val l = (b - a).getDistance(); if (l < 2f) return; val d = (b - a) / l; val n = Offset(-d.y, d.x); val w = 13 * u; val ps = listOf(a, b, b + n * w, a + n * w); val p = pathOf(ps)
    translate(2.5f * u, 4 * u) { drawPath(p, Color.Black.copy(alpha = 0.16f * alpha)) }
    drawPath(p, Brush.linearGradient(listOf(Hue.brassLight, Hue.brass, Hue.brassDark), a, a + n * w), alpha = alpha); var x = 6 * u; var k = 0
    while (x < l - 3 * u) { val s = a + d * x; drawLine(Hue.brassDark.copy(alpha = alpha), s, s + n * (if (k % 5 == 0) 6.5f * u else 3.6f * u), 1.1f * u); x += 6 * u; k++ }
    drawLine(Hue.brassDark.copy(alpha = alpha), a, b, 1.4f * u); for (e in listOf(a + d * 5f * u, b - d * 5f * u)) drawCircle(Hue.brassDark.copy(alpha = alpha), 1.9f * u, e + n * (w * 0.68f)) }

/** The empty place in a gap: pale, with slanting strokes, and a dashed rim. */
internal fun DrawScope.bare(tip: Offset, from: Double, deg: Double, r: Float, u: Float, color: Color = Hue.ruby, alpha: Float = 1f) { if (deg < 0.3) return; val p = wedge(tip, from, deg, r); drawPath(p, Color.White.copy(alpha = 0.72f * alpha))
    clipPath(p) { var x = -r; while (x < r) { drawLine(color.copy(alpha = 0.34f * alpha), tip + Offset(x - r, r), tip + Offset(x + r, -r), 1.5f * u); x += 7.5f * u } }
    drawArc(color.copy(alpha = alpha), -from.toFloat(), -deg.toFloat(), false, tip - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.8f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * u, 4 * u)))) }

/** A small label with a pale ground, its middle at [at]. It keeps inside the drawing. */
internal fun DrawScope.stamp(set: GeoSetter, text: String, at: Offset, u: Float, ink: Color = Hue.ink, ground: Color = Color.White, size: Float = 17f, alpha: Float = 1f, ring: Color? = null) { if (alpha <= 0.02f) return; val b = set.set(text, display(size.sp, ink.copy(alpha = alpha))); val w = b.w + 13 * u; val h = max(b.up + b.down + 9 * u, 23 * u)
    val c = Offset(at.x.coerceIn(w / 2 + 2 * u, max(w / 2 + 2 * u, this.size.width - w / 2 - 2 * u)), at.y.coerceIn(h / 2 + 2 * u, max(h / 2 + 2 * u, this.size.height - h / 2 - 2 * u))); val o = c - Offset(w / 2, h / 2)
    drawRoundRect(ground.copy(alpha = 0.93f * alpha * ground.alpha), o, Size(w, h), CornerRadius(h / 2)); if (ring != null) drawRoundRect(ring.copy(alpha = alpha), o, Size(w, h), CornerRadius(h / 2), style = Stroke(1.8f * u)); geo(set, text, c, display(size.sp, ink.copy(alpha = alpha))) }
/** How far from the tip a label [half] pixels wide each way still fits between the arms of a corner. */
internal fun seat(deg: Double, half: Float, least: Float, most: Float) = (half / sin((deg / 2).coerceIn(4.0, 90.0) * PI / 180)).toFloat().coerceIn(least, max(least, most))

/**
 * Where the numbers of a pane's three corners go: each inside its corner, [r] being how far the paint reaches. In a flat pane the blunt corner's would lie on
 * another, so that one goes just outside its point, [clear] away; never at [rule], where the gap is.
 */
internal fun numbersAt(ps: List<P>, v: View, u: Float, r: Float, rule: Int, clear: Float = 20 * u): List<Offset> { fun mid(i: Int) = ray((ps[(i + 1) % 3] - ps[i]).dir + ps.inside(i) / 2)
    val all = MutableList(3) { v.at(ps[it]) + mid(it) * seat(ps.inside(it), 15 * u, r * 0.62f, r * 1.4f) }; val k = (0..2).filter { it != rule }.maxBy { ps.inside(it) }
    if ((0..2).any { it != k && meets(all[it], all[k], u) }) all[k] = v.at(ps[k]) - mid(k) * clear; return all }
/** Whether two small labels would lie on each other. */
internal fun meets(a: Offset, b: Offset, u: Float) = abs(a.x - b.x) < 40 * u && abs(a.y - b.y) < 22 * u

/** One corner laid on the rule. [doubt]: only what someone says, drawn hatched. */
internal class Slice(val deg: Double, val tint: Tint, val label: String = "", val doubt: Boolean = false)
/**
 * Corners laid side by side on a straight edge, starting along direction [base]. Too few leave a bare place, too many push under the edge: a picture of a
 * wrong total. [grown] runs from 0 to 1 while they are laid.
 */
internal fun DrawScope.fan(set: GeoSetter, o: Offset, base: Double, slices: List<Slice>, r: Float, u: Float, grown: Float = 1f, told: Boolean = true, size: Float = 16f) { val d = ray(base); val total = slices.sumOf { it.deg }; val n = slices.size
    rule(o - d * (r + 18 * u), o + d * (r + 18 * u), u); var from = base; val marks = ArrayList<() -> Unit>()
    for ((i, s) in slices.withIndex()) { val g = part(grown, i.toFloat() / (n + 0.6f), (i + 1f) / (n + 0.6f)); if (g <= 0f) break; val far = (1 - g) * 46 * u; val at = o + ray(from + s.deg / 2) * far; val start = from
        if (s.doubt) { val p = wedge(at, start, s.deg.coerceAtMost(359.0), r); drawPath(p, s.tint.glass.copy(alpha = 0.42f * g)); clipPath(p) { var x = -r; while (x < r) { drawLine(s.tint.deep.copy(alpha = 0.6f), at + Offset(x - r, r), at + Offset(x + r, -r), 1.6f * u); x += 8 * u } }; drawPath(p, s.tint.deep, style = Stroke(1.8f * u)) } else glass(RIMS[i % RIMS.size].shard(at, start, s.deg, r), s.tint, u, lift = (1 - g) * 10)
        if (s.label.isNotEmpty()) { val w = seat(s.deg, 19 * u, r * 0.60f, r * 1.22f); marks += { stamp(set, s.label, at + ray(start + s.deg / 2) * w, u, size = size, alpha = g) } }; from += s.deg }
    // What is over or bare is named clear of the last slice's own number.
    val end = part(grown, n / (n + 0.6f), 1f); if (total < 179.95 && end > 0) { bare(o, from, 180 - total, r, u, alpha = end); if (told) marks += { stamp(set, "${Math.round(180 - total)}° bare", o + ray(from + (180 - total) / 2) * (r * 1.16f + 8 * u) + ray(base - 90) * (if (total > 160) 22 * u else 0f), u, Hue.ruby, size = 15f, alpha = end) } }
    if (total > 180.05 && end > 0) { bare(o, base + 180, min(total - 180, 180.0), r, u, alpha = end); if (told) marks += { stamp(set, "${Math.round(total - 180)}° too much", o + (if (total > 235) ray(base + 180 + min(total - 180, 125.0) + 24) * (r * 0.95f + 6 * u) else (ray(base + 180 + min((total - 180) / 2, 24.0)) * (r * 0.9f + 12 * u)).let { p -> val low = ray(base - 90); p + low * (30 * u - p.x * low.x - p.y * low.y).coerceAtLeast(0f) }), u, Hue.ruby, size = 15f, alpha = end) } }
    marks.forEach { it() }; tip(o, u) }

/** A pane with its corners painted. [corners] gives a tint for each painted corner; [r] is how far the paint reaches. */
internal fun DrawScope.pane(ps: List<Offset>, u: Float, body: Tint = Tint.CLEAR, corners: List<Tint?> = Tint.ABC, r: Float = 46f * u, lift: Float = 0f, gone: Set<Int> = emptySet(), from: (Int) -> Double, deg: (Int) -> Double) { var p = pathOf(ps)
    for (i in gone) p = Path().apply { op(p, RIMS[i].shard(ps[i], from(i) - 1, deg(i) + 2, r), PathOperation.Difference) }
    glass(p, body, u, lift)
    clipPath(p) { for (i in 0..2) { val t = corners.getOrNull(i) ?: continue; if (i in gone) continue; val w = RIMS[i].shard(ps[i], from(i), deg(i), r); drawPath(w, Brush.radialGradient(listOf(t.light, t.glass), ps[i], r), alpha = 0.95f); drawPath(RIMS[i].line(ps[i], from(i), deg(i), r), t.deep.copy(alpha = 0.55f), style = Stroke(1.3f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * u, 3 * u)))) } }
    drawPath(p, body.deep.copy(alpha = 0.9f), style = Stroke(1.8f * u, join = StrokeJoin.Round)) }
/** The same from points of the plane, going round anticlockwise. */
internal fun DrawScope.pane(ps: List<P>, v: View, u: Float, body: Tint = Tint.CLEAR, corners: List<Tint?> = Tint.ABC, r: Float = reach(ps) * v.u, lift: Float = 0f, gone: Set<Int> = emptySet()) = pane(ps.map(v::at), u, body, corners, r, lift, gone, { (ps[(it + 1) % 3] - ps[it]).dir }, { ps.inside(it) })
/** How far the paint of a corner may reach, so that no two meet. */
internal fun reach(ps: List<P>, most: Double = 48.0) = min(most, 0.42 * (0..2).minOf { ps[it] far ps[(it + 1) % 3] }).toFloat()
/** A dashed pencil line. */
internal fun DrawScope.pencil(a: Offset, b: Offset, u: Float, color: Color = Hue.ink, width: Float = 2.2f, dash: Boolean = true) = drawLine(color, a, b, width * u, StrokeCap.Round, if (dash) PathEffect.dashPathEffect(floatArrayOf(7 * u, 5 * u)) else null)
internal fun DrawScope.arrowTo(a: Offset, b: Offset, u: Float, color: Color, width: Float = 3f) { val l = (b - a).getDistance(); if (l < 2) return; val d = (b - a) / l; val n = Offset(-d.y, d.x); val k = 9 * u; drawLine(color, a, b - d * (k * 0.5f), width * u, StrokeCap.Round); drawPath(pathOf(listOf(b, b - d * (k * 1.3f) + n * (k * 0.72f), b - d * (k * 1.3f) - n * (k * 0.72f))), color) }
internal fun near(a: Offset, b: Offset, r: Float) = abs(a.x - b.x) < r && abs(a.y - b.y) < r && (a - b).getDistance() < r
