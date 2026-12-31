package org.navgurukul.geometry.g04

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random

private object Air { val panel = Brush.verticalGradient(listOf(Color(0xFFE4F3FB), Color(0xFFBFDCEB))); val sky = Brush.verticalGradient(listOf(Color(0xFF2F8FD0), Color(0xFF8FD0F0), Color(0xFFE4F6FF))); val land = Brush.verticalGradient(listOf(Color(0xFFB7C46A), Color(0xFF7E9A46), Color(0xFF56762F)))
    val frame = Color(0xFF2C4658); val wing = Color(0xFFFFC73B); val wingEdge = Color(0xFF6A4A00); val flag = Color(0xFFD42A6A); val ink = Color(0xFF17303F) }

/** One flight. [bank]: how far the right wing must dip (below 0: the left). [bend]: how far both wings bend up. [over]: ask for the wide corner over the top. */
internal class Flight(val bank: Int, val bend: Int = 0, val over: Boolean = false) { val dip get() = abs(bank) - bend
    /** Where the flag belongs: degrees over the horizon for the other wing, or the wide corner from the horizon over the top. */
    val truth get() = if (over) 180 - abs(bank) else abs(bank) + bend; val right get() = bank > 0 }
/** Someone who comes back starts with the wide corner over the top. Wings that bend come last, right after straight ones, where they are easy to take for straight. */
internal fun flights(depth: Int, rng: Random): List<Flight> { val a = listOf(15, 20, 25).shuffled(rng); return if (depth <= 1) listOf(Flight(a[0]), Flight(-a[1]), Flight(a[2])) else listOf(Flight(listOf(10, 20).random(rng), over = true), Flight(-a[0]), Flight(20, bend = 5)) }

/** The wings are fixed to the glass and the horizon stays level with the room. One wing dips, and you say beforehand what the other one will do. */
@Composable
internal fun WingsWay(stage: Stage) { val fs = remember { flights(stage.depth, stage.rng) }; var i by remember { mutableIntStateOf(0) }; if (i < fs.size) androidx.compose.runtime.key(i) { Fly(stage, fs[i], i == 0) { i++ } } else LaunchedEffect(Unit) { stage.done(keep(crossing(abs(fs.first().bank)))) } }

@Composable
private fun Fly(stage: Stage, f: Flight, first: Boolean, next: () -> Unit) { val awake = rememberAwake(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val tilt = rememberTilt()
    var bank by remember { mutableDoubleStateOf(0.0) }; var goal by remember { mutableDoubleStateOf(0.0) }; var byHand by remember { mutableStateOf(false) }; var flag by remember { mutableIntStateOf(if (f.over) 90 else 0) }; var placed by remember { mutableStateOf(false) }; var phase by remember { mutableIntStateOf(0) }; var hold by remember { mutableDoubleStateOf(0.0) }; var turning by remember { mutableStateOf(false) }
    // Only whether there is a sensor to go by is read here: its value changes many times a second, and belongs to the frame loop.
    val feels by remember { derivedStateOf { tilt.value?.turn != null } }; val sensed = !byHand && !stage.moving && feels
    LaunchedEffect(Unit) { stage.asked() }
    // The frame loop sleeps after a while, and a phone that is turned must wake it as a finger would.
    LaunchedEffect(phase, sensed) { if (phase == 1 && sensed) snapshotFlow { tilt.value?.turn?.let { (it / 2).roundToInt() } }.collect { awake.stir() } }
    val t = rememberFrames(true, awake) { dt -> val turn = tilt.value?.turn; if (phase == 1) { if (!byHand && !stage.moving && turn != null) { val g = turn.coerceIn(-32.0, 32.0); if (abs(g - goal) > 0.4) awake.stir(); goal = g } } else if (phase == 0) goal = 0.0 else goal = f.bank.toDouble()
        if (abs(goal - bank) > 0.02) awake.stir(); bank = if (stage.still) goal else bank + (goal - bank) * (1 - exp(-dt * 9.0)); if (phase == 1) { if (abs(bank - f.bank) < (if (sensed) 1.6 else 0.6) && !turning) { hold += dt; if (hold > 0.35) { phase = 2; sounds.good(); buzz() } } else hold = 0.0 } }
    fun fly() { phase = 1; if (f.bend > 0) stage.answered(Small("half-rope", 0.55, "${f.truth}", mapOf(Bug.BENT to "${f.dip}")), signed(flag), guess = 0.08, stage = 3) else stage.answered(if (f.over) Small("all-four", 0.15, "${f.truth}", mapOf(Bug.NEIGHBOUR to "${180 - f.truth}", Bug.TOTAL to "${180 + f.truth}")) else Small("all-four", 0.05, "${f.truth}", mapOf(Bug.ACROSS to "${180 - f.truth}")), signed(flag), guess = 0.08, look = lookOf(crossing(abs(f.bank)), 0.0, listOf(0)), stage = if (f.over) 2 else 1) }
    fun step(by: Int) { placed = true; flag = if (f.over) (flag + by).coerceIn(5, 175) else (flag + by).coerceIn(-30, 30); sounds.note(300.0 + 5 * flag, 90, 0.15f) }
    val low = if (f.right) "right" else "left"; val high = if (f.right) "left" else "right"; val hit = flag == f.truth
    val say = when { phase == 0 && f.over -> Told("The $low wing will dip ${f.dip}°.", "Open the fan round to where the $high wing will be."); phase == 0 && f.bend > 0 -> Told("These wings bend up ${f.bend}° each, and the $low one will dip ${f.dip}°.", "Set the flag where the $high wing will point."); phase == 0 -> Told("The $low wing will dip ${f.dip}°.", "Set the flag where the $high wing will point.")
        phase == 1 -> Told(if (sensed) "Turn the phone like a wheel, until the $low wing is ${f.dip}° under." else "Turn the wheel until the $low wing is ${f.dip}° under.")
        f.over -> Told((if (hit) "Right on the edge of your fan." else "Your fan was ${deg(flag)}, and it takes ${deg(f.truth)}.") + " One straight wing keeps 180°."); f.bend > 0 -> Told("Bent wings are two half lines, so corners across do not match.", if (hit) null else "Your flag stood at ${deg(abs(flag))}."); else -> Told((if (hit) "Right at your flag. " else "The $high wing is ${f.truth}° up. ") + "One side rises as much as the other dips.") }
    val sum = if (phase < 2) null else if (f.over) sumLine(180, listOf(abs(f.bank)), f.truth) else if (f.bend > 0) "${f.dip}° under, ${f.truth}° over" else "${f.dip}° under = ${f.truth}° over"
    Shore(say.say, Air.panel, Modifier.wakes(awake), light = false, more = say.more, lines = 3, ink = Air.ink, foot = 116.dp, pad = {
        if (sum != null) Sum(sum, false); when (phase) { 0 -> { Bar { val k = if (f.over) 10 else 5; Card(if (f.over) "Close 10°" else "Down 5°") { step(-k) }; Card(if (f.over) "Open 10°" else "Up 5°") { step(k) } }; Go("Now bank", placed, false) { fly() } }
            1 -> Bar { Card("Dip left 5°") { byHand = true; goal = (near5(goal) - 5).coerceIn(-30.0, 30.0) }; Card("Dip right 5°") { byHand = true; goal = (near5(goal) + 5).coerceIn(-30.0, 30.0) } }; else -> Go("Go on", light = false, onClick = next) } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val foot = 84 * d; val u = fitU(W, H - foot - 4 * d, 159f, d); val c = Offset(W / 2, 4 * d + (H - foot) / 2); val yoke = Offset(W / 2, H - 46 * d); val grab = remember { doubleArrayOf(0.0, 0.0, 0.0) }; val other = if (f.right) 180.0 else 0.0
        Canvas(Modifier.fillMaxSize().testTag("glass").semantics { shows(f); contentDescription = "A plane's window. The wings are ${near5(bank).roundToInt()}° from the horizon. The flag is at $flag°." }.finger(
            onDown = { p -> if (phase == 1 && close(p, yoke, 64 * d)) { byHand = true; turning = true; grab[0] = 1.0; grab[1] = p.x.toDouble(); grab[2] = goal; true } else if (phase == 0 && close(p, c, 160 * u) && (f.over || if (f.right) p.x < c.x else p.x > c.x)) { grab[0] = 2.0; true } else { grab[0] = 0.0; false } },
            onMove = { p, _ -> if (grab[0] == 1.0) { val g = (grab[2] + (p.x - grab[1]) / d / 3.2).coerceIn(-30.0, 30.0); if (near5(g) != near5(goal)) buzz(); goal = g } else if (grab[0] == 2.0) { val a = dirOf(p - c); val v = if (f.over) (if (f.right) near5(a) else near5(180 - a).mod(360.0)).let { if (it > 270) 5.0 else it.coerceIn(5.0, 175.0) } else near5(step(other, a) * (if (f.right) -1 else 1)).coerceIn(-30.0, 30.0); if (v.toInt() != flag || !placed) { step(v.toInt() - flag); buzz() } } },
            onUp = { _, _ -> if (grab[0] == 1.0) { goal = near5(goal); turning = false }; grab[0] = 0.0 })) {
            glass(set, c, u, bank, f, if (placed || f.over) flag else 0, phase, t.value, placed); yoke(yoke, d, bank) }
        if (phase == 0) Here { QuietSpot("Flag, ${signed(flag)}°", c + ray(if (f.over) (if (f.right) flag.toDouble() else 180.0 - flag) else if (f.right) 180.0 - flag else flag.toDouble()) * (132 * u), 48.dp) { step(5) } } } }
private fun near5(d: Double) = (d / 5).roundToInt() * 5.0

/** Sky and land turn with the room; the wings, the nose and the frame belong to the glass. */
private fun DrawScope.glass(set: GeoSetter, c: Offset, u: Float, bank: Double, f: Flight, flag: Int, phase: Int, t: Float, placed: Boolean) { val r = 152 * u; val b = bank.toFloat(); val win = scrap; win.rewind(); win.addOval(Rect(c, r))
    clipPath(win) { rotate(-b, c) { drawRect(Air.sky, c - Offset(r, r), Size(2 * r, r)); drawCircle(Color(0x66FFF6C8), 30 * u, c + Offset(74 * u, -104 * u)); drawCircle(Color(0xFFFFF3B8), 17 * u, c + Offset(74 * u, -104 * u)); for ((x, y, k) in CLOUDS) cloud(c + Offset((((x + t * 2.2f * k) + 190f).mod(380f) - 190f) * u, y * u), k * u)
            val hill = scrap.apply { rewind(); moveTo(c.x - r, c.y); quadraticTo(c.x - r * 0.7f, c.y - 17 * u, c.x - r * 0.35f, c.y); moveTo(c.x + r * 0.2f, c.y); quadraticTo(c.x + r * 0.5f, c.y - 24 * u, c.x + r * 0.85f, c.y) }; drawPath(hill, Color(0xFF7FA3B5)); drawRect(Air.land, Offset(c.x - r, c.y), Size(2 * r, r))
            for (k in 1..5) drawLine(Color(0x33FFFFFF), Offset(c.x - r, c.y + k * k * 6 * u), Offset(c.x + r, c.y + k * k * 6 * u), 1.2f * u); for (k in -4..4) drawLine(Color(0x26FFFFFF), Offset(c.x + k * 10 * u, c.y), Offset(c.x + k * 86 * u, c.y + r), 1.2f * u); drawLine(Color.White, c - Offset(r, 0f), c + Offset(r, 0f), 2.4f * u) } }
    // The scale stands still with the horizon, on both sides.
    val scale = 132 * u; val mark = (if (f.right) 180.0 else 0.0) + bank - (if (f.right) 1 else -1) * flag; for (side in listOf(0.0, 180.0)) for (k in -6..6) { val a = side + bank + 5 * k; val e = ray(a); val big = k % 2 == 0; if (f.over || abs(step(a, mark)) > 1) drawLine(Air.ink.copy(alpha = 0.85f), c + e * (scale - (if (big) 9 else 5) * u), c + e * scale, (if (big) 2.2f else 1.4f) * u); if (big && k != 0 && (f.over || abs(step(a, mark)) > 9)) word(set, "${abs(5 * k)}", c + e * (scale - 21 * u), 13f, Air.ink) }
    val other = if (f.right) 180.0 else 0.0; val sign = if (f.right) 1 else -1
    if (f.over) { val from = if (f.right) bank else 180 + bank - flag; val edge = if (f.right) bank + flag else 180 + bank - flag; wedge(c, 104 * u, from, flag.toDouble(), Air.flag.copy(alpha = 0.26f)); arcLine(c, 104 * u, from, flag.toDouble(), Air.flag, 3 * u); drawLine(Air.flag, c, c + ray(edge) * (124 * u), 3.4f * u, StrokeCap.Round); drawCircle(Color.White, 9 * u, c + ray(edge) * (124 * u)); drawCircle(Air.flag, 6.5f * u, c + ray(edge) * (124 * u)); tag(set, deg(flag), c + ray(from + flag / 2.0) * (74 * u), 22f, Color.White, Air.flag) }
    if (phase == 2 && !f.over) { val dip = abs(bank) - f.bend; wedge(c, 104 * u, if (f.right) f.bend.toDouble() else 180.0 + bank, dip, Color(0x66FFC73B)); wedge(c, 104 * u, if (f.right) 180.0 - f.bend else 0.0 + bank, abs(bank) + f.bend, Color(0x66FFC73B)) }
    // The wings.
    for (s in listOf(0.0 + f.bend, 180.0 - f.bend)) { val e = ray(s); drawLine(Air.wingEdge, c + e * (20 * u), c + e * (126 * u), 8 * u, StrokeCap.Round); drawLine(Air.wing, c + e * (20 * u), c + e * (126 * u), 5 * u, StrokeCap.Round) }; drawCircle(Air.wingEdge, 14 * u, c, style = Stroke(8 * u)); drawCircle(Air.wing, 14 * u, c, style = Stroke(5 * u)); drawCircle(Air.wing, 3.4f * u, c)
    if (!f.over) { val a = other + bank - sign * flag; val foot = c + ray(a) * (scale + 2 * u); val out = ray(a); val top = foot + out * (-46 * u); drawLine(Air.flag, foot, top, 2.6f * u, StrokeCap.Round); val n = ray(a + 90) * (-sign * 1.0); drawPath(scrap.apply { rewind(); val q = foot - out * (10 * u); moveTo(q.x, q.y); val x = q + n * (15 * u) - out * (9 * u); lineTo(x.x, x.y); val y = q - out * (18 * u); lineTo(y.x, y.y); close() }, Air.flag); drawCircle(Color.White, 5.5f * u, foot); drawCircle(Air.flag, 3.8f * u, foot); if (placed) tag(set, deg(abs(flag)), c + ray(a) * (scale - 66 * u), 18f, Color.White, Air.flag) }
    drawCircle(Air.frame, r + 3 * u, c, style = Stroke(9 * u)); drawCircle(Color(0x55FFFFFF), r + 5 * u, c, style = Stroke(1.6f * u)); for (k in 0 until 12) drawCircle(Color(0xFF7C94A3), 1.9f * u, c + ray(30.0 * k + 15) * (r + 3 * u)) }
private val CLOUDS = listOf(Triple(-110f, -76f, 1.1f), Triple(20f, -58f, 0.8f), Triple(120f, -36f, 0.65f), Triple(-40f, -118f, 1.3f))
private fun DrawScope.cloud(at: Offset, k: Float) { for ((x, r) in listOf(-15f to 8f, -4f to 12f, 9f to 9f, 18f to 6f)) drawCircle(Color(0xE6FFFFFF), r * k, at + Offset(x * k, -r * k * 0.5f)); drawRoundRect(Color(0xE6FFFFFF), at + Offset(-23 * k, -5 * k), Size(47 * k, 8 * k), CornerRadius(4 * k)) }
/** The wheel turns with the plane. */
private fun DrawScope.yoke(at: Offset, d: Float, bank: Double) { drawRoundRect(Air.frame, at + Offset(-7 * d, 0f), Size(14 * d, 44 * d), CornerRadius(5 * d)); rotate(bank.toFloat(), at) { val p = scrap.apply { rewind(); moveTo(at.x - 50 * d, at.y - 22 * d); lineTo(at.x - 50 * d, at.y + 6 * d); quadraticTo(at.x - 48 * d, at.y + 17 * d, at.x - 34 * d, at.y + 15 * d); lineTo(at.x + 34 * d, at.y + 15 * d); quadraticTo(at.x + 48 * d, at.y + 17 * d, at.x + 50 * d, at.y + 6 * d); lineTo(at.x + 50 * d, at.y - 22 * d) }
    drawPath(p, Color(0xFF14242F), style = Stroke(15 * d, cap = StrokeCap.Round)); drawPath(p, Color(0xFF3C5A6E), style = Stroke(10 * d, cap = StrokeCap.Round)); drawCircle(Air.wing, 6 * d, at + Offset(0f, 14 * d)); for (s in listOf(-50, 50)) drawCircle(Color(0xFFD42A2A), 3.6f * d, at + Offset(s * d, -21 * d)) } }
