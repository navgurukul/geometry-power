package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.max

// Ella's triangle lies under a cloth. She says only how its corners go, and the learner puts its sides in order unseen: the first task for someone who comes back to "Draw it. I won't look."

@Composable internal fun Covered(stage: Stage, q: Widest, onDone: () -> Unit) { val sounds = LocalSounds.current; var picked by remember { mutableStateOf(emptyList<Int>()) }; var said by remember { mutableStateOf<String?>(null) }; val k by rememberRun(said, stage.still, 2400, said != null); val fig = remember { stage.sit(q.ps) }; LaunchedEffect(Unit) { stage.asked() }
    val order = remember { q.v.indices.sortedByDescending { q.v[it] } }; val right = said == q.answer; val turns = order.joinToString(" > ") { "∠${q.n[it]}" }; val names = order.joinToString(" > ") { q.called(it) }
    fun pick(i: Int) { if (said != null || i in picked) return; val now = picked + i; picked = if (now.size == 2) now + (0..2).first { it !in now } else now; sounds.note(420.0 - 60 * now.size, 60, 0.12f) }
    fun lift() { val t = picked.joinToString(" ") { q.called(it) }; said = t; if (t == q.answer) sounds.good() else sounds.thud(); stage.answered(q, t, guess = 1 / 6.0, stage = 3) }
    val say = if (said == null) "Ella's triangle is 'covered'. Put its sides in order, longest first." else if (right) "Right, unseen! The wider the corner, the longer the side 'opposite' it." else if (picked[0] == order[0]) "${q.called(order[0])} is longest, as you said. Then comes '${q.called(order[1])}', which faces ${q.n[order[1]]}." else "${q.called(order[0])} faces ${q.n[order[0]]}, the widest corner. So ${q.called(order[0])} is the 'longest'."
    Place(say, Hue.desk, high = pad(rows = 1), pad = { if (said != null) { Sum(names); Go("Now you draw", onClick = onDone) } else { Bar { for (i in 0..2) Tab(q.called(i), enabled = i !in picked, wide = 74.dp, says = "Side ${q.called(i).toList().joinToString(" ")}") { pick(i) } }; Bar { if (picked.isNotEmpty()) Tab("Start again") { picked = emptyList() }; Go("Lift the cover", picked.size == 3) { lift() } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val paper = Rect(14 * d, 6 * d, w - 14 * d, h - 72 * d); val set = rememberGeo(); val o = remember(w, h) { val p = plotIn(fig, paper, 44 * d); fig.map(p::at) }; val away = remember(w, h) { Offset(0f, -paper.height * 1.1f) }
        Canvas(Modifier.fillMaxSize().testTag("covered").semantics { contentDescription = if (said == null) "A triangle ${q.n} under a cloth. Its corners from widest to narrowest: ${order.joinToString(", ") { "${q.n[it]}" }}." + (if (picked.isEmpty()) "" else " You put ${picked.joinToString(", ") { q.called(it) }}.") else "Triangle ${q.n}. Its sides from longest to shortest: ${order.joinToString(", ") { q.called(it) }}." }) { val u = density
            drawRoundRect(Color.Black.copy(alpha = 0.10f), paper.topLeft + Offset(2 * u, 4 * u), paper.size, CornerRadius(14 * u)); drawRoundRect(Color(0xFFFFFCF3), paper.topLeft, paper.size, CornerRadius(14 * u)); val up = part(k, 0.02f, 0.34f)
            clipRect(paper.left, 0f, paper.right, paper.bottom) { if (said != null) { val mid = (o[0] + o[1] + o[2]) / 3f; drawPath(pathOf(o), Color(0x22F2B432)); for (n in 0..2) { val i = order[n]; val on = part(k, 0.36f + 0.18f * n, 0.52f + 0.18f * n); arcAt(o, i, u, Hue.brass.copy(alpha = 0.55f * on), 22f + 8 * (2 - n)) }; drawPath(pathOf(o), Ella.purpleDark, style = Stroke(5 * u, join = StrokeJoin.Round, cap = StrokeCap.Round))
                    for (n in 0..2) { val i = order[n]; val on = part(k, 0.36f + 0.18f * n, 0.52f + 0.18f * n); val a = o[(i + 1) % 3]; val b = o[(i + 2) % 3]; val m = (a + b) / 2f; if (on > 0f) drawLine(Woods.three[n].body, m + (a - m) * on, m + (b - m) * on, 6 * u, StrokeCap.Round) }; if (k > 0.4f) thread(o[order[0]], o[(order[0] + 1) % 3], o[(order[0] + 2) % 3], u, k = part(k, 0.4f, 0.55f))
                    for (i in 0..2) { val out = unit(o[i] - mid); drawCircle(Ella.purpleDark, 5 * u, o[i]); stamp(set, "${q.n[i]}", o[i] + out * (20 * u), u, ground = Color.Transparent, size = 19f) } }
                if (up < 1f) cloth(Rect(paper.topLeft + away * up, paper.size), u) { val r = Rect(paper.topLeft + away * up, paper.size); val row = r.height / 4; val most = r.width - 70 * u; for (n in 0..2) { val y = r.top + row * (n + 1); val long = most * (1f - 0.24f * n); val a = Offset(r.center.x - long / 2, y); val b = Offset(r.center.x + long / 2, y); val i = picked.getOrNull(n); if (i == null) drawLine(Color.White.copy(alpha = 0.55f), a, b, 2.4f * u, StrokeCap.Round, dots(7 * u, 7 * u)) else { stick(a, b, Woods.three[n], 16 * u, u); stamp(set, q.called(i), Offset(r.center.x, y), u) }; if (n != 1) stamp(set, if (n == 0) "longest" else "shortest", Offset(r.center.x, y - 23 * u), u, Color.White, Color.Transparent, 14f) } } } }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(66.dp)) { Ella(Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(92.dp, 50.dp), if (said == null) EllaMood.THINKING else if (right) EllaMood.CHEER else EllaMood.HAPPY); Box(Modifier.align(Alignment.CenterStart).padding(start = 118.dp)) { Sum(turns) } } } }
/** A folded cloth lying over [r], and what is pinned to it. */
private inline fun DrawScope.cloth(r: Rect, u: Float, on: () -> Unit) { drawRoundRect(Color(0xFF6B4596), r.topLeft, r.size, CornerRadius(14 * u)); var x = r.left + 26 * u; while (x < r.right - 8 * u) { drawLine(Color(0x33FFFFFF), Offset(x, r.top + 5 * u), Offset(x + 6 * u, r.bottom - 5 * u), 7 * u, StrokeCap.Round); x += 52 * u }; drawRoundRect(Color(0x55F2B432), r.topLeft + Offset(7 * u, 7 * u), Size(max(1f, r.width - 14 * u), max(1f, r.height - 14 * u)), CornerRadius(9 * u), style = Stroke(2 * u, pathEffect = dots(6 * u, 5 * u))); on() }
