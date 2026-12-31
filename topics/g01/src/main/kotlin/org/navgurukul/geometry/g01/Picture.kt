package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Way 5: go closer and closer to a drawn line, then further and further off. The ink always has a width and two ends; the line it stands for has neither. */
@Composable
internal fun OnlyPicture(stage: Stage) { var beat by remember { mutableIntStateOf(0) }; val r = stage.rng; val q = remember { Make.drawn(r) }
    when (beat) { 0 -> Closer(stage) { beat = 1 }; 1 -> Further(stage) { beat = 2 }; 2 -> Sorting(stage) { beat = 3 }
        else -> AskOnIt(stage, q, "Keep this", Told.DRAWN) { stage.done(Keepsake("A drawing of a line has a width and two ends. The 'line' itself has no width and no end.", lineBar("AB"), "However thin your pen, ×10 made its mark a band.")) } } }

/** A pen mark: how far it lies from the first one's middle, and how wide and long it is, all in dp as first drawn. */
private class Pen(val off: Double, val wide: Double, val half: Double)

/** The sheet of paper: a little in from the sides of the screen, while its canvas keeps the whole width, so that ink, dots and fingers all measure from one middle. */
private val Page = GenericShape { s, _ -> val e = s.width / 45; val r = CornerRadius(e * 2.5f); addRoundRect(RoundRect(e, 0f, s.width - e, s.height, r)) }

/** The sheet at 10 to the [zoom] times its size, with [cam] in the middle, off the first mark's middle. */
private fun DrawScope.ink(pens: List<Pen>, zoom: Float, cam: Double, deg: Double) { val d = density; val k = 10.0.pow(zoom.toDouble()); val c = Offset(size.width / 2, size.height / 2); val u = ray(deg); val n = u.left; val reach = size.maxDimension
    pens.forEachIndexed { i, p -> val w = max(1.7, p.wide * k) * d; if (p.wide * k > 4000) { drawRect(TONES[i % TONES.size]); return@forEachIndexed }; val m = c + n * ((p.off - cam) * k * d); val half = min(p.half * k * d, reach.toDouble()).toFloat(); if (half < 1f) return@forEachIndexed
        // Ink has a rough edge once it is seen from close by.
        val rough = (w * 0.05).coerceAtMost(9.0 * d).toFloat(); val g = Random(7 + i); val steps = 26; val a = m - u * half; val b = m + u * half; val up = pen; up.rewind(); for (j in 0..steps) { val q = mix(a, b, j / steps.toFloat()) + n * (w.toFloat() / 2 + if (w > 9 * d) (g.nextFloat() - 0.5f) * rough else 0f); if (j == 0) up.moveTo(q.x, q.y) else up.lineTo(q.x, q.y) }; for (j in steps downTo 0) { val q = mix(a, b, j / steps.toFloat()) - n * (w.toFloat() / 2 + if (w > 9 * d) (g.nextFloat() - 0.5f) * rough else 0f); up.lineTo(q.x, q.y) }; up.close(); drawPath(up, TONES[i % TONES.size]) } }
private val TONES = listOf(Color(0xFF3B4C5E), Color(0xFFF2B23A), Color(0xFF1C7F86), Color(0xFFFFFFFF))
private val SEEN = listOf("×1", "×10", "×100", "×1000")

/** Closer: the line of ink becomes a band. A thinner pen helps for one press of the button, and no longer. */
@Composable
private fun Closer(stage: Stage, onNext: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); val dp = LocalDensity.current.density; val deg = remember { slant(stage.pose(), stage.rng) }; val zoom = rememberGlide(); var level by remember { mutableIntStateOf(0) }; val pens = remember { mutableStateListOf(Pen(0.0, 3.0, 400.0)) }; val cam = rememberGlide(); var camTo by remember { mutableStateOf(0.0 to 0.0) }; val at = camTo.first + (camTo.second - camTo.first) * cam.at; val band = level == pens.size
    fun closer() { if (zoom.busy || band || level >= 3) return; level++; camTo = at to pens.last().off; cam.set(0f); cam.to(1f, 500); zoom.to(level.toFloat(), 1100) { sounds.thud() } }
    fun mark(off: Double) { if (!band || zoom.busy || pens.size > 3) return; pens += Pen(off, 3.0 / 10.0.pow(level), 400.0); sounds.pop() }
    val end = pens.size > 3; val say = when { level == 0 -> "Ella drew line AB with a thin pen. Go 'closer'."; end -> "However thin the pen, its ink has a 'width'. A line has none."; band -> if (level == 1) "Now her ink is a wide band! Tap where in it the 'line' is." else "A band again! Tap where the 'line' is."; else -> if (level == 1) "That pen was 'ten times' thinner. Go closer and see." else "Thinner again. Go closer and see." }
    Place(say, null, Land.PAPER, pad = { Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { if (end) Go("Now step back") { onNext() } else Go("×10", !band && !zoom.busy) { closer() } } }) { size ->
        Canvas(Modifier.fillMaxSize().clip(Page).border(1.dp, Color(0x33203040), Page).testTag("sheet").semantics { shows(deg); contentDescription = "Seen ${SEEN[level]}: the ink is ${if (level == 0) "a thin line" else "a wide band"}" }.finger(onDown = { band }, onUp = { o, _ -> val k = 10.0.pow(level); val off = (o - Offset(size.width / 2, size.height / 2)).dot(ray(deg).left) / dp / k + at; val p = pens.last(); if (abs(off - p.off) <= p.wide / 2 * 1.25) mark(off.coerceIn(p.off - p.wide * 0.4, p.off + p.wide * 0.4)) })) {
            ink(pens, zoom.at, at, deg); if (zoom.at < 0.5f) { val u = ray(deg); for ((s, n) in listOf(-1f to "A", 1f to "B")) { val c = Offset(size.width / 2, size.height / 2) + u * (s * 95 * dp * 10f.pow(zoom.at)); drawCircle(TONES[0], 5 * dp, c); geo(set, n, c + u.left * (22 * dp), sans((20 / fontScale).sp, Salt.ink.copy(alpha = 1 - zoom.at * 2), FontWeight.Bold)) } }
            plate(set, SEEN[zoom.at.roundToInt().coerceIn(0, 3)], Offset(size.width, 24 * dp), 19f, Salt.glow, Color(0xFFE4F0F3), Rect(0f, 8 * dp, this.size.width - 18 * dp, 60 * dp)) }
        if (band && !zoom.busy) Here { val c = Offset(size.width / 2, size.height / 2); for ((n, f) in listOf("The middle of the band" to 0.0, "Its edge" to 0.38)) Hush(n, c + ray(deg).left * (f * 30 * dp).toFloat()) { val p = pens.last(); mark(p.off + p.wide * f) } }
        if (level == 0) Box(Modifier.fillMaxSize().padding(14.dp), Alignment.BottomStart) { Ella(Modifier.size(78.dp, 43.dp), EllaMood.HAPPY) } } }

/** What lies under the drawing, further and further out: the sheet, the table it lies on, the yard the table stands in, the land round the yard. At 10 to the [zoom] times its size each thing is as large as the whole screen was one step before. */
private fun DrawScope.around(zoom: Float) { val d = density; val c = Offset(size.width / 2, size.height / 2)
    for (i in 3 downTo 0) { val k = 10f.pow(zoom + i); if (k < 0.004f || i < 3 && k > 40f) continue; val z = Size(size.width * k, size.height * k); val o = c - Offset(z.width / 2, z.height / 2); fun at(x: Float, y: Float): Offset { return Offset(o.x + z.width * x, o.y + z.height * y) }; val s = z.width
        when (i) {
            0 -> { drawRect(Salt.shade, o + Offset(2 * d, 4 * d) * min(1f, k * 4), z); drawRect(Color(0xFFFCFCFA), o, z); drawRect(Color(0x33203040), o, z, style = Stroke(d)) }
            1 -> { drawRoundRect(Salt.shade, o + Offset(3 * d, 6 * d) * min(1f, k * 4), z, CornerRadius(s * 0.03f)); drawRoundRect(Color(0xFFDDB98A), o, z, CornerRadius(s * 0.03f)); for (j in 1..4) drawLine(Color(0x33754A1B), at(j / 5f, 0f), at(j / 5f, 1f), max(1f, s * 0.004f)); drawCircle(Color(0xFFFFFFFF), s * 0.07f, at(0.8f, 0.2f)); drawCircle(Color(0xFF9A5B2C), s * 0.052f, at(0.8f, 0.2f)); drawLine(Salt.red, at(0.14f, 0.74f), at(0.3f, 0.86f), s * 0.018f, StrokeCap.Round) }
            2 -> { drawRect(Color(0xFFE9DFC6), o, z); drawRect(Color(0xFFB98A5A), o, z, style = Stroke(max(1.5f, s * 0.016f))); for ((x, y) in listOf(0.16f to 0.16f, 0.84f to 0.86f, 0.2f to 0.82f)) { drawCircle(Color(0xFF5E9A62), s * 0.085f, at(x, y)); drawCircle(Color(0xFF3F7D4E), s * 0.045f, at(x, y)) }; drawRect(Color(0xFFC97B4A), at(0.62f, 0.07f), Size(s * 0.27f, s * 0.2f)); drawLine(Color(0x66FFFFFF), at(0.62f, 0.07f) + Offset(0f, s * 0.1f), at(0.89f, 0.07f) + Offset(0f, s * 0.1f), max(1f, s * 0.008f)) }
            else -> { drawRect(Color(0xFFDDE3B0)); val cw = s / 4; val ch = z.height / 6; for (x in -1..4) for (y in -1..6) if ((x + y) % 2 == 0) drawRect(if ((x * 3 + y) % 4 == 0) Color(0xFFCBD79A) else Color(0xFFE9DDA4), o + Offset(cw * x + (y % 2) * cw * 0.3f, ch * y) + Offset(s * 0.008f, s * 0.008f), Size(cw - s * 0.016f, ch - s * 0.016f)); for ((x, y) in listOf(0.2f to 0.24f, 0.29f to 0.2f, 0.78f to 0.7f, 0.86f to 0.75f, 0.74f to 0.8f)) drawRect(Color(0xFFC97B4A), at(x, y), Size(s * 0.035f, s * 0.028f)) } } } }

/** Further: from far off the drawing is a short dash. Drawn longer, over the table, the yard and the land, it is enough until the next step back. */
@Composable
private fun Further(stage: Stage, onNext: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); val dp = LocalDensity.current.density; val deg = remember { slant(stage.pose(), stage.rng) }; val zoom = rememberGlide(); var level by remember { mutableIntStateOf(0) }; var long by remember { mutableIntStateOf(0) }; val grow = rememberGlide()
    fun back() { if (zoom.busy || level > long) return; level++; zoom.to(-level.toFloat(), 1000) { sounds.thud() } }
    fun more() { long++; grow.to(if (long == 3) 2.9f else long.toFloat(), 1000) }
    val short = level > long; val end = long == 3; val say = when { level == 0 -> "Is this drawing 'all' of line AB? Step back and see."; end -> "Every drawing 'stops' somewhere. The line does not."; short && level == 1 -> "It 'stops', on both sides! Then it cannot be the whole line."; short -> "From here it 'stops' again, just past the ${if (level == 2) "table" else "yard"}."; else -> "Now it runs right across the ${if (level == 1) "table" else "yard"}. Step back again." }
    Place(say, null, Land.PAPER, pad = { if (end) Go("Next", !grow.busy) { onNext() } else if (short) Go("Draw it longer", !zoom.busy) { more() } else Go("÷10", !grow.busy && !zoom.busy) { back() } }) { size ->
        Canvas(Modifier.fillMaxSize().clip(Page).border(1.dp, Color(0x33203040), Page).testTag("sheet").semantics { contentDescription = if (short) "A short dash with two ends" else "A line across the sheet" }) { if (zoom.at < 0f) around(zoom.at); val g = 10.0.pow(grow.at.toDouble()); val u = ray(deg); val c = Offset(size.width / 2, size.height / 2); val half = toEdge(c, u, Rect(Offset.Zero, size)) / dp * 1.1 * g; ink(listOf(Pen(0.0, 3.0, half)), zoom.at, 0.0, deg); val k = 10.0.pow(zoom.at.toDouble()); val e = (half * k * dp).toFloat()
            if (zoom.at > -0.6f) for ((s, n) in listOf(-1f to "A", 1f to "B")) { val o = c + u * (s * (95 * dp * k).toFloat()); drawCircle(TONES[0], 5 * dp, o); geo(set, n, o + u.left * (22 * dp), sans((20 / fontScale).sp, Salt.ink.copy(alpha = (1 + zoom.at / 0.6f).coerceIn(0f, 1f)), FontWeight.Bold)) }
            if ((short || end) && !zoom.busy && !grow.busy && level > 0) for (s in listOf(-1f, 1f)) drawCircle(Salt.red, 8 * dp, c + u * (s * e), style = Stroke(2.4f * dp))
            plate(set, if (zoom.at > -0.5f) "×1" else "÷" + "1" + "0".repeat(-zoom.at.roundToInt()), Offset(size.width, 24 * dp), 19f, Salt.glow, Color(0xFFE4F0F3), Rect(0f, 8 * dp, this.size.width - 18 * dp, 60 * dp)) } } }

/** Four truths, each about the ink or about the line. */
@Composable
private fun Sorting(stage: Stage, onNext: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); val dp = LocalDensity.current.density; val tiles = remember { listOf("a width" to true, "two ends" to true, "no width" to false, "no end" to false).shuffled(stage.rng) }; var i by remember { mutableIntStateOf(0) }; var slip by remember { mutableStateOf<String?>(null) }; var held by remember { mutableStateOf(Offset.Zero) }; val fly = rememberGlide()
    fun put(ink: Boolean) { if (i >= 4 || fly.busy) return; val (t, truth) = tiles[i]; if (truth == ink) { sounds.good(); slip = null; i++; held = Offset.Zero } else { sounds.pop(); held = Offset.Zero; slip = when (t) { "a width" -> "×10 made the 'ink' wide. The line has no width."; "two ends" -> "Stepping back, the 'ink' stopped. The line never does."; "no width" -> "The ink became a band each time. Only the 'line' has no width."; else -> "The drawing stopped each time. Only the 'line' has no end." } } }
    Place(slip ?: if (i >= 4) "The drawing helps you think of the line. It is 'not' the line." else "What has '${tiles[i].first}': the drawing, or the line?", if (i == 0 && slip == null) "Drag it, or tap a box." else null, Land.PAPER, pad = { Go("Next", i >= 4) { onNext() } }) { size -> val bw = size.width / 2 - 18 * dp; val spare = (size.height - 362 * dp).coerceAtLeast(0f); val top = 96 * dp + spare * 0.24f; val bh = (size.height - top - 6 * dp).coerceAtMost(260 * dp + spare * 0.4f); fun box(l: Boolean) = Rect(Offset(if (l) 12 * dp else size.width / 2 + 6 * dp, top), Size(bw, bh))
    val home = Offset(size.width / 2, 44 * dp + spare * 0.12f)
        Canvas(Modifier.fillMaxSize().testTag("sort").semantics { shows(tiles); contentDescription = "Two boxes: the drawing, and the line" }.finger(onDown = { i < 4 }, onMove = { _, by -> held += by }, onUp = { o, tapped -> val p = if (tapped) o else home + held; if (box(true).contains(p)) put(true) else if (box(false).contains(p)) put(false) else held = Offset.Zero })) {
            for (l in listOf(true, false)) { val r = box(l); val over = r.contains(home + held); drawRoundRect(if (l) Color(0xFFF1EDE2) else Color(0xFFE2F1F2), r.topLeft, r.size, CornerRadius(18 * dp)); drawRoundRect(if (over) Salt.sunDark else Color(0x33203040), r.topLeft, r.size, CornerRadius(18 * dp), style = Stroke((if (over) 3 else 1) * dp)); val c = Offset(r.center.x, r.top + 48 * dp); val u = ray(24.0)
                if (l) drawLine(TONES[0], c - u * (44 * dp), c + u * (44 * dp), 9 * dp, StrokeCap.Butt) else { val a = c - u * (62 * dp); val b = c + u * (62 * dp); drawLine(Salt.sweet, a, b, 1.6f * dp, StrokeCap.Butt, dash(5 * dp, 4 * dp)); head(a, -u, Salt.sweet, 11 * dp); head(b, u, Salt.sweet, 11 * dp) }
                geo(set, if (l) "The drawing has" else "The line has", Offset(r.center.x, r.top + 98 * dp), sans((16 / fontScale).sp, Salt.ink, FontWeight.Bold)); tiles.take(i).filter { it.second == l }.forEachIndexed { j, t -> plate(set, t.first, Offset(r.center.x, r.top + (134 + 40 * j) * dp), 17f) } }
            if (i < 4) plate(set, tiles[i].first, home + held, 21f, Salt.ink, Color(0xFFFFE3A6)) }
        Here { if (i < 4) { Hush("The drawing has it", box(true).center, 90.dp) { put(true) }; Hush("The line has it", box(false).center, 90.dp) { put(false) } } } } }
