package org.navgurukul.geometry.g28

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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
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

// What every screen of this topic stands on: words, the scene, and what the thumb can reach.

private val QUOTED = Regex("(?<![\\p{L}\\d])([hrs]?)'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
/** 'Quoted' words are coloured by what they mean: h'…' the corner at the middle (home), r'…' the corner on the rim, s'…' the piece of rim that is seen. Plain quotes are only strong. */
internal fun tinted(text: String, light: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(Regex("([\\d½]) (m|cm|gaps?)(?![\\p{L}\\d])"), "$1\u00A0$2").replace(Regex("(?<![\\p{L}\\d])(\\d?[ab]) ([−+]) (\\d?[ab])(?![\\p{L}\\d])"), "$1\u00A0$2\u00A0$3")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); val c = when (m.groupValues[1]) { "h" -> if (light) Hue.homeLight else Hue.home; "r" -> if (light) Hue.rimLight else Hue.rim; "s" -> if (light) Hue.goldLight else Hue.goldDark; else -> if (light) Color(0xFF9FE8DE) else Hue.go }
        withStyle(SpanStyle(color = c, fontWeight = FontWeight.Bold)) { append(m.groupValues[2]) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, Hue.ink, FontWeight.SemiBold), light: Boolean = false) = Geo(remember(text, light) { tinted(text, light) }, modifier, style)

/** [high] keeps room for the fullest buttons of a scene, so the figure stays where it is while they change. */
@Composable
internal fun Place(say: String, ground: @Composable () -> Unit, light: Boolean = false, high: Int = 72, lines: Int = 2, bench: Color? = null, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) {
    val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFFFF9EE) else Hue.ink
    Box(Modifier.fillMaxSize()) { Box(Modifier.matchParentSize().graphicsLayer {}) { ground() } // in a layer of its own: a moving scene does not draw the ground again
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (25 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Tell(say, style = sans(19.sp, ink, FontWeight.SemiBold), light = light) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = scene)
            Column(Modifier.fillMaxWidth().let { if (bench == null) it else it.background(bench) }.heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** A sum between the two buttons that change it. With big letters it stands above them, so that the pair stays together. */
@Composable internal fun Flank(left: @Composable () -> Unit, right: @Composable () -> Unit, sum: @Composable () -> Unit) { if (LocalDensity.current.fontScale > 1.15f) { Reach(sum); Reach { left(); right() } } else Reach { left(); sum(); right() } }
/** A block of wood: a face, and its lower edge showing. */
private fun Modifier.block(face: Color, edge: Color) = drawBehind { val r = CornerRadius(11.dp.toPx()); drawRoundRect(edge, Offset.Zero, size, r); drawRoundRect(face, Offset.Zero, Size(size.width, size.height - 3.5.dp.toPx()), r) }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 52.dp), color = Color.Transparent, shape = RoundedCornerShape(11.dp), border = null, enabled = enabled) {
    Box(Modifier.heightIn(min = 52.dp).block(if (enabled) Hue.go else Color(0xFFD5CCBD), if (enabled) Hue.goDark else Color(0xFFB5AA98)).padding(horizontal = 24.dp, vertical = 11.dp), Alignment.Center) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF5F564A))) } }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) { val side = if (LocalDensity.current.fontScale > 1.15f) 10.dp else 14.dp // three short ones still fit side by side
    Press(onClick, modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = Color.Transparent, shape = RoundedCornerShape(11.dp), border = null, enabled = enabled) {
        Box(Modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).block(if (on) Color(0xFFBFE8E0) else if (enabled) Hue.cream else Color(0xFFE3DACA), if (on) Hue.go else Color(0xFFCDB68F)).padding(horizontal = side, vertical = 11.dp), Alignment.Center) {
            Geo(remember(text) { tinted(text) }, style = sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.55f), FontWeight.SemiBold, TextAlign.Center)) } } }
/** A sum that appears because of what was done. */
@Composable internal fun Sum(text: String, size: Int = 18, color: Color = Hue.ink, on: Boolean = false) = Box(Modifier.background(if (on) Color(0xFFFFE7A8) else Hue.snow, RoundedCornerShape(8.dp)).border(1.5.dp, if (on) Hue.gold else Hue.ink.copy(alpha = 0.16f), RoundedCornerShape(8.dp)).padding(horizontal = 11.dp, vertical = 7.dp)) { Geo(remember(text) { tinted(text) }, style = display(size.sp, color)) }

/** Number blocks for a corner's size. What is typed stands in the figure itself; [onDone] hears it. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "°", more: (@Composable () -> Unit)? = null, onDone: (String) -> Unit) {
    if (more != null) Reach { more() }
    fun key(c: String): @Composable (Modifier) -> Unit = { m -> Press({ onValue(typed(value, c)) }, m.height(50.dp).semantics { contentDescription = if (c == "del") "rub out" else c }, color = Color.Transparent, shape = RoundedCornerShape(10.dp), border = null) { Box(Modifier.fillMaxSize().block(if (c == "del") Color(0xFFEBD9B4) else Hue.snow, Color(0xFFCDB68F)), Alignment.Center) { T(if (c == "del") "⌫" else c, display(23.sp, Hue.ink)) } } }
    Row(Modifier.fillMaxWidth().semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value$unit" }, Arrangement.spacedBy(6.dp)) { for (c in listOf("1", "2", "3", "4", "5", "del")) key(c)(Modifier.weight(1f)) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (c in listOf("6", "7", "8", "9", "0")) key(c)(Modifier.weight(1f)); val ok = value.isNotEmpty()
        Press({ onDone(value) }, Modifier.weight(1.45f).height(50.dp), color = Color.Transparent, shape = RoundedCornerShape(10.dp), border = null, enabled = ok) { Box(Modifier.fillMaxSize().block(if (ok) Hue.go else Color(0xFFD5CCBD), if (ok) Hue.goDark else Color(0xFFB5AA98)), Alignment.Center) { T("Done", display(19.sp, if (ok) Color.White else Color(0xFF5F564A))) } } } }
internal fun typed(value: String, key: String): String = when { key == "del" -> value.dropLast(1); value.length >= 3 -> value; value == "0" -> key; else -> value + key }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
