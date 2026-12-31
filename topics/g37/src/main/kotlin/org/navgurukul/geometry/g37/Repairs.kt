package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Seven wrong rules, and for each one thing to do with a finger after which it cannot be believed any more. Then a fresh question that this rule gets wrong.

@Composable internal fun Repair37(stage: Stage, bug: String) { var round by remember { mutableIntStateOf(0) }; val ask: () -> Unit = { round = 1 }
    if (round == 0) when (bug) { Bug.LOOKS -> OnlyLooks(stage, ask); Bug.SEEN -> LiftOff(stage, ask); Bug.SELF -> TwoLeaning(stage, ask); Bug.REASON -> SameCorners(stage, ask); Bug.REVERSE -> TurnRound(stage, ask); Bug.EVERY -> SpareSet(stage, Model.POSTS, listOf("AB = DC", "AC = DB", "∠ABC = ∠DCB"), "∠BAC = ∠CDB") { ask() }; else -> UnderCloth(stage, ask) }
    else key(round) { val q = remember { Make.forBug(stage.rng, { stage.pose() }, bug) }; Question(stage, q) { ok -> if (ok || round > 1) stage.done(keep(bug)) else round++ } } }
private fun keep(bug: String) = when (bug) { Bug.LOOKS -> Keepsake("Looking right is not a reason. Ask: who told me?", "∠BAC = ∠DAC ⇏ CB = CD", "I pulled a corner along its line: the stone stayed true, and CB and CD did not stay equal.")
    Bug.SEEN -> Keepsake("What two triangles share is certain without being told.", "AC = AC", "I slid two triangles apart, and both kept the side they share."); Bug.SELF -> Keepsake("Two claims that hold only each other fall together.", "P ⇒ Q ⇒ P", "I cut the threads of two planks that leaned on each other.")
    Bug.REASON -> Keepsake("A step needs the right reason, not just a true ending. Equal corners do not fix the size.", "AAA ⇏ ≅", "I made a triangle bigger, and its corners never changed."); Bug.REVERSE -> Keepsake("A reason goes one way. To show parallel, start from equal corners.", "∠BAM = ∠CDM ⇒ AB ∥ CD", "I turned the bracket round so that it started from what I had.")
    Bug.EVERY -> Keepsake("Sometimes a stone can go, because the rest find a second way.", "SSS or SAS", "I took stones away one by one and saw what still stood."); else -> Keepsake("What was shown once is true for every figure with the same stones. No need to measure again.", "AB = AD, ∠BAC = ∠DAC ⇒ CB = CD", "I cut a tape for a side I could not see.") }

/** Pull D along its own line. The stone stays true all the way, and the two sides part. */
@Composable private fun OnlyLooks(stage: Stage, end: () -> Unit) { val c = remember { Cast.of(Model.KITE, stage.pose(), stage.rng, plain = true) }; val m = c.model; val d = px(); val names = rememberNames(); val corner = m.id("∠BAC = ∠DAC"); val top = m.id("CB = CD"); /* CB stands nearly square on AB, so that CD grows whichever way D is pulled. */ val even = remember { val x = 6.3 + 0.5 * stage.rng.nextDouble(); val y = 3.3 + 0.4 * stage.rng.nextDouble(); c.at(listOf(P(0, 0), P(x, y), P(8, 0), P(x, -y))) }; val a = even[0]; val b = even[1]; val e = even[2]; var p by remember { mutableStateOf(even[3]) }; var far by remember { mutableStateOf(false) }; val ps = listOf(a, b, e, p); val x = e far b; val y = e far p; val apart = abs(x - y) / max(x, y) > 0.2; if (apart) far = true
    Place(if (far) "The corners at A are still equal, and CB and CD are not. That it 'looked' right was only luck." else "Only '∠BAC = ∠DAC' is given, but CB and CD look equal too. Pull D along its line.", Air.PAINT, high = 126, pad = { TwoBars(c, top, ps, Air.PAINT, 8.0); Go("I see", enabled = far) { end() } }) { val size = constraints.box(); val u = (even[3] - a).unit; val l = (e - a).len; val plot = remember(size) { Plot.fit(Span.of(even + listOf(a + u * (0.25 * l), a + u * (1.25 * l))), size, 34 * d) }
        fun to(q: P) { p = Pull.slide(a, e, b, q) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Kite A B C D. D can slide on a line from A."; shows(Seen("ray", ps) { o -> plot.at(o as P) }) }.fingerFor(0, onDown = { to(plot.back(it)); true }, onMove = { o, _ -> to(plot.back(o)) }, onUp = { o, _ -> to(plot.back(o)) })) { plot.ink.clear(); drawRoundRect(Color(0xFFFFF9E8), Offset(8 * d, 0f), Size(size.width - 16 * d, size.height - 4 * d), CornerRadius(12 * d)); drawLine(Color(0xFFB0651B), plot.at(a), plot.at(a + u * (1.25 * l)), 2 * d, StrokeCap.Round, RAY)
            figureOn(plot, names, Drawn2(c, ps), listOf(corner), bad = if (apart) c.facts[top].parts() else emptyList(), grips = "D", paper = Color(0xFFFFF9E8), fill = Color(0x59E88F2A)) }
        QuietSpot("Corner D, slide it on", plot.at(p)) { to(a + u * (if (p far a < 0.8 * l) 1.15 * l else 0.4 * l)) } } }

private val RAY = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))

/** One triangle comes off the other, and both have kept the side between them. */
@Composable private fun LiftOff(stage: Stage, end: () -> Unit) { val c = remember { Cast.of(Model.KITE, stage.pose(), stage.rng) }; val d = px(); val names = rememberNames(); val n = c.names; val (a, b, e, g) = c.even; val out = remember { ((g - a) - (e - a).unit * ((g - a) dot (e - a).unit)).unit }; var off by remember { mutableFloatStateOf(0f) }; val run = rememberRun(stage.still); val now = if (run.v > 0f) max(off, run.v * 4f) else off; val apart = now > 2.4f; val s = "${n[0]}${n[2]}"
    Place(if (apart) "Both triangles kept '$s'. It is one and the same side, so '$s = $s' is certain, and nobody has to tell you." else "Dev says: \"'$s = $s' is not on my list, so I can't use it.\" Slide one triangle off the other.", Air.CLAY, high = 74, pad = { if (apart) Go("I see") { end() } else Soft("Slide it off", Air.CLAY) { run.go(1100) } }) { val size = constraints.box(); val plot = remember(size) { Plot.fit(Span.of(c.even + listOf(a, e, g).map { it + out * 4.0 }), size, 34 * d) }; val mv = out * now.toDouble()
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two triangles, ${n[0]}${n[1]}${n[2]} and ${n[0]}${n[3]}${n[2]}" + if (apart) ", apart. Each has a side $s." else ", side by side."; shows(Seen("lift", c) { o -> plot.at(o as P) }) }.fingerFor(0, onDown = { true }, onMove = { _, by -> val v = plot.back(by) - plot.back(Offset.Zero); off = (off + (v dot out).toFloat()).coerceIn(0f, 4f) })) { plot.ink.clear(); drawRoundRect(Color(0xFFFFF7EE), Offset(8 * d, 0f), Size(size.width - 16 * d, size.height - 4 * d), CornerRadius(12 * d))
            fun tri(x: List<P>, fill: Color) { area(plot, x.map { it + P(0.08, -0.12) }, Color(0x26000000)); area(plot, x, fill); if (now > 0.3f) glow(plot, x[0], x[2], Hue.gold); for (i in 0..2) side(plot, x[i], x[(i + 1) % 3]); x.forEach { dot(plot, it) } }
            tri(listOf(a, b, e), Color(0xFFF6B99A)); tri(listOf(a, g, e).map { it + mv }, Color(0xFFBFD8F2)); if (apart) for (p in listOf(a, e)) drawLine(Color(0xFF7A1050), plot.at(p), plot.at(p + mv), 2 * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * d, 6 * d)))
            names(plot, names, listOf(name("${n[0]}", a), name("${n[1]}", b), name("${n[2]}", e), name("${n[3]}", g + mv)) + (if (now > 0.9f) listOf(name("${n[0]}", a + mv, key = "a2"), name("${n[2]}", e + mv, key = "c2")) else emptyList()), Color(0xFFFFF7EE)) } } }

/** Two planks, each held by the other. Threads hold them until they are cut. */
@Composable private fun TwoLeaning(stage: Stage, end: () -> Unit) { val sounds = LocalSounds.current; val names = rememberNames(); val d = px(); var cut by remember { mutableStateOf(emptySet<Int>()) }; val fall = rememberRun(stage.still); val down = cut.size == 2 && !fall.busy
    fun snip(i: Int) { if (i in cut) return; cut = cut + i; sounds.pop(); if (cut.size == 2) fall.go(900) { sounds.thud() } }
    Place(when { down -> "Down they come, both together. 'Each' one said: the other holds me."; cut.size == 1 -> "Still up: but is it the planks, or the last thread? Cut that one too."; else -> "Each plank is held up by the other one. Will they stay up without the threads? Tap one to cut it." }, Air.BRIDGE, high = 74, pad = { Go("I see", enabled = down) { end() } }) { val size = constraints.box(); val v = fall.v; val floor = size.height - 26 * d; val y0 = size.height * 0.36f; val y1 = size.height * 0.62f; val drop = v * v
        val xs = listOf(size.width * 0.24f, size.width * 0.76f); val a = Rect(Offset(size.width * 0.14f, mix(y0, floor - 102 * d, drop)), Size(size.width * 0.72f, 42 * d)); val b = Rect(Offset(size.width * 0.14f, mix(y1, floor - 60 * d, drop)), Size(size.width * 0.72f, 42 * d)); val spots = xs.map { Offset(it, y0 * 0.55f) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two planks. One says C B equals C D, because the triangles match. The other says the triangles match, because C B equals C D."; shows(Seen("cut${cut.size}", cut) { o -> spots[o as Int] }) }.fingerFor(0, onDown = { true }, onUp = { o, _ -> spots.indices.minBy { (spots[it] - o).getDistance() }.takeIf { abs(o.x - spots[it].x) < 34 * d && o.y < y0 }?.let(::snip) })) {
            drawRect(Color(0xFF6B7FA6), Offset(0f, floor), Size(size.width, 26 * d)); for ((i, x) in xs.withIndex()) if (i !in cut) { drawLine(Color(0xFF16233C), Offset(x, 0f), Offset(x, a.top), 2.4f * d); val c = spots[i]; drawCircle(Color.White, 19 * d, c); drawCircle(Color(0xFF16233C), 19 * d, c, style = Stroke(2 * d)); scissors(c, 10 * d) } else { drawLine(Color(0xFF16233C), Offset(x, 0f), Offset(x - 4 * d, y0 * 0.45f), 2.4f * d); if (!down && cut.size < 2) drawLine(Color(0xFF16233C), Offset(x + 3 * d, a.top - 26 * d), Offset(x, a.top), 2.4f * d) }
            // A post up from the lower to the upper on the left; on the right the upper one's arm goes under the lower.
            post(Offset(size.width * 0.3f, b.top), Offset(size.width * 0.3f, a.bottom)); val rx = size.width * 0.93f; post(Offset(rx, b.bottom + 15 * d), Offset(rx, a.center.y), 11f); post(Offset(rx, a.center.y), Offset(a.right - 6 * d, a.center.y), 11f); post(Offset(rx, b.bottom + 12 * d), Offset(size.width * 0.6f, b.bottom + 12 * d), 11f); post(Offset(size.width * 0.62f, b.bottom + 14 * d), Offset(size.width * 0.62f, b.bottom), 11f)
            plank(names.set, a, "CB = CD"); plank(names.set, b, "△ABC ≅ △ADC"); dust(Offset(size.width / 2, floor), if (v < 1f && v > 0.8f) (v - 0.8f) * 5 else 0f) }
        for (i in 0..1) if (i !in cut) QuietSpot("${if (i == 0) "Left" else "Right"} thread, cut it", spots[i]) { snip(i) } } }
private fun DrawScope.scissors(c: Offset, r: Float) { val w = 2.2.dp.toPx(); val k = Color(0xFF16233C); drawLine(k, c + Offset(-r, -r * 0.6f), c + Offset(r * 0.6f, r * 0.5f), w, StrokeCap.Round); drawLine(k, c + Offset(-r, r * 0.6f), c + Offset(r * 0.6f, -r * 0.5f), w, StrokeCap.Round); drawCircle(k, r * 0.34f, c + Offset(r * 0.8f, r * 0.72f), style = Stroke(w)); drawCircle(k, r * 0.34f, c + Offset(r * 0.8f, -r * 0.72f), style = Stroke(w)) }

/** The second triangle grows. Its corners stay as they were, and the plank slides off. */
@Composable private fun SameCorners(stage: Stage, end: () -> Unit) { val d = px(); val names = rememberNames(); val sounds = LocalSounds.current; val run = rememberRun(stage.still); var k by remember { mutableFloatStateOf(1f) }; val over = run.v > 0f
    val (p, sizes) = remember { val (x, y) = listOf(50.0 to 60.0, 40.0 to 75.0, 65.0 to 45.0).random(stage.rng); val base = 3.0; val ax = kotlin.math.tan(x * Math.PI / 180); val ay = kotlin.math.tan(y * Math.PI / 180); val h = base * ax * ay / (ax + ay); val t = P(h / ax, h); val raw = listOf(P(0, 0), P(base, 0.0), t); raw.map(stage.pose().copy(small = 0.0).posing(raw, stage.rng)) to listOf(x, y, 180 - x - y) }
    fun grow(x: Float) { if (over) return; k = x.coerceIn(1f, 1.75f); if (k > 1.32f) { sounds.thud(); run.go(900) } }
    Place(if (over) "Every corner still matches, yet the triangles are not the same. Equal corners fix the 'shape', not the 'size'." else "Dev says: \"All three corners match, so the triangles match.\" Pull a purple corner outwards.", Air.PAINT, high = 74, pad = { Go("I see", enabled = over && !run.busy) { end() } }) { val size = constraints.box(); val o = org.navgurukul.geometry.core.geo.centroid(p); val wide = p.maxOf { it.x } - p.minOf { it.x }; val tall = p.maxOf { it.y } - p.minOf { it.y }; val room = Size(size.width, size.height - 84 * d); val beside = P(wide * 1.45 + 0.5, 0.0); val below = P(0.0, -(tall * 1.45 + 0.5))
        /** Next to each other or one under the other, whichever lets them be larger. */
        fun big(by: P): Float { val all = p + p.map { o + by + (it - o) * 1.75 }; return minOf(room.width / (all.maxOf { it.x } - all.minOf { it.x }).toFloat(), room.height / (all.maxOf { it.y } - all.minOf { it.y }).toFloat()) }
        val shift = if (big(beside) > big(below)) beside else below; val q = p.map { o + shift + (it - o) * k.toDouble() }; val most = p.map { o + shift + (it - o) * 1.75 }; val plot = remember(size) { Plot.fit(Span.of(p + most), room, 26 * d) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two triangles with corners of ${sizes.joinToString(", ") { "${it.toInt()}°" }} each" + if (k > 1.02f) ", one bigger than the other" else ""; shows(Seen("grow", q) { x -> plot.at(x as P) }) }.fingerFor(0, onDown = { true }, onMove = { at, by -> val m = plot.at(o + shift); grow(k * ((at - m).getDistance() / (at - by - m).getDistance().coerceAtLeast(20f)).coerceIn(0.9f, 1.1f)) })) { plot.ink.clear()
            for ((i, t) in listOf(p, q).withIndex()) { area(plot, t, if (i == 0) Color(0x66FFFFFF) else Color(0x73B79CE8)); for (j in 0..2) corner(plot, t[(j + 1) % 3], t[j], t[(j + 2) % 3], arcs = j + 1); for (j in 0..2) side(plot, t[j], t[(j + 1) % 3]); for (j in 0..2) dot(plot, t[j], if (i == 1) Color(0xFF7A3CC4) else Ella.ink, grip = i == 1) }
            names(plot, names, listOf(p, q).flatMapIndexed { i, t -> (0..2).map { j -> inCorner("${sizes[j].toInt()}°", t[(j + 1) % 3], t[j], t[(j + 2) % 3], key = "$i$j", size = 15f) } }, Color(0xFFF9C75F))
            val y = size.height - 74 * d + (if (over) 26 * d * run.v else 0f); val box = Rect(Offset(size.width / 2 - 120 * d + (if (over) 34 * d * run.v else 0f), y), Size(240 * d, 34 * d)); val s = Offset(size.width / 2, size.height - 26 * d); if (!over) for (i in -1..1) socket(s + Offset(i * 60 * d, 0f), Need.CORNER, true) else for (i in -1..1) socket(s + Offset(i * 60 * d - 30 * d * run.v, 0f), Need.CORNER, true); plank(names.set, box, "the triangles match", if (over) 9f * run.v else 0f) }
        QuietSpot("Corner of the second triangle, make it bigger", plot.at(q[2])) { grow(1.5f) } } }

/** The bracket starts from the wrong end. Turn it, and the stone you have fits. */
@Composable private fun TurnRound(stage: Stage, end: () -> Unit) { val c = remember { Cast.of(Model.BOW, stage.pose(), stage.rng) }; val m = c.model; val d = px(); val names = rememberNames(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val turn = rememberRun(stage.still); var turned by remember { mutableStateOf(false) }; var up by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var tip by remember { mutableStateOf(Offset.Zero) }; var tried by remember { mutableStateOf(false) }; val have = m.id("∠BAM = ∠CDM"); val want = m.id("AB ∥ CD"); val lines = c.said[want]; val eq = c.said[have]
    fun flip() { if (up || turn.busy) return; turn.go(700, to = if (turned) 0f else 1f) { }; turned = !turned; sounds.pop() }
    fun put() { if (turned) { up = true; sounds.thud(); buzz() } else { tried = true; sounds.note(240.0) } }
    Place(when { up -> "Now it starts from what you have, equal corners, and ends in what you want: 'parallel'."; turned -> "Its socket takes a corner now. Pull the stone up into it."; tried -> "This socket asks for 'parallel' lines, and that is what you want to show. Tap the bracket to turn it round."; else -> "You want '$lines', and you have '$eq'. Pull the stone up into the bracket." }, Air.STAIRS, high = 74, pad = { Go("I see", enabled = up) { end() } }) { val size = constraints.box(); val card = Rect(10 * d, 2 * d, size.width - 10 * d, size.height * 0.4f); val plot = remember(size) { Plot.fit(c.even, card.size, 30 * d).let { Plot(it.rect.translate(card.topLeft), it.bounds) } }; val f = remember { Drawn2(c, c.even) }
        val top = Rect(Offset(size.width / 2 - 110 * d, card.bottom + 16 * d), Size(220 * d, 40 * d)); val mid = Offset(size.width / 2, top.bottom + (size.height - 58 * d - top.bottom) * 0.46f); val home = Rect(Offset(size.width / 2 - 92 * d, size.height - 56 * d), Size(184 * d, 48 * d)); val seat = Rect(Offset(size.width / 2 - 92 * d, mid.y + 38 * d), home.size); val at = if (up) seat else if (held) home.translate(tip - home.center) else home
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A plank says ${c.facts[want].spoken()}. Under it a bracket goes from ${if (turned) "equal corners to parallel lines" else "parallel lines to equal corners"}. A stone says ${c.facts[have].spoken()}."; shows(Seen("turn$turned$up", c) { o -> if (o == "stone") home.center else mid }) }
            .fingerFor(turned, onDown = { o -> held = !up && home.inflate(6 * d).contains(o); tip = o; true }, onMove = { o, _ -> tip = o }, onUp = { o, tapped -> val h = held; held = false; if (h && (tapped || (o - mid).getDistance() < 90 * d)) put() else if (!h && tapped && (o - mid).getDistance() < 60 * d) flip() })) { plot.ink.clear(); drawRoundRect(Color(0xFFFFFBEF), card.topLeft, card.size, CornerRadius(10 * d)); figureOn(plot, names, f, if (up) listOf(have, want) else listOf(have), if (up) emptyList() else c.facts[want].parts(), paper = Color(0xFFFFFBEF), fill = Color(0x5558B07C))
            if (up) post(Offset(mid.x, mid.y - 30 * d), Offset(mid.x, top.bottom)); plank(names.set, top, lines); val v = turn.v; drawRoundRect(Hue.shade, mid - Offset(66 * d, 28 * d), Size(134 * d, 64 * d), CornerRadius(12 * d)); drawRoundRect(Hue.iron, mid - Offset(66 * d, 32 * d), Size(132 * d, 64 * d), CornerRadius(12 * d)); drawRoundRect(Hue.gold, mid - Offset(66 * d, 32 * d), Size(132 * d, 64 * d), CornerRadius(12 * d), style = Stroke(2.4f * d))
            // It always reads upwards, from what one has to what one gets. Turning it round makes the two change places.
            val x = mid.x + 40 * d; drawLine(Hue.gold, Offset(x, mid.y + 18 * d), Offset(x, mid.y - 16 * d), 4 * d, StrokeCap.Round); drawLine(Hue.gold, Offset(x, mid.y - 18 * d), Offset(x - 8 * d, mid.y - 8 * d), 4 * d, StrokeCap.Round); drawLine(Hue.gold, Offset(x, mid.y - 18 * d), Offset(x + 8 * d, mid.y - 8 * d), 4 * d, StrokeCap.Round); val t = v * Math.PI.toFloat(); val by = Offset(kotlin.math.sin(t) * 26 * d, kotlin.math.cos(t) * 15 * d); val hub = mid - Offset(18 * d, 0f); sign(Need.CORNER, hub - by, 9 * d, Color.White); sign(Need.LINES, hub + by, 9 * d, Color.White); stone(names.set, at, eq, lit = held, size = 19f) }
        if (!up) { QuietSpot("Bracket, turn it round", mid) { flip() }; QuietSpot("Stone $eq, put it in the bracket", home.center) { put() } } } }

/** A side under a cloth. Cut the tape before you see it. */
@Composable private fun UnderCloth(stage: Stage, end: () -> Unit) { val long = remember { 5 + stage.rng.nextInt(4) }; val even = remember { val y = long * 0.5; val l = long * 1.2; val x = l - sqrt(long * long - y * y); listOf(P(0, 0), P(x, y), P(l, 0.0), P(x, -y)) }; val c = remember { Cast(Model.KITE, "ABCD", stage.pose().posing(even, stage.rng)) }; val ps = remember { c.at(even) }; val d = px(); val names = rememberNames(); val sounds = LocalSounds.current
    var cut by remember { mutableIntStateOf(3) }; var moved by remember { mutableStateOf(false) }; var part by remember { mutableFloatStateOf(0f) }; var done by remember { mutableStateOf(false) }; val lift = rememberRun(stage.still); val m = c.model; val given = listOf(m.id("AB = AD"), m.id("∠BAC = ∠DAC")); val right = cut == long
    fun set(n: Int) { if (!done) { cut = n.coerceIn(1, 11); moved = true } }
    Place(if (done && !lift.busy) (if (right) "It fits, and you never measured it. The same two stones, so CB and CD are equal 'here too'." else "CD is $long cm, just like CB. The two stones already told you: CB and CD are equal 'here too'.") else if (done) "The cloth comes off." else "The same two stones, on a new kite: CB is $long cm, and CD is hidden. Pull out as much tape as CD needs.", Air.CAMP, high = 74, pad = { if (done) Go("I see", enabled = !lift.busy) { end() } else Reach { Soft("−", Air.CAMP, says = "Shorter tape") { set(cut - 1) }; Go("Cut the tape", enabled = moved) { done = true; sounds.pop(); lift.go(1200) { if (right) sounds.good() } }; Soft("+", Air.CAMP, says = "Longer tape") { set(cut + 1) } } }) { val size = constraints.box()
        val room = Size(size.width, size.height - 74 * d); val plot = remember(size) { Plot.fit(Span.of(ps), room, 34 * d) }; val f = remember { Drawn2(c, ps) }; val unit = (size.width - 74 * d) / 11; val y = size.height - 30 * d; val end0 = 50 * d + cut * unit; val v = lift.v; val cloth = remember { Path() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A kite. Marked: A B equals A D, and the corners at A are equal. C B is $long centimetres. " + (if (done) "C D is $long centimetres." else "C D is covered.") + " The tape is $cut centimetres long."; shows(Seen("tape$done", long) { o -> Offset(50 * d + (o as Int) * unit, y) }) }
            .fingerFor(done, onDown = { o -> part = 0f; !done && o.y > y - 34 * d }, onMove = { o, _ -> set(((o.x - 50 * d) / unit).roundToInt()) }, onUp = { o, _ -> set(((o.x - 50 * d) / unit).roundToInt()) })) { plot.ink.clear()
            drawRoundRect(Color(0xFFF6FFFA), Offset(8 * d, 0f), Size(size.width - 16 * d, room.height), CornerRadius(12 * d)); figureOn(plot, names, f, given, paper = Color(0xFFF6FFFA), fill = Color(0x596FCF97)); val s = plot.at(ps[1]); val e = plot.at(ps[2]); val g = plot.at(ps[3])
            names(plot, names, listOf(org.navgurukul.geometry.kit.geo.onSide("$long cm", ps[1], ps[2], ps[0], size = 18f, key = "cb")) + (if (v == 1f) listOf(org.navgurukul.geometry.kit.geo.onSide("$long cm", ps[3], ps[2], ps[0], size = 18f, key = "cd")) else emptyList()), Color(0xFFF6FFFA))
            if (done && v > 0.4f) { val u = (g - e) / (g - e).getDistance(); val one = (g - e).getDistance() / long; tape(e, e + u * (one * cut), cut) }
            if (v < 1f) { val u = (g - e) / (g - e).getDistance(); val n = Offset(-u.y, u.x) * (30 * d); val by = Offset(0f, -size.height * 1.1f * v); val a0 = e + u * (15 * d) + by; val a1 = g + u * (16 * d) + by; clipRect(8 * d, 0f, size.width - 8 * d, room.height) { cloth.rewind(); cloth.moveTo((a0 + n).x, (a0 + n).y); cloth.lineTo((a1 + n).x, (a1 + n).y); cloth.lineTo((a1 - n).x, (a1 - n).y); cloth.lineTo((a0 - n).x, (a0 - n).y); cloth.close(); drawPath(cloth, Color(0xFFD0533A)); drawPath(cloth, Color(0xFF8F2F1D), style = Stroke(2 * d)); for (k in 1..5) { val p = mix(a0, a1, k / 6f); drawLine(Color(0x55FFFFFF), p + n * 0.78f, p - n * 0.78f, 3 * d, StrokeCap.Round) } } }
            if (!done) { tape(Offset(50 * d, y), Offset(end0, y), cut); drawCircle(Color(0xFF274C40), 22 * d, Offset(30 * d, y)); drawCircle(Color(0xFFFFD25E), 13 * d, Offset(30 * d, y)); drawCircle(Color(0xFF7A3CC4), 11 * d, Offset(end0, y)); drawCircle(Color.White, 4 * d, Offset(end0, y)); write(names.set, "$cut cm", Offset((end0).coerceIn(60 * d, size.width - 40 * d), y - 25 * d), 80 * d, 17f, Air.CAMP.ink) } } } }
private fun DrawScope.tape(a: Offset, b: Offset, n: Int) { val d = 1.dp.toPx(); drawLine(Color(0xFF8A6A00), a, b, 13 * d); drawLine(Color(0xFFFFD84F), a, b, 11 * d); val u = (b - a) / (b - a).getDistance().coerceAtLeast(1f); val h = Offset(-u.y, u.x); for (i in 0..n) { val p = mix(a, b, i / n.toFloat()); drawLine(Color(0xFF4A3A00), p - h * (5.5f * d), p, 1.5f * d) } }
