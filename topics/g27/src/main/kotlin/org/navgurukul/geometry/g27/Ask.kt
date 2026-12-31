package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.measure
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// One question. What was answered is drawn as it would really be, to size; then the true thing.

/** How the figure of a question sits: turned by [turn], a little smaller for some eyes, and thin lines that only crowd it. */
internal class Seen(val turn: Double, val look: Look?, val size: Double = 1.0, val spare: List<Double> = emptyList(), val ox: Double = 0.0, val oy: Double = 0.0)
internal fun seen(task: Task, stage: Stage): Seen { val plain = Seen(stage.rng.nextDouble() * 360, null)
    val ps: List<P> = when (task) { is Task.Halves -> { val a = P(-task.c / 2.0, Rim.out(task.r, task.c.toDouble())); listOf(a, P(-a.x, a.y), P(0.0, -task.r)) }; is Task.Nearer -> if (!task.drawn) return plain else { val i = task.cs.indexOf(task.cs.max()); val (a, b) = lay(task.r.toDouble(), task.cs[i].toDouble(), task.degs[i]); listOf(a, b, P.polar(task.r.toDouble(), task.degs[i] + 180)) }
        is Task.Same -> { val (a, b) = lay(task.r, task.c.toDouble(), 90.0); listOf(a, b, P(0.0, -task.r)) }; is Task.Pieces -> listOf(P(-1.0, 0.0), P(1.0, 0.0), P(0.0, 0.8)); is Task.Pin -> { val v = task.dots?.map { P.polar(1.0, it) } ?: listOf(P.polar(1.0, task.from), P.polar(1.0, task.from + task.by), P.polar(1.0, task.from + task.by / 2)); v }
        is Task.Full -> if (!task.drawn) return plain else listOf(P(-task.a, task.d), P(task.a, task.d), P(0, -task.r)); is Task.Gap -> if (!task.drawn) return plain else listOf(P(-task.a, 0), P(task.a, 0), P(0, task.h)); else -> return plain }
    val look = stage.pose(); val f = look.posing(ps, stage.rng); val turn = (f(P(1, 0)) - f(P.O)).dir; val size = 1 - 0.24 * look.small; val room = ps.maxOf { a -> ps.maxOf { it far a } } / size * 1.1; val most = if (task is Task.Halves || task is Task.Full || task is Task.Same) look.extras.coerceAtMost(3) else 0; val spare = List(most) { stage.rng.nextDouble() * 360 }
    return Seen(turn, Look.of(ps.map { spin(it, P.O, turn) }, room = room, others = most), size, spare, stage.rng.nextDouble(-1.0, 1.0), stage.rng.nextDouble(-1.0, 1.0)) }
/** The ends of a thread [c] long with its knot in direction [deg]. */
internal fun lay(r: Double, c: Double, deg: Double): Pair<P, P> { val h = Rim.half(r, c); return P.polar(r, deg + h) to P.polar(r, deg - h) }

private enum class Turn { ASK, OFF, WHY }
private val Task.bare get() = when (this) { is Task.Nearer -> !drawn; is Task.Many -> told; is Task.Full -> !drawn; is Task.Gap -> !drawn; else -> false }

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) = key(q) { val k = rememberKit(); val names = rememberNames(); val sound = LocalSounds.current; val task = q.task; val see = remember { seen(task, stage) }
    var phase by remember { mutableStateOf(Turn.ASK) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Double?>(null) }; var hint by remember { mutableIntStateOf(0) }; var pin by remember { mutableStateOf<P?>(null) }
    // The picture reads how far the movement has come while it is drawn; the buttons only hear when it is over.
    val run = rememberRun(phase.takeIf { it != Turn.ASK }, stage.still, 1600); val over by remember(run) { derivedStateOf { run.value >= 1f } }; val right = given == q.answer; val soil = task is Task.Pin
    LaunchedEffect(Unit) { stage.asked() }
    fun answer(g: String, guess: Double) { if (phase != Turn.ASK) return; given = g; val ok = g == q.answer; stage.answered(q, g, hints = hint, guess = guess, look = see.look, stage = q.stage, turned = (task as? Task.Same)?.takeIf { it.wide == null }?.apart); if (ok) sound.good() else sound.thud(); phase = if (ok) Turn.WHY else Turn.OFF }
    fun pinned(p: P) { val t = task as Task.Pin; val c = P.O; val far = (p far c) * t.r; val trap = spin(longest(t), P.O, see.turn); val room = pinRoom(t, stage.slack(Sense.LENGTH, t.r)); stage.estimated(Sense.LENGTH, t.r + far, t.r); answer(if (far <= room) q.answer else if ((p far trap) * t.r <= max(14.0, min(room, 0.2 * t.r))) q.bugAnswers.getValue(Bug.ACROSS) else "somewhere else", 0.05) }
    val words = when (phase) { Turn.ASK -> q.say; Turn.OFF -> off(q, given, said); Turn.WHY -> (if (right) "Yes. " else "") + why(q) }
    val keys = phase == Turn.ASK && (q.truth != null || task is Task.Halves || task is Task.Same && task.wide == null)
    // Two rows of answers, or a keypad, keep their room to the end, so that the figure stays where it is.
    val rows = task is Task.Many || task is Task.Pieces || task is Task.Same || task is Task.Nearer && !task.drawn && task.cs.size > 3
    val help: @Composable () -> Unit = { if (q.hints.isNotEmpty() && phase == Turn.ASK) Pick("Hint") { hint++ } }
    Place(words, { if (soil) Soil() else if (task is Task.Pieces) Cloth(Color(0xFFE3EDEE), Color(0xFFCFE0E1), Color(0x1A24545A)) else Page() }, light = soil, under = if (phase == Turn.ASK && hint > 0) q.hints[(hint - 1) % q.hints.size] else "", high = if (q.truth != null || task is Task.Halves) 190 else if (rows) 134 else 126, pad = { when (phase) {
        Turn.ASK -> if (keys) Keys(typed, { typed = it }, "cm", more = { if (task is Task.Halves || task is Task.Same) Pick("Can't tell") { answer(Make.OPEN, 0.3) } else help() }) { said = it; answer(q.given(it), 0.0) }
            else when (task) { is Task.Nearer -> if (task.drawn) help() else Reach { for (c in task.cs) Pick("$c cm") { answer("$c", 1.0 / task.cs.size) }; help() }
                is Task.Same -> Reach { Pick("The small plate") { answer("small", 0.33) }; Pick("The wide plate") { answer("wider", 0.33) }; Pick("Equally far") { answer("equal", 0.33) }; help() }
                is Task.Pieces -> Reach { Pick("One plate") { answer(Make.ONE_PLATE, 0.33) }; Pick("A's was wider") { answer(Make.A_WIDER, 0.33) }; Pick("B's was wider") { answer(Make.B_WIDER, 0.33) }; help() }
                is Task.Pin -> Reach { help(); Go("It was here", pin != null) { pin?.let { pinned(it) } } }
                is Task.Many -> Reach { Pick("None") { answer(Make.NONE, 0.33) }; Pick("Just one") { answer(Make.ONE, 0.33) }; Pick("No end of them") { answer(Make.ENDLESS, 0.33) }; help() }; else -> Unit }
        Turn.OFF -> Go("Show why", over) { phase = Turn.WHY }
        Turn.WHY -> { if (q.rule.isNotEmpty() && over) Sum(q.rule, 17); Go("Go on", over, onDone) } } }) {
        val size = constraints.box(); if (phase == Turn.ASK && task.bare) { if (task is Task.Many) Lamps(k, task.dots.size) else Blank(k); return@Place }
        val taps = phase == Turn.ASK && (task is Task.Pin || task is Task.Nearer && task.drawn); val field = remember(size) { Field(task, see, size, k.d) }
        fun tap(at: Offset) { if (task is Task.Pin) pin = field.v.back(at) else if (task is Task.Nearer) task.cs.indices.minByOrNull { i -> val (a, b) = lay(task.r.toDouble(), task.cs[i].toDouble(), task.degs[i] + see.turn); gapToPiece(field.plot.back(at), a, b) }?.let { i -> val (a, b) = lay(task.r.toDouble(), task.cs[i].toDouble(), task.degs[i] + see.turn); if (gapToPiece(field.plot.back(at), a, b) * field.plot.scale < 34 * k.d) answer("${task.cs[i]}", 1.0 / task.cs.size) } }
        Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = spoken(task) }.fingerFor(phase, onDown = { at -> if (task is Task.Pin && taps) tap(at); taps }, onMove = { at, _ -> if (task is Task.Pin && taps) tap(at) }, onUp = { at, tapped -> if (tapped && taps && task is Task.Nearer) tap(at) })) {
            val r = easy(run.value); val plot = Plot(field.plot.rect, field.plot.bounds); val pic = Pic(this, k, names, plot, see, phase == Turn.OFF, phase == Turn.WHY, r, said)
            when (task) { is Task.Halves -> pic.halves(task); is Task.Nearer -> pic.nearer(task, given); is Task.Same -> if (task.wide == null) pic.same(task) else pic.two(task); is Task.Full -> pic.full(task); is Task.Gap -> pic.gap(task)
                is Task.Pieces -> pieces(k, field, task, if (phase == Turn.ASK) 0f else if (phase == Turn.WHY && !right) 1f else r); is Task.Pin -> pin(k, field, task, see, pin, phase != Turn.ASK, phase == Turn.WHY, r); is Task.Many -> many(k, field, task, phase != Turn.ASK, r); Task.Scene -> Unit } }
        if (taps && task is Task.Nearer) for (i in task.cs.indices) { val (a, b) = lay(task.r.toDouble(), task.cs[i].toDouble(), task.degs[i] + see.turn); QuietSpot("Thread, ${task.cs[i]} cm", field.plot.at(mid(a, b))) { answer("${task.cs[i]}", 1.0 / task.cs.size) } }
        // Where "Can't tell" has the place of the hint, the hint stands in the corner that a round figure leaves free.
        if (keys && (task is Task.Halves || task is Task.Same)) Box(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp)) { help() }
        if (taps && task is Task.Pin) { val s = field.spots; for ((i, p) in s.withIndex()) QuietSpot("Place ${i + 1}", field.v.at(p)) { pin = p } } } }

/** How far off a pin may be and still be the centre, in dp. However wide this learner's room is, the middle of the longest thread is never let in: that is the very idea being asked about. */
internal fun pinRoom(t: Task.Pin, slack: Double) = min(max(12.0, slack), 0.7 * longest(t).len * t.r)
/** The middle of the longest thread that a piece, or three dots, can hold. The circle is 1 in radius, its centre at (0, 0). */
internal fun longest(t: Task.Pin): P { val ps = t.dots?.map { P.polar(1.0, it) } ?: listOf(P.polar(1.0, t.from), P.polar(1.0, t.from + t.by)); return ps.flatMap { a -> ps.map { a to it } }.maxBy { (a, b) -> a far b }.let { (a, b) -> mid(a, b) } }

/** Where a question's figure lies on the screen. */
internal class Field(val task: Task, val see: Seen, val size: Size, d: Float) {
    private val half = when (task) { is Task.Halves -> task.r * 1.10; is Task.Nearer -> task.r * 1.06; is Task.Same -> task.r * (task.wide ?: 1.0) * 1.08; is Task.Full -> task.r * 1.12; is Task.Gap -> task.w / 2.0 * 1.12; else -> 1.0 } / see.size
    val plot = Plot(Rect(10 * d, 8 * d, size.width - 10 * d, size.height - 8 * d), Span(P(-half, -half), P(half, half)))
    /** For the plate in the soil: 1 is its radius. */
    val v: V = if (task is Task.Pin) { val r = min((task.r * see.size * 1.25 * d).toFloat(), min(size.width, size.height) / 2 - 18 * d); V(Offset((size.width / 2 + see.ox * (size.width / 2 - r - 16 * d)).toFloat(), (size.height / 2 + see.oy * min(70 * d, size.height / 2 - r - 14 * d)).toFloat()), r) } else V(Offset(size.width / 2, size.height / 2), min(size.width, size.height) * 0.36f)
    val pair = (task as? Task.Pieces)?.let { Pair27(it, see, size, d) }; val piece = (task as? Task.Pin)?.takeIf { it.dots == null }?.let { Sherd(it.from, it.by, 9, deep = 0.62) }
    /** Places that can be named without a finger, with the centre and the longest thread's middle among them, in no telling order. */
    val spots: List<P> = if (task is Task.Pin) (listOf(P.O, spin(longest(task), P.O, see.turn)) + List(5) { P.polar(0.55 + 0.1 * (it % 3), task.from + see.turn + 40 + it * 71.0) }).sortedBy { it.x * 7 % 1.0 } else emptyList()
}
private fun spoken(t: Task) = when (t) { is Task.Halves -> "A thread across a plate, crossed by a line" + (if (t.centre) " from the centre" else "") + if (t.square) ", square-on" else ""; is Task.Nearer -> "Threads across a plate, ${t.cs.joinToString(", ")} cm long"; is Task.Same -> if (t.wide == null) "Two threads across one plate" else "Equal threads on a small and a wide plate"; is Task.Pieces -> "Two pieces of rim, A short and B long"; is Task.Pin -> if (t.dots == null) "A piece of a plate in the soil" else "Three chips in the soil"; is Task.Many -> "${t.dots.size} dots"; is Task.Full -> "A thread across something round"; is Task.Gap -> "A stick across a rim"; Task.Scene -> "" }

// ---------------------------------------------------------------- figures on the page

/** Draws a figure of threads on a circle, its names kept clear of its lines. */
private class Pic(val on: DrawScope, val k: Kit27, val names: Names, val plot: Plot, val see: Seen, val off: Boolean, val why: Boolean, val r: Float, val said: Double?) { val tags = ArrayList<Tag>()
    fun p(x: Double, y: Double) = spin(P(x, y), P.O, see.turn); fun p(q: P) = spin(q, P.O, see.turn)
    fun plate(r: Double, c: P = P.O) = on.run { val o = Circle(c, r); drawCircle(Color.Black.copy(alpha = 0.10f), plot.px(r), plot.at(c) + Offset(0f, 3 * k.d)); drawCircle(Hue.body, plot.px(r), plot.at(c)); drawCircle(Hue.rimLight.copy(alpha = 0.45f), plot.px(r * 0.93), plot.at(c), style = k.flat(1.6f)); ring(plot, o, Hue.rim, width = K3) }
    fun red(a: P, b: P, color: Color = Hue.thread) = on.side(plot, a, b, color, width = K4); fun thin(a: P, b: P, color: Color = Hue.ink, dash: Boolean = false, upTo: Float = 1f) = on.side(plot, a, b, color, width = K2, dash = dash, upTo = upTo)
    fun spot(a: P, color: Color = Hue.ink) = on.dot(plot, a, color); fun home() = on.dot(plot, P.O, Hue.goldDark, r = K5)
    fun square(a: P, v: P, b: P, color: Color = Hue.plum) = on.corner(plot, a, v, b, color)
    fun write() = on.names(plot, names, tags, paper = PAPER)
    /** Other lines that have nothing to do with it. */
    fun spare(r: Double) { for (a in see.spare) { val (s, e) = lay(r, r * 0.9, a); on.side(plot, s, e, Hue.ink.copy(alpha = 0.20f), width = K2) } }
    fun long(a: P, b: P, text: String, away: P) { val left = (b - a) cross (away - a) > 0; val (s, e) = on.measure(plot, a, b, off = if (left) -KM else KM, color = Hue.thread); tags += onSide(text, s, e, away = away, color = Hue.thread) }

    fun halves(t: Task.Halves) { val h = t.c / 2.0; val d = Rim.out(t.r, t.c.toDouble()); plate(t.r); spare(t.r); val a = p(-h, d); val b = p(h, d)
        // When nothing can be told, the line moves: it goes on fitting the marks while the parts change.
        val open = !t.through && !(t.centre && t.square); val x0 = (t.cut - 0.5) * t.c; val x = if (open && (off || why)) x0 + (-x0 * 1.25 - x0) * (if (off) r else 1f) else x0; val c = p(x, d)
        if (t.through) { val u = P.polar(t.r, 58.0 + see.turn); thin(-u, u) } else if (t.centre) { val u = (c - P.O).unit * t.r; if (open && (off || why)) { val w = (p(x0, d) - P.O).unit * t.r; thin(P.O, w, Hue.ink.copy(alpha = 0.35f), dash = true) }; thin(P.O, u) } else { val y = sqrt(t.r * t.r - x * x); if (open && (off || why)) thin(p(x0, -0.8 * t.r * 0.6), p(x0, sqrt(t.r * t.r - x0 * x0)), Hue.ink.copy(alpha = 0.35f), dash = true); thin(p(x, -y * 0.75), p(x, y)) }
        red(a, b); if (t.square) square(p(x, t.r), c, b); spot(a); spot(b); if (t.centre || why) home(); if (t.through) { tags += name("O", P.O, Hue.goldDark) } else { spot(c); tags += name("P", c); if (t.centre) tags += name("O", P.O, Hue.goldDark) }; tags += name("A", a); tags += name("B", b)
        val away = if (t.through) p(0.0, -t.r) else P.O; if (off || why) { if (r > 0.5f || why) { tags += onSide("${nice(h + x)}", a, c, away = p(0.0, t.r), color = Hue.plum); tags += onSide("${nice(h - x)}", c, b, away = p(0.0, t.r), color = Hue.plum) } } else long(a, b, "${t.c} cm", away); write() }

    fun nearer(t: Task.Nearer, given: String) { val rr = t.r.toDouble(); val far = off || why; if (!t.drawn) { plate(rr); for ((i, c) in t.cs.sortedDescending().withIndex()) { val y = Rim.out(rr, c.toDouble()); val q = i * 360.0 / t.cs.size; val (a, b) = lay(rr, c.toDouble(), q + 90 + see.turn); red(a, b); thin(P.O, P.polar(y * r, q + 90 + see.turn), Hue.goldDark); tags += onSide("$c", a, b, away = P.O, color = Hue.thread); if (r > 0.9f) tags += onSide(nice(y), P.O, P.polar(y, q + 90 + see.turn), color = Hue.goldDark, size = 14f) }; home(); write(); return }
        plate(rr); for (i in t.cs.indices) { val c = t.cs[i].toDouble(); val g = t.degs[i] + see.turn; val (a, b) = lay(rr, c, g); val y = Rim.out(rr, c); red(a, b, if (far && "${t.cs[i]}" == given && off) Hue.threadLit else Hue.thread); tags += onSide("${t.cs[i]}", a, b, away = P.O, color = Hue.thread); if (far) { thin(P.O, P.polar(y * r, g), Hue.goldDark); if (r > 0.9f && y > rr * 0.12) tags += onSide(nice(y), P.O, P.polar(y, g), color = Hue.goldDark, size = 14f) } }; if (far) home(); write() }

    fun same(t: Task.Same) { val c = t.c.toDouble(); plate(t.r); spare(t.r); val g1 = 90 + see.turn; val g2 = g1 - t.apart; val (a, b) = lay(t.r, c, g1); val (e, f) = lay(t.r, c, g2); val m = P.polar(t.d.toDouble(), g1); val n = P.polar(t.d.toDouble(), g2)
        if (off && said != null) { // the second thread as the learner has it, and the true one pale behind it
            val y = if (t.askLong) Rim.out(t.r, min(said, 2 * t.r)) else min(said, t.r * 1.05); val h = if (t.askLong) min(said / 2, t.r * 1.12) else Rim.thread(t.r, min(said, t.r)) / 2; val o = P.polar(y * r, g2); val u = P.polar(1.0, g2 - 90) * (h * r); red(a, b); thin(P.O, m, Hue.goldDark); square(a, m, P.O); red(e, f, Hue.thread.copy(alpha = 0.30f)); on.side(plot, o - u, o + u, Hue.threadLit, width = K4); thin(P.O, o, Hue.goldDark, dash = true); home()
            tags += onSide("${t.d}", P.O, m, color = Hue.goldDark); tags += onSide("${t.c}", a, b, away = P.O, color = Hue.thread); if (r > 0.9f) { if (h > 0.1 * t.r) tags += onSide(nice(if (t.askLong) said else 2 * h), o - u, o + u, away = if (y > 0.05 * t.r) P.O else m, color = Hue.thread); if (y > 0.12 * t.r) tags += onSide(nice(if (t.askLong) y else said), P.O, o, color = Hue.goldDark) }; write(); return }
        red(a, b); red(e, f); thin(P.O, m, Hue.goldDark); thin(P.O, n, Hue.goldDark, dash = true); square(a, m, P.O); square(e, n, P.O); home(); if ((off || why) && r < 1f) { val (x, y) = lay(t.r, c, g1 - t.apart * r); on.side(plot, x, y, Hue.threadLit.copy(alpha = 0.6f), width = K6) }
        tags += onSide("${t.d}", P.O, m, color = Hue.goldDark); tags += onSide("${t.c}", a, b, away = P.O, color = Hue.thread); if (t.askLong) { tags += onSide("${t.d}", P.O, n, color = Hue.goldDark); tags += onSide(if (why) "${t.c}" else "?", e, f, away = P.O, color = Hue.thread) } else { tags += onSide("${t.c}", e, f, away = P.O, color = Hue.thread); tags += onSide(if (why) "${t.d}" else "?", P.O, n, color = Hue.goldDark) }; write() }

    /** The same thread on a small plate and a wide one, side by side or one above the other, whichever has more room. */
    fun two(t: Task.Same) = on.run { val r2 = t.r * t.wide!!; val tall = size.height > size.width * 1.05f; val room = if (tall) min(size.width * 0.86f, size.height * 0.92f / (1 + 1 / t.wide).toFloat()) else min(size.height * 0.9f, size.width * 0.9f / (1 + 1 / t.wide).toFloat()); val u = (room / 2 / r2).toFloat()
        val one = if (tall) Offset(size.width * 0.5f - 40 * k.d, size.height * 0.03f + u * t.r.toFloat()) else Offset(size.width * 0.05f + u * t.r.toFloat(), size.height / 2); val two = if (tall) Offset(size.width * 0.5f + 14 * k.d, size.height * 0.97f - u * r2.toFloat()) else Offset(size.width * 0.95f - u * r2.toFloat(), size.height / 2); val c = t.c.toDouble()
        for ((i, o) in listOf(one, two).withIndex()) { val rr = if (i == 0) t.r else r2; val g = 90 + see.turn + i * 67; val v = V(o, u); drawCircle(Hue.body, v.px(rr), o); drawCircle(Hue.rimLight.copy(alpha = 0.45f), v.px(rr * 0.93), o, style = k.flat(1.6f)); drawCircle(Hue.rim, v.px(rr), o, style = k.flat(3f)); val (a, b) = lay(rr, c, g); val y = Rim.out(rr, c); drawLine(Hue.thread, v.at(a), v.at(b), 4 * k.d, StrokeCap.Round); if (off || why) { drawLine(Hue.goldDark, o, v.at(P.polar(y * r, g)), 2 * k.d, StrokeCap.Round); home(k, o, 5f); if (r > 0.9f) tag(k, "${nice(y)} cm", v.at(P.polar(y / 2, g)), Hue.goldDark, 14f) }; tag(k, "${t.c} cm", v.at(P.polar(y, g)).toward(g, 0f), Hue.thread, 13f) } }

    /** Half a thread, the way out to it, and the spoke to its end: one triangle. */
    fun full(t: Task.Full) { val a = t.a.toDouble(); val d = t.d.toDouble(); val rr = t.r.toDouble(); val s = said ?: 0.0; val ask = t.ask; plate(rr); spare(rr); val m = p(0.0, d); val e = p(a, d); val w = p(-a, d)
        val wrong = off && said != null
        if (ask == Task.Ask.THREAD && !why) { if (wrong) { val h = s / 2 * r; red(p(-h, d), p(h, d)); thin(P.O, m, Hue.goldDark); square(P.O, m, p(1.0, d)); tags += onSide(nice(s), p(-h, d), p(h, d), away = P.O, color = Hue.thread) } else { red(w, e); thin(P.O, m, Hue.goldDark); square(P.O, m, e); tags += onSide("?", w, e, away = P.O, color = Hue.thread) }; tags += onSide("${t.d}", P.O, m, color = Hue.goldDark) }
        else if (ask == Task.Ask.OUT && wrong) { val y = min(s, rr * 1.05) * r; red(p(-a, y), p(a, y)); thin(P.O, p(0.0, y), Hue.goldDark); tags += onSide("${2 * t.a}", p(-a, y), p(a, y), away = P.O, color = Hue.thread); tags += onSide(nice(s), P.O, p(0.0, y), color = Hue.goldDark) }
        else { red(w, e); thin(P.O, m, Hue.goldDark); square(P.O, m, e); if (why) { on.side(plot, m, e, Hue.threadLit, width = K6); thin(P.O, e, Hue.rim, upTo = r); if (r > 0.9f) tags += onSide("${t.r}", P.O, e, away = m, color = Hue.rim); tags += onSide("${t.a}", m, e, away = P.O, color = Hue.thread) } else tags += onSide("${2 * t.a}", w, e, away = P.O, color = Hue.thread); tags += onSide(if (ask == Task.Ask.OUT && !why) "?" else "${t.d}", P.O, m, away = if (why) e else null, color = Hue.goldDark) }
        if (wrong && ask == Task.Ask.WIDTH) ring(plot(), Circle(P.O, s / 2 * r)); if (ask != Task.Ask.WIDTH && !why) { val f = P.polar(rr, see.turn + 215); thin(-f, f, Hue.rim); tags += onSide("${2 * t.r}", P.O, f, color = Hue.rim) }; home(); write() }
    private fun plot() = plot
    private fun ring(plot: Plot, c: Circle) = on.ring(plot, c, Hue.threadLit, width = K3, dash = true)

    fun gap(t: Task.Gap) { val a = t.a.toDouble(); val h = t.h.toDouble(); val rr = t.w / 2.0; val d = rr - h; val s = said ?: 0.0; val whole = t.ask == Task.Ask.GAP; val e = p(a, d); val w = p(-a, d); val m = p(0.0, d); val top = p(0.0, rr); val half = Rim.half(rr, 2 * a)
        if (whole || why) plate(rr)
        if (!whole && !why) { val n = 24; val rim = List(n + 1) { P.polar(rr, 90 + see.turn - half - 7 + (2 * half + 14) * it / n) }; val w7 = rr * kotlin.math.sin((half + 7) * Math.PI / 180); val low = min(rr * kotlin.math.cos((half + 7) * Math.PI / 180), d - 0.27 * rr); val inner = List(n / 2 - 1) { val f = (it + 1) * 2.0 / n; p(-w7 * 0.94 * (1 - 2 * f), low + (if (it % 2 == 0) 0.045 else -0.03) * rr) }; on.shape27(k, plot, rim + inner); for (i in 0 until n) on.side(plot, rim[i], rim[i + 1], Hue.rim, width = K4) }
        if (off && said != null && whole) { val y = rr - min(s, 2.1 * rr) * r; red(p(-a, y), p(a, y), Hue.threadLit); thin(p(0.0, y), top, Hue.rim); tags += onSide(nice(s), p(0.0, y), top, color = Hue.rim) }
        else { red(w, e); thin(m, top, Hue.rim); square(e, m, top); tags += onSide(if (whole && !why) "?" else "${t.h}", m, top, away = w, color = Hue.rim); if (why) { on.side(plot, m, e, Hue.threadLit, width = K6); tags += onSide("${t.a}", m, e, away = top, color = Hue.thread); thin(P.O, e, Hue.rim, upTo = r); thin(P.O, m, Hue.goldDark); if (r > 0.9f) { tags += onSide(nice(rr), P.O, e, away = m, color = Hue.rim); if (d > rr * 0.12) tags += onSide(nice(d), P.O, m, away = e, color = Hue.goldDark) }; home() } else tags += onSide("${2 * t.a}", w, e, away = top, color = Hue.thread) }
        if (off && said != null && !whole) { val q = s / 2; on.ring(plot, Circle(p(0.0, rr - q), max(0.1, q * r)), Hue.threadLit, width = K3, dash = true) }
        if (whole && !why) { val f = P.polar(rr, see.turn + 200); thin(-f, f, Hue.rim); tags += onSide("${t.w}", P.O, f, color = Hue.rim); home() }; write() }
}
private val K2 = androidx.compose.ui.unit.Dp(2f); private val K3 = androidx.compose.ui.unit.Dp(3f); private val K4 = androidx.compose.ui.unit.Dp(4f); private val K5 = androidx.compose.ui.unit.Dp(5.5f); private val K6 = androidx.compose.ui.unit.Dp(6f); private val KM = androidx.compose.ui.unit.Dp(13f); private val PAPER = Color(0xFFFBF5E3)
private fun DrawScope.shape27(k: Kit27, plot: Plot, ps: List<P>) { val p = k.path; p.rewind(); ps.forEachIndexed { i, q -> val o = plot.at(q); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; p.close(); drawPath(p, Hue.body); drawPath(p, Hue.clay, style = k.pen(1.6f)) }

/** Two pieces, A over B, at one scale and as large as the space lets them be. Each is hung by the middle of its rim, so that it stays on the cloth however wide its plate was. */
internal class Pair27(t: Task.Pieces, see: Seen, size: Size, d: Float) { val sa = Sherd(90 - t.a / 2, t.a, 7, deep = 0.76); val sb = Sherd(90 - t.b / 2, t.b, 11, deep = 0.72); val ta = swingUp(see.turn); val tb = ta * 0.35; val u: Float; val ha: Offset; val hb: Offset
    /** How far a piece reaches from where it hangs, in cm: left, right, up, down. */
    private fun reach(s: Sherd, r: Double, lean: Double): DoubleArray { val h = P.polar(r, 90 + lean); val ps = (s.rim + s.torn).map { spin(it, P.O, lean) * r - h }; return doubleArrayOf(-ps.minOf { it.x }, ps.maxOf { it.x }, ps.maxOf { it.y }, -ps.minOf { it.y }) }
    init { val a = reach(sa, t.ra, ta); val b = reach(sb, t.rb, tb); val gap = 42 * d; val tall = a[2] + a[3] + b[2] + b[3]; val w = size.width - 44 * d; u = minOf(w / maxOf(a[0] + a[1], b[0] + b[1]).toFloat(), (size.height - 64 * d - gap) / tall.toFloat(), 21 * d)
        val top = (size.height - (tall * u).toFloat() - gap) / 2 + 10 * d; val free = w - ((a[0] + a[1]) * u).toFloat(); ha = Offset(22 * d + free * 0.30f + (a[0] * u).toFloat(), top + (a[2] * u).toFloat()); hb = Offset((size.width + ((b[0] - b[1]) * u).toFloat()) / 2, top + gap + ((a[2] + a[3] + b[2]) * u).toFloat()) } }
/** The two pieces on the cloth. [r] brings A over and lays it on B's rim. */
private fun DrawScope.pieces(k: Kit27, f: Field, t: Task.Pieces, r: Float) { val o = f.pair!!; val u = o.u; val tb = o.tb; val vb = V(o.hb - Offset(0f, 0f).toward(90 + tb, (t.rb * u).toFloat()), (t.rb * u).toFloat()); val at = mix(o.ha, o.hb, r); val a = o.ta + (tb - o.ta) * r; val va = V(at - Offset(0f, 0f).toward(90 + a, (t.ra * u).toFloat()), (t.ra * u).toFloat())
    sherd(k, vb, o.sb, tb, plain = true); if (t.stick && r < 0.02f) laidStick(k, vb, t.rb, tb, u); sherd(k, va, o.sa, a, lift = if (r > 0f) 0.6f else 0f, plain = true); if (t.stick && r < 0.02f) laidStick(k, va, t.ra, a, u)
    tag(k, "A", va.o.toward(90 + a + (if (r > 0.9f) t.a * 0.3 else 0.0), va.u + 17 * k.d), Hue.ink, 17f, card = Color.Transparent); tag(k, "B", vb.o.toward(90 + tb - t.b / 2 + 12, vb.u + 17 * k.d), Hue.ink, 17f, card = Color.Transparent)
    if (r > 0.95f) bow(vb.o, vb.u, 90 + tb - t.a / 2 - 4, t.a + 8, Hue.threadLit, k.pen(2.4f)) }
/** Leans of a piece that keep its rim on top, where it can be compared. */
private fun swingUp(turn: Double) = signed(turn).let { if (abs(it) > 40) it % 40 else it }
/** An 8 cm stick across the rim, and how far the rim rises over it. */
internal fun DrawScope.laidStick(k: Kit27, v: V, r: Double, turn: Double, u: Float, told: Boolean = true) { val h = Rim.half(r, Make.STICK); val a = v.o.toward(90 + turn + h, v.u); val b = v.o.toward(90 + turn - h, v.u); val top = v.o.toward(90 + turn, v.u); rod(k, a, b, 5f); val m = mix(a, b, 0.5f); drawLine(Hue.thread, m, top, 2.4f * k.d); if (told) tag(k, "${Make.rise(r)} mm", m.toward(270 + turn, 19 * k.d), Hue.thread, 14f) }

private fun DrawScope.pin(k: Kit27, f: Field, t: Task.Pin, see: Seen, pin: P?, after: Boolean, why: Boolean, r: Float) { val v = f.v; val g = see.turn; val ps = t.dots?.map { P.polar(1.0, it + g) } ?: listOf(P.polar(1.0, t.from + g), P.polar(1.0, t.from + t.by / 2 + g), P.polar(1.0, t.from + t.by + g))
    f.piece?.let { sherd(k, v, it, g) }
    if (after) { if (why) { drawCircle(Hue.rimLight, v.u, v.o, style = k.pen(3f)); for ((a, b) in listOf(ps[0] to ps[1], ps[1] to ps[2])) { val m = mid(a, b); thread(k, v.at(a), v.at(b)); chalk(k, v.at(m), mix(v.at(m), v.at(m * -0.25), r)); squareMark(k, v.at(m), (P.O - m).dir); knot(k, v.at(m)) }; if (r > 0.8f) home(k, v.o) }
        else pin?.let { p -> val q = ps[1]; drawCircle(Hue.threadLight, v.px(p far q) , v.at(p), style = k.dashed(2.6f)) } }
    if (t.dots != null) for (p in ps) { val a = p.dir; chip(k, V(v.o, v.u / 13f), a, 13.0) }; pin?.let { if (!why) flag(k, v.at(p2(it)), Hue.gold) } }
private fun p2(p: P) = p

/** Dots, and the rings that go through them. */
private fun DrawScope.many(k: Kit27, f: Field, t: Task.Many, after: Boolean, r: Float) { val v = V(f.v.o, min(size.width, size.height) * (when (t.dots.size) { 1 -> 0.24f; 2 -> 0.28f; else -> 0.42f })); val ps = t.dots
    if (after) { val hues = listOf(Hue.rim, Hue.glaze, Hue.goldDark, Hue.plum, Hue.thread); when { ps.size == 1 -> for (i in 0 until 5) { val q = part(r, i * 0.15f, i * 0.15f + 0.4f); if (q > 0) { val c = ps[0] + P.polar(0.35 + 0.17 * i, i * 74.0); drawCircle(hues[i].copy(alpha = q), v.px(c far ps[0]), v.at(c), style = k.pen(2.6f)); drawCircle(hues[i].copy(alpha = q), 3.5f * k.d, v.at(c)) } }
        ps.size == 2 -> { val m = mid(ps[0], ps[1]); val u = (ps[1] - ps[0]).unit.left; for (i in 0 until 5) { val q = part(r, i * 0.15f, i * 0.15f + 0.4f); val c = m + u * (0.42 * (i - 2)); if (q > 0) { drawCircle(hues[i].copy(alpha = q), v.px(c far ps[0]), v.at(c), style = k.pen(2.6f)); drawCircle(hues[i], 3.5f * k.d, v.at(c)) } }; if (r > 0.8f) drawLine(Hue.ink.copy(alpha = 0.4f), v.at(m - u * 1.5), v.at(m + u * 1.5), 1.6f * k.d, pathEffect = k.dash) }
        else -> { val o = Rings.count(ps, 0.02); val row = around(ps[0], ps[1], ps[2]); if (row == null || row.r > 30) { val u = (ps[2] - ps[0]).unit; val s = if (size.height > size.width) 1.3 else 0.9; for (j in 0..1) { val m = mid(ps[j], ps[j + 1]); drawLine(Hue.thread, v.at(ps[j]), v.at(ps[j + 1]), 3 * k.d); val e = u.left * (s * r); drawLine(Hue.rim, v.at(m - e), v.at(m + e), 2.6f * k.d, StrokeCap.Round, k.dash); squareMark(k, v.at(m), u.left.dir, Hue.rim) } }
            else { for (j in 0..1) { val m = mid(ps[j], ps[j + 1]); val e = (row.c - m).let { if (it.len < 0.05) (ps[j + 1] - ps[j]).unit.left * 0.05 else it }; drawLine(Hue.thread.copy(alpha = 0.55f), v.at(ps[j]), v.at(ps[j + 1]), 2 * k.d); drawLine(Hue.goldDark, v.at(m), v.at(m + e * (r.toDouble()) + e.unit * (0.22 * r)), 2.2f * k.d, StrokeCap.Round, k.dash); squareMark(k, v.at(m), e.dir, Hue.goldDark, 9f) }; drawCircle(Hue.rim, v.px(row.r), v.at(row.c), alpha = r, style = k.pen(3f)); home(k, v.at(row.c), 5f); if (o == 0) for (p in ps) if (abs((p far row.c) - row.r) > 0.05 * row.r) { val e = row.c + (p - row.c).unit * row.r; drawLine(Hue.threadLit, v.at(p), v.at(e), 3 * k.d) } } } } }
    for (p in ps) { drawCircle(Color.White, 10 * k.d, v.at(p)); drawCircle(Hue.ink, 7.5f * k.d, v.at(p)) } }

// ---------------------------------------------------------------- in words

/** What the learner's own answer would mean. */
internal fun off(q: Q, given: String, said: Double?): String = when (val t = q.task) {
    is Task.Halves -> if (q.answer == Make.OPEN) { if (said != null && abs(said - t.c / 2.0) < 0.06) (if (t.centre) "'${nice(t.c / 2.0)} cm' is halfway. But swing the line about the centre: it still fits, and the parts 'change'." else "'${nice(t.c / 2.0)} cm' is halfway. But slide the line: it stays 'square-on', and the parts 'change'.") else "Nothing here fixes that. The line can move, still fit its marks, and the parts 'change'." }
        else if (given == Make.OPEN) (if (t.through) "It can be told: O is the 'centre', and A lies on the 'rim'." else "It can be told. The line has 'both' marks: from the centre, and square-on.") else { val s = said ?: 0.0; (if (s > t.c + 0.05) "'${nice(s)} cm' is longer than the 'whole' thread. " else if (s > t.c - 0.05) "'${nice(s)} cm' is the 'whole' thread. " else "'${nice(s)} cm' would leave '${nice(t.c - s)} cm' for the other part. ") + if (t.through) "But both parts are 'spokes'." else "Fold the plate along the line: the parts must match." }
    is Task.Nearer -> { val c = given.toDoubleOrNull() ?: 0.0; val y = Rim.out(t.r.toDouble(), c); "The '${nice(c)} cm' thread lies '${nice(y)} cm' from the centre. Another one lies nearer." }
    is Task.Same -> if (t.wide != null) (if (given == "equal") "The thread is the same, but the rims are not. Look how far each lies from its 'centre'." else "Look how far each thread lies from its 'centre'.") else if (given == Make.OPEN) "Turn the plate: one thread comes to lie just where the 'other' was." else if (t.askLong) "A '${nice(said ?: 0.0)} cm' thread on this plate would ${(said ?: 0.0).let { if (it > 2 * t.r) "not fit at all" else "pass '${nice(Rim.out(t.r, it))} cm' from the centre" }}." else "So far out, a thread on this plate would be ${(said ?: 0.0).let { if (it >= t.r) "no thread at all: that is past the rim" else "'${nice(Rim.thread(t.r, it))} cm' long, not '${t.c} cm'" }}."
    is Task.Pieces -> if (q.answer == Make.ONE_PLATE) "Laid on B, A fits 'all along'! A short piece only looks flatter." else if (given == Make.ONE_PLATE) "With A laid on B, the rims part. They do 'not' bend alike." else "With A laid on B, ${if (t.ra < t.rb) "A" else "B"} bends 'more', so its plate was smaller."
    is Task.Pin -> if (given == q.bugAnswers[Bug.ACROSS]) "That is the middle of the longest 'thread' here. A ring from there leaves the rim." else "A 'ring' from there leaves the ${if (t.dots == null) "rim" else "other chips"}."
    is Task.Many -> when { t.dots.size == 1 -> "Draw one ring through it. Now a bigger one, or one on the other side: 'nothing' stops you."; t.dots.size == 2 -> "One ring fits both. Move its centre 'square-on' away from the middle, and another fits too."; q.answer == Make.NONE && t.dots.size == 3 -> "They stand in a row. A ring 'bends' away from a straight row."; q.answer == Make.NONE -> "The one ring through three of them 'misses' the fourth."; t.dots.size == 3 -> "The two halfway lines cross in 'one' place. That is the only centre."; else -> "One place is 'equally far' from all four." }
    is Task.Full -> { val s = said ?: 0.0; when (t.ask) { Task.Ask.WIDTH -> if (s < 2 * t.r) "A ring '${nice(s)} cm' wide does not reach the thread's ends." else "A ring '${nice(s)} cm' wide runs past the thread's ends."; Task.Ask.THREAD -> if (s < 2 * t.a) "A '${nice(s)} cm' thread there does not reach the rim." else "A '${nice(s)} cm' thread there would stick out over the rim."; else -> if (s >= t.r) "'${nice(s)} cm' from the centre is past the 'rim'." else if (s < t.d) "At '${nice(s)} cm' from the centre the ends do not reach the rim." else "At '${nice(s)} cm' from the centre the ends stick out over the rim." } }
    is Task.Gap -> { val s = said ?: 0.0; if (t.ask == Task.Ask.GAP) { val back = t.w - t.h.toDouble(); if (s >= t.w) "'${nice(s)} cm' is as much as the 'whole' width, or more." else if (abs(s - back) < 0.6) "'${nice(s)} cm' is how tall the 'bigger' part is." else if (s < t.h || s > back) "If that part were '${nice(s)} cm' tall, the stick would run out over the rim." else "If that part were '${nice(s)} cm' tall, the stick would not reach the rim." } else if (s < t.w) "A ring '${nice(s)} cm' wide bends too sharply for this rim." else "A ring '${nice(s)} cm' wide is too flat for this rim." }
    Task.Scene -> "" }

/** Why the true answer is true. */
internal fun why(q: Q): String = when (val t = q.task) {
    is Task.Halves -> if (t.through) "A and B are on the rim, so AO and OB are 'spokes', and spokes are equal." else if (t.centre && t.square) "From the 'centre' and 'square-on': such a line cuts a thread in half." else if (t.centre) "From the centre is not enough. Only a line that is also 'square-on' must cut a thread in half." else "Square-on is not enough. The line must also come from the 'centre'."
    is Task.Nearer -> "The 'longer' the thread, the nearer the centre. The longest of all goes right through it."
    is Task.Same -> if (t.wide != null) "A 'wider' plate has a flatter rim, so the same thread lies farther out." else if (t.askLong) "On one plate, threads equally 'far' from the centre are equally long." else "On one plate, 'equal' threads lie equally far from the centre, whichever way they point."
    is Task.Pieces -> if (!t.stick) (if (q.answer == Make.ONE_PLATE) "A lies on B's rim all along: 'one plate', '${nice(2 * t.ra)} cm wide'." else "The rims part. The 'wider' plate bends less.") else if (q.answer == Make.ONE_PLATE) "Both rims rise just as far over the same stick: 'one plate', '${nice(2 * t.ra)} cm wide'." else "Over the same stick the 'wider' plate rises less."
    is Task.Pin -> "Two threads. From the middle of each, 'square-on': the lines cross at the 'centre'."
    is Task.Many -> when { t.dots.size == 1 -> "Every place but the dot itself can be a 'centre'. So there is no end of circles."; t.dots.size == 2 -> "Every place on the halfway line can be the 'centre'. There is no end of them."; q.answer == Make.NONE && t.dots.size == 3 -> "In a 'straight row' the halfway lines never meet. So there is no centre, and no circle."; q.answer == Make.NONE -> "Three dots already fix the circle. The fourth is not on it."; t.dots.size == 3 -> "Three dots that are not in a row fix 'one' circle."; else -> "Three of them fix one circle, and the fourth lies on it too." }
    is Task.Full -> "'Half' the thread, the way out to it, and a 'spoke' make a triangle with a square corner."
    is Task.Gap -> if (t.ask == Task.Ask.WIDTH) "'Half' the stick, a 'spoke', and that spoke less the 'gap' make a triangle with a square corner." else "Half the stick and a 'spoke' give the way out to the stick. The rest of the spoke is the 'gap'."
    Task.Scene -> "" }
