package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sin

// "Make her face look right": a stretched portrait looks right again when it leans away. Then the drawing itself is mended.

/** A true portrait is 8 wide and 10 tall. */
internal const val PW = 8.0
internal const val PH = 10.0

/** A girl with round glasses and round earrings, so that everyone sees when she is stretched. Drawn 8 by 10, then put into any frame. */
internal class Portrait(kind: Int) { private val wall = listOf(Color(0xFF2E9C93), Color(0xFFE8772E), Color(0xFF3D6FD1))[kind % 3]; private val dress = listOf(Color(0xFFF0B429), Color(0xFF7B2FA8), Color(0xFFE5277B))[kind % 3]; private val skin = Color(0xFFB97345); private val hair = Color(0xFF2A1B1F); private val gold = Color(0xFFFFD25A)
    private val body = Path().apply { moveTo(0.6f, 10f); cubicTo(0.7f, 8.2f, 2.2f, 7.6f, 3.2f, 7.4f); lineTo(4.8f, 7.4f); cubicTo(5.8f, 7.6f, 7.3f, 8.2f, 7.4f, 10f); close() }; private val neck = Path().apply { moveTo(3.3f, 6.2f); lineTo(4.7f, 6.2f); lineTo(4.9f, 7.6f); cubicTo(4.5f, 8.3f, 3.5f, 8.3f, 3.1f, 7.6f); close() }
    private val fringe = Path().apply { moveTo(2.0f, 4.6f); cubicTo(1.8f, 2.2f, 6.2f, 2.2f, 6.0f, 4.6f); cubicTo(5.6f, 3.6f, 4.9f, 3.3f, 4.0f, 3.2f); cubicTo(3.1f, 3.3f, 2.4f, 3.6f, 2.0f, 4.6f); close() }; private val smile = Path().apply { moveTo(3.35f, 5.95f); cubicTo(3.7f, 6.4f, 4.3f, 6.4f, 4.65f, 5.95f) }; private val shadow = Color(0xFF9A5930)
    fun draw(s: DrawScope, r: Rect) = with(s) { withTransform({ translate(r.left, r.top); scale(r.width / 8f, r.height / 10f, Offset.Zero) }) { drawRect(wall, Offset.Zero, Size(8f, 10f)); for (i in 0..4) for (j in 0..5) drawCircle(Color.White.copy(alpha = 0.16f), 0.24f, Offset(0.8f + i * 1.6f, 0.9f + j * 1.75f))
        drawCircle(hair, 0.95f, Offset(4f, 1.75f)); drawCircle(hair, 2.25f, Offset(4f, 4.4f)); for (x in listOf(2.05f, 5.95f)) for (i in 0..4) drawCircle(hair, 0.36f - 0.02f * i, Offset(x, 5.9f + 0.55f * i)); for (x in listOf(2.05f, 5.95f)) drawCircle(gold, 0.24f, Offset(x, 8.6f))
        drawPath(body, dress); for (i in 0..6) drawCircle(Color.White.copy(alpha = 0.75f), 0.13f, Offset(1.5f + i * 0.84f, 9.3f - 0.28f * (if (i in 2..4) 0f else 1f) + 0.2f * abs(i - 3) * 0.6f)); drawPath(neck, shadow); drawCircle(skin, 1.92f, Offset(4f, 4.65f)); for (x in listOf(2.12f, 5.88f)) drawCircle(skin, 0.32f, Offset(x, 4.8f)); drawPath(fringe, hair)
        for (x in listOf(2.05f, 5.95f)) { drawCircle(gold, 0.42f, Offset(x, 5.55f)); drawCircle(Hue.red, 0.2f, Offset(x, 5.55f)) }
        for (x in listOf(3.2f, 4.8f)) { drawCircle(Color(0x55FFFFFF), 0.64f, Offset(x, 4.65f)); drawCircle(Color.White, 0.27f, Offset(x, 4.65f)); drawCircle(hair, 0.17f, Offset(x, 4.67f)); drawCircle(Color(0xFF18204F), 0.66f, Offset(x, 4.65f), style = Stroke(0.13f)) }; drawLine(Color(0xFF18204F), Offset(3.82f, 4.55f), Offset(4.18f, 4.55f), 0.13f)
        drawCircle(Hue.red, 0.14f, Offset(4f, 3.65f)); drawCircle(shadow, 0.13f, Offset(4f, 5.35f)); drawPath(smile, Color(0xFF7A1F2B), style = Stroke(0.17f, cap = StrokeCap.Round)); for (i in 0..5) { val a = i * PI / 3; drawCircle(Color.White, 0.2f, Offset(5.35f + 0.27f * cos(a).toFloat(), 2.6f + 0.27f * sin(a).toFloat())) }; drawCircle(gold, 0.17f, Offset(5.35f, 2.6f)) } }
    /** The middles and the size of her round glasses, to lay a true circle over them. */
    val rounds = listOf(P(3.2, 4.65), P(4.8, 4.65)); val r = 0.66 }

/** A gold frame round a picture. */
private fun DrawScope.framed(r: Rect, w: Float = 9f) { val b = w.dp.toPx(); drawRoundRect(Color(0x55000000), r.topLeft - Offset(b - 3.dp.toPx(), b - 7.dp.toPx()), Size(r.width + 2 * b, r.height + 2 * b), CornerRadius(4.dp.toPx())); drawRoundRect(Color(0xFFB97A17), r.topLeft - Offset(b, b), Size(r.width + 2 * b, r.height + 2 * b), CornerRadius(4.dp.toPx())); drawRoundRect(Color(0xFFFFD775), r.topLeft - Offset(b * 0.72f, b * 0.72f), Size(r.width + 1.44f * b, r.height + 1.44f * b), CornerRadius(3.dp.toPx()), style = Stroke(b * 0.3f)) }
/** The wall of the hall: faint diamonds, light from above, a skirting board. */
private fun DrawScope.hall(path: Path) { val g = 46.dp.toPx(); var y = 0f; var row = 0; while (y < size.height + g) { var x = if (row % 2 == 0) 0f else g / 2; while (x < size.width + g) { path.rewind(); path.moveTo(x, y - g * 0.26f); path.lineTo(x + g * 0.17f, y); path.lineTo(x, y + g * 0.26f); path.lineTo(x - g * 0.17f, y); path.close(); drawPath(path, Color.White.copy(alpha = 0.055f)); x += g }; y += g / 2; row++ }
    drawRect(Color(0xFF2C1552), Offset(0f, size.height - 13.dp.toPx()), Size(size.width, 13.dp.toPx())); drawRect(Color(0xFF8C62C7), Offset(0f, size.height - 13.dp.toPx()), Size(size.width, 2.dp.toPx())) }
/** Seen from the side: an eye, and the picture leaning away from it. */
private fun DrawScope.fromTheSide(at: Offset, deg: Double) { val u = 0.86f.dp.toPx(); drawRoundRect(Color(0xCC1D0C3B), at, Size(104 * u, 78 * u), CornerRadius(10 * u)); val foot = at + Offset(66 * u, 66 * u); val eye = at + Offset(15 * u, 38 * u); val a = deg * PI / 180; val top = foot + Offset((46 * u * sin(a)).toFloat(), -(46 * u * cos(a)).toFloat())
    drawLine(Color(0x66FFFFFF), eye, foot, 1.2f * u); drawLine(Color(0x66FFFFFF), eye, top, 1.2f * u); drawLine(Color(0x55FFFFFF), foot, foot - Offset(0f, 46 * u), 1.4f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * u, 4 * u))); drawLine(Hue.gold, foot, top, 5 * u, StrokeCap.Round); drawOval(Color.White, eye - Offset(9 * u, 6 * u), Size(18 * u, 12 * u)); drawCircle(Color(0xFF331759), 4 * u, eye + Offset(3 * u, 0f)) }

@Composable
internal fun LeanBack(stage: Stage) { val face = remember { Portrait(stage.rng.nextInt(3)) }; val k = remember { if (stage.rng.nextBoolean()) rat(3, 2) else 2.r }; var step by remember { mutableIntStateOf(0) }; val wide = stage.depth >= 2
    when (step) { 0 -> LeanIt(stage, face, k, wide) { step = 1 }; 1 -> if (wide) Ways(stage, face) { step = 2 } else MendIt(stage, face, k) { step = 2 }
        else -> OnTheRoad(stage) { stage.done(if (wide) Keepsake("Change the width and the height by the same number of times. Adding the same length to both does not work.", "8 × 1½ = 12, 10 × 1½ = 15", "A print of 8 by 15 was mended to 8 by 10, and to 12 by 15.") else Keepsake("A picture pulled only one way is spoiled. Pulled the same number of times both ways, it looks right again.", "", "Her face was ${num(k)} times too tall. You pulled the frame until her glasses were round.")) } } }

/** A picture [k] times too tall (or too wide) and a way to lean it: the phone itself, or the edge of the drawn picture. */
@Composable
private fun LeanIt(stage: Stage, face: Portrait, k: Rat, wide: Boolean, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val path = remember { Path() }; val tilt = rememberTilt(); val held = remember { tilt.value != null && !wide }; var hands by remember { mutableStateOf(!held) }; var beat by remember { mutableStateOf(if (held) "STRAIGHT" else "LEAN") }; var up by remember { mutableDoubleStateOf(90.0) }; val lean = rememberEase(0.0, stage.still); var touched by remember { mutableStateOf(false) }; var near by remember { mutableStateOf(false) }; var over by remember { mutableStateOf(false) }; val truth = leanFor(k.toDouble()); var hold by remember { mutableStateOf(0f) }
    fun judge(deg: Double) { val saw = hides(deg); val ok = stage.estimated(Sense.LENGTH, saw, k.toDouble()) || abs(saw / k.toDouble() - 1) < 0.2; near = ok; over = saw > k.toDouble(); val q = Told("same-or-spoilt", 0.20, SameOrSpoilt.TRUE); stage.answered(q, if (ok) q.answer else SameOrSpoilt.SPOILT, stage = 1); beat = "SEEN"; if (hands) lean.go(truth, 700) { sounds.good() } else sounds.good() }
    val way = if (wide) "too wide" else "too tall"; val short = if (wide) "narrower" else "shorter"
    Place(t, when (beat) { "STRAIGHT" -> "Oh no, her face is '$way'! Hold the phone straight in front of your eyes."; "LEAN" -> if (!hands) "Now lean the top of the phone 'away', slowly, until her face looks right." else if (wide) "Her face is '$way': turn the picture like a 'door' until she looks right." else "Her face is '$way': lean the picture 'back' until she looks right."
        else -> (if (near) "You ${if (wide) "turned" else "leaned"} it well: " else "She looks right when it ${if (wide) "turns" else "leans"} a little '${if (over) "less" else "more"}': ") + "a ${if (wide) "turned" else "leaning"} thing looks '$short', and that hides ${times(k)}." },
        when { beat == "LEAN" && hands -> if (wide) "Push its right side away." else "Pull its top edge down."; beat == "SEEN" -> "But the drawing itself is still spoiled."; else -> "" }, low = 124, pad = {
        when { beat == "STRAIGHT" -> { Card("My phone cannot do this") { hands = true; beat = "LEAN" }; Go(t, "It is straight") { up = tilt.value?.pitch ?: 90.0; beat = "LEAN" } }
            beat == "LEAN" && !hands -> { Card("Start again") { beat = "STRAIGHT" }; Go(t, "Now she looks right") { val by = up - (tilt.value?.pitch ?: up); if (by < 8) { hands = true } else judge(by.coerceAtMost(78.0)) } }
            beat == "LEAN" -> { Line(8) { Key(t, "Lean it less", Icon.LESS, lean.v > 0) { touched = true; lean.set((lean.v - 3).coerceAtLeast(0.0)) }; Plate(t, if (wide) "turn" else "lean"); Key(t, "Lean it more", Icon.MORE, lean.v < 75) { touched = true; lean.set((lean.v + 3).coerceAtMost(75.0)) } }; Go(t, "Now she looks right", touched && lean.v > 0) { judge(lean.v) } }
            else -> Go(t, "Mend the drawing", !lean.busy, onNext) } }) { area ->
        val kk = k.toDouble(); val w = if (wide) PW * kk else PW; val h = if (wide) PH else PH * kk; val m = 26f; Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A framed portrait of a girl, $way" + if (hands) ". It leans ${lean.v.toInt()} degrees" else ""; shows(Seen(beat, { Offset(it.x.toFloat(), it.y.toFloat()) }, truth, area)) }
            .fingerFor(beat, { o -> hold = if (wide) o.x else o.y; beat == "LEAN" && hands }, { o, by -> touched = true; val full = if (wide) area.width * 0.8f else area.height * 0.8f; val now = cos(lean.v * PI / 180) + (if (wide) by.x else -by.y) / full; lean.set(acos(now.coerceIn(0.24, 1.0)) * 180 / PI) })) { hall(path); val u = min((size.width - 2 * m.dp.toPx()) / w.toFloat(), (size.height - (if (wide && hands) 106f else 2 * m).dp.toPx()) / h.toFloat()); val f = cos(lean.v * PI / 180).toFloat(); val rw = (w * u).toFloat(); val rh = (h * u).toFloat()
            // It stands on its lower edge, or hangs on its left edge, so that edge keeps its place.
            val r = if (wide) Rect(Offset((size.width - rw) / 2, if (hands) ((size.height - rh) / 2).coerceAtMost(size.height - rh - 90.dp.toPx()) else (size.height - rh) / 2), Size(rw * f, rh)) else { val low = (size.height + rh) / 2; Rect(Offset(if (hands) ((size.width - rw) / 2 + 46.dp.toPx()).coerceAtMost(size.width - rw - 17.dp.toPx()) else (size.width - rw) / 2, low - rh * f), Size(rw, rh * f)) }
            framed(r); clipRect(r.left, r.top, r.right, r.bottom) { face.draw(this, r); if (lean.v > 0) drawRect(Color.Black.copy(alpha = (lean.v / 75 * 0.22).toFloat()), r.topLeft, r.size) }
            if (hands) { if (beat == "LEAN") ringOn(if (wide) Offset(r.right + 5.dp.toPx(), r.center.y) else Offset(r.center.x, r.top - 5.dp.toPx()), 15f); fromTheSide(Offset(9.dp.toPx(), if (wide) size.height - 78.dp.toPx() else 9.dp.toPx()), lean.v) } } } }

/** Pull the top edge or the right edge until the drawing itself is right. */
@Composable
private fun MendIt(stage: Stage, face: Portrait, k: Rat, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val start = PH * k.toDouble(); val w = rememberEase(PW, stage.still); val h = rememberEase(start, stage.still); var beat by remember { mutableStateOf("PULL") }; var touched by remember { mutableStateOf(false) }; var tall by remember { mutableStateOf(true) }; var told by remember { mutableStateOf(false) }; var coins by remember { mutableStateOf(false) }
    val off = (h.v / w.v) / (PH / PW); val slack = stage.slack(Sense.LENGTH, 1.0).coerceIn(0.06, 0.14)
    fun pull(byW: Double, byH: Double) { if (beat == "GOOD") return; touched = true; beat = "PULL"; if (byW != 0.0) { tall = false; w.set((w.v + byW).coerceIn(5.0, 16.0)) } else { tall = true; h.set((h.v + byH).coerceIn(6.0, 20.0)) } }
    fun check() { val ok = abs(ln(off)) <= slack; if (!told) { told = true; val q = Told("same-or-spoilt", 0.20, SameOrSpoilt.TRUE); stage.answered(q, if (ok) q.answer else SameOrSpoilt.SPOILT, stage = 1) }; if (ok) { beat = "GOOD"; sounds.good(); if (tall) h.go(w.v * PH / PW, 300) else w.go(h.v * PW / PH, 300) } else { beat = "OFF"; coins = true; sounds.thud() } }
    Place(t, when (beat) { "PULL" -> "Now mend the drawing. Pull an 'edge' of the frame until her glasses are round."; "OFF" -> if (off > 1) "Still ${roughly(off)} times too tall: the white rings show what 'round' is." else "Now she is ${roughly(1 / off)} times too 'wide': the white rings show what round is."; else -> "Height and width are now the 'same number' of times as big. She looks right without leaning." }, "", low = 124, pad = {
        when (beat) { "GOOD" -> { Line { Plate(t, "width ×${soft(w.v / PW)}"); Plate(t, "height ×${soft(h.v / PH)}") }; Go(t, "Next", !w.busy && !h.busy, onNext) }
            else -> { Line(6) { Key(t, "Narrower", Icon.LEFT, w.v > 5) { pull(-0.5, 0.0) }; Key(t, "Wider", Icon.RIGHT, w.v < 16) { pull(0.5, 0.0) }; Key(t, "Shorter", Icon.DOWN, h.v > 6) { pull(0.0, -0.5) }; Key(t, "Taller", Icon.UP, h.v < 20) { pull(0.0, 0.5) } }; Go(t, "She looks right", touched && beat == "PULL", ::check) } } }) { area ->
        var side by remember { mutableIntStateOf(0) }; val m = 24f; val density = androidx.compose.ui.platform.LocalDensity.current.density
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Her portrait, ${soft(w.v)} wide and ${soft(h.v)} tall"; shows(Seen(beat, { Offset(it.x.toFloat(), it.y.toFloat()) }, listOf(w.v, h.v), area)) }.fingerFor(beat == "GOOD", { o -> val u = unitFor(area, m * density); val r = standing(area, u, w.v, h.v); side = if (abs(o.y - r.top) < abs(o.x - r.right) && abs(o.y - r.top) < abs(o.x - r.left)) 0 else if (o.x > r.center.x) 1 else -1; beat != "GOOD" }, { _, by -> val u = unitFor(area, m * density); if (side == 0) pull(0.0, -by.y / u.toDouble()) else pull(2.0 * side * by.x / u, 0.0) })) { hall(path); val u = unitFor(size, m.dp.toPx()); val r = standing(size, u, w.v, h.v); framed(r); clipRect(r.left, r.top, r.right, r.bottom) { face.draw(this, r) }
            if (coins) for (c in face.rounds) { val o = Offset(r.left + (c.x / 8).toFloat() * r.width, r.top + (c.y / 10).toFloat() * r.height); drawCircle(Color.White, (face.r / 8).toFloat() * r.width, o, style = Stroke(2.4f.dp.toPx())) }
            if (beat != "GOOD") { ringOn(Offset(r.center.x, r.top - 5.dp.toPx()), 14f); ringOn(Offset(r.right + 5.dp.toPx(), r.center.y), 14f) } } } }
private fun unitFor(area: Size, pad: Float) = min((area.width - 2 * pad) / 16f, (area.height - 2 * pad) / 20f)
/** A picture standing on the floor line, its middle in the middle. */
private fun standing(area: Size, u: Float, w: Double, h: Double): Rect { val rw = (w * u).toFloat(); val rh = (h * u).toFloat(); val low = (area.height + 20 * u) / 2; return Rect(Offset((area.width - rw) / 2, low - rh), Size(rw, rh)) }

/** Three things to do to a print that is too tall. Two of them mend it. */
@Composable
private fun Ways(stage: Stage, face: Portrait, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val cards = remember { listOf("height × ⅔", "width × 1½", "width + 5").shuffled(stage.rng) }; val w = rememberEase(PW, stage.still); val h = rememberEase(15.0, stage.still); val tried = remember { mutableStateListOf<String>() }; var now by remember { mutableStateOf("") }; val both = "height × ⅔" in tried && "width × 1½" in tried
    fun go(c: String) { if (w.busy || h.busy || c in tried) return; if (tried.isEmpty()) stage.answered(Told("same-or-spoilt", 0.45, "height × ⅔", mapOf(Bug.ADD to "width + 5")), c, correct = c != "width + 5", stage = 2, guess = 0.67); tried += c; now = c; w.set(PW); h.set(15.0); when (c) { "height × ⅔" -> h.go(10.0, 900) { sounds.good() }; "width × 1½" -> w.go(12.0, 900) { sounds.good() }; else -> w.go(13.0, 900) { sounds.thud() } } }
    Place(t, when { now == "" -> "Her photo is 8 by 10, but this print is 8 by '15'. What would mend it?"; now == "width + 5" -> "15 is 5 more than 10, but 13 by 15 is still 'spoiled': now she is too wide."; both -> "Two ways to mend it, and in both, the sides are the 'same number' of times as long."; now == "height × ⅔" -> "15 × ⅔ = '10', so that is her photo again, 8 by 10."; else -> "8 × 1½ = '12', so both sides are 1½ times the photo's." }, when { both || now == "" -> ""; now == "width + 5" -> "Try another card."; else -> "Is there one more way?" }, low = 124, pad = {
        Line { for (c in cards) Card(c, picked = c == now, on = c !in tried) { go(c) } }; if (both) Go(t, "Next", !w.busy && !h.busy, onNext) }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The print, ${soft(w.v)} wide and ${soft(h.v)} tall"; shows(Seen("WAYS", { Offset(it.x.toFloat(), it.y.toFloat()) }, listOf(w.v, h.v), area)) }) { hall(path); val u = min((size.width - 60.dp.toPx()) / 14f, (size.height - 66.dp.toPx()) / 15.4f); val rw = (w.v * u).toFloat(); val rh = (h.v * u).toFloat(); val low = (size.height + 15 * u) / 2 - 8.dp.toPx(); val r = Rect(Offset((size.width - rw) / 2, low - rh), Size(rw, rh)); framed(r); clipRect(r.left, r.top, r.right, r.bottom) { face.draw(this, r) }
            pill(set, soft(w.v), Offset(r.center.x, r.bottom + 12.dp.toPx())); pill(set, soft(h.v), Offset(r.right + 12.dp.toPx(), r.center.y)) } } }

// ------------------------------------------------------------------------------------------------ painted long on purpose

private val LETTERS = listOf(listOf(P(0.9, 0.82), P(0.72, 1.0), P(0.28, 1.0), P(0.1, 0.8), P(0.18, 0.6), P(0.8, 0.42), P(0.9, 0.2), P(0.7, 0.0), P(0.28, 0.0), P(0.1, 0.18)), listOf(P(0.15, 1.0), P(0.15, 0.0), P(0.9, 0.0)), List(17) { val a = 2 * PI * it / 16; P(0.5 + 0.42 * cos(a), 0.5 + 0.5 * sin(a)) }, listOf(P(0.0, 1.0), P(0.25, 0.0), P(0.5, 0.7), P(0.75, 0.0), P(1.0, 1.0)))
/** The word SLOW on a road, three times as tall as letters are. A driver sees it leaning far back. */
@Composable
private fun OnTheRoad(stage: Stage, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val path = remember { Path() }; val lean = rememberEase(0.0, stage.still); val there = lean.v >= 66; var done by remember { mutableStateOf(false) }; if (there && !done) { done = true }
    val sky = remember { Brush.verticalGradient(listOf(Color(0xFF2B1657), Color(0xFFE0688A), Color(0xFFFFC27A))) }
    Place(t, if (!done) "Why is this painted so 'long'?" else "From a car, the road leans far back. So painters make the letters '3 times' as long, on purpose.", if (!done) "Lean the road back, the way a driver sees it: pull its far end down." else "", low = 124, pad = {
        Line(8) { Key(t, "Lean it less", Icon.LESS, lean.v > 0) { lean.set((lean.v - 6).coerceAtLeast(0.0)) }; Plate(t, "lean"); Key(t, "Lean it more", Icon.MORE, lean.v < 72) { lean.set((lean.v + 6).coerceAtMost(72.0)); if (lean.v >= 66) sounds.good() } }; Go(t, "Keep this", done, onNext) }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The word SLOW painted on a road, leaning ${lean.v.toInt()} degrees"; shows(Seen(if (done) "READ" else "ROAD", { Offset(it.x.toFloat(), it.y.toFloat()) }, lean.v, area)) }.fingerFor(Unit, { true }, { _, by -> lean.set(acos((cos(lean.v * PI / 180) - by.y / (area.height * 0.9)).coerceIn(cos(72 * PI / 180), 1.0)) * 180 / PI) })) {
            val f = cos(lean.v * PI / 180).toFloat(); val top = size.height * (1 - f); drawRect(sky, Offset.Zero, Size(size.width, top + 1)); if (top > 30.dp.toPx()) { drawCircle(Color(0xFFFFE9A8), 22.dp.toPx(), Offset(size.width * 0.74f, top - 8.dp.toPx())) }
            // The nearer end is the wider one, a little more so the further it leans.
            val near = size.width; val far = size.width * (1 - 0.42f * (1 - f)); fun spot(x: Double, y: Double): Offset { val yy = y.toFloat(); val w = near + (far - near) * yy; return Offset(size.width / 2 + ((x - 0.5) * w).toFloat(), size.height - size.height * f * yy) }
            drawRect(Color(0xFF5B8F4E), Offset(0f, top), Size(size.width, size.height - top)); path.again(4, true) { i -> spot(if (i == 0 || i == 3) 0.04 else 0.96, if (i < 2) 0.0 else 1.0) }; drawPath(path, Color(0xFF4B4A57)); for (x in listOf(0.075, 0.925)) drawLine(Color.White, spot(x, 0.0), spot(x, 1.0), 4.dp.toPx())
            // Four letters, each 0.18 wide. Leaning by 70° they stand as tall as they are wide, and a half more.
            val high = 0.19 * 1.35 * 3 * size.width / size.height; val y0 = (0.92 - high) / 2 + 0.02; for ((i, l) in LETTERS.withIndex()) { path.again(l.size, false) { j -> spot(0.13 + 0.19 * i + l[j].x * 0.155, y0 + l[j].y * high) }; drawPath(path, Color(0xFFFFF6E0), style = Stroke(11.dp.toPx() * (0.62f + 0.38f * f), join = StrokeJoin.Round, cap = StrokeCap.Butt)) }
            ringOn(Offset(size.width / 2, (top + 4.dp.toPx()).coerceAtLeast(18.dp.toPx())), 14f) } } }
