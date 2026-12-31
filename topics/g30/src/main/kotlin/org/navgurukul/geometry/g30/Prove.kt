package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Two posts [d] m apart, a pond that reaches [out] m to each side, and ropes to choose from. Exactly one crosses on dry land. */
internal class Pond(val d: Int, val out: Int, val ropes: List<Int>) { /** How far from the middle two ropes of [r] cross; null when they never do. */ fun cross(r: Int): Double? = if (2 * r < d) null else sqrt(r * r - d * d / 4.0)
    val right = ropes.single { (cross(it) ?: 0.0) > out }
    fun why(r: Int?): String { val x = r?.let(::cross); return when { r == null -> "$right m does it: the ropes cross ${metres(cross(right)!!)} m out, on 'land'."; x == null -> "$r and $r are 'shorter' than $d. Those ropes never meet."; x == 0.0 -> "$r and $r only 'just' reach: they touch in the middle of the pond."; x <= out -> "Those cross ${metres(x)} m out. The pond reaches $out m, so you 'get wet'."; else -> "They cross ${metres(x)} m out, on 'land', once on each side. A line joins the two." } }
    private fun metres(v: Double) = nice(v) }
internal val PONDS = listOf(Pond(24, 10, listOf(10, 12, 13, 20)), Pond(30, 12, listOf(12, 15, 17, 25)), Pond(16, 7, listOf(7, 8, 10, 17)), Pond(18, 8, listOf(8, 9, 11, 15)))
internal class PondProblem(val pond: Pond) : Problem2(Make.MEET, 0.6, "${pond.right} m", mapOf(Bug.MEET to "${pond.ropes.first { pond.cross(it) == null }} m", Bug.GAP to NONE)) { companion object { const val NONE = "none of them" } }
internal open class Problem2(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>) : org.navgurukul.geometry.kit.Problem

@Composable internal fun Proof(stage: Stage) { val pick = remember { if (stage.depth >= 3) stage.rng.nextInt(3) else 3 + stage.rng.nextInt(3) }
    when (pick) { 0, 1 -> LathLost(stage); 2, 3 -> { val q = remember { Make.cut(stage.rng, equal = stage.rng.nextBoolean(), words = true) }; Question(stage, q, "Finish", help = false) { _, _ -> stage.done() } }; else -> PondView(stage) } }

@Composable private fun PondView(stage: Stage) { val pond = remember { PONDS.random(stage.rng) }; val p = remember { PondProblem(pond) }; val pose = remember { posed(stage, Make.gap(150.0)) }; var rope by remember { mutableStateOf<Int?>(null) }; var none by remember { mutableStateOf(false) }; var over by remember { mutableStateOf(false) }; val run by rememberRun(if (over) 1 else null, stage.still, 2400); val sounds = LocalSounds.current; val names = rememberNames(); val shore = remember { Random(stage.rng.nextInt()).let { r -> List(18) { 0.90 + r.nextDouble(0.10) } } }
    LaunchedEffect(Unit) { stage.asked() }
    fun peg() { over = true; val g = if (none) PondProblem.NONE else "$rope m"; val ok = g == p.answer; stage.answered(p, g, ok, 0, 0.2, look = pose.look, stage = 2); if (ok) sounds.good() else sounds.thud() }
    val show = if (rope == null) pond.right else rope!!
    Place(if (over) pond.why(rope) else "Which rope finds the line 'halfway', on dry land?", if (over) (if (rope == pond.right || none) "" else "${pond.right} m would cross ${nice(pond.cross(pond.right)!!)} m out, on land.") else "It swings from A, then from B.", high = 124, pad = {
        if (over) Go("Finish") { stage.done() } else { Reach { for (r in pond.ropes) Pick("$r m", on = rope == r, tight = true) { rope = r; none = false }; Pick("None of them", on = none, tight = true) { none = true; rope = null } }; Go("Swing the ropes", rope != null || none) { peg() } } }) {
        val w = pose.window; Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Seen from above: posts A and B, ${pond.d} metres apart, with a pond between them that reaches ${pond.out} metres out on each side" }) { val d = density; val r = paperRect(); drawRoundRect(Hue.brassDark, r.topLeft - Offset(3 * d, 3 * d), Size(r.width + 6 * d, r.height + 6 * d), CornerRadius(8 * d)); drawRoundRect(Color(0xFFE9CF9A), r.topLeft, r.size, CornerRadius(6 * d)); val plot = sheetPlot(size, d); plot.ink.clear(); val a = w["A"]; val b = w["B"]; val u = (b - a).unit; val m = (a + b) / 2.0; val k = 150.0 / pond.d
            clipRect(r.left, r.top, r.right, r.bottom) { tufts(r); fun pool(g: Double, water: Color) = shape(water) { val n = shore.size; for (i in 0..n) { val t = i % n * 2 * PI / n; val s = if (i % n == 0 || i % n == n / 2) 1.0 else if (sin(t) * sin(t) > 0.96) 1.0 else shore[i % n]; val q = plot.at(m + u * (cos(t) * 64.0 * s * g) + u.left * (sin(t) * pond.out * k * s * g)); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
                pool(1.05, Color(0xFFCDB070)); pool(1.0, Color(0xFF3F8FB5)); pool(0.72, Color(0xFF5AA9CC)); side(plot, a, b, Hue.ink.copy(alpha = 0.55f), 2.dp, dash = true)
                if (!over) { side(plot, m, m + u.left * (pond.out * k), Color.White, 2.4.dp); for (e in listOf(m, m + u.left * (pond.out * k))) side(plot, e - u * 5.0, e + u * 5.0, Color.White, 2.4.dp) }
                if (run > 0) { val rad = show * k; val ps = meet(Circle(a, rad), Circle(b, rad)); for ((c, dir, col) in listOf(Triple(a, u.dir, Hue.one), Triple(b, u.dir + 180, Hue.two))) { val h = 100.0 * part(run, 0f, 0.7f); swung(plot, Circle(c, rad), dir - h, 2 * h, col); val e = c + P.polar(rad, if (ps.isEmpty()) dir else (ps[0] - c).dir * 1.0); if (run > 0.6f) side(plot, c, e, col, 2.dp) }
                    if (run > 0.8f && ps.size == 2) run(plot, ps[0], ps[1], r, if (show == pond.right) Hue.lath else Hue.soft, 3.dp, by = part(run, 0.8f, 1f)); for (x in ps) found(plot, x, if ((x far m) > pond.out * k) Hue.lath else Hue.miss, r = 6f) } }
            for (x in listOf(a, b)) { val c = plot.at(x); drawLine(Color(0xFF6B4423), c + Offset(0f, 3 * d), c - Offset(0f, 22 * d), 8 * d, StrokeCap.Round); drawLine(Color(0xFFA8743F), c, c - Offset(1 * d, 22 * d), 4 * d, StrokeCap.Round); drawCircle(Hue.ink, 3 * d, c); plot.ink.line(c, c - Offset(0f, 22 * d), 6 * d) }
            names(plot, names, listOf(name("A", a, Hue.ink), name("B", b, Hue.ink), onSide("${pond.d} m", a, b, color = Hue.ink)) + (if (over) emptyList() else listOf(onSide("${pond.out} m", m, m + u.left * (pond.out * k), color = Hue.ink))), paper = Color(0xFFF7EBCB)) } } }
private fun DrawScope.tufts(r: Rect) { val d = density; for (i in 0 until 26) { val x = r.left + ((i * 73) % 100) / 100f * r.width; val y = r.top + ((i * 41 + 17) % 100) / 100f * r.height; for (k in -1..1) drawLine(Color(0xFF8D9A4B), Offset(x, y), Offset(x + k * 3.4f * d, y - 7 * d), 1.6f * d, StrokeCap.Round) } }

/** The dot straight beyond B, with swings alone. */
@Composable private fun LathLost(stage: Stage) { val pose = remember { posed(stage, Make.window(Goal.BEYOND, stage.rng)) }; val desk = remember { Desk(pose.window, listOf("C", "D", "E", "F", "G", "H", "K", "L", "M", "N"), most = 7) }; val p = remember { Problem2(Make.MAKE, 0.8, Q.EVERY, mapOf(Bug.EYE to Q.say(Bug.EYE))) }; var choose by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<String?>(null) }; var ok by remember { mutableStateOf(false) }; var way by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val a = pose.window["A"]; val b = pose.window["B"]
    LaunchedEffect(Unit) { stage.asked() }
    fun tell(id: String) { if (said != null) return; ok = holds(Goal.BEYOND, desk.window, desk.steps, id); val near = desk.at(id) far (b * 2.0 - a) < 6; stage.answered(p, if (ok) p.answer else if (near) Q.say(Bug.EYE) else "not in every window", ok, 0, 0.03, look = pose.look, stage = 3); said = id; if (ok) sounds.good() else sounds.thud() }
    val spots = desk.marks.filter { it !in desk.window.marks }
    Place(if (way || ok) "Three equal-sided triangles stand round B, and make a 'straight' line." else if (said != null) "That dot does not lie 'straight' beyond B, as far as A." else if (choose) "Which of your marks is it? Tap it." else "Mark the dot 'straight' beyond B, as far as A is before it.", if (said != null || choose) "" else desk.note.ifEmpty { "The lath is lost: 'swings' only." }, high = 124, pad = {
        if (said != null) { if (ok || way) Go("Finish") { stage.done() } else Go("Show me one way") { desk.replace(Recipe.beyond(desk.window)); way = true } }
        else if (choose) Reach { Pick("Not yet", tight = true) { choose = false } } else { Tools(desk, listOf(Tool.COMPASS)); Go("I have it", spots.isNotEmpty()) { choose = true } } }) {
        if (choose && said == null) Leaf("Your marks", desk.marks.filter { it !in desk.window.marks }.map { id -> Touchable("Mark ${desk.called[id]}", desk.at(id)) { tell(id) } }, tags = { desk.marks.mapNotNull { id -> desk.called[id]?.takeIf { it.isNotEmpty() }?.let { name(it, desk.at(id), Hue.ink) } } }) { plot -> rails(plot, desk.window); strokes(plot, desk.made) { i -> desk.sweeps[i]?.let { listOf(it.from to it.by) } ?: listOf(0.0 to 360.0) }; for (id in desk.marks) { if (id in desk.window.marks) mark(plot, desk.at(id)) else { drawCircle(Hue.glow.copy(alpha = 0.6f), 13 * density, plot.at(desk.at(id))); found(plot, desk.at(id)) } } }
        else DeskView(desk, tools = said == null, compass = said == null, says = "Marks A and B", over = { plot -> val end = b * 2.0 - a; if (said != null) { side(plot, a, end, Hue.lath, 2.dp, dash = true); drawCircle(Hue.glow, 14 * density, plot.at(end)); mark(plot, end, Hue.lath); if (!way && !ok) drawCircle(Hue.miss, 8 * density, plot.at(desk.at(said!!)))
            if (way || ok) { val r = (a far b); val f = (a - b).dir; val round = if (desk.used.any { (b - a) cross (desk.at(it) - a) > 1.0 }) -60.0 else 60.0; for (i in 0..2) { val x = b + P.polar(r, f + round * i); val y = b + P.polar(r, f + round * (i + 1)); side(plot, b, x, Hue.brassDark, 1.6.dp); side(plot, x, y, Hue.brassDark, 1.6.dp); side(plot, b, y, Hue.brassDark, 1.6.dp) } } } }) } }
/** Whether this very mark does the job in many windows. */
internal fun holds(goal: Goal, window: Window, steps: List<Step>, id: String): Boolean { val r = Random(9); if ((Made(window, steps).off(goal)[id] ?: 1.0) > 1e-6) return false; repeat(40) { val m = Made(another(goal, window, r), steps); if (m.broke == null && (m.off(goal)[id] ?: 1.0) > 1e-6) return false }; return true }
