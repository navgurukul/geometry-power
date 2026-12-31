package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// The robot is gone. Only the ring it wiped is left, and from its edge and its hole the two bars can be worked out: the first task for someone who comes back to "Why can't it reach?"

@Composable internal fun Gone(stage: Stage, q: Bars, onDone: () -> Unit) { val sounds = LocalSounds.current
    /** The two bars as they are now. Both start as stubs. */
    val bar = remember { mutableStateListOf(1, 1) }; val moved = remember { mutableStateListOf(false, false) }; var built by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; val g = rememberRun(built, stage.still, 3400, built); val beat by remember(built) { derivedStateOf { if (g.value >= 1f) 2 else if (g.value >= 0.5f) 1 else 0 } }; LaunchedEffect(Unit) { stage.asked() }
    val far = bar[0] + bar[1]; val near = abs(bar[0] - bar[1]); val fits = far == q.hi && near == q.lo; val shown = built && beat == 2
    LaunchedEffect(shown) { if (shown) { if (fits) sounds.good() else sounds.thud() } }
    val say = if (!built) (if (misses == 0) "The robot is gone. It wiped this ring: how long were its two bars?" else "Change the bars until both 'dotted' rings fit the clean one.") else if (beat == 0) "Pulled 'straight', they reach $far." else if (beat == 1) (if (near == 0) "Folded 'shut', they leave no hole." else "Folded 'shut', they leave a hole of $near.")
        else if (fits) "Yes! Straight, they 'add up'. Folded, one takes from the other." else if (near == q.lo) "The hole is right. But they reach $far, and the ring ends at '${q.hi}'." else if (far == q.hi) "They do reach $far. But the hole should be '${q.lo}'" + (if (near == 0) ", and they leave none." else ", not $near.") else "They reach $far, not '${q.hi}'. Their hole is $near, not '${q.lo}'."
    Place(say, Hue.kitchen, high = pad(1), pad = { if (shown && fits) { val l = max(bar[0], bar[1]); val s = min(bar[0], bar[1]); Bar { Sum("$l + $s = $far"); Sum("$l − $s = $near") }; Go("Go on", onClick = onDone) } else if (shown) Go("Change the bars") { misses++; built = false }
        else Go("Build it", !built && moved[0] && moved[1]) { built = true; if (!told) { told = true; stage.answered(q, Bars.both(bar[0], bar[1]), stage = 3) } } }) {
        Wiped(q, bar, g, built, live = misses > 0) { i, v -> if (!built && v != bar[i]) { bar[i] = v; moved[i] = true; sounds.note(300.0 + 14 * v, 40, 0.08f) } } } }

@Composable private fun BoxWithConstraintsScope.Wiped(q: Bars, bar: List<Int>, g: State<Float>, built: Boolean, live: Boolean, set: (Int, Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val geo = rememberGeo(); val top = q.hi + 3
    val table = remember(w, h) { Rect(0f, 0f, w, h - 156 * d) }; val o = table.center; val k = (min(table.width, table.height) / 2 - 12 * d) / q.hi; val flour = remember(w, h) { Flour(w.toInt(), max(1f, table.height).toInt()).also { it.clean(ringPath(o, q.lo * k, q.hi * k)) } }; val strip = remember(w, h) { Strip(Rect(12 * d, h - 50 * d, w - 12 * d, h - 14 * d), top, d) }
    var held by remember { mutableIntStateOf(-1) }; fun lane(i: Int) = h - (if (i == 0) 128 else 84) * d
    fun long(x: Float) = strip.value(x).roundToInt().coerceIn(1, top - 1)
    Canvas(Modifier.fillMaxSize().testTag("wiped").semantics { contentDescription = "A ring wiped clean in the flour. It starts ${q.lo} steps out from a bolt and ends ${q.hi} steps out. Below are two bars, ${bar[0]} and ${bar[1]} long." }.finger(
        onDown = { p -> if (built || p.y < table.bottom + 4 * d || p.y > strip.r.top - 2 * d) false else { held = if (abs(p.y - lane(0)) <= abs(p.y - lane(1))) 0 else 1; set(held, long(p.x)); true } }, onMove = { p, _ -> if (held >= 0) set(held, long(p.x)) }, onUp = { _, _ -> held = -1 })) { val u = density; val t = g.value
        planks(table, u); clipRect(table.left, table.top, table.right, table.bottom) { drawImage(flour.image, Offset.Zero); val far = bar[0] + bar[1]; val near = abs(bar[0] - bar[1])
            if (live && !built || built && t > 0.26f) ghost(o, far * k, far == q.hi, u); if (near > 0 && (live && !built || built && t > 0.76f)) ghost(o, near * k, near == q.lo, u)
            if (built) { val a = bar[0].toDouble(); val b = bar[1].toDouble(); val mid = (far + near) / 2.0; val r = if (t < 0.5f) mid + (far - mid) * part(t, 0f, 0.26f) else far + (near - far) * part(t, 0.5f, 0.76f).toDouble(); val th = 35 + 290.0 * t; val e = elbowOf(r, th, a, b, 1); val hand = P.polar(r, th); arm(o, Offset(o.x + (e.x * k).toFloat(), o.y - (e.y * k).toFloat()), Offset(o.x + (hand.x * k).toFloat(), o.y - (hand.y * k).toFloat()), u) }
            else { drawCircle(Color(0xFF39454B), 13 * u, o); drawCircle(Hue.steelDeep, 8 * u, o); drawCircle(Hue.steel, 6 * u, o); drawCircle(Hue.steelDeep, 2.2f * u, o) } }
        for (i in 0..1) { val a = Offset(strip.x(0.0), lane(i)); val b = Offset(strip.x(bar[i].toDouble()), lane(i)); drawLine(Hue.pale.copy(alpha = 0.35f), a, Offset(strip.x(top.toDouble()), lane(i)), 1.6f * u, StrokeCap.Round, dots(2 * u, 6 * u)); stick(a, b, if (i == 0) Woods.cream else Woods.tomato, 15 * u, u, holes = false); if (!built) grip(b, u, if (i == 0) Hue.brassDeep else Hue.tomatoDeep, held == i); stamp(geo, "${bar[i]}", if ((b - a).getDistance() > 70 * u) a + (b - a) * 0.5f else b + Offset(33 * u, 0f), u) }
        strip(strip, geo, u); band(strip, q.lo.toDouble(), q.hi.toDouble(), u) }
    if (!built) for (i in 0..1) { val name = if (i == 0) "First bar" else "Second bar"; QuietSpot("$name one longer", Offset(strip.x(bar[i].toDouble()), lane(i)), 44.dp) { set(i, min(top - 1, bar[i] + 1)) }; if (bar[i] > 3) QuietSpot("$name one shorter", Offset(strip.x(0.0), lane(i)), 44.dp) { set(i, bar[i] - 1) } } }
/** How far these bars would reach, or how big a hole they would leave. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.ghost(o: Offset, r: Float, fits: Boolean, u: Float) = drawCircle(if (fits) Hue.brass else Hue.tomato, r, o, style = Stroke((if (fits) 3.4f else 2.6f) * u, cap = StrokeCap.Round, pathEffect = dots(6 * u, 7 * u)))
