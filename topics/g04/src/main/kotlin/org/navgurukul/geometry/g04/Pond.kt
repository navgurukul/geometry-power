package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.random.Random

/** The page for the Rule Book, with the learner's own last crossing. */
internal fun keep(m: Meet) = Keepsake("On one side of a straight line, corners make 180°. All the way round they make 360°. Where two straight lines cross, corners across are equal, because they share a neighbour.", "a + b = 180°, b + c = 180°, so a = c", m.sizes.joinToString(", ") { deg(it) }.let { if (m.pairs.size * 2 == m.n) "One corner of ${deg(m.sizes[0])} gives the rest: $it" else "Going round: $it" })

/** Quiet help, three steps deep, in the words of the depth the learner is at. */
internal fun hints(depth: Int) = when { depth <= 1 -> listOf("Follow one rope from end to end.", "How many lamps lie on one side?", "Which of them do you know already?"); depth == 2 -> listOf("Which line runs straight through?", "Which corners lie on one side of it?", "What must they make together?"); else -> listOf("Which corners were you already told, in disguise?", "Does every line go right through?", "Find a corner that belongs to two straight lines.") }

private val FOOT = 112.dp

/** Two lamps jump: pull one end of a tight rope, and a lamp changes sides at the end nobody touched. */
@Composable
internal fun PondWay(stage: Stage) { val awake = rememberAwake(); val deep = stage.depth >= 2; val s = rememberRopes(stage.still, 20, if (deep) 110 else null); val t = rememberFrames(!stage.still, awake) { s.step(it) }; s.stir = awake::stir; var beat by remember { mutableIntStateOf(if (deep) 6 else 0) }; val m = Modifier.wakes(awake)
    when (beat) { 0 -> OneRope(stage, s, t, m) { beat = 1 }; 1 -> TwoRopes(stage, s, t, m) { beat = 2 }; 2 -> Dark(stage, s, t, m, alone = false) { beat = 3 }
        3 -> Dark(stage, s, t, m, alone = true) { if (deep) beat = 4 else stage.done(keep(s.meet)) }; 4 -> Snip(stage, s, t, m) { beat = 5 }; 6 -> Aim(stage, s, t, m) { beat = 3 }; else -> OnlyLines(stage, m) } }

@Composable
private fun OneRope(stage: Stage, s: Ropes, t: androidx.compose.runtime.State<Float>, m: Modifier, next: () -> Unit) { var sel by remember { mutableIntStateOf(0) }; var claim by remember { mutableStateOf(false) }; var dared by remember { mutableIntStateOf(-1) }; val n = s.notches; val sounds = LocalSounds.current
    val say = when { claim -> Told("A side gains at one end and loses at the other. It always keeps 180°.", sum = "18 lamps × 10° = 180°"); dared >= 0 && n < dared + 3 -> Told("Show it. Swing until one side says 19."); n >= 3 -> Told("Each side holds 18 lamps. Can you give one side 19?"); n > 0 -> Told("A lamp joined one side. Look at the far end too."); else -> Told("Take an end of the rope and swing it.") }
    Shore(say.say, Hue.dusk, m, more = say.more, foot = FOOT, pad = { say.sum?.let { Sum(it) }
        if (claim) Go("Add a rope", onClick = next) else { if (n >= 3) Bar { Card("Yes, I can") { dared = n }; Card("No, never") { claim = true; sounds.good() } }; Bar { Turns(s, sel) {} } } }) { w, h ->
        PondView(w, h, s, stage, t, sel = sel, onSel = { sel = it }, says = { if (claim) "180°" else if (n >= 1) lampWord(s.sizes[it] / 10) else "" }) } }

@Composable
private fun TwoRopes(stage: Stage, s: Ropes, t: androidx.compose.runtime.State<Float>, m: Modifier, next: () -> Unit) { var sel by remember { mutableIntStateOf(1) }; val grow = remember { Animatable(if (s.two) 1f else 0f) }; val from = remember { s.notches }; var picked by remember { mutableStateOf(listOf<Int>()) }; var at by remember { mutableIntStateOf(0) }; var lost by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    LaunchedEffect(Unit) { if (!s.two) { s.up.set(s.one.goal + 60); s.down.set(s.one.goal + 240); s.two = true }; if (stage.still) grow.snapTo(1f) else grow.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val n = s.notches - from; val z = s.sizes; val ask = n >= 4; val pair = picked.size == 2; val across = pair && (picked[0] + picked[1]) % 2 == 0 && picked[0] != picked[1]
    val say = when { across && s.notches - at >= 2 -> Told("They never part. Each is what is left of 180° beside the same corner."); across -> Told("Both have ${lampWord(z[picked[0]] / 10)}. Pull any end, and see if they ever part.")
        pair && z[picked[0]] == z[picked[1]] -> Told("These agree just now. Pull an end: do they still?"); pair -> Told("When one of these grows, the other shrinks.", "Tap two that always agree."); ask -> (if (lost) Told("Tap two corners that always agree.", "Look across the post while you pull.") else Told("Two lamps jump at once. Tap two corners that always agree.")); n > 0 -> Told("One jumped by your finger. Where did the other one jump?"); else -> Told("Now two ropes cross. Pull any end and watch the lamps.") }
    val sum = if (!pair) null else if (across) "${deg(z[picked[0]])} = ${deg(z[picked[1]])}" else "${deg(z[picked[0]])} + ${deg(z[picked[1]])} = 180°"
    Shore(say.say, Hue.dusk, m, more = say.more, foot = FOOT, pad = { val over = across && s.notches - at >= 2; if (over) { Sum(sum!!); Go("Put the lamps out", onClick = next) } else Bar { Turns(s, sel) { if (sum != null) Sum(sum, size = 19f) } } }) { w, h ->
        PondView(w, h, s, stage, t, sel = sel, onSel = { sel = it }, marked = picked.toSet(), grow = { grow.value }, says = { if (n >= 1 && it < z.size) deg(z[it]) else "" }, onHand = { if (it.lost && ask) lost = true },
            onCorner = if (!ask) null else { c -> if (!(across && s.notches - at >= 2)) { picked = if (picked.size == 2 || c in picked) listOf(c) else picked + c; if (picked.size == 2) at = s.notches; sounds.note(330.0 + 60 * c, 180, 0.2f) } }) } }

/** How far corner 0 must stand above the one beside it: any but 60°, which the first aim has already found. */
internal val APART4 = listOf(20, 40, 80, 100)
/**
 * The question turned round, for someone who knows the pond: the sizes are given, and the ropes are what is looked for. First every number is there, and trying is enough;
 * then only one corner is lit, and its neighbour has to be thought.
 */
@Composable
private fun Aim(stage: Stage, s: Ropes, t: androidx.compose.runtime.State<Float>, m: Modifier, next: () -> Unit) { var sel by remember { mutableIntStateOf(1) }; val by = remember { APART4.random(stage.rng) }; var blind by remember { mutableStateOf(false) }; var from by remember { mutableIntStateOf(s.notches) }; var shown by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; val dark = remember { Animatable(0f) }; val sounds = LocalSounds.current
    val z = s.sizes; val more = z[0] - z[1]; val right = if (blind) more == by else maxOf(z[0], z[1]) == 2 * minOf(z[0], z[1])
    LaunchedEffect(blind, shown) { val to = if (blind && !shown) 1f else 0f; if (stage.still) dark.snapTo(to) else dark.animateTo(to, tween(700)) }
    val say = if (!blind) when { shown && right -> Told("One third and two thirds of 180°.", "Look across the post: the same two again."); shown -> Told(if (more == 0) "These two are the same size." else "${deg(maxOf(z[0], z[1]))} is not twice ${deg(minOf(z[0], z[1]))}.", if (misses > 1) "Think of 180° in three equal parts." else "Pull until one is twice the other."); else -> Told("Make one corner twice as big as the corner beside it.") }
        else when { shown && right -> Told("Together 180°, and $by° apart."); shown -> Told("The one beside it is ${deg(z[1])}.", if (more == 0) "They are the same size, not $by° apart." else "So it is ${abs(more)}° ${if (more > 0) "bigger" else "smaller"}, not $by° bigger."); else -> Told("Make the lit corner $by° bigger than the one beside it.", if (misses > 1) "Take $by° from 180°, and halve what is left." else null) }
    fun look() { shown = true; if (right) sounds.good() else { misses++; sounds.thud() } }
    LaunchedEffect(s.notches) { if (!blind && shown && !right) shown = false }
    Shore(say.say, Hue.dusk, m, more = say.more, foot = FOOT, pad = { if (shown && (right || blind)) { Sum("${deg(z[0])} + ${deg(z[1])} = 180°"); Go(if (right) "Go on" else "Lamps out") { from = s.notches; shown = false; if (!right) Unit else if (blind) next() else { blind = true; misses = 0; s.lay(20, 110) } } }
        else Bar { Turns(s, sel) { Go(if (blind) "Light them" else "This is it", s.notches > from && !shown, onClick = ::look) } } }) { w, h ->
        PondView(w, h, s, stage, t, pulls = if (shown && (right || blind)) emptyList() else s.ends, sel = sel, onSel = { sel = it }, marked = if (blind) setOf(0) else if (shown && right) setOf(0, 1) else emptySet(), light = { c -> if (c == 0) 1f else 1f - dark.value }, dark = { dark.value }, says = { c -> if (!blind || shown || c == 0) deg(z[c]) else "" }) } }

/** Four numbers to choose from. Every one may be used again; two of them only a wrong rule would want. */
internal fun tray(a: Int, rng: Random) = listOf(a, 180 - a, 90, 360 - a).shuffled(rng)

/** One corner tells its size, and the other three are dark. A number dragged to a neighbour turns into what is left of 180°; later the learner must choose the numbers. */
@Composable
private fun Dark(stage: Stage, s: Ropes, t: androidx.compose.runtime.State<Float>, m: Modifier, alone: Boolean, next: () -> Unit) { val a = remember { var v: Int; do v = 10 * stage.rng.nextInt(3, 16) while (v in 80..100 || v == s.sizes[0]); v }; val told = remember { stage.rng.nextInt(4) }; val dark = remember { Animatable(0f) }; val sounds = LocalSounds.current; var hint by remember { mutableIntStateOf(0) }
    val first = remember { if (told % 2 == 0) a else 180 - a }; val here = remember { crossing(first) }; val turn = remember { near10(stage.turnFor(here, told)) }; val put = remember { mutableStateMapOf<Int, Int>() }; var lit by remember { mutableStateOf(false) }; var sum by remember { mutableStateOf<String?>(null) }; var odd by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }
    val size = here.sizes[told]; val nums = remember { if (alone) tray(size, stage.rng) else emptyList() }; val from = if (alone) nums.map { it to null } else (listOf(told) + put.keys.sortedBy { (it - told).mod(4) }).map { here.sizes[it] to it }; var held by remember { mutableIntStateOf(-1) }; var drag by remember { mutableStateOf<Offset?>(null) }; val full = put.size == 3; val right = full && (0..3).all { it == told || put[it] == here.sizes[it] }
    LaunchedEffect(Unit) { s.lay(turn, turn + first); stage.asked(); if (stage.still) dark.snapTo(1f) else dark.animateTo(1f, tween(1100)) }
    LaunchedEffect(lit) { if (stage.still) dark.snapTo(if (lit) 0f else 1f) else if (lit || tries > 0) dark.animateTo(if (lit) 0f else 1f, tween(900)) }
    fun give(i: Int, c: Int) { if (lit || c == told) return; val (v, src) = from.getOrNull(i) ?: return; if (alone) { put[c] = v; sounds.pop(); held = -1; return }
        if (c in put) return; if ((c - src!!) % 2 == 0) { odd = true; sounds.thud(); return }; odd = false; put[c] = 180 - v; sum = sumLine(180, listOf(v), 180 - v); held = -1; sounds.note(392.0 + 98 * put.size, 300, 0.22f) }
    fun light() { lit = true; if (alone && tries == 0) for (c in listOf((told + 1) % 4, (told + 2) % 4)) stage.answered(ask4(here, c, told), "${put[c]}", hints = hint, guess = 0.25, look = lookOf(here, turn.toDouble(), listOf(c)), stage = 2); tries++; if (right) sounds.good() else sounds.thud() }
    val bad = (1..3).map { (told + it) % 4 }.firstOrNull { put[it] != here.sizes[it] }
    val say = when { lit && right -> if (alone) Told("All four corners, from one number.") else Told("Nobody measured these three. They had no choice."); lit -> { val c = bad!!; val v = put[c]!!; Told("This corner has ${lampWord(here.sizes[c] / 10)}, not ${v / 10}.", "Beside ${deg(here.sizes[(c + 1) % 4])}, one side has room for ${deg(here.sizes[c])}.") }
        odd -> Told("Those two do not share a side. Give the number to a neighbour first."); full -> Told(if (alone) "Is every corner what it must be? Then light the lamps." else "Three corners, and nobody counted a lamp. Light them and see.")
        !alone && put.isEmpty() -> Told("Only one corner tells its size. Drag its number to a corner beside it."); !alone -> Told("One side of a straight rope is always 180°.", "Give a number to the next dark corner."); else -> Told("One corner tells its size. Give each dark corner its number.", if (hint > 0) hints(stage.depth)[hint - 1] else null) }
    Shore(say.say, Hue.dusk, m, more = say.more, foot = 58.dp, pad = { if (lit) Go(if (right) "Go on" else "Put it right") { if (right) next() else { (0..3).forEach { if (it != told && put[it] != here.sizes[it]) put.remove(it) }; lit = false } }
        else if (full) Go("Light the lamps", onClick = ::light) else if (sum != null) Sum(sum!!) else if (alone && hint < 3) Card(if (hint == 0) "A hint" else "One more hint", size = 15f) { hint++ } }) { w, h -> val dens = LocalDensity.current; val lay = with(dens) { Lay(w.toPx(), h.toPx(), density, 56.dp.toPx()) }; val cnt = if (lit) 0 else from.size
        fun tileAt(p: Offset) = (0 until cnt).firstOrNull { lay.tile(it, cnt).inflate(4 * lay.d).contains(p) } ?: -1
        PondView(w, h, s, stage, t, below = 56.dp, pulls = emptyList(), light = { c -> if (c == told || c in put && !alone && !lit) 1f - (if (c == told) 0f else dark.value * 0.65f) else 1f - dark.value }, dark = { dark.value }, says = { c -> if (c == told) deg(size) else if (lit) deg(here.sizes[c]) else put[c]?.let { deg(it) } ?: "" }, marked = if (lit && !right) setOf(bad!!) else emptySet(),
            onCorner = { c -> if (held >= 0) give(held, c) }, mine = { _, p -> if (lit) false else tileAt(p).also { if (it >= 0) held = it } >= 0 },
            onMine = { p, up, tap -> if (!up) drag = p else { drag = null; if (!tap && close(p, lay.c, lay.rim * 1.12f)) give(held, s.corner(dirOf(p - lay.c))) else if (!tap) held = -1 } },
            under = { l -> if (!lit && held >= 0) for (c in 0..3) if (c != told && (alone || c !in put)) wedge(l.c, 104 * l.u, s.at(c), s.open(c), Color.White.copy(alpha = 0.08f)) },
            over = { l, set -> for (i in 0 until cnt) { val r = l.tile(i, cnt); val moving = i == held && drag != null; tile(set, r, deg(from[i].first), from[i].second?.let { Lamp.entries[it] }, on = !moving, held = i == held && !moving) }; val p = drag; if (held in 0 until cnt && p != null) { val r = l.tile(held, cnt); tile(set, r.translate(p - r.center - Offset(0f, 34 * l.d)), deg(from[held].first), from[held].second?.let { Lamp.entries[it] }, true, true) } })
        if (!lit) Here { for (i in 0 until cnt) QuietSpot("Number ${deg(from[i].first)}" + if (i == held) ", held" else "", lay.tile(i, cnt).center, 50.dp) { held = i } } } }

/** One half comes loose. The far lamp stays where it was, and the corners across part. */
@Composable
private fun Snip(stage: Stage, s: Ropes, t: androidx.compose.runtime.State<Float>, m: Modifier, next: () -> Unit) { var sel by remember { mutableIntStateOf(1) }; var from by remember { mutableIntStateOf(0) }; var back by remember { mutableStateOf(false) }; val found = remember { mutableStateMapOf<Int, Boolean>() }; var last by remember { mutableIntStateOf(-1) }; var home by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val z = s.sizes
    fun snip() { if (s.cut || home) return; s.cut = true; from = s.notches; sounds.thud() }
    val apart = s.cut && s.notches - from >= 2 && z[0] != z[2]; var asked by remember { mutableStateOf(false) }; LaunchedEffect(apart, s.held) { if (apart && !s.held) asked = true }
    LaunchedEffect(z, back) { if (back && s.cut && z[0] == z[2]) { s.cut = false; home = true; sounds.good() } }
    val say = when { home -> Told("It clicks straight, and the twins agree again."); back -> Told("Two things still hold. Swing a half back until the rope is straight.")
        !s.cut -> Told("Cut the second rope where it meets the post."); !asked -> Told("Now it is two half ropes. Pull one of them, and watch its old twin."); last == 0 -> Told(if (z[0] == z[2]) "They match only by chance now. Pull a half again." else "Not any more: ${deg(z[0])} is across from ${deg(z[2])}. The twin stayed behind.", "What else is still true?")
        last == 1 -> Told("Yes: the long rope is still straight.", "One more thing is still true."); last == 2 -> Told("Yes: all the way round is still one full turn.", "One more thing is still true."); else -> Told("The twin stayed behind. What is still true?") }
    Shore(say.say, Hue.dusk, m, more = say.more, foot = 166.dp, pad = {
        val sum = when (last) { 1 -> "${deg(z[0])} + ${deg(z[1])} = 180°"; 2 -> z.joinToString(" + ") { deg(it) } + " = 360°"; else -> null }
        if (home) Go("Go on", onClick = next) else if (!s.cut) Go("Cut it", onClick = ::snip) else if (!asked) Bar { Turns(s, sel) {} } else if (back) { if (sum != null) Sum(sum, size = 19f); Bar { Turns(s, sel) {} } }
        else { if (sum != null) Sum(sum, size = 19f); Bar { for ((i, x) in listOf(0 to "Corners across match", 1 to "One side makes 180°", 2 to "All four make 360°")) if (i !in found) Card(x, size = 15f) { last = i; if (i > 0) { found[i] = true; sounds.pop(); if (1 in found && 2 in found) { back = true } } else sounds.thud() } } } }) { w, h ->
        PondView(w, h, s, stage, t, pulls = if (s.cut) listOf(1, 3) else emptyList(), sel = if (s.cut) sel else -1, onSel = { sel = it }, near = if (s.cut || home) 52f else 86f, says = { deg(z[it]) }, marked = if (asked && !home && last == 0) setOf(0, 2) else emptySet(), mine = { l, p -> !s.cut && !home && close(p, l.c, 34 * l.d) }, onMine = { _, up, _ -> if (up) snip() }, over = { l, _ -> if (!s.cut && !home) scissors(l.c + ray(s.up.at) * (30 * l.u), l.u, s.up.at) }) } }
private fun DrawScope.scissors(at: Offset, u: Float, rope: Double) { val e = ray(rope + 90); val n = ray(rope); for (k in listOf(1f, -1f)) { drawLine(Color(0xFFE9EEF5), at - e * (15 * u) + n * (4.5f * u * k), at + e * (17 * u) - n * (3.5f * u * k), 3.4f * u, StrokeCap.Round); drawCircle(Color(0xFFFF7A8A), 6 * u, at - e * (20 * u) + n * (6.5f * u * k), style = androidx.compose.ui.graphics.drawscope.Stroke(3 * u)) }; drawCircle(Hue.ink, 1.8f * u, at) }

/** The pond is gone and only lines are left, turned any way. Two words arrive, and then the learner stands alone. */
@Composable
private fun OnlyLines(stage: Stage, m: Modifier) { val q = remember { made { Make.allFour(stage.rng, stage.world, true, false) } }; val turn = remember { stage.turnFor(q.meet, 0) }; var step by remember { mutableIntStateOf(0) }; var off by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val g = Skin.ROPE.ground
    if (step == 4) return AskView(stage, remember { Make.near(stage.rng, stage.level().coerceIn(0.15, 0.45), stage.world) }) { stage.done(keep(q.meet)) }
    val say = when (step) { 0 -> if (off != null) Told("That corner is beside it. Go straight across the point.") else Told("Corners across are 'vertically opposite'.", "Tap the one opposite the marked corner."); 1 -> Told("They match. 'Vertically' comes from 'vertex', the point where lines meet.")
        2 -> if (off != null) Told("That one is across. Look for a corner that shares an arm with it.") else Told("Two corners that fill one side of a line are a 'linear pair'.", "Tap one that pairs with the marked corner."); else -> Told("Yes. A 'linear pair' always makes 180°.") }
    fun pick(c: Int) { if (c == 0 || step % 2 == 1) return; val good = if (step == 0) c == 2 else c != 2; if (good) { off = c; step++; sounds.good() } else { off = c; sounds.thud() } }
    Shore(say.say, Hue.dusk, m, lines = 3, more = say.more, foot = FOOT, pad = { if (step == 1) { Sum("${deg(q.meet.sizes[0])} = ${deg(q.meet.sizes[2])}"); Go("Go on") { step = 2; off = null } } else if (step == 3) { Sum("${deg(q.meet.sizes[0])} + ${deg(q.meet.sizes[1])} = 180°"); Go("Go on") { step = 4 } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 146f, d); val l = Lines.of(Offset(W / 2, H / 2), 138 * u, u, q.meet, turn, q.arms)
        Canvas(Modifier.fillMaxSize().testTag("lines").semantics { shows(l); contentDescription = "Two straight lines cross. Going round the point, the corners are 1, 2, 3 and 4. Corner 1 is marked: ${deg(q.meet.sizes[0])}." }.finger({ close(it, l.c, 150 * u) }, onUp = { p, tap -> if (tap) l.at(p)?.let(::pick) })) {
            wedge(l.c, 84 * u, l.dir(0), l.open(0), g.mark.copy(alpha = 0.32f)); off?.let { val k = if (step % 2 == 1) g.mark else g.ask; wedge(l.c, 84 * u, l.dir(it), l.open(it), k.copy(alpha = 0.26f)); arcLine(l.c, 84 * u, l.dir(it), l.open(it), k, 3 * u) }
            for ((a, b) in l.pairs) drawLine(Hue.cream, l.tip(a), l.tip(b), 3.6f * u, StrokeCap.Round); drawCircle(Hue.cream, 5 * u, l.c); told(l, 0, g, set, deg(q.meet.sizes[0])); if (step % 2 == 1) off?.let { number(l, it, set, deg(q.meet.sizes[it]), 22f, Hue.cream, g.patch) } }
        Here { for (c in 1..3) QuietSpot("Corner ${c + 1}", l.seat(set.box("90°", 22f, d), c), 48.dp) { pick(c) } } } }
