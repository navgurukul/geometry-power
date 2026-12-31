package org.navgurukul.geometry.g29

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

// What every screen here stands on: the words above, the scene, and what the thumb can reach.

private val QUOTED = Regex("(?<![\\p{L}\\d])([prq]?)'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val UNITS = Regex("([\\d½]) (m|cm|mm)(?![\\p{L}\\d])")
/** 'Quoted' words are coloured by what they mean: p'…' the path of what was let go, r'…' the rib or spoke, q'…' the square corner between them. Plain quotes are only strong. */
internal fun tinted(text: String, light: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(UNITS, "$1\u00A0$2")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); val c = when (m.groupValues[1]) { "p" -> if (light) Hue.pathLight else Hue.pathDark; "r" -> if (light) Hue.ribLight else Hue.ribDark; "q" -> if (light) Hue.squareLight else Hue.squareDark; else -> if (light) Color(0xFFFFB3B8) else Hue.clothDark }
        withStyle(SpanStyle(color = c, fontWeight = FontWeight.Bold)) { append(m.groupValues[2]) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, Hue.ink, FontWeight.SemiBold), light: Boolean = false) = Geo(remember(text, light) { tinted(text, light) }, modifier, style)

/** [high] keeps room for the fullest buttons of a scene, so the figure stays where it is while they change. */
@Composable
internal fun Place(say: String, ground: @Composable () -> Unit, light: Boolean = false, high: Int = 72, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) {
    val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFF6FAFF) else Hue.ink
    Box(Modifier.fillMaxSize()) { ground()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (25 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Tell(say, style = sans(19.sp, ink, FontWeight.SemiBold), light = light) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

private val STITCH = PathEffect.dashPathEffect(floatArrayOf(9f, 9f))
/** The one main action: a piece of umbrella cloth with a stitched hem. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 52.dp), color = if (enabled) Hue.cloth else Color(0xFFD3D7DC), shape = CircleShape, border = null, enabled = enabled) {
    Box(Modifier.heightIn(min = 52.dp).drawBehind { if (enabled) { val m = 4.5.dp.toPx(); drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(size.height), style = Stroke(1.3.dp.toPx(), pathEffect = STITCH)) } }.padding(horizontal = 26.dp, vertical = 11.dp), Alignment.Center) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF555C66))) } }
/** A quieter choice. [icon] draws a small picture before the words, or alone when there are none. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, icon: (DrawScope.() -> Unit)? = null, wide: Int = 26, onClick: () -> Unit) =
    Press(onClick, modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFE3C2) else if (enabled) Color.White else Color(0xFFE1E6EA), shape = RoundedCornerShape(18.dp), border = if (on) Hue.rib else Color(0xFFA9BAC4), borderWidth = if (on) 2.5.dp else 1.5.dp, enabled = enabled) {
        Row(Modifier.padding(horizontal = if (text.isEmpty()) 8.dp else 14.dp, vertical = if (icon != null && wide > 30) 6.dp else 11.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { if (icon != null) Canvas(Modifier.size(wide.dp)) { icon() }
            // Our own words for the button are enough: an arrow would be read out as "to" after them.
            if (text.isNotEmpty()) Geo(remember(text) { tinted(text) }, if (says == null) Modifier else Modifier.clearAndSetSemantics { }, style = sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.55f), FontWeight.SemiBold, TextAlign.Center)) } }
/** Something that can be written now, because of what was done. */
@Composable internal fun Sum(text: String, size: Int = 18, on: Boolean = false) = Box(Modifier.background(if (on) Hue.squareWash else Color.White, RoundedCornerShape(10.dp)).border(1.5.dp, if (on) Hue.square else Hue.ink.copy(alpha = 0.16f), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) { Geo(remember(text) { tinted(text) }, style = display(size.sp, Hue.ink)) }

/** Number keys. What is typed stands in the figure itself; [onDone] hears it. [root] adds the sign √, [point] a point, for lengths. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "°", root: Boolean = false, point: Boolean = root, done: String = "Done", more: (@Composable () -> Unit)? = null, onDone: (String) -> Unit) {
    if (more != null) Reach { more() }
    fun key(c: String): @Composable (Modifier) -> Unit = { m -> Press({ if (c == "del" || unit != "°" || value.length < 3) onValue(typed(value, c)) }, m.height(48.dp).semantics { contentDescription = if (c == "del") "rub out" else if (c == "√") "root" else if (c == ".") "point" else c }, color = if (c in "√.del") Color(0xFFDCE7EE) else Color.White, shape = RoundedCornerShape(14.dp), border = Color(0xFFB9C8D1)) { if (c == "√") Geo(c, style = display(22.sp, Hue.ink)) else T(if (c == "del") "⌫" else c, display(22.sp, Hue.ink)) } }
    Row(Modifier.fillMaxWidth().semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value" + if (unit == "°") unit else " $unit" }, Arrangement.spacedBy(6.dp)) { for (c in listOf("1", "2", "3", "4", "5", "del")) key(c)(Modifier.weight(1f)) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (c in listOf("6", "7", "8", "9", "0") + listOfNotNull("√".takeIf { root }, ".".takeIf { point })) key(c)(Modifier.weight(1f)); val ok = value.any { it.isDigit() }
        Press({ onDone(value) }, Modifier.weight(if (root) 1.7f else 1.5f).height(48.dp), color = if (ok) Hue.cloth else Color(0xFFD3D7DC), shape = RoundedCornerShape(24.dp), border = null, enabled = ok) { T(done, display(18.sp, if (ok) Color.White else Color(0xFF555C66))) } } }
internal fun typed(value: String, key: String): String = when { key == "del" -> value.dropLast(1); value.length >= 6 -> value; key == "." && ("." in value || value.isEmpty() || !value.last().isDigit()) -> value; key == "√" && "√" in value -> value; value == "0" && key != "." -> key; else -> value + key }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
