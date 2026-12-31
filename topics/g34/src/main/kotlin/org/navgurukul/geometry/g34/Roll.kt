package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal val TIN = Color(0xFFC9D3DC); internal val RICE = Color(0xFFFFFBEE)
/** 1432.4 as "1,432 ml". */
internal fun ml(v: Double): String { val n = v.roundToInt().toString(); return (if (n.length > 3) n.dropLast(3) + "," + n.takeLast(3) else n) + " ml" }
private val WALL = Color(0x1F2A0504)
internal fun DrawScope.bricks(top: Float, u: Float) { var y = 0f; var k = 0; while (y < top) { drawLine(WALL, Offset(0f, y), Offset(size.width, y), 2 * u); var x = if (k % 2 == 0) 0f else 32 * u; while (x < size.width) { drawLine(WALL, Offset(x, y), Offset(x, min(top, y + 26 * u)), 2 * u); x += 64 * u }; y += 26 * u; k++ }
    drawRect(Color(0xFF6E4024), Offset(0f, top), Size(size.width, size.height - top)); drawLine(Color(0x66FFD9A0), Offset(0f, top), Offset(size.width, top), 2 * u) }
/** A sheet of tin, [rim] round and [tall] high, curled by [p]: 0 flat, 1 shut. [front]: how solid the near side is. */
internal fun DrawScope.roll(see: See, at: V3, rim: Double, tall: Double, p: Double, pen: Pen, front: Float = 1f, color: Color = TIN, back: Boolean = true) { val n = 40; val curl = p.coerceIn(0.0, 1.0); val r = if (curl < 0.02) 0.0 else rim / (2 * PI * curl); val shift = rim / (2 * PI) * curl
    fun x(i: Int): Double { val u = rim * (i.toDouble() / n - 0.5); return if (r == 0.0) u else r * sin(u / r) }
    fun y(i: Int): Double { val u = rim * (i.toDouble() / n - 0.5); return if (r == 0.0) 0.0 else r - r * cos(u / r) - shift }
    for (pass in 0..1) for (j in 0 until n) { val i = if (pass == 0) (if (j % 2 == 0) j / 2 else n - 1 - j / 2) else j; val a = if (r == 0.0) 0.0 else rim * ((i + 0.5) / n - 0.5) / r; val nv = V3(sin(a), -cos(a), 0.0); val near = nv dot see.toward > 0; if (near != (pass == 1)) continue; if (!near && !back) continue; if (near && front <= 0.01f) continue
        val o = i + 1.06; val xe = mix(x(i), x(min(n, i + 1)), min(1.0, o - i)); val ye = mix(y(i), y(min(n, i + 1)), min(1.0, o - i)); pen.b.rewind(); pen.b.go(see.at(at.x + x(i), at.y + y(i), at.z), true); pen.b.go(see.at(at.x + xe, at.y + ye, at.z), false); pen.b.go(see.at(at.x + xe, at.y + ye, at.z + tall), false); pen.b.go(see.at(at.x + x(i), at.y + y(i), at.z + tall), false); pen.b.close()
        drawPath(pen.b, if (near) shaded(color, see.light(nv)).copy(alpha = front) else shaded(Color(0xFF8D99A6), see.light(-nv))) }
    // Its edges: top and bottom, and the two that meet.
    val w = 1.6.dp.toPx(); val ink = Color(0xFF39424C); for (z in listOf(0.0, tall)) { pen.b.rewind(); for (i in 0..n) pen.b.go(see.at(at.x + x(i), at.y + y(i), at.z + z), i == 0); drawPath(pen.b, ink, style = Stroke(w)) }
    if (curl < 0.99) for (i in listOf(0, n)) drawLine(ink, see.at(at.x + x(i), at.y + y(i), at.z), see.at(at.x + x(i), at.y + y(i), at.z + tall), w) else for (s in listOf(-1.0, 1.0)) drawLine(ink, see.at(at.x + s * shift, at.y, at.z), see.at(at.x + s * shift, at.y, at.z + tall), w) }
/** A heap of rice standing in something round. */
internal fun DrawScope.rice(see: See, at: V3, r: Double, z1: Double, z2: Double, pen: Pen) { if (z2 - z1 < 0.01) return; val lay = Lay(at); side(see, lay, z1, r, z2, r, RICE, pen); pen.a.disc(see, lay, z2, r); drawPath(pen.a, Color.White); val u = 1.dp.toPx()
    for (i in 0 until 90) { val a = -PI + PI * ((i * 0.618034) % 1.0); val z = z1 + (z2 - z1) * ((i * 0.381966 * 1.7) % 1.0); val p = see.at(lay.at(r * 0.97 * cos(a), r * 0.97 * sin(a), z)); drawLine(Color(0x59B79B62), p, p + Offset(3.4f * u * cos(i.toFloat()), 2.2f * u * sin(i * 1.7f)), 1.5f * u, StrokeCap.Round) } }

private enum class Turn { ROLL, BET, LIFT, WHY, FIND, FREE, TIMES }
private const val SHORT = 20.0; private const val LONG = 30.0
/** Way 4. One sheet, two rolls. The same tin holds half as much again when its long side goes round. */
@Composable internal fun RollWay(stage: Stage, mend: (() -> Unit)? = null) { val air = Air.BRICK; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val road = when { mend != null -> listOf(Turn.LIFT); stage.depth <= 1 -> listOf(Turn.ROLL, Turn.BET, Turn.LIFT, Turn.WHY); stage.depth == 2 -> listOf(Turn.BET, Turn.LIFT, Turn.FIND); else -> listOf(Turn.FREE, Turn.TIMES) }
    var n by remember { mutableIntStateOf(0) }; val at = road[n]; var wide by remember { mutableStateOf(false) }; val curl = remember { listOf(mutableDoubleStateOf(0.0), mutableDoubleStateOf(0.0)) }; var guess by remember { mutableStateOf("") }; var lift by remember { mutableDoubleStateOf(0.0) }; var said by remember { mutableStateOf<String?>(null) }; var rim by remember { mutableIntStateOf(if (stage.depth >= 3) 25 else 20) }; var tested by remember { mutableStateOf<Int?>(null) }; val tries = remember(n) { HashSet<Int>() }; var many by remember { mutableIntStateOf(0) }
    val shown = remember { mutableDoubleStateOf(0.0) }; val shownRim = remember { mutableDoubleStateOf(rim.toDouble()) }; val awake = rememberAwake(); val both = curl.all { it.doubleValue >= 1.0 }; val little = rolled(SHORT, LONG); val much = rolled(LONG, SHORT)
    val time = rememberFrames(awake = awake) { dt -> fun go(a: Double, b: Double, r: Float) = if (stage.still || abs(a - b) < 0.005) b else a + (b - a) * (1 - exp(-r * dt))
        shown.doubleValue = go(shown.doubleValue, lift, 9f); shownRim.doubleValue = go(shownRim.doubleValue, rim.toDouble(), 10f) }
    LaunchedEffect(n) { if (at == Turn.FIND) rim = 20 }
    fun next() { n++; said = null; tested = null }
    fun rolled() { val i = if (wide) 1 else 0; curl[i].doubleValue = 1.0; sounds.note(if (wide) 330.0 else 494.0); buzz(); if (!curl[1 - i].doubleValue.let { it >= 1.0 }) wide = !wide }
    fun setRim(v: Int) { val was = rim; rim = ((v / 5.0).roundToInt() * 5).coerceIn(20, 60); if (rim != was) { sounds.note(200.0 + 6 * rim); buzz(); tested = null; tries += rim } }
    val down = lift >= LONG + 1
    val say = when (at) { Turn.ROLL -> if (both) "One sheet, two rolls: a tall one and a wide one." else if (!wide) "A sheet of tin, 20 by 30 cm. Pull an edge round to roll it up 'tall'." else "The same sheet, now on its side. Roll it up 'wide'."
        Turn.BET -> if (stage.depth <= 1) "Same tin in both. Which one holds more rice?" else "A friend says: the same tin, so the same rice. Which holds more?"
        Turn.LIFT -> if (!down) (if (mend != null) "Two equal sheets. The tall roll is full of rice: lift it out." else "The tall roll stands inside the wide one, full of rice. Lift it out.") else "Its rice fills only 'two thirds' of the wide one." + when (if (mend != null) "same" else guess) { "wide" -> " You saw it coming."; "same" -> " Same tin, less rice."; else -> " Taller, yet less rice." }
        Turn.WHY -> if (said == null) "One length counts 'twice' for the rice. Which one?" else if (said == "round") "Yes: the way round makes it wide, and wide has 'two' directions." else "Height counts once. The way round counts 'twice', in two directions."
        Turn.FIND -> if (tested == null) "Pull the same 600 cm² of tin, until its roll holds 'twice' as much." else if (tested == 40) "'Twice' as far round, half as tall: twice the rice." else "This roll holds ${ml(rolled(tested!!.toDouble(), 600.0 / tested!!))}. We want ${ml(2 * little)}."
        Turn.FREE -> if (tries.size < 4) "Always 600 cm² of tin. Pull it: when does the roll hold more?" else "The further round, the more it holds, with 'no end': a flatter, wider pan."
        Turn.TIMES -> if (said == null) "20 round holds ${ml(little)}. How many times that will '60 round' hold?" else if (many == 3) "Three times, as you said. The tin is the same, only its 'reach' grew." else "${if (many == 1) "3 times as much" else "3 times, not $many"}. The tin is the same, only its 'reach' grew." }
    Place(say, air, high = 134, pad = { when (at) {
        Turn.ROLL -> Reach { if (!both) Soft("Roll it", air) { rolled() } else Go("Now the rice") { next() } }
        Turn.BET -> Reach { for ((id, text) in listOf("tall" to "The tall one", "same" to "The same", "wide" to "The wide one")) Soft(text, air) { guess = id; next() } }
        Turn.LIFT -> { if (down) Sum("tall ${ml(little)}, wide ${ml(much)}", air); Reach { if (!down) Soft("Lift it", air) { lift = LONG + 6 } else Go(if (mend != null) "One question" else if (stage.depth <= 1) "Why?" else "Now I roll one") { if (mend != null) mend() else next() } } }
        Turn.WHY -> if (said == null) Reach { Soft("The way round", air) { said = "round"; sounds.good() }; Soft("The height", air) { said = "height" } } else Go("Keep this") { stage.done(Keep.roll(1)) }
        Turn.FIND -> if (tested == 40) Go("Keep this") { stage.done(Keep.roll(2)) } else Reach { Soft("−", air, enabled = rim > 20, says = "5 cm less round") { setRim(rim - 5) }; Soft("+", air, enabled = rim < 60, says = "5 cm more round") { setRim(rim + 5) }; Go("Fill it", tested == null && tries.isNotEmpty()) { tested = rim; if (rim == 40) sounds.good() else sounds.thud() } }
        Turn.FREE -> { Sum("$rim round, ${600 / rim}${if (600 % rim == 0) "" else ".${(6000 / rim) % 10}"} tall: ${ml(rolled(rim.toDouble(), 600.0 / rim))}", air); Reach { Soft("−", air, enabled = rim > 20, says = "5 cm less round") { setRim(rim - 5) }; Soft("+", air, enabled = rim < 60, says = "5 cm more round") { setRim(rim + 5) }; Go("How much more?", tries.size >= 4) { rim = 60; next() } } }
        Turn.TIMES -> if (said == null) Reach { for (k in listOf(1, 2, 3, 9)) Soft(if (k == 1) "Just as much" else "$k times", air) { many = k; said = "$k"; if (k == 3) sounds.good() } } else { Sum("filling = tin × reach ÷ 2", air); Go("Keep this") { stage.done(Keep.roll(3)) } } } }) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo()
        val single = at == Turn.FIND || at == Turn.FREE || at == Turn.TIMES; val table = box.height * if (single) 0.93f else 0.90f; val k = if (single) min(box.width * 0.86f / 60f, box.height * 0.80f / 64f) else min(box.width * 0.9f / 34f, box.height * (if (at == Turn.LIFT) 0.86f else 0.80f) / (if (at == Turn.LIFT) 52f else 38f)); val s1 = remember(k, box) { See(Offset(box.width / 2, table - 16 * u), k, 0.0, 14.0) }
        Canvas(Modifier.fillMaxSize().clipToBounds().testTag("roll").wakes(awake).semantics { contentDescription = when { at == Turn.ROLL -> "A sheet of tin, 20 by 30 cm, ${if (wide) "on its side" else "upright"}."; at == Turn.LIFT -> if (down) "The rice lies in the wide roll." else "The tall roll, full of rice, stands inside the wide roll."; single -> "Tin, $rim cm round, rolled up."; else -> "A tall roll and a wide roll." } }
            .fingerFor(Triple(n, wide, both), { at == Turn.ROLL && !both || at == Turn.LIFT && !down || at == Turn.FIND && tested != 40 || at == Turn.FREE }, { p, by -> when (at) { Turn.ROLL -> { val c = curl[if (wide) 1 else 0]; val dir = if (p.x > box.width / 2) -1 else 1; c.doubleValue = (c.doubleValue + dir * by.x / (150 * u)).coerceIn(0.0, 1.0); if (c.doubleValue >= 1.0) rolled() }; Turn.LIFT -> lift = (lift - by.y / k).coerceIn(0.0, LONG + 6); else -> { val dir = if (p.x > box.width / 2) 1 else -1; shownRim.doubleValue = (shownRim.doubleValue + dir * by.x / k * 2).coerceIn(20.0, 60.0); setRim(shownRim.doubleValue.roundToInt()) } } },
                { _, tapped -> if (at == Turn.ROLL) { val c = curl[if (wide) 1 else 0]; if (tapped || c.doubleValue > 0.8) rolled() else c.doubleValue = 0.0 } else if (at == Turn.LIFT) { if (tapped || lift > LONG * 0.4) lift = LONG + 6 else lift = 0.0 } })) { bricks(table, u); val ink = air.ink
            fun can(x: Double, r: Double, t: Double, full: Double, front: Float) { val p = V3(x, 0.0, 0.0); shadow(s1, p, rollReach(r)); roll(s1, p, r, t, 1.0, pen, 0f); if (full > 0) rice(s1, p, rollReach(r) * 0.985, 0.0, t * full, pen); if (front > 0) roll(s1, p, r, t, 1.0, pen, front, back = false) }
            when (at) {
                Turn.ROLL -> { if (both) { can(-7.0, SHORT, LONG, 0.0, 1f); can(8.0, LONG, SHORT, 0.0, 1f) } else { val r = if (wide) LONG else SHORT; val t = if (wide) SHORT else LONG; val c = curl[if (wide) 1 else 0].doubleValue; val done = curl[0].doubleValue >= 1.0
                    if (done) { val s = See(Offset(box.width * 0.13f, table - 10 * u), k * 0.5f, 0.0, 14.0); shadow(s, V3.O, rollReach(SHORT)); roll(s, V3.O, SHORT, LONG, 1.0, pen) }
                    val s = if (done) See(Offset(box.width * 0.60f, s1.c.y), min(k, box.width * 0.74f / 32f), 0.0, 14.0) else s1; roll(s, V3.O, r, t, c, pen, 1f); val e = s.at((if (c < 0.02) r / 2 else rollReach(r) / c * sin(PI * c).coerceAtLeast(0.0)), 0.0, t / 2); if (c < 0.9) for (q in listOf(-1f, 1f)) { val m = s.at(0.0, 0.0, t / 2); val p = m + Offset((e.x - m.x) * q, 0f); drawLine(air.hot, p, p - Offset(q * 22 * u, 0f), 3.4f * u, StrokeCap.Round); for (w in listOf(-1f, 1f)) drawLine(air.hot, p - Offset(q * 22 * u, 0f), p - Offset(q * 14 * u, w * 7 * u), 3.4f * u, StrokeCap.Round) }
                    if (c < 0.3) { val x = 2 * s.at(0.0, 0.0, 0.0).x - e.x + 34 * u; val up = Offset(x, s.at(0.0, 0.0, t).y + 3 * u); val low = Offset(x, s.at(0.0, 0.0, 0.0).y - 3 * u); rod(low, up, Color(0xFF4A1714), 2f)
                        notes(listOf(Note("${t.roundToInt()} cm", up + (low - up) * 0.24f, Offset(1f, 0f), ink, 17, 5f), Note("${r.roundToInt()} cm", s.at(0.0, 0.0, 0.0) + Offset(14 * u, 0f), Offset(0f, -1f), ink, 17, 5f)), geo, Color(0xCC4A1714)) } } }
                Turn.BET -> { can(-7.0, SHORT, LONG, 0.0, 1f); can(8.0, LONG, SHORT, 0.0, 1f); if (stage.depth > 1) notes(listOf(Note("30 tall", s1.at(-7.0, 0.0, LONG), Offset(0f, -1f), ink, 16, 12f), Note("20 tall", s1.at(8.0, 0.0, SHORT), Offset(0f, -1f), ink, 16, 14f)), geo, Color(0xCC4A1714)) }
                Turn.LIFT -> { val l = shown.doubleValue; val rr = rollReach(LONG); val r = rollReach(SHORT); val end = little / (PI * rr * rr); val y = min(l, end); val inner = (little - PI * (rr * rr - r * r) * y) / (PI * r * r); shadow(s1, V3.O, rr); roll(s1, V3.O, LONG, SHORT, 1.0, pen, 0f); if (l < 0.01) Unit else rice(s1, V3.O, rr * 0.985, 0.0, y, pen)
                    val hold = V3(0.0, 0.0, l); roll(s1, hold, SHORT, LONG, 1.0, pen, 0f); if (inner > y + 0.02) rice(s1, V3.O, r * 0.97, y, inner, pen); roll(s1, hold, SHORT, LONG, 1.0, pen, 0.34f, back = false); roll(s1, V3.O, LONG, SHORT, 1.0, pen, 0.26f, back = false)
                    if (down) notes(listOf(Note("two thirds", s1.at(rr, 0.0, end), Offset(1f, 0f), ink, 17, 6f)), geo, Color(0xCC4A1714)) else { val p = s1.at(0.0, 0.0, l + LONG) - Offset(0f, 18 * u + 3 * u * sin(time.value * 3)); drawLine(air.hot, p, p - Offset(0f, 22 * u), 3.4f * u, StrokeCap.Round); for (w in listOf(-1f, 1f)) drawLine(air.hot, p - Offset(0f, 22 * u), p + Offset(w * 8 * u, -13 * u), 3.4f * u, StrokeCap.Round) } }
                Turn.WHY -> { can(-7.0, SHORT, LONG, 0.98, 0.3f); can(8.0, LONG, SHORT, 0.98, 0.3f); notes(listOf(Note("20 round", s1.at(-7.0, 0.0, LONG), Offset(0f, -1f), ink, 16, 14f), Note("30 round", s1.at(8.0, 0.0, SHORT), Offset(0f, -1f), ink, 16, 16f)), geo, Color(0xCC4A1714)) }
                else -> { val r = shownRim.doubleValue; val t = 600 / r; val w = (r * k).toFloat(); val h = (t * k).toFloat(); val c = Offset(box.width / 2, max(10 * u + 15 * k, (table - 34 * k) * 0.5f)); val h1 = h; val o = Offset(c.x - w / 2, c.y - h1 / 2); drawRect(TIN, o, Size(w, h1)); drawRect(Color(0xFF39424C), o, Size(w, h1), style = Stroke(1.6f * u)); for (q in listOf(-1f, 1f)) { val p = c + Offset(q * w / 2, 0f); drawLine(air.hot, p - Offset(q * 10 * u, 0f), p + Offset(q * 12 * u, 0f), 3.4f * u, StrokeCap.Round); for (v in listOf(-1f, 1f)) drawLine(air.hot, p + Offset(q * 12 * u, 0f), p + Offset(q * 5 * u, v * 7 * u), 3.4f * u, StrokeCap.Round) }
                    write(geo, "$rim round", c, display(17.sp, Color(0xFF2B1310))); val z = 600.0 / rim; val open = tested != null || at == Turn.FREE || said != null; can(-21.0, SHORT, LONG, 1.0, 0.3f); can(9.0, r, t, if (open) 1.0 else 0.0, if (open) 0.3f else 1f); write(geo, "${tidy(z)} tall", s1.at(9 + rollReach(r), 0.0, t / 2) + Offset(38 * u, 0f), display(17.sp, ink)); write(geo, ml(little), s1.at(-21.0, 0.0, LONG) - Offset(0f, 22 * u), display(17.sp, ink)); if (at == Turn.FIND) write(geo, "2 × ${ml(little)}", s1.at(9.0, 0.0, LONG) - Offset(0f, 22 * u), display(17.sp, air.hot)) } } }
        if (at == Turn.BET) { Spot("Choose the tall roll", s1.at(-7.0, 0.0, 15.0), 96.dp) { guess = "tall"; next() }; Spot("Choose the wide roll", s1.at(8.0, 0.0, 10.0), 110.dp) { guess = "wide"; next() } } } }
