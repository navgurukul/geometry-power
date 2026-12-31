package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Parcel from the Train. The train runs dead straight at dusk; a lamp marks the hill clinic. The drone flies along the line of sight, but only as far as the train has run since the mark. Two sides must match, so two corners must: launch at double.

private object Dusk { val paper = Color(0xFF1C2F47); val lit = Color(0xFFFFD873); val dark = Color(0xFF0E1A2B); val mark = Color(0xFF6FD6E8); val launch = Color(0xFFFF8FB4); val same = Color(0xFFD9A8FF); val chalk = Color(0xFFFFF7EA) }
/** Kilometres with two decimals, the same in every language. */
internal fun km(x: Double): String { val n = (x * 100).roundToInt(); return "${n / 100}.${(n % 100).toString().padStart(2, '0')}" }

@Composable
internal fun TrainGame(stage: Stage) { var level by remember { mutableIntStateOf(if (stage.novice > 0.5 && stage.level() < 0.5) 1 else (1 + stage.level() * 5).toInt().coerceIn(2, Rounds.LAST)) }; var no by remember { mutableIntStateOf(0) }
    val on = { level = if (level >= Rounds.LAST) 3 else level + 1; no++; Unit }; val stop = { m: Int, waiting: Boolean -> stage.done(Keep.train(m, waiting)) }
    key(no) { when (level) { 5 -> NotesRound(stage, on, stop); 6 -> TunnelRound(stage, on, stop); else -> TrainRound(stage, level, on, stop) } } }

@Composable
private fun TrainRound(stage: Stage, level: Int, on: () -> Unit, stop: (Int, Boolean) -> Unit) { val r = remember { Rounds.make(stage.rng, level) }; var m by remember { mutableIntStateOf(r.mark ?: r.first) }; var s by remember { mutableIntStateOf(if (r.mark != null) r.mark + 7 else r.last) }; var hand by remember { mutableIntStateOf(1) }; var moved by remember { mutableIntStateOf(if (r.mark != null) 1 else 0) }; var trip by remember { mutableStateOf<Trip?>(null) }; var tries by remember { mutableIntStateOf(0) }
    val run = rememberRun(trip, stage.still || trip == null, 3600); val sounds = LocalSounds.current; val buzz = rememberBuzz(); LaunchedEffect(Unit) { stage.asked() }; val now = trip; val over by remember { derivedStateOf { trip != null && run.value >= 1f } }
    LaunchedEffect(over) { if (over) if (now!!.hit) sounds.good() else sounds.thud() }
    fun set(which: Int, to: Int) { if (which == 0 && r.mark != null) return; val v = to.coerceIn(8, if (r.waiting) 140 else 88); if (v == (if (which == 0) m else s)) return; if (which == 0) m = v else s = v; hand = which; moved = moved or (1 shl which); if (v % 5 == 0) buzz() }
    fun leave() { val t = r.trip(m, s); if (tries++ == 0) { val q = MarkLaunch(m, r.waiting); stage.answered(q, "$s", t.hit || r.waiting && nearest(m, s), stage = q.stage, turned = 0.0) }; trip = t; sounds.note(196.0, 300, 0.2f) }
    val dark = listOf(m, s).firstOrNull { !r.seen(it) }; val ready = moved == 3 && dark == null && s > m
    val say = when { now != null && !over -> "The train runs from '$m°' to '$s°'. The drone can fly just as far."
        now != null && now.hit -> "By the lamp: ${km(now.run)} km run, ${km(now.need)} km flown. '${now.here}°' and '${now.lamp}°' match."
        now != null -> "It lands ${off(now.over)} the lamp. The corners are '${now.here}°' and '${now.lamp}°'."
        moved == 3 && dark != null -> "At $dark° the train is in a tunnel. No lamp can be seen there."; moved == 3 && s <= m -> "The angle grows as you ride. The ${if (r.waiting) "radio call" else "launch"} comes 'after' the mark."
        level == 1 -> "The drone flies as far as the train runs on. Launch it for the 'lamp'."; r.waiting -> "The drone waits at your 'mark'. It flies as far as the train runs on."; else -> "The drone flies as far as the train runs from 'mark' to 'launch'." }
    val more = if (now != null || moved == 3 && (dark != null || s <= m)) "" else if (level == 1) "The mark is at $m°." else if (r.waiting) "Set both: it runs on until you radio." else "Set both, where the lamp can be seen."
    Fair(say, more, room = true, light = true, ground = { Evening() }, pad = { if (over) Tickets { if (now!!.hit) { Ticket("Stop here") { stop(m, r.waiting) }; Go("Next train", onClick = on) } else { Ticket("Stop here") { stop(m, r.waiting) }; Go("Change the plan") { trip = null } } }
        else if (now == null) { Tickets(5.dp) { if (r.mark == null) Ticket("Mark $m°", on = hand == 0) { hand = 0 }; Ticket("${if (r.waiting) "Radio" else "Launch"} $s°", on = hand == 1) { hand = 1 }; Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { Ticket("−", says = "One degree less", wide = 50.dp) { set(hand, (if (hand == 0) m else s) - 1) }; Ticket("+", says = "One degree more", wide = 50.dp) { set(hand, (if (hand == 0) m else s) + 1) } } }; Go("Let it run", ready) { leave() } } }) {
        if (now != null) { val names = rememberNames(); Canvas(Modifier.fillMaxSize().clipToBounds().testTag("map").semantics { contentDescription = "Seen from above: the track, the mark, the launch and the lamp." }) { ride(r.line, now.m, now.s, r.waiting, run.value, names) { d -> !r.seen(d) && d in r.first..r.last } } }
        else Dial(r.clear, listOfNotNull(if (r.mark == null) Hand(m, 0, "Mark") else null, Hand(s, 1, if (r.waiting) "Radio" else "Launch")), fixed = r.mark, wide = r.waiting, hand = hand, grab = { hand = it }, set = ::set) } }

/** How far beside the lamp it came down, in words. */
private fun off(over: Double) = km(abs(over)).let { if (it == "0.00") "a few steps from" else "$it km ${if (over > 0) "past" else "short of"}" }
/** What the rider sees at the mark: the lamp at [m] degrees from the track ahead. */
internal fun DrawScope.riderView(m: Int, waiting: Boolean, geo: GeoSetter) { val u = density; val f = Face(size.width, size.height, waiting, u); face(f, listOf(8..if (waiting) 140 else 88), u, geo); handOf(f, m, 0, false, u, geo); lamp(f.at(m.toDouble(), 1f), u * 1.2f, true) }
/** With an odd mark the waiting drone would want half a degree: the whole degree on either side of it is the right thought, though the drone lands a little off. */
internal fun nearest(m: Int, s: Int) = m % 2 == 1 && abs(2 * s - 180 - m) == 1
/** A hand of the dial. */
private class Hand(val deg: Int, val id: Int, val name: String)
/** The dial of a [w] × [h] screen: you sit on the train at its middle, the track ahead runs up, and angles open to the right. [wide]: it goes past 90°. */
internal class Face(val w: Float, val h: Float, val wide: Boolean, val u: Float) { val r = if (wide) min(w - 92 * u, (h - 56 * u) / 1.83f) else min(w - 92 * u, (h - 40 * u) / 1.12f); val c = Offset((w - r) / 2 - 12 * u, if (wide) 26 * u + r else 26 * u + r + (h - 40 * u - r * 1.12f) / 2)
    fun at(deg: Double, far: Float) = c + Offset(sin(deg * PI / 180).toFloat(), -cos(deg * PI / 180).toFloat()) * (r * far)
    fun deg(p: Offset) = atan2((p.x - c.x).toDouble(), (c.y - p.y).toDouble()) * 180 / PI }

@Composable
private fun BoxWithConstraintsScope.Dial(clear: List<IntRange>, hands: List<Hand>, fixed: Int?, wide: Boolean, hand: Int, grab: (Int) -> Unit, set: (Int, Int) -> Unit) { val d = LocalDensity.current.density; val f = Face(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), wide, d); val geo = rememberGeo(); val held = remember { doubleArrayOf(-1.0, 0.0) }
    Canvas(Modifier.fillMaxSize().testTag("dial").semantics { contentDescription = "A dial of angles between the track ahead and the lamp. The lamp can be seen from " + clear.joinToString(", ") { "${it.first} to ${it.last}" } + " degrees." }.finger(
        onDown = { p -> val a = f.deg(p); if ((p - f.c).getDistance() < f.r * 0.12f) return@finger false; val h = hands.minBy { abs(it.deg - a) + if ((p - f.at(it.deg.toDouble(), beadAt(it.id))).getDistance() < 30 * d) -30.0 else 0.0 }; held[0] = h.id.toDouble(); held[1] = h.deg - a; grab(h.id); true },
        onMove = { p, _ -> set(held[0].toInt(), (f.deg(p) + held[1]).roundToInt()) },
        onUp = { p, tapped -> if (tapped) { val h = hands.first { it.id == held[0].toInt() }; if (!near(p, f.at(h.deg.toDouble(), beadAt(h.id)), 26 * d)) set(h.id, f.deg(p).roundToInt()) } })) { val u = density; face(f, clear, u, geo)
        if (fixed != null) handOf(f, fixed, 0, false, u, geo); for (h in hands.sortedBy { it.id == hand }) handOf(f, h.deg, h.id, h.id == hand, u, geo) }
    for (h in hands) QuietSpot("${h.name} at ${h.deg} degrees", f.at(h.deg.toDouble(), beadAt(h.id))) { grab(h.id) } }
private fun beadAt(id: Int) = if (id == 0) 0.58f else 0.86f

private fun DrawScope.face(f: Face, clear: List<IntRange>, u: Float, geo: GeoSetter) { val from = 0; val to = if (f.wide) 145 else 90; val box = Size(f.r * 2, f.r * 2); val top = f.c - Offset(f.r, f.r)
    track(f.c.x, size.height, 0f, u, dark = true); drawArc(Color(0xFF2B4A63), from - 90f, (to - from).toFloat(), true, top, box); drawArc(Dusk.dark, from - 90f, (to - from).toFloat(), true, top, box, alpha = 0.55f)
    // Dark stone where a tunnel hides the lamp; light where it can be seen.
    for (i in 0..to / 6) { val a = i * 6.0; drawLine(Color(0x22FFFFFF), f.at(a, 0.2f), f.at(a, 1f), 1f * u) }; for (k in listOf(0.4f, 0.6f, 0.8f)) drawArc(Color(0x22FFFFFF), from - 90f, (to - from).toFloat(), false, f.c - Offset(f.r * k, f.r * k), Size(f.r * 2 * k, f.r * 2 * k), style = Stroke(1f * u))
    for (w in clear) { val p = Path().apply { moveTo(f.c.x, f.c.y); arcTo(androidx.compose.ui.geometry.Rect(top, box), w.first - 0.5f - 90f, w.last - w.first + 1f, false); close() }; drawPath(p, androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x44FFD873), Color(0xE6FFD873)), f.c, f.r)); drawPath(p, Color(0xFFFFEBB0), style = Stroke(1.2f * u)) }
    drawArc(Dusk.chalk, from - 90f, (to - from).toFloat(), false, top, box, style = Stroke(2.4f * u)); for (a in from..to) { val big = a % 10 == 0; if (a % 5 == 0 || f.r > 260 * u) drawLine(Dusk.chalk.copy(alpha = if (big) 1f else 0.6f), f.at(a.toDouble(), 1f), f.at(a.toDouble(), if (big) 1.045f else 1.025f), (if (big) 2f else 1.2f) * u); if (big && a in 1 until to) tag(geo, "$a", f.at(a.toDouble(), 1.045f + 13 * u / f.r), u, Dusk.chalk, Color.Transparent, 13f) }
    train(f.c - Offset(0f, 12 * u), u) }
private fun DrawScope.handOf(f: Face, deg: Int, id: Int, on: Boolean, u: Float, geo: GeoSetter) { val col = if (id == 0) Dusk.mark else Dusk.launch; val e = f.at(deg.toDouble(), 1f); val b = f.at(deg.toDouble(), beadAt(id)); drawLine(Dusk.dark, f.c, e, 5.4f * u, StrokeCap.Round); drawLine(col, f.c, e, 3 * u, StrokeCap.Round, if (id == 0) dash(9 * u, 6 * u) else null); if (on) drawCircle(col.copy(alpha = 0.35f), 24 * u, b); drawCircle(Dusk.dark, 17 * u, b); drawCircle(col, 15 * u, b); if (id == 0) flag(b, u) else drone(b, u, Dusk.dark)
    tag(geo, "$deg°", f.at(deg.toDouble(), 1f) + Offset(0f, if (id == 0) 0f else 0f) + (e - f.c).unit() * (-(f.r * (1 - beadAt(id))) - 34 * u), u, Dusk.dark, col, 15f) }
private fun DrawScope.flag(c: Offset, u: Float) { drawLine(Dusk.dark, c + Offset(-4 * u, 8 * u), c + Offset(-4 * u, -8 * u), 2.2f * u, StrokeCap.Round); drawPath(pathOf(listOf(c + Offset(-4 * u, -8 * u), c + Offset(8 * u, -4 * u), c + Offset(-4 * u, 0f))), Dusk.dark) }
private fun DrawScope.drone(c: Offset, u: Float, col: Color, spin: Float = 0f) { for (x in listOf(-1f, 1f)) for (y in listOf(-1f, 1f)) { drawLine(col, c, c + Offset(7 * x * u, 5.5f * y * u), 2 * u); drawCircle(col, 4 * u, c + Offset(7 * x * u, 5.5f * y * u), style = Stroke(1.6f * u)); if (spin != 0f) drawLine(col, c + Offset(7 * x * u, 5.5f * y * u) - ray(spin.toDouble()) * (4 * u), c + Offset(7 * x * u, 5.5f * y * u) + ray(spin.toDouble()) * (4 * u), 1.4f * u) }; drawCircle(col, 3.4f * u, c) }

/** The ride from above, true to scale. To [t] = 0.5 the train runs from the mark to the launch; then that stretch of track swings onto the line of sight, and the drone flies along it. */
internal fun DrawScope.ride(line: Line, m: Int, s: Int, waiting: Boolean, t: Float, names: Names, dark: (Int) -> Boolean) { val u = density; val a = P(0.0, line.place(m.toDouble())); val b = P(0.0, line.place(s.toDouble())); val lamp = P(line.off, 0.0); val run = b.y - a.y; val hub = if (waiting) a else b; val tip = hub + (lamp - hub).unit * run; val low = a - P(0.0, run * 0.14); val hit = same(run, hub far lamp)
    val plot = Plot.fit(listOf(low, b, lamp, tip, P(-line.off * 0.06, a.y)), size, min(44 * u, size.minDimension * 0.15f)); val oa = plot.at(a); val ob = plot.at(b); val ol = plot.at(lamp); val oh = plot.at(hub)
    track(oa.x, size.height, 0f, u, dark = true); plot.ink.line(Offset(oa.x, size.height), Offset(oa.x, 0f), 11 * u)
    // Tunnels lie over the track where the lamp cannot be seen.
    var d = m; while (d <= s) { if (dark(d)) { val f = d; while (d <= s && dark(d)) d++; val y0 = plot.at(P(0.0, line.place(f - 0.5))).y; val y1 = plot.at(P(0.0, line.place(d - 0.5))).y; drawRoundRect(Color(0xFF7F8B95), Offset(oa.x - 15 * u, y1), Size(30 * u, y0 - y1), CornerRadius(5 * u)); var y = y1 + 6 * u; while (y < y0) { drawLine(Color(0x55202A35), Offset(oa.x - 15 * u, y), Offset(oa.x + 15 * u, y), 1.4f * u); y += 9 * u } } else d++ }
    val go = (t / 0.5f).coerceIn(0f, 1f); val at = mix(plot.at(low), ob, go); val past = t > 0.5f; val turn = part(t, 0.52f, 0.76f); val v = (if (waiting) ob else oa) - oh; val by = turnBetween(v, ol - oh) * turn * PI / 180; val end = oh + Offset((v.x * cos(by) - v.y * sin(by)).toFloat(), (v.x * sin(by) + v.y * cos(by)).toFloat())
    drawLine(Dusk.lit.copy(alpha = 0.55f), oa, ol, 1.8f * u, pathEffect = dash(7 * u, 6 * u)); if (past) drawLine(Dusk.lit.copy(alpha = 0.55f), ob, ol, 1.8f * u, pathEffect = dash(7 * u, 6 * u)) else if (at.y < oa.y) drawLine(Dusk.lit, at, ol, 2 * u)
    if (at.y < oa.y) { drawLine(Dusk.dark, if (past) oh else oa, if (past) end else at, 9 * u, StrokeCap.Round); drawLine(Dusk.launch, if (past) oh else oa, if (past) end else at, 6 * u, StrokeCap.Round) }
    lamp(ol, u * 1.1f, true); if (past && !hit && t >= 0.76f) { drawLine(Color(0xFFFF6B5E), plot.at(tip), ol, 3 * u, pathEffect = dash(3 * u, 4 * u)) }
    drawCircle(Dusk.dark, 13 * u, oa - Offset(20 * u, 0f)); drawCircle(Dusk.mark, 11 * u, oa - Offset(20 * u, 0f)); flag(oa - Offset(20 * u, 0f), u * 0.8f); if (at.y > -60 * u) train(if (past) at - Offset(0f, (t - 0.5f) * 2 * size.height * 0.5f) else at, u)
    if (past) { val fly = part(t, 0.76f, 1f); val p = mix(oh, plot.at(tip), fly); drawCircle(Dusk.dark, 14 * u, p); drawCircle(Dusk.launch, 12 * u, p); drone(p, u, Dusk.dark, t * 4000) }
    val tags = ArrayList<Tag>(); val up = P(0.0, 1.0); if (t >= 0.9f) { val here = if (waiting) 180 - s else m; val far = s - m; val one = if (here == far) Dusk.same else Dusk.mark; val two = if (here == far) Dusk.same else Dusk.launch
        if (waiting) { corner(plot, a, b, lamp, one, 2, size = 40.dp); tags += inCorner("$here°", a, b, lamp, color = Dusk.chalk, size = 18f, key = "h") } else { corner(plot, a + up, a, lamp, one, 2, size = 40.dp); tags += inCorner("$here°", a + up, a, lamp, color = Dusk.chalk, size = 18f, key = "h") }
        corner(plot, a, lamp, b, two, 2, size = 40.dp); tags += inCorner("$far°", a, lamp, b, color = Dusk.chalk, size = 18f, key = "l") }; names(plot, names, tags, paper = Dusk.paper) }

/** Level five: no lamp tonight, only the guard's notebook. One pair of notes tells how far off the lamp is. */
@Composable
private fun NotesRound(stage: Stage, on: () -> Unit, stop: (Int, Boolean) -> Unit) { val n = remember { Notes.make(stage.rng) }; var picked by remember { mutableStateOf(emptyList<Int>()) }; var flown by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var tries by remember { mutableIntStateOf(0) }; val run = rememberRun(flown, stage.still || flown == null, 3600); val f = flown; val over by remember { derivedStateOf { flown != null && run.value >= 1f } }; val hit = f == n.pair; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(over) { if (over) if (hit) sounds.good() else sounds.thud() }
    fun pick(i: Int) { if (f != null) return; picked = (if (i in picked) picked - i else (picked + i).takeLast(2)).sorted(); sounds.note(400.0 + 40 * i, 60, 0.12f) }
    val a = f?.let { n.angles[it.first] } ?: 0; val b = f?.let { n.angles[it.second] } ?: 0
    Fair(if (f == null) "The lamp is out. Which 'two' old notes tell how far off it is?" else if (!over) "The drone flies from the later post, as far as the posts are apart." else if (hit) "Found! '$a°' and '${b - a}°' match, so run and flight are equal." else "It lands ${off(n.over(f.first, f.second))} the lamp. The corners are '$a°' and '${b - a}°'.", if (f == null) "Each note: a post, and the lamp's angle." else "", room = true, light = true, ground = { Evening() },
        pad = { if (over) Tickets { Ticket("Stop here") { stop(n.angles[n.pair.first], false) }; if (hit) Go("Next train", onClick = on) else Go("Read again") { flown = null; picked = emptyList() } } else if (f == null) Go("Fly between these", picked.size == 2) { val p = picked[0] to picked[1]; if (tries++ == 0) { val q = MarkLaunch(n.angles[p.first], false); stage.answered(q, "${n.angles[p.second]}", p == n.pair, guess = 1 / 15.0, stage = q.stage, turned = 0.0) }; flown = p; sounds.note(196.0, 300, 0.2f) } }) {
        val names = rememberNames(); val geo = rememberGeo(); val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pw = min(w - 48 * d, 300 * d); val row = min(50 * d, (h - 50 * d) / 6); val top = (h - row * 6) / 2 + 6 * d; fun y(i: Int) = top + row * (i + 0.5f)
        if (f != null) Canvas(Modifier.fillMaxSize().clipToBounds().testTag("map").semantics { contentDescription = "Seen from above: two posts by the track, and the lamp." }) { ride(n.line, a, b, false, run.value, names) { false } }
        else { Canvas(Modifier.fillMaxSize().testTag("notes").semantics { contentDescription = "The guard's notebook with six notes." }.finger({ true }, onUp = { p, tapped -> if (tapped) (0..5).firstOrNull { abs(y(it) - p.y) < row / 2 }?.let(::pick) })) { val u = density; val l = (w - pw) / 2; drawRoundRect(Color(0x66000000), Offset(l + 3 * u, top - 14 * u + 6 * u), Size(pw, row * 6 + 24 * u), CornerRadius(10 * u)); drawRoundRect(Color(0xFFFFF4DC), Offset(l, top - 14 * u), Size(pw, row * 6 + 24 * u), CornerRadius(10 * u)); drawLine(Color(0x66D5442C), Offset(l + 34 * u, top - 14 * u), Offset(l + 34 * u, top + row * 6 + 10 * u), 1.6f * u)
            for (i in 0..5) { if (i in picked) drawRoundRect(Color(0xFFFFD873), Offset(l + 40 * u, y(i) - row / 2 + 2 * u), Size(pw - 50 * u, row - 4 * u), CornerRadius(8 * u)); drawLine(Color(0x553F6FB5), Offset(l + 8 * u, y(i) + row / 2), Offset(l + pw - 8 * u, y(i) + row / 2), 1 * u); drawCircle(if (i in picked) Hue.mark else Color(0xFFB9A98C), 5 * u, Offset(l + 18 * u, y(i))); tag(geo, "post ${n.posts[i]} km", Offset(l + pw * 0.40f, y(i)), u, Hue.ink, Color.Transparent, 17f); tag(geo, "${n.angles[i]}°", Offset(l + pw * 0.82f, y(i)), u, Hue.barDark, Color.Transparent, 21f) } }
            for (i in 0..5) QuietSpot("Post ${n.posts[i]} km, lamp at ${n.angles[i]} degrees" + if (i in picked) ", chosen" else "", Offset(w / 2, y(i)), 44.dp) { pick(i) } } } }

/** Level six: the learner sets the riddle. Three tunnels go over the track so that Ella is left with one plan. */
@Composable
private fun TunnelRound(stage: Stage, on: () -> Unit, stop: (Int, Boolean) -> Unit) { var starts by remember { mutableStateOf(Tunnels.START) }; var asked by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; var hand by remember { mutableIntStateOf(0) }; val plans = remember(starts) { Tunnels.plans(starts) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val won = asked && plans.size == 1
    fun move(i: Int, to: Int) { val now = Tunnels.move(starts, i, to); if (now != starts) { starts = now; asked = false; moved = true; buzz() } }
    Fair(if (!asked) "Slide the tunnels until Ella has just 'one' plan left." else if (won) "Only '${plans[0].first}° → ${plans[0].second}°' is left. Ella finds it, after a good long think!" else if (plans.isEmpty()) "No plan works now. Leave one mark whose 'double' can be seen." else "Ella has ${plans.size} plans, such as '${plans[0].first}° → ${plans[0].second}°'. Slide a tunnel over one.", if (asked) "" else "Now you set the riddle.", room = true, light = true, ground = { Evening() }, pad = {
        val end = { stop(plans.firstOrNull()?.first ?: 30, false) }; if (won) Tickets { Ticket("Stop here", onClick = end); Go("Next train", onClick = on) } else { Tickets { for (i in 0..2) Ticket("${i + 1}", on = hand == i, says = "Tunnel ${i + 1}, from ${starts[i]} to ${starts[i] + Tunnels.LENGTHS[i] - 1} degrees", wide = 50.dp) { hand = i }; Ticket("−", says = "Tunnel one degree back", wide = 50.dp) { move(hand, starts[hand] - 1) }; Ticket("+", says = "Tunnel one degree on", wide = 50.dp) { move(hand, starts[hand] + 1) } }; Tickets { Ticket("Stop here", onClick = end); Go("Ask Ella", moved && !asked) { asked = true; if (plans.size == 1) sounds.good() else sounds.thud() } } } }) {
        val d = LocalDensity.current.density; val f = Face(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), false, d); val geo = rememberGeo(); val held = remember { doubleArrayOf(0.0) }
        Canvas(Modifier.fillMaxSize().testTag("dial").semantics { contentDescription = "A dial. Tunnels hide the lamp " + starts.indices.joinToString(", ") { "from ${starts[it]} to ${starts[it] + Tunnels.LENGTHS[it] - 1}" } + " degrees." }.finger(onDown = { p -> val a = f.deg(p); hand = (0..2).minBy { abs(starts[it] + Tunnels.LENGTHS[it] / 2.0 - a) }; held[0] = starts[hand] - a; true }, onMove = { p, _ -> move(hand, (f.deg(p) + held[0]).roundToInt()) })) { val u = density; face(f, Tunnels.clear(starts), u, geo)
            for (i in 0..2) { val a = starts[i] - 0.5; val l = Tunnels.LENGTHS[i]; val p = Path().apply { val o = f.at(a, 0.45f); moveTo(o.x, o.y); for (j in 0..l) f.at(a + j, 0.99f).let { lineTo(it.x, it.y) }; for (j in l downTo 0) f.at(a + j, 0.45f).let { lineTo(it.x, it.y) }; close() }; drawPath(p, if (i == hand) Color(0xFF9AA7B1) else Color(0xFF74818C)); drawPath(p, if (i == hand) Dusk.chalk else Color(0xFF4C5862), style = Stroke((if (i == hand) 2.6f else 1.6f) * u)); tag(geo, "${i + 1}", f.at(a + l / 2.0, 0.72f), u, Dusk.dark, Color.Transparent, 19f) }
            if (asked) for ((m, s) in plans.take(if (won) 1 else 3)) { drawLine(Dusk.mark, f.c, f.at(m.toDouble(), 1f), 2.4f * u, pathEffect = dash(8 * u, 5 * u)); drawLine(Dusk.launch, f.c, f.at(s.toDouble(), 1f), 2.4f * u) } } } }

/** Dusk over dark hills, drawn once. */
@Composable internal fun Evening() = Canvas(Modifier.fillMaxSize()) { val u = density; val w = size.width; val h = size.height; drawRect(Hue.DUSK); val r = kotlin.random.Random(4); for (i in 0 until 26) drawCircle(Color.White.copy(alpha = 0.25f + 0.4f * r.nextFloat()), (0.7f + r.nextFloat()) * u, Offset(r.nextFloat() * w, r.nextFloat() * h * 0.4f))
    for ((i, c) in listOf(Color(0xFF24445A), Color(0xFF1E3B4C), Color(0xFF193240)).withIndex()) { val y = h * (0.52f + 0.17f * i); drawPath(Path().apply { moveTo(0f, y + 14 * u); cubicTo(w * 0.25f, y - (44 - 10 * i) * u, w * 0.55f, y + 40 * u, w, y - (20 + 12 * i) * u); lineTo(w, h); lineTo(0f, h); close() }, c) } }
