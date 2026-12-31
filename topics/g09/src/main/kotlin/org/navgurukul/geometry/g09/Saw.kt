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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// The longest stick is too long for the other two. Cut off as little as you can, so that they close: the first task for someone who comes back to "Lay two on the longest".

@Composable internal fun CutIt(stage: Stage, q: Cut, onDone: () -> Unit) { val sounds = LocalSounds.current
    /** Where the saw stands, in steps from the left end. */
    var at by remember { mutableIntStateOf(q.from) }; var cut by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; val g = rememberRun(cut, stage.still, 3200, cut); val shown by remember(cut) { derivedStateOf { g.value >= 1f } }; LaunchedEffect(Unit) { stage.asked() }
    val t = listOf(at, q.a, q.b); val over = spare(at, q.a, q.b); val best = at == q.best; LaunchedEffect(cut && shown) { if (cut && shown) { if (best) sounds.good() else sounds.thud() } }
    val say = if (!cut) (if (told) "Here is the ${q.from} again. Cut off as 'little' as you can." else "Cut the long stick so that all three 'close'. Waste as 'little' as you can.") else if (!shown) "${q.a} and ${q.b}, on a stick of $at…"
        else if (best) "They close, and 'nothing' longer would do: ${q.best + 1} would lie flat." else if (over > 0) "They close. But a longer piece would close 'too', with less waste." else if (at < max(q.a, q.b)) "Too much is gone. Now $at and ${min(q.a, q.b)} don't 'beat' the ${max(q.a, q.b)}." else if (over == 0) "${q.a} and ${q.b} make 'exactly' $at, so they lie flat. There is no inside." else "Still too long. Laid along the $at, they are '${-over}' short."
    Place(say, Hue.floor, light = true, high = pad(1), pad = { if (cut && shown) { Sum(check(t), true); if (best) Go("Go on", onClick = onDone) else Go("Cut again") { cut = false; at = q.from } } else Go("Saw here", !cut && at < q.from) { cut = true; sounds.note(170.0, 160, 0.2f); if (!told) { told = true; stage.answered(q, "$at", stage = 3) } } }) {
        Plank(q, at, cut, g) { v -> if (!cut && v != at) { at = v; sounds.note(240.0 + 9 * v, 24, 0.07f) } } } }

@Composable private fun BoxWithConstraintsScope.Plank(q: Cut, at: Int, cut: Boolean, g: State<Float>, set: (Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val geo = rememberGeo(); val k = min((w - 64 * d) / q.from, 26 * d); val o = Offset((w - k * q.from) / 2, h * 0.30f); fun x(v: Float) = o.x + v * k
    fun value(p: Offset) = ((p.x - o.x) / k).roundToInt().coerceIn(1, q.from)
    val a = q.a * k; val b = q.b * k; val lies = remember(w, h) { listOf(Lie(Offset(w * 0.40f, h * 0.60f), -7.0), Lie(Offset(w * 0.58f, h * 0.78f), 5.0)) }; val t = remember(at) { listOf(at.toDouble(), q.a.toDouble(), q.b.toDouble()) }; val seat = remember(at, w, h) { Seat(t, Rect(0f, 0f, w, h), d, 3.0, k / d) }; val seats = remember(seat) { seat.lies() }
    Canvas(Modifier.fillMaxSize().testTag("saw").semantics { contentDescription = "A long stick of ${q.from}, and two sticks of ${q.a} and ${q.b}. " + if (at < q.from) "The saw stands at $at." else "The saw waits at its right end." }.finger(onDown = { p -> if (cut || p.y > o.y + 78 * d) false else { set(value(p)); true } }, onMove = { p, _ -> set(value(p)) })) { val u = density; val f = g.value; val go = part(f, 0.10f, 0.26f)
        if (!cut || f < 0.26f) { val l = Lie(Offset((o.x + x(at.toFloat())) / 2, o.y), 0.0); val long = if (cut) l.to(seats[0], go) else l; stick(long.a(at * k), long.b(at * k), Woods.teal, 19 * u, u)
            // What would be cut off falls away.
            if (at < q.from) { val drop = Offset(26 * u * part(f, 0f, 0.2f), h * 0.5f * f * f * 9); val fade = (1 - f * 5).coerceIn(0f, 1f); if (fade > 0f) { stick(Offset(x(at.toFloat()), o.y) + drop, Offset(x(q.from.toFloat()), o.y) + drop, Woods.cream, 19 * u, u, fade * 0.8f); if (q.from - at >= 2) stamp(geo, "${q.from - at}", Offset(x((at + q.from) / 2f), o.y) + drop, u, ground = Color.Transparent) } }
            stamp(geo, "$at", long.mid, u); for (i in 0..1) { val s = if (cut) lies[i].to(seats[i + 1], go) else lies[i]; val n = if (i == 0) a else b; stick(s.a(n), s.b(n), if (i == 0) Woods.brass else Woods.tomato, 14 * u, u); stamp(geo, "${if (i == 0) q.a else q.b}", s.mid, u) }
            for (i in 0..q.from) drawLine(Hue.chalk.copy(alpha = if (i % 5 == 0) 0.9f else 0.55f), Offset(x(i.toFloat()), o.y + 17 * u), Offset(x(i.toFloat()), o.y + (if (i % 5 == 0) 27 else 23) * u), 1.6f * u); if (f < 0.12f) saw(Offset(x(at.toFloat()), o.y + (if (cut) kotlin.math.sin(f * 160) * 7 * u else 0f)), u) }
        else laying(geo, seat, (f - 0.26f) / 0.74f, u, light = true) }
    if (!cut) { QuietSpot("The saw, move it left", Offset(x(at.toFloat()), o.y - 34 * d), 44.dp) { set(maxOf(1, at - 1)) }; if (at < q.from) QuietSpot("The saw, move it right", Offset(x(at.toFloat()), o.y + 30 * d), 44.dp) { set(at + 1) } } }
private val BLADE = androidx.compose.ui.graphics.Path().apply { moveTo(-4f, -30f); lineTo(-4f, 26f); for (i in 0..7) { lineTo(4f, 23f - 7 * i); lineTo(0f, 19f - 7 * i) }; lineTo(0f, -30f); close() }
/** A small saw standing across the stick, its teeth on the line of the cut. */
private fun DrawScope.saw(p: Offset, u: Float) = drawContext.canvas.run { save(); translate(p.x, p.y); scale(u, u); drawLine(Color(0x66FFE08A), Offset(0f, -36f), Offset(0f, 34f), 1.4f, pathEffect = dots(4f, 4f)); drawPath(BLADE, Color(0xFFD5DDE0)); drawPath(BLADE, Hue.steelDeep, style = Stroke(1.2f, join = StrokeJoin.Round)); drawLine(Hue.brassDeep, Offset(-2f, -48f), Offset(-2f, -30f), 13f, StrokeCap.Round); drawLine(Hue.brass, Offset(-2f, -48f), Offset(-2f, -32f), 9f, StrokeCap.Round); restore() }
