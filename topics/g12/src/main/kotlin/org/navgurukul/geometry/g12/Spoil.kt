package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Board
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span

/** Why a pair of promises leaves no choice, in one sentence. */
internal fun whySure(ps: Set<Promise>): String { val p = Promise.entries; val par = ps.intersect(setOf(Promise.PAR_AB, Promise.PAR_AD)); val same = ps.intersect(setOf(Promise.SAME_AB, Promise.SAME_AD)); val corner = ps.intersect(setOf(Promise.CORNER_A, Promise.CORNER_B)); val half = ps.intersect(setOf(Promise.HALF_AC, Promise.HALF_BD))
    return when { p.isEmpty() -> ""; par.size == 2 -> "Both pairs run the same way: that 'is' a parallelogram."; par.size == 1 && same.size == 1 -> "Slide one side along: it lands exactly on the other."; same.size == 2 -> "A diagonal makes two equal triangles: one is the other, spun."; corner.size == 2 -> "Neighbours then make 180°, so opposite sides are parallel."
        half.size == 2 -> "Half a turn about M swaps A with C, and B with D."; par.size == 1 && corner.size == 1 -> "Neighbours make 180° all round, so both pairs are parallel."; par.size == 1 -> "The triangles beside M match, so M halves both diagonals."; else -> "Half a turn about M must carry one corner onto its twin." } }
private val WEAK = listOf("Every try looked like one.", "Any two matches are enough.")

/** ABCD that keeps its promises while one corner is pulled, with its diagonals only when something was promised about them: else they would seem to matter. */
internal fun figure(ps: List<P>, crossed: Boolean): Figure = Figure.of("ABCD", *ps.toTypedArray()).let { if (crossed) it.join("AC", "BD").meet("M", "AC", "BD") else it }
/** What to make of someone's "Spoiled!": it is, it nearly is, or half a turn still brings it back onto itself. */
internal enum class Seen { SPOILED, NEARLY, WHOLE }
internal fun seen(q: List<P>) = if (Tray.spoiled(q)) Seen.SPOILED else if (Tray.miss(q) > 0.012) Seen.NEARLY else Seen.WHOLE

/** The pair that was spoiled, or shown to be, in words. */
internal fun notEnough(ps: Set<Promise>) = "'" + ps.sorted().joinToString("' and '") { it.sign } + "' are not enough: both can be true in a shape that is no parallelogram."

@Composable
internal fun SpoilWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; val sets = remember { val one = setOf(listOf(Promise.PAR_AD, Promise.SAME_AB, Promise.HALF_AC).random(stage.rng)); val free = listOf(setOf(Promise.PAR_AD, Promise.SAME_AB), setOf(Promise.PAR_AB, Promise.SAME_AD), setOf(Promise.CORNER_A, Promise.HALF_AC)).random(stage.rng); val sure = Tray.FORCED.toList().sortedBy { it.sumOf { p -> p.ordinal } }.random(stage.rng); listOf(one) + listOf(free, sure).shuffled(stage.rng) }
    if (round < sets.size) key(round) { SpoilOne(stage, sets[round], last = round == sets.size - 1) { round++ } } else { val q = remember { Make.must(stage.rng, 2, stage.rng.nextBoolean(), true) }; AskView(stage, q) { stage.done(Keep.fits(notEnough(sets.first { it.size == 2 && !Tray.must(it) }))) } } }

/** Ella swears that these promises are enough. End with something that is no parallelogram, or say that nobody can. The phone never says which of the two it has come to: calling out "Spoiled!" is the learner's to do, and a call that is not so is shown to be not so. */
@Composable
internal fun SpoilOne(stage: Stage, ps: Set<Promise>, last: Boolean = false, next: () -> Unit) { val laid = remember { stage.lay(para(9.0, 6.6, 66.0)) }; val crossed = ps.any { 'M' in it.sign || it == Promise.THREADS }; var fig by remember { mutableStateOf(figure(laid.ps, crossed)) }; var called by remember { mutableStateOf<Seen?>(null) }; var calls by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf("A") }; var from by remember { mutableStateOf(laid.ps) }; var pulls by remember { mutableIntStateOf(0) }; var ended by remember { mutableStateOf<String?>(null) }; var why by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val sure = remember { Tray.must(ps) }; val q = remember { Must(ps, true) }; val corners = "ABCD".map { fig["$it"] }; val broken = remember { if (sure) null else Tray.breaker(ps, stage.rng) }; val two = ps.size > 1; val told = ps.sorted().joinToString(" and ") { it.sign }; LaunchedEffect(Unit) { stage.asked() }
    val view = remember { val c = middle(laid.ps); val r = 8.0; Span(c - P(r, r), c + P(r, r)) }; /* A corner stops where there is still room for its letter. */ val yard = remember { val c = middle(laid.ps); val r = 7.1; Span(c - P(r, r), c + P(r, r)) }; val whys = remember { (WEAK + whySure(ps)).shuffled(stage.rng) }; val spun by rememberRun(if (ended == "must" && sure && why != null) -1 else if (called == Seen.WHOLE) calls else null, stage.still, 1300)
    fun tell(given: String) { ended = given; stage.answered(q, given, hints = calls, guess = 0.4, look = Look.of(laid.ps, marked = 0.5), stage = 3); if (given == q.answer) sounds.good() else sounds.thud() }
    fun give() { tell("must"); if (!sure && broken != null) { val s = org.navgurukul.geometry.core.geo.perimeter(laid.ps) / org.navgurukul.geometry.core.geo.perimeter(broken); val c = middle(laid.ps); val e = org.navgurukul.geometry.core.geo.centroid(broken); val turn = (laid.ps[1] - laid.ps[0]).dir - (broken[1] - broken[0]).dir; fig = figure(broken.map { c + spin((it - e) * s, P.O, turn) }, crossed) } }
    fun call() { val s = seen(corners); if (s == Seen.SPOILED) { called = null; tell("might") } else { called = s; calls++; sounds.thud() } }
    fun moved(f: Figure) { if (ended != null) return; val i = (0..3).maxBy { f["${"ABCD"[it]}"] far corners[it] }; val name = "${"ABCD"[i]}"; if (name != held) { held = name; from = corners }; val to = f[name]; Tray.pull(from, i, to, ps)?.let { l -> if (l.all { yard.has(it) }) { fig = figure(l, crossed); called = null } } }
    val say = when { ended == "might" -> "'Spoiled!' ${if (two) "Both promises hold" else "The promise holds"}, and it is no parallelogram."; ended == "must" && !sure -> "Look: ${if (two) "both promises are" else "the promise is"} kept, and yet this is 'no' parallelogram."; ended == "must" && why == null -> "Right, nobody can. What makes you 'sure'?"; ended == "must" -> if (why == whySure(ps)) "Yes. " + whySure(ps) else if (why == WEAK[0]) "Tries alone can't 'settle it'." else "Not 'any' two matches, but these."
        called == Seen.WHOLE -> "Not spoiled: half a turn, and it still 'fits'. Pull further?"; called == Seen.NEARLY -> "Only just! Pull it 'further', so that anyone can see it."; pulls >= 1 -> if (pulls % 6 >= 3) q.hints[2] else "Ella's ${if (two) "signs stay" else "sign stays"} true. Is it 'still' a parallelogram?"; else -> "'$told': surely a parallelogram? Pull, and 'spoil' it!" }
    Floor(say, Hue.wall, more = if (ended == "must" && sure && why != null && why != whySure(ps)) whySure(ps) else "", pad = { when { ended == "must" && sure && why == null -> for (w in whys) Pick(w.replace("'", "")) { why = w; if (w == whySure(ps)) sounds.good() else sounds.thud() }; ended != null -> { Bar { for (p in ps.sorted()) Slip(p.sign) }; Go(if (last) "Go on" else "Next promise", onClick = next) }
        else -> Bar { Go("Spoiled!", pulls > 0) { call() }; Pick("Can't be spoiled", enabled = pulls > 0) { give() } } } }) {
        val dp = LocalDensity.current.density; Backdrop(constraints.maxWidth, constraints.maxHeight) { sheet(dp) }
        Board(fig, ::moved, Modifier.fillMaxSize().padding(10.dp), free = if (ended == null) setOf("A", "B", "C", "D") else emptySet(), view = view, letters = if (crossed) listOf("A", "B", "C", "D", "M") else listOf("A", "B", "C", "D"), color = Hue.word, ink = Hue.ink, fill = Hue.sea.copy(alpha = 0.18f), paper = Color(0xFFFFFBF3), says = "Four sides ABCD. " + (0..3).joinToString(", ") { i -> "${"ABCD"[i]}${"ABCD"[(i + 1) % 4]} is ${tidy(corners[i] far corners[(i + 1) % 4])}" } + ". Always kept: " + ps.sorted().joinToString(" and ") { it.words } + ".",
            onHold = { held = it; from = corners }, onLift = { _, _ -> pulls++ }, over = { p -> promised(corners.map(p::at), ps, density); if (spun > 0) turned(p, corners, spun) })
        if (ended == null || ended == "must" && !sure) Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 18.dp)) { Ella(Modifier.size(64.dp, 38.dp), mood = if (ended == null) EllaMood.HAPPY else EllaMood.CURIOUS) } } }
/** The promises, drawn on the figure in the usual signs. */
internal fun DrawScope.promised(o: List<Offset>, ps: Set<Promise>, u: Float) { val m = crossAt(o); for (p in ps) when (p) { Promise.PAR_AB -> { heads(o[0], o[1], 1, u, Hue.one, 0.62f); heads(o[3], o[2], 1, u, Hue.one, 0.62f) }; Promise.PAR_AD -> { heads(o[0], o[3], 2, u, Hue.two, 0.62f); heads(o[1], o[2], 2, u, Hue.two, 0.62f) }; Promise.SAME_AB -> { strokes(o[0], o[1], 1, u, Hue.one, 0.4f); strokes(o[2], o[3], 1, u, Hue.one, 0.6f) }; Promise.SAME_AD -> { strokes(o[0], o[3], 2, u, Hue.two, 0.4f); strokes(o[1], o[2], 2, u, Hue.two, 0.4f) }
    Promise.CORNER_A -> { lit(listOf(o[1], o[0], o[3]), Hue.one, u, 0.6f); lit(listOf(o[1], o[2], o[3]), Hue.one, u, 0.6f) }; Promise.CORNER_B -> { lit(listOf(o[0], o[1], o[2]), Hue.two, u, 0.6f); lit(listOf(o[0], o[3], o[2]), Hue.two, u, 0.6f) }; Promise.HALF_AC -> { strokes(o[0], m, 1, u, Hue.leaf); strokes(m, o[2], 1, u, Hue.leaf) }; Promise.HALF_BD -> { strokes(o[1], m, 3, u, Color(0xFF8A2BC2)); strokes(m, o[3], 3, u, Color(0xFF8A2BC2)) }; Promise.THREADS -> { strokes(o[0], o[2], 4, u, Hue.leaf, 0.3f); strokes(o[1], o[3], 4, u, Hue.leaf, 0.3f) } } }
private fun crossAt(o: List<Offset>): Offset { val r = o[2] - o[0]; val s = o[3] - o[1]; val k = r.x * s.y - r.y * s.x; if (kotlin.math.abs(k) < 1e-3f) return (o[0] + o[2]) / 2f; val q = o[1] - o[0]; return o[0] + r * ((q.x * s.y - q.y * s.x) / k) }
private fun DrawScope.turned(p: Plot, ps: List<P>, k: Float) { val m = middle(ps); shape(ps.map { p.at(spin(it, m, 180.0 * ease(k))) }, Hue.marigold.copy(alpha = 0.40f)); ringAt(p.at(m), density) }
