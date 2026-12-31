package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

private val WALLS = listOf("front", "right", "back", "left")
/** The dye of each wall, walking round: front, right, back, left. */
private val SKINS = listOf(2, 3, 4, 5)

/** A clear box with a bead on each upright edge and a wire that goes round through them. [free]: which beads may be moved. */
@Stable
private class Wound(heights: List<Double>, val free: Set<Int>, private val still: Boolean, /** How far round the wire lies at first, in walls. */ start: Double, turn: Double) { val at = mutableStateListOf<Double>().apply { addAll(heights) }; val body = Body(Form3.BOX, 6.0, 8.0, 5.0); val model = Model(body.solid)
    var turn by mutableDoubleStateOf(turn); private set; private val from = turn; private var turnTo by mutableStateOf<Double?>(null); var went by mutableDoubleStateOf(start); private set
    var pick by mutableIntStateOf(free.minOrNull() ?: -1); val moving get() = turnTo != null
    fun turnBy(d: Double) { turnTo = null; set(turn + d) }
    private fun set(t: Double) { turn = t; went = max(went, min(4.0, (t - from) / 90)) }
    fun step(by: Int) { val t = (turnTo ?: turn) + by * 45; if (still) set(t) else turnTo = t }
    fun pass(dt: Float) { turnTo?.let { t -> val d = t - turn; if (abs(d) < 0.3) { set(t); turnTo = null } else set(turn + d * (1 - exp(-dt * 7.0))) } }
    fun lift(i: Int, to: Double) { at[i] = to.coerceIn(LOW, HIGH); if (3 !in free && free.isNotEmpty()) at[3] = at[0] + at[2] - at[1] }
    val lap get() = Lap(at[0], at[1], at[2]); val flat get() = abs(at[3] - lap.d) < 1e-9
    /** The upright edges, walking round from the front left. */
    fun foot(i: Int) = listOf(V3(-3.0, -2.5, 0.0), V3(3.0, -2.5, 0.0), V3(3.0, 2.5, 0.0), V3(-3.0, 2.5, 0.0))[i % 4]
    fun bead(i: Int) = foot(i) + V3.Z * at[i % 4]
    companion object { const val LOW = -2.0; const val HIGH = 11.0 } }

/** Up or down, in words. */
private fun climbs(d: Double) = if (d > 0) "up ${num(d)}" else if (d < 0) "down ${num(-d)}" else "level"
/** What one of the tasks along the way wants. */
private enum class Want { FOLLOW, FINISH, COUNT, THREE }
private class Job(val want: Want, val a: Double, val b: Double, val c: Double)

/** Follows a wire round a box, wall after wall, until it is home. */
@Composable internal fun RoundWay(stage: Stage) { val light = Light.MINT; val jobs = remember { if (stage.depth <= 2) listOf(Job(Want.FOLLOW, 5.0, 3.0, 4.0), Job(Want.FINISH, 4.0, 6.0, 5.0), Job(Want.COUNT, 7.0, 3.0, 5.0)) else listOf(Job(Want.COUNT, 7.0, 3.0, 5.0), Job(Want.COUNT, 4.0, 10.0, 4.0), Job(Want.THREE, 4.0, 4.0, 4.0)) }
    var nth by remember { mutableIntStateOf(0) }; val job = jobs[nth]; val d = job.a + job.c - job.b; val w = remember(nth) { Wound(listOf(job.a, job.b, job.c, when (job.want) { Want.FOLLOW -> d; Want.THREE -> 4.0; else -> job.c }), when (job.want) { Want.FOLLOW -> emptySet(); Want.THREE -> setOf(0, 1, 2); else -> setOf(3) }, stage.still, if (job.want == Want.FOLLOW) 0.0 else 4.0, if (job.want == Want.FOLLOW) 4.0 else 28.0) }
    var bad by remember(nth) { mutableStateOf<Double?>(null) }; var set by remember(nth) { mutableStateOf(false) }; var said by remember(nth) { mutableStateOf<Int?>(null) }; var moved by remember(nth) { mutableStateOf(false) }; var cut by remember(nth) { mutableStateOf(false) }; var tries by remember(nth) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val open = rememberRun(if (cut) nth to tries else null, stage.still, 900); val home = job.want == Want.FOLLOW && w.went >= 4
    LaunchedEffect(home) { if (home) sounds.good() }
    val truth = w.lap.cut.straight; val front = w.at[1] - w.at[0]
    fun next() { if (nth + 1 == jobs.size) stage.done(Keep.round(stage.depth)) else { nth++; stage.asked() } }
    val extra = truth - 4; val say = when (job.want) {
        Want.FOLLOW -> if (home) "'Home', at 5. Down 2 in front, up 2 behind: facing lines run alike." else when (w.went.toInt()) { 0 -> if (w.went < 0.05) "A wire starts at '5' and goes round this box. 'Turn' the box and follow it." else "Front wall: '${climbs(front)}'."; 1 -> "Right wall: '${climbs(w.at[2] - w.at[1])}'."; 2 -> "Back wall: '${climbs(w.at[3] - w.at[2])}'. The front did the opposite."; else -> "Left wall: '${climbs(w.at[0] - w.at[3])}'. Nearly home." }
        Want.THREE -> if (cut) (if (truth == 3) "'3 sides': the wire took one corner off." else "'$truth sides'. For three it must touch only three faces.") else if (moved) "Tap a bead, then slide it. Cut when you think it is 'three'." else "This wire gives four sides. Slide the beads until the cut has only 'three'."
        else -> if (bad != null) "Not flat yet. The front goes '${climbs(front)}', so the back goes '${climbs(-front)}' from ${num(job.c)}." else if (!set) (if (job.want == Want.FINISH) "Slide the last 'bead' so that one flat cut meets all four." else if (nth == 0) "One flat cut meets edges at 7, 3 and 5. Slide the last 'bead' into place." else if (job.b > 8) "One bead is '2 cm above' the lid here. Where does the last one belong?" else "Now 7, 3 and 5. Slide the last 'bead' into place.")
            else if (job.want == Want.FINISH) "'Flat'. ${climbs(front).cap()} in front, ${climbs(-front)} behind, and home again." else if (said == null) (if (d > 8) "9 is 'above the lid'. How many sides will the cut have?" else "2 cm 'below the floor'. How many sides will the cut have?") else (if (said == truth) "'$truth sides'. " else "'$truth sides', not $said. ") + if (extra == 1) "Four walls, and the lid." else "Four walls, the lid and the floor." }
    val ready = said != null || cut && job.want == Want.FINISH
    fun check() { if (w.flat) { bad = null; set = true; if (job.want == Want.FINISH) cut = true; sounds.good() } else { bad = w.at[3]; sounds.thud() } }
    Place(say, light, high = 74, pad = { when { job.want == Want.FOLLOW -> if (home) Go("Go on", light) { next() }
        job.want == Want.THREE -> if (cut) { if (truth == 3) Go("Keep it", light) { next() } else Go("Mend it", light) { cut = false; tries++ } } else Reach { Pick("−1", light, says = "Bead down") { w.lift(w.pick, w.at[w.pick] - 1); moved = true }; Go("Cut", light, enabled = moved) { cut = true; if (truth == 3) sounds.good() else sounds.thud() }; Pick("+1", light, says = "Bead up") { w.lift(w.pick, w.at[w.pick] + 1); moved = true } }
        set && job.want == Want.COUNT && said == null -> Counts(3..8, null, "sides", light) { n -> if (said == null) { val v = View3(w.turn, 18.0); val q = Make.count(w.body, w.lap.blade, v); said = n; cut = true; stage.answered(q, "$n", look = Look33.of(w.body.solid, v), stage = 2); if (n == truth) sounds.good() else sounds.thud() } }
        ready -> Go(if (nth + 1 == jobs.size) "Keep it" else "Go on", light) { next() }
        else -> Reach { Pick("−1", light, says = "Bead down") { w.lift(3, w.at[3] - 1); moved = true; bad = null }; Go("Check", light, enabled = moved) { check() }; Pick("+1", light, says = "Bead up") { w.lift(3, w.at[3] + 1); moved = true; bad = null } } } }) {
        ClearBox(w, light, if (cut) open.value else 0f, can = !set && !cut, ghost = bad?.let { d }, slack = !w.flat, step = "$nth $set $cut") { moved = true; bad = null } } }

/** The box on top and its four walls laid out below. */
@Composable private fun BoxWithConstraintsScope.ClearBox(w: Wound, light: Light, open: Float, can: Boolean, ghost: Double?, slack: Boolean, step: Any, onMove: () -> Unit) { val px = dp(1.dp); val s = constraints.box(); val path = remember { Path() }; val set = rememberGeo(); val buzz = rememberBuzz(); val stir by remember(w) { derivedStateOf { w.moving } }; rememberFrames(on = stir) { w.pass(it) }
    val strip = remember(s, px) { Rect(30 * px, s.height * 0.625f, s.width - 30 * px, s.height - 26 * px) }; val wall = strip.width / 4; fun y(h: Double) = strip.bottom - ((h - Wound.LOW) / (Wound.HIGH - Wound.LOW)).toFloat() * strip.height
    fun x(i: Int) = strip.left + i * wall
    // A bead worked out by the others can lie far above the lid or below the floor: then an arrow at the edge points its way.
    val roof = Wound.HIGH + 0.6; val cellar = Wound.LOW - 0.6; fun off(h: Double) = h > roof || h < cellar
    val k = min(s.width * 0.80f / 11f, s.height * 0.60f / 13.2f); val c = Offset(s.width / 2, s.height * 0.325f); var pulls by remember { mutableStateOf(false) }
    val halves = remember(open > 0f, w) { if (open > 0f) w.body.solid.split(w.lap.blade).let { (a, b) -> if (a == null || b == null) null else Model(a) to Model(b) } else null }
    Canvas(Modifier.fillMaxSize().testTag("box").semantics { contentDescription = "A clear box, 8 centimetres tall. Going round, the beads stand at ${w.at.joinToString { num(it).replace("-", "−") }} centimetres." }.fingerFor(step, onDown = { at -> val i = w.free.minByOrNull { abs(x(it) - at.x) }; pulls = can && i != null && at.y > strip.top - 14 * px && abs(x(i) - at.x) < wall * 0.6f; if (pulls) w.pick = i!!; true },
        onMove = { at, by -> if (pulls) { val h = Math.round(Wound.LOW + (strip.bottom - at.y) / strip.height * (Wound.HIGH - Wound.LOW)).toDouble().coerceIn(Wound.LOW, Wound.HIGH); if (h != w.at[w.pick]) { w.lift(w.pick, h); buzz(); onMove() } } else w.turnBy(-by.x / px * 0.6) })) {
        val v = sight(w.turn, 18.0, V3(0.0, 0.0, 4.0), c, k); val dark = light.ink
        run { val g = v.at(V3(0.0, 0.0, 0.0)); val rx = 5.2f * k; val ry = rx * 0.31f; drawOval(Color(0x260D3A30), Offset(g.x - rx, g.y - ry + 4 * px), Size(2 * rx, 2 * ry)) }
        if (open > 0f && halves != null) { val up = Rig.shift(V3.Z * (2.6 * open)); model(v, halves.second, ink = dark, see = 0.55f, width = 2f) { if (it > 5) Dye.SOAP else Dye.of(it) }; val cut = w.lap.cut; path.run3(v, cut.face.map(cut.blade::lift), true); drawPath(path, Dye.SOAP.copy(alpha = 0.94f)); for (side in cut.sides) { val a = v.at(cut.blade.lift(side.ps.first())); val b = v.at(cut.blade.lift(side.ps.last())); drawLine(Dye.INK, a, b, 8 * px, StrokeCap.Round) }; for (side in cut.sides) { val a = v.at(cut.blade.lift(side.ps.first())); val b = v.at(cut.blade.lift(side.ps.last())); drawLine(Dye.of(side.skin), a, b, 5 * px, StrokeCap.Round) }
            model(v, halves.first, up, ink = dark, see = 0.30f, width = 1.8f, hidden = false) { if (it > 5) Dye.SOAP else Dye.of(it) } }
        else { model(v, w.model, ink = dark, see = 0.26f, width = 2.2f, hidden = true) { Dye.of(it) }
            val ns = listOf(V3(0.0, -1.0, 0.0), V3(1.0, 0.0, 0.0), V3(0.0, 1.0, 0.0), V3(-1.0, 0.0, 0.0))
            for (near in listOf(false, true)) for (i in 0..3) { val face = (ns[i] dot v.toward) > 0; if (face != near) continue; val t = (w.went - i).coerceIn(0.0, 1.0); if (t <= 0) continue; val a = w.bead(i); val b = w.bead(i + 1); wireOn(v, a, a + (b - a) * t, near, px) }
            for (near in listOf(false, true)) for (i in 0..3) { if (((w.foot(i) dot v.toward) > 0) != near || i > w.went + 0.02) continue; val p = w.bead(i); val o = v.at(p); val from = v.at(w.foot(i) + V3.Z * p.z.coerceIn(0.0, 8.0)); val stop = o.y.coerceIn(12 * px, max(from.y, strip.top - 34 * px)); val far = stop != o.y
                if (p.z > 8 || p.z < 0) drawLine(dark, from, Offset(o.x, stop), 1.8f * px, pathEffect = dash(px)); if (far) { val d = if (p.z > 8) -1f else 1f; for (e in listOf(-1f, 1f)) drawLine(dark, Offset(o.x + 6 * px * e, stop - 6 * px * d), Offset(o.x, stop), 3 * px, StrokeCap.Round) } else bead(o, if (near) 1f else 0.75f, i in w.free, px); }
            if (w.went < 4 && w.went > 0) { val i = w.went.toInt(); val a = w.bead(i); val o = v.at(a + (w.bead(i + 1) - a) * (w.went - i)); drawCircle(Color.White, 8 * px, o); drawCircle(Dye.LINE, 5.5f * px, o) } }
        // The walls laid flat, one after the other, and home again.
        for (i in 0..3) { val r = Rect(x(i), y(8.0), x(i + 1), y(0.0)); drawRect(Color.White.copy(alpha = 0.7f), r.topLeft, r.size); drawRect(Dye.of(SKINS[i]).copy(alpha = 0.26f), r.topLeft, r.size); for (h in 0..8 step 2) drawLine(dark.copy(alpha = 0.16f), Offset(r.left, y(h.toDouble())), Offset(r.right, y(h.toDouble())), px); geo(set, WALLS[i], Offset(r.center.x, strip.bottom + 12 * px), sans(14.sp, dark)) }
        for (i in 0..4) drawLine(dark, Offset(x(i), y(0.0)), Offset(x(i), y(8.0)), 2 * px); for (h in listOf(0.0, 8.0)) drawLine(dark, Offset(x(0), y(h)), Offset(x(4), y(h)), 2 * px)
        drawContext.canvas.save(); drawContext.canvas.clipRect(0f, y(roof), size.width, y(cellar))
        for (i in 0..3) { val t = (w.went - i).coerceIn(0.0, 1.0); if (t <= 0) continue; val a = w.at[i]; val b = w.at[(i + 1) % 4]; fun at(u: Double) = Offset(x(i) + (u * wall).toFloat(), y(a + (b - a) * u))
            // Only the part on the wall is really there.
            val ins = span(a, b).let { (p, q) -> p.coerceAtMost(t) to q.coerceAtMost(t) }; drawLine(Dye.LINE.copy(alpha = 0.45f), at(0.0), at(t), 1.8f * px, pathEffect = dash(px)); if (ins.second > ins.first) { drawLine(Color.White, at(ins.first), at(ins.second), 7 * px, StrokeCap.Round); drawLine(Dye.LINE, at(ins.first), at(ins.second), 3.8f * px, StrokeCap.Round) } }
        drawContext.canvas.restore()
        if (ghost != null) { val g = Offset(x(3), y(ghost)); drawLine(light.hot, Offset(x(2), y(w.at[2])), g, 2.4f * px, pathEffect = dash(px)); drawLine(light.hot, g, Offset(x(4), y(w.at[0])), 2.4f * px, pathEffect = dash(px)); drawCircle(light.hot, 9 * px, g, style = Stroke(2.4f * px)) }
        for (i in 0..4) { if (i > w.went + 0.02) continue; val h = w.at[i % 4]; val gone = off(h); val o = Offset(x(i), y(h.coerceIn(cellar, roof))); val mine = i in w.free && can; if (gone) { val d = if (h > 0) -1f else 1f; drawLine(dark, o - Offset(0f, 9 * px * d), o + Offset(0f, 3 * px * d), 3 * px, StrokeCap.Round); for (e in listOf(-1f, 1f)) drawLine(dark, o + Offset(6 * px * e, -3 * px * d), o + Offset(0f, 3 * px * d), 3 * px, StrokeCap.Round) } else bead(o, 1f, i % 4 in w.free, px, big = mine && (w.pick == i)); if (mine) { drawLine(light.ink, o + Offset(-4 * px, -17 * px), o + Offset(0f, -21 * px), 2.4f * px, StrokeCap.Round); drawLine(light.ink, o + Offset(4 * px, -17 * px), o + Offset(0f, -21 * px), 2.4f * px, StrokeCap.Round); drawLine(light.ink, o + Offset(-4 * px, 17 * px), o + Offset(0f, 21 * px), 2.4f * px, StrokeCap.Round); drawLine(light.ink, o + Offset(4 * px, 17 * px), o + Offset(0f, 21 * px), 2.4f * px, StrokeCap.Round) }
            geo(set, num(h).replace("-", "−"), o + if (gone) Offset(21 * px, 0f) else if (h < 0 && i in 1..3) Offset(0f, 18 * px) /* under its bead, between the names of the walls */ else Offset((if (i == 0) -17 else if (i == 4) 17 else if (mine) 20 else 16) * px, if (i == 0 || i == 4) 0f else (if (w.at[(i + 1) % 4] > h) 14 else -14) * px), display(18.sp, light.ink)) } }
    val low = c.y + 5.4f * k; Arrow(Offset(30 * px, low), true, light) { w.step(1) }; Arrow(Offset(s.width - 30 * px, low), false, light) { w.step(-1) }
    if (can) for (i in w.free) QuietSpot("Bead at ${num(w.at[i]).replace("-", "−")}, ${listOf("front left", "front right", "back right", "back left")[i]}", Offset(x(i), y(w.at[i])), 44.dp) { w.pick = i } }
/** The share of a wall's line that lies on the wall, between floor and lid. */
private fun span(a: Double, b: Double): Pair<Double, Double> { if (abs(a - b) < 1e-9) return if (a in 0.0..8.0) 0.0 to 1.0 else 0.0 to 0.0; val u = (0 - a) / (b - a); val v = (8 - a) / (b - a); val lo = max(0.0, min(u, v)); val hi = min(1.0, max(u, v)); return if (hi > lo) lo to hi else 0.0 to 0.0 }
private fun androidx.compose.ui.graphics.drawscope.DrawScope.wireOn(v: Scene3, a: V3, b: V3, near: Boolean, px: Float) { val (u, w) = span(a.z, b.z); if (w <= u) return; val p = v.at(a + (b - a) * u); val q = v.at(a + (b - a) * w); if (near) { drawLine(Color.White, p, q, 7 * px, StrokeCap.Round); drawLine(Dye.LINE, p, q, 3.8f * px, StrokeCap.Round) } else drawLine(Dye.LINE.copy(alpha = 0.6f), p, q, 2.8f * px, StrokeCap.Round) }
private fun androidx.compose.ui.graphics.drawscope.DrawScope.bead(o: Offset, a: Float, own: Boolean, px: Float, big: Boolean = false) { val r = (if (big) 11.5f else 8f) * px; drawCircle(Color.White.copy(alpha = a), r, o); drawCircle((if (own) Color(0xFF9B1D63) else Color(0xFF0D3A30)).copy(alpha = a), r - 2.4f * px, o); drawCircle(Color.White.copy(alpha = 0.55f * a), r * 0.22f, o - Offset(r * 0.25f, r * 0.28f)) }
