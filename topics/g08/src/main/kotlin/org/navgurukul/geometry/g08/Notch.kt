package org.navgurukul.geometry.g08

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.min

/** The far corners of a posed pane, ready to be broken off and laid beside corner [at]. */
internal fun gapOf(ps: List<P>, at: Int, still: Boolean, tints: List<Tint> = Tint.ACB, numbers: Boolean = true, names: String = "ACB", spill: Boolean = false, use: List<Int> = listOf((at + 2) % 3, (at + 1) % 3)): Gap { val n = whole(ps)
    return Gap(ps[at], baseOf(ps, at), 180 - ps.inside(at), use.map { i -> Loose(i, ps.inside(i), tints[i], if (numbers) deg(n[i]) else "${names[i]}", ps[i], (ps[(i + 1) % 3] - ps[i]).dir, "Corner ${names[i]}, ${n[i]} degrees") }, still, spill) }

/**
 * No gap left: break two corners off, fill the gap beside the third, then try to spoil it. Stronger learners meet it from the other end: one far corner lies in the gap, the other is
 * covered, and they cut the piece that fills the rest.
 */
@Composable
internal fun NotchWay(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val cuts = stage.depth >= 3; val deep = remember { cuts && stage.knows("g05") }
    val rounds = remember { if (cuts) Make.cover(stage.rng).let { (a, b) -> listOf(a to b, Make.cover(stage.rng, not = b)) } else emptyList() }
    val ps = remember { if (cuts) rounds[1].let { (a, b) -> eased(stage.sit(triangle(a, 180 - a - b, 190.0), room = 0.0), 1) } else { val (a, c) = PANES.random(stage.rng); stage.sit(triangle(a, c, 190.0), room = 0.0) } }
    when (step) { 0 -> if (cuts) CutToFit(stage, remember { rounds[0].let { (a, b) -> eased(stage.sit(triangle(a, 180 - a - b, 190.0), room = 0.0), 1) } }, told = true) { step = 1 } else BreakTwo(stage, ps) { step = 2 }
        1 -> key(1) { CutToFit(stage, ps, told = false) { step = if (deep) 3 else 2 } }; 2 -> Spoil(stage, ps) { step = 4 }; 3 -> WhyNoGap(stage, ps) { step = 4 }
        else -> { val q = remember { val back = cuts && stage.rng.nextBoolean(); Make.outside(stage.rng, back = back, spare = cuts && !back) }; AskView(stage, q) { stage.done(whole(ps).let { Keep.gap(it[0], it[2], it[1]) }) } } } }
/** Corners A and C of the panes to break: leaning, blunt at the rule, blunt far from it. The third makes up 180. */
private val PANES = listOf(50 to 60, 70 to 45, 35 to 100, 40 to 75, 45 to 35)

@Composable
private fun BreakTwo(stage: Stage, ps: List<P>, next: () -> Unit) { val numbers = stage.depth >= 2; val g = remember { gapOf(ps, 1, stage.still, numbers = numbers) }; var bet by remember { mutableStateOf<String?>(null) }; val on = g.on; val seated = g.seated.size; val n = remember { whole(ps) }; val full = seated == 2; val room = remember { roomOf(ps, 1) }; val gap = deg(180 - n[1])
    val say = when { bet == null -> if (numbers) "This gap is '$gap' wide. Will the 'other two' corners fill it?" else "Break off the 'other two' corners. Will they fill this gap?"
        full && bet == "Exactly" -> "'Exactly', as you said! The other two fill the whole gap."; full -> "Look: 'exactly' full. The other two fill the whole gap."
        on != null -> "It does not fit yet. 'Turn' it by its ragged rim."; g.picked != null -> "Carry its 'white dot' to the point of the gap."
        seated == 1 -> (if (numbers) "'${Math.round(g.bare)}°' is" else "Some is") + " still bare. Now the other corner."; else -> "Pull the 'tip' of a coloured corner until it snaps off." }
    Floor(say, Hue.bench, high = if (numbers) TWO else ONE, pad = { when { bet == null -> Bar { for (b in listOf("Too small", "Exactly", "Too big")) Tab(b) { bet = b } }
        full -> { if (numbers) Sum("${n[0]}° + ${n[2]}° = $gap"); Go("Now try to spoil it", onClick = next) }; on != null -> Turns(g); else -> {} } }) {
        GapBench(g, room, "A three-sided pane on a brass rule. " + (if (numbers) "Its corners are ${n[0]}, ${n[1]} and ${n[2]} degrees. " else "") + "The rule runs on past the blue corner, and the gap there is ${if (full) "full" else "bare"}.", active = bet != null && !full,
            under = { v, u -> daylight(u); bench(ps, 1, v, u, gone = g.pieces.filter { it.lies != Lies.HOME }.map { it.id }.toSet()); if (seated == 1) bare(v.at(g.tip), g.bareFrom, g.bare, NOTCH.toFloat() * v.u, u) },
            over = { v, u, set -> val spots = numbersAt(ps, v, u, reach(ps) * v.u, 1); for (i in 0..2) if (i == 1 || g.pieces.first { it.id == i }.lies == Lies.HOME) stamp(set, if (numbers) deg(n[i]) else "${"ACB"[i]}", spots[i], u, size = 15f)
                if (bet == null) stamp(set, if (numbers) gap else "?", v.at(g.tip) + ray(g.from + g.size / 2) * (NOTCH.toFloat() * 0.62f * v.u), u, Hue.ruby); tip(v.at(ps[1]), u) }) } }

/** The gap, or the corner beside it, is told; amber lies in the gap already; the far corner is covered. Set the cutter, lay the piece in, and the cover comes off when it fills the rest. */
@Composable
private fun CutToFit(stage: Stage, ps: List<P>, told: Boolean, next: () -> Unit) { val n = remember { whole(ps) }; val (a, c, b) = n; val e = 180 - c; var set by remember { mutableIntStateOf(START) }; var moved by remember { mutableStateOf(false) }; var laid by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val labels = rememberGeo(); val drop = rememberRun(laid, stage.still, 420); val done = laid == b; val rest = if (told) "$e° − $a° = $b°" else "180° − $c° − $a° = $b°"
    fun to(x: Int) { if (done) return; val y = x.coerceIn(5, 170); if (y != set) { set = y; moved = true; laid = null } }
    val l = laid; val say = when { done -> "Full! And the covered corner is '$b°' too."; l != null && l < b -> "With $l° the gap is not full: '${b - l}°' stays bare."; l != null -> "$l° is '${l - b}°' too much. It runs into the pane."
        misses > 1 -> if (told) "Amber takes $a° of the $e°. How much is 'left'?" else "All three make 180°. Two of them are $c° and $a°."
        told -> "The gap is '$e°', and amber fills $a°. Cut a piece for the rest."; else -> "Now you only know '$c°' and '$a°'. Cut a piece for the rest." }
    Floor(say, Hue.bench, high = TWO, pad = { if (done) { Sum(rest); Go(if (told) "One more pane" else "Go on", onClick = next) } else Bar { Tab("−5°", says = "Cut it 5 degrees narrower") { to(set - 5) }; Tab("+5°", says = "Cut it 5 degrees wider") { to(set + 5) }; Go("Lay it in", moved && laid == null) { laid = set; if (set == b) { sounds.good(); buzz() } else { misses++; sounds.thud() } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val top = Rect(0f, 0f, w, h * 0.62f); val v = remember(ps, w, h) { View.fit(roomOf(ps, 1) + List(4) { ps[2] + P.polar(33.0, it * 90.0) }, top, 16 * d, d * 1.6f) }; val u = d * (v.u / d * 1.05f).coerceIn(0.74f, 1.15f)
        val o = Offset(w / 2, h - 22 * d); val far = min(h * 0.30f, 112 * d); var held by remember { mutableStateOf(false) }
        fun turn(p: Offset) { val q = p - o; if (q.getDistance() > 16 * d) { val x = (atan2(-q.y, q.x) * 180 / PI).let { if (it < -90) 180.0 else it.coerceAtLeast(0.0) }; to((x / 5).let { Math.round(it).toInt() * 5 }) } }
        Canvas(Modifier.fillMaxSize().testTag("cutter").semantics { contentDescription = "A pane on a brass rule. " + (if (told) "The gap beside it is $e degrees wide." else "The corner beside the gap is $c degrees.") + " Amber fills $a degrees of the gap. ${if (done) "The corner that was covered is $b degrees." else "One corner is covered."} The cutter is set to $set degrees." }.finger(
            onDown = { p -> held = !done && p.y > o.y - far * 1.35f; held }, onMove = { p, _ -> if (held) turn(p) }, onUp = { p, tapped -> if (held && tapped) turn(p); held = false })) { daylight(u); val r = NOTCH.toFloat() * v.u; val tipAt = v.at(ps[1]); val base = baseOf(ps, 1)
            bench(ps, 1, v, u); glass(RIMS[0].shard(tipAt, base, ps.inside(0), r), Tint.AMBER, u); val left = b - (l ?: 0); if (left > 0) bare(tipAt, base + a + (l ?: 0), left.toDouble(), r, u)
            if (l != null) { val g = ease(drop.value); val at = mix(o, tipAt, g); glass(RIMS[2].shard(at, (norm(base + a + 180) - 180) * g, l.toDouble(), mixed(far, r, g)), Tint.ROSE, u, lift = (1 - g) * 12); if (l > b && g == 1f) { val over = wedge(tipAt, base + e, (l - b).toDouble(), r * 1.02f); drawPath(over, Hue.bad.copy(alpha = 0.30f)); drawPath(over, Hue.bad, style = Stroke(1.8f * u)) } }
            // The cover is a round of paper; it slides off and is gone when the piece fits.
            val far2 = reach(ps) * v.u; val lid = v.at(ps[2]) + if (done) Offset(ease(drop.value) * 74 * u, -ease(drop.value) * 34 * u) else Offset.Zero
            if (done && drop.value > 0.6f) stamp(labels, deg(b), v.at(ps[2]) + ray((ps[0] - ps[2]).dir + ps.inside(2) / 2) * seat(ps.inside(2), 15 * u, far2 * 0.62f, far2 * 1.3f), u, size = 15f)
            val thick = if (done) 1 - ease(drop.value) else 1f; if (thick > 0f) { drawCircle(Color.Black.copy(alpha = 0.12f * thick), 31 * u, lid + Offset(2 * u, 4 * u)); drawCircle(Color(0xFFFFF8E6).copy(alpha = thick), 31 * u, lid); drawCircle(Hue.cord.copy(alpha = 0.6f * thick), 31 * u, lid, style = Stroke(1.3f * u)) }; if (!done) stamp(labels, "?", lid, u, Hue.ruby, Color(0xFFFFF8E6), 20f)
            stamp(labels, deg(a), v.at(ps[0]) + ray((ps[1] - ps[0]).dir + ps.inside(0) / 2) * seat(ps.inside(0), 15 * u, far2 * 0.62f, far2 * 1.3f), u, size = 15f); if (!told) stamp(labels, deg(c), tipAt + ray((ps[2] - ps[1]).dir + ps.inside(1) / 2) * seat(ps.inside(1), 15 * u, r * 0.62f, r * 1.1f), u, size = 15f)
            if (told) stamp(labels, "gap $e°", tipAt + ray(base + e / 2.0) * (r + 20 * u), u, Hue.ruby, size = 15f) else stamp(labels, deg(a), tipAt + ray(base + a / 2.0) * (r + 15 * u), u, size = 15f)
            tip(tipAt, u); cutter(labels, o, far, set, d, live = l == null, set = moved) } } }
private const val START = 20
private fun mixed(a: Float, b: Float, t: Float) = a + (b - a) * t
/** A half disc of rose glass on the bench: the part under the arm is what will be cut. */
private fun DrawScope.cutter(labels: GeoSetter, o: Offset, r: Float, deg: Int, d: Float, live: Boolean, set: Boolean) { drawPath(wedge(o, 0.0, 180.0, r), Color.White.copy(alpha = 0.55f)); drawArc(Hue.lead.copy(alpha = 0.45f), 180f, 180f, false, o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.4f * d))
    for (k in 0..18) { val a = ray(k * 10.0); drawLine(Hue.lead.copy(alpha = 0.6f), o + a * (r - (if (k % 9 == 0) 11 else 6) * d), o + a * r, 1.3f * d) }
    if (live) glass(wedge(o, 0.0, deg.toDouble(), r * 0.94f), Tint.ROSE, d); rule(o - Offset(r + 12 * d, 0f), o + Offset(r + 12 * d, 0f), d); val e = o + ray(deg.toDouble()) * r; drawLine(Hue.ruby, o, e, 3.4f * d, StrokeCap.Round)
    drawCircle(Hue.ruby.copy(alpha = 0.18f), 20 * d, e); drawCircle(Color.White, 11 * d, e); drawCircle(Hue.ruby, 7.5f * d, e); stamp(labels, deg(deg), o + ray(deg / 2.0) * seat(deg.toDouble(), 20 * d, r * 0.55f, r * 0.72f), d, if (set) Hue.ink else Hue.pale, size = 18f); tip(o, d) }

/** Eyes that follow: the view glides to where it should be. */
internal class Cam(var v: View) { fun step(to: View, dt: Float, still: Boolean): View { val k = if (still) 1.0 else 1 - exp(-dt * 7.0); v = View(to.o, v.c + (to.c - v.c) * k, (v.u + (to.u - v.u) * k).toFloat()); return v } }

/** The pane is whole again and copies of two corners stay in the gap. Pull the free corner anywhere: can a gap be made? */
@Composable
private fun Spoil(stage: Stage, start: List<P>, next: () -> Unit) { var ps by remember { mutableStateOf(start) }; var at by remember { mutableIntStateOf(1) }; var held by remember { mutableStateOf(false) }; var far by remember { mutableDoubleStateOf(0.0) }; var gaveUp by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(setOf(1)) }; var nudge by remember { mutableStateOf(false) }; var arrows by remember { mutableStateOf(false) }
    val n = whole(ps); val prev = (at + 2) % 3; val free = (at + 1) % 3; val numbers = stage.depth >= 2; val slid = rememberRun(at, stage.still, 500); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val say = when { gaveUp && tried.size > 1 -> "The other two 'always' fill the gap. So all three make '180°'."; gaveUp -> "And at the other corners? 'Tap' one: the rule moves there."
        nudge -> "Pull it far: make the pane 'thin', or flat. Still no gap?"; far > 230 -> "No gap yet. Pull on, or give up."; else -> "Pull the 'bead' anywhere you like. Can you open a gap?" }
    Floor(say, Hue.bench, high = if (numbers) TWO else ONE, pad = { if (numbers) Sum("${n[prev]}° + ${n[free]}° + ${n[at]}° = 180°"); if (gaveUp && tried.size > 1) Go("Go on", onClick = next) else if (gaveUp) Bar { for (i in 0..2) if (i !in tried) Tab("Corner ${"ACB"[i]}") { at = i; tried = tried + i; sounds.thud() } } else if (far > 230) Go("I give up") { gaveUp = true } else Tab("Move it for me") { val c = (ps[prev] + ps[at]) / 2.0; ps = pulled(ps, free, listOf(c + P.polar(150.0, baseOf(ps, at) + 35), c + P.polar(50.0, baseOf(ps, at) + 120), c + P.polar(175.0, baseOf(ps, at) + 80)).random(stage.rng), at); far += 120 } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val box = Rect(0f, 0f, w, h); val awake = rememberAwake(); val fixed = remember(at, w, h) { val s = ps; View.fit(roomOf(s, at) + (s[at] + P.polar(150.0, baseOf(s, at) + 80)), box, 18 * d, d * 1.5f) }; val cam = remember { Cam(fixed) }; var v by remember { mutableStateOf(fixed) }; rememberFrames(awake = awake) { dt -> val to = cam.step(fixed, dt, stage.still); if (!near(to.at(ps[at]), v.at(ps[at]), 0.05f) || to.u != v.u) v = to }
        LaunchedEffect(ps, at) { awake.stir() }
        val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var grab = remember { Offset.Zero }; val t0 = remember { System.nanoTime() }
        fun drag(p: Offset) { val q = v.back(Offset(p.x.coerceIn(20 * d, w - 20 * d), p.y.coerceIn(20 * d, h - 20 * d))); val was = ps[free]; ps = pulled(ps, free, q, at); far += was far ps[free] }
        Canvas(Modifier.fillMaxSize().testTag("spoil").wakes(awake).semantics { contentDescription = "The pane's corners are ${n[0]}, ${n[1]} and ${n[2]} degrees. The other two fill the gap beside the corner on the rule." }.finger(
            onDown = { p -> held = near(p, v.at(ps[free]), 38 * d); grab = v.at(ps[free]) - p; trail.clear(); true }, onMove = { p, _ -> if (held) { drag(p + grab); if (trail.size < 1500) trail += Triple((System.nanoTime() - t0) / 1_000_000, p.x / d, p.y / d) } },
            onUp = { p, tapped -> if (held && !tapped && !gaveUp) nudge = far < 160 && stage.hand(trail, (w / d).toDouble()).most.let { it == Drag.STUCK || it == Drag.STILL }; if (tapped) { if (held) arrows = !arrows; if (gaveUp) (0..2).filter { it != at }.minByOrNull { (v.at(ps[it]) - p).getDistance() }?.takeIf { near(v.at(ps[it]), p, 44 * d) }?.let { at = it; tried = tried + it; sounds.thud(); buzz() } }; held = false })) { val u = d * (v.u / d * 1.05f).coerceIn(0.74f, 1.15f); daylight(u)
            bench(ps, at, v, u, grown = slid.value); val r = NOTCH.toFloat() * v.u; val c = v.at(ps[at]); val two = filled(ps, at); val ids = listOf(prev, free); for (k in 0..1) { val (f, a) = two[k]; val i = ids[k]; val home = v.at(ps[i]); val g = ease(slid.value); val from = (ps[(i + 1) % 3] - ps[i]).dir; val turn = norm(f - from + 1) - 1; glass(RIMS[i].shard(mix(home, c, g), from + turn * g, a, r), Tint.ACB[i], u, lift = (1 - g) * 12) }
            if (numbers && slid.value == 1f) for (k in 0..1) { val (f, a) = two[k]; stamp(set, deg(n[ids[k]]), c + ray(f + a / 2) * (r * 1.02f + 9 * u), u, size = 15f) }
            val spots = numbersAt(ps, v, u, reach(ps) * v.u, at, clear = (if (gaveUp) 20 else 34) * u); for (i in 0..2) stamp(set, if (numbers) deg(n[i]) else "${"ACB"[i]}", spots[i], u, size = 15f)
            tip(c, u); if (!gaveUp) { val b = v.at(ps[free]); drawCircle(Hue.ruby.copy(alpha = 0.20f), (if (held) 24 else 18) * u, b); drawCircle(Color.White, 10 * u, b); drawCircle(Hue.ruby, 7 * u, b) } }
        if (arrows && !gaveUp) Arrows("The bead", Modifier.align(androidx.compose.ui.Alignment.BottomEnd)) { x, y -> ps = pulled(ps, free, ps[free] + P(x * 14.0, y * 14.0), at); far += 20 }
        if (!gaveUp) QuietSpot("The bead", v.at(ps[free])) { arrows = !arrows } else for (i in 0..2) if (i != at) QuietSpot("Corner ${"ACB"[i]}", v.at(ps[i])) { at = i; tried = tried + i } } }
/** The corner [i] pulled to [to], but never nearer than 30 steps to the rule. */
internal fun pulled(ps: List<P>, i: Int, to: P, at: Int): List<P> { val d = P.polar(1.0, baseOf(ps, at)); val o = ps[at]; val x = (to - o) dot d; val y = maxOf(30.0, (to - o) dot d.left); return ps.toMutableList().also { it[i] = o + d * x + d.left * y } }

/** For those who ask why: one corner only slid, the other made a half turn. Both kept their edge along AB's direction, so both edges lie on one line. */
@Composable
private fun WhyNoGap(stage: Stage, ps: List<P>, next: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); var slid by remember { mutableDoubleStateOf(0.0) }; var spun by remember { mutableDoubleStateOf(0.0) }; var mode by remember { mutableIntStateOf(0) }; var run by remember { mutableIntStateOf(0) }; val n = remember { whole(ps) }; val c = ps[1]; val a = ps[0]; val b = ps[2]; val m = (b + c) / 2.0; val done = slid >= 1 && spun >= 1
    val say = when { done -> "Both edges point the way 'AB' does: 'one line', so no gap."; slid >= 1 -> "Its edge still points like 'AB'. Now 'turn' the rose corner round."; else -> "But 'why' no gap? Slide the amber corner along the rule." }
    Floor(say, Hue.bench, more = if (done) "'Corresponding' and 'alternate' corners." else "", aside = true, high = TWO, pad = { if (done) { Sum("AB ∥ the edge between them"); Go("Go on", onClick = next) } else Tab(if (slid < 1) "Slide it" else "Turn it half-way round") { run = if (slid < 1) 1 else 2 } }) {
        val d = LocalDensity.current.density; val box = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val far = (b - a).unit; val v = remember(box) { View.fit(roomOf(ps, 1) + (c + far * 96.0), box, 22 * d, d * 1.6f) }; val awake = rememberAwake()
        rememberFrames(awake = awake) { dt -> val go = if (stage.still) 1.0 else dt * 1.1; if (run == 1) { slid = min(1.0, slid + go); if (slid >= 1) { run = 0; sounds.thud() } }; if (run == 2) { spun = min(1.0, spun + go); if (spun >= 1) { run = 0; sounds.good() } } }
        LaunchedEffect(run) { awake.stir() }
        fun spinOf(p: Offset): Double { val q = v.back(p) - m; val s = b - m; return norm(q.dir - s.dir) / 180 }
        val way = remember { baseOf(ps, 1) }; val tipB = spin(b, m, 180 * spun); val dirB = (a - b).dir + 180 * spun
        Canvas(Modifier.fillMaxSize().testTag("why").wakes(awake).semantics { contentDescription = "The amber corner slides along the rule and the rose corner turns half-way round the middle of its side." }.finger(
            onDown = { p -> mode = if (slid < 1 && near(p, v.at(mix(a, c, slid)) + ray(way + 25) * (26 * d), 60 * d)) 1 else if (slid >= 1 && spun < 1 && near(p, v.at(tipB), 64 * d)) 2 else 0; mode != 0 },
            onMove = { p, by -> if (mode == 1) { val dir = ray(way); slid = (slid + (by.x * dir.x + by.y * dir.y) / v.u / (c far a)).coerceIn(0.0, 1.0); if (slid > 0.97) { slid = 1.0; mode = 0; sounds.thud() } } else if (mode == 2) { val s = spinOf(p); if (s < 1.35 && kotlin.math.abs(s - spun) < 0.5) spun = s.coerceIn(0.0, 1.0); if (spun > 0.96) { spun = 1.0; mode = 0; sounds.good() } } })) { val u = d * min(1f, v.u / d); daylight(u); bench(ps, 1, v, u, gap = true); val r = NOTCH.toFloat() * v.u
            pencil(v.at(a), v.at(b), u, Hue.ruby, 4f, dash = false); if (slid > 0) { val q = v.at(mix(a, c, slid)); glass(RIMS[0].shard(q, way, ps.inside(0), r), Tint.AMBER, u, lift = if (slid < 1) 10f else 0f); pencil(q, q + ray(far.dir) * (r * 1.75f), u, Hue.ruby, 3f, dash = false); tip(q, u) }
            if (slid >= 1) { val q = v.at(tipB); if (spun < 1) { pencil(v.at(b), v.at(c), u, Hue.lead, 2f); drawCircle(Hue.lead, 4.5f * u, v.at(m)); drawCircle(Color.White, 2.2f * u, v.at(m)) }; glass(RIMS[2].shard(q, dirB, ps.inside(2), r), Tint.ROSE, u, lift = if (spun in 0.001..0.999) 12f else 0f); pencil(q, q + ray(dirB) * (r * if (spun >= 1) 1.75f else 1.2f), u, Hue.ruby, 3f, dash = false); tip(q, u) }
            if (done) for ((s, e) in listOf(v.at(a) to v.at(b), v.at(c) to v.at(c + far * 84.0))) { val k = mix(s, e, 0.62f); val w = (e - s) / (e - s).getDistance(); arrowTo(k - w * (9 * u), k + w * (9 * u), u, Hue.ruby, 3f) }
            stamp(set, deg(n[0]), v.at(a) + ray(way + ps.inside(0) / 2) * (r * 0.72f), u, size = 15f); if (spun < 1) stamp(set, deg(n[2]), v.at(tipB) + ray(dirB + ps.inside(2) / 2) * (r * 0.72f), u, size = 15f) else stamp(set, deg(n[2]), v.at(c) + ray(dirB + ps.inside(2) / 2) * (r * 0.72f), u, size = 15f); if (slid >= 1) stamp(set, deg(n[0]), v.at(c) + ray(way + ps.inside(0) / 2) * (r * 0.72f), u, size = 15f)
            stamp(set, "A", v.at(a) - ray(way + ps.inside(0) / 2) * (17 * u), u, size = 14f); stamp(set, "B", v.at(b) + ray((b - (a + c) / 2.0).dir) * (18 * u), u, size = 14f) }
        if (slid >= 1 && spun < 1) QuietSpot("The rose corner", v.at(tipB), 56.dp) { run = 2 } } }
