package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

// What every screen of this topic stands on. One day at a vegetable market: each way in has its own hour, and so its own light.

/** The light of one hour: ground above and below, writing, and the three colours words can have. */
internal class Hour(val high: Color, val low: Color, val ink: Color, val cut: Color, val fold: Color, val hot: Color) { val dark = ink.red > 0.6f
    companion object {
        val DAWN = Hour(Color(0xFF17404D), Color(0xFF0A1C27), Color(0xFFFFF4DF), Color(0xFFFF8D78), Color(0xFF86E0C8), Color(0xFFFFC95C))
        val MORNING = Hour(Color(0xFFE3EFF4), Color(0xFFBFD8E2), Color(0xFF1B2C37), Color(0xFFBF2A1C), Color(0xFF07665E), Color(0xFF8A3F00))
        val BENCH = Hour(Color(0xFF23735E), Color(0xFF134636), Color(0xFFF7FFF3), Color(0xFFFFA08D), Color(0xFFFFE27A), Color(0xFFFFD35C))
        val NOON = Hour(Color(0xFFFFF5D8), Color(0xFFFFDC97), Color(0xFF39270F), Color(0xFFB8281B), Color(0xFF07665E), Color(0xFF9A3E00))
        val CLAY = Hour(Color(0xFFFAE7D8), Color(0xFFEAC0A1), Color(0xFF3A1F17), Color(0xFFB3261A), Color(0xFF07605A), Color(0xFF2E3192))
        val GLASS = Hour(Color(0xFFF0F8F1), Color(0xFFC6DFD0), Color(0xFF17322B), Color(0xFFBF2A1C), Color(0xFF07665E), Color(0xFF7A3D00))
        val DIWALI = Hour(Color(0xFF1C1440), Color(0xFF4C2050), Color(0xFFFFF3DF), Color(0xFFFF9C8A), Color(0xFF9FE3D4), Color(0xFFFFCE58)) } }

private val QUOTED = Regex("(?<![\\p{L}\\d])([cf]?)'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
/** 'Quoted' words glow; c'…' is the colour of a cut, f'…' of a fold. A number stays with its unit. */
internal fun tinted(text: String, hour: Hour): AnnotatedString = buildAnnotatedString { var at = 0; val said = text.replace(Regex("(\\d) (cm|cuts?|folds?|crates?)(?![\\p{L}\\d])"), "$1\u00A0$2").replace(Regex("(\\d'?) to go"), "$1\u00A0to\u00A0go")
    for (m in QUOTED.findAll(said)) { append(said.substring(at, m.range.first)); withStyle(SpanStyle(color = when (m.groupValues[1]) { "c" -> hour.cut; "f" -> hour.fold; else -> hour.hot }, fontWeight = FontWeight.Bold)) { append(m.groupValues[2]) }; at = m.range.last + 1 }
    append(said.substring(at)) }
@Composable internal fun Tell(text: String, hour: Hour, modifier: Modifier = Modifier, style: TextStyle = sans(19.sp, hour.ink, FontWeight.SemiBold)) = Geo(remember(text, hour) { tinted(text, hour) }, modifier, style)

/** Words on top, the work in the middle, and what the thumb can reach below. The scene may paint past its edges, under the words. [high] keeps room for the fullest buttons, so the scene stays put while they change. */
@Composable
internal fun Place(say: String, hour: Hour, high: Int = 72, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    Box(Modifier.fillMaxSize().background(remember(hour) { Brush.verticalGradient(listOf(hour.high, hour.low)) })) { Column(Modifier.fillMaxSize()) {
        Box(Modifier.zIndex(1f).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (25 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.TopStart) { Tell(say, hour) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.zIndex(1f).fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } }
internal fun Constraints.box() = Size(maxWidth.toFloat(), maxHeight.toFloat())

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

/** Buttons are card labels with their corners snipped off, a thick lower edge showing. */
private val SNIP = CutCornerShape(9.dp)
private val INK = Color(0xFF2B1B05); private val PALE = Color(0xFF5E5546)
@Composable private fun Label(onClick: () -> Unit, face: Color, edge: Color, modifier: Modifier, enabled: Boolean, inside: @Composable () -> Unit) = Press(onClick, modifier, color = edge, shape = SNIP, border = null, enabled = enabled) {
    Box(Modifier.padding(bottom = 3.5.dp).background(face, SNIP), Alignment.Center) { inside() } }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, wide: Boolean = false, onClick: () -> Unit) = Label(onClick, if (enabled) Color(0xFFFFB727) else Color(0xFFD8CDB9), if (enabled) Color(0xFFC57A00) else Color(0xFFB4A88F), modifier, enabled) {
    Box((if (wide) Modifier.fillMaxWidth() else Modifier).heightIn(min = 50.dp).padding(horizontal = 24.dp, vertical = 9.dp), Alignment.Center) { T(text, display(21.sp, if (enabled) INK else PALE)) } }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Label(onClick, if (on) Color(0xFFFFE394) else if (enabled) Color(0xFFF6E6CB) else Color(0xFFDDD3C2), if (on) Color(0xFF9A5B00) else if (enabled) Color(0xFFC29F6C) else Color(0xFFB8AC97), modifier.let { m -> if (says == null) m else m.semantics { contentDescription = says } }, enabled) {
        Box(Modifier.heightIn(min = 46.dp).widthIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 9.dp), Alignment.Center) { Geo(AnnotatedString(text), style = sans(17.sp, if (enabled) INK else PALE, FontWeight.SemiBold, TextAlign.Center)) } }

/** What was done, in numbers: it grows as the finger works. */
@Composable internal fun Sum(text: String, hour: Hour, modifier: Modifier = Modifier, size: Int = 19) = Box(modifier.background(if (hour.dark) Color(0x33FFFFFF) else Color(0xB3FFFFFF), SNIP).padding(horizontal = 12.dp, vertical = 6.dp)) { Geo(remember(text, hour) { tinted(text, hour) }, style = display(size.sp, hour.ink)) }

/** A row of tape strips: pull along it, or tap, to say a number. */
@Composable internal fun Tally(most: Int, value: Int, word: String, hour: Hour, onValue: (Int) -> Unit) { val d = LocalDensity.current; val set = { v: Int -> onValue(v.coerceIn(1, most)) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        T(if (value == 0) "?" else "$value $word", display(24.sp, if (value == 0) hour.ink.copy(alpha = 0.7f) else hour.ink))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Pick("−", enabled = value > 1, says = "One less") { set(value - 1) }
            BoxWithConstraints(Modifier.weight(1f).height(52.dp)) { val w = constraints.maxWidth.toFloat(); val at = { x: Float -> (x / w * most).toInt() + 1 }
                Canvas(Modifier.fillMaxSize().testTag("tally").semantics { contentDescription = if (value == 0) "How many $word? Nothing said yet" else "$value $word"; progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..most.toFloat(), most - 1); setProgress { set(it.roundToInt()); true } }
                    .finger({ set(at(it.x)); true }, { p, _ -> set(at(p.x)) })) { val gap = 3.dp.toPx(); val one = size.width / most
                    for (i in 0 until most) { val on = i < value; val h = size.height * if (on) 0.82f else 0.56f; drawRoundRect(if (on) hour.hot else hour.ink.copy(alpha = 0.22f), Offset(i * one + gap / 2, (size.height - h) / 2), Size(one - gap, h), CornerRadius(with(d) { 3.dp.toPx() })) } } }
            Pick("+", enabled = value < most, says = "One more") { set(value + 1) } } } }

/** Card number keys. [more] stands above them. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "", length: Boolean = false, onDone: (String) -> Unit) {
    val rows = if (length) listOf(listOf("1", "2", "3", "4", "5", "√"), listOf("6", "7", "8", "9", "0", "."), listOf("+", "del")) else listOf(listOf("1", "2", "3", "4", "5"), listOf("6", "7", "8", "9", "0"))
    fun press(k: String) = onValue(if (k == "del") value.dropLast(1) else if (value.length >= if (length) 9 else 2) value else if (value == "0" && k[0].isDigit()) k else value + k)
    @Composable fun key(k: String, m: Modifier) = Press({ press(k) }, m.height(47.dp).semantics { contentDescription = when (k) { "del" -> "rub out"; "√" -> "root"; "." -> "point"; "+" -> "plus"; else -> k } }, color = Color(0xFFC29F6C), shape = SNIP, border = null) {
        Box(Modifier.fillMaxSize().padding(bottom = 3.dp).background(if (k[0].isDigit()) Color(0xFFFFF6E3) else Color(0xFFF3DDB5), SNIP), Alignment.Center) { if (k == "√") Geo(AnnotatedString("√"), style = display(22.sp, INK)) else T(if (k == "del") "⌫" else k, display(22.sp, INK)) } }
    Column(Modifier.fillMaxWidth().semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $unit" }, Arrangement.spacedBy(6.dp)) {
        for ((i, r) in rows.withIndex()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { for (k in r) key(k, Modifier.weight(1f)); if (!length) { if (i == 0) key("del", Modifier.weight(1f)) else Press({ onDone(value) }, Modifier.weight(1f).height(47.dp), color = if (value.isEmpty()) Color(0xFFB4A88F) else Color(0xFFC57A00), shape = SNIP, border = null, enabled = value.isNotEmpty()) { Box(Modifier.fillMaxSize().padding(bottom = 3.dp).background(if (value.isEmpty()) Color(0xFFD8CDB9) else Color(0xFFFFB727), SNIP), Alignment.Center) { T("OK", display(20.sp, if (value.isEmpty()) PALE else INK)) } } } else if (i == 2) Go("Done", enabled = value.isNotEmpty(), modifier = Modifier.weight(2.4f), wide = true) { onDone(value) } } } }

/** Runs from 0 to 1 whenever [key] changes to something, and stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int, delay: Int = 0): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, delay, FastOutSlowInEasing)) }; return a.asState() }
internal fun ease(t: Double): Double { val x = t.coerceIn(0.0, 1.0); return x * x * (3 - 2 * x) }
internal fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t
@Composable internal fun dp(v: Dp): Float = with(LocalDensity.current) { v.toPx() }
