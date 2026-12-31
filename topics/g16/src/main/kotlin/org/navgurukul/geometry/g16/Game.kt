package org.navgurukul.geometry.g16

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Confetti
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.sin

// "Before the Drums": the last dancer misses her mark. One change to the ribbons, then the drums, and the row runs on.

internal enum class Hold { PUSH, SWAP, TAKE }
internal enum class Phase { PLAN, RUN, MISS, HOME }
/** One floor being played. */
@Stable internal class Gig(val b: Board) {
    var hold by mutableStateOf(Hold.PUSH); var pick by mutableIntStateOf(-1); var change by mutableStateOf<Change?>(null); var phase by mutableStateOf(Phase.PLAN); var tries by mutableIntStateOf(0)
    /** Where everyone stood when the drums last stopped. */ var stood by mutableStateOf(b.row()); var run by mutableIntStateOf(0); var t by mutableFloatStateOf(1f); var led by mutableStateOf(P.O); /** The finger stayed long on a ribbon and moved it little. */ var lost by mutableStateOf(false); var note by mutableStateOf("")
    val ribs get() = change?.on(b.ribs) ?: b.ribs; /** Where the numbers sit on the ribbons. */ val beads = beadPlaces(b); val names = if (b.level >= 2) (if (b.level >= 4) Hold.entries.toList() else listOf(Hold.PUSH, Hold.SWAP)) else listOf(Hold.PUSH); val miss get() = b.miss(ribs)
    /** Two ribbons lying on the same line would hide each other, and a pushed one stays on the floor: the changes on offer are the board's own. */
    fun use(h: Hold) { hold = h; change = null; note = ""; if (h != Hold.PUSH) pick = -1; if (phase == Phase.MISS) phase = Phase.PLAN }
    fun tap(i: Int) { if (phase == Phase.MISS) phase = Phase.PLAN; note = ""; when (hold) {
        Hold.PUSH -> if (b.ribs[i].nailed) { note = "Ribbon ${i + 1} is 'nailed'. It cannot be pushed." } else { if (pick != i) change = null; pick = i }
        Hold.SWAP -> if (change != null) { change = null; pick = i } else if (pick < 0) pick = i else if (pick == i) pick = -1 else { change = Change.Swap(minOf(pick, i), maxOf(pick, i)); pick = -1 }
        Hold.TAKE -> { pick = i; change = Change.Take(i) } } }
    val pushed get() = (change as? Change.Push)?.k ?: 0
    fun push(k: Int) { if (pick < 0 || hold != Hold.PUSH) return; if (phase == Phase.MISS) phase = Phase.PLAN; note = ""; val r = b.ribs[pick]; change = if (k == 0) null else Change.Push(pick, k, r.lie.slanted).takeIf { it in b.changes } ?: change }
    /** How many of its own steps a ribbon moves when the finger goes by [v]. */
    fun steps(i: Int, v: P) = when (b.ribs[i].lie) { Lie.UPRIGHT -> v.x * 2; Lie.LEVEL -> v.y * 2; Lie.RISING -> v.y - v.x; Lie.FALLING -> v.y + v.x }
    fun near(p: P): Int = ribs.indices.map { it to abs((p - ribs[it].at) cross ribs[it].way) }.filter { it.second < 1.1 }.minByOrNull { it.second }?.first ?: -1
}
internal const val STAGE = 7.2
private val DANCERS get() = NAMES

/** The floor by lamplight, the row, the mark. A finger may pull a ribbon, or lead the row once it is right. */
@Composable internal fun BoxScope.DrumFloor(g: Gig, size: Size, still: Boolean, lamps: Int = -1, all: Int = 4, hint: Boolean = false, onHome: Boolean = true, onTrail: ((List<Triple<Number, Number, Number>>, Double) -> Unit)? = null) { val trail = remember(g) { ArrayList<Triple<Number, Number, Number>>() }; val density = LocalDensity.current.density; val set = rememberGeo(); val fig = remember { Figure16() }; val plot = remember(size) { middle(size, STAGE) }; val (time, wake) = rememberIdle(still); var pull by remember(g) { mutableStateOf(P.O) }; var from by remember(g) { mutableIntStateOf(0) }; val beam = remember { Path() }
    Ground(Turf.NIGHT, STAGE, half = 6)
    Canvas(Modifier.fillMaxSize().then(wake).testTag("scene").semantics { contentDescription = tellFloor(g); shows(Seen(g.phase.name, plot::at, g)) }.fingerFor(g to (g.phase == Phase.RUN), onDown = { o -> val p = plot.back(o); if (g.phase == Phase.RUN) false else if (g.phase == Phase.HOME) onHome else { val i = g.near(p); if (i < 0) false else { if (g.hold == Hold.PUSH) { if (g.pick != i || g.b.ribs[i].nailed) g.tap(i); pull = P.O; from = g.pushed; trail.clear() }; true } } },
        onMove = { o, by -> val v = plot.back(o) - plot.back(o - by); if (g.phase == Phase.HOME) lead(g, v) else if (g.hold == Hold.PUSH && g.pick >= 0 && !(g.note.isNotEmpty())) { pull += v; trail += Triple(SystemClock.uptimeMillis(), o.x / density, o.y / density); val slant = g.b.ribs[g.pick].lie.slanted; val k = (from + Math.rint(g.steps(g.pick, pull)).toInt()).coerceIn(if (slant) -3..3 else -6..6); g.push(k) } }, onUp = { o, tapped -> if (!tapped && trail.size > 6) onTrail?.invoke(trail.toList(), (size.width / density).toDouble()); if (tapped && g.phase != Phase.HOME && g.hold != Hold.PUSH) { val i = g.near(plot.back(o)); if (i >= 0) g.tap(i) } })) {
        plot.ink.clear(); val ribs = g.ribs; val crowd = g.b.ribs.size > 3; val tag = (if (crowd) 8.5f else 9.5f).dp.toPx(); val inset = 17.dp.toPx(); val c = g.change; val box = Size(size.width, size.height)
        if (c is Change.Push) { val r = g.b.ribs[c.i]; side(plot, r.at - r.way * 20.0, r.at + r.way * 20.0, Color.White.copy(alpha = 0.45f), 2.dp, dash = true) }; if (c is Change.Take) { val r = g.b.ribs[c.i]; side(plot, r.at - r.way * 20.0, r.at + r.way * 20.0, SILKS[c.i % 4].color.copy(alpha = 0.7f), 2.dp, dash = true) }
        // A ribbon keeps its own silk when numbers change places: the number tells the order.
        val silk = ribs.map { r -> g.b.ribs.indexOfFirst { it.lie == r.lie && it.c == r.c }.let { i -> if (i >= 0) i else (c as? Change.Push)?.i ?: 0 } }
        ribs.forEachIndexed { i, r -> ribbon(plot, r.at, r.way, silk[i], bright = i == g.pick && g.phase == Phase.PLAN && c !is Change.Take || c is Change.Swap && (i == c.i || i == c.j) && g.phase == Phase.PLAN) }
        ribs.forEachIndexed { i, r -> val t = g.beads[silk[i]].coerceIn(-reach(r.at, -r.way), reach(r.at, r.way)); val o = plot.at(r.at + r.way * t); grip(set, plot, plot.back(Offset(o.x.coerceIn(inset, box.width - inset), o.y.coerceIn(inset, box.height - inset))), r.way, i, loose = g.phase == Phase.PLAN && g.hold == Hold.PUSH && !r.nailed, nailed = r.nailed, r = if (crowd) 13.dp.toPx() else 15.dp.toPx()) }
        val goal = (g.b.stand then g.b.goal).let { if (g.led == P.O) it else (g.b.stand then Move.slide(g.led) then g.b.goal) }.frame(); val glow = plot.at(goal.o); for (k in 0..13) drawCircle(Color(0xFFFFE9A0).copy(alpha = 0.034f), plot.px(2.4 - 0.16 * k), glow); if (g.phase != Phase.HOME) { fig.chalk(this, plot, goal, s = SMALL, color = Hue.chalk); handTag(set, plot, goal, (g.b.stand then g.b.goal).over, SMALL, tag) }
        val row = if (g.phase == Phase.RUN || g.phase == Phase.HOME || g.phase == Phase.MISS) chain(g) else g.stood; val pale = g.phase == Phase.PLAN && c != null
        row.forEachIndexed { i, m -> if (g.phase == Phase.RUN && i > g.run) return@forEachIndexed; val mv = g.phase == Phase.RUN && i == g.run && i > 0; val f = if (mv) row[i - 1].partly(ribs[i - 1].move, smooth(g.t)) else m.frame(); val hop = if (g.phase == Phase.HOME && !still) abs(sin(time.value * 4f + i * 0.9f)) * 0.10 else 0.0; val fr = if (hop > 0) Frame(f.o + P(0, hop), f.x, f.y) else f
            fig.draw(this, plot, fr, Wear.row[i], s = SMALL, sway = if (still) 0f else sway(time.value, i), alpha = if (pale && i > 0) 0.45f else 1f); if (!mv) handTag(set, plot, fr, m.over, SMALL, tag); badge(set, Wear.row[i].letter, plot.at(fr.o), Wear.row[i].dark, Color.White, 8.dp.toPx()) }
        val last = row.last().apply(P.O); if (g.phase != Phase.RUN) row.forEachIndexed { i, m -> edgeArrow(plot, m.apply(P.O), Wear.row[i], set) }; if (g.phase == Phase.MISS) { val to = goal.o; if ((last far to) > 0.6) { val a = P(last.x, last.y); val corner = P(last.x, to.y); if (abs(to.y - last.y) > 0.4) arrow(plot, a, corner, Hue.gold); if (abs(to.x - last.x) > 0.4) arrow(plot, corner, to, Hue.gold) } }
        if (hint && g.phase != Phase.RUN && g.phase != Phase.HOME) pulls(plot, g, last)
        if (lamps >= 0) for (k in 0 until all) lamp(Offset(size.width / 2 + (k - (all - 1) / 2f) * 34.dp.toPx(), 30.dp.toPx()), k < lamps, if (still) 0f else time.value) } }
private const val SMALL = 0.80
private fun chain(g: Gig) = g.ribs.runningFold(if (g.led == P.O) g.b.stand else g.b.stand then Move.slide(g.led)) { m, r -> m then r.move }
/** Leads Asha, as far as everyone stays in sight. */
private fun lead(g: Gig, v: P) { val old = g.led; g.led = old + v; if (chain(g).any { m -> m.apply(P.O).let { abs(it.x) > 6.4 || abs(it.y) > 6.4 } }) g.led = old }
/** Where each numbered bead sits on its ribbon, chosen once so that it never jumps: near an edge, clear of the dancers, the mark and one another. */
private fun beadPlaces(b: Board): List<Double> { val busy = (b.row().map { it.apply(P.O) } + (b.stand then b.goal).apply(P.O)); val out = ArrayList<P>(); return b.ribs.map { r -> val hi = reach(r.at, r.way); val lo = -reach(r.at, -r.way)
    val all = listOf(1.0, 0.0, 0.9, 0.1, 0.8, 0.2, 0.7, 0.3, 0.6, 0.4).map { lo + (hi - lo) * it }.sortedBy { t -> (r.at + r.way * t).let { if (abs(it.x) < 3.3 && it.y > 5.0) 1 else 0 } }; fun room(t: Double, k: Double) = (r.at + r.way * t).let { p -> busy.all { (it far p) > 1.6 * k } && out.all { (it far p) > 1.5 * k } }
    val t = all.firstOrNull { room(it, 1.0) } ?: all.firstOrNull { room(it, 0.75) } ?: all.maxBy { t -> (r.at + r.way * t).let { p -> (busy + out).minOf { it far p } } }; out += r.at + r.way * t; t } }
/** How far one can go from [p] in direction [u] and still be on the floor. */
private fun reach(p: P, u: P): Double { var t = 0.0; while (t < 20 && (p + u * (t + 0.1)).let { abs(it.x) < EDGE && abs(it.y) < EDGE }) t += 0.1; return t }
private const val EDGE = 6.45
/** What one step of each loose ribbon does to the last dancer: a short arrow in that ribbon's colour. */
private fun DrawScope.pulls(plot: Plot, g: Gig, last: P) { for ((i, r) in g.b.ribs.withIndex()) if (!r.nailed) { val moved = g.b.ribs.mapIndexed { j, q -> if (j == i) q.pushed(if (q.lie.slanted) 1 else 2) else q }; val now = (g.b.stand then Drums.total(g.b.ribs)).apply(P.O); val by = (g.b.stand then Drums.total(moved)).apply(P.O) - now; if (by.len > 0.1) { val u = by.unit; arrow(plot, last + u * 1.0, last + u * 2.6, SILKS[i % 4].color, 4.dp); arrow(plot, last - u * 1.0, last - u * 2.6, SILKS[i % 4].color, 4.dp) } } }
private fun DrawScope.lamp(o: Offset, lit: Boolean, t: Float) { val r = 10.dp.toPx(); if (lit) for (k in 0..8) drawCircle(Color(0x14FFC24A), r * (2.6f - 0.22f * k), o); drawArc(Color(0xFF7A3A1C), 0f, 180f, true, o - Offset(r, r * 0.6f), Size(2 * r, r * 1.7f)); drawOval(Color(0xFFB8622F), o - Offset(r, r * 0.15f), Size(2 * r, r * 0.7f)); if (lit) { val f = r * (0.95f + 0.12f * sin(t * 9f)); drawOval(Color(0xFFFFA726), o - Offset(r * 0.34f, f * 1.25f), Size(r * 0.68f, f * 1.4f)); drawOval(Color(0xFFFFF3B0), o - Offset(r * 0.17f, f * 0.72f), Size(r * 0.34f, f * 0.8f)) } }

private fun tellFloor(g: Gig): String { fun at(p: P) = "${num(p.x)} across, ${num(p.y)} up"
    val row = if (g.phase == Phase.PLAN) g.stood else chain(g); return "Dance floor at night, counted from its middle. " + g.ribs.mapIndexed { i, r -> "Ribbon ${i + 1}: ${tellRib(r)}." }.joinToString(" ") + " " + row.mapIndexed { i, m -> "${DANCERS[i]}: ${at(m.apply(P.O))}, scarf in the ${hand(m.over)}." }.joinToString(" ") + " The mark: ${(g.b.stand then g.b.goal).let { "${at(it.apply(P.O))}, ${hand(it.over)}" }}." }
private fun tellRib(r: Rib) = when (r.lie) { Lie.UPRIGHT -> "upright, ${num(r.c / 2.0)} across"; Lie.LEVEL -> "level, ${num(r.c / 2.0)} up"; Lie.RISING -> "rising to the right, crossing the middle at ${num(r.c.toDouble())} up"; Lie.FALLING -> "falling to the right, crossing the middle at ${num(r.c.toDouble())} up" } + if (r.nailed) ", nailed" else ", loose"
internal fun Lie.keys() = when (this) { Lie.UPRIGHT -> Icon.LEFT to Icon.RIGHT; else -> Icon.DOWN to Icon.UP }
/** The miss in words: hand first, then facing, then the spot. */
internal fun tellMiss(m: Miss): String = if (m.hand) "Her scarf is in the 'wrong hand'. No push can change that." else if (m.facing) "She 'faces' the wrong way. No push can turn her." else { val up = if (abs(m.by.y) > 0.1) "${steps(m.by.y)} 'too ${if (m.by.y > 0) "low" else "high"}'" else ""; val across = if (abs(m.by.x) > 0.1) "${steps(m.by.x)} 'too far ${if (m.by.x > 0) "left" else "right"}'" else ""; "She is ${listOf(up, across).filter { it.isNotEmpty() }.joinToString(" and ")}." }

private fun steps(v: Double) = num(abs(v)).let { if (it == "1") "1 step" else "$it steps" }
/** The buttons of a floor: what to do, which ribbon, how far. */
@Composable internal fun GigPad(g: Gig, on: Boolean = true) { val t = Hue.night
    if (g.names.size > 1) Line(7) { for (h in g.names) Chip(when (h) { Hold.PUSH -> "Push"; Hold.SWAP -> "Swap two"; Hold.TAKE -> "Take one" }, picked = g.hold == h, on = on) { g.use(h) } }
    Line(7) { val n = g.b.ribs.size; for (i in 0 until n) { val c = g.change; Chip("${i + 1}", picked = g.pick == i || c is Change.Swap && (c.i == i || c.j == i), on = on, says = "Ribbon ${i + 1}${if (g.b.ribs[i].nailed) ", nailed" else ""}") { g.tap(i) } }
        if (g.hold == Hold.PUSH) { val (a, b) = (g.b.ribs.getOrNull(g.pick) ?: g.b.ribs.firstOrNull { !it.nailed } ?: g.b.ribs[0]).lie.keys(); val s = if (g.pick >= 0) 1 else 0; TwoKeys("Push ${a.name.lowercase()}" to a, "Push ${b.name.lowercase()}" to b, on && g.pick >= 0) { g.push(g.pushed + it * s) } } } }
/** What is planned, in a few words. */
internal fun Gig.plan() = when (val c = change) { null -> ""; is Change.Push -> { val r = b.ribs[c.i]; val (a, z) = r.lie.keys(); "push ${c.i + 1}: ${num(abs(r.steps(c.k)))} ${(if (c.k > 0) z else a).name.lowercase()}" }; is Change.Swap -> "swap ${c.i + 1} and ${c.j + 1}"; is Change.Take -> "take ${c.i + 1} away" }
/** Runs the row on, one dancer to each beat. */
internal fun Gig.drums(r: Run, sounds: org.navgurukul.geometry.kit.Sounds, end: () -> Unit) { phase = Phase.RUN; run = 0; t = 1f; val n = ribs.size; fun one(k: Int) { if (k > n) { stood = b.row(ribs); phase = if (miss.home) Phase.HOME else Phase.MISS; end(); return }; run = k; t = 0f; if (k % 2 == 0) sounds.strikes(140.0) else sounds.thud(); r.go(0.62) { t = 1f; one(k + 1) } }
    one(1) }

// ------------------------------------------------------------------------------------------------ the game

@Composable
internal fun BeforeTheDrums(stage: Stage) { val sounds = LocalSounds.current; val rng = stage.rng; var level by remember { mutableIntStateOf((1 + stage.level() * 4.6).toInt().coerceIn(1, 5)) }; var round by remember { mutableIntStateOf(0) }; val floors = 4; var best by remember { mutableStateOf("") }
    val spoil = round == floors - 1 && level >= 3; if (spoil) { Spoil(stage, round, floors) { stage.done(Keepsake("Wrong hand: one ribbon fewer or more. Only the facing wrong: another order. Only the place wrong: try a push.", "upright or level: push k → 2k", best.ifEmpty { "Push a level or upright ribbon 2, and the last dancer goes 4." })) }; return }
    val g = remember(round) { stage.asked(); Gig(Drums.make(rng, level)) }; var hints by remember(round) { mutableIntStateOf(0) }; var told by remember(round) { mutableStateOf(false) }; var shown by remember(round) { mutableStateOf(false) }; val run = remember(round) { Run(stage.still) }; rememberFrames(on = run.on) { run.step(it); if (g.phase == Phase.RUN) g.t = run.t }
    fun drums() { val c = g.change ?: return; val fine = g.b.solves(c); if (!told) { told = true; val q = MendIt(g.b); stage.answered(q, c.says, fine, hints = hints + if (g.lost) 1 else 0, look = floorLook(g.b), stage = 3) }; g.tries++; val push = c as? Change.Push; g.drums(run, sounds) { if (g.phase == Phase.HOME) { sounds.good(); if (!shown && push != null) best = pushedSo(push, g.b) } else sounds.thud() } }
    fun show() { shown = true; val m = g.b.mend; g.use(when (m) { is Change.Push -> Hold.PUSH; is Change.Swap -> Hold.SWAP; is Change.Take -> Hold.TAKE }); g.pick = when (m) { is Change.Push -> m.i; is Change.Take -> m.i; else -> -1 }; g.change = m; drums() }
    val named = NAMES[g.b.ribs.size]; val m = g.miss; val c = g.change
    val task = g.note.ifEmpty { when (g.phase) {
        Phase.PLAN -> if (g.tries > 0 && c == null) "Now make 'one' other change." else if (g.hold == Hold.SWAP && c == null) "Tap two ribbons to change their 'numbers'." else if (g.hold == Hold.TAKE && c == null) "Tap the ribbon to 'take away'." else if (c != null) (if (g.lost && g.tries == 0 && c is Change.Push) lostOn(g.b.ribs[c.i]) else "Will she land on her mark now? Call the 'drums'.") else when (g.b.level) { 1 -> "Bring '$named' to the chalk mark. One ribbon is 'nailed', so push the other."; 2 -> "Bring '$named' to the mark: push one ribbon, or 'swap' two numbers."; 3 -> "Three ribbons, one 'nailed'. Mend the row with one push or swap."; 4 -> "Now you may also 'take one away'. Which hand is on the mark?"; else -> "Two are 'nailed'. Look at hand, then facing, then spot." }
        Phase.RUN -> "The drums! One after another."
        Phase.MISS -> if (hints > 0) hintFor(g, hints) else if (c is Change.Push && !m.hand && !m.facing && c.says == MendIt(g.b).bugAnswers[Bug.GAP]) "${tellMiss(m)} She goes 'twice' as far as the ribbon." else tellMiss(m)
        Phase.HOME -> if (shown) "That was the change. ${whyMend(g.b.mend, g.b)}" else "Home! ${whyMend(g.b.mend, g.b)}" } }
    Place(Hue.night, task, low = if (g.names.size > 1) 176 else 122, pad = {
        if (g.phase == Phase.HOME) Go(Hue.night, if (round == floors - 1) "Keep this" else "Next floor") { val good = !shown && g.tries == 1; if (round == floors - 1) stage.done(Keepsake("The last dancer goes twice as far as an upright or level ribbon, so push it by half her miss.", "upright or level: push k → 2k", best.ifEmpty { "Push a level or upright ribbon 2, and the last dancer goes 4." })) else { level = (level + if (shown) -1 else if (good) 1 else 0).coerceIn(1, 5); round++ } }
        else { GigPad(g, g.phase != Phase.RUN); Line { if (g.phase == Phase.MISS && g.tries >= 2 && hints < 2) Chip("A hint") { hints++ }; if (g.phase == Phase.MISS && g.tries >= 3) Chip("Show me") { show() }; Go(Hue.night, "Drums!", g.phase != Phase.RUN && c != null && g.phase != Phase.MISS) { drums() } } }
    }) { size -> DrumFloor(g, size, stage.still, lamps = round + if (g.phase == Phase.HOME) 1 else 0, all = floors, hint = hints > 1, onTrail = { t, wide -> if (g.tries == 0 && !g.miss.hand && !g.miss.facing && stage.hand(t, wide).most == Drag.STUCK) g.lost = true }); if (g.phase == Phase.HOME && !shown) Confetti(round) } }
internal fun floorLook(b: Board) = b.ribs[0].let { Look.of(listOf(it.at - it.way * 5.0, it.at + it.way * 5.0), others = b.ribs.size - 1, closed = false) }
private fun ways(d: P) = listOf(d.y to listOf("up", "down"), d.x to listOf("right", "left")).filter { abs(it.first) > 0.1 }.joinToString(" and ") { (v, w) -> "${num(abs(v))} ${w[if (v > 0) 0 else 1]}" }
/** What the learner's own push did, for the Keepsake. */
internal fun pushedSo(c: Change.Push, b: Board): String { val r = b.ribs[c.i]; val d = (b.stand then Drums.total(c.on(b.ribs))).apply(P.O) - (b.stand then Drums.total(b.ribs)).apply(P.O); return "Pushed ${when (r.lie) { Lie.UPRIGHT -> "an upright"; Lie.LEVEL -> "a level"; else -> "a slanted" }} ribbon ${num(abs(r.steps(c.k)))}, and she moved ${ways(d)}." }
/** For a finger that pulls one ribbon to and fro: what this ribbon can do. */
private fun lostOn(r: Rib) = if (r.lie.slanted) SLANTED else "She goes 'twice' as far as this ribbon. So push it by 'half' of her miss."
private const val SLANTED = "Push a 'slanted' ribbon 1, and she goes 1 up or down 'and' 1 across."
internal fun whyMend(c: Change, b: Board) = when (c) { is Change.Push -> { val r = b.ribs[c.i]; val s = abs(r.steps(c.k)); val d = (b.stand then b.goal).apply(P.O) - (b.stand then Drums.total(b.ribs)).apply(P.O); "A push of ${num(s)}, and she moved '${ways(d)}'." }; is Change.Swap -> "The same ribbons in another 'order'."; is Change.Take -> "One flip fewer, so the 'other hand'." }
internal fun hintFor(g: Gig, n: Int): String { val m = g.b.miss(g.b.ribs); return if (m.hand) (if (n == 1) "Each ribbon changes the hand. She needs the 'other' hand." else "One ribbon 'fewer' changes the hand.") else if (m.facing) (if (n == 1) "A push never turns her. What does the 'order' do?" else "Try to 'swap' two numbers.") else when (val c = g.b.mend) { is Change.Push -> if (n == 1) (if (g.b.ribs[c.i].lie.slanted) SLANTED else "She goes 'twice' as far as an upright or level ribbon.") else "The arrows show which way each ribbon sends her."
    else -> if (n == 1) "No small push will do. What does the 'order' do?" else "Try to 'swap' two numbers." } }

/** The last floor: a row that is right, to be spoiled so well that no push can mend it. */
@Composable private fun Spoil(stage: Stage, round: Int, floors: Int, done: () -> Unit) { val sounds = LocalSounds.current; val g = remember { stage.asked(); Gig(Drums.spoil(stage.rng)).also { it.hold = Hold.PUSH } }; val run = remember { Run(stage.still) }; rememberFrames(on = run.on) { run.step(it); if (g.phase == Phase.RUN) g.t = run.t }
    var ella by remember { mutableStateOf<Change.Push?>(null) }; var state by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf(false) }; var base by remember { mutableStateOf(g) }; var how by remember { mutableStateOf("") }
    val task = base.note.ifEmpty { when (state) { 0 -> if (g.change == null) "This row is right. 'Spoil' it with one change, so that no push can mend it." else "Could a push mend that? Let 'Ella' try."; 1 -> "The row runs."; 2 -> "Ella pushed ribbon ${ella!!.i + 1}, and all is well. What can 'no' push mend?"; else -> "No push can mend it! $how" } }
    fun tryIt() { val c = g.change ?: return; val spoiled = g.ribs; val push = Drums.mendingPush(spoiled, g.b.goal); ella = push; val m = g.miss; how = if (m.hand) "The 'hand' is wrong, and pushes keep the hand." else if (m.facing) "The 'facing' is wrong, and a push cannot turn her." else "Pushes send her 'other' ways."
        if (!told) { told = true; stage.answered(Told("mend", 0.7, "no push mends it"), if (push == null) "no push mends it" else "${c.says}, mended by ${push.says}", push == null, look = floorLook(g.b), stage = 3) }
        state = 1; g.drums(run, sounds) { if (push == null) { sounds.good(); state = 3 } else { val next = Gig(Board(g.b.leader, g.b.facing, spoiled, g.b.goal, push, 1)).also { it.pick = push.i; it.change = push }; base = next; next.drums(run, sounds) { sounds.pop(); state = 2 } } } }
    rememberFrames(on = run.on) { if (base.phase == Phase.RUN) base.t = run.t }
    Place(Hue.night, task, low = 176, pad = { when (state) { 0 -> { GigPad(g, true); Go(Hue.night, "Ella, try", g.change != null) { tryIt() } }; 1 -> {}; 2 -> Go(Hue.night, "Spoil it again") { g.use(g.hold); g.phase = Phase.PLAN; g.stood = g.b.row(); base = g; state = 0 }; else -> Go(Hue.night, "Keep this") { done() } } }) { size -> DrumFloor(base, size, stage.still, lamps = round + if (state == 3) 1 else 0, all = floors, onHome = false); if (state == 3) Confetti(1) } }
