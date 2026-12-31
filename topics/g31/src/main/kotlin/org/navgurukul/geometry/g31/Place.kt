package org.navgurukul.geometry.g31

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// Where each way in happens. Every place has its own ground, light and ink; the buttons keep one shape so that a hand knows them.

internal class Air(val top: Color, val low: Color, val ink: Color, val glow: Color, val go: Color, val goInk: Color, val pick: Color, val pickInk: Color, val on: Color, val edge: Color, val dark: Boolean) { val ground = Brush.verticalGradient(listOf(top, low)); val paper = lerp(top, low, 0.5f)
    /** Buttons that wait. Never see-through: a hand or a road may lie behind them. */ val idle = lerp(low, ink, 0.12f); val off = lerp(low, pick, 0.35f) }
internal object Airs {
    /** A cricket ground when the sun has just gone. */
    val dusk = Air(Color(0xFF1B4B4A), Color(0xFF123238), Color(0xFFFFF6E0), Color(0xFFFFD166), Color(0xFFFFC145), Color(0xFF2B2140), Color(0xFFFFF6E0), Color(0xFF1F3A3C), Color(0xFFFFE19A), Color(0xFF86A79B), true)
    /** Nothing but drums and lamps. */
    val night = Air(Color(0xFF120C24), Color(0xFF05040C), Color(0xFFF3ECFF), Color(0xFFFFB454), Color(0xFFFF8F4A), Color(0xFF1B0F22), Color(0xFF2B2145), Color(0xFFF3ECFF), Color(0xFF5B3F7E), Color(0xFF6B5A92), true)
    /** A yard of warm stone, with water at the door. */
    val yard = Air(Color(0xFFF6D9BC), Color(0xFFE9B995), Color(0xFF43241A), Color(0xFF0B6474), Color(0xFF0E7C8C), Color(0xFFFFFFFF), Color(0xFFFFF8EF), Color(0xFF43241A), Color(0xFFBFE9EC), Color(0xFFC08F6E), false)
    /** A sewing-room table, card and steel. */
    val table = Air(Color(0xFFF9E4E6), Color(0xFFF0C9D0), Color(0xFF47192E), Color(0xFFB0215A), Color(0xFFB0215A), Color(0xFFFFFFFF), Color(0xFFFFFBFA), Color(0xFF47192E), Color(0xFFFFD0DE), Color(0xFFD398A6), false)
    /** Indigo cloth, for rice. */
    val cloth = Air(Color(0xFF27407A), Color(0xFF172650), Color(0xFFF4F6FF), Color(0xFFFFD75E), Color(0xFFFFD75E), Color(0xFF1B2246), Color(0xFFF4F6FF), Color(0xFF1B2246), Color(0xFFFFE9A6), Color(0xFF7F93C8), true)
    /** A hand-drawn map of open country. */
    val map = Air(Color(0xFFFBF1D6), Color(0xFFEFDDAE), Color(0xFF38301C), Color(0xFFB3380F), Color(0xFFC8441B), Color(0xFFFFFFFF), Color(0xFFFFFCF2), Color(0xFF38301C), Color(0xFFFFD9B8), Color(0xFFC3AD75), false)
    /** A meadow on the morning the circus comes. */
    val fair = Air(Color(0xFFDDF0B4), Color(0xFFB9DC86), Color(0xFF1F3A18), Color(0xFFB81D2C), Color(0xFFD42A35), Color(0xFFFFFFFF), Color(0xFFFFFDF3), Color(0xFF1F3A18), Color(0xFFFFE08A), Color(0xFF7EA455), false)
}
internal val LocalAir = compositionLocalOf { Airs.dusk }

/** Words on top, the scene in the middle, and what the thumb needs below. [high] keeps room for the fullest set of buttons, so the scene stays where it is while they change. */
@Composable
internal fun Place(air: Air, say: String, under: String = "", high: Int = 120, back: DrawScope.() -> Unit = {}, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale
    CompositionLocalProvider(LocalAir provides air) { Box(Modifier.fillMaxSize().background(air.ground)) { Canvas(Modifier.fillMaxSize()) { back() }
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp).heightIn(min = (71 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Say(say, style = sans(19.sp, air.ink, FontWeight.SemiBold), glow = air.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, air.ink.copy(alpha = 0.86f)), glow = air.glow) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
            Column(Modifier.fillMaxWidth().heightIn(min = high.dp).padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } } } }

private val LEAF = RoundedCornerShape(topStart = 20.dp, topEnd = 8.dp, bottomEnd = 20.dp, bottomStart = 8.dp)
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Reach(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main thing to do. While it waits it is an outline, and the words above say what it waits for. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) { val a = LocalAir.current; Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) a.go else a.idle, shape = LEAF, border = if (enabled) a.go else a.ink.copy(alpha = 0.35f), borderWidth = 1.5.dp, enabled = enabled) {
    T(text, display(20.sp, if (enabled) a.goInk else a.ink.copy(alpha = 0.72f)), Modifier.padding(horizontal = 24.dp, vertical = 11.dp)) } }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, onClick: () -> Unit) { val a = LocalAir.current
    Press(onClick, Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) a.on else if (enabled) a.pick else a.off, shape = LEAF, border = if (on) a.glow else a.edge, borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Geo(remember(text, a) { quoted(text, a.pickInk) }, Modifier.padding(horizontal = 13.dp, vertical = 11.dp), sans(17.sp, if (enabled) a.pickInk else a.ink, FontWeight.SemiBold, TextAlign.Center)) } }
/** A measure or a fact that has appeared because of what the hand did. [kind]: whose it is, shown by the pattern as well as the colour. */
@Composable internal fun Note(text: String, kind: Int = -1, on: Boolean = false, says: String? = null) { val a = LocalAir.current; Row(Modifier.background(if (on) a.on else a.pick, RoundedCornerShape(11.dp)).border(if (on) 2.dp else 1.dp, if (on) a.glow else a.edge, RoundedCornerShape(11.dp)).padding(horizontal = 9.dp, vertical = 5.dp).let { m -> if (says == null) m else m.semantics(mergeDescendants = true) { contentDescription = says } }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    if (kind >= 0) Canvas(Modifier.size(20.dp)) { swatch(kind) }; Geo(text, style = display(17.sp, a.pickInk)) } }
/** Four ways to nudge something, for those who would rather tap than drag. */
@Composable internal fun Nudge(what: String, onStep: (P) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((s, n, p) in WAYS) Pick(s, says = "$what $n") { onStep(p) } }
private val WAYS = listOf(Triple("←", "left", P(-1, 0)), Triple("↑", "up", P(0, 1)), Triple("↓", "down", P(0, -1)), Triple("→", "right", P(1, 0)))

/**
 * A piece of the plane that fills the space it is given. A finger's place comes in the plane's own units; [step] ends the stroke when the scene moves on.
 * [draw] draws through the plot; [tags] are the words, which find clear places by themselves.
 */
@Composable
internal fun BoxWithConstraintsScope.Plane(span: Span, tag: String, says: String, step: Any? = Unit, pad: Int = 8, awake: Awake? = null, /** Lets what is drawn run on below, behind the buttons. */ spill: Boolean = false, onDown: (P) -> Boolean = { false }, onMove: (at: P, by: P) -> Unit = { _, _ -> }, onUp: (at: P, tapped: Boolean) -> Unit = { _, _ -> },
    paper: Color = LocalAir.current.paper, spots: @Composable (Plot) -> Unit = {}, tags: () -> List<Tag> = { emptyList() }, draw: DrawScope.(Plot) -> Unit) { val plot = rememberPlot(span, pad); val names = rememberNames(); val down = latest(onDown); val move = latest(onMove); val up = latest(onUp)
    Canvas(Modifier.fillMaxSize().let { if (spill) it.graphicsLayer().drawWithContent { clipRect(0f, 0f, size.width, size.height + 400.dp.toPx()) { this@drawWithContent.drawContent() } } else it.clipToBounds() }.testTag(tag).semantics { contentDescription = says }.let { if (awake != null) it.wakes(awake) else it }.fingerFor(step, { down.f(plot.back(it)) }, { at, by -> move.f(plot.back(at), P(plot.steps(by.x), -plot.steps(by.y))) }, { at, tapped -> up.f(plot.back(at), tapped) })) {
        val p = Plot(plot.rect, plot.bounds); draw(p); names(p, names, tags(), paper) }
    spots(plot) }
@Composable internal fun BoxWithConstraintsScope.rememberPlot(span: Span, pad: Int = 8): Plot { val d = LocalDensity.current; val w = constraints.maxWidth; val h = constraints.maxHeight; return remember(span, w, h, d, pad) { Plot.fit(span, Size(w.toFloat(), h.toFloat()), with(d) { pad.dp.toPx() }) } }

/** Runs from 0 to 1 whenever [key] changes to something; stays at 0 while it is null. With less movement it is there at once. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val a = remember(key) { Animatable(if (key != null && still) 1f else 0f) }
    LaunchedEffect(key, still) { if (key != null && !still) a.animateTo(1f, tween(ms, easing = LinearEasing)) }; return a.asState() }
internal fun part(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** A figure turned for this learner's eye. [f] moves the whole page with it; lengths and corners stay as they are. */
internal class Posed(val f: (P) -> P, val look: Look)
internal fun posed(stage: Stage, ps: List<P>, closed: Boolean = true): Posed { val f = stage.pose().posing(ps, stage.rng, closed = closed); return Posed(f, Look.of(ps.map(f), closed = closed)) }
internal fun spanOf(ps: List<P>, by: Double) = Span.of(ps).wider(by)
internal fun Size.at(x: Float, y: Float) = Offset(width * x, height * y)
