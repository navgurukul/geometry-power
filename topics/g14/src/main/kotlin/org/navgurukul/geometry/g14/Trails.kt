package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

// "Draw where it will go": things at home seen from above, two red marks on each. Draw both trails, then let the thing draw its own.

private val WOOD = Color(0xFFEFC6A2); private val WOOD2 = Color(0xFFE3B189); private val EDGE_INK = Color(0xFF5B2B22); private val MARK = Color(0xFFD3231B); private val TRUE = Color(0xFF00756A)

/** How much a trail bends, and to which side: how far it swings off the straight line between its ends, as a part of that line. To the left is above 0. */
internal fun bend(ps: List<P>): Double { val a = ps.first(); val v = ps.last() - a; if (v.len < 0.5) return 0.0; val n = v.left.unit; return ps.map { (it - a) dot n }.maxBy { abs(it) } / v.len }
/** What two drawn trails say about how a thing with these [truth] trails moves: twins that run straight say a slide; trails that bend or lean the right way and grow with the way out say a spin. */
internal fun heard(drawn: List<List<P>>, truth: List<List<P>>): String { val v = drawn.map { it.last() - it.first() }; val b = drawn.map(::bend)
    if ((v[0] far v[1]) < 0.22 * max(v[0].len, v[1].len) && b.all { abs(it) < 0.16 }) return WhichMove.SLIDE
    val like = (0..1).all { j -> val w = truth[j].last() - truth[j].first(); abs(short(v[j].dir - w.dir)) < 35 && abs(b[j] - bend(truth[j])) < 0.24 }; return if (bend(truth[0]).let { abs(it) > 0.1 } && like && v[1].len > 1.2 * v[0].len) WhichMove.SPIN else WhichMove.NEITHER }
/** A trail in words, for screen readers. */
internal fun sayTrail(ps: List<P>): String { fun way(d: Double) = listOf("right", "up and right", "up", "up and left", "left", "down and left", "down", "down and right")[kotlin.math.round(org.navgurukul.geometry.core.geo.norm(d) / 45).toInt() % 8]
    val d = (ps.last() - ps.first()).dir; val b = bend(ps); return if (abs(b) < 0.05) "goes ${way(d)}, straight" else "goes ${way(d)}, swinging out to the ${way(d + if (b > 0) 90 else -90)}" }
/** Drawn as it goes: it ends about where the true trail ends, and bends as that one does. [slack] is how far off its end may be. */
internal fun fits(drawn: List<P>, truth: List<P>, slack: Double) = drawn.size > 1 && (drawn.last() far truth.last()) < slack && abs(bend(drawn) - bend(truth)) < 0.13

/** Something that opens, slides or swings. [move] is all of it, [marks] sit on it when it is shut. */
internal class Goer(val name: String, val go: String, val how: String, val still: String, val move: Move, val marks: List<P>, val ground: DrawScope.(Plot) -> Unit, val over: DrawScope.(Plot) -> Unit = {}, val body: DrawScope.(Plot) -> Unit) { val spins = move.centre != null
    fun at(k: Double): Move = move.centre?.let { Move.spin(it, move.turn * k) } ?: Move.slide(move.step * k)
    fun trail(i: Int) = List(25) { at(it / 24.0).apply(marks[i]) }
    /** Three trails to choose from, the true one among them: right, straight when it bends or bent when it is straight, and bent the other way or off to one side. */
    fun three(i: Int): List<List<P>> { val t = trail(i); val a = t.first(); val v = t.last() - a; return if (spins) listOf(t, List(25) { a + (t[1] - a).unit * (v.len * it / 24) }, t.map { p -> Move.flip(a, a + v).apply(p) }) else { val c = a + v / 2.0 + v.left * 0.5; val r = Circle(c, c far a); val from = (a - c).dir; val by = short((t.last() - c).dir - from); listOf(t, List(25) { r.at(from + by * it / 24) }, List(25) { a + Move.spin(P.O, if (v.x > 0) -38.0 else 38.0).apply(v) * (0.85 * it / 24) }) } }
}
private fun DrawScope.slab(plot: Plot, x0: Double, y0: Double, x1: Double, y1: Double, color: Color, r: Double = 0.2, line: Color? = null, w: Float = 1.5f) { val a = plot.at(P(x0, y1)); val s = Size(plot.px(x1 - x0), plot.px(y1 - y0)); val c = CornerRadius(plot.px(r)); drawRoundRect(color, a, s, c); if (line != null) drawRoundRect(line, a, s, c, style = Stroke(w.dp.toPx())) }
private fun DrawScope.planks(plot: Plot) { drawRect(WOOD); val s = plot.seen(androidx.compose.ui.geometry.Rect(Offset.Zero, size)); var y = Math.floor(s.lo.y / 2) * 2; var n = 0; while (y < s.hi.y) { drawLine(WOOD2, Offset(0f, plot.at(P(0, y)).y), Offset(size.width, plot.at(P(0, y)).y), 1.5.dp.toPx()); var x = Math.floor(s.lo.x / 7) * 7 + (n++ % 3) * 2.4; while (x < s.hi.x) { drawLine(WOOD2, plot.at(P(x, y)), plot.at(P(x, y + 2)), 1.5.dp.toPx()); x += 7 }; y += 2 } }
private fun DrawScope.blob(plot: Plot, c: P, r: Double, color: Color) = drawCircle(color, plot.px(r), plot.at(c))
private fun DrawScope.plantTop(plot: Plot, c: P, r: Double) { blob(plot, c + P(0.12, -0.16), r * 1.05, Color(0x33000000)); blob(plot, c, r * 0.72, Color(0xFFB4562F)); blob(plot, c, r * 0.55, Color(0xFF5A3322)); for (i in 0..7) { val d = 45.0 * i + 10; val a = plot.at(c); val b = plot.at(c + P.polar(r * (if (i % 2 == 0) 1.0 else 0.8), d)); drawLine(if (i % 2 == 0) Color(0xFF3F8F4B) else Color(0xFF66AE5B), a, b, plot.px(r * 0.34), StrokeCap.Round) } }

internal fun goers(stage: Stage): List<Goer> { val rng = stage.rng; val farm = stage.scene(Life.BUILD, Life.TRAVEL, Life.FARM, Life.ART, Life.COOKING).life
    val hinge = P(-5.5, -4.5)
    val door = Goer("door", "Open the door", "It opens a quarter turn, into the room.", "the hinge", Move.spin(hinge, 90.0), listOf(P(-2.6, -4.5), P(3.4, -4.5)), ground = { p -> planks(p); drawOval(Color(0xFFD9705F), p.at(P(0.5, 6.4)), Size(p.px(8.0), p.px(5.0))); drawOval(Color(0xFFF2A48F), p.at(P(1.3, 5.9)), Size(p.px(6.4), p.px(4.0)), style = Stroke(2.dp.toPx())); plantTop(p, P(-7.6, 6.8), 1.5)
        val s = p.seen(androidx.compose.ui.geometry.Rect(Offset.Zero, size)); slab(p, s.lo.x - 1, s.lo.y - 1, s.hi.x + 1, -5.4, Color(0xFFF9E3CF), 0.0); slab(p, s.lo.x - 1, -5.4, -5.9, -3.9, EDGE_INK, 0.0); slab(p, 4.4, -5.4, s.hi.x + 1, -3.9, EDGE_INK, 0.0) },
        over = { p -> blob(p, hinge, 0.42, Hue.brass); blob(p, hinge, 0.16, EDGE_INK) }) { p -> slab(p, -5.4, -4.95, 4.2, -4.05, Color(0xFFFFF6E8), 0.2, EDGE_INK, 2f); slab(p, 2.9, -4.05, 3.9, -3.7, Hue.brass, 0.1); slab(p, 2.9, -5.3, 3.9, -4.95, Hue.brass, 0.1) }
    val drawer = Goer("drawer", "Pull it out", "The drawer comes all the way out.", "", Move.slide(P(0.0, -7.0)), listOf(P(-4.6, 0.5), P(4.0, 0.5)), ground = { p -> planks(p); slab(p, -7.2, 1.0, 7.4, 8.6, Color(0x33000000), 0.3) },
        over = { p -> slab(p, -7.0, 1.3, 7.0, 8.8, Color(0xFFB9573A), 0.4, EDGE_INK, 2f); slab(p, -6.4, 1.9, 6.4, 8.2, Color(0xFFCB6A49), 0.3); plantTop(p, P(4.2, 5.6), 1.5); slab(p, -5.0, 3.6, -1.0, 6.6, Color(0xFFFFF3DE), 0.1, EDGE_INK); slab(p, -4.5, 4.1, -1.5, 6.1, Color(0xFF8FC7C0), 0.1) }) { p -> slab(p, -5.9, 0.6, 5.9, 8.4, Color(0xFFFFE8CC), 0.2, EDGE_INK, 2f); for (i in 0..4) { slab(p, -5.2 + 2.2 * i, 1.4, -3.5 + 2.2 * i, 6.5, listOf(Color(0xFF8FC7C0), Color(0xFFF2A48F), Color(0xFFFFFFFF), Color(0xFFE9C46A), Color(0xFFB7C9E8))[i], 0.5, EDGE_INK.copy(alpha = 0.5f)) }
            slab(p, -6.5, -0.1, 6.5, 1.0, Color(0xFFE08A5E), 0.25, EDGE_INK, 2f); slab(p, -1.1, -0.6, 1.1, -0.1, Hue.brass, 0.2, EDGE_INK) }
    val post = P(0.0, -6.0); val wiper = Goer("wiper", "Switch it on", "The wiper sweeps across the glass.", "its bolt", Move.spin(post, -106.0), listOf(post + P.polar(4.2, 143.0), post + P.polar(8.7, 143.0)), ground = { p -> drawRect(Color(0xFFE77F5F)); val q = listOf(P(-9.6, -6.6), P(-7.8, 7.0), P(7.8, 7.0), P(9.6, -6.6)).map(p::at); val g = Path().apply { moveTo(q[0].x, q[0].y); lineTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y); close() }; drawPath(g, Color(0xFFD9EFF2)); drawPath(g, Color(0xFF42241F), style = Stroke(p.px(0.7), join = StrokeJoin.Round))
        for (i in 0..13) blob(p, P(-7.0 + (i * 37 % 140) / 10.0, -3.0 + (i * 53 % 90) / 10.0), 0.16 + (i % 3) * 0.05, Color(0xFF9CCBD6)); slab(p, -10.0, -9.6, 10.0, -6.9, Color(0xFFD96C4C), 0.6) }, over = { p -> blob(p, post, 0.75, EDGE_INK); blob(p, post, 0.35, Hue.brass) }) { p -> val a = p.at(post); drawLine(EDGE_INK, a, p.at(post + P.polar(6.4, 143.0)), p.px(0.55), StrokeCap.Round); drawLine(Color(0xFF2B1512), p.at(post + P.polar(3.2, 143.0)), p.at(post + P.polar(9.6, 143.0)), p.px(0.42), StrokeCap.Round); drawLine(Color(0xFFFFFFFF), p.at(post + P.polar(3.4, 141.2)), p.at(post + P.polar(9.6, 142.2)), p.px(0.12), StrokeCap.Round) }
    val well = P(-1.0, -5.5); val arm = Goer("watering arm", "Let it walk", "The arm walks round its fixed end.", "the well", Move.spin(well, 115.0), listOf(well + P.polar(4.4, 12.0), well + P.polar(8.6, 12.0)), ground = { p -> drawRect(Color(0xFFE9C08F)); blob(p, well, 10.6, Color(0xFFA9C66B)); for (i in 1..9) drawCircle(Color(0xFF8CB052), p.px(1.1 * i), p.at(well), style = Stroke(p.px(0.28))) }, over = { p -> blob(p, well, 0.9, Color(0xFF6B7F8C)); blob(p, well, 0.5, Color(0xFFCFE6F2)) }) { p -> val a = p.at(well); drawLine(Color(0xFF3F5866), a, p.at(well + P.polar(10.2, 12.0)), p.px(0.4), StrokeCap.Round); for (r in listOf(2.6, 6.4, 9.8)) { val c = well + P.polar(r, 12.0); val d = P.polar(0.9, 102.0); drawLine(Color(0xFF2C2A26), p.at(c - d), p.at(c + d), p.px(0.42), StrokeCap.Round) }
        for (i in 1..12) blob(p, well + P.polar(0.8 * i, 12.0 - 5.0 / i), 0.13, Color(0xFF4A90C2)) }
    val train = Goer("train door", "Open the doors", "The door moves aside along the train.", "", Move.slide(P(-7.0, 0.0)), listOf(P(0.6, 5.0), P(4.4, -2.4)), ground = { p -> drawRect(Color(0xFFF6DCC6)); val s = p.seen(androidx.compose.ui.geometry.Rect(Offset.Zero, size)); slab(p, s.lo.x - 1, -8.0, s.hi.x + 1, 8.2, Color(0xFFE9EEF0), 0.0); slab(p, s.lo.x - 1, -5.0, s.hi.x + 1, -3.6, Color(0xFFD96C4C), 0.0); slab(p, 0.0, -7.6, 6.2, 7.2, Color(0xFF4A2B26), 0.3); slab(p, 0.6, -7.6, 5.6, -6.7, Color(0xFFE9C46A), 0.0); slab(p, 7.4, 0.6, s.hi.x + 1, 6.0, Color(0xFF8FC7D4), 0.6, EDGE_INK, 2f); slab(p, -9.6, 0.6, -7.6, 6.0, Color(0xFF8FC7D4), 0.6, EDGE_INK, 2f); slab(p, s.lo.x - 1, s.lo.y - 1, s.hi.x + 1, -8.0, Color(0xFFB98E72), 0.0) }) { p -> slab(p, 0.0, -7.6, 6.2, 7.2, Color(0xFFF7FAFB), 0.4, EDGE_INK, 2f); slab(p, 1.2, 0.6, 5.0, 6.0, Color(0xFFA9DBE5), 0.6, EDGE_INK, 1.5f); slab(p, 0.0, -5.0, 6.2, -3.6, Color(0xFFD96C4C), 0.0); slab(p, 4.9, -2.6, 5.3, -0.4, EDGE_INK, 0.2) }
    val by = P(7.5, 4.5); val block = Goer("printing block", "Print the next one", "It goes to the empty frame, same way up.", "", Move.slide(by), listOf(P(-6.6, -5.8), P(-2.4, -0.9)), ground = { p -> drawRect(Color(0xFFF6DCC6)); slab(p, -9.6, -8.6, 9.6, 8.6, Color(0xFFFFFAF0), 0.2, Color(0xFFD9B79A)); stamp(p, P(-4.5, -3.4), Color(0xFF2F6F9F).copy(alpha = 0.9f)); val a = p.at(P(-7.2 + by.x, -0.3 + by.y)); drawRoundRect(EDGE_INK.copy(alpha = 0.5f), a, Size(p.px(5.4), p.px(6.2)), CornerRadius(p.px(0.4)), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))) }) { p -> slab(p, -7.05, -6.7, -1.65, -0.5, Color(0x33000000), 0.4); slab(p, -7.2, -6.5, -1.8, -0.3, Color(0xFFC98A56), 0.4, EDGE_INK, 2f); slab(p, -5.4, -4.6, -3.6, -2.2, Color(0xFFE0A874), 0.8, EDGE_INK, 1.5f) }
    val spin2 = if (farm == Life.FARM || farm != Life.TRAVEL && rng.nextBoolean()) arm else wiper; val slide2 = if (farm == Life.ART || farm != Life.TRAVEL && rng.nextBoolean()) block else train
    return if (stage.depth <= 1) listOf(door, drawer, spin2, slide2) else listOf(slide2, spin2) }
private fun DrawScope.stamp(p: Plot, c: P, color: Color) { for (i in 0..5) { val d = P.polar(1.35, 60.0 * i + 30); drawCircle(color, p.px(0.62), p.at(c + d)) }; drawCircle(color, p.px(0.6), p.at(c)); val s = p.at(c - P(0, 0.6)); drawLine(color, s, p.at(c - P(0.4, 2.6)), p.px(0.3), StrokeCap.Round) }

internal val HOME_SPAN = Span(P(-10.0, -10.0), P(10.0, 10.0))
@Composable internal fun homePlot(area: Size) = remember(area) { Plot(androidx.compose.ui.geometry.Rect(Offset.Zero, area), HOME_SPAN) }

@Composable
internal fun DrawTrail(stage: Stage) { val things = remember { goers(stage) }; var n by remember { mutableIntStateOf(0) }; val back = stage.depth >= 2
    // Who has drawn trails before starts from the trails alone: what held the thing that left them?
    key(n) { val i = if (back) n - 1 else n; if (i < 0) TrailsOnly(stage) { n++ } else if (i < things.size) DrawOne(stage, things[i], i) { n++ } else SortTrails(stage) { stage.done(Keepsake("Slide: every point draws the same trail. Spin: the trails go round one point, and the further out, the longer.", "", if (back) "Two bent trails on a floor, and the one spot that never moved." else "A door and a drawer, each with two red marks that drew their own trails.")) } } }

/** The red crayon. */
internal fun DrawScope.crayon(plot: Plot, ps: List<P>, color: Color = MARK, w: Float = 5f, dash: Boolean = false) { if (ps.size < 2) return; val o = ps.map(plot::at); val p = Path().apply { moveTo(o[0].x, o[0].y); for (i in 1 until o.size) { val m = (o[i - 1] + o[i]) / 2f; quadraticTo(o[i - 1].x, o[i - 1].y, m.x, m.y) }; lineTo(o.last().x, o.last().y) }
    val e = if (dash) PathEffect.dashPathEffect(floatArrayOf(w.dp.toPx() * 1.8f, w.dp.toPx() * 1.8f)) else null; drawPath(p, Color.White.copy(alpha = 0.7f), style = Stroke((w + 3).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(p, color, style = Stroke(w.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = e)) }
private fun DrawScope.badge(set: GeoSetter, c: Offset, text: String, color: Color = MARK, r: Float = 12f, on: Boolean = false) { if (on) drawCircle(color.copy(alpha = 0.3f), (r + 9).dp.toPx(), c); drawCircle(Color.White, (r + 2).dp.toPx(), c); drawCircle(color, r.dp.toPx(), c); geo(set, text, c, sans((r * 1.25f).sp, Color.White, FontWeight.Bold)) }
private fun DrawScope.tip(plot: Plot, ps: List<P>, color: Color) { if (ps.size < 4) return; val b = ps.last(); val a = ps[(ps.size * 0.82).toInt().coerceAtMost(ps.size - 2)]; if ((plot.at(b) - plot.at(a)).getDistance() > 4) arrow(plot, a, b, color, 4.dp) }

@Composable
private fun DrawOne(stage: Stage, g: Goer, index: Int, onNext: () -> Unit) { val t = Hue.home; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val k = rememberEase(0.0, stage.still); var lines by remember { mutableStateOf(listOf<List<P>>(emptyList(), emptyList())) }; var ready by remember { mutableIntStateOf(0) }; var shown by remember { mutableStateOf(false) }; var picking by remember { mutableStateOf(false) }; var chose by remember { mutableStateOf(false) }; val three = remember { List(2) { g.three(it).shuffled(stage.rng) } }
    val i = ready.coerceAtMost(1); val truth = remember { List(2) { g.trail(it) } }
    fun take(ps: List<P>) { chose = true; lines = lines.toMutableList().also { it[i] = ps }; ready++; picking = picking && ready < 2; buzz() }
    fun go() { val c = lines.map { it.last() - it.first() }; val tr = truth.map { it.last() - it.first() }; for (j in 0..1) stage.estimated(Sense.LENGTH, c[j].len, tr[j].len); 
        stage.answered(Told("which-move", if (g.spins) 0.3 else 0.2, if (g.spins) WhichMove.SPIN else WhichMove.SLIDE), heard(lines, truth), guess = 0.3, stage = 1, turned = abs(g.move.turn)); shown = true; k.go(1.0, 1700) { sounds.good() } }
    val end = shown && !k.busy; val fine = (0..1).all { j -> fits(lines[j], truth[j], max(stage.slack(Sense.LENGTH, (truth[j].last() far truth[j].first())), 1.8)) }
    Place(t, if (!shown) (if (ready == 0) "'Draw' the trail that red mark '1' will make." else if (ready == 1) "Now mark '2': the same trail, or 'another'?" else "Both are drawn. Now see if it is so.") else if (!end) "Watch the marks." else if (g.spins) "Both trails bend round '${g.still}', and the outer one is 'longer'." else "The trails are 'twins': every part made the same trip.",
        if (!shown) (if (ready < 2) g.how else "") else if (end) if (fine) (if (chose) "Just as you chose: now pull it yourself." else "You drew it right: now pull it yourself.") else "Yours is red, the true one green: pull it." else "", pad = {
            if (picking && ready < 2) Line { for (j in 0..2) Card("ABC"[j].toString(), Modifier.semantics { contentDescription = "${"ABC"[j]}: ${sayTrail(three[i][j])}" }, size = 20) { take(three[i][j]) } } else if (!shown) Line { if (ready == 2) Card("Draw again") { ready = 0; chose = false; lines = listOf(emptyList(), emptyList()) } else Card("Show me three") { picking = true } }
            Go(t, if (shown) "Next" else g.go, if (shown) end else ready == 2) { if (shown) onNext() else go() } }, low = 113) { area -> val plot = homePlot(area)
        Backdrop { val gr = g.ground; gr(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A ${g.name} with two red marks"; shows(Seen(if (shown) "SHOWN" else "DRAW$ready", plot::at, g, k.v)) }.finger(
            onDown = { if (!shown && ready < 2) { lines = lines.toMutableList().also { l -> l[i] = listOf(g.marks[i]) }; true } else end }, onMove = { o, by -> if (!shown) lines = lines.toMutableList().also { l -> l[i] = l[i] + plot.back(o) } else { val m = g.at(k.v).apply(g.marks[1]); val d = g.at((k.v + 0.01).coerceAtMost(1.0)).apply(g.marks[1]) - g.at((k.v - 0.01).coerceAtLeast(0.0)).apply(g.marks[1]); val step = P(plot.steps(by.x), -plot.steps(by.y)); val whole = truth[1].let { if (g.spins) (g.marks[1] far g.move.centre!!) * abs(g.move.turn) * Math.PI / 180 else g.move.step.len }; if (m != P.O) k.set((k.v + (step dot d.unit) / whole).coerceIn(0.0, 1.0)) } },
            onUp = { _, _ -> if (!shown) { val l = lines[i]; if (l.size < 3 || (l.last() far l.first()) < 1.2) lines = lines.toMutableList().also { it[i] = emptyList() } else { ready++; picking = false; buzz() } } })) { val p = Plot(plot.rect, plot.bounds); val m = g.at(k.v); val b = g.body; val ov = g.over
            moved(p, m) { b(p) }; ov(p)
            if (picking && !shown && ready < 2) for (j in 0..2) { crayon(p, three[i][j], MARK, 3.5f, dash = true); val e = three[i][j][14]; badge(set, p.at(e), "ABC"[j].toString(), Color(0xFF7A3FB8), 11f) }
            for (j in 0..1) { crayon(p, lines[j]); tip(p, lines[j], MARK) }
            if (shown) for (j in 0..1) { val q = truth[j]; val upTo = q.take((k.v * 24).toInt() + 1) + m.apply(g.marks[j]); crayon(p, upTo, TRUE, 6f); if (end && k.v > 0.97) tip(p, q, TRUE); drawCircle(Color.White, 5.dp.toPx(), p.at(g.marks[j])); drawCircle(TRUE, 5.dp.toPx(), p.at(g.marks[j]), style = Stroke(2.dp.toPx())) }
            for (j in 0..1) badge(set, p.at(m.apply(g.marks[j])), "${j + 1}", on = !shown && ready == j) }
        if (!shown && ready < 2) QuietSpot("Mark ${i + 1}", plot.at(g.marks[i])) { picking = true } } }

// ------------------------------------------------------------------------------------------------ two piles

/** Two marks' trails with nothing else. [c] is the still spot, or null when the trails are twins. */
internal class Pair2(val a: List<P>, val b: List<P>, val c: P?) { val twins get() = c == null
    companion object { fun make(kind: Int, rng: Random): Pair2 { val way = if (rng.nextBoolean()) 1 else -1; val f = rng.nextDouble(360.0); val by = way * rng.nextDouble(70.0, 105.0)
        fun arc(c: P, r: Double, from: Double) = List(25) { c + P.polar(r, from + by * it / 24) }
        fun mid(p: Pair2): Pair2 { val s = Span.of(p.a + p.b).mid; return Pair2(p.a.map { it - s }, p.b.map { it - s }, p.c?.minus(s)) }
        return mid(when (kind) { 0 -> { val v = P.polar(8.0, f); val o = v.left.unit * 4.5 + v.unit * 1.5; Pair2(List(25) { v * (it / 24.0) }, List(25) { o + v * (it / 24.0) }, null) }
            1 -> Pair2(arc(P.O, 3.6, f), arc(P.O, 8.4, f + way * rng.nextDouble(0.0, 25.0)), P.O); 2 -> Pair2(arc(P.O, 6.2, f), arc(P.O, 6.2, f + 150), P.O); else -> { val a = arc(P.O, 6.0, f); Pair2(a, a.map { it + P.polar(4.6, f + by / 2) }, null) } }) } } }

@Composable
private fun SortTrails(stage: Stage, onNext: () -> Unit) { val t = Hue.home; val kinds = remember { (if (stage.depth <= 1) listOf(1, 0, 2) else listOf(0, 1, 2, 3)).shuffled(stage.rng) }; var n by remember { mutableIntStateOf(0) }; val cards = remember { kinds.map { Pair2.make(it, stage.rng) } }; var said by remember { mutableStateOf<Boolean?>(null) }; var x by remember { mutableFloatStateOf(0f) }; val k = rememberEase(0.0, stage.still); val sounds = LocalSounds.current; val c = cards[n]
    fun say(twins: Boolean) { if (said != null) return; said = twins; x = 0f; stage.answered(Told("which-move", if (kinds[n] >= 2) 0.5 else 0.3, if (c.twins) WhichMove.SLIDE else WhichMove.SPIN, if (kinds[n] == 3) mapOf(Bug.ROUND to WhichMove.SPIN) else emptyMap()), if (twins) WhichMove.SLIDE else WhichMove.SPIN, guess = 0.5, stage = 2); if (twins == c.twins) sounds.good() else sounds.pop(); k.set(0.0); k.go(1.0, 1100) }
    val ok = said == c.twins; val done = said != null
    Place(t, if (!done) (if (n == 0) "Only the 'trails' are left: twins, or round one spot?" else "And these two: twins, or round one spot?") else if (c.twins) (if (ok) "Yes, one trail fits 'on' the other: a 'slide'." else "Look, one trail fits 'on' the other: a 'slide'.") else if (ok) "Yes, both go round 'one spot': a 'spin'." else if (kinds[n] == 1) "Look, they are not equal. Both go round 'one spot': a 'spin'." else "Look, they go different ways round 'one spot': a 'spin'.",
        if (!done) "Throw the card left or right, or tap a pile." else if (kinds[n] == 3) "It went round a bend without turning." else if (kinds[n] == 2) "Just as long, but not the same way." else "", pad = {
        if (!done) Line { Card("Twin trails", size = 18) { say(true) }; Card("Round one spot", size = 18) { say(false) } } else Go(t, "Next") { if (n < cards.size - 1) { n++; said = null; k.set(0.0) } else onNext() } }, low = 113) { area -> val plot = homePlot(area); val d = LocalDensity.current.density
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A card with two red trails"; shows(Seen("SORT", plot::at, c)) }.finger(onDown = { said == null }, onMove = { _, by -> x += by.x }, onUp = { _, _ -> if (x < -60 * d) say(true) else if (x > 60 * d) say(false) else x = 0f })) { val p = Plot(plot.rect, plot.bounds)
            withTransform({ translate(x, 0f); rotate(x / size.width * 22, Offset(size.width / 2, size.height * 1.2f)) }) { slab(p, -9.0, -9.3, 9.3, 8.9, Color(0x26000000), 0.7); slab(p, -9.2, -9.0, 9.2, 9.2, Color(0xFFFFFCF5), 0.7, Color(0xFFE3BFA2))
                if (done && !c.twins) { val s = c.c!!; val v = k.f; val lo = p.at(P(-9.2, 9.2)); val hi = p.at(P(9.2, -9.0)); clipRect(lo.x, lo.y, hi.x, hi.y) { for (l in listOf(c.a, c.b)) ring(p, Circle(s, (l[0] far s)), TRUE.copy(alpha = 0.55f * v), 2.dp, dash = true) }; drawCircle(TRUE, 7.dp.toPx() * v, p.at(s)) }
                crayon(p, c.a); tip(p, c.a, MARK); crayon(p, c.b); tip(p, c.b, MARK); for (l in listOf(c.a, c.b)) { drawCircle(Color.White, 7.dp.toPx(), p.at(l[0])); drawCircle(MARK, 7.dp.toPx(), p.at(l[0]), style = Stroke(3.dp.toPx())) }
                if (done && c.twins) { val q = c.a.map { it + (c.b[0] - c.a[0]) * k.v }; crayon(p, q, TRUE, 5f); tip(p, q, TRUE) } } } } }

// ------------------------------------------------------------------------------------------------ trails only: where was the still spot?

@Composable
private fun TrailsOnly(stage: Stage, onNext: () -> Unit) { val t = Hue.home; val sounds = LocalSounds.current; val c = remember { val rng = stage.rng; var out: Pair2? = null; repeat(3000) { if (out != null) return@repeat; val o = P(rng.nextInt(-4, 5), rng.nextInt(-4, 5)); val w = if (rng.nextBoolean()) 1 else -1; val by = w * rng.nextDouble(65.0, 95.0); val f = rng.nextDouble(360.0); val g = f + rng.nextDouble(80.0, 200.0); val r = rng.nextDouble(3.4, 5.0); val s = rng.nextDouble(6.0, 8.0)
            val a = List(25) { o + P.polar(r, f + by * it / 24) }; val b = List(25) { o + P.polar(s, g + by * it / 24) }; if ((a + b).all { abs(it.x) < 8.8 && abs(it.y) < 8.6 } && o.len > 2) out = Pair2(a, b, o) }; stage.asked(); out ?: Pair2.make(1, rng) }
    val o = c.c!!; var at by remember { mutableStateOf<P?>(null) }; var state by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; val k = rememberEase(0.0, stage.still); val stuck = tries > 1 && state < 2
    fun near(p: P) = (p far o) < max(1.5, stage.slack(Sense.LENGTH, (c.a[0] far o)) * 0.6)
    fun check() { val p = at!!; val ok = near(p); if (ok) at = o; tries++; if (tries == 1) { stage.estimated(Sense.LENGTH, p far c.a[0], o far c.a[0]); val q = whole(p); val h = whole((c.b.first() + c.b.last()) / 2.0); stage.answered(Told("find-pin", 0.6, say(o), if (h != o) mapOf(Bug.HALF to say(h)) else emptyMap()), if (ok) say(o) else if ((h far p) < 1.2) say(h) else say(if (q == o) p else q), stage = 2) }; state = if (ok) 2 else 1; k.set(0.0); k.go(1.0, 900) { if (ok) sounds.good() } }
    Place(t, when (state) { 0 -> if (stuck) "Tap the 'middle' of the dashed ring." else "Something spun and left these trails. Tap the place that 'never moved'."; 1 -> if (stuck) "The shorter trail would go on 'round' like this." else "Rings round your spot 'miss' the trails. Move it."; else -> "Both trails ride on 'rings' round one spot. That is where it was held." }, if (state == 1 && stuck) "Tap the middle of that ring." else "", pad = {
        if (state < 2) Nudges(t, "Spot", at != null) { d -> state = 0; at = HOME_SPAN.keep(at!! + d * 0.5) }; Go(t, if (state == 2) "Next" else "Check", state == 2 || at != null && state == 0) { if (state == 2) onNext() else check() } }, low = 113) { area -> val plot = homePlot(area)
        Backdrop { planks(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two bent red trails on the floor"; shows(Seen("SPOT$state", plot::at, c)) }.placing(plot, 1.8, { state < 2 }, { state = 0; at = HOME_SPAN.keep(it) })) { val p = Plot(plot.rect, plot.bounds); if (stuck) ring(p, Circle(o, c.a[0] far o), MARK.copy(alpha = 0.45f), 3.dp, dash = true)
            val s = at; if (s != null && state > 0) for (l in listOf(c.a, c.b)) ring(p, Circle(s, (l[0] far s) * k.v), (if (state == 2) TRUE else Color(0xFF7A3FB8)).copy(alpha = 0.75f), 3.dp, dash = state != 2)
            for (l in listOf(c.a, c.b)) { crayon(p, l, w = 6f); tip(p, l, MARK); drawCircle(Color.White, 7.dp.toPx(), p.at(l[0])); drawCircle(MARK, 7.dp.toPx(), p.at(l[0]), style = Stroke(3.dp.toPx())) }
            if (s != null) pushPin(p.at(s), if (state == 2) TRUE else Hue.brass) }
        if (state < 2) QuietSpot("Middle of the floor", plot.at(P.O)) { state = 0; at = P.O } } }
