package org.navgurukul.geometry.g31

import android.graphics.Paint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.line
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.rememberAwake
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Way in 5. You draw every place that obeys a rule; then rice falls, and the grains that obey it shine.

private val INK = Color(0xFF8FF0D2); private val LOST = Color(0xFFFF8FB4)
/** Grains lying where they fell. Those that obey the rule shine. */
internal class Grains(rng: Random, rule: Rule, n: Int = 2600) { private val at = List(n) { P(rng.nextDouble(-7.0, 7.0), rng.nextDouble(-9.5, 9.5)) }; private val lean = FloatArray(n) { rng.nextFloat() * 3.14f }; private val fits = BooleanArray(n) { rule.far(at[it]) < 0.2 }; private val dull = FloatArray(4 * n); private val gold = FloatArray(4 * n); private val pen = Paint().apply { isAntiAlias = true; strokeCap = Paint.Cap.ROUND }
    fun draw(scope: DrawScope, plot: Plot, k: Float) = with(scope) { var a = 0; var b = 0; val h = 2.7.dp.toPx(); for (i in at.indices) { val t = k * 1.6f - i / at.size.toFloat() * 0.6f; if (t <= 0f) continue; val up = (1 - t).coerceAtLeast(0f) * 70.dp.toPx(); val o = plot.at(at[i]); val x = cos(lean[i]) * h; val y = sin(lean[i]) * h; val into = if (fits[i]) gold else dull; var j = if (fits[i]) b else a; into[j++] = o.x - x; into[j++] = o.y - y - up; into[j++] = o.x + x; into[j++] = o.y + y - up; if (fits[i]) b = j else a = j }
        drawIntoCanvas { c -> pen.strokeWidth = 2.dp.toPx(); pen.color = Color(0xFFBFC9E8).copy(alpha = 0.40f).toArgb(); c.nativeCanvas.drawLines(dull, 0, a, pen); pen.strokeWidth = 7.dp.toPx(); pen.color = GOLD.copy(alpha = 0.20f * k).toArgb(); c.nativeCanvas.drawLines(gold, 0, b, pen); pen.strokeWidth = 3.dp.toPx(); pen.color = Color(0xFFFFE58A).toArgb(); c.nativeCanvas.drawLines(gold, 0, b, pen) } } }

private fun DrawScope.weave() { val g = 9.dp.toPx(); var y = 0f; while (y < size.height) { drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += g }; val r = 6.dp.toPx(); for (e in listOf(size.width * 0.02f, size.width * 0.98f)) drawLine(Color(0xFFFFD75E).copy(alpha = 0.35f), Offset(e, 0f), Offset(e, size.height), r / 3) }

@Composable internal fun AllAndOnly(stage: Stage) { val roads = stage.depth >= 3; val turned = remember { posed(stage, if (roads) listOf(P(5, 0), P.O, P.polar(5.0, 64.0)) else listOf(P(-2.4, 0.0), P(2.4, 0.0)), closed = false) }
    val pts = remember { if (roads) listOf(P(5, 0), P.O, P.polar(5.0, 64.0)).map(turned.f).let { q -> q.map { it - q[1] } } else listOf(P(-2.4, 0.0), P(2.4, 0.0)).map(turned.f) }; val a = pts[0]; val b = pts[1]
    val rule = remember { if (roads) betweenRoads(P.O, pts[0], pts[2], 5.6) else aroundStick(a, b, 2.0) }; val rice = remember { Grains(Random(stage.rng.nextInt()), rule) }; val sketch = rememberSketch(); var tray by remember { mutableStateOf(false) }; var laid by remember { mutableStateOf(setOf<Int>()) }
    var step by remember { mutableIntStateOf(0) } // draw, rice, all found, one more
    var tries by remember { mutableIntStateOf(0) }; val fall = rememberRun(if (step >= 1) tries else null, stage.still, 1700); var seen by remember { mutableStateOf<Compared?>(null) }; var ink by remember { mutableStateOf(listOf<P>()) }; val sound = LocalSounds.current; val awake = rememberAwake(); var strokes by remember { mutableIntStateOf(0) }; val by = remember { stage.slack(Sense.LENGTH, 2.0).coerceIn(0.42, 0.62) }
    val any = if (tray) laid.isNotEmpty() else strokes > 0 && sketch.strokes.isNotEmpty()
    fun drop() { ink = if (tray) laid.flatMap { even(rule.pieces[it].ps, 0.2) } else sketch.strokes.flatMap { even(it, 0.2) }; val c = compared(rule.truth, ink, if (tray) 0.1 else by, rule.far); if (tries == 0 && !roads && !tray && ink.size > 12) stage.estimated(Sense.LENGTH, ink.map { gapToPiece(it, a, b) }.average().coerceAtLeast(0.05), 2.0); seen = c; tries++; step = 1 }
    LaunchedEffect(step, fall.value >= 1f) { if (step == 1 && fall.value >= 1f && seen?.good == true) { step = 2; sound.good() } }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, if (roads) "how-many" else "tick-all", stage.world, if (roads) 0.45 else 0.35) }) { stage.done(if (roads) Keepsake("Fair to two crossing roads: two lines that halve the corners. They cross square-on.", "half of 180° is 90°", "The rice shone along two lines, one in each pair of corners.") else Keepsake("A rule for places gives a whole line of them: all that fit, and only those that fit.", "2 cm from the stick", "Two straight lines and two round ends. The rice shone nowhere else.")) }; return }
    val c = seen; val rest = step == 1 && fall.value >= 1f
    Place(Airs.cloth, when (step) { 0 -> if (roads) "Draw 'every' place that is as far from this road as from that one." else "Draw 'every' place that is 2 cm from this stick."; 1 -> if (!rest || c == null) "Rice falls. The grains that fit the rule 'shine'." else if (c.lost >= 0.08) "Some grains shine where you drew nothing: 'missed' places." else "Some of your line has no shine: 'too much'."; else -> if (roads) "Two roads that cross need 'two' lines. They cross square-on." else "Two straight lines and two 'round' ends: every place, and no other." },
        when (step) { 0 -> if (tray) "Tap every piece that belongs." else if (tries > 0) "Your line is still there. Add to it." else if (roads) "Test a place: how far to each road?" else "Use your finger. The small bar is 2 cm long."; 1 -> if (rest && c != null && c.lost >= 0.08 && c.over >= 0.12) "And some of your line has no shine." else ""; else -> if (roads) "The two corners make 180°, half of that '90°'." else "Round an end, 2 cm away is half a 'ring'." },
        pad = { when (step) { 0 -> { Reach { Pick(if (tray) "Draw it myself" else "Lay pieces instead") { tray = !tray }; if (tray) rule.pieces.forEachIndexed { i, p -> Pick(p.name, on = i in laid) { laid = if (i in laid) laid - i else laid + i } } }; Go("Drop the rice", any) { drop() } }; 1 -> Go("Mend my line", rest) { step = 0 }; else -> Go("Now you") { step = 3 } } }, back = { weave() }, high = 128) {
        SketchPad({ strokes++ }, Modifier.fillMaxSize().clipToBounds(), sketch, view = VIEW, tidy = false, color = if (tray) Color.Transparent else INK, width = 5.dp, says = if (roads) "Cloth with two roads" else "Cloth with a stick", enabled = step == 0 && !tray, under = { plot ->
            if (step >= 1) rice.draw(this, plot, fall.value)
            if (roads) for (e in listOf(pts[0], pts[2])) { line(plot, P.O, e, Color(0xFF0E1838), 19.dp); line(plot, P.O, e, Color(0xFF8C97B8), 15.dp); line(plot, P.O, e, Color(0xFFF4F6FF), 1.5.dp, dash = true) } else { val s = plot.at(a); val e = plot.at(b); drawLine(Color(0x55000000), s + Offset(5f, 7f), e + Offset(5f, 7f), 11.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFF7A4A21), s, e, 10.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFD39A5A), s, e, 6.dp.toPx(), StrokeCap.Round)
                if (step == 0) { val r = plot.at(P(-5.4, -5.6)); val w = plot.px(2.0); drawLine(CREAM, r, r + Offset(w, 0f), 3.dp.toPx()); for (x in listOf(0f, w)) drawLine(CREAM, r + Offset(x, -5.dp.toPx()), r + Offset(x, 5.dp.toPx()), 3.dp.toPx()) } }
            if (tray) for ((i, p) in rule.pieces.withIndex()) if (i in laid) path(plot, p.ps, INK, 5.dp) else if (step == 0) path(plot, p.ps, Color.White.copy(alpha = 0.42f), 2.dp, dash = true)
        }, over = { plot -> if (step == 1 && rest && c != null) { for ((i, t) in rule.truth.withIndex()) if (c.missed[i]) drawCircle(LOST, 3.4.dp.toPx(), plot.at(t)); for ((i, t) in ink.withIndex()) if (c.extra[i]) { val o = plot.at(t); drawCircle(Color(0xFF172650), 4.dp.toPx(), o); drawCircle(Color(0xFFFF6B5E), 2.6.dp.toPx(), o) } }
            if (step == 2) { if (roads) { val s = (pts[0].unit + pts[2].unit).unit; line(plot, P.O, s, GOLD, 4.dp); line(plot, P.O, s.left, GOLD, 4.dp); corner(plot, s * 5.0, P.O, s.left * 5.0, GOLD, fill = false, size = 24.dp) } else { for (p in rule.pieces) if (p.right) path(plot, p.ps, GOLD, 4.dp); for (e in listOf(a to 40.0, b to -40.0)) { val u = (e.first - (if (e.first == a) b else a)).unit; side(plot, e.first, e.first + P.polar(2.0, u.dir + e.second), CREAM, 2.dp, dash = true) } } } })
        if (tray && step == 0) { val box = rememberPlot(VIEW, 0); rule.pieces.forEachIndexed { i, p -> val at = if (p.ps.size == 2) (if (roads) p.ps[0] + (p.ps[1] - p.ps[0]) * 0.82 else (p.ps[0] + p.ps[1]) / 2.0) else p.ps[p.ps.size / 2].let { m -> if (p.right) m else p.ps[1] }; QuietSpot("Piece ${p.name}", box.at(at)) { laid = if (i in laid) laid - i else laid + i } }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().testTag("tray").finger({ true }, onUp = { at, tapped -> if (tapped) { val q = box.back(at); val i = rule.pieces.indices.minBy { k -> even(rule.pieces[k].ps, 0.2).minOf { it far q } }; if (even(rule.pieces[i].ps, 0.2).minOf { it far q } < 1.0) laid = if (i in laid) laid - i else laid + i } })) } } }
private val VIEW = Span(P(-6, -6), P(6, 6))
