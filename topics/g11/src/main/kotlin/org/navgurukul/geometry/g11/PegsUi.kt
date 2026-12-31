package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietSpot

import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.square
import org.navgurukul.geometry.kit.wakes

/** A teal board with brass pegs and one rubber band. */
internal object Brass { val ground = Color(0xFF0A3A40); val board = Color(0xFF14606A); val edge = Color(0xFF0A2C31); val light = Color(0xFF1F7A85); val ink = Color(0xFFFFF6E0); val glow = Color(0xFFFFD27A); val peg = Color(0xFFE9B949); val pegLight = Color(0xFFFFF0B8); val pegDark = Color(0xFF8A5E10); val band = Color(0xFFFF6B57); val bandDark = Color(0xFFB5311F); val bandLight = Color(0xFFFFC2B5); val main = Color(0xFFD8452F) }

internal fun DrawScope.brass(c: Offset, r: Float) { drawCircle(Color.Black.copy(alpha = 0.28f), r, c + Offset(1.5f, 5f)); drawCircle(Brass.pegDark, r, c); drawCircle(Brass.peg, r * 0.86f, c); drawCircle(Brass.pegLight, r * 0.34f, c - Offset(r * 0.28f, r * 0.3f)) }
internal fun DrawScope.band(ps: List<Offset>, fill: Float = 0.24f) { val w = 8.dp.toPx(); val p = outline(ps); drawPath(p, Color(0xFFFFE9C9).copy(alpha = fill)); drawPath(outline(ps.map { it + Offset(1f, 6f) }), Color.Black.copy(alpha = 0.22f), style = Stroke(w, join = StrokeJoin.Round)); drawPath(p, Brass.bandDark, style = Stroke(w, join = StrokeJoin.Round)); drawPath(p, Brass.band, style = Stroke(w * 0.72f, join = StrokeJoin.Round)); drawPath(p, Brass.bandLight.copy(alpha = 0.8f), style = Stroke(w * 0.18f, join = StrokeJoin.Round)) }

/**
 * A rubber band round four pegs. Pull a corner to another peg, or tap the corner and then the peg. Where the band would cross itself or lie flat it slips back.
 * A small square mark sits in every corner that is exactly square, when [marks]. The corners in [broken] are ringed. With [onCorner] the pegs stay and a corner can be pointed at. The corners in [nailed] cannot be pulled.
 */
@Composable internal fun PegBoard(q: List<Pegs.Peg>, modifier: Modifier, live: Boolean = true, marks: Boolean = true, broken: Set<Int> = emptySet(), nailed: Set<Int> = emptySet(), shown: Set<Int> = emptySet(), prints: List<List<Pegs.Peg>> = emptyList(), onCorner: ((Int) -> Unit)? = null, onSlip: () -> Unit = {}, onLoop: (List<Pegs.Peg>) -> Unit) = BoxWithConstraints(modifier) {
    val d = LocalDensity.current; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(box) { val side = minOf(box.width, box.height); val m = side * 0.13f; val l = (box.width - side) / 2; val t = (box.height - side) / 2; Plot(Rect(l + m, t + m, l + side - m, t + side - m), Span(P(0, 0), P(4, 4))) }
    val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); var held by remember { mutableIntStateOf(-1) }; var picked by remember { mutableIntStateOf(-1) }; var at by remember { mutableStateOf(Offset.Zero) }; var over by remember { mutableStateOf<Pegs.Peg?>(null) }
    val now = q.indices.map { i -> if (i == held) (over?.let { plot.at(it.p) } ?: at) else animateOffsetAsState(plot.at(q[i].p), if (still) snap() else spring(0.42f, 620f), label = "corner").value }
    fun peg(o: Offset, within: Float): Pegs.Peg? = (0 until 25).map { Pegs.Peg(it % 5, it / 5) }.minBy { (plot.at(it.p) - o).getDistance() }.takeIf { (plot.at(it.p) - o).getDistance() < within }
    fun put(i: Int, to: Pegs.Peg) { val n = q.toMutableList().also { it[i] = to }; if (to == q[i]) return; if (Pegs.good(n)) { sound.note(330.0 + 40 * to.y, 150, 0.2f); buzz(); onLoop(n) } else { sound.thud(); onSlip() } }
    fun tap(p: Pegs.Peg) { val c = q.indexOf(p); if (onCorner != null) { if (c >= 0) onCorner(c) } else if (live) { if (c >= 0) { if (c !in nailed) picked = if (picked == c) -1 else c } else if (picked >= 0) { put(picked, p); picked = -1 } } }
    val awake = rememberAwake(); LaunchedEffect(broken) { awake.stir() }; val pulse = rememberFrames(broken.isNotEmpty() && !still, awake)
    Canvas(Modifier.fillMaxSize().wakes(awake).testTag("pegs").semantics { contentDescription = "A peg board. The band goes round four pegs." }.finger(
        onDown = { o -> val c = if (live && onCorner == null) q.indices.filter { it !in nailed }.minBy { (plot.at(q[it].p) - o).getDistance() }.takeIf { (plot.at(q[it].p) - o).getDistance() < plot.px(0.55) } else null; held = c ?: -1; at = if (c != null) plot.at(q[c].p) else o; over = if (c != null) q[c] else null; live || onCorner != null },
        onMove = { o, _ -> if (held >= 0) { at = o; val n = peg(o, plot.px(0.33)); if (n != over) { if (n != null) buzz(); over = n } } },
        onUp = { o, tapped -> val h = held; held = -1; if (tapped) peg(o, plot.px(0.5))?.let(::tap) else if (h >= 0) { picked = -1; peg(o, plot.px(0.75))?.let { put(h, it) } }; over = null })) {
        val r = CornerRadius(20.dp.toPx()); drawRoundRect(Brass.edge, Offset(0f, 5.dp.toPx()), size, r); drawRoundRect(Brass.board, cornerRadius = r); drawRoundRect(Brass.light, Offset(3.dp.toPx(), 3.dp.toPx()), Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), CornerRadius(17.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        for (p in prints) drawPath(outline(p.map { plot.at(it.p) }), Brass.glow.copy(alpha = 0.30f), style = Stroke(1.6.dp.toPx()))
        val on = if (held >= 0) over?.let { o -> q.toMutableList().also { it[held] = o } } else q
        for (i in 0 until 25) { val p = Pegs.Peg(i % 5, i / 5); if (on == null || p !in on) brass(plot.at(p.p), 5.5.dp.toPx()) }
        band(now); val square = if (on != null && Pegs.good(on) && now.withIndex().all { (i, o) -> (o - plot.at(on[i].p)).getDistance() < 6 }) Pegs.square(on) else emptyList()
        for (i in square) if (marks || i in shown) { val c = on!!; corner(plot, c[(i + 3) % 4].p, c[i].p, c[(i + 1) % 4].p, Brass.ink, size = minOf(19f, plot.px(minOf(c[i].p far c[(i + 3) % 4].p, c[i].p far c[(i + 1) % 4].p)) * 0.27f / density).dp) }
        for ((i, o) in now.withIndex()) { if (i in nailed) { val z = 11.dp.toPx(); drawRoundRect(Brass.pegDark, o - Offset(z, z), Size(2 * z, 2 * z), CornerRadius(4.dp.toPx())); drawRoundRect(Brass.pegLight, o - Offset(z, z), Size(2 * z, 2 * z), CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx())) } else if (live && onCorner == null) drawCircle(Color.White.copy(alpha = if (i == picked || i == held) 0.42f else 0.14f), (if (i == held) 27 else 20).dp.toPx(), o); if (i in broken) drawCircle(Brass.glow, (17 + 3 * kotlin.math.sin(pulse.value * 6)).dp.toPx(), o, style = Stroke(3.dp.toPx())); brass(o, 7.5.dp.toPx()) }
    }
    for (i in 0 until 25) { val p = Pegs.Peg(i % 5, i / 5); val c = q.indexOf(p); if (live || onCorner != null && c >= 0) QuietSpot("peg ${p.x + 1} across, ${p.y + 1} up" + if (c in nailed) ", nailed corner" else if (c >= 0) ", band corner" else "", plot.at(p.p), with(d) { plot.px(0.8).toDp() }) { tap(p) } }
}
/** Moves the band to these pegs, as a hand would do it by pulling one corner after another. Used by tests and by "show me". */
internal fun Pegs.Peg.spoken() = "peg ${x + 1} across, ${y + 1} up"

private val HOOKS = listOf("equal sides, sits flat", "equal sides, on a corner", "long, sits flat", "long, on a corner")
/** Four hooks, one for each look a rectangle can have here. An empty one only shows its nail. */
@Composable private fun Hooks(made: List<List<Pegs.Peg>>, last: Int, modifier: Modifier) = Canvas(modifier.height(74.dp).semantics { contentDescription = "Four hooks. " + (0..3).joinToString(". ") { k -> made.count { Pegs.look(it) == k }.let { n -> if (n == 0) "One is empty" else "$n ${HOOKS[k]}" } } }) {
    val w = size.width / 4; for (k in 0..3) { val c = Offset(w * (k + 0.5f), size.height * 0.56f); val mine = made.filter { Pegs.look(it) == k }; val s = minOf(w * 0.84f, size.height * 0.80f)
        for ((i, q) in mine.takeLast(3).withIndex()) { val o = c + Offset(((mine.takeLast(3).size - 1 - i) * 5).dp.toPx(), -((mine.takeLast(3).size - 1 - i) * 4).dp.toPx()); val a = Offset(o.x - s / 2, o.y - s / 2); drawRoundRect(Color.Black.copy(alpha = 0.25f), a + Offset(0f, 4f), Size(s, s), CornerRadius(8.dp.toPx())); drawRoundRect(Wood.paper, a, Size(s, s), CornerRadius(8.dp.toPx()))
            if (i == mine.takeLast(3).size - 1) mini(q, a, s) }
        if (mine.isEmpty()) drawRoundRect(Brass.light, Offset(c.x - s / 2, c.y - s / 2), Size(s, s), CornerRadius(8.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = DASHES)); if (k == last) drawRoundRect(Brass.glow, Offset(c.x - s / 2 - 3, c.y - s / 2 - 3), Size(s + 6, s + 6), CornerRadius(10.dp.toPx()), style = Stroke(2.5.dp.toPx())); brass(Offset(c.x, c.y - s / 2), 4.5.dp.toPx()) } }

/** Paper cards with what was found, and one more place that is always empty: how many there are is not told. */
@Composable private fun Cards(made: List<List<Pegs.Peg>>, more: Boolean, modifier: Modifier) = Canvas(modifier.height(74.dp).semantics { contentDescription = if (made.isEmpty()) "No rectangle hangs yet" else "${made.size} hang: " + made.joinToString(", ") { if (Pegs.look(it) < 2) "one with equal sides" else "a long one" } }) {
    val w = minOf(size.width / 4, 84.dp.toPx()); val s = minOf(w * 0.84f, size.height * 0.80f); val n = made.size + if (more) 1 else 0; for (k in 0 until n) { val c = Offset(size.width / 2 + w * (k - (n - 1) / 2f), size.height * 0.56f); val a = Offset(c.x - s / 2, c.y - s / 2)
        if (k < made.size) { drawRoundRect(Color.Black.copy(alpha = 0.25f), a + Offset(0f, 4f), Size(s, s), CornerRadius(8.dp.toPx())); drawRoundRect(Wood.paper, a, Size(s, s), CornerRadius(8.dp.toPx())); mini(made[k], a, s) } else drawRoundRect(Brass.light, a, Size(s, s), CornerRadius(8.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = DASHES)); brass(Offset(c.x, c.y - s / 2), 4.5.dp.toPx()) } }
private val DASHES = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
/** A band drawn small in the middle of a card. */
private fun DrawScope.mini(q: List<Pegs.Peg>, a: Offset, s: Float) { val plot = Plot(Rect(a.x + s * 0.14f, a.y + s * 0.16f, a.x + s * 0.86f, a.y + s * 0.88f), Span(P(0, 0), P(4, 4))); val mid = P((q.minOf { it.x } + q.maxOf { it.x }) / 2.0 - 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2.0 - 2); val ps = q.map { plot.at(it.p - mid) }; drawPath(outline(ps), Brass.band.copy(alpha = 0.4f)); drawPath(outline(ps), Brass.bandDark, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round)) }

private enum class Sill { FIND, ARGUE, LONE, END }
/**
 * For someone who comes back: two corners are nailed down on a slant. Every rectangle that stands on that side is to be found, and it is for the learner to say when that is all: who
 * leaves the square out says so. Then a side on which nothing stands but a square.
 */
@Composable private fun OnOneSide(stage: Stage) { val (side, all) = remember { Pegs.three.random(stage.rng) }; val (lone, one) = remember { Pegs.lone.random(stage.rng) }; var at by remember { mutableStateOf(Sill.FIND) }; var q by remember { mutableStateOf(Pegs.odd(side.first, side.second).random(stage.rng)) }; val made = remember { mutableStateListOf<List<Pegs.Peg>>() }
    var moved by remember { mutableStateOf(false) }; var word by remember { mutableStateOf("") }; var broken by remember { mutableStateOf(emptySet<Int>()) }; var misses by remember { mutableIntStateOf(0) }; var helped by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf(false) }; var agreed by remember { mutableStateOf(false) }; var shown by remember { mutableStateOf(emptySet<Int>()) }; val sound = LocalSounds.current; LaunchedEffect(at) { stage.asked() }
    val left = (if (at == Sill.LONE) one else all).filter { w -> made.none { it.toSet() == w.toSet() } }; val square = all.first { Kind.SQUARE in Pegs.names(it) }
    fun miss(t: String) { word = t; misses++; sound.thud() }
    fun hang() { moved = false; if (Kind.RECTANGLE !in Pegs.names(q)) { broken = (0..3).toSet() - Pegs.square(q).toSet(); miss(if (broken.size == 1) "One corner is not 'square' yet." else "These corners are not 'square' yet."); return }
        if (made.any { it.toSet() == q.toSet() }) { miss("That one hangs already."); return }; made += q; sound.good(); word = ""; misses = 0
        if (at == Sill.LONE) { if (!told) { told = true; stage.answered(Told(Fam.MAKE, 0.5, "made it", mapOf(Bug.EXCLUDE to "none can", Bug.LONG to "none can")), "made it", hints = helped, look = Look.of(q.map { it.p }), stage = 3) }; at = Sill.END } }
    fun enough() { val full = left.isEmpty(); if (!told) { told = true; stage.answered(Told(Fam.MAKE, 0.5, "all 3", mapOf(Bug.EXCLUDE to "all but the square", Bug.LONG to "all but the square")), if (full) "all 3" else if (left.singleOrNull() === square) "all but the square" else "${made.size} of 3", hints = helped, look = Look.of(q.map { it.p }), stage = 3) }
        if (full) { sound.good(); told = false; word = ""; q = square; at = Sill.ARGUE } else miss(if (left.size == 1) (if (left[0] === square) "One more stands here. Its four sides are 'equal'." else "One more stands here. It is a 'long' one.") else "${left.size} more stand here. Look along the slant.") }
    val p = Told(Fam.NAMES, 0.35, "it stays", mapOf(Bug.EXCLUDE to "take it off", Bug.LONG to "take it off"))
    fun argue(x: String) { stage.answered(p, x, guess = 0.5, look = Look.of(q.map { it.p }), stage = 3); if (x == p.answer) sound.good(); agreed = true; shown = setOf(0, 1, 2, 3) }
    val task = word.ifEmpty { when (at) { Sill.FIND -> if (made.isEmpty()) "Two corners are nailed. Pull the others until it is a 'rectangle'." else "More may stand on this side. Hang 'all' of them, then say so."
        Sill.ARGUE -> if (!agreed) "All three hang. Is she right about this one?" else "All four corners are 'square', and that is all a 'rectangle' promises."; Sill.LONE -> "Can a 'rectangle' stand on this side? Make one, or say 'none can'."; else -> "Only this one can. It is a 'square', so it is a 'rectangle'." } }
    val finding = at == Sill.FIND || at == Sill.LONE; val under = if (finding && misses >= 2 && broken.isNotEmpty()) "Move both free corners the same way." else ""
    Bay(task, under, Brass.ground, Brass.ink, Brass.glow, low = 126, pad = { if (finding) { Side { if (misses >= 3 && left.isNotEmpty()) Key("Show me one", "show me one") { helped++; q = left.random(stage.rng); moved = true; word = ""; broken = emptySet() }; if (at == Sill.FIND && made.isNotEmpty()) Pick("That is all") { enough() } else if (at == Sill.LONE) Pick("None can") { if (!told) { told = true; stage.answered(Told(Fam.MAKE, 0.5, "made it", mapOf(Bug.EXCLUDE to "none can", Bug.LONG to "none can")), "none can", guess = 0.5, stage = 3) }; miss("One can. It need not be a 'long' one.") } }
            MainButton("Hang it up", { hang() }, color = Brass.main, enabled = moved) }
        else if (at == Sill.ARGUE) { if (!agreed) Side { Pick("She is right") { argue("take it off") }; Pick("No, it stays") { argue("it stays") } } else MainButton("Another side", { at = Sill.LONE; made.clear(); q = Pegs.odd(lone.first, lone.second).random(stage.rng); moved = false; told = false; misses = 0; helped = 0; broken = emptySet() }, color = Brass.main) }
        else MainButton("Keep this", { stage.done(Keepsake("Four square corners are all a rectangle promises. So a square is one, and so is one on a slant.", "", "On one slanting side of a board with 5 by 5 pegs stand three rectangles, and one of them is a square.")) }, color = Brass.main) }) {
        PegBoard(q, Modifier.sheet(), live = finding, marks = at == Sill.END, broken = broken, nailed = setOf(0, 1), shown = shown, onSlip = { word = "The band slips off there." }) { q = it; moved = true; word = ""; broken = emptySet() }
        if (at == Sill.ARGUE) EllaSays(if (agreed) "Oh! A page corner fits in all four." else "That one is a 'square', so take it off!", Modifier.fillMaxWidth(), if (agreed) EllaMood.PROUD else EllaMood.THINKING, 64.dp) else Cards(made, finding, Modifier.fillMaxWidth()) } }

/** Bands with no name of their own to begin from. */
internal val ODD = listOf("01403314", "10422403", "00413413").map { t -> t.chunked(2).map { Pegs.Peg(it[0] - '0', it[1] - '0') } }
private enum class Hang { MAKE, ARGUE, WON, ALL }
/** "One nobody else would draw": a rectangle, another, and one that a friend would argue about. */
@Composable internal fun OneMorePeg(stage: Stage) { if (stage.depth >= 2) { OnOneSide(stage); return }
    val start = remember { ODD.random(stage.rng) }
    var q by remember { mutableStateOf(start) }; val made = remember { mutableStateListOf<List<Pegs.Peg>>() }; var at by remember { mutableStateOf(Hang.MAKE) }; var broken by remember { mutableStateOf(emptySet<Int>()) }; var word by remember { mutableStateOf("") }; var moved by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var shown by remember { mutableStateOf(emptySet<Int>()) }; var agreed by remember { mutableStateOf(false) }; var last by remember { mutableIntStateOf(-1) }; val sound = LocalSounds.current; val still = LocalStill.current
    val looks = made.map { Pegs.look(it) }.toSet(); LaunchedEffect(at) { stage.asked() }
    val every = remember { Pegs.every(Kind.RECTANGLE) }; val awake = rememberAwake(20f); LaunchedEffect(at) { awake.stir() }; val t = rememberFrames(at == Hang.ALL && !still, awake)
    fun again() { at = Hang.MAKE; word = ""; moved = false; told = false; misses = 0; shown = emptySet(); agreed = false; broken = emptySet() }
    fun hang() { val n = Pegs.names(q); val fits = Kind.RECTANGLE in n; val twin = made.any { Pegs.twins(it, q) }
        if (!told && !twin) { told = true; stage.answered(Told(Fam.MAKE, if (made.isEmpty()) 0.2 else 0.3, "fits"), if (fits) "fits" else top(n).say, look = Look.of(q.map { it.p }), stage = 2) }
        if (!fits) { broken = (0..3).toSet() - Pegs.square(q).toSet(); misses++; sound.thud(); word = if (broken.size == 1) "One corner is not 'square' yet." else "These corners are not 'square' yet." } else if (twin) { word = "You have that one already, only moved or turned."; sound.thud() }
        else { val k = Pegs.look(q); val new = k !in looks; made += q; last = k; sound.good(); broken = emptySet(); if (new && k != 2) { at = Hang.ARGUE; word = "" } else { at = Hang.WON; word = if (made.size == 1) "Nobody argues about this one." else if (new) "Another look. Which hooks are still 'empty'?" else "It hangs with its like. Which hooks are still 'empty'?" } } }
    val k = Pegs.look(q); val claim = when (k) { 0 -> "That is a 'square', so it is no 'rectangle'!"; 1 -> "That is a 'diamond', so it is no 'rectangle'!"; else -> "It hangs 'crooked', and a 'rectangle' lies flat!" }
    val p = Told(Fam.NAMES, 0.3 + 0.1 * (k % 2), "none", when (k) { 0 -> mapOf(Bug.EXCLUDE to "broken", Bug.LONG to "broken"); 1 -> mapOf(Bug.EXCLUDE to "broken", Bug.TILT to "broken"); else -> mapOf(Bug.TILT to "broken") })
    val task = if (at == Hang.ALL) "This board holds ${every.size} 'rectangles', and ${every.count { Pegs.look(it) < 2 }} are 'squares'." else if (word.isNotEmpty()) word else when (at) { Hang.ARGUE -> if (!agreed) "Point to a corner that is 'not square', or tell her there is none." else "All four corners are 'square', and that is all a 'rectangle' promises."
        else -> when (made.size) { 0 -> "Pull the corners of the band until it is a 'rectangle'."; 1 -> "Now a 'rectangle' as different as you can."; else -> "Now one a friend would say is 'no rectangle'." } }
    val under = when { at == Hang.ALL -> "Of the other ${every.count { Pegs.look(it) >= 2 }}, only ${every.count { Pegs.look(it) == 3 }} have no level side."; at == Hang.MAKE && misses >= 2 -> "Make one corner square, then the next."; at == Hang.MAKE && made.isEmpty() && word.isEmpty() -> "A mark shows each square corner."; at == Hang.MAKE && word.isEmpty() && made.size > 1 -> "Fill the empty hooks."; at == Hang.ARGUE && !agreed && shown.isNotEmpty() -> "A page corner fits here."; else -> "" }
    /** After three misses the last corners are pulled for them: they still hang it up themselves. */
    fun help() { val n = if (made.isEmpty()) 2 else (0..3).firstOrNull { it !in looks } ?: 2; q = every.filter { w -> Pegs.look(w) == n && made.none { Pegs.twins(it, w) } }.ifEmpty { every }.random(stage.rng); moved = true; word = ""; broken = emptySet() }
    Bay(task, under, Brass.ground, Brass.ink, Brass.glow, low = 126, pad = { when (at) {
        Hang.MAKE -> { if (misses >= 3) Side { Key("Show me one", "show me one") { help() } }; MainButton("Hang it up", { hang() }, color = Brass.main, enabled = moved) }
        Hang.ARGUE -> if (!agreed) Side { Pick("She is right") { stage.answered(p, "broken", guess = 0.5, look = Look.of(q.map { it.p }), stage = 2); word = ""; shown = (0..3).toSet(); agreed = true }; Pick("No corner is broken") { stage.answered(p, "none", guess = 0.5, look = Look.of(q.map { it.p }), stage = 2); sound.good(); shown = (0..3).toSet(); agreed = true } } else MainButton(if (looks.size >= 3) "How many are there?" else "One more", { if (looks.size >= 3) at = Hang.ALL else again() }, color = Brass.main)
        Hang.WON -> { MainButton("One more", { again() }, color = Brass.main); if (looks.size >= 3 || made.size >= 4) Side { Pick("How many are there?") { word = ""; at = Hang.ALL } } }
        Hang.ALL -> { MainButton("Keep this", { stage.done(Keepsake("A rectangle promises four square corners, and no more. It may be a square, and it may lean.", "", "On a board of 5 by 5 pegs there are ${every.size} rectangles. ${every.count { Pegs.look(it) < 2 }} of them are squares.")) }, color = Brass.main); if (looks.size < 4) Side { Pick("Fill the last hook") { again() } } } } }) {
        val all = if (at == Hang.ALL) every[((if (still) 60f else t.value * 7).toInt()) % every.size] else q
        PegBoard(all, Modifier.sheet().wakes(awake), live = at == Hang.MAKE, broken = broken, shown = shown, prints = if (at == Hang.ALL) every.take(if (still) every.size else (t.value * 7).toInt().coerceAtMost(every.size)).takeLast(24) else emptyList(), onCorner = if (at == Hang.ARGUE && !agreed) ({ i -> shown = shown + i }) else null, onSlip = { word = "The band slips off there." }) { q = it; moved = true; word = ""; broken = emptySet() }
        if (at == Hang.ARGUE) EllaSays(if (agreed) "Oh! A page corner fits in all four." else claim, Modifier.fillMaxWidth(), if (agreed) EllaMood.PROUD else EllaMood.THINKING, 64.dp) else Hooks(made, if (at == Hang.WON) last else -1, Modifier.fillMaxWidth()) } }
