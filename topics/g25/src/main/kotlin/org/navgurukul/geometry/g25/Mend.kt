package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Eight small scenes. In each one a wrong rule is acted on until the scene itself gives way.

/** The family where a wrong rule shows itself, and what is kept once it has given way. */
internal fun home(bug: String) = when (bug) { Bug.OVAL -> Make.RING; Bug.INSIDE -> Make.ON; Bug.ACROSS -> Make.WIDE; Bug.CHORD -> Make.APART; Bug.ADDS -> Make.GROWS; Bug.TWICE -> Make.BACK; else -> Make.TURN }
/** A question that this wrong rule would answer wrongly. */
internal fun check(bug: String, stage: Stage): Q = List(40) { Make.one(stage.rng, home(bug), stage.world, stage.level()) }.let { all -> all.firstOrNull { bug in it.bugAnswers } ?: all.first() }

@Composable
internal fun Mend(stage: Stage, bug: String) { var ask by remember { mutableStateOf(false) }; val next = { ask = true }
    if (ask) { val q = remember { check(bug, stage) }; AskView(stage, q) { stage.done(Keep.mend(bug)) }; return }
    when (bug) { Bug.OVAL -> BendBench(stage, next); Bug.INSIDE -> OnLine(stage, next); Bug.SPOKE -> HalfTurn(stage, next); Bug.ACROSS -> SlideLine(stage, next); Bug.CHORD -> FarFriend(stage, next); Bug.TWICE -> Ribbon(stage, next); Bug.THREE -> Creep(stage, next); else -> WiderCake(stage, next) } }

// ---------------------------------------------------------------- an oval bench: nowhere to put the fire

@Composable
private fun BendBench(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val night = remember { Night(stage.rng) }; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.rng.nextDouble() * 180 }; val path = remember { Path() }
    var fire by remember { mutableStateOf(spin(P(0.42, 0.12), P.O, turn)) }; var moves by remember { mutableIntStateOf(0) }; var short by remember { mutableDoubleStateOf(1.12) }; var bend by remember { mutableStateOf(false) }; val round = short >= 1.5 - 1e-9; val n = 12
    val seats = List(n) { val a = (15 + it * 30.0) * PI / 180; spin(P(1.5 * cos(a), short * sin(a)), P.O, turn) }; val feels = seats.map { Fire.feel(it far fire) }; val hot = feels.count { it == Feel.HOT }; val cold = feels.count { it == Feel.COLD }
    val edge = remember(short) { OVAL.map { spin(P(it.x * 1.5, it.y * short), P.O, turn) } }; fun move(p: P) { if (!bend && p.len < 0.8) fire = p }
    fun pull(by: Double) { val s = (short + by).coerceIn(1.0, 1.5); short = if (s > 1.45) 1.5 else s; if (short == 1.5) sound.good() }
    val count = listOfNotNull(if (hot > 0) "$hot too hot" else null, if (cold > 0) "$cold too cold" else null).joinToString(", ")
    Place(if (!bend) (if (moves == 0) "Move the fire, so that 'everyone' on this smooth bench is just warm." else "Now $count. Is there a place that suits 'everyone'?") else if (!round) "No place does. So bend the bench: pull its near sides 'out'." else "All just warm! Now every place is as 'far' from the fire. That is a 'circle'.", Grounds.night, light = true, high = 130, pad = {
        if (!bend) { Reach { for ((name, a) in listOf("Left" to 180.0, "Right" to 0.0, "Up" to 90.0, "Down" to 270.0)) Pick(name, says = "Fire $name") { move(fire + P.polar(0.12, a)); moves++ } }; Go("There is no such place", moves >= 3) { bend = true; fire = P.O } } else if (!round) Pick("Pull it out") { pull(0.1) } else Go("Go on", onClick = onDone) }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(fire), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "A bench round a fire: " + count.ifEmpty { "everyone is just warm" } }.fingerFor(bend, onDown = { !round || !bend }, onMove = { at, by -> if (!bend) move(fire + P(by.x / v.u, -by.y / v.u)) else if (!round) { val u = P.polar(1.0, turn + 90); val b = v.back(at) dot u; val a = v.back(at - by) dot u; pull((b - a) * (if (b > 0) 1 else -1)) } }, onUp = { at, tapped -> if (!bend) { if (tapped) move(v.back(at)); moves++ } })) { val time = t
            nightGround(k, g); path.lay(v, edge); drawPath(path, Hue.woodDark, style = k.pen(17f)); drawPath(path, Hue.wood, style = k.pen(13f)); fire(k, v.at(fire), 19 * k.d, time)
            if (round) for (s in seats) drawLine(Hue.spokeLight.copy(alpha = 0.7f), v.at(P.O), v.at(s), 2 * k.d, StrokeCap.Round)
            seats.forEachIndexed { i, p -> sitter(k, v.at(p), 15 * k.d, (P.O - p).dir, night.people[i], feels[i], time + i) }
            if (bend && !round) for (s in listOf(90.0, 270.0)) { val h = v.at(P.polar(short + 0.02, turn + s)); drawCircle(Color.White, 14 * k.d, h); drawCircle(Hue.go, 11 * k.d, h); val u = h.toward(turn + s, 5 * k.d); drawLine(Color.White, h.toward(turn + s + 180, 5 * k.d), u, 2.4f * k.d, StrokeCap.Round); drawCircle(Color.White, 2.6f * k.d, u) } } } }
private val OVAL = Loops.of(Kind.CIRCLE)

// ---------------------------------------------------------------- who sits on the circle?

@Composable
private fun OnLine(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val night = remember { Night(stage.rng) }; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val sat = remember { mutableStateListOf<P>() }; var last by remember { mutableStateOf<P?>(null) }; var taken by remember { mutableIntStateOf(-1) }; val good = last?.let { abs(it.len - Fire.GOOD) <= 0.16 } == true
    fun put(p: P) { if (sat.size >= 3) return; val on = abs(p.len - Fire.GOOD) <= 0.16; taken = if (on) sat.indexOfFirst { it far P.polar(Fire.GOOD, p.dir) < 0.5 } else -1; if (taken >= 0) { sound.thud(); return }; last = p; if (on) { sat += P.polar(Fire.GOOD, p.dir); sound.note(330.0 + 60 * sat.size) } else sound.thud() }
    val who = night.people[(sat.size - if (good) 1 else 0).coerceAtLeast(0)]; val l = last
    Place(if (sat.size == 3) "All three sit 'on' the circle: on its line, 1.5 m from the 'centre'." else if (taken >= 0) "${night.people[taken].name} sits there already. Find a place somewhere 'else' on the circle." else if (l == null) "Here is a 'circle' round the fire. Seat three people 'on' it." else if (good) "${who.name} sits 'on' the circle. Now somebody else." else if (l.len < 0.45) "Ouch! That is the 'centre', in the fire. It is not 'on' the circle." else if (l.len < Fire.GOOD) "${Make.cap(who.she)} is 'inside' the circle, too near the fire. Not 'on' it." else "${Make.cap(who.she)} is 'outside' the circle, and shivers.", Grounds.night, light = true, high = 72, pad = { if (sat.size == 3) Go("Go on", onClick = onDone) }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "A circle drawn round a fire. ${sat.size} people sit on it" }.fingerFor(sat.size, onDown = { true }, onUp = { at, tapped -> if (tapped) put(v.back(at)) })) { val time = t
            nightGround(k, g); bow(v.at(P.O), v.px(Fire.GOOD), 0.0, 360.0, Color(0xFFFFF0CF), k.pen(5f)); fire(k, v.at(P.O), 19 * k.d, time)
            if (sat.size == 3) for (p in sat) { drawLine(Hue.spokeLight, v.at(P.O), v.at(p), 3 * k.d, StrokeCap.Round); tag(k, "1.5 m", v.at(p * 0.55), Hue.spoke, 13f) }
            sat.forEachIndexed { i, p -> sitter(k, v.at(p), 18 * k.d, p.dir + 180, night.people[i], Feel.FINE, time + i) }
            if (l != null && !good) { val hop = if (l.len < 0.45) P.polar(0.55, l.dir) else l; sitter(k, v.at(hop), 18 * k.d, l.dir + 180, who, Fire.feel(l.len).let { if (it == Feel.FINE) (if (l.len < Fire.GOOD) Feel.HOT else Feel.COLD) else it }, time); drawLine(Hue.hot, v.at(hop), v.at(P.polar(Fire.GOOD, l.dir)), 2.4f * k.d, StrokeCap.Round, k.dash) } }
        if (sat.size < 3) { QuietSpot("The fire, in the centre", v.at(P.O)) { put(P.polar(0.05, night.turn)) }; QuietSpot("A place inside the circle", v.at(P.polar(0.85, night.turn + 100))) { put(P.polar(0.85, night.turn + 100)) }; for (i in 0..3) QuietSpot("A place on the line, ${i + 1}", v.at(P.polar(Fire.GOOD, night.turn + 30 + 90 * i))) { put(P.polar(Fire.GOOD, night.turn + 30 + 90 * i)) } } } }

// ---------------------------------------------------------------- the mark comes only half-way

@Composable
private fun HalfTurn(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val spoke = remember { stage.rng.nextInt(5, 9) * 5 }; val rim = Ring.rim(2.0 * spoke); val half = rim / 2; var flag by remember { mutableDoubleStateOf(rim * 0.30) }; var set by remember { mutableStateOf(false) }; var rolls by remember { mutableStateOf(false) }; var far by remember { mutableDoubleStateOf(0.0) }; val done = far >= rim - 1e-6; val top = rolls && far >= half * 0.97 && far <= half * 1.12
    fun roll(by: Double) { if (!rolls || done) return; val was = far; far = (far + by).coerceIn(0.0, rim); if (was < half && far >= half) { buzz(); sound.pop() }; if (far > rim * 0.985) { far = rim; sound.good() } }
    fun put(x: Double) { flag = x.coerceIn(0.1 * rim, 1.15 * rim); set = true }
    Place(if (!rolls) "The mark on this wheel is 'down'. Set the flag where it comes down 'again'." else if (done) "One turn: '${nice(rim)} cm'. The 'radius' × π is only half of it." else if (top) "After '${nice(half)} cm' the mark is on 'top'. That is only 'radius' × π." else if (far > half) "On it goes. The mark is on its way 'down'." else "Now roll it. Push the wheel along.", Grounds.stall, high = 130, pad = {
        if (!rolls) { Reach { Pick("Nearer") { put(flag - rim / 20) }; Pick("Farther") { put(flag + rim / 20) } }; Go("Roll it", set) { rolls = true; stage.estimated(Sense.LENGTH, flag, rim) } } else if (!done) Pick("Roll on") { roll(rim / 8 + 1e-6) } else { Sum("2 × $spoke × π ${gives(rim)}"); Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val ground = size.height * 0.74f; val z = min((size.width - 40 * k.d) / (1.17 * rim + 2 * spoke).toFloat(), (ground - 30 * k.d) / (2f * spoke)); val r = spoke * z; val x0 = 14 * k.d + r
        Canvas(Modifier.fillMaxSize().testTag("road").semantics { contentDescription = "A wheel with a mark on its rim. It has rolled ${nice(far)} centimetres" }.fingerFor(rolls, onDown = { true }, onMove = { at, by -> if (rolls) roll(by.x / z.toDouble()) else put((at.x - x0) / z.toDouble()) }, onUp = { at, tapped -> if (tapped && !rolls) put((at.x - x0) / z.toDouble()) })) {
            hills(k, ground); road(k, ground); val c = Offset(x0 + (far * z).toFloat(), ground - r); drawLine(Hue.rim, Offset(x0, ground), Offset(c.x, ground), 6 * k.d, StrokeCap.Round)
            for (i in 0..1) if (far >= half * (i + 1) - 1e-6) { val x = x0 + (half * (i + 1) * z).toFloat(); val y = ground + (22 + 30 * i) * k.d; span(k, Offset(x0, y), Offset(x, y), Hue.rim, 2.6f); tag(k, "${nice(half * (i + 1))} cm", Offset((x0 + x) / 2, y), Hue.rim, 13f) }
            flag(k, Offset(x0 + (flag * z).toFloat(), ground), min(ground * 0.55f, 74 * k.d), if (set) Hue.deep else Hue.deep.copy(alpha = 0.5f)); wheel(k, c, r, far / rim * 360); drawLine(Hue.spoke, c, c.toward(-90 - far / rim * 360, r * 0.86f), 4 * k.d, StrokeCap.Round); if (rolls) tag(k, "$spoke cm", c.toward(-90 - far / rim * 360, r * 0.42f), Hue.spoke, 13f) else tag(k, "radius $spoke cm", Offset(c.x, ground - max(2 * r, min(ground * 0.55f, 74 * k.d)) - 18 * k.d), Hue.spoke, 14f) } } }
private fun DrawScope.road(k: Kit25, ground: Float) { drawRect(Color(0xFFD9C3A0), Offset(0f, ground), Size(size.width, size.height - ground)); drawRect(Color(0xFFA98B62), Offset(0f, ground), Size(size.width, 3 * k.d)); var x = 12 * k.d; while (x < size.width) { drawLine(Color(0xFFC4AB84), Offset(x, ground + 12 * k.d), Offset(x - 10 * k.d, size.height), 2 * k.d); x += 46 * k.d } }

// ---------------------------------------------------------------- slide a line across a plate

@Composable
private fun SlideLine(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val r = remember { stage.rng.nextInt(4, 13) }; val turn = remember { stage.rng.nextDouble(20.0, 160.0) }; var off by remember { mutableDoubleStateOf(0.80) }; var most by remember { mutableDoubleStateOf(0.0) }; val mid = off == 0.0; val long = 2.0 * r * cos(kotlin.math.asin(abs(off))); val first = remember { 2.0 * r * cos(kotlin.math.asin(0.80)) }
    fun to(x: Double) { if (mid) return; off = x.coerceIn(-0.92, 0.92).let { if (abs(it) < 0.05) 0.0 else it }; most = maxOf(most, long); if (off == 0.0) sound.good() }
    Place(if (mid) "Through the 'centre' it is 'longest', two radii. Only this one is the 'diameter'." else if (off == 0.80) "This line across is '${nice(long)} cm'. Is that how 'wide' the plate is? Slide it." else "Now '${nice(long)} cm'. How 'long' can it get?", Grounds.dawn, high = 126, pad = { if (mid) { Sum("$r + $r = ${2 * r} cm"); Go("Go on", onClick = onDone) } else Reach { Pick("Slide it one way") { to(off - 0.16) }; Pick("And back") { to(off + 0.16) } } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val rr = min(size.width, size.height) / 2 - 24 * k.d; val n = turn + 90
        Canvas(Modifier.fillMaxSize().testTag("plate").semantics { contentDescription = "A plate with a line across it, ${nice(long)} centimetres long" }.fingerFor(mid, onDown = { !mid }, onMove = { _, by -> val u = Offset(cos(n * PI / 180).toFloat(), -sin(n * PI / 180).toFloat()); to(off + (by.x * u.x + by.y * u.y) / rr) })) {
            disc(k, c, rr, Color(0xFFFFFBF2), Hue.rim, 5f); drawCircle(Color(0xFFEAD9C2), rr * 0.74f, c, style = k.pen(2f)); fun line(o: Double, color: Color, dp: Float) { val h = rr * cos(kotlin.math.asin(abs(o))).toFloat(); val m = c.toward(n, (o * rr).toFloat()); drawLine(color, m.toward(turn, h), m.toward(turn + 180, h), dp * k.d, StrokeCap.Round) }
            for (o in listOf(0.80, 0.64, 0.48, 0.32, 0.16)) if (o > off + 0.04) line(o, Hue.across.copy(alpha = 0.22f), 2f); line(off, Hue.across, 5f); val m = c.toward(n, (off * rr).toFloat())
            if (mid) { for (s in listOf(0, 180)) { drawLine(Hue.spoke, c, c.toward(turn + s, rr), 6 * k.d, StrokeCap.Round); tag(k, "$r cm", c.toward(turn + s, rr * 0.55f), Hue.spoke) } } else { drawCircle(Color.White, 13 * k.d, m); drawCircle(Hue.go, 10 * k.d, m); tag(k, "${nice(long)} cm", m.toward(turn, rr * 0.42f), Hue.across) }
            drawCircle(Hue.ink, 4.5f * k.d, c) } } }

// ---------------------------------------------------------------- as far apart as two people can be

@Composable
private fun FarFriend(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val night = remember { Night(stage.rng) }; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val home = remember { night.turn }; var gone by remember { mutableDoubleStateOf(52.0) }; val met = gone == 180.0; val far = Ring.chord(Fire.GOOD, gone); val a = night.people[0]; val b = night.people[1]
    fun to(x: Double) { if (met) return; gone = x.coerceIn(20.0, 340.0).let { if (abs(it - 180) < 5) 180.0 else it }; if (gone == 180.0) sound.good() }
    Place(if (met) "'3 m', straight over the fire: a whole 'diameter' apart, both 'on' the circle." else if (gone == 52.0) "All sit 1.5 m from the fire. Can these two be '3 m' apart? Move ${b.name}." else "'${nice(far, 2)} m' apart. Can it be '3 m'?", Grounds.night, light = true, high = 126, pad = { if (met) { Sum("1.5 + 1.5 = 3 m"); Go("Go on", onClick = onDone) } else Reach { Pick("Further round") { to(gone + 32) }; Pick("Back") { to(gone - 32) } } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "${a.name} and ${b.name} sit on a circle round the fire, ${nice(far, 2)} metres apart" }.fingerFor(met, onDown = { !met }, onMove = { at, by -> val p = v.back(at - by); val q = v.back(at); if (p.len > 0.3 && q.len > 0.3) to(gone + swing(p.dir, q.dir)) })) { val time = t
            nightGround(k, g); bow(v.at(P.O), v.px(Fire.GOOD), 0.0, 360.0, Hue.gold.copy(alpha = 0.5f), k.pen(3f)); fire(k, v.at(P.O), 19 * k.d, time); val p = P.polar(Fire.GOOD, home); val q = P.polar(Fire.GOOD, home + gone); drawLine(Hue.acrossLight, v.at(p), v.at(q), 4 * k.d, StrokeCap.Round)
            if (met) for (s in listOf(p, q)) { drawLine(Hue.spokeLight, v.at(P.O), v.at(s), 5 * k.d, StrokeCap.Round); tag(k, "1.5 m", v.at(s * 0.5), Hue.spoke, 14f) } else tag(k, "${nice(far, 2)} m", v.at((p + q) / 2.0), Hue.across)
            sitter(k, v.at(p), 19 * k.d, p.dir + 180, a, Feel.FINE, time); drawCircle(Color.White.copy(alpha = if (met) 0f else 0.6f), 25 * k.d, v.at(q), style = k.dashed); sitter(k, v.at(q), 19 * k.d, q.dir + 180, b, Feel.FINE, time + 2) } } }

// ---------------------------------------------------------------- a ribbon round a drum

@Composable
private fun Ribbon(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val w = remember { stage.rng.nextInt(12, 31) * 2 }; val turn = remember { stage.rng.nextDouble() * 360 }; var cut by remember { mutableDoubleStateOf(2.0) }; var laid by remember { mutableDoubleStateOf(0.0) }; val closed = laid >= PI - 1e-9; val out = laid >= cut - 1e-9
    fun pull(by: Double) { if (closed) return; val was = laid; laid = (laid + by).coerceIn(0.0, min(cut, PI)); if (was < laid && laid >= min(cut, PI) - 1e-9) { if (cut >= PI) sound.good() else sound.thud() } }
    val bare = (PI - cut) * w
    Place(if (closed) "Three 'widths' and a bit more, π of them, go 'round'." else if (laid == 0.0) "This ribbon is two 'widths' long. Does it go 'round' the drum? Pull it." else if (!out) "Pull its end along the 'rim'." else if (cut < 2.5) "Two 'widths' are used up. '${nice(bare)} cm' of the rim is bare." else "Three 'widths', and '${nice(bare)} cm' is still bare.", Grounds.dawn, high = 126, pad = {
        if (closed) { Sum("$w × π ${gives(PI * w)} cm"); Go("Go on", onClick = onDone) } else if (out) Go(if (cut < 2.5) "One width more" else "And a bit") { cut = if (cut < 2.5) 3.0 else 3.2 } else Pick("Pull it on") { pull(0.5) } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 34 * k.d; val e = turn + laid / PI * 360
        Canvas(Modifier.fillMaxSize().testTag("drum").semantics { contentDescription = "A drum from above, $w centimetres wide. The ribbon goes ${(laid / PI * 100).roundToInt()} hundredths of the way round" }.fingerFor(cut to closed, onDown = { !closed && !out }, onMove = { at, by -> fun dir(p: Offset) = kotlin.math.atan2(-(p.y - c.y), p.x - c.x) * 180 / PI
        pull(swing(dir(at - by), dir(at)) / 360 * PI) })) {
            drawCircle(Color.Black.copy(alpha = 0.12f), r + 6 * k.d, c + Offset(0f, 5 * k.d)); drawCircle(Color(0xFF7A2E1F), r, c); drawCircle(Color(0xFFF6E7CC), r * 0.92f, c); drawCircle(Color(0xFFE3CBA2), r * 0.30f, c); for (i in 0 until 16) drawLine(Color(0xFFC79B63), c.toward(i * 22.5, r * 0.92f), c.toward(i * 22.5 + 11, r * 0.995f), 2 * k.d)
            if (laid < 1e-9) { drawLine(Hue.across, c.toward(turn, r), c.toward(turn + 180, r), 9 * k.d, StrokeCap.Round); val n = c.toward(turn + 90, 11 * k.d) - c; drawLine(Hue.rim, c.toward(turn, r * 0.98f) + n, c.toward(turn + 180, r * 0.98f) + n, 9 * k.d, StrokeCap.Round); tag(k, "$w cm", c + n * 0.5f, Hue.across) }
            else { val n = kotlin.math.ceil(laid - 1e-9).toInt(); for (i in 0 until n) bow(c, r + 5 * k.d, turn + i * 360 / PI, min(1.0, laid - i) * 360 / PI, if (i % 2 == 0) Hue.across else Hue.rim, k.flat(12f)); for (i in 0 until n) tag(k, if (i < 3) "1 width" else "a bit", c.toward(turn + (i + min(1.0, laid - i) / 2) * 360 / PI, r * 0.70f), if (i % 2 == 0) Hue.across else Hue.rim, 13f)
                if (out && !closed) bow(c, r + 5 * k.d, turn + cut * 360 / PI, 360 - cut * 360 / PI, Hue.hot, k.dashed) }
            if (!closed && !out) { val h = c.toward(e, r + 5 * k.d); drawCircle(Color.White, 14 * k.d, h); drawCircle(Hue.go, 11 * k.d, h); drawCircle(Color.White, 3.4f * k.d, h) } } } }

// ---------------------------------------------------------------- seeds that creep off the wet spots

@Composable
private fun Creep(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val w = remember { listOf(30, 40, 50).random(stage.rng) }; val rim = PI * w; val true25 = rim.roundToInt(); var gap by remember { mutableIntStateOf(3 * w) }; var rolls by remember { mutableIntStateOf(0) }; var pulled by remember { mutableFloatStateOf(0f) }; var tried by remember { mutableStateOf(false) }; val run by rememberRun(rolls.takeIf { it > 0 }, stage.still, 2600); val still = rolls > 0 && run >= 1f; val late = (0..3).map { it * (rim - gap) }; val good = late.all { abs(it) <= Bed.HALF }; val fine = still && good
    LaunchedEffect(still) { if (still) { if (good) sound.good() else sound.thud() } }
    fun set(g: Int) { if (g != gap) { gap = g.coerceIn((2.6 * w).roundToInt(), (3.6 * w).roundToInt()); rolls = 0 } }; val miss = late.map { it.roundToInt() }.drop(1)
    Place(if (fine) "Every seed is wet. One turn is not 3 'widths' but '${nice(rim / w, 2)}': a bit more." else if (still) (if (gap < rim) "The seeds come '${miss.joinToString(", ")} cm' late. One 'turn' is longer than the gap." else "The seeds come '${miss.joinToString(", ") { nice(-it.toDouble(), 0) }} cm' early. One 'turn' is shorter than the gap.") else if (gap == 3 * w && rolls == 0) "Each 'turn' drops a seed. The wet spots are 3 'widths' apart: '${3 * w} cm'." else "The wet spots are '$gap cm' apart now.", Grounds.field, high = 130, pad = {
        if (fine) { Sum("$w × π ${gives(rim)}"); Go("Go on", onClick = onDone) } else { Reach { Pick("−", says = "Wet spots 2 centimetres closer", enabled = tried && (still || rolls == 0)) { set(gap - 2) }; Sum("gap $gap cm", 16); Pick("+", says = "Wet spots 2 centimetres further apart", enabled = tried && (still || rolls == 0)) { set(gap + 2) } }; Go("Roll", rolls == 0 || still) { rolls++; tried = true } } }) {
        val size = constraints.box(); val ground = size.height * 0.72f; val z = (size.width - 44 * k.d) / (3 * 3.3f * w); val x0 = 22 * k.d
        Canvas(Modifier.fillMaxSize().testTag("bed").semantics { contentDescription = "Four wet spots, $gap centimetres apart, and a seed wheel $w centimetres wide" }.fingerFor(rolls, onDown = { tried && (rolls == 0 || still) }, onMove = { _, by -> pulled += by.x / z / 3; val step = (pulled / 2).toInt(); if (step != 0) { set(gap + 2 * step); pulled -= 2 * step } })) {
            hills(k, ground); earth(k, ground); for (i in 0..3) wet(k, Offset(x0 + i * gap * z, ground), Bed.HALF.toFloat() * z); val at = 3 * rim * (if (rolls > 0) ease(run) else 0f); val c = Offset(x0 + (at * z).toFloat(), ground - w / 2f * z); for (i in 0..3) { val x = i * rim; if (rolls > 0 && at >= x - 1e-6) seed(k, Offset(x0 + (x * z).toFloat(), ground), abs(late[i]) <= Bed.HALF, still, 1f) }
            for (i in 0..3) tag(k, "${i * gap}", Offset(x0 + i * gap * z, ground + 46 * k.d), Color(0xFF1D5C86), 14f); if (still) for (i in 1..3) if (abs(late[i]) > 0.5) tag(k, "${if (late[i] > 0) "+" else "−"}${abs(late[i]).roundToInt()}", Offset(x0 + (i * rim * z).toFloat(), ground - 48 * k.d), if (abs(late[i]) > Bed.HALF) Color(0xFFB3261E) else Hue.go, 13f)
            wheel(k, c, w / 2f * z, at / rim * 360); val big = min(size.height * 0.21f, 92 * k.d); val b = Offset(size.width / 2, ground * 0.42f); wheel(k, b, big, at / rim * 360); drawLine(Hue.across, b.toward(20.0, big), b.toward(200.0, big), 4 * k.d, StrokeCap.Round); tag(k, "$w cm", b - Offset(0f, big * 0.35f), Hue.across) } } }

// ---------------------------------------------------------------- the next cake is wider

@Composable
private fun WiderCake(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val w = remember { stage.rng.nextInt(5, 13) * 2 }; val by = remember { stage.rng.nextInt(4, 9) }; val big = w + by; val need = PI * by; val turn = remember { stage.rng.nextDouble() * 360 }; var more by remember { mutableDoubleStateOf(0.0) }; val closed = more >= need - 1e-9
    fun add(x: Double) { if (closed) return; val was = more; more = (more + x).coerceIn(0.0, need); if (need - more < 0.25) { more = need; sound.good() } else if (was < by && more >= by) sound.thud() }
    val tied = more > 0; val just = abs(more - by) < 0.6
    Place(if (closed) "It closes at '${nice(need)} cm' more. The extra 'width' goes 'round' π times too." else if (!tied) "The ribbon fits a small cake. How much 'longer' for one '$by cm' wider?" else if (just) "With just '$by cm' more, it still gapes by '${nice(need - more)} cm'." else "'${nice(more)} cm' more. It gapes by '${nice(need - more)} cm'.", Grounds.dawn, high = 126, pad = { if (closed) { Sum("$by × π ${gives(need)}"); Go("Go on", onClick = onDone) } else Reach { Pick("+ 1 cm") { add(1.0) }; Pick("+ $by cm") { add(by.toDouble()) } } }) {
        val size = constraints.box(); val z = min((size.width - 60 * k.d) / big, (size.height - 60 * k.d) / big); val r = big / 2f * z; val c = Offset(size.width / 2, size.height / 2); val had = 360.0 * w / big; val got = more / (PI * big) * 360
        Canvas(Modifier.fillMaxSize().testTag("cake").semantics { contentDescription = "A cake $big centimetres wide. Its ribbon has ${nice(more)} centimetres more and " + if (closed) "closes" else "does not close" }.fingerFor(closed, onDown = { !closed }, onMove = { at, d -> fun dir(p: Offset) = kotlin.math.atan2(-(p.y - c.y), p.x - c.x) * 180 / PI
        add(-swing(dir(at - d), dir(at)) / 360 * PI * big) })) {
            drawCircle(Color.Black.copy(alpha = 0.10f), r + 14 * k.d, c + Offset(0f, 5 * k.d)); drawCircle(Color.White, r + 14 * k.d, c); drawCircle(Color(0xFFF6B6C8), r, c); drawCircle(Color(0xFFFFD9E3), r * 0.94f, c); val s = w / 2f * z; drawCircle(Color(0xFFC96A86), s, c, style = k.dashed); for (i in 0 until 9) drawCircle(Color(0xFFC2264E), 5 * k.d, c.toward(i * 40.0 + turn, r * 0.42f))
            bow(c, r + 3 * k.d, turn, -had, Hue.rim, k.flat(11f)); if (more > 0) bow(c, r + 3 * k.d, turn - had, -got, Hue.go, k.flat(11f)); val e = c.toward(turn - had - got, r + 3 * k.d); if (!closed) { bow(c, r + 3 * k.d, turn - had - got, -(360 - had - got), Hue.ink.copy(alpha = 0.35f), k.dashed); drawCircle(Color.White, 14 * k.d, e); drawCircle(Hue.go, 11 * k.d, e); drawCircle(Color.White, 3.4f * k.d, e) }
            drawLine(Hue.across, c.toward(turn + 90, s), c.toward(turn + 270, s), 3 * k.d, StrokeCap.Round); tag(k, "$w cm", c, Hue.across); if (more > 0) tag(k, "+${nice(more)} cm", c.toward(turn - had - got / 2, r * 0.72f), Hue.go); tag(k, "${nice(PI * w)} cm", c.toward(turn - had / 2, r * 0.72f), Hue.rim, 14f) } } }
