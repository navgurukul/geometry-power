package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private val OPEN = Span(P(-1.13, -1.13), P(1.13, 1.13))
internal fun sheetPlot(s: Size, density: Float) = Plot.fit(OPEN, s, 6 * density)

/** Draws a folded sheet with real cuts through all its layers. Keeps its paths. */
internal class Folder { private val flap = Path(); private val cut = Path()
    private fun Path.add(plot: Plot, ps: List<P>, move: (P) -> P) { ps.forEachIndexed { i, p -> val o = plot.at(move(p)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    private fun cuts(plot: Plot, holes: List<List<P>>, move: (P) -> P): Path { cut.rewind(); for (h in holes) { val q = h.map(move); val a = signedArea(q); if (abs(a) < 1e-6) continue; val m = q.reduce(P::plus) / q.size.toDouble(); cut.add(plot, if (a > 0) q else q.reversed()) { m + (it - m) * 1.012 } }; return cut }
    /**
     * [closed] counts folds: 2.0 is folded twice, 1.4 is folded once and on its way over the second crease. [snip] was cut when the sheet was folded [k] times.
     */
    fun DrawScope.sheet(plot: Plot, closed: Float, k: Int, snip: List<P>?) { val j = floor(closed + 1e-4f).toInt().coerceIn(0, 3); val f = (closed - j).coerceIn(0f, 1f); val all = if (snip == null) emptyList() else Sheet7.copies(k).map { it.apply(snip) }
        fun seen(level: Int) = all.take(1 shl (k - level).coerceAtLeast(0))
         val top = if (j == 0) Cut.blue else Cut.orange; fun edge(c: Color) = if (c == Cut.blue) Cut.blueDeep else Cut.orangeDeep
        fun piece(ps: List<P>, holes: List<List<P>>, c: Color, rim: Color, lift: Float, move: (P) -> P) { flap.rewind(); flap.add(plot, ps, move); val h = cuts(plot, holes, move)
            clipPath(h, ClipOp.Difference) { translate((1.5f + lift) * density, (2.4f + lift * 1.6f) * density) { drawPath(flap, Cut.shade.copy(alpha = 0.32f)) }; drawPath(flap, c); drawPath(flap, rim, style = Stroke(1.6f * density, join = StrokeJoin.Round)) }
            for (q in holes) for (i in q.indices) { val a = q[i]; val b = q[(i + 1) % q.size]; if (Sheet7.joints(k).any { u -> abs(u cross a) < 1e-6 && abs(u cross b) < 1e-6 }) continue; drawLine(rim, plot.at(move(a)), plot.at(move(b)), 1.4f * density, StrokeCap.Round) } }
        if (f < 0.001f) { piece(Sheet7.packet(j), seen(j), top, edge(top), 0f) { it }
            // Folded edges show the layers under them, a little apart.
            if (j > 0) { val rim = Sheet7.packet(j); val o = rim.map { plot.at(it) }; for (n in 1..min(3, Sheet7.layers(j) - 1)) { val by = (1.7f * n + 1f) * density; for (i in rim.indices) if (rim[i].x > 0.99 && rim[(i + 1) % rim.size].x > 0.99) drawLine(lerp(Cut.orangeDeep, Cut.blue, if (n % 2 == 0) 0f else 1f), o[i] + Offset(by, 0f), o[(i + 1) % rim.size] + Offset(by, 0f), 1.3f * density) } }
            return }
        val (a, b) = Sheet7.creases[j]; val stay = Sheet7.packet(j + 1); piece(stay, seen(j + 1), top, edge(top), 0f) { it }
        // f = 0: the moving half lies open beside it; f = 1: it lies on top, back side up.
        val turn = -cos(PI * f).toFloat(); val c = if (turn < 0) top else Cut.orange; piece(stay, seen(j + 1), lerp(c, edge(c), 0.45f * (1 - abs(turn))), edge(c), 5f * (1 - abs(turn))) { p -> val q = foot(p, a, b); q + (p - q) * turn.toDouble() } }
    /** Where the open sheet will reach. */
    fun DrawScope.ghost(plot: Plot) { val a = plot.at(P(-1, 1)); val b = plot.at(P(1, -1)); drawRoundRect(Color.White.copy(alpha = 0.10f), a, Size(b.x - a.x, b.y - a.y)); drawRect(Color.White.copy(alpha = 0.75f), a, Size(b.x - a.x, b.y - a.y), style = Stroke(1.8f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * density, 6 * density)))) }
}
/** A pale dot: here will be a hole. Afterwards a ring says whether it was. */
internal fun DrawScope.guess(o: Offset, sure: Boolean?, r: Float = 11 * density) { drawCircle(Color.White.copy(alpha = 0.92f), r, o); drawCircle(Cut.line, r, o, style = Stroke(2 * density)); if (sure == true) tickMark(o, r * 0.62f, Cut.line) else if (sure == false) crossMark(o, r * 0.55f, Cut.orangeDeep) }

private enum class Do { FOLD, CUT, GUESS, OPEN }

/** "Snip before you open": fold, cut with a finger, lay dots where the holes will be, then open it fold by fold. Whoever comes back gets orders: so many holes, no more. */
@Composable internal fun SnipFirst(stage: Stage) { var round by remember { mutableIntStateOf(1) }; val deep = stage.depth > 1
    if (round > (if (deep) 3 else 2)) { val p = remember { if (!deep) OpenUp(2, P(0.75, 0.25)) else listOf(OpenUp(3, P(0.75, 0.5)), OpenUp(3, P(0.5, 0.0)), OpenUp(3, P(0.75, 0.25))).random(stage.rng) }; Question(stage, p, "Keep this") { stage.done(Keepsake("Each fold doubles the layers, so one snip cuts twice as many holes. On a fold, two halves make one hole.", if (deep) "3 folds ⇒ 2 × 2 × 2 = 8 layers" else "2 folds ⇒ 2 × 2 = 4 layers", "Try it with a real napkin and scissors.")) } }
    else key(round) { if (deep && round < 3) SnipFor(stage, AimCut(2, 3 - round), round == 1) { round++ } else SnipRound(stage, round, round == (if (deep) 3 else 2), fresh = deep) { round++ } } }

/** An order for a number of holes: the sheet lies folded, and one cut has to do it. A miss gets a new sheet, and the folded edges light up. */
@Composable private fun SnipFor(stage: Stage, p: AimCut, first: Boolean, after: () -> Unit) { val closed = remember { Animatable(p.k.toFloat()) }; var snip by remember { mutableStateOf<FreeCut?>(null) }; var opened by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf(false) }; var no by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val flat by remember { derivedStateOf { closed.value == 0f } }; val c = snip; val end = opened && flat; val ok = c != null && c.holes.size == p.want
    fun cut(ps: List<P>) { val q = Sheet7.trim(ps, p.k); no = when { q.isEmpty() -> "Cut on the paper."; bites(q) -> "That cuts the open rim. Stay inside, or cut on a fold."; area(q) > 0.45 * area(Sheet7.packet(p.k)) -> "Leave some paper. Cut a smaller piece."; else -> { sound.thud(); snip = FreeCut(p.k, q); "" } } }
    fun open() { val f = c ?: return; opened = true; if (!told) { told = true; stage.answered(p, "${f.holes.size}", guess = 0.3, stage = 2) }; scope.launch { if (still) closed.snapTo(0f) else for (i in p.k - 1 downTo 0) { closed.animateTo(i.toFloat(), tween(620)); sound.pop() } } }
    fun again() { if (end) misses++; snip = null; opened = false; scope.launch { closed.snapTo(p.k.toFloat()) } }
    val order = if (p.want == 1) "only 1 hole" else "only ${p.want} holes"
    val say = when { end -> p.say(c!!); opened -> "Open it."; c != null -> "Cut. Will it open with $order?"; no.isNotEmpty() -> no; misses > 1 -> if (p.want == 1) "Cut the corner where both folds meet." else "Cut on one of the thick folds, away from the corner."; first -> "Folded twice: cut it once, so that it opens with $order." else -> "A new sheet, folded twice: now cut it for $order." }
    val under = when { end -> if (ok) "Just as it was ordered." else "The order was $order."; c != null || no.isNotEmpty() -> ""; misses == 1 -> "The folded edges are drawn thick."; else -> "Draw a shape, or tap to punch a hole." }
    BenchRoom(say, under, hands = bothHigh(), pad = { if (end) MainButton(if (!ok) "Take a new sheet" else if (first) "Another order" else "Fold it once more", { if (ok) after() else again() }) else { if (c != null && !opened) QuietButton("Take a new sheet", { again() }); MainButton("Open it", { open() }, enabled = c != null && !opened) } }) {
        Packet(p.k, { closed.value }, c?.snip, emptyList(), Modifier.square(), judge = null, live = if (c == null) Do.CUT else Do.OPEN, folds = p.k, own = null, onFold = {}, onPull = {}, onBack = {}, onCut = { cut(it) }, onDot = {}, thick = misses > 0 && c == null) } }

@Composable private fun SnipRound(stage: Stage, k: Int, final: Boolean, fresh: Boolean = false, after: () -> Unit) { var now by remember { mutableStateOf(Do.FOLD) }; val closed = remember { Animatable(if (fresh) k - 1f else 0f) }; var folds by remember { mutableIntStateOf(if (fresh) k - 1 else 0) }; var snip by remember { mutableStateOf<FreeCut?>(null) }; val dots = remember { mutableStateListOf<P>() }; var open by remember { mutableIntStateOf(k) }
    val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; var no by remember { mutableStateOf("") }
    suspend fun to(v: Float) { if (still) closed.snapTo(v) else closed.animateTo(v, tween((420 * abs(closed.value - v)).toInt().coerceAtLeast(120) + 160)) }
    fun fold() { if (folds >= k) return; folds++; val at = folds; scope.launch { to(at.toFloat()); sound.pop(); if (at == k) now = Do.CUT } }
    fun cut(ps: List<P>) { val q = Sheet7.trim(ps, k); if (q.isEmpty()) return; no = if (bites(q)) "That cuts the open rim. Stay inside, or cut on a fold." else if (area(q) > 0.45 * area(Sheet7.packet(k))) "Leave some paper. Cut a smaller piece." else ""; if (no.isNotEmpty()) return; snip = FreeCut(k, q); sound.thud(); now = Do.GUESS; stage.asked() }
    val c = snip; val n = c?.holes?.size ?: 0; val done = now == Do.OPEN && open == 0; val layers = Sheet7.layers(k)
    fun openOne() { if (open <= 0) return; open--; val v = open.toFloat(); scope.launch { to(v); sound.pop() } }
    val say = when (now) { Do.FOLD -> if (folds == 0) "Fold the sheet over its 'middle line'." else if (folds == 1) "Now fold it again." else if (fresh) "Folded twice already: fold it once more, on the slant." else "And once more, on the slant."
        Do.CUT -> no.ifEmpty { "Draw one shape with your finger, to 'cut' it out." }
        Do.GUESS -> "Before it opens: where else will there be a hole?"
        Do.OPEN -> if (!done) "Open it, fold by fold." else if (c!!.loose) "$layers layers, one snip: $n holes." else if (n == 1) (if (k == 1) "On the fold the two pieces join up: one hole." else "On the folds all the pieces join up: one hole.") else "On a fold, two pieces join up: $n holes from $layers layers." }
    val under = when (now) { Do.FOLD -> "Drag it over."; Do.CUT -> "It can touch a fold too."; Do.GUESS -> "Lay a dot for each one."; Do.OPEN -> if (!done) "${Sheet7.layers(k - open)} so far." else if (c!!.right(dots)) (if (n == 1) "Just as you said." else "Just where you laid them.") else if (k > 1 && c.loose) "Each fold doubles the layers: ${(1..k).joinToString(", ") { "${1 shl it}" }}." else "" }
    BenchRoom(say, under, hands = if (now == Do.GUESS) bothHigh() else mainHigh(), pad = { when (now) { Do.FOLD -> QuietButton("Fold it for me", { fold() }); Do.CUT -> QuietButton("Snip for me", { cut(ready(k, stage)) })
            Do.GUESS -> { if (dots.isEmpty()) QuietButton("Nowhere else", { now = Do.OPEN; tell(stage, c!!, dots); openOne() }) else QuietButton("Take the last dot back", { dots.removeAt(dots.lastIndex) }); MainButton("Open it", { now = Do.OPEN; tell(stage, c!!, dots); openOne() }, enabled = dots.isNotEmpty()) }
            Do.OPEN -> if (!done) MainButton("Open one more", { openOne() }) else MainButton(if (final) "One to guess alone" else "Fold once more", after) } }) {
        Packet(k, { closed.value }, c?.snip, dots, Modifier.square(), judge = if (done) c else null, live = now, onFold = { fold() }, onPull = { f -> if (folds < k) scope.launch { closed.snapTo(folds + f) } }, onBack = { scope.launch { to(folds.toFloat()) } }, onCut = { cut(it) }, onDot = { p -> val near = dots.firstOrNull { it far p < 0.13 }; if (near != null) dots.remove(near) else if (dots.size < 12) dots += p }, folds = folds, own = c?.let { it.middles[it.own] }) } }
/** A dot count, with the hole that is there already. */
private fun tell(stage: Stage, c: FreeCut, dots: List<P>) { val n = dots.size + 1; val ok = c.right(dots); stage.answered(c, if (ok) c.answer else if ("$n" == c.answer) "$n, but not there" else "$n", correct = ok, guess = 0.05, stage = 2) }
/** Ready-made snips: a loose one, one on a fold, one at the closed corner. */
private fun ready(k: Int, stage: Stage): List<P> { val m = when (k) { 1 -> P(0.5, 0.35); 2 -> P(0.52, 0.55); else -> if (stage.rng.nextBoolean()) P(0.72, 0.3) else P(0.55, 0.0) }; val r = if (k == 3) 0.13 else 0.2; return listOf(P(m.x - r, m.y), P(m.x, m.y - r * 0.8), P(m.x + r * 1.2, m.y + r * 0.1), P(m.x + r * 0.1, m.y + r)) }

/** The sheet itself: pull it over a crease, cut a loop, or lay dots on it, whatever is [live]. */
@Composable private fun Packet(k: Int, closed: () -> Float, snip: List<P>?, dots: List<P>, modifier: Modifier, judge: FreeCut?, live: Do, folds: Int, own: P?, onFold: () -> Unit, onPull: (Float) -> Unit, onBack: () -> Unit, onCut: (List<P>) -> Unit, onDot: (P) -> Unit, thick: Boolean = false) { val folder = remember { Folder() }; val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }; val loop = remember { mutableStateListOf<Offset>() }; var start by remember { mutableStateOf(Offset.Zero) }; var pulled by remember { mutableStateOf(0f) }; val line = remember { Path() }
    fun plot() = sheetPlot(Size(box.width.toFloat(), box.height.toFloat()), dp)
     val way = listOf(Offset(1f, 0f), Offset(0f, -1f), Offset(0.71f, 0.71f))
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("packet").semantics { contentDescription = "A sheet folded $folds times, ${dots.size} dots" }.finger(onDown = { at -> start = at; pulled = 0f; loop.clear(); if (live == Do.CUT) loop += at; live != Do.OPEN },
        onMove = { at, _ -> if (live == Do.FOLD && folds < k) { val u = way[folds]; val d = at - start; pulled = ((d.x * u.x + d.y * u.y) / plot().px(if (folds == 0) 1.6 else 1.1)).coerceIn(0f, 1f); onPull(pulled) } else if (live == Do.CUT) loop += at },
        onUp = { at, tapped -> when (live) { Do.FOLD -> if (pulled > 0.35f) onFold() else onBack(); Do.CUT -> { val p = plot(); val q = loop.map { p.back(it) }; loop.clear(); if (tapped) onCut(punch(p.back(at))) else if (q.size > 4) onCut(thin(q, 0.02)) }; Do.GUESS -> plot().back(at).let { if (abs(it.x) < 1 && abs(it.y) < 1) onDot(it) }; else -> Unit } })) {
            mat(); val p = sheetPlot(size, density); val c = closed(); with(folder) { ghost(p); sheet(p, c, k, snip) }
            if (thick) for (e in Sheet7.folded(k)) { drawLine(Color.White, p.at(e.first), p.at(e.second), 9 * density, StrokeCap.Round); drawLine(Cut.line, p.at(e.first), p.at(e.second), 5 * density, StrokeCap.Round) }
            if (live == Do.FOLD && folds < k && c == folds.toFloat()) { val (a, b) = Sheet7.creases[folds]; val e = p.at((b - a).unit * 1.0); val s = if (folds == 0) p.at(P(0, -1)) else p.at(P.O); drawLine(Color.White, s, if (folds == 2) p.at(P(1, 1)) else e, 2.4f * density, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(8 * density, 7 * density)))
                val u = way[folds]; val m = p.at(listOf(P(-0.62, 0.0), P(0.5, -0.6), P(0.32, 0.72))[folds]); val tip = m + u * (52 * density); drawLine(Color.White, m, tip, 5 * density, StrokeCap.Round); val v = Offset(-u.y, u.x); for (s2 in listOf(-1f, 1f)) drawLine(Color.White, tip, tip - u * (13 * density) + v * (s2 * 10 * density), 5 * density, StrokeCap.Round) }
            if (loop.size > 1) { val q = line.apply { rewind(); loop.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }; drawPath(q, Color.White, style = Stroke(5 * density, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(q, Cut.shade, style = Stroke(2.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * density, 5 * density)))) }
            for (d in dots) guess(p.at(d), judge?.let { j -> j.middles.indices.any { i -> i != j.own && j.off(d, i) < 0.2 } })
            if (judge != null) judge.middles.forEachIndexed { i, m -> if (i != judge.own && dots.none { judge.off(it, i) < 0.2 }) drawCircle(Color.White, 20 * density, p.at(m), style = Stroke(3 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)))) } }
        if (box != IntSize.Zero && live == Do.GUESS) { val p = plot(); for (x in listOf(-0.75, -0.5, -0.25, 0.25, 0.5, 0.75)) for (y in listOf(-0.75, -0.5, -0.25, 0.25, 0.5, 0.75)) QuietSpot("place $x, $y", p.at(P(x, y)), 30.dp) { onDot(P(x, y)) } }
        if (box != IntSize.Zero && live == Do.CUT) { val p = plot(); for (x in QUARTERS) for (y in QUARTERS) if (org.navgurukul.geometry.core.geo.holds(Sheet7.packet(k), P(x, y) * 0.99 + P(0.002, 0.001))) QuietSpot("punch $x, $y", p.at(P(x, y)), 30.dp) { onCut(punch(P(x, y))) } } } }
private val QUARTERS = listOf(0.0, 0.25, 0.5, 0.75)
/** Leaves out points nearer than [by] to the one before. */
internal fun thin(ps: List<P>, by: Double): List<P> { val out = ArrayList<P>(); for (p in ps) if (out.isEmpty() || out.last() far p > by) out += p; return out }

// ---- Ask: where will the holes be? ----

private val GRID7 = listOf(-0.75, -0.5, -0.25, 0.0, 0.25, 0.5, 0.75)
private fun OpenUp.shape(): List<P> { val r = if (k == 3) 0.10 else 0.125; return if (at.len < 0.01) List(12) { P.polar(0.2, 30.0 * it) } else List(4) { at + P.polar(r, 90.0 * it) } }
private fun OpenUp.story() = when { k == 2 && at.len < 0.01 -> "Fold a napkin in half twice, and snip the corner where both folds meet."; k == 2 -> "Fold a napkin in half twice, and punch a hole in the middle of the packet."; else -> "Fold a napkin in half 3 times, and snip the corner where the folds meet." }
@Composable internal fun OpenAsk(stage: Stage, p: OpenUp, button: String, after: () -> Unit) { val dots = remember(p) { mutableStateListOf<P>().also { if (!p.told) it += p.at } }; val closed = remember(p) { Animatable(p.k.toFloat()) }; var done by remember(p) { mutableStateOf(false) }; val still = LocalStill.current; val sound = LocalSounds.current; val folder = remember { Folder() }; val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }; val snip = remember(p) { Sheet7.trim(p.shape(), p.k) }; val n = p.holes.size; val ok = p.right(dots)
    LaunchedEffect(done) { if (done) { if (still) closed.snapTo(0f) else for (i in p.k - 1 downTo 0) { closed.animateTo(i.toFloat(), tween(720)); sound.pop() } } }
    val flat by remember(p) { derivedStateOf { closed.value == 0f } }; val end = done && flat; val layers = Sheet7.layers(p.k)
    fun hand() { done = true; val s = dots.size; if (ok) sound.good(); stage.answered(p, if (ok) p.answer else if ("$s" == p.answer) "$s, but not there" else "$s", correct = ok, guess = 0.03, stage = if (p.told) 3 else 2) }
    fun put(q: P) { if (done || !p.told && q.near(p.at, 0.01)) return; val had = dots.firstOrNull { it.near(q, 0.01) }; if (had != null) dots.remove(had) else if (dots.size < 16) dots += q }
    fun near(o: Offset): P? { val q = sheetPlot(Size(box.width.toFloat(), box.height.toFloat()), dp).back(o); if (abs(q.x) > 0.95 || abs(q.y) > 0.95) return null; return P((q.x * 4).roundToInt().coerceIn(-3, 3) / 4.0, (q.y * 4).roundToInt().coerceIn(-3, 3) / 4.0) }
    val say = if (!done) (if (p.told) p.story() else "Folded ${if (p.k == 1) "once" else if (p.k == 2) "twice" else "three times"}, cut once: where will the 'holes' be?") else if (!end) "Open it." else if (p.loose) "$layers layers, so $n holes." else if (n == 1) (if (p.k == 1) "On the fold the two pieces join up: one hole." else "One hole, in the middle: all the pieces join up there.") else "$layers layers, but on a fold two pieces join up: $n holes."
    val under = if (!done) (if (p.told) "Tap where each hole will be, once open." else "Tap each place.") else if (!end) "" else if (ok) (if (n == 1) "Just where you said." else "Just where you laid them.") else if ("${dots.size}" == p.bugAnswers[ADDS]) "Each fold 'doubles' the layers." else ""
    BenchRoom(say, under, pad = { if (done) MainButton(button, after, enabled = end) else { if (!p.told && dots.size == 1) QuietButton("Only this hole", { hand() }); MainButton(if (dots.size == 1) "1 hole" else "${dots.size} holes", { hand() }, enabled = dots.size > (if (p.told) 0 else 1)) } }) {
        Box(Modifier.square()) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("open").semantics { contentDescription = "An open sheet, ${dots.size} dots laid" + if (end) ". Holes at " + p.holes.joinToString("; ") { h -> listOf(h.x, h.y).joinToString(", ") { "${(it * 4).roundToInt() / 4.0}" } } else "" }.finger(onDown = { !done }, onUp = { at, _ -> near(at)?.let { put(it) } })) {
                mat(); val q = sheetPlot(size, density); with(folder) { ghost(q); if (!p.told || done) sheet(q, closed.value, p.k, snip) }
                if (!done) for (x in GRID7) for (y in GRID7) if (dots.none { it.near(P(x, y), 0.01) }) { val inside = !p.told && Sheet7.packet(p.k).let { b -> org.navgurukul.geometry.core.geo.holds(b, P(x, y) + P(0.001, 0.0004)) }; drawCircle(if (inside) Cut.shade.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.6f), 2.2f * density, q.at(P(x, y))) }
                for (d in dots) if (p.told || !d.near(p.at, 0.01)) guess(q.at(d), if (end) p.holes.any { it.near(d, 0.13) } else null)
                if (end) for (h in p.holes) if (dots.none { it.near(h, 0.13) }) drawCircle(Color.White, 20 * density, q.at(h), style = Stroke(3 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)))) }
            if (box != IntSize.Zero && !done) { val q = sheetPlot(Size(box.width.toFloat(), box.height.toFloat()), dp); for (x in GRID7) for (y in GRID7) QuietSpot("place $x, $y", q.at(P(x, y)), 30.dp) { put(P(x, y)) } } } } }

// ---- Repair: a fold doubles ----

/** The packet from the side, much thicker than it is: a needle goes down through the layers, one click for each. */
@Composable internal fun Layers(stage: Stage, after: () -> Unit) { var k by remember { mutableIntStateOf(1) }; var depth by remember { mutableStateOf(0f) }; val n = Sheet7.layers(k); val through = (depth * n + 0.02f).toInt().coerceIn(0, n); val end = through == n; val buzz = rememberBuzz(); val sound = LocalSounds.current; val set = rememberGeo(); val scope = rememberCoroutineScope(); val still = LocalStill.current; val closed = remember { Animatable(1f) }; var opened by remember { mutableStateOf(false) }; var tall by remember { mutableStateOf(1f) }; val folder = remember { Folder() }
    fun go(v: Float) { val was = through; depth = v.coerceIn(0f, 1f); val now = (depth * n + 0.02f).toInt(); if (now > was) { buzz(); sound.pop() } }
    val snip = remember(k) { if (k == 3) List(4) { P(0.72, 0.36) + P.polar(0.08, 90.0 * it) } else List(4) { P(0.6, 0.45) + P.polar(0.1, 90.0 * it) } }
    val say = if (opened) "$n holes: one for each layer." else if (end) "$k ${if (k == 1) "fold" else "folds"}, and the needle went through $n layers." else if (k == 1) "Folded once: push the needle through, and count the layers." else "Folded ${if (k == 2) "twice" else "three times"}: push the needle through again."
    BenchRoom(say, if (end && k > 1 && !opened) "Each fold 'doubles' the layers." else if (!end) "This is the packet from the side, drawn much thicker." else "", pad = { if (!end) QuietButton("Push for me", { if (still) go(1f) else scope.launch { Animatable(depth).animateTo(1f, tween(260 * n)) { go(value) } } }) else if (k < 3) MainButton("Fold it once more", { k++; depth = 0f; scope.launch { closed.snapTo(k.toFloat()) } }) else if (!opened) MainButton("Open it", { opened = true; scope.launch { if (still) closed.snapTo(0f) else closed.animateTo(0f, tween(2100)) } }) else MainButton("One more sheet", after) }) {
        if (opened) Canvas(Modifier.square().semantics { contentDescription = "The open sheet with $n holes" }) { mat(); with(folder) { sheet(sheetPlot(size, density), closed.value, 3, snip) } }
        else { Canvas(Modifier.fillMaxWidth().tall(280).onSizeChanged { tall = it.height.toFloat() }.testTag("needle").semantics { contentDescription = "A needle, $through of $n layers through" }.finger(onDown = { true }, onMove = { _, by -> go(depth + by.y / (tall * 0.62f)) })) { mat()
                drawRoundRect(Cut.sheet, Offset(11 * density, 11 * density), Size(size.width - 22 * density, size.height - 22 * density), androidx.compose.ui.geometry.CornerRadius(4 * density))
                val top = size.height * 0.30f; val h = min(size.height * 0.19f, size.height * 0.5f / n); val gap = h * 0.25f; val l = 26 * density; val r = size.width - 26 * density; val x = size.width * 0.5f
                for (i in 0 until n) { val y = top + i * (h + gap); val a = if (i % 2 == 0) Cut.orange else Cut.blue; val b = if (i % 2 == 0) Cut.blue else Cut.orange; val done = i < through; drawRect(a, Offset(l, y), Size(r - l, h / 2)); drawRect(b, Offset(l, y + h / 2), Size(r - l, h / 2)); if (done) { drawRect(Cut.sheet, Offset(x - 5 * density, y - 1), Size(10 * density, h + 2)); badge(set, "${i + 1}", Offset(x + 34 * density, y + h / 2), r = min(11f, h / density * 0.56f).dp) } }
                val tip = top - 14 * density + depth * (n * (h + gap) + 12 * density); clipRect(0f, 11 * density, size.width, size.height) { drawLine(Cut.shade, Offset(x, tip - 150 * density), Offset(x, tip), 3.4f * density, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.6f), Offset(x - density, tip - 150 * density), Offset(x - density, tip - 8 * density), density); drawCircle(Cut.line, 13 * density, Offset(x, maxOf(26 * density, tip - 62 * density))) } }
            Canvas(Modifier.fillMaxWidth().tall(120, 1.2f).semantics { contentDescription = "The packet from above, folded $k times" }) { mat(); with(folder) { val s = Size(size.height, size.height); val q = sheetPlot(s, density).let { Plot(it.rect.translate(Offset((size.width - s.width) / 2, 0f)), it.bounds) }; ghost(q); sheet(q, k.toFloat(), k, if (end) snip else null) } } } } }
