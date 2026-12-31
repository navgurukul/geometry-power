package org.navgurukul.geometry.g18

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// The photo of a painted truck. It is made of small pieces of outline, so it can be zoomed, and also forced out of shape as "add 3 to every spot" would do it.

/** One painted piece: points close together, x and y in turn. [key]: part of the plain line drawing used for a pale copy. */
internal class Bit(val xy: FloatArray, val fill: Color?, val line: Color?, val w: Float, val closed: Boolean, val key: Boolean) { val path = Path().apply { for (i in 0 until xy.size / 2) if (i == 0) moveTo(xy[0], xy[1]) else lineTo(xy[2 * i], xy[2 * i + 1]); if (closed) close() } }
/** A thing in the photo one can point at. */
internal class Thing18(val name: String, val at: P)

private class Painter(private val lean: Double) { val out = ArrayList<Bit>()
    fun at(x: Double, y: Double) = spin(P(x, y), P.O, lean)
    fun poly(ps: List<P>, fill: Color?, line: Color? = null, w: Double = 0.0, closed: Boolean = true, key: Boolean = false, step: Double = 0.3) { val fine = ArrayList<Float>(); val n = ps.size
        for (i in 0 until if (closed) n else n - 1) { val a = ps[i]; val b = ps[(i + 1) % n]; val m = ceil((a far b) / step).toInt().coerceAtLeast(1); for (j in 0 until m) { val p = a + (b - a) * (j / m.toDouble()); fine += p.x.toFloat(); fine += p.y.toFloat() } }
        if (!closed) { fine += ps.last().x.toFloat(); fine += ps.last().y.toFloat() }; out += Bit(fine.toFloatArray(), fill, line, w.toFloat(), closed, key) }
    fun shape(vararg xy: Double, fill: Color?, line: Color? = null, w: Double = 0.0, closed: Boolean = true, key: Boolean = false, step: Double = 0.3) = poly(List(xy.size / 2) { at(xy[2 * it], xy[2 * it + 1]) }, fill, line, w, closed, key, step)
    fun box(x0: Double, y0: Double, x1: Double, y1: Double, fill: Color?, line: Color? = null, w: Double = 0.0, key: Boolean = false, step: Double = 0.3) = shape(x0, y0, x1, y0, x1, y1, x0, y1, fill = fill, line = line, w = w, key = key, step = step)
    fun disc(x: Double, y: Double, r: Double, fill: Color?, line: Color? = null, w: Double = 0.0, ry: Double = r, key: Boolean = false) { val n = (18 + r * 10).toInt(); poly(List(n) { val a = 2 * Math.PI * it / n; at(x + r * cos(a), y + ry * sin(a)) }, fill, line, w, key = key, step = 9.0) }
    fun flower(x: Double, y: Double, r: Double, petals: Color, mid: Color, n: Int = 8) { for (i in 0 until n) { val a = 2 * Math.PI * i / n; disc(x + r * 0.62 * cos(a), y + r * 0.62 * sin(a), r * 0.34, petals) }; disc(x, y, r * 0.42, mid) }
}

/** [lean]: how crooked the camera was held, in degrees. The place of the first nail is (0, 0), and one step is one mark. */
internal class Photo(val lean: Double) {
    private val red = Color(0xFFE2412A); private val deep = Color(0xFF9E1F1A); private val gold = Color(0xFFFFC928); private val teal = Color(0xFF11998E); private val pink = Color(0xFFF0388B); private val ink = Color(0xFF1B1F52); private val white = Color(0xFFFFFDF6); private val leaf = Color(0xFF2FA84F)
    val bits: List<Bit>; val lamp: P; val horn: P; val window: List<P>; val pole: List<P>; val things: List<Thing18>
    init { val p = Painter(lean)
        with(p) {
            box(-40.0, -40.0, 50.0, 50.0, Color(0xFFBFE8EC), step = 2.0); box(-40.0, -1.5, 50.0, 4.0, Color(0xFFDFF3EC), step = 2.0)
            disc(11.6, 9.6, 1.5, Color(0xFFFFE28A)); disc(-3.6, 8.2, 0.9, white); disc(-2.6, 8.5, 1.1, white); disc(-1.5, 8.2, 0.8, white)
            shape(-40.0, -3.0, -9.0, 2.6, -4.5, 1.2, -1.0, 2.8, 4.0, 0.8, 9.0, 3.6, 13.0, 1.6, 18.0, 3.4, 50.0, -3.0, fill = Color(0xFF93CDB0), step = 1.0); shape(-40.0, -4.0, -8.0, 0.0, -2.0, 0.9, 5.0, -0.8, 10.0, 1.1, 17.0, -0.4, 50.0, -4.0, fill = Color(0xFF66B089), step = 1.0)
            box(-40.0, -40.0, 50.0, -3.0, Color(0xFFE8C489), step = 2.0); box(-40.0, -7.4, 50.0, -4.1, Color(0xFF7A7488), step = 1.0); for (i in -4..6) box(i * 4.2 - 1.0, -6.05, i * 4.2 + 1.2, -5.75, Color(0xFFF7E7B0))
            // The straight pole: it stands two marks from the nail and is eight marks long.
            for (i in 0 until 10) box(-2.17, -4.0 + 0.8 * i, -1.83, -3.2 + 0.8 * i, if (i % 2 == 0) red else white); box(-2.17, -4.0, -1.83, 4.0, null, ink, 0.09, key = true); disc(-2.0, 4.12, 0.26, gold, ink, 0.08); disc(-2.0, -4.05, 0.5, Color(0xFF5C5668), ry = 0.18)
            // The truck, seen from the front.
            disc(3.2, -4.85, 4.4, Color(0x55302A40), ry = 0.35); for (x in listOf(0.0, 5.0)) { box(x, -4.95, x + 1.4, -3.4, ink); box(x + 0.25, -4.75, x + 0.4, -3.6, Color(0xFF4A4F85)); box(x + 1.0, -4.75, x + 1.15, -3.6, Color(0xFF4A4F85)) }
            for (i in 0 until 12) shape(-0.4 + 0.6 * i, -4.0, 0.2 + 0.6 * i, -4.0, -0.1 + 0.6 * i, -4.5, fill = if (i % 2 == 0) pink else teal)
            box(-0.5, -3.5, 6.9, -0.3, red, deep, 0.12); box(-0.5, -0.4, 6.9, 2.4, teal, Color(0xFF0B5C57), 0.12, key = true); box(-0.5, -0.62, 6.9, -0.32, gold)
            box(-0.75, -4.05, 7.15, -3.4, gold, ink, 0.1, key = true); for (i in 0 until 9) shape(-0.55 + 0.86 * i, -4.0, -0.15 + 0.86 * i, -4.0, 0.2 + 0.86 * i, -3.45, -0.2 + 0.86 * i, -3.45, fill = ink)
            box(1.85, -3.1, 4.55, -0.95, Color(0xFF2B3FA8), gold, 0.14, key = true); for (i in 0..5) box(2.05 + 0.42 * i, -2.9, 2.22 + 0.42 * i, -1.15, gold); disc(3.2, -2.0, 0.55, pink, white, 0.1); flower(3.2, -2.0, 0.42, white, gold, 6)
            for (x in listOf(0.84, 5.56)) { disc(x, -2.88, 0.55, gold, ink, 0.08, key = true); disc(x, -2.88, 0.38, Color(0xFFFFF6C9), Color(0xFFE9A800), 0.06); disc(x - 0.1, -2.75, 0.12, white); flower(x, -1.55, 0.62, white, pink) }
            // Two square windows, with garlands.
            for (x in listOf(0.5, 3.5)) { box(x, -0.2, x + 2.4, 2.2, Color(0xFFD6F3FA), ink, 0.13, key = true); shape(x + 0.3, -0.1, x + 0.9, -0.1, x + 1.9, 2.1, x + 1.3, 2.1, fill = Color(0x88FFFFFF)); for (i in 0..5) disc(x + 0.2 + 0.4 * i, 2.02, 0.17, if (i % 2 == 0) Color(0xFFFF8A1F) else gold) }
            disc(4.7, 0.5, 0.42, Color(0xFF9A5B36)); shape(4.2, 0.62, 5.2, 0.62, 5.05, 1.08, 4.35, 1.08, fill = pink); shape(4.0, -0.1, 5.4, -0.1, 5.1, 0.2, 4.3, 0.2, fill = white)
            flower(0.0, 0.0, 0.42, gold, red); flower(6.4, 0.0, 0.42, gold, red); flower(0.0, 1.5, 0.3, pink, white, 6); flower(6.4, 1.5, 0.3, pink, white, 6)
            // The crown board with its two air horns, and a bird on top.
            shape(-0.9, 2.3, 7.3, 2.3, 7.3, 3.9, 5.6, 4.3, 3.2, 5.1, 0.8, 4.3, -0.9, 3.9, fill = gold, line = deep, w = 0.14, key = true); shape(-0.5, 2.6, 6.9, 2.6, 6.9, 3.6, 5.5, 3.95, 3.2, 4.7, 0.9, 3.95, -0.5, 3.6, fill = pink, line = white, w = 0.08)
            for (x in listOf(2.4, 4.0)) { disc(x, 3.0, 0.5, Color(0xFFF5D060), ink, 0.09, key = true); disc(x, 3.0, 0.3, Color(0xFF7A4B10)); disc(x, 3.0, 0.12, ink) }; flower(3.2, 4.0, 0.42, white, gold); for (x in listOf(0.4, 1.3, 5.1, 6.0)) flower(x, 3.1, 0.32, gold, teal, 6)
            shape(-0.95, 4.2, -0.5, 4.45, -0.35, 4.2, -1.35, 3.55, fill = leaf); disc(-0.3, 4.65, 0.42, Color(0xFF45C46A), ry = 0.55); disc(-0.12, 5.2, 0.3, Color(0xFF45C46A)); shape(0.12, 5.3, 0.45, 5.12, 0.12, 5.02, fill = red); disc(-0.02, 5.27, 0.07, ink); shape(-0.5, 4.3, -0.05, 4.85, -0.55, 4.9, fill = leaf); disc(-0.12, 4.93, 0.3, null, red, 0.07, ry = 0.08)
        }
        bits = p.out; lamp = p.at(0.84, -2.88); horn = p.at(4.0, 3.0); window = listOf(p.at(0.5, -0.2), p.at(2.9, -0.2), p.at(2.9, 2.2), p.at(0.5, 2.2)); pole = listOf(p.at(-2.0, -4.0), p.at(-2.0, 4.0))
        things = listOf(Thing18("the lamp", lamp), Thing18("the horn", horn), Thing18("the bird", p.at(-0.3, 4.65)), Thing18("the top of the pole", pole[1]), Thing18("the foot of the pole", pole[0]), Thing18("the other lamp", p.at(5.56, -2.88)), Thing18("the tip of the roof", p.at(3.2, 5.1)), Thing18("the flower on the right", p.at(6.4, 0.0)), Thing18("the sun", p.at(11.6, 9.6)), Thing18("the wheel", p.at(5.7, -4.6)))
    }
    /** How the straight things in it stand on the screen. */
    val look: Look get() = Look.of(window)
    private val scratch = Path()

    /** Everything [k] times as far from [c], then carried by [slide]. [sketch]: only its main lines, in one colour. */
    fun draw(s: DrawScope, plot: Plot, c: P = P.O, k: Double = 1.0, slide: P = P.O, sketch: Color? = null) = with(s) { val o = plot.at(c * (1 - k) + slide); val z = (plot.scale * k).toFloat()
        withTransform({ translate(o.x, o.y); scale(z, -z, Offset.Zero) }) { for (b in bits) if (sketch == null) { b.fill?.let { drawPath(b.path, it) }; b.line?.let { drawPath(b.path, it, style = Stroke(b.w, join = StrokeJoin.Round)) } } else if (b.key) drawPath(b.path, sketch, style = Stroke(2.2f / (z / 1.dpx(this)), join = StrokeJoin.Round, cap = StrokeCap.Round)) } }
    /** Every spot pushed [by] marks straight away from [c]: what adding does. A hole opens round the nail. */
    fun bend(s: DrawScope, plot: Plot, c: P, by: Double) = with(s) { val o = plot.at(c); val z = plot.scale; val cx = c.x.toFloat(); val cy = c.y.toFloat(); val more = by.toFloat()
        for (b in bits) { val xy = b.xy; scratch.again(xy.size / 2, b.closed) { i -> val x = xy[2 * i] - cx; val y = xy[2 * i + 1] - cy; val d = hypot(x, y); val f = if (d < 1e-5f) 0f else (d + more).coerceAtLeast(0f) / d; Offset(o.x + x * f * z, o.y - y * f * z) }
            b.fill?.let { drawPath(scratch, it) }; b.line?.let { drawPath(scratch, it, style = Stroke(b.w * z, join = StrokeJoin.Round)) } }
        if (more > 0.02f) { drawCircle(Hue.night, more * z, o); drawCircle(Color.White, more * z, o, style = Stroke(2.5f * density)) } }

    companion object { /** Held a little crooked, as this learner's eye needs it, and never level. */
        fun taken(stage: Stage): Photo { val l = stage.pose(); val by = 3 + 9 * maxOf(l.tilt, l.noBase, l.upsideDown); return Photo(if (stage.rng.nextBoolean()) by else -by) } }
}
private fun Int.dpx(s: DrawScope) = this * s.density
internal fun DrawScope.within(area: Rect, draw: DrawScope.() -> Unit) = clipRect(area.left, area.top, area.right, area.bottom) { draw() }
internal fun whole(v: Double) = abs(v - Math.round(v)) < 1e-6
