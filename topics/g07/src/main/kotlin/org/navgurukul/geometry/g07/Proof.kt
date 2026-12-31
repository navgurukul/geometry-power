package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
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

/** Two tasks where nothing can be recognised, only worked out: a shape made to order, or the least that must be painted. */
@Composable internal fun Proof(stage: Stage) { val twins = remember { stage.rng.nextBoolean() }; if (twins) TwoTwins(stage) else LazyPainter(stage) }

// ---- Two twins ----

private val TRI = Join.TRI
/** Where the loose triangle waits. */
private fun waiting(over: Boolean) = TRI.map { if (over) P(it.x - 4.3, -it.y - 0.35) else P(-it.x - 0.3, -it.y - 0.35) }
/** Two equal triangles, 3, 4 and 5 cm. Drag one to a side of the other, or tap that side; it can be flipped over. */
@Composable internal fun TwoTwins(stage: Stage) { var n by remember { mutableIntStateOf(0) }; key(n) { val goal = remember { TwinShape(folds = n == 1) }; var over by remember { mutableStateOf(false) }; var join by remember { mutableStateOf<Join?>(null) }; var said by remember { mutableStateOf<Join?>(null) }; var drag by remember { mutableStateOf<Offset?>(null) }; val turn = remember { Animatable(0f) }; val zoom = remember { Animatable(0f) }; val pens = rememberPens(); val set = rememberGeo(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(Unit) { stage.asked() }
    fun plot(s: Size): Plot { val a = P(-4.5, -3.9); val b = P(4.5, 4.3); val c = said?.shape; val z = zoom.value.toDouble(); val r = (c?.reach ?: 1.0) * 1.05; return Plot.fit(if (c == null) Span(a, b) else Span(a + (c.middle - P(r, r) - a) * z, b + (c.middle + P(r, r) - b) * z), s, 22 * dp) }
     fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
    fun put(side: Int) { if (said == null) { join = Join(side, over); buzz(); sound.thud() } }
    fun hand() { val j = join ?: return; said = j; val ok = goal.right(j); if (ok) sound.good(); stage.answered(goal, goal.write(j), correct = ok, guess = if (n == 0) 0.33 else 0.17, look = Look.of(j.shape.ps), stage = 3, turned = 180.0) }
    LaunchedEffect(said) { val j = said; if (j != null) { if (still) zoom.snapTo(1f) else zoom.animateTo(1f, tween(450)); val by = 180f; if (still) turn.snapTo(by) else turn.animateTo(by, tween(1500)) } }
    val round by remember { derivedStateOf { turn.value > 179.9f } }; val j = said; val end = j != null && round; val ok = j != null && goal.right(j); val turns = j != null && j.shape.up == 2; val folds = j != null && j.shape.down > 0
    val say = when { j == null && n == 0 -> "Make a shape that a 'half turn' leaves the same, but no 'fold' does."; j == null -> "Now make one that a 'half turn' and a 'fold' both leave the same."; !end -> "Give it a half turn."; ok && n == 0 -> "Yes, a parallelogram: 2 ways up, no fold line."; ok -> "Yes, a rectangle: 2 ways up, 2 fold lines."; turns && folds -> "It turns onto itself, but it folds too: a rectangle."; turns -> "It turns onto itself, but no fold matches."; else -> "This one folds, but the half turn does not bring it home." }
    val under = if (j == null) (if (join == null) "Drag the loose triangle, or tap a side." else "") else if (end && !ok) (if (n == 0) "Not flipped, joined on the 3 or 4, it does." else "Not flipped, joined on the 5, it does both.") else ""
    BenchRoom(say, under, pad = { if (j == null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton("Flip it", { over = !over; join = join?.copy(over = over) }); MainButton("This shape", { hand() }, enabled = join != null) } else MainButton(if (n == 0) "One more" else "Done", { if (n == 0) n = 1 else stage.done() }, enabled = end) }) {
        Box(Modifier.square()) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("twins").semantics { contentDescription = "Two equal triangles" + (join?.let { ", joined, $it" } ?: ", apart") }.finger(
                onDown = { at -> val q = plot().back(at); val loose = join?.second ?: waiting(over); if (said != null) false else if (holds(loose, q) || centroid(loose) far q < 1.1) { drag = Offset.Zero; true } else { val s = (0..2).minBy { gapToPiece(q, TRI[it], TRI[(it + 1) % 3]) }; if (gapToPiece(q, TRI[s], TRI[(s + 1) % 3]) < 1.2) put(s); true } },
                onMove = { _, by -> drag = drag?.plus(by) }, onUp = { _, tapped -> val d = drag; drag = null; if (d != null && !tapped) { val c = centroid(join?.second ?: waiting(over)); val p = plot(); val now = p.back(p.at(c) + d); val s = (0..2).minBy { centroid(Join(it, over).second) far now }; if (centroid(Join(s, over).second) far now < 2.3) put(s) else join = null } })) {
                bench(); val p = plot(size); val m = said?.shape?.middle; val a = turn.value.toDouble(); fun go(ps: List<P>) = if (m != null && a > 0) ps.map { spin(it, m, a) } else ps
                 val loose = go(join?.second ?: waiting(over)); val fixed = go(TRI)
                with(pens) { if (said != null) hole(p, said!!.shape.ps); val up = drag; if (up == null) paper(p, loose, over = over, lift = if (join == null) 3f else 0f); paper(p, fixed); if (up != null) { val shifted = Plot(p.rect.translate(up), p.bounds); paper(shifted, loose, over = over, lift = 8f) }
                    if (end && said!!.shape.down > 0) for ((s, e) in said!!.shape.folds) crease(p, said!!.shape.ps, s, e, true) }
                val c = p.at(centroid(TRI)); if (said == null) for (i in 0..2) { val h = p.at(mid(TRI[i], TRI[(i + 1) % 3])); badge(set, "${listOf(4, 5, 3)[i]}", h, r = 11.dp) } }
            if (box != IntSize.Zero && said == null) { val p = plot(); for (i in 0..2) QuietSpot("side ${listOf(4, 5, 3)[i]}", p.at(mid(TRI[i], TRI[(i + 1) % 3]))) { put(i) } } } } } }

// ---- The lazy painter ----

private val PAINT = Color(0xFFD6276A); private val COPY = Color(0xFFF6A9C5); private val GLAZE = Color(0xFFFFF6E3)
/** Paint a few wedges; the app copies them by every flip and turn the tile allows. */
@Composable internal fun LazyPainter(stage: Stage) { val tiles = remember { Tile.all().let { a -> listOf(a[0], a[1 + stage.rng.nextInt(2)]) }.map { t -> Tile(t.name, t.cut.posed(stage.pose(), stage.rng)) } }; var n by remember { mutableIntStateOf(0) }; key(n) { val tile = tiles[n]; val p = remember { Painter(tile) }; val on = remember { mutableStateListOf<Int>() }; var again by remember { mutableStateOf(false) }; var run by remember { mutableIntStateOf(0) }; var laid by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<Set<Int>?>(null) }; var shown by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val dp = LocalDensity.current.density; var box by remember { mutableStateOf(IntSize.Zero) }; val moves = tile.moves.size; val busy = run > 0 && laid < moves; val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { stage.asked() }
    fun copy() { run++; laid = 0; scope.launch { for (i in 1..moves) { if (!still) delay(if (i == 1) 200L else 420L); laid = i; sound.pop() }
        val set = on.toSet(); if (tile.covers(set) && !p.right(set) && !again) again = true else { val ok = p.right(set); if (ok) sound.good(); said = set; stage.answered(p, p.write(set), correct = ok, hints = if (again) 1 else 0, guess = 0.05, look = Look.of(tile.cut.ps), stage = 3) } } }
    fun flip(i: Int) { if (busy || said != null) return; if (run > 0) { run = 0; laid = 0 }; buzz(); if (!on.remove(i)) on += i }
    val s = said; val ok = s != null && p.right(s); val gaps = s != null && !tile.covers(s)
    val say = when { shown -> "This much is enough: 1 of $moves equal parts."; s == null && !busy && again && run > 0 -> "That fills it. Could you paint 'less'?"; s == null && !busy && n == 0 -> "Paint as 'little' as you can: each flip and turn of the tile copies it."; s == null && !busy -> "Another tile: again, fill it with the 'least' paint."; busy -> "Copy ${maxOf(laid, 1)} of $moves."; ok -> "Full, from 1 of $moves equal parts: less would leave gaps."; gaps -> "Some parts got no paint."; else -> "That fills it, but less would do too." }
    val under = when { shown || ok -> if (tile.cut.down == 0) "$moves turns and no fold line: $moves copies." else "${tile.cut.up} turns and ${tile.cut.down} flips make $moves copies."; s == null && !busy && on.isEmpty() -> "Tap a part to paint it."; else -> "" }
    BenchRoom(say, under, pad = { if (s == null) MainButton("Copy it", { copy() }, enabled = on.isNotEmpty() && !busy && !(run > 0 && laid >= moves)) else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (!ok && !shown) QuietButton("Show me", { shown = true; on.clear(); val left = tile.wedges.indices.toMutableList(); while (left.isNotEmpty()) { val i = left[0]; on += i; left.removeAll(tile.covered(setOf(i))) } }); MainButton(if (n == 0) "Another tile" else "Done", { if (n == 0) n = 1 else stage.done() }) } }) {
        Box(Modifier.square()) { val path = remember { Path() }; fun plot(s: Size) = roundPlot(tile.cut, s, 24 * dp)
         fun wedge(at: Offset): Int? { val q = plot(Size(box.width.toFloat(), box.height.toFloat())).back(at); return tile.wedges.indices.firstOrNull { holds(tile.wedges[it], q) } }
            Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("tile").semantics { contentDescription = "A tile in ${tile.wedges.size} parts, ${on.size} painted" }.finger(onDown = { true }, onUp = { at, _ -> wedge(at)?.let { flip(it) } })) {
                bench(); val q = plot(size); val set = on.toSet(); val got = if (run == 0 && !shown) emptySet() else if (shown) tile.covered(set) else (0 until laid).flatMap { tile.copied(set, it) }.toSet()
                fun shape(ps: List<P>): Path { path.rewind(); ps.forEachIndexed { i, x -> val o = q.at(x); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); return path }
                drawPath(shape(tile.cut.ps), GLAZE); for (i in tile.wedges.indices) { val w = shape(tile.wedges[i]); if (i in set) { drawPath(w, PAINT); clipPath(w) { var x = 0f; while (x < size.width * 2) { drawLine(Color.White.copy(alpha = 0.35f), Offset(x, 0f), Offset(x - size.height, size.height), 2 * density); x += 9 * density } } } else if (i in got) drawPath(w, COPY); drawPath(w, Cut.pencil.copy(alpha = 0.55f), style = Stroke(1.3f * density, join = StrokeJoin.Round)) }
                drawPath(shape(tile.cut.ps), Cut.line, style = Stroke(3 * density, join = StrokeJoin.Round)); drawCircle(Cut.line, 4 * density, q.at(tile.cut.middle)); if (s != null && gaps && !shown) for (i in tile.wedges.indices) if (i !in got) crossMark(q.at(centroid(tile.wedges[i])), 7 * density, Cut.orangeDeep) }
            if (box != IntSize.Zero && s == null) { val q = plot(Size(box.width.toFloat(), box.height.toFloat())); for (i in tile.wedges.indices) QuietSpot("part ${i + 1}", q.at(centroid(tile.wedges[i])), 40.dp) { flip(i) } } } } } }
