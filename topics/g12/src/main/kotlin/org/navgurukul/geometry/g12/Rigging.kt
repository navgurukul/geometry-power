package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Loose beads in a tray. They lie quite still until the tray leans [SLIPS] degrees; then they run, pile up at the low end and roll over the rim. Centimetres; [x] and [y] are along the tray and up from it, or on the stall once a bead has [left]. */
internal class Spill(private val from: Double, private val to: Double, seed: Int = 5, count: Int = 40) {
    val n = count; val x = DoubleArray(n); val y = DoubleArray(n); private val vx = DoubleArray(n); private val vy = DoubleArray(n); val left = BooleanArray(n); private val lands = DoubleArray(n); val hue = IntArray(n)
    private var awake = false; private var quiet = 0.0
    /** Goes up with every step in which a bead moved, so that a drawing knows. */
    var moves by mutableIntStateOf(0); private set
    val gone get() = left.count { it }
    /** Beads of a stall are never all one size; equal ones would lock together like bricks and never run. */
    val r = DoubleArray(n)
    init { val dice = Random(seed); for (i in 0 until n) { hue[i] = dice.nextInt(7); lands[i] = -FLOOR - 0.3 - 1.7 * dice.nextDouble(); r[i] = R * (0.80 + 0.36 * dice.nextDouble()) }; lay() }
    /** A row along the floor, and then beads in the dips between those below. */
    private fun lay() { var i = 0; var at = from + 0.3; val rows = mutableListOf(mutableListOf<Int>()); while (i < n && at + 2 * r[i] < to - 0.2) { x[i] = at + r[i]; y[i] = TRAY_FLOOR + r[i]; at += 2 * r[i] + 0.004; rows[0] += i; i++ }; val slack = (to - 0.2 - at) / 2; for (k in rows[0]) x[k] += slack
        while (i < n) { val below = rows.last(); val row = mutableListOf<Int>(); for ((a, b) in below.zipWithNext()) { if (i >= n) break; val d = kotlin.math.hypot(x[b] - x[a], y[b] - y[a]); val ra = r[a] + r[i]; val rb = r[b] + r[i]; val along = (ra * ra - rb * rb + d * d) / (2 * d); val up = sqrt(maxOf(0.0, ra * ra - along * along)); val ux = (x[b] - x[a]) / d; val uy = (y[b] - y[a]) / d; val px = x[a] + ux * along - uy * up; val py = y[a] + uy * along + ux * up
            if (row.lastOrNull()?.let { kotlin.math.hypot(px - x[it], py - y[it]) < 0.93 * (r[it] + r[i]) } == true) continue; x[i] = px; y[i] = py; row += i; i++ }; if (row.isEmpty()) { while (i < n) { x[i] = (from + to) / 2; y[i] = TRAY_FLOOR + 3 * R; i++ } }; rows += row } }
    /** One small step of time with the tray leaning [tilt] degrees, its left pin at [b]. */
    fun step(dt: Double, tilt: Double, b: P): Boolean { var stirred = false
        if (abs(tilt) >= SLIPS) { awake = true; quiet = 0.0 } else if (awake) { quiet += dt; if (quiet > 0.7) { awake = false; vx.fill(0.0) } }
        val s = sin(rad(tilt)); val c = cos(rad(tilt))
        if (awake) { val ox = x.copyOf(); val oy = y.copyOf(); for (i in 0 until n) if (!left[i]) { vx[i] += -PULL * s * dt * 2.2; vy[i] -= PULL * c * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
            repeat(5) { for (i in 0 until n) if (!left[i]) for (j in 0 until i) if (!left[j]) { val dx = x[i] - x[j]; val dy = y[i] - y[j]; val q = dx * dx + dy * dy; val rr = r[i] + r[j]; if (q < rr * rr && q > 1e-9) { val l = sqrt(q); val k = (rr - l) / l / 2; x[i] += dx * k; y[i] += dy * k; x[j] -= dx * k; y[j] -= dy * k } }
                for (i in 0 until n) if (!left[i]) { if (y[i] < TRAY_FLOOR + r[i]) y[i] = TRAY_FLOOR + r[i]; if (y[i] < TRAY_RIM) x[i] = x[i].coerceIn(from + r[i] + 0.12, to - r[i] - 0.12) } }
            for (i in 0 until n) if (!left[i]) { vx[i] = (x[i] - ox[i]) / dt * 0.985; vy[i] = (y[i] - oy[i]) / dt * 0.9; if (abs(x[i] - ox[i]) > 1e-4) stirred = true
                if (x[i] < from - 0.05 || x[i] > to + 0.05) { val px = x[i]; val py = y[i]; left[i] = true; x[i] = b.x + px * c - py * s; y[i] = b.y + px * s + py * c; val v = vx[i].coerceIn(-9.0, 9.0) + sign(vx[i]) * 2; vx[i] = v * c; vy[i] = v * s } } }
        for (i in 0 until n) if (left[i] && (y[i] > lands[i] || abs(vx[i]) > 0.3)) { vy[i] -= 240 * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (y[i] < lands[i]) { y[i] = lands[i]; vy[i] = if (vy[i] < -25) -0.28 * vy[i] else 0.0; vx[i] *= 0.9 }; stirred = true }
        if (stirred) moves++; return stirred }
    fun settle(tilt: Double, b: P) = repeat(150) { step(1 / 60.0, tilt, b) }
    companion object { const val R = 0.335; const val SLIPS = 3.0; private const val PULL = 90.0; /** The stall's counter lies this far below the pins. */ const val FLOOR = 4.6 }
}
internal const val LEFT_END = -0.85f
internal const val RIGHT_END = 13.75f

/** How the arms lean, and where they are going by themselves. */
internal class Swing(start: Double, val low: Double, val high: Double, private val still: Boolean) { var lean by mutableDoubleStateOf(start); var goal by mutableStateOf<Double?>(null)
    fun to(x: Double) { val g = x.coerceIn(low, high); if (still) { lean = g; goal = null } else goal = g }
    fun by(x: Double) = to((goal ?: lean) + x)
    fun hold(x: Double) { goal = null; lean = x.coerceIn(low, high) }
    fun step(dt: Float) { goal?.let { g -> val d = g - lean; val s = 38.0 * dt; if (abs(d) <= s) { lean = g; goal = null } else lean += sign(d) * s } } }

/** The part of the plane the arms need, in cm from the left pin of the base. */
private val ROOM = Span(P(-9.9, -Spill.FLOOR), P(22.2, 13.6))
/** The plane of the arms on a scene [w] by [h] pixels: one scale, the base a little below the middle, the counter near the bottom. */
internal fun rigPlot(w: Float, h: Float, u: Float): Plot { val k = min(w / ROOM.w.toFloat(), (h - 34 * u) / ROOM.h.toFloat()); val table = h - min(h * 0.16f, 84 * u).coerceAtLeast(16 * u); val y = table - Spill.FLOOR.toFloat() * k; val x = w / 2 - 6f * k; val r = 1000f; val s = r / k.toDouble(); return Plot(Rect(x - r, y - r, x + r, y + r), Span(P(-s, -s), P(s, s))) }

/** The trunk with its two arms and the tray, to be pulled by the tray or an arm. [hole] moves with [onHole] when the pin is loose. [over] is drawn last. */
@Composable
internal fun BoxWithConstraintsScope.TrunkScene(rig: Rig, swing: Swing, spill: Spill?, still: Boolean, says: String, holes: IntRange? = null, onHole: ((Int) -> Unit)? = null, ghosts: List<Double> = emptyList(), faces: Boolean = false, active: Boolean = true, load: Load = Load.BEADS, whole: Double = 0.0, over: DrawScope.(Plot, Pins, Float, GeoSetter) -> Unit = { _, _, _, _ -> }) {
    val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { rigPlot(w, h, u) }; val set = rememberGeo(); val awake = rememberAwake(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); var grab by remember { mutableStateOf<Offset?>(null) }; var pinned by remember { mutableStateOf(false) }; val heard = remember { intArrayOf(0) }
    rememberFrames(awake = awake) { dt -> swing.step(dt); val p = rig.at(swing.lean); if (spill != null && p != null) { val was = spill.gone; if (still) { if (abs(p.tilt) >= Spill.SLIPS) spill.settle(p.tilt, p.b) } else repeat(2) { spill.step(dt / 2.0, p.tilt, p.b) }; if (spill.gone > was && heard[0]++ % 3 == 0) sounds.pop() } }
    LaunchedEffect(swing.goal, rig) { awake.stir() }
    val pins = rig.at(swing.lean) ?: return; val table = plot.at(P(0.0, -Spill.FLOOR)).y; Backdrop(w, h, rig.base, load) { stall(u, table); base(plot, rig.base, load, u) }
    Canvas(Modifier.fillMaxSize().testTag("trunk").wakes(awake).semantics { contentDescription = says }.finger(
        onDown = { at -> val p = rig.at(swing.lean); pinned = false; if (p == null || !active) return@finger false; val c = plot.at(p.c); val b = plot.at(p.b)
            if (onHole != null && near(at, c, 34 * u)) { pinned = true; return@finger true }
            val k = plot.scale; val d = (c - b) / (c - b).getDistance(); val hit = gapTo(at, b + d * (LEFT_END * k), b + d * (RIGHT_END * k)) < 44 * u || gapTo(at, plot.at(p.a), b) < 26 * u || gapTo(at, plot.at(p.d), c) < 26 * u; grab = if (hit && onHole == null) b - at else null; if (grab != null) swing.hold(swing.lean); grab != null || pinned },
        onMove = { at, _ -> if (pinned) { val p = rig.at(swing.lean); if (p != null) { val b = plot.at(p.b); val n = Math.round((at - b).getDistance() / plot.scale).toInt().coerceIn(holes ?: 8..13); if (n != Math.round(rig.hole).toInt()) { buzz(); onHole?.invoke(n) } } } else grab?.let { g -> var x = leanTo(plot.back(at + g)); if (whole > 0) { val r = Math.round(x / whole) * whole; if (r != swing.lean && r.coerceIn(swing.low, swing.high) != swing.lean) buzz(); x = r }; swing.hold(x) } },
        onUp = { _, _ -> grab = null; pinned = false })) { spill?.moves
        trunkAndTray(plot, rig, pins, spill, holes, ghosts, faces, u, load, stands = true); over(plot, pins, u, set) } }

/** The trunk or stand that never moves. */
internal fun DrawScope.base(plot: Plot, wide: Double, load: Load, u: Float) { val k = plot.scale; val floor = plot.at(P(0.0, -Spill.FLOOR)).y; val a = plot.at(P.O); val d = plot.at(P(wide, 0.0)); if (load == Load.BEADS) trunk(a, d, k, floor, u) else stand(a, d, k, floor, u) }

/** The trunk (unless it already [stands] there), its arms and its tray at rest at [pins], with pale copies of the tray where the arms leaned by [ghosts]. */
internal fun DrawScope.trunkAndTray(plot: Plot, rig: Rig, pins: Pins, spill: Spill?, holes: IntRange?, ghosts: List<Double>, faces: Boolean, u: Float, load: Load = Load.BEADS, stands: Boolean = false) { val k = plot.scale; val (a, b, c, d) = pins.all.map(plot::at)
    for (g in ghosts) rig.at(g)?.let { p -> val o = plot.at(p.b); if (!near(o, b, 0.2f * k)) { tray(o, p.tilt, k, LEFT_END, RIGHT_END, u, alpha = 0.34f); if (faces) { val m = o + ray(p.tilt) * (6 * k) + ray(p.tilt + 90) * (0.4f * k); arrowTo(m, m + ray(p.tilt + 90) * (2.6f * k), u, Hue.word.copy(alpha = 0.8f), 2.4f) } } }
    if (!stands) base(plot, rig.base, load, u); bar(a, b, 0.86f * k); bar(d, c, 0.86f * k)
    when (load) { Load.BEADS -> tray(b, pins.tilt, k, LEFT_END, RIGHT_END, u, holes) { if (spill != null) for (i in 0 until spill.n) if (!spill.left[i]) bead(Offset((spill.x[i] * k).toFloat(), (-spill.y[i] * k).toFloat()), (spill.r[i] * k).toFloat(), Hue.BEADS[spill.hue[i]], shade = false) }; else -> ride(load, b, c, k, u) }
    pin(a, 0.4f * k); pin(d, 0.4f * k); pin(b, 0.4f * k); pin(c, 0.4f * k)
    if (spill != null) for (i in 0 until spill.n) if (spill.left[i]) bead(plot.at(P(spill.x[i], spill.y[i])), (spill.r[i] * k).toFloat(), Hue.BEADS[spill.hue[i]]) }

/** A plain stand for whatever is not a trunk. */
private fun DrawScope.stand(a: Offset, d: Offset, k: Float, floor: Float, u: Float) { val l = a.x - 1.6f * k; val r = d.x + 1.6f * k; drawOval(Color(0xFF3A120A).copy(alpha = 0.28f), Offset(l - 6 * u, floor - 7 * u), Size(r - l + 12 * u, 15 * u)); drawPath(pathOf(listOf(Offset(a.x - 0.9f * k, a.y), Offset(d.x + 0.9f * k, a.y), Offset(r, floor), Offset(l, floor))), Hue.seaDark); drawPath(pathOf(listOf(Offset(a.x - 0.5f * k, a.y), Offset(d.x + 0.5f * k, a.y), Offset(r - 0.9f * k, floor - 0.8f * k), Offset(l + 0.9f * k, floor - 0.8f * k))), Hue.sea)
    drawLine(Hue.brassDark, a, d, 0.8f * k, StrokeCapRound); drawLine(Hue.brass, a, d, 0.56f * k, StrokeCapRound) }
/** Other things that ride on two arms: a lamp, a microphone, a wiper blade, a shelf of books. */
internal fun DrawScope.ride(load: Load, b: Offset, c: Offset, k: Float, u: Float) { val d = (c - b) / (c - b).getDistance(); val n = Offset(d.y, -d.x)
    when (load) { Load.LAMP -> { val s = c + d * (1.6f * k); val low = -n; drawPath(pathOf(listOf(s + low * k - d * (0.8f * k), s + low * k + d * (0.8f * k), s + low * (7 * k) + d * (3.4f * k), s + low * (7 * k) - d * (3.4f * k))), Hue.marigold.copy(alpha = 0.28f)); bar(b, s, 0.7f * k); drawPath(pathOf(listOf(s + n * (0.5f * k) - d * (0.6f * k), s + n * (0.5f * k) + d * (0.6f * k), s + low * (1.5f * k) + d * (1.9f * k), s + low * (1.5f * k) - d * (1.9f * k))), Hue.bad); drawCircle(Hue.marigold, 0.7f * k, s + low * (1.6f * k)) }
        Load.MIC -> { val s = c + d * (1.2f * k); bar(b, s, 0.7f * k); val top = s + n * (0.5f * k); drawLine(Hue.ink, top, top + n * (1.4f * k), 1.0f * k, StrokeCapRound); drawCircle(Color(0xFFC9D0E4), 1.15f * k, top + n * (2.4f * k)); for (i in -1..1) drawLine(Hue.pale, top + n * (2.4f * k) + d * (i * 0.6f * k) - n * (0.9f * k), top + n * (2.4f * k) + d * (i * 0.6f * k) + n * (0.9f * k), 1.4f * u) }
        Load.WIPER -> { bar(b, c, 0.7f * k); drawLine(Hue.ink, b - d * (2.0f * k) + n * (0.55f * k), c + d * (2.0f * k) + n * (0.55f * k), 0.55f * k, StrokeCapRound) }
        else -> { drawLine(Hue.woodDark, b - d * (0.9f * k), c + d * (0.9f * k), 0.9f * k, StrokeCapRound); val tall = listOf(2.3f, 2.9f, 2.0f, 2.6f, 2.2f); for (i in 0..4) { val x = b + d * ((1.6f + i * 1.15f) * k) + n * (0.45f * k); drawPath(pathOf(listOf(x, x + d * (0.95f * k), x + d * (0.95f * k) + n * (tall[i] * k), x + n * (tall[i] * k))), Hue.BEADS[i]) }; drawCircle(Hue.sea, 0.95f * k, c - d * (1.6f * k) + n * (1.35f * k)) } } }
private val StrokeCapRound = androidx.compose.ui.graphics.StrokeCap.Round
