package org.navgurukul.geometry.g15

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// "Turn the phone, not your head": place a twin by eye across a leaning mirror, turn the paper or the phone until the mirror stands, place it again.

private enum class Step { EYE, TURN, AGAIN, SWING, GAPS, HEAD, SEEN, PAPER }
/** One sheet: a mirror line and a drop of ink, or a matchstick from its head to its foot. */
private class Leaf(stage: Stage, n: Int, run: P) { val one = if (n == 1) Make.findTwin(stage.rng, run, false).posed(stage.pose(), stage.rng) else null; val two = if (n == 2) Make.flipStick(stage.rng, run, 2, false).posed(stage.pose(), stage.rng) else null
    val g = one?.g ?: two!!.g; val ps = one?.let { listOf(it.p) } ?: two!!.ps; val truth = g.twins(ps); val front = if (g.off(ps[0]) > 0) 1 else -1
    val mid = (ps + truth).let { all -> all.reduce { a, b -> a + b } / all.size.toDouble() }; private val room = (ps + truth).maxOf { it far mid } + 1.6
    /** The paper is wide enough for whoever goes along the page as well. */ val far = ps.map { Wrong.pages(g, it)[0] far mid }.filter { it < room * 1.35 }.maxOfOrNull { max(room, it + 0.9) } ?: room
    /** Degrees from standing upright. */ val slant = abs(g.lean - 90)
    fun hear(stage: Stage, put: List<P>, turn: Double, lean: Double, deep: Int): Said { val slack = stage.slack(Sense.LENGTH, abs(g.off(ps[0]))).coerceIn(0.4, 0.9); fun t(p: P): P { return spin(p, mid, turn) }; val look = Look.of((ps + truth).map(::t), closed = false)
        stage.estimated(Sense.LENGTH, abs(g.off(put[0])), abs(g.off(ps[0]))); val q: Quest = one ?: two!!; val s = one?.let { read(put[0], it.truth, it.others, slack) } ?: two!!.read(put, slack); stage.answered(q, s.text, s.right, look = look, stage = deep, turned = lean); return s } }

@Composable internal fun StandItUp(stage: Stage) { val t = Hue.desk; val n = stage.depth.coerceAtMost(2); val rng = stage.rng; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val tilt by rememberTilt()
    val leaves = remember { val ways = Make.WAYS.drop(2).shuffled(rng); stage.asked(); listOf(Leaf(stage, n, ways[0]), Leaf(stage, n, ways[1])) }
    var step by remember { mutableStateOf(Step.EYE) }; val leaf = if (step < Step.HEAD) leaves[0] else leaves[1]; val put = remember { mutableStateListOf<P>() }; var first by remember { mutableStateOf<List<P>>(emptyList()) }; var hold by remember { mutableIntStateOf(-1) }; var said by remember { mutableStateOf<Said?>(null) }; var mm by remember { mutableDoubleStateOf(0.0) }
    val turn = rememberEase(0.0, stage.still); val swing = rememberEase(0.0, stage.still)
    // Down is where the earth pulls: on the phone it goes round as the phone turns.
    val down = spin(P(0, -1), P.O, tilt?.turn ?: 0.0)
    fun off(): Double { val d = (leaf.g.run.dir + turn.v - down.dir).mod(180.0); return if (d > 90) d - 180 else d }
    val stands = abs(off()) < 6; val what = if (n == 1) "ink drop" else "matchstick"
    fun stood() { turn.go(turn.v - off(), 220) { buzz(); sounds.pop(); step = Step.AGAIN; stage.asked() } }
    fun fold(then: () -> Unit) { awake.stir(); swing.set(0.0); swing.go(1.0, 1300) { sounds.pop(); then() } }
    /** How far off a try was, in mm on this screen. */
    fun miss(a: List<P>) = (a.indices.maxOfOrNull { a[it] far leaf.truth[it] } ?: 0.0) * mm
    val ready = put.size == n && hold < 0
    val (task, under) = when (step) {
        Step.EYE -> (if (n == 1) "Fold the paper in your mind. Where would the wet 'ink' print?" else "Mark this match's 'twin' across the 'mirror line': head, then foot.") to (if (put.size < n) "Tap the place." else "Drag it until it looks right.")
        Step.TURN -> (if (tilt?.turn != null) "Now turn the 'phone' until the mirror line hangs along the 'string'." else "Now turn the 'paper' until the mirror line hangs along the 'string'.") to "Your mark is covered."
        Step.AGAIN -> "The mirror stands 'upright'. Mark the ${if (n == 1) "twin" else "twin's head and foot"} again." to ""
        Step.SWING -> "Now the paper really folds." to ""
        Step.GAPS -> (if (miss(first) < 3 && miss(put) < 3) "Your eye was good both ways." else "Leaning: ${miss(first).roundToInt()} mm off. Upright: ${miss(put).roundToInt()} mm off.") to "The twin stays 'square' to the mirror."
        Step.HEAD -> "This time turn the paper only in your 'mind'. Mark the twin${if (n == 1) "" else "'s head and foot"}." to ""
        Step.SEEN -> (if (said == null) "It folds…" else if (said!!.right) "You stood the mirror up in your 'mind'." else if (said!!.bug == Bug.PAGE) "That was straight across the 'page'. Go straight across the 'mirror'." else if (said!!.bug == Bug.SLID) "You 'slid' the match over. Folding turns it over as well." else if (said!!.bug == Bug.GLASS) "You stopped 'at' the mirror. The print goes as far again." else "Upright, you can see it: straight through, and 'as far' behind.") to ""
        Step.PAPER -> "Try real paper: fold it, and push a pencil through both layers." to "The two holes are 'twins'." }
    Place(t, task, under, low = 122, pad = { when (step) {
        Step.EYE, Step.AGAIN, Step.HEAD -> { Nudges(t, if (n == 1 || put.size < 2) "Mark" else "Foot mark") { d -> if (put.isEmpty()) put += leaf.g.foot(leaf.ps[0]) else { val i = put.lastIndex; put[i] = put[i] + spin(d * 0.5, P.O, -turn.v) } }
            if (n == 2 && put.size == 1) Go(t, "Now the foot") { put += put[0] + P(0.8, -0.8) } else Go(t, "Here", ready) { val s = leaf.hear(stage, put.toList(), turn.v, abs(off()), n); when (step) { Step.EYE -> { first = put.toList(); put.clear(); step = Step.TURN }; Step.AGAIN -> { step = Step.SWING; fold { step = Step.GAPS } }; else -> { said = null; step = Step.SEEN; fold { said = s; if (s.right) sounds.good() else { sounds.thud(); turn.go(turn.v - off(), 1200) } } } } } }
        Step.TURN -> { Line { Key(t, "Turn it anticlockwise", Icon.ANTI) { turn.set(turn.v + 3) }; Plate(t, "${abs(off()).roundToInt()}° off"); Key(t, "Turn it clockwise", Icon.CLOCK) { turn.set(turn.v - 3) } }; Go(t, "It stands", stands) { stood() } }
        Step.SWING -> {}
        Step.GAPS -> Go(t, "Another one") { put.clear(); turn.set(0.0); swing.set(0.0); step = Step.HEAD; stage.asked() }
        Step.SEEN -> Go(t, "Next", said != null && !turn.busy) { step = Step.PAPER }
        Step.PAPER -> Go(t, "Done") { stage.done(Keepsake("If a mirror leans, stand it 'upright' first: with your hands, or in your mind.", "AA′ ⟂ mirror", "Upright, the twin is straight across and just as far behind.")) } } }) { s ->
        val d = LocalDensity.current.density
        if (step == Step.PAPER) { RealPaper(s, stage.still, awake); return@Place }
        val plot = remember(leaf, s) { Plot.fit(Span(leaf.mid - P(leaf.far, leaf.far), leaf.mid + P(leaf.far, leaf.far)), s, 4 * d) }; fun show(p: P): P { return spin(p, leaf.mid, turn.v) }; fun lay(p: P): P { return spin(p, leaf.mid, -turn.v) }; val c = plot.at(leaf.mid); val art = remember(leaf, s, d) { PaperArt(plot, leaf.g, leaf.front, leaf.mid, leaf.far, s, d) }
        SideEffect { mm = plot.scale / d / 160 * 25.4 }
        val flap = remember(plot, step) { if (step == Step.SWING || step == Step.SEEN) half(plot, leaf.g.moved(::show), leaf.front, 30.0).also { it.op(it, art.turned(turn.f, c), PathOperation.Intersect) } else null }
        val places = step == Step.EYE || step == Step.AGAIN || step == Step.HEAD; var from by remember { mutableStateOf(0.0) }
        val hands = Modifier.strokes(step, onDown = { o -> val p = lay(plot.back(o)); if (places) { hold = put.indices.filter { (plot.at(show(put[it])) - o).getDistance() < (if (put.size < n) 26 else 40) * d }.minByOrNull { put[it] far p } ?: -1; if (hold < 0 && put.size < n) { put += p; hold = put.lastIndex }; if (hold < 0) { hold = put.indices.minBy { put[it] far p }; put[hold] = p }; true } else if (step == Step.TURN) { from = (plot.back(o) - leaf.mid).dir - turn.v; true } else false },
            onMove = { o, _ -> if (places && hold >= 0) put[hold] = lay(plot.back(o)) else if (step == Step.TURN) turn.set((plot.back(o) - leaf.mid).dir - from) }, onUp = { _, _ -> hold = -1 }).wakes(awake)
        Scene("White paper with a mirror line and ${if (n == 1) "an ink drop" else "a matchstick"} on one side", Seen(step.name, { plot.at(show(it)) }, leaf.g, leaf.ps), hands) { plot.ink.clear(); art.desk(this); val tags = ArrayList<Tag>(); val g = leaf.g.moved(::show); val ps = leaf.ps.map(::show); val truth = leaf.truth.map(::show)
            rotate(-turn.f, c) { drawPath(art.shade, Color(0x33000000)); drawPath(art.sheet, Color(0xFFFFFDF6)) }
            fun ink(a: List<P>, color: Color, alpha: Float = 1f, over: Boolean = false) { if (n == 1) put(DROP, plot.at(a[0]), 40 * d, (if (over) 2 * g.run.dir - 70 - turn.v else 70 + turn.v), over, if (color == INK) null else color, alpha) else { side(plot, a[0], a[1], (if (color == INK) Color(0xFFC58A4A) else color).copy(alpha = alpha), 6.dp); dot(plot, a[0], (if (color == INK) Color(0xFFB3261E) else color).copy(alpha = alpha), 8.dp) }; for (p in a) plot.ink.dot(plot.at(p), 13 * d) }
            val printed = step == Step.GAPS || step == Step.SEEN && said != null
            if (printed) ink(truth, Hue.twinDeep, 0.85f, true)
            mirror(plot, g, -leaf.front, dark = false); ink(ps, INK)
            if (swing.v > 0 && swing.v < 1) folded(plot, g, swing.v) { flap?.let { drawPath(it, Color(0xFFF1EBDC)) }; ink(ps, INK) }
            if (step == Step.TURN || step == Step.AGAIN) plumb(art, down, stands)
            fun mark(p: P, color: Color, i: Int, big: Boolean) { val o = plot.at(show(p)); val k = 8 * d; halo(o, 15 * d, color, if (big) 1f else 0f); if (n == 1 || i == 1) { drawLine(color, o - Offset(k, k), o + Offset(k, k), 3 * d, StrokeCap.Round); drawLine(color, o - Offset(k, -k), o + Offset(k, -k), 3 * d, StrokeCap.Round) } else drawCircle(color, 8 * d, o, style = Stroke(3 * d)); plot.ink.dot(o, 12 * d) }
            if (step == Step.EYE && put.isEmpty()) ghostRing(plot.at(ps[0]), (20 + 6 * breath.value) * d, t.glow)
            if (printed) for (i in truth.indices) { thread(plot, g, ps[i], truth[i], t, square = i == 0, color = Hue.goodDeep) }
            if (step == Step.GAPS) for (i in first.indices) { side(plot, show(first[i]), truth[i], Hue.missDeep, 2.5.dp); side(plot, show(put[i]), truth[i], t.key, 2.5.dp); mark(first[i], Hue.missDeep, i, false) }
            if (step == Step.SEEN && said?.right == false) for (i in truth.indices) thread(plot, g, ps[i], show(put[i]), t, color = Hue.missDeep)
            if (step != Step.TURN && step != Step.PAPER) for (i in put.indices) mark(put[i], if (step == Step.SEEN && said?.right == false) Hue.missDeep else t.key, i, hold == i)
            if (step == Step.GAPS) { tags += near("leaning", show(first[0]), 90.0, Hue.missDeep, 16f); tags += near("upright", show(put[0]), -90.0, t.key, 16f) }
            if (n == 2 && put.size == 2 && printed.not()) side(plot, show(put[0]), show(put[1]), t.key.copy(alpha = 0.5f), 2.dp, dash = true)
            names(plot, names, tags, Color(0xFFFFFDF6)) } } }
private val INK = Color(0xFF21264A)
/** A blot with its splashes to one side, so that its print can be told from it. */
private val DROP = Thing(Bit("M-24 0C-26 -16 -12 -26 2 -24C20 -22 26 -10 24 4C22 20 8 26 -6 23C-18 20 -23 12 -24 0Z", 0xFF21264A), Bit("M28 -20A6 6 0 1 0 40 -20A6 6 0 1 0 28 -20ZM36 -4A4 4 0 1 0 44 -4A4 4 0 1 0 36 -4ZM22 -34A4 4 0 1 0 30 -34A4 4 0 1 0 22 -34Z", 0xFF21264A), Bit("M-12 -8Q-8 -16 2 -16", 0xFF6E78B8, 4f))

/** The desk, the sheet and the string stay the same from frame to frame. */
private class PaperArt(plot: Plot, g: Glass, front: Int, mid: P, far: Double, s: Size, private val d: Float) { private val c = plot.at(mid); private val w = min(plot.px(far) * 2.02f, s.width * 1.02f); private val h = max(w, min(s.height * 0.96f, w * 1.25f)); private val box = Rect(c.x - w / 2, c.y - h / 2, c.x + w / 2, c.y + h / 2)
    val sheet = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(box, CornerRadius(5 * d))) }; val shade = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(box.translate(Offset(0f, 5 * d)), CornerRadius(5 * d))) }
    private val wood = Path().apply { val r = Random(5); repeat(26) { val y = r.nextFloat() * s.height; val x = r.nextFloat() * s.width - 60 * d; moveTo(x, y); quadraticTo(x + 60 * d, y + (r.nextFloat() - 0.5f) * 8 * d, x + (90 + 90 * r.nextFloat()) * d, y) } }; private val pen = Stroke(1.5f * d, cap = StrokeCap.Round); val hang = Offset(s.width / 2, 0f); val long = s.height * 0.86f
    /** The brass weight, pointing down from where the string ends. */ val bob = Path().apply { val k = 9 * d; moveTo(-k, 0f); lineTo(k, 0f); lineTo(0f, k * 2.2f); close() }
    fun desk(s: DrawScope) = s.drawPath(wood, Color(0x2E7A4B00), style = pen)
    fun turned(deg: Float, about: Offset): Path { val m = androidx.compose.ui.graphics.Matrix().apply { translate(about.x, about.y); rotateZ(-deg); translate(-about.x, -about.y) }; return Path().apply { addPath(sheet); transform(m) } } }
/** A weight on a string: it shows which way is down, however the phone is held. */
private fun DrawScope.plumb(a: PaperArt, down: P, stands: Boolean) { val u = Offset(down.x.toFloat(), -down.y.toFloat()); val from = center - u * (a.long / 2); val end = center + u * (a.long / 2); val c = if (stands) Hue.goodDeep else Color(0xFF9C2512); drawLine(c.copy(alpha = 0.55f), from, end, 2.dp.toPx(), StrokeCap.Round); withTransform({ translate(end.x, end.y); rotate((270 - down.dir).toFloat(), Offset.Zero) }) { drawPath(a.bob, Color(0xFFB98A34)) }; drawCircle(c, 4.dp.toPx(), end) }

/** Folded paper and a pencil going through it; then it opens, with two holes. */
@Composable private fun RealPaper(s: Size, still: Boolean, awake: Awake) { val frames = rememberFrames(on = !still, awake = awake); val d = LocalDensity.current.density; val u = min(s.width / 330f, s.height / 330f)
    val sheet = remember(s) { Path().apply { moveTo(-20f * u, -140 * u); lineTo(125 * u, -100 * u); lineTo(125 * u, 120 * u); lineTo(-20 * u, 140 * u); close() } }; val back = remember(s) { Path().apply { moveTo(-20f * u, -140 * u); lineTo(118 * u, -120 * u); lineTo(118 * u, 104 * u); lineTo(-20 * u, 140 * u); close() } }; val open = remember(s) { Path().apply { moveTo(-20f * u, -140 * u); lineTo(-150 * u, -110 * u); lineTo(-150 * u, 112 * u); lineTo(-20 * u, 140 * u); close() } }
    Canvas(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { contentDescription = "Folded paper with a pencil pushed through it, then opened: two holes, twins of each other"; shows(Seen("PAPER", { Offset.Zero })) }) { val k = if (still || awake.asleep) 1f else (frames.value % 5f) / 5f; val push = smooth(min(1.0, k * 3.2)).toFloat(); val out = smooth((k - 0.45) * 5).toFloat()
        withTransform({ translate(center.x + 6 * u, center.y) }) { val hole = Offset(62 * u, 5 * u); drawPath(back, Color(0xFFE8E0CC)); if (out > 0) drawPath(open, Color(0xFFFFFDF6), out); drawPath(sheet, Color(0xFFFFFDF6), 1f)
            drawLine(Hue.glassDeep, Offset(-20 * u, -140 * u), Offset(-20 * u, 140 * u), 5 * d, StrokeCap.Round); drawCircle(INK, 8 * u, hole)
            if (out > 0) { drawCircle(INK, 8 * u, Offset(-98 * u, 5 * u), out); drawLine(Hue.goodDeep.copy(alpha = out), hole, Offset(-98 * u, 5 * u), 2.5f * d, StrokeCap.Round, DASH.on(d)) }
            val tip = hole + Offset(34 * u, -34 * u) * ((1 - push) + out * 1.4f); if (out < 1) { val dir = Offset(0.707f, -0.707f); drawLine(Color(0xFF3A2A1A), tip, tip + dir * (14 * u), 5 * u, StrokeCap.Round); drawLine(Color(0xFFE9C48C), tip + dir * (10 * u), tip + dir * (24 * u), 11 * u); drawLine(Color(0xFF21365A), tip + dir * (24 * u), tip + dir * (84 * u), 14 * u); drawLine(Color(0xFFE8505B), tip + dir * (84 * u), tip + dir * (94 * u), 14 * u, StrokeCap.Round) } } } }
