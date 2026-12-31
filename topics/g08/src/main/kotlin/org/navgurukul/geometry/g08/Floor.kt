package org.navgurukul.geometry.g08

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans

// What every scene here stands on: a line of words, the work edge to edge, and buttons in reach. And small shared controls.

/**
 * [say] at the top (and [more], quieter), the [scene] in all the room there is, and [pad] below. The words keep room for two lines, a quieter one too when [aside], and the
 * buttons keep [high] dp, so the work never moves on the screen when a sentence grows or a button comes, least of all under a finger.
 */
@Composable
internal fun Floor(say: String, ground: Brush, more: String = "", light: Boolean = false, high: Int = 0, aside: Boolean = more.isNotEmpty(), pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFF7F3EC) else Hue.ink
    // Large text wraps sooner: then there is room for one line more.
    val words = (25 * (if (font > 1.1f) 3 else 2) + if (aside) 21 else 0) * font
    Column(Modifier.fillMaxSize().background(ground)) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp).heightIn(min = words.dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.Center, Alignment.CenterHorizontally) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center), glow = if (light) Hue.sun else Hue.ruby); if (more.isNotEmpty()) Say(more, style = sans(16.sp, ink.copy(alpha = 0.82f), align = TextAlign.Center), glow = if (light) Hue.sun else Hue.ruby) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).heightIn(min = (high * (1 + (font - 1) * 0.6f)).dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } }
/** The height of a line of buttons, of two lines (or a sum and buttons), and of three. */
internal const val ONE = 58
internal const val TWO = 118
internal const val THREE = 174

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Ella.purple else Color(0xFFC9CDD6), shape = RoundedCornerShape(30.dp), border = null, enabled = enabled) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF565E6B)), Modifier.padding(horizontal = 26.dp, vertical = 12.dp)) }
/** A quieter choice. */
@Composable internal fun Tab(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, wide: Dp = 0.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 50.dp).widthIn(min = wide).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Ella.lilac else Color.White, shape = RoundedCornerShape(18.dp), border = if (on) Ella.purple else Hue.ink.copy(alpha = 0.16f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
    Geo(text, Modifier.padding(horizontal = 15.dp, vertical = 12.dp), sans(17.sp, if (!enabled) Hue.pale.copy(alpha = 0.55f) else if (on) Ella.purpleDark else Hue.ink, FontWeight.SemiBold, TextAlign.Center)) }
/** Sums that appear because of what was done. */
@Composable internal fun Sum(text: String, light: Boolean = false) = Box(Modifier.background(if (light) Color(0x2EFFFFFF) else Color.White, RoundedCornerShape(16.dp)).border(1.dp, Hue.ink.copy(alpha = 0.10f), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 9.dp), Alignment.Center) { Geo(text, style = display(20.sp, if (light) Color.White else Hue.ink)) }
/** Several short sums, one under the other, for a dark ground. */
@Composable internal fun Steps(lines: List<String>) = Column(Modifier.background(Color(0x2EFFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) { for (l in lines) Geo(l, style = display(17.sp, Color.White)) }

private val KEYS = listOf("1 2 3 4 5", "6 7 8 9 0 del")
/** Type a number of degrees. */
@Composable internal fun ColumnScope.Degrees(typed: String, onType: (String) -> Unit, most: Int = 360, extra: @Composable () -> Unit = {}, onDone: (Int) -> Unit) { val n = typed.toIntOrNull() ?: 0
    Bar { Box(Modifier.heightIn(min = 52.dp).widthIn(min = 96.dp).background(Color.White, RoundedCornerShape(18.dp)).border(2.dp, Ella.purple, RoundedCornerShape(18.dp)).semantics { contentDescription = if (typed.isEmpty()) "Nothing written yet" else "You wrote $typed degrees" }, Alignment.Center) { Geo("${typed.ifEmpty { "  " }}°", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), display(24.sp, Hue.ink)) }
        Go("Done", n in 1..most) { onDone(n) }; extra() }
    MathKeys(typed, { onType(it.trimStart('0').take(3)) }, keys = KEYS, max = 3) }

/** Something that moves from 0 to 1 when [on], once; at the end at once when less movement is wanted. */
@Composable internal fun rememberRun(on: Any?, still: Boolean, ms: Int = 900, wait: Int = 0): State<Float> { val t = remember { mutableFloatStateOf(if (still) 1f else 0f) }
    LaunchedEffect(on) { if (still) { t.floatValue = 1f; return@LaunchedEffect }; t.floatValue = 0f; val s = withFrameNanos { it }; while (t.floatValue < 1f) withFrameNanos { n -> t.floatValue = (((n - s) / 1e6f - wait) / ms).coerceIn(0f, 1f) } }
    return t }

/** A figure sat the way this learner's eye needs, as wide as [longest] at most. Very small ones stay big enough to carry numbers. */
internal fun Stage.sit(ps: List<P>, room: Double = 300.0, tilt: Double = 0.0): List<P> { val l = pose(); return l.copy(small = l.small.coerceAtMost(0.3), tilt = maxOf(l.tilt, tilt)).pose(ps, rng, room = if (l.small > 0.15) room else 0.0) }
internal fun looks(ps: List<P>, room: Double = 300.0, others: Int = 0) = Look.of(ps, room = room, others = others)

internal object Keep {
    private const val ALL = "∠A + ∠B + ∠C = 180°"
    fun filled(example: String) = Keepsake("Two fill the gap of the third. An 'outside corner' is as big as the two far corners together.", ALL, example)
    /** With the numbers of the pane that was broken: [a] and [b] fill the gap beside [c]. */
    fun gap(a: Int, b: Int, c: Int) = filled("$a° + $b° fill the gap beside $c°")
    fun turn(a: Int, b: Int, c: Int) = Keepsake("Turn once in each corner of any triangle, always the same way, and you face the 'other way'.", ALL, "$a° + $b° + $c° = 180°")
    fun trade(example: String) = Keepsake("What two corners lose, the third one gets. The three always share 180°, at any size.", ALL, example)
    fun cut(example: String, how: String = "360° − 90° − 90° = 180°") = Keepsake("Half a pane still has three corners, and they still make 180°. Size does not count.", how, example)
    fun pick(example: String) = Keepsake("Pick two corners, and the third is settled. Two that make 180° or more never meet.", "180° − a° − b° = c°", example)
    fun trace(example: String) = Keepsake("In a crowded figure, trace 'one' triangle at a time. Two known corners give the third.", "180° − a° − b° = c°", example)
    fun order(example: String = "") = Keepsake("A cut from a corner lands where the triangle says: what the other two leave of 180°.", "180° − a° − x° = landing", example)
    /** After a question: the rule it stood on, with its own numbers. */
    fun of(q: Q): Keepsake = when (q) { is Trade -> trade(q.sum); is CutTotal -> cut(q.sum); is Lands -> if (q.wide) filled(q.sum) else order(q.sum); is Chase -> trace(q.sum); is Can -> pick(q.sum + if (q.answer == "yes") "" else ": no triangle"); is Third, is Outside, is Share -> filled(q.sum) }
}
