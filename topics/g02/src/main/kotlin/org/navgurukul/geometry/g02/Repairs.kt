package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

private val KEEPS = mapOf(
    Bug.ARM to Keepsake("Pull the lines longer: the turn stays the same. Look near the corner, not at the ends.", "∠A = ∠A′"),
    Bug.ARC to Keepsake("The arc can be drawn near the corner or far out. Its length is not the turn."),
    Bug.GAP to Keepsake("Two lines get further apart as they go out. The turn at the corner does not change."),
    Bug.LEVEL to Keepsake("A turn starts at its own first line, not at a level line."),
    Bug.SQUARE to Keepsake("A right angle stays a right angle however you turn it.", example = "A square tile tells: it fits, or it does not."),
    Bug.SHORT to Keepsake("Two lines show two turns. The 'arc' says which one is meant.", example = "Past a straight line it is 'reflex'."),
    Bug.NONE to Keepsake("Half a turn makes one straight line. It is still a turn: a 'straight angle'.", example = "A paper fan, open to half and then to a whole circle."),
    Bug.WRAPS to Keepsake("Each time round counts. A full turn and a quarter is not a quarter.", example = "The jar opened only in the second time round."))

/** One experience for each wrong rule, then one question on which the rule would slip. */
@Composable
internal fun Mend(stage: Stage, bug: String) { var check by remember { mutableStateOf(false) }; val go = { check = true }
    if (check) { val p = remember { Make.check(bug, stage.rng) }; AskOne(stage, p, "Keep this") { stage.done(KEEPS[bug]) } }
    else when (bug) { Bug.ARM -> Telescope(stage, go); Bug.ARC -> GateScratch(stage, go); Bug.GAP -> Spider(stage, go); Bug.LEVEL -> PageTurner(stage, go); Bug.SQUARE -> TileTest(stage, go); Bug.SHORT -> Roundabout(stage, go); Bug.NONE -> PaperFan(stage, go); else -> JarLid(stage, go) } }

/** One path for small shapes, filled anew for each. */
private val ONE = Path()
private fun ground(a: Long, b: Long) = Brush.verticalGradient(listOf(Color(a), Color(b)))
/** How far along direction [deg] from [v] the finger is. */
private fun along(v: Offset, deg: Double, p: Offset): Float { val r = ray(deg); return (p.x - v.x) * r.x + (p.y - v.y) * r.y }

// ------------------------------------------------------------------------------------------------ arm-length

/** Arms that pull out like the aerial of a radio. */
private fun DrawScope.aerial(v: Offset, deg: Double, len: Float, thick: Float, color: Color) { val r = ray(deg); val parts = 4; for (i in 0 until parts) { val a = len * i / parts; val b = len * (i + 1) / parts; drawLine(color, v + r * a, v + r * b, thick * (1f - i * 0.17f), StrokeCap.Butt); drawLine(Color.White.copy(alpha = 0.45f), v + r * a + Offset(-r.y, r.x) * thick * 0.18f, v + r * b + Offset(-r.y, r.x) * thick * 0.18f, thick * 0.12f) }
    drawCircle(Color.White, thick * 1.05f, v + r * len); drawCircle(color, thick * 1.05f, v + r * len, style = Stroke(thick * 0.42f)) }

/** Pull the short lines of the bigger turn until they are as long as the others. */
@Composable
private fun Telescope(stage: Stage, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current
    val top = remember { Corner(35, 118, 34, way = -1).sat(stage.pose(), stage.rng) }; val low = remember { Corner(100, 34, 16, way = 1).sat(stage.pose(), stage.rng) }
    var arm by remember { mutableFloatStateOf(34f) }; val glide = rememberGlide(stage.still); var pulled by remember { mutableStateOf(false) }; var pick by remember { mutableIntStateOf(-1) }; val long = arm > 108
    Place(if (pick == 1) "Yes, B. Its lines were short, but it 'turned' more." else if (pick == 0) "A opens less. Put your hand in each corner and feel the turn." else if (long) "The lines grew, the turn did 'not'. Which one turned more?" else if (pulled) "The marigold turn stays as it is. Pull on." else "A has long lines, B has short ones. Pull B's lines as long as A's.", ground(0xFFE4EDF2, 0xFFC9D8E2), pad = {
        if (pick == 1) Go("Next", onClick = onDone) else if (long) Bar { Slip("A", pick == 0) { pick = 0; sounds.thud() }; Slip("B", pick == 1) { pick = 1; sounds.good() } } else Slip("Pull B longer") { pulled = true; val from = arm; glide.set(0.0); arm = min(118f, from + 28) } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.2f) * density }; val a = top.centred(Offset(W / 2, H * 0.24f), u); val b = low.copy(a = 118).centred(Offset(W / 2, H * 0.70f), u)
        Canvas(Modifier.fillMaxSize().testTag("aerials").semantics { contentDescription = "Corner A has long lines. Corner B has ${if (long) "long" else "short"} lines. In each, a marigold arc shows the turn." }.finger(
            onDown = { p -> pick < 0 && listOf(low.s, low.end).any { (p - (b + ray(it) * arm * u)).getDistance() < 40 * u } }, onMove = { p, _ -> val m = maxOf(along(b, low.s, p), along(b, low.end, p)) / u; arm = m.coerceIn(30f, 118f); if (arm > 50) pulled = true })) {
            for ((v, k, len, name) in listOf(Four(a, top, 118f, "A"), Four(b, low, arm, "B"))) { wedge(v, k.r * u, k.s, k.way * k.t.toDouble(), Hue.turn.copy(alpha = 0.55f)); turnArc(v, k.r * u, k.s, k.way * k.t.toDouble(), Hue.deep)
                aerial(v, k.s, len * u, 5.5f * u, Color(0xFF8496A3)); aerial(v, k.end, len * u, 8.5f * u, Color(0xFF3E5566)); drawCircle(Hue.ink, 7 * u, v); label(set, name, v, k, u, 24f, Hue.ink) } }
        Here { if (!long) { Hush("The end of one of B's lines", b + ray(low.s) * arm * u) { pulled = true; arm = min(118f, arm + 28) } }; if (long) { Hush("Corner A", a, 60.dp) { pick = 0 }; Hush("Corner B", b, 60.dp) { pick = 1 } } } } }
private data class Four(val v: Offset, val k: Corner, val len: Float, val name: String)

// ------------------------------------------------------------------------------------------------ arc-size

/** A farm gate from above. Any stone under it scratches the ground: a short scratch near the post, a long one at the far end. */
@Composable
private fun GateScratch(stage: Stage, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current
    val gates = remember { listOf(Corner(50, 112, 96, way = 1).sat(stage.pose(), stage.rng), Corner(95, 112, 26, way = -1).sat(stage.pose(), stage.rng)) }
    var beat by remember { mutableIntStateOf(0) }; val r = remember { mutableStateMapOf(0 to 40f, 1 to 26f) }; var lo by remember { mutableFloatStateOf(40f) }; var hi by remember { mutableFloatStateOf(40f) }; var held by remember { mutableIntStateOf(-1) }; var pick by remember { mutableIntStateOf(-1) }
    val seen = hi - lo > 45; val even = beat == 1 && abs(r[0]!! - r[1]!!) < 9
    fun set(i: Int, v: Float) { r[i] = v.coerceIn(18f, 104f); if (beat == 0) { lo = min(lo, r[0]!!); hi = maxOf(hi, r[0]!!) } }
    Place(when { beat == 0 && !seen -> "The gate swung once and left a scratch. Pull the scratch in and out."; beat == 0 -> "The scratch can be long or short. The gate turned the 'same'."; pick == 1 -> "Yes, gate B. Same distance from the post, longer scratch, 'bigger turn'."; pick == 0 -> "Look near the posts. Gate A opened only a little."; even -> "Now it is fair. Which gate 'turned' more?"; gates[0].t * r[0]!! > gates[1].t * r[1]!! -> "A has the longer scratch. Pull both to the 'same distance'."; else -> "Pull both scratches to the 'same distance' from the post." }, ground(0xFFA9C77A, 0xFF7FA456), pad = {
        if (beat == 0) Bar { Slip("In") { set(0, r[0]!! - 28) }; Slip("Out") { set(0, r[0]!! + 28) }; Go("Next", seen) { beat = 1; r[0] = 96f } } else if (pick == 1) Go("Next", onClick = onDone) else if (even) Bar { Slip("A", pick == 0) { pick = 0; sounds.thud() }; Slip("B", pick == 1) { pick = 1; sounds.good() } } else Bar { Slip("Move B's out") { set(1, r[1]!! + 24) }; Slip("Move A's in") { set(0, r[0]!! - 12) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.2f) * density }; val vs = if (beat == 0) listOf(gates[0].centred(Offset(W / 2, H * 0.45f), u * 1.5f)) else gates.mapIndexed { i, g -> g.centred(Offset(W / 2, H * (0.25f + 0.49f * i)), u) }; val k = if (beat == 0) 1.5f * u else u
        Canvas(Modifier.fillMaxSize().testTag("field").semantics { contentDescription = "A gate from above, its post, and the scratch it left." }.finger(
            onDown = { p -> held = vs.indices.firstOrNull { i -> val o = p - vs[i]; abs(o.getDistance() / k - r[i]!!) < 30 && gates[i].let { g -> val x = norm(g.way * (dirOf(o) - g.s)); x < g.t + 25 || x > 335 } } ?: -1; held >= 0 && pick < 0 }, onMove = { p, _ -> set(held, (p - vs[held]).getDistance() / k) })) {
            for (i in -3..12) for (j in 0..14) { val p = Offset((i + (j % 2) * 0.5f) * 44 * u, j * 40 * u); drawLine(Color(0x334B7A2A), p, p + Offset(-3 * u, -8 * u), 1.6f * u); drawLine(Color(0x334B7A2A), p, p + Offset(3 * u, -8 * u), 1.6f * u) }
            vs.forEachIndexed { i, v -> val g = gates[i]; val t = g.way * g.t.toDouble(); wedge(v, 112 * k, g.s, t, Color(0x26FFFFFF)); val rr = r[i]!! * k
                fun bars(deg: Double, a: Float) { val q = ray(deg); val m = Offset(-q.y, q.x) * 4f * k; drawLine(Color(0xFF6B4423).copy(alpha = a), v + m, v + q * 112f * k + m, 3f * k, StrokeCap.Round); drawLine(Color(0xFF6B4423).copy(alpha = a), v - m, v + q * 112f * k - m, 3f * k, StrokeCap.Round); for (z in 0..4) drawLine(Color(0xFF6B4423).copy(alpha = a), v + q * (12f + z * 24) * k + m, v + q * (12f + z * 24) * k - m, 3f * k) }
                bars(g.s, 0.35f); bars(g.end, 1f); turnArc(v, rr, g.s, t, Color(0xFF8A2F0A), 5.dp); val m = v + ray(g.s + t / 2) * rr; drawCircle(Color.White, 11 * u, m); drawCircle(Color(0xFF8A2F0A), 11 * u, m, style = Stroke(3 * u)); drawCircle(Color(0xFF8D8D86), 5 * u, m)
                drawCircle(Color(0xFF3B2514), 9 * k, v); drawCircle(Color(0xFF7A5433), 5 * k, v); if (beat == 1) label(set, letter(i), v, g, k, 26f, Hue.ink) }
            // The scratch, picked up and laid straight.
            if (beat == 0) { val long = (gates[0].copy(r = 1).arc * r[0]!!).toFloat() * u; val y = H - 34 * u; val most = (gates[0].copy(r = 1).arc * hi).toFloat() * u; val least = (gates[0].copy(r = 1).arc * lo).toFloat() * u
                for (x in listOf(least, most)) if (seen) for (e in listOf(-1, 1)) drawLine(Color(0x668A2F0A), Offset(W / 2 + e * x / 2, y - 9 * u), Offset(W / 2 + e * x / 2, y + 9 * u), 2 * u); drawLine(Color(0xFF8A2F0A), Offset(W / 2 - long / 2, y), Offset(W / 2 + long / 2, y), 5.dp.toPx(), StrokeCap.Round) } }
        Here { if (even) vs.forEachIndexed { i, v -> Hush("Gate ${letter(i)}", v, 60.dp) { pick = i } } } } }

// ------------------------------------------------------------------------------------------------ gap-at-ends

/** A spider spins threads between two lines. Every new thread is longer; the lines never move. */
@Composable
private fun Spider(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val set = rememberGeo()
    val one = remember { Corner(40, 170, 30, way = 1).sat(stage.pose(), stage.rng) }; val two = remember { listOf(Corner(35, 120, 24, way = -1).sat(stage.pose(), stage.rng), Corner(85, 120, 24, way = 1).sat(stage.pose(), stage.rng)) }
    var out by remember { mutableFloatStateOf(24f) }; val spun = remember { mutableStateSetOf(1) }; var beat by remember { mutableIntStateOf(0) }; var pick by remember { mutableIntStateOf(-1) }; var same by remember { mutableStateOf(false) }; val done = spun.size >= 6
    fun walk(v: Float) { out = v.coerceIn(24f, 160f); for (i in 1..(out / 26).toInt()) if (spun.add(i)) { buzz(); sounds.note(330.0 + 40 * i, 120) } }
    Place(when { beat == 0 && !done -> "Pull the spider outward. She spins a thread at every step."; beat == 0 -> "Each thread is longer. But the two lines have 'not turned'."; pick == 1 -> "Yes, B. At the 'same distance', its thread is longer."; pick == 0 -> "Compare the threads at the same distance. A is the narrow one."; same -> "Now both threads are at the 'same distance'. Which corner turned more?"; else -> "A's thread is longer, but it is far out. Is that a fair test?" }, ground(0xFF39455F, 0xFF1C2438), light = true, pad = {
        if (beat == 0) Bar { Slip("One step out") { walk(out + 27) }; Go("Next", done, true) { beat = 1 } } else if (pick == 1) Go("Next", light = true, onClick = onDone) else if (same) Bar { Slip("A", pick == 0) { pick = 0; sounds.thud() }; Slip("B", pick == 1) { pick = 1; sounds.good() } } else Go("Make it fair", light = true) { same = true } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.2f) * density }; val v = one.centred(Offset(W / 2, H * 0.42f), u * 1.25f); val k = 1.25f * u; val silk = Color(0xFFE9F0FF)
        fun DrawScope.rung(o: Offset, c: Corner, r: Float, z: Float, col: Color) { val a = o + ray(c.s) * r * z; val b = o + ray(c.end) * r * z; val m = (a + b) / 2f + (o - (a + b) / 2f) * 0.10f; drawPath(ONE.apply { rewind(); moveTo(a.x, a.y); quadraticTo(m.x, m.y, b.x, b.y) }, col, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)) }
        fun DrawScope.lines(o: Offset, c: Corner, len: Float, z: Float) { wedge(o, c.r * z, c.s, c.way * c.t.toDouble(), ON_DARK.wash); turnArc(o, c.r * z, c.s, c.way * c.t.toDouble(), Hue.turn); drawLine(ON_DARK.start, o, o + ray(c.s) * len * z, 2.5.dp.toPx(), StrokeCap.Round); drawLine(ON_DARK.end, o, o + ray(c.end) * len * z, 4.5.dp.toPx(), StrokeCap.Round) }
        Canvas(Modifier.fillMaxSize().testTag("web").semantics { contentDescription = "Two lines and ${spun.size} threads between them." }.finger(onDown = { p -> beat == 0 && (p - (v + ray(one.s + one.way * one.t / 2.0) * out * k)).getDistance() < 60 * u }, onMove = { p, _ -> walk(along(v, one.s + one.way * one.t / 2.0, p) / k) })) {
            if (beat == 0) { lines(v, one, 170f, k); for (i in spun) rung(v, one, i * 26f, k, silk)
                spun.sorted().forEachIndexed { j, i -> val l = (one.copy(a = 26 * i).gap * k).toFloat(); val x = W * (j + 0.5f) / 6.4f + 8 * u; drawLine(silk, Offset(x, H - 6 * u), Offset(x, H - 6 * u - l * 0.62f), 4.dp.toPx(), StrokeCap.Round) }
                val s = v + ray(one.s + one.way * one.t / 2.0) * out * k; for (q in 0 until 8) drawLine(Color(0xFFB9C4DE), s, s + ray(22.5 + q * 45 + one.s) * 19f * u, 2 * u, StrokeCap.Round); drawCircle(Color(0xFFE8A13A), 10 * u, s); drawCircle(Color(0xFF7A4A12), 5 * u, s + ray(one.s + one.way * one.t / 2.0) * 11f * u) }
            else two.forEachIndexed { i, c -> val o = c.centred(Offset(W / 2, H * (0.25f + 0.5f * i)), u); lines(o, c, 120f, u); rung(o, c, if (i == 0) 116f else 44f, u, silk); if (same) rung(o, c, 80f, u, Color(0xFFFF9EC0)); label(set, letter(i), o, c, u, 22f) } }
        Here { if (same) two.forEachIndexed { i, c -> Hush("Corner ${letter(i)}", c.centred(Offset(W / 2, H * (0.25f + 0.5f * i)), u), 60.dp) { pick = i } } } } }

// ------------------------------------------------------------------------------------------------ from-level

/** Turn the whole page. A name read from the corner's own first line stays; a name read from the level line keeps changing. */
@Composable
private fun PageTurner(stage: Stage, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dens = LocalDensity.current; val k = remember { Corner(listOf(60, 70, 120).random(stage.rng), 104, 32, 0.0) }; val name = nameOf(k.t)!!
    val page = rememberSpin(0.0, stage.still); val names = remember { mutableStateSetOf(name) }; var far by remember { mutableDoubleStateOf(0.0) }; var pick by remember { mutableIntStateOf(-1) }; val done = far > 200 && names.size >= 3
    val level = nameOf(norm(page.at + k.end)); fun saw() { level?.let { names += it }; }
    Place(when { pick == 0 -> "Yes. The turn starts at its 'own' first line, wherever that points."; pick == 1 -> "That line is not part of the corner. Its name kept changing."; done -> "One name never changed. Where does this turn 'start'?"; far > 60 -> "Watch the two names. Turn on."; else -> "Turn the whole page. Does the corner change?" }, ground(0xFFD8C3E6, 0xFFB79BCB), pad = {
        if (pick == 0) Go("Next", onClick = onDone) else if (done) Bar { Slip("Its own first line", pick == 0) { pick = 0; sounds.good() }; Slip("The level line", pick == 1) { pick = 1; sounds.thud() } } else Bar { TurnButton(true) { page.set(page.at + 15); far += 15; saw() }; TurnButton(false) { page.set(page.at - 15); far += 15; saw() } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.2f) * density }; val c = Offset(W / 2, H * 0.40f)
        Canvas(Modifier.fillMaxSize().testTag("page").semantics { contentDescription = "From its own first line: ${name.word}. From the level line: ${level?.word ?: NO_ANGLE}." }.finger(
            onDown = { p -> ((p - c).getDistance() < 190 * u && pick != 0).also { if (it && !done) page.hold() } }, onMove = { p, by -> if (!done) { val t = turned(c, p - by, p, 22 * u); page.by(t); far += abs(t); saw() } },
            // At the end the two lines themselves can be tapped.
            onUp = { p, tapped -> if (!done) page.settle(5.0) { saw() } else if (tapped) { val r = ray(page.at); val o = p - c; val own = if (o.x * r.x + o.y * r.y > 0) abs(o.x * r.y - o.y * r.x) else o.getDistance(); if (own < 28 * u && own <= abs(o.y)) { pick = 0; sounds.good() } else if (abs(o.y) < 28 * u) { pick = 1; sounds.thud() } } })) {
            rotate(-page.at.toFloat(), c) { val s = 226 * u; drawRoundRect(Color(0x30000000), c + Offset(-s / 2 + 5 * u, -s / 2 + 6 * u), Size(s, s), CornerRadius(6 * u)); drawRoundRect(Color(0xFFFFFDF7), c + Offset(-s / 2, -s / 2), Size(s, s), CornerRadius(6 * u)); for (i in 1..8) { val o = -s / 2 + i * s / 9; drawLine(Color(0xFFD9E3F2), c + Offset(o, -s / 2), c + Offset(o, s / 2), 1.2f * u); drawLine(Color(0xFFD9E3F2), c + Offset(-s / 2, o), c + Offset(s / 2, o), 1.2f * u) } }
            val q = k.copy(s = page.at); corner(c, q, u)
            if (pick == 0) drawLine(Hue.turn.copy(alpha = 0.7f), c, c + ray(q.s) * 104f * u, 14 * u, StrokeCap.Round)
            dots(Offset(14 * u, c.y), Offset(W - 14 * u, c.y), Color(0xFF6A3FA0), 3.5f * u)
            if (norm(q.end) > 1) turnArc(c, 58 * u, 0.0, norm(q.end), Color(0xFF6A3FA0), 2.5.dp)
            val y = H * 0.40f + 172 * u; for ((i, row) in listOf(Triple("from its own first line", name.word, Hue.deep), Triple("from the level line", level?.word ?: NO_ANGLE, Color(0xFF5B2F92))).withIndex()) { val x = W * (0.26f + 0.48f * i); drawRoundRect(Color(0xF2FFFFFF), Offset(x - W * 0.225f, y - 16 * u), Size(W * 0.45f, 66 * u), CornerRadius(14 * u)); geo(set, row.first, Offset(x, y), sans((12.5f / fontScale.coerceAtLeast(1f) * min(fontScale, 1.12f).coerceAtLeast(1f)).sp, Hue.soft, FontWeight.SemiBold)); geo(set, row.second, Offset(x, y + 27 * u), display(23.sp, row.third)) } } } }

// ------------------------------------------------------------------------------------------------ turned-square

/** Carry a square tile to each corner and turn it until it lies along a line. Turning it never makes it less square. */
@Composable
private fun TileTest(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val set = rememberGeo()
    val cs = remember { val odd = listOf(65, 115).random(stage.rng); val ts = listOf(90, odd, 90); val lean = listOf(30.0, 45.0, 60.0, 195.0, 225.0, 240.0).shuffled(stage.rng); ts.mapIndexed { i, t -> Corner(t, 84, 22, lean[i]) }.shuffled(stage.rng) }
    val done = remember { mutableStateMapOf<Int, Boolean>() }; var on by remember { mutableIntStateOf(-1) }; var at by remember { mutableStateOf<Offset?>(null) }; val turn = rememberSpin(0.0, stage.still); var last by remember { mutableIntStateOf(-1) }
    fun fit(i: Int) { done[i] = cs[i].t == 90; last = i; on = -1; at = null; if (cs[i].t == 90) sounds.good() else sounds.thud(); buzz() }
    fun tryFit() { val i = on; if (i >= 0) { val off = stepFrom(norm(turn.at), norm(cs[i].s)); if (abs(off) < 7) { turn.to(turn.at + off); fit(i) } } }
    Place(when { done.size == 3 -> "Both square corners stay 'right angles', however they are turned."; on >= 0 -> "Now turn the tile until it lies along the thin line."; last >= 0 && done[last] == true -> "It fits: a 'right angle'. The tile turned, and is still square."; last >= 0 -> "It does not fit. This one is 'not' a right angle."; else -> "This tile is square. Carry it to each corner and see where it fits." }, ground(0xFFF1E7D8, 0xFFDCC9AE), pad = {
        if (done.size == 3) Go("Next", onClick = onDone) else Bar { TurnButton(true, on >= 0) { turn.set(turn.at + 15); tryFit() }; TurnButton(false, on >= 0) { turn.set(turn.at - 15); tryFit() } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = with(dens) { min(w / 360.dp, h / 440.dp).coerceAtMost(1.2f) * density }; val spots = listOf(Offset(W * 0.27f, H * 0.23f), Offset(W * 0.74f, H * 0.34f), Offset(W * 0.30f, H * 0.66f)); val vs = cs.mapIndexed { i, c -> c.centred(spots[i], u) }; val home = Offset(W * 0.70f, H * 0.86f); val here = if (on >= 0) vs[on] else at ?: home
        fun lay(i: Int) { on = i; at = null; last = -1; buzz(); sounds.pop(); tryFit() }
        Canvas(Modifier.fillMaxSize().testTag("wall").semantics { contentDescription = "Three corners and a square tile. ${done.size} tried." }.finger(
            onDown = { p -> val mid = here + ray(turn.at + 45) * 42f * u; (if (done.size == 3) false else if (on >= 0) (p - here).getDistance() < 120 * u else (p - mid).getDistance() < 52 * u || (p - here).getDistance() < 40 * u).also { if (it) turn.hold() } },
            onMove = { p, by -> if (on >= 0) turn.by(turned(vs[on], p - by, p, 14 * u)) else at = (at ?: home) + by },
            onUp = { _, _ -> if (on >= 0) { turn.settle(5.0) { tryFit() } } else { val q = at; val i = vs.indices.filter { it !in done }.minByOrNull { (vs[it] - here).getDistance() }; if (q != null && i != null && (vs[i] - q).getDistance() < 40 * u) lay(i) } })) {
            cs.forEachIndexed { i, c -> corner(vs[i], c, u, wash = i !in done, square = done[i] == true); if (i in done) tag(set, if (done[i] == true) "right" else "not right", vs[i] - ray(c.s + c.t / 2.0) * 24f * u, if (done[i] == true) Color(0xFFBFECEB) else Color.White, W) }
            if (done.size < 3) rotate(-turn.at.toFloat(), here) { val s = 60 * u; val o = Offset(here.x, here.y - s); drawRect(Color(0x33000000), o + Offset(3 * u, 4 * u), Size(s, s)); drawRect(Color(0xE61D8A8C), o, Size(s, s)); drawRect(Color(0xFFBFECEB), o + Offset(5 * u, 5 * u), Size(s - 10 * u, s - 10 * u), style = Stroke(2 * u)); val m = o + Offset(s / 2, s / 2); drawPath(ONE.apply { rewind(); moveTo(m.x, m.y - 15 * u); lineTo(m.x + 15 * u, m.y); lineTo(m.x, m.y + 15 * u); lineTo(m.x - 15 * u, m.y); close() }, Color(0xFFFFD467)) }
            // What the tile leaves open, or covers too much of.
            if (last >= 0 && done[last] == false) { val c = cs[last]; wedge(vs[last], 62 * u, c.s + c.t, 90.0 - c.t, Hue.rani.copy(alpha = 0.4f)) } }
        Here { if (on < 0) vs.indices.filter { it !in done }.forEach { i -> Hush("Lay the tile in corner ${i + 1}", vs[i], 60.dp) { lay(i) } } } } }

// ------------------------------------------------------------------------------------------------ short-way

/** A roundabout from above. The same two roads, the long way round and the short way. */
@Composable
private fun Roundabout(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val set = rememberGeo()
    val k = remember { Corner(listOf(210, 225, 240, 250).random(stage.rng), 150, 80, way = -1).sat(stage.pose(), stage.rng) }; val car = rememberSpin(0.0, stage.still); var home by remember { mutableStateOf(false) }; val other = rememberSpin(0.0, stage.still); var both by remember { mutableStateOf(false) }; val t = car.at
    fun go(to: Double) { val was = car.at; car.set(to.coerceIn(0.0, k.t.toDouble())); for (q in listOf(90, 180)) if (was < q && car.at >= q) { buzz(); sounds.note(if (q == 90) 392.0 else 523.3) }; if (car.at >= k.t - 0.5) { car.set(k.t.toDouble()); home = true; sounds.good() } }
    Place(when { both -> "Same two roads, two turns. The 'arc' says which one is meant."; home -> "More than half a turn: '${nameOf(k.t)!!.word}'. A walker may go the 'short way' instead."; t >= 180 -> "Past the straight line now, and still turning."; t >= 90 -> "Past a 'right angle'. Follow the arc."; else -> "Drive the car round the arc, from the thin road to the thick one." }, ground(0xFF9CC7A0, 0xFF76A97D), pad = {
        if (both) Go("Next", !other.busy, onClick = onDone) else if (home) Go("Send a walker") { both = true; other.walk((360 - k.t).toDouble()) } else TurnButton(false, says = "Drive on") { go(t + 15) } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = min(W, H) / 350f; val c = Offset(W / 2, H / 2)
        // The roads lie still in a layer of their own, under everything that moves.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            val tar = Color(0xFF56626B); for (d in listOf(k.s, k.end)) { val a = c + ray(d) * 70f * u; val b = c + ray(d) * 172f * u; drawLine(Brush.linearGradient(0f to tar, 0.6f to tar, 1f to tar.copy(alpha = 0f), start = a, end = b), a, b, (if (d == k.s) 34 else 46) * u); drawLine(Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x00FFFFFF)), a, b), c + ray(d) * 104f * u, b, 2 * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10 * u, 9 * u))) }
            drawCircle(tar, 80 * u, c, style = Stroke(46 * u)); drawCircle(Color(0xFFE7F3DE), 57 * u, c); drawCircle(Color(0xFF76A97D), 53 * u, c) }
        Canvas(Modifier.fillMaxSize().testTag("roads").semantics { contentDescription = "A roundabout with two roads. The car is ${whereOf(t)}." }.finger(
            onDown = { p -> !home && (p - (c + ray(k.s + k.way * t) * 80f * u)).getDistance() < 56 * u }, onMove = { p, _ -> val x = stepFrom(norm(k.s + k.way * car.at), dirOf(p - c)) * k.way; if (!home && abs(x) < 60) go(car.at + x) })) {
            wedge(c, 53 * u, k.s, k.way * t, Hue.turn.copy(alpha = 0.6f)); drawLine(Hue.ink.copy(alpha = 0.7f), c, c + ray(k.s) * 57f * u, 2.5f * u); drawLine(Hue.ink, c, c + ray(k.end) * 57f * u, 5 * u, StrokeCap.Round)
            turnArc(c, 80 * u, k.s, k.way * k.t.toDouble(), Color.White.copy(alpha = if (both) 0.95f else 0.5f), 3.dp); if (t > 1) turnArc(c, 80 * u, k.s, k.way * t, Hue.turn, 5.dp, head = false)
            // The line that says 'half'.
            if (t >= 180 && !both) dots(c - ray(k.s) * 57f * u, c - ray(k.s) * 104f * u, Color.White, 5 * u)
            if (both) { turnArc(c, 48 * u, k.s, -k.way * other.at, Hue.rani, 5.dp); child(c + ray(k.s - k.way * other.at) * 48f * u, k.s - k.way * other.at - 90 * k.way, 10 * u, Color(0xFFFF7FAF), true) }
            // The first car drives on, to make room.
            val on = if (both) ramp((other.at / (360 - k.t)).toFloat(), 0f, 0.7f) else 0f; if (on > 0) car(c + ray(k.end) * (80 + 56 * on) * u, k.end + 90 * k.way * (1 - ramp(on, 0f, 0.35f)), u, Hue.rim) else car(c + ray(k.s + k.way * t) * 80f * u, k.s + k.way * t + 90 * k.way, u, Hue.rim)
            if (both && !other.busy) { tag(set, nameOf(k.t)!!.word, c + ray(k.s + k.way * k.t / 2.0) * 122f * u, Hue.turn, W); tag(set, nameOf(360 - k.t)!!.word, c + ray(k.s - k.way * (360 - k.t) / 2.0) * 122f * u, Color(0xFFFF9EC0), W) } } } }
private fun DrawScope.car(at: Offset, dir: Double, u: Float, color: Color) = rotate(-dir.toFloat(), at) { drawRoundRect(Color(0x44000000), at + Offset(-17 * u, -8 * u), Size(36 * u, 20 * u), CornerRadius(6 * u)); drawRoundRect(color, at + Offset(-18 * u, -10 * u), Size(36 * u, 20 * u), CornerRadius(7 * u)); drawRoundRect(Color(0xFFD7EEF7), at + Offset(4 * u, -8 * u), Size(6 * u, 16 * u), CornerRadius(2 * u)); drawRoundRect(Color(0xFFD7EEF7), at + Offset(-13 * u, -7 * u), Size(4 * u, 14 * u), CornerRadius(2 * u)); for (y in listOf(-7f, 7f)) drawCircle(Hue.bulb, 2 * u, at + Offset(17 * u, y * u)) }

// ------------------------------------------------------------------------------------------------ no-corner

/** A paper fan that opens to a whole circle. At half its two sticks make one line, and the paper is all there. */
@Composable
private fun PaperFan(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val s = remember { Corner(90, 100, 20).sat(stage.pose(), stage.rng).s }; val fan = rememberSpin(20.0, stage.still); var half by remember { mutableStateOf(false) }; var whole by remember { mutableStateOf(false) }; var asked by remember { mutableStateOf(false) }; var gone by remember { mutableStateOf(false) }; val leaf = remember { arrayOf(Path(), Path()) }; val t = fan.at; val at = abs(t - 180) < 3
    // At half it waits until they have said where the turn is.
    fun open(to: Double) { if (half && !asked) return; val was = fan.at; fan.set(to.coerceIn(5.0, if (asked) 360.0 else 180.0)); if (was < 178 && fan.at >= 178) { buzz(); sounds.note(440.0) }; if (!asked && fan.at > 176) { fan.set(180.0); half = true }; if (fan.at >= 358) { if (!whole) sounds.good(); whole = true } }
    Place(when { whole && t > 350 -> "All the way round: a 'full turn'. No corner is left, and it turned the most."; asked && at && gone -> "Half the circle is still full of 'paper'. Half a turn is a 'straight angle'."; asked && at -> "Yes: half a turn is a 'straight angle'. Now open it right round."; at -> "The two sticks make one line. Where did the turn go?"; asked && t > 180 -> "Past half. Open it right round."; asked -> "Open it right round."; else -> "Open the fan until its two sticks make one 'straight line'." }, ground(0xFFFFE3D1, 0xFFF7BFA5), pad = {
        if (whole) Go("Next", onClick = onDone) else if (at && !asked) Bar { Slip("It is half a turn") { asked = true; sounds.pop() }; Slip("It is gone") { asked = true; gone = true; sounds.pop() } } else Bar { TurnButton(true, says = "Open the fan") { open(((t + 20) / 20).toInt() * 20.0) }; TurnButton(false, says = "Close the fan") { open(t - 20) } } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = min(W, H) / 350f; val c = Offset(W / 2, H / 2)
        Canvas(Modifier.fillMaxSize().testTag("fan").semantics { contentDescription = "A paper fan, open ${whereOf(t)}." }.finger(onDown = { p -> ((p - c).getDistance() < 175 * u && !(half && !asked)).also { if (it) fan.hold() } }, onMove = { p, by -> open(fan.at + turned(c, p - by, p, 20 * u)) }, onUp = { _, _ -> if (!asked && fan.at > 165) { fan.to(180.0); half = true; buzz() } else if (fan.at > 345) { fan.to(360.0); whole = true } })) {
            // All pleats of one colour are one path, filled anew as the fan opens.
            leaf.forEach { it.rewind() }; val pleats = 24; for (i in 0 until pleats) { val a = s + t * i / pleats; val b = s + t * (i + 1) / pleats
                fun q(d: Double, r: Float) = c + ray(d) * r * u
                leaf[i % 2].apply { q(a, 34f).let { moveTo(it.x, it.y) }; q(a, 146f).let { lineTo(it.x, it.y) }; q((a + b) / 2, 151f).let { lineTo(it.x, it.y) }; q(b, 146f).let { lineTo(it.x, it.y) }; q(b, 34f).let { lineTo(it.x, it.y) }; close() } }
            drawPath(leaf[0], Color(0xFFE5486B)); drawPath(leaf[1], Color(0xFFF7809A)); for (i in 0 until pleats) drawCircle(Color(0xFFFFE08A), min(4.5f, (t / 40).toFloat() + 1f) * u, c + ray(s + t * (i + 0.5) / pleats) * 118f * u)
            drawArc(Color(0xFFFFE08A), -s.toFloat(), -t.toFloat(), false, c - Offset(136 * u, 136 * u), Size(272 * u, 272 * u), style = Stroke(3 * u))
            wedge(c, 32 * u, s, t, Hue.turn.copy(alpha = 0.8f)); turnArc(c, 32 * u, s, t, Hue.deep, 3.5.dp)
            drawLine(Color(0xFF8C5A33), c, c + ray(s) * 160f * u, 4.5f * u, StrokeCap.Round); drawCircle(Color(0xFF8C5A33), 6 * u, c + ray(s) * 160f * u); drawLine(Color(0xFF4A2A14), c, c + ray(s + t) * 160f * u, 8 * u, StrokeCap.Round); drawCircle(Color(0xFFFFD467), 5 * u, c) } } }

// ------------------------------------------------------------------------------------------------ whole-turns-lost

private val SWEETS = listOf(-40 to -30, 12 to -44, 48 to 0, -6 to 8, -50 to 28, 34 to 46, -14 to 56)
/** A jar that opens after a full turn and a quarter. The mark on its lid stands at the same place after a quarter; only the ribbon knows. */
@Composable
private fun JarLid(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val set = rememberGeo(); val s = remember { Corner(90, 100, 20).sat(stage.pose(), stage.rng).s }; val lid = rememberSpin(0.0, stage.still); var quarter by remember { mutableStateOf(false) }; val off = rememberGlide(stage.still); val t = lid.at; val open = t >= 449
    fun to(x: Double) { val was = lid.at; if (was >= 449) return; lid.set(x.coerceIn(0.0, 450.0)); if ((was / 90).toInt() != (lid.at / 90).toInt()) buzz(); if (lid.at >= 90) quarter = true; if (lid.at >= 449) { lid.set(450.0); sounds.good(); off.run(900) } }
    Place(when { open -> "It stops where a 'quarter' turn stops. The ribbon shows one full turn more."; t > 372 -> "Round once already. Nearly there."; t > 270 -> "The mark is coming home. Is that the end?"; quarter -> "A quarter turn: the lid is still shut. Turn on."; else -> "Turn the lid until the jar opens. A ribbon winds up as it turns." }, ground(0xFFCDE6DF, 0xFF9CCABF), lines = 3, pad = { if (open) Go("Next", !off.busy, onClick = onDone) else TurnButton(true, says = "Turn the lid") { to(((t + 15.01) / 15).toInt() * 15.0) } }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = min(W, H) / 350f; val c = Offset(W / 2, H * 0.5f)
        Canvas(Modifier.fillMaxSize().testTag("jar").semantics { contentDescription = "A jar lid from above. The ribbon is wound ${if (t >= 360) "once round and more" else "less than once round"}." }.finger(onDown = { p -> (!open && (p - c).getDistance() < 175 * u).also { if (it) lid.hold() } }, onMove = { p, by -> to(lid.at + turned(c, p - by, p, 20 * u)) }, onUp = { _, _ -> if (!open) lid.to(((lid.at / 15) + 0.5).toInt() * 15.0) { to(lid.at) } })) {
            val e = off.at; drawCircle(Color(0x30000000), 100 * u, c + Offset(0f, 8 * u)); drawCircle(Color(0xFFEAF6F3), 100 * u, c); drawCircle(Color(0xFF7FB5A9), 100 * u, c, style = Stroke(5 * u))
            for ((x, y) in SWEETS) { val p = c + Offset(x * u, y * u); drawCircle(Color(0xFFE8961E), 24 * u, p); drawCircle(Color(0xFFF7BC53), 17 * u, p + Offset(-3 * u, -4 * u)); drawCircle(Color(0xFF7C4A10), 2.2f * u, p + Offset(5 * u, 3 * u)); drawCircle(Color(0xFF7C4A10), 2 * u, p + Offset(-7 * u, 5 * u)) }
            // Off the jar, the lid lies small in the corner of the table furthest from the ribbon's end.
            val far = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).map { (x, y) -> Offset(x * (W / 2 - 58 * u), y * min(170 * u, H / 2 - 58 * u)) }.maxBy { val r = ray(s + 250); (it.x * r.x + it.y * r.y) / it.getDistance() }; val m = c + far * e; withTransform({ scale(1 - 0.45f * e, 1 - 0.45f * e, m) }) { drawCircle(Color(0x33000000), 92 * u, m + Offset(0f, 5 * u)); drawCircle(Color(0xFF2E7F74), 92 * u, m); for (i in 0 until 36) drawLine(Color(0xFF1F6158), m + ray(s + t + i * 10) * 82f * u, m + ray(s + t + i * 10) * 91f * u, 2.5f * u); drawCircle(Color(0xFF3B9587), 78 * u, m)
            drawLine(Hue.bulb, m, m + ray(s + t) * 90f * u, 7 * u, StrokeCap.Round); drawCircle(Hue.bulb, 7 * u, m) }
            // The first place of the mark, on the table, and the ribbon round the jar.
            drawLine(Color.White, c + ray(s) * 104f * u, c + ray(s) * 164f * u, 4 * u, StrokeCap.Round); if (quarter) dots(c + ray(s + 90) * 104f * u, c + ray(s + 90) * 164f * u, Hue.ink, 4 * u)
            if (t > 1) turnArc(c, 112 * u, s, t, House2, 8.dp, head = false, pitch = 15.dp)
            // The words stand outside the ribbon, and slide up or down along it where the screen is too narrow for them.
            fun words(text: String, dir: Double) { val r = ray(dir); val d = density; val half = set.set(text, sans(13.sp, Hue.ink, FontWeight.Bold)).w / 2 + 6 * d; val ring = 112 * u + 15 * d * 1.25f + 10 * d; val most = W / 2 - half - 3 * d; val x = (r.x * (ring + half)).coerceIn(-most, most); val near = (abs(x) - half).coerceAtLeast(0f)
                tag(set, text, c + Offset(x, (if (r.y < 0) -1 else 1) * (10 * d + sqrt((ring * ring - near * near).coerceAtLeast(0f)))), Color.White, W) }
            if (open && !off.busy) { words("a full turn", s + 140); words("and a right angle", s + 45) } } } }
private val House2 = Color(0xFFD3225F)
