package org.navgurukul.geometry.g02

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The mela's colours. A start line is always pale and thin with a round end; a turned line is thick; the turn between them is marigold. */
internal object Hue {
    val dusk = Color(0xFF1F3A47); val duskLow = Color(0xFF142A35); val chalk = Color(0xFFF6F1E2)
    val deck = Color(0xFFF8E9CC); val plank = Color(0xFFE9CF9F); val rim = Color(0xFFD9482B); val bulb = Color(0xFFFFD467)
    val turn = Color(0xFFFFB21A); val deep = Color(0xFFB44A00)
    val rani = Color(0xFFD3225F); val teal = Color(0xFF0E7C86); val ink = Color(0xFF22303A); val soft = Color(0xFF5A6670)
    val cloth = Color(0xFFFBF3E2); val clothLow = Color(0xFFF3E4C6); val hair = Color(0xFF2B1D1A); val skin = Color(0xFFB9784A)
    val duskSky = Brush.verticalGradient(listOf(dusk, duskLow)); val linen = Brush.verticalGradient(listOf(cloth, clothLow))
}

// ------------------------------------------------------------------------------------------------ directions on the screen

private const val RAD = (PI / 180).toFloat()
/** One step in direction [deg], anticlockwise from the right, on a screen whose y goes down. */
internal fun ray(deg: Double) = Offset(cos(deg * RAD).toFloat(), -sin(deg * RAD).toFloat())
internal fun ray(deg: Float) = ray(deg.toDouble())
internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal operator fun Offset.times(k: Int) = this * k.toFloat()
/** The direction of a step on the screen, 0 to 360, anticlockwise from the right. */
internal fun dirOf(o: Offset) = norm(atan2(-o.y, o.x) * 180.0 / PI)
/** How far a finger going from [from] to [to] turns about [pole]. Nothing close to the pole, where a small slip is a big turn. */
internal fun turned(pole: Offset, from: Offset, to: Offset, dead: Float): Double = if ((from - pole).getDistance() < dead || (to - pole).getDistance() < dead) 0.0 else stepFrom(dirOf(from - pole), dirOf(to - pole))

/**
 * Something that turns: it follows a finger, coasts a little when let go, and comes to rest on the nearest [step]. [at] is in degrees and never starts again at 0,
 * so a turn can pass a full one.
 */
@Stable
internal class Spin(start: Double, private val scope: CoroutineScope, private val still: Boolean) {
    var at by mutableDoubleStateOf(start); private set
    /** True while it moves by itself. */
    var busy by mutableStateOf(false); private set
    private var job: Job? = null; private var speed = 0.0; private var moved = 0L
    /** A finger takes hold of it. */
    fun hold() { job?.cancel(); busy = false; speed = 0.0 }
    fun by(d: Double, lo: Double = -1e9, hi: Double = 1e9) { at = (at + d).coerceIn(lo, hi); speed = speed * 0.7 + d * 0.3; moved = clock() }
    fun set(v: Double) { hold(); at = v }
    fun to(v: Double, spec: AnimationSpec<Float> = spring(0.75f, Spring.StiffnessMediumLow), then: () -> Unit = {}) { job?.cancel()
        if (still || abs(v - at) < 1e-6) { at = v; busy = false; then(); return }
        busy = true; val from = at; val far = v - from
        job = scope.launch { animate(0f, 1f, animationSpec = spec) { k, _ -> at = from + far * k }; at = v; busy = false; then() } }
    /** Turns to [v] at an even, watchable pace. */
    fun walk(v: Double, msPerTurn: Int = 2600, then: () -> Unit = {}) = to(v, tween((abs(v - at) / 360 * msPerTurn).toInt().coerceIn(300, 6000), easing = FastOutSlowInEasing), then)
    /** Let go: it runs on a little, then settles on a [step]. A finger that had stopped before it lifted meant that place: then nothing runs on. */
    fun settle(step: Double, lo: Double = -1e9, hi: Double = 1e9, then: () -> Unit = {}) { val on = at + if (clock() - moved > 90) 0.0 else speed.coerceIn(-7.0, 7.0) * 3; speed = 0.0; to(((on / step).roundToInt() * step).coerceIn(lo, hi), then = then) }
    companion object { /** Milliseconds, for telling a flick from a finger that had come to rest. A test may hold it. */ var clock: () -> Long = android.os.SystemClock::uptimeMillis }
}
@Composable internal fun rememberSpin(start: Double, still: Boolean, vararg key: Any?): Spin { val s = rememberCoroutineScope(); return remember(*key) { Spin(start, s, still) } }

/** A number that glides from 0 to 1 once, or is there at once when the phone asks for less movement. */
@Stable internal class Glide(private val scope: CoroutineScope, private val still: Boolean, start: Double = 0.0) { private val s = Spin(start, scope, still); val at get() = s.at.toFloat(); val busy get() = s.busy
    fun run(ms: Int = 900, to: Double = 1.0, then: () -> Unit = {}) = s.to(to, tween(ms, easing = FastOutSlowInEasing), then); fun set(v: Double) = s.set(v) }
@Composable internal fun rememberGlide(still: Boolean, vararg key: Any?, start: Double = 0.0): Glide { val s = rememberCoroutineScope(); return remember(*key) { Glide(s, still, start) } }

/** Smoothly from 0 at [a] to 1 at [b]. */
internal fun ramp(x: Float, a: Float, b: Float): Float { val k = ((x - a) / (b - a)).coerceIn(0f, 1f); return k * k * (3 - 2 * k) }
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

// ------------------------------------------------------------------------------------------------ drawing a turn

/** Dot patterns by width, and a few paths, made once and filled anew for each line that is drawn: a scene in motion makes nothing new. Drawing happens on one thread. */
private val DASHES = HashMap<Float, PathEffect>()
private fun dashed(w: Float) = DASHES.getOrPut(w) { PathEffect.dashPathEffect(floatArrayOf(w * 0.1f, w * 2.4f)) }
private val ARC = Path(); private val TIP = Path(); private val MARK = Path()
/** Dots along a line: where a line would run on. */
internal fun DrawScope.dots(a: Offset, b: Offset, color: Color, w: Float) { if ((b - a).getDistance() > 1f) drawLine(color, a, b, w, StrokeCap.Round, dashed(w)) }

/** The wedge that a turn sweeps out: [t] degrees from [s], anticlockwise above 0. Full turns lie on top of each other and grow darker. */
internal fun DrawScope.wedge(c: Offset, r: Float, s: Double, t: Double, color: Color) { var left = abs(t); val way = if (t < 0) -1 else 1
    while (left > 0.01) { val k = min(left, 360.0); drawArc(color, -s.toFloat(), (-k * way).toFloat(), true, c - Offset(r, r), Size(r * 2, r * 2)); left -= k } }

/** Points of the arc of a turn. Past a full turn each wrap lies [pitch] further out, so that wraps can be counted. */
private fun arcPath(c: Offset, r: Float, s: Double, t: Double, pitch: Float): Path { val p = ARC; p.rewind(); val n = max(2, (abs(t) / 4).toInt()); for (i in 0..n) { val a = t * i / n; val o = c + ray(s + a) * (r + pitch * (abs(a) / 360).toFloat()); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; return p }

/** The arc of a turn, with a small arrowhead at its end to say which way it went. */
internal fun DrawScope.turnArc(c: Offset, r: Float, s: Double, t: Double, color: Color, width: Dp = 3.5.dp, head: Boolean = true, pitch: Dp = 0.dp) {
    if (abs(t) < 0.5) return
    val w = width.toPx(); val pp = if (abs(t) > 361) max(pitch.toPx(), w * 1.7f) else pitch.toPx(); val way = if (t < 0) -1 else 1; val rEnd = r + pp * (abs(t) / 360).toFloat()
    // The head needs room: on a very short arc it is left out.
    val h = min(3.1f * w, rEnd * 0.9f); val back = h / rEnd / RAD; val pointed = head && abs(t) > back * 1.7 && abs(t) > 6
    drawPath(arcPath(c, r, s, if (pointed) t - way * back * 0.75 else t, pp), color, style = Stroke(w, cap = if (pointed) StrokeCap.Butt else StrokeCap.Round, join = StrokeJoin.Round))
    if (pointed) { val tip = c + ray(s + t) * rEnd; val b = s + t - way * back; val inn = c + ray(b) * (rEnd - h * 0.55f); val out = c + ray(b) * (rEnd + h * 0.55f)
        drawPath(TIP.apply { rewind(); moveTo(tip.x, tip.y); lineTo(inn.x, inn.y); lineTo(out.x, out.y); close() }, color) }
}
/** The small square that says 'right angle'. */
internal fun DrawScope.squareMark(c: Offset, s: Double, way: Int, k: Float, color: Color, w: Float = 3.dp.toPx()) { val u = ray(s) * k; val v = ray(s + 90 * way) * k; drawPath(MARK.apply { rewind(); moveTo(c.x + u.x, c.y + u.y); lineTo(c.x + u.x + v.x, c.y + u.y + v.y); lineTo(c.x + v.x, c.y + v.y) }, color, style = Stroke(w, join = StrokeJoin.Miter)) }

/** Pens for a drawn turn. */
internal class Pens(val start: Color, val end: Color, val arc: Color, val wash: Color)
internal val ON_LIGHT = Pens(Color(0xFF6C7C88), Hue.ink, Hue.deep, Hue.turn.copy(alpha = 0.5f))
internal val ON_DARK = Pens(Hue.chalk.copy(alpha = 0.85f), Color(0xFFFFE9B8), Hue.turn, Hue.turn.copy(alpha = 0.3f))

/** A whole drawn turn at [c]: start line (thin, round end), end line (thick), and the arc between them. [k] is pixels for one dp of the corner. [pen] is how thick the lines are: below 1 on small cards. */
internal fun DrawScope.corner(c: Offset, it: Corner, k: Float, pens: Pens = ON_LIGHT, square: Boolean = false, wash: Boolean = true, alpha: Float = 1f, upTo: Float = 1f, pen: Float = 1f) {
    val t = it.way * it.t * upTo.toDouble(); val r = it.r * k; val a = it.a * k; val thin = 2.25.dp.toPx() * pen; val thick = 4.5.dp.toPx() * pen
    fun Color.a() = copy(alpha = this.alpha * alpha)
    if (wash) wedge(c, r, it.s, t, pens.wash.a())
    if (square && it.t == 90 && upTo == 1f) squareMark(c, it.s, it.way, min(r, 16.dp.toPx()), pens.arc.a())
    val tip = c + ray(it.s) * a
    drawLine(pens.start.a(), c, tip, thin, StrokeCap.Round); drawCircle(pens.start.a(), 4.dp.toPx() * pen, tip)
    drawLine(pens.end.a(), c, c + ray(it.s + t) * a, thick, StrokeCap.Round)
    if (!(square && it.t == 90)) turnArc(c, r, it.s, t, pens.arc.a(), 3.dp * pen)
    drawCircle(pens.end.a(), 3.6.dp.toPx() * pen, c)
}
/** The box round a drawn turn, for a corner at 0, 0: left, top, right, bottom. */
internal fun Corner.box(): List<Float> { val d = listOf(Offset.Zero, ray(s) * a.toFloat(), ray(end) * a.toFloat()) + (0..12).map { ray(s + way * t * it / 12.0) * r.toFloat() }; return listOf(d.minOf { it.x }, d.minOf { it.y }, d.maxOf { it.x }, d.maxOf { it.y }) }
/** One scale for all of [cs], so that drawings can be compared, and at most [most]. */
internal fun scaleFor(cs: List<Corner>, w: Float, h: Float, most: Float) = cs.minOf { val b = it.box(); min(w / max(1f, b[2] - b[0]), h / max(1f, b[3] - b[1])) }.coerceAtMost(most)
internal fun Corner.centred(at: Offset, k: Float): Offset { val b = box(); return at - Offset((b[0] + b[2]) / 2, (b[1] + b[3]) / 2) * k }

/** Words written along a ring, upright enough to read: they turn over in the lower half. */
internal fun DrawScope.roundWord(set: GeoSetter, text: String, c: Offset, r: Float, deg: Double, color: Color, size: Float = 14f, alpha: Float = 1f) { if (alpha <= 0.02f) return
    val at = c + ray(deg) * r; val d = norm(deg); val lean = if (d in 0.0..180.0) 90 - d else 270 - d
    rotate(lean.toFloat(), at) { geo(set, text, at, sans(size.sp, color.copy(alpha = alpha), FontWeight.Bold)) } }

// ------------------------------------------------------------------------------------------------ a child from above

/** A child seen from above, looking in direction [look]. [u] is half of how wide the shoulders are. */
internal fun DrawScope.child(at: Offset, look: Double, u: Float, shirt: Color, plait: Boolean, alpha: Float = 1f) { fun Color.a() = copy(alpha = alpha)
    rotate((-look).toFloat(), at) { // now looking right
        drawRoundRect(Color(0x33000000).copy(alpha = 0.2f * alpha), at + Offset(-u * 0.72f, -u * 0.98f), Size(u * 1.7f, u * 2.05f), androidx.compose.ui.geometry.CornerRadius(u * 0.7f))
        for (y in listOf(-1f, 1f)) { drawLine(shirt.a(), at + Offset(0f, y * u * 0.78f), at + Offset(u * 0.62f, y * u * 0.70f), u * 0.42f, StrokeCap.Round); drawCircle(Hue.skin.a(), u * 0.2f, at + Offset(u * 0.92f, y * u * 0.62f)) }
        drawRoundRect(shirt.a(), at + Offset(-u * 0.52f, -u), Size(u * 1.02f, u * 2), androidx.compose.ui.geometry.CornerRadius(u * 0.5f))
        if (plait) { drawLine(Hue.hair.a(), at + Offset(-u * 0.4f, 0f), at + Offset(-u * 1.12f, u * 0.1f), u * 0.26f, StrokeCap.Round); drawCircle(Hue.bulb.a(), u * 0.17f, at + Offset(-u * 1.16f, u * 0.1f)) }
        drawCircle(Hue.skin.a(), u * 0.5f, at + Offset(u * 0.14f, 0f)); drawCircle(Hue.hair.a(), u * 0.52f, at + Offset(-u * 0.04f, 0f)); drawCircle(Hue.skin.a(), u * 0.13f, at + Offset(u * 0.62f, 0f)) } }

/** What a scene is asking about, for tests that play it. */
internal val Shown = SemanticsPropertyKey<Any>("Shown")
internal fun SemanticsPropertyReceiver.shows(what: Any) { this[Shown] = what }

// ------------------------------------------------------------------------------------------------ the frame round every scene

/**
 * What every screen here is laid out in: up to two short sentences, then the scene in all the room that is left, then buttons.
 * The words keep the same place while they change, so the scene does not slide away under a finger: the room for [lines] lines (3 is two, and a quieter one for [more]) is always kept,
 * at every size of letters. [scene] gets its size in dp.
 */
@Composable
internal fun Place(say: String, ground: Brush, modifier: Modifier = Modifier, light: Boolean = false, more: String? = null, lines: Int = 2, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(w: Dp, h: Dp) -> Unit) {
    val ink = if (light) Hue.chalk else Hue.ink; val glow = if (light) Hue.bulb else Color(0xFF9A2A00); val font = LocalDensity.current.fontScale
    // Large letters break a sentence once more.
    val room = when { lines <= 1 -> 32f; lines == 2 -> 56f; lines == 3 -> 82f; else -> 104f } * font + if (lines > 1 && font > 1.1f) 26f * font else 0f
    Column(modifier.fillMaxSize().background(ground).padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp).heightIn(min = room.dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center), glow = glow)
            if (more != null) Say(more, style = sans(16.sp, ink.copy(alpha = 0.86f), FontWeight.Medium, TextAlign.Center), glow = glow) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { scene(maxWidth, maxHeight) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, pad)
    }
}

/** Places counted from the top left of the scene. */
@Composable internal fun Here(content: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxSize(), content = content)
/** A place that a screen reader (or a test) can find and press, and that a finger passes through: whatever lies under it follows the finger and hears real taps itself. */
@Composable internal fun Hush(says: String, at: Offset, size: Dp = 48.dp, onTap: () -> Unit) { val go = latest(onTap)
    Box(Modifier.offset { val h = size.toPx() / 2; IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(size).semantics { contentDescription = says; onClick { go.f(); true } }) }
/** Things side by side. With large letters they go on to a second line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(modifier: Modifier = Modifier, gap: Dp = 10.dp, content: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier, Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), content = content)

/** The main button of a scene. While it cannot be pressed it is a pale outline, and the words above say what it waits for. */
@Composable internal fun Go(text: String, on: Boolean = true, light: Boolean = false, wide: Dp = 150.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 54.dp).widthIn(min = wide), color = if (on) Ella.purple else if (light) Color(0x22FFFFFF) else Color(0x14000000), shape = RoundedCornerShape(30.dp), border = null, enabled = on) {
    T(text, sans(20.sp, if (on) Ella.white else if (light) Hue.chalk.copy(alpha = 0.6f) else Hue.ink.copy(alpha = 0.55f), FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = 26.dp, vertical = 12.dp)) }

/** A choice: words on a slip of paper. */
@Composable internal fun Slip(text: String, picked: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, size: Float = 17f, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 50.dp).widthIn(min = 60.dp), color = if (picked) Hue.turn else Ella.white, shape = RoundedCornerShape(14.dp), border = if (picked) Hue.deep else Color(0x33000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = enabled) {
    T(text, sans(size.sp, Hue.ink, if (picked) FontWeight.Bold else FontWeight.SemiBold, TextAlign.Center), Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) }

/** Turns something without dragging: one [step] a tap, and it runs while held. */
@Composable
internal fun TurnButton(left: Boolean, enabled: Boolean = true, light: Boolean = false, says: String = if (left) "Turn anticlockwise" else "Turn clockwise", onStep: () -> Unit) { val go = latest(onStep); val scope = rememberCoroutineScope(); var down by remember { mutableStateOf(false) }; val ink = if (light) Hue.chalk else Hue.ink
    Canvas(Modifier.size(54.dp).graphicsLayer { alpha = if (enabled) 1f else 0.35f; scaleX = if (down) 0.95f else 1f; scaleY = scaleX }.background(if (light) Color(0x26FFFFFF) else Ella.white, CircleShape).border(1.dp, if (light) Color(0x40FFFFFF) else Color(0x33000000), CircleShape)
        .semantics { contentDescription = says; if (enabled) onClick { go.f(); true } }
        .then(if (!enabled) Modifier else Modifier.pointerInput(Unit) { detectTapGestures(onPress = { down = true; go.f(); val run = scope.launch { delay(420); while (true) { go.f(); delay(110) } }
            // The button may be switched off, or leave, while it is held. Then this is cut short, and the turning must stop with it.
            try { tryAwaitRelease() } finally { run.cancel(); down = false } }) })) {
        val c = Offset(size.width / 2, size.height / 2); turnArc(c, 12.dp.toPx(), if (left) -40.0 else 220.0, if (left) 260.0 else -260.0, ink, 3.dp) } }
