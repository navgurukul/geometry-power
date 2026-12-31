package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.roundToInt

// "Why does the plane start north?": a line that is straight on the map, and a thread pulled tight on the globe.

@Composable internal fun ThreadMap(stage: Stage) = if (stage.depth <= 1) Flight(stage) else SameRow(stage)

private val LAND = Color(0xFFF3E3B3); private val COAST = Color(0xFFB99A5B); private val WATER = Color(0xFF9ED8DC); private val LINE = Color(0xFF0B5F70); private val THREAD = Color(0xFFE5342B); private val DRAFT = Color(0xFF6A2C91)
/** Kilometres, as one says them. */
private fun km(x: Double) = "${num((x / 100).roundToInt() * 100.0)} km"

/** A flat map: every row as long as every other, which is not so on the ball. */
private class Chart(val west: Double, val east: Double, val south: Double, val north: Double, val size: Size) { fun x(lon: Double): Float { var l = lon; while (l < (west + east) / 2 - 180) l += 360; while (l > (west + east) / 2 + 180) l -= 360; return ((l - west) / (east - west) * size.width).toFloat() }
    fun y(lat: Double) = ((north - lat) / (north - south) * size.height).toFloat(); fun at(v: V3) = Offset(x(Earth.lon(v)), y(Earth.lat(v))); fun back(o: Offset) = Earth.spot((north - o.y / size.height * (north - south)).coerceIn(-89.0, 89.0), west + o.x / size.width * (east - west)) }

/** The flat map with whatever is drawn on it. */
@Composable private fun FlatMap(west: Double, east: Double, south: Double, north: Double, says: String, modifier: Modifier = Modifier, step: Any? = Unit, onDown: (V3) -> Boolean = { false }, onMove: (V3) -> Unit = {}, onUp: (V3) -> Unit = {}, draw: DrawScope.(Chart) -> Unit) = BoxWithConstraints(modifier) { val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val chart = remember(size, west, north) { Chart(west, east, south, north, size) }
    val coasts = remember(chart) { Earth.LANDS.map { l -> Path().apply { var was = 0f; var shift = 0f; l.forEachIndexed { i, (x, y) -> var px = chart.x(x); if (i > 0) { val full = (360 / (east - west) * size.width).toFloat(); if (px - was > full / 2) px -= full else if (was - px > full / 2) px += full }; was = px; if (i == 0) moveTo(px + shift, chart.y(y)) else lineTo(px + shift, chart.y(y)) }; close() } } }
    Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).testTag("map").semantics { contentDescription = says }.fingerFor(step, { onDown(chart.back(it)) }, { o, _ -> onMove(chart.back(o)) }, { o, _ -> onUp(chart.back(o)) })) { drawRect(WATER); for (p in coasts) { drawPath(p, LAND); drawPath(p, COAST, style = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)) }
        val w = 1.dp.toPx(); var a = (south / 20).roundToInt() * 20; while (a <= north) { drawLine(LINE.copy(alpha = 0.32f), Offset(0f, chart.y(a.toDouble())), Offset(size.width, chart.y(a.toDouble())), w); a += 20 }; var b = (west / 30).roundToInt() * 30; while (b <= east) { val x = ((b - west) / (east - west) * size.width).toFloat(); drawLine(LINE.copy(alpha = 0.32f), Offset(x, 0f), Offset(x, size.height), w); b += 30 }; draw(chart) } }

/** The globe with its coasts and rows. */
internal fun DrawScope.earth(o: Orb, rows: Boolean = true) = with(o) { ball(); val w = 1.2.dp.toPx()
    // Some five hundred points for every picture, so nothing is made on the way: what lies behind is drawn in to the edge.
    for (land in Earth.COASTS) { val all = Pens.path(); val shore = Pens.path(); var seen = false; var was = false
        for (i in 0..land.size) { val v = land[i % land.size]; val z = near(v); var x = v dot aim.right; var y = v dot aim.up; if (z < 0) { val l = kotlin.math.hypot(x, y).coerceAtLeast(1e-9); x /= l; y /= l }; val px = c.x + (x * r).toFloat(); val py = c.y - (y * r).toFloat(); if (i == 0) all.moveTo(px, py) else all.lineTo(px, py); if (z > 0) { seen = true; if (was) shore.lineTo(px, py) else shore.moveTo(px, py) }; was = z > 0 }
        if (seen) { all.close(); drawPath(all, LAND); drawPath(shore, COAST, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
    if (rows) { for (h in -60..60 step 20) row(V3.Y, h.toDouble(), LINE.copy(alpha = 0.35f), 1f, behind = 0f); for (l in 0 until 12) road(V3.Y, V3(sind(l * 30.0), 0.0, cosd(l * 30.0)), 180.0, LINE.copy(alpha = 0.28f), 1f, behind = 0f) }; drawCircle(Color.White.copy(alpha = 0.6f), r, c, style = Stroke(1.5.dp.toPx())) }
private fun DrawScope.way(ps: List<Offset?>, color: Color, width: Float, dash: PathEffect? = null, rim: Boolean = true) { val p = Pens.path(); var on = false; for (o in ps) { if (o == null) on = false else if (on) p.lineTo(o.x, o.y) else { p.moveTo(o.x, o.y); on = true } }; if (rim) drawPath(p, Color.White.copy(alpha = 0.85f), style = Stroke((width + 3).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash)); drawPath(p, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash)) }
private fun Orb.seen(ps: List<V3>) = ps.map { if (near(it) > -0.01) at(it, 1.006f) else null }
private fun DrawScope.pin(o: Offset) { val s = 1.dp.toPx(); drawCircle(INK, 7 * s, o); drawCircle(CREAM, 5 * s, o); drawCircle(THREAD, 3 * s, o) }
/** A plane from above, flying [way] degrees anticlockwise from the right. */
internal fun DrawScope.plane(o: Offset, way: Double, k: Float = 1f) = rotate(-way.toFloat(), o) { val s = k.dp.toPx(); fun p(vararg v: Float) = Pens.path().apply { for (i in v.indices step 2) if (i == 0) moveTo(o.x + v[0] * s, o.y + v[1] * s) else lineTo(o.x + v[i] * s, o.y + v[i + 1] * s); close() }
    val all = listOf(p(5f, -2f, -4f, -16f, -9f, -16f, -4f, -2f, -4f, 2f, -9f, 16f, -4f, 16f, 5f, 2f), p(-11f, -1f, -16f, -7f, -19f, -7f, -17f, 0f, -19f, 7f, -16f, 7f, -11f, 1f)); for (q in all) drawPath(q, INK, style = Stroke(3 * s, join = StrokeJoin.Round)); drawLine(INK, o + Offset(-17 * s, 0f), o + Offset(14 * s, 0f), 9 * s, StrokeCap.Round); for (q in all) drawPath(q, CREAM); drawLine(CREAM, o + Offset(-17 * s, 0f), o + Offset(14 * s, 0f), 6 * s, StrokeCap.Round); drawCircle(LINE, 2 * s, o + Offset(13 * s, 0f)) }

// ---------------------------------------------------------------- depth 1: Delhi to San Francisco

@Composable private fun Flight(stage: Stage) { val a = Earth.DELHI.at; val b = Earth.FRISCO.at; val tight = remember { Earth.straight(a, b, 60) }; var step by remember { mutableIntStateOf(0) }; var draft by remember { mutableStateOf(listOf<V3>()) }; var mine by remember { mutableStateOf(listOf<V3>()) }; var note by remember { mutableStateOf("") }; var pulled by remember { mutableFloatStateOf(0f) }; var auto by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val orb = remember { Orb(1, Skins.sea) }; val set = rememberGeo(); val long = remember(mine) { Earth.long(mine) }; val short = remember { Earth.long(tight) }; val fly = rememberRun(if (step == 2) 1 else null, stage.still, 2600)
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, Make.ROW, stage.world, stage.level(), Bug.ROW) }) { stage.done(Keepsake("A straight line on a map of the world is not the shortest way. A thread pulled tight on a globe is.", "", "Delhi to San Francisco: ${km(short)} by thread, and the plane starts nearly north.")) }; return }
    fun line() = (0..60).map { i -> val t = i / 60.0; Earth.spot(Earth.DELHI.lat + (Earth.FRISCO.lat - Earth.DELHI.lat) * t, 77.2 + (237.6 - 77.2) * t) }
    /** The drawn way, shared out evenly, from pin to pin. */
    fun take(ps: List<V3>) { val all = listOf(a) + ps + b; val g = all.zipWithNext { p, q -> Ball.gap(p, q) }; val full = g.sum(); mine = (0..60).map { i -> var left = full * i / 60; var k = 0; while (k < g.size - 1 && left > g[k]) { left -= g[k]; k++ }; val h = Ball.ahead(all[k], all[k + 1]); if (h == null) all[k] else Ball.on(all[k], h, minOf(left, g[k])) }; draft = emptyList(); note = ""; sound.pop() }
    fun pull(by: Float) { if (pulled >= 1f) return; pulled = (pulled + by).coerceIn(0f, 1f); if (pulled >= 0.97f) { pulled = 1f; auto = false; buzz(); sound.good() } }
    rememberFrames(auto) { dt -> if (auto) pull(if (stage.still) 1f else dt / 1.4f) }
    val now = remember(mine, pulled) { if (mine.isEmpty()) emptyList() else if (pulled >= 1f) tight else mine.mapIndexed { i, p -> val h = Ball.ahead(p, tight[i]); if (h == null) p else Ball.on(p, h, Ball.gap(p, tight[i]) * pulled) } }; val dash = remember { PathEffect.dashPathEffect(floatArrayOf(16f, 12f)) }
    Place(Airs.sea, when (step) { 0 -> note.ifEmpty { if (mine.isEmpty()) "Draw the 'shortest' flight on this map, from Delhi to San Francisco." else "Your way is '${km(long)}' long. Is there a shorter one?" }; 1 -> if (pulled >= 1f) "Tight: '${km(short)}'. ${if (long - short > 300) "That is ${km(long - short)} less." else "You had it already!"}" else "Your line, laid on the 'globe' as a thread. Pull it 'tight'."; else -> if (fly.value < 1f) "The tight thread, back on the flat map." else "It starts nearly 'north'. The map draws the far north much too 'wide'." },
        when (step) { 0 -> if (mine.isEmpty() && note.isEmpty()) "Start at Delhi." else ""; 1 -> if (pulled >= 1f) "" else "Pull upwards."; else -> if (fly.value < 1f) "" else "On the globe that way is the straight one." }, high = 86, pad = { when (step) {
            0 -> if (mine.isEmpty()) Cap("Draw a straight line") { take(line().drop(1).dropLast(1)) } else Keys { Cap("Draw again") { mine = emptyList() }; Go("Try it on the globe") { step = 1 } }; 1 -> if (pulled >= 1f) Go("Back to the map") { step = 2 } else Cap("Pull it tight", enabled = !auto) { auto = true }; else -> Go("Now you", fly.value >= 1f) { step = 3 } } }) {
        if (step == 1) Globe(orb, "globe", "A globe seen from above the North Pacific, with a thread from Delhi to San Francisco. It is ${km(Earth.long(now))} long.", 138, step = pulled >= 1f, onDown = { pulled < 1f }, onMove = { _, by -> pull(-by.y / (orb.r * 1.1f)) }) { o -> o.aim = Earth.over(56.0, 157.0); earth(o); way(o.seen(now), THREAD, 3.5f); for (c in listOf(Earth.DELHI, Earth.FRISCO)) pin(o.at(c.at)); plate(set, "Delhi", o.at(a) + Offset(0f, 20.dp.toPx()), 15f); plate(set, "San Francisco", o.at(b) + Offset(-10.dp.toPx(), 20.dp.toPx()), 15f); plate(set, km(Earth.long(now)), o.at(now[30]) + Offset(0f, (if (pulled > 0.7f) 24 else -22).dp.toPx()), 17f) }
        else { val tall = maxHeight > maxWidth * 1.05f; Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.Center, Alignment.CenterHorizontally) { FlatMap(56.0, 252.0, -46.0, 85.0, "A flat map from India across the Pacific to America." + if (mine.isEmpty()) "" else " Your way is ${km(long)} long.", (if (tall) Modifier.fillMaxWidth() else Modifier.fillMaxHeight()).aspectRatio(0.96f, matchHeightConstraintsFirst = !tall), step = step to mine.isEmpty(),
            onDown = { p -> if (step == 0 && mine.isEmpty()) { if (Ball.gap(p, a) < 16) { draft = listOf(a); note = "" } else note = "Start at 'Delhi', and go to San Francisco."; true } else false }, onMove = { p -> if (draft.isNotEmpty() && Ball.gap(draft.last(), p) > 1.2) draft = draft + p }, onUp = { p -> if (draft.isNotEmpty()) { if (Ball.gap(p, b) < 16) take(draft.drop(1)) else { draft = emptyList(); note = "Go on, all the way to 'San Francisco'." } } }) { m ->
            if (draft.size > 1) way(draft.map(m::at), DRAFT, 4f); if (mine.isNotEmpty()) way(mine.map(m::at), DRAFT, 4f, if (step == 2) dash else null); if (step == 2) { val k = fly.value; val n = (k * 60).toInt(); way(tight.take(n + 1).map(m::at), THREAD, 4f); val i = n.coerceAtMost(59); val u = m.at(tight[i + 1]) - m.at(tight[i]); if (k < 1f) plane(m.at(tight[n.coerceAtMost(60)]), kotlin.math.atan2(-u.y.toDouble(), u.x.toDouble()) / RAD) else { val d = m.at(tight[3]); val v = m.at(tight[4]) - d; plane(d, kotlin.math.atan2(-v.y.toDouble(), v.x.toDouble()) / RAD, 0.9f) } }
            pin(m.at(a)); pin(m.at(b)); plate(set, "Delhi", m.at(a) + Offset(4.dp.toPx(), 19.dp.toPx()), 15f); plate(set, "San Francisco", m.at(b) + Offset(-14.dp.toPx(), 19.dp.toPx()), 15f); if (step == 2 && fly.value >= 1f) { plate(set, km(short), m.at(tight[30]) + Offset(0f, 20.dp.toPx()), 16f, THREAD); plate(set, km(long), m.at(mine[30]) + Offset(0f, 18.dp.toPx()), 16f, DRAFT) } } } } } }

// ---------------------------------------------------------------- depth 2: two cities on one row, and a wheel held straight

/** Pulls that do not seem to be looking at the length: then the line under the question says where to look. */
private val ASTRAY = listOf(org.navgurukul.geometry.core.learn.Drag.WANDERING, org.navgurukul.geometry.core.learn.Drag.STUCK)

@Composable private fun SameRow(stage: Stage) { val a = Earth.MADRID.at; val b = Earth.BEIJING.at; val lon = (Earth.MADRID.lon + Earth.BEIJING.lon) / 2; val short = remember { Earth.long(Earth.straight(a, b)) }; var high by remember { mutableDoubleStateOf(40.0) }; var step by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val orb = remember { Orb(1, Skins.sea) }; val set = rememberGeo(); val route = remember(high) { Earth.by(a, Earth.spot(high, lon), b) }; val long = Earth.long(route); val along = remember { Earth.long(Earth.by(a, Earth.spot(40.0, lon), b)) }; var best by remember { mutableDoubleStateOf(1e9) }; val top = remember { Earth.lat(Earth.straight(a, b)[30]) }; var grab by remember { mutableDoubleStateOf(0.0) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var lost by remember { mutableStateOf(false) }
    if (step == 2) { Question(stage, remember { Make.of(stage.rng, Make.ROW, stage.world, stage.level(), Bug.ROW) }) { stage.done(Keepsake("Every row of a globe but the middle one bends. Hold the wheel straight, and you leave it.", "", "Madrid to Beijing: ${km(along)} along the 40° row, ${km(short)} straight.")) }; return }
    if (step == 1) { Wheel(stage) { step = 2 }; return }
    fun to(h: Double) { val was = high; high = h.coerceIn(20.0, 84.0); if (abs(high - top) < 1.2) high = top; if (high != was) { val n = Earth.long(Earth.by(a, Earth.spot(high, lon), b)); if (n < best) best = n }; if (high == top && was != top) { buzz(); sound.good() } }; val hit = high == top; val drawn = remember(high) { Earth.by(a, Earth.spot(high, lon), b, 60) }
    Place(Airs.sea, if (hit) "'${km(short)}': shorter, by the far 'north'. That way is the straight one." else if (best > 1e8) "Madrid to Beijing along the row: '${km(along)}'. Is any way shorter?" else "Now '${km(long)}'. Can it be shorter still?", if (hit) "" else if (lost) "Pull it on, and watch the length beside it." else "Pull the middle of the thread up or down.", high = 86, pad = { if (hit) Go("Why is the row longer?") { step = 1 } else Keys { Cap("Further north") { to(if (high < top && high + 5 > top) top else high + 5) }; Cap("Further south") { to(if (high > top && high - 5 < top) top else high - 5) } } }) {
        Globe(orb, "globe", "A globe with a thread from Madrid to Beijing, ${km(long)} long", 138, step = hit, onDown = { o -> grab = o.y.toDouble() - orb.at(Earth.spot(high, lon)).y; trail.clear(); !hit }, onUp = { _, _ -> lost = !hit && stage.hand(trail, orb.r * 2.3).most in ASTRAY }, onMove = { o, _ -> trail += Triple(System.currentTimeMillis(), o.x, o.y); val y = o.y - grab; var h = 20.0; var d = 1e9; for (i in 0..128) { val t = 20 + i * 0.5; val e = abs(orb.at(Earth.spot(t, lon)).y - y); if (e < d) { d = e; h = t } }; to(h) }) { o -> o.aim = Earth.over(38.0, lon); earth(o); with(o) { row(V3.Y, 40.0, DRAFT, 2.5f, behind = 0f) }; way(o.seen(drawn), THREAD, 4f); for (v in listOf(a, b)) pin(o.at(v)); plate(set, "Madrid", o.at(a) + Offset(0f, 20.dp.toPx()), 15f); plate(set, "Beijing", o.at(b) + Offset(0f, 20.dp.toPx()), 15f)
            val m = o.at(Earth.spot(high, lon)); if (!hit) { drawCircle(CREAM, 11.dp.toPx(), m); drawCircle(THREAD, 8.dp.toPx(), m) }; plate(set, km(long), m + Offset(0f, if (high > 40) -24.dp.toPx() else 26.dp.toPx())) } } }

/** Two cars on one row: one holds the wheel straight, one steers to stay. [row]: how far up. */
@Composable internal fun Wheel(stage: Stage, row: Int = 60, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; var steer by remember { mutableStateOf(false) }; var on by remember { mutableDoubleStateOf(0.0) }; var auto by remember { mutableStateOf(false) }; var was by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val turn = remember { stage.rng.nextDouble(360.0) }; val pal = remember { stage.scene() }; val who = pal.who; val over = on >= 100.0; val lat = if (steer) row.toDouble() else Ball.height(row.toDouble(), Ball.deg(on))
    fun go(by: Double) { if (over) return; on = (on + by).coerceIn(0.0, 100.0); if (on > 97) { on = 100.0; auto = false; buzz(); sound.pop() } }; rememberFrames(auto) { dt -> if (auto) go(if (stage.still) 200.0 else dt * 45.0) }
    Place(Airs.night, if (over) if (steer) "On the row at last, but only by steering 'left' all the way. A row 'bends'." else "With the wheel 'straight' she left the row at once." else if (steer) "Now keep her 'on' the row, $row° up. See the wheel?" else "$who holds the wheel 'straight'. Does she stay on her row, $row° up?", if (over) if (steer) "" else "She is on the middle road now." else "Pull the ground back under her.", high = 128, back = { stars() }, boy = !pal.girl, pad = {
        Keys { Note("${num(lat, 0)}° up"); Note(if (steer) "wheel to the left" else "wheel straight", on = steer) }; if (!over) Keys { Cap("Forward 10") { go(10.0) }; Cap("Forward 100") { auto = true } } else if (!steer) Go("Now stay on the row") { was = true; steer = true; on = 0.0 } else Go("Go on") { leave() } }) {
        Globe(orb, "moon", "A moon with rows. The rover is ${num(lat, 0)} degrees up.", 132, step = steer to over, onDown = { !over }, onMove = { _, by -> go(Ball.metres((-by.x) / orb.r / RAD)) }) { o -> val up = V3.Y; val start = Ball.on(V3.X * cosd(turn) + V3.Z * sind(turn), up, row.toDouble()); val head = (up cross start).unit; val d = Ball.deg(on); val lon = if (steer) d / cosd(row.toDouble()) else 0.0; val foot = V3(start.x, 0.0, start.z).unit; val spun = foot * cosd(lon) + (up cross foot) * sind(lon)
            val at = if (steer) Ball.on(spun, up, row.toDouble()) else Ball.on(start, head, d); val face = if (steer) up cross spun else head * cosd(d) - start * sind(d); val flat = V3(at.x, 0.0, at.z).unit; val f = Ball.on(flat, up, 22.0); o.aim = Aim((up cross flat).unit, (f cross (up cross flat).unit), f)
            with(o) { ball(); for (h in -60..75 step 15) row(up, h.toDouble(), INK.copy(alpha = 0.25f), 1.2f, behind = 0f); row(up, 0.0, Color.White, 3f, behind = 0f); row(up, row.toDouble(), PAINT2, 3.5f, behind = 0f); if (was) { road(start, head, if (steer) 90.0 else d, PAINT.copy(alpha = if (steer) 0.4f else 1f), 4f) } else road(start, head, d, PAINT, 5f, wet = true); if (steer) row(up, row.toDouble(), PAINT, 5f, behind = 0f, from = 0.0, by = lon, start = foot)
                rover(at, face.unit, PAINT, 0.9f) }; wheel(Offset(size.width - 44.dp.toPx(), size.height - 40.dp.toPx()), if (steer) -38f else 0f) } } }
private fun DrawScope.wheel(o: Offset, turn: Float) = rotate(turn, o) { val s = 1.dp.toPx(); drawCircle(INK, 31 * s, o); drawCircle(CREAM, 26 * s, o, style = Stroke(6 * s)); drawLine(CREAM, o - Offset(24 * s, 0f), o + Offset(24 * s, 0f), 5 * s); drawLine(CREAM, o, o + Offset(0f, 24 * s), 5 * s); drawCircle(CREAM, 7 * s, o); drawCircle(PAINT, 4 * s, o - Offset(0f, 26 * s)) }
