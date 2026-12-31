package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberSketch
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
import kotlin.math.sqrt

private val SAFFRON = Color(0xFFF58A1F); private val HONEY = Color(0xFFFFC04D); private val SLAB = Color(0xFF4A2300)
/** Any floor, pulled up layer by layer; then its top pinched to a point. [say] turns the finger's way into centimetres. */
@Composable internal fun PullScene(stage: Stage, floor: List<P>, tall: Double, top: Double, step: Any, room: Int, pinch: Boolean, live: Boolean, modifier: Modifier = Modifier, turn: Double = 24.0, onTall: (Double, Boolean) -> Unit, onTop: (Double, Boolean) -> Unit) = BoxWithConstraints(modifier) { val box = constraints.box(); val unit = px(); val pen = remember { Pen() }; val awake = rememberAwake(); var h by remember { mutableDoubleStateOf(if (stage.still) tall else 0.0) }; var k by remember { mutableDoubleStateOf(top) }
    val time = rememberFrames(awake = awake) { dt -> fun go(a: Double, b: Double) = if (stage.still || abs(a - b) < 0.004) b else a + (b - a) * (1 - exp(-12.0 * dt))
        h = go(h, tall); k = go(k, top) }
    val see = remember(box, floor, room) { val r = floor.maxOf { it.len }; val lift = 32.0; val scale = min(box.width * 0.90f / (2 * r), box.height * 0.90f / (room * cos(lift * PI / 180) + 2 * r * sin(lift * PI / 180))); See(Offset(box.width / 2, box.height / 2), scale.toFloat(), turn, lift, V3(0.0, 0.0, room / 2.0)) }
    Canvas(Modifier.fillMaxSize().testTag("pull").wakes(awake).semantics { contentDescription = "A block on your floor, ${tidy(tall)} cm tall${if (top < 0.01) ", its top pinched to a point" else if (top < 0.99) ", its top pinched smaller" else ""}." }
        .fingerFor(step, { live }, { at, by -> if (pinch) { val c = see.at(0.0, 0.0, tall); val was = (at - by - c).getDistance(); val now = (at - c).getDistance(); onTop((top + (now - was) / (see.k * 3)).coerceIn(0.0, 1.0), false) } else onTall((tall - by.y / (see.k * cos(see.lift * PI / 180))).coerceIn(0.0, room.toDouble()), false) }, { _, tapped -> if (tapped) { if (pinch) onTop(max(0.0, top - 0.25), true) else onTall(min(room.toDouble(), tall + 1), true) } else if (pinch) onTop(top, true) else onTall(tall, true) })) {
        val whole = h.toInt(); val part = h - whole; val line = SLAB.copy(alpha = 0.55f); val o = P.O
        // The paper, with the floor drawn on it.
        val g = 7.0; pen.a.poly(listOf(see.at(-g, -g, 0.0), see.at(g, -g, 0.0), see.at(g, g, 0.0), see.at(-g, g, 0.0))); drawPath(pen.a, Color(0x66FFFFFF)); for (i in -6..6) { edge(see, V3(i.toDouble(), -g, 0.0), V3(i.toDouble(), g, 0.0), Color(0x24465A10), 1f); edge(see, V3(-g, i.toDouble(), 0.0), V3(g, i.toDouble(), 0.0), Color(0x24465A10), 1f) }
        pen.a.rewind(); floor.forEachIndexed { i, p -> pen.a.go(see.at(p.x, p.y, 0.0), i == 0) }; pen.a.close(); drawPath(pen.a, SAFFRON)
        if (h > 0.01) { fun at(z: Double) = 1 + (k - 1) * z / h
            for (i in 0 until whole + (if (part > 0.01) 1 else 0)) { val a = i.toDouble(); val b = min(h, a + 1); slab(see, floor, a, b, at(a), at(b), if (i % 2 == 0) SAFFRON else HONEY, pen, line) }
            pen.a.rewind(); floor.forEachIndexed { i, p -> pen.a.go(see.at(p.x * k, p.y * k, h), i == 0) }; pen.a.close(); drawPath(pen.a, shaded(if (part > 0.01 && whole % 2 == 0 || part <= 0.01 && whole % 2 == 1) SAFFRON else HONEY, 0.92f)); drawPath(pen.a, line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f * unit)) } }
    // The arrows sway on a sheet of their own, so that a block of many walls is painted again only when it changes.
    if (live) Canvas(Modifier.fillMaxSize()) { val c = see.at(0.0, 0.0, h); val s = (sin(time.value * 3) * 3 + 20) * unit; val ink = Color(0xFF8A0F68)
            fun arrow(from: Offset, to: Offset) { val u = (to - from) / (to - from).getDistance(); val n = Offset(-u.y, u.x); drawLine(ink, from, to, 3.4f * unit, StrokeCap.Round); for (q in listOf(n, -n)) drawLine(ink, to, to - u * (9 * unit) + q * (7 * unit), 3.4f * unit, StrokeCap.Round) }
            if (pinch && top > 0.02) { for (q in listOf(-1f, 1f)) { val r = floor.maxOf { p -> (see.at(p.x * k, p.y * k, h).x - c.x) * q }; val tip = min(r + s * 0.5f, min(c.x, size.width - c.x) - 32 * unit); arrow(c + Offset(q * (tip + 26 * unit), 0f), c + Offset(q * tip, 0f)) } } else if (!pinch && tall < room) arrow(c + Offset(0f, 4 * unit), c + Offset(0f, -14 * unit - s)) } }
/** One layer of a block: the walls that face us, from [z1] to [z2], the floor shrunk to [a] below and [b] above. */
private fun DrawScope.slab(see: See, floor: List<P>, z1: Double, z2: Double, a: Double, b: Double, color: Color, pen: Pen, line: Color) { val turned = twiceSigned(floor) > 0; val n = floor.size
    val walls = floor.indices.map { i -> if (turned) floor[i] to floor[(i + 1) % n] else floor[(i + 1) % n] to floor[i] }.mapNotNull { (p, q) -> val v = V3(p.x * a, p.y * a, z1); val w = V3(q.x * a, q.y * a, z1); val x = V3(q.x * b, q.y * b, z2); val y = V3(p.x * b, p.y * b, z2); val out = (w - v) cross (y - v); if (out dot see.toward > 0) Triple(listOf(v, w, x, y), out.unit, see.near((v + w) / 2.0)) else null }.sortedBy { it.third }
    val soft = floor.size > 12
    for ((ps, out, _) in walls) { pen.a.rewind(); ps.forEachIndexed { i, p -> pen.a.go(see.at(p), i == 0) }; pen.a.close(); drawPath(pen.a, shaded(color, see.light(out))); if (!soft) drawPath(pen.a, line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx())) else { drawPath(pen.a, shaded(color, see.light(out)), style = androidx.compose.ui.graphics.drawscope.Stroke(1f)); edge(see, ps[0], ps[1], line, 1.2f) } } }

private enum class Lift { TWICE, DOUBLED, DRAW, PULL, GOAL, GUESS, PINCH }
private val PICKS = listOf(Outline.ELL, Outline.ARROW, Outline.HOUSE, Outline.TEE, Outline.LEAF)
/** Way 3. Draw any floor and pull it up: each centimetre lays one more of the same layer. Pinch the top to a point, and a third is left, whatever was drawn. */
@Composable internal fun PullWay(stage: Stage) { val air = Air.TABLE; val deep = stage.depth >= 2; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val road = if (deep) listOf(Lift.TWICE, Lift.DOUBLED, Lift.DRAW, Lift.GOAL, Lift.GUESS, Lift.PINCH) else listOf(Lift.DRAW, Lift.PULL, Lift.GOAL, Lift.GUESS, Lift.PINCH)
    var n by remember { mutableIntStateOf(0) }; val at = road[n]; val ell = remember { Outline.ELL.let { o -> val m = middle(o); o.map { P(it.x - m.x, it.y - m.y) } } }; var floor by remember { mutableStateOf(ell) }; var own by remember { mutableStateOf(false) }; var tall by remember { mutableDoubleStateOf(if (deep) 3.0 else 0.0) }; var top by remember { mutableDoubleStateOf(1.0) }; var guess by remember { mutableStateOf("") }; var tried by remember { mutableStateOf<Int?>(null) }; var odd by remember { mutableStateOf<Flaw?>(null) }; val sketch = rememberSketch(); val turn = remember { 20.0 + stage.rng.nextInt(0, 14) }
    val f = (abs(twiceSigned(floor)) / 2).roundToInt(); val layers = (tall + 0.03).toInt(); val goal = remember(n) { listOf(4, 5, 6, 7).filter { it != tall.roundToInt() }.random(stage.rng) }; fun skin(h: Double) = (2 * f + rim(floor) * h).roundToInt()
        val left = pinched(f.toDouble(), tall, top)
    fun next() { n++; tried = null; when (road[n]) { Lift.DRAW -> { tall = 0.0; sketch.clear() }; Lift.GOAL -> if (deep) tall = 1.0; else -> {} } }
    fun take(ps: List<P>, mine: Boolean) { floor = ps; own = mine; sounds.pop(); next() }
    val say = when (at) { Lift.TWICE -> "Pull this block 'twice' as tall. What doubles: what it holds, or its skin?"
        Lift.DOUBLED -> if (tall < 6) "Pull it up from 3 cm to 6 cm." else if (guess == "fill") "What it holds doubles, as you said. The skin does not: floor and lid stay." else "Only what it holds doubles. The walls grow, but floor and lid stay."
        Lift.DRAW -> if (odd == Flaw.SMALL) "That is a very small floor. Draw it bigger." else if (odd == Flaw.CROSSED) "The line runs over itself. Go round just once, without crossing it." else if (odd == Flaw.OPEN) "The line is still open. Go once round, back to where you began." else if (deep) "Now draw a floor of your own: any shape, one closed line." else "Draw a floor: any shape at all, in one closed line."
        Lift.PULL -> if (layers == 0) "Pull it up." else if (layers < 3) "Each centimetre lays one more of the 'same layer'." else "Floor × height, whatever the shape."
        Lift.GOAL -> if (tried == null) "Make it hold '${f * goal} ml'. How tall must it be?" else if (tried == goal) "'$goal layers' of $f: that is it." else "${if (tried == 1) "1 layer" else "$tried layers"} of $f make ${f * tried!!} ml. We want ${f * goal}."
        Lift.GUESS -> "Next, the top shrinks to a 'point'. How much of ${f * tall.roundToInt()} ml is left?"
        Lift.PINCH -> if (top > 0) "Pinch the top together." else if (guess == "third") "A 'third' is left, as you said, whatever the floor." else "A 'third' is left, not ${if (guess == "half") "a half" else "a quarter"}. It is so for every floor." }
    val sum = when (at) { Lift.TWICE -> "holds $f × 3 = ${f * 3} ml, skin ${skin(3.0)} cm²"; Lift.DOUBLED -> "holds ${f * layers} ml, skin ${skin(layers.toDouble())} cm²"; Lift.PULL -> if (layers == 0) "floor: $f cm²" else if (layers <= 3) List(layers) { "$f" }.joinToString(" + ") + (if (layers > 1) " = ${f * layers}" else "") + " ml" else "$f × $layers = ${f * layers} ml"; Lift.GOAL -> if (tried == null) "$f in each layer" else "$f × $tried = ${f * tried!!} ml"; Lift.GUESS -> "$f × ${tall.roundToInt()} = ${f * tall.roundToInt()} ml"; Lift.PINCH -> if (top > 0) "${left.roundToInt()} ml" else "$f × ${tall.roundToInt()} ÷ 3 = ${tidy(left)} ml"; else -> null }
    val pull: (Double, Boolean) -> Unit = { h, end -> val was = layers; tall = if (end) h.roundToInt().toDouble().coerceAtLeast(if (at == Lift.DOUBLED) 3.0 else 0.0) else h.coerceAtLeast(if (at == Lift.DOUBLED) 3.0 else 0.0); if ((tall + 0.03).toInt() != was) { sounds.note(300.0 + 45 * tall); buzz() }; tried = null }
    val live = at == Lift.PULL || at == Lift.GOAL && tried != goal || at == Lift.DOUBLED && tall < 6 || at == Lift.PINCH && top > 0
    Place(say, air, high = 134, pad = { when (at) {
        Lift.TWICE -> Reach { for ((id, text) in listOf("fill" to "What it holds", "skin" to "The skin", "both" to "Both")) Soft(text, air) { guess = id; next() } }
        Lift.DOUBLED -> Reach { if (tall < 6) Soft("1 cm up", air) { pull(tall + 1, true) }; Go("Now my own", tall >= 6) { next() } }
        Lift.DRAW -> Soft("Pick one for me", air) { val o = PICKS.random(stage.rng); val m = middle(o); take(o.map { P(it.x - m.x, it.y - m.y) }, false) }
        Lift.PULL -> Reach { if (tall < 8) Soft("1 cm up", air) { pull(tall + 1, true) }; Go("Next", layers >= 3 && tall % 1.0 == 0.0) { next() } }
        Lift.GOAL -> if (tried == goal) Go("Now pinch it") { next() } else Reach { Soft("1 cm down", air, enabled = tall >= 1) { pull(max(0.0, tall - 1), true) }; Soft("1 cm up", air, enabled = tall < 8) { pull(min(8.0, tall + 1), true) }; Go("Fill it", tall >= 1 && tall % 1.0 == 0.0 && tried == null) { tried = tall.roundToInt(); if (tried == goal) sounds.good() else sounds.thud() } }
        Lift.GUESS -> Reach { for ((id, text) in listOf("half" to "Half", "third" to "A third", "quarter" to "A quarter")) Soft(text, air) { guess = id; next() } }
        Lift.PINCH -> if (top > 0) Soft("Pinch", air) { top = max(0.0, top - 0.25) } else Go("Keep this") { stage.done(Keep.pull(own, f, tall.roundToInt())) } } }) {
        if (at == Lift.DRAW) BoxWithConstraints(Modifier.fillMaxSize().padding(14.dp)) { val w = 10.0; val h = w * constraints.maxHeight / constraints.maxWidth; SketchPad({ d -> val g = floorOf(d, sketch.strokes.flatten()); odd = g.flaw; if (g.flaw == null) take(g.outline, true) }, Modifier.fillMaxSize(), sketch, Span(P(0.0, 0.0), P(w, h)), one = true, color = SAFFRON, width = 5.dp, says = "Paper for your floor", under = { p -> val c = Color(0x33465A10); for (i in 0..10) drawLine(c, p.at(P(i.toDouble(), 0.0)), p.at(P(i.toDouble(), h)), 1.dp.toPx()); var y = 0.0; while (y <= h) { drawLine(c, p.at(P(0.0, y)), p.at(P(w, y)), 1.dp.toPx()); y += 1 } }) }
        else PullScene(stage, floor, tall, top, n, if (at == Lift.PINCH || at == Lift.GUESS) max(4, tall.roundToInt()) else 8.let { if (at == Lift.TWICE || at == Lift.DOUBLED) 6 else it }, at == Lift.PINCH, live, Modifier.fillMaxSize(), turn, pull) { k, end -> top = if (end && k < 0.12) 0.0 else k; if (top == 0.0) sounds.good() }
        if (sum != null) Box(Modifier.align(Alignment.TopCenter)) { Sum(sum, air) } } }
