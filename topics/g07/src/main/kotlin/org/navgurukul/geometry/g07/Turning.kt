package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sign

/** A cut-out over its own hole. It turns with the finger, can be turned over, and drops in when it fits. Each new drop inks a notch. */
internal class Turning(val cut: Cutout) {
    private val fitsUp = cut.fits(false); private val fitsDown = cut.fits(true); private val back = cut.turnedOver()
    /** The corner with the dot: one far out, where it is seen best. */
    val mark = cut.ps.indices.first { cut.ps[it] far cut.middle > 0.98 * cut.reach }
    var over by mutableStateOf(false); private set
    /** Degrees it lies turned now. While it is in its hole this is exactly a fit. */
    var deg by mutableDoubleStateOf(0.0); private set
    private var free = 0.0; private var low = 0.0; private var high = 0.0; private var start = 0.0
    val fits get() = if (over) fitsDown else fitsUp
    /** Which fits were found, in the order they were inked. */
    val ups = mutableStateListOf(0); val downs = mutableStateListOf<Int>()
    val inked get() = if (over) downs else ups
    /** Known once it went all the way round on that side. */
    var upKnown by mutableStateOf(false); private set; var downKnown by mutableStateOf(false); private set
    private fun fitNear(d: Double, by: Double) = fits.indices.firstOrNull { i -> val g = norm(d - fits[i]); g <= by || g >= 360 - by }
    val inHole: Boolean get() = fitNear(deg, 0.01) != null
    /** Turns it; true when it has just dropped in. */
    fun turn(by: Double): Boolean { var fell = false; var left = by; while (abs(left) > 1e-9) { val s = left.coerceIn(-2.0, 2.0); left -= s; free += s; low = minOf(low, free); high = maxOf(high, free)
            val f = fitNear(free, CATCH); val was = inHole; if (f != null) { deg = fits[f] + 360 * floor((free - fits[f]) / 360 + 0.5); if (!was) fell = true; if (f !in inked) inked += f } else deg = free
            if (high - low >= 360 - CATCH) { if (over) downKnown = true else upKnown = true } }
        return fell }
    /** Over on an upright line, as the eye sees it. */
    fun turnOver() { over = !over; free = -deg; deg = free; low = free; high = free; start = free; fitNear(free, CATCH)?.let { turn(1e-6) } }
    fun home() { over = false; free = 0.0; deg = 0.0; low = 0.0; high = 0.0; start = 0.0 }
    /** To the next 15°, or to a fit on the way. */
    fun step(way: Int): Double { val here = deg; var stop = if (way > 0) (floor(here / 15 + 1e-6) + 1) * 15 else (ceil(here / 15 - 1e-6) - 1) * 15; if (abs(stop - here) < CATCH + 1) stop += 15 * way // or it would fall back into the hole
        val fit = fits.map { f -> val k = norm(f - here); if (way > 0) (if (k < 0.5) 360.0 else k) else (norm(here - f).let { if (it < 0.5) -360.0 else -it }) }.filter { abs(it) < abs(stop - here) }.minByOrNull { abs(it) }; return fit ?: (stop - here) }
    /** How far on to the next place where it drops in, and no further. */
    fun toFit(): Double = fits.map { norm(it - deg) }.filter { it > 0.5 }.minOrNull() ?: 360.0
    /** On from here until it has been all the way round, the shorter way, and lies just as it did at the start. */
    fun round(): Double { val on = start + 360 - deg; return if (high - low >= 360 - CATCH) 360.0 else if (deg >= start) on else on - 720 }
    /** Lets the finger's own count catch up with what is shown, before a step by button. */
    fun settle() { free = deg }
    /** Where the corners are now, [f] of the way through being turned over. */
    fun shape(f: Float = 0f): List<P> { val m = cut.middle; val k = cos(PI * f); return (if (over) back else cut.ps).map { p -> spin(p, m, deg).let { q -> if (f > 0) P(m.x + (q.x - m.x) * k, q.y) else q } } }
    fun markAt(i: Int): Double { val p = (if (over) back else cut.ps)[mark]; return (spin(p, cut.middle, fits[i]) - cut.middle).dir }
    companion object { const val CATCH = 4.5 }
}

/** Runs a [Turning]: by finger, by steps, once round, over. */
internal class Hand7(val t: Turning, private val launch: (suspend () -> Unit) -> Job, private val still: Boolean, private val fell: () -> Unit) { val flip = Animatable(0f); private var job: Job? = null; var busy by mutableStateOf(false); private set
    fun finger(by: Double) { if (busy && flip.value > 0) return; if (busy) stop(); if (t.turn(by)) fell() }
    fun stop() { job?.cancel(); busy = false }
    fun by(total: Double, ms: Int) { if (busy) return; t.settle(); if (still) { if (t.turn(total)) fell(); return }; busy = true; job = launch { try { var done = 0f; val a = Animatable(0f); a.animateTo(total.toFloat(), tween(ms, easing = LinearEasing)) { val d = value - done; done = value; if (t.turn(d.toDouble())) fell() } } finally { busy = false } } }
    fun over(after: () -> Unit = {}) { if (busy) return; if (still) { t.turnOver(); after(); return }; busy = true; job = launch { try { flip.snapTo(0f); flip.animateTo(1f, tween(520)); t.turnOver(); flip.snapTo(0f); after() } finally { busy = false } } }
}
@Composable internal fun rememberHand(t: Turning): Hand7 { val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); return remember(t) { Hand7(t, { b -> scope.launch { b() } }, still) { sound.thud(); buzz() } } }

/** The sheet with the hole and the paper turning over it. Notches are inked where the marked corner stood when it dropped. */
@Composable internal fun HoleBench(h: Hand7, modifier: Modifier = Modifier, ring: Boolean = true, active: Boolean = true) { val t = h.t; val pens = rememberPens(); val set = rememberGeo(); var box by remember { mutableStateOf(IntSize.Zero) }; val dp = LocalDensity.current.density
    val lift by animateFloatAsState(if (t.inHole && h.flip.value == 0f) 0f else 1f, tween(130), label = "lift")
    fun plot(s: Size) = roundPlot(t.cut, s, (if (ring) 52 else 30) * dp)
    fun dir(at: Offset): Double? { val s = Size(box.width.toFloat(), box.height.toFloat()); val c = plot(s).at(t.cut.middle); val d = at - c; return if (d.getDistance() < 14 * dp) null else -kotlin.math.atan2(d.y, d.x) * 180 / PI }
    var last by remember { mutableStateOf<Double?>(null) }
    Canvas(modifier.onSizeChanged { box = it }.testTag("hole").semantics { contentDescription = (if (t.over) "Orange side up. " else "Blue side up. ") + (if (t.inHole) "The paper is in its hole. " else "The paper does not fit here. ") + "${t.inked.size} ${if (t.inked.size == 1) "notch" else "notches"}" }
        .finger(onDown = { at -> last = dir(at); active && last != null }, onMove = move@{ at, _ -> if (!active) return@move; val d = dir(at); val l = last; if (d != null && l != null) { val by = norm(d - l).let { if (it > 180) it - 360 else it }; h.finger(by) }; if (d != null) last = d })) {
        bench(); val p = plot(size); val c = p.at(t.cut.middle); val r = p.px(t.cut.reach) + 9 * density; val tone = if (t.over) Cut.orangeDeep else Cut.blueDeep
        with(pens) { hole(p, t.cut.ps)
            if (ring) { drawCircle(Cut.pencil.copy(alpha = 0.35f), r, c, style = Stroke(1.2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * density, 5 * density))))
                t.inked.forEachIndexed { i, f -> val a = t.markAt(f) * PI / 180; val u = Offset(cos(a).toFloat(), -kotlin.math.sin(a).toFloat()); drawLine(tone, c + u * (r - 6 * density), c + u * (r + 7 * density), 4 * density, StrokeCap.Round); geo(set, "${i + 1}", c + u * (r + 18 * density), display(17.sp, tone)) } }
            val f = h.flip.value; val shown = t.shape(f); val orange = t.over != (f > 0.5f); paper(p, shown, over = orange, lift = 7f * lift)
            val m = along(shown[t.mark], t.cut.middle.let { P(it.x, it.y) }, 0.2); val o = p.at(m) + Offset(-1.4f, -2.4f) * lift * density; drawCircle(Color.White, 5.5f * density, o); drawCircle(Ella.ink, 3.6f * density, o) } } }

/** Turn left, once round, turn right: the same by taps. */
@Composable internal fun TurnKeys(h: Hand7, round: String = "Once round", go: () -> Unit = { h.t.round().let { h.by(it, (3200 * abs(it) / 360).toInt()) } }) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
    RoundKey("turn left", onTap = { h.by(h.t.apply { settle() }.step(1), 160) }) { turnArrow(Cut.glow, false) }
    QuietButton(round, go)
    RoundKey("turn right", onTap = { h.by(h.t.apply { settle() }.step(-1), 160) }) { turnArrow(Cut.glow, true) } }

/** What has been found out about a paper: so many ways with blue up, so many with orange up. */
@Composable internal fun Card7(up: Int?, down: Int?, modifier: Modifier = Modifier) { val set = rememberGeo(); val pens = rememberPens()
    fun said(v: Int?) = v?.toString() ?: "not known yet"
    Canvas(modifier.semantics { contentDescription = "Blue up: ${said(up)}. Orange up: ${said(down)}." }) { val w = size.width / 2; val chip = listOf(P(0, 0), P(1.5, 0), P(1.9, 1), P(.4, 1))
        for (i in 0..1) { val v = if (i == 0) up else down; val x = w * i + w / 2; val r = androidx.compose.ui.geometry.Rect(w * i + 4 * density, 2 * density, w * (i + 1) - 4 * density, size.height - 2 * density); drawRoundRect(Color.White, r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(12 * density)); drawRoundRect(Ella.edge, r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(12 * density), style = Stroke(1.2f * density))
            with(pens) { paper(org.navgurukul.geometry.kit.geo.Plot.fit(chip, Size(34 * density, 20 * density), 0f).let { q -> org.navgurukul.geometry.kit.geo.Plot(q.rect.translate(Offset(r.left + 12 * density, r.center.y - 10 * density)), q.bounds) }, chip, over = i == 1) }
            geo(set, if (i == 0) "up" else "down", Offset(x + 2 * density, r.center.y), org.navgurukul.geometry.kit.sans(16.sp, Ella.ink, androidx.compose.ui.text.font.FontWeight.SemiBold)); geo(set, v?.toString() ?: "?", Offset(r.right - 22 * density, r.center.y + 2 * density), display(25.sp, if (v == null) Ella.muted else if (i == 0) Cut.blueDeep else Cut.orangeDeep)) } } }
