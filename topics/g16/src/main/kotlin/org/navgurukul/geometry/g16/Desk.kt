package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs

// A desk with squared paper, for naming the one move that does the work of two.

/** One move, built with a few buttons: never picked from ready answers. */
@Stable internal class Namer { enum class Kind(val says: String) { SLIDE("Slide"), TURN("Turn"), FLIP("Flip"), GLIDE("Flip and slide"), STAY("Nothing moves") }
    var kind by mutableStateOf<Kind?>(null); var dx by mutableIntStateOf(0); var dy by mutableIntStateOf(0); var deg by mutableIntStateOf(0)
    /** The move in the one form in which all moves are compared, or null while it is not yet a move. */
    val said: String? get() = when (kind) { null -> null; Kind.SLIDE -> if (dx == 0 && dy == 0) null else one(Move.slide(dx, dy)); Kind.TURN -> if (deg == 0) null else one(Move.spin(P.O, deg.toDouble())); Kind.FLIP -> "flip"; Kind.GLIDE -> "flip and slide"; Kind.STAY -> one(Move.STAY) }
    fun turn(by: Int) { deg = (deg + by).let { if (it > 180) it - 360 else if (it <= -180) it + 360 else it } }
}
@Composable internal fun NamePad(n: Namer, hint: @Composable () -> Unit, onSaid: (String) -> Unit) { Line(6) { for (k in Namer.Kind.entries) Chip(k.says, size = 16, picked = n.kind == k) { n.kind = k } }
    when (n.kind) { Namer.Kind.SLIDE -> Nudges("Slide") { n.dx = (n.dx + it.x.toInt()).coerceIn(-9, 9); n.dy = (n.dy + it.y.toInt()).coerceIn(-9, 9) }; Namer.Kind.TURN -> Line { Key("Turn anticlockwise", Icon.ANTI) { n.turn(15) }; Key("Turn clockwise", Icon.CLOCK) { n.turn(-15) } }; else -> {} }
    Line { hint(); if (n.kind != null) Tape(n.said ?: if (n.kind == Namer.Kind.TURN) "turn 0°" else "slide 0"); Go(Hue.desk, "Check", n.said != null) { n.said?.let(onSaid) } } }

/** Squared paper on a sunny desk. */
@Composable internal fun Squares(half: Double, count: Int) = Spacer(Modifier.fillMaxSize().graphicsLayer().drawWithCache { val plot = middle(size, half); val a = plot.at(P(-count, count)); val b = plot.at(P(count, -count)); val step = plot.px(1.0)
    onDrawBehind { drawRect(Color.Black.copy(alpha = 0.12f), a + Offset(3.dp.toPx(), 5.dp.toPx()), Size(b.x - a.x, b.y - a.y)); drawRect(Color(0xFFFFFEFA), a, Size(b.x - a.x, b.y - a.y)); for (i in 0..2 * count) { val c = Color(0xFF7FB6D9).copy(alpha = if (i == count) 0.55f else 0.38f); drawLine(c, Offset(a.x + i * step, a.y), Offset(a.x + i * step, b.y), 1.dp.toPx()); drawLine(c, Offset(a.x, a.y + i * step), Offset(b.x, a.y + i * step), 1.dp.toPx()) } } })
/** A letter F cut from card: one side bright, the other pale. */
internal class Eff { private val m = Matrix(); private val p = Path().apply { moveTo(-0.7f, -1.2f); lineTo(-0.7f, 1.2f); lineTo(0.8f, 1.2f); lineTo(0.8f, 0.65f); lineTo(-0.1f, 0.65f); lineTo(-0.1f, 0.25f); lineTo(0.5f, 0.25f); lineTo(0.5f, -0.25f); lineTo(-0.1f, -0.25f); lineTo(-0.1f, -1.2f); close() }; private val edge = Stroke(0.09f, join = StrokeJoin.Round)
    fun draw(d: DrawScope, plot: Plot, f: Frame, alpha: Float = 1f, s: Double = 1.0) = with(d) { val over = (f.x cross f.y) < 0; placed(plot, f, s, m) { drawPath(p, (if (over) Color(0xFFF7C6E4) else Color(0xFFC2257F)).copy(alpha = alpha)); drawPath(p, Color(0xFF6E0F45).copy(alpha = alpha), style = edge) } }
    /** The letter alone, in one ink, as it shows through a clear sheet from both sides. */
    fun ink(d: DrawScope, plot: Plot, f: Frame, s: Double) = with(d) { placed(plot, f, s, m) { drawPath(p, Color(0xFF24336B)) } }
    companion object { val BOX = listOf(P(-0.7, -1.2), P(-0.7, 1.2), P(0.8, 1.2), P(0.8, -1.2)) } }
/** A place for the F from which it and its copies stay on the paper, off the lines and off the pins. */
internal fun start(q: OneForTwo, half: Double): P { var best = P(2, 2); var top = -1e9; val m1 = q.first.move; val m2 = m1 then q.second.move
    for (i in -9..9) for (j in -9..9) { val p = P(i / 2.0, j / 2.0); val bs = Eff.BOX.map { it + p }; val a = m1.apply(bs); val b = m2.apply(bs); val far = (bs + a + b).maxOf { maxOf(abs(it.x), abs(it.y)) }; val cs = listOf(bs, a, b).map { s -> s.fold(P.O) { x, y -> x + y } / 4.0 }; val apart = minOf(cs[0] far cs[1], cs[1] far cs[2], cs[0] far cs[2]); val clear = listOfNotNull(q.first.line?.let { l -> (cs.take(2)).minOf { off(it, l) } }, q.second.line?.let { l -> cs.drop(1).minOf { off(it, l) } }, q.first.pole?.let { o -> cs.minOf { it far o } }).minOrNull() ?: 3.0
        val s = minOf(apart, 2.8) + minOf(clear, 1.5) - (if (far > half) 20 + far else 0.0); if (s > top + 1e-9) { top = s; best = p } }; return best }
private fun off(p: P, l: Pair<P, P>) = abs((p - l.first) cross (l.second - l.first).unit)
/** Two steps on squared paper. [t] from 0 to 2: how much of them is done; below 0 nothing is on the paper yet. */
@Composable internal fun BoxScope.StepsScene(q: OneForTwo, size: Size, t: Float, says: String) { val set = rememberGeo(); val card = remember { Eff() }; val at = remember(q) { start(q, 6.0) }; val plot = remember(size) { middle(size, 6.5) }; Squares(6.5, 6)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen("steps", plot::at, q)) }) { if (t < 0) return@Canvas; val a = Move.slide(at); val b = a then q.first.move
        for ((i, s) in listOf(q.first, q.second).withIndex()) { s.line?.let { (x, y) -> rule(set, plot, x, (y - x).unit, i) }; s.pole?.let { pin(set, plot, it, if (q.how == OneForTwo.Kind.POLE) "" else "${i + 1}") } }
        card.draw(this, plot, a.frame(), if (t > 0) 0.35f else 1f); if (t > 0) { if (t >= 1f) card.draw(this, plot, b.frame(), if (t > 1) 0.35f else 1f) else card.draw(this, plot, a.partly(q.first.move, smooth(t))) }; if (t > 1) card.draw(this, plot, b.partly(q.second.move, smooth(t - 1))) } }
private fun paper(p: P) = abs(p.x) < 6.0 && abs(p.y) < 6.0
/** A ruled pencil line with its number. */
private fun DrawScope.rule(set: GeoSetter, plot: Plot, x: P, u: P, i: Int) { val c = if (i == 0) Color(0xFF0B7C8A) else Color(0xFF7A3EC2); var lo = 0.0; var hi = 0.0; while (paper(x - u * lo)) lo += 0.05; while (paper(x + u * hi)) hi += 0.05; drawLine(c, plot.at(x - u * lo), plot.at(x + u * hi), 3.5.dp.toPx(), StrokeCap.Round, if (i == 0) null else androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 7.dp.toPx()))); badge(set, "${i + 1}", plot.at(if (u.x > 0.1 || u.y > 0 && u.x > -0.1) x + u * (hi - 0.6) else x - u * (lo - 0.6)), c, Color.White, 12.dp.toPx()) }
private fun DrawScope.pin(set: GeoSetter, plot: Plot, p: P, text: String) { val o = plot.at(p); drawCircle(Color.Black.copy(alpha = 0.2f), 9.dp.toPx(), o + Offset(2f, 5f)); if (text.isEmpty()) { drawCircle(Color(0xFFE5482D), 9.dp.toPx(), o); drawCircle(Color.White.copy(alpha = 0.7f), 3.dp.toPx(), o - Offset(2.dp.toPx(), 2.dp.toPx())) } else badge(set, text, o, if (text == "1") Color(0xFF0B7C8A) else Color(0xFF7A3EC2), Color.White, 11.dp.toPx()) }
/** The two steps written on the empty paper, never wider than the paper. */
@Composable internal fun BoxScope.StepsNote(q: OneForTwo, size: Size) = Column(Modifier.align(Alignment.Center).width(with(LocalDensity.current) { (minOf(size.width, size.height) * 12 / 13).toDp() } - 28.dp).testTag("note"), Arrangement.spacedBy(9.dp)) { fun pin(k: Int) = if (q.how == OneForTwo.Kind.POLES) " round pin $k" else if (q.how == OneForTwo.Kind.POLE) " round the pin" else ""
    for ((i, s) in listOf(q.first, q.second).withIndex()) Geo("${i + 1}. ${s.text.replaceFirstChar { it.uppercase() }}${pin(i + 1)}", style = display(19.sp, if (i == 0) Color(0xFF0B7C8A) else Color(0xFF7A3EC2), FontWeight.Bold)); Geo(q.told(), style = sans(18.sp, Hue.dark, FontWeight.Medium)) }
/** The two steps told without a picture. */
internal fun OneForTwo.told(): String = when (how) { OneForTwo.Kind.SIDE -> { val by = second.line!!.first - first.line!!.first; val upright = abs(by.y) < 1e-6; "Both lines are ${if (upright) "upright" else "level"}, and line 2 is ${num(by.len)} ${if (by.len.near(1.0)) "step" else "steps"} ${if (upright) (if (by.x > 0) "to the right of" else "to the left of") else if (by.y > 0) "above" else "below"} line 1." }
    OneForTwo.Kind.CROSS -> "Line 2 is line 1 turned ${num(abs(much))}° ${if (much > 0) "anticlockwise" else "clockwise"}."
    OneForTwo.Kind.POLE -> "One pin for both turns."; OneForTwo.Kind.POLES -> { val p = second.pole!!; "Pin 2 is ${num(abs(p.x))} steps to the ${if (p.x > 0) "right" else "left"} of pin 1." } }
