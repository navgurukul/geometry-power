package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A wrong rule is followed to the letter until the thing itself objects. Then a fresh question, in words. */
@Composable internal fun Mend(stage: Stage, bug: String) { var asks by remember(bug) { mutableStateOf(false) }; val light = when (bug) { Bug.BOXES -> Light.SOIL; Bug.CUBE -> Light.KRAFT; Bug.COUNT -> Light.STRAW; Bug.BACK, Bug.STRONG -> Light.WALL; else -> Light.DAWN }
    val quest = remember(bug) { Make.without(bug, stage.rng, stage.world) }; LaunchedEffect(bug) { stage.asked() }
    if (asks) { AskView(stage, quest, light) { stage.done(kept(bug)) }; return }; val go = { asks = true }
    when (bug) { Bug.DOUBLE -> TwoBags(stage, light, go); Bug.SQUARE -> FromTheFront(stage, light, go); Bug.COUNT -> SixSheets(stage, light, go); Bug.EDGE -> NineGarlands(stage, light, go); Bug.BOXES -> AnyShape(stage, light, go); Bug.BACK -> EightTimes(stage, light, go); Bug.STRONG -> ShareOut(stage, light, go); else -> Peel(stage, light, go) } }
private fun kept(bug: String) = when (bug) {
    Bug.DOUBLE -> Keepsake("Twice the clay is enough for 'one' pull. Twice as tall, in the same shape, takes three: double, double, double.", "2 × 2 × 2 = 8", "With 2 bags it came out pinched"); Bug.SQUARE -> Keepsake("It may look right from the side and still be thin. A solid grows 'three' ways, so look from the front too.", "2 × 2 × 2 = 8", "4 bags fitted the chalk, but only from the side")
    Bug.COUNT -> Keepsake("Two ways means 'times, and times again', not 2 lots of 3.", "3 × 3 = 9, not 3 + 3 = 6", "6 sheets left three places bare"); Bug.EDGE -> Keepsake("A garland is a line. It only gets longer: 3 times as tall, '3 times' the garland.", "k", "9 garlands lay on the floor")
    Bug.BOXES -> Keepsake("The rule is for 'every' shape, not only squares: 3 times as wide is 9 times the ground.", "3 × 3 = 9", "I pushed a square into a leaf, and it stayed 9"); Bug.BACK -> Keepsake("8 times the clay is only 'twice' as tall. Ask which number goes in three times.", "2 × 2 × 2 = 8", "8 times as tall would take 512 bags")
    Bug.STRONG -> Keepsake("The clay grows three ways and the feet two, so each tile carries 'k times' as much.", "27 ÷ 9 = 3", "27 bags shared out on 9 tiles"); else -> Keepsake("Count only the ways that 'grow'. A sheet twice as long and wide, just as thick, is 4 sheets.", "2 × 2 = 4", "I peeled off the layer that was never there") }

// ---- twice the clay: make it twice as tall with 2 bags

/** Clay is what you have. A pull uses it up; for another pull there must be as much again. */
@Composable private fun TwoBags(stage: Stage, light: Light, end: () -> Unit) { val potter = rememberPotter(2.0, stage.still, turn = 26.0); val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); var have by remember { mutableIntStateOf(2) }; val used = potter.pull.clay; val free = have / used
    val done = potter.done && !potter.busy; val stuck = !done && free < 1.02; LaunchedEffect(done) { if (done) sounds.good() }
    fun most(w: Potter.Way) = min(2.0, potter.of(w).v * free)
    fun pull(w: Potter.Way) { val m = most(w); if (potter.of(w).v >= 1.98 || m < potter.of(w).v + 0.02) { if (potter.of(w).v >= 1.98) potter.of(w).go(1.0, 500) } else { buzz(); potter.of(w).go(m, 700) } }
    val name = if (potter.up.v < 1.98) "tall" else if (potter.long.v < 1.98) "long" else "wide"
    val say = if (done) "'8 bags': the clay doubled three times, once for each pull." else if (stuck && have == 2) (if (potter.up.v > 1.9) "Twice as tall, but 'pinched'. And all the clay is gone." else "All the clay is gone, and it is not even twice as tall.") else if (stuck) "Better, but it is not 'twice as $name' yet, and the clay is gone." else if (have == 2) "Say twice as tall takes twice the clay. Here are '2 bags': pull it up." else "Now there is clay for one more pull. Is it 'the same shape' yet?"
    Place(say, light, high = 128, pad = { if (done) Go("Now without a picture", light) { end() } else { Reach { for ((w, n) in listOf(Potter.Way.UP to "Up", Potter.Way.LONG to "Long", Potter.Way.WIDE to "Wide")) Pick(n, light, on = potter.of(w).v > 1.9, enabled = !potter.busy) { pull(w) } }; Pick("Fetch as much again", light, enabled = stuck && have < 8 && !potter.busy) { have *= 2; sounds.pop() } } }) { area ->
        val g = remember(area, dp) { Ground(area, 2.0, dp, bench = 0.34f) }; val hands = remember(g) { Hands35(potter, { Potter.Way.entries }, { true }, most = { potter.held?.let { min(2.0, potter.of(it).v * (have / potter.pull.clay)) } ?: 2.0 }, see = { g.look(g.bigAt, potter) }, dp = dp) { buzz() } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "An elephant ${soft(potter.up.v)} times as tall, ${soft(potter.long.v)} times as long and ${soft(potter.wide.v)} times as wide. ${soft(used)} of $have bags are used."; shown = Seen(if (done) "DONE" else if (stuck) "STUCK" else "PULL", potter.pull, have) }.fingerFor(done, { !done && hands.down(it) }, { _, by -> hands.move(by) }, { _, _ -> potter.held?.let { w -> hands.free(w) } })) {
            val see = g.look(g.bigAt, potter); with(bench) { room(g.floor, light, top = g.floor - 2.2f * g.u); stands(g.look(g.small, potter), Pull(), 1.0, dressed = true); stands(see, potter.pull, 2.0, dressed = done) }
            if (!done && !potter.busy) for (w in Potter.Way.entries) if (Knobs.shows(w, see)) knob(Knobs.at(w, see, potter.pull, dp), Knobs.way(w, see), potter.held == w)
            // What there is, in a row; what is in the elephant is dark.
            val low = size.height - g.floor; val b = min(low * 0.34f, size.width / 11.6f); val x0 = (size.width - (have - 1) * b * 1.28f) / 2; for (i in 0 until have) bench.brush.bag(this, Look3(-24.0, 20.0, Offset(x0 + i * b * 1.28f, g.floor + low * 0.58f), b), -0.5f, -0.5f, 0f, dye = if (i < used - 0.02) Dye.WET else Dye.BAG); geo(set, if (done) "2 × 2 × 2 = 8" else "${soft(used)} of $have bags used", Offset(size.width / 2, g.floor + low * 0.84f), display(19.sp, light.high)) }
        for (w in Potter.Way.entries) if (!done) { val see = g.look(g.bigAt, potter); if (Knobs.shows(w, see)) Knob("knob ${w.name.lowercase()}", "Pull it ${if (w == Potter.Way.UP) "up" else if (w == Potter.Way.LONG) "long" else "wide"}", Knobs.at(w, see, potter.pull, dp)) { pull(w) } } } }

// ---- four bags: it fits from the side; now from the front

@Composable private fun FromTheFront(stage: Stage, light: Light, end: () -> Unit) { val potter = rememberPotter(2.0, stage.still, start = Pull(2.0, 2.0, 1.0)); val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); val face = 84.0; val front = potter.turn.v > 70; val done = potter.done && !potter.busy; val pen = remember { Path() }; var size0 by remember { mutableStateOf(0f) }; LaunchedEffect(done) { if (done) sounds.good() }
    val say = if (done) "Now it fits from the front too, and it took '8 bags', not 4." else if (!front) "Say 4 bags are enough: it fits the chalk. Drag to turn it 'to the front'." else if (potter.wide.v < 1.02) "From the front the chalk is 'half empty'. Pull its side out." else "On, until it fills the 'chalk'."
    Place(say, light, high = 84, pad = { if (done) Go("Now without a picture", light) { end() } else if (!front) Pick("Turn it", light, enabled = !potter.turn.busy) { potter.turn.go(face, 1000) } else Pick("Twice as wide", light, enabled = !potter.wide.busy) { buzz(); potter.wide.go(2.0, 700) } }) { area ->
        val g = remember(area, dp) { Ground(area, 2.0, dp, bench = 0.36f) }; fun knobAt() = g.bigAt + Offset(-(0.265f * potter.wide.v.toFloat()) * g.u - 16 * dp, -1.24f * g.u)
            var pulls by remember { mutableStateOf(false) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "An elephant twice as tall and long, ${soft(potter.wide.v)} times as wide, seen ${if (front) "from the front" else "from the side"}"; shown = Seen(if (done) "DONE" else if (front) "FRONT" else "SIDE", potter.pull, knobAt()) }.fingerFor(done to front, { o -> if (done) false else if (front) { pulls = (o - knobAt()).getDistance() < 44 * dp; pulls } else { potter.turn.set(potter.turn.v); true } },
            { _, by -> if (pulls) potter.wide.set(magnet((potter.wide.v - by.x / (0.265f * g.u)).coerceIn(1.0, 2.0), 0.05)) else if (!front) potter.turn.set((potter.turn.v + abs(by.x) / dp * 0.7).coerceIn(0.0, face)) }, { _, _ -> if (pulls) { pulls = false; if (potter.wide.v > 1.9) potter.wide.go(2.0, 120) } else if (potter.turn.v > 40) potter.turn.go(face, 300) })) {
            if (size0 != g.u) { size0 = g.u; pen.rewind(); pen.addPath(Figures.outline(Figures.ELEPHANT, g.u * 2, front = true)) }; val flat = min(1.0, potter.turn.v / 26); val see = Look3(potter.turn.v, 3.0 * flat, g.bigAt, g.u)
            with(bench) { room(g.floor, light, top = g.floor - 2.2f * g.u); chalk(g.bigAt, g.u, 2.0, (1 - flat).toFloat()); stands(Look3(potter.turn.v, 3.0 * flat, g.small, g.u), Pull(), 1.0, dressed = true); if (front) translate(g.bigAt.x, g.bigAt.y) { drawPath(pen, light.ink.copy(alpha = 0.10f)); drawPath(pen, light.ink.copy(alpha = 0.75f), style = Stroke(2.4f * dp, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7 * dp, 5 * dp)))) }; stands(see, potter.pull, 2.0, dressed = done) }
            if (front && !done && !potter.wide.busy) knob(knobAt(), Offset(1f, 0f), pulls); val low = size.height - g.floor; bench.brush.bags(this, g.bags, potter.pull); geo(set, if (done) "2 × 2 × 2 = 8 bags" else "2 × 2${if (potter.wide.v > 1.01) " × ${soft(potter.wide.v)}" else ""} = ${soft(potter.pull.clay)} bags", Offset((g.bags.at.x + g.bag * 1.6f + size.width) / 2, g.floor + low * 0.5f), display(22.sp, light.high)) }
        if (front && !done) Knob("knob wide", "Pull its side out", knobAt()) { potter.wide.go(2.0, 700) } } }

// ---- six sheets on a back that is three by three

@Composable private fun SixSheets(stage: Stage, light: Light, end: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); val laid = remember { mutableStateListOf<Int>() }; var more by remember { mutableStateOf(false) }; val pop = rememberEase(1.0, stage.still); val most = if (more) 9 else 6; val done = laid.size == 9
    fun lay(i: Int) { if (i in laid || laid.size >= most) return; laid += i; buzz(); pop.set(0.0); pop.go(1.0, 260); if (laid.size == 9) sounds.good() else sounds.pop() }
    val say = if (done) "3 along and 3 across: '3 × 3 = 9'. Not 3 and 3." else if (laid.isEmpty()) "This back is '3 times' as long and wide. Say it takes '6 sheets': lay them." else if (laid.size < 6) "'${6 - laid.size} more' to lay. Tap a bare place." else if (!more) "That was all 6. '3 places' are still bare!" else "Fill what is 'bare'."
    Place(say, light, high = 84, lines = 2, pad = { if (done) Go("Now without a picture", light) { end() } else if (laid.size == 6 && !more) Go("Fetch 3 more", light) { more = true; sounds.pop() } else Pick("Lay one", light) { (0..8).firstOrNull { it !in laid }?.let(::lay) } }) { area ->
        val s = min(area.width * 0.80f, area.height - 100 * dp) / 3; val o = Offset((area.width - 3 * s) / 2, 14 * dp + s * 0.06f)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A big clay back, 3 by 3, seen from above. ${laid.size} sheets lie on it."; shown = Seen(if (done) "DONE" else "LAY", laid.size, o to s) }.fingerFor(Unit, { p -> val i = floor((p.x - o.x) / s).toInt(); val j = floor((p.y - o.y) / s).toInt(); if (i in 0..2 && j in 0..2) lay(j * 3 + i); true }, { p, _ -> val i = floor((p.x - o.x) / s).toInt(); val j = floor((p.y - o.y) / s).toInt(); if (i in 0..2 && j in 0..2 && laid.size < most) lay(j * 3 + i) })) {
            val r = 26 * dp; drawRoundRect(Color(0x33000000), o + Offset(-10 * dp, -4 * dp), Size(3 * s + 20 * dp, 3 * s + 20 * dp), CornerRadius(r)); drawRoundRect(Color(0xFFD9733F), o - Offset(10 * dp, 10 * dp), Size(3 * s + 20 * dp, 3 * s + 20 * dp), CornerRadius(r)); drawRoundRect(Color(0x26FFFFFF), o - Offset(4 * dp, 4 * dp), Size(3 * s + 8 * dp, s * 0.5f), CornerRadius(r))
            for (i in 0..8) { val c = o + Offset(s * (i % 3 + 0.5f), s * (i / 3 + 0.5f)); if (i !in laid) drawRoundRect(Color(0x66FFF1DA), c - Offset(s * 0.46f, s * 0.46f), Size(s * 0.92f, s * 0.92f), CornerRadius(6 * dp), style = Stroke(1.8f * dp)) else sheet(c, s * 0.95f * (if (i == laid.last()) 1.25f - 0.25f * pop.v.toFloat() else 1f), (i * 37 % 5 - 2) * 0.7f, dp) }
            // The sheets still in hand, and the small back they were meant for.
            val y = (o.y + 3 * s + size.height) / 2 + 2 * dp; val left = most - laid.size; val m = min(32 * dp, s * 0.4f); for (i in 0 until left) sheet(Offset(size.width * 0.11f + m * 0.7f + i * m * 0.62f, y), m, i * 3f - 6f, dp); val line = if (done) "3 × 3 = 9" else "${laid.size} ${if (laid.size == 1) "sheet" else "sheets"}"; geo(set, line, Offset(size.width * 0.72f, y), display(27.sp, light.hot)) } } }
private fun DrawScope.sheet(c: Offset, s: Float, turn: Float, dp: Float) = rotate(turn, c) { val a = c - Offset(s / 2, s / 2); drawRect(Color(0x22000000), a + Offset(1.5f * dp, 2.5f * dp), Size(s, s)); drawRect(Color(0xFFF6BC3A), a, Size(s, s)); drawRect(Color(0xFFFFE08A), a + Offset(s * 0.08f, s * 0.08f), Size(s * 0.84f, s * 0.84f), style = Stroke(1.4f * dp)); drawLine(Color(0x59FFFFFF), a + Offset(s * 0.18f, s * 0.62f), a + Offset(s * 0.62f, s * 0.18f), 3 * dp, StrokeCap.Round) }

// ---- nine garlands on a neck three times as far round

@Composable private fun NineGarlands(stage: Stage, light: Light, end: () -> Unit) { val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); var hung by remember { mutableIntStateOf(0) }; val drop = rememberEase(1.0, stage.still); var takes by remember { mutableIntStateOf(9) }; val done = hung == 9 && takes == 3
    fun hang() { if (hung >= 9 || drop.busy) return; hung++; buzz(); drop.set(0.0); drop.go(1.0, 380) { if (hung == 3) sounds.good() else if (hung > 3) sounds.thud() else sounds.pop() } }
    /** What is left to do, one after the other, for those who have seen enough. */
    fun hangAll() { if (hung >= 9 || drop.busy) return; hung++; drop.set(0.0); drop.go(1.0, 170) { sounds.thud(); hangAll() } }
    fun clear() { if (takes <= 3 || drop.busy) return; takes--; sounds.pop(); drop.set(0.6); drop.go(1.0, 130) { if (takes == 3) sounds.good() else clear() } }
    val say = when { hung == 0 -> "3 times as tall: say the garland grows 9 times. 'Hang' small ones on it, end to end."; hung < 3 -> "'$hung' of them so far. It does not go round yet."; hung == 3 -> "It goes right round with '3'. But we said 9."; hung < 9 -> "'$hung'. The rest has nowhere to go but the floor."; !done -> "Take off what lies 'on the floor'."; else -> "'3' is right. A garland is a line: it only gets longer, one way." }
    Place(say, light, high = 84, pad = { if (done) Go("Now without a picture", light) { end() } else if (hung < 9) Reach { Pick("Hang one", light, enabled = !drop.busy) { hang() }; if (hung >= 3) Pick("Hang the rest", light, enabled = !drop.busy) { hangAll() } } else Reach { Pick("Take one off", light, enabled = !drop.busy) { takes--; sounds.pop(); if (takes == 3) sounds.good() }; Pick("Clear the floor", light, enabled = !drop.busy) { clear() } } }) { area ->
        val g = remember(area, dp) { Ground(area, 3.0, dp, bench = 0.24f) }; val now = if (hung == 9) takes else hung
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "An elephant 3 times as tall with $now small garlands on it, end to end"; shown = Seen(if (done) "DONE" else "HANG", now) }.fingerFor(Unit, { !done }, { _, _ -> }, { _, tapped -> if (tapped) { if (hung < 9) hang() else if (takes > 3 && !drop.busy) { takes--; sounds.pop(); if (takes == 3) sounds.good() } } })) {
            val see = Look3(24.0, 10.0, g.bigAt, g.u); val b = Figures.ELEPHANT; val small = Look3(24.0, 10.0, g.small, g.u); val len = now - 1 + drop.v.toFloat()
            with(bench) { room(g.floor, light, top = g.floor - 3.2f * g.u); stands(small, Pull(), 1.0, dressed = true); wheel(see, 1.98f * g.u, false) }; bench.brush.beast(this, b, see, Pull.all(3.0)); if (now > 0) bench.brush.chain(this, b, see, 3.0, min(3f, len) / 3f, 3.6f * dp)
            if (len > 3f) { // Everything after the third slides down and heaps up before its feet, flower by flower.
                val f = see.at(0.62, -0.62, 0.0) + Offset(0f, 8 * dp); val r = 4.0f * dp; val n = ((len - 3) * 34).toInt(); val neck = see.at(1.02, -0.36, 1.22); for (i in 0..13) { val t = i / 13f; drawCircle(if (i % 2 == 0) Color(0xFFFFA928) else Color(0xFFF2542D), r, Offset(neck.x + (f.x - neck.x) * t + 5 * dp * sin(t * 6), neck.y + (f.y - neck.y) * t)) }
                for (i in 0 until n) { val a = i * 0.31f; val w = (30 + 21 * sin(i * 0.071f)) * dp; val o = f + Offset(w * cos(a), -i * 0.085f * dp + w * 0.26f * sin(a)); drawCircle(if (i % 2 == 0) Color(0xFFFFA928) else Color(0xFFF2542D), r, o); drawCircle(Color(0x40FFFFFF), r * 0.4f, o - Offset(r * 0.3f, r * 0.3f)) } }
            geo(set, "$now ${if (now == 1) "garland" else "garlands"}", Offset(size.width / 2, (g.floor + size.height) / 2 + 8 * dp), display(22.sp, light.high)) } } }

// ---- a square pushed into a leaf: nine all the way

@Composable private fun AnyShape(stage: Stage, light: Light, end: () -> Unit) { val set = rememberGeo(); val dp = dp(1); val art = remember(dp) { Draw35(dp) }; val buzz = rememberBuzz(); val sounds = LocalSounds.current; var t by remember { mutableDoubleStateOf(0.0) }; var low by remember { mutableDoubleStateOf(0.0) }; var high by remember { mutableDoubleStateOf(0.0) }; val glide = rememberEase(0.0, stage.still); val seen = high > 0.95; LaunchedEffect(seen) { if (seen) sounds.good() }
    fun to(v: Double) { t = v.coerceIn(0.0, 1.0); low = min(low, t); high = max(high, t) }
    val at = if (glide.busy) glide.v else t; val ps = remember(Math.round(at * 100)) { Morph.at(at) }; val a = area(ps) / Morph.WHOLE * 16; val grows = remember(ps) { listOf(1, 3).map { Morph.squares(ps, it) } }
    val say = if (seen) "A square, a leaf, and all between: '9 times' the ground every time." else if (at < 0.03) "A square 3 times as wide has 9 times the ground. Now 'push' it into a leaf." else "Is there a shape on the way where it is 'not 9'?"
    Place(say, light, high = 84, pad = { if (seen && !glide.busy) Go("Now without a picture", light) { end() } else Pick("Push it", light, enabled = !glide.busy) { val next = min(1.0, floor(t * 4 + 1.01) / 4); glide.set(t); glide.go(next, 700) { to(next) }; if (stage.still) to(next) } }) { area ->
        val u = min(area.width * 0.90f / 3.15f, (area.height - 100 * dp) / 4.2f); val bar = area.height - 26 * dp; val x0 = area.width * 0.12f; val x1 = area.width * 0.88f; val c1 = Offset(area.width * 0.05f + 0.52f * u, 12 * dp + 0.5f * u); val c2 = Offset(area.width / 2, 12 * dp + 1.14f * u + 1.5f * u); var held by remember { mutableStateOf(false) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two flower beds of one shape, one 3 times as wide: ${Morph.says(a)} squares"; shown = Seen(if (seen) "DONE" else "PUSH", t, Offset(x0, bar) to Offset(x1, bar)) }.fingerFor(Unit, { o -> held = !glide.busy && o.y > bar - 40 * dp; held }, { _, by -> val was = t; to(t + by.x / (x1 - x0)); if (floor(was * 5) != floor(t * 5)) buzz() }, { _, _ -> held = false })) {
            with(art) { for (i in 0..30) drawCircle(Color(0x1AFFFFFF), (1.5f + i % 3) * dp, Offset(size.width * ((i * 53 % 97) / 97f), size.height * ((i * 31 % 89) / 89f)))
                for ((c, k) in listOf(c1 to 1f, c2 to 3f)) { poly(ps, c, u * k, Color(0xFF6B4252), Color(0xFFFFF4EC), 3.4f); path.rewind(); for (p in grows[if (k == 1f) 0 else 1]) { val x = (p.x * u / 4).toFloat(); val y = (p.y * u / 4).toFloat(); path.moveTo(c.x + x, c.y - y + 2.5f * dp); path.lineTo(c.x + x, c.y - y - 2.5f * dp); path.moveTo(c.x + x - 3 * dp, c.y - y - 4 * dp); path.lineTo(c.x + x, c.y - y - 1 * dp); path.lineTo(c.x + x + 3 * dp, c.y - y - 4 * dp) }; drawPath(path, Color(0xFFB9EE6B), style = Stroke(1.5f * dp, cap = StrokeCap.Round)) }
                val mx = (c1.x + 0.5f * u + size.width) / 2; geo(set, "9 times", Offset(mx, c1.y - 13 * dp), display(27.sp, light.hot)); geo(set, Morph.says(a), Offset(mx, c1.y + 16 * dp), sans(16.sp, light.ink)); drawLine(Color(0x4DFFF4EC), Offset(x0, bar), Offset(x1, bar), 6 * dp, StrokeCap.Round); val k = Offset(x0 + (x1 - x0) * at.toFloat(), bar); knob(k, Offset(1f, 0f), held) } } } }
/** Every shape from a square to a leaf, as how far the edge lies in each direction. */
internal object Morph { private const val N = 72; private fun reach(ps: List<P>) = DoubleArray(N) { i -> val a = 2 * PI * i / N; val d = P(cos(a), sin(a)); var best = 0.5; for (j in ps.indices) { val p = ps[j]; val e = ps[(j + 1) % ps.size] - p; val den = d.x * e.y - d.y * e.x; if (abs(den) < 1e-12) continue; val t = (p.x * e.y - p.y * e.x) / den; val s = (p.x * d.y - p.y * d.x) / den; if (t > 0 && s in -1e-9..1.0 + 1e-9) best = t }; best }
    private val SQUARE = reach(listOf(P(-0.5, -0.5), P(0.5, -0.5), P(0.5, 0.5), P(-0.5, 0.5))); private val LEAF = reach(Flat.LEAF)
    /** The middles of the quarter-wide squares inside a shape that is [k] times as wide. */
    fun squares(ps: List<P>, k: Int): List<P> { val n = 4 * k; val out = ArrayList<P>(); for (i in -n until n) for (j in -n until n) { val x = i + 0.5; val y = j + 0.5; if (org.navgurukul.geometry.core.geo.holds(ps, P(x / (4 * k), y / (4 * k)))) out += P(x, y) }; return out }
    val WHOLE by lazy { area(at(0.0)) }
    /** Both beds in squares, rounded once, so that what is read is 9 times as well. */
    fun says(a: Double): String { val tenths = Math.round(a * 10); fun show(n: Long): String { return if (n % 10 == 0L) "${n / 10}" else "${n / 10}.${n % 10}" }
        return (if (abs(a - 16) < 1e-6) "" else "about ") + "${show(tenths)} and ${show(tenths * 9)}" }
    fun at(t: Double) = List(N) { i -> val a = 2 * PI * i / N; val r = mix(SQUARE[i], LEAF[i], t); P(r * cos(a), r * sin(a)) } }

// ---- eight bags, so eight times as tall? then find the clay for it

@Composable private fun EightTimes(stage: Stage, light: Light, end: () -> Unit) { val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); val high = rememberEase(8.0, stage.still); var raw by remember { mutableDoubleStateOf(8.0) }; var held by remember { mutableStateOf(false) }; val k = high.v; val need = k * k * k; val done = k <= 2.001 && !held; LaunchedEffect(done) { if (done) sounds.good() }
    fun to(v: Double) { val w = magnet(v.coerceIn(2.0, 8.0), 0.12); if (floor(w) != floor(high.v)) buzz(); high.set(w) }
    val say = if (done) "'8 bags' make one '${asMuch(2.r, "tall")}': 2 × 2 × 2. Not 8 times." else if (k > 7.98) "Say your 8 bags make one 8 times as tall. It would need '512'!" else "That still needs '${big(Math.round(need).toInt())} bags', and you have 8. Pull it 'lower'."
    Place(say, light, high = 84, pad = { if (done) Go("Now without a picture", light) { end() } else Pick("Lower", light, enabled = !high.busy) { high.go(max(2.0, kotlin.math.ceil(k - 1.001)), 450) } }) { area ->
        val floor = area.height - 92 * dp; val u = min((floor - 44 * dp) / 8.1f, area.width * 0.86f / (1.4f * 8 + 1.6f)); val o = Offset(area.width * 0.12f + 0.58f * u * k.toFloat() + 1.3f * u, floor); fun top() = Offset(o.x - 0.09f * k.toFloat() * u, floor - 0.93f * u * k.toFloat() - 16 * dp)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The outline of an elephant ${soft(k)} times as tall, and 8 bags"; shown = Seen(if (done) "DONE" else "LOWER", k, top()) }.fingerFor(Unit, { p -> if (!high.busy && (p - top()).getDistance() < 48 * dp) { held = true; raw = high.v; true } else false }, { _, by -> raw = (raw - by.y / (0.93f * u)).coerceIn(1.8, 8.2); to(raw) }, { _, _ -> held = false; if (high.v < 2.3) high.set(2.0) })) {
            with(bench) { room(floor, light, top = floor - 8.2f * u); for (i in 1..8) { val y = floor - i * u; drawLine(Color(0x29FFF7EA), Offset(area.width * 0.05f, y), Offset(size.width * 0.97f, y), 1 * dp); geo(set, "$i", Offset(area.width * 0.035f + 4 * dp, y - 7 * dp), sans(12.sp, light.ink.copy(alpha = 0.7f))) }; stands(Look3(0.0, 0.0, Offset(area.width * 0.12f + 0.2f * u, floor), u), Pull(), 1.0, dressed = true); if (done) stands(Look3(0.0, 0.0, o, u), Pull.all(2.0), 2.0, dressed = true) else ghost(o, u, k) }
            if (!done && !high.busy) knob(top(), Offset(0f, 1f), held); val b = min(24 * dp, size.width / 15f); for (i in 0 until 8) bench.brush.bag(this, Look3(-24.0, 20.0, Offset(size.width * 0.07f + (i % 4) * b * 1.35f + b * 0.4f, floor + 46 * dp + (i / 4) * b * 1.3f), b), -0.5f, -0.5f, 0f, dye = if (done) Dye.WET else Dye.BAG)
            geo(set, "needs ${soft(k)} × ${soft(k)} × ${soft(k)}", Offset(size.width * 0.68f, floor + 34 * dp), display(20.sp, light.ink)); geo(set, "= ${big(Math.round(need).toInt())} ${if (done) "bags" else "bags, not 8"}", Offset(size.width * 0.68f, floor + 62 * dp), display(20.sp, light.hot)) }
        if (!done) Knob("knob lower", "Pull its back down", top()) { high.go(2.0, 1200) } } }

// ---- 27 bags shared out on 9 tiles

@Composable private fun ShareOut(stage: Stage, light: Light, end: () -> Unit) { val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); var dealt by remember { mutableIntStateOf(0) }; val fall = rememberEase(1.0, stage.still); val done = dealt == 27 && !fall.busy
    fun deal(n: Int) { if (fall.busy || dealt >= 27) return; dealt = min(27, dealt + n); buzz(); fall.set(0.0); fall.go(1.0, 300) { if (dealt == 27) sounds.good() else sounds.pop() } }
    val say = if (done) "'3 bags' on every tile, not 1. The tiles did not keep up with the clay." else if (dealt == 0) "3 times as tall is '27 bags', on 9 tiles. Share the bags out on the tiles." else if (dealt < 9) "One on each tile first. Go on." else if (dealt == 9) "'1' on each tile, as with the small one. But 18 bags are left!" else "'${27 - dealt}' bags are left. They must stand somewhere."
    Place(say, light, high = 84, pad = { if (done) Go("Now without a picture", light) { end() } else Reach { Pick("One bag", light, enabled = !fall.busy) { deal(1) }; Pick("One on each tile", light, enabled = !fall.busy) { deal(9 - dealt % 9) } } }) { area ->
        val s = min(area.width * 0.21f, (area.height - 90 * dp) / 4.6f); val see = Look3(-30.0, 32.0, Offset(area.width * 0.50f, area.height - 60 * dp - s * 0.75f), s)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "9 tiles with $dealt bags on them, ${27 - dealt} still to share"; shown = Seen(if (done) "DONE" else "DEAL", dealt) }.fingerFor(Unit, { true }, { _, _ -> }, { _, tapped -> if (tapped) deal(1) })) {
            with(bench) { room(size.height * 0.52f, light, top = size.height * 0.24f) }; val gap = 1.12f; val b = bench.brush
            for (j in 2 downTo 0) for (i in 0..2) b.box(this, see, (i - 1.5f) * gap, (j - 1.5f) * gap, -0.12f, 1.02f, 1.02f, 0.12f, Dye.GOLD, 0.03f); val order = intArrayOf(6, 7, 8, 3, 4, 5, 0, 1, 2)
            for (z in 0..2) for (j in 2 downTo 0) for (i in 0..2) { val n = z * 9 + order.indexOf(j * 3 + i); if (n < dealt) { val a = if (n == dealt - 1) fall.v.toFloat() else 1f; b.bag(this, see, (i - 1.5f) * gap + 0.11f, (j - 1.5f) * gap + 0.11f, z * 0.72f + (1 - a) * 1.2f, 0.8f, 0.8f, 0.72f) } }
            val left = 27 - dealt; val m = 12 * dp; for (i in 0 until left) b.bag(this, Look3(-24.0, 20.0, Offset(size.width * 0.10f + (i % 9) * m * 1.35f, 24 * dp + (i / 9) * m * 1.4f), m), -0.5f, -0.5f, 0f); geo(set, if (done) "27 ÷ 9 = 3" else "$left left", Offset(size.width * 0.76f, 30 * dp), display(24.sp, if (done) light.hot else light.ink)) } } }

// ---- eight sheets, when only four can be there

@Composable private fun Peel(stage: Stage, light: Light, end: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); val art = remember(dp) { Draw35(dp) }; val off = rememberEase(0.0, stage.still); var told by remember { mutableStateOf<Int?>(null) }; val peeled = off.v > 0.98; val done = told == 0
    val say = when { done -> "Right: it is 'just as thick'. Only 2 ways grew, so 2 × 2 = '4'."; told != null -> "It 'did' get twice as ${if (told == 1) "long" else "wide"}. Which way stayed as it was?"; peeled -> "As thick as one sheet now, and '4' are left. Which way did it 'not' grow?"; else -> "Twice as long and wide, just as thick. Say it is '8 sheets': peel some off." }
    Place(say, light, high = 84, pad = { if (done) Go("Now without a picture", light) { end() } else if (peeled) Reach { listOf("Thicker", "Longer", "Wider").forEachIndexed { i, n -> Pick(n, light, on = told == i) { told = i; if (i == 0) sounds.good() else sounds.thud() } } } else Pick("Peel the top off", light, enabled = !off.busy) { off.go(1.0, 900) { sounds.pop() } } }) { area ->
        val u = min(area.width * 0.335f, (area.height - 60 * dp) * 0.40f); val see = Look3(-30.0, 36.0, Offset(area.width * 0.51f, area.height * 0.66f), u); var held by remember { mutableStateOf(false) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (peeled) "4 sheets, one layer thick" else "8 sheets: two layers of 4"; shown = Seen(if (done) "DONE" else if (peeled) "WHICH" else "PEEL", off.v, see.at) }.fingerFor(peeled, { o -> held = !peeled && !off.busy && abs(o.y - see.at.y) < 1.5f * u; held }, { _, by -> if (held) off.set((off.v + max(by.x, -by.y) / (area.width * 0.55f)).coerceIn(0.0, 1.0)) }, { _, _ -> if (held) { held = false; if (off.v > 0.35) { buzz(); off.go(1.0, 300) { sounds.pop() } } else off.go(0.0, 200) } })) {
            with(art) { val t = 0.10f; fun layer(v: Look3, z: Float, alpha: Float) { for (j in 1 downTo 0) for (i in 0..1) brush.box(this@Canvas, v, i - 1f + 0.015f, j - 1f + 0.015f, z, 0.97f, 0.97f, t, Dye.PAPER, 0.02f, alpha) }
                shade(see.at + Offset(0f, 0.2f * u), 1.3f * u, 0.16f); brush.box(this@Canvas, Look3(-30.0, 36.0, Offset(size.width * 0.17f, 24 * dp + 0.42f * u), u * 0.62f), -0.5f, -0.5f, 0f, 1f, 1f, t, Dye.PAPER, 0.02f); geo(set, "1 sheet", Offset(size.width * 0.17f, 34 * dp + 0.86f * u), display(17.sp, light.ink)); layer(see, 0f, 1f); val v = off.v.toFloat()
                if (v < 0.999f) layer(Look3(-30.0 - 14 * v, 36.0, see.at + Offset(size.width * 0.75f * v, -size.height * 0.42f * v), u), t * 1.15f, 1f - v * v); geo(set, if (peeled) (if (done) "2 × 2 = 4" else "4 sheets") else "8 sheets", Offset(size.width * 0.66f, 26 * dp), display(25.sp, light.hot)); if (!peeled && !off.busy) knob(see.at(0.0, 0.0, 0.26) - Offset(0f, 8 * dp), Offset(1f, -0.6f), held) } } } }
