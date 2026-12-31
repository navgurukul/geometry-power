package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The question after a repair: one where the wrong rule gives another answer than the truth. */
internal fun check(bug: String, rng: Random, stage: Stage): Q { val family = when (bug) { Bug.HALF, Bug.NO, Bug.SLANT -> Make.POINT; Bug.SKIN, Bug.ADDS, Bug.WIDTH -> Make.UP; else -> Make.WHICH }
    repeat(600) { val q = Make.one(family, rng, stage.world, 0.3); val t = q.task; val fits = bug in q.bugAnswers && q.bugAnswers[bug] != q.answer && q.difficulty < 0.6 && q.kinder == null && (bug != Bug.TALL || t is Task.Which && t.sheet == null); if (fits) return q }
    return when (family) { Make.UP -> if (bug == Bug.WIDTH) Make.fill(Make.UP, 0.3, Task.Fill(Body(Sort.CAN, 3, h = 4), width = true, thing = "tin", unit = "cm³"))!! else Make.sure(family); Make.WHICH -> if (bug == Bug.SHEET) Make.which(Task.Which(Body(Sort.CAN, 1, h = 1), Body(Sort.CAN, 1, h = 1), false, 20 to 30), 0.2) else Make.sure(family); else -> Make.sure(family) } }

/** A wrong idea is not told off: it is built, and it does not hold. Then one question. */
@Composable internal fun Mend(stage: Stage, bug: String) { var q by remember { mutableStateOf<Q?>(null) }; val one = q
    if (one != null) { AskOne(stage, one, false, { p, s -> stage.answered(p, s.given, s.right, s.hints, s.guess, look = s.look, stage = p.stage) }) { stage.done(Keep.mend(bug)) }; return }
    val go = { q = check(bug, stage.rng, stage); stage.asked() }
    when (bug) { Bug.HALF -> Pack(stage, go); Bug.NO -> Round3(stage, go); Bug.SLANT -> Push(stage, go); Bug.SKIN -> Paint(stage, go); Bug.ADDS -> Cubes(stage, go); Bug.SHEET -> RollWay(stage, go)
        Bug.WIDTH -> Across(stage, Vessel(Sort.CAN, 3, 4), Vessel(Sort.CAN, 6, 4), 4, "This tin is 6 'across'. Pour it into a tin whose 'reach' is 6, just as tall.", { "$it in. Still room." }, "It took 'four': across is twice the reach, and that in two directions.", go, "6 across, 4 tall" to "reach 6, 4 tall")
        else -> Across(stage, Vessel(Sort.CAN, 2, 9), Vessel(Sort.CAN, 3, 4), 1, "The tall can is full. Pour it into the short one: will it run over?", { "Not a drop too much." }, "Brim to brim: 2 × 2 × 9 and 3 × 3 × 4 are both '36'.", go) } }

@Composable private fun Across(stage: Stage, from: Vessel, into: Vessel, times: Int, ask: String, during: (Int) -> String, end: String, go: () -> Unit, names: Pair<String, String>? = null) { val jug = remember { Jug(from, into, times) }
    Place(if (jug.rests) end else if (jug.times == 0) ask else during(jug.times), Air.COUNTER, high = 72, pad = { if (jug.rests) Go("One question") { go() } else Go("Tip it", !jug.busy && !jug.over) { jug.tip(stage.still) } }) { PourScene(stage, jug, 0, Air.COUNTER, Modifier.fillMaxSize(), sizes = true, names = names) } }

/** A half? Then two tents should fill the box. Three go in. */
@Composable private fun Pack(stage: Stage, go: () -> Unit) { val air = Air.BENCH; var n by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val runs = List(3) { rememberRun(if (n > it) it else null, stage.still, 800) }; val turn = remember { 26.0 + stage.rng.nextInt(0, 14) }; val size = V3(6.0, 6.0, 4.0); val tip = V3(0.0, 6.0, 4.0)
    val say = when (n) { 0 -> "If a tent were 'half' of its box, two would fill it. Put them in."; 1 -> "One. It stands on the whole floor and is just as tall as the box."; 2 -> "Two are in, and there is still a room left."; else -> "The 'third' one closes it. A tent is a 'third' of its box." }
    val put = { if (n < 3) { n++; sounds.note(260.0 + 90 * n) } }
    Place(say, air, pad = { if (n < 3) Go(if (n == 0) "Put one in" else "One more") { put() } else Go("One question") { go() } }) { val box = constraints.box(); val pen = remember { Pen() }; val c = remember { corners(6.0, 6.0, 4.0) }; val see = remember(box) { fitted(c.map { it * 1.0 }, Rect(box.width * 0.14f, box.height * 0.20f, box.width * 0.86f, box.height * 0.86f), turn, 24.0) }
        Canvas(Modifier.fillMaxSize().testTag("pack").semantics { contentDescription = "A glass box with $n of 3 tents in it." }.fingerFor(n, { n < 3 }, { _, _ -> }, { _, _ -> put() })) { val u = 1.dp.toPx(); val hid = c.indices.minBy { see.near(c[it]) }; for ((a, b) in EDGES) if (a == hid || b == hid) edge(see, c[a], c[b], air.ink.copy(alpha = 0.4f), 1.6f, true)
            // Floor, front and right: the three walls that do not touch the corner where the tips meet.
            val ways = listOf(0, 4, 3); val far = listOf(V3(0.0, 0.0, 3.2), V3(-2.4, -2.4, 2.6), V3(2.6, 0.0, 2.8))
            for (i in (0..2).filter { runs[it].value > 0f }.sortedBy { i -> val w = WALLS[ways[i]]; see.near((c[w[0]] + c[w[2]]) * 0.375 + tip * 0.25) }) { val t = ease(runs[i].value); val off = far[i] * (1.0 - t); val w = WALLS[ways[i]].map { c[it] + off }; val o = tip + off; tent(see, w, o, (w[0] + w[2]) * 0.375 + o * 0.25, OUT[ways[i]], Glass.ROOMS[i], true, i, pen, u, t) }
            for ((a, b) in EDGES) if (a != hid && b != hid) edge(see, c[a], c[b], air.ink.copy(alpha = 0.85f), 2.2f) } } }

/** The whole box? Then nothing fits round the tent. Water does, twice as much as the tent. */
@Composable private fun Round3(stage: Stage, go: () -> Unit) { val air = Air.CAMP; var z by remember { mutableDoubleStateOf(0.0) }; val sounds = LocalSounds.current; val turn = remember { 22.0 + stage.rng.nextInt(0, 16) }; val shown = remember { mutableDoubleStateOf(0.0) }; val awake = rememberAwake(); rememberFrames(awake = awake) { dt -> shown.doubleValue = if (stage.still || abs(shown.doubleValue - z) < 0.01) z else shown.doubleValue + (z - shown.doubleValue) * (1 - exp(-6.0 * dt)) }
    fun round(z: Double): Double { val k = 1 - z / 4; return 36 * z - (48 - 48 * k * k * k) }; val full = z >= 4.0
    val say = if (z == 0.0) "36 × 4 = 144 is the 'whole box'. Is there room round the tent? Pour." else if (!full) "'${round(z).roundToInt()}' so far, and the tent takes less room the higher you go." else "'96' went in round it. So the tent has 144 − 96 = '48': a third."
    Place(say, air, pad = { if (full) Go("One question") { go() } else Go("Pour") { z = min(4.0, z + 1); sounds.note(260.0 + 60 * z) } }) { val box = constraints.box(); val pen = remember { Pen() }; val geo = rememberGeo(); val c = remember { corners(6.0, 6.0, 4.0) }; val see = remember(box) { fitted(c, Rect(box.width * 0.13f, box.height * 0.12f, box.width * 0.87f, box.height * 0.86f), turn, 22.0) }
        Canvas(Modifier.fillMaxSize().testTag("round").wakes(awake).semantics { contentDescription = "A tent in a glass box, water ${tidy(z)} of 4 high." }.fingerFor(full, { !full }, { _, by -> z = (z - by.y / (see.k * cos(22 * Math.PI / 180))).coerceIn(0.0, 4.0) }, { _, tapped -> z = if (tapped) min(4.0, z + 1) else if (z > 3.6) 4.0 else z })) { val w = shown.doubleValue; val hid = c.indices.minBy { see.near(c[it]) }; shadow(see, V3(3.0, 3.0, 0.0), 4.2, Color(0x33402808)); for ((a, b) in EDGES) if (a == hid || b == hid) edge(see, c[a], c[b], air.ink.copy(alpha = 0.4f), 1.6f, true)
            val base = c.take(4); val tip = V3(3.0, 3.0, 4.0); val blue = Glass.WATER; fun up(p: V3) = V3(p.x, p.y, w)
                val back = (0..3).sortedBy { see.near((base[it] + base[(it + 1) % 4]) / 2.0) }
            tent(see, base, tip, V3(3.0, 3.0, 1.0), -V3.Z, Color(0xFFE4572E), true, 0, pen, 1.dp.toPx())
            if (w > 0.01) { for (i in back.drop(2)) flat(see, listOf(base[i], base[(i + 1) % 4], up(base[(i + 1) % 4]), up(base[i])), blue.copy(alpha = 0.50f), pen); pen.c.rewind(); pen.c.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; base.forEachIndexed { i, p -> pen.c.go(see.at(up(p)), i == 0) }; pen.c.close(); if (w < 3.98) { val k = 1 - w / 4; base.forEachIndexed { i, p -> pen.c.go(see.at(V3(3 + (p.x - 3) * k, 3 + (p.y - 3) * k, w)), i == 0) }; pen.c.close() }; drawPath(pen.c, Color(0xB37CC6F7)) }
            for ((a, b) in EDGES) if (a != hid && b != hid) edge(see, c[a], c[b], air.ink, 2.2f)
            notes(listOf(Note("6", see.at(3.0, 0.0, 0.0), Offset(-0.3f, 1f), air.ink, 18, 6f), Note("6", see.at(6.0, 3.0, 0.0), Offset(0.6f, 1f), air.ink, 18, 6f), Note("4", see.at(c[(0..3).maxBy { see.at(c[it]).x }] + V3(0.0, 0.0, 2.0)), Offset(1f, 0f), air.ink, 18, 6f)), geo, Color(0xE6FFFBEF)) } } }

/** The slope? Push the tip sideways: the slopes change, and what is inside does not. */
@Composable private fun Push(stage: Stage, go: () -> Unit) { val air = Air.CAMP; var lean by remember { mutableDoubleStateOf(0.0) }; var most by remember { mutableDoubleStateOf(0.0) }; var low by remember { mutableDoubleStateOf(5.0) }; var high by remember { mutableDoubleStateOf(5.0) }; val sounds = LocalSounds.current; val shown = remember { mutableDoubleStateOf(0.0) }; val awake = rememberAwake(); val time = rememberFrames(awake = awake) { dt -> shown.doubleValue = if (stage.still || abs(shown.doubleValue - lean) < 0.01) lean else shown.doubleValue + (lean - shown.doubleValue) * (1 - exp(-10.0 * dt)) }
    val right = sqrt((3 - lean) * (3 - lean) + 16); val left = sqrt((3 + lean) * (3 + lean) + 16); val done = most >= 3.0
    // The shortest and the longest slope that have been seen.
    fun lean(to: Double) { lean = to.coerceIn(-4.0, 4.0); most = maxOf(most, abs(lean)); for (s in listOf(-1, 1)) { val l = sqrt((3 + s * lean) * (3 + s * lean) + 16); low = minOf(low, l); high = maxOf(high, l) } }
    val say = if (most < 0.5) "Does a longer 'slope' hold more? Push the tip sideways, and see." else if (!done) "The slopes change. Each thin card only slides, so nothing more goes in." else "Slopes from ${tidy(low)} to ${tidy(high)}, and always '48' inside. Only the 'upright' counts."
    Place(say, air, high = 134, pad = { Sum("slopes ${tidy(left)} and ${tidy(right)}, inside 48 m³", air); Reach { Soft("1 m left", air, enabled = lean > -4) { lean((lean - 1).roundToInt().toDouble()) }; Soft("1 m right", air, enabled = lean < 4) { lean((lean + 1).roundToInt().toDouble()); sounds.pop() }; Go("One question", done) { go() } } }) { val box = constraints.box(); val pen = remember { Pen() }; val geo = rememberGeo(); val see = remember(box) { fitted(corners(6.0, 6.0, 4.0).map { it - V3(3.0, 3.0, 0.0) } + listOf(V3(4.0, 0.0, 4.4), V3(-4.0, 0.0, 4.4)), Rect(box.width * 0.10f, box.height * 0.12f, box.width * 0.90f, box.height * 0.84f), 14.0, 20.0) }
        Canvas(Modifier.fillMaxSize().testTag("push").wakes(awake).semantics { contentDescription = "A tent, its tip ${tidy(lean)} m to the right of the middle." }.fingerFor(0, { true }, { _, by -> lean(lean + by.x / (see.k * cos(14 * Math.PI / 180))) }, { _, _ -> lean(lean.roundToInt().toDouble()) })) { val t = if (most < 0.5) time.value else 0f; val u = 1.dp.toPx(); val ground = see.at(0.0, 0.0, 0.0).y - 10 * u; drawRect(Color(0xFFD9BE82), Offset(0f, ground), size.copy(height = size.height - ground)); shadow(see, V3.O, 4.0, Color(0x30402808)); val base = corners(6.0, 6.0, 0.0).take(4).map { it - V3(3.0, 3.0, 0.0) }; val tip = V3(shown.doubleValue, 0.0, 4.0); val foot = V3(shown.doubleValue, 0.0, 0.0)
            tent(see, base, tip, tip * 0.25, -V3.Z, Color(0xFFE4572E), true, 0, pen, u, 0.88f); for (p in base) edge(see, p, tip, Color(0xFF7A4A1C), 2.6f)
            edge(see, foot, tip, Color(0xFF0B4F9C), 2.6f, true); square(see, foot, V3.X, V3.Z, 0.45, Color(0xFF0B4F9C)); for (s in listOf(-1, 1)) edge(see, V3(3.0 * s, 0.0, 0.0), tip, Color(0xFFFFF3C4), 3f)
            val c = see.at(tip); if (most < 0.5) for (s in listOf(-1, 1)) { val e = c + Offset(s * (30 + 3 * sin(t * 3)) * u, 0f); drawLine(air.hot, c + Offset(s * 14 * u, 0f), e, 3.4f * u, StrokeCap.Round); for (w in listOf(-1, 1)) drawLine(air.hot, e, e + Offset(-s * 8 * u, w * 7 * u), 3.4f * u, StrokeCap.Round) }; ball(c, 9 * u, Glass.BRASS)
            notes(listOf(Note("4", see.at(foot + V3(0.0, 0.0, 1.5)), Offset(-1f, 0f), Color(0xFF0B4F9C), 18, 5f), Note(tidy(right), see.at((tip + V3(3.0, 0.0, 0.0)) / 2.0), Offset(1f, -0.3f), air.ink, 17, 8f), Note(tidy(left), see.at((tip + V3(-3.0, 0.0, 0.0)) / 2.0), Offset(-1f, -0.3f), air.ink, 17, 8f), Note("6", see.at(0.0, -3.0, 0.0), Offset(0f, 1f), air.ink, 17, 6f)), geo, Color(0xE6FFFBEF)) } } }

/** A block of centimetre cubes, [z] layers high; the walls with a true [coat] are painted. */
private fun DrawScope.cubes(see: See, w: Int, d: Int, z: Double, color: Color, coat: List<Boolean>?, pen: Pen, line: Color, paint: Color) { val c = corners(w.toDouble(), d.toDouble(), z).map { V3(it.x - w / 2.0, it.y - d / 2.0, it.z) }
    for (i in 0..5) if (OUT[i] dot see.toward > 0) { val f = WALLS[i].map { c[it] }; flat(see, f, if (coat?.get(i) == true) paint else color, pen, line, 2f); val a = f[0]; val x = f[1] - a; val y = f[3] - a; val m = x.len.roundToInt(); val n = y.len
        for (k in 1 until m) edge(see, a + x * (k / m.toDouble()), a + x * (k / m.toDouble()) + y, line, 1f); var k = 1.0; while (k < n - 0.01) { edge(see, a + y * (k / n), a + y * (k / n) + x, line, 1f); k++ } } }

/** Paint it and fill it: two jobs, two counts. */
@Composable private fun Paint(stage: Stage, go: () -> Unit) { val air = Air.TABLE; var faces by remember { mutableIntStateOf(0) }; var layers by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val order = listOf(4, 3, 1, 5, 2, 0); val areas = listOf(24, 24, 12, 12, 18, 18); val skin = order.take(faces).sumOf { areas[it] }; val turn = remember { 24.0 + stage.rng.nextInt(0, 14) }; val both = faces == 6 && layers == 3
    val say = if (faces == 0 && layers == 0) "One box, 6 by 4 by 3, and two jobs. Paint its walls, and fill it with cubes." else if (!both) (if (faces == 6) "That is its 'skin'. Now fill it, layer by layer." else if (layers == 3) "That is what it 'holds'. Now paint every wall, the hidden ones too." else "The 'skin' counts squares, the 'filling' counts cubes.") else "Skin '108' squares, filling '72' cubes. Two jobs, two numbers."
    Place(say, air, high = 134, pad = { Sum("skin $skin cm², filling ${24 * layers} cm³", air); Reach { if (faces < 6) Soft("Paint a wall", air) { faces++; sounds.pop() }; if (layers < 3) Soft("Add a layer", air) { layers++; sounds.note(260.0 + 70 * layers) }; if (both) Go("One question") { go() } } }) { val box = constraints.box(); val pen = remember { Pen() }; val c = corners(6.0, 4.0, 3.0).map { V3(it.x - 3, it.y - 2, it.z) }; val pull = V3(0.0, 0.0, 0.0)
        val up = remember(box) { fitted(c, Rect(box.width * 0.12f, box.height * 0.05f, box.width * 0.88f, box.height * 0.47f), turn, 28.0) }; val low = remember(box) { fitted(c, Rect(box.width * 0.12f, box.height * 0.54f, box.width * 0.88f, box.height * 0.96f), turn, 28.0) }
        Canvas(Modifier.fillMaxSize().testTag("paint").semantics { contentDescription = "$faces of 6 walls painted. $layers of 3 layers filled." }.fingerFor(faces to layers, { true }, { _, _ -> }, { at, _ -> if (at.y < box.height / 2) { if (faces < 6) { faces++; sounds.pop() } } else if (layers < 3) { layers++; sounds.note(260.0 + 70 * layers) } })) { val ink = air.ink; val coat = List(6) { i -> i in order.take(faces) }; for (i in 0..5) if (OUT[i] dot up.toward <= 0) flat(up, WALLS[i].map { c[it] }, if (coat[i]) Color(0xFFE0409A).copy(alpha = 0.55f) else Color(0x1AFFFFFF), pen, ink.copy(alpha = 0.35f), 1.2f)
            for (i in 0..5) if (OUT[i] dot up.toward > 0) flat(up, WALLS[i].map { c[it] + pull }, if (coat[i]) Color(0xFFE0409A).copy(alpha = 0.90f) else Color(0x40FFFFFF), pen, ink, 2f)
            for (i in 0..5) if (OUT[i] dot low.toward <= 0) flat(low, WALLS[i].map { c[it] }, Color(0x1AFFFFFF), pen, ink.copy(alpha = 0.35f), 1.2f); if (layers > 0) cubes(low, 6, 4, layers.toDouble(), Color(0xFFF58A1F), null, pen, Color(0x8C4A2300), Color.White); for ((a, b) in EDGES) if (a != c.indices.minBy { low.near(c[it]) } && b != c.indices.minBy { low.near(c[it]) }) edge(low, c[a], c[b], ink, 2f) } } }

/** Adding lengths? One centimetre more brings not one cube but a whole layer. */
@Composable private fun Cubes(stage: Stage, go: () -> Unit) { val air = Air.TABLE; var h by remember { mutableDoubleStateOf(1.0) }; val sounds = LocalSounds.current; val turn = remember { 24.0 + stage.rng.nextInt(0, 14) }; val n = h.roundToInt(); val shown = remember { mutableDoubleStateOf(1.0) }; val awake = rememberAwake(); val time = rememberFrames(awake = awake) { dt -> shown.doubleValue = if (stage.still || abs(shown.doubleValue - h) < 0.01) h else shown.doubleValue + (h - shown.doubleValue) * (1 - exp(-10.0 * dt)) }
    val say = if (n == 1) "Added up, 4 + 3 + 1 is 8. Make it 1 cm taller: does just 'one' more cube go in?" else if (n < 4) "A 'whole layer' came: 4 × 3 = 12 cubes." else "4 + 3 + 4 is 11, but '48' cubes are in it: 4 layers of 12."
    Place(say, air, high = 134, pad = { Sum(if (n == 1) "12 cubes" else List(n) { "12" }.joinToString(" + ") + " = ${12 * n}", air); Reach { if (n < 4) Soft("1 cm taller", air) { h = min(4.0, n + 1.0); sounds.note(260.0 + 60 * h) }; Go("One question", n >= 4) { go() } } }) { val box = constraints.box(); val pen = remember { Pen() }; val see = remember(box) { fitted(corners(4.0, 3.0, 4.0).map { V3(it.x - 2, it.y - 1.5, it.z) }, Rect(box.width * 0.15f, box.height * 0.12f, box.width * 0.85f, box.height * 0.92f), turn, 26.0) }
        Canvas(Modifier.fillMaxSize().testTag("cubes").wakes(awake).semantics { contentDescription = "A block 4 by 3, $n layers of cubes." }.fingerFor(n >= 4, { n < 4 }, { _, by -> val was = h.roundToInt(); h = (h - by.y / (see.k * cos(26 * Math.PI / 180))).coerceIn(1.0, 4.0); if (h.roundToInt() != was) sounds.note(260.0 + 60 * h) }, { _, tapped -> h = if (tapped) min(4.0, n + 1.0) else h.roundToInt().toDouble() })) { val t = if (n < 4) time.value else 0f; val u = 1.dp.toPx(); shadow(see, V3.O, 2.6, Color(0x33402808)); cubes(see, 4, 3, shown.doubleValue, Color(0xFFF58A1F), null, pen, Color(0x8C4A2300), Color.White)
            if (n < 4) { val c = see.at(0.0, 0.0, shown.doubleValue); val e = c - Offset(0f, (34 + 3 * sin(t * 3)) * u); drawLine(air.hot, c, e, 3.4f * u, StrokeCap.Round); for (w in listOf(-1, 1)) drawLine(air.hot, e, e + Offset(w * 8 * u, 9 * u), 3.4f * u, StrokeCap.Round) } } } }
