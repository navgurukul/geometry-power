package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val SHEET = Brush.verticalGradient(listOf(Color(0xFFF6E7CF), Color(0xFFEED8B8))); private val RED = Color(0xFFC4321F); private val NAVY = Color(0xFF2C2A55)
/** The inks a family of stripes is printed with. */
private val INKS = listOf(Color(0xFFC4321F), Color(0xFFE08A1E), Color(0xFF2C7A5B), Color(0xFF2B5FA8), Color(0xFF7B3F98))
private enum class Pen { DRAW, RAN, TOOL, CARRY, RULE, PRINT, END }
/** What lies on the sheet: a plain red line, other lines in the way, strokes that fool the eye, the corner tool, or only one measured corner of the red line. */
private enum class Leaflet { PLAIN, STRAYS, STROKES, TOOL, CORNER }
internal class TwinSeen(val beat: String, val slant: Double, val dot: Offset, val foot: Offset, val u: Float, /** The red line's one corner, when nothing else of it is left. */ val corner: Int? = null)

/**
 * Way 3: draw, through a dot, a line that will never meet the red one. The paper then grows until the two do meet, or the corner tool makes it exact. Sizes are in dp, y up, about the middle of the sheet.
 * Who comes back stronger starts with a red line that is rubbed out but for one corner, and has to work out the corner of its twin on the other side of the thin line.
 */
@Composable
internal fun DrawTwin(stage: Stage) { val rng = stage.rng; var round by remember { mutableIntStateOf(0) }; val plan = remember { if (stage.depth >= 2) listOf(Leaflet.CORNER, Leaflet.STROKES, Leaflet.TOOL) else listOf(Leaflet.PLAIN, Leaflet.STRAYS, Leaflet.STROKES, Leaflet.TOOL) }; val on = plan[round]; val rubbed = on == Leaflet.CORNER
    /** The way the red line runs, 0 to 180, never close to level or upright. */
    val slant = remember(round) { val z = stage.pose(); val d = z.pose(listOf(P(0, 0), P(3, 0)), rng, closed = false).let { (it[1] - it[0]).dir % 180 }; if ((d % 90).let { min(it, 90 - it) } > 8) d.roundToInt().toDouble() else listOf(23.0, 38.0, 57.0, 118.0, 142.0, 161.0).random(rng) }
    val n = P.polar(1.0, slant + 90); val side = remember(round) { if (rng.nextBoolean()) 1 else -1 }; val dot = remember(round) { n * (52.0 * side) + P.polar(rng.nextDouble(-30.0, 30.0), slant) }; val redAt = n * (-44.0 * side)
    val stray = remember(round) { List(if (on == Leaflet.PLAIN) 1 else if (on == Leaflet.STRAYS) 4 else 0) { i -> P(rng.nextDouble(-120.0, 120.0), rng.nextDouble(-120.0, 120.0)) to (slant + (if (i % 2 == 0) 1 else -1) * rng.nextInt(12, 40)) } }
    var pen by remember(round) { mutableStateOf(if (on == Leaflet.TOOL) Pen.TOOL else Pen.DRAW) }; val trail = remember(round) { mutableStateListOf<Offset>() }; var mine by remember(round) { mutableStateOf<Double?>(null) }; val settle = rememberEase(1.0, stage.still, round); val z = rememberEase(0.0, stage.still, round); val carry = rememberEase(0.0, stage.still, round); val rule = rememberEase(0.0, stage.still, round); var tries by remember { mutableIntStateOf(0) }; var prints by remember { mutableIntStateOf(0) }; var pulled by remember { mutableStateOf(0f) }; var took by remember { mutableStateOf(Pen.DRAW) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake)
    val off = mine?.let { step(slant, it).let { d -> if (d > 90) d - 180 else if (d < -90) d + 180 else d } }; val whole = off?.let { if (rubbed) it.roundToInt().toDouble() else (it * 2).roundToInt() / 2.0 }; val gap = 96.0
    /** How far from the dot the drawn line meets the red one, in dp: 160 are an inch. */
    val out = whole?.let { if (it == 0.0) null else gap / sin(abs(it) * RAD) }; fun cm(d: Double) = (d / 63).let { if (it < 100) "${it.roundToInt()} cm" else "${neat((it / 10).roundToInt() / 10.0)} m" }
    // The corner tool stands on a crossing line that goes through the dot.
    val open = remember(round) { if (rubbed) rng.nextInt(16, 33).toDouble() else 24.0 }; val cross = slant + 90 + side * open * (if (slant < 90) 1 else -1); val foot = dot + P.polar(-side * gap / sin((cross - slant) * RAD), cross); val turn = step(cross, slant).let { if (it > 90) it - 180 else if (it < -90) it + 180 else it }
    // Seen by someone who goes from the red line up to the dot: the red corner lies ahead on the left, the learner's own one ahead on the right.
    val up = (dot - foot).dir; val red = norm(slant - up).let { if (it >= 180) it - 180 else it }.roundToInt(); val own = whole?.let { 180 - (norm(slant + it - up) % 180).roundToInt() }
    /** Far off at the first try: the same line is drawn once more before anything else. A line that numbers can set is set again until it is right, or has been tried three times. */
    val again = if (rubbed) tries < 3 && whole != null && whole != 0.0 else on < Leaflet.STROKES && tries < 2 && whole != null && abs(whole) > 10
    remember(round) { if (rubbed) stage.asked(); 0 }
    val say = when (pen) { Pen.DRAW -> when (on) { Leaflet.CORNER -> "Only this bit of the 'red' line is left: draw its 'twin' at the dot."; Leaflet.PLAIN -> "Draw a line through the dot that will 'never' meet the red one."; Leaflet.STRAYS -> "Draw it again, with other lines in the way."; else -> "Draw the 'twin' of the red line, though the small strokes fool the eye." } to if (rubbed) (if (mine == null) "One stroke, or a tap where it should go." else "Use the two numbers, then let them run.") else if (mine != null) "Draw again to change it, or let both run on." else if (round == 0) "One stroke, or a tap where it should go." else "Never meeting is all that counts."
        Pen.RAN -> if (rubbed && out == null) "The very same slant, so they 'never' meet." to "$red° and $own° together make 180°." else if (rubbed) "They meet '${cm(out!!)}' away: your line was ${neat(abs(whole!!))}° off." to "$red° and $own° make ${red + own!!}°, not 180°." else if (out == null) (if (abs(off ?: 0.0) < 1e-6) "The very same slant, so they 'never' meet." else "Less than half a degree off. Shut that, and they 'never' meet.") to null else "They meet '${cm(out)}' away: your line was ${neat(abs(whole))}° off." to if (again) "Draw it again, closer to the red slant." else if (abs(whole) <= 3) "The eye cannot do better, but a tool can." else "A small slant is enough for that."
        Pen.TOOL -> "This tool keeps one corner of the 'red' line." to "Slide it up to the dot."; Pen.CARRY -> "" to null
        Pen.RULE -> "Now the same corner stands at the dot." to "Pull from the dot, to rule the line along it."; Pen.PRINT -> if (prints == 0) "The same corner twice: these two 'never' meet." to "Slide the tool on, and print a whole family." else "None of these will 'ever' meet another: they are 'parallel'." to if (plan.size < 4) "Their 'corresponding' corners are equal." else "Each has the same corner at the thin line."; Pen.END -> "" to null }
    fun next() { round++; tries = 0 }
    fun arrive() { if (pen == Pen.TOOL) { carry.set(1.0); buzz(); sounds.thud(); pen = Pen.RULE } }
    fun ruled() { if (pen == Pen.RULE) { rule.walk(1.0, 400); sounds.good(); pen = Pen.PRINT } }
    fun print() { if (prints < 6) { prints++; sounds.note(330.0 * (1 + 0.12 * prints), 160); buzz() } }
    Vale(say.first, say.second, SHEET, Color(0xFF3A2A22), Color(0xFF9A2A10), foot = 62.dp, pad = { when (pen) {
        Pen.DRAW -> Row2 { Card("↺ 1°", on = mine != null, says = "Turn your line 1 degree left") { mine = mine!! + 1 }; Go("Let them run", mine != null && !z.busy) { val o = off!!; if (!rubbed) stage.estimated(Sense.ANGLE, slant + o, slant) else if (tries == 0) OtherCorner(red, Place.AL, Place.AR, true, false).let { q -> stage.answered(q, "$own", own == q.truth, look = Look.of(listOf(P.O, P.polar(3.0, slant)), closed = false), stage = 2, turned = 0.0) }; tries++; pen = Pen.RAN; z.walk(1.0, 2300) { if (out == null) sounds.good() else sounds.thud() } }; Card("1° ↻", on = mine != null, says = "Turn your line 1 degree right") { mine = mine!! - 1 } }
        Pen.RAN -> Row2 { if (out != null && on != Leaflet.STROKES) Card(if (rubbed) "Set it again" else "Draw it again", on = !z.busy) { val fresh = again && !rubbed; pen = Pen.DRAW; z.walk(0.0, 700) { if (fresh) mine = null }; trail.clear() }; if (!again) Go(if (on == Leaflet.STROKES) "Make it exact" else "Next", !z.busy) { next() } }
        Pen.TOOL -> Card("Slide it") { carry.walk(1.0, 900) { arrive() } }; Pen.RULE -> Card("Rule the line") { ruled() }
        Pen.PRINT -> Row2 { if (prints < 6) Card("Print one more") { print() }; Go("Keep this", prints >= 2) { stage.done(Keepsake("Lines that make the 'same corner' with one crossing line, in the same place, never meet: they are 'parallel'. A slant that is only a little off is enough to make them meet.", "∠1 = ∠2 ⇔ a ∥ b", out?.let { "By eye: ${neat(abs(whole))}° off." } ?: "By tool: the same corner ${prints + 2} times.")) } }
        else -> Unit } }) { w, h -> val den = LocalDensity.current; val u = den.density * min(1f, h.value / 330); val size = with(den) { Size(w.toPx(), h.toPx()) }; val mid = Offset(size.width / 2, size.height / 2);
        fun px(p: P) = mid + Offset(p.x.toFloat(), -p.y.toFloat()) * u
        val dotAt = px(dot); val footAt = px(foot); val line = dotAt - footAt; val along = ray(cross) * (if ((dot - foot) dot P.polar(1.0, cross) < 0) -1f else 1f)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(TwinSeen(pen.name, slant, dotAt, footAt, u, red.takeIf { rubbed })) }.finger({ at -> took = pen; when (pen) { Pen.DRAW -> { trail.clear(); trail += at; true }; Pen.TOOL -> (at - mix(footAt, dotAt, carry.f)).getDistance() < 95 * u; Pen.RULE -> (at - dotAt).getDistance() < 110 * u; Pen.PRINT -> { pulled = 0f; true }; else -> false } },
            { at, by -> if (pen == took) when (pen) { Pen.DRAW -> trail += at; /* one touch does one step */ Pen.TOOL -> { val x = (carry.goal + (by dot along) / line.getDistance()).coerceIn(0.0, 1.0); carry.set(x); if (x > 0.985) arrive() }; Pen.RULE -> { rule.set(((at - dotAt).getDistance() / (90 * u)).toDouble().coerceIn(0.0, 1.0)); if (rule.goal > 0.9) ruled() }; Pen.PRINT -> { pulled += by dot along; if (pulled > 24 * u) { pulled = 0f; print() } }; else -> Unit } },
            { at, tapped -> if (pen == Pen.DRAW) { val a = trail.firstOrNull() ?: at; val far = hypot(at.x - a.x, at.y - a.y); if (tapped) { if ((at - dotAt).getDistance() > 30 * u) { mine = dirOf(at - dotAt); settle.set(0.0); settle.to(1.0); sounds.pop() } } else if (far > 50 * u) { mine = dirOf(at - a); settle.set(0.0); settle.to(1.0); sounds.pop() }; if (rubbed) mine = mine?.let { slant + (it - slant).roundToInt() }; trail.clear() } })) {
            Canvas(Modifier.fillMaxSize()) { val o = whole ?: 0.0
                // From high up: the dot, the red line and where the two meet.
                val meetAt = if (out != null) dot + P.polar(out, slant + o).let { p -> val s = (p dot n) * side; if (s > 0) p * -1.0 else p } else null
                val near = View(P.O, u); val far = if (meetAt != null) View.of(listOf(dot, redAt, meetAt, meetAt + (meetAt - dot) * 0.12), size, 52 * u).let { if (it.k > u) View(it.mid, u) else it } else View(P.O, u * 0.4f); val v = View.fly(near, far, z.f); val pl = v.plot(size); val thin = (v.k / u).coerceIn(0.45f, 1f)
                // The edges of the sheet they were drawn on.
                if (z.f > 0f) { val a = pl.at(P(-size.width / 2 / u, size.height / 2 / u)); val c = pl.at(P(size.width / 2 / u, -size.height / 2 / u)); drawRect(Color.White.copy(alpha = 0.35f), a, Size(c.x - a.x, c.y - a.y)); drawRect(Color(0xFF8C6E50).copy(alpha = 0.6f), a, Size(c.x - a.x, c.y - a.y), style = Stroke(1.4f * u)) }
                fun ink(p: P, d: Double, color: Color, wide: Float) { val c = pl.at(p); within(c, ray(d))?.let { (x, y) -> drawLine(color, c + ray(d) * x, c + ray(d) * y, wide * u * thin, StrokeCap.Round) } }
                for ((p, d) in stray) ink(p, d, NAVY.copy(alpha = 0.45f), 2.6f)
                if (!rubbed) ink(redAt, slant, RED, 7f) else { // most of it is rubbed out; it comes back while the two run on
                    val c = pl.at(foot); ink(foot, cross, NAVY.copy(alpha = 0.6f), 2.4f); val e = ray(slant); within(c, e)?.let { (x, y) -> val l = 40 * u; for (s in -1..1 step 2) drawLine(RED.copy(alpha = 0.10f), c + e * (l * s), c + e * (if (s < 0) x else y), 9 * u * thin, StrokeCap.Round); drawLine(RED, c + e * maxOf(x, -(l + z.f * size.width * 1.5f)), c + e * min(y, l + z.f * size.width * 1.5f), 7 * u * thin, StrokeCap.Round) }
                    if (z.f < 0.3f) { val a = 1 - z.f / 0.3f; fan(c, up, red.toDouble(), arc(red.toDouble(), u), 0, u, RED, a); plate(set, "$red°", c + ray(up + red / 2.0) * seat(red.toDouble(), u, 26f, 60f), 18f, Color(0xFFFFE9DF), RED, alpha = a)
                        if (own != null) { val m = pl.at(dot); fan(m, up - own, own.toDouble(), arc(own.toDouble(), u), 1, u, NAVY, a); plate(set, "$own°", m + ray(up - own / 2.0) * seat(own.toDouble(), u, 26f, 60f), 18f, Color(0xFFEDEBFA), NAVY, alpha = a) } } }
                if (on == Leaflet.STROKES && thin > 0.5f) { var s = -260.0; while (s <= 260) { val c = pl.at(redAt + P.polar(s, slant)); val d = ray(slant + 32) * (15 * u * thin); drawLine(NAVY, c - d, c + d, 2.4f * u * thin, StrokeCap.Round); s += 17 } }
                if (pen >= Pen.TOOL) { ink(foot, cross, NAVY.copy(alpha = 0.6f), 2.4f); if (pen >= Pen.PRINT) { ink(dot, slant, NAVY, 5.5f); for (i in 1..prints) ink(dot + (dot - foot) * (i * 24.0 / (line.getDistance() / u)), slant, INKS[i % INKS.size], 5.5f) } else if (rule.f > 0) { val r = ray(slant) * (rule.f * 150 * u); drawLine(NAVY, dotAt - r, dotAt + r, 5.5f * u, StrokeCap.Round) }
                    val c = if (pen >= Pen.PRINT) dotAt + along * (prints * 24 * u) else mix(footAt, dotAt, carry.f); wedge(c, cross, turn, u, along); if (pen == Pen.TOOL) beckon(c, u * 1.4f, t.value, RED) }
                val my = mine; if (my != null && on != Leaflet.TOOL) { val real = slant + (whole ?: 0.0); if (pen == Pen.DRAW) { val s = settle.f; val r = ray(my) * ((110 + 60 * s) * u); val sag = Offset(-ray(my).y, ray(my).x) * ((1 - s) * 14 * u); drawPath(shaped { moveTo((dotAt - r).x, (dotAt - r).y); quadraticTo(dotAt.x + sag.x * 2, dotAt.y + sag.y * 2, (dotAt + r).x, (dotAt + r).y) }, NAVY, style = Stroke(5.5f * u, cap = StrokeCap.Round)) } else ink(dot, real, NAVY, 5.5f) }
                if (trail.size > 1) drawPath(shaped { moveTo(trail[0].x, trail[0].y); for (i in 1 until trail.size) lineTo(trail[i].x, trail[i].y) }, NAVY.copy(alpha = 0.75f), style = Stroke(5 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
                pl.at(dot).let { drawCircle(Color.White, 9 * u * thin, it); drawCircle(NAVY, 6 * u * thin, it) }
                if (pen == Pen.RAN && z.f > 0.92f) { if (meetAt != null && out != null) { val c = pl.at(meetAt); val d = pl.at(dot); drawCircle(Dawn.gap, 22 * u, c, style = Stroke(2.8f * u)); plate(set, "${neat(abs(whole))}°", c + Offset(0f, (if (c.y > size.height / 2) -40 else 40) * u), 19f, Dawn.gap, Color.Transparent, Color.White); plate(set, cm(out), mix(d, c, 0.5f) + (Offset(-(c - d).y, (c - d).x) * (1f / (c - d).getDistance().coerceAtLeast(1f))) * (30 * u), 18f) }
                    else for (s in -1..1 step 2) { val a = dot + P.polar(s * 260.0, slant); val e = a - n * (gap * side); drawLine(Dawn.gap, pl.at(a), pl.at(e), 3 * u, StrokeCap.Round); plate(set, "${neat((gap / 6.3).roundToInt() / 10.0)} cm", pl.at(a) + ray(slant + 90) * (side * 22 * u), 16f) } } } } } }

/** A stiff paper corner: one edge lies on the crossing line, the other gives the slant of the red one. */
private fun DrawScope.wedge(at: Offset, road: Double, turn: Double, u: Float, along: Offset) { val a = if ((ray(road) dot along) > 0) road else road + 180; val s = if (abs(turn) > 0) turn else 60.0; val p = at + ray(a) * (64 * u); val q = at + ray(a + s) * (96 * u)
    val path = shaped { moveTo(at.x, at.y); lineTo(p.x, p.y); lineTo(q.x, q.y); close() }; drawPath(path, Color(0xFF6FB3A8).copy(alpha = 0.82f)); drawPath(path, Color(0xFF245F57), style = Stroke(2.4f * u, join = StrokeJoin.Round)); fan(at, a, s, 24 * u, 0, u, Color(0xFF0E3F39)) }
