package org.navgurukul.geometry.g06

import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Board
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.display
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** Something that breaks one wrong rule, then one fresh shape with nobody helping. */
@Composable internal fun Mend(stage: Stage, bug: String) { var ready by remember { mutableStateOf(false) }
    if (ready) { val p = remember { Makes.revealing(bug, stage.rng, stage.pose()) }; Question(stage, p, "Keep this") { stage.done(Keepsake(KEEP.getValue(bug), when (bug) { ANY_ORDER -> "△ABC = △BCA = △ACB"; REGULAR_ONLY -> "closed + straight + 6 sides"; SKIPS_INNER -> "5 outward + 1 inward = 6 corners"; else -> "closed + straight + 3 sides" })) }; return }
    val on = { ready = true }
    when (bug) { NEEDS_LEVEL -> Window(stage, "Does this one look wrong? ", on); NEEDS_FAT -> Press(stage, on); NEEDS_MATCH -> MatchThem(stage, on); POINTS_DO -> TwoCorners(stage, on); GAP_FINE -> Dye(stage, on); REGULAR_ONLY -> StillSix(stage, on); SKIPS_INNER -> RoundTheRoom(stage, onNext = on); else -> CrossedPath(stage, on) } }
private val KEEP = mapOf(NEEDS_LEVEL to "Turn it any way you like: the shape and its name stay the same.", NEEDS_FAT to "Thin is fine. Only 'flat' ends a triangle.", NEEDS_MATCH to "The three sides need not match. They only need to be 'three', 'straight' and 'closed'.", POINTS_DO to "A soft corner is a 'bend'. Bent edges make no triangle.", GAP_FINE to "Any gap, and nothing is held in: the edge is not 'closed'.", REGULAR_ONLY to "Six straight sides, closed: a 'hexagon', neat or not.", SKIPS_INNER to "Count a corner wherever the edge 'turns', outward or inward.", ANY_ORDER to "Name a shape in the order you would 'walk' its corners.")

// needs-fat: squeeze it, and look for the moment the tape changes.
@Composable private fun Press(stage: Stage, onNext: () -> Unit) { var t by remember { mutableFloatStateOf(0f) }; var thin by remember { mutableStateOf(false) }; var ended by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val now = t > 0.992f; LaunchedEffect(now) { if (now) { ended = true; sound.thud() } }; if (t > 0.88f) thin = true
    Table(when { now -> "'Flat': nothing is inside now, and the tape is empty."; ended -> "Open it a hair, and all three pieces are back."; t < 0.05f -> "Squeeze this triangle thin. Watch the tape: when does it change?"; t < 0.7f -> "Not yet. Thinner!"; else -> "A needle, and still the 'same' tape. Go on." }, pad = { Slide(t, "squeeze", "The press") { t = it }; MainButton("I see", onNext, enabled = ended && thin) }) { Squeeze(t); Tape(if (now) Printed(emptyList()) else pressed(t).tape()); if (now) Words(Lit.OFF, Lit.OFF, Lit.OFF) else Words(Lit.ON, Lit.ON, Lit.ON, joined = "triangle") } }

// needs-match: make the sides match by eye, then spoil it.
@Composable private fun MatchThem(stage: Stage, onNext: () -> Unit) { var fig by remember { mutableStateOf(Figure.of("ABC", P(-110, -84), P(100, -70), P(-52, 40))) }; var moved by remember { mutableStateOf(false) }; var beat by remember { mutableIntStateOf(0) }; var close by remember { mutableStateOf(false) }; val sound = LocalSounds.current
    val q = fig.ps("ABC"); val s = List(3) { q[it] far q[(it + 1) % 3] }; val sorted = s.sorted(); val lo = s.indices.minBy { s[it] }; val hi = s.indices.maxBy { s[it] }; val gap = min(0.14, stage.gap(Sense.LENGTH, 100.0) / 100); val apart = beat == 1 && sorted[1] > sorted[0] * (1 + gap) && sorted[2] > sorted[1] * (1 + gap * 0.8) && area(q) > 700
    var spoiled by remember { mutableStateOf(false) }; LaunchedEffect(apart) { if (apart && !spoiled) { spoiled = true; sound.good() } }
    Table(when { beat == 0 && !moved -> "Pull a corner until all three sides 'match'."; beat == 0 -> "The bars below are its three sides. Do they match?"; spoiled -> "No two sides match now, and the tape is still the 'same'."; close -> "Close enough to call it a match! Now pull until 'no two' sides match."; else -> "Not quite: look at the bars. Now pull until 'no two' match." }, pad = { if (beat == 0) MainButton("They match", { close = stage.estimated(Sense.LENGTH, s[min(lo, hi)], s[max(lo, hi)]) && sorted[0] > 0.9 * sorted[2]; beat = 1 }, enabled = moved) else MainButton("I see", onNext, enabled = spoiled) }) {
        // Each side wears the colour of its own bar.
        val colors = listOf(Shop.madder, Shop.teal, Shop.indigo)
        Box(Modifier.fillMaxWidth().tall(286)) { Board(fig, { n -> val p = n.ps("ABC"); if (area(p) > 300) { fig = n; moved = true } }, view = Span(P(-158, -140), P(158, 140)), letters = emptyList(), color = Shop.brassDark, fill = Shop.card.copy(alpha = 0.94f), ink = Shop.ink, paper = Shop.wood, says = "A triangle to pull", under = { wood(Rect(Offset.Zero, size)) },
            extra = { plot -> val c = fig.ps("ABC"); for (i in 0..2) drawLine(colors[i], plot.at(c[i]), plot.at(c[(i + 1) % 3]), 11.dp.toPx()) }) }
        Canvas(Modifier.fillMaxWidth().height(54.dp).semantics { contentDescription = "The three sides, laid next to each other: " + s.joinToString(", ") { "${Math.round(it)}" } }) { s.forEachIndexed { i, l -> val y = (9 + 18 * i).dp.toPx(); drawLine(colors[i], Offset(4.dp.toPx(), y), Offset(4.dp.toPx() + bar(l, size.width), y), 11.dp.toPx()) }
            // A thread hangs where the shortest one ends, so what is left over can be seen.
            val x = 4.dp.toPx() + bar(sorted[0], size.width); drawLine(Shop.ink, Offset(x, 0f), Offset(x, size.height), 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))) }
        Tape(Edge(q).tape()); if (beat == 1) WordsOf(Edge(q).tape(), "triangle") } }

/** The longest side there can be here fills the width. */
private fun androidx.compose.ui.unit.Density.bar(l: Double, wide: Float) = min(wide - 8.dp.toPx(), (l * (wide - 8.dp.toPx()) / 425).toFloat())

// three-points-do: two corners under two glasses, one lever.
@Composable private fun TwoCorners(stage: Stage, onNext: () -> Unit) { var t by remember { mutableFloatStateOf(0f) }; val left = remember { stage.rng.nextBoolean() }; var pick by remember { mutableStateOf<Boolean?>(null) }; val sound = LocalSounds.current; val zoom = exp(ln(14f) * t); val near = t > 0.6f; var been by remember { mutableStateOf(false) }; if (near) been = true
    val sharp = remember { tri(60.0, 60.0).let { e -> val c = e.middle; e.map { it - c } } }; val soft = remember { Edge(sharp.ps, soft = mapOf(0 to 9.0, 1 to 9.0, 2 to 9.0)) }; val weave = rememberWeave(Shop.teal)
    Table(when { !been -> "Two shapes with three points each. Go close to their top corners."; pick == null -> "Which one still has a real corner? Tap that glass."; pick == left -> "Sharp at any distance. The other one only 'bends' round: no corner there."; else -> "That one opens into a 'bend' when you go close. The other stays sharp." }, pad = { Slide(t, "zoom", "How close") { t = it }; MainButton("I see", onNext, enabled = pick != null) }) {
        Row(Modifier.fillMaxWidth().tall(230, 1.7f), Arrangement.spacedBy(10.dp)) { for (l in listOf(true, false)) { val e = if (l == left) sharp else soft; val top = e.rail.pts.maxBy { it.y }
            org.navgurukul.geometry.kit.Press({ if (been && pick == null) { pick = l; if (l == left) sound.good() else sound.note(196.0, 200, 0.25f) } }, Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = if (l) "left glass" else "right glass" }, color = Shop.cotton, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), border = if (pick == l) Shop.marigold else null, borderWidth = 4.dp) {
                Canvas(Modifier.fillMaxSize()) { val k = 1.25f * zoom * density; val f = top * min(1.0, t * 2.2) + P(0.0, -5.0) * (t / zoom).toDouble(); val v = View(Offset(center.x - (f.x * k).toFloat(), center.y + (f.y * k).toFloat()), k); clipRect { drawRect(Shop.card); drawPath(e.path(v), weave) }
                    for ((c, w) in listOf(Shop.brassDark to 11f, Shop.brass to 7.5f)) { val m = 5.5.dp.toPx(); drawRoundRect(c, Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(13.dp.toPx()), style = Stroke(w.dp.toPx())) } } } } }
        if (pick != null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { for (l in listOf(true, false)) Box(Modifier.weight(1f)) { Word(STRAIGHT, if (l == left) Lit.ON else Lit.OUT, Modifier.fillMaxWidth()) } }
        if (pick != null) Tape(soft.tape()) } }

// gap-is-fine: pour dye inside. Does it stay?
@Composable private fun Dye(stage: Stage, onNext: () -> Unit) { val whole = remember { Makes.one(stage.rng, null, stage.pose().copy(thin = 0.0)).sized(190.0) }; val gapped = remember { whole.spoil(Fault.GAP, stage.rng, 1.0).let { e -> // the gap in the shape's own size
        val q = e.ps; Edge(q.take(3) + along(q[0], q[2], 0.24), open = true) } }
    var shut by remember { mutableStateOf(false) }; var pours by remember { mutableIntStateOf(0) }; val flow = remember { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current; val e = if (shut) whole else gapped; var pull by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(pours) { if (pours > 0) { flow.snapTo(0f); sound.pop(); if (still) flow.snapTo(1f) else flow.animateTo(1f, tween(if (shut) 1300 else 2300, easing = LinearEasing)); if (shut) sound.good() } }
    val ran = pours > 0 && flow.value >= 1f; val spilt = ran && !shut; val held = ran && shut && pours > 1; var size by remember { mutableStateOf(IntSize(1, 1)) }
    fun view(s: Size) = View(Offset(s.width / 2, s.height / 2), min(s.width, s.height) / 262f)
    fun close() { if (spilt) { shut = true; pull = 0f; sound.thud() } }
    val at = along(gapped.ps[0], gapped.ps[2], 0.24 * (1 - pull)); val shown = if (shut) whole else Edge(gapped.ps.take(3) + at, open = true)
    Table(when { held -> "Not a drop got out. A 'closed' edge keeps its inside in."; shut && !ran -> "Pouring again…"; shut -> "Now the edge comes home. Pour again."; spilt -> "It ran out everywhere! Pull the loose end home to close the edge."; pours > 0 -> "Watch where it goes…"; else -> "Three straight walls. Pour some dye inside: will it stay?" },
        foot = { mainHigh() }, pad = { if (held) MainButton("I see", onNext) else if (spilt) QuietButton("Close the gap", { close() }) else MainButton("Pour", { pours++ }, enabled = pours == 0 || shut) }) {
        Box(Modifier.fillMaxWidth().tall(350).onSizeChanged { size = it }) {
            Canvas(Modifier.fillMaxSize().testTag("dye").semantics { contentDescription = if (held) "The dye stays inside" else if (spilt) "The dye ran out through the gap" else "Three walls on white cloth" }.finger({ o -> spilt && (view(Size(size.width.toFloat(), size.height.toFloat())).at(at) - o).getDistance() < 46 * size.width / 324f }, onMove = { o, _ -> val p = view(Size(size.width.toFloat(), size.height.toFloat())).back(o); val a = gapped.ps[0]; val z = gapped.ps[2]; val u = (((p - a) dot (z - a)) / ((z - a) dot (z - a))); pull = (1 - u / 0.24).toFloat().coerceIn(0f, 1f); if (pull > 0.9f) close() }, onUp = { _, _ -> if (!shut) pull = 0f })) {
                val v = view(this.size); drawRect(Color(0xFFF7F3EA)); drawRect(Shop.muted.copy(alpha = 0.18f), style = Stroke(2.dp.toPx())); val poly = pathOf(whole.ps.map { v.at(it) }, true); val c = v.at(centroid(whole.ps)); val f = flow.value; val dye = Color(0xFF2F6FB3)
                if (pours > 0 && (!shut || pours > 1)) { clipPath(poly) { drawCircle(dye.copy(alpha = 0.75f), 210 * v.k * min(1f, f * (if (shut) 1f else 2.2f)), c) }
                    if (!shut && f > 0.4f) { val gate = v.at(along(whole.ps[0], whole.ps[2], 0.12)); val outside = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, this@Canvas.size)); addPath(poly) }; clipPath(outside) { val r = 330 * v.k * (f - 0.4f) / 0.6f; drawCircle(dye.copy(alpha = 0.55f), r, gate); drawCircle(dye.copy(alpha = 0.25f), r * 1.06f, gate) } } }
                else if (shut) clipPath(poly) { drawRect(dye.copy(alpha = 0.10f)) }
                drawPath(shown.path(v), Shop.woodDark, style = Stroke(12.dp.toPx(), join = StrokeJoin.Miter, cap = StrokeCap.Butt)); drawPath(shown.path(v), Shop.wood, style = Stroke(8.dp.toPx(), join = StrokeJoin.Miter, cap = StrokeCap.Butt))
                if (spilt) { val o = v.at(at); drawCircle(Shop.marigold, 15.dp.toPx(), o); drawCircle(Shop.ink, 15.dp.toPx(), o, style = Stroke(2.5.dp.toPx())); val to = v.at(whole.ps[0]); drawLine(Shop.ink, o, o + (to - o) * 0.6f, 2.5.dp.toPx(), StrokeCap.Round) } } }
        Tape(if (shut) whole.tape() else gapped.tape()) } }

// regular-only: a neat hexagon pulled out of shape. When does the name stop?
@Composable private fun StillSix(stage: Stage, onNext: () -> Unit) { val names = "ABCDEF"; var fig by remember { mutableStateOf(Figure.of(names, *List(6) { P.polar(104.0, 60.0 * it + 12) }.toTypedArray())) }; var moved by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<Boolean?>(null) }; val ps = fig.ps(names); val sound = LocalSounds.current; /* A corner pushed right in leaves all six sides alike, so look at the corners too. */ val far = !alike(ps, 0.35) || corners(ps).any { it > 180 }; var asked by remember { mutableStateOf(false) }
    LaunchedEffect(far) { if (far && !asked) { asked = true; stage.asked() } }
    fun tell(name: String) { val e = Edge(ps); val p = CountName(e, true); said = name != p.answer; if (name == p.answer) sound.good(); stage.answered(p, name, guess = 0.5, look = e.look, stage = 2) }
    Table(when { said != null -> if (said == true) "Count them: 6 straight sides, closed. However wild, it is 'still' a hexagon." else "Right! 6 straight sides, closed: a 'hexagon', however wild."; moved == 0 -> "A neat 'hexagon'. Pull its corners about."; !far -> "Wilder! Push one corner 'in'."; else -> "Is this still a 'hexagon'?" },
        foot = { choiceHigh() }, pad = { if (said != null) MainButton("I see", onNext) else if (far) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Choice("Yes, still", Modifier.weight(1f)) { tell("hexagon") }; Choice("Not any more", Modifier.weight(1.2f)) { tell(CountName.NO_NAME) } } }) {
        Box(Modifier.fillMaxWidth().tall(340)) { Board(fig, { n -> val q = n.ps(names); val c = corners(q); if (simple(q) && c.all { it in 14.0..166.0 || it in 194.0..330.0 } && q.indices.all { (q[it] far q[(it + 1) % 6]) > 30 }) { fig = n; moved++ } }, view = Span(P(-158, -164), P(158, 164)), letters = emptyList(), color = Shop.teal, fill = Shop.teal.copy(alpha = 0.86f), ink = Color(0xFF0B5D59), paper = Shop.wood, says = "A shape with six corners", under = { wood(Rect(Offset.Zero, size)) }) }
        Tape(Edge(ps).tape(), most = 6); if (said != null) Geo("6 corners, 6 sides: hexagon", style = display(21.sp, Shop.ink)) } }

// skips-inner: walk round a room. Every turn is a corner.
@Composable internal fun RoundTheRoom(stage: Stage, room: Edge = remember { ELL.sized(236.0).sit(org.navgurukul.geometry.core.learn.Look(tilt = 0.0), stage.rng) }, onNext: () -> Unit) { val r = remember { Reading(room, room.rail.at(room.rail.length * 0.06)) }; val feel = rememberFeel(); val inner = r.printed.marks.count { it == Mark.INNER }; val home = r.printed.home; val turns = r.printed.marks.count { it == Mark.NOTCH || it == Mark.INNER }
    Table(when { home -> "Home: '6' corners. Five turn one way, and one turns 'inward'."; inner > 0 && r.printed.marks.last() == Mark.INNER -> "Here you turn the 'other' way. A turn is a turn: the tape marks it."; r.printed.marks.isEmpty() -> "A room, from above. Walk along its wall, all the way round."; else -> "$turns ${if (turns == 1) "corner" else "corners"} so far. Keep to the wall." }, foot = { mainHigh() }, pad = { if (home) MainButton("I see", onNext) else QuietButton("Next bit", { r.next(feel) }) }) {
        Stroll(r, Modifier.fillMaxWidth().tall(330)); Tape(r.printed, most = 6) } }
@Composable private fun Stroll(r: Reading, modifier: Modifier) { val feel = rememberFeel(); var size by remember { mutableStateOf(IntSize(1, 1)) }; var grab by remember { mutableStateOf(P.O) }; val still = LocalStill.current
    val moving by remember { derivedStateOf { r.shown != r.hole } }
    org.navgurukul.geometry.kit.rememberFrames(moving) { dt -> if (r.shown != r.hole) { val d = r.hole - r.shown; r.shown = if (still || d.len < 0.3) r.hole else r.shown + d * (1 - exp(-dt * 24.0)) } }
    fun view(s: Size) = laid(r.edge, s, 38 * s.width / 324f)
    Canvas(modifier.onSizeChanged { size = it }.testTag("room").semantics { contentDescription = "The floor of a room. " + r.printed.say() }.finger({ at -> val v = view(Size(size.width.toFloat(), size.height.toFloat())); grab = r.shown - v.back(at); if (grab.len > 60) grab = P.O; true }, onMove = { at, _ -> r.pull(view(Size(size.width.toFloat(), size.height.toFloat())).back(at) + grab, feel) })) { val v = view(this.size); val dp = density; val p = r.edge.path(v); drawRect(Color(0xFFDCE8D2))
        drawPath(p, Color(0xFFF2D7AE)); clipPath(p) { var y = 0f; var k = 0; while (y < this.size.height) { drawLine(Shop.woodDark.copy(alpha = 0.35f), Offset(0f, y), Offset(this.size.width, y), 1.2f * dp); var x = (k % 3) * 34 * dp; while (x < this.size.width) { drawLine(Shop.woodDark.copy(alpha = 0.35f), Offset(x, y), Offset(x, y + 17 * dp), 1.2f * dp); x += 96 * dp }; y += 17 * dp; k++ } }
        drawPath(p, Shop.muted, style = Stroke(9 * dp, join = StrokeJoin.Miter)); val st = r.walk.start; if (st != null && r.walk.gone != 0.0) { val s0 = r.walk.rail.stops[st].at; val g = r.walk.gone; val way = trail(r.walk, s0, g).map { v.at(it) }; if (way.size > 1) drawPath(pathOf(way), Shop.marigold, style = Stroke(5 * dp, join = StrokeJoin.Miter)) }
        r.pin?.let { val o = v.at(it); drawCircle(Shop.madder, 13 * dp, o, style = Stroke(3 * dp)) }; val c = v.at(r.shown); drawCircle(Color.Black.copy(alpha = 0.2f), 20 * dp, c + Offset(0f, 3 * dp)); drawCircle(Shop.indigo, 19 * dp, c); drawCircle(Shop.chalk, 19 * dp, c, style = Stroke(2.5f * dp)); drawCircle(Color(0xFFF0C08E), 8 * dp, c); drawArc(Shop.ink, 180f, 180f, true, c - Offset(8.5f * dp, 9 * dp), Size(17 * dp, 16 * dp)) } }
/** The stretch walked so far, in order. */
internal fun trail(w: Walk, from: Double, gone: Double): List<P> { val l = w.rail.length; val n = 120; return (0..n).map { w.rail.at(from + gone * it / n) } + w.rail.at(from + gone.coerceIn(-l, l)) }

// letters-any-order: read them like a page, and the path crosses itself.
@Composable private fun CrossedPath(stage: Stage, onNext: () -> Unit) { val box = remember { Edge(listOf(P(-50, 42), P(52, 48), P(60, -44), P(-42, -50))) }; val abc = listOf('P', 'Q', 'R', 'S'); var picked by remember { mutableStateOf("") }; var beat by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val w = remember { LetterWalk(box, abc) }; val done = picked.length == 4; val right = done && w.walks(picked)
    LaunchedEffect(done) { if (done) if (right) sound.good() else sound.thud() }
    val want = "PQSR"
    Table(when { beat == 0 && !done -> if (picked.isEmpty()) "Read these letters like a page: P, Q, then S, R. Touch them in that order." else "Next: '${want[picked.length]}'."; beat == 0 -> "This path 'crosses itself', and two sides of the shape are left out."; !done -> "Now walk 'along the edge' instead."; right -> "'$picked' keeps to the edge. So does any walk round it, from any corner."; else -> "'$picked' cuts across again. Go only to the 'next' corner on the edge." },
        foot = { mainHigh() }, pad = { if (beat == 0) MainButton("Walk the edge", { beat = 1; picked = "" }, enabled = done) else if (right) MainButton("I see", onNext) else QuietButton("Start again", { picked = "" }) }) {
        LetterBoard(box, abc, picked, Modifier.fillMaxWidth().tall(380), done) { c -> if (picked.length < 4 && (beat == 1 || c == want[picked.length])) picked += c }; Geo(if (picked.isEmpty()) "…" else picked.toList().joinToString(" "), style = display(30.sp)) } }
