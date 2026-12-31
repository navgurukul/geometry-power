package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.reads
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Board
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.rememberSketch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Not that one again. The learner draws the fair's pennants with a finger. Each new one must be unlike the last, until "two sides the same" no longer means "a roof". Every drawing is hung on the line.

/** A finished drawing: matching sides meet at its first point. */
internal class Pennant(val ps: List<P>) { val roof = roof(ps, 0) }

@Composable
internal fun DrawWay(stage: Stage) { val deep = stage.depth >= 3; val orders = remember { if (deep) listOf(Order.SQUARE, Order.WIDE) else Order.entries.take((stage.depth + 1).coerceIn(2, 3)) }; var made by remember { mutableStateOf(emptyList<Pennant>()) }; var seen by remember { mutableStateOf(false) }
    if (deep && made.isEmpty()) { PlaceBeat(stage) { made = it }; return }
    val k = made.size - if (deep) 2 else 0; if (k < orders.size) key(k) { DrawOne(stage, orders[k], made) { made = made + it } } else if (!seen) Gallery(stage, made) { seen = true }
    else { val q = remember { MatchPair(listOf(40, 48, 100, 34).random(stage.rng), stage.depth >= 2 && stage.rng.nextBoolean(), 0.8, "PQR") }; AskView(stage, q) { stage.done(Keep.drawn) } } }

/** One side is there already, leaning. Where can the third corner go? Twice, and the second time in another kind of place. Then all the places show. */
@Composable
private fun PlaceBeat(stage: Stage, hang: (List<Pennant>) -> Unit) { val lean = remember { listOf(28, -33, 62, -68, 118).random(stage.rng) }; var at by remember { mutableStateOf<P?>(null) }; var found by remember { mutableStateOf(emptyList<Pair<Int, P>>()) }; var set by remember { mutableStateOf(false) }; var all by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var sizes by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val names = rememberNames(); val show by rememberRun(all, stage.still || !all, 1200)
    /** The drawn side was odd the first time, so now it must be one of the pair; or the other way round. */
    val pair = found.isNotEmpty() && found[0].first == 0; var ends by remember { mutableStateOf(P.O to P.O) }
    fun hand() { val r = at ?: return; val (p, q) = ends; val l = p far q; val sides = listOf(p far r, q far r, l); if (gap(r, p, q) < 0.12 * l) { note = "That is almost one line. Move the corner away from the side."; sounds.thud(); return }
        val two = listOf(sides[0] to sides[1], sides[0] to l, sides[1] to l).map { (x, y) -> min(x, y) to maxOf(x, y) }; val off = two.map { it.second - it.first }; val best = off.indices.minBy { off[it] }; stage.estimated(Sense.LENGTH, two[best].first, two[best].second)
        val close = off.indices.filter { off[it] <= min(stage.slack(Sense.LENGTH, two[it].second), two[it].second * 0.16) }; val kind = close.filter { found.isEmpty() || (it != 0) == pair }.minByOrNull { off[it] }
        if (kind != null) { at = places(r, p, q)[kind]; found = found + (kind to at!!); set = true; note = ""; misses = 0; sounds.good() } else { sizes = true; sounds.thud(); misses++; note = if (misses >= 3) (if (found.isEmpty()) "Try a place on the dotted line, or on a circle." else if (pair) "Try a place on one of the 'circles'." else "Try a place on the dotted 'line'.") else if (close.isNotEmpty()) "Two sides match, yes. But the drawn side is ${if (pair) "the 'odd' one" else "'one' of them"} again." else "Now no two sides match: ${sides.joinToString(", ") { "${it.roundToInt()}" }}. Move the corner." } }
    fun pennant(kind: Int, r: P): Pennant { val (p, q) = ends; return Pennant(when (kind) { 0 -> listOf(r, p, q); 1 -> listOf(p, q, r); else -> listOf(q, r, p) }) }
    val say = when { all -> "Every place that works lies on this line or these two circles."; set -> if (found.last().first == 0) "Two sides match, and the drawn side is the 'odd' one." else "Two sides match, and the drawn side is 'one' of them."; note.isNotEmpty() -> note; found.isEmpty() -> "One side is drawn. Put the third corner so that 'two sides' match."; pair -> "Now the drawn side must be 'one' of the two that match."; else -> "Now the drawn side must be the 'odd' one." }
    Fair(say, ground = { Morning() }, pad = { if (all) Go("Go on") { hang(found.map { (k, r) -> pennant(k, r) }) } else if (set) (if (found.size == 1) Go("Another way") { set = false; at = null; sizes = false } else Go("Show every place") { all = true; sounds.pop() }) else if (at == null) Cue("Tap where the corner goes") else Go("This one") { hand() } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth / d.toDouble(); val h = constraints.maxHeight / d.toDouble(); val l = 0.32 * min(w, h); val (p, q) = remember(w, h) { val c = P(w / 2, h / 2); val v = P.polar(l / 2, lean.toDouble()); (c - v) to (c + v) }; androidx.compose.runtime.SideEffect { ends = p to q }
        fun put(o: Offset) { at = P((o.x / d).toDouble().coerceIn(16.0, w - 16), h - (o.y / d).toDouble().coerceIn(16.0, h - 16)); note = "" }
        Canvas(Modifier.fillMaxSize().testTag("place").semantics { contentDescription = "One side is drawn, ${l.roundToInt()} long. It leans ${"$lean".replace('-', '−')} degrees." + (at?.let { r -> " Your corner is ${(p far r).roundToInt()} from one end and ${(q far r).roundToInt()} from the other." } ?: "") }.fingerFor(set to found.size, { !set && !all }, onMove = { o, _ -> put(o) }, onUp = { o, tapped -> if (tapped) put(o) })) { val u = density; val plot = plotAt(Offset(0f, size.height), u, size.width, size.height); val a = plot.at(p); val b = plot.at(q); val tags = ArrayList<Tag>()
            // For whoever keeps missing, the places asked for show faintly before the end.
            val help = !all && !set && misses >= 3; if (all || help) { val go = if (help) 1f else show; val line = all || found.isEmpty() || !pair; val rings = all || found.isEmpty() || pair; val m = plot.at((p + q) / 2.0); val n = (b - a).unit().let { Offset(it.y, -it.x) } * (size.height * go); val r = (l * u).toFloat(); if (line) drawLine(Hue.odd, m - n, m + n, 2.4f * u, pathEffect = dash(7 * u, 6 * u), alpha = if (help) 0.5f else 1f); if (rings) for (c in listOf(a, b)) { drawArc(Hue.same, 0f, 360 * go, false, c - Offset(r, r), Size(2 * r, 2 * r), if (help) 0.5f else 1f, Stroke(2.4f * u)) } }
            val shown = if (all) found.map { it.second } else listOfNotNull(at); for ((i, r) in shown.withIndex()) { val c = plot.at(r); val o = listOf(c, a, b); drawPath(pathOf(o), EDGES[if (all) i else found.size - if (set) 1 else 0].copy(alpha = if (set) 0.42f else 0.18f)); val dashed = if (set) null else dash(6 * u, 6 * u); drawLine(Hue.ink, a, c, 2.6f * u, StrokeCap.Round, dashed); drawLine(Hue.ink, b, c, 2.6f * u, StrokeCap.Round, dashed)
                if (set && !all) { val x = pennant(found.last().first, r).ps; marks(plot, x[0], x[1]); marks(plot, x[0], x[2]) }
                if (!all && (sizes || set)) { tags += onSide("${(p far r).roundToInt()}", p, r, away = q, key = "p"); tags += onSide("${(q far r).roundToInt()}", q, r, away = p, key = "q"); tags += onSide("${l.roundToInt()}", p, q, away = r, key = "l") } }
            drawLine(Hue.barDark, a, b, 9 * u, StrokeCap.Round); drawLine(Hue.bar, a, b, 6 * u, StrokeCap.Round); for (e in listOf(a, b)) { drawCircle(Color.White, 6.5f * u, e); drawCircle(Hue.barDark, 4.5f * u, e) }; plot.block(p, q, 6 * u)
            for (r in shown) { val c = plot.at(r); drawCircle(Color.White, 11 * u, c); drawCircle(Hue.same, 8 * u, c); plot.ink.dot(c, 12 * u) }; if (tags.isNotEmpty()) names(plot, names, tags, paper = Color(0xFFF3F3F2)) } } }

@Composable
private fun DrawOne(stage: Stage, order: Order, made: List<Pennant>, hang: (Pennant) -> Unit) { val sketch = rememberSketch(); var read by remember { mutableStateOf<List<P>?>(null) }; var note by remember { mutableStateOf("") }; var fig by remember { mutableStateOf<Figure?>(null) }; var good by remember { mutableStateOf<Pennant?>(null) }; val sounds = LocalSounds.current; val slack = remember { stage.slack(Sense.ANGLE, 90.0) }
    fun poly() = reads(sketch.strokes).filterIsInstance<Drawn.Poly>().firstOrNull { it.closed && it.ps.size == 3 }?.ps
    fun take(ps: List<P>, j: Judged3) { val t = trued(order, ps, j.apex); good = Pennant(listOf(t[j.apex], t[(j.apex + 1) % 3], t[(j.apex + 2) % 3])); note = ""; sounds.good() }
    /** By eye: the drawing counts when it is as close as this learner's eye can be, and is then made true. */
    fun hand() { val ps = read ?: return; val j = judge(order, ps, slack) { min(stage.slack(Sense.LENGTH, it), it * 0.16) }; val pair = Pairing(ps, j.apex); val near = stage.estimated(Sense.LENGTH, pair.short, pair.long); if (near && j.close && j.met) take(ps, j) else if (near && j.close) { note = order.not; sketch.clear(); read = null; sounds.thud() } else { note = "The closest two are ${pair.short.roundToInt()} and ${pair.long.roundToInt()} long. Pull until they 'match'."; fig = Figure.of("ABC", ps[0], ps[1], ps[2]); sounds.thud() } }
    val f = fig; val now = f?.let { x -> listOf(x["A"], x["B"], x["C"]) }; val j = now?.let { judge(order, it, 1.0) { l -> l * 0.004 } }; val done = good; val start = remember { mutableStateOf(Figure.of("ABC", P(70, 60), P(250, 90), P(130, 210))) }
    val say = if (done != null) (if (order == Order.ANY && done.roof) "Two sides the same, like a 'roof'. Most people draw this one first." else if (order == Order.SQUARE) "Two sides the same, and a 'square' corner between them." else if (order == Order.WIDE) "Two sides the same, and the corner between them is wide." else "Two sides the same, whichever way it stands.") else note.ifEmpty { if (f != null) (if (order == Order.ANY) "Pull the corners until 'two sides' are the same." else order.ask.replace("Draw one", "Make one")) else order.ask }
    Fair(say, if (done == null && f != null && j != null) (if (j.close && !j.met) order.not.substringAfter("But ").replaceFirstChar { it.uppercase() } else if (j.met) "Two sides match now." else "") else if (done == null && f == null && read == null && sketch.strokes.isNotEmpty()) "Close it up: three straight sides." else "", room = true, ground = { Morning() }, pad = {
        if (done != null) Go("Hang it on the line") { hang(done) } else if (f != null) Tickets { Ticket("Draw instead") { fig = null; note = ""; sketch.clear(); read = null }; Go("This one", j?.met == true) { take(now!!, j!!) } }
        else Tickets { Ticket("Pull corners instead") { fig = start.value; note = "" }; Go("This one", read != null) { hand() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val view = remember(w, h) { Span(P.O, P((w / d).toDouble(), (h / d).toDouble())) }; val names = rememberNames(); androidx.compose.runtime.SideEffect { val x = w / d / 2.0; val y = h / d / 2.0; start.value = Figure.of("ABC", P(x - 95, y - 85), P(x + 85, y - 55), P(x - 35, y + 65)) }
        if (done != null) { val k by rememberRun(done, stage.still, 700); Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Your triangle, with two sides marked the same." }) { washing(made, size.width, density); val plot = Plot.fit(view, size, 0f); val o = done.ps.map(plot::at); sign(o, density, EDGES[made.size % 4]); marks(plot, done.ps[0], done.ps[1], grow = k); marks(plot, done.ps[0], done.ps[2], grow = k) } }
        else if (f != null) Board(f, { x -> val p = listOf(x["A"], x["B"], x["C"]); val i = (0..2).maxBy { p[it] far now!![it] }; val c = caught(p[i], p[(i + 1) % 3], p[(i + 2) % 3], order == Order.SQUARE, 5.0); fig = Figure.of("ABC", if (i == 0) c else p[0], if (i == 1) c else p[1], if (i == 2) c else p[2]); note = "" }, view = view, letters = emptyList(), says = "A triangle to pull. " + listOf("AB", "BC", "CA").withIndex().joinToString(", ") { (a, n) -> "$n is ${(now!![a] far now[(a + 1) % 3]).roundToInt()}" }, paper = Hue.peach, color = Hue.same, ink = Hue.ink, under = { washing(made, size.width, density) },
            tags = listOf(0 to 1, 1 to 2, 2 to 0).map { (a, b) -> onSide("${(now!![a] far now[b]).roundToInt()}", now[a], now[b], away = now[3 - a - b], key = "$a$b") })
        else { SketchPad({ read = poly() }, sketch = sketch, color = Hue.bar, says = "Paper to draw a triangle on", onEmpty = { read = null }, under = { washing(made, size.width, density) }); if (made.isEmpty() && sketch.strokes.isEmpty()) Hint("Draw here with your finger") } } }

/** All of them again. Each can be turned until its odd side is at the bottom. */
@Composable
private fun Gallery(stage: Stage, made: List<Pennant>, next: () -> Unit) { val turned = remember { androidx.compose.runtime.mutableStateListOf<Boolean>().also { l -> made.forEach { l += it.roof } } }; var tick by remember { mutableIntStateOf(-1) }; val run by rememberRun(tick, stage.still || tick < 0, 900); val roofs = made.count { it.roof }; val sounds = LocalSounds.current; val all = turned.all { it }; val names = rememberNames()
    /** How far to turn so that the odd side lies level below. */
    val by = remember { made.map { m -> val d = (m.ps[2] - m.ps[1]).dir; val side = if (org.navgurukul.geometry.core.geo.signedArea(m.ps) > 0) 0.0 else 180.0; var t = side - d; while (t > 180) t -= 360; while (t < -180) t += 360; if (m.roof) 0.0 else t } }
    fun turn(i: Int) { if (turned[i]) return; turned[i] = true; tick = i; sounds.pop() }
    Fair(if (all) "Turned, 'every' one is a roof. Two sides the same, any way up." else "${if (roofs == 0) "None" else if (roofs == 1) "One" else "$roofs"} of yours ${if (roofs > 1) "stand" else "stands"} like a roof. Tap the ${if (roofs == 0) "pennants" else "others"} to 'turn' them.", ground = { Morning() }, pad = { Tickets { if (!all) Ticket("Turn the next one") { turn(turned.indexOf(false)) }; Go("Go on", all, next) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val rows = if (made.size > 2) 2 else 1; val cw = w / 2; val ch = h / rows; fun mid(i: Int) = if (made.size == 3 && i == 2) Offset(w / 2, ch * 1.5f) else Offset(cw * (i % 2 + 0.5f), ch * (i / 2 + 0.5f))
        Canvas(Modifier.fillMaxSize().testTag("gallery").semantics { contentDescription = "Your ${made.size} triangles. ${turned.count { it }} have the odd side at the bottom." }.finger({ true }, onUp = { p, tapped -> if (tapped) made.indices.minBy { (mid(it) - p).getDistance() }.let(::turn) })) { val u = density
            for ((i, m) in made.withIndex()) { val c = centroid(m.ps); val r = m.ps.maxOf { it far c }; val s = min(cw, ch) * 0.40f / r.toFloat(); val t = if (!turned[i]) 0.0 else if (i == tick) ease(run).toDouble() else 1.0; val ps = m.ps.map { spin(it, c, by[i] * t) - c }; val plot = plotAt(mid(i), s, w, h); sign(ps.map(plot::at), u, EDGES[i % 4]); marks(plot, ps[0], ps[1]); marks(plot, ps[0], ps[2]) }
            names(plotAt(Offset.Zero, 1f, w, h), names) }
        for (i in made.indices) QuietSpot("Turn triangle ${i + 1}", mid(i), enabled = !turned[i]) { turn(i) } } }

/** A line across the top with everything drawn so far. */
private fun DrawScope.washing(made: List<Pennant>, w: Float, u: Float) { fun y(x: Float) = 6 * u + 16 * u * (1 - (2 * x / w - 1).let { it * it })
    drawPath(pathOf((0..24).map { Offset(w * it / 24, y(w * it / 24)) }, closed = false), Hue.ropeDark, style = Stroke(2.4f * u))
    for ((i, m) in made.withIndex()) { val x = w * (i + 1) / 5f; val c = centroid(m.ps); val r = m.ps.maxOf { it far c }; val s = 21 * u / r.toFloat(); val o = m.ps.map { Offset(x + ((it.x - c.x) * s).toFloat(), y(x) + 24 * u - ((it.y - c.y) * s).toFloat()) }; val top = o.minBy { it.y }; drawLine(Hue.ropeDark, Offset(top.x, y(top.x)), top, 1.4f * u); drawPath(pathOf(o), EDGES[i % 4]); drawPath(pathOf(o), Hue.cream, style = Stroke(1.6f * u)) } }

/** Pale morning sky with a few thin clouds, drawn once. */
@Composable internal fun Morning() = Canvas(Modifier.fillMaxSize()) { val u = density; drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFDDEBF7), Color(0xFFFFF6EA)))); for ((x, y, s) in listOf(Triple(0.16f, 0.30f, 1f), Triple(0.80f, 0.42f, 1.3f), Triple(0.30f, 0.80f, 1.5f))) for (i in -1..1) drawOval(Color.White.copy(alpha = 0.55f), Offset(size.width * x + i * 26 * u * s - 30 * u * s, size.height * y + abs(i) * 6 * u), Size(60 * u * s, 17 * u * s)) }
