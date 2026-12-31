package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Written
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberBuzz

/** White paper on saffron cloth, black ink, two crayons. */
private object Proofs { val ground = Color(0xFFF6A93B); val ink = Color(0xFF2A1703); val glow = Color(0xFF7A0F3C); val a = Color(0xFFC2185B); val b = Color(0xFF00707F); val fold = Color(0xFFFFE2B0); val back = Color(0xFFEAD3FF); val main = Color(0xFF7A1F4B) }
private val PROVED = Keepsake("Equal sticks that cut each other in half always make square corners: their pieces are equal, so each corner is half of 180°.", "a + (a + b) + b = 180°, so a + b = 90°", "Cut one stick off its middle, and the first step breaks: MA and MC differ.")
private enum class Why { PIECES, FOLD_A, FOLD_B, HALF, CORNER, SUM, TYPE, BREAK, END }

/** "Nobody touched the corners": why equal sticks cut in half make square corners. Every step is done by hand, and writes its own line. */
@Composable internal fun WhySquare(stage: Stage) { val slope = remember { stage.slope() * 0.6 }; val turn = remember { listOf(66.0, 72.0, 112.0).random(stage.rng) }; val s0 = remember { Sticks(turn = turn, reach = 240.0) }; var at by remember { mutableStateOf(Why.PIECES) }; val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope()
    var flap by remember { mutableStateOf<Job?>(null) }; val grip = remember { floatArrayOf(0f) }; val got = remember { mutableStateListOf<Int>() }; var fold by remember { mutableFloatStateOf(0f) }; val spin = remember { Animatable(0f) }; val slide = remember { Animatable(0f) }; var note by remember { mutableStateOf("") }; var line by remember { mutableStateOf("") }; var typed by remember { mutableStateOf("") }; var tries by remember { mutableStateOf(0) }; var said by remember { mutableStateOf("") }; var turning by remember { mutableFloatStateOf(0f) }
    val s = s0.copy(turn = s0.turn + turning, gold = 0.5 - 0.17 * slide.value); val q = s.tips.map { spin(it, P.O, slope) }; val (a, b, c, d) = q; val m = spin(s.bead, P.O, slope); val names = rememberNames(); LaunchedEffect(at) { stage.asked(); note = "" }
    fun go(next: Why) { got.clear(); fold = 0f; at = next; sound.good() }
    fun wobble() { if (!still) scope.launch { Animatable(0f).animateTo(1f, tween(900)) { turning = 16 * kotlin.math.sin(value * 2 * Math.PI).toFloat() }; turning = 0f } }
    val task = when (at) { Why.PIECES -> "These equal sticks cut each other in half: tap every 'piece' as long as MA."; Why.FOLD_A -> "MA = MB, so fold this triangle: drag A onto B."; Why.FOLD_B -> "MB = MC as well: drag C onto B."; Why.HALF -> if (spin.value >= 1f) "A landed on C, and B on D. So the other two triangles match too." else "Now give everything 'half a turn' about M."
        Why.CORNER -> "Tap the two parts that make up the thread's corner at B."; Why.SUM -> "Add up the three 'corners' of the big triangle ABC: tap each one."; Why.TYPE -> if (note.isEmpty()) "So how much is one 'a + b'?" else note; Why.BREAK -> if (said.isEmpty()) "Now gold is 'not' cut in half. Which step of the proof breaks first?" else if (said == "pieces") "Yes: MA and MC differ, so A no longer folds onto B." else "Look: MA and MC are no longer equal. All the rest stood on that."; Why.END -> "Nobody touched the corners. Equal halves made them 'square'." }
    val under = when (at) { Why.PIECES -> note; Why.FOLD_A, Why.FOLD_B -> if (fold >= 1f) "The two corners match exactly." else ""; Why.CORNER -> note; Why.SUM -> "Every triangle's corners make 180°."; else -> "" }
    val lines = if (at == Why.BREAK && said.isEmpty()) listOf("MA = MB = MC = MD  ?", "a + (a + b) + b = 180°  ?", "a + b = 90°  ?") else if (at == Why.BREAK) listOf("MB = MD, but MA ≠ MC") else buildList { if (at > Why.PIECES) add("MA = MB = MC = MD"); if (at > Why.CORNER) add("each corner = a + b"); if (at > Why.SUM) add("a + (a + b) + b = 180°") else if (at == Why.SUM) add(line.ifEmpty { "…" } + if (line.isEmpty()) "" else " …"); if (at > Why.TYPE) add("a + b = 90°") }
    fun answer() { val how = Exact.of(90).judge(typed); if (how == Exact.Typed.UNREAD) { note = "Type a number, such as 45."; typed = ""; return }; val right = how == Exact.Typed.SAME; val p = Told(Fam.MUST, 0.75, "90"); if (tries == 0) stage.answered(p, if (right) "90" else typed, look = s0.look(slope), stage = 4); tries++; if (right) go(Why.BREAK).also { scope.launch { if (still) slide.snapTo(1f) else slide.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) } } else { note = if (Exact.of(180).judge(typed) == Exact.Typed.SAME) "180° is for all of a + a + b + b. That is 'two' lots of a + b." else if (tries >= 3) "Two lots of 'a + b' make 180°. One lot is half of that: 90°." else "a + a + b + b is 180°. How many lots of 'a + b' are in it?"; typed = ""; sound.thud() } }
    fun doubt(x: String) { stage.answered(Told(Fam.STICKS, 0.7, "pieces", mapOf(Bug.STICKS to "nothing")), x, guess = 0.33, stage = 4); said = x; if (x == "pieces") sound.good() }
    val mine = when (at) { Why.FOLD_A -> listOf(a, b); Why.FOLD_B -> listOf(c, b); else -> null }
    Bay(task, under, ground = Proofs.ground, ink = Proofs.ink, glow = Proofs.glow, pad = { when (at) {
        Why.FOLD_A, Why.FOLD_B -> if (fold >= 1f) MainButton("Open it again", { go(if (at == Why.FOLD_A) Why.FOLD_B else Why.HALF) }, color = Proofs.main) else Side { Key("Fold it", "fold the triangle") { flap?.cancel(); if (still) fold = 1f else flap = scope.launch { Animatable(fold).animateTo(1f, tween(800)) { fold = value }; fold = 1f; buzz() } } }
        Why.HALF -> if (spin.value >= 1f) MainButton("Look at one corner", { go(Why.CORNER) }, color = Proofs.main) else MainButton("Half a turn", { scope.launch { if (still) spin.snapTo(1f) else spin.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) } }, color = Proofs.main, enabled = !spin.isRunning)
        Why.TYPE -> { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Geo("a + b =", style = display(24.sp, Proofs.ink)); Written(typed); Geo("°", style = display(24.sp, Proofs.ink)); MainButton("Check", { answer() }, color = Proofs.main, enabled = typed.isNotEmpty()) }; MathKeys(typed, { typed = it }, keys = listOf("1 2 3 4 5 6", "7 8 9 0 . del"), max = 5) }
        Why.BREAK -> if (said.isEmpty()) Side { Pick("Four equal pieces") { doubt("pieces") }; Pick("Three corners make 180°") { doubt("sum") }; Pick("Nothing breaks") { doubt("nothing") } } else MainButton("Cut it in half again", { scope.launch { if (still) slide.snapTo(0f) else slide.animateTo(0f, tween(900)); at = Why.END } }, color = Proofs.main)
        Why.END -> MainButton("Keep this", { stage.done(PROVED) }, color = Proofs.main); else -> Unit } }) {
        val tight = with(androidx.compose.ui.platform.LocalDensity.current) { 22.dp.toPx() }
        BoxWithConstraints(Modifier.sheet(if (at == Why.TYPE) 1.3f else 2.2f)) { val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(box) { Plot.fit(Span(P(-122, -122), P(122, 122)), box, tight) }; var pulling by remember { mutableStateOf(false) }; val near = androidx.compose.ui.platform.LocalDensity.current.density * 44
            fun toward(o: Offset): Float { val (f, t) = mine ?: return 0f; val v = t - f; return (((plot.back(o) - f) dot v) / (v dot v)).toFloat().coerceIn(0f, 1f) }
            Canvas(Modifier.fillMaxSize().testTag("proof").semantics { contentDescription = "Two crossing sticks A C and B D, cut in half at M, with a thread round their tips" }.finger(
                onDown = { o -> pulling = mine != null && fold < 1f && (plot.at(mine[0] + (mine[1] - mine[0]) * fold.toDouble()) - o).getDistance() < near; if (pulling) { flap?.cancel(); grip[0] = fold - toward(o) }; pulling }, onMove = { o, _ -> if (pulling) { fold = (toward(o) + grip[0]).coerceIn(0f, 1f); if (fold > 0.95f) { fold = 1f; pulling = false; buzz(); sound.pop() } } }, onUp = { _, _ -> if (pulling && fold < 1f) flap = scope.launch { Animatable(fold).animateTo(0f, tween(300)) { fold = value } }; pulling = false })) {
                paper(Color.White)
                val big = at == Why.SUM || at == Why.TYPE; if (big) drawPath(outline(listOf(a, b, c).map(plot::at)), Proofs.fold.copy(alpha = 0.75f)); if (mine != null) drawPath(outline(listOf(mine[0], m, mine[1]).map(plot::at)), Proofs.fold)
                if (at == Why.BREAK || at == Why.END) drawPath(outline(q.map(plot::at)), Proofs.fold.copy(alpha = 0.55f))
                for (i in 0..3) side(plot, q[i], q[(i + 1) % 4], Wood.thread, 3.dp); side(plot, a, c, Wood.goldDark, 4.dp); side(plot, b, d, Wood.red, 4.dp)
                val eq = at > Why.PIECES && slide.value == 0f; for ((i, t) in q.withIndex()) if (eq || at == Why.PIECES && (i == 0 || i in got)) ticks(plot, m, t, 1, Proofs.ink); if (slide.value > 0f) for (t in listOf(b, d)) ticks(plot, m, t, 1, Proofs.ink)
                // Corner a sits beside AB and CD, corner b beside BC and DA.
                val ab = at > Why.FOLD_A || at == Why.FOLD_A && fold >= 1f; val bc = at > Why.FOLD_B || at == Why.FOLD_B && fold >= 1f; val cd = at > Why.HALF || at == Why.HALF && spin.value >= 1f; val on = slide.value == 0f && at != Why.END
                val tags = ArrayList(q.mapIndexed { i, p -> name("ABCD"[i].toString(), p, Proofs.ink, 19f) }); tags += name("M", m, Proofs.ink, 17f)
                fun part(x: P, v: P, y: P, first: Boolean, hot: Boolean) { corner(plot, x, v, y, if (first) Proofs.a else Proofs.b, arcs = if (first) 1 else 2, square = false, size = if (hot) 34.dp else 27.dp); tags += inCorner(if (first) "a" else "b", x, v, y, color = if (first) Proofs.a else Proofs.b, size = 18f) }
                if (on) { if (ab) { part(b, a, m, true, at == Why.SUM && 0 in got); part(a, b, m, true, at == Why.CORNER && 0 in got || at == Why.SUM && 1 in got) }; if (bc) { part(c, b, m, false, at == Why.CORNER && 1 in got || at == Why.SUM && 1 in got); part(b, c, m, false, at == Why.SUM && 2 in got) }; if (cd && !big) { part(d, c, m, true, false); part(c, d, m, true, false); part(a, d, m, false, false); part(d, a, m, false, false) } }
                if (at == Why.END) for (i in 0..3) corner(plot, q[(i + 3) % 4], q[i], q[(i + 1) % 4], Wood.thread, size = 17.dp)
                // The flap: half the triangle turns over about the line from M to the middle of its third side.
                if (mine != null && fold > 0f) { val (f, t) = mine; val n = mid(f, t); val tip = f + (t - f) * fold.toDouble(); val lift = 4 * fold * (1 - fold); val o = plot.at(tip) - Offset(0f, lift * 14.dp.toPx()); drawPath(outline(listOf(plot.at(m), plot.at(n), o)), Color.Black.copy(alpha = 0.10f)); drawPath(outline(listOf(plot.at(m), plot.at(n), o)), if (fold < 0.5f) Proofs.fold else Proofs.back.copy(alpha = 0.92f)); drawPath(outline(listOf(plot.at(m), plot.at(n), o)), Proofs.ink, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round)); drawLine(Proofs.ink, plot.at(m), plot.at(n), 1.6.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(12f, 10f))) }
                if (mine != null && fold < 1f) { val o = plot.at(mine[0] + (mine[1] - mine[0]) * fold.toDouble()) - Offset(0f, 4 * fold * (1 - fold) * 14.dp.toPx()); drawCircle(Proofs.a.copy(alpha = 0.22f), (if (pulling) 26 else 19).dp.toPx(), o); drawCircle(Color.White, 8.dp.toPx(), o); drawCircle(Proofs.a, 6.dp.toPx(), o) }
                if (at == Why.HALF && spin.value > 0f && spin.value < 1f) { val g = q.map { plot.at(spin(it, m, spin.value * 180.0)) }; drawPath(outline(g), Proofs.back.copy(alpha = 0.55f)); drawPath(outline(g), Proofs.glow, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)); drawPath(outline(listOf(g[0], plot.at(m), g[1])), Proofs.a.copy(alpha = 0.30f)); drawPath(outline(listOf(g[1], plot.at(m), g[2])), Proofs.b.copy(alpha = 0.30f)) }
                names(plot, names, tags, Color.White) }
            if (at == Why.PIECES) { for (i in 1..3) if (i !in got) Tap("piece M ${"ABCD"[i]}", plot.at(mid(m, q[i]))) { got += i; sound.pop(); note = ""; if (got.size == 3) go(Why.FOLD_A) }; for (i in 0..3) Tap("side ${"ABCD"[i]} ${"ABCD"[(i + 1) % 4]}", plot.at(mid(q[i], q[(i + 1) % 4]))) { note = "That side changes as the sticks turn."; wobble() } }
            if (at == Why.CORNER) { val u = { x: P -> plot.at(b + ((x - b).unit + (m - b).unit).unit * 34.0) }; val list = listOf("part a at B" to u(a), "part b at B" to u(c)); list.forEachIndexed { i, (t, o) -> if (i !in got) Tap(t, o) { got += i; sound.note(if (i == 0) 440.0 else 554.0, 200, 0.22f); if (got.size == 2) go(Why.SUM) } }; Tap("part a at C", plot.at(c + ((d - c).unit + (m - c).unit).unit * 30.0)) { note = "That one is at C, not at B." } }
            if (at == Why.SUM) for ((i, v) in listOf(a, b, c).withIndex()) if (i !in got) Tap("corner ${"ABC"[i]} of the big triangle", plot.at(v + (org.navgurukul.geometry.core.geo.centroid(listOf(a, b, c)) - v).unit * 26.0)) { got += i; val part = listOf("a", "(a + b)", "b")[i]; line = if (line.isEmpty()) part else "$line + $part"; sound.note(440.0 + 60 * got.size, 220, 0.22f); if (got.size == 3) go(Why.TYPE) } }
        if (lines.isNotEmpty()) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(1.dp), Alignment.CenterHorizontally) { lines.takeLast(if (at == Why.TYPE) 1 else 4).forEach { Geo(it, style = display(18.sp, Proofs.ink)) } } } }
@Composable private fun Tap(says: String, at: Offset, onTap: () -> Unit) = org.navgurukul.geometry.kit.Spot(says, at, onTap = onTap)
