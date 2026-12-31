package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.math.round

// For each wrong rule, one thing to do on the light box that it cannot survive, then one question it would get wrong.

/** A cut-out letter F: everybody sees when it leans over or comes out backwards. Its lowest left corner is the first, its top left the fifth-last. */
private val F = listOf(P(0, 0), P(1, 0), P(1, 2), P(2.4, 2), P(2.4, 3), P(1, 3), P(1, 4), P(3, 4), P(3, 5), P(0, 5)).map { it * 0.9 }
private const val FOOT = 0; private const val TIP = 8; private const val HEEL = 9
private val MIDDLE = P(1.35, 2.25)

/**
 * One thing to do. [pin] and [turn]: pull the film round until it has turned so far. [push]: push it along that arrow. [run]: a button lets the film do this by itself.
 * [mark] draws on top; it is given how the film lies now and how much is done, 0 to 1.
 */
private class Deed(val say: String, val then: String, val at: P, val pin: P? = null, val turn: Double = 0.0, val push: P? = null, val run: Move? = null, val button: String = "", val prints: List<Move> = emptyList(), val goal: Move? = null, val under: String = "", val tags: (Move, Double) -> List<Tag> = { _, _ -> emptyList() }, val plate: ((Move, Double) -> String)? = null, val most: String = "", val mark: DrawScope.(Plot, Move, Double) -> Unit = { _, _, _ -> }) { val ps = shift(F, at); val mid = MIDDLE + at }

private val ORANGE = Color(0xFFD97A00); private val GREEN = Color(0xFF1E8A4C)
private fun DrawScope.thread(p: Plot, a: P, b: P, color: Color) { if ((a far b) < 0.05) return; side(p, a, b, Color.White, 6.dp); side(p, a, b, color, 3.dp); drawCircle(color, 4.dp.toPx(), p.at(a)); drawCircle(color, 4.dp.toPx(), p.at(b)) }
private fun DrawScope.star(p: Plot, c: P, color: Color) { val o = p.at(c); val r = 9.dp.toPx(); drawCircle(Color.White, r, o); drawCircle(color, r, o, style = Stroke(2.5.dp.toPx())); drawLine(color, o - Offset(r, 0f), o + Offset(r, 0f), 2.dp.toPx()); drawLine(color, o - Offset(0f, r), o + Offset(0f, r), 2.dp.toPx()); p.ink.dot(o, r) }
private fun DrawScope.misses(p: Plot, ps: List<P>, now: Move, goal: Move, which: List<Int>) { for (i in which) { val a = now.apply(ps[i]); val b = goal.apply(ps[i]); if ((a far b) > 0.2) arrow(p, a, b, ORANGE, 3.dp) else { drawCircle(GREEN, 12.dp.toPx(), p.at(b), style = Stroke(3.dp.toPx())) } } }

private fun deeds(bug: String): List<Deed> = when (bug) {
    Bug.MIDDLE -> { val pin = P(-3.0, -4.0); val at = P(-1.5, 0.4); listOf(
        Deed("Pull the film round the pin, which is 'not' on the F.", "The F's 'middle' travelled too. Only the pin stayed.", at, pin, -90.0, under = "Watch the star in its middle.", tags = { _, _ -> listOf(name("pin", pin, Hue.dot, 17f)) }) { p, m, _ -> val c = MIDDLE + at; arc(p, Circle(pin, c far pin), (c - pin).dir, short(m.turn), ORANGE, 3.dp); side(p, pin, m.apply(c), ORANGE.copy(alpha = 0.6f), 2.dp, dash = true); star(p, m.apply(c), ORANGE) },
        Deed("Now the pin 'is' in its middle, so pull again.", "Same turn, another pin, 'another place'.", at, MIDDLE + at, -90.0, prints = listOf(Move.spin(pin, -90.0)), under = "Your first print is still there.") { p, m, _ -> star(p, m.apply(MIDDLE + at), ORANGE) }) }
    Bug.CORNER -> { val pin = P(-4.0, -3.4); val at = P(-1.8, -0.6); val c = F[FOOT] + at; listOf(
        Deed("A thread ties the 'nearest corner' to the pin. Pull the film.", "The corner 'moved', but its thread never got longer.", at, pin, -90.0, plate = { m, _ -> "thread " + num(m.apply(c) far pin) + " squares" }) { p, m, _ -> arc(p, Circle(pin, c far pin), (c - pin).dir, short(m.turn), ORANGE.copy(alpha = 0.6f), 2.dp, dash = true); thread(p, pin, m.apply(c), ORANGE) },
        Deed("Now the pin is 'in' that corner. Pull again.", "Only 'now' does the corner stay. The pin decides.", at, c, -90.0, prints = listOf(Move.spin(pin, -90.0)), plate = { _, _ -> "thread 0 squares" })) }
    Bug.WAY -> { val pin = P(0.0, -3.4); val at = P(-1.3, -0.4); fun two(first: Boolean, d: Double, say: String, then: String) = Deed(say, then, at, pin, d, prints = if (first) emptyList() else listOf(Move.spin(pin, 90.0)), plate = { m, _ -> amount(short(m.turn), false) }, most = AMOUNT) { p, m, _ -> val c = MIDDLE + at; arc(p, Circle(pin, c far pin), (c - pin).dir, short(m.turn), ORANGE, 3.dp) }
        listOf(two(true, 90.0, "Pull it a quarter turn 'anticlockwise'.", "Against the clock. That leaves a print."), two(false, -90.0, "Same pin, same quarter. Now pull it 'clockwise'.", "'Two' ways round, two places. So always say which.")) }
    Bug.HALF -> { val pin = P(2.0, 1.0); val at = P(-5.6, -1.2); val goal = Move.spin(pin, 90.0); val a = F[TIP] + at; val h = mid(a, goal.apply(a)); val tags: (Move, Double) -> List<Tag> = { _, _ -> listOf(name("A", a, Hue.blue), name("A′", goal.apply(a), Hue.film)) }
        listOf(Deed("The pin is 'halfway' from A to A′. Pull till A gets there.", "A is home. But all the other corners 'miss'.", at, h, 180.0, goal = goal, tags = tags) { p, m, k -> thread(p, h, m.apply(a), ORANGE); if (k >= 1) misses(p, shift(F, at), m, goal, listOf(FOOT, HEEL, TIP)) },
            Deed("Another pin, just as far from A as from A′. Pull again.", "Now 'every' corner is home, after a quarter turn.", at, pin, 90.0, goal = goal, tags = tags) { p, m, k -> thread(p, pin, m.apply(a), ORANGE); side(p, pin, goal.apply(a), ORANGE.copy(alpha = 0.6f), 2.dp, dash = true); if (k >= 1) misses(p, shift(F, at), m, goal, listOf(FOOT, HEEL, TIP)) }) }
    Bug.GAP -> { val at = P(-5.6, -2.2); val a = F[HEEL] + at; val v = P(6.0, 0.0); val right = F[TIP].x + at.x; listOf(
        Deed("Push the F 'until' its corner A has gone 6 squares.", "A went 6. The 'gap' is only ${num(6 - 2.7)}: the F fills the rest.", at, push = v, under = "The thread is tied to that corner.", plate = { m, _ -> "A: ${num(m.step.x)}   gap: ${num((m.step.x - 2.7).coerceAtLeast(0.0))}" }, tags = { m, _ -> listOf(name("A", a, Hue.blue), name("A′", m.apply(a), Hue.film)) }) { p, m, _ -> thread(p, a, m.apply(a), ORANGE); val l = m.apply(P(F[FOOT].x + at.x, at.y - 0.8)); if (l.x > right + 0.1) { side(p, P(right, l.y), l, GREEN, 3.dp); for (e in listOf(P(right, l.y), l)) side(p, e - P(0, 0.35), e + P(0, 0.35), GREEN, 3.dp) } }) }
    Bug.MIRROR -> { val at = P(-4.4, 0.6); val v = P(6.0, -2.0); val tail = P(-2.8, -0.6); listOf(
        Deed("Push the F along the arrow.", "It 'slid'. It still reads as an F.", at, push = v) { p, _, _ -> arrow(p, tail, tail + v, ORANGE, 4.dp) },
        Deed("Now see what a 'mirror' on that arrow would do.", "It comes out 'backwards'. No slide ever does that.", at, run = Move.flip(tail, tail + v), button = "Flip it over", prints = listOf(Move.slide(v))) { p, _, _ -> side(p, tail - v * 0.4, tail + v * 1.2, GREEN.copy(alpha = 0.7f), 2.dp, dash = true); arrow(p, tail, tail + v, ORANGE, 4.dp) }) }
    else -> { val at = P(-5.2, -4.2); val v = P(5.0, 5.0); val lean = Move.spin(MIDDLE + at, 45.0) then Move.slide(v); val two = listOf(TIP, FOOT); fun lens(m: Move) = two.joinToString(if (abs((m.apply(F[TIP] + at) far (F[TIP] + at)) - (m.apply(F[FOOT] + at) far (F[FOOT] + at))) < 0.05) " = " else " ≠ ") { num(m.apply(F[it] + at) far (F[it] + at)) }
        listOf(Deed("Two threads, two corners. Push the F along the arrow.", "'Same' length, same direction. That is a slide.", at, push = v, plate = { m, _ -> lens(m) }) { p, m, _ -> arrow(p, P(0.6, -5.4), P(0.6, -5.4) + v, Color(0xFF8A97A0), 3.dp); for (i in two) thread(p, F[i] + at, m.apply(F[i] + at), if (i == TIP) ORANGE else GREEN) },
            Deed("Now let it 'turn' to face the way it goes.", "The threads are 'different' now. So that is no slide.", at, run = lean, button = "Let it turn", prints = listOf(Move.slide(v)), plate = { m, _ -> lens(m) }) { p, m, _ -> arrow(p, P(0.6, -5.4), P(0.6, -5.4) + v, Color(0xFF8A97A0), 3.dp); for (i in two) thread(p, F[i] + at, m.apply(F[i] + at), if (i == TIP) ORANGE else GREEN) }) } }

@Composable
internal fun Mend(stage: Stage, bug: String) { var n by remember { mutableIntStateOf(0) }; val ds = remember { if (bug == Bug.ROUND) emptyList() else deeds(bug) }; val steps = if (bug == Bug.ROUND) 1 else ds.size; val q = remember { Make.showing(bug, stage.rng, stage.world) }
    key(n) { if (n >= steps) AskView(stage, q) { stage.done() } else if (bug == Bug.ROUND) CupRound(stage) { n++ } else DoIt(stage, ds[n], n == steps - 1) { n++ } } }

@Composable
private fun DoIt(stage: Stage, d: Deed, last: Boolean, onNext: () -> Unit) { val t = Hue.shop; val sounds = LocalSounds.current; val set = rememberNames(); val table = rememberTable(stage, catch = 9.0); remember { table.pin = d.pin }; val run = rememberEase(0.0, stage.still); var along by remember { mutableDoubleStateOf(0.0) }; var from by remember { mutableStateOf(P.O) }
    val glide = rememberEase(0.0, stage.still); val slid = if (glide.busy) glide.v else along; val part = when { d.pin != null -> (table.turn / d.turn).coerceIn(-1.0, 1.0); d.push != null -> slid; else -> run.v }
    val move = when { d.pin != null -> table.move; d.push != null -> Move.slide(d.push * slid); d.run!!.way == Move.Way.FLIP -> Move.STAY; else -> { val c = d.mid; Move.spin(c, d.run.turn.let(::short) * part) then Move.slide((d.run.apply(c) - c) * part) } }
    val over = d.pin != null && abs(table.turn - d.turn) < 1e-6 && !table.held && !table.live || d.push != null && !glide.busy && along >= 1.0 - 1e-9 || d.run != null && run.v >= 1; var did by remember { mutableStateOf(false) }; if (over && !did) { did = true; sounds.good() }
    fun step(by: Double) { val to = (along + by).coerceIn(0.0, 1.0); glide.set(along); along = to; glide.go(to, 260) }; val far = d.push?.len ?: 1.0
    Place(t, if (did) d.then else d.say, if (did) "" else d.under, also = listOf(d.then to ""), pad = {
        d.plate?.let { Plate(t, it(move, part), most = d.most) }; if (did) Go(t, if (last) "One question" else "Next", onTap = onNext) else if (d.pin != null) Line(14) { Key(t, "Turn anticlockwise", Icon.ANTI) { table.nudge(15.0) }; Key(t, "Turn clockwise", Icon.CLOCK) { table.nudge(-15.0) } }
        else if (d.push != null) Line(14) { Key(t, "Push it back", Icon.LEFT, lean = -d.push.dir.toFloat()) { step(-1 / round(far)) }; Key(t, "Push it on", Icon.RIGHT, lean = -d.push.dir.toFloat()) { step(1 / round(far)) } } else Go(t, d.button, !run.busy) { run.go(1.0, 1400) } }, low = if (d.plate != null) 113 else 64) { area ->
        LightBox(area, "A film with the letter F over its paper print", { box -> val u = box.scale; Modifier.finger(onDown = { o -> from = box.back(o) / SQ; if (d.pin != null && !did) table.hold(); along = slid; glide.set(slid); !did && d.run == null }, onMove = { o, by -> val p = box.back(o) / SQ; if (d.pin != null) table.pull(from, p, 0.5) else if (d.push != null) { val w = P(by.x / u / SQ, -by.y / u / SQ); along = (along + (w dot d.push.unit) / far).coerceIn(0.0, 1.0) }; from = p }, onUp = { _, _ -> if (d.pin != null) table.let() else if (d.push != null) { if (along > 0.94) { along = 1.0 } else { val s = round(along * round(far)) / round(far); glide.set(along); along = s; glide.go(s, 200) } } }) }, { Seen(if (did) "DID" else "DO", { p -> it.at(p * SQ) }, table, d.pin) }) { box -> val p = Plot(box.rect, Span(box.bounds.lo / SQ, box.bounds.hi / SQ))
            crosses(box, SQ, Color(0xFFD9A58E), 2.5.dp.toPx()); d.goal?.let { val g = it.apply(d.ps); area(p, g, Hue.film.copy(alpha = 0.16f)); shape(p, g, Hue.film, null, 2.dp, dash = true) }; for (m in d.prints) { area(p, m.apply(d.ps), Color(0x22443B66)); shape(p, m.apply(d.ps), Color(0xFF8B7F9E), null, 2.dp) }
            area(p, d.ps, Hue.blue.copy(alpha = 0.18f)); shape(p, d.ps, Hue.blue, null, 2.dp); val now = if (d.run?.way == Move.Way.FLIP) turnedOver(d.ps, d.run, part) else move.apply(d.ps); area(p, now, Hue.film.copy(alpha = 0.42f)); shape(p, now, Hue.film, null); val mk = d.mark; mk(p, move, if (did) 1.0 else part.coerceIn(0.0, 0.99))
            d.pin?.let { pushPin(p.at(it)); p.ink.dot(p.at(it), 13.dp.toPx()) }; val ts = d.tags(move, part); if (ts.isNotEmpty()) names(p, set, ts, Hue.paper) } } }
/** Lifted and turned over its line, seen from above: first it gets narrower, then wide again on the other side. */
private fun turnedOver(ps: List<P>, m: Move, k: Double) = ps.map { a -> val b = m.apply(a); val c = mid(a, b); c + (a - c) * kotlin.math.cos(Math.PI * k) }

// ------------------------------------------------------------------------------------------------ carried round a table

@Composable
private fun CupRound(stage: Stage, onNext: () -> Unit) { val t = Hue.shop; val sounds = LocalSounds.current; var fixed by remember { mutableStateOf(false) }; var a by remember { mutableDoubleStateOf(180.0) }; var gone by remember { mutableDoubleStateOf(0.0) }; var said by remember { mutableStateOf<Boolean?>(null) }; val glide = rememberEase(180.0, stage.still); var last by remember { mutableStateOf(P.O) }
    val far = abs(gone) >= 170; val done = far && !fixed && said == null; val dir = if (glide.busy) glide.v else a; val r = 5.2
    fun step(d: Double) { val from = dir; a += d; gone += d; glide.set(from); glide.go(a, 260) }
    Place(t, if (!fixed) (if (said != null) (if (said == false) "Right. It still 'faces' the same way: it only slid." else "Look at the handle: it never 'turned'.") else if (far) "It went 'round' the table. Did the cup itself 'turn'?" else "Carry the cup 'round' the table, its handle always to the right.") else if (far) "Now it 'turned', for the table turned under it." else "Now the cup 'stands' on a table that turns. Pull it round.",
        if (!fixed && !far) "Pull it with a finger, or use the arrows." else if (fixed && far) "To turn is to face another way." else "", also = listOf(if (fixed) "Now it 'turned', for the table turned under it." to "To turn is to face another way." else "It went 'round' the table. Did the cup itself 'turn'?" to ""), pad = {
        if (done) Line { Card("Yes, it turned") { said = true; sounds.pop() }; Card("No, it did not") { said = false; sounds.good() } } else if (said != null && !fixed) Go(t, "And on a turning table?") { fixed = true; a = 180.0; glide.set(180.0); gone = 0.0 } else if (fixed && far) Go(t, "One question", onTap = onNext) else Line(14) { Key(t, "Round anticlockwise", Icon.ANTI) { step(30.0) }; Key(t, "Round clockwise", Icon.CLOCK) { step(-30.0) } } }, low = 60) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-7.4, -7.4), P(7.4, 7.4))) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A round table from above, with a cup"; shows(Seen(if (fixed) "TURNS" else "CARRY", plot::at, dir)) }.finger(onDown = { last = plot.back(it); a = dir; glide.set(a); !far }, onMove = { o, _ -> val p = plot.back(o); if (!far && p.len > 1 && last.len > 1) { val d = short(p.dir - last.dir); a += d; gone += d }; last = p })) { val p = Plot(plot.rect, plot.bounds); val turn = if (fixed) dir - 180 else 0.0
            drawCircle(Color(0x33000000), p.px(6.9), p.at(P(0.15, -0.25))); drawCircle(Color(0xFFE8A06A), p.px(6.8), p.at(P.O)); drawCircle(Color(0xFFF4C08D), p.px(6.5), p.at(P.O)); for (i in 0..2) drawCircle(Color(0xFFE8A871), p.px(2.0 + 1.7 * i), p.at(P.O), style = Stroke(1.5.dp.toPx())); if (fixed) for (i in 0..5) { val d = P.polar(1.0, turn + 60.0 * i); drawLine(Color(0xFFD98B52), p.at(d * 1.2), p.at(d * 6.4), 2.dp.toPx()) }
            arc(p, Circle(P.O, r), 180.0, dir - 180, Hue.film.copy(alpha = 0.55f), 3.dp, dash = true); cup(p, P(-r, 0.0), 0.0, 0.35f); cup(p, P.polar(r, dir), turn, 1f) } } }
private fun DrawScope.cup(p: Plot, c: P, turn: Double, a: Float) = moved(p, Move.spin(c, turn)) { val o = p.at(c); val u = p.scale; drawLine(Color(0xFF1B62C4).dim(a), o, o + Offset(u * 1.75f, 0f), u * 0.42f, StrokeCap.Round); drawCircle(Color(0xFFFFFFFF).dim(a), u * 1.12f, o); drawCircle(Color(0xFF1B62C4).dim(a), u * 1.12f, o, style = Stroke(u * 0.2f)); drawCircle(Color(0xFF8A4B26).dim(a), u * 0.78f, o); drawOval(Color(0x66FFFFFF).dim(a), o + Offset(-u * 0.5f, -u * 0.5f), Size(u * 0.5f, u * 0.3f)) }
