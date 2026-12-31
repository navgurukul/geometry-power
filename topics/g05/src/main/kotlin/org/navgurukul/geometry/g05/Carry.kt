package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.roundToInt

/** True once somebody has been quiet for [seconds] since [key] changed. */
@Composable internal fun quietFor(seconds: Int, vararg key: Any?): Boolean { var on by remember(*key) { mutableStateOf(false) }; LaunchedEffect(*key) { delay(seconds * 1000L); on = true }; return on }

/** Where someone says two tracks meet. */
internal enum class Bet(val words: String) { LEFT("They meet on the left"), NEVER("They never meet"), RIGHT("They meet on the right"); companion object { fun of(m: Meeting?) = if (m == null) NEVER else if (m.left) LEFT else RIGHT } }
@Composable internal fun Bets(now: Bet?, on: Boolean = true, pick: (Bet) -> Unit) = Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) { for (b in Bet.entries) Card(when (b) { Bet.LEFT -> "They meet on the left"; Bet.NEVER -> "Never"; Bet.RIGHT -> "They meet on the right" }, Modifier.weight(if (b == Bet.NEVER) 0.72f else 1f).fillMaxHeight(), now == b, on, 16f, b.words) { pick(b) } }

/** How far out two tracks meet, on both sides of the road, from 50 m to 5 km. Each step to the side is ten times as far. */
@Composable
internal fun Ribbon(m: Meeting?, modifier: Modifier = Modifier) { val set = rememberGeo()
    Canvas(modifier.fillMaxWidth().height(58.dp).testTag("ribbon").semantics { contentDescription = if (m == null) "They never meet" else "They meet ${metres(m.out)} away on the ${if (m.left) "left" else "right"}"; shows(m?.out ?: -1.0) }) { val u = density; val y = 42 * u; val mid = size.width / 2; val half = mid - 26 * u
        fun at(out: Double) = (((log10(out) - log10(50.0)) / 2).coerceIn(0.0, 1.0) * (half - 26 * u)).toFloat() + 26 * u
        drawLine(Color.White.copy(alpha = 0.75f), Offset(8 * u, y), Offset(size.width - 8 * u, y), 15 * u, StrokeCap.Round); drawLine(Dawn.road, Offset(mid, y - 11 * u), Offset(mid, y + 11 * u), 9 * u); drawLine(Dawn.dash, Offset(mid, y - 9 * u), Offset(mid, y + 9 * u), 1.4f * u)
        for (s in -1..1 step 2) for ((d, w) in listOf(50.0 to "50 m", 500.0 to "500 m", 5000.0 to "5 km")) { val x = mid + s * at(d); drawLine(Dawn.soft, Offset(x, y - 5 * u), Offset(x, y - 1 * u), 1.5f * u); val b = set.set(w, sans(12.sp, Dawn.ink)); b.draw(this, Offset((x - b.w / 2).coerceIn(4 * u, size.width - b.w - 4 * u), y + 0.5f * u)) }
        if (m == null) plate(set, "never", Offset(mid, 14 * u), 19f, Color(0xFF1F6F4A), Color(0xFF0F4A30), Color.White)
        else { val x = mid + (if (m.left) -1 else 1) * at(m.out); drawLine(Dawn.gap, Offset(x, 24 * u), Offset(x, y - 2 * u), 2.4f * u, StrokeCap.Round); plate(set, metres(m.out), Offset(x, 14 * u), 17f) } } }

private enum class Beat { BET, FIT, CARRY, GAP, LIFT, CLOSE, SPOTS, PAINT, END }

/** What a test may want to know about this scene: where things are, in pixels of the scene. */
internal class CarrySeen(val beat: String, val t1: Int, val t2: Double, val first: Offset, val second: Offset, val knob: Offset, val bearing: Double, /** Where the upper corner was measured, for somebody who comes back. */ val spot: Place? = null)

/**
 * The signature: fit a stiff brass corner on one track, carry it along the road, and see at the second crossing whether, where and how sharply the tracks meet.
 * Who comes back stronger starts elsewhere: both corners are measured, in two different places, and the bet is made from the numbers alone. Only then is the corner carried, to see.
 */
@Composable
internal fun CarryWay(stage: Stage) {
    val sharp = stage.depth >= 2; val t1 = remember { (if (stage.rng.nextBoolean()) stage.rng.nextInt(54, 75) else stage.rng.nextInt(106, 127)) }; val off = remember { (if (sharp) listOf(-5, -4, -3, 3, 4, 5) else listOf(-7, -6, -5, 5, 6, 7)).random(stage.rng) }; val b = remember { stage.bearing(t1.toDouble(), (t1 + off).toDouble()) }
    /** The upper corner that somebody measured: never in the same place as the lower one. */
    val spot = remember { listOf(Place.BL, Place.AR, Place.BR).random(stage.rng) }; val told = corner(spot, t1 + off)
    var beat by remember { mutableStateOf(Beat.BET) }; var bet by remember { mutableStateOf<Bet?>(null) }; var bet2 by remember { mutableStateOf<Bet?>(null) }
    var arm by remember { mutableDoubleStateOf(if (sharp) t1.toDouble() else if (t1 < 90) t1 + 40.0 else t1 - 40.0) }; var t2 by remember { mutableDoubleStateOf((t1 + off).toDouble()) }
    val slide = rememberEase(0.0, stage.still); var reached by remember { mutableDoubleStateOf(0.0) }; val z = rememberEase(0.0, stage.still); val fog = rememberEase(1.0, stage.still); val go = rememberEase(0.0, stage.still)
    var place by remember { mutableStateOf(Place.AL) }; val k1 = rememberEase(1.0, stage.still); val k2 = rememberEase(1.0, stage.still); var been by remember { mutableStateOf(setOf(Place.AL)) }
    val paint = remember { mutableStateMapOf<Pair<Int, Place>, Int>() }; var took by remember { mutableStateOf(Beat.BET) }; var brush by remember { mutableIntStateOf(-1) }; var slip by remember { mutableStateOf<Pair<Pair<Int, Place>, Int>?>(null) }; val slipping = rememberEase(0.0, stage.still); var wrong by remember { mutableStateOf<Pair<Place, Int>?>(null) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var held by remember { mutableStateOf(false) }; var grab by remember { mutableDoubleStateOf(0.0) }
    val meets = meeting(t1.toDouble(), t2); val bent = abs(t2 - t1); val named = sharp; val rest = 180 - t1; val slow = quietFor(9, beat, held)

    fun lock() { arm = t1.toDouble(); buzz(); sounds.note(523.0); beat = Beat.CARRY }
    fun carried() { slide.set(1.0); reached = 1.0; buzz(); sounds.thud(); if (!sharp) stage.asked(); beat = Beat.GAP }
    /** The bet that counts: at first after the gap was seen, later from two numbers and nothing else. */
    fun bets(x: Bet) { val q = if (sharp) EverMeet(Place.AL, t1, spot, told, 88, 88, b) else EverMeet(Place.AL, t1, Place.AL, t1 + off, 88, 88, b); val right = x == Bet.of(meets); stage.answered(q, if (x == Bet.NEVER) EverMeet.NEVER else if (right) EverMeet.MEET else "meet, on the other side", right, hints = if (sharp) 0 else 1, guess = 0.33, look = lookOf(b, t1.toDouble(), t2, marked = false), stage = 2) }
    fun turnTo(v: Double) { val q = (v * 2).roundToInt() / 2.0; val to = if (abs(q - t1) <= 0.5) t1.toDouble() else q.coerceIn(t1 - 14.0, t1 + 14.0); if (to != t2) { t2 = to; if (to == t1.toDouble()) { buzz(); sounds.good() } } }
    fun lay(p: Place) { place = p; been = been + p; sounds.pop(); k1.walk(if (p == Place.AL || p == Place.AR) 1.0 else -1.0, 520); k2.walk(if (p == Place.BR || p == Place.AR) -1.0 else 1.0, 520) }
    fun colour(c: Pair<Int, Place>) { if (beat != Beat.PAINT || c in paint || brush < 0) return
        if (brush == c.second.kind) { paint[c] = brush; buzz(); sounds.note(if (brush == 0) 523.0 else 392.0, 200); if (paint.size == 8) { sounds.good(); val q = OtherCorner(t1, Place.AL, wrong?.first ?: Place.BL, true, false); stage.answered(q, "${wrong?.second ?: q.truth}", hints = 1, guess = 0.1, look = lookOf(b, t1.toDouble()), stage = 2, turned = if (q.to == Place.BR) 180.0 else 0.0); beat = Beat.END } }
        else { if (c.first == 2 && wrong == null) wrong = c.second to (if (brush == 0) t1 else rest); slip = c to brush; slipping.set(1.0); slipping.walk(0.0, 2200); sounds.thud() } }

    val say = when (beat) {
        Beat.BET -> (if (sharp) "With corners of '$t1°' and '$told°', will these tracks 'ever' meet?" else "Will these two tracks 'ever' meet, out in the mist?") to "Plant a flag on that side, or say 'never'."
        Beat.FIT -> "Pull the brass arm until it lies along the track." to if (slow) "Take the round knob and turn it." else null
        Beat.CARRY -> "Slide this '$t1°' corner up the road." to "Its arms are 'stiff': they cannot turn."
        Beat.GAP -> if (sharp) "The corner here is '${abs(off)}° ${if (off < 0) "smaller" else "bigger"}' than the one you carried." to (if (spot.kind == 1) "Beside $told° a straight road leaves ${t1 + off}°." else "Straight through from it is $told° too.") else if (bet2 == null) "The corner here is '${bent.roundToInt()}° ${if (off < 0) "smaller" else "bigger"}' than the one you carried." to "Bet again: will the tracks meet?" else "Now lift the mist, and see." to null
        Beat.LIFT -> if (z.goal < 1) "" to null else "They meet '${metres(meeting(t1.toDouble(), (t1 + off).toDouble())!!.out)}' away, on the ${if (off > 0) "left" else "right"}." to "The corner there is '${abs(off)}°': the gap you saw."
        Beat.CLOSE -> if (t2 == t1.toDouble()) "The gap is shut, so they 'never' meet: they are 'parallel'." to "Pull on a little, and watch where they meet." else if (meets!!.left == (off > 0)) "Shut the gap: pull the upper track." to "Watch where the tracks meet." else "Now they meet on the 'other' side!" to "Bring it back to where they never meet."
        Beat.SPOTS -> when (place) { Place.AL -> (if (named) "Carried along the road, it fits: 'corresponding' corners." else "Carried along the road, it fits: the 'same place' at each crossing.") to "Push the keeper through to another ring."
            Place.BR -> (if (named) "Pushed straight through, it still fits: 'alternate' corners." else "Pushed 'straight through', it still fits.") to "Its arms still lie along the same two lines."
            else -> (if (named) "What is left of the straight road: 'co-interior' corners." else "'Beside' it is only what is left of the straight road.") to "A straight road is 180°." }
        Beat.PAINT -> (slip?.takeIf { slipping.f > 0.02f }?.let { (c, k) -> if (c.second.kind == 0 == (t1 < 90)) "'${if (k == 0) t1 else rest}°' is too wide for that corner." else "'${if (k == 0) t1 else rest}°' leaves a bare gap in that corner." } ?: if (brush < 0) "Colour all eight corners: first pick a size." else "Now tap every corner that '${if (brush == 0) t1 else rest}°' fits.") to null
        Beat.END -> "Eight corners, and only 'two' sizes." to "One corner told you all the others."
    }
    Vale(say.first, say.second, foot = (if (LocalDensity.current.fontScale > 1.15f) 143 else 126).dp /* as high as the tallest set of buttons, so that the land never shifts when a drag brings new ones */, fog = { fog.f }, pad = {
        when (beat) {
            Beat.BET -> { Bets(bet) { bet = it; sounds.pop() }; Go(if (sharp) "Carry it and see" else "Look closer", bet != null) { if (sharp) { bets(bet!!); beat = Beat.CARRY } else beat = Beat.FIT } }
            Beat.FIT -> Row2 { Card("↺ 5°", says = "Turn the arm 5 degrees left") { arm = (arm + 5).coerceAtMost(172.0); if (abs(arm - t1) <= 3) lock() }; Card("5° ↻", says = "Turn the arm 5 degrees right") { arm = (arm - 5).coerceAtLeast(8.0); if (abs(arm - t1) <= 3) lock() } }
            Beat.CARRY -> Card("Carry on") { val to = min(1.0, slide.goal + 1 / 6.0 + 1e-6); slide.walk(to, 420) { reached = maxOf(reached, to); if (to >= 0.99) carried() } }
            Beat.GAP -> { if (!sharp) Bets(bet2) { bet2 = it; sounds.pop() }; Go("Lift the mist", sharp || bet2 != null) { if (!sharp) bets(bet2!!)
                beat = Beat.LIFT; fog.walk(0.0, 1500); z.walk(1.0, 2400); go.walk(1.0, 2700) { sounds.thud() } } }
            Beat.LIFT -> Go("Back to the road", !z.busy) { beat = Beat.CLOSE; z.walk(0.0, 1400); fog.walk(1.0, 1500) }
            Beat.CLOSE -> { Ribbon(meets); Row2 { Card("↺ 1°", says = "Turn the upper track 1 degree left") { turnTo(t2 + 1) }; Go("Go on", t2 == t1.toDouble()) { beat = Beat.SPOTS }; Card("1° ↻", says = "Turn the upper track 1 degree right") { turnTo(t2 - 1) } } }
            Beat.SPOTS -> { Sum(if (place == Place.BL) "$t1° + $rest° = 180°" else "$t1° = $t1°"); Go("Go on", been.size == 3) { beat = Beat.PAINT; paint[1 to Place.AL] = 0 } }
            Beat.PAINT -> Row2 { Card("$t1°", Modifier.testTag("brush0"), brush == 0, size = 22f, says = "Size $t1 degrees, plain") { brush = 0 }; Card("$rest°", Modifier.testTag("brush1"), brush == 1, size = 22f, says = "Size $rest degrees, striped") { brush = 1 } }
            Beat.END -> { Sum("a ∥ b"); Go("Keep this") { stage.done(Keepsake("Carry a corner along the line that crosses. If it fits again, the lines are 'parallel': same direction, same gap, never meet.", "∠1 = ∠2 ⇔ a ∥ b", "$t1° at both crossings: never. ${abs(off)}° apart: they met ${metres(meeting(t1.toDouble(), (t1 + off).toDouble())!!.out)} away.")) } }
        } }) { w, h ->
        val d = LocalDensity.current; val u = d.density * min(1f, h.value / 340); val size = with(d) { Size(w.toPx(), h.toPx()) }; val up = ray(b); val mid = Offset(size.width / 2, size.height / 2); val apart = min(182 * u, size.height * 0.52f)
        val near = View(P.O, apart / 40); val p1 = P.polar(-20.0, b); val p2 = P.polar(20.0, b); val real = remember(b) { meeting(t1.toDouble(), (t1 + off).toDouble())!!.let { m -> p1 + P.polar(m.out * (if (m.left) 1 else -1), b + t1) } }
        val far = View.of(listOf(p1, p2, real, real + (real - p1) * 0.12), size, 46 * u); val c1 = mid - up * (apart / 2); val c2 = mid + up * (apart / 2); val knobAt = if (beat == Beat.CLOSE) c2 - ray(b + t2) * (92 * u) else c1 + ray(b + arm) * (76 * u); val side = ray(b + 90)
        fun corner(c: Pair<Int, Place>) = (if (c.first == 1) c1 else c2) + ray(b + c.second.middle(t1.toDouble())) * seat(c.second.by(t1.toDouble()), u, 22f, 46f, 70f)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(CarrySeen(beat.name, t1, t2, c1, c2, knobAt, b, spot.takeIf { sharp })) }.finger(onDown = { at -> took = beat; val ok = when (beat) {
                Beat.BET -> abs((at - mid) dot side) > 60 * u
                Beat.FIT -> (at - knobAt).getDistance() < 60 * u || (at - c1).getDistance() < 80 * u; Beat.CARRY -> (at - (c1 + up * (slide.goal * apart))).getDistance() < 95 * u
                Beat.CLOSE -> (at - knobAt).getDistance() < 70 * u; Beat.SPOTS -> (at - c2).getDistance() < 120 * u; Beat.PAINT -> true; else -> false }
            if (ok) { held = true; grab = when (beat) { Beat.FIT -> arm - step(b, dirOf(at - c1)); Beat.CLOSE -> t2 - step(b, dirOf(c2 - at)); else -> 0.0 } }; ok },
            onMove = { at, by -> if (beat == took) when (beat) { // one touch does one step
                Beat.FIT -> { arm = norm(step(b, dirOf(at - c1)) + grab).let { if (it > 270) 6.0 else it }.coerceIn(6.0, 174.0); if (abs(arm - t1) < 1.5) lock() }
                Beat.CARRY -> { val to = (slide.goal + (by dot up) / apart).coerceIn(0.0, 1.0); slide.set(to); reached = maxOf(reached, to); if (to > 0.985) carried() }
                Beat.CLOSE -> turnTo(t1 + step(t1.toDouble(), norm(step(b, dirOf(c2 - at)) + grab)))
                else -> Unit } },
            onUp = { at, tapped -> held = false; when (beat) {
                Beat.BET -> { bet = if ((at - mid) dot side > 0) Bet.LEFT else Bet.RIGHT; sounds.pop() }
                Beat.FIT -> if (abs(arm - t1) < 5) lock()
                Beat.SPOTS -> listOf(Place.AL, Place.BR, Place.BL).minBy { (corner(2 to it) - at).getDistance() }.let { if ((corner(2 to it) - at).getDistance() < 62 * u && it != place) lay(it) }
                Beat.PAINT -> if (tapped) paintable.minBy { (corner(it) - at).getDistance() }.let { if ((corner(it) - at).getDistance() < 40 * u) colour(it) }
                else -> Unit } })) {
            // The land, then mist, then everything that is held in the hand.
            Canvas(Modifier.fillMaxSize()) { val v = View.fly(near, far, z.f); val plot = v.plot(size); val a1 = plot.at(p1); val a2 = plot.at(p2); val thin = 1f - 0.5f * z.f; val lie2 = if (beat <= Beat.LIFT) (t1 + off).toDouble() else t2
                if (sharp && beat <= Beat.LIFT && z.f < 0.5f) { val k = 1 - 2 * z.f; if (beat == Beat.BET) fan(a1, b, t1.toDouble(), arc(t1.toDouble(), u), 0, u, alpha = k); fan(a2, b + spot.from(lie2), spot.by(lie2), arc(spot.by(lie2), u), spot.kind, u, alpha = k) }
                if (beat >= Beat.CARRY && z.f < 0.5f && beat != Beat.PAINT && beat != Beat.END) fan(a1, b, t1.toDouble(), 40 * u, 0, u, alpha = 1 - 2 * z.f)
                if (beat == Beat.SPOTS) { if (place == Place.BL) fan(a2, b, t1.toDouble(), 34 * u, 0, u, alpha = 0.45f); fan(a2, b + place.from(t1.toDouble()), place.by(t1.toDouble()), 44 * u, place.kind, u, alpha = k1.f.let { abs(it) }.coerceIn(0f, 1f)) }
                if (beat >= Beat.PAINT) for ((c, k) in paint) fan(if (c.first == 1) a1 else a2, b + c.second.from(t1.toDouble()), c.second.by(t1.toDouble()), 42 * u, k, u)
                lane(Skin.TRACKS, a1, b + t1, u, thin = thin); lane(Skin.TRACKS, a2, b + lie2, u, thin = thin); crossing(Skin.TRACKS, a1, b, u, thin)
                if (z.f > 0.9f) { val m = plot.at(real); val back = if (off > 0) 180.0 else 0.0; drawCircle(Dawn.gap, 26 * u, m, style = Stroke(2.4f * u)); bare(m, b + t1 + back, off.toDouble(), min(130 * u, (m - a1).getDistance() * 0.5f), u) } }
            Mist({ fog.f }, { t.value }) { val v = View.fly(near, far, z.f).plot(size); val grow = 1f + 3 * z.f; listOf(Clear(v.at(p1), 104 * u * grow), Clear(v.at(p2), 104 * u * grow)) }
            Canvas(Modifier.fillMaxSize()) { val v = View.fly(near, far, z.f); val plot = v.plot(size); val a1 = plot.at(p1); val a2 = plot.at(p2); val hide = (1 - 2.5f * z.f).coerceIn(0f, 1f)
                if (beat == Beat.CARRY || beat == Beat.GAP) { var s = 24 * u; val end = (maxOf(reached, slide.at) * apart).toFloat(); while (s <= end) { val c = c1 + up * s; drawLine(Dawn.brass.copy(alpha = 0.55f), c, c + ray(b + t1) * (76 * u), 2.4f * u, StrokeCap.Round); s += 24 * u } }
                if (beat == Beat.CARRY || beat == Beat.GAP) plate(set, "$t1°", c1 + ray(b + t1 / 2.0) * seat(t1.toDouble(), u), alpha = 1f)
                if (beat >= Beat.CLOSE && t2 == t1.toDouble() && z.f < 0.02f) for (c in listOf(a1, a2)) promise(perch(c, b + t1, 98 * u, u), b + t1, u)
                if (sharp && beat <= Beat.LIFT && hide > 0) { if (beat == Beat.BET) plate(set, "$t1°", c1 + ray(b + t1 / 2.0) * seat(t1.toDouble(), u), fill = Color.White, edge = Dawn.one); val own = (t1 + off).toDouble(); plate(set, "$told°", a2 + ray(b + spot.middle(own)) * seat(spot.by(own), u), fill = Color.White, edge = Dawn.kind(spot.kind), alpha = hide) }
                when (beat) {
                    Beat.BET -> { val f = bet; for (s in listOf(Bet.LEFT, Bet.RIGHT)) { val at = mid + side * ((if (s == Bet.LEFT) 1 else -1) * min(size.width * 0.36f, 132 * u)); if (f == s) flag(at, u * 1.25f, wave = t.value) else { drawCircle(Color.White.copy(alpha = 0.7f), 19 * u, at); drawCircle(Dawn.soft.copy(alpha = 0.8f), 19 * u, at, style = Stroke(1.8f * u, pathEffect = dashes(5 * u, 5 * u))); plateless(set, "?", at) } } }
                    Beat.FIT -> { if (!held) beckon(knobAt, u, t.value); keeper(c1, b, b + arm, u, knob = true, held = held) }
                    Beat.CARRY -> { val c = c1 + up * (slide.at * apart); if (!held && !slide.busy) beckon(c, u * 1.3f, t.value); keeper(c, b, b + t1, u) }
                    Beat.GAP, Beat.LIFT -> { if (hide > 0) { bare(a2, b + t1, off.toDouble(), 92 * u, u, hide); keeper(a2, b, b + t1, u, alpha = hide); gapPlate(set, off.toDouble(), a2, b + t1 + off, if (off > 0) 1 else -1, u, hide) }
                        (bet2 ?: bet)?.let { f -> if (f != Bet.NEVER) { val s = if (f == Bet.LEFT) 1 else -1; val at0 = mid + side * (s * min(size.width * 0.40f, 146 * u)); val truth = Bet.of(meeting(t1.toDouble(), (t1 + off).toDouble())); flag(if (z.f > 0f && f == truth) mix(at0, plot.at(real), z.f) else at0, u * 1.15f, wave = t.value) } }
                        if (z.f > 0f) { val g = go.f; for (p in listOf(p1, p2)) { val q = p + (real - p) * (g * 0.97); cart(plot.at(q), dirOf(plot.at(real) - plot.at(p)), u * 1.1f, if (p === p1) Dawn.one else Dawn.two, ramp(z.f, 0.1f, 0.4f)) } }
                        if (z.f > 0.95f) { val m = plot.at(real); plate(set, "${abs(off)}°", mix(a1, m, 0.70f) + up * (-26 * u), 19f, Dawn.gap, Color.Transparent, Color.White); plate(set, metres(meeting(t1.toDouble(), (t1 + off).toDouble())!!.out), mix(a1, m, 0.36f) - up * (30 * u)) } }
                    Beat.CLOSE -> if (hide > 0) { if (bent > 0) { bare(c2, b + t1, t2 - t1, 92 * u, u, hide); gapPlate(set, bent, c2, b + t2, if (t2 > t1) 1 else -1, u, hide) }; keeper(c2, b, b + t1, u, alpha = hide); if (!held && hide == 1f && t2 != t1.toDouble()) beckon(knobAt, u, t.value)
                        drawCircle(Dawn.rut.copy(alpha = 0.28f * hide), (if (held) 25 else 21) * u, knobAt); drawCircle(Color.White.copy(alpha = hide), 13 * u, knobAt); drawCircle(Dawn.rut.copy(alpha = hide), 10 * u, knobAt); plate(set, "$t1°", c1 + ray(b + t1 / 2.0) * seat(t1.toDouble(), u), alpha = hide) }
                    Beat.SPOTS -> { keeper(c2, b, b + t1, u, k1 = k1.f, k2 = k2.f); for (p in listOf(Place.AL, Place.BR, Place.BL)) { val at = corner(2 to p); if (p == place) plate(set, "${corner(p, t1)}°", at, fill = Color.White, edge = Dawn.kind(p.kind)) else { drawCircle(Color.White.copy(alpha = 0.8f), 17 * u, at); drawCircle(Dawn.kind(p.kind), 17 * u, at, style = Stroke((if (p in been) 1.6f else 3f) * u)); if (p !in been) beckon(at, u, t.value + p.ordinal, Dawn.kind(p.kind)) } }; plate(set, "$t1°", c1 + ray(b + t1 / 2.0) * seat(t1.toDouble(), u), fill = Color.White, edge = Dawn.one) }
                    Beat.PAINT, Beat.END -> { for (c in paintable) { val at = corner(c); val k = paint[c]; if (k != null) plate(set, "${if (k == 0) t1 else rest}°", at, 17f, Color.White, Dawn.kind(k)) else { drawCircle(Color.White.copy(alpha = 0.85f), 14 * u, at); drawCircle(Dawn.soft, 14 * u, at, style = Stroke(1.8f * u)) } }
                        slip?.takeIf { slipping.f > 0.02f }?.let { (c, k) -> val o = if (c.first == 1) c1 else c2; val need = c.second.by(t1.toDouble()); val have = if (k == 0) t1.toDouble() else rest.toDouble(); val from = b + c.second.from(t1.toDouble()); fan(o, from, min(need, have), 62 * u, k, u, alpha = slipping.f); bare(o, from + min(need, have), abs(need - have), 62 * u, u, slipping.f) } }
                } }
            // The same things for a screen reader, and for tests.
            if (beat == Beat.SPOTS) for (p in listOf(Place.AL, Place.BR, Place.BL)) QuietSpot(when (p) { Place.AL -> "Keeper as carried"; Place.BR -> "Push the keeper straight through"; else -> "The corner beside it" }, corner(2 to p)) { lay(p) }
            if (beat == Beat.PAINT) for (c in paintable) if (c !in paint) QuietSpot("Corner ${if (c.second.ahead) "above" else "below"} ${if (c.second.left) "left" else "right"}, ${if (c.first == 1) "lower" else "upper"} crossing", corner(c)) { colour(c) }
        }
    }
}
private val paintable = (1..2).flatMap { i -> Place.entries.map { i to it } }
internal fun neat(d: Double) = if (d == d.roundToInt().toDouble()) "${d.roundToInt()}" else "${(d * 10).roundToInt() / 10.0}"
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.plateless(set: org.navgurukul.geometry.kit.geo.GeoSetter, text: String, at: Offset, size: Float = 19f, color: Color = Dawn.ink) { val b = set.set(text, org.navgurukul.geometry.kit.display(size.sp, color)); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }
