package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// A real coin rolls on the glass of the phone itself. Width and turn are both read off one screen, so no ruler is needed.

/** What two marks on the glass say. [half]: the thing was too big, so it made half a turn only. */
internal class Rolled(val width: Double, val far: Double, val half: Boolean) { val ratio get() = far * (if (half) 2 else 1) / width
    /** One honest turn with a shaky finger; anything else was another number of turns. */
    val fair get() = ratio in 2.75..3.55 }

private enum class Coin { WHICH, FIT, SAY, ROLL, LAID }
@Composable
internal fun CoinWay(stage: Stage) { val deep = stage.depth; var real by remember { mutableStateOf<Boolean?>(null) }; var nth by remember { mutableIntStateOf(0) }; val got = remember { mutableStateListOf<Double>() }; var both by remember { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { if (deep <= 1) Make.plain(stage.rng, stage.world) else Make.of(stage.rng, Make.TURN, stage.world, stage.level()) }; val seen = got.joinToString(" and ") { nice(it) }
        AskView(stage, q) { stage.done(Keepsake("Once round is always a little more than 3 widths, whatever the size. That number is π.", if (deep <= 1) "" else "C = πd", "${if (real == true) "Two things rolled by hand on the phone" else "Two coins rolled on the phone"}: $seen widths in one turn.")) } }
    else if (both) Glass(if (got.any { it < 3.02 }) "By hand, 'about 3' both times. With great care it is always 3.14159…: 'π'." else if (deep <= 1) "Big or small, one 'turn' is about '3.14 widths'. That number is called 'π'." else "Turn ÷ width is always a bit more than 3: the number 'π', 3.14159…", pad = { Reach { got.forEachIndexed { i, r -> Sum("${if (i == 0) "1st" else "2nd"}: ${nice(r)} widths", 17) } }; Go("Go on") { ask = true } }) { k -> Bars(k, got) }
    else androidx.compose.runtime.key(nth, real) { OneRoll(stage, real, nth, onReal = { real = it }) { r -> got += r; if (nth == 1) both = true else nth = 1 } } }

@Composable private fun Glass(say: String, under: String = "", high: Int = 126, pad: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit, scene: @Composable androidx.compose.foundation.layout.BoxWithConstraintsScope.(Kit25) -> Unit) { val k = rememberKit(); Place(say, Grounds.glass, under, high = high, pad = pad) { scene(k) } }

/** Both turns, each laid out in its own widths: the same picture twice, in two sizes. */
@Composable private fun Bars(k: Kit25, got: List<Double>) = Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Two turns laid out: each is three widths and a bit" }) { mat(k); got.forEachIndexed { i, r -> val w = size.width * (if (i == 0) 0.17f else 0.255f); val x0 = size.width * 0.09f; val y = size.height * (if (i == 0) 0.30f else 0.66f); val c = COINS[i]
    drawLine(Hue.rim, Offset(x0, y), Offset(x0 + (r * w).toFloat(), y), 5 * k.d, StrokeCap.Round); for (j in 0 until 3) { coin(k, Offset(x0 + (j + 0.5f) * w, y - w / 2 - 5 * k.d), w / 2, 0.0, c, false); span(k, Offset(x0 + j * w, y + 13 * k.d), Offset(x0 + (j + 1) * w, y + 13 * k.d), Hue.across, 2.4f) }; flag(k, Offset(x0 + (r * w).toFloat(), y), 30 * k.d, Hue.rim); tag(k, "and a bit", Offset(x0 + (r * w).toFloat() - 14 * k.d, y + 32 * k.d), Hue.rim, 13f) } }

private val COINS = listOf(Color(0xFFD9A441) to Color(0xFF9A6A18), Color(0xFFB9C2CC) to Color(0xFF6C7884))
private fun DrawScope.mat(k: Kit25) { val s = 24 * k.d; var x = 0f; while (x < size.width) { drawLine(Color.White.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), 1.2f * k.d); x += s }; var y = 0f; while (y < size.height) { drawLine(Color.White.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 1.2f * k.d); y += s } }
/** A coin lying on the glass, turned by [deg] clockwise. Its mark starts on the left, where it touches the line. */
private fun DrawScope.coin(k: Kit25, c: Offset, r: Float, deg: Double, hue: Pair<Color, Color>, mark: Boolean = true) { drawCircle(Color.Black.copy(alpha = 0.18f), r, c + Offset(2 * k.d, 3 * k.d)); drawCircle(hue.second, r, c); drawCircle(hue.first, r - 2 * k.d, c); drawCircle(hue.second.copy(alpha = 0.6f), r * 0.80f, c, style = k.flat(1.4f))
    // A flower with eight petals and a rim of beads, so that the eye can see it turn.
    val p = k.path; for (i in 0 until 8) { val a = i * 45.0 - deg; val tip = c.toward(a, r * 0.62f); val s1 = c.toward(a + 17, r * 0.40f); val s2 = c.toward(a - 17, r * 0.40f); val from = c.toward(a, r * 0.17f); p.rewind(); p.moveTo(from.x, from.y); p.quadraticTo(s1.x, s1.y, tip.x, tip.y); p.quadraticTo(s2.x, s2.y, from.x, from.y); p.close(); drawPath(p, hue.second.copy(alpha = 0.8f)); drawCircle(hue.second.copy(alpha = 0.8f), r * 0.035f, c.toward(a + 22.5, r * 0.70f)) }
    drawCircle(hue.second.copy(alpha = 0.85f), r * 0.10f, c)
    if (mark) { val m = c.toward(180 - deg, r - 6 * k.d); drawCircle(Color.White, 6.5f * k.d, m); drawCircle(Hue.rim, 5 * k.d, m) } }

@Composable
private fun OneRoll(stage: Stage, real: Boolean?, nth: Int, onReal: (Boolean) -> Unit, onDone: (Double) -> Unit) { val sound = LocalSounds.current; val buzz = rememberBuzz(); val deep = stage.depth
    var phase by remember { mutableStateOf(if (real == null) Coin.WHICH else Coin.FIT) }; var ring by remember { mutableFloatStateOf(0f) }; var touched by remember { mutableStateOf(false) }; var told by remember { mutableStateOf("") }; var rolled by remember { mutableFloatStateOf(0f) }; var bet by remember { mutableStateOf<Float?>(null) }; var end by remember { mutableStateOf<Rolled?>(null) }
    val lay by rememberRun(end, stage.still, 1500); var h by remember { mutableFloatStateOf(1f) }; var u by remember { mutableFloatStateOf(1f) }
    val share = remember { if (nth == 0) 0.074f + 0.012f * stage.rng.nextFloat() else 0.104f + 0.009f * stage.rng.nextFloat() }
    // The line runs down the left side; all lengths are in pixels.
    val truth = share * h; val top = if (real == false) truth + 8 * u else 16 * u; val long = if (real == false) h - 2 * top else h - 40 * u; val half = 2 * PI * ring > long; val turn = (if (half) PI else 2 * PI).toFloat() * ring
    LaunchedEffect(h) { if (ring == 0f && h > 1f) ring = (if (nth == 0) 0.05f else 0.16f) * h }
    fun fit() { val off = ring / truth; if (real == false && abs(off - 1) > 0.05f) { told = if (off < 1) "The ring still cuts the coin. Pull it 'wider'." else "There is a gap. Make the ring tighter."; return }
        if (half && PI * ring > long) { told = "That is too big for this phone. Find something 'smaller'."; return }; if (real == false) ring = truth; buzz(); told = ""; phase = if (deep >= 3) Coin.SAY else Coin.ROLL; rolled = 0f }
    fun mark() { if (real == false) { val off = rolled / turn; if (abs(off - 1) > 0.035f) { told = if (off < 1) "Not a full 'turn' yet. The mark must touch the line again." else "That is more than one 'turn'. Go back a little."; return }; rolled = turn }
        val r = Rolled(2.0 * ring, rolled.toDouble(), half); if (!r.fair) { told = if (r.ratio < 3) (if (half) "That is less than 'half a turn'. Roll on until the mark is on the far side." else "Not a full 'turn' yet. The mark must touch the line again.") else "That is more than one 'turn'. Go back a little."; return }; end = r; told = ""; phase = Coin.LAID; sound.good()
        bet?.let { stage.estimated(Sense.LENGTH, it.toDouble(), r.far) } }
    val words = told.ifEmpty { when (phase) { Coin.WHICH -> if (deep >= 3) "Is one 'turn' as many 'widths' for every round thing? Roll one and see." else "Is there something 'round' near you: a coin, a lid, a ring?"
        Coin.FIT -> if (real == true) (if (nth == 0) "Lay it on the glass. Pull the ring until it just shows 'all round'." else "Now a thing of 'another size'. Fit the ring again.") else if (nth == 0) "Pull the ring until it just fits 'round' the coin." else "A bigger coin. Fit the ring 'round' it."
        Coin.SAY -> "It will roll down the line. Where will its mark touch 'again'? Tap there."
        Coin.ROLL -> if (real == true) (if (half) "Roll it down the line, until the place that touched first is on the 'far' side. Tap there." else "Roll it down the line, until the place that touched first touches 'again'. Tap there.") else "Roll it down the line until its mark touches the line 'again'."
        Coin.LAID -> if (lay < 1f) "How many 'widths' are in it?" else (if (end!!.half) "Two half turns: " else "One 'turn' is ") + "'${nice(end!!.ratio)} widths'." + if (end!!.ratio > 3.02) " Three, and a bit." else " A finger is never quite exact." } }
    Glass(words, pad = { when (phase) { Coin.WHICH -> { Go("Yes, I have one") { onReal(true) }; Pick("No. Give me one") { onReal(false) } }
        Coin.FIT -> Reach { Pick("Tighter") { ring = (ring - 2 * u).coerceAtLeast(12 * u); touched = true; told = "" }; Pick("Wider") { ring += 2 * u; touched = true; told = "" }; Go("It fits", touched) { fit() } }
        Coin.SAY -> Reach { val s = long / 40; Pick("Up") { bet = ((bet ?: (long / 2)) - s).coerceAtLeast(s) }; Pick("Down") { bet = ((bet ?: (long / 2)) + s).coerceAtMost(long) }; Go("There", bet != null) { phase = Coin.ROLL } }
        Coin.ROLL -> Reach { Pick("Back") { rolled = (rolled - turn / 24).coerceAtLeast(0f); told = "" }; Pick("Roll on") { rolled = (rolled + turn / 24).coerceAtMost(long); told = "" }; Go("Here", rolled > 8 * u) { mark() } }
        Coin.LAID -> { if (lay >= 1f && deep > 1) Sum("turn ÷ width ≈ ${nice(end!!.ratio)}"); Go("Go on", lay >= 1f) { onDone(end!!.ratio) } } } }) { k ->
        val size = constraints.box(); LaunchedEffect(size) { h = size.height; u = k.d }
        val c = Offset(size.width / 2, size.height / 2); val x = 34 * k.d; val hue = COINS[nth]
        Canvas(Modifier.fillMaxSize().testTag("glass").semantics { contentDescription = when (phase) { Coin.WHICH -> "The glass of your phone"; Coin.FIT -> "A ring on the glass, to fit round " + (if (real == true) "your own round thing" else "a coin"); Coin.LAID -> "Widths laid along one turn"; else -> "A line down the glass. The coin has rolled ${(100 * rolled / long).toInt()} hundredths of it" } }.fingerFor(phase, onDown = { phase == Coin.FIT || phase == Coin.ROLL || phase == Coin.SAY },
            onMove = { at, by -> when (phase) { Coin.FIT -> { val was = (at - by - c).getDistance(); ring = (ring + (at - c).getDistance() - was).coerceIn(12 * k.d, size.width * 0.46f); touched = true; told = "" }
                Coin.ROLL -> { if (real == true) rolled = (at.y - top).coerceIn(0f, long) else { val was = rolled; rolled = (rolled + by.y).coerceIn(0f, long); val a = (was / turn).toInt(); if ((rolled / turn).toInt() != a) buzz() }; told = "" }
                Coin.SAY -> bet = (at.y - top).coerceIn(8 * k.d, long); else -> {} } },
            onUp = { at, tapped -> if (tapped) { if (phase == Coin.SAY) bet = (at.y - top).coerceIn(8 * k.d, long) else if (phase == Coin.ROLL && real == true) rolled = (at.y - top).coerceIn(0f, long) } })) {
            mat(k)
            if (phase == Coin.WHICH) { val r = size.width * 0.17f; coin(k, c - Offset(r * 1.15f, r * 0.3f), r, 20.0, COINS[0], false); drawCircle(Color(0xFF7FA8D8), r * 0.95f, c + Offset(r * 1.15f, r * 0.5f)); drawCircle(Color(0xFFB9D3F0), r * 0.80f, c + Offset(r * 1.15f, r * 0.5f)); bangle(k, c + Offset(r * 0.1f, -r * 1.7f), r * 0.55f, 6 * k.d) }
            if (phase == Coin.FIT) { if (real == false) coin(k, c, truth, 30.0, hue, false) else { drawCircle(Color.White.copy(alpha = 0.7f), ring, c); drawLine(Hue.ink.copy(alpha = 0.25f), c - Offset(8 * k.d, 0f), c + Offset(8 * k.d, 0f), 2 * k.d); drawLine(Hue.ink.copy(alpha = 0.25f), c - Offset(0f, 8 * k.d), c + Offset(0f, 8 * k.d), 2 * k.d) }
                drawCircle(Color.White, ring + 1.5f * k.d, c, style = k.flat(7f)); drawCircle(Hue.across, ring + 1.5f * k.d, c, style = k.flat(3f)); val g = c + Offset((ring * cos(0.6)).toFloat(), (ring * sin(0.6)).toFloat()); drawCircle(Hue.across, 12 * k.d, g); for (s in listOf(-1, 1)) drawCircle(Color.White, 2.6f * k.d, g + Offset(s * 4.5f * k.d * cos(0.6).toFloat(), s * 4.5f * k.d * sin(0.6).toFloat())) }
            if (phase >= Coin.SAY) { drawLine(Hue.ink, Offset(x, top), Offset(x, top + long), 3 * k.d, StrokeCap.Round); drawLine(Hue.ink, Offset(x - 12 * k.d, top), Offset(x + 4 * k.d, top), 3 * k.d, StrokeCap.Round)
                bet?.let { b -> drawLine(Hue.deep, Offset(x - 22 * k.d, top + b), Offset(x + 6 * k.d, top + b), 4 * k.d, StrokeCap.Round); if (phase != Coin.LAID || lay < 1f) tag(k, "I say", Offset(x + 42 * k.d + if (phase == Coin.ROLL && abs(b - rolled) < ring + 20 * k.d) 2 * ring else 0f, top + b), Hue.deep, 13f) } }
            if (phase == Coin.SAY && real == false) coin(k, Offset(x + ring + 1.5f * k.d, top), ring, 0.0, hue) else if (phase == Coin.SAY) drawCircle(Hue.across, ring, Offset(x + ring + 1.5f * k.d, top + ring * 0f), style = k.dashed)
            if (phase == Coin.ROLL) { if (rolled > 0) drawLine(Hue.rim, Offset(x, top), Offset(x, top + rolled), 5 * k.d, StrokeCap.Round); val at = Offset(x + ring + 1.5f * k.d, top + rolled)
                // Rolling down a line on its left, it turns clockwise.
                if (real == false) coin(k, at, ring, rolled / ring * 180 / PI, hue) else { drawCircle(Hue.across.copy(alpha = 0.6f), ring, at, style = k.dashed); drawLine(Hue.rim, Offset(x - 16 * k.d, top + rolled), Offset(x + 16 * k.d, top + rolled), 4 * k.d, StrokeCap.Round) } }
            if (phase == Coin.LAID) { val r = end!!; val f = r.far.toFloat(); drawLine(Hue.rim, Offset(x, top), Offset(x, top + f), 6 * k.d, StrokeCap.Round); flag(k, Offset(x, top + f), 26 * k.d, Hue.rim); val w = 2 * ring; val n = if (r.half) 1 else 3
                if (r.half) { drawLine(Hue.rim.copy(alpha = 0.45f), Offset(x + 14 * k.d, top + f), Offset(x + 14 * k.d, top), 6 * k.d, StrokeCap.Round) }
                for (i in 0 until n) { val a = ease(part(lay, i * 0.28f, i * 0.28f + 0.28f)); if (a > 0) { val y = top + (i + 0.5f) * w; coin(k, Offset(x + ring + 26 * k.d + (1 - a) * size.width * 0.5f, y), ring, 0.0, hue, false); span(k, Offset(x + 14 * k.d, y - ring), Offset(x + 14 * k.d, y + ring), Hue.across.copy(alpha = a), 2.6f) } }
                if (lay >= 1f) { val a = top + n * w; if (top + f > a) tag(k, if (r.half) "half a turn" else "and a bit", Offset(x + 62 * k.d, top + f + 4 * k.d), Hue.rim, 14f) } } } } }
