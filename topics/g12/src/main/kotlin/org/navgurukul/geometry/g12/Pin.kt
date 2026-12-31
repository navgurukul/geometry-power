package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.rememberGeo

/**
 * The spin backwards: the paper and its copy lie there, and the pin is gone. A pin in the wrong place throws the copy beside its twin, twice as far as the pin was off.
 * The letters help someone who comes back for the first time; after that the matching corners must be seen.
 */
@Composable
internal fun FindPin(stage: Stage, shape: List<P>, next: () -> Unit) { val it0 = remember { Spun.make(stage.pose().pose(shape, stage.rng), stage.rng) }; val ps = it0.ps; val twin = it0.twin; var pin by remember { mutableStateOf<P?>(null) }; var used by remember { mutableStateOf<P?>(null) }; var good by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var runs by remember { mutableIntStateOf(0) }; var arrows by remember { mutableStateOf(false) }; val run by rememberRun(runs, stage.still, 1200); val sounds = LocalSounds.current; val set = rememberGeo(); val named = stage.depth <= 3 || misses >= 2 || good; val over = used != null && run >= 1f
    fun move(p: P) { if (good) return; pin = p; used = null }
    val say = when { good && over -> "It fits! The pin is 'half-way' from each corner to its twin."; good -> "Watch the copy…"; over -> if (misses >= 2) "The pin is as far from 'A' as from its twin 'A′'. Move it." else "It lands beside its twin. Move the 'pin', and spin again."; used != null -> "Watch the copy…"; pin != null -> "Spin it: will it land on its 'twin'?"; else -> "This copy was spun 'half a turn'. Tap where the pin was." }
    Floor(say, Table.MAT.ground, light = true, room = 119.dp, pad = { if (good) { if (over) { Bar { Slip("AM = MA′", true); Slip("BM = MB′", true) }; Go("Go on", onClick = next) } }
        else Bar { Go("Spin it", pin != null && used == null) { val p = pin!!; val half = ps.maxOf { it far it0.pin }; val near = (p far it0.pin) <= minOf(stage.slack(Sense.LENGTH, half), 0.08 * half); good = near; if (near) pin = it0.pin else misses++; used = pin; runs++; arrows = false; if (near) sounds.good() else sounds.thud() }; if (misses >= 3) Pick("Show me") { pin = it0.pin; used = pin; good = true; runs++; arrows = false; sounds.pop() } } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), ps + twin, 36 * u, 30 * u) }; val grab = remember { arrayOf(Offset.Zero) }
        /* Places are counted in squares of the mat, for someone who hears them. */ fun place(p: P): String { val o = plot.at(p); return "${tidy(o.x / (24.0 * u))} across ${tidy((h - o.y) / (24.0 * u))} up" }
        val told = remember(w, h, named) { if (named) ps.indices.joinToString(". ") { "Corner ${"ABC"[it]} is at ${place(ps[it])}, its twin at ${place(twin[it])}" } else "One has corners at ${ps.joinToString(", ") { place(it) }}. The other has corners at ${twin.sortedBy { it.x }.joinToString(", ") { place(it) }}" }
        Backdrop(plot) { mat(u); cut(twin.map(plot::at), LEMON, u, alpha = 0.55f); cut(ps.map(plot::at), CORAL, u) }
        Canvas(Modifier.fillMaxSize().clipToBounds().testTag("pin").semantics { contentDescription = "Two paper triangles on a mat with squares. $told. " + (pin?.let { "Your pin is at ${place(it)}." } ?: "There is no pin yet.") }.finger(
            onDown = { at -> grab[0] = pin?.let { plot.at(it) }?.takeIf { near(it, at, 40 * u) }?.let { it - at } ?: Offset.Zero; !good }, onMove = { at, _ -> move(plot.back(at + grab[0])) },
            onUp = { at, tapped -> if (tapped && !good) { if (pin?.let { near(plot.at(it), at, 26 * u) } == true) arrows = !arrows else { move(plot.back(at)); sounds.pop() } } })) {
            val at = used; if (at != null) { val g = 180.0 * ease(run); val o = ps.map { plot.at(spin(it, at, g)) }; shape(o, LEMON.copy(alpha = 0.80f)); shape(o, if (over && !good) Hue.bad else Color.White, Stroke(2.6f * u, join = StrokeJoin.Round)); if (over && !good) for (i in ps.indices) dashed(o[i], plot.at(twin[i]), u, Color.White.copy(alpha = 0.8f), 1.8f) }
            val c = pin?.let { plot.at(it) }; if (over && c != null) { val some = if (good) ps.indices else if (misses >= 2) 0..0 else IntRange.EMPTY; for (i in some) { val a = plot.at(ps[i]); val z = plot.at(twin[i]); drawLine(Color.White.copy(alpha = 0.8f), a, z, 2.2f * u); if (good) { strokes(a, c, i + 1, u, Hue.word, 0.55f); strokes(c, z, i + 1, u, Hue.word, 0.45f) } } }
            if (named) { val m = plot.at(centroid(ps)); val n = plot.at(centroid(twin)); val k = (m + n) / 2f; for (i in ps.indices) { val a = plot.at(ps[i]); val z = plot.at(twin[i]); stamp(set, "ABC".substring(i, i + 1), a + outside(a, m, k, u) * (19 * u), u); stamp(set, "ABC".substring(i, i + 1) + "′", z + outside(z, n, k, u) * (19 * u), u, Hue.word) } }
            if (c != null) { ringAt(c, u); if (good && over) stamp(set, "M", c + Offset(22 * u, 0f), u, size = 13f) } }
        if (!good) { val c = pin; QuietSpot(if (c == null) "Put a pin in the mat" else "Your pin", if (c == null) Offset(w / 2, h * 0.3f) else plot.at(c)) { if (c == null) pin = plot.back(Offset(w / 2, h * 0.3f)); arrows = !arrows }; if (c != null && arrows) Arrows("Pin", Modifier.align(if (plot.at(c).x > w / 2) Alignment.BottomStart else Alignment.BottomEnd)) { x, y -> move(plot.back(plot.at(c) + Offset(x * 6f, y * -6f) * u)) } } } }
/** Which way the letter of corner [a] lies: away from the middle [m] of its paper, but beside the corner where the gap [k] between the papers is near. */
private fun outside(a: Offset, m: Offset, k: Offset, u: Float): Offset { val o = (a - m).let { it / it.getDistance() }; val d = k - a; if (d.getDistance() > 74 * u) return o; val side = Offset(-o.y, o.x) * (if (d.x * -o.y + d.y * o.x > 0) -1f else 1f); return (o * 0.3f + side).let { it / it.getDistance() } }
