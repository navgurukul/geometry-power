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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

/** What breaks one wrong idea, and then a question on which that idea slips. */
@Composable
internal fun Repairing(stage: Stage, bug: String) { var asked by remember { mutableStateOf(false) }; val next = { asked = true }
    if (asked) { val q = remember { Make.check(bug, stage.rng, stage.world) }; AskView(stage, q) { stage.done(if (bug == Bug.TALLER || bug == Bug.ANY) Keep.middles() else Keep.fits()) }; return }
    when (bug) { Bug.LEANS -> CardCorner(stage, next); Bug.NEXT -> NextDoor(stage, next); Bug.HALVED -> StretchSide(stage, next); Bug.THREADS -> TwoThreads(stage, next); Bug.TWO -> OneMoment(stage, next); Bug.ONE -> SpinThree(stage, next); Bug.TALLER -> WalkBack(stage, next); else -> SlideEnd(stage, next) } }

/** leans-together: a square card stands in the corner; the arm leaves it, the base never does. */
@Composable
private fun CardCorner(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(0.0, 0.0, 50.0, stage.still) }; val x = Math.round(swing.lean).toInt(); var far by remember { mutableIntStateOf(0) }; LaunchedEffect(x) { far = maxOf(far, x) }; val done = far >= 20
    val say = when { done && x < 3 -> "Straight up, the card fits again. Lean it once more."; done -> "The base stayed, and the arm left by $x°. So this corner lost '$x°'."; far > 0 -> "A gap opens between the card and the arm. Push a little more."; else -> "A 'square card' fits this corner. Push the tray: does it still fit?" }
    Floor(say, Hue.wall, pad = { if (done) Go("Go on", onClick = next) else Pick("Swing it 5°") { swing.by(5.0) } }) {
        TrunkScene(rig, swing, null, stage.still, "A square card stands in the left corner. The arm leans $x degrees away from it.", whole = 1.0) { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val k = plot.scale; val s = 5.2f * k; val card = listOf(a, a + Offset(s, 0f), a + Offset(s, -1.5f * k), a + Offset(1.5f * k, -1.5f * k), a + Offset(1.5f * k, -s), a + Offset(0f, -s)); drawPath(pathOf(card), Color(0xFFFFF3C4)); drawPath(pathOf(card), Hue.brassDark, style = Stroke(1.8f * u, join = StrokeJoin.Round)); stamp(set, "90°", a + Offset(0.95f * k, -0.9f * k) + Offset(1.6f * k, 0f), u, Hue.brassDark, 13f)
            if (x > 0) { wedge(a, 90.0 - x, x.toDouble(), 7f * k, Hue.marigold, u, 0.6f); stamp(set, "$x°", a + ray(90 - x / 2.0) * (8.2f * k), u, size = 14f) }; bar(a, b, 0.86f * k); pin(a, 0.4f * k); if (done) { stamp(set, "${90 - x}°", a + ray((90 - x) / 2.0) * (4.2f * k), u, Hue.one); wedge(d, 90.0 - x, 90.0 + x, 2.2f * k, Hue.two, u, 0.5f); pin(d, 0.4f * k); stamp(set, "${90 + x}°", d + ray(90 - x + (90 + x) / 2.0) * (3.5f * k), u, Hue.two) } }
        if (done) Signs("90° − $x° = ${90 - x}°", "90° + $x° = ${90 + x}°") } }

/** neighbour-same: the far corner slides along the base and always fits exactly beside the near one, so together they are a straight line. */
@Composable
private fun NextDoor(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(18.0, -45.0, 45.0, stage.still) }; var slid by remember { mutableStateOf(false) }; val run by rememberRun(slid, stage.still, 1000); var least by remember { mutableDoubleStateOf(18.0) }; var most by remember { mutableDoubleStateOf(18.0) }; val x = Math.round(swing.lean).toInt(); LaunchedEffect(x, slid) { if (slid) { least = minOf(least, x.toDouble()); most = maxOf(most, x.toDouble()) } }; val done = slid && most - least >= 25
    val say = when { done -> "What one gains, the next one 'loses'. Together: always '180°'."; slid && run >= 1f -> "With no gap: a straight line! Push the tray. Does it 'still' fit?"; slid -> "Sliding along the base…"; else -> "A and D are next-door 'neighbours'. Slide corner D along to A." }
    Floor(say, Hue.wall, pad = { if (done) Go("Go on", onClick = next) else if (slid) Pick("Swing it 15°") { swing.to(if (swing.lean < 0) 30.0 else swing.lean - 15) } else Pick("Slide D to A") { slid = true } }) {
        TrunkScene(rig, swing, null, stage.still, "Corner A is ${90 - x} degrees and corner D is ${90 + x} degrees.", whole = 1.0, active = slid) { plot, pins, u, set -> val (a, _, _, d) = pins.all.map(plot::at); val k = plot.scale; val r = 3.0f * k; val f = 90 - swing.lean; val at = mix(d, a, ease(run)); drawLine(Hue.brassDark.copy(alpha = 0.5f * run), a, a - Offset(4.4f * k, 0f), 0.4f * k, StrokeCap.Round); wedge(a, 0.0, f, r, Hue.one, u, 0.7f); wedge(d, f, 180 - f, r, Hue.two, u, if (slid) 0.18f else 0.6f); if (slid) wedge(at, f, 180 - f, r, Hue.two, u, 0.7f); pin(a, 0.4f * k); pin(d, 0.4f * k)
            stamp(set, "${90 - x}°", a + ray(f / 2) * (4.3f * k), u, Hue.one); /* While it slides past the other corner, its size would lie on top of the other one. */ stamp(set, "${90 + x}°", at + ray(f + (180 - f) / 2) * (4.2f * k), u, Hue.two, alpha = if (run > 0.02f) part(run, 0.9f, 1f) else 1f); stamp(set, "A", a + Offset(0f, 1.6f * k), u, size = 13f); stamp(set, "D", d + Offset(0f, 1.6f * k), u, size = 13f) }
        if (done) Signs("${90 - x}° + ${90 + x}° = 180°")
        val u = LocalDensity.current.density; val plot = remember(constraints.maxWidth, constraints.maxHeight) { rigPlot(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), u) }; if (!slid) { val d = plot.at(P(12, 0)) + ray(120.0) * (2.4f * plot.scale); QuietSpot("Corner D", d) { slid = true }
            // Any pull to the left on corner D sends it along the base.
            Canvas(Modifier.fillMaxSize().finger(onDown = { near(it, d, 52 * u) }, onMove = { p, _ -> if (d.x - p.x > 18 * u) slid = true }, onUp = { _, tapped -> if (tapped) slid = true })) {} } } }

/** corner-halved: with equal sides the diagonal halves the corner; stretch one side, and it leans that way. */
@Composable
private fun StretchSide(stage: Stage, next: () -> Unit) { var ab by remember { mutableDoubleStateOf(5.0) }; var seen by remember { mutableStateOf(false) }; val ps = para(ab, 5.0, 60.0); val p = Math.round(angle(ps[1], ps[0], ps[2])).toInt(); val r = 60 - p; LaunchedEffect(ab) { if (ab >= 7.5) seen = true }; val back = seen && abs(ab - 5) < 0.13; val buzz = org.navgurukul.geometry.kit.rememberBuzz(); fun go(x: Double) { val n = (Math.round(x * 4) / 4.0).coerceIn(3.5, 10.0); if (n != ab) buzz(); ab = n }
    /** A step by button stops at 5, so that nobody steps over the place that is looked for. */ fun step(by: Double) { val to = ab + by; go(if ((ab - 5) * (to - 5) < -1e-9) 5.0 else to) }
    val say = when { back -> "Half and half again, but 'only' because both sides are 5."; seen -> "It leans to the 'long' side. Can you make it halve the corner again?"; abs(ab - 5) > 0.1 -> "Now the diagonal leans. Pull B 'further out'."; else -> "Sides 5 and 5: the diagonal cuts the corner in 'half'. Pull 'B' out." }
    Floor(say, Hue.wall, pad = { Bar { Slip("$p° + $r° = 60°") }; if (back) Go("Go on", onClick = next) else Bar { Pick("Shorter") { step(-1.0) }; Pick("Longer") { step(1.0) } } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(P.O, P(12.6, 0.0), P(12.6, 4.4), P(0.0, 4.4)), 38 * u, 40 * u) }; val set = rememberGeo(); var held by remember { mutableStateOf(false) }; var grab by remember { mutableStateOf(0f) }
        Backdrop(w, h) { sheet(u) }
        Canvas(Modifier.fillMaxSize().testTag("stretch").semantics { contentDescription = "Parallelogram with sides ${tidy(ab)} and 5. Its diagonal cuts the corner of 60 degrees into $p and $r degrees." }.finger(onDown = { held = near(it, plot.at(ps[1]), 48 * u) || near(it, plot.at(ps[2]), 48 * u); grab = plot.px(ab) - it.x; held }, onMove = { at, _ -> go(plot.steps(at.x + grab)) }, onUp = { _, _ -> held = false })) { val o = ps.map(plot::at); val v = o[0]
            board(o, u); dashed(v, v + ray(30.0) * plot.px(8.6), u, Hue.bad.copy(alpha = 0.8f), 2.6f); thread(v, o[2], u, Hue.pale, 4f); val near = 60 * u; wedge(v, 0.0, p.toDouble(), near, Hue.one, u); wedge(v, p.toDouble(), r.toDouble(), near, Hue.two, u); pin(v, 4.5f * u); stamp(set, "$p°", v + ray(p / 2.0) * (near + 20 * u), u, Hue.one); stamp(set, "$r°", v + ray(p + r / 2.0) * (near + 20 * u), u, Hue.two)
            stamp(set, tidy(ab), (o[0] + o[1]) / 2f + Offset(0f, 18 * u), u); stamp(set, "5", (o[0] + o[3]) / 2f + Offset(-17 * u, -4 * u), u); val b = o[1]; drawCircle(Hue.word.copy(alpha = 0.18f), (if (held) 27 else 20) * u, b); drawCircle(Color.White, 11 * u, b); drawCircle(Hue.word, 8 * u, b); arrowTo(b + Offset(14 * u, 0f), b + Offset(34 * u, 0f), u, Hue.word, 2.4f); letter(set, plot, ps, u) } } }

/** same-threads: both threads laid out side by side while the frame is pushed. */
@Composable
private fun TwoThreads(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(0.0, -45.0, 45.0, stage.still) }; var far by remember { mutableDoubleStateOf(0.0) }; LaunchedEffect(swing.lean) { far = maxOf(far, abs(swing.lean)) }; val p = rig.at(swing.lean)!!; val ac = p.a far p.c; val bd = p.b far p.d; val seen = far >= 25; val back = seen && abs(swing.lean) < 1.5; var said by remember { mutableStateOf(false) }; LaunchedEffect(back) { if (back) said = true }
    val say = when { said -> "Equal 'only' when it stands square. One cannot tell you the other."; seen -> "One grew, one shrank. Can you make them 'equal' again?"; else -> "It stands square, its diagonals equal. Push it: 'still' equal?" }
    Floor(say, Hue.wall, pad = { if (said) Go("Go on", onClick = next) else Pick(if (seen) "Swing it back 10°" else "Swing it 10°") { if (seen) swing.to(if (abs(swing.lean) <= 10) 0.0 else swing.lean - 10 * kotlin.math.sign(swing.lean)) else swing.by(10.0) } }) {
        TrunkScene(rig, swing, null, stage.still, "Diagonal AC is ${tidy(ac)} cm and BD is ${tidy(bd)} cm.") { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val k = plot.scale; thread(a, c, u, Hue.one); thread(b, d, u, Hue.two); for (o in listOf(a, b, c, d)) pin(o, 0.4f * k); ringAt((a + c) / 2f, u)
            // The same two lengths laid flat, one under the other, from one line.
            val y = (plot.at(P(0.0, 12.6)).y - 36 * u).coerceAtLeast(44 * u); val x = plot.at(P(-4.4, 0.0)).x; drawRoundRect(Color(0xF2FFFDF8), Offset(x - 30 * u, y - 18 * u), androidx.compose.ui.geometry.Size(23.4f * k + 30 * u, 48 * u), androidx.compose.ui.geometry.CornerRadius(10 * u)); drawLine(Hue.ink, Offset(x, y - 12 * u), Offset(x, y + 24 * u), 2 * u); for ((i, l) in listOf(ac to Hue.one, bd to Hue.two).withIndex()) { val yy = y + i * 18 * u - 3 * u; thread(Offset(x, yy), Offset(x + (l.first * k).toFloat(), yy), u, l.second, 6f); stamp(set, tidy(l.first), Offset(x + (l.first * k).toFloat() + 17 * u, yy), u, l.second, 12f); stamp(set, if (i == 0) "AC" else "BD", Offset(x - 15 * u, yy), u, l.second, 11f) } } } }

/** two-facts-do: arms equal, tray parallel to the base. Two matches, and yet the arms lean towards each other: one push shows it. */
@Composable
private fun OneMoment(stage: Stage, next: () -> Unit) { val rig = remember { Rig(hole = 8.0) }; val start = rig.levelAt; val swing = remember { Swing(start, -5.0, 40.0, stage.still) }; var bet by remember { mutableStateOf<String?>(null) }; val tilt = rig.at(swing.lean)!!.tilt; var worst by remember { mutableDoubleStateOf(0.0) }; LaunchedEffect(tilt) { worst = maxOf(worst, abs(tilt)) }; val done = worst >= 5; val level = abs(tilt) < 0.4
    val say = when { done -> "The arms lean 'towards each other', so it never was a parallelogram."; bet != null -> "Then push the tray. Does it 'stay' parallel to the base?"; else -> "Arms 'equal', tray 'parallel' to the base. Is it a parallelogram?" }
    Floor(say, Hue.wall, pad = { if (done) Go("Go on", onClick = next) else if (bet == null) Bar { for (b in listOf("Yes", "No", "Not sure")) Pick(b, wide = 76.dp) { bet = b } } else Pick("Swing it 10°") { swing.by(10.0) } }) {
        TrunkScene(rig, swing, null, stage.still, "Two equal arms hold a short tray. It ${if (level) "is level" else "tilts"}.") { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val k = plot.scale; strokes(a, b, 1, u, Hue.one); strokes(d, c, 1, u, Hue.one); if (level) { heads(a, d, 1, u, Hue.two, 0.55f); heads(b, c, 1, u, Hue.two, 0.55f) } else dashed(b - Offset(2 * k, 0f), b + Offset(12 * k, 0f), u, Hue.two, 2f); if (done) { val e = b + (b - a) * 0.5f; dashed(b, e, u, Hue.bad); dashed(c, c + (c - d) * 0.5f, u, Hue.bad) }; stamp(set, "A", a + Offset(-1.5f * k, 0f), u, size = 13f); stamp(set, "D", d + Offset(1.5f * k, 0f), u, size = 13f); stamp(set, "B", b + Offset(-1.6f * k, 1.2f * k), u, size = 13f); stamp(set, "C", c + Offset(0.6f * k, 1.7f * k), u, size = 13f) }
        if (done) Signs("AB = DC", "AD ∥ BC: one moment") } }

/** one-fourth: spin each bead over the middle of the other two. */
@Composable
private fun SpinThree(stage: Stage, next: () -> Unit) { val q = remember { Make.fourth(stage.rng, true, true) }; val on = listOf(q.a, q.b, q.c); val rings = listOf(mid(q.a, q.c) to 1, mid(q.a, q.b) to 2, mid(q.b, q.c) to 0); var spun by remember { mutableStateOf(listOf<Int>()) }; val run by rememberRun(spun.size, stage.still, 1000); val sounds = LocalSounds.current; fun go(i: Int) { if (i !in spun) { spun = spun + i; sounds.note(440.0 + 90 * spun.size, 220, 0.25f) } }
    val say = when (spun.size) { 0 -> "Tap a ring, the 'middle' of two beads. The third bead spins over it."; 1 -> "It landed, and made a 'parallelogram'. Is that the only place?"; 2 -> "A second place, just as good. One ring is left."; else -> "'Three' places! Any two beads can be the opposite pair." }
    Floor(say, Hue.wall, pad = { if (spun.size == 3) Go("Go on", onClick = next) else Pick("Spin one for me") { go((0..2).first { it !in spun }) } }) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val top = Fourth.SIZE - 1.0; val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(P.O, P(top, top)), 30 * u, 54 * u) }
        Backdrop(plot) { cloth(plot, Fourth.SIZE, u) }
        Canvas(Modifier.fillMaxSize().testTag("three").semantics { contentDescription = "Three beads on a cloth, a ring in the middle of each two. ${spun.size} spun so far." }) { for ((j, i) in spun.withIndex()) { val (m, p) = rings[i]; val live = j == spun.size - 1; val g = if (live) ease(run) else 1f; val d = spin(on[p], m, 180.0 * g); val others = on.filterIndexed { k, _ -> k != p }; val col = SHADES3[i]; val o = listOf(on[p], others[0], spin(on[p], m, 180.0), others[1]).map(plot::at); shape(o, col.copy(alpha = 0.18f * g)); shape(o, col.copy(alpha = g), Stroke(3 * u, join = StrokeJoin.Round)); drawLine(col.copy(alpha = 0.7f), plot.at(on[p]), plot.at(d), 2 * u, StrokeCap.Round); bead(plot.at(d), 11 * u, Hue.BEADS[4]) }
            for ((i, r) in rings.withIndex()) ringAt(plot.at(r.first), u, if (i in spun) 0.7f else 1f); for ((i, p) in on.withIndex()) bead(plot.at(p), 12 * u, Hue.BEADS[i]) }
        for ((i, r) in rings.withIndex()) if (i !in spun) androidx.compose.runtime.key(i) { org.navgurukul.geometry.kit.Spot("Ring ${i + 1}", plot.at(r.first)) { go(i) } } } }
private val SHADES3 = listOf(Hue.two, Hue.one, Hue.leaf)

/** taller-longer: walk back and back; the pegs are always half-way, and the tape never changes. */
@Composable
private fun WalkBack(stage: Stage, next: () -> Unit) { val land = remember { Country(2.8, stage.rng.nextBoolean()) }; val start = P(42, -47); var c by remember { mutableStateOf(start) }; var least by remember { mutableDoubleStateOf(start.y) }; LaunchedEffect(c) { least = minOf(least, c.y) }; val done = least < -92; val leg = land.metres(c far land.a)
    val say = if (done) "The tape 'never' changed. It is half of AB, and A and B stay put." else if (least < -50) "Further. Watch the 'tape', not the lines." else "Walk C far 'down' the map. Will the tape between the pegs grow?"
    Floor(say, Earth.grass, pad = { Bar { Slip("CA = ${Math.round(leg)} m"); Slip("tape = 140 m") }; if (done) Go("Go on", onClick = next) else Pick("Walk back 30 steps") { c = land.walk(c - P(0, 30)) } }) { MapScene(land, c, { c = it }, listOf(0.5, 0.5), "140 m", sights = false, base = if (done) "280 m" else null) } }

/** any-cut-halves: slide one end of the tape; only the half-way peg makes sure of half. */
@Composable
private fun SlideEnd(stage: Stage, next: () -> Unit) { val land = remember { Country(2.0, stage.rng.nextBoolean()) }; val c = P(38, -84); var t by remember { mutableDoubleStateOf(0.24) }; var tries by remember { mutableStateOf(setOf<Int>()) }; LaunchedEffect(t) { tries = tries + Math.round(t * 10).toInt() }; val half = abs(t - 0.5) < 1e-6; val done = half && tries.size >= 3; val m = mid(c, land.a); val n = mix(c, land.b, t); val long = Math.round(land.metres(m far n)); val buzz = org.navgurukul.geometry.kit.rememberBuzz(); val sounds = LocalSounds.current
    fun slide(x: Double) { val g = if (abs(x - 0.5) < 0.03) 0.5 else x; if (g == 0.5 && t != 0.5) { buzz(); sounds.good() }; t = g }
    val say = when { done -> "With 'both' pegs half-way it is half of AB. Else we can't be sure."; tries.size >= 3 -> "It keeps changing. Now set N exactly 'half-way'."; else -> "M is half-way, N just somewhere. 'Slide' N: is MN always half of AB?" }
    Floor(say, Earth.grass, pad = { Bar { Slip("AB = 200 m"); Slip("MN = $long m") }; if (done) Go("Go on", onClick = next) else Bar { Pick("To C", says = "N nearer to C") { slide((t - 0.13).coerceAtLeast(0.1)) }; if (tries.size >= 3) Pick("Half-way", says = "N half-way") { slide(0.5) }; Pick("To B", says = "N nearer to B") { slide((t + 0.13).coerceAtMost(0.9)) } } }) { MapScene(land, c, null, listOf(0.5, t), "$long m", sights = true, base = "200 m", onSlide = { slide(it) }) } }
