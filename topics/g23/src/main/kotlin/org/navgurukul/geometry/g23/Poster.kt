package org.navgurukul.geometry.g23

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

/** Seconds of one round, and the part of it in which the kolam is whole and the sun is up. */
private const val ROUND = 11f; private const val WHOLE = 8.4f; private const val FADES = 10f
/** The elbow turns from corner to corner until the line is home; then the sun comes and the kolam grows. When nobody touches it, it goes on to the whole kolam and rests there. */
@Composable internal fun TurningElbow(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val sq = remember { ring(S(-1, -2), S(3, 1), S(-1, 3)) }; val ps = remember { sq.map { it.p } }; val t = Hue.dawn
    val run = rememberFrames(on = !still, awake = awake); val clock = remember { arrayOf<androidx.compose.runtime.State<Float>?>(null) }; fun phase() = if (still) 9f else (run.value + (clock[0]?.value ?: 0f) + 5.4f) % ROUND
    val whole by remember { derivedStateOf { phase() in WHOLE..FADES } }; val tail = rememberFrames(on = !still && awake.asleep && !whole); clock[0] = tail
    Spacer(modifier.clipToBounds().wakes(awake).drawWithCache { val one = 3.7 * 2 / size.minDimension; val half = P(one * size.width / 2, one * size.height / 2); val plot = Plot(Rect(Offset.Zero, size), Span(half * -1.0, half)); val o = plot.at(P.O); val u = plot.px(1.0); val s = plot.seen(); val dots = ArrayList<Offset>(); for (x in ceil(s.lo.x).toInt()..floor(s.hi.x).toInt()) for (y in ceil(s.lo.y).toInt()..floor(s.hi.y).toInt()) dots += plot.at(P(x, y))
        val wide = 150.dp.toPx() * (size.minDimension / 200.dp.toPx()).coerceIn(0.5f, 1.2f); val halo = Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.42f), Color.Transparent), o, wide); val sun = Brush.radialGradient(listOf(Color(0xFFFFD08A).copy(alpha = 0.6f), Color.Transparent), Offset(size.width, 0f), size.maxDimension * 0.75f); val w = (u * 0.12f / density).dp; val most = (u * 0.62f / density).dp
        onDrawBehind { val now = phase(); val side = (now / 1.35f).coerceAtMost(4f); val i = side.toInt().coerceAtMost(3); val k = (side - i).coerceIn(0f, 1f); val e = ((k - 0.12f) / 0.7f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }; val day = ((now - 5.6f) / 1.4f).coerceIn(0f, 1f) * (1 - ((now - 10.2f) / 0.8f).coerceIn(0f, 1f)); val bloom = ((now - 5.8f) / 2.4f).coerceIn(0f, 1f); val fade = 1 - ((now - 10.3f) / 0.7f).coerceIn(0f, 1f); val p = Plot(plot.rect, plot.bounds)
            drawRect(t.ground(day)); if (day > 0) drawRect(sun, alpha = day); if (day < 1) scale(1f + 0.06f * sin(run.value * 6.1f), o) { drawCircle(halo, wide, o, alpha = 1 - day) }
            drawPoints(dots, PointMode.Points, t.ink.copy(alpha = 0.7f - 0.35f * day), u * 0.14f, StrokeCap.Round); lamp(p, day); if (bloom > 0) kolam(p, ps, bloom * fade, wide = w * 0.55f, most = most); for (j in 0 until 4) if (j < i || side >= 4) flour(p, ps[j], ps[(j + 1) % 4], t.line, wide = w, alpha = fade)
            if (side < 4) { val a = ps[i]; if (i == 0) { val q = ps[1] - ps[0]; val x = (e * 2).coerceAtMost(1f).toDouble(); val y = (e * 2 - 1).coerceAtLeast(0f).toDouble(); rod(p, a, a + P(q.x * x, 0.0), false, t, wide = w * 1.5f); if (y > 0) rod(p, a + P(q.x, 0.0), a + P(q.x, q.y * y), true, t, wide = w * 1.5f) }
                else { val lead = ps[i] - ps[i - 1]; val deg = 90.0 * e; elbow(p, a, P(3, 1), t, (i - 1) * 90.0 + deg, a, wide = w * 1.5f); flour(p, a, spin(a + lead, a, deg), t.line, wide = w, alpha = 0.9f) } } } }) }
