package org.navgurukul.geometry.g03

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// The game "Keep the Washing Dry", seen from above. Nozzles carry only a number. What it covers stays unseen until the water comes.

private val YARD = Brush.verticalGradient(listOf(Color(0xFFFBEBD0), Color(0xFFEBC896)))
private val GRASS = Color(0xFF9CCB6B); private val SOIL = Color(0xFF8A5A3A); private val STONE = Color(0xFFE6DCC6); private val WATER = Color(0xFF2F9BE0)
private const val EDGE = 142.0; private const val TOKEN = EDGE + 17; private const val ACROSS = 348f

@Composable
internal fun KeepDry(stage: Stage) { var level by remember { mutableIntStateOf(1 + (stage.level() * 6).toInt().coerceIn(0, 6)) }; var turn by remember { mutableIntStateOf(0) }; var own by remember { mutableStateOf<Garden?>(null) }
    /** A garden that took many tries is followed by another of its kind, and only then by a harder one. */
    fun next(runs: Int) { if (runs <= 2) level = (level + 1).coerceAtMost(Gardens.LAST); own = null; turn++ }
    key(turn, own) { val laid = own; if (level == Gardens.LAST && laid == null) LayOut(stage) { own = it } else { val g = remember { laid ?: Gardens.make(level, stage.rng) { stage.gap(Sense.ANGLE, it) } }; Water(stage, g, ::next) { stage.done(it) } } } }

/** One garden: set the nozzles on the rim, then let the water come. */
@Composable
private fun Water(stage: Stage, g: Garden, onNext: (Int) -> Unit, onStop: (Keepsake) -> Unit) { val at = remember { mutableStateListOf<Int?>().apply { repeat(g.nozzles.size) { add(null) } } }; var hand by remember { mutableIntStateOf(-1) }; var drag by remember { mutableStateOf<Offset?>(null) }; var poured by remember { mutableStateOf<Poured?>(null) }; var runs by remember { mutableIntStateOf(0) }
    val flow = rememberGlide(1.0); val bloom = rememberGlide(0.0); val buzz = rememberBuzz(); val snd = LocalSounds.current; val (pulse, wakes) = rememberPulse(at.all { it == null }); val full = g.round == 360; val won = poured?.won == true && !flow.busy; val p = poured; LaunchedEffect(Unit) { stage.asked() }
    fun put(i: Int, place: Int?) { if (won || flow.busy) return; val to = place?.let { if (full) Math.floorMod(it, 360) else it.coerceIn(0, 175) }; if (at[i] != to) { at[i] = to; buzz() } }
    fun run() { if (flow.busy) return; val r = g.pour(at.toList()); poured = r; hand = -1; runs++; snd.pop(); flow.set(0.0)
        if (runs == 1) for (b in g.beds) r.meant(b)?.let { m -> val c = Corner(b.wide, norm(b.from.toDouble()), 142, 142); if (g.rain) stage.answered(SayIt(c), "$m", m == b.wide, guess = 1.0 / g.nozzles.size, look = c.look(), stage = 1, turned = offLevel(c.from)) else { val q = g.ask(b); stage.answered(q, q.told(m), m == b.wide, guess = if (g.level == 1) 1.0 / 3 else 0.0, look = c.look(others = 2), stage = 3, turned = offLevel(c.from)) } }
        flow.to(1.0, 2200) { if (r.won) { snd.good(); bloom.to(1.0, 900) } else snd.thud() } }
    val miss = p?.takeIf { !it.won && !flow.busy }; val sore = miss?.let { m -> g.beds.firstOrNull { b -> m.meant(b) != b.wide } ?: g.beds.first() }
    val say = when { flow.busy -> "Here comes the water."; won -> p!!.say; miss != null -> miss.say + " Move a nozzle and try the water again."; hand >= 0 && at[hand] == null -> "Now touch the mark where its water should 'start'."
        at.any { it != null } -> "It will sweep ${at.indexOfLast { it != null }.let { g.nozzles[if (hand >= 0) hand else it] }}° from that dot, anticlockwise."; g.rain -> "The rain washed the numbers off. Which nozzle is as 'wide' as the bed?"; g.level == 4 -> "Here the numbers count from the 'left' wall. Water the beds, and nothing else."; full -> "This garden goes all the way round. Water the beds, and nothing else."
        else -> "Water the brown bed${if (g.beds.size > 1) "s" else ""}, and nothing else. Pull a nozzle to the rim." }
    Page(say, YARD, line = if (won) g.beds.joinToString("   ") { g.sum(it) }.takeIf { g.beds.size == 1 } ?: g.beds.joinToString(" and ") { "${it.wide}°" } else if (sore != null && !g.rain) g.sum(sore) else "", pad = { Keys {
        if (won) { Slip("That is enough", Modifier.weight(1f, false)) { onStop(Keepsake("The number on a nozzle is the 'gap' its water fills. Where it starts, you choose.", g.sum(g.beds.last()), if (runs == 1) "The first water was right: ${watered(g)} wet, all else dry." else "Water ran $runs times before it was right: ${watered(g)}.")) }; Go("Next garden") { onNext(runs) } } else { val i = hand; val here = i >= 0 && at[i] != null && !flow.busy; TurnKey(1, "Move the nozzle on by 5 degrees", here) { put(i, at[i]!! + 5) }; TurnKey(-1, "Move the nozzle back by 5 degrees", here) { put(i, at[i]!! - 5) }; Go(if (runs == 0) "Water!" else "Water again", at.any { it != null } && !flow.busy) { run() } } } }) {
        val tall = if (full) 2 * EDGE.toFloat() + 154 else EDGE.toFloat() + 172
        fun View.tray(i: Int) = Offset(w / 2 + (i - (g.nozzles.size - 1) / 2f) * min(68 * u, (w - 12 * u) / g.nozzles.size), c.y + (if (full) EDGE.toFloat() + 64 else 66f) * u)
        /** Two nozzles on one mark stand one behind the other, so that both can be seen and taken. */
        fun View.token(i: Int): Offset { val a = at[i] ?: return tray(i); val under = (0 until i).count { at[it] == a }; return at(a.toDouble(), TOKEN + 20 * under) }
        fun place(v: View, o: Offset): Int? { val f = v.far(o); if (f < 62 || f > 215) return null; val d = v.deg(o); if (!full && d > 188 && d < 352) return null; val x = (if (!full && d >= 352) 0.0 else d); val n = (x / 5).roundToInt() * 5; return if (full) n % 360 else n.coerceAtMost(175) }
        Scene("A garden seen from above. " + g.bands.joinToString(". ") { "${it.kind.word} from ${g.mark(it.from)} to ${g.mark(it.to)}".let { t -> if (g.rain) t.substringBefore(" from") else t } }, wakes, tag = "garden", span = ACROSS, tall = tall, up = EDGE.toFloat() + 28, onDown = { v, o -> if (won || flow.busy) false else { val i = g.nozzles.indices.minBy { (o - v.token(it)).getDistance() }; if ((o - v.token(i)).getDistance() < 30 * v.u) { hand = i; drag = o; true } else hand >= 0 && place(v, o) != null } },
            onMove = { v, o, _ -> if (drag != null) { drag = o; val n = place(v, o); if (n != null) put(hand, n) } }, onUp = { v, o, tap -> if (drag != null) { drag = null; if (!tap && place(v, o) == null) put(hand, null) } else if (tap && hand >= 0) place(v, o)?.let { put(hand, it) } },
            over = { v -> g.nozzles.forEachIndexed { i, n -> Nozzle(i, n, at[i]?.let(g::mark), v.token(i), g.round, { hand = i }) { put(i, if (g.left) 180 - it else it) } } }) { v, pen ->
            yard(v); ground(v, pen, g, 0f, p?.takeIf { !flow.busy })
            if (p != null) { val k = flow.v; p.at.forEachIndexed { i, s -> if (s != null) jet(v, pen, s, g.nozzles[i], k, flow.busy, if (flow.busy || won) 1f else 0.75f, if (g.round == 180) (180 - s) else 999) }
                if (!flow.busy) { for (c in p.twice) slice(v, c * 5.0, 5.0, EDGE - 18, Color(0xAA0B4F9E)); for (c in p.dry) bow(v, c * 5.0, 5.0, EDGE - 40, Hue.over, 5f) }
                // What was wet and is open now stands on the dark ground.
                if (bloom.f > 0) { for (b in g.beds) plants(v, b, bloom.f); p.at.forEachIndexed { i, s -> if (s != null) label(pen, "${g.nozzles[i]}°", v.at(s + g.nozzles[i] / 2.0, if (g.nozzles[i] < 25) 108.0 else 59.0), 12.5f * v.u, Color(0xFF0B4F9E)) } } }
            tap(v, full); g.nozzles.forEachIndexed { i, n -> val s = at[i]; val o = drag?.takeIf { hand == i && s == null } ?: v.token(i); if (s != null) { drawCircle(Color.White, 6 * v.u, v.at(s.toDouble(), EDGE)); drawCircle(Hue.you, 4.4f * v.u, v.at(s.toDouble(), EDGE)); drawLine(Hue.you, v.at(s.toDouble(), EDGE), o, 2.4f * v.u) }; nozzle(v, pen, o, n, hand == i, if (s == null && drag == null && i == 0) pulse() else 0f, if (s == null) 1.2f else 0.88f) }
            // The nozzle in hand, in large letters where no finger covers them, and which way its water turns. How far it will reach is for the learner to know.
            if (hand >= 0 && !won && !flow.busy) { val s = at[hand]; val n = g.nozzles[hand]; val spot = Offset(v.w / 2, v.c.y + (if (full) EDGE.toFloat() + 104 else 112f) * v.u); if (s != null) turns(v, pen, s.toDouble()); label(pen, if (s == null) "$n°" else if (g.rain) "$n° from the dot" else "$n° from mark ${g.mark(s)}", spot, 17 * v.u, Hue.you) } } } }
/** What was watered, for the Rule Book. */
private fun watered(g: Garden) = g.beds.joinToString(" and ") { "${it.wide}°" } + " of soil"
/** A short bent arrow beside the rim: water turns anticlockwise. */
private fun DrawScope.turns(v: View, pen: Pen, from: Double) { val r = EDGE + 11; bow(v, from + 8.5, 9.0, r, Hue.you, 3f, round = true); val tip = v.at(from + 21.5, r); val a = v.at(from + 16.5, r + 6); val b = v.at(from + 16.5, r - 6); drawPath(pen.path(listOf("turns", v.c, v.u, from)) { moveTo(tip.x, tip.y); lineTo(a.x, a.y); lineTo(b.x, b.y); close() }, Hue.you) }
@Composable private fun Nozzle(i: Int, n: Int, mark: Int?, at: Offset, round: Int, onPick: () -> Unit, onPlace: (Int) -> Unit) { val pick = latest(onPick); val place = latest(onPlace)
    Box(Modifier.offset { val h = 24.dp.toPx(); IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(48.dp).testTag("nozzle $n").semantics { contentDescription = "Nozzle of $n degrees" + (if (mark != null) ", its water starts at $mark" else ", not in use"); progressBarRangeInfo = ProgressBarRangeInfo((mark ?: 0).toFloat(), 0f..round.toFloat()); setProgress { pick.f(); place.f((it / 5).roundToInt() * 5); true }; onClick { pick.f(); true } }) }

private fun DrawScope.nozzle(v: View, pen: Pen, o: Offset, n: Int, held: Boolean, pulse: Float, k: Float) { val u = v.u; val r = 19f * k * u; if (held) drawCircle(Hue.you.copy(alpha = 0.3f), r + 7 * u, o); if (pulse > 0) drawCircle(Hue.you.copy(alpha = 0.25f * pulse), r + 9 * u, o); drawCircle(Color(0x33000000), r, o + Offset(0f, 2 * u)); drawCircle(Color(0xFFE5B94D), r, o); drawCircle(Color(0xFFFFF6DC), r * 0.8f, o); drawCircle(Color(0xFF8A5A10), r, o, style = Stroke(1.6f * u)); write(pen, "$n°", o, 13.5f * k * u, Hue.ink) }
private fun DrawScope.tap(v: View, full: Boolean) { val u = v.u; if (!full) { val y = v.c.y; drawRect(Color(0xFFC46A46), Offset(0f, y), Size(size.width, 20 * u)); var x = 0f; while (x < size.width) { drawLine(Color(0x55FFFFFF), Offset(x, y), Offset(x, y + 20 * u), 1.5f * u); x += 26 * u }; drawLine(Color(0x55FFFFFF), Offset(0f, y + 10 * u), Offset(size.width, y + 10 * u), 1.5f * u) }
    drawCircle(Color(0x33000000), 13 * u, v.c + Offset(0f, 2 * u)); drawCircle(Color(0xFFB9C4CE), 12 * u, v.c); drawCircle(Color(0xFF6B7A88), 12 * u, v.c, style = Stroke(1.6f * u)); for (a in 0..2) drawLine(Color(0xFF3F4D5C), v.at(a * 60.0, 9.0), v.at(a * 60.0 + 180, 9.0), 3 * u, StrokeCap.Round) }

/** Paving stones all round, each row moved by half a stone. */
private fun DrawScope.yard(v: View) { val s = 46 * v.u; val line = Color(0x26A06A2C); var y = v.c.y - 12 * s; var k = 0; while (y < size.height) { if (y > 0) drawLine(line, Offset(0f, y), Offset(size.width, y), 1.4f * v.u); var x = v.c.x - 8 * s + (if (k % 2 == 0) 0f else s / 2); while (x < size.width) { if (x > 0 && y + s > 0) drawLine(line, Offset(x, maxOf(y, 0f)), Offset(x, min(y + s, size.height)), 1.4f * v.u); x += s }; y += s; k++ } }
/** The garden itself: strips of ground with what stands on them, and the rim with its marks. */
private fun DrawScope.ground(v: View, pen: Pen, g: Garden, bloom: Float, done: Poured?) { val u = v.u; val inner = EDGE - 18
    slice(v, 0.0, g.round.toDouble(), EDGE + 4, Color(0xFF5E8F3A)); slice(v, 0.0, g.round.toDouble(), EDGE, GRASS)
    for (b in g.bands) { val mid = (b.from + b.to) / 2.0; val wet = done != null && b.kind in done.spoiled; when (b.kind) {
        Kind.BED -> { slice(v, b.from.toDouble(), b.wide.toDouble(), EDGE, SOIL); for (r in listOf(46.0, 72.0, 98.0)) bow(v, b.from + 1.0, b.wide - 2.0, r, Color(0x33000000), 5f); plants(v, b, bloom) }
        Kind.PATH -> { slice(v, b.from.toDouble(), b.wide.toDouble(), EDGE, STONE); for (r in listOf(40.0, 66.0, 92.0, 114.0)) { val n = (b.wide * PI / 180 * r / 24).toInt().coerceIn(1, 5); for (i in 0 until n) drawCircle(Color(0xFFC9BC9E), (min(8.0, b.wide * PI / 180 * r * 0.36) * u).toFloat(), v.at(b.from + b.wide * (i + 0.5) / n, r)) } }
        Kind.WASH -> washing(v, pen, b, wet); Kind.CAT -> cat(v, pen, b, mid, wet) } }
    for (b in g.bands) if (b.kind == Kind.BED) for (d in listOf(b.from, b.to)) arm(v, d.toDouble(), EDGE, Color(0xFF5C3820), 2.4f, from = 14.0)
    bow(v, 0.0, g.round.toDouble(), EDGE - 9, Color(0xFFFFFBEF), 18f)
    if (!g.rain) { for (p in 0..(if (g.round == 360) 355 else 180) step 5) { drawLine(Hue.ink, v.at(p.toDouble(), EDGE), v.at(p.toDouble(), EDGE - if (p % 10 == 0) 6 else 4), (if (p % 10 == 0) 1.6f else 1f) * u); if (p % 10 == 0) { // The two ends stand a little inside, clear of the wall and of their neighbours.
            val shift = if (g.round == 360) 0.0 else if (p == 0) 2.6 else if (p == 180) -2.6 else 0.0; write(pen, "${g.mark(p)}", v.at(p + shift, EDGE - 11.5), (if (g.round == 180 && g.mark(p) == 180) 9.4f else 12f) * u, Hue.first, (90 - p).toFloat()) } } }
    else { drawLine(Hue.ink, v.at(90.0, EDGE), v.at(90.0, EDGE - 6), 1.6f * u); write(pen, "90", v.at(90.0, EDGE - 11.5), 12 * u, Hue.first); for (i in 0..8) drawCircle(Color(0x5577A9C9), (3 + i % 3) * u, v.at(12.0 + i * 19 + (if (i > 3) 6 else 0), EDGE - 10)) }
    bow(v, 0.0, g.round.toDouble(), EDGE, Color(0xFF5E8F3A), 2f) }
private fun DrawScope.plant(o: Offset, u: Float, bloom: Float, k: Int) { drawCircle(Color(0xFF4F8F2F), 3.4f * u, o); drawCircle(Color(0xFF79BF4A), 2 * u, o - Offset(1f, 1.4f) * u); if (bloom > 0) { val hue = listOf(Color(0xFFFFD23F), Color(0xFFFF7AA8), Color.White)[k]; for (i in 0..4) drawCircle(hue, 3.1f * u * bloom, o + ray(i * 72.0 + 18) * (4.2 * u * bloom)); drawCircle(Color(0xFFE08A1E), 2.4f * u * bloom, o) } }
private fun DrawScope.plants(v: View, b: Band, bloom: Float) { for (r in listOf(46.0, 72.0, 98.0)) { val n = (b.wide * PI / 180 * r / 17).toInt().coerceAtLeast(1); for (i in 0 until n) plant(v.at(b.from + b.wide * (i + 0.5) / n, r), v.u, bloom, (i + r.toInt()) % 3) } }
/** Clothes on a line. When they get wet they hang heavy and drip. */
private fun DrawScope.washing(v: View, pen: Pen, b: Band, wet: Boolean) { val u = v.u; slice(v, b.from.toDouble(), b.wide.toDouble(), EDGE, Color(0xFFB9DB8D)); val r = 92.0; val a = v.at(b.from + 1.5, r); val z = v.at(b.to - 1.5, r); val along = z - a; val len = along.getDistance(); if (len < 2) return; val d = along / len; val out = ray((b.from + b.to) / 2.0 + 180); val n = (len / (17 * u)).toInt().coerceIn(1, 5); val cw = min(13 * u, len / n * 0.74f)
    drawLine(Color(0xFF6E5A3C), a, z, 1.8f * u); for (o in listOf(a, z)) drawCircle(Color(0xFF6E5A3C), 3 * u, o)
    for (i in 0 until n) { val m = a + along * ((i + 0.5f) / n); val hue = listOf(Color(0xFFE5484D), Color(0xFFFFFFFF), Color(0xFF3E7BD6), Color(0xFFF7B733), Color(0xFFB65FCF))[i % 5].let { if (wet) Color(it.red * 0.72f, it.green * 0.78f, it.blue * 0.86f) else it }; val l = m - d * (cw / 2); val h = 24 * u
        drawPath(pen.path(listOf("cloth", v.c, v.u, b, i)) { moveTo(l.x, l.y); (l + d * cw).let { lineTo(it.x, it.y) }; (l + d * (cw * 0.9f) + out * h).let { lineTo(it.x, it.y) }; (l + d * (cw * 0.1f) + out * h).let { lineTo(it.x, it.y) }; close() }, hue); if (wet) for (e in 0..1) drawCircle(WATER, 2 * u, m + out * (h + (5 + 7 * e) * u) + d * ((e * 5 - 2) * u)) } }
/** A cat curled up asleep; with wet fur it sits with its eyes wide open. */
private fun DrawScope.cat(v: View, pen: Pen, b: Band, mid: Double, wet: Boolean) { val u = v.u; slice(v, b.from.toDouble(), b.wide.toDouble(), EDGE, Color(0xFFCBE59F)); val k = min(1.0, b.wide * PI / 180 * 92 / 46).toFloat(); val s = u * k; val o = v.at(mid, 92.0); val fur = Color(0xFFE9853A); val dark = Color(0xFFB85A1B)
    drawOval(Color(0x55497A2A), o - Offset(22 * s, 13 * s) + Offset(0f, 5 * s), Size(44 * s, 30 * s)); drawOval(fur, o - Offset(20 * s, 14 * s), Size(40 * s, 28 * s)); drawArc(dark, 20f, 170f, false, o - Offset(18 * s, 12 * s), Size(36 * s, 25 * s), style = Stroke(5 * s, cap = StrokeCap.Round))
    val h = o + Offset(-9 * s, -5 * s); for (e in listOf(-1, 1)) drawPath(pen.path(listOf("ear", v.c, v.u, b, e)) { moveTo(h.x + e * 9 * s, h.y - 2 * s); lineTo(h.x + e * 8.5f * s, h.y - 14 * s); lineTo(h.x + e * 1.5f * s, h.y - 8 * s); close() }, dark); drawCircle(fur, 10 * s, h); for (i in 0..2) drawLine(dark, o + Offset((4 + 5 * i) * s, -11 * s), o + Offset((5 + 5 * i) * s, -4 * s), 2 * s, StrokeCap.Round)
    if (wet) { for (e in listOf(-1, 1)) { drawCircle(Color.White, 3.6f * s, h + Offset(e * 4f * s, -s)); drawCircle(Hue.ink, 2 * s, h + Offset(e * 4f * s, -s)) }; for (i in 0..3) drawCircle(WATER, 2 * u, o + ray(40.0 + 34 * i) * (27.0 * s)) } else for (e in listOf(-1, 1)) drawArc(Hue.ink, 20f, 140f, false, h + Offset(e * 4f * s - 2.4f * s, -2.6f * s), Size(4.8f * s, 3.6f * s), style = Stroke(1.2f * s, cap = StrokeCap.Round)) }
/** Wet ground: the same ground, darker and cooler, with drops lying on it. */
private fun DrawScope.wet(v: View, from: Double, by: Double, alpha: Float) { val p = ((EDGE - 18) * v.u).toFloat(); val cool = Color(0xFF9FD2F2); drawArc(Color(1 - (1 - cool.red) * alpha, 1 - (1 - cool.green) * alpha, 1 - (1 - cool.blue) * alpha), -from.toFloat(), -by.toFloat(), true, v.c - Offset(p, p), Size(2 * p, 2 * p), blendMode = BlendMode.Multiply)
    for (i in 1..6) { val r = 18.0 * i + 4; val gap = 16 / r * 180 / PI; var d = from + gap * (0.4 + 0.27 * (i % 3)); while (d < from + by - 2) { drawCircle(Color(0x99E8F7FF), (1.1f + (i + d.toInt()) % 2 * 0.5f) * v.u, v.at(d, r)); d += gap } } }
/** Water from one nozzle: it turns from its first edge, and what it has passed stays wet. */
private fun DrawScope.jet(v: View, pen: Pen, from: Int, wide: Int, k: Double, live: Boolean, alpha: Float, most: Int) { val now = wide * k; val shown = min(now, most.toDouble()); wet(v, from.toDouble(), shown, alpha); arm(v, from.toDouble(), EDGE - 18, WATER.copy(alpha = alpha), 2f, from = 14.0); arm(v, from + shown, EDGE - 18, WATER.copy(alpha = alpha), 2f, from = 14.0)
    if (live) { for (i in 0..9) { val r = 20.0 + 11 * i; val wob = 2.2 * sin(i * 2.1 + k * 40); drawCircle(Color.White.copy(alpha = 0.9f), (1.6f + i % 3) * v.u, v.at(from + shown - 1.5 + wob, r)); drawCircle(WATER, (1.2f + i % 2) * v.u, v.at(from + shown - 4 + wob, r + 5)) } }
    if (now >= most && most < wide && k >= 1) for (i in 0..5) drawCircle(WATER, 3 * v.u, v.c + Offset(-(26 + 18 * i) * v.u, (9 + 5 * (i % 2)) * v.u))
    if (k >= 1) label(pen, "$wide°", v.at(from + shown / 2, if (wide < 25) 108.0 else 64.0), 12.5f * v.u, Color(0xFF0B4F9E)) }

/** Level 7: move the edges of two beds until the nozzles can be shared out in exactly one way. */
@Composable
private fun LayOut(stage: Stage, onReady: (Garden) -> Unit) { val (e0, ns) = remember { Gardens.start(stage.rng) }; val e = remember { mutableStateListOf<Int>().apply { addAll(e0) } }; var held by remember { mutableIntStateOf(-1) }; val g = remember(e.toList()) { Gardens.own(e.toList(), ns) }; val easy = Gardens.tooEasy(g); val good = g.ways == 1 && !easy; val buzz = rememberBuzz(); val (pulse, wakes) = rememberPulse(held < 0)
    fun move(i: Int, to: Int) { val x = to.coerceIn((if (i == 0) 0 else e[i - 1]) + 10, (if (i == 3) 180 else e[i + 1]) - 10); if (x != e[i]) { e[i] = x; buzz() } }
    val say = when { held < 0 -> "Your own garden. Pull the edges until the nozzles fit in just 'one' way."; good -> "Just 'one' way to water it. That is a real puzzle."; g.ways == 1 -> "One way, but one nozzle alone fills a bed. Too easy."; g.ways == 0 -> "The beds are ${g.beds[0].wide}° and ${g.beds[1].wide}°. No nozzles make both."; else -> "${g.ways} different ways to water it. Make it harder." }
    Page(say, YARD, line = g.beds.joinToString("   ") { "${it.wide}°" }, pad = { Keys { val i = held; Step("−5", "Move this edge back by 5 degrees", i >= 0) { move(i, e[i] - 5) }; Step("+5", "Move this edge on by 5 degrees", i >= 0) { move(i, e[i] + 5) }; Go("Play it", good) { onReady(g) } } }) {
        fun View.knob(i: Int) = at(e[i].toDouble(), TOKEN)
        Scene("Your garden. The beds go from ${e[0]} to ${e[1]} and from ${e[2]} to ${e[3]}. Nozzles: ${ns.joinToString(", ")}", wakes, tag = "layout", span = ACROSS, tall = EDGE.toFloat() + 158, up = EDGE.toFloat() + 28, onDown = { v, o -> val i = e.indices.minBy { (o - v.knob(it)).getDistance() }; if ((o - v.knob(i)).getDistance() < 30 * v.u) { held = i; true } else false }, onMove = { v, o, _ -> val d = v.deg(o).let { if (it > 270) 0.0 else it }; if (held >= 0) move(held, (d / 5).roundToInt() * 5) },
            over = { v -> for (i in e.indices) Box(Modifier.offset { val h = 24.dp.toPx(); IntOffset((v.knob(i).x - h).roundToInt(), (v.knob(i).y - h).roundToInt()) }.size(48.dp).testTag("edge $i").semantics { contentDescription = "Edge at ${e[i]}"; progressBarRangeInfo = ProgressBarRangeInfo(e[i].toFloat(), 0f..180f); setProgress { held = i; move(i, (it / 5).roundToInt() * 5); true }; onClick { held = i; true } }) }) { v, pen -> yard(v); ground(v, pen, g, 0f, null); tap(v, false)
            for (i in e.indices) { val o = v.knob(i); drawLine(Hue.you, v.at(e[i].toDouble(), EDGE - 4), o, 3 * v.u); drawCircle(Hue.you.copy(alpha = 0.2f), (15 + 4 * pulse()) * v.u, o); drawCircle(if (held == i) Hue.over else Hue.you, 11 * v.u, o); drawCircle(Color.White, 4 * v.u, o) }
            ns.forEachIndexed { i, n -> nozzle(v, pen, Offset(v.w / 2 + (i - (ns.size - 1) / 2f) * 68 * v.u, v.c.y + 66 * v.u), n, false, 0f, 1.2f) } } } }
