package org.navgurukul.geometry.g19

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot

// The web between the branches: ground, branches, threads, dew, and the spinner with her lamp.

private val BARK = Color(0xFF2A1C16); private val BARK_LIT = Color(0xFF5A3C28)
/** One leaf from [o], pointing in direction [deg] on the screen. */
private fun Path.leaf(o: Offset, deg: Double, long: Float) { val u = Offset(cos(deg * PI / 180).toFloat(), sin(deg * PI / 180).toFloat()); val n = Offset(-u.y, u.x); val tip = o + u * long; val a = o + u * (long * 0.42f) + n * (long * 0.34f); val b = o + u * (long * 0.42f) - n * (long * 0.34f); moveTo(o.x, o.y); quadraticTo(a.x, a.y, tip.x, tip.y); quadraticTo(b.x, b.y, o.x, o.y) }

/** Sun low behind the trees, two branches down the sides and one across the top. */
internal val dawnBack: CacheDrawScope.() -> DrawResult = { val w = size.width; val h = size.height; val sun = Offset(w * 0.80f, h * 0.80f); val d = density
    val light = Brush.radialGradient(0f to Color(0xFFFFF0BE), 0.16f to Color(0xCCFFDB8C), 0.5f to Color(0x55FFC46B), 1f to Color.Transparent, center = sun, radius = w * 0.95f)
    val far = Path().apply { moveTo(0f, h * 0.80f); var x = 0f; var i = 0; while (x < w) { val s = w / 9; val y = h * (0.79f - 0.018f * ((i * 7) % 5)); quadraticTo(x + s / 2, y - s * 0.55f, x + s, h * (0.80f - 0.01f * ((i * 3) % 4))); x += s; i++ }; lineTo(w, h); lineTo(0f, h); close() }
    fun stem(vararg at: Float) = Path().apply { moveTo(at[0] * w, at[1] * h); var i = 2; while (i < at.size) { cubicTo(at[i] * w, at[i + 1] * h, at[i + 2] * w, at[i + 3] * h, at[i + 4] * w, at[i + 5] * h); i += 6 } }
    val stems = listOf(stem(-0.03f, 1.02f, 0.05f, 0.80f, -0.03f, 0.55f, 0.012f, 0.36f, 0.035f, 0.25f, -0.01f, 0.15f, 0.0f, -0.03f) to 15f, stem(1.04f, 0.90f, 0.95f, 0.72f, 1.03f, 0.48f, 0.985f, 0.30f, 0.965f, 0.22f, 1.012f, 0.14f, 1.0f, -0.03f) to 13f)
    val twigs = Path().apply { fun t(a: Float, b: Float, c: Float, e: Float) { moveTo(a * w, b * h); quadraticTo((a + c) / 2 * w, b * h, c * w, e * h) }; t(0.01f, 0.62f, 0.09f, 0.585f); t(0.0f, 0.44f, 0.08f, 0.46f); t(1.0f, 0.60f, 0.92f, 0.575f); t(0.99f, 0.40f, 0.93f, 0.365f) }
    val leaves = Path().apply { fun l(x: Float, y: Float, a: Double, s: Float) = leaf(Offset(x * w, y * h), a, s * d)
        l(0.09f, 0.585f, -30.0, 24f); l(0.06f, 0.592f, 50.0, 20f); l(0.08f, 0.46f, 20.0, 22f); l(0.05f, 0.452f, -60.0, 18f); l(0.92f, 0.575f, 200.0, 23f); l(0.95f, 0.585f, 130.0, 19f); l(0.93f, 0.365f, 215.0, 22f); l(0.02f, 0.20f, -20.0, 22f); l(0.98f, 0.19f, 160.0, 22f); l(0.02f, 0.74f, -10.0, 24f); l(0.985f, 0.72f, 190.0, 22f) }
    onDrawBehind { drawRect(light); drawPath(far, Color(0xFF173F36).copy(alpha = 0.55f)); drawPath(leaves, Color(0xFF1C4A39)); drawPath(leaves, Color(0xFF4D8A63), style = Stroke(1.1f * d)); drawPath(twigs, BARK, style = Stroke(4 * d, cap = StrokeCap.Round))
        for ((p, wide) in stems) { drawPath(p, BARK, style = Stroke(wide * d, cap = StrokeCap.Round)); drawPath(p, BARK_LIT.copy(alpha = 0.55f), style = Stroke(wide * 0.28f * d, cap = StrokeCap.Round)) } } }

/** What kind of silk: spokes are plain, ring threads carry dew, a loose one is dashed. */
internal enum class Silk { SPOKE, OLD, NEW, LOOSE }
/** One thread of the web. On light ground pass [dark] = true. */
internal fun DrawScope.silk(a: Offset, b: Offset, kind: Silk, dark: Boolean = false, color: Color? = null) { val c = color ?: if (dark) Color(0xFF1F4A3E) else Color(0xFFF7FBF6)
    when (kind) { Silk.SPOKE -> { if (!dark) drawLine(Color(0x66081A16), a, b, 3.4f.dp.toPx(), StrokeCap.Round); drawLine(c.copy(alpha = if (dark) 0.55f else 0.72f), a, b, 1.7f.dp.toPx(), StrokeCap.Round) }
        Silk.LOOSE -> dashed(a, b, c, 2.4f, 5f, 6f)
        else -> { val w = if (kind == Silk.NEW) 3.6f else 2.6f; if (!dark) drawLine(Color(0x77081A16), a, b, (w + 2.4f).dp.toPx(), StrokeCap.Round); drawLine(c, a, b, w.dp.toPx(), StrokeCap.Round); val far = (b - a).getDistance(); val n = (far / 17.dp.toPx()).toInt()
            for (i in 1 until n) { val o = a + (b - a) * (i / n.toFloat()); val r = (if (i % 3 == 0) 2.7f else 1.9f).dp.toPx(); drawCircle(if (dark) Color(0xFF3C8E78) else Color(0xFFBFEDE6), r, o); drawCircle(Color.White, r * 0.42f, o - Offset(r * 0.3f, r * 0.3f)) } } } }
/** A knot where a ring thread meets a spoke. */
internal fun DrawScope.knot(o: Offset, color: Color = Color(0xFFF7FBF6), r: Float = 4.6f) { drawCircle(Color(0xAA081A16), (r + 1.6f).dp.toPx(), o); drawCircle(color, r.dp.toPx(), o) }
/** The spinner: a dot with a lamp. */
internal fun DrawScope.spinner(o: Offset, beat: Float = 0f) { val g = 1 + 0.06f * sin(beat * 2.4f); for ((r, a) in listOf(34f to 0.10f, 25f to 0.16f, 17f to 0.26f)) drawCircle(Color(0xFFFFE08C).copy(alpha = a), r * g * density, o); drawCircle(Color(0xFF241509), 10.dp.toPx(), o); drawCircle(Color(0xFFFFC94A), 6.4f.dp.toPx(), o); drawCircle(Color(0xFFFFF6D6), 3.dp.toPx(), o - Offset(1.dp.toPx(), 1.dp.toPx())) }

/** The spokes from the hub to a little past [far]. */
internal fun DrawScope.spokes(plot: Plot, web: Web, far: Double, dark: Boolean = false, only: IntRange = 0 until web.n) { for (i in only) silk(plot.at(P.O), plot.at(web.at(i, far)), Silk.SPOKE, dark) }
/** A whole ring at distances [r]. */
internal fun DrawScope.ring(plot: Plot, web: Web, kind: Silk = Silk.OLD, dark: Boolean = false, color: Color? = null, knots: Boolean = true, r: (Int) -> Double) { for (i in 0 until web.n) silk(plot.at(web.at(i, r(i))), plot.at(web.at(i + 1, r(i + 1))), kind, dark, color); if (knots) for (i in 0 until web.n) knot(plot.at(web.at(i, r(i))), r = 3.6f) }
/** Where a plate, [hw] by [hh] pixels from its middle, stands clear of the knot at [o]: outward along [u], and above or below the knot when the edge of the [room] stops it there. */
internal fun clearOf(o: Offset, u: Offset, hw: Float, hh: Float, gap: Float, room: Size, edge: Float): Offset { val t = minOf(hw / abs(u.x).coerceAtLeast(1e-3f), hh / abs(u.y).coerceAtLeast(1e-3f)) + gap; val least = hh + edge; val most = maxOf(least, room.height - hh - edge)
    val x = (o.x + u.x * t).coerceIn(hw + edge, maxOf(hw + edge, room.width - hw - edge)); val y = (o.y + u.y * t).coerceIn(least, most); if (abs(x - o.x) >= hw + gap * 0.7f || abs(y - o.y) >= hh + gap * 0.7f) return Offset(x, y)
    val over = o.y - hh - gap; val below = o.y + hh + gap; return Offset(x, if (over >= least && (u.y <= 0 || below > most)) over else below) }
/** Words on a plate that never covers the knot at [o] they belong to. */
internal fun DrawScope.plate(set: GeoSetter, text: String, o: Offset, u: Offset, gap: Float = 10f, size: Int = 17) { val b = set.set(text, display(size.sp, Color(0xFFFFF7E2))); val hw = (b.w + 14.dp.toPx()).coerceAtLeast(26.dp.toPx()) / 2; val hh = (b.h + 9.dp.toPx()) / 2; pill(set, text, clearOf(o, u, hw, hh, gap.dp.toPx(), this.size, 4.dp.toPx()), size = size) }
/** Room for words beside a knot: past it along its spoke, or beside the spoke when [side] is given. */
internal fun Density.past(plot: Plot, web: Web, i: Int, r: Double, by: Float = 22f, side: Float = 0f): Offset { val o = plot.at(web.at(i, r)); val u = (plot.at(web.at(i, 1.0)) - plot.at(P.O)).let { it / it.getDistance() }; return o + u * by.dp.toPx() + Offset(-u.y, u.x) * side.dp.toPx() }
