package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// "Two bends, one ring." One steel rod, two marks: closed it rings, else it clunks. Every try leaves its dot on a map of all tries.

/** The map: a triangle whose points are all the ways to cut a rod in three. Straight up means a longer middle piece. */
private class Chart(r: Rect, val l: Int) { val side = min(r.width, r.height / 0.866f); val a = Offset(r.center.x - side / 2, r.center.y + side * 0.433f)
    /** The place of a rod marked at [p] and [q]. */
    fun at(p: Double, q: Double): Offset { val m = (q - p) / l; val right = p / l; return a + Offset(side * (right + m / 2).toFloat(), -side * 0.866f * m.toFloat()) }
    fun back(o: Offset): Pair<Int, Int> { val m = ((a.y - o.y) / (side * 0.866f)).coerceIn(0f, 1f); val right = (o.x - a.x) / side - m / 2; val mid = (m * l).roundToInt().coerceIn(1, l - 2); val p = (right * l).roundToInt().coerceIn(1, l - 1 - mid); return p to p + mid } }

@Composable internal fun RingWay(stage: Stage) { val rng = stage.rng; val l = 24; val deep = stage.depth >= 3; /** For someone who comes back, one bend is stuck, and the other goes to the last place that rings: first to the right, then to the left. */ var edging by remember { mutableStateOf(deep) }; var side by remember { mutableIntStateOf(0) }; var past by remember { mutableStateOf(false) }; val stuck = remember { rng.nextInt(5, 10) }; val edges = remember { listOf(Edge(l, stuck, true), Edge(l, stuck, false)) }; var tell by remember { mutableIntStateOf(0) }; var p by remember { mutableIntStateOf(if (deep) stuck else 3) }; var q by remember { mutableIntStateOf(if (deep) stuck + 2 else 8) }; var said by remember { mutableStateOf<Boolean?>(null) }; val tries = remember { mutableStateListOf<Bent>() }; var ripple by remember { mutableFloatStateOf(-1f) }; var go by remember { mutableStateOf(false) }; var g by remember { mutableFloatStateOf(0f) }; var blamed by remember { mutableStateOf<Blame?>(null) }; var asking by remember { mutableStateOf(false) }; var all by remember { mutableFloatStateOf(0f) }; var told by remember { mutableIntStateOf(0) }; var last by remember { mutableStateOf<Rod?>(null) }; var moved by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    last?.let { AskView(stage, it, "Done") { stage.done(Keep.ring.copy(example = "rod of $l: no piece of ${l / 2} or more")) }; return }
    LaunchedEffect(Unit) { stage.asked() }
    val now = Bent(l, p, q); val shut = g >= 1f && go; val found = blamed == Blame.HALF; val rings = tries.count { it.closes }; val enough = tries.size >= 4 && rings > 0 && rings < tries.size; val edge = edges[side]; val atEdge = edging && q == edge.at; /** A guess can be made: the marks stand somewhere new. */ val fresh = moved && tries.none { it.p == p && it.q == q }
    fun bend(guess: Boolean?) { if (go) return; said = guess; go = true; g = 0f; ripple = -1f; if (guess != null && told < 4) { told++; stage.answered(Close(now.t), if (guess) "yes" else "no", guess = 0.5, stage = 2) } }
    fun open() { go = false; g = 0f; said = null; ripple = -1f }
    fun set(a: Int, b: Int) { if (go) open(); val x = a.coerceIn(1, l - 2); val y = b.coerceIn(x + 1, l - 1); if (x != p || y != q) { p = x; q = y; moved = true; sounds.note(500.0 + 14 * (y - x), 24, 0.06f) } }
    /** The last place, says the learner: it bends there and we hear. */
    fun claim() { if (go) return; if (tell == side) { tell++; stage.answered(edge, "$q", stage = 3) }; bend(null) }
    fun beyond() { open(); past = true; q += if (edge.far) 1 else -1; bend(null) }
    fun next() { open(); past = false; if (side == 0) { side = 1; moved = false } else { edging = false; asking = true } }
    fun blame(b: Blame) { asking = false; blamed = b; if (b != Blame.HALF) { val x = b.against(l).random(rng); p = x.p; q = x.q; go = false; bend(null) } else open() }
    rememberFrames(go && (g < 1f || ripple in 0f..1f) || found && all < 1f) { dt -> if (found && all < 1f) all = if (stage.still) 1f else min(1f, all + dt / 2.4f); if (go && g < 1f) { g = if (stage.still) 1f else min(1f, g + dt / 0.85f); if (g >= 1f) { tries.removeAll { it.p == p && it.q == q }; tries += now; if (now.closes) { sounds.note(880.0, 900, 0.22f); sounds.note(1318.0, 700, 0.10f); ripple = 0f; if (stage.still) ripple = 0.45f } else { sounds.thud(); buzz() } } } else if (ripple in 0f..1f) ripple = if (stage.still) 2f else ripple + dt / 1.5f }
    val t = now.t; val big = t.max()
    val say = if (edging && !go) (if (side == 0) "One bend is 'stuck'. Slide the other as far right as it still rings." else "And how far 'left' can it go, and still ring?") else if (edging && shut) (if (past) "One step further, it 'clunks'. So that was the last place." else if (atEdge) "It rings! Try one step further: is this really the 'last' place?" else if (now.closes) "It rings. But one step further ${if (edge.far) "right" else "left"} it rings 'too'." else if (now.gap == 0) "Clunk. It folds 'flat' on itself." else "Clunk. The ends stay '${now.gap}' apart.")
        else if (found && stage.depth >= 3) "Take any piece, p. The other two share $l − p, and that must 'beat' p." else if (found) "It rings only while 'every' piece is shorter than half the rod." else if (asking) "Look at your clunks. What 'spoils' a ring?" else if (shut && blamed != null) (if (blamed == Blame.SHORT) "This one has a very short piece, yet it 'rings'. Look again." else "No two are alike here, yet it 'rings'. Look again.")
        else if (shut) (if (now.closes) (if (said == true) "It rings, as you said! " else "It rings! ") + "Every end 'meets'." else (if (said == false) "A clunk, as you said. " else "Clunk. ") + if (now.gap == 0) "It folds 'flat' on itself." else "The ends stay '${now.gap}' apart.") else if (go) "Listen…" else if (tries.isEmpty() && !moved) "This rod is $l cm. Slide the two 'marks' along it." else if (!fresh) "Slide a mark to a 'new' place." else "Bent at these marks, will it 'ring' or 'clunk'?"
    Place(say, Hue.hall, light = true, high = pad(rows = 1), pad = {
        if (edging) { if (!shut) Go("This is the last place", !go && moved) { claim() } else if (past) Go(if (side == 0) "Now the left end" else "What spoils it?") { next() } else if (atEdge) Go("One step further") { beyond() } else Go("Slide it again") { open() } } else
        if (found) { Bar { if (stage.depth >= 3) Sum("p < $l − p", true); Sum("p < ${l / 2}", true) }; Go("Go on") { last = Make.rod(rng) } } else if (asking) Bar { for (b in Blame.entries.sortedBy { (it.ordinal + 1) % 3 }) Tab(b.says) { blame(b) } } else if (shut) Bar { Tab("Bend another") { blamed = null; open() }; if (enough) Go("What spoils it?") { open(); blamed = null; asking = true } }
        else Bar { Go("Rings", !go && fresh) { bend(true) }; Go("Clunks", !go && fresh) { bend(false) } } }) { RodScene(now, tries, g, go, ripple, all, l, edging) { a, b -> if (!asking && !found && !(go && (g < 1f || atEdge || past))) set(if (edging) p else a, b) } } }

@Composable private fun BoxWithConstraintsScope.RodScene(now: Bent, tries: List<Bent>, g: Float, go: Boolean, ripple: Float, all: Float, l: Int, stuck: Boolean, set: (Int, Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val geo = rememberGeo(); val every = remember(l) { bends(l) }
    /* As big a map as leaves the bent rod its room. */ val mapH = maxOf(min(h * 0.44f, 210 * d), min(h - 0.47f * (w - 52 * d) - 66 * d, 290 * d)); val chart = remember(w, h) { Chart(Rect(24 * d, h - mapH + 4 * d, w - 24 * d, h - 12 * d), l) }; val k = min((w - 52 * d) / l, (h - mapH - 66 * d) / (0.47f * l)); val x0 = (w - l * k) / 2; val y = h - mapH - 40 * d; var held by remember { mutableIntStateOf(-1) }
    fun x(v: Int) = x0 + v * k
    fun move(o: Offset) { val v = ((o.x - x0) / k).roundToInt(); if (held == 0) set(min(v, now.q - 1), now.q) else if (held == 1) set(now.p, maxOf(v, now.p + 1)) else if (held == 2) chart.back(o).let { (a, b) -> set(a, b) } }
    Canvas(Modifier.fillMaxSize().testTag("rod").semantics { contentDescription = "A rod marked into pieces of ${now.t.joinToString(", ")}. " + (if (stuck) "The first mark is stuck. " else "") + "Below it is a map of all tries." }.finger(onDown = { o -> held = if (o.y > y + 44 * d) 2 else if (!stuck && abs(o.x - x(now.p)) <= abs(o.x - x(now.q))) 0 else 1; if (held == 2) move(o); true }, onMove = { o, _ -> move(o) }, onUp = { o, tapped -> if (tapped && held < 2) move(o); held = -1 })) { val u = density
        // The map.
        val tri = pathOf(listOf(chart.at(0.0, 0.0), chart.at(l.toDouble(), l.toDouble()), chart.at(0.0, l.toDouble()))); drawPath(tri, Color.White.copy(alpha = 0.07f)); drawPath(tri, Color.White.copy(alpha = 0.35f), style = Stroke(1.4f * u, join = StrokeJoin.Round)); if (all > 0) { val n = (every.size * all).toInt(); drawPath(pathOf(listOf(chart.at(l / 2.0, l / 2.0), chart.at(0.0, l / 2.0), chart.at(l / 2.0, l.toDouble()))), Hue.brass.copy(alpha = 0.30f * all)); for (i in 0 until n) { val b = every[i * 97 % every.size]; val o = chart.at(b.p.toDouble(), b.q.toDouble()); if (b.closes) drawCircle(Hue.brass, chart.side * 0.0145f, o) else drawCircle(Color(0xFF8FB0B4).copy(alpha = 0.7f), chart.side * 0.008f, o) } }
        for (b in tries) { val o = chart.at(b.p.toDouble(), b.q.toDouble()); if (b.closes) { drawCircle(Hue.brass.copy(alpha = 0.3f), 9 * u, o); drawCircle(Hue.brass, 5 * u, o) } else { for (z in -1..1 step 2) drawLine(Color(0xFFA9C4C8), o - Offset(3.6f * u, 3.6f * z * u), o + Offset(3.6f * u, 3.6f * z * u), 2.2f * u, StrokeCap.Round) } }
        chart.at(now.p.toDouble(), now.q.toDouble()).let { drawCircle(Color.White, 9.5f * u, it, style = Stroke(2 * u)) }; if (tries.isEmpty()) stamp(geo, "your tries", Offset(w / 2, chart.a.y - chart.side * 0.2f), u, Color.White.copy(alpha = 0.7f), Color.Transparent, 14f)
        // The rod.
        val e = if (go) ease(g) else 0f; val long = now.t.indexOf(now.t.max()); val lifted = if (now.closes) emptyList() else if (long == 1) listOf(0, 2) else listOf(long); val raw = now.at(e.toDouble()).mapIndexed { i, it -> Offset(x0 + (it.x * k).toFloat(), y - (it.y * k).toFloat() - (if (i == 0 && 0 in lifted || i == 3 && 2 in lifted) 15 * u * e else 0f)) }; val slide = (w / 2 - (raw.minOf { it.x } + raw.maxOf { it.x }) / 2) * e; val ps = raw.map { it + Offset(slide, 0f) }; val shut = go && g >= 1f && now.closes; val mid = (ps[0] + ps[1] + ps[2]) / 3f
        if (ripple in 0f..1f) for (i in 0..3) { val r = (ripple - i * 0.12f).coerceIn(0f, 1f); if (r > 0) drawPath(pathOf(ps.take(3).map { mid + (it - mid) * (1.0 + r * 1.3) }), Color(0xFFFFD978).copy(alpha = 0.75f * (1 - r)), style = Stroke(3 * u, join = StrokeJoin.Round)) }; if (shut) drawPath(pathOf(ps.take(3)), Hue.brass.copy(alpha = 0.25f))
        for (i in 0..2) { stick(ps[i], ps[i + 1], STEEL, 11 * u, u, holes = false, shade = false) }; val half = 2 * now.t.max() >= l
        for ((i, o) in listOf(ps[1], ps[2]).withIndex()) { if (stuck && i == 0) { drawCircle(Color.Black.copy(alpha = 0.3f), 11 * u, o + Offset(1 * u, 2 * u)); drawCircle(Hue.steelDeep, 11 * u, o); drawCircle(Color(0xFF8B5A3C), 8.5f * u, o); for (z in -1..1 step 2) drawLine(Color(0xFFE8C9B0), o - Offset(4 * u, 4f * z * u), o + Offset(4 * u, 4f * z * u), 2.6f * u, StrokeCap.Round); continue }; if (!go) drawCircle(Hue.brass.copy(alpha = if (held == i) 0.45f else 0.25f), (if (held == i) 22 else 17) * u, o); drawCircle(Hue.brassDeep, 9 * u, o); drawCircle(Hue.brass, 7 * u, o) }
        if (go && g >= 1f && now.gap > 0) { val lo = Offset(min(ps[0].x, ps[3].x), 0f); val hi = Offset(maxOf(ps[0].x, ps[3].x), 0f); val lift = Offset(0f, min(ps[0].y, ps[3].y) - 52 * u); bracket(lo + lift + Offset(0f, 1f), hi + lift + Offset(0f, 1f), Offset(0f, -1f), u, Color(0xFFFF9C84)); stamp(geo, "${now.gap} apart", (lo + hi) / 2f + lift - Offset(0f, 20 * u), u, Color.White, Hue.tomatoDeep, 15f) }
        for (i in 0..2) { val m = (ps[i] + ps[i + 1]) / 2f; val down = Offset(0f, 26 * u); val out = if (i in lifted && e > 0.5f) Offset(0f, -26 * u) else if (e < 0.02f || i == 1 || !now.closes && e >= 0.5f) down else { val n = upper(ps[i], ps[i + 1]); val v = m - (ps[0] + ps[1] + ps[2] + ps[3]) / 4f; (if (n.x * v.x + n.y * v.y < 0) -n else n) * (24 * u) }; stamp(geo, "${now.t[i]}", m + out, u, ground = if (go && g >= 1f && half && 2 * now.t[i] >= l) Color(0xFFFFC2AE) else Hue.cream) } }
    if (!stuck) org.navgurukul.geometry.kit.QuietSpot("First mark at ${now.p}, move it on", Offset(x(now.p), y)) { set(now.p + 1, maxOf(now.q, now.p + 2)) }
    org.navgurukul.geometry.kit.QuietSpot("Second mark at ${now.q}, move it on", Offset(x(now.q), y)) { set(now.p, now.q + 1) }
    if (now.q > now.p + 1) org.navgurukul.geometry.kit.QuietSpot("Move the second mark back", Offset(x(now.q), y + 34 * d)) { set(now.p, now.q - 1) } }
