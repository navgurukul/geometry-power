package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton

import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tan

/** A whitewashed house with an indigo foot and an empty doorway. */
private object House { val ground = Color(0xFFF4D9E2); val wall = Color(0xFFFFF6EF); val foot = Color(0xFF4B3F9E); val ink = Color(0xFF2B1B3D); val glow = Color(0xFF8E1B5B); val dark = Color(0xFF2A2140); val frame = Color(0xFF8A5A2B); val door = Color(0xFFF2A72E); val doorDark = Color(0xFF9A5B0C); val plank = Color(0xFFD98C1C); val slip = Color(0xFFFFF0A8); val main = Color(0xFF9C2468); val floor = Color(0xFFD9A98B) }
/** The promise as it is written on an order for a door. */
internal val Vow.order get() = when (this) { Vow.HALVED -> "diagonals cut in half"; Vow.SAME -> "equal diagonals"; Vow.SQUARE_ON -> "diagonals square-on"; Vow.ONE_HALVED -> "one diagonal cut in half"; else -> low }
/** A panel 90 wide and 200 high that leans: its sides stay as long as ordered. */
internal fun leaning(deg: Double, w: Double = 90.0, h: Double = 200.0): List<P> { val s = P.polar(h, deg); return listOf(P.O, P(w, 0.0), P(w, 0.0) + s, s).map { it - (P(w, 0.0) + s) / 2.0 } }
/** An example of a sort, stood up as a door and about as tall. */
internal fun stood(q: List<P>): List<P> { val i = (0..3).maxBy { q[it] far q[(it + 1) % 4] }; val t = q.map { spin(it, P.O, 90 - (q[(i + 1) % 4] - q[i]).dir) }; val m = P((t.minOf { it.x } + t.maxOf { it.x }) / 2, (t.minOf { it.y } + t.maxOf { it.y }) / 2); val k = minOf(200 / (t.maxOf { it.y } - t.minOf { it.y }), 165 / (t.maxOf { it.x } - t.minOf { it.x })); return t.map { (it - m) * k } }

private fun DrawScope.door(plot: Plot, q: List<P>, at: P, turn: Double = 0.0, knob: Float = 0f, marks: Boolean = false) { val o = q.map { plot.at(spin(it, P.O, turn) + at) }; val p = outline(o); drawPath(outline(o.map { it + Offset(4f, 8f) }), Color.Black.copy(alpha = 0.16f)); drawPath(p, House.door); clipPath(p) { val x0 = o.minOf { it.x }; val x1 = o.maxOf { it.x }; for (k in 1..5) { val x = x0 + (x1 - x0) * k / 6f; drawLine(House.plank, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx()) } }
    drawPath(p, House.doorDark, style = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round)); if (marks) marks(plot, q.map { spin(it, P.O, turn) + at }, vows(q, 1e-6), setOf(Mark.CORNERS), nook = 11.dp); if (knob > 0f) drawCircle(House.dark.copy(alpha = knob), 5.dp.toPx(), plot.at(at + P(30, 0))) }

/** The doorway at the right, Ella's door on its way to it. [go] runs from 0 (on the ground at the left) to 1 (at the doorway). */
@Composable private fun Doorway(q: List<P>, fits: Boolean, planks: Boolean, go: Float, shake: Float, knob: Float, mood: EllaMood, modifier: Modifier) = Box(modifier) {
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (planks) "A pile of planks lies beside the doorway" else if (go < 0.5f) "Ella's new door stands beside the doorway" else if (fits) "The door fits the doorway" else "The door does not fit the doorway" }) { val f = size.height * 0.86f
        drawRoundRect(House.wall, size = size, cornerRadius = CornerRadius(16.dp.toPx())); drawRect(Brush.verticalGradient(listOf(House.foot.copy(alpha = 0.95f), House.foot), f - 34.dp.toPx(), f), Offset(0f, f - 34.dp.toPx()), Size(size.width, 34.dp.toPx())); drawRect(House.floor, Offset(0f, f), Size(size.width, size.height - f - 8.dp.toPx())); drawRoundRect(House.floor, Offset(0f, size.height - 20.dp.toPx()), Size(size.width, 20.dp.toPx()), CornerRadius(16.dp.toPx()))
        val plot = Plot(Rect(0f, size.height * 0.05f, size.width, f), Span(P(-200, -108), P(200, 108))); val c = P(98.0, -108.0 + 104.0); val open = Rect(plot.at(c + P(-49, 104)), plot.at(c + P(49, -104))); val w = 9.dp.toPx(); drawRect(House.frame, open.topLeft - Offset(w, w), Size(open.width + 2 * w, open.height + w)); drawRect(Brush.verticalGradient(listOf(Color(0xFF3B2F63), House.dark), open.top, open.bottom), open.topLeft, open.size)
        val from = P(-88.0, -108.0 + 104.0); val at = from + (c - from) * go.toDouble() + P(shake * 5.0, 0.0); val low = q.minOf { it.y }; door(plot, q, at + P(0.0, -104.0 - low + 4 - 0.0) * 1.0, knob = knob, marks = !planks && (go < 0.05f || !fits)) }
    Ella(Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 4.dp).size(58.dp, 34.dp), mood) }

/** The words of the order, on a yellow slip. */
@Composable private fun Slip(title: String, words: List<Vow>, fresh: Vow?, left: List<Vow> = words) = Column(Modifier.fillMaxWidth().drawBehind { drawRoundRect(Color(0xFF6B3A50).copy(alpha = 0.18f), Offset(0f, 3.dp.toPx()), size, CornerRadius(6.dp.toPx())); drawRoundRect(House.slip, cornerRadius = CornerRadius(6.dp.toPx())); drawCircle(House.main, 5.dp.toPx(), Offset(size.width / 2, 2.dp.toPx())) }.padding(horizontal = 14.dp, vertical = 9.dp), Arrangement.spacedBy(2.dp)) {
    Say(title, style = sans(15.sp, House.ink.copy(alpha = 0.7f), FontWeight.SemiBold), glow = House.glow); if (words.isEmpty()) Say("…", style = sans(17.sp, House.ink)); words.forEach { val gone = it !in left; Say("${words.indexOf(it) + 1}.  ${it.order}", if (gone) Modifier.semantics { contentDescription = "rubbed out: ${it.order}" } else Modifier, sans(17.sp, if (gone) House.ink.copy(alpha = 0.55f) else if (it == fresh) House.glow else House.ink, FontWeight.Bold).let { s -> if (gone) s.copy(textDecoration = TextDecoration.LineThrough) else s }, House.glow) } }

private enum class Job { WATCH, MENDED, MEND, TRIM, ALONE }
/**
 * "She made what you wrote": Ella keeps every word of an order and no more, so loose words get a door that is no rectangle. Someone who comes back gets it the other way round: an order that
 * says too much, to be cut down until one word less would let a loose door through.
 */
@Composable internal fun ExactWords(stage: Stage) { val r = stage.rng; val who = remember { stage.scene(Life.BUILD).who }; val still = LocalStill.current; val sound = LocalSounds.current; val deep = stage.depth >= 3
    // For the second order: what is written already, and four more promises to choose from, at least one of which mends it.
    val (base, offer) = remember { listOf(listOf(Vow.SAME) to listOf(Vow.SQUARE_ON, Vow.HALVED, Vow.ONE_PARALLEL, Vow.NEIGHBOURS), listOf(Vow.HALVED) to listOf(Vow.SQUARE_ON, Vow.SAME, Vow.OPPOSITE, Vow.EVEN), listOf(Vow.BOTH_PARALLEL) to listOf(Vow.EVEN, Vow.OPPOSITE, Vow.ONE_SQUARE, Vow.SQUARE_ON)).random(r) }
    val pen = remember { if (deep) listOf(Vow.HALVED, Vow.SAME, Vow.SQUARE_ON, Vow.ONE_HALVED) else listOf(Vow.OPPOSITE, Vow.EVEN, Vow.ONE_SQUARE, Vow.HALVED, Vow.SAME, Vow.SQUARE_ON) }
    val wordy = remember { WORDY.random(r).shuffled(r) }; var at by remember { mutableStateOf(if (deep) Job.TRIM else Job.WATCH) }; var words by remember { mutableStateOf(if (deep) wordy else listOf(Vow.OPPOSITE)) }; var rubs by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; var q by remember { mutableStateOf<List<P>>(leaning(71.0)) }; var fits by remember { mutableStateOf(false) }; var squat by remember { mutableStateOf(false) }; var sent by remember { mutableIntStateOf(0) }; var out by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var lean by remember { mutableStateOf(71.0) }; var last by remember { mutableStateOf<Sort?>(null) }; val go = remember { Animatable(0f) }; val shake = remember { Animatable(0f) }; val knob = remember { Animatable(0f) }; val straight = remember { Animatable(0f) }
    LaunchedEffect(at) { stage.asked() }
    // The door walks over; then it bumps, or goes in.
    LaunchedEffect(sent) { if (sent == 0) return@LaunchedEffect; out = false; knob.snapTo(0f); if (still) go.snapTo(1f) else { go.snapTo(0f); delay(260); go.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }; if (fits) { sound.good(); if (still) knob.snapTo(1f) else knob.animateTo(1f, tween(300)) } else { sound.thud(); if (!still) { shake.snapTo(1f); shake.animateTo(0f, tween(500)) } }; out = true }
    val mend = remember { Animatable(0f) }
    /** What the words force: a door 200 high fits; words that let nothing through but squares get one, as wide as the doorway and too low for it; loose words get a shape that keeps them and is no rectangle. */
    fun make() { val hole = loophole(words, Kind.RECTANGLE, r, last); last = hole; squat = hole == null && must(Kind.SQUARE, words) == "must"; fits = hole == null && !squat; tries++; q = if (squat) leaning(90.0, 90.0, 90.0) else if (hole == null) leaning(90.0) else stood(hole.shapes.random(r)); sent++ }
    fun send() { make(); val sure = fits || squat; if (!told) { told = true
        if (at == Job.MEND) { val v = words.last(); val right = offer.filter { must(Kind.RECTANGLE, base + it) == "must" }; val fooled = BELIEFS.mapNotNull { b -> offer.firstOrNull { it !in right && must(Kind.RECTANGLE, base + it, among = believed(b)) == "must" }?.let { b to it.order } }.toMap(); stage.answered(Told(Fam.WORD, 0.5, right[0].order, fooled), if (v in right) right[0].order else v.order, guess = right.size / 4.0, stage = 3) }
        else if (at == Job.TRIM) { val tight = sure && spare(words, Kind.RECTANGLE) == null; fun t(l: List<Vow>): String { return wordy.filter { it in l }.joinToString(", ") { it.order } }; val fooled = BELIEFS.mapNotNull { b -> wordy.firstOrNull { must(Kind.RECTANGLE, listOf(it), among = believed(b)) == "must" && must(Kind.RECTANGLE, listOf(it)) != "must" }?.let { b to t(listOf(it)) } }.toMap(); stage.answered(Told(Fam.MUST, 0.6, "no word to spare", fooled), if (tight) "no word to spare" else t(words), guess = 0.2, stage = 3) }
        else { val fooled = BELIEFS.filter { !sure && must(Kind.RECTANGLE, words, among = believed(it)) == "must" }.associateWith { words.joinToString(", ") { w -> w.order } }; stage.answered(Told(Fam.MUST, 0.6, "must be a rectangle", fooled), if (sure) "must be a rectangle" else words.joinToString(", ") { it.order }, guess = 0.1, stage = 3) } } }
    val spare = if (at >= Job.TRIM && fits && out) spare(words, Kind.RECTANGLE) else null; val top = last?.let { top(it.names) }
    val task = when (at) { Job.WATCH -> if (sent == 0) "$who ordered a door. Ella makes 'exactly' what is written." else if (!out) "Here it comes." else "She kept the order, and still the door leans: the words were too 'loose'."
        Job.MENDED -> if (!out) "One more word. Watch her door." else "'At least one square corner' mended it. The other three follow."
        Job.MEND -> if (sent == 0 || words.size == base.size) "The next order is loose too. Which word mends it?" else if (!out) "She makes what it says." else if (fits) "Now it 'must' be a rectangle. No loose door is left." else "She kept both words, but this is ${top!!.a.replace(top.say, "'${top.say}'")} and no 'rectangle'."
        Job.TRIM -> if (out && spare != null) "It fits. But one word less would still be enough." else if (out && fits) "It fits, and every word left is needed." else if (out) "Too few: ${top!!.quoted} keeps every word that is left." else if (sent > 0) "She makes what is left." else if (rubs == 0) "$who's order says too much. Rub out 'all' that a door can do without." else "Is it still sure to be a 'rectangle'?"
        Job.ALONE -> if (words.isEmpty()) "Now write one 'alone'" + (if (deep) ", with words about the 'diagonals' only." else ", without the word 'rectangle'.") else if (!out || sent == 0) "What could she still make from these words?" else if (squat) "Every such door is a 'square'. A 'rectangle' too, but too low here." else if (!fits) "She found a hole: ${top!!.a.replace(top.say, "'${top.say}'")} keeps every word." else if (spare != null) "It fits. But '${spare.order}' was promised already." else "It fits, and no word is wasted." }
    val under = when { at == Job.WATCH && out -> "Its opposite sides are equal, as ordered."; at == Job.MEND && out && !fits -> "Try another word."; at == Job.ALONE && out && squat -> "Which word asks too much?"; at == Job.ALONE && out && !fits -> "Which word shuts that hole?"; at == Job.TRIM && sent == 0 && rubs == 0 -> "Tap a word to rub it out."; at == Job.TRIM && out && !fits -> "Tap a word to write it again."; at == Job.TRIM && out && spare != null -> if (tries >= 2) "Can a door do without word ${wordy.indexOf(spare) + 1}?" else "Which one?"; at == Job.ALONE && words.isEmpty() -> "Use as few words as you can."; else -> "" }
    fun toggle(v: Vow) { rubs++; if (at == Job.TRIM) words = if (v in words) words - v else wordy.filter { it in words || it == v } else if (at == Job.MEND) { words = if (v in words) base else base + v } else words = if (v in words) words - v else if (words.size < 3) words + v else words; if (out) { out = false; sent = 0; squat = false } }
    LaunchedEffect(at, sent) { if (sent == 0) go.snapTo(0f) }
    val busy = sent > 0 && !out
    Bay(task, under, House.ground, House.ink, House.glow, pad = { when (at) {
        Job.WATCH -> if (sent == 0) MainButton("Hang the door", { sent++ }, color = House.main) else if (out) MainButton("Add one word", { words = words + Vow.ONE_SQUARE; fits = true; at = Job.MENDED; out = false; lean = 71.0; sent++ }, color = House.main)
        Job.MENDED -> if (out) MainButton("The next order", { at = Job.MEND; words = base; sent = 0; out = false; fits = false; last = null; q = stood(loophole(base, Kind.RECTANGLE, r)!!.shapes[0]) }, color = House.main)
        else -> { val done = out && fits && (at != Job.TRIM || spare == null); if (!done) { val list = if (at == Job.MEND) offer else if (at == Job.TRIM) wordy else pen; Pairs(list.map { it.order.removePrefix("at least ") }, list.indices.filter { list[it] in words }.toSet(), ink = House.ink, says = { list[it].order + if (list[it] in words) ", written" else if (at == Job.TRIM) ", rubbed out" else "" }) { if (!busy) toggle(list[it]) } }
            if (done && at < Job.ALONE) MainButton("Write one alone", { at = Job.ALONE; words = emptyList(); sent = 0; out = false; fits = false; told = false; last = null }, color = House.main) else if (done) { if (spare != null) Side { Pick("Rub it out") { words = words - spare } }; MainButton("Keep this", { stage.done(Keepsake("Words are tight when every shape that keeps them is the one you mean. Look for the odd one that keeps them too.", "", "'Opposite sides equal' lets a door lean. With 'one square corner' it must be a rectangle.")) }, color = House.main) }
            else MainButton("Send it", { send() }, color = House.main, enabled = !busy && sent == 0 && (if (at == Job.MEND) words.size > base.size else if (at == Job.TRIM) rubs > 0 && words.isNotEmpty() else words.isNotEmpty())) } } }) {
        // In the worked order the learner sees the same door straighten, side lengths kept.
        LaunchedEffect(at) { if (at == Job.MENDED) { if (still) mend.snapTo(1f) else { mend.snapTo(0f); mend.animateTo(1f, tween(900)) } } }
        val shape = if (at == Job.WATCH) leaning(71.0) else if (at == Job.MENDED) leaning(71.0 + 19.0 * mend.value.toDouble().let { if (it >= 1.0) 1.0 else it }) else q
        Slip(if (at == Job.ALONE) "Your order: one door with" else "Order: one door with", if (at == Job.TRIM) wordy else words, if (at == Job.TRIM) null else if (at == Job.MENDED) Vow.ONE_SQUARE else words.getOrNull(base.size).takeIf { at == Job.MEND }, words)
        val blank = at >= Job.MEND && sent == 0; Doorway(if (blank) emptyDoor else shape, fits, blank, if (sent == 0) 0f else go.value, sin(shake.value * 6 * PI).toFloat() * shake.value, if (fits) knob.value else 0f, if (out && fits) EllaMood.CHEER else if (out) EllaMood.CURIOUS else EllaMood.HAPPY, Modifier.tall(170, 1.9f)) } }
/** Before an order is sent there is no door yet, only a pile of planks. */
private val emptyDoor = leaning(90.0, 120.0, 14.0)
