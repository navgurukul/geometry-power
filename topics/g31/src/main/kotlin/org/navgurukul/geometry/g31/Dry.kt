package org.navgurukul.geometry.g31

import androidx.compose.ui.geometry.Offset
import org.navgurukul.geometry.core.geo.gap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.inside
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.turn
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.hatch
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.round

// Way in 3. Water comes in from every wall at one pace, and the last dry spot is fair to them all.

internal object Wet { val water = Color(0xFF2E9FB0); val foam = Color(0xFFE4FBFC); val stone = Color(0xFFFFF3E2); val joint = Color(0xFFD9B796); val brick = Color(0xFFA6492E); val chalk = Color(0xFF7A2E8C); val string = Color(0xFF8A2F12) }
private class Traced(val ps: List<P>, val a: Offset, val b: Offset, val path: Path)
private val TRACED = ArrayDeque<Traced>()
/** The outline of [ps]. The last few are kept, so a yard whose water moves does not make its walls again for every picture. Only ever used while drawing, on one thread. */
internal fun trace(plot: Plot, ps: List<P>): Path { val a = plot.at(ps[0]); val b = plot.at(ps[1]); TRACED.firstOrNull { it.ps === ps && it.a == a && it.b == b }?.let { return it.path }
    val made = Path().apply { ps.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }; if (TRACED.size >= 6) TRACED.removeFirst(); TRACED.addLast(Traced(ps, a, b, made)); return made }

/** A walled yard. Water has come [wet] metres in from each of the [from] walls. */
internal fun DrawScope.yard(plot: Plot, ps: List<P>, wet: Double = 0.0, from: Collection<Int> = ps.indices.toList(), time: Float = 0f) { val out = trace(plot, ps); drawPath(out, Color(0x33000000), style = Stroke(20.dp.toPx(), join = StrokeJoin.Round)); drawPath(out, Wet.brick, style = Stroke(15.dp.toPx(), join = StrokeJoin.Miter)); drawPath(out, Color(0xFFC96C4B), style = Stroke(9.dp.toPx(), join = StrokeJoin.Miter)); drawPath(out, Wet.stone)
    val d = (ps[1] - ps[0]).dir; hatch(plot, ps, Wet.joint, 22.dp, d); hatch(plot, ps, Wet.joint, 22.dp, d + 90)
    if (wet > 0.0) { val n = ps.size; for (i in from) { val a = ps[i]; val b = ps[(i + 1) % n]; val inn = (b - a).left.unit; val (_, band) = cut(ps, a + inn * wet, b + inn * wet); if (band.size > 2) area(plot, band, Wet.water) }
        for (i in from) { val a = ps[i]; val b = ps[(i + 1) % n]; val inn = (b - a).left.unit; for (k in 1..3) { val w = wet - k * 0.9 + 0.25 * kotlin.math.sin(time + k); if (w > 0.15) clipped(ps, a + inn * w, b + inn * w, from, w)?.let { (p, q) -> side(plot, p, q, Wet.foam.copy(alpha = 0.30f), 1.5.dp) } }; clipped(ps, a + inn * wet, b + inn * wet, from, wet)?.let { (p, q) -> side(plot, p, q, Wet.foam, 3.dp) } } }
    for (i in ps.indices) plot.ink.line(plot.at(ps[i]), plot.at(ps[(i + 1) % ps.size]), 8.dp.toPx()) }
/** The front of one wall's water, where no other wall's water has come before it. */
private fun clipped(ps: List<P>, a: P, b: P, from: Collection<Int>, w: Double): Pair<P, P>? { var lo = -50.0; var hi = 50.0; val u = (b - a).unit; for (i in ps.indices) { val p = ps[i]; val q = ps[(i + 1) % ps.size]; val n = (q - p).left.unit; val need = (if (i in from) w else 0.0) - 1e-7; val at = (a - p) dot n; val by = u dot n; if (abs(by) < 1e-9) { if (at < need) return null } else { val t = (need - at) / by; if (by > 0) lo = maxOf(lo, t) else hi = minOf(hi, t) } }; return if (hi - lo > 0.02) a + u * lo to a + u * hi else null }
/** Strings from a place square-on to each wall. */
internal fun DrawScope.strings(plot: Plot, ps: List<P>, p: P, walls: Collection<Int> = ps.indices.toList(), k: Float = 1f) { for (i in walls) { val f = foot(p, ps[i], ps[(i + 1) % ps.size]); corner(plot, p, f, ps[(i + 1) % ps.size], Wet.string, fill = false, size = 9.dp); side(plot, p, f, Wet.string, 2.5.dp, upTo = k) } }

@Composable internal fun LastDry(stage: Stage) = when (stage.depth) { 1 -> PutKitten(stage); 2 -> TwoWaters(stage); else -> RoundTank(stage) }
/** Walls of 14, 13 and 15 m: 4 m from the last dry spot. */
internal class YardOf(stage: Stage, sides: Triple<Double, Double, Double> = Triple(13.0, 15.0, 14.0)) { val base = triangle(sides.first, sides.second, sides.third); val posed = posed(stage, base); val ps = base.map(posed.f); val last = inside(ps[0], ps[1], ps[2]); val span = spanOf(ps, 1.2) }

@Composable private fun PutKitten(stage: Stage) { val y = remember { YardOf(stage) }; val ps = y.ps; var step by remember { mutableIntStateOf(0) }; var cat by remember { mutableStateOf(along(ps[1], y.last.c, 0.42)) }; var bet by remember { mutableStateOf<P?>(null) }; var wet by remember { mutableDoubleStateOf(0.0) }; var held by remember { mutableStateOf(false) }; val pull = remember { Pull() }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val time by rememberFrames(on = !stage.still, awake = awake); val dry = bet?.let { depth(it, ps) } ?: 0.0; val hop = rememberRun(if (step == 2) 1 else null, stage.still, 900)
    fun flood(to: Double) { val was = wet; wet = to.coerceIn(0.0, 4.0); if (was <= dry && wet > dry) { sound.pop(); buzz() }; if (wet > 3.93) { wet = 4.0; step = 2; sound.good() } }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, "split-corner", stage.world, 0.25) }) { stage.done(Keepsake("Fair to two walls: the line that halves their corner. Fair to all three: where those lines cross, the incentre.", "4 m, 4 m, 4 m", "In a yard of 13, 14 and 15 m the last dry spot was 4 m from every wall.")) }; return }
    Place(Airs.yard, when (step) { 0 -> "Water comes from 'all three' walls. Move the kitten to the 'last' dry spot."; 1 -> if (wet > dry) "Wet paws after '${num(dry)} m'. Pull on to the 'last' dry spot." else "Now 'pull' the water in, from any wall."; else -> "The last dry spot, 4 m from 'every' wall, is the 'incentre'." },
        when (step) { 0 -> ""; 1 -> if (wet > 0.8) "Watch the 'corners' of the dry patch." else "Real water is less even. This water is perfect."; else -> if (dry > 3.8) "Your kitten never got wet before the end." else "The lines 'halve' the yard's corners." },
        pad = { when (step) { 0 -> Go("Let the water in", bet != null) { bet?.let { b -> evenly(stage, List(3) { gap(b, ps[it], ps[(it + 1) % 3]) }) }; step = 1 }; 1 -> Reach { Pick("Water back", enabled = wet > 0) { flood(wet - 1) }; Pick("1 m more") { flood(if (wet >= 3) 4.0 else wet + 1) }; Note("${num(wet)} m in") }; else -> Go("Now you") { step = 3 } } }) {
        Plane(y.span, "yard", "A yard with three walls and a kitten", step, pad = 14, awake = awake, onDown = { p -> if (step == 0) { if (pull.take(p, cat, 3.0)) held = true; true } else step == 1 }, onMove = { p, _ -> if (step == 0 && pull.on) { val q = p + pull.off; if (depth(q, ps) > 0.5) { cat = q; bet = q } } else if (step == 1) { val g = depth(p, ps); if (g > 0) flood(g) } },
            onUp = { p, tapped -> held = false; if (step == 0 && tapped && !pull.on && depth(p, ps) > 0.5) { cat = p; bet = p }; pull.on = false },
            tags = { if (step == 2) listOf(0, 1, 2).map { onSide("4 m", y.last.c, foot(y.last.c, ps[it], ps[(it + 1) % 3]), color = Wet.string) } else List(3) { onSide("${num(ps[it] far ps[(it + 1) % 3])} m", ps[it], ps[(it + 1) % 3], centroid(ps), Color(0xFF43241A)) } },
            spots = { plot -> if (step == 0) for ((n, q) in listOf("The middle of the yard" to centroid(ps), "Near a corner" to along(ps[0], y.last.c, 0.4))) QuietSpot(n, plot.at(q)) { cat = q; bet = q } }) { plot -> yard(plot, ps, wet, time = time)
            val inner = dry(ps, wet); if (step >= 1 && wet > 0.05) for (i in 0..2) side(plot, ps[i], inner[i], Wet.chalk, 3.dp, dash = step == 1); if (step == 2) { ring(plot, Circle(y.last.c, 4.0), Wet.chalk, 2.dp, dash = true); strings(plot, ps, y.last.c, k = hop.value) }
            val at = if (step == 2) along(cat, y.last.c, part(hop.value, 0f, 0.7f).toDouble()) else cat; kitten(plot.at(at), step == 1 && wet > dry, if (step == 2) 26f * kotlin.math.sin(part(hop.value, 0f, 0.7f) * Math.PI).toFloat() else if (held) 6f else 0f, if (held) 1f else if (step == 0 && bet == null && !stage.still) 0.4f + 0.4f * kotlin.math.sin(time * 3f) else 0f, time) } } }

/** Turn a chalk line until the waters of two walls meet along it; do it again at another corner; and the third is settled. */
@Composable private fun TwoWaters(stage: Stage) { val y = remember { YardOf(stage) }; val ps = y.ps; var step by remember { mutableIntStateOf(0) } // corner 0, corner 1, pull all the water, words
    val k = minOf(step, 1); val v = ps[k]; val a = ps[(k + 1) % 3]; val b = ps[(k + 2) % 3]; val whole = angle(a, v, b); var deg by remember(k) { mutableDoubleStateOf(whole * if (k == 0) 0.24 else 0.76) }; var tested by remember(k) { mutableIntStateOf(0) }; var moved by remember(k) { mutableStateOf(false) }; var ok by remember(k) { mutableStateOf(false) }; val run = rememberRun(if (tested > 0 && step < 2) k * 100 + tested else null, stage.still, 2200)
    var wet by remember { mutableDoubleStateOf(0.0) }; val sound = LocalSounds.current; val awake = rememberAwake(); val time by rememberFrames(on = !stage.still, awake = awake)
    val end = v + (spin(a, v, deg) - v).unit * 11.5; val done = tested > 0 && run.value >= 1f
    fun test() { val half = whole / 2; ok = stage.estimated(Sense.ANGLE, deg, half); if (ok) deg = half; tested++; moved = false }
    fun flood(to: Double) { wet = to.coerceIn(0.0, 4.0); if (wet > 3.93) { wet = 4.0; step = 3; sound.good() } }
    LaunchedEffect(done, ok) { if (done) if (ok) sound.good() else sound.thud() }
    if (step == 4) { Question(stage, remember { Make.of(stage.rng, "split-corner", stage.world, 0.35) }) { stage.done(Keepsake("The waters of two walls meet along the line that halves their corner. Two such lines fix the incentre.", "same gap to all three walls", "You chalked two halving lines, and the last dry spot was where they crossed.")) }; return }
    val across = meet(ps[0], y.last.c, ps[1], y.last.c)!!; val walls = if (k == 0) listOf(0, 2) else listOf(0, 1)
    Place(Airs.yard, when (step) { 0, 1 -> if (tested == 0 || moved) "Water comes from 'two' walls. Turn the chalk to where they will 'meet'." else if (!done) "Here it comes, one pace from both walls." else if (ok) "They meet all along your line. It 'halves' the corner." else "They met 'beside' your line. Turn it towards the foam."
        2 -> "Two lines, one crossing. Now 'pull' in the water from 'all three' walls."; else -> "Fair to walls 1 and 3, and to 1 and 2. So also to '2 and 3'." }, when (step) { 2 -> "Will the last dry spot be at the crossing?"; 3 -> "4 m from every wall: the 'incentre'."; else -> "" },
        pad = { when (step) { 0, 1 -> { Reach { Pick("↺", says = "Turn it anticlockwise", enabled = !ok) { deg = (deg + 4).coerceIn(4.0, whole - 4); moved = true }; Pick("↻", says = "Turn it clockwise", enabled = !ok) { deg = (deg - 4).coerceIn(4.0, whole - 4); moved = true } }; if (ok && done) Go(if (k == 0) "The next corner" else "All three walls") { step++ } else Go("Send the water", moved) { test() } }
            2 -> Reach { Pick("Water back", enabled = wet > 0) { flood(wet - 1) }; Pick("1 m more") { flood(if (wet >= 3) 4.0 else wet + 1) }; Note("${num(wet)} m in") }; else -> Go("Now you") { step = 4 } } }) {
        Plane(y.span, "yard", if (step < 2) "A yard with three walls. The chalk line is ${round(deg).toInt()}° from one and ${round(whole - deg).toInt()}° from the other." else "A yard with three walls, seen from above", step, pad = 14, awake = awake, onDown = { step < 3 && !(step < 2 && ok) }, onMove = { p, _ -> if (step < 2) { val g = turn(a, v, p); if ((p far v) > 1 && g < whole) { deg = g.coerceIn(4.0, whole - 4); moved = true } } else if (step == 2) { val g = depth(p, ps); if (g > 0) flood(g) } },
            onUp = { p, tapped -> if (tapped && step < 2) { val g = turn(a, v, p); if ((p far v) > 1 && g < whole) { deg = g.coerceIn(4.0, whole - 4); moved = true } } },
            tags = { if (step == 3) listOf(0, 1, 2).map { onSide("4 m", y.last.c, foot(y.last.c, ps[it], ps[(it + 1) % 3]), color = Wet.string) } else listOf(0, 1, 2).map { name("${it + 1}", mid(ps[it], ps[(it + 1) % 3]) + (ps[(it + 1) % 3] - ps[it]).left.unit * -0.9, Color(0xFF43241A), 17f, key = "w$it") } }) { plot ->
            val w = if (step < 2) (if (moved) 0.0 else run.value * 3.6) else wet; yard(plot, ps, w, if (step < 2) walls else listOf(0, 1, 2), time)
            if (step >= 1) side(plot, ps[0], if (step == 1) y.last.c + (y.last.c - ps[0]).unit * 2.5 else across, Wet.chalk, 3.5.dp); if (step >= 2) side(plot, ps[1], across, Wet.chalk, 3.5.dp); if (step == 3) { side(plot, ps[2], across, Wet.chalk, 3.5.dp); strings(plot, ps, across) }
            if (step < 2) { if (tested > 0 && !moved) { val h = halving(a, v, b); val far = w / kotlin.math.sin(whole / 2 * Math.PI / 180); side(plot, v, v + (h - v) * minOf(far, 11.5), Wet.foam, 5.dp) }; side(plot, v, end, Wet.chalk, 3.5.dp, dash = !ok); if (!ok) dot(plot, end, Wet.chalk, grip = true, ground = Color.White) } else { dot(plot, across, Wet.chalk, 6.dp); if (step == 3) kitten(plot.at(across), time = time) } } } }

/** The yard cut into three slices of one height, laid in a row: a single number settles how wide a tank can be. */
@Composable private fun RoundTank(stage: Stage) { val y = remember { YardOf(stage) }; val ps = y.ps; val c = y.last.c; var laid by remember { mutableStateOf(listOf<Int>()) }; var step by remember { mutableIntStateOf(0) }; var r by remember { mutableDoubleStateOf(2.0) }; var touched by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val awake = rememberAwake(); var said by remember { mutableStateOf("") }; val go = List(3) { i -> rememberRun(if (i in laid) 1 else null, stage.still, 800) }; val sides = List(3) { ps[it] far ps[(it + 1) % 3] }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, "widest-round", stage.world, 0.6) }) { stage.done(Keepsake("From the place fair to all walls, a yard is three slices of one height. So that height is twice the ground, shared by the way round.", "r = 2 × 84 ÷ 42 = 4", "The widest round tank in the 13, 14, 15 yard is 8 m across.")) }; return }
    // The row sits under the yard, drawn smaller; each slice keeps its shape.
    val box = remember { spanOf(ps, 1.2).let { s -> org.navgurukul.geometry.kit.geo.Span(P(s.lo.x, s.lo.y - 5.5), s.hi) } }; val small = remember { (box.w - 1.0) / 42 }; val row = remember { P(box.lo.x + 0.5, box.lo.y + 0.9) }
    fun slot(i: Int): List<P> { val x = laid.takeWhile { it != i }.sumOf { sides[it] }; val a = ps[i]; val b = ps[(i + 1) % 3]; val u = (b - a).unit; fun put(p: P) = row + P(x + ((p - a) dot u), (p - a) dot u.left) * small
        return listOf(put(a), put(b), put(c)) }
    Place(Airs.yard, when (step) { 0 -> if (laid.isEmpty()) "How 'wide' a round tank fits this yard? 'Tap' its three slices." else "Each slice is as high as the spot is from its wall. ${3 - laid.size} to go."; 1 -> if (said.isEmpty()) "All are 'r' high, in a row 42 m long. Which r fills 84 square metres?" else said; else -> "r is '4', so the tank is 8 m wide and touches 'all three' walls." },
        when (step) { 0 -> "The ground is 84 square metres."; 1 -> "The row is drawn smaller than the yard."; else -> "r = 2 × 84 ÷ 42." },
        pad = { if (step == 1) { Reach { Pick("−", says = "r smaller", enabled = r > 1) { r -= 0.5; said = ""; touched = true }; Note("r = ${num(r)} m"); Pick("+", says = "r bigger", enabled = r < 6) { r += 0.5; said = ""; touched = true } }; Reach { Note("half × 42 × ${num(r)} = ${num(21 * r)}", on = r == 4.0) }; Go("Build it", touched) { if (r == 4.0) { sound.good(); step = 2 } else { sound.thud(); said = if (r < 4) "${num(21 * r)} is less than 84. The tank does not 'reach' the walls." else "${num(21 * r)} is too much ground. The tank breaks 'through' the walls." } } } else if (step == 2) Go("Now you") { step = 3 } else Reach { Pick("Cut the next slice") { val n = (0..2).first { it !in laid }; laid = laid + n; sound.pop(); if (laid.size == 3) step = 1 } } }, high = 170) {
        Plane(box, "yard", "A yard cut into three slices", step, pad = 14, awake = awake, onDown = { step == 0 }, onUp = { p, tapped -> if (tapped) { val n = (0..2).firstOrNull { i -> i !in laid && org.navgurukul.geometry.core.geo.holds(listOf(ps[i], ps[(i + 1) % 3], c), p) }; if (n != null) { laid = laid + n; sound.pop(); if (laid.size == 3) step = 1 } } },
            tags = { val out = ArrayList<Tag>(); for (i in 0..2) { out += onSide(num(round(sides[i])), ps[i], ps[(i + 1) % 3], centroid(ps), Color(0xFF43241A), key = "s$i") }; if (step >= 1) for (i in laid) slot(i).let { s -> out += onSide(num(round(sides[i])), s[0], s[1], s[2], Color(0xFF43241A), 15f, key = "l$i") }; if (step == 2) out += onSide("4 m", c, foot(c, ps[0], ps[1]), color = Wet.string); out }) { plot -> yard(plot, ps)
            val inks = listOf(Color(0xFFE9A13B), Color(0xFF58A7B8), Color(0xFFB77BC7)); for (i in 0..2) { area(plot, listOf(ps[i], ps[(i + 1) % 3], c), inks[i].copy(alpha = if (i in laid) 0.20f else 0.45f)); side(plot, ps[i], c, Wet.chalk, 2.5.dp) }
            for (i in laid) { val t = part(go[i].value, 0f, 1f).toDouble(); val s = slot(i); val home = listOf(ps[i], ps[(i + 1) % 3], c); val now = List(3) { along(home[it], s[it], t) }; area(plot, now, inks[i].copy(alpha = 0.85f)); path(plot, now, Wet.chalk, 2.dp, closed = true); if (t >= 1.0) side(plot, s[2], foot(s[2], s[0], s[1]), Wet.string, 2.dp, dash = true) }
            if (step >= 1) ring(plot, Circle(c, r), if (r > 4) Color(0xFFC1272D) else Wet.water, 3.dp, Wet.water.copy(alpha = 0.42f)); dot(plot, c, Wet.chalk, 5.dp); if (step == 2) strings(plot, ps, c) } } }
