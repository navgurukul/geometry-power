package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** What a turn at the bench came to. */
internal class Tried(val ruling: Ruling, val bug: String?, val steps: List<Step>)

/**
 * A job done with free hands: any true way passes. The other windows judge it, and folding shows why. A miss can be changed and opened again, as often as liked.
 * [onTry] hears every attempt, [onNext] the end; its number says how many attempts there were, and whether the learner had to be shown.
 */
@Composable internal fun Workshop(stage: Stage, goal: Goal, window: Window, say: String, under: String = "", hints: List<String>, key: Int, next: String = "Go on", good: String = reached(goal), start: List<Step> = emptyList(), kinds: List<Tool> = if (goal == Goal.SIDES || goal == Goal.BEYOND) listOf(Tool.COMPASS) else listOf(Tool.COMPASS, Tool.LATH), most: Int = 12,
                                  desk: Desk = remember(key) { Desk(window, lettersFor(goal), start, most) }, onTry: (Tried) -> Unit = {}, onNext: (tries: Int, shown: Boolean) -> Unit) {
    var tried by remember(key) { mutableStateOf<Tried?>(null) }; var shown by remember(key) { mutableStateOf<List<Shown>>(emptyList()) }; var tries by remember(key) { mutableIntStateOf(0) }; var way by remember(key) { mutableStateOf(false) }; var bend by remember(key) { mutableIntStateOf(0) }; var hint by remember(key) { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    val run by rememberRun(if (shown.isEmpty()) null else tries * 2 + (if (way) 1 else 0), stage.still, 2600); val fold by rememberRun(if (bend == 0) null else bend, stage.still, 1500); val t = tried; val ok = t != null && t.ruling.always
    fun open(steps: List<Step>) { val v = judge(goal, desk.window, steps); val now = Tried(v, if (v.always) null else fault(goal, desk.window, steps, v.what), steps); tried = now; shown = outcomes(goal, desk.window, steps, v.what, key, v.always); if (v.always) sounds.good() else sounds.thud(); if (!way) { tries++; onTry(now) } }
    val line = t?.ruling?.what?.takeIf { it.startsWith("s") }?.drop(1)?.toIntOrNull()?.let { desk.made.rule(it) }; val from = if (goal == Goal.HALF) desk.window.marks["A"] else if (goal == Goal.CORNER) desk.window.marks["X"] else null
    val short = shown.any { it.short }
    val head = if (t == null) say else if (ok) (if (fairly(goal, desk.made, t.ruling.what)) good else plain(goal)) else missed(goal, t.bug); val foot = if (t == null) desk.note.ifEmpty { if (hint > 0) hints[hint - 1] else if (under.isNotEmpty() && desk.steps == start && desk.held == null && desk.first == null) under else desk.help } else if (bend > 0 && from != null) (if (ok) "Folded: ${if (goal == Goal.HALF) "A lands on B" else "one arm lies on the other"}." else "Folded: ${if (goal == Goal.HALF) "A misses B" else "one arm misses the other"}.") else if (short && ok) "'Too short here' only means: open wider." else ""
    Place(head, foot, high = 176, pad = { if (t == null) { Tools(desk, kinds); Reach { if (hint < hints.size) Pick(if (hint == 0) "A hint" else "One more", tight = true) { hint++ }; Go("Open the shutters", ready(goal, desk) && desk.steps != start) { open(desk.steps) } } }
        else Reach { if (line != null && from != null && bend == 0) Pick("Fold it", tight = true) { bend++ }; if (!ok && tries >= 2) Pick("Show me one way", tight = true) { bend = 0; way = true; val s = Make.steps(goal, desk.window, null, Random(key)) ?: Recipe.beyond(desk.window); desk.replace(s); open(s) }
            if (ok) Go(next) { onNext(tries, way) } else Go("Change it") { tried = null; shown = emptyList(); bend = 0 } } }) {
        Bench(shown, { run }, maxHeight) { DeskView(desk, tools = t == null, compass = t == null, says = Q.wanted(goal), fold = { fold }, crease = line?.let { it.a to it.b }, flap = from) } } }

// ------------------------------------------------------------------ two compasses, opened together or one alone

@Stable internal class Twins(val w: Window, wide: Double, linked: Boolean = true) { val a = w["A"]; val b = w["B"]; val d = a far b; val u = (b - a).unit; val up = if (u.left.y >= 0) u.left else -u.left
    var r1 by mutableDoubleStateOf(wide * d); private set
    var r2 by mutableDoubleStateOf(wide * d); private set
    var linked by mutableStateOf(linked)
    /** Where the crossings have been, as chalk. */ val trail = mutableStateListOf<P>()
    var widest by mutableDoubleStateOf(wide); private set
    var least by mutableDoubleStateOf(wide); private set
    var moved by mutableStateOf(false); private set
    val ps: List<P> get() = meet(Circle(a, r1), Circle(b, r2)).sortedByDescending { (it - a) dot up }
    val kiss get() = abs(r1 + r2 - d) < 1e-9
    /** Where the line through the crossings cuts AB, as a share of the gap. */ val cut get() = cutAt(r1, r2, d) / d
    fun open(first: Boolean, r: Double): Boolean { var v = r.coerceIn(0.30 * d, 1.22 * d); if (linked && close(v, d / 2, 0.022 * d)) v = d / 2; val other = if (first) r2 else r1; if (!linked && close(v, other, 0.02 * d)) v = other; val snap = if (linked) v == d / 2 && r1 != v else v == other && (if (first) r1 else r2) != v
        if (linked) { r1 = v; r2 = v } else if (first) r1 = v else r2 = v; moved = true; widest = max(widest, max(r1, r2) / d); least = min(least, min(r1, r2) / d); for (p in ps) if (trail.none { it.near(p, 3.2) } && trail.size < 260) trail += p; return snap }
    /** By a button: a little at a time, through every place on the way. */
    fun nudge(by: Double): Boolean { val from = if (linked) r1 else r2; for (i in 1..5) if (open(false, from + by * d * i / 5)) return true; return false }
    fun forget() { trail.clear(); moved = false; widest = r1 / d; least = r1 / d }
    val tips: Pair<P, P> get() = ps.firstOrNull()?.let { it to it } ?: (a + u * r1 to b - u * r2) }

/** Two compasses standing on A and B. Pull a pencil: linked, both open. [lath] lays the line through the crossings, [fold] folds along it. */
@Composable internal fun TwinView(t: Twins, step: Any?, tools: Boolean = true, lath: Boolean = false, chalk: Boolean = true, fold: () -> Float = { 0f }, tags: List<Tag> = emptyList(), says: String = "", over: DrawScope.(Plot) -> Unit = {}) = BoxWithConstraints(Modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }; val names = rememberNames(); val buzz = rememberBuzz(); val sounds = LocalSounds.current; val hold = remember(t) { booleanArrayOf(false, false) }
    fun down(o: Offset): Boolean { if (!tools) return false; val (p, q) = t.tips; val near = min((plot.at(p) - o).getDistance(), (plot.at(q) - o).getDistance()); val body = listOf(t.a to p, t.b to q).minOf { (s, e) -> val h = hinge(plot.at(s), plot.at(e), dp, outward(plot.at(s), plot.at(e))); (h - o).getDistance() }; if (min(near, body) > 44 * dp) return false; hold[0] = if (t.linked) ((plot.back(o) - t.a) dot t.u) < t.d / 2 else false; hold[1] = true; return true }
    Box(Modifier.fillMaxSize().testTag("twins").fingerFor(step, ::down, { o, _ -> val p = plot.back(o); if (t.open(hold[0], p far (if (hold[0]) t.a else t.b))) { buzz(); sounds.note(523.0) } })) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = says.ifEmpty { "Two compasses, on A and on B. " + (if (t.ps.size == 2) "Their arcs cross twice" else if (t.ps.size == 1) "Their arcs touch once, on AB" else "Their arcs do not meet") + (if (t.linked || t.ps.size < 2 || abs(t.cut - 0.5) <= 0.01) "" else ". The line cuts AB nearer ${if (t.cut < 0.5) "A" else "B"}") } }) { val f = fold(); plot.ink.clear(); val sheet = paperRect(); paper(sheet)
            side(plot, t.a, t.b, Hue.ink, 3.dp, dash = true); val ps = t.ps; val (p, q) = t.tips
            clipRect(sheet.left + 8 * dp, sheet.top + 8 * dp, sheet.right - 8 * dp, sheet.bottom - 8 * dp) {
                if (chalk) for (c in t.trail) drawCircle(Color(0xFFF2A65A), 4.6f * dp, plot.at(c))
                for ((c, r, dir, col) in listOf(Arm(t.a, t.r1, t.u.dir, Hue.one), Arm(t.b, t.r2, t.u.dir + 180, Hue.two))) { val h = (ps.firstOrNull()?.let { abs(short((it - c).dir - dir)) } ?: 0.0) + 20.0; swung(plot, Circle(c, r), dir - min(h, 178.0), 2 * min(h, 178.0), col) }
                if (lath && ps.size == 2) run(plot, ps[0], ps[1], sheet, Hue.lath, 3.dp) }
            over(plot)
            if (lath && ps.size == 2) { val m = t.a + t.u * (t.cut * t.d); if (f < 0.01f) corner(plot, t.b, m, m + t.up * 30.0, Hue.lath, fill = false); val c = mid(t.a, t.b); if (abs(t.cut - 0.5) > 0.004) { drawCircle(Hue.soft, 4 * dp, plot.at(c)); side(plot, c, m, Hue.miss, 4.dp) } }
            for (c in ps) found(plot, c); mark(plot, t.a); mark(plot, t.b)
            if (f > 0.001f && ps.size == 2) clipRect { folded(plot, sheet, ps[0], ps[1], t.a, f) { turn -> side(plot, turn(t.a), mid(t.a, t.b), Hue.ink, 3.dp, dash = true); for (c in ps) side(plot, turn(t.a), c, Hue.one, 2.4.dp); mark(plot, turn(t.a), Hue.one, ground = Hue.paperBack) } }
            if (f > 0.001f) for (c in ps) side(plot, t.b, c, Hue.two, 2.4.dp)
            names(plot, names, listOfNotNull(if (f > 0.001f) null else name("A", t.a, Hue.one), name("B", t.b, Hue.two)) + tags, paper = Hue.paper)
            if (f <= 0.001f) { compass(plot.at(t.a), plot.at(p), true, lean = outward(plot.at(t.a), plot.at(p)), pencil = Hue.one, grip = false); compass(plot.at(t.b), plot.at(q), true, lean = outward(plot.at(t.b), plot.at(q)), pencil = Hue.two, grip = tools); if (tools && t.linked && t.ps.isEmpty()) drawCircle(Hue.one.copy(alpha = 0.18f), 20 * dp, plot.at(p)) } }
        if (tools) QuietSpot("The pencils", plot.at(t.tips.second), 40.dp) { t.nudge(0.06) } } }
/** Two compasses side by side lean away from each other. */
private fun outward(pin: Offset, tip: Offset) = if (pin.x < tip.x) -0.52f else 0.32f
private data class Arm(val c: P, val r: Double, val dir: Double, val col: Color)
/** The same with buttons. */
@Composable internal fun Openers(t: Twins) { val buzz = rememberBuzz(); Pick("Closer", tight = true) { if (t.nudge(-0.09)) buzz() }; Pick("Wider", tight = true) { if (t.nudge(0.09)) buzz() } }

/** Three ways the crossing might go, drawn pale from where it is now: 0 a bend, 1 a slant, 2 straight. */
internal fun DrawScope.paths(plot: Plot, t: Twins, order: List<Int>, picked: Int?, alpha: Float = 1f): List<P> { val s = t.ps.first(); val m = mid(t.a, t.b); val h = (s - m).len; val far = 0.98 * t.d; val out = ArrayList<P>()
    for ((i, k) in order.withIndex()) { fun at(v: Double): P = when (k) { 0 -> m + t.up * (h + v * (far - h)) + t.u * (0.62 * t.d * v * v); 1 -> m + t.up * (h + v * (far - h) * 0.92) - t.u * (0.42 * t.d * v); else -> m + t.up * (h + v * (far - h)) }
        val col = (if (picked == i) Hue.brassDark else Hue.soft).copy(alpha = alpha * if (picked == i) 1f else 0.7f); var last = plot.at(at(0.0)); for (j in 1..22) { val p = plot.at(at(j / 22.0)); if (j % 2 == 0) drawLine(col, last, p, (if (picked == i) 4f else 2.6f) * density, StrokeCap.Round); last = p }; out += at(1.08) }
    return out }
internal fun pathEnds(t: Twins, order: List<Int>): List<P> { val s = t.ps.first(); val m = mid(t.a, t.b); val h = (s - m).len; val far = 0.98 * t.d; val v = 1.08; return order.map { k -> when (k) { 0 -> m + t.up * (h + v * (far - h)) + t.u * (0.62 * t.d * v * v); 1 -> m + t.up * (h + v * (far - h) * 0.92) - t.u * (0.42 * t.d * v); else -> m + t.up * (h + v * (far - h)) } } }
internal fun pathTags(t: Twins, order: List<Int>) = pathEnds(t, order).mapIndexed { i, p -> near("${i + 1}", p, 90.0, Hue.brassDark, 20f, "path$i") }
