package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.fingerFor
import kotlin.math.min

// A question that is told in words only still gives the hand something to do: its lamps to set out, or a blank round thing to draw on.
// What is drawn here is the learner's own picture. Nothing says whether it is right, and nothing snaps to an answer.

private class Mark(val a: Offset, val b: Offset)

/** Lamps to set out, with rings pulled round them. [n] of them wait in a tray at the bottom. */
@Composable internal fun BoxWithConstraintsScope.Lamps(k: Kit27, n: Int) { val size = constraints.box(); val d = k.d; val low = size.height - 66 * d
    val at = remember(size) { mutableStateListOf<Offset>().apply { repeat(n) { add(waiting(it, n, size, d)) } } }; val rings = remember(size) { mutableStateListOf<Mark>() }; var now by remember { mutableStateOf<Mark?>(null) }; var held by remember { mutableIntStateOf(-1) }
    fun inside(p: Offset) = Offset(p.x.coerceIn(16 * d, size.width - 16 * d), p.y.coerceIn(20 * d, size.height - 24 * d))
    val left = at.count { it.y > low }
    Canvas(Modifier.fillMaxSize().testTag("sketch").semantics { contentDescription = "A field, and ${if (n == 1) "a loose lamp" else "$n loose lamps"} to set out" }.fingerFor(size, onDown = { p -> held = at.indices.minByOrNull { (at[it] - p).getDistance() }?.takeIf { near(at[it], p, 32 * d) } ?: -1; if (held < 0) now = Mark(p, p); true },
        onMove = { p, by -> if (held >= 0) at[held] = inside(at[held] + by) else now = now?.let { Mark(it.a, p) } },
        onUp = { p, tapped -> val m = now; now = null; val i = held; held = -1
            if (i >= 0) { if (at[i].y > low) at[i] = waiting(i, n, size, d) } else if (tapped) at.indexOfFirst { it.y > low }.let { if (it >= 0 && p.y < low) at[it] = inside(p) } else if (m != null && (m.b - m.a).getDistance() > 14 * d) { if (rings.size > 5) rings.removeAt(0); rings += m } })) {
        val r = CornerRadius(18 * d); drawRoundRect(Color(0x2E4E9A4A), Offset(10 * d, 4 * d), Size(size.width - 20 * d, low - 10 * d), r)
        drawRoundRect(Color(0xFFE6CFA2), Offset(10 * d, low), Size(size.width - 20 * d, 58 * d), r); drawRoundRect(Color(0xFFB98D4E), Offset(10 * d, low), Size(size.width - 20 * d, 58 * d), r, style = k.flat(1.5f))
        for (m in rings) ringOf(k, m, 1f); now?.let { ringOf(k, it, 0.7f) }
        val tip = if (left > 0) "Set out the lamps, if it helps" else if (rings.isEmpty() && now == null) "Now pull a ring from its middle" else ""; if (tip.isNotEmpty() && held < 0) tag(k, tip, Offset(size.width / 2, low - 28 * d), Hue.ink.copy(alpha = 0.75f), 15f, card = Color.Transparent)
        for (i in at.indices) lantern(k, at[i], i == held) }
    if (left < n || rings.isNotEmpty()) RubOut { if (rings.isNotEmpty()) rings.removeAt(rings.lastIndex) else at.indices.lastOrNull { at[it].y <= low }?.let { at[it] = waiting(it, n, size, d) } } }
private fun waiting(i: Int, n: Int, size: Size, d: Float) = Offset(size.width / 2 + (i - (n - 1) / 2f) * 62 * d, size.height - 35 * d)
private fun DrawScope.ringOf(k: Kit27, m: Mark, a: Float) { drawCircle(Hue.rim.copy(alpha = a), (m.b - m.a).getDistance(), m.a, style = k.pen(2.6f)); drawCircle(Hue.rim.copy(alpha = a), 3 * k.d, m.a) }
private fun DrawScope.lantern(k: Kit27, at: Offset, held: Boolean) { val d = k.d; drawCircle(Color(0xFFFFC53D).copy(alpha = if (held) 0.45f else 0.25f), (if (held) 24 else 19) * d, at); bow(at - Offset(0f, 9 * d), 5 * d, 0.0, 180.0, Hue.ink, k.pen(2f)); drawRoundRect(Hue.ink, at - Offset(8 * d, 10 * d), Size(16 * d, 20 * d), CornerRadius(4 * d)); drawRoundRect(Color(0xFFFFE9A8), at - Offset(5 * d, 6.5f * d), Size(10 * d, 13 * d), CornerRadius(3 * d)); drawCircle(Color(0xFFF0523A), 2.6f * d, at + Offset(0f, 1.5f * d)) }

/** Something round with its centre marked, blank but for that. A finger rules a straight line; its ends settle on the rim or the centre when they come near. */
@Composable internal fun BoxWithConstraintsScope.Blank(k: Kit27) { val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 16 * d; val lines = remember(size) { mutableStateListOf<Mark>() }; var now by remember { mutableStateOf<Mark?>(null) }
    fun settle(p: Offset): Offset { val v = p - c; val l = v.getDistance(); return if (l < 16 * d) c else if (l > r - 18 * d) c + v * (r / l) else p }
    Canvas(Modifier.fillMaxSize().testTag("sketch").semantics { contentDescription = "A blank round thing to draw on" }.fingerFor(size, onDown = { p -> now = settle(p).let { Mark(it, it) }; true }, onMove = { p, _ -> now = now?.let { Mark(it.a, settle(p)) } },
        onUp = { _, _ -> now?.let { m -> if ((m.b - m.a).getDistance() > 14 * d) { if (lines.size > 7) lines.removeAt(0); lines += m } }; now = null })) {
        drawCircle(Hue.body, r, c); drawCircle(Hue.rimLight.copy(alpha = 0.45f), r * 0.93f, c, style = k.flat(1.6f)); drawCircle(Hue.rim, r, c, style = k.flat(3f))
        for (m in lines) line(k, m, c); now?.let { line(k, it, c) }; drawCircle(Hue.goldDark, 5.5f * d, c); if (lines.isEmpty() && now == null) tag(k, "Draw on it, if it helps", c + Offset(0f, 34 * d), Hue.ink.copy(alpha = 0.75f), 15f, card = Color.Transparent) }
    if (lines.isNotEmpty()) RubOut { lines.removeAt(lines.lastIndex) } }
private fun DrawScope.line(k: Kit27, m: Mark, c: Offset) = drawLine(if (m.a == c || m.b == c) Hue.goldDark else Hue.thread, m.a, m.b, 3.4f * k.d, StrokeCap.Round)

@Composable private fun BoxWithConstraintsScope.RubOut(go: () -> Unit) = Box(Modifier.align(Alignment.TopEnd).padding(end = 8.dp)) { Pick("Undo", onClick = go) }
