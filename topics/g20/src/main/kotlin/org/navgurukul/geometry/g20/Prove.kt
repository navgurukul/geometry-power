package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// Something the practice never showed: a folded page, a swap of fields told in words, two forests known only by the walk round them.

private val DESK = Brush.verticalGradient(listOf(Color(0xFFDDE7F5), Color(0xFFC2D2EA))); private val HILL = Brush.verticalGradient(listOf(Color(0xFFE6F2DF), Color(0xFFC3DDB8)))

@Composable
internal fun Proving(stage: Stage) = if (stage.depth >= 3) Forests(stage) else if (stage.depth == 2 && remember { stage.rng.nextBoolean() }) Swap(stage) else Page(stage)

/** Folds a sheet once, and asks for its edge. */
@Composable
private fun Page(stage: Stage) { val (l, w) = remember { listOf(30 to 20, 40 to 30, 24 to 16, 28 to 20).random(stage.rng) }; val q = remember { Proof.sheet(l, w) }; val turn = remember { stage.sit(V.box(l, w)).turn }; var k by remember { mutableFloatStateOf(0f) }; var aim by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val down = k >= 1f; val run by rememberRun(given, stage.still, 1600); var look by remember { mutableStateOf<Look?>(null) }; val whole = 2 * (l + w)
    LaunchedEffect(down) { if (down) stage.asked() }
    val say = when { !down -> "A sheet, '$whole cm' all round. Fold it over, along the dashed line."; given == null -> "The 'inside' is halved. How long is the 'edge' now, all round?"; given == q.answer -> "Yes, '${q.answer} cm'. The two ends stayed, so the edge is more than half."; given == q.bugAnswers[Bug.GROW] -> "Half would be ${whole / 2}. But two sides of $w cm are still there: '${q.answer} cm'."; else -> "Walk round it: ${l / 2} + $w + ${l / 2} + $w. That is '${q.answer} cm'." }
    Ground(say, DESK, pad = { if (!down) Pick("Fold it") { aim = 1f } else if (given == null) Keys(typed, { typed = it }, "cm") { given = it; if (it == q.answer) sounds.good() else sounds.thud(); stage.answered(q, it, look = look, stage = 2, turned = 0.0) } else { Sum("${l / 2} + $w + ${l / 2} + $w = '${q.answer} cm'"); Go("Go on") { stage.done(Keep.proof("A $l by $w cm sheet, folded once: ${q.answer} cm round, not ${whole / 2}")) } } }) {
        val d = LocalDensity.current.density; val big = LocalDensity.current.fontScale.coerceAtLeast(1f); val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val v = remember(pw, ph) { V.fit(V.box(l, w), Rect(57 * big * d, 36 * d, pw - 57 * big * d, ph - 36 * d), turn).also { look = it.look(V.box(l / 2, w), pw) } }; val set = rememberGeo(); val path = remember { Path() }; rememberFrames(!down && !held && k != aim) { dt -> if (!held && k != aim) { k = if (stage.still) aim else if (k < aim) minOf(aim, k + dt * 1.6f) else maxOf(aim, k - dt * 2f); if (k == 1f) { buzz(); sounds.thud() } } }
        Canvas(Modifier.fillMaxSize().testTag("sheet").semantics { contentDescription = if (down) "The folded sheet: ${l / 2} cm by $w cm." else "A sheet, $l cm by $w cm, with a dashed line down its middle." }.fingerFor(down, onDown = { p -> held = !down && v.back(p).x > l * 0.5; true }, onMove = { p, _ -> if (held) { k = ((l - v.back(p).x) / l).toFloat().coerceIn(0f, 1f); if (k > 0.94f) { k = 1f; aim = 1f; held = false; buzz(); sounds.thud() } } }, onUp = { _, tapped -> if (held) { held = false; aim = if (tapped || k > 0.4f) 1f else 0f } })) { val u = d; val half = l / 2.0; val x = l - l * k.toDouble(); val t = k * 2
            drawContext.canvas.save(); drawContext.canvas.translate(3 * u, 8 * u); path.trace(V.box(maxOf(half, x), w.toDouble()).map { v.at(it) }); drawPath(path, Color.Black.copy(alpha = 0.13f)); drawContext.canvas.restore()
            path.trace(V.box(half, w.toDouble()).map { v.at(it) }); drawPath(path, Color.White); drawPath(path, Hue.edge, style = Stroke(3 * u, join = StrokeJoin.Round)); path.trace(listOf(P(half, 0.0), P(x, 0.0), P(x, w.toDouble()), P(half, w.toDouble())).map { v.at(it) }); drawPath(path, if (t < 1f) Color.White else Color(0xFFFFF3D2)); drawPath(path, Hue.edge, style = Stroke(3 * u, join = StrokeJoin.Round)); if (!down) drawLine(Hue.deep, v.at(half, 0.0), v.at(half, w.toDouble()), 2 * u, pathEffect = dash(u))
            if (given != null) trace(v, V.box(half, w.toDouble()), run, u, path, walker = false); val c = V.box(if (down) half else l.toDouble(), w.toDouble()); if (k == 0f || down) { if (!down || given != null) beside(set, v, c[0], c[1], if (down) "${l / 2} cm" else "$l cm", u); beside(set, v, c[1], c[2], "$w cm", u) } }
        if (!down) QuietSpot("The loose end of the sheet", v.at(l * 0.9, w / 2.0)) { aim = 1f } } }

/** Told in words alone. */
@Composable
private fun Swap(stage: Stage) { val (s, by) = remember { listOf(30 to 20, 20 to 10, 25 to 15, 40 to 30).random(stage.rng) }; val q = remember { Proof.swap(s, by) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val a = s + by; val b = s - by; val run by rememberRun(given, stage.still, 1200)
    val say = when (given) { null -> "Ravi swaps his field, $s m by $s m, for one $a m by $b m."; q.answer -> "Yes, he loses '${q.answer} m²'. Just as much fence, but less 'inside'."; "0" -> "Both fences are ${4 * s} m. But $s × $s is ${s * s}, and $a × $b is only '${a * b}'."; else -> "$s × $s is ${s * s}, and $a × $b is ${a * b}. He loses '${q.answer} m²'." }
    Ground(say, HILL, under = if (given == null) "Same 'fence'. How many m² less, if any?" else "", pad = { if (given == null) Keys(typed, { typed = it }, "m²") { given = it; if (it == q.answer) sounds.good() else sounds.thud(); stage.answered(q, it, stage = 3) } else { Sum("$s × $s = ${s * s}     $a × $b = ${a * b}"); Go("Go on") { stage.done(Keep.proof("$s × $s and $a × $b: both ${4 * s} m round, ${s * s} m² and ${a * b} m² inside")) } } }) {
        if (given == null) Slate("A slate to sketch the two fields on.") else { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val u0 = minOf((pw - 60 * d) / a, (ph - 90 * d) / (s + b)); val set = rememberGeo(); val path = remember { Path() }
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Two fields to size: $s by $s, and $a by $b." }) { val u = d; var y = (ph - u0 * (s + b) - 40 * u) / 2; for ((l, w) in listOf(s to s, a to b)) { val v = V(Offset((pw - l * u0) / 2, y + w * u0), u0); path.trace(V.box(l, w).map { v.at(it) }); drawPath(path, Hue.weed.copy(alpha = 0.35f + 0.65f * run)); drawPath(path, Hue.edge, style = Stroke(5 * u)); label(set, "${l * w} m²", v.at(l / 2.0, w / 2.0), u, Hue.inside); y += w * u0 + 40 * u } } } } }

/** Which is bigger, when all we know is the walk round it? And then: make the shorter walk hold more. */
@Composable
private fun Forests(stage: Stage) { var step by remember { mutableIntStateOf(0) }; var given by remember { mutableStateOf("") }; var sal by remember { mutableIntStateOf(19) }; var teak by remember { mutableIntStateOf(15) }; var moved by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; LaunchedEffect(step) { stage.asked() }; val a = sal * (20 - sal); val b = teak * (25 - teak); val big = a > b
    val say = when (step) { 0 -> "You walk 'round' two forests, at one pace. Which one is 'bigger'?"; 1 -> if (given == Proof.forests.answer) "Right: the walk tells the 'edge'. It does not tell how much is inside." else "$given has the ${if (given == "Teak") "longer" else "shorter"} 'walk'. That does not tell how much is 'inside'."
        2 -> "Sal is 40 km round, Teak 50. Pull the ends until 'Sal' holds more."; else -> if (big) "So it can be: Sal holds '$a km²', and Teak only $b." else "Here Sal holds '$a km²', and Teak $b. Make Sal fat and Teak thin." }
    Ground(say, HILL, high = 125, pad = { when (step) { 0 -> Reach { for ((id, t) in listOf("Sal" to "Sal Forest", "Teak" to "Teak Forest", "cannot tell" to "We cannot tell")) Pick(t) { given = id; if (id == Proof.forests.answer) sounds.good() else sounds.thud(); stage.answered(Proof.forests, id, guess = 1 / 3.0, stage = 3); step = 1 } }; 1 -> Go("Draw it") { step = 2 }
        2 -> { Reach { Pick("Sal thinner") { if (sal < 19) sal++; moved = true }; Pick("Sal fatter") { if (sal > 10) sal--; moved = true }; Pick("Teak thinner") { if (teak < 24) teak++; moved = true }; Pick("Teak fatter") { if (teak > 13) teak--; moved = true } }; Go("Done", moved) { step = 3; if (big) sounds.good() else sounds.thud(); if (!told) stage.answered(Proof.drawn, if (big) Proof.drawn.answer else if (a == b) "the same" else "Teak holds more", stage = 3); told = true } }
        else -> Reach { if (!big) Pick("Pull again") { step = 2 }; Go("Go on") { stage.done(Keep.proof(if (big) "40 km round holds $a km², and 50 km round holds $b km²" else "40 km and 50 km round: we cannot tell which forest is bigger")) } } } }) {
        val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val trees = remember { Random(9).let { r -> List(240) { r.nextFloat() to r.nextFloat() } } }
        val lanes = remember(pw, ph) { List(2) { i -> pathOf((0..24).map { n -> Offset(lane(i, n / 24f) * pw, ph * n / 24f) }, false) } }
        if (step < 2) Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Two foot paths go off into the trees. No map shows the forests." }) { val u = d; for (p in lanes) { drawPath(p, Color(0xFFC9A877), style = Stroke(20 * u, cap = StrokeCap.Round)); drawPath(p, Color(0xFFE9D3A6), style = Stroke(14 * u, cap = StrokeCap.Round)) }; for ((i, t) in trees.withIndex()) if (i < 90) { val y = t.second * ph; if ((0..1).all { abs(t.first - lane(it, t.second)) * pw > 24 * u }) tree(Offset(t.first * pw, y), (11 + 7 * t.second) * u, i % 2 == 0) }; for (i in 0..1) { val x = pw * lane(i, 0.40f + 0.16f * i); label(set, listOf("Sal: 4 hours round", "Teak: 5 hours round")[i], Offset(x, ph * (0.40f + 0.16f * i)), u, Hue.edge, size = 15f) } }
        else { val u0 = minOf((pw - 40 * d) / 24, (ph - 64 * d) / 22); val tops = listOf(22 * d + (10 * u0 - (20 - sal) * u0) / 2, 22 * d + 10 * u0 + 32 * d + (12 * u0 - (25 - teak) * u0) / 2); val sizes = listOf(sal to 20 - sal, teak to 25 - teak); val hold = remember { intArrayOf(-1) }; fun end(i: Int) = Offset(20 * d + sizes[i].first * u0, tops[i] + sizes[i].second * u0 / 2)
            Canvas(Modifier.fillMaxSize().testTag("forests").semantics { contentDescription = "Sal Forest, $sal km by ${20 - sal} km. Teak Forest, $teak km by ${25 - teak} km." }.fingerFor(step, onDown = { p -> hold[0] = if (step == 2) (0..1).firstOrNull { (end(it) - p).getDistance() < 60 * d } ?: -1 else -1; true }, onMove = { p, _ -> val n = ((p.x - 20 * d) / u0).roundToInt(); if (hold[0] == 0) { val m = n.coerceIn(10, 19); if (m != sal) { sal = m; moved = true; sounds.pop() } } else if (hold[0] == 1) { val m = n.coerceIn(13, 24); if (m != teak) { teak = m; moved = true; sounds.pop() } } }, onUp = { _, _ -> hold[0] = -1 })) { val u = d
                for (i in 0..1) { val (l, w) = sizes[i]; val v = V(Offset(20 * u, tops[i] + w * u0), u0); path.trace(V.box(l, w).map { v.at(it) }); drawPath(path, if (i == 0) Color(0xFFA9CF8B) else Color(0xFFCBD98A)); clipPath(path) { for ((j, t) in trees.withIndex()) if (j < l * w * 1.4) tree(v.at(t.first * l.toDouble(), t.second * w.toDouble()), 6.5f * u, i == 0) }; drawPath(path, Hue.edge, style = Stroke(4 * u, join = StrokeJoin.Round)); label(set, "${listOf("Sal", "Teak")[i]}  $l × $w" + if (step == 3) " = ${l * w} km²" else "", Offset(20 * u + l * u0 / 2, tops[i] - 11 * u), u, Hue.ink, Color.Transparent, 15f)
                    if (step == 2) { val e = end(i); grip(e, Offset(1f, 0f), u, Hue.edge) } } } } } }
/** Where the foot path [i] goes, [t] of the way down: as a part of the width. */
private fun lane(i: Int, t: Float) = 0.27f + 0.46f * i + 0.035f * kotlin.math.sin(5f * t + 2f * i)
private fun DrawScope.tree(c: Offset, s: Float, sal: Boolean) { drawLine(Color(0xFF6B4A2A), c, c + Offset(0f, s * 0.9f), s * 0.2f, StrokeCap.Round); if (sal) { drawCircle(Color(0xFF3F7D3A), s * 0.62f, c); drawCircle(Color(0xFF62A04F), s * 0.36f, c + Offset(-s * 0.14f, -s * 0.16f)) } else { drawOval(Color(0xFF7A8F2B), c - Offset(s * 0.42f, s * 0.8f), Size(s * 0.84f, s * 1.3f)); drawOval(Color(0xFF9DB246), c - Offset(s * 0.26f, s * 0.66f), Size(s * 0.4f, s * 0.7f)) } }
