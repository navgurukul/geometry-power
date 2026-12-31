package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min

// One question at a time, on squared paper. The answer is always acted out on the figure: what the learner's own answer would have made, and what is true.

/** What happened to one question: hints opened, what was said, whether it was right. */
@Stable
internal class Turn(val stage: Stage, val q: Quest) { var hints by mutableIntStateOf(0); var given by mutableStateOf<String?>(null); var right by mutableStateOf(false); val told get() = given != null; val bug get() = given?.let { g -> q.bugAnswers.entries.firstOrNull { it.value == g }?.key }
    fun say(text: String, ok: Boolean = text == q.answer, look: Look? = null, turned: Double? = null, guess: Double = 0.0) { if (told) return; given = text; right = ok; stage.answered(q, if (ok) q.answer else text, hints = hints, look = look, stage = q.stage, turned = turned, guess = guess) } }
/** Reads what was typed: right however it is written or rounded, and unread when it is no number. */
internal fun Turn.type(text: String, look: Look? = null, turned: Double? = null): Boolean { val truth = Exact.parse(q.answer)!!; return when (truth.judge(text)) { Exact.Typed.UNREAD -> false; Exact.Typed.OFF -> { say(Exact.parse(text)?.rational?.let { num(it) } ?: text, false, look, turned); true }; else -> { say(q.answer, true, look, turned); true } } }

@Composable
internal fun AskView(stage: Stage, q: Quest, onEnd: (right: Boolean) -> Unit) { val turn = remember(q) { Turn(stage, q) }; val onDone = { onEnd(turn.right) }; val sounds = LocalSounds.current; LaunchedEffect(q) { stage.asked() }; LaunchedEffect(turn.told) { if (turn.told) if (turn.right) sounds.good() else sounds.thud() }
    when (q) { is GrowSpot -> AskSpot(turn, q, onDone); is OtherSide -> AskSide(turn, q.a, q.a2, q.b, q.b2, q.k, q.form, q.turned, q.pair, true, onDone); is NameNumber -> AskSide(turn, q.a, q.a2, q.other, q.other * q.k, q.k, q.form, q.turned, q.pair, false, onDone); is FindNail -> AskNail(turn, q, onDone); is SameOrSpoilt -> AskSame(turn, q, onDone); is MapWay -> AskWay(turn, q, onDone); is TwoZooms -> AskZooms(turn, q, onDone); is WhatKeeps -> AskKeeps(turn, q, onDone) } }

/** Words, a scene and buttons: a hint as long as nothing is said, then one way on. */
@Composable
internal fun AskPage(turn: Turn, task: String, after: String, low: Int, onDone: () -> Unit, busy: Boolean = false, ready: Boolean = true, check: String = "", onCheck: () -> Unit = {}, also: String = "", stays: @Composable ColumnScope.() -> Unit = {}, hintHere: Boolean = true, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(Size) -> Unit) = Place(Hue.book, if (turn.told) after else task, if (turn.told) also else if (turn.hints > 0) turn.q.hints[turn.hints - 1] else "", low, pad = {
    stays(); if (turn.told) Go(Hue.book, "Next", !busy, onDone) else { pad(); if (hintHere) Line { if (turn.hints < turn.q.hints.size) Card("Hint") { turn.hints++ }; if (check.isNotEmpty()) Go(Hue.book, check, ready, onCheck) } } }) { area -> Canvas(Modifier.fillMaxSize()) { val g = 27.dp.toPx(); var y = g * 0.7f; while (y < size.height) { drawLine(Color(0x2A3E62C8), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += g }; drawLine(Color(0x40D93A24), Offset(11.dp.toPx(), 0f), Offset(11.dp.toPx(), size.height), 1.4f.dp.toPx()) }; scene(area) }
/** Digits, a half, a third by a slash. */
@Composable
internal fun Digits(t: Tone, value: String, says: String, after: String = "", onValue: (String) -> Unit) { Plate(t, listOf(says, value.ifEmpty { "?" }, after).filter { it.isNotEmpty() }.joinToString(" ")); MathKeys(value, onValue, Modifier.widthIn(max = 400.dp), listOf("1 2 3 4 5 6", "7 8 9 0 . /", "½ ⅓ ⅔ ¼ ¾ del"), 6) }

// ------------------------------------------------------------------------------------------------ squared paper from 0 to 12

internal fun paper(area: Size, left: Float): Plot { val s = min((area.width - left * 2.2f), (area.height - left * 1.35f)); val x = (area.width - s) / 2 + left * 0.35f; return Plot(Rect(Offset(x, (area.height - left - s).coerceAtLeast(0f) / 2 + left * 0.15f), Size(s, s)), Span(P.O, P(12, 12))) }
internal fun DrawScope.sheet(plot: Plot, set: GeoSetter, lines: Boolean = true) { val a = plot.at(P(0, 12)); val e = 7.dp.toPx(); drawRoundRect(Color(0x22000000), a - Offset(e - 2, e - 4), Size(plot.px(12.0) + 2 * e, plot.px(12.0) + 2 * e), CornerRadius(4.dp.toPx())); drawRoundRect(Hue.paper, a - Offset(e, e), Size(plot.px(12.0) + 2 * e, plot.px(12.0) + 2 * e), CornerRadius(4.dp.toPx())); if (lines) squares(plot, P.O, P(12, 12), set, Color(0xFF9DB4E6), Hue.book.ink) }
/** The line round what a wrong idea makes, or round a true copy laid on something. */
@Composable
internal fun rememberDashes(): Stroke { val d = LocalDensity.current; return remember(d) { with(d) { Stroke(2.7f.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))) } } }
/** A pin with a round flat head, to put on a place. */
internal fun DrawScope.pin(o: Offset, color: Color) { val u = 1.dp.toPx(); drawLine(Hue.night, o, o - Offset(0f, 21 * u), 2.4f * u, StrokeCap.Round); drawCircle(Hue.night, 9.5f * u, o - Offset(0f, 27 * u)); drawCircle(color, 7.8f * u, o - Offset(0f, 27 * u)); drawCircle(Color.White.copy(alpha = 0.75f), 2.2f * u, o - Offset(2.6f * u, 29.5f * u)); drawCircle(Hue.night, 2.6f * u, o) }
internal fun DrawScope.spot(o: Offset, color: Color, r: Float = 6.5f) { drawCircle(Color.White, (r + 2).dp.toPx(), o); drawCircle(color, r.dp.toPx(), o) }
private fun DrawScope.dashedLine(plot: Plot, a: P, b: P, color: Color, w: Float = 2f) = drawLine(color, plot.at(a), plot.at(b), w.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))

/** Put the pin where the spot lands. With lines it sits on corners of squares; without them it goes by eye. */
@Composable
private fun AskSpot(turn: Turn, q: GrowSpot, onDone: () -> Unit) { val t = Hue.book; val set = rememberGeo(); val stage = turn.stage; var pin by remember { mutableStateOf<P?>(null) }; val go = rememberEase(0.0, stage.still); val step = if (q.grid) 1.0 else 0.25; val keep = { p: P -> P((Math.round(p.x / step) * step).coerceIn(0.0, 12.0), (Math.round(p.y / step) * step).coerceIn(0.0, 12.0)) }; val sounds = LocalSounds.current
    val traps = listOf(Rule.fromShape(q.c, q.p, q.k.toDouble()), Rule.homeIsNail(q.p, q.k.toDouble()), Rule.oneWay(q.c, q.p, q.k.toDouble()), q.p).filter { it != q.q }
    // By eye: as much room as this learner's eye needs, but never so much that a wrong rule passes for the right one.
    val room = minOf(stage.slack(Sense.LENGTH, q.q far q.c).coerceIn(0.5, 1.6), traps.minOf { it far q.q } * 0.45)
    fun check() { val p = pin ?: return; if (q.grid) turn.say(place(p)) else { val near = p far q.q <= room; val bug = q.bugAnswers.values.firstOrNull { it != q.answer && traps.any { w -> place(w) == it && w far p <= 0.9 } }; turn.say(if (near) q.answer else bug ?: place(p), near) }; go.go(1.0, 1100) }
    val d = q.p - q.c; fun way(p: P) = listOfNotNull(if (p.x != 0.0) "${num(abs(p.x))} ${if (p.x > 0) "right" else "left"}" else null, if (p.y != 0.0) "${num(abs(p.y))} ${if (p.y > 0) "up" else "down"}" else null).joinToString(", ")
    val truth = if (q.grid) "from the nail, '${way(d)}' becomes '${way(d * q.k)}'." else "it lies on the thread through the nail, ${num(q.k)} times as far out."
    AskPage(turn, "Every spot goes '${num(q.k)} times' as far from the red nail. Where does the blue spot land?", when { turn.right -> "Yes: $truth"; turn.bug == Bug.SHAPE -> "You counted on from the 'spot'. Count from the nail: ${if (q.grid) "${way(d)} becomes ${way(d * q.k)}." else "${num(q.k)} times that far."}"; turn.bug == Bug.HOME -> "That fits a nail at (0, 0). This nail is at ${place(q.c)}: ${way(d)} becomes ${way(d * q.k)}."; turn.bug == Bug.ONE -> "You moved it only 'sideways'. Up and down must change too: ${way(d)} becomes ${way(d * q.k)}."; else -> "Look along the thread: $truth" }, 122, onDone, go.busy, pin != null, "It lands here", ::check, pad = { Nudges(t, "Pin") { by -> pin = keep((pin ?: P(6, 6)) + by * step.coerceAtLeast(0.5)); sounds.pop() } }) { area ->
        val left = with(LocalDensity.current) { 22.dp.toPx() }; val plot = remember(area) { paper(area, left) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Paper from 0 to 12 both ways. The nail is at ${place(q.c)}, the blue spot at ${place(q.p)}" + (pin?.let { ", your pin at ${place(it)}" } ?: ""); shows(Seen(if (turn.told) "TOLD" else "ASK", plot::at, q, pin)) }.fingerFor(turn.told, { o -> if (!turn.told) pin = keep(plot.back(o)); !turn.told }, { o, _ -> val p = keep(plot.back(o)); if (p != pin) { pin = p; if (q.grid) sounds.note(500.0 + 20 * p.x, 40, 0.1f) } })) { val p = Plot(plot.rect, plot.bounds); sheet(p, set, q.grid || turn.told)
            if (go.v > 0) { val u = (q.p - q.c); val k = q.k.toDouble(); val end = q.c + u * (if (k > 1) k * go.v else 1.0); thread(p, q.c, if (k > 1) end else q.p, Hue.gold, 3f); val n = if (k < 1) 2 else (k * (if (q.k.d == 1L) 1 else 2)).toInt(); val each = if (q.k.d == 1L) 1.0 else 0.5; if (go.v >= 1) for (i in 1..n) spot(p.at(q.c + u * (i * each)), Hue.night, 3.5f) }
            nail(p.at(q.c)); spot(p.at(q.p), Hue.blue); pin?.let { pin(p.at(it), if (turn.told && !turn.right) Color(0xFF9AA3B8) else Hue.gold) }; if (go.v >= 1) { spot(p.at(q.q), Hue.good, 8f); ringOn(p.at(q.q), 15f, Hue.good) } } } }

/** Both drawings are there. Where was the nail? */
@Composable
private fun AskNail(turn: Turn, q: FindNail, onDone: () -> Unit) { val t = Hue.book; val set = rememberGeo(); val path = remember { Path() }; var pin by remember { mutableStateOf<P?>(null) }; val go = rememberEase(0.0, turn.stage.still); val sounds = LocalSounds.current; val keep = { p: P -> P(Math.round(p.x).toDouble().coerceIn(0.0, 12.0), Math.round(p.y).toDouble().coerceIn(0.0, 12.0)) }; val look = remember { Look.of(q.ps) }
    val grown = q.k > 1.r
    AskPage(turn, "The pink shape is the blue one, with sides '${num(q.k)} times' as long. Where was the 'nail'?", when { turn.right -> "Yes. Every thread through a corner and its 'twin' runs back to that one place."; turn.bug == Bug.HOME -> "A nail may be 'anywhere', not only at (0, 0). The threads through twins meet at ${place(q.nail)}."; turn.bug == Bug.MIDDLE -> "The middle of the paper is not special. The threads through twins meet at '${place(q.nail)}'."; else -> "Put threads through a corner and its 'twin'. They all meet at ${place(q.nail)}: there it was." }, 122, onDone, go.busy, pin != null, "The nail was here", { turn.say(place(pin!!), look = look); go.go(1.0, 1300) }, pad = { Nudges(t, "Nail") { by -> pin = keep((pin ?: P(6, 6)) + by); sounds.pop() } }) { area ->
        val left = with(LocalDensity.current) { 22.dp.toPx() }; val plot = remember(area) { paper(area, left) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Paper from 0 to 12. Blue corners at ${q.ps.joinToString { place(it) }}. Their pink twins at ${q.qs.joinToString { place(it) }}"; shows(Seen(if (turn.told) "TOLD" else "ASK", plot::at, q, pin)) }.fingerFor(turn.told, { o -> if (!turn.told) pin = keep(plot.back(o)); !turn.told }, { o, _ -> pin = keep(plot.back(o)) })) { val p = Plot(plot.rect, plot.bounds); sheet(p, set)
            val first = if (grown) q.qs else q.ps; val last = if (grown) q.ps else q.qs; shaped(path, p, first, (if (grown) Hue.pink else Hue.blue).copy(alpha = 0.26f), if (grown) Hue.pink else Hue.blue); shaped(path, p, last, (if (grown) Hue.blue else Hue.pink).copy(alpha = 0.30f), if (grown) Hue.blue else Hue.pink)
            if (go.v > 0) for (i in q.ps.indices) { val far = if (grown) q.qs[i] else q.ps[i]; val a = turnOf(go.v, i, q.ps.size, 0.7); if (a > 0) thread(p, far, mix(far, q.nail, a), Hue.gold, 1.8f) }; for (i in q.ps.indices) { spot(p.at(q.ps[i]), Hue.blue, 4f); spot(p.at(q.qs[i]), Hue.pink, 4f) }
            pin?.let { if (!turn.told || !turn.right) nail(p.at(it), color = if (turn.told) Color(0xFF9AA3B8) else Hue.red) }; if (go.v >= 1) { nail(p.at(q.nail)); ringOn(p.at(q.nail), 17f, Hue.good) } } } }

// ------------------------------------------------------------------------------------------------ two pictures of one shape

/** The two outlines, each turned as it lies on the table, side by side or one above the other, whichever draws them larger. */
internal class TwoShapes(one: List<P>, two: List<P>, degOne: Double, degTwo: Double, area: Size, pad: Float, gap: Double) { val ps: List<P>; val qs: List<P>; val plot: Plot
    /** The corners in pixels, but with y up: so two of these can be mixed, and one glides into the other. */
    fun flat(of: List<P>, area: Size) = of.map { val o = plot.at(it); P(o.x.toDouble(), (area.height - o.y).toDouble()) }
    init { fun home(s: List<P>): List<P> { val lo = P(s.minOf { it.x }, s.minOf { it.y }); return s.map { it - lo } }; val w = { s: List<P> -> s.maxOf { it.x } }; val h = { s: List<P> -> s.maxOf { it.y } }; val a = home(one.map { spin(it, P.O, degOne) }); val b = home(two.map { spin(it, P.O, degTwo) }); val g = gap * maxOf(w(a), h(a), w(b), h(b))
        val beside = Span(P.O, P(w(a) + g + w(b), maxOf(h(a), h(b)))); val above = Span(P.O, P(maxOf(w(a), w(b)), h(a) + g + h(b))); val p1 = Plot.fit(beside, area, pad); val p2 = Plot.fit(above, area, pad)
        if (p1.scale >= p2.scale) { ps = a.map { it + P(0.0, (beside.h - h(a)) / 2) }; qs = b.map { it + P(w(a) + g, (beside.h - h(b)) / 2) }; plot = p1 } else { ps = a.map { it + P((above.w - w(a)) / 2, h(b) + g) }; qs = b.map { it + P((above.w - w(b)) / 2, 0.0) }; plot = p2 } } }
/** A number beside the side from [a] to [b], on the other side of it than [away], and as far out as its plate needs. */
private fun DrawScope.sideText(set: GeoSetter, plot: Plot, a: P, b: P, away: P, text: String, back: Color = Hue.night, ink: Color = Color.White) { val m = (a + b) / 2.0; val n = (b - a).unit.left.let { if (it dot (away - m) > 0) -it else it }; val t = set.set(text, display(16.sp, ink)); val far = abs(n.x) * ((t.w + 15.dp.toPx()) / 2).coerceAtLeast(12.5f.dp.toPx()) + abs(n.y) * (t.h + 9.dp.toPx()) / 2 + 5.dp.toPx(); pill(set, text, plot.at(m) + Offset((n.x * far).toFloat(), (-n.y * far).toFloat()), back, ink, 16) }

/** Side a became a2: how long is the other side now ([other]), or how many times as long is it? */
@Composable
private fun AskSide(turn: Turn, a: Rat, a2: Rat, b: Rat, b2: Rat, k: Rat, form: Outline, turned: Boolean, pair: Pair<String, String>, other: Boolean, onDone: () -> Unit) { val set = rememberGeo(); val path = remember { Path() }; val stage = turn.stage; val lie = remember { stage.pose() }; val tilt = remember { (if (stage.rng.nextBoolean()) 1 else -1) * (4 + 26 * lie.tilt) }; val by = remember { if (turned) listOf(90.0, -90.0, 180.0).random(stage.rng) else 0.0 }; var typed by remember { mutableStateOf("") }; var unread by remember { mutableStateOf(false) }; val go = rememberEase(0.0, stage.still); val one = form.corners(a.toDouble(), b.toDouble()); val two = form.corners(a2.toDouble(), b2.toDouble()); val look = remember { Look.of(one.map { spin(it, P.O, tilt) }) }
    fun check() { if (turn.type(typed, look, if (turned) abs(by) else null)) go.go(1.0, 900) else unread = true }
    val said = turn.given?.let { Exact.parse(it)?.toDouble() }; val dashes = rememberDashes()
    val task = if (other) "The ${pair.first} became a ${pair.second}, the same shape. How long is side '?'" else "The ${pair.first} became a ${pair.second}, the same shape. How many 'times' as long is every side?"
    val sum = if (other) "${num(b)} × ${num(k)} = '${num(b2)}'" else "${num(a2)} ÷ ${num(a)} = '${num(k)}'"
    AskPage(turn, if (unread) "That does not read as a number yet. $task" else task, when { turn.right -> if (other) "Yes: ${num(a)} became ${num(a2)}, so every side is ×${num(k)}, and $sum." else "Yes: $sum. Every side is that many times as long."
        turn.bug == Bug.ADD && other -> "${if (k > 1.r) "Adding the same length" else "Taking the same length off"} spoils the shape: see the dashed one. ${num(a2)} ÷ ${num(a)} = ${num(k)}, so $sum."; turn.bug == Bug.ADD -> "${num(a2 - a)} is how much 'longer' it is, not how many times: $sum."; turn.bug == Bug.ONE -> "You left this side as it was: see the dashed one. Every side goes ×${num(k)}: $sum."
        turn.bug == Bug.SHAPE -> "That counts only what was added on. The whole side: $sum."; turn.bug == Bug.BACK -> if (other) "That is the other way round: it ${if (k > 1.r) "shrinks" else "grows"}. Here every side goes ×${num(k)}: $sum." else "That number brings the new one 'back'. From old to new: $sum."; else -> if (other) "${num(a2)} ÷ ${num(a)} = ${num(k)}, for every side. So $sum." else "New ÷ old: $sum, the same for every side." }, 62, onDone, go.busy, typed.isNotEmpty(), "Check", ::check, pad = { Digits(Hue.book, typed, if (other) "side:" else "×") { typed = it; unread = false } }) { area ->
        val pad = with(LocalDensity.current) { 34.dp.toPx() }; val s = remember(area) { TwoShapes(one, two, tilt, tilt + by, area, pad, 0.28) }
        // What the learner's own number makes, from the same corner. It gets room of its own, unless it is so big that nothing else would be left to see.
        val wrong = remember(said, turn.right) { if (turn.right || said == null || said <= 0) null else (if (other) form.corners(a2.toDouble(), said) else form.corners(a.toDouble() * said, b.toDouble() * said)).takeIf { w -> w.maxOf { maxOf(it.x, it.y) } <= 2.2 * two.maxOf { maxOf(it.x, it.y) } } }
        val n = one.size - 1; val roomy = remember(area, wrong) { wrong?.let { TwoShapes(one, two + it, tilt, tilt + by, area, pad, 0.28) } }; val id = remember(area) { Plot(Rect(Offset.Zero, area), Span(P.O, P(area.width.toDouble(), area.height.toDouble()))) }
        val from = remember(s) { s.flat(s.ps + s.qs, area) }; val to = remember(roomy) { roomy?.let { it.flat(it.ps + it.qs, area) } }; val plot = s.plot
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two drawings of one shape. In the ${pair.first} the sides are ${num(a)}" + (if (other) " and ${num(b)}" else "") + ". In the ${pair.second} the side of ${num(a)} is ${num(a2)}"; shows(Seen(if (turn.told) "TOLD" else "ASK", plot::at, turn.q)) }) { val p = Plot(id.rect, id.bounds); val at = if (to == null) from else if (go.v >= 1) to else from.indices.map { mix(from[it], to[it], go.v) }; val ps = at.subList(0, n + 1); val qs = at.subList(n + 1, 2 * n + 2); shaped(path, p, ps, Color(0xFFCFE0FF), Hue.blue, 3f); shaped(path, p, qs, Color(0xFFFFDCE9), Hue.pink, 3f); val ma = centroid(ps); val mb = centroid(qs)
            if (go.v > 0 && to != null) { path.again(n + 1, true) { val end = to[2 * n + 2 + it]; p.at(if (go.v >= 1) end else mix(qs[it], end, go.v)) }; drawPath(path, Hue.night, style = dashes) }
            sideText(set, p, ps[0], ps[1], ma, num(a), Hue.blue); sideText(set, p, qs[0], qs[1], mb, num(a2), Hue.pink); if (other || turn.told) { sideText(set, p, ps[0], ps[n], ma, num(b), Hue.blue); sideText(set, p, qs[0], qs[n], mb, if (turn.told) num(b2) else "?", if (turn.told) Hue.good else Hue.gold, if (turn.told) Color.White else Hue.night) } } } }

/** Is the second a true copy? Afterwards the first grows until one side fits, and lies down on it. */
@Composable
private fun AskSame(turn: Turn, q: SameOrSpoilt, onDone: () -> Unit) { val path = remember { Path() }; val stage = turn.stage; val tilt = remember { (if (stage.rng.nextBoolean()) 1 else -1) * (3 + 37 * q.tilt) }; val go = rememberEase(0.0, stage.still); val look = remember { Look.of(q.ps.map { spin(it, P.O, tilt) }) }
    val span = { s: List<P> -> P(s.maxOf { it.x } - s.minOf { it.x }, s.maxOf { it.y } - s.minOf { it.y }) }; val a = span(q.ps); val b = span(q.qs)
    fun by(v: Double) = "'${roughly(v)} times'"
    val dashes = rememberDashes()
    fun say(w: String) { turn.say(w, look = look, guess = 0.5); go.go(1.0, 1200) }
    val why = when { q.how == How.TRUE -> if (turn.right) "Right: every side is ${by(b.x / a.x)} as long." else "It is a true copy: the blue one, grown, fits it. Every side is ${by(b.x / a.x)} as long."; q.same -> (if (turn.right) "Right: " else "It is a true copy: ") + "the same border all round a 'square' makes a bigger square."; else -> (if (turn.right) "Right: " else "Look: ") + (when (q.how) { How.BORDER -> "it is ${by(b.x / a.x)} as long one way, but ${by(b.y / a.y)} the other."; How.ONE_WAY -> "it grew only 'one way'."; else -> "one 'corner' was pulled out too far." }) + " The dashed one is a true copy." }
    AskPage(turn, "The blue one was made bigger. Is the pink one a 'true copy', the same shape?", why, 62, onDone, go.busy, pad = { Line { for (w in listOf(SameOrSpoilt.TRUE to "Yes, a true copy", SameOrSpoilt.SPOILT to "No, it is spoilt")) Card(w.second) { say(w.first) } } }) { area ->
        val pad = with(LocalDensity.current) { 24.dp.toPx() }; val s = remember(area) { TwoShapes(q.ps, q.qs, tilt, tilt, area, pad, 0.16) }; val plot = s.plot; val lift = centroid(q.ps); val big = remember { q.ps.map { spin(it * q.fit, P.O, tilt) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A blue shape and a bigger pink one beside it"; shows(Seen(if (turn.told) "TOLD" else "ASK", plot::at, q, lift)) }) { val p = Plot(plot.rect, plot.bounds); shaped(path, p, s.ps, Color(0xFFCFE0FF), Hue.blue, 3f); shaped(path, p, s.qs, Color(0xFFFFDCE9), Hue.pink, 3f)
            if (go.v > 0) { val mid = { x: List<P> -> P((x.minOf { it.x } + x.maxOf { it.x }) / 2, (x.minOf { it.y } + x.maxOf { it.y }) / 2) }; val to = if (q.box) mid(s.qs) - mid(big) else s.qs[q.shared] - big[q.shared]; path.again(big.size, true) { p.at(mix(s.ps[it], big[it] + to, go.v)) }; drawPath(path, Hue.blue.copy(alpha = 0.16f)); drawPath(path, Hue.night, style = dashes) } } } }

// ------------------------------------------------------------------------------------------------ on a map

/** The map, its road and the ruler are drawn in the same centimetres, so the straight thread is just as long as the road. */
@Composable
private fun AskWay(turn: Turn, q: MapWay, onDone: () -> Unit) { val set = rememberGeo(); val path = remember { Path() }; val stage = turn.stage; var typed by remember { mutableStateOf("") }; var unread by remember { mutableStateOf(false) }; val go = rememberEase(0.0, stage.still); val z = q.zoom != 1.r; val cm = q.cm.toDouble(); val road = remember { Road.make(stage.rng, cm, 0.7, 0.7, 11.3, 3.5) }; val whole = remember { road.thread() }
    // The lake lies where the road does not go.
    val lake = remember { listOf(P(1.9, 0.9), P(10.0, 0.9), P(6.0, 0.7), P(1.9, 3.3), P(10.0, 3.3), P(6.0, 3.5)).maxBy { l -> whole.minOf { it far l } }.takeIf { l -> whole.minOf { P((it.x - l.x) / 2.1, it.y - l.y).len } > 0.55 } }
    fun check() { if (turn.type(typed)) go.go(1.0, 1200) else unread = true }
    val note = if (z) "A map says '${q.scale}', and then it was copied ${times(q.zoom)}." else "The map says '${q.scale}'."; val task = if (q.toMap) "$note How many cm long is a road of ${num(q.km)} km on ${if (z) "the copy" else "it"}?" else "$note How many km long is ${if (z) "this road on the copy" else "the road"}?"; val one = "1 cm is ${num(q.now)} km"
    val sum = if (q.toMap) "${num(q.km)} ÷ ${num(q.now)} = '${num(q.cm)} cm'" else "${num(q.cm)} × ${num(q.now)} = '${num(q.km)} km'"
    AskPage(turn, if (unread) "That is no number yet. $task" else task, (if (turn.right) "Yes: " else if (turn.bug == Bug.BACK && z) "A bigger map puts 'less' land under 1 cm: " else if (turn.bug == Bug.BACK) "That is the other way round. " else "Lay it out cm by cm: ") + (if (z || q.ratio) "$one, so $sum." else "$sum."), 62, onDone, go.busy, typed.isNotEmpty(), "Check", ::check, pad = { Digits(Hue.book, typed, if (q.toMap) "cm:" else "km:") { typed = it; unread = false } }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (q.toMap) "A map with a road of ${num(q.km)} km" else "A map, and a thread as long as its road beside a ruler: ${num(q.cm)} cm"; shows(Seen(if (turn.told) "TOLD" else "ASK", { Offset(it.x.toFloat(), it.y.toFloat()) }, q)) }) { val step = min((size.width - 40.dp.toPx()) / 12f, (size.height - 100.dp.toPx()) / 4.4f); val x0 = (size.width - 12 * step) / 2; val high = 4.2f * step; val top = (size.height - high - 92.dp.toPx()).coerceAtLeast(8.dp.toPx()) / 2; val box = Rect(Offset(x0, top), Size(12 * step, high)); val r = CornerRadius(8.dp.toPx())
            drawRoundRect(Color(0xFFE6F3EA), box.topLeft, box.size, r); drawRoundRect(Color(0xFFCFE6BC), box.topLeft + Offset(0.5f * step, 0.4f * step), Size(2.2f * step, 1.1f * step), r); drawRoundRect(Color(0xFFF1E5AE), box.topLeft + Offset(8.6f * step, 2.6f * step), Size(2.6f * step, 1.2f * step), r); lake?.let { drawOval(Color(0xFF9FD0E6), box.topLeft + Offset((it.x.toFloat() - 0.85f) * step, high - (it.y.toFloat() + 0.4f) * step), Size(1.7f * step, 0.8f * step)) }; drawRoundRect(Hue.map.key, box.topLeft, box.size, r, style = Stroke(1.8f.dp.toPx()))
            path.again(whole.size, false) { Offset(x0 + (whole[it].x * step).toFloat(), top + high - (whole[it].y * step).toFloat()) }; drawPath(path, Color(0xFF7D8894), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round)); drawPath(path, Color(0xFFFFF6DE), style = Stroke(6.5f.dp.toPx(), cap = StrokeCap.Round)); drawPath(path, Color(0xFFF0482F), style = Stroke(2.6f.dp.toPx(), cap = StrokeCap.Round)); for (e in listOf(whole.first(), whole.last())) { val o = Offset(x0 + (e.x * step).toFloat(), top + high - (e.y * step).toFloat()); drawCircle(Color.White, 6.dp.toPx(), o); drawCircle(Hue.map.key, 6.dp.toPx(), o, style = Stroke(3.dp.toPx())) }
            pill(set, if (q.toMap || turn.told) "${num(q.km)} km" else "? km", Offset(size.width / 2, top), Hue.map.key); val o = Offset(x0, top + high + 48.dp.toPx())
            // The thread pulled straight over a ruler, one centimetre at a time.
            drawRoundRect(Color(0xFFFFE08A), o + Offset(-5.dp.toPx(), 6.dp.toPx()), Size(12 * step + 10.dp.toPx(), 30.dp.toPx()), CornerRadius(4.dp.toPx())); for (i in 0..12) { val x = o.x + step * i; drawLine(Color(0xFF3A2C05), Offset(x, o.y + 6.dp.toPx()), Offset(x, o.y + 16.dp.toPx()), 1.6.dp.toPx()); if (i > 0) { val g = set.set("$i", sans(12.sp, Color(0xFF3A2C05), FontWeight.Bold)); g.draw(this, Offset(x - g.w / 2, o.y + 17.dp.toPx())) } }
            if (!q.toMap || turn.told) { val long = step * cm.toFloat() * (if (q.toMap) go.v.toFloat() else 1f); drawLine(Color(0xFF7C1206), o, o + Offset(long, 0f), 5.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFF0482F), o, o + Offset(long, 0f), 3.dp.toPx(), StrokeCap.Round) } else pill(set, "? cm", o + Offset(step * 6, -12.dp.toPx()), Hue.gold, Hue.night)
            if (go.v > 0) { val y0 = o.y - 4.dp.toPx(); for (i in 0 until Math.ceil(cm).toInt()) if (go.v * cm > i) { val w = min(1.0, cm - i).toFloat(); drawArc(Hue.map.key, 180f, 180f, false, Offset(o.x + step * i, y0 - step * 0.45f), Size(step * w, step * 0.9f), style = Stroke(2.dp.toPx())) }; pill(set, "each cm: ${num(q.now)} km", Offset(size.width / 2, y0 - step * 0.45f - 14.dp.toPx()), Hue.map.key, size = 15) } } } }

// ------------------------------------------------------------------------------------------------ one zoom after another

@Composable
private fun AskZooms(turn: Turn, q: TwoZooms, onDone: () -> Unit) { val set = rememberGeo(); val path = remember { Path() }; val stage = turn.stage; var typed by remember { mutableStateOf("") }; var unread by remember { mutableStateOf(false) }; val go = rememberEase(0.0, stage.still); val k1 = q.k1.toDouble(); val unit = 12
    fun check() { if (turn.type(typed)) go.go(1.0, 1900) else unread = true }
    val a = unit.r; val b = a * q.k1; val c = if (q.undo) a else b * q.k2!!; val end = c.toDouble()
    val task = if (q.undo) "A drawing was copied ${times(q.k1)}. Which number brings the copy back to the 'old size'?" else "A drawing is copied ${times(q.k1)}, and that copy is copied ${times(q.k2!!)}. What is that in 'one' go?"; val truth = if (q.undo) "$unit becomes ${num(b)}, and ${num(b)} × ${num(1.r / q.k1)} = $unit" else "$unit becomes ${num(b)}, then ${num(c)}"
    AskPage(turn, if (unread) "That is no number yet. $task" else task, when { turn.right -> if (q.undo) "Yes: $truth again." else "Yes: $truth. That is '${times(q.k1 * q.k2!!)}'."; turn.bug == Bug.ZOOMS && !q.undo -> "Adding gives ${num(q.k1 + q.k2!!)}. But the second zoom takes hold of the new length: $truth, '×${num(q.k1 * q.k2)}'."; else -> "Try it on a line of $unit: $truth. " + if (q.undo) "So '${times(1.r / q.k1)}'." else "That is '×${num(q.k1 * q.k2!!)}'." }, 62, onDone, go.busy, typed.isNotEmpty(), "Check", ::check, pad = { Digits(Hue.book, typed, "×") { typed = it; unread = false } }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A pencil $unit long" + if (go.v > 0) ", then ${num(b)}, then ${num(c)}" else ", and empty places for its copies"; shows(Seen(if (turn.told) "TOLD" else "ASK", { Offset(it.x.toFloat(), it.y.toFloat()) }, q)) }) { val m = 24.dp.toPx(); val most = maxOf(12.0, 12 * k1, end); val wide = size.width - 2 * m - 26.dp.toPx(); val u = wide * mix(P(0.45 / 12, 0), P(1 / most, 0), smooth(go.v * 5)).x.toFloat(); val row = size.height / 3.2f; val texts = listOf("$unit", num(b), num(c)); val longs = listOf(12.0, 12 * k1, end); val ks = listOf(times(q.k1), if (q.undo) times(1.r / q.k1) else times(q.k2!!))
            for (i in 0..2) { val y = row * (0.62f + i); val t = if (i == 0) 1.0 else turnOf(go.v, i - 1, 2, 0.1); if (i == 0 || t > 0) { val long = if (i == 0) 12.0 else longs[i - 1] + (longs[i] - longs[i - 1]) * t; pencil(path, Offset(m, y), u * long.toFloat()); if (i == 0 || t >= 1) pill(set, texts[i], Offset(m + u * long.toFloat() / 2, y + 26.dp.toPx())) } else { drawRoundRect(Hue.book.ink.copy(alpha = 0.4f), Offset(m, y - 10.dp.toPx()), Size(u * 12f, 20.dp.toPx()), CornerRadius(6.dp.toPx()), style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))); pill(set, "?", Offset(m + u * 6, y), Hue.gold, Hue.night) }
                if (i < 2) { val h = row * 0.36f; val x = size.width - 44.dp.toPx(); val y0 = y + row * 0.32f; drawLine(Hue.book.key, Offset(x, y0), Offset(x, y0 + h), 2.4f.dp.toPx(), StrokeCap.Round); for (s in listOf(-1, 1)) drawLine(Hue.book.key, Offset(x, y0 + h), Offset(x + s * 6.dp.toPx(), y0 + h - 8.dp.toPx()), 2.4f.dp.toPx(), StrokeCap.Round); pill(set, if (q.undo && i == 1 && !turn.told) "× ?" else ks[i], Offset(x - 40.dp.toPx(), y0 + h / 2), Hue.book.key) } } } } }
/** A pencil lying flat, its point at the right. Its thickness goes with its length, so every copy is a true copy. */
private fun DrawScope.pencil(p: Path, o: Offset, long: Float) { val h = long * 0.08f; val tip = min(h * 1.3f, long * 0.3f); drawRect(Color(0xFFF08BA8), o - Offset(0f, h / 2), Size(min(h * 0.6f, long * 0.15f), h)); val x0 = o.x + min(h * 0.6f, long * 0.15f); drawRect(Color(0xFF2F9E8F), Offset(x0, o.y - h / 2), Size(o.x + long - tip - x0, h)); drawRect(Color(0xFF6CC9BC), Offset(x0, o.y - h / 6), Size(o.x + long - tip - x0, h / 3)); p.rewind(); p.moveTo(o.x + long - tip, o.y - h / 2); p.lineTo(o.x + long, o.y); p.lineTo(o.x + long - tip, o.y + h / 2); p.close(); drawPath(p, Color(0xFFF2D3A0)); p.rewind(); p.moveTo(o.x + long - tip * 0.35f, o.y - h * 0.175f); p.lineTo(o.x + long, o.y); p.lineTo(o.x + long - tip * 0.35f, o.y + h * 0.175f); p.close(); drawPath(p, Hue.night) }

// ------------------------------------------------------------------------------------------------ always, sometimes, never

/** A claim, and a figure to try it on before judging it: the nail can be carried anywhere, and the number changed. The measures come only afterwards. Without a picture, the first hint brings the copy. */
@Composable
private fun AskKeeps(turn: Turn, q: WhatKeeps, onDone: () -> Unit) { val set = rememberGeo(); val path = remember { Path() }; val stage = turn.stage; val sounds = LocalSounds.current; val ps = remember { val by = stage.rng.nextDouble(-60.0, 60.0); listOf(P(3.6, 3.7), P(6.6, 3.7), P(5.9, 7.0), P(4.1, 6.4)).map { spin(it, P(5.1, 5.3), by) } }; var c by remember { mutableStateOf(NAILS.random(stage.rng)) }; var k by remember { mutableStateOf(TRIES.random(stage.rng)) }
    val num = rememberEase(if (q.picture) k.toDouble() else 1.0, stage.still); val see = q.picture || turn.told || turn.hints > 0; LaunchedEffect(see) { if (see) num.go(k.toDouble(), 900) }; val look = remember { Look.of(ps) }; val corner = remember { IntArray(1) }
    fun say(w: String) = turn.say(w, look = look, guess = 0.33)
    val ask = "Is this true 'always, sometimes or never'?"
    AskPage(turn, if (turn.hints > 0) ask else if (q.picture) "Try it: carry the 'nail', and change the number. $ask" else "A copy may be bigger or smaller, and the nail anywhere. $ask", if (turn.right) "Yes, '${q.answer}'. ${q.claim.why}" else "It is '${q.answer}': ${q.claim.why.replaceFirstChar { it.lowercase() }}", 122, onDone, also = if (turn.right) "" else "Carry the nail about, and look again.", hintHere = false,
        stays = { if (see || turn.hints < q.hints.size) Line { if (see) for (x in TRIES) Card(times(x), k == x) { k = x; num.go(x.toDouble(), 500); sounds.pop() }; if (!turn.told && turn.hints < q.hints.size) Card("Hint") { turn.hints++ } } }, pad = { Line { for (w in WhatKeeps.SAYS) Card(w, size = 19) { say(w) } } }) { area ->
        val top = with(LocalDensity.current) { 78.dp.toPx() * fontScale }; val plot = remember(area, top) { val s = min(area.width / 10.4f, (area.height - top) / 8.6f); Plot(Rect(Offset(0f, top), Size(area.width, area.height - top)), Span(P(5.2 - area.width / s / 2.0, 5.2 - (area.height - top) / s / 2.0), P(5.2 + area.width / s / 2.0, 5.2 + (area.height - top) / s / 2.0))) }
        val put = { o: Offset -> c = plot.bounds.wider(-0.7).keep(plot.back(o)) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (see) "A shape, a nail, and the copy ${times(k)}" else "A shape and a nail"; shows(Seen(if (turn.told) "TOLD" else "ASK", plot::at, q, c)) }.fingerFor(see, { see }, { o, _ -> put(o) }, { o, tap -> if (tap) put(o) })) { val p = Plot(plot.rect, plot.bounds); val g = num.v; val big = g > 1; val qs = ps.map { Rule.truth(c, it, g) }
            if (see) shaped(path, p, if (big) qs else ps, (if (big) Hue.pink else Hue.blue).copy(alpha = 0.22f), if (big) Hue.pink else Hue.blue, 3f); shaped(path, p, if (big || !see) ps else qs, (if (big || !see) Hue.blue else Hue.pink).copy(alpha = 0.26f), if (big || !see) Hue.blue else Hue.pink, 3f)
            if (turn.told) when (q.claim) { Claim.CORNERS -> { fun seat(s: List<P>, i: Int): P { return s[i] + (s[i] - centroid(s)).unit * 0.6 }; fun room(i: Int): Double { val a = seat(ps, i); val b = seat(qs, i); return minOf(a far c + P(0.0, 0.3), b far c + P(0.0, 0.3), (a far b) * 1.2) }
                if (room(corner[0]) < 1.3) corner[0] = ps.indices.maxBy(::room); val i = corner[0]; for (s in listOf(ps, qs)) pill(set, "${Math.round(angle(s[(i + 3) % 4], s[i], s[(i + 1) % 4]))}°", p.at(seat(s, i)), if (s === ps) Hue.blue else Hue.pink, size = 15) }; Claim.PARALLEL -> for (s in listOf(ps, qs)) drawLine(Hue.night, p.at(s[0]), p.at(s[1]), 6.dp.toPx(), StrokeCap.Round); Claim.LENGTHS -> for (s in listOf(ps, qs)) { val m = (s[0] + s[1]) / 2.0; pill(set, soft(s[0] far s[1]), p.at(m + (m - centroid(s)).unit * 0.5), if (s === ps) Hue.blue else Hue.pink, size = 15) }; Claim.STILL_INSIDE -> pill(set, if (holds(ps, c)) "inside" else "outside", p.at(c) + Offset(0f, 21.dp.toPx())); else -> for (i in ps.indices) thread(p, c, if (big) qs[i] else ps[i], Hue.gold, 1.6f) }
            nail(p.at(c)); if (see) ringOn(p.at(c) - Offset(0f, 8.dp.toPx()), 18f, Hue.gold) }
        ClaimCard(q.claim.says, Modifier.align(androidx.compose.ui.Alignment.TopCenter))
        if (see) for ((n, x) in listOf("The nail inside the shape" to centroid(ps), "The nail outside" to P(8.4, 2.6))) QuietSpot(n, plot.at(x)) { c = x } } }
/** Numbers to try, all of which keep the copy on the paper, and places where the nail may lie at first. */
private val TRIES = listOf(HALF, rat(3, 4), rat(3, 2)); private val NAILS = listOf(P(1.8, 2.8), P(8.4, 3.0), P(1.9, 7.0))
@Composable private fun ClaimCard(text: String, modifier: Modifier) = androidx.compose.foundation.layout.Box(modifier.then(Modifier.widthIn(max = 330.dp))) { org.navgurukul.geometry.kit.Sheet(color = Color(0xFFFFFDF6)) { Geo("“$text”", style = sans(19.sp, Hue.book.ink, FontWeight.Bold, androidx.compose.ui.text.style.TextAlign.Center)) } }
