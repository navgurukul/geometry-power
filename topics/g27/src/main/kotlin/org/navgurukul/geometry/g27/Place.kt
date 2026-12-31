package org.navgurukul.geometry.g27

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
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans

// What every screen of this topic stands on: a line of words, the scene, and what the thumb can reach.

private val HOME = Regex("\\b(centre|middle of|home|fire|nearest|nearer|farther|far|out|O|OA|OB|OM|AO|spokes?|from the centre)\\b", RegexOption.IGNORE_CASE)
private val THREAD = Regex("\\b(threads?|chords?|sticks?|knots?|long|longer|longest|shorter|AB|AM|MB|\\d+ cm|parts?|edge)\\b", RegexOption.IGNORE_CASE)
private val RIM = Regex("\\b(rims?|plates?|rings?|circles?|wide|wider|width|round|pieces?|gap|one plate)\\b", RegexOption.IGNORE_CASE)
private val QUOTED = Regex("(?<![\\p{L}\\d])'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val UNIT = Regex("([\\d½]) (m|cm|km|mm)(?![\\p{L}\\d])")
/** 'Quoted' words in the colour of what they mean. A number and its unit stay on one line. */
internal fun tinted(text: String, light: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(UNIT, "$1\u00A0$2")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); val w = m.groupValues[1]
        val c = if (HOME.containsMatchIn(w)) (if (light) Hue.gold else Hue.goldDark) else if (RIM.containsMatchIn(w)) (if (light) Hue.rimLight else Hue.rim) else if (THREAD.containsMatchIn(w.replace('\u00A0', ' '))) (if (light) Hue.threadLight else Hue.thread) else if (light) Color(0xFFFFE9A8) else Hue.plum
        withStyle(SpanStyle(color = c, fontWeight = FontWeight.Bold)) { append(w) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, Hue.ink, FontWeight.SemiBold), light: Boolean = false) = Geo(remember(text, light) { tinted(text, light) }, modifier, style)

/** [high] keeps room for the fullest buttons of a scene, so the figure stays where it is while they change. */
@Composable
internal fun Place(say: String, ground: @Composable () -> Unit, under: String = "", light: Boolean = false, high: Int = 72, lines: Int = 3, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) {
    val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFFFF6E6) else Hue.ink
    Box(Modifier.fillMaxSize()) { ground()
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp).heightIn(min = (25 * lines * font + if (under.isEmpty()) 0f else 22 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Tell(say, style = sans(19.sp, ink, FontWeight.SemiBold), light = light)
                if (under.isNotEmpty()) Tell(under, style = sans(16.sp, ink.copy(alpha = 0.90f)), light = light) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Hue.go else Color(0xFFCFC4B8), shape = RoundedCornerShape(16.dp), border = null, enabled = enabled) {
    T(text, display(21.sp, if (enabled) Hue.ink else Color(0xFF6B5F55)), Modifier.padding(horizontal = 24.dp, vertical = 11.dp)) }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, onClick: () -> Unit) =
    Press(onClick, Modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFE3AE) else if (enabled) Hue.cream else Color(0xFFDDD3C6), shape = RoundedCornerShape(16.dp), border = if (on) Hue.go else Hue.ink.copy(alpha = 0.20f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Geo(remember(text) { tinted(text) }, Modifier.padding(horizontal = 14.dp, vertical = 12.dp), sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.5f), FontWeight.SemiBold, TextAlign.Center)) }
/** A sum that appears because of what was done. */
@Composable internal fun Sum(text: String, size: Int = 18, on: Boolean = false) = Box(Modifier.background(if (on) Color(0xFFFFE3AE) else Hue.cream, RoundedCornerShape(10.dp)).border(1.dp, if (on) Hue.go else Hue.ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp)).padding(horizontal = 11.dp, vertical = 7.dp), Alignment.Center) {
    Geo(remember(text) { tinted(text) }, style = display(size.sp, Hue.ink)) }

private val DIGITS = listOf("1 2 3 4 5 6", "7 8 9 0 . del")
/** A number is typed. [onDone] hears it once it can be read. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "cm", more: (@Composable () -> Unit)? = null, onDone: (Double) -> Unit) { val n = read(value)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Box(Modifier.heightIn(min = 52.dp).widthIn(min = 96.dp).background(Color.White, RoundedCornerShape(14.dp)).border(2.dp, Hue.go, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp).clearAndSetSemantics { contentDescription = if (value.isEmpty()) "Nothing written yet, in $unit" else "You wrote $value" }, Alignment.Center) {
            Geo(if (value.isEmpty()) "\u2003$unit" else "$value\u00A0$unit", style = display(24.sp, if (value.isEmpty()) Hue.ink.copy(alpha = 0.6f) else Hue.ink)) }
        Go("Done", n != null) { n?.let(onDone) }; more?.invoke() }
    for (row in DIGITS) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (key in row.split(' ')) Press({ onValue(typed(value, key)) }, Modifier.weight(1f).height(48.dp).semantics { contentDescription = if (key == "del") "rub out" else key }, color = if (key == "del") Color(0xFFFFE9CF) else Color.White, shape = RoundedCornerShape(13.dp)) { T(if (key == "del") "⌫" else key, display(23.sp, Hue.ink)) } } }
internal fun typed(value: String, key: String): String = when { key == "del" -> value.dropLast(1); value.length >= 6 -> value; key == "." -> if ('.' in value) value else if (value.isEmpty()) "0." else "$value."; value == "0" -> key; else -> value + key }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
