package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.cos
import kotlin.math.sin

/** Two tied ribbons drift to and fro. The middle dancer runs after them; the last one stands quite still. */
@Composable
internal fun DancePoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time = rememberFrames(on = !still, awake = awake); val figs = remember { Figure16() }; val thread = remember { Path() }; val ring = remember { Path() }
    Canvas(modifier.clipToBounds().wakes(awake).drawWithCache { val earth = Brush.radialGradient(listOf(Color(0xFFC8582F), Color(0xFF96361A)), Offset(size.width / 2, size.height / 2), size.maxDimension * 0.75f); onDrawBehind { drawRect(earth) } }) { val plot = middle(size, 4.6); val t = if (still) 0.0 else sin(time.value * 0.8) * 0.5; val a = 14.0; fun q(x: Double, y: Double) = turnedBy(P(x, y), a)
        for (r in listOf(1.5, 2.9)) for (i in 0 until 12) { val o = P.polar(r, i * 30.0 + r * 10); drawCircle(Hue.chalk.copy(alpha = 0.14f), plot.px(if (r < 2) 0.14 else 0.22), plot.at(o)) }; drawCircle(Hue.chalk.copy(alpha = 0.12f), plot.px(2.2), center, style = Stroke(1.5.dp.toPx()))
        val x1 = -1.45 + t; val x2 = x1 + 2.9; val u = q(0.0, 1.0); ribbon(plot, q(x1, 0.0), u, 0); ribbon(plot, q(x2, 0.0), u, 1)
        val h = 3.1; val m1 = plot.at(q(x1, h)); val m2 = plot.at(q(x2, h)); val dip = plot.at(q((x1 + x2) / 2, h - 0.7)); thread.reset(); thread.moveTo(m1.x, m1.y); thread.quadraticTo(dip.x, dip.y, m2.x, m2.y); drawPath(thread, Hue.dark, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round)); drawPath(thread, Hue.gold, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        val from = -2.9; val start = Move.spin(P.O, 62.0 - 90 + a) then Move.slide(q(from, -0.7)); val f1 = Move.flip(q(x1, 0.0), q(x1, 1.0)); val f2 = Move.flip(q(x2, 0.0), q(x2, 1.0)); var m = start
        val end = plot.at((start then f1 then f2).apply(P.O)); drawCircle(Hue.chalk.copy(alpha = 0.22f), plot.px(1.15), end); drawCircle(Hue.chalk.copy(alpha = 0.8f), plot.px(1.15), end, style = Stroke(2.dp.toPx()))
        for (i in 0..2) { figs.draw(this, plot, m.frame(), Wear.row[i], s = 0.86, sway = if (still) 0f else sway(time.value, i)); if (i == 0) m = m then f1 else if (i == 1) m = m then f2 } } }
