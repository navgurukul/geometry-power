package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

// Aunt says a number on the phone, and not what it measures. All three bangles get made, and only one goes on.

private enum class Six(val say: String, val called: String, val color: Color, val light: Color) { SPOKE("from the centre", "radius", Hue.spoke, Hue.spokeLight), ACROSS("right across", "diameter", Hue.across, Hue.acrossLight), RIM("round the rim", "circumference", Hue.rim, Hue.rimLight)
    ; fun width(n: Double) = when (this) { SPOKE -> 2 * n; ACROSS -> n; RIM -> Ring.width(n) } }
private enum class Shop { PLACE, HAND, NAMES, THREAD, ALONE, WHY }
private const val ORDER = 6.0; private const val HAND = 19.0

@Composable
internal fun BangleWay(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); var phase by remember { mutableStateOf(Shop.PLACE) }; val made = remember { mutableStateListOf<Six>() }; var tried by remember { mutableStateOf<Six?>(null) }; var tries by remember { mutableIntStateOf(0) }; var chip by remember { mutableStateOf<Offset?>(null) }
    val fresh by rememberRun(made.size.takeIf { it > 0 }, stage.still, 900); val slide by rememberRun(tries.takeIf { it > 0 }, stage.still, 1300); val open by rememberRun(if (phase >= Shop.THREAD) 1 else null, stage.still, 1600)
    val which = remember { Make.scene(Make.WIDE, 0.25, "across", mapOf(Bug.SPOKE to "spoke"), stage = 1) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }
    // How wide for a hand of 19 cm; then, with no help, the wire for a spoke of 3.2 cm.
    val hand = remember { Q(Make.BACK, 0.4, nice(Ring.width(HAND)), mapOf(Bug.TWICE to nice(HAND / 2), Bug.THREE to nice(HAND / 3), Bug.SPOKE to nice(2 * Ring.width(HAND))), Task.Back(HAND, false, 1, "cm", "a hand", true), "", Ring.width(HAND), "cm", "19 ÷ π ${gives(Ring.width(HAND), 2)}", bugs = mapOf(Bug.TWICE to HAND / 2, Bug.THREE to HAND / 3, Bug.SPOKE to 2 * Ring.width(HAND))) }
    var last by remember { mutableStateOf(false) }
    fun put(s: Six) { if (s !in made && phase == Shop.PLACE) { made += s; buzz(); sound.note(330.0 + 90 * made.size) } }
    fun wear(s: Six) { if (phase == Shop.HAND && !(tried == Six.ACROSS)) { if (tries == 0) stage.answered(which, when (s) { Six.SPOKE -> "spoke"; Six.ACROSS -> "across"; Six.RIM -> "rim" }, guess = 0.33, stage = 1); tried = s; tries++ } }
    val wide = hand.truth!!
    if (last) { val q = remember { val r = 3.2; val t = Ring.rim(2 * r); Q(Make.TURN, 0.4, nice(t), mapOf(Bug.SPOKE to nice(t / 2), Bug.TWICE to nice(4 * r), Bug.THREE to nice(6 * r)), Task.Roll(2 * r, true, 1, "cm", "a bangle", false, true), "A bangle has 'radius 3.2 cm'. How much gold wire goes once 'round'?", t, "cm", "2 × 3.2 × π ${gives(t)}", listOf("Is that number from the middle, or right across?", "How many widths go once round?"), bugs = mapOf(Bug.SPOKE to t / 2, Bug.TWICE to 4 * r, Bug.THREE to 6 * r)) }
        AskView(stage, q) { stage.done(Keepsake("A size needs its name: radius from the centre, diameter right across, circumference round the rim.", "d = 2r,  C = πd", "“Six” made three bangles: 12, 6 and ${nice(Ring.width(ORDER))} cm wide.")) }; return }
    LaunchedEffect(phase) { if (phase == Shop.HAND || phase == Shop.THREAD) stage.asked() }
    val words = when (phase) { Shop.PLACE -> if (made.isEmpty()) "Aunt phones for a bangle: “Six cm.” Six 'what'? Put the 6 on a line." else if (made.size < 3) "That bangle is made. What 'else' could she mean?" else "Three bangles, and all of them are “six”."
        Shop.HAND -> if (slide < 1f || tried == null) "Which one goes over Aunt's hand, and stays on?" else when (tried!!) { Six.SPOKE -> "Too loose! '6 from the centre' is 12 cm across."; Six.RIM -> "It stops at one finger: '6 round the rim' is under 2 cm across."; Six.ACROSS -> "It fits. She meant '6 right across'." }
        Shop.NAMES -> "Each line has a name. A shop asks for the 'diameter'."
        Shop.THREAD -> "A thread 'round' another hand is 19 cm. How 'wide' must its bangle be?"
        Shop.ALONE, Shop.WHY -> if (hand.right(read(given!!) ?: 0.0) || given == hand.answer) "Yes: a bangle '${nice(wide)} cm' wide has a rim of 19 cm." else "'$given cm' wide would be '${nice(Ring.rim(given!!.toDoubleOrNull() ?: 0.0))} cm' round. The thread is 19." }
    Place(words, Grounds.velvet, light = true, high = if (phase == Shop.THREAD) 230 else 126, pad = { when (phase) {
        Shop.PLACE -> if (made.size == 3) Go("Try them on") { phase = Shop.HAND } else Reach { for (s in Six.entries) Pick(cap(s.say), enabled = s !in made) { put(s) } }
        Shop.HAND -> if (tried == Six.ACROSS && slide >= 1f) Go("Go on") { phase = Shop.NAMES }
        Shop.NAMES -> { Reach { Sum("6", 16); Sum("2 × 6 = 12", 16); Sum("6 ÷ π ${gives(Ring.width(ORDER))}", 16) }; Go("Go on") { phase = Shop.THREAD } }
        Shop.THREAD -> Keys(typed, { typed = it }, "cm") { val v = read(it)!!; given = hand.given(v); stage.answered(hand, given!!, correct = hand.right(v), hints = 2, stage = 2); if (hand.right(v)) sound.good() else sound.thud(); phase = Shop.ALONE }
        else -> { Sum(hand.rule); Go("Now one alone") { last = true } } } }) {
        val size = constraints.box(); val w = size.width; val h = size.height
        val patternR = min(h * 0.185f, w * 0.24f); val pc = Offset(w / 2, h * 0.24f); val u = min(w / 28.5f, h / 36f) // pixels to a centimetre, the same for hand and bangles
        val trayY = h * 0.73f; fun home(i: Int) = Offset(w * (if (i == 2) 0.87f else if (i == 1) 0.625f else 0.264f), trayY)
        fun spot(s: Six) = when (s) { Six.SPOKE -> pc.toward(90.0, patternR * 0.55f); Six.ACROSS -> pc.toward(-25.0, patternR * 0.52f); Six.RIM -> pc.toward(200.0, patternR) }
        fun trayed(at: Offset): Six? = made.minByOrNull { (home(it.ordinal) - at).getDistance() - it.width(ORDER).toFloat() / 2 * u }?.takeIf { (home(it.ordinal) - at).getDistance() < it.width(ORDER).toFloat() / 2 * u + 26 * k.d }
        val hx = w * 0.5f; val tip = h * 0.10f
        Canvas(Modifier.fillMaxSize().testTag("shop").semantics { contentDescription = when (phase) { Shop.PLACE -> "A bangle with three lines: from the centre, right across, and round the rim"; Shop.HAND -> "A closed hand and three bangles"; Shop.NAMES -> "Three bangles with the names of their lines"; else -> "A thread that was round a hand, laid out as a ring" } }.fingerFor(phase, onDown = { phase == Shop.PLACE || phase == Shop.HAND }, onMove = { at, _ -> chip = at },
            onUp = { at, _ -> chip = null; if (phase == Shop.PLACE) { val a = Six.entries.filter { it !in made }.minByOrNull { (spot(it) - at).getDistance() }; if (a != null && (spot(a) - at).getDistance() < 46 * k.d) put(a) } else if (phase == Shop.HAND && slide >= 1f || tries == 0) trayed(at)?.let { wear(it) } })) {
            velvet(k)
            if (phase <= Shop.NAMES) { val top = trayY - 6 * u - 16 * k.d; val high = min(12 * u + 52 * k.d, h - top - 2 * k.d); drawRoundRect(Color(0xFF3B061C), Offset(8 * k.d, top), Size(w - 16 * k.d, high), CornerRadius(20 * k.d)); drawRoundRect(Color(0xFFC79A3A), Offset(8 * k.d, top), Size(w - 16 * k.d, high), CornerRadius(20 * k.d), style = k.pen(2f)) }
            when (phase) {
                Shop.PLACE, Shop.NAMES -> { bangle(k, pc, patternR, 12 * k.d); drawCircle(Hue.cream, 4 * k.d, pc)
                    for (s in Six.entries) if (phase == Shop.PLACE || phase == Shop.NAMES) { val on = s in made; val c = if (on) s.light else Color(0xFFF3D9C6); when (s) { Six.SPOKE -> drawLine(c, pc, pc.toward(90.0, patternR), 3.6f * k.d, StrokeCap.Round); Six.ACROSS -> drawLine(c, pc.toward(-25.0, patternR), pc.toward(155.0, patternR), 3.6f * k.d, StrokeCap.Round); Six.RIM -> bow(pc, patternR + 17 * k.d, 168.0, 64.0, c, k.pen(3.6f)) } }
                    for (s in Six.entries) { val at = if (s == Six.RIM) pc.toward(200.0, patternR + 17 * k.d) else spot(s); if (phase == Shop.NAMES) tag(k, s.called, at, s.color, 14f) else if (s in made) tag(k, "6 cm", at, s.color, 14f) else { drawCircle(Color.Black.copy(alpha = 0.35f), 15 * k.d, at); drawCircle(Hue.cream, 15 * k.d, at, style = k.dashed) } }
                    chip?.let { tag(k, "6 cm", it - Offset(0f, 20 * k.d), Hue.ink, 17f) } ?: if (made.isEmpty()) tag(k, "6 cm", Offset(w / 2, pc.y + patternR + 40 * k.d), Hue.ink, 17f) else Unit }
                Shop.HAND -> hand(k, Offset(hx, tip), u, h * 0.52f)
                else -> { val f = ease(open); hand(k, Offset(w * 0.27f, tip), u * 0.92f, h * 0.9f); val r = (wide / 2 * u * 1.3).toFloat(); val c = Offset(w * 0.70f, h * 0.48f); if (f < 1f) drawLine(Hue.rimLight, Offset(w * 0.27f - 3.1f * u, tip + 5.2f * u), Offset(w * 0.27f + 3.1f * u, tip + 5.2f * u), 3 * k.d, StrokeCap.Round)
                    if (f > 0f) { bow(c, r, 90.0, 360.0 * f, Hue.rimLight, k.pen(4f)); if (f >= 1f) { val g = given?.toDoubleOrNull(); if (phase != Shop.THREAD && g != null && !hand.right(g)) drawCircle(Hue.gold, (g / 2 * u * 1.3).toFloat().coerceAtMost(w), c, style = k.dashed); drawLine(Hue.acrossLight, c.toward(155.0, r), c.toward(-25.0, r), 3.4f * k.d, StrokeCap.Round); tag(k, if (phase == Shop.THREAD) "?" else "${nice(wide)} cm", c, Hue.across)
                        tag(k, "19 cm round", c + Offset(0f, r + 18 * k.d), Hue.rim, 14f) } } } }
            if (phase <= Shop.NAMES) made.forEach { s -> val r = (s.width(ORDER) / 2 * u).toFloat(); val at = home(s.ordinal); val new = s == made.last() && phase == Shop.PLACE; val e = if (new) ease(fresh) else 1f; val thick = (r * 0.17f).coerceIn(2.2f * k.d, 8 * k.d)
                if (phase == Shop.HAND && s == tried) { val f = ease(slide); val stop = when (s) { Six.SPOKE -> h * 0.60f; Six.ACROSS -> tip + 8.7f * u; Six.RIM -> tip + 1.2f * u }; val x = if (s == Six.RIM) hx - 1.05f * u else hx; val goal = Offset(x, stop)
                    if (s == Six.SPOKE && slide >= 1f) flatRing(k, Offset(x, h * 0.64f), r, thick) else if (f > 0.5f || s != Six.SPOKE) flatRing(k, mix(at, goal, f), r, thick, f) else bangle(k, mix(at, goal, f), r, thick) }
                else bangle(k, mix(pc, at, e), patternR + (r - patternR) * e, thick, s.light); if (phase != Shop.HAND || s != tried) if (!new || fresh >= 1f) tag(k, "${nice(s.width(ORDER))} cm wide", Offset(min(at.x, w - 13 * k.d - wide(k, "${nice(s.width(ORDER))} cm wide", 13f) / 2), at.y + r + 18 * k.d), Hue.ink, 13f) } }
        if (phase == Shop.HAND) for (s in made) QuietSpot("Bangle ${nice(s.width(ORDER))} centimetres wide", home(s.ordinal), enabled = tried != Six.ACROSS && (slide >= 1f || tries == 0)) { wear(s) } } }
private fun cap(s: String) = Make.cap(s)

private fun DrawScope.velvet(k: Kit25) { for (i in -2..9) { val x = i * size.width / 7f; drawLine(Color.White.copy(alpha = 0.035f), Offset(x, 0f), Offset(x + size.width * 0.35f, size.height), 26 * k.d) } }
/** A bangle seen from its side while it slides over a hand: [up] 1 shows it nearly edge on. */
private fun DrawScope.flatRing(k: Kit25, c: Offset, r: Float, thick: Float, up: Float = 1f) { val y = r * (1 - 0.74f * up); val a = c - Offset(r + thick / 2, y + thick / 2); val s = Size(2 * r + thick, 2 * y + thick); drawOval(Color(0xFFB47A12), a, s, style = androidx.compose.ui.graphics.drawscope.Stroke(thick)); drawOval(Color(0xFFFFD66B), a, s, style = androidx.compose.ui.graphics.drawscope.Stroke(thick * 0.6f)) }
/** A hand held closed, as for putting on a bangle: 6 cm across its widest. [tip]: the top of the middle finger; [u] pixels are a centimetre; [end]: where the arm leaves. */
private fun DrawScope.hand(k: Kit25, tip: Offset, u: Float, end: Float) { val skin = Color(0xFFC98F64); val line = Color(0xFF8E5A38); val nail = lerp(skin, Color.White, 0.5f); val p = k.path; val x = tip.x; val y = tip.y
    // Arm and palm, then four fingers side by side, then the thumb folded in.
    p.rewind(); p.moveTo(x - 2.5f * u, y + 4.6f * u); p.cubicTo(x - 3.1f * u, y + 6.6f * u, x - 2.5f * u, y + 8.0f * u, x - 2.3f * u, y + 9.8f * u); p.lineTo(x - 2.7f * u, end); p.lineTo(x + 2.7f * u, end); p.lineTo(x + 2.3f * u, y + 9.8f * u); p.cubicTo(x + 2.4f * u, y + 8.0f * u, x + 3.1f * u, y + 6.6f * u, x + 2.5f * u, y + 4.6f * u); p.close(); drawPath(p, skin); drawPath(p, line, style = k.pen(1.6f))
    for (i in 0..3) { val fx = x + (-1.80f + i * 1.20f) * u; val top = y + TIPS[i] * u; drawLine(line, Offset(fx, top + 0.62f * u), Offset(fx, y + 5.4f * u), 1.36f * u, StrokeCap.Round); drawLine(skin, Offset(fx, top + 0.62f * u), Offset(fx, y + 5.8f * u), 1.36f * u - 3 * k.d, StrokeCap.Round); drawOval(nail, Offset(fx - 0.33f * u, top + 0.16f * u), Size(0.66f * u, 0.80f * u)); drawLine(line.copy(alpha = 0.5f), Offset(fx - 0.35f * u, top + 2.4f * u), Offset(fx + 0.35f * u, top + 2.4f * u), 1.2f * k.d) }
    drawOval(skin, Offset(x - 2.3f * u, y + 4.5f * u), Size(4.6f * u, 2.6f * u)); drawLine(line, Offset(x + 2.0f * u, y + 7.4f * u), Offset(x + 0.6f * u, y + 4.4f * u), 1.45f * u, StrokeCap.Round); drawLine(skin, Offset(x + 2.0f * u, y + 7.4f * u), Offset(x + 0.6f * u, y + 4.4f * u), 1.45f * u - 3 * k.d, StrokeCap.Round); drawOval(nail, Offset(x + 0.20f * u, y + 3.95f * u), Size(0.62f * u, 0.70f * u))
    // The sleeve, with a border.
    drawRect(Color(0xFF1F8F86), Offset(x - 3.4f * u, end - 1.9f * u), Size(6.8f * u, 1.9f * u + 4 * k.d)); drawRect(Color(0xFFFFD66B), Offset(x - 3.4f * u, end - 1.9f * u), Size(6.8f * u, 0.45f * u)) }
private val TIPS = floatArrayOf(0.95f, 0.10f, 0f, 0.55f)
