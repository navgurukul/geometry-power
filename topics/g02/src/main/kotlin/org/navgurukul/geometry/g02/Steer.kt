package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

/** Night, and one lamp. */
private object Dark { val ground = Brush.radialGradient(listOf(Color(0xFF2B2145), Color(0xFF120D1F)), radius = 1500f); val brass = Color(0xFFE2B45C); val thread = Color(0xFFE8E0F5); val dim = Color(0xFF4A3F66); val lamp = Color(0xFFFFD98A) }

private class Aim(val eighths: Int, val word: String, val short: String) { val deg = eighths * 45.0 }
private enum class Phase { READY, TURNING, SHOWN, END }

/** The three turns someone makes in the dark, and how each came out. Kept the same whether the phone turns or a dial does. */
@Stable
private class Rounds(val stage: Stage) {
    // Talk of parts of a turn first. Someone further on measures in right angles, and starts with a turn that has no name of its own.
    val aims = if (stage.depth <= 1) listOf(Aim(2, "a 'quarter' turn", "a quarter"), Aim(4, "'half' a turn", "half"), Aim(6, "'three quarters' of a turn", "three quarters"))
        else listOf(3 to "one and a half", 6 to "three", 5 to "two and a half").map { (k, n) -> Aim(k, "'$n' right angles", "$n right angles") }
    /** "Turn it a quarter turn", but "turn it by a right angle". */
    val by get() = if (stage.depth <= 1) aim.word else "by ${aim.word}"
    var i by mutableIntStateOf(0); var phase by mutableStateOf(Phase.READY); val made = mutableStateListOf<Double>(); var got by mutableDoubleStateOf(0.0); var near by mutableStateOf(false); var tries = 0; private set
    /** The turns that came out near enough, in words. */
    val good = mutableStateListOf<String>()
    val aim get() = aims[i]
    /** They stopped after [turn] degrees, anticlockwise above 0, having started at [from]. */
    fun stop(turn: Double, from: Double) { got = turn; near = stage.estimated(Sense.ANGLE, abs(turn), aim.deg)
        val way = if (turn < 0) -1 else 1; val p = StopThere(Math.floorMod(Math.round(from).toInt(), 360), aim.eighths, way, false)
        if (tries++ == 0) stage.tell(p, if (near) p.answer else p.miss(abs(turn), stage.slack(Sense.ANGLE, aim.deg)), look = Corner(abs(turn).toInt().coerceIn(1, 360), 100, 26, from, way).look(), turned = aim.deg, correct = near)
        phase = Phase.SHOWN }
    /** Back to the start of this turn. A turn left half made, to go over to the dial, was no answer. */
    fun again() { phase = Phase.READY; got = 0.0; stage.asked() }
    fun next() { made += got; if (near) good += aim.short; tries = 0; got = 0.0; if (i < aims.size - 1) { i++; phase = Phase.READY; stage.asked() } else phase = Phase.END }
    /** For a phone held anyhow: so short that it fits beside the picture whichever way that lies. The picture shows how far off it was. */
    fun brief(): String { val d = abs(got) - aim.deg; return if (abs(d) <= 3) "'Just right'" else if (near) "${if (abs(d) <= CLOSE) "Close: a little" else "A bit"} 'too ${if (d > 0) "far" else "short"}'" else if (d > 0) "'Too far'" else "'Too short'" }
    fun verdict(): String { val d = abs(got) - aim.deg; return if (abs(d) <= 3) "Just right: ${aim.word}." else if (near) "${if (abs(d) <= CLOSE) "Very close. Only a little" else "A bit"} ${if (d > 0) "past" else "short of"} ${aim.word}." else if (d > 0) "You went past ${aim.word}." else "You stopped before ${aim.word}." }
}

/** Within so many degrees a turn made in the dark is called close. A learner's own room may let more than that pass, and then the words only say which way it is out. */
private const val CLOSE = 8.0

/** Turn the phone like a steering wheel, in the dark. With no sensor, or for someone who would rather, a dial does the same. */
@Composable
internal fun Steer(stage: Stage) {
    val tilt = rememberTilt(); val rounds = remember { Rounds(stage) }; var phone by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { delay(350); if (phone == null) phone = tilt.value != null && !stage.moving }
    if (rounds.phase == Phase.END) { Three(stage, rounds); return }
    when (phone) { null -> Box(Modifier.fillMaxSize().background(Dark.ground)); true -> Held(rounds, { tilt.value?.turn }) { rounds.again(); phone = false }; false -> Dial(stage, rounds) }
}

/** A string that always hangs down, with a brass weight. */
private fun DrawScope.string(c: Offset, deg: Double, long: Float, alpha: Float) { val e = c + ray(deg) * long; drawLine(Dark.thread.copy(alpha = alpha), c, e, 2.dp.toPx(), StrokeCap.Round); drawCircle(Dark.brass.copy(alpha = alpha), 11.dp.toPx(), e); drawCircle(Color.White.copy(alpha = 0.5f * alpha), 3.dp.toPx(), e + Offset(-3.dp.toPx(), -3.dp.toPx())) }
/** The opening that a turn left, with the place it was meant to reach as a dotted line. */
private fun DrawScope.opening(c: Offset, r: Float, from: Double, turn: Double, aim: Double, k: Float) { val way = if (turn < 0) -1 else 1
    wedge(c, r * 0.42f, from, turn * k, Hue.turn.copy(alpha = 0.35f)); turnArc(c, r * 0.42f, from, turn * k, Hue.turn, 4.dp)
    drawLine(Dark.thread, c, c + ray(from) * r, 2.5.dp.toPx(), StrokeCap.Round); drawCircle(Dark.thread, 4.dp.toPx(), c + ray(from) * r); drawLine(Dark.lamp, c, c + ray(from + turn * k) * r, 5.dp.toPx(), StrokeCap.Round)
    if (k == 1f) dots(c, c + ray(from + way * aim) * r * 1.12f, Dark.brass, 4.dp.toPx()) }

@Composable
private fun Held(r: Rounds, sense: () -> Double?, useDial: () -> Unit) {
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val light = rememberGlide(r.stage.still, start = 1.0); val dens = LocalDensity.current
    var ready by remember { mutableStateOf(false) }; var down by remember { mutableDoubleStateOf(-90.0) }; var glass by remember { mutableDoubleStateOf(-90.0) }
    // Everything the sensor says goes through one loop: how far round since the start, and how long the phone has been still.
    val s = remember { object { var sum = 0.0; var base = 0.0; var quiet = 0f; var quietAt = 0.0; var swing = 0.0 } }
    val flat by remember { derivedStateOf { sense() == null } }
    fun next() { ready = false; s.quiet = 0f; light.run(400); r.next() }
    fun again() { ready = false; s.quiet = 0f; light.run(400); r.again() }
    // A phone put down stops drawing; a small turn of it wakes the scene.
    val awake = rememberAwake(); LaunchedEffect(Unit) { var held = 0.0; snapshotFlow { sense() }.collect { now -> if (now == null || apart(now, held) > 1.5) { held = now ?: held; awake.stir() } } }
    rememberFrames(awake = awake) { dt -> val now = sense(); if (now == null) { s.quiet = 0f; return@rememberFrames }
        // The sensor jumps from 180 to −180 at a half turn; small steps do not. After a moment flat on a table it goes on from where it was.
        s.sum += stepFrom(s.sum, now)
        if (abs(s.sum - s.quietAt) > 2.5) { s.quietAt = s.sum; s.quiet = 0f } else s.quiet += dt
        val hang = -90 + s.sum; s.swing += ((hang - down) * 90 - s.swing * 9) * dt; down += s.swing * dt; if (dt == 0f || r.stage.still || abs(hang - down) > 60) { down = hang; s.swing = 0.0 }
        val turn = s.sum - s.base
        when (r.phase) {
            Phase.READY -> if (!ready) { if (s.quiet > 0.8f) { s.base = s.sum; glass = hang; down = hang; ready = true; r.stage.asked(); buzz(); sounds.pop() } } else if (abs(turn) > 10) { r.phase = Phase.TURNING; light.run(260, 0.0) }
            // The glass turned one way, so seen on the glass the string went the other way.
            Phase.TURNING -> if (abs(turn) > 25 && s.quiet > 1.2f) { r.stop(-turn, -90 + s.sum); light.run(500); buzz(); if (r.near) sounds.good() else sounds.thud() }
            Phase.SHOWN -> if (abs(turn) < 15 && s.quiet > 1f) { if (r.near || r.tries > 1) next() else again() }
            Phase.END -> Unit } }
    val words = when { flat -> "Hold the phone up, like a steering wheel."; r.phase == Phase.READY && !ready -> "Hold it still. A line will lie along the string."; r.phase == Phase.READY -> "Turn the phone ${r.by}. Then hold still."; r.phase == Phase.SHOWN -> r.brief(); else -> "" }
    Place("", Dark.ground, light = true, lines = 1, pad = { if (r.phase == Phase.SHOWN) Bar { if (!r.near) Go("Once more", light = true) { again() }; Go("Next", light = true) { next() } } else Slip("Use a dial instead") { ready = false; s.quiet = 0f; useDial() } }) { w, h ->
        // While the turn is shown it is drawn smaller, so that the words fit beyond it, whichever way the phone is held.
        val shown = r.phase == Phase.SHOWN; val round = minOf(w, h) * (if (shown) 0.25f else 0.40f); val rad = with(dens) { round.toPx() }
        Canvas(Modifier.fillMaxSize().wakes(awake).semantics { contentDescription = "A string that always hangs down, and a line on the glass." }) { val c = Offset(size.width / 2, size.height * 0.5f); val l = light.at
            drawCircle(Dark.dim.copy(alpha = 0.25f + 0.35f * l), rad * 1.14f, c, style = Stroke(2.dp.toPx()))
            if (shown) { opening(c, rad, -90 + s.base - r.got, r.got, r.aim.deg, l) } else { if (ready) drawLine(Dark.lamp.copy(alpha = l), c, c + ray(glass) * rad, 5.dp.toPx(), StrokeCap.Round) }
            string(c, down, rad * 1.02f, if (r.phase == Phase.TURNING) l else 1f); drawCircle(Dark.thread.copy(alpha = 0.3f + 0.7f * l), 5.dp.toPx(), c) }
        // The words stay level for the reader while the glass turns under them.
        if (words.isNotEmpty()) Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = -(down + 90).toFloat() }, Alignment.Center) { Column(Modifier.padding(bottom = if (shown) round * 2.3f + 56.dp else 190.dp).widthIn(max = if (shown) 150.dp else 270.dp), Arrangement.Center) { Say(words, style = sans(20.sp, Hue.chalk, FontWeight.SemiBold, TextAlign.Center), glow = Dark.lamp) } }
    }
}

/** A dial whose mark goes dark as soon as it turns. */
@Composable
private fun Dial(stage: Stage, r: Rounds) {
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val light = rememberGlide(stage.still, start = 1.0); val dens = LocalDensity.current
    val from = remember(r.i) { val a = stage.pose().tilt * 45; listOf(90.0, 180.0, 270.0, 0.0).random(stage.rng) + if (stage.rng.nextBoolean()) a else -a }
    val spin = rememberSpin(0.0, stage.still, r.i); var glow by remember { mutableStateOf<Offset?>(null) }
    val far by remember(r.i) { derivedStateOf { abs(spin.at) > 25 } }
    fun moved() { if (r.phase == Phase.READY && abs(spin.at) > 6) { r.phase = Phase.TURNING; light.run(260, 0.0) } }
    fun there() { glow = null; r.stop(spin.at, from); light.run(700); buzz(); if (r.near) sounds.good() else sounds.thud() }
    val say = when (r.phase) { Phase.READY -> "Turn the wheel ${r.by}. The light will go out."; Phase.TURNING -> "Stop at ${r.aim.word}."; else -> r.verdict() }
    Place(say, Dark.ground, light = true, pad = {
        if (r.phase == Phase.SHOWN) Bar { if (!r.near) Go("Once more", light = true) { spin.to(0.0); r.again() }; Go("Next", light = true) { r.next(); light.set(1.0) } }
        else Bar { TurnButton(true, light = true) { spin.set(spin.at + 10); moved() }; Go("There", far, true) { there() }; TurnButton(false, light = true) { spin.set(spin.at - 10); moved() } }
    }) { w, h ->
        val rad = with(dens) { min((w - 40.dp).toPx() / 2, (h - 24.dp).toPx() / 2).coerceAtMost(140.dp.toPx()) }; val dead = with(dens) { 20.dp.toPx() }; val shine = remember(dens) { Brush.radialGradient(listOf(Color(0x55B9A4F2), Color(0x00B9A4F2)), Offset.Zero, with(dens) { 34.dp.toPx() }) }
        Canvas(Modifier.size(with(dens) { (rad * 2.3f).toDp() }).testTag("dial").semantics { contentDescription = if (r.phase == Phase.TURNING) "A dark wheel" else "A wheel with a lamp on it" }.finger(
            onDown = { p -> val m = Offset(rad * 1.15f, rad * 1.15f); if (r.phase == Phase.SHOWN || (p - m).getDistance() < dead || (p - m).getDistance() > rad * 1.15f) false else { spin.hold(); glow = p; true } },
            onMove = { p, by -> val m = Offset(rad * 1.15f, rad * 1.15f); spin.by(turned(m, p - by, p, dead)); glow = p; moved() },
            onUp = { _, _ -> glow = null })) {
            val c = Offset(size.width / 2, size.height / 2); val l = light.at; val lit = 0.35f + 0.65f * l
            drawCircle(Color(0xFF1C1530), rad, c); drawCircle(Color(0xFF5B4A86).copy(alpha = lit), rad - 9.dp.toPx(), c, style = Stroke(18.dp.toPx())); drawCircle(Color(0xFF7D6AB0).copy(alpha = 0.6f * lit), rad - 3.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
            val dir = from + spin.at
            if (r.phase == Phase.SHOWN) opening(c, rad * 0.86f, from, r.got, r.aim.deg, l) else { drawLine(Dark.thread.copy(alpha = l), c, c + ray(from) * rad * 0.82f, 2.5.dp.toPx(), StrokeCap.Round); drawLine(Dark.lamp.copy(alpha = l), c, c + ray(dir) * rad * 0.8f, 5.dp.toPx(), StrokeCap.Round) }
            val knob = c + ray(dir) * (rad - 9.dp.toPx()); if (l > 0.02f) { drawCircle(Dark.lamp.copy(alpha = 0.25f * l), 20.dp.toPx(), knob); drawCircle(Dark.lamp.copy(alpha = l), 9.dp.toPx(), knob) }
            drawCircle(Dark.dim.copy(alpha = lit), 12.dp.toPx(), c); drawCircle(Dark.brass.copy(alpha = lit), 5.dp.toPx(), c)
            glow?.let { if (l < 0.9f) translate(it.x, it.y) { drawCircle(shine, 34.dp.toPx(), Offset.Zero) } } }
    }
}

/** All three turns side by side: what the hand did, and where the true line is. */
@Composable
private fun Three(stage: Stage, r: Rounds) { val set = rememberGeo(); val grow = rememberGlide(stage.still); LaunchedEffect(Unit) { grow.run(1100) }
    Place(if (stage.depth <= 1) "A quarter turn is a 'right angle'. Half a turn is a 'straight angle'." else "Two 'right angles' make half a turn. Four make a full turn.", Dark.ground, light = true, pad = { Go("Keep this", light = true) { stage.done(Keepsake(if (stage.depth <= 1) "A quarter turn is a 'right angle'. Half a turn is a 'straight angle'." else "Any turn can be told in 'right angles': two make a 'straight angle', four a 'full turn'.",
        example = if (r.good.isEmpty()) "Tried in the dark: ${r.aims.joinToString(", ") { it.short }}." else "Made in the dark: ${r.good.joinToString(", ")}.")) } }) { _, _ ->
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Your three turns: ${r.aims.joinToString(", ") { it.short }}." }) { val n = r.made.size; val rad = min(size.width * 0.28f, size.height / n * 0.36f)
            for (i in 0 until n) { val c = Offset(size.width * (if (i % 2 == 0) 0.32f else 0.68f), size.height * (i + 0.5f) / n); drawCircle(Color(0xFF1C1530), rad * 1.2f, c); opening(c, rad, 90.0, r.made[i], r.aims[i].deg, ramp(grow.at, i * 0.2f, i * 0.2f + 0.5f).let { if (it > 0.999f) 1f else it })
                val b = set.set(r.aims[i].short, sans(15.sp, Hue.chalk, FontWeight.SemiBold)); val x = if (i % 2 == 0) minOf(c.x + rad * 1.3f + b.w / 2, size.width - b.w / 2 - 8) else maxOf(c.x - rad * 1.3f - b.w / 2, b.w / 2 + 8); geo(set, r.aims[i].short, Offset(x, c.y), sans(15.sp, Hue.chalk, FontWeight.SemiBold)) } } }
}
