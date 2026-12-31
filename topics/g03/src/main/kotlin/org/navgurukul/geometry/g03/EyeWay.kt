package org.navgurukul.geometry.g03

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.reads
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberSketch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// "How good is your eye?" Eight corners: five to say, three to draw. A piece of paper corner may be laid down as a yardstick; whoever comes back draws first, without one. Then the eye's own habit shows.

private val BUTTER = Brush.verticalGradient(listOf(Color(0xFFFFF6DA), Color(0xFFFFE2A0)))
private val YARD = Color(0xFF7BB8E8)

internal class EyeRound(val c: Corner, val real: Real?, val draw: Boolean)
/** Narrow and wide ones in turn, because an eye can lean differently on each side of 90°. None is a yardstick itself. [drawFirst]: the three to draw come first. */
internal fun eyeRounds(rng: Random, drawFirst: Boolean = false, real: (Set<Real>) -> Real?): List<EyeRound> { val used = HashSet<Real>(); val seen = HashSet<Int>()
    /** A size that is no yardstick and not close to one that was used; null when this range has none left. */
    fun size(range: IntRange): Int? = range.filter { t -> listOf(30, 45, 60, 90, 135).all { abs(it - t) > 2 } && seen.none { abs(it - t) < 5 } }.randomOrNull(rng)?.also { seen += it }
    val narrow = 20..76; val wide = 104..160
    val say = listOf(narrow to false, wide to false, narrow to false, wide to false, narrow to false); val draws = listOf(wide to true, narrow to true, wide to true)
    return (if (drawFirst) draws + say else say + draws).mapIndexed { at, (range, draw) -> val i = if (draw) -1 else if (drawFirst) at - draws.size else at
        val r = if (!draw && i % 2 == 0) real(used) else if (i == 3) listOf(Real.LAPTOP, Real.KNEE, Real.GATE, Real.STEP).random(rng) else null
        val fit = r?.let { x -> size(maxOf(x.range.first, range.first)..minOf(x.range.last, range.last)) }
        if (r != null && fit != null) { used += r; EyeRound(r.corner(fit, rng.nextInt(-12, 13).toDouble()), r, false) } else EyeRound(Make.corner(rng, size(range)!!, 100, 150), null, draw) } }

@Composable
internal fun EyeWay(stage: Stage) { val rounds = remember { eyeRounds(stage.rng, drawFirst = stage.depth >= 2) { not -> Real.pick(stage, not) } }; var at by remember { mutableIntStateOf(0) }; val seen = remember { mutableStateListOf<Seen>() }
    fun next(s: Seen) { seen += s; at++ }
    key(at) { val r = rounds.getOrNull(at); when { r == null -> Habits(seen.toList()) { h -> stage.done(Keepsake("Carry yardsticks in your eye: a page corner is 90°, half of it 45°, a third of it 30°.", "90° ÷ 2 = 45°, 90° ÷ 3 = 30°", "In eight tries your eye missed by about ${h.miss.roundToInt()}°.")) }
        r.draw -> DrawRound(stage, r, at, ::next); else -> SayRound(stage, r, at, ::next) } } }

/** Lay a yardstick, say a number, and see the true size sweep in over it. From depth 2 there is no yardstick, and the eye has to carry them. */
@Composable
private fun SayRound(stage: Stage, r: EyeRound, i: Int, onNext: (Seen) -> Unit) { val c = r.c; val drawn = remember { if (r.real == null) c.sat(stage.pose(), stage.rng).let { it.copy(a = maxOf(it.a, 84), b = maxOf(it.b, 84)) } else c }; var yard by remember { mutableIntStateOf(0) }; val lay = rememberGlide(0.0, yard); var n by remember { mutableStateOf<Int?>(null) }; var said by remember { mutableStateOf<Int?>(null) }; var ok by remember { mutableStateOf(false) }; val sweep = rememberGlide(0.0)
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(yard) { if (yard > 0) lay.to(1.0, 420) }
    val yards = stage.depth <= 1; val need = yards && i == 0 && yard == 0
    val say = said.let { s -> if (s != null) after(SayIt(drawn), s, ok) else if (need) "First lay a 'yardstick' on it: a page corner, its half or its third." else if (yard > 0 && i == 0) "Now slide along the strip. ${r.real?.ask ?: "How wide is this corner?"}" else (if (!yards && i == 3) "Now the other way round. " else "") + (r.real?.ask ?: if (stage.depth <= 1) "How wide is this corner?" else "How many degrees is this corner?") }
    Page(say, BUTTER, top = { Strip(said ?: n, if (said != null) drawn.t else null, onSay = if (said == null) ({ n = it }) else null) }, pad = {
        Keys { if (said == null && yards) { for (y in listOf(90, 45, 30)) Yard(y, yard == y) { yard = if (yard == y) 0 else y } }
            Go(if (said == null) "This wide" else "Next", said != null || (n ?: 0) > 0 && !need) { if (said == null) { val s = n!!; said = s; yard = 0; val p = SayIt(drawn); ok = stage.estimated(Sense.ANGLE, s.toDouble(), p.truth.toDouble()); stage.answered(p, "$s", ok, look = drawn.look(), stage = 1, turned = p.turned); sweep.to(1.0, 1100) } else onNext(Seen(drawn.t, said!!)) } } }) {
        Scene("${r.real?.thing ?: "A corner"} that is open. Corner ${i + 1} of 8.", fit = (r.real?.fit(drawn) ?: reach(drawn.from, drawn.t.toDouble(), 150.0, 20f)).let { f -> if (yard > 0) f + reach(drawn.from, yard.toDouble(), 84.0) else f }.let { f -> said?.let { f.and(drawn.from + it, 150.0, 24f) } ?: f }.let { it.copy(b = it.b + 16) }) { v, pen ->
            if (r.real != null) real(v, r.real, drawn) else if (said == null) slice(v, drawn.from, drawn.t.toDouble(), 46.0, YARD.copy(alpha = 0.3f))
            if (yard > 0) { val k = lay.v; slice(v.on(v.c + ray(drawn.from - 90) * ((1 - k) * 60 * v.u)), drawn.from, yard.toDouble(), 84.0, YARD.copy(alpha = 0.72f)); bow(v.on(v.c + ray(drawn.from - 90) * ((1 - k) * 60 * v.u)), drawn.from, yard.toDouble(), 84.0, Color(0xFF2C6A9C), 2f); if (k > 0.9) label(pen, "$yard°", v.at(drawn.from + yard / 2.0, 56.0), 13 * v.u, Color(0xFF2C6A9C)) }
            if (said != null) { fan(v, pen, drawn.from, drawn.t * sweep.v, r = 104.0, numbers = false, pleats = if (sweep.v >= 1) 1f else 0f); if (abs(said!! - drawn.t) > 1) guessArm(v, pen, drawn.from + said!!, 138.0, "you: $said°") }
            if (said != null) longer(v, drawn, 116.0); if (r.real == null || said != null) corner(v, drawn) }
        Dots(i) } }

/** Which of the eight this is. */
@Composable private fun BoxScope.Dots(i: Int) = Canvas(Modifier.align(Alignment.BottomCenter).size(120.dp, 10.dp)) { for (k in 0..7) drawCircle(if (k <= i) Hue.gold else Hue.gold.copy(alpha = 0.28f), (if (k == i) 4 else 3).dp.toPx(), Offset(size.width / 2 + (k - 3.5f) * 14.dp.toPx(), 5.dp.toPx())) }
/** A paper corner of 90°, 45° or 30° to lay down. */
@Composable private fun Yard(deg: Int, on: Boolean, onTap: () -> Unit) { val pen = rememberPen(); Press(onTap, Modifier.size(56.dp, 54.dp).semantics { contentDescription = when (deg) { 90 -> "Lay a page corner, 90 degrees"; 45 -> "Lay half a page corner, 45 degrees"; else -> "Lay a third of a page corner, 30 degrees" } }, color = if (on) Color(0xFFD5EAFB) else Color.White, shape = RoundedCornerShape(14.dp), border = if (on) Color(0xFF2C6A9C) else Color(0x331B2944), borderWidth = if (on) 2.dp else 1.dp) {
    Canvas(Modifier.size(52.dp, 50.dp)) { val u = size.width / 52; val v = View(Offset(size.width * 0.22f, size.height * 0.9f), u, size.width, size.height); slice(v, 0.0, deg.toDouble(), 34.0, YARD); arm(v, 0.0, 34.0, Color(0xFF2C6A9C), 1.8f); arm(v, deg.toDouble(), 34.0, Color(0xFF2C6A9C), 1.8f); write(pen, "$deg°", Offset(size.width * 0.72f, size.height * 0.2f), 13 * u, Hue.ink) } } }

/** The angle in a finger drawing of two lines that meet, with its point and its first arm; null when it is something else. */
internal fun drawnCorner(strokes: List<List<P>>): Triple<P, P, P>? { val ps = reads(strokes).firstNotNullOfOrNull { d -> (d as? Drawn.Poly)?.takeIf { !it.closed && it.ps.size == 3 }?.ps } ?: return null; return Triple(ps[0], ps[1], ps[2]) }

/** Hear a size, and draw it with a finger. */
@Composable
private fun DrawRound(stage: Stage, r: EyeRound, i: Int, onNext: (Seen) -> Unit) { val q = remember { DrawIt(r.c.sat(stage.pose(), stage.rng), 1, eye = true) }; val t = r.c.t; val pad = rememberSketch(); var found by remember { mutableStateOf<Triple<P, P, P>?>(null) }; var odd by remember { mutableStateOf(false) }; var sticks by remember { mutableStateOf(false) }; var aim by remember { mutableStateOf<Double?>(null) }; var said by remember { mutableStateOf<Int?>(null) }; var ok by remember { mutableStateOf(false) }; val sweep = rememberGlide(0.0); val sketchPen = rememberPen()
    LaunchedEffect(Unit) { stage.asked() }
    val side = aim?.let { if (stepFrom(q.arm, it) < 0) -1 else 1 } ?: 1
    val now = if (sticks) aim?.let { apart(it, q.arm).roundToInt() } else found?.let { (a, o, b) -> angle(a, o, b).roundToInt() }
    val say = said.let { s -> if (s != null) after(q, s, ok) else if (odd) "Draw just two straight lines that meet in one point." else if (sticks) "Swing the blue arm until the corner is '$t°' wide." else if (now != null) "Is that '$t°'? Rub it out, or keep it." else if (i == 0) "Draw a corner of '$t°' with your finger. No tool, only your eye." else if (stage.depth >= 2) "Now draw a corner of '$t°'." else "Now the other way round: draw a corner of '$t°' with your finger." }
    Page(say, BUTTER, pad = { Keys { if (said == null) { if (sticks) { Step("−1", "Close by 1 degree", now != null && now > 1) { aim = q.arm + side * (now!! - 1) }; Step("+1", "Open by 1 degree", (now ?: 0) < 180) { aim = q.arm + side * ((now ?: 0) + 1) }; Step("+10", "Open by 10 degrees", (now ?: 0) <= 170) { aim = q.arm + side * ((now ?: 0) + 10) } } else Slip("Use two sticks") { sticks = true; odd = false } }
        Go(if (said == null) "Like this" else "Next", said != null || now != null && now >= 3) { if (said == null) { val s = now!!; said = s; ok = stage.estimated(Sense.ANGLE, s.toDouble(), t.toDouble())
            val look = if (sticks) q.c.look() else found!!.let { (a, o, b) -> org.navgurukul.geometry.core.learn.Look.of(listOf(a, o, b), room = 328.0, closed = false) }; stage.answered(q, "$s", ok, look = look, stage = 2, turned = 0.0); sweep.to(1.0, 1000) } else onNext(Seen(t, said!!)) } } }) {
        if (sticks) SwingScene(q, aim, said == null, { aim = it }) { v, pen -> if (said != null) { val way = if (stepFrom(q.arm, aim!!) < 0) -1 else 1; fan(v, pen, q.arm, t * sweep.v, way, r = 104.0, numbers = false, pleats = if (sweep.v >= 1) 1f else 0f); arm(v, q.arm, 150.0) } }
        else SketchPad({ found = drawnCorner(pad.strokes); odd = found == null && it !is Drawn.Line && it !is Drawn.Dot }, Modifier.fillMaxSize(), pad, color = Hue.you, says = "Paper to draw a corner on", enabled = said == null, onEmpty = { found = null; odd = false }, over = { plot ->
            val f = found; if (said != null && f != null) { val (a, o, b) = f; val v = View(plot.at(o), density, size.width, size.height); val from = (a - o).dir; val way = if (stepFrom(from, (b - o).dir) < 0) -1 else 1; fan(v, sketchPen, from, t * sweep.v, way, r = 96.0, numbers = false, pleats = if (sweep.v >= 1) 1f else 0f); arm(v, from, plotLen(a, o), Hue.ink, 4f); label(sketchPen, "$t°", v.keep(v.at(from + way * t / 2.0, 118.0)), 15 * density, Hue.second) } })
        Dots(i) } }
private fun plotLen(a: P, o: P) = (a - o).len

/** All eight on one line of numbers: a dot where the corner was, an arrow to where the eye put it. */
@Composable
private fun Habits(seen: List<Seen>, onKeep: (Habit) -> Unit) { val h = remember { Habit.of(seen) }; val grow = rememberGlide(0.0); LaunchedEffect(Unit) { grow.to(1.0, 1400) }
    Page(h.say, BUTTER, line = "about ${h.miss.roundToInt()}° off on average", pad = { Keys { Go("Keep this") { onKeep(h) } } }) {
        Scene("Your eight tries. " + seen.joinToString(". ") { "It was ${it.truth}, you said ${it.said}" }) { v, pen -> val u = v.u; val left = 34 * u; val wide = v.w - 60 * u
            fun x(n: Double) = left + wide * (n / 180).toFloat()
            val top = 50 * u; val step = ((v.h - top - 34 * u) / 8).coerceAtMost(46 * u); val low = top + step * 8
            // What the signs mean.
            val key = low + 22 * u; drawCircle(Color.White, 8.5f * u, Offset(left + 22 * u, key)); drawCircle(Hue.slatDeep, 6.5f * u, Offset(left + 22 * u, key)); write(pen, "the corner", Offset(left + 72 * u, key), 14 * u, Hue.ink)
            val from = Offset(left + 142 * u, key); val tip = Offset(left + 176 * u, key); drawLine(Hue.you, from, tip, 4 * u, StrokeCap.Round); for (e in listOf(-1, 1)) drawLine(Hue.you, tip, tip + Offset(-7f, e * 6f) * u, 3.4f * u, StrokeCap.Round); write(pen, "where you put it", Offset(left + 236 * u, key), 14 * u, Hue.ink)
            for (k in 0..180 step 45) { drawLine(if (k == 90) Hue.ink else Hue.soft.copy(alpha = 0.4f), Offset(x(k.toDouble()), top - 8 * u), Offset(x(k.toDouble()), low), (if (k == 90) 2f else 1f) * u, pathEffect = if (k == 90) null else dashed(4 * u, 4 * u)); write(pen, "$k°", Offset(x(k.toDouble()), top - 20 * u), 14 * u, Hue.soft) }
            seen.sortedBy { it.truth }.forEachIndexed { i, s -> val y = top + step * (i + 0.5f); val a = x(s.truth.toDouble()); val b = a + (x(s.said.toDouble()) - a) * grow.f; drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(left - 8 * u, y - step * 0.4f), Size(wide + 16 * u, step * 0.8f), CornerRadius(8 * u))
                drawLine(Hue.you, Offset(a, y), Offset(b, y), 4 * u, StrokeCap.Round); if (abs(b - a) > 9 * u) { val d = if (b > a) -1 else 1; for (e in listOf(-1, 1)) drawLine(Hue.you, Offset(b, y), Offset(b + d * 7 * u, y + e * 6 * u), 3.4f * u, StrokeCap.Round) }
                drawCircle(Color.White, 8.5f * u, Offset(a, y)); drawCircle(Hue.slatDeep, 6.5f * u, Offset(a, y)) } } } }
