package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.math.sin

/** A frame on its striped cloth: one pole and one corner are tight, so the last corner slides along a chalk line, on and off the cloth. */
@Composable internal fun FairPoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time = rememberFrames(!still, awake); val home = remember { val t = Tri(7.0, 5.0, 8.0); t.ps.map { org.navgurukul.geometry.core.geo.spin(it - P(3.6, 1.6), P.O, 14.0) } }; val kept = remember { arrayOfNulls<Any>(3) }
    Canvas(modifier.background(Brush.verticalGradient(listOf(Hue.fair.top, Hue.fair.low))).wakes(awake)) { val plot = (kept[0] as? Plot)?.takeIf { kept[2] == size } ?: Plot.fit(Span(P(-4.6, -3.6), P(5.6, 4.4)), size, min(size.width, size.height) * 0.05f).also { kept[0] = it; kept[1] = Cloth(home.map(it::at), it.px(0.62)); kept[2] = size }; val cloth = kept[1] as Cloth; val u = plot.px(1.0); plot.ink.clear()
        for (k in 1..4) drawCircle(Color(0x26FFFFFF), u * 1.7f * k, plot.at(P.O), style = Stroke(u * 0.16f)); cloth.draw(this)
        val a = home[0]; val dir = (home[2] - a).unit; val s = if (still) 0.9 else 0.95 * sin(time.value * 0.7); val c = home[2] + dir * s; val w = (u * 0.4f).toDp()
        drawLine(Color(0x59512A08), plot.at(a), plot.at(a + dir * 8.6), u * 0.26f, StrokeCap.Round); drawLine(Color.White, plot.at(a), plot.at(a + dir * 8.6), u * 0.13f, StrokeCap.Round)
        val ps = listOf(a, home[1], c); hinge(plot, ps[1], a, c, true, w, r = (u * 1.15f).toDp()); pole(plot, a, home[1], true, w); pole(plot, home[1], c, false, w); pole(plot, a, c, false, w); knob(plot, a, true, w); knob(plot, home[1], false, w); knob(plot, c, false, w) } }
