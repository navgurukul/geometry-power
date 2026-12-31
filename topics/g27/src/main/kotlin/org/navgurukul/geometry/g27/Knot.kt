package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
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
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Way 1. A dig: one piece of a plate lies in dark soil. A thread is pushed over its rim, and its knot walks straight home.

private enum class Step { BET, PUSH, ON, SWING, ROW, PIN, RING, FLAG, SLIDE, STICK, PULL, LONG, NAME }
/** The plate of this scene: 26 cm wide. All lengths in cm, the centre at (0, 0). */
private const val R = 13.0
private const val IN = 5.0; private const val OUT = 12.873

/** A plate lying in a scene of [size]: as big as fits, and not in the middle of the screen, where anyone would guess its centre to be. */
internal class Lie(size: Size, d: Float, ox: Double, oy: Double, most: Float = 11.6f, edge: Float = 22f) { val u = min(most * d, min(size.width - 2 * edge * d, size.height - 2 * edge * d) / 26f)
    val v = V(Offset(size.width / 2 + (ox * max(0f, size.width / 2 - 13 * u - 13 * d)).toFloat(), size.height / 2 + (oy * min(58 * d, max(0f, size.height / 2 - 13 * u - 13 * d))).toFloat()), u); val plate = V(v.o, u * 13f) }

@Composable
internal fun KnotWay(stage: Stage) { val deep = stage.depth; var ask by remember { mutableStateOf<Look?>(null) }
    if (ask != null) { val q = remember { Make.of(stage.rng, if (deep <= 1) Make.PIN else if (deep == 2) Make.HALVES else Make.MANY, stage.world, stage.level()) }
        AskView(stage, q) { stage.done(Keepsake(if (deep <= 1) "Go out from the middle of a thread, square-on. That line runs through the centre. Two such lines find it." else "The square-on line from a chord's middle runs through the centre. Two such lines find it, so three places not in a row fix one circle.",
            if (deep <= 1) "" else "OM ⟂ AB, so AM = MB", if (deep <= 2) "Two threads on one piece of a plate gave back all 26 cm of it." else "Three chips gave back a plate 26 cm wide. In a row they gave none.")) } }
    else Dug(stage) { ask = it } }

@Composable
private fun Dug(stage: Stage, onDone: (Look) -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val deep = stage.depth; val chips = deep >= 3
    // How the piece lies comes from the learner's own eye; where the plate lies is chance.
    val m = remember { val look = stage.pose(); val f = look.posing(listOf(P(-1.0, 0.0), P(1.0, 0.0), P(0.0, 0.7)), stage.rng); (f(P(0, 1)) - f(P.O)).dir }; val side = remember { if (stage.rng.nextBoolean()) 1 else -1 }; val ox = remember { stage.rng.nextDouble(0.35, 1.0) * if (stage.rng.nextBoolean()) 1 else -1 }; val oy = remember { stage.rng.nextDouble(0.4, 1.0) * if (stage.rng.nextBoolean()) 1 else -1 }
    val piece = remember { Sherd(m - 70, 140.0, seed = 4) }; val out = remember { P.polar(1.0, m) }
    // The threads whose knots lead home. The first is pushed; the second sits by a broken end. With chips, both are tied between chips.
    val dirs = remember { if (chips) listOf(m + 33.7, m - 33.7) else listOf(m, m + 45.0 * side) }; val spans = if (chips) listOf(33.69, 33.69) else listOf(67.38, 25.0)
    var step by remember { mutableStateOf(if (chips) Step.ROW else Step.BET) }
    var flag by remember { mutableStateOf<P?>(null) }; var far by remember { mutableDoubleStateOf(IN) }; var low by remember { mutableDoubleStateOf(IN) }; var high by remember { mutableDoubleStateOf(IN) }; var held by remember { mutableStateOf(false) }; var tip by remember { mutableDoubleStateOf(IN) }
    val turns = remember { mutableStateOf(listOf(if (chips) -30.0 else 0.0, 35.0)) }; var pushed by remember { mutableStateOf(false) }; var off by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(false) }; val go by rememberRun(if (pushed) turns else null, stage.still, 700)
    var pin by remember { mutableStateOf<P?>(null) }; var swept by remember { mutableDoubleStateOf(0.0) }; var at by remember { mutableDoubleStateOf(0.0) }; var ghost by remember { mutableStateOf(false) }
    var gap by remember { mutableDoubleStateOf(8.0) }; var wheel by remember { mutableDoubleStateOf(m) }; var round by remember { mutableDoubleStateOf(0.0) }; var ring by remember { mutableDoubleStateOf(12.0) }; var moved by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Double?>(null) }
    var last by remember { mutableDoubleStateOf(0.0) }; var pull by remember { mutableFloatStateOf(0f) }; var picked by remember { mutableIntStateOf(0) }
    val t by rememberFrames(!stage.still, awake) { dt -> if (pull > 0f) { pull *= exp(-7f * dt); if (pull < 0.02f) pull = 0f } }
    val lit = abs(turns.value[1]) <= 2.0; val chalked by rememberRun(if (step == Step.PIN || step.ordinal > Step.PIN.ordinal) piece else null, stage.still, 900)
    val whole by rememberRun(if (step.ordinal > Step.RING.ordinal) out else null, stage.still, 900)

    fun shift(by: Double) { far = (far + by).coerceIn(IN, OUT); low = min(low, far); high = max(high, far) }
    fun turn(i: Int, by: Double) { turns.value = turns.value.toMutableList().also { it[i] = lean(0.0, it[i] + by) }; off = false; pushed = false; if (abs(turns.value[i]) <= 2.0) buzz() }
    fun note(long: Double) = sound.note(150.0 + 2600 / long, 320, 0.25f)
    fun test() { if (!tried) { stage.estimated(Sense.ANGLE, 90 - abs(turns.value[1]), 90.0); tried = true }; pushed = true; note(Rim.thread(R, 12.6)); if (lit) { turns.value = listOf(0.0, 0.0) } else off = true }
    fun tapPin(p: P, slack: Double) { val hit = p.len <= slack; pin = if (hit) P.O else p; if (hit) { sound.good(); step = Step.RING } else sound.thud() }
    fun sweep(by: Double) { val before = swept; at = (at + by).coerceIn(0.0, if (chips) 360.0 else 220.0); swept = max(swept, at); if ((swept / 20).toInt() > (before / 20).toInt()) sound.pop(); if (swept >= if (chips) 352.0 else 214.0) { swept = if (chips) 360.0 else 220.0; sound.good(); step = if (chips) Step.SLIDE else Step.FLAG } }
    fun roll(by: Double) { val b = by.coerceIn(-60.0, 60.0); wheel += b; round += abs(b); if ((round / 40).toInt() > ((round - abs(b)) / 40).toInt()) sound.pop() }
    // The finger's own place is kept apart from the chip's, or a slow finger could never pull it out of the row again.
    var slack by remember { mutableDoubleStateOf(8.0) }
    fun squeeze(to: Double) { slack = to.coerceIn(0.0, 8.0); gap = if (slack < 0.22) 0.0 else slack }
    /** Which way a ring was set from the one that the shorter stick drew. */
    fun way(r: Double) = if (r < 11.8) "nearer" else if (r > 12.2) "farther" else "the same"
    val stick = if (step == Step.LONG) 24.0 else 10.0; val outBy = Rim.out(R, stick)

    val words = when (step) {
        Step.BET -> if (flag == null) "Here is one piece of an old plate. Tap where the 'centre' of the whole plate was." else "Your flag is in. Move it if you like."
        Step.PUSH -> if (high - low < 1.5) "This thread has a 'knot' at its middle. Push it outwards, and watch where the knot goes." else if (high - low < 5.0) "Both parts of the thread stay 'equal'. Go on." else "Straight! And 'square-on' to the thread, all the way."
        Step.ON -> if (tip > -3.0) "Take the knot's line on, through the 'soil'." else if (deep <= 1) "The rim is the same on both sides, so the 'centre' of the plate lies on this line. But where?" else "The 'centre' is somewhere on this line. One line can't say where."
        Step.SWING -> if (off) "The knot left your line. Swing the line to where the chalk goes." else if (pushed && lit) "That's its way: 'halfway' and 'square-on'." else if (deep <= 1) "'Which way' will this knot go? Swing the line there, then push." else "This thread is too short to show you. Swing the line to 'where' its knot will go, then push."
        Step.ROW -> if (turns.value.all { abs(it) <= 2.0 }) "Both lines are 'halfway' and 'square-on'." else "Three chips of one plate, and two threads. From each 'knot', swing the line that leads to the 'centre'."
        Step.PIN -> if (pin == null) "The two lines cross in one 'place'. Tap it, to pin a string there." else "From there the ring leaves the rim. Where is every bit of rim 'equally far'?"
        Step.RING -> if (chips) "Pull the string round, through all three chips." else "Pull the string round. It runs along the rim, and on through the 'soil'."
        Step.FLAG -> if (ghost) flag!!.len.let { if (it < 0.8) "Your flag was nearly there: ${nice(it)} cm off." else "Your flag was '${nice(it)} cm' off. Its ring leaves the rim." } else "There it is: 13 cm from the 'centre' all round. The plate was '26 cm wide'."
        Step.SLIDE -> if (gap > 7.9) "One plate, 26 cm wide. Now push the middle chip in, towards the line of the 'other two'." else if (gap > 0) "Same two chips, and a plate '${Rim.width(24.0, gap).let { if (it < 100) nice(it, 0) + " cm" else nice(it / 100) + " m" }} wide'." else "In a row! The two lines never meet, so there is 'no' centre, and no plate."
        Step.STICK -> if (round < 300) "Wheel this 10 cm stick round the rim. What does its 'middle' draw?" else "A ring! 'Equal' sticks lie equally far from the centre, whichever way they point."
        Step.PULL -> "A longer stick next, 24 cm. Pull the ring to where 'its' middle will run."
        Step.LONG -> if (round < 300) "Wheel it round." else if (way(said ?: 0.0) == "nearer") "Yes, further in. The 'longer' stick lies nearer the centre: 5 cm." else "The 'longer' stick lies 'nearer' the centre: 5 cm out, not 12."
        Step.NAME -> "A line from rim to rim is a 'chord'. Square-on through its middle: that way lies the 'centre', always." }
    val steer = step == Step.SWING || step == Step.ROW
    Place(words, { Soil() }, light = true, high = 126, pad = { when (step) {
        Step.BET -> Go("Now show me", flag != null) { stage.estimated(Sense.LENGTH, (flag!! far (out * R)), R); step = Step.PUSH }
        Step.PUSH -> { Reach { Pick("Pull", enabled = far > IN + 1e-6) { shift(-1.0) }; Pick("Push", enabled = far < OUT - 1e-6) { shift(1.0); note(Rim.thread(R, far)) } }; Go("Take its line on", high - low >= 5.0) { tip = low; step = Step.ON } }
        Step.ON -> if (tip > -3.0) Pick("Draw on") { tip -= 2.6; sound.pop(); if (tip <= -3.0) tip = -11.5 } else Go("Another thread") { sound.pop(); step = Step.SWING }
        Step.SWING, Step.ROW -> if (step == Step.SWING && pushed && lit) Go("Draw it on") { step = Step.PIN } else { Reach { Pick("↺", says = "Turn the line left") { turn(picked.takeIf { chips } ?: 1, 5.0) }; if (chips) Pick("Other line") { picked = 1 - picked }; Pick("↻", says = "Turn the line right") { turn(picked.takeIf { chips } ?: 1, -5.0) } }
            if (chips) Go("Draw them on", turns.value.all { abs(it) <= 2.0 }) { turns.value = listOf(0.0, 0.0); step = Step.PIN } else Go("Push the knot", !pushed || off || lit) { test() } }
        Step.PIN -> {}
        Step.RING -> Pick("Pull it on") { sweep(40.0) }
        Step.FLAG -> { Pick(if (ghost) "Hide my flag" else "Try my flag", on = ghost) { ghost = !ghost }; Go("Go on") { if (deep <= 1) onDone(lies(piece)) else { round = 0.0; step = Step.STICK } } }
        Step.SLIDE -> { Reach { Pick("Push it in", enabled = gap > 0) { squeeze(if (gap > 1.01) Math.ceil(gap - 1.001) else gap / 2 - 0.1) }; Pick("Pull it out", enabled = gap < 8) { squeeze(min(8.0, Math.floor(gap + 1.001))) } }; Go("Go on", gap == 0.0) { round = 0.0; squeeze(8.0); step = Step.STICK } }
        Step.STICK -> { if (round < 300) Pick("Wheel it") { roll(45.0) }; Go("Go on", round >= 300) { step = Step.PULL } }
        Step.PULL -> { Reach { Pick("Smaller ring") { moved = true; ring = max(1.0, ring - 1) }; Pick("Bigger ring") { moved = true; ring = min(12.9, ring + 1) } }; Go("There", moved) { said = ring; stage.answered(Make.scene(Make.NEARER, 0.25, "nearer", mapOf(Bug.FAR to "farther")), way(ring), guess = 0.5, stage = 2); round = 0.0; step = Step.LONG } }
        Step.LONG -> { if (round < 300) Pick("Wheel it") { roll(45.0) }; Go("Go on", round >= 300) { step = Step.NAME } }
        Step.NAME -> { Reach { Sum("AM = MB"); Sum("OM ⟂ AB"); if (deep >= 3 && stage.knows("g22")) Sum("OA² = OM² + AM²") }; Go("Go on") { onDone(lies(piece)) } } } }) {
        val size = constraints.box(); val lie = remember(size) { Lie(size, k.d, ox, oy) }; val v = lie.v; val d = k.d
        val knots = dirs.mapIndexed { i, a -> P.polar(R * kotlin.math.cos(spans[i] * Math.PI / 180), a) }
        fun ang(q: Offset, c: P = P.O) = (v.back(q) - c).dir
        Canvas(Modifier.fillMaxSize().testTag("dig").wakes(awake).semantics { contentDescription = if (chips) "Three chips of a plate in the soil" else "One piece of a plate in the soil" }.fingerFor(step, onDown = { q -> val p = v.back(q); held = when (step) {
                Step.BET -> { flag = p; true }; Step.PUSH -> (p far (out * far)) * v.u < 74 * d || abs((p dot out) - far) * v.u < 34 * d; Step.ON -> tip > -3.0 && near(q, v.at(out * tip), 64 * d)
                Step.SWING -> !(pushed && lit); Step.ROW -> { picked = if ((p far knots[0]) <= (p far knots[1])) 0 else 1; true }; Step.PIN -> true; Step.RING -> true; Step.SLIDE -> near(q, v.at(out * (5 + gap)), 60 * d); Step.STICK, Step.LONG -> true; Step.PULL -> true; else -> false }
                last = ang(q); if (steer) last = ang(q, knots[if (chips) picked else 1]); held },
            onMove = { q, by -> val p = v.back(q); when (step) { Step.BET -> flag = p; Step.PUSH -> shift(((by.x / v.u) * out.x - (by.y / v.u) * out.y)); Step.ON -> tip = min(tip, max(-11.5, p dot out))
                Step.SWING, Step.ROW -> { val i = if (chips) picked else 1; if ((p far knots[i]) * v.u > 20 * d) { val a = ang(q, knots[i]); turn(i, lean(last, a)); last = a } }
                Step.RING -> { val a = ang(q); if (p.len > 2) { sweep(swing(last, a)); last = a } }; Step.SLIDE -> squeeze(slack + ((by.x / v.u) * out.x - (by.y / v.u) * out.y)); Step.STICK, Step.LONG -> { val a = ang(q); if (p.len > 1.5) { roll(swing(last, a)); last = a } }
                Step.PULL -> { moved = true; ring = p.len.coerceIn(1.0, 12.9) }; else -> Unit } },
            onUp = { q, tapped -> if (step == Step.PUSH && held && !tapped) { pull = 1f; note(Rim.thread(R, far)) }; if (step == Step.ON && tip <= -3.0) tip = -11.5; if (step == Step.PIN) tapPin(v.back(q), 30 * d / v.u.toDouble()); held = false })) {
            val o = v.o; val dim = if (stage.still) 0.6f else 0.5f + 0.5f * sin(t * 3.2f)
            if (step == Step.SLIDE) { slide(k, v, m, gap); return@Canvas }
            // What lies under the soil comes out where the string has passed.
            if (step.ordinal >= Step.RING.ordinal) { val from = if (chips) 0.0 else m + 70; if (whole >= 1f || swept >= 359) pit(k, lie.plate, 0.0, 360.0) else if (swept > 0.5) pit(k, lie.plate, from, swept); if (whole > 0f) { if (whole < 1f && swept < 359) pit(k, lie.plate, m + 70, 220 + 140.0 * whole) }
                if (swept > 0.5) seams2(k, lie.plate, m, from, if (step == Step.RING) swept else 360.0) }
            if (!chips && whole < 1f) sherd(k, lie.plate, piece) else if (chips && step.ordinal <= Step.RING.ordinal) for (a in listOf(m - 67.38, m, m + 67.38)) chip(k, v, a, R)
            when (step) { Step.BET -> flag?.let { flag(k, v.at(it)) }
                Step.PUSH, Step.ON -> { chalk(k, v.at(out * low), v.at(out * high)); if (step == Step.ON) { chalk(k, v.at(out * low), v.at(out * tip)); if (tip > -3) handle(k, v.at(out * tip), m + 180, dim) }; val w = Rim.reach(R, far); val a = v.at(P.polar(R, m + w)); val b = v.at(P.polar(R, m - w)); val x = v.at(out * far)
                    if (high - low >= 5.0) squareMark(k, x, m + 90); if (pull > 0f) twang(k, a, b, pull * 7 * d * sin(t * 70f)) else thread(k, a, b); clip(k, a); clip(k, b); if (step == Step.PUSH) { val c = R * sin(w * Math.PI / 180); parts(k, a, x, b, nice(c), nice(c), o, true); if (high - low < 5 && !held) arrowOut(k, x, m, dim) }; knot(k, x, held, if (step == Step.PUSH) dim else 0f) }
                Step.SWING, Step.ROW, Step.PIN, Step.RING -> { val lines = step.ordinal >= Step.PIN.ordinal; for (i in 0..1) { val a0 = dirs[i]; val x0 = knots[i]; val u = P.polar(1.0, a0)
                        if (i == 0 && !chips) { chalk(k, v.at(u * high), v.at(u * -11.5)); continue }
                        val mv = if (i == 1 && !chips) (OUT - x0.len) * (if (pushed) go else if (off) 1f else 0f) else 0.0; val x = u * (x0.len + mv); val w = Rim.reach(R, x.len); val a = v.at(P.polar(R, a0 + w)); val b = v.at(P.polar(R, a0 - w))
                        if (lines) chalk(k, v.at(u * (if (chips) x0.len else OUT)), v.at(u * (x0.len - (x0.len + 11.5) * chalked))) else { val s = P.polar(1.0, a0 + turns.value[i]); chalk(k, v.at(x0 + s * 3.4), v.at(x0 - s * (if (chips) 20.0 else 9.0)), 2.6f, if (chips && picked != i) Hue.chalk.copy(alpha = 0.55f) else if (off) Hue.threadLight else Hue.chalk); if (pushed && !chips) chalk(k, v.at(x0), v.at(x), 4.5f, Hue.gold) }
                        if (abs(turns.value[i]) <= 2.0) squareMark(k, v.at(x), a0 + 90); thread(k, a, b); clip(k, a, 5.5f); clip(k, b, 5.5f); val c = R * sin(w * Math.PI / 180); if (!lines) parts(k, a, v.at(x), b, nice(c), nice(c), v.at(x) + (v.at(x) - o), true, 13f); knot(k, v.at(x), hint = if (!lines && (!chips || picked == i)) dim else 0f) }
                    if (lines && chalked > 0.6f && pin == null) drawCircle(Hue.gold.copy(alpha = 0.35f + 0.3f * dim), 17 * d, o, style = k.pen(2.5f))
                    pin?.let { if (step == Step.PIN) { val r = it far (out * R); drawCircle(Hue.threadLight, v.px(r), v.at(it), style = k.dashed(2.4f)); home(k, v.at(it), color = Hue.threadLight) } }
                    if (step == Step.RING) { val a = (if (chips) 0.0 else m + 70) + at; val e = v.at(P.polar(R, a)); bow(o, v.px(R), if (chips) 0.0 else m - 70, (if (chips) 0.0 else 140.0) + swept, Hue.rimLight, k.pen(4f)); drawLine(Hue.cream, o, e, 2.2f * d, StrokeCap.Round); crumbs(k, e, a, swept); handle(k, e, a + 90, dim); home(k, o) } }
                Step.FLAG -> { home(k, o); flag?.let { f -> val fa = v.at(f); flag(k, fa); if (ghost) { drawCircle(Hue.threadLight, v.px(f far (out * R)), fa, style = k.dashed(2.6f)) } }; val e = v.at(P.polar(R, m + 200)); drawLine(Hue.cream, o, e, 2.4f * d, StrokeCap.Round); home(k, o); tag(k, "13 cm", mix(o, e, 0.52f)) }
                Step.STICK, Step.LONG, Step.PULL -> { if (step != Step.STICK || round > 1) ringTrail(k, o, v.px(12.0), if (step == Step.STICK) m else 0.0, if (step == Step.STICK) min(360.0, round) * (if (wheel >= m) 1 else -1) else 360.0, Hue.threadLit); if (step == Step.LONG && round > 1) ringTrail(k, o, v.px(5.0), wheel, min(360.0, round), Hue.thread)
                    if (step == Step.PULL) { drawCircle(Hue.ink, v.px(ring), o, style = k.dashed(3f)); for (q in 0..3) handle(k, o.toward(m + q * 90, v.px(ring)), m + q * 90, dim) } else { said?.let { drawCircle(Hue.ink.copy(alpha = 0.6f), v.px(it), o, style = k.dashed(2f)) }; val w = Rim.half(R, stick); val a = v.at(P.polar(R, wheel + w)); val b = v.at(P.polar(R, wheel - w)); val x = v.at(P.polar(outBy, wheel)); drawLine(Hue.ink, o, x, 2f * d, StrokeCap.Round); squareMark(k, x, wheel + 90, Hue.ink, 10f); rod(k, a, b); knot(k, x, held, if (round < 300) dim else 0f); tag(k, "${nice(outBy)} cm", mix(o, x, if (step == Step.LONG) 0.5f else 0.45f), Hue.goldDark, 14f) }; home(k, o) }
                Step.NAME -> { val a0 = m; val w = 48.0; val a = v.at(P.polar(R, a0 + w)); val b = v.at(P.polar(R, a0 - w)); val x = v.at(P.polar(R * kotlin.math.cos(w * Math.PI / 180), a0)); drawLine(Hue.ink, o.toward(a0 + 180, v.px(R)), o.toward(a0, v.px(R)), 2.4f * d, StrokeCap.Round); squareMark(k, x, a0 + 90, Hue.ink); if (deep >= 3 && stage.knows("g22")) drawLine(Hue.rim, o, a, 3 * d, StrokeCap.Round); thread(k, a, b, wide = 4f); knot(k, x); home(k, o)
                    tag(k, "A", a.toward(a0 + w, -18 * d), Hue.thread); tag(k, "B", b.toward(a0 - w, -18 * d), Hue.thread); tag(k, "M", x.toward(a0 + 35, 24 * d), Hue.thread); tag(k, "O", o.toward(a0 + 90, 24 * d), Hue.goldDark) }
                else -> Unit } }
        if (step == Step.BET) for (i in 0 until 9) QuietSpot("Soil, place ${i + 1}", Offset(size.width * (0.2f + 0.3f * (i % 3)), size.height * (0.2f + 0.3f * (i / 3)))) { flag = v.back(Offset(size.width * (0.2f + 0.3f * (i % 3)), size.height * (0.2f + 0.3f * (i / 3)))) }
        if (step == Step.PIN) { QuietSpot("Where the lines cross", v.o) { tapPin(P.O, 1.0) }; QuietSpot("The knot of a thread", v.at(knots[1])) { tapPin(knots[1], 0.1) } } } }

private fun lies(s: Sherd) = Look.of(listOf(s.rim.first(), s.rim.last(), s.mid))

// ---------------------------------------------------------------- pictures of the dig

/** The hole left where soil fell away, with the plate in it: the part from [from] degrees, [by] degrees on. */
private fun DrawScope.pit(k: Kit27, v: V, from: Double, by: Double) { val r = v.u; if (by >= 359.9) { drawCircle(Color.Black.copy(alpha = 0.42f), r * 1.05f, v.o); face(k, v); return }
    val p = k.third; p.rewind(); p.moveTo(v.o.x, v.o.y); val n = max(2, (by / 5).toInt()); for (i in 0..n) { val e = v.o.toward(from + by * i / n, r * (1.035f + 0.018f * sin(i * 2.3f))); p.lineTo(e.x, e.y) }; p.close(); drawPath(p, Color.Black.copy(alpha = 0.42f)); clipPath(p) { face(k, v) } }
private fun DrawScope.seams2(k: Kit27, v: V, m: Double, from: Double, by: Double) { if (by >= 359) seams(k, v, m) else { val p = k.third; p.rewind(); p.moveTo(v.o.x, v.o.y); val n = max(2, (by / 5).toInt()); for (i in 0..n) { val e = v.o.toward(from + by * i / n, v.u); p.lineTo(e.x, e.y) }; p.close(); clipPath(p, ClipOp.Intersect) { seams(k, v, m) } } }
/** A small chip of the rim, its middle in direction [a]. */
internal fun DrawScope.chip(k: Kit27, v: V, a: Double, r: Double, c: P = P.O, held: Boolean = false) { val at = v.at(c + P.polar(r, a)); if (held) drawCircle(Hue.chalk.copy(alpha = 0.2f), 26 * k.d, at); val p = k.path; p.rewind(); for (i in 0..6) { val q = v.at(c + P.polar(r, a + (i - 3) * 2.1 * 13 / r)); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }
    val s = floatArrayOf(-4.6f, -1.6f, 2.4f, 5.4f); val z = floatArrayOf(1.9f, 2.9f, 2.3f, 1.4f); for (i in 3 downTo 0) { val q = v.at(c + P.polar(r - z[i], a + s[i] * 13 / r)); p.lineTo(q.x, q.y) }; p.close(); drawPath(p, Color.Black.copy(alpha = 0.4f), style = k.pen(6f)); drawPath(p, Hue.body); clipPath(p) { drawCircle(Hue.rim, v.px(r) - 0.11f * v.px(13.0), v.at(c), style = k.flat(9f)) }; drawPath(p, Hue.clay, style = k.pen(1.8f)) }
/** A grip that says which way it can go. */
internal fun DrawScope.handle(k: Kit27, at: Offset, deg: Double, dim: Float, color: Color = Hue.go) { drawCircle(color.copy(alpha = 0.18f + 0.16f * dim), 20 * k.d, at); drawCircle(Hue.ink, 11.5f * k.d, at); drawCircle(color, 10 * k.d, at); val p = k.path; val tip = at.toward(deg, 5 * k.d); val l = tip.toward(deg + 145, 6 * k.d); val r = tip.toward(deg - 145, 6 * k.d); p.rewind(); p.moveTo(l.x, l.y); p.lineTo(tip.x, tip.y); p.lineTo(r.x, r.y); drawPath(p, Hue.ink, style = k.pen(2.4f)) }
private fun DrawScope.arrowOut(k: Kit27, at: Offset, deg: Double, dim: Float) { val s = at.toward(deg, 18 * k.d); val e = at.toward(deg, (34 + 8 * dim) * k.d); drawLine(Hue.chalk, s, e, 3 * k.d, StrokeCap.Round); val p = k.path; val l = e.toward(deg + 145, 9 * k.d); val r = e.toward(deg - 145, 9 * k.d); p.rewind(); p.moveTo(l.x, l.y); p.lineTo(e.x, e.y); p.lineTo(r.x, r.y); drawPath(p, Hue.chalk, style = k.pen(3f)) }
/** A thread that was let go swings a little before it rests. */
private fun DrawScope.twang(k: Kit27, a: Offset, b: Offset, by: Float) { val u = (b - a) / max(1f, (b - a).getDistance()); val m = mix(a, b, 0.5f) + Offset(-u.y, u.x) * (by * 2); val p = k.path; p.rewind(); p.moveTo(a.x, a.y); p.quadraticTo(m.x, m.y, b.x, b.y); drawPath(p, Hue.threadLit, style = k.pen(3.2f)) }
private fun DrawScope.crumbs(k: Kit27, at: Offset, deg: Double, swept: Double) { for (i in 0 until 9) { val a = deg + 90 + (i * 47 % 120) - 60; val f = ((swept * 0.11 + i * 0.37) % 1.0).toFloat(); drawCircle(Hue.soilLight.copy(alpha = 1f - 0.7f * f), (1.4f + (i % 3)) * k.d, at.toward(a, (12 + 26 * f) * k.d)) } }
internal fun DrawScope.rod(k: Kit27, a: Offset, b: Offset, wide: Float = 8f) { drawLine(Color.Black.copy(alpha = 0.32f), a + Offset(0f, 2.6f * k.d), b + Offset(0f, 2.6f * k.d), wide * k.d, StrokeCap.Round); drawLine(Color(0xFF8A5A2C), a, b, wide * k.d, StrokeCap.Round); drawLine(Color(0xFFD9A05C), a, b, wide * 0.55f * k.d, StrokeCap.Round) }
private fun DrawScope.ringTrail(k: Kit27, o: Offset, r: Float, from: Double, by: Double, color: Color) { if (abs(by) >= 359.5) drawCircle(Hue.cream, r, o, style = k.pen(7f)) else bow(o, r, from, by, Hue.cream, k.pen(7f)); if (abs(by) >= 359.5) drawCircle(color.copy(alpha = 0.85f), r, o, style = k.pen(3f)) else bow(o, r, from, by, color.copy(alpha = 0.85f), k.pen(3f)) }

/** Three chips. The outer two stay 24 cm apart; the middle one is pushed in, and the ring through all three swells. */
internal fun DrawScope.slide(k: Kit27, v: V, m: Double, gap: Double, lit: Float = 1f) { val u = P.polar(1.0, m); val l = u.left; val base = u * 5.0; val a = base + l * 12.0; val c = base - l * 12.0; val b = u * (5 + gap); val d = k.d
    val o = Chips.ring(24.0, gap); if (o != null) { val r = o.r; val co = u * (5 + gap - r); val far = size.maxDimension * 1.6f
        if (v.px(r) < 60000f) { drawCircle(Hue.body.copy(alpha = 0.13f), v.px(r), v.at(co)); drawCircle(Hue.rimLight.copy(alpha = 0.9f * lit), v.px(r), v.at(co), style = k.pen(4f)) }
        for (p in listOf(a, c)) { val mid = (p + b) / 2.0; val dir = (co - mid).let { if (it.len < 1e-6) -u else it.unit }; val reach = min((co far mid) * 1.0 + 2.5, far / v.u.toDouble()); chalk(k, v.at(mid), v.at(mid + dir * reach), 2.6f); squareMark(k, v.at(mid), dir.dir, size = 10f) }
        if (v.px(r) < size.maxDimension) home(k, v.at(co)) }
    else { val w = size.maxDimension / v.u; for (s in listOf(6.0, -6.0)) chalk(k, v.at(base + l * s), v.at(base + l * s - u * w.toDouble()), 2.6f).also { squareMark(k, v.at(base + l * s), m + 180, size = 10f) } }
    thread(k, v.at(a), v.at(b)); thread(k, v.at(b), v.at(c)); for (p in listOf(a, c)) knot(k, v.at((p + b) / 2.0)); chipAt(k, v.at(a), m); chipAt(k, v.at(c), m); drawCircle(Hue.chalk.copy(alpha = 0.22f), 25 * d, v.at(b)); chipAt(k, v.at(b), m, true) }
private fun DrawScope.chipAt(k: Kit27, at: Offset, deg: Double, mine: Boolean = false) { val p = k.path; val pts = floatArrayOf(95f, 11f, 60f, 9f, 20f, 12f, -25f, 9f, -70f, 11f, -130f, 9f, 170f, 12f, 130f, 9f); p.rewind(); for (i in 0 until 8) { val q = at.toward(deg + pts[2 * i], pts[2 * i + 1] * k.d); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; p.close(); drawPath(p, Color.Black.copy(alpha = 0.4f), style = k.pen(5f)); drawPath(p, if (mine) Hue.gold else Hue.body); drawPath(p, Hue.clay, style = k.pen(2f)); drawCircle(Hue.rim, 3.5f * k.d, at) }

internal fun signed(deg: Double) = norm(deg).let { if (it > 180) it - 360 else it }
