package org.navgurukul.geometry.g03

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.roundToInt

// "Your phone is the tool". A phone feels which way is down, so it can say how steep its own edge stands. On a desk that slopes, neither reading is the answer; the gap is.
// Whoever comes back goes the other way: from the corner to the reading, before the phone shows it.

private val LILAC = Brush.verticalGradient(listOf(Color(0xFFF1EAFB), Color(0xFFD5C6EE)))
private val WOOD = Color(0xFF9A6A45); private val COVER = Color(0xFFF2B322); private val COVERDEEP = Color(0xFFB97D00)

/** A straight board from [lo] to [hi] along direction [deg], [tall] thick and [up] above that line, all in units. */
private fun DrawScope.bar(v: View, deg: Double, lo: Double, hi: Double, up: Double, tall: Double, color: Color) = rotate(-deg.toFloat(), v.c) { drawRect(color, v.c + Offset(lo.toFloat(), -(up + tall).toFloat()) * v.u, Size((hi - lo).toFloat() * v.u, tall.toFloat() * v.u)) }
/** The book lies on a desk that slopes by [slope]; its cover is lifted by [lift] more. */
private fun DrawScope.book(v: View, slope: Double, lift: Double) { val u = v.u
    // The desk: a thick board, going on past both sides of the picture.
    bar(v, slope, -260.0, 330.0, -13.0, 13.0, WOOD); drawLine(Color(0x55FFFFFF), v.at(slope + 180, 260.0), v.at(slope, 330.0), 1.6f * u)
    // Pages lie below the cover's hinge, sunk into the desk line, so that the corner itself is exactly the lift.
    bar(v, slope, 2.0, 196.0, 0.0, 5.0, COVERDEEP); bar(v, slope, 5.0, 188.0, 5.0, 9.0, Color(0xFFFDF8EA)); for (k in 1..2) bar(v, slope, 8.0, 187.0, 4.6 + 3 * k, 0.8, Color(0x33000000))
    bar(v, slope + lift, 0.0, 196.0, 0.0, 6.0, COVER); drawCircle(COVERDEEP, 6 * u, v.c) }
/** A phone standing on its long edge, from the side of the desk, with its reading. */
private fun DrawScope.phone(v: View, pen: Pen, foot: Offset, deg: Double, text: String, live: Boolean) { val u = v.u; val half = 44 * u; val tall = 40 * u; val m = 3 * u
    rotate(-deg.toFloat(), foot) { drawRoundRect(Hue.ink, foot - Offset(half + m, tall + m), Size(2 * (half + m), tall + 2 * m), CornerRadius(m)); drawRect(if (live) Color(0xFFDDF6F0) else Color(0xFF39496B), foot - Offset(half - m, tall - m), Size(2 * (half - m), tall - 2 * m)) }
    write(pen, text, foot + ray(deg + 90) * (tall / 2.0), 20 * u, if (live) Hue.ink else Hue.chalk, -deg.toFloat()) }

@Composable
internal fun LeanWay(stage: Stage) { val rng = stage.rng; val slope = remember { rng.nextInt(11, 20) }; val lift = remember { listOf(26, 28, 32, 34, 37, 38, 41, 43).random(rng) }; val deep = stage.depth >= 3; var at by remember { mutableIntStateOf(if (deep) -1 else 0) }; val tilt = rememberTilt(); val feels by remember { derivedStateOf { tilt.value != null } }; val canFeel = remember { feels && !stage.moving }
    var said by remember { mutableIntStateOf(0) }; var own by remember { mutableStateOf<String?>(null) }; val check = remember { Make.gap(rng, fives = false, parts = 1) }
    key(at) { when (at) { -1 -> Foretell(stage, slope, lift) { at = 2 }; 0 -> LeanGuess(stage, slope, lift) { said = it; at = 1 }; 1 -> TwoReads(stage, slope, lift, said) { at = 2 }; 2 -> TipDesk(stage, slope, lift, canFeel, if (deep) slope + 14 else null, { at = 3 }) { at = 4 }
        3 -> OwnPhone({ tilt.value?.turn }) { own = it; at = 4 }
        else -> AskOne(stage, check, "Keep this", ground = LILAC) { stage.done(Keepsake("One reading says how one edge lies. The corner between two edges is the 'gap' between two readings.", takeAway(slope, slope + lift), own ?: "On a sloping desk the phone read $slope° and ${slope + lift}°.")) } } } }

@Composable
private fun LeanGuess(stage: Stage, slope: Int, lift: Int, onSaid: (Int) -> Unit) { var n by remember { mutableStateOf<Int?>(null) }; LaunchedEffect(Unit) { stage.asked() }; val c = remember { Corner(lift, slope.toDouble(), 196, 196) }
    Page("How far is the cover lifted from the book? Slide along the strip.", LILAC, line = "", top = { Strip(n) { n = it } }, pad = { Keys { Go("This far", (n ?: 0) > 0) { val s = n!!; val p = SayIt(c); stage.answered(p, "$s", stage.estimated(Sense.ANGLE, s.toDouble(), lift.toDouble()), look = c.look(), stage = 1, turned = p.turned); onSaid(s) } } }) {
        Scene("A book on a sloping desk. Its cover is lifted.", cx = 0.2f, cy = 0.78f, span = 356f, tall = 280f) { v, _ -> book(v, slope.toDouble(), lift.toDouble()); bow(v, slope + 0.0, lift.toDouble(), 74.0, Hue.you, 3f) } } }

/** The desk has been read and the lift is known. What will the phone read on the cover? Then it slides up there and says so itself. */
@Composable
private fun Foretell(stage: Stage, slope: Int, lift: Int, onNext: () -> Unit) { val sum = slope + lift; val q = remember { ShareCorner(listOf(slope, lift), drawn = false) }; val c = remember { Corner(lift, slope.toDouble(), 196, 196) }; var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf<Int?>(null) }; val go = rememberGlide(0.0); val s = LocalSounds.current; val n = told; LaunchedEffect(Unit) { stage.asked() }
    val say = when { n == null -> "On the desk the phone reads '$slope°'. What will it read on the 'cover'?"; go.busy -> "You said $n°. Watch."; n == sum -> "Yes, $sum°: the desk's $slope°, and the cover's $lift° on top."; n == lift -> "$lift° is from the book up. The phone counts from 'level', so it reads $sum°."; else -> "It reads $sum°. That is $slope° for the desk, and $lift° more." }
    Page(say, LILAC, line = if (n == null) null else if (go.busy) "" else "$slope° + $lift° = $sum°", pad = { if (n == null) NumberPad(typed, { typed = it }, go = "It will read") { a -> told = a; stage.answered(q, q.told(a), a == sum, look = c.look(), stage = 3, turned = offLevel(slope.toDouble())); go.to(1.0, 1200) { s.note(700.0, 140, 0.2f) } } else Keys { Go("Now tip the desk", !go.busy, onClick = onNext) } }) {
        Scene("A book on a desk that slopes $slope degrees. Its cover is lifted $lift degrees from the book. " + if (n == null || go.busy) "The phone stands on the desk." else "The phone stands on the cover and reads $sum degrees.", cx = 0.16f, cy = 0.8f, span = 356f, tall = 280f) { v, pen -> val k = go.v; book(v, slope.toDouble(), lift.toDouble()); arm(v, 0.0, 300.0, Hue.soft.copy(alpha = 0.6f), 1.4f, dash = true)
            slice(v, slope.toDouble(), lift.toDouble(), 90.0, Hue.slat.copy(alpha = 0.8f)); label(pen, "$lift°", v.at(slope + lift / 2.0, 66.0), 16 * v.u, Hue.ink)
            val a = v.at(slope.toDouble(), 246.0) + ray(slope + 90.0) * v.u.toDouble(); val b = v.at(sum.toDouble(), 136.0) + ray(sum + 90.0) * (7.0 * v.u); val lead = if (go.busy) a + (b - a) * k.toFloat() + Offset(0f, -46f * v.u * (4 * k * (1 - k)).toFloat()) else if (n == null) a else b
            if (n != null) label(pen, "$slope°", a + ray(slope + 90.0) * (22.0 * v.u), 16 * v.u, Hue.first)
            phone(v, pen, lead, slope + lift * k, if (n == null) "$slope°" else if (go.busy) "?" else "$sum°", n == null || !go.busy) } } }

/** Slide the phone onto the desk, then onto the cover. Each time it reads its own steepness; the learner says what that makes the corner. */
@Composable
private fun TwoReads(stage: Stage, slope: Int, lift: Int, said: Int, onNext: () -> Unit) { val q = remember { GapRead(Corner(lift, slope.toDouble(), 196, 196), Span3(slope, slope + lift), written = true) }; val read = remember { mutableStateListOf<Int?>(null, null) }; var on by remember { mutableIntStateOf(-1) }; var drag by remember { mutableStateOf<Offset?>(null) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<Int?>(null) }; val buzz = rememberBuzz(); val s = LocalSounds.current
    LaunchedEffect(Unit) { stage.asked() }
    fun View.home() = Offset(w * 0.24f, h * 0.17f)
    fun View.seat(i: Int) = at(if (i == 0) slope.toDouble() else (slope + lift).toDouble(), if (i == 0) 246.0 else 136.0) + ray((if (i == 0) slope else slope + lift) + 90.0) * ((if (i == 0) 1.0 else 7.0) * u)
    fun sit(i: Int) { on = i; if (read[i] == null) { read[i] = if (i == 0) slope else slope + lift; buzz(); s.note(520.0 + 180 * i, 140, 0.2f) } }
    val both = read.all { it != null }; val n = given; val ok = n == lift
    val say = when { n != null -> if (ok) "Yes: the cover is $lift° away from the desk." else after(q, n, false); both -> "Two readings. So how far is the cover lifted from the book?"; read[0] != null -> "The desk itself slopes $slope°! Now stand it on the 'cover'."; read[1] != null -> "The cover reads ${slope + lift}°. Now stand it on the 'desk'."; else -> "A phone feels how steep it stands. Slide it onto the desk, then onto the cover." }
    Page(say, LILAC, line = if (n != null) takeAway(slope, slope + lift) else null, pad = { if (n != null) Keys { Go("Now tip the desk", onClick = onNext) } else if (both) NumberPad(typed, { typed = it }) { given = it; stage.answered(q, q.told(it), it == lift, look = q.c.look(), stage = 3, turned = q.turned) }
        else Keys { Slip("On the desk", on = read[0] == null) { sit(0) }; Slip("On the cover", on = read[1] == null) { sit(1) } } }) {
        Scene("A book with a lifted cover, and a phone", tag = "phone", cx = 0.2f, cy = 0.8f, span = 356f, tall = 280f, onDown = { v, at -> val o = drag ?: if (on < 0) v.home() else v.seat(on); if (n == null && (at - o - ray(90.0) * (20.0 * v.u)).getDistance() < 60 * v.u) { drag = o; true } else false }, onMove = { _, _, by -> drag = drag?.plus(by) },
            onUp = { v, _, _ -> drag?.let { d -> val i = (0..1).minBy { (d - v.seat(it)).getDistance() }; if ((d - v.seat(i)).getDistance() < 70 * v.u) sit(i); drag = null } }, over = { v -> if (n == null) QuietSpot("The phone", (drag ?: if (on < 0) v.home() else v.seat(on)) + ray(90.0) * (20.0 * v.u)) { val i = read.indexOfFirst { it == null }; if (i >= 0) sit(i) } }) { v, pen -> book(v, slope.toDouble(), lift.toDouble()); val d = drag
            if (n != null) { slice(v, slope.toDouble(), lift.toDouble(), 90.0, Hue.slat.copy(alpha = 0.8f)); label(pen, "$lift°", v.at(slope + lift / 2.0, 66.0), 16 * v.u, Hue.ink) } else if (!both) bow(v, slope.toDouble(), lift.toDouble(), 74.0, Hue.you, 3f)
            // Level is what the phone compares with.
            arm(v, 0.0, 300.0, Hue.soft.copy(alpha = 0.6f), 1.4f, dash = true)
            for (i in 0..1) if (read[i] != null && (on != i || d != null)) label(pen, "${read[i]}°", v.seat(i) + ray((if (i == 0) slope else slope + lift) + 90.0) * (22.0 * v.u), 16 * v.u, Hue.first)
            if (d != null) phone(v, pen, d, 0.0, "?", false) else if (on < 0) phone(v, pen, v.home(), 0.0, "0°", false) else phone(v, pen, v.seat(on), (if (on == 0) slope else slope + lift).toDouble(), "${read[on]}°", true) } } }

/** Tip the whole desk: both readings change, and the gap between them stays. At depth 3 the learner first works out how the desk must stand, [ask], for the cover to read a given number. */
@Composable
private fun TipDesk(stage: Stage, slope: Int, lift: Int, feels: Boolean, ask: Int?, onOwn: () -> Unit, onNext: () -> Unit) { val tip = rememberGlide(slope.toDouble()); var raw by remember { mutableDoubleStateOf(slope.toDouble()) }; val rests = remember { mutableStateListOf(slope) }; val now = tip.v.roundToInt(); val done = rests.size >= 3; val buzz = rememberBuzz(); val top = 40.0; val (pulse, rest) = rememberPulse(!done)
    fun stop(x: Int) = tip.to(x.toDouble(), 160) { if (rests.size < 3 && rests.all { abs(it - x) >= 6 }) { rests += x; buzz() } }
    var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf<Int?>(null) }; val waits = ask != null && told == null; LaunchedEffect(Unit) { if (waits) stage.asked() }
    val say = if (waits) "Now the cover has to read '${ask!! + lift}°'. What must the 'desk' read?" else if (ask != null && tip.busy && rests.size == 1) "You said ${told}°. Watch." else if (ask != null && rests.size == 2 && now == ask) (if (told == ask) "$ask°, as you said. Tip it once more, anywhere." else "It took $ask°, still $lift° less than the cover. Tip it once more.") else if (done) "Both readings changed. The cover is still $lift° from the desk." else if (rests.size == 1) "Tip the desk by its end. Watch the 'two' readings." else "Again: tip it somewhere new."
    Page(say, LILAC, line = if (waits) null else takeAway(now, now + lift), pad = { if (waits) NumberPad(typed, { typed = it }, go = "The desk") { n -> told = n; val q = ShareCorner(listOf(ask!!, lift), missing = 0, drawn = false); stage.answered(q, q.told(n), n == q.truth, stage = 3, turned = 0.0); tip.to(ask.toDouble(), 1100) { rests += ask; buzz() } } else {
        Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), Arrangement.spacedBy(6.dp)) { for (i in 0..2) { val x = rests.getOrNull(i); Box(Modifier.weight(1f).heightIn(min = 30.dp).background(if (x == null) Color(0x12000000) else Color.White, RoundedCornerShape(9.dp)), Alignment.Center) { T(if (x == null) "" else "${x + lift} − $x = $lift", sans(13.sp, Hue.ink, FontWeight.Bold, TextAlign.Center), Modifier.padding(vertical = 5.dp)) } } }
        Keys { if (done && feels) Slip("Try it with this phone", Modifier.weight(1f, false)) { onOwn() } else { TurnKey(1, "Tip the desk up", now < top) { stop((now + 6).coerceAtMost(40)) }; TurnKey(-1, "Tip the desk down", now > 0) { stop((now - 6).coerceAtLeast(0)) } }; Go("Next", done, onClick = onNext) } } }) {
        Scene("A sloping desk with a book. The desk reads $now degrees, the cover ${now + lift} degrees.", rest, cx = 0.2f, cy = 0.82f, span = 356f, tall = 300f, onDown = { v, at -> if (waits || tip.busy && rests.size == 1 || v.far(at) < 50) false else { tip.hold(); raw = tip.v; true } }, onMove = { v, at, by -> raw = (raw + stepFrom(v.deg(at - by), v.deg(at))).coerceIn(0.0, top); tip.set(raw) }, onUp = { _, _, tap -> if (!tap) stop(tip.v.roundToInt()) }) { v, pen -> val t = tip.v
            book(v, t, lift.toDouble()); arm(v, 0.0, 300.0, Hue.soft.copy(alpha = 0.6f), 1.4f, dash = true); slice(v, t, lift.toDouble(), 84.0, Hue.slat.copy(alpha = 0.85f)); write(pen, "$lift°", v.at(t + lift / 2.0, 62.0), 16 * v.u, Hue.ink)
            label(pen, "$now°", v.keep(v.at(t, 226.0) + ray(t + 90) * (17.0 * v.u)), 16 * v.u, Hue.first); label(pen, "${now + lift}°", v.keep(v.at(t + lift, 214.0)), 16 * v.u, Hue.first); grip(v, t, 262.0, Hue.ink, pulse()) } } }

/** With the phone in the hand: stand the same edge on two real things, and take the readings away from each other. */
@Composable
private fun OwnPhone(turn: () -> Double?, onNext: (String?) -> Unit) { val got = remember { mutableStateListOf<Double>() }; val live by remember { derivedStateOf { turn()?.let { it.roundToInt() } } }; val buzz = rememberBuzz(); val s = LocalSounds.current
    val gap = if (got.size == 2) apart(got[0], got[1]).roundToInt() else null
    val say = when { gap != null -> "Your two edges are about $gap° apart. A phone can be off by about 3°."; got.size == 1 -> "Stand the 'same' edge on something that leans, like a book's cover. Press again."; else -> "Stand this phone on its long edge on a table. Hold it still and press the button." }
    Page(say, LILAC, line = if (gap != null) "about $gap°" else "", pad = { Keys { if (gap == null) { Slip("Skip this", Modifier.weight(1f, false)) { onNext(null) }; Go("Read it now", live != null) { turn()?.let { got += it; buzz(); s.note(600.0, 160, 0.2f) } } } else { Slip("Measure again", Modifier.weight(1f, false)) { got.clear() }; Go("Next") { onNext("With my phone I measured about $gap°.") } } } }) {
        Scene("Your phone's own long edge" + (live?.takeIf { gap == null }?.let { ". It stands ${abs(steep(it.toDouble())).roundToInt()} degrees steep" } ?: ""), cx = 0.5f, cy = 0.55f) { v, pen -> val l = live
            fun both(deg: Double, color: Color, w: Float, dash: Boolean = false) { arm(v, deg, 145.0, color, w, dash); arm(v, deg + 180, 145.0, color, w, dash) }
            if (gap != null) { val a = 90 - got[0]; val b = 90 - got[1]; both(a, Hue.first, 3.4f); both(b, Hue.second, 3.4f); slice(v, a, stepFrom(a, b), 80.0, Hue.slat); label(pen, "$gap°", v.at(a + stepFrom(a, b) / 2, 100.0), 18 * v.u, Hue.ink) }
            else if (l == null) write(pen, "Stand it up", v.c, 20 * v.u, Hue.soft)
            // The dashed line stays level while the phone turns, and the number stays the right way up. The phone's long edge runs straight up the screen.
            else { val s1 = steep(l.toDouble()); got.firstOrNull()?.let { both(90 - it + l, Hue.first.copy(alpha = 0.5f), 3.4f) }; slice(v, 90 - s1, s1, 84.0, Hue.slat.copy(alpha = 0.8f)); both(90 - s1, Hue.soft, 2.4f, true); both(90.0, Hue.you, 6f); val o = v.at(90 - s1 / 2, 112.0); rotate(-l.toFloat(), o) { label(pen, "${abs(s1).roundToInt()}°", o, 26 * v.u, Hue.you) } } } } }
/** How steep the phone's long edge stands when the phone is turned by [turn] in its own plane: 0 when that edge lies level, below 0 when it falls the other way. */
internal fun steep(turn: Double) = Math.floorMod(((180 - turn) * 1000).toLong(), 180_000L) / 1000.0 - 90
