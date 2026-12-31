package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.min
import kotlin.math.sin

private val DUSK = Brush.verticalGradient(listOf(Color(0xFF5B3F7A), Color(0xFF241A38)))
private val KITE = listOf(Offset(-17f, -27f), Offset(-6f, -39f), Offset(18f, -25f), Offset(-7.44f, -13.83f))
private val DROPS = listOf(Offset(-2f, 3f), Offset(0.3f, 5f), Offset(2.2f, 2f))
/** A top on three legs under a studio lamp. Two reach their stones. The third ends in a drip of paint, a little above the floor. */
@Composable internal fun Poster37(modifier: Modifier) { val time by rememberFrames(!LocalStill.current, rememberAwake()); val lamp = remember { Path() }; val kite = remember { Path() }
    Canvas(modifier) { val u = min(size.width, size.height) / 100f; val c = Offset(size.width / 2, size.height / 2); val top = -c.y / u; val sway = sin(time * 1.1f) * 5f * (36f / (-24f - top)).coerceAtMost(1f)
        fun at(x: Float, y: Float) = c + Offset(x * u, y * u)
        drawRect(DUSK); drawRect(Color(0xFF6A4A38), Offset(0f, at(0f, 33f).y), Size(size.width, size.height)); drawRect(Color(0xFF8A6248), Offset(0f, at(0f, 33f).y), Size(size.width, 1.4f * u))
        lamp.rewind(); lamp.moveTo(at(-7f, top).x, 0f); lamp.lineTo(at(7f, top).x, 0f); lamp.lineTo(at(42f, 33f).x, at(0f, 33f).y); lamp.lineTo(at(-42f, 33f).x, at(0f, 33f).y); lamp.close(); drawPath(lamp, Color(0x2EFFE9A8))
        // The kite on its canvas.
        drawRoundRect(Color(0xFFCBE9F3), at(-24f, -43f), Size(48 * u, 33 * u), CornerRadius(2 * u)); drawRoundRect(Color(0xFFA9723A), at(-24f, -43f), Size(48 * u, 33 * u), CornerRadius(2 * u), style = androidx.compose.ui.graphics.drawscope.Stroke(2 * u))
        fun tip(i: Int) = at(KITE[i].x, KITE[i].y)
        kite.rewind(); for (i in 0..3) tip(i).let { if (i == 0) kite.moveTo(it.x, it.y) else kite.lineTo(it.x, it.y) }; kite.close(); drawPath(kite, Color(0x99B79CE8)); for (i in 0..3) drawLine(Hue.ink, tip(i), tip((i + 1) % 4), 1.5f * u, StrokeCap.Round); drawLine(Hue.ink, tip(0), tip(2), 1.5f * u, StrokeCap.Round)
        leg(at(-24f, 30f), at(-20f, 0f), u); leg(at(3f, 30f), at(1f, 0f), u)
        // The painted one: flat, and it stops short.
        drawLine(Color(0xFFD98B5A), at(23f, 24f), at(21f, 0f), 6.4f * u); drawLine(Color(0xFFF3C79B), at(22.8f, 22f), at(21.1f, 1f), 3 * u); for ((x, l) in DROPS) drawLine(Color(0xFFD98B5A), at(23f + x, 23f), at(23f + x, 24f + l), 1.6f * u, StrokeCap.Round)
        block(at(-34f, 28f), u); block(at(-7f, 28f), u)
        rotate(sway * 0.16f, at(-10f, 0f)) { drawRoundRect(Color(0x55000000), at(-32f, -4f), Size(64 * u, 8 * u), CornerRadius(1.5f * u)); drawRoundRect(Hue.wood, at(-32f, -5f), Size(64 * u, 8 * u), CornerRadius(1.5f * u)); drawLine(Hue.woodLit, at(-31f, -4f), at(31f, -4f), 1.2f * u); drawLine(Hue.woodDark, at(-31f, 2.3f), at(31f, 2.3f), 1.2f * u); drawLine(Hue.grain, at(-26f, -1.2f), at(20f, -1.2f), 0.8f * u) }
        // The sack that will find out.
        rotate(sway, at(33f, top)) { drawLine(Color(0xFFD0A66A), at(33f, top), at(33f, -24f), 0.9f * u); drawCircle(Hue.sackDark, 7.4f * u, at(33f, -17f)); drawCircle(Hue.sack, 6.6f * u, at(32.6f, -17.4f)); drawLine(Hue.red, at(29.5f, -23.4f), at(36.5f, -23.4f), 1.8f * u, StrokeCap.Round) } } }
private fun DrawScope.leg(a: Offset, b: Offset, u: Float) { drawLine(Hue.woodDark, a, b, 6 * u); drawLine(Hue.wood, a - Offset(0.7f * u, 0f), b - Offset(0.7f * u, 0f), 4.2f * u); drawLine(Hue.woodLit, a - Offset(1.8f * u, 0f), b - Offset(1.8f * u, 0f), 0.9f * u) }
private fun DrawScope.block(at: Offset, u: Float) { drawRoundRect(Hue.slateDark, at + Offset(0f, 1.6f * u), Size(20 * u, 9 * u), CornerRadius(1.8f * u)); drawRoundRect(Hue.slate, at, Size(20 * u, 9 * u), CornerRadius(1.8f * u)); drawLine(Hue.slateLit, at + Offset(1.5f * u, 1.1f * u), at + Offset(18.5f * u, 1.1f * u), 1.1f * u, StrokeCap.Round) }
