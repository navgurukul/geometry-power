package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.geo.Trail
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Another, just as big. A stick lies in wet sand; the finger pulls a triangle of coloured powder out of it. After a few, only the tips stay.

private val SAND = down(Color(0xFFEBD3A6), Color(0xFFDDBD88), Color(0xFFCDA76E))
private val powders = listOf(Color(0xFF3F51B5), Color(0xFFD81B78), Color(0xFF00897B), Color(0xFF7B3FA8), Color(0xFFE65100))

/** What is asked here: [b] the stick, [tip] the first triangle, [times] how much of it the others should cover. */
internal class Tray(val b: Double, val tip: P, val times: Double) { val h = tip.y * times; val holds = b * h / 2; val tips = mutableStateListOf<P>(); var now by mutableStateOf<P?>(null); var miss by mutableStateOf<P?>(null); var slid by mutableStateOf<P?>(null)
    /** How far past the stick a tip can be seen, set by the scene; and whether a place lies inside it. */
    var far by mutableStateOf(0.5 * b); var way = 1; var seen: (P) -> Boolean = { true }
    /** Misses in a row; and whether the scene should show how far each tip stands from the stick. */
    var misses = 0; var nudge by mutableStateOf(false)
    fun covers(p: P) = b * abs(p.y) / 2
    /** On how many sides of the stick there are tips that cover as much as was asked. */
    val sides get() = (tips + if (times == 1.0) listOf(tip) else emptyList()).map { it.y > 0 }.distinct().size
    /** Tips that look different: two apart along the stick, or on its other side. */
    fun new(p: P) = (tips + (if (times == 1.0) listOf(tip) else emptyList())).none { abs(it.x - p.x) < 1.6 && it.y * p.y > 0 && abs(abs(p.y) - h) < 0.35 * h } }

@Composable
internal fun TipWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val last = remember { Make.of(Make.TRI, stage.rng, stage.world) }; val tray = remember { when (stage.depth) { 1 -> Tray(10.0, P(3, 5), 1.0); 2 -> Tray(10.0, P(2, 4), 1.0); else -> Tray(10.0, P(6, 2), 2.0) } }
    if (at == 0) Powder(stage, tray) { at = 1 } else AskView(stage, last) { stage.done(Keep.tips(tray.b, tray.h)) } }

@Composable
private fun Powder(stage: Stage, y: Tray, onDone: () -> Unit) { var step by remember { mutableStateOf("draw") }; var note by remember { mutableStateOf("") }; var seen by remember { mutableIntStateOf(-1) }; val sounds = LocalSounds.current; val twice = y.times > 1; val out = stage.depth >= 2 && !twice
    LaunchedEffect(Unit) { stage.asked() }
    // The stick lies along the phone, never quite straight, so that it can be long and a tip still has room far past its end.
    val sat = remember { stage.sit(tri(y.b, y.tip.y, y.tip.x)).let { val a = Math.toRadians(it.turn); Sat((if (sin(a) >= 0) 90.0 else 270.0) + 14 * kotlin.math.cos(a), it.small) } }; val slack = remember { stage.slack(Sense.AREA, y.holds) }
    val q = remember { Q(Make.SAME, 0.38, "same", mapOf(Bug.LONGER to "less"), Task.Pair(Lying(y.b, 0.0, y.tip.y, y.tip.x), Lying(y.b, 0.0, y.h, y.tip.x + 3), false), "", "", emptyList(), 2) }
    var first by remember { mutableStateOf(true) }
    fun put(p: P) { y.now = null; val c = y.covers(p); val far = abs(p.y) < 0.8
        if (step == "other") { if (p.y < -0.8 && stage.let { abs(c - y.holds) <= maxOf(slack, 0.3 * y.holds) }) { val t = P(p.x, -y.h); y.tips += t; y.miss = null; step = "both"; sounds.good() } else { y.miss = p; note = if (p.y > 0) "above" else if (c > y.holds) "more" else "less"; sounds.thud() }; return }
        if (far) { y.miss = p; note = "less"; sounds.thud(); return }
        if (out && y.tips.isEmpty() && p.x in 0.0..y.b) { y.miss = p; note = "inside"; sounds.thud(); return }
        if (!y.new(p)) { y.miss = p; note = "alike"; sounds.thud(); return }
        val near = stage.estimated(Sense.AREA, c, y.holds); if (first) { first = false; stage.answered(q, if (near) "same" else if (c > y.holds) "more" else "less", near, guess = 0.25, stage = 2, turned = 0.0, look = lookAt(tri(y.b, y.tip.y, y.tip.x), sat.turn)) }
        if (near) { val t = P(p.x, if (p.y > 0) y.h else -y.h); y.tips += t; y.miss = null; note = if (same(c, y.holds, 0.02 * y.holds)) "spot" else "near"; sounds.good(); if (y.tips.size >= 3) step = "lit" } else { y.miss = p; note = if (c > y.holds) "more" else "less"; sounds.thud() } }
    val many = if (twice) "'twice' as much" else "just as 'much'"; val left = 3 - y.tips.size
    val say = when (step) { "draw" -> when (note) { "" -> if (twice) "On the same stick, pull out a triangle that covers 'twice' as much." else if (out) "Cover just as 'much', with a tip 'past the end' of the stick." else "Pull out another triangle on this stick that covers just as 'much'."; "more", "less" -> "That covers '$note'. " + if (y.nudge) "How 'far' from the stick does each tip stand?" else "Put the tip somewhere else."; "alike" -> "That one looks like one we have. Pull out a very 'different' one."; "inside" -> "Its tip stands over the stick. Try 'past the end' of it."
            else -> (if (note == "spot") "Yes, $many! " else "Near enough; the sand set it 'level'. ") + if (left == 1) "One more, very different." else "$left more, very different." }
        "lit" -> "Only the 'tips' are left now. How do they lie?"; "slide" -> if (y.slid == null) (if (seen == y.sides) "Yes, " else "Look: ") + (if (y.sides == 2) "two lines, 'level' with the stick" else "one line, 'level' with the stick") + ". Slide this tip far past the 'base'." else if (step == "slide" && done(y)) "Far past the base, long and thin, and still 'covers ${nice(y.holds)}'." else "Keep going, past the end of the 'base'. It 'covers ${nice(y.holds)}'."
        "other" -> when (note) { "above" -> "That is on the side we have. Where 'else' could a tip go?"; "more" -> "There it covers 'more'. A little nearer to the stick."; "less" -> "There it covers 'less'. A little further from the stick."; else -> "Every tip on this line works. Is there anywhere 'else' a tip could go?" }
        else -> "Two 'lines', one on each side of the stick. Any tip on them covers '${nice(y.holds)}'." }
    Place(say, SAND, high = 76, pad = { when (step) { "lit" -> Reach { for ((n, name) in listOf(1 to "On one line", 2 to "On two lines", 0 to "Just anywhere")) Pick(name) { seen = n; step = "slide"; if (n == y.sides) sounds.good() else sounds.pop() } }; "slide" -> Reach { Pick("Slide it on") { slide(y, y.b / 2) }; Go("Go on", done(y)) { step = if (y.sides == 2) "both" else "other"; note = ""; y.miss = null } }; "both" -> { Sum("${nice(y.b)} × ${nice(y.h)} ÷ 2 = '${nice(y.holds)}'"); Go("Go on", onClick = onDone) }; else -> {} } }) {
        TrayScene(stage.still, y, sat, step, twice) { p, trail, wide -> put(p)
            // A finger that wavers, or three misses in a row: show what to look at, not where to go.
            if (y.miss == null) { y.misses = 0; y.nudge = false } else { y.misses++; if (y.misses >= 3 || trail.size > 2 && stage.hand(trail, wide).most.let { it == Drag.STUCK || it == Drag.STILL }) y.nudge = true } } } }
/** The tip that is slid starts where the last one stood, and goes away from the middle. */
private fun slide(y: Tray, by: Double) { val s = y.slid ?: y.tips.last().let { P(it.x, if (it.y > 0) y.h else -y.h) }; var x = s.x + by * y.way; var n = 0; while (n++ < 200 && !y.seen(P(x, s.y)) && abs(x - s.x) > 0.1) x -= 0.1 * y.way; y.slid = if (by == 0.0) s else P(x, s.y) }
private fun done(y: Tray) = y.slid?.let { overhang(y.b, it.x) >= y.far } == true

private val pile = Path(); private val edge = Path()
@Composable
private fun BoxWithConstraintsScope.TrayScene(still: Boolean, y: Tray, sat: Sat, step: String, twice: Boolean, onTip: (P, Trail, Double) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val b = y.b
    // A posed stick; for sliding far, the tray is turned so that the line runs the long way of the phone.
    val need = listOf(P(-0.34 * b, 1.1 * y.h), P(1.34 * b, 1.1 * y.h), P(0.0, -1.12 * y.h), P(b, -1.12 * y.h)); val r = Rect(22 * d, 22 * d, w - 22 * d, h - 22 * d); val v = remember(w, h) { V.fit(need, r, sat.turn) }
    val room = 26 * d; fun inside(p: P) = v.at(p).let { it.x in room..w - room && it.y in room..h - room }
    remember(v, step) { y.seen = ::inside; if (step == "slide") { val at = (y.slid ?: y.tips.last()).y.let { if (it > 0) y.h else -y.h }; fun reach(way: Int): Double { var z = 0.0; while (z < 1.2 * b && inside(P(if (way > 0) b + z else -z, at))) z += 0.1; return z }; val up = reach(1); val back = reach(-1); y.way = if (up >= back) 1 else -1; y.far = min(0.6 * b, 0.85 * maxOf(up, back)) }; 0 }
    // A wooden tray, with a flower of white powder in each corner.
    val petals = remember(w, h) { Path().apply { for (c in listOf(Offset(48 * d, 48 * d), Offset(w - 48 * d, 48 * d), Offset(48 * d, h - 48 * d), Offset(w - 48 * d, h - 48 * d))) for (k in 0..7) { val a = k * Math.PI / 4; fun q(r: Float, by: Double): Offset { return c + Offset(kotlin.math.cos(a + by).toFloat(), sin(a + by).toFloat()) * (r * d) }; val e = q(24f, 0.0); val m = q(15f, 0.36); val n = q(15f, -0.36); val s = q(5f, 0.0); moveTo(s.x, s.y); quadraticTo(m.x, m.y, e.x, e.y); quadraticTo(n.x, n.y, s.x, s.y); close() } } }
    val grains = remember(w, h) { val g = Random(2); List(170) { Triple(Offset(g.nextFloat() * w, g.nextFloat() * h), (0.6f + g.nextFloat()) * d, g.nextBoolean()) } }
    val awake = rememberAwake(); var lit by remember { mutableFloatStateOf(0f) }; val t by rememberFrames(true, awake) { dt -> val go = step != "draw"; lit = if (go) (if (still) 1f else min(1f, lit + dt / 0.9f)) else 0f }; val grab = remember { doubleArrayOf(0.0, 0.0) }; val trail = remember { ArrayList<Triple<Long, Float, Float>>() }; val began = remember { longArrayOf(0) }
    Canvas(Modifier.fillMaxSize().testTag("sand").wakes(awake).semantics { contentDescription = "A stick ${nice(b)} long lies in the sand, with ${y.tips.size + if (twice) 0 else 1} triangles of powder on it." }.fingerFor(step, onDown = { p -> if (step == "slide") { if (y.slid == null) slide(y, 0.0); grab[0] = v.back(p).x; grab[1] = y.slid!!.x } else if (step == "draw" || step == "other") { y.miss = null; y.now = v.back(p); trail.clear(); began[0] = System.nanoTime() }; true },
        onMove = { p, _ -> if (step == "slide") { val x = grab[1] + v.back(p).x - grab[0]; val n = P(x, y.slid!!.y); if (inside(n)) { val was = done(y); y.slid = n; if (done(y) != was) { sounds.good(); buzz() } } } else if (step == "draw" || step == "other") { y.now = v.back(p); if (trail.size < 1500) trail += Triple((System.nanoTime() - began[0]) / 1_000_000, p.x / d, p.y / d) } }, onUp = { p, tapped -> if (step == "draw" || step == "other") { y.now = null; onTip(v.back(p), if (tapped) emptyList() else trail, (w / d).toDouble()) } })) {
        for ((c, k, dark) in grains) drawCircle(if (dark) Color(0xFF9C7440).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.5f), k, c)
        drawPath(petals, Color.White.copy(alpha = 0.32f)); drawPath(petals, Color.White.copy(alpha = 0.55f), style = Stroke(1.4f * d)); drawRoundRect(Color(0xFF6E4020), Offset(3 * d, 3 * d), Size(w - 6 * d, h - 6 * d), CornerRadius(14 * d), style = Stroke(9 * d)); drawRoundRect(Color(0xFFB9783F), Offset(3 * d, 3 * d), Size(w - 6 * d, h - 6 * d), CornerRadius(14 * d), style = Stroke(4 * d))
        fun powder(tip: P, c: Color, a: Float, line: Float = a) { pile.lay(v, listOf(P(0.0, 0.0), P(b, 0.0), tip)); drawPath(pile, c.copy(alpha = a)); drawPath(pile, c.copy(alpha = line), style = Stroke(2.2f * d, join = StrokeJoin.Round)) }
        val fade = 1 - ease(lit); if (fade > 0.02f || twice) powder(y.tip, powders[0], if (twice) 0.45f else 0.45f * fade, if (twice) 0.9f else fade); y.tips.forEachIndexed { i, p -> if (fade > 0.02f) powder(p, powders[(i + 1) % 5], 0.30f * fade, 0.85f * fade) }
        y.miss?.let { p -> pile.lay(v, listOf(P(0.0, 0.0), P(b, 0.0), p)); drawPath(pile, Color(0xFF5B4A3A).copy(alpha = 0.16f)); drawPath(pile, Color(0xFF5B4A3A), style = Stroke(1.8f * d, pathEffect = dashes.fine)) }
        y.now?.let { p -> powder(p, powders[(y.tips.size + 1) % 5], 0.42f, 0.95f); drawCircle(Color.White, 8 * d, v.at(p)); drawCircle(powders[(y.tips.size + 1) % 5], 5.5f * d, v.at(p)) }
        if (y.nudge && step == "draw") { fun off(p: P) { val f = P(p.x, 0.0); if (overhang(b, p.x) > 0) drawLine(Hue.ink.copy(alpha = 0.6f), v.at(if (p.x > b) b else 0.0, 0.0), v.at(f), 1.8f * d, pathEffect = dashes.fine); squareOn(v, p, f, P(if (p.x > b / 2) -1.0 else 1.0, 0.0), d, dashes) }
            off(y.tip); (y.now ?: y.miss)?.let(::off); y.miss?.let { drawCircle(Color(0xFF5B4A3A), 4.5f * d, v.at(it)) } }
        val all = y.tips + if (twice) emptyList() else listOf(y.tip)
        if (step != "draw" && step != "lit") { for (side in if (step == "both" || y.sides == 2) listOf(1, -1) else listOf(if ((y.slid ?: y.tips.last()).y > 0) 1 else -1)) { val p = v.at(-3 * b, side * y.h); val q = v.at(4 * b, side * y.h); drawLine(Color.White.copy(alpha = 0.9f), p, q, 4 * d); drawLine(Hue.up, p, q, 2 * d, pathEffect = dashes.long) } }
        for ((i, p) in all.withIndex()) if (step != "draw") { val c = v.at(p); drawCircle(Color.White.copy(alpha = 0.45f * ease(lit)), (11 + 2 * sin(t * 2.4f + i)) * d, c); drawCircle(powders[if (i == y.tips.size) 0 else (i + 1) % 5], 6 * d, c) } else if (fade > 0) drawCircle(powders[if (i == y.tips.size) 0 else (i + 1) % 5], 4 * d, v.at(p))
        if (step == "slide" || step == "other") y.slid?.let { p -> powder(p, powders[1], if (step == "slide") 0.42f else 0.2f, 0.95f); if (step == "slide") { val f = P(p.x, 0.0); if (overhang(b, p.x) > 0) drawLine(Hue.ink.copy(alpha = 0.6f), v.at(if (p.x > b) b else 0.0, 0.0), v.at(f), 1.8f * d, pathEffect = dashes.fine); squareOn(v, p, f, P(if (p.x > b / 2) -1.0 else 1.0, 0.0), d, dashes) } }
        if (step == "slide") { val p = y.slid ?: y.tips.last().let { P(it.x, if (it.y > 0) y.h else -y.h) }; val way = (v.at(1.0, 0.0) - v.at(0.0, 0.0)).let { it / it.getDistance() }; grip(v.at(p), way, d, Hue.up, 0.5f + 0.5f * sin(t * 3)) }
        // The stick that everything stands on.
        val p = v.at(0.0, 0.0); val q = v.at(b, 0.0); drawLine(Color(0x55000000), p + Offset(1.5f * d, 3.5f * d), q + Offset(1.5f * d, 3.5f * d), 8 * d, StrokeCap.Round); drawLine(Hue.along, p, q, 8 * d, StrokeCap.Round); drawLine(Hue.alongLight, p + Offset(-0.6f * d, -1.4f * d), q + Offset(-0.6f * d, -1.4f * d), 2 * d, StrokeCap.Round)
        // A pinch of powder waits on the stick, until something is pulled out of it.
        if (step == "draw" && y.now == null && y.tips.isEmpty() && !y.nudge) { val m = mix(p, q, 0.5f); val c = powders[1]; drawCircle(c.copy(alpha = 0.18f + 0.10f * sin(t * 3)), (19 + 3 * sin(t * 3)) * d, m); drawCircle(Color.White, 12 * d, m); drawCircle(c, 8.5f * d, m) }
        if (step == "slide" || step == "both") { val off = if (step == "both") 0f else if (y.slid?.let { it.y < 0 } == true) -20 * d else 20 * d; val n = v.at(0.0, -1.0) - v.at(0.0, 0.0); if (step == "slide") label(set, nice(b), mix(p, q, 0.5f) + n / n.getDistance() * off, d, Hue.along) } }
    // The same with taps, by name: somewhere on each side of the stick.
    if (step == "draw" || step == "other") for ((x, up) in listOf(-0.3 to 1.0, 0.5 to 1.0, 1.0 to 1.0, 1.3 to 1.0, 0.5 to 0.4, 0.5 to -1.0, 1.0 to -1.0, 0.0 to -0.4)) P(x * b, up * y.h).let { p -> if (inside(p)) QuietSpot("Tip ${if (p.x < 0) "−" else ""}${tenth(abs(p.x))} along and ${tenth(abs(p.y))} ${if (p.y > 0) "above" else "below"}", v.at(p)) { onTip(p, emptyList(), 1.0) } }
}
