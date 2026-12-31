package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.random.Random

// Five at a pull. A brick yard where leaves lie to dry: each metre of rake leaves one row of squares, and the rows stay drawn.

internal val YARD = Brush.verticalGradient(listOf(Color(0xFFFCE9DC), Color(0xFFF1C9B0)))
private val LEAF = Color(0xFF6F8F2B)

/** Bricks of the yard, made once for its size. */
internal class Bricks(size: Size, u: Float) { val lines = Path(); init { val h = 17 * u; val w = 44 * u; var y = 0f; var k = 0; while (y < size.height + h) { lines.moveTo(0f, y); lines.lineTo(size.width, y); var x = if (k % 2 == 0) 0f else -w / 2; while (x < size.width) { lines.moveTo(x, y); lines.lineTo(x, y + h); x += w }; y += h; k++ } } }
internal fun DrawScope.bricks(b: Bricks, u: Float) { drawRect(Color(0xFFD98A66)); drawPath(b.lines, Color(0xFFF0B899).copy(alpha = 0.75f), style = Stroke(2 * u)) }

/** Leaves lying anyhow, made once. */
private class Heap(v: V, l: Double, w: Double) { val a = Path(); val b = Path(); init { val r = Random(8); repeat((l * w * 16).toInt().coerceAtMost(520)) { k -> val c = v.at(r.nextDouble() * l, r.nextDouble() * w); val s = 5f * v.u / 40f * (0.8f + 0.6f * r.nextFloat()); val t = r.nextDouble() * 6.3; val e = Offset(kotlin.math.cos(t).toFloat(), kotlin.math.sin(t).toFloat()) * s; val n = Offset(-e.y, e.x) * 0.45f
    (if (k % 2 == 0) a else b).apply { moveTo(c.x - e.x, c.y - e.y); quadraticTo(c.x + n.x * 2, c.y + n.y * 2, c.x + e.x, c.y + e.y); quadraticTo(c.x - n.x * 2, c.y - n.y * 2, c.x - e.x, c.y - e.y) } } } }

/** A field [l] squares long and [raker].high squares deep. [per]: how wide one square is, in words for the ear. */
@Composable
internal fun BoxWithConstraintsScope.Yard(stage: Stage, l: Int, raker: Raker, turn: Double, on: Boolean, tiles: Boolean = false, edge: List<String>? = null, onRow: (Int) -> Unit = {}) {
    val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val w = raker.high; val side = if (edge == null) 34 * d else 54 * d * LocalDensity.current.fontScale.coerceAtLeast(1f); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val v = remember(wide, h, l, w) { V.fit(V.box(l.toDouble(), w) + P(l / 2.0, -0.09 * l), Rect(side, 36 * d, wide - side, h - 36 * d), turn, 60 * d) }
    val bricks = remember(wide, h) { Bricks(Size(wide, h), d) }; val heap = remember(v) { Heap(v, l.toDouble(), w) }; val told = remember(raker) { intArrayOf(0) }; val grab = remember { floatArrayOf(0f) }; val box = remember(v) { pathOf(V.box(l.toDouble(), w).map { v.at(it) }) }; val shape = remember { Path() }
    val awake = rememberAwake(); val time by rememberFrames(true, awake) { dt -> raker.pass(if (stage.still) 99f else dt * if (tiles) 3f else 1f); if (raker.rows > told[0]) { told[0] = raker.rows; sounds.note(240.0 + 40 * told[0], 130, 0.18f); buzz(); onRow(told[0]) } }
    Canvas(Modifier.fillMaxSize().testTag("yard").wakes(awake).semantics { contentDescription = "A field $l squares long. ${raker.rows} rows ${if (tiles) "laid" else "raked"}." }.fingerFor(on, onDown = { p -> raker.held = on; grab[0] = (w - v.back(p).y - raker.r).toFloat(); true }, onMove = { p, _ -> if (raker.held) raker.to(w - v.back(p).y - grab[0]) }, onUp = { _, tapped -> val was = raker.held; raker.held = false; if (tapped && was) raker.next() })) {
        val u = d; bricks(bricks, u); drawContext.canvas.save(); drawContext.canvas.translate(2 * u, 5 * u); drawPath(box, Color.Black.copy(alpha = 0.16f)); drawContext.canvas.restore(); val r = raker.r.toDouble()
        drawPath(box, if (tiles) Color(0xFFB9AFA5) else LEAF); if (!tiles && !raker.done) clipPath(box) { drawPath(heap.a, Color(0xFF9DBB45)); drawPath(heap.b, Color(0xFF4E6B1B)) }
        if (r > 0) { shape.trace(listOf(P(0.0, w - r), P(l.toDouble(), w - r), P(l.toDouble(), w), P(0.0, w)).map { v.at(it) }); drawPath(shape, if (tiles) Color(0xFFE3F1F4) else Color(0xFFD3E88E)); val n = raker.rows; val c = if (tiles) Color(0xFF4E8794) else Hue.weedLine; squares(v, l, 0, n, u, c, w)
            if (raker.done && w - n > 0.01) { for (i in 0..l) drawLine(c, v.at(i.toDouble(), w - n), v.at(i.toDouble(), 0.0), 1.6f * u); drawLine(c, v.at(0.0, 0.0), v.at(l.toDouble(), 0.0), 1.6f * u) }
            val step = if (tiles && v.u < 30 * u) (if (l > 5) 2 else 1) else 1; for (k in 1..n) if (k % step == 0 || k == n) label(set, "${k * l}", v.at(l - maxOf(0.5, if (tiles) 22.0 * u / v.u else 0.0), w - k + 0.5), u, Hue.inside, size = 15f); if (raker.done && w - n > 0.01) label(set, num((w * l * 2).toInt()), v.at(l - 0.5, (w - n) / 2), u, Hue.inside, size = 15f) }
        drawPath(box, Color(0xFF6B3A1E), style = Stroke(2.4f * u)); if (!raker.done) rake(v, l.toDouble(), w - r, u); if (edge != null) { val c = V.box(l.toDouble(), w); beside(set, v, c[2], c[3], edge[0], u, 22f); beside(set, v, c[3], c[0], edge[1], u) } } }

/** Marks on two sides only: every line across is drawn by the learner, and stays. */
@Composable
internal fun Missing(stage: Stage, l: Int, w: Int, onDone: () -> Unit) { val turn = remember { stage.sit(V.box(l, w)).turn }; val q = remember { Rows(l, 2 * w, Rows.Form.MARKS) }; var down by remember { mutableStateOf(emptySet<Int>()) }; val all = l + w - 2; val whole = down.size == all; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var looked by remember { mutableStateOf<org.navgurukul.geometry.core.learn.Look?>(null) }
    // Lines 0 until l − 1 go down, the others across.
    fun line(i: Int) = if (i < l - 1) P(i + 1, w) to P(i + 1, 0) else P(0, w - (i - l + 2)) to P(l, w - (i - l + 2))
    fun lay(i: Int) { if (i !in down) { down = down + i; sounds.note(300.0 + 30 * down.size, 90, 0.16f); buzz(); if (down.size == all) stage.asked() } }
    val run by rememberRun(said, stage.still, 1100); val say = when { said != null -> q.told(said!!); whole -> "Every line is there. How many squares are 'inside'?"; down.isEmpty() -> "Marks on two sides only. Draw a line 'across' from each, or tap it."; else -> "Keep going: ${if (all - down.size == 1) "one line" else "${all - down.size} lines"} to draw." }
    Ground(say, YARD, pad = { if (said != null) { Sum(q.sum); Go("Go on", onClick = onDone) } else if (whole) Keys(typed, { typed = it }) { said = it; if (it == q.answer) sounds.good() else sounds.thud(); stage.answered(q, it, stage = 1, look = looked, turned = 0.0) } }) {
        val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(wide, h) { V.fit(V.box(l, w), Rect(40 * d, 36 * d, wide - 40 * d, h - 36 * d), turn, 66 * d).also { looked = it.look(V.box(l, w), wide) } }; val bricks = remember(wide, h) { Bricks(Size(wide, h), d) }; val box = remember(v) { pathOf(V.box(l, w).map { v.at(it) }) }; val hold = remember { intArrayOf(-1) }; var far by remember { mutableStateOf(0f) }; val set = rememberGeo()
        val awake = rememberAwake(); val time by rememberFrames(true, awake)
        fun near(p: Offset) = (0 until all).filter { it !in down }.minByOrNull { (v.at(line(it).first) - p).getDistance() }?.takeIf { (v.at(line(it).first) - p).getDistance() < 38 * d } ?: -1
        Canvas(Modifier.fillMaxSize().testTag("marks").wakes(awake).semantics { contentDescription = "A yard with ${l - 1} marks along one side and ${w - 1} along the next. ${down.size} lines drawn." }.fingerFor(whole, onDown = { p -> hold[0] = if (whole) -1 else near(p); far = 0f; true }, onMove = { p, _ -> val i = hold[0]; if (i >= 0) { val (a, b) = line(i); far = (((v.back(p) - a) dot (b - a)) / ((b - a) dot (b - a))).toFloat().coerceIn(0f, 1f); if (far > 0.6f) { hold[0] = -1; far = 0f; lay(i) } } }, onUp = { p, tapped -> val i = if (tapped) near(p) else -1; hold[0] = -1; far = 0f; if (i >= 0) lay(i) })) {
            val u = d; bricks(bricks, u); drawContext.canvas.save(); drawContext.canvas.translate(2 * u, 5 * u); drawPath(box, Color.Black.copy(alpha = 0.16f)); drawContext.canvas.restore(); drawPath(box, Color(0xFFD3E88E)); val n = if (said == null) 0 else (run * w + 0.001f).toInt()
            for (k in 1..n) drawPath(pathOf(V.box(l, 1).map { v.at(it + P(0, w - k)) }), if (k % 2 == 1) Color(0xFFB4D45B) else Color(0xFFC4DF76))
            for (i in down) { val (a, b) = line(i); drawLine(Hue.weedLine, v.at(a), v.at(b), 2.6f * u, StrokeCap.Round) }
            hold[0].takeIf { it >= 0 && far > 0 }?.let { val (a, b) = line(it); drawLine(Hue.edge, v.at(a), v.at(mix(a, b, far.toDouble())), 3.4f * u, StrokeCap.Round) }
            drawPath(box, Color(0xFF6B3A1E), style = Stroke(3 * u)); for (i in 0 until all) { val (a, b) = line(i); val e = (b - a).unit; val on = i !in down; drawLine(if (on) Hue.edge else Hue.weedLine, v.at(a - e * 0.16), v.at(a + e * 0.16), 5 * u, StrokeCap.Round); if (on) drawCircle(Color.White.copy(alpha = 0.6f + 0.3f * kotlin.math.sin(time * 3f)), 12 * u, v.at(a), style = Stroke(2.2f * u)) }
            for (k in 1..n) label(set, "${k * l}", v.at(l - 0.5, w - k + 0.5), u, Hue.inside) }
        if (!whole) for (i in 0 until all) if (i !in down) QuietSpot("Draw line ${i + 1}", v.at(line(i).first)) { lay(i) } } }

@Composable
internal fun RakeWay(stage: Stage) { val deep = stage.depth >= 2; var at by remember { mutableIntStateOf(0) }; val r = stage.rng
    val size = remember { listOf(5 to 4, 6 to 3, 4 to 5, 5 to 3).filter { (l, w) -> l * w != 2 * (l + w) }.random(r) }; val tile = remember { listOf(10, 20, 25).random(r) }; val marks = remember { listOf(4 to 3, 5 to 3, 3 to 5).random(r) }; val q = remember { if (!deep) Make.rows(r, stage.world, Rows.Form.MARKS) else if (stage.suspects(Bug.SWAP) > 0.5) Make.rows(r, stage.world, Rows.Form.BARE) else Make.tiles(r, stage.world, false) }
    if (!deep) when (at) { 0 -> Pulls(stage, size.first, size.second.toDouble()) { at = 1 }; 1 -> Missing(stage, marks.first, marks.second) { at = 2 }; else -> AskView(stage, q) { stage.done(Keep.rows(size.first, 2 * size.second)) } }
    else when (at) { 0 -> Pulls(stage, 5, 2.5) { at = 1 }; 1 -> OneMetre(stage, tile) { at = 2 }; else -> AskView(stage, q) { stage.done(Keep.metre(tile)) } } }

/** One pull tells how many squares a row has. The learner says what all the pulls will make, and then pulls. */
@Composable
private fun Pulls(stage: Stage, l: Int, w: Double, onDone: () -> Unit) { val turn = remember { upright(stage.sit(V.box(l.toDouble(), w)).turn) }; val raker = remember { Raker(w) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val half = w % 1 > 0; val full = w.toInt(); val truth = num((l * w * 2).toInt()); val first = raker.rows >= 1; val asking = first && said == null; raker.cap = if (said == null) 1.0 else w; val q = remember { Rows(l, (w * 2).toInt(), if (half) Rows.Form.BARE else Rows.Form.MARKS) }; val sounds = LocalSounds.current; LaunchedEffect(asking) { if (asking) stage.asked() }
    val say = when { !first -> if (half) "This yard is $l m by '2½ m'. Pull the rake down 'one metre'." else "Pull the rake down 'one metre'. It leaves one row of squares."; asking -> if (half) "One 'row' of $l. The yard is 2½ m deep: how many squares in all?" else "A 'row' of $l. How many squares when all $full metres are raked?"
        !raker.done -> if (half) "Now rake the rest, to the very end." else "Now rake the rest. Watch the count."; said == truth -> if (half) "Yes. Two rows of $l, and 'half a row': $truth squares." else "Yes. $full 'rows' of $l make $truth."
        else -> if (half) "Two rows of $l make ${2 * l}. The last pull leaves $l 'half squares': ${num(l)} more." else "Every metre added $l. $full 'rows' of $l make $truth." }
    Ground(say, YARD, pad = { if (asking) Keys(typed, { typed = it }) { said = it; if (it == q.answer) sounds.good() else sounds.thud(); stage.answered(q, it, stage = 1) } else if (raker.done) { Sum("${num((w * 2).toInt())} × $l = '$truth m²'"); Go("Go on", onClick = onDone) } else Pick("Rake") { raker.next() } }) { Yard(stage, l, raker, turn, on = !asking, edge = if (half) listOf("$l m", "2½ m") else null) } }

/** One square metre, held close: tiles 10 cm wide need rows of ten, and ten rows. */
@Composable
internal fun OneMetre(stage: Stage, tile: Int, onDone: () -> Unit) { val n = 100 / tile; val turn = remember { upright(stage.sit(V.box(1, 1)).turn) }; val raker = remember { Raker(n.toDouble()) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val truth = "${n * n}"
    val asking = said == null; LaunchedEffect(Unit) { stage.asked() }; val q = remember { Tiles(1, 1, tile) }; val sounds = LocalSounds.current
    val say = when { asking -> "Just 'one' square metre. How many tiles, $tile cm wide, will cover it?"; !raker.done -> if (raker.rows == 0) "Lay them: pull the board down the square." else "$n in each 'row'. Pull on."; said == truth -> "Yes. $n 'rows' of $n: $truth tiles in one square metre."; said == "$n" -> "$n fill only one 'row'. It takes $n rows of them: $truth."; else -> "$n 'rows' of $n: $truth tiles in one square metre." }
    Ground(say, YARD, pad = { if (asking) Keys(typed, { typed = it }) { said = it; if (it == q.answer) sounds.good() else sounds.thud(); stage.answered(q, it, stage = 2) } else if (raker.done) { Sum("$n × $n = '$truth tiles'"); Go("Go on", onClick = onDone) } else Pick("Lay a row") { raker.next() } }) { Yard(stage, n, raker, turn, on = !asking, tiles = true, edge = listOf("1 m", "1 m")) } }
