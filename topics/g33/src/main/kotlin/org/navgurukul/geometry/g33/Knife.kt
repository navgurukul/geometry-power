package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Long things that lie on a board. [long] is how long the piece is, counted in half-widths. */
internal enum class Veg(val word: String, val skin: Color, val flesh: Color, val core: Color, val long: Double) {
    CARROT("carrot", Color(0xFFF2701D), Color(0xFFFFA04D), Color(0xFFFFC98A), 6.4), OKRA("okra", Color(0xFF5E9B2E), Color(0xFFCDE59A), Color(0xFFF7F8DC), 7.0),
    LOTUS("lotus stem", Color(0xFFCB9C6A), Color(0xFFFFF2DC), Color(0xFF6B4423), 4.4), PIPE("pipe", Color(0xFF8E9AA8), Color(0xFFDDE4EA), Color(0xFF39434E), 6.4);
    /** The outline cut straight across, one unit from middle to edge. */
    val across: List<P> by lazy { if (this != OKRA) List(72) { P.polar(1.0, it * 5.0) } else List(100) { i -> val a = i * 3.6; val c = cos(abs((a % 72) - 36) * PI / 180); P.polar((0.80 / max(0.80, c)).let { k -> 0.80 / c * 0.86 + 0.14 * k }.coerceAtMost(1.0), a + 90 + 36) } }
    /** Tunnels that run all along it. */
    val holes: List<Pair<P, Double>> by lazy { when (this) { LOTUS -> List(8) { P.polar(0.60, it * 45.0 + 90) to 0.165 } + (P.O to 0.13); PIPE -> listOf(P.O to 0.80); else -> emptyList() } }
    val a get() = if (this == OKRA) "an okra" else "a $word" }

/** What a knife leaves when it stands upright and is turned [off] degrees from straight across: the width along the knife is stretched, the height is not. */
internal object Chop {
    fun stretch(off: Double) = 1 / cos(min(abs(off), 89.5) * PI / 180)
    private fun put(ps: List<P>, off: Double, long: Double): List<P> { val k = stretch(off); val end = long / 2 / sin(max(abs(off), 0.5) * PI / 180); return ps.map { P((it.x * k).coerceIn(-end, end), it.y) } }
    fun face(v: Veg, off: Double) = put(v.across, off, v.long)
    fun holes(v: Veg, off: Double): List<List<P>> = v.holes.map { (c, r) -> put(List(36) { c + P.polar(r, it * 10.0) }, off, v.long) }.filter { h -> h.maxOf { it.x } - h.minOf { it.x } > 0.03 }
    /** How many times longer than wide the face is. */
    fun ratio(v: Veg, off: Double) = face(v, off).let { f -> (f.maxOf { it.x } - f.minOf { it.x }) / (f.maxOf { it.y } - f.minOf { it.y }) } }

/** A cut slice, square on, [r] pixels from middle to skin. [flat] below 1 shows it still turning to us. */
internal fun DrawScope.slab(v: Veg, off: Double, c: Offset, r: Float, path: Path, px: Float, flat: Float = 1f) = scale(max(0.04f, flat), 1f, c) { fun lay(ps: List<P>) = path.shape(ps.map { c + Offset((it.x * r).toFloat(), (-it.y * r).toFloat()) })
    lay(Chop.face(v, off)); translate(1.5f * px, 3 * px) { drawPath(path, Color(0x33000000)) }; drawPath(path, v.flesh); drawPath(path, v.skin, style = Stroke(5 * px, join = StrokeJoin.Round))
    val k = Chop.stretch(off).toFloat(); val end = (v.long / 2 / sin(max(abs(off), 0.5) * PI / 180)).toFloat()
    if (v == Veg.CARROT) { drawOval(v.core, c - Offset(0.42f * r * min(k, end * 2), 0.42f * r), Size(0.84f * r * min(k, end * 2), 0.84f * r)); for (i in 0 until 12) { val a = i * PI / 6; val o = Offset((cos(a) * r * k).toFloat(), (sin(a) * r).toFloat()); if (abs(o.x) * 0.8f < end * r) drawLine(v.skin.copy(alpha = 0.45f), c + o * 0.50f, c + o * 0.80f, 1.4f * px) } }
    if (v == Veg.OKRA) for (i in 0 until 5) { val a = (i * 72 + 90) * PI / 180; val o = c + Offset((cos(a) * r * 0.50 * k).toFloat(), (-sin(a) * r * 0.50).toFloat()); drawOval(Color.White, o - Offset(0.17f * r * k, 0.17f * r), Size(0.34f * r * k, 0.34f * r)); drawOval(Color(0xFF9DBB63), o - Offset(0.09f * r * k, 0.09f * r), Size(0.18f * r * k, 0.18f * r)) }
    for (h in Chop.holes(v, off)) { lay(h); drawPath(path, v.core); drawPath(path, Color(0x33000000), style = Stroke(1.5f * px)) } }

/** A steel tray. */
private fun DrawScope.tray(r: Rect, px: Float, shine: Brush) { val c = CornerRadius(34 * px); drawRoundRect(Color(0x40602000), r.topLeft + Offset(0f, 5 * px), r.size, c); drawRoundRect(shine, r.topLeft, r.size, c); drawRoundRect(Color(0xFF8D99A5), r.topLeft, r.size, c, style = Stroke(2 * px)); val i = r.deflate(9 * px); drawRoundRect(Color(0x66FFFFFF), i.topLeft, i.size, CornerRadius(27 * px), style = Stroke(1.6f * px)) }

/** The kitchen board from above: a long thing on it, a knife over it that can be turned, and the tray with the slices behind. */
@Composable
private fun BoxWithConstraintsScope.Board(v: Veg, lie: Double, off: Double, onOff: (Double) -> Unit, chop: Float, goal: Double?, mine: Double?, step: Any, free: Boolean, still: Boolean, measure: String? = null, inTray: DrawScope.(Rect, Float) -> Unit = { _, _ -> }) { val px = dp(1.dp); val s = constraints.box(); val path = remember { Path() }; val set = rememberGeo(); val buzz = rememberBuzz()
    val trayR = remember(s, px) { Rect(12 * px, 4 * px, s.width - 12 * px, s.height * 0.37f) }; val board = remember(s, px) { Rect(12 * px, s.height * 0.40f, s.width - 12 * px, s.height - 2 * px) }
    val shine = remember(trayR) { Brush.linearGradient(listOf(Color(0xFFF7FAFC), Color(0xFFC3CDD6), Color(0xFFEFF3F6), Color(0xFFB4C0CB)), trayR.topLeft, trayR.bottomRight) }; val wood = remember(board) { Brush.verticalGradient(listOf(Color(0xFFE9B878), Color(0xFFD39B56)), board.top, board.bottom) }
    val c = board.center; val r = min(board.height * 0.18f, 42 * px); val shape = remember { Path() }
    // Both slices have to fit side by side.
    val wide = max(goal?.let { o -> Chop.face(v, o).maxOf { it.x } } ?: 1.0, mine?.let { o -> Chop.face(v, o).maxOf { it.x } } ?: 1.0).toFloat(); val small = min(min(trayR.height * 0.36f, 34 * px), trayR.width * 0.195f / wide)
    fun turnTo(d: Double) { var x = d; while (x > 90) x -= 180; while (x < -90) x += 180; val was = off; val t = if (abs(x) < 3) 0.0 else if (abs(x) > 87) 90.0 else x; if (t != was && (t == 0.0 || t == 90.0)) buzz(); onOff(t) }
    var raw by remember(step) { mutableDoubleStateOf(off) }
    Canvas(Modifier.fillMaxSize().testTag("board").semantics { contentDescription = "${v.a.cap()} on a board. The knife is turned ${Math.round(abs(off))} degrees from straight across."; progressBarRangeInfo = ProgressBarRangeInfo(off.toFloat(), -90f..90f); setProgress { turnTo(it.toDouble()); true } }
        .fingerFor(step, onDown = { at -> raw = off; free && at.y > board.top - 10 * px }, onMove = { at, by -> val a = at - by - c; val b = at - c; if (b.getDistance() > 14 * px && a.getDistance() > 4 * px) { var d = (atan2(a.y, a.x) - atan2(b.y, b.x)) * 180 / PI; while (d > 180) d -= 360; while (d < -180) d += 360; raw += d; turnTo(raw) } })) {
        tray(trayR, px, shine); drawRoundRect(Color(0x40602000), board.topLeft + Offset(0f, 5 * px), board.size, CornerRadius(20 * px)); drawRoundRect(wood, board.topLeft, board.size, CornerRadius(20 * px)); for (i in 1..5) { val y = board.top + board.height * i / 6; drawLine(Color(0x33A8662A), Offset(board.left + 14 * px, y), Offset(board.right - 14 * px, y + (i % 3 - 1) * 5 * px), 2 * px, StrokeCap.Round) }
        // What lies there, parted a little along the knife once it is cut.
        val gap = 7 * px * chop; val along = Offset(cos(lie * PI / 180).toFloat(), -sin(lie * PI / 180).toFloat()); val dir = (lie + 90 + off) * PI / 180; val k = Offset(cos(dir).toFloat(), -sin(dir).toFloat()); val side = Offset(-k.y, k.x).let { if (it.x * along.x + it.y * along.y < 0) -it else it }
        for (h in listOf(-1f, 1f)) { val far = 900 * px; val m = c + side * (h * gap); path.rewind(); listOf(m - k * far, m + k * far, m + k * far + side * (h * far), m - k * far + side * (h * far)).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawContext.canvas.save(); drawContext.canvas.clipPath(path); lying(v, m, lie, r, px, shape); drawContext.canvas.restore() }
        val reach = min(r * Chop.stretch(off).toFloat(), r * (v.long / 2 / max(0.02, abs(sin(off * PI / 180)))).toFloat())
        if (chop < 0.02f) { drawLine(Color.White, c - k * reach, c + k * reach, 5 * px, StrokeCap.Round); drawLine(Color(0xFF8E1B00), c - k * reach, c + k * reach, 2.6f * px, StrokeCap.Round) }
        (if (chop > 0) 16 * px * sin(chop * PI).toFloat() else 0f).let { by -> if (v == Veg.PIPE) saw(c + side * by, k, max(reach + 26 * px, 74 * px), px, path) else knife(c + side * by, k, max(reach + 26 * px, 74 * px), px, path, 1f - 0.35f * chop) }
        if (measure != null) { val p = c + k * (reach * 0.2f) + side * (30 * px); drawRoundRect(Color(0xF2FFFFFF), p - Offset(40 * px, 14 * px), Size(80 * px, 28 * px), CornerRadius(12 * px)); geo(set, measure, p, display(17.sp, Color(0xFF3A2000))) }
        // The tray: what came off before on the left, yours on the right.
        if (goal != null) { for (i in 2 downTo 0) slab(v, goal, Offset(trayR.left + trayR.width * 0.26f + (i - 1) * 5 * px, trayR.center.y + (i - 1) * 6 * px), small, path, px) }
        if (goal == null || mine != null || chop > 0) { val to = Offset(trayR.left + trayR.width * (if (goal == null) 0.5f else 0.74f), trayR.center.y); if (mine != null) { val t = if (still) 1f else ((chop - 0.15f) / 0.85f).coerceIn(0f, 1f).let { ease(it.toDouble()).toFloat() }; if (t > 0) slab(v, mine, c + (to - c) * t - Offset(0f, 26 * px * sin(PI * t).toFloat()), r + (small - r) * t, path, px, flat = 0.1f + 0.9f * t) } }
        if (goal != null && mine == null) { val o = Offset(trayR.left + trayR.width * 0.74f, trayR.center.y); drawCircle(Color(0x668D99A5), small, o, style = Stroke(2 * px, pathEffect = dash(px))) }
        inTray(trayR, small) }
    if (free) { val y = board.bottom - 26 * px; val l = Light.KITCHEN; Arrow(Offset(board.left + 28 * px, y), true, l, "Turn the knife left") { turnTo(Math.round((off + 15) / 15) * 15.0) }; Arrow(Offset(board.right - 28 * px, y), false, l, "Turn the knife right") { turnTo(Math.round((off - 15) / 15) * 15.0) } } }
/** The whole thing from above, lying at [lie] degrees. */
private fun DrawScope.lying(v: Veg, c: Offset, lie: Double, r: Float, px: Float, p: Path) = rotate(-lie.toFloat(), c) { val l = (v.long / 2 * r).toFloat(); val tl = c + Offset(-l, -r); val sz = Size(2 * l, 2 * r); val dark = Color(0x26000000)
    if (v == Veg.CARROT) { for (i in -1..1) drawLine(Color(0xFF3F8E2B), c + Offset(-l, i * 5 * px), c + Offset(-l - r * 0.8f, i * 13 * px), 6 * px, StrokeCap.Round); taper(p, c, l, r); drawPath(p, v.skin); for (i in -4..3) drawLine(dark, c + Offset(i * l * 0.21f, -r * 0.8f), c + Offset(i * l * 0.21f + 3 * px, -r * 0.2f), 2 * px, StrokeCap.Round) }
    else if (v == Veg.OKRA) { taper(p, c, l, r); drawPath(p, v.skin); for (y in listOf(-0.52f, 0.02f, 0.55f)) drawLine(Color(0x55234C08), c + Offset(-l * 0.92f, y * r), c + Offset(l * 0.96f, y * r * 0.8f), 3 * px, StrokeCap.Round); drawRoundRect(Color(0xFF7FB24A), c + Offset(-l - r * 0.45f, -r * 0.55f), Size(r * 0.75f, r * 1.1f), CornerRadius(r * 0.3f)) }
    else { drawRoundRect(v.skin, tl, sz, CornerRadius(if (v == Veg.PIPE) 2 * px else r * 0.32f)); if (v == Veg.LOTUS) for (x in listOf(-0.95f, 0.95f)) drawLine(Color(0x556B4423), c + Offset(x * l, -r * 0.8f), c + Offset(x * l, r * 0.8f), 5 * px, StrokeCap.Round) }
    drawRoundRect(Color(0x40FFFFFF), c + Offset(-l * 0.88f, -r * 0.68f), Size(l * 1.7f, r * 0.30f), CornerRadius(r * 0.15f)) }
/** As wide as can be along the middle, and then to a point. */
private fun taper(p: Path, c: Offset, l: Float, r: Float) { p.rewind(); p.moveTo(c.x - l, c.y - r * 0.5f); p.cubicTo(c.x - l, c.y - r, c.x - l * 0.8f, c.y - r, c.x - l * 0.6f, c.y - r); p.lineTo(c.x + l * 0.42f, c.y - r); p.cubicTo(c.x + l * 0.78f, c.y - r, c.x + l * 0.9f, c.y - r * 0.35f, c.x + l + r * 0.75f, c.y); p.cubicTo(c.x + l * 0.9f, c.y + r * 0.35f, c.x + l * 0.78f, c.y + r, c.x + l * 0.42f, c.y + r); p.lineTo(c.x - l * 0.6f, c.y + r); p.cubicTo(c.x - l * 0.8f, c.y + r, c.x - l, c.y + r, c.x - l, c.y + r * 0.5f); p.close() }
/** From above a knife is a thin spine with a handle. */
private fun DrawScope.knife(c: Offset, k: Offset, l: Float, px: Float, path: Path, high: Float) { val h = if (k.y > 0 || k.y == 0f && k.x > 0) k else -k; val n = Offset(-h.y, h.x); val tip = c - h * l; val heel = c + h * l
    for (o in listOf(true, false)) { val sh = if (o) Offset(5 * px, 8 * px) * high else Offset.Zero; path.rewind(); path.moveTo(tip.x + sh.x, tip.y + sh.y); (heel + n * (4.5f * px) + sh).let { path.lineTo(it.x, it.y) }; (heel - n * (4.5f * px) + sh).let { path.lineTo(it.x, it.y) }; path.close(); drawPath(path, if (o) Color(0x33401000) else Color(0xFFDCE4EB)); if (!o) drawPath(path, Color(0xFF6B7682), style = Stroke(1.2f * px)); drawLine(if (o) Color(0x33401000) else Color(0xFF4A2413), heel + sh, heel + h * (46 * px) + sh, 13 * px, StrokeCap.Round); if (!o) for (i in 1..2) drawCircle(Color(0xFFE9C46A), 2 * px, heel + h * (i * 15 * px)) } }

/** A saw lies flat enough to show its teeth. */
private fun DrawScope.saw(c: Offset, k: Offset, l: Float, px: Float, path: Path) { val h = if (k.y > 0 || k.y == 0f && k.x > 0) k else -k; val n = Offset(-h.y, h.x); val tip = c - h * l; val n0 = 15; val t = l * 2 / n0
    for (o in listOf(true, false)) { val sh = if (o) Offset(5 * px, 8 * px) else Offset.Zero; path.rewind(); (tip + n * (9 * px) + sh).let { path.moveTo(it.x, it.y) }; (tip + h * (2 * l) + n * (15 * px) + sh).let { path.lineTo(it.x, it.y) }; (tip + h * (2 * l) + sh).let { path.lineTo(it.x, it.y) }
        for (i in n0 - 1 downTo 0) { (tip + h * (t * (i + 0.5f)) - n * (5 * px) + sh).let { path.lineTo(it.x, it.y) }; (tip + h * (t * i) + sh).let { path.lineTo(it.x, it.y) } }; path.close(); drawPath(path, if (o) Color(0x33401000) else Color(0xFFDCE4EB)); if (!o) drawPath(path, Color(0xFF6B7682), style = Stroke(1.2f * px, join = StrokeJoin.Round))
        val a = tip + h * (2 * l) + n * (7 * px) + sh; drawLine(if (o) Color(0x33401000) else Color(0xFF1F5E8C), a, a + h * (34 * px), 22 * px, StrokeCap.Round) } }

/** One plate of slices to work out. */
private class Plate(val v: Veg, /** How the knife was turned for them. */ val goal: Double, val start: Double, val ask: String, val word: String)

/** Slices on a plate: which way did the knife go? */
@Composable internal fun KnifeWay(stage: Stage) { val light = Light.KITCHEN; val who = remember { stage.scene(Life.COOKING).who }; val pose = remember { stage.pose() }; val lies = remember { List(4) { (stage.rng.nextDouble() * 2 - 1).let { s -> (if (s < 0) -1 else 1) * 26 * pose.tilt * (0.5 + abs(s) / 2) } } }
    val plates = remember { if (stage.depth == 1) listOf(Plate(Veg.CARROT, 57.0, 0.0, "$who cut these from one carrot. Turn the 'knife' the way it went.", "oval"), Plate(Veg.OKRA, 0.0, 48.0, "Okra has five ridges. Which way did $who's 'knife' go here?", "even"), Plate(Veg.LOTUS, 90.0, 30.0, "Tunnels run all through a lotus stem. How did $who get 'stripes'?", "stripes"))
        else listOf(Plate(Veg.CARROT, 60.0, 0.0, "$who wants ovals 'twice' as long as they are wide. Turn the knife.", "twice"), Plate(Veg.LOTUS, 90.0, 40.0, "Lotus stem gives holes one way, 'stripes' the other. Which way is this?", "stripes")) }
    var at by remember { mutableIntStateOf(if (stage.depth == 1) -1 else 0) }; var off by remember { mutableDoubleStateOf(if (at < 0) 52.0 else plates[0].start) }; var mine by remember { mutableStateOf<Double?>(null) }; var good by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<Shown?>(null) }; val sounds = LocalSounds.current; val run = rememberRun(mine, stage.still, 1000)
    val pipe = at == plates.size; val p = plates.getOrNull(at); val v = p?.v ?: Veg.CARROT; val lie = lies[at.coerceIn(0, 3)]
    if (pipe) { PipeOval(stage, light, lies[3]) { stage.done(Keep.knife(2)) }; return }
    // A slice that looks the same is right. Beyond that the knife may be off by this learner's own eye, but never so much that the slice would look different.
    fun chop() { mine = off; if (p == null) { if (bet?.sort == Sort.OVAL) sounds.good() else sounds.thud(); return }; tries++; val near = stage.estimated(Sense.ANGLE, abs(off), p.goal); good = same(p.v, abs(off), p.goal) || near && alike(p.v, abs(off), p.goal); if (good) sounds.good() else sounds.thud()
        if (tries == 1) stage.answered(Plain(Make.SHAPE, 0.22 + 0.10 * stage.depth, p.word), if (good) p.word else if (abs(off) < 3) "straight across" else if (abs(off) > 87) "along" else "at ${Math.round(abs(off))}°", good, look = Look(tilt = min(1.0, abs(lie) / 45)), stage = stage.depth, turned = abs(p.goal - abs(p.start))) }
    fun go() { mine = null; good = false; tries = 0; at++; if (at < plates.size) off = plates[at].start; if (at == plates.size && stage.depth == 1) { at--; stage.done(Keep.knife(1)) } else stage.asked() }
    val say = if (p == null) { if (bet == null) "The knife goes across on a 'slant'. What shape will the cut face be?" else if (mine == null) "Chop, and see." else if (bet!!.sort == Sort.OVAL) "An 'oval'. The knife has further to go across on a slant." else "An 'oval', not ${bet!!.sort.a}. On a slant the knife has further to go across." }
        else if (mine == null) p.ask else if (good) when (p.word) { "oval" -> "Yes, a slant like that. More slant, longer oval."; "even" -> "Five corners, all 'even': the knife went straight across."; "stripes" -> "'Along' the stem. The knife opened the tunnels from end to end."; else -> "'Twice' as long, at ${Math.round(abs(off))}°. The oval is as long as the knife's way across." }
        else { val a = abs(mine!!); if (p.v == Veg.LOTUS) (if (a < 10) "Straight across gives round 'holes'. These are stripes." else "Your holes are only stretched. Stripes run from end to end.") else if (a < p.goal) "Yours is 'rounder'. The knife went more on a slant." else if (p.goal == 0.0) "Yours is 'stretched' one way. These are even all round." else "Yours is 'longer'. The knife went less on a slant." }
    val shapes = remember { listOf(Sort.CIRCLE, Sort.OVAL, Sort.LONG).shuffled(stage.rng).map { Shown(it, Outlines.plain(it), Outlines.read(it)) } }
    Place(say, light, high = if (p == null) 132 else 74, pad = { if (p == null) { if (mine == null) OutlineRow(shapes, light, bet) { bet = it }; if (mine == null) Go("Chop", light, enabled = bet != null) { val ok = bet!!.sort == Sort.OVAL; stage.answered(Plain(Make.SHAPE, 0.32, Sort.OVAL.word, mapOf(Bug.ROUND to Sort.CIRCLE.word)), bet!!.sort.word, ok, guess = 1 / 3.0, look = Look(tilt = min(1.0, abs(lie) / 45)), stage = 1); chop() } else Go("Go on", light) { go() } }
        else if (good) Go(if (at + 1 == plates.size && stage.depth == 1) "Keep it" else "Go on", light) { go() } else if (mine != null) Pick("Chop again", light) { mine = null } else Go("Chop", light, enabled = abs(off - p.start) > 0.5 || tries > 0) { chop() } }) {
        Board(v, lie, off, { off = it }, if (mine == null) 0f else run.value, p?.goal, mine, "$at ${mine == null}", mine == null && p != null, stage.still, measure = if (p?.word == "twice") "${num(6 * Chop.stretch(off))} cm" else null) } }
/** Whether two knives leave slices that look the same: circles stay circles, stripes stay stripes, ovals within a fifth. */
internal fun alike(v: Veg, a: Double, b: Double): Boolean { val x = Chop.ratio(v, a); val y = Chop.ratio(v, b); return if (b > 87) a > 80 else if (b < 3) x / y < 1.06 else max(x / y, y / x) < 1.30 }

/** So near that nobody could tell the slices apart: an oval less than a twelfth longer or shorter. */
internal fun same(v: Veg, a: Double, b: Double): Boolean { if (b > 87 || b < 3) return alike(v, a, b); val x = Chop.ratio(v, a); val y = Chop.ratio(v, b); return max(x / y, y / x) < 1.09 }

/** A round pipe, 10 cm across, cut at 45°: pull the oval out to its true length. */
@Composable private fun PipeOval(stage: Stage, light: Light, lie: Double, onDone: () -> Unit) { val truth = 10 * ROOT2; var long by remember { mutableDoubleStateOf(10.0) }; var touched by remember { mutableStateOf(false) }; var told by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val run = rememberRun(told, stage.still, 1300); val set = rememberGeo(); val buzz = rememberBuzz()
    fun to(v: Double) { val n = Math.round(v.coerceIn(8.0, 22.0) * 2) / 2.0; if (n != long) { long = n; touched = true; buzz() } }
    val say = if (told == null) "A saw cuts a '10 cm' pipe at 45°. Pull the ring to its true length." else if (told == true) "'14.1 cm', as far as the saw's way across. The width stays 10 cm." else "It is '14.1 cm': just as long as the saw's way across the pipe."
    Place(say, light, high = 74, pad = { if (told == null) Go("That long", light, enabled = touched) { val ok = stage.estimated(Sense.LENGTH, long, truth); told = ok; stage.answered(Plain(Make.SHAPE, 0.50, "14.1", mapOf(Bug.ROUND to "10")), if (ok) "14.1" else num(long), ok, look = Look(tilt = min(1.0, abs(lie) / 45)), stage = 3); if (ok) sounds.good() else sounds.thud() } else Go("Keep it", light) { onDone() } }) {
        val s = constraints.box(); val px = dp(1.dp); val cm = min(s.width * 0.82f / 22, s.height * 0.30f / 10); val mid = Offset(s.width / 2, s.height * 0.185f); val path = remember { Path() }
        Board(Veg.PIPE, lie, 45.0, {}, 0f, null, null, "pipe", false, stage.still, measure = null) { tray, _ -> val h = 5 * cm; val c = Offset(tray.center.x, tray.center.y); val hh = min(h, tray.height * 0.40f); val k = hh / 5; fun ring(l: Double, a: Float) { drawOval(Veg.PIPE.flesh.copy(alpha = a), c - Offset((l / 2 * k).toFloat(), hh), Size((l * k).toFloat(), 2 * hh)); drawOval(Color(0xFF39434E).copy(alpha = a), c - Offset((l / 2 * k * 0.8).toFloat(), hh * 0.8f), Size((l * k * 0.8).toFloat(), 1.6f * hh)); drawOval(Color(0xFF39434E).copy(alpha = a), c - Offset((l / 2 * k).toFloat(), hh), Size((l * k).toFloat(), 2 * hh), style = Stroke(2.4f * px)) }
            if (told != null) { ring(truth, 1f); val w = (truth / 2 * k).toFloat() * run.value; drawLine(Color.White, c - Offset(w, 0f), c + Offset(w, 0f), 7 * px, StrokeCap.Round); drawLine(Color(0xFF8E1B00), c - Offset(w, 0f), c + Offset(w, 0f), 3.4f * px, StrokeCap.Round); drawOval(Color(0xFF8E1B00), c - Offset((long / 2 * k).toFloat(), hh), Size((long * k).toFloat(), 2 * hh), style = Stroke(2 * px, pathEffect = dash(px))) }
            else { ring(long, 1f); for (d in listOf(-1f, 1f)) { val o = c + Offset(d * (long / 2 * k).toFloat(), 0f); drawCircle(Color.White, 15 * px, o); drawCircle(Color(0xFF8E1B00), 12 * px, o); drawLine(Color.White, o - Offset(5 * px, 0f), o + Offset(5 * px, 0f), 2.6f * px, StrokeCap.Round); drawLine(Color.White, o + Offset(d * 5 * px, 0f), o + Offset(d * 1 * px, -4 * px), 2.6f * px, StrokeCap.Round); drawLine(Color.White, o + Offset(d * 5 * px, 0f), o + Offset(d * 1 * px, 4 * px), 2.6f * px, StrokeCap.Round) } } }
        // The ring answers a pull anywhere on the tray.
        if (told == null) { val k = min(5 * cm, s.height * 0.345f * 0.40f) / 5
            Canvas(Modifier.fillMaxSize().testTag("ring").semantics { contentDescription = "The ring is ${num(long)} centimetres long and 10 wide."; progressBarRangeInfo = ProgressBarRangeInfo(long.toFloat(), 8f..22f); setProgress { to(it.toDouble()); true } }.fingerFor(told, onDown = { at -> at.y < s.height * 0.39f }, onMove = { at, _ -> to(abs(at.x - mid.x) * 2 / k.toDouble()) })) {
                val w = 84 * px; drawRoundRect(Color(0xF2FFFFFF), Offset(mid.x - w / 2, s.height * 0.40f - 14 * px), Size(w, 30 * px), CornerRadius(13 * px)); geo(set, "${num(long)} cm", Offset(mid.x, s.height * 0.40f + px), display(18.sp, light.ink)) }
            Arrow(Offset(36 * px, s.height * 0.40f + 0 * px), true, light, "Shorter") { to(long - 0.5) }; Arrow(Offset(s.width - 36 * px, s.height * 0.40f), false, light, "Longer") { to(long + 0.5) } } } }
