package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A palace window in which one opening, never changed, draws a flower of six: seven swings, each pinned on the crossing before. */
@Composable internal fun Flower(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time by rememberFrames(on = !still, awake = awake); val wall = remember { Brush.verticalGradient(listOf(Hue.wallTop, Hue.wallLow)) }
    Canvas(modifier.wakes(awake)) { drawRect(wall); val h = size.height * 0.94f; val w = min(size.width * 0.78f, h / 1.24f); val r = Rect(Offset((size.width - w) / 2, (size.height - min(h, w * 1.24f)) / 2), Size(w, min(h, w * 1.24f))); val d = min(w / 130f, density * 1.6f)
        drawPath(arch(Rect(r.left + 3 * d, r.top + 4 * d, r.right + 3 * d, r.bottom + 4 * d)), Color.Black.copy(alpha = 0.2f)); drawPath(arch(r), Hue.marble); val i = Rect(r.left + 7 * d, r.top + 11 * d, r.right - 7 * d, r.bottom - 7 * d); val hole = arch(i); drawPath(hole, Color(0xFF3A2F5C))
        val c = Offset(i.center.x, i.center.y + i.height * 0.07f); val o = i.width * 0.235f; val t = if (still) 99f else 1.2f + time * 0.55f; val done = t.coerceAtMost(7f)
        clipPath(hole) { drawCircle(Brush.radialGradient(listOf(Hue.glow.copy(alpha = 0.9f), Color.Transparent), c, i.width * 0.72f), i.width * 0.72f, c)
            for (k in 0..6) { val g = (done - k).coerceIn(0f, 1f); if (g <= 0f) break; val a = -PI / 2 + (k - 1) * PI / 3; val p = if (k == 0) c else c + Offset((cos(a) * o).toFloat(), (sin(a) * o).toFloat()); drawArc(if (k == 0) Hue.cream else Color(0xFFFFF0C8), -90f + (k - 1) * 60f + 180f, 360f * g, false, p - Offset(o, o), Size(2 * o, 2 * o), style = Stroke(2.6f * d, cap = StrokeCap.Round)); drawCircle(Hue.shutterDark, 2.6f * d, p) } }
        val k = done.toInt().coerceAtMost(6); val a = -PI / 2 + (k - 1) * PI / 3; val pin = if (k == 0) c else c + Offset((cos(a) * o).toFloat(), (sin(a) * o).toFloat()); val g = (done - k).coerceIn(0f, 1f); val b = (-90.0 + (k - 1) * 60 + 180 + 360 * g) * PI / 180; val tip = pin + Offset((cos(b) * o).toFloat(), (sin(b) * o).toFloat()); if (done < 7f) compass(pin, tip, true, grip = false, pencil = Hue.one) } }
