package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min

private object Court { val ground = Brush.verticalGradient(listOf(Color(0xFFF7EAD6), Color(0xFFE6CFAE))); val ink = Color(0xFF3A2A20); val stone = Color(0xFFB9A48C); val stoneLow = Color(0xFF8D7861); val string = Color(0xFFC2326B); val string2 = Color(0xFF1C6E8C); val grass = Brush.verticalGradient(listOf(Color(0xFFE9F0D2), Color(0xFFC6DAA2))) }

/** The idea where no crossing is drawn: a pillar nobody can get into, and then paths that leave a well, or sticks tied at one point. */
@Composable
internal fun ProveIt(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val sticks = remember { stage.depth >= 3 || stage.depth == 2 && stage.rng.nextBoolean() }; val p = remember { Prove4.pillar(stage.rng) }
    when { step == 0 -> PillarTask(stage, p) { step = 1 }; sticks -> SticksTask(stage) { stage.done(keep(it)) }; else -> PathsTask(stage) { stage.done(keep(crossing(p.corner))) } } }

@Composable private fun ColumnScope.Number(typed: String, onType: (String) -> Unit, light: Boolean = false, done: () -> Unit) { Bar { Slip(typed, light); Go("Done", (typed.toIntOrNull() ?: 0) in 1..360, light, 96.dp, done) }; Digits(typed) { onType(it.trimStart('0')) } }

@Composable
private fun PillarTask(stage: Stage, p: Pillar, next: () -> Unit) { val m = remember { Meet(listOf(p.corner, p.out, p.loose, p.out), listOf(0 to 2, 1 to 3)) }; val turn = remember { stage.turnFor(m, 0) }; var second by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val run = remember { Animatable(0f) }; val lay = remember { Animatable(0f) }
    LaunchedEffect(second) { stage.asked(); if (stage.still) run.snapTo(1f) else { run.snapTo(0f); run.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) } }; LaunchedEffect(said) { if (said != null) { if (stage.still) lay.snapTo(1f) else lay.animateTo(1f, tween(650)) } else lay.snapTo(0f) }
    val want = if (second) p.loose else p.corner; fun done() { val v = typed.toInt(); said = v; stage.answered(Small("all-four", if (second) 0.05 else 0.15, "$want", if (second) mapOf(Bug.ACROSS to "${180 - want}") else mapOf(Bug.NEIGHBOUR to "${p.out}", Bug.TOTAL to "${360 - p.out}")), "$v", look = lookOf(m, turn, listOf(if (second) 2 else 0)), stage = 2); if (v == want) sounds.good() else sounds.thud() }
    val say = when { said != null && said != want -> Told(meant(said!!, want), if (second) "Straight on from both walls, so they match." else "The two share one side of a line: 180°."); said != null -> Told(if (second) "Yes. Each string carries on a wall, so the gap matches the corner." else "Yes. The string carries the wall on, so the two share 180°."); second -> Told("How wide is the gap between the two loose ends?", "Now the other wall has a string too."); else -> Told("Nobody can get inside this stone pillar, so how wide is its corner?", "A string runs on straight along one wall.") }
    Shore(say.say, Court.ground, light = false, more = say.more, lines = 3, ink = Court.ink, foot = 166.dp, pad = { if (said != null) { Sum(if (second) "${deg(want)} = ${deg(p.corner)}" else sumLine(180, listOf(p.out), want), false); Go("Go on", light = false) { if (second) next() else { second = true; said = null; typed = "" } } } else Number(typed, { typed = it }, done = ::done) }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 140f, d); val c = Offset(W / 2, H / 2)
        Canvas(Modifier.fillMaxSize().testTag("pillar").semantics { shows(p); contentDescription = "A stone pillar seen from above. A string along one wall runs on past the corner, ${deg(p.out)} from the other wall." }) { val a = ray(turn); val b = ray(turn + p.corner); val r = 128 * u; val body = scrap.apply { rewind(); moveTo(c.x, c.y); val q = c + a * r; lineTo(q.x, q.y); val s = c + ray(turn + p.corner / 2.0) * (r * 1.05f); lineTo(s.x, s.y); val e = c + b * r; lineTo(e.x, e.y); close() }
            // The pillar is cut off by the picture, not by a wall: only the two walls at the corner count.
            inside(body) { drawRect(Court.stone); var x = -W; while (x < 2 * W) { drawLine(Court.stoneLow.copy(alpha = 0.45f), Offset(x, 0f), Offset(x + H, H), 1.6f * u); x += 11 * u } }
            drawLine(Court.stoneLow, c, c + a * r, 6 * u, StrokeCap.Round); drawLine(Court.stoneLow, c, c + b * r, 6 * u, StrokeCap.Round); fun off(k: Offset, side: Float) = Offset(-k.y, k.x) * (side * 5 * u)
            fun string(along: Offset, side: Float, color: Color, k: Float) { val o = off(along, side); val s = c + along * r + o; val e = c - along * (112 * u) * k.toDouble() + o * (1f); drawLine(color, s, mix(s, e, 1f), 2.8f * u, StrokeCap.Round); drawCircle(color, 5 * u, e); drawCircle(color, 4 * u, s) }
            string(a, 1f, Court.string, if (second) 1f else run.value); if (second) string(b, -1f, Court.string2, run.value)
            val g = Ground(Court.ground, false, Color(0xE6FFFFFF), Court.ink, Court.string, Color(0xFFB5305F)); val l = Lines.of(c, r, u, m, turn, side = 8f); val i = if (second) 2 else 0
            if (run.value > 0.9f) { if (!second) { arcLine(c, 40 * u, l.dir(1), l.open(1), Court.string, 3 * u); number(l, 1, set, deg(p.out), 21f, Court.ink, Color(0xE6FFFFFF)) } else number(l, 0, set, deg(p.corner), 20f, Court.ink, Color(0xE6FFFFFF)) }
            if (said != null) cloth(c, 82 * u, u, l.dir(i), l.open(i), said!!.toDouble(), g.ask.copy(alpha = 0.5f), lay.value) else arcLine(c, 56 * u, l.dir(i) + 3, l.open(i) - 6, g.ask, 3 * u); number(l, i, set, if (said != null) deg(want) else "?", 23f, Color.White, g.ask) } } }

/** Four paths leave a well, and only the gaps between them are known. Whether one runs straight on must be worked out; the picture shows the order and nothing more. */
@Composable
private fun PathsTask(stage: Stage, next: () -> Unit) { val some = remember { stage.rng.nextInt(3) > 0 }; val p = remember { Prove4.paths(stage.rng, some) }; var on by remember { mutableStateOf(listOf<Int>()) }; var said by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val answer = p.straight.firstOrNull()?.let { "${it.first + 1} and ${it.second + 1}" } ?: "none"; val open = remember { Animatable(0f) }
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(said) { if (said != null) { if (stage.still) open.snapTo(1f) else open.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) } }
    fun give(s: String) { if (said != null) return; said = s; stage.answered(Small("can-it-be-known", 0.6, answer), s, guess = 1 / 7.0, stage = 3); if (s == answer) sounds.good() else sounds.thud() }
    fun between(a: Int, b: Int) = (a until b).map { p.gaps[it] }
    val right = said == answer; val pair = p.straight.firstOrNull() ?: said?.takeIf { it != "none" }?.let { it[0].digitToInt() - 1 to it.last().digitToInt() - 1 } ?: (0 to 2)
    val say = when { said == null -> (if (on.isEmpty()) Told("Four paths leave a well. Do two of them make one straight path?") else Told("Path ${on[0] + 1}, and which other one runs straight on from it?")); right -> Told(if (answer == "none") "Right. No gaps side by side make 180°, so no path runs straight on." else "Right. The gaps between paths $answer make 180°."); answer == "none" -> Told("Those two bend a little at the well. No gaps side by side make 180°."); said == "none" -> Told("Paths $answer do: the gaps between them make 180°."); else -> Told("Those two bend at the well. Paths $answer are the straight one.") }
    Shore(say.say, Court.grass, light = false, more = say.more, lines = 3, ink = Court.ink, foot = 112.dp, pad = { if (said != null) { val g = between(pair.first, pair.second); Sum(g.joinToString(" + ") { deg(it) } + " = " + deg(g.sum()), false); Go("Go on", light = false, onClick = next) } else Card("No two do") { give("none") } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val row = min(H / 4.6f, 74 * d); val top = H / 2 - 2 * row; val sign = { i: Int -> Offset(W / 2 - 62 * d, top + (i + 0.5f) * row) }
        fun pick(i: Int) { if (said != null) return; on = if (i in on) on - i else on + i; sounds.note(330.0 + 40 * i, 140, 0.2f); if (on.size == 2) give(on.sorted().let { "${it[0] + 1} and ${it[1] + 1}" }) }
        Canvas(Modifier.fillMaxSize().testTag("paths").semantics { shows(p); contentDescription = "Turning at the well: " + (0..3).joinToString { "path ${it + 1}, then ${deg(p.gaps[it])}" } + ", and path 1 again." }.finger({ said == null }, onUp = { at, tap -> if (tap) (0..3).firstOrNull { close(sign(it), at, 40 * d) || kotlin.math.abs(at.y - sign(it).y) < 24 * d && at.x < W / 2 }?.let(::pick) })) {
            val k = open.value; if (k < 0.5f) { val al = 1 - 2 * k; val x = W / 2 + 34 * d; drawLine(Color(0xFF8B7355).copy(alpha = al), Offset(x, sign(0).y), Offset(x, sign(3).y + row * 0.62f), 2 * d, pathEffect = dashed(6 * d, 6 * d))
                for (i in 0..3) { val y = sign(i).y; signpost(sign(i), d, i in on, al); word(set, "path ${i + 1}", sign(i), 17f, Color.White.copy(alpha = al)); drawCircle(Color(0xFF8B7355).copy(alpha = al), 5 * d, Offset(x, y)); val g = Offset(x + 4 * d, y + row / 2); tag(set, "turn ${deg(p.gaps[i])}", g + Offset(26 * d, 0f), 18f, Court.ink, Color(0xCCFFFFFF), al) }; word(set, "back to path 1", Offset(x + 6 * d, sign(3).y + row * 0.62f + 14 * d), 15f, Court.ink.copy(alpha = 0.85f * al), false) }
            else { val al = 2 * k - 1; val u = fitU(W, H, 150f, d); val c = Offset(W / 2, H / 2); val l = Lines(c, 116 * u * al, u, p.gaps.runningFold(24.0) { a, g -> a + g }.dropLast(1), emptyList(), side = 8.5f); for (i in 0..3) { val hot = i == pair.first || i == pair.second; drawLine(Color(0xFFB99A6B), c, l.tip(i), (if (hot) 17 else 13) * u, StrokeCap.Round); drawLine(if (hot) (if (p.straight.isNotEmpty()) Color(0xFFFFF0C2) else Color(0xFFFFD9CC)) else Color(0xFFE5D2AC), c, l.tip(i), (if (hot) 12 else 9) * u, StrokeCap.Round) }; drawCircle(Court.stoneLow, 15 * u, c); drawCircle(Color(0xFF4F8FB0), 9.5f * u, c); for (i in 0..3) { number(l, i, set, deg(p.gaps[i]), 18f, Court.ink, Color(0xCCFFFFFF)); tag(set, "${i + 1}", c + ray(l.dir(i)) * (133 * u), 18f, Color.White, Color(0xFF7A5236)) } } }
        if (said == null) Here { for (i in 0..3) QuietSpot("Path ${i + 1}" + if (i in on) ", chosen" else "", sign(i), 48.dp) { pick(i) } } } }
private fun DrawScope.signpost(at: Offset, d: Float, on: Boolean, alpha: Float) { val s = Size(98 * d, 36 * d); val p = scrap.apply { rewind(); moveTo(at.x - s.width / 2, at.y - s.height / 2); lineTo(at.x + s.width / 2 - 8 * d, at.y - s.height / 2); lineTo(at.x + s.width / 2 + 8 * d, at.y); lineTo(at.x + s.width / 2 - 8 * d, at.y + s.height / 2); lineTo(at.x - s.width / 2, at.y + s.height / 2); close() }; drawPath(p, (if (on) Color(0xFFC2326B) else Color(0xFF7A5236)).copy(alpha = alpha)); if (on) drawPath(p, Hue.gold.copy(alpha = alpha), style = Stroke(3 * d, join = StrokeJoin.Round)) }

/** Three straight sticks tied at one point, told in words. Then one of them snaps at the knot. */
@Composable
private fun SticksTask(stage: Stage, next: (Meet) -> Unit) { val m = remember { Prove4.sticks(stage.rng) }; val a = m.sizes[0]; val r = m.sizes[2]; var second by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo(); val open = remember { Animatable(0f) }; val swing = remember { Animatable(0f) }; val want = if (second) "2" else "$r"
    LaunchedEffect(second) { stage.asked() }; LaunchedEffect(said) { if (said != null) { val x = if (second) swing else open; if (stage.still) x.snapTo(1f) else x.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) } }
    fun give(s: String) { said = s; stage.answered(if (second) Small("half-rope", 0.65, "2", mapOf(Bug.BENT to "4")) else Small("three-through", 0.55, "$r", mapOf(Bug.NEIGHBOUR to "$a", Bug.LINE to "${180 - a}", Bug.TOTAL to "${360 - 2 * a}")), s, guess = if (second) 0.25 else 0.0, stage = 3); if (s == want) sounds.good() else sounds.thud() }
    val say = when { said == null && !second -> Told("Three straight sticks cross, and corners 1 and 2 are ${deg(a)} each.", "Going round, how wide is corner 3?"); said == null -> Told("One stick snaps at the knot, and one half swings a little.", "How many of the six corners change?"); !second -> Told(if (said == want) "Yes: those three share one side of a stick." else meant(said!!.toInt(), r), if (said == want) null else "Those three share one side of a stick."); else -> Told(if (said == want) "Yes: only the two beside that half. Its twin stayed in place." else "Only the two beside that half change. Its twin stayed in place.") }
    Shore(say.say, Court.ground, light = false, more = say.more, lines = 3, ink = Court.ink, foot = 166.dp, pad = { if (said != null) { Sum(if (second) "one opens as the other closes" else sumLine(180, listOf(a, a), r), false, if (second) 18f else 23f); Go("Go on", light = false) { if (second) next(m) else { second = true; said = null; typed = "" } } } else if (second) Bar { for (n in listOf("1", "2", "4", "6")) Card(n, size = 22f) { give(n) } } else Number(typed, { typed = it }) { give(typed) } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 146f, d); val c = Offset(W / 2, H / 2)
        Canvas(Modifier.fillMaxSize().testTag("sticks").semantics { shows(m); contentDescription = if (said == null && !second) "Three sticks tied in the middle, still lying together in a bundle" else "Three sticks tied in the middle. Corners, going round: " + m.sizes.joinToString { deg(it) } }) { val k = open.value
            // Before the first answer the sticks lie as a bundle, so nothing can be read from them.
            val dirs = m.rays.mapIndexed { i, x -> val half = x % 180; val shut = 20 + 3.0 * (half.let { m.rays.take(3).indexOf(it) }) + (if (i >= 3) 180 else 0); mix(shut, 20.0 + x, k) + if (i == 4) 16.0 * swing.value else 0.0 }; val l = Lines(c, 128 * u, u, dirs, if (second) listOf(0 to 3, 2 to 5) else listOf(0 to 3, 1 to 4, 2 to 5), side = Skin.WOOD.side); if (second && said != null) for (i in 3..4) wedge(c, 88 * u, l.dir(i), l.open(i), Color(0x44B5305F)); if (second && said != null) drawLine(Color(0x55704020), c, c + ray(l.dir(1) + 180) * (124 * u), 3 * u, pathEffect = dashed(6 * u, 6 * u))
            lines(l, Skin.WOOD); drawCircle(Court.string, 9 * u, c); for (x in -1..1) drawLine(Color(0xFFF3B7CC), c + Offset(-7 * u, x * 4 * u - 2 * u), c + Offset(7 * u, x * 4 * u + 2 * u), 1.6f * u); if (k > 0.95f) { val v = if (second && said != null && swing.value > 0.9f) m.sizes.mapIndexed { i, s -> if (i == 3) s + 16 else if (i == 4) s - 16 else s } else m.sizes; for (i in 0..5) number(l, i, set, deg(v[i]), 18f, Court.ink, Color(0xE6FFFFFF)) } } } }
