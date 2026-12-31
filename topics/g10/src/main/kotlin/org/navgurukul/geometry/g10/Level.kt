package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Is this ground level? An old farmer's tool: two legs, a cross-bar and a weighted string. This one is badly made, so the string lies. Turn it round and it lies the other way: the truth is half way.

/**
 * A levelling frame seen from the front, in steps of 1 cm: feet 200 apart, the top 232 above them, a cross-bar 172 below the top. One leg is longer, so the top stands [fault] to one side of the middle.
 * On ground that leans, the string crosses the bar about 3 further along for every degree.
 */
internal class Frame(val fault: Double) { val foot = 100.0; val top = 232.0; val barAt = 60.0
    /** Where the string crosses the cross-bar, from its middle, on ground that falls [slope] degrees to the frame's own right. */
    fun crosses(slope: Double) = fault + (top - barAt) * tanOf(slope)
    /** The slope that brings the string to [mark]. */
    fun slopeFor(mark: Double) = Math.toDegrees(kotlin.math.atan((mark - fault) / (top - barAt)))
    val legs get() = kotlin.math.hypot(foot + fault, top) to kotlin.math.hypot(foot - fault, top) }

/** The number painted on the bar at [x] from its middle: 50 is the middle, so no place is below nought. */
internal fun onBar(x: Double) = 50 + x.roundToInt()
internal fun onBar(x: Int) = 50 + x
/** [KNOWN] and [SEEN] open it for whoever comes back: true level is told, and the question runs the other way. */
private enum class Farm { KNOWN, SEEN, STAND, GUESS, SECOND, HALF, LEVEL, PROVE, EQUAL, REAL, ASK }
/** Ground slopes and faults that put the two marks on whole numbers. */
internal val FIELDS = listOf(12 to 10, 11 to 7, 10 to 8, -12 to 10, -11 to 9, 13 to 9)
/** The peg goes no further than [REACH] from the middle, and the ground leans up to [STEEP]: so the string can always be brought to the peg. */
internal const val REACH = 28
internal const val STEEP = 13.5
private fun leaning(t: Int) = Math.toDegrees(kotlin.math.atan(t / 172.0))

@Composable
internal fun LevelWay(stage: Stage) { val (f, t) = remember { FIELDS.random(stage.rng) }; val frame = remember { Frame(f.toDouble()) }; val fair = remember { Frame(0.0) }; val lean = remember { leaning(t) }; val deep = stage.depth >= 3; val (f0, t0) = remember { (FIELDS - (f to t)).random(stage.rng) }; val known = remember { Frame(f0.toDouble()) }
    var step by remember { mutableStateOf(if (deep) Farm.KNOWN else Farm.STAND) }; var slope by remember { mutableDoubleStateOf(if (deep) leaning(t0) else lean) }; var turned by remember { mutableStateOf(false) }; var flip by remember { mutableFloatStateOf(0f) }; var one by remember { mutableStateOf(if (deep) f0 + t0 else null) }; var two by remember { mutableStateOf<Int?>(null) }; var guess by remember { mutableStateOf<Int?>(null) }; var peg by remember { mutableStateOf(if (deep) f0 else null) }; var misses by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; var moved by remember { mutableStateOf(false) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val sensor = rememberTilt(); val equal = step == Farm.EQUAL || step == Farm.REAL; val told = step == Farm.KNOWN || step == Farm.SEEN; val it0 = if (equal) fair else if (told) known else frame; val real = step == Farm.REAL
    if (step == Farm.ASK) { val q = remember { Make.farm(stage.rng) }; AskView(stage, q, sat = true) { stage.done(Keep.farm(onBar(f + t), onBar(f - t))) }; return }
    fun swap() { turned = !turned; if (stage.still) flip = if (turned) 1f else 0f; awake.stir(); sounds.pop() }
    val swinging by remember { derivedStateOf { flip != (if (turned) 1f else 0f) } }; rememberFrames(true, awake) { dt -> val to = if (turned) 1f else 0f; if (flip != to) { flip = if (to > flip) min(1f, flip + dt * 1.5f) else maxOf(0f, flip - dt * 1.5f); if (flip == to) sounds.thud() } }
    /** Along the bar, as painted on the frame itself: turning the frame round turns the ground's slope over for it. */
    fun table() = sensor.value?.turn?.takeIf { abs(it) < 14 }
    // The sensor speaks many times a second: only whether the phone stands is heard here, the lean itself while drawing.
    val stands by remember { derivedStateOf { table() != null } }; fun now() = it0.crosses((if (real) table() ?: 0.0 else slope) * if (turned) -1 else 1)
    fun marked(): Boolean { if (swinging) return false; if (one == null) { one = now().roundToInt(); sounds.note(500.0, 90, 0.2f); if (step == Farm.STAND) step = if (deep) Farm.SECOND else Farm.GUESS; return true }; if (two == null && turned && (step == Farm.SECOND || equal)) { two = now().roundToInt(); sounds.note(600.0, 90, 0.2f); if (step == Farm.SECOND) { step = Farm.HALF; peg = if (f > 0) -REACH else REACH }; return true }; return false }
    val m1 = one; val m2 = if (step == Farm.SEEN && !swinging) f0 - t0 else two; val at = peg?.toDouble()
    val say = note.ifEmpty { when (step) { Farm.KNOWN -> "Here the string crosses at '${onBar(f0 + t0)}'. Swap the feet: where will it cross?"
        Farm.SEEN -> if (swinging) "Round it goes…" else { val off = abs(guess!! - (f0 - t0)); "At '${onBar(f0 - t0)}', ${if (off == 0) "as you said" else if (off <= 2) "very near your ring" else "not at your ring"}. Level is 'half way' between the marks." }
        Farm.STAND -> "Tap where the string 'crosses' the bar."; Farm.GUESS -> "The feet change places next. Where will the string 'cross' then?"; Farm.SECOND -> if (!turned) "Swap the feet and see." else if (swinging) "Round it goes…" else "It moved from ${onBar(m1!!)} to ${onBar(now())}. Mark it too."
        Farm.HALF -> "Slide the peg to where the string would hang on 'level' ground."; Farm.LEVEL -> "Lift one end of the ground until the string hangs at your peg."; Farm.PROVE -> "The test: swap the feet. On level ground the string must 'stay'."
        Farm.EQUAL -> if (m2 == null) "A new frame with two 'equal' legs. Mark, swap the feet, mark again." else "Half way between ${onBar(m1!!)} and ${onBar(m2)} is 50, the 'middle' of the bar."
        else -> if (!stands) "Stand your phone's bottom edge on a table, screen towards you." else if (m2 == null) "The string obeys your table now. Mark, swap the feet, mark." else if (abs(m1!! - m2) <= 2) "The string hardly moved: your table is 'level'." else "Half way is level, so your table leans by about ${(abs(m1 - m2) / 6.0).roundToInt().coerceAtLeast(1)}°." } }
    val sub = when { step == Farm.HALF && peg != null -> "Your peg is at ${onBar(peg!!)}."; step == Farm.KNOWN -> "On level ground it hangs at ${onBar(f0)}."; step == Farm.STAND -> if (deep) "Another bad frame. Where is its level?" else "A tool to find level ground, badly made."; step == Farm.EQUAL && m2 != null -> "The middle line is 'square-on' to the feet."; else -> "" }
    Fair(say, sub, room = true, ground = { Fields() }, pad = { when (step) {
        Farm.KNOWN -> Tickets { Ticket("◀", says = "Ring two to the left") { guess = ((guess ?: 0) - 2).coerceIn(-40, 40) }; Ticket("▶", says = "Ring two to the right") { guess = ((guess ?: 0) + 2).coerceIn(-40, 40) }; Go("Swap the feet", guess != null) { step = Farm.SEEN; swap() } }
        Farm.SEEN -> Go("Another frame", !swinging) { step = Farm.STAND; slope = lean; turned = false; flip = 0f; one = null; peg = null; guess = null }
        Farm.STAND -> Tickets { Ticket("Mark it") { marked() } }; Farm.GUESS -> Tickets { for ((n, g) in listOf("Same place" to m1!!, "At the middle" to 0, "Other side" to -m1)) Ticket(n, on = guess == g) { guess = g }; Go("Swap the feet", guess != null) { step = Farm.SECOND; swap() } }
        Farm.SECOND -> if (!turned) Go("Swap the feet") { swap() } else Tickets { Ticket("Mark it", enabled = !swinging) { marked() } }
        Farm.HALF -> Tickets { Ticket("◀", says = "Peg one to the left") { peg = ((peg ?: 0) + if (turned) 1 else -1).coerceIn(-REACH, REACH); note = ""; moved = true }; Ticket("▶", says = "Peg one to the right") { peg = ((peg ?: 0) + if (turned) -1 else 1).coerceIn(-REACH, REACH); note = ""; moved = true }; Go("Try this peg", moved) { note = ""; step = Farm.LEVEL } }
        Farm.LEVEL -> Tickets { Ticket("◀ up", says = "Left end up") { slope = nearPeg((slope + 0.5).coerceAtMost(STEEP), frame, turned, at!!); if (abs(now() - at) < 0.02) buzz() }; Ticket("up ▶", says = "Right end up") { slope = nearPeg((slope - 0.5).coerceAtLeast(-STEEP), frame, turned, at!!); if (abs(now() - at) < 0.02) buzz() }; Go("At the peg", abs(now() - at!!) < 0.6) { step = Farm.PROVE } }
        Farm.PROVE -> Tickets { val tried = !turned; if (!tried) Go("Swap the feet") { swap() } else if (swinging) Ticket("…", enabled = false) {} else if (abs(now() - at!!) < 1.2) Go("It stays!") { step = Farm.EQUAL; slope = lean; turned = false; flip = 0f; one = null; two = null; peg = null; sounds.good() } else Go("It moved to ${onBar(now())}") { misses++; note = if (misses < 2) "That was not level. Level is as far from '${onBar(m1!!)}' as from '${onBar(m2!!)}'." else "From '${onBar(m1!!)}' to '${onBar(m2!!)}' is ${abs(m1 - m2)} steps. Go 'half' of them from either mark."; slope = lean; turned = true; flip = 1f; step = Farm.HALF } }
        Farm.EQUAL -> Tickets { if (m2 == null) { Ticket("Swap the feet", enabled = m1 != null && !turned) { swap() }; Ticket("Mark it", enabled = !swinging && (m1 == null || turned)) { marked() } } else { if (stands && !stage.moving) Ticket("Use a real table") { step = Farm.REAL; one = null; two = null; turned = false; flip = 0f }; Go("Go on") { step = Farm.ASK } } }
        else -> Tickets { if (m2 == null) { Ticket("Swap the feet", enabled = m1 != null && !turned && stands) { swap() }; Ticket("Mark it", enabled = !swinging && stands && (m1 == null || turned)) { if (m1 == null) one = now().roundToInt() else marked() }; Ticket("Leave it") { step = Farm.ASK } } else Go("Go on") { step = Farm.ASK } } } }) {
        val set = rememberGeo(); val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val k = min((w - 56 * d) / 214, (h - 60 * d) / 262); val c = Offset(w / 2, h - 34 * d); val held = remember { intArrayOf(0) }; val raw = remember { doubleArrayOf(0.0) }; val lay = latest { p: Offset, tap: Boolean ->
            val q = spin(P((p.x - c.x) / k.toDouble(), (c.y - p.y) / k.toDouble()), P.O, slope); val x = (if (turned) -q.x else q.x).roundToInt().coerceIn(-40, 40); if (step == Farm.HALF) { peg = x.coerceIn(-REACH, REACH); note = ""; moved = true } else if (step == Farm.KNOWN || step == Farm.GUESS && tap) guess = x else if (tap && (step == Farm.STAND || step == Farm.SECOND || step == Farm.EQUAL)) marked() }
        Canvas(Modifier.fillMaxSize().testTag("farm").wakes(awake).semantics { contentDescription = "A frame of two legs and a cross-bar with numbers on it. Its string crosses the bar at ${onBar(now())}. The middle is 50." + (m1?.let { " One mark is at ${onBar(it)}." } ?: "") + (m2?.let { " The other is at ${onBar(it)}." } ?: "") + if (told) " On level ground the string hangs at ${onBar(f0)}." else "" }.fingerFor(step, onDown = { p -> held[0] = if (p.y > c.y - 34 * d || step == Farm.LEVEL) 1 else 0; raw[0] = slope; if (held[0] == 0 && (step == Farm.HALF || step == Farm.KNOWN)) lay.f(p, false); true },
            onMove = { p, by -> if ((step == Farm.HALF || step == Farm.KNOWN) && held[0] == 0) lay.f(p, false) else if (step == Farm.LEVEL) { raw[0] = (raw[0] + by.y / d * 0.09 * if (p.x < c.x) -1 else 1).coerceIn(-STEEP, STEEP); val was = slope; slope = nearPeg(raw[0], frame, turned, at!!); if (slope != was && abs(now() - at) < 0.02) buzz() } }, onUp = { p, tapped -> if (tapped) lay.f(p, true) })) { val u = density; val s = if (real) 0.0 else slope; ground(c, s, u)
            // On a real table the frame stands with the phone, and the string alone obeys the room.
            val fx = cos(flip * PI); fun at(x: Double, y: Double): Offset { val q = spin(P(x * (if (abs(fx) < 0.05) 0.05 else fx), y), P.O, -s); return c + Offset((q.x * k).toFloat(), (-q.y * k).toFloat()) }
            val top = at(it0.fault, it0.top); val l = at(-it0.foot, 0.0); val r = at(it0.foot, 0.0); val part = it0.barAt / it0.top; val bl = mix(l, top, part.toFloat()); val br = mix(r, top, part.toFloat())
            timber(bl, br, 13 * u, Color(0xFFC99A5B), u); timber(l, top, 11 * u, Color(0xFFA8743C), u); timber(r, top, 11 * u, Color(0xFFA8743C), u); for (i in -4..4) { val p = at(i * 10.0, it0.barAt); drawLine(Hue.ink.copy(alpha = if (i == 0) 0.9f else 0.45f), p - Offset(0f, (if (i == 0) 7 else 4) * u), p + Offset(0f, (if (i == 0) 7 else 4) * u), 1.6f * u) }
            for ((i, m) in listOf(m1, m2).withIndex()) if (m != null) { val p = at(m.toDouble(), it0.barAt); drawLine(Color.White, p - Offset(0f, 11 * u), p + Offset(0f, 11 * u), 6 * u, StrokeCap.Round); drawLine(Hue.mark, p - Offset(0f, 11 * u), p + Offset(0f, 11 * u), 3 * u, StrokeCap.Round) }
            if (step == Farm.GUESS || step == Farm.SECOND || told) guess?.let { g -> val p = at(g.toDouble(), it0.barAt); drawCircle(Color.White, 9 * u, p); drawCircle(Hue.left, 6 * u, p, style = Stroke(2.6f * u)) }
            if (m2 != null && equal) { val p = at(0.0, it0.barAt); drawLine(Hue.same, top, at(0.0, 0.0), 2 * u, pathEffect = dash(6 * u, 5 * u)); drawCircle(Hue.same, 5 * u, p); val pg = page(); marks(pg, l.page(), top.page()); marks(pg, r.page(), top.page()) }
            val str = 1.24f * (it0.top - it0.barAt).toFloat() * k; val dir = ray(-90.0 + (if (real) table() ?: 0.0 else 0.0)); plumb(top, top + dir * str, u); clip(top, u)
            // Words and the peg lie over the string, so they can always be read. The numbers on the bar go round with the frame. They stand below it, out of the way of the marks.
            if (abs(fx) > 0.5) for (i in listOf(-4, 0, 4)) tag(set, "${50 + 10 * i}", at(i * 10.0, it0.barAt) + Offset(0f, 35 * u), u, ground = Color(0xE6FFFDF6), size = 13f)
            if (abs(fx) > 0.5) for ((i, m) in listOf(m1, m2).withIndex()) if (m != null) tag(set, "${onBar(m)}", at(m.toDouble(), it0.barAt) - Offset(0f, (if (i == 0) 27 else 51) * u), u, Hue.mark, size = 16f)
            peg?.let { val p = at(it.toDouble(), it0.barAt); drawPath(pathOf(listOf(p + Offset(0f, 9 * u), p + Offset(-9 * u, 26 * u), p + Offset(9 * u, 26 * u))), Hue.same); drawPath(pathOf(listOf(p + Offset(0f, 9 * u), p + Offset(-9 * u, 26 * u), p + Offset(9 * u, 26 * u))), Color.White, style = Stroke(1.6f * u)); if (told && abs(fx) > 0.5) tag(set, "level", p + Offset(0f, 60 * u), u, Hue.same, size = 16f) } }
        QuietSpot("The place where the string crosses", Offset(w / 2, c.y - (it0.barAt * k).toFloat()), 52.dp, enabled = step == Farm.STAND) { marked() } } }
/** The ground catches where the string hangs exactly at the peg. */
private fun nearPeg(s: Double, f: Frame, turned: Boolean, mark: Double): Double { val to = f.slopeFor(mark).let { if (turned) -it else it }; return if (abs(s - to) < 0.26) to else s }

internal fun DrawScope.timber(a: Offset, b: Offset, w: Float, c: Color, u: Float) { drawLine(Color.Black.copy(alpha = 0.13f), a + Offset(2 * u, 3 * u), b + Offset(2 * u, 3 * u), w, StrokeCap.Round); drawLine(lerp(c, Color.Black, 0.35f), a, b, w, StrokeCap.Round); drawLine(c, a, b, w - 2.6f * u, StrokeCap.Round); val n = (b - a).unit().let { Offset(it.y, -it.x) } * (w * 0.2f); drawLine(lerp(c, Color.White, 0.35f), a + n, b + n, 1.4f * u, StrokeCap.Round) }
/** The strip of ground the frame stands on. It turns about the middle between the feet. */
private fun DrawScope.ground(c: Offset, slope: Double, u: Float) { val d = ray(-slope) * (size.width * 0.75f); val a = c - d; val b = c + d; drawPath(pathOf(listOf(a, b, b + Offset(0f, 300 * u), a + Offset(0f, 300 * u))), Color(0xFF9C7347)); drawLine(Color(0xFF5E9B3A), a, b, 10 * u); drawLine(Color(0xFF8CC657), a - Offset(0f, 3 * u), b - Offset(0f, 3 * u), 3 * u)
    for (i in 0..16) { val p = mix(a, b, i / 16f); drawLine(Color(0xFF5E9B3A), p, p + Offset((i % 3 - 1) * 3 * u, -9 * u), 2 * u, StrokeCap.Round) } }

/** Rice terraces behind the frame, drawn once. */
@Composable private fun Fields() = Canvas(Modifier.fillMaxSize()) { val u = density; val w = size.width; val h = size.height; drawRect(Hue.FIELD); drawCircle(Color(0xFFFFF3C4), 26 * u, Offset(w * 0.82f, h * 0.24f)); val cs = listOf(Color(0xFFB9D7C6), Color(0xFFA5CDA0), Color(0xFFB7D88A), Color(0xFF9CC873))
    for ((i, c) in cs.withIndex()) { val y = h * (0.44f + 0.09f * i); drawPath(Path().apply { moveTo(0f, y + 20 * u * (i % 2)); cubicTo(w * 0.3f, y - 34 * u, w * 0.6f, y + 36 * u, w, y - 12 * u * ((i + 1) % 2)); lineTo(w, h); lineTo(0f, h); close() }, Brush.verticalGradient(listOf(c, lerp(c, Color(0xFF6FA25A), 0.35f)), y - 30 * u, y + 120 * u)); drawPath(Path().apply { moveTo(0f, y + 20 * u * (i % 2)); cubicTo(w * 0.3f, y - 34 * u, w * 0.6f, y + 36 * u, w, y - 12 * u * ((i + 1) % 2)) }, Color.White.copy(alpha = 0.55f), style = Stroke(2 * u)) } }
