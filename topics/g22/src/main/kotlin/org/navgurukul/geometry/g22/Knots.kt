package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// "A corner from a rope". A yellow rope tied in a ring, with a knot after every equal gap, on a cool cement floor. Three pegs go in at knots, and the rope is pulled tight.

internal val CEMENT = Brush.verticalGradient(listOf(Color(0xFF54727C), Color(0xFF45626D), Color(0xFF344D59)))
private val ROPE = Color(0xFFFFD84A); private val ROPE2 = Color(0xFFB98A12); private val PEG = Color(0xFFFF6B4A)

/** The three sides from peg to peg, for pegs on the knots [pegs], in order round a rope of [n] gaps. */
internal fun sides(n: Int, pegs: List<Int>): Triple<Int, Int, Int> { val (a, b, c) = pegs.sorted(); return Triple(b - a, c - b, n - c + a) }
/** Points along an arc from [a] to [b] that is [long] long, on the right-hand side going from a to b. A straight line when it is no longer than the way. */
internal fun strand(a: P, b: P, long: Double, parts: Int): List<P> { val c = a far b; if (long <= c * 1.0005) return (0..parts).map { a + (b - a) * (it / parts.toDouble()) }
    // An arc over the half angle t is t / sin t times as long as its chord.
    var lo = 1e-4; var hi = PI - 0.02; repeat(40) { val t = (lo + hi) / 2; if (t / sin(t) < long / max(c, 1e-6)) lo = t else hi = t }; val t = lo; val r = c / (2 * sin(t)); val u = (b - a).unit; val n = -u.left; val o = (a + b) / 2.0 - n * (r * cos(t))
    return (0..parts).map { val x = -t + 2 * t * it / parts; o + n * (r * cos(x)) + u * (r * sin(x)) } }

@Composable
internal fun KnotWay(stage: Stage) { var mine by remember { mutableStateOf(listOf(3, 4, 5)) }; var at by remember { mutableIntStateOf(0) }; val n = remember { listOf(24, 30, 36, 40).random(stage.rng) }
    key(at) { if (stage.depth <= 2) when (at) { 0 -> Tie(stage, 12, listOf(0, 3, 6), all = true, "A rope ring with 12 equal gaps. Pull it 'tight' round the pegs.") { at = 1 }; 1 -> Three(stage) { at = 2 }; else -> { val q = remember { Make.kind(stage.rng) }; AskView(stage, q) { stage.done(Keep.rope()) } } }
        else when (at) { 0 -> Tie(stage, 12, listOf(0, 4, 8), all = false, "12 equal gaps. Where must the pegs go to make a 'square' corner?") { at = 1 }; 1 -> Tie(stage, n, listOf(0, n / 3, 2 * n / 3), all = false, "This rope has $n gaps. Can it lay out a 'square' corner too?") { mine = it; at = 2 }; else -> { val q = remember { generateSequence { Make.kind(stage.rng) }.first { it.answer != Corner.SQUARE } }; AskView(stage, q) { stage.done(Keep.ropes(mine)) } } } } }

/** One rope. With [all], every way that stands open is wanted; without, one with a square corner. */
@Composable
private fun Tie(stage: Stage, n: Int, start: List<Int>, all: Boolean, intro: String, onDone: (List<Int>) -> Unit) { var pegs by remember { mutableStateOf(start) }; var step by remember { mutableIntStateOf(0) } // 0 loose, 1 tightening, 2 tight, 3 tight with the block
    var tight by remember { mutableFloatStateOf(0f) }; var found by remember { mutableStateOf(emptyList<List<Int>>()) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val still = stage.still; val (p, q, r) = sides(n, pegs); val s = listOf(p, q, r).sorted(); val open = Rope.closes(p, q, r); val square = Rope.square(p, q, r); val want = remember { if (all) Rope.shares(n).filter { Rope.closes(it.first, it.second, it.third) }.map { it.toList().sorted() } else emptyList() }; val done = if (all) found.size == want.size else step == 3 && square; var tries by remember { mutableIntStateOf(0) }
    val turn = remember { val k = stage.pose().tilt; (12 + 40 * k) * (if (stage.rng.nextBoolean()) 1 else -1) }
    fun pull() { if (step != 0) return; step = 1; tries++; scope.launch { if (!still) Animatable(0f).animateTo(1f, tween(900)) { tight = value }; tight = 1f; step = 2; if (open) { sounds.good(); if (s !in found) found = found + listOf(s) } else sounds.thud(); buzz() } }
    fun loosen() { if (step < 2) return; step = 1; scope.launch { if (!still) Animatable(1f).animateTo(0f, tween(500)) { tight = value }; tight = 0f; step = 0 } }
    fun move(i: Int, to: Int) { if (step == 1 || to in pegs) return; if (step >= 2) { step = 0; tight = 0f }; val order = pegs.toMutableList().also { it[i] = to }; pegs = order; sounds.note(240.0 + 12 * to, 40, 0.1f); buzz() }
    fun test() { if (step == 2) { step = 3; if (square) { sounds.strikes(18.0, 420.0, 520.0); buzz() } else sounds.thud() } }
    val left = s[0] * s[0] + s[1] * s[1]; val right = s[2] * s[2]
    val say = when { done && all -> "Only these 'three' stand open. In all the others, two sides are too short."; done -> "Click: '${s[0]}', '${s[1]}', '${s[2]}' is square, for ${s[0] * s[0]} + ${s[1] * s[1]} = $right."; step == 1 -> if (tight < 0.5f) "Pulling…" else ""; step == 0 && tries == 0 && pegs == start -> intro; step == 0 -> if (all) "Move the pegs, and pull tight. Which sides leave 'room' inside?" else "Two small squares must match the big one. Move the pegs."
        !open -> "It lies 'flat': ${s[0]} and ${s[1]} ${if (s[0] + s[1] < s[2]) "cannot span" else "only just reach along"} ${s[2]}. No room inside."; step == 3 -> if (left > right) "The block is stopped: ${s[0] * s[0]} + ${s[1] * s[1]} is 'more' than $right." else "The block has room to spare: ${s[0] * s[0]} + ${s[1] * s[1]} is 'less' than $right."; all -> "It stands open: '${s[0]}', '${s[1]}', '${s[2]}'. Which other sides do?"; else -> "It closes. Now try the block in its 'widest' corner." }
    // While the pegs are moved the squares are for the learner to work out. They stand there once the rope is tight, and as help after three tries.
    Hall(say.ifEmpty { "Pulling…" }, CEMENT, light = true, high = 138, pad = { if (!all) Sum(if (step < 2 && tries < 3) "Sides: ${s[0]}, ${s[1]}, ${s[2]}" else "'a:${s[0]}²' + 'b:${s[1]}²' = $left,   'c:${s[2]}²' = $right", light = true, size = 17) else Sum(if (found.isEmpty()) "Sides: ${p}, ${q}, ${r}" else "Open, ${found.size} of ${want.size}: " + found.joinToString("   ") { it.joinToString("-") }, light = true, size = 17)
        if (done) Go("Go on") { onDone(s) } else Reach { if (step == 0 || step == 1) Go("Pull tight", step == 0) { pull() } else { Pick("Loosen it") { loosen() }; if (!all && open && step == 2) Go("Try the block") { test() } } } }) {
        Loop(n, pegs, tight, turn, step == 3, step, on = step != 1 && !done, onMove = ::move) } }

/** The rope with its knots, somewhere between a loose ring and tight round the pegs. */
@Composable
private fun BoxWithConstraintsScope.Loop(n: Int, pegs: List<Int>, tight: Float, turn: Double, block: Boolean, step: Any?, on: Boolean, onMove: (Int, Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; var chosen by remember { mutableIntStateOf(-1) }; val hand = remember { intArrayOf(-1, 0) }
    val order = pegs.sorted(); val (p, q, r) = sides(n, pegs); val c = Offset(w / 2, h / 2); val ring = min(w, h) / 2 - 40 * d; fun loose(i: Double): Offset { val a = (90 + 360 * i / n) * PI / 180; return c + Offset(cos(a).toFloat(), -sin(a).toFloat()) * ring }
    val ends = remember(pegs) { val e = Rope.stand(p, q, r); val m = centroid(e); e.map { org.navgurukul.geometry.core.geo.spin(it, m, turn) } }
    // Where every knot lies when the rope is tight; a side that is too long hangs in a bow.
    val all = remember(pegs, w, h) { val pts = arrayOfNulls<P>(n); val long = listOf(p, q, r); for (k in 0..2) { val st = strand(ends[k], ends[(k + 1) % 3], long[k].toDouble(), long[k]); for (j in 0 until long[k]) pts[(order[k] + j) % n] = st[j] }; pts.map { it!! } }
    val plot = remember(all, w, h) { Plot.fit(Span.of(all), androidx.compose.ui.geometry.Size(w, h), 46 * d, 2.4f * ring / (n / 3f)) }; val k = ease(tight); val at = List(n) { mix(loose(it.toDouble()), plot.at(all[it]), k) }
    fun near(o: Offset) = (0 until n).minBy { (at[it] - o).getDistance() }
    Canvas(Modifier.fillMaxSize().testTag("rope").semantics { contentDescription = (if (tight >= 1f) "The rope is tight. " else "A ring of rope. ") + "From peg to peg: $p, $q and $r gaps." }.stroke(step, onDown = { o -> hand[0] = if (!on) -1 else pegs.indices.minBy { (at[pegs[it]] - o).getDistance() }.let { if ((at[pegs[it]] - o).getDistance() < 46 * d) it else -1 }; on },
        onMove = { o, _ -> if (hand[0] >= 0 && tight <= 0f) { val i = near(o); if (i !in pegs && (at[i] - o).getDistance() < 60 * d) onMove(hand[0], i) } }, onUp = { o, tapped -> if (tapped && on) { if (hand[0] >= 0 && near(o) in pegs) chosen = if (chosen == hand[0]) -1 else hand[0] else { val i = near(o); if ((at[i] - o).getDistance() < 40 * d) { val j = if (chosen >= 0) chosen else pegs.indices.minBy { (at[pegs[it]] - at[i]).getDistance() }; onMove(j, i); chosen = -1 } } }; hand[0] = -1 })) { val u = d; floor(u)
        path.trace(at); drawContext.canvas.save(); drawContext.canvas.translate(1.5f * u, 4 * u); drawPath(path, Color.Black.copy(alpha = 0.25f), style = Stroke(7 * u, join = StrokeJoin.Round)); drawContext.canvas.restore(); if (tight > 0.99f && Rope.closes(p, q, r)) drawPath(path, Color.White.copy(alpha = 0.10f))
        drawPath(path, ROPE2, style = Stroke(7.5f * u, join = StrokeJoin.Round)); drawPath(path, ROPE, style = Stroke(4.6f * u, join = StrokeJoin.Round)); val kr = (if (n > 20) 5f else 6.5f) * u; for (o in at) { drawCircle(ROPE2, kr + 1.4f * u, o); drawCircle(ROPE, kr, o); drawLine(ROPE2, o - Offset(kr * 0.5f, kr * 0.5f), o + Offset(kr * 0.5f, kr * 0.5f), 1.4f * u, StrokeCap.Round) }
        if (block && Rope.closes(p, q, r)) { val e = order.map { all[it] }; val i = (0..2).maxBy { org.navgurukul.geometry.core.geo.angle(e[(it + 1) % 3], e[it], e[(it + 2) % 3]) }; val b = Block.into(e[(i + 1) % 3], e[i], e[(i + 2) % 3], 44 * u / plot.scale.toDouble()); block(b.corners.map(plot::at), path, u, b.fits) }
        for ((i, g) in pegs.withIndex()) { val o = at[g]; if (on) drawCircle(PEG.copy(alpha = if (chosen == i) 0.5f else 0.22f), 20 * u, o); drawCircle(Color.Black.copy(alpha = 0.3f), 11 * u, o + Offset(1.5f * u, 4 * u)); drawCircle(Color(0xFF9E2F18), 11 * u, o); drawCircle(PEG, 9 * u, o); drawCircle(Color.White.copy(alpha = 0.7f), 3 * u, o - Offset(3 * u, 3 * u)) }
        val m = at.reduce(Offset::plus) / n.toFloat(); for ((i, l) in listOf(p, q, r).withIndex()) { val a = order[i]; val h0 = a + l / 2.0; val i0 = h0.toInt(); val o = mix(at[i0 % n], at[(i0 + 1) % n], (h0 - i0).toFloat()); val e = unit(at[(i0 + 1) % n] - at[i0 % n]); var nn = Offset(-e.y, e.x); if (nn.x * (o - m).x + nn.y * (o - m).y < 0) nn = -nn; label(set, "$l", o + nn * (27.0 * u), u, Hue.ink, Color(0xFFFFF1BF)) } }
    if (on) { for (i in 0 until n) if (i !in pegs) QuietSpot("Knot ${i + 1}", at[i]) { val j = if (chosen >= 0) chosen else pegs.indices.minBy { (at[pegs[it]] - at[i]).getDistance() }; onMove(j, i); chosen = -1 }; for ((i, g) in pegs.withIndex()) QuietSpot("Peg ${i + 1}, on knot ${g + 1}", at[g]) { chosen = i } } }
private fun DrawScope.floor(u: Float) { val r = kotlin.random.Random(4); for (i in 0..60) drawCircle(Color.White.copy(alpha = 0.04f + 0.04f * r.nextFloat()), (1 + 2 * r.nextFloat()) * u, Offset(r.nextFloat() * size.width, r.nextFloat() * size.height)); drawLine(Color.Black.copy(alpha = 0.12f), Offset(0f, size.height * 0.2f), Offset(size.width, size.height * 0.14f), 2 * u); drawLine(Color.Black.copy(alpha = 0.12f), Offset(size.width * 0.8f, 0f), Offset(size.width * 0.72f, size.height), 2 * u) }

/** The three that stand open. Which has a square corner? The numbers say it, then the block. */
@Composable
private fun Three(stage: Stage, onDone: () -> Unit) { val ropes = remember { Rope.shares(12).filter { Rope.closes(it.first, it.second, it.third) }.shuffled(stage.rng) }; var tap by remember { mutableIntStateOf(-1) }; var seen by remember { mutableStateOf(emptySet<Int>()) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val tilt = remember { stage.pose().tilt }; val right = tap >= 0 && ropes[tap].let { Rope.square(it.first, it.second, it.third) }
    LaunchedEffect(Unit) { stage.asked() }
    fun sum(i: Int) = ropes[i].let { (a, b, c) -> "'a:${a * a}' + 'b:${b * b}' ${if (a * a + b * b == c * c) "=" else if (a * a + b * b > c * c) ">" else "<"} 'c:${c * c}'" }
    val first = remember { mutableStateOf(true) }
    fun pick(i: Int) { if (right) return; tap = i; seen = seen + i; val t = ropes[i]; val ok = Rope.square(t.first, t.second, t.third); if (ok) { sounds.strikes(18.0, 420.0, 520.0); buzz() } else sounds.thud(); if (first.value) { first.value = false; val q = CornerKind(3.0, 4.0, 5.0); val e = Rope.stand(t.first, t.second, t.third); stage.answered(q, if (ok) Corner.SQUARE else Corner.NARROW, guess = 1 / 3.0, stage = 3, turned = 0.0, look = Look.of(e)) } }
    val say = if (tap < 0) "Which rope lays out a 'square' corner? Work it out, then tap it." else if (right) "Click! '9 + 16 = 25': the squares match, so the corner is 'square'." else ropes[tap].let { (a, b, c) -> "The block does not fit: the widest corner of $a, $b, $c is 'narrower'." }
    Hall(say, CEMENT, light = true, high = 138, pad = { if (tap >= 0) Sum(sum(tap), light = true); if (right) Go("Go on", onClick = onDone) }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }
        val boxes = remember(w, h) { val half = h / 2; listOf(Rect(0f, 0f, w / 2, half), Rect(w / 2, 0f, w, half), Rect(w * 0.2f, half, w * 0.8f, h)) }; val figs = remember { ropes.mapIndexed { i, (a, b, c) -> val e = Rope.stand(c, a, b); val m = centroid(e); val at = List(60) { stage.rng.nextDouble(0.0, 360.0) }.map { t -> e.map { p -> org.navgurukul.geometry.core.geo.spin(p, m, t) } }; fun tight(ps: List<P>) = Span.of(ps).let { maxOf(it.w / 126, it.h / 150) }
            // Any way round that fills its place well; the more this eye can take, the less level.
            val best = at.minOf(::tight); at.filter { tight(it) < best * (1.06 + 0.10 * tilt) }.random(stage.rng) } }
        val scale = remember(w, h) { boxes.indices.minOf { i -> val s = Span.of(figs[i]); min((boxes[i].width - 52 * d) / s.w, (boxes[i].height - 50 * d) / s.h) }.toFloat() }; fun plot(i: Int): Plot { val m = Span.of(figs[i]).mid; val hw = P(boxes[i].width / scale / 2.0, boxes[i].height / scale / 2.0); return Plot(boxes[i], Span(m - hw, m + hw)) }
        Canvas(Modifier.fillMaxSize().testTag("three").semantics { contentDescription = "Three ropes pulled tight: " + ropes.joinToString("; ") { (a, b, c) -> "$a, $b, $c" } }.stroke(right, onDown = { true }, onUp = { o, t -> if (t) boxes.indexOfFirst { it.contains(o) }.let { if (it >= 0) pick(it) } })) { val u = d; floor(u)
            for (i in 0..2) { val pl = plot(i); val e = figs[i]; val (a, b, c) = ropes[i]; val long = listOf(c, a, b); path.trace(pl, e); drawPath(path, Color.White.copy(alpha = if (tap == i) 0.22f else 0.08f)); if (i in seen) { val j = (0..2).maxBy { org.navgurukul.geometry.core.geo.angle(e[(it + 1) % 3], e[it], e[(it + 2) % 3]) }; val bl = Block.into(e[(j + 1) % 3], e[j], e[(j + 2) % 3], 30 * u / scale.toDouble()); block(bl.corners.map(pl::at), path, u, bl.fits); path.trace(pl, e) }
                drawPath(path, ROPE2, style = Stroke(6 * u, join = StrokeJoin.Round)); drawPath(path, ROPE, style = Stroke(3.6f * u, join = StrokeJoin.Round)); for (s in 0..2) { for (j in 0 until long[s]) { val o = pl.at(mix(e[s], e[(s + 1) % 3], j / long[s].toDouble())); drawCircle(ROPE2, 5 * u, o); drawCircle(ROPE, 3.8f * u, o) }; beside(set, pl, e[s], e[(s + 1) % 3], centroid(e), "${long[s]}", u, Hue.ink, Color(0xFFFFF1BF), 15f) }; for (o in e) { drawCircle(Color(0xFF9E2F18), 8 * u, pl.at(o)); drawCircle(PEG, 6.4f * u, pl.at(o)) } } }
        if (!right) for (i in 0..2) QuietSpot(ropes[i].let { (a, b, c) -> "The rope $a, $b, $c" }, boxes[i].center) { pick(i) } } }
