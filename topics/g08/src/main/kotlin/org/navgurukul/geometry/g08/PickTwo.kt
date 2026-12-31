package org.navgurukul.geometry.g08

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// You pick two. Who picks the third? Two sides go up from the ground line and vanish under a cloth. Their corner is settled before anyone sees it.

private val KRAFT = Brush.verticalGradient(listOf(Color(0xFFE9D3AE), Color(0xFFDDC194))); private val COAL = Color(0xFF3A3532); private val CLOTH = Color(0xFFFBF4EA); private val CHECK = Color(0xFFC94A4A); private val CHALK = Color(0xFF1F5FA8)

/** One order: what the learner must bring about before the cloth lifts. */
internal enum class Task { FREE, TOP, WIDE, /** Two equal corners at the ground, and a top that is told. */ TWINS, SAME, /** One side stands; the other must just not meet it. */ NEVER }
/** Whether [a] and [b] at the ground fill the order. By eye alone the top may be [slack] degrees off. */
internal fun filled(task: Task, a: Int, b: Int, goal: Int, slack: Double = 0.0): Boolean { val top = 180 - a - b; return when (task) { Task.FREE -> top >= 10; Task.TOP -> top >= 10 && abs(top - goal) <= slack; Task.WIDE -> a > 90 && b > 90; Task.TWINS -> a == b && top == goal; Task.SAME -> a == 60 && b == 60; Task.NEVER -> top == 0 } }

/** The angle of a corner drawn in one stroke, up and down again; null when the stroke is hardly bent. */
internal fun bend(stroke: List<P>): Double? { if (stroke.size < 3) return null; val a = stroke.first(); val b = stroke.last(); if (a far b < 6) { val c = stroke.maxBy { it far a }; return if (c far a < 20) null else 5.0 }; val c = stroke.maxBy { gap(it, a, b) }; return if (gap(c, a, b) < 6) null else angle(a, c, b) }
/** The corner a stroke makes with the ground at the foot it starts from, in fives: which foot (0 left, 1 right) and how many degrees. A tap points the side at that place. */
internal fun sideOf(stroke: List<P>, a: P, b: P): Pair<Int, Int>? { val first = stroke.first(); val end = stroke.last(); val tap = stroke.all { it far first < 9 }; val far = if (tap) first else if (min(first far a, first far b) <= min(end far a, end far b)) end else first; val near = if (far === end) first else end; val left = if (tap) far.x < (a.x + b.x) / 2 else near far a < near far b; val f = if (left) a else b
    if (far.y - f.y < 12 || far far f < 24) return null; val dir = (far - f).dir; return (if (left) 0 else 1) to ((if (left) dir else 180 - dir) / 5).roundToInt().times(5).coerceIn(30, 140) }

/** Depth 1 and 2: any two sides, then a top to order. Depth 3 turns the question round: the top is told, and what stands at the ground must be found. */
@Composable
internal fun PickWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; val deep = stage.depth >= 3; val tasks = remember { if (deep) listOf(Task.TWINS, Task.SAME, Task.NEVER) else listOf(Task.FREE, Task.TOP, Task.WIDE) }; var example by remember { mutableStateOf("") }
    if (round == 3) { val q = remember { if (deep) Make.share(stage.rng, words = false) else Make.can(stage.rng, near = false, two = true) }; AskView(stage, q) { stage.done(Keep.pick(example)) }; return }
    androidx.compose.runtime.key(round) { PickOne(stage, tasks[round]) { a, b -> if (round == 0) example = "180° − $a° − $b° = ${180 - a - b}°"; round++ } } }

@Composable
private fun PickOne(stage: Stage, task: Task, next: (Int, Int) -> Unit) { val numbers = stage.depth >= 2; val free = task == Task.FREE; val goal = remember { when { task == Task.TWINS -> listOf(20, 40, 50, 80, 100).random(stage.rng); stage.depth == 1 -> 90; else -> listOf(40, 50, 90, 100).random(stage.rng) } }; val stands = remember { if (task == Task.NEVER) listOf(50, 55, 65, 70, 75).random(stage.rng) else null }
    var left by remember { mutableStateOf(stands) }; var right by remember { mutableStateOf<Int?>(null) }; var said by remember { mutableStateOf<Int?>(null) }; var drawn by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var wrote by remember { mutableStateOf<Int?>(null) }; var up by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; /** Whether the corner drawn on the cloth is the learner's own. */ var own by remember { mutableStateOf(false) }
    val sounds = LocalSounds.current; val sketch = rememberSketch(); val a = left; val b = right; val both = a != null && b != null; val top = if (both) 180 - a!! - b!! else 0; val meets = both && top >= 10; val ok = when (task) { Task.WIDE -> both && a!! > 90 && b!! > 90; Task.NEVER -> both; else -> meets }
    val asks = free && numbers; val right2 = both && filled(task, a!!, b!!, goal, if (numbers) 0.0 else stage.slack(Sense.ANGLE, goal.toDouble())); val off = if (said == null) 0 else said!! - top
    fun lift() { up = true; drawn = true; sounds.note(420.0, 180); if (free) { if (own) stage.estimated(Sense.ANGLE, said!!.toDouble(), top.toDouble()) } else if (right2) sounds.good() else sounds.thud() }
    fun lean(i: Int, by: Int) { note = ""; if (i == 0) left = (left!! + by).coerceIn(30, 140) else right = (right!! + by).coerceIn(30, 140); sounds.note(560.0, 60) }
    val say = when { up -> when (task) { Task.FREE -> if (wrote != null && wrote != top) "$a° and $b° use ${a!! + b!!}° of the 180°. That leaves '$top°', not $wrote°." else (if (abs(off) <= 5) (if (own) "Your corner fits. " else "It fits. ") else if (own) "Yours was ${if (abs(off) <= maxOf(10.0, stage.slack(Sense.ANGLE, top.toDouble()))) "a little " else ""}'${if (off > 0) "wider" else "sharper"}'. " else "") + "The two at the ground 'settled' this one."
        Task.TOP -> if (right2) (if (goal != 90) "There it is: '$goal°', made without seeing it." else if (top == 90) "There it is: a 'square' corner, made without seeing it." else "Nearly square: just a little '${if (top > 90) "wider" else "sharper"}'.") else if (!numbers) (if (top < goal) "The top is 'sharper' than square. Lean the sides 'lower'." else "The top is 'wider' than square. Stand the sides up 'more'.") else "The top is $top°. The ground corners must leave '$goal°' of 180°."
        Task.TWINS -> if (right2) "The top is '$goal°', and both others are $a°." else if (a != b) "The two at the ground are $a° and $b°: 'not' equal yet." else "Equal, but they leave '$top°' for the top, not $goal°."
        Task.SAME -> if (right2) "All three are '60°': 180°, shared in three." else "They are $a°, $b° and $top°. Not all the 'same' yet."
        Task.NEVER -> if (right2) "Side by side, they 'never' meet: nothing is left for a third." else if (top > 0) "They still 'meet', with $top° at the top. Open it more." else "They never meet, but a 'smaller' corner would do it too."; else -> "They lean 'away' and never meet. Nothing is left for a third." }
        note.isNotEmpty() -> note; !both -> when (task) { Task.FREE -> if (a != null || b != null) "Now a side from the other white dot." else if (numbers) "Pick two corners: draw a side up from each 'white dot'." else "Draw a side up from each 'white dot', to meet under the cloth."; Task.TOP -> "The hidden top must be ${if (goal == 90) "a 'square' corner, 90°" else "'$goal°'"}. Draw the two sides."
            Task.WIDE -> "Now 'both' corners at the ground wider than 90°. Draw them."; Task.TWINS -> "Two 'equal' corners at the ground, and a hidden top of '$goal°'. Draw them."; Task.SAME -> "Now make 'all three' corners the same. Draw the two sides."; Task.NEVER -> "The left corner is '$stands°'. Draw a right side that 'just' never meets it." }
        !ok -> if (task == Task.WIDE) "Lean 'both' of them outward, past upright." else if (a!! + b!! >= 180) "These two would 'never' meet. Lean one 'in' more." else "They would meet too far away. Lean one 'in' more."; free && said == null -> "Which corner hides under the cloth? 'Draw' it: up, and down again."
        asks && !drawn -> "Is that how wide it is? You can open or close it."; asks && wrote == null -> "And in 'degrees'? The two at the ground are $a° and $b°."; task == Task.FREE -> "Is that how wide it is? Open or close it, then lift the cloth."; else -> when (task) { Task.TOP -> if (goal == 90) "A 'square' top, 90°." else "A hidden top of '$goal°'."; Task.TWINS -> "'Equal' corners, and a top of '$goal°'."; Task.SAME -> "'All three' the same."; Task.NEVER -> "'Just' never meeting."; else -> "Both 'wider' than 90°." } + " Lift the cloth, or change ${if (task == Task.NEVER) "the right" else "a"} side." }
    Floor(say, KRAFT, high = TWO, pad = { when { up && (right2 || free || task == Task.WIDE) -> { if (numbers && meets) Sum("180° − $a° − $b° = $top°") else if (task == Task.NEVER) Sum("$a° + $b° = 180°"); Go(if (task == Task.WIDE || task == Task.NEVER) "Go on" else "Next order") { next(a!!, b!!) } }; up -> Go("Change a side") { up = false; drawn = false }
        free && ok && said != null && !drawn -> { Bar { Tab("−5°", says = "Close it by 5 degrees") { own = true; said = (said!! - 5).coerceAtLeast(5) }; Tab("+5°", says = "Open it by 5 degrees") { own = true; said = (said!! + 5).coerceAtMost(175) } }; Go(if (asks) "Like that" else "Lift the cloth") { if (asks) { drawn = true; stage.asked() } else lift() } }
        asks && drawn && wrote == null -> Degrees(typed, { typed = it }, 179) { n -> wrote = n; val q = Third(a!!, b!!, 0.0); stage.answered(q, "$n", stage = 2, turned = 0.0); lift() }
        free && ok -> Tab("Draw it for me") { own = false; said = listOf(35, 60, 90, 120).random(stage.rng) }
        both -> { Bar { if (stands == null) { Tab("Out", says = "Lean the left side out 5 degrees") { lean(0, 5) }; Tab("In", says = "Lean the left side in 5 degrees") { lean(0, -5) }; Spacer(Modifier.width(26.dp)) }; Tab("In", says = "Lean the right side in 5 degrees") { lean(1, -5) }; Tab("Out", says = "Lean the right side out 5 degrees") { lean(1, 5) } }; if (!free) Go("Lift the cloth", ok) { lift() } }
        else -> Tab("Draw it for me") { val i = if (a == null) 0 else 1; val x = (if (task == Task.WIDE) listOf(100, 110, 120) else listOf(45, 55, 65, 75)).random(stage.rng); if (i == 0) left = x else right = x; sounds.note(600.0, 60) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth / d.toDouble(); val h = constraints.maxHeight / d.toDouble(); val base = 48.0; val half = min(112.0, w * 0.31); val A = P(w / 2 - half, base); val B = P(w / 2 + half, base); val hem = base + 42; val set = rememberGeo(); val lifted by rememberRun(up, stage.still, 900)
        SketchPad(onDrawn = { val s = sketch.strokes.lastOrNull(); sketch.clear(); if (s != null) { note = ""; if (free && ok) { val x = bend(s); if (x == null) note = "Draw a 'corner': up to a point, and down again." else { own = true; said = (x / 5).roundToInt().times(5).coerceIn(5, 175); sounds.note(620.0, 70) } }
            else { val r = sideOf(s, A, B); if (r == null) note = "Start at a 'white dot' and draw upward." else if (r.first == 0 && stands != null) note = "The left side stays. Draw the 'right' one." else { if (r.first == 0) left = r.second else right = r.second; sounds.note(560.0, 70) } } } },
            modifier = Modifier.fillMaxSize().clipToBounds(), sketch = sketch, one = true, tidy = false, color = COAL, width = 5.dp, enabled = !up && !drawn, says = "Brown paper with a ground line and two white dots, half covered by a cloth" + (if (a != null) ". The left corner is $a degrees" else "") + (if (b != null) ". The right corner is $b degrees" else ""),
            under = { val u = d; val g = if (up) ease(lifted) else 0f; val real = if (both && top > 0) meeting(a!!, b!!, 2 * half) else null; val high = real?.y ?: 0.0; val most = h - base - 46; val wide = real?.let { maxOf(it.x, 2 * half) - minOf(it.x, 0.0) } ?: (2 * half); val fit = min(1.3, min(most / maxOf(high, 1.0), (w - 40) / wide)); val fan = (h - base) * (cot(a) - cot(b)) / 2; val z = (1 + ((if (real == null && both) 0.6 else fit) - 1) * g); val shift = if (real == null) (if (both) -(fan / 2).coerceIn(half * 0.6 + 34 - w / 2, w / 2 - half * 0.6 - 34) * g else 0.0) else (half - (maxOf(real.x, 2 * half) + minOf(real.x, 0.0)) / 2) * z * g
                fun at(p: P) = Offset(((w / 2 + (p.x - half) * z + shift) * d).toFloat(), ((h - base - p.y * z) * d).toFloat())
                grain(u); drawLine(COAL, Offset(12 * u, at(P.O).y), Offset(size.width - 12 * u, at(P.O).y), 3 * u, StrokeCap.Round)
                val a0 = at(P.O); val b0 = at(P(2 * half, 0.0)); val long = (h * 1.6 * d).toFloat(); for ((i, x) in listOf(a, b).withIndex()) if (x != null) { val f = if (i == 0) a0 else b0; val dir = ray(if (i == 0) x.toDouble() else 180.0 - x); val e = if (real != null) at(real) else f + dir * long; coal(f, e, u); val r = 27 * u; drawArc(COAL, if (i == 0) -x.toFloat() else 180f, x.toFloat(), false, f - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2.4f * u)); if (numbers) stamp(set, deg(x), f + Offset((if (i == 0) -34 else 34) * u, 18 * u), u, size = 16f) }
                if (real != null && up) { val t = at(real); val s = said; if (free && s != null) { val mid = 270.0 + ((a!! - 90) + (90 - b!!)) / 2.0; val n = 92 * u; val v = Path().apply { val p = t + ray(mid - s / 2.0) * n; val q = t + ray(mid + s / 2.0) * n; moveTo(p.x, p.y); lineTo(t.x, t.y); lineTo(q.x, q.y) }; drawPath(v, CHALK, style = Stroke(4 * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9 * u, 7 * u)))) }; if (numbers && g > 0.9f) stamp(set, deg(top), t + Offset(0f, -20 * u), u, Hue.ruby, size = 18f) }
                cloth(((h - hem) * d).toFloat(), g, u); if (!up && both && ok) { val s = said; val c = Offset(size.width / 2, ((h - hem) * d).toFloat() * 0.34f); if (s != null) { val n = 74 * u; val p = c + ray(270 - s / 2.0) * n; val q = c + ray(270 + s / 2.0) * n; coalPath(listOf(p, c, q), u, CHALK) } else if (free) stamp(set, "?", c + Offset(0f, 22 * u), u, Hue.ruby, size = 26f) }
                for (f in listOf(a0, b0)) { drawCircle(COAL, 8.5f * u, f); drawCircle(Color.White, 6 * u, f) } })
        if (!up && a == null) QuietSpot("The left white dot", Offset((A.x * d).toFloat(), ((h - base) * d).toFloat())) { left = 60 }; if (!up && b == null) QuietSpot("The right white dot", Offset((B.x * d).toFloat(), ((h - base) * d).toFloat())) { right = 75 } } }

/** How far a side at [deg] goes across for each step up; 0 when there is none. */
private fun cot(deg: Int?): Double = if (deg == null) 0.0 else kotlin.math.cos(deg * kotlin.math.PI / 180) / kotlin.math.sin(deg * kotlin.math.PI / 180)
private fun DrawScope.grain(u: Float) { for (i in 0..26) { val y = (i * 37 % 101) / 101f * size.height; val x = (i * 53 % 97) / 97f * size.width; drawLine(Color(0x22805A28), Offset(x, y), Offset(x + (18 + i % 4 * 9) * u, y + 1.5f * u), 1.2f * u) } }
/** A charcoal line: dark, and a little uneven. */
private fun DrawScope.coal(a: Offset, b: Offset, u: Float, color: Color = COAL) { drawLine(color.copy(alpha = 0.35f), a + Offset(0.9f * u, 0.6f * u), b + Offset(-0.8f * u, 1.2f * u), 6.5f * u, StrokeCap.Round); drawLine(color, a, b, 3.6f * u, StrokeCap.Round) }
private fun DrawScope.coalPath(ps: List<Offset>, u: Float, color: Color) { for ((a, b) in ps.zipWithNext()) coal(a, b, u, color) }
/** A checked cloth hangs over the upper part, down to [hem]; [gone] from 0 to 1 as it is pulled away upward. */
private fun DrawScope.cloth(hem: Float, gone: Float, u: Float) { if (gone >= 1f) return; val low = hem * (1 - gone * 1.15f); val p = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, low); val n = 9; for (i in n downTo 0) { val x = size.width * i / n; val m = x + size.width / n / 2; if (i < n) quadraticTo(m, low + (if (i % 2 == 0) 11 else 3) * u * (1 + 2 * gone), x, low + abs(sin(i * 1.9f)) * 4 * u) }; close() }
    drawPath(p, Color.Black.copy(alpha = 0.18f), style = Stroke(9 * u)); drawPath(p, CLOTH); clipPath(p) { val s = 26 * u; var x = -s / 2; while (x < size.width) { drawRect(CHECK.copy(alpha = 0.34f), Offset(x, 0f), Size(s / 2, size.height)); x += s }; var y = low % s - s; while (y < size.height) { drawRect(CHECK.copy(alpha = 0.34f), Offset(0f, y), Size(size.width, s / 2)); y += s }; for (i in 0..5) { val v = size.width * (0.09f + i * 0.17f); drawLine(Color.Black.copy(alpha = 0.06f), Offset(v, 0f), Offset(v + 8 * u, size.height), 13 * u) } }; drawPath(p, Color(0xFF9B2F2F), style = Stroke(2 * u)) }
