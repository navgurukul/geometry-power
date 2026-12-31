package org.navgurukul.geometry.g34

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans
import kotlin.math.roundToInt

// What every screen of this topic stands on. Everything here is made of glass and brass; each way in is made somewhere else, in its own air.

/** The air of one place: above and below, writing, the colour of 'quoted' words, and the three glasses as words. */
internal class Air(val high: Color, val low: Color, val ink: Color, val hot: Color, val red: Color, val blue: Color, val yellow: Color) { val dark = ink.red > 0.6f
    companion object {
        /** The lamp maker's bench, a warm lamp over soot-black wood. */ val BENCH = Air(Color(0xFF34211B), Color(0xFF120A0A), Color(0xFFFFF0DC), Color(0xFFFFC56B), Color(0xFFFF8A78), Color(0xFF8DBBFF), Color(0xFFFFD04F))
        /** A drinks counter with rose tiles. */ val COUNTER = Air(Color(0xFFFFE3EA), Color(0xFFF2AFC3), Color(0xFF47102C), Color(0xFFA30D4F), Color(0xFFB3202C), Color(0xFF0B4F9C), Color(0xFF7A4600))
        /** Squared paper on a lime-washed table. */ val TABLE = Air(Color(0xFFF4F8CF), Color(0xFFCFDD84), Color(0xFF2B3310), Color(0xFF8A0F68), Color(0xFF8A0F68), Color(0xFF0B4F9C), Color(0xFF6B4A00))
        /** The tinsmith's brick wall. */ val BRICK = Air(Color(0xFF93412F), Color(0xFF511B16), Color(0xFFFFF3E6), Color(0xFFFFD27A), Color(0xFFFFB3A1), Color(0xFFB9DAFF), Color(0xFFFFD04F))
        /** A camp under a wide sky. */ val CAMP = Air(Color(0xFF8CCBEA), Color(0xFFF2E3B3), Color(0xFF12293B), Color(0xFF8C1D0B), Color(0xFF9E1B12), Color(0xFF0A3F86), Color(0xFF6B4400))
        /** Night-blue velvet, ivory solids. */ val VELVET = Air(Color(0xFF2A3C93), Color(0xFF111A4C), Color(0xFFF7F4FF), Color(0xFFFFB9A6), Color(0xFFFFB9A6), Color(0xFFA8D2FF), Color(0xFFFFE08A))
        /** The bell tower's sandstone. */ val TOWER = Air(Color(0xFFF6DEB2), Color(0xFFCC945A), Color(0xFF38200B), Color(0xFF8C1F0A), Color(0xFF9E1B12), Color(0xFF0A4A83), Color(0xFF6B4400)) } }

private val QUOTED = Regex("(?<![\\p{L}\\d])([rby]?)'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val UNITS = Regex("(\\d|π) (cm|m|ml|litres|discs)(?![\\p{L}\\d])")
/** 'Quoted' words glow; r'…', b'…' and y'…' take the colour of that glass. A number stays with its unit. */
internal fun tinted(text: String, air: Air): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(UNITS, "$1\u00A0$2")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); withStyle(SpanStyle(color = when (m.groupValues[1]) { "r" -> air.red; "b" -> air.blue; "y" -> air.yellow; else -> air.hot }, fontWeight = FontWeight.Bold)) { append(m.groupValues[2]) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, air: Air, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, air.ink, FontWeight.SemiBold)) = Geo(remember(text, air) { tinted(text, air) }, modifier, style)

/** Words on top, the work in the middle, what the thumb can reach below. [high] keeps room for the fullest buttons, so that the work stays put while they change. */
@Composable
internal fun Place(say: String, air: Air, high: Int = 72, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    Box(Modifier.fillMaxSize().background(remember(air) { Brush.verticalGradient(listOf(air.high, air.low)) })) { Column(Modifier.fillMaxSize()) {
        Box(Modifier.zIndex(1f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (25 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Tell(say, air) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.zIndex(1f).fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())
@Composable internal fun px(v: Dp = 1.dp): Float = with(LocalDensity.current) { v.toPx() }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

private val PLATE = RoundedCornerShape(12.dp)
private val ENGRAVED = Color(0xFF3B2404)
/** The one main action: a brass plate held by two rivets. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(onClick, modifier, color = if (enabled) Color(0xFFE9A93A) else Color(0xFFC9BBA2), shape = PLATE, border = if (enabled) Color(0xFFFFDF9A) else Color(0xFFDDD3C2), borderWidth = 1.5.dp, enabled = enabled) {
    Box(Modifier.heightIn(min = 52.dp).drawBehind { val c = if (enabled) Color(0xFF8A5A0C) else Color(0xFF9B8F7B); for (x in listOf(10.dp.toPx(), size.width - 10.dp.toPx())) { drawCircle(c, 3.dp.toPx(), Offset(x, size.height / 2)); drawCircle(Color(0x66FFFFFF), 1.2.dp.toPx(), Offset(x - 0.8.dp.toPx(), size.height / 2 - 0.9.dp.toPx())) } }.padding(horizontal = 26.dp, vertical = 9.dp), Alignment.Center) { T(text, display(21.sp, if (enabled) ENGRAVED else Color(0xFF5B5140))) } }
/** A quieter choice: a glass plate. */
@Composable internal fun Soft(text: String, air: Air, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, tight: Boolean = false, onClick: () -> Unit) { val ink = if (on) ENGRAVED else air.ink.copy(alpha = if (enabled) 1f else 0.62f)
    Press(onClick, modifier.let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFD98A) else if (air.dark) Color(if (enabled) 0x2EFFFFFF else 0x14FFFFFF) else Color(if (enabled) 0xD9FFFFFF else 0x59FFFFFF), shape = PLATE, border = if (on) Color(0xFFB87A10) else air.ink.copy(alpha = if (enabled) 0.34f else 0.16f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Box(Modifier.heightIn(min = 48.dp).then(if (tight) Modifier.fillMaxWidth() else Modifier.widthIn(min = 50.dp)).padding(horizontal = if (tight) 3.dp else 14.dp, vertical = 9.dp), Alignment.Center) { Geo(AnnotatedString(text), style = sans(17.sp, ink, FontWeight.SemiBold, TextAlign.Center)) } } }
/** What was done, in numbers: it grows as the finger works. */
@Composable internal fun Sum(text: String, air: Air, modifier: Modifier = Modifier, size: Int = 19) = Box(modifier.background(if (air.dark) Color(0x24FFFFFF) else Color(0xA6FFFFFF), PLATE).border(1.dp, air.ink.copy(alpha = 0.12f), PLATE).padding(horizontal = 12.dp, vertical = 6.dp)) { Geo(remember(text, air) { tinted(text, air) }, style = display(size.sp, air.ink)) }

/** How many times one thing goes into another, from 1½ to 5 in halves: pull along a row of the things themselves, and they fill. */
@Composable internal fun Bet(value: Double, word: String, air: Air, icon: DrawScope.(at: Offset, r: Float, full: Boolean) -> Unit, onValue: (Double) -> Unit) { val set = { v: Double -> onValue(((v * 2).roundToInt() / 2.0).coerceIn(1.5, 5.0)) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
        T(if (value == 0.0) "?" else "${halves(value)} $word", display(22.sp, if (value == 0.0) air.ink.copy(alpha = 0.75f) else air.ink))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Soft("−", air, enabled = value > 1.5, says = "Half less") { set(value - 0.5) }
            BoxWithConstraints(Modifier.weight(1f).height(52.dp)) { val w = constraints.maxWidth.toFloat(); fun at(x: Float) = (x / w * 5).toDouble() + 0.2
                Canvas(Modifier.fillMaxSize().testTag("bet").semantics { contentDescription = if (value == 0.0) "How many $word? Nothing said yet" else "${halves(value)} $word"; progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..5f, 9); setProgress { set(it.toDouble()); true } }.finger({ set(at(it.x)); true }, { p, _ -> set(at(p.x)) })) { val one = size.width / 5
                    for (i in 0 until 5) { val c = Offset((i + 0.5f) * one, size.height / 2); val r = minOf(one * 0.42f, size.height * 0.44f); icon(c, r, false); val part = (value - i).coerceIn(0.0, 1.0).toFloat(); if (part > 0f) clipRect(c.x - r * 1.2f, 0f, c.x - r * 1.2f + 2.4f * r * part, size.height) { icon(c, r, true) } } } }
            Soft("+", air, enabled = value < 5, says = "Half more") { set(if (value == 0.0) 1.5 else value + 0.5) } } } }
internal fun halves(v: Double): String { val n = v.toInt(); return if (v == n.toDouble()) "$n" else if (n == 0) "½" else "$n½" }

private val KEYS = listOf(listOf("1", "2", "3", "4", "5"), listOf("6", "7", "8", "9", "0"), listOf("π", "/", ".", "del"))
/** How much room [Keys] take. */ internal const val KEYS_HIGH = 236
/** Number keys as enamel tiles, with π and the sign for a share. */
@Composable internal fun Keys(value: String, air: Air, unit: String, onValue: (String) -> Unit, hint: String?, onHint: () -> Unit, onDone: () -> Unit) {
    fun press(k: String) = onValue(if (k == "del") value.dropLast(1) else if (value.length >= 9) value else if (value == "0" && k[0].isDigit()) k else value + k)
    @Composable fun key(k: String, m: Modifier) = Press({ press(k) }, m.height(48.dp).semantics { contentDescription = when (k) { "del" -> "rub out"; "π" -> "pi"; "/" -> "over"; "." -> "point"; else -> k } }, color = if (k[0].isDigit()) Color(0xFFFFFCF4) else Color(0xFFF3DFB8), shape = RoundedCornerShape(10.dp), border = Color(0x33000000)) { if (k == "π") Geo(AnnotatedString("π"), style = display(22.sp, ENGRAVED)) else T(if (k == "del") "⌫" else k, display(22.sp, ENGRAVED)) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(52.dp).background(if (air.dark) Color(0x24FFFFFF) else Color(0xCCFFFFFF), PLATE).border(1.5.dp, air.ink.copy(alpha = 0.5f), PLATE).padding(horizontal = 12.dp).semantics(mergeDescendants = true) { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $unit" }, Alignment.CenterEnd) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Geo(AnnotatedString(value.ifEmpty { "?" }), style = display(24.sp, if (value.isEmpty()) air.ink.copy(alpha = 0.6f) else air.ink)); T(unit, sans(16.sp, air.ink, FontWeight.SemiBold)) } }
            if (hint != null) Soft(hint, air, onClick = onHint)
            Go("Done", enabled = value.isNotEmpty(), onClick = onDone) }
        for (r in KEYS) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (k in r) key(k, Modifier.weight(1f)) } } }

/** Runs from 0 to 1 whenever [key] changes to something, and stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int, delay: Int = 0): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, delay, FastOutSlowInEasing)) }; return a.asState() }
