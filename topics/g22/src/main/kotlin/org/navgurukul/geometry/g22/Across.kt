package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

// "Straight across your screen". The thumb runs along two edges of the glass, and its light unrolls into one long strip. Then it cuts the corner.

internal val ICE = Brush.verticalGradient(listOf(Color(0xFFE8F3FB), Color(0xFFD3E5F4), Color(0xFFBBD3EA)))
private val GLASS = listOf(Color(0xFF0D1326), Color(0xFF172042), Color(0xFF0F1730))

@Composable
internal fun AcrossWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val first = remember { stage.rng.nextInt(4) }
    key(at) { if (stage.depth <= 1) when (at) { 0 -> Cut(stage, 320, 240, first, walk = true) { at = 1 }; 1 -> Cut(stage, 200, 200, (first + 1) % 4, walk = false) { at = 2 }; else -> Patches(stage, 240 to 320) { stage.done(Keep.across()) } }
        else when (at) { 0 -> Cut(stage, 320, 240, first, walk = false) { at = 1 }; 1 -> Patches(stage, 240 to 320) { at = 2 }; else -> { val q = remember { Make.long(stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.across()) } } } } }

/** One glass, [w] by [h] dots. With [walk] the thumb goes round the corner first. Then a guess on the strip, and then the straight run. */
@Composable
private fun Cut(stage: Stage, w: Int, h: Int, turn: Int, walk: Boolean, onDone: () -> Unit) {
    val round = w + h; val truth = sqrt((w * w + h * h).toDouble()); var step by remember { mutableIntStateOf(if (walk) 0 else 1) } // 0 round the corner, 1 guess, 2 straight, 3 told
    var far by remember { mutableDoubleStateOf(if (walk) 0.0 else round.toDouble()) }; var straight by remember { mutableDoubleStateOf(0.0) }; var mark by remember { mutableDoubleStateOf(-1.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val still = stage.still
    val q = remember { ThirdLong(minOf(w, h), maxOf(w, h), null, "", false) }; var close by remember { mutableStateOf(false) }; var going by remember { mutableStateOf(false) }
    val all = listOf(P(0, 0), P(w, 0), P(w, h), P(0, h)); val v = all[turn]; val a = all[(turn + 1) % 4]; val b = all[(turn + 3) % 4]; val leg = a far v; val tri = listOf(a, v, b)
    fun home() { if (step == 0) { far = round.toDouble(); sounds.good(); step = 1; stage.asked() } else if (step == 2) { straight = truth; sounds.good(); buzz(); step = 3 } }
    fun run() { if (going || step != 0 && step != 2) return; going = true; val end = if (step == 0) round.toDouble() else truth; val from = if (step == 0) far else straight; scope.launch { if (!still) Animatable(from.toFloat()).animateTo(end.toFloat(), tween((2.6 * (end - from)).toInt().coerceAtLeast(80), easing = LinearEasing)) { if (step == 0) far = value.toDouble() else straight = value.toDouble() }; going = false; home() } }
    fun set(x: Double) { if (step != 1) return; val r = (x / 5).roundToInt() * 5.0; val k = r.coerceIn(0.0, 600.0); if (k != mark) { mark = k; if ((k / 25).toInt() * 25.0 == k) sounds.note(220.0 + k / 2, 40, 0.08f) } }
    fun guess() { close = stage.estimated(Sense.LENGTH, mark, truth); val n = num(mark, 0); val said = if (close) q.answer else q.bugAnswers.values.firstOrNull { it == n } ?: n; stage.answered(q, said, correct = close, look = Look.of(tri), stage = 1, turned = 0.0); step = 2; sounds.pop() }
    val say = when (step) { 0 -> "Put your thumb on the light. Run it 'round' the corner, along two edges."; 1 -> if (walk) "Round the corner is '$round' dots. 'Mark' how long it is 'c:straight across'." else "'a:${num(leg, 0)}' dots one way, 'b:${num(v far b, 0)}' the other. How far is it 'c:straight across'? Mark it."
        2 -> "Now run it 'c:straight across', corner to corner."; else -> (if (close) "Your mark was close: it is 'c:${num(truth, 0)}'. " else if (mark >= round - 5) "Cutting the corner is shorter: just 'c:${num(truth, 0)}'. " else "It is 'c:${num(truth, 0)}' long. ") + "Going round costs '${num(round - truth, 0)}' more." }
    Hall(say, ICE, high = 76, pad = { when (step) { 0, 2 -> Pick("Run it for me", enabled = !going) { run() }; 1 -> Reach { Hold("−", "Mark shorter", mark > 0) { set(mark - 5) }; Hold("+", "Mark longer", mark < 600) { set((if (mark < 0) 0.0 else mark) + 5) }; Go("Mark it", mark > 0) { guess() } }; else -> Go("Go on", onClick = onDone) } }) {
        val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val awake = rememberAwake(); val time by rememberFrames(!still, awake); val set = rememberGeo(); val path = remember { Path() }
        val strip = ph - (74 + 20 * font) * d; val plot = remember(pw, ph, font) { Plot(Rect(26 * d, 24 * d, pw - 26 * d, strip - 34 * d), Span(P(0, 0), P(w, h))) }; val gaps = remember { dash(d) }; val glass = remember(plot) { plot.at(P(0, h)).let { Brush.linearGradient(GLASS, it, it + Offset(plot.px(w.toDouble()), plot.px(h.toDouble()))) } }; val x0 = 22 * d; val per = (pw - 44 * d) / 600f; val hold = remember { intArrayOf(0) }
        fun spot(s: Double, line: Boolean) = if (line) a + (b - a) * (s / truth) else if (s <= leg) a + (v - a) * (s / leg) else v + (b - v) * ((s - leg) / (round - leg))
        // The light follows the finger along the line, never jumps ahead, and never runs back.
        fun follow(p: Offset) { val z = plot.back(p); val line = step == 2; val now = if (line) straight else far; val end = if (line) truth else round.toDouble(); var best = now; var near = 1e9; var s = now; while (s <= minOf(end, now + 90)) { val g = spot(s, line) far z; if (g < near) { near = g; best = s }; s += 2 }; if (plot.px(near) < 60 * d && best > now) { if (line) straight = best else far = best; if ((best / 40).toInt() != (now / 40).toInt()) { sounds.note(260.0 + best * 0.7, 40, 0.08f); buzz() }; if (best > end - 8) home() } }
        Canvas(Modifier.fillMaxSize().wakes(awake).testTag("glass").semantics { contentDescription = "A glass screen $w dots wide and $h dots high. " + (if (step >= 1) "Round the corner is $round dots. " else "") + (if (mark >= 0) "Your mark is at ${num(mark, 0)}. " else "") + if (step == 3) "Straight across is ${num(truth, 0)}." else "" }.stroke(step, onDown = { p -> hold[0] = if (step == 1 && p.y > strip - 40 * d) 1 else if ((step == 0 || step == 2) && !going && (plot.at(spot(if (step == 2) straight else far, step == 2)) - p).getDistance() < 52 * d) 2 else 0; if (hold[0] == 1) set(((p.x - x0) / per).toDouble()); hold[0] > 0 },
            onMove = { p, _ -> if (hold[0] == 1) set(((p.x - x0) / per).toDouble()) else if (hold[0] == 2 && !going) follow(p) })) { val u = d
            val o = plot.at(P(0, h)); val sz = Size(plot.px(w.toDouble()), plot.px(h.toDouble())); drawRoundRect(Color(0xFF3C4A66).copy(alpha = 0.30f), o - Offset(13 * u, 7 * u), Size(sz.width + 26 * u, sz.height + 30 * u), CornerRadius(22 * u)); drawRoundRect(Color(0xFF26304A), o - Offset(13 * u, 13 * u), Size(sz.width + 26 * u, sz.height + 26 * u), CornerRadius(20 * u)); drawRect(glass, o, sz)
            drawLine(Color.White.copy(alpha = 0.05f), o + Offset(sz.width * 0.55f, 0f), o + Offset(sz.width * 0.30f, sz.height), 34 * u); var i = 40; while (i < w) { var j = 40; while (j < h) { drawCircle(Color(0xFF6F86C6).copy(alpha = 0.35f), 1.1f * u, plot.at(P(i, j))); j += 40 }; i += 40 }
            fun trail(from: P, to: P, c: Color) { val p = plot.at(from); val q2 = plot.at(to); drawLine(c.copy(alpha = 0.25f), p, q2, 20 * u, StrokeCap.Round); drawLine(c, p, q2, 7 * u, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.8f), p, q2, 2 * u, StrokeCap.Round) }
            if (step >= 2) { drawLine(Hue.cLight.copy(alpha = 0.55f), plot.at(a), plot.at(b), 2 * u, pathEffect = gaps) }; if (step == 0) { drawLine(Hue.aLight.copy(alpha = 0.5f), plot.at(a), plot.at(v), 2.5f * u, pathEffect = gaps); drawLine(Hue.bLight.copy(alpha = 0.5f), plot.at(v), plot.at(b), 2.5f * u, pathEffect = gaps) }
            if (walk || step == 3) { if (far > 0) trail(a, spot(minOf(far, leg), false), Hue.aLight); if (far > leg) trail(v, spot(far, false), Hue.bLight) }; if (straight > 0) trail(a, spot(straight, true), Hue.cLight)
            val goal = plot.at(b); drawCircle(Color.White, 9 * u, goal, style = Stroke(3 * u)); drawCircle(Color.White, 3.5f * u, goal); val on = plot.at(spot(if (step == 2) straight else if (step == 0) far else 0.0, step == 2)); if (step != 3) { drawCircle(Color.White.copy(alpha = 0.18f), (20 + if (still) 0f else 3 * kotlin.math.sin(time * 3)) * u, on); drawCircle(Color.White, 9 * u, on) }
            squareMark(plot.at(v), plot.at(a), plot.at(b), u, Color.White.copy(alpha = 0.8f), 16f)
            fun size(p: P, q2: P, t: String, c: Color) { val m = plot.at(mid(p, q2)); val inside = unit(plot.at(P(w / 2.0, h / 2.0)) - m); label(set, t, m + Offset(inside.x * 30 * u, inside.y * 22 * u), u, c, Color(0xCC0D1326), 16f) }; if (!walk || step >= 1) { size(a, v, num(leg, 0), Hue.aLight); size(v, b, num(v far b, 0), Hue.bLight) }
            // The strip: the same light, unrolled.
            fun bar(y: Float, from: Double, to: Double, c: Color, dark: Color) { drawLine(dark, Offset(x0 + from.toFloat() * per, y), Offset(x0 + to.toFloat() * per, y), 13 * u); drawLine(c, Offset(x0 + from.toFloat() * per, y), Offset(x0 + to.toFloat() * per, y), 9 * u) }
            drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(8 * u, strip - 22 * u), Size(size.width - 16 * u, 66 * u + 20 * font * u), CornerRadius(14 * u)); val y1 = strip; val y2 = strip + 20 * u
            for (k in 0..12) { val x = x0 + k * 50 * per; drawLine(Hue.ink.copy(alpha = if (k % 2 == 0) 0.5f else 0.25f), Offset(x, y2 + 11 * u), Offset(x, y2 + (if (k % 2 == 0) 19 else 16) * u), 1.6f * u); if (k % 2 == 0) geo(set, "${k * 50}", Offset(x.coerceIn(18 * u, size.width - 18 * u), y2 + (21 + 7 * font) * u), display(12.sp, Hue.ink)) }
            if (far > 0) { bar(y1, 0.0, minOf(far, leg), Hue.aRim, Hue.a); if (far > leg) bar(y1, leg, far, Hue.bRim, Hue.b) }; if (straight > 0) bar(y2, 0.0, straight, Hue.cRim, Hue.c)
            if (step >= 1) { val x = x0 + (if (mark < 0) 0f else mark.toFloat()) * per; drawLine(Color(0xFF9347DD), Offset(x, y1 - 26 * u), Offset(x, y2 + 10 * u), 3 * u); if (step == 1) handle(Offset(x.coerceAtLeast(20 * u), y1 - 28 * u), Offset(1f, 0f), u, hold[0] == 1); if (mark >= 0) label(set, num(mark, 0), Offset(x + 40 * u * (if (x > size.width - 80 * u) -1 else 1), y1 - 30 * u), u, Hue.deep, Color.White, 15f) } } } }

/** Square patches on both edges; what will the straight line's square hold? */
@Composable
private fun Patches(stage: Stage, size: Pair<Int, Int>, onDone: () -> Unit) { val one = 80; val a = size.first / one; val b = size.second / one; val c = sqrt((a * a + b * b).toDouble()); val q = remember { ThirdSquare(a * a, b * b, false, true) }; val tri = remember { listOf(P(0, 0), P(a, 0), P(0, b)) }; val sat = remember { stage.sit(tri) }; val ps = sat.ps; val sounds = LocalSounds.current; val scope = rememberCoroutineScope()
    val laid = remember { mutableStateListOf(0f, 0f, 0f) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val count = listOf(a * a, b * b, a * a + b * b); val lines = listOf(ps[0] to ps[1], ps[0] to ps[2], ps[1] to ps[2]); val both = laid[0] >= 1f && laid[1] >= 1f; val g = given
    fun lay(i: Int) { if (laid[i] > 0f || i == 2 && g == null) return; scope.launch { laid[i] = 0.001f; if (!stage.still) { val an = Animatable(0f); var k = 0; an.animateTo(1f, tween(70 * count[i], easing = LinearEasing)) { laid[i] = maxOf(0.001f, value); val n = (value * count[i]).toInt(); if (n > k) { k = n; sounds.note(330.0 + 12 * n, 40, 0.09f) } } }; laid[i] = 1f; sounds.pop(); if (i < 2 && laid[0] >= 1f && laid[1] >= 1f) stage.asked() } }
    LaunchedEffect(g) { if (g != null) lay(2) }
    val say = when { g != null && laid[2] >= 1f -> (if (g == q.answer) "Yes: 'c:25', a square of 5 by 5. " else "It takes 'c:25', a square of 5 by 5. ") + "And 5 × $one is the '400' you ran."; g != null -> "Laying them…"; both -> "'a:9' patches and 'b:16'. How many will the square on the 'c:straight' side take?"; else -> "A patch is $one dots wide. Tap both 'edges' to lay a square of patches." }
    Hall(say, ICE, high = 138, pad = { if (g != null) { Sum("'a:9' + 'b:16' = 'c:25'"); Go("Go on", laid[2] >= 1f, onDone) } else if (both) Keys(typed, { typed = it }, root = false) { val x = q.hear(it) ?: return@Keys; given = x; if (x == q.answer) sounds.good() else sounds.thud(); stage.answered(q, x, look = sat.look, stage = 2, turned = 0.0) } }) {
        val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val sq = remember { listOf(squareOn(ps[0], ps[1], ps[2]), squareOn(ps[0], ps[2], ps[1]), squareOn(ps[1], ps[2], ps[0])) }; val plot = remember(pw, ph) { Plot(Rect(22 * d, 12 * d, pw - 22 * d, ph - 12 * d), Span.of(sq.flatten())) }
        Canvas(Modifier.fillMaxSize().testTag("patches").semantics { contentDescription = "The corner of the glass, $a patches one way and $b the other, and the straight line across." }.stroke(both, onDown = { true }, onUp = { p, t -> if (t) { val z = plot.back(p); (0..1).minByOrNull { gapToPiece(z, lines[it].first, lines[it].second) }?.let { lay(it) } } })) { val u = d
            path.trace(plot, ps); drawPath(path, Color(0xFF172042)); for (i in 0..2) { path.trace(plot, sq[i]); if (laid[i] <= 0f) drawPath(path, Side.entries[i].ink.copy(alpha = 0.55f), style = Stroke(2 * u, pathEffect = dash(u))) else patches(plot, sq[i], if (i == 2) c else listOf(a, b)[i].toDouble(), laid[i], Side.entries[i], path, u) }
            for (i in 0..2) drawLine(Side.entries[i].rim, plot.at(lines[i].first), plot.at(lines[i].second), 7 * u, StrokeCap.Round); squareMark(plot.at(ps[0]), plot.at(ps[1]), plot.at(ps[2]), u, Color.White); for (i in 0..2) if (laid[i] >= 1f) label(set, "${count[i]}", plot.at(centroid(sq[i])), u, Side.entries[i].ink) else if (laid[i] <= 0f && i < 2) label(set, "tap", plot.at(centroid(sq[i])), u, Side.entries[i].ink, null, 16f) else if (i == 2 && both) label(set, "?", plot.at(centroid(sq[i])), u, Side.entries[i].ink, null, 26f) }
        for (i in 0..1) if (laid[i] <= 0f) QuietSpot(if (i == 0) "The edge of $a patches" else "The edge of $b patches", plot.at(centroid(sq[i]))) { lay(i) } } }
private fun DrawScope.patches(plot: Plot, sq: List<P>, n: Double, k: Float, side: Side, path: Path, u: Float) { val m = n.roundToInt(); val o = sq.map(plot::at); val done = (k * m * m + 0.001f).toInt(); for (i in 0 until done) { val x = i % m; val y = i / m; fun at(s: Int, t: Int) = mix(mix(o[0], o[1], s / m.toFloat()), mix(o[3], o[2], s / m.toFloat()), t / m.toFloat())
    path.trace(listOf(at(x, y), at(x + 1, y), at(x + 1, y + 1), at(x, y + 1))); drawPath(path, if ((x + y) % 2 == 0) side.light else androidx.compose.ui.graphics.lerp(side.light, Color.White, 0.4f)); drawPath(path, side.ink.copy(alpha = 0.7f), style = Stroke(1.2f * u)) } }
