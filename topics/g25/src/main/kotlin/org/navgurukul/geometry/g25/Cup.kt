package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sin

// Tea on wheels. The learner drills the axle hole, bets, and pushes; the axle draws its own line on the wall behind.

/** A wheel to try. [size] is half its longest width in cm. */
internal enum class Trial(val kind: Kind, val squash: Double, val size: Double) { ROUND(Kind.CIRCLE, 1.0, 20.0), OVAL(Kind.OVAL, 0.85, 20.0), SOFT(Kind.SOFT3, 1.0, 20.0)
    ; val ps: List<P> by lazy { Loops.of(kind, squash).map { it * size } }
    /** The hole that rides most level, and how much it still bobs. */
    val best: Pair<P, Double> by lazy { Loops.best(ps) } }
/** How far a cup rises and falls when the rim lies [near] to [far] from the hole: the difference of the two numbers that stand beside the wheel. */
internal fun bobs(near: Double, far: Double) = if (far - near < 1) nice(far - near) else "${far.roundToLong() - near.roundToLong()}"
/** Tea stays in while the cup rises and falls by no more than this, in cm. */
internal const val SPILL = 1.0

@Composable
internal fun CupWay(stage: Stage) { val plan = remember { if (stage.depth <= 2) listOf(Trial.ROUND, Trial.OVAL) else listOf(Trial.SOFT, Trial.ROUND) }; var at by remember { mutableIntStateOf(0) }
    if (at < plan.size) androidx.compose.runtime.key(at) { CupTrial(stage, plan[at], first = at == 0) { at++ } }
    else { val q = remember { Make.of(stage.rng, Make.RING, stage.world, stage.level()) }
        AskView(stage, q) { stage.done(if (Trial.SOFT in plan) Keepsake("Being as wide every way does not make a circle. A circle has one spot as far from every place on its rim.", "", "The soft triangle was 40 cm wide every way, and the cup still rose and fell ${nice(Trial.SOFT.best.second, 0)} cm.") else Keepsake("Only a circle rides level: its centre is as far from every place on the rim.", "", "On the round wheel the cup stayed level. The oval could do no better than ${nice(Trial.OVAL.best.second, 0)} cm up and down.")) } } }

private enum class Go25 { BET, DRILL, RUN, DONE }
@Composable
private fun CupTrial(stage: Stage, trial: Trial, first: Boolean, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val odd = trial != Trial.ROUND
    var phase by remember { mutableStateOf(if (odd) Go25.BET else Go25.DRILL) }; var hole by remember { mutableStateOf(when (trial) { Trial.ROUND -> P(-5, 6); Trial.OVAL -> P(6, -3); Trial.SOFT -> P(-4, 5) }) }; var free by remember { mutableStateOf(hole) }; var moved by remember { mutableStateOf(false) }; var pushes by remember { mutableIntStateOf(0) }; var bobbed by remember { mutableStateOf(0.0) }
    val ride = remember(pushes) { Roller(trial.ps, hole) }; val run by rememberRun(pushes.takeIf { it > 0 && phase == Go25.RUN || it > 0 && phase == Go25.DONE }, stage.still, 3000); val over = phase == Go25.RUN && run >= 1f
    val q = remember { Make.scene(Make.RING, if (trial == Trial.SOFT) 0.4 else 0.25, "none", if (trial == Trial.OVAL) mapOf(Bug.OVAL to "some") else emptyMap()) }; val inner = remember { trial.ps.map { it * 0.86 } }; val near = remember(hole) { trial.ps.minOf { it far hole } }; val far = remember(hole) { trial.ps.maxOf { it far hole } }; val bob = bobs(near, far)
    LaunchedEffect(Unit) { stage.asked() }
    fun bet(some: Boolean) { val given = if (some) "some" else "none"; stage.answered(q, given, guess = 0.5, stage = 2); phase = Go25.DRILL }
    /** A finger cannot set a hole to the millimetre, so within [slip] cm of the best place it slips in there. */
    fun drill(p: P, slip: Double) { if (holds(inner, p)) { free = p; hole = if (p far trial.best.first < slip) trial.best.first else p; moved = true } }
    fun push() { pushes++; bobbed = far - near; phase = Go25.RUN }
    val level = bobbed <= SPILL
    LaunchedEffect(over) { if (over) { if (level) sound.good() else sound.thud(); if (level) phase = Go25.DONE } }
    val words = when { phase == Go25.BET -> if (trial == Trial.OVAL) "This wheel is smooth too. Will 'some' hole keep the tea in?" else "It is '40 cm' wide however it turns. Can 'some' hole keep the tea in?"
        phase == Go25.DRILL -> if (pushes == 0) (if (odd) "Move the axle hole to the 'best' place. Then push." else "The axle carries a full cup. Move its hole so that 'no tea' spills.") else if (far - near < 1) "The rim is '${nice(near, 0)} cm' from the hole, all 'round'. Push it." else "The rim is '${nice(near, 0)} cm' from the hole here, and '${nice(far, 0)} cm' there."
        phase == Go25.RUN && !over -> "Off it goes…"
        phase == Go25.RUN -> "The cup rose and fell '$bob cm'. Tea on the floor!"
        trial == Trial.ROUND -> "Level all the way: every place on the rim is as 'far' from this hole."
        else -> "No hole can. The best there is still rises and falls '${nice(trial.best.second, 0)} cm'." }
    Place(words, Grounds.stall, high = 130, pad = { when {
        phase == Go25.BET -> Reach { Pick("Some hole will") { bet(true) }; Pick("No hole will") { bet(false) } }
        phase == Go25.DRILL -> { Reach { for ((n, by) in WAYS) Pick(n, says = "Hole 1 cm ${n.lowercase()}") { drill(hole + by, 0.71) } }; Go("Push", moved) { push() } }
        phase == Go25.RUN && over -> Reach { Pick("Move the hole") { phase = Go25.DRILL }; if (odd) Go("No hole can") { phase = Go25.DONE; hole = trial.best.first; pushes++; bobbed = trial.best.second } }
        phase == Go25.DONE -> Go("Go on", !odd || run >= 1f, onDone) } }) {
        val size = constraints.box(); val rolling = phase == Go25.RUN || phase == Go25.DONE; val path = remember { Path() }; val trail = remember { Path() }
        // One turn fits across the wall behind, so the whole line of the axle can be seen.
        val turns = 1.0; val u = min(size.width / 118f, size.height / 88f); val floor = size.height * 0.86f
        // The cup stays clear of the shelf, or on a short phone of the awning.
        val near25 = min(u * 1.7f, (floor - (if (floor > 420 * k.d) 124 else 38) * k.d) / 62f)
        Canvas(Modifier.fillMaxSize().testTag("cart").semantics { contentDescription = if (rolling) "The cart has rolled. The line of the axle rises and falls $bob centimetres" else "A wheel. The nearest place on its rim is ${nice(near, 0)} centimetres from the hole, the furthest ${nice(far, 0)}" }.fingerFor(phase, onDown = { free = hole; phase == Go25.DRILL }, onMove = { _, by -> if (phase == Go25.DRILL) drill(free + P(by.x / near25.toDouble(), -by.y / near25.toDouble()), 1.2) })) {
            stall(k, floor)
            if (!rolling) { val z = near25; val c = Offset(size.width * 0.5f, floor - z * -trial.ps.minOf { it.y }.toFloat()); val v = V(c, z); path.lay(v, trial.ps); tyre(k, path, z); val h = v.at(hole)
                if (pushes > 0 && far - near < 1) { for (i in 0 until 6) drawLine(Hue.spoke, h, h.toward(i * 60.0 + 20, near.toFloat() * z), 3 * k.d, StrokeCap.Round); tag(k, nice(near, 0), h.toward(20.0, near.toFloat() * z * 0.6f), Hue.spoke, 14f) }
                else if (pushes > 0) { val a = trial.ps.minBy { it far hole }; val b = trial.ps.maxBy { it far hole }; drawLine(Hue.rim, h, v.at(a), 3.4f * k.d, StrokeCap.Round); drawLine(Hue.spoke, h, v.at(b), 3.4f * k.d, StrokeCap.Round); tag(k, "${nice(near, 0)}", mix(h, v.at(a), 0.6f), Hue.rim, 14f); tag(k, "${nice(far, 0)}", mix(h, v.at(b), 0.6f), Hue.spoke, 14f) }
                axle(k, h, 3.2f * z, z, 0f, held = phase == Go25.DRILL, post = 27f, floor = floor)
                if (trial == Trial.SOFT && phase == Go25.BET) { val y = floor - 40 * z; drawLine(Hue.across, Offset(c.x - 26 * z, y), Offset(c.x + 26 * z, y), 3 * k.d, StrokeCap.Round); span(k, Offset(c.x + 24.5f * z, y), Offset(c.x + 24.5f * z, floor), Hue.across); tag(k, "40 cm", Offset(c.x + 24.5f * z, floor - 12 * z), Hue.across, 14f) } }
            else { val z = min(u, size.width / (turns * ride.rim + 60).toFloat()); val deg = 360 * turns * ease(run); val x0 = 29 * z; val x = x0 + ride.along(deg).toFloat() * z; val high = ride.high(deg).toFloat() * z; val c = Offset(x, floor - high)
                // The line that the axle leaves on the wall, beside a level one.
                val y0 = floor - ride.high(0.0).toFloat() * z; drawLine(Color.White, Offset(0f, floor - ((ride.top + ride.low) / 2).toFloat() * z), Offset(size.width, floor - ((ride.top + ride.low) / 2).toFloat() * z), 2 * k.d); trail.rewind(); trail.moveTo(x0, y0); var d = 0.0
                while (d < deg) { d = min(d + 4, deg); trail.lineTo(x0 + ride.along(d).toFloat() * z, floor - ride.high(d).toFloat() * z) }
                withTransform({ translate(c.x, c.y); rotate(deg.toFloat(), Offset.Zero) }) { path.lay(V(Offset((-ride.hole.x * z).toFloat(), (ride.hole.y * z).toFloat()), z), ride.ps); tyre(k, path, z) }
                drawPath(trail, Hue.spoke, style = k.pen(3.2f))
                if (trial == Trial.SOFT) { val y = floor - 40 * z; drawRoundRect(Hue.wood, Offset(maxOf(0f, x - 34 * z), y - 2.6f * z), Size(min(68 * z, size.width), 2.6f * z), CornerRadius(z)) }
                val spill = if (bobbed > SPILL) part(run, 0.12f, 1f) else 0f; axle(k, c, 2.6f * z, z, if (run < 1f) sin(run * 40) * min(1.0, bobbed / 5).toFloat() else 0f, spilt = spill, post = 34f, floor = floor)
                if (run >= 1f) { val a = floor - ride.top.toFloat() * z; val b = floor - ride.low.toFloat() * z; if (bobbed > 0.4) { val xx = 12 * k.d; drawLine(Hue.rim, Offset(xx, a), Offset(xx, b), 3 * k.d, StrokeCap.Round); tag(k, "$bob cm", Offset(xx, a - 15 * k.d), Hue.rim, 14f) } else tag(k, "level: ${nice(ride.top)} cm", Offset(size.width * 0.3f, a - 18 * k.d), Hue.spoke, 14f)
                    if (trial == Trial.SOFT) tag(k, "The plank on top stays level", Offset(size.width / 2, floor - 40 * z - 62 * k.d), Hue.across, 13f) } } } } }
private val WAYS = listOf("Left" to P(-1, 0), "Right" to P(1, 0), "Up" to P(0, 1), "Down" to P(0, -1))

/** A tea stall: tiles, a striped awning, and a shelf of tins and cups. */
private fun DrawScope.stall(k: Kit25, floor: Float) { val s = 46 * k.d; var y = floor - s; while (y > -s) { drawLine(Color(0xFFC4E5DE), Offset(0f, y), Offset(size.width, y), 1.5f * k.d); y -= s }; var x = s / 2; while (x < size.width) { drawLine(Color(0xFFC4E5DE), Offset(x, 0f), Offset(x, floor), 1.5f * k.d); x += s }
    if (floor > 300 * k.d) { val w = size.width / 9; for (i in 0 until 9) { val c = if (i % 2 == 0) Color(0xFFD9503F) else Color(0xFFFFF3E0); drawRect(c, Offset(i * w, 0f), Size(w + 1, 20 * k.d)); drawCircle(c, w / 2, Offset((i + 0.5f) * w, 20 * k.d)) } }
    if (floor > 420 * k.d) { val b = 108 * k.d; drawRoundRect(Hue.wood, Offset(size.width * 0.08f, b), Size(size.width * 0.84f, 7 * k.d), CornerRadius(3 * k.d)); val tins = listOf(Color(0xFF3E8E7E), Color(0xFFE8A21C), Color(0xFFB3125E), Color(0xFF5E86D8)); for (i in 0..3) { val l = size.width * (0.13f + i * 0.11f); val h = (34 + (i * 7) % 12) * k.d; drawRoundRect(tins[i], Offset(l, b - h), Size(30 * k.d, h), CornerRadius(4 * k.d)); drawRect(Color.White.copy(alpha = 0.75f), Offset(l, b - h * 0.68f), Size(30 * k.d, h * 0.3f)) }
        for (i in 0..3) { val l = size.width * (0.62f + i * 0.075f); drawRoundRect(Color.White, Offset(l, b - 20 * k.d), Size(18 * k.d, 20 * k.d), CornerRadius(4 * k.d)); drawRect(Color(0xFFC9423A), Offset(l, b - 14 * k.d), Size(18 * k.d, 3 * k.d)) } }
    drawRect(Color(0xFFB9724A), Offset(0f, floor), Size(size.width, size.height - floor)); drawRect(Color(0xFF8C4F30), Offset(0f, floor), Size(size.width, 4 * k.d)); x = 0f; while (x < size.width) { drawLine(Color(0xFFA2613C), Offset(x + 14 * k.d, floor + 4 * k.d), Offset(x, size.height), 2 * k.d); x += 58 * k.d } }
private fun DrawScope.tyre(k: Kit25, path: Path, z: Float) { drawPath(path, Color(0xFFF3C169)); drawPath(path, Color(0xFFE0A540), style = k.pen(9 * z / k.d / 1.6f)); drawPath(path, Color(0xFF4A3330), style = k.pen((3.4f * z / k.d).coerceAtLeast(3f))) }
/** The axle, the post it carries, and a cup of tea on a small tray. [post] is how far above the axle the tray is, in cm. */
private fun DrawScope.axle(k: Kit25, c: Offset, r: Float, z: Float, slosh: Float, held: Boolean = false, spilt: Float = 0f, post: Float = 0f, floor: Float = 0f) {
    if (post > 0) { val top = c - Offset(0f, post * z); drawLine(Color(0xFF7F8C96), c, top, 1.9f * z, StrokeCap.Round); drawRoundRect(Color(0xFF5E6B75), top - Offset(9 * z, 1.2f * z), Size(18 * z, 2.2f * z), CornerRadius(z)); val w = 5.6f * z; val h = 8.5f * z; val b = top.y - 1.2f * z
        val p = k.path; p.rewind(); p.moveTo(top.x - w, b - h); p.lineTo(top.x + w, b - h); p.lineTo(top.x + w * 0.72f, b); p.lineTo(top.x - w * 0.72f, b); p.close(); drawPath(p, Color.White); drawPath(p, Color(0xFFC9423A), style = k.pen(1.8f)); val left = h * (0.12f + 0.55f * spilt)
        p.rewind(); p.moveTo(top.x - w * 0.9f, b - h + left + slosh * 2 * z); p.lineTo(top.x + w * 0.9f, b - h + left - slosh * 2 * z); p.lineTo(top.x + w * 0.70f, b - 0.6f * z); p.lineTo(top.x - w * 0.70f, b - 0.6f * z); p.close(); drawPath(p, Color(0xFFB5692C))
        if (spilt > 0f) for (i in 0 until 7) { val q = (spilt * 3.1f + i / 7f) % 1f; if (spilt < 1f) drawCircle(Color(0xFFB5692C), (1.0f - 0.4f * q) * z, Offset(top.x + (if (i % 2 == 0) -1 else 1) * (w + (3 + i) * z * q), b - h + (floor - b + h) * q * q)) else drawOval(Color(0xFF8A4A1C), Offset(top.x - (24 - i * 7) * z, floor + (2 + i % 3) * z), Size(7 * z, 1.8f * z)) } }
    if (held) drawCircle(Hue.go.copy(alpha = 0.22f), r + 12 * k.d, c); drawCircle(Color.White, r + 2.5f * k.d, c); drawCircle(if (held) Hue.go else Color(0xFF4A3330), r, c); drawCircle(Color.White, r * 0.34f, c) }
