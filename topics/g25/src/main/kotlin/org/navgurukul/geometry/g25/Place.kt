package org.navgurukul.geometry.g25

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans

// What every screen of this topic stands on: a line of words, the scene, and what the thumb can reach.

private val SPOKE = Regex("\\b(radius|radii|r|spoke|centre|middle|far|distance|nearer|from the middle)\\b", RegexOption.IGNORE_CASE)
private val ACROSS = Regex("\\b(diameter|d|wide|wider|width|widths|across|longest|chords?|two widths)\\b", RegexOption.IGNORE_CASE)
private val RIM = Regex("\\b(rim|round|circumference|longer|arc|turn|red|lift|C|π|pi)\\b|π", RegexOption.IGNORE_CASE)
private val QUOTED = Regex("(?<![\\p{L}\\d])'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val UNIT = Regex("([\\d½]) (m|cm|km|mm)(?![\\p{L}\\d])")
/** 'Quoted' words in the colour of what they mean. A number and its unit stay on one line. */
internal fun tinted(text: String, light: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(UNIT, "$1\u00A0$2")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); val w = m.groupValues[1]
        val c = if (SPOKE.containsMatchIn(w)) (if (light) Hue.spokeLight else Hue.spoke) else if (ACROSS.containsMatchIn(w)) (if (light) Hue.acrossLight else Hue.across) else if (RIM.containsMatchIn(w)) (if (light) Hue.rimLight else Hue.rim) else if (light) Hue.gold else Hue.deep
        withStyle(SpanStyle(color = c, fontWeight = FontWeight.Bold)) { append(w) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, Hue.ink, FontWeight.SemiBold), light: Boolean = false) = Geo(remember(text, light) { tinted(text, light) }, modifier, style)

/** [lines] and [high] keep room for the longest words and the fullest buttons of a scene, so the figure stays where it is while they change. */
@Composable
internal fun Place(say: String, ground: Brush, under: String = "", light: Boolean = false, lines: Int = 2, high: Int = 72, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) {
    val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFFFF6E6) else Hue.ink
    Column(Modifier.fillMaxSize().background(ground)) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).heightIn(min = (25 * lines * font + if (under.isEmpty()) 0f else 22 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
            Tell(say, style = sans(19.sp, ink, FontWeight.SemiBold), light = light)
            if (under.isNotEmpty()) Tell(under, style = sans(16.sp, ink.copy(alpha = 0.88f)), light = light) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = scene)
        Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Hue.go else Color(0xFFDCD3CB), shape = RoundedCornerShape(18.dp), border = null, enabled = enabled) {
    T(text, display(21.sp, if (enabled) Color.White else Color(0xFF675C55)), Modifier.padding(horizontal = 24.dp, vertical = 11.dp)) }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, onClick: () -> Unit) =
    Press(onClick, Modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFE0B8) else Hue.cream, shape = RoundedCornerShape(18.dp), border = if (on) Hue.go else Hue.ink.copy(alpha = 0.20f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Geo(remember(text) { tinted(text) }, Modifier.padding(horizontal = 14.dp, vertical = 12.dp), sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.42f), FontWeight.SemiBold, TextAlign.Center)) }
/** A sum that appears because of what was done. */
@Composable internal fun Sum(text: String, size: Int = 18, on: Boolean = false) = Box(Modifier.background(if (on) Color(0xFFFFE0B8) else Hue.cream, RoundedCornerShape(10.dp)).border(1.dp, if (on) Hue.go else Hue.ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp)).padding(horizontal = 11.dp, vertical = 7.dp), Alignment.Center) {
    Geo(remember(text) { tinted(text) }, style = display(size.sp, Hue.ink)) }

private val DIGITS = listOf("1 2 3 4 5 6", "7 8 9 0 . del"); private val SIGNS = "π × ÷ + −"
/** A number is typed, or a sum that gives it, such as 60 × 3.14. [onDone] hears what was typed, once it can be read. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "", signs: Boolean = true, more: (@Composable () -> Unit)? = null, onDone: (String) -> Unit) { val ready = read(value) != null
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Box(Modifier.heightIn(min = 52.dp).widthIn(min = 112.dp).background(Color.White, RoundedCornerShape(14.dp)).border(2.dp, Hue.go, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp).clearAndSetSemantics { contentDescription = if (value.isEmpty()) "Nothing written yet, in $unit" else "You wrote $value" }, Alignment.Center) {
            Geo(if (value.isEmpty()) "\u2003\u2003$unit" else "$value\u00A0$unit", style = display((if (value.length > 8) 19 else 24).sp, if (value.isEmpty()) Hue.ink.copy(alpha = 0.6f) else Hue.ink)) }
        Go("Done", ready) { onDone(value) }; more?.invoke() }
    for (row in if (signs) DIGITS + SIGNS else DIGITS) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (k in row.split(' ')) Press({ onValue(typed(value, k)) }, Modifier.weight(1f).height(48.dp).semantics { contentDescription = NAMES[k] ?: k }, color = if (k == "del" || k in SIGNS) Color(0xFFFFE9CF) else Color.White, shape = RoundedCornerShape(13.dp)) {
        if (k == "π") Geo("π", style = display(23.sp, Hue.ink)) else T(if (k == "del") "⌫" else k, display(23.sp, Hue.ink)) } } }
private val NAMES = mapOf("del" to "rub out", "π" to "pi", "×" to "times", "÷" to "divided by", "+" to "plus", "−" to "minus")
internal fun typed(value: String, key: String): String = when { key == "del" -> value.dropLast(1); value.length >= 14 -> value; key == "." -> if (value.takeLastWhile { it.isDigit() || it == '.' }.contains('.')) value else if (value.lastOrNull()?.isDigit() == true) "$value." else value + "0."
    key in "×÷+−" -> if (value.isEmpty()) value else if (value.last() in "×÷+−") value.dropLast(1) + key else value + key
    key[0].isDigit() && value.endsWith("0") && value.dropLast(1).lastOrNull().let { it == null || !it.isDigit() && it != '.' } -> value.dropLast(1) + key; else -> value + key }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(k: Float, from: Float, to: Float) = ((k - from) / (to - from)).coerceIn(0f, 1f)
internal fun ease(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** Grounds, made once. */
internal object Grounds {
    val night = Brush.verticalGradient(listOf(Hue.night, Color(0xFF241C46)))
    val dawn = Brush.verticalGradient(listOf(Color(0xFFFFF3DF), Color(0xFFFCE6DA), Color(0xFFEFDDEA)))
    val stall = Brush.verticalGradient(listOf(Color(0xFFD8F0EC), Color(0xFFEAF6EE), Color(0xFFF8EED8)))
    val glass = Brush.verticalGradient(listOf(Color(0xFFE9EEF7), Color(0xFFDDE5F2)))
    val velvet = Brush.verticalGradient(listOf(Color(0xFF7A1238), Color(0xFF560B2B)))
    val beach = Brush.verticalGradient(listOf(Color(0xFFF7E3BC), Color(0xFFEFD3A2)))
    val high = Brush.verticalGradient(listOf(Color(0xFFBFE0F7), Color(0xFFE4F3F5), Color(0xFFF6F3DD)))
    val field = Brush.verticalGradient(listOf(Color(0xFFE3F4D2), Color(0xFFCFE9BE)))
    val storm = Brush.verticalGradient(listOf(Color(0xFF39485E), Color(0xFF55667C)))
    val park = Brush.verticalGradient(listOf(Color(0xFFE4F1D6), Color(0xFFC9E3B4)))
}
