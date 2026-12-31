package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.measure
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.atan2
import kotlin.math.round

// "Measure it without crossing": a cap, a tilt, a turn. The same height, the same square corner and the same tilt make the same triangle on the other side.

private enum class Do { AIM, GUESS, BENT, FIX, SEEN, WHY }
/** Parts of her triangle: eye E, feet F, the spot S she looks at. */
private val KEPT = setOf("EF", "F", "E")
/** How far along the floor there is room to point. */
private const val REACH = 2.55

/** Depth 1: aim the cap, turn, and guess where it points. Depth 2: the height and the tilt were lost in turning, and must be put back. Depth 3: the knees bend; guess, see that it is another triangle, and put it right. */
@Composable internal fun Brim(stage: Stage) { val t = Hue.room; val sounds = LocalSounds.current; val deep = stage.depth.coerceIn(1, 3); val eye = remember { listOf(1.2, 1.3, 1.4, 1.5).random(stage.rng) }; val wide = remember { if (deep == 3) listOf(1.6, 2.0).random(stage.rng) else stage.rng.nextInt(16, 23) / 10.0 }; val who = remember { World.NAMES.random(stage.rng) }
    // [high]: how high the eye is now. [tilt]: how far away the cap would point from the full height.
    var step by remember { mutableStateOf(if (deep == 2) Do.FIX else if (deep == 3) Do.GUESS else Do.AIM) }; var high by remember { mutableDoubleStateOf(if (deep == 1) eye else eye * 0.75) }; var tilt by remember { mutableDoubleStateOf(if (deep == 1) 0.75 else if (deep == 2) wide * 0.6 else wide) }
    var mark by remember { mutableStateOf<Double?>(null) }; val turn = rememberEase(if (deep == 1) 0.0 else 1.0, stage.still); val ray = rememberEase(if (deep == 2) 1.0 else 0.0, stage.still); var kept by remember { mutableStateOf(emptySet<String>()) }; var last by remember { mutableStateOf("") }; var close by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }
    val tilted = abs(tilt - wide) < 1e-9; val tall = abs(high - eye) < 1e-9; val spot = tilt * high / eye
    val (say, under) = when (step) {
        Do.AIM -> if (tilted) "The edge of the cap points at the far side. Hold that tilt!" to "" else "How wide is the wet paint? Drag the edge of the cap until it points at the far side." to ""
        Do.GUESS -> (if (mark != null) "Slide the flag until you are happy." else if (deep == 3) "$who turned round with the same tilt, but bent both knees. Tap the floor where the cap points now." else "$who turned round and did not move the cap. Tap the dry floor where it will point now.") to ""
        Do.BENT -> "Nearer: only ${num(round(spot * 10) / 10)} m. The eye is lower, so this is another triangle." to ""
        Do.FIX -> (when { tilted && tall -> "The height, the tilt and the square corner all match."; tilted -> "The tilt is the same, but the eye is lower. Drag the head up to its old height."; abs(spot - wide) < 0.06 -> "It points just as far, but these are two different triangles. Match the height and the tilt."; tall -> "The height is the same, but the tilt is not. Drag the edge of the cap."
            else -> if (moved) "Drag the head and the edge of the cap until both triangles match." else "$who turned round, but stooped, and the cap slipped. Drag head and cap until both triangles match." }) to ""
        Do.SEEN -> (if (close && deep == 1) "You saw it coming: it points ${num(wide)} m away." else "It points ${num(wide)} m away.") + " So the wet paint is ${num(wide)} m wide too." to ""
        Do.WHY -> (if (kept.size == 3) "Two corners and the side between them: 'ASA'. Only one triangle has them, so both are the same." else last.ifEmpty { "Why is it just as far? Tap the three parts that $who kept the same." }) to "" }
    fun finish() = stage.done(Keepsake("The same height, square corner and tilt make the same triangle, so the far side can be measured on this side.", "ASA", "$who found ${num(wide)} m of wet paint without stepping on it."))
    Place(t, say, under, 62, pad = { when (step) {
        Do.AIM -> Go(t, "Turn round", tilted) { step = Do.GUESS; turn.go(1.0, 800) }
        Do.GUESS -> Go(t, "Look down again", mark != null && !turn.busy) { close = stage.estimated(Sense.LENGTH, mark!!, spot); step = if (deep == 3) Do.BENT else Do.SEEN; ray.go(1.0, 900) { if (deep == 3) sounds.thud() else sounds.good() } }
        Do.BENT -> Go(t, "Put it right", !ray.busy) { step = Do.FIX }
        Do.FIX -> Go(t, "Measure the dry floor", tilted && tall) { step = Do.SEEN; sounds.good() }
        Do.SEEN -> Go(t, if (deep == 1) "Keep this" else "Why is that?", !ray.busy) { if (deep == 1) finish() else step = Do.WHY }
        Do.WHY -> Go(t, "Keep this", kept.size == 3) { finish() } } }) { size ->
        RoomScene(size, eye, wide, step, high, tilt, if (step == Do.GUESS || step == Do.BENT || deep == 1) mark else null, turn, ray, if (step == Do.SEEN) KEPT else kept,
            onTilt = { x -> val v = x.coerceIn(0.35, REACH * eye / high); moved = true; tilt = if (abs(v - wide) < 0.09) wide.also { if (tilt != wide) sounds.pop() } else v }, onHigh = { y -> val v = y.coerceIn(eye * 0.72, eye); moved = true; high = if (eye - v < 0.07) eye.also { if (high != eye) sounds.pop() } else v }, onMark = { x -> mark = x.coerceIn(0.3, REACH) },
            onPart = { p -> if (p in KEPT) { if (p !in kept) sounds.rung(kept.size); kept = kept + p; last = when (p) { "EF" -> "The height of the eye: the same person, standing the same way."; "F" -> "The corner at the feet: square on both sides."; else -> "The tilt: the cap points down just as steeply." } } else { sounds.thud(); last = when (p) { "FS" -> "That is the distance we wanted to know. Nobody carried it round."; else -> "Nobody measured that line. What was kept the same?" } } }) } }

@Composable private fun BoxScope.RoomScene(size: Size, eye: Double, wide: Double, step: Do, high: Double, tilt: Double, mark: Double?, turn: Ease, ray: Ease, lit: Set<String>, onTilt: (Double) -> Unit, onHigh: (Double) -> Unit, onMark: (Double) -> Unit, onPart: (String) -> Unit) { val names = rememberNames(); val head = remember(step) { mutableStateOf(false) }
    val plot = remember(size) { Plot.fit(Span(P(-2.7, -1.4), P(2.7, 2.45)), size, 0f) }; val f = P.O; val floor = plot.at(f).y; val first = P(0.0, eye); val e = P(0.0, high); val far = tilt * high / eye; val right = P(wide, 0.0); val left = P(-far, 0.0)
    val spots = if (step != Do.WHY) emptyList() else listOf(Triple("EF", "Height of the eye", P(0.12, eye * 0.42)), Triple("F", "Corner at the feet", P(-0.5, 0.12)), Triple("E", "Tilt of the cap", P(0.0, eye)), Triple("FS", "Distance on the floor", P(-wide * 0.88, -0.33)), Triple("ES", "Line of sight", (e + left) / 2.0 + P(-0.12, 0.1)))
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A room from the side. Wet paint lies to the right, dry floor to the left." + (when (step) { Do.SEEN, Do.WHY -> " Both spots are the same distance from the feet."; Do.BENT -> " The new spot is nearer."; Do.FIX -> " The eye is ${num(round(high * 10) / 10)} m high and was ${num(eye)} m."; else -> "" }); shows(Seen(step.name, plot::at, wide, eye)) }
        .fingerFor(step, onDown = { o -> val p = plot.back(o); head.value = p.y > 0.4 && (p far e) < (p far left); if (step == Do.GUESS && p.x < 0) onMark(-p.x); step == Do.AIM || step == Do.GUESS || step == Do.FIX }, onMove = { o, _ -> val p = plot.back(o); when (step) { Do.AIM -> { val d = p - first; if (d.y < -0.05) onTilt(d.x * eye / -d.y) else if (d.x > 0) onTilt(REACH) }; Do.GUESS -> if (p.x < 0) onMark(-p.x); Do.FIX -> if (head.value) onHigh(p.y) else if (high - p.y > 0.05) onTilt(-p.x * eye / (high - p.y)); else -> Unit } },
            onUp = { o, tapped -> val p = plot.back(o); if (tapped && step == Do.AIM && p.x > 0.2 && p.y < 0.5) onTilt(p.x); if (tapped && step == Do.FIX) { if (head.value) onHigh(p.y) else if (p.x < -0.2 && p.y < 0.5) onTilt(-p.x * eye / high) } })) {
        plot.ink.clear(); val u = plot.px(1.0); room(plot, floor, u); wet(plot, wide, floor); val turned = step >= Do.BENT; val seen = turned && ray.v >= 1
        // The first look, across the paint.
        if (turned) area(plot, listOf(first, f, right), Color(0x330A5560))
        if (step != Do.GUESS || turn.v < 1 || high == eye) sight(plot, first, if (step == Do.AIM) P(tilt, 0.0) else right, if (step == Do.AIM) 1f else 0.55f) else sight(plot, first, right, 0.35f)
        if (turned) { if (seen) area(plot, listOf(e, f, left), Color(0x40A3123F)); sight(plot, e, e + (left - e) * ray.v, 1f); if (seen) dot(plot, left, Hue.roseDark, 6.dp) }
        // Once her triangle is the thing to look at, she stands back.
        val pale = step >= Do.SEEN; if (pale) drawContext.canvas.saveLayer(Rect(Offset.Zero, this.size), Paint().apply { alpha = 0.4f }); girl(plot, eye, high, if (turn.v > 0.5) -1f else 1f, abs(1 - 2 * turn.v).toFloat().coerceAtLeast(0.08f), tilt); if (pale) drawContext.canvas.restore()
        if (step == Do.AIM) grip(plot, P(tilt, 0.0)); if (step == Do.FIX) { grip(plot, e); grip(plot, left) }
        mark?.let { flag(plot, P(-it, 0.0), step == Do.GUESS) }
        val tags = ArrayList<Tag>(); val told = seen && step != Do.FIX
        if (told) { val at = measure(plot, f, left, 20.dp, Hue.room.ink); tags += near(num(round(far * 10) / 10) + " m", (at.first + at.second) / 2.0, -90.0, Hue.room.ink, 19f, "l") }
        if (told && step != Do.BENT) { val b = measure(plot, right, f, 20.dp, Color.White); tags += near(num(wide) + " m", (b.first + b.second) / 2.0, -90.0, Color.White, 19f, "r") } else if (step != Do.FIX) tags += near("?", P(wide / 2, -0.35), -90.0, Color.White, 24f, "q")
        // The sizes that have to match, side by side under the two triangles.
        if (step == Do.FIX) { fun deg(x: Double) = "${round(Math.toDegrees(atan2(x, eye))).toInt()}° tilt"
            tags += near("${num(eye)} m high", P(wide / 2, -0.42), -90.0, Color.White, 17f, "h0"); tags += near(deg(wide), P(wide / 2, -0.92), -90.0, Color.White, 17f, "t0"); tags += near("${num(round(high * 10) / 10)} m high", P(-1.3, -0.42), -90.0, Hue.room.ink, 17f, "h1"); tags += near(deg(tilt), P(-1.3, -0.92), -90.0, Hue.room.ink, 17f, "t1") }
        val good = Hue.good; if (step == Do.WHY || told && step == Do.SEEN) for (s in listOf(right, left)) { if ("EF" in lit) side(plot, e, f, good, 6.dp); if ("F" in lit) corner(plot, e, f, s, good, size = 20.dp); if ("E" in lit) corner(plot, f, e, s, good, size = 34.dp) }
        // Five places to tap, until they are found.
        for ((k, _, at) in spots) if (k !in lit) { val o = plot.at(at); drawCircle(Color(0xCCFFFFFF), 11.dp.toPx(), o); drawCircle(Hue.roseDark, 11.dp.toPx(), o, style = Stroke(2.dp.toPx())) }
        names(plot, names, tags, Color(0x00FFFFFF)) }
    if (step == Do.AIM) QuietSpot("Point the cap at the far side of the paint", plot.at(right)) { onTilt(wide) }
    if (step == Do.GUESS) QuietSpot("Put the flag on the dry floor", plot.at(P(-1.5, 0.0))) { onMark(1.5) }
    if (step == Do.FIX) { QuietSpot("Stand as tall as before", plot.at(first)) { onHigh(eye) }; QuietSpot("Tilt the cap as before", plot.at(P(-wide * high / eye, 0.0))) { onTilt(wide) } }
    for ((k, says, at) in spots) Spot(says, plot.at(at)) { onPart(k) } }

private fun DrawScope.grip(plot: Plot, p: P) { val o = plot.at(p); drawCircle(Color(0x59FFFFFF), 20.dp.toPx(), o); drawCircle(Hue.roseDark, 20.dp.toPx(), o, style = Stroke(2.dp.toPx())) }
private fun DrawScope.sight(plot: Plot, e: P, to: P, a: Float) { side(plot, e, to, Color.White.copy(alpha = 0.9f * a), 6.dp); side(plot, e, to, Color(0xFF8A1F47).copy(alpha = a), 2.8.dp, dash = true) }
private fun DrawScope.room(plot: Plot, floor: Float, u: Float) { val d = 1.dp.toPx(); for (k in 0..9) drawLine(Color(0x22FFFFFF), Offset(size.width * k / 9f, 0f), Offset(size.width * k / 9f, floor), size.width / 22f)
    // A window, a shelf with a plant, and the skirting board.
    val high = floor / u; val g = (high / 4.2f).coerceIn(1f, 1.4f) * u; val w = Offset(size.width * 0.93f - 1.5f * g, floor - max(2.75f * u, 0.45f * floor + 1.1f * g)); if (w.y > -1.2f * u) { drawRoundRect(Color(0xFFFFF7EE), w, Size(1.5f * g, 1.25f * g), CornerRadius(5 * d)); drawRect(Color(0xFFA9DDF0), w + Offset(6 * d, 6 * d), Size(1.5f * g - 12 * d, 1.25f * g - 12 * d)); drawCircle(Color(0xFFFFD34F), 0.16f * g, w + Offset(1.08f * g, 0.36f * g)); drawLine(Color(0xFFFFF7EE), w + Offset(0.75f * g, 0f), w + Offset(0.75f * g, 1.25f * g), 5 * d) }
    // A lamp, when the wall is high enough for one.
    if (high > 4.4f) { val l = Offset(size.width * 0.34f, floor * 0.17f); drawLine(Color(0xFF7A3350), Offset(l.x, 0f), l, 2 * d); drawArc(Color(0xFFF1B23C), 180f, 180f, true, l + Offset(-0.5f * u, -0.02f * u), Size(u, 0.86f * u)); drawArc(Color(0xFFFFE9A8), 0f, 180f, true, l + Offset(-0.17f * u, 0.27f * u), Size(0.34f * u, 0.3f * u)) }
    val shelf = floor - max(1.75f * u, 0.36f * floor)
    drawRoundRect(Color(0xFF9C6A4E), Offset(size.width * 0.07f, shelf), Size(1.35f * u, 7 * d), CornerRadius(3 * d)); val p = Offset(size.width * 0.07f + 0.35f * u, shelf); drawRoundRect(Color(0xFFB5523A), p + Offset(-0.13f * u, -0.24f * u), Size(0.26f * u, 0.24f * u), CornerRadius(3 * d)); for (k in -2..2) drawLine(Color(0xFF3F8F5B), p + Offset(0f, -0.22f * u), p + Offset(k * 0.12f * u, (-0.62f + abs(k) * 0.08f) * u), 0.06f * u, StrokeCap.Round); for (k in 0..3) drawRect(listOf(Color(0xFF0A7480), Color(0xFFF1B23C), Color(0xFF8A1F47), Color(0xFFFFF3E0))[k], p + Offset((0.36f + 0.13f * k) * u, -(0.4f + 0.05f * (k % 2)) * u), Size(0.11f * u, (0.4f + 0.05f * (k % 2)) * u))
    drawRect(Color(0xFFFFF3EC), Offset(0f, floor - 9 * d), Size(size.width, 9 * d)); drawRect(Color(0xFFD9A07C), Offset(0f, floor), Size(size.width, size.height - floor)); for (k in 0..8) drawLine(Color(0x33633417), Offset(size.width * k / 8f, floor), Offset(size.width * k / 8f - 14 * d, size.height), 1.5f * d) }
private fun DrawScope.wet(plot: Plot, wide: Double, floor: Float) { val a = plot.at(P.O).x; val b = plot.at(P(wide, 0.0)).x; val d = 1.dp.toPx(); drawRect(Color(0xFF0D7D88), Offset(a, floor), Size(b - a, size.height - floor)); for (k in 0..5) { val x = a + (b - a) * (0.08f + 0.155f * k); drawLine(Color(0x66C9FBF6), Offset(x, floor + (10 + 9 * (k % 3)) * d), Offset(x + (b - a) * 0.09f, floor + (10 + 9 * (k % 3)) * d), 3 * d, StrokeCap.Round) }; drawRect(Color(0xFF084F57), Offset(a, floor), Size(b - a, 3 * d)); drawLine(Color(0xFF084F57), Offset(b, floor), Offset(b, size.height), 3 * d) }
/** She stands at the edge, [way] +1 looking right. [thin]: how much of her is seen while she turns. */
private fun DrawScope.girl(plot: Plot, tall: Double, eye: Double, way: Float, thin: Float, look: Double) { val f = plot.at(P.O); val e = plot.at(P(0.0, eye)); val u = plot.px(1.0) * (tall / 1.4).toFloat(); val drop = ((tall - eye) * plot.scale).toFloat(); val skin = Color(0xFF9A5B38); val hip = Offset(f.x, f.y - 0.62f * u + drop * 0.85f)
    scale(way * thin, 1f, f) { val knee = drop * 0.55f; for (k in 0..1) { val x = f.x + (k * 0.1f - 0.05f) * u; drawLine(Color(0xFF39406E), hip + Offset((k * 0.1f - 0.05f) * u, 0f), Offset(x + knee, (hip.y + f.y) / 2), 0.12f * u, StrokeCap.Round); drawLine(Color(0xFF39406E), Offset(x + knee, (hip.y + f.y) / 2), Offset(x, f.y - 0.05f * u), 0.11f * u, StrokeCap.Round); drawLine(Hue.dark, Offset(x - 0.02f * u, f.y - 0.03f * u), Offset(x + 0.1f * u, f.y - 0.03f * u), 0.07f * u, StrokeCap.Round) }
        val neck = e + Offset(-0.02f * u, 0.17f * u); drawLine(Color(0xFFF1B23C), hip, neck + Offset(0f, 0.12f * u), 0.32f * u, StrokeCap.Round); drawLine(skin, neck, neck + Offset(0f, 0.06f * u), 0.1f * u, StrokeCap.Round); val hand = e + Offset(0.12f * u, -0.02f * u); val elbow = neck + Offset(0.26f * u, 0.24f * u); drawLine(Color(0xFFD9962A), neck + Offset(0.06f * u, 0.14f * u), elbow, 0.1f * u, StrokeCap.Round); drawLine(skin, elbow, hand + Offset(0.07f * u, 0f), 0.075f * u, StrokeCap.Round)
        drawLine(Hue.dark, e + Offset(-0.15f * u, 0.0f), e + Offset(-0.22f * u, 0.3f * u), 0.11f * u, StrokeCap.Round); drawCircle(skin, 0.16f * u, e + Offset(-0.03f * u, 0.0f)); drawArc(Color(0xFF8A1F47), 180f, 180f, true, e + Offset(-0.21f * u, -0.2f * u), Size(0.36f * u, 0.32f * u))
        val down = (atan2(1.0, look / tall)); val tip = Offset(kotlin.math.cos(down).toFloat(), kotlin.math.sin(down).toFloat()) * (0.24f * u); drawLine(Color(0xFF63132F), e + Offset(0.02f * u, -0.02f * u), e + tip, 0.05f * u, StrokeCap.Round); drawCircle(Hue.dark, 0.02f * u, e + Offset(0.06f * u, 0.03f * u)) } }
private fun DrawScope.flag(plot: Plot, p: P, grip: Boolean) { val o = plot.at(p); val d = 1.dp.toPx(); if (grip) drawCircle(Color(0x66FFFFFF), 17 * d, o); drawLine(Hue.dark, o, o - Offset(0f, 34 * d), 3 * d, StrokeCap.Round); val path = androidx.compose.ui.graphics.Path().apply { moveTo(o.x, o.y - 34 * d); lineTo(o.x - 20 * d, o.y - 27 * d); lineTo(o.x, o.y - 19 * d); close() }; drawPath(path, Color(0xFFF1B23C)); drawCircle(Hue.dark, 4 * d, o) }
