package org.navgurukul.geometry.g07

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalRoomy
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One screen: words above, the work in the middle, hands below. The kit's room, but steady: two lines of words with a quiet line under them always have their place,
 * and so has the most the hands can need while a finger is at work ([hands]). What was once needed is kept. So the paper never slides away under the finger that moves it.
 */
@Composable
internal fun Table(task: String, under: String = "", ground: Color = Ella.bg, ink: Color = Ella.ink, glow: Color = Ella.purpleDark, hands: Dp = mainHigh(), pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize().background(ground)) { val dens = LocalDensity.current; val font = dens.fontScale; var said by remember { mutableIntStateOf(0) }; var held by remember { mutableIntStateOf(0) }
        val roomy = ((maxHeight.value - 170 * (font - 1) - 250) / 480).coerceIn(0.62f, 1f); val words = max((if (font > 1.15f && maxHeight > 660.dp) 98 else 76) * font, with(dens) { said.toDp().value })
        CompositionLocalProvider(LocalRoomy provides roomy, LocalWide provides maxWidth - 36.dp) { Column(Modifier.fillMaxSize()) {
            Spread(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Column(Modifier.fillMaxWidth().onSizeChanged { said = max(said, it.height) }.heightIn(min = words.dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                    if (task.isNotEmpty()) Say(task, style = sans(19.sp, ink, FontWeight.SemiBold), glow = glow)
                    if (under.isNotEmpty()) Say(under, style = sans(16.sp, ink.copy(alpha = 0.78f)), glow = glow) }
                content() }
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp).onSizeChanged { held = max(held, it.height) }.heightIn(min = maxOf(hands, with(dens) { held.toDp() })), Arrangement.spacedBy(10.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }

/** How high the hands are, with letters of this size: the main button; a quiet one; and both, or a row of keys and the main button. */
@Composable internal fun mainHigh() = (43 * LocalDensity.current.fontScale + 28).dp
@Composable internal fun quietHigh() = maxOf(52f, 22.5f * LocalDensity.current.fontScale + 26).dp
@Composable internal fun bothHigh() = mainHigh() + quietHigh() + 10.dp
/** A strip to pull, and the main button under it. */
@Composable internal fun stripHigh() = mainHigh() + 72.dp

private val LocalWide = compositionLocalOf { 324.dp }
/** For a scene right inside a [Table]: [dp] high, less where there is less room, and up to [most] times as high where some is left over. */
@Composable internal fun Modifier.tall(dp: Int, most: Float = 1.4f): Modifier { val h = (dp * LocalRoomy.current).dp; return layoutId(Grows(h, most)).height(h) }
/** For a scene right inside a [Table]: a square as wide as the screen, but never wider than [max]. Its height may grow up to [most] times. */
@Composable internal fun Modifier.square(max: Dp = 420.dp, most: Float = 1.25f): Modifier { val side = minOf(max, LocalWide.current) * (if (LocalRoomy.current < 0.9f) LocalRoomy.current + 0.1f else 1f); return width(side).layoutId(Grows(side, most)).height(side) }
private class Grows(val from: Dp, val most: Float)
/** A column that uses all its height: the words stay at the top, then the scenes grow, then the gaps open a little, and what is still left lies above and below the work. */
@Composable private fun Spread(modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { items, c -> val gap = 14.dp.roundToPx(); val free = c.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity); val n = items.size
    val grows = items.map { it.layoutId as? Grows }; val done = arrayOfNulls<Placeable>(n); var used = gap * (n - 1); var more = 0
    for (i in 0 until n) { val g = grows[i]; if (g == null) { done[i] = items[i].measure(free); used += done[i]!!.height } else { val h = g.from.roundToPx(); used += h; more += (h * (g.most - 1)).roundToInt() } }
    val share = if (more <= 0) 0f else ((c.minHeight - used) / more.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until n) grows[i]?.let { g -> val h = (g.from.roundToPx() * (1 + (g.most - 1) * share)).toInt(); done[i] = items[i].measure(free.copy(minHeight = h, maxHeight = h)) }
    val high = done.sumOf { it!!.height } + gap * (n - 1); val rest = (c.minHeight - high).coerceAtLeast(0); val wider = if (n < 2) 0 else min(10.dp.roundToPx(), rest / n); val first = if (n < 2) 0 else (rest - wider * (n - 1)) * 2 / 5
    layout(c.maxWidth, maxOf(high, c.minHeight)) { var y = 0; done.forEachIndexed { i, p -> if (i == 1) y += first; p!!.place((c.maxWidth - p.width) / 2, y); y += p.height + gap + wider } } }
