package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private enum class Bed { DRAW, BET, GROW, GROWN, WORDS }

/** A garden bed of any shape: its thread, its squares of ground, a sprout in every square, at any size. Its middle is (0, 0) and one square is 1 wide. */
internal class Garden(ps: List<P>) { val ps: List<P>; val reach: Double; val tall: Double; val broad: Double; val wild = Plot35(ps, 1.0).wild
    /** The square whose nine we watch, and the bit of thread. */
    val square: P; val bit: List<P>
    init { val c = centroid(ps); val s = sqrt(12.0 / area(ps)); this.ps = ps.map { (it - c) * s }; val q = this.ps; reach = q.maxOf { it.x }; tall = q.maxOf { abs(it.y) }; broad = q.maxOf { abs(it.x) }
        square = (-6..6).flatMap { i -> (-6..6).map { j -> P(i.toDouble(), j.toDouble()) } }.filter { a -> listOf(P(0, 0), P(1, 0), P(1, 1), P(0, 1)).all { holds(q, a + it) } }.minByOrNull { (it + P(0.5, 0.5)).len } ?: P(-0.5, -0.5)
        val out = ArrayList<P>(); var left = perimeter(q) / 9; var i = q.indices.maxBy { q[it].y - 0.4 * q[it].x }; out += q[i]; while (left > 0) { val a = q[i]; val b = q[(i + 1) % q.size]; val l = a far b; if (l >= left) { out += a + (b - a) * (left / l); left = 0.0 } else { out += b; left -= l; i = (i + 1) % q.size } }; bit = out }
    private var at = -1.0; private var cached = FloatArray(0)
    /** Where the sprouts stand when it is [k] times as big: one in each small square. */
    fun sprouts(k: Double): FloatArray { val key = Math.round(k * 12) / 12.0; if (key == at) return cached; at = key; val big = ps.map { it * key }; val m = floor(broad * key).toInt() + 1; val n = floor(tall * key).toInt() + 1; val out = ArrayList<Float>(); val s = square * key; val ox = s.x - floor(s.x); val oy = s.y - floor(s.y)
        for (i in -m - 1..m) for (j in -n - 1..n) { val p = P(i + ox + 0.5, j + oy + 0.5); if (holds(big, p)) { out += (p.x / key).toFloat(); out += (p.y / key).toFloat() } }; cached = out.toFloatArray(); return cached }
    companion object { /** Beds for those who would rather not draw: a leaf, a cloud, then wilder ones. */
        fun ready(n: Int): List<P> = when (n % 4) { 0 -> Flat.LEAF; 1 -> List(120) { val a = 2 * PI * it / 120; val r = 1 + 0.38 * cos(5 * a + 0.6) + 0.12 * sin(3 * a); P(r * cos(a), 0.9 * r * sin(a)) }; 2 -> Flat.HEART; else -> List(150) { val a = 2 * PI * it / 150; val r = 1 + 0.30 * cos(7 * a) + 0.22 * sin(2 * a + 0.5); P(r * cos(a), r * sin(a)) } } } }

private val THREAD = Color(0xFFFFF4EC); private val BIT = Color(0xFFFF8A5C); private val GROUND = Color(0xFF6B4252); private val SQUARE = Color(0xFF93566B); private val LEAFY = Color(0xFFB9EE6B)
private class Digger(private val dp: Float) { private val path = Path(); private val bitten = Path(); private val stems = Path()
    fun DrawScope.soil() { for (i in 0..34) { val x = size.width * ((i * 53 % 97) / 97f); val y = size.height * ((i * 31 % 89) / 89f); drawCircle(Color(if (i % 3 == 0) 0x14FFFFFF else 0x22000000), (1.6f + i % 4) * dp, Offset(x, y)) }; for (i in 0..5) { val y = size.height * (0.08f + 0.18f * i); path.rewind(); path.moveTo(0f, y); path.quadraticTo(size.width * 0.5f, y + 16 * dp, size.width, y - 6 * dp); drawPath(path, Color(0x14000000), style = Stroke(9 * dp)) } }
    /** Before the first line: a ball of thread, pegs, and the ghost of a bed someone else drew. */
    fun DrawScope.tools() { val w = size.width; val h = size.height; path.rewind(); val c = Offset(w * 0.52f, h * 0.44f); val r = min(w, h) * 0.32f; for (i in 0..60) { val a = i * 0.1 + 0.35; val q = r * (1 + 0.16 * cos(3 * a) + 0.08 * sin(2 * a)); val x = c.x + (q * cos(a)).toFloat(); val y = c.y - (q * 0.86 * sin(a)).toFloat(); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }; drawPath(path, Color(0x38FFF4EC), style = Stroke(3 * dp, cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2 * dp, 11 * dp))))
        val a0 = 0.35; val q0 = r * (1 + 0.16 * cos(3 * a0) + 0.08 * sin(2 * a0)); val o = Offset(c.x + (q0 * cos(a0)).toFloat(), c.y - (q0 * 0.86 * sin(a0)).toFloat()); drawLine(Color(0xFFBE8350), o + Offset(0f, -13 * dp), o + Offset(0f, 13 * dp), 7 * dp, StrokeCap.Round); drawLine(Color(0xFFE0B07C), o + Offset(-1.5f * dp, -13 * dp), o + Offset(-1.5f * dp, 8 * dp), 2 * dp, StrokeCap.Round)
        val b = Offset(w * 0.16f, h - 44 * dp); drawOval(Color(0x33000000), Offset(b.x - 28 * dp, b.y + 14 * dp), Size(60 * dp, 14 * dp)); drawCircle(Color(0xFFE9DACE), 24 * dp, b); for (i in -2..2) { path.rewind(); path.moveTo(b.x - 22 * dp, b.y + i * 7 * dp); path.quadraticTo(b.x, b.y + i * 7 * dp - 12 * dp, b.x + 22 * dp, b.y + i * 7 * dp + 3 * dp); drawPath(path, Color(0xFFB79C92), style = Stroke(1.8f * dp)) }; path.rewind(); path.moveTo(b.x + 20 * dp, b.y + 12 * dp); path.cubicTo(b.x + 60 * dp, b.y + 34 * dp, b.x + 70 * dp, b.y - 10 * dp, b.x + 104 * dp, b.y + 8 * dp); drawPath(path, Color(0xFFE9DACE), style = Stroke(3 * dp, cap = StrokeCap.Round)) }
    /** The bed [k] times as big with [u] pixels to a small square. */
    fun DrawScope.bed(g: Garden, mid: Offset, u: Float, k: Double, watch: Boolean) { fun x(v: Double) = mid.x + (v * k * u).toFloat()
        fun y(v: Double) = mid.y - (v * k * u).toFloat()
        path.rewind(); g.ps.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p.x), y(p.y)) else path.lineTo(x(p.x), y(p.y)) }; path.close(); drawPath(path, GROUND)
        if (watch) { val s = g.square; val w = (k * u).toFloat(); val o = Offset(x(s.x), y(s.y + 1)); drawRect(SQUARE, o, Size(w, w)); val n = kotlin.math.ceil(k - 0.01).toInt(); for (i in 0..n) { val d = min(i.toFloat() * u, w); drawLine(Color(0xFFFFD9E2), o + Offset(d, 0f), o + Offset(d, w), 1.4f * dp); drawLine(Color(0xFFFFD9E2), o + Offset(0f, w - d), o + Offset(w, w - d), 1.4f * dp) } }
        val sp = g.sprouts(k); val h = min(u * 0.34f, 8 * dp); stems.rewind(); for (i in sp.indices step 2) { val a = x(sp[i].toDouble()); val b = y(sp[i + 1].toDouble()) + h * 0.6f; stems.moveTo(a, b); stems.lineTo(a, b - h * 0.8f); stems.moveTo(a - h * 0.6f, b - h * 1.35f); stems.quadraticTo(a - h * 0.35f, b - h * 0.75f, a, b - h * 0.75f); stems.quadraticTo(a + h * 0.35f, b - h * 0.75f, a + h * 0.6f, b - h * 1.35f) }; drawPath(stems, LEAFY, style = Stroke(1.9f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, THREAD, style = Stroke(4 * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (watch) { bitten.rewind(); g.bit.forEachIndexed { i, p -> if (i == 0) bitten.moveTo(x(p.x), y(p.y)) else bitten.lineTo(x(p.x), y(p.y)) }; drawPath(bitten, BIT, style = Stroke(6.5f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round)); val n = kotlin.math.ceil(k - 0.01).toInt(); var len = 0.0; val total = perimeter(g.bit) - (g.bit.last() far g.bit.first()); for (i in 0..n) { val t = min(1.0, i / k) * total; len = 0.0; for (j in 1 until g.bit.size) { val a = g.bit[j - 1]; val b = g.bit[j]; val l = a far b; if (len + l >= t - 1e-9) { val p = a + (b - a) * ((t - len) / l.coerceAtLeast(1e-9)); drawCircle(Color(0xFF2C1A24), 5 * dp, Offset(x(p.x), y(p.y))); drawCircle(BIT, 3.2f * dp, Offset(x(p.x), y(p.y))); break }; len += l } } } } }

/** Draw any bed at all, say what it will take when it is k times as big, and pull it open. */
@Composable internal fun ShapeWay(stage: Stage) { val light = Light.SOIL; val dp = dp(1); val density = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dig = remember(dp) { Digger(dp) }; val sketch = rememberSketch()
    val back = stage.depth >= 3; var round by remember { mutableIntStateOf(0) }; var step by remember { mutableStateOf(Bed.DRAW) }; var bed by remember { mutableStateOf<Garden?>(null) }; var first by remember { mutableStateOf<Garden?>(null) }; var missed by remember { mutableStateOf(false) }; var k by remember { mutableStateOf(if (stage.depth >= 2) 0.r else 3.r) }
    val wrote = remember { mutableStateListOf("", "") }; var was by remember { mutableStateOf(0.r) }; var row by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf("") }; val opened = rememberEase(1.0, stage.still); var held by remember { mutableStateOf(false) }; var raw by remember { mutableStateOf(1.0) }
    val quest = remember { Make.without(if (back) Bug.BACK else Bug.BOXES, stage.rng, stage.world, if (stage.depth == 1) 0.46 else 0.7) }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: Bed) { step = s; stage.asked() }
    if (step == Bed.WORDS) { WordsOnly(stage, quest, light) { stage.done(if (back) Keepsake("16 times the seeds is only '4 times' as wide, for any shape. 8 times the thread is 64 times the seeds.", "4 × 4 = 16, 8 × 8 = 64", "Two beds I made myself") else Keepsake("Any shape, k times as wide: the edge takes 'k times' the thread, the ground 'k × k' times the seeds.", "k, k²", "Two beds I made myself, one of them wild")) }; return }
    // Going back, the first bed asks for a size and the second starts from its thread.
    val target = if (!back) k else if (round == 0) 4.r else 8.r; val asks = if (back) 1 else 2; val truths = if (!back) listOf(k, k * k) else if (round == 0) listOf(4.r) else listOf(64.r)
    fun planted(ps: List<P>) { missed = false; bed = Garden(ps); opened.set(1.0); wrote[0] = ""; wrote[1] = ""; row = 0; sounds.pop(); onto(Bed.BET) }
    fun check() { val oks = truths.indices.map { isRight(wrote[it], truths[it]) == true }; val given = truths.indices.joinToString(", ") { if (oks[it]) num(truths[it]) else asWritten(wrote[it]) }; val all = oks.all { it }
        val q = if (back && round == 0) Plain("how-much-taller", 0.5, "4", mapOf(Bug.BACK to "16")) else if (back) Plain("how-much-cover", 0.55, "64", mapOf(Bug.DOUBLE to "8", Bug.COUNT to "16")) else Plain("three-at-once", 0.35 + (if (k.isInt) 0.0 else 0.2), "${num(k)}, ${num(k * k)}", mapOf(Bug.EDGE to "${num(k * k)}, ${num(k * k)}", Bug.DOUBLE to "${num(k)}, ${num(k)}", Bug.COUNT to "${num(k)}, ${num(k * 2.r)}", Bug.BOXES to "${num(k)}, ${num(k)}"))
        stage.answered(q, given, all, stage = if (back) 3 else 2); told = if (all) "" else if (back) wrote[0] else if (!oks[1]) "seeds" else "thread"; onto(Bed.GROW) }
    val kk = target.toDouble(); val now = opened.v; val wilder = first != null && bed != null && round == 1 && bed!!.wild > first!!.wild + 0.04
    val say = when (step) {
        Bed.DRAW -> if (missed) "The thread must come back to its start and 'never cross' itself." else if (round == 0) (when (stage.depth) { 1 -> "Draw round a flower bed, 'any shape', and come back to your start."; 2 -> "Draw a bed of 'any shape'. Then you say how much it shall grow."; else -> "You will want '16 times' the seeds. First draw the small bed, any shape." }) else if (back) "Now draw a wilder one. It may have 'any shape' at all." else "Can you draw one that 'breaks the rule'? Make it wild."
        Bed.BET -> if (k.sign == 0 && !back) "A sprout in every square. How many times 'as wide' shall it grow?" else if (back) (if (round == 0) "'16 times' the seeds, in the same shape. How many times as wide?" else "'8 times' the thread, same shape. How many times the seeds?") else "${asMuch(k, "wide").replaceFirstChar { it.uppercase() }}: how many times the 'thread', and the 'seeds'?"
        Bed.GROW -> if (now < 1.03) "Pull the 'peg' and watch one square, and one bit of thread." else "Pull on, up to '${num(target)} times'."
        else -> { val t = if (back && round == 0) "'4 times' as wide is 16 times the ground: 4 across, 4 up." else if (back) "8 times the thread is 8 times as wide: '64 times' the seeds${if (told.isEmpty()) ", as you said" else ""}." else if (told.isEmpty()) "As you said: thread '${num(k)} times', seeds '${num(k * k)} times'." else if (told == "seeds") "Every square grew both ways, so it takes '${num(k * k)} times' the seeds." else "Every bit of thread only got longer, so it is '${num(k)} times' the thread."
            if (back && told.isNotEmpty() && round == 0 && told == "16") "16 times as wide would be 256 times the ground. '4 times' is enough." else if (round == 1 && !back) "$t ${if (wilder) "Wild, and it still obeys." else "Same rule again."}" else t } }
    Place(say, light, high = if (step == Bed.BET) 224 else 76, pad = { when (step) {
        Bed.DRAW -> Pick("Draw it for me", light) { planted(Garden.ready(if (round == 0) stage.rng.nextInt(2) * 2 else 1 + stage.rng.nextInt(2) * 2)) }
        Bed.BET -> if (k.sign == 0 && !back) Reach { for (o in listOf(2.r, rat(5, 2), 3.r, 4.r)) if (o != was) Pick("${num(o)} times", light) { k = o; stage.asked() } } else {
            if (back) Line(wrote[0], light, after = if (round == 0) "times as wide" else "times the seeds") else Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { Line(wrote[0], light, before = "Thread ×", on = row == 0) { row = 0 }; Line(wrote[1], light, before = "Seeds ×", on = row == 1) { row = 1 } }
            Keys(wrote[row], { wrote[row] = it }, light, 5, parts = !k.isInt); if (!back && row == 0 && wrote[1].isEmpty()) Go("And the seeds", light, isRight(wrote[0], k) != null) { row = 1 } else Go("Let it grow", light, (0 until asks).all { isRight(wrote[it], truths[it]) != null }) { check() } }
        Bed.GROW -> Reach { Pick("Smaller", light, enabled = now > 1.01 && !opened.busy) { opened.go(max(1.0, kotlin.math.ceil(now - 1.01)), 400) }; Pick("Bigger", light, enabled = now < kk && !opened.busy) { opened.go(min(kk, floor(now + 1.01)), 500) { if (opened.v >= kk) { sounds.good(); onto(Bed.GROWN) } } } }
        else -> Go(if (round == 0) "Another shape" else "Now without a picture", light) { if (round == 0) { first = bed; bed = null; round = 1; sketch.clear(); if (stage.depth == 2) { was = k; k = 0.r } else if (!back) k = 4.r; onto(Bed.DRAW) } else onto(Bed.WORDS) } } }) { area ->
        val g = bed; if (g == null) Box(Modifier.fillMaxSize().semantics { shown = Seen(step.name) }) { SketchPad(onDrawn = { val d = sketch.strokes.lastOrNull(); val ps = d?.let { Plot35.of(it, min(area.width, area.height) / density.toDouble()) }; if (ps == null) { missed = true; sketch.clear() } else planted(ps) }, sketch = sketch, one = true, tidy = false, color = THREAD, width = 5.dp, says = "Soil to draw a bed on", under = { with(dig) { soil(); if (sketch.strokes.isEmpty()) tools() } }) }
        // What grows most must still fit, with its peg.
        else { val most = max(kk, if (step == Bed.BET && !back) 1.0 else kk); val u = min(area.width * 0.45f / (g.broad * most).toFloat(), (area.height - 56 * dp) * 0.48f / (g.tall * most).toFloat()).let { if (step == Bed.BET) min(it * 2.2f, min(area.width * 0.42f / g.broad.toFloat(), (area.height - 50 * dp) * 0.46f / g.tall.toFloat())) else it }; val open = remember(step == Bed.BET, if (step == Bed.BET) area else null, k) { u }; val mid = Offset(area.width / 2, area.height * 0.5f - 14 * dp); val peg = remember(g) { g.ps.maxBy { it.x - it.y } }
            fun pegAt() = mid + Offset((peg.x * opened.v * open).toFloat(), -(peg.y * opened.v * open).toFloat())
            val away = remember(g) { val l = peg.len.coerceAtLeast(0.01); Offset((peg.x / l).toFloat(), -(peg.y / l).toFloat()) }
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A flower bed, ${soft(now)} times as wide as it was"; shown = Seen(step.name, now, pegAt()) }.fingerFor(step, { o -> if (step == Bed.GROW && (o - pegAt()).getDistance() < 44 * dp) { held = true; raw = opened.v; opened.set(raw); true } else false },
                { _, by -> raw = (raw + (by.x * away.x + by.y * away.y) / (peg.len * open)).coerceIn(1.0, kk * 1.03); val v = if (kk > 4) raw.coerceAtMost(kk) else magnet(raw.coerceAtMost(kk), 0.07); if (v != opened.v) { if (v % 1.0 == 0.0) buzz(); opened.set(v) } }, { _, _ -> held = false; if (opened.v > kk - 0.12) { opened.set(kk); sounds.good(); onto(Bed.GROWN) } })) {
                with(dig) { soil(); bed(g, mid, open, now, step != Bed.BET) }; val y = size.height - 18 * dp
                if (step == Bed.GROW || step == Bed.GROWN) { knobPeg(pegAt(), away, held, step == Bed.GROW); val t = "thread ×${soft(now)}"; val s = "seeds ×${soft(now * now)}"; geo(set, t, Offset(size.width * 0.27f, y), display(21.sp, BIT)); geo(set, s, Offset(size.width * 0.73f, y), display(21.sp, LEAFY)) } }
            if (step == Bed.GROW) Knob("knob peg", "Pull the peg out", pegAt()) { opened.go(kk, 900) { sounds.good(); onto(Bed.GROWN) } } } } }
private fun DrawScope.knobPeg(o: Offset, way: Offset, held: Boolean, on: Boolean) { if (on) knob(o, way, held) else drawCircle(Color(0xFFF3B445), 5.dp.toPx(), o) }
