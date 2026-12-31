package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// "The pole that fits twice": a pole hangs from B and swings over a rail. Each time its tip meets the rail, it clicks: there stands a triangle.

/** Pole AB leans, the rail starts at A. B hangs [high] above the rail, over a point [foot] along it. A pole of length p swings from B. */
internal class Rail(val foot: Double, val high: Double, val mirror: Boolean) { private val m = if (mirror) -1.0 else 1.0; val a = P.O; val b = P(foot * m, high); val ab = b.len
    /** Degrees at A. */ val lean = acos(foot / ab) * 180 / PI
    /** How far from A the tip meets the rail, nearest first. The rail starts at A. */
    fun meets(p: Double): List<Double> { val h = p * p - high * high; return if (h < -1e-9) emptyList() else if (h < 1e-9) listOf(foot).filter { it > 1e-9 } else listOf(foot - sqrt(h), foot + sqrt(h)).filter { it > 1e-6 } }
    /** Swung [deg] from hanging straight down, positive away from A. */
    fun tip(p: Double, deg: Double) = b + P(sin(deg * PI / 180) * p * m, -cos(deg * PI / 180) * p)
    fun swingOf(p: Double, x: Double) = atan2(x - foot, high).let { it * 180 / PI }.also { check(p > 0) }
    /** The swing that points from B towards [q]. */
    fun toward(q: P) = atan2((q.x - b.x) * m, b.y - q.y) * 180 / PI
    fun tri(p: Double, x: Double) = Tri(p, x, ab) // BC faces A, CA faces B, AB faces C
    fun on(x: Double) = P(x * m, 0.0) }

/** A pole that swings under its own weight. [at] is in degrees from hanging down. Phone turned: the world turns under it. */
internal class Hang(var at: Double) { var speed = 0.0; var held = false; var lively = false
    fun step(dt: Double, down: Double): Boolean { if (held || !lively) return false; val n = 4; repeat(n) { val h = dt / n; speed += -520 * sin((at - down) * PI / 180) * h; speed *= exp(-0.55 * h); at = (at + speed * h).coerceIn(-88.0, 88.0); if (abs(at) >= 88) speed *= -0.3 }; if (abs(speed) < 1.2 && abs(sin((at - down) * PI / 180)) < 0.02) lively = false; return true } }

private class Turn(val p: Double, val rail: Rail)
private enum class Yarn { TURN, FREE, SQUARE }

/** Depth 2: guess, swing, then choose lengths. Depth 3: choose lengths first and find the rule, use it on a new frame, then make the corner square. */
@Composable internal fun TwoClicks(stage: Stage) { val t = Hue.yard; val mirror = remember { stage.rng.nextBoolean() }; val deep = stage.depth >= 3; val lean = remember { Rail(9.0, 12.0, mirror) }; val square = remember { Rail(0.0, 12.0, mirror) }; val fresh = remember { Rail(5.0, 12.0, !mirror) }
    val turns = remember { if (deep) listOf(Turn(12.5, fresh), Turn(15.0, fresh)).shuffled(stage.rng) else listOf(Turn(listOf(13.0, 12.5).random(stage.rng), lean), Turn(16.0, lean), Turn(10.0, lean)) }
    var part by remember { mutableStateOf(if (deep) Yarn.FREE else Yarn.TURN) }; var step by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<Int?>(null) }; var found by remember { mutableStateOf(emptySet<Int>()) }; var swung by remember { mutableDoubleStateOf(0.0) }; var free by remember { mutableDoubleStateOf(if (deep) 11.0 else 12.0) }; var hit by remember { mutableStateOf(emptySet<Int>()) }; var betSq by remember { mutableStateOf<Int?>(null) }
    val rail = when (part) { Yarn.TURN -> turns[step].rail; Yarn.FREE -> lean; Yarn.SQUARE -> square }; val p = if (part == Yarn.TURN) turns[step].p else free; val meets = remember(rail, p) { rail.meets(p) }; val all = found.size == meets.size && (meets.isNotEmpty() || swung > 100); val sounds = LocalSounds.current
    val tilt = rememberTilt(); val turning by remember { derivedStateOf { tilt.value?.turn != null } }
    val beat = when (part) { Yarn.SQUARE -> if (betSq == null) "SQBET" else "SQ"; Yarn.FREE -> "FREE"; Yarn.TURN -> if (bet == null) "BET$step" else "SWING$step" }
    val words = listOf("never", "once", "twice"); val three = hit.size >= 3; val found3 = hit.sortedDescending().joinToString { words[it.coerceAtMost(2)] }
    val (say, under) = when { beat == "SQBET" -> "Now corner A is square. Will some pole still meet the rail twice?" to ""
        beat == "SQ" -> (if (!three) "Try three lengths. How often does each one meet the rail?" else (if (betSq == 1) "You said some pole will, but with corner A square none meets it twice." else "As you said, with corner A square no pole meets it twice.") + " Two poles and a square corner settle it: 'RHS'.") to ""
        beat == "FREE" -> (if (three) "Twice only when BC is longer than ${num(rail.high)}, the height of B, and shorter than ${num(rail.ab)}, the pole AB." else if (deep && hit.isEmpty()) "BC swings from B. Find a length that meets the rail twice, one that does once, and one that never does." else if (hit.isEmpty()) "Now you choose BC. Find a length that clicks twice, one that clicks once, and one that never does." else "Find a length that clicks twice, one that clicks once, and one that never does.") to (if (three || hit.isEmpty()) "" else "Found: $found3.")
        beat.startsWith("BET") -> (when { deep -> if (step == 0) "A new frame: AB is ${num(rail.ab)}, and B is ${num(rail.high)} high. How often will a BC of ${num(p)} meet the rail?" else "The same frame, with a BC of ${num(p)}. How often will it meet the rail?"; step == 0 -> "AB and corner A are tight. How often will the tip of BC, a pole of ${num(p)}, meet the rail?"; else -> "Now a ${if (p > turns[step - 1].p) "longer" else "shorter"} pole: ${num(p)}. How often will it meet the rail?" }) to ""
        !all -> (if (meets.isEmpty()) "Swing it from side to side." else if (found.isEmpty()) "Pull the pole aside and let it go" + (if (turning) ", or turn the phone like a wheel." else ".") else "Click: one triangle. Does it click anywhere else?") to ""
        else -> { val right = bet == meets.size; val said = words[bet ?: 0]; when (meets.size) { 2 -> (if (right) "Twice, as you said: at ${num(meets[0])} and at ${num(meets[1])} from A." else "You said $said, but it clicked at ${num(meets[0])} and at ${num(meets[1])} from A.") + " The same three parts, yet two triangles."
            1 -> (if (right) "Once, as you said." else "You said $said, but it clicked once.") + " On the other side the tip passes behind A, where there is no rail."
            else -> (if (right) "Never, as you said: it is too short to reach." else "You said $said, but it is too short to reach.") + " There is no such triangle." } to "" } }
    fun answer(n: Int) { bet = n; if (meets.isNotEmpty()) { val q = HowMany(rail.tri(p, meets.last()), setOf(Part.AB, Part.BC, Part.A), false, "ABC", Kit(Life.BUILD, "a leaning pole", "ft")); stage.answered(q, listOf("none", "one", "two")[n], guess = 1 / 3.0, look = Look.of(listOf(rail.a, rail.b, rail.on(meets.last()))), stage = 3) } }
    fun clean() { found = emptySet(); swung = 0.0 }
    Place(t, say, under, 120, pad = { when {
        beat == "SQBET" -> Line { Card("Yes, some pole will") { betSq = 1 }; Card("No, never twice") { betSq = 0 } }
        part != Yarn.TURN -> { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Card("Shorter", on = p > (if (part == Yarn.SQUARE) 13.5 else 10.5)) { free = p - 1; clean() }; Geo("BC = ${num(p)}", style = display(22.sp, t.ink, FontWeight.Bold)); Card("Longer", on = p < 15.5) { free = p + 1; clean() } }
            Go(t, if (part == Yarn.FREE && deep) "Guess for a new frame" else "Keep this", three) { if (part == Yarn.FREE && deep) { part = Yarn.TURN; clean(); stage.asked() } else stage.done(keep(lean, if (deep) 13.0 else turns[0].p, part == Yarn.SQUARE)) } }
        beat.startsWith("BET") -> Line { for (n in 0..2) Card(words[n].replaceFirstChar { it.uppercase() }) { answer(n) } }
        else -> Go(t, if (step < turns.lastIndex) "Another pole" else if (deep) "Make corner A square" else "Choose my own pole", all) { clean(); if (step < turns.lastIndex) { step++; bet = null; stage.asked() } else if (deep) { part = Yarn.SQUARE; free = 13.0; hit = emptySet() } else part = Yarn.FREE } } }) { size ->
        Swinging(size, rail, p, meets, found, beat, stage, tilt, live = !beat.startsWith("BET") && beat != "SQBET", tall = part == Yarn.FREE && three || part == Yarn.TURN && deep, onSwung = { swung += it }) { i -> found = found + i; sounds.pop() }
        // While choosing a length, the count speaks for itself once every meeting has been found, or none exists and it has been swung.
        if ((beat == "FREE" || beat == "SQ") && (found.size == meets.size && meets.isNotEmpty() || meets.isEmpty() && swung > 60)) androidx.compose.runtime.LaunchedEffect(p, found.size, part) { hit = hit + (if (part == Yarn.SQUARE) 10 + p.toInt() else meets.size); swung = 0.0 } } }
private fun keep(r: Rail, p: Double, square: Boolean) = r.meets(p).let { m -> Keepsake(if (square) "A corner that does not lie between the two poles can leave two triangles, unless it is square." else "A corner that does not lie between the two poles can leave two triangles.", if (square) "RHS" else "SSA", "AB = ${num(r.ab)}, BC = ${num(p)}, corner A fixed: CA is ${num(m[0])} or ${num(m[1])}.") }

@Composable private fun BoxScope.Swinging(size: Size, rail: Rail, p: Double, meets: List<Double>, found: Set<Int>, beat: String, stage: Stage, tilt: State<Tilt?>, live: Boolean, tall: Boolean, onSwung: (Double) -> Unit, onFound: (Int) -> Unit) { val names = rememberNames(); val buzz = rememberBuzz(); val awake = rememberAwake(); val m = if (rail.mirror) -1.0 else 1.0
    val plot = remember(size, rail) { val lo = if (rail.foot == 0.0) -7.0 else -2.6; val hi = if (rail.foot == 0.0) 14.0 else 22.4; Plot.fit(Span(P(if (rail.mirror) -hi else lo, -3.8), P(if (rail.mirror) -lo else hi, 19.8)), size, 6f) }
    val rest = if (rail.foot == 0.0) 52.0 else 50.0; val hang = remember(rail, p, beat) { Hang(rest) }; var at by remember(hang) { mutableDoubleStateOf(hang.at) }; val at0 = meets.map { rail.swingOf(p, it) }; val seen = latest(found); val hear = latest(onFound); val went = latest(onSwung)
    fun pass(from: Double, to: Double) { went.f(abs(to - from)); at0.forEachIndexed { i, d -> if (i !in seen.f && (from - d) * (to - d) <= 0) { buzz(); hear.f(i) } } }
    // A scene that has gone to rest hears it when the phone is turned.
    androidx.compose.runtime.LaunchedEffect(awake, live) { if (live) androidx.compose.runtime.snapshotFlow { tilt.value?.turn?.let { (it / 8).toInt() } }.collect { awake.stir() } }
    rememberFrames(live, awake) { dt -> val turn = if (stage.still || stage.moving) 0.0 else tilt.value?.turn?.let { it.coerceIn(-80.0, 80.0) * m } ?: 0.0; if (abs(turn) > 6 && !hang.held) hang.lively = true; val was = hang.at; if (hang.step(dt.toDouble(), turn)) { pass(was, hang.at); at = hang.at } }
    fun turnTo(d: Double) { val was = hang.at; val to = at0.firstOrNull { abs(it - d) < 1.6 } ?: d; hang.at = to; at = to; pass(was, to) }
    Yard(plot, rail)
    Canvas(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { contentDescription = "A pole of ${num(p)} hangs from B over a rail that starts at A. It has clicked ${listOf("no times", "once", "twice")[found.size.coerceAtMost(2)]}."; shows(Seen(beat, plot::at, rail, p)) }
        .fingerFor(beat, onDown = { o -> if (live) { hang.held = true; hang.speed = 0.0 }; live }, onMove = { o, _ -> val q = plot.back(o); if ((q far rail.b) > 1) turnTo(rail.toward(q).coerceIn(-85.0, 85.0)) }, onUp = { _, tapped -> hang.held = false; if (!stage.still && !tapped && at0.none { abs(it - hang.at) < 0.01 }) hang.lively = true; if (tapped && !stage.still) hang.lively = true })) { plot.ink.clear(); val b = rail.b; val tip = rail.tip(p, at); val on = at0.any { abs(it - at) < 0.8 }
        if (live) arc(plot, Circle(b, p), -90 - 78 * m, 156 * m, Color(0x80FFFFFF), 2.5.dp, dash = true); if (tall) side(plot, b, P(b.x, 0.0), Color(0xFF4A3A22), 2.5.dp, dash = true); plot.ink.clear()
        for (i in found) rail.tip(p, at0[i]).let { c -> pole(plot, b, c, true, 7.dp, Color(0xFFB4431E), 0.34f, clamp = false) }
        hinge(plot, rail.on(5.0), rail.a, b, true, 10.dp, Hue.dark, r = 30.dp); pole(plot, rail.a, b, true, 10.dp, Color(0xFF4A3A22)); pole(plot, b, tip, true, 10.dp, if (on) Hue.good else Color(0xFFC04A20), clamp = false)
        for (i in found) { val o = plot.at(rail.on(meets[i])); drawCircle(Hue.good, 9.dp.toPx(), o); drawCircle(Color.White, 4.dp.toPx(), o); plot.ink.dot(o, 10.dp.toPx()) }
        knob(plot, rail.a, true, 10.dp, Hue.dark); knob(plot, b, false, 10.dp, Hue.dark); knob(plot, tip, false, 8.dp, Hue.dark, grip = live)
        val tags = ArrayList<Tag>(); tags += name("A", rail.a, Hue.yard.ink, 21f, "A"); tags += near("B", b, 90.0, Hue.yard.ink, 21f, "B"); tags += onSide(num(rail.ab), rail.a, b, P(20.0 * m, 0.0), Hue.yard.ink, 19f, "ab"); tags += onSide(num(p), b, tip, null, Color(0xFF7D1D00), 19f, "p"); if (tall) tags += onSide(num(rail.high), b, P(b.x, 0.0), rail.a, Hue.yard.ink, 17f, "h"); if (rail.foot > 0) tags += inCorner("${kotlin.math.round(rail.lean).toInt()}°", rail.on(5.0), rail.a, b, false, Hue.yard.ink, 16f, "a")
        for (i in found) tags += near(num(meets[i]), rail.on(meets[i]), -90.0, Color(0xFF0C5B2D), 21f, "m$i"); 
        // Every triangle found is chalked up on the wall, small.
        found.sorted().forEachIndexed { n, i -> val k = 0.3; val o = P(m * (if (rail.foot > 0) listOf(3.0, 11.5)[n] else 3.0), 15.8); val c = o + rail.on(meets[i]) * k; path(plot, listOf(o, o + b * k, c), Color.White, 3.dp, closed = true, fill = Color(0x40FFFFFF)); tags += near("A", o, if (rail.mirror) 0.0 else 180.0, Color.White, 15f, "w$n"); tags += onSide(num(meets[i]), o, c, o + b, Color(0xFF0C5B2D), 17f, "x$n") }
        names(plot, names, tags, Hue.yard.top) }
    if (live) for (i in meets.indices) QuietSpot("Swing the pole to click ${i + 1}", plot.at(rail.on(meets[i]))) { turnTo(at0[i]) }
    if (live) QuietSpot("Let the pole swing", plot.at(rail.b)) { if (stage.still) { turnTo(-80.0); turnTo(80.0) } else hang.lively = true } }

/** The yard: a plank wall behind, a steel rail with its posts, a shadow under it. */
@Composable private fun Yard(plot: Plot, rail: Rail) = androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); val a = plot.at(rail.a); val end = if (rail.mirror) -4 * u else size.width + 4 * u; val wood = Brush.verticalGradient(listOf(Color(0xFFF3C04A), Color(0xFFE9AE36)))
    onDrawBehind { val w = 58 * u; var x = -w * 0.3f; var k = 0; while (x < size.width) { drawRect(wood, Offset(x, 0f), Size(w - 2 * u, a.y)); drawLine(Color(0x2E6B3F00), Offset(x + w * 0.3f, a.y * (0.1f + 0.13f * (k % 4))), Offset(x + w * 0.34f, a.y * (0.4f + 0.1f * (k % 3))), 1.4f * u, StrokeCap.Round); for (y in listOf(0.06f, 0.92f)) drawCircle(Color(0x66583600), 2.2f * u, Offset(x + w / 2, a.y * y)); x += w; k++ }
        drawRect(Color(0xFFC98A1C), Offset(0f, a.y + 9 * u), Size(size.width, size.height)); for (i in 0..8) drawLine(Color(0x33FFF0C0), Offset(size.width * i / 8f, a.y + 22 * u + (i % 3) * 14 * u), Offset(size.width * i / 8f + 26 * u, a.y + 22 * u + (i % 3) * 14 * u), 2 * u, StrokeCap.Round)
        railOn(a, end, u) } })
private fun DrawScope.railOn(a: Offset, end: Float, u: Float) { val d = if (end > a.x) 1 else -1; drawLine(Color(0x4D3A2400), a + Offset(0f, 13 * u), Offset(end, a.y + 13 * u), 8 * u); for (k in 0..5) { val x = a.x + d * (22 + 62 * k) * u; drawLine(Color(0xFF3A3F45), Offset(x, a.y), Offset(x, a.y + 18 * u), 7 * u) }; drawLine(Color(0xFF2A2F35), a, Offset(end, a.y), 10 * u, StrokeCap.Round); drawLine(Color(0xFF7D8791), a + Offset(0f, -2 * u), Offset(end, a.y - 2 * u), 2.4f * u, StrokeCap.Round) }
