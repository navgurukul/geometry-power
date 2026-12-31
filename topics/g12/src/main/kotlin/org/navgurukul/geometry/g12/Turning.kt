package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min

/** Where a figure lies: on a sheet of paper as brass bars, or on a green cutting mat as cut paper. */
internal enum class Table(val ground: Brush, val light: Boolean) { SHEET(Hue.wall, false), MAT(SolidColor(Color(0xFF14594B)), true) }
/** A cutting mat's printed squares. */
internal fun DrawScope.mat(u: Float) { drawRect(Color(0xFF14594B)); val g = 24 * u; var i = 0; while (i * g < maxOf(size.width, size.height)) { val c = Color(0xFFBFF0DD).copy(alpha = if (i % 5 == 0) 0.22f else 0.10f); drawLine(c, Offset(i * g, 0f), Offset(i * g, size.height), if (i % 5 == 0) 1.4f * u else u); drawLine(c, Offset(0f, i * g), Offset(size.width, i * g), if (i % 5 == 0) 1.4f * u else u); i++ } }
/** A piece of cut paper with a soft shadow. */
internal fun DrawScope.cut(ps: List<Offset>, color: Color, u: Float, lift: Float = 2f, alpha: Float = 1f) { shape(ps.map { it + Offset(lift * 0.6f * u, lift * 1.3f * u) }, Color.Black.copy(alpha = 0.26f * alpha)); shape(ps, color.copy(alpha = alpha)); shape(ps, Color.White.copy(alpha = 0.55f * alpha), Stroke(1.6f * u, join = StrokeJoin.Round)) }
internal val CORAL = Color(0xFFFF9A7B); internal val LEMON = Color(0xFFFFDD6B)

/** Four bars pinned at their ends. */
internal fun DrawScope.frame(ps: List<Offset>, u: Float, w: Float = 9f, alpha: Float = 1f) { for (i in ps.indices) bar(ps[i], ps[(i + 1) % ps.size], w * u, alpha = alpha, pins = false); for (p in ps) pin(p, w * 0.5f * u, alpha) }
/** The end points of a part by name, and how to draw attention to it. [at] knows A, B, C, D and M. */
internal class Parts(val at: Map<Char, P>) { constructor(ps: List<P>) : this("ABCD".toList().zip(ps).toMap() + ('M' to middle(ps)))
    fun of(part: String) = part.map { at.getValue(it) }
    fun gap(part: String, plot: Plot, p: Offset, u: Float): Float { val s = of(part).map(plot::at); return if (part.length == 3) (p - s[1]).getDistance() - 16 * u else gapTo(p, s[0], s[1]) }
    fun near(plot: Plot, p: Offset, u: Float, among: List<String>) = among.minByOrNull { gap(it, plot, p, u) }?.takeIf { gap(it, plot, p, u) < 26 * u } }
/** Lights up a part, given its points on the screen. */
internal fun DrawScope.lit(s: List<Offset>, color: Color, u: Float, alpha: Float = 1f) { if (s.size == 3) { val a = s[0] - s[1]; val b = s[2] - s[1]; val (st, by) = opening(s); val r = min(34 * u, 0.55f * min(a.getDistance(), b.getDistance())); wedge(s[1], st, by, r, color, u, 0.85f * alpha) } else { drawLine(Color.White.copy(alpha = 0.7f * alpha), s[0], s[1], 17 * u, StrokeCap.Round); drawLine(color.copy(alpha = 0.92f * alpha), s[0], s[1], 11 * u, StrokeCap.Round) } }
/** The part as it is written on the figure: AB, A or AM. */
internal fun plain(part: String) = if (part.length == 3) part.substring(1, 2) else part
/** Where the opening from side va to side vb starts, in degrees anticlockwise from the right, and how wide it is. [s] is a, v, b on the screen. */
internal fun opening(s: List<Offset>): Pair<Double, Double> { fun way(o: Offset): Double { return deg(kotlin.math.atan2(-o.y.toDouble(), o.x.toDouble())) }; val from = way(s[0] - s[1]); val by = norm(way(s[2] - s[1]) - from); return if (by > 180) from + by to 360 - by else from to by }
internal fun said(part: String) = if (part.length == 3) "Corner ${part[1]}" else if ('M' in part) "Half $part" else "Side $part"
private val SHADES = listOf(Hue.one, Hue.two, Color(0xFF8A2BC2), Color(0xFF0B7F6B), Color(0xFFC25A00), Color(0xFF3F4A8A))

/**
 * A copy is spun half round about its middle point M and lands; then parts are matched because one landed on the other. [base] is ABCD, or the triangle ABC, whose copy completes it.
 * With [pair] the learner taps both parts, else one, and it flies to its partner. After [need] matches the rest follow by themselves.
 */
@Composable
internal fun SpinAndMatch(stage: Stage, base: List<P>, table: Table, pair: Boolean, need: Int = 3, halves: Boolean = true, fade: Boolean = false, open: String = "Twist the paper copy 'half a turn' about the ring.", next: () -> Unit) {
    val ps = remember { if (base.size == 4) base else base + (base[0] + base[2] - base[1]) }; val m = remember { middle(ps) }; val turn = remember { Swing(if (stage.still) 0.0 else 7.0, -180.0, 180.0, stage.still) }; var landed by remember { mutableStateOf(false) }; var first by remember { mutableStateOf<String?>(null) }; val found = remember { mutableStateListOf<String>() }; var fly by remember { mutableStateOf<String?>(null) }; var miss by remember { mutableStateOf<String?>(null) }; var runs by remember { mutableIntStateOf(0) }
    val parts = remember { Parts(ps) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val run by rememberRun(runs, stage.still, 900); val names = HalfTurn.SIDES + HalfTurn.CORNERS + if (halves) HalfTurn.HALVES else emptyList(); val all = found.size >= need; val set = rememberGeo()
    fun has(p: String): Boolean { return found.any { it == p || HalfTurn.image(it) == p } }
    fun match(p: String) { fly = p; runs++; miss = null; if (!has(p)) found += p; first = null; sounds.note(440.0 + 60 * found.size, 220, 0.25f); buzz() }
    fun tap(p: String) { if (!landed || all && !pair) { if (landed) match(p); return }; if (!pair) match(p) else { val f = first; if (f == null) { first = p; miss = null } else if (p == f) first = null else if (HalfTurn.image(f) == p) match(f) else { miss = f; fly = f; runs++; first = null; sounds.thud() } } }
    LaunchedEffect(turn.lean) { if (!landed && abs(turn.lean) >= 174) { turn.hold(if (turn.lean > 0) 180.0 else -180.0); landed = true; sounds.good() } }
    // Help that fades: the first match is shown, the second is begun, the third is all their own.
    LaunchedEffect(landed) { if (landed && fade) { delay(500); if (found.isEmpty()) match("AB"); delay(1500); if (found.size == 1 && first == null) first = "BC" } }
    val shown = found.toList(); val rest = if (all) (if (halves) listOf("AB", "BC", "DAB", "ABC", "AM", "BM") else listOf("AB", "BC", "DAB", "ABC")).filter { !has(it) } else emptyList()
    val say = when { all -> "One half turn explains 'every' match. No other reason is needed."; miss != null -> "'${plain(miss!!)}' landed on '${plain(HalfTurn.image(miss!!))}'. So those are the two that must match."
        landed && pair && first != null -> "Side '${plain(first!!)}'".let { if (first!!.length == 3) "Corner '${plain(first!!)}'" else if ('M' in first!!) "'${plain(first!!)}'" else it } + ": tap the part it 'landed on'."; landed && fade && found.size == 1 && run < 1f -> "It fits! Side 'AB' landed on side 'CD', so they must match."; landed && pair -> if (found.isEmpty()) "It fits! Tap a side or a corner, and then the part it 'landed on'." else "They match, because one 'landed' on the other. Find another two."
        landed -> if (found.isEmpty()) "A landed on C. Tap 'any' side or corner: where did it land?" else "It landed on its twin, so they are 'equal'. Tap another."; abs(turn.lean) > 12 -> "Go on, until the copy fits 'exactly'."; else -> open }
    Floor(say, table.ground, light = table.light, pad = { if (shown.isNotEmpty()) Bar { for (f in shown + rest) Slip(HalfTurn.says(f), table.light) }; if (all) Go("Go on", onClick = next) else if (!landed) Pick("Half turn") { turn.to(180.0) } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val far = remember { ps.maxOf { it far m } }; val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(m - P(far, far), m + P(far, far)), 38 * u, 34 * u) }; val awake = rememberAwake(); var grab by remember { mutableStateOf(false) }; val c = plot.at(m)
        val t by rememberFrames(awake = awake) { dt -> turn.step(dt * 3.4f) }; LaunchedEffect(turn.goal) { awake.stir() }
        fun way(p: Offset) = deg(kotlin.math.atan2(-(p.y - c.y).toDouble(), (p.x - c.x).toDouble()))
        Backdrop(w, h) { if (table == Table.MAT) mat(u) else sheet(u) }
        Canvas(Modifier.fillMaxSize().testTag("spin").wakes(awake).semantics { contentDescription = if (landed) "The copy fits exactly: A lies on C and B on D." else "A figure with a pale copy on it, pinned by a ring at M, the middle." }.finger(
            onDown = { grab = !landed && (it - c).getDistance() > 14 * u; if (grab) turn.hold(turn.lean); true }, onMove = { at, by -> if (grab && !landed && (at - c).getDistance() > 10 * u) { val d = norm(way(at) - way(at - by) + 180) - 180; if (abs(d) < 90) turn.hold(turn.lean + d) } },
            onUp = { at, tapped -> grab = false; if (tapped && landed) parts.near(plot, at, u, names)?.let(::tap) })) {
            val o = ps.map(plot::at); val b0 = base.map(plot::at); val sp = base.map { plot.at(spin(it, m, turn.lean)) }; val moving = !landed
            if (table == Table.MAT) { cut(b0, CORAL, u); if (abs(turn.lean) > 0.5 || base.size == 3) cut(sp, LEMON, u, if (moving) 7f else 2f, if (base.size == 4) 0.72f else 1f) } else { shape(o, Hue.sea.copy(alpha = 0.14f)); frame(o, u); if (moving && abs(turn.lean) > 0.5) { shape(sp, LEMON.copy(alpha = 0.55f)); shape(sp, Hue.word.copy(alpha = 0.75f), Stroke(3 * u, join = StrokeJoin.Round)) } else if (landed) shape(o, LEMON.copy(alpha = 0.45f)) }
            if (landed && halves) { for ((i, j) in listOf(0 to 2, 1 to 3)) drawLine(if (table.light) Color.White.copy(alpha = 0.7f) else Hue.pale, o[i], o[j], 2.4f * u, StrokeCap.Round) }
            for ((i, f) in shown.withIndex()) { val col = SHADES[i % SHADES.size]; val at = parts.of(f); val g = if (f == fly) ease(run) else 1f; lit(at.map(plot::at), col, u, 0.6f); lit(at.map { plot.at(spin(it, m, 180.0 * g)) }, col, u, if (g < 1f) 1f else 0.6f) }
            miss?.let { f -> val at = parts.of(f); lit(at.map(plot::at), Hue.word, u, 0.5f); lit(at.map { plot.at(spin(it, m, 180.0 * ease(run))) }, Hue.word, u, 0.9f) }; first?.let { lit(parts.of(it).map(plot::at), Hue.word, u) }
            for (i in base.indices) if (moving && abs(turn.lean) > 8) stamp(set, "${"ABCD"[i]}", sp[i] + away(sp[i], c) * (15 * u), u, Hue.word, 13f)
            for (i in o.indices) if (i < base.size || landed) stamp(set, "${"ABCD"[i]}", o[i] + away(o[i], c) * (19 * u), u, size = 16f); if (landed) ringAt(c, u); if (landed && halves) stamp(set, "M", c + Offset(0f, 21 * u), u, size = 13f) }
        // The ring breathes until it is used. It has a layer of its own, so that the paper is not drawn again with it.
        if (!landed) Canvas(Modifier.fillMaxSize().graphicsLayer {}) { ringAt(c, u, 1f + if (!stage.still && abs(turn.lean) < 8) 0.12f * kotlin.math.sin(t * 4f) else 0f) }
        if (landed) for (n in names) { val s = parts.of(n).map(plot::at); QuietSpot(said(n), if (n.length == 3) s[1] else (s[0] + s[1]) / 2f, 40.dp) { tap(n) } } else QuietSpot("The ring", c) { turn.to(180.0) } } }
private fun away(p: Offset, c: Offset): Offset = (p - c).let { val l = it.getDistance(); if (l < 1f) Offset(0f, -1f) else it / l }
/** The little ring that holds both threads, or a drawing pin seen from above. */
internal fun DrawScope.ringAt(c: Offset, u: Float, k: Float = 1f) { drawCircle(Color(0x334A1D12), 11 * u * k, c + Offset(0f, 2 * u)); drawCircle(Hue.brassDark, 10 * u * k, c, style = Stroke(5.4f * u)); drawCircle(Hue.brassLight, 10 * u * k, c, style = Stroke(2.6f * u)) }

/** The bars leave the box, turn any way at all, and take a name. */
@Composable
internal fun NameIt(stage: Stage, start: List<P>, next: () -> Unit) { val end = remember { stage.pose().pose(start, stage.rng) }; var on by remember { mutableStateOf(false) }; val run by rememberRun(on, stage.still, 1300); val set = rememberGeo(); val spun = remember { val a = (start[1] - start[0]).dir; val b = (end[1] - end[0]).dir; norm(b - a + 180) - 180 }; val c0 = remember { centroid(start) }
    Floor(if (on) "Any way up, it is a 'parallelogram': opposite sides are parallel." else "Off the box, it can lie 'any' way. Is it still the same shape?", Hue.wall, pad = { if (on) Go("Go on", onClick = next) else Go("Lift it out") { on = true } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val far = remember { start.maxOf { it far c0 } }; val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(c0 - P(far, far), c0 + P(far, far)), 30 * u, 26 * u) }
        Backdrop(w, h) { sheet(u) }
        Canvas(Modifier.fillMaxSize().testTag("name").semantics { contentDescription = "Four bars. Opposite ones are parallel and equal." }) { val g = ease(run); val flip = signed(start) != signed(end); val ps = start.map { p -> val q = if (flip) P(c0.x + (p.x - c0.x) * (1 - 2 * g), p.y) else p; q }.let { s -> if (flip && g >= 1f) end.map { it - centroid(end) + c0 } else s.map { spin(it, c0, (if (flip) 0.0 else spun) * g) } }; val o = ps.map(plot::at)
            shape(o, Hue.sea.copy(alpha = 0.16f)); frame(o, u); if (g > 0.95f) { heads(o[0], o[1], 1, u, Hue.one, 0.62f); heads(o[3], o[2], 1, u, Hue.one, 0.62f); heads(o[1], o[2], 2, u, Hue.two, 0.62f); heads(o[0], o[3], 2, u, Hue.two, 0.62f); strokes(o[0], o[1], 1, u, Hue.one, 0.36f); strokes(o[3], o[2], 1, u, Hue.one, 0.36f); strokes(o[1], o[2], 2, u, Hue.two, 0.36f); strokes(o[0], o[3], 2, u, Hue.two, 0.36f); stamp(set, "parallelogram", plot.at(c0), u, Hue.word, 19f) } } } }
private fun signed(ps: List<P>) = org.navgurukul.geometry.core.geo.signedArea(ps) > 0
