package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// Two tasks unlike anything in the practice: where did the lightning strike, and which path is shorter?

@Composable internal fun Proving(stage: Stage) = if (stage.depth >= 3) TwoPaths(stage) else Thunder(stage)

/** Sound needs about 3 seconds for a kilometre. [km]: how far off the flash was. [friend]: where the friend stands, [near]: how far it was from there. All lie so that one place only fits both. */
internal class Storm(val km: Int, val friend: P, val near: Int) { val strike get() = friend.unit * km.toDouble(); val seconds get() = 3 * km
    companion object { fun make(rng: Random): Storm { val km = rng.nextInt(2, 4); val near = 1; return Storm(km, P.polar((km + near).toDouble(), rng.nextDouble() * 360), near) } } }
/** What the learner drew, judged: a closed ring at the right distance, the whole inside, a part only, or a ring at another distance. */
internal fun judged(ink: List<List<P>>, km: Double, slack: Double): String { val ps = Fire.along(ink, 0.12, 400); if (ps.isEmpty()) return "nothing"; if (Fire.filled(ink, km)) return "disc"
    val on = ps.filter { abs(it.len - km) <= max(slack, 0.12 * km) }; val mean = ps.sumOf { it.len } / ps.size
    return if (Fire.round(ps) < 0.8) "part" else if (on.size >= 0.8 * ps.size && abs(mean - km) <= max(slack, 0.12 * km)) "ring" else "ring of ${nice(mean)} km" }

private enum class Bolt { RING, TOLD, SPOT, END }
@Composable
private fun Thunder(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val storm = remember { Storm.make(stage.rng) }; val km = storm.km.toDouble(); val name = remember { org.navgurukul.geometry.core.learn.World.NAMES.random(stage.rng) }; val path = remember { Path() }; val slack = remember { stage.slack(Sense.LENGTH, km) }
    var phase by remember { mutableStateOf(Bolt.RING) }; val ink = remember { mutableStateListOf<List<P>>() }; val now = remember { mutableStateListOf<P>() }; var pen by remember { mutableStateOf(P.polar(1.0, stage.rng.nextDouble() * 360)) }; var steer by remember { mutableStateOf(false) }; var given by remember { mutableStateOf("") }; var spot by remember { mutableStateOf<P?>(null) }; var hit by remember { mutableStateOf(false) }; val show by rememberRun(if (phase >= Bolt.TOLD) phase else null, stage.still, 1300)
    val q1 = remember { Make.scene(Make.ON, 0.35, "ring", mapOf(Bug.INSIDE to "disc"), stage = 2) }; val q2 = remember { Make.scene(Make.ON, 0.45, "there", stage = 3) }; LaunchedEffect(phase) { stage.asked() }
    fun tell() { given = judged(ink, km, slack); stage.answered(q1, given, stage = 2); if (given == "ring") sound.good(); phase = Bolt.TOLD }
    fun say() { hit = spot!! far storm.strike <= max(slack, 0.25); stage.answered(q2, if (hit) "there" else "${nice(spot!!.len)} km off", stage = 3); if (hit) sound.good(); phase = Bolt.END }
    val words = when (phase) { Bolt.RING -> "Lightning, then thunder ${storm.seconds} seconds later. Draw 'every' place it could be."
        Bolt.TOLD -> when (given) { "ring" -> "Yes: every place '$km km' away, so a whole 'circle' round you.".replace(".0", ""); "disc" -> "Nearer places sound sooner. Only places '${storm.km} km' away fit: a 'circle'."; "part" -> "Those are some. It could be on 'any' side: every place '${storm.km} km' away."; else -> "${storm.seconds} seconds make '${storm.km} km'. So it is every place that 'far', all round." }
        Bolt.SPOT -> "$name, '${storm.km + storm.near} km' away, heard it after ${3 * storm.near} seconds. Tap where it 'struck'."
        Bolt.END -> "Only here: '${storm.km} km' from you and '1 km' from $name." }
    Place(words, Grounds.storm, under = if (phase == Bolt.RING) "Sound goes 1 km in about 3 seconds." else "", light = true, high = 130, pad = { when (phase) {
        Bolt.RING -> { Reach { Pick("In") { steer = true; pen = P.polar((pen.len - 0.25).coerceAtLeast(0.25), pen.dir) }; Pick("Out") { steer = true; pen = P.polar(min(4.0, pen.len + 0.25), pen.dir) }; Pick("Round") { steer = true; val a = pen; ink += List(10) { P.polar(a.len, a.dir + it * 5.0) }; pen = P.polar(a.len, a.dir + 45) }; if (ink.isNotEmpty()) Pick("Rub out") { ink.clear() } }; Go("That's all", Fire.long(ink) > 0.6) { tell() } }
        Bolt.TOLD -> Go("Go on", show >= 1f) { phase = Bolt.SPOT }
        Bolt.SPOT -> { Reach { for ((n, a) in listOf("Left" to 180.0, "Right" to 0.0, "Up" to 90.0, "Down" to 270.0)) Pick(n) { spot = (spot ?: P.O) + P.polar(0.25, a) } }; Go("There", spot != null) { say() } }
        Bolt.END -> Go("Go on", show >= 1f) { stage.done(Keepsake("All places at one distance make a circle, not a filled disc.", "", "Thunder after ${storm.seconds} seconds: every place ${storm.km} km away. One more person made it a single place.")) } } }) {
        val size = constraints.box(); val v = V(Offset(size.width / 2, size.height / 2), min(size.width, size.height) / 10.4f)
        Canvas(Modifier.fillMaxSize().testTag("map").semantics { contentDescription = "A map in the rain with your house in the middle. A scale shows one kilometre" }.fingerFor(phase, onDown = { at -> if (phase == Bolt.RING) { now.clear(); now += v.back(at) }; phase == Bolt.RING || phase == Bolt.SPOT }, onMove = { at, _ -> val p = v.back(at); if (phase == Bolt.RING) { if (p far now.last() > 0.05) now += p } else spot = p },
            onUp = { at, tapped -> if (phase == Bolt.RING) { if (now.size > 2) ink += now.toList(); now.clear() } else if (tapped) spot = v.back(at) })) { map(k, v)
            for (s in ink) { path.lay(v, s, false); drawPath(path, Color(0xFFFFE27A).copy(alpha = if (phase == Bolt.RING) 1f else 0.4f), style = k.pen(4f)) }; if (now.size > 1) { path.lay(v, now, false); drawPath(path, Color(0xFFFFE27A), style = k.pen(4f)) }
            if (phase == Bolt.RING && steer) { drawCircle(Color.White.copy(alpha = 0.35f), 11 * k.d, v.at(pen)); drawCircle(Color(0xFFFFE27A), 5 * k.d, v.at(pen)) }
            if (phase >= Bolt.TOLD) { bow(v.at(P.O), v.px(km), 90.0, 360.0 * (if (phase == Bolt.TOLD) ease(show) else 1f), Hue.rimLight, k.pen(4f)); if (phase == Bolt.TOLD && show >= 1f) for (i in 0 until 6) drawLine(Hue.spokeLight, v.at(P.O), v.at(P.polar(km, i * 60.0 + 17)), 2.2f * k.d, StrokeCap.Round) }
            if (phase >= Bolt.SPOT) { val f = v.at(storm.friend); if (phase == Bolt.END) { bow(f, v.px(1.0), 90.0, 360.0 * ease(show), Hue.acrossLight, k.pen(3f)); drawLine(Hue.spokeLight, v.at(P.O), v.at(storm.strike), 3 * k.d, StrokeCap.Round); if (show >= 1f) bolt(k, v.at(storm.strike)) }; house(k, f, Color(0xFFE8A21C)); tag(k, name, f + Offset(0f, 25 * k.d), Hue.ink, 13f)
                spot?.let { if (phase == Bolt.SPOT || !hit) { drawCircle(Color.White, 9 * k.d, v.at(it), style = k.pen(2.6f)); drawCircle(Color(0xFFFFE27A), 5 * k.d, v.at(it)) } } }
            house(k, v.at(P.O), Color(0xFFD9503F)); tag(k, "You", v.at(P.O) + Offset(0f, 25 * k.d), Hue.ink, 13f); val a = Offset(16 * k.d, size.height - 14 * k.d); span(k, a, a + Offset(v.px(1.0), 0f), Color.White, 2.6f); tag(k, "1 km", a + Offset(v.px(0.5), -19 * k.d), Hue.ink, 12f) } } }
private val DROPS = Random(4).let { r -> List(70) { Offset(r.nextFloat(), r.nextFloat()) } }
private fun DrawScope.map(k: Kit25, v: V) { drawRect(Color(0xFF4C6354), Offset.Zero, size); val p = k.path; p.rewind(); p.moveTo(size.width * 0.72f, 0f); p.cubicTo(size.width * 0.52f, size.height * 0.30f, size.width * 0.98f, size.height * 0.55f, size.width * 0.70f, size.height); drawPath(p, Color(0xFF6D93AE), style = k.pen(12f)); p.rewind(); p.moveTo(0f, size.height * 0.66f); p.cubicTo(size.width * 0.3f, size.height * 0.60f, size.width * 0.45f, size.height * 0.86f, size.width, size.height * 0.74f); drawPath(p, Color(0xFF8D8468), style = k.pen(6f))
    for ((i, d) in DROPS.withIndex()) { val q = Offset(d.x * size.width, d.y * size.height); if (i % 4 == 0) { drawCircle(Color(0xFF3C5145), 7 * k.d, q); drawCircle(Color(0xFF587464), 4.6f * k.d, q - Offset(1.4f * k.d, 1.4f * k.d)) } else drawLine(Color.White.copy(alpha = 0.20f), q, q + Offset(-3 * k.d, 11 * k.d), 1.3f * k.d, StrokeCap.Round) } }
private fun DrawScope.house(k: Kit25, c: Offset, roof: Color) { val s = 11 * k.d; drawRect(Color(0xFFFFF1D8), c - Offset(s * 0.8f, s * 0.2f), Size(1.6f * s, 1.2f * s)); val p = k.path; p.rewind(); p.moveTo(c.x - s * 1.15f, c.y - s * 0.1f); p.lineTo(c.x, c.y - s * 1.1f); p.lineTo(c.x + s * 1.15f, c.y - s * 0.1f); p.close(); drawPath(p, roof); drawRect(Color(0xFFFFC94A), c - Offset(s * 0.22f, -s * 0.25f), Size(s * 0.45f, s * 0.5f)) }
private fun DrawScope.bolt(k: Kit25, c: Offset) { val s = 13 * k.d; val p = k.path; p.rewind(); p.moveTo(c.x + s * 0.5f, c.y - 2.3f * s); p.lineTo(c.x - s * 0.55f, c.y - s * 0.85f); p.lineTo(c.x, c.y - s * 0.85f); p.lineTo(c.x, c.y); p.lineTo(c.x + s * 0.85f, c.y - s * 1.35f); p.lineTo(c.x + s * 0.25f, c.y - s * 1.35f); p.close(); drawPath(p, Color(0xFFFFE27A)); drawPath(p, Color(0xFFB8860B), style = k.pen(1.4f)) }

/** One arch of [long] metres, or two of [a] and [long] − [a]. */
internal class Paths(val long: Int, val a: Int) { val b get() = long - a; val big get() = PI * long / 2; val two get() = PI * a / 2 + PI * b / 2
    companion object { fun make(rng: Random): Paths { val long = rng.nextInt(5, 11) * 2; return Paths(long, rng.nextInt(long / 4 + 1, long / 2)) } } }
private enum class Way2 { TWO, TOLD, MANY, END }
@Composable
private fun TwoPaths(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val w = remember { Paths.make(stage.rng) }; var phase by remember { mutableStateOf(Way2.TWO) }; var given by remember { mutableStateOf("") }; val show by rememberRun(phase.takeIf { it != Way2.TWO }, stage.still, 1700); val q1 = remember { Make.scene(Make.GROWS, 0.50, "same", stage = 3) }; val q2 = remember { Make.scene(Make.GROWS, 0.60, "same", stage = 3) }
    LaunchedEffect(phase) { stage.asked() }; val flip = remember { stage.rng.nextBoolean() }
    fun answer(q: Q, g: String) { given = g; stage.answered(q, g, guess = 0.33, stage = 3); if (g == "same") sound.good(); phase = if (phase == Way2.TWO) Way2.TOLD else Way2.END }
    val words = when (phase) { Way2.TWO -> "Two paths from A to B, both made of 'half circles'. Which is 'shorter'?"
        Way2.TOLD -> (if (given == "same") "Yes: " else "Neither: ") + "both are '${nice(w.big)} m'. The small 'widths', ${w.a} m and ${w.b} m, make ${w.long} m too."
        Way2.MANY -> "Now a path of a hundred tiny 'half circles'. How 'long' is it?"
        Way2.END -> "Just as long: '${nice(w.big)} m'. All the small 'widths' together are still ${w.long} m." }
    Place(words, Grounds.park, high = 130, pad = { when (phase) {
        Way2.TWO -> { Reach { Pick("The one big arch") { answer(q1, "big") }; Pick("The two small ones") { answer(q1, "two") } }; Pick("Neither") { answer(q1, "same") } }
        Way2.TOLD -> { Sum("${w.long} × π ÷ 2 ${gives(w.big)}"); Go("Go on", show >= 1f) { phase = Way2.MANY } }; Way2.MANY -> { Reach { Pick("Shorter than the arch") { answer(q2, "shorter") }; Pick("Longer") { answer(q2, "longer") } }; Pick("Just as long") { answer(q2, "same") } }
        Way2.END -> Go("Go on", show >= 1f) { stage.done(Keepsake("A rim grows in step with its width. Many small half circles are as long as one big one across the same way.", "πa + πb = π(a + b)", "From A to B, ${w.long} m: one arch or two, both ${nice(w.big)} m.")) } } }) {
        val size = constraints.box(); val m = 34 * k.d; val z = min((size.width - 2 * m) / w.long, (size.height - 60 * k.d) / (w.long * 0.88f)); val y = size.height * 0.56f; val x0 = size.width / 2 - w.long * z / 2; val x1 = x0 + w.long * z; val first = (if (flip) w.a else w.b) * z
        Canvas(Modifier.fillMaxSize().testTag("park").semantics { contentDescription = if (phase >= Way2.MANY) "Two trees, A and B, and a path of many tiny half circles below, also seen through a magnifying glass" else "Two trees, A and B. Above, one large half circle. Below, two smaller ones" }) { lawn(k)
            fun arch(l: Float, wide: Float, up: Boolean, color: Color, share: Float = 1f, dp: Float = 11f) { val c = Offset(l + wide / 2, y); bow(c, wide / 2, 180.0, (if (up) -180.0 else 180.0) * share, color, k.pen(dp)) }
            drawLine(Color(0xFF6E8F55), Offset(x0, y), Offset(x1, y), 2.4f * k.d, StrokeCap.Round, k.dash); arch(x0, x1 - x0, true, Color(0xFFD9B67C), dp = 15f); val e = ease(show)
            if (phase <= Way2.TOLD) { arch(x0, first, false, Color(0xFFD9B67C), dp = 15f); arch(x0 + first, x1 - x0 - first, false, Color(0xFFD9B67C), dp = 15f) } else { val n = 100; val t = (x1 - x0) / n; for (i in 0 until n) arch(x0 + i * t, t, false, Hue.across, 1f, 2f); lens(k, Offset(size.width / 2, y), t) }
            if (phase == Way2.TOLD || phase == Way2.END) { arch(x0, x1 - x0, true, Hue.rim, e, 6f); if (phase == Way2.TOLD) { val s = first / (x1 - x0); arch(x0, first, false, Hue.across, part(e, 0f, s), 6f); arch(x0 + first, x1 - x0 - first, false, Hue.across, part(e, s, 1f), 6f) }; if (e >= 1f) { tag(k, "${nice(w.big)} m", Offset(size.width / 2, y - (x1 - x0) / 2), Hue.rim); tag(k, "${nice(w.two)} m", if (phase == Way2.TOLD) Offset(size.width / 2, y + maxOf(first, x1 - x0 - first) / 2 + 4 * k.d) else Offset(x0 + (x1 - x0) * 0.2f, y + 32 * k.d), Hue.across) } }
            else if (phase == Way2.TWO) { tag(k, "${w.long} m", Offset(size.width / 2, y - 22 * k.d), Hue.ink, 14f); tag(k, "${if (flip) w.a else w.b} m", Offset(x0 + first / 2, y + 20 * k.d), Hue.ink, 13f); tag(k, "${if (flip) w.b else w.a} m", Offset((x0 + first + x1) / 2, y + 20 * k.d), Hue.ink, 13f) }
            for ((x, n) in listOf(x0 to "A", x1 to "B")) { drawCircle(Color(0xFF3F7A3A), 15 * k.d, Offset(x, y)); drawCircle(Color(0xFF5FA04E), 11 * k.d, Offset(x - 2 * k.d, y - 2 * k.d)); tag(k, n, Offset(x, y), Hue.ink, 14f) } } } }
/** A magnifying glass below [at] that shows a few of the tiny half circles, each [t] pixels wide, as what they are. */
private fun DrawScope.lens(k: Kit25, at: Offset, t: Float) { val room = size.height - at.y; val r = min(62 * k.d, (room - 48 * k.d) / 2); if (r < 26 * k.d) return; val c = Offset(at.x, at.y + 34 * k.d + r); val big = r * 0.62f
    drawCircle(Hue.ink, 7 * k.d, at, style = k.pen(1.8f)); for (s in listOf(-1, 1)) drawLine(Hue.ink.copy(alpha = 0.35f), at + Offset(s * 7 * k.d, 0f), c + Offset(s * r * 0.94f, -r * 0.34f), 1.4f * k.d)
    drawLine(Hue.woodDark, c.toward(-45.0, r), c.toward(-45.0, r * 1.5f).let { Offset(it.x, min(it.y, size.height - 6 * k.d)) }, 9 * k.d, StrokeCap.Round); drawCircle(Color(0xFFF4FBEA), r, c); val y = c.y - big * 0.2f
    val clip = k.path; clip.rewind(); clip.addOval(rect(c.x - r, c.y - r, c.x + r, c.y + r)); clipPath(clip) { for (i in -2..1) bow(Offset(c.x + (i + 0.5f) * big, y), big / 2, 180.0, 180.0, Hue.across, k.pen(5f)) }
    drawCircle(Hue.woodDark, r, c, style = k.pen(5f)) }
private val TUFTS = Random(9).let { r -> List(60) { Offset(r.nextFloat(), r.nextFloat()) } }
private fun DrawScope.lawn(k: Kit25) { for ((i, t) in TUFTS.withIndex()) { val q = Offset(t.x * size.width, t.y * size.height); if (i % 9 == 0) { for (j in 0 until 5) drawCircle(Color.White, 2.6f * k.d, q.toward(j * 72.0, 3.6f * k.d)); drawCircle(Color(0xFFFFC94A), 2.2f * k.d, q) } else for (j in -1..1) drawLine(Color(0xFF9CC57F), q, q + Offset(j * 2.6f * k.d, -7 * k.d), 1.5f * k.d, StrokeCap.Round) } }
