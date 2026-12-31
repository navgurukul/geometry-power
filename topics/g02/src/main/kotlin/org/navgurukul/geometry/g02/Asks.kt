package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

/** One question, answered once. [posed] is false when the way the figure lies is what the question is about. */
@Composable
internal fun AskOne(stage: Stage, p: Ask2, button: String = "Next", posed: Boolean = false, onDone: () -> Unit) { LaunchedEffect(p) { stage.asked() }; when (p) {
    is MostTurn -> AskMost(stage, p, button, posed, onDone); is SameTurn -> AskSame(stage, p, button, posed, onDone); is NameIt -> AskName(stage, p, button, posed, onDone)
    is StopThere -> AskStop(stage, p, button, onDone); is TurnsAdd -> AskTurns(stage, p, button, onDone); else -> error("Not a question for this screen: ${p.family}") } }

private fun paper(a: Long, b: Long) = Brush.verticalGradient(listOf(Color(a), Color(b)))
private val INKS = listOf(Color(0xFF0E7C86), Color(0xFFD3225F), Color(0xFF5B2F92), Color(0xFFB44A00))
/** A thought to go on with, for someone who asks for one. */
private fun nudge(p: Ask2, depth: Int) = when (p) { is MostTurn -> if (depth <= 1) "Look near the corner, not at the ends." else "Follow each arc from its start line."; is SameTurn -> if (depth <= 1) "Turn your hand along with it." else "Make the lines longer in your mind. What stays?"
    is NameIt -> if (depth <= 1) "Which line did it start from?" else if (depth == 2) "Is it past a square corner? Past a straight line?" else "What is left of a full turn?"; is StopThere -> if (depth <= 1) "Which line did it start from?" else "Go one 'right angle' at a time."; is TurnsAdd -> if (p.total) "Wind one card after the other." else "Follow the arcs, one card at a time."; else -> "" }
/** A small round button that gives a nudge. */
@Composable private fun BoxScope.Ask4(on: Boolean, onTap: () -> Unit) { if (on) Nudge(Modifier.align(Alignment.TopEnd).padding(horizontal = 10.dp), 48.dp, onTap) }
@Composable private fun Nudge(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 54.dp, onTap: () -> Unit) { Press(onTap, modifier.size(size).semantics { contentDescription = "Give me a nudge" }, color = Color(0xCCFFFFFF), shape = CircleShape) { T("?", display(20.sp, Hue.soft)) } }

// ------------------------------------------------------------------------------------------------ which turned the most?

/** The middle of the smallest circle round the two lines, counted from the corner, and its radius: a picture that turns about this middle never leaves its card. For turns up to a straight line. */
internal fun Corner.round(): Pair<Offset, Float> { val h = t * PI / 360; val m = ray(s + way * t / 2.0); return if (t >= 90) m * (a * cos(h)) to (a * sin(h)).toFloat() else (a / (2 * cos(h))).let { m * it to it.toFloat() } }

/** Four pictures that a finger can turn, as pictures on a table: whoever sees that turning a picture keeps its turn can lay two start lines the same way and compare. */
@Composable
private fun AskMost(stage: Stage, p: MostTurn, button: String, posed: Boolean, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current; val buzz = rememberBuzz()
    val cs = remember(p) { if (posed) p.corners.map { it.sat(stage.pose(), stage.rng) } else p.corners }
    var sel by remember(p) { mutableIntStateOf(-1) }; var pick by remember(p) { mutableIntStateOf(-1) }; var hint by remember(p) { mutableStateOf(false) }; var up by remember(p) { mutableStateOf(false) }; val lift = rememberGlide(stage.still, p); val lie = rememberGlide(stage.still, p); val weak = stage.offersTracing || stage.gap(Sense.ANGLE, 90.0) > p.ahead
    // How far each picture has been turned on the table.
    val lean = remember(p) { mutableStateListOf<Double>().apply { repeat(cs.size) { add(0.0) } } }; fun now(i: Int) = cs[i].copy(s = cs[i].s + lean[i])
    /** One tap turns a picture on to the next step of 15° counted from level, so that taps alone can lay two start lines the same way. */
    fun tap(way: Int) { val s = now(sel).s / 15; lean[sel] += ((if (way > 0) floor(s + 1e-6) + 1 else ceil(s - 1e-6) - 1) - s) * 15 }
    fun lay() { up = true; lie.set(0.0); lie.run(900) { for (i in cs.indices) lean[i] += stepFrom(norm(now(i).s), 0.0); lie.set(0.0) } }
    fun choose() { if (pick >= 0 || sel < 0) return; pick = sel; stage.tell(p, letter(pick), cs[p.best].look(others = 0), hints = if (hint || up) 1 else 0); if (pick == p.best) sounds.good() else sounds.thud(); lift.run(1500) }
    val b = letter(p.best); val mine = if (pick < 0) "" else letter(pick)
    Place(if (pick < 0) "Which of these 'turned' the most?" else if (pick == p.best) "Yes, $b. Put on one line, it opens widest." else when (p.slip(mine)) { Bug.ARM -> "$mine has the longest lines. But put on one line, $b opens widest."; Bug.ARC -> "The arc of $mine is long, for it lies far out. Put on one line, $b opens widest."; Bug.GAP -> "The ends of $mine are furthest apart. But put on one line, $b opens widest."; else -> "Put on one line, $b opens wider than $mine." },
        paper(0xFFEAF1F0, 0xFFCFDFDD), more = if (pick >= 0) null else if (hint) nudge(p, stage.depth) else "You can turn each one with a finger.", pad = { if (pick >= 0) Go(button, !lift.busy, onClick = onDone) else { if (weak && !up) Slip("Turn all start lines the same way", size = 16f) { lay() }
            Bar(gap = 8.dp) { TurnButton(true, sel >= 0) { tap(1) }; Go("This one", sel >= 0 && !lie.busy, wide = 120.dp) { choose() }; TurnButton(false, sel >= 0) { tap(-1) }; if (!hint) Nudge { hint = true } } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val cw = W / 2; val ch = H / 2; val k = (min(cw - 24 * d, ch - 26 * d) / 2 / cs.maxOf { it.round().second }).coerceAtMost(1.6f * d)
        val mid = cs.indices.map { i -> Offset(if (cs.size == 3 && i == 2) W / 2 else cw * (i % 2 + 0.5f), ch * (i / 2 + 0.5f)) }; val far = min(W / 2 - 34 * d, H * 0.60f); val home = Offset(W / 2 - (if (p.corners[p.best].t < 80) far * 0.4f else 0f), (H + far) / 2 - 6 * d); val rank = cs.indices.sortedBy { cs[it].t }
        fun under(at: Offset) = mid.indices.minBy { (mid[it] - at).getDistance() }
        Canvas(Modifier.fillMaxSize().testTag("four").semantics { shows(p); contentDescription = "${cs.size} corners, ${cs.indices.joinToString(", ") { letter(it) }}." + if (sel >= 0) " ${letter(sel)} is marked." else "" }.finger(onDown = { at -> (pick < 0 && !lie.busy).also { if (it) sel = under(at) } },
            onMove = { at, by -> if (pick < 0 && sel >= 0) lean[sel] += turned(mid[sel], at - by, at, 8 * d) },
            // A start line that lies nearly level or upright comes to rest there.
            onUp = { _, tapped -> if (!tapped && pick < 0 && sel >= 0) { val s = norm(now(sel).s); val near = (s / 90).roundToInt() * 90.0; if (abs(s - near) < 6) { lean[sel] += near - s; buzz() } } })) {
            val e = lift.at; for (i in cs.indices) { val c = mid[i]; val a = 1 - ramp(e, 0f, 0.3f); val z = Size(cw - 12 * d, ch - 10 * d); val o = c - Offset(z.width / 2, z.height / 2); drawRoundRect(Color.White.copy(alpha = 0.62f * a), o, z, CornerRadius(20 * d)); if (i == sel) drawRoundRect(Hue.deep.copy(alpha = a), o, z, CornerRadius(20 * d), style = Stroke(3 * d))
                geo(set, letter(i), o + Offset(17 * d, 17 * d), display(19.sp, INKS[i].copy(alpha = a))) }
            val m = ramp(e, 0.1f, 0.85f); for (i in rank.reversed()) { val o = now(i); val s = o.s + stepFrom(norm(o.s), 0.0) * maxOf(lie.at, m); val q = o.copy(s = s); val v = mix(mid[i] - q.round().first * k, home, m)
                if (m > 0.6f) { val r = far - (if (rank.indexOf(i) % 2 == 0) 0f else 26 * d); dots(v, v + ray(s + o.t) * (r - 14 * d), INKS[i].copy(alpha = (m - 0.6f) / 0.4f), 3.5f * d); geo(set, letter(i), v + ray(s + o.t) * r, display(if (i == p.best) 24.sp else 18.sp, INKS[i].copy(alpha = (m - 0.6f) / 0.4f))) }
                val kk = k * (1 + m * ((far - 52 * d) / (cs.maxOf { it.a } * k) - 1).coerceIn(-0.4f, 0.7f)); val pens = if (m == 0f) ON_LIGHT else Pens(ON_LIGHT.start, INKS[i], INKS[i], INKS[i].copy(alpha = 0.14f)); corner(v, q, kk, pens) } }
        Here { if (pick < 0) { mid.forEachIndexed { i, at -> Hush("Corner ${letter(i)}", at, 72.dp) { sel = i } } } } } }

// ------------------------------------------------------------------------------------------------ which turned just as much?

@Composable
private fun AskSame(stage: Stage, p: SameTurn, button: String, posed: Boolean, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current; val buzz = rememberBuzz()
    val model = remember(p) { if (posed) p.model.sat(stage.pose(), stage.rng) else p.model }; val cs = remember(p) { if (posed) p.options.map { it.sat(stage.pose(), stage.rng) } else p.options }
    var pick by remember(p) { mutableIntStateOf(-1) }; var hint by remember(p) { mutableStateOf(false) }; var paper by remember(p) { mutableStateOf(false) }; var on by remember(p) { mutableIntStateOf(-1) }; var sel by remember(p) { mutableIntStateOf(-1) }
    val go = rememberGlide(stage.still, p, start = 1.0); // The tracing goes from one corner to the next: 0 is the model, 1 to 4 the others.
    var from by remember(p) { mutableIntStateOf(0) }; val turn = rememberSpin(model.s, stage.still, p)
    val weak = stage.offersTracing || stage.gap(Sense.ANGLE, model.t.toDouble()) > p.closest
    fun carry(i: Int, then: () -> Unit = {}) { from = on + 1; on = i; go.set(0.0); go.run(750, then = then) }
    /** The tracing comes to lie a little off the lines, on the side where there is room for it. The last bit of turning is the learner's. */
    fun mark(i: Int) { sel = i; if (paper) { carry(i); val s = listOf(35.0, -35.0).map { cs[i].s + it }.minBy { apart(it + model.t / 2.0, if (i % 2 == 0) 0.0 else 180.0) }; turn.to(turn.at + stepFrom(norm(turn.at), norm(s))) } }
    fun choose() { if (pick >= 0 || sel < 0) return; val i = sel; pick = i; stage.tell(p, letter(i), cs[p.best].look(), hints = if (hint || paper) 1 else 0, turned = apart(model.s, cs[p.best].s)); if (i == p.best) sounds.good() else sounds.thud()
        fun fit(j: Int, then: () -> Unit) { carry(j) { turn.walk(turn.at + stepFrom(norm(turn.at), norm(cs[j].s)), 2000, then) } }
        fit(i) { if (i != p.best) fit(p.best) {} } }
    val best = letter(p.best); val mine = if (pick < 0) "" else letter(pick); val longer = if (cs[p.best].a > model.a) "longer" else "shorter"
    Place(if (pick < 0) (if (paper && on >= 0) "Turn the tracing. Does it fit?" else if (paper) "Tap a corner to lay the tracing on it." else "The top one 'turned' this much. Which other turned the same?") else if (pick == p.best) "Yes, $best. Its lines are $longer, its 'turn' is the same." else if (p.slip(mine) == Bug.ARM) "$mine has lines just as long, but another turn. $best fits." else "The tracing does not fit on $mine. It fits on $best.",
        paper(0xFFF3EDF8, 0xFFDDD0EA), more = if (hint && pick < 0 && !paper) nudge(p, stage.depth) else null, pad = { if (pick >= 0) Go(button, !go.busy && !turn.busy, onClick = onDone) else if (paper) Bar { TurnButton(true, on >= 0) { turn.set(turn.at + 5) }; Go("This one", on >= 0 && !go.busy) { choose() }; TurnButton(false, on >= 0) { turn.set(turn.at - 5) } } else { if (weak) Slip("Use tracing paper", size = 16f) { paper = true; if (sel >= 0) mark(sel) }; Bar { Go("This one", sel >= 0) { choose() }; if (!hint) Nudge { hint = true } } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val th = H * 0.32f; val cw = W / 2; val ch = (H - th) / 2; val k = scaleFor(listOf(model) + cs, cw - 34 * d, min(ch, th) - 24 * d, 1.4f * d)
        val mid = cs.indices.map { Offset(cw * (it % 2 + 0.5f), th + ch * (it / 2 + 0.5f)) }; val top = model.centred(Offset(W / 2, th / 2), k); val vs = cs.mapIndexed { i, c -> c.centred(mid[i], k) }; val all = listOf(top) + vs
        Canvas(Modifier.fillMaxSize().testTag("five").semantics { shows(p); contentDescription = "One corner on top, and four more: A, B, C, D" }.finger(onDown = { pick < 0 },
            onMove = { at, by -> if (paper && on >= 0) { val v = vs[on]; val t = turned(v, at - by, at, 12 * d); turn.by(t) } },
            onUp = { at, tapped -> if (tapped && at.y > th) { mark(mid.indices.minBy { (mid[it] - at).getDistance() }) } else if (paper) { turn.settle(5.0) { if (on >= 0 && cs[on].let { apart(turn.at, it.s) < 1 }) buzz() } } })) {
            drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(W * 0.16f, 3 * d), Size(W * 0.68f, th - 8 * d), CornerRadius(20 * d))
            for (i in cs.indices) { val z = Size(cw - 14 * d, ch - 10 * d); val o = mid[i] - Offset(z.width / 2, z.height / 2); drawRoundRect(Color.White.copy(alpha = 0.45f), o, z, CornerRadius(20 * d)); if (i == (if (pick >= 0) pick else sel)) drawRoundRect(Hue.deep, o, z, CornerRadius(20 * d), style = Stroke(3 * d)); geo(set, letter(i), o + Offset(16 * d, 16 * d), display(19.sp, Hue.ink)); corner(vs[i], cs[i], k, wash = false) }
            corner(top, model, k)
            // The tracing: the model's turn with its lines run on as far as they are needed.
            if (on >= 0) { val v = mix(all[from], all[on + 1], go.at); val q = model.copy(s = turn.at); val run = maxOf(model.a, if (on >= 0) cs[on].a else 0) * k; val rani = Hue.rani; wedge(v, 26 * d, q.s, q.t.toDouble(), rani.copy(alpha = 0.22f)); for (x in listOf(q.s, q.end)) { drawLine(rani.copy(alpha = 0.85f), v, v + ray(x) * q.a * k, 3 * d, StrokeCap.Round); dots(v + ray(x) * q.a * k, v + ray(x) * run, rani, 3 * d) }; turnArc(v, 26 * d, q.s, q.t.toDouble(), rani, 2.5.dp) } }
        Here { if (pick < 0) mid.forEachIndexed { i, at -> Hush("Corner ${letter(i)}", at, 72.dp) { mark(i) } } } } }

// ------------------------------------------------------------------------------------------------ what is it called?

private fun Name.what() = when (this) { Name.ACUTE -> "It stops before a square corner"; Name.RIGHT -> "It is exactly a square corner"; Name.OBTUSE -> "It is between a square corner and a straight line"; Name.STRAIGHT -> "Half a turn, so its two lines make one"; Name.REFLEX -> "It goes past a straight line"; Name.FULL -> "It comes all the way round" }

@Composable
private fun AskName(stage: Stage, p0: NameIt, button: String, posed: Boolean, onDone: () -> Unit) { val sounds = LocalSounds.current; val dens = LocalDensity.current; val set = rememberGeo()
    val p = remember(p0) { if (posed) p0.copy(c = p0.c.sat(stage.pose(), stage.rng)) else p0 }; val c = p.c; val lean = rememberSpin(0.0, stage.still, p); var given by remember(p) { mutableStateOf<String?>(null) }; var hint by remember(p) { mutableStateOf(false) }; var tile by remember(p) { mutableStateOf(false) }; val play = rememberGlide(stage.still, p, start = 1.0); val weak = stage.slack(Sense.ANGLE, 90.0) > 15
    // Something from the learner's own world that really opens about this far.
    val thing = remember(p) { if (p.square) null else List(4) { stage.thing(Form.CORNER) }.firstOrNull { abs(it.w.first - c.t) <= 12 && nameOf(it.w.first) == p.name } }
    // The picture may have been turned before the answer: a rule that reads it from level reads it as it lies then.
    var judged by remember(p) { mutableStateOf(p) }
    fun say(g: String) { if (given != null) return; given = g; lean.hold(); judged = p.copy(c = c.copy(s = norm(c.s + lean.at))); stage.tell(judged, g, judged.c.look(), hints = if (hint || tile) 1 else 0); if (g == p.answer) sounds.good() else sounds.thud(); play.set(0.0); play.run(700 + c.t * 5) }
    val g = given; val n = p.name
    Place(if (g == null) (if (p.square) "Is this a 'right angle'?" else if (thing != null) "${thing.name.replaceFirstChar { it.uppercase() }} opens this far. What is this turn called?" else "What is this turn called?") else if (g == p.answer) (if (p.square) (if (n == Name.RIGHT) "Yes. Tilted or not, it is a square corner." else "Yes, 'not right'. ${p.told().substringBefore(',')}.") else "Yes, '${n.word}'. ${n.what()}.") else when (judged.slip(g)) {
        Bug.SHORT -> "'${g.replaceFirstChar { it.uppercase() }}' is the other side. This arc goes past a straight line: '${n.word}'."; Bug.NONE -> if (n == Name.STRAIGHT) "Its two lines make one, but it turned half way: '${n.word}'." else "The lines meet again, but it turned all the way: a '${n.word}'."; Bug.SQUARE -> "It is tilted, and still a square corner: 'right'."
        Bug.LEVEL -> if (p.square) p.told() else "Count from its 'own' start line, not from level. This is '${n.word}'."; else -> if (p.square) p.told() else "${n.what()}. That is '${n.word}'." },
        paper(0xFFFFF4DC, 0xFFF6DDB0), more = if (g != null) null else if (hint) nudge(p, stage.depth) else if (thing == null) "You can turn it with a finger." else null, pad = {
            if (g != null) Go(button, !play.busy, onClick = onDone) else { if (weak && !tile) Slip("Hold a square corner to it", size = 16f) { tile = true }
                if (p.square) Bar { Slip("Yes, right") { say(Name.RIGHT.word) }; Slip("No, not right") { say(NOT_RIGHT) } } else { Bar(gap = 7.dp) { for (x in listOf(Name.ACUTE, Name.RIGHT, Name.OBTUSE, Name.STRAIGHT)) Slip(x.word, size = 16f) { say(x.word) } }; Bar(gap = 7.dp) { Slip(Name.REFLEX.word, size = 16f) { say(Name.REFLEX.word) }; Slip(Name.FULL.word, size = 16f) { say(Name.FULL.word) }; Slip("no angle", size = 16f) { say(NO_ANGLE) } } } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val still = c.copy(r = (c.r * 1.4).toInt().coerceAtMost((c.a * 0.55).toInt())); val k = min(min(W, H) * 0.46f / c.a, 1.6f * d); val m0 = Offset(W / 2, H / 2)
        // The picture may be turned, as paper on a table may: its name does not change.
        Canvas(Modifier.fillMaxSize().testTag("picture").semantics { shows(p); contentDescription = "A corner with an arc that shows its turn" }.finger(onDown = { (g == null).also { if (it) lean.hold() } }, onMove = { at, by -> if (given == null) lean.by(turned(m0, at - by, at, 12 * d)) }, onUp = { _, tapped -> if (tapped && given == null) lean.to(lean.at + 30) })) { val c = p.c.copy(s = p.c.s + lean.at); val big = still.copy(s = c.s); val v = big.centred(m0, k); val e = if (g == null) 1f else play.at; val way = c.way
            if (tile) rotate(-(c.s - if (way > 0) 0.0 else 90.0).toFloat(), v) { val s = 64 * d; drawRect(Color(0x551D8A8C), Offset(v.x, v.y - s), Size(s, s)); drawRect(Color(0xFF1D8A8C), Offset(v.x, v.y - s), Size(s, s), style = Stroke(1.5f * d)) }
            // While it is played again, the marks it passes: a square corner, a straight line.
            if (g != null) { val at = c.t * e; val far = c.a * k; if (at >= 89.9 || c.t < 90) dots(v, v + ray(c.s + 90 * way) * far, Color(0xFF1D8A8C), 3 * d); if (c.t < 90 || at >= 89.9) squareMark(v, c.s, way, 15 * d, Color(0xFF1D8A8C), 2 * d); if (at >= 179.9 && c.t > 180) dots(v, v - ray(c.s) * far, Hue.rani, 3 * d) }
            corner(v, big, k, upTo = e); if (g != null && e == 1f && !p.square && c.t != 360) { val m = c.s + way * (if (c.t < 90) c.t / 2.0 else if (c.t < 180) 45.0 else 135.0); tag(set, n.word, v + ray(m) * (big.r * k + 24 * d), Hue.turn, W) } }
        Here { Ask4(g == null && !hint) { hint = true } } } }
internal fun NameIt.told() = if (c.t == 90) "A square corner fits it exactly: 'right'." else if (c.t < 90) "It stops before a square corner, so it is 'not right'." else "It goes past a square corner, so it is 'not right'."

// ------------------------------------------------------------------------------------------------ turn it this much

@Composable
private fun AskStop(stage: Stage, p: StopThere, button: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val dens = LocalDensity.current; val buzz = rememberBuzz(); val line = rememberSpin(0.0, stage.still, p); var ok by remember(p) { mutableStateOf<Boolean?>(null) }; /** How far past the true place they stopped. */ var off by remember(p) { mutableDoubleStateOf(0.0) }; var mine by remember(p) { mutableStateOf("") }; var hint by remember(p) { mutableStateOf(false) }; val show = rememberSpin(0.0, stage.still, p); val step = if (p.posts) 45.0 else 5.0; val s = p.s.toDouble()
    // The line only goes the arrow's way, at most once round. How far it turned is what counts, not only where it stops.
    val hi = if (p.way > 0) 360.0 else 0.0; val lo = hi - 360
    fun stop() { if (ok != null) return; val u = abs(line.at); val slack = if (p.posts) 1.0 else stage.slack(Sense.ANGLE, p.t.toDouble()); val fine = if (p.posts) abs(u - p.t) < 1 else stage.estimated(Sense.ANGLE, u, p.t.toDouble()); mine = if (fine) p.answer else p.miss(u, slack); ok = fine; off = u - p.t
        stage.tell(p, mine, Corner(p.t, 100, 26, s, p.way).look(), hints = if (hint) 1 else 0, correct = fine); if (fine) sounds.good() else sounds.thud(); show.walk(p.way * p.t.toDouble(), 2400) }
    val much = sayEighths(p.eighths)
    Place(if (ok == null) "Go with the arrow. Turn the line by '$much'." else if (ok == true) (if (abs(off) <= 6) "Yes: '$much', from where it started." else "Near enough, a bit ${if (off > 0) "past" else "short"}. The marigold line is 'exact'.") else when (p.slip(mine)) { Bug.LEVEL -> "That is counted from the level line. This line 'started' somewhere else."; Bug.SHORT -> "That is what is 'left' of a full turn. The arc shows the turn itself."; else -> "'${much.replaceFirstChar { it.uppercase() }}' ends at the marigold line." },
        paper(0xFF24505A, 0xFF16323B), light = true, more = if (hint && ok == null) nudge(p, stage.depth) else null, pad = { if (ok != null) Go(button, !show.busy, true, onClick = onDone) else Bar { TurnButton(true, line.at < hi - 0.5, true) { line.set((((line.at / step).roundToInt() + 1) * step).coerceAtMost(hi)) }; Go("Stop here", abs(line.at) > 2 && !line.busy, true) { stop() }; TurnButton(false, line.at > lo + 0.5, true) { line.set((((line.at / step).roundToInt() - 1) * step).coerceAtLeast(lo)) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val R = min(W / 2 - 24 * d, H / 2 - 18 * d); val c = Offset(W / 2, H / 2)
        // A tap sends the line there the arrow's way. The start line itself is a whole turn away.
        fun face(dir: Double) { val u = (norm(p.way * (dir - s)) / step).roundToInt() * step; line.walk(p.way * if (u < 8) 360.0 else u, 1800) }
        Canvas(Modifier.fillMaxSize().testTag("ring").semantics { shows(p); contentDescription = "A ring${if (p.posts) " with eight posts" else ""}. The line is ${whereOf(line.at)}." }.finger(
            onDown = { q -> (ok == null && (q - c).getDistance() in 20 * d..R + 40 * d).also { if (it) line.hold() } }, onMove = { q, by -> line.by(turned(c, q - by, q, 20 * d), lo, hi) }, onUp = { q, tapped -> if (tapped) face(dirOf(q - c)) else line.settle(step, lo, hi) { buzz() } })) {
            drawCircle(Color(0x33000000), R + 14 * d, c); drawCircle(Color(0x55FFFFFF), R, c, style = Stroke(1.5f * d)); if (p.posts) for (i in 0 until 8) { val q = c + ray(i * 45.0) * R; drawCircle(Hue.dusk, 11 * d, q); drawCircle(Hue.chalk, 11 * d, q, style = Stroke(2.5f * d)) }
            // Which way to go.
            val tip = R - (if (p.posts) 27 else 14) * d; if (ok == null) turnArc(c, R * 0.86f, s + p.way * 9, p.way * 22.0, Color.White, 4.dp)
            if (ok != null) { wedge(c, 48 * d, s, show.at, Hue.turn.copy(alpha = 0.4f)); drawLine(Hue.turn, c, c + ray(s + show.at) * (tip - 2 * d), 9 * d, StrokeCap.Round); turnArc(c, 48 * d, s, show.at, Hue.turn, 4.dp) } else { wedge(c, 34 * d, s, line.at, Hue.turn.copy(alpha = 0.3f)); turnArc(c, 34 * d, s, line.at, Hue.turn, 3.5.dp, pitch = 10.dp) }
            drawLine(Hue.chalk, c, c + ray(s) * tip, 2.5f * d, StrokeCap.Round); drawCircle(Hue.chalk, 5 * d, c + ray(s) * tip); val e = c + ray(s + line.at) * tip; drawLine(ON_DARK.end, c, e, 5 * d, StrokeCap.Round); if (ok == null) { drawCircle(Color(0x55000000), 14 * d, e + Offset(0f, 2 * d)); drawCircle(ON_DARK.end, 12 * d, e); drawCircle(Hue.deep, 5 * d, e) }; drawCircle(ON_DARK.end, 5 * d, c) }
        Here { if (ok == null && p.posts) for (i in 0 until 8) Hush("Post ${i + 1}", c + ray(i * 45.0) * R) { face(i * 45.0) }; Ask4(ok == null && !hint) { hint = true } } } }

// ------------------------------------------------------------------------------------------------ several turns

/** A turn on a card: its own start line, twelve small marks to count by, and the arc. */
internal fun DrawScope.notched(c: Offset, r: Float, s: Double, k: Int, color: Color = Hue.deep, alpha: Float = 1f) { val u = r / 40; for (i in 0 until 12) { val o = ray(s - i * 30); drawLine(Hue.soft.copy(alpha = 0.55f * alpha), c + o * r * 0.86f, c + o * r, 1.3f * u) }
    wedge(c, r * 0.62f, s, -k * 30.0, Hue.turn.copy(alpha = 0.4f * alpha)); drawLine(ON_LIGHT.start.copy(alpha = alpha), c, c + ray(s) * r * 0.92f, 2f * u, StrokeCap.Round); drawCircle(ON_LIGHT.start.copy(alpha = alpha), 3f * u, c + ray(s) * r * 0.92f); drawLine(Hue.ink.copy(alpha = alpha), c, c + ray(s - k * 30.0) * r * 0.92f, 3.6f * u, StrokeCap.Round); turnArc(c, r * 0.62f, s, -k * 30.0, color.copy(alpha = alpha), (2.6f * u / density).dp) }

@Composable
private fun AskTurns(stage: Stage, p: TurnsAdd, button: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val dens = LocalDensity.current; val buzz = rememberBuzz(); val set = rememberGeo(); val lean = remember(p) { p.turns.map { stage.rng.nextInt(12) * 30.0 + stage.pose().tilt.coerceIn(0.0, 1.0) * 25 } }
    // Clockwise above 0 here, in degrees, like the cards.
    val hand = rememberSpin(0.0, stage.still, p); /** They have put the hand somewhere, even where it was: turns can end where they began. */ var placed by remember(p) { mutableStateOf(false) }; var done by remember(p) { mutableStateOf<String?>(null) }; var hint by remember(p) { mutableStateOf(false) }; val show = rememberSpin(0.0, stage.still, p); var leg by remember(p) { mutableIntStateOf(-1) }; val most = 48 * 30.0; val low = if (p.total) 0.0 else -most
    fun replay(i: Int) { if (i == p.turns.size) { leg = i; return }; leg = i; show.walk(show.at + p.turns[i] * 30.0, 1900) { replay(i + 1) } }
    fun say() { if (done != null) return; val k = (hand.at / 30).roundToInt(); val g = if (p.total) "$k" else "post ${(p.from + k).mod(12)}"; done = g; stage.tell(p, g, Corner(p.turns[0] * 30, 40, 24, norm(lean[0]), -1).look(), hints = if (hint) 1 else 0); if (g == p.answer) sounds.good() else sounds.thud(); replay(0) }
    val g = done
    Place(if (g == null) (if (p.total) "These turns came one after another. How much is that 'in all'?" else "The hand makes these turns, one after another. Where does it stop?") else if (g == p.answer) (if (p.total) "Yes. ${laps(p.sum)}" else "Yes, it stops there.") else when (p.slip(g)) { Bug.WRAPS -> "That shows only where it stopped."; Bug.SHORT -> "One card goes past a straight line. Follow its arc, the long way."; else -> "One after another, the turns reach this far." },
        paper(0xFFE3EEDC, 0xFFC3D8B7), more = if (g != null) (if (p.slip(g) == Bug.WRAPS) laps(p.sum) else null) else if (hint) nudge(p, stage.depth) else if (p.total) "Wind the ribbon that far." else null, lines = 3, pad = { if (g != null) Go(button, leg == p.turns.size, onClick = onDone) else Bar { TurnButton(true) { placed = true; hand.set(((hand.at / 30).roundToInt() * 30.0 - 30).coerceIn(low, most)) }; Go(if (p.total) "This much" else "Stops here", if (p.total) hand.at > 14 else placed && !hand.busy) { say() }; TurnButton(false) { placed = true; hand.set(((hand.at / 30).roundToInt() * 30.0 + 30).coerceIn(low, most)) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val n = p.turns.size; val cs = min(82 * d, (W - 24 * d) / n - 8 * d); val rib = if (p.total) 30 * d else 0f; val R = min(W / 2 - 22 * d, (H - cs - rib - 20 * d) / 2 - 14 * d); val c = Offset(W / 2, cs + 10 * d + (H - cs - rib - 10 * d) / 2); val from = 90 - p.from * 30.0
        Canvas(Modifier.fillMaxSize().testTag("dial").semantics { shows(p); contentDescription = "A dial with twelve marks and ${n} cards. " + if (p.total) "Ribbon wound: ${(hand.at / 30).roundToInt()} marks" else "The hand is at mark ${(p.from + (hand.at / 30).roundToInt()).mod(12)}" }.finger(
            onDown = { q -> (g == null && (q - c).getDistance() in 18 * d..R + 34 * d).also { if (it) hand.hold() } }, onMove = { q, by -> hand.by(-turned(c, q - by, q, 18 * d), low, most) }, onUp = { q, tapped -> placed = true; if (tapped) { if (!p.total) { val k = ((90 - dirOf(q - c)) / 30).roundToInt().mod(12); hand.walk((k - p.from).mod(12) * 30.0, 900) } } else hand.settle(30.0, low, most) { buzz() } })) {
            for (i in 0 until n) { val x = (W - n * cs - (n - 1) * 8 * d) / 2 + i * (cs + 8 * d); drawRoundRect(Color(0xFFFFFDF4), Offset(x, 3 * d), Size(cs, cs), CornerRadius(14 * d)); if (leg == i) drawRoundRect(Hue.deep, Offset(x, 3 * d), Size(cs, cs), CornerRadius(14 * d), style = Stroke(3 * d)); notched(Offset(x + cs / 2, 3 * d + cs / 2), cs / 2 - 9 * d, lean[i], p.turns[i]); geo(set, "${i + 1}", Offset(x + 10 * d, 13 * d), sans(12.sp, Hue.soft, FontWeight.Bold)) }
            drawCircle(Color(0xFFFFFDF4), R + 12 * d, c); drawCircle(Hue.soft.copy(alpha = 0.4f), R + 12 * d, c, style = Stroke(1.5f * d)); for (i in 0 until 12) drawCircle(if (i == p.from) ON_LIGHT.start else Hue.soft.copy(alpha = 0.55f), (if (i % 3 == 0) 4.5f else 3f) * d, c + ray(90 - i * 30.0) * R)
            val t = if (g == null) hand.at else show.at; val r0 = R * (if (p.total) 0.34f else 0.5f); val pitch = (R * 0.13f / d).dp; wedge(c, r0, from, -t, Hue.turn.copy(alpha = 0.22f)); drawLine(ON_LIGHT.start, c, c + ray(from) * R * 0.9f, 2.25f * d, StrokeCap.Round); turnArc(c, r0, from, -t, if (g == null) Hue.rani else Hue.deep, 5.dp, pitch = pitch)
            if (g != null && !p.total) drawLine(Hue.soft.copy(alpha = 0.5f), c, c + ray(from - hand.at) * R * 0.9f, 4 * d, StrokeCap.Round)
            drawLine(Hue.ink, c, c + ray(from - t) * R * 0.9f, 5 * d, StrokeCap.Round); drawCircle(Hue.ink, 6 * d, c); if (g == null) { val e = c + ray(from - t) * R * 0.9f; drawCircle(Hue.ink, 11 * d, e); drawCircle(Color.White, 5 * d, e) }
            // The ribbon laid out: twelve marks make one time round.
            if (p.total) { val full = W - 36 * d; val top = maxOf(24, ((if (g == null) (hand.at / 30).roundToInt() + 4 else maxOf(p.sum, (hand.at / 30).roundToInt())) + 11) / 12 * 12); val z = full / top; val y = H - 25 * d; drawRoundRect(Color(0x22000000), Offset(18 * d, y), Size(full, 18 * d), CornerRadius(5 * d)); drawRoundRect(if (g == null) Hue.rani else Hue.deep, Offset(18 * d, y), Size(((if (g == null) hand.at else show.at) / 30 * z).toFloat().coerceIn(0.1f, full), 18 * d), CornerRadius(5 * d)); if (g != null) drawLine(Hue.rani, Offset(18 * d + g.toInt() * z, y - 4 * d), Offset(18 * d + g.toInt() * z, y + 22 * d), 3 * d); for (i in 1 until top) drawLine(if (i % 12 == 0) Hue.ink else Color(0x66FFFFFF), Offset(18 * d + i * z, y - if (i % 12 == 0) 4 * d else 0f), Offset(18 * d + i * z, y + 18 * d + if (i % 12 == 0) 4 * d else 0f), (if (i % 12 == 0) 2.5f else 1f) * d) } }
        Here { if (g == null && !p.total) for (i in 0 until 12) Hush("Mark $i", c + ray(90 - i * 30.0) * R, 40.dp) { placed = true; hand.walk((i - p.from).mod(12) * 30.0, 900) }; if (g == null && !hint) Nudge(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = if (p.total) 38.dp else 0.dp)) { hint = true } }
    } }
/** So many notches in full turns, and what is over. */
internal fun laps(k: Int): String { val n = k / 12; val r = k % 12; val rounds = when (n) { 0 -> ""; 1 -> "one 'full turn'"; 2 -> "two 'full turns'"; 3 -> "three 'full turns'"; else -> "$n 'full turns'" }; val rest = nameOf(r * 30)?.let { "'${it.one}'" } ?: ""
    return "In all it made " + listOf(rounds, rest).filter { it.isNotEmpty() }.joinToString(" and ") + "." }
