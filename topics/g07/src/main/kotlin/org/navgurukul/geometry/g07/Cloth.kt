package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.geo
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

/** The tailor's table: bottle-green cloth, tailor's chalk. Or the paper of the bench, for a question alone. */
internal enum class Stuff(val ground: Color, val base: Color, val given: Color, val made: Color, val line: Color, val gap: Color, val track: Color) {
    CLOTH(Color(0xFFF3EBDD), Color(0xFF1F5A48), Color(0xFF2F7A62), Color(0xFF3A8B70), Color(0xFFFFF6DC), Color(0xFFFF9F4A), Color(0xFFFFE08A)),
    PAPER(Cut.ground, Cut.sheet, Color(0xFFBFD4FB), Color(0xFFDCE8FD), Cut.blueDeep, Color(0xFFE05A00), Cut.line) }

private val WRONG = Color(0xFFB02A00); private val DARK = Color(0xFF26352F)
/**
 * Cloth with a fold in it, half a figure on one side, and the corners the learner lays on the other. [folded] swings the given half over. Folded and [judged],
 * one corner that does not match is explained at a time: from where it was laid to where it printed, straight across the fold. [guides] are corners whose way across is drawn, but not how far; [again] is the one that a tap lays anew.
 */
@Composable internal fun Twins7(fig: HalfFig, pins: List<P>, stuff: Stuff, folded: () -> Float, grid: Boolean, modifier: Modifier = Modifier, stroke: List<P> = emptyList(), hand: Boolean = false, live: Boolean = true, judged: Boolean = false, right: Boolean = false, guides: List<Int> = emptyList(), slack: Double = 0.3, again: Int? = null, onPin: (Int, P) -> Unit = { _, _ -> }, onStroke: (List<P>) -> Unit = {}) {
    val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }; var held by remember { mutableIntStateOf(-1) }; val draft = remember { mutableStateListOf<P>() }; val pa = remember { Path() }; val pb = remember { Path() }; val set = rememberGeo(); val buzz = rememberBuzz(); val n = fig.loose.size; var grab by remember { mutableStateOf(Offset.Zero) }
    fun plot(s: Size) = Plot.fit(Span(P(-4.55, -4.55), P(4.55, 4.55)), s, 4 * dp)
     fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
    fun near(o: Offset): P { val q = plot().back(o); return if (grid) P(q.x.roundToInt().coerceIn(-4, 4), q.y.roundToInt().coerceIn(-4, 4)) else P(q.x.coerceIn(-4.4, 4.4), q.y.coerceIn(-4.4, 4.4)) }
    fun put(at: P) { val i = if (pins.size < n) pins.size else again ?: return; buzz(); onPin(i, at) }
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("cloth").semantics { contentDescription = "Half a figure beside a fold. ${pins.size} of $n corners laid on the other side" + (if (judged && !right && !hand && pins.size == n && folded() > 0.99f) ". Not matching: corner ${fig.twin.indices.filter { pins[it] far fig.twin[it] > slack }.joinToString(", ") { "${it + 1}" }}" else "") }.finger(
            onDown = { at -> if (!live) return@finger false; if (hand) { draft.clear(); draft += plot().back(at); return@finger true }; val p = plot(); held = pins.indices.minByOrNull { (p.at(pins[it]) - at).getDistance() }?.takeIf { (p.at(pins[it]) - at).getDistance() < 24 * dp } ?: -1; grab = if (held < 0) Offset.Zero else at - p.at(pins[held]); if (held < 0 && (pins.size < n || again != null)) { val i = if (pins.size < n) pins.size else again!!; put(near(at)); held = i }; true },
            onMove = { at, _ -> if (hand) draft += plot().back(at) else if (held >= 0) near(at - grab).let { if (held < pins.size && it != pins[held]) { if (grid) buzz(); onPin(held, it) } } },
            onUp = { _, _ -> held = -1; if (hand) { val s = thin(draft.toList(), 0.06); draft.clear(); if (s.size > 5) onStroke(s) } })) {
            val round = CornerRadius(16 * density); if (stuff == Stuff.CLOTH) drawRoundRect(stuff.base, cornerRadius = round) else bench(); val p = plot(size); val t = folded(); val ink = stuff.line; val flat = judged && t > 0.99f; val off = if (flat && !right && !hand && pins.size == n) fig.twin.indices.filter { pins[it] far fig.twin[it] > slack } else emptyList()
            if (stuff == Stuff.CLOTH) { var y = 3 * density; while (y < size.height) { drawLine(Color.White.copy(alpha = 0.045f), Offset(6 * density, y), Offset(size.width - 6 * density, y), 1.2f * density); y += 5 * density }; drawRoundRect(Color(0xFFE2B94F), Offset(7 * density, 7 * density), Size(size.width - 14 * density, size.height - 14 * density), CornerRadius(11 * density), style = Stroke(2.2f * density)) }
            if (grid) for (x in -4..4) for (y in -4..4) drawCircle(ink.copy(alpha = if (stuff == Stuff.CLOTH) 0.5f else 0.35f), 1.9f * density, p.at(P(x, y)))
            val u = (fig.b - fig.a).unit; val e = 12 * density; clipRect(e, e, size.width - e, size.height - e) { drawLine(ink.copy(alpha = 0.95f), p.at(fig.a - u * 20.0), p.at(fig.b + u * 20.0), 2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9 * density, 7 * density))) }
            fun Path.lay(ps: List<P>, close: Boolean, move: (P) -> P = { it }): Path { rewind(); ps.forEachIndexed { i, q -> val o = p.at(move(q)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (close) close(); return this }
            val pen = Stroke(3 * density, cap = StrokeCap.Round, join = StrokeJoin.Round); val faint = Stroke(2.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * density, 6 * density)))
            // The half that was given stays marked where it was, and swings over the fold.
            pa.lay(fig.outline, true); drawPath(pa, stuff.given.copy(alpha = if (t > 0) 0.35f else 1f)); pa.lay(fig.outline, false); drawPath(pa, ink.copy(alpha = if (t > 0) 0.45f else 1f), style = pen)
            val mine = if (hand) stroke.ifEmpty { draft } else listOf(fig.a) + pins + (if (pins.size == n) listOf(fig.b) else emptyList()); if (mine.size > 1 && off.size < 2) { if (pins.size == n && !hand) { pb.lay(mine, true); drawPath(pb, stuff.made) }; pb.lay(mine, false); drawPath(pb, ink, style = if (hand || pins.size == n) pen else faint) }
            // The way each of these corners goes: square-on over the fold, and on to the edge.
            if (t == 0f) clipRect(e, e, size.width - e, size.height - e) { for (i in guides) { val s = p.at(fig.loose[i]); val f = p.at(foot(fig.loose[i], fig.a, fig.b)); drawLine(ink.copy(alpha = 0.8f), s, f + (f - s).unit() * size.maxDimension * 2f, 1.8f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * density, 5 * density))) } }
            if (t > 0.001f) { val k = cos(PI * t); fun over(q: P): P { val f = foot(q, fig.a, fig.b); return f + (q - f) * k }; pa.lay(fig.outline, true, ::over); drawPath(pa, stuff.given.copy(alpha = 0.78f)); drawPath(pa, ink, style = Stroke(2 * density, join = StrokeJoin.Round))
                if (off.size == 1) { pb.lay(mine, true); val glow = stuff.gap.copy(alpha = 0.8f); clipPath(pa, ClipOp.Difference) { drawPath(pb, glow) }; clipPath(pb, ClipOp.Difference) { drawPath(pa, glow) }; pa.lay(fig.outline, true, ::over); drawPath(pa, ink, style = Stroke(2 * density, join = StrokeJoin.Round)) }
                if (off.size > 1) { pb.lay(mine, false); drawPath(pb, stuff.gap, style = faint) }
                if (flat && hand) { pb.lay(mine, false); drawPath(pb, if (right) ink else stuff.gap, style = if (right) pen else faint) } }
            for ((i, q) in fig.loose.withIndex()) { val now = live && !hand && i == pins.size; if (now) drawCircle(stuff.gap.copy(alpha = 0.35f), 19 * density, p.at(q)); if (!hand) badge(set, "${i + 1}", p.at(q), fill = if (now) Color(0xFFFFB96F) else Color.White, ink = DARK, r = 10.dp) }
            if (!hand) for ((i, q) in pins.withIndex()) if (i in off && i != off[0]) { drawCircle(Color.White, 6 * density, p.at(q)); drawCircle(stuff.gap, 4 * density, p.at(q)) } else if (i !in off) badge(set, "${i + 1}", p.at(q), fill = if (held == i) Color(0xFFFFB96F) else Color(0xFFFFF6DC), ink = DARK, r = 10.dp)
            off.firstOrNull()?.let { i -> val s = p.at(fig.loose[i]); val e2 = p.at(fig.twin[i]); val f = (s + e2) / 2f; val d = (e2 - s).unit(); val v = Offset(-d.y, d.x); val k = 7 * density; val from = p.at(pins[i])
                // Straight across, as far on this side as on that.
                drawLine(stuff.track, s + d * (10 * density), e2, 2 * density); for (m in listOf((s + f) / 2f, (f + e2) / 2f)) drawLine(stuff.track, m - v * k, m + v * k, 3 * density, StrokeCap.Round); drawLine(stuff.track, f + d * k, f + d * k + v * k, 1.8f * density); drawLine(stuff.track, f + v * k, f + d * k + v * k, 1.8f * density)
                val long = (e2 - from).getDistance(); val w = (e2 - from).unit(); val x = Offset(-w.y, w.x); val tip = e2 - w * (if (long > 40 * density) 12 * density else 3 * density); val h = 9 * density
                for ((c, wide) in listOf(Color.White to 7f, WRONG to 3.2f)) { drawLine(c, from, tip, wide * density, StrokeCap.Round); for (z in listOf(-1f, 1f)) drawLine(c, tip, tip - w * h + x * (z * h * 0.62f), wide * density, StrokeCap.Round) }
                if (long > 40 * density) badge(set, "${i + 1}", e2, fill = Color.White, ink = WRONG, r = 10.dp); badge(set, "${i + 1}", from, fill = Color(0xFFFFB96F), ink = DARK, r = 10.dp) } }
        if (box != IntSize.Zero && live && !hand && (pins.size < n || again != null)) { val p = plot(); if (grid) for (x in -4..4) for (y in -4..4) QuietSpot("spot $x, $y", p.at(P(x, y)), 34.dp) { put(P(x, y)) } else for (x in -8..8) for (y in -8..8) QuietSpot("spot ${x / 2.0}, ${y / 2.0}", p.at(P(x / 2.0, y / 2.0)), 18.dp) { put(P(x / 2.0, y / 2.0)) } } } }

/** Whether a finger's line keeps within [slack] of the way through [corners], and passes every one of them. */
internal fun follows(line: List<P>, corners: List<P>, slack: Double): Boolean = line.all { p -> corners.zipWithNext().minOf { (a, b) -> gapToPiece(p, a, b) } <= slack * 1.15 } && corners.all { c -> line.zipWithNext().minOf { (a, b) -> gapToPiece(c, a, b) } <= slack * 1.15 }

/** What the learner has made of [p] so far, handed in once. */
private class Try7(val p: OtherHalf, val slack: Double) { val pins = mutableStateListOf<P>(); var line by mutableStateOf<List<P>>(emptyList())
    val full get() = if (p.hand) line.isNotEmpty() else pins.size == p.fig.loose.size
    val right get() = if (p.hand) line.size > 1 && follows(line, listOf(p.fig.a) + p.fig.twin + p.fig.b, slack) else p.fig.twin.indices.all { it < pins.size && pins[it] far p.fig.twin[it] <= slack } || p.right(pins, slack)
    /** The corner that lies furthest from its twin, and by how much: without dots nobody hits it exactly. */
    val off get() = p.fig.twin.indices.filter { it < pins.size }.map { it to (pins[it] far p.fig.twin[it]) }.maxByOrNull { it.second }
    val exact get() = p.grid || !p.hand && (off?.second ?: 0.0) < 0.2
    val spun get() = if (p.hand) follows(line, listOf(p.fig.a) + p.fig.spun.reversed() + p.fig.b, slack) || follows(line, listOf(p.fig.a) + p.fig.spun + p.fig.b, slack) else p.halfTurned(pins, slack)
    fun tell(stage: Stage) { if (!p.hand && p.right(pins, slack)) { val left = pins.toMutableList(); val sorted = p.fig.twin.map { q -> left.minBy { it far q }.also { left.remove(it) } }; pins.clear(); pins += sorted } // laid in another order: just as true
        val given = if (right) p.answer else if (spun) write(p.fig.spun) else if (p.hand) "another line" else write(pins)
        if (!p.grid) { val (a, b) = p.fig.a to p.fig.b; val far = p.fig.loose.maxOf { it far foot(it, a, b) }; val mine = if (p.hand) line.maxOf { it far foot(it, a, b) } else pins.maxOf { it far foot(it, a, b) }; stage.estimated(Sense.LENGTH, mine, far) }
        stage.answered(p, given, correct = right, guess = 0.01, look = Look.of(p.fig.whole), stage = 2, turned = p.fig.slant) } }
private fun room(stage: Stage, p: OtherHalf) = if (p.grid) 0.1 else max(0.5, stage.slack(Sense.LENGTH, p.fig.loose.maxOf { it far foot(it, p.fig.a, p.fig.b) }))

/** Which corners do not lie on their twins. */
private fun Try7.wrong() = if (right) emptyList() else p.fig.twin.indices.filter { it < pins.size && pins[it] far p.fig.twin[it] > slack }

/** One question: lay the other half, then fold and see. */
@Composable internal fun HalfAsk(stage: Stage, p: OtherHalf, button: String, after: () -> Unit) { val t = remember(p) { Try7(p, room(stage, p)) }; var done by remember(p) { mutableStateOf(false) }; val fold = remember(p) { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current; val over by remember(p) { derivedStateOf { fold.value > 0.99f } }; val end = done && over
    LaunchedEffect(done) { if (done) { if (still) fold.snapTo(1f) else fold.animateTo(1f, tween(1000)) } }
    BenchRoom(if (!done) (if (p.hand) "Draw the other half, so that the 'fold' makes them match." else "Finish it, so that the 'fold' makes both halves match.") else if (!end) "Fold it." else if (t.right) (if (t.exact) "It matches. Every corner lands on its twin." else if (p.hand) "Near enough: your line keeps close to the print." else "Near enough: corner ${t.off!!.first + 1} is the furthest off.") else if (t.spun) "That is a half turn. A 'fold' carries each corner straight across." else if (p.hand) "Folded, it prints somewhere else." else "Corner ${t.wrong()[0] + 1} prints at the tip of the arrow, not where you laid it.",
        if (!done) (if (p.hand) "One line, from end to end of the fold." else if (p.grid || t.pins.isNotEmpty()) "Tap where corner ${(t.pins.size + 1).coerceAtMost(p.fig.loose.size)} lands." else "No dots now: judge by eye.") else if (end && !t.right && !t.spun) "Straight across the fold, and just as far." else "", hands = bothHigh(),
        pad = { if (done) MainButton(button, after, enabled = end) else { if (t.full || t.pins.isNotEmpty()) QuietButton("Rub it out", { t.pins.clear(); t.line = emptyList() }); MainButton("Fold it", { done = true; if (t.right) sound.good(); t.tell(stage) }, enabled = t.full) } }) {
        Twins7(p.fig, t.pins, Stuff.PAPER, { fold.value }, p.grid, Modifier.square(), t.line, p.hand, live = !done, judged = done, right = done && t.right, slack = t.slack, onPin = { i, q -> if (i < t.pins.size) t.pins[i] = q else t.pins += q }, onStroke = { t.line = it }) } }

// ---- "Half a kurta" ----

/** The pieces of a kurta, each with half of its cutting line. Upright; the cloth turns them. */
private val POCKET = HalfFig(P(0, 3), P(0, -3), listOf(P(3, 3), P(3, -1)))
private val COLLAR = HalfFig(P(-3, -3), P(3, 3), listOf(P(0, -3), P(1, -1), P(4, 0)))
private val KURTA = HalfFig(P(0, 2.3), P(0, -3.6), listOf(P(1.0, 3.5), P(2.6, 2.9), P(1.7, 1.1), P(2.4, -3.6)))
@Composable internal fun HalfKurta(stage: Stage) { val deep = stage.depth > 1; var round by remember { mutableIntStateOf(0) }; val who = remember { stage.scene(Life.BUILD, Life.ART, Life.SHOP).who }; val lean = remember { stage.rng.nextInt(24, 34) * (if (stage.rng.nextBoolean()) 1.0 else -1.0) }; val flap = remember { FindFold.flap(stage.rng) }
    val kurta = remember { OtherHalf(KURTA.map { spin(it, P(0, -0.3), lean) }, grid = false) }
    when (if (deep) round + 10 else round) {
        0 -> key(0) { Tailor(stage, OtherHalf(POCKET), "$who has chalked half a pocket, up to the 'fold'.", "pocket") { round++ } }
        1 -> key(1) { Tailor(stage, OtherHalf(COLLAR), "Now half a collar, and the 'fold' is slanted.", "collar") { round++ } }
        10 -> FoldFind(stage, FindFold(flap.loose[0], flap.twin[0]), who) { round++ }
        11 -> key(11) { Tailor(stage, OtherHalf(flap), "The rest of a bag flap: corner 1 has printed already.", "flap", ready = 1) { round++ } }
        2, 12 -> key(2) { Tailor(stage, kurta, "The front of a kurta, with no dots to help.", "kurta") { round++ } }
        else -> { val p = remember { OtherHalf.deal(stage.rng, if (deep) 3 else 2, if (deep) 135 else 45) }; Question(stage, p, "Keep this") { stage.done(Keepsake("Each corner has a twin straight across the 'fold', just as far from it.", "same distance, square-on", "Chalk half a kurta up to the fold, cut both layers once, and open it out.")) } } } }

/** The way back, for whoever knows the way there: one corner and its print are given. Where was the fold? Lay it through two dots; then the cloth folds there. */
@Composable private fun FoldFind(stage: Stage, p: FindFold, who: String, after: () -> Unit) { val ends = remember { mutableStateListOf<P>() }; val fold = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = LocalDensity.current.density
    var box by remember { mutableStateOf(IntSize.Zero) }; var held by remember { mutableIntStateOf(-1) }; var older by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; val flat by remember { derivedStateOf { fold.value == 0f } }; val over by remember { derivedStateOf { fold.value > 0.99f } }; val path = remember { Path() }; val stuff = Stuff.CLOTH
    LaunchedEffect(Unit) { stage.asked() }; val laid = ends.size == 2; val ok = laid && p.right(ends[0], ends[1])
    fun plot(s: Size) = Plot.fit(Span(P(-4.55, -4.55), P(4.55, 4.55)), s, 4 * dp)
    fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
    fun near(o: Offset) = plot().back(o).let { P(it.x.roundToInt().coerceIn(-4, 4), it.y.roundToInt().coerceIn(-4, 4)) }
    /** A third tap moves the end that was laid first. */
    fun put(q: P) { if (!flat || ends.any { it.near(q, 0.1) }) return; buzz(); if (ends.size < 2) ends += q else { ends[older] = q; older = 1 - older } }
    fun swing(to: Float) { scope.launch { if (still) fold.snapTo(to) else fold.animateTo(to, tween(if (to > 0) 950 else 420)); if (to > 0) { if (ok) sound.good() else sound.thud() } } }
    fun hand() { if (tries++ == 0) stage.answered(p, p.write(ends[0], ends[1]), guess = 0.02, stage = 2); swing(1f) }
    val say = when { over && ok -> "There it was: halfway, and square-on to the way across."; over && p.halfway(ends[0], ends[1]) -> "Halfway, yes. But the corner must go straight across."; over && p.square(ends[0], ends[1]) -> "Straight across, yes. But it must go just as far."; over -> "Folded there, corner 1 prints at the tip of the arrow."; !flat -> "Fold it."; tries > 0 -> "Move the 'fold' until corner 1 falls on its print."; else -> "$who folded this, and corner 1 printed: where was the 'fold'?" }
    val under = when { !flat -> ""; tries > 1 -> "It goes through the ring, square-on."; tries > 0 -> "Drag an end, or tap another dot."; ends.isEmpty() -> "Tap two dots that it goes through."; ends.size == 1 -> "And one more dot."; else -> "You can still drag an end." }
    Table(say, under, stuff.ground, glow = Color(0xFF1C6B50), pad = { if (over && ok) MainButton("Chalk the rest", after) else if (over) MainButton("Open it again", { swing(0f) }) else MainButton("Fold it there", { hand() }, enabled = laid && flat) }) {
        Box(Modifier.square()) { Canvas(Modifier.matchParentSize().clipToBounds().onSizeChanged { box = it }.testTag("find").semantics { contentDescription = "A cloth with corner 1 at ${p.from.said()} and its print at ${p.to.said()}. The fold goes through " + if (ends.isEmpty()) "no dot yet" else ends.joinToString(" and ") { it.said() } }.finger(
                onDown = { at -> if (!flat) return@finger false; val q = plot(); held = ends.indices.minByOrNull { (q.at(ends[it]) - at).getDistance() }?.takeIf { (q.at(ends[it]) - at).getDistance() < 26 * dp } ?: -1; if (held < 0) { val i = if (ends.size < 2) ends.size else older; put(near(at)); held = i.coerceAtMost(ends.lastIndex) }; true },
                onMove = { at, _ -> val q = near(at); if (held in ends.indices && ends.none { it.near(q, 0.1) }) { buzz(); ends[held] = q } }, onUp = { _, _ -> held = -1 })) {
                val q = plot(size); val t = fold.value; val ink = stuff.line; drawRoundRect(stuff.base, cornerRadius = CornerRadius(16 * density)); drawRoundRect(Color(0xFFE2B94F), Offset(7 * density, 7 * density), Size(size.width - 14 * density, size.height - 14 * density), CornerRadius(11 * density), style = Stroke(2.2f * density))
                for (x in -4..4) for (y in -4..4) drawCircle(ink.copy(alpha = 0.5f), 1.9f * density, q.at(P(x, y))); val s = q.at(p.from); val e = q.at(p.to)
                if (ends.size == 2) { val (a, b) = ends; val u = (b - a).unit; val m = 12 * density; clipRect(m, m, size.width - m, size.height - m) { drawLine(ink, q.at(a - u * 20.0), q.at(b + u * 20.0), 2.4f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9 * density, 7 * density)))
                        // The side of corner 1 swings over the fold.
                        if (t > 0.001f) { val k = cos(PI * t); val way = (b - a) cross (p.from - a); val half = org.navgurukul.geometry.core.geo.cut(CLOTH, a, b).let { (l, r) -> if (way > 0) l else r }; path.rewind(); half.forEachIndexed { i, c -> val f = foot(c, a, b); val o = q.at(f + (c - f) * k); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, (if (k > 0) stuff.given else Color(0xFF164736)).copy(alpha = 0.6f)); drawPath(path, ink.copy(alpha = 0.7f), style = Stroke(1.6f * density)) } } }
                if (tries > 1 && !(over && ok)) { val c = q.at(p.middle); drawLine(stuff.track, s, e, 2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * density, 5 * density))); drawCircle(stuff.track, 9 * density, c, style = Stroke(2.6f * density)) }
                if (over && ok) { val c = (s + e) / 2f; val d = (e - s).unit(); val v = Offset(-d.y, d.x); val k = 7 * density; drawLine(stuff.track, s, e, 2 * density); for (o in listOf((s + c) / 2f, (c + e) / 2f)) drawLine(stuff.track, o - v * k, o + v * k, 3 * density, StrokeCap.Round); drawLine(stuff.track, c + d * k, c + d * k + v * k, 1.8f * density); drawLine(stuff.track, c + v * k, c + d * k + v * k, 1.8f * density) }
                for (o in ends) { drawCircle(Color.White, 8 * density, q.at(o)); drawCircle(stuff.gap, 6 * density, q.at(o)) }
                badge(set, "1", s, ink = DARK, r = 11.dp); drawCircle(ink, 12 * density, e, style = Stroke(2.4f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 4 * density)))); geo(set, "1", e, display(15.sp, ink))
                if (ends.size == 2 && t > 0.001f && !(over && ok)) { val f = foot(p.from, ends[0], ends[1]); val o = q.at(f + (p.from - f) * cos(PI * t)); badge(set, "1", o, fill = Color(0xFFFFB96F), ink = DARK, r = 11.dp)
                    if (over && (o - e).getDistance() > 30 * density) { val w = (o - s).unit(); val x = Offset(-w.y, w.x); val tip = o - w * (14 * density); val h = 9 * density; if ((o - s).getDistance() > 44 * density) for ((c, wide) in listOf(Color.White to 7f, WRONG to 3.2f)) { drawLine(c, s + w * (13 * density), tip, wide * density, StrokeCap.Round); for (z in listOf(-1f, 1f)) drawLine(c, tip, tip - w * h + x * (z * h * 0.62f), wide * density, StrokeCap.Round) } } } }
            if (box != IntSize.Zero && flat) { val q = plot(); for (x in -4..4) for (y in -4..4) QuietSpot("dot $x, $y", q.at(P(x, y)), 34.dp) { put(P(x, y)) } } } } }
private fun P.said() = "${x.roundToInt()}, ${y.roundToInt()}"
private val CLOTH = listOf(P(-4.4, -4.4), P(4.4, -4.4), P(4.4, 4.4), P(-4.4, 4.4))

/** One piece to finish: lay the twins, fold, see, put right, cut. The first [ready] corners have printed already. */
@Composable private fun Tailor(stage: Stage, p: OtherHalf, first: String, name: String, ready: Int = 0, after: () -> Unit) { val t = remember { Try7(p, room(stage, p)).also { it.pins += p.fig.twin.take(ready) } }; val fold = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; var told by remember { mutableStateOf(false) }; var looked by remember { mutableStateOf(false) }; var cut by remember { mutableStateOf(false) }; var guides by remember { mutableStateOf(emptyList<Int>()) }; val moved = remember { mutableStateListOf<Int>() }; val flat by remember { derivedStateOf { fold.value == 0f } }; val over by remember { derivedStateOf { fold.value > 0.99f } }
    LaunchedEffect(Unit) { stage.asked() }
    fun swing(to: Float) { scope.launch { if (still) fold.snapTo(to) else fold.animateTo(to, tween(if (to > 0) 950 else 420)); if (to > 0) { looked = true; guides = t.wrong(); moved.clear(); if (t.right) sound.good() else sound.thud() } } }
    val again = if (looked) guides.firstOrNull { it !in moved } else null; val last = guides.lastOrNull()
    val say = when { cut -> "One cut through both layers, and the whole $name opens out."; over && t.right -> if (t.exact) "It fits. Each corner lands on its twin." else "Near enough to sew: corner ${t.off!!.first + 1} is the furthest off."; over && t.spun -> "This half is turned round. A 'fold' goes straight across."; over -> "Corner ${t.wrong()[0] + 1} prints at the tip of the arrow, not where you laid it."; again != null -> "Move corner ${again + 1} along its line, just as far from the 'fold'."; looked && guides.isNotEmpty() -> "Moved: now 'fold' the cloth again."; t.pins.size == ready -> first; t.full -> "All laid: now 'fold' the cloth and see."; else -> "Where will corner ${t.pins.size + 1} land?" }
    val under = when { cut -> if (name == "kurta") "That is why tailors cut on the fold." else ""; over && !t.right && !t.spun -> "Straight across, and just as far."; over -> ""; again != null -> "Drag it, or tap its new place."; t.pins.size == ready -> "Tap where corner ${ready + 1} will print."; t.full && !over -> "You can still drag a corner."; else -> "" }
    Table(say, under, Stuff.CLOTH.ground, glow = Color(0xFF1C6B50), pad = { when { cut -> MainButton("Next", after); over && t.right -> MainButton("Cut it", { cut = true }); over -> MainButton("Open it again", { swing(0f) }); else -> MainButton("Fold the cloth", { if (!told) { told = true; t.tell(stage) }; swing(1f) }, enabled = t.full && flat && (guides.isEmpty() || moved.isNotEmpty())) } }) {
        if (cut) CutOut(p.fig, Modifier.square()) else Twins7(p.fig, t.pins, Stuff.CLOTH, { fold.value }, p.grid, Modifier.square(), live = flat, judged = true, right = t.right, guides = guides, slack = t.slack, again = again ?: last.takeIf { looked }, onPin = { i, q -> if (i < t.pins.size) t.pins[i] = q else t.pins += q; if (looked && i !in moved) moved += i }) } }

/** The piece of cloth, opened out on the table. */
@Composable private fun CutOut(fig: HalfFig, modifier: Modifier) { val t = remember { Animatable(0f) }; val still = LocalStill.current; LaunchedEffect(Unit) { if (still) t.snapTo(1f) else t.animateTo(1f, tween(900)) }; val path = remember { Path() }
    Canvas(modifier.semantics { contentDescription = "The whole piece, opened out" }) { drawRoundRect(Color(0xFFD9BE93), cornerRadius = CornerRadius(16 * density)); for (i in 1..6) drawLine(Color(0xFFC9AA7B), Offset(8 * density, size.height * i / 7), Offset(size.width - 8 * density, size.height * i / 7 + 6 * density), 1.4f * density)
        val p = Plot.fit(Span(P(-4.55, -4.55), P(4.55, 4.55)), size, 4 * density); fun half(k: Double, c: Color) { path.rewind(); fig.outline.forEachIndexed { i, q -> val f = foot(q, fig.a, fig.b); val o = p.at(f + (q - f) * k); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, c); drawPath(path, Color(0xFFE2B94F), style = Stroke(2.6f * density, join = StrokeJoin.Round)) }
        half(1.0, Color(0xFF2F7A62)); val k = cos(PI * t.value); half(k, if (k > 0) Color(0xFF1C5040) else Color(0xFF2F7A62)); drawLine(Color.White.copy(alpha = 0.5f), p.at(fig.a), p.at(fig.b), 1.6f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 6 * density))) } }

// ---- Repair: the other half is not a half turn ----

/** Wet ink on one side of a page. Bet where it prints, then fold the page over with a finger. */
@Composable internal fun WetInk(stage: Stage, after: () -> Unit) { var n by remember { mutableIntStateOf(0) }; val jobs = listOf(Triple(P(0, -4), P(0, 4), P(3, 2)), Triple(P(-4, 0), P(4, 0), P(-2, 3)), Triple(P(-4, -4), P(4, 4), P(3, -1)))
    if (n >= jobs.size) { LaunchedEffect(Unit) { after() }; return }; val (a, b, ink) = jobs[n]; val twin = flip(ink, a, b); val spun = -ink; var bet by remember(n) { mutableStateOf<P?>(null) }; val fold = remember(n) { Animatable(0f) }; var printed by remember(n) { mutableStateOf(false) }; val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }; val pens = rememberPens(); val buzz = rememberBuzz()
    val page = listOf(P(-4.4, -4.4), P(4.4, -4.4), P(4.4, 4.4), P(-4.4, 4.4)); fun plot(s: Size) = Plot.fit(Span(P(-4.7, -4.7), P(4.7, 4.7)), s, 4 * dp)
     fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
    fun press() { if (bet == null || printed) return; scope.launch { if (!still) fold.animateTo(1f, tween(620)); sound.thud(); printed = true; if (still) fold.snapTo(0f) else fold.animateTo(0f, tween(520)) } }
    fun put(q: P) { if (!printed && fold.value == 0f && ((b - a) cross (q - a)) * ((b - a) cross (ink - a)) <= 0) { bet = q; buzz() } }
    val flat by remember(n) { derivedStateOf { fold.value == 0f } }; val say = when { bet == null -> "Wet ink: where will it 'print' when the page folds?"; !printed -> "Now fold the page over."; !flat -> "It prints."; bet!!.near(twin, 0.1) -> "Just there: straight across, just as far."; bet!!.near(spun, 0.1) -> "A half turn goes there. The 'fold' goes straight across."; else -> "It prints straight across the fold, just as far." }
    BenchRoom(say, if (bet == null) "Tap the place." else if (!printed) "Tap the button, or drag the inky side over." else "", pad = { if (printed && flat) MainButton(if (n < 2) "Another blot" else "One to finish", { n++ }) else MainButton("Fold the page", { press() }, enabled = bet != null && !printed) }) {
        Box(Modifier.square()) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("page").semantics { contentDescription = "A page with a fold and a wet blot" }.finger(onDown = { true }, onUp = { at, tapped -> if (tapped) plot().back(at).let { q -> put(P(q.x.roundToInt().coerceIn(-4, 4), q.y.roundToInt().coerceIn(-4, 4))) } else if (bet != null) press() })) {
                mat(); val p = plot(size); val t = fold.value
                with(pens) { val body = path(p, page); drawPath(body, Cut.sheet) }
                for (x in -4..4) for (y in -4..4) drawCircle(Cut.pencil.copy(alpha = 0.4f), 1.8f * density, p.at(P(x, y))); drawLine(Cut.line, p.at(a * 1.1), p.at(b * 1.1), 2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8 * density, 6 * density)))
                fun blot(q: P, c: Color, k: Float = 1f) { val o = p.at(q); drawCircle(c, 13 * density * k, o); for (i in 0..6) { val d = P.polar(1.0, 51.4 * i + 11); drawCircle(c, (3.2f + i % 3) * density * k, o + Offset(d.x.toFloat(), -d.y.toFloat()) * ((12 + i % 2 * 3) * density * k)) } }
                blot(ink, Cut.blueDeep); if (printed) blot(twin, Cut.blue.copy(alpha = 0.8f))
                bet?.let { q -> guess(p.at(q), if (printed) q.near(twin, 0.1) else null, 9 * density); if (printed && flat && q.near(spun, 0.1) && !q.near(twin, 0.1)) { val c = p.at(P.O); val r = (p.at(ink) - c).getDistance(); val from = -(ink.dir).toFloat(); drawArc(Cut.orangeDeep, from, -180f, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)))) } }
                if (printed && flat) { val s = p.at(ink); val e = p.at(twin); val m = (s + e) / 2f; val v = (e - s).unit().let { Offset(-it.y, it.x) } * (6 * density); drawLine(Cut.line, s, e, 2 * density); for (o in listOf((s + m) / 2f, (m + e) / 2f)) drawLine(Cut.line, o - v, o + v, 3 * density, StrokeCap.Round) }
                if (t > 0.001f) with(pens) { val k = cos(PI * t); val half = org.navgurukul.geometry.core.geo.cut(page, a, b).let { (l, r) -> if (((b - a) cross (ink - a)) > 0) l else r }.map { q -> val f = foot(q, a, b); f + (q - f) * k }; val f = path(p, half); drawPath(f, if (k > 0) Color(0xFFEFE6E6) else Color(0xFFE4D6DC)); drawPath(f, Cut.pencil, style = Stroke(1.4f * density)); if (k > 0) blot(foot(ink, a, b).let { it + (ink - it) * k }, Cut.blueDeep, 0.9f) } }
            if (box != IntSize.Zero && !printed) { val p = plot(); for (x in -4..4) for (y in -4..4) QuietSpot("spot $x, $y", p.at(P(x, y)), 34.dp) { put(P(x, y)) } } } } }
