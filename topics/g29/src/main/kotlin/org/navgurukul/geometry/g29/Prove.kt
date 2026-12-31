package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor

// Tasks unlike anything practised: a table in the corner of a room, a hoop in a frame of four bars, and a ball on a string told only in words.

internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

/** A round table that touches both walls [d] cm from the corner. */
internal data class Table(val d: Int) { val wide get() = 2 * d; /** From the corner to the table's edge. */ val gap get() = d * (sqrt(2.0) - 1) }

/** The four winds, as directions seen from above: a quarter turn anticlockwise from one to the next. */
internal val WINDS = listOf("east", "north", "west", "south")
/** A ball on a string goes round [way] and is let go in the wind [at] of the hand. */
internal data class Whirl(val at: Int, val way: Int) { /** The wind it flies towards. */ val to get() = Math.floorMod(at + way, 4); private val other get() = Math.floorMod(at + 2, 4)
    /** [aim]: where it flies is told, and where it must be let go is asked; else the other way about. */
    fun answer(aim: Boolean) = WINDS[if (aim) at else to]
    fun bugs(aim: Boolean) = mapOf(Bug.OUT to WINDS[if (aim) to else at], Bug.OTHER to WINDS[if (aim) other else Math.floorMod(to + 2, 4)])
    fun ask(aim: Boolean) = if (aim) "You whirl a ball ${sign(way)}. Where do you let go, so that it flies '${WINDS[to]}'?" else "You whirl a ball ${sign(way)}. Let go in the '${WINDS[at]}', which way does it fly?"
    /** What the wind [g] would mean, as an answer. */
    fun means(aim: Boolean, g: Int): String = when { aim && g == at -> "Yes. In the '${WINDS[at]}' it is going '${WINDS[to]}', q'square' to the r'string'."; aim -> "From the ${WINDS[g]} it flies '${WINDS[Whirl(g, way).to]}'. Only from the '${WINDS[at]}' does it fly '${WINDS[to]}'."
        g == to -> "Yes, '${WINDS[to]}'. It keeps the way it was going, q'square' to the r'string'."; g == at -> "Not 'outwards'! It was going '${WINDS[to]}' just then, q'square' to the r'string'."; g == Math.floorMod(to + 2, 4) -> "That is for the 'other' way round. Going ${sign(way)}, it was heading '${WINDS[to]}'."
        else -> "The string is gone, so nothing pulls it 'back'. It keeps going '${WINDS[to]}'." } }

/** A frame of four bars round a hoop, made from the pieces at its corners A, B, C, D. */
internal data class Frame(val pieces: List<Int>) { val bars = List(4) { pieces[it] + pieces[(it + 1) % 4] }
    /** The hoop's spoke: the half corners of the frame must make 180° together. */
    val r: Double = run { var lo = 0.01; var hi = 200.0; repeat(80) { val m = (lo + hi) / 2; if (pieces.sumOf { kotlin.math.atan(m / it) } < PI) lo = m else hi = m }; lo }
    /** The corners, with the hoop's middle at (0, 0). */
    val ps: List<P> = run { var a = 0.0; List(4) { i -> val h = 90 - kotlin.math.atan(r / pieces[i]) * 180 / PI; a += h; val p = P.polar(sqrt(r * r + pieces[i] * pieces[i]), a); a += h; p } }
    companion object { fun make(rng: Random): Frame { while (true) { val f = Frame(List(4) { 8 + rng.nextInt(13) }); if (f.bars.toSet().size == 4 && f.pieces.toSet().size == 4 && f.bars[0] + f.bars[2] - f.bars[1] !in f.bars.take(3)) return f } } } }

internal enum class Exam { WIDE, WAY, GAP, FRAME, AIM }

@Composable
internal fun Proving(stage: Stage) { val deep = stage.depth >= 3; val exam = remember { (if (deep) listOf(Exam.GAP, Exam.FRAME, Exam.AIM) else listOf(Exam.WIDE, Exam.WAY)).random(stage.rng) }
    when (exam) {
        Exam.WIDE, Exam.GAP -> { val t = remember { Table(listOf(35, 40, 45, 50, 55, 60).random(stage.rng)) }; TableTask(stage, t, deep) { stage.done(Keep.table(t, deep)) } }
        Exam.FRAME -> { val f = remember { Frame.make(stage.rng) }; FrameTask(stage, f) { stage.done(Keep.frame(f)) } }
        Exam.WAY, Exam.AIM -> { val w = remember { Whirl(stage.rng.nextInt(4), if (stage.rng.nextBoolean()) 1 else -1) }; WindTask(stage, w, deep) { stage.done(Keep.wind(w)) } } } }

/** The room as it is drawn: its corner at (0, 0), its walls along the axes, and a table of spoke 1 that touches them at (1, 0) and (0, 1). */
private val ROOM = listOf(P.O, P(1.0, 0.0), P(1.0, 1.0), P(0.0, 1.0))
private const val WALL = 0.17; private const val LONG = 2.16
private val AROUND = List(24) { P(1.0, 1.0) + P.polar(1.0, it * 15.0) } + listOf(P(-WALL, -WALL), P(LONG, -WALL), P(-WALL, LONG))
/** Table tops: cloth, wood and stone. */
private val TOPS = listOf(Triple(Color(0xFFB6713A), Color(0xFFD79B66), Color(0xFFC98750)), Triple(Color(0xFF3E7F78), Color(0xFFA9D8D0), Color(0xFF8CC7BE)), Triple(Color(0xFF8E97A3), Color(0xFFEEF1F4), Color(0xFFD9DFE5)))

@Composable
private fun TableTask(stage: Stage, t: Table, gap: Boolean, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; var note by remember { mutableStateOf<String?>(null) }; val run by rememberRun(given, stage.still, 1900)
    val look = remember { stage.pose() }; val turn = remember { look.lean(stage.rng, ROOM) }; val shrink = 1 - 0.30 * look.small; val drawn = remember { Look.of(ROOM.map { spin(it, P.O, turn) * shrink }, room = 2.6) }; val top = remember { TOPS.random(stage.rng) }
    val truth = if (gap) t.gap else t.wide.toDouble(); val answer = nice(truth); LaunchedEffect(Unit) { stage.asked() }
    fun say(s: String) { if (given != null) return; val n = org.navgurukul.geometry.core.geo.Exact.parse(s)?.toDouble(); if (n == null) { note = "Write it as a number."; return }; if (gap && abs(n - truth) in 0.11..0.6) { note = "Close. Say it to one place after the point."; return }
        val ok = abs(n - truth) < if (gap) 0.11 else 1e-6; given = if (ok) answer else nice(n); note = null; stage.answered(Told(Make.SQUARE, if (gap) 0.7 else 0.5, answer), given!!, ok, look = drawn, stage = if (gap) 4 else 3); if (ok) sound.good() else sound.thud() }
    val g = given; val right = g == answer; val part = given?.toDoubleOrNull(); val words = note ?: if (!gap && part == t.d.toDouble()) "That is one r'spoke', from the middle to a wall. Across it is 'two' of them: $answer cm." else if (gap && part != null && abs(part - t.d * sqrt(2.0)) < 0.11) "That is all the way to the 'middle'. Take one r'spoke' off: $answer cm." else if (g == null) (if (gap) "A round table touches both walls. How many cm long is the 'gap'?" else "A round table touches both walls. How many cm 'wide' is it?") else (if (right) "Yes. " else "It is $answer cm. ") + if (gap) "The r'spokes' and walls make a q'square'. Go across, less one spoke." else "The r'spokes' and walls make a q'square', so each is ${t.d} cm."
    Place(words, { Floor() }, high = 134, lines = 3, pad = { if (g == null) Keys(typed, { typed = it; note = null }, "cm", root = gap) { say(it) } else { Reach { Sum(if (gap) "√(${t.d}² + ${t.d}²) − ${t.d} ≈ $answer" else "2 × ${t.d} = $answer", 18, true) }; Go("Go on", run >= 1f || stage.still) { onDone() } } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(AROUND, size, 14 * d + size.minDimension * (1 - shrink).toFloat() / 2, turn) }
        Canvas(Modifier.fillMaxSize().testTag("room").semantics { contentDescription = "A room from above. A round table touches both walls, each ${t.d} centimetres from the corner" }) { val u = v.u; val c = v.at(P.O); val o = v.at(P(1.0, 1.0)); val p = v.at(P(1.0, 0.0)); val q = v.at(P(0.0, 1.0))
            fun along(a: Double, b: Double) = v.at(P(a, b))
            wall(k, v, 5f * d, Color.Black.copy(alpha = 0.16f)); wall(k, v, 0f, Color(0xFF8A7565)); rod(k, c, along(LONG, 0.0), Color(0xFF5F4E42), 2.6f); rod(k, c, along(0.0, LONG), Color(0xFF5F4E42), 2.6f)
            drawCircle(Color.Black.copy(alpha = 0.18f), u, o + Offset(3 * d, 8 * d)); drawCircle(top.first, u, o); drawCircle(top.second, u - 5 * d, o); for (i in 1..3) drawCircle(top.third, (u - 5 * d) * i / 4, o, style = k.flat(1.8f))
            for (z in listOf(p, q)) { rod(k, c, z, Color.White, 8f); rod(k, c, z, Hue.path, 5f); drawCircle(Color.White, 7.5f * d, z); drawCircle(Hue.path, 5.5f * d, z) }
            // The two lengths stand on the walls, so that nothing lies on a line.
            val at = if (gap) 0.62 else 0.5; tag(k, "${t.d}", along(at, -WALL / 2 - 0.03), Hue.pathDark, 17f); tag(k, "${t.d}", along(-WALL / 2 - 0.03, at), Hue.pathDark, 17f); val ask = typed.ifEmpty { "?" }; val near = 1 - 1 / sqrt(2.0); val beside = along(0.46, 0.20)
            fun across(a: Offset, b: Offset, color: Color, w: Float) { rod(k, a, b, Color.White.copy(alpha = 0.8f), w + 3.4f); rod(k, a, b, color, w) }
            if (g == null) { if (gap) { across(c, along(near, near), Hue.cut, 4.4f); tag(k, ask, beside, Hue.cut, 18f) } else { val a = P(1.0, 1.0) + P.polar(1.0, 112.0); val b = P(1.0, 1.0) - P.polar(1.0, 112.0); across(v.at(a), v.at(b), Hue.cut, 3.4f); arrowHead(k, v.at(a), v.at(b).dirTo(v.at(a)), Hue.cut, 11f, 3.4f); arrowHead(k, v.at(b), v.at(a).dirTo(v.at(b)), Hue.cut, 11f, 3.4f); tag(k, ask, o, Hue.cut, 19f) } }
            else { val z = easy(run * 1.6f); spoke(k, p, mix(p, o, z), 4.6f); spoke(k, q, mix(q, o, z), 4.6f); if (z >= 1f) { for ((m, a, b) in listOf(Triple(p, c, o), Triple(q, c, o), Triple(c, p, q), Triple(o, p, q))) between(k, m, a, b, Hue.square, 22f); val last = part(run, 0.65f, 1f)
                if (gap) { across(o, mix(o, c, last), Hue.ink, 2.6f); if (last >= 1f) { across(c, along(near, near), Hue.cut, 5f); tag(k, answer, beside, Hue.cut, 18f) } }
                else { val b = along(1.0 + last, 1.0); spoke(k, o, b, 4.6f); if (last >= 1f) { tag(k, "${t.d}", along(0.5, 1.0), Hue.ribDark, 17f); tag(k, "${t.d}", along(1.5, 1.0), Hue.ribDark, 17f) } } } } } } }
/** Two walls that meet in the corner, seen from above. */
private fun DrawScope.wall(k: Kit29, v: View, down: Float, color: Color) { val p = k.path; p.rewind(); for ((i, q) in WALLS.withIndex()) { val s = v.at(q) + Offset(down * 0.5f, down); if (i == 0) p.moveTo(s.x, s.y) else p.lineTo(s.x, s.y) }; p.close(); drawPath(p, color) }
private val WALLS = listOf(P(-WALL, -WALL), P(LONG, -WALL), P(LONG, 0.0), P.O, P(0.0, LONG), P(-WALL, LONG))

/** Only words and a compass. The picture comes with the answer. */
@Composable
private fun WindTask(stage: Stage, w: Whirl, aim: Boolean, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; var pick by remember { mutableIntStateOf(-1) }; var given by remember { mutableIntStateOf(-1) }; val run by rememberRun(given.takeIf { it >= 0 }, stage.still, 2800); LaunchedEffect(Unit) { stage.asked() }
    // North is not always at the top of the page.
    val north = remember { (if (aim) 30 + 15 * stage.rng.nextInt(8) else 15 * stage.rng.nextInt(3)) * if (stage.rng.nextBoolean()) 1.0 else -1.0 }; val who = remember { stage.scene(Life.SPORT, Life.GAMES) }; val truth = if (aim) w.at else w.to
    fun choose(g: Int) { if (given < 0) { pick = g; sound.pop() } }
    fun say() { if (given >= 0 || pick < 0) return; given = pick; val ok = pick == truth; stage.answered(Told(Make.FLY, if (aim) 0.55 else 0.45, w.answer(aim), w.bugs(aim)), WINDS[pick], ok, guess = 0.25, stage = if (aim) 4 else 3, turned = abs(north)); if (ok) sound.good() else sound.thud() }
    val g = given; val words = if (g < 0) w.ask(aim) else w.means(aim, g)
    Place(words, { StoryGround(Tale.BALL) }, high = 134, lines = 3, pad = { if (g < 0) Go("Let go", pick >= 0) { say() } else { Reach { Sum("string ⟂ path", 18, true) }; Go("Go on", run >= 1f || stage.still) { onDone() } } }) {
        val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2); val far = min(size.width, size.height) / 2 - 30 * d; val u = far / 2.5f; fun wind(i: Int, r: Float) = c.toward(i * 90.0 + north, r)
        Canvas(Modifier.fillMaxSize().testTag("winds").semantics { contentDescription = "A compass on the sand, seen from above. North points to ${nice(norm(90 + north))} degrees" + if (g >= 0) ". The ball flies ${WINDS[w.to]} from the ${WINDS[w.at]}" else "" }
            .fingerFor(g < 0, onDown = { p -> given < 0 && (p - c).getDistance() > 0.18f * far }, onUp = { p, _ -> choose((0..3).minBy { (wind(it, far) - p).getDistance() }) })) {
            val faint = if (g < 0) 1f else 0.35f; for (i in 0..3) { val on = g < 0 && pick == i; petal(k, c, wind(i, far * 0.74f), i * 90.0 + north, if (on) Hue.cloth else if (i == 1) Hue.pathDark.copy(alpha = faint) else Color(0xFF7C6237).copy(alpha = 0.75f * faint)) }
            if (g < 0) { drawCircle(Color(0xFF7C6237).copy(alpha = 0.5f), far * 0.30f, c, style = k.flat(2f)); person(k, c, 17 * d, who(who.who, who.girl), 90 + north) }
            else { val t = Throw(norm(w.at * 90 + north), w.way); val v = View(c, u); val s = if (run < 0.45f) -3.6 * (1 - run / 0.45f) else 2.1 * (run - 0.45f) / 0.55f
                if (g != truth && run > 0.45f) { val from = if (aim) Throw(norm(g * 90 + north), w.way) else t; val dir = if (aim) from.dir else norm(g * 90 + north); val a = v.at(from.tip); val b = v.at(from.tip + P.polar(1.5 * part(run, 0.45f, 0.8f), dir)); if (aim) rod(k, c, a, Hue.lead.copy(alpha = 0.6f), 2.6f, true); rod(k, a, b, Color.White.copy(alpha = 0.7f), 6f); rod(k, a, b, Hue.lead, 3f, true); if (run > 0.8f) arrowHead(k, b, dir, Hue.lead, 10f, 3f) }
                tale(k, v, Tale.BALL, t, s, who(who.who, who.girl)); if (run >= 1f) corner(k, v.at(t.tip), joint(t), 90.0, Hue.square, 26f) }
            for (i in 0..3) { val on = pick == i; tag(k, NAMES[i], wind(i, far), if (on) Hue.clothDark else Hue.ink, 17f, edge = if (on) Hue.clothDark else null) } }
        if (g < 0) for (i in 0..3) QuietSpot(NAMES[i], wind(i, far), 56.dp) { choose(i) } } }
private val NAMES = WINDS.map { it.replaceFirstChar(Char::uppercase) }
/** One arm of a compass, its point at [tip]. */
private fun DrawScope.petal(k: Kit29, c: Offset, tip: Offset, dir: Double, color: Color) { val p = k.path; p.rewind(); val a = c.toward(dir + 45, 17 * k.d); val b = c.toward(dir - 45, 17 * k.d); p.moveTo(c.x, c.y); p.lineTo(a.x, a.y); p.lineTo(tip.x, tip.y); p.lineTo(b.x, b.y); p.close(); drawPath(p, color) }

@Composable
private fun FrameTask(stage: Stage, f: Frame, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val run by rememberRun(given, stage.still, 1900); val look = remember { stage.pose() }; val turn = remember { look.lean(stage.rng, f.ps) }; val drawn = remember { Look.of(f.ps.map { spin(it, P.O, turn) }) }; LaunchedEffect(Unit) { stage.asked() }
    val answer = "${f.bars[3]}"; fun say(s: String) { val n = s.toDoubleOrNull() ?: return; if (given != null) return; val g = nice(n); given = g; stage.answered(Told(Make.POT, 0.7, answer), g, g == answer, look = drawn, stage = 4); if (g == answer) sound.good() else sound.thud() }
    val (a, b, c, e) = f.bars; val g = given; val words = if (g == null) "A hoop touches all four bars. How many cm long is the 'fourth'?" else (if (g == answer) "Yes. " else "It is $e cm. ") + "Each corner gives 'equal' pieces, so opposite bars make the same sum."
    Place(words, { Floor(true) }, high = 134, lines = 3, pad = { if (g == null) Keys(typed, { typed = it }, "cm") { say(it) } else { Reach { Sum("$a + $c = $b + $e", 19, true) }; Go("Go on", run >= 1f || stage.still) { onDone() } } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(f.ps, size, 44 * d, turn) }; val o = v.at(P.O); val inks = listOf(Hue.path, Hue.rib, Hue.square, Hue.cut); val darks = listOf(Hue.pathDark, Hue.ribDark, Hue.squareDark, Hue.cut)
        Canvas(Modifier.fillMaxSize().testTag("frame").semantics { contentDescription = "A frame of four bars round a hoop. In order the bars are $a, $b, $c and one unknown" }) { val p = k.path; p.rewind(); for ((i, q) in f.ps.withIndex()) { val s = v.at(q); if (i == 0) p.moveTo(s.x, s.y) else p.lineTo(s.x, s.y) }; p.close(); drawPath(p, Color.White.copy(alpha = 0.35f)); drawPath(p, Color(0xFF6B4A2C), style = k.pen(8f)); drawCircle(Color.White, v.px(f.r), o, style = k.flat(8f)); drawCircle(Hue.cloth, v.px(f.r) - 0.5f * d, o, style = k.flat(5f))
            for (i in 0..3) { val x = f.ps[i]; val y = f.ps[(i + 1) % 4]; val m = v.at((x + y) / 2.0); val n = m - o; if (g == null) tag(k, if (i == 3) typed.ifEmpty { "?" } else "${f.bars[i]}", m + n * (22 * d / n.getDistance()), if (i == 3) Hue.clothDark else Hue.ink, 18f) else { for ((s, w, j) in listOf(Triple(x, y, i), Triple(y, x, (i + 1) % 4))) { val z = (w - s).unit; val l = f.pieces[j].toDouble(); if (run * 4.4f > j) { rod(k, v.at(s), v.at(s + z * (l * easy(run * 4.4f - j))), inks[j], 6f); if (run * 4.4f > j + 0.8f) { val q = v.at(s + z * (l / 2)); val h = q - o; tag(k, "${f.pieces[j]}", q + h * (20 * d / h.getDistance()), darks[j], 16f) } } } } } } } }

@Composable internal fun Floor(mat: Boolean = false) = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val d = density; val g = 34 * d; onDrawBehind { drawRect(if (mat) Color(0xFFDCD3E8) else Color(0xFFEBDCC4)); var y = 0f; var i = 0; while (y < size.height) { drawLine(if (mat) Color(0xFFCDC1DE) else Color(0xFFD8C3A2), Offset(0f, y), Offset(size.width, y), 1.6f * d); if (!mat) { var x = (i % 3) * 60 * d; while (x < size.width) { drawLine(Color(0xFFD8C3A2), Offset(x, y), Offset(x, y + g), 1.6f * d); x += 180 * d } }; y += g; i++ } } })
