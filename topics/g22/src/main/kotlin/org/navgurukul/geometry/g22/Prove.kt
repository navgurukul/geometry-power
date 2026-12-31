package org.navgurukul.geometry.g22

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.wakes
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Two tasks with no trays, no block and no shutters: does the idea come along by itself?

/** Two round breads or one. Round things grow as their square boxes do. */
internal class Breads(val a: Int, val b: Int, val c: Int) : Q(Fam.SQUARE, 0.45, if (a * a + b * b == c * c) SAME else if (a * a + b * b > c * c) TWO else ONE, if (a + b > c) mapOf(Bug.ADD to TWO) else emptyMap(), 3) {
    override val choices get() = listOf(TWO to "The two", SAME to "Just the same", ONE to "The one")
    override fun say(depth: Int) = "Two breads, 'a:$a' and 'b:$b' cm across, or one of 'c:$c': which is 'more'?"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + "Compare the square boxes: '${a * a + b * b}' for the two, 'c:${c * c}' for the one."
    override val sum get() = "'a:${a * a}' + 'b:${b * b}' ${if (answer == SAME) "=" else if (answer == TWO) ">" else "<"} 'c:${c * c}'"
    override val hints get() = emptyList<String>()
    companion object { const val TWO = "the two"; const val ONE = "the one"; const val SAME = "the same" }
}
/** A tabletop whose opposite sides are equal, measured one way across. The other way: under, exactly or over what a square corner gives? */
internal class Tabletop(val a: Int, val b: Int, val one: Int) : Q(Fam.KIND, 0.60, sign(one, a, b), if (sign(one, a, b) == OffSquare.EXACT) emptyMap() else mapOf(Bug.NOCORNER to OffSquare.EXACT), 3) {
    val root = sqrt((a * a + b * b).toDouble()).toInt(); val other = sqrt(2.0 * (a * a + b * b) - one * one)
    /** The corner that the measured line faces. */
    val deg = acos((a * a + b * b - one * one) / (2.0 * a * b)) * 180 / PI
    override val choices get() = listOf(OffSquare.UNDER to "Under $root", OffSquare.EXACT to "Exactly $root", OffSquare.OVER to "Over $root")
    override fun say(depth: Int) = "One way across this tabletop is '$one cm'. How long is the 'other' way?"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + if (one == root) "14400 + 8100 = 22500 only at a square corner. So all four are 'square'.".replace("14400", "${a * a}").replace("8100", "${b * b}").replace("22500", "${root * root}") else "$one is ${if (one < root) "under" else "over"} $root: that corner is ${if (one < root) "'narrower'" else "'wider'"} than square, the next ${if (one < root) "'wider'" else "'narrower'"}."
    override val sum get() = "'a:$a²' + 'b:$b²' = '$root²',  the other: ${num(other, 0)}"
    override val hints get() = emptyList<String>()
    companion object { fun sign(one: Int, a: Int, b: Int) = (one * one).compareTo(a * a + b * b).let { if (it == 0) OffSquare.EXACT else if (it < 0) OffSquare.OVER else OffSquare.UNDER } }
}
internal object Tasks {
    fun breads(r: kotlin.random.Random): Breads { val k = listOf(3, 4, 5).random(r); return Breads(3 * k, 4 * k, 5 * k + listOf(0, 0, -2, 2).random(r)) }
    fun table(r: kotlin.random.Random): Tabletop { val k = listOf(20, 30, 40).random(r); return Tabletop(4 * k, 3 * k, 5 * k + listOf(-k / 10, -k / 10, k / 10, k / 10, 0).random(r)) }
}

@Composable
internal fun Proving(stage: Stage) { val q: Q = remember { if (stage.rng.nextBoolean()) Tasks.breads(stage.rng) else Tasks.table(stage.rng) }; var said by remember { mutableStateOf<String?>(null) }; var sure by remember { mutableStateOf<Double?>(null) }; val sounds = LocalSounds.current; val sat = remember { if (q is Tabletop) stage.sit(listOf(P.O, P(q.a, 0), P(q.a, 0) + P.polar(q.b.toDouble(), q.deg), P.polar(q.b.toDouble(), q.deg))) else null }; val told = sure != null; val k by rememberRun(sure, stage.still, 900); LaunchedEffect(Unit) { stage.asked() }
    fun finish(s: Double) { if (sure != null) return; sure = s; val g = said!!; if (g == q.answer) sounds.good() else sounds.thud(); stage.answered(q, g, guess = 1 / 3.0, sure = s, look = sat?.look, stage = 3, turned = if (sat == null) null else 0.0) }
    val name = q.choices.firstOrNull { it.first == said }?.second
    Hall(if (told) q.told(said!!) else if (said != null) "You say: '${name!!.lowercase()}'. How 'sure' are you?" else q.say(3), if (q is Breads) CLOTH else OAK, under = if (told || said != null) "" else if (q is Breads) "Same thickness. All fill their boxes alike." else "Its opposite sides are equal.", high = 76, pad = {
        if (told) { Sum(q.sum); Go("Done", k >= 1f) { stage.done(Keepsake2(q)) } } else if (said == null) Reach { for ((id, t) in q.choices) Pick(t) { said = id; sounds.pop() } } else Reach { for ((t, v) in listOf("A guess" to 0.35, "Maybe" to 0.65, "Sure" to 0.95)) Pick(t) { finish(v) } } }) {
        if (q is Breads) BreadFig(q, ease(k)) else TableFig(q as Tabletop, sat!!, told, ease(k)) } }
private fun Keepsake2(q: Q) = if (q is Breads) org.navgurukul.geometry.kit.Keepsake("Round things grow as their square boxes do. So breads ${q.a} and ${q.b} cm across are weighed against one of ${q.c} by their squares.", "a² + b² = c²", "${q.a * q.a} + ${q.b * q.b} = ${q.a * q.a + q.b * q.b}, and ${q.c}² = ${q.c * q.c}")
    else (q as Tabletop).let { org.navgurukul.geometry.kit.Keepsake("If the two ways across a tabletop differ, its corners are not square. When both match √(a² + b²), they are.", "a² + b² = c²", "${q.a} by ${q.b}: square only when both ways across are ${q.root}") }

private val CLOTH = Brush.verticalGradient(listOf(Color(0xFFE9F1E4), Color(0xFFD5E5CE), Color(0xFFBBD3B4)))
private val OAK = Brush.verticalGradient(listOf(Color(0xFFF2F4F7), Color(0xFFDDE4EC), Color(0xFFC6D1DE)))

@Composable
private fun BoxWithConstraintsScope.BreadFig(q: Breads, k: Float) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val gap = 3.0; val high = q.b + q.c + 2.6 * gap; val wide = q.a + q.b + gap; val plot = remember(w, h) { Plot(Rect(16 * d, 6 * d, w - 16 * d, h - 10 * d), Span(P(0, 0), P(wide, high))) }
    val at = listOf(P(q.a / 2.0, high - q.b / 2.0 - 0.6), P(q.a + gap + q.b / 2.0, high - q.b / 2.0 - 0.6), P(wide / 2, q.c / 2.0 + 0.3)); val size = listOf(q.a, q.b, q.c)
    Canvas(Modifier.fillMaxSize().testTag("breads").semantics { contentDescription = "Three round breads in square boxes: ${q.a}, ${q.b} and ${q.c} cm across." }) { val u = d; for (i in 0..12) { drawLine(Color(0xFF8FB48A).copy(alpha = 0.22f), Offset(size0(i), 0f), Offset(size0(i), this.size.height), 10 * u); drawLine(Color(0xFF8FB48A).copy(alpha = 0.22f), Offset(0f, size0(i)), Offset(this.size.width, size0(i)), 10 * u) }
        for (i in 0..2) { val c = plot.at(at[i]); val r = plot.px(size[i] / 2.0); val col = Side.entries[i]; drawRect(col.light.copy(alpha = 0.25f + 0.5f * k), c - Offset(r, r), Size(2 * r, 2 * r)); drawRect(col.ink, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.8f * u)); bread(c, r, i, u); label(set, if (k >= 1f) "${size[i] * size[i]}" else "${size[i]} cm", c, u, col.ink, Color.White.copy(alpha = 0.92f), 18f) } } }
private fun DrawScope.size0(i: Int) = i * size.width / 9f
private fun DrawScope.bread(c: Offset, r: Float, n: Int, u: Float) { drawCircle(Color.Black.copy(alpha = 0.18f), r * 0.985f, c + Offset(2 * u, 4 * u)); drawCircle(Color(0xFFB9743A), r, c); drawCircle(Color(0xFFE9BE84), r - 2.4f * u, c); drawCircle(Color(0xFFF3D3A2), r * 0.72f, c - Offset(r * 0.12f, r * 0.12f)); for (i in 0..13) { val a = i * 2.4f + n; val s = r * (0.25f + 0.62f * ((i * 0.37f + 0.13f * n) % 1f)); drawCircle(Color(0xFF9C5A26).copy(alpha = 0.55f), r * (0.03f + 0.035f * (i % 3)), c + Offset(s * cos(a), s * sin(a))) } }

@Composable
private fun BoxWithConstraintsScope.TableFig(q: Tabletop, sat: Sat, told: Boolean, k: Float) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val ps = sat.ps; val plot = remember(w, h) { val m = 44 * d; Plot(Rect(m, 30 * d, w - m, h - 30 * d), Span.of(ps)) }; val mid = centroid(ps)
    Canvas(Modifier.fillMaxSize().testTag("tabletop").semantics { contentDescription = "A tabletop with sides ${q.a} and ${q.b}. One way across is ${q.one}, the other is ${if (told) num(q.other, 0) else "not known"}." }) { val u = d; path.trace(plot, ps); drawContext.canvas.save(); drawContext.canvas.translate(4 * u, 9 * u); drawPath(path, Color.Black.copy(alpha = 0.18f)); drawContext.canvas.restore(); drawPath(path, Color(0xFFC98B52)); for (i in 1..5) { val t = i / 6f; drawLine(Color(0xFF8E5B2C).copy(alpha = 0.35f), mix(plot.at(ps[0]), plot.at(ps[3]), t), mix(plot.at(ps[1]), plot.at(ps[2]), t), 1.4f * u) }; drawPath(path, Color(0xFF6E431C), style = Stroke(4 * u))
        // The measured way joins the ends of the two sides at corner 0. The other goes from corner 0.
        val a = plot.at(ps[1]); val b = plot.at(ps[3]); val o = plot.at(ps[0]); val e = plot.at(ps[2]); drawLine(Color(0xFF123B6B), a, b, 3.4f * u); drawLine(if (told) Hue.c else Color(0xFF6D28C9), o, e, 3.4f * u, pathEffect = if (told) null else dash(u, 9f, 8f))
        if (told && k > 0) { squareish(o, a, b, q.deg, u, k); squareish(a, o, e, 180 - q.deg, u, k); val f = unit(plot.at(mid) - o); val f2 = unit(plot.at(mid) - a); label(set, "${num(q.deg)}°", o + f * (52 * u), u, Hue.deep, size = 14f); label(set, "${num(180 - q.deg)}°", a + f2 * (52 * u), u, Hue.deep, size = 14f) }
        label(set, "${q.one}", mix(a, b, 0.70f), u, Color(0xFF123B6B), Color.White, 19f); label(set, if (told) num(q.other, 0) else "?", mix(o, e, 0.70f), u, if (told) Hue.c else Color(0xFF6D28C9), Color.White, 20f); beside(set, plot, ps[0], ps[1], mid, "${q.a}", u, Hue.ink, null, 18f); beside(set, plot, ps[0], ps[3], mid, "${q.b}", u, Hue.ink, null, 18f) } }
private fun DrawScope.squareish(v: Offset, p: Offset, q: Offset, deg: Double, u: Float, k: Float) { val a = Math.toDegrees(kotlin.math.atan2((p - v).y, (p - v).x).toDouble()); val b = Math.toDegrees(kotlin.math.atan2((q - v).y, (q - v).x).toDouble()); val s = ((b - a + 540).mod(360.0) - 180).toFloat(); val r = 30 * u; drawArc(Hue.deep.copy(alpha = 0.30f * k), a.toFloat(), s, true, v - Offset(r, r), Size(2 * r, 2 * r)) }

/** Three trays round a gap that breathes. Now it runs over, now a strip lies bare, and in between, with the block in the corner, it is just full. */
/** Room for the trays however far the poster lets them lean. */
private val POSTER = Span.of(listOf(4.27, 5.0, 5.73).flatMap { Trio(3.0, 4.0, it).all })

@Composable
internal fun TrayPoster(modifier: Modifier) { val d = LocalDensity.current.density; val still = LocalStill.current; val awake = rememberAwake(); val time by rememberFrames(!still, awake); val path = remember { Path() }
    Canvas(modifier.wakes(awake).clipToBounds()) { val u = d; drawRect(SHED); boards(u); val s = sin(time * 0.55f); val c = if (still || kotlin.math.abs(s) < 0.42f) 5.0 else 5 + 1.25 * (s - 0.42 * kotlin.math.sign(s)); val t = Trio(3.0, 4.0, c); val pour = Pour(3.0, 4.0, c); val span = POSTER; val m = span.w * 0.05
        val plot = Plot(Rect(6 * u, 6 * u, size.width - 6 * u, size.height - 6 * u), Span(span.lo - P(m, m), span.hi + P(m, m))); puddle(plot, t.l, t.r, pour.puddle(), path, u); tray(plot, t.trayA, Side.A, path, u, 0f, 3.0); tray(plot, t.trayB, Side.B, path, u, 0f, 4.0); tray(plot, t.trayC, Side.C, path, u, min(1.0, 25 / (c * c)).toFloat(), c, time, still)
        val b = Block.into(t.r, t.k, t.l, 1.25); block(b.corners.map(plot::at), path, u, b.fits) } }
