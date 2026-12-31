package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val TABLE = Brush.verticalGradient(listOf(Color(0xFFE9B95A), Color(0xFFD69A38))); private val PRINT = Color(0xFF17497A); private val PALE = Color(0xFFE8F4FF); private val AMBER = Color(0xFFFFB02E); private val LIME = Color(0xFFC6F26B)
private enum class Leaf { COLOUR, TURN, FIT, GUESS, TURN3, TWICE, STRAIGHT, BET, TURN2, MISS, MEND }
/** One print: what the lower line reads, how much more the upper one reads, where at the upper line the second corner was measured, and what is done first with it. */
private class Sheet(val t: Int, val off: Int, val far: Place, val first: Leaf)
internal class HalfSeen(val beat: String, val t1: Int, val t2: Double, val turned: Double, val mid: Offset, val knob: Offset, val bearing: Double, val u: Float, val far: Place, val print: Int)

/**
 * Way 4: a blue print of two lines and a crossing one, and a clear film with the same lines, pinned in the middle. Half a turn puts it back on itself only when the two lines never meet.
 * At first the lines are promised parallel and the film shows which corners are equal. Who comes back starts with a print that promises nothing; who asks why starts with a flag where the lines are supposed to meet.
 */
@Composable
internal fun HalfTurn(stage: Stage) { val rng = stage.rng; val first = remember { if (rng.nextBoolean()) rng.nextInt(52, 74) else rng.nextInt(108, 128) }; val second = remember { if (first > 90) rng.nextInt(52, 70) else rng.nextInt(112, 126) }; val off = remember { rng.nextInt(9, 14) * if (rng.nextBoolean()) 1 else -1 }.let { o -> if (remember { rng.nextInt(10) < 3 }) 0 else o } // now and then the second print fits as well
    val plan = remember { if (stage.depth <= 2) listOf(Sheet(first, 0, Place.BR, Leaf.COLOUR), Sheet(second, off, Place.BR, Leaf.BET)) else if (stage.depth == 3) listOf(Sheet(first, if (off == 0 || rng.nextInt(10) < 7) rng.nextInt(8, 13) * (if (rng.nextBoolean()) 1 else -1) else 0, Place.BR, Leaf.BET), Sheet(second, off, Place.BL, Leaf.BET)) else listOf(Sheet(first, 0, Place.BR, Leaf.GUESS), Sheet(second, off, Place.BL, Leaf.BET)) }
    var n by remember { mutableIntStateOf(0) }; val sheet = plan[n]; val far = sheet.far; val last = n == plan.lastIndex; var leaf by remember { mutableStateOf(sheet.first) }; val t1 = sheet.t; val b = remember(n) { stage.bearing(t1.toDouble(), most = 34.0) }; var t2 by remember { mutableDoubleStateOf((sheet.t + sheet.off).toDouble()) }
    /** The way the lines run, towards the right: a flag where they are supposed to meet stands on that side. */
    val east = norm(b + t1).let { if (it > 90 && it <= 270) it - 180 else it }; var guess by remember { mutableStateOf<Int?>(null) }
    var colour by remember { mutableStateOf<Place?>(null) }; var bet by remember { mutableStateOf<Boolean?>(null) }; val ang = rememberEase(0.0, stage.still); var turned by remember { mutableDoubleStateOf(0.0) }; val pull = rememberEase(0.0, stage.still)
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); val tilt by rememberTilt(); var upside by remember { mutableStateOf(false) }; var grab by remember { mutableDoubleStateOf(0.0) }; var onLine by remember { mutableStateOf(false) }; val corners = "${corner(Place.AL, t1)}" to "${corner(far, t2.roundToInt())}"
    fun turns() = leaf == Leaf.TURN || leaf == Leaf.TURN2 || leaf == Leaf.TURN3 // asked afresh: a walk may end long after it began
    val turning = turns()
    fun land() { if (!turns()) return; turned = 180.0; ang.to(180.0, 0.7f); buzz(); leaf = when (leaf) { Leaf.TURN -> { sounds.good(); Leaf.FIT }; Leaf.TURN2 -> if (sheet.off == 0) { sounds.good(); Leaf.MEND } else { sounds.thud(); Leaf.MISS }; else -> { sounds.pop(); Leaf.TWICE } } }
    fun spin(by: Double) { turned = (turned + by).coerceIn(-180.0, 180.0); ang.set(turned); if (abs(turned) > 174) { val s = if (turned > 0) 180.0 else -180.0; ang.set(s); turned = s; land() } }
    val way = tilt?.turn; LaunchedEffect(way != null && abs(way) > 150, way != null && abs(way) < 60, leaf) { if (way != null && abs(way) > 150 && turns() && !stage.moving) { upside = true; ang.set(180.0); land() } else if (upside && way != null && abs(way) < 60) upside = false }
    fun mend(v: Double, exact: Boolean = false) { val q = v.roundToInt().toDouble().coerceIn(t1 - 20.0, t1 + 20.0); val to = if (!exact && abs(v - t1) < 1.2) t1.toDouble() else q; // a finger is helped home, a button moves one whole degree
        if (to != t2) { t2 = to; if (to == t1.toDouble()) { sounds.good(); buzz() } } }
    fun renew() { n++; leaf = plan[n].first; t2 = (plan[n].t + plan[n].off).toDouble(); ang.set(0.0); turned = 0.0; colour = null; stage.asked() }
    val how = if (tilt?.turn != null && !stage.moving) "Pull it round, or turn the phone upside down." else "Pull it round like a wheel."
    val say = when (leaf) { Leaf.COLOUR -> "This film lies on a print of two 'parallel' lines." to "Colour one of the ringed corners."; Leaf.TURN -> "Turn the film 'half round' on its pin." to how
        Leaf.FIT -> "Every line lies on a line again, but your colour has moved!" to "This one is '${corner(colour ?: Place.AL, t1)}°' too: 'alternate' corners."
        Leaf.BET -> if (n == 0) "Turn this film 'half round' on its pin: will it fit its print again?" to "No promise here, only the two corners." else "After half a turn, will this film fit its print again?" to if (far == Place.BR) "No arrows now, only the two corners." else "Look where the two corners sit now."
        Leaf.TURN2 -> "Turn the film 'half round', and see." to how; Leaf.MISS -> (if (far == Place.BR) "It does 'not' fit: one corner is ${abs(sheet.off)}° bigger than the other." else "It does 'not' fit: the corners make ${t1 + corner(far, t2.roundToInt())}°, not 180°.") to "So these two lines meet somewhere."
        Leaf.MEND -> if (t2 == t1.toDouble()) (if (sheet.off == 0) "It fits: " else "Now it fits: ") + (if (far == Place.BR) "the corners are equal, so the lines 'never' meet." else "the corners make 180°, so the lines 'never' meet.") to (if (sheet.off == 0) "Turn the upper line a little, and see." else null) else "Turn the upper line of the print, until the film fits." to "Both have the same lines, so both change."
        Leaf.GUESS -> "If these lines met at the flag, where would 'half a turn' put it?" to "Tap the place, then turn the film."; Leaf.TURN3 -> "Turn the film 'half round', flag and all." to how
        Leaf.TWICE -> (if (guess == 0) "There, and the film fits: so they would meet on the 'other' side too." else "It lands here, and the film fits: so they would meet here too.") to "Two lines, and both go through two flags?"
        Leaf.STRAIGHT -> if (pull.f > 0.97f) "Pulled straight, they are 'one' line: two lines cannot meet twice." to "So they do not meet even once." else "Real lines are straight. Pull these two straight." to null }
    fun keep() = stage.done(Keepsake("Turn the picture half round about the middle. If two lines are 'parallel', it fits again, so 'alternate' corners are equal.", "∠1 = ∠2 ⇔ a ∥ b", plan.last().let { s -> val c = "${s.t}° and ${corner(s.far, s.t + s.off)}°"; if (s.off == 0) "$c fitted: those lines never meet." else "$c did not fit: those lines meet." }))
    Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (upside) 180f else 0f }) { Vale(say.first, say.second, TABLE, Color(0xFF33230B), Color(0xFF7A2E00), foot = 114.dp /* room for a line of symbols, so that the print never shifts under the finger that turned it */, pad = { when (leaf) {
        Leaf.COLOUR -> Go("Turn the film", colour != null) { leaf = Leaf.TURN }; Leaf.TURN, Leaf.TURN2, Leaf.TURN3 -> Card("Half turn", on = !ang.busy) { ang.walk(180.0, 1300) { land() } }
        Leaf.GUESS -> Go("Turn the film", guess != null) { leaf = Leaf.TURN3 }
        Leaf.FIT -> { Sum("${corner(colour ?: Place.AL, t1)}° = ${corner(colour ?: Place.AL, t1)}°"); Go("Next print") { renew() } }
        Leaf.BET -> Row2 { for ((x, s) in listOf(true to "It will fit", false to "It will not")) Card(s, size = 18f) { bet = x; val q = EverMeet(Place.AL, t1, far, corner(far, t2.roundToInt()), 88, 88, b); stage.answered(q, if (x) EverMeet.NEVER else EverMeet.MEET, guess = 0.5, look = lookOf(b, t1.toDouble(), t2, marked = false), stage = 3, turned = 180.0); leaf = Leaf.TURN2 } }
        Leaf.MISS -> { Sum(if (far == Place.BR) "${corners.first}° ≠ ${corners.second}°" else "${corners.first}° + ${corners.second}° = ${t1 + corner(far, t2.roundToInt())}°"); if (stage.depth >= 3) Go("Make it fit") { leaf = Leaf.MEND } else Go("Keep this") { keep() } }
        Leaf.MEND -> Row2 { Card("↺ 1°", says = "Turn the upper line 1 degree left") { mend(t2 + 1, true) }; Go(if (last) "Keep this" else "Next print", t2 == t1.toDouble()) { if (last) keep() else renew() }; Card("1° ↻", says = "Turn the upper line 1 degree right") { mend(t2 - 1, true) } }
        Leaf.TWICE -> Go("Look at them") { leaf = Leaf.STRAIGHT }; Leaf.STRAIGHT -> if (pull.goal > 0.97) Go("Next print") { renew() } else Card("Pull them straight") { pull.walk(1.0, 1100) { sounds.good() } } } }) { w, h -> val den = LocalDensity.current; val u = den.density * min(1f, h.value / 340); val size = with(den) { Size(w.toPx(), h.toPx()) }; val mid = Offset(size.width / 2, size.height / 2); val s = min(size.width - 28 * u, size.height - 22 * u); val half = min(s * 0.24f, 80 * u); val up = ray(b); val c1 = mid - up * half; val c2 = mid + up * half
        val knob = if (leaf == Leaf.MEND) c2 - ray(b + t2) * (92 * u) else mid + ray(36 + ang.at) * (s * 0.5f)
        /** Where the flag stands, and three places where half a turn might put it: 0 is straight across the pin. */
        val flagAt = mid + ray(east) * (s * 0.40f); fun spot(k: Int) = mid + ray(east + 90 + 90 * (if (k == 0) 1 else if (k == 1) 0 else 2)) * (s * (if (k == 0) 0.40f else 0.35f))
        fun ring(p: Place) = (if (p.ahead) c1 else c2) + ray(b + p.middle(first.toDouble())) * seat(p.by(first.toDouble()), u, 24f, 46f, 66f)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(HalfSeen(leaf.name, t1, t2, turned, mid, knob, b, u, far, n)) }.finger({ at -> onLine = leaf == Leaf.MEND; when (leaf) { Leaf.COLOUR, Leaf.GUESS, Leaf.STRAIGHT -> true; Leaf.TURN, Leaf.TURN2, Leaf.TURN3 -> { ang.set(turned); true }; Leaf.MEND -> { grab = t2 - step(b, dirOf(c2 - at)); (at - knob).getDistance() < 80 * u }; else -> false } },
            { at, by -> if (turning) { val was = at - by; if ((at - mid).getDistance() > 24 * u && (was - mid).getDistance() > 12 * u) spin(step(dirOf(was - mid), dirOf(at - mid))) } else if (leaf == Leaf.MEND) { if (onLine) mend(t1 + step(t1.toDouble(), norm(step(b, dirOf(c2 - at)) + grab))) } else if (leaf == Leaf.STRAIGHT) { pull.set((pull.goal + by.getDistance() / (150 * u)).coerceAtMost(1.0)); if (pull.goal >= 1.0) sounds.good() } },
            { at, tapped -> if (leaf == Leaf.COLOUR && tapped) Place.entries.minBy { (ring(it) - at).getDistance() }.let { if ((ring(it) - at).getDistance() < 44 * u) { colour = it; sounds.pop() } } else if (leaf == Leaf.GUESS && tapped) (0..2).minBy { (spot(it) - at).getDistance() }.let { if ((spot(it) - at).getDistance() < 48 * u) { guess = it; sounds.pop() } } })) {
            val measured = sheet.first != Leaf.COLOUR && leaf != Leaf.STRAIGHT
            Canvas(Modifier.fillMaxSize()) { val tl = mid - Offset(s / 2, s / 2); val box = Size(s, s); drawRoundRect(Color(0x33402000), tl + Offset(0f, 5 * u), box, CornerRadius(10 * u)); drawRoundRect(PRINT, tl, box, CornerRadius(10 * u))
                clipRect(tl.x, tl.y, tl.x + s, tl.y + s) { if (leaf == Leaf.STRAIGHT || leaf == Leaf.TWICE) { if (leaf == Leaf.TWICE) { rule(c1, b + t1, PALE, 9 * u); rule(c2, b + t2, PALE, 9 * u); rule(mid, b, PALE.copy(alpha = 0.75f), 9 * u) } } else { rule(c1, b + t1, PALE, 9 * u); rule(c2, b + t2, PALE, 9 * u); rule(mid, b, PALE.copy(alpha = 0.75f), 9 * u) }
                    if (leaf == Leaf.FIT) colour?.let { p -> fan(if (p.ahead) c1 else c2, b + p.from(first.toDouble()), p.by(first.toDouble()), 34 * u, 0, u, PALE) }
                    if (sheet.first == Leaf.COLOUR) for (c in listOf(c1, c2)) arrow(c + ray(b + t1) * (-60 * u), b + t1, u)
                    if (measured) { fan(c1, b + Place.AL.from(t1.toDouble()), t1.toDouble(), 34 * u, 0, u, LIME); fan(c2, b + far.from(t2), far.by(t2), 34 * u, far.kind, u, LIME) }
                    if (leaf == Leaf.MISS || leaf == Leaf.MEND) { bare(c1, b + t1, t2 - t1, 120 * u, u); bare(c1, b + t1 + 180, t2 - t1, 120 * u, u) } }
                // The film: the same lines in amber, turned about the pin.
                val a = ang.at; if (leaf != Leaf.STRAIGHT) rotate(-a.toFloat(), mid) { drawRoundRect(Color(0x22FFFFFF), tl, box, CornerRadius(10 * u)); drawRoundRect(Color(0xCCFFFFFF), tl, box, CornerRadius(10 * u), style = Stroke(1.6f * u)); clipRect(tl.x, tl.y, tl.x + s, tl.y + s) { colour?.let { p -> if (leaf <= Leaf.FIT) fan(if (p.ahead) c1 else c2, b + p.from(first.toDouble()), p.by(first.toDouble()), 40 * u, 0, u, AMBER) }
                        rule(c1, b + t1, AMBER, 3.6f * u); rule(c2, b + t2, AMBER, 3.6f * u); rule(mid, b, AMBER, 3.6f * u) }
                    if (turning || leaf == Leaf.COLOUR && colour != null) { val g = mid + ray(36.0) * (s * 0.5f); drawCircle(Color(0x44402000), 22 * u, g + Offset(0f, 2 * u)); drawCircle(AMBER, 19 * u, g); drawCircle(Color(0xFF7A4A00), 19 * u, g, style = Stroke(2f * u)); for (k in -1..1) drawLine(Color(0xFF7A4A00), g + ray(126.0) * (9 * u) + ray(36.0) * (5f * k * u), g - ray(126.0) * (9 * u) + ray(36.0) * (5f * k * u), 2f * u, StrokeCap.Round) } }
                val west = mid * 2f - flagAt
                if (leaf == Leaf.GUESS || leaf == Leaf.TURN3) for (k in 0..2) { val at = spot(k); drawCircle(Color.White.copy(alpha = if (k == guess) 0.55f else 0.16f), 19 * u, at); drawCircle(Color.White, 19 * u, at, style = Stroke((if (k == guess) 3.4f else 2f) * u, pathEffect = if (k == guess) null else dashes(6 * u, 5 * u))); if (k == guess) drawCircle(AMBER, 7 * u, at) else if (guess == null) beckon(at, u * 0.8f, t.value + k * 0.5f, Color.White) }
                if (leaf == Leaf.GUESS || leaf == Leaf.TURN3 || leaf == Leaf.TWICE) { flag(flagAt, u * 1.2f, PINK); if (leaf != Leaf.GUESS) flag(mid + ray(east + a) * (s * 0.40f), u * 1.2f, AMBER) }
                if (leaf == Leaf.STRAIGHT) { val sag = (1 - pull.f) * s * 0.26f; for ((k, col) in listOf(-1f to PALE, 1f to AMBER)) drawPath(shaped { moveTo(west.x, west.y); val m = mid + ray(east + 90) * (-k * 2 * sag); quadraticTo(m.x, m.y, flagAt.x, flagAt.y) }, col, style = Stroke((if (k < 0) 9f else 4f) * u, cap = StrokeCap.Round)); flag(flagAt, u * 1.2f, PINK); flag(west, u * 1.2f, PINK); if (pull.f < 0.05f) { beckon(mid + ray(east + 90) * sag, u, t.value, PALE); beckon(mid - ray(east + 90) * sag, u, t.value, AMBER) } }
                else { drawCircle(Color(0xFF7A2E00), 7 * u, mid); drawCircle(Color(0xFFFFE6B8), 3 * u, mid - Offset(1.5f * u, 1.5f * u)) }
                if (leaf == Leaf.COLOUR) for (p in Place.entries) { val at = ring(p); if (p == colour) plate(set, "${corner(p, first)}°", at, 18f, Color.White, AMBER) else { drawCircle(Color.White.copy(alpha = 0.22f), 16 * u, at); drawCircle(Color.White, 16 * u, at, style = Stroke(2.2f * u)); if (colour == null) beckon(at, u * 0.8f, t.value + p.ordinal * 0.4f, Color.White) } }
                if (leaf == Leaf.TURN || leaf == Leaf.FIT) colour?.let { p -> val v = ring(p) - mid; plate(set, "${corner(p, first)}°", mid + ray(dirOf(v) + a) * v.getDistance(), 18f, Color.White, AMBER); if (leaf == Leaf.FIT) plate(set, "${corner(p, first)}°", ring(p), 18f, Color(0xFFDDEBFA), PRINT) }
                if (measured) { plate(set, "${corners.first}°", c1 + ray(b + t1 / 2.0) * seat(t1.toDouble(), u, 24f, 50f, 70f), 18f, Color(0xFFF1FFD6), Color(0xFF4F7A00)); plate(set, "${corners.second}°", c2 + ray(b + far.middle(t2)) * seat(far.by(t2), u, 24f, 50f, 70f), 18f, Color(0xFFF1FFD6), Color(0xFF4F7A00)) }
                if (leaf == Leaf.MEND && t2 != t1.toDouble()) beckon(knob, u, t.value, Color.White); if (leaf == Leaf.MEND) { drawCircle(Color.White, 13 * u, knob); drawCircle(PRINT, 9.5f * u, knob) }
                if (turning && ang.at == 0.0) beckon(knob, u * 1.2f, t.value, Color(0xFF7A4A00)) }
            if (leaf == Leaf.COLOUR) for (p in Place.entries) QuietSpot("Colour the corner ${if (p.ahead) "above the lower line" else "below the upper line"}, ${if (p.left) "left" else "right"}", ring(p)) { colour = p; sounds.pop() }
            if (leaf == Leaf.GUESS) for (k in 0..2) QuietSpot("The ring at the ${SIDES[((norm(dirOf(spot(k) - mid)) + 22.5) / 45).toInt() % 8]}", spot(k)) { guess = k; sounds.pop() } } } } }
private val SIDES = listOf("right", "upper right", "top", "upper left", "left", "lower left", "bottom", "lower right"); private val PINK = Color(0xFFFF6FA3)

private fun DrawScope.rule(c: Offset, deg: Double, color: Color, w: Float) { within(c, ray(deg))?.let { (a, b) -> drawLine(color, c + ray(deg) * a, c + ray(deg) * b, w) } }
private fun DrawScope.arrow(at: Offset, deg: Double, u: Float) { val d = ray(deg); val n = Offset(d.y, -d.x); for ((c, w) in listOf(PRINT to 9f, LIME to 4f)) for (k in -1..1 step 2) drawLine(c, at + d * (6 * u), at - d * (5 * u) + n * (k * 9 * u), w * u, StrokeCap.Round) }
