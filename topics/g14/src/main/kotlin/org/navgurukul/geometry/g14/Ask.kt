package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max

// One question at a time, on squared paper: a blue shape, and its twin in pink once the answer is given. After it, the move itself is shown.

private val T = Hue.sheet; private val BLUE = Color(0xFF14508F); private val PINK = Color(0xFFB01457); private val PAPER = Color(0xFFF7FCFE)

@Composable
internal fun AskView(stage: Stage, q: Quest, last: String = "Done", onDone: () -> Unit) = when (q) { is SlideTo -> AskSlide(stage, q, last, onDone); is ReadSlide -> AskRead(stage, q, last, onDone); is SpinTo -> AskSpin(stage, q, last, onDone); is FindPin -> AskPin(stage, q, last, onDone); is WhichMove -> AskWhich(stage, q, last, onDone); is WhatStays -> AskStays(stage, q, last, onDone); is EnoughSaid -> AskEnough(stage, q, last, onDone) }

/** Two steps of help with a question, one short line each, and [n] steps taken. The second may also draw something. */
private class Help(private val says: List<String>) { var n by mutableIntStateOf(0); val more get() = n < says.size; fun line(else_: String) = if (n == 0) else_ else says[n - 1] }
@Composable private fun rememberHelp(vararg says: String) = remember { Help(says.toList()) }
@Composable private fun HelpCard(h: Help) { val sounds = LocalSounds.current; Card(if (h.n == 0) "Hint" else "More", on = h.more, size = 16) { h.n++; sounds.pop() } }

/** Squared paper with numbers along its two axes. */
@Composable private fun planePlot(area: Size, around: List<P> = emptyList()) = remember(area) { val far = around.maxOfOrNull { max(abs(it.x), abs(it.y)) } ?: 0.0; val h = max(7.0, far + 0.9); Plot(Rect(Offset.Zero, area), Span(P(-h, -h), P(h, h))) }
internal fun DrawScope.squared(plot: Plot, set: GeoSetter?, lines: Boolean = true, numbers: Boolean = true) { drawRect(PAPER); if (!lines) return; val s = plot.seen(Rect(Offset.Zero, size)); var x = Math.ceil(s.lo.x); while (x <= s.hi.x) { val a = plot.at(P(x, 0.0)).x; drawLine(Color(0xFFBFDCEA), Offset(a, 0f), Offset(a, size.height), 1.dp.toPx()); x += 1 }; var y = Math.ceil(s.lo.y); while (y <= s.hi.y) { val a = plot.at(P(0.0, y)).y; drawLine(Color(0xFFBFDCEA), Offset(0f, a), Offset(size.width, a), 1.dp.toPx()); y += 1 }
    if (!numbers || set == null) return
    val o = plot.at(P.O); val ink = Color(0xFF5E8296); drawLine(ink, Offset(0f, o.y), Offset(size.width, o.y), 1.8.dp.toPx()); drawLine(ink, Offset(o.x, 0f), Offset(o.x, size.height), 1.8.dp.toPx())
    val st = sans(13.sp, Color(0xFF3F6072), FontWeight.SemiBold); for (i in listOf(-6, -4, -2, 2, 4, 6)) { val a = plot.at(P(i.toDouble(), 0.0)) + Offset(0f, 11.dp.toPx()); val b = plot.at(P(0.0, i.toDouble())) - Offset(12.dp.toPx(), 0f); for (c in listOf(a, b)) geo(set, num(i.toDouble()), c, st) } }
/** Letters keep off the numbers of the axes. */
private fun DrawScope.keepOff(plot: Plot) { for (i in -6..6 step 2) if (i != 0) { plot.ink.dot(plot.at(P(i.toDouble(), 0.0)) + Offset(0f, 11.dp.toPx()), 7.dp.toPx()); plot.ink.dot(plot.at(P(0.0, i.toDouble())) - Offset(12.dp.toPx(), 0f), 7.dp.toPx()) } }
private fun letters(ps: List<P>, twin: Boolean, color: Color) = ps.indices.map { name("${'A' + it}" + if (twin) "′" else "", ps[it], color) }
private fun DrawScope.blue(plot: Plot, ps: List<P>) { area(plot, ps, BLUE.copy(alpha = 0.18f)); shape(plot, ps, BLUE, null) }
private fun DrawScope.pink(plot: Plot, ps: List<P>, a: Float = 1f) { area(plot, ps, PINK.copy(alpha = 0.18f * a)); shape(plot, ps, PINK.copy(alpha = a), null) }
/** A mark put down by a finger, with the name of what it stands for. */
private fun DrawScope.flagMark(plot: Plot, p: P, on: Boolean) { val c = plot.at(p); if (on) drawCircle(PINK.copy(alpha = 0.2f), 18.dp.toPx(), c); drawCircle(Color.White, 9.dp.toPx(), c); drawCircle(PINK, 7.dp.toPx(), c); drawCircle(Color.White, 2.5.dp.toPx(), c) }
/** The paper lies still behind; [draw] puts on top what moves. */
@Composable private fun Board(says: String, beat: String, plot: Plot, what: Any, more: Any?, hands: Modifier, paper: DrawScope.(Plot) -> Unit = { squared(it, null, numbers = false) }, draw: DrawScope.(Plot) -> Unit) { Backdrop { paper(plot) }; Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(beat, plot::at, what, more)) }.then(hands)) { draw(Plot(plot.rect, plot.bounds)) } }
private fun Stage.big(plain: String, name: String) = if (depth >= 3) name else plain

// ------------------------------------------------------------------------------------------------ slide it

@Composable
private fun AskSlide(stage: Stage, q: SlideTo, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp("How far, and which way, does the arrow go?", "Make that same trip from the 'corner'."); val set = rememberNames(); val nums = rememberGeo(); var at by remember { mutableStateOf(listOf<P>()) }; var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); val nm = { i: Int -> "${'A' + q.which[i]}" }; remember { stage.asked() }; val i = at.size; val full = at.size == q.which.size
    fun fix(p: P) = if (q.grid) whole(p).let { P(it.x.coerceIn(-9.0, 9.0), it.y.coerceIn(-9.0, 9.0)) } else p
    fun done() { val right = q.which.map { q.move.apply(q.ps[it]) }; val room = max(0.9, stage.slack(Sense.LENGTH, q.by.len) * 0.7); if (!q.grid) stage.estimated(Sense.LENGTH, at[0] far q.ps[q.which[0]], q.by.len)
        fun near(ps: List<P>) = at.indices.all { (at[it] far ps[it]) <= room }
        val g = if (q.grid) say(at) else if (near(right)) q.answer else q.wrong.filter { (_, m) -> near(q.which.map { m!!.apply(q.ps[it]) }) }.minByOrNull { (_, m) -> at[0] far m!!.apply(q.ps[q.which[0]]) }?.let { q.bugAnswers[it.first] } ?: say(at).let { if (it == q.answer) "$it by eye" else it }
        given = g; stage.answered(q, g, hints = help.n, look = Look.of(q.ps), stage = 2); k.go(1.0, 1200) { if (g == q.answer) sounds.good() else sounds.pop() } }
    val ok = given == q.answer; val thing = q.thing; val bug = q.bugAnswers.entries.firstOrNull { it.value == given }?.key
    Place(T, if (given == null) (if (q.all) (if (full) "Does 'every' corner stand where it should?" else "${stage.big("Slide", "Translate")} the $thing along the arrow, and tap where '${nm(i)}' lands.") else "Where does '${nm(0)}' land when the $thing slides along the arrow?") else if (ok) "Yes. Every corner went '${trip(q.by)}'." else when (bug) { Bug.GAP -> "That makes the 'gap' ${trip(q.by)}. It is the 'corner' that goes so far."; Bug.MIRROR -> "An arrow is no 'mirror'. It says how far and which way."; Bug.STEERS -> "It must not 'turn' to face along the arrow. It only slides."; else -> "Every corner goes '${trip(q.by)}', just like the arrow." },
        if (given != null) "" else help.line(if (at.isEmpty()) "The arrow is the whole trip." else if (q.grid) "${nm(at.size - 1)}′ at ${say(at.last())}" else "Drag it, or use the arrows."), pad = {
        if (given == null) { Nudges(T, "Mark", at.isNotEmpty()) { d -> at = at.dropLast(1) + fix(at.last() + if (q.grid) d else d * 0.25) }; Line { HelpCard(help); if (q.all && at.isNotEmpty()) Card("Again", size = 16) { at = emptyList() }; Go(T, "Done", full) { done() } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val plot = planePlot(area, if (q.grid) q.scene else q.ps + q.move.apply(q.ps)); var moving by remember { mutableStateOf(false) }
        Board("A blue $thing and an arrow on ${if (q.grid) "squared" else "plain"} paper", if (given == null) "ASK" else "TOLD", plot, q, at, Modifier.placing(plot, 1.2, { given == null }, onDown = { p -> moving = full || at.isNotEmpty() && (at.last() far p) < (if (q.grid) 0.75 else 1.4); at = if (moving) at.dropLast(1) + fix(p) else at + fix(p) }, onDrag = { p -> at = at.dropLast(1) + fix(p) }), { squared(it, nums, q.grid) }) { p -> if (q.grid) keepOff(p)
            blue(p, q.ps); if (given != null) { val m = Move.slide(q.by * k.v); for (c in q.which) if (k.v > 0.1) arrow(p, q.ps[c], m.apply(q.ps[c]), PINK.copy(alpha = 0.6f), 2.dp); pink(p, m.apply(q.ps)) }
            arrow(p, q.tail, q.tail + q.by, Color(0xFFD98A00), 5.dp); drawCircle(Color(0xFFD98A00), 5.dp.toPx(), p.at(q.tail))
            for ((j, a) in at.withIndex()) flagMark(p, a, j == at.size - 1 && given == null); names(p, set, letters(q.ps, false, BLUE).filterIndexed { j, _ -> j in q.which } + at.indices.map { name(nm(it) + "′", at[it], PINK) }, PAPER) }
        // Without a finger: the mark starts on the corner itself, and the arrows carry it.
        if (given == null && !full) QuietSpot("The corner ${nm(i)}", plot.at(q.ps[q.which[i]])) { at = at + q.ps[q.which[i]] } } }

// ------------------------------------------------------------------------------------------------ how far did it slide?

@Composable
private fun AskRead(stage: Stage, q: ReadSlide, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp("Follow one 'corner' to its new place.", if (q.letters) "Count from A to A′, not the gap between." else "Count from that corner to its 'twin'."); val set = rememberNames(); var said by remember { mutableStateOf(P.O) }; var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val ok = given == q.answer; val c = remember { q.ps.indices.maxBy { q.ps[it].y * 1.0 + q.ps[it].x * 0.1 } }
    Place(T, if (given == null) (if (q.letters) "How far did 'each point' of the ${q.thing} go, from blue to pink?" else "How far did the ${q.thing} 'slide', and which way, from blue to pink?") else if (ok) "Yes: 'every' corner made that trip." else if (given == q.bugAnswers[Bug.GAP]) "That is the 'gap' between them. Each corner went '${q.answer}'." else "Follow one corner to its twin: '${q.answer}'.", if (given == null) help.line(if (stage.depth >= 3) "Say the translation, in squares." else "Count in squares, with the arrows below.") else "", pad = {
        if (given == null) { Plate(T, if (said == P.O) "0 right, 0 up" else trip(said)); Nudges(T, "Trip") { d -> said = P((said.x + d.x).coerceIn(-12.0, 12.0), (said.y + d.y).coerceIn(-12.0, 12.0)) }; Line { HelpCard(help); Go(T, "Done", said != P.O) { given = trip(said); stage.answered(q, trip(said), hints = help.n, look = Look.of(q.ps), stage = 2); k.go(1.0, 1200) { if (trip(said) == q.answer) sounds.good() else sounds.pop() } } } } else Go(T, last, onTap = onDone) }, low = 162) { area -> val plot = planePlot(area)
        Board("A blue ${q.thing} and its pink twin on squared paper", if (given == null) "ASK" else "TOLD", plot, q, said, Modifier) { p -> blue(p, q.ps); pink(p, q.image)
            if (given != null) { val m = Move.slide(q.by * k.v); shape(p, m.apply(q.ps), BLUE.copy(alpha = 0.6f), null, 2.dp, dash = true); val a = q.ps[c]; val b = a + q.by; val turn = P(b.x, a.y); val steps = q.by.x * q.by.y != 0.0; if (steps && k.v > 0.5) { side(p, a, turn, Color(0xFFD98A00), 2.dp, dash = true); side(p, turn, b, Color(0xFFD98A00), 2.dp, dash = true) }; if (k.v > 0.05) arrow(p, a, a + q.by * k.v, Color(0xFFD98A00), 4.dp) }
            if (q.letters) names(p, set, letters(q.ps, false, BLUE) + letters(q.image, true, PINK), PAPER) } } }

// ------------------------------------------------------------------------------------------------ spin it

/** "a quarter turn anticlockwise", or in degrees when it is no plain part of a turn. */
private fun turnWords(deg: Double) = when { abs(deg) == 180.0 -> "a half turn"; abs(deg) == 90.0 -> "a quarter turn ${if (deg > 0) "anticlockwise" else "clockwise"}"; else -> "${abs(deg).toInt()}° ${if (deg > 0) "anticlockwise" else "clockwise"}" }
/** How much to turn, drawn as a slice of a dial in the corner of the paper: good for those who don't know degrees yet. */
private fun DrawScope.dial(deg: Double) { val r = 21.dp.toPx(); val c = Offset(size.width - r - 12.dp.toPx(), r + 12.dp.toPx()); drawCircle(Color.White, r + 4.dp.toPx(), c); drawCircle(Color(0xFF9DBCCB), r, c, style = Stroke(1.5.dp.toPx())); drawArc(PINK.copy(alpha = 0.3f), -90f, -deg.toFloat(), true, c - Offset(r, r), Size(2 * r, 2 * r)); drawArc(PINK, -90f, -deg.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3.dp.toPx())); drawLine(Color(0xFF12303D), c, c - Offset(0f, r), 2.dp.toPx(), StrokeCap.Round)
    val e = Math.toRadians(90 + deg); val d = Offset(kotlin.math.cos(e).toFloat(), -kotlin.math.sin(e).toFloat()); drawLine(PINK, c, c + d * r, 2.5.dp.toPx(), StrokeCap.Round); val way = if (deg > 0) 1 else -1; val back = Offset(-d.y, d.x) * way.toFloat(); val tip = c + d * r; drawPath(Path().apply { val a = tip + (back + d * 0.6f) * 7.dp.toPx(); val b = tip + (back - d * 0.6f) * 7.dp.toPx(); moveTo(a.x, a.y); lineTo(tip.x, tip.y); lineTo(b.x, b.y) }, PINK, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }

@Composable
private fun AskSpin(stage: Stage, q: SpinTo, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp("Turn your 'hand', with one finger on O.", "It stays on this 'ring', as far from O."); val set = rememberNames(); val nums = rememberGeo(); var at by remember { mutableStateOf<P?>(null) }; var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val nm = "${'A' + q.which}"; val a = q.ps[q.which]; val b = q.move.apply(a)
    fun fix(p: P) = if (q.plain) whole(p) else p
    fun done() { val p = at!!; if (!q.plain) { stage.estimated(Sense.ANGLE, abs(short((p - q.pin).dir - (a - q.pin).dir)), abs(q.deg)) }; val room = max(0.9, stage.slack(Sense.LENGTH, a far q.pin) * 0.6)
        val g = if (q.plain) say(p) else if ((p far b) <= room) q.answer else q.wrong.filter { it.first in q.bugAnswers }.map { (w, m) -> w to (m.apply(a) far p) }.filter { it.second <= room }.minByOrNull { it.second }?.let { q.bugAnswers[it.first] } ?: say(p).let { if (it == q.answer) "$it by eye" else it }
        given = g; stage.answered(q, g, hints = help.n, look = Look.of(q.ps), stage = 2, turned = abs(q.deg)); k.go(1.0, 1300) { if (g == q.answer) sounds.good() else sounds.pop() } }
    val ok = given == q.answer; val bug = q.bugAnswers.entries.firstOrNull { it.value == given }?.key
    Place(T, if (given == null) "Where does '$nm' land after '${turnWords(q.deg)}' round the pin O?" else if (ok) "Yes. $nm′ is as far from the 'pin' as $nm was." else when (bug) { Bug.MIDDLE -> "That spins it round its own 'middle'. The pin is at O."; Bug.CORNER -> "That spins it round its own 'corner'. Only O stays still."; Bug.WAY -> "That is the 'other' way round. Follow the pink trail."; else -> "It goes round 'O', always as far from it." },
        if (given != null) "" else help.line(if (at == null) "The whole page turns with it." else if (q.plain) "$nm′ at ${say(at!!)}" else "Drag it, or use the arrows."), pad = {
        if (given == null) { Nudges(T, "Mark", at != null) { d -> at = fix(at!! + if (q.plain) d else d * 0.25) }; Line { HelpCard(help); Go(T, "Done", at != null) { done() } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val plot = planePlot(area, q.scene)
        Board("A blue shape and a red pin on squared paper", if (given == null) "ASK" else "TOLD", plot, q, at, Modifier.placing(plot, 1.2, { given == null }, { at = fix(it) }), { squared(it, nums, q.plain) }) { p -> if (q.plain) keepOff(p); blue(p, q.ps)
            if (given != null) { val t = q.deg * k.v; val m = Move.spin(q.pin, t); side(p, q.pin, a, BLUE, 2.dp, dash = true); side(p, q.pin, m.apply(a), PINK, 2.dp, dash = true); arc(p, Circle(q.pin, a far q.pin), (a - q.pin).dir, t, PINK.copy(alpha = 0.6f), 3.dp); pink(p, m.apply(q.ps)) }
            if (given == null && help.n > 1) { drawCircle(Color(0xFFD98A00), p.px(a far q.pin), p.at(q.pin), style = Stroke(2.5.dp.toPx())); side(p, q.pin, a, Color(0xFFD98A00), 2.dp, dash = true) }
            pushPin(p.at(q.pin)); p.ink.dot(p.at(q.pin), 13.dp.toPx()); dial(q.deg); at?.let { flagMark(p, it, given == null) }; val tags = arrayListOf<Tag>(name("O", q.pin, T.ink)); tags += letters(q.ps, false, BLUE).filterIndexed { j, _ -> j == q.which }; at?.let { tags += name("$nm′", it, PINK) }; names(p, set, tags, PAPER) }
        if (given == null) QuietSpot("The corner $nm", plot.at(a)) { at = a } } }

// ------------------------------------------------------------------------------------------------ find the pin

@Composable
private fun AskPin(stage: Stage, q: FindPin, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp("The pin is as far from A as from A′.", "Every pin that suits A is on this 'row'."); val set = rememberNames(); val nums = rememberGeo(); var at by remember { mutableStateOf<P?>(null) }; var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val dots = remember { if (q.film) Dots(scatter(8.0, 11.0, 0.44, stage.rng)) else null }
    val ok = given == q.answer; val bug = q.bugAnswers.entries.firstOrNull { it.value == given }?.key; val film = given?.let { Move.spin(at!!, q.deg * k.v) } ?: Move.STAY; val step = at?.let { q.image[0] - Move.spin(it, q.deg).apply(q.ps[0]) }
    Place(T, if (given == null) (if (q.told) "One '${turnWords(q.deg).removePrefix("a ")}' took blue to pink: where was the 'pin'?" else "One 'spin' took blue to pink: where was the 'pin'?") else if (ok) "Yes, round that point 'every' corner lands." else when (bug) { Bug.HALF -> "'Halfway' suits one corner only: round your pin, all miss."; Bug.MIDDLE -> "The shape's 'middle' moved too, but a pin never moves."; else -> "Round your pin, all corners miss by the 'same step'." },
        if (given != null) (if (ok) "" else "The pin was at ${q.answer}.") else help.line(if (at == null) (if (q.film) "Its dots left short trails." else "Tap the point that never moved.") else "Pin at ${say(at!!)}"), pad = {
        if (given == null) { Nudges(T, "Pin", at != null) { d -> at = whole(at!! + d) }; Line { HelpCard(help); Go(T, "Done", at != null) { given = q.heard(at!!); stage.answered(q, given!!, hints = help.n, look = Look.of(q.ps), stage = 3, turned = abs(q.deg)); k.go(1.0, 1300) { if (given == q.answer) sounds.good() else sounds.thud() } } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val plot = planePlot(area)
        Board("A blue shape and its pink twin on squared paper", if (given == null) "ASK" else "TOLD", plot, q, at, Modifier.placing(plot, 1.2, { given == null }, { at = whole(it) }), { squared(it, nums) }) { p -> keepOff(p)
            if (dots != null && given == null) for (n in 0..4) dots.draw(this, p, Move.spin(q.pin, 3.0 * n * (if (q.deg > 0) 1 else -1)), BLUE, 0.55f - 0.09f * n, 0.12f)
            if (given == null && help.n > 1) { val u = q.ps[0]; val v = q.image[0]; if ((u far v) > 0.01) { val c = org.navgurukul.geometry.core.geo.mid(u, v); val d = (v - u).left.unit * 30.0; side(p, c - d, c + d, Color(0xFFD98A00), 2.5.dp) } }
            blue(p, q.ps); pink(p, q.image); if (given != null) { shape(p, film.apply(q.ps), BLUE.copy(alpha = 0.75f), null, 2.5.dp, dash = true); if (!ok && k.v > 0.98 && step != null) for (c in q.ps) { val e = film.apply(c); arrow(p, e, e + step, Color(0xFFD98A00), 3.dp) }; if (ok) for (c in q.ps) arc(p, Circle(q.pin, c far q.pin), (c - q.pin).dir, q.deg * k.v, PINK.copy(alpha = 0.45f), 2.dp) }
            at?.let { pushPin(p.at(it), if (given != null && !ok) Color(0xFF8A97A0) else Hue.pin); p.ink.dot(p.at(it), 13.dp.toPx()) }; if (given != null && !ok) { pushPin(p.at(q.pin)); p.ink.dot(p.at(q.pin), 13.dp.toPx()) }
            names(p, set, letters(q.ps, false, BLUE) + letters(q.image, true, PINK), PAPER) }
        if (given == null) QuietSpot("The corner A", plot.at(q.ps[0])) { at = whole(q.ps[0]) } } }

// ------------------------------------------------------------------------------------------------ which move was it?

@Composable
private fun AskWhich(stage: Stage, q: WhichMove, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp("Is it still 'facing' the same way?", "Compare each side with its 'twin'."); var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val pose = remember { if (q.how == WhichMove.How.CARRIED) { x: P -> x } else stage.pose().posing(q.from, stage.rng) }; val from = remember { q.from.map(pose) }; val to = remember { q.to.map(pose) }
    val m = remember { org.navgurukul.geometry.core.geo.carries(from, to, mayFlip = false, slack = 1e-3).firstOrNull() }; val ok = given == q.answer; val g = centroid(from); val h = centroid(to); val round = q.how == WhichMove.How.CARRIED
    /** Carried round a bend and never turned: its path. */
    val c = mid(g, h) + (h - g).left * 0.12; val bend = Circle(c, c far g); val sweep = short((h - c).dir - (g - c).dir).let { if (it > 0) it - 360 else it + 360 }
    fun along(v: Double) = c + P.polar(bend.r, (g - c).dir + sweep * v)
    fun say(x: String) { given = x; stage.answered(q, x, hints = help.n, guess = 0.33, look = Look.of(from), stage = if (stage.depth >= 3) 3 else 1, turned = abs(q.turn)); k.go(1.0, 1500) { if (x == q.answer) sounds.good() else sounds.pop() } }
    val best = m ?: (Move.slide(h - g)); val seen = m?.centre?.let { (it far g) < 11 && (it far h) < 11 } == true
    Place(T, if (given == null) (if (round) "The ${q.thing} went round a bend: what 'one move' takes blue to pink?" else "What 'one move' takes blue to pink, the same side up?") else when (q.answer) { WhichMove.SLIDE -> if (ok) "Yes, a 'slide'. Every corner made the same trip." else if (round) "The 'path' was round, but the ${q.thing} never turned. A 'slide'." else "It faces the same way as before, so it 'slid'."; WhichMove.SPIN -> (if (ok) "Yes, a 'spin'" else "It faces another way, so it turned: a 'spin'") + (if (seen) " round this pin." else ". Its pin is far off the paper."); else -> if (q.how == WhichMove.How.FLIPPED) (if (ok) "Right. It was turned 'over', like a page." else "Neither. It was turned 'over', like a page.") else (if (ok) "Right. One corner is out of place." else "Neither. One corner is out of 'place'.") }, if (given == null) help.line("Neither, if no slide and no spin can do it.") else "", pad = {
        if (given == null) { HelpCard(help); Line { Card(stage.big("A slide", "Translation"), size = 18) { say(WhichMove.SLIDE) }; Card(stage.big("A spin", "Rotation"), size = 18) { say(WhichMove.SPIN) }; Card("Neither", size = 18) { say(WhichMove.NEITHER) } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val pad = 34.dp; val d = androidx.compose.ui.platform.LocalDensity.current; val all = from + to + (if (round) List(9) { along(it / 8.0) }.flatMap { v -> from.map { it + v - g } } else emptyList()) + listOfNotNull(m?.centre?.takeIf { seen }); val plot = remember(area) { Plot.fit(all, area, with(d) { pad.toPx() }, with(d) { 40.dp.toPx() }) }
        Board("A blue ${q.thing} and a pink one on plain paper", if (given == null) "ASK" else "TOLD", plot, q, null, Modifier, { p -> drawRect(PAPER); if (round) { val o = List(33) { p.at(along(it / 32.0)) }; val w = Path().apply { moveTo(o[0].x, o[0].y); for (x in o) lineTo(x.x, x.y) }; drawPath(w, Color(0xFFCFE3EC), style = Stroke(16.dp.toPx(), cap = StrokeCap.Round)); drawPath(w, Color(0xFF7FA3B4), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())))); for (v in listOf(0.33, 0.66)) shape(p, from.map { it + along(v) - g }, BLUE.copy(alpha = 0.3f), null, 2.dp) } }) { p ->
            blue(p, from); pink(p, to); if (given != null) { val now = if (m?.centre != null) Move.spin(m.centre!!, short(m.turn) * k.v) else Move.slide(best.step * k.v); shape(p, now.apply(from), BLUE.copy(alpha = 0.8f), null, 2.5.dp, dash = true)
                m?.centre?.let { o -> for (x in from.take(2)) { arc(p, Circle(o, x far o), (x - o).dir, short(m.turn) * k.v, Color(0xFFD98A00), 2.5.dp) }; pushPin(p.at(o)) } ?: if (m != null) for (x in from.take(3)) { if (k.v > 0.05) arrow(p, x, x + best.step * k.v, Color(0xFFD98A00), 2.5.dp) } else Unit } } } }

// ------------------------------------------------------------------------------------------------ always, sometimes, never

@Composable
private fun AskStays(stage: Stage, q: WhatStays, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp(when { q.claim == Claim.LENGTHS -> "Does moving a sheet 'stretch' it?"; !q.spin -> "Think of pushing a sheet on a table."; q.claim == Claim.PARALLEL -> "Think of a small turn, then a 'half' turn."; q.claim == Claim.SAME_TRIP -> "What if the pin were in its 'middle'?"; else -> "What does the 'pin' itself do?" }, "Could 'one' example break it?"); var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val ps = remember { stage.pose().pose(if (q.claim == Claim.SAME_TRIP) listOf(P(0, 0), P(4, 0), P(4, 2.2), P(0, 2.2)) else listOf(P(0, 0), P(4, 0), P(4, 1.6), P(1.4, 3)), stage.rng) }; val g = centroid(ps); val ok = given == q.answer
    /** One example, and a second that behaves otherwise when the answer is sometimes. */
    val moves = remember { val far = ps.maxOf { it far g }; if (q.spin) listOf(Move.spin(g + P(0.7 * far, -far), 100.0), if (q.claim == Claim.PARALLEL) Move.spin(g + P(0.3, -far), 180.0) else Move.spin(g, 80.0)) else listOf(Move.slide(P(1.2, far + 2.4)), Move.slide(P(1.2, far + 2.4))) }; val tries = q.picture && q.claim != Claim.STILL; var trip by remember { mutableStateOf(moves[0].step) }; var turn by remember { mutableStateOf(moves[0].turn) }; var from by remember { mutableStateOf(P.O) }; var hub by remember { mutableStateOf(moves[0].centre) }; var onHub by remember { mutableStateOf(false) }; val which = if (given != null && q.answer == WhatStays.SOMETIMES && k.v > 0.5) 1 else 0; val part = if (q.answer != WhatStays.SOMETIMES) k.v else if (k.v < 0.5) k.v * 2 else k.v * 2 - 1
    val why = when (q.claim) { Claim.LENGTHS -> "'Always': moving a sheet never stretches it."; Claim.PARALLEL -> if (q.spin) "'Sometimes': a half turn keeps every lean, most turns do not." else "'Always': nothing turned, so every side leans as before."; Claim.SAME_TRIP -> if (q.spin) "'Sometimes': only if all corners are 'equally far' from the pin." else "'Always': in a slide every point makes the same trip."; Claim.STILL -> if (q.spin) "'Always': the centre stays, even if it lies off the shape." else "'Never': in a slide every point makes the same trip." }
    fun say(x: String) { given = x; stage.answered(q, x, hints = help.n, guess = 0.33, look = Look.of(ps), stage = 4); k.go(1.0, 2200) { if (x == q.answer) sounds.good() else sounds.pop() } }
    Place(T, if (given == null) "After a '${stage.big(if (q.spin) "spin" else "slide", if (q.spin) "rotation" else "translation")}': ${q.claim.words.replaceFirstChar { it.lowercase() }}" else why, if (given == null) help.line(if (tries && q.spin) "Pull the pink twin or the pin to test it." else if (tries) "Pull the pink twin about to test it." else "Is that so always, sometimes or never?") else if (ok) "Just as you said." else "", pad = {
        if (given == null) { HelpCard(help); Line(8) { for (a in listOf(WhatStays.ALWAYS, WhatStays.SOMETIMES, WhatStays.NEVER)) Card(a.replaceFirstChar { it.uppercase() }, size = 18) { say(a) } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val d = androidx.compose.ui.platform.LocalDensity.current; val plot = remember(area) { Plot.fit(moves.flatMap { m -> ps + m.apply(ps) + listOfNotNull(m.centre) }, area, with(d) { 30.dp.toPx() }, with(d) { 34.dp.toPx() }) }
        Board(if (q.picture) "A blue shape and its pink twin" else "A blue shape", if (given == null) "ASK" else "TOLD", plot, q, if (q.spin) turn else trip, if (!tries) Modifier else Modifier.finger(onDown = { from = plot.back(it); onHub = hub?.let { h -> plot.px(h far from) < with(d) { 26.dp.toPx() } } == true; given == null }, onMove = { o, _ -> val p = plot.back(o); val c = hub; if (c == null) trip += p - from else if (onHub) hub = c + (p - from) else if ((p far c) > 0.3 && (from far c) > 0.3) turn += short((p - c).dir - (from - c).dir); from = p })) { p -> blue(p, ps); val m = if (given != null) moves[which] else if (q.spin) Move.spin(hub!!, turn) else Move.slide(trip); val v = if (given == null) (if (q.picture) 1.0 else 0.0) else part; if (v > 0) { val now = if (given == null) m else m.centre?.let { Move.spin(it, m.turn * v) } ?: Move.slide(m.step * v); val im = now.apply(ps); if (given != null || tries) for (x in ps) if (q.claim == Claim.SAME_TRIP || q.claim == Claim.STILL) m.centre?.let { o -> if ((o far x) > 0.1) arc(p, Circle(o, o far x), (x - o).dir, (if (given == null) short(turn) else m.turn) * v, Color(0xFFD98A00), 2.dp) } ?: run { if ((x far now.apply(x)) > 0.1) arrow(p, x, now.apply(x), Color(0xFFD98A00), 2.dp) }
                pink(p, im); if (q.claim == Claim.PARALLEL || q.claim == Claim.LENGTHS) { side(p, ps[0], ps[1], Color(0xFFD98A00), 5.dp); side(p, im[0], im[1], Color(0xFFD98A00), 5.dp) }; if (given != null) m.centre?.let { pushPin(p.at(it)) } else if (tries) hub?.let { pushPin(p.at(it)) } } } } }

// ------------------------------------------------------------------------------------------------ one place, two, or many?

@Composable
private fun AskEnough(stage: Stage, q: EnoughSaid, last: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val help = rememberHelp(if (q.order.spin) "How much, which way, round what?" else "How far, and which way?", "Could two movers do it 'differently'?"); var given by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }; val o = q.order; val at = P(-1, -1); val pin = P(1, 1); val pins = remember { List(9) { P.polar(1.2 + (it * 5 % 9) * 0.3, 137.5 * it) } }; val ends = Said(o.spin, o.much, o.way, pin.takeIf { o.spin && o.pin }).ends(pins); val ok = given == q.answer; val order = o.words(q.thing)
    fun say(x: String) { given = x; stage.answered(q, x, hints = help.n, guess = 0.33, stage = 3); k.go(1.0, 700) { if (x == q.answer) sounds.good() else sounds.pop() } }
    val why = when { o.places == 2 -> "'Two': clockwise or anticlockwise, nobody said which."; o.places == 1 && o.spin && o.much == 180 && o.way == null -> "'One'. A half turn ends there whichever way it goes."; o.places == 1 -> "'One'. Nothing was left unsaid."; !o.spin -> if (o.much == null) "'Many'. Which way was said, but not 'how far'." else "'Many'. How far was said, but not 'which way'."; !o.pin -> "'Many'. The way it faces is settled, but not round 'what'."; else -> "'Many'. Nobody said 'how much' to turn it." }
    Place(T, if (given == null) "${q.who} says: \u201C$order\u201D" else why, if (given == null) help.line("In how many places could it end up?") else "", pad = { if (given == null) { HelpCard(help); Line(8) { for ((a, w) in listOf("1" to "One", "2" to "Two", EnoughSaid.MANY to "Many")) Card(w, size = 19) { say(a) } } } else Go(T, last, onTap = onDone) }, low = 113) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-5.4, -5.4), P(5.4, 5.4))) }
        Board("A ${q.thing} on a floor plan" + if (o.spin && o.pin) ", with a pin" else "", if (given == null) "ASK" else "TOLD", plot, q, ends.size, Modifier) { p -> if (given != null) for (e in ends) furniture(p, at, e, Color(0xFFF2A9C6), Color(0xFFFFFFFF), PINK, 0.75f * k.f)
            // A pin that is spoken of is always there. The easier ones also show the road: a ring round the pin, or a straight lane.
            if (q.picture && o.road) { val soft = Color(0xFF8A7BA8); if (o.spin) arc(p, Circle(pin, pin far at), 0.0, 360.0, soft, 2.dp, dash = true) else side(p, at, at + Order.STEP[o.way!!] * 9.0, soft, 2.dp, dash = true) }
            if (o.spin && o.pin) pushPin(p.at(pin)); furniture(p, at, Move.STAY, Color(0xFF5C97CC), Color(0xFFBBDDF5), BLUE) } } }
