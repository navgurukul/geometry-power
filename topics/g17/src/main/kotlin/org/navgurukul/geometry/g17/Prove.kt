package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.sqrt

// Proof of learning: the same idea where no frame and no clamp is in sight.

/** Something one can measure on a pane: its name, its two ends, its length in centimetres. */
internal class Told(val name: String, val a: P, val b: P) { val len = a far b }
/** A pane of glass and what can be said about it on the phone. [round]: a circle about the middle. [ones]: the choices that settle it. */
internal class Pane(val name: String, val ps: List<P>, val round: Double?, val told: List<Told>, private val ones: List<Set<Int>>) { val need get() = ones.minOf { it.size }
    fun settled(s: Set<Int>) = ones.any { s.containsAll(it) }
    fun best(s: Set<Int>) = settled(s) && s.size == need
    /** Another pane of the same kind that agrees with everything said. */
    fun rival(s: Set<Int>): Pane? { if (settled(s)) return null
        return when (name) { "round" -> round(round!! * 1.3); "square" -> square(told[0].len * 0.72); "rectangle" -> { val w = told[0].len; val h = told[1].len; if (0 in s) box(w, h * 1.45) else if (1 in s) box(w * 0.6, h) else if (s.isEmpty()) box(w * 0.7, h * 1.2) else { val d2 = w * w + h * h; val (x, y) = SAME.first { (x, y) -> x * x + y * y == d2.toInt() && x != w.toInt() && y != w.toInt() }; box(maxOf(x, y).toDouble(), minOf(x, y).toDouble()) } }
            else -> { val l = told[0].len; val d = told[1].len; val e = told[2].len; if (1 in s) diamond(d, e * 0.55) else if (2 in s) diamond(d * 0.6, e) else diamond(l * 1.25, sqrt(4 * l * l - (l * 1.25) * (l * 1.25))) } } }
    companion object { /** Whole-number rectangles that share their corner-to-corner length: 50 and 65. */ val SAME = listOf(40 to 30, 48 to 14, 52 to 39, 60 to 25)
        fun round(r: Double) = Pane("round", emptyList(), r, listOf(Told("across", P(-r, 0.0), P(r, 0.0)), Told("middle to edge", P.O, P.polar(r, 55.0))), listOf(setOf(0), setOf(1)))
        fun square(a: Double): Pane { val h = a / 2; val ps = listOf(P(-h, -h), P(h, -h), P(h, h), P(-h, h)); return Pane("square", ps, null, listOf(Told("side", ps[0], ps[1]), Told("corner to corner", ps[0], ps[2])), listOf(setOf(0), setOf(1))) }
        fun box(w: Double, h: Double): Pane { val ps = listOf(P(-w / 2, -h / 2), P(w / 2, -h / 2), P(w / 2, h / 2), P(-w / 2, h / 2)); return Pane("rectangle", ps, null, listOf(Told("long side", ps[0], ps[1]), Told("short side", ps[1], ps[2]), Told("corner to corner", ps[0], ps[2]), Told("the other corner to corner", ps[1], ps[3])), listOf(setOf(0, 1), setOf(0, 2), setOf(0, 3), setOf(1, 2), setOf(1, 3))) }
        fun diamond(d: Double, e: Double): Pane { val ps = listOf(P(-d / 2, 0.0), P(0.0, -e / 2), P(d / 2, 0.0), P(0.0, e / 2)); return Pane("rhombus", ps, null, listOf(Told("side", ps[0], ps[1]), Told("long corner to corner", ps[0], ps[2]), Told("short corner to corner", ps[1], ps[3])), listOf(setOf(0, 1), setOf(0, 2), setOf(1, 2))) } } }
/** How few lengths the glass shop needs for each pane, first orders only. */
internal class Shop(val panes: List<Pane>) : Q("fewest", 0.4 + 0.08 * panes.size, panes.joinToString(" ") { "${it.need}" }, mapOf(Bug.SIX to panes.joinToString(" ") { "${it.told.size}" }), 3, 0.05) {
    fun said(first: List<Set<Int>>) = panes.indices.joinToString(" ") { i -> "${first[i].size}" + if (panes[i].settled(first[i])) "" else " short" } }

/** Three corners and one side, but not which side: how many triangles? */
internal class OneSide(val deg: List<Int>, val len: Double) : Q("same-or-not", 0.6, "${sizes(deg, len).size}", mapOf(Bug.COUNT to "1", Bug.ANY to "1"), 3, 0.25) { val all = sizes(deg, len)
    companion object { /** The triangle when the side faces corner 0, 1 or 2. */ fun sizes(deg: List<Int>, len: Double): List<Tri> { val out = ArrayList<Tri>(); for (i in 0..2) { val k = len / sine(deg[i].toDouble()); val t = Tri(k * sine(deg[0].toDouble()), k * sine(deg[1].toDouble()), k * sine(deg[2].toDouble())); if (out.none { it.same(t, 1e-6) }) out += t }; return out }
        val ALL = listOf(listOf(40, 60, 80), listOf(50, 60, 70), listOf(35, 65, 80), listOf(40, 65, 75), listOf(45, 60, 75), listOf(30, 65, 85)) } }

@Composable internal fun Proof(stage: Stage, which: Int = stage.rng.nextInt(2)) { val w = remember { which }; if (w == 0) GlassShop(stage) else OneSideTask(stage) }

@Composable private fun GlassShop(stage: Stage) { val t = Hue.glass; val sounds = LocalSounds.current; val q = remember { val (w, h) = listOf(40.0 to 30.0, 52.0 to 39.0).random(stage.rng); Shop(listOf(Pane.round(listOf(20.0, 25.0, 30.0).random(stage.rng)), Pane.square(listOf(30.0, 40.0, 50.0).random(stage.rng)), Pane.box(w, h)) + if (stage.depth >= 3) listOf(Pane.diamond(48.0, 36.0)) else emptyList()) }
    var i by remember { mutableIntStateOf(0) }; var on by remember { mutableStateOf(emptySet<Int>()) }; var first by remember { mutableStateOf(emptyList<Set<Int>>()) }; var sent by remember { mutableStateOf(false) }; val fall = rememberEase(0.0, stage.still, i); val pane = q.panes[i]; val rival = remember(i, sent) { if (sent) pane.rival(on) else null }; val words = listOf("no length", "one length", "two lengths", "three lengths", "four lengths")
    val say = if (!sent) (if (i == 0) "This window needs new glass, and the shop knows that it is ${pane.name}. Tap the fewest lengths they need." else "Now a ${pane.name} window, and the shop knows that. Tap the fewest lengths they need.") else if (rival != null) "They cut a ${pane.name} pane with ${if (on.size == 1) "that length" else "both lengths"}, but it does not fit." else if (on.size > pane.need) "It fits. But ${words[pane.need]} would have done." else "It fits, from only ${words[on.size]}."
    Place(t, say, if (!sent || rival == null) "" else if (pane.name == "rectangle" && on == setOf(2, 3)) "The two lines are always equal, so the second said nothing new." else "Something was still free.", 62, pad = { if (!sent) Go(t, if (on.isEmpty()) "Order it" else "Say ${words[on.size]}", on.isNotEmpty()) { sent = true; first = first + listOf(on); fall.go(1.0, 900) { if (pane.settled(on)) sounds.good() else sounds.thud() }; if (i == q.panes.lastIndex) stage.answered(q, q.said(first), guess = q.luck, stage = 3) } else Go(t, if (i < q.panes.lastIndex) "Next window" else "Done", !fall.busy) { if (i < q.panes.lastIndex) { i++; on = emptySet(); sent = false } else stage.done(Keepsake("The kind of shape settles some parts for free. Say only what is still loose.", "", q.panes.joinToString(", ") { "${it.name} ${it.need}" } + ".")) } }) { size -> PaneScene(size, pane, on, sent, fall, rival) { k -> on = if (k in on) on - k else on + k; sounds.pop() } } }

@Composable private fun BoxScope.PaneScene(size: Size, pane: Pane, on: Set<Int>, sent: Boolean, fall: Ease, rival: Pane?, onTap: (Int) -> Unit) { val names = rememberNames(); val pad = with(LocalDensity.current) { 46.dp.toPx() }; val r = pane.round; val span = if (r != null) Span(P(-r, -r), P(r, r)) else Span.of(pane.ps); val far = rival?.let { v -> v.round?.let { Span(P(-it, -it), P(it, it)) } ?: Span.of(v.ps) }; val plot = remember(size, pane, rival) { Plot.fit(if (far == null) span else Span(P(minOf(span.lo.x, far.lo.x), minOf(span.lo.y, far.lo.y)), P(maxOf(span.hi.x, far.hi.x), maxOf(span.hi.y, far.hi.y))), size, pad) }; val drop = plot.steps(size.height) * (1 - fall.v)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A ${pane.name} window without glass."; shows(Seen(if (sent) "SENT" else "SAY", plot::at, pane, on)) }) { plot.ink.clear(); wall(); val d = 1.dp.toPx(); val wood = Color(0xFF8C5A34)
        if (r != null) { ring(plot, Circle(P.O, r), Color(0xFF5E3A1D), 19.dp, Color(0xFF23434A)); ring(plot, Circle(P.O, r), wood, 14.dp) } else { path(plot, pane.ps, Color(0xFF5E3A1D), 19.dp, closed = true, fill = Color(0xFF23434A)); path(plot, pane.ps, wood, 14.dp, closed = true) }
        if (sent) { val g = rival ?: pane; val glass = if (rival == null) Color(0xB3A8ECF2) else Color(0x99F6B49A); val edge = if (rival == null) Color(0xFFE9FFFF) else Hue.bad; if (g.round != null) ring(plot, Circle(P(0.0, drop), g.round), edge, 3.dp, glass) else path(plot, g.ps.map { it + P(0.0, drop) }, edge, 3.dp, closed = true, fill = glass); if (fall.v >= 1 && rival == null) for (k in 0..1) drawLine(Color(0x99FFFFFF), plot.at(P.O) + Offset((-30 + 18 * k) * d, 22 * d), plot.at(P.O) + Offset((2 + 18 * k) * d, -22 * d), 5 * d, StrokeCap.Round) }
        val tags = ArrayList<Tag>(); pane.told.forEachIndexed { i, m -> val lit = i in on; side(plot, m.a, m.b, if (lit) Color(0xFFFFE14D) else Color(0xCCFFFFFF), if (lit) 5.dp else 2.5.dp, dash = !lit); dot(plot, m.a, Color.White, 3.dp); dot(plot, m.b, Color.White, 3.dp); val inside = pane.name == "round" || m.name.contains("corner to"); val at = place(pane, i); tags += if (inside) near(num(m.len), at, if (i % 2 == 0) -60.0 else 60.0, if (lit) Color(0xFFFFE14D) else Color.White, 18f, "m$i") else onSide(num(m.len), m.a, m.b, P.O, Hue.glass.ink, 18f, "m$i") }
        if (rival != null && fall.v >= 1 && rival.name == "rectangle") { tags += onSide(num(rival.told[0].len), rival.ps[3], rival.ps[2], P.O, Hue.bad, 18f, "r0"); tags += onSide(num(rival.told[1].len), rival.ps[0], rival.ps[3], P.O, Hue.bad, 18f, "r1") }; names(plot, names, tags, if (rival == null) Color(0x00FFFFFF) else Hue.glass.top) }
    if (!sent) pane.told.forEachIndexed { i, m -> Spot("Say the ${m.name}, ${num(m.len)}" + if (i in on) ", chosen" else "", plot.at(place(pane, i)), 54.dp) { onTap(i) } } }
/** Where a finger finds a measure: well apart from the others. */
private fun place(p: Pane, i: Int): P { val m = p.told[i]; return m.a + (m.b - m.a) * when { p.name == "round" && i == 0 -> 0.2; p.name == "rectangle" && i >= 2 -> 0.24; p.name == "square" && i == 1 -> 0.62; p.name == "rhombus" && i > 0 -> 0.27; else -> 0.55 } }
private fun DrawScope.wall() { val w = 46.dp.toPx(); val h = 20.dp.toPx(); var y = 0f; var k = 0; while (y < size.height) { drawLine(Color(0x1F0B3337), Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx()); var x = if (k % 2 == 0) 0f else w / 2; while (x < size.width) { drawLine(Color(0x1F0B3337), Offset(x, y), Offset(x, y + h), 1.5.dp.toPx()); x += w }; y += h; k++ } }

@Composable private fun OneSideTask(stage: Stage) { val t = Hue.glass; val sounds = LocalSounds.current; val q = remember { OneSide(OneSide.ALL.random(stage.rng), listOf(8.0, 10.0, 12.0).random(stage.rng)) }; var said by remember { mutableStateOf<String?>(null) }; var on by remember { mutableStateOf(emptyList<Int>()) }; val grow = rememberEase(1.0, stage.still); var from by remember { mutableStateOf(1.0) }; val l = num(q.len); val base = q.all[0]
    val big = remember { q.all.maxBy { it.a } }; val ps0 = remember { stage.pose().pose(big.ps, stage.rng).let { ps -> val c = centroid(ps); ps.map { it - c } } }
    /** Where the side of that length is put, the triangle grows or shrinks to fit. */
    val k = on.lastOrNull(); fun scale(i: Int?) = if (i == null) 1.0 else q.all[i].a / base.a
    val now = from + (scale(k) - from) * grow.v; val done = on.size == 3
    fun put(i: Int) { from = now; if (i !in on) on = on + i else on = on - i + i; grow.set(0.0); grow.go(1.0, 700) { sounds.rung(on.size) } }
    val longest = q.all.map { maxOf(it.a, it.b, it.c) }.sorted()
    val say = when { said == null -> "A pane has corners of ${q.deg[0]}°, ${q.deg[1]}° and ${q.deg[2]}°, and one side is $l cm. How many different panes could that be?"; done -> (if (said == q.answer) "Yes, three: " else "Three: ") + "their longest sides are ${num(longest[0])}, ${num(longest[1])} and ${num(longest[2])}. Say which corner the $l faces, and only one is left."; on.isEmpty() -> "Tap a side, and make that one the $l cm."; else -> "Another side could be the $l instead. Tap it." }
    Place(t, say, "", 62, pad = { if (said == null) Line { for (a in listOf("1", "2", "3", "endless")) Card(if (a == "endless") a else COUNT[a.toInt()]) { said = a; stage.answered(q, a, guess = q.luck, look = Look.of(ps0), stage = q.deep); if (a == q.answer) sounds.good() else sounds.thud() } } else if (done) Go(t, "Done", !grow.busy) { stage.done(Keepsake("Two corners and a side settle a triangle only if you say which side it is.", "ASA or AAS", "Corners ${q.deg.joinToString("°, ")}° and a side of $l: three triangles.")) } }) { size -> val names = rememberNames(); val pad = with(LocalDensity.current) { 40.dp.toPx() }; val plot = remember(size) { Plot.fit(ps0, size, pad) }; val unit = base.a / big.a
        fun at(s: Double) = ps0.map { it * (s * unit) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle with corners ${q.deg.joinToString()}. " + if (on.isEmpty()) "No side is named yet." else "${on.size} different sizes so far."; shows(Seen(if (said == null) "ASK" else "TRY", plot::at, q, on)) }) { plot.ink.clear(); wall(); for (i in on.dropLast(1)) path(plot, at(scale(i)), Hue.roseDark.copy(alpha = 0.65f), 3.dp, closed = true, dash = true); val ps = at(now); path(plot, ps, Hue.glass.key, 5.dp, closed = true, fill = Color(0x9988DDE6)); val tags = ArrayList<Tag>(); for (i in 0..2) tags += inCorner("${q.deg[i]}°", ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], false, Hue.glass.ink, 17f, "c$i"); if (k != null) { side(plot, ps[(k + 1) % 3], ps[(k + 2) % 3], Hue.roseDark, 7.dp); tags += onSide(l, ps[(k + 1) % 3], ps[(k + 2) % 3], ps[k], Hue.roseDark, 21f, "k") }; names(plot, names, tags, Hue.glass.top) }
        if (said != null && !done) { val ps = at(now); for (i in 0..2) Spot("The side facing ${q.deg[i]}°", plot.at((ps[(i + 1) % 3] + ps[(i + 2) % 3]) / 2.0), 56.dp) { put(i) } } } }
