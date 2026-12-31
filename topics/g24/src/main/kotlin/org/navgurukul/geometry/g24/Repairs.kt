package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Eight wrong ideas, each met by the thing it would do to a real pole, thread, floor or palm. Then one true question of the kind that shows it.

/** The family of questions in which each wrong idea would show. */
internal val SHOWS = mapOf(Bug.BIGGER to "same-lean", Bug.HALF to "lift-more", Bug.SHARE to "find-corner", Bug.TIMES to "find-side", Bug.SWAP to "name-it", Bug.ADD to "same-lean", Bug.HIGHER to "which-steeper", Bug.EYE to "tall-thing")
private val KEEP = mapOf(
    Bug.BIGGER to Keepsake("A longer pole has more metres, not steeper ones. Each metre climbs the same.", "thread ÷ pole = 0.6, on 5 m and on 15 m", "I carried one little step from the 5th metre to the 15th, and it still fitted."),
    Bug.HALF to Keepsake("Half the lift is much more than half the height, because the low part gains most.", "sin 45° = 0.71, sin 30° = 0.5", "The 10 m arm at 45° was 7.1 m high. For 5 m it had to come down to 30°."),
    Bug.SHARE to Keepsake("A sine is not the lean. It is the height of a stick 1 m long, so it is never above 1.", "sin 35° = 0.57", "I let a thread down from a 1 m stick at 35°. It took only 0.57 m."),
    Bug.TIMES to Keepsake("The sloping side is the longest. To get back to it, divide.", "pole = thread ÷ sin A", "A 3 m pole could not hold up a 6 m thread at 30°. It took 6 ÷ 0.5 = 12 m."),
    Bug.SWAP to Keepsake("Opposite is the side straight across from you. Change your corner, and it changes.", "sin A = opposite / hypotenuse", "I rolled a ball from both sharp corners, and it hit a different side each time."),
    Bug.ADD to Keepsake("Adding the same length to pole and thread bends the pole. A straight one multiplies both.", "3 × 3 = 9, as 5 × 3 = 15", "3 m of thread at 5 m. For 13 m at 15 m the pole had to bend, so it is 9 m."),
    Bug.HIGHER to Keepsake("High is not steep. Steep means: far up for the same step along.", "steepness = up / along", "3 m along, the high slope had climbed 0.75 m and the low one 2 m."),
    Bug.EYE to Keepsake("The line of sight starts at your eye, so add your eye's height.", "height = distance × tan A + eye", "With the eye on the ground the line hit 12 m. Standing up, it hit 13.5 m."))
/** An easy question that would still show [bug]. */
internal fun revealing(stage: Stage, bug: String): Quest { val pool = ArrayList<Quest>(); repeat(500) { val q = Make.one(SHOWS.getValue(bug), stage.rng, stage.world); if (bug in q.bugAnswers && q.seen) pool += q }; return pool.sortedBy { it.difficulty }.take((pool.size / 3).coerceAtLeast(1)).random(stage.rng) }

@Composable
internal fun RepairWay(stage: Stage, bug: String) { val which = if (bug in SHOWS) bug else Bug.BIGGER; var ask by remember { mutableStateOf(false) }; val q = remember { revealing(stage, which) }; val next = { ask = true }
    if (ask) AskView(stage, q) { stage.done(KEEP[which]) } else when (which) { Bug.HALF -> Boom(stage, next); Bug.SHARE -> OneStick(stage, next); Bug.TIMES -> TooShort(stage, next); Bug.SWAP -> Roll(stage, next); Bug.ADD -> Kink(stage, next); Bug.HIGHER -> Walkers(stage, next); Bug.EYE -> EyeDown(stage, next); else -> CarryStep(stage, next) } }

/** A drawing on the hill, with a finger on it. [f] fits what has to be seen. */
@Composable
private fun OnHill(stage: Stage, beat: String, area: Size, f: Field, says: String, what: Any?, spot: Pair<String, Offset>?, onFinger: ((P) -> Unit)?, draw: DrawScope.(GeoSetter, Path) -> Unit) { val den = LocalDensity.current.density; val set = rememberGeo(); val path = remember { Path() }; val hills = remember(area) { Hills(area, f.o.y, den) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(beat, f::at, what)) }.fingerFor(beat, { o -> onFinger?.invoke(f.back(o)); onFinger != null }, { o, _ -> onFinger?.invoke(f.back(o)) })) { hills.draw(this); hills.grass(this); draw(set, path) }
    if (spot != null) QuietSpot(spot.first, spot.second) {} }
@Composable private fun near(area: Size, wide: Double, high: Double): Field { val den = LocalDensity.current.density; return remember(area, wide, high) { val k = min((area.width - 66 * den) / wide, (area.height - 66 * den) / high).toFloat(); Field(Offset(34 * den, area.height - 36 * den - rise(area.height, (high * k).toFloat() + 66 * den)), k) } }

// ------------------------------------------------------------------------------------------------ bigger-share

@Composable
private fun CarryStep(stage: Stage, onNext: () -> Unit) { val t = Hue.hill; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val a = asinD(0.6); var beat by remember { mutableStateOf("CARRY") }; var s by remember { mutableDoubleStateOf(4.0) }; val fall = rememberEase(0.0, stage.still)
    fun carry(v: Double) { val n = v.coerceIn(0.0, 14.0).let { x -> if (abs(x - x.roundToInt()) < 0.2) x.roundToInt().toDouble() else x }; if (floor(n) != floor(s)) { buzz(); sounds.note(320.0, 60, 0.14f) }; s = n; if (n >= 14) { beat = "FITS"; sounds.good() } }
    Place(t, when (beat) { "CARRY" -> "Under the 5th metre fits a yellow step, '0.6 m' up. Slide it to the 'last' metre."; "FITS" -> "It fits there too. A higher metre climbs no more than a low one."; else -> if (fall.busy) "Down comes the thread ..." else "1.8 for each metre would take '27 m' of thread, but this pole takes only 9." },
        "", pads = 74, pad = { when (beat) { "CARRY" -> Stepper("Metre ${(s + 1).roundToInt()}", "One metre down", "One metre up", s > 0, s < 14) { carry((s.roundToInt() + it).toDouble()) }; "FITS" -> Go(t, "What if it were 1.8?") { beat = "TEST"; fall.go(1.0, 1200) { sounds.thud() } }; else -> Go(t, "Now one of these", !fall.busy, onTap = onNext) } }) { area -> val f = near(area, 13.2, 9.8); val u = P.polar(1.0, a); val top = f.at(u * 15.0); val foot = Offset(top.x, f.o.y)
        OnHill(stage, beat, area, f, "A 15 m pole. A step of one metre lies under metre ${(s + 1).roundToInt()}", s, if (beat == "CARRY") "The yellow step" to f.at(u * (s + 0.6)) else null, if (beat == "CARRY") { p -> carry((p dot u) - 0.5) } else null) { set, path ->
            for (i in 0 until 15) step(path, f, a, i, alpha = 0.22f); val p = f.at(u * s); val x = Offset((u.x * f.k).toFloat(), 0f); val y = Offset(0f, -(u.y * f.k).toFloat()); cane(f.o, top, 15.0); path.rewind(); path.moveTo(p.x, p.y); (p + x).let { path.lineTo(it.x, it.y) }; (p + x + y).let { path.lineTo(it.x, it.y) }; path.close(); drawPath(path, Color(0xFFFFD84A)); drawPath(path, Hue.night, style = Stroke(dp(2f))); drawLine(Hue.up, p + x, p + x + y, dp(3.4f), StrokeCap.Round)
            if (beat == "CARRY") grab(p + x * 1.0f + y * 0.2f + Offset(dp(17f), dp(6f)), top - f.o, Hue.red); label(set, "0.6 m", p + x + y / 2f + Offset(dp(if (s > 11) -44f else 40f), if (s > 11) -y.y + dp(8f) else -dp(16f)), Hue.up, Color.White, 15); if (beat == "TEST") { val v = fall.v; thread(top, (foot.y - top.y) * min(1.0, v * 2).toFloat(), stone = v <= 0.5); if (v > 0.5) { heap(path, foot, 18 * (v - 0.5) * 2, Hue.up); stone(foot + Offset(dp(18f), dp(2f))) }; if (v > 0.98) label(set, "18 m too much", foot + Offset(-dp(66f), dp(17f)), Hue.red, Color.White, 15); label(set, "9 m", (top + foot) / 2f + Offset(-dp(24f), 0f), Hue.up, Color.White) } } } }

// ------------------------------------------------------------------------------------------------ half-lift

@Composable
private fun Boom(stage: Stage, onNext: () -> Unit) { val t = Hue.level; val sounds = LocalSounds.current; val set = rememberGeo(); val den = LocalDensity.current.density; var beat by remember { mutableStateOf("LIFT") }; var a by remember { mutableDoubleStateOf(4.0) }
    fun swing(v: Double) { a = v; if (beat == "LIFT" && abs(v - 45) < 0.8) { a = 45.0; beat = "HALF"; sounds.thud() }; if (beat == "DOWN" && abs(v - 30) < 0.8) { a = 30.0; beat = "DONE"; sounds.good() } }
    val move = beat == "LIFT" || beat == "DOWN"
    Place(t, when (beat) { "LIFT" -> "This gate arm is '10 m' long. Lift it half way to upright: '45°'."; "HALF" -> "Half way up, and its tip is already '7.1 m' high, not 5."; "DOWN" -> "Bring the arm down until its tip is '5 m' high."; else -> "'30°' is enough. The first part of a lift gains most." }, "", pads = 74, pad = { when (beat) { "HALF" -> Go(t, "Next") { beat = "DOWN" }; "DONE" -> Go(t, "Now one of these", onTap = onNext); else -> Stepper("${a.roundToInt()}°", "Let it down 1°", "Lift it 1°", a > 1, a < 90, Icon.FALL to Icon.RISE) { swing((a.roundToInt() + it).toDouble()) } } }) { area -> val f = remember(area) { val k = min((area.width - 96 * den) / 10.4f, (area.height - 66 * den) / 10.4f); Field(Offset(area.width / 2 - 4.6f * k, area.height - 36 * den - rise(area.height, 10.4f * k + 66 * den)), k) }; val e = f.at(P.polar(10.0, a)); val high = 10 * sinD(a)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A gate arm of 10 m at ${a.roundToInt()}°, its tip ${len(high)} m up"; shows(Seen(beat, f::at, a)) }.fingerFor(beat, { o -> if (move) swing(angleOf(f.back(o)).coerceIn(1.0, 90.0)); move }, { o, _ -> swing(angleOf(f.back(o)).coerceIn(1.0, 90.0)) })) { floor(f.o.y); drawRoundRect(Color(0xFFE2A53C), f.o - Offset(dp(13f), dp(8f)), Size(dp(26f), dp(16f))); val r = 10 * f.k; drawArc(Color(0x66FFFFFF), 0f, -90f, false, f.o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(dp(1.6f))); for (m in listOf(5.0, 10.0)) { dashed(f.at(0.0, m), f.at(10.3, m), Color(0x88FFFFFF), 1.6f); write(set, "${m.toInt()} m", f.at(0.0, m) - Offset(dp(20f), 0f), Color.White, 15) }
            drawLine(Color.White, f.o, e, dp(10f), StrokeCap.Round); for (i in 0 until 10 step 2) drawLine(Hue.red, f.at(P.polar(i + 0.15, a)), f.at(P.polar(i + 0.95, a)), dp(10f)); drawLine(Hue.upLit, e, Offset(e.x, f.o.y), dp(3f), StrokeCap.Round); label(set, "${len(high)} m", Offset(e.x + dp(30f), (e.y + f.o.y) / 2), Hue.up, Color.White); lean(f.o, a, 36f, t.key); label(set, "${a.roundToInt()}°", leanSpot(f.o, a, 62f), Color(0xFF3D474D), size = 15); if (move) grab(f.at(P.polar(8.2, a)), turned(Offset(0f, 1f), -a), t.key, Hue.night) }
        if (move) QuietSpot("The gate arm", f.at(P.polar(8.2, a))) {} } }

// ------------------------------------------------------------------------------------------------ lean-is-share

@Composable
private fun OneStick(stage: Stage, onNext: () -> Unit) { val t = Hue.leaf; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; var beat by remember { mutableStateOf("PULL") }; var a by remember { mutableDoubleStateOf(35.0) }; var down by remember { mutableDoubleStateOf(0.08) }
    fun pull(v: Double) { down = v.coerceIn(0.02, sinD(35.0)); if (down >= sinD(35.0) - 0.005) { down = sinD(35.0); beat = "TOUCH"; sounds.good() } }
    fun swing(v: Double) { a = v; if (v >= 89.4) { a = 90.0; beat = "TOP"; sounds.thud() } }
    Place(t, when (beat) { "PULL" -> "A stick 1 m long leans '35°'. Pull its thread down to the 'ground'."; "TOUCH" -> "'0.57 m' of thread, not 35 m! This length is what 'sin 35°' means."; "SWING" -> "Swing the stick up. How long can its thread 'ever' get?"; else -> "Straight up it is '1 m', as long as the stick. A sine is never above 1." }, "", pads = 74, pad = { when (beat) { "PULL" -> Stepper("${share(down)} m", "Pull the stone up", "Let the stone down", down > 0.03, true, Icon.UP to Icon.DOWN) { pull(down + it * 0.05) }; "TOUCH" -> Go(t, "And at other leans?") { beat = "SWING" }; "SWING" -> Stepper("sin ${a.roundToInt()}° = ${share(sinD(a))}", "Let it down 1°", "Lift it 1°", a > 2, a < 90, Icon.FALL to Icon.RISE) { swing((a.roundToInt() + it).toDouble()) }; else -> Go(t, "Now one of these", onTap = onNext) } }) { area -> val f = remember(area) { val k = min((area.width - 126 * den) / 1.02f, (area.height - 60 * den) / 1.04f); Field(Offset(area.width / 2 - 0.40f * k, area.height - 32 * den - rise(area.height, 1.04f * k + 60 * den)), k) }; val e = f.at(P.polar(1.0, a)); val long = if (beat == "PULL" || beat == "TOUCH") down else sinD(a)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A stick of 1 m at ${a.roundToInt()}°, with ${share(long)} m of thread"; shows(Seen(beat, f::at, a, down)) }.fingerFor(beat, { o -> val p = f.back(o); when (beat) { "PULL" -> { pull(sinD(35.0) - p.y); true }; "SWING" -> { swing(angleOf(p).coerceIn(2.0, 90.0)); true }; else -> false } }, { o, _ -> val p = f.back(o); if (beat == "PULL") pull(sinD(35.0) - p.y) else swing(angleOf(p).coerceIn(2.0, 90.0)) })) {
            veins(); shelf(f.o.y); cane(f.o, e, 1.0, 11f, rings = false); val s = thread(e, (long * f.k).toFloat()); label(set, "stick 1 m", f.at(P.polar(0.55, a)) + turned(Offset(0f, -dp(26f)), -a), Hue.slope, Color.White); label(set, "${share(long)} m", Offset(e.x + dp(if (beat == "PULL") 48f else 32f), (e.y + s.y) / 2), Hue.up, Color.White); lean(f.o, a, 38f, Hue.night); label(set, "${a.roundToInt()}°", leanSpot(f.o, a, 66f), size = 15); if (beat == "PULL") grab(s, Offset(0f, 1f)); if (beat == "SWING") grab(f.at(P.polar(0.8, a)), turned(Offset(0f, 1f), -a), Hue.cane, Hue.night) }
        if (beat == "PULL") QuietSpot("The stone", Offset(e.x, e.y + (long * f.k).toFloat())) {}; if (beat == "SWING") QuietSpot("The stick", f.at(P.polar(0.8, a))) {} } }

// ------------------------------------------------------------------------------------------------ always-times

@Composable
private fun TooShort(stage: Stage, onNext: () -> Unit) { val t = Hue.hill; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var beat by remember { mutableStateOf("LONGER") }; var l by remember { mutableDoubleStateOf(3.0) }; val a = 30.0
    fun pull(v: Double) { val n = ((v * 2).roundToInt() / 2.0).coerceIn(3.0, 12.0); if (floor(n) != floor(l)) buzz(); l = n; if (n >= 12) { l = 12.0; beat = "DONE"; sounds.good() } }
    val high = l * 0.5
    Place(t, if (beat == "LONGER") "Is '3 m' of pole enough for a '6 m' thread? Pull it until the thread hangs straight." else "It took '12 m': each metre of pole lifts only 0.5 m, so 6 ÷ 0.5 = 12.", if (beat == "LONGER") "The 3 came from 6 × 0.5." else "Longer than the thread, so we divide.", pads = 74, pad = { if (beat == "LONGER") Stepper("${len(l)} m", "Half a metre shorter", "Half a metre longer", l > 3, l < 12) { pull(l + it * 0.5) } else Go(t, "Now one of these", onTap = onNext) }) { area -> val f = near(area, 11.6, 7.4); val top = f.at(P.polar(l, a)); val foot = Offset(top.x, f.o.y)
        OnHill(stage, beat, area, f, "A pole of ${len(l)} m at 30°. ${len(6 - high)} m of its 6 m thread lies on the ground", l, if (beat == "LONGER") "The end of the pole" to top else null, if (beat == "LONGER") { p -> pull(p dot P.polar(1.0, a)) } else null) { set, path -> for (i in 0 until floor(l).toInt()) step(path, f, a, i, alpha = 0.7f); cane(f.o, top, l); thread(top, foot.y - top.y, stone = 6 - high < 0.02); if (6 - high > 0.02) { heap(path, foot, 6 - high, Hue.up); stone(foot + Offset(dp(16f), dp(2f))); label(set, "${len(6 - high)} m on the ground", foot + Offset(dp(20f), dp(19f)), Hue.red, Color.White, 14) }
            label(set, "${len(high)} m up", Offset(top.x + dp(40f), (top.y + foot.y) / 2), Hue.up, Color.White, 15); label(set, "${len(l)} m", (f.o + top) / 2f + Offset(-dp(12f), -dp(26f)), Hue.slope, Color.White); lean(f.o, a, 26f, Hue.night); if (beat == "LONGER") grab(top, top - f.o) } } }

// ------------------------------------------------------------------------------------------------ sides-swapped

@Composable
private fun Roll(stage: Stage, onNext: () -> Unit) { val t = Hue.court; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val b = remember { Bare.of(stage, 35.0) }; var beat by remember { mutableStateOf("ROLL1") }; var to by remember { mutableStateOf<Offset?>(null) }; var note by remember { mutableStateOf("") }; val go = rememberEase(0.0, stage.still); val walk = rememberEase(0.0, stage.still)
    Place(t, when (beat) { "ROLL1" -> note.ifEmpty { "Roll the ball 'across' the triangle: which side will it hit?" }; "HIT1" -> if (go.busy) "It rolls ..." else "The side straight across: from here that is the 'opposite'."; "ROLL2" -> note.ifEmpty { "Now roll it from the 'other' sharp corner." }; else -> if (go.busy) "It rolls ..." else "Another side! 'Opposite' belongs to where you stand, not to the picture." },
        when (beat) { "ROLL1", "ROLL2" -> "Pull from the hat, and let go."; "HIT1" -> if (go.busy) "" else "The side beside you is the 'adjacent'."; else -> "" }, pads = 74, pad = { when (beat) { "HIT1" -> Go(t, "To the other corner", !go.busy) { walk.go(1.0, 1100); beat = "ROLL2"; to = null; go.set(0.0); note = "" }; "HIT2" -> Go(t, "Now one of these", !go.busy, onTap = onNext); else -> Tag("Roll it for me") { to = null; beat = if (beat == "ROLL1") "HIT1" else "HIT2"; go.go(1.0, 900) { sounds.thud() } } } }) { area -> val l = remember(area) { Laid(b, area, 62 * den, 40 * den, 62 * den, 40 * den) }; val second = beat == "ROLL2" || beat == "HIT2"; val here = l.pts[if (second) 2 else 0]; val hat = l.pts[0] + (l.pts[2] - l.pts[0]) * walk.v.toFloat(); val side = if (second) Role.ADJ else Role.OPP; val (p, q) = l.ends(side)
        /** Where a ball rolled from here along [d] meets the side across, or null when it leaves the triangle at once. */
        fun meets(d: Offset): Offset? { val s = q - p; val det = d.x * -s.y + s.x * d.y; if (abs(det) < 1e-3f) return null; val r = p - here; val u = (d.x * r.y - d.y * r.x) / det; val v = (r.x * -s.y + s.x * r.y) / det; return if (v > 0 && u in 0.02f..0.98f) p + s * u else null }
        val end = to ?: (p + (q - p) * 0.55f); var pull by remember(beat) { mutableStateOf<Offset?>(null) }; val aiming = beat == "ROLL1" || beat == "ROLL2"
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle on the floor. Someone in a cane hat stands in ${if (second) "the other sharp corner" else "one sharp corner"} with a ball"; shows(Seen(beat, { x -> if (x.x == 0.0) here else (p + q) / 2f }, l)) }.fingerFor(beat, { o -> if (aiming && !walk.busy) pull = o; aiming && !walk.busy }, { o, _ -> pull = o }, { o, tapped -> pull = null; val m = meets(o - here); if (!aiming) Unit else if (m == null || tapped && (o - here).getDistance() < 24 * den) note = "Roll it 'into' the triangle, away from both sides beside you." else { to = m; note = ""; beat = if (beat == "ROLL1") "HIT1" else "HIT2"; go.set(0.0); go.go(1.0, 800) { sounds.thud() } } })) { tiles(); val hit = !aiming && !go.busy; bare(path, l, Color(0x33FFF5E9), Color(0xFFFFF5E9), emptySet(), true); if (hit) drawLine(Hue.upLit, p, q, dp(8f), StrokeCap.Round); corner(path, here, l.pts[1], l.pts[if (second) 0 else 2], 40f, Color(0xFFFFE08A)); pull?.let { o -> dashed(here, o, Color(0xFFFFE08A), 3f) }; if (!aiming) dashed(here, here + (end - here) * go.v.toFloat(), Color(0x99FFFFFF), 2f); val ball = if (aiming) hat + (l.middle - hat) / (l.middle - hat).getDistance() * dp(27f) else here + (end - here) * go.v.toFloat(); hat(hat, l.middle, if (aiming) 0.5f else 0f); drawCircle(Color(0xFF3A1206), dp(9f), ball); drawCircle(Hue.red, dp(7.4f), ball); drawCircle(Color(0x99FFFFFF), dp(2.4f), ball - Offset(dp(2.4f), dp(2.4f))); if (hit) { alongside(set, l, side, "opposite", Hue.up); alongside(set, l, Role.HYP, "hypotenuse", Hue.slope); alongside(set, l, side.other, "adjacent", Hue.along) } }
        if (aiming) QuietSpot("The ball", here) {} } }

// ------------------------------------------------------------------------------------------------ add-same

@Composable
private fun Kink(stage: Stage, onNext: () -> Unit) { val t = Hue.hill; val sounds = LocalSounds.current; val low = asinD(0.6); var beat by remember { mutableStateOf("LOOK") }; var a by remember { mutableDoubleStateOf(90.0) }
    fun swing(v: Double) { a = v; if (abs(v - low) < 1.2) { a = low; beat = "DONE"; sounds.good() } }
    val high = 3 + 10 * sinD(a)
    Place(t, when (beat) { "LOOK" -> "10 m more pole for '10 m' more thread? Then the new part stands 'straight up'."; "BEND" -> "Swing the top part down until the pole is 'straight' again."; else -> "'9 m', not 13: three times the pole, three times the thread." }, when (beat) { "LOOK" -> "3 + 10 = 13"; "DONE" -> "3 × 3 = 9"; else -> "" }, pads = 74, pad = { when (beat) { "LOOK" -> Go(t, "Straighten it") { beat = "BEND" }; "BEND" -> Stepper("${len(high)} m", "Let the top down 1°", "Lift the top 1°", a > 2, a < 90, Icon.FALL to Icon.RISE) { swing((a.roundToInt() + it).toDouble()) }; else -> Go(t, "Now one of these", onTap = onNext) } }) { area -> val f = near(area, 13.4, 13.6); val knee = f.at(P.polar(5.0, low)); val top = f.at(P.polar(5.0, low) + P.polar(10.0, a)); val foot = Offset(top.x, f.o.y)
        OnHill(stage, beat, area, f, "A pole with a bend 5 m up. Its top part leans ${a.roundToInt()}° and its thread is ${len(high)} m", a, if (beat == "BEND") "The top part of the pole" to (knee + top) / 2f else null, if (beat == "BEND") { p -> swing(angleOf(p - P.polar(5.0, low)).coerceIn(2.0, 90.0)) } else null) { set, _ -> thread(knee, f.o.y - knee.y, color = Hue.up.copy(alpha = 0.6f)); cane(f.o, knee, 5.0); cane(knee, top, 10.0); thread(top, foot.y - top.y); drawCircle(if (beat == "DONE") Hue.caneDark else Hue.red, dp(6f), knee); label(set, "3 m", Offset(knee.x - dp(23f), (knee.y + f.o.y) / 2), Hue.up, Color.White, 15); label(set, "${len(high)} m", Offset(foot.x + dp(30f), (top.y + foot.y) / 2), Hue.up, Color.White); label(set, "10 m", (knee + top) / 2f + Offset(-dp(30f), -dp(10f)), Hue.slope, Color.White, 15); label(set, "5 m", (f.o + knee) / 2f + Offset(-dp(8f), -dp(24f)), Hue.slope, Color.White, 15); if (beat == "BEND") grab((knee + top * 2f) / 3f, turned(Offset(0f, 1f), -a), Hue.cane, Hue.night) } } }

// ------------------------------------------------------------------------------------------------ higher-steeper

@Composable
private fun Walkers(stage: Stage, onNext: () -> Unit) { val t = Hue.level; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; var beat by remember { mutableStateOf("WALK") }; var x by remember { mutableDoubleStateOf(0.0) }; val slopes = listOf(Slope("A", 4, 12), Slope("B", 2, 3))
    fun walk(v: Double) { val n = ((v * 4).roundToInt() / 4.0).coerceIn(0.0, 3.0); if (n != x) { x = n; buzz() }; if (n >= 3) { beat = "DONE"; sounds.good() } }
    Place(t, if (beat == "WALK") "A is '4 m' high, B only '2 m'. Send both '3 m along': who climbs more?" else "After 3 m along, A is '1 m' up and B '2 m': B is steeper.", if (beat == "WALK") "" else "A is only higher because it goes on longer.", pads = 74, pad = { if (beat == "WALK") Stepper("${len(x)} m along", "Both walk back", "Both walk on", x > 0, x < 3) { walk(x + it * 0.5) } else Go(t, "Now one of these", onTap = onNext) }) { area -> val row = area.height / 2; val k = min((area.width - 90 * den) / 12, (row - 62 * den) / 5f); fun foot(i: Int) = Offset(26 * den, row * (i + 1) - 28 * den)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Slope A, 4 m up in 12 m along, and slope B, 2 m up in 3 m along. Both walkers are ${len(x)} m along"; shows(Seen(beat, { p -> foot(1) + Offset((p.x * k).toFloat(), 0f) }, x)) }.fingerFor(beat, { o -> if (beat == "WALK") walk(((o.x - foot(0).x) / k).toDouble()); beat == "WALK" }, { o, _ -> walk(((o.x - foot(0).x) / k).toDouble()) })) { for ((i, s) in slopes.withIndex()) { val a = foot(i); val e = a + Offset(s.along * k, 0f); val c = e - Offset(0f, s.up * k); path.rewind(); path.moveTo(a.x, a.y); path.lineTo(e.x, e.y); path.lineTo(c.x, c.y); path.close(); drawPath(path, Color(0x55CDF24E)); drawLine(t.key, a, c, dp(4f), StrokeCap.Round); drawLine(Hue.alongLit, a, e, dp(2.4f), StrokeCap.Round); label(set, "${s.up} m", Offset(e.x + dp(26f), (e.y + c.y) / 2), Hue.up, Color.White, 15); label(set, s.name, Offset(dp(16f), a.y - max(s.up * k, dp(40f)) - dp(14f)), t.key, t.keyInk, 17); val p = a + Offset((x * k).toFloat(), -(x * s.rate * k).toFloat()); val g = a + Offset((x * k).toFloat(), 0f); drawLine(Hue.red, g, p, dp(4f), StrokeCap.Round); person(path, p, dp(24f), 1f, if (i == 0) Color(0xFF4E7BD0) else Color(0xFFB9304F), shield = false); if (x > 0) label(set, "${len(x * s.rate)} m up", p + Offset(dp(54f), if (i == 0) -dp(24f) else -dp(8f)), Hue.red, Color.White, 14) }; val o = foot(1) + Offset((3 * k), 0f); dashed(Offset(o.x, foot(0).y + dp(4f)), Offset(o.x, foot(0).y + dp(20f)), Color.White, 1.6f); label(set, "3 m along", o + Offset(dp(14f), dp(14f)), Hue.along, Color.White, 14) }
        if (beat == "WALK") QuietSpot("The walkers", foot(1) + Offset((x * k).toFloat(), 0f)) {} } }

// ------------------------------------------------------------------------------------------------ eye-forgotten

@Composable
private fun EyeDown(stage: Stage, onNext: () -> Unit) { val t = Hue.grove; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; var beat by remember { mutableStateOf("UP") }; var e by remember { mutableDoubleStateOf(0.0) }
    fun raise(v: Double) { e = ((v * 10).roundToInt() / 10.0).coerceIn(0.0, 1.5); if (e >= 1.5) { beat = "DONE"; sounds.good() } }
    Place(t, if (beat == "UP") "From the 'ground', 12 m away, 45° meets the trunk at '12 m'. Now lift the 'eye'." else "The whole line rose with you, to '13.5 m': 12 above your eye, 1.5 below.", "", pads = 74, pad = { if (beat == "UP") Stepper("eye ${dec(e, 1)} m up", "Eye 0.1 m lower", "Eye 0.1 m higher", e > 0, e < 1.5, Icon.DOWN to Icon.UP) { raise(e + it * 0.1) } else Go(t, "Now one of these", onTap = onNext) }) { area -> val f = remember(area) { val k = min((area.width - 110 * den) / 12.6f, (area.height - 62 * den) / 15f); Field(Offset(area.width - 74 * den - 12 * k, area.height - 34 * den - rise(area.height, 15 * k + 62 * den)), k) }; val trees = remember(area) { Trees(area, f.o.y, den) }; val eye = f.at(0.0, e); val hit = f.at(12.0, 12 + e)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "An eye ${dec(e, 1)} m up, 12 m from a palm. Its line at 45° hits ${dec(12 + e, 1)} m up"; shows(Seen(beat, f::at, e)) }.fingerFor(beat, { o -> if (beat == "UP") raise(f.back(o).y); beat == "UP" && abs(o.x - eye.x) < 90 * den }, { o, _ -> raise(f.back(o).y) })) { trees.draw(this, 0f, true); palm(path, f.at(12.0, 0.0), (15 * f.k), 0f); dashed(eye, f.at(12.0, e), Hue.along, 2.6f); drawLine(Hue.slope, eye, hit, dp(3.4f), StrokeCap.Round); lean(eye, 45.0, 28f, Hue.night); label(set, "45°", eye + turned(Offset(dp(52f), 0f), -20.0), size = 15); val g = Offset(dp(26f), 0f); drawLine(Hue.up, f.at(12.0, e) + g, hit + g, dp(3f), StrokeCap.Round); if (e > 0) drawLine(Hue.red, f.at(12.0, 0.0) + g, f.at(12.0, e) + g, dp(6f), StrokeCap.Round); label(set, "${dec(12 + e, 1)} m", hit + Offset(dp(38f), -dp(16f)), Hue.up, Color.White); label(set, "12 m", f.at(6.0, e) + Offset(0f, if (e > 0.8) dp(14f) else dp(19f)), Hue.along, Color.White, 15); drawCircle(Color(0x55FFFFFF), dp(16f), eye); drawOval(Color.White, eye - Offset(dp(13f), dp(8f)), Size(dp(26f), dp(16f))); drawOval(Hue.night, eye - Offset(dp(13f), dp(8f)), Size(dp(26f), dp(16f)), style = Stroke(dp(2.4f))); drawCircle(Color(0xFF6A3A1A), dp(5.6f), eye); if (e > 0.05) drawLine(Hue.red, eye + Offset(0f, dp(9f)), f.o, dp(5f), StrokeCap.Round); if (beat == "UP") grab(eye + Offset(-dp(28f), 0f), Offset(0f, 1f)) }
        if (beat == "UP") QuietSpot("The eye", eye) {} } }
