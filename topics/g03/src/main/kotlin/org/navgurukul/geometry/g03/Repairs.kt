package org.navgurukul.geometry.g03

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// One small scene for each wrong rule, in which that rule breaks by itself. Then one fresh question on which the rule would give a different answer; a second one if it is still there.

private class Fix(val keep: Keepsake, val check: () -> Ask3, val scene: @Composable (() -> Unit) -> Unit)

@Composable
internal fun Mend(stage: Stage, bug: String) { val rng = stage.rng; var at by remember { mutableIntStateOf(0) }
    val fix = remember { val t = listOf(34, 37, 43, 46, 52, 56).random(rng); val c = Corner(t, 0.0, 146, 146).sat(stage.pose(), rng).copy(a = 146, b = 146); when (bug) {
        Bug.OTHER -> { val g = listOf(40, 50, 60, 70).random(rng); Fix(Keepsake("Two rows, two starts. Follow the row that has its '0' on one arm.", "$g° + ${180 - g}° = 180°"), { Make.read(rng, bare = false) }) { next -> Gate(g, next) } }
        Bug.END -> { val s = Make.span(rng, fives = true).let { if (it.t > 110) Span3(20, 85) else it }; Fix(Keepsake("A number at one arm says where that arm lies. The corner is the 'gap' to the other arm.", takeAway(s.r1, s.r2)), { Make.gap(rng, fives = true, parts = 1) }) { next -> Climb(Corner(s.t, c.from, 158, 158), s, next) } }
        Bug.TEN -> Fix(Keepsake("A shut fan is 0°. So the count starts at '0', and 10 is already one slat.", inSlats(t)), { Make.read(rng, bare = false) }) { next -> Shut(c, next) }
        Bug.MARKS -> { val n = rng.nextInt(3, 8); Fix(Keepsake("Count the 'gaps', not the lines. There is always one line more.", "$n × 15° = ${15 * n}°"), { Make.read(rng, bare = true) }) { next -> Gaps(Corner(15 * n, c.from, 156, 156), n, next) } }
        Bug.EDGE -> Fix(Keepsake("The tool's 'hole' goes on the point. The plastic edge is only plastic.", "∠AOB = $t°"), { Make.lay(rng) }) { next -> Slide(c, next) }
        Bug.TENS -> { val u = 10 * rng.nextInt(4, 8) + rng.nextInt(2, 5); Fix(Keepsake("The printed number gets you near. The small marks after it finish the job.", inSlats(u)), { var p = Make.read(rng, bare = false); while (p.truth % 10 in listOf(0, 9, 1)) p = Make.read(rng, bare = false); p }) { next -> Lid(Corner(u, 0.0, 150, 150).sat(stage.pose(), rng).copy(a = 150, b = 150), next) } }
        Bug.BIG -> { val g = listOf(35, 40, 50, 55).random(rng); Fix(Keepsake("A bigger tool has longer slices, not more of them.", "$g° = $g°"), { Make.two(rng) }) { next -> Grow(Corner(g, 0.0, 150, 150).sat(stage.pose(), rng).copy(a = 150, b = 150), next) } }
        else -> { val w = listOf(80, 90, 100).random(rng); val p = listOf(20, 30).random(rng); Fix(Keepsake("A part is never wider than its whole. To find a missing part, 'take away'.", "$w° − $p° = ${w - p}°"), { Make.share(rng, missing = true, drawn = true) }) { next -> Fit(Corner(w, 0.0, 140, 140).sat(stage.pose(), rng).copy(a = 140, b = 140), p, next) } } } }
    key(at) { if (at == 0) fix.scene { at = 1 } else { val q = remember { fix.check() }; AskOne(stage, q, "Go on", ground = if (bug == Bug.TENS) DARK else Hue.ground, light = bug == Bug.TENS) { ok -> if (ok || at == 2) stage.done(fix.keep) else at++ } } } }

/** other-scale: a gate in a wall, seen from above. The other row's number fills the empty side. */
@Composable
private fun Gate(t: Int, onNext: () -> Unit) { val c = remember { Corner(t, 8.0, 138, 138) }; val out = rememberPull(180 - t, 180.0, "out"); val inn = rememberPull(t, 180.0, "in"); val first = !out.fit; val p = if (first) out else inn; val (pulse, rest) = rememberPulse(!inn.fit)
    val say = when { inn.fit -> "The gate opened $t°. The other row measures what is 'left' of the half turn."; !first -> "${180 - t}° fills everything 'except' the opening. Now fan the opening itself."; p.miss != 0 -> "Pull the fan until it touches the gate."; else -> "The tool showed $t and ${180 - t}. Pull a fan open on the 'empty' side first." }
    Page(say, Hue.ground, line = if (inn.fit) "$t° + ${180 - t}° = 180°" else if (!first) "${180 - t}°" else "", pad = { Keys { FanKeys(p); Go("Your turn", inn.fit, onClick = onNext) } }) {
        Scene("A gate that has swung open, seen from above", rest, fit = reach(c.from, 180.0, 142.0, 18f), onDown = { v, at -> v.far(at) > 22 && p.hold() }, onMove = { v, at, by -> p.by(stepFrom(v.deg(at - by), v.deg(at)) * (if (first) -1 else 1)) }, onUp = { _, _, tap -> if (!tap) p.drop() }, over = { v -> if (!inn.fit) Bead(v, if (first) c.from + 180 - out.open.v else c.from + inn.open.v) { p.step(10) } }) { v, pen ->
            fan(v, pen, c.from + 180, out.open.v, -1, r = 112.0, row = Hue.second, alpha = if (first) 1f else 0.45f, rivet = false); fan(v, pen, c.from, inn.open.v, 1, r = 126.0, pleats = inn.pleats.f); real(v, Real.GATE, c)
            if (first) grip(v, c.from + 180 - out.open.v, color = Hue.second, pulse = pulse()) else if (!inn.fit) grip(v, c.from + inn.open.v, pulse = pulse()); if (inn.fit) { label(pen, "$t°", v.at(c.from + t / 2.0, 70.0), 16 * v.u, Hue.first); label(pen, "${180 - t}°", v.at(c.from + 90 + t / 2.0, 64.0), 16 * v.u, Hue.second) } } } }

/** The first arm never comes to 0 here: with an arm on 0 the other arm's number would be the corner after all. */
private const val FIRST = 10.0
/** end-mark: the number at one arm climbs while the corner stays as it is. */
@Composable
private fun Climb(c: Corner, s: Span3, onNext: () -> Unit) { val r1 = rememberGlide(s.r1.toDouble()); var raw by remember { mutableDoubleStateOf(s.r1.toDouble()) }; val seen = remember { mutableStateListOf(s.r2) }; val t = c.t; val now = r1.v.roundToInt() + t; val done = seen.size >= 3; val buzz = rememberBuzz(); var both by remember { mutableStateOf(false) }
    fun rest(x: Int) = r1.to(x.toDouble(), 160) { if (seen.size < 3 && seen.all { abs(it - x - t) >= 8 }) { seen += x + t; buzz() } }
    val say = when { both -> "The other arm's number changed too. Between them there are always $t°."; done -> "The tool said ${seen.joinToString(", ") { "$it°" }}. 'None' of them is the corner, for it never grew."; seen.size > 1 -> "Now it says $now°, but did the corner grow? Turn the tool once more."; else -> "Say the corner is ${s.r2}°, because that arm crosses ${s.r2}. Now turn the tool." }
    Page(say, Hue.ground, line = if (both) takeAway(now - t, now) else seen.joinToString("   ") { "$it°" }, pad = { Keys { if (!both) { TurnKey(1, on = now - t > FIRST) { rest((now - t - 9).coerceAtLeast(FIRST.toInt())) }; TurnKey(-1, on = now < 180) { rest((now - t + 9).coerceAtMost(180 - t)) } }; Go(if (both) "Your turn" else "The other arm", done) { if (both) onNext() else both = true } } }) {
        Scene("A tool on a corner. One arm crosses $now.", tag = "climb", onDown = { v, at -> !both && v.far(at) in 24f..165f && run { r1.hold(); raw = r1.v; true } }, onMove = { v, at, by -> raw = (raw - stepFrom(v.deg(at - by), v.deg(at))).coerceIn(FIRST, 180.0 - t); r1.set(raw) }, onUp = { _, _, tap -> if (!tap) rest(r1.v.roundToInt()) }) { v, pen ->
            tool(v, pen, c.from - r1.v, two = 0.25f, alpha = 0.92f); slice(v, c.from, t.toDouble(), 60.0, Hue.slat); bow(v, c.from, t.toDouble(), 60.0, Hue.slatDeep, 2.4f); over(v, c); label(pen, "$now", v.keep(v.at(c.end, 150.0)), 20 * v.u, Hue.first, Color(0xFFFFF4CF)); if (both) { label(pen, "${now - t}", v.keep(v.at(c.from, 150.0)), 20 * v.u, Hue.first, Color(0xFFFFF4CF)); write(pen, "$t°", v.at(c.from + t / 2.0, 42.0), 16 * v.u) } } } }

/** starts-at-ten: shut the fan, and the rule still says 10°. */
@Composable
private fun Shut(c: Corner, onNext: () -> Unit) { val o = rememberGlide(c.t.toDouble()); var raw by remember { mutableDoubleStateOf(c.t.toDouble()) }; var shut by remember { mutableStateOf(false) }; val click = rememberClick(); val snd = LocalSounds.current; val (pulse, rest) = rememberPulse(!shut); val now = o.v.roundToInt()
    fun set(x: Double) { val y = x.coerceIn(0.0, c.t.toDouble()); click(y, o.v); raw = y; o.set(if (y < 2) 0.0 else y); if (o.v == 0.0 && !shut) { shut = true; snd.thud() } }
    val say = if (shut) "The fan is shut, and starting at 10 still says '10°'. A shut fan is 0°." else if (now < c.t - 3) "Go on, shut it all the way. Watch what starting at 10 says." else "This fan is ${c.t}° open, but starting at 10 would say '${c.t + 10}°'. Push it shut."
    Page(say, Hue.ground, line = if (shut) "0 slats = 0°" else inSlats(now), pad = { Keys { Step("−1", "Close by 1 degree", !shut) { set(now - 1.0) }; Step("−10", "Close by 10 degrees", !shut) { set(now - 10.0) }; Go("Your turn", shut, onClick = onNext) } }) {
        Scene("A paper fan, $now degrees open", rest, fit = reach(c.from, c.t.toDouble(), 152.0, 22f).and(c.from + c.t / 2.0 + 180, 66.0, 60f), onDown = { v, at -> !shut && v.far(at) > 22 && run { raw = o.v; true } }, onMove = { v, at, by -> set(raw + stepFrom(v.deg(at - by), v.deg(at))) }, over = { v -> if (!shut) Bead(v, c.from + o.v) { set(now - 10.0) } }) { v, pen -> arm(v, c.end, 150.0, Hue.soft, 2f, dash = true); arm(v, c.from, 150.0); fan(v, pen, c.from, o.v, pleats = if (now == c.t) 1f else 0f); if (shut) arm(v, c.from, 132.0, Hue.slatDeep, 9f, from = 8.0); if (!shut) grip(v, c.from + o.v, pulse = pulse())
            label(pen, "fan: $now°", v.keep(v.at(c.from + c.t / 2.0 + 180, 60.0), 52f), 17 * v.u, Hue.first); label(pen, "from 10: ${now + 10}°", v.keep(v.at(c.from + c.t / 2.0 + 180, 60.0) + Offset(0f, 34 * v.u), 68f), 17 * v.u, Hue.over) } } }

/** counts-marks: colour the gaps one by one; there is one line more than gaps. */
@Composable
private fun Gaps(c: Corner, n: Int, onNext: () -> Unit) { val inked = remember { mutableStateListOf<Int>() }; val done = inked.size == n; val buzz = rememberBuzz(); val snd = LocalSounds.current
    fun ink(i: Int) { if (i in 0 until n && i !in inked) { inked += i; buzz(); snd.note(300.0 + 40 * inked.size, 90, 0.16f) } }
    fun gapAt(v: View, at: Offset) = (stepFrom(c.from, v.deg(at)).let { if (it < 0) it + 360 else it } / 15).toInt()
    val say = if (done) "${n + 1} lines, but only $n gaps. Counting lines would give 15° too much." else if (inked.isEmpty()) "Each mark is '15°' from the next. Rub or tap to colour the gaps." else "Go on until the corner is full of colour."
    Page(say, Hue.ground, line = if (inked.isEmpty()) "" else "${inked.size} × 15° = ${15 * inked.size}°", pad = { Keys { Go("Your turn", done, onClick = onNext) } }) {
        Scene("A tool with a mark every 15 degrees and no numbers, on a corner", tag = "gaps", fit = half(c.from).and(c.from, 154.0, 14f).and(c.end, 154.0, 14f), onDown = { v, at -> val i = gapAt(v, at); if (v.far(at) in 14f..165f && i < n) { ink(i); true } else false }, onMove = { v, at, _ -> if (v.far(at) in 14f..165f) ink(gapAt(v, at)) }, over = { v -> for (i in 0 until n) QuietSpot("Gap ${i + 1}" + if (i in inked) ", coloured" else "", v.at(c.from + 15 * i + 7.5, 100.0)) { ink(i) } }) { v, pen ->
            // The colour lies on the plastic and stops short of the marks, so that lines and gaps are both plain to see.
            tool(v, pen, c.from, step = 15); inked.forEachIndexed { k, i -> slice(v, c.from + 15 * i, 15.0, RIM - 22, if (i % 2 == 0) Hue.slat else Hue.slat2); write(pen, "${k + 1}", v.at(c.from + 15 * i + 7.5, 88.0), 17 * v.u) }; for (i in 0..n) arm(v, c.from + 15 * i, RIM - 22, Hue.ink.copy(alpha = 0.35f), 1.2f, from = 20.0); corner(v, c)
            if (done) for (i in 0..n) label(pen, "${i + 1}", v.keep(v.at(c.from + 15 * i, 150.0)), 13 * v.u, Hue.over) } } }

/** What the second arm crosses when the hole sits [deep] tool widths inside the corner. */
internal fun readingAt(t: Double, deep: Double): Double { val a = t * PI / 180; val s = deep * sin(a) + kotlin.math.sqrt(1 - deep * deep * cos(a) * cos(a)); return kotlin.math.atan2(s * sin(a) - deep, s * cos(a)) * 180 / PI }
/** tool-edge: slide the hole down onto the point. The reading climbs to the truth, and the slices stop sticking out. */
@Composable
private fun Slide(c: Corner, onNext: () -> Unit) { val deep = rememberGlide(EDGE_DEEP * 1.6); var raw by remember { mutableDoubleStateOf(EDGE_DEEP * 1.6) }; val on = deep.v < 1e-6; val snd = LocalSounds.current; val buzz = rememberBuzz(); val (pulse, rest) = rememberPulse(!on); val r = 122.0; val e = EDGE_DEEP * 1.6; val reads = readingAt(c.t.toDouble(), deep.v).roundToInt()
    fun set(x: Double) { if (on) return; raw = x.coerceIn(0.0, e); if (raw < 0.022) { deep.set(0.0); buzz(); snd.pop() } else deep.set(raw) }
    val say = if (on) "Now every slice starts at the point, and it reads '${c.t}°'." else if (raw < e - 0.01) "The number changes with it. Slide on until the 'hole' sits on the point." else "The plastic 'edge' is on the point, so the slices miss the arm. Slide the 'hole' there."
    Page(say, Hue.ground, line = "reads $reads°", pad = { Keys { if (!on) Step("Slide", "Slide the tool a little") { set(raw - e / 4) }; Go("Your turn", on, onClick = onNext) } }) {
        Scene("A tool whose hole is ${if (on) "on" else "beside"} the corner's point. It reads $reads degrees.", rest, tag = "slide", fit = half(c.from, r).wider(14f).and(c.end, 158.0, 20f).and(c.from, 150.0, 8f), onDown = { v, at -> !on && v.far(at) < 165 }, onMove = { v, _, by -> val n = ray(c.from + 90); set(raw + (by.x * n.x + by.y * n.y) / (r * v.u)) }) { v, pen -> val h = v.c + ray(c.from + 90) * (deep.v * r * v.u); val w = v.on(h)
            if (!on) slice(v, c.from, c.t.toDouble(), 150.0, Hue.you.copy(alpha = 0.12f)); tool(v, pen, c.from, h, r, strip = true, alpha = 0.9f); slice(w, c.from, reads.toDouble(), r * 0.58, Hue.slat.copy(alpha = 0.85f)); for (k in 0..reads step 10) arm(w, c.from + k, r * 0.58, Color.White.copy(alpha = 0.8f), 1.4f, from = 8.0)
            if (on) over(v, c, r) else corner(v, c, Hue.ink.copy(alpha = 0.8f), 2.4f)
            val a = c.t * PI / 180; val s = deep.v * sin(a) + kotlin.math.sqrt(1 - deep.v * deep.v * cos(a) * cos(a)); drawCircle(Hue.over, 5 * v.u, v.at(c.end, s * r)); label(pen, "$reads°", v.keep(v.at(c.end, 158.0)), 17 * v.u, Hue.over, Color(0xFFFFF0F6))
            if (!on) { drawCircle(Hue.you.copy(alpha = 0.25f), (15 + 6 * pulse()) * v.u, h); drawCircle(Hue.you, 12 * v.u, h, style = Stroke(3 * v.u)) } else drawCircle(Hue.you, 10 * v.u, h, style = Stroke(3 * v.u)) } } }

private val DARK = Brush.verticalGradient(listOf(Color(0xFF231C3B), Color(0xFF120E22)))
/** printed-only: a lid cut to the nearest printed number leaves a crack of light. */
@Composable
private fun Lid(c: Corner, onNext: () -> Unit) { val ten = nearTen(c.t); var w by remember { mutableIntStateOf(0) }; val done = w == c.t; val snd = LocalSounds.current; val buzz = rememberBuzz(); val left = c.t - w; val glow = rememberPulse(!done && w > 0)
    fun cut(x: Int) { if (done) return; w = x.coerceIn(0, c.t); if (w == c.t) snd.good() else buzz() }
    val say = when { done -> "Dark. The small marks mattered: '${c.t}°', not $ten°."; w == 0 -> "A lamp box opens ${c.t}°. Try a lid of '$ten°', the nearest printed number."; else -> "A crack of light, $left° wide. Make the lid fit." }
    Page(say, DARK, light = true, line = if (done) "$ten° + ${c.t - ten}° = ${c.t}°" else if (w > 0) "$w°" else "", pad = { Keys { if (w == 0) Go("Lay the $ten° lid") { cut(ten) } else { Step("+1", "Make the lid 1 degree wider", !done) { cut(w + 1) }; Go("Your turn", done, light = true, onClick = onNext) } } }) {
        Scene("A lamp box with an opening of ${c.t} degrees. The lid is $w degrees wide.", glow.second, tag = "lid", fit = reach(c.from, c.t.toDouble(), 164.0, 14f), onDown = { v, at -> w > 0 && !done && v.far(at) > 30 }, onMove = { v, at, _ -> val d = stepFrom(c.from, v.deg(at)).roundToInt(); if (d in w + 1..c.t + 6) cut(d) }, over = { v -> if (w > 0 && !done) Bead(v, c.from + w, 152.0, "The edge of the lid") { cut(w + 1) } }) { v, pen ->
            for (k in 5 downTo 1) if (left > 0) slice(v, c.from + w - 1.2 * k * (if (w > 0) 1 else 0), left + 1.2 * k * (if (w > 0) 1 else 0), 150.0 + 3 * k, Color(0xFFFFD66B).copy(alpha = 0.10f + 0.03f * glow.first())); if (left > 0) slice(v, c.from + w, left.toDouble(), 164.0, Color(0xFFFFF3B8))
            if (w > 0) { slice(v, c.from, w.toDouble(), 140.0, Color(0xFF6B4FA0)); bow(v, c.from, w.toDouble(), 140.0, Color(0xFFA98BE0), 3f); for (k in 10..w step 10) arm(v, c.from + k, 140.0, Color(0x33FFFFFF), 1.2f, from = 20.0); label(pen, "$w°", v.at(c.from + w / 2.0, 84.0), 17 * v.u, Hue.ink, Color(0xFFFFF4CF)); if (!done) grip(v, c.from + w, 152.0, Color(0xFFB9A2EA), glow.first()) }
            corner(v, c, Color(0xFFE9E2FA)) } } }

/** big-tool: pull the fan until its slats are twice as long. The number does not move. */
@Composable
private fun Grow(c: Corner, onNext: () -> Unit) { val r = rememberGlide(66.0); var raw by remember { mutableDoubleStateOf(66.0) }; var done by remember { mutableStateOf(false) }; val mid = c.from + c.t / 2.0; val snd = LocalSounds.current; val buzz = rememberBuzz(); val (pulse, rest) = rememberPulse(!done)
    fun set(x: Double) { raw = x.coerceIn(66.0, 132.0); r.set(if (raw > 128) 132.0 else raw); if (r.v >= 132 && !done) { done = true; buzz(); snd.pop() } }
    val k = r.v / 66; val say = if (done) "Twice as long, and still '${c.t}°'. The same slats, only longer." else if (k > 1.15) "Is it wider now, or only longer? Pull on to the ring." else "This small fan fills ${c.t}°. Pull its rim outward, to make it 'twice' as long."
    Page(say, Hue.ground, line = if (c.t % 10 == 0) "${c.t / 10} slats = ${c.t}°" else inSlats(c.t), pad = { Keys { if (!done) Step("Longer", "Make the fan longer") { set(raw + 16.5) }; Go("Your turn", done, onClick = onNext) } }) {
        Scene("A fan of ${c.t} degrees. Its slats are ${"%.1f".format(java.util.Locale.ENGLISH, k)} times as long as before.", rest, tag = "grow", fit = reach(c.from, c.t.toDouble(), 150.0, 18f), onDown = { v, at -> !done && v.far(at) > 20 }, onMove = { v, _, by -> val n = ray(mid); set(raw + (by.x * n.x + by.y * n.y) / v.u) }) { v, pen -> bow(v, c.from, c.t.toDouble(), 134.0, Hue.you, 2f, dash = true); fan(v, pen, c.from, c.t.toDouble(), r = r.v, numbers = r.v > 100, pleats = if (c.t % 10 > 0) 1f else 0f)
            if (r.v > 70) bow(v, c.from, c.t.toDouble(), 66.0, Hue.ink, 2f); corner(v, c); label(pen, "${c.t}°", v.at(mid, r.v * 0.55), 16 * v.u, Hue.ink); if (!done) { val o = v.at(mid, r.v + 16); drawCircle(Hue.ink.copy(alpha = 0.16f), (16 + 5 * pulse()) * v.u, o); drawCircle(Hue.ink, 11.5f * v.u, o); val a = ray(mid) * (6.0 * v.u); drawLine(Color.White, o - a, o + a, 2 * v.u); for (e in listOf(-140, 140)) drawLine(Color.White, o + a, o + a + ray(mid + e) * (5.0 * v.u), 2 * v.u) } } } }

/** always-adds: both numbers added stick out of the whole; the part laid in shows what is left. */
@Composable
private fun Fit(c: Corner, part: Int, onNext: () -> Unit) { val sum = c.t + part; val big = rememberGlide(0.0); val small = rememberGlide(0.0); var step by remember { mutableIntStateOf(0) }; val rest = c.t - part; val fill = rememberPull(rest, 180.0, "rest"); val snd = LocalSounds.current
    fun lay() { if (step == 0) { step = 1; snd.thud(); big.to(1.0, 700) } else if (step == 1) { step = 2; big.to(0.0, 300); small.to(1.0, 600) } }
    val say = when { fill.fit -> "What is left is $rest°: the whole, 'less' the part."; step == 2 -> if (fill.miss > 0) "The fan sticks out. Close it a little." else "The $part° part is in. Fan what is 'left' of the corner."; step == 1 -> "$sum° is 'wider' than the whole corner. It cannot be a part of it."; else -> "The whole is ${c.t}°, one part is $part°. Would $sum° fit in there?" }
    Page(say, Hue.ground, line = if (fill.fit) "${c.t}° − $part° = $rest°" else if (step == 1) "${c.t}° + $part° = $sum°" else "", pad = { Keys { if (step == 2) FanKeys(fill); if (step < 2) Go(if (step == 0) "Lay $sum° in" else "Lay the $part° part in", !big.busy) { lay() } else Go("Your turn", fill.fit, onClick = onNext) } }) {
        val (pulse, wakes) = rememberPulse(step == 2 && !fill.fit)
        Scene("A corner of ${c.t} degrees" + if (step == 1) ", with a piece of $sum degrees that sticks out" else if (step == 2) ", with a part of $part degrees in it" else "", wakes, fit = reach(c.from, (if (step == 1) sum else c.t).toDouble(), 154.0, 20f), onDown = { v, at -> step == 2 && v.far(at) > 22 && fill.hold() }, onMove = { v, at, by -> fill.by(stepFrom(v.deg(at - by), v.deg(at))) }, onUp = { _, _, tap -> if (!tap) fill.drop() }, over = { v -> if (step == 2 && !fill.fit) Bead(v, c.from + part + fill.open.v, 138.0) { fill.step(10) } }) { v, pen ->
            slice(v, c.from, c.t.toDouble(), 128.0, Color(0x14000000)); if (big.v > 0) fan(v, pen, c.from, sum * big.v, r = 116.0, stop = c.t.toDouble(), numbers = false); if (small.v > 0) { slice(v, c.from, part * small.v, 120.0, Color(0xFFA9DDD3)); label(pen, "$part°", v.at(c.from + part / 2.0, 90.0), 14 * v.u, Hue.ink) }
            if (step == 2) { fan(v, pen, c.from + part, fill.open.v, r = 120.0, numbers = false, stop = rest.toDouble()); if (!fill.fit) grip(v, c.from + part + fill.open.v, 138.0, pulse = pulse()) else label(pen, "$rest°", v.at(c.from + part + rest / 2.0, 80.0), 16 * v.u, Hue.ink) }
            corner(v, c); bow(v, c.from, c.t.toDouble(), 150.0, Hue.second, 2f); label(pen, "${c.t}°", v.keep(v.at(c.from + c.t / 2.0, 154.0)), 15 * v.u, Hue.second) } } }
