package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Paper with one or more things on it that a finger can pull. [pulls]: what can be pulled, where it is, and what happens to it. */
internal class Pull(val says: String, val at: P, val go: (P) -> Unit)
@Composable internal fun Hands(says: String, step: Any?, pulls: List<Pull>, tags: () -> List<Tag>, draw: DrawScope.(Plot) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }; val names = rememberNames(); val held = remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    Box(Modifier.fillMaxSize().testTag("hands").fingerFor(step, { o -> val i = pulls.indices.minByOrNull { (plot.at(pulls[it].at) - o).getDistance() }; val far = i?.let { plot.at(pulls[it].at) - o }; if (i != null && far!!.getDistance() < 52 * dp) { held.value = i to far; true } else { held.value = null; false } }, { o, _ -> held.value?.let { (i, off) -> pulls.getOrNull(i)?.go?.invoke(plot.back(o + off)) } })) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }) { plot.ink.clear(); paper(paperRect()); draw(plot); for (p in pulls) { val c = plot.at(p.at); drawCircle(Hue.brass.copy(alpha = 0.22f), 22 * dp, c); drawCircle(Hue.brassDark.copy(alpha = 0.7f), 22 * dp, c, style = Stroke(1.6f * dp)); plot.ink.dot(c, 22 * dp) }; names(plot, names, tags(), paper = Hue.paper) }
        for (p in pulls) QuietSpot(p.says, plot.at(p.at)) { } } }

/** The experience that breaks one wrong rule, then a fresh question where that rule would show. */
@Composable internal fun Mend(stage: Stage, bug: String) { var keep by remember { mutableStateOf<Keepsake?>(null) }; val q = remember { Make.forBug(stage.rng, bug, stage.world) }; val k = keep; val end = { x: Keepsake -> keep = x }
    if (k != null) Question(stage, q, "Finish") { _, _ -> stage.done(k) } else when (bug) { Bug.EYE -> EyeAndArcs(stage, end); Bug.CROSS -> AllRound(stage, end); Bug.ENDS -> FairPins(stage, end); Bug.FAR -> LongerArm(stage, end); Bug.HALVERS -> FairToWhom(stage, end); Bug.MEET -> TooShort(stage, end); Bug.CHANGE -> OneAlone(stage, end); else -> AnyWidth(stage, end) } }

// ------------------------------------------------------------------ by-eye: pull B, and see which C comes along

@Composable private fun EyeAndArcs(stage: Stage, end: (Keepsake) -> Unit) { val w = remember { posed(stage, Make.gap(116.0)).window }; val a = w["A"]; var b by remember { mutableStateOf(w["B"]) }; val b0 = w["B"]; val c0 = remember { meet(Circle(a, a far b0), Circle(b0, a far b0)).first() }; val c = meet(Circle(a, a far b), Circle(b, a far b)).first(); val sounds = LocalSounds.current; val far = (b far b0) > 34; var seen by remember { mutableStateOf(false) }
    LaunchedEffect(far) { if (far && !seen) { seen = true; sounds.good() } }
    fun pull(p: P) { val v = p - a; val l = v.len.coerceIn(62.0, 168.0); val q = a + v.unit * l; val on = meet(Circle(a, l), Circle(q, l)).first(); if (listOf(q, on).all { it.x in 14.0..314.0 && it.y in 14.0..314.0 }) b = q }
    Place(if (!seen) "One dot is 'by eye', one by swings. Pull B: which follows?" else "The arcs 'moved with' B. The dot by eye did not.", "", high = 72, pad = { Reach { Pick("Move B", tight = true) { val u = b0 - a; val turns = listOf(24.0 to 1.3, -30.0 to 0.7, 40.0 to 0.9, -14.0 to 1.2); val i = turns.indexOfFirst { (t, k) -> (a + P.polar(u.len * k, u.dir + t)).near(b, 1.0) }; for (j in 1..4) { val (t, k) = turns[(i + j) % 4]; val was = b; pull(a + P.polar(u.len * k, u.dir + t)); if (b != was) break } }; Go("Go on", seen) { end(Keepsake("A mark needs a reason, not a good look. Then it still fits when things move.", "AC = AB, BC = AB", "You pulled B, and only the C made by arcs came along.")) } } }) {
        Hands("Marks A and B, a dot put by eye and a crossing of two arcs", 0, listOf(Pull("Mark B", b, ::pull)), { listOf(name("A", a, Hue.ink), name("B", b, Hue.ink)) + if ((c far c0) > 26) listOf(near("by eye", c0, 90.0, Hue.miss, 15f), near("by arcs", c, 90.0, Hue.lath, 15f)) else listOf(near("both dots", c, 90.0, Hue.ink, 15f)) }) { plot -> val ok = (c far c0) < 1e-6
            star(plot.at(a), plot.at(b), plot.at(c), 0.166f, stone = Hue.glow.copy(alpha = 0.45f), light = Hue.paper); if (!ok) { side(plot, a, c0, Hue.miss, 2.dp, dash = true); side(plot, b, c0, Hue.miss, 2.dp, dash = true) }
            for ((p, col) in listOf(a to Hue.one, b to Hue.two)) swung(plot, Circle(p, a far b), (c - p).dir - 18, 36.0, col); side(plot, a, b, Hue.ink, 3.dp); side(plot, a, c, Hue.lath, 2.4.dp); side(plot, b, c, Hue.lath, 2.4.dp); for ((x, y) in listOf(a to b, a to c, b to c)) equalTick(plot, x, y, 1, Hue.ink)
            found(plot, c, Hue.lath, r = 7f); drawCircle(Hue.miss, 4f * density, plot.at(c0)); mark(plot, a); mark(plot, b) } } }

// ------------------------------------------------------------------ only-the-cross: every place on the way round

@Composable private fun AllRound(stage: Stage, end: (Keepsake) -> Unit) { val t = remember { Make.arc(stage.rng, short = true, crowded = false).task as Task.Arc }; val c = t.dots.getValue("C"); val from = (c - t.a).dir; var sum by remember { mutableDoubleStateOf(0.0) }; var lo by remember { mutableDoubleStateOf(0.0) }; var hi by remember { mutableDoubleStateOf(0.0) }; var hit by remember { mutableStateOf(setOf("C")) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val all = remember { t.dots.filter { abs((it.value far t.a) - t.r) < 1e-6 }.keys }; val round = hi - lo >= 356
    fun turn(by: Double) { for (i in 1..max(1, (abs(by) / 3).toInt())) { sum += by / max(1, (abs(by) / 3).toInt()); lo = min(lo, sum); hi = max(hi, sum) }; for (n in all) if (n !in hit) { val d = short((t.dots.getValue(n) - t.a).dir - from); if (listOf(d, d + 360, d - 360).any { it in lo - 1..hi + 1 }) { hit = hit + n; buzz(); sounds.note(660.0) } } }
    Place(if (!round) "Pull the pencil 'all the way' round: which dots will it pass?" else "It passed ${both(all)}. C is only 'one' of the places that far from A.", if (round) "" else if (hit.size > 1) "${both(hit)}: all one opening from A." else "", high = 72, pad = { Reach { if (!round) Pick("Swing on", tight = true) { turn(60.0) }; Go("Go on", round) { end(Keepsake("Every place on an arc is one opening from its pin, not just the crossing.", all.sorted().joinToString(" = ") { "A$it" }, "One swing passed ${both(all)}.")) } } }) {
        val tip = t.a + P.polar(t.r, from + sum); Hands("A compass on A, open as far as C, with dots about it", round, if (round) emptyList() else listOf(Pull("The pencil", tip) { p -> turn(short((p - t.a).dir - (from + sum))) }), { listOf(name("A", t.a, Hue.ink)) + t.dots.map { (n, p) -> name(n, p, if (n in hit) Hue.one else Hue.ink) } }) { plot ->
            if (hi > lo) swung(plot, Circle(t.a, t.r), from + lo, min(360.0, hi - lo), Hue.one, width = 3.2.dp); for (n in hit) { drawCircle(Hue.glow.copy(alpha = 0.75f), 15 * density, plot.at(t.dots.getValue(n))); if (round) side(plot, t.a, t.dots.getValue(n), Hue.one.copy(alpha = 0.6f), 2.dp) }
            compass(plot.at(t.a), plot.at(tip), true, pencil = Hue.one, grip = false, plot = plot); mark(plot, t.a); for ((n, p) in t.dots) mark(plot, p, if (n in hit) Hue.one else Hue.ink, big = false) } } }

// ------------------------------------------------------------------ the three corner rules

private class Arms(val o: P, val u: P, val v: P, val l: Double, val s: Double) { val x get() = o + u * l; val y get() = o + v * s; val half get() = (u + v).unit }
@Composable private fun arms(stage: Stage, deg: Double, l: Double, s: Double) = remember { val w = posed(stage, Make.corner(deg, l, s, stage.rng.nextBoolean())).window; val long = if ((w["X"] far w["O"]) > (w["Y"] far w["O"])) "X" else "Y"; val o = w["O"]; Arms(o, (w[long] - o).unit, (w[if (long == "X") "Y" else "X"] - o).unit, l, s) }
private fun DrawScope.corner2(plot: Plot, a: Arms, x: P = a.x, y: P = a.y) { side(plot, a.o, x, Hue.ink, 3.4.dp); side(plot, a.o, y, Hue.ink, 3.4.dp) }
/** Where a fold along the line from O through [t] puts the long arm. */
private fun DrawScope.foldedArm(plot: Plot, a: Arms, t: P, x: P) { val f = flip(x, a.o, t); val ok = abs(short((f - a.o).dir - a.v.dir)) < 0.05; side(plot, a.o, f, if (ok) Hue.good else Hue.miss, 3.dp, dash = true); area(plot, listOf(a.o, a.o + (f - a.o).unit * 70.0, a.o + a.v * 70.0), (if (ok) Hue.good else Hue.miss).copy(alpha = 0.22f)) }

/** arm-ends: slide the far pin in along its arm until the line folds one arm onto the other. */
@Composable private fun FairPins(stage: Stage, end: (Keepsake) -> Unit) { val a = arms(stage, 58.0, 196.0, 96.0); var l by remember { mutableDoubleStateOf(a.l) }; val p = a.o + a.u * l; val y = a.y; val ok = l == a.s; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val r = 0.86 * (a.x far a.y); val c = meet(Circle(p, r), Circle(y, r)).maxBy { it far a.o }
    fun pull(q: P) { val v = ((q - a.o) dot a.u).coerceIn(52.0, a.l); val was = l; l = if (abs(v - a.s) < 5) a.s else v; if (l == a.s && was != l) { buzz(); sounds.good() } }
    Place(if (!ok) "Slide the 'far' pin until the fold fits." else "Now both pins are 'equally far' from O, so they are fair.", if (ok) "Where the arms end did not matter." else "Dashed: the arm, folded over.", high = 72, pad = { Reach { if (!ok) Pick("Slide the pin in", tight = true) { val n = l - 25.0; pull(a.o + a.u * (if (l > a.s && n < a.s + 6) a.s else n)) }; Go("Go on", ok) { end(Keepsake("Pins for halving a corner must be equally far from O. Swing from O first: it finds them.", "OP = OQ, then PR = QR", "You slid a pin until the fold fitted: both were as far from O.")) } } }) {
        Hands("A corner at O with a long and a short arm. Two equal swings, from a pin on each arm", ok, if (ok) emptyList() else listOf(Pull("The pin on the long arm", p, ::pull)), { listOf(name("O", a.o, Hue.ink), name("P", p, Hue.one), name("Q", y, Hue.two), name("R", c, Hue.lath)) }) { plot -> if (ok) swung(plot, Circle(a.o, a.s), min(a.u.dir, a.v.dir).let { _ -> val d = short(a.v.dir - a.u.dir); if (d > 0) a.u.dir - 9 else a.v.dir - 9 }, 58.0 + 18, Hue.ink, width = 2.4.dp)
            foldedArm(plot, a, c, a.x); corner2(plot, a); for ((q, col) in listOf(p to Hue.one, y to Hue.two)) swung(plot, Circle(q, r), (c - q).dir - 18, 36.0, col); run(plot, a.o, c, paperRect(), Hue.lath, 3.dp); mark(plot, a.o); mark(plot, p, Hue.one); mark(plot, y, Hue.two); found(plot, c) } } }

/** far-side-middle: the corner stays as it is, only an arm grows, and yet that line moves. */
@Composable private fun LongerArm(stage: Stage, end: (Keepsake) -> Unit) { val a = arms(stage, 62.0, 200.0, 98.0); var l by remember { mutableDoubleStateOf(98.0) }; var seen by remember { mutableDoubleStateOf(98.0) }; val x = a.o + a.u * l; val m = mid(x, a.y); val sounds = LocalSounds.current; val done = seen > 170; var said by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(done) { if (done) sounds.pop() }
    fun pull(q: P) { l = ((q - a.o) dot a.u).coerceIn(70.0, a.l); seen = max(seen, l) }
    val say = if (seen < 104) "Two lines lie 'together'. Pull X out: which one moves?" else if (!done) "The dashed line follows the 'middle' of XY: pull on." else if (said == null) "Only an arm grew. Did the 'corner' at O change?" else if (said == true) "The corner stayed and the dashed line 'moved'. So it is no halving line." else "Both arms still 'point' the same way. Only the dashed line moved."
    Place(say, if (seen >= 104 && !done) "The other line has two 'fair' marks." else "", high = 72, pad = { Reach { if (!done) Pick("Pull X out", tight = true) { pull(a.o + a.u * (l + 28)) } else if (said == null) { Pick("Yes") { said = false }; Pick("No, only the line") { said = true; sounds.good() } } else Go("Go on") { end(Keepsake("The middle of the far side is fair to X and Y. The halving line must be fair to the two arms.", "OP = OQ, PR = QR", "One arm grew, the corner stayed, and the line to the middle still moved.")) } } }) {
        Hands("A corner at O, the line to the middle of XY, and the true halving line", done && said != null, if (said != null) emptyList() else listOf(Pull("Mark X", x, ::pull)), { listOf(name("O", a.o, Hue.ink), name("X", x, Hue.ink), name("Y", a.y, Hue.ink)) }) { plot -> val r = paperRect(); side(plot, x, a.y, Hue.soft, 2.4.dp); equalTick(plot, x, m, 1, Hue.soft); equalTick(plot, m, a.y, 1, Hue.soft)
            for (d in listOf(a.u, a.v)) swung(plot, Circle(a.o, 62.0), d.dir - 9, 18.0, Hue.ink, width = 2.dp); val p = a.o + a.u * 62.0; val q = a.o + a.v * 62.0; val c = meet(Circle(p, 62.0), Circle(q, 62.0)).maxBy { it far a.o }; for (e in listOf(p, q)) swung(plot, Circle(e, 62.0), (c - e).dir - 14, 28.0, Hue.ink, width = 2.dp)
            run(plot, a.o, a.o + a.half * 100.0, r, Hue.lath, 3.dp); run(plot, a.o, m, r, Hue.miss, 3.dp, dash = true); corner2(plot, a, x); mark(plot, a.o); mark(plot, x); mark(plot, a.y); found(plot, m, Hue.miss) } } }

/** two-halvers: the crossing of the arms' halving lines is as far from O, X and Y. What about the arms? */
@Composable private fun FairToWhom(stage: Stage, end: (Keepsake) -> Unit) { val a = arms(stage, 64.0, 176.0, 92.0); val t0 = remember { val m = mid(a.o, a.x); val n = mid(a.o, a.y); meet(m, m + a.u.left, n, n + a.v.left)!! }; var t by remember { mutableStateOf(t0) }; var part by remember { mutableIntStateOf(0) }; val run by rememberRun(if (part >= 1) 1 else null, stage.still, 1500); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val fx = foot(t, a.o, a.x); val fy = foot(t, a.o, a.y); val dx = t far fx; val dy = t far fy; val ok = part == 2 && abs(dx - dy) < 1e-6
    fun pull(p: P) { val q = SHEET.keep(p); val on = a.o + a.half * ((q - a.o) dot a.half); val was = ok; t = if ((on far q) < 7 && ((q - a.o) dot a.half) > 40) on else q; if (!was && abs((t far foot(t, a.o, a.x)) - (t far foot(t, a.o, a.y))) < 1e-6) { buzz(); sounds.good() } }
    val say = when (part) { 0 -> "Halving both 'arms' gave T. Swing from T, through O."; 1 -> "T is fair to O, X and Y. But 'fold' along OT, and the arms miss."; else -> if (!ok) "The green gaps go to the 'arms'. Pull T until they are equal." else "Now T is fair to both 'arms', and the fold fits." }
    Place(say, "", high = 72, pad = { Reach { when (part) { 0 -> Go("Swing from T") { part = 1 }; 1 -> Go("Move T") { part = 2 }; else -> { if (!ok) Pick("Pull T in", tight = true) { val on = a.o + a.half * max(80.0, (t - a.o) dot a.half); val v = on - t; pull(if (v.len < 30) on else t + v * 0.5) }; Go("Go on", ok) { end(Keepsake("The halving line of a corner holds the places fair to its two arms, not to their ends.", "T to OX = T to OY", "You pulled T until its two gaps to the arms were equal.")) } } } } }) {
        Hands("A corner at O, and the mark T", part to ok, if (part == 2 && !ok) listOf(Pull("Mark T", t, ::pull)) else emptyList(), { listOf(name("O", a.o, Hue.ink), name("X", a.x, Hue.ink), name("Y", a.y, Hue.ink), name("T", t, Hue.lath)) }) { plot -> val r = paperRect()
            if (part < 2) { for ((e, col) in listOf(a.x to Hue.one, a.y to Hue.two)) { val m = mid(a.o, e); run(plot, m, m + (e - a.o).left, r, col.copy(alpha = 0.45f), 2.dp) }; if (run > 0) swung(plot, Circle(t, t far a.o), (a.o - t).dir, 360.0 * part(run, 0f, 0.8f), Hue.brassDark, width = 3.dp) }
            if (part >= 1 && run > 0.85f) { foldedArm(plot, a, t, a.x); run(plot, a.o, t, r, Hue.lath, 3.dp) }; corner2(plot, a); if (part == 2) { for ((f, d) in listOf(fx to a.u, fy to a.v)) { side(plot, t, f, Hue.good, 4.dp); val n = (t - f).unit * 8.0; side(plot, f + n, f + n + d * 8.0, Hue.good, 1.6.dp); side(plot, f + n + d * 8.0, f + d * 8.0, Hue.good, 1.6.dp) } }
            mark(plot, a.o); mark(plot, a.x); mark(plot, a.y); found(plot, t); if (part == 0) compass(plot.at(t), plot.at(a.o), true, grip = false, plot = plot) } } }

// ------------------------------------------------------------------ the three rules about two swings

/** Both openings as rods along the gap, so that it shows whether they reach. */
private fun DrawScope.rodsAlong(plot: Plot, t: Twins) { val n = -t.up * 13.0; for ((s, e, c) in listOf(Triple(t.a + n, t.a + n + t.u * t.r1, Hue.one), Triple(t.b + n * 1.9, t.b + n * 1.9 - t.u * t.r2, Hue.two))) { drawLine(c, plot.at(s), plot.at(e), 8 * density, StrokeCap.Round); plot.ink.line(plot.at(s), plot.at(e), 5 * density) } }

/** always-meet: close the legs until the arcs lose each other. */
@Composable private fun TooShort(stage: Stage, end: (Keepsake) -> Unit) { val t = remember { Twins(posed(stage, Make.gap(150.0)).window, 0.78) }; var part by remember { mutableIntStateOf(0) }; val apart = t.ps.isEmpty(); val sounds = LocalSounds.current; LaunchedEffect(apart, t.kiss) { if (part == 0 && apart) { part = 1; sounds.thud() } else if (part == 1 && t.kiss) { part = 2; sounds.good() } }
    Place(when (part) { 0 -> "Two equal swings. Make them 'never' meet."; 1 -> "Along AB, the openings leave a 'hole'. Now make them 'just' touch."; else -> "End to end they fill AB exactly. Each must be 'half' the gap, or more." }, "", high = 72, pad = { Reach { if (part < 2) Openers(t) else Go("Go on") { end(Keepsake("Two equal swings meet only when the opening is at least half the gap.", "opening ≥ AB ÷ 2", "You closed the legs until they lost each other, then until they just touched.")) } } }) { TwinView(t, part, tools = part < 2, chalk = false) { rodsAlong(it, t) } } }

/** change-between: bring the line back to the middle. */
@Composable private fun OneAlone(stage: Stage, end: (Keepsake) -> Unit) { val t = remember { Twins(posed(stage, Make.gap(146.0)).window, 0.64, linked = false).apply { open(false, 0.94 * d); forget() } }; val ok = t.r1 == t.r2; val sounds = LocalSounds.current; LaunchedEffect(ok) { if (ok) sounds.good() }
    Place(if (!ok) "Pull the 'blue' pencil until the line is 'halfway'." else "Halfway, and look: both openings are the 'same'.", if (ok) "Rods of one length: neither end is favoured." else "The hollow ring is the true middle.", high = 72, pad = { Reach { if (!ok) Openers(t); Go("Go on", ok) { end(Keepsake("The line through the crossings halves the gap only when both openings are the same.", "AC = BC gives AM = MB", "You brought the line back to the middle by making the openings equal.")) } } }) { TwinView(t, ok, tools = !ok, lath = true, chalk = false) { rodsAlong(it, t) } } }

/** must-be-gap: other openings, the same line. */
@Composable private fun AnyWidth(stage: Stage, end: (Keepsake) -> Unit) { val t = remember { Twins(posed(stage, Make.gap(132.0)).window, 1.0) }; var kept by remember { mutableStateOf(listOf(1.0)) }; val now = t.r1 / t.d; val new = t.ps.size == 2 && kept.all { abs(it - now) > 0.14 }; val done = kept.size == 3; val sounds = LocalSounds.current
    Place(if (done) "Three openings, 'one' line. Any will do, if the two arcs meet." else if (kept.size == 1) "This opening is AB itself: is it the 'only' one?" else "The crossing stays on the 'same' line: try one more.", if (!done && !new) (if (t.moved) "Closer or wider still." else "Open it closer or wider.") else "", high = 72, pad = { Reach { if (!done) { Openers(t); Go("Mark it", new) { kept = kept + now; t.forget(); sounds.pop() } } else Go("Go on") { end(Keepsake("The opening need not be the gap itself. Any one opening does, if the arcs meet.", "AC = BC is all it needs", "You marked three different openings, all on one line.")) } } }) { TwinView(t, done, tools = !done, lath = kept.size > 1, chalk = false) { plot -> for (k in kept) for (p in meet(Circle(t.a, k * t.d), Circle(t.b, k * t.d))) { drawCircle(Hue.glow, 11 * density, plot.at(p)); drawCircle(Hue.brassDark, 11 * density, plot.at(p), style = Stroke(1.6f * density)) } } } }
