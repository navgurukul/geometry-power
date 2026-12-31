package org.navgurukul.geometry.g33

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans

// What every screen of this topic stands on. Each way in has a table of its own, and so its own light.

/** One table and its light. [go] is the main button, [quiet] the others. */
internal class Light(val high: Color, val low: Color, val ink: Color, val hot: Color, val go: Color, val goInk: Color, val quiet: Color, val quietInk: Color) { val dark = ink.red > 0.6f
    companion object {
        /** The soap maker's bench. */ val SOAP = Light(Color(0xFFF1ECFB), Color(0xFFCDBFEB), Color(0xFF2A1B45), Color(0xFF7A1FA2), Color(0xFF4A2A86), Color.White, Color(0xFFFFFFFF), Color(0xFF2A1B45))
        /** A room where nothing shows but the cut. */ val NIGHT = Light(Color(0xFF0B1826), Color(0xFF03070C), Color(0xFFE9FBFF), Color(0xFF6CF3E2), Color(0xFF58E6D6), Color(0xFF04211F), Color(0xFF1C3040), Color(0xFFE9FBFF))
        /** Turmeric and steel. */ val KITCHEN = Light(Color(0xFFFFDE73), Color(0xFFF4AC2E), Color(0xFF3A2000), Color(0xFF8E1B00), Color(0xFF7A2A06), Color.White, Color(0xFFFFF6DC), Color(0xFF3A2000))
        /** A coral desk with pencil and paper. */ val DESK = Light(Color(0xFFFFB09B), Color(0xFFF07F6C), Color(0xFF35090F), Color(0xFF4A0B6E), Color(0xFF35203F), Color.White, Color(0xFFFFF3EC), Color(0xFF35090F))
        /** Clear green soap in a window. */ val MINT = Light(Color(0xFFE2F8EC), Color(0xFFA2DBC2), Color(0xFF0D3A30), Color(0xFF9B1D63), Color(0xFF0E5A48), Color.White, Color(0xFFFFFFFF), Color(0xFF0D3A30))
        /** The order desk, late. */ val PLUM = Light(Color(0xFF47204F), Color(0xFF210D2B), Color(0xFFFFF2E6), Color(0xFFFFC861), Color(0xFFFFC861), Color(0xFF321300), Color(0xFF63396B), Color(0xFFFFF2E6))
        /** The print stall at the fair. */ val FAIR = Light(Color(0xFF2B5DBA), Color(0xFF17396F), Color(0xFFFFFFFF), Color(0xFFFFDC5C), Color(0xFFFFDC5C), Color(0xFF2B1E00), Color(0xFF4576CF), Color(0xFFFFFFFF)) } }

/** A number stays with its unit. */
private fun kept(t: String) = t.replace(Regex("(\\d) (cm|sides?|colours?|faces?)(?![\\p{L}\\d])"), "$1\u00A0$2")
@Composable internal fun Tell(text: String, light: Light, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, light.ink, FontWeight.SemiBold)) = Geo(remember(text, light) { quoted(kept(text), light.hot) }, modifier, style)

/** Words on top, the work in the middle, and what the thumb can reach below. [high] keeps room for the fullest buttons, so the scene stays put while they change. */
@Composable
internal fun Place(say: String, light: Light, high: Int = 76, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    Box(Modifier.fillMaxSize().background(remember(light) { Brush.verticalGradient(listOf(light.high, light.low)) })) { Column(Modifier.fillMaxSize()) {
        Box(Modifier.zIndex(1f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 4.dp).heightIn(min = (25 * (if (font > 1.15f) maxOf(lines, 3) else lines) * font).dp) /* big letters need a third line: kept free, so the scene never moves under a finger */.semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Tell(say, light) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.zIndex(1f).fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())
@Composable internal fun dp(v: Dp): Float = with(LocalDensity.current) { v.toPx() }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

/** Buttons are bars of soap: rounded, a little lighter above, with a worn lower edge. */
private val BAR = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
@Composable private fun Bar(onClick: () -> Unit, face: Color, modifier: Modifier, enabled: Boolean, ring: Color? = null, inside: @Composable () -> Unit) = Press(onClick, modifier, color = lerp(face, Color.Black, 0.22f), shape = BAR, border = ring, borderWidth = 3.dp, enabled = enabled) {
    Box(Modifier.padding(bottom = 4.dp).background(remember(face) { Brush.verticalGradient(listOf(lerp(face, Color.White, 0.28f), face)) }, BAR), Alignment.Center) { inside() } }
@Composable internal fun Go(text: String, light: Light, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) { val face = if (enabled) light.go else lerp(light.low, if (light.dark) Color.White else Color.Black, 0.12f)
    Bar(onClick, face, modifier, enabled) { Box(Modifier.heightIn(min = 50.dp).widthIn(min = 128.dp).padding(horizontal = 26.dp, vertical = 9.dp), Alignment.Center) { T(text, display(22.sp, if (enabled) light.goInk else light.ink.copy(alpha = 0.62f))) } } }
@Composable internal fun Pick(text: String, light: Light, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) { val face = if (on) light.go else light.quiet
    Bar(onClick, if (enabled) face else face.copy(alpha = 0.55f), modifier.let { m -> if (says == null) m else m.semantics { contentDescription = says } }, enabled) {
        Box(Modifier.heightIn(min = 46.dp).widthIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 9.dp), Alignment.Center) { Geo(AnnotatedString(text), style = sans(17.sp, (if (on) light.goInk else light.quietInk).copy(alpha = if (enabled) 1f else 0.6f), FontWeight.SemiBold, TextAlign.Center)) } } }

/** What was done, in numbers: it changes as the finger works. */
@Composable internal fun Sum(text: String, light: Light, modifier: Modifier = Modifier, size: Int = 19) = Box(modifier.background(if (light.dark) Color(0x2EFFFFFF) else Color(0xB8FFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 13.dp, vertical = 6.dp)) { Geo(remember(text, light) { quoted(kept(text), light.hot) }, style = display(size.sp, light.ink)) }

/** Number keys as small bars. [value] stands above them. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, light: Light, unit: String = "cm", most: Int = 5, onDone: (String) -> Unit) {
    fun press(k: String) = onValue(if (k == "del") value.dropLast(1) else if (value.length >= most) value else if (value == "0" && k[0].isDigit()) k else value + k)
    @Composable fun key(k: String, m: Modifier) = Bar({ press(k) }, light.quiet, m.height(46.dp).semantics { contentDescription = when (k) { "del" -> "rub out"; "." -> "point"; else -> k } }, true) { Box(Modifier.fillMaxSize(), Alignment.Center) { T(if (k == "del") "⌫" else k, display(21.sp, light.quietInk)) } }
    Column(Modifier.fillMaxWidth().semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $unit" }, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Sum(if (value.isEmpty()) "?" else "'$value' $unit", light, size = 22)
        for (r in listOf(listOf("1", "2", "3", "4", "5", "."), listOf("6", "7", "8", "9", "0", "del"))) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (k in r) key(k, Modifier.weight(1f)) }
        Go("That wide", light, enabled = value.isNotEmpty()) { onDone(value) } } }

/** A row of whole numbers to tap. */
@Composable internal fun Counts(range: IntRange, value: Int?, word: String, light: Light, onValue: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (n in range) Bar({ onValue(n) }, if (n == value) light.go else light.quiet, Modifier.weight(1f).semantics { contentDescription = "$n $word" }, true) { Box(Modifier.fillMaxWidth().heightIn(min = 46.dp), Alignment.Center) { T("$n", display(22.sp, if (n == value) light.goInk else light.quietInk)) } } }

/** Runs from 0 to 1 whenever [key] changes to something, and stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int, delay: Int = 0): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, delay, FastOutSlowInEasing)) }; return a.asState() }
internal fun ease(t: Double): Double { val x = t.coerceIn(0.0, 1.0); return x * x * (3 - 2 * x) }
internal fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t
