package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Three people cut one shape. Each left only a sum; the learner finds the cut that it tells of.

private val MAT = down(Color(0xFF155E54), Color(0xFF0F4B45), Color(0xFF0B3A37))
private val creams = listOf(Color(0xFFFFF1C9), Color(0xFFFFC9A3), Color(0xFFBFE6D2), Color(0xFFD9CDF3), Color(0xFFFFD9E2), Color(0xFFC8E3FA))
private const val B = 10.0; private const val C = 4.0; private const val H6 = 6.0; private const val OFF = 2.0
private val paper = trap(B, C, H6, OFF)

/** The mat, a sheet in pieces on it, and what glows. */
internal class Desk(val whole: List<P>) { val pieces = mutableStateListOf(whole); var glow by mutableIntStateOf(-1); var twin by mutableFloatStateOf(0f); var from by mutableStateOf<P?>(null); var to by mutableStateOf<P?>(null); var apart by mutableFloatStateOf(0f)
    fun reset() { pieces.clear(); pieces += whole; glow = -1; twin = 0f; from = null; to = null; apart = 0f }
    fun cut(a: P, b: P): Boolean { for (i in pieces.indices) split(pieces[i], a, b)?.let { (p, q) -> pieces.removeAt(i); pieces.add(i, p); pieces.add(i + 1, q); apart = 0f; return true }; return false } }

@Composable
internal fun CutWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val last = remember { Make.of(if (stage.depth >= 3) Make.MIXED else Make.LEVEL, stage.rng, stage.world) }
    when (at) { 0 -> Slips(stage) { at = if (stage.depth >= 3) 1 else 2 }; 1 -> House(stage) { at = 2 }; else -> AskView(stage, last) { stage.done(Keep.cuts) } } }

/** Depth 2 begins with the easy slip, depth 3 with the hard one, and depth 4 with letters only. */
@Composable
private fun Slips(stage: Stage, onDone: () -> Unit) { val order = remember { when (stage.depth) { 2 -> listOf(Way.ASHA, Way.DEV, Way.MEENA); 3 -> listOf(Way.DEV, Way.MEENA, Way.ASHA); else -> listOf(Way.MEENA, Way.DEV, Way.ASHA) } }; val letters = stage.depth >= 4
    var i by remember { mutableIntStateOf(0) }; val desk = remember { Desk(paper) }; var step by remember { mutableStateOf("find") }; var other by remember { mutableStateOf<Way?>(null) }; var misses by remember { mutableIntStateOf(0) }; val tapped = remember { mutableStateListOf<Int>() }; val sounds = LocalSounds.current; val way = order[i.coerceAtMost(2)]
    LaunchedEffect(i, step) { if (step == "find") stage.asked() }
    val q = { w: Way -> Q(Make.LEVEL, 0.45, w.name, emptyMap(), Task.Level(Hill(B, C, H6), Task.What.AREA), "", "", emptyList(), stage.depth.coerceIn(3, 4)) }
    fun chose(w: Way) { if (step != "find") return; if (misses == 0) stage.answered(q(way), w.name, w == way, guess = 0.33, stage = stage.depth.coerceAtLeast(3), turned = 0.0, look = lookAt(paper)); if (w == way) { other = null; step = "found"; sounds.good() } else { misses++; other = w; step = "other"; sounds.thud() } }
    val sum = if (letters) way.letters else way.sum(B, C, H6); val names = "a = 4, b = 10, h = 6".replace(" = ", "\u00A0=\u00A0")
    val say = when (step) {
        "find" -> if (letters && i == 0) "${way.who} wrote only letters: $names. How did she make it?" else if (i == 0) "${way.who} left only this 'sum' for the sheet. Make the same 'cut'." else "${way.who} did it another way. Can you?"
        "other" -> "That cut gives '${other?.let { if (letters) it.letters else it.sum(B, C, H6) }}'. ${way.who} wrote something else."
        "found" -> when (way) { Way.ASHA -> "A leaning box 4 wide, and a triangle on '6', what is left of 10."; Way.DEV -> "Two triangles, both 6 'high'. One has the 10 as its 'base', one the 4."; Way.MEENA -> "She turned a twin beside it: a leaning box '14' wide. Her sheet is 'half'." } + if (i == 0 && way != Way.MEENA) " Tap its parts." else ""
        "four" -> if (tapped.isEmpty()) "A fourth said '10 × 6 = 60'. Tap the parts of that box that are 'empty'." else "One 'empty' corner found. Is there another?"
        else -> "'18' of that box is 'empty', so 60 is too much. All three found '42'." }
    Place(say, MAT, light = true, high = 130, pad = { when (step) {
        "find" -> { Slip(way.who, sum); Reach { Pick("Turn a twin beside it") { desk.twin = 0.001f; chose(Way.MEENA) } } }
        "other" -> { Slip(way.who, sum); Go("Join it again") { desk.reset(); step = "find"; other = null } }
        "found" -> { Terms(way, letters, desk); Go("Go on") { desk.reset(); misses = 0; if (i < 2) { i++; step = "find" } else step = "four" } }
        "four" -> Sum("10 × 6 = 'covers 60'?"); else -> { Sum("${nice(B * H6)} − 6 − 12 = 'covers ${nice(area(paper))}'"); Go("Go on", onClick = onDone) } } }) {
        MatScene(stage.still, desk, "$step$i", cuts = if (step == "find") chords(B, C, H6, OFF).map { Triple(it.a, it.b, it.says) } else emptyList(), letters = letters, box = step == "four" || step == "end", tapped = tapped, named = step == "find" || step == "four" || step == "end",
            onCut = { a, b -> val c = chords(B, C, H6, OFF).first { it.a.near(a) && it.b.near(b) }; desk.cut(a, b); chose(c.way!!) }, onTap = { p -> if (step == "found") { desk.glow = desk.pieces.indexOfFirst { holds(it, p) }.takeIf { it != desk.glow } ?: -1; if (desk.glow >= 0) sounds.pop() }
                else if (step == "four") { val k = if (holds(tri(2.0, 6.0, 0.0).let { listOf(P(0.0, 0.0), P(2.0, 6.0), P(0.0, 6.0)) }, p)) 0 else if (holds(listOf(P(10.0, 0.0), P(10.0, 6.0), P(6.0, 6.0)), p)) 1 else -1; if (k >= 0 && k !in tapped) { tapped += k; sounds.good(); if (tapped.size == 2) step = "end" } else sounds.thud() } }) } }

/** A torn slip with somebody's sum. */
@Composable private fun Slip(who: String, sum: String) = Sum("$who: $sum", size = 18)
/** The terms of a sum: a tap makes the piece glow that each stands for. */
@Composable private fun Terms(way: Way, letters: Boolean, desk: Desk) { val twin = way == Way.MEENA; val ts = when (way) { Way.ASHA -> if (letters) listOf("a × h", "(b − a) × h ÷ 2") else listOf("${nice(C)} × ${nice(H6)}", "${nice(B - C)} × ${nice(H6)} ÷ 2"); Way.DEV -> if (letters) listOf("a × h ÷ 2", "b × h ÷ 2") else listOf("${nice(C)} × ${nice(H6)} ÷ 2", "${nice(B)} × ${nice(H6)} ÷ 2"); Way.MEENA -> if (letters) listOf("(a + b) × h", "÷ 2") else listOf("${nice(B + C)} × ${nice(H6)}", "÷ 2") }
    /** Which piece a term means, by what that piece covers. */
    fun piece(k: Int): Int { val want = when (way) { Way.ASHA -> if (k == 0) C * H6 else (B - C) * H6 / 2; Way.DEV -> if (k == 0) C * H6 / 2 else B * H6 / 2; Way.MEENA -> -1.0 }; return desk.pieces.indices.firstOrNull { i -> val e = Easy.of(desk.pieces[i]); same(area(desk.pieces[i]), want) && (way != Way.ASHA || (e?.c == 0.0) == (k == 1)) } ?: -1 }
    Reach { ts.forEachIndexed { k, s -> if (k == 1 && !twin) T2("+"); Pick(s, on = if (twin) desk.glow == 10 + k else desk.glow == piece(k), says = s) { desk.glow = if (twin) 10 + k else piece(k) } }; Sum("= '${nice(area(paper))}'", size = 18) } }
@Composable private fun T2(s: String) = Tell(s, style = org.navgurukul.geometry.kit.display(22.sp2, Color.White), light = true)
private val Int.sp2 get() = androidx.compose.ui.unit.TextUnit(toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

/** Their own cuts on a wall with a door. */
@Composable
private fun House(stage: Stage, onDone: () -> Unit) { val desk = remember { Desk(HOUSE) }; val sounds = LocalSounds.current; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; var asked by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { stage.asked() }
    val easy = desk.pieces.map { p -> Easy.of(p) }; val ready = desk.pieces.size > 1 && easy.all { it != null }; val lines = desk.pieces.flatMap { cuts(it) }; val truth = num(HOUSE_HOLDS)
    val q = remember { Q(Make.MIXED, 0.6, truth, mapOf(Bug.HOLE to "71", Bug.HALF to "74"), Task.Mixed(HOUSE, null, HOUSE_HOLDS, emptyList(), emptyList()), "", "", emptyList(), 3) }
    val say = if (said != null) (if (right(said!!, truth)) "Yes, '59'. Other cuts, the 'same' amount." else "Your pieces come to '59'. Cut it otherwise, and it is 59 again.") else if (asked) "How much does the whole wall 'cover'?" else if (desk.pieces.size == 1) "A house wall with a door. 'Cut' it into pieces you can work out." else if (!ready && lines.isEmpty()) "No easy cut is left here. 'Join it again', and cut another way." else if (!ready) "Swipe again: some pieces are still 'hard'." else "You can work out every 'piece' now."
    Place(say, MAT, light = true, high = 130, pad = { if (said != null) { Reach { easy.forEach { e -> Sum(e!!.sum, size = 15) } }; Go("Go on", onClick = onDone) } else if (asked) Keys(typed, { typed = it }, "m²") { t -> said = t; stage.answered(q.heard(t), t, right(t, truth), stage = 3, turned = 0.0, look = lookAt(HOUSE)); if (right(t, truth)) sounds.good() }
        else Reach { Pick("Join it again", enabled = desk.pieces.size > 1) { desk.reset() }; Go("Work it out", ready) { asked = true } } }) {
        MatScene(stage.still, desk, "$asked${desk.pieces.size}", cuts = if (asked) emptyList() else lines.map { (a, b) -> Triple(a, b, "Cut from ${nice(a.x)}, ${nice(a.y)} to ${nice(b.x)}, ${nice(b.y)}") }, letters = false, box = false, tapped = emptyList(), named = true, onCut = { a, b -> if (desk.cut(a, b)) sounds.pop() }, onTap = {}) } }

/** A place inside [ps] for a label: the middle when that lies inside, else the inner spot farthest from every edge. */
internal fun heart(ps: List<P>): P { val c = centroid(ps); if (holds(ps, c)) return c; val x0 = ps.minOf { it.x }; val x1 = ps.maxOf { it.x }; val y0 = ps.minOf { it.y }; val y1 = ps.maxOf { it.y }
    return (1..15).flatMap { i -> (1..15).map { j -> P(x0 + (x1 - x0) * i / 16, y0 + (y1 - y0) * j / 16) } }.filter { holds(ps, it) }.maxByOrNull { p -> ps.indices.minOf { org.navgurukul.geometry.core.geo.gapToPiece(p, ps[it], ps[(it + 1) % ps.size]) } } ?: c }
private val bit = Path(); private val star = Path()
@Composable
private fun BoxWithConstraintsScope.MatScene(still: Boolean, k: Desk, step: Any?, cuts: List<Triple<P, P, String>>, letters: Boolean, box: Boolean, tapped: List<Int>, named: Boolean, onCut: (P, P) -> Unit, onTap: (P) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val house = k.whole.size > 4
    val pin = P((B + OFF + C) / 2, H6 / 2); val twin = k.whole.map { spin(it, pin, 180.0) }; val v0 = remember(w, h) { V.fit(k.whole, Rect(44 * d, 40 * d, w - 44 * d, h - 40 * d), most = 40 * d) }; val v1 = remember(w, h) { V.fit(k.whole + twin, Rect(18 * d, 40 * d, w - 18 * d, h - 40 * d)) }
    val awake = rememberAwake(); val t by rememberFrames(true, awake) { dt -> if (k.twin > 0f) k.twin = if (still) 1f else min(1f, k.twin + dt / 1.2f); if (k.pieces.size > 1) k.apart = if (still) 1f else min(1f, k.apart + dt / 0.35f) }
    val go = ease(min(1f, k.twin * 2)); val v = V(mix(v0.o, v1.o, go), mix(v0.u, v1.u, go)); val live = if (k.pieces.size > 1 && house || cuts.isNotEmpty()) cuts else emptyList()
    val grid = remember(w, h) { Path().apply { var x = 0f; while (x < w) { moveTo(x, 0f); lineTo(x, h); x += 24 * d }; var y = 0f; while (y < h) { moveTo(0f, y); lineTo(w, y); y += 24 * d } } }
    val hearts = remember(k.pieces.toList()) { k.pieces.map(::heart) }
    // Pieces move a little away from each other, so that a cut can be seen.
    fun shift(i: Int): P { if (k.pieces.size < 2) return P(0.0, 0.0); val c = centroid(k.pieces[i]) - centroid(k.whole); return c * (0.045 * ease(k.apart)) }
    Canvas(Modifier.fillMaxSize().testTag("mat").wakes(awake).semantics { contentDescription = if (house) "The end wall of a house with a door, in ${k.pieces.size} pieces" else "A sheet of paper with parallel sides 4 and 10, 6 apart, in ${k.pieces.size} pieces" }.fingerFor(step, onDown = { p -> k.from = v.back(p); k.to = null; true }, onMove = { p, _ -> k.to = v.back(p) },
        onUp = { p, tap -> val a = k.from; val b = v.back(p); k.from = null; k.to = null; if (tap || a == null) onTap(b) else if (live.isNotEmpty()) { val c = nearest(a, b, live) { it.first to it.second }; if (c != null) { buzz(); onCut(c.first, c.second) } else sounds.thud() } })) {
        drawPath(grid, Color.White.copy(alpha = 0.07f), style = Stroke(1f * d)); drawRect(Color(0xFFE8C65A).copy(alpha = 0.4f), Offset(6 * d, 6 * d), Size(w - 12 * d, h - 12 * d), style = Stroke(1.6f * d))
        if (k.twin > 0f) { val turn = 180.0 * ease(part(k.twin, 0.3f, 1f)); bit.lay(v, k.whole.map { spin(it, pin, turn) }); val lit = k.glow == 10; sheet(bit, d, if (lit) Color(0xFFFFE36E) else Color(0xFFBFE6D2).copy(alpha = 0.95f), Color(0xFF3B6E60), sin(PI.toFloat() * part(k.twin, 0.3f, 1f))) }
        for (i in k.pieces.indices) { val s = shift(i); bit.lay(v, k.pieces[i].map { it + s }); val lit = k.glow == i || k.glow >= 10; sheet(bit, d, if (lit) Color(0xFFFFE36E) else creams[i % creams.size], if (lit) Hue.cover else Color(0xFF6E5A3A), if (lit) 0.35f else 0f, if (lit) 3.4f else 2f)
            if (k.pieces.size > 1 && (house || k.glow == i)) { val e = Easy.of(k.pieces[i]); val c = v.at(hearts[i.coerceAtMost(hearts.size - 1)] + s); if (e == null) label(set, "?", c, d, Hue.deep) else label(set, e.sum, c, d, Hue.cover, size = if (house) 13f else 16f) } }
        // The level edges of the pieces, each with its length.
        if (!house && k.pieces.size > 1) for (i in k.pieces.indices) { val ps = k.pieces[i]; for (j in ps.indices) { val a = ps[j]; val b = ps[(j + 1) % ps.size]; if (abs(a.y - b.y) > 1e-6) continue; val far = a far b; val m = v.at(mid(a, b) + shift(i)); label(set, if (!letters) nice(far) else if (same(far, C)) "a" else if (same(far, B)) "b" else "b − a", m + Offset(0f, (if (a.y < 0.1) 17 else -17) * d), d, Hue.along) } }
        if (k.twin >= 1f) { val a = v.at(0.0, 0.0); val b = v.at(B + C, 0.0); span(a, b, 14 * d, d, Hue.alongLight); label(set, if (letters) "a + b" else "${nice(B)} + ${nice(C)}", mix(a, b, 0.5f) + Offset(0f, 28 * d), d, Hue.along); drawCircle(Hue.deep, 5 * d, v.at(pin)); drawCircle(Color.White, 2 * d, v.at(pin)) }
        if (box) { for ((j, ps) in listOf(listOf(P(0.0, 0.0), P(2.0, 6.0), P(0.0, 6.0)), listOf(P(10.0, 0.0), P(10.0, 6.0), P(6.0, 6.0))).withIndex()) { star.lay(v, ps); if (j in tapped) { drawPath(star, Color(0xFFFFE36E).copy(alpha = 0.35f)); strokes(star, d, Color(0xFFFFE36E)); label(set, if (j == 0) "empty 6" else "empty 12", v.at(ps.reduce(P::plus) / 3.0), d, Hue.cover, size = 14f) } }; bit.lay(v, box(B, H6)); drawPath(bit, Color.White, style = Stroke(2.4f * d, pathEffect = dashes.long)) }
        if (house) { val white = Color.White; fun mark(a: P, b: P, off: Float, s: String, c: Color) { val p = v.at(a); val q = v.at(b); span(p, q, off, d, white.copy(alpha = 0.8f)); val n = (q - p) / (q - p).getDistance(); label(set, s, mix(p, q, 0.5f) + Offset(-n.y, n.x) * (off + (if (off > 0) 13 else -13) * d), d, c, size = 14f) }
            mark(P(0.0, 0.0), P(5.0, 0.0), 11 * d, "5", Hue.along); mark(P(5.0, 0.0), P(7.0, 0.0), 11 * d, "2", Hue.along); mark(P(7.0, 0.0), P(10.0, 0.0), 11 * d, "3", Hue.along); mark(P(0.0, 5.0), P(0.0, 0.0), 11 * d, "5", Hue.up); mark(P(10.0, 0.0), P(10.0, 5.0), 11 * d, "5", Hue.up); mark(P(10.0, 5.0), P(10.0, 8.0), 11 * d, "3", Hue.up); label(set, "door 3", v.at(6.0, 1.4), d, Hue.up, size = 13f); drawLine(white.copy(alpha = 0.6f), v.at(4.0, 8.0), v.at(10.4, 8.0), 1.6f * d, pathEffect = dashes.fine) }
        else if (named && k.twin <= 0f) { val g = v.at(0.0, 0.0); val b = v.at(B, 0.0); label(set, if (letters) "b" else "10", mix(g, b, 0.5f) + Offset(0f, 17 * d), d, Hue.along); label(set, if (letters) "a" else "4", v.at(OFF + C / 2, H6) + Offset(0f, -17 * d), d, Hue.along); squareOn(v, P(OFF + 2.6, H6), P(OFF + 2.6, 0.0), P(1.0, 0.0), d, dashes); label(set, if (letters) "h" else "6", v.at(OFF + 2.6, H6 / 2), d, Hue.up) }
        if (live.isNotEmpty()) { for ((a, b, _) in live) if (!house) drawLine(Color(0xFF6E5A3A).copy(alpha = 0.28f), v.at(a), v.at(b), 1.6f * d, pathEffect = dashes.fine); if (!house) for (c in listOf(P(OFF, H6), P(OFF + C, H6))) drawCircle(Hue.deep.copy(alpha = 0.5f), (7 + 2 * sin(t * 3)) * d, v.at(c), style = Stroke(2 * d)) }
        val a = k.from; val b = k.to; if (a != null && b != null && live.isNotEmpty()) { val p = v.at(a); val q = v.at(b); drawLine(Color.White.copy(alpha = 0.9f), p, q, 3 * d, StrokeCap.Round); nearest(a, b, live) { it.first to it.second }?.let { c -> drawLine(Hue.up, v.at(c.first), v.at(c.second), 3 * d, pathEffect = dashes.long) }; for (s in listOf(-1, 1)) drawCircle(Color(0xFFE23D5B), 6 * d, q + Offset(cos(0.8f * s) * 14 * d, sin(0.8f * s) * 14 * d + 4 * d), style = Stroke(3 * d)) } }
    for ((a, b, says) in live) QuietSpot(says, v.at(mid(a, b))) { onCut(a, b) }
    if (box) for ((j, p) in listOf(P(0.6, 4.6), P(8.9, 4.4)).withIndex()) QuietSpot(if (j == 0) "The part on the left" else "The part on the right", v.at(p)) { onTap(p) }
    if (box) QuietSpot("The sheet", v.at(4.0, 2.0)) { onTap(P(4.0, 2.0)) }
}
