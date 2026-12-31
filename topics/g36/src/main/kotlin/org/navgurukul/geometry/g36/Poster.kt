package org.navgurukul.geometry.g36

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.cos
import kotlin.math.sin

// A sheet of gold rubbings with one hair-thin dark line up its middle. A tip wanders over it, and the triangle under it follows.

private val DUSTED: List<P> = buildList { val n = 34; for (j in 0..n) for (i in 0..n) { val h = ((i * 7919 + j * 104729) % 97) / 97.0; val c = P((i + h * 0.6) / n, (j + (1 - h) * 0.6) / n); if (Lens.holds(c)) add(c) } }
@Composable internal fun Poster36(modifier: Modifier) { val awake = rememberAwake(); val still = LocalStill.current; val t = rememberFrames(!still, awake)
    // Everything but the wandering triangle is worked out once for a size.
    Spacer(modifier.drawWithCache { val leather = Brush.verticalGradient(listOf(Rooms.desk.top, Rooms.desk.low)); val s = minOf(size.width, size.height); val pad = s * 0.12f; val r = Rect(Offset((size.width - s) / 2 + pad * 0.5f, (size.height - s) / 2 + pad * 0.5f), Size(s - pad, s - pad)); val p = Plot(r.deflate(s * 0.07f), Span.of(EDGE)); val w = (s * 0.021f).coerceAtLeast(2f); val round = CornerRadius(s * 0.02f)
        val gold = SPECKS.map { l -> l.map(p::at) }; val rim = EDGE.map(p::at); val m = p.at(spin(P(0.5, 0.02), P.O, TURN)); val top = p.at(spin(Lens.TOP, P.O, TURN)); val a = p.at(spin(Lens.A, P.O, TURN)); val b = p.at(spin(Lens.B, P.O, TURN)); val tri = Path(); val line = Stroke(s * 0.014f, join = StrokeJoin.Round)
        onDrawBehind { drawRect(leather); drawRoundRect(Color(0x55000000), r.topLeft + Offset(s * 0.01f, s * 0.02f), r.size, round); drawRoundRect(Color(0xFFFBF1DC), r.topLeft, r.size, round)
            for (k in gold.indices) drawPoints(gold[k], PointMode.Points, GOLDS[k % 3], w, StrokeCap.Round); drawLine(WAX, m, top, (s * 0.008f).coerceAtLeast(2f), StrokeCap.Round); for (i in rim.indices) if (i % 2 == 0) drawLine(Color(0x88B99B7B), rim[i], rim[(i + 1) % rim.size], 1.dp.toPx())
            val now = t.value; val c = p.at(spin(Lens.keep(P(0.5 + 0.27 * cos(0.42 * now + 2.4), 0.46 + 0.22 * sin(0.61 * now + 0.5))), P.O, TURN)); tri.rewind(); tri.moveTo(a.x, a.y); tri.lineTo(b.x, b.y); tri.lineTo(c.x, c.y); tri.close(); drawPath(tri, Color(0x55FFFFFF)); drawPath(tri, Color(0xFF7A2230), style = line)
            drawCircle(Color(0x44000000), s * 0.026f, c + Offset(s * 0.006f, s * 0.01f)); drawCircle(Color(0xFFB3202C), s * 0.026f, c); drawCircle(Color(0xFFFF9A8F), s * 0.009f, c - Offset(s * 0.008f, s * 0.008f)) } }) }
private const val TURN = 14.0
private val EDGE by lazy { Lens.hill(null).map { spin(it, P.O, TURN) } }
private val SPECKS by lazy { DUSTED.chunked(DUSTED.size / 3 + 1).map { l -> l.map { spin(it, P.O, TURN) } } }
private val GOLDS = listOf(Color(0xFFE8B53A), Color(0xFFD99A17), Color(0xFFF0C558))
