package org.navgurukul.geometry.g08

import org.navgurukul.geometry.core.geo.meet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min

// Half the glass, half the total? A square-cornered sheet is cut into twins; then any pane is cut square, and that shows why every pane makes 180°.

private val SHOP = Brush.verticalGradient(listOf(Color(0xFFE9F1EC), Color(0xFFCADBD3)))
private const val WIDE = 210.0; private const val HIGH = 128.0
private val SHEET = listOf(P(0.0, 0.0), P(WIDE, 0.0), P(WIDE, HIGH), P(0.0, HIGH))

/** Corners laid round a point, starting at the right. Four square ones close the whole turn. */
private fun DrawScope.disc(set: GeoSetter, o: Offset, slices: List<Slice>, r: Float, u: Float) { drawCircle(Color.White.copy(alpha = 0.6f), r + 7 * u, o); drawCircle(Hue.lead.copy(alpha = 0.5f), r + 7 * u, o, style = Stroke(1.4f * u)); var at = 0.0; for ((i, s) in slices.withIndex()) { glass(RIMS[i % 6].shard(o, at, s.deg, r), s.tint, u); at += s.deg }; at = 0.0
    for (s in slices) { if (s.label.isNotEmpty()) stamp(set, s.label, o + ray(at + s.deg / 2) * (r * 0.66f), u, size = 13f); at += s.deg }; tip(o, u) }

/** Depth 2 halves a sheet, then cuts any pane square. Depth 3 opens with the pane: from which corner can it be cut square at all? Depth 4 is told no total, and finds it from any cut. */
@Composable
internal fun HalvesWay(stage: Stage) { var step by remember { mutableIntStateOf(when (stage.depth) { 4 -> 7; 3 -> 5; else -> 0 }) }; var bet by remember { mutableStateOf<String?>(null) }; val pane = remember { val (a, b) = listOf(50 to 35, 40 to 55, 35 to 45, 55 to 40).random(stage.rng); stage.sit(triangle(a, b, 240.0), room = 0.0) }; val n = remember { whole(pane) }; val top = 2; val down = remember { foot(pane[2], pane[0], pane[1]) }
    var laid by remember { mutableStateOf(false) }; var seen by remember { mutableStateOf(false) }; var gone by remember { mutableStateOf(setOf<Int>()) }; var line by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }; var note by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var tried by remember { mutableStateOf<Int?>(null) }; val blunt = remember { stage.sit(triangle(30, 38, 240.0), room = 0.0) }
    if (step == 7) { AnyCut(stage, pane) { step = 6 }; return }
    if (step == 6) { val deep = stage.depth; val q = remember { if (deep >= 4) Make.lands(stage.rng, story = false) else Make.cut(stage.rng, (if (deep == 3) listOf(CutTotal.Ask.NEW, CutTotal.Ask.BOTH, CutTotal.Ask.LARGE) else listOf(CutTotal.Ask.SMALL, CutTotal.Ask.BOTH, CutTotal.Ask.LARGE)).random(stage.rng), stage.rng.nextInt(3, 5)) }
        AskView(stage, q) { stage.done(if (deep >= 4) Keep.cut("so T = 180°", "T + T − 180° = T") else Keep.cut("${n[0]}° + ${n[2]}° + ${n[1]}° = 180°")) }; return }
    fun snap() { sounds.pop(); buzz(); note = ""; step++ }
    val say = when (step) { 0 -> if (bet == null) "The sheet's corners make '360°'. What will 'one half' make?" else "Cut it: 'swipe' from one white dot to the other."
        1 -> if (!laid) "Two pieces, three corners each. Are they 'the same'?" else if (!seen) "Half a turn, and..." else if (bet == "180°") "As you said! They are twins, and each has '180°'." else "Twins! They share 360° fairly: each has '180°'."
        2 -> note.ifEmpty { (if (stage.depth >= 3) "Cut this one. " else "Now 'any' pane. ") + "From the white dot, swipe 'square' to the long side." }
        3 -> if (gone.isEmpty()) "Each piece is 'half a sheet': 180°. Tap away the two 'new' corners." else "One is gone. The other is 'not' the pane's corner either."
        4 -> "Only the pane's own corners are left: '180°', in 'any' pane."
        else -> when (tried) { null -> "Cut from a corner, 'square' to the far side. Which one works?"; 2 -> "Yes: from the 'widest' corner it always lands on the glass."; else -> "From there it lands 'off' the glass. Try another corner." } }
    Floor(say, SHOP, high = TWO, pad = { when (step) { 0 -> if (bet == null) Bar { for (b in listOf("90°", "180°", "270°")) Tab(b, wide = 84.dp) { bet = b } } else Tab("Cut it for me") { snap() }
        1 -> if (!laid) Go("Lay one on the other") { laid = true; sounds.note(660.0) } else Go("Now any pane", seen) { step = 2 }; 2 -> Tab("Cut it for me") { snap() }; 3 -> Sum(if (gone.isEmpty()) "180° + 180° = 360°" else "360° − 90° = 270°")
        4 -> { Sum("360° − 90° − 90° = 180°"); Go("Go on") { step = 6 } }; else -> if (tried == 2) Go("Now cut one") { step = 2 } else {} } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val upper = Rect(0f, 0f, w, h * 0.56f); val set = rememberGeo(); val go by rememberRun(step to laid, stage.still, 1100); val off by rememberRun(gone.size, stage.still, 700)
        val sheet = remember(w, h) { View.fit(SHEET + P(-16.0, -12.0) + P(WIDE + 16, HIGH + 12), upper, 20 * d, d * 1.5f) }; val ghosts = remember { listOf(pane[2] + (pane[0] - down), pane[2] + (pane[1] - down)) }; val high = remember(w, h) { View.fit(pane + ghosts, upper, 26 * d, d * 1.6f) }; val mid0 = remember(w, h) { View.fit(pane, Rect(0f, 0f, w, h * 0.86f), 34 * d, d * 1.7f) }; val eye = if (step == 2) 0f else if (step == 3 && gone.isEmpty()) ease(go) else 1f; val any = View(mix(mid0.o, high.o, eye), mix(mid0.c, high.c, eye.toDouble()), mid0.u + (high.u - mid0.u) * eye); val odd = remember(w, h) { View.fit(blunt, Rect(0f, 0f, w, h), 44 * d, d * 1.5f) }
        val from = if (step == 0) sheet.at(SHEET[0]) else any.at(pane[top]); val to = if (step == 0) sheet.at(SHEET[2]) else any.at(down); val r = min(74 * d, h * 0.44f * 0.62f); val low = h * 0.56f + h * 0.44f * 0.66f; val squares = (0..1).map { any.at(down + ((pane[it] - down).unit + (pane[2] - down).unit) * 13.0 + (pane[it] - down).unit * 8.0) }
        fun away(i: Int) { if (i in gone) return; gone = gone + i; sounds.pop(); buzz(); if (gone.size == 2) { step = 4; sounds.good() } }
        fun tap(i: Int) { tried = i; if (i == 2) sounds.good() else sounds.thud() }
        Canvas(Modifier.fillMaxSize().testTag("cut").semantics { contentDescription = when (step) { 0 -> "A sheet of glass with four square corners. A cut will run from the bottom left corner to the top right."; 1 -> "Two pieces, each with corners of ${whole(SHEET.take(3)).joinToString(", ")} degrees."; 2 -> "A pane with corners ${n[0]}, ${n[1]} and ${n[2]} degrees, the widest at the top."; 5 -> "A blunt pane with corners 30, 38 and 112 degrees."; else -> "The pane, cut square into two pieces." } }.finger(
            onDown = { p -> if (step == 0 && bet != null || step == 2) { line = p to p; true } else step == 3 || step == 5 }, onMove = { p, _ -> line = line?.let { it.first to p } },
            onUp = { p, tapped -> val l = line; line = null; if (step == 3) { if (tapped) (0..1).filter { it !in gone }.minByOrNull { (squares[it] - p).getDistance() }?.takeIf { near(squares[it], p, 44 * d) }?.let(::away) } else if (step == 5) { (0..2).minByOrNull { (odd.at(blunt[it]) - p).getDistance() }?.let { if (near(odd.at(blunt[it]), p, 60 * d)) tap(it) } }
                else if (l != null && !tapped) { val (a, b) = l; if (step == 0) { if (near(a, from, 52 * d) && near(b, to, 56 * d) || near(a, to, 52 * d) && near(b, from, 56 * d)) snap() else sounds.thud() } else { val v = b - a; val s = to - from; val c = (v.x * s.x + v.y * s.y) / (v.getDistance() * s.getDistance()).coerceAtLeast(1f); if (near(a, from, 56 * d) && v.getDistance() > s.getDistance() * 0.55f && abs(c) > 0.955f) snap() else { sounds.thud(); note = if (near(a, from, 56 * d)) "Not 'square' yet. Take the 'shortest' way to the long side." else "Start at the 'white dot', the widest corner." } } } })) { val u = d; daylight(u)
            when (step) {
                0, 1 -> { val g = if (step == 1) ease(go) else 0f; val tints = listOf(Tint.AMBER, Tint.ROSE, Tint.BLUE, Tint.GREEN); if (step == 0) { val ps = SHEET.map(sheet::at); glass(pathOf(ps), Tint.CLEAR, u); for (i in 0..3) { val c = ps[i]; val a = 90.0 * i; glass(RIMS[i].shard(c, a, 90.0, 40 * sheet.u), tints[i], u, edge = false); stamp(set, "90°", c + ray(a + 45) * (30 * sheet.u), u, size = 14f) }; tip(ps[0], u); tip(ps[2], u); val l = line; if (l != null) drawLine(Hue.lead, if (near(l.first, from, 52 * u)) from else if (near(l.first, to, 52 * u)) to else l.first, l.second, 2.4f * u) else if (bet != null) pencil(ps[0], ps[2], u, Hue.lead.copy(alpha = 0.6f)); disc(set, Offset(size.width / 2, h * 0.79f), List(4) { Slice(90.0, tints[it], "90°") }, min(r, h * 0.17f), u) }
                    else { val a = if (laid) 1f - g else g; val apart = P(0.35, -0.94) * (11.0 * a); val one = listOf(SHEET[0], SHEET[1], SHEET[2]).map { it + apart }; val mid = P(WIDE / 2, HIGH / 2); val two = listOf(SHEET[2], SHEET[3], SHEET[0]).map { spin(it, mid, if (laid) 180.0 * g else 0.0) - apart * (if (laid) 1.0 - g else 1.0) }; val on = one.map(sheet::at)
                        glass(pathOf(on), Tint.AMBER, u); glass(pathOf(two.map(sheet::at)), Tint.BLUE, u, lift = if (laid && g < 1f) 14f else 0f, alpha = if (laid) 1f - 0.3f * g else 1f); val m = whole(listOf(SHEET[0], SHEET[1], SHEET[2])); if (!laid || g > 0.95f) for (i in 0..2) stamp(set, deg(m[i]), mix(sheet.at(one[i]), sheet.at(centroid(one)), if (i == 1) 0.26f else 0.40f), u, size = 14f)
                        if (!laid) for (i in 0..2) stamp(set, deg(m[i]), mix(sheet.at(two[i]), sheet.at(centroid(two)), if (i == 1) 0.26f else 0.40f), u, size = 14f)
                        val rs = min(r * 0.8f, size.width * 0.20f); for (k in 0..1) fan(set, Offset(size.width * (0.27f + 0.46f * k), low), 0.0, m.map { Slice(it.toDouble(), if (k == 0) Tint.AMBER else Tint.BLUE, deg(it)) }, rs, u, if (laid) 1f else g, size = 13f) } }
                2, 3, 4 -> { val g = if (step == 2) 0f else if (step == 3 && gone.isEmpty()) ease(go) else 1f; val back = if (step == 4) 1 - ease(go) else 1f; val k = (pane[1] - pane[0]).unit * (9.0 * g * back); val one = listOf(pane[0], down, pane[2]).map { it - k }; val two = listOf(down, pane[1], pane[2]).map { it + k }
                    if (step == 2) { pane(pane, any, u, corners = Tint.ABC); for (i in 0..2) stamp(set, deg(n[i]), mix(any.at(pane[i]), any.at(centroid(pane)), 0.34f), u, size = 15f); tip(from, u); val l = line; if (l != null) drawLine(Hue.lead, if (near(l.first, from, 56 * u)) from else l.first, l.second, 2.4f * u) }
                    else { val dash = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * u, 5 * u))); if (step == 3) { drawPath(pathOf(listOf(one[0], one[1], one[2], one[2] + (one[0] - one[1])).map(any::at)), Hue.lead.copy(alpha = 0.55f * g), style = dash); drawPath(pathOf(listOf(two[0], two[1], two[2] + (two[1] - two[0]), two[2]).map(any::at)), Hue.lead.copy(alpha = 0.55f * g), style = dash) }
                        glass(pathOf(one.map(any::at)), Tint.AMBER, u); glass(pathOf(two.map(any::at)), Tint.BLUE, u); val q = 17.0; for (i in 0..1) { val c = if (i == 0) one[1] else two[0]; val e = ((if (i == 0) one[0] else two[1]) - c).unit; val f = (pane[2] - down).unit; val fly = if (i in gone) (if (step == 4) 1f else off) else 0f; if (fly < 1f) { val s = listOf(c, c + e * q, c + e * q + f * q, c + f * q).map { any.at(it) + Offset((if (i == 0) -60 else 60) * u * fly, 130 * u * fly * fly) }; drawPath(pathOf(s), Color.White.copy(alpha = 1 - fly)); drawPath(pathOf(s), Hue.ruby.copy(alpha = 1 - fly), style = Stroke(2.4f * u)) } }
                        val a = n[0]; val b = n[1]; for ((t, q2) in listOf(one[0] to a, one[2] to 90 - a, two[1] to b, two[2] to 90 - b).withIndex()) { val c = centroid(if (t < 2) one else two); stamp(set, deg(q2.second), mix(any.at(q2.first), any.at(c), 0.40f), u, size = 13f) }; val rs = min(r * 0.8f, size.width * 0.20f); if (step == 3) { fan(set, Offset(size.width * 0.27f, low), 0.0, listOfNotNull(Slice(a.toDouble(), Tint.AMBER, deg(a)), Slice(90.0 - a, Tint.GREEN, deg(90 - a)), Slice(90.0, Tint.CLEAR, "90°").takeIf { 0 !in gone }), rs, u, if (gone.isEmpty()) go else 1f, told = false, size = 13f); fan(set, Offset(size.width * 0.73f, low), 0.0, listOfNotNull(Slice(90.0, Tint.CLEAR, "90°").takeIf { 1 !in gone }, Slice(90.0 - b, Tint.VIOLET, deg(90 - b)), Slice(b.toDouble(), Tint.BLUE, deg(b))), rs, u, if (gone.isEmpty()) go else 1f, told = false, size = 13f) }
                        else { fan(set, Offset(size.width / 2, low), 0.0, listOf(Slice(a.toDouble(), Tint.AMBER, deg(a)), Slice(90.0 - a, Tint.GREEN, deg(90 - a)), Slice(90.0 - b, Tint.VIOLET, deg(90 - b)), Slice(b.toDouble(), Tint.BLUE, deg(b))), r, u, go, size = 14f) } } }
                else -> { pane(blunt, odd, u, corners = Tint.ABC); val m = whole(blunt); for (i in 0..2) stamp(set, deg(m[i]), if (i == 2) odd.at(blunt[2]) + (odd.at(blunt[2]) - odd.at(centroid(blunt))).let { it / it.getDistance() } * (24 * u) else mix(odd.at(blunt[i]), odd.at(centroid(blunt)), 0.36f), u, size = 15f); val i = tried; if (i != null) { val a = blunt[(i + 1) % 3]; val b = blunt[(i + 2) % 3]; val f = foot(blunt[i], a, b); if (i != 2) pencil(odd.at(if (a far f < b far f) a else b), odd.at(f), u, Hue.lead); drawLine(if (i == 2) Hue.leaf else Hue.ruby, odd.at(blunt[i]), odd.at(f), 3 * u); val e = (if (a far f > b far f) a else b).minus(f).unit; val g = (blunt[i] - f).unit; val z = 11.0; drawPath(pathOf(listOf(f + e * z, f + e * z + g * z, f + g * z).map(odd::at), closed = false), if (i == 2) Hue.leaf else Hue.ruby, style = Stroke(2 * u)); tip(odd.at(blunt[i]), u) } } } }
        if (step == 0 && bet != null || step == 2) { QuietSpot("Start of the cut", from) { snap() }; QuietSpot("End of the cut", to) { snap() } }
        if (step == 3) for (i in 0..1) if (i !in gone) QuietSpot(if (i == 0) "The left new corner, 90 degrees" else "The right new corner, 90 degrees", squares[i]) { away(i) }; if (step == 5) for (i in 0..2) QuietSpot("Corner of ${whole(blunt)[i]} degrees", odd.at(blunt[i])) { tap(i) } }
    LaunchedEffect(laid) { if (laid) { if (!stage.still) delay(1100); seen = true; sounds.good() } } }

/** Every triangle is said to total one same T. Cut from the dot to anywhere: T + T, less what the cut added on the straight side, is T again. Only 180° can do that. */
@Composable
private fun AnyCut(stage: Stage, pane: List<P>, next: () -> Unit) { var land by remember { mutableStateOf<P?>(null) }; var gone by remember { mutableStateOf(setOf<Int>()) }; var pair by remember { mutableStateOf<Int?>(null) }; var pick by remember { mutableStateOf<Int?>(null) }; var note by remember { mutableStateOf("") }; var line by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo()
    val both = gone.size == 2; val straight = pair == 180; val done = pick == 180; val x = pick
    val say = when { land == null -> note.ifEmpty { "Say every triangle totals the same 'T'. Cut from the white dot." }; !both -> if (gone.isEmpty()) "Two triangles now: 'T + T'. Tap away the two 'new' corners." else "One is gone. The cut made 'one more' new corner."
        !straight -> when (pair) { null -> "The new ones sat on one 'straight' side. What did they make?"; 90 -> "90° is a 'square' corner. A straight side is wider than that."; else -> "360° goes 'all the way round'. A straight side is half of that." }
        x == null -> "So 'T + T − 180°' is T again. Which T can do that?"; else -> "$x° + $x° − 180° = ${2 * x - 180}°. " + if (done) "Only '180°' can do it." else "That is 'not' $x°." }
    fun cut(at: Double) { land = pane[0] + (pane[1] - pane[0]) * at.coerceIn(0.24, 0.76); note = ""; sounds.pop(); buzz() }
    fun away(i: Int) { if (i in gone) return; gone = gone + i; sounds.pop(); buzz() }
    Floor(say, SHOP, high = TWO, pad = { when { land == null -> Tab("Cut it for me") { cut(0.3 + 0.4 * stage.rng.nextDouble()) }; !both -> {}; !straight -> Bar { for (a in listOf(90, 180, 360)) Tab(deg(a), wide = 84.dp) { pair = a; if (a == 180) sounds.good() else sounds.thud() } }
        !done -> { Sum("T + T − 180° = T"); Bar { for (a in listOf(90, 180, 360)) Tab(deg(a), on = pick == a, wide = 84.dp) { pick = a; if (a == 180) sounds.good() else sounds.thud() } } }; else -> { Sum("T + T − 180° = T"); Go("Go on", onClick = next) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { View.fit(pane, Rect(0f, 0f, w, h * 0.70f), 30 * d, d * 1.7f) }; val open by rememberRun(land, stage.still, 600); val shut by rememberRun(both, stage.still, 800); val fly by rememberRun(gone.size, stage.still, 700); var latest by remember { mutableIntStateOf(-1) }
        val long = (pane[1] - pane[0]).unit; val from = v.at(pane[2]); val cutAt = land; val apart = 11.0 * (if (land == null) 0f else ease(open)) * (if (both) 1 - ease(shut) else 1f); val r = 40 * d
        fun half(i: Int): List<P> { val e = cutAt!!; val by = long * (if (i == 0) -apart else apart); return (if (i == 0) listOf(pane[0], e, pane[2]) else listOf(e, pane[1], pane[2])).map { it + by } }
        /** The new corner of piece [i]: its point, where it starts, how wide it is. */
        fun fresh(i: Int): Triple<P, Double, Double> { val t = half(i); return if (i == 0) Triple(t[1], (t[2] - t[1]).dir, t.inside(1)) else Triple(t[0], (t[1] - t[0]).dir, t.inside(0)) }
        fun spot(i: Int) = fresh(i).let { (p, a, s) -> v.at(p) + ray(a + s / 2) * (24 * d) }
        val rest = Offset(w / 2, h * 0.93f)
        Canvas(Modifier.fillMaxSize().testTag("anycut").semantics { contentDescription = if (land == null) "A pane with three corners. Nobody has told their total. A white dot marks one corner." else if (!both) "The pane is cut in two triangles. The cut made two new corners where it landed." else "The pane is whole again. The two new corners lie side by side on a straight rule." }.finger(
            onDown = { p -> if (land == null) line = p to p; land == null || !both }, onMove = { p, _ -> line = line?.let { it.first to p } },
            onUp = { p, tapped -> val l = line; line = null; if (land != null) { if (tapped && !both) (0..1).filter { it !in gone }.minByOrNull { (spot(it) - p).getDistance() }?.takeIf { near(spot(it), p, 46 * d) }?.let { latest = it; away(it) } }
                else if (l != null && !tapped) { val a = v.back(l.first); val b = v.back(l.second); val hit = if (near(l.first, from, 56 * d) && a far b > 40) meet(pane[2], b, pane[0], pane[1]) else null; val share = hit?.let { ((it - pane[0]) dot long) / (pane[0] far pane[1]) }
                    if (share != null && share in 0.05..0.95 && (b - pane[2]).let { q -> q dot (hit - pane[2]) > 0 }) cut(share) else { sounds.thud(); note = "Start at the 'white dot', and land on the side across." } } })) { val u = d; daylight(u)
            if (cutAt == null) { glass(pathOf(pane.map(v::at)), Tint.CLEAR, u); stamp(set, "T", v.at(centroid(pane)), u, size = 24f); tip(from, u); line?.let { drawLine(Hue.lead, if (near(it.first, from, 56 * u)) from else it.first, it.second, 2.4f * u) } }
            else { val whole = both && shut >= 0.6f; if (whole) { glass(pathOf(pane.map(v::at)), Tint.CLEAR, u); pencil(from, v.at(cutAt), u, Hue.lead.copy(alpha = 0.6f)); stamp(set, "T", v.at(centroid(pane)), u, size = 24f) }
                else for (i in 0..1) { val t = half(i); glass(pathOf(t.map(v::at)), if (i == 0) Tint.AMBER else Tint.BLUE, u); stamp(set, "T", v.at(centroid(t)), u, size = 21f) }
                if (gone.isNotEmpty()) rule(rest - Offset(96 * u, 0f), rest + Offset(96 * u, 0f), u); val b = fresh(1).third
                for (i in 0..1) { val (p, a, s) = fresh(i); val g = if (i !in gone) 0f else if (i == latest || both && latest < 0) ease(fly) else 1f; val to = if (i == 1) 0.0 else b; glass(RIMS[3 + i].shard(mix(v.at(p), rest, g), a + (to - a) * g, s, r * (1 + 0.35f * g)), if (i == 0) Tint.GREEN else Tint.VIOLET, u, lift = if (g > 0f && g < 1f) 12f else 0f)
                    if (g == 0f) stamp(set, "new", spot(i), u, Hue.ruby, size = 13f) }
                if (both) { tip(rest, u); if (fly > 0.95f) stamp(set, if (straight) "180°" else "?", rest - Offset(0f, 30 * u), u, if (straight) Hue.ink else Hue.ruby) } } }
        if (land == null) QuietSpot("The white dot. Cut from here", from) { cut(0.4) } else if (!both) for (i in 0..1) if (i !in gone) QuietSpot(if (i == 0) "The left new corner" else "The right new corner", spot(i)) { latest = i; away(i) } } }
