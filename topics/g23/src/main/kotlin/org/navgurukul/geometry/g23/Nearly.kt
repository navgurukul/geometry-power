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
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz


// Would you bet on it? The eye goes first and is never marked. Then the steps decide.

private enum class Eye { LOOK, STEPS, TRY, TRUTH, SMALL, ONE, LAST }
/** Lines to fool the eye with: from each some dot is reached whose sum misses 0 by just 1. */
internal val FOOLS = listOf(S(3, 2) to S(-1, 4), S(2, 3) to S(-4, 1))
/** Does [e] fool the eye beside [u]? The sum misses 0 by 1, and the corner looks square. */
internal fun fools(u: S, e: S) = abs(u dot e) == 1 && abs(corner(u, e) - 90) < 6
/** Is the corner between [u] and [v] a square one? */
internal data class SquareQ(val u: S, val v: S) : Quest() { override val family = "square-on"; override val dots = true; override val ground = Ground.FLOOR; override val difficulty = hard(.55 + .05 * minuses(u.x, u.y, v.x, v.y)); override val answer = if (u dot v == 0) YES else NO; override val bugAnswers = emptyMap<String, String>()
    companion object { const val YES = "square-on"; const val NO = "not square-on" } }

@Composable internal fun Nearly(stage: Stage) { val t = Hue.noon; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val deep = stage.depth >= 3
    val bets = remember { val r = stage.rng; val yes = listOf(true, false, r.nextBoolean()).shuffled(r); val rows = if (deep) listOf(false, true, false) else listOf(true, false, r.nextBoolean()); rows.zip(yes) { row, y -> if (row) Bet.row(r, y) else Bet.corner(r, y) } }
    var i by remember { mutableIntStateOf(0) }; var beat by remember { mutableStateOf(Eye.LOOK) }; var eye by remember { mutableStateOf<Boolean?>(null) }; var ok by remember { mutableStateOf(false) }; val fool = remember { FOOLS.random(stage.rng) }; val u0 = fool.first; var end by remember { mutableStateOf(fool.second) }; var tip by remember { mutableStateOf<P?>(null) }; val k = rememberEase()
    if (beat == Eye.LAST) { AskView(stage, remember { if (deep) Make.name(stage.rng, Kind.PARALLELOGRAM, true, false, false) else Make.row(stage.rng, stage.rng.nextBoolean(), false) }, "Done") { stage.done(if (deep) Keepsake("A corner can look square and not be square. Its sum is 0, or it misses 0 by at least 1.", "a × p + b × q = 0", "$u0 and $end: the sum is ${n(u0 dot end)}, so not square") else bets.first { it.row }.let { Keepsake("The eye can be fooled. Dots are in one row only when up ÷ across is the same for both steps.", "b ÷ a = d ÷ c", "${it.u}, ${it.v}: ${slopes(it.u, it.v).replace("'", "")}") }) }; return }
    val b = bets[i]; val word = if (b.row) "in one row" else "a square corner"
    fun decide(yes: Boolean) { ok = yes == b.yes; val q: Quest = if (b.row) RowQ(S.O, b.u, b.u + b.v, true) else SquareQ(b.u, b.v); val s = b.dots.map { it.p }
        stage.answered(q, if (b.row) (if (yes) RowQ.YES else RowQ.NO) else if (yes) SquareQ.YES else SquareQ.NO, ok, guess = 0.5, look = Look.of(s, closed = false), stage = 3); beat = Eye.TRY; k.set(0.0); tip = null; sounds.pop() }
    /** The finger has pulled the string to the last dot, or turned the elbow a quarter: now it shows. */
    fun shown() { beat = Eye.TRUTH; tip = null; if (b.row) k.set(maxOf(k.v, 0.6)); k.go(1.0, 900) { if (ok) sounds.good() else sounds.thud() } }
    fun tryIt() { if (b.row) k.go(0.6, 700) { shown() } else k.go(1.0, 900) { shown() } }
    fun on() { when { i < bets.size - 1 -> { i++; beat = Eye.LOOK; eye = null; k.set(0.0); stage.asked() }; deep -> beat = Eye.SMALL; else -> beat = Eye.LAST } }
    val miss = u0 dot end
    fun fooled() { if (beat == Eye.SMALL && fools(u0, end)) { beat = Eye.ONE; sounds.good() } }
    /** Under a finger the screen waits until it is lifted, so that nothing slides away below it. */
    fun put(e: S) { if (e == end || abs(e.x) > 5 || abs(e.y) > 5 || e.still) return; end = e; buzz() }
    val say = when (beat) { Eye.LOOK -> if (b.row) "Are these three dots 'in one row'? Would you bet on it?" else "Is this a 'square corner'? Would you bet on it?"
        Eye.STEPS -> "Now the steps: '${b.u}' and '${b.v}'. ${if (b.row) "Do they climb the 'same way'?" else "Do these add up to '0'?"}"
        Eye.TRY -> if (b.row) "Check it: pull a thread from the 'first' dot to the 'last'." else "Check it: turn the elbow a 'quarter'. Will it lie along the other line?"
        Eye.TRUTH -> (if (ok) "Yes: " else "Look again: ") + (if (b.row) "they are" else "it is") + (if (b.yes) " '$word'." else " 'not' $word.")
        Eye.SMALL -> "Now 'you' fool the eye: miss 0 by just '1', with a corner that looks square."; else -> "The corner is '${degrees(u0, end)}', yet the sum is ${n(miss)}. On dots no miss is smaller than '1'." }
    val under = when (beat) { Eye.LOOK -> "Bet ${i + 1} of ${bets.size}, only by eye."; Eye.STEPS -> if (b.row) "Is 'up ÷ across' the same for both?" else test(b.u, b.v); Eye.TRY -> if (b.row) "Watch the middle dot." else ""; Eye.TRUTH -> if (b.row) "Up ÷ across: ${slopes(b.u, b.v)}." else "'${test(b.u, b.v)} = ${n(b.miss)}'${if (b.yes) "" else ". This corner is ${degrees(b.u, b.v)}, the dashed one 90°"}."
        Eye.SMALL -> "Corner '${degrees(u0, end)}'"; else -> "That is why numbers cannot be fooled." }
    Yard(t, say, under, pad = { when (beat) {
        Eye.LOOK -> Line { Card(t, "I bet it is") { eye = true; beat = Eye.STEPS; k.go(1.0, 900) }; Card(t, "I bet it is not") { eye = false; beat = Eye.STEPS; k.go(1.0, 900) } }
        Eye.STEPS -> Line { Card(t, if (b.row) "In one row" else "Square") { decide(true) }; Card(t, if (b.row) "Not in one row" else "Not square") { decide(false) } }
        Eye.TRY -> Go(t, if (b.row) "Pull the thread" else "Quarter turn", on = !k.busy) { tryIt() }
        Eye.TRUTH -> Go(t, if (i < bets.size - 1) "Next bet" else if (deep) "My turn to fool" else "One question", on = !k.busy) { on() }
        Eye.SMALL, Eye.ONE -> { Geo("${test(u0, end)} = ${n(miss)}", style = display(23.sp, if (abs(miss) == 1) t.good else t.ink)); if (beat == Eye.SMALL) Arrows(t, "End") { put(end + it); fooled() } else Go(t, "One question") { beat = Eye.LAST } }
        else -> {} } }) { area -> val mine = beat == Eye.SMALL || beat == Eye.ONE; val ps = if (mine) emptyList() else b.dots; val plot = if (mine) rememberFloor(area) else rememberView(area, ps, if (beat >= Eye.TRY && !b.row) listOf(b.u.left) else emptyList(), if (beat == Eye.TRY) 1f else k.f, 4.0)
        val hands = Modifier.finger(onDown = { o -> when (beat) { Eye.SMALL -> { put(plot.near(o)); true }; Eye.TRY -> !k.busy; else -> false } }, onMove = { o, by -> when (beat) { Eye.SMALL -> put(plot.near(o)); Eye.TRY -> if (b.row) tip = plot.back(o) else k.set((k.v + plot.round(P.O, o, by) / 90).coerceIn(0.0, 1.05)); else -> {} } },
            onUp = { _, _ -> if (beat == Eye.SMALL) fooled() else if (beat == Eye.TRY) { if (b.row) { if (tip != null && tip!! far b.dots[2].p < 1.3) shown() else tip = null } else if (k.v > 0.6) k.go(1.0, 250) { shown() } else k.go(0.0, 200) } })
        Floor(t, plot, if (b.row) "Three dots, almost in line" else "Two lines from the lamp", Seen(beat.name, plot::at, if (mine) u0 else b, end), dots = 0.8f, lamp = !b.row || mine, hands = hands) { p -> val tags = ArrayList<Tag>(); val c = t.line
            if (mine) { elbow(p, P.O, u0.p, t, wide = 6.dp); flour(p, P.O, u0.p, c); elbow(p, P.O, end.p, t, wide = 6.dp, alpha = 0.8f); flour(p, P.O, end.p, c); tags += near("$u0", u0.p, 20.0, t.ink, 17f); tags += near("$end", end.p, end.p.dir, t.ink, 17f, "end"); if (beat == Eye.ONE) thread(p, P.O, u0.left.p * (end.p.len / u0.p.len), t.miss) else cap(p, end.p, t) }
            else if (b.row) { val d = b.dots; if (beat != Eye.LOOK) { val a = if (beat == Eye.STEPS) k.f else 1f; elbow(p, d[0].p, b.u.p, t, alpha = a, wide = 5.dp); elbow(p, d[1].p, b.v.p, t, alpha = a, wide = 5.dp); tags += near("${b.u}", d[0].p + b.u.p / 2.0, if (b.u.y > 0) 125.0 else -125.0, t.ink, 16f, "u"); tags += near("${b.v}", d[1].p + b.v.p / 2.0, if (b.u.y > 0) 125.0 else -125.0, t.ink, 16f, "v") }
                if (beat == Eye.TRY) { thread(p, d[0].p, tip ?: (d[0].p + d[2].p * (k.v / 0.6).coerceAtMost(1.0)), c, 1.6.dp, dash = false); if (tip == null && !k.busy) { cap(p, d[0].p, t); ring(p, d[2].p, t.glow, 15.dp) } }; if (beat == Eye.TRUTH) { thread(p, d[0].p, d[0].p + d[2].p, c, 1.6.dp, dash = false); lens(p, d[0].p, d[1].p, d[2].p, Offset(size.width - 62.dp.toPx(), if (b.u.y > 0) size.height - 62.dp.toPx() else 62.dp.toPx()), t, 9f, ((k.f - 0.6f) / 0.4f).coerceIn(0f, 1f)) }; for (x in d) flower(p, x.p, false, small = true) }
            else { if (beat != Eye.LOOK) { val a = if (beat == Eye.STEPS) k.f else 1f; elbow(p, P.O, b.u.p, t, alpha = a, wide = 5.dp); if (beat == Eye.STEPS) elbow(p, P.O, b.v.p, t, alpha = a, wide = 5.dp); tags += near("${b.u}", b.u.p, 90.0, t.ink, 16f, "u"); tags += near("${b.v}", b.v.p, 90.0, t.ink, 16f, "v") }
                flour(p, P.O, b.u.p, c, wide = 4.dp); flour(p, P.O, b.v.p, c, wide = 4.dp); if (beat == Eye.TRY && !k.busy) cap(p, spin(b.u.p, P.O, 90 * k.v), t, round = true); if (beat == Eye.TRY || beat == Eye.TRUTH) { elbow(p, P.O, b.u.p, t, 90 * k.v, P.O, alpha = 0.75f, wide = 5.dp); thread(p, P.O, spin(b.u.p, P.O, 90 * k.v) * (b.v.p.len / b.u.p.len).coerceAtLeast(1.0), if (beat == Eye.TRY) t.glow else if (b.yes) t.good else t.miss, 2.5.dp); if (beat == Eye.TRUTH && b.yes && k.v > 0.95) squareMark(p, P.O, b.u.p, b.v.p, t.good) } }
            names(p, names, tags, t.paper()) } } }
