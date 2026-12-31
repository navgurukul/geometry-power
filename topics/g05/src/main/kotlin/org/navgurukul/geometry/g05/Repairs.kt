package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What a test may want to know about a repair: how far it has come, and where its handle is. */
internal class Mending(val step: Int, val knob: Offset, val at: Offset, val bearing: Double, val t: Double)
private fun slant(rng: Random) = if (rng.nextBoolean()) rng.nextInt(56, 76) else rng.nextInt(106, 124)

/** First something to do that breaks the wrong rule, then one fresh question. */
@Composable
internal fun Mend(stage: Stage, bug: String) { var asking by remember { mutableStateOf(false) }; val rng = stage.rng; val skin = remember { Skin.of(stage.world.pick(rng, Life.entries)) }; val next = { asking = true }
    if (asking) { val q = remember { when (bug) { Bug.LENGTH -> if (rng.nextInt(3) > 0) Make.ever(rng, false, true, false, true, skin) else Make.ever(rng, false, false, false, false, skin); Bug.TOUCH -> Make.ever(rng, false, false, true, false, skin); Bug.LEVEL -> Make.ever(rng, false, false, false, true, skin); Bug.EQUAL -> Make.other(rng, Pair2.COINTERIOR, false, skin); Bug.ADD -> Make.other(rng, if (rng.nextBoolean()) Pair2.CARRIED else Pair2.ALTERNATE, false, skin)
            Bug.PROVES -> { val t = slant(rng); if (rng.nextInt(3) > 0) EverMeet(Place.AR, 180 - t, Place.BR, 180 - t, 88, 88, skin = skin) else EverMeet(Place.AR, 180 - t, Place.BR, t, 88, 88, skin = skin) }; else -> Make.enough(rng, false, false, skin) } }
        AskView(stage, q) { stage.done(kept(bug)) } }
    else when (bug) { Bug.LENGTH -> PullLonger(stage, skin, next); Bug.TOUCH -> Balloon(stage, next); Bug.LEVEL -> TurnPage(stage, next); Bug.EQUAL -> OpenUp(stage, skin, next); Bug.ADD -> TwoCards(stage, next); Bug.PROVES -> EqualPair(stage, next); else -> LooseLine(stage, next) } }
private fun kept(bug: String) = when (bug) { Bug.LENGTH -> Keepsake("How 'long' two lines are drawn says nothing. Lines run on. Their 'corners' tell whether they meet.", "∠1 = ∠2 ⇔ a ∥ b"); Bug.TOUCH -> Keepsake("Not touching here is not 'never'. A small gap in the corners means a meeting far away.", "∠1 ≠ ∠2 ⇒ a and b meet")
    Bug.LEVEL -> Keepsake("'Parallel' lines may lie at any slant. Turning the page changes no corner.", "∠1 = ∠2 ⇔ a ∥ b"); Bug.EQUAL -> Keepsake("Between 'parallel' lines, two corners on the 'same side' share a straight line.", "a ∥ b ⇒ ∠1 + ∠2 = 180°"); Bug.ADD -> Keepsake("Carried to a 'parallel' line, or pushed 'straight through', a corner keeps its size. Two corners 'side by side' share 180°.", "a ∥ b ⇒ ∠1 = ∠2")
    Bug.PROVES -> Keepsake("Equal corners prove 'parallel' in the 'same place', or straight through from it. Inside, on the same side, the two must make 180°.", "∠1 + ∠2 = 180° ⇒ a ∥ b"); else -> Keepsake("Without a promise, the other line is free. One corner cannot tell you the other.", "a ∥ b ⇒ ∠1 = ∠2") }

private val PLUM = Color(0xFF6D2E6B)
private fun DrawScope.handle(at: Offset, u: Float, color: Color = PLUM) { drawCircle(color.copy(alpha = 0.22f), 21 * u, at); drawCircle(Color.White, 13 * u, at); drawCircle(color, 9.5f * u, at) }

/** The short piece is pulled as long as the other: the gap stays. Then two equal pieces are pulled until they meet. */
@Composable
private fun PullLonger(stage: Stage, skin: Skin, onEnd: () -> Unit) { val rng = stage.rng; val t1 = remember { slant(rng) }; val b = remember { stage.bearing(t1.toDouble()) }; var step by remember { mutableIntStateOf(0) }; var len by remember { mutableDoubleStateOf(46.0) }; val glide = rememberEase(46.0, stage.still); val off = remember { if (rng.nextBoolean()) 12 else -12 }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var held by remember { mutableStateOf(false) }
    val second = step >= 2; val t2 = if (second) t1 + off else t1; val goal = if (second) 100.0 else 112.0; val m = remember(second) { if (second) meeting(t1.toDouble(), t2.toDouble()) else null }
    fun pull(v: Double) { len = v.coerceIn(40.0, if (second) 100.0 else 150.0); if (step == 0 && len >= goal) { step = 1; buzz(); sounds.good() } else if (step == 2 && len >= goal) { step = 3; buzz(); sounds.thud() } }
    val say = when (step) { 0 -> "One of these two is shorter." to "Pull it longer: will they meet?"; 1 -> "Longer, and still the same gap everywhere. Length never mattered." to null; 2 -> "Now two that are 'equally' long. Pull them both longer." to null; else -> "Equally long, and yet they meet." to "The corners say it: they differ by ${abs(off)}°." }
    Vale(say.first, say.second, skin.ground, skin.words, skin.glows, foot = 60.dp, pad = { if (step % 2 == 0) Card("Pull a little") { val to = len + 24; if (stage.still) pull(to) else glide.set(len).also { glide.walk(to, 400) { pull(to) } } } else Go(if (step == 1) "Now equal ones" else "One question", dark = skin.dark) { if (step == 1) { step = 2; len = 40.0; glide.set(40.0) } else onEnd() } }) { w, h -> val u = unit(h.value); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }
        val si = remember(second, size) { sight(b, -20.0, t1.toDouble(), 20.0, t2.toDouble(), size, u) }; val at = if (glide.busy) glide.at else len; val z = if (second) ((at - 40) / 60).coerceIn(0.0, 1.0).toFloat() else 0f; val v = si.at(z); val plot = v.plot(size); val c1 = plot.at(P.polar(-20.0, b)); val c2 = plot.at(P.polar(20.0, b))
        // In the second part they are pulled until they just reach each other.
        val reach = if (second) (64 * u + ((m!!.out * v.k) - 64 * u).coerceAtLeast(0f.toDouble()) * z * 1.03).toFloat() else (at * u).toFloat(); val left = m?.left ?: true; val dir = ray(b + t2 + if (second && !left) 180.0 else 0.0); val knob = c2 + dir * min(reach, size.width * 0.44f)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(step, knob, c2, b, t2.toDouble())) }.finger({ p -> held = step % 2 == 0 && (p - knob).getDistance() < 80 * u; held }, { _, by -> pull(len + (by dot dir) / u * (if (second) 0.55f else 1f)) }, { _, _ -> held = false })) {
            Canvas(Modifier.fillMaxSize()) { val thin = 1 - 0.45f * z; if (second) land(skin, v, b, listOf(Lane(-20.0, t1.toDouble(), reach / u, reach / u), Lane(20.0, t2.toDouble(), reach / u, reach / u)), emptyList(), u, set, thin) else { lane(skin, c1, b + t1, u, 112 * u, 112 * u); lane(skin, c2, b + t1, u, reach, reach); crossing(skin, c1, b, u) }
                if (!second) { val n = ray(b + t1 + 90).let { if (it dot (c2 - c1) > 0) it else -it }; val g = ((c2 - c1) dot n); for (s in listOf(-0.8f, 0.8f)) { val x = c1 + ray(b + t1) * (s * 112 * u); val far = reach > 0.8f * 112 * u; drawLine(Dawn.gap.copy(alpha = if (far) 1f else 0.35f), x, x + n * g, 2.6f * u, StrokeCap.Round); if (far) plate(set, skin.away(40 * sin(t1 * RAD)), x + n * (g / 2), 16f) } }
                if (step % 2 == 0) { if (!held) beckon(knob, u, t.value, PLUM); handle(knob, u) }
                if (step == 3 && si.real != null) { val c = plot.at(si.real); drawCircle(Dawn.gap, 24 * u, c, style = Stroke(2.8f * u)); plate(set, "${abs(off)}°", c - Offset(0f, 42 * u), 19f, Dawn.gap, Color.Transparent, Color.White) } } } } }

/** Up in a balloon: two tracks that do not touch down here are seen to meet from high enough. Two parallel ones never are. */
@Composable
private fun Balloon(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; var pair by remember { mutableIntStateOf(0) }; val t1 = remember(pair) { slant(rng) }; val off = remember(pair) { if (pair == 0) rng.nextInt(6, 9) * (if (rng.nextBoolean()) 1 else -1) else 0 }; val b = remember(pair) { stage.bearing(t1.toDouble(), (t1 + off).toDouble(), 34.0) }; val high = rememberEase(0.0, stage.still, pair); var top by remember(pair) { mutableStateOf(false) }; val set = rememberGeo(); val sounds = LocalSounds.current; val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var held by remember { mutableStateOf(false) }
    fun rise(v: Double) { high.set(v.coerceIn(0.0, 1.0)); if (v >= 0.98 && !top) { top = true; if (pair == 0) sounds.thud() else sounds.good() } }
    val say = if (pair == 0) (if (!top) "Here they do not touch." to "Pull the balloon up, and look again." else "They 'do' meet: ${metres(meeting(t1.toDouble(), t1 + off.toDouble())!!.out)} away." to "The small piece you saw first could not show it.") else if (!top) "Another pair. Go up as high as you can." to null else "However high you go, the gap is the same: these 'never' meet." to "Their corners are equal: $t1° and $t1°."
    Vale(say.first, say.second, foot = 60.dp, pad = { if (!top) Card("Go higher") { val to = min(1.0, high.goal + 0.25); high.walk(to, 700) { if (to >= 0.98) rise(1.0) } } else Go(if (pair == 0) "Another pair" else "One question") { if (pair == 0) pair = 1 else onEnd() } }) { w, h -> val u = unit(h.value); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val si = remember(pair, size) { sight(b, -20.0, t1.toDouble(), 20.0, (t1 + off).toDouble(), size, u) }; val ground = size.height - 48 * u; val knob = Offset(size.width - 34 * u, ground - (ground - 58 * u) * high.f)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(pair * 2 + if (top) 1 else 0, knob, Offset(size.width / 2, size.height / 2), b, high.goal)) }.finger({ held = !top; held }, { _, by -> rise(high.goal - by.y / (ground - 58 * u) * 1.25) }, { _, _ -> held = false })) {
            Canvas(Modifier.fillMaxSize()) { val z = high.f; val v = si.at(z); val show = (1 - 2 * z).coerceIn(0f, 1f); val long = 84f + 900 * z; land(Skin.TRACKS, v, b, listOf(Lane(-20.0, t1.toDouble(), long, long), Lane(20.0, (t1 + off).toDouble(), long, long)), listOf(Lamp(0, Place.AL, "$t1°"), Lamp(1, Place.AL, "${t1 + off}°")), u, set, 1 - 0.5f * z, show); verdict(Skin.TRACKS, si, v, b, -20.0, t1.toDouble(), 20.0, (t1 + off).toDouble(), u, set, ramp(z, 0.9f, 1f))
                drawLine(Dawn.brassDark.copy(alpha = 0.5f), Offset(knob.x, ground + 12 * u), knob + Offset(0f, 20 * u), 1.6f * u); if (!held && !top) beckon(knob, u * 1.3f, t.value, Dawn.two); balloon(knob, u) } } } }
private val SILK = Path()
private fun DrawScope.balloon(at: Offset, u: Float) { val r = 21 * u; val p = SILK.apply { rewind(); moveTo(at.x - 5 * u, at.y + 22 * u); quadraticTo(at.x - r * 1.25f, at.y + 8 * u, at.x - r, at.y - 6 * u); cubicTo(at.x - r, at.y - 32 * u, at.x + r, at.y - 32 * u, at.x + r, at.y - 6 * u); quadraticTo(at.x + r * 1.25f, at.y + 8 * u, at.x + 5 * u, at.y + 22 * u); close() }
    drawPath(p, Dawn.two); for (s in listOf(-0.45f, 0.45f)) drawPath(shaped { moveTo(at.x, at.y - 25 * u); quadraticTo(at.x + s * 2.6f * r, at.y - 4 * u, at.x + s * 6 * u, at.y + 22 * u) }, Color(0xFFFFE9C9), style = Stroke(3 * u)); drawPath(p, Dawn.ink, style = Stroke(1.6f * u, join = StrokeJoin.Round)); drawRoundRect(Color(0xFF8A5A2B), at + Offset(-7 * u, 26 * u), Size(14 * u, 10 * u), CornerRadius(3 * u)) }

private val DESK = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFB9A6C9), Color(0xFFA48FB8)))
/** A page with two lines is turned like a real page. Level or slanted, no corner changes. */
@Composable
private fun TurnPage(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; val t1 = remember { slant(rng) }; val start = remember { rng.nextInt(33, 58) * (if (rng.nextBoolean()) 1.0 else -1.0) }; var dir by remember { mutableDoubleStateOf(start) }; var step by remember { mutableIntStateOf(0) }; val glide = rememberEase(0.0, stage.still); var from by remember { mutableDoubleStateOf(0.0) }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake)
    fun turn(by: Double) { dir = step(0.0, norm(dir + by)); if (step == 0 && abs(dir) < 3) { dir = 0.0; step = 1; buzz(); sounds.pop() } else if (step == 2 && abs(dir) > 40 && abs(dir) < 140) { step = 3; sounds.good() } }
    val say = when (step) { 0 -> "Turn the page until the two slanted lines lie level." to "Pull it round with a finger."; 1 -> "Now they lie level, and the corners are still '$t1°' and '$t1°'." to null; 2 -> "Turn the page on, to any other slant." to null; else -> "Still '$t1°' and '$t1°': turning the page changes no corner." to "So they 'never' meet, at any slant." }
    val shown = if (glide.busy) from + glide.at else dir
    Vale(say.first, say.second, DESK, Color(0xFF2A1B38), Color(0xFF6A1B4D), foot = 60.dp, pad = { if (step % 2 == 0) Card("Turn it a little") { val by = if (step == 0) (if (abs(dir) <= 15) -dir else if (dir > 0) -15.0 else 15.0) else 21.0; from = dir; if (stage.still) turn(by) else { glide.set(0.0); glide.walk(by, 450) { turn(by) } } } else Go(if (step == 1) "Turn it on" else "One question") { if (step == 1) step = 2 else onEnd() } }) { w, h -> val u = unit(h.value); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val mid = Offset(size.width / 2, size.height / 2); val knob = mid + ray(shown + 40) * (112 * u)
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(step, knob, mid, shown, t1.toDouble())) }.finger({ step % 2 == 0 }, { at, by -> val was = at - by; if ((at - mid).getDistance() > 20 * u && (was - mid).getDistance() > 12 * u) turn(step(dirOf(was - mid), dirOf(at - mid))) })) {
            Canvas(Modifier.fillMaxSize()) { val b = norm(shown - t1); val hw = 100 * u; val hh = 128 * u; val r = min(1f, min(size.width / 2 - 6 * u, size.height / 2 - 4 * u) / 150 / u)
                rotate(-shown.toFloat(), mid) { val s = Size(2 * hw * r + 30 * u, 2 * hh * r * 0.86f); val tl = mid - Offset(s.width / 2, s.height / 2); drawRoundRect(Color(0x33000000), tl + Offset(0f, 5 * u), s, CornerRadius(7 * u)); drawRoundRect(Color(0xFFFFFDF7), tl, s, CornerRadius(7 * u)); for (i in 0..3) drawCircle(Color(0x33203040), 4 * u, tl + Offset(11 * u, s.height * (i + 1) / 5)) }
                val e = ray(b); val g = 52 * u * r; val c1 = mid - e * g; val c2 = mid + e * g; for ((c, l) in listOf(c1 to 78, c2 to 78)) { fan(c, b, t1.toDouble(), 30 * u, 0, u); drawLine(PLUM, c - ray(shown) * (l * u * r), c + ray(shown) * (l * u * r), 5 * u, StrokeCap.Round) }; drawLine(Dawn.soft, c1 - e * (34 * u * r), c2 + e * (34 * u * r), 3 * u, StrokeCap.Round)
                for (c in listOf(c1, c2)) plate(set, "$t1°", c + ray(b + t1 / 2.0) * seat(t1.toDouble(), u, 23f, 50f, 62f), 18f, Color(0xFFE4F6F4), Dawn.one); if (step % 2 == 0) { beckon(knob, u, t.value, PLUM) } } } } }

/** The keeper is laid beside the straight-through place and has to be opened until it fills the corner. */
@Composable
private fun OpenUp(stage: Stage, skin: Skin, onEnd: () -> Unit) { val rng = stage.rng; val a = remember { rng.nextInt(48, 74) }; val b = remember { stage.bearing(a.toDouble()) }; var step by remember { mutableIntStateOf(0) }; val slide = rememberEase(0.0, stage.still); val flip = rememberEase(1.0, stage.still); var open by remember { mutableDoubleStateOf(a.toDouble()) }; val need = 180 - a; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var held by remember { mutableStateOf(false) }
    fun arrive() { if (step == 0) { step = 1; held = false; slide.set(1.0); flip.walk(-1.0, 600); sounds.thud(); buzz() } }
    fun set(v: Double) { open = v.coerceIn(20.0, need.toDouble()); if (open > need - 2.5) { open = need.toDouble(); step = 2; sounds.good(); buzz() } }
    val say = when (step) { 0 -> "Slide the '$a°' keeper up: does it fill the ringed corner?" to "The arrows promise 'parallel' ${skin.lines}."; 1 -> "It leaves a wide bare gap. Pull its arm until the corner is full." to null; else -> "Full at '$need°'. Beside $a° there is only the rest of a straight line." to null }
    Vale(say.first, say.second, skin.ground, skin.words, skin.glows, foot = 114.dp, pad = { when (step) { 0 -> Card("Slide it") { slide.walk(1.0, 900) { arrive() } }; 1 -> Row2 { Card("Close 5°") { set(open - 5) }; Card("Open 5°") { set(open + 5) } }; else -> { Sum("$a° + $need° = 180°", dark = skin.dark); Go("One question", dark = skin.dark) { onEnd() } } } }) { w, h -> val u = unit(h.value); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val v = sight(b, -20.0, a.toDouble(), 20.0, a.toDouble(), size, u).near; val p = v.plot(size); val c1 = p.at(P.polar(-20.0, b)); val c2 = p.at(P.polar(20.0, b)); val at = mix(c1, c2, slide.f); val armD = b + 180 - open; val knob = if (step == 0) at else c2 + ray(armD) * (76 * u)
        // It stands on the road, below the line and on its left: from the road's way back, round to the line.
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(step, knob, if (step == 0) c2 else c2 + ray(b + a) * (76 * u), b, open)) }.finger({ x -> held = step < 2 && (x - knob).getDistance() < 85 * u; held }, { x, by -> if (step == 0) { val s = (slide.goal + (by dot ray(b)) / (c2 - c1).getDistance()).coerceIn(0.0, 1.0); slide.set(s); if (s > 0.98) arrive() } else if (step == 1 && held) set( /* a fresh touch, not the one that slid it up */ step(dirOf(x - c2), b + 180).let { if (it < 0) 20.0 else it }) }, { _, _ -> held = false })) {
            Canvas(Modifier.fillMaxSize()) { land(skin, v, b, listOf(Lane(-20.0, a.toDouble(), promised = true), Lane(20.0, a.toDouble(), promised = true)), listOf(Lamp(0, Place.AL, "$a°")), u, set)
                val ring = c2 + ray(b + Place.BL.middle(a.toDouble())) * (62 * u); if (step == 0) { drawCircle(Color.White, 17 * u, ring); drawCircle(Dawn.two, 17 * u, ring, style = Stroke(3 * u)); beckon(at, u * 1.4f, t.value); keeper(at, b, b + a, u) }
                else { if (step == 1) bare(c2, b + a, 180.0 - a - open, 70 * u, u); fan(c2, armD, open, 46 * u, 1, u, if (skin.dark) Color(0xFFFFB59E) else Dawn.two); keeper(c2, b + if (flip.f < 0) 180.0 else 0.0, mix(b + a, armD, (1 - flip.f) / 2), u, 76f, abs(flip.f), 1f, knob = step == 1, held = held); plate(set, "${open.roundToInt()}°", c2 + ray(armD + open / 2) * seat(open, u, 24f, 62f, 90f), 19f, Color(0xFFFFE9DF), Dawn.two); if (step == 1 && !held) beckon(knob, u, t.value) } } } } }

/** Two card corners were cut at the first crossing. Only one of them fits the same place at the other. */
@Composable
private fun TwoCards(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; val a = remember { rng.nextInt(50, 72) }; val b = remember { stage.bearing(a.toDouble(), most = 26.0) }; var step by remember { mutableIntStateOf(0) }; var which by remember { mutableStateOf<Int?>(null) }; var by by remember { mutableStateOf(Offset.Zero) }; val home = rememberEase(0.0, stage.still); var last by remember { mutableStateOf(Offset.Zero) }; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); var held by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(false) }
    val say = when (step) { 0 -> "Which card, cut from the 'lower' crossing, fits the ringed corner?" to "Drag a card there."; 1 -> "'${180 - a}°' is far too wide: it lies right across the track." to "Try the other card."; else -> "'$a°' fits: the same place, carried along, keeps its size." to if (tried) "180° is for two corners side by side." else "The ${180 - a}° card belongs beside it." }
    fun drop(k: Int) { which = k; if (k == 0) { step = 2; buzz(); sounds.good() } else { step = 1; tried = true; sounds.thud(); home.set(0.0); home.walk(1.0, 2200) { if (which == 1) which = null } } }
    Vale(say.first, say.second, foot = 114.dp, pad = { if (step == 2) { Sum("$a° = $a°"); Go("One question") { onEnd() } } else Row2 { Card("Use $a°", on = which == null) { drop(0) }; Card("Use ${180 - a}°", on = which == null) { drop(1) } } }) { w, h -> val u = unit(h.value, 360f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val top = min(168 * u, size.height * 0.42f); val up = ray(b); val mid = Offset(size.width / 2, size.height * 0.40f); val c1 = mid - up * (top / 2); val c2 = mid + up * (top / 2)
        val rest = listOf(Offset(size.width * 0.24f, size.height - 26 * u), Offset(size.width * 0.70f, size.height - 26 * u)); fun apex(k: Int) = rest[k]
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(step, rest[0], c2, b, a.toDouble())) }.finger({ x -> val k = (0..1).minBy { (x - apex(it) - ray(90.0) * (30 * u)).getDistance() }; val ok = step < 2 && which == null && (x - apex(k) - ray(90.0) * (30 * u)).getDistance() < 80 * u; if (ok) { held = true; which = k; by = Offset.Zero }; ok }, { _, d -> by += d },
            { _, tapped -> held = false; val k = which; if (k != null) { val at = apex(k) + by; if (tapped || (at - c2).getDistance() < 74 * u) drop(k) else which = null } })) {
            Canvas(Modifier.fillMaxSize()) { fan(c1, b, a.toDouble(), 40 * u, 0, u); fan(c1, b + a, 180.0 - a, 40 * u, 1, u); val ring = c2 + ray(b + a / 2.0) * (52 * u)
                lane(Skin.TRACKS, c1, b + a, u); lane(Skin.TRACKS, c2, b + a, u); crossing(Skin.TRACKS, c1, b, u); for (c in listOf(c1, c2)) promise(c - ray(b + a) * (74 * u), b + a, u)
                if (which == null || held) { drawCircle(Color.White, 16 * u, ring); drawCircle(Dawn.one, 16 * u, ring, style = Stroke(2.8f * u)); beckon(ring, u, t.value, Dawn.one) }
                plate(set, "$a°", c1 + ray(b + a / 2.0) * seat(a.toDouble(), u), 17f, Color(0xFFE4F6F4), Dawn.one); plate(set, "${180 - a}°", c1 + ray(b + a + (180 - a) / 2.0) * seat(180.0 - a, u, 25f, 58f), 17f, Color(0xFFFFE9DF), Dawn.two)
                for (k in 0..1) { val deg = if (k == 0) a.toDouble() else 180.0 - a; val laid = which == k && !held; val at = if (held && which == k) apex(k) + by else if (laid) c2 else apex(k); val from = if (laid || held && which == k) b else 90 - deg / 2; val ink = if (k == 0) Dawn.one else Dawn.two
                    val path = shaped { moveTo(at.x, at.y); val r = 66 * u; val s = at + ray(from) * r; lineTo(s.x, s.y); for (i in 1..12) { val q = at + ray(from + deg * i / 12) * r; lineTo(q.x, q.y) }; close() }; drawPath(path, (if (k == 0) Color(0xFFBFE6E2) else Color(0xFFF7C9BA)).copy(alpha = if (laid) 0.86f else 1f)); drawPath(path, ink, style = Stroke(2.4f * u, join = StrokeJoin.Round)); if (laid && k == 1) bare(c2, b + a, 180.0 - 2 * a, 66 * u, u)
                    plate(set, "${deg.roundToInt()}°", at + ray(from + deg / 2) * (40 * u), 19f, Color.White, ink) } } } } }

/** Tracks over a road, the upper one free to turn about its crossing. */
@Composable
private fun Pivot(b: Double, t1: Double, t2: Double, lamps: List<Lamp>, promised: Boolean, free: Boolean, z: Float, step: Int, still: Boolean, onTurn: (Double) -> Unit, more: DrawScope.(Plot, View, Float) -> Unit, h: Float, w: Float) { val u = unit(h); val size = with(LocalDensity.current) { Size(w * density, h * density) }; val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!still, awake); var held by remember { mutableStateOf(false) }; var grab by remember { mutableDoubleStateOf(0.0) }; val si = sight(b, -20.0, t1, 20.0, t2, size, u); val v = si.at(z); val c2 = si.near.plot(size).at(P.polar(20.0, b)); val knob = c2 - ray(b + t2) * (98 * u)
    Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(Mending(step, knob, c2, b, t2)) }.finger({ at -> held = free && ((at - knob).getDistance() < 80 * u || (at - c2 - ray(b + t2) * (98 * u)).getDistance() < 60 * u); if (held) grab = t2 - step(b, dirOf(c2 - at)).mod(180.0); held }, { at, _ -> onTurn((step(b, dirOf(c2 - at)).mod(180.0) + grab)) }, { _, _ -> held = false })) {
        Canvas(Modifier.fillMaxSize()) { land(Skin.TRACKS, v, b, listOf(Lane(-20.0, t1, promised = promised), Lane(20.0, t2, promised = promised)), lamps, u, set, 1 - 0.5f * z, (1 - 2 * z).coerceIn(0f, 1f)); verdict(Skin.TRACKS, si, v, b, -20.0, t1, 20.0, t2, u, set, ramp(z, 0.85f, 1f)); if (free) { if (!held) beckon(knob, u, t.value, PLUM); handle(knob, u) }; more(v.plot(size), v, u) } } }

/** Inside, on the same side, two equal corners: they meet quite near. Turned until they never do, the numbers are not equal. */
@Composable
private fun EqualPair(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; val a = remember { rng.nextInt(66, 79) }; val b = remember { stage.bearing(a.toDouble(), (180 - a).toDouble(), 34.0) }; var step by remember { mutableIntStateOf(0) }; var t2 by remember { mutableDoubleStateOf(180.0 - a) }; val z = rememberEase(0.0, stage.still); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val m = meeting(a.toDouble(), t2)
    fun turn(v: Double) { if (step != 2) return; val q = if (abs(v - a) < 1.4) a.toDouble() else v.roundToInt().toDouble().coerceIn(a - 16.0, 180.0 - a + 8); if (q != t2) { t2 = q; if (q == a.toDouble()) { step = 3; buzz(); sounds.good() } } }
    val say = when (step) { 0 -> "'$a°' and '$a°' are equal. Does that mean the tracks 'never' meet?" to null; 1 -> "They meet, at a corner of '${180 - 2 * a}°'. Equal numbers did not help here." to null; 2 -> "Now turn the upper track until they 'never' meet." to "Watch the two numbers."; else -> "Never, and the numbers are '$a°' and '${180 - a}°'." to "Together they make a 'straight line'." }
    Vale(say.first, say.second, foot = 120.dp, pad = { when (step) { 0 -> Go("Go up") { z.walk(1.0, 1800) { step = 1; sounds.thud() } }; 1 -> Go("Back down", !z.busy) { z.walk(0.0, 900); step = 2 }; 2 -> { Ribbon(m); Row2 { Card("↺ 4°", says = "Turn the upper track 4 degrees left") { turn(t2 + 4) }; Card("4° ↻", says = "Turn the upper track 4 degrees right") { turn(if (t2 > a && t2 - 4 < a) a.toDouble() else t2 - 4) } } }; else -> { Sum("$a° + ${180 - a}° = 180°"); Go("One question") { onEnd() } } } }) { w, h ->
        Pivot(b, a.toDouble(), t2, listOf(Lamp(0, Place.AL, "$a°"), Lamp(1, Place.BL, "${180 - t2.roundToInt()}°")), step == 3, step == 2, z.f, step, stage.still, ::turn, { _, _, _ -> }, h.value, w.value) } }

/** One corner is known and the other is claimed. The other line turns freely under the claim, until it is promised to be parallel. */
@Composable
private fun LooseLine(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; val a = remember { rng.nextInt(54, 74) }; val b = remember { stage.bearing(a.toDouble(), a + 14.0, 34.0) }; var step by remember { mutableIntStateOf(0) }; val first = remember { a + rng.nextInt(9, 14) }; var t2 by remember { mutableDoubleStateOf(first.toDouble()) }; var low by remember { mutableDoubleStateOf(first.toDouble()) }; var high by remember { mutableDoubleStateOf(first.toDouble()) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val snap = rememberEase(0.0, stage.still); var from by remember { mutableDoubleStateOf(0.0) }
    fun turn(v: Double) { if (step != 0) return; t2 = v.roundToInt().toDouble().coerceIn(28.0, 152.0); low = min(low, t2); high = max(high, t2); if (high - low >= 30) { step = 1; sounds.pop() } }
    val now = if (snap.busy) from + (a - from) * snap.f else t2
    val say = when (step) { 0 -> "One corner is '$a°'. Turn the upper track: must the other be '$a°' too?" to null; 1 -> "Your $a° never changed, but the other corner ran from '${low.roundToInt()}°' to '${high.roundToInt()}°'." to "Without a promise, it can be anything."; else -> "Now 'parallel' is promised: the arrows hold the track." to "Only now must the other corner be '$a°'." }
    Vale(say.first, say.second, foot = 114.dp, pad = { when (step) { 0 -> Row2 { Card("↺ 8°", says = "Turn the upper track 8 degrees left") { turn(t2 + 8) }; Card("8° ↻", says = "Turn the upper track 8 degrees right") { turn(t2 - 8) } }; 1 -> Go("Promise parallel") { from = t2; t2 = a.toDouble(); snap.set(0.0); snap.walk(1.0, 700) { buzz(); sounds.good() }; step = 2 }; else -> { Sum("a ∥ b ⇒ $a° = $a°"); Go("One question", !snap.busy) { onEnd() } } } }) { w, h ->
        Pivot(b, a.toDouble(), now, listOf(Lamp(0, Place.AL, "$a°"), Lamp(1, Place.AL, "${now.roundToInt()}°")), step == 2 && !snap.busy, step == 0, 0f, step, stage.still, ::turn, { p, _, u -> if (step < 2 && high > low) { val c = p.at(P.polar(20.0, b)); drawArc(PLUM.copy(alpha = 0.35f), -(b + high).toFloat(), (high - low).toFloat(), false, c - Offset(112 * u, 112 * u), Size(224 * u, 224 * u), style = Stroke(9 * u)) } }, h.value, w.value) } }
