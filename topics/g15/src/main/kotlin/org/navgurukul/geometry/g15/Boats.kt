package org.navgurukul.geometry.g15

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// "Drive the other boat": the learner drives one boat, but it is the twin that has to come through the rocks.

private enum class Trip { WHICH, FIRST, SECOND, MEET, CROSS }
private val COMPASS = listOf("right" to P(1, 0), "up" to P(0, 1), "left" to P(-1, 0), "down" to P(0, -1))
private fun wayName(d: P) = COMPASS.minBy { it.second far d.unit }.first

@Composable internal fun DriveTwin(stage: Stage) { val t = Hue.sea; val rng = stage.rng; val deep = stage.depth.coerceAtMost(2); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val names = rememberNames()
    val half = remember { P(1, if (rng.nextBoolean()) 1 else -1) }; val steep = remember { listOf(P(1, 2), P(1, -2), P(2, 1), P(2, -1)).random(rng) }
    val first = remember { Harbour.make(half, if (deep == 1) 2 else 3, rng) }; val second = remember { Harbour.make(steep, if (deep == 1) 2 else 3, rng) }
    val trips = remember { if (deep == 1) listOf(Trip.FIRST, Trip.WHICH, Trip.SECOND, Trip.MEET, Trip.CROSS) else listOf(Trip.WHICH, Trip.FIRST, Trip.SECOND, Trip.MEET, Trip.CROSS) }
    var at by remember { mutableIntStateOf(0) }; val trip = trips[at]; val port = if (trip == Trip.SECOND) second else first; val g = port.glass; val rocks = trip == Trip.FIRST || trip == Trip.SECOND
    // The question: which way will the twin go when the boat goes this way?
    val ask = remember { COMPASS.random(rng) }; val start = remember { (-3..3).flatMap { x -> (-3..3).map { P(x, it) } }.filter { p -> val e = p + ask.second * 2.0; val o = first.glass.off(p); val f = first.glass.off(e); o * f > 0 && abs(o) > 1.5 && abs(f) > 1.5 && abs(e.x) <= 4 && abs(e.y) <= 4 }.random(rng) }; val twinWay = wayName(first.glass.twin(start + ask.second) - first.glass.twin(start))
    var boat by remember { mutableStateOf(if (deep == 1) first.start else start) }; var head by remember { mutableDoubleStateOf(if (deep == 1) (first.mine[1] - first.mine[0]).dir else ask.second.dir) }; var held by remember { mutableStateOf(false) }; var finger by remember { mutableStateOf<P?>(null) }; var bump by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; var there by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf<String?>(null) }; var slip by remember { mutableStateOf(P.O) }
    val glide = rememberEase(1.0, stage.still); var from by remember { mutableStateOf(boat) }; val now = mix(from, boat, glide.v); val twin = g.twin(now); val side0 = remember(at) { g.off(boat) }
    fun open(i: Int) { at = i; val p = trips[i]; val h = if (p == Trip.SECOND) second else first; there = false; bump = false; moved = false; pick = null; boat = when (p) { Trip.FIRST, Trip.SECOND -> h.start; Trip.WHICH -> start; Trip.MEET -> whole(first.glass.n * -3.4 + first.glass.run.unit * 2.0); else -> boat }; from = boat; glide.set(1.0); if (h.mine.size > 1 && p <= Trip.SECOND) head = if (p == Trip.WHICH) ask.second.dir else (h.mine[1] - h.mine[0]).dir; awake.stir(); stage.asked() }
    fun arrive() { val r = twin0(g, boat); when (trip) { Trip.FIRST, Trip.SECOND -> if (!there && port.home(r)) { there = true; buzz(); sounds.good() }; Trip.MEET -> if (!there && boat far r < 0.35) { boat = g.foot(boat); from = boat; there = true; buzz(); sounds.note(523.3) }; Trip.CROSS -> if (!there && g.off(boat) > 1.2) { there = true; sounds.good() } ; else -> {} } }
    fun drive(to: P, slide: Boolean) { if (there || trip == Trip.WHICH) return; val was = boat; val want = P(to.x.coerceIn(-Harbour.W + 0.4, Harbour.W - 0.4), to.y.coerceIn(-Harbour.H + 0.4, Harbour.H - 0.4)); var next = if (rocks) port.go(was, want) else want
        if (!rocks) { val q = g.twin(next); if (abs(q.x) > Harbour.W || abs(q.y) > Harbour.H) next = was; if (trip == Trip.MEET && g.off(next) * side0 < 0) next = g.foot(next) }
        val short = rocks && (next far want) > 0.5; if (short && !bump) sounds.thud(); bump = short; if (next far was > 0.02) { moved = true; head = (next - was).dir }; if (slide) { from = now; boat = next; glide.set(0.0); glide.go(1.0, 170) { arrive() } } else { boat = next; from = next; glide.set(1.0); arrive() } }
    fun choose(w: String) { pick = w; val d = COMPASS.first { it.first == w }.second; val q = FlipStick(g, listOf(start, start + ask.second * 2.0)); val a = q.truth[0]; val said = if (w == twinWay) q.answer else if (d.near(ask.second)) places(q.slid) else places(listOf(a, a + d * 2.0)); stage.answered(q, said, w == twinWay, guess = 0.25, look = Look.of(listOf(first.glass.at, first.glass.to), closed = false), stage = deep, turned = 45.0)
        from = start; boat = start + ask.second * 2.0; glide.set(0.0); glide.go(1.0, 1100) { there = true; if (w == twinWay) sounds.good() else sounds.pop() } }
    val right = wayName(first.glass.twin(P(1, 0)) - first.glass.twin(P.O))
    val (task, under) = when (trip) {
        Trip.FIRST -> if (there) "The 'twin' is in the harbour, and you never touched it." to "" else (if (deep == 1) "Bring the blue boat to the flag. It is the 'twin' of yours." else "Steer the 'twin' through the rocks, to the flag.") to (if (bump) "Rocks! Which way did the 'twin' go?" else "You can drive only the red boat.")
        Trip.WHICH -> if (pick == null) "Your boat will go '${ask.first}'. Which way will its twin go?" to "" else if (!there) "Your boat goes '${ask.first}'…" to "" else (if (pick == twinWay) "Yes: you go ${ask.first}, the twin goes '$twinWay'." else "You go ${ask.first}, and the twin goes '$twinWay', not ${pick}.") to "This line swaps 'sideways' and 'up-down'."
        Trip.SECOND -> if (there) "Same water, new line, new steering." to "The twin goes just 'as far' as you do." else "The line leans another way now. Steer the 'twin' to the flag." to (if (bump) "Rocks! Which way did the 'twin' go?" else "")
        Trip.MEET -> if (there) "They meet only 'on the line'." to "A place 'on the mirror' is its own twin." else "The rocks are gone. Bring the two boats 'together'." to ""
        Trip.CROSS -> if (there) "You crossed one way, your twin the 'other' way." to "Both sides swap: nobody stays behind." else "Now drive on, 'across' the line." to ""
    }
    Place(t, task, under, pad = { if (trip == Trip.WHICH && pick == null) Line { for ((i, w) in listOf("left", "up", "down", "right").withIndex()) Card(t, w) { choose(w) } }
        else if (trip == Trip.WHICH || there) Go(t, if (trip == Trip.CROSS) "Keep this" else "Next", there) { if (trip == Trip.CROSS) stage.done(Keepsake("Your twin goes 'as far' as you do, but flipped. You meet only 'on the mirror'.", "A on the mirror: A′ = A", "Across this line, right became $right.")) else open(at + 1) }
        else Nudges(t, "Boat") { d -> if (!glide.busy) drive(boat + d, true) else if (glide.v > 0.4) { from = now; drive(boat + d, true) } } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-Harbour.W, -Harbour.H), P(Harbour.W, Harbour.H)), s, 2 * d) }; val art = remember(port, rocks, s, d) { SeaArt(g, if (rocks) port else null, plot, s, d) }; val waves = rememberFrames(on = !stage.still, awake = awake)
        val hands = Modifier.strokes(at to there, onDown = { o -> val p = plot.back(o); held = !there && trip != Trip.WHICH && (plot.at(boat) - o).getDistance() < 46 * d; if (held) { slip = boat - p; finger = boat }; held }, onMove = { o, _ -> val p = plot.back(o) + slip; finger = p; drive(p, false) }, onUp = { _, _ -> held = false; finger = null; bump = false }).wakes(awake)
        Scene("A harbour from above, cut by a line of buoys, with a boat on each side", Seen(trip.name + if (there) "!" else "", plot::at, port, boat), hands) { plot.ink.clear(); art.draw(this, waves.value)
            if (rocks) { val f = plot.at(port.goal); ghostRing(f, 24 * d, Color(0xFF0A3340)); art.flag(this, f) }
            val k = plot.scale * 1.75f; val a = head
            if (trip == Trip.WHICH) { val e = plot.at(start + ask.second * 2.0); ghostRing(e, 13 * d, Hue.warmDeep); if (glide.v < 1 || pick == null) arrow(plot, start + ask.second * 0.95, start + ask.second * 1.75, Hue.warmDeep) }
            if (held) finger?.let { if (it far boat > 0.5) { side(plot, boat, it, Hue.missDeep, 2.dp, dash = true) } }
            if (!rocks && trip != Trip.WHICH || trip == Trip.WHICH && there) thread(plot, g, now, twin, t, square = now far twin > 1.2)
            put(Things.boat, plot, Pose(twin, a).let { Pose(twin, 2 * g.run.dir - a, true) }, k, Hue.twinDeep.copy(alpha = 1f), 0.92f); if (bump) halo(plot.at(twin), 26 * d, Hue.missDeep, 1f)
            if (!moved && !there && trip != Trip.WHICH) halo(plot.at(now), 26 * d, Color.White, breath.value); put(Things.boat, plot, Pose(now, a), k)
            if (trip == Trip.WHICH && there) for (p in listOf(now, twin)) plot.ink.dot(plot.at(p), k * 0.5f)
            if (trip == Trip.WHICH && there) names(plot, names, near("you", now, 90.0, Hue.warmDeep), near("twin", twin, 90.0, Hue.twinDeep), paper = Color(0xFFBFE6E4)) } } }
private fun twin0(g: Glass, p: P) = g.twin(p)

/** Water, reef and buoys, made once for each harbour. */
internal class SeaArt(glass: Glass, h: Harbour?, plot: Plot, s: Size, private val d: Float) { private val rocks = h != null; private val side = if (h != null && glass.off(h.goal) > 0) 1 else -1; private val far = plot.steps(s.maxDimension); private val land = half(plot, glass, side, far); private val chips = Chips(plot, s, d, listOf(Color(0xFF7C8F84), Color(0xFF546A63), Color(0xFF9FB0A0)), 9, 130)
    private val way = Path().apply { h?.channel.orEmpty().map(plot::at).forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }; private val wide = plot.px(Harbour.HALF) * 2; private fun pen(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round); private val foam = pen(wide + 7 * d); private val water = pen(wide)
    private val buoys = glass.along(P.O).let { c -> (-12..12).map { plot.at(glass.on(c + it * 0.9)) } }; private val line = plot.at(glass.on(-far)) to plot.at(glass.on(far))
    private val ripples = Random(4).let { r -> List(16) { Offset(r.nextFloat() * s.width, r.nextFloat() * s.height) } }; private val thin = Stroke(1.6f * d, cap = StrokeCap.Round); private val box = Size(20 * d, 8 * d)
    private val cloth = Path().apply { moveTo(0f, -20 * d); lineTo(18 * d, -13 * d); lineTo(0f, -6 * d); close() }
    fun flag(s: DrawScope, at: Offset) = s.translate(at.x, at.y) { drawLine(Color(0xFF3B2A1A), Offset(0f, 10 * d), Offset(0f, -20 * d), 3 * d, StrokeCap.Round); drawPath(cloth, Color(0xFFF2A32C)) }
    fun draw(s: DrawScope, time: Float) = with(s) { for ((i, o) in ripples.withIndex()) drawArc(Color(0x59FFFFFF), 200f, 140f, false, o + Offset(4 * d * sin(time * 0.8f + i), 0f), box, style = thin)
        if (rocks) { drawPath(land, Color(0xFF657D75)); clipPath(land) { chips.draw(this); for (y in listOf(1.5f * d, size.height - 1.5f * d)) drawLine(Color(0xFFF3FBF8), Offset(0f, y), Offset(size.width, y), 3 * d) }; drawPath(way, Color(0xFFF3FBF8), style = foam); drawPath(way, Color(0xFFBDE8E5), style = water) }
        drawLine(Color(0xFF6B4B2A), line.first, line.second, 2 * d); for ((i, o) in buoys.withIndex()) { drawCircle(Color(0x330A3340), 7 * d, o + Offset(0f, 2 * d)); drawCircle(if (i % 2 == 0) Color(0xFFD63A2A) else Color.White, 6 * d, o); drawCircle(Color(0x660A3340), 6 * d, o, style = Stroke(1 * d)) } } }

