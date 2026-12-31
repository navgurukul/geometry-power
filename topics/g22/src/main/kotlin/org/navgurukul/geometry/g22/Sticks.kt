package org.navgurukul.geometry.g22

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.min
import kotlin.math.sqrt

// "Same two sticks, three corners". Two sticks on a hinge, an elastic between their free ends, and one square block that can stand in any corner.

internal val BIRCH = Brush.verticalGradient(listOf(Color(0xFFFFF8E6), Color(0xFFFBEBC8), Color(0xFFF1D9A6)))
internal fun DrawScope.grain(u: Float) { val c = Color(0xFFCFA765).copy(alpha = 0.28f); for (i in 0..11) { val y = size.height * (i + 0.4f) / 12f; val s = ((i * 37) % 11 - 5) * u; drawLine(c, Offset(0f, y), Offset(size.width, y + s), (1f + i % 3) * u) } }

/** Two sticks [a] and [b] long on a hinge that is open [deg]. The elastic closes the triangle. */
internal class Hinged(val a: Double, val b: Double, val lean: Double, deg: Double) { var deg by mutableDoubleStateOf(deg)
    /** The hinge, the free end of [a], the free end of [b]. */
    val ends get() = listOf(P.O, P.polar(a, lean + deg), P.polar(b, lean))
    val across get() = Trio.across(a, b, deg)
    /** The corner at end [i] now. */
    fun corner(i: Int): Double { val e = ends; return org.navgurukul.geometry.core.geo.angle(e[(i + 1) % 3], e[i], e[(i + 2) % 3]) }
    /** How far the hinge is open when the corner at end [i] is square; null when that can never be. */
    fun clicks(i: Int): Double? = when (i) { 0 -> 90.0; 1 -> if (a < b) acos(a / b) * 180 / PI else null; else -> if (b < a) acos(b / a) * 180 / PI else null }
    /** The same swing as far as the block lets it go: it clicks when it comes to the square, or passes it. */
    fun swing(to: Double, at: Int, room: IntProgression = 12..168): Double { val t = to.coerceIn(room.first.toDouble(), room.last.toDouble()); val c = (if (at < 0) null else clicks(at)) ?: return t; return if (abs(t - c) < 1.6 || (deg - c) * (t - c) < 0) c else t } }

/** The bench. [at] is the corner where the block stands, -1 when it lies loose. [tag] is what is written on the elastic. */
@Composable
internal fun BoxWithConstraintsScope.Bench(s: Hinged, step: Any?, still: Boolean, at: Int, tag: String, rigid: Boolean = false, swing: ((Double) -> Unit)? = null, want: Int = -1, onBlock: ((Int) -> Unit)? = null, sweep: IntProgression = 12..168 step 12) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val awake = rememberAwake(); val time by rememberFrames(!still && onBlock != null, awake)
    val span = remember(s) { val e = listOf(P.O, P.polar(s.b, s.lean)) + sweep.map { P.polar(s.a, s.lean + it) }; Span.of(e).wider(0.03 * s.b) }; val plot = remember(w, h, s) { Plot(Rect(30 * d, 26 * d, w - 30 * d, h - 58 * d), span) }
    val park = Offset(w - 56 * d, h - 40 * d); val ends = s.ends; val size = min(40 * d / plot.scale.toDouble(), 0.42 * min(s.a, s.b)); var held by remember { mutableStateOf<Offset?>(null) }; val mode = remember { intArrayOf(0) }; val grab = remember { doubleArrayOf(0.0) }; val names = listOf("The corner between the sticks", "The far end of the ${num(s.a)}", "The far end of the ${num(s.b)}")
    fun put(i: Int): Block { val o = ends[(i + 1) % 3]; val p = ends[(i + 2) % 3]; return if (i == 1) Block.into(P.O, ends[1], ends[2], size) else if (i == 0) Block.into(p, ends[0], o, size) else Block.into(P.O, ends[2], ends[1], size) }
    val block = if (at >= 0) put(at) else null
    Canvas(Modifier.fillMaxSize().wakes(awake).testTag("bench").semantics { contentDescription = "Two sticks on a hinge, ${num(s.a)} and ${num(s.b)} long, with ${if (rigid) "a third stick" else "an elastic"} between their ends. " + if (at < 0) "The block lies loose." else names[at] + if (block!!.fits) ": the block fits." else ": the block does not fit." }.stroke(step, onDown = { p -> mode[0] = if (onBlock != null && at < 0 && (p - park).getDistance() < 48 * d) 1 else if (swing != null && min(gapToPiece(plot.back(p), P.O, ends[1]) * plot.scale, (p - plot.at(ends[1])).getDistance().toDouble()) < 48 * d) 2 else if (onBlock != null && at < 0) 3 else 0
            if (mode[0] == 1) held = p; if (mode[0] == 2) grab[0] = norm(plot.back(p).dir - s.lean) - s.deg; mode[0] > 0 },
        onMove = { p, _ -> when (mode[0]) { 1 -> held = p; 2 -> { val t = plot.back(p).let { if (it.len < 0.12 * s.a) return@let null else norm(it.dir - s.lean - grab[0]) }; if (t != null) swing?.invoke(if (t > 270) 12.0 else t) } } },
        onUp = { p, tapped -> when (mode[0]) { 1 -> { val i = (0..2).minBy { (plot.at(ends[it]) - p).getDistance() }; if (tapped && want >= 0) onBlock?.invoke(want) else if ((plot.at(ends[i]) - p).getDistance() < 70 * d && (p - park).getDistance() > 30 * d) onBlock?.invoke(i); held = null }; 3 -> if (tapped) (0..2).minBy { (plot.at(ends[it]) - p).getDistance() }.let { if ((plot.at(ends[it]) - p).getDistance() < 48 * d) onBlock?.invoke(it) } }; mode[0] = 0 })) { val u = d; grain(u)
        path.trace(plot, ends); drawPath(path, Color(0xFFF2B233).copy(alpha = 0.16f)); val (c, p, q) = ends.map(plot::at); val fits = block?.fits == true
        if (rigid) stick(p, q, Side.C.rim, u, 8f) else elastic(p, q, Side.C.rim, u, (6.5 * sqrt(s.b / s.across).coerceIn(0.5, 1.3)).toFloat())
        stick(c, q, Side.B.rim, u, 11f); stick(c, p, Side.A.rim, u, 11f); if (block != null) block(block.corners.map(plot::at), path, u, fits); pin(c, u, 7f); pin(p, u, 5f); pin(q, u, 5f)
        if (block == null && onBlock != null) { val o = held ?: park; block(loose(o, plot.px(size), -38.0), path, u); if (want >= 0 && held == null) nudge(o, plot.at(ends[want]), time, u, still, Hue.syrupDark) }
        val m = centroid(ends); beside(set, plot, ends[0], ends[1], m, num(s.a), u, Hue.a); beside(set, plot, ends[0], ends[2], m, num(s.b), u, Hue.b); if (tag.isNotEmpty()) beside(set, plot, ends[1], ends[2], m, tag, u, Hue.c, gap = 9f)
        if (swing != null && !fits) { val e = unit(p - c); handle(mix(c, p, if (at == 1) 0.30f else 0.72f), Offset(-e.y, e.x), u, mode[0] == 2) } }
    if (onBlock != null && at < 0) for (i in 0..2) QuietSpot(names[i], plot.at(ends[i])) { onBlock(i) } }

/** One place for the block: put it there, say what to expect, swing until it clicks, see the sum. */
private class Try(val at: Int, val typed: Boolean)

@Composable
internal fun MoveWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val deep = stage.depth >= 3; val lean = remember { val k = stage.pose().tilt; (6 + 26 * k) * (if (stage.rng.nextBoolean()) 1 else -1) + (if (stage.rng.nextBoolean()) 70 else 250) }
    val tries = remember { if (deep) listOf(Try(1, true), Try(0, true), Try(2, false)) else listOf(Try(0, false), Try(1, false), Try(2, false)) }
    key(at) { if (at < 3) Place3(stage, tries[at], lean, first = at == 0) { at++ } else { val q = remember { if (stage.rng.nextInt(3) > 0) Make.short(stage.rng, stage.world, plain = true) else Make.long(stage.rng, stage.world, plain = true) }; AskView(stage, q) { stage.done(Keep.moved()) } } } }

@Composable
private fun Place3(stage: Stage, t: Try, lean: Double, first: Boolean, onDone: () -> Unit) { val s = remember { Hinged(6.0, 10.0, lean, if (t.at == 0) 48.0 else if (t.at == 1) 104.0 else 80.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var step by remember { mutableIntStateOf(0) } // 0 put the block, 1 say, 2 swing, 3 done
    var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; var retry by remember { mutableStateOf("") }; var low by remember { mutableDoubleStateOf(s.deg) }; var high by remember { mutableDoubleStateOf(s.deg) }; val q: NumberQ = remember { if (t.at == 0) ThirdLong(6, 10, null, "", false) else ThirdShort(10, 6, null, "", false) }; var astray by remember { mutableIntStateOf(-1) }; val sweep = when (t.at) { 0 -> 40..100 step 10; 1 -> 46..106 step 10; else -> 30..110 step 10 }
    fun swing(to: Double) { if (step != 2) return; val v = s.swing(to, t.at, sweep); if (v == s.deg) return; s.deg = v; low = min(low, v); high = maxOf(high, v); if (t.at != 2 && s.clicks(t.at) == v) { sounds.strikes(18.0, 420.0, 520.0); buzz(); step = 3 } else if (t.at == 2 && low < 38 && high > 100) { sounds.pop(); step = 3 } }
    fun put(i: Int) { if (step != 0) return; if (i == t.at) { sounds.strikes(18.0, 420.0, 520.0); buzz(); astray = -1; step = 1; stage.asked() } else { astray = i; sounds.thud() } }
    val place = listOf("'between' the two sticks", "at the far end of the 'a:6'", "at the far end of the 'b:10'")[t.at]; val yes = if (t.typed && said == q.answer || said == (if (t.at == 0) "longer" else "shorter")) "Yes" else "It is"; val end = when (t.at) { 0 -> (if (yes == "Yes") "Yes" else "It is 'c:√136'") + ": the 'c:elastic' faces the block, so it is the long side. Add."; 1 -> (if (yes == "Yes") "Yes" else "It is 'c:8'") + ": now the 'b:10' faces the block, so it is the long side. Take away."; else -> "Never: here the 'a:6' would have to be the longest, and it is too short." }
    val say = when (step) { 0 -> if (astray >= 0) "That is another corner. Put the block $place." else if (first) "Two sticks, one elastic. Put the square block $place." else "Same sticks, another corner: put the block $place."; 1 -> if (t.at == 2) "Swing the 6 as you like: will the block 'ever' fit here?" else if (t.typed) "When the corner at the block is square, how long is the 'c:elastic'?" else "When this corner is square, will the 'c:elastic' be longer than the 10?"
        2 -> if (t.at == 2) "Swing the 'a:6' both ways, as far as it goes. Does the block ever fit?" else "Swing the 'a:6' until the block fits: 'click'."; else -> end }
    Hall(say, BIRCH, under = if (step == 1) retry else "", high = 138, pad = { when (step) {
        1 -> if (t.at == 2) Reach { Pick("Yes") { said = "yes"; step = 2 }; Pick("No, never") { said = "no"; step = 2 } } else if (t.typed) Keys(typed, { typed = it }) { val g = q.hear(it) ?: return@Keys; retry = q.again(it) ?: ""; if (retry.isNotEmpty()) { typed = ""; return@Keys }; said = g; stage.answered(q, g, stage = 2, turned = 0.0, look = Look.of(s.ends)); step = 2 } else Reach { Pick("Longer") { said = "longer"; step = 2 }; Pick("Shorter") { said = "shorter"; step = 2 } }
        2 -> Reach { Hold("Open", "Open the hinge") { swing(s.deg + 3) }; Hold("Close", "Close the hinge") { swing(s.deg - 3) } }
        3 -> { Sum(if (t.at == 0) "'a:6²' + 'b:10²' = 'c:136',  'c:√136' ≈ 11.7" else if (t.at == 1) "'b:10²' − 'a:6²' = 'c:64',  'c:√64' = 8" else "'a:36' is less than 'b:100'"); Go("Go on", onClick = onDone) } } }) {
        Bench(s, step, stage.still, if (step == 0) -1 else t.at, if (step < 3) "?" else if (t.at == 0) "√136" else if (t.at == 1) "8" else "", swing = if (step == 2) ::swing else null, want = t.at, onBlock = if (step == 0) ::put else null, sweep = sweep) } }
