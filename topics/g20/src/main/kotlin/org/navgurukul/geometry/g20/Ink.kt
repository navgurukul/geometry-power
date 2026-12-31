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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz

// All the ink you have. One pen, always the same length of line: the learner draws a closed loop with it, big inside or small inside.

internal val PAGE = Brush.verticalGradient(listOf(Color(0xFFFFFDF6), Color(0xFFFAF3E0)))
private val INK = Color(0xFF1D3B8B); private val RULE = Color(0xFFBFD3E6)

/** Loops made of small steps, in squares of the page. */
internal object Ink {
    /** How long the line is, in squares. */ const val ALL = 40.0
    const val DP = 15f
    /** A loop with less than this much of the ink in it was not meant to be all of it. */ const val LITTLE = 0.6
    fun long(ps: List<P>, closed: Boolean = true) = ps.zipWithNext { a, b -> a far b }.sum() + if (closed && ps.size > 1) ps.last() far ps.first() else 0.0
    fun holds(ps: List<P>): Double { var s = 0.0; for (i in ps.indices) { val a = ps[i]; val b = ps[(i + 1) % ps.size]; s += a.x * b.y - b.x * a.y }; return abs(s) / 2 }
    private fun side(a: P, b: P, c: P) = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
    fun meet(a: P, b: P, c: P, d: P) = side(a, b, c) * side(a, b, d) < 0 && side(c, d, a) * side(c, d, b) < 0
    /** True when the line runs over itself anywhere. */
    fun crosses(ps: List<P>): Boolean { val n = ps.size; for (i in 0 until n) for (j in i + 2 until n) { if (i == 0 && j == n - 1) continue; if (meet(ps[i], ps[(i + 1) % n], ps[j], ps[(j + 1) % n])) return true }; return false }
    /** The same shape with exactly all the ink in its line, about its middle. */
    fun full(ps: List<P>): List<P> { val k = ALL / long(ps); val c = P(ps.sumOf { it.x } / ps.size, ps.sumOf { it.y } / ps.size); return ps.map { c + (it - c) * k } }
    fun box(l: Double, w: Double): List<P> = V.box(l, w).let { c -> c.indices.flatMap { i -> val a = c[i]; val b = c[(i + 1) % 4]; (0 until 10).map { a + (b - a) * (it / 10.0) } } }.map { it - P(l / 2, w / 2) }
    fun round(n: Int = 60): List<P> = full((0 until n).map { P(cos(2 * PI * it / n), sin(2 * PI * it / n)) })
    val shapes = listOf("Long and thin" to box(18.0, 2.0), "Square" to box(10.0, 10.0), "Round" to round())
    /** How deep the line folds inwards at its deepest place, and where: the two ends of the bay and the points between them. */
    fun bay(ps: List<P>): Bay? { val hull = hull(ps); if (hull.size < 3) return null; val at = hull.map { h -> ps.indexOf(h) }.sorted(); return at.indices.map { i -> val a = at[i]; val b = at[(i + 1) % at.size]; val between = generateSequence((a + 1) % ps.size) { (it + 1) % ps.size }.takeWhile { it != b }.toList(); Bay(a, b, between, between.maxOfOrNull { abs(side(ps[a], ps[b], ps[it])) / (ps[a] far ps[b]).coerceAtLeast(1e-9) } ?: 0.0) }.maxByOrNull { it.deep }?.takeIf { it.deep > 0.6 } }
    class Bay(val a: Int, val b: Int, val between: List<Int>, val deep: Double)
    private fun hull(ps: List<P>): List<P> { val s = ps.distinct().sortedWith(compareBy({ it.x }, { it.y })); fun half(q: List<P>): List<P> { val h = ArrayList<P>(); for (p in q) { while (h.size > 1 && side(h[h.size - 2], h[h.size - 1], p) <= 1e-12) h.removeAt(h.size - 1); h += p }; return h.dropLast(1) }; return half(s) + half(s.reversed()) }
    /** The bay turned over its own chord, part way [k]: a mirror picture, so the line keeps its length. */
    fun flip(ps: List<P>, b: Bay, k: Double): List<P> { val a = ps[b.a]; val e = (ps[b.b] - a).unit; val n = P(-e.y, e.x); return ps.mapIndexed { i, p -> if (i !in b.between) p else { val q = p - a; a + e * (q dot e) + n * ((q dot n) * (1 - 2 * k)) } } }
}

/** A squared page. The pen follows the finger until the ink is gone or the loop is shut. */
@Composable
private fun BoxWithConstraintsScope.Page(loops: List<List<P>>, count: Boolean, drawing: Boolean, step: Any?, says: String, marks: Boolean = false, onTry: (String) -> Unit, onLoop: (List<P>) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = Ink.DP * d; val o = Offset((w / 2 / u).roundToInt() * u, ((h - 26 * d) / 2 / u).roundToInt() * u); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); var line by remember(step) { mutableStateOf(emptyList<P>()) }; val used = Ink.long(line, false)
    fun back(p: Offset) = P(((p.x - o.x) / u).toDouble(), ((o.y - p.y) / u).toDouble())
    fun at(p: P) = Offset((o.x + p.x * u).toFloat(), (o.y - p.y * u).toFloat())
    val grid = remember(w, h) { Path().apply { var x = o.x % u; while (x < w) { moveTo(x, 0f); lineTo(x, h); x += u }; var y = o.y % u; while (y < h) { moveTo(0f, y); lineTo(w, y); y += u } } }
    // Where a loop could begin. It is no shape at all, so that it says nothing about what holds most or least.
    val ghost = remember(w, h) { (0 until 48).map { i -> val t = 2 * PI * i / 48; val r = (50 + 11 * sin(2 * t + 0.6) + 8 * sin(3 * t)) * d; Offset(w * 0.5f + (r * cos(t)).toFloat(), h * 0.44f + (r * sin(t)).toFloat()) } }; val faint = remember(ghost) { pathOf(ghost) }
    fun shut(ps: List<P>) { line = emptyList(); val used = Ink.long(ps); if (used < Ink.ALL * Ink.LITTLE || ps.size < 8) onTry("Much ink is left. Draw a 'bigger' loop, back to where you began.") else if ((ps.last() far ps.first()) > maxOf(3.0, used * 0.12)) onTry("The loop is still open. Bring the line 'home', to where it began.") else if (Ink.crosses(ps) || Ink.holds(ps) < 1) onTry("The line went over 'itself'. Draw one loop that never crosses.") else if (used > Ink.ALL * 1.12) onTry("The ink ran out before you were 'home'. Turn back a little sooner.") else { buzz(); sounds.good(); onLoop(Ink.full(ps)) } }
    val paths = remember(loops, w, h) { loops.map { l -> val c = P((l.minOf { it.x } + l.maxOf { it.x }) / 2, (l.minOf { it.y } + l.maxOf { it.y }) / 2); l.map { at(it - c) } } }
    Canvas(Modifier.fillMaxSize().testTag("page").semantics { contentDescription = says }.fingerFor(step, onDown = { p -> if (drawing) { line = listOf(back(p)); onTry("") }; true }, onMove = { p, _ -> if (drawing && line.isNotEmpty()) { val q = back(p); if ((q far line.last()) > 0.45) { val ps = line + q; val used = Ink.long(ps, false); line = ps; if (used > Ink.ALL * Ink.LITTLE && (q far ps.first()) < 1.4) shut(ps) else if (used >= Ink.ALL) shut(ps) } } }, onUp = { _, tapped -> if (line.isNotEmpty()) { val ps = line; if (tapped || ps.size < 4) line = emptyList() else if (drawing) shut(ps) } })) {
        val k = d; drawPath(grid, RULE.copy(alpha = 0.75f), style = Stroke(1f * k)); val tints = listOf(Color(0xFFBFE08A), Color(0xFFFFD79A))
        paths.forEachIndexed { i, ps -> val p = pathOf(ps); drawPath(p, tints[i % 2].copy(alpha = if (paths.size > 1) 0.5f else 0.55f)); if (count && paths.size == 1) clipPath(p) { drawPath(grid, Hue.weedLine.copy(alpha = 0.6f), style = Stroke(1.3f * k)) }; drawPath(p, if (i == 0) INK else Color(0xFF8E3B1F), style = Stroke(3.6f * k, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (i == 0) null else dash(k, 7f, 6f)))
            if (count) label(set, "${Ink.holds(loops[i]).roundToInt()} squares", if (paths.size == 1) Offset(ps.map { it.x }.average().toFloat(), ps.map { it.y }.average().toFloat()) else Offset(w * (0.25f + 0.5f * i), 16 * k), k, if (i == 0) INK else Color(0xFF8E3B1F), size = 16f) }
        if (drawing && line.isNotEmpty()) { drawPath(pathOf(line.map { at(it) }, false), INK, style = Stroke(3.6f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawCircle(INK.copy(alpha = 0.18f), 1.4f * u, at(line.first())); drawCircle(INK, 4 * k, at(line.first())); pen(at(line.last()), k) } else if (drawing && loops.isEmpty()) { drawPath(faint, INK.copy(alpha = 0.16f), style = Stroke(3 * k, pathEffect = dash(k))); pen(ghost[4], k) }
        // The ink that is left, as long as it really is on the page.
        val left = if (loops.isNotEmpty()) 0.0 else (Ink.ALL - used).coerceAtLeast(0.0); val wide = w - 40 * k; val y = h - 14 * k; drawRoundRect(Color(0xFFE6E0D0), Offset(20 * k, y - 6 * k), Size(wide, 12 * k), CornerRadius(6 * k)); if (left > 0.3) drawRoundRect(INK, Offset(20 * k, y - 6 * k), Size((wide * left / Ink.ALL).toFloat(), 12 * k), CornerRadius(6 * k)) } }
private fun DrawScope.pen(c: Offset, u: Float) { val e = Offset(0.62f, -0.785f); drawLine(Color.Black.copy(alpha = 0.15f), c + e * (10 * u) + Offset(4 * u, 6 * u), c + e * (70 * u) + Offset(8 * u, 10 * u), 10 * u, StrokeCap.Round); drawLine(Color(0xFF14264F), c + e * (15 * u), c + e * (70 * u), 11 * u, StrokeCap.Round); drawLine(Color(0xFFE9B949), c + e * (22 * u), c + e * (26 * u), 11.5f * u); drawLine(Color(0xFF6B7788), c + e * (3 * u), c + e * (14 * u), 5 * u, StrokeCap.Round); drawLine(INK, c, c + e * (4 * u), 2.4f * u, StrokeCap.Round) }

@Composable
internal fun InkWay(stage: Stage) { val deep = stage.depth; var at by remember { mutableIntStateOf(0) }; var most by remember { mutableStateOf<List<P>>(emptyList()) }; var least by remember { mutableStateOf<List<P>>(emptyList()) }; val q = remember { Make.more(stage.rng, HoldsMore.Kind.SAME, much = deep >= 2 && stage.rng.nextBoolean(), drawn = true) }
    val keep = { stage.done(Keep.ink(Ink.holds(most).roundToInt(), Ink.holds(least).roundToInt())) }
    // Each depth begins somewhere else: with the most, with the least, or with four posts that settle it exactly.
    val plan = remember { when { deep <= 1 -> listOf("most", "least", "both"); deep == 2 -> listOf("least", "most", "both", "posts"); else -> listOf("posts", "most", "least", "both", "dent") } }; val first = plan.first { it == "most" || it == "least" }; val next = { at++ }
    when (plan.getOrNull(at)) { "most" -> DrawOne(stage, true, first == "most") { most = it; next() }; "least" -> DrawOne(stage, false, first == "least") { least = it; next() }; "both" -> Both(stage, listOf(most, least)) { next() }; "posts" -> Posts(stage) { next() }; "dent" -> Dent(stage) { next() }; else -> AskView(stage, q) { keep() } } }

/** Draw, guess how much is inside, then see. */
@Composable
private fun DrawOne(stage: Stage, most: Boolean, first: Boolean, onDone: (List<P>) -> Unit) { var loop by remember { mutableStateOf<List<P>?>(null) }; var note by remember { mutableStateOf("") }; var bet by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Double?>(null) }; var near by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; val area = loop?.let { Ink.holds(it) } ?: 0.0
    val say = when { loop == null && note.isNotEmpty() -> note; loop == null -> (if (most) "most" else "least").let { if (first) "Use all the ink for one closed loop. Make it hold the '$it'." else "The same ink again. Now make a loop that holds the '$it'." }; said == null -> "All the ink is used. How many squares are 'inside', by eye?"
        else -> (if (near) "Good eye: " else "It holds ") + "'${area.roundToInt()} squares'. " + if (most) (if (area >= 118) "Hardly anything beats a round loop." else if (area >= 95) "A rounder loop could hold still more." else "Could a fatter loop hold more?") else if (area <= 40) "That is hardly any inside at all." else "Could a thinner loop hold less?" }
    Ground(say, PAGE, pad = { when { loop == null -> Reach { for ((t, s) in Ink.shapes) Pick(t) { loop = s; note = "" } }; said == null -> Keys(bet, { bet = it }) { val n = it.toDouble(); said = n; near = stage.estimated(Sense.AREA, n, area) }
        else -> Reach { if (tries < 4) Pick("Draw again") { loop = null; said = null; bet = ""; tries++ }; Go("Go on") { onDone(loop!!) } } } }) {
        Page(listOfNotNull(loop), said != null, loop == null, loop == null, if (loop == null) "Squared paper, and a pen with ink for ${Ink.ALL.toInt()} squares of line." else "Your loop." + if (said != null) " It holds ${area.roundToInt()} squares." else "", onTry = { note = it }) { loop = it } } }

@Composable
private fun Both(stage: Stage, loops: List<List<P>>, onDone: () -> Unit) { val (a, b) = loops.map { Ink.holds(it).roundToInt() }; Ground(if (a == b) "One 'line', drawn twice, holding '$a squares' both times." else "The same length of 'line'. One holds '${maxOf(a, b)} squares', the other '${minOf(a, b)}'.", PAGE, pad = { Go("Go on", onClick = onDone) }) { Page(loops, true, false, Unit, "Two loops of the same ink, one over the other: $a squares and $b squares.", onTry = {}) {} } }

/** Four posts on a band of 40: pull one and the others give way. */
@Composable
private fun Posts(stage: Stage, onDone: () -> Unit) { val half = 20; var l by remember { mutableIntStateOf(16) }; var seen by remember { mutableStateOf(setOf(16)) }; val best = 10 in seen; val w = half - l; val sounds = LocalSounds.current; val buzz = rememberBuzz(); fun set(n: Int) { val m = n.coerceIn(2, 18); if (m != l) { l = m; seen = seen + m; sounds.note(200.0 + 3 * m * (half - m), 90, 0.18f); buzz() } }
    val say = if (best && l == 10) "10 by 10 holds '100': the most four posts can do. A 'square'." else if (best) "$l by $w holds '${l * w}'. The square held more." else if (seen.size == 1) "Pull a post. When does a band 40 squares long hold the 'most'?" else "$l by $w holds '${l * w}'. Can it hold more?"
    Ground(say, PAGE, high = 125, pad = { Sum("$l × $w = '${l * w}'     band: '40'"); Reach { Pick("Narrower", enabled = l > 2) { set(l - 1) }; Pick("Wider", enabled = l < 18) { set(l + 1) }; if (best) Go("Go on", onClick = onDone) } }) { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val u = minOf((pw - 40 * d) / 18, (ph - 24 * d) / 18, 17 * d); val o = Offset(pw / 2, ph / 2); val held = remember { booleanArrayOf(false) }; val grid = remember(pw, ph) { Path().apply { var x = o.x % u; while (x < pw) { moveTo(x, 0f); lineTo(x, ph); x += u }; var y = o.y % u; while (y < ph) { moveTo(0f, y); lineTo(pw, y); y += u } } }
        val a = Rect(o.x - (l / 2) * u, o.y - (w / 2) * u, o.x + (l - l / 2) * u, o.y + (w - w / 2) * u)
        Canvas(Modifier.fillMaxSize().testTag("posts").semantics { contentDescription = "A band round four posts, $l by $w squares." }.fingerFor(Unit, onDown = { p -> held[0] = listOf(a.topLeft, a.topRight, a.bottomLeft, a.bottomRight).any { (it - p).getDistance() < 48 * d }; true }, onMove = { p, _ -> if (held[0]) set((2 * abs(p.x - o.x) / u).roundToInt()) }, onUp = { _, _ -> held[0] = false })) { val k = d; drawPath(grid, RULE.copy(alpha = 0.75f), style = Stroke(1f * k)); val path = Path().apply { addRect(a) }; drawPath(path, Color(0xFFBFE08A).copy(alpha = 0.7f)); clipPath(path) { drawPath(grid, Hue.weedLine.copy(alpha = 0.6f), style = Stroke(1.3f * k)) }; drawPath(path, Color(0xFFD2452E), style = Stroke(5 * k, join = StrokeJoin.Round)); for (c in listOf(a.topLeft, a.topRight, a.bottomLeft, a.bottomRight)) { drawCircle(Color.Black.copy(alpha = 0.16f), 12 * k, c + Offset(1.5f * k, 4 * k)); drawCircle(Color(0xFF8A5A2B), 12 * k, c); drawCircle(Color(0xFFD9A566), 8 * k, c); drawCircle(Color(0xFF8A5A2B), 3 * k, c, style = Stroke(1.2f * k)) } } } }

/** A dent turned outwards: the line is as long as before, and the inside has grown. */
@Composable
private fun Dent(stage: Stage, onDone: () -> Unit) { val loop = remember { Ink.full(listOf(P(-6, -5), P(-2, -6), P(3, -6), P(7, -4), P(7, 0), P(6, 4), P(3, 5), P(1.5, 2), P(0, -1), P(-1.5, 2), P(-3, 5), P(-6, 4), P(-7, 0))) }; val bay = remember { Ink.bay(loop)!! }; var bet by remember { mutableStateOf("") }; var go by remember { mutableStateOf(false) }; val run by rememberRun(go.takeIf { it }, stage.still, 1300); val before = Ink.holds(loop); val after = Ink.holds(Ink.flip(loop, bay, 1.0)); val sounds = LocalSounds.current
    val say = when { bet.isEmpty() -> "If the 'dent' is turned outwards, how long will the 'line' be?"; !go -> "Tap the dent, and turn it 'out'."; else -> (if (bet == "The same") "Yes, the" else "The") + " same 'line', and the inside grew from ${before.roundToInt()} to '${after.roundToInt()} squares'." }; LaunchedEffect(Unit) { stage.asked() }
    Ground(say, PAGE, under = if (go) "So a loop with a dent never holds the most." else "", pad = { if (bet.isEmpty()) Reach { for (t in listOf("Longer", "The same", "Shorter")) Pick(t) { bet = t; stage.answered(Proof.dent, if (t == "The same") "same" else t.lowercase(), guess = 1 / 3.0, stage = 3) } } else if (!go) Pick("Turn it out") { go = true; sounds.pop() } else Go("Go on", onClick = onDone) }) { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val end = remember { Ink.flip(loop, bay, 1.0) }; val v = remember(pw, ph) { V.fit(loop + end, Rect(24 * d, 16 * d, pw - 24 * d, ph - 16 * d), most = 20 * d) }; val set = rememberGeo(); val mid = v.at((loop[bay.a] + loop[bay.b]) * 0.5)
        Canvas(Modifier.fillMaxSize().testTag("dent").semantics { contentDescription = if (go) "The dent is turned out. The loop holds ${after.roundToInt()} squares." else "A loop with a deep dent at the top." }.fingerFor(bet, onDown = { true }, onUp = { p, _ -> if (bet.isNotEmpty() && !go && (p - mid).getDistance() < 90 * d) { go = true; sounds.pop() } })) { val k = d; val x0 = v.at(0.0, 0.0).x % v.u; var x = x0; while (x < pw) { drawLine(RULE, Offset(x, 0f), Offset(x, ph), k); x += v.u }; var y = v.at(0.0, 0.0).y % v.u; while (y < ph) { drawLine(RULE, Offset(0f, y), Offset(pw, y), k); y += v.u }
            val now = pathOf(Ink.flip(loop, bay, ease(run).toDouble()).map { v.at(it) }); drawPath(now, Color(0xFFBFE08A).copy(alpha = 0.75f)); if (go) drawPath(pathOf((listOf(bay.a) + bay.between + bay.b).map { v.at(loop[it]) }, false), INK.copy(alpha = 0.35f), style = Stroke(2.4f * k, pathEffect = dash(k))); drawPath(now, INK, style = Stroke(4 * k, join = StrokeJoin.Round)); drawPath(pathOf((listOf(bay.a) + bay.between + bay.b).map { v.at(Ink.flip(loop, bay, ease(run).toDouble())[it]) }, false), Hue.fresh, style = Stroke(5 * k, cap = StrokeCap.Round, join = StrokeJoin.Round)); label(set, "${(if (go && run >= 1f) after else before).roundToInt()} squares", v.at(0.0, -3.4), k, INK, size = 16f) }
        if (bet.isNotEmpty() && !go) QuietSpot("The dent", mid) { go = true; sounds.pop() } } }
