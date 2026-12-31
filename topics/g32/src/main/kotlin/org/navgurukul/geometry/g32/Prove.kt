package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A task that is not one of the usual questions, reported under the family it is nearest to. */
internal class Plain(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

@Composable internal fun ProveScreen(stage: Stage) = if (remember { stage.rng.nextBoolean() }) Tray(stage) else Ribbon(stage)

/** A box that never had a lid: what holds for closed boxes does not hold here, but the thinking does. */
@Composable internal fun Tray(stage: Stage) { val hour = Hour.DAWN; val n = remember { listOf(3, 4, 5, 6).random(stage.rng) }; val pose = remember { stage.pose() }; val shell = remember { Shell(Body(true, n, false).solid, setOf(1)) }; val c = remember { Carton(shell, (if (stage.rng.nextBoolean()) 26.0 else -24.0) + (pose.tilt - 0.5) * 12, 38.0, stage.still) }; val p = remember { Plain(Make.CUTS, 0.55 + 0.02 * n, "${shell.needs}") }; var bet by remember { mutableIntStateOf(0) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    val say = if (!told) "This box has 'no lid'. How many taped edges must you c'cut' to lay it flat in one piece?" else "${if ("$bet" == p.answer) "Yes: " else ""}c'${p.answer} cuts'. ${n + 1} panels hang on f'$n folds', and ${2 * n} − $n edges are cut."
    Place(say, hour, high = 128, pad = { if (!told) { Tally(12, bet, if (bet == 1) "cut" else "cuts", hour) { bet = it }; Go("That many", enabled = bet > 0) { told = true; if ("$bet" == p.answer) sounds.good(); stage.answered(p, "$bet", look = lookOf(c.sight(Size(300f, 300f)), c.solid.corners), stage = 3); c.put(shell.star()); c.go(1f) } } else { Sum("c'${p.answer} cuts' + f'$n folds' = ${2 * n} taped edges", hour); Go("Go on") { stage.done(Keep.tray(n)) } } }) {
        CartonBench(c, Act.LOOK, hour, turns = !told) } }

private val TRIPLES = listOf(Triple(24, 32, 40), Triple(18, 24, 30), Triple(30, 40, 50), Triple(16, 30, 34), Triple(20, 21, 29), Triple(32, 24, 40))
/** A ribbon that climbs once round a post, drawn on the post's cover while it lies flat; then the cover is rolled up again. */
@Composable internal fun Ribbon(stage: Stage) { val hour = Hour.MORNING; val (w, h, c) = remember { TRIPLES.random(stage.rng) }; val knows = remember { stage.knows("g22") }; val line = remember { mutableStateListOf<P>() }; var drawn by remember { mutableStateOf(false) }; var num by remember { mutableStateOf("") }; var told by remember { mutableStateOf<Boolean?>(null) }; var note by remember { mutableStateOf("") }; var dots by remember { mutableStateOf(listOf<Int?>(null, null)) }; var pen by remember { mutableStateOf(false) }; var fresh by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberGeo()
    val p = remember { Plain(Make.WALK, 0.62, "$c", mapOf(Bug.FACE to "${w + h}")) }; val run = rememberRun(told, stage.still, 1800, 500); val diag = c.toDouble()
    /** How far the drawn line strays from the straight one, and how long it is, in centimetres. */
    fun strays() = line.maxOf { abs(it.x * h - it.y * w) / diag }
    fun long() = line.zipWithNext { a, b -> a far b }.sum()
    val straight = line.size > 1 && strays() <= diag * 0.075
    fun finish(given: String, right: Boolean) { told = right; if (right) sounds.good(); stage.answered(p, given, right, guess = if (knows) 0.0 else 1.0 / 16, stage = 3) }
    /** Without drawing: the ribbon crosses two dashed lines, each at one of four dots. */
    fun dot(i: Int, up: Int) { note = ""; dots = dots.mapIndexed { k, v -> if (k == i) up else v }; line.clear(); line += P(0, 0); dots.forEachIndexed { k, v -> if (v != null) line += P(w * (k + 1) / 3.0, h * v / 3.0) }; if (dots.none { it == null }) line += P(w, h) }
    val say = if (told != null) "${if (told == false && num.isNotEmpty()) "The straight ribbon is the shortest: '$c cm', not $num" else if (straight) "Straight, so the shortest: '$c cm'" else "The shortest is straight: '$c cm', and yours is ${cm(long())}"}. Rolled up, it winds round the post." else note.ifEmpty { if (!drawn) "This is a post's cover, laid flat. Draw the 'shortest' ribbon once round it, from A to B." else "How long is the shortest one, in centimetres?" }
    Place(say, hour, high = if (drawn && told == null) 176 else 84, lines = 3, pad = { if (told != null) Go("Go on") { stage.done(Keep.ribbon(w, h, c)) }
        else if (drawn) { Sum(if (num.isEmpty()) "?" else "$num cm", hour); Keys(num, { num = it; note = "" }, "centimetres", length = true) { v -> val j = Exact.of(c).judge(v); if (j == Exact.Typed.UNREAD) note = "I can't read that as a length. Write a number, like '7.5'." else { val right = j == Exact.Typed.SAME; finish(if (right) "$c" else v, right) } } }
        else { Sum("Draw it, or tap a dot on each dashed line", hour, size = 15); Go("This ribbon", enabled = line.size > 1 && (line.last() far P(w, h)) < 0.1) { if (knows) { drawn = true } else finish(if (straight) "$c" else cm(long()), straight) } } }) {
        val size = constraints.box(); val k = min(size.width * 0.62f / w, size.height * 0.84f / h); val o = Offset((size.width - w * k) / 2, (size.height + h * k) / 2); val px = dp(1.dp); fun at(q: P) = Offset(o.x + (q.x * k).toFloat(), o.y - (q.y * k).toFloat())
        val path = remember { Path() }
        fun place(i: Int, up: Int) = at(P(w * (i + 1) / 3.0, h * up / 3.0))
        fun dotAt(a: Offset) = (0..1).flatMap { i -> (0..3).map { i to it } }.minBy { (i, u) -> (place(i, u) - a).getDistance() }.takeIf { (i, u) -> (place(i, u) - a).getDistance() < 30 * px }
        if (!drawn && told == null) for (i in 0..1) for (u in 0..3) androidx.compose.runtime.key(i, u) { Ghost("Dashed line ${i + 1}, dot ${u + 1} of 4", { place(i, u) }) { dot(i, u) } }
        Canvas(Modifier.fillMaxSize().testTag("cover").semantics { contentDescription = "The cover of a post, $w cm wide and $h cm high" }.fingerFor(drawn to told, { a -> fresh = true; pen = !drawn && told == null && (a - at(P(0, 0))).getDistance() < 60 * px; !drawn && told == null && (pen || dotAt(a) != null) }, { a, _ -> if (pen) { if (fresh) { fresh = false; note = ""; dots = listOf(null, null); line.clear(); line += P(0, 0) }; val q = P(((a.x - o.x) / k).toDouble().coerceIn(0.0, w.toDouble()), ((o.y - a.y) / k).toDouble().coerceIn(0.0, h.toDouble())); if ((line.last() far q) > diag * 0.03) line += q } }, { a, tapped -> if (tapped) dotAt(a)?.let { (i, u) -> if (dots.all { it == null }) line.clear(); dot(i, u) } else if (pen) if ((a - at(P(w, h))).getDistance() < 60 * px) { while (line.size > 1 && (line.last() far P(w, h)) < diag * 0.08) line.removeAt(line.size - 1); line += P(w, h) } else { line.clear(); note = "The ribbon must get to B: up $h cm, and all the way across." } })) {
            val st = display(16.sp, hour.ink); val t = ease(run.value.toDouble()); val best = listOf(P(0, 0), P(w, h)); val cloth = Color(0xFFFBF3E2); val ink = Color(0xFF3A4A55)
            if (t < 0.02) { drawRect(cloth, at(P(0, h)), Size(w * k, h * k)); for (i in 1 until w / 4) drawLine(ink.copy(alpha = 0.10f), at(P(i * 4, 0)), at(P(i * 4, h)), px); drawRect(ink, at(P(0, h)), Size(w * k, h * k), style = Stroke(2.4f * px)); drawLine(Color(0xFF07877A), at(P(0, 0)), at(P(0, h)), 4 * px); drawLine(Color(0xFF07877A), at(P(w, 0)), at(P(w, h)), 4 * px)
                if (told == null && !drawn) for (i in 0..1) { path.shape(listOf(place(i, 0), place(i, 3)), false); drawPath(path, ink.copy(alpha = 0.45f), style = Stroke(1.6f * px, pathEffect = DASH)); for (u in 0..3) { val on = dots[i] == u; drawCircle(if (on) Color(0xFFC2255C) else cloth, (if (on) 9 else 7) * px, place(i, u)); drawCircle(ink, (if (on) 9 else 7) * px, place(i, u), style = Stroke(2 * px)) } }
                if (told != null) { path.shape(best.map(::at), false); drawPath(path, Color(0xFFE0A100), style = Stroke(10 * px, cap = StrokeCap.Round)) }; if (line.size > 1) { path.shape(line.map(::at), false); drawPath(path, Color(0xFFC2255C), style = Stroke(6 * px, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                geo(set, "$w cm: once round", at(P(w / 2.0, 0)) + Offset(0f, 23 * px), st); geo(set, "$h cm", at(P(w, h / 2.0)) + Offset(34 * px, 0f), st); drawCircle(ink, 6 * px, at(P(0, 0))); drawCircle(ink, 6 * px, at(P(w, h))); geo(set, "A", at(P(0, 0)) + Offset(-17 * px, 0f), display(20.sp, hour.ink)); geo(set, "B", at(P(w, h)) + Offset(17 * px, 0f), display(20.sp, hour.ink)) }
            else { val bend = t * 2 * PI; val r = w / bend; val mine = listOf(Triple(best, Color(0xFFC2255C), 7f)); val both = listOf(Triple(best, Color(0xFFE0A100), 9f), Triple(line.toList(), Color(0xFFC2255C), 5f)); val n = 36; fun on(x: Double, z: Double): V3 { val a = (x / w - 0.5) * bend; return V3(r * sin(a), r * (1 - cos(a)), z) }; val v = sight(0.0, 26 * t, V3(0.0, 0.0, h / 2.0), Offset(size.width / 2, size.height / 2), k)
                val strips = (0 until n).map { i -> val a = w * i / n.toDouble(); val b = w * (i + 1) / n.toDouble(); listOf(on(a, 0.0), on(b, 0.0), on(b, h.toDouble()), on(a, h.toDouble())) }
                for (i in strips.indices.sortedBy { j -> strips[j].sumOf { v.near(it) } }) { val f = strips[i]; val face = outward(f); val away = face dot v.toward < 0; path.shape(f.map(v::at)); drawPath(path, shaded(if (away) Color(0xFFD8C7A2) else cloth, light(v, if (away) -face else face))); for ((ps, col, wide) in if (straight) mine else both) for ((s, e) in ps.zipWithNext()) { val lo = w * i / n.toDouble(); val hi = w * (i + 1) / n.toDouble(); val (p1, p2) = if (s.x <= e.x) s to e else e to s; if (p2.x - p1.x < 1e-6 || p2.x < lo || p1.x > hi) continue; val z = { x: Double -> p1.y + (p2.y - p1.y) * (x - p1.x) / (p2.x - p1.x) }; val x1 = maxOf(lo, p1.x); val x2 = min(hi, p2.x); drawLine(if (away) lerp(col, Color(0xFFD8C7A2), 0.7f) else col, v.at(on(x1, z(x1))), v.at(on(x2, z(x2))), wide * px, StrokeCap.Round) } } } } }
}

/** For the table: a staircase of six panels that closes into a box, and opens again. */
@Composable internal fun Living(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val f = remember { Folder(Mat(Shapes.STAIRS), 24.0, 40.0, true) }; val time = rememberFrames(on = !still, awake = awake); val path = remember { Path() }; val paints = remember { listOf(Color(0xFFFFC46B), Color(0xFFF08A24), Color(0xFFFFE3A6), Color(0xFFE86A33), Color(0xFFFFD98A), Color(0xFFF7A94A)) }
    BoxWithConstraints(modifier) { Canvas(Modifier.fillMaxSize()) { val u = if (still) 0.42 else ease(0.5 - 0.62 * cos((time.value + 1.2) * 0.8)); val fs = f.mat.bent { u }; val c = fs.flatten().let { q -> q.reduce(V3::plus) / q.size.toDouble() }; val v = sight(24.0 + time.value * 3, 40.0, c, Offset(size.width / 2, size.height / 2), min(size.width, size.height) * mix(0.19, 0.33, u).toFloat()); panels(v, f.mat, fs, Card.MANGO, path, tint = { paints[it] }) } } }
