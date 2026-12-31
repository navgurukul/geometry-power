package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames

// A small moon rolls under a rover that never turns on a side. Three wet lines, three square corners, and she is home.

@Composable internal fun Poster38(modifier: Modifier) { val awake = rememberAwake(); val still = LocalStill.current; val t = rememberFrames(!still, awake); val orb = remember { Orb(11) }; val d = remember { Drive(listOf(Tile.ON, Tile.RIGHT, Tile.RIGHT), 65.0, Aim.HOME.go(20.0, 70.0)) }; val rest = remember { val m = (d.stop(0) + d.stop(1) + d.stop(2)).unit; Aim.HOME.go(20.0, 70.0).to(m) }
    Canvas(modifier) { drawRect(Airs.night.ground); stars(5, 34); val s = minOf(size.width, size.height); orb.c = center; orb.r = s * 0.40f
        // Nine seconds of driving; then the moon rolls so that the whole triangle lies towards us, and rests.
        val go = if (still) 1f else (t.value / 9f).coerceIn(0f, 1f); val back = if (still) 1f else part(t.value, 9.2f, 11f); val m = d.total * go; val at = d.aimAt(m); orb.aim = if (back > 0) at.to(rest.out, back.toDouble()) else at
        with(orb) { ball(); if (back > 0) fill(listOf(d.stop(0), d.stop(1), d.stop(2)), PAINT.copy(alpha = 0.25f * back)); for (l in d.legsAt(m)) road(l.from, l.ahead, l.deg, PAINT, s / 72 / 1.dp.toPx() * 1f, wet = true)
            for (i in 0..2) if (m >= i * 100 - 1 && (i > 0 || go >= 1f)) { val a = d.stop(i); val p = Ball.ahead(a, d.stop((i + 1) % 3)); val q = Ball.ahead(a, d.stop((i + 2) % 3)); if (p != null && q != null) bend(a, p, q, INK, 12.0, s / 150 / 1.dp.toPx()) }; rover(at.out, at.heading(d.wayAt(m)), PAINT, s / 230 / 1.dp.toPx()) } } }
