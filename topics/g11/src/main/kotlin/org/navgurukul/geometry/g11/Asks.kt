package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Problem

import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall

/** One question, asked once and reported once. What was said is answered by the scene, never by a verdict. */
@Composable internal fun Question(stage: Stage, p: Problem, button: String = "Next", after: () -> Unit) { LaunchedEffect(p) { stage.asked() }
    when (p) { is TrueNames -> AskNames(stage, p, button, after); is EverySome -> AskHoops(stage, p, button, after); is ReadSticks -> AskSticks(stage, p, button, after); is MustIt -> AskMust(stage, p, button, after); is OneMore -> AskWord(stage, p, button, after); is BothNames -> AskBoth(stage, p, button, after); is MakeOne -> AskMake(stage, p, button, after); else -> LaunchedEffect(Unit) { after() } } }

/** A shape of paper, about [r] pixels from its middle to its farthest corner, with the marks for what it keeps. */
internal fun DrawScope.sample(c: Offset, r: Float, q: List<P>, a: Color = Wood.sun, b: Color = Wood.coral, small: Boolean = r < 60.dp.toPx(), show: Set<Mark> = if (small) setOf(Mark.CORNERS) else Mark.entries.toSet(), sticks: Boolean = false) { val m = P((q.minOf { it.x } + q.maxOf { it.x }) / 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2); val far = q.maxOf { it far m }; val plot = Plot(Rect(c.x - r, c.y - r, c.x + r, c.y + r), Span(m - P(far, far), m + P(far, far))); val o = q.map(plot::at)
    drawPath(outline(o.map { it + Offset(0f, 5.dp.toPx()) }), Color.Black.copy(alpha = 0.14f)); panel(o, plot.at(crossing(q)), 1f, a, b, if (small) 2 else 4); marks(plot, q, vows(q, 1e-6), show, nook = if (small) 7.dp else 15.dp); drawPath(outline(o), Wood.thread, style = Stroke((if (small) 2.4 else 3.2).dp.toPx(), join = StrokeJoin.Round)) }
/** "a 'rhombus'". */
internal val Kind.quoted get() = a.replace(say, "'$say'")
private const val TRAP = "Trapezium: at least one parallel pair."
private const val KITE = "Kite: two pairs of equal neighbours."
private fun Kind.promise() = "'${say.replaceFirstChar { it.uppercase() }}' promises $vow."

// ---- true-names ----

@Composable private fun AskNames(stage: Stage, p: TrueNames, button: String, after: () -> Unit) { // Small now and then, but never so small that a tick or an arrow is hard to see: its longest line is 1.5 to 2 on a sheet 2.4 wide.
    val q = remember(p) { p.ps?.let { ps -> val look = stage.pose(); look.pose(sized(ps, 2.0), stage.rng).map { it * (1 - 0.25 * look.small) } } }; val t = remember(p) { if (q != null) p.drawn(q) else p }; var on by remember(p) { mutableStateOf(emptySet<Kind>()) }; var shown by remember(p) { mutableStateOf(false) }; val sound = LocalSounds.current
    val right = t.right.toSet(); val wrong = (on - right).firstOrNull(); val missed = (right - on).lastOrNull()
    val say = if (!shown) (if (q != null) "Hang 'every' name this lantern has earned." else "Hang every name this hidden shape 'must' have.") else if (wrong != null) wrong.promise() else if (missed != null) "It earned '${missed.say}' too: ${missed.vow}." else "Every name it earned, and not one more."
    val under = if (!shown) (if (Kind.TRAPEZIUM in t.offered) TRAP else if (Kind.KITE in t.offered) KITE else "") else if (wrong == null) "" else if (q != null) "This lantern breaks that." else "Nobody promised that here."
    Benchtop(say, under, pad = { if (shown) MainButton(button, after, color = Wood.main) else MainButton("Hang them", { shown = true; val given = t.offered.filter { it in on }.told(); if (given == t.answer) sound.good() else sound.thud(); stage.answered(t, given, look = q?.let { Look.of(it, room = 2.4) }, stage = if (q == null) 3 else 2) }, color = Wood.main, enabled = on.isNotEmpty()) }) {
        if (q != null) Canvas(Modifier.sheet().semantics { contentDescription = "A lantern: " + Vow.entries.filter { vows(q, 1e-6) keeps it && !it.sticks }.joinToString(", ") { it.low } }) { paper(); val s = minOf(size.width, size.height); val plot = Plot(Rect((size.width - s) / 2, (size.height - s) / 2, (size.width + s) / 2, (size.height + s) / 2), Span(P(-1.2, -1.2), P(1.2, 1.2))); val m = P((q.minOf { it.x } + q.maxOf { it.x }) / 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2); val far = q.maxOf { it far m }; sample(center, plot.px(far), q, small = false) }
        else Promises(t.words, emptyList(), if (shown) t.kind else null)
        Streamers(if (shown) right else on, Modifier.fillMaxWidth(), t.offered, onTap = if (shown) null else ({ k -> on = if (k in on) on - k else on + k }), glow = if (shown) right - on else emptySet()) } }
/** Promises alone, on a sheet: [yes] are kept and [no] are broken. */
@Composable private fun Promises(yes: List<Vow>, no: List<Vow>, kind: Kind?) = androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().then(Modifier.paperBack()), androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) { for (v in yes) Say("✓  ${v.say}", style = sans(19.sp, Wood.ink, FontWeight.SemiBold), glow = Wood.glow); for (v in no) Say("✗  ${v.nay}", style = sans(19.sp, Wood.ink, FontWeight.SemiBold), glow = Wood.glow); if (kind != null) Say("So it must be ${kind.quoted}.", style = sans(19.sp, Wood.glow, FontWeight.Bold), glow = Wood.glow) }
private fun Modifier.paperBack() = this.then(Modifier.drawPaper())

// ---- every-or-some ----

/** What it means that this promise is broken. */
internal val Vow.nay get() = when (this) { Vow.HALVED -> "Not both sticks cut in half"; Vow.SAME -> "Sticks of two lengths"; Vow.SQUARE_ON -> "Sticks not square-on"; Vow.EVEN -> "Not four equal sides"; Vow.BOX -> "Not four square corners"; Vow.ONE_HALVED -> "No stick cut in half"; Vow.ONE_PARALLEL -> "No parallel sides"; Vow.BOTH_PARALLEL -> "Not both pairs of sides parallel"; Vow.ONE_SQUARE -> "No square corner"; Vow.OPPOSITE -> "Not both pairs of opposite sides equal"; Vow.ONE_OPPOSITE -> "No opposite sides equal"; Vow.NEIGHBOURS -> "No equal neighbours" }
private object Hoop { val ground = Color(0xFFE5DBF5); val ink = Color(0xFF2B1E46); val glow = Color(0xFF7B1E6B); val a = Color(0xFF3C8D5A); val aDark = Color(0xFF1D5733); val b = Color(0xFFE07B2A); val bDark = Color(0xFF8C420B); val main = Color(0xFF7B2E8E) }
/** Two hoops. Slide the small one in, half in or out, and the sentence below changes with it. */
@Composable private fun AskHoops(stage: Stage, p: EverySome, button: String, after: () -> Unit) { val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); var stop by remember(p) { mutableIntStateOf(-1) }; var x by remember(p) { mutableFloatStateOf(1f) }; var held by remember { mutableStateOf(false) }; var shown by remember(p) { mutableStateOf(false) }
    val said = listOf("every", "some", "never"); val truth = said.indexOf(p.answer); val stops = floatArrayOf(0f, 0.55f, 1f); val at by animateFloatAsState(if (held) x else stops[if (shown) truth else stop.coerceAtLeast(0).let { if (stop < 0) 2 else it }], if (held || still) snap() else spring(0.65f, 260f), label = "hoop"); val b = p.b; val a = p.a
    val near = stops.indices.minBy { abs(stops[it] - at) }; val now = if (held) near else if (shown) truth else if (stop < 0) -1 else stop
    val line = when (now) { -1 -> ""; 0 -> if (a != null) "'Every' ${b.say} is ${a.quoted}." else "'Every' ${b.say} has just one square corner."; 1 -> if (a != null) "'Some' ${b.many} are ${a.many}, and some are not." else "'Some' ${b.many} have just one square corner, and some do not."; else -> if (a != null) "'No' ${b.say} is ${a.quoted}." else "'No' ${b.say} has just one square corner." }
    val yes = remember(p) { p.yes.shuffled(stage.rng) }; val no = remember(p) { p.no.shuffled(stage.rng) }
    val task = if (!shown) "Slide the '${b.many}' to where they belong." else when (truth) { 0 -> "Every ${b.say} has ${a!!.vow}."; 1 -> if (a != null && b in a.names) "Every ${a.say} is ${b.quoted}, but not the other way round." else "This one is, and that one is not."; else -> "A shape with 'just one' square corner cannot be ${b.quoted}." }
    val under = if (!shown && (a == Kind.TRAPEZIUM || b == Kind.TRAPEZIUM)) TRAP else if (!shown && (a == Kind.KITE || b == Kind.KITE)) KITE else ""
    Bay(task, under, ground = Hoop.ground, ink = Hoop.ink, glow = Hoop.glow, pad = { if (shown) MainButton(button, after, color = Hoop.main) else { Side { Key("All in", "put the small hoop inside") { stop = 0; x = 0f }; Key("Half in", "put the small hoop half inside") { stop = 1; x = 0.55f }; Key("Outside", "put the small hoop outside") { stop = 2; x = 1f } }
        MainButton("It is so", { shown = true; if (stop == truth) sound.good() else sound.thud(); stage.answered(p, said[stop], guess = 0.33, stage = 3) }, color = Hoop.main, enabled = stop >= 0) } }) {
        BoxWithConstraints(Modifier.tall(230, 1.45f)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val rb = minOf(w * 0.185f, h * 0.27f); val ra = minOf(w * 0.30f, h * 0.44f); val ca = Offset(ra + w * 0.02f, h * 0.54f); val from = ca.x + ra * 0.18f; val to = w - rb - w * 0.015f; val c = Offset(from + (to - from) * at, h * 0.60f)
            Canvas(Modifier.fillMaxSize().testTag("hoops").semantics { contentDescription = line.replace("'", "").ifEmpty { "Two hoops, side by side" } }.finger(onDown = { o -> if (!shown && (o - c).getDistance() < rb * 1.35f) { held = true; x = at; true } else false }, onMove = { _, by -> val was = stops.indices.minBy { abs(stops[it] - x) }; x = (x + by.x / (to - from)).coerceIn(0f, 1f); if (stops.indices.minBy { abs(stops[it] - x) } != was) buzz() }, onUp = { _, _ -> held = false; stop = stops.indices.minBy { abs(stops[it] - x) }; x = stops[stop] })) {
                fun hoop(o: Offset, r: Float, col: Color, dark: Color, name: String, size: Float) { drawCircle(Color.Black.copy(alpha = 0.10f), r, o + Offset(0f, 5.dp.toPx()), style = Stroke(11.dp.toPx())); drawCircle(Color.White.copy(alpha = 0.45f), r, o); drawCircle(dark, r, o, style = Stroke(10.dp.toPx())); drawCircle(col, r, o, style = Stroke(7.dp.toPx())); drawCircle(Color.White.copy(alpha = 0.45f), r + 1.5.dp.toPx(), o, style = Stroke(1.5.dp.toPx())); val st = sans(size.sp, Color.White, FontWeight.Bold); val m = set.set(name, st); val bw = m.w + 16.dp.toPx(); val y = o.y - r; val lx = o.x.coerceIn(bw / 2 + 2, this.size.width - bw / 2 - 2); drawRoundRect(dark, Offset(lx - bw / 2, y - m.h * 0.62f), Size(bw, m.h * 1.24f), CornerRadius(m.h * 0.6f)); geo(set, name, Offset(lx, y), st) }
                hoop(ca, ra, Hoop.a, Hoop.aDark, a?.many ?: "just one square corner", 15f); hoop(c, rb, Hoop.b, Hoop.bDark, b.many, 15f)
                val s = rb * 0.40f; if (shown) { val y = yes.take(if (truth == 1) 1 else 3); val n = no.take(if (truth == 1) 1 else 3); if (truth == 1) { sample(c + Offset(-rb * 0.48f, rb * 0.08f), s, y[0]); sample(c + Offset(rb * 0.50f, rb * 0.08f), s, n[0]) } else (y + n).take(3).forEachIndexed { i, q -> sample(c + listOf(Offset(-rb * 0.42f, -rb * 0.12f), Offset(rb * 0.42f, -rb * 0.12f), Offset(0f, rb * 0.50f))[i], s, q) } }
                else if (p.seen) (yes.take(1) + no.take(2) + yes.drop(1)).take(3).forEachIndexed { i, q -> sample(c + listOf(Offset(-rb * 0.42f, -rb * 0.12f), Offset(rb * 0.42f, -rb * 0.12f), Offset(0f, rb * 0.50f))[i], s, q) } } }
        Say(line, Modifier.fillMaxWidth().heightIn(min = 58.dp), sans(22.sp, Hoop.ink, FontWeight.Bold, TextAlign.Center), Hoop.glow) } }

// ---- read-sticks ----

@Composable private fun AskSticks(stage: Stage, p: ReadSticks, button: String, after: () -> Unit) { val still = LocalStill.current; val sound = LocalSounds.current; val names = rememberNames(); var pick by remember(p) { mutableStateOf<Kind?>(null) }; var shown by remember(p) { mutableStateOf(false) }; val run = remember(p) { Animatable(0f) }; LaunchedEffect(shown) { if (shown) { if (still) run.snapTo(1f) else run.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) } }
    val look = remember(p) { if (p.drawn) stage.pose() else null }; val q = remember(p) { look?.pose(p.tips, stage.rng) ?: p.tips.map { spin(it, P.O, 14.0) } }
    val why = when { p.halved && p.same && p.square -> "Cut in half, equally long, square-on: a 'square'."; p.halved && p.same -> "Both cut in half, and equally long: a 'rectangle'."; p.halved && p.square -> "Both cut in half, and square-on: a 'rhombus'."; p.halved -> "Both cut in half, and no more: a 'parallelogram'."; p.kind == Kind.KITE -> "Only 'one' is cut in half, and they cross square-on: a 'kite'."; p.kind == Kind.TRAPEZIUM -> "Cut in the same share, ${short(p)}: a 'trapezium'."; else -> "That earns no name but 'quadrilateral'." }
    Benchtop(if (!shown) "A thread goes round the four tips: which name says 'most' about it?" else why, if (shown) (if (p.same && !p.halved) "Equal sticks, but not both cut in half." else if (p.square && !p.halved) "Square-on, but not both cut in half." else if (p.kind == Kind.TRAPEZIUM) "So two of its sides are parallel." else "") else TRAP,
        pad = { if (shown) MainButton(button, after, color = Wood.main) else MainButton("Tie the thread", { shown = true; if (pick == p.kind) sound.good() else sound.thud(); stage.answered(p, pick!!.say, guess = 1 / 7.0, look = look?.let { Look.of(q) }, stage = if (p.drawn) 2 else 3) }, color = Wood.main, enabled = pick != null) }) {
        if (p.drawn || shown) Canvas(Modifier.sheet().semantics { contentDescription = "Gold is cut into ${p.p} and ${p.q}, red into ${p.r} and ${p.s}. They cross at ${p.deg} degrees." }) { paper(); val plot = Plot.fit(q, size, 38.dp.toPx()); val o = q.map(plot::at); val m = crossing(q); val x = plot.at(m)
            if (run.value > 0f) { panel(o, x, 0.9f * run.value); if (run.value >= 1f) marks(plot, q, vows(q, 1e-7)); val all = o + o[0]; val long = (0..3).map { (all[it + 1] - all[it]).getDistance() }; var left = long.sum() * run.value; for (i in 0..3) { if (left <= 0f) break; val k = (left / long[i]).coerceAtMost(1f); drawLine(Wood.thread, all[i], all[i] + (all[i + 1] - all[i]) * k, 3.2.dp.toPx(), StrokeCap.Round); left -= long[i] } }
            stick(o[0], o[2], false); stick(o[1], o[3], true); drawCircle(Color(0xFF6B4A1F), 7.dp.toPx(), x); drawCircle(Color(0xFFFFF3D6), 5.dp.toPx(), x)
            corner(plot, q[2], m, q[3], Wood.ink, size = if (p.deg == 90) 20.dp else 28.dp, fill = false)
            if (run.value < 1f) names(plot, names, listOf(onSide("${p.p}", q[0], m, color = Wood.goldDark, size = 20f), onSide("${p.q}", m, q[2], color = Wood.goldDark, size = 20f), onSide("${p.r}", q[1], m, color = Wood.redDark, size = 20f), onSide("${p.s}", m, q[3], color = Wood.redDark, size = 20f), inCorner("${p.deg}°", q[2], m, q[3], color = Wood.ink, size = 17f)), Wood.paper) }
        else androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().paperBack(), androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) { Say("Gold is cut into '${p.p}' and '${p.q}'.", style = sans(21.sp, Wood.ink, FontWeight.SemiBold), glow = Wood.goldDark); Say("Red is cut into '${p.r}' and '${p.s}'.", style = sans(21.sp, Wood.ink, FontWeight.SemiBold), glow = Wood.redDark); Say("They cross at '${p.deg}°'.", style = sans(21.sp, Wood.ink, FontWeight.SemiBold), glow = Wood.glow) }
        Streamers(if (shown) p.kind.names.filterTo(LinkedHashSet()) { it in NAMES } else setOfNotNull(pick), Modifier.fillMaxWidth(), onTap = if (shown) null else ({ pick = it })) } }
private fun short(p: ReadSticks) = if (p.p * p.s == p.q * p.r) "${p.p} to ${p.q} and ${p.r} to ${p.s}" else "${p.p} to ${p.q} and ${p.s} to ${p.r}"

// ---- must-it ----

private object Shade { val ground = Color(0xFF3A2015); val ink = Color(0xFFFFF0D8); val glow = Color(0xFFFFC05C); val screen = Color(0xFFFFE3A3); val lit = Color(0xFFFFF7DC); val frame = Color(0xFF6B3D22); val shadow = Color(0xFF3B1D2B); val main = Color(0xFFD2572B); val cloth = Color(0xFF9A3154); val fold = Color(0xFF6B1B38); val sheen = Color(0xFFC9607F) }
/** A cloth over something on a string, as wide as it is high whatever hangs below it, so that it gives nothing away. [up] from 0 to 1 pulls it off. */
private fun DrawScope.cloth(up: Float, set: org.navgurukul.geometry.kit.geo.GeoSetter) { val h = size.height; val w = minOf(size.width * 0.74f, h * 1.15f); val c = size.width / 2; val top = h * 0.12f - up * h * 1.15f; val hem = top + h * 0.72f; drawLine(Shade.shadow, Offset(c, -4f), Offset(c, top + 6.dp.toPx()), 2.dp.toPx())
    fun edge(k: Float) = Offset(c + w / 2 * k, hem - kotlin.math.abs(k) * h * 0.05f)
    val p = Path().apply { moveTo(c, top); quadraticTo(c - w * 0.40f, top + h * 0.06f, edge(-1f).x, edge(-1f).y); for (i in 0 until 6) { val a = edge(-1f + i / 3f); val b = edge(-1f + (i + 1) / 3f); quadraticTo((a.x + b.x) / 2, maxOf(a.y, b.y) + h * 0.085f, b.x, b.y) }; quadraticTo(c + w * 0.40f, top + h * 0.06f, c, top); close() }
    translate(0f, 7.dp.toPx()) { drawPath(p, Shade.shadow.copy(alpha = 0.22f)) }; drawPath(p, Shade.cloth)
    for (i in 1 until 6) { val e = edge(-1f + i / 3f); val f = Path().apply { moveTo(c + (e.x - c) * 0.12f, top + h * 0.05f); quadraticTo(c + (e.x - c) * 0.72f, top + h * 0.22f, e.x, e.y) }; drawPath(f, Shade.fold, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)); translate(3.dp.toPx(), 0f) { drawPath(f, Shade.sheen, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)) } }
    drawPath(p, Shade.fold, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round)); drawCircle(Shade.fold, 6.dp.toPx(), Offset(c, top)); geo(set, "?", Offset(c, top + h * 0.40f), sans(54.sp, Shade.lit, FontWeight.Bold)) }
/** A shape hangs under a cloth. Only a list of what it keeps is told. Then the cloth comes off, and two that fit the whole list are there. */
@Composable private fun AskMust(stage: Stage, p: MustIt, button: String, after: () -> Unit) { val set = rememberGeo(); val sound = LocalSounds.current; val still = LocalStill.current; var given by remember(p) { mutableStateOf("") }; val clear by animateFloatAsState(if (given.isEmpty()) 0f else 1f, if (still) snap() else tween(800), label = "clear"); val pair = remember(p) { val (y, n) = p.sorts.partition { p.kind in it.names }; val one = y.shuffled(stage.rng).flatMap { it.shapes.take(1) }; val two = n.sortedByDescending { it.bits.countOneBits() }.flatMap { it.shapes.take(1) }; if (one.isNotEmpty() && two.isNotEmpty()) listOf(one[0], two[0]) else (one + two + p.sorts.flatMap { it.shapes }.drop(1)).take(2) }
    val task = if (given.isEmpty()) "Something hangs under this cloth. Must it be ${p.kind.quoted}?" else when (p.answer) { "must" -> "It 'must': everything that fits this list is ${p.kind.quoted}."; "might" -> "It 'might': both of these fit the list, but only the left one is ${p.kind.quoted}."; else -> "It 'cannot' be ${p.kind.quoted}: nothing that fits this list is one." }
    val under = if (p.kind == Kind.KITE) KITE else ""
    Bay(task, under, ground = Shade.ground, ink = Shade.ink, glow = Shade.glow, pad = { if (given.isNotEmpty()) MainButton(button, after, color = Shade.main) else { fun say(x: String) { given = x; if (x == p.answer) sound.good() else sound.thud(); stage.answered(p, x, guess = 0.33, stage = 3) }; Side { Pick("It must") { say("must") }; Pick("It might") { say("might") }; Pick("It can't") { say("can't") } } } }) {
        Canvas(Modifier.tall(180, 1.5f).fillMaxWidth().semantics { contentDescription = if (given.isEmpty()) "A cloth over something that hangs on a string" else "Two shapes that fit the whole list" }) { val f = 9.dp.toPx(); drawRoundRect(Shade.frame, cornerRadius = CornerRadius(14.dp.toPx())); drawRoundRect(Brush.radialGradient(listOf(Shade.lit, Shade.screen), center, size.width * 0.55f), Offset(f, f), Size(size.width - 2 * f, size.height - 2 * f), CornerRadius(8.dp.toPx()))
            clipRect(f, f, size.width - f, size.height - f) { if (clear > 0f) { val r = minOf(size.width * 0.21f, size.height * 0.37f); pair.forEachIndexed { i, q -> val c = Offset(size.width * (if (pair.size == 1) 0.5f else 0.27f + 0.46f * i), size.height / 2); sample(c, r * (0.7f + 0.3f * clear), q, small = false) } }; if (clear < 1f) cloth(clear, set) } }
        androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) { for (v in p.yes) Say("✓  ${v.say}", style = sans(19.sp, Shade.ink, FontWeight.SemiBold), glow = Shade.glow); p.no?.let { Say("✗  ${it.nay}", style = sans(19.sp, Shade.ink, FontWeight.SemiBold), glow = Shade.glow) } } } }

// ---- one-more-word ----

@Composable private fun AskWord(stage: Stage, p: OneMore, button: String, after: () -> Unit) { val sound = LocalSounds.current; var on by remember(p) { mutableStateOf(emptySet<Int>()) }; var shown by remember(p) { mutableStateOf(false) }; val right = p.offered.indices.filter { p.offered[it] in p.right }.toSet(); val wrong = (on - right).firstOrNull(); val missed = (right - on).firstOrNull()
    val hole = remember(p, shown) { wrong?.let { w -> SORTS.filter { p.from in it.names && it keeps p.offered[w] && p.to !in it.names }.maxByOrNull { it.bits.countOneBits() } } }; val fine = remember(p) { SORTS.filter { p.to in it.names }.minBy { it.names.size }.shapes[0] }; val plain = remember(p) { SORTS.filter { p.from in it.names && p.to !in it.names }.minBy { it.bits.countOneBits() }.shapes[0] }
    val task = if (!shown) "Which words, each 'alone', make this '${p.from.say}' ${p.to.quoted}?" else if (hole != null) "This one has '${p.offered[wrong!!].short}', but is no '${p.to.say}'." else if (wrong != null) "'${p.offered[wrong].short}' does not do it." else if (missed != null) "This word alone does it too: '${p.offered[missed].low}'." else if (right.size == 1) "That alone is enough." else "Any one of these is enough."
    val under = if (shown) (if (hole != null) "So that is not enough." else "") else if (p.to == Kind.KITE || p.from == Kind.KITE) KITE else if (p.from == Kind.TRAPEZIUM) TRAP else "Tap all that do it."
    Bay(task, under, ground = Color(0xFFF6E7B8), ink = Color(0xFF2D2410), glow = Color(0xFF8A2F0E), pad = { if (shown) MainButton(button, after, color = Color(0xFF9A3B12)) else { Pairs(p.offered.map { it.short }, on, ink = Color(0xFF2D2410)) { on = if (it in on) on - it else on + it }; MainButton(if (on.size < 2) "This word" else "These words", { shown = true; val given = p.offered.filterIndexed { i, _ -> i in on }.joinToString("; ") { it.say }; if (given == p.answer) sound.good() else sound.thud(); stage.answered(p, given, guess = 0.05, stage = 3) }, color = Color(0xFF9A3B12), enabled = on.isNotEmpty()) } }) {
        Canvas(Modifier.tall(160, 1.8f).fillMaxWidth().semantics { contentDescription = if (!shown) "A ${p.from.say}" else if (hole != null) "One that keeps the word and is no ${p.to.say}" else "A ${p.to.say}" }) { paper(Color(0xFFFFFCF0)); sample(center, minOf(size.width, size.height) * 0.42f, if (!shown) plain else hole?.shapes?.get(0) ?: fine, Color(0xFFBFE3A8), Color(0xFF8CC974), small = false) }
        if (shown) androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)) { for (i in right) Say("✓  ${p.offered[i].say}", style = sans(18.sp, Color(0xFF2D2410), FontWeight.SemiBold)) } } }

// ---- both-names ----

/** Two clear sheets, each with one name's promise. Slide one over the other and read both at once. */
@Composable private fun AskBoth(stage: Stage, p: BothNames, button: String, after: () -> Unit) { val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); var x by remember(p) { mutableFloatStateOf(1f) }; var held by remember { mutableStateOf(false) }; var over by remember(p) { mutableStateOf(false) }; var pick by remember(p) { mutableStateOf<String?>(null) }; var shown by remember(p) { mutableStateOf(false) }; val at by animateFloatAsState(if (over) 0f else x, if (held || still) snap() else spring(0.7f, 260f), label = "sheet"); val example = remember(p) { SORTS.filter { p.a in it.names && p.b in it.names }.minBy { it.names.size }.shapes[0] }
    val dark = Color(0xFF123A32); val offer = remember(p) { (listOf(p.kind, p.a, p.b, Kind.SQUARE, Kind.RHOMBUS, Kind.PARALLELOGRAM).distinct()).take(5).sortedBy { NAMES.indexOf(it) } }
    val task = if (shown) "Keep both promises, and it 'must' be ${p.kind.quoted}." else if (!over) "One shape is ${p.a.quoted} 'and' ${p.b.quoted}." else "Now it must keep both. Which name says 'most' about it?"
    Bay(task, if (over || shown) "" else "Lay one sheet on the other.", ground = Color(0xFFBFE6DA), ink = dark, glow = Color(0xFFA01E4A), pad = { if (shown) MainButton(button, after, color = Color(0xFFA01E4A)) else if (!over) Side { Key("Lay them together", "lay one sheet on the other", ink = dark) { over = true; buzz() } } else { Pick("Nothing can be both", on = pick == "nothing", ink = dark) { pick = "nothing" }; MainButton("This name", { shown = true; if (pick == p.answer) sound.good() else sound.thud(); stage.answered(p, pick!!, guess = 1 / 6.0, stage = 3) }, color = Color(0xFFA01E4A), enabled = pick != null) } }) {
        BoxWithConstraints(Modifier.tall(190, 1.5f)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val sw = w * 0.90f; val sh = h * 0.48f; val shift = h * 0.51f * at
            Canvas(Modifier.fillMaxSize().testTag("sheets").semantics { contentDescription = "${p.a.say}: ${p.a.vow}. ${p.b.say}: ${p.b.vow}." }.finger(onDown = { o -> if (!over && o.y > h * 0.45f) { held = true; true } else false }, onMove = { _, by -> val was = x; x = (x + by.y / (h * 0.51f)).coerceIn(0f, 1f); if (x < 0.4f && was >= 0.4f) buzz() }, onUp = { _, _ -> held = false; if (x < 0.4f) over = true.also { sound.pop() } else x = 1f })) {
                val top = if (over || shown) h * 0.26f * (1 - at) else 0f
                fun sheet(o: Offset, k: Kind) { drawRoundRect(Color.Black.copy(alpha = 0.10f), o + Offset(0f, 5.dp.toPx()), Size(sw, sh), CornerRadius(14.dp.toPx())); drawRoundRect(Color.White.copy(alpha = 0.55f), o, Size(sw, sh), CornerRadius(14.dp.toPx())); drawRoundRect(k.dye.copy(alpha = 0.16f), o, Size(sw, sh), CornerRadius(14.dp.toPx())); drawRoundRect(k.dye, o, Size(sw, sh), CornerRadius(14.dp.toPx()), style = Stroke(2.5.dp.toPx())) }
                fun words(o: Offset, k: Kind, y: Float) { geo(set, k.say, o + Offset(sw / 2, sh * y), sans(20.sp, k.dye.let { Color(it.red * 0.75f, it.green * 0.75f, it.blue * 0.75f) }, FontWeight.Bold)); geo(set, k.vow, o + Offset(sw / 2, sh * y + 23.dp.toPx() * fontScale), sans(15.5.sp, dark, FontWeight.SemiBold)) }
                if (!shown) { val oa = Offset((w - sw) / 2 * (1 - at), top); val ob = Offset((w - sw) * (0.5f + 0.5f * at), top + shift); sheet(oa, p.a); sheet(ob, p.b); words(oa, p.a, 0.36f - 0.16f * (1 - at)); words(ob, p.b, 0.36f + 0.30f * (1 - at)) } else { paper(Color.White); sample(center, minOf(w, h) * 0.42f, example, Color(0xFFFFD9E3), Color(0xFFF7B4C6), small = false) } } }
        if (over && !shown) Streamers(setOfNotNull(NAMES.firstOrNull { it.say == pick }), Modifier.fillMaxWidth(), offer, onTap = { pick = it.say }) else if (shown) Streamers(BothNames.shared(p.a, p.b), Modifier.fillMaxWidth()) } }

// ---- make-one ----

@Composable private fun AskMake(stage: Stage, p: MakeOne, button: String, after: () -> Unit) { val sound = LocalSounds.current; var q by remember(p) { mutableStateOf(ODD.random(stage.rng)) }; var moved by remember(p) { mutableStateOf(false) }; var given by remember(p) { mutableStateOf("") }; val fits = given == "fits"; val names = Pegs.names(q)
    fun lack(k: Kind) = "It is no '${k.say}': that promises ${k.vow}."
    val why = when { given.isEmpty() -> ""; p.answer == "none" -> "Every '${p.kind.say}' is ${p.not!!.quoted} too: ${p.not.vow}."; given == "none" -> "There ${if (p.ways.size == 1) "is one" else "are ${p.ways.size}"} on this board. Here is one."; fits -> "It keeps all that was asked. The board holds ${p.ways.size} of them."; p.kind !in names -> lack(p.kind); p.also != null && p.also !in names -> lack(p.also); p.not != null && p.not in names -> "This one is ${p.not.quoted} too."; else -> "One of its sides is still level." }
    fun answer(x: String) { given = x; if (x == p.answer) sound.good() else sound.thud(); if (x == "none" && p.ways.isNotEmpty()) q = p.ways.random(stage.rng); stage.answered(p, x, guess = if (x == "none") 0.5 else 0.0, look = if (x == "none") null else Look.of(q.map { it.p }), stage = 2) }
    Bay(if (given.isEmpty()) "Can you make a ${p.say}?" else why, if (given.isNotEmpty()) (if (p.answer == "none") "So there is none." else "") else if (p.kind == Kind.TRAPEZIUM) TRAP else if (p.kind == Kind.KITE || p.also == Kind.KITE) KITE else "Pull the corners of the band.", ground = Brass.ground, ink = Brass.ink, glow = Brass.glow, pad = { if (given.isNotEmpty()) MainButton(button, after, color = Brass.main) else { Side { Pick("There is none") { answer("none") } }; MainButton("This one", { answer(p.said(q)) }, color = Brass.main, enabled = moved) } }) {
        PegBoard(q, Modifier.sheet(), live = given.isEmpty(), marks = given.isNotEmpty()) { q = it; moved = true } } }
