package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A block on a turntable, the wire that cuts it once, and the paper beside it. The wire always goes straight away from whoever pulls it, so with
 * the turntable it can reach every slant. With [fixed] the wire already lies on it, and [rig] says how the block lies.
 */
@Stable
internal class Soap(val body: Body, turn: Double = 28.0, private val still: Boolean = false, fixed: Blade? = null, val rig: Rig = Rig.STAY, val draws: Boolean = false, val dye: (Int) -> Color = { Dye.of(it) }, val numbered: Boolean = true) {
    enum class Step { CUT, HELD, OPEN }
    val solid = body.solid; val model = Model(solid); val middle = solid.middle
    var turn by mutableDoubleStateOf(turn); private set
    var lift by mutableDoubleStateOf(REST); private set
    /** The paper: 0 is out of sight. */ var sheet by mutableFloatStateOf(0f); private set
    /** 0 closed; at 1 the new face looks at us and its rim is drawn. */ var open by mutableFloatStateOf(0f); private set
    var cut by mutableStateOf<Cut?>(null); private set
    var marks by mutableStateOf(false); private set
    var first by mutableStateOf<Mark?>(null)
    var live by mutableStateOf<Pair<Offset, Offset>?>(null)
    /** The last pull went beside the block, or along an edge of it. */ var missed by mutableStateOf(false)
    /** What to do about it: a hand that pulled started too near, two marks that cut nothing are on one edge. */
    fun miss(what: String) = if (marks) "Both marks are on 'one edge'. Tap where the wire goes 'in'." else "The wire missed. Start beside $what and pull right across."
    val ink = mutableStateListOf<List<Offset>>()
    var drawn by mutableStateOf<Sketched?>(null)
    private var turnTo by mutableStateOf<Double?>(null); private var liftTo by mutableDoubleStateOf(REST); private var sheetTo by mutableFloatStateOf(0f); private var openTo by mutableFloatStateOf(0f)
    val step: Step get() = if (cut == null) Step.CUT else if (openTo > 0f) Step.OPEN else Step.HELD
    val ready get() = open >= 1f && openTo > 0f
    val moving get() = turnTo != null || lift != liftTo || sheet != sheetTo || open != openTo
    /** What the finger did, for reading what it was after. */ val trail = ArrayList<Triple<Number, Number, Number>>()
    /** The turn at which the wire was pulled. */ private var pulled = turn
    private var kept: Edge? = null
    /** The outline as seen from table height. */
    val edge: Edge get() = kept?.takeIf { abs(it.seat.turn - turn) < 1e-9 } ?: Edge(solid.corners, turn, middle).also { kept = it }
    init { if (fixed != null) { /* the piece above is the one that comes off, however the block lies */ cut = Cut(body, if (rig.way(fixed.n).z < -1e-9) Blade(fixed.at, -fixed.n) else fixed); if (draws) { sheetTo = 1f; sheet = 1f } } }

    fun turnBy(deg: Double) { turnTo = null; turn += deg }
    /** Comes to rest on the nearest 15° when it is close. */
    fun rest() { val near = Math.round(turn / 15) * 15.0; if (abs(near - turn) < 5) face(near) }
    fun face(deg: Double) { turnTo = deg; hop() }
    fun step(by: Int) = face((Math.round((turnTo ?: turn) / 15) + by) * 15.0)
    fun sink() { liftTo = 0.0; hop() }
    fun rise() { liftTo = REST; hop() }
    fun useMarks(on: Boolean) { marks = on; first = null; missed = false; if (on) sink() else rise() }
    /** Pulls the wire through. False when it meets nothing. */
    fun pull(a: P, b: P, catch: Double, paper: Boolean = draws): Boolean { turnTo?.let { turn = it }; turnTo = null; val w = edge.settle(a, b, catch); val c = w?.let { (p, q) -> Cut(body, edge.blade(p, q)) }; live = null; first = null
        if (c == null || c.empty) { missed = true; if (!marks) rise(); return false }
        missed = false; marks = false; pulled = turn; cut = c; liftTo = 26.0; turnTo = turn + aside(); if (paper) sheetTo = 1f; hop(); return true }
    /** A little to one side, so that no face is seen edge on. */
    private fun aside(): Double { val n = normalsOf(solid); return listOf(18.0, -18.0, 27.0, -27.0, 11.0).maxBy { d -> val s = Seat(turn + d, 26.0); (if (solid.round) 0.3 else n.minOf { abs(it dot s.toward) }.coerceAtMost(0.3)) - abs(d) * 0.001 } }
    fun openUp() { openTo = 1f; if (draws) sheetTo = 1f; cut?.let { c -> val n = rig.way(c.blade.n); if (abs(n.z) < 0.93) turnTo = listOf(0.0, 25.0, -25.0, 50.0, -50.0, 75.0, -75.0, 110.0, -110.0).map { (turnTo ?: turn) + it }.firstOrNull { (n dot Seat(it, liftTo).toward) > 0.42 } ?: turnTo }; hop() }
    /** Puts the block together again. */
    fun mend() { openTo = 0f; sheetTo = 0f; liftTo = REST; if (still) { open = 0f; forget() } else healing = true; hop() }
    private var healing = false
    private fun forget() { healing = false; cut = null; ink.clear(); drawn = null; halves = null }
    /** An outline chosen instead of drawn, put on the paper [r] as if it had been. */
    fun choose(o: Shown, r: Rect) { val plot = plotIn(o.ps, r, 0.66f); ink.clear(); ink += (o.ps + o.ps[0]).map(plot::at); drawn = o.read }
    fun wipe() { ink.clear(); drawn = null }
    private fun hop() { if (still) { turnTo?.let { turn = it }; turnTo = null; lift = liftTo; sheet = sheetTo; open = openTo } }
    fun pass(dt: Float) { turnTo?.let { t -> val d = t - turn; if (abs(d) < 0.2) { turn = t; turnTo = null } else turn += d * (1 - exp(-dt * 11.0)) }
        (liftTo - lift).let { d -> if (abs(d) < 0.2) lift = liftTo else lift += d * (1 - exp(-dt * 13.0)) }
        sheet = near(sheet, sheetTo, dt / 0.42f); open = near(open, openTo, dt / (if (openTo > 0) 2.1f else 0.5f)); if (healing && open <= 0f && sheet <= 0f) forget() }
    private fun near(v: Float, to: Float, by: Float) = if (v < to) min(to, v + by) else max(to, v - by)

    /** The piece that comes to us and the one that stays, ready to draw. */
    var halves: Pair<Model, Model>? = null; get() = field ?: cut?.let { c -> val (a, b) = solid.split(c.blade); if (a == null || b == null) null else (Model(a) to Model(b)).also { field = it } }
        private set
    val inside = solid.skins.max() + 1
    /** Which way of the new face is up, once we look at it. */
    val faceUp: V3 by Kept { val c = cut!!; val n = rig.way(c.blade.n); val s = Seat(pulled, 0.0); val u = if (abs(n.z) > 0.75) s.toward else V3.Z; val plain = (u - n * (u dot n)).unit
        // A face with straight sides sits on its longest one, unless the cut stands upright: then up stays up.
        if (abs(n.z) < 0.3 || c.straight == 0) plain else { val mid = c.face.reduce(P::plus) / c.face.size.toDouble(); val long = c.sides.filter { it.straight }.maxOf { it.ps[0] far it.ps[1] }
            c.sides.filter { it.straight && (it.ps[0] far it.ps[1]) > long * 0.97 }.map { side -> val d = side.ps[1] - side.ps[0]; val across = P(-d.y, d.x).let { if ((it dot (mid - side.middle)) < 0) -it else it }; val a = c.blade.lift(across) - c.blade.lift(P.O); rig.way(a).unit }.maxBy { it dot plain } } }
    /** Worked out once for each cut. */
    private inner class Kept(val make: () -> V3) { private var of: Cut? = null; private var v = V3.Z; operator fun getValue(t: Any?, p: kotlin.reflect.KProperty<*>): V3 { if (of !== cut) { of = cut; v = make() }; return v } }
    val says: String get() { val c = cut; val what = "${body.form.a.cap()}, ${num(body.w)} centimetres wide" + (if (body.form == Form3.BALL || body.form == Form3.CUBE) "" else ", ${num(body.h)} tall") + ", on a turntable."
        return if (c == null) "$what ${if (marks) "The wire waits between two marks." else "Pull a wire across it."}" else if (step == Step.HELD) "$what The wire lies across it." else "It is open. The new face has ${c.sum}${if (numbered && !solid.round) ", from faces ${c.skins.map { it + 1 }.sorted().joinToString()}" else ""}." }
    companion object { const val REST = 22.0 }
}

/** Where things stand on the bench: the block has it to itself until the paper comes in from below. */
internal class Lay(val size: Size, val px: Float, s: Soap, sheet: Float, spare: Float = 0f) { private val t = ease(sheet.toDouble()).toFloat(); private val h = size.height - spare; private val r = s.solid.reach.toFloat()
    private val k0 = min(size.width * 0.415f, h * 0.36f) / r; private val k1 = min(size.width * 0.36f, h * 0.205f) / r
    val k = k0 + (k1 - k0) * t; val block = Offset(size.width / 2, h * (0.45f + (0.215f - 0.45f) * t))
    val paper = Rect(14 * px, h * 0.485f, size.width - 14 * px, size.height - 4 * px).translate(0f, (1 - t) * h * 0.62f)
    fun view(s: Soap) = sight(s.turn, s.lift, s.middle, block, k)
    /** The disc's middle, and how far out it reaches on the screen. */
    val disc = (if (s.rig === Rig.STAY) s.solid.corners.maxOf { hypot(it.x, it.y) } else s.solid.corners.maxOf { val q = s.rig.at(it); hypot(q.x - s.middle.x, q.y - s.middle.y) }) * 1.22; val discPx = (disc * k).toFloat()
    fun below(v: Scene3, s: Soap) = v.at(V3(s.middle.x, s.middle.y, 0.0)).y }

private class Brushes { val a = Path(); val b = Path(); val live = Path() }

/** The bench itself. [glow]: marks that light up as a nudge. [demo] shows a wire gliding across until the learner takes over. */
@Composable
internal fun BoxWithConstraintsScope.SoapBench(s: Soap, light: Light, demo: Boolean = false, glow: List<P> = emptyList(), locked: Boolean = false, still: Boolean = false, choices: List<Shown>? = null, onChosen: () -> Unit = {}, paper: Boolean = s.draws, arrows: Boolean = true, set: GeoSetter = rememberGeo(), onCut: (Cut) -> Unit = {}, over: DrawScope.(Lay, Scene3) -> Unit = { _, _ -> }) {
    val px = dp(1.dp); val size = constraints.box(); val tools = remember { Brushes() }; val awake = rememberAwake(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val told = latest(onCut)
    fun lay() = Lay(size, px, s, s.sheet)
    val stir by remember(s) { derivedStateOf { s.moving } }; val idle = demo && s.step == Soap.Step.CUT && s.live == null && !s.marks && !still
    val time = rememberFrames(on = stir || idle, awake = if (stir) null else awake) { dt -> if (s.moving) s.pass(dt) }
    var act by remember { mutableStateOf(Act.NONE) }; val now = remember { ArrayList<Offset>() }; var tick by remember { mutableIntStateOf(0) }
    fun tryPull(a: P, b: P, catch: Double) { if (s.pull(a, b, catch, paper)) { sounds.pop(); buzz(); told.f(s.cut!!) } }
    fun touchMark(m: Mark) { val f = s.first; if (f == null || f.at.near(m.at, 1e-9)) { s.first = m; s.missed = false; buzz() } else { val l = lay(); tryPull(f.at, m.at, 1.0 * px / l.k) } }
    fun flat(l: Lay, o: Offset) = P((o.x - l.block.x) / l.k.toDouble(), (l.block.y - o.y) / l.k.toDouble())
    Canvas(Modifier.fillMaxSize().testTag("soap").wakes(awake).semantics { contentDescription = s.says }.fingerFor(s.step, onDown = { at -> val l = lay(); val v = l.view(s); val base = l.below(v, s)
        val ry = l.discPx * sin(max(0.0, s.lift) * PI / 180).toFloat()
        act = if (s.step == Soap.Step.HELD && s.draws && l.paper.contains(at) && !locked) Act.INK else if (at.y > base + ry * 0.45f + 4 * px && at.y < base + ry + 62 * px && abs(at.x - l.block.x) < max(l.discPx * 1.25f, 120 * px)) Act.TURN else if (s.step == Soap.Step.CUT && !locked) Act.WIRE else if (s.step != Soap.Step.CUT && at.y < l.paper.top) Act.TURN else Act.NONE
        s.trail.clear(); if (act == Act.INK) { now.clear(); now += at; tools.live.rewind(); tools.live.moveTo(at.x, at.y); tools.live.lineTo(at.x + 0.01f, at.y); tick++ }; act != Act.NONE },
        onMove = { at, by -> s.trail += Triple(System.currentTimeMillis(), at.x / px, at.y / px)
            when (act) { Act.TURN -> s.turnBy(-by.x / px * 0.55)
                Act.WIRE -> { val f = s.live?.first ?: (at - by); if (s.live != null || (at - f).getDistance() > 6 * px) { if (s.live == null) s.sink(); s.live = f to at } }
                Act.INK -> { val p = now.last(); if ((at - p).getDistance() >= 1.5f * px) { val m = (p + at) / 2f; tools.live.quadraticTo(p.x, p.y, m.x, m.y); now += at; tick++ } }
                else -> {} } },
        onUp = { at, tapped -> val l = lay()
            when (act) { Act.TURN -> s.rest()
                Act.WIRE -> { val w = s.live; if (tapped || w == null) { s.live = null; if (!s.marks) s.useMarks(true) else s.edge.marks.minBy { it.at far flat(l, at) }.takeIf { (it.at far flat(l, at)) * l.k < 30 * px }?.let(::touchMark) } else tryPull(flat(l, w.first), flat(l, w.second), 11.0 * px / l.k) }
                Act.INK -> { now += at; if (now.size > 2) { s.ink += now.toList(); s.drawn = Sketched.of(s.ink.map { o -> o.map { P(it.x.toDouble(), -it.y.toDouble()) } }) }; now.clear(); tools.live.rewind(); tick++ }
                else -> {} }; act = Act.NONE })) {
        tick; val l = lay(); val v = l.view(s); bench(s, l, v, light, tools.a, set)
        if (s.step == Soap.Step.CUT) { for (g in glow) { val o = l.block + Offset((g.x * l.k).toFloat(), (-g.y * l.k).toFloat()); drawCircle(Color.White, 15 * px, o); drawCircle(light.hot, 11 * px, o); drawCircle(Color.White, 5 * px, o) }
            if (s.marks) for (m in s.edge.marks) { val o = l.block + Offset((m.at.x * l.k).toFloat(), (-m.at.y * l.k).toFloat()); val on = s.first?.at?.near(m.at, 1e-9) == true; drawCircle(Color.White, (if (on) 12 else 8) * px, o); drawCircle(if (on) light.hot else light.ink, (if (on) 9.5f else 5.5f) * px, o) }
            s.live?.let { (a, b) -> wire(a, b, px) }
            if (idle || demo && still && s.live == null && !s.marks) { val t = if (still) 1.0 else ease(((time.value % 3.4f) / 1.7f).toDouble()); val fade = if (still) 0.7f else (1f - ((time.value % 3.4f - 2.4f) / 0.8f).coerceIn(0f, 1f)) * 0.75f; val y = l.block.y - 8 * px; val from = l.block.x - l.k * s.solid.reach.toFloat() * 1.12f; val to = l.block.x + l.k * s.solid.reach.toFloat() * 1.12f
                val e = Offset(from + ((to - from) * t).toFloat(), y); drawLine(Color.White.copy(alpha = fade), Offset(from, y), e, 5 * px, StrokeCap.Round); drawLine(light.ink.copy(alpha = fade), Offset(from, y), e, 2 * px, StrokeCap.Round, dash(px)); drawCircle(light.ink.copy(alpha = fade * 0.30f), 20 * px, e); drawCircle(Color.White.copy(alpha = fade), 9 * px, e) } }
        if (s.sheet > 0f) { stroke3(s, l, light, px, tools); if (act == Act.INK) drawPath(tools.live, light.ink, style = Stroke(4 * px, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        flight(s, l, v, tools, set, light); over(l, v) }
    // The same without dragging.
    val l = lay(); val v = l.view(s)
    if (arrows && !(s.step == Soap.Step.OPEN && !s.ready)) { val y = l.below(v, s) + l.discPx * sin(max(0.0, Soap.REST) * PI / 180).toFloat() * (1f - s.sheet * 0.45f) + 14 * px; val x = min(l.discPx + 34 * px, size.width / 2 - 26 * px); /* an opened face stands in front of the disc: the arrows go down into the corners, clear of it */ val clear = s.step == Soap.Step.OPEN && s.sheet <= 0f
        if (!s.moving || s.step == Soap.Step.CUT) { Arrow(if (clear) Offset(28 * px, size.height - 26 * px) else Offset(l.block.x - x, y), true, light) { s.step(1) }; Arrow(if (clear) Offset(size.width - 28 * px, size.height - 26 * px) else Offset(l.block.x + x, y), false, light) { s.step(-1) } } }
    if (s.marks && s.step == Soap.Step.CUT) for (m in s.edge.marks) QuietSpot(m.says, l.block + Offset((m.at.x * l.k).toFloat(), (-m.at.y * l.k).toFloat()), 26.dp) { touchMark(m) }
    if (choices != null && s.step == Soap.Step.HELD && s.sheet >= 1f) { val r = l.paper; val d = LocalDensity.current; with(d) { Box(Modifier.offset { IntOffset(r.left.toInt(), r.top.toInt()) }.size(r.width.toDp(), r.height.toDp()).padding(10.dp)) { Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) { for (two in choices.chunked(2)) Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (o in two) OutlineTile(o, light, Modifier.weight(1f).fillMaxHeight()) { s.choose(o, r); onChosen() } } } } } }
    if (s.step == Soap.Step.HELD && s.ink.isNotEmpty() && !locked && choices == null) Spot("Rub it out", Offset(l.paper.right - 26 * px, l.paper.top + 26 * px)) { s.wipe() }
}
private enum class Act { NONE, TURN, WIRE, INK }

/** A round arrow beside the turntable. */
@Composable internal fun BoxWithConstraintsScope.Arrow(at: Offset, left: Boolean, light: Light, says: String = if (left) "Turn it left" else "Turn it right", onTap: () -> Unit) { val c = light.quiet; val ink = light.quietInk; val p = remember { Path() }
    Spot(says, at, onTap = onTap)
    Canvas(Modifier.fillMaxSize()) { val r = 17.dp.toPx(); val d = if (left) -1f else 1f; drawCircle(Color(0x22140A2A), r, at + Offset(0f, 2.dp.toPx())); drawCircle(c, r, at); p.rewind(); p.moveTo(at.x - d * r * 0.20f, at.y - r * 0.46f); p.lineTo(at.x + d * r * 0.34f, at.y); p.lineTo(at.x - d * r * 0.20f, at.y + r * 0.46f); drawPath(p, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }

/** The block or the half that stays, on its turntable, with the line of the wire where we can see it. */
private fun DrawScope.bench(s: Soap, l: Lay, v: Scene3, light: Light, path: Path, set: GeoSetter) { val px = l.px
    // The far edge of the bench stands higher when we look down on it.
    val back = l.below(v, s) - (s.lift * 3.1f).toFloat() * px; drawRect(lerp(light.low, light.ink, 0.10f).copy(alpha = 0.55f), Offset(0f, back), Size(size.width, size.height - back + 260 * px)); drawLine(Color.White.copy(alpha = if (light.dark) 0.12f else 0.55f), Offset(0f, back), Offset(size.width, back), 2 * px)
    turntable(v, s.middle, l.disc, s.turn, s.lift, px, lerp(light.low, light.ink, 0.30f)); val c = s.cut; val rig = if (s.rig === Rig.STAY) null else s.rig; val halves = if (s.open > 0f) s.halves else null
    if (c == null || halves == null) { body(v, s.model, rig, paint = s.dye); if (s.numbered) numbers(v, set, s.model, rig, high = s.body.w * 0.30) { it < s.inside }; if (c != null) wireLine(s, v, path, px, light) }
    else { val still = halves.second; if (s.solid.name == "sphere") capped(v, s.middle, s.body.w / 2, c.blade.at, c.blade.n, path, s.dye(0), Dye.SOAP, Dye.INK) else model(v, still, rig) { if (it >= s.inside) Dye.SOAP else s.dye(it) }; if (s.numbered) numbers(v, set, still, rig, high = s.body.w * 0.24) { it < s.inside }; val n = rig?.way(c.blade.n) ?: c.blade.n; if ((n dot v.toward) > 0.02) rim(s, v, null, path, px, 1f, 4.5f) } }
/** The new line on the faces that are turned to us, and nothing about the rest. */
private fun DrawScope.wireLine(s: Soap, v: Scene3, path: Path, px: Float, light: Light) { val c = s.cut ?: return
    for (side in c.sides) { val run = ArrayList<V3>(); val ps = if (side.straight) side.ps else side.ps
        fun put() { if (run.size > 1) { path.run3(v, run); drawPath(path, Color.White, style = Stroke(7 * px, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, Dye.LINE, style = Stroke(3.6f * px, cap = StrokeCap.Round, join = StrokeJoin.Round)) }; run.clear() }
        for ((a, b) in ps.zipWithNext()) { val p = s.rig.at(c.blade.lift(a)); val q = s.rig.at(c.blade.lift(b)); if (shows(s, v, side.skin, (a + b) / 2.0)) { if (run.isEmpty()) run += p; run += q } else put() }; put() } }
/** Whether the surface at a point of the cut's outline is turned to us. */
private fun shows(s: Soap, v: Scene3, skin: Int, at: P): Boolean { val p = s.cut!!.blade.lift(at); val n = if (s.solid.name == "sphere") (p - s.middle).unit else normalsOf(s.solid).let { ns -> ns[s.solid.faces.indices.filter { s.solid.skins[it] == skin }.maxBy { (p - s.solid.corners[s.solid.faces[it][0]]) dot ns[it] }] }; return (s.rig.way(n) dot v.toward) > 1e-6 }
/** The rim of the new face in the colours of the faces it crossed. */
private fun DrawScope.rim(s: Soap, v: Scene3, move: Rig?, path: Path, px: Float, t: Float, w: Float, set: GeoSetter? = null) { val c = s.cut!!; val n = c.sides.size; fun at(p: P) = s.rig.at(c.blade.lift(p)).let { move?.at(it) ?: it }.let(v::at)
    for (dark in listOf(true, false)) for ((i, side) in c.sides.withIndex()) { val k = (t * n - i).coerceIn(0f, 1f); if (k <= 0f) continue; path.shape(part(side.ps.map(::at), k), closed = false); drawPath(path, if (dark) Dye.INK else s.dye(side.skin), style = Stroke((if (dark) w + 3.4f else w) * px, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    if (set != null && t >= 1f && s.numbered && !s.solid.round) { val mid = c.sides.map { at(it.middle) }.reduce(Offset::plus) / n.toFloat(); for (side in c.sides) { val m = at(side.middle); val d = m - mid; badge(set, m - d / max(1f, d.getDistance()) * min(19 * px, d.getDistance() * 0.4f), "${side.skin + 1}", s.dye(side.skin), px) } } }

/** What was drawn on the paper, and the paper. */
private fun DrawScope.stroke3(s: Soap, l: Lay, light: Light, px: Float, tools: Brushes) { paper(l.paper, px); if (s.step == Soap.Step.HELD || s.open <= 0f) { for (o in s.ink) stroke(tools.a, o, light.ink, 4 * px)
        if (s.ink.isNotEmpty() && s.step == Soap.Step.HELD) { val c = Offset(l.paper.right - 26 * px, l.paper.top + 26 * px); drawCircle(Color(0x14140A2A), 17 * px, c); for (d in listOf(-1f, 1f)) drawLine(light.ink, c + Offset(-6 * px, -6 * px * d), c + Offset(6 * px, 6 * px * d), 2.6f * px, StrokeCap.Round) } } }

/** The other half on its way: it lifts off, tips until its new face looks at us, and comes to lie on the paper, where the drawing slides onto it. */
private fun DrawScope.flight(s: Soap, l: Lay, v: Scene3, tools: Brushes, set: GeoSetter, light: Light) { if (s.open <= 0f) return; val c = s.cut ?: return; val half = s.halves?.first ?: return; val px = l.px; val t = ease((s.open / 0.68f).toDouble()); val rimmed = ((s.open - 0.68f) / 0.32f).coerceIn(0f, 1f)
    val face = c.face.map { s.rig.at(c.blade.lift(it)) }; val fc = face.reduce(V3::plus) / face.size.toDouble(); val m = -s.rig.way(c.blade.n); val u = s.faceUp; val to = Rig.carry(listOf(m, u, u cross m), listOf(v.toward, v.up, v.right), fc, fc); val now = to.share(t, fc)
    // Where it will lie: all of the half has to fit, not only its new face.
    var x0 = 0.0; var x1 = 0.0; var y0 = 0.0; var y1 = 0.0; for (p in half.s.corners) { val d = s.rig.at(p) - fc; val x = d dot (u cross m); val y = d dot u; x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y) }
    val r = if (s.sheet > 0f) l.paper else Rect(0f, size.height * 0.30f, size.width, size.height * 0.98f); val k = min(r.width * 0.80f / (x1 - x0).toFloat(), r.height * 0.80f / (y1 - y0).toFloat()).coerceAtMost(l.k * 2.4f); val end = r.center + Offset(-((x0 + x1) / 2).toFloat(), ((y0 + y1) / 2).toFloat()) * k
    val from = v.at(fc); val at = from + (end - from) * t.toFloat() - Offset(0f, (sin(PI * t) * 34 * px).toFloat()); val w = sight(s.turn, s.lift, fc, at, l.k + (k - l.k) * t.toFloat()); val rig = s.rig.then(now)
    if (s.solid.name == "sphere") capped(w, rig.at(s.middle), s.body.w / 2, rig.at(c.blade.at), -rig.way(c.blade.n), tools.b, s.dye(0), Dye.SOAP, Dye.INK) else { // A piece that widens behind its new face would stand round it like a ring: it goes faint, so that the face is what is seen.
        val ring = s.body.form.round && listOf(m cross u, u).all { d -> val f = face.map { (it - fc) dot d }; val h = half.s.corners.map { (s.rig.at(it) - fc) dot d }; val e = 0.12 * (f.max() - f.min()); h.max() > f.max() + e && h.min() < f.min() - e }; val see = if (ring) 1f - 0.86f * t.toFloat() else 1f
        model(w, half, rig, see = see, ink = Dye.INK.copy(alpha = if (ring) 1f - 0.7f * t.toFloat() else 1f)) { if (it >= s.inside) Dye.SOAP else s.dye(it) } }
    rim(s, w, now, tools.a, px, if (rimmed > 0f) rimmed else 0f, 6.5f, set)
    if (s.ink.isNotEmpty() && t > 0.0) { val all = s.ink.flatten(); val a = Rect(all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y }); val f = face.map { w.at(now.at(it)) }; val b = Rect(f.minOf { it.x }, f.minOf { it.y }, f.maxOf { it.x }, f.maxOf { it.y }); val g = min(b.width / max(1f, a.width), b.height / max(1f, a.height)); val q = 1f + (g - 1f) * t.toFloat(); val mid = a.center + (b.center - a.center) * t.toFloat()
        for (o in s.ink) stroke(tools.b, o.map { mid + (it - a.center) * q }, light.ink.copy(alpha = 0.62f), 3 * px, dashed = true) } }

/** What a picture of the block looks like to the app: turned, upside down, small. */
internal fun lookOf(s: Soap, l: Lay? = null): Look { val e = Seat(s.turn, s.lift); return Look.of(org.navgurukul.geometry.core.geo.hull(s.solid.corners.map { e.flat(s.rig.at(it)) }, 1e-3)) }

// ------------------------------------------------ choosing an outline

/** An outline that can be chosen instead of drawing one. */
internal class Shown(val sort: Sort, val ps: List<P>, seen: Sketched) { val read = Sketched(seen.straight, seen.curves, seen.long, seen.lean, seen.outline, chosen = sort) }
internal object Outlines {
    private fun arc(from: Double, to: Double, n: Int, x: Double, y: Double) = List(n + 1) { i -> P.polar(1.0, from + (to - from) * i / n).let { P(it.x * x, it.y * y) } }
    /** The plainest picture of each sort. */
    fun plain(s: Sort): List<P> = when (s) { Sort.CIRCLE -> regular(60, P.O, 1.0); Sort.OVAL -> arc(0.0, 354.0, 59, 1.0, 0.6); Sort.TRIANGLE -> listOf(P(-1.0, -0.85), P(1.0, -0.85), P(0.0, 0.9)); Sort.SQUARE -> regular(4, P.O, 1.25, 45.0); Sort.LONG -> listOf(P(-1.1, -0.6), P(1.1, -0.6), P(1.1, 0.6), P(-1.1, 0.6)); Sort.FOUR -> listOf(P(-1.1, -0.6), P(0.5, -0.6), P(1.1, 0.6), P(-0.5, 0.6))
        Sort.FIVE -> regular(5, P.O, 1.1, 90.0); Sort.SIX -> regular(6, P.O, 1.1, 0.0); Sort.ARCH -> arc(0.0, 180.0, 40, 0.85, 1.7).map { P(it.x, it.y - 0.85) }; Sort.TWO -> arc(-55.0, 55.0, 20, 1.1, 0.8) + arc(125.0, 235.0, 20, 1.1, 0.8); Sort.NONE -> emptyList() }
    /** A cut face turned so that its longest straight side is at the bottom. */
    fun seated(c: Cut): List<P> { val side = c.sides.filter { it.straight }.maxByOrNull { it.ps[0] far it.ps[1] } ?: return c.face; val d = (side.ps[1] - side.ps[0]).dir; return c.face.map { org.navgurukul.geometry.core.geo.spin(it, P.O, -d) } }
    fun read(s: Sort): Sketched = when (s) { Sort.CIRCLE -> Sketched(0, 1, 1.0); Sort.OVAL -> Sketched(0, 1, 1.66); Sort.ARCH -> Sketched(1, 1, 1.2); Sort.TWO -> Sketched(2, 2, 1.4); else -> Sketched.flat(plain(s)) }
    /** The new face, how it looks from the eye's place, the lines that can be seen closed by one more, the solid's usual shape, and others to make four. All different sorts. */
    fun four(cut: Cut, form: Form3, view: View3, rng: kotlin.random.Random, rig: Rig = Rig.STAY): List<Shown> { val out = LinkedHashMap<Sort, Shown>(); out[cut.sort] = Shown(cut.sort, seated(cut), Sketched.ofFace(cut))
        val seat = view.seat; val seen = (if (cut.curves == 0) cut.sides.map { it.ps[0] } else cut.face).map { seat.flat(rig.at(cut.blade.lift(it))) }; val sort = if (cut.curves > 0) (if (cut.straight == 0) (if (Cut.stretch(seen) < 1.15) Sort.CIRCLE else Sort.OVAL) else cut.sort) else Cut.named(seen, 0.08); if (sort != Sort.NONE && sort !in out) out[sort] = Shown(sort, seen, read(sort))
        if (!form.round) { val n = Make.front(cut, view) + 1; val s = mapOf(3 to Sort.TRIANGLE, 4 to Sort.FOUR, 5 to Sort.FIVE, 6 to Sort.SIX)[n]; if (s != null && s !in out && !(n == 4 && cut.straight == 4)) out[s] = Shown(s, plain(s), read(s)) }
        val u = form.usual; if (u !in out && out.size < 4) out[u] = Shown(u, plain(u), read(u))
        for (s in listOf(Sort.OVAL, Sort.TRIANGLE, Sort.CIRCLE, Sort.SQUARE, Sort.FIVE).shuffled(rng)) if (out.size < 4 && s !in out && !(s == Sort.SQUARE && cut.sort == Sort.LONG)) out[s] = Shown(s, plain(s), read(s))
        return out.values.take(4).shuffled(rng) }
}
@Composable internal fun OutlineTile(o: Shown, light: Light, modifier: Modifier, on: Boolean = false, onPick: () -> Unit) = Press(onPick, modifier.semantics { contentDescription = o.sort.a.cap() }, color = if (on) lerp(light.go, Color.White, 0.80f) else lerp(light.high, Color.White, 0.55f), shape = RoundedCornerShape(18.dp), border = if (on) light.go else light.ink.copy(alpha = 0.16f), borderWidth = if (on) 3.dp else 1.5.dp) {
    val p = remember { Path() }; Canvas(Modifier.fillMaxSize()) { val plot = plotIn(o.ps, Rect(Offset.Zero, size), 0.66f); p.shape(o.ps.map(plot::at)); drawPath(p, Color.White); drawPath(p, Dye.INK, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)) } }
@Composable internal fun OutlineRow(all: List<Shown>, light: Light, on: Shown? = null, onPick: (Shown) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (o in all) OutlineTile(o, light, Modifier.weight(1f).height(70.dp), o === on) { onPick(o) } }
/** The look of any solid from a place to stand. */
internal object Look33 { fun of(s: org.navgurukul.geometry.core.geo.Solid, v: View3, rig: Rig = Rig.STAY): Look = Look.of(org.navgurukul.geometry.core.geo.hull(s.corners.map { v.seat.flat(rig.at(it)) }, 1e-3)) }
