package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.min
import kotlin.math.sin

/** The living picture on the table: a pole breathing between two leans on a misty hill, its little steps all changing together, the stone always straight below. */
@Composable
internal fun HillPoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time by rememberFrames(!still, awake); val path = remember { Path() }; val den = LocalDensity.current.density; val kept = remember { arrayOfNulls<Any>(2) }
    Canvas(modifier) { val key = size; val hills = if (kept[0] == key) kept[1] as Hills else Hills(size, size.height * 0.86f, den * min(1f, size.width / (300 * den))).also { kept[0] = key; kept[1] = it }; drawRect(Hue.hill.sky); hills.draw(this, time); hills.grass(this)
        val a = 41 + 9 * sin(time * 0.45); val n = 6; val ground = size.height * 0.86f; val k = min(size.width * 0.74f / (n * cosD(32.0)).toFloat(), size.height * 0.74f / (n * sinD(50.0)).toFloat()); val f = Field(Offset(size.width * 0.12f, ground), k); val w = (size.width / 40f / den).coerceIn(3f, 9f); for (i in 0 until n - 1) step(path, f, a, i, lit = i == n - 2); val e = f.at(P.polar(n.toDouble(), a)); val top = f.at(P.polar(n - 1.0, a)); cane(f.o, e, n.toDouble(), w); thread(top, ground - top.y, w = w * 0.34f); loop(top, e - f.o) } }
