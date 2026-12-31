package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Two tasks nobody has shown the way to: a swing, and a table with only its sines left.

@Composable
internal fun ProveWay(stage: Stage) { val swing = remember { stage.rng.nextBoolean() }; if (swing) FairSwing(stage) else TornTable(stage) }

/** A swing: ropes of [l] metres, let go [a]° out from straight down. How much higher is the seat? */
internal class Seat(val l: Double, val a: Int) { val truth = l - l * cosD(a.toDouble()); val swapped = l - l * sinD(a.toDouble())
    /** Two-place cosines move this small difference by up to half a hundredth of a rope. */
    val room = maxOf(0.03 * truth, 0.0055 * l)
    fun right(x: Double) = abs(x - truth) <= room + 1e-9
    fun heard(x: Double) = if (right(x)) len(truth) else if (abs(x - swapped) <= maxOf(0.03 * swapped, 0.0055 * l)) len(swapped) else dec(x, 2).let { if (it == len(truth)) dec(x, 3) else it }
    val told = Told("find-side", 0.62, len(truth), mapOf(Bug.SWAP to len(swapped)))
    companion object { val ALL = listOf(2.0, 2.5, 3.0, 4.0).flatMap { l -> listOf(35, 37, 50, 53, 55).map { Seat(l, it) } }; fun one(rng: Random) = ALL.random(rng) } }

@Composable
private fun FairSwing(stage: Stage) { val t = Hue.fair; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val q = remember { Seat.one(stage.rng) }; var text by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Double?>(null) }; val go = rememberEase(0.0, stage.still); val x = said; val ok = x != null && q.right(x); val awake = rememberAwake(); val time by rememberFrames(!stage.still, awake); LaunchedEffect(Unit) { stage.asked() }
    Place(t, if (x == null) "The '${len(q.l)} m' ropes are pulled '${q.a}°' out: how much 'higher' is the seat than before?" else if (ok) "Yes, '${len(q.truth)} m' higher. The seat hangs ${len(q.l * cosD(q.a.toDouble()))} m below the bar there." else if (x > q.l) "${len(x)} m higher? The ropes are only ${len(q.l)} m long." else if (q.heard(x) == len(q.swapped)) "${len(q.l)} × sin ${q.a}° is how far 'out' the seat is, not how far down it hangs." else "${len(x)} m is ${if (x > q.truth) "too much" else "too little"}: see the 'red' line.",
        if (x == null) "" else "${len(q.l)} − ${len(q.l)} × cos ${q.a}° = ${len(q.truth)}", least = 190, pads = 74, pad = { if (x == null) SumKeys(t, text, "m", listOf(q.a), onText = { text = it }) { v -> said = v; stage.answered(q.told, q.heard(v), q.right(v), stage = 3); if (q.right(v)) { sounds.good(); go.go(1.0, 3600) } else sounds.thud() } else Go(t, "Done", !go.busy) { stage.done(Keepsake("No square corner in sight? Draw one level line, and a right triangle appears.", "higher by L − L × cos A", "Ropes of ${len(q.l)} m at ${q.a}°: the seat is ${len(q.truth)} m higher.")) } }) { area -> val k = min((area.height - 78 * den) / q.l.toFloat(), (area.width * 0.60f - 48 * den) / (q.l * sinD(q.a.toDouble())).toFloat()); val l = (q.l * k).toFloat(); val bar = Offset(area.width * 0.40f, 26 * den + ((area.height - l - 78 * den) * 0.42f).coerceIn(0f, 130 * den)); val held = bar + turned(Offset(0f, l), -q.a.toDouble()); val out = q.a * kotlin.math.cos(go.v * 2 * Math.PI); val seat = bar + turned(Offset(0f, l), -out); val low = bar + Offset(0f, l)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A swing at a fair, held ${q.a}° out from straight down"; shows(Seen("ASK", { low }, q, x)) }.wakes(awake)) { val w = size.width; val g = min(low.y + dp(26f), size.height - dp(4f)); fair(path, g, if (stage.still) 0f else time); var i = 0; while (i * dp(26f) < w) { val o = Offset(i * dp(26f) + dp(8f), dp(5f) + dp(5f) * abs(sin(i * 1.2f))); drawCircle(listOf(Color(0xFFFFD37A), Color(0xFFFF8FA3), Color(0xFF9AD0FF))[i % 3], dp(3f), o); i++ }
            for (s in listOf(-1f, 1f)) drawLine(Color(0xFFE9B08C), bar + Offset(s * dp(3f), -dp(4f)), Offset(bar.x + s * dp(56f), g), dp(5f), StrokeCap.Round); dashed(bar, low, Color(0x99FFFFFF), 2f); drawRoundRect(Color(0x66FFFFFF), low - Offset(dp(13f), dp(2f)), Size(dp(26f), dp(5f))); drawLine(Color(0xFFFFF3EC), bar, seat, dp(3f), StrokeCap.Round); drawArc(Color(0xFFFFD37A), 90f, -out.toFloat(), false, bar - Offset(dp(40f), dp(40f)), Size(dp(80f), dp(80f)), style = Stroke(dp(3f), cap = StrokeCap.Round)); if (!go.busy) label(set, "${q.a}°", bar + turned(Offset(0f, dp(62f)), -q.a / 2.0), Color(0xFF2A1030), size = 15)
            val u = turned(Offset(1f, 0f), -out); drawLine(Color(0xFFFFB454), seat - u * dp(15f), seat + u * dp(15f), dp(6f), StrokeCap.Round); val up = turned(Offset(0f, -1f), -out); drawLine(Color(0xFF4FA8A0), seat + up * dp(4f), seat + up * dp(22f), dp(13f), StrokeCap.Round); drawCircle(Color(0xFF1E1512), dp(8f), seat + up * dp(35f)); drawCircle(Color(0xFF9A5B36), dp(6.8f), seat + up * dp(34f) + u * dp(1.4f)); drawLine(Color(0xFF2E2740), seat + u * dp(6f), seat + u * dp(20f) - up * dp(6f), dp(6f), StrokeCap.Round); label(set, "${len(q.l)} m", bar + (seat - bar) * 0.52f + u * dp(28f), Hue.slope, Color.White, 15)
            if (x == null) label(set, "? higher", Offset(low.x + dp(4f), (low.y + held.y) / 2), Hue.red, Color.White, 16) else { val lev = Offset(bar.x, held.y); if (go.busy) dashed(Offset(2 * bar.x - held.x, held.y), held, Hue.alongLit, 2f) else drawLine(Hue.alongLit, lev, held, dp(3f), StrokeCap.Round); drawLine(Hue.upLit, lev, low, dp(5f), StrokeCap.Round); label(set, "${len(q.truth)} m", (lev + low) / 2f - Offset(dp(34f), 0f), Hue.up, Color.White, 15); if (!ok) { val y = (low.y - x * k).toFloat().coerceIn(dp(8f), g); dashed(Offset(bar.x - dp(16f), y), Offset(w - dp(8f), y), Hue.red, 3f); label(set, "${len(x)} m", Offset(w - dp(40f), y), Hue.red, Color.White, 14) } } } } }
/** The fair behind and below: a wheel, two stalls, and pools of lamplight on the ground at [g]. */
private fun DrawScope.fair(path: Path, g: Float, time: Float) { val w = size.width; val h = size.height; wheel(Offset(w * 0.07f, g - dp(86f)), dp(58f), time)
    for ((c, s) in listOf(0.80f to 1f, 0.97f to 0.8f)) { val o = Offset(w * c, g); val b = dp(27f) * s; val top = dp(58f) * s; drawRect(Color(0xFF4D2652), o - Offset(b, top * 0.55f), Size(b * 2, top * 0.55f)); for (i in 0..5) { path.rewind(); path.moveTo(o.x, o.y - top); path.lineTo(o.x - b * 1.2f + b * 0.4f * i, o.y - top * 0.5f); path.lineTo(o.x - b * 1.2f + b * 0.4f * (i + 1), o.y - top * 0.5f); path.close(); drawPath(path, if (i % 2 == 0) Color(0xFF9A4A6A) else Color(0xFF6E3A66)) } }
    drawRect(Color(0xFF3A1B3F), Offset(0f, g), Size(w, h - g + 1)); var y = g + dp(30f); var i = 0; while (y < h - dp(6f)) { val c = Offset(w * (((i * 43 + 22) % 100) / 100f), y); val r = dp(46f + 9f * i); drawOval(Color(0x16FFD37A), c - Offset(r, r * 0.2f), Size(r * 2, r * 0.4f)); drawOval(Color(0x16FFD37A), c - Offset(r * 0.6f, r * 0.12f), Size(r * 1.2f, r * 0.24f)); y += dp(26f + 5f * i); i++ } }
/** A big wheel far off, turning slowly. */
private fun DrawScope.wheel(o: Offset, r: Float, time: Float) { val c = Color(0x66FFD37A); drawCircle(c, r, o, style = Stroke(dp(2.4f))); drawCircle(c, r * 0.8f, o, style = Stroke(dp(1.2f))); for (i in 0 until 10) { val e = o + turned(Offset(r, 0f), i * 36.0 + time * 7); drawLine(c, o, e, dp(1.4f)); drawCircle(if (i % 2 == 0) Color(0x99FF8FA3) else Color(0x999AD0FF), dp(4.4f), e + Offset(0f, dp(4f))) }; for (s in listOf(-1f, 1f)) drawLine(c, o, o + Offset(s * r * 0.5f, r + dp(24f)), dp(3f)) }

/** A table of sines, and a cosine to find in it. */
internal class Torn(val a: Int, rng: Random) { val answer = 90 - a; val rows: List<Int> = (listOf(a, 90 - a) + (2..17).map { it * 5 + if (a % 5 == 0) 0 else a % 5 }.filter { it != a && it != 90 - a && abs(it - a) > 3 && abs(it - 90 + a) > 3 && it < 88 }.shuffled(rng).take(5)).sorted(); val told = Told("name-it", 0.45, "$answer", mapOf(Bug.SWAP to "$a"))
    companion object { fun one(rng: Random): Torn { while (true) { val a = rng.nextInt(12, 79); if (a !in 40..50) return Torn(a, rng) } } } }

@Composable
private fun TornTable(stage: Stage) { val t = Hue.leaf; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val q = remember { Torn.one(stage.rng) }; var said by remember { mutableIntStateOf(-1) }; val done = said >= 0; val ok = said == q.answer; LaunchedEffect(Unit) { stage.asked() }
    fun tap(i: Int) { if (done) return; val r = q.rows[i]; said = r; stage.answered(q.told, "$r", guess = 0.14, stage = 3); if (r == q.answer) sounds.good() else sounds.thud() }
    Place(t, if (!done) "This old table is torn: only the 'sines' are left. Tap the row that gives 'cos ${q.a}°'." else if (ok) "Yes: 90° − ${q.a}° = ${q.answer}°, the partner corner." else if (said == q.a) "That row is sin ${q.a}°. The cosine is the sine of the 'partner' corner." else "That is sin $said°. The partner of ${q.a}° is 90° − ${q.a}° = '${q.answer}°'.", if (!done) "" else "cos ${q.a}° = sin ${q.answer}° = ${share(sinD(q.answer.toDouble()))}", pads = 74, pad = { if (done) Go(t, "Done") { stage.done(Keepsake("The two sharp corners of a right triangle share 90°, and one's cosine is the other's sine.", "cos A = sin(90° − A)", "In a table with only sines, cos ${q.a}° stands at ${q.answer}°: ${share(sinD(q.answer.toDouble()))}.")) } }) { area -> val n = q.rows.size; val top = 40 * den; val row = (area.height - top - 26 * den) / n; val x0 = area.width * 0.12f; val x1 = area.width * 0.88f; fun mid(i: Int) = Offset(area.width / 2, top + row * (i + 0.5f))
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A torn table of sines, ${n} rows"; shows(Seen("ASK", { p -> mid(p.x.toInt()) }, q, said)) }.fingerFor(done, { !done }, { _, _ -> }, { o, tapped -> if (tapped && o.y > top) tap(((o.y - top) / row).toInt().coerceIn(0, n - 1)) })) {
            path.rewind(); path.moveTo(x0, dp(6f)); path.lineTo(x1 - dp(20f), dp(6f)); var y = dp(6f); var i = 0; while (y < size.height - dp(14f)) { path.lineTo(x1 - dp(if (i % 2 == 0) 4f else 17f) - dp(5f) * sin(i * 2.1f), y + dp(8f)); y += dp(15f); i++ }; path.lineTo(x0 + dp(6f), size.height - dp(8f)); path.close(); drawPath(path, Color(0xFFFDF6E2)); drawPath(path, Color(0xFF8A5A14), style = Stroke(dp(2f))); val c1 = x0 + (x1 - x0) * 0.27f; val c2 = x0 + (x1 - x0) * 0.68f; write(set, "A", Offset(c1, dp(23f)), Hue.night, 17); write(set, "sin A", Offset(c2, dp(23f)), Hue.up, 17); drawLine(Color(0xFF8A5A14), Offset(x0 + dp(8f), top - dp(3f)), Offset(x1 - dp(24f), top - dp(3f)), dp(1.6f))
            for ((j, r) in q.rows.withIndex()) { val o = mid(j); if (done && (r == q.answer || r == said)) drawRoundRect(if (r == q.answer) Color(0xFFFFE08A) else Color(0x55E23A2E), Offset(x0 + dp(8f), o.y - row / 2 + dp(2f)), Size(x1 - x0 - dp(34f), row - dp(4f)), androidx.compose.ui.geometry.CornerRadius(dp(7f))); write(set, "$r°", Offset(c1, o.y), Hue.night, 19); write(set, share(sinD(r.toDouble())), Offset(c2, o.y), Hue.up, 19); if (j < n - 1) drawLine(Color(0x338A5A14), Offset(x0 + dp(8f), o.y + row / 2), Offset(x1 - dp(24f), o.y + row / 2), dp(1.2f)) } }
        if (!done) for (j in 0 until n) QuietSpot("Row ${q.rows[j]}°", mid(j)) { tap(j) } } }
