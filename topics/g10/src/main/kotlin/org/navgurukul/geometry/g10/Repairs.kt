package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

// One experience for each wrong rule: the rule is followed until the scene itself no longer allows it. Then one question where the old rule would show.

@Composable
internal fun RepairView(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }; val go = { ask = true }
    if (ask) { val q = remember { Make.check(bug, stage.rng, stage.world) }; AskView(stage, q, sat = true) { stage.done(when (bug) { Bug.BOTTOM, Bug.ROOF -> Keep.drawn; Bug.MEETS, Bug.SHARE -> Keep.across(q); else -> Keep.of(q) }) }; return }
    when (bug) { Bug.BOTTOM -> Dip(stage, go); Bug.MEETS -> Part(stage, go); Bug.SHARE -> LeanIn(stage, go); Bug.ONE -> TwoPlaces(stage, go); Bug.ROOF -> Threads(stage, go); Bug.THREE -> Cloth(go)
        Bug.MIDDLE -> FanBeat(stage, remember { Rig(140.0, 140.0, if (stage.rng.nextBoolean()) 130.0 else 150.0, reach = 30.0) }, next = go); else -> Push(stage, go) } }

/** bottom-two: turn the sign over the water. The wet pair keeps changing; the matching pair rides along. */
@Composable
private fun Dip(stage: Stage, next: () -> Unit) { val base = remember { iso(46.0).let { p -> val c = centroid(p); p.map { it - c } } }; var turn by remember { mutableDoubleStateOf(0.0) }; var wet by remember { mutableStateOf(setOf(1 to 2)) }; val sounds = LocalSounds.current; val names = rememberNames(); val sea = remember { Path() }; val bead = remember { Path() }; val ps = base.map { spin(it, P.O, turn) }; val low = lowest(ps); val done = wet.size >= 2
    fun turnBy(by: Double) { turn += by; lowest(base.map { spin(it, P.O, turn) })?.let { if (it !in wet) { wet = wet + it; sounds.note(260.0, 140, 0.2f) } } }
    val dry = done && low != 1 to 2 && low != null
    Fair(if (!done) "The two lowest corners get wet. 'Turn' it: always the same two?" else if (dry) "${"ABC"[low.first]} and ${"ABC"[low.second]} are wet now. The 'matching' corners are still B and C." else "Turning changes who is lowest, never which corners 'match'.", ground = { Morning() }, pad = { Tickets { Ticket("Turn ◀", says = "Turn it left") { turnBy(30.0) }; Ticket("Turn ▶", says = "Turn it right") { turnBy(-30.0) }; Go("Go on", done, next) } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val c = Offset(w / 2, h * 0.44f); val s = min(w * 0.36f, h * 0.36f) / base.maxOf { it.len }.toFloat()
        Canvas(Modifier.fillMaxSize().testTag("dip").semantics { contentDescription = "Triangle ABC over water. Sides AB and AC match. " + (low?.let { "Corners ${"ABC"[it.first]} and ${"ABC"[it.second]} are lowest." } ?: "It hangs between two ways.") }.finger({ true }, { p, by -> turnBy(-turnBetween(p - by - c, p - c)) })) { val u = density; val plot = plotAt(c, s, w, h); val o = ps.map(plot::at); sign(o, u, EDGES[2]); for (i in 0..2) plot.block(ps[i], ps[(i + 1) % 3], 3 * u)
            if (done) for (i in 1..2) { val (x, y) = ends(ps, i); corner(plot, x, ps[i], y, Hue.same, 2, size = 32.dp) }; marks(plot, ps[0], ps[1]); marks(plot, ps[0], ps[2])
            // The water stands just high enough to cover the second lowest corner.
            val y = min(h, o.map { it.y }.sortedDescending()[1] - 13 * u); drawPath(sea.apply { rewind(); moveTo(0f, y); for (i in 1..12) quadraticTo(w * (i - 0.5f) / 12, y + (if (i % 2 == 0) 6 else -6) * u, w * i / 12, y); lineTo(w, h + 400 * u); lineTo(0f, h + 400 * u); close() }, Color(0x803C9BC4)); if (low != null) for (i in listOf(low.first, low.second)) for (k in -1..1) drop(bead, o[i] + Offset(k * 13 * u, -(24 + 5 * abs(k)) * u), u)
            names(plot, names, (0..2).map { name("${"ABC"[it]}", ps[it], if (done && it > 0) Hue.same else Hue.ink) }, paper = Hue.peach) } } }
private fun DrawScope.drop(bead: Path, at: Offset, u: Float) = drawPath(bead.apply { rewind(); moveTo(at.x, at.y - 7 * u); cubicTo(at.x + 6 * u, at.y + 1 * u, at.x + 4 * u, at.y + 6 * u, at.x, at.y + 6 * u); cubicTo(at.x - 4 * u, at.y + 6 * u, at.x - 6 * u, at.y + 1 * u, at.x, at.y - 7 * u); close() }, Color(0xFF1F7FB0))

/** meets-pair: lay the corners on top of each other, then change one rope. The two at the bar part; the one at the hook never belonged. */
@Composable
private fun Part(stage: Stage, next: () -> Unit) { val rig = remember { Rig(200.0, 156.0, 156.0, reach = 30.0) }; var far by remember { mutableStateOf(false) }; val see = { if (abs(rig.ab - rig.even) >= 20) far = true }; val g = rig.hung.deg; val run = rememberRun(rig.level, stage.still || !rig.level, 800)
    Fair(if (!far) "Below, paper corner B lies on C, and they fit. Make the ropes 'differ'." else if (!rig.level) "B and C have parted: ${g[1]}° and ${g[2]}°. Bring the ropes back." else "B and C fit again. A is the 'odd' one, between the two ropes.", pad = {
        Canvas(Modifier.fillMaxWidth().height(84.dp).semantics { contentDescription = "Corner B laid on corner C" + (if (rig.level) ": they fit." else ": they do not fit.") + " Corner A lies beside them." }) { val u = density; val y = size.height - 6 * u; val r = 74 * u; val v = Offset(size.width * 0.24f, y); for ((d, c) in listOf(g[1] to Hue.left, g[2] to Hue.right)) { val p = wedge(v, 0.0, d.toDouble(), r); val col = if (rig.level) Hue.same else c; drawPath(p, col.copy(alpha = 0.26f)); drawPath(p, col, style = Stroke(2.6f * u)) }; val a = wedge(Offset(size.width * 0.66f, y), 0.0, g[0].toDouble(), r); drawPath(a, Hue.odd.copy(alpha = 0.26f)); drawPath(a, Hue.odd, style = Stroke(2.6f * u)) }
        RopeKeys(rig, { Go("Go on", far && rig.level, next) }, onPull = see) }) { HangView(stage, rig, Show(top = true), marks = { if (rig.level) run.value else 0f }, onPull = see) } }

/** no-sharing: with the whole rest at each end, the ropes lean away from each other and never meet. */
@Composable
private fun LeanIn(stage: Stage, next: () -> Unit) { val top = remember { listOf(40, 50, 60 - 16, 36).random(stage.rng) }; val rest = 180 - top; var b by remember { mutableIntStateOf(rest) }; val done = b == rest / 2; val sounds = LocalSounds.current; val names = rememberNames()
    fun set(to: Int) { val x = to.coerceIn(rest / 2 - 15, rest).let { if (abs(it - rest / 2) <= 1) rest / 2 else it }; if (x == b) return; b = x; if (x == rest / 2) sounds.good() else if (x % 5 == 0) sounds.note(200.0 + 2 * x, 40, 0.06f) }
    Fair(if (b == rest) "$top° at the top leaves $rest°. With $rest° at 'each' end, do they meet?" else if (b >= 90) "Each end has $b°. They still do not meet: lean them in." else if (!done) "Now they meet, at ${180 - 2 * b}°. Go on until the top is '$top°'." else "The top is $top°. The $rest° is 'shared' by the two ends: ${rest / 2}° each.", pad = { Line("$rest° ÷ 2 = ${rest / 2}°", shown = done); Tickets { Ticket("Lean in") { set(if (b - 10 < rest / 2 && b > rest / 2) rest / 2 else b - 10) }; Ticket("Lean out") { set(b + 10) }; Go("Go on", done, next) } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val tall = 50 * tanOf(rest / 2.0); val s = min(w * 0.40f / 100, (h - 76 * d) / tall.toFloat()); val o = Offset(w / 2, h - 42 * d); val held = remember { intArrayOf(1) }
        val geo = rememberGeo(); Canvas(Modifier.fillMaxSize().clipToBounds().testTag("lean").semantics { contentDescription = "A bar with a rope at each end. Each makes $b degrees with the bar. " + if (b >= 90) "The ropes never meet." else "They meet at ${180 - 2 * b} degrees." }.finger({ p -> held[0] = if (p.x < w / 2) -1 else 1; true }, { p, _ -> val e = o + Offset(held[0] * 50 * s, 0f); val q = p - e; if (q.getDistance() > 20 * d) set(Math.toDegrees(kotlin.math.atan2(-q.y.toDouble(), -held[0] * q.x.toDouble())).let { if (it < -90) it + 360 else it }.roundToInt()) })) { val u = density; val plot = plotAt(o, s, w, h); val l = P(-50, 0); val r = P(50, 0); val meet = if (b < 90) P(0.0, 50 * tanOf(b.toDouble())) else null; val reach = 400.0; val lt = meet?.takeIf { it.y < reach } ?: (l + P.polar(reach, b.toDouble())); val rt = meet?.takeIf { it.y < reach } ?: (r + P.polar(reach, 180.0 - b)); val col = if (done) Hue.same else if (b >= 90) Hue.bad else Hue.left
            corner(plot, r, l, lt, col, 2, size = 36.dp); corner(plot, l, r, rt, col, 2, size = 36.dp); if (meet != null) corner(plot, l, meet, r, Hue.odd, 1, size = 32.dp); rope(plot.at(l), plot.at(lt), u); rope(plot.at(r), plot.at(rt), u); plot.block(l, lt, 4 * u); plot.block(r, rt, 4 * u); signBar(plot.at(l), plot.at(r), u); plot.block(l, r, 8 * u); if (meet != null) clip(plot.at(meet), u)
            val tags = arrayListOf(inCorner("$b°", r, l, lt, color = Hue.ink, size = 19f, key = "l"), inCorner("$b°", l, r, rt, color = Hue.ink, size = 19f, key = "r")); val seen = meet != null && plot.at(meet).y > -6 * u; if (seen) tags += inCorner("${180 - 2 * b}°", l, meet, r, color = Hue.ink, size = 19f, key = "t"); names(plot, names, tags, paper = Hue.peach); if (meet != null && !seen) tag(geo, "↑ ${180 - 2 * b}°", Offset(o.x, 22 * u), u, size = 17f) } } }

/** one-answer: two equal ropes open and close. The same corner turns up in two places. They stop at 30° and 130°, beyond every place that counts, so the three numbers never crowd. */
@Composable
private fun TwoPlaces(stage: Stage, next: () -> Unit) { val x = remember { listOf(40, 50, 36, 70).random(stage.rng) }; var a by remember { mutableIntStateOf((180 - x) / 4 * 2) }; var found by remember { mutableStateOf(emptySet<Int>()) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val all = found.size == 2; val b = (180 - a) / 2.0
    fun set(to: Int) { val even = (to.coerceIn(30, 130) / 2) * 2; val now = if (abs(even - x) <= 2) x else if (abs(even - (180 - 2 * x)) <= 2) 180 - 2 * x else even; if (now == a) return; a = now; val w = if (now == x) 0 else if (now == 180 - 2 * x) 1 else return; buzz(); if (w !in found) { found = found + w; sounds.good() } }
    /** Five and five, but never past a catch. */
    fun step(by: Int) { val to = a + by; val stops = listOf(x, 180 - 2 * x).filter { (it - a) * (it - to) < 0 }; set(stops.minByOrNull { abs(it - a) } ?: to) }
    Fair(if (all) "$x° turned up 'twice': at the hook, and at both ends. Both are true." else if (found.isEmpty()) "Two equal ropes. Open or close them until a corner is '$x°'." else if (0 in found) "Caught at the 'hook'. Keep going: does $x° turn up somewhere else?" else "Caught at the 'ends'. Keep going: does $x° turn up somewhere else?", pad = { for (f in 0..1) Line(if (f == 0) "$x° at the hook: ${(180 - x) / 2}° and ${(180 - x) / 2}°" else "$x° at an end: $x° and ${180 - 2 * x}°", shown = f in found); Tickets { Ticket("Closer") { step(-10) }; Ticket("Wider") { step(10) }; Go("Go on", all, next) } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val s = min((w - 76 * d) / 182, (h - 100 * d) / 97); val hook = Offset(w / 2, 44 * d + 0.4f * (h - 100 * d - 97 * s).coerceAtLeast(0f))
        Canvas(Modifier.fillMaxSize().testTag("open").semantics { contentDescription = "Two equal ropes, $a degrees apart at the hook." }.finger({ true }, { p, _ -> val q = p - hook; set((2 * abs(Math.toDegrees(kotlin.math.atan2(q.x.toDouble(), q.y.toDouble())))).roundToInt()) })) { val u = density; val plot = plotAt(hook, s, w, h); val ps = listOf(P.O, P.polar(100.0, -90 - a / 2.0), P.polar(100.0, -90 + a / 2.0)); val o = ps.map(plot::at); beam(hook, u, plot); val top = a == x; val end = a == 180 - 2 * x
            corner(plot, ps[1], ps[0], ps[2], if (top) Hue.mark else Hue.odd, 1, size = 28.dp); for (i in 1..2) corner(plot, ps[0], ps[i], ps[3 - i], if (end) Hue.mark else Hue.same, 2, size = 24.dp); rope(o[1], o[0], u); rope(o[2], o[0], u); signBar(o[1], o[2], u, w = 11f, dot = false); clip(hook, u); for (i in 0..2) plot.block(ps[i], ps[(i + 1) % 3], 6 * u); marks(plot, ps[0], ps[1]); marks(plot, ps[0], ps[2])
            fun t(v: Double) = if (v == round(v)) "${v.toInt()}°" else "$v°"
                names(plot, names, listOf(inCorner("$a°", ps[1], ps[0], ps[2], color = Hue.ink, size = 17f, key = "a"), inCorner(t(b), ps[0], ps[1], ps[2], color = Hue.ink, size = 16f, key = "b"), inCorner(t(b), ps[0], ps[2], ps[1], color = Hue.ink, size = 16f, key = "c")), paper = Hue.peach) } } }

/** roof-only: a thread as long as one side swings to the other. It does not care which way up the sign lies. */
@Composable
private fun Threads(stage: Stage, next: () -> Unit) { var no by remember { mutableIntStateOf(0) }; var done by remember { mutableStateOf(false) }; var turn by remember { mutableFloatStateOf(0f) }; var glide by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake()
    // First a true one lying on its side, then one that stands like a roof but is not: its sides are 100 and 86.
    val ps = remember(no) { if (no == 0) { val p = iso(50.0, 100.0); val c = centroid(p); p.map { spin(it, c, -112.0) } } else bySides(100.0, 86.0, 74.0) }; val whole = angle(ps[1], ps[0], ps[2]); val hit = no == 0
    rememberFrames(true, awake) { dt -> if (glide) { turn = if (stage.still) 1f else min(1f, turn + dt * 0.9f); if (turn >= 1f) { glide = false; done = true; if (hit) sounds.good() else sounds.thud() } } }
    Fair(if (!done) (if (no == 0) "The thread is as long as AB. 'Swing' it onto AC: is AC the same?" else "This one stands like a roof. 'Swing' it: are two sides the same?") else if (hit) "It ends right at C: two sides the 'same', whichever way up." else "It ends past C: AC is shorter. Standing like a roof is 'not enough'.", pad = { Tickets { Ticket("Swing it", enabled = !done && !glide) { awake.stir(); glide = true }; Go(if (no == 0) "Another sign" else "Go on", done) { if (no == 0) { no = 1; done = false; turn = 0f } else next() } } }) {
        val pad = min(constraints.maxHeight, constraints.maxWidth) * 0.17f; val room = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val fit = remember(no, room) { Plot.fit(ps, room, pad) }; val way = turnBetween(fit.at(ps[1]) - fit.at(ps[0]), fit.at(ps[2]) - fit.at(ps[0]))
        Canvas(Modifier.fillMaxSize().testTag("thread").wakes(awake).semantics { contentDescription = "A thread from A, as long as side AB, turned ${(turn * 100).roundToInt()} hundredths of the way to side AC." }.finger({ !done }, { p, by -> val a = fit.at(ps[0]); if (!done && !glide) turn = (turn + (turnBetween(p - by - a, p - a) / way).toFloat()).coerceIn(0f, 1f) }, { _, tapped -> if (!done && !tapped && turn > 0.93f) glide = true })) { val u = density; val plot = Plot.fit(ps, size, pad); val o = ps.map(plot::at); sign(o, u, EDGES[if (no == 0) 1 else 3]); for (i in 0..2) plot.block(ps[i], ps[(i + 1) % 3], 3 * u); val l = plot.px(ps[0] far ps[1]); val dir = Math.toDegrees(kotlin.math.atan2((o[1] - o[0]).y, (o[1] - o[0]).x).toDouble()); drawArc(Hue.same.copy(alpha = 0.7f), dir.toFloat(), (way * turn).toFloat(), false, o[0] - Offset(l, l), Size(2 * l, 2 * l), style = Stroke(2.4f * u, pathEffect = dash(5 * u, 5 * u)))
            val end = o[0] - Offset.Zero + Offset(kotlin.math.cos(Math.toRadians(dir + way * turn)).toFloat(), sin(Math.toRadians(dir + way * turn)).toFloat()) * l; drawLine(Color.White, o[0], end, 6 * u, StrokeCap.Round); drawLine(Hue.same, o[0], end, 3.4f * u, StrokeCap.Round); drawCircle(Color.White, 10 * u, end); drawCircle(Hue.same, 7.6f * u, end); plot.ink.dot(end, 11 * u); if (done && hit) { marks(plot, ps[0], ps[1]); marks(plot, ps[0], ps[2]) }
            names(plot, names, "ABC".mapIndexed { i, c -> name("$c", ps[i]) }, paper = Hue.peach) }
        QuietSpot("The end of the thread", fit.at(ps[1]), enabled = !done) { awake.stir(); glide = true } } }

/** three-not-two: cover any one side of three equal ones. Two equal ones are still there. */
@Composable
private fun Cloth(next: () -> Unit) { var over by remember { mutableStateOf<Int?>(null) }; var tried by remember { mutableStateOf(emptySet<Int>()) }; val sounds = LocalSounds.current; val names = rememberNames(); val all = tried.size == 3; fun cover(i: Int) { over = i; tried = tried + i; sounds.pop() }
    Fair(if (over == null) "All three sides are 5 m. Cover one: are 'two' the same still left?" else if (!all) "${facing("ABC", over!!)} is covered: you still see 5 m and 5 m. Cover another side." else "Cover any: two the same are left. So three the same is 'also' two.", pad = { Tickets { for (i in listOf(2, 0, 1)) Ticket("Cover ${facing("ABC", i)}", on = over == i) { cover(i) } }; Go("Go on", all, next) }) {
        val room = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val ps = remember { val p = iso(60.0, 100.0); val c = centroid(p); p.map { spin(it, c, 17.0) } }; val pad = room.minDimension * 0.17f; val o = remember(room) { Plot.fit(ps, room, pad).let { f -> ps.map(f::at) } }
        Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = "Triangle ABC with three sides of 5 metres." + (over?.let { " A cloth covers side ${facing("ABC", it)}." } ?: "") }.finger({ true }, onUp = { p, tapped -> if (tapped) (0..2).minBy { gapTo(p, o[(it + 1) % 3], o[(it + 2) % 3]) }.let(::cover) })) { val u = density; val plot = Plot.fit(ps, size, pad); sign(o, u, EDGES[0]); for (i in 0..2) { val (x, y) = ends(ps, i); plot.block(x, y, 5 * u); if (over != null && over != i) { side(plot, x, y, Hue.same, 7.dp); marks(plot, x, y) } }
            over?.let { i -> val (x, y) = ends(ps, i); val a = plot.at(x); val b = plot.at(y); val e = (b - a) * 0.06f; drawLine(Color(0xFFB03A48), a + e, b - e, 34 * u, StrokeCap.Butt); drawLine(Color(0xFFF7D9C4), a + e, b - e, 34 * u, StrokeCap.Butt, dash(9 * u, 13 * u)); drawLine(Color(0xFFB03A48), a + e, b - e, 5 * u) }
            names(plot, names, (0..2).map { name("${"ABC"[it]}", ps[it]) } + (0..2).filter { it != over }.map { i -> val (x, y) = ends(ps, i); onSide("5 m", x, y, away = ps[i], key = "s$i") }, paper = Hue.peach) } } }

/** carry-over: a frame of three bars will not budge. A frame of four leans, and its corners change while its sides stay. */
@Composable
private fun Push(stage: Stage, next: () -> Unit) { var four by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(false) }; var deg by remember { mutableDoubleStateOf(90.0) }; var give by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake(); val leant = four && abs(deg - 90) >= 20; var saw by remember { mutableStateOf(false) }; if (leant) saw = true; val raw = remember { doubleArrayOf(90.0) }
    rememberFrames(!stage.still, awake) { dt -> if (!held && give != 0f) { give *= max(0f, 1 - 14 * dt); if (abs(give) < 0.05f) give = 0f } }
    fun push(by: Double) { awake.stir(); if (four) { val was = deg.toInt() / 10; raw[0] = (raw[0] - by).coerceIn(58.0, 122.0); deg = raw[0].let { if (abs(it - 90) < 1) 90.0 else it }; if (deg.toInt() / 10 != was) sounds.note(180.0 + deg, 40, 0.08f) } else { give = (give + by.toFloat() * 0.12f).coerceIn(-2.2f, 2.2f); if (!tried) { tried = true; sounds.thud() } } }
    val r = deg.roundToInt()
    Fair(if (!four) (if (!tried) "Three equal bars, a bolt at each corner. 'Push' the top sideways." else "It will not move. Three equal sides hold the corners at '60°' each.") else if (!saw) "Now 'four' bars of the same length, all corners 90°. Push again." else if (r == 90) "All 90° again. But four equal sides can 'lean', and then they are not." else "Four equal sides, but corners of '$r°' and '${180 - r}°'. They do 'not' match.", pad = { Tickets { Ticket("Push ◀", says = "Push to the left") { push(-8.0) }; Ticket("Push ▶", says = "Push to the right") { push(8.0) }; if (!four) Go("Four bars", tried) { four = true } else Go("Go on", saw, next) } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val s = min(if (four) (w - 44 * d) / 310 else (w - 120 * d) / 175, (h - 92 * d) / 150); val o = Offset(w / 2 - 75 * s, h - 46 * d)
        Canvas(Modifier.fillMaxSize().testTag("push").wakes(awake).semantics { contentDescription = if (four) "Four equal bars. The corners are $r and ${180 - r} degrees." else "Three equal bars. Each corner is 60 degrees." }.finger({ held = true; true }, { _, by -> push(by.x / (s * 2.4)) }, { _, _ -> held = false })) { val u = density; val plot = plotAt(o, s, w, h); val ps = if (four) lean(deg) else tri(60.0, 60.0, 150.0).let { (a, b, c) -> listOf(b, c, a) }; drawRect(Color(0xFF9C7347), Offset(0f, o.y + 14 * u), Size(w, h)); drawLine(Color(0xFF6FA84A), Offset(0f, o.y + 14 * u), Offset(w, o.y + 14 * u), 7 * u)
            for (i in ps.indices) corner(plot, ps[(i + 1) % ps.size], ps[i], ps[(i + ps.size - 1) % ps.size], if (!four) Hue.same else if (i % 2 == 0) Hue.left else Hue.right, if (!four || r == 90) 1 else 1 + i % 2, size = 34.dp)
            for (i in ps.indices) { val a = plot.at(ps[i]); val b = plot.at(ps[(i + 1) % ps.size]); val n = Offset(give * u * 2, 0f); signBar(if (ps[i].y > 1) a + n else a, if (ps[(i + 1) % ps.size].y > 1) b + n else b, u, dot = false, w = 12f); plot.block(ps[i], ps[(i + 1) % ps.size], 7 * u); marks(plot, ps[i], ps[(i + 1) % ps.size], color = Hue.ink) }
            val tags = ArrayList<Tag>(); for (i in ps.indices) tags += inCorner(if (!four) "60°" else if (i % 2 == 0) "$r°" else "${180 - r}°", ps[(i + 1) % ps.size], ps[i], ps[(i + ps.size - 1) % ps.size], color = Hue.ink, size = 18f, key = "p$i"); names(plot, names, tags, paper = Hue.peach) } } }
