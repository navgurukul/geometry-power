package org.navgurukul.geometry.g35

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.roundToInt

// What every screen of this topic stands on: a clay workshop by the river, and the places its figures go to.

/** One place and its light. [go] is the main button, [quiet] the others, [hot] the words we talk about. */
internal class Light(val high: Color, val low: Color, val ink: Color, val hot: Color, val go: Color, val goInk: Color, val quiet: Color, val quietInk: Color) { val dark = ink.red > 0.6f
    companion object {
        /** The workshop: a wall washed in river blue, wet clay before it. */ val WALL = Light(Color(0xFF1E5670), Color(0xFF153E55), Color(0xFFFFF7EA), Color(0xFFFFC46B), Color(0xFFF6A93B), Color(0xFF2B1220), Color(0xFF2F7592), Color(0xFFFFF7EA))
        /** Brown wrapping paper on a workbench. */ val KRAFT = Light(Color(0xFFDDB98C), Color(0xFFC59A66), Color(0xFF33200F), Color(0xFF7B1E3C), Color(0xFF2D5D50), Color(0xFFFFF7EA), Color(0xFFFFF4E0), Color(0xFF33200F))
        /** A garden bed after rain. */ val SOIL = Light(Color(0xFF4A2E3A), Color(0xFF2C1A24), Color(0xFFFFF4EC), Color(0xFFC6F078), Color(0xFFC6F078), Color(0xFF1F2A08), Color(0xFF6A4654), Color(0xFFFFF4EC))
        /** The dhaba kitchen. */ val KITCHEN = Light(Color(0xFFB4312A), Color(0xFF7C1A22), Color(0xFFFFF6EA), Color(0xFFFFD36B), Color(0xFFFFF1DA), Color(0xFF5A1015), Color(0xFFCB5044), Color(0xFFFFF6EA))
        /** The order book on a straw mat. */ val STRAW = Light(Color(0xFFFBF0CF), Color(0xFFEFD995), Color(0xFF2C2413), Color(0xFFA33A12), Color(0xFF7A3E12), Color(0xFFFFF7E2), Color(0xFFFFFBEC), Color(0xFF2C2413))
        /** Shallow water. */ val WATER = Light(Color(0xFFD3F2EE), Color(0xFF93D6D3), Color(0xFF07343A), Color(0xFFB22A5B), Color(0xFF0B5B66), Color(0xFFF2FFFD), Color(0xFFF7FFFE), Color(0xFF07343A))
        /** The workshop door in the rain. */ val RAIN = Light(Color(0xFF45566B), Color(0xFF2A3648), Color(0xFFF4F8FF), Color(0xFFFFC04A), Color(0xFFFFC04A), Color(0xFF2A1A00), Color(0xFF5E7189), Color(0xFFF4F8FF))
        /** The counting slate: one question at a time. */ val SLATE = Light(Color(0xFF39434A), Color(0xFF252D33), Color(0xFFF8F5EC), Color(0xFFFFB45C), Color(0xFFF0803C), Color(0xFF240C00), Color(0xFF55626B), Color(0xFFF8F5EC))
        /** Newsprint. */ val NEWS = Light(Color(0xFFF3EEE2), Color(0xFFE3DAC4), Color(0xFF22201C), Color(0xFFA0161B), Color(0xFF22201C), Color(0xFFF8F4EA), Color(0xFFFFFDF7), Color(0xFF22201C))
        /** The cinema, lights down. */ val FILM = Light(Color(0xFF3A1238), Color(0xFF14060F), Color(0xFFFFEFF6), Color(0xFFFF9FC0), Color(0xFFFF9FC0), Color(0xFF33031A), Color(0xFF5E2A58), Color(0xFFFFEFF6))
        /** Where a wrong idea is taken apart: the same clay, in morning light. */ val DAWN = Light(Color(0xFFFFE3CF), Color(0xFFF6BE9C), Color(0xFF3A1626), Color(0xFF8C1D4F), Color(0xFF7D2B4A), Color(0xFFFFF4EC), Color(0xFFFFF6EF), Color(0xFF3A1626)) } }

/** For tests: which step a scene is at, and what it shows. */
internal val Shown = SemanticsPropertyKey<Any>("shown")
internal var SemanticsPropertyReceiver.shown by Shown
internal data class Seen(val step: String, val what: Any? = null, val more: Any? = null)

/** A number stays with its unit. */
private fun kept(t: String) = t.replace(Regex("(\\d|[½¼¾⅛⅜⅝⅞]) (bags?|sheets?|kg|cm|m|g|garlands?|tiles?|times|litres?|squares?|pieces?|cubes?|phones?|elephants?)(?![\\p{L}\\d])"), "$1\u00A0$2").replace(" × ", "\u00A0× ").replace(" ÷ ", "\u00A0÷ ")
@Composable internal fun Tell(text: String, light: Light, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, light.ink, FontWeight.SemiBold)) = Geo(remember(text, light) { quoted(kept(text), light.hot) }, modifier, style)

/** Words on top, the work edge to edge in the middle, and what the thumb can reach below. [high] keeps room for the fullest buttons, and [lines] for the longest words, so the scene stays put under a finger while they change. */
@Composable
internal fun Place(say: String, light: Light, high: Int = 76, lines: Int = 2, under: String = "", pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(Size) -> Unit) { val font = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize().background(remember(light) { Brush.verticalGradient(listOf(light.high, light.low)) })) { val most = maxHeight * 0.62f; Column(Modifier.fillMaxSize()) {
        Column(Modifier.zIndex(1f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 4.dp).heightIn(min = (25 * (if (font > 1.15f) lines + 1 else lines) * font).dp).semantics { liveRegion = LiveRegionMode.Polite }.testTag("words")) { Tell(say, light); if (under.isNotEmpty()) Tell(under, light, style = sans(16.sp, light.ink.copy(alpha = 0.82f))) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        Column(Modifier.zIndex(1f).fillMaxWidth().heightIn(min = minOf(high.dp, most), max = most).verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
@Composable internal fun dp(v: Dp): Float = with(LocalDensity.current) { v.toPx() }
@Composable internal fun dp(v: Int): Float = dp(v.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

/** Buttons are tablets of clay pressed by hand: no two corners alike, a thumb's shine above and a thick edge below. */
private val SLAB = RoundedCornerShape(topStart = 20.dp, topEnd = 15.dp, bottomEnd = 22.dp, bottomStart = 16.dp)
@Composable internal fun Slab(onClick: () -> Unit, face: Color, modifier: Modifier = Modifier, enabled: Boolean = true, inside: @Composable BoxScope.() -> Unit) = Press(onClick, modifier, color = lerp(face, Color.Black, 0.28f), shape = SLAB, border = null, enabled = enabled) {
    Box(Modifier.padding(bottom = 4.dp).background(remember(face) { Brush.verticalGradient(listOf(lerp(face, Color.White, 0.16f), face)) }, SLAB), Alignment.Center, content = inside) }
@Composable internal fun Go(text: String, light: Light, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) { val face = if (enabled) light.go else lerp(light.low, if (light.dark) Color.White else Color.Black, 0.14f)
    Slab(onClick, face, modifier, enabled) { Box(Modifier.heightIn(min = 50.dp).widthIn(min = 124.dp).padding(horizontal = 24.dp, vertical = 9.dp), Alignment.Center) { T(text, display(22.sp, if (enabled) light.goInk else light.ink.copy(alpha = 0.66f))) } } }
@Composable internal fun Pick(text: String, light: Light, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) { val face = if (on) light.go else light.quiet
    Slab(onClick, if (enabled) face else face.copy(alpha = 0.45f), modifier.let { m -> if (says == null) m else m.semantics { contentDescription = says } }, enabled) {
        Box(Modifier.heightIn(min = 46.dp).widthIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 9.dp), Alignment.Center) { Geo(AnnotatedString(text), style = sans(17.sp, (if (on) light.goInk else light.quietInk).copy(alpha = if (enabled) 1f else 0.6f), FontWeight.SemiBold, TextAlign.Center)) } } }

/** What was done, in numbers: it changes as the finger works. */
@Composable internal fun Plate(text: String, light: Light, modifier: Modifier = Modifier, size: Int = 20) = Box(modifier.background(if (light.dark) Color(0x33000000) else Color(0x99FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 13.dp, vertical = 5.dp)) { Geo(remember(text, light) { quoted(kept(text), light.hot) }, style = display(size.sp, light.ink)) }

/** Number keys as small tablets. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, light: Light, most: Int = 7, parts: Boolean = false) { fun press(k: String) = onValue(if (k == "del") value.dropLast(1) else if (value.length >= most) value else if (value == "0" && k[0].isDigit()) k else value + k)
    @Composable fun key(k: String, m: Modifier) = Slab({ press(k) }, if (k[0].isDigit() || k == ".") light.quiet else lerp(light.quiet, light.hot, 0.22f), m.semantics { contentDescription = when (k) { "del" -> "rub out"; "/" -> "over"; else -> k } }) { Box(Modifier.fillMaxWidth().height(44.dp), Alignment.Center) { T(if (k == "del") "⌫" else k, display(21.sp, light.quietInk)) } }
    Column(Modifier.fillMaxWidth().widthIn(max = 420.dp), Arrangement.spacedBy(5.dp)) { for (r in listOf(listOf("1", "2", "3", "4", "5", if (parts) "½" else "."), listOf("6", "7", "8", "9", "0", "del")) + if (parts) listOf(listOf("¼", "¾", "/", ".")) else emptyList()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (k in r) key(k, Modifier.weight(1f)) } } }
/** The number being written, with words round it: "? bags". */
@Composable internal fun Line(value: String, light: Light, before: String = "", after: String = "", on: Boolean = true, onTap: (() -> Unit)? = null) = Row(Modifier.let { if (onTap == null) it else it.heightIn(min = 48.dp).clickable(remember { MutableInteractionSource() }, null, onClick = onTap) }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (before.isNotEmpty()) T(before, sans(17.sp, light.ink, FontWeight.SemiBold))
    Box(Modifier.heightIn(min = 40.dp).widthIn(min = 76.dp).background(if (on) (if (light.dark) Color(0xFFFFF7EA) else Color.White) else (if (light.dark) Color(0x40FFFFFF) else Color(0x66FFFFFF)), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 3.dp).semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $after" }, Alignment.Center) { T(value.ifEmpty { "?" }, display(24.sp, if (on) Color(0xFF2B1220).copy(alpha = if (value.isEmpty()) 0.45f else 1f) else light.ink)) }
    if (after.isNotEmpty()) T(after, sans(17.sp, light.ink, FontWeight.SemiBold)) }
/** One number, up and down by [step]. */
@Composable internal fun Steps(shows: String, light: Light, less: String, more: String, canLess: Boolean = true, canMore: Boolean = true, onLess: () -> Unit, onMore: () -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Pick("−", light, enabled = canLess, says = less, onClick = onLess); Box(Modifier.widthIn(min = 112.dp), Alignment.Center) { Plate(shows, light) }; Pick("+", light, enabled = canMore, says = more, onClick = onMore) }

/** A number that glides to where it is sent. A finger may take it over at any time: then the glide is over. */
@Stable internal class Ease(start: Double, private val scope: CoroutineScope, private val still: Boolean) { var v by mutableDoubleStateOf(start); private set; var busy by mutableStateOf(false); private set; private var job: Job? = null
    fun set(x: Double) { job?.cancel(); busy = false; v = x }
    fun go(to: Double, ms: Int = 500, ease: Easing = FastOutSlowInEasing, then: () -> Unit = {}) { job?.cancel(); if (still || abs(to - v) < 1e-9) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { animate(0f, 1f, animationSpec = tween(ms, easing = ease)) { k, _ -> v = from + (to - from) * k }; v = to; busy = false; then() } } }
@Composable internal fun rememberEase(start: Double, still: Boolean): Ease { val scope = rememberCoroutineScope(); return remember { Ease(start, scope, still) } }
internal fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t
internal fun part(t: Double, from: Double, to: Double) = ((t - from) / (to - from)).coerceIn(0.0, 1.0)
internal fun smooth(t: Double): Double { val x = t.coerceIn(0.0, 1.0); return x * x * (3 - 2 * x) }
/** Whole and half sizes hold a finger that comes near. */
internal fun magnet(v: Double, by: Double = 0.09): Double { val h = Math.round(v * 2) / 2.0; return if (abs(v - h) < by * (if (h == Math.rint(h)) 1.0 else 0.6)) h else v }

/** The place of a knob drawn on the canvas. A finger passes through it to the scene; a screen reader or a test can press it, which does what [onTap] says. */
@Composable internal fun Knob(tag: String, says: String, at: Offset, onTap: () -> Unit) { val go = latest(onTap)
    Box(Modifier.offset { val h = 24.dp.toPx(); IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(48.dp).testTag(tag).semantics { contentDescription = says; onClick { go.f(); true } }) }
/** A brass knob to pull, with two small arrows that say which way. */
internal fun DrawScope.knob(o: Offset, way: Offset, held: Boolean, light: Color = Color(0xFFFFE9B8)) { val u = 1.dp.toPx(); val r = (if (held) 17 else 15) * u; val d = way / way.getDistance().coerceAtLeast(0.01f); val n = Offset(-d.y, d.x)
    drawCircle(Color(0x33000000), r + 6 * u, o + Offset(0f, 2 * u)); drawCircle(light.copy(alpha = 0.30f), r + 6 * u, o); drawCircle(Color(0xFF8A4B12), r, o); drawCircle(Color(0xFFF3B445), r - 2 * u, o)
    drawCircle(Color(0x73FFFFFF), r * 0.35f, o + Offset(-r * 0.32f, -r * 0.36f)); for (s in listOf(-1f, 1f)) { val tip = o + d * (s * r * 0.62f); drawLine(Color(0xFF4A2308), tip, tip - d * (s * 4.5f * u) + n * (4 * u), 2.2f * u, StrokeCap.Round); drawLine(Color(0xFF4A2308), tip, tip - d * (s * 4.5f * u) - n * (4 * u), 2.2f * u, StrokeCap.Round) } }
