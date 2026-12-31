package org.navgurukul.geometry.g31

import org.navgurukul.geometry.kit.geo.Ink
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.inside
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.turn
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.round

// One question from a family, answered with the hand. The same scene then shows why.

/** One question being answered: hints so far, and what was given. */
internal class Asked(val stage: Stage, val q: Q) { var given by mutableStateOf<String?>(null); var hints by mutableIntStateOf(0); val open get() = given == null
    fun commit(g: String, look: Look?, right: Boolean = g == q.answer) { if (given != null) return; given = g; stage.answered(q, g, right, hints, q.luck, look = look, stage = q.stage) } }

@Composable internal fun Question(stage: Stage, q: Q, leave: () -> Unit) { val a = remember(q) { Asked(stage, q) }; LaunchedEffect(q) { stage.asked() }; val sound = LocalSounds.current; LaunchedEffect(a.given) { a.given?.let { if (it == q.answer) sound.good() else sound.thud() } }
    val run = rememberRun(a.given, stage.still, 1400)
    when (val t = q.task) { is Task.Nearer -> NearerQ(a, t, run.value, leave); is Task.Tick -> TickQ(a, t, run.value, leave); is Task.Wall -> WallQ(a, t, run.value, leave); is Task.Room -> RoomQ(a, t, run.value, leave); is Task.Halve -> HalveQ(a, t, run.value, leave); is Task.Three -> ThreeQ(a, t, run.value, leave); is Task.Round -> RoundQ(a, t, run.value, leave)
        is Task.Balance -> BalanceQ(a, t, run.value, leave); is Task.Pieces -> PiecesQ(a, t, run.value, leave); is Task.Count -> CountQ(a, t, run.value, leave); is Task.Which -> WhichQ(a, t, run.value, leave) } }

/** The frame of every question: what is asked, a hint, one button. [go] is null when a touch in the picture is the answer. */
@Composable private fun Asking(a: Asked, air: Air, leave: () -> Unit, go: String? = null, ready: Boolean = true, onGo: () -> Unit = {}, extra: @Composable ColumnScope.() -> Unit = {}, back: DrawScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val q = a.q; val hints = remember(q) { hints(q) }; val g = a.given; val told = g?.let { after(q, it) }
    Place(air, told?.first ?: asks(q), told?.second ?: if (a.hints > 0) hints[a.hints - 1] else does(q), back = back, pad = { if (g == null) { extra(); Reach { if (a.hints < hints.size) Pick(if (a.hints == 0) "A hint" else "Another hint") { a.hints++ }; if (go != null) Go(go, ready, onGo) } } else Go(if (a.stage.mode == Mode.TEACH || a.stage.mode == Mode.REPAIR) "Finish" else "Go on", onClick = leave) }, scene = scene) }

/** A quiet map: fields in soft shapes. Drawn behind the scene, always the same, so it says nothing about the answer. */
internal fun DrawScope.country() { val w = size.width; val h = size.height; val pen = Color(0xFFCDB67A).copy(alpha = 0.35f); for (i in 0..7) { val y = h * (0.12f + i * 0.115f); drawLine(pen, Offset(0f, y + (i % 3) * 9), Offset(w, y - (i % 2) * 16), 1.dp.toPx()) }; for (i in 0..4) { val x = w * (0.1f + i * 0.21f); drawLine(pen, Offset(x, h * 0.1f), Offset(x + w * 0.05f, h * 0.9f), 1.dp.toPx()) } }
private val INK = Color(0xFF38301C)
private fun airOf(d: Duo) = if (d == Duo.FIELD) Airs.dusk else Airs.map
private fun inkOf(d: Duo) = if (d == Duo.FIELD) CREAM else INK
private fun coat(d: Duo, i: Int) = if (d == Duo.FIELD) COATS[i] else DEEP[i]
/** The thing that must be placed: a ball on the ground, a flag on the map. */
private fun DrawScope.what(duo: Duo, at: Offset, held: Float = 0f) = if (duo == Duo.FIELD) ball(at, 0f, held) else pin(at, held = held)

@Composable private fun NearerQ(a: Asked, t: Task.Nearer, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, listOf(t.a, t.d), closed = false) }; val p = v.f(t.a); val d = v.f(t.d); val b = v.f(t.ball); val star = t.star?.let(v.f); val span = remember { spanOf(listOfNotNull(p, d, b, star), 9.0) }; val ink = inkOf(t.duo); val long = maxOf(p far b, d far b); val low = minOf(p far b, d far b); fun say(g: String) { if (a.open) a.commit(g, v.look) }; val same = if (t.duo == Duo.FIELD) "Both at once" else "Both the same"
    Asking(a, airOf(t.duo), leave, extra = { Reach { Pick(same) { say(if (t.tie) Make.BOTH else Make.BOTH) } } }, back = { if (t.duo != Duo.FIELD) country() }) {
        Plane(span, "ask", "${t.duo.one}, ${t.duo.two} and ${t.duo.spot}, seen from above", a.open, pad = 20, onDown = { a.open }, onUp = { at, tapped -> if (tapped) { val near = minOf(at far p, at far d); if (near < 11) { val hit = if ((at far p) < (at far d)) "A" else "D"; say(if (t.tie) Make.FIRST else hit) } } },
            spots = { plot -> if (a.open) { QuietSpot(t.duo.one, plot.at(p)) { say(if (t.tie) Make.FIRST else "A") }; QuietSpot(t.duo.two, plot.at(d)) { say(if (t.tie) Make.FIRST else "D") } } },
            tags = { buildList { add(name(if (t.duo == Duo.FIELD) t.duo.one else "A", p, ink, 17f, key = "A")); add(name(if (t.duo == Duo.FIELD) t.duo.two else "D", d, ink, 17f, key = "D")); if (run >= 1f) { add(onSide("${num(p far b, 0)} m", p, b, d, ink, key = "pa")); add(onSide("${num(d far b, 0)} m", d, b, p, ink, key = "pd")) } } }) { plot ->
            if (star != null) { star(plot.at(star), 0.9f); plot.ink.dot(plot.at(star), 9.dp.toPx()) }; val go = if (t.duo == Duo.FIELD && run > 0f) run * low else 0.0
            if (run > 0f) for ((i, h) in listOf(p, d).withIndex()) side(plot, h, along(h, b, (run * long / (h far b)).coerceAtMost(1.0)), coat(t.duo, i), 4.dp, dash = true)
            for ((i, h) in listOf(p, d).withIndex()) { val far = h far b; val at = along(h, b, minOf(go, far - 4).coerceAtLeast(0.0) / far); stand(t.duo, plot.at(at), i, if (t.duo == Duo.FIELD) facing(h, b) else 0f, if (run > 0f && run < 1f) (go * 0.9).toFloat() else 0f, if (run > 0.85f && far <= low + 0.01) (run - 0.85f) / 0.15f else 0f); plot.ink.dot(plot.at(at), 15.dp.toPx()) }
            what(t.duo, plot.at(b)); plot.ink.dot(plot.at(b), 11.dp.toPx()); if (run >= 1f && t.tie) drawCircle(GOLD, 17.dp.toPx(), plot.at(b), style = Stroke(3.dp.toPx())) } } }

@Composable private fun TickQ(a: Asked, t: Task.Tick, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, listOf(t.a, t.d), closed = false) }; val p = v.f(t.a); val d = v.f(t.d); val dots = remember { t.dots.map(v.f) }; val star = t.star?.let(v.f); var on by remember { mutableStateOf(setOf<Int>()) }; val span = remember { spanOf(dots + listOfNotNull(p, d, star), 4.0) }; val ink = inkOf(t.duo); val sound = LocalSounds.current; val dark = t.duo == Duo.FIELD
    fun flip(i: Int) { if (a.open) { on = if (i in on) on - i else on + i; sound.pop() } }; val more = remember(a.given) { if (a.open) null else on.sorted().firstOrNull { it !in t.fits } }
    Asking(a, airOf(t.duo), leave, "That is all", on.isNotEmpty(), { a.commit(on.sorted().joinToString(" ") { t.name(it) }, v.look) }, back = { if (!dark) country() }) {
        Plane(span, "ask", "Six dots, and A and D", a.open, pad = 22, onDown = { a.open }, onUp = { at, tapped -> if (tapped) dots.indices.minBy { dots[it] far at }.let { if ((dots[it] far at) < 6) flip(it) } }, spots = { plot -> if (a.open) dots.forEachIndexed { i, q -> QuietSpot("Dot ${t.name(i)}" + if (i in on) ", chosen" else "", plot.at(q)) { flip(i) } } },
            tags = { listOf(name("A", p, ink, 20f), name("D", d, ink, 20f)) + dots.indices.map { name(t.name(it), dots[it], ink, 17f, key = "d$it") } + (if (more != null && run >= 1f) listOf(onSide("${num(dots[more] far p, 0)} m", p, dots[more], d, ink, 15f, key = "x"), onSide("${num(dots[more] far d, 0)} m", d, dots[more], p, ink, 15f, key = "y")) else emptyList()) }) { plot ->
            if (t.drawn || run > 0f) side(plot, p, d, ink.copy(alpha = 0.55f), 2.dp); if (run > 0f) { val (m, n) = fairLine(p, d); val u = (n - m).unit * (90.0 * run); side(plot, m - u, m + u, if (dark) GOLD else Airs.map.go, 4.dp); if (run >= 1f) { ticks(plot, p, m, 1, ink); ticks(plot, m, d, 1, ink); corner(plot, d, m, n, ink, fill = false) }; if (more != null) for (e in listOf(p, d)) side(plot, e, dots[more], ink.copy(alpha = 0.7f), 2.dp, dash = true) }
            if (star != null) { star(plot.at(star), 1f); plot.ink.dot(plot.at(star), 11.dp.toPx()) }
            for (i in dots.indices) { val c = plot.at(dots[i]); val fit = run >= 1f && i in t.fits; if (i in on || fit) drawCircle(if (dark) GOLD.copy(alpha = 0.35f) else Color(0xFFFFB98A), 17.dp.toPx(), c); drawCircle(if (dark) Color(0xFF0C2528) else Color.White, 10.dp.toPx(), c); drawCircle(if (fit || i in on) (if (dark) GOLD else Airs.map.go) else ink, 8.dp.toPx(), c); if (i !in on) drawCircle(if (dark) Color(0xFF17403F) else Color(0xFFFFFCF2), 5.dp.toPx(), c); plot.ink.dot(c, 12.dp.toPx()) }
            stand(t.duo, plot.at(p), ASHA, if (dark) facing(p, d) else 0f); stand(t.duo, plot.at(d), DEV, if (dark) facing(d, p) else 0f); for (e in listOf(p, d)) plot.ink.dot(plot.at(e), 15.dp.toPx()) } } }

/** A road seen from above, wide, with a dashed middle. */
internal fun DrawScope.road(plot: Plot, a: P, b: P) { val s = plot.at(a); val e = plot.at(b); drawLine(Color(0xFFB79F68), s, e, 21.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFF6D675C), s, e, 17.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFFFF3CF), s, e, 1.5.dp.toPx(), StrokeCap.Butt, PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()))); plot.ink.line(s, e, 9.dp.toPx()) }
@Composable private fun WallQ(a: Asked, t: Task.Wall, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, listOf(P.O, t.you, t.ends.second), closed = false) }; val you = v.f(t.you); val o = v.f(P.O); val end = v.f(t.ends.second); val posts = remember { t.posts.map { v.f(t.post(it)) } }; var j by remember { mutableIntStateOf(if (t.posts.last() - t.across >= 1) t.posts.size - 1 else 0) }; var moved by remember { mutableStateOf(false) }; val span = remember { spanOf(listOf(o, you, end), t.k * t.c * 0.10) }; val buzz = rememberBuzz(); val red = Airs.map.go
    fun go(i: Int) { val n = i.coerceIn(posts.indices); if (n != j) buzz(); j = n; moved = true }; val best = t.posts.indexOf(0); val far = num(t.reach(t.posts[j]))
    Asking(a, Airs.map, leave, "This far", moved, { a.commit(far, v.look) }, extra = { Reach { Pick("‹", says = "Post nearer the corner") { go(j - 1) }; Note("String: $far m"); Pick("›", says = "Post further out") { go(j + 1) } } }, back = { country() }) {
        Plane(span, "ask", "Two roads that part. You stand on one of them.", a.open, pad = 22, onDown = { a.open }, onMove = { at, _ -> go(posts.indices.minBy { posts[it] far at }) }, onUp = { at, tapped -> if (tapped) go(posts.indices.minBy { posts[it] far at }) },
            spots = { plot -> if (a.open) posts.forEachIndexed { i, q -> QuietSpot("Post ${i + 1}", plot.at(q), 32.dp) { go(i) } } }, tags = { listOfNotNull(name("you", you, INK, 18f), if (run > 0f) onSide("${a.q.answer} m", you, posts[best], if (posts[j].near(posts[best])) end else posts[j], red, key = "best") else null, if (run > 0f && j != best) onSide("$far m", you, posts[j], posts[best], INK, key = "yours") else null) }) { plot ->
            road(plot, o, along(o, you, 1.12)); road(plot, o, end); for (q in posts) { drawCircle(Color.White, 6.dp.toPx(), plot.at(q)); drawCircle(INK, 4.dp.toPx(), plot.at(q)) }
            side(plot, you, posts[j], if (a.open) red else INK, 3.5.dp, dash = !a.open); if (run > 0f) { side(plot, you, posts[best], red, 4.dp, upTo = run); if (run >= 1f) corner(plot, you, posts[best], end, red, fill = false) }
            if (a.open) drawCircle(red, 7.dp.toPx(), plot.at(posts[j])); pinned(plot, you) } } }

/** The room from the side, so the floor is below and the ceiling above: it is never turned. */
@Composable private fun RoomQ(a: Asked, t: Task.Room, run: Float, leave: () -> Unit) { var i by remember { mutableIntStateOf(1) }; var moved by remember { mutableStateOf(false) }; val end = t.pegs[i]; val span = remember { Span(P(-t.w * 0.15, -t.w * 0.12), P(t.w * 1.04, t.h + t.w * 0.06)) }; val buzz = rememberBuzz(); val look = remember { Look.of(listOf(P(0, 0), P(t.w, 0), P(t.w, t.h), P(0, t.h))) }; fun go(n: Int) { val k = n.coerceIn(t.pegs.indices); if (k != i) buzz(); i = k; moved = true }; val chalk = Color(0xFF7A2E8C); val brown = Airs.yard.ink; val half = end / 2.0
    Asking(a, Airs.yard, leave, "Chalk it", moved, { a.commit(t.name(i), look) }, extra = { Reach { Pick("‹", says = "One metre back") { go(i - 1) }; Note(if (i < t.w) "${i + 1} m along the ceiling" else "${t.h - 1 - (i - t.w)} m up the right wall"); Pick("›", says = "One metre on") { go(i + 1) } } }) {
        Plane(span, "ask", "A room seen from the side, ${t.w} metres long and ${t.h} metres high", a.open, pad = 12, onDown = { a.open }, onMove = { at, _ -> go(t.pegs.indices.minBy { t.pegs[it] far at }) }, onUp = { at, tapped -> if (tapped) go(t.pegs.indices.minBy { t.pegs[it] far at }) },
            spots = { plot -> if (a.open) t.pegs.forEachIndexed { k, q -> QuietSpot(t.name(k), plot.at(q), 26.dp) { go(k) } } }, tags = { listOf(name("${t.w} m", P(t.w / 2.0, -t.w * 0.05), brown, 18f, key = "w"), name("${t.h} m", P(-t.w * 0.07, t.h / 2.0), brown, 18f, key = "h")) + if (run >= 1f) listOf(onSide("${num(half.y)} m", half, P(half.x, 0.0), P.O, Wet.string, key = "up"), onSide("${num(half.x)} m", P(0.0, half.y), half, P(half.x / 2, 0.0), Wet.string, key = "in")) else emptyList() }) { plot ->
            val box = listOf(P(0, 0), P(t.w, 0), P(t.w, t.h), P(0, t.h)); area(plot, box, Color(0xFFFFF6E8)); for (x in 1 until t.w) for (y in 1 until t.h) drawCircle(Color(0xFFD9B796).copy(alpha = 0.7f), 1.5.dp.toPx(), plot.at(P(x, y)))
            path(plot, box, Color(0xFF8C6A55), 3.dp, closed = true); side(plot, P(0, 0), P(t.w, 0), Wet.brick, 9.dp); side(plot, P(0, 0), P(0, t.h), Wet.brick, 9.dp); for ((k, q) in t.pegs.withIndex()) { val m = plot.at(q); val out = if (k < t.w) Offset(0f, -7.dp.toPx()) else Offset(7.dp.toPx(), 0f); drawLine(brown, m, m + out, (if ((if (k < t.w) k + 1 else t.h - 1 - (k - t.w)) % 5 == 0) 3 else 1.5).let { it.toFloat() }.dp.toPx()) }
            side(plot, P.O, end, chalk, 4.dp, dash = !a.open); if (a.open) dot(plot, end, chalk, grip = true, ground = Color.White)
            if (run > 0f) { val c = P(t.h, t.h); if (a.given != a.q.answer) side(plot, P.O, c, Airs.yard.glow, 4.5.dp, upTo = run); for (f in listOf(P(half.x, 0.0), P(0.0, half.y))) side(plot, half, f, Wet.string, 3.dp, upTo = run); dot(plot, half, Wet.string, 5.dp) } } } }

@Composable private fun HalveQ(a: Asked, t: Task.Halve, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, listOf(P(10, 0), P.O, P.polar(10.0, t.deg.toDouble())), closed = false) }; val b = v.f(P(10, 0)); val o = v.f(P.O); val c = v.f(P.polar(10.0, t.deg.toDouble())); val span = remember { spanOf(listOf(b, o, c, o + (spin(b, o, t.deg / 2.0) - o)), 1.4) }; var deg by remember { mutableDoubleStateOf(t.deg * if (a.stage.rng.nextBoolean()) 0.16 else 0.84) }; var moved by remember { mutableStateOf(false) }; val chalk = Color(0xFF7A2E8C)
    fun set(to: Double) { deg = to.coerceIn(3.0, t.deg - 3.0); moved = true }; val end = o + (spin(b, o, deg) - o); val half = spin(b, o, t.deg / 2.0)
    Asking(a, Airs.yard, leave, "Chalk it", moved, { val near = a.stage.estimated(Sense.ANGLE, deg, t.deg / 2.0); a.commit(if (near) a.q.answer else "${round(deg).toInt()}°", v.look) }, extra = { Reach { Pick("↺", says = "Turn it anticlockwise") { set(deg + 3) }; Pick("↻", says = "Turn it clockwise") { set(deg - 3) } } }) {
        Plane(span, "ask", "Two walls that meet in a corner. The chalk line is ${round(deg).toInt()}° from one and ${round(t.deg - deg).toInt()}° from the other.", a.open, pad = 20, onDown = { a.open }, onMove = { at, _ -> val g = turn(b, o, at); if ((at far o) > 1.2 && g < t.deg) set(g) }, onUp = { at, tapped -> val g = turn(b, o, at); if (tapped && (at far o) > 1.2 && g < t.deg) set(g) }) { plot ->
            area(plot, listOf(o, b, o + (b - o) + (c - o), c), Color(0xFFFFF6E8).copy(alpha = 0.75f)); for (e in listOf(b, c)) { side(plot, o, e, Wet.brick, 13.dp); side(plot, o, e, Color(0xFFC96C4B), 7.dp) }
            if (run > 0f) { side(plot, o, half, Airs.yard.glow, 5.dp, upTo = run); val q = along(o, half, 0.7); for (e in listOf(b, c)) { val f = foot(q, o, e); side(plot, q, f, Wet.string, 3.dp, upTo = run); if (run >= 1f) corner(plot, q, f, e, Wet.string, fill = false) }; dot(plot, q, Wet.string, 5.dp) }
            side(plot, o, end, chalk, 4.dp, dash = !a.open); if (a.open) dot(plot, end, chalk, grip = true, ground = Color.White) } } }

/** A page of whole steps, with addresses along the edges. */
@Composable internal fun BoxWithConstraintsScope.Page(key: Any?, ink: Color, says: String, onDown: (P) -> Boolean = { false }, onMove: (P, P) -> Unit = { _, _ -> }, onUp: (P, Boolean) -> Unit = { _, _ -> }, span: Span = PAGED, spots: @Composable (Plot) -> Unit = {}, tags: () -> List<Tag> = { emptyList() }, draw: DrawScope.(Plot) -> Unit) { val set = rememberGeo(); val style = remember(ink) { display(14.sp, ink.copy(alpha = 0.85f)) }
    Plane(span, "ask", says, key, pad = 6, onDown = onDown, onMove = onMove, onUp = onUp, spots = spots, tags = tags) { plot -> val n = Make.PAGE; for (i in 0..n) { val w = (if (i % 5 == 0) 1.4f else 0.7f).dp.toPx(); val c = ink.copy(alpha = if (i % 5 == 0) 0.42f else 0.17f); drawLine(c, plot.at(P(i, 0)), plot.at(P(i, n)), w); drawLine(c, plot.at(P(0, i)), plot.at(P(n, i)), w) }
        for (i in 0..n step 5) { geo(set, "$i", plot.at(P(i.toDouble(), -0.85)), style); if (i > 0) geo(set, "$i", plot.at(P(-0.85, i.toDouble())), style) }; draw(plot) } }
private val PAGED = Span(P(-1.5, -1.5), P(20.5, 20.5))
@Composable private fun ThreeQ(a: Asked, t: Task.Three, run: Float, leave: () -> Unit) { val dark = t.duo == Duo.FIELD; val ink = inkOf(t.duo); val look = remember { Look.of(t.ps) }; var at by remember { mutableStateOf(listOf(P(2, 2), P(18, 18), P(2, 18), P(18, 2), P(10, 1)).filter { p -> t.ps.all { it far p > 2 } && (t.centre?.far(p) ?: 9.0) > 3 }.let { if (it.isEmpty()) P(10, 19) else it.random(a.stage.rng) }) }; var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; val pull = remember { Pull() }; val buzz = rememberBuzz(); val c = t.centre
    fun put(p: P) { val q = P(round(p.x).coerceIn(0.0, 20.0), round(p.y).coerceIn(0.0, 20.0)); if (!q.near(at, 1e-6)) buzz(); at = q; moved = true }; val none = a.given == Make.NONE; val ring = if (run > 0f && c != null) Circle(c, c far t.ps[0]) else null
    val span = remember(run > 0f) { if (ring == null) PAGED else Span(P(minOf(-1.5, ring.c.x - ring.r - 0.4), minOf(-1.5, ring.c.y - ring.r - 0.4)), P(maxOf(20.5, ring.c.x + ring.r + 0.4), maxOf(20.5, ring.c.y + ring.r + 0.4))) }
    Asking(a, airOf(t.duo), leave, "Here", moved, { a.commit(said(at), look) }, extra = { Reach { Nudge(if (dark) "Ball" else "Flag") { put(at + it) } }; Reach { Pick("No such place") { a.commit(Make.NONE, look) }; Note(if (moved) said(at) else "(…, …)") } }) {
        Page(a.open, ink, if (t.shown) "A page with A, D and M" else "An empty page of whole steps", span = span, onDown = { p -> if (pull.take(p, at, 2.6)) held = true; a.open }, onMove = { p, _ -> if (pull.on) put(p + pull.off) }, onUp = { p, tapped -> held = false; if (tapped && !pull.on) put(p); pull.on = false },
            tags = { if (t.shown || run > 0f) t.ps.mapIndexed { i, p -> name(Turf.LETTERS[i], p, ink, 20f) } else emptyList() }) { plot ->
            if (run > 0f) { for ((i, j) in listOf(0 to 1, 1 to 2)) { val (m, n) = fairLine(t.ps[i], t.ps[j]); val u = (n - m).unit * (60.0 * run); side(plot, m - u, m + u, ink.copy(alpha = 0.6f), 2.dp, dash = true) }; if (ring != null) { ring(plot, Circle(ring.c, ring.r * run), if (dark) GOLD else Airs.map.go, 3.dp); for (p in t.ps) side(plot, ring.c, p, ink.copy(alpha = 0.7f), 2.dp); star(plot.at(ring.c), 1.1f); plot.ink.dot(plot.at(ring.c), 11.dp.toPx()) } }
            if (t.shown || run > 0f) t.ps.forEachIndexed { i, p -> badge(plot.at(p), i, 0.95f); plot.ink.dot(plot.at(p), 12.dp.toPx()) }
            if (!none) what(t.duo, plot.at(at), if (held || !moved) 1f else 0.3f) } } }

private val TOOFAR = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
/** A steel tape to pull out with the thumb: half a metre a mark. */
@Composable private fun Tape(value: Double, max: Double, live: Boolean, onValue: (Double) -> Unit) { val set = rememberGeo(); val style = remember { display(15.sp, Color(0xFF43241A)) }; val put = latest(onValue); val d = androidx.compose.ui.platform.LocalDensity.current.density
    androidx.compose.foundation.layout.BoxWithConstraints { val w0 = constraints.maxWidth; fun at(x: Float) = (round((x - 22 * d) / (w0 - 44 * d) * max * 2) / 2).coerceIn(0.5, max)
    Canvas(Modifier.fillMaxWidth().height(54.dp).testTag("tape").semantics { contentDescription = "A tape, pulled out to ${num(value)} metres" }.fingerFor(live, { live }, { o, _ -> put.f(at(o.x)) }, { o, _ -> put.f(at(o.x)) })) {
        val l = 22.dp.toPx(); val w = size.width - 2 * l; val y = 8.dp.toPx(); val h = 26.dp.toPx(); drawRoundRect(Color(0x26000000), Offset(l, y), Size(w, h), CornerRadius(5.dp.toPx())); val e = l + w * (value / max).toFloat(); drawRoundRect(Color(0xFFFFD54A), Offset(l - 6.dp.toPx(), y), Size(e - l + 6.dp.toPx(), h), CornerRadius(3.dp.toPx())); for (i in 1..(max * 2).toInt()) { val x = l + w * (i / 2.0 / max).toFloat(); if (x <= e + 1f) drawLine(Color(0xFF43241A), Offset(x, y), Offset(x, y + if (i % 2 == 0) h * 0.6f else h * 0.32f), 1.5.dp.toPx()); if (i % 4 == 0) geo(set, "${i / 2}", Offset(x, y + h + 10.dp.toPx()), style) }
        drawRoundRect(Color(0xFF8A2F12), Offset(e - 5.dp.toPx(), y - 5.dp.toPx()), Size(10.dp.toPx(), h + 10.dp.toPx()), CornerRadius(4.dp.toPx())); drawRoundRect(Color(0xFF43241A), Offset(0f, y - 6.dp.toPx()), Size(l + 2.dp.toPx(), h + 12.dp.toPx()), CornerRadius(8.dp.toPx())) } } }
@Composable private fun RoundQ(a: Asked, t: Task.Round, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, t.ps) }; val ps = remember { t.ps.map(v.f) }; val c = remember { inside(ps[0], ps[1], ps[2]).c }; val span = remember { spanOf(ps, (ps[0] far ps[1]) * 0.09) }; val max = remember { maxOf(8.0, (t.high ?: 0) / 3.0 + 2, t.r + 2.0).let { ceil(it) } }; var r by remember { mutableDoubleStateOf(0.5) }; var moved by remember { mutableStateOf(false) }; fun put(x: Double) { val k = x.coerceIn(0.5, max); if (k != r) { r = k; moved = true } }; val brown = Airs.yard.ink; val g = t.high?.let { h -> val i = t.on; val s = ps[i]; val e = ps[(i + 1) % 3]; val top = ps[(i + 2) % 3]; top to foot(top, s, e) }
    Asking(a, Airs.yard, leave, "This far", moved, { a.commit(num(r), v.look) }, extra = { Reach { Pick("−", says = "Tape shorter") { put(r - 0.5) }; Note("${num(r)} m"); Pick("+", says = "Tape longer") { put(r + 0.5) } }; Tape(r, max, a.open) { put(it) } }) {
        Plane(span, "ask", "A yard with walls of ${both(t.sides.map { "$it" })} metres", a.open, pad = 18, tags = { List(3) { onSide("${t.sides[it]} m", ps[it], ps[(it + 1) % 3], centroid(ps), brown, key = "s$it") } + listOfNotNull(if (t.high != null && run <= 0f) onSide("${t.high} m", g!!.first, g.second, ps[t.on], Wet.string, key = "h") else null, if (run >= 1f) (0..2).maxBy { t.sides[it] }.let { onSide("${t.r} m", c, foot(c, ps[it], ps[(it + 1) % 3]), color = Wet.string, key = "r") } else null) }) { plot -> yard(plot, ps)
            if (g != null && run <= 0f) { side(plot, g.first, g.second, Wet.string, 2.5.dp, dash = true); corner(plot, g.first, g.second, if ((ps[t.on] far g.second) > 1e-6) ps[t.on] else ps[(t.on + 1) % 3], Wet.string, fill = false) }
            if (run > 0f) { val inks = listOf(Color(0xFFE9A13B), Color(0xFF58A7B8), Color(0xFFB77BC7)); for (i in 0..2) { area(plot, listOf(ps[i], ps[(i + 1) % 3], c), inks[i].copy(alpha = 0.40f)); side(plot, ps[i], c, Wet.chalk, 2.dp) }; ring(plot, Circle(c, t.r * run.toDouble()), Wet.water, 3.dp, Wet.water.copy(alpha = 0.5f)); if (a.given != a.q.answer) { drawCircle(Color(0xFFC1272D), plot.px(r), plot.at(c), style = Stroke(2.5.dp.toPx(), pathEffect = TOOFAR)); plot.ink.arc(plot.at(c), plot.px(r), 0f, 360f, 1.5.dp.toPx(), Ink.FAINT) }; if (run >= 1f) strings(plot, ps, c) }
            dot(plot, c, Wet.chalk, 5.dp) } } }

@Composable private fun BalanceQ(a: Asked, t: Task.Balance, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, t.tri) }; val ps = remember { t.tri.map(v.f) }; val low = mid(ps[0], ps[1]); val top = ps[2]; val span = remember { spanOf(ps, 2.6) }; var up by remember { mutableDoubleStateOf(round((if (a.stage.rng.nextBoolean()) 0.72 else 0.08) * t.m) / t.m) }; var moved by remember { mutableStateOf(false) }; val at = along(low, top, up); val m = t.m.toDouble(); val from = if (t.fromCorner) (1 - up) * m else up * m; val buzz = rememberBuzz()
    fun put(k: Double) { up = (round(k * m * 2) / 2 / m).coerceIn(0.0, 1.0); moved = true }; fun reach(p: P) = put(((p - low) dot (top - low)) / ((top - low) dot (top - low)))
        val g = centroid(ps); val u = remember { (ps[1] - ps[0]).unit }; val near = abs(up - 1 / 3.0) < 1e-6; val tip = (up - 1 / 3.0).let { if (abs(it) < 0.03) 0.0 else if (it > 0) -1.0 else 1.0 }
    Asking(a, Airs.table, leave, "Hold it here", moved, { if (abs(up - 1 / 3.0) <= 0.026 + 0.26 / m) { up = 1 / 3.0; a.commit(a.q.answer, v.look) } else a.commit(num(if (abs(up - 0.5) <= 0.026) m / 2 else from), v.look) }, extra = { Reach { Pick("−", says = "Towards the far side") { put(up - (if (t.m > 24) 1 else 0.5).toDouble() / m); buzz() }; Note("${num(from)} cm from the ${if (t.fromCorner) "corner" else "far side"}"); Pick("+", says = "Towards the corner") { put(up + (if (t.m > 24) 1 else 0.5).toDouble() / m); buzz() } } }) {
        Plane(span, "ask", "A card triangle with a line from a corner to the middle of the far side", a.open, pad = 14, spill = true, onDown = { a.open }, onMove = { p, _ -> reach(p) }, onUp = { p, tapped -> if (tapped) reach(p) },
            tags = { if (run > 0f) (if (near) listOf(onSide("${t.m / 3}", low, g, ps[0], Card.pencil, key = "l"), onSide("${2 * t.m / 3}", g, top, ps[0], Card.pencil, key = "h")) else emptyList()) else listOf(onSide("${t.m} cm", low, top, if (up > 0.4) ps[0] else ps[1], Card.pencil, key = "m")) }) { plot -> fingertip(plot, at); val k = if (run <= 0f || near) 0.0 else part(run, 0.1f, 0.8f).toDouble() * tip
            if (k == 0.0) card(plot, ps) else card(plot, ps, at, u, k); val top2 = if (k == 0.0) top else tipped(listOf(top), at, u, k)[0]; val low2 = if (k == 0.0) low else tipped(listOf(low), at, u, k)[0]; side(plot, low2, top2, Card.pencil, 2.5.dp); if (k == 0.0) { ticks(plot, ps[0], low, 1, Color(0xFFB0215A)); ticks(plot, low, ps[1], 1, Color(0xFFB0215A)) }
            touchPoint(plot, at, a.open); if (run > 0f && !near) { dot(plot, if (k == 0.0) g else tipped(listOf(g), at, u, k)[0], Card.pencil, 6.dp, open = true) } } } }

@Composable private fun PiecesQ(a: Asked, t: Task.Pieces, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, t.tri) }; val ps = remember { t.tri.map(v.f) }; val g = centroid(ps); val u = (ps[1] - ps[0]).unit; val small = remember { nine(ps) }; val span = remember { spanOf(ps, 3.0) }; fun say(s: String) { if (a.open) a.commit(s, v.look) }; val low = along(g, mid(ps[0], ps[1]), 0.5); val high = along(g, ps[2], 0.35)
    Asking(a, Airs.table, leave, extra = { Reach { Pick("The same") { say(Make.SAME) } } }) {
        Plane(span, "ask", "A card triangle lying level on the edge of a ruler", a.open, pad = 12, onDown = { a.open }, onUp = { p, tapped -> if (tapped && holds(ps, p)) say(if (((p - g) dot u.left) < 0) Make.WIDE else Make.TIP) }, spots = { plot -> if (a.open) { QuietSpot("The wide piece", plot.at(low)) { say(Make.WIDE) }; QuietSpot("The corner piece", plot.at(high)) { say(Make.TIP) } } },
            tags = { if (run >= 1f) small.mapIndexed { i, s -> org.navgurukul.geometry.kit.geo.inside("${if (i < 5) i + 1 else i - 4}", s.map { it + u.left * (if (i < 5) -0.5 else 0.5) }, Card.edge, 17f, key = "n$i") } else emptyList() }) { plot -> ruler(plot, g, u, 13.5)
            if (run <= 0f) { card(plot, ps); edge(plot, g, u, 13.5, true) } else { val by = u.left * (0.5 * run); val (l, r) = cut(ps, g, g + u); card(plot, r.map { it - by }); card(plot, l.map { it + by }); small.forEachIndexed { i, s -> if (run * 9 > i) { val q = s.map { if (i < 5) it - by else it + by }; area(plot, q, if (i < 5) Color(0xFFFFE3A8) else Color(0xFFFFC2D6)); path(plot, q, Card.edge, 1.5.dp, closed = true) } } } } } }

@Composable private fun CountQ(a: Asked, t: Task.Count, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, listOf(P(-t.d / 2, 0), P(t.d / 2, 0)), closed = false) }; val p = v.f(P(-t.d / 2, 0)); val d = v.f(P(t.d / 2, 0)); val m = mid(p, d); val n = (d - p).left.unit; val places = remember { t.places.map(v.f) }; val by = remember { a.stage.slack(Sense.LENGTH, t.r.toDouble()).coerceIn(t.d * 0.18, t.d * 0.23) }; val dark = t.duo == Duo.FIELD; val ink = inkOf(t.duo); val gold = if (dark) GOLD else Airs.map.go
    var flags by remember { mutableStateOf(listOf<P>()) }; val w = t.d * 0.93; val span = remember { Span(m - P(w, w * 1.02), m + P(w, w * 0.92)) }; val sound = LocalSounds.current
    fun tap(q: P) { val i = flags.indices.minByOrNull { flags[it] far q }; flags = if (i != null && (flags[i] far q) < t.d * 0.12) flags - flags[i] else if (flags.size < 4 && (q far p) > t.d * 0.12 && (q far d) > t.d * 0.12) flags + q else flags; sound.pop() }
    val stray = if (a.open) null else flags.firstOrNull { f -> places.none { (it far f) <= by } }; val out = if (t.truth == 2) t.up else t.d * 0.4
    Asking(a, airOf(t.duo), leave, "That is all", flags.isNotEmpty(), { a.commit(counted(flags, places, by), v.look) }, extra = { Reach { Pick("There is none") { flags = emptyList(); a.commit("0", v.look) } } }, back = { if (!dark) country() }) {
        Plane(span, "ask", "${t.duo.one} and ${t.duo.two}, ${t.d} metres apart, and a string of ${t.r} metres", a.open, pad = 8, onDown = { a.open }, onUp = { q, tapped -> if (tapped) tap(q) }, spots = { plot -> if (a.open) for ((s, q) in listOf("Halfway between them" to m, "Off to one side" to m + n * out, "Off to the other side" to m - n * out)) QuietSpot(s, plot.at(q)) { tap(q) } },
            tags = { buildList { add(name("A", p, ink, 20f)); add(name("D", d, ink, 20f)); add(onSide("${t.d} m", p, d, color = ink, key = "gap")); if (a.open) add(name("string: ${t.r} m", span.lo + P(t.r / 2.0, t.d * 0.05), ink, 16f, key = "str")) else if (run >= 1f && stray == null && t.truth == 2) add(onSide("${t.r} m", p, places[0], d, ink, 16f, key = "len")); if (stray != null && run >= 1f) for ((e, o) in listOf(p to d, d to p)) add(onSide("${num(stray far e, 0)} m", e, stray, o, ink, 16f, key = if (e === p) "sa" else "sd")) } }) { plot -> side(plot, p, d, ink.copy(alpha = 0.6f), 2.dp)
            if (a.open) { val s = span.lo + P(0.0, t.d * 0.05); side(plot, s, s + P(t.r, 0), gold, 4.dp); for (e in listOf(s, s + P(t.r, 0))) { drawCircle(gold, 5.dp.toPx(), plot.at(e)) } }
            if (run > 0f) { for ((i, e) in listOf(p, d).withIndex()) { val o = plot.at(e); drawCircle(coat(t.duo, i).copy(alpha = 0.85f), plot.px(t.r * run.toDouble()), o, style = Stroke(3.dp.toPx())); plot.ink.arc(o, plot.px(t.r.toDouble()), 0f, 360f, 2.dp.toPx(), Ink.FAINT); drawCircle(coat(t.duo, i).copy(alpha = 0.10f), plot.px(t.r * run.toDouble()), o) }; if (run >= 1f) { if (stray != null) for (e in listOf(p, d)) side(plot, e, stray, ink.copy(alpha = 0.7f), 2.dp, dash = true); val at = places; if (stray == null) for (q in at) { side(plot, p, q, coat(t.duo, 0), 2.dp, dash = true); side(plot, d, q, coat(t.duo, 1), 2.dp, dash = true) }; for (q in at) { star(plot.at(q), 1.2f); plot.ink.dot(plot.at(q), 12.dp.toPx()) } } }
            stand(t.duo, plot.at(p), ASHA, if (dark) facing(p, d) else 0f); stand(t.duo, plot.at(d), DEV, if (dark) facing(d, p) else 0f); for (e in listOf(p, d)) plot.ink.dot(plot.at(e), 15.dp.toPx()); for (f in flags) { val c = plot.at(f); flag(c, Color(0xFFE23D4B)); plot.ink.dot(c, 6.dp.toPx()); plot.ink.dot(c + Offset(7.dp.toPx(), -22.dp.toPx()), 13.dp.toPx()) } } } }

/** How a place in a triangle was found: three equal strings to the corners, three equal strings to the walls, or the lines from corners to middles. */
internal fun DrawScope.found(plot: Plot, ps: List<P>, id: String, p: P, color: Color, k: Float = 1f) { when (id) { "corners" -> { for (c in ps) { side(plot, p, c, color, 2.5.dp, upTo = k); if (k >= 1f) ticks(plot, p, c, 1, color) } }; "walls" -> { val r = p far foot(p, ps[0], ps[1]); ring(plot, Circle(p, r * k), color, 2.dp, dash = true); for (i in 0..2) { val f = foot(p, ps[i], ps[(i + 1) % 3]); side(plot, p, f, color, 2.5.dp, upTo = k); if (k >= 1f) corner(plot, p, f, ps[i], color, fill = false, size = 9.dp) } }; else -> for (i in 0..2) { val m = mid(ps[(i + 1) % 3], ps[(i + 2) % 3]); side(plot, ps[i], m, color, 2.5.dp, upTo = k); if (k >= 1f) { ticks(plot, ps[(i + 1) % 3], m, i + 1, color); ticks(plot, m, ps[(i + 2) % 3], i + 1, color) } } } }
@Composable private fun WhichQ(a: Asked, t: Task.Which, run: Float, leave: () -> Unit) { val v = remember { posed(a.stage, t.ps) }; val ps = remember { t.ps.map(v.f) }; val at = remember { t.order.map { v.f(t.place(it)) } }; val best = remember { v.f(best(t)) }; var on by remember { mutableIntStateOf(-1) }; val span = remember { spanOf(ps + at, 1.7) }; val show = rememberRun(if (on < 0) null else on, a.stage.still, 500); val red = Airs.map.go; val card = t.job == Job.TRAY; val sum = t.job == Job.LONGEST || t.job == Job.TOTAL
    val air = if (card) Airs.table else Airs.map; val ink = air.ink; val right = if (a.q.answer == Make.NONE) -1 else t.order.indexOf(a.q.answer); fun choose(i: Int) { if (a.open) on = i }
    Asking(a, air, leave, if (on < 0) "Here" else "Here, at ${"PQR"[on]}", on >= 0, { a.commit(t.order[on], v.look) }, extra = { Reach { for (i in 0..2) Pick("PQR"[i].toString(), on = on == i) { choose(i) }; if (sum) Pick("None of these") { on = -1; a.commit(Make.NONE, v.look) } } }, back = { if (!card) country() }) {
        Plane(span, "ask", "A triangle with three places marked P, Q and R", a.open, pad = 20, onDown = { a.open }, onUp = { p, tapped -> if (tapped) at.indices.minBy { at[it] far p }.let { if ((at[it] far p) < 3) choose(it) } }, tags = { at.indices.map { name("PQR"[it].toString(), at[it], ink, 20f) } + if (run >= 1f && right < 0) listOf(name("S", best, red, 20f)) else emptyList() }) { plot ->
            if (card) card(plot, ps) else if (t.job == Job.TANK) for (i in 0..2) road(plot, ps[i], ps[(i + 1) % 3]) else { path(plot, ps, Color(0xFFB79F68), 2.dp, dash = true, closed = true); ps.forEachIndexed { i, p -> village(plot.at(p), i); plot.ink.dot(plot.at(p), 18.dp.toPx()) } }
            val shown = if (a.open) on else right; if (shown >= 0) found(plot, ps, t.order[shown], at[shown], if (a.open) Color(0xFF6B3FA0) else red, if (a.open) show.value else run); if (run > 0f && right < 0) for (p in ps) side(plot, best, p, red, 3.dp, upTo = run)
            if (run > 0f && right < 0 && on >= 0) for (p in ps) side(plot, at[on], p, ink.copy(alpha = 0.5f), 2.dp, dash = true)
            for (i in at.indices) { val c = plot.at(at[i]); drawCircle(Color.White, 9.dp.toPx(), c); drawCircle(if (i == shown) red else ink, 7.dp.toPx(), c); plot.ink.dot(c, 10.dp.toPx()) }; if (run > 0f && right < 0) { star(plot.at(best), 1.2f); plot.ink.dot(plot.at(best), 12.dp.toPx()) } } } }
