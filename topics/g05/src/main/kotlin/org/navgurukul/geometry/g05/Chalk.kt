package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val SLATE = Brush.verticalGradient(listOf(Color(0xFF3B4450), Color(0xFF2C333D))); private val CHALK = Color(0xFFF4F1E8); private val YELLOW = Color(0xFFFFE27A); private val BLUE = Color(0xFF9FD8FF); private val ROSE = Color(0xFFFFB3A7)

/** Part of a corner: its middle, where it starts, how far round it goes (with its sign) and which of the route's parts it is. */
internal class Piece(val at: Offset, val from: Double, val by: Double, val part: Int)
/**
 * A path from one parallel line to another that bends once or more. [parts] are the corners it makes with every line parallel to them, from below: 35 and 40 for a path that
 * leaves the lower line at 35°, bends once and meets the upper one at 40°. [d] is the way the lines run. With one bend the upper line may slant [tip] degrees off the lower one.
 */
internal class Route(val parts: List<Int>, val d: Double, size: Size, u: Float, val tip: Int = 0) { val bends = parts.size - 1
    /** The start on the lower line, the bends, and the end on the upper line. */
    val points: List<Offset>
    init { val rise = min(210 * u, size.height * 0.66f) / parts.size; var p = Offset.Zero; val out = arrayListOf(p); for ((i, a) in parts.withIndex()) { p += ray(if (i % 2 == 0) a.toDouble() else 180.0 - a) * (rise / sin(a * RADF)); out += p }
        // Flat legs run far: the whole path is drawn smaller then, and in the middle, so that the corners at its ends stay well inside the picture.
        val laid = out.map { ray(d) * it.x + ray(d + 90) * -it.y }; val x0 = laid.minOf { it.x }; val x1 = laid.maxOf { it.x }; val y0 = laid.minOf { it.y }; val y1 = laid.maxOf { it.y }; val fit = min(1f, min((size.width - 104 * u) / (x1 - x0), (size.height - 70 * u) / (y1 - y0))); val mid = Offset((x0 + x1) / 2, (y0 + y1) / 2)
        points = laid.map { Offset(size.width / 2, size.height / 2) + (it - mid) * fit } }
    /** The corners at the two ends. */
    val ends = listOf(Piece(points.first(), d, parts[0].toDouble(), 0), if (bends % 2 == 1) Piece(points.last(), d + tip, -(parts.last() + tip).toDouble(), bends) else Piece(points.last(), d + 180, parts.last().toDouble(), bends))
    /** What a parallel line through bend [i] (from 1) cuts it into: the part below, then the part above. */
    fun cut(i: Int) = if (i % 2 == 1) listOf(Piece(points[i], d + 180, parts[i - 1].toDouble(), i - 1), Piece(points[i], d + 180, -parts[i].toDouble(), i)) else listOf(Piece(points[i], d, -parts[i - 1].toDouble(), i - 1), Piece(points[i], d, parts[i].toDouble(), i))
    fun whole(i: Int) = parts[i - 1] + parts[i]
}
private enum class Lesson { ASK, GROW, TRACE, SUM, OWN, TYPE, JUDGE, SHOWN }
/** One bend that is shown, one the learner cuts, two in a row, or two lines that nobody promised to be parallel. */
private enum class Path5 { WATCH, ONE, TWO, TEST }
internal class ChalkSeen(val beat: String, val route: Route, val trace: Piece?, val next: Int, val u: Float, val lean: Double?)

/**
 * Way 6: a path bends between two parallel lines. One borrowed line through the bend turns a hard corner into two easy ones.
 * Who comes back to it gets no showing: first a path with two bends, then the question turned round, where the borrowed line has to say whether the two lines are parallel at all.
 */
@Composable
internal fun BorrowedLine(stage: Stage) { val rng = stage.rng; var turn by remember { mutableIntStateOf(0) }; val plan = remember { if (stage.depth >= 4) listOf(Path5.TWO, Path5.TEST) else listOf(Path5.WATCH, Path5.ONE) }; val kind = plan[turn]; val watch = kind == Path5.WATCH; val two = kind == Path5.TWO; val test = kind == Path5.TEST; val lastTurn = plan.lastIndex
    val parts = remember(turn) { if (!two) Make.bend(rng, false, false).let { listOf(it.p, it.q) } else Zigzag.two(rng).corners.let { listOf(it[0], it[1] - it[0], it[3]) } }; val d = remember(turn) { val z = stage.pose(); z.pose(listOf(P(0, 0), P(3, 0)), rng, closed = false).let { (it[1] - it[0]).dir % 180 }.let { if (it > 90) it - 180 else it }.let { if (abs(it) > 32) it.coerceIn(-1.0, 1.0) * (10 + rng.nextInt(18)) else it } + if (rng.nextBoolean()) 180 else 0 }
    val tip = remember(turn) { if (!test || rng.nextInt(10) < 4) 0 else rng.nextInt(4, 9) * if (parts.last() < 30 || rng.nextBoolean()) 1 else -1 }; val top = parts.last() + tip; /** The path may start at the line that lies higher on the board. */ val rising = kotlin.math.cos(d * RADF) > 0
    var beat by remember(turn) { mutableStateOf(if (watch) Lesson.ASK else Lesson.OWN) }; val grow = rememberEase(0.0, stage.still, turn); var traced by remember(turn) { mutableIntStateOf(0) }; var prog by remember(turn) { mutableDoubleStateOf(0.0) }; val auto = rememberEase(0.0, stage.still, turn); var self by remember(turn) { mutableStateOf(false) }
    var drawn by remember(turn) { mutableIntStateOf(0) }; var lean by remember(turn) { mutableStateOf<Double?>(null) }; var typed by remember(turn) { mutableStateOf("") }; var said by remember(turn) { mutableStateOf<Int?>(null) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake) { if (self && beat == Lesson.TRACE) prog = max(prog, auto.at) }; val truth = if (test) parts[1] else if (two) parts[2] else parts[0] + parts[1]; var bet by remember(turn) { mutableStateOf<String?>(null) }
    fun traceDone() { prog = 0.0; self = false; auto.set(0.0); traced++; sounds.note(if (traced % 2 == 1) 440.0 else 554.0); buzz(); if (traced == 4) { beat = Lesson.SUM; sounds.good() } }
    fun lay(a: Double) { if (abs(a) < 1.0) { lean = null; drawn++; buzz(); sounds.thud(); if (drawn == parts.size - 1) { beat = if (test) Lesson.JUDGE else Lesson.TYPE; stage.asked() } } else lean = a }
    val say = when (beat) { Lesson.ASK -> "How wide is this bend, between two 'parallel' lines?" to "No line crosses both, so 'borrow' one."; Lesson.GROW -> "One more parallel line, right through the bend." to null
        Lesson.TRACE -> (if (traced == 0) "Trace the '${parts[0]}°' corner with your finger." else if (traced == 1) "Now trace its twin, at the bend." else if (traced == 2) "Trace the '${parts[1]}°' corner." else "And its twin at the bend.") to if (traced % 2 == 1) "The 'alternate' corner is the same size." else null
        Lesson.SUM -> "The bend is the two corners together." to "One borrowed line did all the work."; Lesson.OWN -> (if (test) "No arrows here: will these two lines 'ever' meet?" else if (!two) "Draw a line through the bend." else if (drawn == 0) "Find the corner marked '?': draw a line through each bend." else "Now through the other bend.") to if (lean != null) "Only a 'parallel' one will do: it is ${neat(abs(lean!!))}° off." else if (test) "Borrow a line, 'parallel' to the ${if (rising) "lower" else "upper"} one." else "It must run the same way as the other two."
        Lesson.TYPE -> (if (!two) "How wide is the whole bend?" else "How wide is the corner marked '?'") to if (!two) null else "Your lines cut each bend in two."
        Lesson.JUDGE -> "Will the ${if (rising) "upper" else "lower"} line 'ever' meet the other two?" to "Your line cuts the bend of ${parts[0] + parts[1]}° in two."
        Lesson.SHOWN -> if (test) "'${parts[1]}°' is left ${if (rising) "above" else "below"} your line, ${if (tip == 0) "and" else "but"} $top° is at the ${if (rising) "top" else "bottom"}: they ${if (tip == 0) "'never' " else ""}meet." to null else if (said == truth) (if (!two) "Yes: ${parts[0]}° on one side of your line, and ${parts[1]}° on the other." else "Yes: corner by corner, from line to line.") to null else "'$said°' is not what the parts make." to if (!two) "Your line cuts it into ${parts[0]}° and ${parts[1]}°." else "Start at the first bend: ${parts[0] + parts[1]}° − ${parts[0]}° = ${parts[1]}°." }
    Vale(say.first, say.second, SLATE, CHALK, YELLOW, foot = if (!test && (beat == Lesson.OWN || beat == Lesson.TYPE)) 170.dp else 114.dp /* the keys have their room before they come, so that the board never shifts under a finger */, pad = { when (beat) {
        Lesson.ASK -> Go("Borrow a line", dark = true) { beat = Lesson.GROW; grow.walk(1.0, 1300) { beat = Lesson.TRACE } }; Lesson.GROW -> Unit; Lesson.TRACE -> Card("Trace it for me", on = !self) { if (stage.still) traceDone() else { self = true; auto.set(prog); auto.walk(1.0, 800) { traceDone() } } }
        Lesson.SUM -> { Sum("${parts[0]}° + ${parts[1]}° = $truth°", dark = true); Go("Now you", dark = true) { turn++ } }
        Lesson.OWN -> Row2 { Card("↺ 5°", on = lean != null, says = "Turn your line 5 degrees left") { lay((((lean!! + 5) / 5).roundToInt() * 5).toDouble()) }; Card(if (lean == null) "Start a line" else "Rub it out") { lean = if (lean == null) listOf(-25.0, -20.0, 20.0, 25.0).random(rng) else null }; Card("5° ↻", on = lean != null, says = "Turn your line 5 degrees right") { lay((((lean!! - 5) / 5).roundToInt() * 5).toDouble()) } }
        Lesson.TYPE -> { Row2 { Slip(typed); Go("Done", size(typed) != null, true) { val v = size(typed)!!; said = v; val q = if (!two) Bend(parts[0], parts[1], false, false) else Bend(parts[1], parts[2], false, true); stage.answered(q, "$v", v == truth, hints = 1, look = Look.of(listOf(P.O, P.polar(3.0, d)), closed = false, others = 2), stage = 3, turned = 0.0); if (v == truth) sounds.good() else sounds.thud(); beat = Lesson.SHOWN } }; Digits(typed) { typed = it } }
        Lesson.JUDGE -> Row2 { for ((x, words) in listOf(EverMeet.NEVER to "They never meet", EverMeet.MEET to "They meet")) Card(words, size = 18f) { bet = x; val q = EverMeet(Place.AL, parts[1], Place.BR, top, 88, 88, d - parts[1]); stage.answered(q, x, guess = 0.5, look = Look.of(listOf(P.O, P.polar(3.0, d)), closed = false, others = 2), stage = 4, turned = 0.0); if (x == q.answer) sounds.good() else sounds.thud(); beat = Lesson.SHOWN } }
        Lesson.SHOWN -> { Sum(if (test) "${parts[0] + parts[1]}° − ${parts[0]}° = ${parts[1]}°" else if (!two) "${parts[0]}° + ${parts[1]}° = $truth°" else "${parts[0] + parts[1]}° − ${parts[0]}° = ${parts[1]}°,  ${parts[1] + parts[2]}° − ${parts[1]}° = $truth°", if (!two) 23f else 17f, true); if (turn < lastTurn) Go("One more", dark = true) { turn++ } else Go("Keep this", dark = true) { stage.done(Keepsake("When no line crosses both parallel lines, add one: a third 'parallel' line through the bend. It cuts the bend into two corners you know.", "∠bend = ∠1 + ∠2", if (!test) "${parts[0]}° + ${parts[1]}° = $truth°" else "${parts[0] + parts[1]}° − ${parts[0]}° = ${parts[1]}°, and $top° at the top: they ${if (tip == 0) "never " else ""}meet.")) } } } }) { w, h -> val den = LocalDensity.current; val u = den.density * min(1f, h.value / 330); val size = with(den) { Size(w.toPx(), h.toPx()) }; val r = remember(turn, size) { Route(parts, d, size, u, tip) }
        val steps = if (watch) listOf(r.ends[0], r.cut(1)[0], r.ends[1], r.cut(1)[1]) else emptyList(); val now = if (beat == Lesson.TRACE) steps.getOrNull(traced) else null; val bendAt = r.points[min(drawn + 1, r.bends)]
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(ChalkSeen(beat.name, r, now, drawn + 1, u, lean)) }.fingerFor(Triple(beat, traced, drawn), { at -> if (beat == Lesson.TRACE) { self = false; true } else beat == Lesson.OWN && (at - bendAt).getDistance() < 150 * u },
            { at, _ -> if (beat == Lesson.TRACE && now != null) { val v = at - now.at; if (v.getDistance() in 14 * u..110 * u) { val x = step(now.from, dirOf(v)) / now.by; if (x > prog && x < prog + 0.45) { prog = x; if (x > 0.93) traceDone() } } } else if (beat == Lesson.OWN && (at - bendAt).getDistance() > 26 * u) { val a = step(d, dirOf(at - bendAt)).let { if (it > 90) it - 180 else if (it < -90) it + 180 else it }; lean = (a * 2).roundToInt() / 2.0 } },
            { _, tapped -> if (beat == Lesson.OWN) lean?.let { if (abs(it) < 4 && !tapped) lay(0.0) else lay(it) } })) {
            val dust = remember(size) { listOf(0.35f to 0.25f, 0.7f to 0.75f).map { (x, y) -> Offset(size.width * x, size.height * y).let { c -> c to Brush.radialGradient(listOf(CHALK.copy(alpha = 0.07f), CHALK.copy(alpha = 0f)), c, size.width * 0.5f) } } }
            Canvas(Modifier.fillMaxSize()) { val lo = r.points.first(); val hi = r.points.last(); for ((c, soft) in dust) drawCircle(soft, size.width * 0.5f, c)
                fun line(c: Offset, deg: Double, col: Color, width: Float, reach: Float = 1f, dash: Boolean = false) { within(c, ray(deg))?.let { (a, b) -> chalk(c + ray(deg) * (a * reach), c + ray(deg) * (b * reach), col, width * u, dash) } }
                val full = beat == Lesson.SUM || beat == Lesson.SHOWN
                r.ends.forEach { e -> val open = two && e.part == 2 && !full; if (now == null || now === e || traced > steps.indexOf(e)) fan(e.at, e.from, e.by, 44 * u, e.part % 2, u, if (open) ROSE else if (e.part % 2 == 0) YELLOW else BLUE) }
                val cuts = if (watch) (if (beat >= Lesson.TRACE) r.cut(1) else emptyList()) else (1..r.bends).filter { full }.flatMap { r.cut(it) }
                for (c in cuts) if (full || steps.indexOf(c).let { i -> i < 0 } && traced > (if (c.part == 0) 1 else 3)) fan(c.at, c.from, c.by, 44 * u, c.part % 2, u, if (c.part % 2 == 0) YELLOW else BLUE)
                if (now != null) { val rr = 44 * u; drawArc(CHALK.copy(alpha = 0.7f), -now.from.toFloat(), -now.by.toFloat(), false, now.at - Offset(rr, rr), Size(2 * rr, 2 * rr), style = Stroke(2.4f * u, pathEffect = dashes(5 * u, 6 * u))); fan(now.at, now.from, now.by * prog, rr, now.part % 2, u, if (now.part % 2 == 0) YELLOW else BLUE); val tip = now.at + ray(now.from + now.by * prog) * rr; drawCircle(CHALK, 7 * u, tip); beckon(tip, u * 0.9f, t.value, CHALK) }
                line(lo, d, CHALK, 5f); line(hi, d + tip, CHALK, 5f); if (full && tip != 0) for (s in 0..1) bare(hi, d + 180 * s, tip.toDouble(), 130 * u, u); for (i in 0 until r.points.size - 1) chalk(r.points[i], r.points[i + 1], Color(0xFFFFFFFF), 4.4f * u)
                for ((k0, c) in listOf(lo, if (test) r.points[1] else hi).withIndex()) { if (test && drawn == 0) continue; /* nothing is promised before a line is borrowed */ val at = perch(c, d, (if (k0 == 0 || !test && r.bends % 2 == 1) -56 else 56) * u, u); val e = ray(d); val n = Offset(e.y, -e.x); for (k in -1..1 step 2) chalk(at + e * (6 * u), at - e * (5 * u) + n * (k * 8 * u), YELLOW, 3.4f * u) }
                if (watch && grow.f > 0) line(r.points[1], d, YELLOW, 3.4f, grow.f, true); if (!watch) for (i in 1..drawn) line(r.points[i], d, YELLOW, 3.4f, 1f, true)
                if (beat == Lesson.OWN) { lean?.let { line(bendAt, d + it, ROSE, 3.6f) }; if (lean == null) beckon(bendAt, u * 1.2f, t.value, YELLOW); drawCircle(YELLOW, 7 * u, bendAt) }
                fun tag(p: Piece, text: String, hot: Boolean = false) = plate(set, text, p.at + ray(p.from + p.by / 2) * seat(p.by, u, 24f, 62f, 100f), 18f, if (hot) ROSE else if (p.part % 2 == 0) Color(0xFFFFF3C4) else Color(0xFFDDF1FF), Color(0x55000000))
                r.ends.forEach { e -> val open = two && e.part == 2 && !full; tag(e, if (open) "?" else "${if (e.part == r.bends) top else parts[e.part]}°", open) }
                for (i in 1..r.bends) if (full || watch && beat == Lesson.TRACE) { for (c in r.cut(i)) if (full || traced > (if (c.part == 0) 1 else 3)) tag(c, "${parts[c.part]}°") } else { val c = r.cut(i); val whole = r.whole(i).toDouble(); val from = if (i % 2 == 1) d + 180 + c[0].by - whole / 2 else d + c[1].by - whole / 2; plate(set, if (watch || kind == Path5.ONE) "?" else "${r.whole(i)}°", r.points[i] + ray(from) * seat(whole, u, 24f, 46f, 90f), 18f, if (watch || kind == Path5.ONE) ROSE else CHALK, Color(0x55000000)) } } } } }

/** A stroke of chalk: a soft wide one with a firm one in it. */
private fun DrawScope.chalk(a: Offset, b: Offset, color: Color, w: Float, dash: Boolean = false) { val e = if (dash) dashes(13 * density, 10 * density) else null; drawLine(color.copy(alpha = 0.22f), a, b, w * 1.7f, StrokeCap.Round, e); drawLine(color.copy(alpha = 0.92f), a, b, w * 0.8f, StrokeCap.Round, e) }
