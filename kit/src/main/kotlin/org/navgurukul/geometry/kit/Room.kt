package org.navgurukul.geometry.kit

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A screen-sized place for an activity: what to do ([task], and [under] it one quieter line) at the top, the work in the middle, and [pad] always in reach at the bottom.
 *
 *     Room("Pull the corner. What 'stays'?", pad = { MainButton("Next", next) }) { Board(fig, { fig = it }, Modifier.square()) }
 *
 * Give the scene [tall] or [square]. It then shrinks on a short phone and grows on a tall one, so no phone shows a big empty band. What is still left over lies above and below the work.
 * If it cannot all fit, the middle scrolls. Use it, or draw edge to edge yourself.
 */
@Composable
fun Room(task: String = "", modifier: Modifier = Modifier, under: String = "", ground: Color = Ella.bg, ink: Color = Ella.ink, glow: Color = Ella.purpleDark, pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) =
    BoxWithConstraints(modifier.fillMaxSize().background(ground)) { val font = LocalDensity.current.fontScale
        val roomy = ((maxHeight.value - 170 * (font - 1) - 230) / 480).coerceIn(0.62f, 1f)
        CompositionLocalProvider(LocalRoomy provides roomy, LocalWide provides maxWidth - 36.dp) { Column(Modifier.fillMaxSize()) {
            Spread(task.isNotEmpty(), Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp)) {
                // Two lines of words always have their place, so the work does not jump when one line becomes two.
                if (task.isNotEmpty()) Column(Modifier.fillMaxWidth().heightIn(min = (56 * font).dp), Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                    Say(task, style = sans(19.sp, ink, FontWeight.SemiBold), glow = glow)
                    if (under.isNotEmpty()) Say(under, style = sans(16.sp, ink.copy(alpha = 0.78f)), glow = glow) }
                content() }
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally, pad) } } }

/** In a [Room], how much of its full height a scene may take: 1, or less on a short phone or with large letters. */
val LocalRoomy = compositionLocalOf { 1f }
private val LocalWide = compositionLocalOf { 324.dp }

/** For a scene right inside a [Room]: [dp] high, less where there is less room, and up to [most] times as high where some is left over. */
@Composable fun Modifier.tall(dp: Int, most: Float = 1.4f): Modifier { val h = (dp * LocalRoomy.current).dp; return layoutId(Grows(h, most)).height(h) }
/** For a scene right inside a [Room]: a square as wide as the screen, but never wider than [max]. Its height may grow up to [most] times. */
@Composable fun Modifier.square(max: Dp = 420.dp, most: Float = 1.25f): Modifier { val side = minOf(max, LocalWide.current) * (if (LocalRoomy.current < 0.9f) LocalRoomy.current + 0.1f else 1f); return width(side).layoutId(Grows(side, most)).height(side) }
private class Grows(val from: Dp, val most: Float)

/** A column that uses all its height: first the scenes grow, then the gaps open a little, and what is still left lies above and below the work. With [headed], the first item stays at the top. */
@Composable private fun Spread(headed: Boolean, modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { items, c ->
    val gap = 14.dp.roundToPx(); val free = c.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity); val n = items.size; if (n == 0) return@Layout layout(c.maxWidth, c.minHeight) {}
    val grows = items.map { it.layoutId as? Grows }; val done = arrayOfNulls<Placeable>(n); var used = gap * (n - 1); var more = 0
    for (i in 0 until n) { val g = grows[i]; if (g == null) { done[i] = items[i].measure(free); used += done[i]!!.height } else { val h = g.from.roundToPx(); used += h; more += (h * (g.most - 1)).roundToInt() } }
    val share = if (more <= 0) 0f else ((c.minHeight - used) / more.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until n) grows[i]?.let { g -> val h = (g.from.roundToPx() * (1 + (g.most - 1) * share)).toInt(); done[i] = items[i].measure(free.copy(minHeight = h, maxHeight = h)) }
    val high = done.sumOf { it!!.height } + gap * (n - 1); val rest = (c.minHeight - high).coerceAtLeast(0); val top = if (headed) 1 else 0
    val wider = if (n <= top) 0 else min(10.dp.roundToPx(), rest / n); val first = if (n <= top) 0 else (rest - wider * (n - 1)) * 2 / 5
    layout(c.maxWidth, maxOf(high, c.minHeight)) { var y = 0; done.forEachIndexed { i, p -> if (i == top) y += first; p!!.place((c.maxWidth - p.width) / 2, y); y += p.height + gap + wider } } }
