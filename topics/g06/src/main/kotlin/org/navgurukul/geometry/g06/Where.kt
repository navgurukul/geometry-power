package org.navgurukul.geometry.g06

import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** A neat triangle under the press: [t] = 0 as wide as it is tall, 1 squeezed right flat. Its height never changes. */
internal fun pressed(t: Float): Edge { val half = 112.0 * (1 - t); return Edge(listOf(P(-half, -96.0), P(half, -96.0), P(0.0, 98.0))) }
private fun flat(t: Float) = t > 0.992f

/** The press: two brass jaws come in and squeeze a triangle thin. */
@Composable internal fun Squeeze(t: Float, modifier: Modifier = Modifier) { val cloth = rememberWeave(Shop.madder); val e = pressed(t)
    Canvas(modifier.fillMaxWidth().tall(290).semantics { contentDescription = if (flat(t)) "The triangle is pressed flat" else "A triangle in a press, ${if (t < 0.15f) "broad" else if (t < 0.7f) "getting thin" else "very thin"}" }) { val dp = density; wood(Rect(Offset.Zero, size)); val v = View(center + Offset(0f, 2 * dp), min(1f, min(size.width / (324 * dp), size.height / (290 * dp))) * dp); val half = (112 * (1 - t) * v.k)
        // Rails, then the shape, then the jaws that push it.
        for (y in listOf(16 * dp, size.height - 16 * dp)) { drawLine(Shop.ink.copy(alpha = 0.35f), Offset(0f, y + 2 * dp), Offset(size.width, y + 2 * dp), 9 * dp); drawLine(Color(0xFF8C97A6), Offset(0f, y), Offset(size.width, y), 8 * dp); drawLine(Color.White.copy(alpha = 0.5f), Offset(0f, y - 2 * dp), Offset(size.width, y - 2 * dp), 1.5f * dp) }
        if (flat(t)) drawLine(Shop.madderDeep, v.at(P(0.0, -96.0)), v.at(P(0.0, 98.0)), 3 * dp) else patch(e.path(v), cloth, wide = min(5f, half / dp / 5).dp)
        for (s in listOf(-1f, 1f)) { val x = center.x + s * (half + 3 * dp); val w = 26 * dp; val l = if (s < 0) x - w else x; drawRoundRect(Color.Black.copy(alpha = 0.25f), Offset(l, 27 * dp), Size(w, size.height - 50 * dp), CornerRadius(5 * dp)); drawRoundRect(Brush.horizontalGradient(listOf(Shop.brassDark, Color(0xFFFFE29A), Shop.brass, Shop.brassDark), l, l + w), Offset(l, 24 * dp), Size(w, size.height - 50 * dp), CornerRadius(5 * dp))
            val far = if (s < 0) 0f else size.width; val from = if (s < 0) l else l + w; if (s * (far - from) > 0) { drawLine(Color(0xFF8C97A6), Offset(from, center.y), Offset(far, center.y), 15 * dp); var a = minOf(from, far); while (a + 5 * dp <= maxOf(from, far)) { drawLine(Color(0xFF5F6A78), Offset(a, center.y - 7 * dp), Offset(a + 5 * dp, center.y + 7 * dp), 2 * dp); a += 9 * dp } } } } }

/** A brass ring that turns the shape inside it. */
@Composable internal fun Turner(e: Edge, by: Float, modifier: Modifier = Modifier, fill: Color = Shop.teal) { val cloth = rememberWeave(fill)
    Canvas(modifier.fillMaxWidth().widthIn(max = 400.dp).tall(290, 1.25f).semantics { contentDescription = "A triangle in a ring, turned ${Math.round(by)} degrees" }) { val dp = density; val r = min(size.width, size.height) / 2 - 12 * dp; drawCircle(Color.Black.copy(alpha = 0.18f), r + 8 * dp, center + Offset(0f, 4 * dp)); drawCircle(Shop.card, r, center); drawCircle(Shop.brassDark, r, center, style = Stroke(17 * dp)); drawCircle(Shop.brass, r, center, style = Stroke(13 * dp))
        rotate(-by, center) { for (i in 0 until 36) rotate(i * 10f, center) { drawLine(Shop.brassDark, center - Offset(0f, r - 5 * dp), center - Offset(0f, r + (if (i % 9 == 0) 5 else 1) * dp), (if (i % 9 == 0) 3 else 1.5f.toInt() + 1) * dp) } }
        val turned = e.map { spin(it, P.O, by.toDouble()) }; patch(turned.path(View(center, dp * r / (150 * dp))), cloth) } }

/** How far below the middle of the window its lowest side lies once the shape sits right: the sea is filled to exactly there. */
internal fun depthOfSide(e: Edge, off: Double): Double = -e.ps.minOf { spin(it, P.O, -off).y }

/** A round window over the sea. The shape is painted on the glass; the water stays level however the window turns. [sea] is how far under the middle the water lies. */
@Composable internal fun Porthole(e: Edge, sea: Double, water: () -> Float, calm: () -> Float, modifier: Modifier = Modifier) { val waves = remember { List(3) { Path() } }; val hole = remember { Path() }; val boat = remember { Path() to Path() }; val glass = remember { Path() }; val laid = remember(e) { floatArrayOf(-1f) }; val sky = remember { HashMap<Float, Brush>() }
    Canvas(modifier.fillMaxWidth().widthIn(max = 420.dp).tall(if (LocalRoomy.current < 0.9f) 270 else 306, 1.3f).semantics { contentDescription = "A round window. The water lies ${Math.round(abs(water()))} degrees off the frame" }) { val dp = density; val r = min(size.width, size.height) / 2 - 14 * dp; val now = calm()
        // The waves move on every frame. All that stays as it is, is laid out once for each size: the hole, the boat (round its own place on the water) and the shape on the glass.
        val key = r * 10000 + center.y; if (laid[0] != key) { laid[0] = key; hole.rewind(); hole.addOval(Rect(center, r)); e.path(View(center, r / 150f), glass); sky.clear()
            boat.first.apply { rewind(); moveTo(-19 * dp, -6 * dp); lineTo(19 * dp, -6 * dp); lineTo(12 * dp, 4 * dp); lineTo(-12 * dp, 4 * dp); close() }; boat.second.apply { rewind(); moveTo(2 * dp, -37 * dp); lineTo(17 * dp, -11 * dp); lineTo(2 * dp, -11 * dp); close() } }
    clipPath(hole) { drawCircle(sky.getOrPut(r) { Brush.verticalGradient(listOf(Color(0xFFFFE3B0), Color(0xFFFFC98A)), center.y - r, center.y + r) }, r, center)
        rotate(-water(), center) { drawCircle(Color(0xFFFFF4D2), 26 * dp, center + Offset(r * 0.45f, -r * 0.5f)); val y = center.y + (sea * r / 150).toFloat()
            for (k in 0..2) { val w = waves[k]; w.rewind(); w.moveTo(center.x - 2 * r, y + 15 * dp * k); for (i in 0..60) w.lineTo(center.x - 2 * r + 4 * r * i / 60, y + 15 * dp * k + if (k == 0) 0f else (3 * dp * sin(i * 0.9f + now * (1.4f + k * 0.5f) + k))); w.lineTo(center.x + 2 * r, center.y + 3 * r); w.lineTo(center.x - 2 * r, center.y + 3 * r); w.close(); drawPath(w, SEA[k]) }
            // A little boat, always upright on the water.
            translate(center.x - r * 0.6f, y) { drawPath(boat.first, Shop.madderDeep); drawLine(Shop.ink, Offset(0f, -6 * dp), Offset(0f, -38 * dp), 2 * dp); drawPath(boat.second, Shop.chalk) } }
        val p = glass; drawPath(p, Shop.madder.copy(alpha = 0.86f)); clipPath(p) { drawPath(p, Color.White.copy(alpha = 0.35f), style = Stroke(9 * dp)) } }
    drawCircle(Shop.brassDark, r + 4 * dp, center, style = Stroke(19 * dp)); drawCircle(Shop.brass, r + 4 * dp, center, style = Stroke(15 * dp)); for (i in 0 until 8) { val a = Math.toRadians(i * 45.0 + 22.5); val o = center + Offset((kotlin.math.cos(a) * (r + 4 * dp)).toFloat(), (sin(a) * (r + 4 * dp)).toFloat()); drawCircle(Shop.brassDark, 4 * dp, o); drawCircle(Color(0xFFFFE29A), 2.2f * dp, o - Offset(1f * dp, 1f * dp)) } } }
private val SEA = listOf(Color(0xFF2E8FA3), Color(0xFF23788E), Color(0xFF1B6179))

/** A shape in the window with its lowest side [off] degrees from level. Turn the phone, or the lever, until it sits. */
@Composable internal fun Window(stage: Stage, first: String, onEnd: () -> Unit) { val off = remember { (if (stage.rng.nextBoolean()) 1 else -1) * stage.rng.nextDouble(28.0, 41.0).toFloat() }; val e = remember { val t = tri(60.0, 60.0, 196.0); val c = t.middle; t.map { spin(it, c, off.toDouble()) - c } }
    // The phone's lean changes many times a second, so only the drawing follows it; words change when an answer does.
    val awake = rememberAwake(); val tilt = rememberTilt(awake); var lever by remember { mutableFloatStateOf(0.5f) }; var used by remember { mutableStateOf(false) }; var zero by remember { mutableStateOf<Float?>(null) }; val lean = { if (stage.moving) null else tilt.value?.turn?.toFloat() }; val feels by remember { derivedStateOf { lean() != null } }
    LaunchedEffect(feels) { if (zero == null) zero = lean() }
    val byPhone = remember { derivedStateOf { val a = lean(); val z = zero; if (a != null && z != null) (((a - z) + 540) % 360) - 180 else 0f } }; val water = remember { derivedStateOf { byPhone.value + (lever - 0.5f) * 120 } }; val near by remember { derivedStateOf { abs(water.value - off) < 5 } }; val turned by remember { derivedStateOf { abs(byPhone.value) >= 8 } }
    var sat by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val calm = rememberFrames(!stage.still, awake); val tape = remember { e.tape() }; val sea = remember { depthOfSide(e, off.toDouble()) }
    LaunchedEffect(near) { if (near && !sat) { sat = true; sound.good() } }
    Table(when { sat && near -> "Now it looks right. But the shape never moved: only 'level' did."; sat -> "Same shape on the glass, whichever way 'level' runs."; !used && !turned -> first + if (feels) "Turn the phone like a wheel, or pull the lever, until it sits 'right'." else "Pull the lever until it sits 'right'."; else -> "Keep turning until the water meets its lowest side." }, pad = { Slide(lever, "level", "Turn the water") { lever = it; used = true }; MainButton("Next", onEnd, enabled = sat) }) {
        Porthole(e, sea, { water.value }, { calm.value }, Modifier.wakes(awake)); Tape(tape); WordsOf(tape, if (sat) "triangle" else null) } }

// ---- The way in: nobody is told where to stop ----

@Composable internal fun WhereStop(stage: Stage) { var beat by remember { mutableIntStateOf(0) }
    when (beat) { 0 -> Pressing(stage) { beat = 1 }; 1 -> Turning(stage) { beat = 2 }; 2 -> Window(stage, "") { beat = 3 }
        else -> { val p = remember { Makes.handful(stage.rng, listOf(Makes.thin(stage.rng, stage.pose()), Makes.turned(stage.rng))) }; Question(stage, p, "Keep this") { stage.done(Keepsake("Turned or squeezed, it is 'still' a triangle. Only 'flat' ends it.", "closed + straight + 3 sides", "Turn your phone: the shape stays what it is.")) } } } }

@Composable private fun Pressing(stage: Stage, onNext: () -> Unit) { var t by remember { mutableFloatStateOf(0f) }; var stop by remember { mutableStateOf<Float?>(null) }; var end by remember { mutableStateOf(false) }; val sound = LocalSounds.current
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(flat(t)) { if (flat(t) && stop != null) { end = true; sound.thud() } }
    fun tell(at: Float, yes: Boolean) { stop = at; val e = pressed(min(at, 0.97f)); stage.answered(IsIt(listOf(e)), if (yes) "yes" else "no", guess = 0.3, look = e.look, stage = 1) }
    Table(when { stop == null && t < 0.05f -> "Squeeze it slowly. Stop when you would 'no longer' call it a triangle."; stop == null && t > 0.9f -> "Very thin. Is it one, even now?"; stop == null -> "Still one? Then go on."; flat(t) -> "'Flat'! Nothing is inside, so 'here' it ends."; end -> "Open it a hair, and it is a triangle again."; stop!! > 0.9f -> "Right, and the tape agrees. Now press it all the way."; else -> "The tape did not change where you stopped. Squeeze on until it 'does'." },
        foot = { LEVER + mainHigh() }, lead = true, pad = { Slide(t, "squeeze", "The press") { t = if (stop == null) min(it, 0.97f) else it }
            if (stop == null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Choice("Not any more", Modifier.weight(1f), ready = t > 0.05f) { tell(t, false) }; Choice("Still a triangle", Modifier.weight(1f), on = t > 0.9f, ready = t > 0.05f) { if (t > 0.9f) tell(t, true) else t = min(t + 0.25f, 0.95f) } } else MainButton("Now turn one", onNext, enabled = end) }) {
        Squeeze(t); Tape(if (flat(t)) Printed(emptyList()) else pressed(t).tape()); if (flat(t)) Words(Lit.OFF, Lit.OFF, Lit.OFF) else WordsOf(pressed(t).tape(), if (stop != null) "triangle" else null) } }

@Composable private fun Turning(stage: Stage, onNext: () -> Unit) { val e = remember { val t = tri(60.0, 60.0, 190.0); val c = org.navgurukul.geometry.core.geo.centroid(t.ps); t.map { it - c } }; var t by remember { mutableFloatStateOf(0f) }; var stop by remember { mutableStateOf<Float?>(null) }; var far by remember { mutableFloatStateOf(0f) }; LaunchedEffect(Unit) { stage.asked() }; val by = t * 180
    fun tell(yes: Boolean) { stop = by; val x = e.map { spin(it, P.O, by.toDouble()) }; stage.answered(IsIt(listOf(x)), if (yes) "yes" else "no", guess = 0.3, look = x.look, stage = 1, turned = turnToLevel(x.ps)) }
    Table(when { stop == null && t < 0.03f -> "Now turn it. Does it stop being a triangle somewhere?"; stop == null -> "Is it one, sitting like this?"; far - stop!! < 25 -> "Look at the tape. Now turn it further."; else -> "Turned this far, and not one mark on the tape has changed." },
        foot = { LEVER + mainHigh() }, lead = true, pad = { Slide(t, "turn", "Turn the ring") { t = it; far = maxOf(far, it * 180) }
            if (stop == null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Choice("Not any more", Modifier.weight(1f), ready = t > 0.03f) { tell(false) }; Choice("Still one", Modifier.weight(1f), ready = t > 0.03f) { tell(true) } } else MainButton("Next", onNext, enabled = far - (stop ?: 0f) >= 25 || far > 170) }) {
        Turner(e, by); Tape(e.tape()); WordsOf(e.tape(), if (stop != null) "triangle" else null) } }
