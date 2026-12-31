package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sin

// One place for each wrong rule, where that rule is carried out and seen to go wrong. Then one fresh question.

/** The families in which a wrong rule can show itself. */
internal val showsIn = mapOf(Bug.SLANT to Make.PUSH, Bug.HALF to Make.TRI, Bug.EDGES to Make.PUSH, Bug.FOOT to Make.TRI, Bug.MIDDLE to Make.HEIGHT, Bug.WALL to Make.LEVEL, Bug.LONGER to Make.SAME, Bug.HOLE to Make.MIXED)

@Composable
internal fun Mend(stage: Stage, bug: String) { var at by remember { mutableIntStateOf(0) }; val fresh = remember { fresh(stage, bug) }; val on = { at = 1 }
    if (at == 1) { AskView(stage, fresh) { stage.done(Keep.of(bug)) }; return }
    when (bug) { Bug.SLANT -> Flatten(stage, on); Bug.HALF -> Corners(stage, on); Bug.EDGES -> StringOrPaint(stage, on); Bug.FOOT -> RubOut(stage, on); Bug.MIDDLE -> BeamFix(stage, on); Bug.WALL -> TallBox(stage, on); Bug.LONGER -> CountCards(stage, on); else -> LiftOut(stage, on) } }
/** A question where the same wrong rule would show again. */
internal fun fresh(stage: Stage, bug: String): Q { val all = List(60) { Make.of(showsIn[bug] ?: Make.TRI, stage.rng, stage.world) }; return all.filter { bug in it.bugAnswers }.minByOrNull { abs(it.difficulty - stage.level()) } ?: all[0] }

private val KRAFT = down(Color(0xFFF3DFC0), Color(0xFFE8CCA0), Color(0xFFDDBB88)); private val WHITE = down(Color(0xFFFDF7EE), Color(0xFFF3EBDD), Color(0xFFE6DCCB)); private val GRASS = down(Color(0xFFE6F0D2), Color(0xFFD5E6B8), Color(0xFFC2D99E))
private val one = Path(); private val two = Path()

/** `no-half`: the box is 10 × 8, and its two spare corners turn over onto the flag. They cover it. */
@Composable
private fun Corners(stage: Stage, onDone: () -> Unit) { val turn = remember { listOf(mutableFloatStateOf(0f), mutableFloatStateOf(0f)) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val done = turn.count { it.floatValue >= 1f }; val flag = tri(10.0, 8.0, 4.0)
    val corners = listOf(listOf(P(0.0, 0.0), P(4.0, 8.0), P(0.0, 8.0)), listOf(P(10.0, 0.0), P(10.0, 8.0), P(4.0, 8.0))); val pins = listOf(P(2.0, 4.0), P(7.0, 4.0)); val going = remember { mutableStateListOf(false, false) }
    val say = when (done) { 0 -> "'10 × 8 = 80' is the whole 'box'. Turn its corners onto the flag."; 1 -> "It lies on the flag. Now the 'other' corner."; else -> "Two corners just 'cover' the flag. So it is 'half' of the box: 40." }
    Place(say, KRAFT, high = 130, pad = { if (done < 2) Reach { Pick("Turn the left one", enabled = turn[0].floatValue < 1f) { going[0] = true }; Pick("Turn the right one", enabled = turn[1].floatValue < 1f) { going[1] = true } } else { Sum("10 × 8 ÷ 2 = 'covers 40'"); Go("Go on", onClick = onDone) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(box(10.0, 8.0), Rect(44 * d, 30 * d, w - 40 * d, h - 40 * d), most = 34 * d) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val awake = rememberAwake()
        rememberFrames(true, awake) { dt -> for (i in 0..1) if (going[i]) { val z = turn[i]; z.floatValue = if (stage.still) 1f else min(1f, z.floatValue + dt / 0.8f); if (z.floatValue >= 1f) { going[i] = false; sounds.good(); buzz() } } }; val grab = remember { doubleArrayOf(-1.0, 0.0, 0.0) }
        fun ang(p: P, i: Int) = atan2(p.y - pins[i].y, p.x - pins[i].x) * 180 / PI
        Canvas(Modifier.fillMaxSize().testTag("corners").wakes(awake).semantics { contentDescription = "A flag in a box 10 wide and 8 tall, with a spare corner on each side. $done turned over." }.fingerFor(done, onDown = { q -> val p = v.back(q); val i = corners.indices.firstOrNull { turn[it].floatValue < 1f && !going[it] && holds(corners[it].map { c -> spin(c, pins[it], turnOf(it, turn[it].floatValue)) }, p) }; grab[0] = (i ?: -1).toDouble(); if (i != null) { grab[1] = ang(p, i); grab[2] = turn[i].floatValue.toDouble() }; true },
            onMove = { q, _ -> val i = grab[0].toInt(); if (i >= 0) { var by = ang(v.back(q), i) - grab[1]; while (by > 180) by -= 360; while (by < -180) by += 360; val want = if (i == 0) by / 180 else -by / 180; turn[i].floatValue = (grab[2] + abs(want)).toFloat().coerceIn(0f, 0.97f) } }, onUp = { _, _ -> val i = grab[0].toInt(); if (i >= 0) { if (turn[i].floatValue > 0.25f || turn[i].floatValue == grab[2].toFloat()) going[i] = true else turn[i].floatValue = 0f } })) {
            one.lay(v, box(10.0, 8.0)); drawPath(one, Color.White.copy(alpha = 0.55f)); one.lay(v, flag); sheet(one, d, Color(0xFFE23D5B), Color(0xFF8E1631))
            for (i in 0..1) { val k = turn[i].floatValue; two.lay(v, corners[i].map { spin(it, pins[i], turnOf(i, k)) }); sheet(two, d, Color(0xFFFFE2A8).copy(alpha = 0.92f), Color(0xFF9A6B18), sin(PI.toFloat() * k)); drawCircle(Color(0xFF9A6B18), 4.5f * d, v.at(pins[i])); drawCircle(Color.White, 2 * d, v.at(pins[i])) }
            one.lay(v, box(10.0, 8.0)); drawPath(one, Hue.ink, style = Stroke(2 * d, pathEffect = dashes.long)); label(set, "10", v.at(5.0, 0.0) + Offset(0f, 17 * d), d, Hue.along); label(set, "8", v.at(0.0, 4.0) + Offset(-18 * d, 0f), d, Hue.up) } } }
private fun turnOf(i: Int, k: Float) = (if (i == 0) 180.0 else -180.0) * k

/** `add-edges`: string goes round it, paint lies in it. Slide the tip: one grows, the other does not. */
@Composable
private fun StringOrPaint(stage: Stage, onDone: () -> Unit) { var x by remember { mutableStateOf(3.0) }; var far by remember { mutableStateOf(false) }; val b = 8.0; val h0 = 6.0; val ps = tri(b, h0, x); val sounds = LocalSounds.current; val buzz = rememberBuzz(); fun go(to: Double) { x = to.coerceIn(-1.0, 14.0); if (x > 12.5 && !far) { far = true; sounds.good(); buzz() } }
    val say = if (far) "Far more 'string', just as much paint. Edges only tell how far 'round' it is." else "The edges are only the 'string' round it. Slide the tip far right."
    Place(say, WHITE, high = 130, pad = { Sum("8 × 6 ÷ 2 = 'covers 24'", size = 17); if (!far) Pick("Slide the tip on") { go(x + 5) } else Go("Go on", onClick = onDone) }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val hh = constraints.maxHeight.toFloat(); val v = remember(w, hh) { V.fit(listOf(P(-1.0, 0.0), P(14.0, 6.0)), Rect(26 * d, 34 * d, w - 26 * d, hh - 170 * d)) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val awake = rememberAwake(); val t by rememberFrames(true, awake); val grab = remember { doubleArrayOf(0.0, 0.0) }
        Canvas(Modifier.fillMaxSize().testTag("string").wakes(awake).semantics { contentDescription = "A painted triangle with a string round it. Its tip can slide along a line level with the base." }.fingerFor(far, onDown = { p -> grab[0] = v.back(p).x; grab[1] = x; true }, onMove = { p, _ -> go(grab[1] + v.back(p).x - grab[0]) })) {
            drawLine(Hue.up.copy(alpha = 0.6f), v.at(-9.0, h0), v.at(30.0, h0), 1.8f * d, pathEffect = dashes.long); one.lay(v, ps); drawPath(one, Color(0xFF3BA7A0)); clipPath(one) { for (i in 0..18) drawLine(Color(0xFF6CC7BF).copy(alpha = 0.7f), Offset(0f, v.o.y - (i * 13 + 6) * d), Offset(size.width, v.o.y - (i * 13 + 1) * d), 5 * d) }
            // The same string pulled straight, and the same paint in its pots of 8.
            val y1 = hh - 88 * d; val x1 = 24 * d; val x2 = x1 + (perimeter(ps) * (w - 48 * d) / 33).toFloat(); drawLine(Color(0xFF7A3E12), Offset(x1, y1), Offset(x2, y1), 6 * d, StrokeCap.Round); drawLine(Color(0xFFF6C98D), Offset(x1, y1), Offset(x2, y1), 3 * d, pathEffect = dashes.fine); for (x in listOf(x1, x2)) drawCircle(Color(0xFF7A3E12), 6 * d, Offset(x, y1)); label(set, "string ${tenth(perimeter(ps))}", Offset((x1 + x2) / 2, y1 - 20 * d), d, Hue.deep)
            for (i in 0..2) { val p = Offset(x1 + (4 + 46 * i) * d, hh - 56 * d); drawRoundRect(Color(0xFFCFC7BA), p, Size(36 * d, 40 * d), CornerRadius(6 * d)); drawRoundRect(Color(0xFF8F8576), p, Size(36 * d, 40 * d), CornerRadius(6 * d), style = Stroke(2 * d)); drawRoundRect(Color(0xFF3BA7A0), p + Offset(4 * d, 9 * d), Size(28 * d, 27 * d), CornerRadius(4 * d)); drawOval(Color(0xFF6CC7BF), p + Offset(4 * d, 5 * d), Size(28 * d, 9 * d)); label(set, "8", p + Offset(18 * d, 24 * d), d, Hue.cover, size = 14f) }; label(set, "paint 24", Offset(x1 + 184 * d, hh - 36 * d), d, Hue.cover)
            // The string is twisted: a dark line with light stitches that keep their length.
            drawPath(one, Color(0xFF7A3E12), style = Stroke(6 * d, join = StrokeJoin.Round)); drawPath(one, Color(0xFFF6C98D), style = Stroke(3 * d, pathEffect = dashes.fine)); grip(v.at(x, h0), Offset(1f, 0f), d, Hue.up, 0.5f + 0.5f * sin(t * 3)); label(set, "8", v.at(b / 2, 0.0) + Offset(0f, 18 * d), d, Hue.along); val f = P(x, 0.0); squareOn(v, P(x, h0), f, P(if (x > b / 2) -1.0 else 1.0, 0.0), d, dashes); if (x > b) drawLine(Hue.ink.copy(alpha = 0.5f), v.at(b, 0.0), v.at(f), 1.6f * d, pathEffect = dashes.fine); label(set, "6", v.at(x, h0 / 2), d, Hue.up) } } }

/** `base-to-foot`: rub out the ground where no cloth lies. */
@Composable
private fun RubOut(stage: Stage, onDone: () -> Unit) { val ps = tri(11.0, 12.0, 16.0); val ghost = listOf(P(11.0, 0.0), P(16.0, 0.0), P(16.0, 12.0)); val dots = remember { ArrayList<P>().apply { var x = 11.0; while (x < 16.0) { var y = 0.4; while (y < 12.0) { P(x + 0.5, y).let { if (holds(ghost, it)) add(it) }; y += 0.8 }; x += 0.8 } } }
    val gone = remember { mutableStateListOf<Int>() }; var clean by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); fun check() { if (!clean && gone.size >= dots.size * 0.7) { clean = true; sounds.good(); buzz() } }
    val say = if (clean) "'30' of the 96 was bare ground. The cloth stands on '11' only: '66'." else "'96' counts the shaded part, where no 'cloth' lies. Rub it out."
    Place(say, GRASS, high = 130, pad = { if (clean) { Sum("96 − 30 = 11 × 12 ÷ 2 = 'covers 66'"); Go("Go on", onClick = onDone) } else { Sum("16 × 12 ÷ 2 = '96'"); Pick("Rub it out") { gone.clear(); gone += dots.indices; check() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(ps, Rect(34 * d, 28 * d, w - 40 * d, h - 40 * d)) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; var at by remember { mutableStateOf<Offset?>(null) }
        fun rub(q: Offset) { at = q; val p = v.back(q); var hit = false; for (i in dots.indices) if (i !in gone && (dots[i] far p) < 1.7) { gone += i; hit = true }; if (hit) { sounds.note(180.0 + 3 * gone.size, 30, 0.05f); check() } }
        Canvas(Modifier.fillMaxSize().testTag("rub").semantics { contentDescription = "A cloth with a base of 11. Its tip hangs 5 past the end of the base, 12 up. The ground under the tip is shaded." }.fingerFor(clean, onDown = { rub(it); true }, onMove = { p, _ -> rub(p) }, onUp = { _, _ -> at = null })) {
            one.lay(v, ghost); if (!clean) clipPath(one) { val r = 0.75f * v.u; for (i in dots.indices) if (i !in gone) { drawCircle(Hue.deep.copy(alpha = 0.30f), r, v.at(dots[i])) } }; drawPath(one, Hue.deep, style = Stroke(1.8f * d, pathEffect = dashes.fine))
            two.lay(v, ps); sheet(two, d, Color(0xFFE87A5D), Color(0xFF8C2F18)); drawLine(Hue.along, v.at(0.0, 0.0), v.at(11.0, 0.0), 5 * d, StrokeCap.Round); label(set, "11", v.at(5.5, 0.0) + Offset(0f, 17 * d), d, Hue.along); label(set, "5", v.at(13.5, 0.0) + Offset(0f, 17 * d), d, Hue.ink.copy(alpha = 0.8f)); squareOn(v, P(16.0, 12.0), P(16.0, 0.0), P(-1.0, 0.0), d, dashes); label(set, "12", v.at(16.0, 6.0) + Offset(16 * d, 0f), d, Hue.up)
            if (clean) label(set, "no cloth", v.at(14.4, 1.7), d, Hue.deep, size = 14f); at?.let { drawCircle(Color.White.copy(alpha = 0.7f), 18 * d, it); drawCircle(Hue.ink.copy(alpha = 0.5f), 18 * d, it, style = Stroke(1.5f * d)) } } } }

/** `hole-added`: lift the piece out and look through. */
@Composable
private fun LiftOut(stage: Stage, onDone: () -> Unit) { var by by remember { mutableStateOf(P(0.0, 0.0)) }; var out by remember { mutableStateOf(false) }; var free by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val hole = box(4.0, 3.0).map { it + P(3.5, 4.5) }; val rest = P(1.0, -6.4)
    fun drop() { out = true; by = rest; sounds.good(); buzz() }
    val say = if (out) "Look through: nothing is 'there'. The 12 is 'taken away': '88' is left." else "This card covers '100'. Lift 'out' the piece of '12' cut in it."
    Place(say, WHITE, high = 130, pad = { if (out) { Sum("100 − 12 = 'covers 88'"); Go("Go on", onClick = onDone) } else Pick("Lift it out") { drop() } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { V.fit(listOf(P(0.0, -2.8), P(10.0, 10.0)), Rect(30 * d, 14 * d, w - 30 * d, h - 14 * d)) }; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val awake = rememberAwake(); val t by rememberFrames(true, awake)
        Canvas(Modifier.fillMaxSize().testTag("card").wakes(awake).semantics { contentDescription = if (out) "A card, 10 by 10, with a hole in it. The piece lies below it." else "A card, 10 by 10, with a piece 4 by 3 cut in it." }.fingerFor(out, onDown = { q -> free = holds(hole.map { it + by }, v.back(q)); true }, onMove = { _, m -> if (free) by += P(m.x / v.u.toDouble(), -m.y / v.u.toDouble()) }, onUp = { _, tap -> if (free) { if (tap || by.len > 3.2) drop() else by = P(0.0, 0.0) }; free = false })) {
            // What lies behind the card: a meadow that only the hole shows.
            one.lay(v, box(10.0, 10.0)); sheet(one, d, Color(0xFFF6B15C), Color(0xFF8A4B08)); two.lay(v, hole); clipPath(two) { drawRect(Color(0xFFBFE4F2)); val g = v.at(0.0, 5.7).y; drawRect(Hue.grass, Offset(0f, g), Size(size.width, size.height)); drawCircle(Color(0xFFFFE08A), 9 * d, v.at(6.5, 6.8)); for (i in 0..16) { val p = v.at(3.4 + i * 0.27, 5.6); drawLine(Hue.shoot, p, p + Offset(1.5f * d * sin(t + i), -8 * d), 2 * d, StrokeCap.Round) } }; drawPath(two, Color(0xFF8A4B08), style = Stroke(2.4f * d))
            two.lay(v, hole.map { it + by }); sheet(two, d, if (by.len > 0) Color(0xFFFFCB85) else Color(0xFFF6B15C), Color(0xFF8A4B08), if (free) 0.8f else if (out) 0.2f else 0f); label(set, "12", v.at(P(5.5, 6.0) + by), d, Hue.cover); if (out) label(set, "nothing", v.at(5.5, 5.0), d, Hue.deep, size = 14f) else drawPath(two, Color.White, style = Stroke(1.6f * d, pathEffect = dashes.fine)); label(set, "100", v.at(1.7, 1.2), d, Hue.cover) } } }
