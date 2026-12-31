package org.navgurukul.geometry.g31

import org.navgurukul.geometry.kit.geo.near
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.random.Random

// The game: The Big Tent. Pitch the circus's widest round tent, and cut no tree.

/** One field being played. Trees are numbered as they stand; a chalk line belongs to two trees, or in a walled yard to one corner. */
internal class Match(val puzzle: Puzzle) { val land = puzzle.field; val level = puzzle.level; val walled = level == 5; val plants by lazy { Fields.plants(land, puzzle.best) }
    var lines by mutableStateOf(land.given); var first by mutableStateOf<Int?>(null); var pole by mutableStateOf<P?>(null); var pitched by mutableStateOf<Tent?>(null); var pitches by mutableIntStateOf(0); var shown by mutableStateOf(false)
    val marks: List<P> get() = if (walled) land.walls else land.trees; val free get() = 3 - lines.size
    /** Two places on the fair line of a chalk mark. */
    fun line(l: Pair<Int, Int>): Pair<P, P> = if (walled) land.walls.let { w -> w[l.first] to halving(w[(l.first + w.size - 1) % w.size], w[l.first], w[(l.first + 1) % w.size]) } else fairLine(land.trees[l.first], land.trees[l.second])
    /** Tapping a tree starts a line or ends it. The same two again rub it out. Gives back false when three lines are there already. */
    fun chalk(i: Int): Boolean { if (walled) { val l = i to i; if (l in lines) { lines = lines - l; return true }; if (free == 0) return false; lines = lines + l; return true }
        val f = first; if (f == null) { first = i; return true }; first = null; if (f == i) return true; val l = minOf(f, i) to maxOf(f, i); if (l in lines) { if (l !in land.given) lines = lines - l; return true }; if (free == 0) return false; lines = lines + l; return true }
    val crossings: List<P> get() { val out = ArrayList<P>(); for (i in lines.indices) for (j in i + 1 until lines.size) { val (a, b) = line(lines[i]); val (c, d) = line(lines[j]); val p = meet(a, b, c, d) ?: continue; if (depth(p, land.walls) > 0.2 && out.none { it far p < 0.05 }) out += p }; return out }
    val wanted get() = lines.flatMap { listOf(it.first, it.second) }.distinct()
    fun open(at: P) = Tent(at, land.room(at), if (walled) land.walled(at, 1e-4) else land.touching(at, 1e-4))
    fun stop(t: Tent) = stopped(puzzle, t.pole, if (walled) emptyList() else wanted)
    /** Planting: how wide the widest tent still is with a tree at [p], and whether that is as small as one tree can make it. */
    fun after(p: P) = Fields.widest(land, tree = p)
    /** Trying every spot takes a slow phone a second, so the game asks for this away from the screen as soon as the field is there. */
    val least by lazy { plants.values.min() }
    /** Whether a widest tent of [r] after planting is as small as one tree can make it, as far as an eye could tell. */
    fun least(r: Double) = r <= least + 0.15 }
/** A tent this many steps from pole to edge, said as its whole width in metres. */
internal fun wide(r: Double) = num(2 * r * Meadow.STEP, 0)
internal const val TREES = "ABCDEFGH"

internal fun told(m: Match, t: Tent): Pair<String, String> { fun n(i: Int) = TREES[i].toString()
        val w = wide(t.r); return when (m.stop(t)) {
    Stop.WIDEST -> "'$w m' wide. No round tent in this ${if (m.walled) "yard" else "field"} is wider." to if (m.walled) "It touches three walls." else "${both(t.by.map(::n))} hold it on all sides."
    Stop.HIDDEN -> "${n(t.by.first { it !in m.wanted })} was 'nearer' than your trees. $w m." to "On whose side of the next line is your pole?"
    Stop.ONE -> "Only '${n(t.by.first())}' stops it: $w m." to "Step 'away' from it, and the tent grows."; Stop.TWO -> "'${n(t.by[0])}' and '${n(t.by[1])}' stop it: $w m." to "Slide along 'their' line, away from both."
    Stop.SMALLER -> (if (m.walled) "Three walls hold it: $w m." else "Three trees hold it: $w m.") to "But 'another' crossing has more room."
    Stop.WALL -> if (m.walled) "${if (t.by.size == 1) "One wall stops" else "Two walls stop"} it: $w m." to "Only 'three' walls can hold it still." else "The fence stops it: $w m." to "Move away from the fence." } }

@Composable internal fun BigTent(stage: Stage) { var level by remember { mutableIntStateOf((1 + (stage.level() * 4).toInt()).coerceIn(1, 4)) }; var n by remember { mutableIntStateOf(0) }; val m = remember(n) { Match(Fields.make(Random(stage.rng.nextInt()), level)) }; var keep by remember { mutableStateOf<Keepsake?>(null) }
    fun next(up: Boolean) { if (up) level = if (level == 6) 3 else level + 1; n++ }
    LaunchedEffect(n) { stage.asked() }
    if (m.level == 6) PlantOne(stage, m, n, { keep = it }, { next(false) }) { stage.done(keep) } else Pitching(stage, m, n, { keep = it }, ::next) { stage.done(keep) } }

@Composable private fun Pitching(stage: Stage, m: Match, n: Int, onKeep: (Keepsake) -> Unit, next: (Boolean) -> Unit, leave: () -> Unit) { val sound = LocalSounds.current; val buzz = rememberBuzz(); val t = m.pitched; val run = rememberRun(if (t == null) null else n * 100 + m.pitches, stage.still, 1300); val open = t != null && run.value >= 1f; val stop = t?.let(m::stop); val won = open && stop == Stop.WIDEST; var full by remember(n) { mutableStateOf(false) }; val span = remember { Span(P(-1.3, -1.3), P(21.3, 21.3)) }
    LaunchedEffect(t, open) { if (t != null && open) if (stop == Stop.WIDEST) { sound.good(); onKeep(Keepsake("The widest round tent is held by three ${if (m.walled) "walls" else "trees"} around it. Its pole stands where their fair lines cross.", if (m.walled) "same gap to three walls" else t.by.joinToString(" = ") { "P${TREES[it]}" }, "Your tent opened to ${wide(t.r)} m and touched ${if (m.walled) "three walls" else both(t.by.map { TREES[it].toString() })}.")) } else sound.thud() }
    fun tap(p: P) { if (t != null && !open || won || m.shown) return; val x = m.crossings.minByOrNull { it far p }; val i = m.marks.indices.minBy { m.marks[it] far p }; val far = m.marks[i] far p; if (x != null && (x far p) < 1.5 && (x far p) <= far) { m.pole = x; m.pitched = null; m.first = null; buzz() } else if (far < 1.7) { m.pitched = null; full = !m.chalk(i); sound.pop() } else if (depth(p, m.land.walls) > 0.3) { m.pole = p; m.pitched = null; m.first = null; sound.pop() } }
    fun pitch() { val p = m.pole ?: return; val o = m.open(p); if (m.pitches == 0 && m.level <= 4) report(stage, m, o); m.pitched = o; m.pitches++ }
    val say = if (won) told(m, t!!) else if (open) told(m, t!!) else if (m.shown) "Here: '${wide(m.puzzle.best.r)} m'. The fair lines of its three ${if (m.walled) "walls" else "trees"} cross at the pole." to "" else null
    val start = when { t != null -> "The canvas opens…" to ""; full -> "Three lines are all your chalk. Rub one out first." to ""; m.pole != null -> "The canvas opens until it meets ${if (m.walled) "a wall" else "a tree"}. Is this the 'widest' place?" to (if (m.free > 0 && !m.walled) "You may still chalk ${if (m.free == 1) "one line" else "${m.free} lines"}, to be sure." else ""); m.first != null -> "Now tap a second tree. Their whole 'fair line' appears." to ""
        m.crossings.isNotEmpty() -> "Tap a 'crossing' to stand the pole there." to ""; m.lines.size > m.land.given.size || m.lines.isNotEmpty() && m.level == 1 -> (if (m.walled) "That line is fair to 'two walls'. Tap another corner." else if (m.level == 1 && m.lines.size == 1) "Pitch the 'widest' round tent. Tap two trees for another 'fair line'." else "Fair to two trees. Now chalk another line that 'crosses' it.") to (if (m.level == 1 && m.lines.size == 1) "This line is fair to ${both(m.lines[0].toList().map { TREES[it].toString() })}." else "")
        else -> (if (m.walled) "Five walls, no trees. Where is the 'widest' tent? Tap a corner to chalk." else "Pitch the 'widest' round tent. Tap two trees to chalk their 'fair line'.") to (if (m.walled) "" else "Or tap the grass to stand the pole there.") }
    Place(Airs.fair, (say ?: start).first, (say ?: start).second, back = { morning() }, pad = { Reach { if (!won && !m.shown) { if (m.lines.size > m.land.given.size) Pick("Rub out a line") { m.lines = m.lines.dropLast(1); m.first = null; full = false; m.pitched = null }; if (m.pitches >= 3) Pick("Show me") { m.shown = true; m.pole = m.puzzle.best.pole; m.pitched = null; m.first = null } }; if (won || m.shown || m.pitches >= 3) Pick("Enough for now") { leave() } }
        if (won) Go("Next field") { next(true) } else if (m.shown) Go("Another field") { next(false) } else Go(if (m.pitches == 0) "Pitch the tent" else "Pitch again", m.pole != null && t == null) { pitch() } }) {
        Plane(span, "field", if (m.walled) "A yard with five walls" else "A fenced field with ${m.land.trees.size} trees", n, pad = 4, awake = rememberAwake(), onDown = { true }, onUp = { p, tapped -> if (tapped) tap(p) }, tags = { if (m.walled) emptyList() else letters(m, if (m.shown) m.puzzle.best else t, "t$n") },
            spots = { plot -> if (!won) { m.marks.forEachIndexed { i, p -> QuietSpot(if (m.walled) "Corner ${i + 1}" else "Tree ${TREES[i]}", plot.at(p)) { tap(p) } }; m.crossings.forEachIndexed { i, p -> QuietSpot("Crossing ${i + 1}", plot.at(p)) { m.pole = p; m.pitched = null; m.first = null } } } }) { plot -> val tent = if (m.shown) m.puzzle.best else t; val k = if (m.shown) 1f else part(run.value, 0f, 1f)
            meadow(plot, m.land); if (tent != null) tent(plot.at(tent.pole), plot.px(tent.r) * k, 0.96f, 0f); chalked(plot, m, if (tent != null) 0.55f else 1f); if (tent != null && k >= 1f) { val to = if (m.walled) m.land.walled(tent.pole, 1e-4).map { foot(tent.pole, m.land.walls[it], m.land.walls[(it + 1) % m.land.walls.size]) } else m.land.touching(tent.pole, 1e-4).map { m.land.trees[it] }; for (p in to) { side(plot, tent.pole, p, Color.White, 5.dp); side(plot, tent.pole, p, Airs.fair.glow, 2.5.dp) } }
            if (m.walled) m.land.walls.forEachIndexed { i, p -> drawCircle(Color.White, 8.dp.toPx(), plot.at(p)); drawCircle(if (m.lines.any { it.first == i }) Airs.fair.go else Color(0xFF7A5230), 6.dp.toPx(), plot.at(p)) } else grove(plot, m.land, { i -> if (i == m.first) 1f else if (open && t != null && i in t.by) 1f else 0f })
            if (tent == null) for (p in m.crossings) { drawCircle(Color(0x55000000), 9.dp.toPx(), plot.at(p), style = Stroke(3.dp.toPx())); drawCircle(Color.White, 8.dp.toPx(), plot.at(p), style = Stroke(2.5.dp.toPx())) }; m.pole?.let { pole(plot.at(it)) } } } }

/** The first pitch says something about "fair to three"; later ones only about patience. */
private fun report(stage: Stage, m: Match, o: Tent) { val three = m.puzzle.best.by.map { m.land.trees[it] }; val mean = centroid(three); val answer = said(m.puzzle.best.pole); val right = m.stop(o) == Stop.WIDEST; val given = if (right) answer else if ((o.pole far mean) < 0.6) said(mean) else said(o.pole)
    val q = Q("three-fair", 0.45 + 0.1 * (m.level - 1), answer, if (said(mean) != answer) mapOf(Bug.CENTRE to said(mean)) else emptyMap(), Task.Three(three, m.puzzle.best.pole, true, Duo.FIELD), minOf(3, m.level + 1), listOf(0.4, 0.07, 0.02, 0.01)[m.level - 1]); stage.answered(q, given, right, guess = q.luck, look = Look.of(three), stage = q.stage) }

/** Level 6, the other way round: one new tree that leaves the least room. */
@Composable private fun PlantOne(stage: Stage, m: Match, n: Int, onKeep: (Keepsake) -> Unit, next: () -> Unit, leave: () -> Unit) { val sound = LocalSounds.current; var p by remember(n) { mutableStateOf<P?>(null) }; var t by remember(n) { mutableStateOf<Tent?>(null) }; val run = rememberRun(if (t == null) null else n * 100 + m.pitches, stage.still, 1300); val open = t != null && run.value >= 1f; val won = open && remember(t) { m.least(t!!.r) }; val span = remember { Span(P(-1.3, -1.3), P(21.3, 21.3)) }; val best = m.puzzle.best
    fun put(q: P) { val k = P(kotlin.math.round(q.x).coerceIn(1.0, 19.0), kotlin.math.round(q.y).coerceIn(1.0, 19.0)); if (m.land.trees.any { it far k < 1.5 }) return; p = k; t = null; sound.pop() }
    LaunchedEffect(m) { withContext(Dispatchers.Default) { m.least } }
    LaunchedEffect(open) { if (open) if (won) { sound.good(); onKeep(Keepsake("The widest round place is held by three trees. A new tree in the right spot breaks it up.", "", "One tree cut the widest tent from ${wide(best.r)} m to ${wide(t!!.r)} m.")) } else sound.thud() }
    Place(Airs.fair, if (won) "Now '${wide(t!!.r)} m' is the widest, down from ${wide(best.r)}. No other spot does much better." else if (open) "A tent of '${wide(t!!.r)} m' still fits. Another spot leaves less." else if (p == null) "This tent is ${wide(best.r)} m wide. Plant 'one' tree to leave the least room." else "Where would the next tent go now? Move your tree, or let them pitch.", if (open && !won) "Look where it squeezed in." else "", back = { morning() }, pad = { Reach { if (!won && p != null && !open) Nudge("Tree") { d -> put(p!! + d) }; if (m.pitches >= 1 || won) Pick("Enough for now") { leave() } }
        if (won) Go("Next field") { next() } else Go("Let them pitch", p != null && t == null) { m.pitches++; t = m.after(p!!) } }) {
        Plane(span, "field", "A field with its widest tent", n, pad = 4, awake = rememberAwake(), onDown = { true }, onUp = { q, tapped -> if (tapped && !won && (t == null || open)) put(q) }, spots = { plot -> if (!won) { QuietSpot("The middle of the tent", plot.at(best.pole)) { put(best.pole) }; m.land.trees.forEachIndexed { i, q -> Standing("Tree ${TREES[i]}", plot.at(q)) } } }, tags = { letters(m, t ?: best, "p$n") }) { plot -> meadow(plot, m.land); val o = t
            if (o == null) tent(plot.at(best.pole), plot.px(best.r), if (p == null) 0.96f else 0.35f) else { drawCircle(Airs.fair.ink.copy(alpha = 0.35f), plot.px(best.r), plot.at(best.pole), style = Stroke(1.5.dp.toPx())); tent(plot.at(o.pole), plot.px(o.r) * part(run.value, 0f, 1f), 0.96f) }; grove(plot, m.land, { 0f }); p?.let { tree(plot.at(it), 9, 1f); plot.ink.dot(plot.at(it), 14.dp.toPx()) } } } }

/** The trees' letters. Beside a tent they stand on the side away from it: dark letters are lost on its stripes. */
private fun letters(m: Match, tent: Tent?, key: String) = m.land.trees.mapIndexed { i, p -> if (tent != null && (p far tent.pole) < tent.r + 3) near(TREES[i].toString(), p, (p - tent.pole).dir, Airs.fair.ink, 20f, key = "$key$i ${tent.pole.x} ${tent.pole.y}") else name(TREES[i].toString(), p, Airs.fair.ink, 20f, key = "$key$i") }

/** Something a screen reader can find on the field, with nothing to press. */
@Composable private fun Standing(says: String, at: Offset) = Box(Modifier.offset { IntOffset(at.x.toInt() - 12.dp.roundToPx(), at.y.toInt() - 12.dp.roundToPx()) }.size(24.dp).semantics { contentDescription = says })

private fun DrawScope.morning() { val w = size.width; val h = size.height; for (i in 0..5) drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.10f), w * 0.35f, Offset(w * (0.1f + 0.2f * i), h * (if (i % 2 == 0) 0.98f else 0.04f))) }
/** Grass, mown rings and a fence, or the walls of a yard. */
private fun DrawScope.meadow(plot: Plot, m: Meadow) { val o = trace(plot, m.walls); drawPath(o, Color(0xFF9BCB62)); clipPath(o) { val c = plot.at(P(10, 10)); var r = plot.px(2.0); var i = 0; while (r < plot.px(16.0)) { drawCircle(Color(if (i % 2 == 0) 0xFF8FC157 else 0xFFA6D36F).copy(alpha = 0.55f), r, c, style = Stroke(plot.px(1.0))); r += plot.px(1.0); i++ } }
    val brick = m.walls.size != 4; drawPath(o, Color(if (brick) 0xFF8E3B24 else 0xFF7A5230), style = Stroke((if (brick) 8 else 4).dp.toPx(), join = StrokeJoin.Round)); if (!brick) for (i in m.walls.indices) { val a = plot.at(m.walls[i]); val b = plot.at(m.walls[(i + 1) % 4]); for (k in 0..9) { val q = a + (b - a) * (k / 10f); drawCircle(Color(0xFFFFF3DA), 3.6.dp.toPx(), q); drawCircle(Color(0xFF7A5230), 2.2.dp.toPx(), q) } }; for (i in m.walls.indices) plot.ink.line(plot.at(m.walls[i]), plot.at(m.walls[(i + 1) % m.walls.size]), 3.dp.toPx()) }
private fun DrawScope.grove(plot: Plot, m: Meadow, lit: (Int) -> Float) = m.trees.forEachIndexed { i, p -> tree(plot.at(p), i, lit(i)); plot.ink.dot(plot.at(p), 12.dp.toPx()) }
private fun DrawScope.chalked(plot: Plot, m: Match, alpha: Float) = clipPath(trace(plot, m.land.walls)) { for (l in m.lines) { val (a, b) = m.line(l); val u = (b - a).unit * 40.0; val s = plot.at(if (m.walled) a else a - u); val e = plot.at(a + u); drawLine(Color(0xFF3C6A22).copy(alpha = 0.5f * alpha), s, e, 6.dp.toPx(), StrokeCap.Butt); drawLine(Color.White.copy(alpha = alpha), s, e, 3.dp.toPx(), StrokeCap.Butt); plot.ink.line(s, e, 3.dp.toPx()) }; if (!m.walled) for (l in m.lines) { val a = plot.at(m.land.trees[l.first]); val b = plot.at(m.land.trees[l.second]); drawLine(Color.White.copy(alpha = 0.55f * alpha), a, b, 1.5.dp.toPx(), pathEffect = GAPS) } }
private val GAPS = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9f, 8f))
private fun DrawScope.pole(at: Offset) = set(at) { drawCircle(Color(0x44000000), 7f, Offset(2f, 3f)); drawCircle(Color.White, 7f, Offset.Zero); drawCircle(Airs.fair.go, 4.5f, Offset.Zero); drawRect(Airs.fair.go, Offset(0f, -22f), Size(2f, 20f)); drawPath(PENNANT, Airs.fair.go) }
private val PENNANT = androidx.compose.ui.graphics.Path().apply { moveTo(2f, -22f); lineTo(15f, -17f); lineTo(2f, -12f); close() }
