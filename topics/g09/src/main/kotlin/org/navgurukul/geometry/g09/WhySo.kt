package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// "Nobody beats a straight line." Why any two sides together beat the third, why that gives both ends, and why the longer side faces the wider corner.

private fun DrawScope.dotted(u: Float) { var y = 12 * u; while (y < size.height) { var x = 14 * u; while (x < size.width) { drawCircle(Color(0x33557A94), 1.1f * u, Offset(x, y)); x += 24 * u }; y += 24 * u } }
@Composable private fun Slot(text: String, on: Boolean) = Box(Modifier.widthIn(min = 58.dp).background(if (text.isEmpty()) Color(0x66FFFFFF) else Color.White, RoundedCornerShape(12.dp)).border(if (on) 2.5.dp else 1.dp, if (on) org.navgurukul.geometry.kit.Ella.purple else Color(0x33000000), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 7.dp), Alignment.Center) { Geo(text.ifEmpty { " " }, style = display(20.sp, Hue.ink)) }

private enum class Why { UNROLL, WALK, TILES, NUMBERS, FOLD, LAST }
@Composable internal fun WhyWay(stage: Stage) { val proof = stage.depth >= 4; var step by remember { mutableStateOf(if (proof) Why.UNROLL else Why.WALK) }; val last = remember { if (proof) Make.widest(stage.rng, false, false, true) else Make.third(stage.rng, Third.Ask.ENDS, words = true, world = stage.world) }
    when (step) { Why.UNROLL -> UnrollProof(stage) { step = Why.FOLD }; Why.WALK -> Walk(stage) { step = Why.TILES }; Why.TILES -> Tiles(stage) { step = Why.NUMBERS }; Why.NUMBERS -> Numbered(stage) { step = Why.LAST }; Why.FOLD -> FoldProof(stage) { step = Why.LAST }; Why.LAST -> AskView(stage, last, "Done") { stage.done(if (proof) Keep.crownWhy else Keep.why) } } }

/** From A to B through C, against the straight way. C goes where the finger puts it. */
@Composable private fun Walk(stage: Stage, onDone: () -> Unit) { var c by remember { mutableStateOf(P(3.4, 5.2)) }; var tried by remember { mutableIntStateOf(0) }; val a = P(0.0, 0.0); val b = P(10.0, 0.0); val over = (a far c) + (c far b) - 10.0; /** How much longer the way was when C was last let go, and whether that was less than before. */ var last by remember { mutableStateOf(over) }; var closer by remember { mutableStateOf(false) }; val on = over < 0.004; var once by remember { mutableStateOf(false) }; val set = rememberGeo(); val sounds = LocalSounds.current; var held by remember { mutableStateOf(false) }
    Place(if (on) "Only 'on' the line are both ways the same. But that is no triangle." else if (once) "Anywhere else, the way through C is 'longer'. Straight is shortest." else if (tried > 0 && closer) "Closer! Can the way through C ever be 'as short' as the straight way?" else if (tried > 0) "That way is even 'longer'. Where must C go to make it short?" else "Drag C. Make the way through it from A to B as 'short' as you can.", Hue.sheet, high = pad(), pad = { Bar { Tab("Put C on the line", enabled = !on) { c = P(4.0, 0.0); once = true; sounds.pop() }; if (once) Go("Write it down", onClick = onDone) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val k = (w - 80 * d) / 10; val o = Offset(40 * d, h - 150 * d); fun px(p: P) = Offset(o.x + (p.x * k).toFloat(), o.y - (p.y * k).toFloat())
        val top = (o.y - 26 * d) / k
        fun put(p: Offset) { var q = P(((p.x - o.x) / k).toDouble().coerceIn(-0.6, 10.6), ((o.y - p.y) / k).toDouble().coerceIn(-1.4, top.toDouble())); if (abs(q.y) < 0.22 && q.x in 0.4..9.6) q = P(q.x, 0.0); val was = on; c = q; if ((a far q) + (q far b) - 10.0 < 0.004) once = true; if (!was && q.y == 0.0) sounds.pop() }
        Canvas(Modifier.fillMaxSize().testTag("walk").semantics { contentDescription = "Points A and B, and C. Through C the way is ${num((a far c) + (c far b))}, straight it is 10." }.finger(onDown = { held = true; put(it); true }, onMove = { p, _ -> put(p) }, onUp = { _, _ -> held = false; closer = over < last - 1e-3; last = over; tried++ })) { val u = density; dotted(u); val pa = px(a); val pb = px(b); val pc = px(c); drawLine(Hue.tealDeep, pa, pb, 6 * u, StrokeCap.Round); drawLine(Hue.tomatoDeep, pa, pc, 5 * u, StrokeCap.Round, dots(2 * u, 9 * u)); drawLine(Hue.brassDeep, pc, pb, 5 * u, StrokeCap.Round, dots(2 * u, 9 * u))
            for (p in listOf(pa, pb)) { drawCircle(Color.White, 9 * u, p); drawCircle(Hue.tealDeep, 9 * u, p, style = Stroke(3 * u)) }; grip(pc, u, Hue.tomatoDeep, held); stamp(set, "A", pa + Offset(-20 * u, 0f), u, ground = Color.Transparent, size = 20f); stamp(set, "B", pb + Offset(20 * u, 0f), u, ground = Color.Transparent, size = 20f); stamp(set, "C", pc + Offset(0f, (if (c.y < -0.2) 28 else -28) * u), u, ground = Color.Transparent, size = 20f)
            val f = (w - 48 * u) / 17f; val y1 = h - 82 * u; val y2 = h - 36 * u; val x0 = 30 * u; val x1 = x0 + 10 * f; val m = x0 + (a far c).toFloat() * f; val e = min(m + (c far b).toFloat() * f, w - 10 * u); drawLine(Hue.tealDeep, Offset(x0, y1), Offset(x1, y1), 15 * u, StrokeCap.Butt); drawLine(Hue.tomatoDeep, Offset(x0, y2), Offset(m, y2), 15 * u, StrokeCap.Butt); drawLine(Hue.brass, Offset(m, y2), Offset(e, y2), 15 * u, StrokeCap.Butt); drawLine(Hue.ink.copy(alpha = 0.5f), Offset(x1, y1 - 14 * u), Offset(x1, y2 + 16 * u), 1.8f * u, pathEffect = dots(4 * u, 4 * u))
            stamp(set, "straight", Offset(x0 + 5 * f, y1), u, Color.White, Color.Transparent, 13.5f); if (over * f > 12 * u) stamp(set, "longer", Offset(max((x1 + e) / 2, x1 + 30 * u), y2 - 23 * u), u, Hue.tomatoDeep, Color.Transparent, 14f) }
        QuietSpot("Point C", px(c)) { c = P(4.0, 0.0); once = true } } }

/** Any two sides against the third: whatever is built from the tiles is true, and is walked to show it. */
@Composable private fun Tiles(stage: Stage, onDone: () -> Unit) { val ps = remember { triangle(listOf(7, 9, 11)).map { it } }; val names = listOf("BC", "CA", "AB"); val put = remember { mutableStateListOf<Int>() }; val built = remember { mutableStateListOf<Int>() }; val full = put.size == 3; val g by rememberRun(full to built.size, stage.still, 1900, full); val sounds = LocalSounds.current; val set = rememberGeo(); val third = put.getOrNull(2)
    fun add(i: Int) { if (i in put || full) return; put += i; sounds.pop(); if (put.size == 3) { if (put[2] !in built) built += put[2]; sounds.good() } }
    Place(if (full) (if (built.size == 3) "All three are true. 'Any' two sides together beat the third." else "True: ${names[third!!]} is the 'straight' way between its ends. Is there another one?") else if (built.isEmpty()) "Say what you found: tap 'two' sides, then the one they beat." else "Build another one, with a 'different' side on the right.", Hue.sheet, high = pad(rows = 2), pad = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { for (i in 0..2) { if (i > 0) Geo(if (i == 1) "+" else ">", style = display(23.sp, Hue.ink)); Slot(put.getOrNull(i)?.let { names[it] } ?: "", put.size == i) } }
        Bar { if (!full) for (i in 0..2) Tab(names[i], enabled = i !in put, wide = 70.dp, says = "Tile ${names[i].toList().joinToString(" ")}") { add(i) } else { if (built.size < 3) Go("Another") { put.clear() }; if (built.size == 3) Go("Use numbers", onClick = onDone) } }; Bar { for (i in built) Mark(names.indices.filter { it != i }.joinToString(" + ") { names[it] } + " > ${names[i]}", true) } }) {
        Canvas(Modifier.fillMaxSize().testTag("tiles").semantics { contentDescription = "Triangle ABC." }) { val u = density; dotted(u); val p = plotIn(ps, Rect(Offset.Zero, size), 42 * u, 30 * u); val o = ps.map(p::at); val mid = (o[0] + o[1] + o[2]) / 3f; for (i in 0..2) { val a = o[(i + 1) % 3]; val b = o[(i + 2) % 3]; drawLine(if (i == third) Hue.tealDeep else if (i in put) Hue.tomatoDeep else Hue.pale, a, b, (if (i in put) 7 else 4) * u, StrokeCap.Round) }; for (i in 0..2) { drawCircle(Hue.ink, 5 * u, o[i]); stamp(set, "ABC"[i].toString(), o[i] + unit(o[i] - mid) * (21 * u), u, ground = Color.Transparent, size = 20f) }
            if (third != null) { val a = o[(third + 1) % 3]; val b = o[(third + 2) % 3]; val c = o[third]; val l = (b - a).getDistance(); val m = (c - a).getDistance(); val go = g * 1.12f * (m + (b - c).getDistance()); val s = min(go, l); val t = min(go, m + (b - c).getDistance()); val w1 = mix(a, b, s / l); val w2 = if (t < m) mix(a, c, t / m) else mix(c, b, (t - m) / (b - c).getDistance()); if (g < 1f) for ((q, col) in listOf(w2 to Hue.tomatoDeep, w1 to Hue.tealDeep)) { drawCircle(Color.White, 11 * u, q); drawCircle(col, 8 * u, q) } } } } }

/** The same three statements with two sides known. Two of them give the ends; one says nothing new. */
@Composable private fun Numbered(stage: Stage, onDone: () -> Unit) { val (a, b) = remember { listOf(5 to 8, 4 to 9, 6 to 10, 3 to 7).random(stage.rng) }; var idle by remember { mutableStateOf(false) }; var note by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val set = rememberGeo(); val lo = b - a; val hi = a + b; val g by rememberRun(idle to note, stage.still, 1100, idle || note > 0)
    val lines = listOf("$a + $b > x", "$a + x > $b", "$b + x > $a")
    Place(if (idle) "One gives the 'longest' end, one the 'shortest'. x lies between them." else when (note) { 1 -> "That one matters: it keeps x 'below' $hi. Which one says nothing new?"; 2 -> "That one matters: it keeps x 'above' $lo. Which one says nothing new?"; else -> "The third side is x. One of these is true for 'any' x: tap it." }, Hue.sheet, high = pad(rows = 3), pad = {
        for (i in 0..2) Tab(lines[i] + if (idle || note == i + 1) (if (i == 0) "  so  x < $hi" else if (i == 1) "  so  x > $lo" else "  always") else "", on = idle && i < 2 || note == i + 1, wide = 240.dp, says = "Rule ${i + 1}: ${lines[i]}") { if (i == 2) { idle = true; sounds.good() } else if (!idle) { note = i + 1; sounds.thud() } }; if (idle) Bar { Sum("$lo < x < $hi"); Go("Go on", onClick = onDone) } }) {
        Canvas(Modifier.fillMaxSize().testTag("numbered").semantics { contentDescription = "A strip from 0 to ${hi + 2}. " + if (idle) "x lies between $lo and $hi." else "" }) { val u = density; dotted(u); val s = Strip(Rect(14 * u, size.height - 56 * u, size.width - 14 * u, size.height - 20 * u), hi + 2, u); val r = Rect(0f, 0f, size.width, s.r.top - 8 * u); val x = (max(b, lo) + hi) / 2.0; val ps = triangle(a.toDouble(), b.toDouble(), x); val p = plotIn(ps, r, 40 * u, 26 * u); val o = ps.map(p::at); if (r.height > 90 * u) { frame(set, o, listOf("$a", "$b", "x"), u, fill = Color(0x18000000)) }; strip(s, set, u)
            if (note == 1 && !idle) band(s, 0.0, hi * g.toDouble(), u, ends = false).also { if (g >= 1f) end(s, hi, u) }; if (note == 2 && !idle) band(s, hi + 2 - (hi + 2 - lo) * g.toDouble(), hi + 2.0, u, ends = false).also { if (g >= 1f) end(s, lo, u) }; if (idle) { val m = (lo + hi) / 2.0; band(s, m + (lo - m) * g, m + (hi - m) * g, u, open = g >= 1f) } } } }
private fun DrawScope.end(s: Strip, v: Int, u: Float) { val p = s.at(v.toDouble()); drawCircle(Hue.teal, 6.5f * u, p); drawCircle(Hue.cream, 3.9f * u, p) }

/** Why the longer side faces the wider corner: fold the shorter side onto it. */
@Composable private fun FoldProof(stage: Stage, onDone: () -> Unit) { val f = remember { Folding(10.0, 6.4, 62.0 + stage.rng.nextInt(0, 14)) }; val lean = remember { stage.rng.nextInt(-16, 9).toDouble() }; var t by remember { mutableStateOf(0f) }; var go by remember { mutableStateOf(false) }; var part by remember { mutableIntStateOf(0) }; val far = remember { mutableStateListOf<Int>() }; var note by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val set = rememberGeo()
    rememberFrames(go && t < 1f) { t = if (stage.still) 1f else min(1f, t + it / 0.8f); if (t >= 1f) { go = false; if (part == 0) part = 1; sounds.pop() } }
    val say = when (part) { 0 -> "AB is longer than AC. 'Fold' AC onto AB to compare corners B and C."; 1 -> note.ifEmpty { "C lands at C′. Tap the corner that is 'equal' to corner C now." }; 2 -> note.ifEmpty { "It is 'outside' triangle C′BD. Tap the 'two' corners that add up to it." }; else -> "C is B 'and' a bit more. So the longer side faces the wider corner." }
    Place(say, Hue.sheet, high = pad(1), pad = { when (part) { 0 -> Go("Fold it", !go) { go = true }; 1 -> Sum("∠AC′D = ?"); 2 -> Sum("∠C = " + if (far.isEmpty()) "? + ?" else if (2 in far) "∠B + ?" else "? + ∠BDC′"); else -> { Bar { Sum("∠C = ∠B + ∠BDC′"); Sum("∠C > ∠B") }; Go("Go on", onClick = onDone) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val turn = { p: P -> org.navgurukul.geometry.core.geo.spin(p, P.O, lean) }; val plot = remember(w, h) { plotIn(listOf(f.a, f.b, f.c).map(turn), Rect(0f, 0f, w, h), 46 * d) }; fun px(p: P) = plot.at(turn(p))
        val c = f.on(t.toDouble()); val o = listOf(px(f.a), px(f.b), px(f.c), px(f.c2), px(f.d))
        fun wedge(at: P, p: P, q: P, away: Float): Offset { val v = px(at); return v + unit(unit(px(p) - v) + unit(px(q) - v)) * (away * d) }
        val spots = listOf("The corner A C′ D" to wedge(f.c2, f.a, f.d, 27f), "The corner B C′ D" to wedge(f.c2, f.b, f.d, 27f), "The corner at B" to wedge(f.b, f.c2, f.d, 34f), "The corner at D, in the little triangle" to wedge(f.d, f.c2, f.b, 32f))
        fun pick(i: Int) { if (part == 1) { if (i == 0) { part = 2; note = ""; sounds.good() } else { note = if (i == 1) "That is the other corner at C′, left 'over'. Which one lay on corner C?" else "B never moved. Which corner did C 'land' on?"; sounds.thud() } }
            else if (part == 2) { if (i == 1) { note = "That one is right beside it. It equals the two 'far' ones together."; sounds.thud() } else if (i !in far) { far += i; sounds.pop(); if (far.size == 2) { part = 3; sounds.good() } } } }
        // The rings stand close together, so a touch goes to the nearest one.
        val live = if (part == 1) 0..2 else if (part == 2) 1..3 else IntRange.EMPTY
        Canvas(Modifier.fillMaxSize().testTag("fold").semantics { contentDescription = "Triangle ABC with AB longer than AC." + if (part > 0) " Folded, C lies on AB at C dash, and the crease meets BC at D." else "" }.finger(onDown = { p -> part in 1..2 || part == 0 && !go && (p - px(c)).getDistance() < 46 * d }, onMove = { p, _ -> if (part == 0) { val a = px(f.c); val b = px(f.c2); val v = b - a; t = (((p - a).x * v.x + (p - a).y * v.y) / v.getDistanceSquared()).coerceIn(0f, 1f) } }, onUp = { p, tapped -> if (part == 0) { if (tapped || t > 0.45f) go = true else t = 0f } else if (tapped) live.minByOrNull { (spots[it].second - p).getDistance() }?.takeIf { (spots[it].second - p).getDistance() < 34 * d }?.let { pick(it) } })) { val u = density; dotted(u); val pc = px(c); val (a, b, c0, c2, dd) = o
            drawPath(pathOf(listOf(a, b, c0)), Color.White.copy(alpha = 0.75f)); if (part >= 2) drawPath(pathOf(listOf(c2, b, dd)), Hue.brass.copy(alpha = 0.30f)); drawPath(pathOf(listOf(a, dd, pc)), Color(0xFFFFD9CC).copy(alpha = 0.9f)); for ((p, q) in listOf(a to b, b to c0)) drawLine(Hue.ink, p, q, 4 * u, StrokeCap.Round); drawLine(Hue.ink.copy(alpha = if (t > 0.05f) 0.25f else 1f), a, c0, 4 * u, StrokeCap.Round); drawLine(Hue.tomatoDeep, a, pc, 5 * u, StrokeCap.Round); drawLine(Hue.tomatoDeep, pc, dd, 3 * u, StrokeCap.Round); drawLine(Hue.pale, a, dd, 2 * u, StrokeCap.Round, dots(5 * u, 5 * u))
            wash(c0, a, dd, Hue.tomato, u); if (part >= 2) wash(c2, a, dd, Hue.tomato, u); if (part >= 3 || 2 in far) wash(b, c2, dd, Hue.teal, u); if (part >= 3 || 3 in far) wash(dd, c2, b, Hue.brassDeep, u); if (part == 0 && !go) grip(pc, u, Hue.tomatoDeep)
            if (part == 1 || part == 2) for ((i, s) in spots.withIndex()) if ((part == 1 && i != 3 || part == 2 && i > 0) && i !in far) { drawCircle(Color.White.copy(alpha = 0.9f), 9 * u, s.second); drawCircle(org.navgurukul.geometry.kit.Ella.purple, 9 * u, s.second, style = Stroke(2.4f * u)) }
            val mid = (a + b + c0) / 3f; for ((n, p) in listOf("A" to a, "B" to b, "C" to c0)) stamp(set, n, p + unit(p - mid) * (22 * u), u, ground = Color.Transparent, size = 20f); if (part > 0) { stamp(set, "C′", c2 + unit(c2 - dd) * (22 * u), u, ground = Color.Transparent, size = 19f); stamp(set, "D", dd + unit(dd - a) * (22 * u), u, ground = Color.Transparent, size = 19f) } }
        for (i in live) QuietSpot(spots[i].first, spots[i].second) { pick(i) } } }
private fun DrawScope.wash(v: Offset, a: Offset, b: Offset, c: Color, u: Float) = arcAt(listOf(v, a, b), 0, u, c.copy(alpha = 0.45f), 24f)
/** Whether the fold really shows what it claims, for the tests. */
internal fun Folding.fair() = abs(angle(a, c2, d) - angle(a, c, b)) < 1e-6 && abs(angle(a, c2, d) - angle(c2, b, d) - angle(b, d, c2)) < 1e-6 && angle(a, c, b) > angle(a, b, c)
