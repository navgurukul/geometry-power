package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.exp
import kotlin.math.min
import kotlin.random.Random

/** An open box, [a] by [b] on the floor and [c] deep, full, tipped over one bottom corner until the water just touches the three corners next to that one. */
internal class Tipped(val a: Int, val b: Int, val c: Int) { val left = Exact.of(a * b * c) / 6
    val q = Q(Make.POINT, 0.60, left.show(), mapOf(Bug.HALF to (Exact.of(a * b * c) / 4).show(), Bug.NO to (Exact.of(a * b * c) / 2).show()), Task.Fill(Body(Sort.TENT, a, b, c), thing = "box", unit = "ml"), 3, left, mapOf(Bug.HALF to Exact.of(a * b * c) / 4, Bug.NO to Exact.of(a * b * c) / 2))
    private val end = V3(1.0 / a, 1.0 / b, 1.0 / c).unit; private val axis = end cross V3.Z; private val most = acos(end.z) * 180 / PI
    /** Which way is up, seen from the box, when it is tipped by [t] of the whole way. */ fun up(t: Double) = spin(V3.Z, V3.O, V3.Z cross end, most * t)
    /** A corner of the box in the room, the bottom corner staying where it is. */ fun room(p: V3, t: Double) = spin(p, V3.O, axis, most * t)
    /** How high the water stands above the bottom corner: as high as the lowest part of the rim. */ fun level(t: Double) = up(t).let { n -> RIM.minOf { (x, y) -> n dot V3(x * a.toDouble(), y * b.toDouble(), c.toDouble()) } }
    val corners = corners(a.toDouble(), b.toDouble(), c.toDouble())
    /** The water as flat pieces, the top one last. */
    fun water(t: Double): List<List<V3>> { val n = up(t); val l = level(t); val out = ArrayList<List<V3>>(); val top = ArrayList<V3>(); for (w in WALLS) { val f = w.map { corners[it] }; val g = ArrayList<V3>(); for (i in f.indices) { val p = f[i]; val e = f[(i + 1) % 4]; val dp = (n dot p) - l; val de = (n dot e) - l; if (dp <= 1e-9) g += p; if (dp * de < -1e-12) g += p + (e - p) * (dp / (dp - de)) }; if (g.size > 2) out += g; for (p in g) if (abs((n dot p) - l) < 1e-6 && top.none { it.near(p, 1e-6) }) top += p }
        if (top.size > 2) { val m = top.reduce(V3::plus) / top.size.toDouble(); val x = (top[0] - m).unit; val y = n cross x; out += top.sortedBy { kotlin.math.atan2((it - m) dot y, (it - m) dot x) } }; return out }
    companion object { private val RIM = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1); fun any(rng: Random): Tipped { repeat(200) { val t = Tipped(listOf(20, 24, 30, 36, 40).random(rng), listOf(15, 18, 20, 30).random(rng), listOf(9, 10, 12, 15).random(rng)); if (t.a > t.b && t.a * t.b * t.c % 12 == 0) return t }; return Tipped(30, 20, 12) } } }
/** A ball that just fits a tin. */
internal class Snug(val r: Int) { val label = Body(Sort.CAN, r, h = 2 * r).coat; val skin = Body(Sort.BALL, r).skin; val round = Body(Sort.CAN, r, h = 2 * r).filling - Body(Sort.BALL, r).filling
    val first = Q(Make.SKIN, 0.50, "same", emptyMap(), Task.Wrap(Body(Sort.BALL, r), 2, thing = "ball", stuff = "skin", unit = "cm²"), 3)
    val second = Q(Make.JOINED, 0.65, round.show(), emptyMap(), Task.Joined(Task.Mix.SCOOPED, Body(Sort.CAN, r, h = 2 * r), Body(Sort.CONE, r, h = r), false, "ml"), 3, round) }

private enum class Test { TIP, LEFT, WHY, LABEL, TOLD, ROUND, SEEN }
/** Two things nobody has practised: what is left in a tipped box, and the room round a ball in its tin. */
@Composable internal fun ProveScreen(stage: Stage) { val sounds = LocalSounds.current; val box3 = remember { Tipped.any(stage.rng) }; val tin = remember { Snug(listOf(3, 4, 5, 9).random(stage.rng)) }; var now by remember { mutableStateOf(Test.TIP) }; var tip by remember { mutableDoubleStateOf(0.0) }; var typed by remember { mutableStateOf("") }; var odd by remember { mutableStateOf(false) }; var right by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; var tries by remember { mutableIntStateOf(0) }
    val pose = remember { stage.pose() }; val grab = remember { doubleArrayOf(6.0, 0.0) }; var seen by remember { mutableStateOf<Look?>(null) }; val awake = rememberAwake(); val shown = remember { mutableDoubleStateOf(0.0) }; rememberFrames(awake = awake) { dt -> shown.doubleValue = if (stage.still || abs(shown.doubleValue - tip) < 0.002) tip else shown.doubleValue + (tip - shown.doubleValue) * (1 - exp(-6.0 * dt)) }
    fun type(q: Q, then: Test) { val (s, given) = q.read(typed); if (s == Q.Said.UNREAD) { odd = true; return }; right = s == Q.Said.RIGHT; said = given; if (right) sounds.good() else sounds.thud(); stage.answered(q, given, right, look = if (q === box3.q) seen else null, stage = 3); typed = ""; now = then }
    val first = now <= Test.WHY; val air = if (first) Air.COUNTER else Air.BRICK; val b = box3; val unread = "I cannot read that number yet. Write it with digits, π, a point or /."
    val say = when (now) { Test.TIP -> if (tip < 1) "This open box is full. Tip it over its front corner, until I say stop." else "Stop! The water just touches the 'three corners' next to that one."
        Test.LEFT -> if (odd) unread else "The water just reaches those three corners. How much is left?"
        Test.WHY -> (if (right) "Yes. " else "It is ${b.left.show()} ml. ") + "What is left is a 'tent': half the floor below it, and ${b.c} high."
        Test.LABEL -> "This ball just fits its tin. Which is bigger: its skin, or the tin's label?"
        Test.TOLD -> (if (right) "Yes, 'the same'. " else "They are 'the same'. ") + "It is so for every ball that just fits its tin."
        Test.ROUND -> if (odd) unread else "Now pour water in 'round' the ball, up to the brim. How much goes in?"
        Test.SEEN -> (if (right) "Yes. " else "It is ${tin.round.show()} ml. ") + "The ball takes two thirds of its tin, so a 'third' is left." }
    Place(say, air, high = if (now == Test.LEFT || now == Test.ROUND) KEYS_HIGH else 134, pad = { when (now) { Test.TIP -> Reach { if (tip < 1) Soft("Tip it more", air) { tip = min(1.0, tip + 0.34); if (tip > 0.99) tip = 1.0; sounds.note(300.0 + 100 * tip) }; Go("How much is left?", tip >= 1) { now = Test.LEFT; stage.asked() } }
        Test.LEFT -> Keys(typed, air, "ml", { typed = it; odd = false }, null, {}) { type(b.q, Test.WHY) }
        Test.WHY -> { Sum("${b.a} × ${b.b} ÷ 2 × ${b.c} ÷ 3 = ${b.left.show()} ml", air, size = 18); Go("Next") { now = Test.LABEL; stage.asked() } }
        Test.LABEL -> Reach { for ((id, t) in listOf("skin" to "The skin", "same" to "The same", "label" to "The label")) Soft(t, air) { right = id == "same"; if (right) sounds.good() else sounds.thud(); stage.answered(tin.first, id, right, guess = 1 / 3.0, stage = 3); now = Test.TOLD } }
        Test.TOLD -> { Sum("2 × π × ${tin.r} × ${2 * tin.r} = 4 × π × ${tin.r} × ${tin.r}", air); Go("Now the water") { now = Test.ROUND; stage.asked() } }
        Test.ROUND -> Keys(typed, air, "ml", { typed = it; odd = false }, null, {}) { type(tin.second, Test.SEEN) }
        Test.SEEN -> { Sum("${Body(Sort.CAN, tin.r, h = 2 * tin.r).filling.show()} − ${Body(Sort.BALL, tin.r).filling.show()} = ${tin.round.show()} ml", air, size = 18); Go("Go on") { stage.done(Keep.prove(b, tin)) } } } }) { val box = constraints.box(); val pen = remember { Pen() }; val geo = rememberGeo()
        if (first) { val see = remember(box) { val turn = -(26 + 24 * pose.tilt); val pts = listOf(0.0, 0.5, 1.0).flatMap { t -> b.corners.map { b.room(it, t) } }; fitted(pts, Rect(box.width * 0.08f, box.height * 0.10f, box.width * 0.92f, box.height * 0.96f), turn, 22.0) }
            remember(see) { seen = sight(see, b.corners.map { b.room(it, 1.0) }, box); 0 }
            fun spot(i: Int, t: Double) = see.at(b.room(b.corners[i], t))
            val most = remember(see) { (1..7).maxBy { (spot(it, 1.0) - spot(it, 0.0)).getDistance() } }
            /** The corner nearest to the finger goes where the finger goes, along its own way round the bottom corner. What has run out does not come back. */
            fun pull(by: Offset) { if (tip >= 1) return; val i = grab[0].toInt(); val from = min(grab[1], 0.9); val way = spot(i, from + 0.1) - spot(i, from); val l = way.getDistanceSquared(); if (l < 0.01f) return; grab[1] = (grab[1] + (way.x * by.x + way.y * by.y) / l * 0.1).coerceIn(0.0, 1.0); if (grab[1] <= tip) return; tip = if (grab[1] > 0.97) 1.0 else grab[1]; shown.doubleValue = tip; if (tip == 1.0) sounds.note(400.0) }
            Canvas(Modifier.fillMaxSize().testTag("tip").wakes(awake).semantics { contentDescription = "An open box, ${b.a} by ${b.b} by ${b.c} cm, ${if (tip == 0.0) "full to the brim" else if (tip < 1) "tipped, water running out" else "tipped until the water touches three corners"}." }.fingerFor(now, { at -> grab[0] = (1..7).minBy { (spot(it, tip) - at).getDistance() }.toDouble(); grab[1] = tip; now == Test.TIP }, { _, by -> pull(by) })) { val u = 1.dp.toPx(); val t = shown.doubleValue; val ink = air.ink; val low = see.at(V3.O); drawRect(Color(0xFFFFF4EC), Offset(0f, low.y - 34 * u), Size(size.width, size.height)); shadow(see, V3(b.a * 0.3, b.b * 0.3, 0.0), b.a * 0.55)
                val c = b.corners.map { b.room(it, t) }; val out = OUT.map { b.room(it, t) }; fun face(ps: List<V3>, col: Color, st: Stroke?) { pen.a.rewind(); ps.forEachIndexed { i, p -> pen.a.go(see.at(p), i == 0) }; pen.a.close(); if (st == null) drawPath(pen.a, col) else drawPath(pen.a, col, style = st) }
                for (i in listOf(0, 2, 3, 4, 5)) if (out[i] dot see.toward <= 0) { face(WALLS[i].map { c[it] }, Color(0x4DFFFFFF), null); face(WALLS[i].map { c[it] }, ink.copy(alpha = 0.45f), Stroke(1.5f * u, join = StrokeJoin.Round)) }
                val w = b.water(t); for ((i, f) in w.withIndex()) { val g = f.map { b.room(it, t) }; val top = i == w.lastIndex; val n = ((g[1] - g[0]) cross (g[2] - g[0])).unit.let { if (top && it.z < 0) -it else it }; if (n dot see.toward > 0) face(g, if (top) Color(0xE69AD6FF) else shaded(Glass.WATER, see.light(n)).copy(alpha = 0.88f), null) }
                for (i in listOf(0, 2, 3, 4, 5)) if (out[i] dot see.toward > 0) { face(WALLS[i].map { c[it] }, Color(0x26FFFFFF), null); face(WALLS[i].map { c[it] }, ink, Stroke(2.4f * u, join = StrokeJoin.Round)) }
                if (t > 0.99) for (i in listOf(1, 3, 4)) { drawCircle(air.hot, 8 * u, see.at(c[i])); drawCircle(Color.White, 3 * u, see.at(c[i])) }
                if (t > 0.05 && t < 0.99 && tip < 1) { val rim = listOf(4, 5, 6, 7).minBy { c[it].z }; val p = see.at(c[rim]); drawLine(Glass.WATER, p, Offset(p.x, low.y - 8 * u), 5 * u) }
                if (tip == 0.0) { val p = spot(most, 0.0); val d = (spot(most, 0.25) - p).let { it / it.getDistance().coerceAtLeast(1f) }; arrow(p + d * (12 * u), p + d * (46 * u), air.hot, 3.6f) }
                val away = see.at(b.room(V3(b.a / 2.0, b.b / 2.0, b.c / 2.0), t)); fun note(i: Int, j: Int, s: String) = ((see.at(c[i]) + see.at(c[j])) / 2f).let { Note(s, it, it - away, ink, 17, 6f) }
                    notes(listOf(note(0, 1, "${b.a}"), note(0, 3, "${b.b}"), listOf(1 to 5, 3 to 7).maxBy { (i, _) -> see.at(c[i]).x }.let { (i, j) -> note(i, j, "${b.c}") }), geo, Color(0xE6FFFFFF)) } }
        else { val r = tin.r.toDouble(); val see = remember(box) { fitted(Body(Sort.CAN, tin.r, h = 2 * tin.r).rim3(), Rect(box.width * 0.18f, box.height * 0.07f, box.width * 0.82f, box.height * 0.88f), 0.0, 14.0) }; val run = rememberRun(if (now == Test.SEEN) 1 else null, stage.still, 1400)
            Canvas(Modifier.fillMaxSize().testTag("snug").semantics { contentDescription = "A ball in a tin, both ${2 * tin.r} cm across, the tin ${2 * tin.r} cm tall." }) { val u = 1.dp.toPx(); val ink = air.ink; bricks(see.at(0.0, 0.0, 0.0).y - 6 * u, u); val lay = Lay(); shadow(see, V3.O, r); pen.a.round(see, lay, 0.0, r, 2 * r, r); drawPath(pen.a, Color(0x40E6F0F8)); pen.b.disc(see, lay, 2 * r, r); drawPath(pen.b, Color(0x33FFFFFF)); val h = 2 * r * run.value; if (h > 0.02) { side(see, lay, 0.0, r, h, r, Glass.WATER.copy(alpha = 0.55f), pen); pen.a.disc(see, lay, h, r); drawPath(pen.a, Color(0x999AD6FF)) }
                val c = see.at(0.0, 0.0, r); ball(c, (r * see.k).toFloat(), Glass.CORAL); if (h > 0.02) side(see, lay, 0.0, r, h, r, Glass.WATER.copy(alpha = 0.22f), pen); if (now == Test.TOLD) { side(see, lay, 0.0, r, 2 * r, r, Color(0x66FFD27A), pen) }
                pen.a.round(see, lay, 0.0, r, 2 * r, r); drawPath(pen.a, ink, style = Stroke(2.6f * u)); pen.b.disc(see, lay, 2 * r, r); drawPath(pen.b, ink, style = Stroke(2.2f * u)); drawLine(Color(0xFF3A0F08), c - Offset((r * see.k).toFloat(), 0f), c + Offset((r * see.k).toFloat(), 0f), 2f * u, pathEffect = DASHED); notes(listOf(Note("${2 * tin.r} across", c, Offset(0f, -1f), ink, 18, 5f), Note("${2 * tin.r}", see.at(r, 0.0, r), Offset(1f, 0f), ink, 18, 6f)), geo, Color(0xD94A1714)) } } } }
