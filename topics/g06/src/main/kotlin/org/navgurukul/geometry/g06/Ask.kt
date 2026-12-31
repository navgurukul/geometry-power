package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.sidesName
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.min

/** One question, alone: answer it, see why, go on. Each family is worked with the hands in its own way. */
@Composable internal fun Question(stage: Stage, problem: Problem, button: String = "Go on", hints: Int = 0, after: () -> Unit) { LaunchedEffect(problem) { stage.asked() }
    when (problem) {
        is IsIt -> Tray(stage, problem, button, after)
        is WhatBroke -> Broke(stage, problem, button, hints, after)
        is CountName -> if (problem.byName) NameThis(stage, problem, button, after) else PinCorners(stage, problem, button, after)
        is LetterWalk -> Letters(stage, problem, button, after)
        is DrawToOrder -> DrawIt(stage, problem, button, after)
        is ThreeLines -> CutOnce(stage, problem, button, after)
        is WordTest -> Listen(stage, problem, button, after)
        else -> LaunchedEffect(Unit) { after() } } }

/** What the edge says, in a few words. */
internal fun Edge.why(): String = when { isTriangle -> "triangle"; open -> "not closed"; soft.isNotEmpty() -> "soft corners"; bend.isNotEmpty() -> "a bent side"; else -> "$sides sides" }
private fun line(e: Edge) = when { isWhole(e) -> "'Closed', 'straight', '3 sides': a triangle."; e.open -> "The edge never gets home, so it is not 'closed'."; e.soft.isNotEmpty() -> "Its corners bend, so its edge is not 'straight'."; e.bend.isNotEmpty() -> "One side bends, so its edge is not 'straight'."; else -> "Count again: it has ${e.sides} sides, not '3 sides'." }
private fun isWhole(e: Edge) = e.isTriangle
private fun Edge.words(): Triple<Lit, Lit, Lit> = Triple(if (open) Lit.OUT else Lit.ON, if (straight) Lit.ON else Lit.OUT, if (sides == 3) Lit.ON else Lit.OUT)
private fun turnOf(e: Edge) = if (e.ps.size > 2 && !e.open) turnToLevel(e.ps) else null

/** One big shape on the cutting table: a piece of cloth, or only its edge laid out in cord. */
@Composable internal fun Laid(e: Edge, modifier: Modifier = Modifier, fill: Color = Shop.madder, says: String = "A shape", room: Dp = 34.dp, asCord: Boolean = e.open, over: DrawScope.(View) -> Unit = {}) { val weave = rememberWeave(fill)
    Canvas(modifier.semantics { contentDescription = says }) { wood(Rect(Offset.Zero, size)); val v = laid(e, size, room.toPx()); val p = e.path(v); if (asCord) cord(p, Shop.madderDeep, 6.dp) else patch(p, weave); over(v) } }
internal fun laid(e: Edge, s: Size, pad: Float): View { val q = e.rail.pts; val w = q.maxOf { it.x } - q.minOf { it.x }; val h = q.maxOf { it.y } - q.minOf { it.y }; val k = min((s.width - 2 * pad) / w.toFloat().coerceAtLeast(1f), (s.height - 2 * pad) / h.toFloat().coerceAtLeast(1f)); val m = e.middle; return View(Offset(s.width / 2 - (m.x * k).toFloat(), s.height / 2 + (m.y * k).toFloat()), k) }

// ---- Is it? ----

@Composable private fun Tray(stage: Stage, given: IsIt, button: String, after: () -> Unit) { val p = remember(given) { if (given.posed) given else given.sitting(stage.rng) { stage.pose() } }; val loose = p.shapes.any { it.open }; val on = remember(given) { mutableStateListOf<Int>() }; var done by remember(given) { mutableStateOf(false) }; val sound = LocalSounds.current
    val wrong = p.shapes.indices.filter { p.shapes[it].isTriangle != (it in on) }
    val say = when { !done -> "Tap 'every' triangle."; wrong.isEmpty() -> "All found. The edge decides, not the picture."; else -> p.shapes[wrong[0]].let { if (it.isTriangle) "'${'a' + wrong[0]}' is one too: 'closed', 'straight', '3 sides'." else "Look at '${'a' + wrong[0]}': ${it.why()}." } }
    Table(say, pad = { if (done) MainButton(button, after) else MainButton("These ones", { done = true; val g = p.write(on.toSet()); if (g == p.answer) sound.good()
        val hard = p.shapes.maxBy { IsIt.hard(it) }; val seen = (wrong.firstOrNull()?.let { p.shapes[it] } ?: hard); stage.answered(p, g, guess = 1.0 / (1 shl p.shapes.size), look = seen.look, stage = 1, turned = turnOf(seen)) }, enabled = on.isNotEmpty()) }) {
        // One loose end among them, and all are laid in cord: cloth beside cord would give it away.
        for (row in p.shapes.indices.chunked(2)) Row(Modifier.fillMaxWidth().tall(152, if (p.shapes.size > 4) 1.25f else 1.6f), Arrangement.spacedBy(10.dp)) { for (i in row) { val e = p.shapes[i]
            Swatch(e, "shape ${'a' + i}", Modifier.weight(1f).fillMaxHeight(), on = i in on, tall = null, fill = listOf(Shop.madder, Shop.teal, Shop.indigo)[i % 3], asCord = loose, note = if (!done) "${'a' + i}" else "${'a' + i}: ${e.why()}", noteOn = !done || e.isTriangle, even = true) { if (!done && !on.remove(i)) on += i } } } } }

// ---- Which word broke? ----

@Composable private fun Broke(stage: Stage, given: WhatBroke, button: String, hints: Int, after: () -> Unit) { val e = given.shape; var said by remember(given) { mutableStateOf<String?>(null) }; val sound = LocalSounds.current
    fun say(w: String) { if (said != null) return; said = w; if (w == given.answer) sound.good(); stage.answered(given, w, hints = hints, guess = 0.25, look = e.look, stage = 2) }
    Table(when (said) { null -> "Does one of these words fail here? Tap it."; given.answer -> line(e); NONE -> line(e); else -> if (e.isTriangle) "Test '$said' again: it holds here. " + "All three do." else "'${cap(said!!)}' holds. " + line(e) },
        pad = { if (said != null) MainButton(button, after) else { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (w in listOf(CLOSED, STRAIGHT, THREE)) Word(w, Lit.OFF, Modifier.weight(1f)) { say(w) } }; QuietButton("None fails: a triangle", { say(NONE) }) } }) {
        Laid(e, Modifier.fillMaxWidth().tall(330), asCord = true) { v -> if (said != null) for (p in e.faults()) { val c = v.at(p); drawCircle(Shop.marigold, 21.dp.toPx(), c, style = Stroke(4.dp.toPx())) } }
        if (said != null) { Tape(e.tape()); val (a, b, c) = e.words(); Words(a, b, c, sides = e.sides, joined = if (e.isTriangle) "triangle" else null) } } }
/** Where a finger would point to say "here it goes wrong". */
internal fun Edge.faults(): List<P> = when { open -> { val a = ps.last(); val b = ps[0]; listOf((a + b) / 2.0) }
    soft.isNotEmpty() -> rail.stops.filter { it.corner in soft }.map { rail.at(it.at) }
    bend.isNotEmpty() -> bend.keys.map { middle(this, it) }
    sides != 3 -> ps.indices.maxByOrNull { corners(ps)[it].let { c -> if (c > 180) 360 - c else c } }?.let { listOf(ps[it]) } ?: emptyList()
    else -> emptyList() }

// ---- Corners, pinned one by one ----

/** Pins go in at the corners you touch, and slide off where the edge runs straight on. */
@Composable internal fun PinBoard(e: Edge, pins: List<Int>, done: Boolean, modifier: Modifier, onSlip: () -> Unit, onPin: (Int) -> Unit) { var size by remember { mutableStateOf(IntSize(1, 1)) }; val weave = rememberWeave(Shop.indigo, Shop.motif, 22.dp); val feel = rememberFeel(); val dp = LocalDensity.current.density; val set = org.navgurukul.geometry.kit.geo.rememberGeo()
    fun view() = laid(e, Size(size.width.toFloat(), size.height.toFloat()), 40 * dp)
    Box(modifier.onSizeChanged { size = it }) {
        Canvas(Modifier.fillMaxSize().testTag("pins").semantics { contentDescription = "A shape. ${pins.size} pins in it" }.finger({ !done }, onUp = { at, _ -> val v = view(); val i = e.ps.indices.minBy { (v.at(e.ps[it]) - at).getDistance() }
            if ((v.at(e.ps[i]) - at).getDistance() < 30 * dp) { feel(Mark.NOTCH); onPin(i) } else onSlip() })) {
            wood(Rect(Offset.Zero, this.size)); val v = laid(e, this.size, 40.dp.toPx()); patch(e.path(v), weave)
            if (done) for (i in e.ps.indices) if (i !in pins) drawCircle(Shop.marigold, 22.dp.toPx(), v.at(e.ps[i]), style = Stroke(4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))))
            pins.forEachIndexed { n, i -> pin(v.at(e.ps[i])); geo(set, "${n + 1}", v.at(e.ps[i]) - Offset(0f, 0.5f), display(15.sp, Shop.ink)) } }
        val v = view(); e.ps.indices.forEach { i -> Ear("corner place ${i + 1}", v.at(e.ps[i])) { if (!done) { feel(Mark.NOTCH); onPin(i) } } } } }
private fun DrawScope.geo(set: org.navgurukul.geometry.kit.geo.GeoSetter, text: String, at: Offset, style: androidx.compose.ui.text.TextStyle) { val b = set.set(text, style); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }
internal fun DrawScope.pin(c: Offset) { val r = 13.dp.toPx(); drawCircle(Color.Black.copy(alpha = 0.28f), r, c + Offset(r * 0.18f, r * 0.3f)); drawCircle(Shop.brassDark, r, c); drawCircle(Shop.brass, r * 0.88f, c); drawArc(Color.White.copy(alpha = 0.7f), 200f, 80f, false, c - Offset(r * 0.66f, r * 0.66f), Size(r * 1.32f, r * 1.32f), style = Stroke(r * 0.14f, cap = StrokeCap.Round)) }

@Composable private fun PinCorners(stage: Stage, given: CountName, button: String, after: () -> Unit) { val p = remember(given) { if (stage.mode == org.navgurukul.geometry.kit.Mode.REPAIR) given else given.sitting(stage.rng, stage.pose()) }; val pins = remember(given) { mutableStateListOf<Int>() }; var done by remember(given) { mutableStateOf(false) }; var slip by remember(given) { mutableStateOf(false) }; val sound = LocalSounds.current; val got = pins.size == p.n; val turns = remember(p) { corners(p.shape.ps) }; val left = p.shape.ps.indices.filter { it !in pins }
    val say = when { !done && slip -> "The edge runs on there. Pins hold only at 'corners'."; !done && pins.isEmpty() -> "Put a pin in 'every' corner."; !done -> if (pins.size == 1) "'1' corner so far." else "'${pins.size}' corners so far."
        got -> "${p.n} corners, so ${p.n} sides: ${article(p.n)}."; left.all { turns[it] > 180 } -> "Where the edge turns 'inward' it turns too. That makes ${p.n}: ${article(p.n)}."; else -> "${if (left.size == 1) "One was" else "${left.size} were"} missed. There are ${p.n}: ${article(p.n)}." }
    Table(say, under = if (!done && pins.isEmpty() && !slip) p.story else "", pad = { if (done) MainButton(button, after) else MainButton("That is all", { done = true; if (got) sound.good(); stage.answered(p, "${pins.size}", guess = 0.1, look = p.shape.look, stage = 2) }, enabled = pins.isNotEmpty()) }) {
        PinBoard(p.shape, pins, done, Modifier.fillMaxWidth().tall(400), { slip = true }) { i -> slip = false; if (!pins.remove(i)) pins += i } } }
internal fun article(n: Int) = sidesName(n).let { "${if (it[0] in "aeio" || n == 11) "an" else "a"} '$it'" }

@Composable private fun NameThis(stage: Stage, given: CountName, button: String, after: () -> Unit) { val p = remember(given) { if (stage.mode == org.navgurukul.geometry.kit.Mode.REPAIR) given else given.sitting(stage.rng, stage.pose()) }; val pins = remember(given) { mutableStateListOf<Int>() }; var said by remember(given) { mutableStateOf<String?>(null) }; val sound = LocalSounds.current
    Table(when (said) { null -> if (p.story.isNotEmpty() && pins.isEmpty()) "What is this shape called?" else "What is this shape called? Pin its corners if that helps."; p.answer -> "${p.n} straight sides, closed: ${article(p.n)}, neat or not."; CountName.NO_NAME -> "It has a name. ${p.n} straight sides, closed: ${article(p.n)}."; else -> "It has ${p.n} corners, so it is ${article(p.n)}." },
        under = if (said == null && pins.isEmpty()) p.story else "",
        pad = { if (said != null) MainButton(button, after) else for (row in CountName.NAMES.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (n in row) Choice(n, Modifier.weight(1f)) { said = n; if (n == p.answer) sound.good(); stage.answered(p, n, guess = 1 / 6.0, look = p.shape.look, stage = 2) } } }) {
        PinBoard(p.shape, if (said != null) p.shape.ps.indices.toList() else pins, said != null, Modifier.fillMaxWidth().tall(if (said == null) 300 else 380), {}) { i -> if (!pins.remove(i)) pins += i } } }

// ---- Letters ----

@Composable private fun Letters(stage: Stage, given: LetterWalk, button: String, after: () -> Unit) { val p = remember(given) { given.copyWith(given.shape.sit(stage.pose(), stage.rng)) }; var picked by remember(given) { mutableStateOf("") }; val done = picked.length == p.letters.size; val right = done && p.walks(picked); val sound = LocalSounds.current
    LaunchedEffect(done) { if (done) { if (right) sound.good(); stage.answered(p, picked, correct = right, guess = 2.0 * p.letters.size / fact(p.letters.size), look = p.shape.look, stage = 2) } }
    val cross = remember(picked) { if (done && !right) crossing(picked.map { p.shape.ps[p.letters.indexOf(it)] }) else null }
    Table(when { !done -> "Write its name: touch the letters in an order that is right."; right -> "'$picked' walks round the edge. Any start is fine, either way round."; cross != null -> "'$picked' crosses itself. Walking the edge gives '${p.answer}'."; else -> "'$picked' leaves the edge. Walking the edge gives '${p.answer}'." },
        foot = { lineHigh() + 10.dp + mainHigh() }, lead = true, pad = { Geo(p.letters.indices.joinToString(" ") { "${picked.getOrNull(it) ?: '_'}" }, style = display(30.sp)); if (done) MainButton(button, after) else Choice("Take back", ready = picked.isNotEmpty()) { picked = picked.dropLast(1) } }) {
        LetterBoard(p.shape, p.letters, picked, Modifier.fillMaxWidth().tall(390), done) { if (it !in picked) picked += it } } }
/** One line of big letters. */
@Composable private fun lineHigh() = (48 * LocalDensity.current.fontScale).dp
/** The same letters, on the shape turned another way, if page order still fails there. */
private fun LetterWalk.copyWith(e: Edge) = LetterWalk(e, letters).let { if (it.bugAnswers.isEmpty()) this else it }
private fun fact(n: Int): Int = if (n < 2) 1 else n * fact(n - 1)

// ---- Drawing to order ----

/** Chalk on a slate, or one tap for each corner. Tells the corners when the shape is closed; null while there is nothing to read. */
@Composable internal fun Slate(modifier: Modifier, clear: Any?, taps: Boolean, one: Boolean = true, onDrawn: (Drawn?) -> Unit) { val sketch = rememberSketch(); val pts = remember(clear, taps) { mutableStateListOf<Offset>() }; var shut by remember(clear, taps) { mutableStateOf(false) }; val dp = LocalDensity.current.density; val buzz = rememberBuzz(); var size by remember { mutableStateOf(IntSize(1, 1)) }
    LaunchedEffect(clear, taps) { sketch.clear() }
    // Rubbing out the last line leaves nothing to hand in. The pad itself does not tell that.
    val empty = sketch.drawn == null; LaunchedEffect(empty) { if (empty && !taps) onDrawn(null) }
    fun close() { if (pts.size > 2) { shut = true; buzz(); onDrawn(Drawn.Poly(pts.map { P((it.x / dp).toDouble(), ((size.height - it.y) / dp).toDouble()) }, true, 1.0)) } }
    Box(modifier.onSizeChanged { size = it }) {
        if (!taps) SketchPad({ onDrawn(it) }, Modifier.fillMaxSize(), sketch, one = one, color = Shop.chalk, width = 5.dp, says = "A slate to draw on", under = { slate() })
        else { Canvas(Modifier.fillMaxSize().testTag("dots").semantics { contentDescription = "A slate. ${pts.size} corners on it" }.finger({ true }, onUp = { at, _ -> if (!shut) { if (pts.size > 2 && (at - pts[0]).getDistance() < 28 * dp) close() else if (pts.size < 12 && pts.none { (it - at).getDistance() < 24 * dp }) { pts += at; buzz() } } })) { slate()
            if (pts.size > 1) drawPath(pathOf(pts, shut), Shop.chalk, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter)); pts.forEachIndexed { i, o -> if (!shut) { drawCircle(Shop.chalk, 6.dp.toPx(), o); if (i == 0 && pts.size > 2) drawCircle(Shop.marigold, 17.dp.toPx(), o, style = Stroke(3.dp.toPx())) } } }
            if (pts.size > 2 && !shut) Ear("close the shape", pts[0]) { close() } } } }
private fun DrawScope.slate() { drawRoundRect(Shop.woodDark, Offset.Zero, size, CornerRadius(16.dp.toPx())); val m = 9.dp.toPx(); drawRoundRect(Color(0xFF2C3B3A), Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(8.dp.toPx()))
    for (i in 0..5) { val y = m + (size.height - 2 * m) * (0.1f + 0.17f * i); drawLine(Color.White.copy(alpha = 0.035f), Offset(m * 2, y), Offset(size.width - m * 2, y - 26.dp.toPx()), 15.dp.toPx(), StrokeCap.Round) } }

@Composable internal fun DrawIt(stage: Stage, p: DrawToOrder, button: String, after: () -> Unit) { var ink by remember(p) { mutableStateOf<Drawn?>(null) }; var taps by remember { mutableStateOf(false) }; var done by remember(p) { mutableStateOf(false) }; var wipe by remember(p) { mutableStateOf(0) }; val sound = LocalSounds.current
    val q = (ink as? Drawn.Poly)?.takeIf { it.closed && it.ps.size > 2 && simple(it.ps) }?.ps
    val say = when { done -> if (p.right(q!!)) "${p.said(q)}. Just as ordered." else if (q.size != p.n) "Yours has ${q.size} corners${if (p.wish == Wish.ONE_IN && q.size == p.n + 1) ". The one that points in counts too" else ""}. The order said ${p.n}." else "Yours has ${p.n} corners, but ${p.wish.missing(q)}."
        ink == null -> "Draw a shape with '${p.n} corners' ${p.wish.order}."; q == null -> if ((ink as? Drawn.Poly)?.closed == false) "Bring the end back to the start." else "I cannot find corners in that. Draw it again, a little bigger."
        else -> "I see ${q.size} corners. Is this the one you want?" }
    Table(say, pad = { if (done) MainButton(button, after) else { MainButton("This is mine", { done = true; val g = p.said(q!!); if (p.right(q)) sound.good(); stage.answered(p, g, correct = p.right(q), look = Look.of(q), stage = 2) }, enabled = q != null); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton(if (taps) "Draw with a finger" else "Tap corners instead", { taps = !taps; ink = null }); if (taps && ink != null) QuietButton("Rub out", { ink = null; wipe++ }) } } }) {
        if (done) Laid(Edge(q!!).let { e -> val c = e.middle; e.map { it - c } }, Modifier.fillMaxWidth().tall(380)) { v -> val c = centre(q); for (a in q) pin(v.at(a - c)) } else Slate(Modifier.fillMaxWidth().tall(380), p to wipe, taps) { ink = it } } }
private fun centre(q: List<P>) = Edge(q).middle

// ---- A list of words ----

@Composable private fun Listen(stage: Stage, p: WordTest, button: String, after: () -> Unit) { var said by remember(p) { mutableStateOf<String?>(null) }; val sound = LocalSounds.current; val odd = remember(p) { p.counter(stage.rng) }
    Table(when (said) { null -> "Ella draws anything that obeys these words. What can come out?"; else -> when (p.answer) { WORKS -> "Every triangle obeys them, and nothing else does."; LETS_IN -> "This one obeys all of them, and it is no triangle."; else -> "This is a real triangle, and the words shut it out." } },
        pad = { if (said != null) MainButton(button, after) else for ((v, t) in listOf(WORKS to "Every triangle, nothing else", LETS_IN to "Every triangle, and more", KEEPS_OUT to "Only some triangles")) Choice(t, Modifier.fillMaxWidth()) { said = v; if (v == p.answer) sound.good(); stage.answered(p, v, guess = 1 / 3.0, stage = 3) } }) {
        WordList(p.words)
        InkSheet(if (said == null) null else odd, Modifier.fillMaxWidth().tall(260)) } }
@Composable internal fun WordList(words: Set<String>) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (row in WORDS.filter { it in words }.chunked(if (words.size == 3) 3 else 2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { for (w in row) Word(w, Lit.ON, Modifier.weight(1f, fill = row.size > 1)) } }
/** Something that shows the verdict: a stranger let in, a triangle shut out, or a true triangle. */
internal fun WordTest.counter(rng: kotlin.random.Random): Edge = when (answer) { LETS_IN -> oddest(words, rng).draw(words, rng)
    KEEPS_OUT -> tri(28.0, if (MATCH in words) 52.0 else 90.0, 200.0).let { e -> val c = e.middle; val t = if (LEVEL in words) 24.0 else 0.0; e.map { org.navgurukul.geometry.core.geo.spin(it, c, t) - c } }
    else -> Makes.one(rng, null, Look(tilt = 0.6, thin = 0.4)).sized(200.0) }
/** Ella's paper: one pen line, growing. */
@Composable internal fun InkSheet(e: Edge?, modifier: Modifier = Modifier, upTo: Float = 1f) = Canvas(modifier.semantics { contentDescription = if (e == null) "Ella's paper, empty" else if (upTo < 1f) "Ella is drawing" else "Ella drew: " + e.tape().say().removePrefix("The tape says: ") }) {
    drawRoundRect(Color.Black.copy(alpha = 0.10f), Offset(0f, 3.dp.toPx()), size, CornerRadius(6.dp.toPx())); drawRoundRect(Shop.card, Offset.Zero, size, CornerRadius(6.dp.toPx())); var y = 26.dp.toPx(); while (y < size.height) { drawLine(Color(0xFFBFD3E6).copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += 24.dp.toPx() }
    drawLine(Shop.madder.copy(alpha = 0.35f), Offset(26.dp.toPx(), 0f), Offset(26.dp.toPx(), size.height), 1.2.dp.toPx())
    if (e != null) { val v = laid(e, size, 30.dp.toPx()).let { if (it.k > 1.15f * density) View(Offset(center.x - (e.middle.x * 1.15f * density).toFloat(), center.y + (e.middle.y * 1.15f * density).toFloat()), 1.15f * density) else it }; val r = e.rail; val q = r.part(0.0, r.length * upTo.coerceIn(0.001f, 1f)).map { v.at(it) }
        drawPath(pathOf(q, upTo >= 1f && !e.open), Shop.indigo, style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter, miter = 12f))
        if (upTo < 1f) { val at = q.last(); drawPath(Path().apply { moveTo(at.x, at.y); lineTo(at.x + 8.dp.toPx(), at.y - 20.dp.toPx()); lineTo(at.x + 40.dp.toPx(), at.y - 74.dp.toPx()); lineTo(at.x + 52.dp.toPx(), at.y - 67.dp.toPx()); lineTo(at.x + 19.dp.toPx(), at.y - 13.dp.toPx()); close() }, Shop.teal); drawPath(Path().apply { moveTo(at.x, at.y); lineTo(at.x + 8.dp.toPx(), at.y - 20.dp.toPx()); lineTo(at.x + 19.dp.toPx(), at.y - 13.dp.toPx()); close() }, Shop.brass) } } }
