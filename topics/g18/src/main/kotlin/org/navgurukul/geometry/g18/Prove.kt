package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min
import kotlin.math.pow

// Three problems from elsewhere, with no nail and no threads to lean on.

@Composable
internal fun ProveIt(stage: Stage) { val which = remember { stage.rng.nextInt(3) }; when (which) { 0 -> OnlyTheSmallOne(stage); 1 -> MapOnTheMap(stage); else -> WoodAllRound(stage) } }

// ------------------------------------------------------------------------------------------------ back to full size

@Composable
private fun OnlyTheSmallOne(stage: Stage) { val t = Hue.shop; val sounds = LocalSounds.current; val set = rememberGeo(); val per = remember { listOf(80, 80, 40, 125).random(stage.rng) }; val k = rat(per, 100); val truth = 1.r / k; val q = remember { Told("two-zooms", 0.65, num(truth), (2.r - k).takeIf { it.sign > 0 && it != truth }?.let { mapOf(Bug.ZOOMS to num(it)) } ?: emptyMap()) }; val need = truth * 100.r
    var typed by remember { mutableStateOf("") }; var unread by remember { mutableStateOf(false) }; var given by remember { mutableStateOf<Rat?>(null) }; val go = rememberEase(0.0, stage.still); val right = given == truth; val now = per.r * (given ?: 1.r)
    fun check() { val v = Exact.parse(typed)?.rational; if (v == null || v.sign <= 0) { unread = true; return }; val g = if (v == truth) truth else v / 100.r; given = g; stage.answered(q, num(g), g == truth, stage = 4); if (g == truth) sounds.good() else sounds.thud(); go.go(1.0, 1400) }
    val put = given?.let { num(it * 100.r) }
    Place(t, if (given == null) (if (unread) "That is no number yet. Which setting makes the copy 'full size' again?" else "The copier stood at '$per%', and the first poster is lost. Which setting makes the copy 'full size' again?") else if (right) "Yes: 100 cm became $per, and $per × ${num(truth)} is '100' again." else if (given == 2.r - k) "At $put% its $per cm become ${num(now)}, not 100: now the % is taken of the 'copy'. '${num(need)}%' does it." else "At $put% its ${per} cm become ${num(now)}. For 100 it takes 100 ÷ $per: '${num(need)}%'.", low = 62, pad = {
        if (given == null) { Digits(t, typed, "", "%") { typed = it; unread = false }; Go(t, "Copy it", typed.isNotEmpty(), ::check) } else Go(t, "Next", !go.busy) { stage.done(if (right) Keepsake("To undo a zoom, multiply by 1 divided by it.", "k × 1/k = 1", "A copy made at $per% comes back to full size at ${num(need)}%.") else null) } }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (given == null) "A copier set to $per percent, and the copy it made" else "The first poster 100 cm wide, the copy $per cm, the next copy ${num(now)} cm"; shows(Seen(if (given == null) "COPIER" else "TOLD", { Offset(it.x.toFloat(), it.y.toFloat()) }, truth)) }) { val pad = 18.dp.toPx(); val ink = t.ink
            if (given == null) { val h = min(size.height - 2 * 8.dp.toPx(), 190.dp.toPx()); val w = min(size.width - 2 * pad, h * 1.75f); val a = Offset((size.width - w) / 2, (size.height - h) / 2)
                // The copier: a lid, a glass, a window with the setting, a tray with the copy.
                drawRoundRect(Color(0x22000000), a + Offset(4.dp.toPx(), h * 0.95f), Size(w, h * 0.07f), CornerRadius(h * 0.04f)); drawRoundRect(Color(0xFFF7F3E6), a + Offset(0f, h * 0.30f), Size(w * 0.62f, h * 0.68f), CornerRadius(h * 0.05f)); drawRoundRect(ink, a + Offset(0f, h * 0.30f), Size(w * 0.62f, h * 0.68f), CornerRadius(h * 0.05f), style = Stroke(2.4f.dp.toPx())); drawRoundRect(Color(0xFF3C6E62), a + Offset(w * 0.02f, h * 0.12f), Size(w * 0.58f, h * 0.15f), CornerRadius(h * 0.03f)); drawRect(Color(0xFF9FF3DD), a + Offset(w * 0.05f, h * 0.27f), Size(w * 0.52f, h * 0.035f))
                drawRoundRect(Hue.night, a + Offset(w * 0.06f, h * 0.40f), Size(w * 0.34f, h * 0.24f), CornerRadius(h * 0.03f)); pill(set, "$per%", a + Offset(w * 0.23f, h * 0.52f), Hue.night, Hue.gold, 24, Hue.night); for (i in 0..2) drawCircle(listOf(Hue.pink, Hue.gold, Hue.good)[i], h * 0.03f, a + Offset(w * (0.46f + 0.045f * i), h * 0.52f)); drawRect(ink, a + Offset(w * 0.56f, h * 0.70f), Size(w * 0.06f, h * 0.05f))
                val ph = h * 0.62f; poster(Offset(a.x + w * 0.70f, a.y + h * 0.98f - ph), ph * 0.70f, ph); drawLine(ink, a + Offset(w * 0.62f, h * 0.74f), a + Offset(w * 0.69f, h * 0.74f), 3.dp.toPx(), StrokeCap.Round) }
            else { val most = maxOf(100.0, now.toDouble(), per.toDouble()); val s = (size.width - 2 * pad) / most.toFloat() * 0.94f; val h3 = (size.height - 40.dp.toPx()) / 3; for ((i, v) in listOf(100.0, per.toDouble(), now.toDouble()).withIndex()) { val show = if (i == 2) go.v else 1.0; if (show <= 0) continue; val w = (if (i == 2) per + (v - per) * show else v) * s; val y = 16.dp.toPx() + i * h3 + h3 * 0.30f; val c = listOf(Hue.blue, Hue.pink, if (right) Hue.good else Hue.red)[i]
                drawRoundRect(c, Offset(pad, y), Size(w.toFloat(), 20.dp.toPx()), CornerRadius(5.dp.toPx())); drawRoundRect(ink, Offset(pad, y), Size(w.toFloat(), 20.dp.toPx()), CornerRadius(5.dp.toPx()), style = Stroke(1.6f.dp.toPx())); if (i < 2 || !go.busy) pill(set, "${num(listOf(100.r, per.r, now)[i])} cm", Offset(pad + w.toFloat() / 2, y - 12.dp.toPx()), Hue.night, size = 16)
                if (i > 0) pill(set, if (i == 1) "$per%" else "$put%", Offset(size.width - 40.dp.toPx(), y - h3 * 0.36f), Hue.paper, Hue.night, 16, Hue.night) }; val x = pad + 100 * s; drawLine(Hue.blue, Offset(x, 14.dp.toPx()), Offset(x, size.height - 12.dp.toPx()), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))) } } } }
private fun DrawScope.poster(a: Offset, w: Float, h: Float) { drawRect(Color(0x33000000), a + Offset(3.dp.toPx(), 3.dp.toPx()), Size(w, h)); drawRect(Color(0xFFFFF3C9), a, Size(w, h)); drawCircle(Color(0xFFFF8A3C), w * 0.26f, a + Offset(w * 0.5f, h * 0.36f)); for (i in 0..7) { val v = Offset(kotlin.math.cos(i * 0.785f), kotlin.math.sin(i * 0.785f)); drawLine(Hue.pink, a + Offset(w * 0.5f, h * 0.36f) + v * (w * 0.31f), a + Offset(w * 0.5f, h * 0.36f) + v * (w * 0.40f), w * 0.05f, StrokeCap.Round) }; for (i in 0..1) drawRoundRect(Hue.blue, a + Offset(w * (0.16f + 0.08f * i), h * (0.74f + 0.11f * i)), Size(w * (0.68f - 0.16f * i), h * 0.055f), CornerRadius(4f)); drawRect(Hue.night, a, Size(w, h), style = Stroke(1.8f.dp.toPx())) }

// ------------------------------------------------------------------------------------------------ a map on the map

/** An island, 12 wide and 12 high, its lowest left corner at [o], [u] pixels to a step. */
private fun DrawScope.island(path: Path, o: Offset, u: Float, edge: Float) { val at = { x: Double, y: Double -> o + Offset((x * u).toFloat(), (-y * u * 4 / 3).toFloat()) }; drawRect(Color(0xFFBCE3EE), at(0.0, 9.0), Size(12 * u, 12 * u)); val land = LAND; path.again(land.size, true) { at(land[it].x, land[it].y) }; drawPath(path, Color(0xFFD6E9B4)); drawPath(path, Color(0xFF6FA45A), style = Stroke(0.10f * u, join = StrokeJoin.Round))
    drawOval(Color(0xFF7CC4DE), at(7.2, 6.4), Size(2.1f * u, 1.2f * u)); for ((x, y) in listOf(3.0 to 6.0, 3.9 to 6.4, 4.7 to 5.9)) { path.again(3, true) { i -> listOf(at(x - 0.6, y - 0.55), at(x, y + 0.55), at(x + 0.6, y - 0.55))[i] }; drawPath(path, Color(0xFF9A8C6A)) }
    path.again(ROADS.size, false) { at(ROADS[it].x, ROADS[it].y) }; drawPath(path, Color(0xFFE2553B), style = Stroke(0.15f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); for (i in listOf(0, 3, 6)) { drawCircle(Color.White, 0.27f * u, at(ROADS[i].x, ROADS[i].y)); drawCircle(Hue.night, 0.27f * u, at(ROADS[i].x, ROADS[i].y), style = Stroke(0.09f * u)) }; for ((x, y) in listOf(8.6 to 2.4, 9.3 to 2.8, 9.1 to 1.9, 2.0 to 3.6)) drawCircle(Color(0xFF4F9A54), 0.32f * u, at(x, y)); drawRect(Hue.night, at(0.0, 9.0), Size(12 * u, 12 * u), style = Stroke(edge)) }
private val LAND = listOf(P(0.8, 3.2), P(1.6, 1.6), P(3.8, 0.8), P(6.0, 1.4), P(8.4, 0.8), P(10.6, 1.8), P(11.3, 4.2), P(10.4, 6.6), P(8.8, 8.1), P(6.4, 7.6), P(4.2, 8.3), P(1.9, 7.4), P(0.9, 5.4)); private val ROADS = listOf(P(2.4, 2.4), P(3.8, 3.4), P(5.0, 3.0), P(6.2, 4.4), P(7.6, 4.2), P(9.4, 5.0), P(9.6, 6.4))
/** Where the small map lies, a third as long. The place on itself is never near the middle of either map. */
internal val LAID = listOf(P(1, 6), P(6, 1), P(7, 6), P(2, 7), P(1, 1), P(7, 1), P(6, 7))
internal fun onItself(c: P) = c * 1.5

@Composable
private fun MapOnTheMap(stage: Stage) { val t = Hue.map; val sounds = LocalSounds.current; val path = remember { Path() }; val c = remember { LAID.random(stage.rng) }; val f = onItself(c); val q = remember { Told("find-nail", 0.75, place(f), mapOf(Bug.MIDDLE to place(P(6, 6)))) }; var pin by remember { mutableStateOf<P?>(null) }; var said by remember { mutableStateOf("") }; val go = rememberEase(0.0, stage.still); val right = said == q.answer; val room = remember { stage.slack(Sense.LENGTH, f.len).coerceIn(0.75, 1.2) }
    fun put(p: P) { val n = P((Math.round(p.x * 2) / 2.0).coerceIn(0.0, 12.0), (Math.round(p.y * 2) / 2.0).coerceIn(0.0, 12.0)); if (n != pin) { pin = n; sounds.note(420.0 + 15 * n.x, 40, 0.1f) } }
    fun say(text: String, ok: Boolean) { said = if (ok) q.answer else text; stage.answered(q, said, ok, stage = 4); if (ok) sounds.good() else sounds.thud(); go.go(4.0, 2600) }
    Place(t, if (said.isEmpty()) "A small copy of this map lies on it, not turned. Pin the place that lies exactly on 'itself', if there is one." else if (right) "Yes. The small map has a smaller one in it, and so on: they all close in on 'one' place." else "Look: a map in the map in the map. They close in on 'one' place, and that one lies on itself.", low = 118, pad = {
        if (said.isEmpty()) { Nudges(t, "Pin") { by -> put((pin ?: P(6, 6)) + by * 0.5) }; Line { Card("No such place") { say("none", false) }; Go(t, "This one", pin != null) { val p = pin!!; say(place(p), p far f <= room) } } } else Go(t, "Next", !go.busy) { stage.done(if (right) Keepsake("When a smaller copy lies on the big one, one place lies on itself. It is where the nail was.", "", "On a map with a small copy of it on top, you found that place.") else null) } }) { area ->
        val m = with(LocalDensity.current) { 14.dp.toPx() }; val u = min((area.width - 2 * m) / 12f, (area.height - 2 * m) / 12f); val plot = remember(area) { Plot(Rect(Offset((area.width - 12 * u) / 2, (area.height - 12 * u) / 2), Size(12 * u, 12 * u)), Span(P.O, P(12, 12))) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A map of an island, 12 wide and 12 high. A copy of it, a third as long, lies on it with its lowest left corner at ${place(c)}" + (pin?.let { ". Your pin is at ${place(it)}" } ?: ""); shows(Seen(if (said.isEmpty()) "MAP" else "TOLD", plot::at, f, pin)) }.fingerFor(said, { o -> if (said.isEmpty()) put(plot.back(o)); said.isEmpty() }, { o, _ -> put(plot.back(o)) })) {
            drawRect(Color(0x33000000), plot.at(P(0, 12)) + Offset(3.dp.toPx(), 5.dp.toPx()), Size(12 * u, 12 * u)); island(path, plot.at(P.O), u, 2.4f.dp.toPx()); for (i in 1..5) { val shown = if (i == 1) 1.0 else smooth(go.v - (i - 2)); if (shown <= 0) continue; val r = (1.0 / 3).pow(i); val lo = f * (1 - r); val e = (4f / i).dp.toPx(); if (shown > 0.3) { val a = plot.at(lo + P(0.0, 12 * r)); drawRect(Color(0x44000000), a + Offset(-e + 2.dp.toPx(), -e + 4.dp.toPx()), Size((12 * r * u).toFloat() + 2 * e, (12 * r * u).toFloat() + 2 * e)); drawRect(Color.White, a - Offset(e, e), Size((12 * r * u).toFloat() + 2 * e, (12 * r * u).toFloat() + 2 * e)); island(path, plot.at(lo), (r * u).toFloat(), 1.6f.dp.toPx() / i) } }
            pin?.let { if (said.isEmpty() || !right) pin(plot.at(it), if (said.isEmpty()) Hue.gold else Color(0xFF9AA3B8)) }; if (go.v >= 4) { ringOn(plot.at(f), 17f, Hue.gold); drawCircle(Hue.red, 3.5f.dp.toPx(), plot.at(f)) } } } }

// ------------------------------------------------------------------------------------------------ wood all round a photo

@Composable
private fun WoodAllRound(stage: Stage) { val t = Hue.wall; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val (w0, h0) = remember { listOf(10 to 15, 8 to 12, 8 to 14).random(stage.rng) }; val k0 = rat(w0 + 4, w0); val need = num(h0.r * k0); var w by remember { mutableIntStateOf(w0) }; var h by remember { mutableIntStateOf(h0) }; var beat by remember { mutableStateOf("ASK") }; var said by remember { mutableStateOf("") }; var tries by remember { mutableIntStateOf(0) }; val go = rememberEase(0.0, stage.still)
    val q = remember { Told("same-or-spoilt", 0.60, SameOrSpoilt.SPOILT, mapOf(Bug.ADD to SameOrSpoilt.TRUE)) }; val q2 = remember { Told("same-or-spoilt", 0.80, "square") }; val same = w == h
    fun say(text: String) { said = text; stage.answered(q, text, stage = 4, guess = 0.5); if (text == q.answer) sounds.good() else sounds.thud(); go.go(1.0, 900); beat = "TOLD" }
    fun size(a: Int, b: Int) { val x = a.coerceIn(4, 12); val y = b.coerceIn(4, 16); if (x != w || y != h) { w = x; h = y; if (beat == "OFF") beat = "PULL"; sounds.note(300.0 + 12 * (x + y), 40, 0.1f) } }
    val grownW = rat(w + 4, w); val grownH = rat(h + 4, h)
    Place(t, when (beat) { "ASK" -> "A photo of $w0 by $h0 cm has wood '2 cm' wide all round it. Is the outside the 'same shape' as the photo?"; "TOLD" -> (if (said == q.answer) "Right: " else "It looks close, but ") + "$w0 became ${w0 + 4}, ${roughly(k0.toDouble())} times as long. So $h0 should be '$need', and it is only ${h0 + 4}."
        "PULL" -> "The wood stays 2 cm wide. Pull the photo's 'corner' until photo and outside 'are' the same shape."; "OFF" -> "$w became ${w + 4}, ${roughly(grownW.toDouble())} times, but $h became ${h + 4}, ${roughly(grownH.toDouble())} times. When are those two 'the same'?"; else -> "A 'square': both sides grow the same number of times. For every other photo the wood spoils the shape." }, low = 118, pad = {
        when (beat) { "ASK" -> { Card("Yes, the same shape") { say(SameOrSpoilt.TRUE) }; Card("No, another shape") { say(SameOrSpoilt.SPOILT) } }; "TOLD" -> Go(t, "And for which photo?", !go.busy) { beat = "PULL" }
            "PULL", "OFF" -> { Nudges(t, "Corner") { by -> size(w + by.x.toInt(), h + by.y.toInt()) }; Go(t, "Now they match", beat == "PULL" && (w != w0 || h != h0)) { if (tries++ == 0) stage.answered(q2, if (same) "square" else "$w by $h", same, stage = 4); if (same) { beat = "SQUARE"; sounds.good() } else { beat = "OFF"; sounds.thud() } } }
            else -> Go(t, "Next") { stage.done(Keepsake("A border of the same width all round spoils the shape, unless the picture is a square.", "${w0 + 4} ÷ $w0 = ${roughly(k0.toDouble())}, ${h0 + 4} ÷ $h0 < ${roughly(k0.toDouble())}", "")) } } }) { area ->
        val s = min((area.width - with(LocalDensity.current) { 44.dp.toPx() }) / 16f, (area.height - with(LocalDensity.current) { 44.dp.toPx() }) / 21.4f); val lo = Offset((area.width - 15.2f * s) / 2, (area.height + 19 * s) / 2 + s * 0.6f); val plot = remember(area) { Plot(Rect(Offset(lo.x, lo.y - 21 * s), Size(16 * s, 21 * s)), Span(P(-2, -2), P(14, 19))) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A photo $w by $h cm in a frame of wood 2 cm wide"; shows(Seen(beat, plot::at, w to h)) }.fingerFor(if (beat == "OFF") "PULL" else beat, { o -> (beat == "PULL" || beat == "OFF") && plot.back(o) far P(w, h) < 5 }, { o, _ -> val p = plot.back(o); size(Math.round(p.x).toInt(), Math.round(p.y).toInt()) })) { val at = plot::at; val a = at(P(-2, h + 2)); val wood = Color(0xFF9A5B2C)
            for (i in 0..5) drawLine(Color(0x14FFFFFF), Offset(0f, size.height * i / 5), Offset(size.width, size.height * i / 5 - 30.dp.toPx()), 14.dp.toPx()); drawRect(Color(0x55000000), a + Offset(4.dp.toPx(), 7.dp.toPx()), Size((w + 4) * s, (h + 4) * s)); drawRect(wood, a, Size((w + 4) * s, (h + 4) * s)); for (i in 1..3) { val g = i * 0.5f * s; drawRect(Color(0x33401A00), a + Offset(g, g), Size((w + 4) * s - 2 * g, (h + 4) * s - 2 * g), style = Stroke(1.dp.toPx())) }; for ((c, e) in listOf(P(-2, -2) to P(0, 0), P(w + 2, -2) to P(w, 0), P(w + 2, h + 2) to P(w, h), P(-2, h + 2) to P(0, h))) drawLine(Color(0x88401A00), at(c), at(e), 1.6f.dp.toPx()); drawRect(Color(0xFF4A2408), a, Size((w + 4) * s, (h + 4) * s), style = Stroke(2.dp.toPx()))
            val box = Rect(at(P(0, h)), at(P(w, 0))); within(box) { drawRect(Color(0xFFFFC27A), box.topLeft, box.size); drawRect(Color(0xFFFF9A6B), box.topLeft, Size(box.width, box.height * 0.32f)); drawCircle(Color(0xFFFFF0B0), 1.5f * s, at(P(w * 0.62, h * 0.55))); drawOval(Color(0xFF7C4B8E), at(P(-w * 0.35, h * 0.50)), Size(box.width * 0.95f, box.height * 0.8f)); drawOval(Color(0xFF4F2F72), at(P(w * 0.35, h * 0.40)), Size(box.width, box.height * 0.8f)); drawRect(Color(0xFF2B1B4E), at(P(0.0, h * 0.14)), Size(box.width, box.height * 0.2f)) }; drawRect(Hue.paper, box.topLeft, box.size, style = Stroke(2.dp.toPx()))
            if (beat == "TOLD") { val m = P(w0 / 2.0, h0 / 2.0); val z = 1 + (k0.toDouble() - 1) * go.v; val c = at(P(m.x * (1 - z), m.y * (1 + z))); drawRect(Hue.gold, c, Size((w0 * z * s).toFloat(), (h0 * z * s).toFloat()), style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))); if (go.v >= 1) pill(set, "${w0 + 4} by $need", at(P(m.x, m.y * (1 + z))), Hue.gold, Hue.night, 16, Hue.night) }
            pill(set, "$w", at(P(w / 2.0, 1.0)), Hue.paper, Hue.night, 16, Hue.night); pill(set, "$h", at(P(w - 1.0, h / 2.0)), Hue.paper, Hue.night, 16, Hue.night); pill(set, "${w + 4}", at(P(w / 2.0, -2.0)), Color(0xFF4A2408), size = 16); pill(set, "${h + 4}", at(P(w + 2.0, h / 2.0)), Color(0xFF4A2408), size = 16)
            if (beat == "PULL" || beat == "OFF") { val o = at(P(w, h)); drawCircle(Hue.night, 15.dp.toPx(), o); drawCircle(Hue.gold, 12.5f.dp.toPx(), o); for (e in listOf(-1f, 1f)) drawLine(Hue.night, o, o + Offset(6.dp.toPx() * e, -6.dp.toPx() * e), 2.6f.dp.toPx(), StrokeCap.Round) } } } }
