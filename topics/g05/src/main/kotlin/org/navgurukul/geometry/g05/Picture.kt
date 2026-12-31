package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min

/** The living picture for the table: a brass corner is carried up a road in the mist, and the upper track swings until it fits. */
@Composable
internal fun Picture(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
    Box(modifier.clipToBounds().wakes(awake)) {
        fun now(): Triple<Float, Float, Float> { val s = if (still) 7f else (t + 1.2f) % 10f; val away = ramp(s, 9f, 9.9f); return Triple(ramp(s, 1f, 3.6f) * (1 - away), ramp(s, 4.4f, 6.2f) * (1 - away), s) }
        Canvas(Modifier.fillMaxSize()) { val u = min(size.width, size.height) / 170; val (_, fit, _) = now(); drawRect(Dawn.ground); val b = 68.0; val up = ray(b); val mid = Offset(size.width / 2, size.height / 2); val c1 = mid - up * (38 * u); val c2 = mid + up * (38 * u); val t1 = 118.0; val t2 = t1 - 13 * (1 - fit)
            lane(Skin.TRACKS, c1, b + t1, u); lane(Skin.TRACKS, c2, b + t2, u); crossing(Skin.TRACKS, mid, b, u) }
        Mist({ 0.86f }, { t }) { val u = min(size.width, size.height) / 170; val up = ray(68.0); val mid = Offset(size.width / 2, size.height / 2); listOf(Clear(mid - up * (38 * u), 66 * u), Clear(mid + up * (38 * u), 66 * u)) }
        Canvas(Modifier.fillMaxSize()) { val u = min(size.width, size.height) / 170; val (go, fit, _) = now(); val b = 68.0; val up = ray(b); val mid = Offset(size.width / 2, size.height / 2); val c1 = mid - up * (38 * u); val t1 = 118.0; val c = c1 + up * (76 * u * go); var s = 12 * u; while (s < 76 * u * go) { val p = c1 + up * s; drawLine(Dawn.brass.copy(alpha = 0.45f), p, p + ray(b + t1) * (44 * u), 1.7f * u, StrokeCap.Round); s += 12 * u }
            if (go > 0.98f) bare(c, b + t1, -13.0 * (1 - fit), 50 * u, u); fan(c, b, t1, 21 * u, 0, u); keeper(c, b, b + t1, u * 0.72f, 62f) } } }
