package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz

// The stiff elbow: pour a line by its two rods, carry them, turn them as one piece, and watch the two numbers change places.

@Composable internal fun StiffElbow(stage: Stage) = when { stage.depth <= 1 -> Pouring(stage); stage.depth == 2 -> Folding(stage); else -> Testing(stage) }

private fun kept(u: S) = Keepsake("Turn a step a quarter: its two numbers change places, and one changes its sign.", "(a, b) → (−b, a)", "$u → ${u.left}")
/** Arrows and fingers stay on the five steps each way that every screen shows. */
internal fun S.on(right: Int = 5, up: Int = 5) = S(x.coerceIn(-5, right), y.coerceIn(-5, up))
/** "3 across became 3 up. 1 up became 1 back." */
internal fun became(u: S, v: S) = "'${walk(S(u.x, 0))}' became '${walk(S(0, v.y))}', and '${walk(S(0, u.y))}' became '${walk(S(v.x, 0))}'."

// ------------------------------------------------------------------------------------------------ depth 1: pour, carry, turn, home

private enum class One { POUR, POURED, CARRY, MEET, NEVER, MARK, TURN, TURNED, SUN, DAY, LAST }

@Composable private fun Pouring(stage: Stage) { val s = remember { Start.pick(stage.rng) }; val t = Hue.dawn; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val sq = s.square; val steps = remember { listOf(s.step, s.step.left, -s.step, s.step.right) }
    var beat by remember { mutableStateOf(One.POUR) }; var end by remember { mutableStateOf(s.at) }; var off by remember { mutableStateOf<S?>(null) }; var at by remember { mutableStateOf(s.at) }; var grab by remember { mutableStateOf(S.O) }; var mark by remember { mutableStateOf<S?>(null) }; var sides by remember { mutableIntStateOf(0) }; var wrongWay by remember { mutableStateOf("") }; var bet by remember { mutableStateOf<Boolean?>(null) }
    val taut = rememberEase(); val run = rememberEase(); val turn = rememberEase(); val light = rememberEase(); val bloom = rememberEase()
    if (beat == One.LAST) { AskView(stage, remember { Make.squareOn(stage.rng, false, true) }, "Done") { stage.done(kept(s.step)) }; return }
    fun pour(e: S) { if (e == end) return; end = e; off = null; buzz() }
    fun landed() { if (end == s.end) { beat = One.POURED; sides = 1; sounds.good(); taut.go(1.0, 500) } else if (end != s.at) off = end }
    fun settle() { val q = (turn.v / 90).roundToInt().coerceIn(-1, 2); turn.go(q * 90.0, 260) { wrongWay = when (q) { 1 -> ""; -1 -> "That is square-on too: a turn to the 'right'. This kolam grows to the left."; 2 -> "That is 'half' a turn. It lies along the line again."; else -> "" }
        if (q == 1) { sounds.note(392.0 + 90 * sides); if (beat == One.TURN && sides == 1) beat = One.TURNED else { sides++; turn.set(0.0); if (sides == 4) { beat = One.SUN; sounds.good() } } } } }
    fun next() { sides++; turn.set(0.0); beat = One.TURN }
    fun carry(to: S) { val a = to.on(5 - s.step.x, 5 - s.step.y); if (a != at) { at = a; buzz() } }
    fun rise() { beat = One.DAY; sounds.good(); bloom.go(1.0, 2200) }
    val fresh = end - s.at; val short = off?.let { s.end - it }
    val say = when (beat) { One.POUR -> if (short != null) "You stopped at $end. Go on: '${walk(short)}'." else "Paati calls a line from '${s.at}' to '${s.end}'. Pour it: across, then up."
        One.POURED -> "Take the start from the end: '${n(s.end.x)} − ${b(s.at.x)} = ${n(s.step.x)}' across, '${n(s.end.y)} − ${b(s.at.y)} = ${n(s.step.y)}' up."
        One.CARRY -> "Pick the elbow up. 'Pour the same step' from another dot."
        One.MEET -> "Two lines with the 'same step'. Follow them on and on. Will they ever meet?"
        One.NEVER -> "${if (bet == false) "They 'never' meet." else "Right, 'never'."} The same step keeps the same gap."
        One.MARK -> "Next side: 'square-on', and just as long. Mark the dot where it ends."
        One.TURN -> wrongWay.ifEmpty { if (sides == 1) "Now try it. Pull the end round to the 'left', a quarter turn." else if (sides == 2) "Carry it to the corner and turn it again." else "The step is now '${steps[2]}'. Turn once more to come home." }
        One.TURNED -> became(steps[0], steps[1])
        One.SUN -> "Four sides, and you are home at ${s.at}. Pull the 'sun' up."
        else -> "A 'tilted square', and you never measured a corner!" }
    val under = when (beat) { One.POUR -> if (short != null) "You need ${s.end}." else "Start at the yellow flower."; One.POURED -> "Both rods together are the 'step' ${s.step}."; One.CARRY -> if (at != s.at && (at - s.at) cross s.step == 0) "Here it lies on the same line. Try beside it." else "Drag it, or use the arrows."; One.NEVER -> "Lines like that are 'parallel'."
        One.MARK -> "Turn the elbow to the left in your mind."; One.TURN -> if (sides == 1) "The two rods are one stiff piece." else ""; One.TURNED -> { val m = (mark ?: s.end) - s.end; if (m == steps[1]) "Just where you put your flower." else if (m == steps[3]) "Yours is square-on too: a turn to the right." else if (m dot s.step == 0) "Yours is square-on, but not just as long." else "You marked $mark. It ends at ${s.end + steps[1]}." }; One.DAY -> "Its four steps: ${steps.joinToString("  ")}"; else -> "" }
    Yard(t, say, under, light.f, pad = {
        when (beat) { One.POUR -> { Plate(t, fresh); Arrows(t, "Pour") { d -> pour((end + d).on()); if (end == s.end) landed() } }
            One.POURED -> { Plate(t, s.step); Go(t, "Carry it") { beat = One.CARRY; at = s.at } }
            One.CARRY -> { Arrows(t, "Carry") { carry(at + it) }; Go(t, "Pour here", on = (at - s.at) cross s.step != 0) { beat = One.MEET; sounds.pop() } }
            One.MEET -> Line { Card(t, "They meet") { bet = false; beat = One.NEVER; run.go(1.0, 1400) }; Card(t, "Never") { bet = true; beat = One.NEVER; run.go(1.0, 1400) } }
            One.NEVER -> Go(t, "Next side") { beat = One.MARK; run.set(0.0) }
            One.MARK -> { Arrows(t, "Mark") { d -> mark = ((mark ?: s.end) + d).on() }; Go(t, "That dot", on = mark != null && mark != s.end) { val m = mark!!; val q = SquareOnQ(s.end, s.step, false, true, same = true); stage.answered(q, "${m - s.end}", q.right(m - s.end), look = Look.of(listOf((s.end + s.step).p, s.end.p), closed = false), stage = 2, turned = 90.0); beat = One.TURN } }
            One.TURN -> { Plate(t, steps[sides - 1], steps[sides], (turn.f / 90).coerceIn(0f, 1f)); Go(t, "Quarter turn", on = !turn.busy) { turn.go(90.0, 900) { settle() } } }
            One.TURNED -> { Plate(t, steps[1]); Go(t, "Next corner") { next() } }
            One.SUN -> Go(t, "Let the sun rise", on = !light.busy) { light.go(1.0, 1600) { rise() } }
            else -> Go(t, "One question") { beat = One.LAST } } }) { area -> val far = if (beat == One.TURN && sides > 1) (sq.map { it.x } + (sq[sides] + steps[sides - 1]).x).min() + 4 else 0; val home = beat == One.SUN || beat == One.DAY; val plot = rememberPan(area, if (home) 4.6 else 5.4, if (home) org.navgurukul.geometry.core.geo.centroid(sq.map { it.p }) * 0.8 else P(far.coerceAtMost(0), 0))
        val hands = Modifier.finger(onDown = { o -> when (beat) { One.POUR -> { val e = plot.near(o); (e.p far s.at.p) < 1.6 || (e.p far end.p) < 1.6 }; One.CARRY -> { grab = plot.near(o) - at; true }; One.MARK -> { mark = plot.near(o); true }; One.TURN -> !turn.busy; One.SUN -> !light.busy; else -> false } },
            onMove = { o, by -> when (beat) { One.POUR -> { val e = plot.near(o); if (abs(e.x) <= 5 && abs(e.y) <= 5) pour(e) }; One.CARRY -> carry(plot.near(o) - grab); One.MARK -> mark = plot.near(o); One.TURN -> { wrongWay = ""; turn.set((turn.v + plot.round(sq[sides].p, o, by)).coerceIn(-130.0, 200.0)) }; One.SUN -> light.lift(by, area.height); else -> {} } },
            onUp = { _, tapped -> when (beat) { One.POUR -> if (!tapped) landed(); One.TURN -> if (abs(turn.v) > 8) settle() else turn.go(0.0, 150); One.SUN -> light.drop(::rise); else -> {} } })
        Floor(t, plot, "Dots with a lamp at (0, 0)", Seen(beat.name, plot::at, s, sides), light.f, dots = 1 - 0.6f * light.f, axes = beat <= One.CARRY, hands = hands) { p -> val tags = ArrayList<Tag>()
            for (i in 0 until sides) flour(p, sq[i].p, sq[(i + 1) % 4].p, t.line, if (i == 0 && beat == One.POURED) taut.f else 1f)
            when (beat) { One.POUR, One.POURED -> { elbow(p, s.at.p, (end - s.at).p, t); if (beat == One.POUR && end != s.at) cap(p, end.p, t); tags += near("${s.at}", s.at.p, 250.0, t.ink, 16f); if (end != s.at) tags += near("$end", end.p, 70.0, t.glow, 17f) }
                One.CARRY -> { elbow(p, s.at.p, s.step.p, t, alpha = 0.35f, wide = 6.dp); elbow(p, at.p, s.step.p, t); if (at != s.at) { flour(p, at.p, (at + s.step).p, t.line, alpha = 0.6f); tags += near("$at", at.p, 240.0, t.ink, 16f); tags += near("${at + s.step}", (at + s.step).p, 60.0, t.ink, 16f) } }
                One.MEET, One.NEVER -> { val u = s.step.p * (4.5 * run.v); flour(p, at.p, (at + s.step).p, t.line); for (a in listOf(s.at.p, at.p)) { thread(p, a, a - u, t.glow); thread(p, a + s.step.p, a + s.step.p + u, t.glow) }; if (beat == One.MEET) { elbow(p, s.at.p, s.step.p, t, wide = 5.dp); elbow(p, at.p, s.step.p, t, wide = 5.dp) } }
                One.MARK -> { elbow(p, s.end.p, s.step.p, t); mark?.let { thread(p, s.end.p, it.p, t.glow); flower(p, it.p) }; tags += near("${s.end}", s.end.p, -110.0, t.ink, 16f) }
                One.TURN, One.TURNED -> { val a = sq[sides % 4]; val u = steps[sides - 1]; if (sides == 1) mark?.let { flower(p, it.p, live = false, small = true) }; if (sides == 1) thread(p, a.p, (a + u).p, t.line.copy(alpha = 0.4f)); turned(p, a, u, turn.v, t); val e = spin((a + u).p, a.p, turn.v); if (beat == One.TURN) cap(p, e, t, round = true); if (abs(turn.v - 90) < 0.5) squareMark(p, a.p, u.p * -1.0, u.left.p, t.good) }
                One.SUN -> sun(light.f, true)
                else -> { kolam(p, sq.map { it.p }, bloom.f); for (i in 0..3) squareMark(p, sq[i].p, (sq[(i + 3) % 4] - sq[i]).p, (sq[(i + 1) % 4] - sq[i]).p, t.good, alpha = bloom.f) } }
            if (beat != One.DAY) flower(p, s.at.p, false, Hue.turmeric, small = true); names(p, names, tags, t.paper(light.f)) } } }

/** The elbow with its slant line of flour, turned as one piece about the dot [a]. An upright rod of (0, 4) turns just as well. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.turned(p: org.navgurukul.geometry.kit.geo.Plot, a: S, u: S, deg: Double, t: Tone) { elbow(p, a.p, u.p, t, deg, a.p); if (!u.flat) flour(p, a.p, spin((a + u).p, a.p, deg), t.line, wide = 4.dp, grains = false) }

// ------------------------------------------------------------------------------------------------ depth 2: which numbers, how steep, how long, halfway

private enum class Two { ASK, LAID, TURN, TURNED, LAY, SWING, SWUNG, TILE, FOLD, HALF, LAST }

/** Lines with room to be laid end to end three times, and a little longer than their longer rod. */
internal val FOLDS = listOf(Start(S(-4, -3), S(3, 1)), Start(S(-5, -2), S(3, 1)), Start(S(-4, -3), S(3, 2)), Start(S(-5, -4), S(3, 2)), Start(S(-4, -2), S(2, 1)), Start(S(-5, -1), S(2, 1)))
@Composable private fun Folding(stage: Stage) { val s = remember { FOLDS.random(stage.rng) }; val t = Hue.dawn; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val set = rememberGeo(); val u = s.step; val v = u.left; val turnAt = S(-1, -2)
    var beat by remember { mutableStateOf(Two.ASK) }; val cards = remember { listOf(u, u.swapped, u.minused, v).shuffled(stage.rng) }; var said by remember { mutableStateOf<S?>(null) }; var times by remember { mutableIntStateOf(1) }; var bead by remember { mutableDoubleStateOf(0.2) }
    val show = rememberEase(); val turn = rememberEase(); val swing = rememberEase(); val tile = rememberEase(); val m2 = s.at + s.end; val q = remember { SquareOnQ(S.O, u, false, false) }
    if (beat == Two.LAST) { AskView(stage, remember { if (stage.rng.nextBoolean()) Make.far(stage.rng, true, true) else Make.middle(stage.rng, true, false, true) }, "Done") { stage.done(Keepsake("A step tells how steep a line is, how long it is, and where its middle lies.", "slope b ÷ a,  long √(a² + b²)", "$u: slope ${slope(u)}, √${u.sq} ≈ ${u.long.about()} long")) }; return }
    val pick = said; val down = u.p.dir
    fun settle() { val k = (turn.v / 90).roundToInt().coerceIn(-1, 1); turn.go(k * 90.0, 260) { if (k != 0) { beat = Two.TURNED; sounds.good() } } }
    fun swung() { swing.go(1.0, 300) { beat = Two.SWUNG; sounds.thud() } }
    fun fold(x: Double) { bead = if (abs(x - 0.5) < 0.045) 0.5 else x.coerceIn(0.06, 0.94); if (bead == 0.5) { beat = Two.HALF; sounds.good(); buzz() } }
    val now = if (turn.v < 0) u.right else v
    val say = when (beat) { Two.ASK -> "A line goes '${walk(u)}'. Which of these steps is 'square-on' to it?"
        Two.LAID -> if (pick!! dot u == 0) "Is the corner of $u and $pick really 'square'?" else if (pick == u) "$pick is the 'same' step: the two lines never even cross." else "$pick makes a corner of '${degrees(u, pick)}' with it. Too narrow."
        Two.TURN -> "Let the elbow say it. Pull its end round, a 'quarter turn'."
        Two.TURNED -> became(u, now); Two.LAY -> if (times == 1) "Up ÷ across is '${u.y} ÷ ${u.x}'. Lay the elbow once more: does the line get 'steeper'?" else "Now '${n(u.y * times)} ÷ ${n(u.x * times)}'. That is still ${slope(u)}: the 'slope' stays."
        Two.SWING -> "How 'long' is this line? Swing it down on the row."
        Two.SWUNG -> "It ends past '${u.x} steps', so counting dots is not enough."
        Two.TILE -> "Tiles on the rods: '${u.x * u.x} + ${u.y * u.y} = ${u.sq}'. So the line is '√${u.sq} ≈ ${u.long.about()}' steps long."
        Two.FOLD -> "Slide the bead until the two small elbows are 'just the same'."
        else -> "The middle is '${halves(m2)}'. 'Add' the two ends, then 'halve'." }
    val under = when (beat) { Two.LAID -> if (pick!! dot u == 0) "" else "Square-on is 90°."; Two.TURNED -> if (turn.v < 0) "To the right it is ${u.right}, to the left $v. Both are square-on." else if (pick == v) "$v, as you said." else "So it is '$v', not $pick."; Two.LAY -> if (times > 1) "Parallel lines have the same slope." else ""; Two.SWING -> "Pull its end down and see how far it reaches."
        Two.FOLD -> "${part(u, bead)} and ${part(u, 1 - bead)}"; Two.HALF -> "'${sum(s.at.x, s.end.x)} = ${n(m2.x)}', and half of that is ${half(m2.x)}."; else -> "" }
    Yard(t, say, under, pad = { when (beat) {
        Two.ASK -> Line { for (c in cards) Card(t, "$c", size = 17) { said = c; stage.answered(q, "$c", q.right(c), guess = 0.25, stage = 2, turned = 90.0); beat = Two.LAID; show.go(1.0, 900); if (c == v) sounds.pop() else sounds.thud() } }
        Two.LAID -> { Plate(t, u); Go(t, "Turn the elbow") { beat = Two.TURN } }
        Two.TURN -> { Plate(t, u, now, (abs(turn.f) / 90).coerceIn(0f, 1f)); Go(t, "Quarter turn", on = !turn.busy) { turn.go(90.0, 900) { settle() } } }
        Two.TURNED -> { Plate(t, now); Go(t, "How steep is it?") { beat = Two.LAY } }
        Two.LAY -> Line { if (times < 3) Card(t, "Once more", size = 19) { times++; sounds.note(330.0 + 60 * times) }; if (times > 1) Go(t, "How long is it?") { beat = Two.SWING; times = 1 } }
        Two.SWING -> Go(t, "Swing it down", on = !swing.busy) { swing.go(1.0, 1200) { swung() } }
        Two.SWUNG -> Go(t, "Stand tiles on the rods") { beat = Two.TILE; tile.go(1.0, 1500) }
        Two.TILE -> Go(t, "Where is its middle?") { beat = Two.FOLD }
        Two.FOLD -> { Arrows(t, "Bead", only = "left right") { fold(bead + it.x * 0.1) } }
        else -> Go(t, "One question") { beat = Two.LAST } } }) { area ->
        val lo = if (beat < Two.SWING) P(-5.4, -5.4) else if (beat < Two.FOLD) s.at.p - P(0.8, u.x + 0.2) else s.at.p - P(1.0, 1.0); val hi = if (beat < Two.SWING) P(5.4, 5.4) else if (beat < Two.FOLD) s.at.p + P(5.2, u.y + 0.9) else P(0.8, 0.8); val plot = rememberPan(area, (hi.x - lo.x) / 2, (lo + hi) / 2.0, (hi.y - lo.y) / 2)
        val hands = Modifier.finger(onDown = { beat == Two.TURN && !turn.busy || beat == Two.SWING && !swing.busy || beat == Two.FOLD }, onMove = { o, by -> when (beat) { Two.TURN -> turn.set((turn.v + plot.round(turnAt.p, o, by)).coerceIn(-130.0, 130.0)); Two.SWING -> swing.set((swing.v - plot.round(s.at.p, o, by) / down).coerceIn(0.0, 1.0)); Two.FOLD -> { val a = plot.back(o) - s.at.p; fold((a dot u.p) / u.sq) }; else -> {} } },
            onUp = { _, _ -> when (beat) { Two.TURN -> if (abs(turn.v) > 8) settle() else turn.go(0.0, 150); Two.SWING -> if (swing.v > 0.6) swung() else swing.go(0.0, 200); else -> {} } })
        Floor(t, plot, if (beat == Two.ASK) "A step $u" else "A line with step $u on the dots", Seen(beat.name, plot::at, s, bead), dots = if (beat == Two.ASK) 0f else 1f, lamp = beat != Two.ASK, axes = beat >= Two.FOLD, hands = hands) { p -> val tags = ArrayList<Tag>(); val a = turnAt; val k = show.f
            when (beat) { Two.ASK -> { val c = Offset(size.width / 2, size.height / 2); geo(set, "$u", c, display(54.dp.toSp(), t.ink)) }
                Two.LAID, Two.TURN, Two.TURNED -> { flour(p, a.p - u.p, a.p, t.line, alpha = 0.5f); flour(p, a.p, (a + u).p, t.line); val g = (a + pick!!).p; val c = if (pick dot u == 0 && beat == Two.LAID) t.glow else if (pick dot u == 0) t.good else t.miss
                    if (pick != u) { flour(p, a.p, g, c, k, 4.dp, grains = false); if (k > 0.9f && pick dot u != 0) { arcMark(p, a.p, u.p, pick.p, t.miss, 1.0); if (beat == Two.LAID) tags += near(degrees(u, pick), a.p + (u.p.unit + pick.p.unit).unit * 1.1, (u + pick).p.dir, t.miss, 17f) }; tags += stepBy(pick, a.p, t, c, key = "pick") } else flour(p, a.p, g, t.miss, k, 3.dp, grains = false)
                    if (beat != Two.LAID) { turned(p, a, u, turn.v, t); if (beat == Two.TURN) cap(p, spin((a + u).p, a.p, turn.v), t, round = true) else squareMark(p, a.p, u.p, now.p, t.good); if (beat == Two.TURNED && now != pick) tags += stepBy(now, a.p, t, t.good, key = "true") } else elbow(p, a.p, u.p, t); flower(p, a.p, false, Hue.turmeric, small = true) }
                Two.LAY -> { for (i in 0 until times) elbow(p, (s.at + u * i).p, u.p, t); flour(p, s.at.p, (s.at + u * times).p, t.line); tags += stepBy(u * times, s.at.p, t, key = "laid"); flower(p, s.at.p, false, Hue.turmeric, small = true) }
                Two.SWING, Two.SWUNG, Two.TILE -> { if (beat == Two.TILE) { val c = (s.at + S(u.x, 0)).p; tiles(p, s.at.p, c, t.across, tile.f); tiles(p, c, s.end.p, t.up, tile.f * 1.4f, true) }; if (beat != Two.TILE) thread(p, s.at.p, s.end.p, t.line.copy(alpha = 0.4f)) else elbow(p, s.at.p, u.p, t)
                    val d = (1 - swing.v) * down * PI / 180; val e = s.at.p + P(cos(d), sin(d)) * u.p.len; if (beat != Two.TILE) { for (i in 1..4) tags += near("$i", (s.at + S(i, 0)).p, -90.0, t.ink, 16f, "r$i"); flour(p, s.at.p, e, t.line); if (beat == Two.SWING) cap(p, e, t) else ring(p, e, t.glow, 7.dp, dash = false) } else { flour(p, s.at.p, s.end.p, t.line); tags += near("√${u.sq} ≈ ${u.long.about()}", (s.at.p + s.end.p) / 2.0, free(u.p), t.ink, 18f) }; flower(p, s.at.p, false, Hue.turmeric, small = true) }
                else -> { val h = u.p * bead; val c = s.at.p + h; elbow(p, s.at.p, h, t); elbow(p, c, u.p - h, t); flour(p, s.at.p, s.end.p, t.line); flower(p, s.at.p, false, Hue.turmeric, small = true); if (beat == Two.FOLD) cap(p, c, t) else flower(p, c); tags += near("${s.at}", s.at.p, 200.0, t.ink, 16f); tags += near("${s.end}", s.end.p, 50.0, t.ink, 16f); if (beat == Two.HALF) tags += near(halves(m2), c, 110.0, t.glow, 18f) } }
            names(p, names, tags, t.paper()) } } }
private fun part(u: S, k: Double) = "'${one(u.x * k)} across, ${one(u.y * k)} up'"
private fun one(v: Double) = if (abs(v * 2 - (v * 2).roundToInt()) < 1e-6) half((v * 2).roundToInt()) else "%.1f".format(java.util.Locale.US, v)

// ------------------------------------------------------------------------------------------------ depth 3: one test for all

private enum class Three { CORNERS, ROD, TURN, TURNED, ZERO, FOUND, LAST }

@Composable private fun Testing(stage: Stage) { val t = Hue.dawn; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val turn = rememberEase(); val all = rememberEase(); val rod = remember { S(0, stage.rng.nextInt(3, 5)) }; val at = S(2, -2); val u = remember { listOf(S(2, 1), S(1, 2), S(2, -1), S(-1, 2)).random(stage.rng) }
    var beat by remember { mutableStateOf(Three.CORNERS) }; var bet by remember { mutableStateOf<String?>(null) }; var end by remember { mutableStateOf(S(3, 3)) }; var found by remember { mutableStateOf(listOf<S>()) }
    if (beat == Three.CORNERS) { AskView(stage, remember { generateSequence { Make.last(stage.rng, false, true) }.first { it.step.sq >= 10 } }, "Go on") { beat = Three.ROD }; return }
    if (beat == Three.LAST) { AskView(stage, remember { Make.squareOn(stage.rng, true, false) }, "Done") { stage.done(Keepsake("Two steps are square-on exactly when across × across and up × up add up to 0.", "a × p + b × q = 0", "$u and ${u.left}: ${sum(u.x * u.left.x, u.y * u.left.y)} = 0")) }; return }
    fun settle() { val k = (turn.v / 90).roundToInt().coerceIn(-1, 1); turn.go(k * 90.0, 260) { if (k != 0) { beat = Three.TURNED; sounds.good() } } }
    val now = if (turn.v < 0) rod.right else rod.left; val z = u dot end
    fun put(to: S) { val e = to.on(); if (e == end) return; end = e; buzz(); if (!e.still && u dot e == 0 && e !in found) { found = found + e; sounds.note(392.0 + 100 * found.size); if (found.size == 3) { beat = Three.FOUND; all.go(1.0, 1200); sounds.good() } } }
    val say = when (beat) { Three.ROD -> if (bet == null) "This step is $rod: 'no across' at all. What is its slope, up ÷ across?" else "'${rod.y} ÷ 0' has no answer. A line straight up has 'no slope number'."
        Three.TURN -> "Can it still be turned? Pull it round a 'quarter'."; Three.TURNED -> "$rod became '$now'. The numbers swap even with no slope."
        Three.ZERO -> if (found.isEmpty()) "Move the end until the sum below is '0'." else "'${found.size} of 3' found. Move on to another '0'."; else -> "All three are 'square-on' to $u, and all on one line." }
    val under = when (beat) { Three.ROD -> if (bet == "0") "Slope 0 is a 'flat' line: 0 ÷ ${rod.y}." else if (bet == "${rod.y}") "Slope ${rod.y} climbs ${rod.y} for 'one across', not for none." else ""; Three.TURNED -> "So we need a test that works for every line."; Three.ZERO -> if (end.still) "That is no step. Move off the lamp." else if (z == 0) "'0' means a square corner." else "${n(z)} is ${if (z > 0) "above" else "below"} 0: the corner is '${degrees(u, end)}'."; Three.FOUND -> "Above 0 is narrow, below 0 is wide, '0' is square."; else -> "" }
    Yard(t, say, under, pad = { when (beat) {
        Three.ROD -> if (bet == null) Line { for (c in listOf("0", "${rod.y}", "No number")) Card(t, c, size = 19) { bet = c; if (c.length > 1) sounds.good() else sounds.thud() } } else Go(t, "Turn it") { beat = Three.TURN }
        Three.TURN -> { Plate(t, rod, now, (abs(turn.f) / 90).coerceIn(0f, 1f)); Go(t, "Quarter turn", on = !turn.busy) { turn.go(90.0, 900) { settle() } } }
        Three.TURNED -> { Plate(t, now); Go(t, "The test") { beat = Three.ZERO } }
        Three.ZERO -> { Row0(t, u, end); Arrows(t, "End") { put(end + it) } }
        else -> { Row0(t, u, end); Go(t, "One question") { beat = Three.LAST } } } }) { area -> val plot = rememberFloor(area)
        val hands = Modifier.finger(onDown = { o -> if (beat == Three.ZERO) { put(plot.near(o)); true } else beat == Three.TURN && !turn.busy }, onMove = { o, by -> if (beat == Three.ZERO) put(plot.near(o)) else if (beat == Three.TURN) turn.set((turn.v + plot.round(at.p, o, by)).coerceIn(-130.0, 130.0)) }, onUp = { _, _ -> if (beat == Three.TURN) { if (abs(turn.v) > 8) settle() else turn.go(0.0, 150) } })
        Floor(t, plot, "Dots with a lamp at (0, 0)", Seen(beat.name, plot::at, u, end), hands = hands) { p -> val tags = ArrayList<Tag>()
            if (beat <= Three.TURNED) { if (beat != Three.ROD) thread(p, at.p, (at + rod).p, t.line.copy(alpha = 0.4f)); elbow(p, at.p, rod.p, t, turn.v, at.p, wide = 9.dp); val e = spin((at + rod).p, at.p, turn.v); if (beat == Three.TURN) cap(p, e, t, round = true); if (beat == Three.TURNED) { squareMark(p, at.p, rod.p, now.p, t.good); tags += stepBy(now, at.p, t, t.good, key = "now") } else if (beat == Three.ROD) tags += stepBy(rod, at.p, t); flower(p, at.p, false, Hue.turmeric, small = true) }
            else { val w = u.left.p; if (all.v > 0) thread(p, w * (-5 * all.v), w * (5 * all.v), t.good); for (f in found) { flour(p, P.O, f.p, t.good, wide = 3.dp, grains = false); flower(p, f.p, false, Hue.turmeric, small = true) }; elbow(p, P.O, u.p, t, wide = 6.dp); flour(p, P.O, u.p, t.line); tags += near("$u", u.p, 20.0, t.ink, 17f)
                if (!end.still) { if (z != 0) { elbow(p, P.O, end.p, t, wide = 6.dp, alpha = 0.8f); flour(p, P.O, end.p, t.line, wide = 4.dp); if (u cross end != 0) arcMark(p, P.O, u.p, end.p, t.miss, 1.0) } else squareMark(p, P.O, u.p, end.p, t.good); tags += near("$end", end.p, end.p.dir, if (z == 0) t.good else t.ink, 17f, "end") }; if (beat == Three.ZERO) cap(p, end.p, t) }
            names(p, names, tags, t.paper()) } } }
/** The live sum: across times across, up times up. */
@Composable private fun Row0(t: Tone, u: S, v: S) = org.navgurukul.geometry.kit.geo.Geo("${test(u, v)} = ${n(u dot v)}", style = display(23.sp, if (u dot v == 0 && !v.still) t.good else t.ink))
