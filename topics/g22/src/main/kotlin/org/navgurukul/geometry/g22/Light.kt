package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// "Move the shutters, keep the light". Four equal shutters in a square skylight, at the end of a violet evening. They slide and never turn.

internal val DUSK = Brush.verticalGradient(listOf(Color(0xFF241A47), Color(0xFF3A2867), Color(0xFF5A3B84)))
internal val SKY = listOf(Color(0xFFFFFBE0), Color(0xFFFFE58A), Color(0xFFFFC24B))
private val WALNUT = Color(0xFF5B3A6B); private val WALNUT2 = Color(0xFF432A52)

@Composable
internal fun LightWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val deep = stage.depth
    key(at) { when {
        deep <= 2 -> when (at) { 0 -> Slides(stage, 3.0, 4.0, bet = true, back = false, "Now it makes 'two' upright squares.", "Count it") { at = 1 }; 1 -> Count(stage, 3, 4) { at = 2 }; else -> Slides(stage, 3.0, 4.0, bet = false, back = true, "One tilted square again, and it still holds 'c:25'. So it is 'c:5' wide.", "Done", numbers = true) { stage.done(Keep.light(3, 4)) } }
        deep == 3 -> when (at) { 0 -> Slides(stage, 3.0, 4.0, bet = false, back = true, "'a:9' and 'b:16' became 'one' tilted shape. But is it truly a square?", "Look closer", numbers = true) { at = 1 }; 1 -> Sharp(stage, 3.0, 4.0) { at = 2 }; else -> { val q = remember { Make.light(stage.rng) }; AskView(stage, q) { stage.done(Keep.light(q.a, q.b)) } } }
        else -> when (at) { 0 -> Hinge(stage) { at = 1 }; 1 -> Sharp(stage, 2.5, 4.5) { at = 2 }; else -> { val q = remember { LightLetters((0..3).shuffled(stage.rng)) }; AskView(stage, q) { stage.done(Keep.letters()) } } } } } }

/** Where the shutters are, and how they go. Tap one and it slides by itself. */
private class Sliders(val still: Boolean, start: Float) { val t = mutableStateListOf(start, start, start); val jobs = arrayOfNulls<Job>(3)
    fun at(i: Int) = if (i < 3) t[i].toDouble() else 0.0
    fun free(s: Shutters, i: Int) = i < 3 && s.free(i, t.map { it.toDouble() }) }

/** Three slides: one across to its twin, one along, one up. With [back], from the two upright squares to the tilted one. */
@Composable
private fun Slides(stage: Stage, a: Double, b: Double, bet: Boolean, back: Boolean, end: String, next: String, numbers: Boolean = false, onDone: () -> Unit) { val s = remember { Shutters(a, b) }; val m = remember { Sliders(stage.still, if (back) 1f else 0f) }; var said by remember { mutableStateOf(if (bet) "" else "-") }; var stuck by remember { mutableStateOf(false) }; val goal = if (back) 0f else 1f; val all = m.t.all { it == goal }; val moved = m.t.count { it == goal }
    var ever by remember { mutableStateOf(false) }; if (all) ever = true
    val say = when { said.isEmpty() -> "A tilted patch of 'light' is left. If the shutters slide, is it less, or more?"; ever -> (if (!bet) "" else if (said == "same") "Yes, just the 'same' light: they only slid. " else "The 'same' light: they only slid. ") + end; stuck -> "Another shutter is in the way. Move the one with the 'arrows'."
        moved > 0 || m.t.any { it != 0f && it != 1f } -> "They only 'slide'. Watch how much 'light' is left."; back -> "Two squares of light, 'a:9' and 'b:16'. Slide the shutters to make 'one' of them."; else -> "Pull a shutter along its arrows. Slide it all the way." }
    Hall(say, DUSK, light = true, high = 76, pad = { if (said.isEmpty()) Reach { for ((id, name) in listOf("less" to "Less", "same" to "The same", "more" to "More")) Pick(name) { said = id } } else if (ever) Go(next, onClick = onDone) else Sum("Shutters in place: $moved of 3", light = true, size = 16) }) {
        Skylight(s, m, stage.still, on = said.isNotEmpty() && !ever, goal = goal, numbers = numbers) { stuck = it } } }

/** The skylight. A shutter that is free can be pulled along its rail, or tapped. */
@Composable
private fun BoxWithConstraintsScope.Skylight(s: Shutters, m: Sliders, still: Boolean, on: Boolean, goal: Float = 1f, numbers: Boolean = false, low: Float = 0f, squares: Boolean = false, over: DrawScope.(Plot, Float) -> Unit = { _, _ -> }, onStuck: (Boolean) -> Unit = {}) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val sky = remember { Path() }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val hand = remember { floatArrayOf(-1f, 0f) }
    val plot = remember(w, h, s.w, low) { Plot(Rect(24 * d, 20 * d, w - 24 * d, h - (20 + low) * d), Span(P(0, 0), P(s.w, s.w))) }
    val glass = remember(plot) { plot.at(P(0.0, s.w)).let { Brush.linearGradient(SKY, it, it + Offset(plot.px(s.w), plot.px(s.w))) } }
    fun arrive(i: Int) { if (m.t[i] == goal) sounds.pop() else sounds.note(260.0, 60, 0.1f); buzz() }
    fun send(i: Int, to: Float) { m.jobs[i]?.cancel(); if (still) { m.t[i] = to; arrive(i); return }; m.jobs[i] = scope.launch { Animatable(m.t[i]).animateTo(to, tween((520 * abs(to - m.t[i])).toInt() + 60)) { m.t[i] = value }; m.t[i] = to; arrive(i) } }
    fun tap(i: Int) { if (!m.free(s, i)) { sounds.thud(); onStuck(true); return }; onStuck(false); send(i, if (m.t[i] > 0.5f) 0f else 1f) }
    Canvas(Modifier.fillMaxSize().testTag("skylight").semantics { contentDescription = "A square skylight with four shutters. " + (if (m.t.all { it == 1f }) "The light makes two upright squares." else if (m.t.all { it == 0f }) "The light makes one tilted square." else "Some shutters have moved.") }.stroke(on, onDown = { p -> val q = plot.back(p); hand[0] = (0..3).firstOrNull { holds(s.at(it, m.at(it)), q) }?.toFloat() ?: -1f; val i = hand[0].toInt(); if (i in 0..2) { hand[1] = m.t[i]; if (m.free(s, i)) m.jobs[i]?.cancel() }; i >= 0 },
        onMove = { _, by -> val i = hand[0].toInt(); if (i in 0..2 && m.free(s, i)) { val v = s.slide[i]; val step = (by.x * v.x - by.y * v.y) / (plot.scale * (v.x * v.x + v.y * v.y)); m.t[i] = (m.t[i] + step.toFloat()).coerceIn(0f, 1f); if (step != 0.0) onStuck(false) } },
        onUp = { _, tapped -> val i = hand[0].toInt(); if (i == 3) { sounds.thud(); onStuck(true) } else if (i in 0..2) { if (tapped) tap(i) else if (m.free(s, i)) send(i, if (abs(m.t[i] - hand[1]) > 0.3f) (if (m.t[i] > hand[1]) 1f else 0f) else hand[1]) else { sounds.thud(); onStuck(true) } } })) { val u = d; beams(u)
        val o = plot.at(P(0.0, s.w)); val side = plot.px(s.w); val box = Rect(o, Size(side, side)); drawRect(Color(0xFFFFE9A0).copy(alpha = 0.16f), box.topLeft - Offset(12 * u, 12 * u), Size(side + 24 * u, side + 24 * u))
        drawRect(glass, box.topLeft, box.size)
        val before = m.t.all { it == 0f }; val after = m.t.all { it == 1f }
        if (squares && after) { units(plot, s.small, s.a, u); units(plot, s.big, s.b, u) }
        for (i in intArrayOf(3, 1, 2, 0)) shutter(plot, s.at(i, m.at(i)), path, sky, u, on && m.free(s, i) && m.t[i] != goal)
        drawRect(Color(0xFF1B1236), box.topLeft - Offset(5 * u, 5 * u), Size(side + 10 * u, side + 10 * u), style = Stroke(10 * u)); drawRect(Color(0xFF8E73B8), box.topLeft, box.size, style = Stroke(1.6f * u))
        if (on) for (i in 0..2) if (m.free(s, i) && m.t[i] != goal && m.t[i] == 1 - goal) { val c = plot.at(centroid(s.at(i, m.at(i)))); val v = s.slide[i] * (if (goal > 0.5f) 1.0 else -1.0); handle(c, Offset(v.x.toFloat(), -v.y.toFloat()), u, color = Color(0xFFE07A1F)) }
        if (numbers && after) { label(set, num(s.a * s.a), plot.at(centroid(s.small)), u, Hue.a); label(set, num(s.b * s.b), plot.at(centroid(s.big)), u, Hue.b) }; if (numbers && before) label(set, num(s.a * s.a + s.b * s.b), plot.at(centroid(s.tilted)), u, Hue.c)
        over(plot, u) }
    if (on) for (i in 0..2) QuietSpot(listOf("Shutter one", "Shutter two", "Shutter three")[i], plot.at(centroid(s.at(i, m.at(i))))) { tap(i) } }
private fun DrawScope.beams(u: Float) { for (i in 0..3) { val y = size.height * (0.08f + 0.29f * i); drawLine(Color(0xFF1B1236).copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 13 * u); drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y - 7 * u), Offset(size.width, y - 7 * u), 1.5f * u) } }
private fun DrawScope.units(plot: Plot, sq: List<P>, n: Double, u: Float) { val c = Color(0xFFB06A00).copy(alpha = 0.55f); val k = n.roundToInt(); for (i in 1 until k) { val t = (i / n).toFloat(); val (p, q, r, s) = sq.map(plot::at); drawLine(c, mix(p, q, t), mix(s, r, t), 1.6f * u); drawLine(c, mix(p, s, t), mix(q, r, t), 1.6f * u) } }
/** One shutter: slats that all run one way, so everyone can see that it never turns. */
internal fun DrawScope.shutter(plot: Plot, ps: List<P>, path: Path, clip: Path, u: Float, free: Boolean) { path.trace(plot, ps); drawPath(path, if (free) Color(0xFF7A4F8C) else WALNUT); clip.trace(plot, ps); clipPath(clip) { val b = clip.getBounds(); var y = b.top - ((b.top) % (13 * u)); while (y < b.bottom) { drawLine(WALNUT2.copy(alpha = 0.75f), Offset(b.left, y), Offset(b.right, y), 2.2f * u); drawLine(Color.White.copy(alpha = 0.08f), Offset(b.left, y + 2 * u), Offset(b.right, y + 2 * u), 1.4f * u); y += 13 * u } }
    drawPath(path, Color(0xFF2A1838), style = Stroke(2.4f * u, join = StrokeJoin.Miter)) }

/** How much light is that? The two upright squares are ruled in units. */
@Composable
private fun Count(stage: Stage, a: Int, b: Int, onDone: () -> Unit) { val s = remember { Shutters(a.toDouble(), b.toDouble()) }; val m = remember { Sliders(stage.still, 1f) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val q = remember { LightLeft(a, b) }; val sounds = LocalSounds.current; androidx.compose.runtime.LaunchedEffect(Unit) { stage.asked() }
    val g = given
    Hall(if (g == null) "The opening is ${a + b} wide. How many squares of 'light' are there now, in all?" else if (g == q.answer) "Yes, 'c:$g'. The opening less four shutters says the same." else "$a rows of $a, and $b rows of $b: that is 'c:${q.light}' squares of light.", DUSK, light = true, pad = {
        if (g == null) Keys(typed, { typed = it }, root = false) { given = q.hear(it) ?: return@Keys; if (given == q.answer) sounds.good() else sounds.thud(); stage.answered(q, given!!, stage = 2, turned = 0.0, look = org.navgurukul.geometry.core.learn.Look.of(s.tilted)) } else { Sum("'a:${a * a}' + 'b:${b * b}' = 'c:${q.light}'", light = true); Sum(q.sum, light = true); Go("Slide them back", onClick = onDone) } }) {
        Skylight(s, m, stage.still, on = false, numbers = g != null, squares = true) } }

/** Why the tilted one is a square: the two sharp corners of a shutter fill up a square corner, and that is all they take from the straight edge. */
@Composable
private fun Sharp(stage: Stage, a: Double, b: Double, onDone: () -> Unit) { val s = remember { Shutters(a, b) }; val m = remember { Sliders(stage.still, 0f) }; val lift = remember { mutableStateListOf(0f, 0f) }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val still = stage.still
    fun take(i: Int) { if (lift[i] > 0f) return; sounds.pop(); scope.launch { lift[i] = 0.001f; if (!still) Animatable(0f).animateTo(1f, tween(620)) { lift[i] = max(0.001f, value) }; lift[i] = 1f } }
    val both = lift.all { it >= 1f }; val g = given; val o = P(s.a, 0.0); val left = P(0.0, 0.0); val right = P(s.w, 0.0); val up = P(0.0, s.b); val r2 = P(s.w, s.a); val x = angle(left, o, up); val y = angle(right, o, r2)
    val say = when { g != null -> (if (g == "90") "Yes: 'c:90°', and the same at every corner. " else "180 − 90 is 'c:90°', and the same at every corner. ") + "So the light is a true square."; both -> "These two fill 90° of the straight edge's 180°. How much is left for the 'light'?"; lift.any { it > 0f } -> "And the other sharp corner."; else -> "Three corners meet at one point of the edge. Tap the two 'sharp' ones." }
    Hall(say, DUSK, light = true, pad = { if (g != null) Go("Go on", onClick = onDone) else if (both) Keys(typed, { typed = it }, "°", root = false) { given = num(read(it)!!, 2); if (given == "90") sounds.good() else sounds.thud() } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = if (h > 420 * d) 96f else 84f; val set = rememberGeo()
        val plot = remember(w, h) { Plot(Rect(24 * d, 20 * d, w - 24 * d, h - (20 + low) * d), Span(P(0, 0), P(s.w, s.w))) }; val at = plot.at(o); val r = min(46 * d, plot.px(1.6)); val inset = Offset(w / 2 - 20 * d, h - 14 * d)
        fun spot(i: Int): Offset { val m0 = if (i == 0) 180 - x / 2 else y / 2; return at + Offset(Math.cos(Math.toRadians(m0)).toFloat(), -Math.sin(Math.toRadians(m0)).toFloat()) * (r * 0.8f) }
        Skylight(s, m, still, on = false, low = low, over = { _, u ->
            wedge(at, 180 - x.toFloat(), x.toFloat(), r, Hue.aRim, u, 0.35f); wedge(at, 0f, y.toFloat(), r, Hue.bRim, u, 0.35f); if (g != null) wedge(at, y.toFloat(), 180 - x.toFloat() - y.toFloat(), r * 0.8f, Hue.cRim, u, 1f)
            // The two copies slide down and stand side by side in one corner.
            for (i in 0..1) if (lift[i] > 0f) { val k = ease(lift[i]); val c = mix(at, inset, k); val from = if (i == 0) mix(180 - x.toFloat(), y.toFloat(), k) else 0f; wedge(c, from, if (i == 0) x.toFloat() else y.toFloat(), r * 1.15f, if (i == 0) Hue.aRim else Hue.bRim, u, 1f) }
            if (lift.all { it >= 1f }) label(set, "90°", inset + Offset(r * 1.6f, -r * 0.55f), u, Hue.deep) })
        for (i in 0..1) if (lift[i] <= 0f) Spot(if (i == 0) "Left sharp corner" else "Right sharp corner", spot(i), 52.dp) { take(i) } } }
/** A piece of a corner, [from] and [by] in degrees anticlockwise. */
private fun DrawScope.wedge(o: Offset, from: Float, by: Float, r: Float, color: Color, u: Float, solid: Float) { val box = Size(2 * r, 2 * r); drawArc(color.copy(alpha = 0.35f + 0.6f * solid * 0.9f), -from, -by, true, o - Offset(r, r), box); drawArc(Color.White, -from, -by, true, o - Offset(r, r), box, style = Stroke(1.8f * u, join = StrokeJoin.Round)) }

/** Depth 4: any a and b. The hinge moves along the edge; the shutters slide as before. */
@Composable
private fun Hinge(stage: Stage, onDone: () -> Unit) { var a by remember { mutableDoubleStateOf(2.0) }; val s = remember(a) { Shutters(a, 7 - a) }; val m = remember { Sliders(stage.still, 0f) }; val seen = remember { mutableStateListOf<Double>() }; var slides by remember { mutableIntStateOf(0) }; val slid = slides > 0; val sounds = LocalSounds.current; val scope = rememberCoroutineScope(); val after = m.t.all { it == 1f }; if (after && a !in seen) seen += a
    val ready = seen.size >= 2 && slides >= 2; var busy by remember { mutableStateOf(false) }
    fun all() { if (busy) return; busy = true; val order = if (after) listOf(2, 1, 0) else listOf(0, 1, 2); val to = if (after) 0f else 1f; slides++; scope.launch { for (i in order) { if (!stage.still) Animatable(m.t[i]).animateTo(to, tween(380)) { m.t[i] = value }; m.t[i] = to; sounds.pop() }; busy = false } }
    fun pull(v: Double) { val r = (v.coerceIn(1.0, 6.0) * 10).roundToInt() / 10.0; if (r != a) { a = r; sounds.note(240.0 + 30 * r, 40, 0.08f) } }
    val say = when { ready -> "The light never changed by sliding: 'c:c²' became 'a:a²' and 'b:b²'. Does that hold for 'every' a and b?"; after && seen.size >= 2 -> "Other shutters, other squares. Slide them 'back': is it one square again?"; after -> "'a:a²' and 'b:b²' are left. Now move the 'hinge': other shutters, other squares."; slid -> "Move the 'hinge', and slide again."; else -> "Shutters 'a:a' by 'b:b'. Slide them all. What becomes of the tilted square, 'c:c²'?" }
    Hall(say, DUSK, light = true, high = 138, pad = { Sum(if (after) "'a:a²' + 'b:b²' = 'a:${num(a * a)}' + 'b:${num((7 - a) * (7 - a))}' = ${num(a * a + (7 - a) * (7 - a))}" else "'c:c²' = 'c:${num(a * a + (7 - a) * (7 - a))}'", light = true); Reach { Hold("−", "Hinge left", !busy && a > 1.0) { pull(a - 0.5) }; Hold("+", "Hinge right", !busy && a < 6.0) { pull(a + 0.5) }; if (ready) Go("For every one?", onClick = onDone) else Pick(if (after) "Slide back" else "Slide them", enabled = !busy) { all() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { Plot(Rect(24 * d, 20 * d, w - 24 * d, h - 60 * d), Span(P(0, 0), P(7, 7))) }; val set = rememberGeo()
        Skylight(s, m, stage.still, on = false, low = 40f, over = { p, u -> val y = p.at(P(0.0, 0.0)).y + 24 * u
            if (!after) { label(set, "a", Offset(p.at(P(a / 2, 0.0)).x, y), u, Hue.a); label(set, "b", Offset(p.at(P(a + (7 - a) / 2, 0.0)).x, y), u, Hue.b); if (m.t.all { it == 0f }) label(set, "c²", p.at(centroid(s.tilted)), u, Hue.c) } else { label(set, "a²", p.at(centroid(s.small)), u, Hue.a); label(set, "b²", p.at(centroid(s.big)), u, Hue.b) }
            handle(Offset(p.at(P(a, 0.0)).x, y - 2 * u), Offset(1f, 0f), u) })
        Canvas(Modifier.fillMaxSize().testTag("hinge").stroke(busy, onDown = { p -> !busy && (p - Offset(plot.at(P(a, 0.0)).x, plot.at(P.O).y + 22 * d)).getDistance() < 48 * d }, onMove = { p, _ -> pull(plot.back(p).x) })) {} } }
