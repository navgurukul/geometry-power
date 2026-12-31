package org.navgurukul.geometry.g38

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans

// The look of this topic. Each way in has a ground of its own; the keys are thick caps, like the buttons of a rover's remote control, and sink into their lips.

internal class Air(val top: Color, val low: Color, val ink: Color, val glow: Color, val go: Color, val goInk: Color, val cap: Color, val capInk: Color, val on: Color, val dark: Boolean) {
    val ground = Brush.verticalGradient(listOf(top, low)); val paper = lerp(top, low, 0.5f)
    /** A key that waits. Never see-through. */ val idle = lerp(low, ink, if (dark) 0.16f else 0.10f); val lip = lerp(cap, Color.Black, 0.28f); val goLip = lerp(go, Color.Black, 0.32f); val onLip = lerp(on, Color.Black, 0.3f)
}
internal object Airs {
    /** The sky over a small moon. */
    val night = Air(Color(0xFF12163A), Color(0xFF30306C), Color(0xFFF8F4E6), Color(0xFFFFC94D), Color(0xFFFF7A52), Color(0xFF2B0D05), Color(0xFFEDE7D6), Color(0xFF1C2048), Color(0xFFFFD98A), true)
    /** A hot noon over a town, seen from a kite. */
    val noon = Air(Color(0xFFD9F1EA), Color(0xFFA6DACF), Color(0xFF0E3B3C), Color(0xFFAF2F1E), Color(0xFFD9472B), Color(0xFFFFFFFF), Color(0xFFFFFBF0), Color(0xFF12383A), Color(0xFFFFDB8F), false)
    /** An empty hall in the morning. */
    val hall = Air(Color(0xFFE3E8FF), Color(0xFFB4C1F7), Color(0xFF1B2358), Color(0xFF9A2A6B), Color(0xFF3646B8), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF1B2358), Color(0xFFFFD98C), false)
    /** A sea chart under a lamp. */
    val sea = Air(Color(0xFF0D4C5B), Color(0xFF062C3A), Color(0xFFF1FBF6), Color(0xFFFFB199), Color(0xFFF4553D), Color(0xFFFFFFFF), Color(0xFFE6F4EE), Color(0xFF0B3541), Color(0xFFFFCDB8), true)
    /** Travelling day: a case on the grass. */
    val pack = Air(Color(0xFFF2F6D8), Color(0xFFCFE0A2), Color(0xFF26361A), Color(0xFF8A3B12), Color(0xFF7A4A24), Color(0xFFFFFFFF), Color(0xFFFFFDF2), Color(0xFF26361A), Color(0xFFFFD27A), false)
    /** Beside a brick wall. */
    val wall = Air(Color(0xFFE2ECF4), Color(0xFFB7CBDD), Color(0xFF2A1D1B), Color(0xFFA2331F), Color(0xFF2E5C86), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF2A1D1B), Color(0xFFFFD9A0), false)
    /** The radio room at night. */
    val radio = Air(Color(0xFF06211F), Color(0xFF0C3B36), Color(0xFFE8FFF5), Color(0xFFFFD45E), Color(0xFFFFB92E), Color(0xFF2A1B00), Color(0xFFD7F2E7), Color(0xFF08302B), Color(0xFFFFE08F), true)
    /** Floor tiles, for the third ground. */
    val tiles = Air(Color(0xFFFFF3DF), Color(0xFFFFDDAE), Color(0xFF3D2410), Color(0xFF8E2C6B), Color(0xFF8E2C6B), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF3D2410), Color(0xFFF3C6E2), false)
}
internal val LocalAir = compositionLocalOf { Airs.night }

/** The same words about a boy. */
internal fun String.his() = this.replace(Regex("(under|[Pp]ull|[Tt]urn|[Kk]eep|[Ss]end) her\\b"), "$1 him").replace(Regex("\\bshe\\b"), "he").replace(Regex("\\bShe\\b"), "He").replace(Regex("\\bher\\b"), "his").replace(Regex("\\bHer\\b"), "His")
/** Words on top, the scene in the middle, and what the thumb needs below. [high] keeps room for the fullest set of keys, so the scene stays where it is while they change. */
@Composable
internal fun Place(air: Air, say: String, under: String = "", high: Int = 116, back: DrawScope.() -> Unit = {}, boy: Boolean = false, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    CompositionLocalProvider(LocalAir provides air) { Box(Modifier.fillMaxSize().background(air.ground)) { Canvas(Modifier.fillMaxSize()) { back() }
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp).heightIn(min = (74 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Say(if (boy) say.his() else say, style = sans(19.sp, air.ink, FontWeight.SemiBold).copy(lineBreak = LineBreak.Heading), glow = air.glow); if (under.isNotEmpty()) Say(if (boy) under.his() else under, style = sans(16.sp, air.ink.copy(alpha = 0.86f)).copy(lineBreak = LineBreak.Heading), glow = air.glow) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Keys(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }

private val CAP = RoundedCornerShape(13.dp)
/** The lip a key stands on. */
private fun Modifier.lipped(lip: Color) = drawBehind { val h = 4.dp.toPx(); drawRect(lip, Offset(0f, size.height - h), Size(size.width, h)) }
/** The one main thing to do. While it waits it is flat, and the words above say what it waits for. */
@Composable internal fun Go(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) { val a = LocalAir.current; Press(onClick, modifier.heightIn(min = 54.dp), color = if (enabled) a.go else a.idle, shape = CAP, border = if (enabled) null else a.ink.copy(alpha = 0.35f), enabled = enabled) {
    Box(Modifier.let { if (enabled) it.lipped(a.goLip) else it }.padding(start = 22.dp, end = 22.dp, top = 11.dp, bottom = 14.dp), Alignment.Center) { T(text, display(20.sp, if (enabled) a.goInk else a.ink.copy(alpha = 0.74f))) } } }
/** A quieter key. */
@Composable internal fun Cap(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, modifier: Modifier = Modifier, size: Int = 17, sign: Tile? = null, onClick: () -> Unit) { val a = LocalAir.current
    Press(onClick, modifier.heightIn(min = 50.dp).widthIn(min = 48.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (!enabled) a.idle else if (on) a.on else a.cap, shape = CAP, border = if (on) a.glow else null, borderWidth = 2.dp, enabled = enabled) {
        Box(Modifier.let { if (enabled) it.lipped(if (on) a.onLip else a.lip) else it }.padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 14.dp), Alignment.Center) { val ink = if (enabled) a.capInk else a.ink.copy(alpha = 0.7f); if (sign != null) Turn(sign, ink) else Geo(remember(text, ink) { quoted(text, ink) }, style = sans(size.sp, ink, FontWeight.SemiBold, TextAlign.Center)) } } }
/** A move of a rover, drawn: straight on, or round a square corner first. */
@Composable internal fun Turn(t: Tile, ink: Color, wide: Int = 26) = Canvas(Modifier.size(wide.dp)) { val s = size.width / 26; val w = 3.6f * s; fun p(x: Float, y: Float) = Offset((if (t == Tile.LEFT) 26 - x else x) * s, y * s);
    fun l(a: Offset, b: Offset) = drawLine(ink, a, b, w, StrokeCap.Round)
    if (t == Tile.ON) { l(p(13f, 24f), p(13f, 3f)); l(p(13f, 3f), p(6f, 10f)); l(p(13f, 3f), p(20f, 10f)) } else { l(p(7f, 24f), p(7f, 9f)); l(p(7f, 9f), p(23f, 9f)); l(p(23f, 9f), p(16.5f, 2.5f)); l(p(23f, 9f), p(16.5f, 15.5f)) } }
/** A measure or a sum that has appeared because of what the hand did. */
@Composable internal fun Note(text: String, on: Boolean = false, says: String? = null, size: Int = 18) { val a = LocalAir.current; Box(Modifier.background(if (on) a.on else a.ink.copy(alpha = if (a.dark) 0.14f else 0.09f), RoundedCornerShape(9.dp)).padding(horizontal = 11.dp, vertical = 5.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }) {
    Geo(text, style = display(size.sp, if (on) a.capInk else a.ink)) } }

/** One walk of 100 m, with the square corner before it. */
@Composable internal fun Leg(t: Tile, size: Int = 18) { val a = LocalAir.current; Row(Modifier.background(a.ink.copy(alpha = if (a.dark) 0.14f else 0.09f), RoundedCornerShape(9.dp)).padding(horizontal = 11.dp, vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = "${t.says} 100 metres" }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (t != Tile.ON) Turn(t, a.glow, size + 3); Geo("100 m", style = display(size.sp, a.ink)) } }

/** Number keys, the line that is being written with its [unit], and the key that hands it in. */
@Composable internal fun ColumnScope.Digits(value: String, unit: String, go: String, onValue: (String) -> Unit, onGo: () -> Unit) { val a = LocalAir.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Box(Modifier.weight(1f).heightIn(min = 52.dp).background(a.cap, CAP).padding(horizontal = 12.dp).semantics(mergeDescendants = true) { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value $unit" }, Alignment.Center) { Geo(if (value.isEmpty()) "? $unit".trim() else if (unit == "°") "$value°" else "$value $unit".trim(), style = display((if (unit.length > 4) 19 else 23).sp, if (value.isEmpty()) a.capInk.copy(alpha = 0.6f) else a.capInk)) }
        Cap("⌫", says = "Rub out", enabled = value.isNotEmpty(), size = 20) { onValue(value.dropLast(1)) }; Go(go, value.isNotEmpty()) { onGo() } }
    for (row in listOf("12345", "67890")) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (c in row) Cap("$c", modifier = Modifier.weight(1f), size = 21) { onValue(if (value == "0") "$c" else if (value.length < 5) value + c else value) } } }

/** A ruler strip with one marker, for saying "about here" before one sees. Drag it, or press the keys at its ends. Empty until it is touched. */
@Composable internal fun Strip(says: String, value: Int?, range: IntRange, step: Int, unit: String, marks: Int, enabled: Boolean = true, onValue: (Int) -> Unit) { val a = LocalAir.current; val set = rememberGeo(); val style = display(18.sp, a.capInk); val small = sans(13.sp, a.ink)
    var wide by remember { mutableIntStateOf(1) }; val edge = with(LocalDensity.current) { 18.dp.toPx() }
    fun snap(v: Float) = ((v / step).roundToInt() * step).coerceIn(range.first, range.last)
    fun at(x: Float) = snap(range.first + (x - edge) / (wide - 2 * edge).coerceAtLeast(1f) * (range.last - range.first))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { val mid = snap((range.first + range.last) / 2f)
        Cap("−", says = "$says: less", enabled = enabled, size = 20) { onValue(value?.let { snap(it - step.toFloat()) } ?: mid) }
        Canvas(Modifier.weight(1f).height(66.dp).testTag("strip").semantics { contentDescription = says + if (value == null) ", not set" else ": $value$unit"; progressBarRangeInfo = ProgressBarRangeInfo((value ?: range.first).toFloat(), range.first.toFloat()..range.last.toFloat()); setProgress { v -> if (enabled) onValue(snap(v)); enabled } }
            .onSizeChanged { wide = it.width }.finger({ o -> if (enabled) onValue(at(o.x)); enabled }, { o, _ -> if (enabled) onValue(at(o.x)) })) {
            val m = 18.dp.toPx(); val w = size.width - 2 * m; val y = 44.dp.toPx(); fun x(v: Float) = m + w * (v - range.first) / (range.last - range.first)
            drawRoundRect(a.ink.copy(alpha = 0.16f), Offset(m - 10.dp.toPx(), y - 5.dp.toPx()), Size(w + 20.dp.toPx(), 10.dp.toPx()), CornerRadius(5.dp.toPx()))
            var v = range.first; while (v <= range.last) { drawLine(a.ink.copy(alpha = 0.7f), Offset(x(v.toFloat()), y - 5.dp.toPx()), Offset(x(v.toFloat()), y + 5.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round); geo(set, "$v", Offset(x(v.toFloat()), y + 14.dp.toPx()), small); v += marks }
            if (value != null) { val at = x(value.toFloat()); val b = set.set("$value$unit", style); val bx = at.coerceIn(b.w / 2 + 8.dp.toPx(), size.width - b.w / 2 - 8.dp.toPx()); drawLine(a.go, Offset(at, 24.dp.toPx()), Offset(at, y + 5.dp.toPx()), 3.dp.toPx(), StrokeCap.Round); drawCircle(a.go, 7.dp.toPx(), Offset(at, y))
                drawRoundRect(a.on, Offset(bx - b.w / 2 - 8.dp.toPx(), 0f), Size(b.w + 16.dp.toPx(), 26.dp.toPx()), CornerRadius(8.dp.toPx())); geo(set, "$value$unit", Offset(bx, 13.dp.toPx()), style) } }
        Cap("+", says = "$says: more", enabled = enabled, size = 20) { onValue(value?.let { snap(it + step.toFloat()) } ?: mid) } } }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** How the streets or the yard are turned for this learner's eye: only turned, so every corner and length stays as it is. */
internal class Tilted(val deg: Double, val look: Look) { fun to(p: P) = P.polar(p.len, p.dir + deg); fun back(p: P) = P.polar(p.len, p.dir - deg) }
internal fun tilted(stage: Stage): Tilted { val f = stage.pose().posing(SQUARE, stage.rng); val a = (f(SQUARE[1]) - f(SQUARE[0])).dir; val deg = ((a % 90) + 90) % 90; val lean = if (deg > 45) deg - 90 else deg; val t = Tilted(lean, Look()); return Tilted(lean, Look.of(SQUARE.map { t.to(it) })) }
private val SQUARE = listOf(P(-1, -1), P(1, -1), P(1, 1), P(-1, 1))
internal fun Size.at(x: Float, y: Float) = Offset(width * x, height * y)
/** A thing that is not a key but can be pressed all the same. */
internal fun Modifier.tappable(says: String, onTap: () -> Unit) = this.semantics(mergeDescendants = true) { contentDescription = says }.clickable(onClick = onTap)
