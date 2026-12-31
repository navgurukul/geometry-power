package org.navgurukul.geometry.g21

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// One question, on a surveyor's sheet. A wrong answer is drawn as what it would mean; then the shape slides upright and shows itself.

internal val SURVEY = down(Color(0xFFF7F6E8), Color(0xFFECF1DD), Color(0xFFDDE8CB))
private val sheetPaper = Color(0xFFF1F3E0)
/** ASK, then OFF: what the answer would mean; then WHY: how it comes out. */
internal enum class Phase { ASK, OFF, WHY }

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) { LaunchedEffect(q) { stage.asked() }
    when (val t = q.task) { is Task.Level -> AskHill(stage, q, t, onDone); is Task.Pair -> AskPair(stage, q, t, onDone); is Task.Height -> AskHeight(stage, q, t, onDone); is Task.Tie -> AskTie(stage, q, t, onDone); else -> AskNumber(stage, q, onDone) } }

/** The keys, with a hint beside them that says one more thing each time. */
@Composable private fun Answer(q: Q, typed: String, onTyped: (String) -> Unit, hints: Int, onHint: () -> Unit, onDone: (String) -> Unit) = Keys(typed, onTyped, q.unit, if (hints >= q.hints.size) null else ({ Pick("Hint", onClick = onHint) }), onDone)
private fun hint(q: Q, n: Int) = if (n == 0) "" else q.hints[min(n, q.hints.size) - 1]

// ---------------------------------------------------------------- a number about a figure

/** What the wrong number would mean. */
private fun meant(q: Q, given: String): String { val g = nice(given.toDouble()); val u = q.unit; val t = q.task; val bug = q.bug(given)
    return when { t is Task.Push && bug == Bug.SLANT -> "'$g' is right only if that side stands 'straight up'. This one 'leans'."
        t is Task.Tri && bug == Bug.SLANT -> "'$g' takes a leaning edge for the 'height'. The tip is 'nearer' than that."
        bug == Bug.EDGES -> "'$g' is how far it is 'round' the edge. We want what is inside."
        t is Task.Tri && bug == Bug.HALF -> "'$g $u' is enough for 'two' of these."
        bug == Bug.FOOT -> "'$g' counts the ground under the tip too, where 'no' cloth lies."
        t is Task.Back && bug == Bug.HALF -> "A straight 'box' '$g' high would cover ${nice(t.covers!!)}. A triangle must stand 'taller'."
        t is Task.Back && bug == Bug.SLANT -> "'$g' is its other side, and that one 'leans' now. The 'height' runs square-on."
        t is Task.Back && t.second != null && same(given.toDouble(), t.h) -> "'$g' was its height on the 'other' side. It has been turned over."
        bug == Bug.HOLE -> "'$g' adds the piece that was 'cut out'. Look through it: nothing is there."
        t is Task.Mixed && bug == Bug.HALF -> "'$g' counts a three-cornered piece as a whole 'box'. It fills only half."
        else -> "You said '$g $u'. Let us see what is there." } }
/** How the answer comes out, in one breath. */
private fun because(q: Q, yes: Boolean): String { val a = nice(q.answer.toDouble()); val u = q.unit; val start = if (yes) "Yes. " else ""
    return start + when (val t = q.task) { is Task.Push -> "Slid upright, it is a straight 'box': '$a $u'."; is Task.Tri -> "Slid upright, it fills 'half' of its box: '$a $u'."
        is Task.Back -> if (t.second != null) "It covers the 'same' on either side, so it stands '$a $u' high." else if (t.ps.size == 3) "Its 'box' holds twice ${nice(t.covers!!)}, so it is '$a $u' high." else "Its straight 'box' holds ${nice(t.covers!!)}, so it is '$a $u' high."
        is Task.Mixed -> if (t.hole != null) "Every piece that is there, 'less' what was cut out: '$a $u'." else "Piece by piece, it comes to '$a $u'."; else -> "" } }
internal fun sumOf(q: Q): String = when (val t = q.task) { is Task.Push -> "${nice(t.b)} × ${nice(t.side.h)} = '${nice(q.answer.toDouble())} ${q.unit}'"; is Task.Tri -> "${nice(t.b)} × ${nice(t.h)} ÷ 2 = '${nice(q.answer.toDouble())} ${q.unit}'"
    is Task.Back -> { val c = t.covers ?: area(t.ps); val b = t.second?.s ?: t.b; if (t.ps.size == 3) "2 × ${nice(c)} ÷ ${nice(b)} = '${nice(q.answer.toDouble())} ${q.unit}' high" else "${nice(c)} ÷ ${nice(b)} = '${nice(q.answer.toDouble())} ${q.unit}' high" }
    is Task.Mixed -> t.parts.joinToString("") { p -> (if (p === t.parts[0]) "" else if (p.out) " − " else " + ") + p.easy.let { e -> if (same(e.c, e.b)) "${nice(e.b)} × ${nice(e.h)}" else "${nice(e.b)} × ${nice(e.h)} ÷ 2" } } + " = '${nice(q.answer.toDouble())}'"; else -> "" }

@Composable
private fun AskNumber(stage: Stage, q: Q, onDone: () -> Unit) { var typed by remember(q) { mutableStateOf("") }; var given by remember(q) { mutableStateOf("") }; var phase by remember(q) { mutableStateOf(Phase.ASK) }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val yes = given.isNotEmpty() && right(given, q.answer)
    val ps = remember(q) { figure(q.task) }; val stands = (q.task as? Task.Back)?.second != null
    val sat = remember(q) { if (stands) { val a = ps.last(); val b = ps[0]; Sat((-(b - a).dir).mod(360.0), 0.9f) } else stage.sit(ps) }
    val say = when (phase) { Phase.ASK -> q.say; Phase.OFF -> meant(q, given); Phase.WHY -> because(q, yes) }
    Place(say, SURVEY, under = if (phase == Phase.ASK) hint(q, hints) else "", high = 182, pad = { when (phase) {
        Phase.ASK -> Answer(q, typed, { typed = it }, hints, { hints++ }) { t -> given = t; val ok = right(t, q.answer); stage.answered(q.heard(t), t, ok, hints, look = lookAt(ps, sat.turn), stage = q.stage, turned = if (stands) 0.0 else turned(sat.turn)); if (ok) sounds.good() else sounds.pop(); phase = if (ok) Phase.WHY else Phase.OFF }
        Phase.OFF -> Go("Show why") { phase = Phase.WHY }; Phase.WHY -> { Sum(sumOf(q)); Go("Go on", onClick = onDone) } } }) { FigureScene(stage.still, q, ps, sat, phase, if (phase == Phase.OFF) q.bug(given) else null) } }

internal fun figure(t: Task): List<P> = when (t) { is Task.Push -> leaning(t.b, t.side.h, t.side.run).let { ps -> if (t.back) ps.map { P(t.b - it.x, it.y) }.let { listOf(it[1], it[0], it[3], it[2]) } else ps }; is Task.Tri -> tri(t.b, t.h, t.foot); is Task.Back -> t.ps; is Task.Mixed -> t.out; is Task.Height -> tri(t.b, t.h, t.foot); is Task.Level -> listOf(P(0.0, 0.0), P(t.hill.w, 0.0), P(t.hill.w, t.hill.b), P(0.0, t.hill.a)); is Task.Pair -> t.a.ps; is Task.Tie -> box(10.0, 12.0) }

private val body = Path(); private val extra = Path()
/** Contour lines, as on a map of the hill: the ground of every question. */
@Composable private fun contours(w: Float, h: Float, d: Float) = remember(w, h) { Path().apply { for (k in 0..6) { val r = (40 + 46 * k) * d; val c = Offset(w * 0.92f, h * 0.10f); for (i in 0..48) { val a = i / 48.0 * 2 * Math.PI; val z = r * (1 + 0.10f * kotlin.math.sin(3 * a + k * 0.5).toFloat() + 0.06f * kotlin.math.cos(5 * a).toFloat()); val p = c + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * z; if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } } } }
private fun DrawScope.map(c: Path, u: Float) = drawPath(c, Color(0xFFB9CFA0).copy(alpha = 0.55f), style = Stroke(1.3f * u))
private val fillA = Color(0xFFF4A261); private val fillB = Color(0xFF8CC7B5); private val lineA = Color(0xFF8A3F0A); private val lineB = Color(0xFF1D5F50)

@Composable
private fun BoxWithConstraintsScope.FigureScene(still: Boolean, q: Q, ps: List<P>, sat: Sat, phase: Phase, bug: String?) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val names = rememberNames(); val dashes = remember(d) { Dashes(d) }; val ground = contours(w, h, d); val t = q.task; val set = rememberGeo()
    val run by rememberRun(if (phase == Phase.WHY) "why" else null, still, 1500); val b = when (t) { is Task.Push -> t.b; is Task.Tri -> t.b; is Task.Back -> t.b; else -> 0.0 }; val high = when (t) { is Task.Push -> t.side.h; is Task.Tri -> t.h; is Task.Back -> t.h; else -> 0.0 }
    val second = (t as? Task.Back)?.second; val n = ps.size
    // Room for all that will be drawn: the shape, and the box it becomes.
    val v0 = remember(q, w, h) { val more = if (t is Task.Mixed || second != null) emptyList() else box(b, high) + P((if (n == 3) ps[2] else ps[3]).x.let { x -> if (n == 3) x else 0.0 }, 0.0); V.fit(ps + more, Rect(44 * d, 34 * d, w - 44 * d, h - 34 * d), sat.turn, 46 * d).let { z -> if (sat.small < 1f) V.fit(ps + more, Rect(44 * d, 34 * d, w - 44 * d, h - 34 * d), sat.turn, z.u * max(0.78f, sat.small)) else z } }
    var seen by remember(q) { mutableStateOf<String?>(null) }; if (bug != null) seen = bug
    val wider = remember(q, w, h, seen) { val add = if (n == 3 && seen == Bug.HALF && t is Task.Tri) ps.map { spin(it, mid(ps[1], ps[2]), 180.0) } else if (seen == Bug.SLANT && second == null && t !is Task.Mixed) box(b, (t as? Task.Push)?.side?.s ?: (t as? Task.Tri)?.let { it.left ?: it.right } ?: 0.0) else emptyList(); if (add.isEmpty()) v0 else V.fit(ps + box(b, high) + P(ps.last().x, 0.0) + add, Rect(34 * d, 34 * d, w - 34 * d, h - 34 * d), sat.turn, v0.u) }
    val step by rememberRun(if (wider !== v0) 1 else null, still, 450)
    val says = remember(q) { spoken(q) }
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = says }) { map(ground, d); val g = ease(step); val v = if (g <= 0f || wider === v0) v0 else V(mix(v0.o, wider.o, g), mix(v0.u, wider.u, g), sat.turn); val plot = v.plot(size); fun r(p: P) = v.r(p)
        val slide = ease(part(run, 0f, 0.6f)); val fill = ease(part(run, 0.6f, 1f))
        if (t is Task.Mixed) { mixed(v, t, plot, names, set, d, dashes, fill, phase, bug); return@Canvas }
        // The shape as it slides upright, layer by layer. Each layer keeps its length.
        val tip = if (n == 3) ps[2].x else ps[3].x; val home = if (second != null) tip else tip * (1 - slide); val now = if (n == 3) tri(b, high, home) else leaning(b, high, home)
        val moving = second == null && phase == Phase.WHY
        if (moving) { extra.lay(v, ps); drawPath(extra, lineA.copy(alpha = 0.35f), style = Stroke(1.5f * d, pathEffect = dashes.fine)) }
        when (bug) { // what the wrong number stands for
            Bug.SLANT -> if (second == null) { val s = (t as? Task.Push)?.side?.s ?: (t as Task.Tri).let { it.left ?: it.right ?: 0.0 }; extra.lay(v, box(b, s)); drawPath(extra, Hue.deep.copy(alpha = 0.14f)); drawPath(extra, Hue.deep, style = Stroke(2.2f * d, pathEffect = dashes.long)) }
            Bug.HALF -> if (t is Task.Back) { extra.lay(v, box(b, high / 2)); drawPath(extra, Hue.deep.copy(alpha = 0.14f)); drawPath(extra, Hue.deep, style = Stroke(2.2f * d, pathEffect = dashes.long)) } else if (n == 3) { extra.lay(v, ps.map { spin(it, mid(ps[1], ps[2]), 180.0) }); drawPath(extra, fillB.copy(alpha = 0.8f)); drawPath(extra, lineB, style = Stroke(2.2f * d, join = StrokeJoin.Round)) }
            Bug.FOOT -> { val f = P(tip, 0.0); extra.lay(v, listOf(if (tip < 0) ps[0] else ps[1], f, ps[2])); drawPath(extra, Color.White.copy(alpha = 0.6f)); strokes(extra, d, Hue.deep); drawPath(extra, Hue.deep, style = Stroke(1.8f * d, pathEffect = dashes.fine)) } }
        body.lay(v, now); sheet(body, d, fillA, lineA, if (moving && slide < 1f) 0.3f else 0f)
        if (moving) for (i in 1..15) { val y = i / 16.0; val x0 = home * y; val x1 = if (n == 3) b + (home - b) * y else b + home * y; drawLine(lineA.copy(alpha = 0.35f * (1 - fill)), v.at(x0, high * y), v.at(x1, high * y), 1.2f * d) }
        if (bug == Bug.EDGES) for (i in now.indices) drawLine(Hue.deep, v.at(now[i]), v.at(now[(i + 1) % n]), 6 * d, StrokeCap.Round)
        if (fill > 0 && second == null) { extra.lay(v, box(b, high)); drawPath(extra, Hue.ink.copy(alpha = fill), style = Stroke(3f * d)); if (n == 3) { extra.lay(v, listOf(P(b, 0.0), P(b, high), P(0.0, high))); drawPath(extra, fillB.copy(alpha = 0.55f * fill)) } }
        // The base, the height and the leaning edges.
        val center = r(centroid(now)); val tags = ArrayList<org.navgurukul.geometry.kit.geo.Tag>(); if (second != null && bug == Bug.SLANT) drawLine(Hue.deep, v.at(now[0]), v.at(now[1]), 11 * d, StrokeCap.Round); drawLine(Hue.along, v.at(now[0]), v.at(now[1]), 5 * d, StrokeCap.Round); plot.ink.line(v.at(now[0]), v.at(now[1]), 4 * d); for (i in 1 until n) plot.ink.line(v.at(now[i]), v.at(now[(i + 1) % n]), 3 * d)
        tags += onSide(nice(b), r(now[0]), r(now[1]), center, Hue.along, 19f)
        val from = if (n == 3) now[2] else { val lo = max(0.0, home); val hi = min(b, b + home); if (hi - lo > 0.15 * b) P(lo + (hi - lo) * 0.5, high) else if (home > 0) now[3] else now[2] }; val f = P(from.x, 0.0); val out = f.x < -1e-9 || f.x > b + 1e-9
        if (out) drawLine(Hue.ink.copy(alpha = 0.55f), v.at(if (f.x < 0) 0.0 else b, 0.0), v.at(f), 1.8f * d, pathEffect = dashes.fine)
        squareOn(v, from, f, P(if (abs(f.x) < 1e-6) 1.0 else if (f.x >= b - 1e-6) -1.0 else if (home < b / 2) 1.0 else -1.0, 0.0), d, dashes); plot.ink.line(v.at(from), v.at(f), 3 * d)
        val told = t !is Task.Back || second != null || phase == Phase.WHY
        tags += onSide(if (told) nice(high) else "?", r(f), r(from), if (out) center else null, Hue.up, 19f)
        if (t is Task.Push && !moving) tags += onSide(nice(t.side.s), r(now[1]), r(now[2]), center, Hue.ink, 17f)
        if (t is Task.Tri && !moving) { t.left?.let { if (abs(t.foot) > 1e-9) tags += onSide(nice(it), r(now[2]), r(now[0]), center, Hue.ink, 17f) }; t.right?.let { if (abs(t.foot - b) > 1e-9) tags += onSide(nice(it), r(now[1]), r(now[2]), center, Hue.ink, 17f) } }
        if (t is Task.Back && second == null) tags += name("${nice(t.covers!!)} ${q.unit}²", r(if (out || n == 3) (centroid(now)) else centroid(now) + P(b * 0.22, 0.0)), Hue.cover, 17f)
        if (second != null) { val p0 = ps.last(); val p1 = ps[0]; val far = if (n == 3) ps[1] else ps[1].let { a -> val c = ps[2]; val e = (p1 - p0).unit; val m = (p0 + p1) / 2.0; if (abs((a - m) dot e) < abs((c - m) dot e)) a else c }; val g = foot(far, p0, p1); drawLine(Hue.ink, v.at(p0), v.at(p1), 5.5f * d, StrokeCap.Round); val inn = (g - p0) dot (p1 - p0).unit; if (inn < 0 || inn > (p1 far p0)) drawLine(Hue.ink.copy(alpha = 0.5f), v.at(if (inn < 0) p0 else p1), v.at(g), 1.8f * d, pathEffect = dashes.fine)
            squareOn(v, far, g, ((p0 + p1) / 2.0 - g), d, dashes, Hue.deep, 3f); plot.ink.line(v.at(far), v.at(g), 3 * d); tags += onSide(nice(second.s), r(p0), r(p1), center, Hue.ink, 19f); tags += onSide(if (phase == Phase.WHY) nice(q.answer.toDouble()) else "?", r(g), r(far), if (inn < 0 || inn > (p1 far p0)) center else null, Hue.deep, 21f) }
        names(plot, names, tags, sheetPaper) } }

private fun DrawScope.mixed(v: V, t: Task.Mixed, plot: org.navgurukul.geometry.kit.geo.Plot, names: org.navgurukul.geometry.kit.geo.Names, set: org.navgurukul.geometry.kit.geo.GeoSetter, d: Float, dashes: Dashes, fill: Float, phase: Phase, bug: String?) { val ps = t.out
    body.lay(v, ps); t.hole?.let { hole -> hole.forEachIndexed { i, p -> val q = v.at(p); if (i == 0) body.moveTo(q.x, q.y) else body.lineTo(q.x, q.y) }; body.close(); body.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd } ?: run { body.fillType = androidx.compose.ui.graphics.PathFillType.NonZero }
    sheet(body, d, fillA, lineA); body.fillType = androidx.compose.ui.graphics.PathFillType.NonZero
    // Where the pieces meet: between the box and its three-cornered part.
    if (phase == Phase.WHY || bug == Bug.HALF) { val a = 0.4f + 0.6f * fill; if (ps.size == 5) drawLine(Hue.deep.copy(alpha = a), v.at(ps[4]), v.at(ps[2]), 2.4f * d, pathEffect = dashes.long) else if (ps.size == 7) drawLine(Hue.deep.copy(alpha = a), v.at(ps[1]), v.at(ps[5]), 2.4f * d, pathEffect = dashes.long) }
    if (bug == Bug.HALF) { val hold = if (ps.size == 5) listOf(ps[4], ps[2], P(ps[2].x, ps[3].y), P(0.0, ps[3].y)) else if (ps.size == 7) listOf(ps[2], P(ps[3].x, ps[2].y), P(ps[3].x, ps[4].y), ps[4]) else t.hole?.let { e -> listOf(e[0], e[1], P(e[1].x, e.maxOf { it.y }), P(e[0].x, e.maxOf { it.y })) } ?: emptyList(); if (hold.isNotEmpty()) { extra.lay(v, hold); drawPath(extra, Hue.deep, style = Stroke(2.2f * d, pathEffect = dashes.fine)) } }
    t.hole?.let { hole -> extra.lay(v, hole); if (phase != Phase.ASK) { strokes(extra, d, Hue.deep.copy(alpha = 0.6f)); drawPath(extra, Hue.deep, style = Stroke(3 * d)) } }
    val c = centroid(ps); fun r(p: P) = v.r(p)
    for (i in ps.indices) plot.ink.line(v.at(ps[i]), v.at(ps[(i + 1) % ps.size]), 3 * d); t.hole?.let { e -> for (i in e.indices) plot.ink.line(v.at(e[i]), v.at(e[(i + 1) % e.size]), 3 * d) }
    names(plot, names, t.marks.map { m -> val edge = ps.indices.any { i -> gapToPiece(m.a, ps[i], ps[(i + 1) % ps.size]) < 1e-6 && gapToPiece(m.b, ps[i], ps[(i + 1) % ps.size]) < 1e-6 }; val flat = abs(m.a.y - m.b.y) < 1e-6; if (!edge && !inHole(t, m)) { if (m.inner) squareOn(v, if (m.a.y > m.b.y) m.a else m.b, if (m.a.y > m.b.y) m.b else m.a, P(1.0, 0.0), d, dashes, if (flat) Hue.along else Hue.up) else span(v.at(m.a), v.at(m.b), 0f, d, if (flat) Hue.along else Hue.up); plot.ink.line(v.at(m.a), v.at(m.b), 3 * d) }
        onSide(m.text, r(m.a), r(m.b), if (inHole(t, m)) r(centroid(t.hole!!)) else if (edge) r(c) else null, if (flat) Hue.along else Hue.up, 17f) }, sheetPaper) }
private fun inHole(t: Task.Mixed, m: Task.Mark) = t.hole?.let { e -> e.indices.any { i -> gapToPiece(m.a, e[i], e[(i + 1) % e.size]) < 1e-6 && gapToPiece(m.b, e[i], e[(i + 1) % e.size]) < 1e-6 } || area(e) > 0 && holds(e, mid(m.a, m.b)) } ?: false

private fun spoken(q: Q): String = when (val t = q.task) { is Task.Push -> "A leaning shape with two pairs of parallel sides: base ${nice(t.b)}, leaning side ${nice(t.side.s)}, and ${nice(t.side.h)} square-on to the base."; is Task.Tri -> "A three-sided shape: base ${nice(t.b)}, ${nice(t.h)} from the tip square-on to the base" + (if (overhang(t.b, t.foot) > 0) ", outside it" else "") + listOfNotNull(t.left, t.right).joinToString("") { ", an edge of ${nice(it)}" } + "."
    is Task.Back -> if (t.second != null) "The shape stands on its ${nice(t.second.s)} side. Its other side is ${nice(t.b)}, and square-on to that it measures ${nice(t.h)}." else "A shape with ${t.ps.size} sides. Its base is ${nice(t.b)}, and it covers ${nice(t.covers!!)}."
    is Task.Mixed -> "A shape with ${t.out.size} sides" + (if (t.hole != null) " and a piece cut out" else "") + ". Lengths shown: " + t.marks.joinToString { it.text } + "."; else -> "" }

// ---------------------------------------------------------------- a hill

@Composable
private fun AskHill(stage: Stage, q: Q, t: Task.Level, onDone: () -> Unit) { val hill = t.hill; val s = remember(q) { Slope(hill.a, hill.b, hill.w, hill.mean) }; var typed by remember(q) { mutableStateOf("") }; var given by remember(q) { mutableStateOf("") }; var phase by remember(q) { mutableStateOf(Phase.ASK) }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val yes = given.isNotEmpty() && right(given, q.answer); val top = max(hill.a, hill.b)
    /** The level that the answer stands for, when it lies between the wall tops. */
    val said = given.toDoubleOrNull()?.let { g -> when (t.ask) { Task.What.LEVEL -> g; Task.What.AREA -> g / hill.w; Task.What.WALL -> hill.mean } }; val fair = t.ask != Task.What.WALL && said != null && said in s.low..s.high
    val u = q.unit; val g = given.toDoubleOrNull()?.let { nice(it) } ?: ""; val left = if (said != null) (hill.mean - said) * hill.w else 0.0
    val say = when (phase) { Phase.ASK -> q.say
        Phase.OFF -> when { t.ask == Task.What.WALL -> { val m = (hill.a + (given.toDoubleOrNull() ?: 0.0)) / 2; "With a wall of '$g m', the ground would come level at '${nice(m)} m', not ${nice(hill.mean)}." }
            fair && t.ask == Task.What.LEVEL -> if (left > 0) "Dug at '$g m', '${nice(left)} m²' of soil is 'left over'." else "Dug at '$g m', '${nice(-left)} m²' lies 'bare'."
            fair -> if (left > 0) "'$g $u' is a 'box' ${nice(said!!)} m high. '${nice(left)} m²' of soil would be 'left over'." else "'$g $u' is a 'box' ${nice(said!!)} m high. '${nice(-left)} m²' of it would lie 'bare'."
            said != null && said > top -> "That would fill a 'box' ${nice(said)} m high: 'higher' than the hill's top."; else -> "That would fill only ${nice(said ?: 0.0)} m: 'lower' than the hill's foot." }
        Phase.WHY -> (if (yes) "Yes. " else "") + when (t.ask) { Task.What.LEVEL -> "The cut soil just fills the hollow at '${nice(hill.mean)} m', half-way."; Task.What.AREA -> "Made level, it is a 'box' ${nice(hill.w)} by ${nice(hill.mean)}: '${nice(hill.holds)} m²'."; Task.What.WALL -> "This wall is ${nice(abs(hill.mean - hill.a))} m ${if (hill.a < hill.mean) "below" else "above"} the 'level', so the other is as far ${if (hill.a < hill.mean) "above" else "below"}: '${nice(hill.b)} m'." } }
    fun why() { phase = Phase.WHY; s.undig(); s.level = hill.mean; s.dig() }
    val ps = figure(t)
    Place(say, HILLSIDE, under = if (phase == Phase.ASK) hint(q, hints) else "", high = 182, pad = { when (phase) {
        Phase.ASK -> Answer(q, typed, { typed = it }, hints, { hints++ }) { x -> given = x; val ok = right(x, q.answer); stage.answered(q.heard(x), x, ok, hints, look = lookAt(ps), stage = q.stage, turned = 0.0); if (ok) { sounds.good(); why() } else { phase = Phase.OFF; val z = x.toDouble().let { if (t.ask == Task.What.AREA) it / hill.w else it }; if (t.ask != Task.What.WALL && z in s.low..s.high) { s.level = z; s.dig() }; sounds.pop() } }
        Phase.OFF -> Go("Show why") { why() }; Phase.WHY -> { Sum(when (t.ask) { Task.What.LEVEL -> "(${nice(hill.a)} + ${nice(hill.b)}) ÷ 2 = '${nice(hill.mean)} m' high"; Task.What.AREA -> "(${nice(hill.a)} + ${nice(hill.b)}) ÷ 2 × ${nice(hill.w)} = '${nice(hill.holds)} m²'"; Task.What.WALL -> "2 × ${nice(hill.mean)} − ${nice(hill.a)} = '${nice(hill.b)} m' high" }); Go("Go on", onClick = onDone) } } }) {
        HillScene(stage.still, s, Task1.REST, phase, tall = top * 1.12 + 0.6, spade = phase == Phase.WHY || phase == Phase.OFF && fair, slopeTold = true, known = if (t.ask == Task.What.WALL && phase != Phase.WHY) hill.mean else null, wallB = if (t.ask == Task.What.WALL && phase != Phase.WHY) "?" else null) } }

// ---------------------------------------------------------------- which line is the height

@Composable
private fun AskHeight(stage: Stage, q: Q, t: Task.Height, onDone: () -> Unit) { var given by remember(q) { mutableStateOf("") }; var at by remember(q) { mutableStateOf<P?>(null) }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val ps = remember(q) { figure(t) }; val sat = remember(q) { stage.sit(ps) }; val yes = given == "square"
    fun chose(l: Task.Line) { if (given.isNotEmpty()) return; given = l.id; at = l.to; stage.answered(q, l.id, hints = hints, guess = 1.0 / t.lines.size, look = lookAt(ps, sat.turn), stage = q.stage, turned = turned(sat.turn)); if (l.id == "square") sounds.good() else sounds.thud() }
    val say = when (given) { "" -> q.say; "square" -> if (overhang(t.b, t.foot) > 0) "Yes: 'square-on' to the blue side, though it runs 'outside' the shape." else "Yes. It is 'square-on' to the blue side: that is how 'tall' it stands."; "middle" -> "That one goes to the 'middle', and leans. The 'height' runs 'square-on'."; "side" -> "That is an 'edge', and it leans. The 'height' runs 'square-on'."; else -> "That line leans. The 'height' is the shortest way down: 'square-on'." }
    Place(say, SURVEY, under = if (given.isEmpty()) hint(q, hints) else "", high = 72, pad = { if (given.isEmpty()) { if (hints < q.hints.size) Pick("Hint") { hints++ } } else Go("Go on", onClick = onDone) }) { HeightScene(stage.still, t, ps, sat, given.isNotEmpty(), at, ::chose) } }

@Composable
private fun BoxWithConstraintsScope.HeightScene(still: Boolean, t: Task.Height, ps: List<P>, sat: Sat, told: Boolean, at: P?, onLine: (Task.Line) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val dashes = remember(d) { Dashes(d) }; val ground = contours(w, h, d); val run by rememberRun(if (told) 1 else null, still, 1100); val r = Rect(34 * d, 30 * d, w - 34 * d, h - 30 * d); val all = ps + P(t.foot, 0.0); val tip = ps[2]
    // Once it is told, the page turns until the blue side lies level, and the shape stands.
    val turn = if (sat.turn > 180) sat.turn - 360 else sat.turn; val v = remember(run, w, h) { V.fit(all, r, turn * (1 - ease(run)), 44 * d) }
    Canvas(Modifier.fillMaxSize().testTag("lines").semantics { contentDescription = "A three-sided shape. ${t.lines.size} dotted lines run from its tip to the line of its blue side." }.finger(onDown = { !told }, onUp = { p, _ -> val z = v.back(p); t.lines.minByOrNull { gapToPiece(z, tip, it.to) + 0.25 * gapToPiece(z, tip, it.to) }?.let { if (gapToPiece(z, tip, it.to) * v.u < 34 * d) onLine(it) } })) { map(ground, d)
        body.lay(v, ps); sheet(body, d, fillA.copy(alpha = 0.85f), lineA); val a = v.at(ps[0]); val b = v.at(ps[1]); if (overhang(t.b, t.foot) > 0) drawLine(Hue.along.copy(alpha = 0.7f), if (t.foot < 0) a else b, v.at(t.foot, 0.0), 2f * d, pathEffect = dashes.fine); drawLine(Hue.along, a, b, 6 * d, StrokeCap.Round)
        for (l in t.lines) { val on = at?.near(l.to) == true; val good = told && l.id == "square"; val c = if (good) Hue.up else if (on) Hue.deep else Hue.ink.copy(alpha = if (told) 0.3f else 0.9f); drawLine(Color.White.copy(alpha = 0.8f), v.at(tip), v.at(l.to), 6 * d); drawLine(c, v.at(tip), v.at(l.to), (if (good || on) 4 else 2.6f.toInt() + 1) * d, pathEffect = if (good) null else dashes.fine); drawCircle(c, 4.5f * d, v.at(l.to)) }
        if (told && run > 0.5f) { squareOn(v, tip, P(t.foot, 0.0), P(if (t.foot > t.b / 2) -1.0 else 1.0, 0.0), d, dashes, wide = 0.1f); val e = 60.0; drawLine(Hue.up.copy(alpha = 0.5f), v.at(tip.x - e, tip.y), v.at(tip.x + e, tip.y), 1.6f * d, pathEffect = dashes.long) }
        drawCircle(Color.White, 6 * d, v.at(tip)); drawCircle(Hue.ink, 4 * d, v.at(tip)) }
    if (!told) t.lines.forEachIndexed { i, l -> QuietSpot("Dotted line ${i + 1}", v.at(mix(tip, l.to, 0.6))) { onLine(l) } } }

// ---------------------------------------------------------------- which covers more

@Composable
private fun AskPair(stage: Stage, q: Q, t: Task.Pair, onDone: () -> Unit) { var given by remember(q) { mutableStateOf("") }; var phase by remember(q) { mutableStateOf(Phase.ASK) }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val bug = q.bug(given)
    val gap = 1.2 * 1.0; val shift = remember(q) { t.a.ps.maxOf { it.x } - t.b.ps.minOf { it.x } + gap }; val both = remember(q) { t.a.ps + t.b.ps.map { it + P(shift, 0.0) } }; val sat = remember(q) { if (t.told) stage.sit(t.a.ps).across(t.a.ps) else stage.sit(both) }; val sat2 = remember(q) { stage.sit(t.b.ps).across(t.b.ps) }; val a = nice(t.a.holds); val b = nice(t.b.holds)
    fun chose(id: String) { if (given.isNotEmpty()) return; given = id; val ok = id == q.answer; stage.answered(q, id, ok, hints, guess = 0.33, look = lookAt(if (t.told) t.a.ps else both, sat.turn), stage = q.stage, turned = turned(sat.turn)); if (ok) sounds.good() else sounds.pop(); phase = if (ok) Phase.WHY else Phase.OFF }
    val say = when (phase) { Phase.ASK -> q.say; Phase.OFF -> when (bug) { Bug.LONGER -> "'$given' has the longer 'edge'. That is the way round it, not what is inside."; Bug.SLANT -> "A 'leaning' side does not tell how 'tall' a shape stands. Look square-on."; else -> "Let us stand them both 'upright', and look." }
        Phase.WHY -> if (q.answer == "same") (if (given == "same") "Yes. " else "") + "Upright, they are as 'wide' and as 'tall' as each other: the 'same'." .let { if (same(t.a.b, t.b.b)) it else "Upright, both cover '$a': the 'same'." } else (if (given == q.answer) "Yes. " else "") + "Upright, A 'covers $a' and B 'covers $b'." }
    Place(say, SURVEY, under = if (phase == Phase.ASK) hint(q, hints) else "", high = 130, pad = { when (phase) { Phase.ASK -> { Reach { Pick("A") { chose("A") }; Pick("B") { chose("B") }; Pick("The same") { chose("same") }; if (hints < q.hints.size) Pick("Hint") { hints++ } } }; Phase.OFF -> Go("Show why") { phase = Phase.WHY }; Phase.WHY -> { Reach { Sum("A: ${pairSum(t.a)} = '$a'", size = 16); Sum("B: ${pairSum(t.b)} = '$b'", size = 16) }; Go("Go on", onClick = onDone) } } }) {
        PairScene(stage.still, t, both, shift, sat, sat2, phase, bug, q.unit) { chose(it) } } }
/** One shape lies above the other, so each lies more across the screen than along it: then both can be drawn large. */
private fun Sat.across(ps: List<P>): Sat { val z = V(Offset.Zero, 1f, turn); val q = ps.map { z.at(it) }; return if (q.maxOf { it.x } - q.minOf { it.x } >= q.maxOf { it.y } - q.minOf { it.y }) this else Sat((turn + 90).mod(360.0), small) }
internal fun pairSum(l: Lying) = if (l.c == 0.0) "${nice(l.b)} × ${nice(l.h)} ÷ 2" else "${nice(l.b)} × ${nice(l.h)}"

@Composable
private fun BoxWithConstraintsScope.PairScene(still: Boolean, t: Task.Pair, both: List<P>, shift: Double, sat: Sat, sat2: Sat, phase: Phase, bug: String?, unit: String, onPick: (String) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val names = rememberNames(); val dashes = remember(d) { Dashes(d) }; val ground = contours(w, h, d); val run by rememberRun(if (phase == Phase.WHY) 1 else null, still, 1200); val ls = listOf(t.a, t.b); val set = rememberGeo()
    // With numbers each lies by itself, both drawn to one scale. Without, both reach from rail to rail.
    // While it is asked they have the room to themselves; as they slide, room is made for what they become.
    fun views(after: Boolean): List<V> = if (!t.told) V.fit(both, Rect(26 * d, 24 * d, w - 26 * d, h - 24 * d), sat.turn, 40 * d).let { v -> listOf(v, V(v.at(shift, 0.0), v.u, v.turn)) } else { val wide = w > h * 1.25f; val rs = if (wide) listOf(Rect(38 * d, 30 * d, w / 2 - 34 * d, h - 30 * d), Rect(w / 2 + 34 * d, 30 * d, w - 38 * d, h - 30 * d)) else listOf(Rect(44 * d, 26 * d, w - 44 * d, h / 2 - 18 * d), Rect(44 * d, h / 2 + 18 * d, w - 44 * d, h - 26 * d))
        fun room(l: Lying) = if (after) l.ps + trap(l.b, l.c, l.h, 0.0) else l.ps
        val one = V.fit(room(t.a), rs[0], sat.turn, 40 * d); val two = V.fit(room(t.b), rs[1], sat2.turn, 40 * d); val u = min(one.u, two.u); listOf(V.fit(room(t.a), rs[0], sat.turn, u), V.fit(room(t.b), rs[1], sat2.turn, u)) }
    val first = remember(t, w, h) { views(false) }; val then = remember(t, w, h) { views(true) }
    Canvas(Modifier.fillMaxSize().testTag("pair").semantics { contentDescription = "Two shapes, A and B" + (if (t.told) ". " + ls.withIndex().joinToString(". ") { (i, l) -> "${"AB"[i]}: base ${nice(l.b)}, side ${nice(l.slant)}, ${nice(l.h)} square-on" } else ", both reaching from one rail to the other. A has a base of ${nice(t.a.b)} and ${if (t.a.c == 0.0) "a tip" else "the same width above"}. B has a base of ${nice(t.b.b)} and ${if (t.b.c == 0.0) "a tip" else "the same width above"}") + "." }.finger(onDown = { phase == Phase.ASK }, onUp = { p, _ -> ls.indices.firstOrNull { holds(ls[it].ps, first[it].back(p)) }?.let { onPick("AB"[it].toString()) } })) { map(ground, d); val k = ease(run); val vs = if (k <= 0f) first else if (k >= 1f) then else first.zip(then) { a, b -> V(mix(a.o, b.o, k), mix(a.u, b.u, k), a.turn) }
        if (!t.told) for (y in listOf(0.0, t.a.h)) { val v = vs[0]; drawLine(Color.White, v.at(-60.0, y), v.at(60.0 + shift, y), 6 * d); drawLine(Color(0xFF6E7F57), v.at(-60.0, y), v.at(60.0 + shift, y), 3 * d) }
        ls.forEachIndexed { i, l -> val v = vs[i]; val off = l.off * (1 - k); val ps = trap(l.b, l.c, l.h, off); if (k > 0) { extra.lay(v, l.ps); drawPath(extra, Hue.ink.copy(alpha = 0.3f), style = Stroke(1.5f * d, pathEffect = dashes.fine)) }
            body.lay(v, ps); sheet(body, d, if (i == 0) fillA else fillB, if (i == 0) lineA else lineB); if (phase != Phase.ASK) for (j in 1..11) { val y = j / 12.0; drawLine(Hue.ink.copy(alpha = 0.2f), v.at(off * y, l.h * y), v.at(l.b + (off + l.c - l.b) * y, l.h * y), 1.1f * d) }
            if (phase == Phase.OFF && (bug == Bug.LONGER || bug == Bug.SLANT)) for (j in ps.indices) if (bug == Bug.LONGER || j == ps.size - 1) drawLine(Hue.deep, v.at(ps[j]), v.at(ps[(j + 1) % ps.size]), 5 * d, StrokeCap.Round)
            val plot = v.plot(size); fun r(p: P) = v.r(p)
            val c = r(centroid(ps)); val hx = if (off > 0 && off < l.b) off else if (off <= 0) 0.0 else off; val heart = centroid(ps).let { m -> val gap = m.x - hx; if (t.told && abs(gap) < l.b * 0.22) m + P((if (gap >= 0) 1 else -1) * (l.b * 0.22 - abs(gap)), l.h * 0.12 * (if (gap >= 0) 1 else -1)) else m }.let { if (holds(ps, it)) it else centroid(ps) }; val tags = arrayListOf(name("AB"[i].toString(), r(heart), Hue.ink, 22f)); for (j in ps.indices) plot.ink.line(v.at(ps[j]), v.at(ps[(j + 1) % ps.size]), 3 * d)
            if (t.told || phase == Phase.WHY) { tags += onSide(nice(l.b), r(ps[0]), r(ps[1]), c, Hue.along, 17f); val fx = if (off > 0 && off < l.b) off else if (off <= 0) 0.0 else off; if (t.told || k >= 1f) { squareOn(v, P(fx, l.h), P(fx, 0.0), P(if (fx > l.b - 0.1) -1.0 else 1.0, 0.0), d, dashes); if (fx > l.b) drawLine(Hue.ink.copy(alpha = 0.5f), v.at(l.b, 0.0), v.at(fx, 0.0), 1.6f * d, pathEffect = dashes.fine); tags += onSide(nice(l.h), r(P(fx, 0.0)), r(P(fx, l.h)), if (fx < 1e-6) c else null, Hue.up, 17f) }; if (t.told && phase != Phase.WHY && abs(l.off) > 1e-6) tags += onSide(nice(l.slant), r(ps[1]), r(ps[2]), c, Hue.ink, 16f) }
            names(plot, names, tags, sheetPaper) } } }

// ---------------------------------------------------------------- one yard

@Composable
private fun AskTie(stage: Stage, q: Q, t: Task.Tie, onDone: () -> Unit) { val day = remember(q) { Day(t.yard, false) }; var hints by remember(q) { mutableIntStateOf(0) }; var shown by remember(q) { mutableStateOf(false) }; var ok by remember(q) { mutableStateOf(false) }; val s = t.yard.stalls[0]
    val why = if (shown) (if (s.tips == 1) "${if (t.yard.stalls.size > 1) "'${s.name}'" else "It"} has a string of ${tenth(s.wide)} m, so its pole stands '${tenth(s.out)} m' out, 'square-on'." else "This way every stall has just what it ordered.") else null
    YardPlay(stage, day, q.say, square = stage.level() < 0.45, under = hint(q, hints), over = why, extra = { if (hints < q.hints.size) Pick("Hint") { hints++ } }, onNoon = { if (!shown) { ok = day.right; stage.answered(q, day.written(), ok, hints, guess = if (t.yard.stalls.size == 1) 0.2 else 0.17, stage = q.stage, turned = 0.0) } }) { right ->
        if (right && !shown || shown) { if (s.tips == 1) Sum((if (t.yard.stalls.size > 1) "${s.name}: " else "") + "2 × ${nice(s.wants)} ÷ ${tenth(s.wide)} = '${tenth(s.out)} m' out"); Go("Go on", onClick = onDone) } else Go("Show a way that fits") { shown = true; t.yard.answer.forEachIndexed { i, x -> day.ties[i] = x.toList() } } } }
