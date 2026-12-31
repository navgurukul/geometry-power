package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Part
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.given
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

// Timber, stone, iron, sacking and paint, all drawn by code.

internal object Hue { val wood = Color(0xFFE5B47A); val woodLit = Color(0xFFF7D3A0); val woodDark = Color(0xFFA9723A); val grain = Color(0xFFCB9659); val woodInk = Color(0xFF38210C)
    val slate = Color(0xFF93A0B4); val slateLit = Color(0xFFC3CDDB); val slateDark = Color(0xFF5D6980); val slateInk = Color(0xFF172030)
    val sand = Color(0xFFF1DFB4); val sandLit = Color(0xFFFFF6DC); val sandDark = Color(0xFFB79C63)
    val iron = Color(0xFF39424F); val ironLit = Color(0xFF6B7789); val gold = Color(0xFFFFC94D); val sack = Color(0xFFD0A66A); val sackDark = Color(0xFF8E6833); val red = Color(0xFFC93A3A)
    val bad = Color(0xFFC21A55); val good = Color(0xFF2E7D32); val ink = Color(0xFF33264A); val wall = Color(0xFFFDF3E0); val shade = Color(0x40000000) }

/** Writes [text] with its middle at [at], smaller when [room] is short. */
internal fun DrawScope.write(set: GeoSetter, text: String, at: Offset, room: Float, size: Float, color: Color, least: Float = 11f) { var b = set.set(text, display(size.sp, color)); if (b.w > room) b = set.set(text, display(max(least, round(size * room / b.w * 2 - 0.3f) / 2).sp, color)); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }
/** The same in two lines when it is an equality and the place is narrow. */
internal fun DrawScope.writeIn(set: GeoSetter, text: String, box: Rect, size: Float, color: Color) { val cut = listOf(" = ", " ∥ ", " ≅ ", " ⟂ ").firstNotNullOfOrNull { s -> text.indexOf(s).takeIf { it > 0 } }; val room = box.width - 8.dp.toPx()
    if (cut == null || box.height < 40.dp.toPx() || set.set(text, display(size.sp, color)).w <= room) write(set, text, box.center, room, size, color) else { val h = box.height * 0.22f; write(set, text.substring(0, cut), box.center - Offset(0f, h), room, size, color); write(set, text.substring(cut + 1), box.center + Offset(0f, h), room, size, color) } }

/** A plank of a set with a claim on it. */
internal fun DrawScope.plank(set: GeoSetter, box: Rect, text: String, tilt: Float = 0f, lit: Boolean = false, pale: Float = 0f, size: Float = 18f) = rotate(tilt, box.center) { val r = CornerRadius(4.dp.toPx()); val w = 1.dp.toPx()
    drawRoundRect(Hue.shade, box.topLeft + Offset(2 * w, 4 * w), box.size, r); drawRoundRect(if (lit) Hue.woodLit else Hue.wood, box.topLeft, box.size, r)
    for (k in 1..3) { val y = box.top + box.height * k / 4f; val s = if (k == 2) 0.08f else 0.02f; drawLine(Hue.grain, Offset(box.left + box.width * s + 6 * w, y), Offset(box.right - box.width * (0.1f - s) - 6 * w, y + w), 1.3f * w) }
    drawLine(Hue.woodLit, box.topLeft + Offset(4 * w, 1.6f * w), Offset(box.right - 4 * w, box.top + 1.6f * w), 2 * w); drawLine(Hue.woodDark, Offset(box.left + 3 * w, box.bottom - 1.4f * w), Offset(box.right - 3 * w, box.bottom - 1.4f * w), 2.6f * w)
    for (x in listOf(box.left + 8 * w, box.right - 8 * w)) { drawCircle(Hue.woodDark, 2.6f * w, Offset(x, box.center.y)); drawCircle(Hue.woodLit, 1f * w, Offset(x - 0.7f * w, box.center.y - 0.8f * w)) }
    if (pale > 0f) drawRoundRect(Color(0xFFFDF3E0).copy(alpha = pale), box.topLeft, box.size, r)
    writeIn(set, text, Rect(box.left + 12 * w, box.top, box.right - 12 * w, box.bottom), size, Hue.woodInk) }

/** A carved stone on the floor: what is given. [seen]: a paler one with an eye, for what anyone can see in the picture. */
internal fun DrawScope.stone(set: GeoSetter, box: Rect, text: String, seen: Boolean = false, lit: Boolean = false, size: Float = 17f) { val w = 1.dp.toPx(); val r = CornerRadius((if (seen) 16 else 7).dp.toPx()); val face = if (seen) Hue.sand else Hue.slate; val up = if (seen) Hue.sandLit else Hue.slateLit; val low = if (seen) Hue.sandDark else Hue.slateDark
    drawRoundRect(Hue.shade, box.topLeft + Offset(1 * w, 5 * w), box.size, r); drawRoundRect(low, box.topLeft + Offset(0f, 3 * w), box.size, r); drawRoundRect(face, box.topLeft, box.size, r); drawRoundRect(up, box.topLeft + Offset(w, w), Size(box.width - 2 * w, box.height - 3 * w), r, style = Stroke(1.6f * w))
    if (!seen) for ((x, y) in SPECKS) drawCircle(low.copy(alpha = 0.45f), 1.1f * w, Offset(box.left + box.width * x, box.top + box.height * y))
    if (lit) drawRoundRect(Hue.gold, box.topLeft - Offset(2 * w, 2 * w), Size(box.width + 4 * w, box.height + 4 * w), r, style = Stroke(3.5f * w))
    val inner = if (seen) { eye(Offset(box.center.x, box.top + 9 * w), 7 * w, Hue.slateInk); Rect(box.left, box.top + 12 * w, box.right, box.bottom) } else box
    writeIn(set, text, inner.translate(Offset(0f, 1.2f * w)), size, up); writeIn(set, text, inner, size, Hue.slateInk) }
private val SPECKS = listOf(0.06f to 0.2f, 0.93f to 0.3f, 0.1f to 0.84f, 0.88f to 0.8f, 0.5f to 0.1f, 0.3f to 0.92f)
internal fun DrawScope.eye(c: Offset, r: Float, color: Color) { drawOval(color, c - Offset(r, r * 0.55f), Size(2 * r, 1.1f * r), style = Stroke(r * 0.22f)); drawCircle(color, r * 0.32f, c) }

/** A post from [low] up to [high]. */
internal fun DrawScope.post(low: Offset, high: Offset, wide: Float = 13f, lit: Boolean = false) { val w = wide.dp.toPx(); val d = 1.dp.toPx(); if ((high - low).getDistance() < d) return; val n = (high - low).let { Offset(-it.y, it.x) / it.getDistance() }; val s = if (n.x > 0) -n else n
    drawLine(Hue.shade, low + Offset(3 * d, 2 * d), high + Offset(3 * d, 2 * d), w); drawLine(Hue.woodDark, low, high, w); drawLine(if (lit) Hue.woodLit else Hue.wood, low + s * (1.6f * d), high + s * (1.6f * d), w - 4 * d); drawLine(Hue.woodLit, low + s * (w * 0.3f), high + s * (w * 0.3f), 1.8f * d) }
/** The same post, but only painted on the wall. [shown] from 0 to 1 gives it away: flat colour, brush marks, drips. */
internal fun DrawScope.paintedPost(low: Offset, high: Offset, shown: Float, wide: Float = 13f) { if (shown <= 0f) { post(low, high, wide); return }; val w = wide.dp.toPx(); val d = 1.dp.toPx(); val c = Color(0xFFD98B5A)
    drawLine(c.copy(alpha = 0.95f), low, high, w + 3 * d); drawLine(Color(0xFFF3C79B), mix(low, high, 0.04f), mix(low, high, 0.96f), w * 0.5f); for (k in 0..4) { val t = 0.1f + k * 0.2f; drawLine(Color(0x99FFF1DE), mix(low, high, t) + Offset(-w * 0.45f, 0f), mix(low, high, t + 0.08f) + Offset(w * 0.45f, 0f), 2 * d, StrokeCap.Round) }
    for ((x, l) in DRIPS) drawLine(c, low + Offset(x * w, 0f), low + Offset(x * w, l * d * 14 * shown), 3 * d, StrokeCap.Round) }
private val DRIPS = listOf(-0.35f to 0.6f, 0.05f to 1f, 0.38f to 0.45f)

/** A sack of sand with its tie. [squash] flattens it as it lands. */
internal fun DrawScope.sack(at: Offset, r: Float, squash: Float = 0f) { val h = r * (1.15f - 0.35f * squash); val w = r * (1f + 0.2f * squash); val d = 1.dp.toPx()
    drawRoundRect(Hue.sackDark, at + Offset(-w * 0.28f, -2 * h), Size(w * 0.56f, h * 0.6f), CornerRadius(4 * d)); drawOval(Hue.sackDark, at + Offset(-w, -1.62f * h), Size(2 * w, 1.62f * h)); drawOval(Hue.sack, at + Offset(-w + 1.5f * d, -1.62f * h), Size(2 * w - 5 * d, 1.62f * h - 3 * d))
    drawLine(Hue.red, at + Offset(-w * 0.34f, -1.5f * h), at + Offset(w * 0.34f, -1.5f * h), 4 * d, StrokeCap.Round); for (k in 0..2) drawLine(Hue.sackDark.copy(alpha = 0.6f), at + Offset(-w * 0.5f, (-1.1f + 0.3f * k) * h), at + Offset(w * 0.45f, (-1.05f + 0.3f * k) * h), 1.4f * d) }
/** Dust that flies out sideways and settles. */
internal fun DrawScope.dust(at: Offset, t: Float, color: Color = Color(0xFFE9D9BD)) { if (t <= 0f || t >= 1f) return; for (k in 0 until 10) { val side = if (k % 2 == 0) 1 else -1; val x = side * (10 + 9 * k) * t.dp.toPx(); drawCircle(color.copy(alpha = 0.6f * (1 - t)), (3 + k % 4 + 7 * t).dp.toPx(), at + Offset(x, -(k % 5) * 5.dp.toPx() * t * (2 - t))) } }

/** What a socket asks for, as a sign. */
internal fun DrawScope.sign(need: Need, c: Offset, r: Float, color: Color) { val w = 2.4.dp.toPx(); fun l(a: Offset, b: Offset, k: Float = w) = drawLine(color, c + a * r, c + b * r, k, StrokeCap.Round)
    when (need) { Need.SIDE -> { l(Offset(-1f, 0f), Offset(1f, 0f)); l(Offset(0f, -0.5f), Offset(0f, 0.5f)) }
        Need.CORNER -> { l(Offset(-0.9f, 0.6f), Offset(0.9f, 0.6f)); l(Offset(-0.9f, 0.6f), Offset(0.5f, -0.75f)); drawArc(color, -45f, 45f, false, c + Offset(-0.9f - 0.95f, 0.6f - 0.95f) * r, Size(1.9f * r, 1.9f * r), style = Stroke(w * 0.8f)) }
        Need.SQUARE -> { l(Offset(-0.7f, 0.7f), Offset(0.8f, 0.7f)); l(Offset(-0.7f, 0.7f), Offset(-0.7f, -0.8f)); l(Offset(-0.7f, 0.1f), Offset(-0.1f, 0.1f), w * 0.8f); l(Offset(-0.1f, 0.1f), Offset(-0.1f, 0.7f), w * 0.8f) }
        Need.TWINS -> for (s in listOf(-0.62f, 0.62f)) { l(Offset(s - 0.5f, 0.6f), Offset(s + 0.5f, 0.6f)); l(Offset(s - 0.5f, 0.6f), Offset(s + 0.1f, -0.6f)); l(Offset(s + 0.1f, -0.6f), Offset(s + 0.5f, 0.6f)) }
        Need.LINES -> for (s in listOf(-0.4f, 0.4f)) l(Offset(-0.8f, s), Offset(0.8f, s)) } }
/** One iron socket, open downwards. [full]: a leg stands in it. */
internal fun DrawScope.socket(c: Offset, need: Need, full: Boolean, hot: Float = 0f, wide: Float = 42f) { val w = wide.dp.toPx(); val h = 26.dp.toPx(); val d = 1.dp.toPx(); val r = CornerRadius(6 * d)
    if (hot > 0f) drawRoundRect(Hue.gold.copy(alpha = 0.35f + 0.4f * hot), c - Offset(w / 2 + 5 * d, h / 2 + 5 * d), Size(w + 10 * d, h + 10 * d), CornerRadius(10 * d))
    drawRoundRect(Hue.shade, c - Offset(w / 2, h / 2) + Offset(2 * d, 3 * d), Size(w, h), r); drawRoundRect(Hue.iron, c - Offset(w / 2, h / 2), Size(w, h), r); drawRoundRect(if (full) Hue.gold else Hue.ironLit, c - Offset(w / 2, h / 2), Size(w, h), r, style = Stroke(1.8f * d)); sign(need, c, 8 * d, if (full) Hue.gold else Color(0xFFF2F5FA)) }

/** The studio behind a scene: a painted canvas on a timber frame, one lamp above, boards underfoot. Drawn once and left alone. */
@Composable internal fun BoxScope.Studio(size: Size, wall: Rect, floor: Float, air: Air, sky: Pair<Color, Color> = Color(0xFFCBE9F3) to Color(0xFFFFEFD2), hill: Color = Color(0xFFCFE2B4), lamps: Boolean = true) {
    val paint = remember(wall, sky) { Brush.verticalGradient(listOf(sky.first, sky.second), wall.top, wall.bottom) }; val beam = remember(size, floor) { Path().apply { moveTo(size.width * 0.4f, 0f); lineTo(size.width * 0.6f, 0f); lineTo(size.width * 1.02f, floor); lineTo(-size.width * 0.02f, floor); close() } }
    Canvas(Modifier.fillMaxSize()) { val d = 1.dp.toPx(); val dark = air.dark
        if (floor < size.height) { drawRect(if (dark) Color(0xFF4B3A33) else Color(0xFFC98F5B), Offset(0f, floor), Size(size.width, size.height - floor)); drawRect(if (dark) Color(0xFF6A5347) else Color(0xFFE0AE79), Offset(0f, floor), Size(size.width, 3 * d)); for (k in -4..4) drawLine(Color(0x33000000), Offset(size.width / 2 + k * 34 * d, floor + 3 * d), Offset(size.width / 2 + k * 62 * d, size.height), 1.2f * d) }
        if (wall.height > 1) { for (x in listOf(wall.left + wall.width * 0.16f, wall.right - wall.width * 0.16f)) drawLine(if (dark) Color(0x80FFF4E4) else Color(0x80402000), Offset(x, 0f), Offset(x, wall.top), 1.6f * d)
            drawRect(Color(0x4D000000), wall.topLeft + Offset(3 * d, 6 * d), wall.size); drawRect(paint, wall.topLeft, wall.size)
            clipRect(wall.left, wall.top, wall.right, wall.bottom) { val h = wall.height; drawOval(hill, Offset(wall.left - 0.2f * wall.width, wall.bottom - 0.16f * h), Size(0.9f * wall.width, 0.5f * h)); drawOval(hill.copy(alpha = 0.75f), Offset(wall.left + 0.45f * wall.width, wall.bottom - 0.11f * h), Size(0.8f * wall.width, 0.4f * h))
                for ((x, y, r) in CLOUDS) { val c = Offset(wall.left + x * wall.width, wall.top + y * h); drawCircle(Color(0x8CFFFFFF), r * d, c); drawCircle(Color(0x8CFFFFFF), r * 0.75f * d, c + Offset(r * d, r * 0.25f * d)); drawCircle(Color(0x8CFFFFFF), r * 0.7f * d, c - Offset(r * d, -r * 0.3f * d)) } }
            drawRect(Hue.woodDark, wall.topLeft, wall.size, style = Stroke(6 * d)); drawRect(Hue.woodLit, wall.topLeft - Offset(1.5f * d, 1.5f * d), wall.size, style = Stroke(1.6f * d)) }
        if (lamps && dark) drawPath(beam, Color(0x0FFFF0C0)) } }
private val CLOUDS = listOf(Triple(0.13f, 0.17f, 12f), Triple(0.84f, 0.13f, 14f), Triple(0.95f, 0.5f, 9f))

/** Which pieces of a figure are drawn how. [marks]: facts that are given here, with the marks a schoolbook puts. [bad]: two pieces that ought to match and do not. */
internal class Drawn2(val cast: Cast, val ps: List<P>) { val fig: Figure = cast.fig(ps); val areas = cast.areas(ps) }
internal fun DrawScope.figureOn(plot: Plot, names: Names, f: Drawn2, marks: Collection<Int>, glow: Collection<Part> = emptyList(), bad: Collection<Part> = emptyList(), grips: String = "", ink: Color = Hue.ink, fill: Color = Color(0x66B79CE8), paper: Color = Hue.wall, letters: Float = 19f, hidden: Boolean = false, line: Float = 3f) {
    if (fill.alpha > 0f) for (a in f.areas) area(plot, a, fill); for (c in grips) plot.beads += f.fig["$c"]
    glow(plot, f.fig, glow, Hue.gold); glow(plot, f.fig, bad, Color(0xFFFF4D8D)); val tags = if (hidden) emptyList() else given(plot, f.fig, f.cast.marks(marks))
    for (s in f.fig.sides) side(plot, f.fig[s.a], f.fig[s.b], ink, line.dp); for (p in f.fig.points) if (p !in grips) dot(plot, f.fig[p], ink, (line * 1.35f).dp); for (c in grips) dot(plot, f.fig["$c"], Color(0xFF7A3CC4), grip = true)
    names(plot, names, f.cast.names.map { name("$it", f.fig["$it"], ink, letters) } + tags, paper) }
