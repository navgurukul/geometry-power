package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// The cut earth comes off as a sheet of paper. A pin on a leaning side, a square-on cut through it, and the corner turns over.

internal val BENCH = down(Color(0xFFF6EAD6), Color(0xFFE9D3B0), Color(0xFFDDBE92))

/** A sheet, its two leaning sides, and where the pin is in each. */
internal class Bench(val l: Lying) { val es = edges(l.b, l.c, l.h, l.off); val pins = arrayOf(mutableDoubleStateOf(0.2), mutableDoubleStateOf(0.2)); val turned = arrayOf(mutableStateOf(es[0].straight), mutableStateOf(es[1].straight))
    /** The side that is being straightened now, or −1. */
    val now get() = (0..1).firstOrNull { !turned[it].value } ?: -1
    var swing by mutableFloatStateOf(0f); var going by mutableStateOf(false)
    val box get() = now < 0
    fun put(t: Double) { swing = 0f; going = false; if (now >= 0) pins[now].doubleValue = t.coerceIn(0.06, 0.94) }
    fun turn() { if (now < 0) return; val p = pins[now]; if (abs(p.doubleValue - 0.5) < 0.05) p.doubleValue = 0.5; swing = 0f; going = true }
    val fits get() = now >= 0 && pins[now].doubleValue == 0.5
    /** The corners of what stays, going round, when side [i] is cut at its pin. */
    fun body(cut: (Int) -> Boolean): List<P> { fun up(i: Int): List<P> { val e = es[i]; if (e.straight || !cut(i)) return listOf(e.low, e.high); val m = e.pin(pins[i].doubleValue); return if (e.corner == e.low) listOf(P(m.x, 0.0), m, e.high) else listOf(e.low, m, P(m.x, l.h)) }
        return (up(1) + up(0).reversed()).let { ps -> ps.filterIndexed { i, p -> i == 0 || !p.near(ps[i - 1], 1e-9) } } }
    /** The straight box it becomes. */
    val x0 get() = es[0].pin(0.5).x; val x1 get() = es[1].pin(0.5).x
    val straight get() = listOf(P(x0, 0.0), P(x1, 0.0), P(x1, l.h), P(x0, l.h))
}

/** What the app hears about a sheet, by its shape. */
internal fun sheetOf(l: Lying): Q { val t = num(l.holds); val bugs = if (l.c == 0.0) mapOf(Bug.HALF to num(l.b * l.h)) else if (l.b == l.c) mapOf(Bug.SLANT to num(l.b * l.slant)) else mapOf(Bug.WALL to num(maxOf(l.b, l.c) * l.h), Bug.HALF to num((l.b + l.c) * l.h))
    return if (l.c == 0.0) Q(Make.TRI, 0.24, t, bugs, Task.Tri(l.b, l.h, l.off, null, null), "", "m²", emptyList(), 2) else if (l.b == l.c) Q(Make.PUSH, 0.24, t, bugs, Task.Push(l.b, Slant(l.off, l.h, l.slant), false), "", "m²", emptyList(), 2) else Q(Make.LEVEL, 0.35, t, bugs, Task.Level(Hill(l.b, l.c, l.h), Task.What.AREA), "", "m²", emptyList(), 3) }

/** Sheets one after another. The learner says how much a sheet covers before cutting it, except the first one, unless [first]. */
@Composable
internal fun Straighten(stage: Stage, sheets: List<Lying>, lift: Boolean, first: Boolean = false, letters: Boolean = false, onDone: () -> Unit) { var i by remember { mutableIntStateOf(0) }; val b = remember(i) { Bench(sheets[i]) }; val l = b.l; val sat = remember(i) { stage.sit(l.ps) }
    var typed by remember(i) { mutableStateOf("") }; var said by remember(i) { mutableStateOf<String?>(if (i > 0 || first) null else "") }; var off by remember(i) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val truth = num(l.holds); LaunchedEffect(i) { stage.asked() }
    val piece = if (b.now >= 0) area(b.es[b.now].piece(b.pins[b.now].doubleValue)) else 0.0; val gap = if (b.now >= 0) area(b.es[b.now].gap(b.pins[b.now].doubleValue)) else 0.0; val both = !b.es[0].straight && !b.es[1].straight; val second = b.now == 1 && both
    val box = "${nice((l.b + l.c) / 2)} × ${nice(l.h)} = '${nice(l.holds)} m²'"
    val say = when { said == null -> "How many m² does this leaning sheet 'cover'? Say it, then cut."
        b.box -> (if (said.isNullOrEmpty()) "A straight 'box'! Nothing was added, nothing was lost." else if (right(said!!, truth)) "Yes, '$said'. A straight 'box' that holds just as much." else "You said $said. The straight 'box' holds '${nice(l.holds)}'.")
        b.going -> "The corner turns over…"
        b.swing >= 1f && !b.fits -> if (piece < gap) "The corner is too small: some is still 'bare'. Move the pin." else "The corner is too big and sticks out. Move the pin."
        second -> "Now the other side. Put its pin so that the corner fits."; else -> if (off > 0) "Where on the side would the corner just 'fit'?" else "The sheet comes off. Slide the pin along the 'leaning' side, and let go." }
    Place(say, BENCH, high = 130, pad = { if (said == null) Keys(typed, { typed = it }, "m²") { t -> said = t; val q = sheetOf(l); stage.answered(q.heard(t), t, right(t, truth), look = lookAt(l.ps, sat.turn), stage = q.stage, turned = turned(sat.turn)); if (right(t, truth)) sounds.good() }
        else if (b.box) { Reach { if (letters && l.b != l.c) Sum("(a + b) ÷ 2 × h") else if (letters) Sum("b × h"); Sum(box) }; Go("Go on") { if (i + 1 < sheets.size) i++ else onDone() } } else Reach { for ((t, n) in listOf(0.25 to "¼", 0.5 to "½", 0.75 to "¾")) Pick("Pin at $n", enabled = !b.going) { b.put(t); b.turn(); sounds.pop() } } }) {
        SheetScene(stage.still, b, sat, lift && i == 0, enabled = said != null, letters = letters) { if (!it) off++ } } }

private val bit = Path(); private val back = Path()
/** Earth-coloured paper with specks in it. [ps] in the sheet's own units. */
internal fun DrawScope.clay(v: V, ps: List<P>, u: Float, lift: Float = 0f, fill: Color = Hue.clay, line: Color = Hue.clayDark) { bit.lay(v, ps); sheet(bit, u, fill, line, lift) }

@Composable
private fun BoxWithConstraintsScope.SheetScene(still: Boolean, b: Bench, sat: Sat, lift: Boolean, enabled: Boolean, letters: Boolean, onRest: (Boolean) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val l = b.l; val names = rememberNames(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val all = remember(b) { l.ps + b.straight }; val v1 = remember(w, h, b) { V.fit(all, Rect(30 * d, 40 * d, w - 30 * d, h - 40 * d), sat.turn, 34 * d) }; val v0 = remember(w, h, b) { V.fit(all, Rect(30 * d, 40 * d, w - 30 * d, h - 40 * d), 0.0, 34 * d) }
    val awake = rememberAwake(); var off by remember(b) { mutableFloatStateOf(if (lift && !still) 0f else 1f) }; var glad by remember(b) { mutableFloatStateOf(0f) }
    val t by rememberFrames(true, awake) { dt -> if (off < 1f) off = minOf(1f, off + dt / 1.1f); if (b.box) glad = if (still) 1f else minOf(1f, glad + dt / 0.6f)
        if (b.going) { b.swing = if (still) 1f else minOf(1f, b.swing + dt / 0.8f); if (b.swing >= 1f) { b.going = false; val ok = b.fits; if (ok) { b.turned[b.now].value = true; b.swing = 0f; sounds.good(); buzz() } else sounds.thud(); onRest(ok) } } }
    val k = ease(off); val turn = sat.turn.let { if (it > 180) it - 360 else it }; val v = if (k >= 1f) v1 else V.fit(all, Rect(30 * d, 40 * d, w - 30 * d, h - 40 * d), turn * k, 34 * d).let { z -> V(mix(v0.o, z.o, k), mix(v0.u, z.u, k), turn * k) }
    val specks = remember(b) { val r = Random(4); List(46) { P(r.nextDouble(), r.nextDouble()) }.map { P(all.minOf { q -> q.x } + it.x * (all.maxOf { q -> q.x } - all.minOf { q -> q.x }), it.y * l.h) }.filter { org.navgurukul.geometry.core.geo.holds(l.ps, it) } }
    val grab = remember { doubleArrayOf(0.0, 0.0) }; val e = if (b.now >= 0) b.es[b.now] else null
    fun along(p: Offset): Double { val q = v.back(p); val g = e!!.high - e.low; return ((q - e.low) dot g) / (g dot g) }
    Canvas(Modifier.fillMaxSize().testTag("sheet").wakes(awake).semantics { contentDescription = if (b.box) "A straight box, ${nice(b.x1 - b.x0)} by ${nice(l.h)}." else "A leaning sheet. Its parallel sides are ${nice(l.b)} and ${nice(l.c)}, ${nice(l.h)} apart." }.fingerFor("${b.now}$enabled", onDown = { p -> if (e != null && enabled && !b.going) { grab[0] = along(p); grab[1] = b.pins[b.now].doubleValue; b.swing = 0f }; true },
        onMove = { p, _ -> if (e != null && enabled && !b.going) { val was = b.pins[b.now].doubleValue; b.put(grab[1] + along(p) - grab[0]); if ((was < 0.5) != (b.pins[b.now].doubleValue < 0.5)) sounds.note(330.0, 40, 0.1f) } },
        onUp = { p, tapped -> if (e != null && enabled && !b.going) { if (tapped) b.put(along(p)); b.turn(); sounds.pop() } })) {
        // A board to work on, with a stitched edge.
        drawRoundRect(Color(0xFFD9B47E), Offset(10 * d, 8 * d), Size(w - 20 * d, h - 12 * d), CornerRadius(18 * d)); drawRoundRect(Color(0xFFF3E1C2), Offset(13 * d, 10 * d), Size(w - 26 * d, h - 18 * d), CornerRadius(16 * d)); drawRoundRect(Color(0xFFB98A4E), Offset(20 * d, 17 * d), Size(w - 40 * d, h - 32 * d), CornerRadius(11 * d), style = Stroke(1.6f * d, pathEffect = dashes.fine))
        val u = d; val away = minOf(1f, glad) // when it is a box, the seams fade
        val body = b.body { it == b.now && enabled || it != b.now && !b.es[it].straight && b.turned[it].value }
        clay(v, body, u, 0.2f * (1 - k))
        for (i in 0..1) { val g = b.es[i]; if (g.straight) continue
            if (b.turned[i].value) clay(v, g.turned(0.5, 1.0), u, 0f, Hue.clayLight, Hue.clayDark.copy(alpha = 0.75f))
            else if (i == b.now && enabled) { val pin = b.pins[i].doubleValue; val gap = g.gap(pin); back.lay(v, gap); drawPath(back, Color.White.copy(alpha = 0.5f)); strokes(back, u, Hue.clayDark.copy(alpha = 0.5f)); drawPath(back, Hue.clayDark.copy(alpha = 0.8f), style = Stroke(1.6f * u, pathEffect = dashes.fine))
                val s = ease(b.swing); clay(v, g.turned(pin, s.toDouble()), u, sin(PI.toFloat() * s), Hue.clayLight) } }
        for (q in specks) { if (b.es.withIndex().any { (i, g) -> !g.straight && (b.turned[i].value || i == b.now && enabled) && g.pin(if (b.turned[i].value) 0.5 else b.pins[i].doubleValue).let { m -> (q.x - m.x) * g.inner < 0.1 } }) continue; drawCircle(Hue.clayDark.copy(alpha = 0.4f), 1.7f * u, v.at(q)) }
        val plot = v.plot(size); fun r(p: P) = v.r(p)
        val mid = r((all.reduce(P::plus)) / all.size.toDouble())
        val out = if (b.box) b.straight else l.ps; for (i in out.indices) plot.ink.line(v.at(out[i]), v.at(out[(i + 1) % out.size]), 2 * u)
        if (b.box) { back.lay(v, b.straight); drawPath(back, Hue.ink.copy(alpha = away), style = Stroke(3.4f * u)); val c = P(b.x0, 0.0); val q = 13 * u / v.u.toDouble(); drawLine(Hue.up, v.at(c + P(q, 0.0)), v.at(c + P(q, q)), 2.2f * u); drawLine(Hue.up, v.at(c + P(0.0, q)), v.at(c + P(q, q)), 2.2f * u)
            names(plot, names, listOf(onSide("${nice(b.x1 - b.x0)} wide", r(P(b.x0, 0.0)), r(P(b.x1, 0.0)), mid, Hue.along, 18f), onSide("${nice(l.h)} high", r(P(b.x0, 0.0)), r(P(b.x0, l.h)), mid, Hue.up, 18f)), Color(0xFFF3E1C2)) }
        else if (k >= 1f) { // the height is measured square-on, well inside when there is room
            val lo = maxOf(0.0, l.off); val hi = minOf(l.b, l.off + l.c); val x = if (l.c == 0.0) l.off else if (hi > lo) (lo + hi) / 2 else l.off; squareOn(v, P(x, l.h), P(x, 0.0), P(if (x < l.b) 1.0 else -1.0, 0.0), u, dashes); plot.ink.line(v.at(x, 0.0), v.at(x, l.h), 2 * u)
            if (e != null && enabled) { val m = v.at(e.pin(b.pins[b.now].doubleValue)); val way = (v.at(e.high) - v.at(e.low)).let { it / it.getDistance() }; if (!b.going) grip(m, way, u, Hue.deep, 0.5f + 0.5f * sin(t * 3)) else { drawCircle(Color.White, 6 * u, m); drawCircle(Hue.deep, 4 * u, m) }; plot.ink.dot(m, 16 * u) }
            names(plot, names, listOfNotNull(onSide(if (letters && l.b != l.c) "a = ${nice(l.b)}" else nice(l.b), r(P(0.0, 0.0)), r(P(l.b, 0.0)), mid, Hue.along, 18f), if (l.c > 0 && l.c != l.b) onSide(if (letters) "b = ${nice(l.c)}" else nice(l.c), r(P(l.off, l.h)), r(P(l.off + l.c, l.h)), mid, Hue.along, 18f) else null, onSide(if (letters) "h = ${nice(l.h)}" else nice(l.h), r(P(x, 0.0)), r(P(x, l.h)), null, Hue.up, 18f), if (l.b == l.c) onSide("${nice(l.slant)}", r(P(l.b, 0.0)), r(P(l.b + l.off, l.h)), mid, Hue.ink, 17f) else null), Color(0xFFF3E1C2)) }
    }
    if (e != null && enabled && k >= 1f && !b.going) for ((x, n) in listOf(0.25 to "a quarter", 0.5 to "half", 0.75 to "three quarters")) QuietSpot("Pin $n of the way up", v.at(e.pin(x))) { b.put(x); b.turn(); sounds.pop() }
}
