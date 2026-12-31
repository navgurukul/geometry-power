package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.max
import kotlin.math.pow

/** The photo again, on the front of the truck in the photo: how much smaller it is, and the one place that lies on itself. */
private const val NEXT = 0.30
private val HERE = P(3.2, -0.55)
private val CORNERS = listOf(P(-6.6, -8.6), P(13.4, -8.6), P(13.4, 11.4), P(-6.6, 11.4))

/** A photo in a photo in a photo, growing slowly and for ever about its one still place. Threads run through all the corners. */
@Composable
internal fun PhotoInPhoto(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val photo = remember { Photo(0.0) }
    Canvas(modifier.clipToBounds().wakes(awake)) { val a = HERE - CORNERS[0]; val b = CORNERS[2] - HERE; val mid = Offset(size.width * 0.5f, size.height * 0.56f)
        // At its smallest the outer photo just fills the poster, measured from the still place to each side.
        val one = max(max(mid.x / a.x, (size.width - mid.x) / b.x), max((size.height - mid.y) / a.y, mid.y / b.y)); val zoom = (1 / NEXT).pow(if (still) 0.22 else (0.1 + t / 16.0) % 1.0)
        for (i in 0..5) { val u = one * zoom * NEXT.pow(i); val lo = Offset((mid.x - a.x * u).toFloat(), (mid.y - b.y * u).toFloat()); val s = Size(((a.x + b.x) * u).toFloat(), ((a.y + b.y) * u).toFloat()); if (s.width < 7.dp.toPx()) break
            val e = (s.width * 0.022f).coerceAtLeast(1f); if (i > 0) { drawRect(Color(0x55000000), lo - Offset(e, e * 0.2f), Size(s.width + 2 * e, s.height + 2 * e)); drawRect(Color(0xFFFFFDF6), lo - Offset(e, e), Size(s.width + 2 * e, s.height + 2 * e)) }
            within(Rect(lo, s)) { photo.draw(this, Plot(Rect(lo, s), Span(CORNERS[0], CORNERS[2]))) } }
        for (c in CORNERS) { val v = c - HERE; val far = mid + Offset((v.x * one * 4).toFloat(), (-v.y * one * 4).toFloat()); drawLine(Hue.night.copy(alpha = 0.55f), mid, far, 3.4f.dp.toPx(), StrokeCap.Round); drawLine(Color.White, mid, far, 1.6f.dp.toPx(), StrokeCap.Round) }
        nail(mid) } }
