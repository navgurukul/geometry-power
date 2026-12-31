package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

// The mats of the questions, always to size, and what happens on them once an answer is given.

private fun ring(cells: Set<At>) = Loop.corners(Loop.rings(cells).first()).map { it.p }
/** The box round a set of squares: left, bottom, right, top. */
private fun box(c: Set<At>) = listOf(c.minOf { it.x }, c.minOf { it.y }, c.maxOf { it.x } + 1, c.maxOf { it.y } + 1)
private fun corners(b: List<Int>, by: P = P.O) = listOf(P(b[0], b[1]), P(b[2], b[1]), P(b[2], b[3]), P(b[0], b[3])).map { it + by }
/** Where the piece that was cut away lies now: straight out from its hole, clear of the mat and of its old place. */
internal fun lies(q: Bite): P { val p = box(q.piece); val m = 0.4; val dx = p[2] - p[0] + m; val dy = p[3] - p[1] + m; return when { q.cut == Bite.Cut.HOLE -> P(0.0, q.w - p[1] + m); q.cut == Bite.Cut.END || q.cut == Bite.Cut.SIDE && q.spot % 2 == 1 -> P(if (p[2] == q.l) dx else -dx, 0.0); else -> P(0.0, if (p[3] == q.w) dy else -dy) } }

@Composable
internal fun BoxWithConstraintsScope.Shown(stage: Stage, q: Q, given: String?, run: Float, onLook: (Look) -> Unit, onTap: (String) -> Unit) {
    val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }
    if (q is HoldsMore) return Fields(stage, q, given, run, onLook, onTap)
    // What the figure is made of: its outline, and all the points that must stay on the screen.
    val outline = remember { when (q) { is Bite -> ring(q.left); is Rows -> V.box(q.l.toDouble(), q.wide); is Walk -> ring(q.cells); is Missing -> V.box(q.a, q.other); is Joined -> ring(q.cells); is Tiles -> if (q.cm) V.box(1, 1) else V.box(q.l, q.w); else -> V.box(1, 1) } }
    val all = remember { outline + when (q) { is Bite -> V.box(q.l, q.w) + corners(box(q.piece), lies(q)); is Joined -> if (q.squares == null) listOf(P(-0.6, 0.0), P(q.a + q.b + 0.6, 0.0)) else emptyList(); else -> emptyList() } }
    val big = LocalDensity.current.fontScale.coerceAtLeast(1f); val turn = remember { stage.sit(outline, q.tilt).turn }; val v = remember(wide, h) { V.fit(all, Rect(50 * big * d, 34 * d, wide - 50 * big * d, h - 34 * d), turn, if (q is Tiles && q.cm) 1e6f else 74 * d) }; LaunchedEffect(v) { onLook(v.look(outline, wide, marked = if (q is Rows && q.form == Rows.Form.MARKS) 0.5 else 1.0)) }
    val straw = remember(v) { Straw(v, all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y }) }; val shape = remember(v) { if (q is Bite && q.cut == Bite.Cut.HOLE) Path().apply { for (r in Loop.rings(q.left)) addPath(pathOf(Loop.corners(r).map { v.at(it) })); fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd } else pathOf(outline.map { v.at(it) }) }
    val says = when (q) { is Bite -> "A mat with a piece cut ${when (q.cut) { Bite.Cut.CORNER -> "out of one corner"; Bite.Cut.SIDE -> "out of a side"; Bite.Cut.HOLE -> "out of its middle"; else -> "off its end" }}." + if (q.much) " The piece is ${q.a} m by ${q.b} m." else ""; is Rows -> if (q.form == Rows.Form.BARE) "A mat ${q.l} m by ${num(q.half)} m." else "A mat ${q.l} squares long and ${q.rows} squares wide."
        is Walk -> when (q.form) { Walk.Form.SQUARES -> "A mat ${q.l} squares long and ${q.w} squares wide."; Walk.Form.CUT -> "A mat with one corner cut away. Its sides are ${q.l}, ${q.l - q.a}, ${q.w} and ${q.w - q.b} metres. Two sides have no number."; else -> "A mat ${q.l} m by ${q.w} m." }; is Missing -> "A mat with one side of ${q.a} m."; is Joined -> if (q.squares != null) "${q.cells.size} square mats sewn into one shape." else "A mat of ${q.a} m by ${q.s} m sewn to one of ${q.b} m by ${q.s} m."; is Tiles -> if (q.cm) "One square metre." else "A floor ${q.l} m by ${q.w} m, with one tile on it."; else -> "" }
    Canvas(Modifier.fillMaxSize().testTag("mat").semantics { contentDescription = says }) { val u = d; stones(u); val told = given != null; straw(shape, straw, u)
        when (q) {
            is Bite -> { val by = lies(q); val b = box(q.piece); val piece = corners(b, by); path.trace(piece.map { v.at(it) }); drawPath(path, STRAW.copy(alpha = 0.85f)); drawPath(path, Hue.edge.copy(alpha = 0.6f), style = Stroke(2.4f * u, pathEffect = dash(u)))
                val old = rodsOf(q.whole) - rodsOf(q.left); val new = rodsOf(q.left) - rodsOf(q.whole)
                if (told) { for (r in old) drawLine(Hue.edge, v.at(r.a), v.at(r.b), 3 * u, pathEffect = dash(u, 4f, 5f)); val k = run * new.size; new.forEachIndexed { i, r -> val z = (k - i).coerceIn(0f, 1f); if (z > 0) drawLine(Hue.fresh, v.at(r.a), mix(v.at(r.a), v.at(r.b), z), 8 * u, StrokeCap.Round) } }
                if (q.much || told) { if (by.y >= 0) beside(set, v, piece[2], piece[3], "${b[2] - b[0]} m", u) else beside(set, v, piece[0], piece[1], "${b[2] - b[0]} m", u)
                    if (by.x >= 0) beside(set, v, piece[1], piece[2], "${b[3] - b[1]} m", u) else beside(set, v, piece[3], piece[0], "${b[3] - b[1]} m", u) } }
            is Rows -> { if (told) fill(set, v, q.l, q.half, run, u, path) else if (q.form == Rows.Form.FULL) grid(v, q.l, q.rows, u) else if (q.form == Rows.Form.MARKS) { for (i in 1 until q.l) tick(v, P(i, 0), P(0, 1), u); for (j in 1 until q.rows) tick(v, P(0, j), P(1, 0), u) }
                if (q.form == Rows.Form.BARE || told) { beside(set, v, outline[0], outline[1], "${q.l} m", u); beside(set, v, outline[1], outline[2], "${num(q.half)} m", u) } }
            is Walk -> { if (q.form == Walk.Form.SQUARES) grid(v, q.l, q.w, u); if (told) trace(v, outline, run, u, path); val big = q.form == Walk.Form.CUT; val n = outline.size
                for (i in 0 until n) { val a = outline[i]; val b = outline[(i + 1) % n]; val cut = big && (a.x > 0.01 && a.y > 0.01 && b.x > 0.01 && b.y > 0.01) && !(a.x == q.l.toDouble() && b.x == a.x) && !(a.y == q.w.toDouble() && b.y == a.y); val known = when (q.form) { Walk.Form.ALL -> true; Walk.Form.SQUARES -> false; Walk.Form.TWO -> i < 2; Walk.Form.CUT -> !cut }
                    if (known || told) beside(set, v, a, b, "${(a far b).toInt()} m", u, if (cut) -21f else 21f, color = if (known) Hue.edge else Hue.deep) } }
            is Missing -> { beside(set, v, outline[0], outline[1], "${q.a} m", u); beside(set, v, outline[1], outline[2], if (told) "${q.other} m" else "?", u, color = Hue.deep); if (told && (!q.edge || q.then)) fill(set, v, q.a, 2 * q.other, run, u, path, count = !q.edge || q.then) else if (told) { trace(v, outline, run, u, path); if (run >= 1) { beside(set, v, outline[2], outline[3], "${q.a} m", u); beside(set, v, outline[3], outline[0], "${q.other} m", u) } } else label(set, if (q.edge) "${q.round} m round" else "${q.inside} m² inside", v.at(q.a / 2.0, q.other / 2.0), u, if (q.edge) Hue.edge else Hue.inside, size = 16f) }
            is Joined -> { if (q.squares != null) { for (r in inner(q.cells)) drawLine(Hue.edge.copy(alpha = if (told) 0.75f - 0.45f * run else 0.75f), v.at(r.a), v.at(r.b), 3 * u, StrokeCap.Round); val s = q.cells.minWith(compareBy({ it.y }, { it.x })); if (3 !in (0..3).filter { s.to(it) in q.cells }) beside(set, v, s.p, s.to(0).p, "1 m", u) }
                else { val a = P(q.a, 0); val b = P(q.a, q.s); drawLine(Hue.edge.copy(alpha = if (told) 1f - 0.55f * run else 1f), v.at(a), v.at(b), 9 * u); drawLine(Color.White.copy(alpha = 0.8f), v.at(a), v.at(b), 2 * u, pathEffect = dash(u, 3f, 4f)); beside(set, v, P.O, a, "${q.a} m", u); beside(set, v, a, P(q.a + q.b, 0), "${q.b} m", u); beside(set, v, outline.last { it.x < 0.01 }.let { P(0, q.s) }, P.O, "${q.s} m", u) }
                if (told) trace(v, outline, run, u, path) }
            is Tiles -> { val n = q.along; val rows = if (told) (run * n + 0.001f).toInt() else 0; val top = if (q.cm) 1 else q.w
                if (!q.cm) for (i in 1 until q.l) drawLine(STRAW2, v.at(i.toDouble(), 0.0), v.at(i.toDouble(), q.w.toDouble()), 1.4f * u, pathEffect = dash(u)); if (!q.cm) for (j in 1 until q.w) drawLine(STRAW2, v.at(0.0, j.toDouble()), v.at(q.l.toDouble(), j.toDouble()), 1.4f * u, pathEffect = dash(u))
                val step = if (q.cm) 10 else n; val z = 1.0 / step; val shown = if (q.cm && told) (run * 10 + 0.001f).toInt() else rows; for (j in 0 until shown) { path.trace(listOf(P(0.0, top - (j + 1) * z), P(1.0, top - (j + 1) * z), P(1.0, top - j * z), P(0.0, top - j * z)).map { v.at(it) }); drawPath(path, if (j % 2 == 0) Color(0xFF9FD3DE) else Color(0xFFC4E6EC)); drawPath(path, Color(0xFF2D6C7B), style = Stroke(1 * u)); for (i in 1 until step) drawLine(Color(0xFF2D6C7B), v.at(i * z, top - j * z), v.at(i * z, top - (j + 1) * z), 0.9f * u) }
                if (!told && !q.cm) { path.trace(listOf(P(0.0, top - z), P(z, top - z), P(z, top.toDouble()), P(0.0, top.toDouble())).map { v.at(it) }); drawPath(path, Color(0xFF9FD3DE)); drawPath(path, Color(0xFF2D6C7B), style = Stroke(1.6f * u)) }
                beside(set, v, outline[0], outline[1], if (q.cm) (if (told) "100 cm" else "1 m") else "${q.l} m", u); beside(set, v, outline[1], outline[2], if (q.cm) (if (told) "100 cm" else "1 m") else "${q.w} m", u); if (told && run >= 1f) { val t = if (q.cm) "10,000 in 1 m²" else "${n * n} in 1 m²"; val e = (v.at(1.0, 0.0) - v.at(0.0, 0.0)) / v.u; val half = set.set(t, display(15.sp, Hue.inside)).w / 2 + 14 * u; label(set, t, if (q.cm) v.at(0.5, 0.5) else v.at(1.0, top - 0.5) + e * half, u, Hue.inside, size = 15f) } }
            else -> {} } } }
private fun rodsOf(c: Set<At>) = Loop.rods(c)
private fun inner(c: Set<At>) = c.flatMap { a -> (0..1).filter { a.to(it) in c }.map { a.rod(it) } }
private fun DrawScope.grid(v: V, l: Int, w: Int, u: Float) { val c = Color(0xFF9A8A3E); for (i in 1 until l) drawLine(c, v.at(i.toDouble(), 0.0), v.at(i.toDouble(), w.toDouble()), 1.6f * u); for (j in 1 until w) drawLine(c, v.at(0.0, j.toDouble()), v.at(l.toDouble(), j.toDouble()), 1.6f * u) }
private fun DrawScope.tick(v: V, a: P, e: P, u: Float) = drawLine(Hue.ink, v.at(a - e * 0.10), v.at(a + e * 0.30), 3 * u, StrokeCap.Round)

/** Two fields at one scale. The one that holds more is tapped. */
@Composable
private fun BoxWithConstraintsScope.Fields(stage: Stage, q: HoldsMore, given: String?, run: Float, onLook: (Look) -> Unit, onTap: (String) -> Unit) { val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }
    val sizes = listOf(q.one, q.two); val lean = remember { val t = stage.sit(V.box(5, 4)).turn; (((t + 45).mod(90.0)) - 45) / 3 }; val turns = listOf(lean, -lean)
    val vs = remember(wide, h) { val gap = 30 * d; val flat = (0..1).map { V.fit(V.box(sizes[it].first, sizes[it].second), Rect(0f, 0f, 1000f, 1000f), turns[it]) }; fun tall(i: Int): Float { val z = V(Offset.Zero, 1f, turns[i]); val p = V.box(sizes[i].first, sizes[i].second).map { z.at(it) }; return p.maxOf { it.y } - p.minOf { it.y } }
        val room = h - 2 * 26 * d - gap; val u = minOf(room / (tall(0) + tall(1)), flat.minOf { it.u } * (wide - 84 * d) / 1000f, 40 * d); var y = 26 * d + (room - u * (tall(0) + tall(1))) / 2; (0..1).map { i -> val t = tall(i) * u; V.fit(V.box(sizes[i].first, sizes[i].second), Rect(42 * d, y, wide - 42 * d, y + t + 0.5f), turns[i], u).also { y += t + gap } } }
    LaunchedEffect(vs) { onLook(vs[0].look(V.box(q.one.first, q.one.second), wide, others = 1)) }; val straws = remember(vs) { (0..1).map { Straw(vs[it], 0.0, 0.0, sizes[it].first.toDouble(), sizes[it].second.toDouble()) } }; val tap = given == null && !q.much; fun middle(i: Int) = vs[i].at(sizes[i].first / 2.0, sizes[i].second / 2.0)
    Canvas(Modifier.fillMaxSize().testTag("mat").semantics { contentDescription = "Field A is ${q.one.first} m by ${q.one.second} m. Field B is ${q.two.first} m by ${q.two.second} m." }.fingerFor(tap, onDown = { tap }, onUp = { p, tapped -> if (tapped) (0..1).firstOrNull { i -> val c = vs[i].back(p); val m = 14 * d / vs[i].u; c.x > -m && c.y > -m && c.x < sizes[i].first + m && c.y < sizes[i].second + m }?.let { onTap(HoldsMore.NAMES[it]) } })) { val u = d; stones(u)
        for (i in 0..1) { val v = vs[i]; val (l, w) = sizes[i]; path.trace(V.box(l, w).map { v.at(it) }); straw(path, straws[i], u, minOf(5 * u, v.u * 0.4f)); if (given != null) fill(set, v, l, 2 * w, run, u, path, count = false); val c = V.box(l, w); beside(set, v, c[0], c[1], "$l m", u, 17f); beside(set, v, c[1], c[2], "$w m", u, 21f); if (given == null) label(set, HoldsMore.NAMES[i], middle(i), u, Hue.deep, size = 17f) else if (run >= 1) label(set, "${HoldsMore.NAMES[i]}: ${l * w} m²", middle(i), u, Hue.inside, size = 16f) } }
    if (tap) for (i in 0..1) QuietSpot("Field ${HoldsMore.NAMES[i]}", middle(i)) { onTap(HoldsMore.NAMES[i]) } }
