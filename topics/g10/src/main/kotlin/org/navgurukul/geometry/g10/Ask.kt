package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// One question at a time. The figures are the fair's painted signs, taken down and lying any way up. After an answer the sign itself shows what that answer would mean.

/** One question, played to its end: it reports once. [ask] says the question in other words, [after] stands behind what is told. [sat]: the question sits as it was made. */
@Composable
internal fun AskView(stage: Stage, asked: Q, ask: String? = null, after: String = "", sat: Boolean = false, helps: Boolean = true, onDone: () -> Unit) {
    val q = remember { if (asked is Sat && !sat && !asked.stands) asked.at(stage.sit(asked.ps, asked.tilt)) else asked }; val claim = remember { (q as? Often)?.let { stage.pose() } }; val edge = remember { EDGES.random(stage.rng) }
    var given by remember { mutableStateOf<String?>(null) }; var hints by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var picked by remember { mutableStateOf(emptyList<Int>()) }; var every by remember { mutableStateOf(false) }; var prompted by remember { mutableStateOf(false) }; var land by remember { mutableStateOf<Double?>(null) }
    val slots = if (q is BothCorners) 2 else 1; var slips by remember { mutableStateOf(listOf(List(slots) { "" })) }; var at by remember { mutableStateOf(0 to 0) }; var pull by remember { mutableDoubleStateOf(if (claim != null) 0.12 + 0.2 * stage.rng.nextDouble() else 0.0) }; val sounds = LocalSounds.current
    LaunchedEffect(Unit) { stage.asked() }
    fun answer(text: String, p: Problem = q, guess: Double = 0.0) { if (given != null) return; given = text; if (text == q.answer) sounds.good() else sounds.thud()
        stage.answered(p, text, hints = hints + if (prompted) 1 else 0, guess = guess, look = when (q) { is Sat -> looks(q.ps, others = if (q is TwoInOne) 1 else 0); is Often -> looks(claimed(q, claim, pull)); else -> null }, stage = q.stage, turned = 0.0) }
    fun pick(i: Int) { if (given != null) return; sounds.note(380.0 + 60 * i, 70, 0.14f)
        when (q) { is MatchPair -> { picked = if (i in picked) picked - i else picked + i; if (picked.size == 2) { val t = if (q.arcs) sidesText(picked.map { facing(q.names, it) }) else cornersText(picked.map { q.names[it] }); answer(t, q.heard(t), 1 / 3.0) } }
            is IsIt -> { every = false; picked = if (i in picked) picked - i else picked + i }; else -> Unit } }
    /** The string's end is put on BC, [t] of the way from B. It catches at the middle. */
    fun lay(t: Double) { if (given != null) return; val x = if (abs(t - 0.5) <= FromTop.CATCH) 0.5 else t.coerceIn(0.04, 0.96); if (x == 0.5 && land != 0.5) sounds.note(520.0, 60, 0.12f); land = x }
    val said = given; val dusk = q is MarkLaunch && !q.chart
    val say = if (said != null) told(q, said) else if (every) "Two of them do. Is that 'every' one?" else ask ?: q.say(stage.depth)
    Fair(say, if (said != null) after else if (hints > 0) q.hints[hints - 1] else "", room = true, light = dusk, ground = { if (dusk) Evening() else Dawn(tents = q is Both) }, pad = {
        val nudge = @Composable { if (helps && hints < q.hints.size) Ticket(if (hints == 0) "Nudge" else "More", says = "Give me a nudge") { hints++ } }
        when { said != null -> { Line(q.sum, light = dusk); Go("Go on", onClick = onDone) }
            q is MatchPair -> Tickets { nudge() }
            q is IsIt -> Tickets { Ticket("None match", enabled = picked.isEmpty()) { answer("none", guess = 0.25) }; Go("Done", picked.size >= 2) { if (q.sides.size == 3 && picked.size == 2 && !every) { every = true; prompted = true } else sidesText(picked.map { facing(q.names, it) }).let { answer(it, q.heard(it), 0.25) } }; nudge() }
            q is FromTop && q.ask == FromTop.Ask.WHERE -> { Box(Modifier.heightIn(min = 52.dp), Alignment.Center) { val t = land; if (t == null) Cue("Slide the string down to BC") else Line(when (FromTop.said(t)) { "middle" -> "in the middle"; "near B" -> "nearer B"; else -> "nearer C" }) }; Tickets { Go("It lands here", land != null) { answer(FromTop.said(land!!), guess = 1 / 3.0) }; nudge() } }
            q is Often -> { Tickets { for (t in listOf("always", "sometimes", "never")) Ticket(Often.truthWord(t)) { answer(t, guess = 1 / 3.0) } }; Tickets { nudge() } }
            q is Both -> { for ((i, slip) in slips.withIndex()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { T(if (slips.size == 1) "" else "${i + 1}.", sans(16.sp, Hue.soft, FontWeight.Bold)); for (j in 0 until slots) { if (j > 0) T("and", sans(17.sp, Hue.ink, FontWeight.SemiBold)); Slot(slip[j], if (slots == 2) "°" else " m", at == i to j, "Way ${i + 1}" + if (slots == 2) ", ${if (j == 0) "one" else "the other"} corner" else "") { at = i to j } } }
                val full = slips.filter { s -> s.all { (it.toIntOrNull() ?: 0) > 0 } }; val half = slips.any { s -> s !in full && s.any { it.isNotEmpty() } }
                Tickets { if (slips.size < 3) Ticket("+ another way") { slips = slips + listOf(List(slots) { "" }); at = slips.lastIndex to 0 }; Go("Done", full.isNotEmpty() && !half) { BothCorners.waysText(full.map { s -> s.map { it.toInt() } }).let { answer(it, q.heard(it)) } }; nudge() }
                MathKeys(slips[at.first][at.second], { v -> slips = slips.mapIndexed { i, s -> if (i == at.first) s.mapIndexed { j, old -> if (j == at.second) v.trimStart('0').take(3) else old } else s } }, keys = KEYS, max = 3) }
            else -> Number(typed, { typed = it }, if (q is FromTop && q.ask == FromTop.Ask.FAR) " cm" else "°", lead = if (q is MarkLaunch) q.lead else "", extra = nudge) { answer("$it") } } }) {
        val k by rememberRun(said, stage.still || said == null, if (dusk) 3400 else 1500); val set = rememberGeo(); val names = rememberNames(); val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        when (q) { is Sat -> SignScene(q, picked, land, said, { k }, edge, names, set, ::pick, ::lay)
            is Often -> if (said == null) PullScene(q, claimed(q, claim, pull), { by -> pull = (pull + by).coerceIn(0.0, 1.0) }, names) else CaseScene(q, names)
            is MarkLaunch -> Canvas(Modifier.fillMaxSize().clipToBounds().testTag("ask").semantics { contentDescription = if (dusk) "You ride the train. The lamp stands ${q.m} degrees from the track ahead." else "A straight track, seen from above. At the mark the lamp is ${q.m} degrees from the track ahead. " + if (q.waiting) "The way from the mark to the lamp is as long as the run." else "The way from the launch to the lamp is as long as the run." }) {
                if (!dusk) chartOf(q, said?.toIntOrNull(), if (said == null) 0f else k, names) else if (said == null) riderView(q.m, q.waiting, set) else ride(Line(1.0), q.m, said.toIntOrNull()?.takeIf { it > q.m && it < 172 } ?: q.answer.toDouble().toInt(), q.waiting, k, names) { false } }
            is Both -> Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (said == null) "Two matching ropes, not yet hung." else q.sum }) { if (said == null) loose(q, set, density, Offset(w / 2, h / 2), min(w / 360, h / 190).coerceAtMost(d * 1.1f)) else hungWays(q, k, names, density) } } } }
/** Both questions with more than one way. */
private typealias Problem = org.navgurukul.geometry.kit.Problem

/** The claim's figure at [pull], leaning as this learner's eye needs. */
private fun claimed(q: Often, look: org.navgurukul.geometry.core.learn.Look?, pull: Double): List<P> { val ps = q.says.at(q.says.place(pull)); val by = (look?.tilt ?: 0.0) * 40; val c = centroid(ps); return ps.map { spin(it, c, by) } }

/** Short strokes across a side: sides with the same number of them match. They stand out on any paint. */
internal fun DrawScope.marks(plot: Plot, a: P, b: P, n: Int = 1, color: Color = Hue.mark, at: Double = 0.5, grow: Float = 1f) { if (grow <= 0f) return; val s = plot.at(a); val e = plot.at(b); val d = (e - s).unit(); val u = Offset(d.y, -d.x) * (9.dp.toPx() * grow); val g = 6.5.dp.toPx(); val c = s + (e - s) * at.toFloat()
    for (i in 0 until n) { val p = c + d * (g * (i - (n - 1) / 2f)); drawLine(Color.White, p - u, p + u, 7.dp.toPx(), StrokeCap.Round) }; for (i in 0 until n) { val p = c + d * (g * (i - (n - 1) / 2f)); drawLine(color, p - u, p + u, 3.4f.dp.toPx(), StrokeCap.Round); plot.ink.line(p - u, p + u, 3.dp.toPx()) } }

/** Which side of three points faces point [i]. */
internal fun ends(ps: List<P>, i: Int) = ps[(i + 1) % 3] to ps[(i + 2) % 3]

@Composable
private fun BoxWithConstraintsScope.SignScene(q: Sat, picked: List<Int>, land: Double?, said: String?, k: () -> Float, edge: Color, names: Names, set: GeoSetter, onPick: (Int) -> Unit, onLand: (Double) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val fan = q is FillCorner && said != null; val room = Size(w, if (fan) h * 0.62f else h); val ps = q.ps
    val pad = min(46 * d, room.minDimension * 0.17f); val rest = remember(w, h, fan) { Plot.fit(ps, room, pad) }; val o = remember(rest) { ps.map(rest::at) }; val mid = o.take(3).reduce { a, b -> a + b } / 3f
    val sides = q is MatchPair && q.arcs || q is IsIt; val corners = q is MatchPair && !q.arcs; val slide = q is FromTop && q.ask == FromTop.Ask.WHERE
    /** Where a finger goes for part [i]. */
    fun spot(i: Int): Offset = if (sides) (o[(i + 1) % 3] + o[(i + 2) % 3]) / 2f else if (slide) mix(o[1], o[2], listOf(0.2f, 0.5f, 0.8f)[i]) else o[i] + (mid - o[i]).unit() * (14 * d)
    val live = said == null && (sides || corners || slide)
    fun put(p: Offset) { val v = o[2] - o[1]; onLand((((p - o[1]).x * v.x + (p - o[1]).y * v.y) / v.getDistanceSquared()).toDouble()) }
    Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = told(q) }.finger(onDown = { live }, onMove = { p, _ -> if (slide) put(p) }, onUp = { p, tapped -> if (slide && tapped) put(p) else if (tapped) (0..2).minByOrNull { i -> if (sides) { val (a, b) = o[(i + 1) % 3] to o[(i + 2) % 3]; gapTo(p, a, b) } else (spot(i) - p).getDistance() }?.takeIf { i -> (if (sides) gapTo(p, o[(i + 1) % 3], o[(i + 2) % 3]) else (spot(i) - p).getDistance()) < 46 * d }?.let(onPick) })) {
        val u = density; val plot = Plot.fit(ps, room, pad); val t = k(); if (q is FillCorner && q.life != null) dress(q.life, o, u, plot) else sign(o.take(3), u, edge); for (i in 0..2) plot.block(ps[i], ps[(i + 1) % 3], 3 * u); val tags = ArrayList<Tag>()
        when (q) { is MatchPair -> matchOn(q, plot, picked, said, t, tags); is FillCorner -> fillOn(q, plot, said, t, tags); is IsIt -> isOn(q, plot, picked, said, t, tags); is FromTop -> topOn(q, plot, land, said, t, tags); is TwoInOne -> twoOn(q, plot, said, t, tags) }
        names(plot, names, tags, paper = Hue.peach); if (fan) fanOf(q, said.toIntOrNull() ?: 0, t, Offset(w / 2, h - 20 * u), h * 0.37f - 20 * u, set, u) }
    if (live) for (i in 0..2) QuietSpot(if (sides) "Side ${facing(namesOf(q), i)}" + (if (i in picked) ", chosen" else "") else if (corners) "Corner ${namesOf(q)[i]}" + (if (i in picked) ", chosen" else "") else listOf("On BC, near B", "On BC, in the middle", "On BC, near C")[i], spot(i)) { if (slide) onLand(listOf(0.2, 0.5, 0.8)[i]) else onPick(i) } }
private fun namesOf(q: Sat) = (q as? MatchPair)?.names ?: (q as? IsIt)?.names ?: "ABC"
/** For ears: what the sign shows. */
private fun told(q: Sat) = when (q) { is MatchPair -> if (q.arcs) "Triangle ${q.names}. Corners ${q.names[1]} and ${q.names[2]} wear the same mark." else "Triangle ${q.names}. Sides ${q.side(2)} and ${q.side(1)} wear the same mark."; is FillCorner -> "Triangle ABC. AB and AC match. Corner ${if (q.top) "A" else "B"} is ${q.x} degrees."; is IsIt -> "Triangle ${q.names}. Corner ${q.names[1]} is ${q.b} degrees and corner ${q.names[2]} is ${q.c} degrees."
    is FromTop -> if (q.even) "Triangle ABC. AB and AC match" + (if (q.ask == FromTop.Ask.FAR) ", and BC is ${q.bc} cm." else if (q.ask == FromTop.Ask.HALF) ", and corner A is ${q.apex} degrees." else ".") else "Triangle ABC. AB is ${q.p} cm, AC is ${q.q} cm and BC is ${q.bc} cm."; is TwoInOne -> "Triangle ABC with D on BC. AD, BD and AC match. Corner B is ${q.x} degrees." }

private fun DrawScope.matchOn(q: MatchPair, plot: Plot, picked: List<Int>, said: String?, t: Float, tags: MutableList<Tag>) { val ps = q.ps; val (a, b, c) = ps; val m = (b + c) / 2.0; val done = said != null; val end = part(t, 0.75f, 1f)
    if (q.arcs || done && end > 0) for (i in 1..2) { val (x, y) = ends(ps, i); corner(plot, x, ps[i], y, if (done) Hue.same else Hue.mark, 2, size = 30.dp) }
    if (!q.arcs) for (i in picked) { val (x, y) = ends(ps, i); if (!done || i == 0) corner(plot, x, ps[i], y, Hue.soft, 1, size = 34.dp) }
    if (!q.arcs || done && end > 0) { marks(plot, a, b, grow = if (q.arcs) end else 1f); marks(plot, a, c, grow = if (q.arcs) end else 1f) }
    if (q.arcs) for (i in picked) { val (x, y) = ends(ps, i); if (!done || i == 0) side(plot, x, y, Hue.soft, 6.dp) }
    if (done) { val f = part(t, 0f, 0.8f); val to = m + (b - m) * (1 - 2.0 * f); if (f > 0) { drawPath(pathOf(listOf(plot.at(a), plot.at(m), plot.at(to))), Hue.half.copy(alpha = 0.30f)); drawPath(pathOf(listOf(plot.at(a), plot.at(m), plot.at(to))), Hue.half, style = Stroke(2 * density)); side(plot, a, m, Hue.half, 2.dp, dash = true) } }
    for (i in 0..2) tags += name("${q.names[i]}", ps[i], if (done && i > 0) Hue.same else Hue.ink) }

private fun DrawScope.fillOn(q: FillCorner, plot: Plot, said: String?, t: Float, tags: MutableList<Tag>) { val ps = q.ps; val (a, b, c) = ps; val done = said != null; val known = if (q.top) 0 else 1; val ask = if (q.top) 1 else 0
    for (i in 0..2) { val (x, y) = ends(ps, i); if (i == known || i == ask || done) corner(plot, x, ps[i], y, if (i == 0) Hue.odd else Hue.same, if (i == 0) 1 else 2, size = 32.dp) }; marks(plot, a, b); marks(plot, a, c); val text = listOf("${q.apex}°", "${q.base}°", "${q.base}°")
    for (i in 0..2) { val (x, y) = ends(ps, i); if (i == known || done && t > 0.4f) tags += inCorner(text[i], x, ps[i], y, color = if (i == 0) Hue.ink else Hue.same, size = 19f, key = "f$i") else if (i == ask) tags += inCorner("?", x, ps[i], y, color = Hue.mark, size = 23f, key = "f$i") } }

/** Three corners laid side by side on a straight edge. They must fill half a turn: no gap, nothing below the edge. */
internal fun DrawScope.fanOf(q: FillCorner, said: Int, t: Float, foot: Offset, room: Float, set: GeoSetter, u: Float) { val ds = if (q.top) listOf(said, q.x, said) else listOf(q.x, said, q.x); val sum = ds.sum(); /* What does not fit hangs below the edge: leave it room. */ val dip = sinOf((sum - 180.0).coerceIn(0.0, 90.0)).toFloat(); val r = min(88 * u, room / (1 + dip)); val at = foot - Offset(0f, r * dip); val cs = if (q.top) listOf(Hue.same, Hue.odd, Hue.same) else listOf(Hue.same, Hue.odd, Hue.same); val show = min(360.0, sum.toDouble()) * ease(t); val names = ArrayList<Pair<String, Offset>>()
    drawLine(Hue.ink, at - Offset(r + 26 * u, 0f), at + Offset(r + 26 * u, 0f), 3 * u, StrokeCap.Round); var from = 0.0
    for (i in 0..2) { val by = min(ds[i].toDouble(), show - from); if (by <= 0) break; val over = from + by > 180.01; val p = wedge(at, from, by, r); drawPath(p, (if (over) Hue.bad else cs[i]).copy(alpha = 0.30f)); drawPath(p, if (over) Hue.bad else cs[i], style = Stroke(2 * u)); names += "${ds[i]}°" to at + ray(from + by / 2) * (r * if (by < 24) 1.22f else 0.66f); from += ds[i] }
    if (t >= 1f && sum < 180) drawPath(wedge(at, sum.toDouble(), 180.0 - sum, r), Hue.bad, style = Stroke(2 * u, pathEffect = dash(5 * u, 5 * u))); if (t > 0.6f) for ((s, p) in names) tag(set, s, p, u, size = 14f) }

private fun DrawScope.isOn(q: IsIt, plot: Plot, picked: List<Int>, said: String?, t: Float, tags: MutableList<Tag>) { val ps = q.ps; val done = said != null; val same = (0..2).filter { facing(q.names, it) in q.sides }
    for (i in 0..2) { val (x, y) = ends(ps, i); if (i > 0 || done) corner(plot, x, ps[i], y, if (done && i in same) Hue.same else if (i == 1) Hue.left else if (i == 2) Hue.right else Hue.odd, if (done && i in same) 2 else 1, size = 32.dp) }
    for (i in 0..2) { val (x, y) = ends(ps, i); if (done && i in same) { side(plot, x, y, Hue.same, 7.dp); marks(plot, x, y, grow = part(t, 0.4f, 0.9f)) } else if (!done && i in picked) { side(plot, x, y, Hue.mark, 8.dp); marks(plot, x, y) } }
    for (i in 0..2) { val (x, y) = ends(ps, i); tags += name("${q.names[i]}", ps[i]); if (i > 0 || done) tags += inCorner("${q.deg[i]}°", x, ps[i], y, color = Hue.ink, size = 18f, key = "i$i") } }

private fun DrawScope.topOn(q: FromTop, plot: Plot, put: Double?, said: String?, t: Float, tags: MutableList<Tag>) { val ps = q.ps; val (a, b, c) = ps; val u = density; val land = q.land(ps); val where = q.ask == FromTop.Ask.WHERE; val j = q.line.ordinal
    if (q.even) { marks(plot, a, b); marks(plot, a, c); if (q.ask == FromTop.Ask.HALF) { corner(plot, b, a, c, Hue.odd, 1, size = 30.dp); tags += inCorner("${q.apex}°", b, a, c, color = Hue.ink, size = 18f) }; if (q.ask == FromTop.Ask.FAR || where) tags += onSide("${q.bc} cm", b, c, away = a) } else { tags += onSide("${q.p} cm", a, b, away = c); tags += onSide("${q.q} cm", a, c, away = b); tags += onSide("${q.bc} cm", b, c, away = a) }
    if (where) { val m = plot.at((b + c) / 2.0); drawCircle(Hue.ink, 6 * u, m); drawCircle(Color.White, 4.2f * u, m)
        // The learner's own string: in the hand first, and still there, paler, when the true one falls.
        val from = plot.at(a); val end = if (put != null) mix(plot.at(b), plot.at(c), put.toFloat()) else from + (plot.at(centroid(ps)) - from).unit() * (40 * u); if (said == null) stringOf(j, from, end, u) else drawLine(Hue.soft.copy(alpha = 0.55f), from, end, 2.4f * u, StrokeCap.Round)
        drawCircle(Color.White, 13 * u, end); drawCircle(if (said == null) STRINGS[j] else Hue.soft, 10 * u, end, style = Stroke(3 * u)); if (said == null) drawCircle(STRINGS[j], 4 * u, end); plot.ink.line(from, end, 3 * u); plot.ink.dot(end, 14 * u) }
    val fall = if (said != null) part(t, 0f, 0.6f) else if (where) 0f else 1f; if (fall > 0) { val shown = if (!where && said == null) 0.62f else fall; val e = mix(plot.at(a), plot.at(land), shown); stringOf(j, plot.at(a), e, u); plot.ink.line(plot.at(a), e, 3 * u) }
    if (said != null && t > 0.6f) { drawCircle(Color.White, 7 * u, plot.at(land)); drawCircle(STRINGS[j], 5 * u, plot.at(land)); if (q.line == Line3.SQUARE || q.even) corner(plot, b, land, a, Hue.square, size = 14.dp); if (q.line == Line3.HALF || q.even) { corner(plot, b, a, land, Hue.half, 1, size = 24.dp, fill = false); corner(plot, land, a, c, Hue.half, 1, size = 24.dp, fill = false) } }
    tags += name("A", a); tags += name("B", b, Hue.left); tags += name("C", c, Hue.right) }

private fun DrawScope.twoOn(q: TwoInOne, plot: Plot, said: String?, t: Float, tags: MutableList<Tag>) { val (a, b, c, e) = q.ps; val at = mapOf('A' to a, 'B' to b, 'C' to c, 'D' to e); fun three(n: String) = Triple(at.getValue(n[0]), at.getValue(n[1]), at.getValue(n[2]))
    corner(plot, a, b, e, Hue.same, 1, size = 34.dp); val steps = if (said == null) emptyList() else q.steps.filterIndexed { i, _ -> t > (i + 0.5f) / (q.steps.size + 0.5f) }; val (x, y, z) = three(q.ask.corner)
    if (steps.none { it.first == q.ask.corner }) corner(plot, x, y, z, Hue.mark, 1, size = 26.dp)
    for ((n, _) in steps) { val (f, g, i) = three(n); corner(plot, f, g, i, if (n == "BAD") Hue.same else if (n == q.ask.corner) Hue.mark else Hue.left, if (n == "BAD") 1 else 2, size = if (n == "BAC") 24.dp else 32.dp) }
    side(plot, a, e, Hue.ropeDark, 6.dp); marks(plot, b, e); marks(plot, a, e); marks(plot, a, c); tags += inCorner("${q.x}°", a, b, e, color = Hue.ink, size = 18f); if (steps.none { it.first == q.ask.corner }) tags += inCorner("?", x, y, z, color = Hue.mark, size = 23f, key = "ask"); for ((n, v) in steps) { val (f, g, i) = three(n); tags += inCorner("$v°", f, g, i, color = Hue.ink, size = 16f, key = n) }
    for ((n, p) in at) tags += name("$n", p) }

/** The marks and measures that a claim is about. The "if" wears marks; what the claim says about the rest can be read off. */
private fun DrawScope.claimOn(s: Says, plot: Plot, o: List<P>, tags: MutableList<Tag>, id: String, arc: androidx.compose.ui.unit.Dp = 28.dp, text: Float = 17f) { val u = density; val n = o.size; fun next(i: Int) = o[(i + 1) % n]
    fun last(i: Int) = o[(i + n - 1) % n]
    fun arc(i: Int, count: Int) = corner(plot, next(i), o[i], last(i), if (count == 2) Hue.same else Hue.odd, count, size = arc)
    fun degrees(i: Int, size: Float = text) { tags += inCorner("${angle(next(i), o[i], last(i)).roundToInt()}°", next(i), o[i], last(i), color = Hue.ink, size = size, key = "$id-d$i") }
    fun long(i: Int, a: P, b: P, away: P) { tags += onSide("${(a far b).roundToInt()} cm", a, b, away = away, size = 16f, key = "$id-l$i") }
    when (s) { Says.CORNERS_BACK -> { arc(1, 2); arc(2, 2); for (i in 0..2) { val (a, b) = ends(o, i); long(i, a, b, o[i]) } }; Says.PAIR_WIDE -> { arc(1, 2); arc(2, 2); degrees(1); degrees(2) }
        Says.THREE_TWO -> for (i in 0..2) { val (a, b) = ends(o, i); marks(plot, a, b); long(i, a, b, o[i]) }; Says.ONE_WIDE, Says.SIDES_FRONT -> { marks(plot, o[0], o[1]); marks(plot, o[0], o[2]); for (i in 0..2) { arc(i, 1); degrees(i) } }
        Says.FOUR -> for (i in o.indices) { marks(plot, o[i], next(i)); arc(i, 1); degrees(i) }
        Says.MIDDLE -> { val (a, b, c) = o; val f = foot(a, b, c); val m = plot.at((b + c) / 2.0); corner(plot, b, f, a, Hue.square, size = 14.dp); stringOf(1, plot.at(a), plot.at(f), u); plot.ink.line(plot.at(a), plot.at(f), 3 * u); drawCircle(Hue.ink, 6 * u, m); drawCircle(Color.White, 4.2f * u, m); drawCircle(STRINGS[1], 3.4f * u, plot.at(f)); long(1, b, f, a); long(2, f, c, a) } }
    if (n == 3) for ((i, l) in "ABC".withIndex()) tags += name("$l", o[i], key = "$id-$l") }

/** A figure that keeps its "if" while a finger pulls it about. What the claim says about it is measured live. */
@Composable
private fun BoxWithConstraintsScope.PullScene(q: Often, ps: List<P>, onPull: (Double) -> Unit, names: Names) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = q.says; val holds = s.holds(ps)
    val view = remember(q) { val all = (0..20).flatMap { s.at(it / 20.0).let { p -> val c = centroid(p); p.map { x -> x - c } } }; val r = all.maxOf { it.len }; Span(P(-r, -r), P(r, r)) }
    Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = "A figure to pull. ${s.iff.replace("'", "")} ${if (holds) "Here it holds: " else "Here it fails: "}${s.then}" }.finger({ true }, { _, by -> onPull(by.x / (w * 0.8)) }, { p, tapped -> if (tapped) onPull(if (p.x > w / 2) 0.12 else -0.12) })) { val u = density; val c = centroid(ps); val o = ps.map { it - c }; val plot = Plot.fit(view, size, 34 * u); sign(o.map(plot::at), u, EDGES[if (s.four) 2 else 0]); for (i in o.indices) plot.block(o[i], o[(i + 1) % o.size], 3 * u); val tags = ArrayList<Tag>()
        claimOn(s, plot, o, tags, "p"); names(plot, names, tags, paper = Hue.peach)
        // Arrows at both edges, clear of the figure: it can be pulled either way.
        for (x in listOf(-1f, 1f)) { val p = Offset(size.width / 2 + x * (size.width / 2 - 12 * u), size.height / 2); drawCircle(Color.White.copy(alpha = 0.7f), 15 * u, p - Offset(x * 5 * u, 0f)); drawLine(Hue.mark, p - Offset(x * 13 * u, 0f), p, 3 * u, StrokeCap.Round); drawPath(pathOf(listOf(p + Offset(x * 4 * u, 0f), p + Offset(-x * 4 * u, -6 * u), p + Offset(-x * 4 * u, 6 * u))), Hue.mark) } }
    QuietSpot("Pull it to the right", Offset(w * 0.8f, h / 2)) { onPull(0.12) }; QuietSpot("Pull it to the left", Offset(w * 0.2f, h / 2)) { onPull(-0.12) } }

/** Why it is so: some of its figures side by side, each measured, each saying whether the claim holds there. */
@Composable
private fun BoxWithConstraintsScope.CaseScene(q: Often, names: Names) { val s = q.says; val set = rememberGeo(); val all = remember(q) { s.cases.mapIndexed { i, t -> val p = s.at(t); val c = centroid(p); p.map { spin(it - c, P.O, listOf(-9.0, 12.0, 172.0)[i]) } } }
    Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = "${all.size} of its figures. " + all.joinToString(" ") { if (s.holds(it)) "It holds." else "It fails." } }) { val u = density; val few = all.size == 2; val rows = 2; val cw = if (few) size.width else size.width / 2; val ch = min(size.height / rows, 250 * u); val top = (size.height - ch * rows) / 2; val foot = 34 * u
        fun wide(p: List<P>) = p.maxOf { it.x } - p.minOf { it.x }
        fun tall(p: List<P>) = p.maxOf { it.y } - p.minOf { it.y }
        val k = min((cw - (if (few) 110 else 60) * u) / all.maxOf(::wide).toFloat(), (ch - foot - 52 * u) / all.maxOf(::tall).toFloat())
        for ((i, p) in all.withIndex()) { val mid = P((p.maxOf { it.x } + p.minOf { it.x }) / 2, (p.maxOf { it.y } + p.minOf { it.y }) / 2); val at = if (few) Offset(cw / 2, top + ch * i + (ch - foot) / 2) else Offset(if (i == 2) size.width / 2 else cw * (i % 2 + 0.5f), top + ch * (i / 2) + (ch - foot) / 2); val o = p.map { it - mid }; val plot = plotAt(at, k, size.width, size.height); sign(o.map(plot::at), u, EDGES[if (s.four) 2 else 0], w = 4f); for (j in o.indices) plot.block(o[j], o[(j + 1) % o.size], 3 * u); val tags = ArrayList<Tag>()
            claimOn(s, plot, o, tags, "c$i", arc = if (few) 22.dp else 16.dp, text = 15f); val ok = s.holds(p); val y = at.y + tall(p).toFloat() * k / 2 + 40 * u; plot.ink.line(Offset(at.x - 50 * u, y), Offset(at.x + 50 * u, y), 13 * u); names(plot, names, tags, paper = Hue.peach); tag(set, if (ok) "it holds" else "it fails", Offset(at.x + 12 * u, y), u, if (ok) Hue.same else Hue.mark, size = 17f)
            val v = Offset(at.x - 38 * u, y); val col = if (ok) Hue.same else Hue.mark; if (ok) { drawLine(col, v + Offset(-6 * u, 0f), v + Offset(-2 * u, 5 * u), 3 * u, StrokeCap.Round); drawLine(col, v + Offset(-2 * u, 5 * u), v + Offset(7 * u, -6 * u), 3 * u, StrokeCap.Round) } else for (x in listOf(-1f, 1f)) drawLine(col, v + Offset(-5.5f * u * x, -5.5f * u), v + Offset(5.5f * u * x, 5.5f * u), 3 * u, StrokeCap.Round) } } }

/** The thing a story is about, drawn as itself. */
private fun DrawScope.dress(life: Life, o: List<Offset>, u: Float, plot: Plot) { val (a, b, c) = o; when (life) {
    Life.SHOP -> { beam(a, u, plot, posts = false); drawPath(pathOf(listOf(a, b, c)), Hue.cream.copy(alpha = 0.5f)); rope(b, a, u); rope(c, a, u); signBar(b, c, u, dot = false); clip(a, u) }
    Life.BUILD -> { val wall = min(34 * u, size.height - b.y); drawRect(Color(0xFFE2C28F), b + Offset(16 * u, 0f), Size(c.x - b.x - 32 * u, wall)); drawPath(pathOf(listOf(a, b, c)), Hue.cream); timber(b, c, 9 * u, Color(0xFFA8743C), u); timber(b, a, 13 * u, Color(0xFFC8553D), u); timber(c, a, 13 * u, Color(0xFFC8553D), u) }
    Life.FARM -> { val y = b.y + 7 * u; drawLine(Color(0xFF5E9B3A), Offset(0f, y), Offset(size.width, y), 12 * u); drawLine(Color(0xFF8CC657), Offset(0f, y - 4 * u), Offset(size.width, y - 4 * u), 3 * u); drawPath(pathOf(listOf(a, b, c)), Hue.cream.copy(alpha = 0.6f)); timber(b, a, 11 * u, Color(0xFFA8743C), u); timber(c, a, 11 * u, Color(0xFFA8743C), u); clip(a, u) }
    Life.SPORT -> { sign(o.take(3), u, EDGES[1]); val x = min(b.x, c.x) - 3 * u; val foot = max(b.y, c.y) + 70 * u; val top = min(b.y, c.y) - 14 * u; timber(Offset(x, foot), Offset(x, top), 8 * u, Color(0xFF8F98A3), u); drawCircle(Hue.brass, 6 * u, Offset(x, top)); plot.ink.line(Offset(x, foot), Offset(x, top), 5 * u) }
    else -> sign(o.take(3), u, Color(0xFFB4702C), fill = Color(0xFFF9E3B8)) } }

/** Before a both-ways question is answered nothing is hung: only the parts lie there. */
private fun DrawScope.loose(q: Q, set: GeoSetter, u: Float, c: Offset, k: Float) { fun at(x: Float, y: Float) = c + Offset(x * k, y * k)
    val pg = page()
    rope(at(-140f, -52f), at(-20f, -72f), u); rope(at(-130f, -14f), at(-10f, -34f), u); marks(pg, at(-140f, -52f).page(), at(-20f, -72f).page()); marks(pg, at(-130f, -14f).page(), at(-10f, -34f).page())
    when (q) { is BothCorners -> { signBar(at(-120f, 54f), at(20f, 34f), u); val v = at(74f, 46f); val r = 78 * k; drawPath(wedge(v, 20.0, q.x.toDouble(), r), Hue.odd.copy(alpha = 0.28f)); drawPath(wedge(v, 20.0, q.x.toDouble(), r), Hue.odd, style = Stroke(2.4f * u)); tag(set, "${q.x}°", v + ray(20.0 + q.x / 2.0) * (r * if (q.x < 30) 1.2f else 0.6f), u, size = 20f) }
        is BothSides -> { signBar(at(-120f, 54f), at(20f, 34f), u); tag(set, "${q.p} m", at(96f, -34f), u, size = 21f, edge = Hue.left); tag(set, "${q.q} m", at(96f, 26f), u, size = 21f, edge = Hue.right) }; else -> Unit } }
/** All the ways it can hang, side by side and drawn true. */
private fun DrawScope.hungWays(q: Q, t: Float, names: Names, u: Float) { data class Way(val ps: List<P>, val top: String, val ends: String, val told: Int?, val sides: List<String>)
    val ways = when (q) { is BothCorners -> q.all.mapIndexed { i, w -> val top = if (i == 0) q.x else 180 - 2 * q.x; Way(iso(top.toDouble()), "$top°", "${(180 - top) / 2}°", i, emptyList()) }; is BothSides -> listOf(q.p to q.q, q.q to q.p).map { (a, b) -> Way(iso(2 * halfTop(a.toDouble(), b.toDouble())), "", "", null, listOf("$a", "$b")) }; else -> emptyList() }
    // One below the other, on two beams, and to one scale: the same rope is the same length in both.
    fun wide(p: Way) = p.ps.maxOf { it.x } - p.ps.minOf { it.x }
    fun deep(p: Way) = p.ps.maxOf { it.y } - p.ps.minOf { it.y }
    val over = 82 * u; val free = size.height - ways.size * over; val s = min(1.5f * u, min((size.width - 120 * u) / ways.maxOf(::wide).toFloat(), free / ways.sumOf(::deep).toFloat())); val air = (free - s * ways.sumOf(::deep).toFloat()).coerceAtLeast(0f) / (ways.size + 1); var top = air * 0.6f
    for ((i, way) in ways.withIndex()) { val a = Offset(size.width / 2, top + 40 * u); top += over + s * deep(way).toFloat() + air; val k = part(t, i * 0.4f, i * 0.4f + 0.6f); if (k <= 0) continue; val plot = plotAt(a, s, size.width, size.height); val ps = way.ps.map { it - way.ps[0] }.map { spin(it, P.O, 9.0 * (1 - k) * sin(k * 9)) }; val o = ps.map(plot::at)
        beam(a, u, plot, posts = i == 0); val lit = way.told; corner(plot, ps[1], ps[0], ps[2], if (lit == 0) Hue.mark else Hue.odd, 1, size = 26.dp); corner(plot, ps[0], ps[1], ps[2], if (lit == 1) Hue.mark else Hue.same, 2, size = 26.dp); corner(plot, ps[0], ps[2], ps[1], Hue.same, 2, size = 26.dp); rope(o[1], o[0], u); rope(o[2], o[0], u); signBar(o[1], o[2], u, w = 11f); clip(o[0], u); for (j in 0..2) plot.block(ps[j], ps[(j + 1) % 3], 5 * u); marks(plot, ps[0], ps[1]); marks(plot, ps[0], ps[2]); val tags = ArrayList<Tag>()
        if (way.top.isNotEmpty()) { tags += inCorner(way.top, ps[1], ps[0], ps[2], color = Hue.ink, size = 16f, key = "t$i"); tags += inCorner(way.ends, ps[0], ps[1], ps[2], color = Hue.ink, size = 16f, key = "l$i"); tags += inCorner(way.ends, ps[0], ps[2], ps[1], color = Hue.ink, size = 16f, key = "r$i") } else { tags += onSide("${way.sides[0]} m", ps[0], ps[1], away = ps[2], key = "a$i"); tags += onSide("${way.sides[0]} m", ps[0], ps[2], away = ps[1], key = "b$i"); tags += onSide("${way.sides[1]} m", ps[1], ps[2], away = ps[0], key = "c$i") }
        names(plot, names, tags, paper = Hue.peach) } }

/** The track, the mark and the lamp, all true. After an answer the stretch of track swings about the drone's place, onto the way to the lamp. */
internal fun DrawScope.chartOf(q: MarkLaunch, said: Int?, t: Float, names: Names) { val u = density; val line = Line(1.0); val s = said?.takeIf { it > q.m && it < 172 }; val truth = q.answer.toDouble(); val m = P(0.0, line.place(q.m.toDouble())); val lamp = P(1.0, 0.0); val end = P(0.0, line.place(s?.toDouble() ?: truth))
    val far = if (said == null) P(0.0, max(0.3, line.place(truth) + 0.2)) else P(0.0, max(0.3, end.y + 0.2)); val plot = Plot.fit(listOf(m - P(0.0, 0.2), lamp, far), size, 34 * u); val a = plot.at(m); val l = plot.at(lamp)
    track(a.x, size.height, 0f, u); plot.block(m, P(0.0, far.y + 9), 12 * u); corner(plot, P(0.0, m.y + 1), m, lamp, Hue.left, 1, size = 38.dp); side(plot, m, lamp, Hue.ink, 2.4.dp, dash = true); val tags = arrayListOf<Tag>(inCorner("${q.m}°", P(0.0, m.y + 1), m, lamp, color = Hue.ink, size = 18f, key = "m"))
    if (s != null) { val b = plot.at(end); corner(plot, P(0.0, end.y + 1), end, lamp, Hue.right, 1, size = 32.dp); side(plot, end, lamp, Hue.ink, 2.4.dp, dash = true); tags += inCorner("$s°", P(0.0, end.y + 1), end, lamp, color = Hue.ink, size = 18f, key = "s"); tags += inCorner("${s - q.m}°", m, lamp, end, color = Hue.ink, size = 15f, key = "l")
        val pivot = if (q.waiting) a else b; val tip = if (q.waiting) b else a; val by = turnBetween(tip - pivot, l - pivot).toFloat() * part(t, 0.1f, 0.85f); val v = tip - pivot; val r = by * 0.0174533f; val now = pivot + Offset(v.x * kotlin.math.cos(r) - v.y * kotlin.math.sin(r), v.x * kotlin.math.sin(r) + v.y * kotlin.math.cos(r)); drawLine(Hue.mark.copy(alpha = 0.4f), pivot, tip, 5.4f * u, StrokeCap.Round); drawLine(Color.White, pivot, now, 9 * u, StrokeCap.Round); drawLine(Hue.mark, pivot, now, 5.4f * u, StrokeCap.Round); drawCircle(Hue.mark, 6 * u, now)
        // It fits only if the run and the flight are the same length: then, and only then, they wear the same mark.
        if (s.toDouble() == truth && t > 0.9f) { marks(plot, m, end, color = Hue.ink); marks(plot, if (q.waiting) m else end, lamp, color = Hue.ink) } }
    else { // The figure as it must be, with the corner still to find.
        val b = plot.at(end); val hub = if (q.waiting) a else b; for ((c, k) in listOf(Color.White to 9f, Hue.mark to 5.4f)) { drawLine(c, a, b, k * u, StrokeCap.Round); drawLine(c, hub, l, k * u, StrokeCap.Round) }; if (q.waiting) side(plot, end, lamp, Hue.ink, 2.4.dp, dash = true); marks(plot, m, end, color = Hue.ink); marks(plot, if (q.waiting) m else end, lamp, color = Hue.ink); corner(plot, P(0.0, end.y + 1), end, lamp, Hue.right, 1, size = 32.dp)
        tags += inCorner(if (said == null) "?" else "${q.answer}°", P(0.0, end.y + 1), end, lamp, color = if (said == null) Hue.mark else Hue.ink, size = if (said == null) 23f else 18f, key = "s"); tags += near("mark", m, 180.0, Hue.left, key = "wm"); tags += near(if (q.waiting) "train" else "launch", end, 180.0, Hue.right, key = "wl") }
    if (said == null) train(if (q.waiting) plot.at(end) else a, u) else { drawCircle(Color.White, 8 * u, a); drawCircle(Hue.left, 6 * u, a) }; lamp(l, u, true); names(plot, names, tags, paper = Hue.peach) }

/** Rails and sleepers at [x], from [from] up to [to]. */
internal fun DrawScope.track(x: Float, from: Float, to: Float, u: Float, dark: Boolean = false) { val wood = if (dark) Color(0xFF6B5A4C) else Color(0xFFA58468); val steel = if (dark) Color(0xFFC9D2DA) else Color(0xFF5A6472); var y = from; while (y > to) { drawLine(wood, Offset(x - 10 * u, y), Offset(x + 10 * u, y), 3.6f * u); y -= 11 * u }; for (s in listOf(-5.5f, 5.5f)) drawLine(steel, Offset(x + s * u, from), Offset(x + s * u, to), 2.2f * u) }
/** The train from above, its nose at [at], running up. */
internal fun DrawScope.train(at: Offset, u: Float, cars: Int = 2) { for (i in cars - 1 downTo 0) { val y = at.y + (i * 27 + 1) * u; val r = androidx.compose.ui.geometry.CornerRadius(5 * u); drawRoundRect(Color(0x40000000), Offset(at.x - 7 * u, y + 2 * u), Size(17 * u, 25 * u), r); drawRoundRect(if (i == 0) Hue.bar else Color(0xFF3F6FB5), Offset(at.x - 8.5f * u, y), Size(17 * u, 25 * u), r); drawRoundRect(Color(0xFFFFE9B0), Offset(at.x - 5 * u, y + (if (i == 0) 4 else 8) * u), Size(10 * u, 6 * u), androidx.compose.ui.geometry.CornerRadius(2 * u)) } }
/** A lamp on a post, with its light. */
internal fun DrawScope.lamp(at: Offset, u: Float, lit: Boolean) { if (lit) drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xE6FFE27A), Color(0x55FFD04A), Color(0x00FFD04A)), at, 34 * u), 34 * u, at); drawLine(Color(0xFF3A3350), at, at + Offset(0f, 22 * u), 3 * u, StrokeCap.Round); drawCircle(Color(0xFF3A3350), 8 * u, at); drawCircle(if (lit) Color(0xFFFFD84D) else Color(0xFF8A86A0), 6 * u, at) }
