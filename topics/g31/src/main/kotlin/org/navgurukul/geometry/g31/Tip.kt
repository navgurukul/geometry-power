package org.navgurukul.geometry.g31

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.hatch
import org.navgurukul.geometry.kit.geo.inside
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// Way in 4. A card triangle, a ruler's edge and one fingertip.

internal object Card { val face = Color(0xFFE2B26B); val low = Color(0xFFB97F3C); val lines = Color(0xFFC08B45); val edge = Color(0xFF6E451A); val pencil = Color(0xFF3D3A5C); val steel = Color(0xFFC9D3DD); val steelDark = Color(0xFF6B7885); val skin = Color(0xFFB9784F) }

/** The card as seen from above when it tips by [tip] (−1 to 1) about the line through [p] in direction [u]: the side that sinks looks shorter and darker. */
internal fun tipped(ps: List<P>, p: P, u: P, tip: Double): List<P> { val k = cos(tip * 48 * PI / 180); val n = u.left; return ps.map { q -> val v = q - p; p + u * (v dot u) + n * ((v dot n) * k) } }
internal fun DrawScope.card(plot: Plot, ps: List<P>, p: P? = null, u: P = P(1, 0), tip: Double = 0.0) { val qs = if (p == null) ps else tipped(ps, p, u, tip); val o = trace(plot, qs); val drop = (5 + 9 * abs(tip)).dp.toPx(); drawContext.transform.translate(drop, drop); drawPath(o, Color(0x33000000)); drawContext.transform.translate(-drop, -drop)
    drawPath(o, Card.face); val d = (qs[1] - qs[0]).dir; hatch(plot, qs, Card.lines, 6.dp, d + 90)
    if (p != null && abs(tip) > 0.02) { val (l, r) = cut(qs, p, p + u); val sinks = if (tip > 0) l else r; if (sinks.size > 2) area(plot, sinks, Card.low.copy(alpha = 0.75f * abs(tip).toFloat().coerceAtMost(1f))) }
    drawPath(o, Card.edge, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)); for (i in qs.indices) plot.ink.line(plot.at(qs[i]), plot.at(qs[(i + 1) % qs.size]), 2.dp.toPx()) }
/** A steel ruler on its edge, lying under the card along [u] through [p]. */
internal fun DrawScope.ruler(plot: Plot, p: P, u: P, half: Double) { val a = plot.at(p - u * half); val b = plot.at(p + u * half); val w = 13.dp.toPx(); drawLine(Color(0x33000000), a + Offset(4.dp.toPx(), 5.dp.toPx()), b + Offset(4.dp.toPx(), 5.dp.toPx()), w, StrokeCap.Butt); drawLine(Card.steelDark, a, b, w, StrokeCap.Butt); drawLine(Card.steel, a, b, w - 3.dp.toPx(), StrokeCap.Butt)
    val d = (b - a) / (b - a).getDistance(); val n = Offset(d.y, -d.x); val g = 9.dp.toPx(); val len = (b - a).getDistance(); var x = g; var i = 1; while (x < len) { drawLine(Card.steelDark, a + d * x + n * (w * 0.4f), a + d * x + n * (w * if (i % 5 == 0) -0.1f else 0.15f), 1.dp.toPx()); x += g; i++ }; plot.ink.line(a, b, w / 2) }
/** The edge itself, drawn over the card: what the card really lies on. */
internal fun DrawScope.edge(plot: Plot, p: P, u: P, half: Double, held: Boolean) = side(plot, p - u * half, p + u * half, if (held) Color(0xFFB0215A) else Card.steelDark, if (held) 3.dp else 2.dp, dash = true)
/** A hand reaching in from below, its first finger stretched out with the tip under [p]: the other fingers folded, then the wrist and a sleeve. */
internal fun DrawScope.fingertip(plot: Plot, p: P) = set(plot.at(p), -25f) { val dark = Color(0xFF8C5533); val fine = Stroke(1.6f)
    drawPath(SLEEVE, Color(0xFF2F7F86)); drawPath(SLEEVE, Color(0xFF1D5A60), style = fine); for (y in 0..5) drawLine(Color(0xFFFFE0A8).copy(alpha = 0.55f), Offset(-26f, 262f + y * 46f), Offset(64f, 262f + y * 46f), 3f); drawRoundRect(Color(0xFFFFE0A8), Offset(-28f, 232f), Size(94f, 13f), CornerRadius(5f))
    drawPath(HAND, Card.skin); drawPath(HAND, dark, style = fine); for ((x, y, r) in FOLDED) { drawCircle(Card.skin, r, Offset(x, y)); drawArc(dark, 150f, 215f, false, Offset(x - r, y - r), Size(2 * r, 2 * r), style = fine) }
    for (y in listOf(33f, 66f)) for (k in listOf(0f, 3.6f)) drawLine(dark.copy(alpha = 0.6f), Offset(-8.5f, y + k), Offset(8.5f, y + k + 1f), 1.1f, StrokeCap.Round); drawOval(Color(0xFFE9B894), Offset(-8f, -9f), Size(16f, 21f)) }
private val HAND = Path().apply { moveTo(-13f, 0f); cubicTo(-13f, -17f, 13f, -17f, 13f, 0f); lineTo(14.5f, 98f); lineTo(66f, 122f); cubicTo(74f, 150f, 62f, 188f, 50f, 204f); lineTo(48f, 240f); lineTo(-10f, 240f); lineTo(-12f, 204f); cubicTo(-34f, 178f, -30f, 142f, -14.5f, 104f); close() }
private val SLEEVE = Path().apply { moveTo(-24f, 236f); lineTo(62f, 236f); lineTo(74f, 640f); lineTo(-36f, 640f); close() }
private val FOLDED = listOf(Triple(27f, 108f, 13f), Triple(46f, 115f, 12.5f), Triple(62f, 126f, 11.5f))
internal fun DrawScope.touchPoint(plot: Plot, p: P, held: Boolean = false) { val o = plot.at(p); drawCircle(Color(0xFFB0215A).copy(alpha = if (held) 0.30f else 0.18f), (if (held) 24 else 18).dp.toPx(), o); drawCircle(Color.White, 8.dp.toPx(), o); drawCircle(Color(0xFFB0215A), 6.dp.toPx(), o); plot.ink.dot(o, 9.dp.toPx()) }

@Composable internal fun Fingertip(stage: Stage) = when (stage.depth) { 1 -> ManyEdges(stage); 2 -> Strips(stage); else -> Weigh(stage) }
private class Cut(stage: Stage) { val base = listOf(P(0, 0), P(18, 0), P(5.5, 15)); val posed = posed(stage, base); val ps = base.map(posed.f); val g = centroid(ps); val span = spanOf(ps, 3.0) }

@Composable private fun ManyEdges(stage: Stage) { val c = remember { Cut(stage) }; val ps = c.ps; var step by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<P?>(null) }; val fall = rememberRun(bet, stage.still, 1300); val u0 = remember { (ps[1] - ps[0]).unit }; val ways = remember { listOf(100.0, 38.0, 160.0).map { P.polar(1.0, u0.dir + it) } }
    var line by remember { mutableIntStateOf(0) }; var off by remember { mutableDoubleStateOf(4.6) }; var drawn by remember { mutableStateOf(listOf<Int>()) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); var good by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var raw by remember { mutableDoubleStateOf(0.0) }
    val u = ways[line.coerceAtMost(2)]; val p = c.g + u.left * off; val tip = (-off / 3.2).coerceIn(-1.0, 1.0) // the balance point lies on the side that sinks
    fun slide(to: Double) { val was = off; off = (if (abs(to) < 0.55) 0.0 else to).coerceIn(-6.0, 6.0); if (was != 0.0 && off == 0.0) buzz() }
    fun draw() { if (off == 0.0 && line !in drawn) { drawn = drawn + line; sound.good(); if (line < 2) { line++; off = if (line == 1) -4.4 else 4.2 } else step = 2 } }
    if (step == 4) { Question(stage, remember { Make.of(stage.rng, "balance", stage.world, 0.25) }) { stage.done(Keepsake("Every balancing line of a card passes through one spot. On that spot the whole card rests: the centroid.", "a third of the way up", "Three ruler lines crossed at one point, and the card stayed on your fingertip there.")) }; return }
    Place(Airs.table, when (step) { 0 -> if (bet == null) "Carry this card on 'one' fingertip. Where would you hold it?" else if (fall.value < 1f) "Here goes…" else if (good) "It holds! But could you 'find' that spot without luck?" else "It tips: the 'heavier' side goes down. Let a ruler help."; 1 -> if (off == 0.0) "The card 'balances' on this edge. Draw along it." else when (drawn.size) { 0 -> "Slide the ruler until the card lies 'level' on its edge."; 1 -> "The ruler is turned. Find 'another' line that holds the card."; else -> "Turned once more. Where will 'this' line go?" }
        2 -> "Three lines, and they all cross at 'one' spot. Put your fingertip there."; else -> "It lies level on one finger. The spot is called the 'centroid'." }, when (step) { 1 -> if (off != 0.0) "Move towards the sinking, dark side." else ""; 3 -> "Every balancing line goes through it."; 2 -> "You can do this with real card, too."; else -> "" },
        pad = { when (step) { 0 -> Go("Take the ruler", bet != null && fall.value >= 1f) { step = 1 }; 1 -> { Reach { val s = if (u.left.x <= 0) 1 else -1; Pick("←", says = "Slide the ruler left") { slide(off + s) }; Pick("→", says = "Slide the ruler right") { slide(off - s) } }; Go("Draw the line", off == 0.0) { draw() } }; 3 -> Go("Now you") { step = 4 } } }) {
        Plane(c.span, "card", "A card triangle on a table", step * 10 + line, awake = awake, spill = true, onDown = { q -> when (step) { 0 -> bet == null; 1 -> { held = true; raw = off; true }; 2 -> true; else -> false } }, onMove = { _, by -> if (step == 1) raw += by dot u.left; slide(raw) }, onUp = { q, tapped -> held = false; if (tapped && step == 0 && holds(ps, q)) { good = (q far c.g) <= stage.slack(Sense.LENGTH, 6.0); stage.estimated(Sense.LENGTH, (q - ps[0]) dot u0.left, (c.g - ps[0]) dot u0.left); bet = if (good) c.g else q } else if (tapped && step == 1) slide((q - c.g) dot u.left) else if (tapped && step == 2 && (q far c.g) < 2.4) { step = 3; sound.good() } },
            spots = { plot -> if (step == 0) QuietSpot("A place on the card", plot.at(mid(c.g, ps[2]))) { if (bet == null) bet = mid(c.g, ps[2]) } else if (step == 2) QuietSpot("Where the lines cross", plot.at(c.g)) { step = 3; sound.good() } }) { plot ->
            when (step) { 0 -> { val b = bet; if (b == null) card(plot, ps) else { fingertip(plot, b); val v = (c.g - b); val t = if (good) 0.06 * kotlin.math.sin(fall.value * 20) * (1 - fall.value) else part(fall.value, 0.2f, 1f).toDouble(); if (v.len < 1e-6) card(plot, ps) else card(plot, ps, b, v.left.unit * -1.0, t); touchPoint(plot, b) } }
                1 -> { ruler(plot, p, u, 13.5); card(plot, ps, p, u, tip); for (i in drawn) pencil(plot, ps, c.g, ways[i]) { q -> tipped(listOf(q), p, u, tip)[0] }; edge(plot, p, u, 13.5, off == 0.0) }
                2 -> { card(plot, ps); for (i in drawn) pencil(plot, ps, c.g, ways[i]) }; else -> { fingertip(plot, c.g); card(plot, ps); for (i in drawn) pencil(plot, ps, c.g, ways[i]); touchPoint(plot, c.g) } } } } }
/** A pencil line across the card. */
internal fun DrawScope.pencil(plot: Plot, ps: List<P>, p: P, u: P, lie: (P) -> P = { it }) { val cuts = ps.indices.mapNotNull { i -> org.navgurukul.geometry.core.geo.meetPieces(ps[i], ps[(i + 1) % ps.size], p - u * 60.0, p + u * 60.0) }; if (cuts.size >= 2) { val a = cuts.maxBy { (it - p) dot u }; val b = cuts.minBy { (it - p) dot u }; side(plot, lie(a), lie(b), Card.pencil, 2.5.dp) } }

/** Why the line from a corner to the middle: each thin strip balances at its own middle. */
@Composable private fun Strips(stage: Stage) { val c = remember { Cut(stage) }; val ps = c.ps; val n = 6; var hit by remember { mutableStateOf(listOf<Int>()) }; var wrong by remember { mutableIntStateOf(-1) }; var step by remember { mutableIntStateOf(0) }; var laid by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val awake = rememberAwake(); val grow = rememberRun(if (step >= 1) 1 else null, stage.still, 900); val second = rememberRun(if (step >= 2) 1 else null, stage.still, 700)
    // A finger on the strip, to slide or to move with buttons, for those who would rather not aim.
    var mark by remember { mutableDoubleStateOf(if (stage.rng.nextBoolean()) 0.14 else 0.86) }; var moved by remember { mutableStateOf(false) }; var slides by remember { mutableStateOf(false) }; val on = (0 until n).firstOrNull { it !in hit } ?: 0; val wide = 18 * (1 - (on + 0.5) / n)
    val top = ps[2]; val foot = mid(ps[0], ps[1]); fun strip(i: Int): List<P> { val s = i / n.toDouble(); val t = (i + 1) / n.toDouble(); return listOf(along(ps[0], top, s), along(ps[1], top, s), along(ps[1], top, t), along(ps[0], top, t)) }; fun middle(i: Int) = along(foot, top, (i + 0.5) / n)
    fun ends(i: Int): Pair<P, P> { val s = (i + 0.5) / n; return along(ps[0], top, s) to along(ps[1], top, s) }
    fun at(p: P): Pair<Int, Double> { val h = ((p - ps[0]) cross (ps[1] - ps[0])) / ((top - ps[0]) cross (ps[1] - ps[0])); val i = (h * n).toInt().coerceIn(0, n - 1); val (a, b) = ends(i); return i to ((p - a) dot (b - a)) / ((b - a) dot (b - a)) }
    fun held() = ends(on).let { (a, b) -> along(a, b, mark) }
    fun touch(i: Int, x: Double) { if (step != 0 || i in hit) return; if (abs(x - 0.5) < maxOf(0.14, 0.05 * n / (n - i))) { wrong = -1; sound.pop(); mark = if (mark < 0.5) 0.86 else 0.14; moved = false; hit = hit + i; if (hit.size >= 3) { hit = (0 until n).toList(); step = 1; sound.good() } } else { wrong = i; sound.thud() } }
    if (step == 5) { Question(stage, remember { Make.of(stage.rng, "balance", stage.world, 0.3) }) { stage.done(Keepsake("A median runs from a corner to the middle of the far side. The medians cross at the balance point, a third of the way up.", "1 part from the side, 2 from the corner", "Every strip of your card balanced at its own middle, and those middles made the median.")) }; return }
    Place(Airs.table, when (step) { 0 -> if (wrong >= 0) "That strip tips. A strip balances where both ends are 'equally' long." else if (hit.isEmpty()) "The card is cut in thin strips. Tap a strip where it 'balances'." else "Good. ${3 - hit.size} more, on other strips."; 1 -> "All lie on one line, from the corner to the far 'middle'. It is a 'median'."; 2, 3 -> if (laid == 0) "They cross where it balances. How far 'up'? Lay the short part along." else "The short part fits $laid ${if (laid == 1) "time" else "times"} so far."; else -> "It fits 'three' times. The balance point is a 'third' of the way up." },
        when (step) { 1 -> "Tap the 'middle' of another side."; 4 -> "One part up, two parts from the corner."; else -> "" },
        pad = { when (step) { 0 -> Reach { val w = ps[1] - ps[0]; val (a, b) = if (abs(w.x) >= abs(w.y)) (if (w.x > 0) "←" to "→" else "→" to "←") else if (w.y > 0) "↓" to "↑" else "↑" to "↓"
            for ((s, d) in listOf(a to -0.12, b to 0.12).sortedBy { it.first in "→↓" }) Pick(s, says = if (d < 0) "Towards the first end" else "Towards the other end") { mark = (mark + d).coerceIn(0.14, 0.86); moved = true; wrong = -1 }; Go("Hold it here", moved) { touch(on, mark) } }; 1 -> Reach { Pick("Median to the next side") { step = 2; sound.pop() } }; 2 -> Go("Lay it along") { laid++; sound.pop(); if (laid == 3) { step = 4; sound.good() } }; 4 -> Go("Now you") { step = 5 } } }) {
        Plane(c.span, "card", "A card triangle cut in strips" + if (step == 0) ". You hold strip ${on + 1}, ${num(mark * wide)} cm from one end and ${num((1 - mark) * wide)} cm from the other." else "", step, awake = awake, onDown = { p -> slides = step == 0 && (p far held()) < 3; step < 2 }, onMove = { p, _ -> if (slides && step == 0) { val (a, b) = ends(on); mark = (((p - a) dot (b - a)) / ((b - a) dot (b - a))).coerceIn(0.05, 0.95); moved = true; wrong = -1 } }, onUp = { p, tapped -> slides = false; if (tapped && step == 0 && holds(ps, p)) at(p).let { (i, x) -> touch(i, x) } else if (tapped && step == 1 && ((p far mid(ps[1], ps[2])) < 2.4 || (p far mid(ps[2], ps[0])) < 2.4)) { step = 2; sound.pop() } },
            tags = { if (step == 4) listOf(org.navgurukul.geometry.kit.geo.onSide("1", foot, along(foot, top, 1 / 3.0), ps[0], Card.pencil), org.navgurukul.geometry.kit.geo.onSide("2", along(foot, top, 1 / 3.0), top, ps[0], Card.pencil)) else emptyList() }) { plot -> card(plot, ps)
            if (step <= 1) for (i in 0 until n) { val s = strip(i); val bad = wrong == i; if (bad) area(plot, s, Color(0xFFB0215A).copy(alpha = 0.28f)); path(plot, s, Card.edge, 1.5.dp, closed = true) }; if (step == 0 && wrong >= 0) { val s = strip(wrong); ticks(plot, s[0], s[1], 1, Color(0xFFB0215A)) }
            if (step >= 1) side(plot, top, foot, Card.pencil, 3.5.dp, upTo = grow.value); if (step == 1) for (q in listOf(mid(ps[1], ps[2]), mid(ps[2], ps[0]))) dot(plot, q, Color(0xFFB0215A), 7.dp, open = true); if (step >= 1) { ticks(plot, ps[0], foot, 1, Color(0xFFB0215A)); ticks(plot, foot, ps[1], 1, Color(0xFFB0215A)) }
            if (step >= 2) { side(plot, ps[0], mid(ps[1], ps[2]), Card.pencil, 3.dp, upTo = second.value); for (k in 0 until laid) { val a = along(foot, top, k / 3.0); val b = along(foot, top, (k + 1) / 3.0); side(plot, a, b, if (k % 2 == 0) Color(0xFFB0215A) else Color(0xFFE58B2A), 7.dp) }; if (second.value >= 1f) touchPoint(plot, c.g) }
            if (step <= 1) for (i in hit) dot(plot, middle(i), Card.pencil, 5.dp); if (step == 0) touchPoint(plot, held()) } } }

/** Cut along a balancing line: 5 small cards against 4, and still level. */
@Composable private fun Weigh(stage: Stage) { val c = remember { Cut(stage) }; val ps = c.ps; val small = remember { nine(ps) }; var step by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf("") }; var seen by remember { mutableStateOf(setOf<Int>()) }; val sound = LocalSounds.current; val awake = rememberAwake(); val u = remember { (ps[1] - ps[0]).unit }; val apart = rememberRun(if (step >= 1) 1 else null, stage.still, 700)
    fun turn(i: Int) { if (step != 1 || i in seen) return; seen = seen + i; sound.pop(); if (seen.size == 9) { step = 2; sound.good() } }
    LaunchedEffect(Unit) { stage.asked() }
    val wide = seen.count { it < 5 }; val high = seen.size - wide; val pw = seen.filter { it < 5 }.sumOf { PULLS[it] }; val ph = seen.filter { it >= 5 }.sumOf { PULLS[it] }
    fun say(what: String) { said = what; step = 1; sound.pop() }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, "balance", stage.world, 0.36) }) { stage.done(Keepsake("A balancing line need not cut a card into equal halves. Weight that lies further out pulls harder.", "2 + 2 + 2 + 1 + 1 = 1 + 1 + 2 + 4", "Your card balanced with 5 small cards on one side and 4 on the other.")) }; return }
    Place(Airs.table, when (step) { 0 -> "The card lies level. Cut it along the ruler: which piece is 'heavier'?"; 1 -> if (seen.isEmpty()) "Cut it into nine small 'equal' cards. Tap them: count each side." else "The number says how 'far out' that small card lies. Go on."; else -> if (said == Make.WIDE) "Yes: 5 cards against 4. Yet the 'pull' is 8 on both sides." else "The wide piece: 5 cards against 4. Yet the 'pull' is 8 on both sides." },
        when (step) { 0 -> "Tap a piece, or 'The same'."; 1 -> ""; else -> "The four lie further out." },
        pad = { if (step > 0) Reach { Note("wide: $wide cards, pull $pw"); Note("corner: $high cards, pull $ph") }; when (step) { 0 -> Reach { Pick("Corner piece") { say(Make.TIP) }; Pick("The same") { say(Make.SAME) }; Pick("Wide piece") { say(Make.WIDE) } }; 1 -> Reach { Pick("Turn over the next") { turn((0..8).first { it !in seen }) } }; else -> Go("Now you") { step = 3 } } }) {
        Plane(c.span, "card", "A card triangle on the edge of a ruler", step, awake = awake, onDown = { step < 2 }, onUp = { p, tapped -> if (tapped && holds(ps, p)) { if (step == 0) say(if (((p - c.g) dot u.left) < 0) Make.WIDE else Make.TIP) else small.indexOfFirst { holds(it, p) }.takeIf { it >= 0 }?.let { turn(it) } } },
            tags = { val shift = u.left * (0.55 * apart.value); val out = ArrayList<Tag>(); if (step >= 1) for (i in seen) out += inside("${PULLS[i]}", small[i].map { if (i < 5) it - shift else it + shift }, Card.edge, 18f, key = "p$i"); out }) { plot -> ruler(plot, c.g, u, 13.5); val k = apart.value
            if (step == 0) { card(plot, ps); edge(plot, c.g, u, 13.5, true) } else { val shift = u.left * (0.55 * k); val (l, r) = cut(ps, c.g, c.g + u); card(plot, r.map { it - shift }); card(plot, l.map { it + shift }); for (i in 0..8) { val s = small[i].map { if (i < 5) it - shift else it + shift }; if (i in seen) area(plot, s, if (i < 5) Color(0xFFFFE3A8) else Color(0xFFFFC2D6)); path(plot, s, Card.edge, 1.5.dp, closed = true) } } } } }

/** The card cut into nine equal small ones: first the five of the wide strip, then the four above the balancing line. */
internal fun nine(ps: List<P>): List<List<P>> { val e = (ps[1] - ps[0]) / 3.0; val f = (ps[2] - ps[0]) / 3.0; fun q(i: Int, j: Int) = ps[0] + e * i.toDouble() + f * j.toDouble()
        val up = { i: Int, j: Int -> listOf(q(i, j), q(i + 1, j), q(i, j + 1)) }; val down = { i: Int, j: Int -> listOf(q(i + 1, j), q(i + 1, j + 1), q(i, j + 1)) }
    return listOf(up(0, 0), up(1, 0), up(2, 0), down(0, 0), down(1, 0), up(0, 1), up(1, 1), down(0, 1), up(0, 2)) }
/** How far each lies from the balancing line, counted in thirds of a row. */
internal val PULLS = listOf(2, 2, 2, 1, 1, 1, 1, 2, 4)
internal fun balancePoint(tri: List<P>) = meet(tri[2], mid(tri[0], tri[1]), tri[0], mid(tri[1], tri[2]))
