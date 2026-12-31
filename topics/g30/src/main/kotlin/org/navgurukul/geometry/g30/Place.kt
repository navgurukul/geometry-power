package org.navgurukul.geometry.g30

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans

// An old palace: red sandstone, white marble, green shutters, brass, and paper to work on. Every screen of this topic stands here.

internal object Hue {
    val wallTop = Color(0xFF93413A); val wallLow = Color(0xFF6A2A30); val joint = Color(0xFF4E1D24)
    val marble = Color(0xFFF6ECDF); val marbleShade = Color(0xFFD8C3AE); val night = Color(0xFF2A2342); val glow = Color(0xFFFFC64A); val glowPale = Color(0xFFFFE9AE)
    val shutter = Color(0xFF167C72); val shutterDark = Color(0xFF0C5049)
    val paper = Color(0xFFFFFAEE); val paperBack = Color(0xFFEFDFC2); val paperEdge = Color(0xFFD9C29B)
    val ink = Color(0xFF25264E); val soft = Color(0xFF6D6A86)
    /** A swing from the first pin, and one from the second. */
    val one = Color(0xFFB3322A); val two = Color(0xFF1C63A8); val lath = Color(0xFF0E6F64); val guess = Color(0xFF8A6A3A)
    val brass = Color(0xFFDDA743); val brassPale = Color(0xFFF6D98F); val brassDark = Color(0xFF7F5514); val steel = Color(0xFF8D96A3)
    val go = Color(0xFFFFC64A); val cream = Color(0xFFFFF7EA); val miss = Color(0xFFCB2B66); val good = Color(0xFF1C7A3E)
    val goldText = Color(0xFFFFDE86); val seaText = Color(0xFFA6EFE2); val roseText = Color(0xFFFFC9C0); val skyText = Color(0xFFBFE0FF)
}

private val QUOTED = Regex("(?<![\\p{L}\\d])'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val LATHS = Regex("\\b(laths?|lines?|straight|halves|halfway|square-on|folds?|folded|middle|along)\\b|⟂|∠", RegexOption.IGNORE_CASE)
private val UNIT = Regex("(\\d) (m|cm)(?![\\p{L}\\d])")
/** 'Quoted' words in the colour of what they mean: lines and the lath sea-green, 'red' and 'blue' as they say, everything the compass does gold. */
internal fun tinted(text: String, light: Boolean): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(UNIT, "$1\u00A0$2")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); val w = m.groupValues[1]
        val c = when { w.lowercase() == "red" -> if (light) Hue.roseText else Hue.one; w.lowercase() == "blue" -> if (light) Hue.skyText else Hue.two; LATHS.containsMatchIn(w) -> if (light) Hue.seaText else Hue.lath; else -> if (light) Hue.goldText else Color(0xFF8A4B00) }
        withStyle(SpanStyle(color = c, fontWeight = FontWeight.Bold)) { append(w) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, Hue.cream, FontWeight.SemiBold), light: Boolean = true) = Geo(remember(text, light) { tinted(text, light) }, modifier, style)

/** Blocks of sandstone, their joints just to be seen. */
@Composable internal fun Wall() { val brush = remember { Brush.verticalGradient(listOf(Hue.wallTop, Hue.wallLow)) }
    Canvas(Modifier.fillMaxSize()) { drawRect(brush); val h = 58.dp.toPx(); val w = 1.dp.toPx(); var y = h * 0.4f; var k = 0
        while (y < size.height) { drawLine(Hue.joint.copy(alpha = 0.34f), Offset(0f, y), Offset(size.width, y), w); drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y + w), Offset(size.width, y + w), w)
            for (i in 0..2) { val x = size.width * ((i + if (k % 2 == 0) 0.3f else 0.72f) / 2.4f); drawLine(Hue.joint.copy(alpha = 0.26f), Offset(x, y), Offset(x, y + h), w) }; y += h; k++ } } }

/** Words on top, the scene in the middle, and what the thumb needs below. [high] keeps room for the fullest row of buttons, so the scene stays where it is while they change. */
@Composable
internal fun Place(say: String, under: String = "", high: Int = 64, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    Box(Modifier.fillMaxSize()) { Wall()
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp).heightIn(min = ((25 * lines + 21) * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Tell(say); if (under.isNotEmpty()) Tell(under, style = sans(16.sp, Hue.cream.copy(alpha = 0.92f))) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(7.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main action, a brass plate with cut corners. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Hue.go else Color(0xFF8C5A56), shape = CutCornerShape(9.dp), border = if (enabled) Hue.brassPale else Color(0xFFA97A74), borderWidth = 2.dp, enabled = enabled) {
    T(text, display(20.sp, if (enabled) Hue.ink else Color(0xFFF3DCD5)), Modifier.padding(horizontal = 22.dp, vertical = 11.dp)) }
/** A quieter choice: a marble tile. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, tight: Boolean = false, onClick: () -> Unit) =
    Press(onClick, Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFE2A0) else if (enabled) Hue.cream else Color(0xFFCDB3A9), shape = CutCornerShape(7.dp), border = if (on) Hue.brassDark else Hue.marbleShade, borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Geo(remember(text) { tinted(text, false) }, Modifier.padding(horizontal = if (tight) 10.dp else 14.dp, vertical = 11.dp), sans(if (tight) 16.sp else 17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.62f), FontWeight.SemiBold, TextAlign.Center)) }
/** A fact that has appeared because of what the hand did. */
@Composable internal fun Sum(text: String, on: Boolean = false) = Box(Modifier.background(if (on) Color(0xFFFFE2A0) else Hue.cream, RoundedCornerShape(8.dp)).border(1.dp, if (on) Hue.brassDark else Hue.marbleShade, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp), Alignment.Center) { Geo(remember(text) { tinted(text, false) }, style = display(18.sp, Hue.ink)) }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
