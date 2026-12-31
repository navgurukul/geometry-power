package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

// One question, answered with the hand, and then shown to be so by the ground itself. Every way in and every repair ends with one of these too.

internal class Asked(private val stage: Stage, val q: Q) { var given by mutableStateOf<String?>(null); private set; var hints by mutableIntStateOf(0); val right get() = given == q.answer; val shown get() = given != null
    fun say(text: String, look: Look? = null) { if (given != null) return; given = text; stage.answered(q, text, text == q.answer, hints = hints, guess = q.luck, look = look, stage = q.stage) }
    /** The wrong rule that gives what was said, if one does. */ fun by(bug: String) = given != q.answer && q.bugAnswers[bug] == given }

@Composable internal fun Question(stage: Stage, q: Q, leave: () -> Unit) { val a = remember { stage.asked(); Asked(stage, q) }; val sound = LocalSounds.current; LaunchedEffect(a.given) { if (a.shown) if (a.right) sound.good() else sound.thud() }
    when (val t = q.task) { is Task.Walk -> if (t.ground == Ground.MOON) MoonWalk(stage, a, t, leave) else FlatWalk(stage, a, t, leave); is Task.Apart -> Two(stage, a, t, leave); is Task.Peel -> Peeled(stage, a, t, leave); is Task.Cover -> Covered(stage, a, t, leave); is Task.Row -> OffTheRow(stage, a, t, leave)
        is Task.Far -> Walked(stage, a, t, leave); is Task.Ring -> if (t.dots.isEmpty()) HowMany(stage, a, t, leave) else Which(stage, a, t, leave); is Task.Stands -> Standing(stage, a, t, leave) } }

/** Three steps of help for each family: which ground it is, what the word means there, and what to do. */
internal fun help(t: Task): List<String> = when (t) {
    is Task.Walk -> when (t.ground) { Ground.MOON -> listOf("Which way does she 'face' after one corner?", "100 m is a 'quarter' of the way round. Where is she after one?", "Four special places lie a quarter from her start. Which one has she reached?"); Ground.TOWN -> listOf("What does 'far' mean in a town?", "Count streets across, then streets up."); else -> listOf("Sketch her way with a finger.", "Which side of her start is she on now?") }
    is Task.Apart -> listOf("Which 'ground' is this?", "Think of two lines on a globe that run up to the Pole.", if (t.ships) "Every ship that goes due north ends at the same place." else "100 m is a 'quarter' of the way round. Where do they meet?")
    is Task.Peel -> listOf("Two corners are square. What do they make?", "How much of the whole 'round' is the gap?", "The whole round is 360° at the top.")
    is Task.Cover -> listOf("Eight patches with '270°' each cover a ball.", "The extra over 180° is a 'share' of 720°.", "Share the 720° out equally.")
    is Task.Row -> listOf("A row on a ball 'bends' all the time. Does she?", "She walks round the 'widest' ring there is.", "That ring crosses the middle after a 'quarter'.")
    is Task.Far -> listOf("Nobody can walk through the houses.", if (t.back) "Take off the blocks across." else "Add the streets across and the streets up.")
    is Task.Ring -> if (t.dots.isEmpty()) listOf("Try 1 block away first. How many are there?", "Then 2 blocks away. How many 'more'?") else listOf("Count 'streets', not the straight line.", "Across plus up.")
    is Task.Stands -> listOf("What does this fact 'rest' on?", if (t.ground == Ground.MOON) "On a ball, straight lines always meet." else "In a town only 'how far' is new.", "Try one very 'big' case.") }

@Composable private fun BoxScope.Hint(a: Asked) { if (!a.shown && a.hints < help(a.q.task).size) Box(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 2.dp)) { Cap("?", says = "Hint", size = 20) { a.hints++ } } }
/** The place of every question: what is asked, or what is so; the hint or what the answer would mean; a scene; the keys. [round]: how far it is once round the moon in the picture. */
@Composable private fun Asking(a: Asked, air: Air, ask: String, more: String, truth: String, theirs: String, leave: () -> Unit, high: Int = 188, ready: Boolean = true, stars: Boolean = false, boy: Boolean = false, round: Int? = null, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxWithConstraintsScope.() -> Unit) =
    Place(air, if (a.shown) if (ready) truth else "Watch." else ask, if (a.shown) if (ready && !a.right) theirs else "" else if (a.hints > 0) help(a.q.task)[a.hints - 1] else more, high = if (a.shown) minOf(high, 118) else high, back = { if (stars) stars() }, pad = { if (a.shown) Go("Go on", ready) { leave() } else pad() }, boy = boy) { scene(); if (round != null) Box(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 2.dp)) { Note("$round m round", says = "Once round this moon is $round metres.", size = 15) }; Hint(a) }
@Composable private fun ColumnScope.Number(a: Asked, unit: String, look: Look? = null) { var v by remember { mutableStateOf("") }; Digits(v, unit, "That's it", { v = it }) { a.say("${v.toInt()}", look) } }

// ---------------------------------------------------------------- walk-home

@Composable private fun Orderly(o: List<Tile>) = Keys { for (t in o) Leg(t, if (o.size > 3) 16 else 18) }

@Composable private fun MoonWalk(stage: Stage, a: Asked, t: Task.Walk, leave: () -> Unit) { val lean = rememberLean(stage); val orb = remember { Orb(stage.rng.nextInt()) }; val d = remember { Drive(t.order, lean, Aim.random(stage.rng)) }; val run = rememberRun(a.given, stage.still, 900 * t.order.size + 700); val set = rememberGeo(); val n = t.order.size * 900f / (900 * t.order.size + 700); val pal = remember { stage.scene() }; val who = pal.who; val ready = run.value >= 1f
    Asking(a, Airs.night, if (t.order.size == 1) "$who drives 100 m straight on. How far is she from her 'start' then?" else "$who drives like this. How far is she from her 'start' then?", "The shortest way over the ground.",
        when (t.metres) { 0 -> "'Home'. It is 0 m to her start."; 100 -> "A 'quarter' of the way round from her start: '100 m'."; else -> "'Right opposite' her start, half-way round: '200 m'." }, if (a.by(Bug.FLAT)) "In a flat yard it would be ${a.given} m." else "You said ${a.given} m.", leave, high = 246, ready = ready, boy = !pal.girl, stars = true, round = 400, pad = { Orderly(t.order); Number(a, "m") }) {
        Globe(orb, "moon", if (!a.shown) "A moon, 400 metres round. The rover stands at the start." else "The rover has driven. It is ${t.metres} metres to the start.", 128) { o -> val m = d.total * (run.value / n).coerceAtMost(1f); val home = d.stop(0); val back = part(run.value, n, 1f); val far = d.aimAt(m); o.aim = if (back > 0 && t.metres > 0) if (t.metres == 200) far.go(d.wayAt(d.total) + 90, 62.0 * back) else far.to(home, 0.5 * back) else far
            with(o) { ball(); for (l in d.legsAt(m)) road(l.from, l.ahead, l.deg, PAINT, 5f, wet = true); if (back > 0 && t.metres == 100) between(d.end, home, GOLD, 4f, dashed = true); if (back > 0 && t.metres == 200) road(home, (d.end cross (far.heading(d.wayAt(d.total)))).unit.let { x -> if ((x dot aim.out) < 0) -x else x }, 180.0, GOLD, 4f, dashed = true)
                flag(home, PAINT); val f = d.aimAt(m); rover(f.out, f.heading(d.wayAt(m)), PAINT); if (ready) plate(set, "${t.metres} m", if (t.metres == 0) c + Offset(0f, 42.dp.toPx()) else c + Offset(0f, 4.dp.toPx())) } } } }

@Composable private fun FlatWalk(stage: Stage, a: Asked, t: Task.Walk, leave: () -> Unit) { val turn = remember { tilted(stage) }; val town = t.ground == Ground.TOWN; val run = rememberRun(a.given, stage.still, 700 * t.order.size + 500); val ps = remember { Orders.city(t.order) }; val set = rememberGeo(); val pal = remember { stage.scene() }; val who = pal.who; val ready = run.value >= 1f
    val end = t.end; val mid = remember { P((ps.minOf { it.x } + ps.maxOf { it.x }) / 2, (ps.minOf { it.y } + ps.maxOf { it.y }) / 2).let(turn::to) }; val reach = 2.9
    Asking(a, if (town) Airs.noon else Airs.night, if (town) "$who walks like this. How far is it back to her start, 'by street'?" else "$who drives like this in a flat yard. How far is she from her 'start'?", if (town) "The shortest way: each block is 100 m." else "Straight over the yard.",
        if (town) if (t.metres == 0) "She is 'back' at her start: 0 m." else "By street it is '${t.metres} m' back." else if (t.metres == 0) "'Home': 0 m." else "'${t.metres} m' from her start.", if (a.by(Bug.CROW)) "${a.given} m is the line through the houses." else "You said ${a.given} m.", leave, high = 246, ready = ready, boy = !pal.girl, pad = { Orderly(t.order); Number(a, "m", turn.look) }) {
        val draw: DrawScope.(org.navgurukul.geometry.kit.geo.Plot, Double) -> Unit = { p, k -> val m = run.value * t.order.size; val i = m.toInt().coerceAtMost(t.order.size - 1); val at = if (a.shown) ps[i] + (ps[i + 1] - ps[i]) * (m - i).toDouble() else P.O; val h = (ps[if (a.shown) i + 1 else 1] - ps[if (a.shown) i else 0]).dir + turn.deg; fun to(q: P) = turn.to(q) * k
            if (a.shown) { walk(p, (ps.take(i + 1) + at).map { it * k }, PAINT, 5f) { turn.to(it) }; if (ready && t.metres > 0) if (town) walk(p, Town.way(end, P.O, 1), CLOTH, 4f, turn::to) else side(p, to(end), to(P.O), GOLD, 4.dp, dash = true); if (ready && town && a.by(Bug.CROW)) side(p, to(end), to(P.O), INK, 2.5.dp, dash = true) }
            post(p.at(P.O), PAINT); if (town) person(p.at(to(at)), PAINT) else rover(p.at(to(at)), h, PAINT); if (!a.shown) { val o = p.at(P.O); val u = Offset(cosd(h).toFloat(), -sind(h).toFloat()); drawLine(GOLD, o + u * 30.dp.toPx(), o + u * 52.dp.toPx(), 5.dp.toPx(), StrokeCap.Round); for (s in listOf(-1f, 1f)) drawLine(GOLD, o + u * 52.dp.toPx(), o + u * 43.dp.toPx() + Offset(-u.y, u.x) * (9.dp.toPx() * s), 5.dp.toPx(), StrokeCap.Round) }
            if (ready) plate(set, "${t.metres} m", p.at(to(end * 0.5)) + Offset(0f, if (t.metres == 0) 34.dp.toPx() else 0f)) }
        if (town) Streets("town", "A town with blocks of 100 metres", reach, turn.deg, if (a.shown) mid else P.O) { p -> draw(p, 1.0) } else Yard("yard", "A flat yard with slabs of 50 metres", 0.62f, { if (a.shown) mid * 100.0 else P.O }) { p -> draw(p, 100.0) } } }

// ---------------------------------------------------------------- apart-later

/** The gap between two rovers, set by hand: touching, nearer, the same as before, or wider. */
@Composable private fun Gap(same: String, at: Int?, ships: Boolean, onAt: (Int) -> Unit) { val air = LocalAir.current; val set = rememberGeo(); val word = when (at) { null -> "?"; 0 -> "0"; 1 -> "less than $same"; 2 -> same; else -> "more than $same" }; val buzz = rememberBuzz(); fun to(n: Int) { if (n != at) { onAt(n); buzz() } }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Cap("−", says = "The gap: smaller", size = 20) { to(((at ?: 2) - 1).coerceAtLeast(0)) }
        val wide = remember { mutableIntStateOf(1) }; fun near(x: Float): Int { val k = x / wide.intValue; return if (k < 0.24f) 0 else if (k < 0.46f) 1 else if (k < 0.62f) 2 else 3 }
        Canvas(Modifier.weight(1f).height(84.dp).testTag("gap").semantics { contentDescription = "The gap: " + if (at == null) "not set" else word; progressBarRangeInfo = ProgressBarRangeInfo((at ?: 0).toFloat(), 0f..3f, 2); setProgress { v -> to(v.roundToInt()); true } }.finger({ to(near(it.x)); true }, { o, _ -> to(near(o.x)) })) { wide.intValue = size.width.toInt()
            val w = size.width; val y = 54.dp.toPx(); val x0 = w * 0.09f; fun x(n: Int) = w * floatArrayOf(0.15f, 0.36f, 0.55f, 0.80f)[n];
                drawLine(air.ink.copy(alpha = 0.3f), Offset(0f, y + 15.dp.toPx()), Offset(w, y + 15.dp.toPx()), 4.dp.toPx(), StrokeCap.Round); for (i in 0..3) drawCircle(air.ink.copy(alpha = 0.6f), 3.dp.toPx(), Offset(x(i), y + 15.dp.toPx()))
            fun one(o: Offset, c: Color) { if (ships) ship(o, c) else rover(o, 90.0, c, 0.72f) }; one(Offset(x0, y), PAINT); if (at != null) { one(Offset(x(at) + if (at == 0) 14.dp.toPx() else 0f, y), PAINT2); val l = x0 + 14.dp.toPx(); val r = x(at) - 14.dp.toPx(); if (r > l) drawLine(air.ink, Offset(l, y), Offset(r, y), 2.dp.toPx()) } else one(Offset(x(2), y), PAINT2.copy(alpha = 0.45f))
            val st = display(17.sp, air.capInk); val b = set.set(word, st); val m = Offset((x0 + x(at ?: 2)) / 2 + 14.dp.toPx(), 15.dp.toPx()).let { Offset(it.x.coerceIn(b.w / 2 + 8.dp.toPx(), w - b.w / 2 - 8.dp.toPx()), it.y) }; drawRoundRect(if (at == null) air.cap else air.on, m - Offset(b.w / 2 + 8.dp.toPx(), 13.dp.toPx()), Size(b.w + 16.dp.toPx(), 26.dp.toPx()), CornerRadius(8.dp.toPx())); geo(set, word, m, st) }
        Cap("+", says = "The gap: larger", size = 20) { to(((at ?: 1) + 1).coerceAtMost(3)) } } }
internal fun DrawScope.ship(o: Offset, color: Color, way: Double = 90.0, k: Float = 1f) { val s = k.dp.toPx(); val p = Pens.path().apply { moveTo(o.x, o.y - 17 * s); quadraticTo(o.x + 10 * s, o.y - 4 * s, o.x + 8 * s, o.y + 14 * s); lineTo(o.x - 8 * s, o.y + 14 * s); quadraticTo(o.x - 10 * s, o.y - 4 * s, o.x, o.y - 17 * s); close() }
    rotate((90 - way).toFloat(), o) { drawPath(p, INK, style = Stroke(3 * s)); drawPath(p, color); drawRoundRect(CREAM, o - Offset(4.5f * s, 3 * s), Size(9 * s, 11 * s), CornerRadius(2 * s)) } }

@Composable private fun Two(stage: Stage, a: Asked, t: Task.Apart, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt(), if (t.ships) Skins.sea else Skins.moon) }; val start = remember { if (t.ships) Aim.HOME else Aim.random(stage.rng) }; var at by remember { mutableStateOf<Int?>(null) }; val run = rememberRun(a.given, stage.still, if (t.ships) 1800 else 700 + t.on * 11); val set = rememberGeo(); val unit = if (t.ships) "km" else "m"; val same = "${num(t.gap.toDouble())} $unit"; val ready = run.value >= 1f
    val (one, two) = remember { val w = stage.scene().who; w to if (w == "Dev") "Sam" else "Dev" }; val g = if (t.ships) t.gap * 360.0 / 40000 else Ball.deg(t.gap.toDouble()); val then = num(t.then, 0)
    Asking(a, if (t.ships) Airs.sea else Airs.night, if (t.ships) "Two ships sail straight 'north'. How far apart are they at the Pole?" else "$one and $two drive '${t.on} m' straight on. How far apart are they then?", if (t.ships) "Slide the second ship." else "Slide the teal rover.",
        if (t.then < 0.5) if (t.ships) "'0 km'. Every way due north ends at the one Pole." else if (t.on > 100) "'0 m'. They bump, cross, and bump again on the far side." else "'0 m'. They 'bump', and nobody turned." else if (t.on == 200) "They bumped at 100 m and crossed. Now it is '$same' again." else if (t.on > 100) "They bumped at 100 m and crossed. Now they are '$then m' apart." else "Now '$then m'. On a ball the gap closes until they bump.",
        if (a.by(Bug.APART)) "On flat ground it would stay $same." else if (a.given == Make.MORE) "On a ball it is never wider than at the road." else "You said ${if (a.given == "0") "0" else if (a.given == Make.LESS) "less than $same" else same}.", leave, high = 168, ready = ready, stars = !t.ships, round = if (t.ships) null else 400,
        pad = { Gap(same, at, t.ships) { at = it }; Go("That's it", at != null) { a.say(when (at) { 0 -> "0"; 1 -> Make.LESS; 2 -> "${t.gap}"; else -> Make.MORE }) } }) {
        Globe(orb, "moon", if (!a.shown) "Two ${if (t.ships) "ships" else "rovers"} side by side, $same apart" else "The two are now $then $unit apart", 128) { o -> val on = (if (t.ships) 90.0 else Ball.deg(t.on.toDouble())) * run.value; val p0 = start.go(180.0, g / 2).out; val q0 = start.go(0.0, g / 2).out; val up = start.up; o.aim = start.go(90.0, if (t.ships) 18 + 52.0 * run.value else on + 14 * (1 - run.value))
            with(o) { ball(); if (t.ships) { for (h in listOf(30.0, 60.0)) for (s in listOf(1, -1)) row(up, h * s, Color.White.copy(alpha = 0.55f), 1.2f); for (l in 0 until 12) road(up, start.right * cosd(l * 30.0) + start.out * sind(l * 30.0), 180.0, Color.White.copy(alpha = 0.35f), 1f, behind = 0f) }; row(up, 0.0, Color.White.copy(alpha = 0.9f), 3f)
                for ((p, k) in listOf(p0 to PAINT, q0 to PAINT2)) { road(p, up, on, k, 5f, wet = true); if (!t.ships) bend(p, up, (up cross p) * (if (p === p0) -1.0 else 1.0), INK, 8.0, 2f, fill = false); val h = up * cosd(on) - p * sind(on); val v = Ball.on(p, up, on); if (t.ships) { val z = at(v); val f = Offset((h dot aim.right).toFloat(), (h dot aim.up).toFloat()); ship(z, k, if (f.getDistance() < 0.05f) 90.0 else kotlin.math.atan2(f.y, f.x) / RAD, 0.8f) } else rover(v, h, k, if (g < 24) 0.62f else 0.8f) }
                if (!a.shown) plate(set, same, at(start.out) + Offset(0f, 34.dp.toPx()), 16f) else if (ready) plate(set, "$then $unit", at(start.go(90.0, on).out) + Offset(0f, (if (t.ships) 40 else 36).dp.toPx())) } } } }

// ---------------------------------------------------------------- peel-total

@Composable private fun Peeled(stage: Stage, a: Asked, t: Task.Peel, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; val run = rememberRun(a.given, stage.still, 900); val set = rememberGeo(); val base = remember { Aim.random(stage.rng) }; val spin = remember { tilt(stage) }; val ready = run.value >= 1f; val gap = t.want == Task.Want.GAP; val per = if (t.round == 360) "1 m on the road is 1° at the top." else "2 m on the road make 1° at the top."
    Asking(a, Airs.night, when (t.want) { Task.Want.TOTAL -> "What do the 'three corners' of this triangle total?"; Task.Want.TOP -> "How big is the corner at the 'top' of this triangle?"; else -> "The top corner is '${t.top}°'. How long is the golden side?" }, "Both paths stand 'square' on the road.",
        when (t.want) { Task.Want.TOTAL -> "90° + 90° + ${t.top}° = '${t.total}°'. $per"; Task.Want.TOP -> "${t.gap} m of the ${t.round} m round is '${t.top}°' at the top."; else -> "${t.top}° of the 360° at the top is '${t.gap} m' of the ${t.round} m round." },
        if (a.by(Bug.TOTAL)) if (t.want == Task.Want.TOP) "With 0° the two paths would be one." else "180° would leave '0°' for the top corner." else "You said ${a.given}${if (gap) " m" else "°"}.", leave, ready = ready, stars = true, round = t.round, pad = { Number(a, if (gap) "m" else "°") }) {
        Globe(orb, "moon", "A triangle on a moon ${t.round} metres round, with two square corners on a road", 128) { o -> val k = part(run.value, 0f, 1f); val b = base; val pole = b.out; val half = t.top / 2.0; fun low(w: Double) = b.heading(-90 + w);
            o.aim = b.go(-90.0, 48.0 * (1 - k)).turned(spin); val p = low(-half); val q = low(half)
            with(o) { ball(); fill(listOf(pole, p, q), PAINT.copy(alpha = 0.22f)); row(pole, 0.0, Color.White.copy(alpha = 0.9f), 3f, behind = 0.35f); for (v in listOf(p, q)) { between(pole, v, PAINT, 5f, wet = true) }; road(p, Ball.ahead(p, q)!!, t.top.toDouble(), GOLD, 5f, wet = true)
                val along = Ball.ahead(p, q)!!; /* Two square marks side by side need room. */ val mark = minOf(10.0, t.top * 0.42); bend(p, pole, along, INK, mark); val back = Ball.ahead(q, p)!!; bend(q, pole, back, INK, mark); val u = Ball.ahead(pole, p)!!; val v = Ball.ahead(pole, q)!!; if (t.top == 90) { if (a.shown || gap) bend(pole, u, v, INK, 13.0) } else bend(pole, u, v, INK, 15.0)
                val m = low(0.0); val road = at(m) + (at(m) - c).let { it / it.getDistance().coerceAtLeast(1f) } * 20.dp.toPx(); plate(set, if (gap && !ready) "? m" else "${t.gap} m", road, 16f, ground = Color(0xFFFFE6A8)); plate(set, if (gap || ready) "${t.top}°" else "?", if (t.top < 40) at(pole) + (at(pole) - c + Offset(0f, -1f)).let { it / it.getDistance() } * 22.dp.toPx() else at(Ball.on(pole, m, 30.0)), 17f) } } } }

// ---------------------------------------------------------------- cover-ball

/** Ways to cover a ball with equal three-cornered patches: the faces of a solid, whole, cut in 3 or cut in 6. */
internal object Cover { private fun of(ps: List<V3>, n: Int): List<List<V3>> { val us = ps.map { it.unit }; val out = ArrayList<List<V3>>(); val near = us.indices.flatMap { i -> us.indices.filter { it > i }.map { Ball.gap(us[i], us[it]) } }.min() + 1
        for (i in us.indices) for (j in i + 1 until us.size) for (k in j + 1 until us.size) if (Ball.gap(us[i], us[j]) < near && Ball.gap(us[j], us[k]) < near && Ball.gap(us[i], us[k]) < near) out += listOf(us[i], us[j], us[k]); return if (n == 4) out.take(4) else out }
    private val four = listOf(V3(1, 1, 1), V3(1, -1, -1), V3(-1, 1, -1), V3(-1, -1, 1)); private val eight = listOf(V3(1, 0, 0), V3(-1, 0, 0), V3(0, 1, 0), V3(0, -1, 0), V3(0, 0, 1), V3(0, 0, -1))
    private val twenty = ((1 + sqrt(5.0)) / 2).let { f -> listOf(1.0, -1.0).flatMap { s -> listOf(f, -f).flatMap { g -> listOf(V3(0.0, s, g), V3(s, g, 0.0), V3(g, 0.0, s)) } } }
    private fun three(t: List<V3>): List<List<V3>> { val m = (t[0] + t[1] + t[2]).unit; return (0..2).map { listOf(t[it], t[(it + 1) % 3], m) } }
    private fun six(t: List<V3>): List<List<V3>> { val m = (t[0] + t[1] + t[2]).unit; return (0..2).flatMap { i -> val a = t[i]; val b = t[(i + 1) % 3]; val h = (a + b).unit; listOf(listOf(a, h, m), listOf(h, b, m)) } }
    fun patches(n: Int): List<List<V3>> = when (n) { 4 -> of(four, 4); 8 -> of(eight, 8); 20 -> of(twenty, 20); 12 -> of(four, 4).flatMap(::three); 24 -> of(eight, 8).flatMap(::three); 48 -> of(eight, 8).flatMap(::six); 120 -> of(twenty, 20).flatMap(::six); else -> of(eight, 8) } }

@Composable private fun Covered(stage: Stage, a: Asked, t: Task.Cover, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt(), Skins.orange) }; val patches = remember { Cover.patches(t.n) }; val one = patches[0]; val mid = remember { (one[0] * Ball.gap(one[1], one[2]) + one[1] * Ball.gap(one[0], one[2]) + one[2] * Ball.gap(one[0], one[1])).unit }; val run = rememberRun(a.given, stage.still, 1100); val ready = run.value >= 1f; var aim by remember { mutableStateOf(Aim.random(stage.rng).to(mid).go(200.0, 14.0)) }
    val m = a.given?.toIntOrNull() ?: 0; val whole = m > 1 && 720 % m == 0
    Asking(a, Airs.pack, if (t.count) "The corners of this patch total '${t.total}°'. How many cover the ball?" else "'${t.n}' equal patches cover this ball. What do the corners of 'one' total?", "Roll the ball with a finger.",
        if (t.count) "Each has ${t.total - 180}° extra, and 720° ÷ ${t.total - 180}° is '${t.n}'." else "180° + 720° ÷ ${t.n} = '${t.total}°'.", if (t.count) if (whole) "With $m of them each would total ${180 + 720 / m}°." else "You said $m." else if (a.by(Bug.TOTAL)) "With just 180° a patch has no size at all." else if (a.by(Bug.SIZE)) "270° patches are bigger: '8' cover a ball." else "You said $m°.", leave, ready = ready, pad = { Number(a, if (t.count) "patches" else "°") }) {
        Globe(orb, "ball", if (t.count && !a.shown) "A ball with one three-cornered patch on it" else "A ball covered by ${t.n} three-cornered patches", 128, onDown = { true }, onMove = { _, by -> aim = aim.rolled(by.x, by.y, orb.r) }) { o -> o.aim = aim; val on = if (t.count) (run.value * patches.size).toInt() else patches.size
            with(o) { ball(); val thin = if (t.n > 24) 1.5f else 2.5f; for (i in 0 until on) { val p = patches[i]; for (k in 0..2) between(p[k], p[(k + 1) % 3], Color(0xFF7A3B06), thin, behind = 0f) }
                if (near(mid) > 0.05) { fill(one, PAINT2.copy(alpha = 0.55f)); for (k in 0..2) between(one[k], one[(k + 1) % 3], INK, 3f, behind = 0f); if (t.n <= 24) for (k in 0..2) { val x = Ball.ahead(one[k], one[(k + 1) % 3])!!; val y = Ball.ahead(one[k], one[(k + 2) % 3])!!; bend(one[k], x, y, INK, if (t.n > 8) 7.0 else 11.0, 2f) } } } } } }

// ---------------------------------------------------------------- leave-row

@Composable private fun OffTheRow(stage: Stage, a: Asked, t: Task.Row, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; var h by remember { mutableStateOf<Int?>(null) }; /* Where the golden line waits: on no row that could be an answer. */ val first = remember { listOf(15, -15, 75, -75).filter { it != t.then && it != t.row }.random(stage.rng) }; val run = rememberRun(a.given, stage.still, 900 + t.on * 8); val ready = run.value >= 1f; val set = rememberGeo(); val pal = remember { stage.scene() }; val who = pal.who; val buzz = rememberBuzz(); val turn = remember { stage.rng.nextDouble(360.0) }
    fun name(k: Int) = if (k == 0) "the middle road" else "${abs(k)}° ${if (k > 0) "up" else "down"}";
        fun to(k: Int) { val n = k.coerceIn(-75, 75); if (n != h) { h = n; buzz() } }
    Asking(a, Airs.night, "$who drives '${t.on} m' straight on. Which row is she on then?", "Pull the golden line up or down.", when (t.on) { 100 -> "She is on the 'middle road'. A row bends round the moon; she does not."; 200 -> "Half-way round, she is just as far 'down': '${t.row}°'."; else -> "Once all round: back on her row, '${t.row}° up'." }, if (a.by(Bug.ROW)) "To stay on it she would have to 'steer'." else "You said ${name((a.given ?: "0").let { g -> if (g == "0") 0 else g.substringBefore(' ').toInt() * if (g.endsWith("down")) -1 else 1 })}.", leave, high = 128, ready = ready, stars = true, round = 400, boy = !pal.girl,
        pad = { Keys { Cap("↑", says = "One row up") { to((h ?: first) + 15) }; Note(h?.let { name(it) } ?: "Which row?"); Cap("↓", says = "One row down") { to((h ?: first) - 15) } }; Go("That's it", h != null) { a.say(Make.up(h!!)) } }) {
        Globe(orb, "moon", "A moon with rows. The rover is on the row ${t.row} degrees up. " + if (h == null) "No row is chosen." else "You chose ${name(h!!)}.", 128, step = a.shown, onDown = { o -> if (!a.shown) to((asin(((orb.c.y - o.y) / orb.r).coerceIn(-1f, 1f).toDouble()) / RAD / 15).roundToInt() * 15); !a.shown }, onMove = { o, _ -> to((asin(((orb.c.y - o.y) / orb.r).coerceIn(-1f, 1f).toDouble()) / RAD / 15).roundToInt() * 15) }) { o -> val up = V3.Y
            val from = Ball.on(V3.X * cosd(turn) + V3.Z * sind(turn), up, t.row.toDouble()); val head = (up cross from).unit; val on = Ball.deg(t.on.toDouble()) * run.value; val at = Ball.on(from, head, on); val flat = V3(at.x, 0.0, at.z).unit; o.aim = Aim((up cross flat).unit, up, flat)
            with(o) { ball(); for (r in -75..75 step 15) if (r != 0) row(up, r.toDouble(), INK.copy(alpha = if (r % 30 == 0) 0.4f else 0.22f), 1.2f, behind = 0f); row(up, 0.0, Color.White, 3f, behind = 0f); row(up, t.row.toDouble(), PAINT2, 3f, behind = 0f)
                val said = h; if (said != null) { row(up, said.toDouble(), GOLD, 5f, behind = 0f); drawCircle(GOLD, 11.dp.toPx(), Offset(c.x + r * cosd(said.toDouble()).toFloat(), c.y - r * sind(said.toDouble()).toFloat())) } else if (!a.shown) { row(up, first.toDouble(), GOLD.copy(alpha = 0.7f), 3f, behind = 0f); drawCircle(GOLD, 11.dp.toPx(), Offset(c.x + r * cosd(first.toDouble()).toFloat(), c.y - r * sind(first.toDouble()).toFloat())) }
                road(from, head, on, PAINT, 5f, wet = true); rover(at, head * cosd(on) - from * sind(on), PAINT, 0.9f); plate(set, "${t.row}° up", Offset(c.x - r * cosd(t.row.toDouble()).toFloat() - 10.dp.toPx(), c.y - r * sind(t.row.toDouble()).toFloat() - 14.dp.toPx()), 14f) } } } }

// ---------------------------------------------------------------- street-far

@Composable private fun Walked(stage: Stage, a: Asked, t: Task.Far, leave: () -> Unit) { val turn = remember { tilted(stage) }; val run = rememberRun(a.given, stage.still, 1500); val ready = run.value >= 1f; val set = rememberGeo(); val pal = remember { stage.scene() }; val who = pal.who; val sx = if (t.w >= t.h) 1.0 else t.w / t.h.toDouble(); val sy = if (t.h >= t.w) 1.0 else t.h / t.w.toDouble(); val a2 = t.a * sx; val b2 = t.b * sy; val end = P(a2, b2)
    // When the way up is what is asked, the goal is not drawn: the town would give it away.
    val hide = t.back && !a.shown; val mid = turn.to(if (hide) P(a2 / 2, minOf(1.4, a2 / 2)) else end * 0.5); val need = if (hide) maxOf(t.a / 2.0 + 1.2, 2.6) else { val c = listOf(P.O, P(a2, 0.0), end, P(0.0, b2)).map { turn.to(it) - mid }; maxOf(c.maxOf { abs(it.x) } + 0.9, 2.4) }; val tall = if (hide) need * 0.8 else listOf(P.O, P(a2, 0.0), end, P(0.0, b2)).map { turn.to(it) - mid }.maxOf { abs(it.y) } + 0.9
    val unit = if (t.plain) if (a.q.answer == "1") "block" else "blocks" else "m"; val sum = if (t.plain) "${t.a} + ${t.b}" else if (t.w == t.h) "${t.a + t.b} blocks of ${t.w} m" else "${t.a} × ${t.w} + ${t.b} × ${t.h}"
    Asking(a, Airs.noon, if (t.back) "${cap(t.goal)} is '${t.far} blocks' away by street. How many of them go 'up'?" else if (t.plain) "How many 'blocks' does $who walk to ${t.goal}?" else "How many 'metres' does $who walk to ${t.goal}?", if (t.back) "The shortest way goes across, then up." else "Along the streets, the shortest way.",
        if (t.back) "${t.far} − ${t.a} = '${t.b}'. Across and up make the whole walk." else "$sum = '${t.far}${if (t.plain) " blocks" else " m"}'.", if (a.by(Bug.CROW)) if (t.back) "Squares and roots cut 'through' the houses." else "${a.given} is the straight line, through the houses." else "You said ${a.given}.", leave, ready = ready, pad = { Number(a, if (t.plain) "blocks" else "m", turn.look) }) {
        Streets("town", "A town from above. ${if (hide) "The goal is not shown." else "${cap(t.goal)} is ${t.a} blocks across and ${t.b} up."}", need, turn.deg, mid, tall, sx, sy) { p -> fun to(q: P) = turn.to(q);
            val go = run.value * (a2 + b2); val way = if (go <= a2) listOf(P.O, P(go, 0.0)) else listOf(P.O, P(a2, 0.0), P(a2, go - a2)); val k = (p.scale / 34.dp.toPx()).coerceIn(0.62f, 1f)
            if (hide) { walk(p, listOf(P.O, P(a2, 0.0)), PAINT, 5f, ::to); val e = p.at(to(P(a2, 0.0))); val u = turn.to(P(0, 1)); val d = Offset(u.x.toFloat(), -u.y.toFloat()); drawLine(CLOTH, e + d * 14.dp.toPx(), e + d * 46.dp.toPx(), 5.dp.toPx(), StrokeCap.Round); for (s in listOf(-1f, 1f)) drawLine(CLOTH, e + d * 46.dp.toPx(), e + d * 35.dp.toPx() + Offset(-d.y, d.x) * (10.dp.toPx() * s), 5.dp.toPx(), StrokeCap.Round); plate(set, "?", e + d * 66.dp.toPx(), 20f) }
            else { if (a.shown) walk(p, way, PAINT, 5f, ::to); post(p.at(to(end)), CLOTH, 1.1f); if (ready && a.by(Bug.CROW)) side(p, to(P.O), to(end), INK, 3.dp, dash = true) }
            person(p.at(to(if (a.shown) way.last() else P.O)), PAINT, k); val out = 26.dp.toPx(); fun off(v: P) = Offset(v.x.toFloat(), -v.y.toFloat()) * out
            plate(set, if (t.plain) "${t.a}" else "${t.a} × ${t.w} m", p.at(to(P(a2 / 2, 0.0))) + off(turn.to(P(0, -1))), 16f); if (!hide) plate(set, if (t.plain) "${t.b}" else "${t.b} × ${t.h} m", p.at(to(P(a2, b2 / 2))) + off(turn.to(P(1, 0))), 16f) } } }
private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

// ---------------------------------------------------------------- street-ring

@Composable private fun Which(stage: Stage, a: Asked, t: Task.Ring, leave: () -> Unit) { val turn = remember { tilted(stage) }; var on by remember { mutableStateOf(setOf<Int>()) }; val run = rememberRun(a.given, stage.still, 1300); val ready = run.value >= 1f; val set = rememberGeo(); val sound = LocalSounds.current; val reach = maxOf(t.dots.maxOf { maxOf(abs(turn.to(it).x), abs(turn.to(it).y)) } + 0.8, 3.0); val truth = a.q.answer; fun list(s: String) = s.split(' ').filter { it.isNotEmpty() }.let { l -> if (l.size < 2) l.joinToString() else l.dropLast(1).joinToString(", ") + " and " + l.last() }
    fun tap(i: Int) { if (a.shown) return; on = if (i in on) on - i else on + i; sound.pop() }; val odd = t.dots.indices.filter { (t.name(it) in truth) != (it in on) }
    Asking(a, Airs.noon, "Which lettered crossings are exactly '${t.r} blocks' from the well, by street?", if (on.isEmpty()) "Tap each one." else "${on.size} chosen.", "'${list(truth)}' ${if (' ' in truth) "are" else "is"} ${t.r} blocks away.", if (a.by(Bug.RING)) "You took those near ${t.r} as the 'crow' flies." else odd.firstOrNull()?.let { "${t.name(it)} is ${Town.far(P.O, t.dots[it]).roundToInt()} blocks away." } ?: "", leave, high = 74, ready = ready, pad = { Go("Send the walkers", on.isNotEmpty()) { a.say(t.names { p -> t.dots.indexOf(p) in on }, turn.look) } }) {
        Streets("town", "A town with a well and lettered crossings", reach, turn.deg, onDown = { true }, onUp = { p, tapped -> if (tapped) t.dots.indices.minByOrNull { t.dots[it] far p }?.let { if ((t.dots[it] far p) < 0.8) tap(it) } }, spots = { p -> for (i in t.dots.indices) QuietSpot("Crossing ${t.name(i)}${if (i in on) ", chosen" else ""}", p.at(turn.to(t.dots[i]))) { tap(i) } }) { p ->
            if (a.shown) t.dots.forEachIndexed { i, d -> if (i in on || t.name(i) in truth) walk(p, Town.way(P.O, d, i + 1), (if (t.name(i) in truth) PAINT else INK).copy(alpha = part(run.value, 0f, 0.7f)), 3.5f, turn::to) }; well(p.at(P.O), (p.scale / 34.dp.toPx()).coerceIn(0.6f, 1f))
            t.dots.forEachIndexed { i, d -> val o = p.at(turn.to(d)); val yes = i in on; drawCircle(INK, 15.dp.toPx(), o); drawCircle(if (yes) Color(0xFFFFDB8F) else Color.White, 13.dp.toPx(), o); if (yes) drawCircle(PAINT, 13.dp.toPx(), o, style = Stroke(3.dp.toPx())); geo(set, t.name(i), o, display(16.sp, INK)); if (ready) plate(set, "${Town.far(P.O, d).roundToInt()}", o + Offset(0f, -26.dp.toPx()), 15f, ground = if (t.name(i) in truth) Color(0xFFFFDB8F) else Color.White) } } } }

@Composable private fun HowMany(stage: Stage, a: Asked, t: Task.Ring, leave: () -> Unit) { val turn = remember { tilted(stage) }; val run = rememberRun(a.given, stage.still, 1200); val ready = run.value >= 1f; val ring = remember { Town.ring(t.r) }
    Asking(a, Airs.noon, "How many crossings are exactly '${t.r} blocks' from the well, by street?", "", "'${ring.size}': four sides with ${t.r} on each.", if (a.by(Bug.RING)) "${a.given} is what a 'round' ring would touch." else "You said ${a.given}.", leave, ready = ready, pad = { Number(a, "crossings", turn.look) }) {
        // A small ring can be counted off. Of a wide one only the start is shown, so that it must be thought out.
        Streets("town", "A town with a well in the middle", if (a.shown) maxOf(t.r + 0.9, 3.0) else if (t.r <= 3) 3.8 else 2.2, turn.deg) { p -> if (a.shown) { ring.forEachIndexed { i, e -> val k = part(run.value, i * 0.8f / ring.size, i * 0.8f / ring.size + 0.2f); if (k > 0) chalk(p.at(turn.to(e)), PAINT, 0.9f * k) }; if (ready) for (i in 0..3) side(p, turn.to(P.polar(t.r.toDouble(), i * 90.0)), turn.to(P.polar(t.r.toDouble(), i * 90.0 + 90)), CLOTH.copy(alpha = 0.7f), 3.dp) }; well(p.at(P.O)); if (!a.shown) person(p.at(turn.to(P(0.42, 0.0))), PAINT) } } }

// ---------------------------------------------------------------- stands-or-falls

@Composable private fun Standing(stage: Stage, a: Asked, t: Task.Stands, leave: () -> Unit) { val turn = remember { tilted(stage) }; val tr = remember { Trying(t.fact, t.ground, turn.deg) }; val orb = remember { Orb(stage.rng.nextInt()) }; val stands = t.fact.stands(t.ground); val torn = rememberRun(if (a.shown && !stands) 1 else null, stage.still, 480); val moon = t.ground == Ground.MOON
    LaunchedEffect(a.given) { if (a.shown) if (stands && !(moon && t.fact == Fact.FAIR)) tr.next(stage.still) else tr.last() }
    Asking(a, Airs.pack, if (moon) "This page goes to the small 'moon'. Is it 'always' true there?" else "In the town 'far' goes by street. Is this page 'always' true there?", if (t.bare) "No picture this time: 'think' of one." else "This is only one drawing of it.", if (stands) "'True' there. ${t.fact.why(t.ground)}" else "It 'breaks' there. ${t.fact.why(t.ground)}", if (stands) "Pull the drawing and try to break it." else "This drawing breaks it.", leave, high = 74, pad = { Keys { Go("Not always") { a.say(Make.FALL, if (moon) null else turn.look) }; Go("Always true") { a.say(Make.STAND, if (moon) null else turn.look) } } }) {
        Column(Modifier.fillMaxSize().padding(bottom = 4.dp), Arrangement.spacedBy(10.dp)) { Page(t.fact, torn.value); if (a.shown || !t.bare) { Window(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp)) { Ground(tr, stage.still, orb, live = a.shown) }; if (a.shown) Keys { Note(tr.read.left, size = 17); Note(tr.read.right, on = !stands, size = 17) } }
            else Window(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp)) { if (moon) Globe(orb, "ground", "The small moon, with nothing drawn on it", 110) { o -> with(o) { ball() } } else Streets("ground", "The town, with nothing drawn on it", 4.4, turn.deg) { } } } } }
