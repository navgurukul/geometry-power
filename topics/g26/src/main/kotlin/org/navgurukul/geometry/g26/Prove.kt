package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Four tasks that look like nothing practised here. No hints; what was meant is shown afterwards.

internal object Proofs {
    /** Metres of ribbon, [thick] cm thick, on a roll that reaches [b] cm round a core that reaches [c]. */
    fun ribbon(b: Double, c: Double, thick: Double) = PI * (b * b - c * c) / thick / 100
    /** What the wrong rule of [Bug.RING] makes of it. */
    fun ribbonWrong(b: Double, c: Double, thick: Double) = PI * (b - c) * (b - c) / thick / 100
    /** Of a square 12 cm wide, cut into n × n round biscuits: what is wasted, and how much edge there is. */
    fun waste(n: Int) = 144 - n * n * PI * (6.0 / n) * (6.0 / n)
    fun crisp(n: Int) = n * n * 2 * PI * 6 / n
    val roll = Q(Make.RING, 0.7, "13.2", mapOf(Bug.RING to "5.7"), Task.Ring(5, 2, 0.0, false), "", "m", emptyList(), 3)
    val tray = Q(Make.ROUND, 0.6, "same", emptyMap(), Task.Round(6, true), "", "", emptyList(), 3)
    val crust = Q(Make.TIMES, 0.6, "nine", mapOf(Bug.SQUARE to "same"), Task.Times(3.0, false, true, 2, 360), "", "", emptyList(), 3)
    val buy = Q(Make.MORE, 0.5, "4", mapOf(Bug.DOUBLE to "2"), Task.More(1, 20, 40, 40 to 120, true), "", "", emptyList(), 3)
    val slice = Q(Make.TIMES, 0.65, "2", mapOf(Bug.DOUBLE to "1", Bug.SQUARE to "1"), Task.Times(2.0, false, false, 6, 60), "", "", emptyList(), 3)
    val bend = Q(Make.EDGE, 0.6, "same", emptyMap(), Task.Slice(6, 60, Task.Ask.ARC), "", "", emptyList(), 3)
    /** A typed answer in the writing of [q], with [by] as the room for rounding. */
    fun heard(q: Q, text: String, by: Double): String { val v = read(text) ?: return text; if (close(v, q.truth, by)) return q.answer; return q.bugAnswers.values.firstOrNull { b -> close(v, read(b)!!, by) } ?: text } }

@Composable
internal fun Proving(stage: Stage) { val which = remember { stage.rng.nextInt(4) }; when (which) { 0 -> Ribbon(stage); 1 -> Biscuits(stage); 2 -> Dosas(stage); else -> Wider(stage) } }
private val SHOP = down(Color(0xFFFDF1F3), Color(0xFFF6DCE4), Color(0xFFE7BBCB)); private val KITCHEN = down(Color(0xFFFFF6DC), Color(0xFFFBE6B0), Color(0xFFEFCB80))

@Composable private fun Ribbon(stage: Stage) { var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val q = Proofs.roll; val ok = given == q.answer; LaunchedEffect(Unit) { stage.asked() }; val run by rememberRun(given.ifEmpty { null }, stage.still, 2600)
    val say = if (given.isEmpty()) "A roll of 'ribbon' reaches 5 cm, its card core 2 cm. The ribbon is '½ mm' thick. How many metres long is it?" else if (ok) "Yes, about '13 metres'. Pulled straight, the ring becomes a long, thin box." else if (given == "5.7") "'5.7' takes a round that reaches 3. The outer turns are longer: it is about '13 metres'." else "You said '${pretty(given)}'. Pulled straight, the ring is a long, thin box: about '13 metres'."
    Place(say, SHOP, high = 236, lines = 3, pad = { if (given.isEmpty()) Keys(typed, { typed = it }, "m") { given = Proofs.heard(q, it, 0.05); stage.answered(q, given, stage = 3); if (given == q.answer) sounds.good() else sounds.pop() } else { Sum("π × (5² − 2²) = 21π ≈ 66 cm²"); Sum("66 cm² ÷ 0.05 cm = 1,320 cm"); Sum("'13.2 m'"); Go("Go on") { stage.done(Keepsake("What is rolled up covers the same when it is pulled straight.", "long × thick = πb² − πc²", "A roll that reached 5 cm, core 2 cm, held 13 metres of ribbon.")) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val u = min(w - 60 * d, h - 60 * d) / 10.4f; val c = Offset(w / 2, h / 2 - 12 * d)
        Canvas(Modifier.fillMaxSize().testTag("ribbon").semantics { contentDescription = "A roll of ribbon that reaches 5 cm from its middle, round a card core that reaches 2 cm." }) { val out = 5f - 1.2f * ease(run); val satin = Color(0xFFD94A78); val dark = Color(0xFF9C2450)
            // The loose end runs off the screen: nobody could see 13 metres of it here.
            val y = c.y + out * u; val end = mix(c.x + 1.2f * u, w + 20 * d, ease(part(run, 0f, 0.4f))); drawLine(dark, Offset(c.x, y - 1 * d), Offset(end, y - 1 * d), 6 * d); drawLine(Color(0xFFF49BB6), Offset(c.x, y - 2 * d), Offset(end, y - 2 * d), 2 * d); drawCircle(Color(0x33502030), out * u, c + Offset(3 * d, 6 * d)); drawCircle(satin, out * u, c); var r = out; while (r > 2.1f) { drawCircle(dark.copy(alpha = 0.55f), r * u, c, style = Stroke(1.3f * d)); r -= 0.16f }; for (k in 0..2) { val q2 = (3.2f + 0.5f * k) * out / 5f * u; drawArc(Color.White.copy(alpha = 0.16f), 200f + 8 * k, 50f, false, c - Offset(q2, q2), Size(2 * q2, 2 * q2), style = Stroke(9 * d * out / 5f)) }
            drawCircle(Color(0xFFC9A477), 2 * u, c); drawCircle(Color(0xFF8E6A3F), 2 * u, c, style = Stroke(3 * d)); drawCircle(Color(0xFFFDF1F3), 1.5f * u, c); drawCircle(Color(0xFF8E6A3F), 1.5f * u, c, style = Stroke(2 * d))
            if (given.isEmpty()) { val a = way(35f); val b = way(150f); drawLine(Hue.reach, c, c + a * (5 * u), 3 * d, StrokeCap.Round); drawLine(Hue.reach, c, c + b * (2 * u), 3 * d, StrokeCap.Round); drawCircle(Hue.reach, 4 * d, c); plate(set, "5 cm", c + a * (3.6f * u), Hue.reach, d, 15f); plate(set, "2 cm", c + b * (1.4f * u) + Offset(0f, 13 * d), Hue.reach, d, 14f) } else if (run > 0.4f) plate(set, "still going: 13 m", Offset(w * 0.74f, y + 20 * d), Hue.rim, d, 15f) } } }

private fun DrawScope.tray(p: Pens, o: Offset, s: Float, n: Int) { val d = p.d; drawRoundRect(Color(0x33502030), o + Offset(2 * d, 4 * d), Size(s, s), CornerRadius(4 * d)); drawRoundRect(Color(0xFFF7DFA9), o, Size(s, s), CornerRadius(4 * d)); drawRoundRect(Color(0xFFC99B4C), o, Size(s, s), CornerRadius(4 * d), style = Stroke(2 * d)); val r = s / n / 2; for (i in 0 until n) for (j in 0 until n) { val c = o + Offset((2 * i + 1) * r, (2 * j + 1) * r); drawCircle(Color(0xFFD99A45), r - 1 * d, c); drawCircle(Hue.rim, r - 1 * d, c, style = Stroke(2.6f * d)); for (k in 0 until 5) drawCircle(Color(0xFF8A5316), min(2.2f * d, r * 0.12f), c + way(72f * k + 20) * (r * 0.5f)) } }
@Composable private fun Biscuits(stage: Stage) { var first by remember { mutableStateOf("") }; var second by remember { mutableStateOf("") }; val sounds = LocalSounds.current; var step by remember { mutableIntStateOf(0) }; LaunchedEffect(step) { if (step % 2 == 0) stage.asked() }; val names = listOf("one" to "The one", "four" to "The four", "nine" to "The nine")
    val say = when (step) { 0 -> "From a '12 cm' square of dough, cut one big biscuit, four, or nine. Which cut 'wastes' the least dough?"; 1 -> if (first == "same") "Yes, all waste '31 cm²'. Every biscuit takes the same share of its own small square." else "All waste the same: '31 cm²'. Every biscuit takes the same share of its own small square."; 2 -> "And which tray has the longest crisp 'edge', all its biscuits together?"; else -> if (second == "nine") "Yes, the 'nine'. The 'cover' stays the same, but more small rims make more thread." else "The 'nine'. The 'cover' stays the same, but more small rims make more thread." }
    Place(say, KITCHEN, high = 130, lines = 3, pad = { when (step) { 0, 2 -> Reach { for ((id, t) in names + ("same" to "All the same")) Pick(t) { val q = if (step == 0) Proofs.tray else Proofs.crust; stage.answered(q, id, guess = 0.25, stage = 3); if (id == q.answer) sounds.good() else sounds.pop(); if (step == 0) first = id else second = id; step++ } }; 1 -> Go("Go on") { step = 2 }
        else -> Go("Go on") { stage.done(Keepsake("Cut a square into one round or many: they cover the same share of it. The rims grow.", "n × n rounds: cover the same, rim × n", "1, 4 or 9 biscuits: 31 cm² wasted each time, but 38, 75 or 113 cm of edge.")) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val s = min((w - 48 * d) / 2, (h - 96 * d) / 2)
        Canvas(Modifier.fillMaxSize().testTag("trays").semantics { contentDescription = "Three trays of the same size: one big biscuit, four, and nine." }) { val y = (h - 2 * s - 84 * d) / 2; for ((n, o) in listOf(1 to Offset((w - 2 * s - 16 * d) / 2, y), 2 to Offset((w + 16 * d) / 2, y), 3 to Offset((w - s) / 2, y + s + 42 * d))) { tray(pens, o, s, n); val t = when (step) { 1 -> "31 cm² wasted"; 3 -> "edge ${nice(Proofs.crisp(n), 0)} cm"; else -> if (n == 1) "12 cm wide" else "${12 / n} cm wide each" }; plate(set, t, o + Offset(s / 2, s + 19 * d), if (step == 3) Hue.rim else if (step == 1) Hue.cover else Hue.ink, d, 14f) } } } }

@Composable private fun Dosas(stage: Stage) { var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; val q = Proofs.buy; val sounds = LocalSounds.current; val ok = given == q.answer; LaunchedEffect(Unit) { stage.asked() }; val run by rememberRun(given.ifEmpty { null }, stage.still, 1800); var buy by remember { mutableStateOf("") }
    val say = if (given.isEmpty()) "Dosas, just as thick: '20 cm' wide for ₹40, '40 cm' for ₹120. How many small ones make up the big one?" else if (buy.isEmpty()) (if (ok) "Yes, '4'." else "'4', for it grows along and across.") + " So which one is the better buy?" else if (buy == "big") "Yes: '4' small ones would cost ₹160. The big one costs only ₹120." else "'4' small ones hold as much, and cost ₹160. The big one is only ₹120."
    Place(say, KITCHEN, under = if (given.isEmpty()) "'Sketch' it here, if you like." else "", high = 236, lines = 3, pad = { if (given.isEmpty()) Keys(typed, { typed = it }, "small") { given = Proofs.heard(q, it, 0.015); stage.answered(q, given, stage = 3); if (given == q.answer) sounds.good() else sounds.pop() } else if (buy.isEmpty()) Reach { Pick("The small one") { buy = "small"; sounds.pop() }; Pick("The big one") { buy = "big"; sounds.good() } } else { Sum("4 × ₹40 = '₹160'"); Go("Go on") { stage.done(Keepsake("Twice as wide, just as thick: four times as much to eat.", "", "A 40 cm dosa for ₹120 beats four of 20 cm for ₹160.")) } } }) {
        if (given.isEmpty()) SketchPad({}, Modifier.fillMaxSize().padding(horizontal = 10.dp), color = Hue.deep, tidy = false, says = "Paper to sketch on") else { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val r = min((w - 50 * d) / 6.4f, (h - 40 * d) / 4f)
            Canvas(Modifier.fillMaxSize().testTag("dosas").semantics { contentDescription = "A small dosa and one twice as wide, each in a tight square. Four small squares fill the big one." }) { val a = Offset(w / 2 - 3.2f * r + r, h / 2 + r); val b = Offset(w / 2 + 1.2f * r, h / 2); thing(pens, a, 0f, r, 0f, 360f, Skin.FOOD); thing(pens, b, 0f, 2 * r, 0f, 360f, Skin.FOOD); drawRect(Hue.deep, a - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2.6f * d)); drawRect(Hue.deep, b - Offset(2 * r, 2 * r), Size(4 * r, 4 * r), style = Stroke(2.6f * d)); for (i in 0..3) if (run * 4 >= i + 0.6f) { val o = b + Offset((if (i % 2 == 0) -2 else 0) * r, (if (i < 2) -2 else 0) * r); drawRect(Hue.deep, o, Size(2 * r, 2 * r), style = Stroke(2 * d, pathEffect = pens.long)); plate(set, "${i + 1}", o + Offset(r, r), Hue.deep, d, 18f) }; plate(set, "₹40", a + Offset(0f, -r - 14 * d), Hue.cover, d, 16f); plate(set, "₹120", b + Offset(0f, -2 * r), Hue.cover, d, 16f) } } } }

@Composable private fun Wider(stage: Stage) { var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var crust by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val q = Proofs.slice; val ok = given == q.answer; var step by remember { mutableIntStateOf(0) }; LaunchedEffect(step) { stage.asked() }; val run by rememberRun(if (step == 1 || step == 3) step else null, stage.still, 1600)
    val say = when (step) { 0 -> "Your pizza slice 'reaches twice' as far as mine, but opens 'half' as wide. How many times as much is it?"; 1 -> (if (ok) "Yes, '2 times'." else "'2 times'.") + " Twice the reach gives 4 times as much. Half the turn takes half of it away."; 2 -> "And the bent 'crust' of your slice, against mine?"; else -> (if (crust == "same") "Yes, '" else "It is '") + "just as long'. Twice the 'rim', but half of the turn." }
    Place(say, KITCHEN, under = if (step == 0) "'Sketch' it here, if you like." else "", high = 236, lines = 3, pad = { when (step) { 0 -> Keys(typed, { typed = it }, "times") { given = Proofs.heard(q, it, 0.015); stage.answered(q, given, stage = 3); if (given == q.answer) sounds.good() else sounds.pop(); step = 1 }; 1 -> { Sum("2 × 2 ÷ 2 = '2'"); Go("Go on") { step = 2 } }; 2 -> Reach { for ((id, t) in listOf("shorter" to "Shorter", "same" to "Just as long", "longer" to "Longer")) Pick(t) { crust = id; stage.answered(Proofs.bend, id, guess = 1 / 3.0, stage = 3); if (id == "same") sounds.good() else sounds.pop(); step = 3 } }
        else -> { Sum("'crust': 2 ÷ 2 = '1' times"); Go("Go on") { stage.done(Keepsake("Reach counts twice in what a slice covers, and once in its crust.", "", "Twice the reach, half the turn: 2 times as much to eat, and the same crust.")) } } } }) {
        if (step == 0) SketchPad({}, Modifier.fillMaxSize().padding(horizontal = 10.dp), color = Hue.deep, tidy = false, says = "Paper to sketch on") else { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val r = min((h - 50 * d) / 2f, (w - 76 * d) / 2.04f)
            Canvas(Modifier.fillMaxSize().testTag("wider").semantics { contentDescription = "My slice opens 60 degrees. Yours reaches twice as far and opens 30 degrees." }) { val y = h / 2 + r - 4 * d; val a = Offset(w / 2 - 0.52f * r - 14 * d, y); val b = Offset(w / 2 + 0.5f * r + 14 * d, y); thing(pens, a, 0f, r, 60f, 60f, Skin.FOOD); thing(pens, b, 0f, 2 * r, 75f, 30f, Skin.FOOD); plate(set, "mine", a + Offset(0f, 13 * d), Hue.ink, d, 15f); plate(set, "yours", b + Offset(0f, 13 * d), Hue.ink, d, 15f)
                if (step == 1 && run > 0.3f) { // Yours holds mine twice over: the inner part is half of mine, the outer part one and a half.
                    drawArc(Hue.deep, -75f, -30f, false, b - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3 * d)); plate(set, "½ of mine", b + way(90f) * (r * 0.62f), Hue.cover, d, 13f); plate(set, "1½ of mine", b + way(90f) * (r * 1.5f), Hue.cover, d, 14f) }
                if (step >= 2) { drawArc(Hue.rim, -60f, -60f, false, a - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(7 * d, cap = StrokeCap.Round)); drawArc(Hue.rim, -75f, -30f, false, b - Offset(2 * r, 2 * r), Size(4 * r, 4 * r), style = Stroke(7 * d, cap = StrokeCap.Round)) } } } } }
