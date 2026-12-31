package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val WIDE = 7
/** Squared paper on a cutting mat, as big as fits: at most seven squares across, and as many up as there is room for. */
internal class Paper(val size: Size, px: Float) { val cell = min(size.width / (WIDE + 0.3f), size.height / 6.2f).coerceAtMost(62 * px); val rows = floor((size.height - 4 * px) / cell).toInt().coerceIn(5, 8); val left = (size.width - WIDE * cell) / 2; val top = (size.height - rows * cell) / 2
    fun cellAt(p: Offset): Cell? { val x = floor((p.x - left) / cell).toInt(); val y = rows - 1 - floor((p.y - top) / cell).toInt(); return if (x in 0 until WIDE && y in 0 until rows) x to y else null }
    fun corner(c: Cell) = Offset(left + c.first * cell, top + (rows - 1 - c.second) * cell)
    fun at(x: Double, y: Double) = Offset(left + (x * cell).toFloat(), top + ((rows - y) * cell).toFloat()) }
internal fun DrawScope.paper(p: Paper, line: Color, fade: Float) { if (fade <= 0f) return; val w = 1.dp.toPx(); for (i in 0..WIDE) drawLine(line.copy(alpha = line.alpha * fade), Offset(p.left + i * p.cell, p.top), Offset(p.left + i * p.cell, p.top + p.rows * p.cell), if (i % 7 == 0) 2 * w else w); for (i in 0..p.rows) drawLine(line.copy(alpha = line.alpha * fade), Offset(p.left, p.top + i * p.cell), Offset(p.left + WIDE * p.cell, p.top + i * p.cell), if (i % p.rows == 0) 2 * w else w) }

/** A small drawing of a mat, fitting its place. */
@Composable internal fun Small(cells: List<Cell>, says: String, side: Int, lit: Boolean, card: Card = Card.MANGO, modifier: Modifier = Modifier) = Canvas(modifier.size(side.dp).semantics { contentDescription = says }) { val n = Shapes.norm(cells); val w = n.maxOf { it.first } + 1; val h = n.maxOf { it.second } + 1; val k = min(size.width / (maxOf(w, 3) + 0.6f), size.height / (maxOf(h, 3) + 0.6f)); val o = Offset((size.width - w * k) / 2, (size.height + h * k) / 2)
    if (lit) drawRoundRect(Color(0x66FFD35C), cornerRadius = CornerRadius(8.dp.toPx())); for ((x, y) in n) { val at = o + Offset(x * k, -(y + 1) * k); drawRect(card.ins, at, Size(k, k)); drawRect(card.line, at, Size(k, k), style = Stroke(1.2f.dp.toPx())) } }

/** Six squares on paper and, when [f] is there, the same squares standing up from it. [rise]: 0 flat on the paper, 1 seen in space. */
@Composable internal fun BoxWithConstraintsScope.Workbench(cells: List<Cell>, onCells: (List<Cell>) -> Unit, f: Folder?, hour: Hour, clash: Set<Int>, edit: Boolean, most: Int = 6, card: Card = Card.MANGO, onRise: () -> Unit = {}) {
    val size = constraints.box(); val px = dp(1.dp); val paper = remember(size, px) { Paper(size, px) }; val path = remember { Path() }; val buzz = rememberBuzz(); val sounds = LocalSounds.current; val rise = remember(f) { mutableFloatStateOf(if (f?.still == true) 1f else 0f) }
    var carried by remember { mutableStateOf<Cell?>(null) }; var where by remember { mutableStateOf(Offset.Zero) }; var drew by remember { mutableIntStateOf(0) }
    rememberFrames(on = f != null && (f.busy || rise.floatValue < 1f)) { dt -> f!!.step(dt); if (rise.floatValue < 1f) rise.floatValue = min(1f, rise.floatValue + dt / 0.9f) }
    LaunchedEffect(f, rise.floatValue >= 1f) { if (f != null && rise.floatValue >= 1f) onRise() }
    fun toggle(c: Cell) { if (c in cells) { onCells(cells - c); buzz() } else if (cells.size < most) { onCells(cells + c); buzz(); sounds.pop() } }
    Canvas(Modifier.fillMaxSize().testTag("paper").semantics { contentDescription = "Squared paper with ${cells.size} squares on it" }.fingerFor(edit to f, { at -> drew = 0; carried = null; where = at; if (edit && f == null) paper.cellAt(at)?.let { c -> if (c in cells && cells.size == most) carried = c }; true },
        { at, by -> where = at; if (f != null) { f.eye.turn -= by.x / px * 0.5; f.eye.lift = (f.eye.lift + by.y / px * 0.35).coerceIn(10.0, 85.0) } else if (edit && carried == null) paper.cellAt(at)?.let { c -> val into = paper.corner(c) + Offset(paper.cell / 2, paper.cell / 2); if (c !in cells && cells.size < most && (at - into).getDistance() < paper.cell * 0.42f && (cells.isEmpty() || Shapes.joined(cells + c))) { drew++; onCells(cells + c); buzz(); sounds.pop() } } },
        { at, tapped -> val c = carried; carried = null; if (edit && f == null) paper.cellAt(at)?.let { to -> if (tapped) { if (drew == 0) toggle(to) } else if (c != null && to !in cells) { onCells(cells.map { if (it == c) to else it }); sounds.thud() } } })) {
        val u = ease(rise.floatValue.toDouble()); paper(paper, hour.ink.copy(alpha = 0.32f), if (f == null) 1f else (1 - u * 0.75).toFloat())
        if (f == null) { for (c in cells) if (c != carried) drawRect(Color(0x40000A12), paper.corner(c) + Offset(3 * px, 4 * px), Size(paper.cell, paper.cell))
            for (c in cells) { val at = if (c == carried) where - Offset(paper.cell / 2, paper.cell / 2) else paper.corner(c); val k = paper.cell; drawRect(card.ins, at, Size(k, k)); if (c == carried) { drawRect(SPLASH, at, Size(k, k), style = Stroke(3 * px)); continue }
                fun line(a: Offset, b: Offset, to: Cell, inX: Float, inY: Float) = if (to in cells && to != carried) drawLine(card.fold, at + a, at + b, 2.6f * px) else drawLine(card.cut, at + a + Offset(inX, inY), at + b + Offset(inX, inY), 3.4f * px)
                val w = 1.8f * px; line(Offset(0f, 0f), Offset(k, 0f), c.first to c.second + 1, 0f, w); line(Offset(0f, k), Offset(k, k), c.first to c.second - 1, 0f, -w); line(Offset(0f, 0f), Offset(0f, k), c.first - 1 to c.second, w, 0f); line(Offset(k, 0f), Offset(k, k), c.first + 1 to c.second, -w, 0f) } }
        else { val m = f.mat; val fs = f.faces(); val v = f.sight(size); val mx = m.cells.map { it.first + 0.5 }.average(); val my = m.cells.map { it.second + 0.5 }.average(); val about = V3(mx, my, 0.0) * (1 - u) + v.about * u; val mid = paper.at(mx, my) * (1 - u).toFloat() + Offset(size.width / 2, size.height / 2) * u.toFloat(); val w = sight(f.eye.turn * u, mix(90.0, f.eye.lift, u), about, mid, mix(paper.cell.toDouble(), v.plot.scale.toDouble(), u).toFloat())
            panels(w, m, fs, card, path, joined = if (m.closes && !f.busy && f.folded.size == 5) m.outer.toSet() else emptySet(), glow = if (f.busy || f.folded.size < 5) emptySet() else clash) } }
    if (edit && f == null) for (x in 0 until WIDE) for (y in 0 until paper.rows) key(x, y) { val c = x to y; val at = paper.corner(c); Box(Modifier.offsetPx(at, paper.cell, px).semantics { contentDescription = "Square ${x + 1}, ${y + 1}${if (c in cells) ", filled" else ""}"; onClick { toggle(c); true } }) }
}
internal fun Modifier.offsetPx(at: Offset, side: Float, px: Float) = offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }.size((side / px).dp)

private enum class Do { DRAW, BET, FOLD, TOLD, END }
/** Draw a mat of your own, say whether it closes, and fold it to see. */
@Composable internal fun GridWay(stage: Stage) { val hour = Hour.BENCH; val rng = stage.rng; val second = stage.depth >= 2; val goal = if (second) 2 else 3
    var cells by remember { mutableStateOf(if (second) Shapes.turned(Shapes.any(Shapes.mats.filter { Shapes.row(it) == 4 }, rng), 0, false).let { c -> val w = c.maxOf { it.first } + 1; val h = c.maxOf { it.second } + 1; c.map { it.first + (WIDE - w) / 2 to it.second + (5 - h) / 2 } } else emptyList()) }
    var now by remember { mutableStateOf(Do.DRAW) }; var f by remember { mutableStateOf<Folder?>(null) }; var bet by remember { mutableStateOf("") }; var kept by remember { mutableStateOf(emptyList<List<Cell>>()) }; var twin by remember { mutableIntStateOf(-1) }; var folds by remember { mutableIntStateOf(0) }; var clash by remember { mutableStateOf(emptySet<Int>()) }; val pose = remember { stage.pose() }
    /** Every shape folded so far, as it was drawn: what has been seen is not asked again. */
    var seen by remember { mutableStateOf(emptySet<List<Cell>>()) }; val old = cells.size == 6 && Shapes.norm(cells) in seen
    val fair = cells.size == 6 && Shapes.joined(cells); val four = fair && second && Shapes.row(cells) >= 4; val closes = fair && Shapes.closes(cells); val sounds = LocalSounds.current
    fun fold(said: String) { bet = said; val c = Lanterns.settled(cells); val g = Folder(Mat(c), (pose.tilt - 0.5) * 50 + if (rng.nextBoolean()) 24 else -24, 34.0, stage.still); f = g; clash = Shapes.clashes(c).flatten().toSet(); folds++; now = Do.FOLD; if (seen.none { Shapes.key(it) == Shapes.key(cells) }) stage.answered(Make.closes(Shapes.norm(cells)), said, guess = 0.5, look = outlook(cells), stage = 1); seen = seen + listOf(Shapes.norm(cells)); if (stage.still) g.foldAll() }
    fun told() { now = Do.TOLD; twin = -1; if (closes) { sounds.good(); val i = kept.indexOfFirst { Shapes.key(it) == Shapes.key(cells) }; if (i >= 0) twin = i else kept = kept + listOf(Shapes.norm(cells)) } else sounds.thud() }
    LaunchedEffect(f, f?.busy, now) { if (now == Do.FOLD && f != null && !f!!.busy && f!!.folded.size == 5) told() }
    val enough = kept.size >= goal || folds >= 4 && kept.isNotEmpty() || folds >= 7
    val say = when (now) { Do.DRAW -> if (four) (if (folds == 0) "This mat closes, and has 'four in a row'. Can you make one that has not?" else "There is still a row of four or more. Move squares until there is none.") else if (cells.size < 6) (if (cells.isEmpty()) "Draw a finger through 'six' squares, joined side to side." else "All 'six' must be joined side to side. ${6 - cells.size} to go.") else if (!fair) "One part has come off. Every square must be joined by a whole 'side'." else if (old) "You have folded this one already. Move a square to make a 'new' one." else "Fold it in your mind: does it 'close' into a box?"
        Do.BET, Do.FOLD -> "You say it ${if (bet == "yes") "'closes'" else "'stays open'"}. Up it goes."
        Do.TOLD -> if (closes) (if (twin >= 0) "It closes. But you have this one already, only 'turned'." else if (Shapes.row(cells) < 4) "It 'closes'${if (bet == "yes") "" else " after all"}, with no four in a row!" else if (bet == "yes") "It 'closes', as you said. One for the shelf." else "It 'closes' after all. One for the shelf.") else if (f?.mat?.torn?.isNotEmpty() == true) "'Four' panels round one point: it tears. A box corner takes only 'three'." else (if (bet == "no") "Right: the" else "The") + " striped panels want the 'same place', so the box stays open."
        Do.END -> if (second) "A row of four is not needed: 'five' of the 11 mats that close have none." else "Six squares join up in 35 ways, and only '11' of them close. You found ${when (kept.size) { 0 -> "none yet"; 1 -> "one"; else -> "${kept.size}" }}." }
    Place(say, hour, high = 128, pad = { 
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { for (i in 0 until maxOf(goal, kept.size)) { val k = kept.getOrNull(i); if (k == null) Canvas(Modifier.size(46.dp).semantics { contentDescription = "An empty place on the shelf" }) { drawRoundRect(hour.ink.copy(alpha = 0.35f), cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(1.5f.dp.toPx(), pathEffect = DASH)) } else Small(k, "A mat you found", 46, i == twin || now == Do.TOLD && twin < 0 && closes && i == kept.size - 1) } }
        when (now) { Do.DRAW -> Reach { if (fair && !four && !old) { Pick("It closes") { fold("yes") }; Pick("It stays open") { fold("no") } } else { Pick("Clear", enabled = cells.isNotEmpty()) { cells = emptyList() } } }
            Do.BET, Do.FOLD -> {}
            Do.TOLD -> Reach { if (kept.size < goal) Pick(if (closes) "Another one" else "Change it", on = !enough) { f = null; clash = emptySet(); if (closes && !second) cells = emptyList(); twin = -1; now = Do.DRAW; stage.asked() }; if (enough) Go("Go on") { now = Do.END } }
            Do.END -> Go("Keep it") { stage.done(Keep.grid(second, kept)) } } }) {
        Workbench(cells, { cells = it }, f, hour, clash, edit = now == Do.DRAW, onRise = { if (now == Do.FOLD) f?.foldAll(gap = 0.12) }) }
}
