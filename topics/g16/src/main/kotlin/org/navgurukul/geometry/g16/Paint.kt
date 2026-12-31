package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// The places of this topic, the frame round every screen, its buttons, the dancers seen from above and the silk ribbons.

internal class Tone(val top: Color, val low: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color) { val soft get() = ink.copy(alpha = 0.80f) }
internal object Hue {
    /** A courtyard washed with red earth, by day. */ val floor = Tone(Color(0xFFB44A28), Color(0xFF9A3A1C), Color(0xFFFFF6E6), Color(0xFFFFDE7A), Color(0xFFFFCB45), Color(0xFF3B1407))
    /** The same courtyard by lamplight. */ val night = Tone(Color(0xFF1C2444), Color(0xFF10152B), Color(0xFFFDF2DF), Color(0xFFFFC75C), Color(0xFFFFB636), Color(0xFF2B1503))
    /** A roof painted white for the colour throwing. */ val roof = Tone(Color(0xFFF7F0FA), Color(0xFFE6DBF0), Color(0xFF33203F), Color(0xFFB00F68), Color(0xFFB00F68), Color.White)
    /** A drill ground after rain. */ val field = Tone(Color(0xFF38802F), Color(0xFF276628), Color(0xFFFBFFEF), Color(0xFFFFE96B), Color(0xFFFFE04A), Color(0xFF1B3A10))
    /** A photo app. */ val app = Tone(Color(0xFF23272F), Color(0xFF14171C), Color(0xFFF1F5FA), Color(0xFF83E1FF), Color(0xFF45C8F2), Color(0xFF06222E))
    /** A printer's table. */ val table = Tone(Color(0xFF12727A), Color(0xFF0A535B), Color(0xFFF2FCFA), Color(0xFFFFD58C), Color(0xFFFFB44A), Color(0xFF3A1E00))
    /** The courtyard before sunrise. */ val dawn = Tone(Color(0xFFEDF0FB), Color(0xFFD2DAF1), Color(0xFF1D284B), Color(0xFFA83A00), Color(0xFF24336B), Color.White)
    /** A sunny desk. */ val desk = Tone(Color(0xFFFFF4CC), Color(0xFFF7E0A0), Color(0xFF3A2D08), Color(0xFF9A1F6C), Color(0xFF7A1F5C), Color.White)
    val chalk = Color(0xFFFFFAF0); val gold = Color(0xFFFFC83D); val goldDark = Color(0xFFB97800); val good = Color(0xFF2F9E44); val dark = Color(0xFF2A140C)
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g16")
/** What a scene shows, for tests: [at] turns a place of the plane into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame and its buttons

/** Words above, the scene in the middle, buttons in reach below. The words keep their room and [low] keeps room for buttons, so the scene never jumps. */
@Composable
internal fun Place(t: Tone, task: String, under: String = "", low: Int = 0, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) = Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.top, t.low)))) { val font = LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth().heightIn(min = (78 * font).dp).padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 8.dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
        Say(task, style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow); if (under.isNotEmpty()) Say(under, style = sans(16.sp, t.soft, FontWeight.Medium), glow = t.glow) }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds()) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
    Column(Modifier.fillMaxWidth().heightIn(min = (low * font).dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally, pad) }

/** The one main action, like a drum skin: pale until it can be struck. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 52.dp), color = if (on) t.key else t.ink.copy(alpha = 0.13f), shape = RoundedCornerShape(18.dp), border = if (on) t.keyInk.copy(alpha = 0.35f) else null, borderWidth = 2.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 24.dp, vertical = 9.dp), display(22.sp, if (on) t.keyInk else t.ink.copy(alpha = 0.62f))) }
/** Something to say or to pick. */
@Composable internal fun Chip(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Int = 17, says: String = "", onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 48.dp).then(if (says.isEmpty()) Modifier else Modifier.semantics { contentDescription = says }), color = if (picked) Color(0xFFFFE9A8) else if (on) Color(0xFFFFFDF7) else Color(0xFFFFFDF7).copy(alpha = 0.45f), shape = RoundedCornerShape(14.dp), border = if (picked) Hue.goldDark else Color(0x26000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), sans(size.sp, Color(0xFF27191A), FontWeight.SemiBold, TextAlign.Center)) }
/** Buttons side by side; with big letters the last ones go to a second line rather than being squeezed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 8, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What the finger has made so far, in words and signs that change under it. */
@Composable internal fun Tape(text: String, modifier: Modifier = Modifier, was: String = "") = Line(6) {
    if (was.isNotEmpty() && LocalDensity.current.fontScale < 1.15f) Box(Modifier.heightIn(min = 40.dp).background(Color(0x59FFFDF5), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp), Alignment.Center) { Geo(was, style = display(16.sp, Hue.dark.copy(alpha = 0.85f), FontWeight.Bold)) }
    Box(modifier.heightIn(min = 40.dp).widthIn(min = 120.dp).background(Color(0xFFFFFDF5), RoundedCornerShape(8.dp)).border(1.dp, Color(0x33000000), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 5.dp), Alignment.Center) { Geo(text, style = display(20.sp, Hue.dark, FontWeight.Bold)) } }

internal enum class Icon { LEFT, RIGHT, UP, DOWN, ANTI, CLOCK, FLIP }
private fun DrawScope.head(tip: Offset, d: Offset, r: Float, c: Color, w: Stroke) { val n = Offset(-d.y, d.x); val a = tip - d * (r * 0.8f) + n * (r * 0.7f); val b = tip - d * (r * 0.8f) - n * (r * 0.7f); drawPath(Path().apply { moveTo(a.x, a.y); lineTo(tip.x, tip.y); lineTo(b.x, b.y) }, c, style = w) }
internal fun DrawScope.icon(i: Icon, c: Color, r: Float = 9.dp.toPx(), at: Offset = center) { val w = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun arrow(d: Offset, from: Float = -1f) { drawLine(c, at + d * (r * from), at + d * r, w.width, StrokeCap.Round); head(at + d * r, d, r, c, w) }
    when (i) { Icon.LEFT -> arrow(Offset(-1f, 0f)); Icon.RIGHT -> arrow(Offset(1f, 0f)); Icon.UP -> arrow(Offset(0f, -1f)); Icon.DOWN -> arrow(Offset(0f, 1f))
        Icon.FLIP -> { drawLine(c, at - Offset(0f, r * 1.25f), at + Offset(0f, r * 1.25f), w.width * 0.7f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(r * 0.38f, r * 0.42f))); for (k in listOf(-1f, 1f)) { val p = Path().apply { moveTo(at.x + k * r * 0.42f, at.y - r * 0.85f); lineTo(at.x + k * r * 0.42f, at.y + r * 0.85f); lineTo(at.x + k * r * 1.35f, at.y + r * 0.85f); close() }; if (k < 0) drawPath(p, c) else drawPath(p, c, style = Stroke(w.width * 0.7f, join = StrokeJoin.Round)) } }
        else -> { val s = if (i == Icon.CLOCK) 1f else -1f; drawArc(c, if (s > 0) -160f else -20f, s * 250f, false, at - Offset(r, r), Size(2 * r, 2 * r), style = w); val e = (if (s > 0) 90.0 else 90.0) * PI / 180; head(at + Offset(cos(e).toFloat(), sin(e).toFloat()) * r, Offset(-s, 0f), r * 0.85f, c, w) } } }
/** A round button. Holding it repeats, a little faster each time. */
@Composable internal fun Key(says: String, icon: Icon, on: Boolean = true, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (!on) Color(0x40FFFDF7) else if (down) Hue.gold else Color(0xFFFFFDF7), CircleShape).border(1.dp, Color(0x26000000), CircleShape).semantics { contentDescription = says; role = Role.Button; if (on) onClick { tap.f(); true } else disabled() }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true; try { val up = withTimeoutOrNull(400) { waitForUpOrCancellation() != null }; if (up == true) tap.f(); var wait = 170L
            if (up == null) while (live.f) { tap.f(); wait = (wait * 0.86).toLong().coerceAtLeast(50); if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break } } finally { down = false } } }, Alignment.Center) { val c = Hue.dark.copy(alpha = if (on) 1f else 0.45f); Canvas(Modifier.size(24.dp)) { icon(icon, c) } } }
@Composable internal fun Nudges(what: String, on: Boolean = true, onStep: (P) -> Unit) = Line(7) { Key("$what left", Icon.LEFT, on) { onStep(P(-1, 0)) }; Key("$what up", Icon.UP, on) { onStep(P(0, 1)) }; Key("$what down", Icon.DOWN, on) { onStep(P(0, -1)) }; Key("$what right", Icon.RIGHT, on) { onStep(P(1, 0)) } }

// ------------------------------------------------------------------------------------------------ time

internal fun smooth(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
internal fun mix(a: Double, b: Double, k: Float) = a + (b - a) * k
/** One movement from 0 to 1. It is over at once when the learner asked for less movement. */
@Stable internal class Run(val still: Boolean) { var t by mutableFloatStateOf(1f); private set; var on by mutableStateOf(false); private set; private var secs = 1f; private var end: () -> Unit = {}; val ease get() = smooth(t)
    fun go(seconds: Double, then: () -> Unit = {}) { if (still) { t = 1f; on = false; then() } else { t = 0f; secs = seconds.toFloat(); end = then; on = true } }
    fun stop() { on = false; t = 1f }
    fun step(dt: Float) { if (!on) return; t = (t + dt / secs).coerceAtMost(1f); if (t >= 1f) { on = false; end() } } }
@Composable internal fun rememberRun(still: Boolean, vararg keys: Any?): Run { val r = remember(*keys) { Run(still) }; rememberFrames(on = r.on) { r.step(it) }; return r }

// ------------------------------------------------------------------------------------------------ where a figure stands

/** Where a figure's middle, its right and its front are now. Kept as three points, so a flip half done can be drawn too. */
internal class Frame(val o: P, val x: P, val y: P)
internal inline fun frame(at: (P) -> P): Frame { val o = at(P.O); return Frame(o, at(P(1, 0)) - o, at(P(0, 1)) - o) }
internal fun Move.frame() = frame { apply(it) }
/** [this] place, then share [t] of [next]. */
internal fun Move.partly(next: Move, t: Float) = if (t >= 1f) (this then next).frame() else frame { next.part(apply(it), t.toDouble()) }
internal fun Plot.sees(p: P, by: Double = 0.0) = rect.let { r -> val o = at(p); val m = px(by); o.x > r.left - m && o.x < r.right + m && o.y > r.top - m && o.y < r.bottom + m }
/** A plot whose middle is the middle of the plane: at least [half] steps to each side of the scene, and [long] up and down. */
internal fun middle(size: Size, half: Double, long: Double = half) = Plot(Rect(0f, 0f, size.width, size.height), Span(P(-half, -long), P(half, long)))

/** Runs [draw] in a figure's own plane: x to its right, y the way it faces, one unit = [s] steps of the floor. */
internal inline fun DrawScope.placed(plot: Plot, f: Frame, s: Double, m: Matrix, draw: DrawScope.() -> Unit) { val o = plot.at(f.o); val k = (plot.scale * s).toFloat(); m.reset()
    m[0, 0] = f.x.x.toFloat() * k; m[0, 1] = -f.x.y.toFloat() * k; m[1, 0] = f.y.x.toFloat() * k; m[1, 1] = -f.y.y.toFloat() * k; m[3, 0] = o.x; m[3, 1] = o.y
    withTransform({ transform(m) }) { draw() } }
internal fun Frame.on(q: P, s: Double) = o + x * (q.x * s) + y * (q.y * s)

// ------------------------------------------------------------------------------------------------ dancers, seen from above

internal class Dress(val cloth: Color, val dark: Color, val band: Color, val letter: String, val cap: Boolean = false)
internal object Wear {
    val asha = Dress(Color(0xFF3FA535), Color(0xFF1F6B1C), Color(0xFFFFF0B0), "A"); val bina = Dress(Color(0xFF7B4BD6), Color(0xFF4D2A98), Color(0xFFFFC9E3), "B"); val chand = Dress(Color(0xFFE2407F), Color(0xFF9C1D50), Color(0xFFFFE9B8), "C"); val dev = Dress(Color(0xFF2F78D8), Color(0xFF174A94), Color(0xFFD6F3FF), "D")
    val row = listOf(asha, bina, chand, dev, Dress(Color(0xFFF08A24), Color(0xFFA85500), Color(0xFFFFF3C2), "E"))
    val red = Dress(Color(0xFFE5482D), Color(0xFF9B2512), Color(0xFFFFE0A3), "", cap = true); val blue = Dress(Color(0xFF2A62D0), Color(0xFF173B85), Color(0xFFCFE4FF), "", cap = true)
}
/** Shapes of a dancer, made once. She faces up the page, her scarf in her right hand. */
internal class Figure16 {
    val m = Matrix()
    private val skirt = Path().apply { val n = 14; for (i in 0..n) { val a = i * 2 * PI / n; val p = Offset(cos(a).toFloat(), sin(a).toFloat()) * 0.98f; if (i == 0) moveTo(p.x, p.y) else { val b = (i - 0.5) * 2 * PI / n; quadraticTo(cos(b).toFloat() * 1.12f, sin(b).toFloat() * 1.12f, p.x, p.y) } }; close() }
    private val pleats = Path().apply { for (i in 0 until 14) { val a = i * 2 * PI / 14; moveTo(cos(a).toFloat() * 0.5f, sin(a).toFloat() * 0.5f); lineTo(cos(a).toFloat() * 0.94f, sin(a).toFloat() * 0.94f) } }
    private val arms = Path().apply { moveTo(0.42f, 0.02f); quadraticTo(0.95f, 0.10f, 1.02f, 0.72f); moveTo(-0.42f, 0.02f); quadraticTo(-1.02f, -0.02f, -0.80f, -0.52f) }
    private val scarf = Path().apply { moveTo(0.93f, 0.70f); cubicTo(1.35f, 0.95f, 1.75f, 0.62f, 1.52f, 0.12f); cubicTo(1.38f, -0.20f, 1.62f, -0.42f, 1.78f, -0.72f); lineTo(1.44f, -0.80f); cubicTo(1.30f, -0.44f, 1.06f, -0.20f, 1.24f, 0.18f); cubicTo(1.38f, 0.48f, 1.24f, 0.62f, 1.06f, 0.52f); close() }
    private val nose = Path().apply { moveTo(-0.13f, 0.40f); lineTo(0f, 0.66f); lineTo(0.13f, 0.40f); close() }
    private val peak = Path().apply { moveTo(-0.30f, 0.26f); quadraticTo(0f, 0.92f, 0.30f, 0.26f); close() }
    private val arm = Stroke(0.21f, cap = StrokeCap.Round); private val thin = Stroke(0.06f, join = StrokeJoin.Round); private val hem = Stroke(0.10f); private val chalk = Stroke(0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round); private val dashes = Stroke(0.10f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.22f, 0.2f)))
    private val skin = Color(0xFF9A5A34); private val hair = Color(0xFF22130F)
    /** [sway] turns only the folds of the skirt. [scarf] false: her hands are empty, for when the learner has yet to say. */
    fun draw(d: DrawScope, plot: Plot, f: Frame, w: Dress, s: Double = 0.86, sway: Float = 0f, scarf: Boolean = true, alpha: Float = 1f) = with(d) { val c = plot.at(f.o); val r = plot.px(s); drawCircle(Color.Black.copy(alpha = 0.20f * alpha), r * 1.02f, c + Offset(r * 0.10f, r * 0.16f))
        placed(plot, f, s, m) { withTransform({ rotate(sway, Offset.Zero) }) { drawPath(skirt, w.cloth.copy(alpha = alpha)); drawPath(pleats, w.dark.copy(alpha = 0.75f * alpha), style = thin); drawCircle(w.band.copy(alpha = 0.9f * alpha), 0.86f, Offset.Zero, style = hem) }
            if (scarf) { drawPath(this@Figure16.scarf, Hue.gold.copy(alpha = alpha)); drawPath(this@Figure16.scarf, Hue.goldDark.copy(alpha = alpha), style = thin) }
            drawPath(arms, w.dark.copy(alpha = alpha), style = arm); drawCircle(skin.copy(alpha = alpha), 0.13f, Offset(1.02f, 0.74f)); drawCircle(skin.copy(alpha = alpha), 0.13f, Offset(-0.80f, -0.54f)); drawOval(w.dark.copy(alpha = alpha), Offset(-0.52f, -0.26f), Size(1.04f, 0.54f))
            if (w.cap) { drawCircle(skin.copy(alpha = alpha), 0.32f, Offset(0f, 0.10f)); drawPath(peak, w.band.copy(alpha = alpha)); drawCircle(w.cloth.copy(alpha = alpha), 0.36f, Offset(0f, 0.04f)); drawCircle(w.band.copy(alpha = alpha), 0.07f, Offset(0f, 0.04f)) }
            else { drawPath(nose, skin.copy(alpha = alpha)); drawCircle(skin.copy(alpha = alpha), 0.30f, Offset(0f, 0.18f)); drawCircle(hair.copy(alpha = alpha), 0.35f, Offset(0f, 0.02f)); drawCircle(hair.copy(alpha = alpha), 0.19f, Offset(0f, -0.34f)); drawCircle(Color(0xFFFFA629).copy(alpha = alpha), 0.10f, Offset(0f, -0.36f)) } } }
    /** Only a chalk outline: where someone will stand. [hand] false leaves out the scarf, so as not to give it away; [front] false leaves out which way she faces. */
    fun chalk(d: DrawScope, plot: Plot, f: Frame, s: Double = 0.86, hand: Boolean = true, front: Boolean = true, color: Color = Hue.chalk, dash: Boolean = false) = with(d) { placed(plot, f, s, m) { drawCircle(color.copy(alpha = 0.14f * color.alpha), 1f, Offset.Zero); drawCircle(color, 1f, Offset.Zero, style = if (dash) dashes else chalk); if (front) drawPath(nose, color); if (hand) { drawPath(scarf, color.copy(alpha = 0.25f)); drawPath(scarf, color, style = chalk) } } }
    companion object { val HAND = P(1.62, 0.28) }
}
/** A letter on a small round card. It is never turned or mirrored, so it can always be read. */
internal fun DrawScope.badge(set: GeoSetter, text: String, at: Offset, bg: Color, fg: Color, r: Float = 9.5.dp.toPx(), edge: Color = Color(0x66000000)) { val b = set.set(text, display((r / density / fontScale * 1.35f).sp, fg)); val w = maxOf(r, b.w / 2 + r * 0.45f); if (w <= r + 0.5f) { drawCircle(bg, r, at); drawCircle(edge, r, at, style = Stroke(1.dp.toPx())) } else { val k = androidx.compose.ui.geometry.CornerRadius(r, r); drawRoundRect(bg, at - Offset(w, r), Size(2 * w, 2 * r), k); drawRoundRect(edge, at - Offset(w, r), Size(2 * w, 2 * r), k, style = Stroke(1.dp.toPx())) }; b.draw(this, at - Offset(b.w / 2, b.h / 2)) }
/** R or L beside the scarf. */
internal fun DrawScope.handTag(set: GeoSetter, plot: Plot, f: Frame, over: Boolean, s: Double = 0.86, r: Float = 9.5.dp.toPx()) = badge(set, if (over) "L" else "R", onSheet(plot.at(f.on(Figure16.HAND, s)), plot.at(f.o), size, r), Hue.gold, Hue.dark, r)
/** A tag of radius [r] beside someone who stands at [who]: while she can be seen, so can her tag, even at the very edge. */
internal fun onSheet(at: Offset, who: Offset, size: Size, r: Float) = if (who.x !in 0f..size.width || who.y !in 0f..size.height) at else Offset(at.x.coerceIn(r, maxOf(r, size.width - r)), at.y.coerceIn(r, maxOf(r, size.height - r)))
/** When someone stands off the edge: an arrow at the edge that points to her. */
internal fun DrawScope.edgeArrow(plot: Plot, p: P, w: Dress, set: GeoSetter) { val m = 22.dp.toPx(); val o = plot.at(p); if (o.x in 0f..size.width && o.y in 0f..size.height) return; val q = Offset(o.x.coerceIn(m, size.width - m), o.y.coerceIn(m, size.height - m)); val d = (o - q).let { it / it.getDistance().coerceAtLeast(1f) }; val st = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    badge(set, w.letter, q - d * 6.dp.toPx(), w.cloth, Color.White); head(q + d * 17.dp.toPx(), d, 8.dp.toPx(), Hue.chalk, st) }

// ------------------------------------------------------------------------------------------------ ribbons

internal class Silk(val color: Color, val mark: Color)
/** The weave of a ribbon this wide, made once: its stripes and its dots. */ private val WEAVE = HashMap<Float, Pair<PathEffect, PathEffect>>()
private fun weave(w: Float) = WEAVE.getOrPut(w) { PathEffect.dashPathEffect(floatArrayOf(w * 0.7f, w * 0.9f)) to PathEffect.dashPathEffect(floatArrayOf(0.1f, w * 1.3f)) }
internal val SILKS = listOf(Silk(Color(0xFF35D6D6), Color(0xFF35D6D6)), Silk(Color(0xFFFFF4DC), Color(0xFF6A2BA6)), Silk(Color(0xFF9AD63C), Color(0xFF2F6B12)), Silk(Color(0xFFFF9CC6), Color(0xFFA81C5C)))
/** A ribbon stretched across the floor through [a], running along [u]. The first is plain, the second striped, the third dotted. The mirror line is its middle. */
internal fun DrawScope.ribbon(plot: Plot, a: P, u: P, n: Int, alpha: Float = 1f, bright: Boolean = false, wide: Float = 9f) { val k = SILKS[n % 4]; val far = (size.width + size.height) / plot.scale; val m = plot.back(center); val f = a + u * ((m - a) dot u); val p = plot.at(f - u * far.toDouble()); val q = plot.at(f + u * far.toDouble()); val w = wide.dp.toPx()
    if (bright) drawLine(Hue.gold.copy(alpha = 0.45f * alpha), p, q, w * 2.4f); drawLine(Color.Black.copy(alpha = 0.22f * alpha), p + Offset(1.5.dp.toPx(), 3.dp.toPx()), q + Offset(1.5.dp.toPx(), 3.dp.toPx()), w)
    drawLine(Hue.dark.copy(alpha = 0.75f * alpha), p, q, w + 2.dp.toPx()); drawLine(k.color.copy(alpha = alpha), p, q, w)
    when (n % 4) { 0 -> drawLine(Color.White.copy(alpha = 0.35f * alpha), p, q, w * 0.22f); 1 -> drawLine(k.mark.copy(alpha = alpha), p, q, w, pathEffect = weave(w).first); 2 -> drawLine(k.mark.copy(alpha = alpha), p, q, w * 0.5f, StrokeCap.Round, weave(w).second); else -> drawLine(k.mark.copy(alpha = alpha), p, q, w * 0.34f) }
    plot.ink.line(p, q, w / 2) }
/** The bead by which a ribbon is held, with its number and as many knots. [loose]: small arrows show that it can be pulled; [nailed]: a nail holds it. */
internal fun DrawScope.grip(set: GeoSetter, plot: Plot, at: P, u: P, n: Int, loose: Boolean = false, nailed: Boolean = false, held: Boolean = false, round: Boolean = false, r: Float = 15.dp.toPx()) { val c = plot.at(at); val d = (plot.at(at + u) - c).let { it / it.getDistance().coerceAtLeast(0.01f) }; val s = Offset(-d.y, d.x)
    for (i in 0..(n % 4)) { val q = c - d * (r + (6 + 9 * i).dp.toPx()); drawCircle(Hue.dark, 5.dp.toPx(), q); drawCircle(SILKS[n % 4].color, 3.6.dp.toPx(), q) }
    if (loose) { val st = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round); for (k in listOf(1f, -1f)) head(c + s * (k * (r + 11.dp.toPx())), if (round) s * k else s * k, 6.5.dp.toPx(), Hue.gold, st) }
    if (held) drawCircle(Hue.gold.copy(alpha = 0.5f), r + 7.dp.toPx(), c); drawCircle(Hue.dark, r + 1.5.dp.toPx(), c); drawCircle(if (nailed) Color(0xFFB9B4B0) else Color(0xFFFFFDF5), r, c)
    if (nailed) { val e = 3.dp.toPx(); for ((x, y) in listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1)) drawCircle(Color(0xFF55504C), 2.dp.toPx(), c + Offset(x * (r - e * 1.7f), y * (r - e * 1.7f))) }
    geo(set, "${n + 1}", c, display((r / density / fontScale * 1.2f).sp, Hue.dark)); plot.ink.dot(c, r + 4.dp.toPx()) }
/** Where on the ribbon through [a] along [u] its bead sits: towards the edge of the scene, always in sight. */
internal fun Plot.gripAt(a: P, u: P, size: Size, inset: Float): P { val s = at(a); val d = (at(a + u) - s).let { it / it.getDistance().coerceAtLeast(0.01f) }; var lo = -1e6f; var hi = 1e6f
    for ((x, v, m) in listOf(Triple(s.x, d.x, size.width), Triple(s.y, d.y, size.height))) if (abs(v) > 1e-4f) { val i = (inset - x) / v; val j = (m - inset - x) / v; lo = maxOf(lo, minOf(i, j)); hi = minOf(hi, maxOf(i, j)) }
    return back(s + d * (if (hi >= lo) hi else (lo + hi) / 2)) }

// ------------------------------------------------------------------------------------------------ the ground, drawn once on a layer of its own

internal enum class Turf { COURT, NIGHT, ROOF, GRASS, DAWN }
/** The floor under a scene: crosses of rice paste on every whole step, [turn] degrees round, a big faint flower in the middle, and marigolds along the edges. [half]: only as many crosses as the game's floor has. */
@Composable internal fun Ground(kind: Turf, steps: Double, long: Double = steps, turn: Double = 0.0, half: Int? = null, flowers: Boolean = true, crosses: Boolean = true) = Spacer(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
    val plot = middle(size, steps, long); val arm = 3.dp.toPx(); val net = Path(); val bloom = Path(); val seen = plot.seen(Rect(Offset.Zero, size)); val far = maxOf(seen.w, seen.h) / 2 * 1.5; val n = half ?: ceil(far).toInt(); val d = Offset(cos(turn * PI / 180).toFloat(), -sin(turn * PI / 180).toFloat()) * arm; val e = Offset(-d.y, d.x)
    if (crosses) for (i in -n..n) for (j in -n..n) { val o = plot.at(turnedBy(P(i, j), turn)); if (o.x < -arm || o.y < -arm || o.x > size.width + arm || o.y > size.height + arm) continue; net.moveTo(o.x - d.x, o.y - d.y); net.lineTo(o.x + d.x, o.y + d.y); net.moveTo(o.x - e.x, o.y - e.y); net.lineTo(o.x + e.x, o.y + e.y) }
    val c = Offset(size.width / 2, size.height / 2); val r = minOf(size.width, size.height) / 2
    for (k in 0 until 16) { val a = k * PI / 8; val u = Offset(cos(a).toFloat(), sin(a).toFloat()); val v = Offset(-u.y, u.x); val long = if (k % 2 == 0) 0.86f else 0.62f; val p = c + u * (r * 0.26f); val q = c + u * (r * long); val m = c + u * (r * (0.26f + long) / 2); val w = v * (r * 0.13f); bloom.moveTo(p.x, p.y); bloom.quadraticTo(m.x + w.x, m.y + w.y, q.x, q.y); bloom.quadraticTo(m.x - w.x, m.y - w.y, p.x, p.y) }
    for (k in 0 until 8) { val a = k * PI / 4 + PI / 8; val o = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.16f); bloom.addOval(Rect(o, r * 0.045f)) }
    val warm = when (kind) { Turf.COURT -> Brush.radialGradient(listOf(Color(0xFFC95D36), Color(0xFFAE4726)), c, r * 1.7f); Turf.NIGHT -> Brush.radialGradient(listOf(Color(0xFFC8643A), Color(0xFF8E3C24), Color(0xFF3A2136)), c, r * 1.5f); Turf.ROOF -> Brush.radialGradient(listOf(Color.White, Color(0xFFF1E8F6)), c, r * 1.6f)
        Turf.GRASS -> Brush.verticalGradient(listOf(Color(0xFF4C9A3B), Color(0xFF3B8433))); Turf.DAWN -> Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDFE6F7)), c, r * 1.6f) }
    val ink = when (kind) { Turf.ROOF -> Color(0xFF8A6BA0); Turf.DAWN -> Color(0xFF5B6CA8); else -> Color(0xFFFFF7E8) }; val thin = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round); val mown = kind == Turf.GRASS
    onDrawBehind { drawRect(warm); if (mown) { val w = size.width / 8; for (i in 0 until 8 step 2) drawRect(Color.White.copy(alpha = 0.055f), Offset(i * w, 0f), Size(w, size.height)) } else { drawPath(bloom, ink.copy(alpha = if (kind == Turf.COURT || kind == Turf.NIGHT) 0.10f else 0.07f)); drawPath(bloom, ink.copy(alpha = 0.16f), style = thin) }
        drawPath(net, ink.copy(alpha = if (kind == Turf.ROOF || kind == Turf.DAWN) 0.34f else 0.42f), style = thin); if (flowers) { garland(0f, 1f); garland(size.height, -1f) } } })
/** Marigolds on a thread, hung in loops along an edge. */
private fun DrawScope.garland(y: Float, way: Float) { val loops = floor(size.width / 86.dp.toPx()).toInt().coerceAtLeast(2); val n = 8; val w = size.width / loops; val r = 5.2.dp.toPx()
    for (l in 0 until loops) for (i in 0..n) { val t = i / n.toFloat(); val o = Offset((l + t) * w, y + way * (2.dp.toPx() + 11.dp.toPx() * 4 * t * (1 - t))); val c = if ((i + l * (n + 1)) % 2 == 0) Color(0xFFFF9D1E) else Color(0xFFFFD23B); drawCircle(Color.Black.copy(alpha = 0.18f), r, o + Offset(1f, 2f)); drawCircle(c, r, o); drawCircle(Color(0xFFC25A00).copy(alpha = 0.55f), r * 0.42f, o) } }
