package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.random.Random

// "One nail through the glass": a flag is painted on a wall, its outline is drawn on a pane of glass. Nail the pane at one place, then turn the phone itself. The wall stays level.

private val GLASS_SPAN = Span(P(-7.2, -7.2), P(7.2, 7.2))
/** A flag on the wall, the same flag's outline on the glass, and where the nail must go. [deg]: how far the wall seems to turn, seen from the glass; clockwise turns of the phone are above 0. */
internal class Pane(val flag: List<P>, val nail: P, val deg: Double, val holes: List<P>) { val outline = Move.spin(nail, deg).apply(flag); val whole get() = holes.isEmpty()
    companion object { /** [free]: no holes are drilled, so any cross may be tried. */
        fun make(round: Int, look: Look, rng: Random, free: Boolean = round == 2): Pane { val base = if (round == 0) flag(P.O, 1.0) else look.pose(flag(P.O, 1.0), rng); repeat(20000) { val f = shift(base, P(rng.nextDouble(-6.0, 6.0), rng.nextDouble(-6.0, 6.0))).let { if (round == 0) it.map { p -> whole(p * 2.0) / 2.0 } else it }; val n = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val deg = if (round == 2) 180.0 else if (rng.nextBoolean()) 90.0 else -90.0; val o = Move.spin(n, deg).apply(f)
            if ((f + o).any { abs(it.x) > 5.9 || abs(it.y) > 5.9 } || (centroid(f) far centroid(o)) < 4.2 || (f + o).any { (it far n) < 1.9 } || listOf(f, o).any { q -> holds(listOf(q[1], q[2], q[3]), n) } || f.any { p -> holds(listOf(o[1], o[2], o[3]), p) } || o.any { p -> holds(listOf(f[1], f[2], f[3]), p) }) return@repeat
            if (free) return Pane(f, n, deg, emptyList()); val hs = arrayListOf(n); if (round == 1) { val g = whole(centroid(f)); val h = whole(mid(f[0], o[0])); if ((g far n) > 2.2) hs += g; if (hs.all { (it far h) > 2.2 }) hs += h }
            var tries = 0; while (hs.size < 3 + round && tries++ < 300) { val h = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); if (hs.all { (it far h) > 3.0 }) hs += h }; if (hs.size < 3 + round) return@repeat; return Pane(f, n, deg, hs.shuffled(rng)) }
            return Pane(flag(P(1, -3)), P(0, 1), 90.0, listOf(P(0, 1), P(4, 3), P(-4, -2))) } } }

@Composable
internal fun GlassOnWall(stage: Stage) { var n by remember { mutableIntStateOf(0) }; key(n) { val next = { if (n < 2) n++ else stage.done(Keepsake("Turn anything round one point and everything on it turns by the same amount. Only that point stays.", "", "One nail through the glass, and the flag filled its outline.")) }
    // Who has nailed the glass before finds the nail in it: now the question is where things end up.
    if (n == 0 && stage.depth >= 2) WhichFills(stage) { next() } else OnePane(stage, n) { next() } } }

/** Three outlines round a nail that is in already. One comes to lie on the flag when the glass has turned; one would if it turned the other way; one faces right but lies at another distance from the nail. */
internal class Trio(val flag: List<P>, val nail: P, val deg: Double, val outs: List<List<P>>, val right: Int, val other: Int) { /** What the glass does. */ val glass get() = -deg
    companion object { fun make(look: Look, rng: Random): Trio { val base = look.pose(flag(P.O, SIZE), rng); repeat(30000) { val f = shift(base, P(rng.nextDouble(-5.5, 5.5), rng.nextDouble(-5.5, 5.5))); val n = P(rng.nextInt(-2, 3), rng.nextInt(-2, 3)); val deg = if (rng.nextBoolean()) 90.0 else -90.0; val a = Move.spin(n, deg).apply(f); val b = Move.spin(n, -deg).apply(f); val c = shift(a, P.polar(rng.nextDouble(2.5, 5.0), rng.nextDouble(360.0))); val all = listOf(f, a, b, c)
            if (all.any { q -> q.any { abs(it.x) > 5.9 || abs(it.y) > 5.9 || (it far n) < 1.2 } || holds(listOf(q[1], q[2], q[3]), n) || gapToPiece(n, q[0], q[1]) < 0.9 } || abs((centroid(c) far n) - (centroid(f) far n)) < 1.0) return@repeat
            for (i in all.indices) for (k in 0 until i) if (touches(all[i], all[k])) return@repeat
            val outs = listOf(a, b, c).shuffled(rng); return Trio(f, n, deg, outs, outs.indexOf(a), outs.indexOf(b)) }
            val f = flag(P(3.4, -1.0), SIZE); val a = Move.spin(P.O, 90.0).apply(f); val b = Move.spin(P.O, -90.0).apply(f); return Trio(f, P.O, 90.0, listOf(a, b, shift(a, P(-3.6, -4.6))), 0, 1) }
        private const val SIZE = 0.7
        /** Whether two flags cross, or come too near each other to be told apart. */
        fun touches(a: List<P>, b: List<P>): Boolean { val e = listOf(0 to 1, 1 to 2, 2 to 3); return e.any { (i, k) -> e.any { (m, n) -> meetPieces(a[i], a[k], b[m], b[n]) != null } } || a.minOf { p -> b.minOf { it far p } } < 0.9 || a.any { p -> e.any { (m, n) -> gapToPiece(p, b[m], b[n]) < 0.5 } } || b.any { p -> e.any { (m, n) -> gapToPiece(p, a[m], a[n]) < 0.5 } } } } }
private fun edge(plot: Plot, f: List<P>) = Path().apply { val q = f.map(plot::at); moveTo(q[0].x, q[0].y); lineTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y) }
private fun DrawScope.outline(path: Path, color: Color) { drawPath(path, Color.White, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, color, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
private val PITCH = Color(0xFF07363A); private val FILLED = Color(0xFF1C7A3C)

@Composable
private fun WhichFills(stage: Stage, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val g = remember { Trio.make(stage.pose(), stage.rng).also { stage.asked() } }; val table = rememberTable(stage); remember { table.pin = g.nail }; val set = rememberGeo(); var bet by remember { mutableStateOf<Int?>(null) }; var there by remember { mutableStateOf(false) }; var last by remember { mutableStateOf(P.O) }
    val way = if (g.glass > 0) "anticlockwise" else "clockwise"; val turn = table.turn; if (bet != null && !there && !table.held && !table.live && abs(turn - g.glass) < 1e-6) { there = true; if (bet == g.right) sounds.good() else sounds.thud() }
    fun nm(i: Int) = "${'A' + i}"
    fun say(i: Int) { if (bet != null) return; bet = i; stage.answered(Told("spin-to", 0.55, nm(g.right), mapOf(Bug.WAY to nm(g.other))), nm(i), guess = 0.33, look = Look.of(g.flag), stage = 2, turned = 90.0) }
    val near = remember { val c = g.outs[3 - g.right - g.other]; (centroid(c) far g.nail) < (centroid(g.flag) far g.nail) }
    Place(t, if (bet == null) "Which outline will lie on the flag after a quarter turn '$way'?" else if (!there) (if (turn * g.glass < 0 && abs(turn) > 20) "That is the 'other' way round. Pull it $way." else "Now pull the glass a 'quarter', $way.") else if (bet == g.right) "Yes, '${nm(g.right)}': as far from the 'nail' as the flag is." else if (bet == g.other) "'${nm(g.other)}' would come if the glass turned the 'other' way." else "'${nm(bet!!)}' faces the right way, but lies '${if (near) "nearer to" else "further from"}' the nail.",
        if (bet == null) "The nail is in, and only the glass turns." else if (there && bet != g.right) "The flag fills '${nm(g.right)}'." else "", pad = {
        if (bet == null) Line { for (i in 0..2) Card(nm(i), Modifier.widthIn(min = 64.dp).semantics { contentDescription = "Outline ${nm(i)}" }, size = 20) { say(i) } } else if (there) Go(t, "Next", onTap = onNext) else Line(14) { Key(t, "Turn the glass anticlockwise", Icon.ANTI) { table.nudge(15.0) }; Key(t, "Turn the glass clockwise", Icon.CLOCK) { table.nudge(-15.0) } } }, low = 105) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), GLASS_SPAN) }; val paths = remember(plot) { g.outs.map { edge(plot, it) } }
        Backdrop { bricks(plot); painted(plot, g.flag) }
        Carried(plot, { table.move }) { pane(plot); for ((i, q) in paths.withIndex()) { if (bet == i) drawPath(q, Hue.brass, style = Stroke(15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); outline(q, if (there && i == g.right) FILLED else PITCH) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A flag on a brick wall, and three outlines on a pane of glass with a nail in it"; shows(Seen(if (bet == null) "WHICH" else if (there) "THERE" else "TURN", plot::at, g, table)) }.finger(onDown = { last = plot.back(it); if (bet != null && !there) table.hold(); !there }, onMove = { o, _ -> val p = plot.back(o); if (table.held) table.pull(last, p, 0.6); last = p },
            onUp = { o, tap -> if (table.held) table.let() else if (tap && bet == null) { val p = plot.back(o); val (i, d) = g.outs.mapIndexed { i, q -> i to minOf(gapToPiece(p, q[0], q[1]), centroid(q.drop(1)) far p) }.minBy { it.second }; if (d < 1.1) say(i) } })) { val p = Plot(plot.rect, plot.bounds); val m = table.move
            // The letters go with the glass, but stay upright.
            for ((i, q) in g.outs.withIndex()) { val c = p.at(m.apply(centroid(q.drop(1)))); drawCircle(Color.White, 12.dp.toPx(), c); drawCircle(PITCH, 12.dp.toPx(), c, style = Stroke(1.5.dp.toPx())); geo(set, nm(i), c, sans(16.sp, PITCH, FontWeight.Bold)) }
            if (there) { val a = g.outs[g.right][0]; arc(p, Circle(g.nail, a far g.nail), (a - g.nail).dir, g.glass, PITCH.copy(alpha = 0.55f), 2.dp, dash = true); for (q in listOf(a, g.flag[0])) { side(p, g.nail, q, PITCH, 2.dp, dash = true); ticks(p, g.nail, q, 1, PITCH) } }
            nailHead(p.at(g.nail)) } } }

/** The nail and four other places, well apart: what is left to choose from when two nails have missed. */
internal fun five(g: Pane, rng: Random): List<P> { val out = arrayListOf(g.nail); var gap = 3.0; while (out.size < 5) { val p = P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); if (out.all { (it far p) >= gap }) out += p else gap -= 0.01 }; return out.shuffled(rng) }

@Composable
private fun OnePane(stage: Stage, round: Int, onNext: () -> Unit) { val t = Hue.wall; val sounds = LocalSounds.current; val g = remember { Pane.make(round, stage.pose(), stage.rng, free = round == 2 || round == 1 && stage.depth >= 2).also { stage.asked() } }; val table = remember { Turntable(stage.still, catch = 8.0) }; rememberFrames(on = table.live) { table.step(it) }; val tilt = rememberTilt(); val feels = remember { tilt.value?.turn != null && !stage.moving }
    var nail by remember { mutableStateOf<P?>(null) }; var zero by remember { mutableStateOf<Double?>(null) }; var result by remember { mutableStateOf("") }; var told by remember { mutableStateOf(false) }; var stuck by remember { mutableStateOf<Double?>(null) }; var misses by remember { mutableIntStateOf(0) }
    /** Where a nail may go; null means on any cross. */
    val few = g.whole && misses > 1; val spots = remember(few) { if (!g.whole) g.holes else if (few) five(g, stage.rng) else null }
    /** How far the phone has been turned since the nail went in, clockwise above 0, caught at the quarters. */
    val phone by remember { derivedStateOf { val z = zero; val now = tilt.value?.turn; if (nail == null || z == null || now == null) 0.0 else short(now - z).let { r -> val q = Math.round(r / 90) * 90.0; if (abs(r - q) < 5) q else r } } }
    fun total() = stuck ?: short(phone - table.turn).let { if (it <= -179.99) 180.0 else it }
    val turned = total(); val quarter = abs(turned) in 89.0..91.0 || abs(turned) > 179
    fun judge() { val p = nail ?: return; val a = total(); val way = abs(short(a - g.deg)) < 1.0; if (!way) { result = if (abs(abs(a) - abs(g.deg)) < 1) "OTHER" else ""; return }
        val ok = p == g.nail; if (!told) { told = true; val h = whole(mid(g.flag[0], g.outline[0])); val c = whole(centroid(g.flag)); stage.answered(Told("find-pin", if (round == 2) 0.6 else 0.4, say(g.nail), buildMap { if (g.deg != 180.0 && h != g.nail) put(Bug.HALF, say(h)); if (c != g.nail) put(Bug.MIDDLE, say(c)) }), say(p), guess = if (g.whole) 0.0 else 1.0 / g.holes.size, look = Look.of(g.flag), stage = 1, turned = abs(g.deg)) }
        stuck = a; result = if (ok) "HOME" else "MISS"; if (ok) sounds.good() else { misses++; sounds.thud() } }
    if (quarter && !table.held && !table.live && result != "HOME" && result != "MISS") SideEffect { judge() }
    fun put(p: P) { if (result == "HOME" || result == "MISS") return; nail = p; table.home(); table.pin = p; zero = tilt.value?.turn; result = ""; sounds.thud() }
    fun out() { nail = null; table.home(); table.pin = null; stuck = null; result = "" }
    /** A press goes 15° on, or, when places are tried by the dozen, all the way at once. */
    fun press(way: Int) { result = ""; if (g.whole) table.glide(way * abs(g.deg)) else table.nudge(way * 15.0) }
    val miss = nail?.let { n -> g.outline[0] - Move.spin(n, g.deg).apply(g.flag[0]) }; val part = if (round == 2) "half" else "quarter"
    Place(t, when { result == "HOME" -> if (round == 2) "Filled! A 'half turn' ends the same, whichever way you go." else if (stage.depth >= 2) "Filled! The nail is 'as far' from each point as from its twin." else "Filled! All of it turned round 'one nail'."; result == "MISS" -> "The flag faces the right way, but all of it 'misses' by the same step."; result == "OTHER" -> "Now it faces the wrong way. Turn it the 'other' way round."; nail == null -> if (few) "Which of these 'five' is as far from 'every' point as from its twin?" else if (round == 0) "Where must the 'nail' go, so that a quarter turn fills the outline?" else if (!g.whole) "Pick the 'nail' hole that will work." else "No holes now: tap any 'cross' for the nail."
            else -> { val much = if (round == 2) "'half' way round" else "a 'quarter'"; if (feels) "Nailed! Turn the whole phone $much, or pull the glass." else "Nailed! Now pull the glass $much, or tap a 'round' arrow." } },
        when { result == "HOME" -> ""; result == "MISS" -> "Try another nail."; nail == null -> if (few) "" else if (round == 0) "Flag on the 'wall', outline on the 'glass'." else "A $part turn must fill the outline."; else -> "" }, pad = {
        if (result == "MISS" || result == "HOME") Go(t, if (result == "HOME") "Next" else "Pull the nail out") { if (result == "HOME") onNext() else out() }
        else { if (g.whole && !few && nail != null && abs(turned) < 1 && result == "") Nudges(t, "Nail") { d -> val p = nail!! + d; if (abs(p.x) <= 6 && abs(p.y) <= 6) put(p) }
            Line(14) { Key(t, "Turn the glass anticlockwise", Icon.ANTI, nail != null) { press(1) }; Key(t, "Turn the glass clockwise", Icon.CLOCK, nail != null) { press(-1) } } } }, low = 105) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), GLASS_SPAN) }; val path = remember(plot) { edge(plot, g.outline) }; var last by remember { mutableStateOf(P.O) }; var pulls by remember { mutableStateOf(false) }
        // The wall is level for whoever holds the phone; the glass turns with the phone, or by hand.
        val wall = { nail?.let { Move.spin(it, stuck?.let { s -> s + table.turn } ?: phone) } ?: Move.STAY }; val glass = { nail?.let { Move.spin(it, table.turn) } ?: Move.STAY }
        Carried(plot, wall) { bricks(plot); painted(plot, g.flag) }
        Carried(plot, glass) { pane(plot); outline(path, if (result == "HOME") FILLED else PITCH)
            if (spots == null && nail == null) { val c = 3.dp.toPx(); for (x in -6..6) for (y in -6..6) { val o = plot.at(P(x, y)); drawLine(Color(0x9907363A), o - Offset(c, 0f), o + Offset(c, 0f), 1.2.dp.toPx()); drawLine(Color(0x9907363A), o - Offset(0f, c), o + Offset(0f, c), 1.2.dp.toPx()) } }
            for (h in spots.orEmpty()) { val c = plot.at(h); drawCircle(Color.White, 15.dp.toPx(), c); drawCircle(Hue.brass, 12.dp.toPx(), c, style = Stroke(4.dp.toPx())); drawCircle(Color(0xFF3B2B1A), 6.dp.toPx(), c) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A flag painted on a brick wall, seen through a pane of glass"; shows(Seen(if (result != "") result else if (nail == null) "PICK" else "TURN", plot::at, g, table)) }.finger(onDown = { o -> last = plot.back(o); pulls = nail != null && result != "HOME" && result != "MISS"; if (pulls) table.hold(); result != "HOME" && result != "MISS" }, onMove = { o, _ -> val p = plot.back(o); if (pulls) { table.pull(last, p, 0.6); result = "" }; last = p },
            onUp = { o, tap -> val p = plot.back(o); if (pulls) table.let(); if (tap) { if (spots == null) { if (nail == null || abs(total()) < 1) put(whole(P(p.x.coerceIn(-6.0, 6.0), p.y.coerceIn(-6.0, 6.0)))) } else spots.minBy { it far p }.let { h -> if ((h far p) < 1.3 && (nail == null || nail != h)) { put(h) } } } })) { val p = Plot(plot.rect, plot.bounds); val n = nail; val m = glass()
            if (result == "MISS" && miss != null) for (i in 0..2) { val a = m.apply(g.outline[i] - miss); arrow(p, a, m.apply(g.outline[i]), Color(0xFF97104F), 3.dp) }
            // The trail of the pole's foot, and at depth 2 the two equal lengths that hold it to the nail.
            if (result == "HOME") { val a = g.flag[0]; val b = g.outline[0]; arc(p, Circle(g.nail, a far g.nail), (a - g.nail).dir, g.deg, PITCH.copy(alpha = 0.55f), 2.dp, dash = true); if (stage.depth >= 2) for (q in listOf(a, b)) { side(p, g.nail, q, PITCH, 2.dp, dash = true); ticks(p, g.nail, q, 1, PITCH) } }
            if (n != null) nailHead(p.at(n)) }
        if (nail == null) { if (spots == null) QuietSpot("A cross on the glass", plot.at(P(-3, 2))) { put(P(-3, 2)) } else for ((i, h) in spots.withIndex()) QuietSpot("Hole ${i + 1}", plot.at(h)) { put(h) } } } }

private fun DrawScope.bricks(plot: Plot) { val h = 1.5; val w = 3.6; val c = plot.at(P.O); val far = size.maxDimension * 1.6f; drawRect(Color(0xFFA5DED6), c - Offset(far, far), Size(2 * far, 2 * far)); val k = plot.scale; val rows = (far / k / h).toInt() + 1; val cols = (far / k / w).toInt() + 1
    for (j in -rows..rows) { val y = c.y - (j * h * k).toFloat(); drawLine(Color(0xFF7DC2BA), Offset(c.x - far, y), Offset(c.x + far, y), 3.dp.toPx()); drawLine(Color(0x59FFFFFF), Offset(c.x - far, y + 2.5.dp.toPx()), Offset(c.x + far, y + 2.5.dp.toPx()), 1.5.dp.toPx()); val off = if (j % 2 == 0) 0.0 else w / 2
        for (i in -cols..cols) { val x = c.x + ((i * w + off) * k).toFloat(); drawLine(Color(0xFF7DC2BA), Offset(x, y), Offset(x, y - (h * k).toFloat()), 3.dp.toPx())
            if ((i * 7 + j * 13).mod(11) == 0) drawRect(Color(0x2EFFFFFF), Offset(x + 3.dp.toPx(), y - (h * k).toFloat() + 3.dp.toPx()), Size((w * k).toFloat() - 6.dp.toPx(), (h * k).toFloat() - 6.dp.toPx())); if ((i * 5 + j * 3).mod(13) == 0) drawRect(Color(0x1F0B4F55), Offset(x + 3.dp.toPx(), y - (h * k).toFloat() + 3.dp.toPx()), Size((w * k).toFloat() - 6.dp.toPx(), (h * k).toFloat() - 6.dp.toPx())) } } }
private fun DrawScope.painted(plot: Plot, f: List<P>) { val q = f.map(plot::at); val cloth = Path().apply { moveTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y); close() }; drawPath(cloth, Color(0xFFF0455C)); drawPath(cloth, Color(0xFFA81A3A), style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)); drawLine(Color(0xFF7A1130), q[0], q[1], 7.dp.toPx(), StrokeCap.Round); drawCircle(Color(0xFF7A1130), 7.dp.toPx(), q[0]); val m = (q[1] + q[2] + q[3]) / 3f; drawCircle(Color(0xFFFFE3A0), plot.px(0.34), m) }
private fun DrawScope.pane(plot: Plot) { val a = plot.at(P(-6.9, 6.9)); val s = Size(plot.px(13.8), plot.px(13.8)); val r = CornerRadius(18.dp.toPx()); drawRoundRect(Color(0x33FFFFFF), a, s, r); drawRoundRect(Color(0xCCFFFFFF), a, s, r, style = Stroke(3.dp.toPx())); drawRoundRect(Color(0x552B7F88), a - Offset(2.dp.toPx(), 2.dp.toPx()), Size(s.width + 4.dp.toPx(), s.height + 4.dp.toPx()), r, style = Stroke(1.5.dp.toPx()))
    for ((x, w) in listOf(-4.2 to 1.3, -2.2 to 0.5)) drawPath(Path().apply { val p = listOf(P(x, 6.6), P(x + w, 6.6), P(x + w - 2.6, 2.6), P(x - 2.6, 2.6)).map(plot::at); moveTo(p[0].x, p[0].y); for (i in 1..3) lineTo(p[i].x, p[i].y); close() }, Color(0x3DFFFFFF)) }
private fun DrawScope.nailHead(c: Offset) { drawCircle(Color(0x40000000), 13.dp.toPx(), c + Offset(2.dp.toPx(), 3.dp.toPx())); drawCircle(Color(0xFF5B6670), 12.dp.toPx(), c); drawCircle(Color(0xFFB9C4CC), 10.dp.toPx(), c); drawCircle(Color(0xFFE9EFF3), 5.dp.toPx(), c - Offset(2.dp.toPx(), 3.dp.toPx())); drawCircle(Color(0xFF3A444C), 2.dp.toPx(), c) }
