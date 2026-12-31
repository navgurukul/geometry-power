package org.navgurukul.geometry.g06

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.sans
import kotlin.math.min
import kotlin.math.roundToInt

/** A flag maker's shop: unbleached cotton, indigo and madder cloth, brass, and a yellow tape. */
internal object Shop {
    val cotton = Color(0xFFFDF4E3)
    val card = Color(0xFFFFFCF5)
    val wood = Color(0xFFD9A870)
    val woodDark = Color(0xFFB98048)
    val indigo = Color(0xFF2B3A78)
    val indigoDeep = Color(0xFF1A2553)
    val motif = Color(0xFF7F90CF)
    val madder = Color(0xFFCB3F48)
    val madderDeep = Color(0xFF93262F)
    val marigold = Color(0xFFF7A928)
    val teal = Color(0xFF128A84)
    /** Teal cloth pale enough for a dark letter to lie on. */
    val mint = Color(0xFF7FC9C1)
    val tape = Color(0xFFFFDA66)
    val tapeEdge = Color(0xFFDDA62B)
    val ink = Color(0xFF38281A)
    val muted = Color(0xFF6B5842)
    val chalk = Color(0xFFFDFBF3)
    val brass = Color(0xFFE3B04B)
    val brassDark = Color(0xFF9A6E1C)
}

/**
 * One screen of the shop: what to do at the top, the work in the middle, hands at the bottom. On a tall phone the work grows; on a short one it shrinks, and scrolls if it must.
 * [foot] is the least height of the hands: as much as the tallest set of buttons this screen can bring while a finger is at work, so that the work never slides away under it.
 * [lead]: the first of the hands keeps its place, whatever comes under it. A slider needs that.
 */
@Composable
internal fun Table(task: String, under: String = "", ground: Color = Shop.cotton, ink: Color = Ella.ink, glow: Color = Ella.purpleDark, foot: @Composable () -> Dp = { 0.dp }, lead: Boolean = false, pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(ground)) { val font = LocalDensity.current.fontScale
    val roomy = ((maxHeight.value - 260 * (font - 1) - 230) / 480).coerceIn(0.62f, 1f)
    CompositionLocalProvider(LocalRoomy provides roomy, LocalWide provides maxWidth - 36.dp) { Column(Modifier.fillMaxSize()) {
        // Two lines of words always have their place, or three when the letters are large, so the work does not jump when one line becomes two.
        Spread(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Column(Modifier.fillMaxWidth().heightIn(min = ((if (font > 1.15f) 76 else 56) * font).dp), Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Say(task, style = sans(19.sp, ink, FontWeight.SemiBold), glow = glow)
                if (under.isNotEmpty()) Say(under, style = sans(16.sp, ink.copy(alpha = 0.78f)), glow = glow) }
            content() }
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp).heightIn(min = foot()), Arrangement.spacedBy(10.dp, if (lead) Alignment.Top else Alignment.CenterVertically), Alignment.CenterHorizontally, pad) } } }
/** How high the hands are, with letters of this size: the main button, a quiet one, a card with a choice, and a word that can be tapped. */
@Composable internal fun mainHigh() = (43 * LocalDensity.current.fontScale + 28).dp
@Composable internal fun quietHigh() = maxOf(48f, 22.5f * LocalDensity.current.fontScale + 26).dp
@Composable internal fun choiceHigh() = maxOf(52f, 24 * LocalDensity.current.fontScale + 26).dp
@Composable internal fun wordHigh() = maxOf(50f, 21 * LocalDensity.current.fontScale + 24).dp
/** A slider is 54 high, and 10 lie between it and what comes under it. */
internal val LEVER = 64.dp
/** How much of its full height a scene may take: less on a short phone, or with large letters. */
internal val LocalRoomy = compositionLocalOf { 1f }
/** A scene [dp] high, less where there is less room. Where some is left over it may grow up to [most] times as high. */
@Composable internal fun Modifier.tall(dp: Int, most: Float = 1.4f): Modifier { val h = (dp * LocalRoomy.current).dp; return layoutId(Grows(h, most)).height(h) }
/** A scene that is square at first, as wide as the screen but never wider than [max]. Its height may grow like any other. */
@Composable internal fun Modifier.square(max: Dp, most: Float): Modifier { val side = minOf(max, LocalWide.current); return width(side).layoutId(Grows(side, most)).height(side) }
private val LocalWide = compositionLocalOf { 324.dp }
private class Grows(val from: Dp, val most: Float)
/** A column that uses all its height: first the scenes grow, then the gaps open a little, and what is still left lies above and below the work. */
@Composable private fun Spread(modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { items, c -> val gap = 14.dp.roundToPx(); val free = c.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity); val n = items.size
    val grows = items.map { it.layoutId as? Grows }; val done = arrayOfNulls<Placeable>(n); var used = gap * (n - 1); var more = 0
    for (i in 0 until n) { val g = grows[i]; if (g == null) { done[i] = items[i].measure(free); used += done[i]!!.height } else { val h = g.from.roundToPx(); used += h; more += (h * (g.most - 1)).roundToInt() } }
    val share = if (more == 0) 0f else ((c.minHeight - used) / more.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until n) grows[i]?.let { g -> val h = (g.from.roundToPx() * (1 + (g.most - 1) * share)).toInt(); done[i] = items[i].measure(free.copy(minHeight = h, maxHeight = h)) }
    val high = done.sumOf { it!!.height } + gap * (n - 1); val rest = (c.minHeight - high).coerceAtLeast(0); val wider = if (n < 2) 0 else min(10.dp.roundToPx(), rest / n); val first = if (n < 2) 0 else (rest - wider * (n - 1)) * 2 / 5
    layout(c.maxWidth, maxOf(high, c.minHeight)) { var y = 0; done.forEachIndexed { i, p -> if (i == 1) y += first; p!!.place((c.maxWidth - p.width) / 2, y); y += p.height + gap + wider } } }

/** A number that takes its time, unless the phone asks for less movement. */
@Composable internal fun slowly(to: Float, ms: Int = 500): Float { val v by animateFloatAsState(to, if (LocalStill.current) snap() else tween(ms), label = "slowly"); return v }

// ---- Cloth ----

/** Woven cloth of one colour, with a small printed motif if asked. One little tile, painted once. */
@Composable internal fun rememberWeave(ground: Color, motif: Color? = null, tile: Dp = 30.dp): Brush { val d = LocalDensity.current
    return remember(ground, motif, tile, d) { val n = with(d) { tile.roundToPx() }.coerceAtLeast(8); val img = ImageBitmap(n, n); val s = n.toFloat()
        CanvasDrawScope().draw(d, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(s, s)) { drawRect(ground); val step = s / 12
            for (i in 0 until 12) { drawLine(Color.White.copy(alpha = 0.055f), Offset(0f, (i + 0.5f) * step), Offset(s, (i + 0.5f) * step), step * 0.42f); drawLine(Color.Black.copy(alpha = 0.05f), Offset((i + 0.5f) * step, 0f), Offset((i + 0.5f) * step, s), step * 0.42f) }
            if (motif != null) { val c = Offset(s / 2, s / 2); val r = s * 0.075f; drawCircle(motif, r * 0.7f, c); for (o in listOf(Offset(0f, -1f), Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f))) drawCircle(motif.copy(alpha = 0.75f), r * 0.62f, c + o * (r * 1.9f))
                for (o in listOf(Offset(0f, 0f), Offset(s, 0f), Offset(0f, s), Offset(s, s))) drawCircle(motif.copy(alpha = 0.5f), r * 0.5f, o) } }
        ShaderBrush(ImageShader(img, TileMode.Repeated, TileMode.Repeated)) } }

/** Where shape units sit on the screen: [c] is the screen place of the shape's (0, 0), [k] pixels for one unit. y grows up. */
internal class View(val c: Offset, val k: Float) { fun at(p: P) = Offset(c.x + (p.x * k).toFloat(), c.y - (p.y * k).toFloat()); fun back(o: Offset) = P((o.x - c.x) / k, (c.y - o.y) / k) }
/** The edge as it lies on the screen. A scene that moves passes its own [into], so that no path is made on every frame. */
internal fun Edge.path(v: View, into: Path = Path()): Path = into.apply { rewind(); rail.pts.forEachIndexed { i, p -> val o = v.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (!open) close() }
internal fun pathOf(ps: List<Offset>, close: Boolean = false) = Path().apply { ps.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (close) close() }

/** A cut piece of cloth. Its edge is exactly the path: no outline to thicken or round it. The lighter hem lies inside. */
internal fun DrawScope.patch(path: Path, fill: Brush, hem: Color = Color.White.copy(alpha = 0.30f), lift: Dp = 3.dp, wide: Dp = 5.dp) {
    if (lift > 0.dp) translate(lift.toPx() * 0.4f, lift.toPx()) { drawPath(path, Color.Black.copy(alpha = 0.18f)) }
    drawPath(path, fill)
    clipPath(path) { drawPath(path, hem, style = Stroke(wide.toPx() * 2, join = StrokeJoin.Miter, miter = 20f)) } }
/** The same edge as a cord laid down: for shapes that may be open. */
internal fun DrawScope.cord(path: Path, color: Color, width: Dp = 4.5.dp, twist: Color? = Color.White.copy(alpha = 0.35f)) { val w = width.toPx()
    // The join must stay pointed even at 15 degrees, or a true corner would look cut off.
    drawPath(path, color, style = Stroke(w, cap = StrokeCap.Butt, join = StrokeJoin.Miter, miter = 8f))
    if (twist != null) drawPath(path, twist, style = Stroke(w * 0.36f, join = StrokeJoin.Miter, miter = 8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.9f, w * 1.2f)))) }

/** A wooden table top. Its grain is worked out once for each size, since moving scenes draw it on every frame. */
internal fun DrawScope.wood(r: Rect, ground: Color = Shop.wood, grain: Color = Shop.woodDark) { drawRect(ground, r.topLeft, r.size)
    val (dark, light) = grains.getOrPut(Triple(r.width, r.height, density)) { if (grains.size > 7) grains.clear(); val both = Path() to Path(); var y = 9.dp.toPx(); var i = 0
        while (y < r.height) { val a = 3.dp.toPx() * (1 + i % 3); (if (i % 4 == 0) both.first else both.second).apply { moveTo(0f, y); cubicTo(r.width * 0.3f, y - a, r.width * 0.6f, y + a, r.width, y - a * 0.4f) }; y += (13 + 7 * (i % 3)).dp.toPx(); i++ }; both }
    val pen = Stroke(1.4.dp.toPx()); translate(r.left, r.top) { drawPath(dark, grain.copy(alpha = 0.32f), style = pen); drawPath(light, grain.copy(alpha = 0.16f), style = pen) } }
private val grains = HashMap<Triple<Float, Float, Float>, Pair<Path, Path>>()

// ---- The tape and the words ----

/** The tailor's tape. Every straight piece prints the same short bar, however long it was. [most] keeps room for that many. */
@Composable internal fun Tape(p: Printed, modifier: Modifier = Modifier, most: Int = 4) = Canvas(modifier.fillMaxWidth().widthIn(max = 420.dp).height(46.dp).semantics { contentDescription = p.say() }) { tape(p, most) }
internal fun DrawScope.tape(p: Printed, most: Int = 4) {
    val h = size.height - 6.dp.toPx(); val top = 3.dp.toPx(); val mid = top + h / 2; val dp = 1.dp.toPx()
    drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(0f, top + 2.5f * dp), Size(size.width, h), CornerRadius(5 * dp)); drawRoundRect(Shop.tape, Offset(0f, top), Size(size.width, h), CornerRadius(5 * dp))
    drawLine(Shop.tapeEdge, Offset(0f, top + 1.2f * dp), Offset(size.width, top + 1.2f * dp), 2.4f * dp); drawLine(Shop.tapeEdge, Offset(0f, top + h - 1.2f * dp), Offset(size.width, top + h - 1.2f * dp), 2.4f * dp)
    var t = 14 * dp; while (t < size.width - 14 * dp) { drawLine(Shop.brassDark.copy(alpha = 0.55f), Offset(t, top + h - 2 * dp), Offset(t, top + h - 6 * dp), dp); t += 8 * dp }
    drawRoundRect(Shop.brass, Offset(0f, top - dp), Size(9 * dp, h + 2 * dp), CornerRadius(3 * dp)); drawCircle(Shop.brassDark, 1.8f * dp, Offset(4.5f * dp, mid))
    // A bar is 28dp and a corner 14dp, or all a little less when there are many.
    val n = maxOf(most, p.bars); val k = min(1f, (size.width - 46 * dp) / (n * 42 * dp)); var x = 26 * dp; val pen = Stroke(3.4f * dp, cap = StrokeCap.Round, join = StrokeJoin.Miter)
    // A corner looks the same wherever it is printed, and so does the home mark at the end, which is the first corner again.
    val corner = { m: Mark, at: Float -> val w = 12 * dp * k; val up = if (m == Mark.INNER) -1 else 1
        drawPath(Path().apply { if (m == Mark.SOFT) { moveTo(at - w / 2, mid + 5 * dp); cubicTo(at - w / 2, mid - 8 * dp, at + w / 2, mid - 8 * dp, at + w / 2, mid + 5 * dp) } else { moveTo(at - w / 2, mid + 6 * dp * up); lineTo(at, mid - 6 * dp * up); lineTo(at + w / 2, mid + 6 * dp * up) } }, if (m == Mark.NOTCH) Shop.ink else Shop.madderDeep, style = pen) }
    val ring = { at: Float -> drawCircle(Shop.madder, 11 * dp * maxOf(k, 0.75f), Offset(at, mid), style = Stroke(2.6f * dp)) }
    for ((i, m) in p.marks.withIndex()) { val last = i == p.marks.lastIndex; val part = if (last) p.part.toFloat() else 1f; val w = 12 * dp * k
        when (m) {
            Mark.BAR -> { val from = x + w / 2 + 2 * dp; drawLine(Shop.ink, Offset(from, mid), Offset(from + (28 * dp * k - 4 * dp) * part, mid), 7 * dp, StrokeCap.Butt); x += 28 * dp * k + w }
            Mark.WAVE -> { val from = x + w / 2 + 2 * dp; val l = 28 * dp * k - 4 * dp; val q = (0..(12 * part).roundToInt()).map { val u = it / 12f; Offset(from + l * u, mid + 4 * dp - 4 * 11 * dp * u * (1 - u)) }; if (q.size > 1) drawPath(pathOf(q), Shop.madderDeep, style = Stroke(6 * dp)); x += 28 * dp * k + w }
            Mark.NOTCH, Mark.INNER, Mark.SOFT -> { corner(m, x); if (i == 0) ring(x) }
            // The tape itself comes to a ragged end.
            Mark.END -> { val e = x - w / 2 + 3 * dp; val zig = (0..6).map { Offset(e + (if (it % 2 == 0) 0f else 6 * dp), top - dp + (h + 2 * dp) * it / 6) }; drawPath(pathOf(zig + Offset(size.width + dp, top + h + 2 * dp) + Offset(size.width + dp, top - 2 * dp), true), Shop.cotton); drawPath(pathOf(zig), Shop.madder, style = Stroke(2 * dp, join = StrokeJoin.Miter)) } } }
    if (p.home) { corner(p.marks.first(), x); ring(x) }
}

internal enum class Lit { OFF, ON, OUT }
/** The room the three words need, or the name they close up into. Where they will come later, leave it free with [Air]. */
@Composable internal fun wordsHigh() = maxOf(76f, 62 * LocalDensity.current.fontScale + 14).dp
/** The three words, dark until the finger earns them. When all three are lit they close up into one name. With [onTap] each can be chosen where it stands. */
@Composable internal fun Words(closed: Lit, straight: Lit, three: Lit, modifier: Modifier = Modifier, sides: Int = 3, joined: String? = null, onTap: ((String) -> Unit)? = null) = Box(modifier.fillMaxWidth().heightIn(min = wordsHigh()), Alignment.TopCenter) {
    if (joined != null) { val still = LocalStill.current; val grow = remember(joined) { Animatable(if (still) 1f else 0.8f) }; LaunchedEffect(joined) { grow.animateTo(1f, spring(0.5f, 500f)) }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer { scaleX = grow.value; scaleY = grow.value }.drawBehind { label(Lit.ON) }.padding(horizontal = 26.dp, vertical = 5.dp)) { T(joined, display(25.sp, Shop.ink)) }
            T("closed + straight + $sides sides", sans(15.sp, Shop.muted, FontWeight.SemiBold)) } }
    else Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), Arrangement.spacedBy(8.dp)) { for ((w, lit) in listOf(CLOSED to closed, STRAIGHT to straight, (if (sides == 1) "1 side" else "$sides sides") to three)) Word(w, lit, Modifier.weight(1f), onTap = onTap?.let { { it(w) } }) } }
/** A cloth label with a stitched border: bright with a tick when it holds, dark with a cross when it fails. */
@Composable internal fun Word(text: String, lit: Lit, modifier: Modifier = Modifier, spare: Boolean = false, onTap: (() -> Unit)? = null) { val glow = slowly(if (lit == Lit.OFF) 0f else 1f, 260)
    val body: @Composable () -> Unit = { Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
        if (lit != Lit.OFF) Canvas(Modifier.size(if (text.length > 9) 10.dp else 13.dp)) { val w = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round); val s = size.width; drawPath(Path().apply { if (lit == Lit.ON) { moveTo(s * 0.08f, s * 0.55f); lineTo(s * 0.38f, s * 0.84f); lineTo(s * 0.92f, s * 0.18f) } else { moveTo(s * 0.16f, s * 0.16f); lineTo(s * 0.84f, s * 0.84f); moveTo(s * 0.84f, s * 0.16f); lineTo(s * 0.16f, s * 0.84f) } }, if (lit == Lit.ON) Shop.ink else Shop.chalk, style = w) }
        T(text, sans(if (text.length > 9) 14.sp else 16.sp, if (lit == Lit.OUT) Shop.chalk else if (lit == Lit.ON) Shop.ink else Shop.muted, FontWeight.Bold, TextAlign.Center), Modifier.weight(1f, fill = false).padding(start = if (lit == Lit.OFF) 0.dp else if (text.length > 9) 3.dp else 5.dp)) } }
    val says = if (spare) "$text, " + (if (lit == Lit.ON) "given" else "not given") else "$text, " + when (lit) { Lit.OFF -> "not known yet"; Lit.ON -> "yes"; Lit.OUT -> "no" }
    if (onTap != null) Press(onTap, modifier.heightIn(min = 50.dp).semantics { contentDescription = says }, color = Color.Transparent, shape = RoundedCornerShape(12.dp), border = null) { Box(Modifier.fillMaxWidth().drawBehind { label(lit, glow, raised = true) }.padding(horizontal = 4.dp, vertical = 12.dp), Alignment.Center) { body() } }
    else Box(modifier.heightIn(min = 46.dp).drawBehind { label(lit, glow) }.semantics(mergeDescendants = true) { contentDescription = says }.padding(horizontal = 4.dp, vertical = 11.dp), Alignment.Center) { body() } }
/** A label only to be read lies flat. One that can be tapped is [raised]: it has a shadow, and a firm edge while it is dark. */
private fun DrawScope.label(lit: Lit, glow: Float = 1f, raised: Boolean = false) { val r = CornerRadius(10.dp.toPx()); val on = if (lit == Lit.OUT) Shop.madderDeep else Shop.marigold
    if (raised) drawRoundRect(Color.Black.copy(alpha = 0.16f), Offset(0f, 2.5.dp.toPx()), size, r)
    if (lit != Lit.OFF) drawRoundRect(on.copy(alpha = glow), Offset.Zero, size, r) else { drawRoundRect(if (raised) Shop.card else Color(0xFFF3E6CE), Offset.Zero, size, r); if (raised) { drawRoundRect(Shop.muted.copy(alpha = 0.6f), Offset.Zero, size, r, style = Stroke(1.5.dp.toPx())); return } }
    val m = 3.5.dp.toPx(); drawRoundRect(if (lit == Lit.OFF) Shop.muted.copy(alpha = 0.55f) else if (lit == Lit.OUT) Shop.chalk.copy(alpha = 0.6f) else Shop.ink.copy(alpha = 0.45f), Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(7.dp.toPx()), style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))) }
/** The words as an edge earns them. While it is still being walked, nothing is known that is not yet printed. */
@Composable internal fun WordsOf(p: Printed, name: String? = null, most: Boolean = p.home || p.stuck) = Words(if (p.home) Lit.ON else if (p.stuck && most) Lit.OUT else Lit.OFF, if (p.bent) Lit.OUT else if (most) Lit.ON else Lit.OFF, if (p.done == 3) Lit.ON else if (p.done > 3) Lit.OUT else Lit.OFF, sides = if (p.done > 3) p.done else 3, joined = name)

// ---- Hands ----

/** A place on a drawing that a screen reader (and a test) can press. It lets fingers through to the drawing under it. */
@Composable internal fun Ear(says: String, at: Offset, size: Dp = 48.dp, onTap: () -> Unit) = Box(Modifier.offset { val h = size.toPx() / 2; IntOffset((at.x - h).roundToInt(), (at.y - h).roundToInt()) }.size(size).semantics { contentDescription = says; onClick { onTap(); true } })

/** A slider like a sewing machine's stitch lever: a brass knob on a ruled bar. The knob follows from the first pixel, wherever it is touched. */
@Composable internal fun Slide(value: Float, tag: String, says: String, modifier: Modifier = Modifier, dark: Boolean = false, onValue: (Float) -> Unit) { val d = LocalDensity.current; var wide by remember { mutableFloatStateOf(1f) }; val m = with(d) { 26.dp.toPx() }
    fun to(x: Float) = onValue(((x - m) / (wide - 2 * m).coerceAtLeast(1f)).coerceIn(0f, 1f))
    Canvas(modifier.fillMaxWidth().height(54.dp).testTag(tag).onSizeChanged { wide = it.width.toFloat() }.semantics { contentDescription = says; progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f); setProgress { onValue(it.coerceIn(0f, 1f)); true } }
        .finger(onDown = { to(it.x); true }, onMove = { at, _ -> to(at.x) })) {
        val y = size.height * 0.42f; val w = size.width - 2 * m; val line = if (dark) Shop.chalk else Shop.ink
        drawLine(line.copy(alpha = 0.22f), Offset(m, y), Offset(size.width - m, y), 8.dp.toPx(), StrokeCap.Round); drawLine(Shop.brass, Offset(m, y), Offset(m + w * value, y), 8.dp.toPx(), StrokeCap.Round)
        for (i in 0..10) { val x = m + w * i / 10; drawLine(line.copy(alpha = 0.45f), Offset(x, y + 13.dp.toPx()), Offset(x, y + (if (i % 5 == 0) 24 else 19).dp.toPx()), 1.6.dp.toPx()) }
        brassKnob(Offset(m + w * value, y), 21.dp.toPx()) } }

/** The shine on a knob, painted once for each size: a knob is drawn on every frame while it breathes. */
private val shines = HashMap<Float, Brush>()
internal fun DrawScope.brassKnob(c: Offset, r: Float, held: Float = 0f) { drawCircle(Color.Black.copy(alpha = 0.22f), r, c + Offset(0f, r * 0.14f)); drawCircle(Shop.brassDark, r, c)
    translate(c.x, c.y) { drawCircle(shines.getOrPut(r) { if (shines.size > 7) shines.clear(); Brush.radialGradient(listOf(Color(0xFFFFE29A), Shop.brass, Color(0xFFC08A2C)), Offset(-r * 0.3f, -r * 0.4f), r * 1.5f) }, r * 0.9f, Offset.Zero) }
    drawCircle(Shop.brassDark.copy(alpha = 0.55f), r * 0.58f, c, style = Stroke(r * 0.07f)); for (i in -1..1) drawLine(Shop.brassDark.copy(alpha = 0.7f), c + Offset(i * r * 0.22f, -r * 0.24f), c + Offset(i * r * 0.22f, r * 0.24f), r * 0.09f, StrokeCap.Round); if (held > 0) drawCircle(Shop.brass.copy(alpha = 0.35f * held), r * 1.35f, c, style = Stroke(r * 0.12f)) }

/** A quiet choice cut from card. Pale and flat while it is not [ready]: the words can be read, but there is nothing to judge yet. */
@Composable internal fun Choice(text: String, modifier: Modifier = Modifier, on: Boolean = false, ready: Boolean = true, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 52.dp), color = if (on) Shop.marigold else if (ready) Shop.card else Color.Transparent, shape = RoundedCornerShape(14.dp), border = if (on) Shop.brassDark else Shop.muted.copy(alpha = if (ready) 0.35f else 0.18f), borderWidth = if (on) 2.dp else 1.5.dp, enabled = ready) {
    T(text, sans(18.sp, if (ready) Shop.ink else Shop.muted, FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = 12.dp, vertical = 13.dp)) }

/** A small card with one shape laid on it, [tall] high, or as high as its place allows when that is null. [even] draws every shape 100 long to one scale. */
@Composable internal fun Swatch(e: Edge, says: String, modifier: Modifier = Modifier, on: Boolean = false, tall: Dp? = 104.dp, fill: Color = Shop.madder, asCord: Boolean = e.open, note: String = "", noteOn: Boolean = false, even: Boolean = false, onTap: () -> Unit) = Press(onTap, modifier.semantics { contentDescription = says + if (on) ", chosen" else "" }, color = if (on) Color(0xFFFFEDBF) else Shop.card, shape = RoundedCornerShape(14.dp), border = if (on) Shop.brassDark else Shop.muted.copy(alpha = 0.28f), borderWidth = if (on) 3.dp else 1.dp) {
    val weave = rememberWeave(fill)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().then(if (tall != null) Modifier.height(tall) else Modifier.weight(1f))) { val m = e.middle; val q = e.rail.pts; val w = q.maxOf { it.x } - q.minOf { it.x }; val h = q.maxOf { it.y } - q.minOf { it.y }
            val fit = min((size.width - 14.dp.toPx()) / w.toFloat().coerceAtLeast(1f), (size.height - 14.dp.toPx()) / h.toFloat().coerceAtLeast(1f)); val s = min(fit, if (even) (min(size.height, size.width) - 14.dp.toPx()) / 100 else density); val v = View(Offset(center.x - (m.x * s).toFloat(), center.y + (m.y * s).toFloat()), s)
            val p = e.path(v); if (asCord) cord(p, fill, 4.dp) else patch(p, weave)
            if (on) { val c = Offset(size.width - 13.dp.toPx(), 13.dp.toPx()); drawCircle(Shop.brassDark, 9.dp.toPx(), c); drawPath(pathOf(listOf(c + Offset(-4.5f, 0.5f) * density, c + Offset(-1f, 4f) * density, c + Offset(5f, -4f) * density)), Shop.chalk, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)) } }
        if (note.isNotEmpty()) T(note, sans(14.sp, if (noteOn) Shop.ink else Shop.madderDeep, FontWeight.Bold, TextAlign.Center), Modifier.padding(start = 2.dp, end = 2.dp, bottom = 7.dp)) } }

/** Leaves room without a word. */
@Composable internal fun Air(h: Dp) = Box(Modifier.height(h).width(1.dp).clearAndSetSemantics { })
