package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// One scene for each wrong rule, in which that rule runs into something it cannot explain. Then one question where the rule would show itself.

@Composable
internal fun Mending(stage: Stage, bug: String) { var at by remember { mutableIntStateOf(0) }; val q = remember { Make.catching(stage.rng, bug, stage.level(), stage.world) }; val go: () -> Unit = { at++ }
    if (at > 1 || at == 1 && bug != Bug.SWAP) return AskView(stage, q) { stage.done(when (bug) { Bug.GROW -> Keep.fold; Bug.SAME -> Keep.why; Bug.SWAP -> Keep.both(3, 3); Bug.WRITTEN -> Keep.home(6, 4); Bug.CORNER -> Keep.rim; Bug.SIDE -> Keep.side; Bug.JOIN -> Keep.rafts; else -> Keep.metre(20) }) }
    when (bug) { Bug.GROW -> Folding(stage, pushFirst = true, onDone = go); Bug.SAME -> Stretching(stage, true, first = true, onDone = go); Bug.SWAP -> if (at == 0) WalkThenRake(stage, 3, 3, go) else Which(stage, go); Bug.WRITTEN -> NotHome(stage, go); Bug.CORNER -> Rim(stage, go); Bug.SIDE -> Lay(stage, go); Bug.JOIN -> Dock(stage, go); else -> OneMetre(stage, 20, go) } }

/** 3 by 3: 12 m round, 9 squares inside. Which number goes with which job? */
@Composable
private fun Which(stage: Stage, onDone: () -> Unit) { val turn = remember { stage.sit(V.box(3, 3)).turn }; val jobs = remember { listOf("A net goes 'round' this loop, to keep fish out. How much net?" to "12 m", "Fish feed must 'cover' the water in it. How much is there to cover?" to "9 m²").shuffled(stage.rng) }; var i by remember { mutableIntStateOf(0) }; var wrong by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val (job, truth) = jobs[i]; LaunchedEffect(i) { stage.asked() }
    // Only the first tap at each job is an answer: after that there is one button left.
    fun first(t: String) { if (!wrong) stage.answered(if (truth == "12 m") Walk(3, 3, Walk.Form.ALL) else Rows(3, 6, Rows.Form.FULL), t.substringBefore(' '), guess = 0.5, stage = 2) }
    val say = if (told) (if (truth == "12 m") "'12 m': the net goes where the duck walked." else "'9 m²': feed goes where the rake went.") else if (wrong) (if (truth == "12 m") "9 counts 'squares'. But a net lies along the way the duck walked." else "12 is a 'walk'. Think of the rake: what did it leave inside?") else job
    Ground(say, Hue.bank, pad = { if (told) Go(if (i == 0) "And another job" else "Go on") { if (i == 0) { i = 1; told = false; wrong = false } else onDone() } else Reach { for (t in listOf("12 m", "9 m²")) Pick(t, wide = 96.dp) { first(t); if (t == truth) { told = true; wrong = false; sounds.good() } else { wrong = true; sounds.thud() } } } }) {
        val walker = remember { Walker(V.box(3, 3)).apply { s = 12f; aim = 12f } }; val raker = remember { Raker(3.0).apply { r = 3f; aim = 3f } }; WalkCanvas(stage, 3, 3, walker, raker, 0, turn, unit = true, line = false) } }
private val Int.dp get() = androidx.compose.ui.unit.Dp(toFloat())

/** Only two sides carry a number. The duck walks both, and the numbers are used up. */
@Composable
private fun NotHome(stage: Stage, onDone: () -> Unit) { val turn = remember { stage.sit(V.box(6, 4)).turn }; val walker = remember { Walker(V.box(6, 4)).apply { cap = 2 } }; val raker = remember { Raker(4.0) }; var asked by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val stop = walker.passed == 2 && asked != 2
    val say = when { walker.home -> "Home at last: '20 m'. The two sides with no number count too."; stop && asked == 0 -> "6 + 4 = 10, and no number is left. Is she all the way 'round'?"; stop -> "But she stands at the far corner. Home is still a walk away."; walker.passed >= 2 -> "On, then, all the way 'home'."; walker.s < 0.3f -> "Two sides have numbers. Pull the duck along the 'edge', and add up."; else -> "Keep going along the 'edge'." }
    LaunchedEffect(stop) { if (stop) stage.asked() }
    fun first(t: String) { if (asked == 0) stage.answered(Proof.halfway, t, guess = 0.5, stage = 2) }
    fun on() { asked = 2; walker.cap = 4; sounds.pop() }
    Ground(say, Hue.bank, high = 125, pad = { if (walker.passed > 0) Sum(walkSum(walker)); if (walker.home) Go("Go on", onClick = onDone) else if (stop) Reach { if (asked == 0) Pick("Yes, 10 m") { first("yes"); asked = 1; sounds.thud() }; Pick("No, not home yet") { first("no"); on() } } else Pick("Walk") { walker.nextCorner() } }) { WalkCanvas(stage, 6, 4, walker, raker, 1, turn, unit = true, known = setOf(0, 1)) } }

/** Round the rim of a loaf, square by square, with two counts that drift apart at every corner. */
@Composable
private fun Rim(stage: Stage, onDone: () -> Unit) { val tin = Tin.loaf; val order = remember { tin.behind.distinct().let { r -> val i = r.indexOf(At(2, 0)); r.drop(i) + r.take(i) } }; var n by remember { mutableIntStateOf(0) }; val seen = order.take(n); val crusts = seen.sumOf { c -> (0..3).count { c.to(it) !in tin.cells } }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val turn = remember { stage.sit(V.box(6, 5)).turn }; val path = remember { Path() }; val at = order.getOrNull(n - 1); val corner = at != null && (0..3).count { at.to(it) !in tin.cells } == 2; val done = n == order.size; var warn by remember { mutableStateOf(false) }
    fun step(c: At) { if (!done && c == order[n]) { n++; warn = false; sounds.note(if ((0..3).count { c.to(it) !in tin.cells } == 2) 620.0 else 420.0, 90, 0.2f); buzz() } }
    val say = when { done -> "18 squares, but '22 crusts'. Each of the 4 corner squares has 'two'."; n == 0 -> "How much 'crust'? Slide round the rim, from the marked square."; corner -> "A 'corner' square: one square, but 'two' crusts."; else -> "Go on round the rim. Watch the two counts." }
    Ground(say, LINEN, high = 125, pad = { if (n > 0) Reach { Sum("$n rim 'squares'"); Sum("$crusts 'crusts'") }; if (done) Go("Go on", onClick = onDone) else Pick("Next square") { step(order[n]) } }) { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val ph = constraints.maxHeight.toFloat(); val v = remember(pw, ph) { V.fit(V.box(6, 5), Rect(34 * d, 24 * d, pw - 34 * d, ph - 24 * d), turn, 54 * d) }; val bread = remember(v) { Bread(v, tin) }; val awake = rememberAwake(); val time by rememberFrames(!done, awake)
        fun hit(p: Offset) { val q = v.back(p); step(At(kotlin.math.floor(q.x).toInt(), kotlin.math.floor(q.y).toInt())) }
        Canvas(Modifier.fillMaxSize().testTag("rim").wakes(awake).semantics { contentDescription = "A loaf, 6 by 5 squares. $n squares on its rim counted, with $crusts crusts." }.fingerFor(Unit, onDown = { hit(it); true }, onMove = { p, _ -> hit(p) })) { val u = d; cloth(u); loaf(bread, v, u); for (c in seen) { drawPath(path.trace(V.box(1, 1).map { v.at(it * 0.86 + c.p + P(0.07, 0.07)) }), Color(0xFFFFF6D8).copy(alpha = 0.75f)); for (k in 0..3) if (c.to(k) !in tin.cells) { val r = c.rod(k); val e = (c.to(k).p - c.p) * 0.10; drawLine(Hue.edge, v.at(mix(r.a.p, r.b.p, 0.1) + e), v.at(mix(r.a.p, r.b.p, 0.9) + e), 6 * u, StrokeCap.Round) } }
            if (!done) { val c = order[n]; path.trace(V.box(1, 1).map { v.at(it * 0.9 + c.p + P(0.05, 0.05)) }); drawPath(path, Color.White.copy(alpha = 0.45f + 0.2f * sin(time * 4f))); drawPath(path, org.navgurukul.geometry.kit.Ella.purple, style = androidx.compose.ui.graphics.drawscope.Stroke(3 * u)) } }
        if (!done) QuietSpot("Next square on the rim", v.at(order[n].middle)) { step(order[n]) } } }

/** 20 rods, one side of 4. Lay 4, 5, 4, 5 and two rods are left on the bank. */
@Composable
private fun Lay(stage: Stage, onDone: () -> Unit) { val all = 20; val side = 4; val turn = remember { upright(stage.sit(V.box(6, 4)).turn) }; var l by remember { mutableFloatStateOf(0f) }; var aim by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(emptySet<Int>()) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val q = remember { Missing(side, 6, true) }; LaunchedEffect(Unit) { stage.asked() }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val n = l.roundToInt(); val used = 2 * (side + n); val fits = used == all && abs(l - n) < 0.02f && said != null
    fun land(k: Int) { if (k !in tried) { tried = tried + k; if (2 * (side + k) == all) sounds.good() else sounds.thud(); buzz() } }
    val say = when { said == null -> "A loop of 20 rods has 4 on one side. How many are on the 'next' side?"; fits -> (if (said == q.answer) "Yes, " else "") + "4, 6, 4, 6 uses all '20 rods'. One side and the next make half: 10."; used < all -> "4, $n, 4, $n uses $used rods. ${all - used} are 'left over' on the bank."; else -> "4, $n, 4, $n needs $used rods. You have only '20'." }
    Ground(say, Hue.bank, high = 125, pad = { if (said == null) Keys(typed, { typed = it }, "rods") { stage.answered(q, it, stage = 2); val k = it.toDouble().toInt().coerceIn(1, 8); said = it; l = if (stage.still) k.toFloat() else 0.4f; aim = k.toFloat(); if (stage.still) land(k) } else { Sum("$side + $n + $side + $n = $used"); if (fits) Go("Go on", onClick = onDone) else Reach { Pick("Shorter", enabled = aim > 1) { aim -= 1 }; Pick("Longer", enabled = aim < 8) { aim += 1 } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = h - 60 * d; val v = remember(w, h) { V.fit(V.box(8, side), Rect(30 * d, 28 * d, w - 30 * d, low - 28 * d), turn, 46 * d) }; val canal = remember(w, low) { Canal(Size(w, h), low, d) }; val weed = remember(v) { Weed(v, 8, side) }; val path = remember { Path() }; val set = rememberGeo(); val awake = rememberAwake(); val grab = remember { floatArrayOf(0f) }
        val time by rememberFrames(true, awake) { dt -> if (!held && l != aim) { l = if (stage.still) aim else if (l < aim) minOf(aim, l + dt * 4f) else maxOf(aim, l - dt * 4f); if (l == aim) land(l.roundToInt()) } }
        Canvas(Modifier.fillMaxSize().testTag("lay").wakes(awake).semantics { contentDescription = if (said == null) "Twenty rods on the bank. Four of them stand in the water as one side." else "A loop $side by $n: $used rods used of 20." }.fingerFor(fits, onDown = { p -> held = said != null && !fits && abs(v.back(p).x - l) < 1.6; grab[0] = (l - v.back(p).x).toFloat(); true }, onMove = { p, _ -> if (held) l = (v.back(p).x.toFloat() + grab[0]).coerceIn(1f, 8f) }, onUp = { _, _ -> if (held) { held = false; aim = l.roundToInt().toFloat(); if (aim == l) land(l.roundToInt()) } })) { val u = d; canal(canal, u, time); val thick = (v.u * 0.18f).coerceIn(5 * u, 9 * u); val x = l.toDouble()
            if (said != null) { val box = V.box(x, side.toDouble()); path.trace(box.map { v.at(it) }); weed(path, weed, u, squares = false); for ((a, b) in listOf(P(0, 0) to P(x, 0.0), P(0, side) to P(x, side.toDouble()))) { var s = 0.0; while (s < x - 0.01) { val e = minOf(1.0, x - s); rod(v.at(a + (b - a).unit * s), v.at(a + (b - a).unit * (s + e)), thick, body = if (used > all) Hue.fresh else Hue.bamboo); s += e } }; for (j in 0 until side) rod(v.at(x, j.toDouble()), v.at(x, j + 1.0), thick); for (c in box) knot(v.at(c), thick); if (!fits) { val c = v.at(x, side / 2.0); val i = (v.at(1.0, 0.0) - v.at(0.0, 0.0)) / v.u; grip(c + i * (6 * u), i, u, Hue.edge) }; beside(set, v, box[0], box[1], "$n", u, 24f) }
            for (j in 0 until side) rod(v.at(0.0, j.toDouble()), v.at(0.0, j + 1.0), thick); beside(set, v, P(0, side), P(0, 0), "$side", u, 24f)
            val left = all - if (said == null) side else used; val one = minOf(14 * u, (w - 40 * u) / 20); for (i in 0 until maxOf(0, left)) rod(Offset(w / 2 + (i - left / 2f) * one, low + 20 * u), Offset(w / 2 + (i + 1 - left / 2f) * one, low + 20 * u), 8 * u, body = if (said != null) Hue.fresh else Hue.bamboo); label(set, if (left > 0) "$left rods on the bank" else if (left == 0) "No rods left" else "${-left} rods short", Offset(w / 2, low + 42 * u), u, Hue.edge, Color.Transparent, 15f) } } }

/** Two rafts slide together. The walls that touch are edge no more. */
@Composable
private fun Dock(stage: Stage, onDone: () -> Unit) { val a = 5; val b = 4; val s = 3; val far = 1.6f; val turn = remember { stage.sit(V.box(9, 3)).turn.let { t -> ((t + 90).mod(180.0) - 90) } }; var gap by remember { mutableFloatStateOf(far) }; var aim by remember { mutableFloatStateOf(far) }; var held by remember { mutableStateOf(false) }; var bet by remember { mutableStateOf("") }; LaunchedEffect(Unit) { stage.asked() }; val one = gap <= 0f; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val say = when { bet.isEmpty() -> "Rafts 16 m and 14 m round are tied into 'one'. All round, it will be…"; !one -> "Push the small raft up against the big one."; else -> (if (bet == "Less") "Yes, " else "") + "3 m of each raft went 'inside'. All round: 30 − 3 − 3 = '24 m'." }
    Ground(say, Hue.bank, high = 125, pad = { if (bet.isEmpty()) Reach { for ((id, t) in listOf("more" to "More than 30", "same" to "Just 30", "less" to "Less")) Pick(t) { bet = t; stage.answered(Proof.docked, id, guess = 1 / 3.0, stage = 2); sounds.pop() } } else if (!one) Pick("Push together") { aim = 0f } else { Sum("16 + 14 − 2 × 3 = '24 m'"); Go("Go on", onClick = onDone) } }) { val d = LocalDensity.current.density; val big = LocalDensity.current.fontScale.coerceAtLeast(1f); val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(V.box(a + b + far.toDouble(), s.toDouble()), Rect(46 * big * d, 34 * d, w - 46 * big * d, h - 34 * d), turn, 60 * d) }; val canal = remember(w, h) { Canal(Size(w, h + 60 * d), h + 40 * d, d) }; val set = rememberGeo(); val path = remember { Path() }; val awake = rememberAwake(); val grab = remember { floatArrayOf(0f) }
        val time by rememberFrames(true, awake) { dt -> if (!held && gap != aim) { gap = if (stage.still) aim else maxOf(aim, gap - dt * 2.2f).let { if (gap < aim) minOf(aim, gap + dt * 2.2f) else it }; if (gap <= 0f) { sounds.thud(); buzz() } } }
        Canvas(Modifier.fillMaxSize().testTag("dock").wakes(awake).semantics { contentDescription = if (one) "One raft, 9 m by 3 m. Two walls are inside it now." else "Two rafts, 5 m by 3 m and 4 m by 3 m, apart." }.fingerFor(bet.isEmpty() to one, onDown = { p -> held = bet.isNotEmpty() && !one && v.back(p).x > a + gap - 0.5; grab[0] = (gap - v.back(p).x).toFloat(); true }, onMove = { p, _ -> if (held) { gap = (v.back(p).x.toFloat() + grab[0]).coerceIn(0f, far); if (gap < 0.12f) { gap = 0f; aim = 0f; held = false; sounds.thud(); buzz() } } }, onUp = { _, _ -> if (held) { held = false; aim = if (gap < far * 0.5f) 0f else far } })) { val u = d; canal(canal, u, time); val thick = (v.u * 0.2f).coerceIn(5 * u, 9 * u); val g = gap.toDouble()
            fun raft(x: Double, l: Int, tint: Color) { path.trace(V.box(l, s).map { v.at(it + P(x, 0.0)) }); drawContext.canvas.save(); drawContext.canvas.translate(2 * u, 6 * u); drawPath(path, Color.Black.copy(alpha = 0.18f)); drawContext.canvas.restore(); drawPath(path, tint); for (i in 1 until l * 2) drawLine(Hue.bambooDark.copy(alpha = 0.22f), v.at(x + i / 2.0, 0.0), v.at(x + i / 2.0, s.toDouble()), 1.4f * u) }
            raft(0.0, a, Color(0xFFE9CB86)); raft(a + g, b, Color(0xFFDDB46A)); for (r in Loop.rods(Loop.box(a, s))) if (!one || !(r.up && r.a.x == a)) rod(v.at(r.a), v.at(r.b), thick); for (r in Loop.rods(Loop.box(b, s))) if (!one || !(r.up && r.a.x == 0)) rod(v.at(r.a.p + P(a + g, 0.0)), v.at(r.b.p + P(a + g, 0.0)), thick)
            // The two walls, one on each raft, that will go inside.
            val e = 0.09; for (j in 0 until s) { rod(v.at(a - e, j.toDouble()), v.at(a - e, j + 1.0), thick * (if (one) 0.6f else 1f), body = Hue.fresh, fade = if (one) 0.55f else 1f); rod(v.at(a + g + e, j.toDouble()), v.at(a + g + e, j + 1.0), thick * (if (one) 0.6f else 1f), body = Hue.fresh, fade = if (one) 0.55f else 1f) }
            beside(set, v, P(0, 0), P(a, 0), "5 m", u, 22f); beside(set, v, P(a + g, 0.0), P(a + b + g, 0.0), "4 m", u, 22f); beside(set, v, P(0, s), P(0, 0), "3 m", u, 22f) } } }
