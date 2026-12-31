package org.navgurukul.geometry.g31

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin

/** The table's picture: grass that knows who is nearer, the border between, and a ball riding it slowly, always as far from one as from the other. */
@Composable internal fun Border(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val blades = remember { Blades(Span(P(-60, -60), P(60, 60)), quick = true, step = 2.6).apply { all() } }; val homes = remember { listOf(P.polar(15.0, 197.0), P.polar(15.0, 17.0)) }; val ways = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }; val held = remember { arrayOfNulls<Pair<Size, Plot>>(1) }
    Canvas(modifier.background(Airs.dusk.ground).clipToBounds().wakes(awake)) { val plot = held[0]?.takeIf { it.first == size }?.second ?: Plot.fit(Span(P(-24, -24), P(24, 24)), size, 0f).also { held[0] = size to it }; blades.draw(this, plot, homes, Color.Transparent)
        val u = (homes[1] - homes[0]).left.unit; val s = plot.at(u * -80.0); val e = plot.at(u * 80.0); drawLine(Color(0x66081E22), s, e, 8.dp.toPx()); drawLine(CREAM, s, e, 2.5.dp.toPx()); val at = u * (13.0 * (if (still) 0.75 else sin(t * 0.55 + 0.9))); val b = plot.at(at); val k = (minOf(size.width, size.height) / 150.dp.toPx()).coerceIn(0.7f, 1.5f)
        homes.forEachIndexed { i, h -> drawLine(CREAM, plot.at(h), b, 2.dp.toPx(), pathEffect = ways); drawCircle(Color(0xA0103034), 20.dp.toPx() * k, plot.at(h)); runner(plot.at(h), i, facing(h, at), 0f, 0f, 1.05f * k) }; drawCircle(Color(0xA0103034), 13.dp.toPx() * k, b); ball(b, 0f, 0f); if (size.width > 0) drawCircle(GOLD.copy(alpha = 0.5f), 13.dp.toPx() * k, b + Offset.Zero, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx())) } }
