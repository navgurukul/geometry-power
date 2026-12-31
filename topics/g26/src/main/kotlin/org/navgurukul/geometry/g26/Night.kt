package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Where is the spark at 2 o'clock? A coil burns evenly along its length. How far in the spark has come is quite another matter.

private enum class Beat { SPARK, HALF, PULL, SHARE, GIANT, ASK }
private val NIGHT = down(Color(0xFF17152B), Color(0xFF2A2140), Color(0xFF4A2B3F))
private val GREENS = arrayOf(Color(0xFF7FC08A), Color(0xFF3F8557)); private val GREEN_EDGE = Color(0xFF1D4A30); private val EMBER = Color(0xFFFF8A2B); private val SAUCER = Color(0xFF3B2A3A)
/** The direction, in degrees, in which the coil's outer end lies. */
private const val TAIL = -70f

@Composable
internal fun NightWay(stage: Stage) { val deep = stage.depth; val order = remember { when { deep <= 1 -> listOf(Beat.SPARK, Beat.PULL, Beat.HALF, Beat.ASK); deep == 2 -> listOf(Beat.SPARK, Beat.PULL, Beat.HALF, Beat.SHARE, Beat.ASK); else -> listOf(Beat.HALF, Beat.PULL, Beat.SHARE, Beat.GIANT, Beat.ASK) } }
    var at by remember { mutableIntStateOf(0) }; val beat = order[at]; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var spark by remember { mutableFloatStateOf(6f) }; var hour by remember { mutableFloatStateOf(0f) }; var moved by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var pulled by remember { mutableFloatStateOf(0f) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var guess by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(beat) { stage.asked() }
    if (beat == Beat.ASK) { val q = remember { Make.showing(Bug.DOUBLE, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.coil(guess)) }; return }
    fun next() { at++; moved = false; told = false; typed = ""; given = ""; hour = 0f }
    val goal = when (beat) { Beat.SPARK -> if (told) 4f else 0f; Beat.HALF -> if (told) 6f else 0f; Beat.SHARE -> Coil.hours(2.0).toFloat(); else -> 0f }; val burnt by rememberGlide(goal, stage.still, if (told) 3600 else 700)
    val here = told && abs(burnt - goal) < 0.02f; val inn = 6.0 - spark; val truth = 6.0 - Coil.at(4.0)
    fun run() { told = true; if (beat == Beat.SPARK) { guess = inn; val ok = stage.estimated(Sense.LENGTH, inn, truth); val q = Make.spark("Where is the spark at 2 am?", "1.8", "3", "cm in"); stage.answered(q, if (ok) "1.8" else if (abs(inn - 3) < 0.4) "3" else nice(inn), ok, stage = 2) }
        else { val ok = abs(hour - 6) < 0.6; stage.answered(Make.spark("When is it half-way in?", "4 am", "2 am", ""), if (ok) "4 am" else if (abs(hour - 4) < 0.6) "2 am" else Coil.clock(hour.toDouble()), ok, stage = 3) } }
    fun wrote(x: String, answer: String, wrong: String) { val q = Make.spark("", answer, wrong, ""); given = q.heard(x); val ok = given == answer; stage.answered(q, given, ok, stage = 3); if (ok) sounds.good() else sounds.pop() }
    val say = when (beat) {
        Beat.SPARK -> if (!told) "Lit at 10 at night, the coil burns 'evenly' until 6. Slide the spark to where it will be at '2 o'clock'." else if (!here) "It burns from the outside in, all night long…" else "Half the night is gone, but the spark is only '1.8 cm' from the edge. " + if (abs(inn - truth) < 0.45) "Well seen!" else "You said ${nice(inn)}."
        Beat.HALF -> if (!told) (if (deep >= 3) "A coil burns 'evenly' from 10 at night to 6. What time is it when the spark is 'half-way' to the middle?" else "And when will the spark be 'half-way' to the middle? Set the clock.") else if (!here) "It burns, a little at a time…" else (if (abs(hour - 6) < 0.6) "Yes, half-way in at '4 in the morning'." else "Half-way in at '4 in the morning', not at ${Coil.clock(hour.toDouble())}.") + " The outer half took 6 hours, the 'inside' only 2."
        Beat.PULL -> if (pulled <= 0f) "Why so slow at first? Pull its 'loose end', and lay one hour in each row." else if (pulled < 1f) "The first hour is not even half of the 'outer' turn. Pull on." else "Eight 'equal' rows, one for each hour. The outer turns hold far 'more'."
        Beat.SHARE -> if (given.isEmpty()) "Now the spark is '2 cm' from the middle, a third of 6. What 'share' of the coil is left?" else if (given == "1/9") "Yes, '1/9'. A third as far, a third as wide: a third of a third is 'left'." else "'${pretty(given)}'? A third as far, and a third as wide too. So a third of a third: '1/9'."
        Beat.GIANT -> if (given.isEmpty()) "A giant coil 'reaches 12 cm', not 6. Its band is just as thick. How many hours will it burn?" else if (given == "32") "Yes, '32 hours'. The small coil is its 'inner half', and that is only a 'quarter' of it." else "You said '$given'. But the small coil is only its 'inner half': a 'quarter' of it. So 4 × 8 = '32 hours'."
        Beat.ASK -> "" }
    val keys = (beat == Beat.SHARE || beat == Beat.GIANT) && given.isEmpty()
    Place(say, NIGHT, light = true, high = if (beat == Beat.SHARE || beat == Beat.GIANT) 236 else 76, lines = 3, pad = { when {
        keys && beat == Beat.SHARE -> Keys(typed, { typed = it }, "of it") { wrote(it, "1/9", "1/3") }; keys -> Keys(typed, { typed = it }, "hours") { wrote(it, "32", "16") }
        beat == Beat.SHARE -> { if (deep >= 3) Sum("left = (reach ÷ 6)²"); Sum("(3 ÷ 6)² = 1/4"); Sum("(2 ÷ 6)² = '1/9'"); Go("Go on") { next() } }
        beat == Beat.GIANT -> { Sum("'inner half': 8 hours"); Sum("'outer half': 3 × 8 = 24 hours"); Go("Go on") { next() } }
        beat == Beat.PULL -> if (pulled < 1f) Pick("Pull out an hour") { pulled = min(1f, ((pulled * 8).roundToInt() + 1) / 8f); sounds.pop(); buzz() } else Go("Go on") { next() }
        told -> Go("Go on", here) { next() }
        beat == Beat.SPARK -> Reach { Pick("Out", enabled = spark < 5.95f, says = "Spark further out") { spark = min(6f, spark + 0.3f); moved = true }; Pick("In", enabled = spark > 0.6f, says = "Spark further in") { spark = max(0.3f, spark - 0.3f); moved = true }; Go("Run the night", moved) { run() } }
        else -> Reach { Pick("Earlier", enabled = hour > 0f) { hour = max(0f, hour - 0.5f); moved = true }; Pick("Later", enabled = hour < 8f) { hour = min(8f, hour + 0.5f); moved = true }; Go("Run the night", moved) { run() } } } }) {
        NightScene(stage.still, beat, spark, hour, burnt, told, pulled, given.isNotEmpty(), onSpark = { spark = it; moved = true }, onHour = { if (it != hour) { hour = it; moved = true; if (it % 1f == 0f) buzz() } }, onPull = { p -> if ((p * 8).toInt() != (pulled * 8).toInt()) buzz(); pulled = p }) } }

@Composable
private fun BoxWithConstraintsScope.NightScene(still: Boolean, beat: Beat, spark: Float, hour: Float, burnt: Float, told: Boolean, pulled: Float, answered: Boolean, onSpark: (Float) -> Unit, onHour: (Float) -> Unit, onPull: (Float) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val smoke = rememberPens(); val set = rememberGeo(); val awake = rememberAwake(); val time by rememberFrames(!still, awake); if (told) awake.stir()
    // While it is pulled straight the coil makes room for its rows; both keep one scale.
    val open by rememberGlide(if (beat == Beat.PULL) 1f else 0f, still, 700); val giant by rememberGlide(if (beat == Beat.GIANT) 1f else 0f, still, 900); val clock = beat == Beat.SPARK || beat == Beat.HALF
    val big = min(w * 0.40f, (h - (if (clock) 100 else 12) * d) / 2.26f); val small = min(w * 0.33f, (h - 26 * d) / 4.60f); val spare = if (clock) h - 94 * d - 2.26f * big else 0f; val r = mix(mix(big, small, open), min(w * 0.42f, (h - 12 * d) / 2.26f) / 2, giant); val c = Offset(w / 2, mix(if (clock) 88 * d + spare * 0.55f + 1.13f * big else h / 2, 6 * d + 1.13f * small, open)).let { if (giant > 0) mix(it, Offset(w / 2, h / 2), giant) else it }
    val u = r / 6f; val band = (Coil.BAND * u * 0.80f).toFloat(); val face = Offset(w / 2, 44 * d + spare * 0.22f); val rf = 38 * d
    var from by remember { mutableFloatStateOf(0f) }; var base by remember { mutableFloatStateOf(0f) }; var dial by remember { mutableStateOf(false) }
    fun spot(rho: Float) = c + way(TAIL + (Coil.round(rho.toDouble()) % 360).toFloat()) * (rho * u)
    fun nearest(p: Offset): Float { val v = p - c; val f = (Math.toDegrees(kotlin.math.atan2(-v.y.toDouble(), v.x.toDouble())) - TAIL).let { ((it % 360) + 360) % 360 } / 360 * Coil.BAND; val k = ((v.getDistance() / u - f) / Coil.BAND).roundToInt(); return (f + k * Coil.BAND).toFloat().coerceIn(0.3f, 6f) }
    fun hourAt(p: Offset): Float { val v = p - face; val turn = ((Math.toDegrees(kotlin.math.atan2(v.x.toDouble(), -v.y.toDouble())) + 360) % 360); val from10 = ((turn - 300) % 360 + 360) % 360; return if (from10 > 300) 0f else min(8f, ((from10 / 30) * 2).roundToInt() / 2f) }
    val left = if (beat == Beat.PULL) 6f * kotlin.math.sqrt(1 - pulled) else Coil.at(burnt.toDouble()).toFloat()
    val says = when (beat) { Beat.SPARK -> "A round coil, 12 cm wide. The spark is ${nice(if (told) 6.0 - left else 6.0 - spark)} cm in from its outer end."; Beat.HALF -> "A round coil and a clock that says ${Coil.clock((if (told) burnt else hour).toDouble())}."; Beat.PULL -> "${(pulled * 8).toInt()} of 8 rows are laid. Every row is as long as the next."; Beat.SHARE -> "Of a coil that reached 6 cm only the middle is left, reaching 2 cm."; else -> "A coil that reaches 12 cm, and the small one beside its middle." }
    // Three sheets: stars, the coil, the ember. Only the first and the last flicker; the long spirals are drawn again only when something about them changes.
    Canvas(Modifier.fillMaxSize()) { for (i in 0 until 34) { val (a, b) = petal(i, 34); val s = 0.5f + 0.5f * sin(i * 2.3f + time * 0.8f); drawCircle(Color.White.copy(alpha = 0.10f + 0.22f * s), (0.8f + i % 3 * 0.5f) * d, Offset((b * w).toFloat(), (a * h * 0.55).toFloat())) } }
    val glows = giant <= 0.02f && (beat == Beat.SPARK || beat == Beat.HALF && told || beat == Beat.SHARE); val coal = spot(if (beat == Beat.SPARK && !told) spark else left)
    Canvas(Modifier.fillMaxSize().graphicsLayer().testTag("night").semantics { contentDescription = says }.wakes(awake).fingerFor(beat to told, onDown = { p -> when (beat) { Beat.SPARK -> { val ok = !told && (p - c).getDistance() < r + 30 * d; if (ok) onSpark(nearest(p)); ok }; Beat.HALF -> { val ok = !told && (p - face).getDistance() < rf + 16 * d; dial = ok; if (ok) onHour(hourAt(p)); ok }; Beat.PULL -> { from = p.y; base = pulled; pulled < 1f }; else -> false } },
        onMove = { p, _ -> when (beat) { Beat.SPARK -> onSpark(nearest(p)); Beat.HALF -> if (dial) onHour(hourAt(p)); Beat.PULL -> onPull((base + (p.y - from) / (h * 0.75f)).coerceIn(base, 1f)); else -> {} } }, onUp = { _, _ -> dial = false })) {
        // A clay saucer under the coil, and its shadow.
        val rs = if (giant > 0) mix(r, 2 * r, giant) else r; drawCircle(Color(0x50000000), rs * 1.13f, c + Offset(4 * d, 8 * d)); drawCircle(SAUCER, rs * 1.13f, c); drawCircle(Color(0xFF6A4A56), rs * 1.13f, c, style = Stroke(2.5f * d)); drawCircle(Color(0xFF2E2030), rs * 1.05f, c)
        if (giant > 0.02f) { spiral(pens.a, c, u, 0f, 12f); drawPath(pens.a, GREEN_EDGE.copy(alpha = giant), style = Stroke(band * 1.06f)); drawPath(pens.a, GREENS[1].copy(alpha = giant), style = Stroke(band * 0.8f)); if (!answered) drawCircle(Hue.reachLight, 6 * u, c, style = Stroke(2 * d, pathEffect = pens.fine)) else { spiral(pens.a, c, u, 0f, 6f); drawPath(pens.a, GREENS[0], style = Stroke(band * 0.8f)); drawCircle(Color.White, 6.05f * u, c, style = Stroke(2.4f * d)); plate(set, "8 h", c + Offset(0f, -2.6f * u), Hue.cover, d, 17f); plate(set, "24 h", c + Offset(0f, -9f * u), Hue.cover, d, 17f) }
            drawLine(Hue.reachLight, c, c + Offset(12 * u, 0f), 3 * d, StrokeCap.Round); plate(set, "12 cm", c + Offset(8.6f * u, 0f), Hue.reach, d, 15f); plate(set, "6 cm", c + Offset(0f, 6 * u), Hue.reach, d, 15f); return@Canvas }
        // Ash where it has burnt, then what is left of it, one tone for each hour.
        spiral(pens.a, c, u, left, 6f); if (left < 5.99f) drawPath(pens.a, Color.White.copy(alpha = 0.16f), style = Stroke(band * 0.45f, cap = StrokeCap.Round, pathEffect = pens.fine))
        // The joints between the hours would give the answer away, so they come with the night.
        if (beat != Beat.PULL && !told) { if (left > 0.05f) { spiral(pens.a, c, u, 0f, left); drawPath(pens.a, GREEN_EDGE, style = Stroke(band * 1.06f)); drawPath(pens.a, GREENS[1], style = Stroke(band * 0.8f)) } }
        else for (i in 0 until 8) { val hi = min(left, Coil.at(i.toDouble()).toFloat()); val lo = Coil.at(i + 1.0).toFloat(); if (hi <= lo) continue; spiral(pens.a, c, u, lo, hi); drawPath(pens.a, GREEN_EDGE, style = Stroke(band * 1.06f)); drawPath(pens.a, GREENS[i % 2], style = Stroke(band * 0.8f)) }
        if (glows) { val z = if (beat == Beat.SPARK && !told) spark else left
            if (beat == Beat.SPARK && told) { val g = spot(spark); drawCircle(Color.White, 11 * d, g, style = Stroke(2.4f * d, pathEffect = pens.fine)) }
            if (beat == Beat.SPARK) { val v = way(TAIL) * 1f; val e = c + v * r; val q = c + v * (z * u); if (r - z * u > 3 * d) { drawLine(Hue.reachLight, e, q, 3 * d, StrokeCap.Round); plate(set, "${nice(6.0 - z)} cm in", mix(e, q, 0.5f) + Offset(12 * d, 0f), Hue.reach, d, 16f, side = 1) } } }
        if (beat == Beat.HALF) { val q = way(TAIL + 180f + 25f); drawCircle(Hue.reachLight, 3 * u, c, style = Stroke(2.4f * d, pathEffect = pens.long)); drawLine(Hue.reachLight, c, c + q * (3 * u), 2.6f * d, StrokeCap.Round); plate(set, "3 cm", c + q * (1.6f * u), Hue.reach, d, 15f) }
        if (beat == Beat.SHARE) plate(set, "2 cm", c + way(110f) * (2.9f * u), Hue.reach, d, 15f)
        if (clock) { face(face, rf, d, if (told) burnt else hour, beat == Beat.HALF && !told, pens, set, if (beat == Beat.HALF && told && abs(hour - 6) >= 0.6f) hour else null); plate(set, if (beat == Beat.SPARK && !told) "2 am?" else Coil.clock((if (told) (burnt * 4).roundToInt() / 4f else hour).toDouble()), face + Offset(rf + 12 * d, 0f), Hue.ink, d, 17f, side = 1) }
        if (beat == Beat.PULL) { // Eight rows, each as long as one hour burns.
            val y0 = 6 * d + 2.26f * small + 12 * d; val row = (Coil.ROW * u).toFloat(); val x0 = min((w - row) / 2 + 20 * d, w - row - 8 * d); val gap = (h - y0 - 6 * d) / 8f; val done = pulled * 8
            for (i in 0 until 8) { val y = y0 + (i + 0.5f) * gap; drawLine(Color.White.copy(alpha = 0.22f), Offset(x0, y), Offset(x0 + row, y), 1.4f * d, pathEffect = pens.fine); val k = (done - i).coerceIn(0f, 1f); val b = set.set(if (i == 0) "10 pm" else if (i == 2) "midnight" else if (i < 2) "11" else "${i - 2} am", org.navgurukul.geometry.kit.sans(androidx.compose.ui.unit.TextUnit(12.5f, androidx.compose.ui.unit.TextUnitType.Sp), Color(0xFFE9DFF2))); b.draw(this, Offset(max(3 * d, x0 - b.w - 6 * d), y - b.h / 2))
                if (k > 0) { drawLine(GREEN_EDGE, Offset(x0, y), Offset(x0 + row * k, y), min(band * 1.06f, gap * 0.9f)); drawLine(GREENS[i % 2], Offset(x0, y), Offset(x0 + row * k, y), min(band * 0.8f, gap * 0.68f)) } }
            if (pulled < 1f) { val i = min(7, done.toInt()); val e = Offset(max(x0 + 14 * d, x0 + row * (done - i)), y0 + (i + 0.5f) * gap); val s = spot(left); pens.b.rewind(); pens.b.moveTo(s.x, s.y); pens.b.cubicTo(s.x + 40 * d, s.y + 50 * d, e.x + 50 * d, e.y - 50 * d, e.x, e.y); if (pulled > 0) drawPath(pens.b, GREENS[1], style = Stroke(3 * d)); grip(if (pulled > 0) e else s, d, EMBER) } } }
    if (glows) Canvas(Modifier.fillMaxSize()) { ember(coal, d, time, smoke) }
    if (beat == Beat.PULL && pulled < 1f) QuietSpot("The loose end of the coil", spot(left)) { onPull(min(1f, ((pulled * 8).toInt() + 1) / 8f)) } }

/** The middle line of the coil between two distances from its middle. */
private fun spiral(p: Path, c: Offset, u: Float, lo: Float, hi: Float) { p.rewind(); val a = Coil.round(lo.toDouble()); val b = Coil.round(hi.toDouble()); val n = max(1, ((b - a) / 9).toInt()); for (i in 0..n) { val g = a + (b - a) * i / n; val q = c + way(((TAIL + g) % 360).toFloat()) * (Coil.out(g) * u).toFloat(); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) } }
private fun DrawScope.ember(at: Offset, d: Float, t: Float, p: Pens) { val b = 0.5f + 0.5f * sin(t * 5f); drawCircle(EMBER.copy(alpha = 0.10f), (34 + 4 * b) * d, at); drawCircle(EMBER.copy(alpha = 0.20f), (22 + 3 * b) * d, at); drawCircle(Color(0xFFFF5A1F), 9 * d, at); drawCircle(Color(0xFFFFE08A), (4 + b) * d, at)
    p.b.rewind(); p.b.moveTo(at.x, at.y - 9 * d); for (i in 1..12) { val y = i * 6f * d; p.b.lineTo(at.x + sin(i * 0.8f - t * 2.2f) * i * 0.9f * d, at.y - 9 * d - y) }; drawPath(p.b, Color.White.copy(alpha = 0.22f), style = Stroke(3 * d, cap = StrokeCap.Round, join = ROUND_PEN)) }
private fun DrawScope.face(c: Offset, r: Float, d: Float, h: Float, hot: Boolean, p: Pens, set: GeoSetter, said: Float? = null) { drawCircle(Color(0xFFFFF4DC), r, c); drawArc(Hue.deep.copy(alpha = 0.22f), 210f, 240f, true, c - Offset(r, r) * 0.96f, Size(r, r) * 1.92f); drawCircle(if (hot) EMBER else Color(0xFF6A4A56), r, c, style = Stroke(3 * d))
    for (i in 1..12) { val z = way(90f - i * 30f); drawLine(Hue.ink, c + z * (r * 0.84f), c + z * (r * 0.95f), (if (i % 3 == 0) 2.4f else 1.2f) * d) }; for ((i, s) in listOf(12 to "12", 6 to "6", 10 to "10")) { val b = set.set(s, org.navgurukul.geometry.kit.display(androidx.compose.ui.unit.TextUnit(11.5f, androidx.compose.ui.unit.TextUnitType.Sp), Hue.ink)); val z = c + way(90f - i * 30f) * (r * 0.66f); b.draw(this, z - Offset(b.w / 2, b.h / 2)) }
    // Where they had set the clock.
    if (said != null) { val q = way(90f - (10 + said) * 30f); drawLine(Hue.deep, c + q * (r * 0.2f), c + q * (r * 0.62f), 3 * d, StrokeCap.Round, p.fine); drawCircle(Hue.deep, 4 * d, c + q * (r * 0.95f)) }
    val z = way(90f - (10 + h) * 30f); drawLine(Hue.rim, c, c + z * (r * 0.60f), 4 * d, StrokeCap.Round); drawCircle(Hue.rim, 4 * d, c); if (hot) grip(c + z * (r * 0.95f), d * 0.7f, EMBER) }
