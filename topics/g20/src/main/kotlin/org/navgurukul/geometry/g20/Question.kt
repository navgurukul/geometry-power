package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo

// Ask her one thing. A plan on blue paper: one number leaves many frames, two numbers leave one.

internal val BLUE = Brush.verticalGradient(listOf(Color(0xFF123B66), Color(0xFF17507F), Color(0xFF0F3156)))
private val CHALK = Color(0xFFEAF4FF); private val FILL = Color(0xFF7FC4B0)

@Composable
internal fun OneWay(stage: Stage) { val who = remember { (1..40).firstNotNullOfOrNull { stage.scene(Life.BUILD, Life.FARM, Life.ART).takeIf { it.girl }?.who } ?: "Meena" }; var at by remember { mutableIntStateOf(0) }; val q = remember { Make.both(stage.rng) }
    when (at) { 0 -> if (stage.depth >= 4) Twins(stage) { at = 1 } else Frames(stage, who, 22) { at = 1 }; 1 -> AskHer(stage, who, 22, 8 to 3) { at = 2 }; 2 -> Reverse(stage, who, 24) { at = 3 }; else -> AskView(stage, q) { stage.done(Keep.one(22, 8, 3)) } } }

/** All the frames that use every rod. */
@Composable
private fun Frames(stage: Stage, who: String, rods: Int, onDone: () -> Unit) { val all = Loop.byEdge(rods); var l by remember { mutableIntStateOf(4) }; var w by remember { mutableIntStateOf(4) }; var found by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }; val used = 2 * (l + w); val left = rods - used; val sounds = LocalSounds.current
    fun pull(a: Int, b: Int) { l = a; w = b; val k = maxOf(a, b) to minOf(a, b); if (2 * (a + b) == rods && k !in found) { found = found + k; sounds.good() } }
    val done = found.size == all.size
    val say = when { done -> "One 'edge', five frames. So the edge cannot tell us which is $who's."; found.isEmpty() -> "$who's frame took '22 rods'. Pull the corner: which could it be?"; else -> "Yes, it could be that. But is it the 'only' one? Find them all." }
    Ground(say, BLUE, light = true, high = 180, pad = { if (found.isNotEmpty()) Sum(found.sortedByDescending { it.first }.joinToString("    ") { "${it.first} × ${it.second}" }, light = true); if (done) Go("Go on", onClick = onDone) else { Sum(if (left == 0) "All '$rods rods' used" else if (left > 0) "$left rods left over" else "${-left} rods too many", light = true); Nudge4(l, w, 11, 8, ::pull) } }) {
        Pull(l, w, 11, 8, !done, "A frame of $used rods:", field = FILL.copy(alpha = 0.45f), dots = Color(0xFF9CC4E6), ink = Hue.edge, rods = true) { a, b -> pull(a, b) } } }

/** Where the frames lie: how big a rod is, and the top left corner of each. The two fattest share a line when that makes all of them bigger. */
private class Plan(val u: Float, val at: List<Offset>)
private fun plan(frames: List<Pair<Int, Int>>, w: Float, h: Float, d: Float, gap: Float, words: Float): Plan { val n = frames.size; val side = 22 * d
    val best = listOf(List(n) { listOf(it) }, List(n - 2) { listOf(it) } + listOf(listOf(n - 2, n - 1))).map { rows -> val high = rows.sumOf { r -> r.maxOf { frames[it].second } }; var u = minOf(34 * d, (h - gap * rows.size - 8 * d) / high); for (r in rows) u = minOf(u, (w - 44 * d - side * (r.size - 1)) / r.sumOf { frames[it].first })
        val fits = rows.all { r -> r.size == 1 || r.sumOf { maxOf(frames[it].first * u, words).toDouble() } + side <= w - 24 * d }; rows to if (fits) u else 0f }.maxBy { it.second }
    val u = best.second; fun wide(i: Int) = maxOf(frames[i].first * u, words)
    val x0 = (w - best.first.maxOf { r -> if (r.size == 1) frames[r[0]].first * u else r.sumOf { wide(it).toDouble() }.toFloat() + side }) / 2; val at = arrayOfNulls<Offset>(n); var y = (h - gap * best.first.size - best.first.sumOf { r -> r.maxOf { frames[it].second } } * u) / 2 + gap * 0.2f
    for (r in best.first) { var x = x0; val low = y + r.maxOf { frames[it].second } * u; for (i in r) { at[i] = Offset(x, low - frames[i].second * u); x += wide(i) + side }; y = low + gap }; return Plan(u, at.map { it!! }) }

/** The frames, all to one size of rod; those that a word has ruled out fade. */
@Composable
private fun BoxWithConstraintsScope.Row5(frames: List<Pair<Int, Int>>, out: Set<Int>, inside: Boolean, round: Boolean, tap: Boolean, onTap: (Int) -> Unit) { val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val gap = (14 + 20 * font) * d
    val plan = remember(w, h, frames, font) { plan(frames, w, h, d, gap, 112 * d * font) }; val u = plan.u; fun rect(i: Int) = Rect(plan.at[i], Size(frames[i].first * u, frames[i].second * u))
    fun near(i: Int) = rect(i).let { Rect(it.left - 10 * d, minOf(it.top - 8 * d, it.center.y - 24 * d), it.right + 10 * d, it.bottom + gap * 0.8f) }
    Canvas(Modifier.fillMaxSize().testTag("frames").semantics { contentDescription = frames.withIndex().joinToString(". ") { (i, f) -> "Frame ${f.first} by ${f.second}" + if (i in out) ", ruled out" else "" } }.fingerFor(tap, onDown = { tap }, onUp = { p, tapped -> if (tapped) frames.indices.filter { p in near(it) }.minByOrNull { (rect(it).center - p).getDistance() }?.let(onTap) })) { val k = d
        for ((i, f) in frames.withIndex()) { val r = rect(i); val v = V(r.bottomLeft, u); val off = i in out; val a = if (off) 0.32f else 1f; path.trace(V.box(f.first, f.second).map { v.at(it) }); drawPath(path, FILL.copy(alpha = 0.42f * a)); if (inside) { for (x in 1 until f.first) drawLine(CHALK.copy(alpha = 0.5f * a), v.at(x.toDouble(), 0.0), v.at(x.toDouble(), f.second.toDouble()), 1 * k); for (y in 1 until f.second) drawLine(CHALK.copy(alpha = 0.5f * a), v.at(0.0, y.toDouble()), v.at(f.first.toDouble(), y.toDouble()), 1 * k) }
            loopRods(V.box(f.first, f.second), 2 * (f.first + f.second), v, (u * 0.24f).coerceIn(3 * k, 6 * k)); if (off) drawPath(path, Color(0xFF123B66).copy(alpha = 0.6f))
            // Its size, and what a word has told about it, on one line below.
            val size = "${f.first} × ${f.second}"; val more = if (off || !inside && !round) "" else if (inside) "${f.first * f.second} squares" else "${2 * (f.first + f.second)} rods"; val ink = if (inside) Hue.insideLight else Hue.edgeLight; val a1 = set.set(size, display(15.sp, CHALK)).w; val a2 = if (more.isEmpty()) 0f else set.set(more, display(15.sp, ink)).w + 10 * k; val x = maxOf(r.center.x - (a1 + a2) / 2, 6 * k); val y = r.bottom + 5 * k + 10 * k * font
            geo(set, size, Offset(x + a1 / 2, y), display(15.sp, if (off) CHALK.copy(alpha = 0.6f) else CHALK)); if (more.isNotEmpty()) geo(set, more, Offset(x + a1 + 10 * k + (a2 - 10 * k) / 2, y), display(15.sp, ink)) } }
    if (tap) for (i in frames.indices) QuietSpot("Frame ${frames[i].first} by ${frames[i].second}", rect(i).center) { onTap(i) } }

/** One question only. Some are no use: every frame gives the same answer to them. */
@Composable
private fun AskHer(stage: Stage, who: String, rods: Int, hers: Pair<Int, Int>, onDone: () -> Unit) { val frames = Loop.byEdge(rods); val inside = hers.first * hers.second; var asked by remember { mutableStateOf("") }; var wrong by remember { mutableIntStateOf(-1) }; val sounds = LocalSounds.current; var hit by remember { mutableStateOf(false) }
    val say = when { hit -> "Edge '$rods' and inside '$inside'. Together they leave only '${hers.first} × ${hers.second}'."; asked == "round" -> "“$rods m.” But 'every' one of these is $rods m round. Ask something else."; asked == "corners" -> "“Four.” All of them have four. Ask something else."; asked == "inside" -> if (wrong >= 0) "That one holds '${frames[wrong].first * frames[wrong].second}' squares. Hers holds '$inside'." else "“'$inside squares',” says $who. Tap her frame."; else -> "One of these is $who's. Ask her 'one' thing: what will tell you which?" }
    Ground(say, BLUE, light = true, pad = { if (asked != "inside") Reach { for ((id, t) in listOf("round" to "How far is it all round?", "corners" to "How many corners?", "inside" to "How many squares inside?")) Pick(t, on = asked == id) { asked = id; if (id == "inside") sounds.good() else sounds.thud() } } else if (hit) Go("Go on", onClick = onDone) else Sum("$rods m round,  '$inside squares' inside", light = true) }) {
        Row5(frames, if (hit) frames.indices.filter { frames[it] != hers }.toSet() else if (wrong >= 0) setOf(wrong) else emptySet(), hit, asked == "round", asked == "inside" && !hit) { i -> if (frames[i] == hers) { hit = true; wrong = -1; sounds.good() } else { wrong = i; sounds.thud() } } } }

/** The other way about: one inside, many edges. */
@Composable
private fun Reverse(stage: Stage, who: String, inside: Int, onDone: () -> Unit) { val all = Loop.byInside(inside); var bet by remember { mutableStateOf("") }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val fewest = "${all.minOf { 2 * (it.first + it.second) }}"; val sounds = LocalSounds.current
    val say = when { bet.isEmpty() -> "$who's next frame holds '$inside squares'. Does that tell us its rods?"; said == null -> (if (bet == "yes") "Look: these four 'all' hold $inside. " else "Right: these four 'all' hold $inside. ") + "What is the 'fewest' rods it could be?"; said == fewest -> "Yes, '$fewest'. The fattest needs the least 'edge', the thinnest ${all.maxOf { 2 * (it.first + it.second) }}."; else -> "Walk round each: the fattest needs the least 'edge', only '$fewest'." }
    Ground(say, BLUE, light = true, pad = { if (bet.isEmpty()) Reach { Pick("Yes") { bet = "yes"; sounds.thud() }; Pick("No, not from that") { bet = "no"; sounds.good() } } else if (said == null) Keys(typed, { typed = it }, "rods") { said = it; if (it == fewest) sounds.good() else sounds.thud() } else Go("Go on", onClick = onDone) }) {
        if (bet.isEmpty()) Heap(inside) else Row5(all, emptySet(), false, said != null, false) {} } }
/** The squares she spoke of, in no shape. */
@Composable
private fun BoxWithConstraintsScope.Heap(n: Int) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = remember { kotlin.random.Random(6) }; val seats = remember(w, h) { List(n) { i -> val c = i % 6; val row = i / 6; Offset(w / 2 + (c - 2.5f) * 44 * d + (r.nextFloat() - 0.5f) * 14 * d, h / 2 + (row - 1.5f) * 46 * d + (r.nextFloat() - 0.5f) * 14 * d) to r.nextDouble() * 60 - 30 } }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "$n loose squares." }) { for ((c, t) in seats) { val v = V(c, 27 * d, t); val p = pathOf(V.box(1, 1).map { v.at(it.x - 0.5, it.y - 0.5) }); drawPath(p, FILL); drawPath(p, CHALK, style = Stroke(1.6f * d)) } } }

/** Depth 4: could two different frames share both numbers? */
@Composable
private fun Twins(stage: Stage, onDone: () -> Unit) { var bet by remember { mutableStateOf("") }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val frames = Loop.byEdge(22)
    val say = when { bet.isEmpty() -> "Could two 'different' frames have the same edge 'and' the same inside?"; step == 0 -> "All five took '22 rods'. From thin to fat, what does the 'inside' do?"; else -> "Each fatter one holds 'more': 10, 18, 24, 28, 30. So 'no' two agree." }
    Ground(say, BLUE, light = true, pad = { if (bet.isEmpty()) Reach { Pick("Yes, some could") { bet = "yes"; sounds.pop() }; Pick("No, never") { bet = "no"; sounds.pop() } } else if (step == 0) Go("Fill them") { step = 1; sounds.good() } else Go("Go on", onClick = onDone) }) { Row5(frames, emptySet(), step == 1, false, false) {} } }
