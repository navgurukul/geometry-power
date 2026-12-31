package org.navgurukul.geometry.g31

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs

// Way in 2, in the dark. Your finger is an ear. Sound here goes at half its real speed, and one step is one metre: 5 m of difference is 29 thousandths of a second.

/** Metres a second, half of what sound does in warm air. The rings of light go exactly as fast as the sound, so eye and ear are told the same thing. */
private const val SPEED = 172.0
private const val EVERY = 2f
private const val H = 150.0

/** A beat, [t] seconds after the drums were struck: a ring from each drum, and what the ear hears. */
private fun DrawScope.rings(plot: Plot, drums: List<P>, t: Float, ear: P) = drums.forEachIndexed { i, d -> val r = (t * SPEED).coerceAtLeast(0.0); val k = (1 - r / 300).coerceIn(0.0, 1.0).toFloat(); val here = d far ear; val past = r > here
    drawCircle(COATS[i].copy(alpha = k * if (past) 0.30f else 0.95f), plot.px(r), plot.at(d), style = Stroke((if (i == 0) 5 else 3).dp.toPx())); if (i == 1 && !past) drawCircle(COATS[i].copy(alpha = k * 0.7f), plot.px((r - 7).coerceAtLeast(0.0)), plot.at(d), style = Stroke(1.5.dp.toPx())) }

/** The lights coming on, over the whole place. */
private fun DrawScope.dawn(k: Float) { if (k > 0f) drawRect(Color(0xFFFFB454).copy(alpha = 0.11f * k)) }
@Composable internal fun OneBeat(stage: Stage) = if (stage.depth <= 1) FiveLamps(stage) else ThreeDrums(stage)

@Composable private fun FiveLamps(stage: Stage) { val posed = remember { posed(stage, listOf(P(-80, 0), P(80, 0)), closed = false) }; val a = remember { posed.f(P(-80, 0)) }; val d = remember { posed.f(P(80, 0)) }; val drums = remember { listOf(a, d) }; val u = remember { (d - a).left.unit }
    var ear by remember { mutableStateOf(posed.f(P(-34, 40)).within(120.0)) }; var lamps by remember { mutableStateOf(listOf<P>()) }; var held by remember { mutableStateOf(false) }; var clock by remember { mutableFloatStateOf(0f) }; val heard = remember { FloatArray(2) }; var lights by remember { mutableStateOf(false) }; var lost by remember { mutableStateOf(false) }; var last by remember { mutableStateOf(false) }
    val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val pull = remember { Pull() }; val up = rememberRun(if (lights) 1 else null, stage.still, 1500); val struck = remember { booleanArrayOf(false) }
    val gap = (ear far a) - (ear far d); val even = abs(gap) < 0.3
    val time by rememberFrames(on = !stage.still && !lights, awake = awake) { dt -> clock += dt; if (clock >= EVERY) { clock -= EVERY; struck[0] = false }; val near = minOf(ear far a, ear far d) / SPEED; for (i in 0..1) { heard[i] = (heard[i] - dt * 2.6f).coerceAtLeast(0f); val at = (ear far drums[i]) / SPEED; if (clock >= at && clock - dt < at) heard[i] = 1f }; if (!struck[0] && clock >= near) { struck[0] = true; sound.strikes(((ear far d) - (ear far a)) / SPEED * 1000) } }
    fun ride(p: P) { val q = p.within(H - 8); val s = settle(q, a, d); ear = if (abs((q far a) - (q far d)) < 6) s else q; if (stage.still) sound.strikes(((ear far d) - (ear far a)) / SPEED * 1000) }
    fun place() { if (!even || lamps.any { it far ear < 24 }) return; lamps = lamps + ear; lost = false; sound.good(); buzz() }
    if (last) { Question(stage, remember { Make.of(stage.rng, "tick-all", stage.world, 0.3) }) { stage.done(Keepsake("Two sounds arrive as one beat only at places equally far from both. Those places stand in one straight row.", "PA = PD", "You found ${lamps.size} such places in the dark, before the lights came on.")) }; return }
    val sides = lamps.map { (it - mid(a, d)) dot u }; val oneSide = lamps.size >= 3 && (sides.all { it > -10 } || sides.all { it < 10 }); val taken = lamps.any { it far ear < 24 }
    Place(Airs.night, high = 172, back = { dawn(up.value) }, say = if (lights) "Lights on! Five places, and they stand in one 'straight row'." else if (even && !taken) "'One' beat! Leave a lamp here." else if (lamps.isEmpty()) "Two drums, struck together. Move until their beats reach you as 'one'." else "${lamps.size} of 5. Now find 'another' place with one beat.",
        under = if (lights) "Each is equally far from both drums." else if (even) "" else if (lost) "Move towards the '${if (gap < 0) "blue" else "orange"}' drum." else if (oneSide) "And over on the 'other' side?" else "The 'nearer' drum reaches you first.",
        pad = { if (lights) Go("Now you") { last = true } else { Reach { Note(if (even) "one beat" else "${if (gap < 0) "orange" else "blue"} first", if (even) -1 else if (gap < 0) ASHA else DEV, on = even); if (!even) Note("then ${if (gap < 0) "blue" else "orange"}", if (gap < 0) DEV else ASHA) }; Reach { Nudge("You") { v -> val q = ear + v * 12.0; val s = settle(q, a, d); ear = (if (abs((q far a) - (q far d)) < 6 && !(even && abs(v dot u) < 0.5)) s else q).within(H - 8); if (stage.still) sound.strikes(((ear far d) - (ear far a)) / SPEED * 1000) }; Go("Leave a lamp", even && !taken) { place(); if (lamps.size >= 5) lights = true } } } }) {
        Plane(Span(P(-H, -H), P(H, H)), "dark", "Two drums in the dark. You are the ear between them.", lights, awake = awake, onDown = { p -> if (pull.take(p, ear, 34.0)) held = true; !lights }, onMove = { p, _ -> if (pull.on) ride(pull.to(p)) }, onUp = { p, tapped -> held = false; if (tapped && !pull.on) ride(p) else if (pull.on && !tapped) lost = pull.lost(stage, 2 * H); pull.on = false },
            tags = { if (lights) emptyList() else listOf(near("you", ear, -90.0, Airs.night.ink, 15f)) }, spots = { plot -> if (!lights) for ((n, k) in listOf("Between the drums" to 0.0, "Further out" to 55.0, "Far out" to 105.0, "Out on the other side" to -55.0, "Far out on the other side" to -105.0)) QuietSpot(n, plot.at(mid(a, d) + u * k)) { ride(mid(a, d) + u * k) } }) { plot -> val k = up.value
            if (k > 0f) { val m = plot.at(mid(a, d)); val e = plot.at(mid(a, d) + u * (H * 1.6 * k)) - m; drawLine(GOLD.copy(alpha = 0.55f), m - e, m + e, 10.dp.toPx()); drawLine(CREAM, m - e, m + e, 2.5.dp.toPx()); drawLine(CREAM.copy(alpha = 0.6f * k), plot.at(a), plot.at(d), 1.5.dp.toPx()) }
            if (!lights) { time; if (stage.still) rings(plot, drums, (minOf(ear far a, ear far d) / SPEED).toFloat(), ear) else rings(plot, drums, clock, ear) }
            drums.forEachIndexed { i, p -> drum(plot.at(p), i, if (lights || stage.still) 0f else (1 - clock * 4).coerceIn(0f, 1f)) }; for (l in lamps) lamp(plot.at(l), 1f, 1f + 0.35f * k)
            if (!lights) plot.ink.dot(plot.at(ear), 23.dp.toPx()); if (!lights) listener(plot.at(ear), if (stage.still) (if (gap <= 0.3) 1f else 0f) else heard[0], if (stage.still) (if (gap >= -0.3) 1f else 0f) else heard[1], facing(P.O, u), if (held) 1f else 0f) } } }

@Composable private fun ThreeDrums(stage: Stage) { val posed = remember { posed(stage, listOf(P(-70, -40), P(80, -20), P(10, 95))) }; val drums = remember { listOf(P(-75, -45), P(80, -25), P(0, 95)).map(posed.f).let { ps -> ps } }; val goal = remember { spot(drums[0], drums[1], drums[2])!! }
    val names = listOf("orange", "blue", "pink"); val pairs = listOf(0 to 1, 1 to 2, 0 to 2)
    var ear by remember { mutableStateOf(List(12) { (goal + P.polar(74.0, it * 30.0)).within(118.0) }.filter { p -> drums.all { (it far p) > 52 } }.random(stage.rng)) }; var lamps by remember { mutableStateOf(listOf<Pair<P, Int>>()) }; var held by remember { mutableStateOf(false) }; var clock by remember { mutableFloatStateOf(0f) }; val heard = remember { FloatArray(3) }; var found by remember { mutableStateOf(false) }; var last by remember { mutableStateOf(false) }
    val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val pull = remember { Pull() }; val up = rememberRun(if (found) 1 else null, stage.still, 1500); val struck = remember { BooleanArray(3) }
    val far = drums.map { ear far it }; val same = pairs.indexOfFirst { (i, j) -> abs(far[i] - far[j]) < 0.3 }; val all = ear.near(goal, 0.3); var seen by remember { mutableIntStateOf(0) }
    val time by rememberFrames(on = !stage.still && !found, awake = awake) { dt -> clock += dt; if (clock >= EVERY) { clock -= EVERY; struck.fill(false) }; for (i in 0..2) { heard[i] = (heard[i] - dt * 2.6f).coerceAtLeast(0f); val at = (ear far drums[i]) / SPEED; if (!struck[i] && clock >= at) { struck[i] = true; heard[i] = 1f; if (i == 0) sound.strikes(0.0) else sound.note(if (i == 1) 230.0 else 300.0, 160, 0.3f) } } }
    fun ride(p: P) { val q = p.within(H - 8); if ((q far goal) < 9) { ear = goal; return }; val near = pairs.map { (i, j) -> settle(q, drums[i], drums[j]) }; val k = near.indices.minBy { near[it] far q }; ear = if ((near[k] far q) < 5) near[k] else q
        if ((near[k] far q) < 5 && lamps.none { it.first far ear < 18 }) { lamps = lamps + (ear to k); buzz(); sound.pop(); seen = seen or (1 shl k) } }
    if (last) { Question(stage, remember { Make.of(stage.rng, "three-fair", stage.world, 0.5) }) { stage.done(Keepsake("Each pair of drums has its own line of one-beat places. All three lines cross at one place.", "PA = PD = PM", "You found the one place in the dark where three drums sound like one.")) }; return }
    Place(Airs.night, high = 172, back = { dawn(up.value) }, say = if (found) "The three rows cross at 'one' place. Two rows already fix it." else if (all) "'One' beat from all three! This is the only such place." else if (same >= 0) "${names[pairs[same].first].replaceFirstChar { it.uppercase() }} and ${names[pairs[same].second]} are one here. Now 'slide', and keep them so." else "Three drums, struck together. Find where they sound like 'one'.",
        under = if (found) "Each row is the fair line of 'two' drums." else if (all) "" else if (lamps.isEmpty()) "Get 'two' of them together first." else "A lamp marks where two are together.",
        pad = { if (found) Go("Now you") { last = true } else { Reach { far.indices.sortedBy { far[it] }.forEach { i -> Note(if (all) "together" else listOf("first", "second", "third")[far.count { it < far[i] - 0.3 }], i, on = far.count { abs(it - far[i]) < 0.3 } > 1) } }; Reach { Nudge("You") { v -> ear = (ear + v * 12.0).within(H - 8); ride(ear) } }; Go("Here", all) { found = true; sound.good() } } }) {
        Plane(Span(P(-H, -H), P(H, H)), "dark", "Three drums in the dark", found, awake = awake, onDown = { p -> if (pull.take(p, ear, 34.0)) held = true; !found }, onMove = { p, _ -> if (pull.on) ride(p + pull.off) }, onUp = { p, tapped -> held = false; if (tapped && !pull.on) ride(p); pull.on = false },
            tags = { if (found) emptyList() else listOf(near("you", ear, -90.0, Airs.night.ink, 15f)) }, spots = { plot -> if (!found) { if (Integer.bitCount(seen) > 1) QuietSpot("Where two rows of lamps would cross", plot.at(goal)) { ride(goal) }; for ((i, j) in pairs) QuietSpot("Between ${names[i]} and ${names[j]}", plot.at(mid(drums[i], drums[j]))) { ride(mid(drums[i], drums[j])) } } }) { plot -> val k = up.value
            if (k > 0f) { for ((n, e) in pairs.withIndex()) { val m = mid(drums[e.first], drums[e.second]); val v = (drums[e.second] - drums[e.first]).left.unit * (H * 2.2 * k); drawLine(if (n < 2) CREAM else CREAM.copy(alpha = 0.6f), plot.at(m - v), plot.at(m + v), (if (n < 2) 3 else 2).dp.toPx()) } }
            if (!found) { time; if (stage.still) rings(plot, drums, (far.min() / SPEED).toFloat(), ear) else rings(plot, drums, clock, ear) }
            drums.forEachIndexed { i, p -> drum(plot.at(p), i, if (found || stage.still) 0f else (1 - clock * 4).coerceIn(0f, 1f)) }
            for ((l, n) in lamps) { lamp(plot.at(l), 0.8f, 0.7f); val c = plot.at(l); drawCircle(COATS[pairs[n].first], 2.6.dp.toPx(), c + Offset(-9.dp.toPx(), 0f)); drawCircle(COATS[pairs[n].second], 2.6.dp.toPx(), c + Offset(9.dp.toPx(), 0f)) }
            if (found) lamp(plot.at(goal), 1f, 1.9f) else { val c = plot.at(ear); plot.ink.dot(c, 23.dp.toPx()); listener(c, 0f, 0f, 0f, if (held) 1f else 0f); val low = far.min(); for (i in 0..2) { val g = if (stage.still) (if (far[i] - low < 0.3) 1f else 0f) else heard[i]; val w = (drums[i] - ear).unit; val o = c + Offset(w.x.toFloat(), -w.y.toFloat()) * 20.dp.toPx(); drawCircle(COATS[i].copy(alpha = 0.25f + 0.75f * g), (4 + 3 * g).dp.toPx(), o) } } } } }
