package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// One Order, Two Rovers: one radio order for a rover in a city and a rover on a small moon. It has to bring both to their crates.

private enum class Radio { SET, RUN, MISS, WON, QUIET, HIDE, ELLA, TOLD }
internal const val SENDS = 3
/** What the first send of a board says about the learner: did the order do on the moon what it does in the city? */
internal fun evidence(b: Board): Q { val n = b.answer.size; val two = b.city != null && b.moon != null; return Q(Make.WALK, (0.15 + 0.1 * (n - 1) + 0.15).coerceIn(0.0, 1.0), if (two) "both" else "moon", if (two) mapOf(Bug.FLAT to "city only") else emptyMap(), Task.Walk(Ground.MOON, b.answer), 2, (1 / Math.pow(3.0, n.toDouble()) * Orders.serving(n, b.city, b.moon).size).coerceIn(0.0, 0.4)) }
internal fun outcome(b: Board, o: List<Tile>): String { val (c, m) = b.hits(o); return if (b.city == null) if (m) "moon" else "neither" else if (c && m) "both" else if (c) "city only" else if (m) "moon only" else "neither" }
internal fun List<Tile>.words() = joinToString(", ") { it.word }

@Composable internal fun OneOrder(stage: Stage) { var level by remember { mutableIntStateOf(Boards.level(stage.level())) }; var board by remember { stage.asked(); mutableStateOf(if (level == Boards.TOP) Board(0, null, null) else Boards.of(stage.rng, level)) }; var phase by remember { mutableStateOf(if (level == Boards.TOP) Radio.HIDE else Radio.SET) }; var order by remember { mutableStateOf(listOf<Tile>()) }; var sent by remember { mutableStateOf(listOf<Tile>()) }; var sends by remember { mutableIntStateOf(0) }; var trip by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf<Keepsake?>(null) }
    var hideCity by remember { mutableStateOf<P?>(null) }; var hidePost by remember { mutableStateOf<Post?>(null) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val orb = remember { Orb(stage.rng.nextInt(), Skins.glass) }; val run = rememberRun(if (trip == 0) null else trip, stage.still, 700 * sent.size.coerceAtLeast(1) + 300); val moving = phase == Radio.RUN || phase == Radio.QUIET || phase == Radio.ELLA; val there = trip > 0 && run.value >= 1f; val room = if (board.blank) 6 else board.slots
    fun start(o: List<Tile>) { sent = o; trip++ }
    fun next(up: Boolean) { if (up && level < Boards.TOP) level++; order = emptyList(); sent = emptyList(); sends = 0; trip = 0; if (level == Boards.TOP) { board = Board(0, null, null); hideCity = null; hidePost = null; phase = Radio.HIDE } else { board = Boards.of(stage.rng, level, board); phase = Radio.SET; stage.asked() } }
    fun send() { sends++; if (sends == 1) { val q = evidence(board); val said = outcome(board, order); stage.answered(q, said, said == q.answer, guess = q.luck, stage = 2) }; phase = Radio.RUN; start(order) }
    val (c, m) = if (sent.isEmpty()) false to false else board.hits(sent); val short = board.blank && c && m && sent.size > board.slots
    LaunchedEffect(there, trip) { if (there) when (phase) { Radio.RUN -> if (c && m && !short) { phase = Radio.WON; sound.good(); kept = if (board.city == null) Keepsake(BALL, "", "${sent.words()} brought the moon rover to ${board.moon!!.name}.") else Keepsake("One order, two grounds: where it ends depends on the ground and not on the order alone.", "", "${sent.words()} ended ${across(board.city!!)} in the city, and at ${board.moon!!.name} on the moon.") } else if (sends >= SENDS) { phase = Radio.QUIET; sound.thud(); start(board.answer) } else { phase = Radio.MISS; sound.thud() }
        Radio.ELLA -> { phase = Radio.TOLD; sound.good(); kept = Keepsake("One order, two grounds: where it ends depends on the ground and not on the order alone.", "", "I hid two crates, and Ella served both with ${sent.words()}.") }; else -> {} } }
    val hiding = phase == Radio.HIDE; /* Two crates at the start need no order at all. */ val idle = hideCity == P.O && hidePost == Post.HOME; val both = if (board.city == null) "the rover to its crate" else "'both' rovers to their crates"; val stuck = phase == Radio.TOLD && sent.isEmpty()
    Place(Airs.radio, when (phase) { Radio.SET -> if (board.blank) "Load the 'smallest' order that brings both rovers to their crates." else if (board.city == null) if (board.moon == Post.HOME) "Load ${board.slots} moves that bring the rover 'back' to where it starts." else "Load ${board.slots} moves that bring the rover to its crate." else "Bring 'both' rovers to their crates with one order."; Radio.RUN -> "Sent. Each rover takes it on its own ground."; Radio.MISS -> if (short) "Both are served! But a 'shorter' order can do it too." else miss(board, sent, c, m)
        Radio.WON -> if (board.city == null) (if (board.moon == Post.HOME) "'Home' again" else "On its crate") + ", after ${sent.size} walks of 100 m!" else "'Both' are on their crates, with one order."; Radio.QUIET -> if (there) "Quiet now. This would have done it: '${board.answer.words()}'." else "The radio goes quiet. Watch the order that works."; Radio.HIDE -> "Hide two crates for 'Ella': one in the city, one on the moon."; Radio.ELLA -> "Ella's order, with ${sent.size} moves."; Radio.TOLD -> if (stuck) "Ella tried every order up to 'seven' moves. None serves both!" else "Ella needs '${sent.size}' moves: ${sent.words()}. No fewer will do." },
        when (phase) { Radio.SET -> if (board.city == null) "Each move is 100 m. It starts facing 'up'." else "Each move is 100 m. Both start facing 'up'."; Radio.MISS -> "The trails stay. ${SENDS - sends} ${if (SENDS - sends == 1) "send" else "sends"} left."; Radio.HIDE -> if (hideCity == null || hidePost == null) "Tap a place on each ground." else if (idle) "Both rovers stand there already. Move one crate." else "Can she serve both with 'one' order?"; else -> "" }, high = 188, pad = {
            if (hiding) Go("Hand it to Ella", hideCity != null && hidePost != null && !idle) { board = Board(0, hideCity, hidePost); val o = Orders.shortest(hideCity, hidePost); if (o == null) { sent = emptyList(); phase = Radio.TOLD; kept = Keepsake("One order, two grounds: where it ends depends on the ground and not on the order alone.", "", "I hid two crates that no order of seven moves can serve.") } else { board = Board(o.size, hideCity, hidePost); phase = Radio.ELLA; start(o) } }
            else if (phase == Radio.WON || phase == Radio.TOLD || phase == Radio.QUIET) Keys { Cap("Stop here", enabled = phase != Radio.QUIET || there) { stage.done(kept ?: lost(board)) }; Go("Another order", phase != Radio.QUIET || there) { next(phase != Radio.QUIET) } }
            else { val live = !moving; Slots(if (moving) sent else order, room, live) { i -> order = order.filterIndexed { k, _ -> k != i }; if (phase == Radio.MISS) phase = Radio.SET }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) { for (t in Tile.entries) Cap("", says = t.says, sign = t, enabled = live && order.size < room, modifier = Modifier.weight(1f)) { order = order + t; buzz(); if (phase == Radio.MISS) phase = Radio.SET } }
                Go("Send", live && order.isNotEmpty() && (board.blank || order.size == room) && !(phase == Radio.MISS && order == sent)) { send() } } }) {
        val tall = maxHeight > 400.dp; val on = if (trip == 0) 0f else (run.value * (sent.size * 700f + 300) / 700f).coerceAtMost(sent.size.toFloat())
        @Composable fun one(m: Modifier) = City(m, if (hiding) hideCity else board.city, sent, on, phase, hiding) { if (it != hideCity) { hideCity = it; sound.pop() } }
        @Composable fun two(m: Modifier) = Glass(m, orb, if (hiding) hidePost else board.moon, sent, on, phase, hiding) { hidePost = it; sound.pop() }
        if (board.city == null && !hiding) Box(Modifier.fillMaxSize().padding(horizontal = 12.dp)) { two(Modifier.fillMaxSize()) } else if (tall) Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) { one(Modifier.fillMaxWidth().weight(1f)); two(Modifier.fillMaxWidth().weight(1.1f)) } else Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) { one(Modifier.weight(1f)); two(Modifier.weight(1f)) } } }

private const val BALL = "A ball has no edge: straight on and square turns can bring a rover to every side of it."
/** What is worth keeping after a board that was not won. */
internal fun lost(b: Board) = if (b.city == null) Keepsake(BALL, "", "On the moon, ${b.answer.words()} would have ${if (b.moon == Post.HOME) "brought the rover home" else "reached the crate at ${b.moon!!.name}"}.") else Keepsake("The same order ends in different places on different grounds.", "", "${b.answer.words()} would have served both crates.")
internal fun across(p: P): String { val x = p.x.roundToInt(); val y = p.y.roundToInt(); val a = if (x == 0) null else "${abs(x)} to the ${if (x > 0) "right" else "left"}"; val b = if (y == 0) null else "${abs(y)} ${if (y > 0) "up" else "down"}"; return listOfNotNull(a, b).joinToString(" and ").ifEmpty { "at the start" } }
private fun miss(b: Board, o: List<Tile>, c: Boolean, m: Boolean): String { val near = (Ball.gap(Orders.moon(o).last().at, b.moon!!.at) * 100 / 90).roundToInt(); val far = b.city?.let { (Town.far(Orders.city(o).last(), it) * 100).roundToInt() }; return if (far == null) "The ${if (b.moon == Post.HOME) "start" else "crate"} is '$near m' away over the moon." else if (c) "The city is served. On the 'moon' the crate is $near m away." else if (m) "The moon is served. In the 'city' the crate is $far m away." else "City: '$far m' to go. Moon: '$near m' to go." }

/** The battery: a slot for each move. A loaded one is taken out by a tap. */
@Composable private fun Slots(o: List<Tile>, room: Int, live: Boolean, onOut: (Int) -> Unit) { val a = LocalAir.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) { for (i in 0 until room) { val t = o.getOrNull(i); if (t != null && live) Cap("", says = "Slot ${i + 1}: ${t.says}. Tap to take it out", sign = t, on = true, modifier = Modifier.size(50.dp, 52.dp)) { onOut(i) }
        else Box(Modifier.size(50.dp, 52.dp).drawBehind { drawRoundRect(if (t == null) Color(0x55000000) else a.on.copy(alpha = 0.85f), Offset.Zero, size, CornerRadius(13.dp.toPx())); drawRoundRect(a.ink.copy(alpha = 0.4f), Offset.Zero, size, CornerRadius(13.dp.toPx()), style = Stroke(1.5.dp.toPx())); if (t == null) drawCircle(a.ink.copy(alpha = 0.35f), 3.dp.toPx(), center) }.semantics { contentDescription = "Slot ${i + 1}" + if (t == null) ", empty" else ": ${t.says}" }, Alignment.Center) { if (t != null) Turn(t, a.capInk) } } } }

internal fun DrawScope.crate(o: Offset, color: Color, k: Float = 1f, ghost: Boolean = false) { val s = k.dp.toPx(); val a = if (ghost) 0.5f else 1f; val t = o - Offset(12 * s, 12 * s); val z = Size(24 * s, 24 * s); val r = CornerRadius(4 * s); drawRoundRect(INK.copy(alpha = a), t - Offset(2 * s, 2 * s), Size(28 * s, 28 * s), r); drawRoundRect(color.copy(alpha = a), t, z, r); drawLine(INK.copy(alpha = 0.5f * a), t + Offset(3 * s, 3 * s), t + Offset(21 * s, 21 * s), 2.5f * s, StrokeCap.Round); drawLine(INK.copy(alpha = 0.5f * a), t + Offset(21 * s, 3 * s), t + Offset(3 * s, 21 * s), 2.5f * s, StrokeCap.Round); drawRoundRect(INK.copy(alpha = 0.6f * a), t + Offset(1 * s, 1 * s), Size(22 * s, 22 * s), r, style = Stroke(2 * s)) }
/** Turns a rover while it drives: how it faces after [on] moves. */
private fun facing(o: List<Tile>, on: Float): Double { var h = 90.0; for (i in o.indices) { if (i > on || i.toFloat() == on && on > 0) break; val t = when (o[i]) { Tile.ON -> 0.0; Tile.RIGHT -> -90.0; Tile.LEFT -> 90.0 }; h += t * part(on - i, 0f, 0.25f) }; return h }

@Composable private fun City(modifier: Modifier, crate: P?, o: List<Tile>, on: Float, phase: Radio, hiding: Boolean, onHide: (P) -> Unit) = BoxWithConstraints(modifier.clip(RoundedCornerShape(16.dp))) { val ps = remember(o) { Orders.city(o) }; val set = rememberGeo(); val all = if (hiding) listOf(P(-3, -3), P(3, 3)) else listOf(P.O) + listOfNotNull(crate) + ps; val x0 = all.minOf { it.x }; val x1 = all.maxOf { it.x }; val y0 = all.minOf { it.y }; val y1 = all.maxOf { it.y }; val mid = P((x0 + x1) / 2, (y0 + y1) / 2); val plot = rememberStreets(max((x1 - x0) / 2 + 0.75, 1.6), max((y1 - y0) / 2 + 0.75, 1.4), mid)
    /** The crossings are close together, so the crate goes with the finger until it lifts. */
    fun hide(a: Offset) { val p = whole(plot.back(a)); if (abs(p.x) <= 3 && abs(p.y) <= 3) onHide(P(p.x + 0.0, p.y + 0.0)) }
    Canvas(Modifier.fillMaxSize()) { blocks(plot, 0.0) }
    Canvas(Modifier.fillMaxSize().testTag("city").semantics { contentDescription = "The city. " + (if (crate != null) "The crate is ${across(crate)} from the start. " else "") + if (on > 0 && on >= o.size) "The rover is ${across(ps.last())}." else "The rover is at the start, facing up." }.finger({ a -> if (hiding) hide(a); hiding }, { a, _ -> hide(a) })) { val i = on.toInt().coerceAtMost((o.size - 1).coerceAtLeast(0)); val f = part(on - i, 0.2f, 1f); val at = if (o.isEmpty()) P.O else ps[i] + (ps[i + 1] - ps[i]) * f.toDouble(); val k = (plot.scale / 46.dp.toPx()).coerceIn(0.55f, 0.95f)
        if (on > 0) walk(plot, ps.take(i + 1) + at, PAINT, 4.5f) { it }; drawCircle(Color.White, 6.dp.toPx(), plot.at(P.O)); drawCircle(PAINT, 4.dp.toPx(), plot.at(P.O)); if (crate != null) crate(plot.at(crate), GOLD, k); val hit = crate != null && at.near(crate); rover(plot.at(at) + if (hit) Offset(0f, 0f) else Offset.Zero, facing(o, on), PAINT, k) }
    if (hiding) for (x in -3..3) for (y in -3..3) QuietSpot("Crossing ${name(P(x, y))}", plot.at(P(x, y)), 34.dp) { onHide(P(x, y)) }; Box(Modifier.align(Alignment.TopStart).padding(6.dp)) { Tag("City") } }

/** The moon of glass, turned a little, so that all six posts can be seen. */
private val SEEN = Aim.HOME.go(-52.0, 24.0)
@Composable private fun Glass(modifier: Modifier, orb: Orb, crate: Post?, o: List<Tile>, on: Float, phase: Radio, hiding: Boolean, onHide: (Post) -> Unit) = BoxWithConstraints(modifier.clip(RoundedCornerShape(16.dp)).drawBehind { drawRect(Color(0xFF041614)); stars(3, 26) }) { val ps = remember(o) { Orders.moon(o) }; val set = rememberGeo(); val reach = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    Globe(orb, "glass", "The moon. " + (if (crate != null) "The crate is at ${crate.name}. " else "") + if (on > 0 && on >= o.size) "The rover is at ${ps.last().name}." else "The rover is at the start, facing the top.", 140, step = hiding, onDown = { hiding }, onUp = { a, tapped -> if (hiding && tapped) Post.ALL.minByOrNull { (orb.at(it.at) - a).getDistance() }?.let { if ((orb.at(it.at) - a).getDistance() < reach) onHide(it) } }, spots = { orb.aim = SEEN; if (hiding) for (p in Post.ALL) QuietSpot("Post at ${p.name}", orb.at(p.at), 44.dp) { onHide(p) } }) { g -> g.aim = SEEN; val i = on.toInt().coerceAtMost((o.size - 1).coerceAtLeast(0)); val f = part(on - i, 0.2f, 1f).toDouble()
        with(g) { for (pole in listOf(org.navgurukul.geometry.core.geo.V3.X, org.navgurukul.geometry.core.geo.V3.Y, org.navgurukul.geometry.core.geo.V3.Z)) row(pole, 0.0, Color(0xFFBDF5E6).copy(alpha = 0.55f), 1.5f, behind = 0.4f); ball(); fun post(p: Post) { val z = near(p.at) > 0; drawCircle(INK, 7.dp.toPx(), at(p.at)); drawCircle(if (z) CREAM else Color(0xFF6FA89B), 5.dp.toPx(), at(p.at)) }; for (p in Post.ALL) post(p); if (crate != null) crate(at(crate.at), GOLD, 0.95f, ghost = near(crate.at) < 0)
            if (o.isNotEmpty() && on > 0) for (k in 0..i) { val a = ps[k].at; val b = ps[k + 1].at; val h = Ball.ahead(a, b)!!; road(a, h, if (k < i) 90.0 else 90 * f, PAINT, 5f, behind = 0.75f) }
            val (at, h) = if (o.isEmpty()) Post.HOME.at to Post.TOP.at else { val a = ps[i].at; val b = ps[i + 1].at; val u = Ball.ahead(a, b)!!; if (on == 0f) a to Post.TOP.at else Ball.on(a, u, 90 * f) to (u * cosd(90 * f) - a * sind(90 * f)) }
            if (near(at) > 0.12) rover(at, h, PAINT, 0.8f) else { drawCircle(PAINT.copy(alpha = 0.75f), 10.dp.toPx(), at(at)); drawCircle(CREAM.copy(alpha = 0.8f), 5.dp.toPx(), at(at)) }; if (crate != null && near(crate.at) < 0 && on < 0.01f) plate(set, "behind", at(crate.at) + Offset(0f, 24.dp.toPx()), 13f) } }
    Box(Modifier.align(Alignment.TopStart).padding(6.dp)) { Tag("Moon") } }
@Composable private fun Tag(text: String) = Box(Modifier.drawBehind { drawRoundRect(INK.copy(alpha = 0.82f), Offset.Zero, size, CornerRadius(8.dp.toPx())) }.padding(horizontal = 9.dp, vertical = 4.dp)) { org.navgurukul.geometry.kit.T(text, org.navgurukul.geometry.kit.display(androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp), CREAM)) }
