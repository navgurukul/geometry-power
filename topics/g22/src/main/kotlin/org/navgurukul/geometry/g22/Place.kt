package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans

// What every screen of this topic stands on: a line of words, the scene, and what the thumb can reach.

private val QUOTED = Regex("(?<![\\p{L}\\d])'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})")
private val UNIT = Regex("(\\d) (m|cm|km|mm)(?![\\p{L}\\d])")
/** 'Quoted' words are bold and coloured. 'a:…', 'b:…' and 'c:…' take the colour of that side, everywhere the same. */
internal fun tinted(text: String, light: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; val t = text.replace(UNIT, "$1\u00A0$2")
    for (m in QUOTED.findAll(t)) { append(t.substring(at, m.range.first)); val w = m.groupValues[1]; val side = if (w.length > 2 && w[1] == ':' && w[0] in "abc") Side.entries["abc".indexOf(w[0])] else null
        withStyle(SpanStyle(color = if (side == null) (if (light) Hue.deepLight else Hue.deep) else if (light) side.light else side.ink, fontWeight = FontWeight.Bold)) { append(if (side == null) w else w.substring(2)) }; at = m.range.last + 1 }
    append(t.substring(at)) }

/** [high] keeps room for the fullest row of buttons of a scene, and the words for [lines], so that the figure stays put while they change. */
@Composable
internal fun Hall(say: String, ground: Brush, under: String = "", light: Boolean = false, lines: Int = 2, high: Int = 76, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) {
    val font = LocalDensity.current.fontScale; val ink = if (light) Hue.cream else Hue.ink
    Column(Modifier.fillMaxSize().background(ground)) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 8.dp).heightIn(min = (25 * lines * font + if (under.isEmpty()) 0f else 22 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Geo(remember(say, light) { tinted(say, light) }, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center))
            if (under.isNotEmpty()) Geo(remember(under, light) { tinted(under, light) }, style = sans(16.sp, ink.copy(alpha = 0.86f), align = TextAlign.Center)) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds(), content = scene)
        Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Ella.purple else Color(0xFFD5D2CB), shape = RoundedCornerShape(28.dp), border = null, enabled = enabled) {
    T(text, display(21.sp, if (enabled) Color.White else Color(0xFF605B52)), Modifier.padding(horizontal = 26.dp, vertical = 11.dp)) }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, onClick: () -> Unit) =
    Press(onClick, Modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFEBC4) else Color.White, shape = RoundedCornerShape(16.dp), border = if (on) Hue.syrup else Hue.ink.copy(alpha = 0.16f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Geo(remember(text) { tinted(text) }, Modifier.padding(horizontal = 11.dp, vertical = 12.dp), sans(17.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.42f), FontWeight.SemiBold, TextAlign.Center)) }
/** Help that may be had. It must not look like one of the answers beside it, so it is round and lilac. */
@Composable internal fun Nudge(onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 50.dp).semantics { contentDescription = "Give me a nudge" }, color = Ella.lilac, shape = RoundedCornerShape(25.dp), border = null) { T("Nudge", sans(16.sp, Hue.deep, FontWeight.Bold), Modifier.padding(horizontal = 16.dp, vertical = 13.dp).clearAndSetSemantics {}) }
/** A sum that appears because of what was done. */
@Composable internal fun Sum(text: String, light: Boolean = false, size: Int = 19) = Box(Modifier.background(if (light) Color(0x2EFFFFFF) else Color.White, RoundedCornerShape(14.dp)).border(1.dp, (if (light) Color.White else Hue.ink).copy(alpha = 0.12f), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp), Alignment.Center) {
    Geo(remember(text, light) { tinted(text, light) }, style = display(size.sp, if (light) Hue.cream else Hue.ink)) }

/** A small step at a tap, and one after another while it is held. */
@Composable internal fun Hold(text: String, says: String, enabled: Boolean = true, onStep: () -> Unit) { val go = latest(onStep); val can = latest(enabled)
    Box(Modifier.heightIn(min = 50.dp).widthIn(min = 56.dp).background(if (enabled) Color.White else Color(0xFFE2DDD2), RoundedCornerShape(16.dp)).border(1.dp, Hue.ink.copy(alpha = 0.16f), RoundedCornerShape(16.dp)).semantics { contentDescription = says; if (!enabled) disabled(); onClick { if (can.f) go.f(); true } }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (can.f) go.f(); var wait = 420L; while (can.f) { val up = withTimeoutOrNull(wait) { while (true) { val e = awaitPointerEvent(); if (e.changes.none { it.pressed }) break }; true }; if (up == true) break; go.f(); wait = 70L } } }, Alignment.Center) {
        T(text, display(if (text.length > 1) 18.sp else 24.sp, if (enabled) Hue.ink else Hue.ink.copy(alpha = 0.4f)), Modifier.padding(horizontal = if (text.length > 1) 12.dp else 0.dp).clearAndSetSemantics {}) } }

/** A number is typed: digits, a point, a root sign when [root], and rub out. [onDone] hears what was typed. */
@Composable internal fun Keys(value: String, onValue: (String) -> Unit, unit: String = "", root: Boolean = true, more: (@Composable () -> Unit)? = null, onDone: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Box(Modifier.heightIn(min = 52.dp).widthIn(min = 92.dp).background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Hue.syrup, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp).clearAndSetSemantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value" }, Alignment.Center) {
            Geo(value.ifEmpty { " " } + if (unit.isEmpty() || value.isEmpty()) "" else "\u00A0$unit", style = display(24.sp, Hue.ink)) }
        Go("Done", read(value) != null) { if (read(value) != null) onDone(value) }; more?.invoke() }
    for (row in if (root) listOf("1 2 3 4 5 6 √", "7 8 9 0 . del") else listOf("1 2 3 4 5 6", "7 8 9 0 . del")) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { for (k in row.split(' ')) Press({ onValue(typed(value, k)) }, Modifier.weight(1f).height(48.dp).semantics { contentDescription = if (k == "del") "rub out" else if (k == "√") "root" else k }, color = if (k == "del" || k == "√") Ella.lilac else Color.White, shape = RoundedCornerShape(14.dp)) {
        if (k == "√") Geo("√", style = display(23.sp, Hue.ink)) else T(if (k == "del") "⌫" else k, display(23.sp, Hue.ink)) } } }
internal fun typed(value: String, key: String): String { val last = value.substringAfterLast('√'); return when { key == "del" -> value.dropLast(1); key == "√" -> if ('√' in value) value else if (value == "0") "√" else "$value√"; key == "." -> if ('.' in last) value else value + if (last.isEmpty()) "0." else "."; last == "0" -> value.dropLast(1) + key; last.length >= 6 -> value; else -> value + key } }

/**
 * The kit's [fingerFor], but safe when the last move of a stroke ends a step and the finger is lifted at once: the kit then waits for a lift that has
 * already been, and swallows the whole next touch. Here the step is watched outside it. When [step] changes, the stroke ends (no tap) and the rest of it does nothing.
 */
internal fun Modifier.stroke(step: Any?, onDown: (Offset) -> Boolean, onMove: (at: Offset, by: Offset) -> Unit = { _, _ -> }, onUp: (at: Offset, tapped: Boolean) -> Unit = { _, _ -> }): Modifier = composed { val now = latest { step }; val began = remember { arrayOfNulls<Any?>(1) }; val over = remember { booleanArrayOf(false) }
    fingerFor(Unit, onDown = { p -> began[0] = now.f(); over[0] = false; onDown(p) }, onMove = { p, by -> if (over[0]) Unit else if (now.f() == began[0]) onMove(p, by) else { over[0] = true; onUp(p, false) } }, onUp = { p, tapped -> if (!over[0]) onUp(p, tapped && now.f() == began[0]) }) }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(k: Float, from: Float, to: Float) = ((k - from) / (to - from)).coerceIn(0f, 1f)
internal fun ease(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** How a figure is turned to stretch this learner's eye: the same points, turned; and how much of the room it may take. */
internal class Sat(val ps: List<P>, val small: Float) { val look get() = Look.of(ps) }
internal fun Stage.sit(corners: List<P>, tilted: Boolean = true): Sat { val k = pose(); val f = (if (tilted) k.copy(tilt = maxOf(k.tilt, 0.35)) else k).copy(small = 0.0); return Sat(f.pose(corners, rng), (1 - 0.35 * k.small).toFloat()) }
/** What was really drawn, for the app: the outline as it lies on the screen, in a place [wide] pixels across. */
internal fun lookOf(plot: org.navgurukul.geometry.kit.geo.Plot, ps: List<P>, wide: Float, marked: Double = 1.0, others: Int = 0) = Look.of(ps.map { plot.at(it) }.map { P(it.x.toDouble(), -it.y.toDouble()) }, room = wide.toDouble(), marked = marked, others = others)
