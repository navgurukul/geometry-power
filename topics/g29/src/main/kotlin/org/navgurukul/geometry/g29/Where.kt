package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// Way 6. A dot outside a wheel, on a drawing board. By eye a line nearly touches; the square corner says exactly where.

private enum class W { TRY, LENS, TRACE, RING, CROSS, LINES }

@Composable
internal fun WhereWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { if (stage.knows("g22")) Make.far(stage.rng, stage.world, false, false, false) else Make.square(stage.rng, Task.Part.PAIR, stage.depth >= 4, stage.world) }; AskView(stage, q) { stage.done(Keep.where(stage.depth)) } } else Board(stage) { ask = true } }

@Composable
private fun Board(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still
    val steps = remember { if (stage.depth <= 3) listOf(W.TRY, W.LENS, W.RING, W.CROSS, W.LINES) else listOf(W.TRACE, W.RING, W.CROSS, W.LINES) }; var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]
    val look = remember { stage.pose() }; val dist = remember { 2.05 + stage.rng.nextInt(5) * 0.08 }; val turn = remember { val a = stage.rng.nextInt(4) * 90.0; a + if (look.tilt < 0.2) 0.0 else (stage.rng.nextInt(9) - 4) * 10.0 }; val half = acos(1 / dist) * 180 / PI; val lean = 90 - half
    val x = P(dist, 0.0); val side = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    var swing by remember { mutableDoubleStateOf(lean + 14) }; var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var mid by remember { mutableDoubleStateOf(0.45) }; var fits by remember { mutableStateOf(false) }; var hits by remember { mutableStateOf(setOf<Int>()) }; var note by remember { mutableStateOf<String?>(null) }
    var at by remember { mutableDoubleStateOf(100.0) }; var trail by remember { mutableStateOf(listOf<Double>()) }; var sweep by remember { mutableDoubleStateOf(0.0) }
    val run by rememberRun(nth.takeIf { step == W.LINES || step == W.LENS }, still, 1100); val time by rememberFrames(!still, awake) { }
    // How far the learner's line passes from the middle, in spokes of 5 cm.
    val pass = dist * sin(swing * PI / 180); val off = abs(pass - 1) * 5; val just = off < 0.004
    val ended = when (step) { W.TRY -> moved; W.LENS -> run >= 1f; W.TRACE -> sweep > 150; W.RING -> fits; W.CROSS -> hits.size == 2; W.LINES -> run >= 1f }
    fun next() { note = null; if (step == W.TRY) stage.estimated(Sense.ANGLE, swing, lean); if (nth == steps.lastIndex) onDone() else nth++ }
    fun slide(m: Double) { if (fits) return; val was = mid - dist / 2; mid = m.coerceIn(0.2, dist - 0.2); if (abs(mid - dist / 2) < 0.03 || was * (mid - dist / 2) < 0) { mid = dist / 2; fits = true; buzz(); sound.good() } }
    fun trace(a: Double) { if (a in 14.0..346.0 && abs(a - 180) > 9) { sweep += abs(swing(at, a)); at = a; trail = (trail + a).takeLast(400) } }
    fun tap(i: Int) { if (i !in hits) { hits = hits + i; note = null; if (hits.size == 2) sound.good() else sound.pop() } }
    val words = note ?: when (step) {
        W.TRY -> if (!moved) "A line from X should just 'touch' the wheel. 'Swing' it there by eye." else "Happy with it? The 'lens' will tell."
        W.LENS -> if (!ended) "Closer…" else if (just) "It touches! But was that luck? There is a way to 'know' the place." else if (pass < 1) "It cuts, ${nice(off, 2)} cm too deep. The eye is not enough: where 'exactly'?" else "A gap of ${nice(off, 2)} cm. The eye is not enough: where 'exactly'?"
        W.TRACE -> if (!ended) (if (sweep < 5) "We want a q'square corner' with its arms on O and X. 'Slide' the paper." else "It leaves a trail. Go 'on'.") else "All the square corners lie on 'one ring'. Now find its middle."
        W.RING -> if (!fits) (if (stage.depth <= 3) (if (mid == 0.45) "Where are the q'square' corners on O and X? On a 'ring'. 'Slide' its middle." else "The ring must meet O 'and' X.") else "'Slide' the ring's middle until the ring lies on your trail.") else "Its middle is halfway: O and X are the 'ends' across it."
        W.CROSS -> if (!ended) (if (hits.isEmpty()) "Which places are on the wheel 'and' have a square corner? 'Tap' them." else "Yes! There is 'one more'.") else "'Two' places, one on each side."
        W.LINES -> if (!ended) "Now draw…" else "Both lines just 'touch', exactly. And p'XA' and p'XB' are equally long." }
    Place(words, { Blue() }, light = true, high = 134, pad = { when (step) {
        W.TRY -> { Reach { Pick("", says = "Swing the line a little, anticlockwise", icon = spinIcon(1)) { swing = (swing + 2 * -side).coerceIn(2.0, lean + 24); moved = true }; Pick("", says = "Swing the line a little, clockwise", icon = spinIcon(-1)) { swing = (swing - 2 * -side).coerceIn(2.0, lean + 24); moved = true } }; Go("Take the lens", ended) { next() } }
        W.TRACE -> { if (!ended) Pick("Slide it on") { trace((at + 26).let { if (it > 340) 20.0 else if (abs(it - 180) <= 9) 190.0 else it }) } else Reach { Sum("∠OPX = 90°", 19, true) }; Go("Go on", ended) { next() } }
        W.RING -> { if (!fits) Reach { Pick("←", says = "Slide the middle left") { slide(mid + 0.1 * leftward(turn)) }; Pick("→", says = "Slide the middle right") { slide(mid - 0.1 * leftward(turn)) } } else Reach { Sum("OM = MX", 19, true) }; Go("Go on", ended) { next() } }
        W.LINES -> { if (ended) Reach { Sum("OA ⟂ XA", 18, true); Sum("XA = XB", 18, true) }; Go("Go on", ended) { next() } }
        else -> Go("Go on", ended) { next() } } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(List(24) { P.polar(1.0, it * 15.0) } + List(24) { P(dist / 2, 0.0) + P.polar(dist / 2, it * 15.0) } + x, size, 34 * d, turn) }; val o = v.at(P.O); val xx = v.at(x); val u = v.u; val m = v.at(P(mid, 0.0))
        val touch = { i: Int -> P.polar(1.0, half * i) }; val far = { a: Double -> x + P.polar(dist + 0.75, 180 - a * side) }; val grip = v.at(x + P.polar(dist * 0.42, 180 - swing * side)); val p = P(dist / 2, 0.0) + P.polar(dist / 2, at)
        Canvas(Modifier.fillMaxSize().testTag("board").wakes(awake).semantics { contentDescription = when (step) { W.TRY, W.LENS -> "A wheel with middle O and a dot X outside. The line from X is ${nice(swing)} degrees from the way to O"; W.TRACE -> "A square corner whose edges lie on O and X. It has left a trail"; W.RING -> "A ring that starts at O. ${if (fits) "It meets X" else if (mid < dist / 2) "It ends before X" else "It ends past X"}"; else -> "The wheel, and the ring from O to X. ${hits.size} meeting places found" } }
            .fingerFor(step, onDown = { q -> when (step) { W.TRY -> { held = near(q, grip, 70 * d) || (v.back(q) - x).len > 0.3 && near(q, grip, 130 * d); held }; W.TRACE -> near(q, v.at(p), 64 * d); W.RING -> { held = !fits && near(q, m, 60 * d); held }; W.CROSS -> !ended; else -> false } },
                onMove = { q, _ -> val b = v.back(q); when (step) { W.TRY -> { val a = swing(180.0, (b - x).dir) * -side; swing = (Math.round(a * 4) / 4.0).coerceIn(2.0, lean + 24); moved = true }; W.TRACE -> if (!ended) trace((b - P(dist / 2, 0.0)).dir); W.RING -> slide(b.x); else -> Unit } },
                onUp = { q, _ -> held = false; if (step == W.CROSS && !ended) { val i = listOf(1, -1).firstOrNull { near(q, v.at(touch(it)), 38 * d) }; if (i != null) tap(i) else { sound.thud(); val b = v.back(q); note = if (abs(b.len - 1) < 0.16) "On the wheel, yes. But is the corner there q'square'? Only on the 'ring'." else if (abs((b far P(dist / 2, 0.0)) - dist / 2) < 0.16) "A q'square' corner, yes. But it must be on the 'wheel', too." else "Look where wheel and ring 'meet'." } } })) {
            val t = time; val quiet = still || awake.asleep; plan(k, o, u); val white = Color.White
            rod(k, o, xx, white.copy(alpha = 0.55f), 1.6f, true)
            if (step == W.TRY || step == W.LENS) { rod(k, xx, v.at(far(swing)), Hue.pathLight, 3.4f); if (step == W.TRY) knob(k, grip, held, t, quiet) }
            if (step == W.TRACE) { val c = v.at(P(dist / 2, 0.0)); for (a in trail) drawCircle(Hue.squareLight.copy(alpha = 0.7f), 2.8f * d, c.toward(a + turn, v.px(dist / 2))); if (ended) drawCircle(Hue.squareLight, v.px(dist / 2), c, style = k.flat(3f)); val q = v.at(p); val a = q.dirTo(o); val b = q.dirTo(xx); val from = if (norm(b - a) < 180) a else b; rod(k, q, o, Hue.ribLight, 3f); rod(k, q, xx, Hue.pathLight, 3f); paper(k, q, from, 44f, up = true, alpha = 0.95f); if (!ended) drawCircle(Hue.cloth.copy(alpha = 0.35f + 0.4f * pulse(t, quiet)), 13 * d, q, style = k.flat(3f)) else tag(k, "P", q + (q - c) * (18 * d / max(1f, (q - c).getDistance())), Hue.squareDark, 15f) }
            if (step == W.RING || step == W.CROSS || step == W.LINES) { val r = v.px(mid); if (step == W.RING && stage.depth > 3 && !fits) drawCircle(Hue.squareLight.copy(alpha = 0.4f), v.px(dist / 2), v.at(P(dist / 2, 0.0)), style = k.dashed(2f)); drawCircle(Hue.squareLight.copy(alpha = if (step == W.LINES) 0.45f else 0.12f), r, m, style = if (step == W.LINES) k.dashed(1.8f) else k.flat(1f)); if (step != W.LINES) { drawCircle(Hue.squareLight.copy(alpha = 0.10f), r, m); drawCircle(Hue.squareLight, r, m, style = k.flat(3.2f)) }
                if (step == W.RING && !fits) knob(k, m, held, t, quiet, Hue.square) else { drawCircle(Hue.squareLight, 4.5f * d, m); tag(k, "M", m + Offset(0f, 17 * d), Hue.squareDark, 14f) } }
            if (step == W.CROSS || step == W.LINES) for (i in hits) { val a = v.at(touch(i)); if (step == W.LINES) { val e = x + (touch(i) - x) * (1 + 0.42 * easy(run)); rod(k, xx, mix(xx, v.at(e), easy(run)), Hue.pathLight, 3.6f); rod(k, o, a, Hue.ribLight, 3.4f); if (run >= 1f) between(k, a, o, xx, Hue.squareLight, 24f, wash = 0.4f) } else { rod(k, a, o, Hue.ribLight, 2.6f); rod(k, a, xx, Hue.pathLight, 2.6f); between(k, a, o, xx, Hue.squareLight, 24f, wash = 0.4f) }; drawCircle(white, 8 * d, a); drawCircle(Hue.cloth, 5.6f * d, a); tag(k, if (i == 1) "A" else "B", a + (a - o) * (24 * d / u), Hue.ink, 16f) }
            drawCircle(white, 6 * d, xx); drawCircle(Hue.cloth, 4 * d, xx); tag(k, "X", xx + (xx - o) * (20 * d / (xx - o).getDistance()), Hue.ink, 16f); drawCircle(white, 4 * d, o); tag(k, "O", o - (xx - o) * (18 * d / (xx - o).getDistance()), Hue.ink, 15f)
            if (step == W.LENS) { if (power(pass, 1.0, u, min(size.width, size.height) * 0.36f) >= 2) lens(k, v, pass, x, side, swing, run, size) else if (run >= 1f) plain(k, v, pass, x, side, swing) } }
        if (step == W.CROSS && !ended) for (i in listOf(1, -1)) if (i !in hits) QuietSpot("A place where wheel and ring meet, ${if (i == 1) "one" else "the other"} side", v.at(touch(i))) { tap(i) } } }

private fun leftward(turn: Double) = if (cos(turn * PI / 180) > 0.05) -1.0 else if (cos(turn * PI / 180) < -0.05) 1.0 else if (sin(turn * PI / 180) > 0) -1.0 else 1.0
private fun DrawScope.plan(k: Kit29, o: Offset, u: Float) { drawCircle(Color.White.copy(alpha = 0.10f), u, o); drawCircle(Color.White, u, o, style = k.flat(3f)); drawCircle(Color.White.copy(alpha = 0.4f), u * 0.16f, o, style = k.flat(1.4f)); for (i in 0..5) drawLine(Color.White.copy(alpha = 0.18f), o.toward(i * 60.0, u * 0.16f), o.toward(i * 60.0, u * 0.94f), 1.4f * k.d) }
/** A gap or a slice so big that no lens is needed. */
private fun DrawScope.plain(k: Kit29, v: View, pass: Double, x: P, side: Int, swing: Double) { val dir = 180 - swing * side; val foot = x + P.polar(x.x * cos(swing * PI / 180), dir); val h = Wire.inside(pass, 1.0) / 2; val a = if (pass < 1) foot + P.polar(-h, dir) else P.polar(1.0, foot.dir); val b = if (pass < 1) foot + P.polar(h, dir) else foot; rod(k, v.at(a), v.at(b), Color(0xFFFF8FA0), 5f); if (pass < 1) for (q in listOf(a, b)) { drawCircle(Color.White, 8 * k.d, v.at(q)); drawCircle(Hue.cloth, 5.6f * k.d, v.at(q)) } }
/** The place where the line comes nearest to the middle, enlarged as much as it takes to see what it does. */
private fun DrawScope.lens(k: Kit29, v: View, pass: Double, x: P, side: Int, swing: Double, z: Float, size: Size) { val d = k.d; val dir = 180 - swing * side; val foot = x + P.polar(x.x * cos(swing * PI / 180), dir); val out = foot.dir; val rim = P.polar(1.0, out)
    val room = min(size.width, size.height) * 0.36f; val at = mix(v.at(rim), Offset(size.width / 2, size.height / 2), easy(z)); val r = room * (0.3f + 0.7f * easy(z)); val pow = 1 + (power(pass, 1.0, v.u, room) - 1) * easy(z); val q = View(at, v.u * pow.toFloat(), v.turn, rim); val p = k.path; p.rewind(); p.addOval(androidx.compose.ui.geometry.Rect(at - Offset(r, r), Size(2 * r, 2 * r)))
    drawCircle(Color.Black.copy(alpha = 0.3f), r + 8 * d, at + Offset(3 * d, 7 * d)); drawContext.canvas.save(); drawContext.canvas.clipPath(p); drawCircle(Color(0xFF123A6B), r, at); val e = k.other; e.rewind(); val reach = (r / q.u * 1.15).coerceAtMost(1.6); for (i in 0..40) { val s = q.at(P.polar(1.0, out + reach * 180 / PI * (i - 20) / 20)); if (i == 0) e.moveTo(s.x, s.y) else e.lineTo(s.x, s.y) }; drawPath(e, Color.White, style = k.pen(4f))
    val far = P.polar(r / q.u * 1.3, dir); drawLine(Hue.pathLight, q.at(foot + far), q.at(foot - far), 4.4f * d); if (z >= 1f) { if (abs(pass - 1) < 0.0008) { drawCircle(Color.White, 10 * d, q.at(rim)); drawCircle(Hue.cloth, 7.5f * d, q.at(rim)) } else if (pass < 1) { val h = Wire.inside(pass, 1.0) / 2; for (s in listOf(-h, h)) { val b = q.at(foot + P.polar(s, dir)); drawCircle(Color.White, 10 * d, b); drawCircle(Hue.cloth, 7.5f * d, b) } } else drawLine(Color(0xFFFF8FA0), q.at(rim), q.at(foot), 4 * d) }
    drawContext.canvas.restore(); drawCircle(Color.White, r + 3 * d, at, style = k.flat(7f)); if (z >= 1f) tag(k, "× ${power(pass, 1.0, v.u, room).toInt()}", at.toward(130.0, r + 2 * d), Hue.ink, 16f) }

@Composable private fun Blue() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val d = density; val g = 20 * d; onDrawBehind { drawRect(Color(0xFF1B4E8C)); var i = 0; var x = 0f; while (x < size.width) { drawLine(Color.White.copy(alpha = if (i % 5 == 0) 0.14f else 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += g; i++ }; i = 0; var y = 0f; while (y < size.height) { drawLine(Color.White.copy(alpha = if (i % 5 == 0) 0.14f else 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += g; i++ } } })
