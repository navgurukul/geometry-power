package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A sheet of dots breathing on its twin: rings gather round a red pin that wanders very slowly. */
@Composable
internal fun CrookedSheet(modifier: Modifier) { val dots = remember { Dots(scatter(150.0, 210.0, 11.0, Random(14))) }; val still = LocalStill.current; val awake = rememberAwake(); var t by remember { mutableFloatStateOf(0f) }; rememberFrames(on = !still, awake = awake) { t += it }
    Canvas(modifier.wakes(awake).clipToBounds()) { val k = maxOf(size.minDimension / 200f, size.width / 240f, size.height / 350f); val plot = Plot(Rect(Offset.Zero, size), Span(P(-size.width / k / 2.0, -size.height / k / 2.0), P(size.width / k / 2.0, size.height / k / 2.0))); drawRect(Brush.radialGradient(listOf(Color.White, Hue.paper, Color(0xFFF7E3C8)), Offset(size.width * 0.45f, size.height * 0.45f), size.maxDimension * 0.75f))
        val pin = P(18 + 16 * sin(t * 0.11), 8 + 14 * cos(t * 0.083)); val turn = 5.5 + 3.0 * sin(t * 0.5); for (n in 0..3) dots.draw(this, plot, Move.spin(pin, turn * n / 3), if (n == 3) Hue.film else Hue.dot, 0.45f + 0.18f * n, 3.4f); pushPin(plot.at(pin), size = (13 * k / density).coerceIn(7f, 20f)) } }
