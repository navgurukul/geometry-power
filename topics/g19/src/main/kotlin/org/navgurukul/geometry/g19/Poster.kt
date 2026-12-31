package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.min
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

/** How big each ring is, against the first. */
private val GROWN = DoubleArray(5) { Math.pow(1.42, it.toDouble()) }
/** The web fitted to the room it has, worked out again only when that changes. */
private class Fit { var room = Size.Unspecified; var plot: Plot? = null }

/** The web at dawn. The lamp walks round, tying ring after ring, each thread facing the way of the one inside it; then it all begins again. */
@Composable
internal fun WebPoster(modifier: Modifier) { val web = remember { Web.FIRST.turnedBy(12.0) }; val still = LocalStill.current; val awake = rememberAwake(30f); val time by rememberFrames(!still, awake); val fit = remember { Fit() }
    Canvas(modifier.clipToBounds().background(Hue.dawn.ground).drawWithCache(dawnBack).wakes(awake)) { val rings = 4; val per = 1.7f; val all = rings * 5; val t = if (still) all - 7.4f else (time / per + 7.6f) % (all + 4); val step = min(t.toInt(), all); val part = if (step >= all) 0f else smooth(((t - step) * 1.25).coerceAtMost(1.0)).toFloat()
        fun far(j: Int, i: Int) = web.inner(i) * GROWN[j]
        val top = web.inner.max() * GROWN[rings]
        if (fit.room != size) { fit.room = size; fit.plot = fitIn(web.ring { far(rings, it) }, Rect(Offset.Zero, size), min(size.width, size.height) * 0.10f) }; val plot = fit.plot ?: return@Canvas; spokes(plot, web, top * 1.5); ring(plot, web, knots = false) { web.inner(it).toDouble() }
        for (n in 0 until step) { val j = n / 5 + 1; val i = n % 5; silk(plot.at(web.at(i, far(j, i))), plot.at(web.at(i + 1, far(j, i + 1))), Silk.NEW) }; knot(plot.at(P.O), Hue.gold, 4f)
        val j = min(step / 5 + 1, rings); val i = if (step >= all) 0 else step % 5; val a = plot.at(web.at(i, far(j, i))); val b = plot.at(web.at(i + 1, far(j, i + 1))); if (part > 0) silk(a, a + (b - a) * part, Silk.NEW, color = Color(0xFFFFE9B0)); spinner(a + (b - a) * part, if (still) 0f else time) } }
