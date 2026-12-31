package org.navgurukul.geometry.g35

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// Flat things with their outlines, about 1 wide and about their middle, y up; and the little pictures that show how a line, a cover and a filling grow.

internal object Flat { private fun round(n: Int, r: (Double) -> Double) = List(n) { val a = 2 * PI * it / n; P(r(a) * cos(a), r(a) * sin(a)) }
    private fun middle(ps: List<P>): List<P> { val c = centroid(ps); return ps.map { it - c } }
    val LEAF = middle(List(40) { val t = it / 40.0; val up = t < 0.5; val x = if (up) t * 2 else 2 - t * 2; val w = 0.62 * sin(PI * x.pow(0.72)).coerceAtLeast(0.0).pow(1.15) * 0.42; P(x, if (up) -w + 0.06 * sin(PI * x) else w + 0.06 * sin(PI * x)) })
    val HEART = middle(List(48) { val a = 2 * PI * it / 48; P(0.5 * sin(a).pow(3.0), (13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a)) / 32) }.reversed())
    val ROUND = round(48) { 0.5 }; val FIELD = listOf(P(-0.45, -0.45), P(0.45, -0.45), P(0.45, 0.45), P(-0.45, 0.45)); val KITE = middle(listOf(P(0, -0.62), P(0.42, 0.18), P(0, 0.52), P(-0.42, 0.18))); val FLAG = middle(listOf(P(-0.5, -0.32), P(0.55, 0.0), P(-0.5, 0.32)))
    val FISH = middle(List(46) { val t = it / 46.0; val a = 2 * PI * t; P(0.42 * cos(a) + 0.08, 0.235 * sin(a) * (1 + 0.16 * cos(a))) }.let { b -> // a body with a tail let into it behind
        val from = b.indexOfFirst { it.x < -0.26 }; val to = b.indexOfLast { it.x < -0.26 }; b.subList(0, from) + listOf(P(-0.30, 0.085), P(-0.40, 0.17), P(-0.555, 0.24), P(-0.52, 0.10), P(-0.50, 0.0), P(-0.52, -0.10), P(-0.555, -0.22), P(-0.40, -0.15), P(-0.30, -0.075)) + b.subList(to + 1, b.size) })
    /** How far the fish reaches, y down as on the screen. */
    val BOX = androidx.compose.ui.geometry.Rect(FISH.minOf { it.x }.toFloat(), -FISH.maxOf { it.y }.toFloat(), FISH.maxOf { it.x }.toFloat(), -FISH.minOf { it.y }.toFloat())
    fun of(f: Form35) = when (f) { Form35.LEAF -> LEAF; Form35.HEART -> HEART; Form35.KITE -> KITE; Form35.FLAG -> FLAG; Form35.ROUND -> ROUND; else -> FIELD }
    fun colour(f: Form35) = when (f) { Form35.LEAF -> Color(0xFF5DB075); Form35.HEART -> Color(0xFFE8506E); Form35.KITE -> Color(0xFFF2A03D); Form35.FLAG -> Color(0xFF3FA7C4); Form35.ROUND -> Color(0xFFF1C453); else -> Color(0xFF9CBF5B) }
}

/** What the learner's own answer would pay for. */
internal val MINE = Color(0xFFE07A45)
/** Small pictures drawn with one set of paths. */
internal class Draw35(private val dp: Float) { val brush = Brush35(); val path = Path()
    fun DrawScope.poly(ps: List<P>, at: Offset, u: Float, fill: Color?, ink: Color? = null, w: Float = 2.4f) { path.rewind(); ps.forEachIndexed { i, p -> val x = at.x + (p.x * u).toFloat(); val y = at.y - (p.y * u).toFloat(); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }; path.close(); if (fill != null) drawPath(path, fill); if (ink != null) drawPath(path, ink, style = Stroke(w * dp, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

    /** A line made of [k] of the first piece. */
    fun DrawScope.line(at: Offset, one: Float, k: Double, color: Color) { for (i in 0 until ceil(k - 0.01).toInt()) { val a = at + Offset(i * one, 0f); val b = at + Offset(minOf(k, i + 1.0).toFloat() * one, 0f); drawLine(color, a + Offset(2 * dp, 0f), b - Offset(2 * dp, 0f), 5 * dp, StrokeCap.Round) } }
    /** A cover of [w] by [h] of the first square, laid from the top left. */
    fun DrawScope.cover(at: Offset, one: Float, w: Double, h: Double, color: Color, gap: Color, mine: ((Int, Int) -> Boolean)? = null) { drawRect(color, at, Size(one * w.toFloat(), one * h.toFloat()))
        if (mine != null) for (j in 0 until ceil(h - 0.01).toInt()) for (i in 0 until ceil(w - 0.01).toInt()) if (mine(i, j)) drawRect(MINE, at + Offset(i * one, j * one), Size(one * minOf(1.0, w - i).toFloat(), one * minOf(1.0, h - j).toFloat()))
        for (i in 1 until ceil(w - 0.01).toInt()) drawLine(gap, at + Offset(i * one, 0f), at + Offset(i * one, one * h.toFloat()), 1.4f * dp); for (i in 1 until ceil(h - 0.01).toInt()) drawLine(gap, at + Offset(0f, i * one), at + Offset(one * w.toFloat(), i * one), 1.4f * dp)
        if (w < 1 || h < 1) drawRect(color, at, Size(one, one), style = Stroke(1.4f * dp)) }
    /** A block of [p] bags. Many are drawn as one block with lines; below one, the whole bag is drawn round it as a ghost. */
    fun DrawScope.block(see: Look3, p: Pull, dye: Dye = Dye.BAG, mine: ((Int, Int, Int) -> Boolean)? = null) { val l = p.long.toFloat(); val w = p.wide.toFloat(); val h = p.up.toFloat()
        if (maxOf(l, w, h) <= 5.01f) { if (minOf(l, w, h) < 1f) { val c = Color(0x66FFFFFF); val s = Stroke(1.4f * dp); for (f in 0..2) { path.rewind(); val q = when (f) { 0 -> listOf(-0.5 to 0.0, 0.5 to 0.0, 0.5 to 1.0, -0.5 to 1.0).map { see.at(it.first, if (see.ct > 0) -0.5 else 0.5, it.second) }; 1 -> listOf(-0.5 to 0.0, 0.5 to 0.0, 0.5 to 1.0, -0.5 to 1.0).map { see.at(if (see.st > 0) 0.5 else -0.5, it.first, it.second) }; else -> listOf(-0.5 to -0.5, 0.5 to -0.5, 0.5 to 0.5, -0.5 to 0.5).map { see.at(it.first, it.second, 1.0) } }; q.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, c, style = s) } }
            brush.bags(this, see, p) { i, j, k -> if (mine != null && mine(i, j, k)) Dye.CLAY else dye }; return }
        brush.box(this, see, -l / 2, -w / 2, 0f, l, w, h, dye); val ink = Color(0x662B1220); val t = 1f * dp; fun ln(a: Offset, b: Offset) = drawLine(ink, a, b, t)
            val fy = if (see.ct > 0) -w / 2 else w / 2; val fx = if (see.st > 0) l / 2 else -l / 2; fun o(x: Float, y: Float, z: Float) = Offset(see.x(x, y), see.y(x, y, z))
        for (i in 1 until ceil(l - 0.01f).toInt()) { val x = -l / 2 + i; ln(o(x, fy, 0f), o(x, fy, h)); ln(o(x, -w / 2, h), o(x, w / 2, h)) }; for (i in 1 until ceil(w - 0.01f).toInt()) { val y = -w / 2 + i; ln(o(fx, y, 0f), o(fx, y, h)); ln(o(-l / 2, y, h), o(l / 2, y, h)) }; for (i in 1 until ceil(h - 0.01f).toInt()) { ln(o(-l / 2, fy, i.toFloat()), o(l / 2, fy, i.toFloat())); ln(o(fx, -w / 2, i.toFloat()), o(fx, w / 2, i.toFloat())) } }
    /** A flat round thing lying down, seen from a little above. */
    fun DrawScope.disc(at: Offset, r: Float, thick: Float, face: Color, side: Color) { val ry = r * 0.42f; drawOval(side, Offset(at.x - r, at.y - ry), Size(2 * r, 2 * ry)); drawRect(side, Offset(at.x - r, at.y - thick), Size(2 * r, thick)); drawOval(face, Offset(at.x - r, at.y - ry - thick), Size(2 * r, 2 * ry)); drawOval(side.copy(alpha = 0.45f), Offset(at.x - r * 0.88f, at.y - ry * 0.88f - thick), Size(1.76f * r, 1.76f * ry), style = Stroke(1.4f * dp)) }
    fun DrawScope.shade(at: Offset, r: Float, a: Float = 0.22f) = drawOval(Color.Black.copy(alpha = a), Offset(at.x - r, at.y - r * 0.16f), Size(2 * r, r * 0.34f))
}
internal fun near(a: Double, b: Double) = abs(a - b) < 1e-6
