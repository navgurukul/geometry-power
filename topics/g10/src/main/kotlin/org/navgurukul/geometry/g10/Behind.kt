package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

// Go round the back. The learner carries a pane of glass, traces the ropes and the bar on it, and walks round to look from behind. Left and right change places; only matching ropes give one picture from both sides.

/** The first three are for whoever comes to it new; [SET] to [OFF] for whoever comes back: the ropes are covered, and nobody says what to do to them. */
private enum class Step { TRACE, WALK, FIT, SET, LOOK, OFF, WHY, BACK, RULE, ASK }

@Composable
internal fun BehindWay(stage: Stage) { val deep = stage.depth >= 4; var step by remember { mutableStateOf(if (deep) Step.SET else Step.TRACE) }; val last = if (stage.knows("g17")) Step.RULE else Step.ASK; val even = remember { Rig.EVENS.random(stage.rng) }; val rig = remember { Rig(200.0, even, even + listOf(34.0, -34.0, 28.0).random(stage.rng)) }
    when (step) { Step.TRACE, Step.WALK, Step.FIT, Step.SET, Step.LOOK, Step.OFF -> Walk(stage, rig, step) { step = it }
        Step.BACK -> Reason(stage, rig, Reasoned.BACK) { step = Step.WHY }; Step.WHY -> Reason(stage, rig, Reasoned.FRONT) { step = last }; Step.RULE -> Rule(stage, rig) { step = Step.ASK }
        Step.ASK -> { val q = remember { var x: Q; do x = Make.one(Fam.ISIT, stage.rng) while ((x as IsIt).sides.size != 2); x }; AskView(stage, q) { stage.done(Keep.behind) } } } }

/** How much of each side is on the glass, in tenths. */
private class Glass { val on = Array(3) { BooleanArray(10) }; var tick by mutableIntStateOf(0)
    fun full(i: Int) = on[i].count { it } >= 8
    val all get() = tick >= 0 && (0..2).all(::full)
    fun touch(p: Offset, o: List<Offset>, reach: Float): Boolean { var new = false; for (i in 0..2) { val a = o[i]; val b = o[(i + 1) % 3]; if (gapTo(p, a, b) > reach) continue; val d = b - a; val t = (((p - a).x * d.x + (p - a).y * d.y) / d.getDistanceSquared()).coerceIn(0f, 0.999f); val c = (t * 10).toInt(); for (j in c - 1..c + 1) if (j in 0..9 && !on[i][j]) { on[i][j] = true; new = true } }; if (new) tick++; return new }
    fun fill() { for (r in on) r.fill(true); tick++ } }

/** Where a point of the bar's plane is seen after walking [deg] round it, from 620 cm away. */
private fun seen(p: P, deg: Float): P { val a = deg * PI / 180; val k = 620 / (620 + p.x * sin(a)); return P(p.x * cos(a) * k, p.y * k) }

@Composable
private fun Walk(stage: Stage, rig: Rig, step: Step, go: (Step) -> Unit) { val glass = remember { Glass() }; var at by remember { mutableFloatStateOf(0f) }; var glide by remember { mutableStateOf<Float?>(null) }; var front by remember { mutableDoubleStateOf(rig.ab) }; val began = remember { rig.ab }; var tried by remember { mutableStateOf(false) }; val slip by rememberRun(step == Step.OFF, stage.still || step != Step.OFF, 700); val names = rememberNames(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); rig.calm(stage.still)
    LaunchedEffect(rig.stirs) { awake.stir() }
    rememberFrames(true, awake) { dt -> rig.tick(dt); glide?.let { to -> val by = dt * 130; if (stage.still || abs(to - at) <= by) { at = to; glide = null; if (to == 180f) buzz(); if (to == 0f && step == Step.LOOK) go(Step.SET) } else at += if (to > at) by else -by } }
    fun walkTo(to: Float) { awake.stir(); glide = to; if (stage.still) { at = to; glide = null; if (to == 0f && step == Step.LOOK) go(Step.SET) } }
    LaunchedEffect(glass.all) { if (glass.all && step == Step.TRACE) { sounds.good(); go(Step.WALK) } }
    val back = at > 179f; val fits = rig.level; val covered = step == Step.SET || step == Step.LOOK || step == Step.OFF; val g = rig.hung.deg
    val say = when (step) { Step.TRACE -> "You hold a pane of glass. Trace the ropes and the bar on it."; Step.WALK -> if (back) "From behind, left and right swap. Your tracing does 'not' fit." else if (at > 2) "Keep walking, all the way round…" else "Carry the glass 'round the back'. Will your tracing still fit?"
        Step.FIT -> if (fits) "It fits, front and back. Both ropes are '${rig.ab.toInt()}'." else "Your glass holds the front view. Pull until both are 'one picture'."
        Step.SET -> if (tried) "Front and back must be one picture. What must the corners do?" else "Make this sign look the 'same' from behind. Then walk round it."
        Step.LOOK -> if (!back) "Keep walking, all the way round…" else if (fits) "The same from behind! Both corners are '${g[1]}°'. And the ropes?" else "From here the ${g[1]}° corner is on the 'right'. That is another picture."
        else -> "'${rig.ab.toInt()}' and '${rig.ac.toInt()}': matching corners bring matching ropes." }
    Fair(say, ground = { Canvas(Modifier.fillMaxSize()) { fair(at, density) } }, pad = { when (step) { Step.TRACE -> Tickets { Ticket("Trace it for me") { glass.fill() } }
        Step.WALK -> Tickets { if (back) Go("Make it fit") { go(Step.FIT) } else Ticket("Walk round the back") { walkTo(180f) } }
        Step.SET -> RopeKeys(rig, { Go("Walk round", rig.ab != began || tried) { front = rig.ab; glass.fill(); go(Step.LOOK); walkTo(180f) } })
        Step.LOOK -> if (!back) Cue("Round the back…") else if (fits) Go("Uncover the ropes") { sounds.pop(); go(Step.OFF) } else Go("Back to the front") { tried = true; walkTo(0f) }
        Step.OFF -> Go("Why?") { go(Step.WHY.takeIf { stage.depth < 4 } ?: Step.BACK) }
        else -> RopeKeys(rig, { if (fits) Ticket(if (back) "Front" else "Back", says = if (back) "See the front" else "See the back") { walkTo(if (back) 0f else 180f) }; Go("Why?", fits) { go(Step.WHY) } }, behind = back) } }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density; val held = remember { intArrayOf(0) }; /* Walking either way round leads behind. */ val way = remember { floatArrayOf(1f) }
        fun plot(d: Float) = plotAt(Offset(w / 2, 40 * d), min((w - 100 * d) / 200, (h - 84 * d) / 220), w, h)
        Canvas(Modifier.fillMaxSize().testTag("behind").wakes(awake).semantics { contentDescription = "The bar seen ${if (back) "from behind: C is on the left and B on the right" else if (at > 0) "from the side" else "from the front: B is on the left and C on the right"}. " + if (covered && step != Step.OFF) "Cloth hides how long the ropes are. ${if (back) "The left corner is ${g[2]} degrees, the right one ${g[1]}." else "The left corner is ${g[1]} degrees, the right one ${g[2]}."}" else if (fits) "The tracing fits." else if (step == Step.FIT) "The tracing does not fit. The left rope is ${(if (back) rig.ac else rig.ab).toInt()}, the right one ${(if (back) rig.ab else rig.ac).toInt()}." else if (step == Step.TRACE) "The glass is ${if (glass.tick == 0) "empty" else "partly traced"}." else "The tracing does not fit." }.fingerFor(step,
            onDown = { p -> val plt = plot(d); val o = rig.ps(0f).map { plt.at(seen(it, at)) }; held[0] = if (gapTo(p, o[0], o[1]) <= gapTo(p, o[0], o[2])) 1 else 2; rig.grab(); if (step == Step.TRACE) glass.touch(p, o, 26 * d); glide = null; true },
            onMove = { p, by -> val plt = plot(d); val o = rig.ps(0f).map { plt.at(seen(it, at)) }; when (step) { Step.TRACE -> { val n = (by.getDistance() / (9 * d)).toInt() + 1; for (i in 0 until n) if (glass.touch(p - by * (i / n.toFloat()), o, 26 * d)) sounds.note(700.0, 25, 0.03f) }
                Step.WALK, Step.LOOK -> { if (at < 1f && by.x != 0f) way[0] = if (by.x > 0) 1f else -1f; at = (at + by.x * way[0] * 0.62f / d).coerceIn(0f, 180f) }
                Step.OFF -> Unit
                else -> { val along = (o[held[0]] - o[0]).unit(); val more = (by.x * along.x + by.y * along.y) / plt.scale; val was = rig.level; if (rig.pull(if (held[0] == 1) more.toDouble() else -more.toDouble()) && rig.level && !was) { buzz(); sounds.good() } } } },
            onUp = { _, tapped -> if (step == Step.WALK && !tapped) walkTo(if (at > 70) 180f else 0f) else if (step == Step.LOOK && at < 180f) walkTo(180f) })) { val u = density; val plt = plot(u); val ps = rig.ps().map { seen(it, at) }; val o = ps.map(plt::at); beam(o[0], u, plt, posts = false); rope(o[1], o[0], u); rope(o[2], o[0], u); if (covered) for (i in 1..2) sleeve(o[i], o[0], if (step == Step.OFF) 1 - slip else 1f, u)
            if (covered && abs(at - 90) > 40) { corner(plt, ps[0], ps[1], ps[2], if (fits) Hue.same else Hue.left, if (fits) 2 else 1, size = 34.dp); corner(plt, ps[0], ps[2], ps[1], if (fits) Hue.same else Hue.right, if (fits) 2 else 1, size = 34.dp) }
            signBar(o[1], o[2], u, w = 13f); clip(o[0], u); for (i in 0..2) plt.block(ps[i], ps[(i + 1) % 3], 7 * u)
            // The glass, and on it the front view: as first traced while walking, live while the rope is being pulled.
            val pane = Offset(22 * u, 14 * u); drawRoundRect(Color(0x2E9FD8E8), pane, Size(w - 44 * u, h - 22 * u), CornerRadius(10 * u)); drawRoundRect(Color(0xCCFFFFFF), pane, Size(w - 44 * u, h - 22 * u), CornerRadius(10 * u), style = Stroke(2.4f * u)); drawLine(Color(0x66FFFFFF), pane + Offset(16 * u, 60 * u), pane + Offset(60 * u, 16 * u), 7 * u, StrokeCap.Round)
            if (covered) for (i in 1..2) plt.ink.line(mix(o[0], o[i], 0.16f), mix(o[0], o[i], 0.62f), 10 * u)
            val traced = Hung(if (step == Step.FIT) rig.ab else front, 2 * rig.even - (if (step == Step.FIT) rig.ab else front), rig.bar).ps.map(plt::at); glass.tick; val c = if (fits && step == Step.FIT) Hue.same else Color(0xFF123B66)
            for (i in 0..2) { val a = traced[i]; val b = traced[(i + 1) % 3]; if (glass.full(i)) plt.ink.line(a, b, 4 * u); for (j in 0..9) if (glass.on[i][j]) { drawLine(Color.White, mix(a, b, j / 10f), mix(a, b, (j + 1) / 10f), 6.4f * u, StrokeCap.Round) }; for (j in 0..9) if (glass.on[i][j]) drawLine(c, mix(a, b, j / 10f), mix(a, b, (j + 1) / 10f), 2.2f * u, StrokeCap.Round) }
            val tags = arrayListOf(name("A", ps[0])); if (abs(at - 90) > 12) { tags += name("B", ps[1], Hue.left); tags += name("C", ps[2], Hue.right) }; if (covered && abs(at - 90) > 40) { tags += inCorner("${g[1]}°", ps[0], ps[1], ps[2], color = if (fits) Hue.same else Hue.left, size = 18f, key = "db"); tags += inCorner("${g[2]}°", ps[0], ps[2], ps[1], color = if (fits) Hue.same else Hue.right, size = 18f, key = "dc") }; if ((step == Step.FIT || step == Step.OFF && slip > 0.5f) && abs(at - 90) > 40) { tags += onSide("${rig.ab.toInt()}", ps[0], ps[1], away = ps[2], key = "ab"); tags += onSide("${rig.ac.toInt()}", ps[0], ps[2], away = ps[1], key = "ac") }; names(plt, names, tags, paper = Hue.peach) } } }
/** The fair all round: what stands behind the bar changes as you walk. Bearings are in degrees; 60 of them fill the screen. */
private fun DrawScope.fair(at: Float, u: Float) { drawRect(Hue.DAWN); val g = size.height; val per = size.width / 62f; fun x(deg: Float): Float { var d = deg - at; while (d > 180) d -= 360; while (d < -180) d += 360; return size.width / 2 + d * per }
    val far = Color(0x66D99A8E); for (i in 0 until 12) { val c = x(i * 30f + 8); if (abs(c - size.width / 2) < size.width) drawOval(far, Offset(c - 130 * u, g - (56 + 16 * (i % 3)) * u), Size(260 * u, 150 * u)) }
    for ((deg, kind) in listOf(-20f to 0, 21f to 1, 62f to 2, 94f to 3, 128f to 2, 172f to 4, 214f to 1, 250f to 3, 292f to 2)) { val c = x(deg); if (c < -150 * u || c > size.width + 150 * u) continue
        when (kind) { 0, 1 -> { val col = if (kind == 0) Color(0xFFCE6F62) else Color(0xFF7D8FB8); val hh = 92 * u; val ww = 110 * u; for (i in 0 until 6) drawPath(pathOf(listOf(Offset(c, g - hh), Offset(c - ww / 2 + ww * i / 6, g - hh * 0.4f), Offset(c - ww / 2 + ww * (i + 1) / 6, g - hh * 0.4f))), if (i % 2 == 0) col else Color(0xFFF6DDCF)); drawRect(col.copy(alpha = 0.75f), Offset(c - ww * 0.44f, g - hh * 0.4f), Size(ww * 0.88f, hh * 0.4f)) }
            2 -> for (i in -1..1) { drawLine(Color(0xFF9A7A62), Offset(c + i * 26 * u, g), Offset(c + i * 26 * u, g - 40 * u), 5 * u); drawCircle(Color(0xFF9DB38C), (22 - 4 * abs(i)) * u, Offset(c + i * 26 * u, g - 52 * u)) }
            3 -> for (i in 0..5) { val p = Offset(c + (i - 2.5f) * 24 * u, g - (76 - 9 * sin(i * PI.toFloat() / 5)) * u); if (i < 5) drawLine(Color(0xFF8A7A90), p, Offset(c + (i - 1.5f) * 24 * u, g - (76 - 9 * sin((i + 1) * PI.toFloat() / 5)) * u), 1.4f * u); drawPath(pathOf(listOf(p, p + Offset(14 * u, 0f), p + Offset(7 * u, 16 * u))), EDGES[i % 4].copy(alpha = 0.75f)) }
            else -> { val m = Offset(c, g - 92 * u); val col = Color(0xFF9A7FB5); for (i in 0 until 10) { val p = m + ray(36.0 * i + 10) * (72 * u); drawLine(col.copy(alpha = 0.6f), m, p, 1.6f * u); drawCircle(EDGES[i % 4].copy(alpha = 0.8f), 7 * u, p) }; drawCircle(col, 72 * u, m, style = Stroke(3 * u)); drawLine(col, m, Offset(c - 34 * u, g), 4 * u); drawLine(col, m, Offset(c + 34 * u, g), 4 * u) } } } }

/** Tiles laid in an order that holds. What does not hold yet says why. */
@Composable
private fun Reason(stage: Stage, rig: Rig, r: Reasoned, next: () -> Unit) { var laid by remember(r) { mutableStateOf(emptyList<Int>()) }; var note by remember(r) { mutableStateOf("") }; val order = remember(r) { r.tiles.indices.shuffled(stage.rng) }; val sounds = LocalSounds.current; val done = r.last in laid; LaunchedEffect(r) { rig.jump(rig.even) }
    fun lay(i: Int) { val no = r.stops(i, laid); if (no != null) { note = no; sounds.thud() } else { note = ""; laid = laid + i; sounds.note(420.0 + 70 * laid.size, 160, 0.2f) } }
    Fair(if (done) "So it 'must' be so, for every pair of matching ${if (r == Reasoned.FRONT) "ropes" else "corners"}." else note.ifEmpty { r.ask }, pad = { for (i in laid) Line((if (r.tiles[i].needs.isEmpty()) "" else "→ ") + r.tiles[i].text, size = 18); if (done) Go("Go on", onClick = next) else Tickets { for (i in order) if (i !in laid) Ticket(r.tiles[i].text) { lay(i) } } }) { TwoViews(rig, r == Reasoned.FRONT, laid) } }

/** The front view and the back view next to each other; what has been laid is marked on both. */
@Composable
private fun TwoViews(rig: Rig, sides: Boolean, laid: List<Int>) { val names = rememberNames(); Canvas(Modifier.fillMaxSize().semantics { contentDescription = "On the left the front view, on the right the back view. The two look alike, with B and C changed over." }) { val u = density; val ps = rig.hung.ps; val done = 3 in laid
    for (v in 0..1) { val s = scaleFor(ps, size.width / 2 - 62 * u, size.height - 92 * u, 1.2f * u); val low = (size.height - 92 * u - s * -ps.minOf { it.y }.toFloat()).coerceAtLeast(0f); val plot = plotAt(Offset(size.width * (0.25f + 0.5f * v), 42 * u + 0.4f * low), s, size.width, size.height); val o = ps.map { if (v == 0) it else P(-it.x, it.y) }; val c = o.map(plot::at); beam(c[0], u, plot, posts = false)
        for (i in 1..2) if (if (sides) done else 0 in laid) corner(plot, o[0], o[i], o[3 - i], Hue.same, 2); if (sides && 1 in laid) corner(plot, o[1], o[0], o[2], Hue.odd, 1)
        rope(c[1], c[0], u); rope(c[2], c[0], u); signBar(c[1], c[2], u, w = 11f, dot = false, lit = if (!sides && 1 in laid) 0.6f else 0f); clip(c[0], u); for (i in 0..2) plot.block(o[i], o[(i + 1) % 3], 6 * u); if (if (sides) 0 in laid else done) { marks(plot, o[0], o[1]); marks(plot, o[0], o[2]) }
        val tags = ArrayList<Tag>(); tags += name("A", o[0], key = "A$v"); tags += name("B", o[1], Hue.left, key = "B$v"); tags += name("C", o[2], Hue.right, key = "C$v"); names(plot, names, tags, paper = Hue.peach) }
    drawLine(Hue.ink.copy(alpha = 0.25f), Offset(size.width / 2, 30 * u), Offset(size.width / 2, size.height - 8 * u), 1.6f * u, pathEffect = dash(6 * u, 6 * u)) } }

/** For those who know when two triangles must be the same: the two views are ABC and ACB. */
@Composable
private fun Rule(stage: Stage, rig: Rig, next: () -> Unit) { var said by remember { mutableStateOf("") }; val ok = said in TURNED.map { it.first }; val sounds = LocalSounds.current
    Fair(when { ok -> "Yes: ${TURNED.first { it.first == said }.second}. So △ABC ≅ △ACB."; said == "AAA" -> "That gives only the shape, not the size. Which 'sides' do we know?"; said == "ASA" -> "That needs the corners at B and C. They are what we want to 'show'."; else -> "Only AB = AC is given. Which rule makes △ABC and △ACB the same?" },
        pad = { Tickets { for (t in listOf("SSS", "SAS", "ASA", "AAA")) Ticket(t, on = said == t, enabled = !ok) { said = t; if (t == "SSS" || t == "SAS") sounds.good() else sounds.thud() } }; if (ok) Go("Go on", onClick = next) }) { TwoViews(rig, true, listOf(0, 1)) } }
