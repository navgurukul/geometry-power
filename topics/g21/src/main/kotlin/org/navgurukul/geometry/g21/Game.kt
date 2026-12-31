package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Shade by Noon. A bazaar yard from above, before sunrise: tie every cloth so that its stall gets just the shade it ordered.

internal val dye = listOf(Color(0xFFE8505B), Color(0xFF2D9CDB), Color(0xFFF2B134), Color(0xFF4CB56B))
private val dyeInk = listOf(Color(0xFFA81D30), Color(0xFF12598A), Color(0xFF8A5A00), Color(0xFF1F6B37))

/** One yard and what has been tied in it. [many]: a single stall, and every pole that would do is to be found. */
internal class Day(val y: Yard, val many: Boolean) {
    val ties = mutableStateListOf<List<Int>>().also { l -> y.stalls.forEach { _ -> l += emptyList<Int>() } }
    var sel by mutableIntStateOf(0); var tape by mutableStateOf(false); var from by mutableStateOf<P?>(null); var to by mutableStateOf<P?>(null); var note by mutableStateOf("")
    /** Night 0, noon 1. */
    var sun by mutableFloatStateOf(0f); var rising by mutableStateOf(false); var pulled by mutableStateOf<P?>(null)
    val ready get() = if (many) ties[0].isNotEmpty() else ties.withIndex().all { (i, t) -> t.size == y.stalls[i].tips }
    val right get() = if (many) ties[0].toSet() == works else y.right(ties.map { it.toSet() })
    val works get() = y.fits[0].flatten().toSet()
    /** Ties [pole] to the chosen cloth, or unties it. Gives the reason when that cannot be. */
    fun tie(pole: Int) { note = ""; val t = ties[sel]; val s = y.stalls[sel]; if (pole in t) { ties[sel] = t - pole; return }; if (many) { ties[0] = t + pole; return }
        if (ties.withIndex().any { (i, u) -> i != sel && pole in u }) { note = "taken"; return }
        val n = if (t.size >= s.tips) t.drop(1) + pole else t + pole; if (n.size == s.tips) for (i in ties.indices) if (i != sel && ties[i].size == y.stalls[i].tips && crosses(y.cloth(sel, n.toSet()), y.cloth(i, ties[i].toSet()))) { note = "cross ${y.stalls[i].name}"; return }
        ties[sel] = n; if (n.size == s.tips) ties.indices.firstOrNull { ties[it].size < y.stalls[it].tips }?.let { sel = it } }
    fun written() = if (many) "poles " + ties[0].sorted().joinToString("+") { "${num(y.poles[it].x)},${num(y.poles[it].y)}" } else y.write(ties.map { it.toSet() })
    fun question(): Q { if (!many) return Make.tie(y); val s = y.stalls[0]; fun w(l: Collection<Int>) = "poles " + l.sorted().joinToString("+") { "${num(y.poles[it].x)},${num(y.poles[it].y)}" }
        val half = y.poles.indices.filter { abs(y.off(0, it) - s.out / 2) < 0.05 }; val slant = y.poles.indices.filter { abs(y.slant(0, it) - s.out) < 0.35 }; val a = w(works); return Q(Make.TIE, 0.42, a, mapOf(Bug.HALF to half, Bug.SLANT to slant).filterValues { it.isNotEmpty() }.mapValues { w(it.value) }.filterValues { it != a }, Task.Tie(y), "", "m²", emptyList(), 3) }
    /** What the sun says about stall [s]: above 0 is still in the sun, below 0 is more shade than was asked. */
    fun bare(s: Int) = y.stalls[s].wants - y.shade(s, ties[s].toSet())
}
internal fun ordinalOf(level: Double) = when { level < 0.30 -> 1; level < 0.44 -> 2; level < 0.56 -> 3; level < 0.68 -> 4; level < 0.80 -> 5; else -> 6 }
internal fun dayOf(rng: Random, growth: Int): Day = when (growth) { 1 -> Day(Yards.make(rng, 1, one = false), true); 2 -> Day(Yards.make(rng, 2), false); 3 -> Day(Yards.make(rng, 3), false); 4 -> Day(Yards.make(rng, 2, Yards.Kind.FOUR), false); 5 -> Day(Yards.make(rng, 3, Yards.Kind.SLANTED), false); else -> Day(Yards.make(rng, 4), false) }

@Composable
internal fun Bazaar(stage: Stage) { var growth by remember { mutableIntStateOf(ordinalOf(stage.level())) }; var n by remember { mutableIntStateOf(0) }; val day = remember(n) { dayOf(stage.rng, growth) }; var told by remember(n) { mutableStateOf(false) }; var won by remember { mutableStateOf<Yard?>(null) }; LaunchedEffect(n) { stage.asked() }
    val easy = stage.level() < 0.45
    YardPlay(stage, day, if (day.many) "'${day.y.stalls[0].name}' ordered '${nice(day.y.stalls[0].wants)} m²' of shade. Tap 'every' pole that would give just that." else "Tie each cloth to the pole that gives the 'shade' ordered.", square = easy, onNoon = { if (!told) { told = true; val q = day.question(); stage.answered(q, day.written(), day.right, guess = 0.17, stage = 3, turned = 0.0) }; if (day.right) won = day.y }) { right ->
        if (right) Reach { Pick("Leave the yard") { stage.done(Keep.shade(day.y)) }; Go("Another yard") { growth = min(6, growth + 1); n++ } } else Reach { Pick("Leave the yard") { stage.done(won?.let(Keep::shade)) }; Go("Move a cloth") { day.sun = 0f; day.note = "again" } } } }

/** A yard until noon. [after] gives the buttons once the sun stands high. */
@Composable
internal fun YardPlay(stage: Stage, day: Day, task: String, square: Boolean, under: String = "", onNoon: () -> Unit, extra: (@Composable () -> Unit)? = null, over: String? = null, after: @Composable (Boolean) -> Unit) { val y = day.y; val sounds = LocalSounds.current; val noon = day.sun >= 1f; val s = y.stalls[day.sel]
    val wrong = if (noon && !day.right && !day.many) y.stalls.indices.firstOrNull { abs(day.bare(it)) > 1e-6 } else null
    val say = if (noon && over != null) over else if (noon) { if (day.many) { val hit = day.ties[0].count { it in day.works }; val miss = day.works.size - hit; val bad = day.ties[0].size - hit; if (day.right) "All ${day.works.size}, and they stand in a 'line', level with the string." else if (bad > 0) "$bad of these ${if (bad == 1) "gives" else "give"} a 'different' shade. The numbers show how much." else "Right so far, and there ${if (miss == 1) "is one more pole" else "are $miss more poles"} like them." }
        else if (wrong == null) "Every stall has just the 'shade' it ordered." else day.bare(wrong).let { b -> "'${y.stalls[wrong].name}': '${nice(abs(b))} m²' ${if (b > 0) "still in the sun" else "too much shade"}." } }
        else if (day.rising) "The sun climbs…" else if (day.note == "taken") "That pole holds another cloth. One 'cloth' to a pole." else if (day.note.startsWith("cross")) "It would lie over the cloth of '${day.note.drop(6)}'. Try another pole." else if (day.tape) (if (day.from != null && day.to != null) "That is '${tenth(day.from!! far day.to!!)} m'. Pull the tape between any two spots." else "Pull the 'tape' between two spots: poles, hooks, or any place on a wall.") else if (day.note == "again") "Morning again. Untie what was wrong, and find it another 'pole'." else task
    Place(say, if (day.sun > 0.5f) NOON else DAWN, under = if (noon || day.rising) "" else under, light = day.sun <= 0.5f, high = 132, pad = { if (noon) after(day.right) else {
        for (row in y.stalls.indices.chunked(if (y.stalls.size == 4) 2 else 3)) Reach { row.forEach { i -> val st = y.stalls[i]; Pick("${st.name.first()}  ${nice(st.wants)} m²", on = i == day.sel, says = "${st.name} wants ${nice(st.wants)} m² of shade") { day.sel = i; day.tape = false; day.note = "" } } }
        Reach { extra?.invoke(); Pick("Tape", on = day.tape) { day.tape = !day.tape; day.from = null; day.to = null; day.note = "" }; Go("Noon", day.ready && !day.rising) { day.rising = true; day.tape = false; day.note = "" } } } }) {
        YardScene(stage.still, day, square) { onNoon(); if (day.right) sounds.good() else sounds.thud() } } }
internal val DAWN = down(Color(0xFF26304F), Color(0xFF34406A), Color(0xFF2B3557)); internal val NOON = down(Color(0xFFFFF0CF), Color(0xFFFFE3AE), Color(0xFFF5D08E))

/** Which way is out of a stall's wall and into the yard. */
private fun inward(s: Stall) = (s.b - s.a).unit.left.let { if (it dot (mid(s.a, s.b) - P(Yards.W / 2, Yards.H / 2)) > 0) it * -1.0 else it }
/** Where the loose corners hang before they are tied: near their string, and clear of every pole, of each other and of the length written there. */
internal fun hanging(y: Yard): List<List<P>> { val taken = ArrayList(y.poles); return y.stalls.map { s -> val e = (s.b - s.a).unit; val n = inward(s); val read = mix(s.a, s.b, 0.24) + n * 0.8
    List(s.tips) { j -> val m = mid(s.a, s.b) + if (s.tips == 2) (s.b - s.a) * (if (j == 0) 0.25 else -0.25) else P(0.0, 0.0); fun free(p: P) = min(taken.minOf { it far p }, read far p)
        val spots = listOf(1.1, 1.5, 1.9).flatMap { out -> listOf(0.0, 0.4, -0.4, 0.8, -0.8, 1.2, -1.2, 1.6, -1.6).map { m + n * out + e * it } }.filter { (it - s.a).dot(e) in 0.1 * s.wide..0.9 * s.wide && it.x in 0.8..Yards.W - 0.8 && it.y in 0.8..Yards.H - 0.8 }.ifEmpty { listOf(m + n * 1.1) }
        (spots.firstOrNull { free(it) >= 1.05 } ?: spots.maxBy(::free)).also { taken += it } } } }

private val strip = Path(); private val stone = Path()
@Composable
private fun BoxWithConstraintsScope.YardScene(still: Boolean, k: Day, square: Boolean, onNoon: () -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val y = k.y
    val u = min((w - 56 * d) / Yards.W, (h - 52 * d) / Yards.H); val v = remember(w, h) { V(Offset((w - u * Yards.W) / 2, (h + u * Yards.H) / 2), u) }; val awake = rememberAwake()
    val t by rememberFrames(true, awake) { dt -> if (k.rising) { k.sun = if (still) 1f else min(1f, k.sun + dt / 1.6f); if (k.sun >= 1f) { k.rising = false; onNoon() } } }
    // Flagstones of all sizes: nothing here can be counted instead of measured.
    val flags = remember(w, h) { val r = Random(11); ArrayList<Pair<Offset, Size>>().apply { var yy = 0f; val tall = u * Yards.H; val wide = u * Yards.W; while (yy < tall) { val hh = min(u * (0.7f + 0.75f * r.nextFloat()), tall - yy); var x = 0f; while (x < wide) { val ww = min(u * (0.8f + 1.5f * r.nextFloat()), wide - x); add(Offset(v.o.x + x, v.o.y - tall + yy) to Size(ww, hh)); x += ww }; yy += hh } } }
    val tones = remember { val r = Random(3); List(400) { r.nextFloat() } }
    /** Where the loose corner hangs before it is tied. */
    val hang = remember(y) { hanging(y) }; fun loose(i: Int, j: Int): P = hang[i][j]
    /** The letter of a stall, on its wall. */
    fun out(s: Stall): Offset { val m = mid(s.a, s.b); val o = v.at(m - inward(s)) - v.at(m); return o / o.getDistance() }
    fun badge(s: Stall) = v.at(mid(s.a, s.b)) + out(s) * ((if (s.slanted) 14 else 9) * d)
    // What each cloth shades is written on it at noon, clear of the letters and of each other.
    val tags = if (k.sun < 1f || k.many) emptyList() else remember(k.ties.toList(), w, h) { val put = ArrayList<Triple<String, Offset, Float>>(); y.stalls.forEachIndexed { i, s -> val good = abs(k.bare(i)) < 1e-6; val half = (if (good) 32 else 58) * d; val c = v.at(org.navgurukul.geometry.core.geo.centroid(y.cloth(i, k.ties[i].toSet()))).let { it.copy(x = it.x.coerceIn(half, max(half, w - half))) }
        fun clear(p: Offset) = y.stalls.none { z -> badge(z).let { abs(it.x - p.x) < half + 14 * d && abs(it.y - p.y) < 25 * d } } && put.none { abs(it.second.x - p.x) < half + it.third + 2 * d && abs(it.second.y - p.y) < 25 * d }
        val at = listOf(0, 14, -14, 26, -26, 38, -38, 50, -50).map { c + Offset(0f, it * d) }.firstOrNull(::clear) ?: c; put += Triple("${nice(y.shade(i, k.ties[i].toSet()))} m²" + if (good) "" else ", not ${nice(s.wants)}", at, half) }; put }
    fun pole(p: P, by: Double) = y.poles.indices.minByOrNull { y.poles[it] far p }?.takeIf { (y.poles[it] far p) < by }
    /** The tape holds on to poles and hooks, and slides along walls and strings. */
    fun snap(p: P): P { (y.poles + y.stalls.flatMap { listOf(it.a, it.b) }).minByOrNull { it far p }?.let { if ((it far p) < 0.55) return it }; y.stalls.filter { it.slanted }.firstOrNull { org.navgurukul.geometry.core.geo.gapToPiece(p, it.a, it.b) < 0.5 }?.let { return foot(p, it.a, it.b) }
        val x = p.x.coerceIn(0.0, Yards.W.toDouble()); val z = p.y.coerceIn(0.0, Yards.H.toDouble()); return if (x < 0.6) P(0.0, z) else if (x > Yards.W - 0.6) P(Yards.W.toDouble(), z) else if (z < 0.6) P(x, 0.0) else if (z > Yards.H - 0.6) P(x, Yards.H.toDouble()) else P(x, z) }
    fun press(i: Int) { k.tie(i); if (k.note.isEmpty()) { sounds.pop(); buzz() } else sounds.thud() }
    val grab = remember { IntArray(1) }; val free = !k.rising && k.sun <= 0f
    Canvas(Modifier.fillMaxSize().testTag("yard").wakes(awake).semantics { contentDescription = "A yard from above, 10 metres by 12, with ${y.poles.size} poles. " + y.stalls.withIndex().joinToString(" ") { (i, s) -> "${s.name}: string of ${tenth(s.wide)} metres, ${k.ties[i].size} of ${if (k.many) "some" else "${s.tips}"} corners tied." } }.fingerFor("${k.tape}$free", onDown = { q -> val p = v.back(q); if (!free) false else if (k.tape) { k.from = snap(p); k.to = null; true } else { grab[0] = 0
            // The knot that is nearest: it can be pulled. Its stall is the one worked on from now.
            val near = y.stalls.indices.flatMap { i -> List(y.stalls[i].tips) { j -> Triple(i, j, k.ties[i].getOrNull(j)?.let { y.poles[it] } ?: loose(i, j)) } }.minByOrNull { it.third far p }; if (near != null && (near.third far p) < 0.8 && !(k.many && k.ties[0].isNotEmpty() && pole(p, 0.8) != null)) { grab[0] = 1 + near.first }; true } },
        onMove = { q, _ -> val p = v.back(q); if (k.tape) k.to = snap(p) else if (grab[0] > 0) { k.pulled = p; k.sel = grab[0] - 1 } },
        onUp = { q, tap -> val p = v.back(q); k.pulled = null; if (k.tape) { if (tap) { k.to = null } else if (k.to != null) sounds.pop() } else if (tap) { val i = pole(p, 1.0); if (i != null) press(i) else y.stalls.indices.firstOrNull { org.navgurukul.geometry.core.geo.gapToPiece(p, y.stalls[it].a, y.stalls[it].b) < 0.9 }?.let { k.sel = it; sounds.pop() } } else if (grab[0] > 0) { val i = pole(p, 1.1); val t = k.ties[k.sel]; if (i != null && i !in t) { if (!k.many && t.size >= y.stalls[k.sel].tips && y.stalls[k.sel].tips == 1) k.ties[k.sel] = emptyList(); val s = k.sel; k.tie(i); if (k.note.isNotEmpty()) { k.ties[s] = t; sounds.thud() } else { sounds.pop(); buzz() } } } })) {
        val sun = ease(k.sun); fun c(a: Color, b: Color) = lerp(a, b, sun)
        val tl = v.at(0.0, Yards.H.toDouble()); val br = v.at(Yards.W.toDouble(), 0.0); val wall = 17 * d
        drawRoundRect(c(Color(0xFF55496A), Color(0xFFB9743F)), Offset(tl.x - wall, tl.y - wall), Size(br.x - tl.x + 2 * wall, br.y - tl.y + 2 * wall), CornerRadius(6 * d)); drawRoundRect(c(Color(0xFF6D5F85), Color(0xFFD99A5E)), Offset(tl.x - wall + 3 * d, tl.y - wall + 3 * d), Size(br.x - tl.x + 2 * wall - 6 * d, br.y - tl.y + 2 * wall - 6 * d), CornerRadius(4 * d))
        drawRect(c(Color(0xFF3B4468), Color(0xFFD9B98A)), tl, Size(br.x - tl.x, br.y - tl.y)); flags.forEachIndexed { i, (o, z) -> val g = tones[i % 400]; drawRoundRect(c(lerp(Color(0xFF465078), Color(0xFF525D88), g), lerp(Color(0xFFF1D9AE), Color(0xFFFBE9C6), g)), o + Offset(1f * d, 1f * d), Size(max(1f, z.width - 2 * d), max(1f, z.height - 2 * d)), CornerRadius(2.5f * d)) }
        // The cloths: only strings until the sun is up.
        y.stalls.forEachIndexed { i, s -> val a = v.at(s.a); val b = v.at(s.b); val col = dye[i % 4]; val own = if (k.many) k.ties[0].map { listOf(it) } else listOf(k.ties[i])
            for ((n, tie) in own.withIndex()) { val full = tie.size == s.tips; val pts = tie.map { y.poles[it] }; val ps = if (full) s.cloth(pts) else null
                if (ps != null) { strip.lay(v, ps); if (sun > 0) { val good = if (k.many) tie[0] in k.works else abs(k.bare(i)) < 1e-6; val cv = drawContext.canvas; cv.save(); cv.translate(0f, 5 * d * sun); drawPath(strip, Color(0xFF3A2A18).copy(alpha = 0.30f * sun)); cv.restore(); drawPath(strip, col.copy(alpha = (if (k.many) 0.30f else 0.72f) * sun)); if (!good) strokes(strip, d, Color.White.copy(alpha = 0.8f * sun), 9f) }; drawPath(strip, if (sun > 0.5f) dyeInk[i % 4] else col, style = Stroke((if (i == k.sel) 3f else 2.2f) * d, join = StrokeJoin.Round)) }
                else for (p in pts) { drawLine(col, a, v.at(p), 2.2f * d); drawLine(col, b, v.at(p), 2.2f * d) } }
            if (!k.many && k.ties[i].size < s.tips || k.many && k.ties[0].isEmpty()) for (j in k.ties[i].size until s.tips) { val p = v.at(loose(i, j)) + Offset(0f, 1.5f * d * sin(t * 1.7f + i)); drawLine(col.copy(alpha = 0.7f), a, p, 1.8f * d, pathEffect = dashes.fine); drawLine(col.copy(alpha = 0.7f), b, p, 1.8f * d, pathEffect = dashes.fine) }
            drawLine(col, a, b, 5 * d, StrokeCap.Round); for (p in listOf(a, b)) { drawCircle(Color.White, 5 * d, p); drawCircle(dyeInk[i % 4], 3 * d, p) } }
        k.pulled?.let { p -> val s = y.stalls[k.sel]; val q = v.at(p); drawLine(dye[k.sel % 4], v.at(s.a), q, 2.4f * d); drawLine(dye[k.sel % 4], v.at(s.b), q, 2.4f * d) }
        for ((i, p) in y.poles.withIndex()) { val q = v.at(p); drawCircle(Color.Black.copy(alpha = 0.25f), 9.5f * d, q + Offset(1.5f * d, 2.5f * d)); drawCircle(c(Color(0xFFB98A5A), Color(0xFF8A5428)), 9 * d, q); drawCircle(c(Color(0xFFF0CFA0), Color(0xFFE6B77A)), 6 * d, q); drawCircle(c(Color(0xFFB98A5A), Color(0xFF8A5428)), 2 * d, q); if (k.ties.any { i in it }) drawCircle(Color.White, 11.5f * d, q, style = Stroke(2 * d)) }
        // Knots that can be pulled, a letter on the wall for each stall, and what the string measures.
        if (free) y.stalls.forEachIndexed { i, s -> if (!k.many || k.ties[0].isEmpty()) for (j in k.ties[i].size until s.tips) { val p = v.at(loose(i, j)) + Offset(0f, 1.5f * d * sin(t * 1.7f + i)); if (i == k.sel) drawCircle(Color.White.copy(alpha = 0.25f + 0.15f * sin(t * 3)), 15 * d, p); drawCircle(Color.White, 8 * d, p); drawCircle(dye[i % 4], 5.5f * d, p) } }
        y.stalls.forEachIndexed { i, s -> val o = out(s); val p = badge(s); drawCircle(Color.White, 11.5f * d, p); drawCircle(dyeInk[i % 4], 10 * d, p); label(set, "${s.name.first()}", p, d, Color.White, Color.Transparent, 14f); if (i == k.sel && free) label(set, "${tenth(s.wide)} m", v.at(mix(s.a, s.b, 0.24)) - o * ((if (abs(o.x) > abs(o.y)) 24 else 15) * d), d, Hue.along, size = 13f) }
        if (k.sun >= 1f && k.many) k.ties[0].forEach { p -> label(set, nice(y.shade(0, setOf(p))), v.at(y.poles[p]) + Offset(0f, -20 * d), d, if (p in k.works) Hue.cover else Hue.ink, size = 14f) }; for ((s, c) in tags) label(set, s, c, d, Hue.cover, size = 14f)
        if (k.many && k.sun >= 1f && k.right && k.works.size > 1) { val s = y.stalls[0]; val p = y.poles[k.works.first()]; val e = (s.b - s.a).unit; val from = p - e * 20.0; val to = p + e * 20.0; drawLine(Hue.up, v.at(from), v.at(to), 2.2f * d, pathEffect = dashes.long) }
        if (k.tape) { val a = k.from; val b = k.to; if (a != null) { val p = v.at(a); drawCircle(Color(0xFFFFE36E), 7 * d, p); if (b != null) { val q = v.at(b); drawLine(Color(0xFF6B4E00), p, q, 6 * d, StrokeCap.Round); drawLine(Color(0xFFFFE36E), p, q, 4 * d, StrokeCap.Round); drawCircle(Color(0xFFFFE36E), 7 * d, q)
            // The square corner shows itself only while the yards are easy.
            if (square) y.stalls.firstOrNull { s -> listOf(a, b).any { org.navgurukul.geometry.core.geo.gap(it, s.a, s.b) < 0.02 } && abs(((b - a).unit) dot (s.b - s.a).unit) < 0.035 }?.let { s -> val f = if (org.navgurukul.geometry.core.geo.gap(a, s.a, s.b) < 0.02) a else b; val g = if (f == a) b else a; val e1 = (g - f).unit * 0.42; val e2 = (mid(s.a, s.b) - f).let { if (it.len < 1e-6) (s.b - s.a).unit else it.unit } * 0.42; drawLine(Color.White, v.at(f + e1), v.at(f + e1 + e2), 2.4f * d); drawLine(Color.White, v.at(f + e2), v.at(f + e1 + e2), 2.4f * d) }
            label(set, "${tenth(a far b)} m", mix(p, q, 0.5f), d, Hue.ink, Color(0xFFFFF3C0), 16f) } } } }
    if (free) for ((i, p) in y.poles.withIndex()) QuietSpot("Pole ${nice(p.x)} across, ${nice(p.y)} up", v.at(p), enabled = true) { if (k.tape) { if (k.from == null || k.to != null) { k.from = p; k.to = null } else k.to = p } else press(i) }
    if (free && k.tape) y.stalls[k.sel].let { s -> for ((n, q) in listOf("The left end of its string" to s.a, "The other end of its string" to s.b)) QuietSpot(n, v.at(q)) { if (k.from == null || k.to != null) { k.from = q; k.to = null } else k.to = q }
        k.from?.let { f -> if (y.poles.any { it.near(f) }) QuietSpot("The wall, square-on from that pole", v.at(foot(f, s.a, s.b))) { k.to = foot(f, s.a, s.b) } } }
}
