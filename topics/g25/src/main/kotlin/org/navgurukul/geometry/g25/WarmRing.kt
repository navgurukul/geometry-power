package org.navgurukul.geometry.g25

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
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
import kotlin.math.min
import kotlin.random.Random

// A cold night, seen from above. One fire. The finger keeps one distance, and the circle comes by itself.

/** What stays the same from one part of the night to the next. */
internal class Night(rng: Random) {
    val people = People.some(rng, 44); val turn = rng.nextDouble() * 360
    /** The fire is never quite in the middle of the screen. In 30ths of a dp. */
    val aside = Offset(rng.nextDouble(-1.0, 1.0).toFloat(), rng.nextDouble(-1.0, 1.0).toFloat())
    /** Where the ground lies on the screen: 1.5 m fills the same part of it on every phone; [good] is what fills it now. */
    fun view(size: Size, d: Float, good: Double = Fire.GOOD) = V(Offset(size.width / 2, size.height / 2) + aside * (26 * d), (min(size.width, min(size.height, 460 * d)) / 4.5 * Fire.GOOD / good).toFloat())
}
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())

/** Somebody who walks to a place, or is carried there by the finger. */
internal class Walker(p: P) { private var a by mutableStateOf(p); private var b by mutableStateOf(p); private val k = Animatable(1f)
    val at get() = a + (b - a) * ease(k.value).toDouble()
    val goal get() = b
    fun put(p: P) { a = p; b = p }
    suspend fun go(p: P, still: Boolean, ms: Int = 420) { if (still) { put(p); return }; val from = at; k.snapTo(0f); a = from; b = p; k.animateTo(1f, tween(ms, easing = LinearEasing)); a = b } }

internal enum class Beat { SEAT, DRAW, THREADS, BENCH, BREAD, CLOTH, ASK }
@Composable
internal fun WarmWay(stage: Stage) { val night = remember { Night(stage.rng) }
    val plan = remember { if (stage.depth <= 1) listOf(Beat.SEAT, Beat.DRAW, Beat.THREADS, Beat.BENCH, Beat.ASK) else listOfNotNull(Beat.DRAW, Beat.BREAD, if (stage.knows("g20")) Beat.CLOTH else null, Beat.ASK) }
    var at by remember { mutableIntStateOf(0) }; val next = { at++; Unit }; val sat = remember { mutableStateListOf<P>() }
    when (plan[at]) {
        Beat.SEAT -> SeatBeat(stage, night) { sat += it; next() }
        Beat.DRAW -> DrawBeat(stage, night, sat.ifEmpty { listOf(P.polar(Fire.GOOD, night.turn)) }, next)
        Beat.THREADS -> ThreadBeat(stage, night, next); Beat.BENCH -> BenchBeat(stage, night, next); Beat.BREAD -> BreadBeat(stage, night, next); Beat.CLOTH -> ClothBeat(stage, night, next)
        Beat.ASK -> { val q = remember { Make.of(stage.rng, if (Beat.CLOTH in plan) Make.TURN else if (Beat.BREAD in plan) listOf(Make.WIDE, Make.APART).random(stage.rng) else Make.ON, stage.world, if (stage.depth <= 1) min(stage.level(), 0.2) else stage.level()) }
            AskView(stage, q) { stage.done(if (Beat.CLOTH in plan) Keepsake("Once round a circle is always a little more than 3 of its diameters. That number is π.", "C = πd", "A ring 3 m wide took three cloths of 3 m, and ${nice(Ring.rim(3.0) - 9, 2)} m was bare.")
                else if (Beat.BREAD in plan) Keepsake("A circle is every place at one distance from its centre: the radius. The longest way across is the diameter, two of them.", "d = 2r", "By the fire: 1.5 m to the centre, and the longest pass was 3 m.")
                else Keepsake("A circle is every place at one distance from its centre. That distance is the radius, r.", "", "Everyone who was just warm sat 1.5 m from the fire.")) } } } }

private fun DrawScope.camp(k: Kit25, g: Glow, v: V, t: Float, lit: Boolean = true, big: Float = 1f) { nightGround(k, g, if (lit) 1f else 0.28f); fire(k, v.at(P.O), 19 * k.d * (if (big > 1f) 1.12f else 1f), t, big, lit) }
/** The light of the fire, made again only when the place changes. */
@Composable internal fun rememberGlow(at: Offset, size: Size, far: Float) = remember(at, size, far) { Glow(at, far, size) }

// ---------------------------------------------------------------- 1. a place for each friend

@Composable
private fun SeatBeat(stage: Stage, night: Night, onDone: (List<P>) -> Unit) { val k = rememberKit(); val buzz = rememberBuzz(); val sound = LocalSounds.current; val scope = rememberCoroutineScope(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake)
    var n by remember { mutableIntStateOf(0) }; val sat = remember { mutableStateListOf<P>() }; var fine by remember { mutableStateOf(false) }; var told by remember { mutableStateOf("") }
    // The first comes from the cold, the second sits too near, the third comes from the other side.
    val from = remember { listOf(P.polar(2.35, 262.0), P.polar(0.78, night.turn + 60), P.polar(2.2, 98.0)) }; val w = remember(n) { Walker(from[n]) }; val who = night.people[n]
    fun judge(p: P) { val f = Fire.feel(p.len); val seat = P.polar(Fire.GOOD, p.dir); val by = sat.indexOfFirst { it far seat < 0.52 }
        if (f != Feel.FINE) told = if (f == Feel.COLD) "Still 'cold': ${who.she} shivers." else "Too 'hot': ${who.she} sweats."
        else if (by >= 0) told = "${night.people[by].name} sits there. Find a place somewhere 'else'."
        else { fine = true; told = ""; buzz(); sound.note(392.0); scope.launch { w.go(seat, stage.still, 220) } } }
    fun step(p: P) { scope.launch { w.go(p, stage.still, 160) }; told = ""; judge(p) }
    val say = if (fine) "${who.name} is 'just warm' here." else told.ifEmpty { when (n) { 0 -> "${who.name} is cold. Find ${who.her} a good place."; 1 -> "Now ${who.name}, somewhere else, 'just as warm'."; else -> "And ${who.name}? One more place, 'just as warm'." } }
    Place(say, Grounds.night, light = true, high = 72, pad = {
        if (fine) Go(if (n < 2) "Next friend" else "Go on") { sat += P.polar(Fire.GOOD, w.goal.dir); if (n < 2) { n++; fine = false } else onDone(sat.toList()) }
        else Reach { val at = w.goal; Pick("In") { step(P.polar((at.len - 0.1).coerceAtLeast(0.4), at.dir)) }; Pick("Out") { step(P.polar(min(2.4, at.len + 0.1), at.dir)) }; Pick("Round") { step(P.polar(at.len, at.dir + 15)) } } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        fun keep(p: P) = v.at(p).let { v.back(Offset(it.x.coerceIn(24 * k.d, size.width - 24 * k.d), it.y.coerceIn(24 * k.d, size.height - 24 * k.d))) }
        LaunchedEffect(n) { w.put(keep(from[n])) }
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "A fire in the night, seen from above. ${who.name} ${doing(w.goal.len)}." }.fingerFor(n to fine, onDown = { !fine }, onMove = { _, by -> if (!fine) { w.put(keep(w.at + P(by.x / v.u, -by.y / v.u))); told = "" } },
            onUp = { at, tapped -> if (!fine) { if (tapped) { val p = keep(v.back(at)); if (p far w.at > 0.3) step(p) } else judge(w.at) } })) { val time = t
            camp(k, g, v, time); sat.forEachIndexed { i, p -> sitter(k, v.at(p), 17 * k.d, p.dir + 180, night.people[i], Feel.FINE, time + i) }
            val p = w.at; sitter(k, v.at(p), 18 * k.d, p.dir + 180, who, Fire.feel(p.len), time) }
    } }
internal fun doing(far: Double) = when (Fire.feel(far)) { Feel.COLD -> "is too far from the fire, and shivers"; Feel.HOT -> "is too near the fire, and sweats"; Feel.FINE -> "is just warm" }

// ---------------------------------------------------------------- 2. every place that is as warm

private enum class Ring1 { DRAW, SAT, RIGHT, CENTRE, FOUND }
/** Where somebody walks when all are seated right: from [a], to their own [seat]. [new] ones come out of the dark, [off] ones go home. */
private class Move1(val a: P, val seat: Double, val new: Boolean, val off: Boolean) { fun at(k: Float): P { val x = ease(part(k, 0f, 0.45f)).toDouble(); val y = ease(part(k, 0.45f, 1f)).toDouble()
    return if (off) P.polar(a.len + (3.8 - a.len) * ease(k), a.dir) else if (new) P.polar(3.6 + (Fire.GOOD - 3.6) * ease(part(k, 0.3f, 1f)), seat) else P.polar(a.len + (Fire.GOOD - a.len) * x, a.dir + swing(a.dir, seat) * y) } }
private const val SEATS = 20

@Composable
private fun DrawBeat(stage: Stage, night: Night, guests: List<P>, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake)
    var phase by remember { mutableStateOf(Ring1.DRAW) }; val ink = remember { mutableStateListOf<List<P>>() }; val now = remember { mutableStateListOf<P>() }; var pen by remember { mutableStateOf(guests.last()) }; var spot by remember { mutableStateOf<P?>(null) }
    val path = remember { Path() }; val seats = remember { mutableStateListOf<P>() }; val moves = remember { ArrayList<Move1>() }
    val pop by rememberRun(if (phase == Ring1.SAT) 1 else null, stage.still, 1300); val walk by rememberRun(if (phase >= Ring1.RIGHT) 1 else null, stage.still, 2600); val trace by rememberRun(if (phase >= Ring1.RIGHT && walk >= 1f) 1 else null, stage.still, 1100); val threads by rememberRun(spot, stage.still, 500)
    val feels = seats.map { Fire.feel(it.len) }
    fun seat() { seats.clear(); seats += Fire.along(ink).filter { p -> guests.none { it far p < 0.36 } }; if (seats.isNotEmpty() && !Fire.filled(ink)) stage.estimated(Sense.LENGTH, seats.sumOf { it.len } / seats.size, Fire.GOOD); phase = Ring1.SAT }
    fun right() { val left = (guests + seats).toMutableList(); moves.clear(); val from = guests[0].dir
        for (i in 0 until SEATS) { val a = from + i * 360.0 / SEATS; val p = left.minByOrNull { abs(swing(it.dir, a)) }?.takeIf { abs(swing(it.dir, a)) < 24 }; if (p != null) { left.remove(p); moves += Move1(p, a, false, false) } else moves += Move1(P.polar(3.6, a), a, true, false) }
        for (p in left) moves += Move1(p, 0.0, false, true); phase = Ring1.RIGHT; sound.note(294.0) }
    val say = when (phase) { Ring1.DRAW -> if (guests.size > 1) "Draw 'every' place that is just as warm." else "${night.people[0].name} is just warm. Draw 'every' place that is just as warm."
        Ring1.SAT -> { val c = feels.count { it == Feel.COLD }; val h = feels.count { it == Feel.HOT }; if (Fire.filled(ink)) "Some of them sit nearly 'in' the fire!" else if (c + h == 0) "They are all just warm!" + (if (Fire.round(seats + guests) < 0.9) " But that is not 'every' place yet." else "") else "${feels.size - c - h + guests.size} are just warm. " + listOfNotNull(if (c > 0) "$c shiver" else null, if (h > 0) "$h sweat" else null).joinToString(", ") + "." }
        Ring1.RIGHT -> if (walk < 1f) "In or out they go, until each is 'just warm'…" else "You only asked for the same warmth. It made a 'circle'."
        Ring1.CENTRE -> if (spot != null && threads >= 1f) "From there, some are 'nearer' than others." else "Which place is just as 'far' from everyone? Tap it."
        Ring1.FOUND -> "The fire: it is the 'centre'. Nobody on the circle sits there." }
    Place(say, Grounds.night, light = true, high = 130, pad = { when (phase) {
        Ring1.DRAW -> { Reach { fun step(p: P) { pen = p }; Pick("In") { step(P.polar((pen.len - 0.1).coerceAtLeast(0.4), pen.dir)) }; Pick("Out") { step(P.polar(min(2.1, pen.len + 0.1), pen.dir)) }; Pick("Round") { val a = pen; ink += List(10) { P.polar(a.len, a.dir + it * 5.0) }; pen = P.polar(a.len, a.dir + 45) }; if (ink.isNotEmpty()) Pick("Rub out") { ink.clear() } }
            Go("Seat people there", Fire.long(ink) > 0.9) { seat() } }
        Ring1.SAT -> Go("Seat them right", pop >= 1f) { right() }; Ring1.RIGHT -> Go("Go on", trace >= 1f) { phase = Ring1.CENTRE }; Ring1.CENTRE -> {}; Ring1.FOUND -> Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        fun find(p: P) { if (p.len < 0.42) { spot = P.O; phase = Ring1.FOUND; sound.good() } else spot = p }
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = when (phase) { Ring1.DRAW -> "Ground round a fire, to draw on"; Ring1.SAT -> "People sitting on the line that was drawn"; else -> "People in a circle round the fire" } }.fingerFor(phase, onDown = { at -> if (phase == Ring1.DRAW) { now.clear(); now += v.back(at) }; phase == Ring1.DRAW || phase == Ring1.CENTRE },
            onMove = { at, _ -> if (phase == Ring1.DRAW) { val p = v.back(at); if (p far now.last() > 0.03) now += p } },
            onUp = { at, tapped -> if (phase == Ring1.DRAW) { if (now.size > 2) ink += now.toList(); now.clear() } else if (phase == Ring1.CENTRE && tapped) find(v.back(at)) })) { val time = t
            camp(k, g, v, time); val big = 17 * k.d; val small = 13.5f * k.d
            if (phase <= Ring1.SAT) { val fade = if (phase == Ring1.SAT) 0.45f else 1f; for (s in ink) { path.lay(v, s, false); drawPath(path, Color(0xFFFFE3A8).copy(alpha = fade), style = k.pen(4f)) }; if (now.size > 1) { path.lay(v, now, false); drawPath(path, Color(0xFFFFE3A8), style = k.pen(4f)) } }
            if (phase <= Ring1.SAT) { guests.forEachIndexed { i, p -> sitter(k, v.at(p), if (phase == Ring1.SAT) small else big, p.dir + 180, night.people[i], Feel.FINE, time + i) }
                seats.forEachIndexed { i, p -> val a = part(pop * (seats.size + 3), i.toFloat(), i + 3f); if (a > 0f) sitter(k, v.at(p), small * (0.4f + 0.6f * ease(a)), p.dir + 180, night.people[(i + 3) % 40], feels[i], time + i * 0.7f, lift = 1 - a) }
                if (phase == Ring1.DRAW && pen !in guests) { drawCircle(Hue.gold.copy(alpha = 0.35f), 12 * k.d, v.at(pen)); drawCircle(Color.White, 5 * k.d, v.at(pen)) } }
            else { val c = v.at(P.O); val r = v.px(Fire.GOOD); if (trace > 0f) { bow(c, r, guests[0].dir, 360.0 * trace, Hue.gold.copy(alpha = 0.35f), k.pen(11f)); bow(c, r, guests[0].dir, 360.0 * trace, Hue.gold, k.pen(3f)) }
                val s = spot; if (s != null) moves.forEach { if (!it.off) drawLine(if (phase == Ring1.FOUND) Hue.spokeLight else Color(0xFFD9D2F0), v.at(s), mix(v.at(s), v.at(P.polar(Fire.GOOD, it.seat)), ease(threads)), 2 * k.d, StrokeCap.Round) }
                if (s != null) fire(k, v.at(P.O), 19 * k.d, time)
                moves.forEachIndexed { i, m -> if (!m.off || walk < 1f) { val p = m.at(walk); sitter(k, v.at(p), small, p.dir + 180, night.people[(i + 2) % 40], if (m.new && walk < 1f) null else Fire.feel(p.len), time + i * 0.7f) } }
                if (s != null) { drawCircle(Color.White, 6 * k.d, v.at(s)); drawCircle(if (phase == Ring1.FOUND) Hue.spoke else Hue.night, 3.6f * k.d, v.at(s)); if (phase == Ring1.FOUND) tag(k, "centre", v.at(s) + Offset(0f, 33 * k.d), Hue.spoke) } } }
        if (phase == Ring1.CENTRE) { QuietSpot("The place where the fire burns", v.at(P.O)) { find(P.O) }; QuietSpot("A place beside the fire", v.at(P.polar(0.8, night.turn))) { find(P.polar(0.8, night.turn)) } } } }

// ---------------------------------------------------------------- 3. a thread to anyone

@Composable
private fun ThreadBeat(stage: Stage, night: Night, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val n = 16
    val got = remember { mutableStateListOf<Int>() }; val run by rememberRun(got.size.takeIf { it > 0 }, stage.still, 480); val spots = remember { List(n) { P.polar(Fire.GOOD, night.turn + it * 360.0 / n) } }
    fun take(i: Int) { if (i !in got && got.size < 6) { got += i; sound.note(392.0) } }
    val done = got.size >= 3 && run >= 1f
    Place(if (done) "Always '1.5 m'. This one length is the 'radius' of the circle." else if (got.isEmpty()) "How far is anyone from the fire? Tap somebody." else "And somebody 'else'?", Grounds.night, light = true, high = 126, pad = { if (done) { Sum("r = 1.5 m"); Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "Sixteen people in a circle round the fire" }.fingerFor(0, onDown = { true }, onUp = { at, tapped -> if (tapped) { val p = v.back(at); val i = spots.indices.minBy { spots[it] far p }; if (spots[i] far p < 0.5) take(i) } })) { val time = t
            camp(k, g, v, time); bow(v.at(P.O), v.px(Fire.GOOD), 0.0, 360.0, Hue.gold.copy(alpha = 0.30f), k.pen(2f))
            got.forEachIndexed { j, i -> val far = if (j == got.lastIndex) ease(run) else 1f; drawLine(Hue.spokeLight, v.at(P.O), mix(v.at(P.O), v.at(spots[i]), far), 3.2f * k.d, StrokeCap.Round) }
            fire(k, v.at(P.O), 19 * k.d, time); spots.forEachIndexed { i, p -> sitter(k, v.at(p), 14.5f * k.d, p.dir + 180, night.people[i], Feel.FINE, time + i) }
            got.forEachIndexed { j, i -> val far = if (j == got.lastIndex) ease(run) else 1f; tag(k, "${nice(Fire.GOOD * far)} m", v.at(spots[i] * (0.60 * far)), Hue.spoke, 14f) } }
        spots.forEachIndexed { i, p -> QuietSpot("${night.people[i].name}, place ${i + 1}", v.at(p), enabled = !done) { take(i) } } } }

// ---------------------------------------------------------------- 4. a smooth bench that is no circle

@Composable
private fun BenchBeat(stage: Stage, night: Night, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val n = 12; val a = 1.5; val b = 1.2
    val look = remember { stage.pose() }; val turn = remember { val ps = listOf(P(-a, -b), P(a, -b), P(a, b), P(-a, b)); val qs = look.pose(ps, stage.rng); (qs[1] - qs[0]).dir }
    val spots = remember { List(n) { val x = (15 + it * 30.0) * PI / 180; org.navgurukul.geometry.core.geo.spin(P(a * kotlin.math.cos(x), b * kotlin.math.sin(x)), P.O, turn) } }; val edge = remember { Loops.of(Kind.OVAL, b / a).map { org.navgurukul.geometry.core.geo.spin(it * a, P.O, turn) } }; val path = remember { Path() }
    val marks = remember { mutableStateListOf<Int>() }; var lit by remember { mutableStateOf(false) }; val show by rememberRun(if (lit) 1 else null, stage.still, 900)
    LaunchedEffect(Unit) { stage.asked() }
    val q = remember { Make.scene(Make.RING, 0.2, "some", mapOf(Bug.OVAL to "none"), stage = 1) }
    val hot = remember { spots.count { Fire.feel(it.len) == Feel.HOT } }; var given by remember { mutableStateOf("") }
    // One lucky tap, or everybody, does not show that the near sides were seen.
    fun light() { lit = true; val hit = marks.count { Fire.feel(spots[it].len) == Feel.HOT }; given = if (marks.isEmpty()) "none" else if (marks.size == n) "everyone" else if (hit < 2 && hit == marks.size) "only one" else if (hit >= 4 * (marks.size - hit)) "some" else "wrong side"; stage.answered(q, given, guess = 0.1, look = org.navgurukul.geometry.core.learn.Look.of(listOf(P(-a, -b), P(a, -b), P(a, b), P(-a, b)).map { org.navgurukul.geometry.core.geo.spin(it, P.O, turn) }), stage = 1); if (given == "some") sound.good() else sound.thud() }
    fun mark(i: Int) { if (!lit) { if (i in marks) marks -= i else marks += i } }
    Place(if (!lit) "A smooth bench, 3 m by 2.4 m. Tap everyone who will be too 'hot'." else if (marks.isEmpty()) "Its long sides lie 'nearer' to the fire. It is smooth, but no 'circle'." else if (given == "some" || given == "only one") "$hot people sweat, where the bench lies 'nearer'. It is smooth, but no 'circle'." else "The ends are '1.5 m' away: just warm. The sides lie 'nearer', so it is no 'circle'.", Grounds.night, light = true, high = 72, pad = {
        if (lit) Go("Go on", show >= 1f, onDone) else Reach { Pick("Nobody will", enabled = marks.isEmpty()) { light() }; Go("Light the fire", marks.isNotEmpty()) { light() } } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "Twelve people on an oval bench round a fire" + if (lit) ". Those on its long sides sweat" else " that is not lit yet" }.fingerFor(lit, onDown = { !lit }, onUp = { at, tapped -> if (tapped) { val p = v.back(at); val i = spots.indices.minBy { spots[it] far p }; if (spots[i] far p < 0.5) mark(i) } })) { val time = t
            camp(k, g, v, time, lit); path.lay(v, edge); drawPath(path, Hue.woodDark, style = k.pen(17f)); drawPath(path, Hue.wood, style = k.pen(13f)); drawPath(path, Hue.woodLight.copy(alpha = 0.5f), style = k.pen(2f))
            if (lit) { val c = v.at(P.O); val e = ease(show); val x = v.at(P.polar(a, turn)); val y = v.at(P.polar(b, turn + 90)); drawLine(Hue.spokeLight, c, mix(c, x, e), 3 * k.d, StrokeCap.Round); drawLine(Hue.hot, c, mix(c, y, e), 3 * k.d, StrokeCap.Round); fire(k, c, 19 * k.d, time) }
            spots.forEachIndexed { i, p -> val on = i in marks; if (on) drawCircle(Hue.hot.copy(alpha = if (lit) 0.35f else 0.8f), 23 * k.d, v.at(p), style = k.pen(3f)); sitter(k, v.at(p), 15 * k.d, p.dir + 180, night.people[i + 5], if (lit && show > 0.35f) Fire.feel(p.len) else null, time + i); if (on && !lit) { val q0 = v.at(p) + Offset(16 * k.d, -18 * k.d); drawCircle(Color.White, 10 * k.d, q0); drop(k, q0 + Offset(0f, 2.5f * k.d), 4 * k.d, -90.0, Hue.hot) } }
            if (lit && show >= 1f) { tag(k, "1.5 m", v.at(P.polar(a * 0.62, turn)), Hue.spoke, 14f); tag(k, "1.2 m", v.at(P.polar(b * 0.64, turn + 90)), Color(0xFFB3261E), 14f) } }
        spots.forEachIndexed { i, p -> QuietSpot("${night.people[i + 5].name} on the bench, place ${i + 1}" + if (i in marks) ", too hot" else "", v.at(p), enabled = !lit) { mark(i) } } } }
