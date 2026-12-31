package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val R = 5.0
/** Half a ball on its flat side, solid up to the cut at [z]. */
internal fun DrawScope.dome(see: See, at: V3, r: Double, z: Double, color: Color, cut: Color, pen: Pen, ink: Color) { val lay = Lay(at); val m = 9; pen.b.disc(see, lay, 0.0, r); drawPath(pen.b, shaded(color, 0.3f)); for (i in 0 until m) { val a = z * i / m; val b = z * (i + 1) / m; side(see, lay, a, domeReach(r, a), b, domeReach(r, b), color, pen) }
    if (z < r - 0.01) { pen.a.disc(see, lay, z, domeReach(r, z)); drawPath(pen.a, cut); drawPath(pen.a, ink, style = Stroke(1.6.dp.toPx())); pen.a.bowl(see, Lay.over(at + V3(0.0, 0.0, r)), r); drawPath(pen.a, ink.copy(alpha = 0.45f), style = Stroke(1.4.dp.toPx(), pathEffect = DASHED)) } }
/** A can with a cone scooped out, tip on its floor, solid up to the cut at [z]. */
internal fun DrawScope.scooped(see: See, at: V3, r: Double, h: Double, z: Double, color: Color, cut: Color, pen: Pen, ink: Color) { val lay = Lay(at); val q = r * z / h; side(see, lay, 0.0, r, z, r, color, pen); pen.a.disc(see, lay, z, r)
    if (q > 0.02) { val hole = pen.c; hole.disc(see, lay, z, q); clipPath(hole) { drawPath(hole, shaded(color, 0.1f)); side(see, lay, 0.0, 0.0, z, q, color, pen, inside = true) }; if (z < h - 0.01) { hole.disc(see, lay, z, r); hole.disc(see, lay, z, q, first = false); hole.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; drawPath(hole, cut); hole.fillType = androidx.compose.ui.graphics.PathFillType.NonZero }; pen.a.disc(see, lay, z, r); drawPath(pen.a, ink, style = Stroke(1.6.dp.toPx())); pen.a.disc(see, lay, z, q); drawPath(pen.a, ink, style = Stroke(1.6.dp.toPx())) } else { drawPath(pen.a, cut); drawPath(pen.a, ink, style = Stroke(1.6.dp.toPx())) }
    if (z < h - 0.01) { pen.a.round(see, lay, z, r, h, r); drawPath(pen.a, ink.copy(alpha = 0.45f), style = Stroke(1.4.dp.toPx(), pathEffect = DASHED)); pen.a.disc(see, lay, h, r); drawPath(pen.a, ink.copy(alpha = 0.45f), style = Stroke(1.4.dp.toPx(), pathEffect = DASHED)) } }
/** One needle of a ball that reaches 1: its bit of skin, and which way it points. */
internal class Needle(val skin: List<V3>, val out: V3)
/** The needles of a ball cut into [bands], those on the side that [see] shows, the furthest first. */
internal fun needles(see: See, bands: Int): List<Needle> { fun at(la: Double, lo: Double) = V3(cos(la) * cos(lo), cos(la) * sin(lo), sin(la))
    val all = ArrayList<Needle>()
    for (i in 0 until bands) { val a = -PI / 2 + PI * i / bands; val b = a + PI / bands; val m = max(6, (2 * bands * cos((a + b) / 2)).roundToInt()); for (j in 0 until m) { val p = 2 * PI * j / m + i; val q = p + 2 * PI / m; val out = at((a + b) / 2, (p + q) / 2); if (out dot see.toward >= -0.35) all += Needle(listOf(at(a, p), at(a, q), at(b, q), at(b, p)), out) } }
    return all.sortedBy { it.out dot see.toward } }
/** A ball cut into needles that all meet in the middle, pulled out by [apart] of its reach. */
internal fun DrawScope.needles(see: See, c: V3, r: Double, all: List<Needle>, apart: Double, color: Color, pen: Pen) { val dark = Color(0xFF6A2B1C); if (apart < 0.02) drawCircle(shaded(color, 0.45f), (r * 0.995).toFloat() * see.k, see.at(c))
    for (one in all) { val off = c + one.out * (r * apart); val ps = one.skin.map { off + it * r }
        if (apart > 0.02) for (k in 0..3) { val a = ps[k]; val b = ps[(k + 1) % 4]; if ((b - a).len < 1e-6) continue; val n = ((b - a) cross (off - a)).unit.let { n -> if (n dot (one.out * r * 0.6 + off - a) > 0) -n else n }; if (n dot see.toward > 0) flat(see, listOf(a, b, off), Glass.CORAL, pen, null) }
        pen.a.rewind(); ps.forEachIndexed { k, p -> pen.a.go(see.at(p), k == 0) }; pen.a.close(); drawPath(pen.a, shaded(color, see.light(one.out))); drawPath(pen.a, dark.copy(alpha = 0.55f), style = Stroke(1.dp.toPx())) } }

private enum class Cut { BET, SLIDE, WHY, WORTH, NEEDLE, SKIN, SEEN }
/** Way 6. Half a ball and a can with a cone scooped out are cut level: the two cuts are always as big as each other. So half a ball is two thirds of its can. */
@Composable internal fun BallWay(stage: Stage) { val air = Air.VELVET; val deep = stage.depth >= 4; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val road = if (deep) listOf(Cut.BET, Cut.SLIDE, Cut.WHY, Cut.WORTH, Cut.NEEDLE, Cut.SKIN, Cut.SEEN) else listOf(Cut.SLIDE, Cut.WORTH, Cut.NEEDLE, Cut.SKIN, Cut.SEEN)
    var n by remember { mutableIntStateOf(0) }; val at = road[n]; var z by remember { mutableDoubleStateOf(5.0) }; val seen = remember { HashSet<Int>() }; var count by remember { mutableIntStateOf(0) }; var guess by remember { mutableStateOf("") }; var worth by remember { mutableIntStateOf(0) }; var apart by remember { mutableDoubleStateOf(0.0) }; var bands by remember { mutableIntStateOf(7) }; var bet by remember { mutableDoubleStateOf(0.0) }; val bits = remember(bands) { needles(See(Offset.Zero, 1f, 20.0, 20.0), bands) }; val awake = rememberAwake(); val shown = remember { mutableDoubleStateOf(z) }; val open = remember { mutableDoubleStateOf(0.0) }
    rememberFrames(awake = awake) { dt -> fun go(a: Double, b: Double) = if (stage.still || abs(a - b) < 0.003) b else a + (b - a) * (1 - exp(-13.0 * dt))
        shown.doubleValue = go(shown.doubleValue, z); open.doubleValue = go(open.doubleValue, apart) }
    fun note(v: Double) { val k = v.roundToInt(); if (abs(v - k) < 0.02 && k in 0..4 && seen.add(k)) count = seen.size }
    fun cutAt(v: Double, end: Boolean) { val was = z.roundToInt(); z = (if (end) v.roundToInt().toDouble() else v).coerceIn(0.0, 5.0); if (z.roundToInt() != was) { sounds.note(262.0 + 50 * z); buzz() }; if (end) note(z) }
    fun next() { n++; when (road[n]) { Cut.SLIDE -> z = 5.0; Cut.WHY -> z = 3.0; else -> {} } }
    val k = z.roundToInt(); val whole = abs(z - k) < 0.02; val area = "${tidy(25 - z * z)}π"
    val say = when (at) { Cut.BET -> "Half a ball, and its can with a 'cone' scooped out. Which has more left?"
        Cut.SLIDE -> if (count < 2) "Slide the blade down through both. Compare the two cuts." else if (count < 3) "A round and a ring, and both are the same size! Try more heights." else if (guess == "same") "The cuts match at 'every' height. So both are just as big, as you said." else if (guess.isNotEmpty()) "The cuts match at 'every' height. So neither has more: they are just as big." else "The cuts match at 'every' height. So the two solids are just as big."
        Cut.WHY -> "The round reaches √(25 − ${k * k}), the hole $k. Both cuts are $area."
        Cut.WORTH -> if (worth == 0) "3 cones fill the can, and 1 is scooped out. What is half a ball worth?" else if (worth == 2) "Yes: 3 − 1 = 2. Half a ball is 'two thirds' of its can." else "3 − 1 leaves '2' cones. Half a ball is two thirds of its can."
        Cut.NEEDLE -> if (apart < 0.25) "Now a whole ball, cut into needles. Pull them apart." else "Each needle is a 'tent' on its own bit of skin, as tall as the reach."
        Cut.SKIN -> "And its skin? How many flat circles, as wide as the ball, cover it?"
        Cut.SEEN -> (if (bet == 4.0) "'Four', as you said" else "It takes '4', not ${halves(bet)}") + ": just enough skin for all its needles." }
    Place(say, air, high = 134, pad = { when (at) {
        Cut.BET -> Reach { for ((id, t) in listOf("ball" to "Half the ball", "same" to "The same", "can" to "The scooped can")) Soft(t, air) { guess = id; next() } }
        Cut.SLIDE -> { if (whole && z < 5) Sum("round $area, ring 25π − ${k * k}π = $area", air, size = 18); Reach { Soft("Down", air, enabled = z > 0) { cutAt(z - 1, true) }; Soft("Up", air, enabled = z < 5) { cutAt(z + 1, true) }; Go("Next", count >= 3) { next() } } }
        Cut.WHY -> Reach { Soft("Down", air, enabled = z > 1) { cutAt(z - 1, true) }; Soft("Up", air, enabled = z < 4) { cutAt(z + 1, true) }; Go("Next") { next() } }
        Cut.WORTH -> if (worth == 0) Reach { for (q in 1..3) Soft(if (q == 1) "1 cone" else "$q cones", air) { worth = q; if (q == 2) sounds.good() } } else { Sum("half a ball = π × 25 × 5 × 2 ÷ 3", air); Go("And the whole ball?") { next() } }
        Cut.NEEDLE -> Reach { if (apart < 0.25) Soft("Pull apart", air) { apart = 0.55; sounds.pop() } else if (bands < 11) Soft("Thinner needles", air) { bands += 2 }; Go("Next", apart >= 0.25) { next() } }
        Cut.SKIN -> { Bet(bet, if (bet == 1.0) "circle" else "circles", air, { c, r, full -> drawCircle(if (full) Glass.CORAL else Color(0x26FFFFFF), r, c); drawCircle(air.ink.copy(alpha = 0.6f), r, c, style = Stroke(1.4.dp.toPx())) }) { bet = it }; Go("Unwrap it", bet > 0) { stage.estimated(Sense.AREA, bet, 4.0); if (bet == 4.0) sounds.good(); next() } }
        Cut.SEEN -> { Sum("4 × 25π × 5 ÷ 3 = 500π ÷ 3", air, size = 17); Sum("skin = 4 × π × r × r", air); Go("Keep this") { stage.done(Keep.ball(deep, count)) } } } }) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo(); val two = at == Cut.BET || at == Cut.SLIDE || at == Cut.WHY || at == Cut.WORTH
        val high = if (at == Cut.BET) 0.44f else if (at == Cut.WORTH) 0.34f else 0.25f; val s = remember(box, high) { val scale = min(box.width * 0.93f / 21.6f, box.height * 0.92f / 20.6f); See(Offset(box.width / 2, box.height * high + scale * 2.0f), scale, 0.0, 30.0) }; val ls = V3(-5.4, 0.0, 0.0); val rs = V3(5.4, 0.0, 0.0)
        Canvas(Modifier.fillMaxSize().testTag("ball").wakes(awake).semantics { contentDescription = if (two) "Half a ball and a scooped can, cut at height ${tidy(z)}." else "A ball of needles${if (apart > 0.2) ", pulled apart" else ""}." }
            .fingerFor(n, { at == Cut.SLIDE || at == Cut.WHY || at == Cut.NEEDLE }, { p, by -> if (at == Cut.NEEDLE) { val c = Offset(box.width / 2, box.height / 2); apart = (apart + ((p - c).getDistance() - (p - by - c).getDistance()) / (90 * u)).coerceIn(0.0, 0.6) } else cutAt(z - by.y / (s.k * cos(30 * PI / 180)), false) }, { _, tapped -> if (at != Cut.NEEDLE) cutAt(if (tapped) (if (z <= 0.5) 5.0 else z - 1) else z, true) else if (tapped) apart = 0.55 })) { val ink = air.ink; val v = shown.doubleValue
            for (i in 0 until 26) drawCircle(Color(0x2EFFFFFF), (1 + i % 3) * 0.6f * u, Offset(size.width * ((i * 0.618f) % 1f), size.height * ((i * 0.381f + 0.07f) % 1f)))
            if (two) { val full = at == Cut.BET || at == Cut.WORTH; val cut = if (full) 5.0 else v; for (o in listOf(ls, rs)) shadow(s, o, R, Color(0x59050A2A)); dome(s, ls, R, cut, Glass.IVORY, Glass.CORAL, pen, ink); scooped(s, rs, R, R, cut, Glass.IVORY, if (full) Color(0xFFFFE2B8) else Glass.CORAL, pen, ink)
                if (!full) { val y = s.at(0.0, 0.0, cut).y; drawLine(air.yellow, Offset(6 * u, y), Offset(size.width - 6 * u, y), 1.6f * u, pathEffect = DASHED); ball(Offset(size.width / 2, y), 9 * u, Glass.BRASS)
                    val c1 = Offset(s.at(ls).x, max(box.height * 0.72f, box.height * high + s.k * 9.4f)); val c2 = Offset(s.at(rs).x, c1.y); val rr = (domeReach(R, cut) * s.k).toFloat(); val big = R.toFloat() * s.k; val small = (cut * s.k).toFloat(); for ((c, w) in listOf(c1 to rr, c2 to big)) for (q in listOf(-1f, 1f)) drawLine(Glass.CORAL.copy(alpha = 0.55f), Offset(c.x + q * w, y), Offset(c.x + q * w, c.y), 1.2f * u, pathEffect = DASHED); drawCircle(Color(0x33FFFFFF), big, c1, style = Stroke(1.2f * u, pathEffect = DASHED)); drawCircle(Glass.CORAL, rr, c1); drawCircle(ink, rr, c1, style = Stroke(1.6f * u))
                    pen.c.rewind(); pen.c.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; pen.c.addOval(Rect(c2, big)); pen.c.addOval(Rect(c2, small)); drawPath(pen.c, Glass.CORAL); drawCircle(ink, big, c2, style = Stroke(1.6f * u)); if (small > 1) drawCircle(ink, small, c2, style = Stroke(1.6f * u))
                    if (at == Cut.WHY) { val base = s.at(ls); val up = s.at(ls + V3(0.0, 0.0, cut)); val rim = s.at(ls + V3(domeReach(R, cut), 0.0, cut)); drawLine(Color(0xFF1B255F), base, up, 2.6f * u); drawLine(Color(0xFF1B255F), up, rim, 2.6f * u); drawLine(Color(0xFF1B255F), base, rim, 2.6f * u, pathEffect = DASHED); drawLine(ink, c2, c2 + Offset(small, 0f), 2.6f * u, StrokeCap.Round); drawLine(ink, c2, c2 + Offset(big * 0.707f, big * 0.707f), 2.6f * u, StrokeCap.Round); drawCircle(ink, 3.4f * u, c2); notes(listOf(Note("5", (base + rim) / 2f, Offset(1f, 0.6f), ink, 15, 4f), Note("$k", (base + up) / 2f, Offset(-1f, 0f), ink, 15, 4f), Note("$k", c2 + Offset(small / 2, 0f), Offset(0f, -1f), ink, 15, 3f), Note("5", c2 + Offset(big * 0.72f, big * 0.69f), Offset(1f, 1f), ink, 15, 0f)), geo, Color(0xE61B255F)) }
                    if (whole && at == Cut.SLIDE && z < 5) for (c in listOf(c1, c2)) { val t = geo.set(area, display(20.sp, ink)); val p = if (c == c2 && small > 26 * u) Offset(c.x, c.y) else c; val plate = Rect(Offset(p.x - t.w / 2 - 6 * u, p.y - t.h / 2 - 3 * u), androidx.compose.ui.geometry.Size(t.w + 12 * u, t.h + 6 * u)); drawRoundRect(Color(0xD91B255F), plate.topLeft, plate.size, androidx.compose.ui.geometry.CornerRadius(7 * u)); t.draw(this, Offset(p.x - t.w / 2, p.y - t.h / 2)) } }
                else { val y = box.height * high + s.k * 7.4f; if (at == Cut.WORTH && worth > 0) for (i in 0..2) { val m = Offset(size.width / 2 + (i - 1) * 104 * u, max(y, box.height * 0.76f)); coneMark(m, 42 * u, i < 2, pen, ink, Glass.CORAL); if (i == 2) { drawLine(air.hot, m + Offset(-26 * u, -26 * u), m + Offset(26 * u, 26 * u), 3 * u, StrokeCap.Round); drawLine(air.hot, m + Offset(26 * u, -26 * u), m + Offset(-26 * u, 26 * u), 3 * u, StrokeCap.Round) } } else { write(geo, "5 to the rim, 5 tall", Offset(size.width / 2, y), display(18.sp, ink)) } } }
            else { val o = open.doubleValue; val flatR = min(box.height * 0.142f, box.width * 0.2f); val b = See(Offset(size.width / 2, if (at == Cut.SEEN) flatR * 1.12f else size.height * 0.5f), if (at == Cut.SEEN) flatR / 5f else min(box.width, box.height) * 0.36f / 5f, 20.0, 20.0); if (at == Cut.NEEDLE) needles(b, V3.O, R / (1 + o * 0.5), bits, o, Glass.IVORY, pen) else { ball(b.c, R.toFloat() * b.k, Glass.CORAL); val r = R.toFloat() * b.k; drawLine(Color(0xFF3A0F08), b.c, b.c + Offset(r, 0f), 2.4f * u); notes(listOf(Note("5", b.c + Offset(r / 2, 0f), Offset(0f, -1f), Color(0xFF3A0F08), 18, 4f)), geo, Color(0x00FFFFFF))
                if (at == Cut.SEEN) for (i in 0..3) { val p = Offset(size.width / 2 + (if (i % 2 == 0) -1.06f else 1.06f) * r, r * (3.5f + 2.12f * (i / 2))); drawCircle(Glass.CORAL, r, p); drawCircle(ink, r, p, style = Stroke(1.6f * u)) } } } }
        if (at == Cut.NEEDLE) Box(Modifier.align(Alignment.BottomCenter)) { if (apart >= 0.25) Sum("ball = all its skin × reach ÷ 3", air) } } }
