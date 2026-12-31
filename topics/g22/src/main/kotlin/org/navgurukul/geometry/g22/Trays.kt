package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// The jaggery maker's counter: two small trays and a big one that touch corner to corner. The finger pulls the big one wider, the small ones swing
// to stay touching, and a gap opens between the three. That gap is the triangle.

/** Where everything on the counter is now. */
internal class Table(val a: Double, val b: Double, c: Double, /** The small trays lean on the block, and only the big one moves. */ val leans: Boolean = false) {
    var c by mutableDoubleStateOf(c)
    /** How much of the pouring has been done, 0 to 1. */
    var run by mutableFloatStateOf(0f)
    /** The block: 0 lying in front, 1 in the corner. */
    var set by mutableFloatStateOf(0f)
    var cloth by mutableFloatStateOf(0f)
    val trio get() = Trio(a, b, if (leans) sqrt(a * a + b * b) else c)
    /** The big tray: its middle always stands over the middle of the gap. */
    val big get() = listOf(P(-c / 2, 0.0), P(c / 2, 0.0), P(c / 2, c), P(-c / 2, c)); val pour get() = Pour(a, b, c)
}

/** The part of the plane that holds the trays however wide the big one is. */
private fun room(a: Double, b: Double, lo: Double, hi: Double): Span { var x = 0.0; var low = 0.0; var i = 0.0; while (i <= 1.0001) { for (p in Trio(a, b, lo + (hi - lo) * i).all) { x = max(x, abs(p.x)); low = min(low, p.y) }; i += 0.02 }; return Span(P(-x, low), P(x, hi)) }

/**
 * The counter. [onPull] hears the width the finger wants. [block]: 0 no block to be seen, 1 it waits to be put in, 2 it is a tool and stands in the corner.
 * [onSet] says that the block was let go at the corner.
 */
@Composable
internal fun BoxWithConstraintsScope.Counter(t: Table, step: Any?, still: Boolean, lo: Double, hi: Double, block: Int = 0, pouring: Boolean = false, numbers: Boolean = false, width: Boolean = true, onPull: ((Double) -> Unit)? = null, onSet: (() -> Unit)? = null, onLift: (() -> Unit)? = null, onTrail: ((List<Triple<Number, Number, Number>>) -> Unit)? = null) {
    val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val awake = rememberAwake(); val time by rememberFrames(!still && (pouring || block == 1 && t.set <= 0f), awake)
    val rect = remember(w, h, font) { Rect(20 * d, (10 + 26 * font) * d, w - 20 * d, h - 14 * d) }; val span = remember(t, lo, hi) { room(t.a, t.b, lo, hi) }; val home = remember(rect, span) { Plot(rect, span) }
    var mode by remember { mutableIntStateOf(0) }; val from = remember { FloatArray(2) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var held by remember { mutableStateOf<Offset?>(null) }; val size = min(46 * d / home.scale.toDouble(), 0.82 * t.a * t.b / (t.a + t.b)); val buzz = rememberBuzz()
    val trio = t.trio; val park = Offset(home.at(trio.k).x, h - 34 * d).let { p -> if (p.y - home.at(trio.k).y < 34 * d) Offset(p.x, home.at(trio.k).y + 40 * d) else p }; val rests = snug(trio, size)
    fun grips() = listOf(home.at(P(-t.c / 2, t.c / 2)), home.at(P(t.c / 2, t.c / 2)))
    val says = "A tray ${num(t.a)} hands wide, a tray ${num(t.b)} hands wide, and a big one ${num(t.c)} wide. " + if (t.run >= 1f) when (t.pour.end) { Pour.End.OVER -> "The big one runs over."; Pour.End.FULL -> "The big one is full to the rim."; else -> "Part of the big one is bare." } else "The big one is empty."
    Canvas(Modifier.fillMaxSize().wakes(awake).testTag("counter").semantics { contentDescription = says }.stroke(step, onDown = { p -> held = null; mode = when {
        block == 1 && onSet != null && (p - park).getDistance() < 46 * d -> 3
        t.cloth > 0.5f && onLift != null && (p - home.at(trio.k)).getDistance() < 90 * d -> 4
        onPull != null && (grips().any { (it - p).getDistance() < 44 * d } || home.back(p).let { it.y > 0 && it.y < t.c + 0.6 && abs(it.x) < t.c / 2 + 0.8 }) -> 1
        else -> 0 }; from[0] = p.x; from[1] = t.c.toFloat(); trail.clear(); mode != 0 },
        onMove = { p, _ -> when (mode) {
            // The tray keeps its middle, so its width changes by twice what the finger moves: away from the middle is wider.
            1 -> { trail += Triple(System.nanoTime() / 1_000_000, p.x, p.y); val out = if (from[0] >= home.at(P.O).x) 1 else -1; onPull?.invoke((from[1] + 2 * out * (p.x - from[0]) / home.scale).toDouble()) }
            3 -> held = p } },
        onUp = { p, tapped -> when (mode) { 3 -> { val hit = tapped || (p - home.at(centroid(listOf(trio.l, trio.r, trio.k)))).getDistance() < max(home.px(t.c * 0.55), 60 * d); if (hit) { buzz(); onSet?.invoke() }; held = null }; 4 -> onLift?.invoke(); 1 -> if (trail.size > 6) onTrail?.invoke(trail) }; mode = 0 })) {
        val u = d; val plot = home; boards(u); val all = t.a * t.a + t.b * t.b; val m = all * t.run; val leftA = (t.a * t.a - m).coerceAtLeast(0.0) / (t.a * t.a); val leftB = (t.b * t.b - (m - t.a * t.a).coerceAtLeast(0.0)).coerceAtLeast(0.0) / (t.b * t.b); val rest = still || !pouring
        val big = t.big; puddle(plot, big[0], big[1], Pour(t.a, t.b, t.c).puddle((m - t.c * t.c).coerceAtLeast(0.0)), path, u)
        tray(plot, trio.trayA, Side.A, path, u, leftA.toFloat(), t.a, time, rest); tray(plot, trio.trayB, Side.B, path, u, leftB.toFloat(), t.b, time, rest); tray(plot, big, Side.C, path, u, min(1.0, m / (t.c * t.c)).toFloat(), t.c, time, rest)
        if (width) rim(set, plot, t.c, u, font)
        if (pouring && t.run < 1f) stream(plot, if (m < t.a * t.a) trio.trayA else trio.trayB, big, time, u)
        if (numbers || t.run > 0f) { fun hold(side: Side, at: List<P>, v: Double) = label(set, num(v), plot.at(centroid(at)), u, side.ink, Color.White.copy(alpha = 0.92f))
            if (t.run <= 0f || leftA > 0) hold(Side.A, trio.trayA, t.a * t.a * leftA); if (t.run <= 0f || leftB > 0) hold(Side.B, trio.trayB, t.b * t.b * leftB); if (t.run > 0f) { val inside = min(m, t.c * t.c); hold(Side.C, big, if (t.run < 1f) Math.floor(inside) else if (t.pour.end == Pour.End.FULL) all else inside); val over = m - inside; if (t.run >= 1f && t.pour.end == Pour.End.OVER && over >= 0.5) { val f = plot.px(t.pour.puddle()); val o = plot.at(P(t.c / 2, 0.0)); label(set, num(over), if (f > 30 * u) Offset(o.x + max(f / 2, 30 * u), min(plot.at(P(0.0, t.c * 0.86)).y, plot.at(P(0.0, t.c / 2)).y - 38 * u)) else Offset(o.x + 46 * u, plot.at(P(0.0, t.c)).y), u, Hue.syrupDark, Color(0xFFFFE9C0)) } } }
        if (t.cloth > 0f) cloth(plot, trio, t.cloth, path, u)
        if (block > 0) { val end = rests.corners.map(plot::at); val turn = end.map { it - end.reduce(Offset::plus) / 4f }; val s = if (block == 2) 1f else t.set; val at = held ?: park; block(end.mapIndexed { i, e -> mix(at + turn[i], e, s) }, path, u, fits = (block == 2 || s >= 1f) && rests.fits); if (block == 1 && s <= 0f && held == null) nudge(at, plot.at(centroid(listOf(trio.l, trio.r, trio.k))), time, u, still) }
        if (onPull != null && t.run <= 0f || onPull != null && !pouring) for (g in grips()) handle(g, Offset(1f, 0f), u, mode == 1)
    }
    if (block == 1 && onSet != null && t.set <= 0f) QuietSpot("The wooden block", park) { onSet() }
    if (t.cloth > 0.5f && onLift != null) QuietSpot("The cloth", home.at(trio.k)) { onLift() }
}
/** The block in the gap, no bigger than the gap has room for: it never reaches into the big tray. */
internal fun snug(t: Trio, size: Double): Block { val one = Block.into(t.r, t.k, t.l, 1.0); val up = one.corners.maxOf { it.y } - t.k.y; return Block.into(t.r, t.k, t.l, min(size, -t.k.y * 0.94 / max(up, 0.01)).coerceAtLeast(0.02)) }
/** Hands marked along the outer rim, and how wide the tray is now. */
private fun DrawScope.rim(set: GeoSetter, plot: Plot, c: Double, u: Float, font: Float) { val y = plot.at(P(0.0, c)).y; val n = Math.floor(c + 1e-6).toInt(); val every = if (plot.scale > 21 * u * font) 1 else if (plot.scale > 11 * u * font) 2 else 5
    for (i in 0..n) { val x = plot.at(P(i - c / 2, c)).x; drawLine(Hue.tinDark, Offset(x, y - 6 * u), Offset(x, y + 6 * u), 2 * u); if (i > 0 && i % every == 0 && c - i > 0.25 * every || i == n && c - i < 0.06) geo(set, "$i", Offset(x, y - 15 * u), display(13.sp, Color(0xFFFFE9C0))) }
    label(set, "${num(c)} wide", Offset(plot.at(P.O).x, y - (25 + 12 * font) * u).let { if (it.y < 14 * u) Offset(it.x, y + 22 * u) else it }, u, Hue.c, Color(0xFFFFF1CF), 16f) }
/** Jaggery on its way through the air, drop after drop. */
private fun DrawScope.stream(plot: Plot, from: List<P>, to: List<P>, time: Float, u: Float) { val a = plot.at(centroid(from)); val b = plot.at(centroid(to)); val top = Offset((a.x + b.x) / 2 + (a.x - b.x) * 0.3f, min(a.y, b.y) - 26 * u)
    for (i in 0..6) { val t = (time * 1.5f + i / 7f) % 1f; val p = mix(mix(a, top, t), mix(top, b, t), t); val r = (10 - 5 * abs(t - 0.4f)) * u; drawCircle(Color.Black.copy(alpha = 0.15f), r, p + Offset(3 * u, 9 * u)); drawCircle(Hue.syrupDark, r, p); drawCircle(Hue.syrupLight, r * 0.6f, p - Offset(r * 0.2f, r * 0.2f)) } }
/** Three small heads that wander from here to there: "take it there". */
internal fun DrawScope.nudge(a: Offset, b: Offset, time: Float, u: Float, still: Boolean, color: Color = Color(0xFFFFE27A)) { val e = unit(b - a); val n = Offset(-e.y, e.x); val far = (b - a).getDistance() - 60 * u; if (far <= 12 * u) return
    for (i in 0..2) { val t = if (still) (i + 1) / 4f else (time * 0.5f + i / 3f) % 1f; val p = a + e * (34 * u + far * t); val f = color.copy(alpha = if (still) 0.9f else (1 - abs(2 * t - 1)) * 0.95f); drawLine(f, p, p - e * (7 * u) + n * (6 * u), 3 * u, StrokeCap.Round); drawLine(f, p, p - e * (7 * u) - n * (6 * u), 3 * u, StrokeCap.Round) } }
/** A checked cloth thrown over the corner. It slides off downwards when [on] goes to 0. */
private fun DrawScope.cloth(plot: Plot, t: Trio, on: Float, path: Path, u: Float) { val k = plot.at(t.k) + Offset(0f, (1 - on) * size.height * 0.6f); val r = plot.px(min(t.a, t.b) * 0.52).coerceAtLeast(50 * u); val ps = List(8) { i -> val a = i * Math.PI / 4 + 0.35; val q = r * (if (i % 2 == 0) 1.0f else 0.90f); k + Offset((q * Math.cos(a)).toFloat(), (q * Math.sin(a)).toFloat()) }
    path.rewind(); path.moveTo(((ps[7] + ps[0]) / 2f).x, ((ps[7] + ps[0]) / 2f).y); for (i in 0..7) { val m = (ps[i] + ps[(i + 1) % 8]) / 2f; path.quadraticTo(ps[i].x, ps[i].y, m.x, m.y) }; path.close()
    drawContext.canvas.save(); drawContext.canvas.translate(0f, 5 * u); drawPath(path, Color.Black.copy(alpha = 0.3f)); drawContext.canvas.restore(); drawPath(path, Color(0xFFD94F4F))
    drawContext.canvas.save(); drawContext.canvas.clipPath(path); for (i in -5..5) { val x = i * 20 * u; drawLine(Color(0x66FFE9C0), k + Offset(x - r * 0.3f, -r * 1.2f), k + Offset(x + r * 0.3f, r * 1.2f), 7 * u); drawLine(Color(0x55401010), k + Offset(-r * 1.2f, x + r * 0.3f), k + Offset(r * 1.2f, x - r * 0.3f), 6 * u) }; drawContext.canvas.restore(); drawPath(path, Color(0xFF8E2A2A), style = Stroke(1.6f * u)) }

/** What a round of pulling and pouring says. */
internal class Lines(val start: String, val full: String = "", val set: String = "", val fits: String = "", val next: String = "Go on")

/**
 * One pair of small trays. Pull the big one, pour, look, pull again, until it is full; then the block goes into the gap.
 * With [tool] the small trays lean on the block from the start, and the big one is pulled until it reaches just from corner to corner.
 */
@Composable
internal fun Round(stage: org.navgurukul.geometry.kit.Stage, a: Double, b: Double, start: Double, lines: Lines, tool: Boolean = false, block: Boolean = true, numbers: Boolean = false, poured: Boolean = false, onPour: (Double) -> Unit = {}, onDone: (Double) -> Unit) {
    val t = remember { Table(a, b, start.coerceIn(lowest(a, b), a + b), leans = tool) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val still = stage.still; val root = sqrt(a * a + b * b)
    var step by remember { mutableIntStateOf(0) } // 0 pull, 1 pouring, 2 poured, 3 the block may go in, 4 it is in
    var pours by remember { mutableIntStateOf(0) }; var stuck by remember { mutableStateOf(false) }; val job = remember { Animatable(0f) }; val anim = remember { Animatable(0f) }
    fun wide(c: Double, fine: Boolean = false) { var v = c.coerceIn(lowest(a, b), a + b); val snug = tool && (abs(v - root) < 0.075 || (v - root) * (t.c - root) < 0); v = if (snug) root else (v * 10).roundToInt() / 10.0
        if (abs(v - t.c) < 1e-9) return; if (step == 2) { step = 0; t.run = 0f; scope.launch { job.snapTo(0f) } }
        if (snug) { sounds.pop(); buzz() } else if (v.toInt() != t.c.toInt()) { sounds.note(196.0 + 14 * v, 60, 0.10f); if (!fine) buzz() }; t.c = v }
    fun pour() { if (step == 1) return; step = 1; pours++; onPour(t.c); scope.launch { job.snapTo(0f); if (!still) job.animateTo(1f, tween((900 + 60 * (a * a + b * b)).toInt().coerceAtMost(2600), easing = LinearEasing)) { t.run = value }; t.run = 1f; val end = t.pour.end; if (end == Pour.End.FULL) { sounds.good(); step = if (tool || !block) 4 else 3 } else { sounds.thud(); step = 2 } } }
    LaunchedEffect(Unit) { if (poured) pour() }
    fun put() { if (step != 3) return; step = 4; scope.launch { if (!still) anim.animateTo(1f, tween(420)) { t.set = value }; t.set = 1f; if (t.trio.let { Block.into(it.r, it.k, it.l, 0.5).fits }) { sounds.strikes(18.0, 420.0, 520.0); buzz() } } }
    val end = t.pour.end; val spare = abs(t.pour.spare)
    val say = when { step == 1 -> if (tool) "Pouring…" else "Pouring both into one…"; step == 2 && end == Pour.End.OVER -> "'${ladles(spare)}' ran over. So: 'wider', or 'narrower'?"; step == 2 && !tool && t.trio.flat -> "The trays lie 'flat', with room for '${ladles(spare)}' more. Pull the big one 'in'."; step == 2 -> "Part stays 'bare': room for '${ladles(spare)}' more. 'Wider', or 'narrower'?"
        step == 3 -> lines.set; step == 4 && t.set >= 1f || step == 4 && (tool || !block) -> if (tool || !block) (if (pours == 1) "Full at the first try! " else "") + lines.full else lines.fits; step == 4 -> lines.set; else -> lines.start }
    val more = (pours >= 3 || stuck) && step == 0 && !tool
    Hall(say, SHED, under = if (more) "Both hold '${num(a * a + b * b)}' ladles. A tray ${num(t.c)} wide holds '${num(t.c * t.c)}'." else "", light = true, high = 138, pad = {
        if (step >= 3) Sum("'a:${num(a * a)}' + 'b:${num(b * b)}' = 'c:${num(a * a + b * b)}'", light = true)
        if (step < 3) Reach { Hold("−", "Narrower", step != 1 && t.c > lowest(a, b) + 1e-6) { wide(t.c - 0.1, true) }; Hold("+", "Wider", step != 1 && t.c < a + b - 1e-6) { wide(t.c + 0.1, true) }; Go("Pour", step == 0) { pour() } }
        else if (step == 3) Pick("Put the block in") { put() } else Go(lines.next, t.set >= 1f || tool || !block) { onDone(t.c) } }) {
        Counter(t, step, still, lowest(a, b), a + b, block = if (tool) 2 else if (step >= 3 && block) 1 else 0, pouring = step == 1, numbers = numbers || step == 2, onPull = if (step == 0 || step == 2) ({ wide(it) }) else null, onSet = if (step == 3) ::put else null, onTrail = { stuck = stuck || stage.hand(it, 720.0).most == org.navgurukul.geometry.core.learn.Drag.STUCK }) } }
/** The narrowest the big tray is ever pulled: the small ones must still reach round it. */
internal fun lowest(a: Double, b: Double) = max(1.0, Math.ceil((abs(a - b) + 0.35) * 10) / 10)
internal fun ladles(v: Double): String { val t = num(v); return "$t ${if (t == "1") "ladle" else "ladles"}" }
