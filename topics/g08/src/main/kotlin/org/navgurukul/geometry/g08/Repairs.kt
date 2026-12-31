package org.navgurukul.geometry.g08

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Eight wrong ideas, and for each one something to do that cannot go the way the idea says. Then one question on which the idea would slip.

@Composable
internal fun Mend(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }; if (ask) { val q = remember { Make.check(bug, stage.rng) }; AskView(stage, q) { stage.done(Keep.of(q)) }; return }
    val go = { ask = true }
    when (bug) { Bug.GROW -> MendGrow(stage, go); Bug.ABOUT -> MendAbout(stage, go); Bug.EQUAL -> MendEqual(stage, go); Bug.NINETY -> MendNinety(stage, go); Bug.SUM -> MendSum(stage, go); Bug.WRAPS -> MendWraps(stage, go); Bug.NEXT -> MendNext(stage, go); else -> MendBigger(stage, go) } }

/** Numbers on the pane's own corners, for panes in the order A, C, B with the rule at index 1. */
private fun DrawScope.marks(ps: List<P>, n: List<Int>, v: View, u: Float, set: GeoSetter, skip: Set<Int> = emptySet()) { val r = reach(ps) * v.u; for (i in 0..2) if (i !in skip) stamp(set, deg(n[i]), v.at(ps[i]) + ray((ps[(i + 1) % 3] - ps[i]).dir + ps.inside(i) / 2) * seat(ps.inside(i), 15 * u, r * 0.62f, r * 1.4f), u, size = 15f) }

/** Grow the pane as far as it goes, then halve it. The same gap, and it stays full. */
@Composable
private fun MendBigger(stage: Stage, next: () -> Unit) { val start = remember { stage.sit(triangle(50, 60, 96.0), room = 0.0) }; var k by remember { mutableDoubleStateOf(1.0) }; var half by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val c = start[1]; val big = start.map { c + (it - c) * k }; val ps = if (half) listOf((big[0] + big[1]) / 2.0, big[1], big[2]) else big; val n = whole(ps); val grown = k > 1.85
    val say = when { half -> "'Half' the glass is gone, and the gap is still full: '180°'."; grown -> "Every side is ${tenths(k)} times as long, and 'no corner' changed."; else -> "Pull the 'bead' to make the pane bigger. Will its corners grow too?" }
    Floor(say, Hue.bench, high = TWO, pad = { Sum("${n[0]}° + ${n[2]}° + ${n[1]}° = 180°"); if (half) Go("Go on", onClick = next) else if (grown) Go("Now cut it in half") { half = true; sounds.pop(); buzz() } else Tab("Make it bigger") { k = min(2.05, k + 0.35) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val full = remember { start.map { c + (it - c) * 2.05 } }; val v = remember(w, h) { View.fit(roomOf(full, 1, 84.0), Rect(0f, 0f, w, h), 18 * d, d * 1.5f) }; var held by remember { mutableStateOf(false) }; val run = remember { doubleArrayOf(0.0, 1.0) }; val dir = (start[2] - c).unit; val one = start[2] far c
        Canvas(Modifier.fillMaxSize().testTag("grow").semantics { contentDescription = "A pane with corners ${n[0]}, ${n[1]} and ${n[2]} degrees. Copies of two of them fill the gap beside the third." }.finger(onDown = { p -> held = !half && near(p, v.at(big[2]), 44 * d); run[0] = (v.back(p) - c) dot dir; run[1] = k; held }, onMove = { p, _ -> if (held) k = (run[1] + (((v.back(p) - c) dot dir) - run[0]) / one).coerceIn(0.7, 2.05) }, onUp = { _, _ -> held = false })) { val u = d * (v.u / d * 1.05f).coerceIn(0.74f, 1.15f); daylight(u); if (half) drawPath(pathOf(big.map(v::at)), Hue.lead.copy(alpha = 0.6f), style = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * u, 5 * u))))
            bench(ps, 1, v, u, past = 84.0); for ((i, q) in filled(ps, 1).withIndex()) { glass(RIMS[i * 2].shard(v.at(c), q.first, q.second, NOTCH.toFloat() * v.u), if (i == 0) Tint.AMBER else Tint.ROSE, u); stamp(set, deg(n[i * 2]), v.at(c) + ray(q.first + q.second / 2) * (NOTCH.toFloat() * v.u * 1.02f + 6 * u), u, size = 14f) }; if (!half || min(n[0], n[2]) > 12) marks(ps, n, v, u, set); tip(v.at(c), u)
            if (!half) { val b = v.at(big[2]); drawCircle(Hue.ruby.copy(alpha = 0.22f), (if (held) 24 else 18) * u, b); drawCircle(Color.White, 10 * u, b); drawCircle(Hue.ruby, 7 * u, b) } }
        if (!half) QuietSpot("The bead at the top corner", v.at(big[2])) { k = min(2.05, k + 0.35) } } }
private fun tenths(k: Double) = (k * 10).roundToInt().let { if (it % 10 == 0) "${it / 10}" else "${it / 10}.${it % 10}" }

/** Open one foot of the poles, and see where its beads come from. */
@Composable
private fun MendGrow(stage: Stage, next: () -> Unit) { val p = remember { Poles(50, 60) }; val full = p.left >= 80
    Floor(if (full) "The foot took ${p.left - 50}° 'from the top': it went from 70° to '${p.top}°'." else if (p.left > 50) "Watch the slices. Open the left foot 'more', to 80°." else "Open the left foot from 50° to '80°'. Does the top, 70°, grow too?", Brush.verticalGradient(listOf(Color(0xFFCFE9F6), Color(0xFFF7F3DF))), high = TWO, pad = { Sum("${p.left}° + ${p.right}° + ${p.top}° = 180°"); if (full) Go("Go on", onClick = next) else Leans(p, setOf(0)) }) { PoleField(p, stage.still, setOf(0)) } }

/** Three joints that make 177°: the frame will not shut, however hard you look away. */
@Composable
private fun MendAbout(stage: Stage, next: () -> Unit) { var joint by remember { mutableIntStateOf(60) }; var put by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val shut = put && joint == 63; val run by rememberRun(put, stage.still, 500); val set = rememberGeo(); val open = 63 - joint
    fun turn(by: Int) { val was = joint; joint = (joint + by).coerceIn(56, 63); if (joint == 63 && was != 63) { sounds.good(); buzz() } else if (joint != was) sounds.note(700.0, 40, 0.1f) }
    val say = when { shut -> "Shut at '63°'. 'Nearly' 180° leaves a gap."; put -> "'$open°' gapes, for the three make only ${117 + joint}°. Open the joint more."; else -> "These make 'about' 180°. Push the blue joint up: will the frame shut?" }
    Floor(say, Brush.verticalGradient(listOf(Color(0xFFE6E9EE), Color(0xFFC5CDD8))), high = TWO, pad = { Sum("62° + 55° + $joint° = ${117 + joint}°"); if (shut) Go("Go on", onClick = next) else if (!put) Go("Push it in") { put = true; sounds.thud() } else Bar { Tab("−1°", says = "Close the joint by 1 degree") { turn(-1) }; Tab("+1°", says = "Open the joint by 1 degree") { turn(1) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val ps = remember { triangle(62, 55, 250.0) }; val v = remember(w, h) { View.fit(ps + (ps[2] + P(0.0, 14.0)) + P(0.0, -34.0), Rect(0f, 0f, w, h), 26 * d, d * 1.5f) }; val from = remember { floatArrayOf(0f) }; var pull by remember { mutableStateOf(0f) }
        Canvas(Modifier.fillMaxSize().testTag("frame").semantics { contentDescription = if (!put) "A frame of three sticks. The blue joint of 60 degrees waits below the top corner." else if (shut) "The joint fills the top corner." else "The joint is in the top corner, and $open degrees stay open." }.finger(onDown = { p -> from[0] = p.y; true }, onMove = { p, by -> if (!put) { pull = (from[0] - p.y).coerceIn(0f, 70 * d); if (pull > 44 * d) { put = true; sounds.thud(); buzz() } } }, onUp = { _, _ -> pull = 0f })) { val u = d; val at = ps.map(v::at); val t = at[2]; val low = (1 - if (put) ease(run) else 0f) * 74 * u - (if (put) 0f else pull); val r = (at[0] - t).getDistance() * 0.86f; val a = (ps[0] - ps[2]).dir
            for (i in 0..2) { drawLine(Color(0xFF6F5A3A), at[i], at[(i + 1) % 3], 12 * u); drawLine(Color(0xFFE2C487), at[i], at[(i + 1) % 3], 8.5f * u) }
            for (i in 0..1) { glass(RIMS[i].shard(at[i], (ps[(i + 1) % 3] - ps[i]).dir, ps.inside(i), 48 * v.u), Tint.ABC[i], u) }
            val o = t + Offset(0f, low.coerceAtLeast(0f)); glass(wedge(o, a, joint.toDouble(), r), Tint.BLUE, u, lift = if (put) 0f else 12f, alpha = 0.92f); if (put && open > 0 && run > 0.9f) { bare(t, a + joint, open.toDouble(), r, u); stamp(set, "$open° open", t + ray(a + joint + open / 2.0) * (r * 0.62f) + Offset(50 * u, 0f), u, Hue.ruby, size = 15f) }
            for (i in 0..1) stamp(set, deg(if (i == 0) 62 else 55), at[i] + ray((ps[(i + 1) % 3] - ps[i]).dir + ps.inside(i) / 2) * (30 * v.u), u, size = 15f)
            stamp(set, deg(joint), o + ray(a + joint / 2.0) * (56 * u), u, size = 17f); tip(o, u) }
        if (!put) QuietSpot("The blue joint", v.at(ps[2]) + Offset(0f, 110 * d)) { put = true; sounds.thud() } } }

/** Lay one of the two corners on the other: they are not twins, so what is left cannot simply be halved. */
@Composable
private fun MendEqual(stage: Stage, next: () -> Unit) { val ps = remember { stage.sit(triangle(40, 60, 200.0), room = 0.0) }; val n = remember { whole(ps) }; val g = remember { val a = (ps[2] - ps[1]).dir; Gap(ps[1], a, ps.inside(1), listOf(Loose(0, ps.inside(0), Tint.AMBER, deg(n[0]), ps[0], (ps[1] - ps[0]).dir, "The amber corner, 40 degrees")), stage.still) }; val laid = g.seated.isNotEmpty()
    Floor(if (laid) "'20°' stays bare: 'not' equal. The third is what 'both' of them leave." else if (g.on != null) "Turn it round the white dot until its edge lies along a side." else "Are these two the same? Break off 'amber' and lay it on the blue one.", Hue.bench, high = TWO, pad = { if (laid) { Sum("180° − 40° − 60° = 80°"); Go("Go on", onClick = next) } else Turns(g) }) {
        GapBench(g, ps, "A pane with corners of 40, 60 and 80 degrees.", active = !laid, under = { v, u -> daylight(u); pane(ps, v, u, corners = Tint.ACB, gone = if (g.pieces[0].lies != Lies.HOME) setOf(0) else emptySet()); if (laid) bare(v.at(g.tip), g.bareFrom, g.bare, NOTCH.toFloat() * v.u, u) },
            over = { v, u, set -> marks(ps, n, v, u, set, (if (g.pieces[0].lies != Lies.HOME) setOf(0) else emptySet()) + if (laid) setOf(1, 2) else setOf(2)); if (laid) stamp(set, "20° bare", v.at(g.tip) + ray(g.bareFrom + g.bare / 2) * (NOTCH.toFloat() * v.u * 1.35f), u, Hue.ruby, size = 15f); stamp(set, "?", v.at(ps[2]) + ray((ps[0] - ps[2]).dir + ps.inside(2) / 2) * (30 * u), u, Hue.ruby, size = 17f); tip(v.at(g.tip), u) }) } }

/** A place on the bench below the rule, for a piece that is not broken off this pane. */
private fun shelf(ps: List<P>, along: Double, deg: Double): Pair<P, Double> { val b = baseOf(ps, 1); val d = P.polar(1.0, b); val o = ps[1] + d * along - d.left * 72.0; return o to b + 90 - deg / 2 }

/** Two equal corners of 45° beside one of 80°: ten degrees stay bare, so they never made 90°. */
@Composable
private fun MendNinety(stage: Stage, next: () -> Unit) { val ps = remember { stage.sit(triangle(50, 80, 172.0), room = 0.0) }; var each by remember { mutableIntStateOf(45) }; var g by remember { mutableStateOf(run { val a = shelf(ps, -120.0, 45.0); val b = shelf(ps, -20.0, 45.0); Gap(ps[1], baseOf(ps, 1), 100.0, listOf(Loose(0, 45.0, Tint.AMBER, "45°", a.first, a.second, "The amber piece, 45 degrees", true), Loose(2, 45.0, Tint.ROSE, "45°", b.first, b.second, "The rose piece, 45 degrees", true)), stage.still) }) }; val sounds = LocalSounds.current
    val both = g.seated.size == 2; val full = each == 50; val room = remember { roomOf(ps, 1) + (shelf(ps, -120.0, 45.0).first) + shelf(ps, -20.0, 45.0).first }
    fun open() { each = min(50, each + 1); g = Gap(ps[1], baseOf(ps, 1), 100.0, listOf(Loose(0, each.toDouble(), Tint.AMBER, deg(each), ps[1], 0.0, "The amber piece"), Loose(2, each.toDouble(), Tint.ROSE, deg(each), ps[1], 0.0, "The rose piece")), stage.still).also { it.fill() }; if (each == 50) sounds.good() else sounds.note(600.0 + each * 4, 60) }
    Floor(when { full -> "Full! The two equal ones share what 80° leaves: '50°' each."; both -> "'${100 - 2 * each}°' stays bare: two of $each° are too small. Open both."; g.on != null -> "'Turn' it round the white dot until it drops in."; else -> "The other two are 'equal'. Do they make 90°? Lay both in the gap." }, Hue.bench, high = TWO,
        pad = { Sum(if (both) "80° + $each° + $each° = ${80 + 2 * each}°" else "45° + 45° = 90°"); if (full) Go("Go on", onClick = next) else if (both) Go("Open both by 1°") { open() } else Turns(g) }) {
        GapBench(g, room, "A pane with one corner of 80 degrees on a rule. The gap beside it is 100 degrees.", active = !both, under = { v, u -> daylight(u); bench(ps, 1, v, u, tints = listOf(null, Tint.BLUE, null)); if (g.seated.isNotEmpty() && g.bare > 0.4) bare(v.at(g.tip), g.bareFrom, g.bare, NOTCH.toFloat() * v.u, u) },
            over = { v, u, set -> val c = v.at(g.tip); stamp(set, "80°", c + ray((ps[2] - ps[1]).dir + 40) * (30 * u), u, size = 15f); if (both && !full) stamp(set, "${100 - 2 * each}° bare", c + ray(g.bareFrom + g.bare / 2) * (NOTCH.toFloat() * v.u * 1.2f + 12 * u), u, Hue.ruby, size = 15f); tip(c, u) }) } }

/** 40° and 60° together make a piece of 100°. It is no use inside; outside, it fits to a hair. */
@Composable
private fun MendSum(stage: Stage, next: () -> Unit) { val ps = remember { stage.sit(triangle(40, 80, 180.0), room = 0.0) }; val b = baseOf(ps, 1); fun piece() = shelf(ps, -60.0, 100.0).let { listOf(Loose(1, 100.0, Tint.VIOLET, "100°", it.first, it.second, "The piece of 100 degrees", true)) }
    val inner = remember { Gap(ps[1], b + 100, 80.0, piece(), stage.still, spill = true) }; val outer = remember { Gap(ps[1], b, 100.0, piece(), stage.still) }; var out by remember { mutableStateOf(false) }; val g = if (out) outer else inner; val laid = g.seated.isNotEmpty(); val room = remember { roomOf(ps, 1) + shelf(ps, -60.0, 100.0).first }
    Floor(when { out && laid -> "It fits 'outside', in the gap. Inside is what is 'left' of 180°."; out -> "Now try the same piece 'outside', between glass and rule."; laid -> "'20°' too much: it does not fit 'inside'. Where does it belong?"; g.on != null -> "'Turn' it round the white dot until an edge meets an edge."; else -> "Is the '?' as big as 40° and 60° together? Lay the '100°' piece on it." }, Hue.bench, high = TWO,
        pad = { if (out && laid) { Sum("180° − 40° − 60° = 80°"); Go("Go on", onClick = next) } else if (laid) Go("Take it out") { out = true } else Turns(g) }) {
        GapBench(g, room, "A pane with corners of 40 and 60 degrees and one unknown, standing on a rule.", active = !laid, under = { v, u -> daylight(u); bench(ps, 1, v, u, gap = out) }, over = { v, u, set -> val c = v.at(ps[1]); marks(ps, whole(ps), v, u, set, setOf(1)); if (!laid) stamp(set, "?", c + ray(b + 140) * (27 * u), u, Hue.ruby, size = 19f) else if (!out) { val s = g.pieces[0]; val from = if (abs(norm(s.goalDir - (b + 100) + 1) - 1) < 2) b + 180 else b + 80; bare(c, from, 20.0, NOTCH.toFloat() * v.u, u); stamp(set, "20° too much", c + ray(from + 10) * (NOTCH.toFloat() * v.u + 26 * u), u, Hue.ruby, size = 15f) } else stamp(set, "80°", c + ray(b + 140) * (27 * u), u, size = 15f); tip(c, u) }) } }

/** Run the side on, then sweep from the glass towards it: the outside corner ends where the rule begins. */
@Composable
private fun MendWraps(stage: Stage, next: () -> Unit) { val ps = remember { stage.sit(triangle(45, 80, 172.0), room = 0.0) }; val n = remember { whole(ps) }; val b = baseOf(ps, 1); var out by remember { mutableDoubleStateOf(0.0) }; var swept by remember { mutableDoubleStateOf(0.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val ran = out >= 90; val done = swept >= 99.9; val whole360 by rememberRun(done, stage.still, 900)
    fun run(to: Double) { val was = ran; out = max(out, to).coerceAtMost(96.0); if (out >= 90 && !was) { out = 96.0; sounds.thud(); buzz() } }; fun sweep(to: Double) { if (swept >= 100) return; swept = max(swept, to).coerceAtMost(100.0); if (swept > 98) { swept = 100.0; sounds.thud(); buzz() } }
    Floor(when { done -> "It 'stops' at the rule: 100°. Going 280° runs right past it."; ran -> "Pull the ruby hand from the glass to the rule. Where does it 'stop'?"; else -> "Where is the 'outside' corner? First 'pull' the brass rule on, past 80°." }, Hue.bench, high = TWO, pad = { if (done) { Sum("45° + 55° = 100°"); Go("Go on", onClick = next) } else if (ran) Tab("Sweep it for me") { sweep(swept + 25) } else Tab("Pull it for me") { run(96.0) } }) {
        val d = LocalDensity.current.density; val v = remember(constraints.maxWidth, constraints.maxHeight) { View.fit(roomOf(ps, 1), Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), 24 * d, d * 1.7f) }; val c = ps[1]; val start = (ps[2] - ps[1]).dir; val mode = remember { intArrayOf(0) }; val o = v.at(c); val hand = o + ray(start - swept) * (78 * v.u)
        Canvas(Modifier.fillMaxSize().testTag("sweep").semantics { contentDescription = if (!ran) "A pane on a rule that ends at the corner of 80 degrees." else "The hand has swept ${swept.roundToInt()} degrees from the glass." }.finger(onDown = { p -> mode[0] = if (!ran && near(p, v.at(c + P.polar(out, b)), 60 * d)) 1 else if (ran && !done && near(p, hand, 52 * d)) 2 else 0; mode[0] > 0 },
            onMove = { p, _ -> if (mode[0] == 1) { run((v.back(p) - c) dot P.polar(1.0, b)); if (ran) mode[0] = 0 } else if (mode[0] == 2) { val a = norm(start - (v.back(p) - c).dir); if (a < 150 && a - swept < 70) sweep(a) } })) { val u = d; daylight(u); bench(ps, 1, v, u, gap = false, past = out.coerceAtLeast(1.0)); val r = NOTCH.toFloat() * v.u; if (ran) { glass(wedge(o, start - swept, swept.coerceAtLeast(0.01), r), Tint.ROSE, u); if (!done) { arrowTo(o, hand, u, Hue.ruby, 4f); drawCircle(Hue.ruby.copy(alpha = 0.2f), 20 * u, hand) } }
            else { val e = v.at(c + P.polar(out + 10, b)); arrowTo(e, e + ray(b) * (34 * u), u, Hue.ruby, 4f) }
            if (done) { stamp(set, "100°", o + ray(b + 50) * (r * 0.62f), u, size = 17f); val rr = r * 1.22f; drawArc(Hue.bad.copy(alpha = whole360), -(start - 280 * whole360).toFloat(), -(280 * whole360).toFloat(), false, o - Offset(rr, rr), Size(2 * rr, 2 * rr), style = Stroke(2.4f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * u, 5 * u)))); stamp(set, "280°", o + ray(b - 104) * rr, u, Hue.bad, size = 15f, alpha = whole360) }; marks(ps, n, v, u, set); tip(o, u) }
        if (!ran) QuietSpot("The end of the rule", v.at(c + P.polar(out + 20, b))) { run(96.0) } else if (!done) QuietSpot("The ruby hand", hand) { sweep(swept + 25) } } }

/** The gap's own neighbour does not belong in it: with that one, 20° sticks out. */
@Composable
private fun MendNext(stage: Stage, next: () -> Unit) { val ps = remember { stage.sit(triangle(40, 80, 176.0), room = 0.0) }; val home = remember { shelf(ps, -70.0, 80.0) }; val g = remember { val a = gapOf(ps, 1, stage.still); Gap(ps[1], baseOf(ps, 1), 100.0, a.pieces + Loose(1, 80.0, Tint.BLUE, "80°", home.first, home.second, "A copy of the blue corner, 80 degrees", true), stage.still, spill = true) }; val n = remember { whole(ps) }; var saw by remember { mutableStateOf(false) }; val over = g.bare < -1; val full = g.seated.isNotEmpty() && abs(g.bare) < 1; LaunchedEffect(over) { if (over) saw = true }
    val say = when { full && saw -> "Full! It takes the 'two far' corners, not the one next door."; full -> "Full, with the 'two far' corners. Now try the blue one, 'next door'."; over -> "'${(-g.bare).roundToInt()}°' too much. 'Tap' a piece in the gap to take it out."; g.on != null -> "'Turn' it round the white dot until it drops in."; g.seated.isEmpty() -> "Which two fill the gap? Try the blue one, 'next door', with another."; else -> "${g.bare.roundToInt()}° still bare. Which one goes beside it?" }
    Floor(say, Hue.bench, high = TWO, pad = { if (g.seated.isNotEmpty()) Sum(g.seated.joinToString(" + ") { it.label } + " = ${g.seated.sumOf { it.deg.roundToInt() }}°"); if (full && saw) Go("Go on", onClick = next) else if (full) Tab("Take both out") { g.seated.forEach(g::back) } else if (g.on != null) Turns(g) else if (over) Tab("Take both out") { g.seated.forEach(g::back) } }) {
        GapBench(g, remember { roomOf(ps, 1) + home.first }, "A pane with corners 40, 80 and 60 degrees on a rule. The gap beside the 80 is 100 degrees.", swap = true, active = !(full && saw), under = { v, u -> daylight(u); bench(ps, 1, v, u, gone = g.pieces.filter { it.lies != Lies.HOME && !it.shelf }.map { it.id }.toSet()) },
            over = { v, u, set -> marks(ps, n, v, u, set, g.pieces.filter { it.lies != Lies.HOME && !it.shelf }.map { it.id }.toSet()); if (over) stamp(set, "${(-g.bare).roundToInt()}° too much", v.at(g.tip) + ray(g.from + g.size / 2) * (NOTCH.toFloat() * v.u + 24 * u), u, Hue.ruby, size = 15f); tip(v.at(g.tip), u) }) } }
