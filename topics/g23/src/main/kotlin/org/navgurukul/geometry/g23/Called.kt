package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberSketch

// Draw it in the dark: only the lamp burns, four addresses are called, and the picture is in the head before it is on the floor.

private enum class Dark { WALK, BACK, CALL, DRAW, PICK, SUN, SEEN, STEPS, TURNS, MINE, RISEN, LAST }
private val ORDER = listOf("First", "Second", "Third", "Last")

@Composable internal fun CalledOut(stage: Stage) { val t = Hue.dark; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val deep = stage.depth >= 2; val sketch = rememberSketch()
    val sq = remember { called(stage.rng) }; val walks = remember { listOf(listOf(S(3, 2), S(4, 1), S(2, 3), S(1, 4)).random(stage.rng), listOf(S(-2, 1), S(-3, 2), S(-1, 3), S(-4, 2), S(2, -3), S(3, -1)).random(stage.rng)) }; var tries by remember { mutableIntStateOf(0) }; val steps = sq.indices.map { sq[(it + 1) % 4] - sq[it] }
    var beat by remember { mutableStateOf(if (deep) Dark.CALL else Dark.WALK) }; var spot by remember { mutableStateOf<S?>(null) }; var call by remember { mutableIntStateOf(0) }; var pick by remember { mutableIntStateOf(-1) }; var tapped by remember { mutableStateOf(listOf<Int>()) }; var mine by remember { mutableStateOf(listOf<S>()) }
    val light = rememberEase(); val join = rememberEase(); val bloom = rememberEase(); val goal = if (beat == Dark.WALK) walks[0] else walks[1]
    if (beat == Dark.LAST) { AskView(stage, remember { if (deep) Make.last(stage.rng, false, true) else Make.step(stage.rng, false, true) }, "Done") { stage.done(Keepsake("An address says how far across and how far up from the lamp. Four of them hold a whole picture.", "(across, up)", (if (deep) sq[0] else walks[1]).let { "$it: ${walk(it)}" })) }; return }
    fun walkTo(s: S) { if (s == spot || abs(s.x) > 5 || abs(s.y) > 5) return; spot = s; buzz() }
    fun up() { sounds.good(); if (beat == Dark.SUN) { beat = Dark.SEEN; join.go(1.0, 1400) { bloom.go(1.0, 1800) } } }
    val own = squareOf(mine.toSet()); val order = if (mine.size == 4) (own ?: around(mine)) else mine; val kind = if (mine.size == 4) closest(names(order)) else null; val tilted = own != null && !(own[1] - own[0]).flat
    fun tap(i: Int) { if (i !in tapped) { tapped = tapped + i; sounds.note(330.0 + 70 * tapped.size); if (tapped.size == 4) beat = Dark.TURNS } }
    val say = when (beat) { Dark.WALK, Dark.BACK -> if (spot == goal) "Yes: that dot is '$goal'." else if (spot != null) "That dot is '$spot': ${walk(spot!!)}. Where is '$goal'?" else if (beat == Dark.WALK) "Start at the lamp: '${walk(goal)}'. Tap the dot '$goal'." else "Now '$goal'. A minus means '${if (goal.x < 0) "back" else "down"}'."
        Dark.CALL -> if (call == 0) "In the dark, four corners are called. First: '${sq[0]}'." else "${ORDER[call]}: '${sq[call]}'."
        Dark.DRAW -> "Joined in this order, what will the light show? 'Draw' it."; Dark.PICK -> "Which one do you expect? Only you will know."; Dark.SUN -> "Now let the sun show the floor."
        Dark.SEEN -> "It is a 'square', and it stands tilted."; Dark.STEPS -> "No side is level. Why is it a square? 'Tap each side' to see its step."; Dark.TURNS -> "Each step is the one before it, 'turned a quarter'."
        Dark.MINE -> if (deep) "Now you call: mark the four corners of a 'tilted square'." else "Now you call: mark the four corners of 'any square'."
        else -> if (own != null) (if (!deep || tilted) "It is a 'square'. Every corner is right." else "A true square, but a level one. Can you call a 'tilted' one?") else "It is ${if (kind == Kind.QUADRILATERAL) "'no square'" else kind?.a ?: "no shape with four corners"}. Keep two corners and call again." }
    val under = when (beat) { Dark.WALK, Dark.BACK -> if (spot == null && beat == Dark.WALK) "Every address is counted from the lamp." else if (spot == null) "From the lamp: ${walk(goal)}." else if (spot != null && spot != goal) (if (spot == goal.swapped) "Across comes first, then up." else "Count again from the lamp.") else ""
        Dark.CALL -> if (call == 0) "See it in your mind: ${walk(sq[0])}." else sq.take(call).joinToString("  "); Dark.DRAW, Dark.PICK, Dark.SUN -> sq.joinToString("  ")
        Dark.SEEN -> if (sketch.strokes.isNotEmpty()) "The thin yellow line is what you drew." else if (pick >= 0) (if (pick == 1) "Just the one you picked." else "You picked another one. Tilt is hard to hear in numbers.") else ""
        Dark.STEPS -> "${tapped.size} of 4"; Dark.TURNS -> steps.joinToString("  "); Dark.MINE -> if (tries > 0 && mine.size in 2..3) (mine[1] - mine[0]).let { if (deep && it.flat) "The step '$it' is level. Take one that goes across 'and' up." else "This step is '$it'. Turned a quarter: '${it.left}'." } else if (mine.isEmpty()) (if (tries > 0) "Put two flowers down. I will tell you their step." else "A tap near a flower moves it.") else mine.joinToString("  "); else -> if (own != null) "Its steps: ${own.indices.joinToString("  ") { "${own[(it + 1) % 4] - own[it]}" }}" else mine.joinToString("  ") }
    Yard(t, say, under, light.f, pad = { when (beat) {
        Dark.WALK, Dark.BACK -> { Arrows(t, "Walk") { walkTo((spot ?: S.O) + it) }; Go(t, "Next", on = spot == goal) { spot = null; if (beat == Dark.WALK) beat = Dark.BACK else beat = Dark.CALL } }
        Dark.CALL -> Go(t, if (call < 3) "Next corner" else "Draw it") { sounds.pop(); if (call < 3) call++ else beat = Dark.DRAW }
        Dark.DRAW -> Line { Card(t, "Show me four pictures", size = 17) { sketch.clear(); beat = Dark.PICK }; Go(t, "That is it", on = sketch.strokes.isNotEmpty()) { beat = Dark.SUN } }
        Dark.PICK -> Line(8) { val all = remember { pictures(sq) }; for (i in listOf(0, 2, 1, 3)) Thumb(t, all[i], listOf("A level square", "A tilted square", "A long tilted shape", "A slanted shape")[i]) { pick = i; beat = Dark.SUN } }
        Dark.SUN -> Go(t, "Let the sun rise", on = !light.busy) { light.go(1.0, 1600) { up() } }
        Dark.SEEN -> Go(t, if (deep) "Why a square?" else "Now I call", on = !join.busy) { if (deep) beat = Dark.STEPS else { beat = Dark.MINE; light.go(0.0, 700) } }
        Dark.STEPS -> Line { for (i in 0..3) if (i !in tapped) Card(t, "Side ${i + 1}", size = 16) { tap(i) } }
        Dark.TURNS -> Go(t, "Now I call") { beat = Dark.MINE; light.go(0.0, 700) }
        Dark.MINE -> { Arrows(t, "Flower") { d -> mine = if (mine.isEmpty()) listOf(d) else mine.dropLast(1) + (mine.last() + d).on() }; Line { Card(t, "Next flower", on = mine.size in 1..3, size = 16) { mine = mine + (mine.last() + S(if (mine.last().x < 5) 1 else -1, 0)) }; Go(t, "Let the sun rise", on = mine.toSet().size == 4) { beat = Dark.RISEN; join.set(0.0); bloom.set(0.0); light.go(1.0, 1200) { join.go(1.0, 900) { if (own != null) { sounds.good(); bloom.go(1.0, 1600) } else sounds.thud() } } } } }
        else -> if (own != null && (!deep || tilted)) Go(t, "One question") { beat = Dark.LAST } else Go(t, "Call again") { beat = Dark.MINE; tries++; mine = mine.take(if (own != null) 1 else 2); light.go(0.0, 500) } } }) { area -> val plot = rememberFloor(area); val lit = when (beat) { Dark.WALK, Dark.BACK, Dark.MINE, Dark.RISEN, Dark.STEPS, Dark.TURNS -> 1f; else -> light.f }
        val hands = Modifier.finger(onDown = { o -> when (beat) { Dark.WALK, Dark.BACK -> { walkTo(plot.near(o)); true }; Dark.SUN -> !light.busy; Dark.STEPS -> { val a = plot.back(o); val i = sq.indices.minBy { org.navgurukul.geometry.core.geo.gapToPiece(a, sq[it].p, sq[(it + 1) % 4].p) }; if (org.navgurukul.geometry.core.geo.gapToPiece(a, sq[i].p, sq[(i + 1) % 4].p) < 1.2) tap(i); true }; else -> false } }, onMove = { o, by -> when (beat) { Dark.WALK, Dark.BACK -> walkTo(plot.near(o)); Dark.SUN -> light.lift(by, area.height); else -> {} } }, onUp = { _, _ -> if (beat == Dark.SUN) light.drop(::up) }).planting(plot, beat == Dark.MINE, mine, 4) { mine = it }
        Floor(t, plot, if (lit > 0f) "Dots with a lamp at (0, 0)" else "Darkness, with a lamp at (0, 0)", Seen(beat.name, plot::at, sq, if (beat <= Dark.BACK) goal else mine), light.f, dots = lit * (1 - 0.5f * light.f), axes = beat <= Dark.BACK, hands = hands) { p -> val tags = ArrayList<Tag>()
            when (beat) { Dark.WALK, Dark.BACK -> spot?.let { elbow(p, P.O, it.p, t); flower(p, it.p, color = if (it == goal) Hue.turmeric else Hue.kumkum); tags += near("$it", it.p, if (it.y >= 0) 90.0 else -90.0, if (it == goal) t.good else t.ink, 18f) }
                Dark.SUN, Dark.SEEN, Dark.STEPS, Dark.TURNS -> { for (s in sketch.strokes) for (i in 1 until s.size) thread(p, s[i - 1], s[i], Hue.turmeric.copy(alpha = 0.8f), 2.dp, dash = false); val k = join.f * 4; if (bloom.v > 0 && beat == Dark.SEEN) kolam(p, sq.map { it.p }, bloom.f)
                    if (beat != Dark.SUN) { for (i in 0..3) flour(p, sq[i].p, sq[(i + 1) % 4].p, t.line, (k - i).coerceIn(0f, 1f)); for (i in tapped) { elbow(p, sq[i].p, steps[i].p, t, wide = 6.dp); if (beat == Dark.STEPS || beat == Dark.TURNS) { val out = (steps[i].right.p); tags += near("${steps[i]}", (sq[i].p + sq[(i + 1) % 4].p) / 2.0 + out.unit * 0.25, out.dir, t.ink, 17f, "s$i") } }; for (x in sq) flower(p, x.p, false, Hue.turmeric, small = true) }; if (beat == Dark.SUN) sun(light.f, true) }
                Dark.MINE -> { if (tries > 0 && mine.size in 2..3) { val u = mine[1] - mine[0]; thread(p, mine[0].p, mine[1].p, t.line.copy(alpha = 0.6f)); if (tries > 1) thread(p, mine[1].p, (mine[1] + u.left).p, t.glow.copy(alpha = 0.8f)) }; for ((i, m) in mine.withIndex()) flower(p, m.p, i == mine.size - 1) }; Dark.RISEN -> { if (own != null) kolam(p, order.map { it.p }, bloom.f); if (mine.size == 4) for (i in 0..3) flour(p, order[i].p, order[(i + 1) % 4].p, t.line, join.f); for (m in mine) flower(p, m.p, false) }; else -> {} }
            names(p, names, tags, t.paper(light.f)) }
        if (beat == Dark.DRAW) SketchPad({}, sketch = sketch, view = Span(P(-5.4, -5.4), P(5.4, 5.4)), tidy = false, color = Hue.turmeric, says = "Draw here what you expect. The lamp is in the middle") } }

/** Four dots in an order that goes round their middle. */
internal fun around(m: List<S>): List<S> { val c = org.navgurukul.geometry.core.geo.centroid(m.map { it.p }); return m.sortedBy { (it.p - c).dir } }
/** What someone might expect: a level square, the true one, a long one, a slanted one. All of about the same size and place. */
private fun pictures(sq: List<S>): List<List<P>> { val c = org.navgurukul.geometry.core.geo.centroid(sq.map { it.p }); val r = 2.0; val q = sq.map { it.p }; return listOf(listOf(P(-r, -r), P(r, -r), P(r, r), P(-r, r)).map { c + it }, q, q.map { val u = (q[1] - q[0]).unit; val d = it - c; c + u * (d dot u) * 1.35 + u.left * (d dot u.left) * 0.6 }, listOf(P(-2.6, -1.7), P(1.4, -1.7), P(2.6, 1.7), P(-1.4, 1.7)).map { c + it }) }
@Composable private fun Thumb(t: Tone, ps: List<P>, says: String, onTap: () -> Unit) = Press(onTap, Modifier.size(77.dp).semantics { contentDescription = says }, color = Color(0x24FFFFFF), shape = RoundedCornerShape(14.dp), border = t.ink.copy(alpha = 0.5f), borderWidth = 1.5.dp) { Canvas(Modifier.size(70.dp)) { val p = Plot(Rect(Offset.Zero, size), Span(P(-5.2, -5.2), P(5.2, 5.2))); lamp(p); val path = Path(); ps.map(p::at).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, t.line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
