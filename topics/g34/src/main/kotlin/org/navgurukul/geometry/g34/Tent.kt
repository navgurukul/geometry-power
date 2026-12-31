package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val CLOTH = Color(0xFFE4572E); private val POLE = Color(0xFF7A4A1C); private val AIRY = Color(0xFF2F7FD6)
/** One question about [body]: how much covers it ([cloth]) or fills it. A blank wants a length or a share; [pick] offers two whole lines instead. */
private class Job(val body: Body, val cloth: Boolean, val ask: String, val line: List<String>, val wants: List<String>, val tray: List<String>, val unit: String, val pick: Pair<String, String>? = null) { val truth: Exact get() = if (cloth) body.coat else body.filling
    /** What the line gives with [length] and [share] in its gaps. A tent has 24 or 36 before the gap; a cone has π × reach, once or twice. */
    fun makes(length: Int, share: Int): Exact = (if (body.sort == Sort.TENT) (if (cloth) Exact.of(4 * body.a) else body.floor) else if (cloth) Exact.PI * body.a else body.floor) * length / share
    private val whole = if (body.sort == Sort.TENT && cloth) 2 else if (cloth) 1 else 3
    /** The other whole line that is offered: for the filling when the cover is wanted, and the other way about. */
    private val other: Exact get() = if (!cloth) body.coat else body.filling
    /** The job as a question, with what each wrong idea would make of it. */
    fun asked(): Q { val wrong: Map<String, Exact> = if (pick != null) mapOf(Bug.SKIN to other) else mapOf(Bug.SLANT to makes(if (cloth) body.h else body.slope, whole)) + if (!cloth && "÷ 2" in tray) mapOf(Bug.HALF to makes(body.h, 2)) else emptyMap()
        return Q(if (cloth) Make.SKIN else if (body.sort.pointed) Make.POINT else Make.UP, if (wants.size > 1) 0.45 else 0.35, truth.show(), wrong.mapValues { it.value.show() }, if (cloth) Task.Wrap(body, 0, thing = body.sort.word, stuff = "cloth", unit = unit) else Task.Fill(body, thing = body.sort.word, unit = unit), if (body.sort.pointed) 2 else 1, truth, wrong) }
    fun given(put: List<String>): String = if (pick != null) (if (put[0] == pick.first) truth else other).show() else makes(put[0].toInt(), put.getOrNull(1)?.takeLast(1)?.toInt() ?: whole).show() }
private const val GAP = "_"
private fun jobs(stage: Stage): List<Job> { val rng = stage.rng; val tent = Body(Sort.TENT, 6, h = 4, slope = 5); val hat = listOf(Body(Sort.CONE, 5, h = 12, slope = 13), Body(Sort.CONE, 6, h = 8, slope = 10)).random(rng); val r = rng.nextInt(3, 5); val tin = Body(Sort.CAN, r, h = rng.nextInt(6, 9)); val box = Body(Sort.BOX, listOf(4, 5, 7).random(rng), 3, rng.nextInt(4, 6)); val ball = Body(Sort.BALL, listOf(4, 5, 6).random(rng)); val a = hat.a
    val half = rng.nextBoolean(); val last = if (half) Job(tin, true, "Paper for a label round this tin. Which line is it?", emptyList(), emptyList(), emptyList(), "cm²", "2 × π × $r × ${tin.h}" to "π × ${r * r} × ${tin.h}") else Job(box, false, "Sand to fill this box. Which line is it?", emptyList(), emptyList(), emptyList(), "cm³", "${box.a} × ${box.b} × ${box.h}" to "2 × (${box.a} + ${box.b}) × ${box.h}")
    return if (stage.depth <= 2) listOf(Job(tent, true, "How much 'cloth' covers the four sides? Tap the length for the gap.", listOf("4 × 6 ×", GAP, "÷ 2"), listOf("5"), listOf("4", "5"), "m²"), Job(tent, false, "And how much 'air' is inside? One length for the gap.", listOf("36 ×", GAP, "÷ 3"), listOf("4"), listOf("4", "5"), "m³"),
        Job(hat, true, "A party hat. How much 'paper' goes round it?", listOf("π × $a ×", GAP), listOf("${hat.slope}"), listOf("${hat.h}", "${hat.slope}"), "cm²"), Job(hat, false, "How much 'rice' would fill the hat?", listOf("π × ${a * a} ×", GAP, "÷ 3"), listOf("${hat.h}"), listOf("${hat.h}", "${hat.slope}"), "cm³"), last)
    else listOf(Job(hat, false, "Rice to fill this paper hat: choose the length, then the share.", listOf("π × ${a * a} ×", GAP, GAP), listOf("${hat.h}", "÷ 3"), listOf("${hat.h}", "${hat.slope}", "÷ 2", "÷ 3"), "cm³"), Job(tent, true, "Cloth for the four sides of a tent. Two gaps again.", listOf("4 × 6 ×", GAP, GAP), listOf("5", "÷ 2"), listOf("4", "5", "÷ 2", "÷ 3"), "m²"),
        Job(ball, true, "Leather to cover this ball. Which line is it?", emptyList(), emptyList(), emptyList(), "cm²", "4 × π × ${ball.a * ball.a}" to "4 × π × ${ball.a * ball.a * ball.a} ÷ 3"), Job(tent, false, "And the air in the tent?", listOf("36 ×", GAP, GAP), listOf("4", "÷ 3"), listOf("4", "5", "÷ 2", "÷ 3"), "m³"), last) }

/** Way 5. Cloth lies along the slope, air stands upright. The learner puts the right length into each line, and the tent shows what a wrong one would make. */
@Composable internal fun TentWay(stage: Stage) { val air = Air.CAMP; val all = remember { jobs(stage) }; var n by remember { mutableIntStateOf(0) }; val j = all[n]; var put by remember(n) { mutableStateOf(List<String?>(j.wants.size) { null }) }; var tried by remember(n) { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val swap = remember(n) { stage.rng.nextBoolean() }; val run = rememberRun(if (tried != null) n to put else null, stage.still, 1300); var slips by remember { mutableIntStateOf(0) }; var crossed by remember { mutableStateOf(false) }; var told by remember { mutableIntStateOf(-1) }; remember(n) { stage.asked(); 0 }
    /** Only the first line that is made for a job says what someone thinks: after that the picture has told them. */
    fun report(right: Boolean) { if (told == n) return; told = n; stage.answered(j.asked(), j.given(put.map { it!! }), right, guess = if (j.wants.size > 1) 0.25 else 0.5, stage = stage.depth) }
    /** Each length or share goes into the gap of its kind, whichever was tapped first. */
    fun drop(c: String) { if (tried == true) return; val i = j.wants.indexOfFirst { it.startsWith("÷") == c.startsWith("÷") }; if (i < 0) return; tried = null; put = put.mapIndexed { q, was -> if (q == i) c else was }; sounds.pop() }
    fun check() { tried = put == j.wants; report(tried == true); if (put[0] != j.wants[0]) crossed = true; if (tried == true) sounds.good() else { sounds.thud(); slips++ } }
    val length = put.firstOrNull()?.toIntOrNull(); val b = j.body
    val say = when { tried == null -> j.ask; tried == true && j.pick != null -> if (j.cloth) "Yes: that line covers it. The other one would 'fill' it." else "Yes: that line fills it. The other one is for its 'four walls'."
        tried == true -> if (j.cloth) "The ${if (b.sort == Sort.TENT) "cloth" else "paper"} lies along the 'slope', ${b.slope} ${j.unit.dropLast(1)}." else "What fills it stands 'upright': ${b.h} ${j.unit.dropLast(1)} tall, and a third for the point."
        j.pick != null -> if (j.cloth) "That line fills it. We only want to 'cover' it." else "That line is for its 'four walls'. We want to fill it."
        length != null && length != j.wants[0].toInt() -> if (j.cloth) "With $length the ${if (b.sort == Sort.TENT) "cloth" else "paper"} stops short of the tip." else "That fills a taller one, $length ${j.unit.dropLast(1)} tall. The slope only leans on it."
        else -> if (j.cloth) "Each side is a 'triangle': half of its box." else "It runs to a 'point': only a third of the straight one." }
    Place(say, air, high = 186, pad = {
        if (j.pick != null) { if (tried == true) { Sum("${j.pick.first} = ${j.truth.show()} ${j.unit}", air); Go(if (n == all.lastIndex) "Keep this" else "Next") { if (n == all.lastIndex) stage.done(Keep.tent(slips, crossed)) else n++ } } else Reach { for ((t, right) in listOf(j.pick.first to true, j.pick.second to false).let { if (swap) it.reversed() else it }) Soft(t, air) { tried = right; put = listOf(t); report(right); if (right) sounds.good() else { sounds.thud(); slips++ } } } }
        else { Gaps(j.line, put, air, if (tried == true) "= ${j.truth.show()} ${j.unit}" else null, tried == false) { if (tried != true) { put = put.map { null }; tried = null } }
            if (tried == true) Go(if (n == all.lastIndex) "Keep this" else "Next") { if (n == all.lastIndex) stage.done(Keep.tent(slips, crossed)) else n++ } else Reach { for (c in j.tray) Chip(c, b, c !in put) { drop(c) }; Go("Try it", put.none { it == null } && tried == null) { check() } } } }) {
        TentScene(j.body, j.cloth, if (j.pick != null) (if (tried == true) null else 0) else length, if (tried == null) 0f else run.value, tried == true, stage, n, air, spots = tried != true && j.pick == null) { drop(it) } } }

/** The line with its gaps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Gaps(line: List<String>, put: List<String?>, air: Air, end: String?, off: Boolean, onClear: () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { var k = 0; val shape = RoundedCornerShape(9.dp)
    for (t in line) if (t == GAP) { val got = put.getOrNull(k); k++; Press(onClear, Modifier.semantics { contentDescription = if (got == null) "gap" else "gap holds $got, tap to empty" }, color = if (got == null) Color(0x66FFFFFF) else if (off) Color(0xFFFFD9CC) else Color(0xFFFFE3A3), shape = shape, border = if (off) Color(0xFFB3361B) else air.ink.copy(alpha = 0.5f), borderWidth = 1.5.dp) { Box(Modifier.heightIn(min = 48.dp).widthIn(min = 54.dp).padding(horizontal = 10.dp), Alignment.Center) { Geo(AnnotatedString(got ?: "?"), style = display(23.sp, air.ink)) } } } else Geo(AnnotatedString(t), style = display(23.sp, air.ink))
    if (end != null) Geo(AnnotatedString(end), style = display(23.sp, air.hot)) }
/** A length to use, with a small picture of how it lies: leaning or upright. */
@Composable private fun Chip(c: String, b: Body, enabled: Boolean, onClick: () -> Unit) { val slope = c == "${b.slope}"; val share = c.startsWith("÷")
    Press(onClick, Modifier.semantics { contentDescription = if (share) c else if (slope) "slope $c" else "upright $c" }, color = if (enabled) Color(0xFFFFF7E2) else Color(0x66FFF7E2), shape = RoundedCornerShape(9.dp), border = POLE, borderWidth = 1.5.dp, enabled = enabled) { Box(Modifier.heightIn(min = 48.dp).padding(start = if (share) 13.dp else 34.dp, end = 13.dp), Alignment.Center) { Geo(AnnotatedString(c), style = display(22.sp, Color(0xFF3B2404))) }
        if (!share) Canvas(Modifier.matchParentSize()) { val u = 1.dp.toPx(); val y = size.height / 2; if (slope) rod(Offset(12 * u, y + 11 * u), Offset(26 * u, y - 10 * u), CLOTH, 3f) else rod(Offset(19 * u, y + 12 * u), Offset(19 * u, y - 12 * u), AIRY, 3f) } } }

/** A tent, hat, tin, box or ball under the sky, with its lengths as rods. [length]: the one that was tried; [p] runs from 0 to 1 as cloth or air goes in. */
@Composable private fun TentScene(b: Body, cloth: Boolean, length: Int?, p: Float, right: Boolean, stage: Stage, step: Int, air: Air, spots: Boolean, onRod: (String) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo(); var turn by remember(step) { mutableDoubleStateOf(if (b.sort.round) 0.0 else 26.0 + stage.rng.nextInt(-6, 8)) }; val awake = rememberAwake(); val time = rememberFrames(awake = awake)
    val ghost = !cloth && b.sort.pointed && !right && length != null && length != b.h; val tall = if (b.sort.pointed) maxOf(b.h, b.slope) else b.tall; val far = if (b.sort.round) b.a.toDouble() else sqrt((b.a * b.a + b.b * b.b).toDouble()) / 2; val see = See(Offset(box.width / 2, box.height * 0.5f), min(box.width * 0.76f / (2 * far), box.height * 0.84f / (tall * 0.94 + far * 0.7)).toFloat(), turn, 20.0, V3(0.0, 0.0, tall / 2.0 - far * 0.1))
    val tip = V3(0.0, 0.0, b.h.toDouble()); val hw = b.a / 2.0; val round = b.sort.round; val foot = if (round) V3(b.a.toDouble(), 0.0, 0.0) else V3(hw, 0.0, 0.0)
    Canvas(Modifier.fillMaxSize().wakes(awake).semantics { contentDescription = "A ${b.sort.word}" + if (b.sort.pointed) ": ${b.h} upright, ${b.slope} along the slope, ${if (round) "${b.a} from the middle to the rim" else "${b.a} along the floor"}." else "." }.finger({ !round }, { _, by -> turn += by.x / u * 0.4 })) { val t = time.value; val ground = see.at(0.0, 0.0, 0.0).y - 10 * u; drawRect(Color(0xFFD9BE82), Offset(0f, ground), size.copy(height = size.height - ground)); drawCircle(Color(0x66FFF6CF), 30 * u, Offset(size.width * 0.86f, 34 * u)); for (i in 0..2) { val x = ((i * 0.41f + t * 0.004f) % 1.2f - 0.1f) * size.width; val y = (22 + 26 * i) * u; for (q in -1..1) drawCircle(Color(0x73FFFFFF), (11 - 3 * q * q) * u, Offset(x + q * 13 * u, y)) }
        shadow(see, V3.O, far * 0.95, Color(0x30402808)); val lay = Lay(); val ink = air.ink
        when (b.sort) {
            Sort.TENT -> { val c = listOf(V3(-hw, -hw, 0.0), V3(hw, -hw, 0.0), V3(hw, hw, 0.0), V3(-hw, hw, 0.0)); flat(see, c, Color(0xFFF7E3B4), pen, POLE.copy(alpha = 0.6f), 1.2f, false)
                if (!cloth && p > 0) { val z = b.h * p.toDouble(); val k = 1 - z / b.h; airTent(see, c, tip, k, pen) }
                val q = if (!cloth) 0.0 else (if (length == null) 1.0 else min(1.0, length / b.slope.toDouble())) * p
                for (i in 0..3) { val a = c[i]; val e = c[(i + 1) % 4]; val nrm = ((e - a) cross (tip - a)).unit; val near = nrm dot see.toward > 0; if (near && q > 0) flat(see, listOf(a, e, e + (tip - e) * q, a + (tip - a) * q), CLOTH, pen, Color(0xFF7D230C), 1.2f) }
                for (i in 0..3) { val hid = i == (0..3).minBy { see.near(c[it]) }; edge(see, c[i], tip, POLE.copy(alpha = if (hid) 0.5f else 1f), if (hid) 2f else 3f, hid) }; for (i in 0..3) edge(see, c[i], c[(i + 1) % 4], POLE, 2f)
                if (ghost && p > 0) { val g = V3(0.0, 0.0, length!!.toDouble()); for (v in c) edge(see, v, g, AIRY.copy(alpha = p), 2f, true) } }
            Sort.CONE -> { val r = b.a.toDouble(); val h = b.h.toDouble(); pen.b.disc(see, lay, 0.0, r); drawPath(pen.b, Color(0xFFF7E3B4)); val q = if (!cloth) 0.0 else (if (length == null) 1.0 else min(1.0, length / b.slope.toDouble())) * p
                if (!cloth && p > 0) { val z = h * p; side(see, lay, 0.0, r, z, r * (1 - z / h), AIRY.copy(alpha = 0.62f), pen); pen.b.disc(see, lay, z, r * (1 - z / h)); drawPath(pen.b, Color(0x99CFE6FF)) }
                if (q > 0) side(see, lay, 0.0, r, h * q, r * (1 - q), CLOTH, pen); pen.a.round(see, lay, 0.0, r, h, 0.0); if (q == 0.0) drawPath(pen.a, Color(0x40FFFFFF)); drawPath(pen.a, POLE, style = Stroke(2.6f * u, join = StrokeJoin.Round)); pen.b.disc(see, lay, 0.0, r); drawPath(pen.b, POLE.copy(alpha = 0.6f), style = Stroke(1.4f * u))
                if (ghost && p > 0) { pen.a.round(see, lay, 0.0, r, length!!.toDouble(), 0.0); drawPath(pen.a, AIRY.copy(alpha = p), style = Stroke(2f * u, pathEffect = DASHED)) } }
            Sort.CAN -> { val r = b.a.toDouble(); val h = b.h.toDouble(); roll(see, V3.O, 2 * PI * r, h, 1.0, pen, 0f); if (p > 0 && !cloth || p > 0 && !right) { side(see, lay, 0.0, r, h * p, r, AIRY.copy(alpha = 0.7f), pen); pen.a.disc(see, lay, h * p, r); drawPath(pen.a, Color(0xFFBFE0FF)) }; if (p > 0 && right) { side(see, lay, 0.0, r, h * p, r, CLOTH, pen) }; pen.a.round(see, lay, 0.0, r, h, r); drawPath(pen.a, POLE, style = Stroke(2.4f * u)); pen.a.disc(see, lay, h, r); drawPath(pen.a, POLE, style = Stroke(2f * u)) }
            Sort.BALL -> { val c = see.at(0.0, 0.0, b.a.toDouble()); val r = b.a * see.k; ball(c, r, if (p > 0 && right) lerpC(Color(0xFFE9EEF2), CLOTH, p) else Color(0xFFE9EEF2)); if (p > 0 && !right) drawCircle(AIRY.copy(alpha = 0.55f), r * 0.93f * p, c); drawCircle(POLE, r, c, style = Stroke(2f * u)); drawLine(ink, c, c + Offset(r, 0f), 2.4f * u); drawCircle(ink, 4 * u, c) }
            else -> { val c = corners(b.a.toDouble(), b.b.toDouble(), b.h.toDouble()).map { V3(it.x - b.a / 2.0, it.y - b.b / 2.0, it.z) }; for ((a, e) in EDGES) edge(see, c[a], c[e], POLE.copy(alpha = 0.45f), 1.6f); if (p > 0) { val z = b.h * p.toDouble(); val top = c.take(4).map { V3(it.x, it.y, z) }; for (i in 0..3) { val a = c[i]; val e = c[(i + 1) % 4]; val w = listOf(a, e, V3(e.x, e.y, z), V3(a.x, a.y, z)); if (((w[1] - w[0]) cross (w[2] - w[0])) dot see.toward > 0) flat(see, w, if (right) Color(0xFFE3B65C) else CLOTH, pen) }; if (right) flat(see, top, Color(0xFFF2CF80), pen) }; val hid = c.indices.minBy { see.near(c[it]) }; for ((a, e) in EDGES) if (a != hid && e != hid) edge(see, c[a], c[e], POLE, 2.6f) } }
        val notes = ArrayList<Note>(); val plate = Color(0xE6FFFBEF)
        if (b.sort.pointed) { drawLine(AIRY, see.at(V3.O), see.at(tip), 2.6f * u, pathEffect = DASHED); square(see, V3.O, see.right.let { V3(it.x, it.y, 0.0) }, V3.Z, far * 0.13, AIRY); val o = V3(foot.x, foot.y, 0.0); val near = if (round) see.right * b.a.toDouble() else listOf(V3(0.0, -hw, 0.0), V3(hw, 0.0, 0.0)).maxBy { see.at(it).x }; drawLine(CLOTH.let { Color(0xFF9E2A0A) }, see.at(near), see.at(tip), 3.4f * u); if (o.len > 0) drawLine(ink, see.at(V3.O), see.at(near), 2f * u, pathEffect = DASHED)
            notes += Note("${b.h}", see.at(tip * 0.42), Offset(-1f, 0f), Color(0xFF0B4F9C), 19, 5f); notes += Note("${b.slope}", (see.at(near) + see.at(tip)) / 2f, Offset(1f, -0.35f), Color(0xFF9E2A0A), 19, 6f); if (round) notes += Note("${b.a}", see.at(near * 0.5), Offset(0f, 1f), ink, 17, 6f) else notes += Note("${b.a}", see.at(V3(0.0, -hw, 0.0)), Offset(-0.3f, 1f), ink, 17, 5f) }
        else if (b.sort == Sort.BALL) notes += Note("${b.a}", see.at(0.0, 0.0, b.a.toDouble()) + Offset(b.a * see.k / 2, 0f), Offset(0f, -1f), ink, 18, 5f)
        else if (b.sort == Sort.CAN) { val r = see.at(b.a.toDouble(), 0.0, b.h.toDouble()); drawLine(ink, see.at(0.0, 0.0, b.h.toDouble()), r, 2.4f * u); notes += Note("${b.a}", (see.at(0.0, 0.0, b.h.toDouble()) + r) / 2f, Offset(0f, -1f), ink, 18, 10f); notes += Note("${b.h}", see.at(b.a.toDouble(), 0.0, b.h / 2.0), Offset(1f, 0f), ink, 18, 5f) }
        else { val x = b.a / 2.0; val y = b.b / 2.0; notes += Note("${b.a}", see.at(0.0, -y, 0.0), Offset(-0.3f, 1f), ink, 18, 6f); notes += Note("${b.b}", see.at(x, 0.0, 0.0), Offset(1f, 0.8f), ink, 18, 6f); notes += Note("${b.h}", see.at(-x, -y, b.h / 2.0), Offset(-1f, 0f), ink, 18, 6f) }
        notes(notes, geo, plate) }
    if (spots) { val near = if (round) see.right * b.a.toDouble() else listOf(V3(0.0, -hw, 0.0), V3(hw, 0.0, 0.0)).maxBy { see.at(it).x }; Spot("the slope rod", (see.at(near) + see.at(tip)) / 2f + Offset(16 * u, 0f)) { onRod("${b.slope}") }; Spot("the upright rod", see.at(tip * 0.42) - Offset(16 * u, 0f)) { onRod("${b.h}") } } }
private fun lerpC(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
/** The air in a tent, from the floor up to where the inside has shrunk to [k]. */
private fun DrawScope.airTent(see: See, c: List<V3>, tip: V3, k: Double, pen: Pen) { fun up(v: V3) = v + (tip - v) * (1 - k)
    for (i in 0..3) { val a = c[i]; val e = c[(i + 1) % 4]; if (((e - a) cross (tip - a)) dot see.toward > 0) flat(see, listOf(a, e, up(e), up(a)), AIRY.copy(alpha = 0.62f), pen) }; if (k > 0.02) flat(see, c.map(::up), Color(0x99CFE6FF), pen, shade = false) }
