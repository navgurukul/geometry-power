package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo

// The same idea where nothing looks like the practice: two fields seen from the air. No hints, no marks, no rings.

@Composable
internal fun ProveIt(stage: Stage) { var second by remember { mutableStateOf(false) }; if (!second) Flooded(stage) { if (stage.depth >= 2) second = true else stage.done(Keep.fits()) } else LapRun(stage) { stage.done(Keep.middles("One lap round the four middles is as long as both cross paths together.")) } }

/** Ploughed land between hedges. */
private fun DrawScope.field(ps: List<Offset>, u: Float, turn: Double) { val p = pathOf(ps); drawPath(p, Color(0xFFD9A760)); clipPath(p) { val c = ps.reduce(Offset::plus) / ps.size.toFloat(); val r = ps.maxOf { (it - c).getDistance() }; val d = ray(turn); val n = Offset(-d.y, d.x); var t = -r; while (t < r) { drawLine(Color(0xFFB97F3C).copy(alpha = 0.55f), c + n * t - d * r, c + n * t + d * r, 2.4f * u); t += 9 * u } }; drawPath(p, Color(0xFF3F6B2A), style = Stroke(6 * u, join = StrokeJoin.Round)); drawPath(p, Color(0xFF7FB04D), style = Stroke(2.4f * u, join = StrokeJoin.Round)) }

internal val FIELDS = listOf(58.0, 66.0, 118.0)
/** The field with room for the water round D. */
internal fun floodPlot(ps: List<P>, w: Float, h: Float, u: Float): Plot { val r = 0.36 * minOf(ps[3] far ps[2], ps[3] far ps[0]); return plotIn(Rect(0f, 0f, w, h), ps + (ps[3] + P(1.5 * r, r)) + (ps[3] - P(1.45 * r, 1.2 * r)), 36 * u, 34 * u) }

@Composable
private fun Flooded(stage: Stage, next: () -> Unit) { val laid = remember { stage.lay(para(9.6, 6.6, FIELDS.random(stage.rng))) }; val ps = laid.ps; val true_ = middle(ps); var mark by remember { mutableStateOf<P?>(null) }; var arrows by remember { mutableStateOf(false) }; var ended by remember { mutableStateOf(false) }; var good by remember { mutableStateOf(false) }; val run by rememberRun(ended, stage.still, 1300); val set = rememberGeo(); val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val q = remember { Flood() }
    fun judge() { val at = mark ?: return; val ac = ps[0] far ps[2]; val along = ((at - ps[0]) dot (ps[2] - ps[0])) / ac; val off = at far true_; val third = (ps[0] + ps[1] + ps[2]) / 3.0; val slack = minOf(maxOf(stage.slack(Sense.LENGTH, ac / 2), 0.045 * ac), 0.6 * (third far true_)); stage.estimated(Sense.LENGTH, along, ac / 2); good = off <= slack; ended = true
        stage.answered(q, if (good) "middle" else if (at far third < 0.5 * (third far true_)) "middle of the triangle ABC" else "elsewhere", look = Look.of(ps, marked = 0.0), stage = 2); if (good) sounds.good() else sounds.thud() }
    val say = if (!ended) q.say(stage.depth) else if (good) "Yes: 'half-way' from A to C. Diagonals cut each other in half." else "Diagonals halve each other, so they cross 'half-way' from A to C."
    Floor(say, Earth.grass, pad = { if (ended) Go("Go on", onClick = next) else Bar { Go("Mark it", mark != null) { judge() } } }) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { floodPlot(ps, w, h, u) }; val o = ps.map(plot::at)
        Backdrop(plot) { meadow(u); field(o, u, (ps[1] - ps[0]).dir + 20) }
        Canvas(Modifier.fillMaxSize().testTag("flood").semantics { contentDescription = "A field with corners A, B and C. The fourth corner is under water. " + if (mark == null) "Nothing is marked yet." else "You have put a mark." }.finger(onDown = { !ended }, onMove = { at, _ -> if (!ended) mark = plot.back(at) }, onUp = { at, tapped -> if (!ended) { if (tapped && mark?.let { near(at, plot.at(it) - Offset(0f, 10 * u), 26 * u) } == true) arrows = !arrows else mark = plot.back(at); sounds.pop() } })) {
            val water = if (ended) 1 - 0.55f * run else 1f; val d = o[3]; val r = 0.36f * minOf((o[3] - o[2]).getDistance(), (o[3] - o[0]).getDistance()); for ((k, dx, dy) in listOf(Triple(1f, 0f, 0f), Triple(0.72f, -0.55f, 0.42f), Triple(0.66f, 0.62f, -0.3f))) drawOval(Color(0xFF6FB6D6).copy(alpha = 0.97f * water), Offset(d.x + dx * r - 1.15f * r * k, d.y + dy * r - r * k), Size(2.3f * r * k, 2 * r * k)); for (i in 0..2) drawArc(Color.White.copy(alpha = 0.7f * water), 200f, 100f, false, Offset(d.x - r * 0.6f + i * r * 0.28f, d.y - r * 0.4f + i * r * 0.3f), Size(r * 0.6f, r * 0.3f), style = Stroke(1.8f * u, cap = StrokeCap.Round))
            if (ended) { val c = plot.at(true_); for (j in 0..3) drawLine(Hue.cream, c, mix(c, o[j], ease(run)), 4.4f * u, StrokeCap.Round); drawCircle(Hue.leaf, 7 * u, c) }; mark?.let { val m = plot.at(it); drawLine(Hue.ink, m, m - Offset(0f, 26 * u), 2.6f * u, StrokeCap.Round); drawPath(pathOf(listOf(m - Offset(0f, 27 * u), m + Offset(19 * u, -20 * u), m - Offset(0f, 13 * u))), Hue.bad); drawCircle(Hue.ink, 3.4f * u, m) }; letter(set, plot, ps.take(3).let { ps }, u, if (ended) "ABCD" else "ABC?") }
        if (!ended) { mark?.takeIf { arrows }?.let { m -> Arrows("The flag", Modifier.align(Alignment.BottomEnd)) { x, y -> mark = m + P(x * 0.25, y * 0.25) } }; QuietSpot(if (mark == null) "Put a flag in the field" else "Your flag", plot.at(mark ?: ((ps[0] + ps[1] + ps[2]) / 3.0))) { if (mark == null) mark = (ps[0] + ps[1] + ps[2]) / 3.0; arrows = !arrows } } } }

/** A lap round the middles of four sides that match in nothing: each side of it is half of a cross path. */
@Composable
private fun LapRun(stage: Stage, next: () -> Unit) { val q = remember { listOf(90 to 120, 80 to 130, 70 to 110, 100 to 140).random(stage.rng).let { Lap(it.first, it.second) } }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<Int?>(null) }; val run by rememberRun(given, stage.still, 2600); val set = rememberGeo(); val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    // Two paths of these lengths crossing anywhere but in their middles.
    val ps = remember { val x = P.O; val t = 38 + stage.rng.nextInt(30).toDouble(); val u = P.polar(1.0, t); val v = P.polar(1.0, t + 74); listOf(x - u * (q.p * 0.34), x - v * (q.r * 0.63), x + u * (q.p * 0.66), x + v * (q.r * 0.37)) }; val said = given; val half = { n: Int -> tidy(n / 2.0) }
    val say = if (said == null) q.say(stage.depth) else (if ("$said" == q.answer) "Yes. " else "Not $said m. ") + "Each side of the lap is 'half' of a path."
    Floor(say, Earth.grass, pad = { if (said == null) Number(typed, " m", { typed = it }) { n -> given = n; stage.answered(q, "$n", stage = 3); if ("$n" == q.answer) sounds.good() else sounds.thud() } else { Slip("${half(q.p)} + ${half(q.r)} + ${half(q.p)} + ${half(q.r)} = ${q.answer} m"); Go("Go on", onClick = next) } }) {
        val dp = LocalDensity.current.density; fun DrawScope.map(): Plot { return plotIn(Rect(0f, 0f, size.width, size.height), ps, 26 * dp) }; Backdrop(constraints.maxWidth, constraints.maxHeight) { meadow(dp); field(ps.map(map()::at), dp, 25.0) }
        Canvas(Modifier.fillMaxSize().testTag("lap").semantics { contentDescription = "A field with four unequal sides, crossed by two paths of ${q.p} and ${q.r} metres. A lap runs round the middles of its sides." }) { val u = density; val plot = map(); val o = ps.map(plot::at); for ((i, j) in listOf(0 to 2, 1 to 3)) drawLine(Hue.cream, o[i], o[j], 5 * u, StrokeCap.Round); val m = ps.indices.map { plot.at(mid(ps[it], ps[(it + 1) % 4])) }
            shape(m, Hue.bad, Stroke(3.6f * u, join = StrokeJoin.Round, pathEffect = dashes(u))); for (c in m) drawCircle(Hue.bad, 5 * u, c); if (said != null) { for (i in 0..3) { val g = part(run, i * 0.24f, i * 0.24f + 0.24f); if (g > 0) { val col = if (i % 2 == 0) Hue.one else Hue.two; thread(m[i], mix(m[i], m[(i + 1) % 4], g), u, col, 5f); if (g > 0.9f) stamp(set, half(if (i % 2 == 0) q.p else q.r), (m[i] + m[(i + 1) % 4]) / 2f, u, col, 14f) } } }
            stamp(set, "${q.p} m", mix(o[0], o[2], 0.80f), u, Hue.one, 14f); stamp(set, "${q.r} m", mix(o[1], o[3], 0.20f), u, Hue.two, 14f) } } }
