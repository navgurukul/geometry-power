package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

/**
 * The shape is rubbed out and only the middles of its sides are left. Each side runs from its corner through its red dot and as far again. The last side closes by itself,
 * and it goes on closing wherever the first corner is pulled: that is the riddle.
 */
@Composable
internal fun DrawBack(stage: Stage, next: (List<P>) -> Unit) { val gone = remember { stage.pose().pose(lost(stage.rng), stage.rng) }; var got by remember { mutableIntStateOf(1) }; var tap by remember { mutableStateOf<P?>(null) }; var bad by remember { mutableStateOf<P?>(null) }; var pulled by remember { mutableStateOf(P.O) }; var far by remember { mutableDoubleStateOf(0.0) }; var arrows by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var jumps by remember { mutableIntStateOf(0) }; var shape by remember { mutableStateOf(gone) }
    val settle by rememberRun(if (got > 1) got else null, stage.still, 450); val shut by rememberRun(got == 4, stage.still, 1300); val sounds = LocalSounds.current; val set = rememberGeo(); val closed = got == 4 && shut >= 1f; val done = closed && far > 150; val name = "ABCD"; val dot = "PQRS"
    val say = when { done -> "It closes 'every' time, however odd the shape."; closed -> "The last side has S at its 'middle'. Pull A about: will it always?"; got == 4 -> "And the last side, from 'D' back to 'A'…"; bad != null -> "'${dot[got - 1]}' is not the middle of that line. Go as far past it as before it."; got == 1 -> "The shape is gone, but its 'middles' are left. From A, tap corner 'B'."; else -> "${dot[got - 2]} is the middle of ${name[got - 2]}${name[got - 1]}. From ${name[got - 1]} through ${dot[got - 1]}, tap corner '${name[got]}'." }
    Floor(say, PAGE, room = LOW, pad = { if (got < 4) Pick("Place it for me") { bad = null; tap = null; got++; sounds.pop() } else if (closed) Bar { Pick("Move A for me") { jumps++ }; Go("Why?", done) { next(shape) } } }) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = Span.of(gone)
        val base = remember(w, h) { val k = minOf(1.0, (w / u - 110) / s.w, (h / u - 110) / s.h); gone.map { (it - s.mid) * k + P(w / u / 2, h / u / 2) } }; val dots = remember(base) { middles(base) }; val plot = remember(w, h) { plotFor(w, h, u) }; val leash = remember(base) { leash(dots, base[0], (w / u).toDouble(), (h / u).toDouble(), 16.0) }; val on = around(dots, base[0] + pulled); val grab = remember { arrayOf(Offset.Zero) }
        fun pull(to: P) { val q = P(to.x.coerceIn(leash.first.x, leash.second.x), to.y.coerceIn(leash.first.y, leash.second.y)); far += q far on[0]; pulled = q - base[0]; shape = around(dots, q) }
        fun reach(p: P) { val from = on[got - 1]; val end = on[got]; val long = from far end; if (abs(norm((p - from).dir - (end - from).dir + 180) - 180) < 15) stage.estimated(Sense.LENGTH, from far p, long); if ((p far end) <= maxOf(14.0, minOf(stage.slack(Sense.LENGTH, long), 0.10 * long))) { tap = p; bad = null; got++; sounds.good() } else { bad = p; sounds.thud() } }
        /* Places are counted in lines of the page, for someone who hears them. */ fun at(p: P) = "${tidy(p.x / 26)} across ${tidy(p.y / 26)} up"
        Backdrop(w, h) { page(u) }
        Canvas(Modifier.fillMaxSize().testTag("back").semantics { contentDescription = "A page with four red dots, the middles of four sides. " + dots.indices.joinToString(" ") { "Dot ${dot[it]} is at ${at(dots[it])}." } + (0 until got).joinToString("") { " Corner ${name[it]} is at ${at(on[it])}." } }.finger(
            onDown = { p -> held = closed && near(p, plot.at(on[0]), 46 * u); if (held) grab[0] = plot.at(on[0]) - p; held || got < 4 }, onMove = { p, _ -> if (held) pull(plot.back(p + grab[0])) },
            onUp = { p, tapped -> if (held) { if (tapped) arrows = !arrows } else if (tapped && got < 4) reach(plot.back(p)); held = false })) { val o = on.map(plot::at); val m = dots.map(plot::at); if (closed) { ink(o, u); if (done) inner(m, u, 0.7f, marks = false) } else { for (i in 0 until got - 1) { val e = if (i == got - 2 && tap != null) mix(plot.at(tap!!), o[i + 1], ease(settle)) else o[i + 1]; drawLine(PEN, o[i], e, 3.6f * u, StrokeCap.Round) }; if (got == 4) drawLine(PEN, o[3], mix(o[3], o[0], ease(shut)), 3.6f * u, StrokeCap.Round) }
            /* What two halves are equal is marked on the side that was drawn last. */ val i = if (closed) 3 else if (got in 2..3) got - 2 else -1; if (i >= 0 && !held) { strokes(o[i], m[i], 1, u, Hue.leaf); strokes(m[i], o[(i + 1) % 4], 1, u, Hue.leaf) }
            bad?.let { val e = plot.at(it); val c = mix(o[got - 1], e, 0.5f); dashed(o[got - 1], e, u, Hue.bad, 3f); drawCircle(Color.White, 8 * u, c); drawCircle(Hue.bad, 8 * u, c, style = Stroke(2.6f * u)) }
            val heart = (m[0] + m[2]) / 2f; fun out(p: Offset): Offset { return (p - heart).let { it / it.getDistance().coerceAtLeast(1f) } }
            for (j in m.indices) { drawCircle(Color.White, 8 * u, m[j]); drawCircle(RED, 6 * u, m[j]); stamp(set, dot.substring(j, j + 1), m[j] - out(m[j]) * (19 * u), u, RED, 14f) }
            for (j in 0 until got) { val big = j == 0 && closed || j == got - 1 && got < 4; if (big) drawCircle(PEN.copy(alpha = 0.18f), (if (held) 26 else 18) * u, o[j]); drawCircle(PEN, 7 * u, o[j]); stamp(set, name.substring(j, j + 1), o[j] + out(o[j]) * (20 * u), u, size = 15f) } }
        if (closed) { QuietSpot("Corner A", plot.at(on[0])) { arrows = !arrows }; if (arrows) Arrows("Corner A", Modifier.align(Alignment.BottomEnd)) { x, y -> pull(on[0] + P(x * 22.0, y * 22.0)) }
        }
        LaunchedEffect(jumps) { if (jumps > 0) pull(open(dots, on[0], leash, stage.rng)) } } }
