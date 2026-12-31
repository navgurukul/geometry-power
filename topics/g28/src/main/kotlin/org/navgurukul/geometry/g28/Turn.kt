package org.navgurukul.geometry.g28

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Way 2. You stand in a round field with two flags. How far must you turn, to look from one to the other?
// Turn the whole phone, and the field stays still in the room; or turn yourself with a finger.

/** Where you stand: on the rim in a direction from the middle, or in the middle itself. */
private data class Stand(val name: String, val far: Double, val dir: Double)
private enum class S { BET, SWEEP, SEEN }
private const val LEAN = 7.0

/** What the phone's own turning means for the line: nothing for the first 2.5°, and then as far as it has turned from where it was. */
internal class Phone { private var from: Double? = null; private var aim = 0.0; private var awake = false
    fun rest() { from = null; awake = false }
    /** [now]: how far the phone is turned, clockwise. [line]: where the line points. Gives where it should point, or null. */
    fun turned(now: Double, line: Double): Double? { val z = from; if (z == null) { from = now; aim = line; return null }; val d = way(z, now); if (!awake && abs(d) < 2.5) return null; awake = true; return aim + d } }

@Composable
internal fun TurnWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { val th = Make.round(stage.rng, stage.world); if (stage.depth <= 1) Make.two(stage.rng, th, across = false, close = true) else Make.two(stage.rng, th, across = true, close = false) }; AskView(stage, q) { stage.done(Keep.turn(stage.depth)) } }
    else Field(stage) { ask = true } }

@Composable
private fun Field(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val tilt = rememberTilt(awake); val deep = stage.depth >= 2
    // The flags stand 2e apart, about direction 90 of the field, which itself is turned by the look.
    val e = remember { listOf(30.0, 35.0, 40.0).random(stage.rng) }; val south = remember { stage.pose().lean(stage.rng) }; val a = P.polar(1.0, south + e); val b = P.polar(1.0, south - e)
    val stops = remember { val far = Stand("far", 1.0, south + 176); val side = Stand("side", 1.0, south - 110); val close = Stand("close", 1.0, south + e + 30); val home = Stand("home", 0.0, 0.0); val short = Stand("short", 1.0, south + 6); if (deep) listOf(home, far, close, short) else listOf(far, side, close, home) }
    var nth by remember { mutableIntStateOf(0) }; val here = stops[nth]; var mode by remember { mutableStateOf(S.SWEEP) }; var bet by remember { mutableIntStateOf(-1) }; var said by remember { mutableIntStateOf(0) }
    fun place(s: Stand) = P.polar(s.far, s.dir)
    /** What turning is needed there, and which way one looks when facing the middle between the flags. */
    fun need(s: Stand) = seen(a, place(s), b)
    fun face(s: Stand): Double { val p = place(s); return ((a - p).unit + (b - p).unit).dir }
    var pos by remember { mutableStateOf(place(here)) }; var look by remember { mutableDoubleStateOf(face(here)) }; val want = need(here)
    // aim: degrees clockwise from facing the middle between the flags. lo and hi: how much between the flags has been swept.
    var aim by remember { mutableDoubleStateOf(-want / 2 - LEAN) }; var lo by remember { mutableDoubleStateOf(999.0) }; var hi by remember { mutableDoubleStateOf(-999.0) }; var goal by remember { mutableStateOf<Double?>(null) }; var hop by remember { mutableDoubleStateOf(1.0) }; var from by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }
    val swept = max(0.0, hi - lo); val done = mode == S.SEEN

    fun steer(x: Double) { if (mode != S.SWEEP || hop < 1) return; val was = aim; aim = x.coerceIn(-want / 2 - 12, want / 2 + 12); val p = min(was, aim).coerceIn(-want / 2, want / 2); val q = max(was, aim).coerceIn(-want / 2, want / 2); if (q > p || abs(aim) < want / 2) { lo = min(lo, p); hi = max(hi, q) }
        if (hi - lo >= want - 0.01) { mode = S.SEEN; goal = null; sound.good(); buzz() } }
    val t by rememberFrames(!stage.still, awake) { dt -> if (hop < 1) { hop = min(1.0, hop + dt / 0.9); awake.stir() }; goal?.let { g -> val n = aim + (g - aim).coerceIn(-90.0 * dt, 90.0 * dt); steer(n); if (abs(g - n) < 0.05) goal = null; awake.stir() } }
    // The phone itself: how far it has turned since a finger or a button last did the turning. A hand is never quite still, so it must turn a little before it counts.
    val phone = remember { Phone() }; val feels by remember { derivedStateOf { tilt.value?.turn != null } }
    LaunchedEffect(nth, mode) { phone.rest(); held = false; if (mode == S.SWEEP) snapshotFlow { tilt.value?.turn }.collect { x -> if (x == null || held || goal != null || hop < 1) phone.rest() else phone.turned(x, aim)?.let { steer(it); awake.stir() } } }
    fun by(x: Double) { phone.rest(); if (stage.still) steer(aim + x) else { goal = ((goal ?: aim) + x).coerceIn(-want / 2 - 12, want / 2 + 12); awake.stir() } }
    fun go() { if (nth == stops.lastIndex) { onDone(); return }; from = nth; nth++; val s = stops[nth]; pos = place(s); look = face(s); aim = -need(s) / 2 - LEAN; lo = 999.0; hi = -999.0; bet = -1; said = 0; goal = null; hop = if (stage.still) 1.0 else 0.0; mode = S.BET; sound.pop() }

    val number = deep && here.name == "far"; val w = nice(Math.round(want).toDouble()); val c = nice(2 * e)
    val words = when { mode == S.SWEEP && nth == 0 && swept < 1 -> (if (deep) "You stand in the h'middle'. " else "") + if (!feels || stage.moving) "'Drag the field': take your line from A to B." else if (deep) "Take your line from A to B: turn the phone, or 'drag'." else "Turn the phone, or 'drag the field': take your line from A to B."
        mode == S.SWEEP -> if (swept < 1) "Turn, and see." else "Go on, to the other flag."
        mode == S.BET -> when (here.name) { "side" -> "Now you stand s'elsewhere' on the rim. How far must you turn here?"; "close" -> "Now you stand on the rim, s'close to a flag'. How far must you turn?"; "home" -> "And from the h'middle' of the field?"; "short" -> "Now stand on the s'short piece' of rim. How far must you turn?"; else -> "In the middle it took h'$c°'. How far must you turn from the r'rim'?" }
        else -> when (here.name) { "far" -> if (deep) "r'$w°': half of $c°. ${if (abs(said - e) <= 5) "You saw it coming." else "You said $said°."}" else "You turned r'$w°' from flag to flag."; "side" -> "r'$w°' again."; "close" -> "Again r'$w°'! You are nearer now, but you see the gap at a slant."; "short" -> "From here you look at s'the other piece' of rim. r'$w° + ${nice(e)}° = 180°'."; else -> if (deep) "You turned h'$w°' in the middle." else "h'$w°': twice as much as from anywhere on the r'rim'." } }
    Place(words, { Plain(Color(0xFF1D6B4F), Color(0xFF0E3F33)) }, light = true, high = 134, pad = { when (mode) {
        S.SWEEP -> { Reach { Pick("↺ Turn left", says = "Turn left") { by(-15.0) }; Pick("Turn right ↻", says = "Turn right") { by(15.0) } } }
        S.BET -> if (number) { Reach { Pick("−", says = "5 degrees less") { said = if (said == 0) 60 else max(5, said - 5) }; Sum(if (said == 0) "?" else "$said°", 22, Hue.rim); Pick("+", says = "5 degrees more") { said = if (said == 0) 65 else min(180, said + 5) } }; Go("Turn and see", said > 0) { stage.estimated(Sense.ANGLE, said.toDouble(), e); mode = S.SWEEP } }
            else { val last = nice(Math.round(need(stops[nth - 1])).toDouble()); Reach { for ((i, s) in listOf("Less", "$last° again", "More").withIndex()) Pick(s, on = bet == i) { bet = i } }; Go("Turn and see", bet >= 0) { mode = S.SWEEP } }
        else -> { if (nth > 0) Reach { for (i in 0..nth) if (stops[i].far > 0) Sum(deg(Math.round(need(stops[i])).toDouble()), 18, Hue.rim) else Sum(deg(Math.round(need(stops[i])).toDouble()), 18, Hue.home) }; Go(if (nth == stops.lastIndex) "Go on" else when (stops[nth + 1].name) { "home" -> "Walk to the middle"; "far" -> "Walk to the rim"; "short" -> "Walk between the flags"; else -> "Walk along the rim" }) { go() } } } }) {
        val size = constraints.box(); val d = k.d; val u = min((size.height * 0.73f - 44 * d) / 1.95f, size.width * 0.35f)
        /** How high you stand on the glass: low, but never so low that the field runs off below, however you turn. */
        val rises = remember(size) { stops.associateWith { s -> val m = need(s) / 2 + 12; val low = size.height * 0.73f; val c = place(s); val drop = if (s.far == 0.0) 0.0 else listOf(-m, m).maxOf { x -> -sin((90 - face(s) + x + (P.O - c).dir) * Math.PI / 180) }; min(low, size.height - 25 * d - (u * (1 + max(drop, -1.0))).toFloat()) } }
        fun spot(): Offset { val h = easy(hop.toFloat()); val y = rises.getValue(here); return Offset(size.width / 2, if (h >= 1) y else rises.getValue(stops[from]).let { it + (y - it) * h }) }
        Canvas(Modifier.fillMaxSize().testTag("field").wakes(awake).semantics { contentDescription = "Your line has turned ${Math.round(swept)} degrees between the flags" }
            .fingerFor(nth to mode, onDown = { goal = null; phone.rest(); held = mode == S.SWEEP; held }, onMove = { q, by -> val you = spot(); val was = q - by; val r = (q - you).getDistance(); steer(aim + if (r > 40 * d) way(you.dirTo(was), you.dirTo(q)).coerceIn(-20.0, 20.0) else -by.x / d * 0.4) }, onUp = { _, _ -> held = false; phone.rest() })) {
            val you = spot()
            // While walking, you go along the rim (or straight to the middle), and the flags stay ahead.
            val h = easy(hop.toFloat()).toDouble(); val s0 = stops[from]; val at = if (h >= 1) pos else if (s0.far > 0 && here.far > 0) P.polar(1.0, s0.dir + (way(s0.dir, here.dir).let { x -> if (abs(way(s0.dir, south)) + abs(way(south, here.dir)) - abs(x) < 1 && here.name != "short") x - 360 * kotlin.math.sign(x) else x }) * h) else mix(place(s0), pos, h)
            val facing = ((a - at).unit + (b - at).unit).let { if (it.len < 1e-6) P.polar(1.0, look) else it }.dir; val turn = 90 - (facing - aim); val v = V(you, u, turn, at); val c0 = v.at(P.O); grass(k, c0, u, turn)
            val fa = v.at(a); val fb = v.at(b)
            // What has been swept lies as a fan of light between the flags.
            if (swept > 0.2 && h >= 1) { val f = turn + facing - hi; slice(you, 64 * d, f, swept, Hue.goldLight.copy(alpha = 0.34f)); bow(you, 64 * d, f, swept, Hue.goldLight, k.pen(3.4f)) }
            for (f in listOf(fa, fb)) drawLine(Color.White.copy(alpha = 0.38f), you, f, 1.8f * d, StrokeCap.Round, k.dash)
            if (mode != S.BET && h >= 1) { drawLine(Color.Black.copy(alpha = 0.25f), you + Offset(1.5f * d, 0f), Offset(you.x + 1.5f * d, 14 * d), 4 * d, StrokeCap.Round); drawLine(Color(0xFFFFF3C4), you, Offset(you.x, 14 * d), 3.2f * d, StrokeCap.Round); val p = k.path; p.rewind(); p.moveTo(you.x, 4 * d); p.lineTo(you.x - 9 * d, 20 * d); p.lineTo(you.x + 9 * d, 20 * d); p.close(); drawPath(p, Color(0xFFFFF3C4)) }
            for (i in 0 until nth) if (h >= 1 || i != from) { val s = v.at(place(stops[i])); drawCircle(Color(0xFFE8E2CF), 7 * d, s); drawCircle(Hue.goDark, 7 * d, s, style = k.flat(2f)) }
            flag(k, fa, Color(0xFFFF6B4A), "A", t.takeIf { !stage.still } ?: 0f); flag(k, fb, Color(0xFFFFC73D), "B", (t.takeIf { !stage.still } ?: 0f) + 1); person(k, you)
            if (swept >= 3 && h >= 1) tag(k, deg(Math.round(swept).toDouble()), if (here.far == 0.0 && swept < 30) you.toward(turn + facing - hi - 26, 62 * d) else you.toward(turn + facing - hi + swept / 2, room(max(swept, 24.0), if (here.name == "close") 104f else 84f) * d), if (here.far == 0.0) Hue.home else Hue.rim, 21f) } } }

/** Mown grass inside a chalk ring, with the crowd's path round it. */
private fun DrawScope.grass(k: Kit28, c: Offset, r: Float, turn: Double) { drawCircle(Color(0xFF0B352B), r + 22 * k.d, c); drawCircle(Color(0xFF3E9A5B), r + 6 * k.d, c); for (i in 0 until 5) if (i % 2 == 0) drawCircle(Color(0xFF48A966), r * (1 - i * 0.2f), c) else drawCircle(Color(0xFF3E9A5B), r * (1 - i * 0.2f), c)
    drawCircle(Color.White.copy(alpha = 0.92f), r, c, style = k.flat(4f)); for (i in 0 until 26) { val g = i * 360.0 / 26 + turn; drawCircle(if (i % 3 == 0) Color(0xFFE59B73) else if (i % 3 == 1) Color(0xFF8CC7D9) else Color(0xFFE7D27A), 4.2f * k.d, c.toward(g + (i * 7) % 5, r + 15 * k.d)) }; drawCircle(Color.White, 3.6f * k.d, c) }
private fun DrawScope.flag(k: Kit28, at: Offset, color: Color, name: String, t: Float) { val top = at - Offset(0f, 38 * k.d); drawOval(Color.Black.copy(alpha = 0.3f), at - Offset(8 * k.d, 3 * k.d), Size(16 * k.d, 6 * k.d)); drawLine(Color(0xFF33261C), at, top, 4.4f * k.d, StrokeCap.Round); drawLine(Color.White, at, top, 2.6f * k.d, StrokeCap.Round); val s = kotlin.math.sin(t * 2.6f) * 2.5f * k.d; val p = k.path; p.rewind(); p.moveTo(top.x, top.y); p.quadraticTo(top.x + 13 * k.d, top.y + s, top.x + 27 * k.d, top.y + 7 * k.d); p.quadraticTo(top.x + 13 * k.d, top.y + 14 * k.d + s, top.x, top.y + 17 * k.d); p.close(); drawPath(p, color); drawPath(p, Color(0xFF33261C), style = k.pen(1.3f)); drawCircle(Color.White, 4.4f * k.d, at); drawCircle(Color(0xFF33261C), 4.4f * k.d, at, style = k.flat(1.6f)); tag(k, name, at + Offset(0f, 17 * k.d), Hue.ink, 15f) }
/** You, from above: shoulders and hat, always facing up the glass. */
private fun DrawScope.person(k: Kit28, at: Offset) { val d = k.d; drawOval(Color.Black.copy(alpha = 0.28f), at - Offset(20 * d, 7 * d), Size(40 * d, 20 * d)); drawOval(Hue.lath, at - Offset(19 * d, 8 * d), Size(38 * d, 17 * d)); drawOval(Hue.lathDark, at - Offset(19 * d, 8 * d), Size(38 * d, 17 * d), style = k.flat(1.4f)); drawCircle(Color(0xFFE9C46A), 12 * d, at); drawCircle(Color(0xFF9C7420), 12 * d, at, style = k.flat(1.4f)); drawCircle(Color(0xFFF6DD9A), 6.5f * d, at) }
