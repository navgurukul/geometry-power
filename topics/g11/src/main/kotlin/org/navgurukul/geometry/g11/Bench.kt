package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalRoomy
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Room
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Trail
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import kotlin.math.abs

/** The lantern maker's bench: blue painted planks, cream paper, two lacquered sticks, coloured lantern paper. */
internal object Wood {
    val plank = Color(0xFFB4DADC); val seam = Color(0xFF93C3C8); val knot = Color(0xFFA3CFD3); val ink = Color(0xFF1F2A44); val glow = Color(0xFF9C1231)
    val paper = Color(0xFFFFFAEC); val fibre = Color(0xFFE9DDBE); val edge = Color(0xFFD9CBA5); val thread = Color(0xFF28306E)
    val gold = Color(0xFFF2B32B); val goldLight = Color(0xFFFFE394); val goldDark = Color(0xFF9A6200); val red = Color(0xFFD6253C); val redLight = Color(0xFFFF9A9C); val redDark = Color(0xFF86101F)
    val sun = Color(0xFFFFCB57); val coral = Color(0xFFFF8F62); val main = Color(0xFFC11F3A); val cream = Color(0xFFFFFDF6)
}
/** Each name has its own paper. The name is always written on it too. */
internal val Kind.dye get() = when (this) { Kind.QUADRILATERAL -> Color(0xFF6F6257); Kind.TRAPEZIUM -> Color(0xFF0B7573); Kind.PARALLELOGRAM -> Color(0xFF2B59C3); Kind.KITE -> Color(0xFFB62F86); Kind.RHOMBUS -> Color(0xFFC23F22); Kind.RECTANGLE -> Color(0xFF257A38); else -> Color(0xFF6A35B5) }

internal fun DrawScope.planks() { drawRect(Wood.plank); val w = 88.dp.toPx(); var x = w * 0.55f; var i = 0
    while (x < size.width + w) { drawLine(Wood.seam, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx()); drawLine(Color.White.copy(alpha = 0.28f), Offset(x + 2.dp.toPx(), 0f), Offset(x + 2.dp.toPx(), size.height), 1.dp.toPx())
        for (k in 0..3) { val y = size.height * ((0.13f + 0.27f * k + 0.11f * i) % 1f); drawOval(Wood.knot, Offset(x - w * (0.3f + 0.12f * (k % 3)), y), Size(5.dp.toPx(), 26.dp.toPx())) }; x += w; i++ } }

/** Never gives back height it has taken, so that what lies next to it stays where it is. */
@Composable internal fun Modifier.kept(): Modifier { val most = remember { intArrayOf(0) }; return layout { m, c -> val p = m.measure(c.copy(minHeight = maxOf(c.minHeight, minOf(most[0], c.maxHeight)))); most[0] = p.height; layout(p.width, p.height) { p.place(0, 0) } } }
/**
 * A screen of this topic: words above, the work in the middle, what the thumb needs below. The words always have room for two lines and a quiet one, and [low] keeps room for the fullest
 * buttons that can come while a finger works, so that nothing slides under it. The middle is the kit's [Room], which shares out the height.
 */
@Composable internal fun Bay(task: String, under: String = "", ground: Color = Color.Transparent, ink: Color = Wood.ink, glow: Color = Wood.glow, low: Int = 70, pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(ground)) { val font = LocalDensity.current.fontScale; val roomy = ((maxHeight.value - 170 * (font - 1) - 230) / 480).coerceIn(0.62f, 1f)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp).kept().heightIn(min = (77 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp)) { Say(task, style = sans(19.sp, ink, FontWeight.SemiBold), glow = glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, ink.copy(alpha = 0.82f)), glow = glow) }
        Room(modifier = Modifier.weight(1f), ground = Color.Transparent, pad = { Column(Modifier.fillMaxWidth().heightIn(min = low.dp), Arrangement.spacedBy(10.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) }) { CompositionLocalProvider(LocalRoomy provides roomy) { content() } } } }
/** A screen on the bench. */
@Composable internal fun Benchtop(task: String, under: String = "", low: Int = 70, pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().drawBehind { planks() }) { Bay(task, under, low = low, pad = pad, content = content) }

/** A sheet of handmade paper lying on something. */
internal fun DrawScope.paper(color: Color = Wood.paper, round: Dp = 14.dp) { val r = CornerRadius(round.toPx()); drawRoundRect(Color(0xFF17405A).copy(alpha = 0.18f), Offset(0f, 4.dp.toPx()), size, r); drawRoundRect(color, cornerRadius = r)
    for (i in 0..15) { val a = Offset(size.width * ((i * 0.6180f + 0.07f) % 1f), size.height * ((i * 0.3813f + 0.05f) % 1f)); val d = Offset(14.dp.toPx() * (if (i % 2 == 0) 1 else -1), 9.dp.toPx() * ((i % 5) - 2) / 2f); if (a.x + d.x in 4f..size.width - 4 && a.y + d.y in 4f..size.height - 4) drawLine(Wood.fibre, a, a + d, 1.2.dp.toPx(), StrokeCap.Round) }
    drawRoundRect(Wood.edge, cornerRadius = r, style = Stroke(1.2.dp.toPx())) }
/** A few paths, used again and again: drawing takes a copy at once, so that none is made anew for each frame. Never keep one. */
private val PENS = Array(24) { Path() }
private var pen = 0
internal fun outline(ps: List<Offset>, close: Boolean = true) = PENS[pen++ % PENS.size].apply { rewind(); ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (close) close() }

/** A lacquered stick with a white band painted round its middle. [n] notches on each piece say which pieces are equal. */
internal fun DrawScope.stick(a: Offset, b: Offset, red: Boolean, notch: Offset? = null, n: Int = 0, wide: Dp = 10.dp, alpha: Float = 1f) { val w = wide.toPx(); val d = (b - a).let { it / it.getDistance().coerceAtLeast(1f) }; val u = Offset(-d.y, d.x); val m = (a + b) / 2f; val c = if (red) Wood.red else Wood.gold; val dark = if (red) Wood.redDark else Wood.goldDark; val light = if (red) Wood.redLight else Wood.goldLight
    drawLine(Color.Black.copy(alpha = 0.16f * alpha), a + Offset(1f, 5f), b + Offset(1f, 5f), w, StrokeCap.Round); drawLine(dark.copy(alpha = alpha), a, b, w, StrokeCap.Round); drawLine(c.copy(alpha = alpha), a, b, w * 0.78f, StrokeCap.Round); drawLine(light.copy(alpha = 0.85f * alpha), a - u * (w * 0.16f) + d * w, b - u * (w * 0.16f) - d * w, w * 0.16f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = alpha), m - d * (w * 0.45f), m + d * (w * 0.45f), w * 0.8f)
    if (notch != null && n > 0) for ((p, q) in listOf(a to notch, notch to b)) { val c0 = (p + q) / 2f; val h = w * 0.78f; repeat(n) { i -> val o = c0 + d * ((i - (n - 1) / 2f) * w * 0.55f); drawLine(dark.copy(alpha = alpha), o - u * h, o + u * h, w * 0.42f, StrokeCap.Round); drawLine(Color.White.copy(alpha = alpha), o - u * h * 0.9f, o + u * h * 0.9f, w * 0.22f, StrokeCap.Round) } } }

/** Lantern paper stretched from the crossing to each side: four pieces, pleated. */
internal fun DrawScope.panel(tips: List<Offset>, m: Offset, alpha: Float = 0.92f, a: Color = Wood.sun, b: Color = Wood.coral, ribs: Int = 4) { for (i in 0..3) { val p = tips[i]; val q = tips[(i + 1) % 4]; drawPath(outline(listOf(m, p, q)), (if (i % 2 == 0) a else b).copy(alpha = alpha)); for (k in 1..ribs) drawLine(Color.White.copy(alpha = 0.38f), m, p + (q - p) * (k / (ribs + 1f)), 1.2.dp.toPx()) } }

/** The schoolbook marks for what a shape keeps: chevrons on parallel sides, ticks on equal ones, squares in square corners. Only marks for promises in [show] are drawn. */
internal fun DrawScope.marks(plot: Plot, q: List<P>, bits: Int, show: Set<Mark> = Mark.entries.toSet(), small: Boolean = false, nook: Dp = if (small) 8.dp else 15.dp, fine: Boolean = false) {
    fun at(i: Int) = q[i % 4]
    val l = List(4) { at(it) far at(it + 1) }; val far = l.max()
    if (Mark.CORNERS in show) for (i in 0..3) if (abs((at(i + 3) - at(i)).unit dot (at(i + 1) - at(i)).unit) < 1e-5) corner(plot, at(i + 3), at(i), at(i + 1), Wood.thread, size = nook)
    if (Mark.EQUAL in show) { val groups = ArrayList<MutableList<Int>>(); for (i in 0..3) (groups.firstOrNull { abs(l[it[0]] - l[i]) < 1e-5 * far } ?: ArrayList<Int>().also { groups += it }) += i; groups.filter { it.size > 1 }.forEachIndexed { n, g -> for (i in g) if (fine) short(plot, at(i), at(i + 1), n + 1) else ticks(plot, at(i), at(i + 1), n + 1, Color(0xFFB0124A), at = if (Mark.ARROWS in show && bits keeps Vow.ONE_PARALLEL) 0.34 else 0.5) } }
    if (Mark.ARROWS in show) { var n = 0; for (i in 0..1) if (abs((at(i + 1) - at(i)).unit cross (at(i + 3) - at(i + 2)).unit) < 1e-5) { n++; for (j in listOf(i, i + 2)) arrows(plot, at(j), at(j + 1), n, Wood.thread, at = if (Mark.EQUAL in show && (bits keeps Vow.ONE_OPPOSITE || bits keeps Vow.NEIGHBOURS)) 0.64 else 0.5) } } }
internal enum class Mark { ARROWS, EQUAL, CORNERS }
/** Ticks for a figure no bigger than a thumb, where the usual ones would hide its sides. */
private fun DrawScope.short(plot: Plot, a: P, b: P, n: Int) { val s = plot.at(a); val e = plot.at(b); val d = (e - s) / (e - s).getDistance().coerceAtLeast(1f); val u = Offset(-d.y, d.x) * 4.2.dp.toPx(); val c = (s + e) / 2f; repeat(n) { i -> val m = c + d * ((i - (n - 1) / 2f) * 4.dp.toPx()); drawLine(Color(0xFFB0124A), m - u, m + u, 1.8.dp.toPx(), StrokeCap.Round) } }

/** The two sticks as they lie now, and what moves them when no finger does. */
internal class Hands(start: Sticks, private val still: Boolean, private val scope: CoroutineScope) { var now by mutableStateOf(start); private var job: Job? = null; var moving by mutableStateOf(false); private set
    fun stop() { job?.cancel(); job = null; moving = false }
    /** Goes there smoothly, and ends exactly there. */
    fun go(to: Sticks, ms: Int = 420, then: () -> Unit = {}) { stop(); if (still) { now = to; then(); return }
        val from = now; moving = true; job = scope.launch { Animatable(0f).animateTo(1f, tween(ms, easing = FastOutSlowInEasing)) { val t = value.toDouble(); fun f(a: Double, b: Double) = a + (b - a) * t
            now = if (value >= 1f) to else Sticks(from.long, f(from.reach, to.reach), f(from.turn, to.turn), f(from.gold, to.gold), f(from.red, to.red)) }; now = to; moving = false; then() } }
    fun settle(then: () -> Unit = {}) = now.settled().let { if (it == now) then() else go(it, 200, then) } }
@Composable internal fun rememberHands(start: Sticks): Hands { val still = LocalStill.current; val scope = rememberCoroutineScope(); return remember { Hands(start, still, scope) } }

/** Everything on the sheet: prints of earlier threads, paper, thread, marks and sticks. [lines] from 0 to 1 turns the sticks into two thin lines. */
internal fun DrawScope.sticksOn(plot: Plot, s: Sticks, slope: Double, prints: List<List<P>> = emptyList(), thread: Float = 1f, marks: Boolean = true, lines: Float = 0f, pop: Float = 1f, free: Boolean = false, pinned: Boolean = true, only: Set<Mark> = Mark.entries.toSet()) {
    fun put(p: P) = spin(p, P.O, slope)
    val q = s.tips.map(::put); val o = q.map(plot::at); val m = plot.at(put(s.bead))
    for (g in prints) drawPath(outline(g.map { plot.at(put(it)) }), Wood.thread.copy(alpha = 0.16f), style = Stroke(1.6.dp.toPx()))
    if (thread > 0f) { drawPath(outline(o.map { it + Offset(2f, 9f) }), Color(0xFF4A3B12).copy(alpha = 0.13f)); panel(o, m, 0.92f - 0.35f * lines) }
    if (marks && thread >= 1f) marks(plot, q, vows(q, 1e-7), only)
    if (thread > 0f) { val w = 3.2.dp.toPx(); val all = o + o[0]; val long = (0..3).map { (all[it + 1] - all[it]).getDistance() }; var left = long.sum() * thread
        for (i in 0..3) { if (left <= 0f) break; val k = (left / long[i]).coerceAtMost(1f); drawLine(Wood.thread, all[i], all[i] + (all[i + 1] - all[i]) * k, w, StrokeCap.Round); left -= long[i] } }
    if (lines > 0f) { for ((a, b) in listOf(0 to 2, 1 to 3)) drawLine(Wood.ink.copy(alpha = lines), o[a], o[b], 2.4.dp.toPx(), StrokeCap.Round) }
    val a = 1f - lines; if (a > 0.02f) { val even = s.halved && s.same; stick(o[0], o[2], false, m.takeIf { s.gold == 0.5 }, 1, alpha = a); if (pinned) for (e in listOf(o[0], o[2])) { drawCircle(Color(0xFF5B6275).copy(alpha = a), 4.5.dp.toPx(), e); drawCircle(Color.White.copy(alpha = 0.8f * a), 1.4.dp.toPx(), e - Offset(1.4f, 1.4f).times(density)) }
        stick(o[1], o[3], true, m.takeIf { s.red == 0.5 }, if (even) 1 else 2, alpha = a) }
    if (s.squareOn) { val u = put(P(1.0, 0.0)) ; val g = plot.back(m); corner(plot, g + u * 30.0, g, g + u.left * 30.0, if (lines > 0.5f) Wood.ink else Color.White, size = 17.dp, fill = false) }
    val c = 9.dp.toPx(); if (a > 0.02f) { if (pop > 0f && pop < 1f) drawCircle(Color.White.copy(alpha = 1 - pop), c * (1 + 4 * pop), m, style = Stroke(3.dp.toPx())); if (free) drawCircle(Color.White.copy(alpha = 0.45f), 21.dp.toPx(), m)
        drawCircle(Color.Black.copy(alpha = 0.18f * a), c, m + Offset(1f, 5f)); drawCircle(Color(0xFF6B4A1F).copy(alpha = a), c + 1.5.dp.toPx(), m); drawCircle(Color(0xFFFFF3D6).copy(alpha = a), c, m); drawCircle(Color(0xFF6B4A1F).copy(alpha = a), 2.6.dp.toPx(), m) }
}
internal fun DrawScope.cap(o: Offset, held: Float, breath: Float) { drawCircle(Wood.red.copy(alpha = 0.20f), (18 + 9 * held + 5 * breath).dp.toPx(), o); drawCircle(Color.White, 12.5.dp.toPx(), o); drawCircle(Wood.red, 10.dp.toPx(), o); drawCircle(Wood.redLight, 3.dp.toPx(), o - Offset(3.dp.toPx(), 3.dp.toPx())) }

private enum class Grab { UP, DOWN, BEAD }
/** Two sticks on a sheet of paper, to pull about. [pulls] says what a finger may change now. [onRest] comes after a finger lets go and all has clicked. */
@Composable internal fun StickTable(hands: Hands, pulls: Set<Pull>, modifier: Modifier, slope: Double = 0.0, prints: List<List<P>> = emptyList(), thread: Float = 1f, marks: Boolean = true, only: Set<Mark> = Mark.entries.toSet(), lines: Float = 0f, says: String = "Two crossed sticks with a thread round their tips", onMove: () -> Unit = {}, onRest: () -> Unit = {}, onTrail: (Trail) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}) = BoxWithConstraints(modifier) {
    val trail = remember { ArrayList<Triple<Long, Float, Float>>() }; fun mark(o: Offset, d: Float) { if (trail.size < 3000) trail += Triple(System.nanoTime() / 1_000_000, o.x / d, o.y / d) }
    val d = LocalDensity.current; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(box) { Plot.fit(ROOM, box, 0f) }; val still = LocalStill.current
    var held by remember { mutableStateOf<Grab?>(null) }; var shift by remember { mutableStateOf(P.O) }; val buzz = rememberBuzz(); val sound = LocalSounds.current; val s = hands.now; var touched by remember { mutableStateOf(false) }
    val tips = setOf(Pull.TURN, Pull.STRETCH, Pull.RED).any { it in pulls }; val slides = Pull.GOLD in pulls; val grown by animateFloatAsState(if (held == Grab.UP || held == Grab.DOWN) 1f else 0f, label = "held")
    // A click for every promise that catches: heard, felt and seen.
    val clicks = listOf(s.squareOn, s.same, s.halved, s.parallel); val pop = remember { Animatable(1f) }; var were by remember { mutableStateOf(clicks) }
    LaunchedEffect(clicks) { val fresh = clicks.zip(were).any { (n, w) -> n && !w }; were = clicks; if (fresh) { buzz(); sound.note(if (s.squareOn && s.same) 784.0 else if (s.same) 659.3 else 523.3, 220, 0.24f); if (!still) { pop.snapTo(0f); pop.animateTo(1f, tween(480)) } } }
    fun plane(o: Offset) = spin(plot.back(o), P.O, -slope)
    fun spot(g: Grab) = hands.now.let { if (g == Grab.BEAD) it.bead else it.tips[if (g == Grab.UP) 3 else 1] }
    fun drag(to: P) { val n = hands.now; val g = held ?: return
        val next = if (g == Grab.BEAD) { val x = to.x / n.long + 0.5; n.copy(gold = if (abs(x - 0.5) * n.long < 5) 0.5 else x) } else { val v = (to - n.bead) * (if (g == Grab.UP) 1.0 else -1.0); val dir = norm(v.dir); var t = n.turn
            if (Pull.TURN in pulls) { t = if (dir > 270) 0.0 else minOf(dir, 180.0); if (abs(t - 90) < 3) t = 90.0 }
            val r = (v dot P.polar(1.0, t.coerceIn(Sticks.LEAST, 180 - Sticks.LEAST))).coerceAtLeast(1.0)
            if (Pull.STRETCH in pulls) n.copy(turn = t, reach = (2 * r).let { if (abs(it - n.long) < 6) n.long else it }) else if (Pull.RED in pulls) { val f = r / n.reach; val red = if (g == Grab.UP) 1 - f else f; n.copy(turn = t, red = if (abs(red - 0.5) * n.reach < 5) 0.5 else red) } else n.copy(turn = t) }
        val kept = next.held(); if (kept != n) { hands.now = kept; onMove() } }
    val hello by androidx.compose.runtime.produceState(0f, pulls) { if (still || pulls.isEmpty()) return@produceState; val a = Animatable(0f); repeat(4) { if (touched) return@repeat; a.animateTo(1f, tween(620)) { this@produceState.value = this.value }; a.animateTo(0f, tween(620)) { this@produceState.value = this.value } } }
    Canvas(Modifier.fillMaxSize().testTag("sticks").semantics { contentDescription = says }.finger(
        onDown = { at -> val near = (if (tips) listOf(Grab.UP, Grab.DOWN) else emptyList()) + (if (slides) listOf(Grab.BEAD) else emptyList()); val hit = near.map { it to (plot.at(spin(spot(it), P.O, slope)) - at).getDistance() }.filter { it.second < with(d) { 38.dp.toPx() } }.minByOrNull { it.second }?.first
            if (hit != null) { hands.stop(); held = hit; touched = true; trail.clear(); mark(at, d.density); shift = spot(hit) - plane(at) }; hit != null },
        onMove = { at, _ -> mark(at, d.density); drag(plane(at) + shift) },
        onUp = { _, tapped -> held = null; if (!tapped) onTrail(trail.toList()); if (!tapped) hands.settle(onRest) else hands.settle() })) {
        paper(); sticksOn(plot, s, slope, prints, thread, marks, lines, pop.value, slides); val o = s.tips.map { plot.at(spin(it, P.O, slope)) }
        if (tips && lines < 0.5f) for (i in listOf(1, 3)) cap(o[i], grown, hello) else if (lines < 0.5f) for (i in listOf(1, 3)) drawCircle(Wood.redDark, 6.5.dp.toPx(), o[i])
        if (slides && lines < 0.5f) { val u = plot.at(spin(s.bead + P(1.0, 0.0), P.O, slope)) - plot.at(spin(s.bead, P.O, slope)); val e = u / u.getDistance(); val m = plot.at(spin(s.bead, P.O, slope)); val v = Offset(-e.y, e.x); for (k in listOf(-1f, 1f)) { val t = m + e * (k * (26 + 4 * hello).dp.toPx()); val z = 6.dp.toPx(); drawPath(outline(listOf(t - e * (k * z) + v * z, t, t - e * (k * z) - v * z), false), Wood.ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
        over(plot) }
}
/** The bit of plane a sheet shows: a stick's middle at zero, and room for a cap all round. */
internal val ROOM = Span(P(-160, -160), P(160, 160))

// ---- Name streamers ----

/** Paper streamers with the names a shape has earned. Every name has its own place, so one that joins or falls is seen to do so. With [onTap] all of [offered] lie there to be tapped, and [names] are the chosen ones. */
@Composable internal fun Streamers(names: Set<Kind>, modifier: Modifier = Modifier, offered: List<Kind> = NAMES, note: String = "", onTap: ((Kind) -> Unit)? = null, glow: Set<Kind> = emptySet()) { val wide = if (LocalDensity.current.fontScale > 1.12f) 2 else 3; val w = remember(offered, wide) { widths(offered, wide) }
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { offered.chunked(wide).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        for ((i, k) in row.withIndex()) Streamer(k, k in names, Modifier.weight(w[i]), k in glow, if (onTap == null) null else { { onTap(k) } })
        if (row.size < wide) { if (note.isNotEmpty()) T(note, sans(15.sp, Wood.ink, FontWeight.SemiBold, TextAlign.Center), Modifier.weight(w.drop(row.size).sum())) else Box(Modifier.weight(w.drop(row.size).sum())) } } } } }
/** A column is as wide as its longest name asks for, so that 'parallelogram' never runs over the edge of its paper. */
private fun widths(offered: List<Kind>, wide: Int) = List(wide) { c -> if (wide == 2) 1f else 4f + maxOf(7, offered.filterIndexed { i, _ -> i % wide == c }.maxOfOrNull { it.say.length } ?: 0) }
@Composable private fun Streamer(k: Kind, on: Boolean, modifier: Modifier, glow: Boolean, onTap: (() -> Unit)?) { val still = LocalStill.current; val t by animateFloatAsState(if (on) 1f else 0f, if (still) androidx.compose.animation.core.snap() else if (on) spring(0.62f, 260f) else tween(700), label = "streamer"); val tap = onTap != null; val g by animateFloatAsState(if (glow) 1f else 0f, label = "glow")
    val lie = if (tap) 1f else t
    Box(modifier.height(if (tap) 48.dp else 30.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.25f)).let { if (tap) it.semantics { contentDescription = k.say + if (on) ", chosen" else "" }.clickable(remember { MutableInteractionSource() }, null) { onTap!!() } else it }.drawBehind { if (!tap) { val c = Offset(5.dp.toPx(), size.height / 2); drawCircle(Wood.seam, 4.dp.toPx(), c); drawCircle(Color.White, 1.8.dp.toPx(), c) } }, Alignment.Center) {
        if (lie > 0.01f) Box(Modifier.fillMaxSize().graphicsLayer { if (!on && !tap) { translationY = (1 - t) * 90.dp.toPx(); rotationZ = (1 - t) * 24; alpha = t }; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }.drawBehind { ribbon(k, if (tap) 1f else if (on) t else 1f, if (tap && !on) 0.0f else 1f, g) }, Alignment.Center) {
            T(k.say, sans(14.sp, if (tap && !on) k.dye else Color.White, FontWeight.Bold, TextAlign.Center), Modifier.padding(end = 8.dp).graphicsLayer { alpha = if (tap || !on) 1f else ((t - 0.5f) * 2).coerceIn(0f, 1f) }) } } }
/** A strip of paper with a swallow tail. */
private fun DrawScope.ribbon(k: Kind, long: Float, full: Float, glow: Float) { val i = 2.dp.toPx(); val w = (size.width - 2 * i) * long.coerceIn(0f, 1.05f); val h = size.height - 2 * i; val n = minOf(h * 0.32f, 9.dp.toPx()); if (w < n) return
    val p = Path().apply { moveTo(i, i); lineTo(i + w, i); lineTo(i + w - n, i + h / 2); lineTo(i + w, i + h); lineTo(i, i + h); close() }
    if (glow > 0f) drawPath(p, Color.White.copy(alpha = glow), style = Stroke(9.dp.toPx(), join = StrokeJoin.Round)); drawPath(Path().apply { addPath(p, Offset(0f, 2.dp.toPx())) }, Color(0xFF17405A).copy(alpha = 0.20f)); drawPath(p, if (full > 0.5f) k.dye else Wood.cream); drawPath(p, k.dye, style = Stroke((if (full > 0.5f) 1f else 2f).dp.toPx(), join = StrokeJoin.Round))
    if (full > 0.5f) { drawLine(Color.White.copy(alpha = 0.35f), Offset(i + 5.dp.toPx(), i + 3.5.dp.toPx()), Offset(i + w - n * 1.1f, i + 3.5.dp.toPx()), 1.2.dp.toPx()); drawLine(Color.White.copy(alpha = 0.35f), Offset(i + 5.dp.toPx(), i + h - 3.5.dp.toPx()), Offset(i + w - n * 1.1f, i + h - 3.5.dp.toPx()), 1.2.dp.toPx()) } }

// ---- Buttons in the look of a place ----

/** A small key that does one thing to the scene. */
@Composable internal fun Key(text: String, says: String, modifier: Modifier = Modifier, enabled: Boolean = true, ink: Color = Wood.ink, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 48.dp).semantics { contentDescription = says }, color = Wood.cream.copy(alpha = if (enabled) 1f else 0.5f), shape = RoundedCornerShape(16.dp), border = ink.copy(alpha = 0.16f), enabled = enabled) { T(text, sans(16.sp, ink.copy(alpha = if (enabled) 1f else 0.4f), FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) }
/** An answer to tap. */
@Composable internal fun Pick(text: String, modifier: Modifier = Modifier, on: Boolean = false, ink: Color = Wood.ink, wash: Color = Color(0xFFFFE7A8), onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 52.dp), color = if (on) wash else Wood.cream, shape = RoundedCornerShape(18.dp), border = if (on) ink else ink.copy(alpha = 0.18f), borderWidth = if (on) 2.dp else 1.dp) { org.navgurukul.geometry.kit.Say(text, Modifier.padding(horizontal = 13.dp, vertical = 11.dp), sans(17.sp, ink, FontWeight.SemiBold, TextAlign.Center), ink) }
/** Side by side, and on to a next row when the letters are large. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable internal fun Side(modifier: Modifier = Modifier, content: @Composable () -> Unit) = androidx.compose.foundation.layout.FlowRow(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }
/** Many short answers, two to a row, each as high as a finger. A chosen one has a dark edge; those in [off] cannot be tapped. */
@Composable internal fun Pairs(texts: List<String>, on: Set<Int> = emptySet(), off: Set<Int> = emptySet(), ink: Color = Wood.ink, wash: Color = Color(0xFFFFE08A), says: (Int) -> String = { texts[it] + if (it in on) ", chosen" else "" }, onTap: (Int) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { texts.indices.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) { for (i in row) { val y = i in on; val z = i in off
    Press({ onTap(i) }, Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = says(i) }, color = if (y) wash else Wood.cream.copy(alpha = if (z) 0.35f else 1f), shape = RoundedCornerShape(14.dp), border = if (y) ink else ink.copy(alpha = 0.16f), borderWidth = if (y) 2.5.dp else 1.dp, enabled = !z) { T(texts[i], sans(15.sp, if (z) Wood.cream else ink, FontWeight.SemiBold, TextAlign.Center), Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) } }
    if (row.size == 1 && texts.size > 1) Box(Modifier.weight(1f)) } } }
/** A sheet or a board as wide as the screen: low where names and keys need the room, and up to square, or a little more, where there is some. */
@Composable internal fun Modifier.sheet(most: Float = 2.2f) = this.tall(165, most).fillMaxWidth()
/** The back of a sheet of paper behind words. */
internal fun Modifier.drawPaper() = this.drawBehind { paper() }.padding(horizontal = 18.dp, vertical = 16.dp)
