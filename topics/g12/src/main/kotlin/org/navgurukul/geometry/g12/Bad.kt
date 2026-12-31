package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.reads
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs

// The last page of a school notebook: ruled lines, blue ink, a red pen for the middles.

internal val PEN = Color(0xFF2A3FB0); internal val RED = Color(0xFFD1203F); internal val PAGE = SolidColor(Color(0xFFFFFEF8))
internal fun DrawScope.page(u: Float) { drawRect(Color(0xFFFFFEF8)); var y = 14 * u; while (y < size.height) { drawLine(Color(0xFF8FB6E0).copy(alpha = 0.38f), Offset(0f, y), Offset(size.width, y), 1.1f * u); y += 26 * u }; drawLine(Color(0xFFE88296).copy(alpha = 0.55f), Offset(34 * u, 0f), Offset(34 * u, size.height), 1.4f * u) }
internal fun DrawScope.ink(ps: List<Offset>, u: Float) { shape(ps, PEN.copy(alpha = 0.07f)); shape(ps, PEN, Stroke(3.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
/** The shape made by the middles, with marks for sides that run the same way. */
internal fun DrawScope.inner(ps: List<Offset>, u: Float, alpha: Float = 1f, marks: Boolean = true) { shape(ps, Hue.marigold.copy(alpha = 0.42f * alpha)); shape(ps, RED.copy(alpha = alpha), Stroke(3.6f * u, join = StrokeJoin.Round)); if (marks) for ((i, j, n) in listOf(Triple(0, 3, 1), Triple(1, 0, 2))) { heads(ps[i], ps[(i + 1) % 4], n, u, RED, alpha = alpha); heads(ps[(j) % 4].let { if (n == 1) ps[3] else ps[0] }, if (n == 1) ps[2] else ps[3], n, u, RED, alpha = alpha) } }

/** Draw any four-cornered shape, dot the middle of each side by eye, join the dots, and then try to ruin what comes out. On a later visit the four middles are all that is left of a shape, and it must be drawn back. */
@Composable
internal fun BadWay(stage: Stage) { var step by remember { mutableIntStateOf(if (stage.depth >= 3) 5 else 0) }; var ps by remember { mutableStateOf(listOf<P>()) }; val first = remember { mutableStateOf(listOf<P>()) }
    when (step) { 0 -> DrawFour { ps = it; first.value = it; step = 1 }; 1 -> DotMiddles(stage, ps) { step = 2 }; 2 -> Ruin(stage, ps) { ps = it; step = if (stage.depth >= 2) 3 else 4 }; 5 -> DrawBack(stage) { first.value = it; step = 3 }; 3 -> WhyAlways(stage, first.value) { step = 4 }
        else -> { val deep = stage.depth >= 2; val q = remember { /* The line between two middles was met only by those who asked why. */ if (!deep) Make.other(stage.rng, stage.level() > 0.35) else Make.half(stage.rng, if (stage.level() < 0.35) Half.Ask.TAPE else Half.Ask.BASE, stage.world) }
            AskView(stage, q) { stage.done(if (stage.depth >= 3) Keep.middles("Four dots were left of a shape. They were the middles of its sides, and that was enough to draw it back.") else if (deep) Keep.middles("A thread across four sides makes two such triangles, so the four middles make a parallelogram.") else Keep.inside("Drawn as badly as could be, and still a parallelogram inside.")) } } } }

/** Four corners out of whatever was drawn, in dp from the bottom left, or null. */
internal fun four(strokes: List<List<P>>): List<P>? = reads(strokes, shut = 0.2).firstNotNullOfOrNull { d -> (d as? Drawn.Poly)?.ps?.takeIf { it.size == 4 && d.closed } }?.takeIf { p -> p.indices.all { (p[it] far p[(it + 1) % 4]) > 26 } && !inOneRow(p, FLAT) }
/** So nearly flat inside that nobody could see what the middles make. */
private const val FLAT = 0.012

@Composable
private fun DrawFour(next: (List<P>) -> Unit) { val sketch = rememberSketch(); var spots by remember { mutableStateOf<List<P>?>(null) }; var got by remember { mutableStateOf<List<P>?>(null) }; var count by remember { mutableIntStateOf(-1) }; var bad by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val taps = spots
    fun put(p: P) { val l = spots ?: return; if (l.size >= 4) return; bad = !freshCorner(l, p); if (bad) { sounds.thud(); return }; spots = (l + p).let { if (it.size == 4) round(it) else it }; sounds.pop() }
    val say = when { taps != null -> if (bad) "Too near, or in a 'row' with two others. Tap somewhere else." else if (taps.size < 4) "Tap 'four' places, the odder the better. (${taps.size} of 4)" else "Four sides, as odd as you like."; got != null -> "Four sides. Is it bad enough?"; count == 4 -> "Too small, or too flat. Draw a 'bigger' one."; count > 2 -> "I see '$count' corners. Draw a closed shape with 'four'."; count >= 0 -> "It is not closed yet. Draw 'four' sides, back to where you began."; else -> "Draw 'four' straight sides that close. Draw as badly as you like." }
    Floor(say, PAGE, pad = { Bar { val f = got ?: taps?.takeIf { it.size == 4 }; Go("Use this", f != null) { next(f!!) }; if (taps == null) Pick("Tap corners instead") { spots = emptyList(); bad = false; got = null; sketch.clear() } else if (taps.isNotEmpty()) Pick("Start again") { spots = emptyList(); bad = false } } }) {
        val u = LocalDensity.current.density; val h = constraints.maxHeight.toFloat(); val w = constraints.maxWidth.toFloat()
        if (taps == null) SketchPad({ d -> got = four(sketch.strokes); count = if (got == null) (d as? Drawn.Poly)?.ps?.size ?: 0 else -1; if (got != null) sounds.pop() }, sketch = sketch, color = PEN, says = "A page to draw on", onEmpty = { got = null; count = -1 }, under = { page(u) })
        else Canvas(Modifier.fillMaxSize().testTag("spots").semantics { contentDescription = "A page. Tap four places." }.finger(onDown = { true }, onUp = { at, tapped -> if (tapped && taps.size < 4) { val p = P(at.x / u, (h - at.y) / u); put(p) } })) { page(u); val o = taps.map { Offset((it.x * u).toFloat(), (h - it.y * u).toFloat()) }; if (o.size == 4) ink(o, u); for (p in o) drawCircle(PEN, 6 * u, p) }
        if (taps != null && taps.size < 4) { val at = listOf(P(0.2, 0.25), P(0.86, 0.4), P(0.62, 0.86), P(0.24, 0.66))[taps.size]; QuietSpot("Put corner ${taps.size + 1} here", Offset((at.x * w).toFloat(), (at.y * h).toFloat())) { put(P(at.x * w / u, (1 - at.y) * h / u)) } } } }

/** Room for two rows of buttons on every page of this way in: the drawing keeps its place from step to step. */
internal val LOW = 119.dp
internal fun plotFor(w: Float, h: Float, u: Float): Plot { val r = Rect(0f, 0f, w, h); return Plot(r, Span(P.O, P(w / u, h / u))) }
private fun fitted(ps: List<P>, w: Float, h: Float, u: Float): List<P> { val s = Span.of(ps); val k = minOf(1.0, (w / u - 60) / s.w, (h / u - 60) / s.h); val c = P(w / u / 2, h / u / 2); val lo = P(s.w * k / 2 + 26, s.h * k / 2 + 26); val m = P(s.mid.x.coerceIn(minOf(lo.x, c.x), maxOf(w / u - lo.x, c.x)), s.mid.y.coerceIn(minOf(lo.y, c.y), maxOf(h / u - lo.y, c.y))); return ps.map { (it - s.mid) * k + m } }

/** The middle of each side, by eye; then they settle and are joined. */
@Composable
private fun DotMiddles(stage: Stage, shape: List<P>, next: () -> Unit) { var dots by remember { mutableStateOf(mapOf<Int, Double>()) }; var joined by remember { mutableStateOf(false) }; var called by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val settle by rememberRun(dots.size == 4, stage.still, 700); val lines by rememberRun(joined, stage.still, 900); var close by remember { mutableIntStateOf(0) }; var mine by remember { mutableIntStateOf(0) }; val inside = remember { middles(shape) }; val likeBox = remember { squareness(inside) < 4 }; val likeSquare = likeBox && remember { abs((inside[0] far inside[1]) / (inside[1] far inside[2]) - 1) < 0.08 }
    fun put(i: Int, t: Double, byEye: Boolean) { if (i in dots || joined) return; dots = dots + (i to t); if (byEye) { mine++; val l = shape[i] far shape[(i + 1) % 4]; if (stage.estimated(Sense.LENGTH, t * l, l / 2) && abs(t - 0.5) <= 0.07) close++ }; sounds.pop(); buzz() }
    val say = when { called != null -> (if (called == "A parallelogram") "Yes, a 'parallelogram'." else if (called == "Just a mess") "Look: opposite sides run the 'same way'." else if (!likeBox) "Not square corners, but a 'parallelogram'." else if (called == "A square" && !likeSquare) "Not equal sides, but a 'parallelogram'." else "Perhaps, and 'surely' a parallelogram.") + " Was it only luck?"; joined -> "What have you made inside?"; dots.size == 4 -> (if (close >= 3) "Good eye! Now they are 'exact'. Join them, one to the next." else if (mine > 0) "The dots slip to the 'exact' middles. Join them, one to the next." else "Four 'exact' middles. Join them, one to the next."); else -> "By eye: tap the 'middle' of each side." }
    Floor(say, PAGE, room = LOW, pad = { when { called != null -> Go("Ruin it", onClick = next); joined -> Bar { for (c in listOf("A square", "A rectangle", "A parallelogram", "Just a mess")) Pick(c) { called = c; sounds.pop() } }; dots.size == 4 -> Go("Join them") { joined = true; sounds.good() }; else -> Pick("Place one for me") { put((0..3).first { it !in dots }, 0.5, false) } } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val ps = remember(w, h) { fitted(shape, w, h, u) }; val plot = remember(w, h) { plotFor(w, h, u) }
        Backdrop(w, h) { page(u) }
        Canvas(Modifier.fillMaxSize().testTag("middles").semantics { contentDescription = "Your shape with four sides. ${dots.size} middles are marked." }.finger(onDown = { true }, onUp = { at, _ -> val i = (0..3).minBy { gapTo(at, plot.at(ps[it]), plot.at(ps[(it + 1) % 4])) }; val a = ps[i]; val b = ps[(i + 1) % 4]; if (gapTo(at, plot.at(a), plot.at(b)) < 34 * u) { val f = foot(plot.back(at), a, b); put(i, ((f - a) dot (b - a)) / ((b - a) dot (b - a)), true) } })) { val o = ps.map(plot::at); ink(o, u)
            val m = (0..3).map { i -> val t = dots[i] ?: 0.5; mix(o[i], o[(i + 1) % 4], (t + (0.5 - t) * ease(settle)).toFloat()) }; if (joined) for (i in 0..3) { val g = part(lines, i * 0.25f, i * 0.25f + 0.25f); if (g > 0) drawLine(RED, m[i], mix(m[i], m[(i + 1) % 4], g), 3.6f * u, StrokeCap.Round) }; if (lines >= 1f) inner(m, u, marks = called != null)
            for (i in dots.keys) { drawCircle(Color.White, 8 * u, m[i]); drawCircle(RED, 6 * u, m[i]) } }
        if (!joined) for (i in 0..3) if (i !in dots) QuietSpot("The middle of side ${i + 1}", plot.at(mid(ps[i], ps[(i + 1) % 4]))) { put(i, 0.5, false) } } }

/** How far the corners of a parallelogram are from square, in degrees. */
internal fun squareness(ps: List<P>) = abs(org.navgurukul.geometry.core.geo.angle(ps[1], ps[0], ps[3]) - 90)

private val WILD = listOf("a dent" to { ps: List<P> -> simple(ps) && !convex(ps) }, "crossed sides" to { ps: List<P> -> !simple(ps) }, "flat dots" to { ps: List<P> -> inOneRow(ps) })
/** Pull any corner anywhere. The red shape inside never gives up being a parallelogram, until its four corners stand in one row. */
@Composable
private fun Ruin(stage: Stage, shape: List<P>, next: (List<P>) -> Unit) { var raw by remember { mutableStateOf<List<P>?>(null) }; var held by remember { mutableIntStateOf(-1) }; var arrows by remember { mutableStateOf<Int?>(null) }; var far by remember { mutableStateOf(0.0) }; var tried by remember { mutableStateOf(setOf<Int>()) }; var nudge by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val live = raw ?: shape; val row = raw != null && inOneRow(live); val done = tried.size >= 2 && far > 160 || 2 in tried
    // A dent or a crossing counts while it is made; dots in one row only when the corner is left there, not when it merely goes by.
    LaunchedEffect(live, held < 0) { if (raw != null) WILD.forEachIndexed { i, (_, is_) -> if (i !in tried && (i < 2 || held < 0) && is_(live)) { tried = tried + i; sounds.pop(); buzz() } } }
    val say = when { row -> "The 'only' way to spoil it: all four red dots in one row."; tried.size >= 2 && far > 160 -> "Dent it, cross it: opposite red sides still run the 'same way'."; nudge -> "Pull further. Can you make a 'dent', or 'cross' two sides?"; else -> "Pull any 'blue corner'. Can you ruin the red parallelogram?" }
    Floor(say, PAGE, room = LOW, pad = { Bar { for ((i, x) in WILD.withIndex()) if (i < 2) Pick((if (i in tried) "✓ " else "○ ") + x.first, on = i in tried, says = if (i in tried) "Done: ${x.first}" else "Show me ${x.first}") { val s = Span.of(live); val a = live[0]; val b = live[1]; val d = live[3]; raw = when (i) { 0 -> listOf(a, b, mix(mid(b, d), a, 0.35), d); 1 -> listOf(a, b, d, live[2]).let { l -> if (simple(l) || inOneRow(l, FLAT)) listOf(P(s.lo.x, s.lo.y), P(s.hi.x, s.hi.y), P(s.hi.x, s.lo.y), P(s.lo.x, s.lo.y + s.h * 0.55)) else l }; else -> live }; far += 90 } }; Go("Why?", done) { next(live) } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { plotFor(w, h, u) }; val start = remember(w, h) { fitted(shape, w, h, u) }; LaunchedEffect(start) { if (raw == null) raw = start }; val ps = raw ?: start; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var grab by remember { mutableStateOf(Offset.Zero) }; val t0 = remember { System.nanoTime() }
        fun move(i: Int, to: P) { fun inside(p: P): P { return P(p.x.coerceIn(14.0, w / u - 14.0), p.y.coerceIn(14.0, h / u - 14.0)) }; val q = slip(ps, i, inside(to), 7.0).let { s -> if (inside(s).near(s, 1e-9)) s else inside(to) }; far += q far ps[i]; raw = ps.toMutableList().also { it[i] = q } }
        Backdrop(w, h) { page(u) }
        Canvas(Modifier.fillMaxSize().testTag("ruin").semantics { contentDescription = "Your shape. The four middles make ${if (row) "one row" else "a parallelogram"}." }.finger(onDown = { at -> held = (0..3).minBy { (plot.at(ps[it]) - at).getDistance() }.takeIf { near(plot.at(ps[it]), at, 44 * u) } ?: -1; if (held >= 0) grab = plot.at(ps[held]) - at else arrows = null; trail.clear(); held >= 0 },
            onMove = { at, _ -> if (held >= 0) { move(held, plot.back(at + grab)); if (trail.size < 1500) trail += Triple((System.nanoTime() - t0) / 1_000_000, at.x / u, at.y / u) } }, onUp = { _, tapped -> if (tapped) arrows = if (arrows == held) null else held else nudge = far < 170 && stage.hand(trail, (w / u).toDouble()).most.let { it == Drag.STUCK || it == Drag.STILL }; held = -1 })) { val o = ps.map(plot::at); ink(o, u); val m = middles(ps).map(plot::at); inner(m, u, marks = !row); if (row) drawLine(RED, m.minBy { it.x + it.y * 0.01f }, m.maxBy { it.x + it.y * 0.01f }, 6 * u, StrokeCap.Round); for (p in m) drawCircle(RED, 5.4f * u, p)
            for ((i, p) in o.withIndex()) { drawCircle(PEN.copy(alpha = 0.18f), (if (held == i) 25 else 17) * u, p); drawCircle(Color.White, 10 * u, p); drawCircle(PEN, 7.4f * u, p) }; /* The name goes inside only when there is room for it. */ if (done && !row && (0..1).all { gapTo((m[0] + m[2]) / 2f, m[it], m[it + 1]) > 34 * u } && kotlin.math.abs(m.maxOf { it.x } - m.minOf { it.x }) > 150 * u) stamp(set, "parallelogram", (m[0] + m[2]) / 2f, u, RED, 14f) }
        for (i in 0..3) QuietSpot("Corner ${i + 1}", plot.at(ps[i])) { arrows = if (arrows == i) null else i }; arrows?.let { i -> Arrows("Corner ${i + 1}", Modifier.align(Alignment.BottomEnd)) { x, y -> move(i, ps[i] + P(x * 22.0, y * 22.0)) } } } }

/** One thread across the shape makes two triangles, and each red side opposite it is half of that thread, running the same way. */
@Composable
private fun WhyAlways(stage: Stage, shape: List<P>, next: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); var tied by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var one by remember { mutableStateOf(0) }; val first by rememberRun(one >= 1, stage.still, 1100); val second by rememberRun(one >= 2, stage.still, 1100); var picked by remember { mutableIntStateOf(-1) }; val done = one >= 2 && second >= 1f
    fun tap(i: Int) { if (tied != null) return; if (picked < 0) picked = i else if (picked == i) picked = -1 else if ((picked - i + 4) % 4 == 2) { tied = minOf(picked, i) to maxOf(picked, i); sounds.good() } else picked = i }
    val say = when { done -> "Both red sides are 'half the thread', and run beside it. So they match."; one == 1 && first >= 1f -> "It lands 'on' the red side: half the thread. Now the other triangle."; one >= 1 -> "Watch the 'thread'…"; tied != null -> "The thread makes 'two triangles'. Shrink one to 'half' its size."; picked >= 0 -> "Now tap the corner 'opposite' it."; else -> "Why does it 'always' work? Tie a thread: tap two opposite corners." }
    Floor(say, PAGE, room = LOW, pad = { if (done) { Bar { if (stage.depth >= 3) { val t = tied!!.let { (a, c) -> "${"ABCD"[a]}${"ABCD"[c]}" }; Slip("PQ = ½$t = SR"); Slip("PQ ∥ $t ∥ SR") } else { Slip("PQ ∥ SR"); Slip("PQ = SR") } }; Go("Go on", onClick = next) } else if (tied != null && (one == 0 || one == 1 && first >= 1f)) Pick(if (one == 0) "Shrink it" else "Shrink the other") { one++; sounds.pop() } else if (tied == null) Pick("Tie it for me") { tied = 0 to 2; sounds.good() } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val ps = remember(w, h) { fitted(shape, w, h, u) }; val plot = remember(w, h) { plotFor(w, h, u) }
        Backdrop(w, h) { page(u) }
        Canvas(Modifier.fillMaxSize().testTag("why").semantics { contentDescription = if (tied == null) "Your shape and the red parallelogram inside it." else "A thread cuts your shape into two triangles." }.finger(onDown = { true }, onUp = { at, _ -> (0..3).minBy { (plot.at(ps[it]) - at).getDistance() }.takeIf { near(plot.at(ps[it]), at, 40 * u) }?.let(::tap) })) { val o = ps.map(plot::at); val m = middles(ps).map(plot::at); ink(o, u); inner(m, u, 0.8f, marks = false)
            tied?.let { (a, c) -> val b = (a + 1) % 4; val d = (c + 1) % 4; drawLine(Hue.leaf, o[a], o[c], 4 * u, StrokeCap.Round); for ((tip, g, col) in listOf(Triple(b, first, Hue.sea), Triple(d, second, Hue.two))) { if (one == 0 && tip == d) continue; if (tip == d && one < 2) continue; val k = 1 - 0.5f * ease(g); val t = listOf(o[a], o[tip], o[c]).map { o[tip] + (it - o[tip]) * k }; shape(t, col.copy(alpha = 0.30f)); drawLine(Hue.leaf, t[0], t[2], 5 * u, StrokeCap.Round); if (one >= 1) { strokes(o[a], o[tip], 1, u, col, 0.25f); strokes(o[a], o[tip], 1, u, col, 0.75f); strokes(o[c], o[tip], 2, u, col, 0.25f); strokes(o[c], o[tip], 2, u, col, 0.75f) } }
                if (done) { for ((s, e) in listOf(m[a] to m[b], m[d] to m[c], o[a] to o[c])) heads(s, e, 1, u, Hue.leaf, 0.6f); for (i in 0..3) stamp(set, "PQRS".substring(i, i + 1), m[(a + i) % 4] + (m[(a + i) % 4] - (m[0] + m[2]) / 2f).let { v -> v / maxOf(1f, v.getDistance()) } * (17 * u), u, RED, 13f) } }
            if (stage.depth >= 3) letter(set, plot, ps, u, size = 14f, out = 17f); for (p in m) drawCircle(RED, 5 * u, p); if (tied == null) for ((i, p) in o.withIndex()) { drawCircle(if (picked == i) Hue.leaf else PEN, (if (picked == i) 11 else 8) * u, p); drawCircle(Color.White, 3.4f * u, p) } }
        if (tied == null) for (i in 0..3) QuietSpot("Corner ${i + 1}", plot.at(ps[i])) { tap(i) } } }
