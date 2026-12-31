package org.navgurukul.geometry.g15

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.axes
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.grid
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// New ground: a corner of two mirrors, a clock in a barber's mirror, and plain words.

/** A task unlike the practice, told to the app as the nearest of the families. */
private class Task(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

@Composable internal fun ProveIt(stage: Stage) { val tasks = remember { listOf(0, 1, 2).shuffled(stage.rng).take(2) }; var at by remember { mutableIntStateOf(0) }; val next: () -> Unit = { if (at < tasks.lastIndex) at++ else stage.done(Keepsake("The rule holds where you never met it: 'square' through, and as far behind.", "AA′ ⟂ mirror", if (0 in tasks) "In a corner, aim at the twin's twin." else "A clock and its twin always make 12 hours together.")) }
    key(at) { when (tasks[at]) { 0 -> TheCorner(stage, next); 1 -> TheClock(stage, next); else -> InWords(stage, next) } } }

@Composable private fun TheCorner(stage: Stage, onNext: () -> Unit) { val t = Hue.night; val n = remember { stage.asked(); Nook.ALL.random(stage.rng) }; val m = remember { stage.pose().posing(listOf(n.torch, n.lamp, P(6, 0), P(0, 6), P.O), stage.rng, closed = false) }; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val fly = rememberEase(0.0, stage.still)
    var y by remember { mutableDoubleStateOf(5.0) }; var x by remember { mutableDoubleStateOf(6.0) }; var moved by remember { mutableIntStateOf(0) }; var pick by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }; var told by remember { mutableStateOf<Boolean?>(null) }; val o = m(P.O); val ex = m(P(1, 0)) - o; val ey = m(P(0, 1)) - o; val way = remember(y) { n.shine(y) }; val one = abs(y - n.first.y) < 0.01
    // The keys go along the mirror whose mark is picked, and point the way it lies on the page.
    val run = if (pick == 2) ex else ey; val level = abs(run.x) >= abs(run.y); val ahead = if (level) run.x > 0 else run.y > 0
    fun slide(i: Int, v: Double) { val w = (round(v * 2) / 2).coerceIn(0.5, 7.0); if (i == 1) y = w else x = w; moved = moved or i; pick = i }
    fun fire() { val said = "${place(P(0.0, y))} ${place(P(x, 0.0))}"; val task = Task("one-bounce", 0.85, "${place(n.first)} ${place(n.then)}"); val ok = said == task.answer; stage.answered(task, said, ok, look = Look.of(listOf(o, m(P(6, 0)), m(P(0, 6)))), stage = 3); awake.stir(); fly.go(1.0, 1600, even = true) { told = ok; if (ok) sounds.good() else sounds.thud() } }
    Place(t, if (told != null) (if (told == true) "Off 'both' mirrors, onto the lamp: straight at the twin's 'twin'." else if (one) "Mark 1 was right. But the light came back beside 'mark 2'." else "The lamp's twin has a 'twin' of its own. Aim at that one.") else "Where must the light touch 'each' mirror, to reach the lamp?", if (told == null) "Set mark 1, then mark 2." else "", pad = { if (told == null) { Line { for (i in 1..2) Card(t, "Mark $i", picked = pick == i, size = 16) { pick = i }; val less = @Composable { Key(t, "Mark nearer to the corner", if (level) (if (ahead) Icon.LEFT else Icon.RIGHT) else if (ahead) Icon.DOWN else Icon.UP, pick > 0) { slide(pick, (if (pick == 1) y else x) - 0.5) } }; val more = @Composable { Key(t, "Mark away from the corner", if (level) (if (ahead) Icon.RIGHT else Icon.LEFT) else if (ahead) Icon.UP else Icon.DOWN, pick > 0) { slide(pick, (if (pick == 1) y else x) + 0.5) } }
            if (ahead) { less(); more() } else { more(); less() } }; Go(t, "Switch on", moved == 3 && !held && !fly.busy) { fire() } } else Go(t, "Next") { onNext() } }) { s ->
        val d = LocalDensity.current.density; val all = listOf(n.torch, n.lamp, P(7, 0), P(0, 7), P.O, P(7, 6.5)).map(m) + if (told != null) listOf(m(n.once), m(n.twice)) else emptyList(); val plot = remember(s, told != null) { Plot.fit(all, s, 24 * d) }; val room = remember(plot) { Path().apply { listOf(P(0, 0), P(7.6, 0), P(7.6, 7.2), P(0, 7.2)).map { plot.at(m(it)) }.forEachIndexed { i, q -> if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() } }; val chips = remember(plot) { Chips(plot, s, d, listOf(Color(0xFF3A5157), Color(0xFF4D5450), Color(0xFF223439))) }; val box = remember { mid(n.torch, n.lamp).let { c -> listOf(c + P(-0.55, -0.4), c + P(0.55, -0.4), c + P(0.55, 0.4), c + P(-0.55, 0.4)).map(m) } }
        Scene("A room from above with two mirrors that meet in a corner, a torch and a lamp", Seen(if (told == null) "CORNER" else "TOLD", { plot.at(m(it)) }, n, P(x, y)), Modifier.strokes(told == null, onDown = { q -> val p = plot.back(q) - o; val a = p dot ex; val b = p dot ey; val i = if (abs(a) < abs(b)) 1 else 2; held = told == null && !fly.busy && min(abs(a), abs(b)) * plot.scale < 38 * d; if (held) slide(i, if (i == 1) b else a); held }, onMove = { q, _ -> val p = plot.back(q) - o; slide(pick, if (pick == 1) p dot ey else p dot ex) }, onUp = { _, _ -> held = false }).wakes(awake)) { plot.ink.clear(); drawPath(room, Color(0xFF2B3F45)); clipPath(room) { chips.draw(this, 0.9f); for (i in 1..7) { side(plot, m(P(i, 0)), m(P(i, 8)), Color(0x1FBFE3EA), 1.dp); side(plot, m(P(0, i)), m(P(8, i)), Color(0x1FBFE3EA), 1.dp) } }; plot.ink.clear()
            shape(plot, box, Color(0xFF3E2817), Color(0xFF7A5434), 2.dp); mirror(plot, m(P(0, 0)), m(P(0, 7.4)), ex * -1.0); mirror(plot, m(P(0, 0)), m(P(7.6, 0)), ey * -1.0); val tags = ArrayList<Tag>()
            if (told != null) { side(plot, m(n.torch), m(n.twice), Hue.twin, 2.dp, dash = true); lamp(plot.at(m(n.once)), 13 * d, 0.45f); lamp(plot.at(m(n.twice)), 13 * d, 0.6f); for ((w, p) in listOf("twin" to n.once, "twin's twin" to n.twice)) { val c = plot.at(m(p)); plot.ink.dot(c, 14 * d); tags += near(w, m(p), if (c.y < size.height / 2) -90.0 else 90.0, Hue.twin, 16f, w) }; if (told == false) { if (!one) beam(plot, listOf(n.torch, n.first, n.then, n.lamp).map(m), color = Hue.good, ghost = true); for ((i, p) in listOf(1 to P(0.0, y), 2 to P(x, 0.0))) if (i == 2 || !one) { ghostRing(plot.at(m(p)), 11 * d, Hue.miss); dot(plot, m(p), Hue.miss, 4.dp); tags += near("mark $i", m(p) + (if (i == 1) ex else ey) * -0.7, (if (i == 1) ex * -1.0 else ey * -1.0).dir, Hue.miss, 16f, "k$i") } } }
            if (fly.v > 0) beam(plot, way.map(m), fly.v); lamp(plot.at(m(n.lamp)), 14 * d, if (told == true) 1f else 0.75f, told == true); val u = m(P(0.0, y)) - m(n.torch); put(Things.torch, plot, Pose(m(n.torch), u.dir), 52 * d); plot.ink.dot(plot.at(m(n.lamp)), 14 * d)
            if (told == null) for ((i, p) in listOf(1 to P(0.0, y), 2 to P(x, 0.0))) { chalk(plot, Glass(o, if (i == 1) ey else ex), m(p), held && pick == i, if (moved and i == 0) breath.value else 0f); tags += near("$i", m(p), (if (i == 1) ex * -1.0 else ey * -1.0).dir, t.glow, 20f, "m$i") }; names(plot, names, tags, Color(0xFF22343A)) } } }
private fun DrawScope.lamp(c: Offset, r: Float, alpha: Float, on: Boolean = false) { if (on) drawCircle(Color(0x55FFE7A3), r * 2.6f, c); drawCircle(Color(0xFFFFE08A), r, c, alpha); drawCircle(Color(0xFF7A5434), r, c, alpha, Stroke(3 * density)); drawCircle(Color(0xFFFFF7DD), r * 0.45f, c, alpha) }

@Composable private fun TheClock(stage: Stage, onNext: () -> Unit) { val t = Hue.barber; val real = remember { stage.asked(); generateSequence { stage.rng.nextInt(144) * 5 }.first { it % 60 != 0 && it % 60 != 30 && abs(it - clockTwin(it)) in 60..660 } }; val sounds = LocalSounds.current; val awake = rememberAwake(); var mine by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var part by remember { mutableIntStateOf(0) }; var ok by remember { mutableStateOf(false) }
    fun add(by: Int) { mine = (mine + by).mod(720); moved = true }
    Place(t, when (part) { 0 -> "A clock behind you, seen in the 'mirror'. What time is it really?"; 1 -> if (ok) "${clock(real)}: in the mirror it only 'looks' like ${clock(clockTwin(real))}." else if (mine == clockTwin(real)) "That is what the 'mirror' shows. The real clock says ${clock(real)}." else "The real clock says ${clock(real)}. Yours would look like ${clock(clockTwin(mine))} in the mirror."; 2 -> "Now set the clock so that it looks the 'same' in the mirror."; else -> if (ok) "${clock(mine)}: both hands lie on the line that the flip leaves alone." else "At ${clock(mine)} its twin says ${clock(clockTwin(mine))}. Only 12:00 and 6:00 look the 'same'." }, if (part == 0 && !moved) "Set your own clock." else "", low = 186, pad = { if (part % 2 == 0) { Line(7) { Key(t, "One hour back", Icon.ANTI) { add(-60) }; Plate(t, "hour"); Key(t, "One hour on", Icon.CLOCK) { add(60) } }; Line(7) { Key(t, "Five minutes back", Icon.ANTI) { add(-5) }; Plate(t, "minutes"); Key(t, "Five minutes on", Icon.CLOCK) { add(5) } }; Go(t, "That is it", moved) { val said = clock(mine); if (part == 0) { ok = mine == real; stage.answered(Task("find-twin", 0.75, clock(real)), said, ok, stage = 3, turned = 90.0) } else { ok = mine == 0 || mine == 360; stage.answered(Task("twin-truths", 0.8, if (mine == 360) "6:00" else "12:00"), said, ok, stage = 3) }; if (ok) sounds.good() else sounds.thud(); part++ } } else Go(t, "Next") { if (part == 1) { part = 2; mine = real; moved = false; stage.asked() } else onNext() } }) { s ->
        val d = LocalDensity.current.density; val side = s.width > s.height * 0.8f; val r = (if (side) min((s.width - 36 * d) / 4.5f, (s.height - 8 * d) / 2.32f) else min(s.width / 2.6f, s.height / 4.6f)); val free = (s.width - 4.5f * r) / 3; val a = if (side) Offset(free + 1.25f * r, s.height / 2) else Offset(s.width / 2, s.height * 0.27f); val b = if (side) Offset(s.width - free - r, s.height / 2) else Offset(s.width / 2, s.height * 0.75f); var last by remember { mutableStateOf<Double?>(null) }; fun dir(o: Offset): Double { return atan2((o.x - b.x).toDouble(), (b.y - o.y).toDouble()) * 180 / PI }; var slip by remember { mutableDoubleStateOf(0.0) }
        Scene("The barber's mirror with a clock in it, without numbers, and your own clock to set, now at ${clock(mine)}", Seen("CLOCK$part", { b + Offset((it.x * r).toFloat(), (-it.y * r).toFloat()) }, real, mine), Modifier.strokes(part, onDown = { o -> val on = part % 2 == 0 && (o - b).getDistance() < r * 1.15f; if (on) { last = dir(o); slip = 0.0 }; on }, onMove = { o, _ -> last?.let { l -> val now = dir(o); slip += (now - l + 180).mod(360.0) - 180; last = now; val steps = (slip / 30).toInt(); if (steps != 0) { add(steps * 5); slip -= steps * 30.0 } } }).wakes(awake)) {
            val w = Size(r * 2.5f, r * 2.32f); drawRoundRect(Color(0xFF8A5A33), a - Offset(w.width / 2, w.height / 2), w, CornerRadius(14 * d)); drawRoundRect(GLASSY, a - Offset(w.width / 2 - 7 * d, w.height / 2 - 7 * d), Size(w.width - 14 * d, w.height - 14 * d), CornerRadius(9 * d))
            val seen = if (part < 2) real else mine; face(a, r * 0.94f, clockTwin(seen), true, part == 2); face(b, r * 0.94f, mine, false, false); if (part == 1 && !ok) face2(b, r * 0.94f, real) } } }
private val GLASSY = Brush.linearGradient(listOf(Color(0xFFDDEFF3), Color(0xFFB7D3DB), Color(0xFFE9F5F7)))
private fun DrawScope.face(c: Offset, r: Float, min: Int, twin: Boolean, hide: Boolean) { val d = density; drawCircle(if (twin) Color(0xFFF1F8F9) else Color.White, r, c); drawCircle(if (twin) Color(0xFF6F98A5) else Color(0xFFB3261E), r, c, style = Stroke(5 * d)); fun at(deg: Double, k: Float) = c + Offset((sin(deg * PI / 180) * r * k).toFloat(), (-cos(deg * PI / 180) * r * k).toFloat())
    val ink = if (twin) Color(0xFF365E6B) else Color(0xFF3A1714); for (i in 0..11) drawLine(ink.copy(alpha = 0.8f), at(i * 30.0, 0.86f), at(i * 30.0, if (i % 3 == 0) 0.72f else 0.79f), (if (i % 3 == 0) 4f else 2.4f) * d, StrokeCap.Round); if (hide) { drawCircle(ink, 4 * d, c); return }; drawLine(ink, c, at(min * 0.5, 0.48f), 7 * d, StrokeCap.Round); drawLine(ink, c, at(min % 60 * 6.0, 0.72f), 4 * d, StrokeCap.Round); drawCircle(ink, 6 * d, c) }
private fun DrawScope.face2(c: Offset, r: Float, min: Int) { val d = density; fun at(deg: Double, k: Float): Offset { return c + Offset((sin(deg * PI / 180) * r * k).toFloat(), (-cos(deg * PI / 180) * r * k).toFloat()) }; drawLine(Hue.goodDeep, c, at(min * 0.5, 0.48f), 4 * d, StrokeCap.Round); drawLine(Hue.goodDeep, c, at(min % 60 * 6.0, 0.72f), 3 * d, StrokeCap.Round) }

@Composable private fun InWords(stage: Stage, onNext: () -> Unit) { val t = Hue.page; val rng = stage.rng; val sounds = LocalSounds.current; val awake = rememberAwake(); val names = rememberNames(); val geo = rememberGeo(); val a = remember { stage.asked(); rng.nextInt(2, 6) }; var part by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var ok by remember { mutableStateOf(false) }; val v = typed.toDoubleOrNull(); val now = a - 0.5; val near = Task("how-much", 0.6, num(2 * now), mapOf(Bug.GLASS to num(now)))
    val yes = remember { rng.nextBoolean() }; val (q, r) = remember { onMirror(rng, yes) }; val far = q.p far r; val far2 = q.q far r
    Place(t, when (part) { 0 -> "You step 0.5 m 'towards' a mirror. How far from you is your twin?"; 1 -> if (ok) "${near.answer} m: you moved half a metre, and so did your 'twin'." else "You are ${num(now)} m in front, your twin ${num(now)} m 'behind': ${near.answer} m in all."; 2 -> "A dot at ${place(q.p)} has its twin at ${place(q.q)}. Is ${place(r)} 'on' the mirror?"; else -> if (yes) "Yes: it is 'equally far' from both, as every place on the mirror is." else "No: it is nearer to ${place(if (far < far2) q.p else q.q)}. On the mirror it would be 'equally far'." }, if (part == 0) "At first you stood $a m from the mirror." else "", pad = { when (part) { 0 -> { Line { Typed(t, typed, "m"); Go(t, "That is it", v != null) { ok = abs(v!! - 2 * now) < 1e-6; stage.answered(near, if (ok) near.answer else two(v), ok, stage = 3); part = 1; if (ok) sounds.good() else sounds.thud() } }; MathKeys(typed, { typed = it }, keys = listOf("1 2 3 4 5 6", "7 8 9 0 . del"), max = 4) }
        2 -> Line { for (w in listOf("Yes", "No")) Card(t, w, Modifier.width(96.dp)) { ok = (w == "Yes") == yes; stage.answered(Task("hang-mirror", 0.7, if (yes) "yes" else "no"), w.lowercase(), ok, guess = 0.5, stage = 3); part = 3; if (ok) sounds.good() else sounds.thud() } }; else -> Go(t, "Next") { if (part == 1) { part = 2; stage.asked() } else onNext() } } }) { s ->
        val d = LocalDensity.current.density; if (part == 2) Box(Modifier.fillMaxSize().testTag("scene").semantics { shows(Seen("WORDS2", { Offset.Zero }, if (yes) "Yes" else "No")) }, Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Tablet(t, place(q.p), Hue.warmDeep); GlassTablet(t, "${place(r)} ?"); Tablet(t, place(q.q), Hue.twinDeep) } }
        else if (part == 0) { val plot = remember(s) { Plot.fit(Span(P(-a - 0.6, -1.2), P(a + 0.6, 1.2)), s, 10 * d) }; val hidden = remember(plot) { half(plot, Glass.up(0), -1, 40.0) }
            // How it was at first. What is behind the glass is what is asked, so it stays covered.
            Scene("You from above, $a m from a mirror. What is behind the mirror is covered", Seen("WORDS0", plot::at, near.answer), Modifier.wakes(awake)) { plot.ink.clear(); drawPath(hidden, Color(0xFFD3C1D8)); mirror(plot, Glass.up(0), -1, dark = false); val me = P(-a, 0); val foot = P(-a, -0.9); side(plot, foot, P(0.0, -0.9), Hue.warmDeep, 2.dp); for (x in listOf(foot, P(0.0, -0.9))) side(plot, x - P(0.0, 0.14), x + P(0.0, 0.14), Hue.warmDeep, 2.dp); arrow(plot, me + P(0.55, 0.0), me + P(1.05, 0.0), Hue.warmDeep, 3.dp); put(FIGURE, plot.at(me), 40 * d); plot.ink.dot(plot.at(me), 18 * d)
                names(plot, names, onSide("$a m", foot, P(0.0, -0.9), color = Hue.warmDeep, size = 18f, key = "a"), near("?", P(a / 2.0, -0.35), 90.0, t.ink, 40f, "ask"), paper = Color(0xFFEEE4EF)) } }
        else if (part == 1) { val plot = remember(s) { Plot.fit(Span(P(-a - 0.6, -1.2), P(a + 0.6, 1.2)), s, 10 * d) }; Scene("You, the mirror and your twin, from above", Seen("ABOVE", plot::at), Modifier.wakes(awake)) { plot.ink.clear(); mirror(plot, Glass.up(0), -1, dark = false); val me = P(-now, 0.0); val it = P(now, 0.0); side(plot, me, P.O, Hue.warmDeep, 2.5.dp); side(plot, P.O, it, Hue.twinDeep, 2.5.dp, dash = true); ghostRing(plot.at(P(-a.toDouble(), 0.0)), 15 * d, Hue.warmDeep); ghostRing(plot.at(P(a.toDouble(), 0.0)), 15 * d, Hue.twinDeep); put(FIGURE, plot.at(me), 40 * d); put(FIGURE, plot.at(it), 40 * d, tint = Hue.twinDeep); plot.ink.dot(plot.at(me), 18 * d); plot.ink.dot(plot.at(it), 18 * d); names(plot, names, onSide("${num(now)} m", me, P.O, color = Hue.warmDeep, size = 18f, key = "a"), onSide("${num(now)} m", P.O, it, color = Hue.twinDeep, size = 18f, key = "b"), paper = Color(0xFFEEE4EF)) } }
        else { val most = (listOf(q.p, q.q, r).maxOf { max(abs(it.x), abs(it.y)) } + 1).coerceAtLeast(6.0); val plot = remember(s) { Plot.fit(Span(P(-most, -most), P(most, most)), s, 4 * d) }; Scene("Squared paper with the two dots, the place and the mirror", Seen("PLACE", plot::at), Modifier.wakes(awake)) { plot.ink.clear(); grid(plot, 1.0, Color(0xFFB493C0)); axes(plot, geo, if (most > 8) 2.0 else 1.0, t.ink.copy(alpha = 0.5f), sans(11.sp, t.ink.copy(alpha = 0.7f))); mirror(plot, q.truth, if (q.truth.off(q.p) > 0) -1 else 1, dark = false); side(plot, r, q.p, Hue.warmDeep, 2.dp); side(plot, r, q.q, Hue.twinDeep, 2.dp, dash = true); dot(plot, q.p, Hue.warmDeep, 7.dp); dot(plot, q.q, Hue.twinDeep, 7.dp, open = true); dot(plot, r, t.key, 7.dp); names(plot, names, name(place(q.p), q.p, Hue.warmDeep, 16f, "p"), name(place(q.q), q.q, Hue.twinDeep, 16f, "q"), name(place(r), r, t.key, 16f, "r"), onSide(two(far), r, q.p, color = Hue.warmDeep, size = 15f, key = "u"), onSide(two(far2), r, q.q, color = Hue.twinDeep, size = 15f, key = "v"), paper = Color(0xFFEEE4EF)) } } } }
/** Twins and a place that is on their mirror, or is not though it looks likely. */
internal fun onMirror(rng: Random, yes: Boolean): Pair<HangMirror, P> { while (true) { val q = Make.hangMirror(rng, Make.WAYS.drop(2).random(rng), true); val all = (-6..6).flatMap { x -> (-6..6).map { P(x, it) } }.filter { it far mid(q.p, q.q) in 1.5..5.0 && it far q.p > 1.5 && it far q.q > 1.5 }; val on = all.filter { abs((it far q.p) - (it far q.q)) < 1e-6 }; val off = all.filter { abs(q.truth.off(it)) in 0.6..1.6 }; val pick = if (yes) on else off; if (pick.isNotEmpty()) return q to pick.random(rng) } }
