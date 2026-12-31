package org.navgurukul.geometry.g14

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.grip
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sign
import kotlin.random.Random

// "Which dot stayed still?": a sheet of dots on paper, the same sheet on film. Push it, pin it, drop it crookedly, and find the one point that did not move.

/** One square of the light box, in its own steps. */
internal const val SQ = 20.0
internal val Stage.degrees get() = depth >= 3 || knows("g03")

/** The film's last few places, so the dots draw their own short trails: streaks for a slide, rings for a spin. */
internal fun DrawScope.trailing(dots: Dots, plot: Plot, slide: P, show: Float = 1f) { val l = slide.len; for (k in 1..4) if (l > 5.5 * k) dots.draw(this, plot, Move.slide(slide - slide.unit * (5.5 * k)), Hue.dot, FADE[k - 1] * show) }
internal fun DrawScope.trailing(dots: Dots, plot: Plot, pin: P, turn: Double, show: Float = 1f) { for (k in 1..4) if (abs(turn) > 3.0 * k) dots.draw(this, plot, Move.spin(pin, turn - 3.0 * k * turn.sign), Hue.dot, FADE[k - 1] * show) }
private val FADE = floatArrayOf(0.75f, 0.6f, 0.45f, 0.3f)
/** The trip of one dot: where it was, and an arrow to where it is. */
internal fun DrawScope.trip(plot: Plot, a: P, b: P, color: Color = Hue.film) { val o = plot.at(a); val e = plot.at(b); if ((e - o).getDistance() > 8.dp.toPx()) { drawLine(Color.White.copy(alpha = 0.85f), o, e, 7.dp.toPx(), StrokeCap.Round); arrow(plot, a, b, color, 3.dp) }
    drawCircle(Color.White, 6.5.dp.toPx(), o); drawCircle(color, 5.dp.toPx(), o, style = Stroke(2.2.dp.toPx())) }
/** The whole trail of a dot on a turned film. */
internal fun DrawScope.trail(plot: Plot, pin: P, d: P, turn: Double, color: Color) { val c = Circle(pin, d far pin); arc(plot, c, (d - pin).dir, turn, Color.White.copy(alpha = 0.8f), 7.dp); arc(plot, c, (d - pin).dir, turn, color, 3.5.dp) }
/** The line drawn on the film through the pin, the place it started from, and the opening between. */
internal fun DrawScope.opening(plot: Plot, pin: P, turn: Double, from: Double = 90.0) { if (abs(turn) > 1) { arc(plot, Circle(pin, 46.0), from, turn, Hue.film.copy(alpha = 0.8f), 2.5.dp, fill = Hue.film.copy(alpha = 0.16f)); side(plot, pin, pin + P.polar(200.0, from), Hue.dot.copy(alpha = 0.5f), 2.dp, dash = true) }
    side(plot, pin, pin + P.polar(200.0, from + turn), Color.White.copy(alpha = 0.8f), 6.dp); side(plot, pin, pin + P.polar(200.0, from + turn), Hue.film, 2.5.dp) }

private enum class Beat { PUSH, PIN, KEEP, DROP, EVEN, FLAG, TWICE, STAYED }

@Composable
internal fun TwoSheets(stage: Stage) { val dots = remember { Dots.make(stage.rng) }
    // The first visit finds out what a push and a pin do. Later ones begin with a question about them that the first left open.
    val order = remember { if (stage.depth <= 1) listOf(Beat.PUSH, Beat.PIN, Beat.KEEP, Beat.DROP) else if (stage.depth == 2) listOf(Beat.EVEN, Beat.DROP, Beat.FLAG) else listOf(Beat.TWICE, Beat.DROP, Beat.FLAG, Beat.STAYED) }; var beat by remember { mutableStateOf(order[0]) }
    fun next() { val i = order.indexOf(beat); if (i < order.size - 1) beat = order[i + 1] else stage.done(Keepsake("Slide: say how far and which way, for every point makes the same trip. Spin: say the centre, how much, and which way round, for only the centre stays still.", if (stage.depth >= 2) "A → A′, OA = OA′" else "", if (stage.depth <= 2) "A sheet of dots dropped crookedly on its twin: rings round one still dot." else "A quarter turn round one pin and a quarter back round another: the sheet only slid.")) }
    when (beat) { Beat.PUSH -> Push(stage, dots, ::next); Beat.PIN -> PinIt(stage, dots, ::next); Beat.KEEP -> Keep(stage, dots, ::next); Beat.DROP -> Drops(stage, dots, ::next); Beat.EVEN -> Even(stage, dots, ::next); Beat.FLAG -> OneFlag(stage, dots, ::next); Beat.TWICE -> Twice(stage, dots, ::next); Beat.STAYED -> Stayed(stage, ::next) } }

// ------------------------------------------------------------------------------------------------ push

@Composable
private fun Push(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; var at by remember { mutableStateOf(P.O) }; var from by remember { mutableStateOf(P.O) }; val glide = rememberEase(1.0, stage.still); var seen by remember { mutableStateOf(false) }; var pushed by remember { mutableStateOf(false) }
    var tapped by remember { mutableStateOf(listOf<P>()) }; val buzz = rememberBuzz(); val sounds = LocalSounds.current
    fun film() = if (glide.v < 1) mix(from, at, glide.v) else at
    fun squares(v: P) = P(round(v.x / SQ), round(v.y / SQ))
    fun settle(to: P) { from = film(); at = to * SQ; if (from != at) { glide.set(0.0); glide.go(1.0, 240) }; if (to != P.O) pushed = true }
    fun tap(p: P) { if (!pushed || at.len < 1) return; val a = dots.near(p - at); val b = dots.near(p); val d = if ((b far p) < ((a + at) far p)) b else a; if (d !in tapped) { tapped = (tapped + d).takeLast(4); buzz(); sounds.note(392.0 + 70 * tapped.size, 160) } }
    val now = squares(at); val n = tapped.size; val near = n < 2 || tapped.maxOf { a -> tapped.maxOf { it far a } } < 60; val ok = n >= 2 && !near; val home = pushed && at.len < 1
    Place(t, if (home && !ok) "Back on its twin, with 'no' trip. Push it off again." else if (!seen) "Push the film and watch the 'dots'." else if (n == 0) "'Streaks'! Tap any dot to see its 'trip'." else if (near) "Now tap a dot 'far away' from it." else if (stage.depth >= 3) "Every point made the 'same' trip: a 'slide', or 'translation'." else "Every dot made the 'same' trip: that is a 'slide'.",
        if (!seen) "The film is a copy of the paper." else if (ok && !home) "Push again: all the arrows change together." else "", pad = {
        Plate(t, if (now == P.O) "0 right, 0 up" else trip(now)); Nudges(t, "Film") { d -> val to = squares(at) + d; seen = true; if (abs(to.x) <= 5 && abs(to.y) <= 5) settle(to) }; Go(t, "Next", ok, onTap = onNext) }, low = 162) { area ->
        LightBox(area, "Two sheets of dots, one on top of the other", { plot -> Modifier.finger(onDown = { at = film(); glide.set(1.0); true }, onMove = { _, by -> at = P((at.x + plot.steps(by.x)).coerceIn(-110.0, 110.0), (at.y - plot.steps(by.y)).coerceIn(-110.0, 110.0)); if (at.len > 12) seen = true },
            onUp = { o, tap -> settle(squares(at)); if (tap) tap(plot.back(o)) }) }, { Seen("PUSH", it::at, tapped.size) }, over = { plot -> for ((w, p) in listOf("top left" to P(-90, 90), "bottom right" to P(90, -90))) QuietSpot("A dot at the $w", plot.at(p)) { tap(p) } }) { plot ->
            val v = film(); if (seen) crosses(plot, SQ, Color(0xFFDFA58A), 3.dp.toPx()); marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot); trailing(dots, plot, v); filmSheet(plot, Move.slide(v)); dots.draw(this, plot, Move.slide(v), Hue.dot)
            for (d in tapped) trip(plot, d, d + v) } } }

// ------------------------------------------------------------------------------------------------ pin

@Composable
private fun PinIt(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val table = rememberTable(stage); val hand = remember { PinHand(table) }; var far by remember { mutableStateOf(false) }; var quarter by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberNames()
    val five = remember { listOf(P(-110, 70), P(60, 110), P(120, -30), P(-40, -115), P(10, 20)).map(dots::near) }; val pin = table.pin; val turn = table.turn; if (abs(turn) > 12) far = true
    val q = table.quarters; if (q != null && q != 0 && !table.held && !quarter) { quarter = true; sounds.good() }
    Place(t, if (pin == null) "Press the 'pin' in anywhere." else if (!far) "Now pull the film 'round' it." else if (!quarter) "'Rings': only the dot under the pin 'stays'." else if (stage.depth >= 3) "A 'spin', or 'rotation': say how much, which way, and its 'centre'." else "A 'spin': say how much, which way, and round 'which point'.",
        if (pin == null) "Tap the film, or drag the pin over it." else if (far && !quarter) "Pull on, to a 'quarter turn'." else if (quarter) "Move the pin and pull again, if you like." else "", pad = {
        Plate(t, if (pin == null) "no pin yet" else amount(turn, stage.degrees) + if (q != null && q % 4 != 0) ", round P" else "", most = AMOUNT)
        Line(14) { Key(t, "Turn anticlockwise", Icon.ANTI, pin != null) { table.nudge(15.0) }; Key(t, "Turn clockwise", Icon.CLOCK, pin != null) { table.nudge(-15.0) } }; Go(t, "Next", quarter, onTap = onNext) }, low = 162) { area ->
        LightBox(area, "A film of dots over its twin", { plot -> hand.on(plot, mayMove = true, snap = dots::near) { sounds.thud(); far = false } }, { Seen("PIN", it::at, table) }, over = { plot -> QuietSpot("Pin at the left", plot.at(P(-70, -20))) { table.home(); table.pin = dots.near(P(-70, -20)); far = false } }) { plot ->
            val p = table.pin; val a = table.turn; val m = table.move; marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot); if (p != null) trailing(dots, plot, p, a); filmSheet(plot, m); dots.draw(this, plot, m, Hue.dot)
            if (p != null) { opening(plot, p, a); for ((i, d) in five.withIndex()) { if (abs(a) > 3) trail(plot, p, d, a, INKS[i]); spotOn(plot, m.apply(d), INKS[i], i) } }
            val h = hand.hover; if (p != null) pushPin(plot.at(p), if (h != null) Hue.pin.copy(alpha = 0.4f) else Hue.pin); if (h != null || p == null) { val c = h ?: P(0, -100); pushPin(plot.at(c), lift = 1f); if (h != null) drawCircle(Hue.pin, 3.dp.toPx(), plot.at(c)) }
            if (p != null && h == null) { plot.ink.dot(plot.at(p), 13.dp.toPx()); names(plot, set, name("P", p, Hue.dot, 20f), paper = Hue.paper) } } } }
private val INKS = listOf(Hue.blue, Color(0xFFE07A00), Color(0xFF2E8B4A), Color(0xFF7A3FB8), Color(0xFF00838F))
/** A coloured dot with a shape of its own, so that nobody needs the colour: round, square, three-cornered, on its tip. */
internal fun DrawScope.spotOn(plot: Plot, p: P, color: Color, form: Int, r: Float = 6.5f, ring: Boolean = false) { val c = plot.at(p); val k = r * density
    fun path(n: Int, from: Double, by: Float) = Path().apply { for (i in 0 until n) { val a = Math.toRadians(from + 360.0 * i / n); val x = c.x + (by * kotlin.math.cos(a)).toFloat(); val y = c.y - (by * kotlin.math.sin(a)).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
    val (n, from) = when (form % 5) { 1 -> 4 to 45.0; 2 -> 3 to 90.0; 3 -> 4 to 0.0; 4 -> 5 to 90.0; else -> 0 to 0.0 }
    if (ring) drawCircle(color.copy(alpha = 0.35f), k * 2.1f, c); if (n == 0) { drawCircle(Color.White, k * 1.35f, c); drawCircle(color, k, c) } else { drawPath(path(n, from, k * 1.9f), Color.White); drawPath(path(n, from, k * 1.35f), color) } }

// ------------------------------------------------------------------------------------------------ keep the red dot still

private val FORMS = listOf("the blue dot", "the orange square", "the green triangle", "the purple diamond")
@Composable
private fun Keep(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val rng = stage.rng; val sounds = LocalSounds.current; val table = rememberTable(stage); val hand = remember { PinHand(table) }
    /** The red dot, then four others: one is clearly the furthest from it. */
    val (red, four) = remember { var out: Pair<P, List<P>>? = null; repeat(6000) { if (out != null) return@repeat; val r = dots.near(P(rng.nextDouble(-70.0, 70.0), rng.nextDouble(-60.0, 60.0))); val fs = List(4) { dots.near(P(rng.nextDouble(-140.0, 140.0), rng.nextDouble(-125.0, 125.0))) }; val ds = fs.map { it far r }.sorted()
        if (ds[0] > 40 && ds[3] > ds[2] + stage.gap(org.navgurukul.geometry.core.learn.Sense.LENGTH, ds[2]).coerceAtMost(45.0) && fs.all { a -> fs.all { a === it || (a far it) > 50 } } && fs.all { f -> listOf(90.0, -90.0).all { d -> Move.spin(r, d).apply(f).let { abs(it.x) < 156 && abs(it.y) < 150 } } }) out = r to fs }; out ?: (dots.near(P(-60, 30)) to listOf(P(-120, 80), P(0, 90), P(130, -80), P(-40, -60)).map(dots::near)) }
    val far = remember { four.indices.maxBy { four[it] far red } }; var bet by remember { mutableStateOf<Int?>(null) }; var gone by remember { mutableStateOf(false) }; var strayed by remember { mutableStateOf(false) }; val on = table.pin == red
    if (on && bet != null && abs(table.turn) > 70 && !table.held && !table.live && !gone) { gone = true; sounds.good() }; if (!on && abs(table.turn) > 12) strayed = true
    fun pick(p: P) { val i = four.indices.minBy { four[it] far p }; if (on && !gone && (four[i] far p) < 36) { bet = i; sounds.pop() } }
    val steps = if (!on) 0 else if (bet == null) 1 else if (!gone) 2 else 3
    Place(t, when (steps) { 0 -> if (strayed) "The 'red' dot travels too. Move the pin." else "Where must the pin go, to keep the 'red' dot still?"; 1 -> "Which of the four will travel 'furthest'? Tap it."; 2 -> "Now pull the film 'round' and see."; else -> FORMS[far].replaceFirstChar { it.uppercase() } + " went 'furthest': it is furthest from the pin." },
        when (steps) { 0 -> if (strayed) "" else "It is the one with a ring."; 3 -> if (bet == far) "The nearer a dot is, the shorter its trail." else "Your pick was nearer: a shorter trail."; else -> "" }, pad = {
        Plate(t, if (table.pin == null) "no pin yet" else amount(table.turn, stage.degrees), most = AMOUNT); Line(14) { Key(t, "Turn anticlockwise", Icon.ANTI, table.pin != null && steps != 1) { table.nudge(15.0) }; Key(t, "Turn clockwise", Icon.CLOCK, table.pin != null && steps != 1) { table.nudge(-15.0) } }; Go(t, "Next", gone, onTap = onNext) }, low = 162) { area ->
        LightBox(area, "A film of dots, one of them red", { plot -> if (steps == 1) Modifier.finger(onDown = { true }, onUp = { o, tap -> if (tap) pick(plot.back(o)) }) else hand.on(plot, mayMove = !on, snap = { if ((it far red) < 24) red else dots.near(it) }) { if (it == red) sounds.good() else sounds.thud() } },
            { Seen("KEEP", it::at, table, listOf(red) + four) }, over = { plot -> if (steps == 0) for ((i, q) in (four + red).withIndex()) if (q != table.pin) QuietSpot("Pin on ${FORMS.getOrNull(i) ?: "the red dot"}", plot.at(q)) { table.home(); table.pin = q; if (q == red) sounds.good() else sounds.thud() }; if (steps == 1) for (i in four.indices) QuietSpot(FORMS[i], plot.at(four[i])) { bet = i } }) { plot ->
            val p = table.pin; val a = table.turn; val m = table.move; marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot, 0.8f); if (p != null) trailing(dots, plot, p, a, 0.8f); filmSheet(plot, m); dots.draw(this, plot, m, Hue.dot, 0.8f)
            if (p != null && steps >= 2) for (i in four.indices) side(plot, p, m.apply(four[i]), Hue.dot.copy(alpha = 0.35f), 1.5.dp, dash = true)
            if (p != null && abs(a) > 3) { for (i in four.indices) trail(plot, p, four[i], a, INKS[i]); if (p != red) trail(plot, p, red, a, Hue.pin) }
            for (i in four.indices) { if (bet == i) drawCircle(Color(0xFFFFC93C).copy(alpha = 0.75f), 17.dp.toPx(), plot.at(m.apply(four[i]))); spotOn(plot, m.apply(four[i]), INKS[i], i, 7.5f) }
            spotOn(plot, m.apply(red), Hue.pin, 0, 7f, ring = true)
            val h = hand.hover; if (p != null) pushPin(plot.at(p)); if (h != null || p == null) { val c = h ?: (plot.bounds.let { P(it.lo.x + 34, it.lo.y + 34) }); pushPin(plot.at(c), lift = 1f); if (h != null) drawCircle(Hue.pin, 3.dp.toPx(), plot.at(c)) } } } }

// ------------------------------------------------------------------------------------------------ two dots that travel equally far

/** Red and blue, well apart, with room round both for a quarter turn from many pins. */
internal fun twoDots(dots: Dots, rng: Random): Pair<P, P> { repeat(4000) { val a = dots.near(P(rng.nextDouble(-90.0, 90.0), rng.nextDouble(-95.0, 95.0))); val b = dots.near(P(rng.nextDouble(-90.0, 90.0), rng.nextDouble(-95.0, 95.0))); if ((a far b) in 75.0..130.0 && mid(a, b).len < 60) return a to b }; return dots.near(P(-50, 30)) to dots.near(P(45, -20)) }
/** A pin close to a place that is as far from red as from blue goes to that place. */
internal fun evenly(p: P, red: P, blue: P): P { val q = onRow(p, red, blue); return if ((q far p) < 10) q else p }

/** The question turned round: not what a pin does to a dot, but which pins do the same to both. */
@Composable
private fun Even(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val sounds = LocalSounds.current; val table = rememberTable(stage); val hand = remember { PinHand(table) }; val (red, blue) = remember { twoDots(dots, stage.rng).also { stage.asked() } }; val row = remember { val m = mid(red, blue); val d = (blue - red).left.unit * 300.0; m - d to m + d }
    var judged by remember { mutableStateOf<P?>(null) }; var misses by remember { mutableIntStateOf(0) }; val p = table.pin; val a = p?.far(red) ?: 0.0; val b = p?.far(blue) ?: 0.0; val same = p != null && abs(a - b) < 1e-6; val told = judged != null && judged == p; val done = told && same
    if (p != null && !told && abs(table.turn) > 70 && !table.held && !table.live) { judged = p; if (misses == 0) stage.answered(Told("find-pin", 0.5, "as far from both"), if (same) "as far from both" else if (a < b) "nearer to red" else "nearer to blue", stage = 2, turned = abs(table.turn)); if (same) sounds.good() else { misses++; sounds.thud() } }
    fun way(r: Double) = r / SQ * abs(table.turn) * Math.PI / 180
    Place(t, if (p == null) "Put the 'pin' where red and blue will travel 'equally far'." else if (done) "'Equally far': this pin is as far from red as from blue." else if (told) "${if (a > b) "'Red'" else "'Blue'"} went further, being further from your pin. 'Move' the pin." else if (misses > 2) "Any place on this 'row' is as far from red as from blue." else "Now pull the film a 'quarter turn' round it.",
        if (p == null) "The film will make a 'quarter turn'." else if (done) "One pin of many: they stand in a 'row'." else "", pad = {
        Plate(t, if (p == null) "no pin yet" else if (abs(table.turn) < 3) "not turned yet" else lens(way(a), way(b)).split(" ").let { (x, s, y) -> "red $x $s blue $y" }, most = "red 10.0 ≠ blue 10.0")
        Line(14) { Key(t, "Turn anticlockwise", Icon.ANTI, p != null) { table.nudge(15.0) }; Key(t, "Turn clockwise", Icon.CLOCK, p != null) { table.nudge(-15.0) } }; Go(t, "Next", done, onTap = onNext) }, low = 162) { area ->
        LightBox(area, "A film of dots, one of them red and one blue", { plot -> hand.on(plot, mayMove = !done, snap = { evenly(it, red, blue) }) { sounds.thud(); judged = null } }, { Seen("EVEN", it::at, table, listOf(red, blue)) },
            over = { plot -> val off = (blue - red).left.unit * 24.0; if (!done) for ((w, q) in listOf("near the red dot" to mix(red, blue, 0.2) + off, "between the dots" to mid(red, blue), "near the blue dot" to mix(red, blue, 0.8) + off)) QuietSpot("Pin $w", plot.at(q)) { table.home(); judged = null; table.pin = evenly(q, red, blue); sounds.thud() } }) { plot ->
            val turn = table.turn; val m = table.move; marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot, 0.6f); if (p != null) trailing(dots, plot, p, turn, 0.6f); filmSheet(plot, m); dots.draw(this, plot, m, Hue.dot, 0.6f)
            if (misses > 2 || done) side(plot, row.first, row.second, Hue.dot.copy(alpha = if (done) 0.75f else 0.4f), 2.5.dp, dash = true)
            if (p != null && (misses > 1 || told)) for (d in listOf(red, blue)) side(plot, p, m.apply(d), Hue.dot.copy(alpha = 0.6f), 2.dp, dash = true)
            if (p != null && abs(turn) > 3) { trail(plot, p, red, turn, Hue.pin); trail(plot, p, blue, turn, Hue.blue) }; spotOn(plot, m.apply(red), Hue.pin, 0, 8f, ring = true); spotOn(plot, m.apply(blue), Hue.blue, 1, 8f, ring = true)
            val h = hand.hover; if (p != null) pushPin(plot.at(p), if (h != null) Hue.pin.copy(alpha = 0.4f) else Hue.pin); if (h != null || p == null) { val c = h ?: P(plot.bounds.lo.x + 34, plot.bounds.lo.y + 34); pushPin(plot.at(c), lift = 1f); if (h != null) drawCircle(Hue.pin, 3.dp.toPx(), plot.at(c)) } } } }

// ------------------------------------------------------------------------------------------------ there and back, round two pins

/** A quarter turn round [one], then a quarter back round [two]. Nothing stays turned, and yet the film is not home. */
internal class There(val one: P, val two: P, val deg: Double) { val whole get() = at(1.0, 1.0); fun at(a: Double, b: Double): Move = Move.spin(one, deg * a) then Move.spin(two, -deg * b)
    companion object { fun make(rng: Random): There { while (true) { val a = P(rng.nextDouble(-80.0, 80.0), rng.nextDouble(-70.0, 70.0)); val b = P(rng.nextDouble(-80.0, 80.0), rng.nextDouble(-70.0, 70.0)); if ((a far b) in 52.0..72.0) return There(a, b, if (rng.nextBoolean()) 90.0 else -90.0) } } } }

@Composable
private fun Twice(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val sounds = LocalSounds.current; val set = rememberNames(); val w = remember { There.make(stage.rng).also { stage.asked() } }; val first = rememberTable(stage); val second = rememberTable(stage); remember { first.pin = w.one; second.pin = w.two }; var bet by remember { mutableStateOf<String?>(null) }; var step by remember { mutableIntStateOf(0) }; var last by remember { mutableStateOf(P.O) }
    val table = if (step < 2) first else second; val goal = if (step < 2) w.deg else -w.deg; val home = "home"
    if (step in 1..2 && !table.held && !table.live && abs(table.turn - goal) < 1e-6) { if (step == 1) sounds.thud() else sounds.good(); step++ }
    fun say(x: String) { bet = x; step = 1; stage.answered(Told("which-move", 0.7, WhichMove.SLIDE), x, guess = 0.33, stage = 3, turned = 90.0) }
    fun way(d: Double) = if (d > 0) "anticlockwise" else "clockwise"
    val wrong = step in 1..2 && table.turn * goal < -20 * abs(goal)
    val move = first.move then second.move; val three = remember { listOf(P(-95, 80), P(90, 40), P(-30, -95)).map(dots::near) }; val live = step in 1..2
    Place(t, when { step == 0 -> "A quarter turn round pin '1', then a quarter 'back' round pin '2'."; wrong -> "That is the 'other' way round. Pull it '${way(goal)}'."; step == 1 -> "Pull it a quarter '${way(goal)}', round pin '1'."; step == 2 -> "Now a quarter 'back', round pin '2'."; bet == WhichMove.SLIDE -> "Yes: every dot made the 'same trip', so the film only 'slid'."; bet == home -> "Not home: every dot made the 'same trip', so the film 'slid'."; else -> "It faces as before. Every dot made the 'same trip': it 'slid'." },
        when (step) { 0 -> "How will the film lie at the end?"; 3 -> if (bet == home || bet == WhichMove.SLIDE) "A slide is also called a 'translation'." else ""; else -> "" }, pad = {
        if (step == 0) Line(8) { Card("Home again") { say(home) }; Card("Only slid") { say(WhichMove.SLIDE) }; Card("Turned") { say(WhichMove.SPIN) } }
        else if (step < 3) { Plate(t, amount(table.turn, stage.degrees), most = AMOUNT); Line(14) { Key(t, "Turn anticlockwise", Icon.ANTI) { table.nudge(15.0) }; Key(t, "Turn clockwise", Icon.CLOCK) { table.nudge(-15.0) } } } else Go(t, "Next", onTap = onNext) }, low = 113) { area ->
        LightBox(area, "A film of dots and two pins, 1 and 2", { plot -> Modifier.finger(onDown = { last = plot.back(it); if (live) table.hold(); live }, onMove = { o, _ -> val p = plot.back(o); if (live) table.pull(last, p); last = p }, onUp = { _, _ -> if (table.held) table.let() }) }, { Seen("TWICE$step", it::at, table, w) }) { plot ->
            marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot)
            when (step) { 1 -> trailing(dots, plot, w.one, first.turn); 2 -> for (k in 1..4) if (abs(second.turn) > 3.0 * k) dots.draw(this, plot, first.move then Move.spin(w.two, second.turn - 3.0 * k * second.turn.sign), Hue.dot, FADE[k - 1]); 3 -> trailing(dots, plot, move.step) }
            filmSheet(plot, move); dots.draw(this, plot, move, Hue.dot); if (step == 3) for (d in three) trip(plot, d, move.apply(d)) else if (step > 0) opening(plot, table.pin!!, table.turn)
            for ((i, q) in listOf(w.one, w.two).withIndex()) { val on = step == 0 || step == i + 1; pushPin(plot.at(q), if (!on) Color(0xFF9A8F95) else if (i == 0) Hue.pin else Hue.blue, size = 14f); plot.ink.dot(plot.at(q), 15.dp.toPx()) }
            names(plot, set, listOf(name("1", w.one, Hue.dot, 20f), name("2", w.two, Hue.dot, 20f)), Hue.paper) } } }

// ------------------------------------------------------------------------------------------------ the crooked drop

private enum class Fall { READY, DOWN, ASK, TAP, BACK, MISSED, HOME }
/** A film dropped on its twin: a small spin round one of its dots, so that one dot truly stays, or a small slide, so that none does. */
internal class Drop(val move: Move) { val c = move.centre; val deg = move.turn; val slid = c == null
    companion object { fun make(rng: Random, slid: Boolean, dots: Dots) = Drop(if (slid) Move.slide(P.polar(6.5, rng.nextDouble(360.0))) else Move.spin(dots.near(P(rng.nextDouble(-95.0, 95.0), rng.nextDouble(-105.0, 105.0))), rng.nextDouble(4.2, 6.0) * (if (rng.nextBoolean()) 1 else -1)))
        /** What two fingers did, settled on the nearest dot so that its still place is a dot in sight. */
        fun by(m: Move, dots: Dots): Drop? = if (abs(m.turn) < 1.5) m.apply(P.O).let { v -> if (v.len < 3) null else Drop(Move.slide(v)) } else m.centre?.let { c -> Drop(Move.spin(dots.near(P(c.x.coerceIn(-115.0, 115.0), c.y.coerceIn(-105.0, 105.0))), m.turn)) } } }

@Composable
private fun Drops(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val rng = stage.rng; val sounds = LocalSounds.current; val most = if (stage.depth >= 3) 2 else 3; val slides = remember { 1 + rng.nextInt(most - 1) }
    var n by remember { mutableIntStateOf(0) }; var fall by remember { mutableStateOf(Fall.READY) }; var drop by remember { mutableStateOf(Drop.make(rng, false, dots)) }; var hand by remember { mutableStateOf(Move.STAY) }; val lift = rememberEase(0.0, stage.still); val undo = rememberEase(0.0, stage.still)
    var said by remember { mutableStateOf<Boolean?>(null) }; var pin by remember { mutableStateOf<P?>(null) }; var first by remember { mutableStateOf(true) }; var misses by remember { mutableIntStateOf(0) }
    fun down(d: Drop) { drop = d; fall = Fall.DOWN; undo.set(0.0); pin = null; said = null; first = true; misses = 0; lift.set(1.0); lift.go(0.0, 520) { sounds.thud(); fall = Fall.ASK; stage.asked() } }
    fun say(yes: Boolean) { said = yes; stage.answered(Told("which-move", 0.35, if (drop.slid) WhichMove.SLIDE else WhichMove.SPIN), if (yes) WhichMove.SPIN else WhichMove.SLIDE, guess = 0.5, stage = 2, turned = drop.deg)
        if (drop.slid && !yes) { sounds.good(); fall = Fall.BACK; undo.go(1.0, 900) { fall = Fall.HOME } } else { fall = Fall.TAP; stage.asked() } }
    fun tap(p: P) { if (fall != Fall.TAP) return
        if (drop.slid) { pin = dots.near(p); fall = Fall.MISSED; return }
        val c = drop.c!!; val ok = (p far c) <= 24; val q = if (ok) c else p; pin = q; if (first) { first = false; stage.answered(Told("find-pin", 0.4, say(c / SQ)), if (ok) say(c / SQ) else say(p / SQ), stage = 2, turned = drop.deg) }
        sounds.thud(); fall = Fall.BACK; undo.set(0.0); undo.go(1.0, 1000) { if (ok) { sounds.good(); fall = Fall.HOME } else { misses++; fall = Fall.MISSED } } }
    val last = n == most - 1; val marked = remember(drop) { (listOf(P(-100, 90), P(90, -70), P(30, 60)).map(dots::near).filter { it far (drop.c ?: it + P(99, 0)) > 40 } + listOfNotNull(drop.c)).sortedBy { it.x } }
    Place(t, when (fall) { Fall.READY -> if (n == 0) "Now drop the film crookedly on the paper, with 'no' pin." else "Drop it once more."; Fall.DOWN -> "Down it comes..."; Fall.ASK -> "Did any dot 'stay' where it was?"
            Fall.TAP -> if (said == true && misses < 2) "Show me: tap the 'still' place." else if (misses > 1) "The 'rings' are drawn thick now. Tap their middle." else "Look for 'rings'. Tap the middle of them."; Fall.BACK -> if (drop.slid) "Right: 'none' did. Push it back." else "Turning it back round your place..."
            Fall.MISSED -> if (drop.slid) "That dot moved as well: every dot made the 'same' trip." else "Now all miss by the 'same step'. The turn is right, the 'pin' is not."
            Fall.HOME -> if (last) "Same side up, every drop is one 'spin' or one 'slide'." else if (drop.slid) "The film only 'slid', so no dot stayed." else "Every double dot is 'one' again." },
        when (fall) { Fall.READY -> if (n == 0) "Tap the button, or twist it with two fingers." else ""; Fall.ASK -> "Same dots, same side up."; Fall.HOME -> if (last) "There is one still point, or none." else if (drop.slid) "" else "The whole crooked drop was one 'spin' round one point."; else -> "" }, pad = {
        when (fall) { Fall.READY -> Go(t, "Drop it") { down(Drop.make(rng, n == slides, dots)) }; Fall.ASK -> Line { Card("Yes, one did") { say(true) }; Card("No, none did") { say(false) } }
            Fall.MISSED -> if (drop.slid) Go(t, "Push it back") { fall = Fall.BACK; undo.go(1.0, 900) { fall = Fall.HOME } } else Go(t, "Try another place") { fall = Fall.BACK; undo.go(0.0, 500) { fall = Fall.TAP; pin = null } }
            Fall.HOME -> Go(t, if (last) "Next" else "Once more") { if (last) onNext() else { pin = null; n++; fall = Fall.READY; hand = Move.STAY } }; else -> {} } }, low = 162) { area ->
        LightBox(area, "The film lies crookedly on the paper", { plot -> if (fall == Fall.READY) Modifier.grip({ plot }, onEnd = { val d = Drop.by(hand, dots); hand = Move.STAY; if (d != null) { drop = d; fall = Fall.ASK; undo.set(0.0); pin = null; said = null; first = true; misses = 0; sounds.thud(); stage.asked() } }) { hand = Move.spin(it.about, it.turn) then Move.slide(it.slide) } else Modifier.finger(onDown = { true }, onUp = { o, tap -> if (tap) tap(plot.back(o)) }) },
            { Seen(fall.name, it::at, drop) }, over = { plot -> if (fall == Fall.TAP) for ((i, p) in marked.withIndex()) QuietSpot("Dot ${'A' + i}", plot.at(p)) { tap(p) } }) { plot ->
            val u = undo.v; val up = lift.f; val m = when (fall) { Fall.READY -> hand; Fall.HOME -> Move.STAY; else -> if (drop.slid) Move.slide(drop.move.step * (1 - u)) else if (u == 0.0 || pin == null) drop.move else drop.move then Move.spin(pin!!, -drop.deg * u) }
            marks(plot, Hue.dot.dim(0.6f)); dots.draw(this, plot, Move.STAY, Hue.dot)
            if (u == 0.0 && (fall == Fall.ASK || fall == Fall.TAP || fall == Fall.MISSED)) { val s = drop; if (s.slid) trailing(dots, plot, s.move.step) else trailing(dots, plot, s.c!!, s.deg) }
            if (fall == Fall.TAP && misses > 1) drop.c?.let { c -> for (r in listOf(26.0, 48.0, 70.0)) drawCircle(Hue.film.copy(alpha = 0.55f), plot.px(r), plot.at(c), style = Stroke(3.dp.toPx())) }
            scale(1f + 0.12f * up, plot.rect.center) { filmSheet(plot, m, 1 + 2 * up); dots.draw(this, plot, m, Hue.dot, 1 - 0.55f * up) }
            pin?.let { p -> if (drop.slid) { if (fall == Fall.MISSED) { val v = drop.move.step; for (d in listOf(p, dots.near(P(-p.x, p.y + 60)), dots.near(P(p.y, -p.x)))) { val a = plot.at(d); drawCircle(Hue.film.copy(alpha = 0.18f), 17.dp.toPx(), a); arrow(plot, d, d + v * 3.0, Hue.film, 3.dp) } } } else if (fall != Fall.TAP) { pushPin(plot.at(p)); if (fall == Fall.HOME) drawCircle(Hue.good, 22.dp.toPx(), plot.at(p), style = Stroke(3.dp.toPx())) } } } } }

// ------------------------------------------------------------------------------------------------ one flag

/** A flag and its twin after a quarter turn, in squares, with the pin well off both. */
internal class Flags(val ps: List<P>, val pin: P, val deg: Double) { val image = Move.spin(pin, deg).apply(ps)
    companion object { fun make(stage: Stage, x: Double = 7.4, y: Double = 6.4, deg: Double = 90.0): Flags { val rng = stage.rng; var last = flag(P.O); repeat(3000) { val f = stage.pose().takeIf { _ -> it == 0 || it % 40 == 0 }?.pose(flag(P.O), rng)?.also { p -> last = p } ?: last; val ps = shift(f, P(rng.nextDouble(-x, x), rng.nextDouble(-y, y))); val pin = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val s = Flags(ps, pin, deg * (if (rng.nextBoolean()) 1 else -1)); val all = ps + s.image
            if (all.all { abs(it.x) < x && abs(it.y) < y } && all.all { (it far pin) > 2.6 } && ps.minOf { a -> s.image.minOf { it far a } } > 1.6 && org.navgurukul.geometry.core.geo.meetPieces(ps[0], ps[1], s.image[0], s.image[1]) == null && listOf(ps, s.image).none { org.navgurukul.geometry.core.geo.holds(listOf(it[1], it[2], it[3]), pin) } && listOf(ps, s.image).all { q -> org.navgurukul.geometry.core.geo.gapToPiece(pin, q[0], q[1]) > 2.0 }) return s }
            return Flags(flag(P(2, 1)), P(0, 0), deg) } } }

@Composable
private fun OneFlag(stage: Stage, dots: Dots, onNext: () -> Unit) { val t = Hue.shop; val sounds = LocalSounds.current; val set = rememberNames(); val f = remember { Flags.make(stage).also { stage.asked() } }; var pin by remember { mutableStateOf<P?>(null) }; var show by remember { mutableStateOf(false) }; var helped by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; val back = rememberEase(0.0, stage.still); var state by remember { mutableStateOf("PICK") }
    fun place(p: P) { if (state == "PICK") { val q = p / SQ; pin = if ((q far f.pin) < 1.2) f.pin else whole(q); sounds.thud() } }
    fun turn() { val q = pin!!; val ok = q == f.pin; tries++; if (tries == 1) stage.answered(Told("find-pin", 0.7, say(f.pin), mapOf(Bug.MIDDLE to say(whole(centroid(f.ps))), Bug.HALF to say(whole(mid(f.ps[0], f.image[0])))).filterValues { it != say(f.pin) }), if (ok) say(f.pin) else say(q), hints = if (helped) 1 else 0, look = Look.of(f.ps), stage = 2, turned = 90.0)
        state = "TURN"; back.set(0.0); back.go(1.0, 1100) { state = if (ok) "HOME" else "MISS"; if (ok) sounds.good() } }
    val step = pin?.let { q -> val m = Move.spin(q, -f.deg); m.apply(f.image[0]) - f.ps[0] }
    Place(t, when (state) { "HOME" -> if (stage.depth >= 3) "The 'centre' is as far from A as from A′." else "Found it: only the 'pin' stayed still."; "MISS" -> "Every corner misses by the 'same step', so move the 'pin'."; else -> if (tries > 1) (if (show) "Put the 'pin' in the middle of the rings." else "The dots can help. Tap 'Show dots'.") else if (pin == null) "The blue flag made one 'quarter turn'. Where was the 'pin'?" else "Turn it back to check, or move the 'pin'." },
        when (state) { "HOME" -> "A spin is also called a 'rotation'."; "MISS" -> "The turn was right."; else -> "" }, pad = {
        when (state) { "HOME" -> Go(t, "Next", onTap = onNext); "MISS" -> Go(t, "Move the pin") { state = "TURN"; back.go(0.0, 600) { state = "PICK" } }
            else -> { Nudges(t, "Pin", pin != null && state == "PICK") { d -> pin = pin?.let { P((it.x + d.x).coerceIn(-8.0, 8.0), (it.y + d.y).coerceIn(-7.0, 7.0)) } }; Line { Card(if (show) "Hide the dots" else "Show dots") { show = !show; helped = true }; Go(t, "Turn it back", pin != null && state == "PICK") { turn() } } } } }, low = 162) { area ->
        LightBox(area, "A blue flag and the pink flag it became", { plot -> Modifier.placing(plot, 34.0, { state == "PICK" }, { place(it) }, { pin = whole(plot.keep(it) / SQ) }, { tapped -> if (!tapped) place(pin!! * SQ) }) }, { Seen(state, it::at, f) }, over = { plot -> if (state == "PICK") QuietSpot("Middle of the paper", plot.at(P.O)) { place(P.O) } }) { plot ->
            crosses(plot, SQ, Color(0xFFD9A58E), 2.5.dp.toPx()); val sq = Plot(plot.rect, org.navgurukul.geometry.kit.geo.Span(plot.bounds.lo / SQ, plot.bounds.hi / SQ)); val from = f.pin * SQ
            if (show && state == "PICK") { dots.draw(this, plot, Move.STAY, Hue.dot, 0.55f); for (k in 1..4) dots.draw(this, plot, Move.spin(from, 3.0 * k * f.deg.sign), Hue.dot, 0.6f - 0.1f * k) }
            flagOn(sq, f.ps, Hue.blue.copy(alpha = 0.45f), Hue.blue, true); val u = back.v; val film = pin?.let { if (u > 0) Move.spin(it, -f.deg * u) else null } ?: Move.STAY
            if (u > 0) flagOn(sq, f.image, Hue.film, Hue.film.copy(alpha = 0.6f), false, dash = true); flagOn(sq, film.apply(f.image), Hue.film.copy(alpha = 0.5f), Hue.film, true)
            if (state == "MISS" && step != null) for (i in 0..2) arrow(sq, f.ps[i] + step, f.ps[i], Hue.dot, 2.5.dp)
            if (state == "HOME") { side(sq, f.pin, f.ps[0], Hue.dot, 2.dp, dash = true); side(sq, f.pin, f.image[0], Hue.dot, 2.dp, dash = true); ticks(sq, f.pin, f.ps[0], 1, Hue.dot); ticks(sq, f.pin, f.image[0], 1, Hue.dot); arc(sq, Circle(f.pin, f.pin far f.ps[0]), (f.ps[0] - f.pin).dir, f.deg, Hue.film.copy(alpha = 0.5f), 2.dp) }
            pin?.let { pushPin(sq.at(it)); sq.ink.dot(sq.at(it), 14.dp.toPx()) }
            names(sq, set, listOf(name("A", f.ps[0], Hue.blue), name("A′", f.image[0], Hue.film)) + if (state == "HOME") listOf(name("O", f.pin, Hue.dot)) else emptyList(), Hue.paper) } } }

// ------------------------------------------------------------------------------------------------ what stayed the same

@Composable
private fun Stayed(stage: Stage, onNext: () -> Unit) { val t = Hue.shop; val rng = stage.rng; val set = rememberNames(); val sounds = LocalSounds.current; val got = remember { mutableStateOf(listOf<Int>()) }
    val (ps, m) = remember { var best: Pair<List<P>, Move>? = null; repeat(2000) { if (best != null) return@repeat; val q = shift(Pieces.any(rng, 4), P(rng.nextInt(-7, 4), rng.nextInt(-6, 3))); val v = Move.spin(P(rng.nextInt(-3, 4), rng.nextInt(-3, 4)), listOf(60, 75, 105, 120).random(rng) * (if (rng.nextBoolean()) 1.0 else -1.0)); val im = v.apply(q); val g = centroid(im)
        if ((q + im).all { abs(it.x) < 7.2 && abs(it.y) < 6.4 } && (centroid(q) far g) > 5.5 && q.none { org.navgurukul.geometry.core.geo.holds(im, it) } && im.none { org.navgurukul.geometry.core.geo.holds(q, it) }) best = q to v }; best ?: (Pieces.any(rng, 4).let { shift(it, P(-7, -2)) } to Move.spin(P(0, 0), 105.0)) }
    val im = m.apply(ps); val n = ps.size; val last = got.value.lastOrNull(); val done = got.value.size >= 3 && got.value.any { it >= n } && got.value.count { it < n } >= 2
    fun nm(i: Int) = "${'A' + i % n}"
    fun tap(i: Int) { got.value = got.value - i + i; sounds.note(330.0 + 40 * i, 200) }
    fun hit(p: P) { val all = ps.indices.flatMap { i -> listOf(i to mid(ps[i], ps[(i + 1) % n]), i to mid(im[i], im[(i + 1) % n]), n + i to ps[i], n + i to im[i]) }; val (i, q) = all.minBy { it.second far p }; if ((q far p) < 1.8) tap(i) }
    Place(t, if (done) "Lengths and corners 'stay'. Every side turned by the 'same' amount." else if (last == null) "Tap a side: what did the spin 'change'?" else if (got.value.count { it < n } < 2) "Tap 'another' side." else "Now tap a 'corner'.", if (last == null) "Its twin lights up too." else "", pad = {
        Plate(t, if (last == null) "side = twin?" else if (last < n) "${nm(last)}${nm(last + 1)} = ${nm(last)}′${nm(last + 1)}′,  turned ${abs(m.turn).let { num(it) }}°" else "∠${nm(last)} = ∠${nm(last)}′ = ${num(round(org.navgurukul.geometry.core.geo.corners(ps)[last - n]))}°"); Go(t, "Keep this", done, onTap = onNext) }, low = 162) { area ->
        LightBox(area, "A figure and its twin after a spin", { plot -> Modifier.finger(onDown = { true }, onUp = { o, tap -> if (tap) hit(plot.back(o) / SQ) }) }, { Seen("STAYED", it::at, ps to m) }, over = { plot -> for (i in 0 until n) { QuietSpot("Side ${nm(i)}${nm(i + 1)}", plot.at(mid(ps[i], ps[(i + 1) % n]) * SQ)) { tap(i) }; QuietSpot("Corner ${nm(i)}", plot.at(ps[i] * SQ)) { tap(n + i) } } }) { plot -> val sq = Plot(plot.rect, org.navgurukul.geometry.kit.geo.Span(plot.bounds.lo / SQ, plot.bounds.hi / SQ))
            crosses(plot, SQ, Color(0xFFD9A58E), 2.5.dp.toPx()); area(sq, ps, Hue.blue.copy(alpha = 0.20f)); area(sq, im, Hue.film.copy(alpha = 0.18f))
            if (last != null) for (q in listOf(ps, im)) if (last < n) glow(sq, q[last], q[(last + 1) % n], Color(0xFFFFB300)) else { val i = last - n; corner(sq, q[(i + 1) % n], q[i], q[(i + n - 1) % n], Color(0xFFE08A00)) }
            shape(sq, ps, Hue.blue, null); shape(sq, im, Hue.film, null)
            if (last != null && last < n) { val a = ps[last]; val b = ps[(last + 1) % n]; val a2 = im[last]; side(sq, a2, a2 + (b - a), Hue.blue.copy(alpha = 0.75f), 2.dp, dash = true); arc(sq, Circle(a2, min(1.6, (b - a).len * 0.6)), (b - a).dir, m.turn, Hue.dot, 2.dp) }
            for (q in listOf(ps, im)) for (p in q) dot(sq, p, if (q === ps) Hue.blue else Hue.film)
            names(sq, set, ps.indices.flatMap { listOf(name(nm(it), ps[it], Hue.blue), name(nm(it) + "′", im[it], Hue.film)) }, Hue.paper) } } }
