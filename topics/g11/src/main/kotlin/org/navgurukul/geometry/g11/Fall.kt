package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton

import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The promise as a word to say across the lane. "One" and "a" mean at least one. */
internal val Vow.short get() = when (this) { Vow.HALVED -> "both sticks cut in half"; Vow.SAME -> "sticks of the same length"; Vow.SQUARE_ON -> "sticks square-on"; Vow.EVEN -> "four equal sides"; Vow.BOX -> "four square corners"; Vow.ONE_HALVED -> "a stick cut in half"
    Vow.ONE_PARALLEL -> "a pair of sides parallel"; Vow.BOTH_PARALLEL -> "both pairs of sides parallel"; Vow.ONE_SQUARE -> "a square corner"; Vow.OPPOSITE -> "opposite sides equal"; Vow.ONE_OPPOSITE -> "two opposite sides equal"; Vow.NEIGHBOURS -> "two equal neighbours" }

internal enum class Turn { WHO, ME, ELLA, DOUBT, OVER }
/** One lane from its first word to its last. [level]: 1 alone, 2 a weak Ella, 3 a perfect one, 4 a sheet over the lane, 5 more words, 6 she may bluff, 7 you choose who starts. */
internal class Match(val lane: Lane, val level: Int, private val rng: Random) {
    var left by mutableIntStateOf(lane.full); private set
    var turn by mutableStateOf(if (level == 7) Turn.WHO else Turn.ME); private set
    var said by mutableStateOf(listOf<Pair<Boolean, Int>>()); private set
    var won by mutableStateOf(false); private set
    /** The last word, when it moved nothing. */
    var idle by mutableStateOf(false); private set
    var bluff by mutableStateOf(false); private set
    /** Where the win was let go, and with which word: to take back. */
    var slip by mutableStateOf<Pair<Int, Int>?>(null); private set
    private var slipSaid = listOf<Pair<Boolean, Int>>()
    val count get() = said.count { it.first }
    private val skill = if (level <= 2) 0.35 else 1.0
    private fun over(win: Boolean) { won = win; turn = Turn.OVER }
    fun first(me: Boolean) { turn = if (me) Turn.ME else Turn.ELLA }
    fun mine(w: Int) { val before = left; val old = said; said = said + (true to w); if (lane.falls(left, w) == 0) { idle = true; slip = before to w; slipSaid = old; over(false); return }
        left = lane.after(left, w); if (level == 1) { if (lane.row(before) > 1 + lane.row(left) && slip == null) { slip = before to w; slipSaid = old }; if (lane.useful(left).isEmpty()) over(count == lane.row(lane.full)); return }
        if (lane.wins(before) && lane.wins(left)) { slip = before to w; slipSaid = old }; if (lane.useful(left).isEmpty()) over(true) else turn = Turn.ELLA }
    /** Ella's word. In level 6 she only says it, and the lane stays covered until you believe her or not. */
    fun hers() { val spare = lane.words.indices.filter { w -> lane.falls(left, w) == 0 && said.none { it.second == w } }; val lie = level == 6 && lane.best(left).isEmpty() && spare.isNotEmpty() && rng.nextInt(3) > 0; val w = if (lie) spare.random(rng) else lane.ella(left, rng, skill)!!; said = said + (false to w); bluff = lie; if (level == 6) turn = Turn.DOUBT else drop(w) }
    private fun drop(w: Int) { left = lane.after(left, w); if (lane.useful(left).isEmpty()) over(false) else turn = Turn.ME }
    fun believe() { val w = said.last().second; if (bluff) turn = Turn.ME else drop(w) }
    fun doubt() { val w = said.last().second; if (!bluff) left = lane.after(left, w); over(bluff) }
    /** The word that leaves the longest row from here. */
    fun better(from: Int) = lane.useful(from).maxBy { lane.row(lane.after(from, it)) }
    fun back() { val (b, _) = slip ?: return; left = b; said = slipSaid; slip = null; idle = false; bluff = false; won = false; turn = Turn.ME }
    companion object { fun deal(level: Int, rng: Random) = Match(Lane.deal(when (level) { 1, 2 -> 4; 3, 4 -> 5; 5 -> 6 + rng.nextInt(2); 6 -> 5; else -> 5 }, rng, open = level == 7), level, rng) }
}

/** A lane at sunset. */
private object Dusk { val ground = Color(0xFF2E1642); val top = Color(0xFF43206B); val mid = Color(0xFFC9466F); val low = Color(0xFFFFA45B); val roof = Color(0xFF24102F); val window = Color(0xFFFFD778); val ink = Color(0xFFFFF3E2); val glow = Color(0xFFFFCF5C); val wire = Color(0xFF1B0B26); val main = Color(0xFFD9364F); val sheet = Color(0xFFF1E3CF); val sheetDark = Color(0xFFD2BFA6)
    val papers = listOf(Color(0xFFFFD257) to Color(0xFFFFAE3D), Color(0xFFFF9C8A) to Color(0xFFF7705F), Color(0xFFA8E6CF) to Color(0xFF6CC9A8), Color(0xFFFFC4DD) to Color(0xFFF394BE), Color(0xFFBFD9FF) to Color(0xFF8DB4F2)) }
/** The place where lantern [i] of [n] hangs. */
private fun hang(i: Int, n: Int, s: Size): Triple<Offset, Float, Offset> { val rows = (n + 3) / 4; val row = row(i, n); val first = (0 until n).first { row(it, n) == row }; val inRow = (0 until n).count { row(it, n) == row }; val h = s.height * 0.82f / rows; val u = (i - first + 0.5f) / inRow; val y = h * row + 7f + SAG * 2 * u * (1 - u); val r = minOf(s.width / maxOf(inRow, 4) * 0.43f, h * 0.38f); return Triple(Offset(s.width * u, y + h * 0.10f + r), r, Offset(s.width * u, y)) }
private const val SAG = 52f
/** Which wire lantern [i] of [n] hangs from: four at most on one. */
private fun row(i: Int, n: Int): Int { val rows = (n + 3) / 4; var b = 0; for (r in 0 until rows) { val k = (n + r) / rows; if (i < b + k) return r; b += k }; return rows - 1 }

/** A lantern and all that is worked out about it once: what it keeps, and how it lies in a circle of [r] pixels round [c]. */
private class Lit(val q: List<P>, val c: Offset, val r: Float) { val far = q.maxOf { it.len }; val plot = Plot(Rect(c.x - r, c.y - r, c.x + r, c.y + r), Span(P(-far, -far), P(far, far))); val o = q.map(plot::at); val m = crossing(q); val x = plot.at(m); val bits = vows(q, 1e-6); val halves = List(2) { abs((q[it] far m) - (q[it + 2] far m)) < 1e-6 * far }; val shine = Brush.radialGradient(listOf(Dusk.glow.copy(alpha = 0.42f), Color.Transparent), c, r * 1.45f) }
private val EVERY_MARK = Mark.entries.toSet(); private val CORNER_MARKS = setOf(Mark.CORNERS)
/** One paper lantern on its two sticks. The notches, the square at the crossing and the square corners show what it keeps. */
private fun DrawScope.lantern(l: Lit, dye: Pair<Color, Color>, glow: Float, big: Boolean = false) { val q = l.q; val plot = l.plot; val o = l.o; val m = l.m; val x = l.x; val bits = l.bits
    if (glow > 0f) drawCircle(l.shine, l.r * 1.45f, l.c, glow); panel(o, x, 0.96f, dye.first, dye.second, if (big) 4 else 2); marks(plot, q, bits, if (big) EVERY_MARK else CORNER_MARKS, nook = if (big) 15.dp else 6.5.dp); drawPath(outline(o), Wood.thread, style = Stroke((if (big) 3.2 else 2.0).dp.toPx(), join = StrokeJoin.Round))
    fun half(i: Int) = l.halves[i]
    val even = half(0) && half(1) && bits keeps Vow.SAME; val w = if (big) 9.dp else 4.5.dp; stick(o[0], o[2], false, x.takeIf { half(0) }, 1, w); stick(o[1], o[3], true, x.takeIf { half(1) }, if (even) 1 else 2, w)
    if (bits keeps Vow.SQUARE_ON) corner(plot, m + (q[2] - m), m, m + (q[1] - m), Color.White, size = if (big) 18.dp else 8.dp, fill = false); drawCircle(Color(0xFF6B4A1F), (if (big) 7 else 3.2f.toInt()).dp.toPx(), x) }

@Composable private fun Lanterns(m: Match, hidden: Boolean, flicker: Int, open: Int, onOpen: (Int) -> Unit, modifier: Modifier) = BoxWithConstraints(modifier) { val still = LocalStill.current; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val n = m.lane.size; val awake = rememberAwake(); val t = rememberFrames(!still, awake); val set = rememberGeo(); val d = androidx.compose.ui.platform.LocalDensity.current.density
    val gone = List(n) { i -> val out = m.left and (1 shl i) == 0; animateFloatAsState(if (out && !hidden) 1f else 0f, if (still) snap() else if (out) tween(950, 60 * (i % 5), LinearEasing) else tween(300), label = "fall").value }; val sheet by animateFloatAsState(if (hidden) 1f else 0f, if (still) snap() else tween(550), label = "sheet"); val shapes = remember(m) { m.lane.groups.mapIndexed { i, g -> val q = g.flatMap { it.shapes }.map { sized(it, 2.0) }.maxBy { area(it) }; val c = P((q.minOf { it.x } + q.maxOf { it.x }) / 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2); q.map { spin(it - c, P.O, (i * 37 % 50) - 25.0) } } }
    // Nothing here is made anew while the lanterns sway: places, lanterns, wires and the sky are made once for each size.
    val places = remember(n, size) { List(n) { hang(it, n, size) } }; val lit = remember(shapes, size) { List(n) { i -> Lit(shapes[i], places[i].first, places[i].second) } }; val all = remember(size) { Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(Offset.Zero, size), CornerRadius(18 * d))) } }; val sky = remember(size) { Brush.verticalGradient(listOf(Dusk.top, Dusk.mid, Dusk.low), 0f, size.height) }
    val wires = remember(n, size) { val rows = (n + 3) / 4; List(rows) { rw -> Path().apply { val a = size.height * 0.82f / rows * rw + 7f; moveTo(0f, a); quadraticTo(size.width / 2, a + SAG, size.width, a) } } }; val wide = remember(shapes, open, size) { if (open < 0) null else Lit(shapes[open], Offset(size.width / 2, size.height / 2), minOf(size.width, size.height) * 0.40f) }
    Canvas(Modifier.fillMaxSize().wakes(awake).semantics { contentDescription = if (hidden) "A sheet hides the lane" else "${m.left.countOneBits()} lanterns hang across the lane" }) {
        clipPath(all) { drawRect(sky); drawCircle(Color(0xFFFFE3A0).copy(alpha = 0.75f), 30.dp.toPx(), Offset(this.size.width * 0.72f, this.size.height * 0.84f))
            // Rooftops with lit windows.
            var x = -10f; var k = 0; while (x < this.size.width) { val w = (46 + 23 * (k * 7 % 4)).dp.toPx(); val h = (26 + 13 * (k * 5 % 4)).dp.toPx(); val y = this.size.height - h; drawRect(Dusk.roof, Offset(x, y), Size(w + 1, h)); if (k % 3 == 1) drawPath(outline(listOf(Offset(x - 5, y), Offset(x + w / 2, y - 16.dp.toPx()), Offset(x + w + 5, y))), Dusk.roof); for (j in 0..1) drawRect(Dusk.window.copy(alpha = if ((k + j) % 3 == 0) 0.25f else 0.9f), Offset(x + w * (0.22f + 0.36f * j), y + 9.dp.toPx()), Size(8.dp.toPx(), 10.dp.toPx())); x += w; k++ }
            for (p in wires) drawPath(p, Dusk.wire, style = Stroke(2.dp.toPx()))
            for (i in 0 until n) { val (c, r, hook) = places[i]; val f = gone[i]; val sway = if (still) 0f else sin(t.value * 1.5f + i * 1.7f) * 2.2f; drawLine(Dusk.wire, hook, if (f > 0f) hook + Offset(3f, 14f) else hook + Offset(0f, c.y - r - hook.y + 2), 1.6.dp.toPx(), StrokeCap.Round); if (f >= 1f) continue
                val drop = f * f * this.size.height * 1.1f; val light = if (flicker and (1 shl i) != 0) 0.25f + 0.25f * sin(t.value * 16f) else 1f
                translate(0f, drop) { rotate(sway + f * (if (i % 2 == 0) 65 else -65), hook) { lantern(lit[i], Dusk.papers[i % Dusk.papers.size], light * (1 - f)); if (flicker and (1 shl i) != 0) drawCircle(Dusk.ground.copy(alpha = 0.45f - 0.2f * light), r * 1.05f, c) } } }
            if (sheet > 0f) { val h = this.size.height * sheet; drawRect(Dusk.sheet, Offset.Zero, Size(this.size.width, h)); for (j in 0..8) { val a = this.size.width * j / 8f; drawRect(Brush.horizontalGradient(listOf(Dusk.sheetDark.copy(alpha = 0.55f), Color.Transparent), a, a + 26.dp.toPx()), Offset(a, 0f), Size(26.dp.toPx(), h)) }; drawRect(Dusk.sheetDark, Offset(0f, h - 7.dp.toPx()), Size(this.size.width, 7.dp.toPx())); if (sheet > 0.9f) geo(set, "${m.left.countOneBits()} still hang", Offset(this.size.width / 2, this.size.height / 2), sans(20.sp, Dusk.roof, FontWeight.Bold)) }
            if (wide != null) { drawRect(Dusk.ground.copy(alpha = 0.72f)); lantern(wide, Dusk.papers[open % Dusk.papers.size], 1f, big = true) } } }
    if (open >= 0) Spot("hang the lantern back", Offset(size.width / 2, size.height / 2), (minOf(size.width, size.height) / d).dp) { onOpen(-1) } else if (!hidden) for (i in 0 until n) if (m.left and (1 shl i) != 0) { val (c, r, _) = places[i]; Spot("lantern ${i + 1}: ${m.lane.groups[i][0].let { g -> Vow.entries.filter { v -> g keeps v }.joinToString(", ") { it.short }.ifEmpty { "nothing special" } }}", c, maxOf(48f, r * 2 / d).dp) { onOpen(i) } } }

/** "Something Must Fall". */
@Composable internal fun MustFall(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 6).roundToInt().coerceIn(1, 7)) }; var round by remember { mutableIntStateOf(0) }; val m = remember(round) { Match.deal(level, stage.rng) }; var pick by remember(round) { mutableIntStateOf(-1) }; var open by remember(round) { mutableIntStateOf(-1) }; var fresh by remember(round) { mutableStateOf(true) }; var lost by remember { mutableIntStateOf(0) }; var counted by remember(round) { mutableStateOf(false) }; var falling by remember(round) { mutableStateOf(false) }; val still = LocalStill.current; val sound = LocalSounds.current; val words = m.lane.words; val row = m.lane.row(m.lane.full)
    LaunchedEffect(round) { stage.asked() }
    LaunchedEffect(m.turn, m.said.size) { if (m.turn == Turn.ELLA) { if (!still) delay(1500); m.hers() }; falling = false }
    LaunchedEffect(m.left) { if (m.left != m.lane.full) sound.thud() }
    LaunchedEffect(m.turn) { if (m.turn == Turn.OVER) { if (m.won) sound.good(); if (!counted) { counted = true; if (m.won) { lost = 0; if (level < 7) level++ } else { lost++; if (lost >= 2 && level > 1) { level--; lost = 0 } } } } }
    fun say() { val w = pick; pick = -1; open = -1
        // Only the first word of a new lane tells what someone thinks. Later ones, and any after a word was taken back, do not.
        if (fresh && m.level > 1 && m.said.isEmpty()) { m.lane.best(m.lane.full).singleOrNull()?.let { b -> val p = Told(Fam.WORD, (0.35 + 0.1 * (words.size - 4) + if (m.level == 4) 0.1 else 0.0).coerceAtMost(1.0), words[b].say, BELIEFS.mapNotNull { x -> m.lane.fooled(x)?.let { x to it.say } }.toMap()); stage.answered(p, words[w].say, hints = if (m.level == 2) 1 else 0, guess = 1.0 / words.size, stage = 3) } }; fresh = false; falling = true; m.mine(w) }
    val last = m.said.lastOrNull(); val dark = !falling && (m.level == 4 && (m.turn == Turn.ME || m.turn == Turn.DOUBT) || m.level == 6 && m.turn == Turn.DOUBT)
    /** The word of mine after which she could win, when that is how this lane was lost. */
    val mistake = m.slip?.second?.takeIf { m.turn == Turn.OVER && m.level > 1 && !m.won && !m.idle && last?.first == false && !(m.level == 6 && m.lane.useful(m.left).isNotEmpty()) }
    val task = when (m.turn) { Turn.WHO -> "Who should say the 'first' word here?"; Turn.ME -> if (m.said.isEmpty()) (if (m.level == 1) "Say promises: lanterns that break one 'fall'." else "Say a promise: lanterns that break it 'fall'.") else if (m.level == 1) "${m.count} said. What still brings one down?" else if (m.level == 6 && last?.first == false && m.bluff) "What still brings one 'down'?" else "Your turn. What still brings one 'down'?"; Turn.ELLA -> "Ella thinks."; Turn.DOUBT -> "Did something fall behind the sheet?"
        Turn.OVER -> if (m.level == 1) (if (m.idle) "Nothing fell: every lantern left keeps '${words[last!!.second].short}'." else if (m.won) "$row words, and no longer row can be found." else "Nothing more can fall: you said ${m.count} ${if (m.count == 1) "word" else "words"}, and $row are possible.") else if (m.idle) "Nothing fell: every lantern left keeps '${words[last!!.second].short}'." else if (last!!.first) "You said the 'last word'. Nothing else can fall." else if (m.level == 6 && m.bluff) "You caught her: that word moved 'nothing'." else if (m.level == 6 && !m.won && m.lane.useful(m.left).isNotEmpty()) "Something did fall: this time she told the truth." else "Ella said the 'last word'." + (mistake?.let { " Your '${words[it].short}' let her." } ?: "") }
    val under = when (m.turn) { Turn.ME -> if (m.said.isEmpty()) (if (m.level == 1) "Make the longest row of words you can." else if (m.level == 4) "You see the lane only after you speak." else if (m.level == 6) "Ella may bluff today." else "The last word that moves one wins.") else if (m.level == 6 && last?.first == false && m.bluff) "That was a bluff: nothing fell." else ""; Turn.WHO -> "You both play as well as you can."
        Turn.OVER -> m.slip?.takeIf { !m.won }?.let { (b, w) -> if (m.idle) "You still had '${words[m.lane.useful(b)[0]].short}'." else if (m.level == 1) "Better: '${words[m.better(b)].short}'." else if (mistake == null) "" else m.lane.best(m.lane.after(b, w)).firstOrNull()?.let { "She still had '${words[it].short}'." } } ?: ""; else -> "" }
    val ella = when { m.turn == Turn.OVER && m.won && m.level > 1 -> if (m.bluff) "You looked right through me!" else "I have nothing left to say!"; m.turn == Turn.OVER && m.level > 1 -> if (last?.first == false) "'${words[last.second].short.cap}'!" else "Then I win this lane."; m.level == 1 -> if (m.turn == Turn.OVER && m.won) "What a long row!" else "I only listen this time."; m.turn == Turn.DOUBT -> "'${words[last!!.second].short.cap}' brought one down!"; m.turn == Turn.ELLA -> "Hmm…"; last?.first == false -> "'${words[last.second].short.cap}'!"; m.turn == Turn.WHO -> "You choose."; else -> "You start." }
    val mood = if (m.turn == Turn.ELLA) EllaMood.THINKING else if (m.turn == Turn.OVER && m.won) EllaMood.CHEER else if (m.turn == Turn.OVER) EllaMood.PROUD else if (m.turn == Turn.DOUBT) EllaMood.CURIOUS else EllaMood.HAPPY
    Bay(task, under, ground = Dusk.ground, ink = Dusk.ink, glow = Dusk.glow, pad = { when (m.turn) {
        Turn.WHO -> Side { val p = Told(Fam.WORD, 0.75, if (m.lane.wins(m.lane.full)) "me" else "ella"); Pick("I start") { stage.answered(p, "me", guess = 0.5, stage = 3); fresh = false; m.first(true) }; Pick("Ella starts") { stage.answered(p, "ella", guess = 0.5, stage = 3); fresh = false; m.first(false) } }
        Turn.DOUBT -> Side { Pick("Yes, it fell") { falling = true; m.believe() }; Pick("No, she bluffs") { m.doubt() } }
        Turn.OVER -> { MainButton("Next lane", { round++ }, color = Dusk.main); Side { if (!m.won && m.slip != null) Pick("Take it back") { m.back() }; Pick("Stop here") { stage.done(Keepsake("To test a promise, look for a shape that keeps all the others and breaks this one. If there is none, it was promised already.", "", "Sticks cut in half, then of the same length: four square corners add nothing new.")) } } }
        else -> { Pairs(words.map { it.short }, if (pick >= 0) setOf(pick) else emptySet(), words.indices.filter { w -> m.said.any { it.second == w } || m.turn != Turn.ME }.toSet(), Dusk.roof) { pick = if (pick == it) -1 else it }; MainButton("Say it", { say() }, color = Dusk.main, enabled = pick >= 0 && m.turn == Turn.ME) } } }) {
        Lanterns(m, dark, if (pick >= 0 && m.level <= 2 && m.turn == Turn.ME) m.lane.falls(m.left, pick) else 0, open, { open = it }, Modifier.tall(if (words.size > 5) 170 else 205, 1.9f))
        EllaSays(ella, Modifier.fillMaxWidth(), mood, 58.dp) } }
private val String.cap get() = replaceFirstChar { it.uppercase() }
