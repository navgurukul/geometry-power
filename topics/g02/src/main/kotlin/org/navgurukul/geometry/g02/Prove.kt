package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.readEach
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Tasks unlike the practice, with no hints: two clocks, a bolt, or a drawing of one's own. */
@Composable
internal fun ProveIt(stage: Stage) { val which = remember { stage.rng.nextInt(3) }; when (which) { 0 -> WallAndWrist(stage); 1 -> TheBolt(stage); else -> DrawOne(stage) } }

// ------------------------------------------------------------------------------------------------ wall and wrist

/** Which hand's tip goes further? The other half of the riders' lesson: this one does depend on length. */
internal data class Further(val k: Clocks) : Ask2() { override val family = "most-turn"; override val need = 3; override val guess = 1.0 / 3; override val difficulty = 0.4; override val bugAnswers = emptyMap<String, String>(); override val answer = if (k.tip(k.wall) > k.tip(k.wrist)) WALL else if (k.tip(k.wall) < k.tip(k.wrist)) WRIST else Riders.SAME
    companion object { const val WALL = "the wall clock"; const val WRIST = "the watch" } }

private fun DrawScope.face(set: GeoSetter, c: Offset, r: Float, from: Int, to: Int, at: Double, rim: Color, trail: Boolean) { val hour = { h: Int -> 90 - h * 30.0 }
    drawCircle(Color(0x33000000), r + 7.dp.toPx(), c + Offset(0f, 4.dp.toPx())); drawCircle(rim, r + 7.dp.toPx(), c); drawCircle(Color(0xFFFFFDF6), r, c)
    for (i in 1..12) { val o = ray(hour(i)); if (r > 70.dp.toPx()) geo(set, "$i", c + o * r * 0.82f, sans((r / density / 9.5f).coerceIn(9f, 16f).sp, if (i == from || i == to) Hue.ink else Hue.soft, if (i == from || i == to) FontWeight.Black else FontWeight.SemiBold)); drawLine(Hue.soft, c + o * r * 0.93f, c + o * r * 0.985f, r * 0.02f) }
    if (trail) { wedge(c, r * 0.4f, hour(from), -at, Hue.turn.copy(alpha = 0.45f)); turnArc(c, r * 0.4f, hour(from), -at, Hue.deep, 3.dp); turnArc(c, r * 0.7f, hour(from), -at, Hue.rani, 3.dp, head = false); drawLine(ON_LIGHT.start, c, c + ray(hour(from)) * r * 0.7f, 2.dp.toPx(), StrokeCap.Round) }
    drawLine(Hue.ink, c, c + ray(hour(from) - at) * r * 0.7f, r * 0.055f, StrokeCap.Round); drawCircle(Hue.ink, r * 0.05f, c) }

@Composable
private fun WallAndWrist(stage: Stage) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current; val k = remember { Clocks.make(stage.rng) }; var step by remember { mutableIntStateOf(0) }; val run = rememberSpin(0.0, stage.still); val c0 = remember { Corner(k.turn, 60, 20, norm(90 - k.from * 30.0), -1) }; val name = nameOf(k.turn)!!
    fun more(s: String) { stage.tell(Riders(Further.WRIST, Further.WALL), s, look = null); step = 1; stage.asked() }
    fun kind(n: String) { stage.tell(NameIt(c0), n, look = null); step = 2; stage.asked() }
    fun far(s: String) { stage.tell(Further(k), s); step = 3; run.walk(k.turn.toDouble(), 5200) { sounds.good() } }
    fun tap(s: String) { if (step == 0) more(s) else if (step == 2) far(s) }
    Place(when (step) { 0 -> "Both minute hands go from ${k.from} to ${k.to}. Which hand 'turns' more?"; 1 -> "What kind of turn does the wall clock's hand make?"; 2 -> "Which hand's 'tip' travels further?"; else -> "Both hands make '${name.one}'." },
        Brush.verticalGradient(listOf(Color(0xFFDCE7F3), Color(0xFFB9CCE0))), lines = 3, more = if (step == 3) "The long hand's tip goes about ${k.tip(k.wall).roundToInt()} cm, the short one's about ${k.tip(k.wrist).roundToInt()} cm." else null, pad = { when (step) { 0, 2 -> { Bar { Slip("The wall clock") { tap(Further.WALL) }; Slip("The watch") { tap(Further.WRIST) } }; Slip("Both the same") { tap(Riders.SAME) } }
            1 -> { Bar(gap = 7.dp) { for (n in listOf(Name.ACUTE, Name.RIGHT, Name.OBTUSE)) Slip(n.word, size = 16f) { kind(n.word) } }; Bar(gap = 7.dp) { for (n in listOf(Name.STRAIGHT, Name.REFLEX, Name.FULL)) Slip(n.word, size = 16f) { kind(n.word) } } }
            else -> Go("Keep this", !run.busy) { stage.done(Keepsake("A long hand and a short hand turn the same. Only the tips travel differently.", example = "From ${k.from} to ${k.to}, every minute hand makes ${name.one}.")) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val R = min(W * 0.36f, H * 0.36f); val r = R * 0.36f; val a = Offset(W * 0.40f, R + 14 * d); val b = Offset(W * 0.80f, min(H - maxOf(r + 40 * d, 2.3f * r + 4 * d), a.y + R + r))
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A wall clock with a minute hand of ${k.wall} centimetres, and a watch with one of ${k.wrist} centimetre" }.finger(onDown = { step == 0 || step == 2 }, onUp = { p, t -> if (t) { if ((p - a).getDistance() < R) tap(Further.WALL) else if ((p - b).getDistance() < r + 14 * d) tap(Further.WRIST) } })) {
            drawRoundRect(Color(0xFF6B4A36), Offset(b.x - r * 0.62f, b.y - r * 2.3f), Size(r * 1.24f, r * 4.6f), CornerRadius(r * 0.3f)); for (y in listOf(-1.9f, -1.55f, 1.55f, 1.9f)) drawCircle(Color(0xFF3F2A1E), 2.4f * d, b + Offset(0f, y * r))
            face(set, a, R, k.from, k.to, run.at, Color(0xFF2F5D86), step == 3); face(set, b, r, k.from, k.to, run.at, Color(0xFFC79A3C), step == 3)
            // How long the hands really are, said in numbers because the picture cannot show it.
            tag(set, "hand ${k.wall} cm", Offset(a.x, a.y + R + 22 * d), Color.White, W); tag(set, "hand ${k.wrist} cm", Offset(b.x, b.y + r + 20 * d), Color.White, W); geo(set, "Not drawn to size", Offset(W * 0.24f, H - 12 * d), sans(12.5.sp, Hue.soft, FontWeight.Medium)) } } }

// ------------------------------------------------------------------------------------------------ the bolt

/** Someone claims a turn of one right angle, [claim] 1 clockwise or −1 back. Would the bolt end the same way up? Worked out, not assumed: half the claims are false. */
internal data class Story(val b: Bolt, val claim: Int) : Ask2() { override val family = "turns-add"; override val need = 4; override val guess = 0.5; override val difficulty = 0.6; override val bugAnswers = emptyMap<String, String>()
    /** The least number of right angles that ends there: 1 clockwise or −1 back. */
    val short = if (b.end == 3) -1 else b.end; override val answer = if (claim.mod(4) == b.end) "yes" else "no" }
private fun sayRights(k: Int) = when (k) { 1 -> "a right angle"; 2 -> "half a turn"; 3 -> "three right angles"; else -> "a full turn" }
private val COUNT = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve")

private val HEX = Path()
private fun DrawScope.bolt(c: Offset, r: Float, dir: Double) { drawCircle(Color(0x33000000), r * 1.42f, c + Offset(0f, r * 0.06f)); drawCircle(Color(0xFFB9C2CA), r * 1.38f, c); drawCircle(Color(0xFF8D99A4), r * 1.38f, c, style = Stroke(r * 0.05f))
    val hex = HEX.apply { rewind(); for (i in 0 until 6) { val q = c + ray(dir + 30 + i * 60) * r * 1.05f; if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }; drawPath(hex, Color(0xFF66737F)); drawPath(hex, Color(0xFF4A5661), style = Stroke(r * 0.05f)); drawCircle(Color(0xFF7D8A96), r * 0.78f, c)
    drawLine(Color.White, c + ray(dir) * r * 0.15f, c + ray(dir) * r * 0.86f, r * 0.13f, StrokeCap.Round); drawCircle(Hue.rim, r * 0.12f, c + ray(dir) * r * 0.84f) }

@Composable
private fun TheBolt(stage: Stage) { val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val b = remember { Bolt.make(stage.rng) }; val story = remember { Story(b, if (stage.rng.nextBoolean()) 1 else -1) }; val (one, two) = remember { World.NAMES.shuffled(stage.rng).take(2).let { it[0] to it[1] } }
    var step by remember { mutableIntStateOf(0) }; var side by remember { mutableIntStateOf(-1) }; var laid by remember { mutableIntStateOf(0) }; val run = rememberSpin(0.0, stage.still); val other = rememberSpin(0.0, stage.still); val notches = b.rights.map { it * 3 }
    fun point(i: Int) { if (step == 0) { side = i; buzz() } }
    fun place() { stage.tell(TurnsAdd(0, notches, false), "post ${side * 3}", guess = 0.25); step = 1; stage.asked() }
    fun same(s: String) { stage.tell(story, s); step = 2; stage.asked() }
    fun many() { stage.tell(TurnsAdd(0, notches, true), "${laid * 3}"); step = 3; run.walk(b.sum * 90.0, 2600) { sounds.good(); other.walk(story.short * 90.0) } }
    val told = b.rights.map(::sayRights).let { it.dropLast(1).joinToString(", ") + ", then " + it.last() }
    Place(when (step) { 0 -> "$one turns this bolt 'clockwise'. Where will its mark point?"; 1 -> "$two says: “One right angle, ${if (story.claim < 0) "anticlockwise" else "clockwise"}.” Could that be?"; 2 -> "How many right angles did $one turn 'in all'? Lay them on the bolt."
        else -> "$one turned ${COUNT[b.sum]} 'right angles' in all." }, Brush.verticalGradient(listOf(Color(0xFFF2E3D5), Color(0xFFDDC3AB))), lines = 4, more = when (step) { 0 -> "It makes $told."; 1 -> "$two saw only the start and the end."; 2 -> "It was $told."; else -> "One right angle ${if (story.short < 0) "anticlockwise" else "clockwise"} ends at the same place. Only the 'turn' differs." }, pad = { when (step) { 0 -> Go("It points here", side >= 0) { place() }; 1 -> Bar { Slip("Yes, it fits") { same("yes") }; Slip("No, it does not") { same("no") } }
            2 -> Bar { Slip("Less", enabled = laid > 0) { laid-- }; Go("That many", laid > 0) { many() }; Slip("More", enabled = laid < 12) { laid++; buzz() } }; else -> Go("Keep this", !run.busy && !other.busy) { stage.done(Keepsake("Where a thing points does not say how far it turned.", example = "$told: ${COUNT[b.sum]} right angles in all.")) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val c = Offset(W / 2, H / 2); val R = min(W, H) / 2 - 12 * d; val r = R * (if (step < 2) 0.42f else 0.33f)
        Canvas(Modifier.fillMaxSize().testTag("bolt").semantics { contentDescription = "A bolt from above. Its mark points up." + if (step == 2) " $laid right angles laid." else "" }.finger(onDown = { step == 0 || step == 2 }, onUp = { p, t -> if (t) { if (step == 0) point(((90 - dirOf(p - c)) / 90).roundToInt().mod(4)) else if (step == 2 && laid < 12) { laid++; buzz() } } })) {
            drawCircle(Color(0x18000000), R, c)
            if (step == 0) for (i in 0..3) { val q = c + ray(90 - i * 90.0) * R * 0.80f; drawCircle(if (i == side) Hue.turn else Color.White, 24 * d, q); drawCircle(if (i == side) Hue.deep else Hue.soft, 24 * d, q, style = Stroke(2 * d)); val a = 90 - i * 90.0; drawPath(Path().apply { val t = q + ray(a) * 12f * d; val l = q + ray(a + 140) * 12f * d; val m = q + ray(a - 140) * 12f * d; moveTo(t.x, t.y); lineTo(l.x, l.y); lineTo(m.x, m.y); close() }, Hue.ink) }
            // Quarter pieces, four to a ring.
            if (step == 2) for (i in 0 until laid) { val q = R * (0.60f + 0.155f * (i / 4)); val z = R * 0.13f; drawArc(if (i % 2 == 0) Hue.turn else Color(0xFFE88A12), -90f + (i % 4) * 90f + 2f, 86f, false, c - Offset(q, q), Size(2 * q, 2 * q), style = Stroke(z)) }
            if (step == 3) { turnArc(c, R * 0.52f, 90.0, -run.at, Hue.deep, 6.dp, pitch = (R * 0.13f / d).dp); if (other.at != 0.0) turnArc(c, R * 0.95f, 90.0, -other.at, Hue.rani, 5.dp); drawLine(Hue.soft, c + ray(90.0) * r * 1.4f, c + ray(90.0) * R, 2 * d) }
            bolt(c, r, if (step == 1) 90.0 else 90 - run.at); if (step == 1) { tag(set, "start", c + Offset(0f, -R * 0.9f), Color.White, W); val e = c + ray(90 - b.end * 90.0) * R * 0.80f; dots(c + ray(90 - b.end * 90.0) * r * 1.5f, e, Hue.rim, 4 * d); tag(set, "end", e, Color.White, W) } }
        Here { if (step == 0) for (i in 0..3) Hush("The mark points ${Bolt.SIDES[i]}", c + ray(90 - i * 90.0) * R * 0.80f, 52.dp) { point(i) } } } }

// ------------------------------------------------------------------------------------------------ draw one

/** What was asked for on a sheet of paper, and what was drawn. [t] is the turn they meant. */
internal data class Sketched(val big: Boolean, val t: Double, /** How many times longer the first corner's lines are than the second's. */ val ratio: Double = 9.0) : Ask2() { override val family = "name-it"; override val need = 3; override val guess = if (big) 0.25 else 0.4; override val difficulty = if (big) 0.6 else 0.35
    override val answer = if (big) "reflex, short lines" else "acute"
    val given = (nameOf(t)?.word ?: NO_ANGLE) + if (!big) "" else if (ratio >= 1.5) ", short lines" else ", long lines"
    override val bugAnswers = if (big && t < 180) mapOf(Bug.SHORT to given) else emptyMap() }

/** The corner in a finger drawing: first tip, corner, last tip. Two lines that meet, one bent line, or three taps. Null when there is none. */
internal fun cornerIn(strokes: List<List<P>>, tap: Double = 7.0): List<P>? {
    if (strokes.isEmpty()) return null
    fun small(s: List<P>) = s.maxOf { it.x } - s.minOf { it.x } <= tap && s.maxOf { it.y } - s.minOf { it.y } <= tap
    fun fine(ps: List<P>) = ps.takeIf { (it[0] far it[1]) >= 20 && (it[2] far it[1]) >= 20 && apart((it[0] - it[1]).dir, (it[2] - it[1]).dir) > 3 }
    if (strokes.all(::small)) return if (strokes.size == 3) fine(strokes.map(::centroid)) else null
    val seen = readEach(strokes.filterNot(::small)); seen.filterIsInstance<Drawn.Poly>().firstOrNull { !it.closed && it.ps.size == 3 }?.let { return fine(it.ps) }
    val lines = seen.filterIsInstance<Drawn.Line>(); if (lines.size != 2) return null; val (a, b) = lines
    // Two lines whose nearest ends lie close together.
    val (v, tips) = listOf(a.a to a.b, a.b to a.a).flatMap { (x, y) -> listOf(b.a to b.b, b.b to b.a).map { (p, q) -> (x to p) to (y to q) } }.minBy { (m, _) -> m.first far m.second }
    return if ((v.first far v.second) <= 0.25 * minOf(a.len, b.len)) fine(listOf(tips.first, P((v.first.x + v.second.x) / 2, (v.first.y + v.second.y) / 2), tips.second)) else null }
private fun List<P>.arms() = ((this[0] far this[1]) + (this[2] far this[1])) / 2
private fun List<P>.dirs() = (this[0] - this[1]).dir to (this[2] - this[1]).dir

@Composable
private fun DrawOne(stage: Stage) { val sounds = LocalSounds.current; val dens = LocalDensity.current; val one = rememberSketch(); val two = rememberSketch(); var step by remember { mutableIntStateOf(0) }; var first by remember { mutableStateOf<List<P>?>(null) }; var second by remember { mutableStateOf<List<P>?>(null) }; var meant by remember { mutableStateOf<Boolean?>(null) }; var odd by remember { mutableStateOf(false) }
    val t1 = first?.let { val (a, b) = it.dirs(); apart(a, b) }; val t2 = second?.let { val (a, b) = it.dirs(); val s = apart(a, b); if (meant == true) 360 - s else s }
    fun heard(n: Int) { val s = if (n == 1) one else two; val c = cornerIn(s.strokes); if (n == 1) first = c else second = c; odd = c == null && s.strokes.size >= 3 }
    fun next() { if (step == 0) { val p = Sketched(false, t1!!); stage.tell(p, p.given, look = Look.of(first!!, closed = false)); step = 1; odd = false; stage.asked() } else if (step == 1) step = 2 else if (step == 2) { val p = Sketched(true, t2!!, first!!.arms() / second!!.arms()); stage.tell(p, p.given, look = Look.of(second!!, closed = false)); step = 3; if (t1!! < 90 && p.given == p.answer) sounds.good() else sounds.pop() } }
    val ratio = if (first != null && second != null) first!!.arms() / second!!.arms() else 0.0
    Place(when (step) { 0 -> if (odd) "Two straight lines that meet make a corner. Rub out a line and draw again." else "Draw a corner with 'long lines' and a 'small turn'."; 1 -> if (odd) "Two straight lines that meet make a corner. Rub out a line and draw again." else "Below it, draw 'short lines'. The turn must go past a 'straight line'."; 2 -> "Two lines show two turns. Tap the side you 'mean'."
        else -> if (t1!! >= 90) "Your long lines turn a square corner or more. A 'small turn' stops sooner." else if (t2!! <= 180) "This side stops before a 'straight line'. The other side goes past it." else if (ratio < 1.5) "Both turns are good. But the second lines are not much shorter." else "Long lines, small turn. Short lines, 'big turn'." },
        Brush.verticalGradient(listOf(Color(0xFFE9E4DA), Color(0xFFCFC6B5))), lines = 3, more = if (step == 0 && first == null && !odd) "Or tap an end, the corner, the other end." else null, pad = { if (step == 3) Go("Keep this") { stage.done(Keepsake("The size of a corner is its turn, not the length of its lines.", example = "I drew ${nameOf(t1!!)!!.one}, and then ${nameOf(t2!!)!!.one}${if (ratio >= 1.5) " with shorter lines" else ""}.")) } else Go(if (step == 2) "This side" else "Next", if (step == 0) first != null else if (step == 1) second != null else meant != null) { next() } }) { w, h ->
        Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            fun DrawScope.arcs(ps: List<P>, big: Boolean, at: (P) -> Offset) { val v = at(ps[1]); val (a, b) = ps.dirs(); val t = stepFrom(a, b).let { if (big) (if (it > 0) it - 360 else it + 360) else it }; val r = min(30.dp.toPx(), ps.arms().toFloat() * density * 0.6f); wedge(v, r, a, t, Hue.turn.copy(alpha = 0.5f)); turnArc(v, r, a, t, Hue.deep, head = false) }
            val sheet = Modifier.fillMaxWidth().background(Color(0xFFFFFDF6), RoundedCornerShape(18.dp))
            // Once a sheet has been handed in, nothing can be changed on it: the pad gives way to a clean copy.
            fun DrawScope.clean(ps: List<P>) { val q = ps.map { Offset((it.x * density).toFloat(), size.height - (it.y * density).toFloat()) }; for (e in listOf(q[0], q[2])) drawLine(Ella.purple, q[1], e, 4.dp.toPx(), StrokeCap.Round) }
            fun DrawScope.at(p: P) = Offset((p.x * density).toFloat(), size.height - (p.y * density).toFloat())
            fun DrawScope.taps(strokes: List<List<P>>, c: List<P>?) { if (strokes.all { it.size < 4 }) { for (x in strokes) drawCircle(Ella.purple, 6.dp.toPx(), at(x[0])); if (c != null) clean(c) } }
            if (step == 0) SketchPad({ heard(1) }, sheet.weight(1.15f), one, says = "Paper for the first corner", tidy = false, onEmpty = { heard(1) }, under = { first?.let { ps -> arcs(ps, false) { at(it) } } }, over = { taps(one.strokes, first) })
            else Canvas(sheet.weight(1.15f).semantics { contentDescription = "Your first corner" }) { val ps = first!!; arcs(ps, false) { at(it) }; clean(ps) }
            if (step == 1) SketchPad({ heard(2) }, sheet.weight(1f), two, says = "Paper for the second corner", tidy = false, onEmpty = { heard(2) }, over = { taps(two.strokes, second) })
            else if (step >= 2) BoxWithConstraints(sheet.weight(1f)) { val d = dens.density; val hh = constraints.maxHeight
                Canvas(Modifier.fillMaxSize().testTag("second").semantics { contentDescription = "Your second corner" }.finger(onDown = { step == 2 }, onUp = { p, _ -> val ps = second!!; val v = Offset((ps[1].x * d).toFloat(), hh - (ps[1].y * d).toFloat()); val (a, b) = ps.dirs(); val x = dirOf(p - v); meant = apart(a, x) + apart(b, x) > apart(a, b) + 0.5 })) { val ps = second!!; val m = meant; if (m != null) arcs(ps, m) { at(it) }; clean(ps) }
                // The words lie at the end of the sheet where the drawing is not.
                if (step == 2) { val ys = second!!.map { it.y * d }; Bar(Modifier.align(if (ys.average() > hh / 2) Alignment.BottomCenter else Alignment.TopCenter).padding(vertical = 8.dp)) { Slip("Inside", meant == false, size = 15f) { meant = false }; Slip("Outside", meant == true, size = 15f) { meant = true } } } }
            else Canvas(sheet.weight(1f)) {} } } }
