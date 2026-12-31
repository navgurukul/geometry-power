package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlinx.coroutines.flow.drop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** A cup that is tipped into another. It runs out only as far as its tilt lets it, and is filled again while [more] is true. */
internal class Jug(val from: Vessel, val into: Vessel, val most: Int, start: Double = 0.0) { var deg by mutableDoubleStateOf(0.0); var left by mutableDoubleStateOf(from.full); var got by mutableDoubleStateOf(start); var times by mutableIntStateOf(0); var flow by mutableDoubleStateOf(0.0); var held = false; var auto by mutableStateOf(false); private var back by mutableStateOf(false)
    /** How high it stood after each cup. */ val marks = ArrayList<Double>()
    val over get() = times >= most
    /** Nothing more can be done: the last cup is empty and stands again. */
    val rests get() = over && deg == 0.0
    val busy get() = auto || back || flow > 0
    private fun emptied() { left = 0.0; times++; marks += into.level(got); back = true; auto = false }
    fun tip(still: Boolean) { if (over || back) return; if (still) { got = min(into.full, got + left); emptied(); settle() } else auto = true }
    private fun settle() { back = false; deg = 0.0; if (!over) left = from.full }
    fun step(dt: Float) { if (back) { deg = max(0.0, deg - 150 * dt); flow = 0.0; if (deg == 0.0) settle(); return }
        if (over) return; if (auto) deg = min(from.dry + 2, deg + (if (from.keeps(deg) > left * 0.98) 95 else 42) * dt)
        val out = min(max(0.0, left - from.keeps(deg)), from.full * 0.95 * dt); flow = if (dt > 0) out / dt / from.full else 0.0; left -= out; got = min(into.full, got + out); if (left < from.full * 0.002) { got = min(into.full, got + left); emptied() } } }

internal val CONE = Vessel(Sort.CONE, 5, 5); internal val BOWL = Vessel(Sort.BOWL, 5, 5); internal val CAN = Vessel(Sort.CAN, 5, 5); private val TALL = Vessel(Sort.CONE, 5, 15)
internal fun Vessel.word() = when (sort) { Sort.CONE -> "cone"; Sort.BOWL -> "bowl"; else -> "can" }

/** How far the lowest part of a cup is below its lip when it is tipped by [deg]. */
internal fun Vessel.hangs(deg: Double): Double { val t = deg * PI / 180; return when (sort) { Sort.CONE -> max(0.0, h * cos(t) - r * sin(t)); Sort.BOWL -> r * (1 - sin(t.coerceAtMost(PI / 2))); else -> h * cos(t.coerceAtMost(PI / 2)) } }

/** One vessel on a shelf, one on the counter below it. A finger lifts the upper one by its side and it runs into the lower one; turning the phone does the same. With a [line], the finger moves that instead: a guess at where the water will stand. */
@Composable internal fun PourScene(stage: Stage, jug: Jug, step: Any, air: Air, modifier: Modifier = Modifier, line: Double? = null, onLine: ((Double) -> Unit)? = null, active: Boolean = true, liquid: Color = Glass.WATER, sizes: Boolean = false, names: Pair<String, String>? = null, numbers: Boolean = true) = BoxWithConstraints(modifier) { val box = constraints.box(); val unit = px(); val pen = remember { Pen() }; val awake = rememberAwake(); val geo = rememberGeo(); val sounds = LocalSounds.current; val phone = rememberTilt(); val base = remember(jug) { doubleArrayOf(Double.NaN) }; var last by remember(jug) { mutableIntStateOf(0) }
    val f = jug.from; val v = jug.into; val lift = 13.0; val foot = if (f.sort == Sort.CAN) 0.0 else f.h * 0.09; val shelf = v.h + v.r * 0.23 + f.r * 0.16 + 0.9; val restX = -v.r * 0.35 - f.r; val out = max(v.r * 0.18, min(v.r * 0.5, f.h * 0.5 - v.r)); val edgeX = restX + f.r * 0.72
    fun lip(deg: Double) = V3(mix(restX + f.r, out, ease(deg / 30)), 0.0, shelf + foot + f.hangs(deg))
    fun lay(deg: Double): Lay { val l = Lay.tipped(V3.O, deg); return Lay(lip(deg) - l.x * f.r - l.z * f.h, l.x, l.y, l.z) }
    val see = remember(box, jug) { val high = shelf + foot + (0..18).maxOf { f.hangs(it * 5.0) + 2 * f.r * sin(min(it * 5.0, f.dry) * PI / 180) } + 0.4; val tip = lift * PI / 180; val left = restX - f.r - max(0.12 * f.r, 19.0 * unit * (2.2 * f.r + 1.4 * v.r) / box.width); val right = v.r * 1.03 + (if (numbers) 24 * unit * (2.2 * f.r + 1.4 * v.r) / box.width else 0.0); val wide = right - left
        val low = 14 * unit + (if (sizes) 22 * unit else 0f); val k = min(box.width * 0.96f / wide, (box.height - low - (if (sizes) 30 else 6) * unit) / (high * cos(tip) + (v.r + f.r) * sin(tip))); See(Offset(box.width / 2, box.height - low - (v.r * sin(tip) * k).toFloat()), k.toFloat(), 0.0, lift, V3((left + right) / 2, 0.0, 0.0)) }
    val time = rememberFrames(awake = awake) { dt -> if (!active) return@rememberFrames; val now = phone.value?.let { it.turn ?: it.roll }
        if (now != null && !stage.moving && !jug.held && !jug.auto && line == null) { if (base[0].isNaN()) base[0] = now; val want = ((now - base[0]) * 1.7 - 8).coerceIn(0.0, 100.0); if (want > 0 || jug.deg > 0 && !jug.over) { if (abs(want - jug.deg) > 0.5) awake.stir(); jug.deg += (want - jug.deg) * min(1f, dt * 9) } }
        jug.step(dt); if (jug.busy) awake.stir(); if (jug.times != last) { last = jug.times; sounds.note(330.0 + 70 * last) } }
    // A scene that rests hears the phone move all the same.
    LaunchedEffect(phone) { snapshotFlow { phone.value?.let { ((it.turn ?: it.roll) / 3).roundToInt() } }.drop(1).collect { awake.stir() } }
    fun toLine(y: Float) = ((see.at(0.0, 0.0, 0.0).y - y) / (see.k * cos(see.lift * PI / 180))).coerceIn(0.0, v.h).let { (it * 40 / v.h).roundToInt() * v.h / 40 }
    Canvas(Modifier.fillMaxSize().testTag("pour").wakes(awake).semantics { contentDescription = "A ${f.word()}, ${if (jug.left > 0) "full" else "empty"}, beside a ${v.word()}. ${if (jug.times == 0) "Nothing poured yet" else "${jug.times} poured in"}."; if (line != null && onLine != null) { progressBarRangeInfo = ProgressBarRangeInfo(line.toFloat(), 0f..v.h.toFloat(), 39); setProgress { onLine(it.toDouble().coerceIn(0.0, v.h)); true } } }
        .fingerFor(step, { at -> if (onLine != null) { onLine(toLine(at.y)); true } else if (!active || jug.over || jug.auto) false else { jug.held = true; true } }, { at, by -> if (onLine != null) onLine(toLine(at.y)) else { val p = see.at(lip(jug.deg)); val a = at - by - p; val b = at - p; val turn = (atan2(b.y, b.x) - atan2(a.y, a.x)).let { if (it > PI) it - 2 * PI else if (it < -PI) it + 2 * PI else it.toDouble() } * 180 / PI; jug.deg = (jug.deg + turn.coerceIn(-12.0, 12.0)).coerceIn(0.0, 100.0) } }, { _, tapped -> jug.held = false; if (onLine == null && active) { if (tapped) jug.tip(stage.still) } })) {
        val lifts = active && line == null && !jug.over && jug.deg == 0.0; val t = if (lifts || jug.flow > 0.02) time.value else 0f; val top = see.at(0.0, 0.0, 0.0).y - 16 * unit; drawRect(COUNTER_TOP, Offset(0f, top), Size(size.width, size.height - top)); drawLine(Color(0x33FFFFFF), Offset(0f, top), Offset(size.width, top), 2 * unit); tiles(top, unit)
        val full = lay(jug.deg); val ink = air.ink; shadow(see, V3.O, v.r); plank(see, edgeX, f.r * 0.62, shelf, unit); shadow(see, V3(restX, 0.0, shelf), f.r * if (f.sort == Sort.CAN) 0.8 else 0.5)
        if (f.sort != Sort.CAN) stand(see, V3(restX, 0.0, shelf), f, foot, pen)
        if (v.sort != Sort.CAN) stand(see, V3.O, v, 0.0, pen)
        val at = Lay(V3.O); glass(see, at, v, Color.White, ink, pen, back = true); water(see, v, V3.O, 0.0, jug.got, liquid, pen)
        if (jug.flow > 0.02) { val a = see.at(lip(jug.deg)); val h = v.level(jug.got); val e = see.at(min(out + 0.12 * v.r, v.reach(h) * 0.6), 0.0, h); pen.a.rewind(); pen.a.moveTo(a.x, a.y); pen.a.quadraticTo(a.x + (e.x - a.x) * 0.95f, a.y + 3 * unit, e.x, e.y); drawPath(pen.a, liquid, style = Stroke((3 + 6 * jug.flow.toFloat().coerceAtMost(1f)) * unit, cap = StrokeCap.Round)); val w = 9 * unit * (1 + 0.25f * sin(t * 18)); drawOval(Color(0xB3FFFFFF), Offset(e.x - w, e.y - w * 0.3f), Size(2 * w, w * 0.6f), style = Stroke(1.6f * unit)) }
        glass(see, at, v, Color.White, ink, pen, back = false)
        for ((i, z) in jug.marks.withIndex()) { level(see, v, z, ink.copy(alpha = 0.75f), pen, 1.8f); if (numbers) { val r = see.at(v.reach(z), 0.0, z); write(geo, "${i + 1}", r + Offset(12 * unit, 0f), display(18.sp, ink)) } }
        if (line != null) { level(see, v, line, air.hot, pen, 3f, true); val r = see.at(v.reach(line).coerceAtLeast(v.r * 0.2), 0.0, line); ball(r, 10 * unit, Glass.BRASS) }
        glass(see, full, f, Color.White, ink, pen, back = true); water(see, f, full.o, jug.deg, jug.left, liquid, pen); glass(see, full, f, Color.White, ink, pen, back = false)
        if (lifts) { val c = see.at(full.at(-f.r, 0.0, f.h)).let { Offset(max(9 * unit, it.x - 12 * unit), it.y) }; val up = (sin(t * 3) * 3 + 15) * unit; for (s in listOf(-1, 1)) drawLine(air.hot, c + Offset(0f, -up), c + Offset(s * 7 * unit, -up + 8 * unit), 3 * unit, StrokeCap.Round); drawLine(air.hot, c + Offset(0f, -up), c + Offset(0f, -up + 28 * unit), 3 * unit, StrokeCap.Round) }
        if (sizes) { fun size(w: Vessel) = "${tidy(2 * w.r)} wide, ${tidy(w.h)} tall"
            if (jug.deg == 0.0) write(geo, names?.first ?: size(f), Offset(max(66 * unit, see.at(restX, 0.0, 0.0).x), see.at(restX, f.r, shelf + foot + f.h).y - 15 * unit), display(17.sp, ink)); write(geo, names?.second ?: size(v), Offset(see.at(V3.O).x.coerceAtMost(size.width - 72 * unit), size.height - 15 * unit), display(17.sp, ink)) } } }
private val COUNTER_TOP = Color(0xFFFFF4EC)
/** The shelf the upper vessel stands on, let into the wall on the left. */
private fun DrawScope.plank(see: See, to: Double, deep: Double, z: Double, u: Float) { val back = see.at(to, deep, z); val front = see.at(to, -deep, z); val thick = 9 * u; drawRect(Color(0x26471030), Offset(0f, front.y + thick), Size(front.x - 6 * u, 10 * u)); drawRect(Color(0xFFFFF8F0), Offset(0f, back.y), Size(front.x, front.y - back.y)); drawRect(Color(0xFFE2B9A0), Offset(0f, front.y), Size(front.x, thick)); drawLine(Color(0x66FFFFFF), Offset(0f, front.y), Offset(front.x, front.y), 1.5f * u) }
private fun DrawScope.tiles(top: Float, unit: Float) { val c = Color(0x1F8A0F45); var y = top - 56 * unit; var k = 0; while (y > -56 * unit) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1.2f * unit); var x = if (k % 2 == 0) 40 * unit else 0f; while (x < size.width) { drawLine(c, Offset(x, y), Offset(x, y + 56 * unit), 1.2f * unit); x += 80 * unit }; y -= 56 * unit; k++ } }
/** A ring on three legs that holds a cup without a foot. */
private fun DrawScope.stand(see: See, at: V3, v: Vessel, foot: Double, pen: Pen) { val z = v.h * if (v.sort == Sort.CONE) 0.55 else 0.42; val r = v.reach(z); val w = 2.6.dp.toPx(); val c = Color(0xFFB4761C); val lay = Lay(at + V3(0.0, 0.0, foot)); for (a in listOf(200.0, 320.0, 80.0)) { val t = a * PI / 180; drawLine(c, see.at(lay.at(r * cos(t), r * sin(t), z)), see.at(at.x + r * 0.9 * cos(t), at.y + r * 0.9 * sin(t), at.z), w, StrokeCap.Round) }; pen.a.disc(see, lay, z, r); drawPath(pen.a, c, style = Stroke(w)) }
/** Where water stands, or would stand, round the inside of [v]. */
internal fun DrawScope.level(see: See, v: Vessel, z: Double, color: Color, pen: Pen, width: Float, dash: Boolean = false, at: Lay = Lay()) { val r = v.reach(z); if (r < 0.05) return; pen.b.rewind(); pen.b.arc(see, at, z, r, PI, 2 * PI, true); drawPath(pen.b, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round)); if (dash) { pen.b.rewind(); pen.b.arc(see, at, z, r, 0.0, PI, true); drawPath(pen.b, color, style = Stroke(width.dp.toPx() * 0.7f, pathEffect = DASHED)) } }
/** Vessels one below the other, each on its own shelf, and beside each the conefuls it takes. */
@Composable internal fun Shelves(vs: List<Vessel>, counts: List<Int>, air: Air, says: String) = BoxWithConstraints { val pen = remember { Pen() }; val geo = rememberGeo(); val box = constraints.box()
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }) { val u = 1.dp.toPx(); val row = box.height / vs.size; val k = min(box.width * 0.44f / (2 * vs.maxOf { it.r }), (row - 26 * u) / vs.maxOf { it.h + 2 * it.r * sin(13 * PI / 180) }).toFloat(); tiles(size.height, u)
        for ((i, v) in vs.withIndex()) { val see = See(Offset(box.width * 0.29f, row * (i + 1) - 16 * u - (v.r * k * sin(13 * PI / 180)).toFloat()), k, 0.0, 13.0); val y = see.at(0.0, v.r * 0.75, 0.0).y; val f = see.at(0.0, -v.r * 0.75, 0.0).y; drawRect(Color(0xFFFFF8F0), Offset(0f, y), Size(size.width, f - y)); drawRect(Color(0xFFE2B9A0), Offset(0f, f), Size(size.width, 7 * u)); shadow(see, V3.O, v.r * 0.9)
            if (v.sort != Sort.CAN) stand(see, V3.O, v, 0.0, pen); glass(see, Lay(), v, Color.White, air.ink, pen, true); water(see, v, V3.O, 0.0, v.full, Glass.WATER, pen); glass(see, Lay(), v, Color.White, air.ink, pen, false)
            val c = Offset(box.width * 0.60f, see.at(0.0, 0.0, v.h / 2).y); for (q in 0 until counts[i]) coneMark(c + Offset(q * 34 * u, 0f), 15 * u, true, pen, air.ink); write(geo, "${counts[i]}", Offset(box.width * 0.93f, c.y), display(30.sp, air.ink)) } } }

private class Round(val from: Vessel, val into: Vessel, val times: Int, val line: Boolean) { val level get() = into.level(from.full) }
/** What can be seen of a drawn line once the water stands: a new learner's guess may be far off and still be a fair one, but that does not make it close. */
private fun beside(line: Double, r: Round) = when { abs(line - r.level) <= r.into.h * 0.08 -> "Close to your line. "; line < r.level -> "Higher than your line. "; else -> "Lower than your line. " }
private val ROUNDS = mapOf(1 to listOf(Round(CONE, CAN, 3, false), Round(CONE, BOWL, 2, false), Round(BOWL, CAN, 1, true)), 2 to listOf(Round(CONE, CAN, 1, true), Round(TALL, CAN, 1, true), Round(BOWL, CAN, 1, true)))

/** Way 2. A cone, half a ball and a can, just as wide and just as tall: one fills the next, and the counts are 1, 2, 3. */
@Composable internal fun TiltWay(stage: Stage) { val air = Air.COUNTER; val deep = stage.depth >= 2; val rounds = ROUNDS[if (deep) 2 else 1]!!; var n by remember { mutableIntStateOf(0) }; val r = rounds.getOrNull(n); val sensor = rememberTilt(); val senses by remember(sensor) { derivedStateOf { sensor.value != null } }
    if (r == null) { Place("As wide and as tall, they hold '1', '2' and '3'. A cone is a third of its can.", air, pad = { Go("Keep this") { stage.done(Keep.tilt(deep)) } }) { Shelves(listOf(CONE, BOWL, CAN), listOf(1, 2, 3), air, "The cone holds 1, the half ball 2, the can 3.") }; return }
    val jug = remember(n) { Jug(r.from, r.into, r.times) }; var bet by remember(n) { mutableDoubleStateOf(0.0) }; var set by remember(n) { mutableStateOf(false) }; val word = if (r.from.sort == Sort.CONE) "coneful" else "bowlful"; val seen = jug.rests
    val start = r.into.h / 2; var line by remember(n) { mutableDoubleStateOf(start) }; var touched by remember(n) { mutableStateOf(false) }
    val say = if (!set) (if (!r.line) (if (n == 0) "This cone is as wide and as tall as the can. How many conefuls fill the can?" else "Here is 'half a ball', again as wide and as tall. How many conefuls fill it?")
        else if (!deep) "Now one 'bowlful' goes into the can. Pull the line to where it will stand." else when (n) { 0 -> "One coneful goes into the can. Pull the line to where it will stand."; 1 -> "This cone is three times as tall. Where will its water stand?"; else -> "Now 'half a ball', as wide and as tall. Where will its water stand?" })
    else if (!seen) (if (jug.times == 0) (if (senses && !stage.moving) "Lift the ${jug.from.word()} by its side, or tilt the phone." else "Lift the ${jug.from.word()} by its side.") else if (jug.over) "There goes the last drop." else if (jug.times == 1) "One. Tip it again." else "Two. Is there room for more?")
    else if (!r.line) (if (r.times == 3) "Three conefuls, up to the brim." else "Two conefuls, up to the brim.") + if (bet == r.times.toDouble()) " Just what you said." else " You said ${halves(bet)}."
    else beside(line, r) + when { r.from === TALL -> "Up to the brim: a third of 15 is 5."; r.from.sort == Sort.CONE -> "The cone holds a 'third' of its can."; else -> "Half a ball is 'two thirds' of its can: two cones." }
    Place(say, air, high = 134, pad = { if (!set && !r.line) { val pen = remember { Pen() }; Bet(bet, if (bet == 1.0) word else "${word}s", air, { c, q, full -> coneMark(c, q, full, pen, air.ink) }) { bet = it }; Go("Now pour", bet > 0) { stage.estimated(Sense.VOLUME, 1 / bet, 1.0 / r.times); set = true } }
        else if (!set) Reach { Soft("Lower", air) { line = max(0.0, line - r.into.h / 20); touched = true }; Soft("Higher", air) { line = min(r.into.h, line + r.into.h / 20); touched = true }; Go("Now pour", touched) { stage.estimated(Sense.VOLUME, line, r.level); set = true } }
        else if (!seen) Go("Tip it", !jug.busy && !jug.over) { jug.tip(stage.still) }
        else Go(if (n == rounds.lastIndex) "Put them in a row" else "Next") { n++ } }) {
        PourScene(stage, jug, n to set, air, Modifier.fillMaxSize(), line = if (r.line) line else null, onLine = if (r.line && !set) ({ line = it; touched = true }) else null, active = set, sizes = deep, numbers = !r.line) } }
/** One coneful, drawn small. */
internal fun DrawScope.coneMark(c: Offset, r: Float, full: Boolean, pen: Pen, ink: Color, color: Color = Glass.WATER) { val u = 1.dp.toPx(); pen.a.rewind(); pen.a.moveTo(c.x - r, c.y - r * 0.55f); pen.a.lineTo(c.x + r, c.y - r * 0.55f); pen.a.lineTo(c.x, c.y + r * 0.8f); pen.a.close(); if (full) drawPath(pen.a, color); drawPath(pen.a, ink.copy(alpha = if (full) 1f else 0.5f), style = Stroke(1.6f * u)); drawOval(if (full) Color(0xFF8FD0FF) else Color(0x33FFFFFF), Offset(c.x - r, c.y - r * 0.8f), Size(2 * r, r * 0.5f)); drawOval(ink.copy(alpha = if (full) 1f else 0.5f), Offset(c.x - r, c.y - r * 0.8f), Size(2 * r, r * 0.5f), style = Stroke(1.6f * u)) }
