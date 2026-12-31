package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz


import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.kit.geo.Plot

// One small thing to do for every wrong idea, in which the idea itself breaks. Then a fresh question.

@Composable internal fun Mend(stage: Stage, bug: String) { var asked by remember(bug) { mutableStateOf(false) }; val on = { asked = true }; val r = stage.rng; val u = remember(bug) { (if (bug == Bug.SWAP) listOf(S(3, 1), S(2, 1)) else listOf(S(3, 1), S(3, 2), S(2, 1))).random(r) }
    if (asked) { val q = remember(bug) { when (bug) { Bug.LOST -> generateSequence { Make.step(r, false, true) }.first { it.bugAnswers.isNotEmpty() }; Bug.RUN -> generateSequence { Make.steep(r, true) }.first { it.bugAnswers.containsKey(Bug.RUN) }; Bug.GAP -> generateSequence { Make.middle(r, false, false, true) }.first { it.bugAnswers.isNotEmpty() }; Bug.COUNT -> Make.far(r, true, true); Bug.EQUAL -> Make.name(r, if (r.nextInt(3) > 0) Kind.RHOMBUS else Kind.SQUARE, false, true, false); else -> Make.squareOn(r, false, stage.depth < 3) } }
        AskView(stage, q, "Done") { stage.done(keep(bug, u)) }; return }
    when (bug) { Bug.LOST -> Past(on); Bug.RUN -> Tilt(on); Bug.GAP -> Carry(on); Bug.COUNT -> SwingDown(on); Bug.EQUAL -> Seat(on); Bug.SWAP -> NeverHome(u, on); Bug.MINUS -> Narrow(u, on); else -> Together(u, on) } }
private fun keep(bug: String, u: S) = when (bug) { Bug.LOST -> Keepsake("Taking away a minus is adding. Walk the step past the lamp and count: it shows.", "3 − (−2) = 3 + 2 = 5", "From −2 to 3 is 5 steps"); Bug.RUN -> Keepsake("Slope is up ÷ across: a steeper line gets a bigger number.", "slope = b ÷ a", "(4, 1): 1 ÷ 4 = 1/4"); Bug.GAP -> Keepsake("The middle is an address, counted from the lamp: add the two ends, then halve.", "(x₁ + x₂) ÷ 2", "(1, 2) and (5, 4): middle (3, 3)")
    Bug.COUNT -> Keepsake("A slanting line is longer than its longer rod.", "√(a² + b²)", "(4, 3): 5 steps, not 4"); Bug.EQUAL -> Keepsake("Four equal sides can still lean. A square needs square corners too.", "a × p + b × q = 0", "(4, 1) and (1, 4): 8, not 0"); else -> Keepsake("Square-on: the two numbers change places, and one changes its sign. Both must happen.", "(a, b) → (−b, a)", "$u → ${u.left}") }

/** The corner of a card, square as every card is, with its tip at [at] and one edge towards [dir] degrees. */
private fun DrawScope.card(p: Plot, at: P, dir: Double, t: Tone, k: Double = 2.6) { val u = P(cos(dir * PI / 180), sin(dir * PI / 180)); val v = u.left; val q = listOf(at, at + u * k, at + u * k + v * k, at + v * k).map(p::at); val path = Path().apply { q.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }; drawPath(path, Color(0xFF7FD6B4).copy(alpha = 0.42f)); for (i in 0..3) drawLine(Color(0xFF7FD6B4), q[i], q[(i + 1) % 4], 2.dp.toPx()); squareMark(p, at, u, v, if (t.dark) Color.White else t.ink) }
/** The elbow [u] at [a], to be pulled round a quarter: the last step of three repairs. */
@Composable private fun Round(t: Tone, a: S, u: S, say: String, wrong: S, onDone: () -> Unit) { val turn = rememberEase(); val sounds = LocalSounds.current; val names = rememberNames(); var ok by remember { mutableStateOf(false) }; val now = if (turn.v < 0) u.right else u.left
    fun settle() { val k = (turn.v / 90).roundToInt().coerceIn(-1, 1); turn.go(k * 90.0, 260) { if (k != 0) { ok = true; sounds.good() } } }
    Yard(t, if (ok) became(u, now) else say, if (ok) "So square-on to $u is '$now', not $wrong." else "Pull its end, or use the button.", pad = { Plate(t, u, now, (abs(turn.f) / 90).coerceIn(0f, 1f)); if (ok) Go(t, "Now a new one", onTap = onDone) else Go(t, "Quarter turn", on = !turn.busy) { turn.go(90.0, 900) { settle() } } }) { area -> val plot = rememberFloor(area)
        Floor(t, plot, "An elbow to turn", Seen(if (ok) "TURNED" else "TURN", plot::at, a, u), hands = Modifier.finger(onDown = { !ok && !turn.busy }, onMove = { o, by -> turn.set((turn.v + plot.round(a.p, o, by)).coerceIn(-130.0, 130.0)) }, onUp = { _, _ -> if (!ok) { if (abs(turn.v) > 8) settle() else turn.go(0.0, 150) } })) { p ->
            flour(p, a.p, (a + u).p, t.line); thread(p, a.p, (a + wrong).p, t.miss); turned(p, a, u, turn.v, t); if (ok) squareMark(p, a.p, u.p, now.p, t.good) else cap(p, spin((a + u).p, a.p, turn.v), t, round = true); flower(p, a.p, false, Hue.turmeric, small = true)
            names(p, names, listOf(stepBy(wrong, a.p, t, t.miss, if (wrong.y > 0) free(wrong.p) else wrong.p.dir - 90, "w")) + if (ok) listOf(stepBy(now, a.p, t, t.good, key = "n")) else emptyList(), t.paper()) } } }

/** same-is-square: lay the same step beside the line and follow both. */
@Composable private fun Together(u: S, on: () -> Unit) { val t = Hue.dawn; val a = S(-4, -3); var at by remember { mutableStateOf(S(-1, 2)) }; var beat by remember { mutableIntStateOf(0) }; val run = rememberEase(); val sounds = LocalSounds.current; val names = rememberNames(); var grab by remember { mutableStateOf(S.O) }
    if (beat == 2) { Round(t, S(0, -2), u, "The same step runs the same way. To stand 'square-on' it must 'turn'.", u, on); return }
    val end = at == a + u
    Yard(t, if (beat == 0) "Do two lines with the step '$u' stand 'square-on'? Lay one at the end of the other." else "It is 'one straight line'. The same step can never make a corner.", if (beat == 0) "Drag the loose elbow to ${a + u}." else "Elsewhere they would run side by side.", pad = { if (beat == 0) Arrows(t, "Carry") { at = (at + it).on(5 - u.x, 5 - u.y); if (at == a + u) { beat = 1; run.go(1.0, 900); sounds.thud() } } else Go(t, "Then what is square-on?") { beat = 2 } }) { area -> val plot = rememberFloor(area)
        Floor(t, plot, "Two elbows with the same step", Seen("CARRY", plot::at, at, a + u), hands = Modifier.finger(onDown = { o -> grab = plot.near(o) - at; beat == 0 }, onMove = { o, _ -> if (beat == 0) at = (plot.near(o) - grab).on(5 - u.x, 5 - u.y) }, onUp = { _, _ -> if (beat == 0 && end) { beat = 1; run.go(1.0, 900); sounds.thud() } })) { p ->
            elbow(p, a.p, u.p, t, wide = 6.dp); flour(p, a.p, (a + u).p, t.line); elbow(p, at.p, u.p, t, wide = 6.dp); flour(p, at.p, (at + u).p, t.line); if (beat == 0) ring(p, (a + u).p, t.glow) else { thread(p, a.p, a.p - u.p * run.v, t.glow); thread(p, (at + u).p, (at + u).p + u.p * (1.2 * run.v), t.glow) }; if (beat == 0) cap(p, at.p, t); names(p, names, listOf(near("${a + u}", (a + u).p, -60.0, t.ink, 16f)), t.paper()) } } }

/** minus-only: try to seat a square card between the two lines. */
@Composable private fun Narrow(u: S, on: () -> Unit) { val t = Hue.dawn; val w = u.minused; val a = S(-1, 0); var beat by remember { mutableIntStateOf(0) }; val dir = rememberEase(60.0); val sounds = LocalSounds.current; val names = rememberNames()
    if (beat == 2) { Round(t, S(0, -2), u, "Changing a sign only 'folds the line over' the row. Now turn it instead.", w, on); return }
    val low = w.p.dir - 360; fun seat() { if (beat == 0 && abs(dir.v - low) < 1.0) { beat = 1; sounds.thud() } }
    fun to(x: Double) { val v = if (abs(x - low) < 7) low else x.coerceIn(low, 90.0); dir.set(v); seat() }
    Yard(t, if (beat == 0) "Is the corner of '$u' and '$w' square? Turn the card until an edge lies 'on the lower line'." else "The card needs 90°. Between these lines there are only '${degrees(u, w)}'.", if (beat == 0) "Every card has square corners." else "$w is the same line folded over the row.", pad = { if (beat == 0) Line { Card(t, "Turn it a little") { to(dir.v - 16) }; Card(t, "Lay it on the line") { dir.go(low, 700) { seat() } } } else Go(t, "Then what is square-on?") { beat = 2 } }) { area -> val plot = rememberFloor(area, 4.4)
        Floor(t, plot, "Two lines from one dot, and a card with a square corner", Seen("SEAT", plot::at, dir.v, low), lamp = false, hands = Modifier.finger(onDown = { beat == 0 && !dir.busy }, onMove = { o, by -> to(dir.v + plot.round(a.p, o, by)) })) { p -> card(p, a.p, dir.v, t); elbow(p, a.p, u.p, t, wide = 5.dp); elbow(p, a.p, w.p, t, wide = 5.dp); flour(p, a.p, (a + u).p, t.line); flour(p, a.p, (a + w).p, if (beat == 0) t.line else t.miss); if (beat == 1) arcMark(p, a.p, w.p, u.p, t.miss, 1.3); flower(p, a.p, false, Hue.turmeric, small = true); names(p, names, listOf(stepBy(u, a.p, t), stepBy(w, a.p, t, key = "w")) + if (beat == 1) listOf(near(degrees(u, w), a.p + P(1.5, 0.0), 0.0, t.miss, 18f)) else emptyList(), t.paper()) } } }

/** swap-only: use the rule for all four sides and see whether the walk comes home. */
@Composable private fun NeverHome(u: S, on: () -> Unit) { val t = Hue.dawn; val a = S(-4, -4); var sides by remember { mutableIntStateOf(1) }; var beat by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val names = rememberNames()
    if (beat == 1) { Round(t, S(0, -2), u, "Swapping alone never turns 'back'. One number must also change its sign.", u.swapped, on); return }
    val steps = List(4) { if (it % 2 == 0) u else u.swapped }; val at = (0..4).map { i -> steps.take(i).fold(a) { x, s -> x + s } }
    Yard(t, if (sides < 4) "Four turned sides must bring you 'home'. The rule 'only swap' makes the next side '${steps[sides]}'." else "Four sides, and you are at '${at[4]}', far from home.", if (sides < 4) "Now you stand at ${at[sides]}." else "Sides meet at ${degrees(-u, u.swapped)}: no corner was square.", pad = { Plate(t, steps[(sides - 1).coerceAtMost(3)]); if (sides < 4) Go(t, "Swap and pour") { sides++; if (sides == 4) sounds.thud() else sounds.pop() } else Go(t, "Then what is square-on?") { beat = 1 } }) { area -> val plot = rememberFloor(area)
        Floor(t, plot, "A walk of four sides", Seen("WALK", plot::at, sides)) { p -> for (i in 0 until sides) { elbow(p, at[i].p, steps[i].p, t, wide = 5.dp); flour(p, at[i].p, at[i + 1].p, if (sides == 4) t.miss else t.line) }; ring(p, a.p, t.glow); flower(p, a.p, false, Hue.turmeric, small = true); if (sides == 4) thread(p, at[4].p, a.p, t.glow); flower(p, at[sides].p, small = true); names(p, names, listOf(near("home", a.p, -30.0, t.glow, 17f), near("${at[sides]}", at[sides].p, if (sides == 4) 180.0 else 0.0, t.ink, 16f, "e")), t.paper()) } } }

/** minus-lost: walk from −2 to 3 and count. */
@Composable private fun Past(on: () -> Unit) { val t = Hue.dawn; var at by remember { mutableIntStateOf(-2) }; val sounds = LocalSounds.current; val names = rememberNames(); val done = at == 3
    fun to(x: Int) { if (done || x !in -2..3 || x == at) return; at = x; if (x == 3) sounds.good() else sounds.note(300.0 + 40 * (x + 2)) }
    val gone = at + 2
    Yard(t, if (done) "'5 steps': two to the lamp and three beyond. So '3 − (−2) = 5', not 1." else "Walk from '−2' to '3'. Count the steps, past the lamp too.", if (done) "Taking away −2 is the same as 'adding 2'." else if (gone == 0) "Drag the flower, or use the arrows." else "$gone so far${if (at == 0) ": you are at the lamp" else if (at > 0) ", $at past the lamp" else ""}.", pad = { if (done) Go(t, "Now a new one", onTap = on) else Arrows(t, "Walk", only = "left right") { to(at + it.x) } }) { area -> val plot = rememberFloor(area, 4.4)
        Floor(t, plot, "A row of dots with a lamp at 0", Seen("ROW", plot::at, at), axes = false, hands = Modifier.finger(onDown = { !done }, onMove = { o, _ -> val x = plot.back(o).x.roundToInt(); if (abs(x - at) >= 1) to(at + if (x > at) 1 else -1) })) { p -> thread(p, P(-4.4, 0.0), P(4.4, 0.0), t.line.copy(alpha = 0.4f), dash = false); rod(p, P(-2, 0), P(at, 0), false, t); ring(p, P(3, 0), t.glow); flower(p, P(-2, 0), false, Hue.turmeric, small = true); flower(p, P(at, 0)); names(p, names, (-3..4).map { near(n(it), P(it, 0), -90.0, if (it == -2 || it == 3) t.glow else t.ink, 18f, "n$it") } + (1..gone).map { near("$it", P(it - 2.5, 0.0), 90.0, t.across, 18f, "s$it") }, t.paper()) } } }

/** run-first: tilt the line and see which of the two numbers grows. */
@Composable private fun Tilt(on: () -> Unit) { val t = Hue.slate; var up by remember { mutableIntStateOf(1) }; var seen by remember { mutableStateOf(setOf(1)) }; var said by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val a = S(-2, -2)
    fun to(y: Int) { if (y !in 0..6 || y == up || said != null) return; up = y; seen = seen + y; buzz() }
    val s = S(4, up); val ready = seen.size >= 4; val rows = listOf("up ÷ across" to "$up ÷ 4 = ${slope(s)}", "across ÷ up" to if (up == 0) "4 ÷ 0: none" else "4 ÷ $up = ${slope(s.swapped)}")
    Yard(t, if (said == null) (if (!ready) "Pull the end up, so the line gets 'steeper'. Watch both numbers." else "A steeper line should get a 'bigger' number. Tap the one that does that.") else if (said == true) "Yes: 'up ÷ across' grows with the climb. That is the 'slope'." else "That one 'shrinks' as the line gets steeper. The slope is 'up ÷ across'.", if (said == null) "" else "${rows[0].first} = ${slope(s)}", pad = { if (said != null) Go(t, "Now a new one", onTap = on) else { Arrows(t, "End", only = "down up") { to(up + it.y) }; Line { for ((i, r) in rows.withIndex()) Card(t, r.first + "\n" + r.second, on = ready, size = 17) { said = i == 0; if (i == 0) sounds.good() else sounds.thud() } } } }) { area -> val plot = rememberFloor(area, 4.4, P(0.0, 0.8))
        Floor(t, plot, "A line to tilt", Seen("TILT", plot::at, up), lamp = false, hands = Modifier.finger(onDown = { said == null }, onMove = { o, _ -> to(plot.near(o).y - a.y) })) { p -> elbow(p, a.p, s.p, t); flour(p, a.p, (a + s).p, t.line); flower(p, a.p, false, Hue.turmeric, small = true); cap(p, (a + s).p, t); names(p, names, listOf(near("4", (a + S(2, 0)).p, -90.0, t.across, 20f, "a")) + if (up > 0) listOf(near("$up", (a.p + P(4.0, up / 2.0)), 0.0, t.up, 20f, "u")) else emptyList(), t.paper()) } } }

/** half-gap: half the step is a step, not an address. It has to be walked from the start. */
@Composable private fun Carry(on: () -> Unit) { val t = Hue.dawn; val a = S(1, 2); val b = S(5, 4); val h = S(2, 1); var at by remember { mutableStateOf(S.O) }; var grab by remember { mutableStateOf(S.O) }; var ok by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val names = rememberNames()
    fun land() { if (at == a && !ok) { ok = true; sounds.good() } }
    Yard(t, if (ok) "The middle is '${a + h}': halfway from 1 to 5, and halfway from 2 to 4." else "Half the step is '$h', but it starts at the lamp. 'Carry it' to where it belongs.", if (ok) "In numbers: 'add' the ends, then 'halve'." else if (at == S.O) "The red flower should reach the middle." else if (at == b) "From B it goes on past the line." else "The flower is at ${at + h}.", pad = { if (ok) Go(t, "Now a new one", onTap = on) else Arrows(t, "Carry") { d -> at = (at + d).let { S(it.x.coerceIn(-1, 5), it.y.coerceIn(-1, 5)) }; land() } }) { area -> val plot = rememberFloor(area, 4.2, P(2.2, 2.2))
        Floor(t, plot, "A line from A at $a to B at $b", Seen("CARRY", plot::at, at), axes = true, hands = Modifier.finger(onDown = { o -> grab = plot.near(o) - at; !ok }, onMove = { o, _ -> val x = plot.near(o) - grab; if (!ok && x.x in -1..5 && x.y in -1..5) at = x }, onUp = { _, _ -> land() })) { p -> flour(p, a.p, b.p, t.line); elbow(p, at.p, h.p, t); if (ok) elbow(p, (a + h).p, h.p, t, alpha = 0.6f, wide = 6.dp); flower(p, a.p, false, Hue.turmeric); flower(p, b.p, false, Hue.turmeric); flower(p, (at + h).p); if (!ok) cap(p, at.p, t); names(p, names, listOf(near("A $a", a.p, 130.0, t.ink, 16f), near("B $b", b.p, 90.0, t.ink, 16f)) + if (ok) listOf(near("${a + h}", (a + h).p, 110.0, t.good, 18f, "m")) else emptyList(), t.paper()) } } }

/** count-dots: swing the slanting line down beside the row. */
@Composable private fun SwingDown(on: () -> Unit) { val t = Hue.blush; val u = S(4, 3); val a = S(-2, -1); val full = atan2(3.0, 4.0) * 180 / PI; val swing = rememberEase(); val tile = rememberEase(); val sounds = LocalSounds.current; val names = rememberNames(); val down = swing.v >= 1
    fun land() = swing.go(1.0, 300) { sounds.thud(); tile.go(1.0, 1400) }
    Yard(t, if (down) "It reaches '5', not 4. The tiles agree: '16 + 9 = 25', and 5 × 5 is 25." else "The longer rod has '4' steps. Is the slanting line 4 as well? 'Swing it down'.", if (down) "A slanting line is longer than both its rods." else "", pad = { if (down) Go(t, "Now a new one", onTap = on) else Go(t, "Swing it down", on = !swing.busy) { swing.go(1.0, 1200) { land() } } }) { area -> val plot = rememberFloor(area, 5.4, P(1.2, -0.4))
        Floor(t, plot, "A line with step $u", Seen("SWING", plot::at, a), lamp = false, hands = Modifier.finger(onDown = { !down && !swing.busy }, onMove = { o, by -> swing.set((swing.v - plot.round(a.p, o, by) / full).coerceIn(0.0, 0.999)) }, onUp = { _, _ -> if (!down) { if (swing.v > 0.6) land() else swing.go(0.0, 200) } })) { p -> val d = (1 - swing.v) * full * PI / 180; val e = a.p + P(cos(d), sin(d)) * 5.0; if (down) { tiles(p, a.p, (a + S(4, 0)).p, t.across, tile.f); tiles(p, (a + S(4, 0)).p, (a + u).p, t.up, tile.f * 1.4f, true); flour(p, a.p, (a + u).p, t.line, alpha = 0.6f, wide = 3.dp) }; elbow(p, a.p, u.p, t, wide = 6.dp); flour(p, a.p, e, t.line); if (!down) cap(p, e, t) else flower(p, e); flower(p, a.p, false, Hue.turmeric, small = true); names(p, names, (1..if (down) 5 else 4).map { near("$it", (a + S(it, 0)).p, -90.0, if (it == 5) t.glow else t.ink, 18f, "d$it") }, t.paper()) } } }

/** equal-sides-do: a square card will not sit in the corner. Then turn one side until it does. */
@Composable private fun Seat(on: () -> Unit) { val t = Hue.noon; val u = S(4, 1); val a = S(-1, -2); val all = remember { touched(17).filter { it.y >= 0 && it cross u != 0 } }; var v by remember { mutableStateOf(S(1, 4)) }; var beat by remember { mutableIntStateOf(0) }; val dir = rememberEase(-22.0); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val low = u.p.dir
    fun seat() { if (beat == 0 && abs(dir.v - low) < 1) { beat = 1; sounds.thud() } }
    fun to(x: Double) { dir.set(if (abs(x - low) < 6) low else x.coerceIn(-40.0, low)); seat() }
    fun side(s: S) { if (s == v || beat != 1) return; v = s; buzz(); if (u dot s == 0) { beat = 2; sounds.good() } }
    Yard(t, when (beat) { 0 -> "All four sides are √17. Is it a square? Lay the 'card' on the lower side."; 1 -> if (v == S(1, 4)) "This corner is only '62°': equal sides, but it 'leans'. Move the side until the card fits." else "'${sum(u.x * v.x, u.y * v.y)} = ${n(u dot v)}', a corner of ${degrees(u, v)}. Go on."; else -> "Now the card fits: '${sum(u.x * v.x, u.y * v.y)} = 0'. Equal sides 'and' square corners: a square." }, if (beat == 1) "Every ringed dot is √17 away." else if (beat == 2) "$u and $v" else "Every card has square corners.",
        pad = { when (beat) { 0 -> Line { Card(t, "Turn it a little") { to(dir.v + 9) }; Card(t, "Lay it on the side") { dir.go(low, 700) { seat() } } }; 1 -> Line { Card(t, "Next dot") { side(all[(all.indexOf(v) + 1) % all.size]) } }; else -> Go(t, "Now a new one", onTap = on) } }) { area -> val plot = rememberFloor(area, 5.6, P(-0.1, 0.2))
        Floor(t, plot, "A shape with four equal sides, and a card with a square corner", Seen("SEAT$beat", plot::at, v, a), lamp = false, hands = Modifier.finger(onDown = { o -> if (beat == 1) all.minBy { (a + it).p far plot.back(o) }.let { if ((a + it).p far plot.back(o) < 1.0) side(it) }; beat < 2 && !dir.busy }, onMove = { o, by -> if (beat == 0) to(dir.v + plot.round(a.p, o, by)) else all.minBy { (a + it).p far plot.back(o) }.let { if ((a + it).p far plot.back(o) < 0.8) side(it) } })) { p -> val q = ring(a, u, v).map { it.p }; card(p, a.p, dir.v, t, 2.4); if (beat == 1) for (d in all) ring(p, (a + d).p, t.up, 9.dp); for (i in 0..3) flour(p, q[i], q[(i + 1) % 4], if (beat == 2) t.good else t.line); if (beat == 1) arcMark(p, a.p, u.p, v.p, t.glow, 1.2); for (x in q) flower(p, x, false, Hue.turmeric, small = true); names(p, names, listOf(stepBy(u, a.p, t, toward = u.p.dir - 90, key = "u"), stepBy(v, a.p, t, toward = v.p.dir + 90, key = "v")), t.paper()) } } }
