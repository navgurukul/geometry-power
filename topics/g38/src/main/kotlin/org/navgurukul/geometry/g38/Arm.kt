package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans

// "You never twisted your wrist": a hand moves on a ball round its shoulder. Carry a phone round three square corners of that ball, and it comes back turned.

@Composable internal fun ArmSwing(stage: Stage) = when { stage.depth <= 1 -> Carried(stage); stage.depth == 2 -> Chosen(stage); else -> Enclosed(stage) }

/** Turned about [axis] by [deg]. */
private fun V3.about(axis: V3, deg: Double) = this * cosd(deg) + (axis cross this) * sind(deg) + axis * ((axis dot this) * (1 - cosd(deg)))

/** The arm and the way the screen faces, in the friend's own space: x to her right, y up, z to her front. The wrist never twists: each move turns arm and phone together. */
internal class Held(val arm: V3 = V3(0, -1, 0), val face: V3 = V3(0, 0, 1)) {
    fun turned(axis: V3, deg: Double) = Held(arm.about(axis, deg).unit, face.about(axis, deg).unit)
    /** Move 0: up sideways. 1: level towards the front, by [swing]. 2: down. */
    fun move(k: Int, t: Double, swing: Double = 90.0) = when (k) { 0 -> turned(V3(0, 0, 1), 90 * t); 1 -> turned(V3(0, 1, 0), -swing * t); else -> turned((arm cross V3(0, -1, 0)).unit, 90 * t) }
    fun round(swing: Double = 90.0) = move(0, 1.0).move(1, 1.0, swing).move(2, 1.0)
    /** How far the screen has turned from the front towards her own leg, when the arm hangs down: 0 to 360. */
    val turn get() = ((atan2(-face.x, face.z) / RAD) % 360 + 360) % 360 }

/** Where the friend's right hand goes in one trip, and how far it has come. */
private class Trip(val stage: Stage, val swing: () -> Double) { var base by mutableStateOf(Held()); var move by mutableIntStateOf(0); var t by mutableFloatStateOf(0f); var auto by mutableStateOf(false); /** Go on by itself to the end of the trip. */ var all by mutableStateOf(false); var trail by mutableStateOf(listOf(V3(0, -1, 0)))
    val now get() = if (move > 2) base else base.move(move, t.toDouble(), swing()); val over get() = move > 2
    fun to(x: Float): Boolean { if (over) return false; val was = t; t = x.coerceIn(0f, 1f); if (t > was) trail = trail + now.arm; if (t < 0.94f) return false; base = base.move(move, 1.0, swing()); trail = trail + base.arm; move++; t = 0f; if (!all || over) auto = false; if (over) all = false; return true }
    fun again() { move = 0; t = 0f }
    fun fresh() { base = Held(); again(); trail = listOf(V3(0, -1, 0)); auto = false; all = false }
    @Composable fun Runs(onMove: (Int) -> Unit) { val buzz = rememberBuzz(); rememberFrames(auto) { dt -> if (auto) { val k = move; if (to(if (stage.still) 1f else t + dt / 0.95f)) { buzz(); onMove(k) } } } } }

// ---------------------------------------------------------------- the friend

private const val YAW = 20.0; private const val PITCH = 14.0; private val SHOULDER = V3(0.37, 0.0, 0.0)
private class Hall(val c: Offset, val s: Float) { fun deep(v: V3) = v.z * cosd(YAW) - v.x * sind(YAW); fun at(v: V3) = Offset(c.x + ((-v.x * cosd(YAW) - v.z * sind(YAW)) * s).toFloat(), c.y - ((v.y * cosd(PITCH) - deep(v) * sind(PITCH)) * s).toFloat()); fun sees(n: V3) = deep(n) * cosd(PITCH) + n.y * sind(PITCH) }
private fun hall(size: Size) = min(size.width / 2.5f, size.height / 3.36f).let { Hall(Offset(size.width * 0.5f + it * 0.47f, size.height * 0.5f - it * 0.61f), it) }
private val SHIRT = Color(0xFFF2A541); private val SLEEVE = Color(0xFFD9872A); private val SKIN = Color(0xFF9A5B3C); private val LEGS = Color(0xFF3A4AA0); private val HAIR = Color(0xFF2A1C1A)

/** The friend in the hall. [ball]: her hand's ball is shown, with the way it has come. */
private fun DrawScope.friend(h: Held, trail: List<V3>, ball: Float, girl: Boolean, marks: Boolean, swing: Double) { val k = hall(size); val s = k.s; val sh = k.at(SHOULDER); fun p(x: Double, y: Double, z: Double = 0.0) = k.at(V3(x, y, z));
    fun limb(a: Offset, b: Offset, w: Float, c: Color) = drawLine(c, a, b, w * s, StrokeCap.Round)
    val foot = p(0.0, -2.02); drawOval(Color(0x2A1B2358), Offset(foot.x - s * 0.95f, foot.y - s * 0.16f), Size(s * 1.9f, s * 0.4f)); for (e in listOf(1.3f, 1.9f)) drawOval(Color.White.copy(alpha = 0.3f), Offset(foot.x - s * e, foot.y - s * e * 0.2f), Size(s * 2 * e, s * 0.44f * e), style = Stroke(2.dp.toPx()))
    for (x in listOf(0.17, -0.17)) { limb(p(x, -0.95), p(x * 1.15, -1.92), 0.25f, LEGS); limb(p(x * 1.15, -1.98), p(x * 1.25, -2.0, 0.16), 0.17f, INK) }
    if (girl) { val b = p(0.0, 0.42, -0.12); drawOval(HAIR, Offset(b.x - s * 0.29f, b.y - s * 0.3f), Size(s * 0.58f, s * 0.78f)) }
    val body = Pens.path().apply { val a = p(0.36, 0.06); val b = p(-0.36, 0.06); val c = p(-0.29, -1.02); val d = p(0.29, -1.02); moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close() }; drawPath(body, SHIRT); drawPath(body, SHIRT, style = Stroke(0.16f * s, join = StrokeJoin.Round))
    limb(p(-0.38, -0.02), p(-0.47, -0.5), 0.17f, SLEEVE); limb(p(-0.47, -0.5), p(-0.49, -0.95), 0.12f, SKIN)
    limb(p(0.0, 0.1), p(0.0, 0.22), 0.16f, SKIN); val hd = p(0.0, 0.43, 0.02); drawCircle(SKIN, 0.235f * s, hd); drawArc(HAIR, 178f, 184f, true, hd - Offset(0.25f * s, 0.27f * s), Size(0.5f * s, 0.44f * s)); val f = Offset(-0.05f * s, 0.03f * s); for (e in listOf(-0.085f, 0.075f)) drawCircle(INK, 0.021f * s, hd + f + Offset(e * s, 0f)); drawArc(INK, 20f, 140f, false, hd + f + Offset(-0.07f * s, 0.0f), Size(0.13f * s, 0.11f * s), style = Stroke(0.018f * s, cap = StrokeCap.Round))
    if (ball > 0) { val a = ball; drawCircle(Color.White.copy(alpha = 0.30f * a), s, sh); drawCircle(Color(0xFF3646B8).copy(alpha = 0.6f * a), s, sh, style = Stroke(1.5.dp.toPx())); val eq = Pens.path(); val back = Pens.path(); for (i in 0..72) { val v = V3(cosd(i * 5.0), 0.0, sind(i * 5.0)); val o = k.at(SHOULDER + v); val path = if (k.sees(v) >= 0) eq else back; val was = if (i == 0) null else V3(cosd(i * 5.0 - 5), 0.0, sind(i * 5.0 - 5)); if (was == null || (k.sees(was) >= 0) != (k.sees(v) >= 0)) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; drawPath(eq, Color(0xFF3646B8).copy(alpha = 0.5f * a), style = Stroke(1.2.dp.toPx())); drawPath(back, Color(0xFF3646B8).copy(alpha = 0.2f * a), style = Stroke(1.dp.toPx())) }
    if (trail.size > 1) { val way = Pens.path(); trail.forEachIndexed { i, v -> val o = k.at(SHOULDER + v); if (i == 0) way.moveTo(o.x, o.y) else way.lineTo(o.x, o.y) }; drawPath(way, Color.White.copy(alpha = 0.9f), style = Stroke(6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(way, PAINT, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    if (marks) { val low = V3(0, -1, 0); val side = V3(1, 0, 0); val front = Held().move(0, 1.0).move(1, 1.0, swing).arm; for ((v, a, b) in listOf(Triple(low, side, front), Triple(side, low, front), Triple(front, side, low))) { val u = Ball.ahead(v, a) ?: continue; val w = Ball.ahead(v, b) ?: continue; val g = atan2((u cross w).len, u dot w) / RAD; val m = Pens.path(); val q = 17.0; if (g in 89.0..91.0) for ((i, e) in listOf(Ball.on(v, u, q), Ball.on(v, (u + w).unit, q * 1.4), Ball.on(v, w, q)).withIndex()) { val o = k.at(SHOULDER + e); if (i == 0) m.moveTo(o.x, o.y) else m.lineTo(o.x, o.y) } else { val n = (w - u * (u dot w)).unit; for (i in 0..8) { val o = k.at(SHOULDER + Ball.on(v, u * cosd(g * i / 8) + n * sind(g * i / 8), q + 5)); if (i == 0) m.moveTo(o.x, o.y) else m.lineTo(o.x, o.y) } }; drawPath(m, INK, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
    val hand = k.at(SHOULDER + h.arm); limb(sh, k.at(SHOULDER + h.arm * 0.5), 0.18f, SLEEVE); limb(k.at(SHOULDER + h.arm * 0.5), k.at(SHOULDER + h.arm * 0.93), 0.125f, SKIN)
    // The phone lies in the palm along the arm; its face is what may turn.
    val mid = SHOULDER + h.arm * 1.08 + h.face * 0.07; val u = h.arm * 0.235; val w = (h.arm cross h.face) * 0.125; val face = k.sees(h.face); val lift = h.face * 0.035; fun quad(a: V3, x: Double, path: Path = Pens.path()) = path.apply { for ((i, q) in listOf(1 to 1, 1 to -1, -1 to -1, -1 to 1).withIndex()) { val o = k.at(a + u * (q.first * x) + w * (q.second * x)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    drawCircle(SKIN, 0.09f * s, hand); drawPath(quad(mid, 1.0), INK, style = Stroke(0.05f * s, join = StrokeJoin.Round)); drawPath(quad(mid - lift, 1.0), INK); drawPath(quad(mid + lift, 1.0), INK)
    if (face > 0) { drawPath(quad(mid + lift, 0.84), Color(0xFF3FE0C5)); val star = Pens.path(); val o = mid + lift; for (i in 0..36) { val q = k.at(o + u * (0.42 * cosd(i * 10.0)) + w * (0.79 * sind(i * 10.0) * 0.9)); if (i == 0) star.moveTo(q.x, q.y) else star.lineTo(q.x, q.y) }; star.close(); drawPath(star, GOLD); for (e in listOf(-0.32, 0.32)) drawCircle(INK, 0.018f * s, k.at(o + u * -0.12 + w * e)); drawLine(INK, k.at(o + u * 0.18 + w * -0.3), k.at(o + u * 0.18 + w * 0.3), 0.022f * s, StrokeCap.Round) }
    else { drawPath(quad(mid - lift, 0.86), Color(0xFF4A528C)); drawCircle(Color(0xFF9AA4DA), 0.03f * s, k.at(mid - lift + u * -0.62 + w * 0.4)) } }

@Composable private fun BoxWithConstraintsScope.Friend(tr: Trip, girl: Boolean, ball: Float, live: Boolean, marks: Boolean = false, /** The whole way is shown beforehand, with a number at the end of each move. */ plan: Boolean = false, onMoved: (Int) -> Unit) { val set = rememberGeo(); val buzz = rememberBuzz(); val sw = tr.swing(); val dash = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 14f)) }; val space = remember(constraints) { hall(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
    /** A finger moves the hand along its way, or straight towards the end of it, or as the whole way runs: all are right, since on the screen a way may bend back a little. */
    fun hand(t: Float) = space.at(SHOULDER + tr.base.move(tr.move, t.toDouble(), sw).arm);
        val long = remember(space, tr.move, sw) { (1..20).sumOf { (hand(it / 20f) - hand((it - 1) / 20f)).getDistance().toDouble() }.toFloat().coerceAtLeast(1f) }
    Canvas(Modifier.fillMaxSize().testTag("arm").semantics { contentDescription = "A friend with a phone in the right hand. " + if (tr.over) "The arm hangs down again." else listOf("The arm hangs down.", "The arm is out to the side.", "The arm points to the front.")[tr.move] }.fingerFor(tr.move, { live && !tr.over }, { _, by -> if (live && !tr.over) { val t = tr.t; val h = hand(t); val on = hand((t + 0.04f).coerceAtMost(1f)) - hand((t - 0.04f).coerceAtLeast(0f)); val left = hand(1f) - h; fun along(u: Offset) = u.getDistance().let { if (it < 1f) 0f else (by.x * u.x + by.y * u.y) / it };
        val a = along(on) / long; val b = along(left) / left.getDistance().coerceAtLeast(space.s * 0.06f) * (1 - t); val c = along(hand(1f) - hand(0f)) / long; val go = maxOf(a, b, c); val best = t + if (go > 0) go else a; val m = tr.move; if (tr.to(best)) { buzz(); onMoved(m) } } })) {
        if (live && !tr.over) { val k = hall(size); val way = Pens.path(); for (i in 0..20) { val t = tr.t + (1 - tr.t) * i / 20f; val o = k.at(SHOULDER + tr.base.move(tr.move, t.toDouble(), sw).arm); if (i == 0) way.moveTo(o.x, o.y) else way.lineTo(o.x, o.y) }; drawPath(way, Color(0xFF9A2A6B), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash)); val e = k.at(SHOULDER + tr.base.move(tr.move, 1.0, sw).arm); drawCircle(Color(0xFF9A2A6B), 11.dp.toPx(), e, style = Stroke(3.dp.toPx())) }
        if (plan) route(sw, dash, null); friend(tr.now, tr.trail, ball, girl, marks, sw); if (plan) route(sw, null, set) } }
/** The three moves as dashed ways, or (with [set]) the numbers at their ends. */
private fun DrawScope.route(swing: Double, dash: PathEffect?, set: GeoSetter?) { val k = hall(size); val c = Color(0xFF9A2A6B); var h = Held(); for (m in 0..2) { val from = h; if (dash != null) { val way = Pens.path(); for (i in 0..20) { val o = k.at(SHOULDER + from.move(m, i / 20.0, swing).arm); if (i == 0) way.moveTo(o.x, o.y) else way.lineTo(o.x, o.y) }; drawPath(way, c, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash)) }
    h = from.move(m, 1.0, swing); if (set != null) { val o = k.at(SHOULDER + h.arm * 1.02) + if (m == 2) Offset(-30.dp.toPx(), 4.dp.toPx()) else Offset.Zero; drawCircle(Color.White, 15.dp.toPx(), o); drawCircle(c, 13.dp.toPx(), o); geo(set, "${m + 1}", o, display(16.sp, Color.White)) } } }

/** The friend from above: her front is towards us. The arrow says where the screen faces; a finger turns it by [step] degrees. */
@Composable private fun Compass(turn: Int?, step: Int, enabled: Boolean, she: String, onTurn: (Int) -> Unit) { val a = LocalAir.current; val set = rememberGeo(); val buzz = rememberBuzz(); fun to(n: Int) { val m = Math.floorMod(n, 360); if (enabled && m != turn) { onTurn(m); buzz() } }; val mid = with(LocalDensity.current) { 66.dp.toPx() }
    fun turning(o: Offset) = to(((atan2((mid - o.y).toDouble(), (o.x - mid).toDouble()) / RAD + 90) / step).roundToInt() * step)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Cap("↺", says = "Turn the arrow anticlockwise", enabled = enabled, size = 20) { to((turn ?: 0) + step) }
        Canvas(Modifier.size(132.dp).testTag("compass").semantics { contentDescription = "The friend from above. " + if (turn == null) "The arrow is not set." else "The arrow points ${facing(turn, she)}."; progressBarRangeInfo = ProgressBarRangeInfo((turn ?: 0).toFloat(), 0f..360f); setProgress { v -> to((v / step).roundToInt() * step); true } }.finger({ o -> turning(o); enabled }, { o, _ -> turning(o) })) { above(a, turn, step, set) }
        Cap("↻", says = "Turn the arrow clockwise", enabled = enabled, size = 20) { to((turn ?: 0) - step) } } }
/** Someone from above, with the front towards us, and an arrow that says where the screen faces. */
private fun DrawScope.above(a: Air, turn: Int?, step: Int, set: GeoSetter) { val c = center; val r = size.minDimension / 2; val s = r / 66; drawCircle(a.cap, r, c); drawCircle(a.ink.copy(alpha = 0.35f), r, c, style = Stroke(1.5f * s))
            for (i in 0 until 360 / step) { val w = i * step * 1.0; val u = Offset(cosd(w).toFloat(), sind(w).toFloat()); drawLine(a.ink.copy(alpha = if (i * step % 90 == 0) 0.8f else 0.35f), c + u * (r - 2 * s), c + u * (r - (if (i * step % 90 == 0) 9 else 6) * s), 2 * s, StrokeCap.Round) }
            val b = c + Offset(20 * s, -10 * s); drawOval(SHIRT, b - Offset(25 * s, 11 * s), Size(50 * s, 22 * s)); drawCircle(HAIR, 11 * s, b); drawCircle(SKIN, 4 * s, b + Offset(0f, 9 * s)); drawCircle(SKIN, 6 * s, c + Offset(-13 * s, -8 * s))
            val t = turn; val w = (270 + (t ?: 0)).toDouble(); val u = Offset(cosd(w).toFloat(), -sind(w).toFloat()); val n = Offset(-u.y, u.x); val o = c + Offset(-13 * s, -8 * s); val col = if (t == null) a.ink.copy(alpha = 0.4f) else a.go; drawLine(INK, o - n * (10 * s), o + n * (10 * s), 5 * s, StrokeCap.Round); val e = o + u * (42 * s); if (t != null) { drawLine(a.cap, o + u * (5 * s), e, 10 * s, StrokeCap.Round); for (g in listOf(-1f, 1f)) drawLine(a.cap, e, e - u * (12 * s) + n * (9 * s * g), 10 * s, StrokeCap.Round) }; drawLine(col, o + u * (5 * s), e, 5 * s, StrokeCap.Round); for (g in listOf(-1f, 1f)) drawLine(col, e, e - u * (12 * s) + n * (9 * s * g), 5 * s, StrokeCap.Round); geo(set, "from above", c + Offset(0f, r * 0.76f), sans(12.sp, a.capInk)) }
/** The same picture beside the friend: how the phone really hangs now. */
@Composable private fun BoxWithConstraintsScope.Hangs(turn: Int, she: String) { val a = LocalAir.current; val set = rememberGeo(); Canvas(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 4.dp).size(108.dp).semantics { contentDescription = "From above, the screen faces ${facing(turn, she)}." }) { above(a, turn, 45, set) } }
internal fun facing(turn: Int, she: String) = when (turn) { 0 -> "to the front"; 90 -> "to $she own leg"; 180 -> "to the back"; 270 -> "away from $she body"; else -> "$turn° round from the front" }

// ---------------------------------------------------------------- depth 1: carry it round, and see

private enum class Swing { BET, HOW, OWN, FELT, DRAG, SEEN, WHY }
@Composable private fun Carried(stage: Stage) { val pal = remember { stage.scene() }; val tr = remember { Trip(stage) { 90.0 } }; var step by remember { mutableStateOf(Swing.BET) }; var bet by remember { mutableStateOf<Int?>(null) }; var felt by remember { mutableStateOf<Int?>(null) }; val sound = LocalSounds.current; var ask by remember { mutableStateOf(false) }; val ball = rememberRun(if (step == Swing.WHY) 1 else null, stage.still, 800)
    if (ask) { Question(stage, remember { Make.of(stage.rng, Make.PEEL, stage.world, stage.level(), Bug.TOTAL) }) { stage.done(Keepsake("Carry a thing round a loop on a ball, never twisting it, and it comes back turned. On a flat floor it never does.", "turn = total − 180°", "Arm up, to the front, down: three square corners, 270°, and the phone had turned 90°.")) }; return }
    tr.Runs { k -> sound.pop(); if (k == 2) step = Swing.SEEN }; val she = if (pal.girl) "her" else "his"
    Place(Airs.hall, when (step) { Swing.BET -> "The arm goes to '1', to '2', then down to '3'. Where does the 'screen' face?"; Swing.HOW -> "You say: ${facing(bet!!, she)}. Now let's see."; Swing.OWN -> "Screen to the front. Arm up 'sideways', level to the 'front', then 'down'."; Swing.FELT -> "Where does your screen face now?"
        Swing.DRAG -> listOf("Lift the arm up 'sideways'.", "Swing it level, to the 'front'.", "And lower it.")[tr.move.coerceAtMost(2)]; Swing.SEEN -> if (bet == 90) "To $she own leg, as you said: turned by '90°', with no twist." else "To $she own leg: turned by '90°', with no twist."; Swing.WHY -> "The hand moves on a 'ball' round the shoulder: three square corners, '270°'." },
        when (step) { Swing.BET -> "The wrist never twists: turn the arrow to say."; Swing.OWN -> "Read first, hold tight, stand clear."; Swing.DRAG -> "Move the hand along the dashes."; Swing.SEEN -> if (felt != null && felt != 90) "Yours too, if the wrist stayed still." else "On a flat table it would come back as it left."; Swing.WHY -> "The 90° over 180° is the turn."; else -> "" }, high = if (step == Swing.BET || step == Swing.FELT) 216 else 86, pad = { when (step) {
            Swing.BET -> { Compass(bet, 45, true, she) { bet = it }; Go("That is my bet", bet != null) { step = Swing.HOW } }; Swing.HOW -> Keys { Cap("With my own arm") { step = Swing.OWN }; Go("Move $she arm") { step = Swing.DRAG } }; Swing.OWN -> Go("I did it") { step = Swing.FELT }; Swing.FELT -> { Compass(felt, 45, true, "your") { felt = it }; Go("There", felt != null) { step = Swing.DRAG } }
            Swing.DRAG -> Cap(listOf("Lift it", "Swing it", "Lower it")[tr.move.coerceAtMost(2)], enabled = !tr.auto) { tr.auto = true }; Swing.SEEN -> Keys { Cap("Once more") { tr.fresh(); step = Swing.DRAG }; Go("How can that be?") { step = Swing.WHY } }; Swing.WHY -> Go("Now you", ball.value >= 1f) { ask = true } } }) {
        Friend(tr, pal.girl, ball.value, step == Swing.DRAG, marks = step == Swing.WHY, plan = step == Swing.BET) { k -> sound.pop(); if (k == 2) step = Swing.SEEN }; if (step == Swing.SEEN) Hangs(tr.now.turn.roundToInt(), she) } }

// ---------------------------------------------------------------- depth 2: turn it by just so much

/** First one trip, where the swing itself is the turn; then two, whose turns add up. */
@Composable private fun Chosen(stage: Stage) { val pal = remember { stage.scene() }; val she = if (pal.girl) "her" else "his"; var swing by remember { mutableIntStateOf(90) }; val tr = remember { Trip(stage) { swing.toDouble() } }; val goals = remember { listOf(45 to 1, 2 * listOf(30, 60, 75, 105).random(stage.rng) to 2) }; var done by remember { mutableIntStateOf(0) }; var trips by remember { mutableIntStateOf(0) }; var back by remember { mutableStateOf(false) }; val sound = LocalSounds.current
    if (done == 2) { Question(stage, remember { Make.of(stage.rng, Make.PEEL, stage.world, stage.level(), Bug.TOTAL) }) { stage.done(Keepsake("How far a carried thing turns is what the corners of its loop have over 180°. The loop's third corner sets it.", "turn = total − 180°", "Swing the level arm 45°: 90° + 90° + 45°, and the phone comes back turned 45°.")) }; return }
    val (goal, many) = goals[done]; val got = tr.now.turn.roundToInt(); val hit = got == goal; val going = tr.auto || tr.move > 0 || trips > 0
    tr.Runs { k -> sound.pop(); if (k == 2) { trips++; if (trips < many) { tr.again(); tr.all = true; tr.auto = true } else { back = true; if (tr.now.turn.roundToInt() == goal) sound.good() else sound.thud() } } }
    Place(Airs.hall, if (back) if (!hit) "It came back turned '$got°', not $goal°." else if (many == 1) "Turned '$goal°'. The swing at the top 'is' the turn." else "Turned '$goal°': two turns of $swing° add up." else if (going) if (many == 1) "Watch the screen." else "Watch the screen: trip '${minOf(trips + 1, 2)}' of 2."
        else if (many == 1) "Bring the phone back turned '45°'. How far must the level arm 'swing'?" else "Now turn it '$goal°' with 'two' equal trips. How far is each swing?", if (back) if (many == 1) "You swung the arm $swing°." else "Two swings of $swing°." else if (going) "" else "Up, swing, down: the wrist never twists.", high = 150, pad = {
        if (!back) { Strip("How far the level arm swings", swing, 0..120, 15, "°", 30, enabled = !going) { swing = it }; Go("Up, swing, down", !going && swing > 0) { tr.all = true; tr.auto = true } }
        else Go(if (!hit) "Try another swing" else if (done == 0) "Another turn" else "Now you") { tr.fresh(); trips = 0; back = false; if (hit) { done++; swing = 90 } } }) {
        Friend(tr, pal.girl, 0.8f, false, marks = back) { }; if (back || !going) Hangs(got, she) } }

// ---------------------------------------------------------------- depth 3: the turn is the share of the ball that the hand went round

@Composable private fun Enclosed(stage: Stage) { val pal = remember { stage.scene() }; var at by remember { mutableIntStateOf(0) }; val swings = remember { listOf(90, 45, 30) }; val swing = swings[at.coerceAtMost(2)]; val tr = remember { Trip(stage) { swings[at.coerceAtMost(2)].toDouble() } }; var bet by remember { mutableStateOf<Int?>(null) }; var seen by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val share = 720 / swing
    if (at == 3) { Question(stage, remember { Make.of(stage.rng, Make.COVER, stage.world, stage.level(), Bug.TOTAL) }) { stage.done(Keepsake("Carry a thing round part of a ball, and it turns by that share of 720°. A loop on flat ground goes round no part of a ball.", "turn = 720° × share", "Round 1/24 of the ball round a shoulder, a phone turned 30°.")) }; return }
    tr.Runs { k -> sound.pop(); if (k == 2) seen = true }; val near = bet != null && kotlin.math.abs(bet!! - swing) <= 5
    Place(Airs.hall, if (!seen) if (tr.auto) "Watch the screen." else if (at == 0) "The hand goes round '1/8' of its ball. How far does the phone 'turn'?" else "Now only '1/$share' of the ball. How far does the phone 'turn'?" else if (at == 0) "'90°': three square corners have 90° over 180°." else "'$swing°'. 1/$share of 720°, and just what the corners have over 180°.", if (!seen) if (tr.auto) "" else "Up, level, down: the wrist never twists." else if (near) "You had it." else "You said $bet°.", high = 146, pad = {
        if (!seen) { Strip("How far the phone turns", bet, 0..180, 15, "°", 30, enabled = !tr.auto) { bet = it }; Go("Move the arm", bet != null && !tr.auto) { tr.all = true; tr.auto = true } } else { Note("90° + 90° + $swing° = ${180 + swing}°"); Go(if (at < 2) "A smaller loop" else "Now you") { at++; seen = false; bet = null; tr.fresh() } } }) {
        Friend(tr, pal.girl, 1f, false, marks = seen) { }; if (!tr.auto && (tr.over || tr.move == 0)) Hangs(tr.now.turn.roundToInt(), if (pal.girl) "her" else "his") } }
