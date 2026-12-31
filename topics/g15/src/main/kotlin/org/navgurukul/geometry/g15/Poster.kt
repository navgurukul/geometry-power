package org.navgurukul.geometry.g15

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

/** A torch beam bends off a leaning mirror and finds the keys. Straight on, behind the glass, hangs their twin. */
@Composable internal fun AcrossTheRoom(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time = rememberFrames(on = !still, awake = awake); val v = remember { Night(DarkRoom.FIRST, false) { p -> P.polar(1.0, 64.0).let { u -> P(u.x * p.x - u.y * p.y, u.y * p.x + u.x * p.y) } } }
    BoxWithConstraints(modifier.background(Hue.night.brush).clipToBounds().semantics { contentDescription = "A light bounces off a mirror onto some keys, as if it came from their twin behind the glass" }) { val s = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val d = LocalDensity.current.density; val art = remember(s, d) { NightArt(v, Plot.fit(v.all, s, 6 * d), s, d) }; val plot = art.plot; val way = remember { v.room.shine(v.room.spot).first.map(v::at) }; val twin = remember { v.keysLie.twin(v.glass) }
        Canvas(Modifier.fillMaxSize().wakes(awake)) { plot.ink.clear(); val k = if (still) 1.0 else ((time.value % 7f) / 2.6).coerceIn(0.0, 1.0); val hit = k >= 1
            folded(plot, v.glass, 1.0) { art.draw(this, keys = false, alpha = 0.20f) }; art.draw(this, if (hit) DarkRoom.Lit.KEYS else null, v.room.spot); mirror(plot, v.floor[0], v.floor[1], v.glass.n * -v.front.toDouble()); beam(plot, way, smooth(k)); side(plot, way[1], v.twin, Hue.twin.copy(alpha = 0.7f), 2.dp, dash = true); put(Things.key, plot, twin, art.key * 1.1f, Hue.twin, 0.9f); put(Things.key, plot, v.keysLie, art.key * 1.1f) } } }
