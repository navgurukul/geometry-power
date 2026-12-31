package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.random.Random

/** A piece of arc somebody drew: from [from], [by] degrees round [pin]. */
internal class Curve(val pin: String, val o: Circle, val from: Double, val by: Double) { fun at(t: Double) = o.c + P.polar(o.r, from + by * t) }
internal class Holes(val at: Map<String, P>, val arcs: List<Curve>)
/** How far a pencil that starts on [c] with its pin at [p] leaves the arc on its way. */
internal fun drift(c: Curve, p: P): Double { val r = p far c.at(0.0); return (0..12).maxOf { abs((p far c.at(it / 12.0)) - r) } }
/** Six pinholes and four arcs. A wrong hole always gives itself away. [twins]: the first two arcs share one opening. */
internal fun pinholes(r: Random, twins: Boolean): Holes { while (true) { val ps = ArrayList<P>(); var k = 0; while (ps.size < 6 && k++ < 300) { val p = P(r.nextDouble(46.0, 282.0), r.nextDouble(46.0, 282.0)); if (ps.all { (it far p) > 66 }) ps += p }; if (ps.size < 6) continue
        val holes = listOf("A", "B", "C", "D", "E", "F").zip(ps.sortedByDescending { it.y * 3 - it.x }).toMap(); val arcs = ArrayList<Curve>(); k = 0; val pins = holes.keys.shuffled(r).take(4)
        while (arcs.size < 4 && k++ < 900) { val n = pins[arcs.size]; val rad = if (twins && arcs.size == 1) arcs[0].o.r else r.nextDouble(56.0, 124.0); if (!(twins && arcs.size == 1) && arcs.any { abs(it.o.r / rad - 1) < 0.16 }) continue
            val c = Curve(n, Circle(holes.getValue(n), rad), r.nextDouble() * 360, if (twins) r.nextDouble(44.0, 58.0) else r.nextDouble(66.0, 88.0)); val way = List(13) { c.at(it / 12.0) }
            if (way.any { p -> p.x !in 20.0..308.0 || p.y !in 20.0..308.0 || ps.any { (it far p) < 22 } || arcs.any { a -> (0..12).any { (a.at(it / 12.0) far p) < 22 } } }) continue
            val tag = c.o.c + P.polar(rad + 26, c.from + c.by / 2); if (tag.x !in 40.0..288.0 || tag.y !in 16.0..312.0) continue
            if (holes.any { (m, p) -> m != n && drift(c, p) < 9 }) continue; arcs += c }
        if (arcs.size == 4) return Holes(holes, arcs) } }

/** "Whose arc is this?" Stand the pin in a hole and swing: the pencil keeps to the arc, or it drifts off. */
@Composable internal fun Pinholes(stage: Stage) { val deep = stage.depth >= 2; val it = remember { pinholes(stage.rng, deep) }; val q = remember { Make.arc(stage.rng, short = true, crowded = deep) }; var done by remember { mutableStateOf(emptySet<Int>()) }; var aim by remember { mutableIntStateOf(0) }; var pin by remember { mutableStateOf<String?>(null) }; var turn by remember { mutableDoubleStateOf(0.0) }; var auto by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }
    var end by remember { mutableIntStateOf(0) }; var pair by remember { mutableStateOf(emptyList<Int>()) }; var compared by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val same = pair.size == 2 && it.arcs[pair[0]].o.r == it.arcs[pair[1]].o.r
    if (end == 2) { Question(stage, q, "Finish") { _, _ -> stage.done(Keepsake("Every place on an arc is one opening from its pin.", if (deep) "same opening = same gap" else "AC = AD = AE", if (deep) "You found the pin of four arcs, and the two that share an opening." else "You found the pin of four arcs by swinging.")) }; return }
    val arc = it.arcs[aim]; val swung = turn >= 0.999; val hit = swung && pin == arc.pin; val run by rememberRun(if (auto == 0) null else auto, stage.still, 900)
    LaunchedEffect(run) { if (auto > 0 && !swung) turn = maxOf(turn, run.toDouble()) }
    LaunchedEffect(swung) { if (swung) { if (hit) { sounds.good(); done = done + aim } else sounds.thud(); tries++ } }
    fun stand(n: String) { if (hit || end > 0) return; pin = n; turn = 0.0; auto = 0; buzz() }
    fun go(i: Int) { if (end == 1) { if (!compared || !same) { compared = false; pair = if (i in pair) pair - i else (pair + i).takeLast(2) }; return }; if (i in done) return; aim = i; turn = 0.0; auto = 0; pin = null }
    val say = when { end == 1 -> if (!compared) "Which two of these came from the 'same' opening?" else if (same) "The 'same' opening. Two pins, but every gap is as long." else "Laid side by side, one opening is 'longer'."
        hit -> "The pencil 'follows' it. It stays 'one opening' from ${arc.pin}."; swung -> "It 'drifts' off. The gap from $pin to this arc changes."; pin != null -> "Pull the pencil along the arc. Will it 'follow'?"; else -> if (done.isEmpty()) "Whose 'pinhole' made the golden arc?" else "And the 'pinhole' of this one?" }
    Place(say, if (end == 0 && pin == null) (if (deep && done.isEmpty()) "Short arcs: look how they 'bend'." else "Tap a pinhole to stand the compass there.") else if (end == 1 && !compared) "Tap two arcs." else "", high = 72, pad = { Reach { when { end == 1 -> if (compared && same) Go("Go on") { end = 2 } else if (compared) Go("Pick others") { compared = false; pair = emptyList() } else Go("Lay them together", pair.size == 2) { compared = true; if (it.arcs[pair[0]].o.r == it.arcs[pair[1]].o.r) sounds.good() else sounds.thud() }
        hit -> if (done.size == 4) Go("Go on") { if (deep) end = 1 else end = 2 } else Go("Next arc") { go(it.arcs.indices.first { i -> i !in done }) }; swung -> Go("Another hole") { pin = null; turn = 0.0; auto = 0 }; else -> Go("Swing", pin != null) { auto = tries + 1 } } } }) {
        val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }; val names = rememberNames(); val grab = remember { booleanArrayOf(false) }
        fun tip(): P { val p = it.at.getValue(pin!!); val s = arc.at(0.0); return p + P.polar(p far s, (s - p).dir + short((arc.at(1.0) - p).dir - (s - p).dir) * turn) }
        fun tap(o: Offset) { val h = it.at.entries.minBy { (_, p) -> (plot.at(p) - o).getDistance() }; val c = it.arcs.indices.minBy { i -> (0..12).minOf { k -> (plot.at(it.arcs[i].at(k / 12.0)) - o).getDistance() } }; val far = (0..12).minOf { k -> (plot.at(it.arcs[c].at(k / 12.0)) - o).getDistance() }; if (end == 0 && (plot.at(h.value) - o).getDistance() < 30 * dp) stand(h.key) else if (far < 26 * dp) go(c) }
        Box(Modifier.fillMaxSize().testTag("holes").fingerFor(Triple(pin, aim, swung), { o -> grab[0] = pin != null && !swung && (plot.at(tip()) - o).getDistance() < 52 * dp; true }, { o, _ -> if (grab[0]) { val p = it.at.getValue(pin!!); val s = (arc.at(0.0) - p).dir; val all = short((arc.at(1.0) - p).dir - s); val v = short((plot.back(o) - p).dir - s) / all; if (v > turn && v < turn + 0.5) turn = v.coerceIn(0.0, 1.0) } }, { o, tapped -> if (tapped) tap(o) })) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Six pinholes, A to F, and four pieces of arc." + (if (done.isEmpty()) "" else " Found: " + done.joinToString(", ") { i -> "arc ${i + 1} belongs to ${it.arcs[i].pin}" } + ".") }) { plot.ink.clear(); paper(paperRect())
                for ((i, c) in it.arcs.withIndex()) { val now = end == 0 && i == aim || i in pair; if (now) swung(plot, c.o, c.from, c.by, Hue.glow, width = 13.dp); swung(plot, c.o, c.from, c.by, if (i in done) Hue.lath else Hue.ink, width = 3.dp) }
                if (pin != null && end == 0) { val p = it.at.getValue(pin!!); val s = arc.at(0.0); if (turn > 0) swung(plot, Circle(p, p far s), (s - p).dir, short((arc.at(1.0) - p).dir - (s - p).dir) * turn, Hue.one, width = 3.4.dp); if (swung && !hit) side(plot, tip(), arc.at(1.0), Hue.miss, 4.dp); if (hit) for (k in 0..4) side(plot, p, arc.at(k / 4.0), Hue.brass.copy(alpha = 0.5f), 1.6.dp) }
                for ((n, p) in it.at) { val o = plot.at(p); drawCircle(Hue.paperEdge, 7.5f * dp, o); drawCircle(if (it.arcs.indices.any { i -> i in done && it.arcs[i].pin == n }) Hue.lath else Hue.ink, 3.6f * dp, o); plot.ink.dot(o, 8 * dp) }
                if (compared) for ((k, i) in pair.withIndex()) { val c = it.arcs[i]; side(plot, c.o.c, c.at(0.5), if (k == 0) Hue.one else Hue.two, 3.dp); val y = paperRect().bottom - (34 - 16 * k) * dp; val x = paperRect().left + 34 * dp; drawLine(if (k == 0) Hue.one else Hue.two, Offset(x, y), Offset(x + plot.px(c.o.r), y), 8 * dp, StrokeCap.Round) }
                if (pin != null && end == 0) compass(plot.at(it.at.getValue(pin!!)), plot.at(tip()), true, pencil = Hue.one, grip = !swung, plot = plot)
                names(plot, names, it.at.map { (n, p) -> name(n, p, Hue.ink) } + done.map { i -> near("from ${it.arcs[i].pin}", it.arcs[i].at(0.5), it.arcs[i].from + it.arcs[i].by / 2, Hue.lath, 14f, "arc$i") }, paper = Hue.paper) }
            if (end == 0 && !hit) for ((n, p) in it.at) QuietSpot("Pinhole $n", plot.at(p), 40.dp) { stand(n) }
            for ((i, c) in it.arcs.withIndex()) if (i !in done || end == 1) QuietSpot("Arc ${i + 1}" + if (i in pair) ", chosen" else "", plot.at(c.at(0.5)), 34.dp) { go(i) } } } }
