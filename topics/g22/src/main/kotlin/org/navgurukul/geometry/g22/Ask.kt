package org.navgurukul.geometry.g22

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.sans

// One question on plain paper. After the answer the squares grow on the sides and show why. The figure is always drawn to size.

internal val PAPER = Brush.verticalGradient(listOf(Color(0xFFFFFDF6), Color(0xFFFDF3DF)))
private val PLAIN = Color(0xFF4A3B34)

/** How the figure of this question lies on the paper. The triangle is given as: square corner, end of the first short side, end of the second. */
internal class Lie(val ps: List<P>, val small: Float, val turned: Double)
internal fun Stage.lie(q: Q): Lie { fun tri(a: Double, b: Double, deg: Double = 90.0) = listOf(P.O, P(a, 0.0), P.polar(b, deg))
    val flip = rng.nextBoolean()
    fun put(ps: List<P>, tilted: Boolean, level: Boolean = false): Lie { val m = if (flip) ps.map { P(-it.x, it.y) } else ps
        if (level) { val t = -(m[2] - m[1]).dir + if (rng.nextBoolean()) 180 else 0; return Lie(m.map { spin(it, P.O, t) }, 1f, 0.0) }
        if (!tilted) return Lie(m, 1f, 0.0); val s = sit(ps); val was = (ps[1] - ps[0]).dir; val now = (s.ps[1] - s.ps[0]).dir; return Lie(s.ps, s.small, abs((now - was + 540).mod(360.0) - 180)) }
    return when (q) { is LongSide -> put(tri(q.a.toDouble(), q.b.toDouble()), q.tilted, q.level); is ThirdSquare -> q.holds.let { put(tri(sqrt(it.first.toDouble()), sqrt(it.second.toDouble())), q.drawn) }
        is ThirdLong -> if (q.map) Lie(q.onMap(), 1f, 0.0) else put(tri(q.a.toDouble(), q.b.toDouble()), q.tilted); is ThirdShort -> if (q.map) Lie(q.onMap(), 1f, 0.0) else put(tri(q.a.toDouble(), sqrt((q.c * q.c - q.a * q.a).toDouble())), q.tilted)
        is OffSquare -> put(tri(q.a.toDouble(), q.b.toDouble(), q.deg.toDouble()), q.tilted); is Roof -> Lie(listOf(P.O, P(if (flip) -q.base / 2.0 else q.base / 2.0, 0.0), P(0.0, sqrt(q.square))), 1f, 0.0)
        else -> Lie(tri(3.0, 4.0), 1f, 0.0) } }

/** Asks [q], shows what was said and why, and reports it once. [hinted]: whether nudges may be had. */
@Composable
internal fun AskView(stage: Stage, q: Q, last: String = "Go on", hinted: Boolean = true, onDone: () -> Unit) {
    var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; var open by remember { mutableIntStateOf(0) }; var retry by remember { mutableStateOf<String?>(null) }; var told by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val lie = remember { stage.lie(q) }; LaunchedEffect(Unit) { stage.asked() }
    val g = given; val k by rememberRun(g, stage.still, if (q is CornerKind || q is LightLeft || q is LightLetters) 1700 else 1100); val sketch = rememberSketch(); val posed = q is LongSide || q.drawn && (q is ThirdSquare || q is ThirdLong && q.tilted || q is ThirdShort && q.tilted) || q is OffSquare
    fun say(x: String) { if (given != null) return; given = x; if (x == q.answer) sounds.good() else sounds.thud(); stage.answered(q, x, hints = open + told, guess = if (q is LongSide) 1 / 3.0 else if (q.choices.isEmpty()) 0.0 else 1.0 / q.choices.size, look = if (posed) org.navgurukul.geometry.core.learn.Look.of(lie.ps) else null, stage = q.stage, turned = lie.turned) }
    /** So near that only the writing falls short: it is asked once more, and nothing is counted but the help. */
    fun write(x: String) { val a = (q as NumberQ).again(x); if (a != null) { if (q !is NameRoot || q.form == NameRoot.Form.TENTH) told = 1; retry = a; typed = ""; sounds.pop() } else say((if (q is NameRoot) q.heard(x) else q.hear(x)) ?: return) }
    val nudge: @Composable () -> Unit = { if (hinted && open < 2) Nudge { open++; retry = null; sounds.pop() } }
    val long = q.say(stage.depth).replace("'", "").length > 70; val bare = q is LongSide || q.choices.isNotEmpty()
    Hall(if (g == null) q.say(stage.depth) else q.told(g), PAPER, under = if (g != null) "" else retry ?: if (open > 0) q.hints[open - 1] else "", lines = if (long) 3 else 2, high = if (bare) 138 else 76, pad = {
        if (g != null) { Sum(q.sum); Go(last, k >= 1f, onDone) } else if (q is NumberQ) Keys(typed, { typed = it }, q.unit, root = q !is NameRoot && q !is LightLeft && q !is ThirdSquare, more = nudge) { write(it) }
        else Reach { for ((id, name) in q.choices) Pick(name) { say(id) }; nudge() } }) {
        if (g == null && !q.drawn) { SketchPad({}, sketch = sketch, tidy = false, color = Color(0xFF8A5AC2), says = "Paper, if you want to draw it", under = { squares(this, density) }); if (sketch.strokes.isEmpty()) T("Draw it here, if that helps", sans(16.sp, Hue.ink.copy(alpha = 0.72f)), Modifier.align(Alignment.Center).clearAndSetSemantics {}) } else when (q) { is NameRoot -> RootFig(q, g, k); is CornerKind -> SticksFig(q, g, k); is BoxThrough -> BoxFig(q, g, k); is LightLeft -> LightFig(q.a.toDouble(), q.b.toDouble(), "${q.a}", "${q.b}", "${q.a + q.b}", "${q.a * q.a}", "${q.b * q.b}", g, k); is LightLetters -> LightFig(3.0, 4.4, "a", "b", "a + b", "a²", "b²", g, k); else -> TriFig(q, lie, g, k, ::say) } } }
/** Squared paper, faint. */
private fun squares(s: DrawScope, d: Float) = with(s) { var x = 0f; val c = Color(0xFF6FA7C7).copy(alpha = 0.20f); while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), d); x += 24 * d }; var y = 0f; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), d); y += 24 * d } }

/** Every question about one triangle with trays on its sides. */
@Composable
private fun BoxWithConstraintsScope.TriFig(q: Q, lie: Lie, g: String?, k: Float, onSay: (String) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val ps = lie.ps; val (v, p, r) = ps; val e = ease(k)
    val trays = remember { if (q is LongSide || q is OffSquare || q is Roof) emptyList() else listOf(squareOn(v, p, r), squareOn(v, r, p), squareOn(p, r, v)) }; val always = q is ThirdSquare
    val more = remember { when { q is LongSide && q.inside == LongSide.Inside.BOX -> listOf(p + r - v); q is LongSide && q.inside == LongSide.Inside.ROOF || q is Roof -> listOf(v - (p - v)); else -> emptyList() } }
    val ghost = remember { if (q is OffSquare) spin(p, v, if (angle(p, v, spin(r, v, 0.0)) > 0 && ((p - v) cross (r - v)) > 0) q.deg - 90.0 else 90.0 - q.deg) else null }
    val near = remember { Span.of(ps + more) }; val far = remember { Span.of(ps + more + trays.flatten() + listOfNotNull(ghost)) }; val s = (1 - lie.small) / 2 * (1 - e) // Drawn small only while it is a question: the answer comes with room for its numbers.
    val plot = Plot(Rect(48 * d, 30 * d, w - 48 * d, h - 30 * d).let { Rect(it.left + it.width * s, it.top + it.height * s, it.right - it.width * s, it.bottom - it.height * s) }.let { a -> if (trays.isEmpty()) a else { val side = if (always) 16 * d else 34 * d; val b = Rect(side, 14 * d, w - side, h - 14 * d); val t = if (always) 1f else e; Rect(mix(a.left, b.left, t), mix(a.top, b.top, t), mix(a.right, b.right, t), mix(a.bottom, b.bottom, t)) } }, if (always) far else mix(near, far, e.toDouble()))
    val lines = listOf(v to p, v to r, p to r); val m = centroid(ps); val said = g != null
    val tags: List<String> = when (q) { is ThirdLong -> listOf("${q.a}", "${q.b}", if (said) q.answer else "?"); is ThirdShort -> listOf("${q.a}", if (said) q.answer else "?", "${q.c}"); is OffSquare -> listOf("${q.a}", "${q.b}", if (said) "≈ ${num(q.across)}" else "?"); is Roof -> listOf(if (said) "${q.base / 2}" else "", if (said) q.answer else "?", "${q.s}"); else -> listOf("", "", "") }
    val holds: List<String> = when (q) { is ThirdSquare -> q.holds.let { t -> listOf(t.first, t.second, t.third).mapIndexed { i, n -> if (!said && n == q.missing && i == (if (q.small) 1 else 2)) "?" else "$n" } }; is ThirdLong -> listOf("${q.a * q.a}", "${q.b * q.b}", "${q.a * q.a + q.b * q.b}"); is ThirdShort -> listOf("${q.a * q.a}", "${q.c * q.c - q.a * q.a}", "${q.c * q.c}"); else -> listOf("", "", "") }
    val wide = listOf(v far p, v far r, p far r); val unit = if (q is NumberQ && q.unit.isNotEmpty()) " ${q.unit}" else ""
    val says = when (q) { is LongSide -> "A triangle ${q.letters.toList().sorted().joinToString("")}. The square mark is at ${q.letters[0]}."; is ThirdSquare -> "Three trays round a triangle with a square corner. They hold ${holds[0]}, ${holds[1]}, and the one facing the corner ${holds[2]}."; is OffSquare -> "A triangle. Sides ${q.a} and ${q.b} meet at a corner of ${q.deg}°."; is Roof -> "A triangle with two equal sides, ${q.s} each, on a base of ${q.base}."; else -> "A triangle with a square corner. The two sides at it: ${tags[0]} and ${tags[1]}. The side facing it: ${tags[2]}." }.replace("?", "not known")
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = says }.stroke(q to said, onDown = { q is LongSide && !said }, onUp = { at, t -> if (t && q is LongSide) { val z = plot.back(at); val i = (0..2).minBy { gapToPiece(z, lines[it].first, lines[it].second) }; if (gapToPiece(z, lines[i].first, lines[i].second) * plot.scale < 44 * d) onSay(q.sides[i]) } })) { val u = d
        if (always || said && trays.isNotEmpty()) for ((i, s2) in Side.entries.withIndex()) { val missing = holds[i] == "?" || always && said && (if ((q as ThirdSquare).small) i == 1 else i == 2); tray(plot, trays[i], s2, path, u, if (holds[i] == "?") 0f else if (missing) e else if (always) 1f else e, wide[i], faint = if (always) 1f else e.coerceAtLeast(0.01f)) }
        if (more.isNotEmpty()) { val o = more[0]; path.trace(plot, if (q is LongSide && q.inside == LongSide.Inside.BOX) listOf(v, p, o, r) else listOf(p, r, o)); drawPath(path, Color(0xFFE9DFC9)); drawPath(path, PLAIN, style = Stroke(3 * u)) }
        path.trace(plot, ps); drawPath(path, if (q is LongSide) Color(0xFFFFD978) else if (q is Roof) Hue.cLight.copy(alpha = 0.5f * e) else Color(0xFFFFF0C2))
        if (ghost != null && said) { drawLine(Hue.cRim.copy(alpha = e), plot.at(ghost), plot.at(r), 3 * u, pathEffect = dash(u)); drawLine(Side.A.rim.copy(alpha = 0.6f * e), plot.at(v), plot.at(ghost), 3 * u, pathEffect = dash(u)) }
        for ((i, l) in lines.withIndex()) { if (q is Roof && i == 0) continue; val hit = q is LongSide && said && q.sides[i] == g; val truth = q is LongSide && said && i == 2; val c = if (q is LongSide) (if (truth) Hue.cRim else if (hit) Hue.bRim else PLAIN) else if (said) lerp(PLAIN, Side.entries[i].rim, e) else PLAIN
            if (tags[i] == "?" || q is OffSquare && i == 2 && !said) { drawLine(Color(0xFF9347DD), plot.at(l.first), plot.at(l.second), 4 * u, StrokeCap.Round, dash(u, 9f, 9f)) } else stick(plot.at(l.first), plot.at(l.second), c, u, if (truth) 10f else 7f) }
        if (q is OffSquare) { val rr = 26 * u; val a0 = (p - v).dir; val a1 = (r - v).dir; val sweep = ((a1 - a0 + 540).mod(360.0) - 180).toFloat(); val c = plot.at(v); drawArc(Hue.deep.copy(alpha = 0.25f), -a0.toFloat(), -sweep, true, c - Offset(rr, rr), Size(2 * rr, 2 * rr)); drawArc(Hue.deep, -a0.toFloat(), -sweep, false, c - Offset(rr, rr), Size(2 * rr, 2 * rr), style = Stroke(2.4f * u)); val b = unit(plot.at(m) - c); label(set, "${q.deg}°", c - b * (24 * u), u, Hue.deep) }
        else if (q !is Roof || said) squareMark(plot.at(v), plot.at(p), plot.at(r), u, Hue.ink, 17f)
        if (q is LongSide) for ((i, x) in q.letters.withIndex()) { val c = plot.at(ps[i]); val out = if (more.isNotEmpty() && q.inside == LongSide.Inside.BOX) unit(c - plot.at(mid(p, r))) else unit(c - plot.at(m)); label(set, "$x", c + out * (20 * u), u, Hue.ink, null, 20f) }
        if (q is Roof) { val bottom = plot.at(p); val o = plot.at(more[0]); label(set, if (said) "${q.base / 2}" else "${q.base}", if (said) (plot.at(v) + bottom) / 2f + Offset(0f, 20 * u) else plot.at(v) + Offset(0f, 20 * u), u, Hue.a); beside(set, plot, p, r, v, "${q.s}", u, Hue.c); beside(set, plot, more[0], r, v, "${q.s}", u, Hue.c); label(set, tags[1], mix(plot.at(v), plot.at(r), 0.45f) + Offset(if (bottom.x > o.x) 26 * u else -26 * u, 0f), u, if (said) Hue.b else Color(0xFF7A35C4)) }
        else if (q is OffSquare && said && ghost != null) { // Four sides and two numbers for the far one: each number goes where it keeps clear of the rest.
            val o = listOf(v to p, v to r, p to r, v to ghost, ghost to r).map { plot.at(it.first) to plot.at(it.second) }; fun put(i: Int, text: String, size: Float, ink: Color, paper: Color, more: List<Pair<Offset, Offset>> = emptyList()): Rect { val b = set.set(text, display(size.sp, ink)); val bw = b.w + 14 * u; val bh = b.h + 10 * u; val c = clearest(o[i].first, o[i].second, bw, bh, 6 * u, o.filterIndexed { j, _ -> j != i } + more, this.size); label(set, text, c, u, ink, paper, size); return Rect(c.x - bw / 2, c.y - bh / 2, c.x + bw / 2, c.y + bh / 2) }
            fun edges(b: Rect) = listOf(b.topLeft to b.bottomRight, b.topRight to b.bottomLeft, b.topLeft to b.topRight, b.bottomLeft to b.bottomRight, b.topLeft to b.bottomLeft, b.topRight to b.bottomRight)
            // The arc of the corner and its number are in the way too.
            val turn = plot.at(v); val into = unit(plot.at(m) - turn); val said2 = set.set("${q.deg}°", display(17.sp, Hue.deep)); val at = turn - into * (24 * u); val arc = edges(Rect(at.x - said2.w / 2 - 7 * u, at.y - said2.h / 2 - 5 * u, at.x + said2.w / 2 + 7 * u, at.y + said2.h / 2 + 5 * u)) + (turn to turn + into * (28 * u))
            val far1 = put(2, tags[2], 16f, Hue.c, Color.White, arc); val far2 = put(4, "${q.root}", 15f, Hue.c, Color(0xFFFFF1CF), arc + edges(far1)); val a1 = put(0, tags[0], 18f, Hue.a, Color.White, arc + edges(far1) + edges(far2)); put(1, tags[1], 18f, Hue.b, Color.White, arc + edges(far1) + edges(far2) + edges(a1)) }
        else for ((i, l) in lines.withIndex()) if (tags[i].isNotEmpty()) { val ink = if (tags[i] == "?") Color(0xFF7A35C4) else if (said) Side.entries[i].ink else Hue.ink; val txt = tags[i] + if (tags[i] == "?") "" else unit; if (said && trays.isNotEmpty()) label(set, txt, plot.at(mid(trays[i][2], trays[i][3])), u, ink, Color.White, 15f) else beside(set, plot, l.first, l.second, if (ghost != null && said && i == 2) ghost else m, txt, u, ink, size = 19f) }
        // In a tray too small for two numbers only its side is written; what it holds stands in the sum below.
        if (trays.isNotEmpty() && (always || said)) for (i in 0..2) if (always || plot.px(wide[i]) > 50 * u) label(set, holds[i], plot.at(mix(centroid(trays[i]), mid(lines[i].first, lines[i].second), if (always) 0.0 else 0.22)), u, Side.entries[i].ink, Color.White.copy(alpha = if (always) 0.94f else 0.94f * e), if (holds[i] == "?") 24f else 18f) }
    if (q is LongSide && !said) for (i in 0..2) QuietSpot("Side ${q.sides[i]}", plot.at(mid(lines[i].first, lines[i].second))) { onSay(q.sides[i]) } }

/** A tray and what it holds. Afterwards its ruler shows its hands, and beside it the width that was said. */
@Composable
private fun BoxWithConstraintsScope.RootFig(q: NameRoot, g: String?, k: Float) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val e = ease(k); val t = q.true_; val said = (g?.let(::read) ?: 0.0).coerceIn(0.0, 6 * t); val most = max(t, said)
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = "A square tray, full. It holds ${q.n} ladles." + if (g != null) " It is about ${num(t)} hands wide." else "" }) { val u = d; val room = min(w - 56 * u, h - 62 * u); val hand = room / mix(t.toFloat(), most.toFloat(), e); val wide = hand * t.toFloat(); val o = Offset((w - hand * mix(t.toFloat(), most.toFloat(), e)) / 2, h - 18 * u)
        fun sq(s: Float) = listOf(o, o + Offset(s, 0f), o + Offset(s, -s), o + Offset(0f, -s))
            if (said > t * 1.02) { path.trace(sq(hand * said.toFloat())); drawPath(path, Color(0xFF9347DD).copy(alpha = 0.10f * e)); drawPath(path, Color(0xFF9347DD).copy(alpha = e), style = Stroke(2.4f * u, pathEffect = dash(u))) }
        val plot = Plot(Rect(o.x, o.y - wide, o.x + wide, o.y), Span(P(0, 0), P(t, t))); tray(plot, listOf(P(0, 0), P(t, 0.0), P(t, t), P(0.0, t)), Side.C, path, u, 1f, if (g != null) t else 0.0)
        if (said in 0.2..t * 0.98) { path.trace(sq(hand * said.toFloat())); drawPath(path, Color(0xFF9347DD).copy(alpha = e), style = Stroke(3 * u, pathEffect = dash(u))) }
        label(set, "${q.n}", Offset(o.x + wide / 2, o.y - wide / 2), u, Hue.c, Color.White.copy(alpha = 0.94f), 26f); val top = o.y - wide - 20 * u
        if (g == null) { drawLine(Color(0xFF7A35C4), Offset(o.x, top), Offset(o.x + wide, top), 2.4f * u); for (x in listOf(o.x, o.x + wide)) drawLine(Color(0xFF7A35C4), Offset(x, top - 6 * u), Offset(x, top + 6 * u), 2.4f * u); label(set, "?", Offset(o.x + wide / 2, top), u, Color(0xFF7A35C4), Color.White, 22f) }
        else { val n = floor(t + 1e-9).toInt(); val every = if (hand > 20 * u) 1 else if (hand > 9 * u) 2 else 5; for (i in 0..n) { val x = o.x + i * hand; drawLine(Hue.ink, Offset(x, top + 12 * u), Offset(x, top + 3 * u), 1.6f * u); if (i % every == 0 && (i < n || t - n < 0.01 || hand * (t - n) > 0) && i > 0) geo(set, "$i", Offset(x, top - 6 * u), display(14.sp, Hue.ink)) }
            if (said > t * 1.02) label(set, num(said, 1), o + Offset(hand * said.toFloat() - 24 * u, -hand * said.toFloat() + 16 * u), u, Color(0xFF7A35C4)) } } }

/** Three sticks lie in rows; then they are laid end to end on the longest and swung until they meet, or cannot. */
@Composable
internal fun BoxWithConstraintsScope.SticksFig(q: CornerKind, g: String?, k: Float, light: Boolean = false) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }
    // The turn of the two shorter ones above the longest: a from its left end, b from its right.
    val never = q.a + q.b <= q.c + 1e-9; val ta = if (never) 0.0 else Trio.corner(q.a, q.c, q.b); val tb = if (never) 0.0 else Trio.corner(q.b, q.c, q.a); val high = if (never) 0.0 else q.a * sin(ta * PI / 180); val rows = listOf(q.x, q.y, q.z)
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = "Three sticks: ${rows.joinToString(", ") { num(it) }}." + if (g != null) " Their widest corner is: ${q.answer}." else "" }) { val u = d; val s = min((w - 44 * u) / q.c.toFloat(), (h - 90 * u) / max(high, 0.1).toFloat()); val now = mix((w - 44 * u) / q.c.toFloat(), s, ease(part(k, 0f, 0.35f)))
        val lay = ease(part(k, 0f, 0.35f)); val up = ease(part(k, 0.35f, 1f)); val y0 = h / 2 + (high * s / 2).toFloat() * lay; val cx = w / 2; val c2 = (q.c * now / 2).toFloat(); val l = Offset(cx - c2, y0); val r = Offset(cx + c2, y0); fun row(n: Double, taken: Int): Offset { var i = 0; var seen = 0; for (j in 0..2) if (rows[j] == n) { if (seen == taken) { i = j; break }; seen++ }; return Offset(cx - (n * now / 2).toFloat(), h / 2 + (i - 1) * 62 * u) }
        val pa = mix(row(q.a, 0), l, lay); val pb = mix(row(q.b, if (q.a == q.b) 1 else 0), r - Offset((q.b * now).toFloat(), 0f), lay); val pc = mix(row(q.c, if (q.b == q.c) 1 else 0), l, lay)
        val ea = pa + Offset((q.a * now * cos(ta * up * PI / 180)).toFloat(), -(q.a * now * sin(ta * up * PI / 180)).toFloat()); val rb = pb + Offset((q.b * now).toFloat(), 0f); val eb = rb + Offset(-(q.b * now * cos(tb * up * PI / 180)).toFloat(), -(q.b * now * sin(tb * up * PI / 180)).toFloat()); val cols = if (g == null) List(3) { Color(0xFFC98A4B) } else Side.entries.map { it.rim }; val lift = if (never) 11 * u * lay else 0f
        if (k >= 1f && !never) { path.trace(listOf(pc, r, ea)); drawPath(path, Color(0xFFFFE9B0)); val f = Block.into(P(l.x, -l.y), P(ea.x, -ea.y), P(r.x, -r.y), min(34.0 * u, 0.4 * q.a * now)); block(f.corners.map { Offset(it.x.toFloat(), -it.y.toFloat()) }, path, u, f.fits) }
        stick(pc, pc + Offset((q.c * now).toFloat(), 0f), cols[2], u, 10f); stick(pa - Offset(0f, lift), ea - Offset(0f, lift), cols[0], u, 10f); stick(eb - Offset(0f, lift), rb - Offset(0f, lift), cols[1], u, 10f)
        val ink = if (light) null else Color.White; fun tag(a: Offset, b: Offset, n: Double, i: Int, below: Boolean) { val m = (a + b) / 2f; val e = unit(b - a); var o = Offset(-e.y, e.x); if (below != (o.y > 0)) o = -o; label(set, num(n), m + o * (22 * u), u, if (g == null) Hue.ink else Side.entries[i].ink, ink ?: Color.White) }
        tag(pa, ea, q.a, 0, false); tag(eb, rb, q.b, 1, false); tag(pc, pc + Offset((q.c * now).toFloat(), 0f), q.c, 2, lay > 0.5f); if (k >= 1f) pin(l, u, 5f).also { pin(r, u, 5f); if (!never) pin(ea, u, 5f) } } }

/** A box seen from the front and a little from the side, with the stick through it. */
@Composable
private fun BoxWithConstraintsScope.BoxFig(q: BoxThrough, g: String?, k: Float) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val e = ease(k); fun at(x: Int, y: Int, z: Int) = P(x * q.l + y * q.w * 0.42, z * q.h + y * q.w * 0.30)
    val all = remember { (0..7).map { at(it and 1, (it shr 1) and 1, (it shr 2) and 1) } }; val plot = remember(w, h) { Plot(Rect(46 * d, 26 * d, w - 46 * d, h - 40 * d), Span.of(all)) }
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = "A box ${q.l} long, ${q.w} wide and ${q.h} high, with a stick from one bottom corner to the far top corner." }) { val u = d; fun o(x: Int, y: Int, z: Int) = plot.at(at(x, y, z))
        fun face(c: Color, p: List<Offset>) { path.trace(p); drawPath(path, c) }
        face(Color(0xFFEFE2C8), listOf(o(0, 0, 0), o(1, 0, 0), o(1, 1, 0), o(0, 1, 0))); face(Color(0xFFF8EFD9), listOf(o(0, 1, 0), o(1, 1, 0), o(1, 1, 1), o(0, 1, 1))); for ((a, b) in listOf(o(0, 1, 0) to o(0, 0, 0), o(0, 1, 0) to o(1, 1, 0), o(0, 1, 0) to o(0, 1, 1))) drawLine(PLAIN.copy(alpha = 0.55f), a, b, 2 * u, pathEffect = dash(u))
        if (g != null) { face(Hue.cLight.copy(alpha = 0.45f * e), listOf(o(0, 0, 0), o(1, 1, 0), o(1, 1, 1))); drawLine(Hue.aRim.copy(alpha = e), o(0, 0, 0), o(1, 1, 0), 5 * u, StrokeCap.Round); drawLine(Hue.bRim.copy(alpha = e), o(1, 1, 0), o(1, 1, 1), 5 * u, StrokeCap.Round); squareMark(o(1, 1, 0), o(0, 0, 0), o(1, 1, 1), u, Hue.ink) }
        stick(o(0, 0, 0), o(1, 1, 1), if (g == null) Color(0xFF9347DD) else Hue.cRim, u, 7f); for ((a, b) in listOf(o(0, 0, 0) to o(1, 0, 0), o(1, 0, 0) to o(1, 0, 1), o(1, 0, 1) to o(0, 0, 1), o(0, 0, 1) to o(0, 0, 0), o(1, 0, 0) to o(1, 1, 0), o(1, 1, 0) to o(1, 1, 1), o(1, 1, 1) to o(1, 0, 1), o(1, 1, 1) to o(0, 1, 1), o(0, 1, 1) to o(0, 0, 1))) drawLine(PLAIN, a, b, 3 * u, StrokeCap.Round)
        label(set, "${q.l}", (o(0, 0, 0) + o(1, 0, 0)) / 2f + Offset(0f, 20 * u), u, Hue.ink); label(set, "${q.w}", (o(1, 0, 0) + o(1, 1, 0)) / 2f + Offset(20 * u, 14 * u), u, Hue.ink); label(set, "${q.h}", (o(0, 0, 0) + o(0, 0, 1)) / 2f - Offset(24 * u, 0f), u, Hue.ink); if (g != null) label(set, "√${q.floor}", mix(o(0, 0, 0), o(1, 1, 0), 0.62f) + Offset(0f, 16 * u), u, Hue.a, size = 15f); label(set, if (g == null) "?" else q.answer, mix(o(0, 0, 0), o(1, 1, 1), 0.42f) - Offset(0f, 24 * u), u, if (g == null) Color(0xFF7A35C4) else Hue.c, size = 19f) } }

/** The four shutters as they lie; afterwards they slide together. */
@Composable
private fun BoxWithConstraintsScope.LightFig(a: Double, b: Double, ta: String, tb: String, tw: String, qa: String, qb: String, g: String?, k: Float) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val clip = remember { Path() }; val s = remember { Shutters(a, b) }; val plot = remember(w, h) { Plot(Rect(40 * d, 34 * d, w - 40 * d, h - 40 * d), Span(P(0, 0), P(s.w, s.w))) }
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = "A square opening $tw wide. Four equal shutters, $ta by $tb, fill its corners." }) { val u = d; val o = plot.at(P(0.0, s.w)); val side = plot.px(s.w); drawRoundRect(Color(0xFF3A2867), o - Offset(9 * u, 9 * u), Size(side + 18 * u, side + 18 * u), CornerRadius(6 * u)); drawRect(SKY[1], o, Size(side, side))
        val t = floatArrayOf(ease(part(k, 0f, 0.4f)), ease(part(k, 0.4f, 0.7f)), ease(part(k, 0.7f, 1f)), 0f); for (i in intArrayOf(3, 1, 2, 0)) shutter(plot, s.at(i, t[i].toDouble()), path, clip, u, false)
        val y = plot.at(P.O).y + 24 * u; if (g == null) { label(set, ta, Offset(plot.at(P(a / 2, 0.0)).x, y), u, Hue.a); label(set, tb, Offset(plot.at(P(a + b / 2, 0.0)).x, y), u, Hue.b); label(set, "?", plot.at(centroid(s.tilted)), u, Color(0xFF7A35C4), size = 26f) } else if (k >= 1f) { label(set, qa, plot.at(centroid(s.small)), u, Hue.a); label(set, qb, plot.at(centroid(s.big)), u, Hue.b) }
        label(set, tw, Offset(o.x + side / 2, o.y - 21 * u), u, Hue.ink) } }
