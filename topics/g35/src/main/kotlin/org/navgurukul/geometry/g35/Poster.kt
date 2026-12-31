package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min

/** A clay elephant on its turning wheel. It grows up, then long, then wide, and the clay beside it grows with every pull. */
@Composable internal fun Living(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(20f); val t by rememberFrames(!still, awake); val dp = LocalDensity.current.density; val bench = rememberBench(); val light = Light.WALL; val wall = remember { Brush.verticalGradient(listOf(light.high, light.low)) }
    Canvas(modifier.clipToBounds().wakes(awake)) { val s = if (still) 7.5 else (3.2 + t / 1.6) % 10.0; fun at(i: Double) = 1 + smooth(s - i) - smooth((s - 8.6) / 1.2)
        val p = Pull(at(1.0), at(2.6), at(4.2)); val turn = 38 + (if (still) 0.0 else 16 * kotlin.math.sin(t * 0.35))
        drawRect(wall); val floor = size.height * 0.66f; val u = min(size.width * 0.31f, size.height * 0.22f)
        with(bench) { room(floor, light); val see = Look3(turn, 15.0, Offset(size.width * 0.47f, floor - u * 0.02f), u); stands(see, p, 2.0, dressed = true) }
        val e = min(size.width * 0.085f, size.height * 0.055f); bench.brush.bags(this, Look3(-32.0, 24.0, Offset(size.width * 0.5f, floor + (size.height - floor) * 0.80f), e), p) } }
