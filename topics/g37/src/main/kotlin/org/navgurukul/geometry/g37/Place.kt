package org.navgurukul.geometry.g37

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.T

// What every screen stands in. We are on a film set: painted walls, timber, sandbags, and light that comes from somewhere else for each way in.

/** The air of one place: above, below, the writing and the 'quoted' words. */
internal class Air(val high: Color, val low: Color, val ink: Color, val hot: Color) { val dark = ink.red > 0.6f
    companion object {
        /** The studio at night, lamps on the painted wall. */ val STUDIO = Air(Color(0xFF45375F), Color(0xFF1E1730), Color(0xFFFFF4E4), Color(0xFFFFC861))
        /** The paint shop, all windows open. */ val PAINT = Air(Color(0xFFFFE08A), Color(0xFFF2A93B), Color(0xFF3B2207), Color(0xFFA0181F))
        /** A stairwell of old green stone. */ val STAIRS = Air(Color(0xFFCFE6CE), Color(0xFF2F5D4C), Color(0xFF10291F), Color(0xFF8A1F45))
        /** Up on the lighting bridge. */ val BRIDGE = Air(Color(0xFFDCE7F7), Color(0xFF8FA9D1), Color(0xFF16233C), Color(0xFF9A1750))
        /** Warm clay tiles. */ val CLAY = Air(Color(0xFFFFD9C2), Color(0xFFDD8660), Color(0xFF43160A), Color(0xFF7A1050))
        /** What one sees with shut eyes. */ val INSIDE = Air(Color(0xFF6A3E8F), Color(0xFF241243), Color(0xFFFDF1FF), Color(0xFFFFD37A))
        /** The set after everybody has left. */ val NIGHT = Air(Color(0xFF1B3358), Color(0xFF0A1322), Color(0xFFF3F6FF), Color(0xFFFFD36B))
        /** The day's call sheet. */ val SHEET = Air(Color(0xFFFBF7EC), Color(0xFFEADFC6), Color(0xFF2B2430), Color(0xFFB01E48))
        /** A camp kitchen in the morning. */ val CAMP = Air(Color(0xFFD9F0E6), Color(0xFF9CCBB3), Color(0xFF12332B), Color(0xFF9C2A12)) } }

/** What a scene shows, for tests: which step it is at, and the thing itself. */
internal class Seen(val beat: String, val what: Any? = null, val at: (Any) -> Offset = { Offset.Zero })
internal val Shown = SemanticsPropertyKey<Any>("g37Shown")
internal fun SemanticsPropertyReceiver.shows(s: Seen) { this[Shown] = s }

/** A claim stays on one line. */
internal fun kept(t: String) = t.replace(Regex(" ([=∥⟂≅]) "), "\u00A0$1\u00A0")
/** Words on top, the work in the middle, what the thumb can reach below. [high] keeps room for the fullest buttons, so that the work stays put while they change; [lines] does so for the words. */
@Composable internal fun Place(say: String, air: Air, high: Int = 64, lines: Int = 3, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    Box(Modifier.fillMaxSize().background(remember(air) { Brush.verticalGradient(listOf(air.high, air.low)) })) { Column(Modifier.fillMaxSize()) {
        Box(Modifier.zIndex(1f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).heightIn(min = (24 * lines * font).dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Say(kept(say), style = sans(18.sp, air.ink, FontWeight.SemiBold), glow = air.hot) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.zIndex(1f).fillMaxWidth().heightIn(min = high.dp).padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())
@Composable internal fun px(v: Dp = 1.dp): Float = with(LocalDensity.current) { v.toPx() }
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

private val SLATE = RoundedCornerShape(10.dp)
/** The one main action: a clapperboard, striped along its top. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(onClick, modifier, color = if (enabled) Color(0xFFFFD25E) else Color(0xFFCFC7BE), shape = SLATE, border = Color(if (enabled) 0xFF2B2430 else 0x332B2430), borderWidth = 1.5.dp, enabled = enabled) {
    Box(Modifier.heightIn(min = 54.dp).widthIn(min = 120.dp).drawBehind { if (enabled) clipRect(0f, 0f, size.width, 9.dp.toPx()) { drawRect(Color(0xFF2B2430), size = Size(size.width, 9.dp.toPx())); val w = 13.dp.toPx(); var x = -w; while (x < size.width + w) { drawLine(Color(0xFFFFF7E6), Offset(x, 11.dp.toPx()), Offset(x + 9.dp.toPx(), -2.dp.toPx()), 6.dp.toPx()); x += w } } }.padding(start = 24.dp, end = 24.dp, top = 15.dp, bottom = 7.dp), Alignment.Center) { T(text, display(21.sp, if (enabled) Color(0xFF2B2430) else Color(0xFF5C544D))) } }
/** A quieter choice: a paper slip. */
@Composable internal fun Soft(text: String, air: Air, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, size: Int = 17, onClick: () -> Unit) = Press(onClick, if (says == null) modifier else modifier.semantics { contentDescription = says },
    color = if (on) Color(0xFFFFE6A6) else if (air.dark) Color(if (enabled) 0x30FFFFFF else 0x14FFFFFF) else Color(if (enabled) 0xE6FFFFFF else 0x59FFFFFF), shape = SLATE, border = if (on) Color(0xFF9A5B00) else air.ink.copy(alpha = if (enabled) 0.34f else 0.16f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
    Box(Modifier.heightIn(min = 48.dp).widthIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 9.dp), Alignment.Center) { Geo(kept(text), style = sans(size.sp, if (on) Color(0xFF2B1A00) else air.ink.copy(alpha = if (enabled) 1f else 0.6f), FontWeight.SemiBold, TextAlign.Center)) } }
/** A line that wrote itself because of what was done. */
@Composable internal fun Strip(text: String, air: Air, modifier: Modifier = Modifier, size: Int = 16) = Box(modifier.background(if (air.dark) Color(0x26FFFFFF) else Color(0xB3FFFFFF), SLATE).padding(horizontal = 12.dp, vertical = 7.dp), Alignment.Center) { Geo(kept(text), style = sans(size.sp, air.ink, FontWeight.SemiBold, TextAlign.Center), glow = air.hot) }

/** One movement from 0 to 1, started by hand. With less movement it is there at once. */
@Stable internal class Run(private val scope: CoroutineScope, private val still: Boolean, from: Float = 0f) { var v by mutableFloatStateOf(from); private set; var busy by mutableStateOf(false); private set; private var job: Job? = null; private var rest: () -> Unit = {}
    fun go(ms: Int, even: Boolean = false, to: Float = 1f, then: () -> Unit = {}) { job?.cancel(); if (still) { v = to; busy = false; then(); return }; busy = true; val a = v.takeIf { to != 1f } ?: 0f; rest = { v = to; busy = false; then() }; job = scope.launch { animate(a, to, animationSpec = tween(ms, easing = if (even) LinearEasing else FastOutSlowInEasing)) { x, _ -> v = x }; busy = false; then() } }
    /** There at once, for someone who has seen enough. */ fun skip() { if (!busy) return; job?.cancel(); rest() }
    fun set(x: Float) { job?.cancel(); busy = false; v = x } }
@Composable internal fun rememberRun(still: Boolean, key: Any? = Unit, from: Float = 0f): Run { val s = rememberCoroutineScope(); return remember(key) { Run(s, still, from) } }
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
/** The part of a movement between [from] and [to], as 0 to 1. */
internal fun part(v: Float, from: Float, to: Float) = ((v - from) / (to - from)).coerceIn(0f, 1f)
