package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// One question, burnt into a sanded slab. What is typed stands in the corner itself; the answer is shown by painting the piece of rim that the corner looks at.

private val BURNT = Color(0xFF5B3A20); private val PAPER = Color(0xFFF7E9CF)

/** A question's figure in its place: turned, moved about its middle and, for some looks, small. */
internal class Fig(val q: Q, look: Look, rng: Random) {
    private val plain: Map<String, P> = when (val t = q.task) {
        is Task.Half -> chord(t.c) + mapOf("P" to P.polar(1.0, t.p), "O" to P.O); is Task.Two -> chord(2 * t.e) + mapOf("P" to P.polar(1.0, t.p), "Q" to P.polar(1.0, t.q)); is Task.Short -> chord(t.c) + mapOf("P" to P.polar(1.0, t.p), "O" to P.O)
        is Task.Across -> chord(t.arc) + mapOf("P" to P.polar(1.0, t.arc / 2 + 2 * t.a), "O" to P.O); is Task.Spoke -> chord(180 - 2 * t.a) + mapOf("P" to P.polar(1.0, t.p), "O" to P.O)
        is Task.Marks -> { val s = 360.0 / t.n; mapOf("P" to P.polar(1.0, 0.0), "A" to P.polar(1.0, s * t.from), "B" to P.polar(1.0, s * (t.from + t.g)), "O" to P.O) }
        is Task.Four -> { val ps = if (t.find) t.ps else { val c = centroid(t.ps); val far = t.ps.maxOf { it far c }; t.ps.map { (it - c) / far * 0.98 } }; listOf("A", "B", "C", "D").zip(ps).toMap() } }
    private fun chord(c: Double) = mapOf("A" to P.polar(1.0, -c / 2), "B" to P.polar(1.0, c / 2))
    private val body = if (q.task is Task.Four) listOf("A", "B", "C", "D") else if (q.task is Task.Two) listOf("A", "B", "Q") else listOf("A", "B", "P")
    val turn = look.lean(rng, body.map(plain::getValue)); val shrink = 1 - 0.42 * look.small
    val at = plain.mapValues { spin(it.value, P.O, turn) }; operator fun get(n: String) = at.getValue(n)
    /** How it was really drawn. */
    val look = Look.of(body.map { this[it] * shrink }, room = 2.3)
    private val near = (1 / shrink).let { Span(P(-it, -it), P(it, it)) }
    /** Three of four corners may need a ring far bigger than their shape: the picture draws back for it, as [k] runs to 1. */
    private val far = if (q.task is Task.Four && !q.task.find) around(this["A"], this["B"], this["C"])!!.let { c -> val ps = at.values; val lo = P(min(c.c.x - c.r, ps.minOf { it.x }), min(c.c.y - c.r, ps.minOf { it.y })); val hi = P(max(c.c.x + c.r, ps.maxOf { it.x }), max(c.c.y + c.r, ps.maxOf { it.y })); val m = (lo + hi) / 2.0; val h = max(1 / shrink, max(hi.x - lo.x, hi.y - lo.y) / 2 + 0.06); Span(P(m.x - h, m.y - h), P(m.x + h, m.y + h)) } else near
    fun view(k: Float) = if (k <= 0f || far === near) near else Span(mix(near.lo, far.lo, k.toDouble()), mix(near.hi, far.hi, k.toDouble()))
    /** The corner that is asked: its arms and its foot, and whether its big side is meant. Null when it is no corner. */
    val asked: Triple<P, P, P>? = when (val t = q.task) { is Task.Half -> if (t.askMiddle) c("AOB") else c("APB"); is Task.Two -> c("AQB"); is Task.Short -> if (t.back) c("AOB") else c("APB"); is Task.Across -> c("ABP"); is Task.Spoke -> if (t.back) c("BAO") else c("APB"); is Task.Marks -> if (t.askGaps) null else c("APB"); is Task.Four -> if (t.find) c("BCD") else null }
    val big = (q.task as? Task.Short)?.back == true
    private fun c(s: String) = Triple(this["${s[0]}"], this["${s[1]}"], this["${s[2]}"])
}

@Composable
internal fun AskView(stage: Stage, q: Q, light: Boolean = false, onDone: () -> Unit) { val sound = LocalSounds.current; val names = rememberNames(); val fig = remember(q) { Fig(q, stage.pose(), Random(q.key)) }
    var typed by remember(q) { mutableStateOf("") }; var given by remember(q) { mutableStateOf<String?>(null) }; var hints by remember(q) { mutableIntStateOf(0) }; var why by remember(q) { mutableStateOf(false) }
    LaunchedEffect(q) { stage.asked() }; val right = given == q.answer; val run by rememberRun(q.takeIf { why || right }, stage.still, 1500); val hit by rememberRun(given, stage.still, 420)
    fun say(s: String) { if (given != null) return; val g = q.heard(s); given = g; val ok = g == q.answer; stage.answered(q, g, ok, hints, if (q.typed) 0.0 else 0.5, look = fig.look, stage = q.stage, turned = 0.0); if (ok) sound.good() else sound.thud() }
    val g = given; val words = if (g == null) q.ask(stage.depth) else if (right || why) q.why else q.means(g)
    Place(words, { Birch(fig.turn + 12, Color(0xFFFBF0DA), Color(0xFFF0DDB8)) }, high = 190, pad = {
        if (g == null) { if (hints > 0) Box(Modifier.fillMaxWidth().background(Color(0xFFFFF6DC), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) { Tell(q.hints[hints - 1], style = sans(16.sp, Hue.ink)) }
            val hint: @Composable () -> Unit = { if (hints < q.hints.size) Pick(if (hints == 0) "Hint" else "One more hint") { hints++ } }
            if (q.typed) Keys(typed, { typed = it }, q.unit, { hint(); if (q.choices.isNotEmpty()) Pick("Can't tell") { say(Q.CANT) } }) { say(it) } else { Reach { Pick("Yes, one ring does") { say(Q.YES) }; Pick("No, it can't") { say(Q.NO) } }; hint() } }
        else if (right || why) { Reach { if (right) Sum("That's it", 18, Hue.go); Sum(q.sum, 18, on = true) }; Go("Go on", onClick = onDone) }
        else Go("Show why") { why = true } }) {
        Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = says(q) }) { val pad = 34.dp.toPx(); val plot = Plot(Rect(Offset(pad, pad), Size(max(1f, size.width - 2 * pad), max(1f, size.height - 2 * pad))), fig.view(if (right || why) easy(run * 1.6f) else 0f))
            draw(fig, plot, run.takeIf { right || why } ?: 0f, right || why, if (typed.isNotEmpty() && (g == null || !right && !why)) typed else null, if (g != null && !right && !why) hit else 0f).let { names(plot, names, it, paper = PAPER) } } } }

/** The figure in words, with everything that is told and nothing that is asked. */
private fun says(q: Q): String = when (val t = q.task) {
    is Task.Half -> if (t.askMiddle) "A ring with middle O. P on the rim sees A and B ${nice(t.c / 2)} degrees apart" else "A ring. At its middle O, A and B are ${nice(t.c)} degrees apart. P stands on the rim, on the long side"
    is Task.Two -> "A ring. P sees A and B ${nice(t.e)} degrees apart. Q stands ${if (t.across) "on the other side of the line AB" else "on the same side, near B"}"
    is Task.Short -> if (t.back) "A ring with middle O. P on the short side of AB has a corner of ${nice(180 - t.c / 2)} degrees" else "A ring. At its middle O, A and B are ${nice(t.c)} degrees apart. P stands on the short side"
    is Task.Across -> "A, B and P on a ring. The corner at A is ${nice(t.a)} degrees" + if (t.hidden) "" else ". AB goes through the middle, O"
    is Task.Four -> if (t.find) "Four corners A, B, C, D on a ring. The corner at A is ${nice(t.sizes[0])} degrees" else "Four corners: " + t.sizes.withIndex().joinToString { (i, s) -> "${"ABCD"[i]} ${nice(s)} degrees" }
    is Task.Spoke -> if (t.back) "A ring with middle O. The corner at P on the ${if (t.short) "short" else "long"} side of the rim is ${nice(if (t.short) 90 + t.a else 90 - t.a)} degrees" else "A ring with middle O. The corner between AB and OA is ${nice(t.a)} degrees. P stands on the ${if (t.short) "short" else "long"} side"
    is Task.Marks -> "A rim with ${t.n} even marks. " + if (t.askGaps) "The corner at P is ${nice(180.0 * t.g / t.n)} degrees" else "The corner at P looks at ${t.g} gaps" }

/** Draws it and gives back the words to write on it. [k] runs from 0 to 1 while the reason is shown. [bad]: the answer given does not fit; it is laid into the corner to be seen. */
private fun DrawScope.draw(f: Fig, plot: Plot, k: Float, shown: Boolean, typed: String?, bad: Float): List<Tag> { val q = f.q; val t = q.task; val one = Circle(P.O, 1.0); val out = ArrayList<Tag>(); val o = P.O
    fun dir(n: String) = f[n].dir
    fun paint(from: String, by: Double, color: Color = Hue.gold, fill: Boolean = true) { if (k > 0) { if (fill) arc(plot, one, dir(from), by * k, Color.Transparent, 1.dp, fill = color.copy(alpha = 0.26f)); arc(plot, one, dir(from), by * k, color, 11.dp) } }
    val ask = if (typed != null) typed + (if (q.unit == "°") "°" else "") else "?"
    fun value(text: String, a: String, v: String, b: String, color: Color, reflex: Boolean = false) { val n = typed?.toDoubleOrNull()
        // A thin answer cannot hold its own number, so it stands at the end of it.
        if (bad > 0 && text == ask && n != null && n in 1.0..64.0 && f.asked != null && !reflex) { val (p, w, r) = f.asked; val m = ((p - w).unit + (r - w).unit).dir; val one1 = (plot.at(P(1.0, 0.0)) - plot.at(P.O)).getDistance(); out += near(text, w + P.polar(74.dp.toPx() * bad / one1.toDouble(), m), m, Hue.go, 19f) } else out += inCorner(text, f[a], f[v], f[b], reflex, color, 19f) }
    fun ink(a: String, b: String, color: Color = BURNT, wide: Float = 3f) = side(plot, f[a], f[b], color, wide.dp)
    fun mark(a: String, v: String, b: String, color: Color, reflex: Boolean = false, square: Boolean = false) = corner(plot, f[a], f[v], f[b], color, reflex = reflex, square = square)
    // What was answered, as big as it says, over the corner it should fit.
    val fits = f.asked; val n = typed?.toDoubleOrNull(); if (bad > 0 && fits != null && n != null && n in 1.0..359.0) { val (a, v, b) = fits; val x = plot.at(v); val m = if (f.big) x.dirTo(plot.at(v - ((a - v).unit + (b - v).unit))) else x.dirTo(plot.at(v + (a - v).unit + (b - v).unit)); val r = 74.dp.toPx() * bad; slice(x, r, m - n / 2, n, Hue.go.copy(alpha = 0.20f)); for (s in listOf(-1, 1)) drawLine(Hue.go, x, x.toward(m + s * n / 2, r), 2.4f.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round) }
    if (t !is Task.Four || t.find) ring(plot, one, BURNT, 4.dp, fill = Color.White.copy(alpha = 0.28f))
    when (t) {
        is Task.Half -> { paint("A", t.c); mark("A", "P", "B", Hue.rim); mark("A", "O", "B", Hue.home); ink("P", "A", Hue.rim); ink("P", "B", Hue.rim); ink("O", "A", Hue.home); ink("O", "B", Hue.home); value(if (t.askMiddle || shown) deg(t.c / 2) else ask, "A", "P", "B", Hue.rim); value(if (!t.askMiddle || shown) deg(t.c) else ask, "A", "O", "B", Hue.home) }
        is Task.Two -> { if (t.across) { paint("A", 2 * t.e); paint("B", 360 - 2 * t.e, Color(0xFF39A79B)) } else paint("A", 2 * t.e, fill = false); mark("A", "P", "B", Hue.rim); mark("A", "Q", "B", Hue.rim); for (p in listOf("P", "Q")) for (e in listOf("A", "B")) ink(p, e, if (p == "P") BURNT else Hue.rim); if (t.across) side(plot, f["A"], f["B"], BURNT.copy(alpha = 0.6f), 2.dp, dash = true)
            value(deg(t.e), "A", "P", "B", BURNT); value(if (shown) deg(if (t.across) 180 - t.e else t.e) else ask, "A", "Q", "B", Hue.rim) }
        is Task.Short -> { paint("B", 360 - t.c); mark("A", "P", "B", Hue.rim); mark("A", "O", "B", Hue.home, reflex = t.back || shown); ink("P", "A", Hue.rim); ink("P", "B", Hue.rim); ink("O", "A", Hue.home); ink("O", "B", Hue.home)
            value(if (t.back || shown) deg(180 - t.c / 2) else ask, "A", "P", "B", Hue.rim); if (t.back) value(if (shown) deg(360 - t.c) else ask, "A", "O", "B", Hue.home, true) else value(if (shown) deg(360 - t.c) else deg(t.c), "A", "O", "B", Hue.home, shown) }
        is Task.Across -> { if (!t.hidden) paint("A", 180.0) else if (k > 0) side(plot, f["A"], P.O + (P.O - f["A"]), Hue.home, 2.dp, dash = true, upTo = k); mark("P", "A", "B", BURNT); mark("A", "B", "P", Hue.rim); if (shown) mark("A", "P", "B", if (t.hidden) BURNT else Hue.rim, square = !t.hidden); ink("A", "B"); ink("A", "P"); ink("B", "P")
            value(deg(t.a), "P", "A", "B", BURNT); value(if (shown) (if (t.hidden) "?" else deg(90 - t.a)) else ask, "A", "B", "P", Hue.rim); if (shown) value(if (t.hidden) deg(Math.round(t.arc / 2).toDouble()) else "90°", "A", "P", "B", BURNT) }
        is Task.Spoke -> { if (t.short) paint("B", 360 - (180 - 2 * t.a)) else paint("A", 180 - 2 * t.a); mark("B", "A", "O", BURNT); mark("A", "P", "B", Hue.rim); if (shown) { mark("O", "B", "A", BURNT); mark("A", "O", "B", Hue.home); ink("O", "B", Hue.home) }; ink("A", "B"); ink("O", "A", Hue.home); ink("P", "A", Hue.rim); ink("P", "B", Hue.rim)
            val e = if (t.short) 90 + t.a else 90 - t.a; value(if (!t.back || shown) deg(t.a) else ask, "B", "A", "O", BURNT); value(if (t.back || shown) deg(e) else ask, "A", "P", "B", Hue.rim); if (shown) value(deg(180 - 2 * t.a), "A", "O", "B", Hue.home) }
        is Task.Marks -> { paint("A", 360.0 * t.g / t.n); val s = 360.0 / t.n; for (i in 0 until t.n) { val u = P.polar(1.0, f.turn + i * s); side(plot, u * 0.955, u * 1.045, BURNT, 3.dp) }; mark("A", "P", "B", Hue.rim); ink("P", "A", Hue.rim); ink("P", "B", Hue.rim); if (shown) dot(plot, o, Hue.home)
            value(if (t.askGaps || shown) deg(180.0 * t.g / t.n) else ask, "A", "P", "B", Hue.rim); if (t.askGaps) { val m = f.turn + s * (t.from + t.g / 2.0); out += near(if (shown) "${t.g} gaps" else if (typed != null) "$typed gap${if (typed == "1") "" else "s"}" else "? gaps", P.polar(0.96, m), m, Hue.goldDark, 18f) } }
        is Task.Four -> { if (!t.find && shown) { val c = around(f["A"], f["B"], f["C"])!!; arc(plot, c, (f["A"] - c.c).dir, 360.0 * k, Hue.gold, 8.dp) }; if (t.find) { paint("B", 2 * t.sizes[0], fill = false); paint("D", 360 - 2 * t.sizes[0], Color(0xFF39A79B), fill = false) }
            val ring = "ABCD"; for (i in 0..3) if (!t.find || i % 2 == 0) mark("${ring[(i + 3) % 4]}", "${ring[i]}", "${ring[(i + 1) % 4]}", if (t.find && i == 2 || !t.find && shown && i % 2 == 0) Hue.rim else BURNT); shape(plot, "ABCD".map { f["$it"] }, BURNT, fill = Color.White.copy(alpha = 0.30f))
            for (i in 0..3) if (!t.find || i % 2 == 0) value(if (t.find && i == 2 && !shown) ask else deg(t.sizes[i]), "${ring[(i + 3) % 4]}", "${ring[i]}", "${ring[(i + 1) % 4]}", if (t.find && i == 2 || !t.find && shown && i % 2 == 0) Hue.rim else BURNT) } }
    for ((n1, p) in f.at) { if (n1 == "O") { if (t is Task.Marks || t is Task.Across && t.hidden && !shown) continue; dot(plot, p, Hue.home) } else dot(plot, p, if (n1 == "P" || n1 == "Q") Hue.rim else BURNT); out += name(n1, p, if (n1 == "O") Hue.home else if (n1 == "P" || n1 == "Q") Hue.rim else BURNT, 20f) }
    return out }
/** Whether the drawn corner is as big as it says: for the tests. */
internal fun Fig.honest(): Boolean { val x = asked ?: return true; val real = angle(x.first, x.second, x.third).let { if (big) 360 - it else it }; return q.answer == Q.CANT || abs(real - q.answer.toDouble()) < 0.01 }
