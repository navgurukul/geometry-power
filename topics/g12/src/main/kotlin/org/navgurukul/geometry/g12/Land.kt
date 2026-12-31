package org.navgurukul.geometry.g12

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Open country seen from above, as on a walker's map: brown height lines on pale green, two flags, pegs and a yellow tape.

internal object Earth { val grass = Brush.verticalGradient(listOf(Color(0xFFE3EFC4), Color(0xFFCBE0A2))); val line = Color(0xFF9A6A35); val tape = Color(0xFFFFC928); val sight = Color(0xFF3558B8) }

/** Height lines of a hill, or a marsh with reeds, wobbling a little like the real thing. */
internal fun DrawScope.rise(plot: Plot, h: Hill, u: Float, marsh: Boolean) { fun loop(k: Double, s: Double) = Path().apply { for (i in 0..60) { val a = i * PI / 30; val r = k * (1 + 0.035 * sin(3 * a + s) + 0.02 * sin(5 * a - s)); val o = plot.at(h.at + P(h.rx * r * cos(a), h.ry * r * sin(a))); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    if (marsh) { drawPath(loop(1.0, 0.4), Color(0xFF8FC7BE)); drawPath(loop(0.93, 0.4), Color(0xFFA9DBD3), style = Stroke(1.5f * u)); for (i in 0 until 46) { val a = i * 2.39996; val r = 0.9 * kotlin.math.sqrt((i + 0.5) / 46); val o = plot.at(h.at + P(h.rx * r * cos(a), h.ry * r * sin(a))); for (k in -1..1) drawLine(Color(0xFF2F7A4C), o, o + Offset(k * 3.4f * u, (-9f + 2 * kotlin.math.abs(k)) * u), 1.7f * u, StrokeCap.Round) } }
    else for ((i, k) in listOf(1.0, 0.82, 0.64, 0.46, 0.28).withIndex()) { drawPath(loop(k, 0.4 + i * 0.5), Color(0xFFB98A4C).copy(alpha = 0.26f)); drawPath(loop(k, 0.4 + i * 0.5), Earth.line.copy(alpha = 0.85f), style = Stroke((if (i == 0) 2f else 1.3f) * u)) } }
internal fun DrawScope.meadow(u: Float) { drawRect(Earth.grass); for (i in 0 until 70) { val x = (i * 97 % 101) / 101f * size.width; val y = (i * 61 % 89) / 89f * size.height; for (k in -1..1) drawLine(Color(0xFF6E9A3C).copy(alpha = 0.45f), Offset(x, y), Offset(x + k * 2.4f * u, y - 5f * u), 1.2f * u, StrokeCap.Round) } }
/** A flag with a letter on it. */
internal fun DrawScope.flag(set: GeoSetter, o: Offset, name: String, u: Float, color: Color, left: Boolean = false) { drawOval(Color.Black.copy(alpha = 0.2f), o + Offset(-6 * u, -2 * u), Size(12 * u, 5 * u)); drawLine(Hue.ink, o, o - Offset(0f, 34 * u), 2.6f * u, StrokeCap.Round); val s = if (left) -1 else 1; val t = o - Offset(0f, 34 * u); drawPath(pathOf(listOf(t, t + Offset(25 * u * s, 9 * u), t + Offset(0f, 18 * u))), color); stamp(set, name, o + Offset(0f, 14 * u), u, size = 14f) }
/** Someone walking, seen from above and a little behind: a straw hat and a shirt. */
internal fun DrawScope.walker(o: Offset, u: Float, held: Boolean = false) { if (held) drawCircle(Hue.word.copy(alpha = 0.18f), 27 * u, o); drawOval(Color.Black.copy(alpha = 0.22f), o + Offset(-12 * u, 1 * u), Size(24 * u, 12 * u)); drawOval(Hue.bad, o + Offset(-13 * u, -6 * u), Size(26 * u, 14 * u)); drawCircle(Color(0xFFE9B949), 8.5f * u, o - Offset(0f, 2 * u)); drawCircle(Color(0xFFB98222), 8.5f * u, o - Offset(0f, 2 * u), style = Stroke(1.6f * u)); drawCircle(Color(0xFFF6D98A), 4.6f * u, o - Offset(0f, 3 * u)) }
internal fun DrawScope.peg(o: Offset, u: Float) { drawOval(Color.Black.copy(alpha = 0.2f), o + Offset(-6 * u, 0f), Size(13 * u, 6 * u)); drawCircle(Hue.woodDark, 6.4f * u, o); drawCircle(Color(0xFFE9A06F), 3.6f * u, o - Offset(1 * u, 1 * u)) }
/** A yellow measuring tape with dark strokes. */
internal fun DrawScope.tape(a: Offset, b: Offset, u: Float, alpha: Float = 1f) { val l = (b - a).getDistance(); if (l < 1) return; val d = (b - a) / l; val n = Offset(-d.y, d.x); drawLine(Color.Black.copy(alpha = 0.22f * alpha), a + Offset(0f, 2 * u), b + Offset(0f, 2 * u), 8 * u, StrokeCap.Butt); drawLine(Earth.tape.copy(alpha = alpha), a, b, 7.5f * u, StrokeCap.Butt); var x = 7 * u; var i = 1; while (x < l) { val o = a + d * x; drawLine(Hue.ink.copy(alpha = alpha), o - n * (3.7f * u), o - n * ((if (i % 5 == 0) -1f else 1.2f) * u), 1.2f * u); x += 7 * u; i++ } }
/** The tunnel: two mouths and a dashed line under the hill. */
internal fun DrawScope.tunnel(a: Offset, b: Offset, u: Float, over: Boolean) { drawLine(Color.White.copy(alpha = 0.75f), a, b, 7 * u, StrokeCap.Round); drawLine(Hue.ink, a, b, 3 * u, StrokeCap.Round, dashes(u * if (over) 1f else 1.2f)) }
