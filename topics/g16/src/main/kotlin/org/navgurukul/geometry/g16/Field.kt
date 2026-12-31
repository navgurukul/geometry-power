package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.sin

// "Same two cards": two walkers on a drill field do the same moves in opposite order. The gate is at +x and the tree at +y of the field; the whole field may lie a quarter or a half turned on the screen.

@Stable internal class Yard(/** Quarter turns of the whole field on the screen. */ val q: Double, cards: List<Card>, froms: List<P>, /** Red alone, or red and blue. */ val both: Boolean) {
    var cards by mutableStateOf(cards); var froms by mutableStateOf(froms); /** 0 before the first card, 1 after it, and so on. */ var t by mutableFloatStateOf(0f)
    var mark by mutableStateOf<P?>(null); var gone by mutableStateOf(false)
    fun list(blue: Boolean) = if (blue) cards.reversed() else cards
    /** Where a walker's own plane is at time [t]. */
    fun at(from: P, blue: Boolean, t: Float): Move { var m = Move.slide(from); val cs = list(blue); for (i in 0 until minOf(t.toInt(), cs.size)) m = m then cs[i].move; return m }
    fun frame(from: P, blue: Boolean, t: Float): Frame { val i = t.toInt().coerceAtMost(cards.size); val m = at(from, blue, i.toFloat()); val g = Move.spin(P.O, q); return if (i >= cards.size || t - i < 1e-4f) (m then g).frame() else { val c = list(blue)[i].move; frame { g.apply(c.part(m.apply(it), smooth(t - i).toDouble())) } } }
    fun spot(from: P, blue: Boolean, t: Float): P { val i = t.toInt().coerceAtMost(cards.size); val p = at(from, blue, i.toFloat()).apply(P.O); return if (i >= cards.size) p else list(blue)[i].move.part(p, smooth(t - i).toDouble()) }
    val poles get() = cards.mapNotNull { it.pole }.distinct(); val end get() = cards.size.toFloat(); val look get() = Look.of(listOf(P.O, turnedBy(P(4, 0), q)), others = 1, closed = false)
}
internal const val YARD = 7.8
private const val SECS = 1.5

/** The field, its poles, its chalk line, and the walkers with the paths they have made. [onMark]: a tap chooses a cross. */
@Composable
internal fun BoxScope.YardScene(y: Yard, size: Size, step: String, still: Boolean, says: String, names: Boolean = false, grid: Boolean = true, onMark: ((P) -> Unit)? = null) { val set = rememberGeo(); val fig = remember { Figure16() }; val plot = remember(size) { middle(size, YARD) }; val (time, wake) = rememberIdle(still); val path = remember { Path() }; val density = LocalDensity.current.density; val chalkDash = remember(density) { PathEffect.dashPathEffect(floatArrayOf(14 * density, 9 * density)) }; val blueDash = remember(density) { PathEffect.dashPathEffect(floatArrayOf(9 * density, 7 * density)) }; val gapDash = remember(density) { PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)) }
    Ground(Turf.GRASS, YARD, turn = y.q, half = 6, flowers = false, crosses = grid)
    Canvas(Modifier.fillMaxSize().then(wake).testTag("scene").semantics { contentDescription = says; shows(Seen(step, { plot.at(turnedBy(it, y.q)) }, y)) }.fingerFor(step, onDown = { onMark != null }, onUp = { o, _ -> if (onMark != null) turnedBy(plot.back(o), -y.q).let { p -> onMark(P(Math.rint(p.x).coerceIn(-6.0, 6.0) + 0.0, Math.rint(p.y).coerceIn(-6.0, 6.0) + 0.0)) } },
        onMove = { o, _ -> if (onMark != null) turnedBy(plot.back(o), -y.q).let { p -> onMark(P(Math.rint(p.x).coerceIn(-6.0, 6.0) + 0.0, Math.rint(p.y).coerceIn(-6.0, 6.0) + 0.0)) } })) {
        fun g(p: P) = plot.at(turnedBy(p, y.q))
        val flips = y.cards.filter { it.how == How.FLIP }
        for (c in flips) { val d = if (c.level) P(9, 0) else P(0, 9); drawLine(Color.White.copy(alpha = 0.95f), g(-d), g(d), 5.dp.toPx(), StrokeCap.Round, chalkDash) }
        y.mark?.let { p -> val o = g(p); val r = 12.dp.toPx(); drawCircle(Color.White.copy(alpha = 0.35f), r * 1.3f, o); drawCircle(Color.White, r * 1.3f, o, style = Stroke(3.dp.toPx())); drawLine(Color.White, o - Offset(r / 2, r / 2), o + Offset(r / 2, r / 2), 3.dp.toPx(), StrokeCap.Round); drawLine(Color.White, o - Offset(-r / 2, r / 2), o + Offset(-r / 2, r / 2), 3.dp.toPx(), StrokeCap.Round) }
        for (from in y.froms) { for (blue in if (y.both) listOf(false, true) else listOf(false)) { val col = if (blue) Color(0xFFBFD6FF) else Color(0xFFFFC2B2); path.reset(); val n = (y.t * 22).toInt(); for (i in 0..n) { val o = g(y.spot(from, blue, minOf(i / 22f, y.t))); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; if (n > 0) { drawPath(path, Color.Black.copy(alpha = 0.18f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)); drawPath(path, col, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (blue) blueDash else null)) } }
            val o = g(from); drawCircle(Color.White, 4.dp.toPx(), o); if (y.t > 0) drawCircle(Color.White, 8.dp.toPx(), o, style = Stroke(2.dp.toPx())) }
        // Over the paths: a path may lead past them, and their names must be read.
        gate(set, g(P(6.75, 0)), g(P(0, 1)) - g(P.O)); tree(set, g(P(0, 6.75))); for (p in y.poles) pole(g(p), striped = p == Deck.FAR)
        for (from in y.froms) { val a = y.spot(from, false, y.t); val b = if (y.both) y.spot(from, true, y.t) else a; val near = if (y.both) (0.42 * (1 - (a far b) / 1.6)).coerceAtLeast(0.0) else 0.0; val hop = if (y.gone && near > 0.4 && !still) abs(sin(time.value * 5f)) * 0.12 else 0.0
            if (y.gone && y.both && near < 0.1) { drawLine(Color.White, g(a), g(b), 2.dp.toPx(), StrokeCap.Round, gapDash) }
            if (y.gone && near > 0.4) { val c = g(a); for (i in 0 until 8) { val u = Offset(kotlin.math.cos(i * 0.7854f), sin(i * 0.7854f)); drawLine(Color(0xFFFFE96B), c + u * plot.px(1.75), c + u * plot.px(2.2), 3.5.dp.toPx(), StrokeCap.Round) } }
            for (blue in if (y.both) listOf(true, false) else listOf(false)) { val f = y.frame(from, blue, y.t); val side = plot.back(plot.at(f.o) + Offset(plot.px(if (blue) near else -near), -plot.px(hop + if (blue) near * 0.5 else -near * 0.5))); fig.draw(this, plot, Frame(side, f.x, f.y), if (blue) Wear.blue else Wear.red, s = 0.78, sway = 0f, scarf = false); if (names) label(set, plot, side, if (blue) "Blue" else "Red", s = 0.78) } } } }
private fun DrawScope.gate(set: GeoSetter, o: Offset, along: Offset) { val u = along / along.getDistance().coerceAtLeast(0.1f); val v = Offset(-u.y, u.x); val h = 22.dp.toPx(); val wood = Color(0xFF7A4A22); for (k in -1..1) drawLine(wood, o - u * h + v * (k * 6.dp.toPx()), o + u * h + v * (k * 6.dp.toPx()), 3.dp.toPx()); for (k in listOf(-1f, 1f)) { drawCircle(Color(0xFF4A2A10), 7.dp.toPx(), o + u * (k * h)); drawCircle(Color(0xFFD9A565), 4.5.dp.toPx(), o + u * (k * h)) }; badge(set, "gate", o, Color(0xFFFFF3D6), Hue.dark, 9.dp.toPx()) }
private fun DrawScope.tree(set: GeoSetter, o: Offset) { val r = 13.dp.toPx(); for (i in 0 until 7) { val a = i * 0.8976f; drawCircle(Color(0xFF134F1E), r * 0.80f, o + Offset(kotlin.math.cos(a), sin(a)) * (r * 0.95f)) }; for (i in 0 until 7) { val a = i * 0.8976f + 0.4f; drawCircle(Color(0xFF2B8A35), r * 0.55f, o + Offset(kotlin.math.cos(a), sin(a)) * (r * 0.8f)) }; badge(set, "tree", o, Color(0xFFEFFFE0), Hue.dark, 9.dp.toPx()) }
private fun DrawScope.pole(o: Offset, striped: Boolean) { drawCircle(Color.Black.copy(alpha = 0.25f), 11.dp.toPx(), o + Offset(2f, 5f)); drawCircle(Color.White, 10.dp.toPx(), o); if (striped) { drawCircle(Color(0xFFD02B2B), 7.5.dp.toPx(), o); drawCircle(Color.White, 5.dp.toPx(), o); drawCircle(Color(0xFFD02B2B), 2.5.dp.toPx(), o) } else drawCircle(Color(0xFF6B4423), 7.dp.toPx(), o) }

/** The two cards. Red reads them from the left, Blue from the right. The one being walked is lit. */
@Composable internal fun CardPair(a: String?, b: String?, red: Int = -1, blue: Int = -1, both: Boolean = true, onClear: ((Int) -> Unit)? = null) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.SpaceBetween) { WhoGoes("Red reads", Wear.red.cloth, Icon.RIGHT); if (both) WhoGoes("Blue reads", Wear.blue.cloth, Icon.LEFT) }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) { for ((i, c) in listOf(a, b).withIndex()) Card(c, lit = listOfNotNull(Wear.red.cloth.takeIf { red == i }, Wear.blue.cloth.takeIf { blue == i }), onClear = onClear?.takeIf { c != null }?.let { { it(i) } }) } }
/** Three cards for Red alone. */
@Composable internal fun CardRow(texts: List<String>, lit: Int) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) { Row(Modifier.padding(horizontal = 4.dp)) { WhoGoes("Red reads", Wear.red.cloth, Icon.RIGHT) }; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(6.dp)) { texts.forEachIndexed { i, c -> Card(c, lit = if (lit == i) listOf(Wear.red.cloth) else emptyList(), onClear = null) } } }
@Composable private fun WhoGoes(text: String, c: Color, icon: Icon) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { val w: @Composable () -> Unit = { Canvas(Modifier.size(20.dp)) { icon(icon, Color.White, 7.dp.toPx()) } }; if (icon == Icon.LEFT) w(); Box(Modifier.background(c, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 1.dp)) { Say(text, style = sans(14.sp, Color.White, FontWeight.Bold)) }; if (icon == Icon.RIGHT) w() }
@Composable private fun RowScope.Card(text: String?, lit: List<Color>, onClear: (() -> Unit)?) { val shape = RoundedCornerShape(12.dp); val m = Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp)
    val inside: @Composable BoxScope.() -> Unit = { if (text == null) Say("a card", Modifier.align(Alignment.Center), sans(16.sp, Hue.field.soft)) else Say(text, Modifier.align(Alignment.Center).padding(horizontal = 10.dp, vertical = 6.dp), sans(16.sp, Hue.dark, FontWeight.SemiBold, TextAlign.Center)) }
    if (onClear != null) Press(onClear, m.semantics { contentDescription = "Take away: $text" }, color = Color(0xFFFFFCEB), shape = shape) { Box(Modifier.fillMaxSize(), content = inside) }
    else Box(m.background(if (text == null) Color.White.copy(alpha = 0.12f) else Color(0xFFFFFCEB), shape).border(if (lit.isEmpty()) 1.dp else 3.5.dp, when (lit.size) { 0 -> Color.White.copy(alpha = 0.5f); 1 -> lit[0]; else -> Color(0xFF7A2AB0) }, shape), content = inside) }

// ------------------------------------------------------------------------------------------------ the way in

private sealed interface Turn16 { class Bet(val e: Either) : Turn16; class Where(val a: AfterList) : Turn16; class Write(val rack: List<Card>, val task: String, val needs: (Card, Card) -> String?) : Turn16 }
private enum class Now { ASK, WALK, TOLD }

@Composable
internal fun MeetOrPart(stage: Stage) { val depth = stage.depth.coerceIn(1, 3); val rng = stage.rng; val sounds = LocalSounds.current; val q = remember { 90.0 * rng.nextInt(4) }
    fun bet(mix: Int, same: Boolean): Either { repeat(60) { val e = Make.either(rng, mix, true); if (e.same == same) return e }; return if (same) Either(Deck.slide(3, 0), Deck.slide(0, 2), P(-2, -3), true) else Either(Deck.slide(3, 0), Deck.turn(90), P(2, 0), true) }
    val plan = remember { val slides = listOf(Deck.slide(3, 0), Deck.slide(0, -2)); val turns = listOf(Deck.turn(90), Deck.turn(180)); val flips = listOf(Deck.flip(true), Deck.flip(false)); when (depth) {
        1 -> listOf(Turn16.Bet(bet(1, false)), Turn16.Bet(bet(listOf(0, 2).random(rng), true)), Turn16.Write(slides + turns, "Now write two 'different' cards that always meet.") { a, b -> if (a.text == b.text) "Use two 'different' cards." else null })
        2 -> listOf(Turn16.Where(Make.after(rng, 2, turnFirst = true, flip = false, grid = true)), Turn16.Bet(bet(3, rng.nextBoolean())), Turn16.Write(slides + flips + turns[0], "Write a pair with a 'flip' that always meets.") { a, b -> if ((a.how == How.FLIP) == (b.how == How.FLIP)) "One card must be a 'flip', and the other something else." else null })
        else -> listOf(Turn16.Where(chair(rng)), Turn16.Bet(bet(4, false)), Turn16.Write(flips + turns + slides[0], "Write a 'flip' and a 'turn' that always meet.") { a, b -> if (setOf(a.how, b.how) != setOf(How.FLIP, How.TURN)) "One card must 'flip', and one must 'turn'." else null }) } }
    var i by remember { mutableIntStateOf(0) }; val now = plan[i]; var at by remember(i) { mutableStateOf(Now.ASK) }; var right by remember(i) { mutableStateOf(true) }; var picked by remember(i) { mutableStateOf<List<Card>>(emptyList()) }; var tries by remember(i) { mutableIntStateOf(0) }; var note by remember(i) { mutableStateOf("") }; var met by remember { mutableStateOf("") }
    val y = remember(i) { stage.asked(); when (now) { is Turn16.Bet -> Yard(q, listOf(now.e.a, now.e.b), listOf(now.e.from), true); is Turn16.Where -> Yard(q, now.a.cards, listOf(now.a.from), false); is Turn16.Write -> Yard(q, emptyList(), listOf(P(-3, -2)), true) } }
    val run = rememberRun(stage.still, i); rememberFrames(on = run.on) { y.t = run.t * y.end }
    fun walk() { at = Now.WALK; y.t = 0f; y.gone = false; run.go(SECS * y.cards.size) { y.t = y.end; y.gone = true; at = Now.TOLD; if (right) sounds.good() else sounds.pop() } }
    val task = when (now) {
        is Turn16.Bet -> when (at) { Now.ASK -> "The same two cards, in 'opposite' order. Will Red and Blue 'meet'?"; Now.WALK -> "Red goes first card, then second. Blue goes the other way."
            Now.TOLD -> if (now.e.same) (if (right) "They 'meet'! " else "They 'met'! ") + whyMeet(now.e.a, now.e.b) else (if (right) "They 'part'. " else "They 'parted'. ") + whyPart(now.e.a, now.e.b) }
        is Turn16.Where -> when (at) { Now.ASK -> if (depth == 3) "A turn, then a turn back, round 'another' pole. Where will Red end?" else "Red does the first card, then the second. Tap where Red will 'end'."; Now.WALK -> "First card, then second."; Now.TOLD -> if (depth == 3) (if (right) "Yes. " else "") + "The turns cancel, but Red has 'slid' to another place." else (if (right) "Yes! " else "") + if (y.mark?.let { it far Deck.ownRight(now.a.cards, now.a.from) }?.let { it < 0.1 } == true && !right) stands(now.a.cards) else if (right) "The ${landmark(now.a.cards).second} stands still, whichever way Red faces." else "Follow the path: first the 'turn', then the steps." }
        is Turn16.Write -> when (at) { Now.ASK -> note.ifEmpty { now.task }; Now.WALK -> "Three starts, and the same two cards from each."; Now.TOLD -> if (right) "They 'always' meet. ${whyMeet(y.cards[0], y.cards[1])}" else "They 'part'. ${whyPart(y.cards[0], y.cards[1])}" } }
    val lit = if (at == Now.WALK) y.t.toInt().coerceAtMost(1) else -1
    fun finish() = stage.done(when (depth) { 1 -> Keepsake("Two moves, done in the other order, may end somewhere else. Two slides, or two turns round one point, always agree.", "a then b ≠ b then a", met); 2 -> Keepsake("A flip and a slide agree only when the slide runs along the flip's line.", "a then b ≠ b then a", met); else -> Keepsake("Turn one way, then back round another point, and you have slid.", "turn, turn back = slide", met) })
    Place(Hue.field, task, low = 150, pad = {
        when (now) {
            is Turn16.Bet -> { CardPair(now.e.a.text, now.e.b.text, red = lit, blue = if (lit < 0) -1 else 1 - lit); when (at) { Now.ASK -> Line { for (m in listOf(true, false)) Chip(if (m) "They meet" else "They part", size = 18) { val g = if (m) Either.MEET else Either.PART; right = g == now.e.answer; stage.answered(now.e, g, right, guess = 0.5, look = y.look, stage = depth); walk() } }; Now.WALK -> {}; Now.TOLD -> Go(Hue.field, "Next") { i++ } } }
            is Turn16.Where -> { CardPair(now.a.cards[0].text, now.a.cards[1].text, red = lit, both = false); when (at) { Now.ASK -> { Line { Nudges("Mark") { d -> val g = turnedBy(d, -q); val p = y.mark ?: now.a.from; y.mark = P(Math.rint(p.x + g.x).coerceIn(-6.0, 6.0) + 0.0, Math.rint(p.y + g.y).coerceIn(-6.0, 6.0) + 0.0) }; Go(Hue.field, "Walk", y.mark != null) { val m = y.mark!!; right = (m far now.a.end) < 0.1; stage.answered(if (depth == 3) Told("after-list", 0.5, say(now.a.end), mapOf(Bug.CANCEL to say(now.a.from))) else now.a, say(m), right, look = y.look, stage = depth); walk() } } }; Now.WALK -> {}; Now.TOLD -> Go(Hue.field, "Next") { i++ } } }
            is Turn16.Write -> { CardPair(picked.getOrNull(0)?.text, picked.getOrNull(1)?.text, red = lit, blue = if (lit < 0) -1 else 1 - lit, onClear = if (at == Now.ASK) ({ k -> picked = picked.filterIndexed { j, _ -> j != k }; y.cards = picked; note = "" }) else null)
                when (at) { Now.ASK -> { Line(6) { for (c in now.rack) Chip(brief(c), size = 15, picked = picked.any { it === c }, on = picked.size < 2 || picked.any { it === c }, says = "Card: ${c.text}") { picked = if (picked.any { it === c }) picked.filter { it !== c } else picked + c; y.cards = picked; note = "" } }
                        Go(Hue.field, "Send them", picked.size == 2) { val (a, b) = picked; val no = now.needs(a, b); if (no != null) note = no else { y.froms = starts(rng, a, b); right = Deck.swaps(a, b); if (tries == 0) stage.answered(Told("same-either-way", 0.45, Either.MEET, mapOf(Bug.ORDER to Either.PART)), if (right) Either.MEET else Either.PART, right, look = y.look, stage = depth); tries++; if (right) met = "${a.text}, and ${b.text}"; walk() } } }
                    Now.WALK -> {}
                    Now.TOLD -> if (right) Go(Hue.field, "Keep this") { finish() } else Go(Hue.field, "Change a card") { at = Now.ASK; note = ""; y.t = 0f; y.gone = false; y.froms = listOf(P(-3, -2)) } } } }
    }) { size -> YardScene(y, size, "$i ${at.name}", stage.still, "Drill field with a gate and a tree. ${tellYard(y)}", onMark = if (now is Turn16.Where && at == Now.ASK) ({ p -> y.mark = p }) else null) } }
/** The field in words: where things are, as steps from the middle. */
internal fun tellYard(y: Yard): String { fun where(p: P) = listOfNotNull(if (p.x > 0) "${num(p.x)} towards the gate" else if (p.x < 0) "${num(-p.x)} away from the gate" else null, if (p.y > 0) "${num(p.y)} towards the tree" else if (p.y < 0) "${num(-p.y)} away from the tree" else null).joinToString(" and ").ifEmpty { "on the middle" }
    return (if (y.froms.isEmpty()) "Nobody is on it yet." else (if (y.both) "Red and Blue start" else "Red starts") + " ${y.froms.joinToString("; or ") { where(it) }}, counted from the middle.") + "${y.cards.filter { it.how == How.FLIP }.map { it.level }.distinct().joinToString("") { " A chalk line runs through the middle, straight to the ${if (it) "gate" else "tree"}." }}${if (y.poles.any { it == P.O }) " A pole stands in the middle." else ""}${if (Deck.FAR in y.poles) " A striped pole stands 4 steps towards the gate." else ""}${y.mark?.let { " Your mark: ${where(it)}." } ?: ""}${if (y.gone) " End: ${y.froms.joinToString("; ") { f -> "Red ${where(y.spot(f, false, y.end))}" + if (y.both) ", Blue ${where(y.spot(f, true, y.end))}" else "" }}." else ""}" }
private fun brief(c: Card) = when (c.how) { How.SLIDE -> c.text.replace(" towards", " to").replace(" steps", "").replace(" step", ""); How.TURN -> c.text.removePrefix("a ").substringBefore(" round"); How.FLIP -> if (c.level) "flip, line to the gate" else "flip, line to the tree" }
/** The steps that come after a turn, in words, and what they are measured by: "away from the tree", "tree". */
internal fun landmark(cards: List<Card>): Pair<String, String> { val i = cards.indices.firstOrNull { k -> cards[k].how == How.SLIDE && cards.take(k).any { it.how == How.TURN } } ?: cards.indexOfFirst { it.how == How.SLIDE }; val s = cards[i].text.substringAfter("steps ").substringAfter("step "); return s to s.substringAfterLast(" ") }
/** What to say to someone who took "towards the gate" for "the way I face now". */
internal fun stands(cards: List<Card>) = landmark(cards).let { (way, what) -> "'${way.replaceFirstChar { it.uppercase() }}' does not turn with you. The $what stands still." }
internal fun whyMeet(a: Card, b: Card) = when (setOf(a.how, b.how)) { setOf(How.SLIDE) -> "Steps add up in any order."; setOf(How.TURN) -> "Turns round 'one' pole add up in any order."; setOf(How.FLIP, How.SLIDE) -> "The flip leaves steps 'along' its line alone."; setOf(How.FLIP) -> "The two lines are square-on, or the same."; else -> "A 'half' turn round a pole on the line has no left or right." }
internal fun whyPart(a: Card, b: Card) = when (setOf(a.how, b.how)) { setOf(How.SLIDE, How.TURN) -> "Step first, and the turn swings your 'steps' round too."; setOf(How.FLIP, How.SLIDE) -> "The flip sends steps 'across' the line the other way."; setOf(How.TURN) -> "Two different poles: the 'order' matters."; setOf(How.FLIP, How.TURN) -> "The flip changes a 'left' turn into a 'right' one."; else -> "The order matters." }
/** Up to three starts well apart, from which both orders stay on the field and part clearly when they part at all. */
internal fun starts(rng: kotlin.random.Random, a: Card, b: Card): List<P> { val out = ArrayList<P>(); repeat(60) { if (out.size < 3) Make.start(rng, a, b)?.let { p -> val ends = listOf(p, Deck.end(listOf(a, b), p), Deck.end(listOf(b, a), p)); if (out.none { o -> (listOf(o, Deck.end(listOf(a, b), o), Deck.end(listOf(b, a), o))).any { u -> ends.any { v -> (u far v) < 1.9 } } }) out += p } }; return out.ifEmpty { listOf(P(-3, -2)) } }
/** Quarter turn one way round the plain pole, then back round the striped one. */
private fun chair(rng: kotlin.random.Random): AfterList { val s = if (rng.nextBoolean()) 90 else -90; val cs = listOf(Deck.turn(s, P.O, "plain"), Deck.turn(-s, Deck.FAR, "striped")); repeat(200) { val p = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val w = Deck.walk(cs, p); if (w.all { abs(it.x) <= 6 && abs(it.y) <= 6 } && p.len > 1.4 && (p far Deck.FAR) > 1.4 && w.zipWithNext().all { (u, v) -> (u far v) > 0.9 }) return AfterList(cs, p, true) }; return AfterList(cs, P(1, 2 * if (s > 0) -1 else 1), true) }
