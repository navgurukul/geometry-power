package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val WALNUT = Brush.verticalGradient(listOf(Color(0xFF6A4A35), Color(0xFF523827))); private val PENCIL = Color(0xFF2F3338); private val MOSS = Brush.verticalGradient(listOf(Color(0xFFCBD9B4), Color(0xFFB2C598)))

/** Two of three tasks that look like nothing in the lessons: a torn page, a road that bends twice, and shelves under a cloth. */
@Composable
internal fun Proof(stage: Stage) { val order = remember { listOf(0, 1, 2).shuffled(stage.rng).take(2) }; var i by remember { mutableIntStateOf(0) }; val next = { if (i == 0) i = 1 else stage.done() }
    when (order[i]) { 0 -> TornPage(stage, next); 1 -> BendTwice(stage, next); else -> BallShelf(stage, next) } }

/** What a test may want to know about the torn page. */
internal class TornSeen(val torn: Torn, val drawn: Boolean, val from: Offset, val to: Offset)

/** Two pencil lines run off a torn page. One line may be drawn across and two corners measured. */
@Composable
internal fun TornPage(stage: Stage, onEnd: () -> Unit) { val torn = remember { Torn.make(stage.rng) }; var line by remember { mutableStateOf<Pair<Offset, Int>?>(null) }; var trail by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }; var spot by remember { mutableStateOf<Offset?>(null) }; var read by remember { mutableStateOf(listOf<Int>()) }; var said by remember { mutableStateOf<String?>(null) }; val z = rememberEase(0.0, stage.still); val set = rememberGeo(); val sounds = LocalSounds.current; remember { stage.asked(); 0 }; var missed by remember { mutableStateOf(false) }
    val turned = torn.high - torn.low; val right = said == torn.answer
    /** The eight corners at the drawn line: at which of the two lines, where they start and how far round they go. */
    fun corners(g: Int): List<Triple<Int, Double, Int>> = listOf(torn.low, torn.high).flatMapIndexed { k, l -> val ds = listOf(g, g + 180, l + 180, l + 360).map { it.mod(360) }.sorted(); ds.indices.map { j -> Triple(k, ds[j].toDouble(), (ds[(j + 1) % 4] - ds[j]).mod(360)) } }
    fun tell(x: String) { said = x; val g = line; val nums = g?.let { l -> read.map { corners(l.second)[it].third } }; val bugs = HashMap<String, String>(); if (nums != null && nums.size == 2) if (nums[0] == nums[1]) bugs[Bug.PROVES] = EverMeet.NEVER else if (torn.never && x != EverMeet.NEVER) bugs[Bug.PROVES] = x; if (!torn.never) bugs[Bug.TOUCH] = EverMeet.NEVER
        stage.answered(Told("ever-meet", 0.65, torn.answer, bugs.filterValues { it != torn.answer }), x, guess = 0.33, look = Look.of(listOf(P.O, P.polar(3.0, torn.low.toDouble()), P.polar(3.0, torn.high.toDouble()) + P(0, 1.2)), marked = 0.0, closed = false), stage = 3, turned = 0.0); if (x == torn.answer) sounds.good() else sounds.thud(); z.walk(1.0, 2200) }
    Vale(if (said == null) "Do these two lines 'ever' meet, out past the torn page?" else if (torn.never) "They never meet: both slant alike." else "They meet off the '${torn.answer}' side, at a corner of ${abs(turned)}°.",
        if (said != null) (if (right) null else if (torn.never) "Any line across makes two equal corners." else "Any line across shows the same ${abs(turned)}°.") else if (missed) "Your line must cross both of them, on the page." else if (line == null) "You may draw 'one' line across them." else if (read.size < 2) "Tap a corner to measure it: ${2 - read.size} left." else "Those are your two corners.", WALNUT, Color(0xFFFFF3E2), Color(0xFFFFD27A), pad = {
        if (said == null) { if (line == null) Row2 { Card("Draw a line for me") { line = Offset.Zero to listOf(58, 71, 104, 118, 127).random(stage.rng); missed = false } } else Card("Rub the line out", on = read.isEmpty()) { line = null }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) { for ((x, s) in listOf("left" to "They meet off the left", EverMeet.NEVER to "They never meet", "right" to "They meet off the right")) Card(s, Modifier.weight(1f).fillMaxHeight(), size = 16f) { tell(x) } } }
        else Go("Go on", !z.busy, true, onClick = onEnd) }) { w, h -> val u = unit(h.value, 320f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val mid = Offset(size.width / 2, size.height / 2); val pw = min(size.width - 34 * u, 340 * u); val ph = min(size.height - 16 * u, 290 * u); val g = min(104 * u, ph * 0.36f)
        val lowAt = P(0.0, -g / u / 2.0); val highAt = P(0.0, g / u / 2.0); val meet = if (torn.never) null else org.navgurukul.geometry.core.geo.meet(lowAt, lowAt + P.polar(1.0, torn.low.toDouble()), highAt, highAt + P.polar(1.0, torn.high.toDouble()))
        val near = View(P.O, u); val far = if (meet == null) View(P.O, u * 0.3f) else View.of(listOf(lowAt, highAt, meet, meet * 1.12), size, 46 * u); val v = View.fly(near, far, z.f); val pl = v.plot(size)
        fun cross(k: Int, l: Pair<Offset, Int>): Offset? { val c = pl.at(if (k == 0) lowAt else highAt); val d = ray((if (k == 0) torn.low else torn.high).toDouble()); val e = ray(l.second.toDouble()); val at = mid + l.first; val den = d.x * e.y - d.y * e.x; if (abs(den) < 1e-3) return null; val q = at - c; val s = (q.x * e.y - q.y * e.x) / den; return c + d * s }
        fun draw(a: Offset, b: Offset) { val far0 = (b - a).getDistance(); if (far0 < 40 * u) return; val l = ((a + b) * 0.5f - mid) to (dirOf(b - a).roundToInt() % 180); val ok = (0..1).all { k -> val c = cross(k, l); c != null && abs(c.x - mid.x) < pw / 2 - 26 * u && abs(c.y - mid.y) < ph / 2 - 12 * u } && listOf(torn.low, torn.high).all { val x = abs(step(it.toDouble(), l.second.toDouble())) % 180; min(x, 180 - x) > 18 }
            if (ok) { line = l; missed = false; sounds.pop() } else missed = true }
        fun at(c: Triple<Int, Double, Int>): Offset? = line?.let { cross(c.first, it) }?.let { it + ray(c.second + c.third / 2.0) * seat(c.third.toDouble(), u, 20f, 34f, 60f) }
        fun measure(j: Int) { if (said == null && read.size < 2 && j !in read) { read = read + j; sounds.note(494.0, 160) } }
        Box(Modifier.fillMaxSize().testTag("scene").semantics { shows(TornSeen(torn, line != null, mid + Offset(-20 * u, ph * 0.44f), mid + Offset(28 * u, -ph * 0.44f))) }.finger({ said == null }, { x, by -> if (line == null) trail = ((trail?.first ?: (x - by)) to x) }, { x, tapped -> val tr = trail; trail = null; val l = line
            if (l == null) { if (!tapped && tr != null) draw(tr.first, tr.second) else { val s = spot; if (s == null) spot = x else { spot = null; draw(s, x) } } } else corners(l.second).withIndex().minByOrNull { (_, c) -> at(c)?.let { (it - x).getDistance() } ?: 1e9f }?.let { (j, c) -> if ((at(c)!! - x).getDistance() < 44 * u) measure(j) } })) {
            Canvas(Modifier.fillMaxSize()) { val s = v.k / u; val page = torn(mid.let { pl.at(P.O) }, pw * s, ph * s); translate(0f, 5 * u) { drawPath(page, Color(0x55000000)) }; drawPath(page, Color(0xFFFFFBF0)); val thin = (0.5f + 0.5f * s)
                for ((p, d) in listOf(lowAt to torn.low, highAt to torn.high)) { val c = pl.at(p); val e = ray(d.toDouble()); if (z.f > 0) within(c, e)?.let { (a, b) -> drawLine(Color(0xFFFFE2B0).copy(alpha = z.f), c + e * a, c + e * b, 2.6f * u, StrokeCap.Round, dashes(8 * u, 6 * u)) }; val r = pw * 0.5f * s / abs(e.x); drawLine(PENCIL, c - e * (r * 0.965f), c + e * (r * 0.965f), 4.2f * u * thin, StrokeCap.Round) }
                trail?.let { (a, b) -> drawLine(PENCIL.copy(alpha = 0.6f), a, b, 3 * u, StrokeCap.Round) }; spot?.let { drawCircle(PENCIL, 5 * u, it) }
                line?.let { l -> if (z.f < 0.35f) { val a = cross(0, l)!!; val b = cross(1, l)!!; val e = (b - a) * (1 / (b - a).getDistance()); drawLine(PENCIL, a - e * (34 * u), b + e * (34 * u), 3f * u, StrokeCap.Round)
                    for ((j, c) in corners(l.second).withIndex()) { val m = at(c)!!; if (j in read) { val o = cross(c.first, l)!!; drawArc(PENCIL, -c.second.toFloat(), -c.third.toFloat(), false, o - Offset(22 * u, 22 * u), Size(44 * u, 44 * u), style = Stroke(2.2f * u)); plate(set, "${c.third}°", o + ray(c.second + c.third / 2.0) * seat(c.third.toDouble(), u, 21f, 46f, 74f), 18f, Color.White, PENCIL) } else if (read.size < 2 && said == null) { drawCircle(Color.White, 9 * u, m); drawCircle(PENCIL, 9 * u, m, style = Stroke(1.8f * u)) } } } }
                if (z.f > 0.95f) { if (meet != null) { val c = pl.at(meet); drawCircle(Color(0xFFFFB3D0), 20 * u, c, style = Stroke(3 * u)); plate(set, "${abs(turned)}°", c + Offset(0f, 40 * u), 19f, Dawn.gap, Color.Transparent, Color.White) } else for (x in listOf(-330.0, 330.0)) { val c = pl.at(P(x, 0.0)); val e = ray(torn.low + 90.0) * (g * s * abs(kotlin.math.cos(torn.low * RADF)) / 2); val o = pl.at(P.O) + ray(torn.low.toDouble()) * ((c - pl.at(P.O)) dot ray(torn.low.toDouble())); drawLine(Color(0xFFFF8DB8), o - e, o + e, 3 * u, StrokeCap.Round) } } }
            line?.let { l -> if (said == null && read.size < 2) for ((j, c) in corners(l.second).withIndex()) if (j !in read) QuietSpot("Measure a corner of the ${if (c.first == 0) "lower" else "upper"} line, ${j % 4 + 1} of 4", at(c)!!, 30.dp) { measure(j) } } } } }
/** A page torn at its left and right edges. */
private val CUT = floatArrayOf(0f, 0.6f, 0.15f, 0.9f, 0.4f, 1f, 0.2f, 0.7f, 0.05f, 0.8f, 0.3f, 0.95f, 0.5f, 0.1f, 0.6f)
private fun torn(c: Offset, w: Float, h: Float) = shaped { val n = 14; val cut = CUT; moveTo(c.x - w / 2 + cut[0] * w * 0.03f, c.y - h / 2); lineTo(c.x + w / 2 - cut[3] * w * 0.03f, c.y - h / 2); for (i in 1..n) lineTo(c.x + w / 2 - cut[(i + 3) % 15] * w * 0.03f, c.y - h / 2 + h * i / n); for (i in n downTo 0) lineTo(c.x - w / 2 + cut[i] * w * 0.03f, c.y - h / 2 + h * i / n); close() }

/** A road piece with a corner of [c] degrees on its left or right, for someone who drives along it. */
private class Bit(val c: Int, val left: Boolean) { val name get() = "$c° on its ${if (left) "left" else "right"}"; val key get() = "$c ${if (left) "left" else "right"}" }

/** The road bends once. Which second piece sets it straight again, and which sends it back? */
@Composable
internal fun BendTwice(stage: Stage, onEnd: () -> Unit) { val task = remember { TwoBends.make(stage.rng) }; val bits = remember { listOf(Bit(task.c, true), Bit(task.c, false), Bit(180 - task.c, true), Bit(180 - task.c, false)).shuffled(stage.rng) }; val turns = remember { List(4) { stage.rng.nextInt(0, 360).toDouble() } }; val head = remember { val z = stage.pose(); z.pose(listOf(P(0, 0), P(3, 0)), stage.rng, closed = false).let { (it[1] - it[0]).dir } }
    var part by remember { mutableIntStateOf(0) }; var pick by remember(part) { mutableStateOf<Int?>(null) }; var laid by remember(part) { mutableStateOf(false) }; val go = rememberEase(0.0, stage.still, part); val sounds = LocalSounds.current; val set = rememberGeo(); val goal = if (part == 0) task.same else task.back; val chosen = pick?.let { bits[it] }; val right = chosen != null && chosen.c == goal.first && chosen.left == goal.second; remember(part) { stage.asked(); 0 }
    fun lay() { val x = chosen ?: return; laid = true; val key = "${goal.first} ${if (goal.second) "left" else "right"}"; val bugs = if (part == 0) mapOf(Bug.ADD to "${180 - task.c} right") else mapOf(Bug.EQUAL to "${task.c} left"); stage.answered(Told("other-corner", if (part == 0) 0.35 else 0.5, key, bugs.filterValues { it != key }), x.key, guess = 0.25, look = Look.of(listOf(P.polar(3.0, head + 180), P.O, P.polar(3.0, head + (180 - task.c) * (if (task.left) 1 else -1))), closed = false), stage = 3, turned = norm(head).let { min(it, 360 - it) }); go.walk(1.0, 1100) { if (right) sounds.good() else sounds.thud() } }
    val end = chosen?.let { task.ends(it.c, it.left) }?.let { min(it, 360 - it) }?.roundToInt()
    Vale(if (laid) (if (right) (if (part == 0) "The same way as at the start: the first and last parts are 'parallel'." else "Straight back, and 'parallel' to where it came from.") else if (end == 0) "That sends it on in the 'first' direction, not back." else if (end == 180) "That sends it straight 'back', not on." else "Now it runs '$end°' away from the first direction.") else if (part == 0) "Which second piece sends this road on in its 'first' direction?" else "And which piece sends it 'straight back', the opposite way?",
        if (!laid) (if (chosen == null) "The pieces lie about in any position." else "You chose ${chosen.name}.") else if (right) null else "It needs ${goal.first}° on its ${if (goal.second) "left" else "right"}.", MOSS, Color(0xFF24301A), Color(0xFF7A3200), pad = {
        if (!laid) { for (row in 0..1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (k in row * 2..row * 2 + 1) { val x = bits[k]; Press({ pick = k; sounds.pop() }, Modifier.weight(1f).height(84.dp).semantics { selected = pick == k; contentDescription = "A piece with ${x.c} degrees on its ${if (x.left) "left" else "right"}" }, color = if (pick == k) Color(0xFFFFE9B0) else Color(0xFFF6F8EE), shape = RoundedCornerShape(14.dp), border = if (pick == k) Dawn.brassDark else Color(0x33203040), borderWidth = if (pick == k) 2.dp else 1.dp) { Canvas(Modifier.fillMaxSize()) { val c = Offset(size.width / 2, size.height / 2); road(listOf(c - ray(turns[k]) * (31 * density), c, c + ray(turns[k] + (180 - x.c) * (if (x.left) 1 else -1)) * (31 * density)).let { ps -> val m = Offset((ps.minOf { it.x } + ps.maxOf { it.x }) / 2, (ps.minOf { it.y } + ps.maxOf { it.y }) / 2); ps.map { it - m + c - Offset(24 * density, 0f) } }, x.left, x.c, density * 0.8f); plate(set, "${x.c}°", Offset(size.width - 34 * density, size.height / 2), 18f, Color.White, Dawn.soft) } } } }
            Go("Lay it", pick != null) { lay() } }
        else Go("Go on", !go.busy) { if (part == 0) part = 1 else onEnd() } }) { w, h -> val u = unit(h.value, 260f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }
        Canvas(Modifier.fillMaxSize().semantics { shows(task) }) { val h1 = head; val h2 = h1 + (180 - task.c) * (if (task.left) 1 else -1); val h3 = if (chosen != null && laid) h2 + (180 - chosen.c) * (if (chosen.left) 1 else -1) else h2; val a = P.O; val b = a + P.polar(100.0, h1); val c = b + P.polar(86.0, h2); val e = c + P.polar(100.0, h3)
            val v = View.of(listOf(a, b, c) + if (laid) listOf(e) else emptyList(), size, 34 * u).let { View(it.mid, min(it.k, 1.25f * u)) }; val p = v.plot(size); val ps = listOf(a, b, c).map { p.at(it) }; road(ps, task.left, task.c, u, last = !laid); plate(set, "${task.c}°", p.at(b) + ray(h1 + 180 - (if (task.left) 1 else -1) * task.c / 2.0) * seat(task.c.toDouble(), u, 24f, 40f), 18f, Color.White, Dawn.soft)
            fun way(x: Offset, y: Offset, col: Color, left: Boolean) { val dd = (y - x) * (1 / (y - x).getDistance()); val n = Offset(dd.y, -dd.x) * (if (left) -1f else 1f); // on the side away from the corner's number
                val m = mix(x, y, 0.5f) + n * (20 * u); drawLine(col, m - dd * (24 * u), m + dd * (24 * u), 3.4f * u, StrokeCap.Round); for (k in -1..1 step 2) drawLine(col, m + dd * (24 * u), m + dd * (14 * u) + n * (k * 8 * u), 3.4f * u, StrokeCap.Round) }
            if (!laid) way(p.at(a), p.at(b), Color(0xFF24301A), task.left); if (!laid) drawCircle(Color(0xFF24301A), 13 * u, p.at(c), style = Stroke(2.4f * u, pathEffect = dashes(5 * u, 5 * u)))
            else { road(listOf(p.at(c) - ray(h2) * (2 * u), p.at(c), mix(p.at(c), p.at(e), go.f)), chosen!!.left, chosen.c, u, mark = go.f > 0.5f); val col = if (right) Color(0xFF1F6F4A) else Dawn.gap; if (go.f > 0.98f) { way(p.at(a), p.at(b), col, task.left); way(p.at(c), p.at(e), col, chosen.left) } } } } }
/** A road through [ps], with an arrow at its end and its corner marked on the left or the right. */
private fun DrawScope.road(ps: List<Offset>, left: Boolean, c: Int, u: Float, last: Boolean = true, mark: Boolean = true) { val path = shaped { moveTo(ps[0].x, ps[0].y); for (p in ps.drop(1)) lineTo(p.x, p.y) }; val back = dirOf(ps[0] - ps[1]); if (mark) { val from = if (left) back - c else back; drawArc(Dawn.gap.copy(alpha = 0.32f), -from.toFloat(), -c.toFloat(), true, ps[1] - Offset(25 * u, 25 * u), Size(50 * u, 50 * u)); drawArc(Dawn.gap, -from.toFloat(), -c.toFloat(), false, ps[1] - Offset(25 * u, 25 * u), Size(50 * u, 50 * u), style = Stroke(2.2f * u)) }
    drawPath(path, Color(0xFF4A4F45), style = Stroke(12 * u, join = StrokeJoin.Round)); drawPath(path, Color(0xFFF4E9A8), style = Stroke(1.8f * u, pathEffect = dashes(8 * u, 7 * u))); if (last) { val e = ps.last(); val d = ray(dirOf(ps[ps.size - 1] - ps[ps.size - 2])); val n = Offset(d.y, -d.x); drawPath(shaped { val t = e + d * (15 * u); moveTo(t.x, t.y); (e + n * (11 * u)).let { lineTo(it.x, it.y) }; (e - n * (11 * u)).let { lineTo(it.x, it.y) }; close() }, Color(0xFF4A4F45)) } }

/** What a test may want to know about the shelves: where the basket is, and where it can hang. */
internal class ShelfSeen(val task: Leaning, val basket: Offset, val spots: Map<String, Offset>)
private val WALL = Brush.verticalGradient(listOf(Color(0xFFF7E6DC), Color(0xFFEBCFC0))); private val CLOTH = Color(0xFFF7F6EF); private val CLOTHS = Color(0xFFBBD0E4); private val WICKER = Color(0xFFD9A45B); private val CANE = Color(0xFF7A4E1C)

/** A ladder stands against three shelves. Two are under a cloth, with one number pinned beside the ladder. A ball will roll off the one that leans: the basket has to hang under the right end. */
@Composable
internal fun BallShelf(stage: Stage, onEnd: () -> Unit) { val task = remember { Leaning.make(stage.rng) }; var at by remember { mutableStateOf<String?>(null) }; var hand by remember { mutableStateOf<Offset?>(null) }; var held by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<String?>(null) }; val lift = rememberEase(0.0, stage.still); val roll = rememberEase(0.0, stage.still)
    val sounds = LocalSounds.current; val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake); remember { stage.asked(); 0 }; val ink = Color(0xFF3B2A1A); val right = said == task.answer; val b = 180.0 - task.level
    val places = listOf(Place.AL, task.at2, task.at3); val sizes = listOf(task.level, task.c2, task.c3); val ts = List(3) { reading(places[it], sizes[it]).toDouble() }; val low = task.shelf - 1; val off = if (task.rolls == "left") -1 else 1
    fun hang(x: String) { if (said == null) { at = x; sounds.pop() } }
    Vale(if (said == null) "Shelf 1 is 'level', but one hidden shelf leans, and its ball rolls off." else "Shelf ${task.shelf} leans '${abs(task.off)}°', so its ball rolls '${task.rolls}'.", if (said == null) "Hang the basket where the ball will fall." else "A level shelf makes ${task.needs}° there, not ${task.has}°.", WALL, ink, Color(0xFF9A3412), pad = {
        if (said == null) Go("Lift the cloths", at != null) { val x = at!!; said = x; stage.answered(Told("which-fleet", 0.6, task.answer, task.byNumbers?.let { mapOf(Bug.EQUAL to it) }?.filterValues { it != task.answer } ?: emptyMap()), x, guess = 0.25, look = lookOf(b, task.level.toDouble(), others = 1), stage = 3, turned = 0.0)
            lift.walk(1.0, 800) { roll.walk(1.0, 1900) { if (x == task.answer) sounds.good() else sounds.thud() } } }
        else Go("Go on", !lift.busy && !roll.busy && roll.goal > 0.5, onClick = onEnd) }) { w, h -> val u = unit(h.value, 390f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }; val cx = size.width / 2; val gap = min(126 * u, size.height * 0.28f); val top = size.height / 2 - 20 * u
        // The top shelf is the longest, so that a ball from up there misses the basket under the one below.
        val half = listOf(92f, 84f, 122f); val feet = List(3) { Offset(cx, top) + ray(b) * ((it - 1) * gap / sin(b)) }; fun end(k: Int, side: Int) = feet[k] + ray(b + ts[k] + if (side < 0) 0.0 else 180.0) * abs(cx + side * half[k] * u - feet[k].x)
        val spots = remember(size) { listOf(1, 2).flatMap { k -> listOf(-1, 1).map { "${k + 1} ${if (it < 0) "left" else "right"}" to Offset(cx + it * (half[k] + 23) * u, feet[k].y + 34 * u) } }.toMap() }; val home = Offset(cx, size.height - 26 * u); val basket = hand ?: at?.let { spots.getValue(it) } ?: home
        val wicker = remember(u) { wicker(u) }; val m = 9; val drapes = remember(size) { List(2) { i -> val wide = 2 * (half[i + 1] + 7) * u; val step = wide / m; Path().apply { lineTo(wide, 0f); lineTo(wide, 44 * u); for (j in 0 until m) quadraticTo(wide - step * (j + 0.5f), 57 * u, wide - step * (j + 1), 44 * u); close() } } }
        fun near(p: Offset, r: Float) = spots.minBy { (_, s) -> (s - p).getDistance() }.takeIf { (it.value - p).getDistance() < r * u }?.key
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(ShelfSeen(task, basket, spots)); contentDescription = (0..2).joinToString(" ") { "Shelf ${it + 1}${if (it == 0) ", which is level" else ""}: ${places[it].onLadder()}, the corner is ${sizes[it]} degrees." } }.finger({ p -> held = (p - basket).getDistance() < 62 * u; said == null }, { _, by -> if (held) hand = (hand ?: basket) + by },
            { p, tapped -> val x = if (tapped) near(p, 48f) else hand?.let { near(it, 74f) }; if (x != null) hang(x) else if (!tapped && held) at = null; hand = null; held = false })) {
            Canvas(Modifier.fillMaxSize()) { val up = lift.f; val q = roll.f; val n = 14 * u // from the middle of a shelf to the middle of a ball on it
                fun ball(c: Offset) { drawCircle(Dawn.two, 9 * u, c); drawCircle(Color.White.copy(alpha = 0.75f), 3 * u, c - Offset(3 * u, 3 * u)) }
                drawLine(CANE.copy(alpha = 0.35f), Offset(0f, size.height - 3 * u), Offset(size.width, size.height - 3 * u), 6 * u)
                for (k in 0..2) { lane(Skin.SHELVES, feet[k], b + ts[k], u, abs(cx - half[k] * u - feet[k].x), abs(cx + half[k] * u - feet[k].x)); plateless(set, "${k + 1}", Offset(cx - (half[k] + 23) * u, feet[k].y - 5 * u), 20f, ink) }
                // Balls that lie still.
                val side = if (task.level > 90) 1 else -1; ball(Offset(cx + side * 74 * u, feet[0].y - n)); if (up > 0f) (3 - low).let { k -> ball(Offset(cx + (if (places[k].left) 1 else -1) * (half[k] - 24) * u, feet[k].y - n)) }
                // The one that does not.
                if (up > 0f) { val a = end(low, -off); val e = end(low, off); val d = (e - a) * (1 / (e - a).getDistance()); val nn = Offset(d.y, -d.x).let { if (it.y > 0) -it else it } * n; val from = a + d * (24 * u) + nn; val lip = e + d * (7 * u) + nn; val under = spots.getValue(task.answer); val s = (q / 0.72f).coerceAtMost(1f); val f = ((q - 0.72f) / 0.28f).coerceIn(0f, 1f); val land = if (right) under.y - 15 * u else size.height - 15 * u
                    ball(if (f <= 0f) mix(from, lip, s * s) else Offset(lip.x + (under.x - lip.x) * f, lip.y + (land - lip.y) * f * f)) }
                // The cloths, which are drawn up out of the way.
                if (up < 1f) for (k in 1..2) { val step = 2 * (half[k] + 7) * u / m; val path = drapes[k - 1]
                    translate(cx - (half[k] + 7) * u, feet[k].y - 24 * u - up * 34 * u) { drawPath(path, CLOTH.copy(alpha = 1 - up)); for (i in 0 until m) drawLine(CLOTHS.copy(alpha = 1 - up), Offset(step * (i + 0.5f), 3 * u), Offset(step * (i + 0.5f), 47 * u), 5 * u); drawPath(path, Color(0xFF6D88A3).copy(alpha = 1 - up), style = Stroke(1.6f * u, join = StrokeJoin.Round)) } }
                // A spirit level lies on the first shelf, its bubble in the middle.
                val c = Offset(cx + side * 38 * u, feet[0].y - 10 * u); drawRoundRect(Color(0xFFE9B93A), c - Offset(22 * u, 5.5f * u), Size(44 * u, 11 * u), androidx.compose.ui.geometry.CornerRadius(3 * u)); drawRoundRect(Color(0xFFCDEB8B), c - Offset(9 * u, 3.4f * u), Size(18 * u, 6.8f * u), androidx.compose.ui.geometry.CornerRadius(3.4f * u)); drawCircle(Color.White, 2.6f * u, c); for (i in -1..1 step 2) drawLine(ink, c + Offset(4.6f * i * u, -3.4f * u), c + Offset(4.6f * i * u, 3.4f * u), 1.2f * u)
                crossing(Skin.SHELVES, feet[1], b, u)
                for (k in 0..2) { val p = places[k]; val deg = p.by(ts[k]); val far = b + p.middle(ts[k]); fan(feet[k], b + p.from(ts[k]), deg, 31 * u, p.kind, u); plate(set, "${sizes[k]}°", feet[k] + ray(far) * seat(deg, u, 24f, 48f), 18f, Color.White, Dawn.kind(p.kind)) }
                if (said == null) for ((x, s) in spots) if (x != at || hand != null) { basket(wicker, s, u, true); if (at == null && !held) beckon(s, u, t.value + s.x / 90f, CANE) }
                basket(wicker, basket, u, false) }
            if (said == null) for ((x, s) in spots) QuietSpot("Basket under the ${x.substringAfter(' ')} end of shelf ${x.substringBefore(' ')}", s) { hang(x) } } } }
/** A cane basket, or the dashed place where one can hang. */
private fun wicker(u: Float) = Path().apply { moveTo(-21 * u, -12 * u); lineTo(21 * u, -12 * u); lineTo(15 * u, 12 * u); lineTo(-15 * u, 12 * u); close() }
private fun DrawScope.basket(p: Path, at: Offset, u: Float, ghost: Boolean) = translate(at.x, at.y) { val c = Offset.Zero; val a = 21 * u; val e = 15 * u; val h = 12 * u
    if (ghost) { drawPath(p, Color.White.copy(alpha = 0.55f)); drawPath(p, CANE.copy(alpha = 0.8f), style = Stroke(1.8f * u, pathEffect = dashes(5 * u, 4 * u))); return@translate }
    drawPath(p, WICKER); for (i in -2..2) drawLine(CANE.copy(alpha = 0.55f), Offset(c.x + i * a / 2.6f, c.y - h), Offset(c.x + i * e / 2.6f, c.y + h), 1.6f * u); drawLine(CANE.copy(alpha = 0.55f), Offset(c.x - 18 * u, c.y), Offset(c.x + 18 * u, c.y), 1.6f * u); drawPath(p, CANE, style = Stroke(2 * u, join = StrokeJoin.Round)); drawLine(CANE, Offset(c.x - a - 2 * u, c.y - h), Offset(c.x + a + 2 * u, c.y - h), 4 * u, StrokeCap.Round) }
private fun sin(deg: Double) = kotlin.math.sin(deg * RADF).toFloat()
