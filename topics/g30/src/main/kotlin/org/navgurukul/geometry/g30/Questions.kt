package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.random.Random

/** Something on the paper that can be tapped. */
internal class Touchable(val says: String, val at: P, val go: () -> Unit)
/** A sheet of paper to look at and tap on. */
@Composable internal fun Leaf(says: String, taps: List<Touchable>, modifier: Modifier = Modifier, reach: Float = 34f, names: Names = rememberNames(), tags: () -> List<Tag> = { emptyList() }, draw: DrawScope.(Plot) -> Unit) = BoxWithConstraints(modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }; val buzz = rememberBuzz(); val sounds = LocalSounds.current
    Box(Modifier.fillMaxSize().testTag("leaf").finger({ taps.isNotEmpty() }, onUp = { o, tapped -> if (tapped) taps.minByOrNull { (plot.at(it.at) - o).getDistance() }?.takeIf { (plot.at(it.at) - o).getDistance() < reach * dp }?.let { buzz(); sounds.pop(); it.go() } })) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }) { plot.ink.clear(); paper(paperRect()); draw(plot); names(plot, names, tags(), paper = Hue.paper) }
        for (t in taps) QuietSpot(t.says, plot.at(t.at), 44.dp, onTap = t.go) } }

/** One question. It reports the first answer and shows what is true; [onDone] hears it when the learner goes on. [help]: whether hints are within reach. */
@Composable internal fun Question(stage: Stage, q: Q, next: String = "Go on", help: Boolean = true, lead: String = "", onDone: (given: String, right: Boolean) -> Unit) {
    var given by remember(q) { mutableStateOf<String?>(null) }; var right by remember(q) { mutableStateOf(false) }; var open by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    LaunchedEffect(q) { stage.asked() }
    fun answer(text: String, look: Look?, ok: Boolean = text == q.answer) { if (given != null) return; right = ok; given = text; if (ok) sounds.good() else sounds.thud(); stage.answered(q, text, ok, open, q.guess, look = look, stage = q.stage) }
    val told = given?.let { after(q, if (right) q.answer else it) }
    val say = told?.first ?: (if (lead.isNotEmpty() && open == 0) "$lead " else "") + q.ask(stage.depth); val under = told?.second ?: if (open > 0) q.hints[open - 1] else q.setting
    val hint: @Composable () -> Unit = { if (help && given == null && open < q.hints.size) Pick(if (open == 0) "A hint" else "One more", tight = true) { open++ } }
    val on: @Composable () -> Unit = { Go(next) { onDone(given!!, right) } }
    val a = Asked(stage, q, say, under, given, right, ::answer, hint, on)
    when (q.task) { is Task.Arc -> AskArc(a, q.task); is Task.Walk -> AskWalk(a, q.task); is Task.Meet -> AskBars(a, q.task.r1, q.task.r2, q.task.d, q.task.words, false); is Task.Cut -> AskBars(a, q.task.r1, q.task.r2, q.task.d, q.task.words, true)
        is Task.Holds -> AskHolds(a, q.task); is Task.Make -> AskMake(a, q.task); is Task.Miss -> AskMiss(a, q.task); is Task.Facts -> AskFacts(a, q.task) } }
private class Asked(val stage: Stage, val q: Q, val say: String, val under: String, val given: String?, val right: Boolean, val answer: (String, Look?, Boolean) -> Unit, val hint: @Composable () -> Unit, val on: @Composable () -> Unit) { val still get() = stage.still; val over get() = given != null }

// ------------------------------------------------------------------ which places are one opening away

@Composable private fun AskArc(a: Asked, t: Task.Arc) { var picked by remember(t) { mutableStateOf(emptySet<String>()) }; var none by remember(t) { mutableStateOf(false) }; val run by rememberRun(if (a.over) 1 else null, a.still, 2200); val on = remember(t) { a.q.answer.split(" ").toSet() }; val dots = remember(t) { t.dots + ("B" to t.b) }
    val c = t.dots.getValue("C"); val from = (c - t.a).dir
    Place(a.say, a.under, pad = { Reach { if (a.over) a.on() else { a.hint(); Pick("No other dot", on = none, tight = true) { none = !none; picked = emptySet() }; Go("Swing it", none || picked.isNotEmpty()) { a.answer(Make.letters(picked + "C"), null, Make.letters(picked + "C") == a.q.answer) } } } }) {
        val taps = if (a.over) emptyList() else dots.filter { it.key != "C" }.map { (n, p) -> Touchable("Dot $n${if (n in picked) ", chosen" else ""}", p) { none = false; picked = if (n in picked) picked - n else picked + n } }
        Leaf("Paper. The compass stands on A with its pencil on C. Other dots lie about: ${both(dots.keys - "C")}.", taps, tags = { listOf(name("A", t.a, Hue.ink)) + dots.map { (n, p) -> name(n, p, if (n in picked || n == "C") Hue.one else Hue.ink) } }) { plot -> val o = Circle(t.a, t.r)
            swung(plot, o, from - t.wide, 2 * t.wide, Hue.one); swung(plot, Circle(t.b, t.b far c), (c - t.b).dir - 16, 32.0, Hue.two)
            val turn = run * 360.0; if (run > 0) swung(plot, o, from, turn, Hue.one, width = 3.2.dp)
            for ((n, p) in dots) if (a.over && n in on && short((p - t.a).dir - from).let { if (it < 0) it + 360 else it } <= turn + 1) drawCircle(Hue.glow.copy(alpha = 0.7f), 17 * density, plot.at(p))
            // The legs stand under the dots, so that no dot is hidden.
            compass(plot.at(t.a), plot.at(t.a + P.polar(t.r, from + turn)), held = true, grip = false, pencil = Hue.one, plot = plot); mark(plot, t.a)
            for ((n, p) in dots) { mark(plot, p, if (n == "C" || n in picked) Hue.one else Hue.ink, big = n == "B")
                if (n in picked || n == "C") { drawCircle(Hue.one, 12 * density, plot.at(p), style = Stroke(2.2f * density)); plot.ink.dot(plot.at(p), 14 * density) }; if (a.over && run > 0.98f && n in picked && n !in on) { val end = t.a + (p - t.a).unit * t.r; side(plot, end, p, Hue.miss, 3.dp) } } } } }

// ------------------------------------------------------------------ openings walked along a line

@Composable private fun AskWalk(a: Asked, t: Task.Walk) { var flag by remember(t) { mutableStateOf<Int?>(null) }; val steps = t.n + t.m; val run by rememberRun(if (a.over) 1 else null, a.still, 420 * steps + 300); val truth = a.q.answer.toInt()
    Place(a.say, a.under, pad = { Reach { if (a.over) a.on() else { a.hint(); Pick("−", says = "One tick back", enabled = (flag ?: 0) > 0) { flag = flag!! - 1 }; Pick("+", says = "One tick on", enabled = (flag ?: 0) < t.ticks) { flag = (flag ?: 0) + 1 }; Go("Walk it", flag != null) { a.answer("$flag", null, flag == truth) } } } }) {
        val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val names = rememberNames(); val buzz = rememberBuzz(); val r = paperRect(size, dp); val left = r.left + 26 * dp; val gap = (r.width - 52 * dp) / t.ticks; val y = r.top + r.height * (if (t.m > 0) 0.50f else 0.62f); val low = r.top + r.height * 0.88f
        fun at(o: Offset) = ((o.x - left) / gap).let { Math.round(it) }.coerceIn(0, t.ticks)
        Box(Modifier.fillMaxSize().testTag("walk").finger({ !a.over }, { o, _ -> at(o).let { if (it != flag) { flag = it; buzz() } } }, { o, tapped -> if (tapped) { flag = at(o); buzz() } })) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A line with ticks from 0 to ${t.ticks}. The big opening spans ${t.p} ticks${if (t.m > 0) ", the small one ${t.q}" else ""}.${flag?.let { " Your ${t.thing} stands on tick $it." } ?: ""}" }) { val plot = Plot(r, org.navgurukul.geometry.kit.geo.Span(P(0, 0), P(r.width.toDouble(), r.height.toDouble()))); paper(r); val tags = ArrayList<Tag>()
                fun ruler(yy: Float, n: Int, numbers: Boolean) { drawLine(Hue.ink, Offset(left - 10 * dp, yy), Offset(left + n * gap + 10 * dp, yy), 2.6f * dp, StrokeCap.Round); for (i in 0..n) { val big = i % 5 == 0; drawLine(Hue.ink, Offset(left + i * gap, yy), Offset(left + i * gap, yy + (if (big) 13 else 8) * dp), 2 * dp); if (big && numbers) tags += near("$i", plot.back(Offset(left + i * gap, yy + 13 * dp)), 270.0, Hue.ink, 16f) } }
                ruler(y, t.ticks, true); val total = run * steps; val k = total.toInt().coerceAtMost(steps); fun stand(i: Int) = if (i <= t.n) i * t.p else t.n * t.p - (i - t.n) * t.q
                for (i in 1..k) { val s = left + stand(i - 1) * gap; val e = left + stand(i) * gap; val c = if (i <= t.n) Hue.one else Hue.two; val h = (if (i <= t.n) 26 else 15) * dp; drawArc(c, 180f, 180f, false, Offset(minOf(s, e), y - h), Size(kotlin.math.abs(e - s), 2 * h), style = Stroke(2.4f * dp, pathEffect = if (i <= t.n) null else PathEffect.dashPathEffect(floatArrayOf(6 * dp, 4 * dp)))) }
                val i = if (a.over) minOf(k, steps - 1) else 0; val f = if (a.over && k < steps) total - k else if (a.over) 1f else 0f; val wide = if (i < t.n) t.p else t.q
                if (t.m > 0) { ruler(low, t.p, false); if (i < t.n) compass(Offset(left, low), Offset(left + t.q * gap, low), true, grip = false, pencil = Hue.two) }
                // The dividers turn on the front foot, over the top.
                val s = left + stand(i) * gap; val dir = if (i < t.n) 1 else -1; val turn = (1 - f) * Math.PI; if (!a.over) compass(Offset(left, y), Offset(left + t.p * gap, y), true, grip = false, pencil = Hue.one) else compass(Offset(s, y), Offset(s + dir * (kotlin.math.cos(turn) * wide * gap).toFloat(), y - (kotlin.math.sin(turn) * wide * gap * 0.5).toFloat()), true, grip = false, pencil = if (i < t.n) Hue.one else Hue.two)
                flag?.let { val x = left + it * gap; val ok = !a.over || it == truth; stood(t.thing, Offset(x, y), if (!a.over) Hue.ink else if (ok) Hue.good else Hue.miss, if (x > r.right - 40 * dp) -1 else 1) }
                if (a.over && run >= 1f) drawCircle(Hue.good, 6 * dp, Offset(left + truth * gap, y)); names(plot, names, tags, paper = Hue.paper) }
            if (!a.over) for (i in 0..t.ticks) QuietSpot("Tick $i", Offset(left + i * gap, y), 24.dp) { flag = i } } } }

/** Something small standing on a tick, on a pole in the colour of what became of it. */
private fun DrawScope.stood(thing: String, at: Offset, pole: Color, side: Int) { val d = density; val top = at - Offset(0f, 44 * d); drawLine(pole, at, top, 2.8f * d, StrokeCap.Round); fun cut(color: Color, vararg xy: Float) = shape(color) { for (i in xy.indices step 2) { val q = top + Offset(xy[i] * d, xy[i + 1] * d); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
    when (thing) { "ship" -> { cut(Color(0xFF7A4A22), -17f, -6f, 17f, -6f, 11f, 4f, -11f, 4f); cut(Hue.two, -1f, -30f, -1f, -8f, -15f, -8f); cut(Hue.two, 2f, -26f, 2f, -8f, 13f, -8f) }
        "tree" -> { drawLine(Color(0xFF7A4A22), top, top - Offset(0f, 12 * d), 5 * d); for ((x, y, k) in listOf(Triple(-8f, -15f, 9f), Triple(8f, -15f, 9f), Triple(0f, -24f, 11f))) drawCircle(Color(0xFF3E8E4B), k * d, top + Offset(x * d, y * d)) }
        "nail" -> { cut(Hue.steel, -3f, -20f, 3f, -20f, 0f, 6f); drawLine(Color(0xFF5E6774), top + Offset(-9 * d, -21 * d), top + Offset(9 * d, -21 * d), 5 * d, StrokeCap.Round) }
        "peg" -> { cut(Color(0xFFA8743F), -7f, -22f, 7f, -22f, 4f, 6f, -4f, 6f); drawLine(Hue.one, top + Offset(-7 * d, -13 * d), top + Offset(7 * d, -13 * d), 3 * d) }
        else -> { drawLine(pole, top, top - Offset(0f, 18 * d), 2.8f * d, StrokeCap.Round); cut(if (pole == Hue.ink) Hue.one else pole, 0f, -18f, side * 24f, -9f, 0f, 0f) } } }

// ------------------------------------------------------------------ two openings and a gap

private const val GAP = 140.0
/** Two rods as long as the openings, to lay along AB. For [cut] the lath is slid to where it belongs. */
@Composable private fun AskBars(a: Asked, r1: Int, r2: Int, d: Int, words: Boolean, cut: Boolean) { val pose = remember(a.q) { posed(a.stage, Make.gap(GAP)) }; val w = pose.window; val u = (w["B"] - w["A"]).unit; val k = GAP / d; val shift = remember(a.q) { Random(a.q.key).let { r -> listOf(r.nextDouble(-34.0, -14.0), r.nextDouble(14.0, 34.0)).shuffled(r) } }
    var laid by remember(a.q) { mutableStateOf(emptySet<Int>()) }; var at by remember(a.q) { mutableStateOf<Double?>(null) }; val run by rememberRun(if (a.over) 1 else null, a.still, 1500); val x = cutAt(r1.toDouble(), r2.toDouble(), d.toDouble()) / d
    fun side(v: Double) = if (close(v, 0.5, 0.012)) Q.MID else if (v < 0.5) Q.NEAR_A else Q.NEAR_B
    Place(a.say, a.under, pad = { if (a.over) a.on() else if (!cut) { Reach { for ((n, s) in listOf("0" to "Never", "1" to "Once", "2" to "Twice")) Pick(s) { a.answer(n, pose.look, n == a.q.answer) }; a.hint() } } else Reach { a.hint(); Go("Swing both", at != null) { val g = side(at!!); a.answer(g, pose.look, g == a.q.answer) } } }) {
        val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }; val names = rememberNames(); val buzz = rememberBuzz(); val rods = listOf(r1 * k, r2 * k)
        fun rod(i: Int): Pair<P, P> { val l = rods[i]; if (i in laid) { val s = (if (i == 0) w["A"] else w["B"]) + u.left * (if (i == 0) 9.0 else -9.0); return s to s + u * (if (i == 0) l else -l) }; val c = MIDDLE + u.left * (if (i == 0) 104.0 else -104.0) + u * (shift[i] * 0.7); return c - u * (l / 2) to c + u * (l / 2) }
        fun slide(o: Offset) { val v = ((plot.back(o) - w["A"]) dot u) / GAP; val was = at; at = if (close(v, 0.5, 0.045)) 0.5 else v.coerceIn(0.0, 1.0); if (at == 0.5 && was != 0.5) buzz() }
        fun lay(i: Int) { laid = if (i in laid) laid - i else laid + i; buzz() }
        val mine = remember(a.q) { booleanArrayOf(false) }
        fun rodAt(o: Offset) = if (words) null else (0..1).minByOrNull { val (s, e) = rod(it); org.navgurukul.geometry.core.geo.gapToPiece(plot.back(o), s, e) }?.takeIf { val (s, e) = rod(it); plot.px(org.navgurukul.geometry.core.geo.gapToPiece(plot.back(o), s, e)) < 18 * dp }
        Box(Modifier.fillMaxSize().testTag("bars").finger({ o -> mine[0] = rodAt(o) == null; !a.over }, { o, _ -> if (cut && mine[0]) slide(o) }, { o, tapped -> if (tapped) { val i = rodAt(o); if (i != null) lay(i) else if (cut) slide(o) } })) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Marks A and B." + (if (words) " AB is $d cm long." else " The red opening is ${nice(r1 * 1.0 / d, 2)} of the gap AB, the blue one ${nice(r2 * 1.0 / d, 2)}.") + (at?.let { " The lath cuts AB ${side(it)}." } ?: "") }) { plot.ink.clear(); val sheet = paperRect(); paper(sheet)
                side(plot, w["A"], w["B"], Hue.ink, 3.dp, dash = true)
                clipRect(sheet.left + 8 * dp, sheet.top + 8 * dp, sheet.right - 8 * dp, sheet.bottom - 8 * dp) { if (run > 0) { val f = u.dir; swung(plot, Circle(w["A"], rods[0]), f, 360.0 * part(run, 0f, 0.6f), Hue.one); swung(plot, Circle(w["B"], rods[1]), f + 180, 360.0 * part(run, 0.2f, 0.8f), Hue.two)
                    val ps = meet(Circle(w["A"], rods[0]), Circle(w["B"], rods[1])); if (run > 0.8f) { if (ps.size == 2) run(plot, ps[0], ps[1], sheet, Hue.lath, 3.dp, by = part(run, 0.8f, 1f)); for (p in ps) { drawCircle(Hue.glow.copy(alpha = 0.8f), 13 * dp, plot.at(p)); found(plot, p) } } } }
                if (cut) at?.let { v -> val c = w["A"] + u * (v * GAP); val h = u.left * 88.0; if (!a.over) teak(plot.at(c - h * 0.58), plot.at(c + h * 0.58), 0.95f) else run(plot, c - h, c + h, sheet, if (a.right) Hue.lath.copy(alpha = 0.4f) else Hue.miss, 2.5.dp, dash = true); drawCircle(Hue.paper, 6 * dp, plot.at(c)); drawCircle(Hue.lath, 4 * dp, plot.at(c)) }
                    ?: run { val c = w["A"] + u * (-0.42 * GAP); val h = u.left * 56.0; if (!a.over) teak(plot.at(c - h), plot.at(c + h)) }
                if (!words && run < 0.5f) for (i in 0..1) { val (s, e) = rod(i); val c = if (i == 0) Hue.one else Hue.two; drawLine(Hue.paper, plot.at(s), plot.at(e), 15 * dp, StrokeCap.Round); drawLine(c, plot.at(s), plot.at(e), 11 * dp, StrokeCap.Round); if (i == 1) drawLine(Color.White.copy(alpha = 0.75f), plot.at(s), plot.at(e), 3 * dp, StrokeCap.Round); plot.ink.line(plot.at(s), plot.at(e), 7 * dp) }
                if (a.over && cut && run >= 1f) { val m = mid(w["A"], w["B"]); val c = w["A"] + u * (x * GAP); if (!close(x, 0.5, 1e-9)) { drawCircle(Hue.soft, 4 * dp, plot.at(m), style = Stroke(2 * dp)); side(plot, m, c, Hue.miss, 4.dp) }; corner(plot, w["B"].takeIf { x < 0.9 } ?: w["A"], c, c + u.left * 40.0, Hue.lath, fill = false) }
                mark(plot, w["A"]); mark(plot, w["B"]); names(plot, names, listOfNotNull(name("A", w["A"], Hue.one), name("B", w["B"], Hue.two), if (words) near("$d cm", w["A"] + u * (GAP * (if ((if (a.over) x else at ?: 1.0) > 0.45) 0.2 else 0.8)), (if (u.left.y >= 0) u.left else -u.left).dir, Hue.ink, 17f, "gap") else null) + (if (!words && run < 0.5f) (0..1).map { i -> val (s, e) = rod(i); near(if (i == 0) "round A" else "round B", mid(s, e), (if (i == 0) u.left else -u.left).dir, if (i == 0) Hue.one else Hue.two, 16f, "rod$i") } else emptyList()), paper = Hue.paper) }
            if (!a.over && !words) for (i in 0..1) { val (s, e) = rod(i); QuietSpot(if (i == 0) "Lay the red opening along AB" else "Lay the blue opening along AB", plot.at(mid(s, e))) { lay(i) } }
            if (!a.over && cut) for ((n, v) in listOf("Lath nearer A" to 0.3, "Lath halfway" to 0.5, "Lath nearer B" to 0.7)) QuietSpot(n, plot.at(w["A"] + u * (v * GAP)), 26.dp) { at = v } } } }

// ------------------------------------------------------------------ somebody's steps

@Composable internal fun Bench(shown: List<Shown>, open: () -> Float, room: androidx.compose.ui.unit.Dp, picked: Int = -1, onTap: ((Int) -> Unit)? = null, below: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) { Panes(shown, open, Modifier.panesHigh(room), picked = picked, onTap = onTap); Box(Modifier.weight(1f)) { below() } }
/** Three windows of a wall with these steps done in each. */
internal fun outcomes(goal: Goal, w: Window, steps: List<Step>, what: String?, key: Int, always: Boolean) = telling(goal, w, steps, what, Random(key), always).map { Shown(goal, Made(it, steps), what) }

@Composable private fun AskHolds(a: Asked, t: Task.Holds) { val pose = remember(t) { posed(a.stage, t.window) }; val steps = remember(t) { turned(t.steps, pose.by) }; var page by remember(t) { mutableIntStateOf(0) }; var seen by remember(t) { mutableIntStateOf(0) }
    val desks = remember(t) { t.pages.map { n -> Desk(pose.window, lettersFor(t.goal), steps.take(n), only = used(steps)) } }; val what = remember(t) { judge(t.goal, pose.window, steps).what }; val shown = remember(t) { outcomes(t.goal, pose.window, steps, what, a.q.key, a.q.answer == Q.YES) }; val last = desks.last(); LaunchedEffect(a.over) { if (a.over && t.goal == Goal.SIDES) last.star = what }
    val run by rememberRun(if (a.over) 1 else null, a.still, 2600)
    fun go(to: Int) { page = to.coerceIn(0, t.pages.size - 1); seen = maxOf(seen, page) }
    Place(a.say, if (a.over) a.under else a.under.ifEmpty { (if (t.pages.size > 1) "${page + 1} of ${t.pages.size}: " else "") + toldPage(t, page) { last.called[it] ?: it } }, high = 124, pad = { if (a.over) a.on() else { Reach { if (t.pages.size > 1) { Pick("Back", enabled = page > 0, tight = true) { go(page - 1) }; Pick("Next step", enabled = page < t.pages.size - 1, tight = true) { go(page + 1) } }; a.hint() }
        Reach { val all = seen == t.pages.size - 1; Pick("In every window", enabled = all) { a.answer(Q.YES, pose.look, a.q.answer == Q.YES) }; Pick("Not in every one", enabled = all) { a.answer(Q.NO, pose.look, a.q.answer == Q.NO) } } } }) {
        Bench(if (a.over) shown else emptyList(), { run }, maxHeight) { DeskView(desks[if (a.over) t.pages.size - 1 else page], tools = false, compass = false, says = "Somebody's steps on paper, picture ${page + 1} of ${t.pages.size}") } } }

// ------------------------------------------------------------------ do it yourself

@Composable private fun AskMake(a: Asked, t: Task.Make) { val pose = remember(t) { posed(a.stage, t.window) }; val desk = remember(t) { if (t.goal == Goal.SIDES) Desk(pose.window, lettersFor(t.goal) - "C", dots = listOf("C")) else Desk(pose.window, lettersFor(t.goal)) }; var shown by remember(t) { mutableStateOf<List<Shown>>(emptyList()) }; var way by remember(t) { mutableStateOf(false) }
    val run by rememberRun(if (shown.isEmpty()) null else if (way) 2 else 1, a.still, 2600)
    fun star(what: String?) { if (t.goal == Goal.SIDES) desk.star = what }
    fun judged() { val v = judge(t.goal, desk.window, desk.steps); if (v.always) star(v.what); shown = outcomes(t.goal, desk.window, desk.steps, v.what, a.q.key, v.always); val bug = if (v.always) null else fault(t.goal, desk.window, desk.steps, v.what); a.answer(if (v.always) a.q.answer else Q.say(bug), pose.look, v.always) }
    fun show() { val w = desk.window; val s = Make.steps(t.goal, w, null, Random(a.q.key))!!; desk.replace(s); desk.pick(Tool.LATH); way = true; val what = judge(t.goal, w, s).what; star(what); shown = outcomes(t.goal, w, s, what, a.q.key, true) }
    Place(if (way) reached(t.goal) else a.say, if (a.over && !way && shown.any { it.short }) "'Too short here' is fair: your opening cannot reach." else if (a.over || a.under != a.q.setting) a.under else desk.note.ifEmpty { if (desk.steps.isEmpty() && desk.held == null && desk.first == null) a.under else desk.help }, high = 176, pad = { if (a.over) { if (a.right || way) a.on() else Go("Show me one way") { show() } } else { Tools(desk, if (t.goal == Goal.SIDES) listOf(Tool.COMPASS, Tool.LATH, Tool.DOT) else Tool.entries); Reach { a.hint(); Go("Open the shutters", ready(t.goal, desk)) { judged() } } } }) {
        Bench(shown, { run }, maxHeight) { DeskView(desk, tools = !a.over, compass = !a.over, says = Q.wanted(t.goal)) } } }
/** Whether there is anything to try in the windows yet. */
internal fun ready(goal: Goal, desk: Desk) = desk.canUndo && (if (goal == Goal.SIDES || goal == Goal.BEYOND) desk.marks.any { it !in desk.window.marks } else desk.steps.any { it is Lath } && desk.made.off(goal).keys.any { it.startsWith("s") })

@Composable private fun AskMiss(a: Asked, t: Task.Miss) { val pose = remember(t) { posed(a.stage, t.window) }; val desk = remember(t) { Desk(pose.window, t.letters, t.steps.take(t.hidden), most = t.hidden + 1, strict = true, only = used(t.steps)) }; val whole = remember(t) { Made(pose.window, t.steps) }; var shown by remember(t) { mutableStateOf<List<Shown>>(emptyList()) }; val run by rememberRun(if (shown.isEmpty()) null else 1, a.still, 2600)
    val what = remember(t) { judge(t.goal, pose.window, t.steps).what }; val mine = if (desk.steps.size > t.hidden) desk.steps[t.hidden] else null
    fun judged() { val s = t.steps.mapIndexed { i, x -> if (i == t.hidden) mine!! else x }; val ok = judge(t.goal, pose.window, s).always; val say = Boards.say(mine!!) { desk.called[it] ?: it }; if (ok && t.goal == Goal.SIDES) desk.star = what; shown = outcomes(t.goal, pose.window, s, what, a.q.key, ok); a.answer(if (ok) a.q.answer else say, pose.look, ok) }
    val none = shown.isNotEmpty() && !a.right && shown.all { s -> s.short || (if (what!!.startsWith("s")) s.made.rule(what.drop(1).toInt()) == null else s.made.at[what] == null) }
    Place(if (none) "With that swing, the arcs do not 'cross' there." else a.say, a.under.ifEmpty { if (a.over) "" else desk.note.ifEmpty { desk.help } }, high = 124, pad = { if (a.over) a.on() else { Tools(desk, listOf(Tool.COMPASS), hand = false); Reach { a.hint(); Go("Open the shutters", mine != null) { judged() } } } }) {
        Bench(shown, { run }, maxHeight) { DeskView(desk, tools = !a.over, compass = !a.over, says = "A drawing with one swing missing", plan = whole, over = { plot -> // What came after the missing swing, pale.
            for (i in t.hidden + 1 until t.steps.size) { whole.ring(i)?.let { k -> for ((from, by) in bits(whole, i)) swung(plot, k.o, from, by, shade(whole, i).copy(alpha = 0.38f)) }; whole.rule(i)?.let { k -> run(plot, k.a, k.b, plot.rect, Hue.lath.copy(alpha = 0.45f), 3.dp, dash = true) } }
            if (t.goal == Goal.SIDES) found(plot, whole.at.getValue(what!!), Hue.lath.copy(alpha = 0.55f))
            if (a.over && !a.right) whole.ring(t.hidden)?.let { k -> for ((from, by) in bits(whole, t.hidden)) swung(plot, k.o, from, by, Hue.good, width = 4.dp) } }) } } }

// ------------------------------------------------------------------ what the arcs promise

@Composable private fun AskFacts(a: Asked, t: Task.Facts) { val pose = remember(t) { posed(a.stage, Window(t.ps, emptyList())) }; val ps = pose.window.marks; var picked by remember(t) { mutableStateOf(emptySet<String>()) }; val run by rememberRun(if (a.over) 1 else null, a.still, 900); val must = remember(t) { a.q.answer.split(" ").toSet() }; val sides = t.like.length == 2
    fun spot(x: String): P = if (sides) mid(ps.getValue(x.take(1)), ps.getValue(x.drop(1))) else { val (f, v, s) = x.map { ps.getValue("$it") }; v + ((f - v).unit + (s - v).unit).unit * 42.0 }
    val two = t.arcs.map { it.opening }.toSet().size > 1
    Place(a.say, a.under, pad = { Reach { if (a.over) a.on() else { a.hint(); Go(if (sides) "These sides" else "These corners", picked.isNotEmpty()) { val g = Make.letters(picked); a.answer(g, pose.look, g == a.q.answer) } } } }) {
        Leaf("Four marks joined by sides, with the arcs that made them. ${if (two) "Two openings were used." else "One opening was used."} " + t.arcs.joinToString(" ") { "Opening ${it.opening + 1}: from ${it.pin} to ${both(it.marks)}." }, if (a.over) emptyList() else t.among.map { x -> Touchable((if (sides) "Side $x" else "Corner $x") + if (x in picked) ", chosen" else "", spot(x)) { picked = if (x in picked) picked - x else picked + x } }, reach = 30f, tags = { ps.map { (n, p) -> name(n, p, Hue.ink) } }) { plot ->
            fun paint(x: String, color: Color, wide: Float) { if (sides) glow(plot, ps.getValue(x.take(1)), ps.getValue(x.drop(1)), color, (15 * wide).dp) else { val (f, v, s) = x.map { ps.getValue("$it") }; corner(plot, f, v, s, color, fill = true, square = false, size = 40.dp) } }
            paint(t.like, Hue.glow, 1f); for (x in picked) paint(x, if (a.over && x !in must) Hue.miss else if (sides) Color(0xFF7FC8E8) else Hue.two, 1f); if (a.over) for (x in must) paint(x, Hue.good.copy(alpha = run), 0.8f)
            for (s in t.sides) side(plot, ps.getValue(s.take(1)), ps.getValue(s.drop(1)), Hue.ink, 3.dp)
            for (arc in t.arcs) { val pin = ps.getValue(arc.pin); for (m in arc.marks) { val q = ps.getValue(m); val o = Circle(pin, pin far q); val half = 15.0; val col = if (arc.opening == 0) Hue.one else Hue.two; swung(plot, o, (q - pin).dir - half, 2 * half, col, width = 3.dp); if (arc.opening == 1) swung(plot, Circle(pin, o.r + 4.5), (q - pin).dir - half, 2 * half, col, width = 1.6.dp) } }
            for (p in ps.values) { dot(plot, p, Hue.ink, 4.dp, ground = Hue.paper) } } } }
