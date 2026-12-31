package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// One question at a time. The learner's own answer is always acted out in the picture, beside the true one.

/** What happened to one question: hints opened, what was said, whether it was right. */
@Stable
internal class Turn(val stage: Stage, var q: Quest) { var hints by mutableIntStateOf(0); var given by mutableStateOf<String?>(null); var right by mutableStateOf(false); var unread by mutableStateOf(false); val told get() = given != null
    val bug get() = given?.let { g -> q.bugAnswers.entries.firstOrNull { it.value == g }?.key }
    fun say(text: String, look: Look? = null, turned: Double? = null, guess: Double = 0.0) { if (told) return; right = text == q.answer; given = text; stage.answered(q, text, right, hints, guess, look = look, stage = q.stage, turned = turned) }
    /** Something typed: right however it is written; when it is no number, ask again. */
    fun type(text: String, truth: org.navgurukul.geometry.core.math.Rat, after: String = "", look: Look? = null, turned: Double? = null) { val ok = judged(text, truth); unread = ok == null; if (ok != null) say(if (ok) q.answer else tidy(text) + after, look, turned) } }

@Composable
internal fun AskView(stage: Stage, q: Quest, t: Tone = Hue.mist, onEnd: (right: Boolean) -> Unit) { val turn = remember(q) { stage.asked(); Turn(stage, q) }; val done = { onEnd(turn.right) }; val sounds = LocalSounds.current; LaunchedEffect(turn.told) { if (turn.told) if (turn.right) sounds.good() else sounds.thud() }
    when (q) { is TieNext -> if (q.seen) AskKnot(turn, q, t, done) else AskPlates(turn, t, "A thread moves along its two spokes and still faces the 'same way'. Where does its other end come?", { afterTie(q, turn) }, q.truth, listOf("one end" to "${q.p} → ${num(q.p2)}", "other end" to "${q.q} → ?"), "", done) { TiePicture(turn, q, t, it) }
        is LongThread -> AskThread(turn, q, t, done); is SameShape -> AskSame(turn, q, t, done); is GrownCorner -> AskCorner(turn, q, t, done); is WhichSide -> AskSide(turn, q, t, done); is TrueLine -> AskLine(turn, q, t, done)
        is Shadow -> if (q.seen) AskShadow(turn, q, t, done) else AskPlates(turn, t, askShadow(q), { afterShadow(q, turn) }, (if (q.backwards) q.far.r else q.high) / 100.r, listOf("stick" to "${q.said(q.stick.r, true)} tall", "its shadow" to q.said(q.shade.r, true), q.thing to if (q.backwards) "${q.said(q.high, false)} tall" else "? m tall", "its shadow" to if (q.backwards) "? m" else q.said(q.far.r, false)), "m", done) { ShadowPicture(q, turn, t, remember { stage.rng.nextBoolean() }, it) }
        is PhoneHides -> AskPhone(turn, q, t, "One phone, held up at arm's length, just hides the ${q.thing}. How many 'steps' tall is it?", done)
        is Told -> LaunchedEffect(Unit) { done() } } }

internal fun afterTie(q: TieNext, turn: Turn) = if (turn.bug == Bug.ADD) "'${turn.given}' ${if (q.k < 1.r) "takes the same from" else "adds the same on"} both, so the thread leans. ${num(q.p2)} is ${num(q.k)} times ${q.p}, so go to '${num(q.truth)}'." else (if (turn.right) "Yes. " else "At ${turn.given} it leans. ") + "${num(q.p2)} is ${num(q.k)} times ${q.p}, and ${q.q} ${times(q.k)} = '${num(q.truth)}'."
private fun askShadow(q: Shadow) = "One sun, one moment, level ground. " + if (q.backwards) "How long is the shadow of the '${q.thing}'?" else "How tall is the '${q.thing}'?"
private fun afterShadow(q: Shadow, turn: Turn): String { val k = num(q.far.r / q.shade.r); return (if (turn.right) "" else "At ${turn.given} m its sunbeam slants another way. ") + if (q.backwards) "The ${q.thing} is '$k times' as tall as the stick, so its shadow is $k times as long: '${q.answer} m'." else "Its shadow is '$k times' as long, so the ${q.thing} is $k times as tall: '${q.answer} m'." }

/** Words, a scene and buttons: a hint as long as nothing is said, then one way on. */
@Composable
internal fun AskPage(turn: Turn, t: Tone, task: String, after: String, check: String = "", ready: Boolean = true, onCheck: () -> Unit = {}, busy: Boolean = false, low: Int = 200, extra: @Composable () -> Unit = {}, pad: @Composable ColumnScope.() -> Unit = {}, onDone: () -> Unit, scene: @Composable BoxScope.(Size) -> Unit) = Place(t, if (turn.told) after else task,
    if (turn.told) "" else if (turn.unread) "Write a number, like 4½ or 4.5." else if (turn.hints > 0) turn.q.hints[turn.hints - 1] else "", low, if (t === Hue.dawn) dawnBack else null, pad = {
        if (turn.told) Go(t, "Next", !busy, onDone) else { pad(); Line { if (turn.hints < turn.q.hints.size) Card("Hint") { turn.hints++ }; extra(); if (check.isNotEmpty()) Go(t, check, ready, onCheck) } } }, scene = scene)

/** A figure turned the way this learner's eye needs, at least as far as the question asks. */
internal fun Stage.sits(ps: List<P>, lean: Double): (P) -> P { val l = pose(); return (if (lean > l.tilt) l.copy(tilt = lean) else l).posing(ps, rng) }
/** Such a pose with the way back from it, for figures that a finger changes while they lie turned. */
internal class Sit(private val to: (P) -> P) { private val o = to(P.O); private val deg = (to(P(1.0, 0.0)) - o).dir; fun at(p: P) = to(p); fun back(p: P): P { val v = p - o; return P.polar(v.len, v.dir - deg) } }

// ------------------------------------------------------------------------------------------------ only numbers

/** No picture: the numbers in rows, to be thought about. */
@Composable
private fun AskPlates(turn: Turn, t: Tone, task: String, after: () -> String, truth: org.navgurukul.geometry.core.math.Rat, rows: List<Pair<String, String>>, unit: String, onDone: () -> Unit, act: @Composable (Size) -> Unit) { var text by remember { mutableStateOf("") }; val set = rememberGeo()
    AskPage(turn, t, task, if (turn.told) after() else "", "Check", text.isNotEmpty(), { turn.type(text, truth) }, low = 128, pad = { Digits(text, "", unit) { text = it; turn.unread = false } }, onDone = onDone) { area ->
        if (turn.told) act(area) else Canvas(Modifier.fillMaxSize().semantics { contentDescription = rows.joinToString(", ") { "${it.first}: ${it.second}" } }) { val n = rows.size; val h = min(56.dp.toPx(), (size.height - 12.dp.toPx()) / n); val w = min(size.width - 48.dp.toPx(), 300.dp.toPx()); val x = (size.width - w) / 2; val y0 = (size.height - n * h) / 2
            rows.forEachIndexed { i, (a, b) -> val y = y0 + i * h; val pair = if (n == 4 && i >= 2 || n == 2 && i == 1) t.key else t.ink; drawRoundRect(Color.White.copy(alpha = if (t.dark) 0.14f else 0.75f), Offset(x, y + 2.dp.toPx()), Size(w, h - 4.dp.toPx()), CornerRadius(12.dp.toPx())); drawRoundRect(pair, Offset(x, y + 2.dp.toPx()), Size(6.dp.toPx(), h - 4.dp.toPx()), CornerRadius(3.dp.toPx()))
                val l = set.set(a, sans(16.sp, t.ink, FontWeight.SemiBold)); l.draw(this, Offset(x + 18.dp.toPx(), y + (h - l.h) / 2)); val open = "?" in b; val m = set.set(b, display(20.sp, if (open) t.glow else t.ink)); m.draw(this, Offset(x + w - m.w - 16.dp.toPx(), y + (h - m.h) / 2)) } } } }

// ------------------------------------------------------------------------------------------------ spokes and threads

/** A slack thread between two places, hanging towards [to]. */
private fun DrawScope.slack(path: Path, a: Offset, b: Offset, to: Offset, k: Float, color: Color) { val m = (a + b) / 2f; val c = m + (to - m) * (0.42f * k); path.rewind(); path.moveTo(a.x, a.y); path.quadraticTo(c.x, c.y, b.x, b.y); drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }

/** What was only told in numbers, drawn afterwards: both threads, and the learner's own knot when it lies elsewhere. */
@Composable
private fun TiePicture(turn: Turn, q: TieNext, t: Tone, area: Size) { val stage = turn.stage; val given = remember { org.navgurukul.geometry.core.geo.Exact.parse(turn.given ?: "")?.toDouble()?.takeIf { !turn.right && it > 0.5 && it < q.truth.toDouble() * 1.7 } }; val far = maxOf(q.p2.toDouble(), q.truth.toDouble(), q.p.toDouble(), q.q.toDouble(), given ?: 0.0) * 1.15
    val web = remember { val raw = Web(listOf(0.0, 58.0), listOf(q.p, q.q), q.k); val m = stage.sits(listOf(P.O, raw.at(0, far), raw.at(1, far)), q.lean); raw.turnedBy((m(P(1.0, 0.0)) - m(P.O)).dir, stage.rng.nextBoolean()) }; val set = rememberGeo(); val grow = rememberEase(0.0, stage.still); LaunchedEffect(Unit) { grow.go(1.0, 1100) }
    val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(P.O, web.at(0, far), web.at(1, far)), Rect(Offset.Zero, area), with(dens) { 40.dp.toPx() }) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two spokes with knots at ${q.p} and ${num(q.p2)}, and at ${q.q} and ${num(q.truth)}. Both threads face the same way" }) { val k = 1 + (q.k.toDouble() - 1) * grow.v; for (i in 0..1) silk(plot.at(P.O), plot.at(web.at(i, far)), Silk.SPOKE, !t.dark); silk(plot.at(web.at(0, q.p.toDouble())), plot.at(web.at(1, q.q.toDouble())), Silk.OLD, !t.dark)
        if (given != null) { silk(plot.at(web.at(0, web.out(0))), plot.at(web.at(1, given)), Silk.NEW, !t.dark, Hue.coral); knot(plot.at(web.at(1, given)), Hue.coral) }
        val a = plot.at(web.at(0, q.p * k)); val b = plot.at(web.at(1, q.q * k)); silk(a, b, Silk.NEW, !t.dark, if (t.dark) Hue.gold else Color(0xFFC98A00)); for (i in 0..1) knot(plot.at(web.at(i, web.inner(i).toDouble())), r = 3.6f); knot(a, Hue.gold); knot(b, Hue.gold)
        val side = { i: Int -> if ((web.dirs[1] > web.dirs[0]) == (i == 0)) 1f else -1f }; pill(set, "${q.p}", past(plot, web, 0, q.p.toDouble(), 0f, 24f * side(0))); pill(set, "${q.q}", past(plot, web, 1, q.q.toDouble(), 0f, 24f * side(1))); if (!grow.busy) { pill(set, num(q.p2), past(plot, web, 0, web.out(0), 0f, 26f * side(0))); pill(set, num(q.truth), past(plot, web, 1, web.out(1), 0f, 28f * side(1)), Color(0xFF7A3B05)); if (given != null && kotlin.math.abs(given - web.out(1)) * plot.scale > 30.dp.toPx() && kotlin.math.abs(given - q.q) * plot.scale > 30.dp.toPx()) pill(set, turn.given!!, past(plot, web, 1, given, 0f, 26f * side(1))) } } }

@Composable
private fun AskKnot(turn: Turn, q: TieNext, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val far = listOf(q.p2, q.truth, q.p.r, q.q.r, q.add).maxOf { it.toDouble() } * 1.22
    val web = remember { val raw = Web(listOf(0.0, q.gap), listOf(q.p, q.q), q.k); val tri = listOf(P.O, raw.at(0, far), raw.at(1, far)); val m = stage.sits(tri, q.lean); raw.turnedBy((m(P(1.0, 0.0)) - m(P.O)).dir, stage.rng.nextBoolean()) }; val look = remember { Look.of(listOf(P.O, web.at(0, far), web.at(1, far))) }
    var d by remember { mutableDoubleStateOf(q.q.toDouble()) }; var moved by remember { mutableStateOf(false) }; var close by remember { mutableStateOf(false) }; val end = d.roundToInt(); val tight = rememberEase(0.0, stage.still); val set = rememberGeo(); val path = remember { Path() }
    fun put(to: Double) { if (!turn.told) { d = to.coerceIn(1.0, far); moved = true } }
    // One step off is as good as the eye can do. Then the numbers have to say it, and the help is counted.
    fun tie() { if (!close && end.r != q.truth && abs((end.r - q.truth).toDouble()) <= 1.0 && num(end.r) !in q.bugAnswers.values) { close = true; moved = false; turn.hints = 2 } else { turn.say(num(end.r), look); tight.go(1.0, 900) } }
    AskPage(turn, t, if (close) "Very close, but it still 'leans' a little. Now use the numbers." else "The first knot went from ${q.p} to '${num(q.p2)}'. Tie the other end so that both threads face the 'same way'.", if (turn.told) afterTie(q, turn) else "", "Tie it", moved, ::tie, tight.busy, pad = { Stepper("${q.q} → $end", "One step in", "One step out", d > 1.5, d < far - 1) { put((end + it).toDouble()) } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(P.O, web.at(0, far), web.at(1, far)), Rect(Offset.Zero, area), with(dens) { 34.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two spokes. One has knots at ${q.p} and ${num(q.p2)}, the other at ${q.q} and, for now, $end"; shows(Seen("KNOT", plot::at, web, d)) }.fingerFor(turn.told, { !turn.told }, { _, by -> val u = plot.at(web.at(1, 1.0)) - plot.at(P.O); put(d + (by.x * u.x + by.y * u.y) / u.getDistanceSquared()) }, { o, tap -> if (tap) { val u = plot.at(web.at(1, 1.0)) - plot.at(P.O); val v = o - plot.at(P.O); put(((v.x * u.x + v.y * u.y) / u.getDistanceSquared()).toDouble()) } })) { plot.ink.clear()
            for (i in 0..1) silk(plot.at(P.O), plot.at(web.at(i, far)), Silk.SPOKE, !t.dark); silk(plot.at(web.at(0, q.p.toDouble())), plot.at(web.at(1, q.q.toDouble())), Silk.OLD, !t.dark); val a = plot.at(web.at(0, web.out(0))); val b = plot.at(web.at(1, end.toDouble())); val real = plot.at(web.at(1, web.out(1)))
            if (turn.told) { if (!turn.right) silk(a, real, Silk.NEW, !t.dark, if (t.dark) Hue.gold else Color(0xFFC98A00)); if (tight.v < 1) slack(path, a, b, plot.at(P.O), (1 - tight.v).toFloat(), if (t.dark) Color.White else Color(0xFF1F4A3E)) else silk(a, b, Silk.NEW, !t.dark, if (turn.right) null else Hue.coral) } else slack(path, a, b, plot.at(P.O), 1f, (if (t.dark) Color.White else Color(0xFF1F4A3E)).copy(alpha = 0.7f))
            for (i in 0..1) knot(plot.at(web.at(i, web.inner(i).toDouble())), r = 3.6f); knot(a, Hue.gold); if (turn.told) { knot(b, if (turn.right) Hue.gold else Hue.coral); if (!turn.right) knot(real, Hue.gold) } else spinner(b)
            val other = { i: Int -> if (q.gap > 0 && (web.dirs[1] > web.dirs[0]) == (i == 0)) 1f else -1f }; pill(set, "${q.p}", past(plot, web, 0, q.p.toDouble(), 0f, 22f * other(0))); pill(set, num(q.p2), past(plot, web, 0, web.out(0), 0f, 24f * other(0))); if (abs(end - q.q) * plot.scale > 26.dp.toPx()) pill(set, "${q.q}", past(plot, web, 1, q.q.toDouble(), 0f, 22f * other(1))); if (end != q.q) pill(set, "$end", past(plot, web, 1, end.toDouble(), 0f, 30f * other(1))) else pill(set, "$end", past(plot, web, 1, q.q.toDouble(), 0f, 30f * other(1)))
            if (turn.told && !turn.right && abs(end - web.out(1)) * plot.scale > 26.dp.toPx()) pill(set, num(q.truth), past(plot, web, 1, web.out(1), 0f, 24f * other(1)), Color(0xFF7A3B05)) } } }

@Composable
private fun AskThread(turn: Turn, q: LongThread, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val fig = remember { val f = q.figure.let { if (stage.rng.nextBoolean()) it.map { p -> P(p.x, -p.y) } else it }; f.map(stage.sits(listOf(f[0], f[3], f[4]), q.lean)) }; val look = remember { Look.of(listOf(fig[0], fig[3], fig[4]), others = 1) }; var text by remember { mutableStateOf("") }; val act = rememberEase(0.0, stage.still); val names = rememberNames(); val k = q.k.toDouble()
    val nums = "${q.a + q.b} is '${num(q.k)} times' ${q.a}, so " + if (q.inward) "${num(q.far)} ÷ ${num(q.k)} = '${num(q.t)}'." else "${num(q.t)} ${times(q.k)} = '${num(q.far)}'."
    val after = if (!turn.told) "" else if (!q.told) (if (turn.right) "Right. Nobody said that both face the same way" else if (turn.bug == Bug.LINE) "${turn.given} only if both face the same way, and nobody said so" else "Nobody said that both face the same way") + ": the outer end can 'slide'." else if (turn.right) nums else when (turn.bug) { Bug.GAP -> (if (!q.inward && q.b < q.a) "${turn.given} is shorter than the thread inside! From the hub it is ${q.a + q.b}, not ${q.b}: ${num(q.t)} ${times(q.k)} = '${num(q.far)}'." else "Measure from the hub: ${q.a + q.b}, not ${q.b}. $nums"); CANT -> nums; else -> if (turn.given == CANT) "The arrows tell you: they face the same way. $nums" else nums }
    AskPage(turn, t, (if (q.inward) "How long is the 'inner' thread?" else "How long is the 'outer' thread?") + if (q.told) " The arrows say: both face the same way." else "", after, "Check", text.isNotEmpty(), { val said = judged(text, q.truth); if (q.told || said == null) turn.type(text, q.truth, look = look) else turn.say(if (said) num(q.truth) else tidy(text), look); if (turn.told) act.go(1.0, 1300) }, act.busy, pad = { Digits(text, "") { text = it; turn.unread = false } }, extra = { Card("Can't tell") { turn.say(CANT, look); act.go(1.0, 1300) } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { fitIn(fig, Rect(Offset.Zero, area), with(dens) { 34.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two spokes from a hub, and two threads across them. From the hub to the first knot ${q.a}, on to the second ${q.b}. The ${if (q.inward) "outer" else "inner"} thread is ${num(if (q.inward) q.far else q.t)}" + if (q.told) ". Both threads face the same way" else ""; shows(Seen("THREAD", plot::at, q)) }) { val plot2 = Plot(plot.rect, plot.bounds); val (o, a, b, c, e) = fig; val col = if (t.dark) Color(0xFFFFFAEE) else t.ink
            val swing = if (q.told || !turn.told) 0.0 else 0.17 * kotlin.math.sin(act.v * Math.PI * 1.5); val e2 = o + (e - o) * (1 + swing); for (p in listOf(c, e)) silk(plot2.at(o), plot2.at(o + (p - o) * 1.1), Silk.SPOKE, !t.dark); silk(plot2.at(a), plot2.at(b), Silk.OLD, !t.dark); silk(plot2.at(c), plot2.at(e2), Silk.NEW, !t.dark, if (turn.told) (if (t.dark) Hue.gold else Color(0xFFB87A00)) else null)
            if (turn.told && q.told && act.busy) { val s = 1 + (k - 1) * act.v; silk(plot2.at(o + (a - o) * s), plot2.at(o + (b - o) * s), Silk.LOOSE, !t.dark) }; for (p in listOf(a, b, c, e2)) knot(plot2.at(p), if (p == c || p == e2) Hue.gold else Color(0xFFF7FBF6)); knot(plot2.at(o), Color(0xFFF7FBF6), 5.5f)
            plot2.ink.line(plot2.at(o), plot2.at(c), 3f); plot2.ink.line(plot2.at(o), plot2.at(e), 3f); plot2.ink.line(plot2.at(a), plot2.at(b), 5f); plot2.ink.line(plot2.at(c), plot2.at(e2), 6f); if (q.told) { arrows(plot2, a, b, 1, if (t.dark) Hue.gold else Hue.teal, at = 0.24); arrows(plot2, c, e, 1, if (t.dark) Hue.gold else Hue.teal, at = 0.24) }
            val hub = centroid(listOf(o, c, e)); val ask = if (turn.told) (if (q.told) q.answer else "?") else "?"; val lit = if (t.dark) Hue.gold else Hue.teal
            names(plot2, names, onSide("${q.a}", o, a, hub, col), onSide("${q.b}", a, c, hub, col), onSide(if (q.inward) ask else num(q.t), a, b, null, if (q.inward) lit else col, if (q.inward) 22f else 17f), onSide(if (q.inward) num(q.far) else ask, c, e2, o, if (q.inward) col else lit, if (q.inward) 17f else 22f), paper = t.mid) } } }

@Composable
private fun AskLine(turn: Turn, q: TrueLine, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val far = max(q.p2, q.q2) * 1.15; val web = remember { val raw = Web(listOf(0.0, q.gap), listOf(q.p, q.q), 1.r); val m = stage.sits(listOf(P.O, raw.at(0, far), raw.at(1, far)), q.lean); raw.turnedBy((m(P(1.0, 0.0)) - m(P.O)).dir, stage.rng.nextBoolean()) }; val look = remember { Look.of(listOf(P.O, web.at(0, far), web.at(1, far))) }; val act = rememberEase(0.0, stage.still); val set = rememberGeo()
    val k = q.p2.r / q.p.r; val should = q.q.r * k; val after = if (q.same) "${q.p2} is '${num(k)} times' ${q.p}, and ${q.q2} is ${num(k)} times ${q.q}. So they face the same way." else (if (turn.bug == Bug.ADD) "Adding ${q.p2 - q.p} to both is not enough. " else "") + "${q.p2} is '${num(k)} times' ${q.p}, but ${num(k)} times ${q.q} is ${num(should)}, not ${q.q2}."
    fun say(x: String) { turn.say(x, look, guess = 0.5); act.go(1.0, 1100) }
    AskPage(turn, t, "Will the thread from ${q.p2} to ${q.q2} face the 'same way' as the thread from ${q.p} to ${q.q}?", after, busy = act.busy, pad = { Line { Card("Yes, the same way") { say(YES) }; Card("No, it will lean") { say(NO) } } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(P.O, web.at(0, far), web.at(1, far)), Rect(Offset.Zero, area), with(dens) { 38.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two spokes. One has knots at ${q.p} and ${q.p2}, the other at ${q.q} and ${q.q2}" }) { plot.ink.clear(); for (i in 0..1) silk(plot.at(P.O), plot.at(web.at(i, far)), Silk.SPOKE, !t.dark)
            fun run(x: Double, y: Double, c: Color?, v: Double) { val a = plot.at(web.at(0, x)); val b = plot.at(web.at(1, y)); if (v > 0) silk(a, a + (b - a) * v, Silk.NEW, !t.dark, c) }
            run(q.p.toDouble(), q.q.toDouble(), null, within(act.v, 0.0, 0.5)); run(q.p2.toDouble(), q.q2.toDouble(), if (q.same) Hue.teal else Hue.coral, within(act.v, 0.4, 0.9)); if (!q.same && act.v > 0.9) dashed(plot.at(web.at(0, q.p2.toDouble())), plot.at(web.at(1, should.toDouble())), t.ink, 2f)
            val s = if (web.dirs[1] > web.dirs[0]) 1f else -1f; for ((i, x) in listOf(0 to q.p, 0 to q.p2, 1 to q.q, 1 to q.q2)) { knot(plot.at(web.at(i, x.toDouble())), if (x == q.p || x == q.q) Color(0xFFF7FBF6) else Hue.gold); pill(set, "$x", past(plot, web, i, x.toDouble(), 0f, 26f * if (i == 0) s else -s)) } } } }

// ------------------------------------------------------------------------------------------------ two triangles

/** Two figures at one scale in one plane, beside each other or one above the other, whichever shows them bigger. */
internal class Pair2(val a: List<P>, val b: List<P>, val plot: Plot)
/** The same picture, moving in on [ps] while [v] goes from 0 to 1. */
internal fun Pair2.near(ps: List<P>, area: Size, pad: Float, v: Double): Plot { if (v <= 0) return Plot(plot.rect, plot.bounds); val to = fitIn(ps, Rect(Offset.Zero, area), pad).bounds; val w = within(v, 0.3, 1.0); return Plot(plot.rect, Span(mix(plot.bounds.lo, to.lo, w), mix(plot.bounds.hi, to.hi, w))) }
internal fun sideBySide(a: List<P>, b: List<P>, area: Size, pad: Float): Pair2 { val s = Span.of(a); val u = Span.of(b); val w = area.width - 2 * pad; val h = area.height - 2 * pad; val gap = pad * 1.1f
    val row = min((w - gap) / (s.w + u.w), h / max(s.h, u.h)); val col = min(w / max(s.w, u.w), (h - gap) / (s.h + u.h)); val k = max(row, col).coerceAtLeast(0.01); val g = gap / k
    val (ca, cb) = if (row >= col) { val left = -(s.w + g + u.w) / 2; P(left + s.w / 2, 0.0) to P(left + s.w + g + u.w / 2, 0.0) } else { val top = (s.h + g + u.h) / 2; P(0.0, top - s.h / 2) to P(0.0, top - s.h - g - u.h / 2) }
    val r = Rect(pad, pad, area.width - pad, area.height - pad); val half = P(r.width / k / 2, r.height / k / 2); return Pair2(a.map { it - s.mid + ca }, b.map { it - u.mid + cb }, Plot(r, Span(-half, half))) }
private fun List<P>.mirrored(yes: Boolean) = if (yes) map { P(-it.x, it.y) } else this
/** How far the second lies turned from the first, 0 to 180. */
private fun apart(a: List<P>, b: List<P>, flip: Boolean): Double { val u = (a[1] - a[0]).dir; val v = (b[1] - b[0]).dir; val d = abs((if (flip) 180 - u else u) - v) % 360; return min(d, 360 - d) }

@Composable
private fun AskSame(turn: Turn, q: SameShape, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val set = rememberNames(); val path = remember { Path() }; val fly = rememberEase(0.0, stage.still)
    // The first triangle has corners a at 0 and 1. The second one lists its corners so that equal ones stand at equal places where it can.
    val made = remember { val a = triangle(q.a.first.toDouble(), q.a.second.toDouble(), 7.0); val la = listOf(q.a.first, q.a.second, 180 - q.a.first - q.a.second); val lb = listOf(q.b.first, q.b.second, 180 - q.b.first - q.b.second); val order = if (q.same) la.map { lb.indexOf(it) } else listOf(0, 1, 2); val raw = triangle(q.b.first.toDouble(), q.b.second.toDouble(), 1.0); val big = raw.map { it * (10.5 / raw.indices.maxOf { i -> raw[i] far raw[(i + 1) % 3] }) }
        val x = a.map { it * (6.6 / a.indices.maxOf { i -> a[i] far a[(i + 1) % 3] }) }; Triple(x.map(stage.sits(x, 0.0)), big.mirrored(q.flip).let { b -> b.map(stage.sits(b, q.lean)) }, order) }; val (one, two, order) = made; val look = remember { Look.of(two) }; val turned = remember { apart(one, order.map { two[it] }, q.flip) }
    val la = three(q.a); val lb = three(q.b); fun list(x: List<Int>) = "${x[0]}°, ${x[1]}° and ${x[2]}°"
    val after = if (q.same) (if (turn.right) "Yes: " else if (turn.bug == Bug.FACE) "It is only turned${if (q.flip) " and flipped" else ""}. " else "") + (if (turn.right) "both" else "Both") + " have ${list(la)}. Same corners, 'same shape'." else (if (turn.bug == Bug.ONE) "One equal corner is not enough. " else "") + "One has ${list(la)}; the other ${list(lb)}."
    fun say(x: String) { turn.say(x, look, turned, 0.5); fly.go(1.0, 1500) }
    AskPage(turn, t, "One is small and one is big. Are they the 'same shape'?", after, busy = fly.busy, pad = { Line { Card("The same shape", size = 18) { say(YES) }; Card("Not the same", size = 18) { say(NO) } } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val both = remember(area) { sideBySide(one, two, area, with(dens) { 30.dp.toPx() }) }
        val move = remember(both) { if (q.same) carry(both.a, order.map { both.b[it] }, mayGrow = true, slack = 0.02) else { val i = listOf(q.a.first, q.a.second, 180 - q.a.first - q.a.second).let { x -> val y = listOf(q.b.first, q.b.second, 180 - q.b.first - q.b.second); x.indices.firstOrNull { x[it] in y }?.let { it to y.indexOf(x[it]) } } ?: (0 to 0); onto(both.a, i.first, both.b, i.second) } }
        val laid = remember(move) { both.b + (if (move != null) both.a.map(move::apply) else emptyList()) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two triangles. One has corners of ${q.a.first}° and ${q.a.second}°, the other of ${q.b.first}° and ${q.b.second}°" }) { val plot = both.near(laid, area, 30.dp.toPx(), fly.v)
            piece(path, plot, both.b, Color(0xFFBFE3DC)); val a = both.a.map { if (fly.v > 0 && move != null) move.part(it, fly.v) else it }; if (fly.v > 0) { path.again(3, true) { plot.at(both.a[it]) }; drawPath(path, t.ink.copy(alpha = 0.10f * (1 - fly.v).toFloat())) }
            piece(path, plot, a, Hue.sun.copy(alpha = if (fly.v > 0) 0.78f else 1f)); val tags = ArrayList<Tag>()
            fun mark(ps: List<P>, i: Int, deg: Int, c: Color) { corner(plot, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], c, fill = false); tags += inCorner("$deg°", ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], color = Hue.card, key = "$c$i") }
            if (fly.v == 0.0) { mark(a, 0, q.a.first, Hue.CORNER[0]); mark(a, 1, q.a.second, Hue.CORNER[0]) }; mark(both.b, 0, q.b.first, Hue.CORNER[1]); mark(both.b, 1, q.b.second, Hue.CORNER[1]); if (turn.told) { mark(both.b, 2, 180 - q.b.first - q.b.second, Hue.CORNER[2]) }; names(plot, set, tags, t.mid) } } }
/** The move that puts corner [i] of [a] on corner [j] of [b], one side along one side, growing it so that these sides are equal. */
internal fun onto(a: List<P>, i: Int, b: List<P>, j: Int): org.navgurukul.geometry.core.geo.Move? { val left = org.navgurukul.geometry.core.geo.signedArea(a) * org.navgurukul.geometry.core.geo.signedArea(b) > 0; val a2 = a[(i + 1) % 3]; val b2 = b[(j + if (left) 1 else 2) % 3]
    val g = org.navgurukul.geometry.core.geo.Move.slide(b[j] - a[i]) then org.navgurukul.geometry.core.geo.Move.spin(b[j], (b2 - b[j]).dir - (a2 - a[i]).dir) then org.navgurukul.geometry.core.geo.Move.grow(b[j], (b2 far b[j]) / (a2 far a[i])); return if (left) g else g then org.navgurukul.geometry.core.geo.Move.STAY }

@Composable
private fun AskCorner(turn: Turn, q: GrownCorner, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val names = rememberNames(); val path = remember { Path() }; val fly = rememberEase(0.0, stage.still); var text by remember { mutableStateOf("") }; val small = remember { val raw = triangle(q.a.toDouble(), q.b.toDouble(), 6.0); raw.map(stage.sits(raw, q.lean)) }; val big = remember { small.map { it * q.k.toDouble() } }; val look = remember { Look.of(small) }
    AskPage(turn, t, "This triangle 'grows', and every side becomes ${num(q.k)} times as long. How big is the marked corner then?", (if (turn.bug == Bug.BIG) "${turn.given} would open much wider. " else if (turn.right) "Yes. " else "") + "The sides grow, the corners do 'not': still ${q.a}°.", "Check", text.isNotEmpty(), { turn.type(text, q.a.r, "°", look); fly.go(1.0, 1200) }, fly.busy, pad = { Digits(text, "", "°") { text = it; turn.unread = false } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val both = remember(area) { sideBySide(small, big, area, with(dens) { 22.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A small triangle with a corner of ${q.a}°, and the same triangle grown" }) { val plot = both.near(both.b, area, 22.dp.toPx(), fly.v); val b = both.b; val a = both.a.map { it + (b[0] - both.a[0]) * fly.v }
            piece(path, plot, b, Color(0xFFBFE3DC)); if (fly.v < 1) corner(plot, b[1], b[0], b[2], Hue.CORNER[0], size = 30.dp); piece(path, plot, a, Hue.sun.copy(alpha = if (fly.v > 0) 0.85f else 1f)); corner(plot, a[1], a[0], a[2], Hue.CORNER[0], size = 24.dp)
            names(plot, names, listOfNotNull(inCorner("${q.a}°", a[1], a[0], a[2], color = Hue.card, key = "a"), if (turn.told) null else inCorner("?", b[1], b[0], b[2], color = Hue.CORNER[0], size = 22f, key = "b")), t.mid) } } }

@Composable
private fun AskSide(turn: Turn, q0: WhichSide, t: Tone, onDone: () -> Unit) { val stage = turn.stage; val names = rememberNames(); val path = remember { Path() }; val fly = rememberEase(0.0, stage.still); var text by remember { mutableStateOf("") }
    val small = remember { val raw = sided(q0.s[0].toDouble(), q0.s[1].toDouble(), q0.s[2].toDouble()); raw.map(stage.sits(raw, 0.0)) }; val big = remember { val raw = sided(q0.s[0].toDouble(), q0.s[1].toDouble(), q0.s[2].toDouble()).map { it * q0.k.toDouble() }.mirrored(q0.flip); raw.map(stage.sits(raw, q0.lean)) }; val q = remember { q0.posed(small, big).also { turn.q = it } }; val look = remember { Look.of(big) }; val turned = remember { apart(small, big, q0.flip) }
    val so = "${q.s[q.given]} → ${num(q.know)} is ${times(q.k)}, so ${q.s[q.asked]} → '${num(q.truth)}'."
    AskPage(turn, t, "These two are the 'same shape'. How long is the side marked '?'", if (turn.right) "Pair the sides that face equal corners: $so" else if (turn.bug == Bug.PAGE) "Those two only lie in the same place on the page. Pair by 'corners': $so" else if (turn.bug == Bug.ADD) "Adding bends the corners. $so" else "Pair the sides that face equal corners: $so", "Check", text.isNotEmpty(), { turn.type(text, q.truth, look = look, turned = turned); fly.go(1.0, 1500) }, fly.busy, pad = { Digits(text, "") { text = it; turn.unread = false } }, onDone = onDone) { area ->
        val dens = LocalDensity.current; val both = remember(area) { sideBySide(small, big, area, with(dens) { 27.dp.toPx() }) }; val move = remember(both) { carry(both.a, both.b, mayGrow = true, slack = 0.02) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A small triangle with sides ${q.s.joinToString(", ")}, and a bigger one of the same shape. One of its sides is ${num(q.know)}" }) { val plot = both.near(both.b, area, 40.dp.toPx(), fly.v); val b = both.b; val a = both.a.map { if (fly.v > 0 && move != null) move.part(it, fly.v) else it }; val c = centroid(b); val m = centroid(a); val lit = if (turn.told) 1f else 0f
            piece(path, plot, b, Color(0xFFBFE3DC)); piece(path, plot, a, Hue.sun.copy(alpha = if (fly.v > 0) 0.6f else 1f)); if (q.marked || turn.told) for (i in 0..2) { corner(plot, b[(i + 1) % 3], b[i], b[(i + 2) % 3], Hue.CORNER[i], i + 1, fill = false); if (fly.v < 1) corner(plot, a[(i + 1) % 3], a[i], a[(i + 2) % 3], Hue.CORNER[i], i + 1, fill = false) }
            fun two(ps: List<P>, i: Int) = facing(ps, i);
            if (lit > 0) for ((i, col) in listOf(q.given to Hue.plum, q.asked to Hue.coral)) { val (x, y) = two(b, i); drawLine(col, plot.at(x), plot.at(y), 5.dp.toPx(), StrokeCap.Round) }
            val tags = ArrayList<Tag>(); if (fly.v == 0.0) for (i in 0..2) two(a, i).let { (x, y) -> tags += onSide("${q.s[i]}", x, y, m, Hue.card, key = "a$i") }; two(b, q.given).let { (x, y) -> tags += onSide(num(q.know), x, y, c, Hue.card, key = "g") }; two(b, q.asked).let { (x, y) -> tags += onSide(if (turn.told) num(q.truth) else "?", x, y, c, t.glow, 22f, "q") }; names(plot, names, tags, t.mid) } } }

// ------------------------------------------------------------------------------------------------ far things

/** Something tall, drawn [h] pixels high with its foot at [o]. */
internal fun DrawScope.tall(name: String, o: Offset, h: Float, path: Path, ink: Color = Color(0xFF2E4A3F)) { val top = o - Offset(0f, h); val w = h * 0.16f
    when (name) { "tree" -> { drawLine(Color(0xFF6B4428), o, o - Offset(0f, h * 0.45f), h * 0.07f, StrokeCap.Butt); for ((x, y, r) in listOf(Triple(-0.1f, 0.5f, 0.14f), Triple(0.1f, 0.52f, 0.14f), Triple(0f, 0.62f, 0.19f), Triple(-0.06f, 0.79f, 0.13f), Triple(0.06f, 0.79f, 0.13f), Triple(0f, 0.88f, 0.12f))) drawCircle(Color(0xFF3F8A5C), r * h, o + Offset(x * h, -y * h)); drawCircle(Color(0xFF5BA873), 0.11f * h, o + Offset(-0.05f * h, -0.7f * h)) }
        "lighthouse", "rocket", "statue" -> { val c = when (name) { "lighthouse" -> Color(0xFFE0533D); "rocket" -> Color(0xFF7B8CA5); else -> Color(0xFFA9B4A6) }; path.rewind(); path.moveTo(o.x - w * 0.8f, o.y); path.lineTo(o.x - w * 0.45f, top.y + h * 0.16f); path.lineTo(o.x + w * 0.45f, top.y + h * 0.16f); path.lineTo(o.x + w * 0.8f, o.y); path.close(); drawPath(path, c); if (name == "lighthouse") for (i in 0..1) drawRect(Color.White, Offset(o.x - w * 0.6f, o.y - h * (0.3f + 0.28f * i)), Size(w * 1.2f, h * 0.1f)); path.rewind(); path.moveTo(o.x - w * 0.55f, top.y + h * 0.16f); path.lineTo(top.x, top.y); path.lineTo(o.x + w * 0.55f, top.y + h * 0.16f); path.close(); drawPath(path, ink) }
        "house" -> { val s = h * 0.21f; drawRect(Color(0xFFF7DDA8), Offset(o.x - s, o.y - h * 0.84f), Size(2 * s, h * 0.84f)); path.rewind(); path.moveTo(o.x - s * 1.18f, o.y - h * 0.82f); path.lineTo(o.x, top.y); path.lineTo(o.x + s * 1.18f, o.y - h * 0.82f); path.close(); drawPath(path, Color(0xFFB5371F)); drawRect(Color(0xFF2F6F73), Offset(o.x - s * 0.72f, o.y - h * 0.24f), Size(s * 0.6f, h * 0.24f)); drawRect(Color(0xFF8EC7CF), Offset(o.x + s * 0.1f, o.y - h * 0.22f), Size(s * 0.6f, h * 0.11f)); for (y in listOf(0.44f, 0.68f)) for (x in listOf(-0.72f, 0.1f)) drawRect(Color(0xFF8EC7CF), Offset(o.x + x * s, o.y - h * y), Size(s * 0.6f, h * 0.12f)) }
        else -> { val k = if (name == "water tower") 0.72f else 1f; for (s in listOf(-1f, 1f)) drawLine(ink, o + Offset(s * w * 0.7f, 0f), o + Offset(s * w * 0.18f, -h * k), max(2f, h * 0.022f)); for (i in 0..4) { val y = h * k * (0.08f + i * 0.18f); val x = w * (0.7f - 0.52f * (0.08f + i * 0.18f)); drawLine(ink, o + Offset(-x, -y), o + Offset(x, -y - h * 0.09f), max(1.5f, h * 0.013f)) }
            if (name == "water tower") drawRoundRect(Color(0xFF3C7FA6), Offset(o.x - w, top.y), Size(2 * w, h * 0.29f), CornerRadius(h * 0.07f)) else if (name == "floodlight") drawRect(Color(0xFFFFD45E), Offset(o.x - w * 0.6f, top.y), Size(w * 1.2f, h * 0.1f)) else if (name == "windmill") for (i in 0..2) { val a = Math.toRadians(90.0 + 120 * i); val hub = o - Offset(0f, h * 0.76f); drawLine(Color(0xFF7D8C86), hub, hub + Offset(kotlin.math.cos(a).toFloat(), -kotlin.math.sin(a).toFloat()) * (h * 0.24f), h * 0.035f, StrokeCap.Round) } } } }

@Composable
private fun AskShadow(turn: Turn, q: Shadow, t: Tone, onDone: () -> Unit) { var text by remember { mutableStateOf("") }; val flip = remember { turn.stage.rng.nextBoolean() }; val truth = (if (q.backwards) q.far.r else q.high) / 100.r
    AskPage(turn, t, askShadow(q), afterShadow(q, turn), "Check", text.isNotEmpty(), { turn.type(text, truth) }, pad = { Digits(text, "", "m") { text = it; turn.unread = false } }, onDone = onDone) { area -> ShadowPicture(q, turn, t, flip, area) } }
/** A stick, something tall and one sun. Afterwards also what the learner said: its own sunbeam, slanting another way. */
@Composable
private fun ShadowPicture(q: Shadow, turn: Turn, t: Tone, flip: Boolean, area: Size) { val names = rememberNames(); val set = rememberGeo(); val path = remember { Path() }; val told = turn.told
    val dens = LocalDensity.current; val h = q.high.toDouble(); val way = q.far.toDouble(); val broad = h * if (q.thing == "tree") 0.24 else 0.17; val s = if (flip) -1.0 else 1.0; val stick = P(s * (way + 0.22 * min(h, way) + way * 0.12), 0.0)
    val mine = if (!told || turn.right) null else org.navgurukul.geometry.core.geo.Exact.parse(turn.given ?: "")?.toDouble()?.times(100)?.takeIf { it > 1 && it < 1.7 * (if (q.backwards) way else h) }; val myHigh = if (q.backwards) h else mine ?: h; val myWay = if (q.backwards) mine ?: way else way
    // The number of the height stands beside the thing, on the side without a shadow, clear of its leaves.
    val plot = remember(area, told) { val d = dens.density; val side = 74 * d; val thin = 16 * d; val ground = area.height - max(46 * d, area.height * 0.2f); val left = if (flip) thin else side; val right = area.width - if (flip) side else thin; val far = max(stick.x * s + q.shade, myWay); val high = max(h, myHigh)
        val k = min((right - left) / (far + broad), (ground - 44 * d).toDouble() / high); fitIn(listOf(P(-s * broad, 0.0), P(far * s, high)), Rect(left, ground - (high * k).toFloat(), right, ground), 0f) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A ${q.thing} and a stick, each with its shadow. The stick is ${q.said(q.stick.r, true)} tall and its shadow ${q.said(q.shade.r, true)}. " + if (q.backwards) "The ${q.thing} is ${q.said(q.high, false)} tall" else "The shadow of the ${q.thing} is ${q.said(q.far.r, false)}"; shows(Seen("SHADOW", plot::at, q)) }) { val p = plot; p.ink.clear(); val y = p.at(P.O).y; val foot = p.at(P.O); drawRect(Color(0xFFB9CE9C), Offset(0f, y), Size(size.width, size.height - y)); val sun = Offset(if (flip) size.width - 26.dp.toPx() else 26.dp.toPx(), 24.dp.toPx()); drawCircle(Color(0x55FFC93C), 24.dp.toPx(), sun); drawCircle(Color(0xFFFFC93C), 14.dp.toPx(), sun)
        tall(q.thing, foot, p.px(h), path); drawLine(Color(0xFF8E3B1F), p.at(stick), p.at(stick + P(0.0, q.stick.toDouble())), 4.dp.toPx(), StrokeCap.Butt)
        for ((at, up, len) in listOf(Triple(P.O, h, way), Triple(stick, q.stick.toDouble(), q.shade.toDouble()))) { val e = at + P(s * len, 0.0); drawLine(Color(0xAA25402F), p.at(at), p.at(e), 6.dp.toPx(), StrokeCap.Butt); dashed(p.at(at + P(0.0, up)), p.at(e), Color(0xFFC47A00), 2f); p.ink.line(p.at(at), p.at(e), 3.dp.toPx()); p.ink.line(p.at(at + P(0.0, up)), p.at(e), 2f); p.ink.line(p.at(at), p.at(at + P(0.0, up)), if (up == h) p.px(broad) else 4f) }
        if (mine != null) { val a = p.at(P(0.0, myHigh)); val b = p.at(P(s * myWay, 0.0)); drawLine(Hue.coral, a, b, 3.dp.toPx(), StrokeCap.Round); drawCircle(Hue.coral, 5.dp.toPx(), if (q.backwards) b else a) }
        val open = if (told) "${q.answer} m" else "?"; val bar = foot.x - s.toFloat() * (p.px(broad) + 38.dp.toPx()); val top = p.at(P(0.0, h)).y; drawLine(Hue.card, Offset(bar, y - 1.dp.toPx()), Offset(bar, top), 2.dp.toPx()); for (v in listOf(y - 1.dp.toPx(), top)) drawLine(Hue.card, Offset(bar - 7.dp.toPx(), v), Offset(bar + 7.dp.toPx(), v), 2.dp.toPx())
        pill(set, if (q.backwards) q.said(q.high, false) else open, Offset(bar, (y + top) / 2), if (q.backwards) Hue.paper else Color(0xFF7A3B05), if (q.backwards) Hue.card else Color(0xFFFFF7E2), if (q.backwards) 17 else 20)
        names(p, names, onSide(if (q.backwards) open else q.said(q.far.r, false), P.O, P(s * way, 0.0), P(s * way * 0.4, h), if (q.backwards) t.glow else Hue.card, if (q.backwards) 21f else 17f), near(q.said(q.stick.r, true), stick + P(0.0, q.stick.toDouble()), 90.0, Hue.card), onSide(q.said(q.shade.r, true), stick, stick + P(s * q.shade, 0.0), stick + P(0.0, q.stick.toDouble() * 2), Hue.card), paper = Color(0xFFDDE8CF)) } }

@Composable
private fun AskPhone(turn: Turn, q: PhoneHides, t: Tone, say: String, onDone: () -> Unit) { var text by remember { mutableStateOf("") }; val after = (if (turn.right) "${q.arm} phones along, 1 phone up. So " else "With '${turn.given}', the line of sight misses the phone's top. It is ${q.arm} along, 1 up: ") + "${q.steps} steps along, '${num(q.high)} steps' up."
    if (!q.seen) AskPlates(turn, t, say, { after }, q.high, listOf("arm" to "${q.arm} phones", "way to the ${q.thing}" to "${q.steps} steps", "height" to "? steps"), "steps", onDone) { PhonePicture(q, turn, it) }
    else AskPage(turn, t, say, after, "Check", text.isNotEmpty(), { turn.type(text, q.high) }, pad = { Digits(text, "", "steps") { text = it; turn.unread = false } }, onDone = onDone) { area -> PhonePicture(q, turn, area) } }
/** From the side; afterwards, above it, what the eye sees. A wrong height gets its own line of sight, which misses the top of the phone. */
@Composable
private fun PhonePicture(q: PhoneHides, turn: Turn, area: Size) { val set = rememberGeo(); val path = remember { Path() }; val dens = LocalDensity.current; val told = turn.told; val high = q.high.toDouble(); val steps = q.steps.toDouble(); val mine = if (!told || turn.right) null else org.navgurukul.geometry.core.geo.Exact.parse(turn.given ?: "")?.toDouble()?.takeIf { it > 0 && it < 2 * high }; val most = max(high, mine ?: 0.0)
    val top = if (told) lowTop(most, steps, area, dens.density) else 0f; val plot = remember(area, told) { lowPlot(most, steps, area, top, dens.density) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "From the side: someone holding a phone up at arm's length, and a ${q.thing} ${q.steps} steps away" }) { if (told) { eyeView(path, Rect(0f, 0f, size.width, top), q.thing, 1.0, eyeUp(high) * q.arm / steps); drawLine(Color(0xFF7A5228), Offset(0f, top), Offset(size.width, top), 3.dp.toPx()) }
        sideView(set, path, plot, high, steps, q.arm.toDouble(), q.thing, "${q.steps} steps", if (told) "${num(q.high)} steps" else "?"); if (mine != null) { val a = plot.at(P(0.0, eyeUp(high))); val b = plot.at(P(steps, mine)); dashed(a, b, Hue.coral, 2.5f); drawCircle(Hue.coral, 5.dp.toPx(), b) } } }
/** Where a side view under an eye view begins, so that neither leaves an empty band. */
internal fun lowTop(high: Double, steps: Double, area: Size, d: Float): Float { val k = (area.width - 36 * d) / (steps + high * 0.2 + 0.4); return (area.height - (high * k).toFloat() - 56 * d).coerceIn(area.height * 0.40f, area.height * 0.70f) }
/** The side view in what is left under [top], with room for words below its ground. */
internal fun lowPlot(high: Double, steps: Double, area: Size, top: Float, d: Float) = fitIn(listOf(P(-0.4, 0.0), P(steps + high * 0.2, high)), Rect(0f, top + 4 * d, area.width, area.height - 18 * d), 18 * d)

/**
 * Someone holding a phone up at arm's length before something [high] steps tall, [steps] away, seen from the side, with both lines of sight. The arm is drawn as long as [armShare] of the way,
 * so that both triangles can be seen. [reach] is how far the upper line has run on past the phone, 0 to 1; the thing is drawn [drawn] steps tall; [lean] degrees is how far the phone's top is tipped away; [up] is how high the eye is.
 */
internal fun DrawScope.sideView(set: GeoSetter, path: Path, plot: Plot, high: Double, steps: Double, arm: Double, thing: String, below: String, beside: String, armShare: Double = 0.24, share: Double = high * arm / steps, note: String = "1 phone", armNote: String = "arm: ${one(arm)} phones", drawn: Double = high, reach: Double = 1.0, lean: Double = 0.0, lit: Int = -1, up: Double = eyeUp(high)) { val e = P(0.0, up); val f = P(steps, 0.0); val t = P(steps, high)
    val eye = plot.at(e); val foot = plot.at(f); val ground = foot.y; drawRect(Color(0x40806030), Offset(0f, ground), Size(size.width, size.height - ground)); if (drawn > 0) tall(thing, foot, plot.px(drawn), path)
    val b = mix(e, f, armShare); val c = mix(e, t, armShare); val end = mix(c, t, reach); if (reach >= 1 && lean == 0.0) { path.rewind(); path.moveTo(eye.x, eye.y); path.lineTo(foot.x, foot.y); path.lineTo(plot.at(t).x, plot.at(t).y); path.close(); drawPath(path, Color(0x40F9B233)) }
    drawLine(Hue.card, eye, foot, 2.dp.toPx()); drawLine(Hue.card, eye, plot.at(end), 2.dp.toPx()); if (lit >= 0) drawLine(Hue.gold, foot, plot.at(t), 4.dp.toPx())
    // The one who looks: a head round the eye, a shirt, two legs.
    val h = ground - eye.y; val r = (h * 0.16f).coerceIn(5.dp.toPx(), 13.dp.toPx()); val hip = eye.y + h * 0.58f; drawLine(Color(0xFF3B2A5A), Offset(eye.x - r * 0.35f, hip), Offset(eye.x - r * 0.5f, ground), r * 0.6f, StrokeCap.Round); drawLine(Color(0xFF3B2A5A), Offset(eye.x + r * 0.2f, hip), Offset(eye.x + r * 0.45f, ground), r * 0.6f, StrokeCap.Round); drawLine(Color(0xFF0D7F74), Offset(eye.x - r * 0.1f, eye.y + r * 1.7f), Offset(eye.x - r * 0.1f, hip), r * 1.5f, StrokeCap.Round); drawCircle(Color(0xFF9A5B36), r, Offset(eye.x - r * 0.35f, eye.y)); drawArc(Color(0xFF24160F), 150f, 190f, true, Offset(eye.x - r * 1.45f, eye.y - r * 1.12f), Size(r * 2.2f, r * 2.0f))
    val low = plot.at(b); val full = plot.px(high * armShare / share); val tip = low + Offset(kotlin.math.sin(Math.toRadians(lean)).toFloat(), -kotlin.math.cos(Math.toRadians(lean)).toFloat()) * full; drawLine(Color(0xFF9A5B36), Offset(eye.x, eye.y + r * 2f), low + Offset(0f, 3.dp.toPx()), r * 0.5f, StrokeCap.Round); drawLine(Hue.card, low, tip, 7.dp.toPx(), StrokeCap.Round); if (lean == 0.0) drawLine(Hue.gold, low, plot.at(c), 3.dp.toPx(), StrokeCap.Round)
    drawCircle(Color.White, 4.dp.toPx(), eye); drawCircle(Hue.card, 2.4f.dp.toPx(), eye + Offset(0.8f.dp.toPx(), 0f)); if (note.isNotEmpty()) pill(set, note, Offset(tip.x, tip.y - 17.dp.toPx()), size = 14); val under = ground + 18.dp.toPx(); if (armNote.isNotEmpty()) pill(set, armNote, Offset((eye.x + low.x) / 2 + 12.dp.toPx(), under), size = 14); if (below.isNotEmpty()) pill(set, below, Offset((low.x + foot.x) / 2 + 26.dp.toPx(), under), size = 15); if (beside.isNotEmpty()) pill(set, beside, Offset(foot.x - 30.dp.toPx() - plot.px(high) * 0.2f, plot.at(P(steps, high * 0.52)).y), Color(0xFF8E2A14), size = 17) }
/** How high above the ground, in steps, the eye is drawn: 1.5 m, or less before something low. */
internal fun eyeUp(high: Double) = min(2.1, high * 0.5)
