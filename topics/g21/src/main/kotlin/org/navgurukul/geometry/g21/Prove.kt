package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// Three places that look like none of the practice. No hints, nothing to cut with.

internal val LAWN = Q(Make.PUSH, 0.62, "336", mapOf(Bug.SLANT to "334"), Task.Push(2.0, Slant(5.0, 12.0, 13.0), false), "", "m²", emptyList(), 3)
internal val WRIGGLE = Q(Make.PUSH, 0.68, "same", mapOf(Bug.LONGER to "less"), Task.Push(2.0, Slant(5.0, 12.0, 13.0), false), "", "", emptyList(), 3)
internal val THREADS = Q(Make.TRI, 0.66, "2700", mapOf(Bug.HALF to "5400"), Task.Tri(90.0, 60.0, 30.0, null, null), "", "cm²", emptyList(), 3)
internal val NAIL = Q(Make.TRI, 0.66, "no", emptyMap(), Task.Tri(90.0, 60.0, 30.0, null, null), "", "", emptyList(), 3)
internal val FENCE = Q(Make.TRI, 0.60, "half-way", mapOf(Bug.LONGER to "even fence"), Task.Tri(10.0, 7.0, 2.0, null, null), "", "", emptyList(), 3)
internal val ALIKE = Q(Make.TRI, 0.60, "no", emptyMap(), Task.Tri(10.0, 7.0, 2.0, null, null), "", "", emptyList(), 3)

@Composable
internal fun Proving(stage: Stage) = when (remember { stage.rng.nextInt(3) }) { 0 -> Lawn(stage); 1 -> Threads(stage); else -> Sisters(stage) }

private val green = down(Color(0xFFDDEFC8), Color(0xFFC5E0A4), Color(0xFFAFD08A)); private val wood = down(Color(0xFF5C3A28), Color(0xFF744A32), Color(0xFF573423)); private val dusk = down(Color(0xFFFCE6C8), Color(0xFFF7D3A4), Color(0xFFE9BB85))
private val one = Path(); private val two = Path()
/** How far the wriggling path stands across at height [y]. */
internal fun wriggle(y: Double) = 14 + 4.5 * sin(y * 2 * PI / 12) + 1.8 * sin(y * 4 * PI / 12 + 1)
/** A path across the lawn, 2 m along every level line: straight, wriggling, or put upright. */
internal fun pathAcross(wild: Boolean, k: Double): List<P> { val ys = List(41) { it * 12.0 / 40 }; fun x(y: Double) = (if (wild) wriggle(y) else 12 + 5 * y / 12) * (1 - k) + 14 * k
    return ys.map { P(x(it), it) } + ys.reversed().map { P(x(it) + 2, it) } }

@Composable
private fun Lawn(stage: Stage) { var step by remember { mutableStateOf("ask") }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var second by remember { mutableStateOf("") }; val sounds = LocalSounds.current; LaunchedEffect(step) { if (step == "ask" || step == "wild") stage.asked() }; val ps = remember { box(30.0, 12.0) }
    val say = when (step) { "ask" -> "A path slants across this lawn. How many m² of 'grass' are left?"; "told" -> if (given == LAWN.answer) "Yes, '336 m²'. Slid upright, the path is a strip '2\u00A0×\u00A012'." else "Slid upright, the path is a strip '2\u00A0×\u00A012'. So '336 m²' is left, not ${nice(given.toDouble())}."; "wild" -> "This one wriggles, yet is 2 m along any 'level' line. How much 'grass' now?"; else -> (if (second == "same") "Yes, the 'same': slide" else "The 'same': slide") + " every thin layer home, and the path is '2\u00A0×\u00A012' again." }
    val run by rememberRun(if (step == "told" || step == "end") step else null, stage.still, 1500); val wild = step == "wild" || step == "end"
    Place(say, green, high = 182, pad = { when (step) { "ask" -> Keys(typed, { typed = it }, "m²") { t -> given = t; stage.answered(LAWN, t, right(t, LAWN.answer), stage = 3, turned = 0.0, look = lookAt(ps)); if (right(t, LAWN.answer)) sounds.good() else sounds.pop(); step = "told" }
        "told" -> { Sum("30 × 12 − 2 × 12 = '336 m²'"); Go("Go on") { step = "wild" } }; "wild" -> Reach { for ((id, n) in listOf("more" to "More", "less" to "Less", "same" to "The same")) Pick(n) { second = id; stage.answered(WRIGGLE, id, guess = 0.33, stage = 3, turned = 0.0, look = lookAt(ps)); if (id == "same") sounds.good() else sounds.pop(); step = "end" } }
        else -> Go("Go on") { stage.done(Keepsake("A path or a strip can slant or wriggle. What counts is its width along the 'base' and its height 'square-on'.", "b × h", "A path 2 m along the edge of a lawn 12 m deep: 24 m²")) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(ps, Rect(40 * d, 40 * d, w - 26 * d, h - 40 * d)) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val tufts = remember { val r = Random(6); List(90) { P(r.nextDouble() * 30, r.nextDouble() * 12) } }
        // Trees stand round the lawn, seen from above, clear of everything that is written.
        val trees = remember(w, h) { val r = Random(9); val top = v.at(0.0, 12.0).y - 62 * d; val low = v.at(0.0, 0.0).y + 66 * d; ArrayList<Pair<Offset, Float>>().apply { for ((from, to) in listOf(6 * d to top, low to h - 6 * d)) { val n = ((to - from) / (54 * d)).toInt(); for (row in 0 until n) for (col in 0..5) if (r.nextInt(10) < 7) { val z = (15 + 11 * r.nextFloat()) * d; val y = from + (to - from) * (row + 0.5f) / n + (r.nextFloat() - 0.5f) * 14 * d; if (y + z < to && y - z > from) add(Offset(w * (col + 0.5f) / 6 + (r.nextFloat() - 0.5f) * 22 * d, y) to z) } } } }
        Canvas(Modifier.fillMaxSize().testTag("lawn").semantics { contentDescription = "A lawn 30 metres by 12, from above. " + if (wild) "A wriggling path crosses it, 2 metres wide along every level line." else "A straight slanting path crosses it. It takes 2 metres of each long side, and each of its edges is 13 metres." }) { val k = ease(run).toDouble()
            for ((q, z) in trees) { drawCircle(Color(0xFF3F6E1D).copy(alpha = 0.22f), z * 1.02f, q + Offset(5 * d, 7 * d)); drawCircle(Color(0xFF5C9A3C), z, q); drawCircle(Color(0xFF78B552), z * 0.72f, q - Offset(z * 0.14f, z * 0.18f)); drawCircle(Color(0xFF9ACB70), z * 0.36f, q - Offset(z * 0.28f, z * 0.36f)) }
            one.lay(v, ps); sheet(one, d, Color(0xFF7DB84A), Color(0xFF3F6E1D)); clipPath(one) { for (i in 0..14) if (i % 2 == 0) { val a = v.at(i * 2.0, 12.0); drawRect(Color.White.copy(alpha = 0.08f), a, Size(v.u * 2, v.u * 12)) }; for (p in tufts) { val q = v.at(p); drawLine(Color(0xFF4E8527), q, q + Offset(-1.5f * d, -4 * d), 1.4f * d); drawLine(Color(0xFFB7DE86), q, q + Offset(1.5f * d, -4 * d), 1.4f * d) } }
            if (k > 0) { two.lay(v, pathAcross(wild, 0.0)); drawPath(two, Color(0xFF3F6E1D).copy(alpha = 0.6f), style = Stroke(1.5f * d, pathEffect = dashes.fine)) }
            two.lay(v, pathAcross(wild, k)); drawPath(two, Color(0xFFF2DDB5)); drawPath(two, Color(0xFF8D6B3A), style = Stroke(2 * d, join = StrokeJoin.Round)); if (k > 0) for (i in 1..11) { val x = (if (wild) wriggle(i.toDouble()) else 12 + 5 * i / 12.0) * (1 - k) + 14 * k; drawLine(Color(0xFF8D6B3A).copy(alpha = 0.5f), v.at(x, i.toDouble()), v.at(x + 2, i.toDouble()), 1.2f * d) }
            label(set, "30 m", v.at(24.0, 0.0) + Offset(0f, 18 * d), d, Hue.along); label(set, "12 m", v.at(0.0, 6.0) + Offset(-18 * d, 0f), d, Hue.up)
            val x0 = if (wild) wriggle(0.0) * (1 - k) + 14 * k else 12 + 2 * k; val x1 = if (wild) wriggle(12.0) * (1 - k) + 14 * k else 17 - 3 * k; for ((x, y, s) in listOf(Triple(x0, 0.0, 1), Triple(x1, 12.0, -1))) { span(v.at(x, y), v.at(x + 2, y), 9 * d * s, d, Hue.along); label(set, "2 m", v.at(x + 1, y) + Offset(0f, 24 * d * s), d, Hue.along, size = 14f) }
            if (!wild && k <= 0) label(set, "13 m", v.at(17.4, 6.0) + Offset(24 * d, 0f), d, Hue.ink, size = 15f) else if (wild && k <= 0) { val y = 4.0; val x = wriggle(y); span(v.at(x, y), v.at(x + 2, y), 0f, d, Hue.along); label(set, "2 m", v.at(x + 2, y) + Offset(22 * d, 0f), d, Hue.along, size = 14f) } } } }

@Composable
private fun Threads(stage: Stage) { var step by remember { mutableStateOf("ask") }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var second by remember { mutableStateOf("") }; var nail by remember { mutableStateOf(P(32.0, 41.0)) }; var moved by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; LaunchedEffect(step) { if (step == "ask" || step == "move") stage.asked() }; val ps = remember { box(90.0, 60.0) }
    val say = when (step) { "ask" -> "Threads run from a nail to each corner. How many cm² are 'red'?"; "told" -> if (given == THREADS.answer) "Yes, '2,700 cm²'. The two 'heights' make 60, so red is 'half' of it all." else "The two red 'heights' make 60. So red is 'half' of 90 × 60: '2,700 cm²'."; "move" -> "The nail is knocked to 'another' place. Is there as much red as before?"
        else -> if (moved) "Wherever the nail is, the two 'heights' make 60. Red stays '2,700'." else (if (second == "no") "Yes, just as much. " else "Just as much, in fact. ") + "Pull the nail about and 'watch'." }
    Place(say, wood, light = true, high = 182, pad = { when (step) { "ask" -> Keys(typed, { typed = it }, "cm²") { t -> given = t; stage.answered(THREADS, t, right(t, THREADS.answer), stage = 3, turned = 0.0, look = lookAt(ps)); if (right(t, THREADS.answer)) sounds.good() else sounds.pop(); step = "told" }
        "told" -> { Sum("90 × 60 ÷ 2 = '2,700 cm²'"); Go("Go on") { step = "move"; nail = P(66.0, 14.0) } }; "move" -> Reach { for ((id, n) in listOf("more" to "More red", "less" to "Less red", "no" to "Just as much")) Pick(n) { second = id; stage.answered(NAIL, id, guess = 0.33, stage = 3, turned = 0.0, look = lookAt(ps)); if (id == "no") sounds.good() else sounds.pop(); step = "end" } }
        else -> { Reach { Sum("top ${nice(Math.round(45 * (60 - nail.y)).toDouble())}", size = 16); Sum("bottom ${nice(2700.0 - Math.round(45 * (60 - nail.y)))}", size = 16) }; Go("Go on") { stage.done(Keepsake("Triangles that stand on two facing sides of a box fill 'half' of it, wherever their tips meet.", "b × h ÷ 2", "A cloth 90 by 60: 2,700 cm² of it red")) } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(ps, Rect(40 * d, 26 * d, w - 26 * d, h - 40 * d)) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val end = step == "end"; val grab = remember { arrayOf(P(0.0, 0.0), P(0.0, 0.0)) }; fun put(p: P) { nail = P(p.x.coerceIn(3.0, 87.0), p.y.coerceIn(3.0, 57.0)); moved = true }
        Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = "A cloth 90 centimetres wide and 60 high. Four threads meet at a nail. The top and bottom pieces are red." }.fingerFor(step, onDown = { p -> grab[0] = v.back(p); grab[1] = nail; end }, onMove = { p, _ -> put(grab[1] + v.back(p) - grab[0]) }, onUp = { p, tap -> if (tap) put(v.back(p)) })) {
            for (i in 0..5) drawLine(Color(0xFF3E2418).copy(alpha = 0.4f), Offset(0f, h * (i + 0.5f) / 6), Offset(w, h * (i + 0.4f) / 6), 1.5f * d); one.lay(v, ps); sheet(one, d, Color(0xFFFFF3DA), Color(0xFF6B1A2C), 0.2f)
            for (t in listOf(listOf(ps[0], ps[1], nail), listOf(ps[2], ps[3], nail))) { two.lay(v, t); drawPath(two, Color(0xFFD7263D)) }; for (i in 0..14) { val x = 90.0 * (i + 0.5) / 15; for (y in listOf(1.2, 58.8)) drawCircle(Color(0xFFFFE3A0), 1.8f * d, v.at(x, y)) }
            for (p in ps) { drawLine(Color.White, v.at(p), v.at(nail), 2.2f * d) }; if (step == "told" || end) { for (y in listOf(0.0, 60.0)) { drawLine(Color.White, v.at(nail), v.at(nail.x, y), 2.4f * d, pathEffect = dashes.fine); label(set, if (end) nice(Math.round(abs(nail.y - y)).toDouble()) else if (y == 0.0) "part of 60" else "the rest", mix(v.at(nail), v.at(nail.x, y), 0.55f), d, Hue.up, size = 14f) } }
            val n = v.at(nail); drawCircle(Color.Black.copy(alpha = 0.3f), 9 * d, n + Offset(2 * d, 3 * d)); drawCircle(Color(0xFFB9C0C6), 8 * d, n); drawCircle(Color.White, 3 * d, n - Offset(2 * d, 2 * d)); if (end) drawCircle(Color.White, 15 * d, n, style = Stroke(2 * d))
            label(set, "90 cm", v.at(45.0, 0.0) + Offset(0f, 18 * d), d, Hue.along); label(set, "60 cm", v.at(0.0, 30.0) + Offset(-16 * d, 0f), d, Hue.up, size = 14f) }
        if (end) for (p in listOf(P(15.0, 50.0), P(75.0, 30.0))) QuietSpot("Nail to ${nice(p.x)} along, ${nice(p.y)} up", v.at(p)) { put(p) } } }

/** The field: a tree, a well and a hut. */
internal val FIELD = listOf(P(0.0, 0.0), P(9.0, 1.0), P(2.4, 6.4))
/** Where a fence would end that gives both sisters as long a way 'round': not where the shares are equal. */
internal val EVEN = FIELD.let { (a, b, c) -> ((a far c) + (b far c) - (a far b)) / 2 / (b far c) }

@Composable
private fun Sisters(stage: Stage) { var step by remember { mutableStateOf("ask") }; var k by remember { mutableStateOf(0.18) }; var moved by remember { mutableStateOf(false) }; var second by remember { mutableStateOf("") }; val sounds = LocalSounds.current; LaunchedEffect(step) { if (step != "end") stage.asked() }
    // Corner A looks across at the side from B to C.
    val ps = FIELD; val (a, b, c) = ps; val f = b + (c - b) * k; var good by remember { mutableStateOf(false) }
    val sat = remember { stage.sit(ps) }; val slack = 0.5 * stage.slack(org.navgurukul.geometry.core.learn.Sense.LENGTH, 0.5)
    fun fenced() { val half = abs(k - 0.5) <= slack.coerceIn(0.05, 0.07); good = half; val even = abs(k - EVEN) < 0.045; stage.answered(FENCE, if (half) "half-way" else if (even) "even fence" else "at ${tenth(k)}", half, guess = 0.2, stage = 3, look = lookAt(ps, sat.turn), turned = turned(sat.turn)); if (half) sounds.good() else sounds.pop(); step = "told" }
    val say = when (step) { "ask" -> "Two sisters, 'equal' shares. Where should the fence 'end'?"; "told" -> (if (good) "Yes, 'half-way'" else "'Half-way'") + ": each share has half that 'base', and the same 'height'."; "alike" -> "Must the two shares then 'look' the same?"; else -> (if (second == "no") "Right: " else "Not here: ") + "their 'edges' are not alike. Each still 'covers' just as much." }
    val run by rememberRun(if (step == "told") 1 else null, stage.still, 900); val at = if (step == "ask") k else if (step == "told") k + (0.5 - k) * ease(run) else 0.5
    Place(say, dusk, high = 130, pad = { when (step) { "ask" -> { Reach { Pick("Nearer the well") { k = (k - 0.08).coerceIn(0.05, 0.95); moved = true }; Pick("Nearer the hut") { k = (k + 0.08).coerceIn(0.05, 0.95); moved = true } }; Go("Put the fence here", moved) { fenced() } }; "told" -> { Sum("'half' the base × the same height ÷ 2", size = 16); Go("Go on") { step = "alike" } }
        "alike" -> Reach { Pick("Yes, they must") { second = "yes"; stage.answered(ALIKE, "yes", guess = 0.5, stage = 3, turned = 0.0, look = lookAt(ps, sat.turn)); step = "end" }; Pick("No") { second = "no"; stage.answered(ALIKE, "no", guess = 0.5, stage = 3, turned = 0.0, look = lookAt(ps, sat.turn)); sounds.good(); step = "end" } }
        else -> Go("Go on") { stage.done(Keepsake("A line from a corner to the 'middle' of the far side shares a triangle into two halves. They need not look alike.", "½b × h ÷ 2 each", "Half the side for each sister, and one height for both")) } } }) { FieldScene(ps, sat, at, step == "ask", step != "ask") { k = it; moved = true } } }

@Composable
private fun BoxWithConstraintsScope.FieldScene(ps: List<P>, sat: Sat, at: Double, live: Boolean, marks: Boolean, onEnd: (Double) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(ps, Rect(40 * d, 40 * d, w - 40 * d, h - 40 * d), sat.turn) }; val set = rememberGeo(); val (a, b, c) = ps; val awake = rememberAwake(); val t by rememberFrames(live, awake); val grab = remember { doubleArrayOf(0.0, 0.0) }; val dashes = remember(d) { Dashes(d) }
    fun along(q: Offset) = (v.back(q) - b).let { (it dot (c - b)) / ((c - b) dot (c - b)) }
    val rows = remember { val r = Random(8); List(240) { P(r.nextDouble() * 9, r.nextDouble() * 9) }.filter { org.navgurukul.geometry.core.geo.holds(ps, it) } }; val far = remember { val r = Random(5); List(260) { P(r.nextDouble() * 26 - 10, r.nextDouble() * 26 - 10) }.filter { !org.navgurukul.geometry.core.geo.holds(ps, it) } }; val e = b + (c - b) * at
    Canvas(Modifier.fillMaxSize().testTag("field").wakes(awake).semantics { contentDescription = "A three-sided field from above, with a tree at one corner, a well at the second and a hut at the third. The fence runs from the tree to the side between the well and the hut." }.fingerFor(live, onDown = { p -> grab[0] = along(p); grab[1] = at; live }, onMove = { p, _ -> onEnd((grab[1] + along(p) - grab[0]).coerceIn(0.05, 0.95)) }, onUp = { p, tap -> if (tap) onEnd(along(p).coerceIn(0.05, 0.95)) })) {
        // The borders of the other fields run on from this one.
        for ((p0, p1) in listOf(a to b, b to c, c to a)) { val way = (p1 - p0).unit * 40.0; drawLine(Color(0xFFB98549).copy(alpha = 0.45f), v.at(p0 - way), v.at(p1 + way), 3 * d) }; for (p in far) { val q = v.at(p); drawLine(Color(0xFFB98549).copy(alpha = 0.40f), q, q + Offset(0f, -6 * d), 1.6f * d, StrokeCap.Round) }
        one.lay(v, listOf(a, b, e)); drawPath(one, Color(0xFF7FB347)); two.lay(v, listOf(a, e, c)); drawPath(two, Color(0xFFE2B33C)); for (p in rows) { val q = v.at(p); val low = ((e - a) cross (p - a)) < 0; drawLine((if (low) Color(0xFF4C7F24) else Color(0xFF9C7413)).copy(alpha = 0.7f), q, q + Offset(0f, -6 * d), 1.6f * d, StrokeCap.Round); drawLine((if (low) Color(0xFFB8DC83) else Color(0xFFFFE08A)), q, q + Offset(2 * d, -5 * d), 1.3f * d, StrokeCap.Round) }
        one.lay(v, ps); drawPath(one, Color(0xFF6B4423), style = Stroke(4 * d, join = StrokeJoin.Round)); val p = v.at(a); val q = v.at(e); drawLine(Color(0xFF4A2C1D), p, q, 5 * d, StrokeCap.Round); val n = 9; for (i in 0..n) { val m = mix(p, q, i / n.toFloat()); drawCircle(Color(0xFFF1D9AE), 3 * d, m); drawCircle(Color(0xFF4A2C1D), 3 * d, m, style = Stroke(1.2f * d)) }
        drawCircle(Color(0xFF2F6B2A), 17 * d, p); drawCircle(Color(0xFF4E9A3E), 12 * d, p - Offset(2 * d, 3 * d)); drawCircle(Color(0xFF86C86A), 5 * d, p - Offset(5 * d, 7 * d)); val z = v.at(b); drawCircle(Color(0xFF8C8478), 13 * d, z); drawCircle(Color(0xFF2D9CDB), 8 * d, z); val y = v.at(c); drawRect(Color(0xFFB34F18), y - Offset(12 * d, 10 * d), Size(24 * d, 20 * d)); drawLine(Color(0xFF6B2E10), y - Offset(12 * d, 0f), y + Offset(12 * d, 0f), 2.4f * d)
        if (marks && abs(at - 0.5) < 1e-6) for (g in listOf(0.25, 0.75)) { val m = v.at(b + (c - b) * g); val way = (v.at(c) - v.at(b)).let { it / it.getDistance() }; val s = Offset(-way.y, way.x) * (8 * d); for (off in listOf(-3, 3)) drawLine(Hue.up, m - s + way * (off * d), m + s + way * (off * d), 3 * d, StrokeCap.Round) }
        if (live) { val way = (v.at(c) - v.at(b)).let { it / it.getDistance() }; grip(q, way, d, Hue.deep, 0.5f + 0.5f * sin(t * 3)) } } }

/** The two red pieces together. */
internal fun redOf(nail: P) = area(listOf(P(0.0, 0.0), P(90.0, 0.0), nail)) + area(listOf(P(90.0, 60.0), P(0.0, 60.0), nail))
