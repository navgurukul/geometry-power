package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** For each wrong idea a scene of its own that breaks it, and then a new question the idea would get wrong. */
@Composable internal fun Mend(stage: Stage, bug: String) { var asked by remember { mutableStateOf(false) }; val on = { asked = true }
    if (asked) { val p = remember { trapFor(bug, stage.rng) }; Question(stage, p, "That is it", pose = bug != UPRIGHT) { stage.done() } }
    else when (bug) { UPRIGHT -> TurnThePage(stage, on); SIDES -> SidesTell(stage, on); TURNS -> LeaningBlades(stage, on); START -> RollOut(on); LAST -> LidWays(on); HALF_TURN -> WetInk(stage, on); ADDS -> Layers(stage, on); else -> EqualHalves(stage, on) } }

private fun angle(c: Offset, at: Offset) = -kotlin.math.atan2(at.y - c.y, at.x - c.x) * 180 / PI
private fun between(from: Double, to: Double) = norm(to - from).let { if (it > 180) it - 360 else it }

// ---- Equal halves are not matching halves ----

/** A leaning shape cut in two along a line. One half can be turned round onto the other, or folded over it: only the turn covers it. */
@Composable private fun EqualHalves(stage: Stage, after: () -> Unit) { var n by remember { mutableIntStateOf(0) }; val cut = remember { Cutout(stage.pose().pose(Shapes.tidy(Shapes.leaning(5.4, 62.0)).ps, stage.rng)) }; val lines = remember { listOf(cut.lines.first { it.spots.all { s -> s % 2 == 0 } }, cut.lines.first { it.spots.all { s -> s % 2 == 1 } }) }
    if (n >= 2) { LaunchedEffect(Unit) { after() }; return }
    key(n) { val l = lines[n]; val halves = remember { cut(cut.ps, l.a, l.b) }; var turned by remember { mutableDoubleStateOf(0.0) }; val fold = remember { Animatable(0f) }; var equal by remember { mutableStateOf(false) }; var folded by remember { mutableStateOf(false) }; val pens = rememberPens(); val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); var box by remember { mutableStateOf(IntSize.Zero) }; val dp = androidx.compose.ui.platform.LocalDensity.current.density; var last by remember { mutableStateOf<Double?>(null) }
        /** Round to the left or to the right: a half turn is the same both ways. */
        fun turn(to: Double) { val s = if (to < 0) -1.0 else 1.0; turned = if (abs(to * s - 180) < 9) 180.0 else to.coerceIn(-188.0, 188.0); if (turned == 180.0 && !equal) { equal = true; sound.good(); buzz() } }
        fun swing() { scope.launch { if (still) turn(180.0) else Animatable(turned.toFloat()).animateTo(180f, tween(900)) { turn(value.toDouble()) } } }
        fun over() { scope.launch { turned = 0.0; if (still) fold.snapTo(1f) else fold.animateTo(1f, tween(900)); folded = true; sound.thud() } }
        BenchRoom(if (folded) "'Folded', the same half sticks out: equal is not enough." else if (equal) "Turned round, it covers the other half exactly: the halves are 'equal'." else if (n == 0) "Cut on this line: are the two pieces 'equal'?" else "Now cut it across the middles: are these two 'equal'?", if (folded) "It matches by 'turning', not by folding." else if (equal) "Now fold it over the same line instead." else "Drag the loose half round onto the other.", pad = { if (folded) MainButton(if (n == 0) "Another line" else "Now a new one", { n++ }) else if (equal) MainButton("Fold it instead", { over() }) else QuietButton("Turn it for me", { swing() }) }) {
            Canvas(Modifier.square().onSizeChanged { box = it }.testTag("halves").semantics { contentDescription = "A shape in two halves, one turned ${turned.roundToInt()} degrees" }.finger(onDown = { at -> val c = roundPlot(cut, Size(box.width.toFloat(), box.height.toFloat()), 26 * dp).at(cut.middle); last = angle(c, at); !equal }, onMove = { at, _ -> val c = roundPlot(cut, Size(box.width.toFloat(), box.height.toFloat()), 26 * dp).at(cut.middle); val a = angle(c, at); last?.let { if (turned != 180.0) turn(turned + between(it, a)) }; last = a })) {
                bench(); val p = roundPlot(cut, size, 26 * density); val f = fold.value; with(pens) { outline(p, cut.ps, Cut.pencil, dash = true)
                    if (f > 0f) { folded(p, cut.ps, l.a, l.b, halves.first.maxBy { (l.b - l.a) cross (it - l.a) }, f); if (f > 0.99f) crease(p, cut.ps, l.a, l.b, false) }
                    else { paper(p, halves.first); val gap = if (turned == 0.0) (l.b - l.a).unit.left * -0.22 else P.O; paper(p, halves.second.map { spin(it, cut.middle, turned) + gap }, lift = if (turned == 180.0) 2f else 7f, faint = if (turned == 180.0) 0.86f else 1f); if (turned == 180.0) outline(p, halves.first, Color.White, 2.5.dp) } } } } } }

// ---- A fold line need not stand up ----

/** A page with a square on it that sits askew. Each line shows itself when the page is turned so that it stands up; and it stays when the page goes on turning. */
@Composable private fun TurnThePage(stage: Stage, after: () -> Unit) { val cut = remember { Shapes.tidy(regular(4, from = 45.0)).let { c -> Cutout(c.ps.map { spin(it, c.middle, 21.0) }) } }; val found = remember { mutableStateListOf<Int>() }; var deg by remember { mutableDoubleStateOf(0.0) }; var free by remember { mutableDoubleStateOf(0.0) }; val pens = rememberPens(); val buzz = rememberBuzz(); val sound = LocalSounds.current; val still = LocalStill.current; var box by remember { mutableStateOf(IntSize.Zero) }; var last by remember { mutableStateOf<Double?>(null) }; val scope = rememberCoroutineScope(); val folds = cut.folds
    fun off(i: Int, d: Double) = norm((folds[i].second - folds[i].first).dir + d - 90).let { val k = it % 180; if (k > 90) k - 180 else k }
    fun turn(by: Double) { free += by; val i = folds.indices.minBy { abs(off(it, free)) }; val o = off(i, free); if (abs(o) < 4) { deg = free - o; if (i !in found) { found += i; buzz(); sound.pop() } } else deg = free }
    fun step() { val i = folds.indices.filter { it !in found }.ifEmpty { folds.indices.toList() }.minBy { norm(off(it, free)).let { d -> val k = d % 180; k } }; val by = -(norm(off(i, free)) % 180); if (still) turn(by) else scope.launch { var done = 0f; Animatable(0f).animateTo(by.toFloat(), tween(700)) { turn((value - done).toDouble()); done = value } } }
    val all = found.size == folds.size; val up = folds.indices.firstOrNull { abs(off(it, deg)) < 0.01 }
    BenchRoom(if (all) "Four 'fold lines', and they were in the paper before you turned it." else if (found.isEmpty()) "No fold line stands upright here: turn the page and look again." else "There is one: it was there all along, only leaning.", if (all) "Turn it back: they all come too." else if (found.isEmpty()) "Drag the page round, like a wheel." else "${found.size} so far: keep turning.", pad = { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (!all) QuietButton("Turn it for me", { step() }) else MainButton("Now a new one", after) } }) {
        Canvas(Modifier.square().onSizeChanged { box = it }.testTag("page").semantics { contentDescription = "A page with a square, turned ${norm(deg).roundToInt()} degrees. ${found.size} fold lines found" }.finger(onDown = { at -> last = angle(Offset(box.width / 2f, box.height / 2f), at); true }, onMove = { at, _ -> val a = angle(Offset(box.width / 2f, box.height / 2f), at); last?.let { turn(between(it, a)) }; last = a })) {
            mat(); val half = size.minDimension * 0.335f; rotate(-deg.toFloat()) { drawRoundRect(Cut.shade.copy(alpha = 0.3f), center - Offset(half, half) + Offset(2f, 4f) * density, Size(2 * half, 2 * half), CornerRadius(6 * density)); drawRoundRect(Cut.sheet, center - Offset(half, half), Size(2 * half, 2 * half), CornerRadius(6 * density)); for (i in 1..5) drawLine(Cut.blue.copy(alpha = 0.13f), Offset(center.x - half, center.y - half + 2 * half * i / 6), Offset(center.x + half, center.y - half + 2 * half * i / 6), 1.4f * density) }
            val p = Plot.fit(Span(cut.middle - P(8.4, 8.4), cut.middle + P(8.4, 8.4)), size, 0f); val ps = cut.ps.map { spin(it, cut.middle, deg) }
            with(pens) { paper(p, ps); for (i in found) { val (a, b) = folds[i]; crease(p, ps, spin(a, cut.middle, deg), spin(b, cut.middle, deg), true) } }
            drawLine(Color.White.copy(alpha = if (up != null) 1f else 0.7f), Offset(center.x, 8 * density), Offset(center.x, center.y - half * 1.2f), 3 * density, StrokeCap.Round); drawLine(Color.White.copy(alpha = if (up != null) 1f else 0.7f), Offset(center.x, size.height - 8 * density), Offset(center.x, center.y + half * 1.2f), 3 * density, StrokeCap.Round) } } }

// ---- Sides are not fold lines ----

/** Every line of a triangle, then of an oblong, folded one after the other. */
@Composable private fun SidesTell(stage: Stage, after: () -> Unit) { var n by remember { mutableIntStateOf(0) }; val shapes = remember { listOf(Shapes.tidy(listOf(P(-3.2, -3.4), P(3.2, -3.4), P(0, 4.4))), Shapes.tidy(listOf(P(-5, -3), P(5, -3), P(5, 3), P(-5, 3)))).map { it.posed(stage.pose(), stage.rng) } }
    if (n >= shapes.size) { LaunchedEffect(Unit) { after() }; return }
    key(n) { val cut = shapes[n]; val tried = remember { mutableStateListOf<Int>() }; val last = tried.lastOrNull(); var now by remember { mutableStateOf<Int?>(null) }; val all = tried.size == cut.lines.size; val good = tried.count { cut.lines[it].folds }
        BenchRoom(if (all) "${cut.n} sides, but only $good ${if (good == 1) "'fold line'" else "'fold lines'"}." else if (last == null) (if (n == 0) "3 sides: does each one have its own 'fold line'?" else "4 sides: try every line of this one too.") else if (cut.lines[now ?: last].folds) "This one matches: nothing sticks out." else "This one does not: " + over(cut, cut.lines[now ?: last]).say.replaceFirstChar { it.lowercase() }, if (all) (if (n == 0) "Only equal sides can swap places in a fold." else "A long side cannot cover a short one.") else "Tap the rim to fold there.", pad = { if (all) MainButton(if (n == 0) "Now four sides" else "Now a new one", { n++ }) else QuietButton("Fold the next one", { now = cut.lines.indices.first { it !in tried } }) }) {
            RimBench(cut, emptyList(), {}, Modifier.square(), done = true, first = now, known = tried.toList()) { i -> now = i; if (i !in tried) tried += i } } } }

// ---- Turning is not folding ----

/** A fan in its hole. It turns home three times; flipped, its blades lean the other way and it never drops. */
@Composable private fun LeaningBlades(stage: Stage, after: () -> Unit) { val cut = remember { Shapes.tidy(Shapes.fan(3)).posed(stage.pose(), stage.rng) }
    Holes(cut, "A fan. How many ways does it drop into its hole?", { u, d -> if (d != null) "Flipped, its blades lean the other way, so it never drops in: no 'fold line'." else if (u != null) "It 'turns' home $u times." else null }, "Now a new one", "To fold, it must also fit back side up.") { _, _ -> after() } }

// ---- The last notch is the first ----

/** Every drop prints a mark on a paper tape. Then the ends of the tape are joined, and the last mark lies on the first. */
@Composable private fun RollOut(after: () -> Unit) { val cut = remember { Shapes.tidy(Shapes.star(5)) }; val t = remember { Turning(cut) }; val h = rememberHand(t); var far by remember { mutableDoubleStateOf(0.0) }; val curl = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; val set = rememberGeo(); LaunchedEffect(t.deg) { if (abs(t.deg) > far) far = abs(t.deg).coerceAtMost(360.0) }; val step = 360.0 / cut.up; val whole = remember { Path() }; val tape = remember { Path() }; val marks = (far / step + 1e-6).toInt() + 1; val end = marks > cut.up; val joined = curl.value > 0.99f
    BenchRoom(if (joined) "Mark 6 is mark 1 again, so it fits 5 ways, not 6." else if (end) "Six marks on the tape: is each one a different way?" else "Turn the star once round: each time it drops in, the tape gets a mark.", if (joined) "A full turn brings you back to mark 1." else if (end) "Join the ends, as a full turn does." else "It lies in its hole now: that is mark 1.", pad = { if (joined) MainButton("Now a new one", after) else if (end) MainButton("Join the ends", { scope.launch { if (still) curl.snapTo(1f) else curl.animateTo(1f, tween(1500)); sound.good() } }) else TurnKeys(h) { val d = t.deg; val on = if (d < 0) -360 - d else 360 - d; h.by(on, (3200 * abs(on) / 360).toInt()) } }) {
        HoleBench(h, Modifier.fillMaxWidth().tall(250, 1.15f), ring = false, active = !end)
        Canvas(Modifier.fillMaxWidth().tall(170).testTag("tape").semantics { contentDescription = "A tape with $marks marks" + if (joined) ", its ends joined" else "" }) { mat(); val long = size.width - 52 * density; val k = curl.value; val full = min(long, (size.height - 58 * density) * PI.toFloat()); val l = long + (full - long) * k; val turn = 2 * PI * k
            fun at(s: Double): Pair<Offset, Offset> { if (k < 0.004f) return Offset(center.x - l / 2 + (l * s).toFloat(), center.y) to Offset(0f, -1f); val r = l / turn; val a = (s - 0.5) * turn; val top = center.y - (r * (1 - cos(PI * k)) / 2).toFloat(); return Offset(center.x + (r * sin(a)).toFloat(), top + (r * (1 - cos(a))).toFloat()) to Offset(sin(a).toFloat(), -cos(a).toFloat()) }
            whole.rewind(); tape.rewind(); for (i in 0..60) at(i / 60.0).first.let { if (i == 0) whole.moveTo(it.x, it.y) else whole.lineTo(it.x, it.y) }; if (far < 360) drawPath(whole, Color.White.copy(alpha = 0.16f), style = Stroke(26 * density)); for (i in 0..60) at(maxOf(far, 9.0) / 360 * i / 60).first.let { if (i == 0) tape.moveTo(it.x, it.y) else tape.lineTo(it.x, it.y) }; drawPath(tape, Cut.shade.copy(alpha = 0.4f), style = Stroke(29 * density)); drawPath(tape, Cut.sheet, style = Stroke(26 * density))
            for (i in 0 until marks) { val (o, u) = at(i * step / 360); drawLine(Cut.blueDeep, o - u * (12 * density), o + u * (12 * density), 4 * density, StrokeCap.Round); val first = i == 0; val out = if (k > 0.5f && i == cut.up) -28f else 26f; val tone = if (first || i == cut.up) Color(0xFFFFD08A) else Color.White; geo(set, "${i + 1}", o + u * (out * density), display(18.sp, tone)) } } } }

// ---- The way it lies now is one of the ways ----

/** A tin's lid with a dot in one corner. Each way it goes on is a different picture, and the one it started with is a picture too. */
@Composable private fun LidWays(after: () -> Unit) { val cut = remember { Shapes.tidy(regular(4, from = 45.0)) }; val t = remember { Turning(cut) }; val h = rememberHand(t); val set = rememberGeo(); val pens = rememberPens(); val n = t.ups.size; val all = t.upKnown
    BenchRoom(if (all) "Four pictures, so four ways: the first one counts too." else if (n == 1) "Turn this lid once round, and collect every way it goes on." else "$n pictures so far.", if (all) "How it lay at first is one of the ways." else if (n == 1) "Picture 1 is how it lies now." else "Turn it all the way round.", pad = { if (all) MainButton("Now a new one", after) else TurnKeys(h) }) {
        HoleBench(h, Modifier.fillMaxWidth().tall(290, 1.1f), ring = false, active = !all)
        Canvas(Modifier.fillMaxWidth().tall(112, 1.2f).testTag("pictures").semantics { contentDescription = "$n pictures of the lid" }) { mat(); val w = size.width / 4; for (i in 0..3) { val side = min(w - 14 * density, size.height - 34 * density); val c = Offset(w * (i + 0.5f), size.height / 2 - 8 * density); val r = Rect(c - Offset(side / 2, side / 2), Size(side, side)); drawRoundRect(if (i < n) Cut.sheet else Cut.matLine, r.topLeft, r.size, CornerRadius(5 * density))
            if (i < n) { val p = Plot(r, Span(cut.middle - P(6.2, 6.2), cut.middle + P(6.2, 6.2))); val ps = cut.ps.map { spin(it, cut.middle, t.cut.fits(false)[t.ups[i]]) }; with(pens) { paper(p, ps) }; val o = p.at(ps[t.mark] + (cut.middle - ps[t.mark]) * 0.28); drawCircle(Color.White, 6 * density, o); drawCircle(Ella.ink, 3.8f * density, o) }
            geo(set, "${i + 1}", Offset(c.x, size.height - 14 * density), sans(16.sp, if (i < n) Color.White else Color.White.copy(alpha = 0.45f), androidx.compose.ui.text.font.FontWeight.Bold)) } } } }
