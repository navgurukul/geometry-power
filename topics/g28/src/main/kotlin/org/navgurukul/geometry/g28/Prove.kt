package org.navgurukul.geometry.g28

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Two tasks that look like nothing in the lessons. No hints.

/** Two boats and what they read. The rocks lie inside a ring from which the lights look [ring] degrees apart. */
internal class Rocks(val ring: Int, val reads: List<Int>) : Problem { override val family = Make.TWO; override val difficulty = 0.55; override val answer = reads.joinToString(", ") { where(it.toDouble()) }; override val bugAnswers = emptyMap<String, String>()
    /** Where someone is who sees the lights so far apart. */
    fun where(e: Double) = if (e < ring - 0.5) OUT else if (e > ring + 0.5) IN else ON
    companion object { const val IN = "inside"; const val ON = "on it"; const val OUT = "outside"
        fun make(rng: Random): Rocks { val r = 46 + rng.nextInt(12); val a = r - 7 - rng.nextInt(4); val b = r + 7 + rng.nextInt(5); return Rocks(r, if (rng.nextInt(3) > 0) listOf(a, b).shuffled(rng) else listOf(listOf(a, b).random(rng), r)) } } }
/** Five tips on a ring, joined to a star; the last one is asked. */
internal class Star(val tips: List<Int>) : Problem { override val family = Make.MARKS; override val difficulty = 0.65; override val answer = "${tips[4]}"; override val bugAnswers = mapOf(Bug.SAME to "${360 - tips.take(4).sum()}")
    /** The five places on the ring: tip i looks at the piece between the two places farthest from it, which is twice as long as its corner. */
    val at: List<Double> = run { val gap = DoubleArray(5); for (i in 0..4) gap[(i + 2) % 5] = 2.0 * tips[i]; var g = 90.0; List(5) { i -> g.also { g += gap[i] } } }
    companion object { fun make(rng: Random): Star { while (true) { val t = List(4) { 5 * (4 + rng.nextInt(7)) }; val last = 180 - t.sum(); if (last in 20..50 && last !in t && t.toSet().size >= 3) return Star(t + last) } } } }

@Composable
internal fun Proving(stage: Stage) { val star = remember { stage.depth >= 3 && stage.rng.nextBoolean() }; if (star) StarTask(stage, remember { Star.make(stage.rng) }) { stage.done(Keep.prove(true)) } else RocksTask(stage, remember { Rocks.make(stage.rng) }) { stage.done(Keep.prove(false)) } }

@Composable
internal fun RocksTask(stage: Stage, task: Rocks, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val lean = remember { stage.pose().lean(stage.rng).let { way(0.0, it) * 0.16 } }
    val ring = remember { Ring(task.ring.toDouble(), 80.0) }; var boats by remember { mutableStateOf(listOf<P?>(null, null)) }; var nth by remember { mutableIntStateOf(0) }; var given by remember { mutableStateOf<String?>(null) }; val show by rememberRun(given, stage.still, 900); val grab = remember { IntArray(1) }
    LaunchedEffect(Unit) { stage.asked() }
    /** The chart lies a little turned. A place as one sees it on the glass, in the chart's own numbers; and back again. */
    fun chart(x: Double, y: Double) = P(x, y).let { P.polar(it.len, it.dir - lean) }
    fun glass(p: P) = P.polar(p.len, p.dir + lean)
    fun home(i: Int) = chart(if (i == 0) -130.0 else 130.0, 244.0)
    fun side(p: P): String { val far = (p - ring.o).len - ring.r; return if (abs(far) < 7) Rocks.ON else if (far < 0) Rocks.IN else Rocks.OUT }
    /** A boat that is meant to be on the line sits on it. */
    fun set(i: Int, p: P) { val q = glass(p).let { chart(it.x.coerceIn(-142.0, 142.0), it.y.coerceAtMost(252.0)) }.let { P(it.x, max(it.y, 24.0)) }; val s = if (side(q) == Rocks.ON) ring.o + (q - ring.o).unit * ring.r else q; boats = boats.mapIndexed { j, x -> if (i == j) s else x } }
    fun put(i: Int, where: String) { set(i, when (where) { Rocks.IN -> ring.o + P(if (i == 0) -26.0 else 30.0, ring.r * 0.30); Rocks.ON -> ring.tip(if (i == 0) 118.0 else 62.0); else -> chart(if (i == 0) -120.0 else 118.0, 240.0) }); sound.pop() }
    /** Where a boat in the right water reads exactly what it says: all such places lie on a ring of their own. */
    fun exact(i: Int, p: P): P { val own = Ring(task.reads[i].toDouble(), 80.0); if (side(p) != task.where(task.reads[i].toDouble())) return p; return (0 until 180).map { own.o + P.polar(own.r, it * 2.0) }.filter { q -> q.y > 20 && glass(q).let { abs(it.x) <= 146 && it.y <= 256 } }.minByOrNull { (it - p).len } ?: (own.o + (p - own.o).unit * own.r) }
    val goals = remember(given) { if (given == null) emptyList() else boats.mapIndexed { i, p -> exact(i, p!!) } }
    fun give() { val said = boats.joinToString(", ") { side(it!!) }; given = said; val ok = said == task.answer; stage.answered(task, said, ok, guess = 1 / 9.0, look = Look.of(listOf(ring.a, ring.b, boats[0]!!)), stage = 2); if (ok) sound.good() else sound.thud() }
    val bad = given?.let { boats.indices.firstOrNull { i -> side(boats[i]!!) != task.where(task.reads[i].toDouble()) } }; val both = boats.all { it != null }
    val words = if (given == null) (if (nth == 0) "On the ring the lights look s'${task.ring}°' apart. Boat 1 reads r'${task.reads[0]}°': where is it?" else "Boat 2 reads r'${task.reads[1]}°': where is that one?") else if (bad == null) (task.reads.indexOfFirst { task.where(it.toDouble()) == Rocks.OUT }.let { i -> if (i >= 0) "Smaller is outside, bigger is inside. Boat ${i + 1} is r'clear of the rocks'." else "Bigger is inside, among the s'rocks'. The same number is on the ring." }) else "From there boat ${bad + 1} would read r'${Math.round(seen(ring.a, boats[bad]!!, ring.b))}°', not ${task.reads[bad]}°. It must be s'${task.where(task.reads[bad].toDouble())}'."
    Place(words, { Plain(Color(0xFF12304A), Color(0xFF081A2B)) }, light = true, high = 134, pad = { if (given != null) Go("Go on", onClick = onDone) else { Reach { for (w in listOf(Rocks.IN, Rocks.ON, Rocks.OUT)) Pick(when (w) { Rocks.IN -> "Inside"; Rocks.ON -> "On the ring"; else -> "Outside" }, on = boats[nth]?.let { side(it) } == w) { put(nth, w) } }; if (nth == 0) Go("Next boat", boats[0] != null) { nth = 1 } else Go("That's where they are", both) { give() } } }) {
        val size = constraints.box(); val d = k.d; val drop = (80 * sin(abs(lean) * Math.PI / 180)).toFloat(); val u = min(size.width / 320f, (size.height - 60 * d) / (256 + drop)); val v = V(Offset(size.width / 2, size.height - 30 * d - drop * u - max(0f, size.height - 60 * d - (256 + drop) * u) * 0.4f), u, lean, P.O)
        Canvas(Modifier.fillMaxSize().testTag("chart").wakes(awake).semantics { contentDescription = "A night chart with two shore lights, rocks, and a ring round them" }.fingerFor(nth to (given == null), onDown = { q -> val at = v.at(boats[nth] ?: home(nth)); grab[0] = if (given == null && near(q, at, 56 * d)) 1 else 0; grab[0] == 1 }, onMove = { q, _ -> set(nth, v.back(q)) }, onUp = { _, _ -> if (boats[nth] != null) buzz() })) {
            // Depth lines and the shore.
            val o = v.at(ring.o); drawCircle(Hue.goldLight.copy(alpha = 0.07f), v.px(ring.r), o)
            for (i in 1..5) bow(v.at(P(0.0, -60.0)), v.px(70.0 + i * 52), 0.0, 180.0, Color(0xFF3E6C8E).copy(alpha = 0.34f), k.pen(1.3f)); val p = k.path; p.rewind(); val s0 = v.at(P(-260.0, 2.0)); p.moveTo(s0.x, s0.y); for (i in 0..26) { val q = v.at(P(-260.0 + i * 20, -4.0 - 5 * sin(i * 1.7))); p.lineTo(q.x, q.y) }; p.lineTo(size.width + 40 * d, size.height + 60 * d); p.lineTo(-40 * d, size.height + 60 * d); p.close(); drawPath(p, Color(0xFF3B4A36)); drawPath(p, Color(0xFF8FA474), style = k.pen(2f))
            bow(o, v.px(ring.r), ring.from + lean, ring.to - ring.from, Hue.goldLight, k.dashed(3f)); for ((x, y, s) in ROCKS) rock(k, v.at(P(x, y * ring.r / 104)), s * d)
            val a = v.at(ring.a); val b = v.at(ring.b); val g = pulse2(t, stage.still || awake.asleep); for (l in listOf(a, b)) { drawCircle(Color(0xFFFFF0B8).copy(alpha = 0.12f + 0.14f * g), 24 * d, l); drawCircle(Color(0xFFFFF0B8), 6 * d, l); drawRect(Color(0xFFE9E4D8), l + Offset(-4 * d, 4 * d), Size(8 * d, 14 * d)); drawRect(Hue.lath, l + Offset(-4 * d, 8 * d), Size(8 * d, 4 * d)) }
            val far = ring.o + P.polar(ring.r, 90.0); tag(k, "${task.ring}°", v.at(far), Hue.goldDark, 16f, Color(0xFFFFF3CF))
            for (i in 0..nth) { val w = boats[i]?.let { if (given == null) it else mix(it, goals[i], easy(show * 2).toDouble()) }; val at = v.at(w ?: home(i)); if (given != null && show > 0) { val e = seen(ring.a, w!!, ring.b); for (l in listOf(a, b)) drawLine(Hue.rimLight, at, mix(at, l, easy(show)), 2 * d, StrokeCap.Round, k.dash); if (show >= 1f) between(k, at, a, b, Hue.rimLight, 26f, deg(Math.round(e).toDouble()), 0.2f, ink = Hue.rim) }; if (given == null && i == nth) drawCircle(Color(0xFF7FE0D2).copy(alpha = 0.14f + 0.2f * g), 29 * d, at); boat(k, at, i + 1) } } } }
private fun pulse2(t: Float, still: Boolean) = if (still) 0.5f else (0.5 + 0.5 * sin(t * 2.6)).toFloat()
private val ROCKS = listOf(Triple(-38.0, 74.0, 13f), Triple(-8.0, 104.0, 16f), Triple(30.0, 70.0, 12f), Triple(48.0, 112.0, 11f), Triple(-46.0, 122.0, 10f), Triple(14.0, 138.0, 10f))
private fun DrawScope.rock(k: Kit28, at: Offset, r: Float) { drawOval(Color(0xFF7FB3CC).copy(alpha = 0.4f), at - Offset(r * 1.35f, r * 0.35f), Size(r * 2.7f, r * 1.2f)); val p = k.path; p.rewind(); p.moveTo(at.x - r, at.y + r * 0.4f); p.lineTo(at.x - r * 0.5f, at.y - r * 0.6f); p.lineTo(at.x + r * 0.1f, at.y - r); p.lineTo(at.x + r * 0.7f, at.y - r * 0.3f); p.lineTo(at.x + r, at.y + r * 0.4f); p.close(); drawPath(p, Color(0xFF8B8F98)); drawPath(p, Color(0xFF3B3F48), style = k.pen(1.3f)); drawLine(Color(0xFFC4C8CF), Offset(at.x - r * 0.5f, at.y - r * 0.6f), Offset(at.x - r * 0.1f, at.y + r * 0.3f), 1.4f * k.d) }
private fun DrawScope.boat(k: Kit28, at: Offset, n: Int) { val d = k.d; val p = k.path; p.rewind(); p.moveTo(at.x - 17 * d, at.y + 2 * d); p.lineTo(at.x + 17 * d, at.y + 2 * d); p.lineTo(at.x + 11 * d, at.y + 13 * d); p.lineTo(at.x - 11 * d, at.y + 13 * d); p.close(); drawPath(p, Color(0xFFF6F1E4)); drawPath(p, Hue.ink, style = k.pen(1.3f)); drawLine(Color(0xFFF6F1E4), at + Offset(0f, 2 * d), at - Offset(0f, 19 * d), 2.4f * d, StrokeCap.Round); p.rewind(); p.moveTo(at.x + 2 * d, at.y - 18 * d); p.lineTo(at.x + 15 * d, at.y - 1 * d); p.lineTo(at.x + 2 * d, at.y - 1 * d); p.close(); drawPath(p, if (n == 1) Color(0xFFFF9D6B) else Color(0xFF9FE8DE)); tag(k, "$n", at + Offset(0f, 7 * d), Hue.ink, 11f, Color.Transparent); drawCircle(Color.White, 2.4f * d, at) }

@Composable
internal fun StarTask(stage: Stage, task: Star, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val lean = remember { stage.pose().lean(stage.rng, task.at.map { P.polar(1.0, it) }) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val show by rememberRun(given, stage.still, 2200)
    LaunchedEffect(Unit) { stage.asked() }; val ok = given == task.answer; val ps = task.at.map { P.polar(1.0, it + lean) }
    fun give(s: String) { val n = nice(s.toDouble()); given = n; stage.answered(task, n, n == task.answer, look = Look.of(ps, room = 2.3), stage = 4); if (n == task.answer) sound.good() else sound.thud() }
    val words = if (given == null) "Five places on a ring, joined to a star. How big is the r'last tip'?" else if (ok) "Yes: the five tips look at s'the whole rim' once. Together r'180°'." else "The five tips look at s'the whole rim' once. So together they make r'180°'."
    Place(words, { Plain(Color(0xFF3A2A66), Color(0xFF1E1440)) }, light = true, high = 134, pad = { if (given == null) Keys(typed, { typed = it }) { give(it) } else { Reach { Sum("180° − ${task.tips.take(4).sum()}° = ${task.answer}°", 18, Hue.rim, true) }; Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val d = k.d; Canvas(Modifier.fillMaxSize().testTag("star").semantics { contentDescription = "A five-pointed star on a ring. Its tips have ${task.tips.take(4).joinToString { "$it" }} degrees; the fifth is not known" }) { val v = V(Offset(size.width / 2, size.height / 2), fit(size, 1.0, 22 * d)); val o = v.at(P.O); val r = v.px(1.0); drawCircle(Color.White.copy(alpha = 0.06f), r, o); drawCircle(Color.White.copy(alpha = 0.7f), r, o, style = k.flat(2.4f)); val q = ps.map(v::at); val tint = TINTS
            for (i in 0..4) { val s = part(show, i / 5f, (i + 1) / 5f); if (s > 0) { val f = task.at[(i + 2) % 5] + lean; bow(o, r, f, 2.0 * task.tips[i] * s, tint[i], k.flat(9f)); val p = k.path; p.rewind(); p.moveTo(q[i].x, q[i].y); p.lineTo(q[(i + 2) % 5].x, q[(i + 2) % 5].y); p.lineTo(q[(i + 3) % 5].x, q[(i + 3) % 5].y); p.close(); drawPath(p, tint[i].copy(alpha = 0.18f * s)) } }
            for (i in 0..4) drawLine(Color(0xFFFFF3CF), q[i], q[(i + 2) % 5], 3.4f * d, StrokeCap.Round); for (i in 0..4) between(k, q[i], q[(i + 2) % 5], q[(i + 3) % 5], if (i == 4) Hue.rimLight else tint[i], 34f, if (i < 4) "${task.tips[i]}°" else if (given != null) "${task.answer}°" else if (typed.isEmpty()) "?" else "$typed°", 0.35f, 17f, ink = if (i == 4) Hue.rim else Hue.ink)
            for (i in 0..4) { drawCircle(Color(0xFF1E1440), 7 * d, q[i]); drawCircle(if (i == 4) Hue.rimLight else Color(0xFFFFF3CF), 5.4f * d, q[i]) } } } }
private val TINTS = listOf(Color(0xFFFFC73D), Color(0xFF7FE0D2), Color(0xFFFF9D6B), Color(0xFFA9C6FF), Color(0xFFFF9BC0))
