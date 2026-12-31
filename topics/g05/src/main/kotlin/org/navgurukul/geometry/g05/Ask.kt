package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** One question. The answer is then acted out on the picture: the keeper carries the corner, or the lines run on until they meet. */
@Composable
internal fun AskView(stage: Stage, q: Quest, onEnd: (Boolean) -> Unit) = when (q) {
    is OtherCorner -> OtherView(stage, q, onEnd); is EverMeet -> EverView(stage, q, onEnd); is TurnToFit -> TurnView(stage, q, onEnd)
    is EnoughToKnow -> EnoughView(stage, q, onEnd); is Bend -> BendView(stage, q, onEnd); is WhichFleet -> FleetView(stage, q, onEnd) }

/** The scale of a scene: dp, or less when the phone is short. */
@Composable internal fun unit(h: Float, full: Float = 330f) = LocalDensity.current.density * min(1f, h / full)
private fun other(rng: kotlin.random.Random, n: Int, t: Double): List<Pair<P, Double>> = List(n) { i -> P.polar(if (i == 0) 0.0 else -34.0, 90.0) to t + (if (i == 0) 52.0 else -47.0) + rng.nextInt(-6, 7) }

@Composable private fun Typing(typed: String, on: Boolean, done: String, dark: Boolean, extra: (@Composable () -> Unit)? = null, onType: (String) -> Unit, onDone: () -> Unit) { Row2 { Slip(typed); extra?.invoke(); Go(done, on, dark, extra != null, onDone) }; Digits(typed, onType) }

@Composable
private fun OtherView(stage: Stage, q: OtherCorner, onEnd: (Boolean) -> Unit) { val t = q.t.toDouble(); val lie = remember(q) { stage.lie(t) }; val b = lie.b; var typed by remember(q) { mutableStateOf("") }; var said by remember(q) { mutableStateOf<Int?>(null) }; val go = rememberEase(0.0, stage.still, q); val push = rememberEase(1.0, stage.still, q); val sounds = LocalSounds.current; val set = rememberGeo()
    val rays = remember(q) { other(stage.rng, lie.extras + if (q.extra) 1 else 0, b + t) }; remember(q) { stage.asked(); 0 }; val s = said
    val how = when (q.pair) { Pair2.CARRIED -> "The same place at both crossings: carry it along, and it fits."; Pair2.ALTERNATE -> "Carry it along, then push it 'straight through': it fits."; Pair2.COINTERIOR -> "Carried along, it fills one part of a 'straight line': ${q.truth}° is left."
        else -> if (q.from.kind == q.to.kind) "Carry it along, then push it 'straight through': it fits." else "Carried along, it lies 'beside' the one you want: ${q.truth}° is left of 180°." }
    Vale(if (s == null) "How wide is the corner marked '?'" else if (s == q.truth) how else if (s > q.truth) "'$s°' is ${s - q.truth}° too wide for this corner." else "'$s°' leaves ${q.truth - s}° bare in this corner.",
        if (s == null) (if (size(typed) == null && typed.length > 1) "It is less than 180°." else "The arrows promise 'parallel' ${q.skin.lines}.") else if (s == q.truth) null else how, q.skin.ground, q.skin.words, q.skin.glows, pad = {
        if (s == null) Typing(typed, size(typed) != null, "Done", q.skin.dark, onType = { typed = it }) { val v = size(typed)!!; said = v; stage.answered(q, "$v", v == q.truth, look = lie.look(t, more = if (q.extra) 1 else 0), stage = 2, turned = if (q.to == q.from.across) 180.0 else 0.0); if (v == q.truth) sounds.good() else sounds.thud()
            go.walk(1.0, 1000) { if (q.from.ahead != q.to.ahead || q.from.left != q.to.left) push.walk(-1.0, 700) } }
        else { Sum(if (q.from.kind == q.to.kind) "${q.a}° = ${q.truth}°" else "180° − ${q.a}° = ${q.truth}°", dark = q.skin.dark); Go("Go on") { onEnd(s == q.truth) } } }) { w, h -> val u = unit(h.value) * lie.shrink; val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val v = sight(b, -20.0, t, 20.0, t, size, u).near
        val one = if (q.fromFirst) 0 else 1; val lanes = remember(q) { listOf(Lane(-20.0, t, promised = true), Lane(20.0, t, promised = true)) }
        Canvas(Modifier.fillMaxSize().semantics { shows(q) }) { if (s != null && s != q.truth) { val e = v.plot(size).at(P.polar(lanes[1 - one].s, b)); val from = b + q.to.from(t); val by = q.to.by(t); fan(e, from, min(s.toDouble(), by), 66 * u, 0, u, Dawn.gap, 0.8f, false); bare(e, from + min(s.toDouble(), by), abs(by - s), 66 * u, u) }
            land(q.skin, v, b, lanes, listOf(Lamp(one, q.from, "${q.a}°"), Lamp(1 - one, q.to, if (s == null) "?" else "${q.truth}°", ask = s == null)), u, set, others = rays)
            if (s != null) { val p = v.plot(size); val a = p.at(P.polar(lanes[one].s, b)); val e = p.at(P.polar(lanes[1 - one].s, b))
                carried(mix(a, e, go.f), b, q.from, t, u, if (q.from.ahead != q.to.ahead) push.f else 1f, if (q.from.left != q.to.left) push.f else 1f) } } } }

@Composable
private fun EverView(stage: Stage, q0: EverMeet, onEnd: (Boolean) -> Unit) { val lie = remember(q0) { stage.lie(q0.t1.toDouble(), q0.t2.toDouble()) }; val b = lie.b; val q = remember(q0) { q0.copy(bearing = b) }; var said by remember(q0) { mutableStateOf<String?>(null) }; val go = rememberEase(0.0, stage.still, q0); val z = rememberEase(0.0, stage.still, q0); val sounds = LocalSounds.current; val set = rememberGeo(); remember(q0) { stage.asked(); 0 }
    val t1 = q.t1.toDouble(); val t2 = q.t2.toDouble(); val m = meeting(t1, t2); val right = said == q.answer; val off = abs(q.t1 - q.t2)
    fun tell(x: String) { said = x; stage.answered(q, x, guess = 0.5, look = lie.look(t1, t2, marked = false), stage = 3, turned = 0.0); if (x == q.answer) sounds.good() else sounds.thud(); go.walk(1.0, 1100) { z.walk(1.0, 1900) } }
    Vale(if (said == null) "Will these two ${q.skin.lines} 'ever' meet, however far they run?" else if (m == null) "Carried along, the first corner 'fits' again, so they 'never' meet." else "Carried along, the first corner is $off° ${if (q.spare > 0) "too wide" else "too narrow"}, so they 'meet'.",
        if (said == null) "Nobody promised it, so use the two corners." else if (right) (if (m != null) "${q.skin.away(m.out)} out, at a corner of $off°." else "The gap stays the same all the way.") else if (m == null) "To meet, one of them would have to turn." else "At the other corner, 'never' needs ${corner(q.p2, q.t1)}°.", q.skin.ground, q.skin.words, q.skin.glows, pad = {
        if (said == null) Row2(gap = 12.dp0) { Card("They never meet", size = 18f) { tell(EverMeet.NEVER) }; Card("They meet", size = 18f) { tell(EverMeet.MEET) } } else Go("Go on", !z.busy) { onEnd(right) } }) { w, h -> val u = unit(h.value) * lie.shrink; val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val si = remember(q, size) { sight(b, -20.0, t1, 20.0, t2, size, u) }
        Canvas(Modifier.fillMaxSize().semantics { shows(q) }) { val v = si.at(z.f); val run = if (go.f < 1f) null else 1f; fun piece(l: Int) = if (run == null) l * 1f else null
            val thin = 1 - 0.5f * z.f; val show = (1 - 2 * z.f).coerceIn(0f, 1f)
            land(q.skin, v, b, listOf(Lane(-20.0, t1, piece(q.long1), piece(q.long1)), Lane(20.0, t2, piece(q.long2), piece(q.long2))), listOf(Lamp(0, q.p1, "${q.c1}°"), Lamp(1, q.p2, "${q.c2}°")), u, set, thin, show)
            if (said != null && show > 0) { val p = v.plot(size); val a = p.at(P.polar(-20.0, b)); val e = p.at(P.polar(20.0, b)); if (go.f > 0.95f) bare(e, b + t1 + if (q.p1.left) 0.0 else 180.0, t2 - t1, 82 * u, u, show); carried(mix(a, e, go.f), b, q.p1, t1, u, alpha = show) }
            verdict(q.skin, si, v, b, -20.0, t1, 20.0, t2, u, set, ramp(z.f, 0.8f, 1f)) } } }
/** A line turned right round is the same line again. */
private fun wrap(t: Double) = t.mod(180.0).coerceIn(0.5, 179.5)
private val Int.dp0 get() = androidx.compose.ui.unit.Dp(this.toFloat())

@Composable
private fun TurnView(stage: Stage, q: TurnToFit, onEnd: (Boolean) -> Unit) { val t1 = q.t1.toDouble(); val t2 = q.t2.toDouble(); val lie = remember(q) { stage.lie(t1, t2) }; val b = lie.b; var typed by remember(q) { mutableStateOf("") }; var said by remember(q) { mutableStateOf<Int?>(null) }; val turn = rememberEase(0.0, stage.still, q); val z = rememberEase(0.0, stage.still, q); val sounds = LocalSounds.current; val set = rememberGeo(); remember(q) { stage.asked(); 0 }
    val s = said; val left = if (s == null) 0 else q.turn - s; val end = t2 + (s ?: 0); val shown = wrap(end); val fine = s == q.turn; val need = corner(q.p2, q.t1)
    fun tell(by: Int) { said = by; stage.answered(q, q.say(by), by == q.turn, look = lie.look(t1, t2, marked = false), stage = 3, turned = 0.0); if (by == q.turn) sounds.good() else sounds.thud(); turn.walk(by.toDouble(), 1000) { z.walk(1.0, 1700) } }
    Vale(if (s == null) "What is the smallest turn that makes them 'never' meet?" else if (fine) "Turned ${abs(q.turn)}°, its corner is $need°. Now they 'never' meet." else if (left % 180 == 0) "Now they 'never' meet, but ${abs(q.turn)}° the other way is a smaller turn." else "After that turn they still 'meet', at a corner of ${neat(meeting(t1, shown)!!.deg)}°.",
        if (s == null) "The glowing ${q.skin.line} turns${if (q.way) ", left or right" else " at the ${q.skin.cross}"}." else if (fine || left % 180 == 0) null else "It needs a turn of ${abs(q.turn)}° ${if (q.turn > 0) "left" else "right"}, to $need°.", q.skin.ground, q.skin.words, q.skin.glows, pad = {
        val v = size(typed)
        if (s == null) { if (q.way) { Row2 { Slip(typed); Go("↺ Left", v != null, q.skin.dark, small = true) { tell(v!!) }; Go("Right ↻", v != null, q.skin.dark, small = true) { tell(-v!!) } }; Digits(typed) { typed = it } } else Typing(typed, v != null, "Turn it", q.skin.dark, onType = { typed = it }) { tell(if (q.turn > 0) v!! else -v!!) } }
        else Go("Go on", !z.busy) { onEnd(fine) } }) { w, h -> val u = unit(h.value) * lie.shrink; val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val si = remember(q, size, s) { sight(b, -20.0, t1, 20.0, shown, size, u) }
        Canvas(Modifier.fillMaxSize().semantics { shows(q) }) { val v = si.at(z.f); val now = t2 + turn.at; val show = (1 - 2 * z.f).coerceIn(0f, 1f); val c = v.plot(size).at(P.polar(20.0, b))
            if (s != null && show > 0) for (k in 0..1) { val d = ray(b + t2 + 180 * k); drawLine(q.skin.words.copy(alpha = 0.45f * show), c, c + d * (130 * u), 2 * u, StrokeCap.Round, dashes(5 * u, 6 * u)) }
            land(q.skin, v, b, listOf(Lane(-20.0, t1), Lane(20.0, now, lit = if (s == null) 0.8f else 0f)), if (s == null) listOf(Lamp(0, q.p1, "${q.c1}°"), Lamp(1, q.p2, "${q.c2}°")) else listOf(Lamp(0, q.p1, "${q.c1}°"), Lamp(1, q.p2, "${corner(q.p2, shown.toInt())}°")), u, set, 1 - 0.5f * z.f, show)
            verdict(q.skin, si, v, b, -20.0, t1, 20.0, shown, u, set, ramp(z.f, 0.8f, 1f)) } } }

@Composable
private fun EnoughView(stage: Stage, q: EnoughToKnow, onEnd: (Boolean) -> Unit) { val t = reading(q.from, q.a).toDouble(); val t2 = q.t2.toDouble(); val lie = remember(q) { stage.lie(t, t2) }; val b = lie.b; var typed by remember(q) { mutableStateOf("") }; var said by remember(q) { mutableStateOf<String?>(null) }; val go = rememberEase(0.0, stage.still, q); val push = rememberEase(1.0, stage.still, q); val swing = rememberEase(0.0, stage.still, q); val sounds = LocalSounds.current; val set = rememberGeo(); remember(q) { stage.asked(); 0 }
    val right = said == q.answer
    fun tell(x: String) { said = x; stage.answered(q, x, look = lie.look(t, t2, marked = q.marks), stage = 3, turned = 0.0); if (x == q.answer) sounds.good() else sounds.thud(); if (q.known) go.walk(1.0, if (q.same) 10 else 1000) { push.walk(-1.0, 700) } else swing.walk(1.0, 2600) }
    val why = if (!q.known) "No arrows, no promise: that ${q.skin.line} can turn while ${q.a}° stays." else if (q.same) "Two straight lines cross there: one corner settles all four." else "The arrows promise 'parallel', so carry the corner along."
    Vale(if (said == null) "How wide is the corner marked '?'" else if (q.known) (if (right) "It is ${q.worked}°, and you 'can' tell." else if (said == EnoughToKnow.CANT) "You 'can' tell: it is ${q.worked}°." else "'$said°' does not fit there: it is ${q.worked}°.") else if (right) "Right: nobody 'can' tell." else "'$said°' is only one size it could have.", if (said == null) "Only ${q.skin.lines} with arrows are promised to be 'parallel'." else why, q.skin.ground, q.skin.words, q.skin.glows, pad = {
        if (said == null) Typing(typed, size(typed) != null, "Done", q.skin.dark, extra = { Card("Can't tell") { tell(EnoughToKnow.CANT) } }, onType = { typed = it }) { tell("${size(typed)}") } else Go("Go on") { onEnd(right) } }) { w, h -> val u = unit(h.value) * lie.shrink; val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val v = sight(b, -20.0, t, 20.0, t2, size, u).near
        Canvas(Modifier.fillMaxSize().semantics { shows(q) }) { val now = t2 + 15 * sin(swing.at * 2 * Math.PI) * (if (q.known) 0 else 1) + if (!q.known) 6 * swing.at else 0.0; val e = if (q.same) 0 else 1
            land(q.skin, v, b, listOf(Lane(-20.0, t, promised = q.marks), Lane(20.0, now, promised = q.marks)), listOf(Lamp(0, q.from, "${q.a}°"), Lamp(e, q.to, if (said == null || !q.known) "?" else "${q.worked}°", ask = said == null || !q.known)), u, set)
            if (said != null && q.known) { val p = v.plot(size); carried(mix(p.at(P.polar(-20.0, b)), p.at(P.polar(if (q.same) -20.0 else 20.0, b)), go.f), b, q.from, t, u, if (q.from.ahead != q.to.ahead) push.f else 1f, if (q.from.left != q.to.left) push.f else 1f) } } } }

/** Two parallel lines with a path between them that bends once. [d] is the way the lines run; the path leaves the lower one at [p] and meets the upper one at [q]. */
internal class Elbow(val p: Int, val q: Int, val d: Double, val size: Size, u: Float) { private val gap = min(190 * u, size.height * 0.62f); private val mid = Offset(size.width / 2, size.height / 2)
    val n = ray(d + 90); private val l1 = gap * 0.5f / sin(p * RADF); private val l2 = gap * 0.5f / sin(q * RADF); private val e = ray(d)
    private val shift = e * (-(l1 * kotlin.math.cos(p * RADF) + l2 * kotlin.math.cos(q * RADF)) / 4 + 10 * u)
    val bend = mid - shift; val low = bend - ray(d + p) * l1; val high = bend + ray(d + 180 - q) * l2
    fun line(sc: DrawScope, at: Offset, color: Color, w: Float, dash: Boolean = false, upTo: Float = 1f, toLeft: Boolean = true) = with(sc) { within(at, e)?.let { (a, b) -> val s = if (toLeft) a else 0f; drawLine(color, at + e * (s * upTo), at + e * (b * upTo), w, StrokeCap.Round, if (dash) dashes(9 * density, 8 * density) else null) } } }

@Composable
private fun BendView(stage: Stage, q: Bend, onEnd: (Boolean) -> Unit) { val d = remember(q) { val z = stage.pose(); val r = z.pose(listOf(P(0, 0), P(3, 0)), stage.rng, closed = false).let { (it[1] - it[0]).dir }.let { if (it > 90 && it < 270) it - 180 else if (it >= 270) it - 360 else it }; r.coerceIn(-38.0, 38.0) + if (stage.rng.nextBoolean()) 180 else 0 }; var typed by remember(q) { mutableStateOf("") }; var said by remember(q) { mutableStateOf<Int?>(null) }; val grow = rememberEase(if (q.lineGiven) 1.0 else 0.0, stage.still, q); val sounds = LocalSounds.current; val set = rememberGeo(); remember(q) { stage.asked(); 0 }; val s = said
    val skin = q.skin; Vale(if (s == null) "How wide is the corner marked '?'" else if (s == q.truth) "One more parallel line cuts the bend in two: ${q.p}° and ${q.q}°." else if (s > q.truth) "'$s°' is ${s - q.truth}° too wide there." else "'$s°' leaves ${q.truth - s}° bare there.", if (s == null) "A path bends between two parallel ${skin.lines}." else if (s == q.truth) null else "The line through the bend cuts it into ${q.p}° and ${q.q}°.", skin.ground, skin.words, skin.glows, pad = {
        if (s == null) Typing(typed, size(typed) != null, "Done", q.skin.dark, onType = { typed = it }) { val v = size(typed)!!; said = v; stage.answered(q, "$v", v == q.truth, look = org.navgurukul.geometry.core.learn.Look.of(listOf(P.O, P.polar(3.0, d)), closed = false, others = 2), stage = 3, turned = 0.0); if (v == q.truth) sounds.good() else sounds.thud(); grow.walk(1.0, 1200) }
        else { Sum(if (q.findQ) "${q.bend}° − ${q.p}° = ${q.q}°" else "${q.p}° + ${q.q}° = ${q.bend}°", dark = skin.dark); Go("Go on") { onEnd(s == q.truth) } } }) { w, h -> val u = unit(h.value); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val e = remember(q, size) { Elbow(q.p, q.q, d, size, u) }
        Canvas(Modifier.fillMaxSize().semantics { shows(q) }) { elbow(e, skin, u, set, grow.f, if (q.findQ && s == null) "?" else "${q.q}°", if (!q.findQ && s == null) "?" else if (s == null) "${q.bend}°" else "", s != null) } } }

/** The picture of a bend, with the third line grown as far as [grow]. Empty [whole] shows its two parts instead. */
internal fun DrawScope.elbow(e: Elbow, skin: Skin, u: Float, set: GeoSetter, grow: Float, atHigh: String, whole: String, parts: Boolean) { val d = e.d; val white = Color.White; val ink = Dawn.ink
    fan(e.low, d, e.p.toDouble(), 46 * u, 0, u, if (skin.dark) Color(0xFFFFE08A) else Dawn.one, stripes = false); fan(e.high, d, -e.q.toDouble(), 46 * u, 1, u, if (skin.dark) Color(0xFFFFB59E) else Dawn.two)
    if (parts) { fan(e.bend, d + 180, e.p.toDouble(), 46 * u, 0, u, if (skin.dark) Color(0xFFFFE08A) else Dawn.one, grow, false); fan(e.bend, d + 180, -e.q.toDouble(), 46 * u, 1, u, if (skin.dark) Color(0xFFFFB59E) else Dawn.two, grow) } else fan(e.bend, d + 180 - e.q, (e.p + e.q).toDouble(), 40 * u, 0, u, Dawn.gap, stripes = false)
    lane(skin, e.low, d, u); lane(skin, e.high, d, u); val path = shaped { moveTo(e.low.x, e.low.y); lineTo(e.bend.x, e.bend.y); lineTo(e.high.x, e.high.y) }; drawPath(path, white, style = Stroke(9 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, Color(0xFF6B4BA8), style = Stroke(5 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (grow > 0f) e.line(this, e.bend, if (skin.dark) white else ink, 2.6f * u, true, grow)
    for (c in listOf(e.low, e.high)) promise(perch(c, d, -52 * u, u), d, u, skin)
    fun tag(t: String, at: Offset, dir: Double, deg: Double, k: Int) = plate(set, t, at + ray(dir) * seat(deg, u, 25f, 54f, 104f), 19f, if (t == "?") white else if (k == 0) Color(0xFFE4F6F4) else Color(0xFFFFE9DF), if (t == "?") Dawn.gap else Dawn.kind(k), if (t == "?") Dawn.gap else ink)
    tag("${e.p}°", e.low, d + e.p / 2.0, e.p.toDouble(), 0); tag(atHigh, e.high, d - e.q / 2.0, e.q.toDouble(), 1)
    if (parts && grow > 0.6f) { tag("${e.p}°", e.bend, d + 180 + e.p / 2.0, e.p.toDouble(), 0); tag("${e.q}°", e.bend, d + 180 - e.q / 2.0, e.q.toDouble(), 1) } else if (whole.isNotEmpty()) plate(set, whole, e.bend + ray(d + 180 + (e.p - e.q) / 2.0) * seat((e.p + e.q).toDouble(), u, 25f, 62f, 100f), 19f, white, if (whole == "?") Dawn.gap else Color(0xFF6B4BA8), if (whole == "?") Dawn.gap else ink) }
