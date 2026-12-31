package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Way in 3, "Stand where far equals tall": walk until the corner at your eye is 45°, and your steps have measured the palm.

private const val EYE = 1.5

@Composable
internal fun GroveWay(stage: Stage) { val tilt = rememberTilt(); val senses by remember { derivedStateOf { tilt.value != null } }; var way by remember { mutableStateOf("") }; val pick = way.ifEmpty { if (senses && !stage.moving) "ASK" else "DRAWN" }
    when (pick) { "ASK" -> { val t = Hue.grove; Place(t, when (stage.depth) { 1 -> "How tall is a real tree? Its 'lean' and your feet will tell."; 2 -> "Measure a real tree, from wherever there is 'room' to stand."; else -> "A tree you can't even walk to. Can it still be 'measured'?" }, "Outside, stand away from roads.", pad = { Go(t, "Go out and try") { way = "REAL" }; Tag("Stay in the drawn grove") { way = "DRAWN" } }) { area -> Grove(stage, "ASK", area, 12.0, 13.5, 20.0, "Someone looks up at the top of a palm") } }
        "REAL" -> RealSight(stage, { way = "DRAWN" }) { tilt.value?.turn?.let { abs(abs(it) - 90) } }
        else -> { LaunchedEffect(Unit) { way = "DRAWN" }; when (stage.depth) { 1 -> FarIsTall(stage); 2 -> NoRoom(stage); else -> AcrossRiver(stage) } } } }

/** The corner at the eye when the top of something [tall] metres high is seen from [d] metres away. */
internal fun sight(d: Double, tall: Double, eye: Double = EYE) = atanD((tall - eye) / d)

// ------------------------------------------------------------------------------------------------ the scene

/** The grove behind and the land in front, worked out once for each size. The ground lies at [y]. */
internal class Trees(area: Size, private val y: Float, private val den: Float) { private val w = area.width
    private val back = List(2) { j -> Path().apply { for (i in 0 until 6 - j) farPalm(Offset(w * (((i * 37 + 11 + j * 23) % 100) / 100f), y + 2), min(y * 0.62f, 250 * den) * (if (j == 0) 0.72f else 0.95f) * (0.8f + ((i * 53) % 40) / 100f), (if (i % 2 == 0) 9f else -12f) * den) } }
    private val land = List(5) { i -> val v = y + (30 + 26 * i + 5 * i * i) * den; Path().apply { moveTo(0f, v + 7 * den); cubicTo(w * 0.3f, v - (9 + 3 * i) * den, w * 0.65f, v + (11 + 3 * i) * den, w, v - 3 * den); lineTo(w, area.height + 2); lineTo(0f, area.height + 2); close() } }
    private val haze = Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0xCCFFFFFF)), y - 90 * den, y)
    fun draw(s: DrawScope, time: Float, still: Boolean) = with(s) { drawPath(back[1], Color(0xFFBCE3D3)); drawPath(back[0], Color(0xFF9DD0B4)); for (i in 0..2) { val o = Offset((w * (0.18f + 0.27f * i) + time * dp(5f + i)) % (w * 1.1f), y * (0.10f + 0.07f * ((i * 2) % 3))); val b = dp(7f); val lift = dp(3f) + (if (still) 0f else dp(2f) * sin(time * 5f + i)); for (k in listOf(-1f, 1f)) drawLine(Color(0xFF4E7F86), o, o + Offset(b * k, -lift), dp(1.8f), StrokeCap.Round) }
        drawRect(haze, Offset(0f, y - dp(90f)), Size(w, dp(90f))); drawRect(Color(0xFF7DBE54), Offset(0f, y), Size(w, size.height - y + 1)); for ((i, p) in land.withIndex()) drawPath(p, if (i % 2 == 0) Color(0xFF70B34A) else Color(0xFF7DBE54)); drawRect(Color(0xFF5FA03E), Offset(0f, y), Size(w, dp(3.4f))) } }
/** Something tall, exactly [high] pixels from its foot to its top. */
internal fun DrawScope.tall(path: Path, thing: String, foot: Offset, high: Float, sway: Float) { val top = foot - Offset(0f, high); when (thing) { "palm" -> palm(path, foot, high, sway)
    "lamp post" -> { drawLine(Color(0xFF33424B), foot, top, dp(6f), StrokeCap.Round); drawLine(Color(0xFF33424B), top + Offset(0f, dp(2f)), top + Offset(dp(20f), dp(5f)), dp(4f), StrokeCap.Round); drawCircle(Color(0xFFFFD24A), dp(6f), top + Offset(dp(20f), dp(11f))); drawRect(Color(0xFF33424B), foot - Offset(dp(7f), dp(8f)), Size(dp(14f), dp(8f))) }
    "house" -> { val w = min(high * 0.9f, dp(62f)); path.rewind(); path.moveTo(top.x, top.y); path.lineTo(top.x + w / 2, foot.y - high * 0.62f); path.lineTo(top.x + w / 2, foot.y); path.lineTo(top.x - w / 2, foot.y); path.lineTo(top.x - w / 2, foot.y - high * 0.62f); path.close(); drawPath(path, Color(0xFFF1C27B)); path.rewind(); path.moveTo(top.x, top.y); path.lineTo(top.x + w * 0.62f, foot.y - high * 0.56f); path.lineTo(top.x - w * 0.62f, foot.y - high * 0.56f); path.close(); drawPath(path, Color(0xFFB4452C)); drawRect(Color(0xFF7A4A22), foot - Offset(w * 0.11f, high * 0.28f), Size(w * 0.22f, high * 0.28f)) }
    "water tower" -> { val w = min(high * 0.44f, dp(48f)); for (x in listOf(-0.38f, 0.38f)) drawLine(Color(0xFF6D7C86), foot + Offset(w * x, 0f), top + Offset(w * x, high * 0.3f), dp(4.4f)); for (i in 1..3) drawLine(Color(0xFF6D7C86), foot + Offset(-w * 0.38f, -high * 0.7f * (i - 1) / 3), foot + Offset(w * 0.38f, -high * 0.7f * i / 3), dp(1.8f)); drawRoundRect(Color(0xFF4C8FB5), top + Offset(-w / 2, high * 0.06f), Size(w, high * 0.27f), androidx.compose.ui.geometry.CornerRadius(dp(6f))); path.rewind(); path.moveTo(top.x, top.y); path.lineTo(top.x + w / 2, top.y + high * 0.09f); path.lineTo(top.x - w / 2, top.y + high * 0.09f); path.close(); drawPath(path, Color(0xFF2F6684)) }
    else -> { val w = min(high * 0.22f, dp(24f)); for (s in listOf(-1f, 1f)) drawLine(Color(0xFFB5382A), foot + Offset(w * s, 0f), top + Offset(w * 0.12f * s, high * 0.06f), dp(3f)); for (i in 0 until 6) { val a = i / 6f; val b = (i + 1) / 6f; fun e(t: Float, s: Float) = foot + Offset(w * s * (1 - 0.88f * t), -high * 0.94f * t)
drawLine(Color(0xFFB5382A), e(a, -1f), e(b, 1f), dp(1.8f)); drawLine(Color(0xFFB5382A), e(a, 1f), e(b, -1f), dp(1.8f)) }; drawLine(Color(0xFF5C6B73), top, top + Offset(0f, high * 0.10f), dp(3.4f)); for (s in listOf(-1f, 1f)) drawLine(Color.White, top + Offset(w * 0.3f * s, high * 0.09f), top + Offset(w * 0.3f * s, high * 0.19f), dp(4f), StrokeCap.Round) } } }

/**
 * Someone [d] metres from a palm [tall] metres high, all drawn true. [far]: how many metres of ground are shown. [folds]: how far the level line has swung up the trunk (1 is one length, 2 is two).
 * [water]: a stretch of river, in metres from the palm. [pegs]: where pegs stand. [shake]: degrees the line of sight is off the top. [asked]: the height is not told.
 */
@Composable
internal fun Grove(stage: Stage, beat: String, area: Size, d: Double, tall: Double, far: Double, says: String, folds: Double = 0.0, water: ClosedFloatingPointRange<Double>? = null, pegs: List<Double> = emptyList(), shake: Double = 0.0, high: Double = EYE, told: String = "", line: Boolean = true, way: String = "", onWalk: ((Double) -> Unit)? = null, thing: String = "palm", dText: String = "${len(d)} m", mist: Float = 0f, what: Any? = null, over: DrawScope.(Field, GeoSetter) -> Unit = { _, _ -> }) {
    val den = LocalDensity.current.density; val set = rememberGeo(); val path = remember { Path() }; val awake = rememberAwake(); val time by rememberFrames(!stage.still && mist < 0.99f, awake); val k = min((area.width - 88 * den) / far, (area.height - 64 * den) / (tall + 0.6)).toFloat(); val f = remember(area, k, tall, what as? TallThing) { val leaves = if (thing == "palm") (tall * k * 0.26).toFloat() + 6 * den else 0f; Field(Offset(area.width - max(62 * den, min(leaves, area.width - (if (what is TallThing) d * k + 72 * den else far * k + 26 * den).toFloat())), area.height - 38 * den - rise(area.height, ((tall + 0.6) * k).toFloat() + 64 * den)), k) }; var off by remember { mutableDoubleStateOf(0.0) }; val trees = remember(area, f) { Trees(area, f.o.y, den) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(beat, { p -> f.at(-p.x, p.y) }, what ?: d, tall)) }.wakes(awake).fingerFor(beat, { o -> if (onWalk != null) { val p = -f.back(o).x; off = if (abs(p - d) * k < 44 * den) d - p else 0.0 }; onWalk != null }, { o, _ -> onWalk?.invoke(-f.back(o).x + off) })) {
        val y = f.o.y; val w = size.width; val sway = if (stage.still) 0f else sin(time * 0.9f)
        trees.draw(this, time, stage.still)
        if (water != null) { val a = f.at(-water.endInclusive, 0.0).x.coerceAtLeast(0f); val b = f.at(-water.start, 0.0).x; val deep = size.height - y; path.rewind(); path.moveTo(a, y); path.lineTo(b, y); path.quadraticTo(b + deep * 0.02f, y + deep * 0.5f, b + deep * 0.22f, size.height + 2); path.lineTo(a - deep * 0.34f, size.height + 2); path.quadraticTo(a - deep * 0.05f, y + deep * 0.5f, a, y); path.close(); drawPath(path, Color(0xFF3FA7CF)); drawPath(path, Color(0xFF8A6B3A), style = androidx.compose.ui.graphics.drawscope.Stroke(dp(2f))); val n = (deep / dp(17f)).toInt().coerceIn(1, 14); for (i in 0 until n) { val t = (i + 0.6f) / n; val x = a - deep * 0.2f * t + (b - a + deep * 0.3f * t) * ((i * 41 % 70) / 100f + 0.05f) + dp(5f) * sway; drawLine(Color(0xBBFFFFFF), Offset(x, y + deep * t), Offset(x + dp(10f + 8f * t), y + deep * t), dp(1.8f), StrokeCap.Round) } }
        tall(path, thing, f.o, (tall * k).toFloat(), sway); val eye = f.at(-d, high); val seen = sight(d, tall, high) + shake; val hit = f.at(0.0, high + d * tanD(seen)); val foot = f.at(0.0, high)
        for (g in pegs) { val o = f.at(-g, 0.0); drawLine(Color(0xFF5B2B12), o + Offset(0f, dp(5f)), o - Offset(0f, dp(14f)), dp(4f), StrokeCap.Round); drawCircle(Hue.red, dp(5f), o - Offset(0f, dp(15f))) }
        person(path, f.at(-d, 0.0), high.toFloat() * k, 1f, up = seen)
        if (line) { dashed(eye, foot, Hue.along, 2.6f); drawLine(Hue.slope, eye, hit, dp(3f), StrokeCap.Round); lean(eye, seen, 27f, Hue.night, fill = true); label(set, "${seen.roundToInt()}°", leanSpot(eye, seen, 49f, under = false), size = 16) }
        for (n in 0 until kotlin.math.ceil(folds).toInt()) { val v = (folds - n).coerceIn(0.0, 1.0); val c = f.at(0.0, high + n * d); val e = c + turned(Offset((-d * k).toFloat(), 0f), 90.0 * v); drawLine(Hue.along, c, e, dp(5f), StrokeCap.Round); if (v >= 1) label(set, "${len(d)} m", (c + e) / 2f + Offset(-dp(if (told.isEmpty()) 0f else 27f), 0f), Hue.along, Color.White, 15) }
        if ((line || onWalk != null) && mist < 0.5f) gauge(set, Offset(eye.x, y + dp(19f)), Offset(f.o.x, y + dp(19f)), dText, Hue.along, size = 15)
        if (told.isNotEmpty()) { val o = Offset(dp(34f), 0f); gauge(set, f.at(0.0, tall) + o, f.o + o, told, Hue.up, size = 15) }
        if (onWalk != null) { val o = f.at(-d, 0.0) + Offset(0f, dp(19f)); grab(o, Offset(1f, 0f)) }; over(f, set); cover(mist, y) }
    if (onWalk != null) QuietSpot("The walker", f.at(-d, 0.7)) {} }
@Composable private fun WalkKeys(d: Double, a: String, least: Double, most: Double, onWalk: (Double) -> Unit) = Line { Key("One metre back", Icon.LEFT, d < most) { onWalk(d.roundToInt() + 1.0) }; Plate(a); Key("One metre closer", Icon.RIGHT, d > least) { onWalk(d.roundToInt() - 1.0) } }

// ------------------------------------------------------------------------------------------------ depth 1: far equals tall

@Composable
private fun FarIsTall(stage: Stage) { val t = Hue.grove; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var beat by remember { mutableStateOf("WALK") }; var d by remember { mutableDoubleStateOf(19.0) }; val fold = rememberEase(0.0, stage.still); var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; val q = remember { TallThing(12, 45, EYE, "palm", false, true) }; val d2 = remember { listOf(7, 8, 9, 14, 15, 16).random(stage.rng) }; val q2 = remember { TallThing(d2, 45, EYE, "palm", false, true) }; val second = beat == "AGAIN" || beat == "TYPE2" || beat == "END"; val tall = if (second) d2 + EYE else 13.5; val most = if (second && d2 < 11) 13.0 else 20.0; val now = if (second) q2 else q; val a = sight(d, tall)
    fun walk(v: Double) { val n = ((v * 2).roundToInt() / 2.0).coerceIn(4.0, most); if (n != d) { d = n; buzz() }; if (abs(sight(d, tall) - 45) < 0.4) { d = tall - EYE; sounds.good(); beat = if (beat == "WALK") "HERE" else "TYPE2"; stage.asked() } }
    Place(t, when (beat) { "WALK" -> "How tall is this palm? Walk until the corner at your eye is '45°'."; "HERE" -> "Here it is 45°, and you stand '12 m' from the palm."; "FOLD" -> if (fold.busy) "Up it goes ..." else "At 45° the top is as far 'above your eye' as you are away."; "TYPE" -> "So how tall is the 'whole' palm?"
            "TOLD" -> if (q.right(said)) "Yes, '13.5 m': 12 above your eye, and your eye is 1.5 m up." else q.means(said); "AGAIN" -> "Another palm. Find its height with your 'feet'."; "TYPE2" -> "45° at '$d2 m'. How tall is this one?"; else -> if (q2.right(said)) "Yes: $d2 + 1.5 = '${len(tall)} m'. You never climbed it." else q2.means(said) },
        when (beat) { "TYPE" -> "Your eye is 1.5 m above the ground."; "TOLD" -> if (q.right(said)) "" else "12 + 1.5 = 13.5 m"; "END" -> if (q2.right(said)) "" else "$d2 + 1.5 = ${len(tall)} m"; else -> "" }, pads = 74, pad = { when (beat) {
            "WALK", "AGAIN" -> WalkKeys(d, "${len(d)} m, ${a.roundToInt()}°", 4.0, most) { walk(it) }
            "HERE" -> Go(t, "Swing the 12 m up") { beat = "FOLD"; fold.go(1.0, 1400) { sounds.pop() } }
            "FOLD" -> Go(t, "Next", !fold.busy) { beat = "TYPE"; stage.asked() }
            "TYPE", "TYPE2" -> SumKeys(t, text, "m", emptyList(), onText = { text = it }) { said = it; stage.answered(now, now.heard(it), now.right(it), stage = 2); if (now.right(it)) sounds.good() else sounds.thud(); beat = if (beat == "TYPE") "TOLD" else "END" }
            "TOLD" -> Go(t, "Next") { beat = "AGAIN"; text = ""; d = if (d2 > 11) 6.0 else 13.0 }
            else -> Go(t, "Keep this") { stage.done(Keepsake("Stand where the top is at 45°. It is as high above your eye as you are far away.", "height = distance + eye", "45° at 12 m with the eye at 1.5 m: a palm of 13.5 m. 45° at $d2 m: ${len(tall)} m.")) } } }) { area ->
        val done = beat == "TOLD" || beat == "END"; Grove(stage, beat, area, d, tall, most + 0.5, "Someone stands ${len(d)} m from a palm and sees its top at ${a.roundToInt()}°", folds = if (second) (if (beat == "END") 1.0 else 0.0) else fold.v, told = if (done) "${len(tall)} m" else "", onWalk = if (beat == "WALK" || beat == "AGAIN") { v -> walk(v) } else null) { f, _ -> if (done) drawLine(Hue.red, f.at(0.0, 0.0), f.at(0.0, EYE), dp(6f), StrokeCap.Round) } } }

// ------------------------------------------------------------------------------------------------ depth 2: no room for 45°

@Composable
private fun NoRoom(stage: Stage) { val t = Hue.grove; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var beat by remember { mutableStateOf("BACK") }; var d by remember { mutableDoubleStateOf(4.0) }; val fold = rememberEase(0.0, stage.still); var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; val q = remember { TallThing(8, 63, EYE, "palm", false, true) }; val q2 = remember { TallThing(20, 27, EYE, "palm", false, true) }; val last = remember { Make.only("tall-thing", stage.rng, stage.world, TallThing(14, 52, 1.5, "palm", false, true)) { it is TallThing && it.seen && !it.askD } }
    if (beat == "ASK") { AskView(stage, last) { stage.done(Keepsake("Every lean has one number: how far up for each metre along. It is the tangent.", "height = distance × tan A + eye", "At 63° it is about 2, at 45° it is 1, at 27° about a half. From 8 m at 63°: 8 × 2 + 1.5 = 17.5 m.")) }; return }
    val low = beat == "OPEN" || beat == "OPENED"; val tall = if (low) 11.5 else 17.5; val a = sight(d, tall)
    fun walk(v: Double) { val n = ((v * 2).roundToInt() / 2.0).coerceIn(3.0, 8.0); if (n != d) { d = n; buzz() }; if (d >= 8) { sounds.thud(); beat = "EDGE" } }
    Place(t, when (beat) { "BACK" -> "How tall is this palm? Walk back until the corner is '45°'."; "EDGE" -> "The river stops you at 8 m, still at '63°'. No 45° here!"; "FOLD" -> if (fold.busy) "Up it goes ..." else "At 63° the top is '2 metres up' for each metre along."; "TYPE" -> "So how tall is the 'whole' palm?"; "TOLD" -> if (q.right(said)) "Yes: 8 × 2 + 1.5 = '17.5 m'." else q.means(said)
            "OPEN" -> "At 20 m it is '27°': 'half' a metre up for each along. How tall, with your eye 1.5 m up?"; "OPENED" -> if (q2.right(said)) "Yes: 20 × ½ + 1.5 = '11.5 m'." else q2.means(said); else -> "Each lean has its own 'metres up for 1 along'. That is its 'tangent'." },
        when (beat) { "TYPE" -> "Your eye is 1.5 m up."; "TOLD" -> if (q.right(said)) "" else "8 × 2 + 1.5 = 17.5 m"; "OPENED" -> if (q2.right(said)) "" else "20 × ½ + 1.5 = 11.5 m"; else -> "" }, pads = 74, pad = { when (beat) {
            "BACK" -> WalkKeys(d, "${len(d)} m, ${a.roundToInt()}°", 3.0, 8.0) { walk(it) }
            "EDGE" -> Go(t, "Swing the 8 m up") { beat = "FOLD"; fold.go(2.0, 2000) { sounds.pop() } }
            "FOLD" -> Go(t, "Next", !fold.busy) { beat = "TYPE"; stage.asked() }
            "TYPE", "OPEN" -> { val now = if (beat == "TYPE") q else q2; SumKeys(t, text, "m", emptyList(), onText = { text = it }) { said = it; stage.answered(now, now.heard(it), now.right(it), stage = 2); if (now.right(it)) sounds.good() else sounds.thud(); beat = if (beat == "TYPE") "TOLD" else "OPENED" } }
            "TOLD" -> Go(t, "Next") { beat = "OPEN"; text = ""; d = 20.0; stage.asked() }
            "OPENED" -> Go(t, "Next") { beat = "NAME" }
            else -> { Several(Trig.TAN, listOf(27, 45, 63)); Go(t, "Use one") { beat = "ASK"; stage.asked() } } } }) { area ->
        val done = beat == "TOLD" || beat == "OPENED"; Grove(stage, beat, area, if (beat == "NAME") 8.0 else d, tall, if (low) 21.0 else 15.0, "Someone stands ${len(d)} m from a palm and sees its top at ${a.roundToInt()}°", folds = if (low) 0.0 else fold.v, water = if (low) null else 8.6..15.0.coerceAtLeast(14.0), told = if (done) "${len(tall)} m" else "", onWalk = if (beat == "BACK") { v -> walk(v) } else null) } }

// ------------------------------------------------------------------------------------------------ depth 3: a palm across a river

@Composable
private fun AcrossRiver(stage: Stage) { val t = Hue.grove; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var beat by remember { mutableStateOf("FIRST") }; var d by remember { mutableDoubleStateOf(17.0) }; var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; val tall = 13.5; val q = remember { TallThing(12, 45, EYE, "palm", false, true) }; var shake by remember { mutableIntStateOf(0) }; val a = sight(d, tall); val at45 = abs(d - 12) < 0.01; val at27 = abs(d - 24) < 0.01
    fun walk(v: Double) { val n = ((v * 2).roundToInt() / 2.0).coerceIn(10.0, 25.0).let { if (it == 23.5) 24.0 else it } /* both would read 27° */; if (n != d) { d = n; buzz() } }
    Place(t, when (beat) { "FIRST" -> "The palm stands across a 'river'. Find the place where its top is at '45°'."; "SECOND" -> "Now walk back until it is '27°': 1 up for every 2 along."; "TYPE" -> "You walked '12 m' between the pegs, so how tall is the palm?"; "TOLD" -> if (q.right(said)) "Yes, '13.5 m', and you never crossed the water." else q.means(said)
            "WHY" -> "'One' height away at 45°, 'two' at 27°: between them you walked exactly one."; else -> if (shake == 0) "Hands shake. Tilt your line by '1°': how much does the height change?" else "1° off, and the height is wrong by '${len(abs(12 * (tanD(45.0 + shake) - 1)))} m'. Sight twice!" },
        when (beat) { "FIRST" -> if (at45) "Here it is." else ""; "SECOND" -> if (at27) "Here it is." else ""; "TYPE" -> "Your eye is 1.5 m up."; "TOLD" -> if (q.right(said)) "12 above your eye, and 1.5 below it." else "12 + 1.5 = 13.5 m"; "WHY" -> "That is the height above your 'eye'."; else -> "" }, pads = 74, pad = { when (beat) {
            "FIRST" -> { WalkKeys(d, "${a.roundToInt()}°", 10.0, 25.0) { walk(it) }; Go(t, "Put in a peg", at45) { beat = "SECOND"; sounds.thud() } }
            "SECOND" -> { WalkKeys(d, "${a.roundToInt()}°", 10.0, 25.0) { walk(it) }; Go(t, "Put in a peg", at27) { beat = "TYPE"; sounds.thud(); stage.asked() } }
            "TYPE" -> SumKeys(t, text, "m", emptyList(), onText = { text = it }) { said = it; stage.answered(q, q.heard(it), q.right(it), stage = 3); if (q.right(it)) sounds.good() else sounds.thud(); beat = "TOLD" }
            "TOLD" -> Go(t, "Why does that work?") { beat = "WHY" }; "WHY" -> Go(t, "Next") { beat = "SHAKE"; d = 12.0 }
            else -> { Line { Key("Tilt it down 1°", Icon.FALL, shake > -1) { shake-- }; Plate("${45 + shake}°"); Key("Tilt it up 1°", Icon.RISE, shake < 1) { shake++ }; Go(t, "Keep this", shake != 0) { stage.done(Keepsake("Two places on a line, one at 45° and one at 27°, measure something you can't walk to.", "walk between = height above the eye", "12 m from 45° back to 27°, with the eye at 1.5 m: the palm across the river is 13.5 m.")) } } } } }) { area ->
        Grove(stage, beat, area, d, tall, 26.0, "A palm across a river. Someone sees its top at ${a.roundToInt()}°", water = 1.6..9.0, pegs = when (beat) { "FIRST" -> emptyList(); "SECOND" -> listOf(12.0); else -> listOf(12.0, 24.0) }, shake = shake.toDouble(), told = if (beat == "TOLD" || beat == "WHY") "13.5 m" else "", dText = if (beat == "SHAKE") "12 m" else "?", onWalk = if (beat == "FIRST" || beat == "SECOND") { v -> walk(v) } else null, line = beat != "WHY" && beat != "TYPE" && beat != "TOLD") { f, set ->
            if (beat == "WHY" || beat == "TYPE" || beat == "TOLD") twoSights(f, set, 12.0, EYE, "12 m") } } }
/** The same top seen from [w] metres away at 45° and from twice as far at 27°, and the way between. */
private fun DrawScope.twoSights(f: Field, set: GeoSetter, w: Double, eye: Double, text: String) { for (g in listOf(w, 2 * w)) { val e = f.at(-g, eye); val a = if (g == w) 45.0 else atanD(0.5); drawLine(Hue.slope, e, f.at(0.0, w + eye), dp(2.6f), StrokeCap.Round); lean(e, a, 22f, Hue.night); label(set, "${a.roundToInt()}°", e + Offset(-dp(if (g == w) 12f else 0f), -dp(27f)), size = 14) }
    drawLine(Hue.along, f.at(-2 * w, eye), f.at(-w, eye), dp(4f), StrokeCap.Round); val y = f.o.y + dp(19f); gauge(set, Offset(f.at(-2 * w, 0.0).x, y), Offset(f.at(-w, 0.0).x, y), text, Hue.along, size = 15) }
// ------------------------------------------------------------------------------------------------ a real tree and the real phone

/** The real measuring. Depth 1 looks for the place where the top is at 45°, depth 2 takes any lean, depth 3 looks from two places and never walks to the tree.
 * [read] gives how far the phone's long edge leans from level, in degrees, or null when it lies too flat to tell. [onDrawn] goes back to the drawn grove. */
@Composable
private fun RealSight(stage: Stage, onDrawn: () -> Unit, read: () -> Double?) { val t = Hue.grove; val sounds = LocalSounds.current; val deep = stage.depth; var beat by remember { mutableStateOf("LOOK") }; var a by remember { mutableDoubleStateOf(45.0) }; var steps by remember { mutableIntStateOf(3) }; var counted by remember { mutableStateOf(false) }; var eye by remember { mutableDoubleStateOf(1.5) }; val live by remember { derivedStateOf { read()?.roundToInt() } }; val d = steps * STEP; val tall = d * (if (deep == 2) tanD(a) else 1.0) + eye
    /** One degree and one step wrong together: nobody measures better by hand. */
    val doubt = STEP + when (deep) { 1 -> d * (tanD(46.0) - 1); 2 -> d * (tanD(a + 1) - tanD(a)); else -> d * (1 / (1 / tanD(atanD(0.5) + 1) - 1) - 1) }
    val goal = if (beat == "BACK") 27 else if (deep == 2) null else 45
    if (beat == "LOOK" || beat == "BACK") { val source = remember { MutableInteractionSource() }; val now = live; val fits = now != null && (if (goal == null) now in 5..80 else abs(now - goal) <= 1)
        Box(Modifier.fillMaxSize().background(if (fits && goal != null) Color(0xFF1E7A3C) else Hue.grove.key).clickable(source, null, enabled = fits) { read()?.let { a = if (goal == 27) atanD(0.5) else goal?.toDouble() ?: it; sounds.good(); beat = if (beat == "LOOK") "HELD" else "STEPS" } }.semantics { contentDescription = "Tap anywhere to hold the lean" }) {
            Column(Modifier.align(Alignment.TopCenter).padding(22.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Say(when { beat == "BACK" -> "Walk 'straight back' from the tree and count your steps. Stop where it says '27°'."; goal == null -> "Hold the phone on its 'side', and look along its long edge at a treetop."; else -> "Hold the phone on its 'side', and look along it at a treetop. Stand where it says '45°'." }, Modifier.testTag("words"), sans(19.sp, Color.White, FontWeight.SemiBold, TextAlign.Center), Color(0xFFFFE08A)); Say("Never point it at the 'Sun'.", style = sans(16.sp, Color.White, align = TextAlign.Center), glow = Color(0xFFFFE08A)) }
            Geo(now?.let { "$it°" } ?: "Lift it up", Modifier.align(Alignment.Center).rotate(-90f), display(if (now == null) 34.sp else 84.sp, Color.White))
            Column(Modifier.align(Alignment.BottomCenter).padding(18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Say(when { now == null -> ""; fits -> "Now 'tap' to hold it."; goal == null -> if (now < 5) "That is almost level. Look 'up' at something tall." else "Too steep to measure well. Step 'back'."; now > goal -> "Step 'back' and it gets less."; else -> "Step 'closer' and it gets more." }, style = sans(19.sp, Color.White, FontWeight.SemiBold, TextAlign.Center), glow = Color(0xFFFFE08A)); Tag("Stay in the drawn grove", size = 15) { onDrawn() } } }; return }
    Place(t, when (beat) { "HELD" -> when (deep) { 1 -> "'45°': the top is as far 'above your eye' as you are away."; 2 -> "You see the top at '${a.roundToInt()}°'."; else -> "'45°'. Remember this place, and put a stone there." }; "STEPS" -> if (deep == 3) "How many steps was it from the stone 'back' to here?" else "Walk to the tree and count your 'steps'."; "EYES" -> "How high is your 'eye' above the ground?"; else -> "Your tree is about '${len(tall)} m' tall, give or take ${dec(kotlin.math.ceil(doubt), 0)} m." },
        when (beat) { "HELD" -> if (deep == 2) "Look again, or keep this one." else ""; "STEPS" -> "One step is about 0.7 m."; "OUT" -> if (deep == 2) "${len(d)} × tan ${a.roundToInt()}° + ${dec(eye, 1)}" else "${len(d)} + ${dec(eye, 1)} for your eye"; else -> "" }, pads = 74, pad = { when (beat) {
            "HELD" -> Line { Tag("Look again", size = 15) { beat = "LOOK" }; Go(t, if (deep == 3) "Walk back" else "Keep this one") { beat = if (deep == 3) "BACK" else "STEPS" } }
            "STEPS" -> Line { Key("One less", Icon.LESS, steps > 3) { steps--; counted = true }; Plate("$steps steps"); Key("One more", Icon.MORE, steps < 80) { steps++; counted = true }; Go(t, "Next", counted) { beat = "EYES" } }
            "EYES" -> Line { Key("Lower", Icon.LESS, eye > 0.8) { eye = ((eye * 10).roundToInt() - 1) / 10.0 }; Plate("${dec(eye, 1)} m"); Key("Higher", Icon.MORE, eye < 2.0) { eye = ((eye * 10).roundToInt() + 1) / 10.0 }; Go(t, "How tall?") { beat = "OUT" } }
            else -> Go(t, "Keep this") { stage.done(when (deep) { 1 -> Keepsake("Stand where the top is at 45°. It is as high above your eye as you are far away.", "height = distance + eye", "My tree: 45° from $steps steps away, my eye at ${dec(eye, 1)} m. About ${len(tall)} m tall."); 2 -> Keepsake("Your steps and one lean measure a tree: distance × tan of the lean, and your eye's height on top.", "height = distance × tan A + eye", "My tree: $steps steps away, ${a.roundToInt()}°, eye at ${dec(eye, 1)} m. About ${len(tall)} m tall."); else -> Keepsake("Two places on a line, one at 45° and one at 27°, measure a tree you never walk to.", "walk between = height above the eye", "My tree: $steps steps from 45° back to 27°, my eye at ${dec(eye, 1)} m. About ${len(tall)} m tall.") }) } } }) { area ->
        // Until the steps are counted nobody knows how far it is, so the picture says "?".
        val w = if (beat == "HELD") 10.5 else d.coerceIn(4.0, 60.0); val far = if (deep == 3 && beat != "HELD") 2 * w else w; val high = (w * (if (deep == 2) tanD(a) else 1.0) + eye).coerceIn(2.0, 90.0); val known = beat == "EYES" || beat == "OUT"; val two = deep == 3 && beat != "HELD"
        Grove(stage, beat, area, far, high, far * 1.25 + 2, "You and your tree, seen from the side", told = if (beat == "OUT") "${len(tall)} m" else "", dText = if (beat == "HELD") "?" else if (known) "${len(d)} m" else "$steps steps", high = eye, pegs = if (two) listOf(w, 2 * w) else emptyList(), line = !two) { f, set -> if (two) twoSights(f, set, w, eye, if (known) "${len(d)} m" else "$steps steps") } } }
/** An easy walking step, in metres. */
private const val STEP = 0.7
