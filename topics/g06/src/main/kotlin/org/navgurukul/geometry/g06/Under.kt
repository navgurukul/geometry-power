package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import org.navgurukul.geometry.kit.wakes
import org.navgurukul.geometry.kit.rememberAwake
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.sidesName
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Board
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min

/** The half-width of the cloth in shape units (1 unit is about 1dp), and how far shapes sit above its middle, so the knob has room below. */
private const val HALF = 164.0
private const val UP = 25.0
internal const val HOLE = 36f
internal const val KNOB = 64.0

/** One shape under a cloth, and the finger that reads it. */
@Stable internal class Reading(val edge: Edge, start: P) {
    val walk = Walk(edge)
    /** Where the hole should be, and where it is drawn: it catches up softly. */
    var hole by mutableStateOf(start); private set
    var shown by mutableStateOf(start)
    var printed by mutableStateOf(Printed(emptyList())); private set
    var touched by mutableStateOf(false)
    /** The corner the count began at: a brass pin marks it on the cloth. */
    val pin: P? get() = printed.marks.takeIf { it.isNotEmpty() }?.let { walk.start?.let { s -> walk.rail.at(walk.rail.stops[s].at) } }
    val on get() = walk.on
    val done get() = printed.home || printed.stuck

    fun pull(to: P, tell: (Mark) -> Unit) { touched = true
        if (!walk.on && !walk.cling(to, 24.0)) { hole = P(to.x.coerceIn(-HALF + 40, HALF - 40), to.y.coerceIn(-HALF - UP + KNOB + 62, HALF - UP - 40)); return }
        else walk.reach(to)
        see(tell) }
    /** One corner further, for those who would rather tap. */
    fun next(tell: (Mark) -> Unit) { touched = true; if (!walk.on) { walk.cling(hole, 1e6); if (walk.start == null) walk.go(walk.toNext()) } else walk.go(walk.toNext()); see(tell) }
    private fun see(tell: (Mark) -> Unit) { hole = walk.at!!; val was = printed; printed = walk.printed; val m = printed.marks.count { it != Mark.BAR && it != Mark.WAVE }; val n = was.marks.count { it != Mark.BAR && it != Mark.WAVE }
        if (printed.home && !was.home) tell(printed.marks.first()) else if (m > n) tell(printed.marks.last { it != Mark.BAR && it != Mark.WAVE }) }
}
private val Walk.on get() = s != null

/** What a corner feels and sounds like: a sharp one clicks, a soft one hums. */
@Composable internal fun rememberFeel(): (Mark) -> Unit { val buzz = rememberBuzz(); val sound = LocalSounds.current; return remember(buzz, sound) { { m -> when (m) { Mark.NOTCH, Mark.INNER -> { buzz(); sound.pop() }; Mark.SOFT -> sound.note(196.0, 200, 0.25f); Mark.END -> { buzz(); sound.thud() }; else -> {} } } } }

/** The cloth, its hole and its knob. [lifted] draws it away. */
@Composable internal fun Cover(r: Reading, lifted: Boolean, fill: Color, modifier: Modifier = Modifier) { val feel = rememberFeel(); val still = LocalStill.current
    val cloth = rememberWeave(Shop.indigo, Shop.motif); val piece = rememberWeave(fill); val off = slowly(if (lifted) 1f else 0f, 900); var held by remember { mutableStateOf(false) }; var grab by remember { mutableStateOf(P.O) }
    val path = remember(r) { HashMap<Float, Path>() }; val sheet = remember { Path().apply { fillType = PathFillType.EvenOdd } }; val shade = remember { HashMap<Float, Brush>() }
    val moving by remember(r) { derivedStateOf { r.shown != r.hole } }; val awake = rememberAwake()
    rememberFrames(moving) { dt -> if (r.shown != r.hole) { val d = r.hole - r.shown; r.shown = if (still || d.len < 0.3) r.hole else r.shown + d * (1 - exp(-dt * 26.0)) } }
    val calm = rememberFrames(!r.touched && !still, awake)
    fun view(s: Size) = View(Offset(s.width / 2, s.height / 2 - (UP * s.width / (2 * HALF)).toFloat()), (s.width / (2 * HALF)).toFloat())
    var size by remember { mutableStateOf(IntSize(1, 1)) }
    Canvas(modifier.wakes(awake).fillMaxWidth(if (LocalRoomy.current < 0.9f) 0.74f else 1f).widthIn(max = 420.dp).aspectRatio(1f).clipToBounds().onSizeChanged { size = it }.testTag("cloth").semantics { contentDescription = if (lifted) "The cloth is off" else "A cloth with a round hole. " + r.printed.say() }.finger(
        onDown = { at -> if (lifted) false else { grab = r.shown - view(Size(size.width.toFloat(), size.height.toFloat())).back(at); held = true; r.touched = true; true } },
        onMove = { at, _ -> r.pull(view(Size(size.width.toFloat(), size.height.toFloat())).back(at) + grab, feel) }, onUp = { _, _ -> held = false })) {
        val v = view(this.size); val dp = 1.dp.toPx(); val w = this.size.width; val h = this.size.height
        wood(Rect(Offset.Zero, this.size)); val shape = path.getOrPut(v.k) { r.edge.path(v) }
        if (r.edge.open) cord(shape, fill, 7.dp) else patch(shape, piece)
        if (off < 1f) { val c = v.at(r.shown)
            translate(off * w * 0.35f, -off * h * 1.25f) { rotate(off * 14f, Offset(w, 0f)) {
                sheet.rewind(); sheet.fillType = PathFillType.EvenOdd; sheet.addRect(Rect(0f, 0f, w, h)); sheet.addOval(Rect(c, HOLE * v.k)); drawPath(sheet, cloth)
                // The cloth has thickness: it shades what lies under its rim.
                translate(c.x, c.y) { drawCircle(shade.getOrPut(v.k) { Brush.radialGradient(0f to Color.Transparent, 0.78f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.34f), center = Offset.Zero, radius = HOLE * v.k) }, HOLE * v.k, Offset.Zero) }
                drawRect(Shop.motif.copy(alpha = 0.8f), Offset(6 * dp, 6 * dp), Size(w - 12 * dp, h - 12 * dp), style = Stroke(1.5f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * dp, 5 * dp))))
                r.pin?.let { p -> val o = v.at(p); if ((o - c).getDistance() > HOLE * v.k * 0.8f) { drawCircle(Color.Black.copy(alpha = 0.25f), 8 * dp, o + Offset(0f, 2 * dp)); drawCircle(Shop.brass, 7 * dp, o); drawCircle(Color.White.copy(alpha = 0.8f), 2.2f * dp, o - Offset(2 * dp, 2 * dp)); drawCircle(Shop.chalk, 13 * dp, o, style = Stroke(2 * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * dp, 4 * dp)))) } else drawCircle(Shop.madder, 11 * dp, o, style = Stroke(2.6f * dp)) }
                val knob = c + Offset(0f, (KNOB * v.k).toFloat())
                drawLine(Shop.brassDark, c + Offset(0f, HOLE * v.k + 2 * dp), knob, 9 * dp); drawLine(Shop.brass, c + Offset(0f, HOLE * v.k + 2 * dp), knob, 5.5f * dp)
                drawCircle(Shop.brassDark, HOLE * v.k + 2.5f * dp, c, style = Stroke(6 * dp)); drawCircle(Shop.brass, HOLE * v.k + 2.5f * dp, c, style = Stroke(3.6f * dp))
                val beat = if (r.touched || still || calm.value > 12f) 0f else 0.5f - 0.5f * cos(calm.value * 3.2f); brassKnob(knob, 23 * dp, if (held) 1f else beat) } } } } }

/** Reading with the finger, tape and words together. With [ask] the words stay dark, and once the finger is home they are the answers: nothing moves to make room for them. */
@Composable internal fun ReadBench(r: Reading, lifted: Boolean, fill: Color, name: String? = null, most: Int = 4, ask: ((String) -> Unit)? = null) { Cover(r, lifted, fill); Tape(r.printed, most = most); if (ask == null) WordsOf(r.printed, name) else Words(Lit.OFF, Lit.OFF, Lit.OFF, onTap = ask.takeIf { r.printed.home }) }

internal fun hidden(edge: Edge, up: Double = 0.0) = Reading(edge, P(0.0, edge.rail.pts.minOf { it.y } - 58.0).let { P(it.x, it.y.coerceAtLeast(-HALF - UP + KNOB + 62) + up) })

// ---- The first way in ----

@Composable internal fun ByTouch(stage: Stage) { val rng = stage.rng; var beat by remember { mutableIntStateOf(0) }
    val thin = remember { val t = (if (rng.nextBoolean()) 1 else -1) * rng.nextDouble(9.0, 24.0); splinter().map { spin(it, P.O, t) }.let { e -> val c = e.middle; e.map { it - c } } }
    val pretty = remember { tri(60.0, 60.0, 196.0).let { e -> val c = e.middle; Edge(e.ps.map { it - c }, soft = mapOf(0 to 46.0, 1 to 46.0, 2 to 46.0)) } }
    val one = remember { hidden(thin) }; val two = remember { hidden(pretty) }
    // Someone who comes back can read an edge already. Now it is one that nobody expects, and it wants its name before it is seen.
    val strange = remember { if (stage.depth > 1) buried(rng, stage.pose()) else null }; val leave = { stage.done(if (strange != null) keep(strange) else keep(thin)) }
    when (beat) {
        0 -> if (strange != null) Unseen(stage, strange) { beat = 1 } else First(stage, one, thin) { beat = 1 }
        1 -> Second(stage, two, pretty, { beat = 2 }, leave)
        2 -> PullIt(stage, onEnd = { beat = 3 })
        3 -> BreakIt(stage) { beat = 4 }
        else -> NameIt(stage, leave) } }
private fun keep(p: CountName) = Keepsake("A name counts 'every' side. A corner that points 'in' is a corner too.", "closed + straight + ${p.n} sides", "Under the cloth lay ${article(p.n)}, with ${if (p.inward == 1) "one corner" else "${p.inward} corners"} pointing in.")
private fun keep(thin: Edge) = Keepsake("Ask the edge. A 'triangle' is 'closed', 'straight' and has '3 sides', however it is turned or stretched.", "closed + straight + 3 sides", "The splinter under the cloth, with corners of ${degrees(thin.ps)}, is as much a triangle as any.")

@Composable internal fun First(stage: Stage, r: Reading, thin: Edge, onNext: () -> Unit) { val feel = rememberFeel(); var pick by remember { mutableIntStateOf(-1) }; val sound = LocalSounds.current
    val cards = remember { listOf(tri(60.0, 60.0, 100.0).sit(stage.pose(), stage.rng), thin.sized(104.0), ring(4, 0, true, stage.rng).sized(104.0)).shuffled(stage.rng) }
    val home = r.printed.home; val seen = pick >= 0
    val task = when { !r.touched -> "Something lies under here. Pull the knob and follow its 'edge'."
        !r.on -> "Move about until the hole takes hold of an edge."
        !home && r.printed.done == 0 -> "It holds on. Now go all the way round."
        !home -> listOf("One straight piece. Keep going.", "Two. Where will it turn next?", "Three. Is that the way home?")[(r.printed.done - 1).coerceIn(0, 2)]
        !seen -> "Home! Two of these fit your tape. Which one is it?"
        cards[pick].ps.size == 4 -> "That one would print 4 bars. It was the 'splinter'!"
        corners(cards[pick].ps).min() > 30 -> "It was the 'splinter'! The tape could not tell those two apart."
        else -> "The 'splinter'! The neat one would print the very 'same' tape." }
    Table(task, foot = { maxOf(mainHigh(), 78.dp * LocalRoomy.current) }, pad = { if (seen) MainButton("Another cloth", onNext) else if (!home) QuietButton("Next bit", { r.next(feel) })
        else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { cards.forEachIndexed { i, e -> Swatch(e, if (e.ps.size == 4) "a shape with four sides" else if (corners(e.ps).min() < 30) "a long thin splinter" else "a neat triangle", Modifier.weight(1f), tall = 78.dp * LocalRoomy.current, fill = Shop.teal) { pick = i; sound.good() } } } }) {
        ReadBench(r, seen, Shop.madder, if (seen) "triangle" else null) } }

@Composable internal fun Second(stage: Stage, r: Reading, shape: Edge, onMore: () -> Unit, onEnd: () -> Unit) { val feel = rememberFeel(); var up by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Boolean?>(null) }; val home = r.printed.home
    val p = remember { IsIt(listOf(shape)) }; val deep = stage.depth > 1; val q = remember { WhatBroke(shape) }; var word by remember { mutableStateOf<String?>(null) }; val sound = LocalSounds.current
    val task = when { !home && r.printed.marks.any { it == Mark.SOFT } -> "Feel that corner? It never clicks."
        !home -> "Another one. Read its edge."
        // Someone who can already read the edge says what is wrong before seeing anything.
        deep && word == null -> "Home, with three pieces. Does one of these words 'fail'?"
        deep && word == q.answer -> "Yes: its corners 'bend'. Three points, and still no triangle!"
        deep && word == NONE -> "It looks like a triangle, but its corners 'bend'. So its edge is not 'straight'."
        deep -> "'${cap(word!!)}' holds. But its corners 'bend', so its edge is not 'straight'."
        !up -> "Home, with three pieces. But one word stays 'dark'."
        said == null -> "The pretty one! Is it a triangle?"
        said == true -> "It looks like one. But its corners 'bend', so its edge is not 'straight'."
        else -> "Right. The splinter was one, but this one 'bends' at its corners." }
    LaunchedEffect(up, home) { if (up || home) stage.asked() }
    fun tell(w: String) { word = w; up = true; if (w == q.answer) sound.good(); stage.answered(q, w, guess = 0.25, look = shape.look, stage = 2) }
    Table(task, foot = { mainHigh() }, pad = { when { !home -> QuietButton("Next bit", { r.next(feel) })
        deep && word == null -> QuietButton("None fails: a triangle", { tell(NONE) })
        deep -> { MainButton("Pull one about", onMore); QuietButton("Stop here", onEnd) }
        !up -> MainButton("Lift the cloth", { up = true })
        said == null -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { for (yes in listOf(true, false)) Choice(if (yes) "Yes" else "No", Modifier.weight(1f)) { said = yes; stage.answered(p, if (yes) "yes" else "no", guess = 0.5, look = shape.look, stage = 2, turned = 0.0) } }
        else -> { MainButton("Pull one about", onMore); QuietButton("Stop here", onEnd) } } }) { ReadBench(r, up, Shop.marigold, ask = if (deep && word == null) ::tell else null) } }

// ---- Pull it: what can change while it stays a triangle ----

@Composable internal fun PullIt(stage: Stage, onEnd: () -> Unit) { val rng = stage.rng; val sound = LocalSounds.current
    val start = remember { val q = tri(rng.nextDouble(50.0, 66.0), rng.nextDouble(48.0, 62.0), 190.0).sit(stage.pose(), rng).ps; Figure.of("ABC", q[0], q[1], q[2]) }
    var fig by remember { mutableStateOf(start) }; var held by remember { mutableStateOf("A") }; var flats by remember { mutableIntStateOf(0) }; var least by remember { mutableFloatStateOf(90f) }; var stuck by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }
    val q = fig.ps("ABC"); val long = (0..2).maxOf { q[it] far q[(it + 1) % 3] }; val flat = 2 * area(q) / long < 1.0; val thin = if (flat) 0.0 else corners(q).min()
    val task = when { flat -> "'Flat': nothing is inside, so there is nothing to name. Pull it open again."
        !moved -> "Make it look as little like a triangle as you can. Pull a corner."
        flats > 0 -> "Open again, and it is a triangle again. Only 'flat' stopped it."
        stuck -> "Pull one corner right past the other two."
        thin < 14 -> "Wild, and not one mark on the tape has changed."
        else -> "Go further. Watch the tape: what would change it?" }
    Table(task, pad = { MainButton("Now break it", onEnd, enabled = moved && least < 20f) }) {
        Box(Modifier.fillMaxWidth().tall(330)) { Board(fig, { n -> moved = true; val ps = n.ps("ABC"); val others = "ABC".filter { "$it" != held }.map { n["$it"] }; val l = (0..2).maxOf { ps[it] far ps[(it + 1) % 3] }
            // A finger can never lay three corners in one row by itself, so the last few steps help.
            fig = if (2 * area(ps) / l < 7 && (others[0] far others[1]) > 20) n.drag(held, foot(n[held], others[0], others[1])) else n
            val c = fig.ps("ABC"); val f = 2 * area(c) / l < 1.0; if (f && !flat) { flats++; sound.thud() }; if (!f) least = min(least, corners(c).min().toFloat()) else least = 0f },
            view = Span(P(-158, -158), P(158, 158)), letters = emptyList(), color = Shop.madder, fill = Shop.madder.copy(alpha = 0.86f), ink = Shop.madderDeep, paper = Shop.wood, says = "A triangle to pull about", under = { wood(Rect(Offset.Zero, size)) },
            onHold = { held = it }, onLift = { _, trail -> stuck = stage.hand(trail).most.let { it == Drag.STUCK || it == Drag.STILL } }) }
        Tape(if (flat) Printed(emptyList()) else Edge(q).tape())
        if (flat) Words(Lit.OFF, Lit.OFF, Lit.OFF) else Words(Lit.ON, Lit.ON, Lit.ON, joined = "triangle") } }

// ---- Break it: each tool puts out one word ----

/** Side [i] bent, or straight again. */
internal fun Edge.bending(i: Int): Edge = copy(bend = if (i in bend) bend - i else bend + (i to 0.17))
/** An opening cut at the end of side [i]. */
internal fun Edge.opened(i: Int, wide: Double = 0.3): Edge { if (open) return this; val n = ps.size; val turned = List(n) { ps[(i + 1 + it) % n] }; val a = turned.last(); val b = turned.first(); return Edge(turned + (a + (b - a) * (1 - wide)), open = true, bend = bend.mapKeys { (k, _) -> (k - i - 1).mod(n) }) }
/** A new corner pulled out of side [i]. */
internal fun Edge.cornered(i: Int): Edge { val a = ps[i]; val b = ps[(i + 1) % ps.size]; val out = if (org.navgurukul.geometry.core.geo.signedArea(ps) > 0) -1.0 else 1.0; val e = Edge(ps.take(i + 1) + ((a + b) / 2.0 + (b - a).left * (out * 0.24)) + ps.drop(i + 1), open, bend.filterKeys { it != i }.mapKeys { (k, _) -> if (k > i) k + 1 else k }); return if (e.clean()) e else this }

private enum class Tool(val say: String, val word: String) { BEND("Bend", STRAIGHT), OPEN("Cut", CLOSED), CORNER("Add a corner", THREE) }
@Composable private fun BreakIt(stage: Stage, onEnd: () -> Unit) { val whole = remember { tri(stage.rng.nextDouble(48.0, 62.0), stage.rng.nextDouble(50.0, 66.0), 186.0).sit(stage.pose(), stage.rng).let { e -> val c = e.middle; e.map { it - c } } }
    var e by remember { mutableStateOf(whole) }; var tool by remember { mutableStateOf<Tool?>(null) }; val out = remember { mutableStateListOf<String>() }; val feel = rememberFeel(); val cloth = rememberWeave(Shop.madder); val t = e.tape(); var size by remember { mutableStateOf(IntSize(1, 1)) }
    val name = if (e.open || !e.straight) null else sidesName(e.sides)
    fun use(i: Int) { val k = tool ?: return; val was = e; e = when (k) { Tool.BEND -> e.bending(i); Tool.OPEN -> e.opened(i); Tool.CORNER -> if (e.sides < 8) e.cornered(i) else e }; if (e != was) { feel(if (k == Tool.OPEN) Mark.END else Mark.NOTCH); if (k.word !in out) out += k.word } }
    val fails = e.fails; val more = if (out.size < 3) " Mend it, then try another tool." else ""
    val task = when { tool == null && e == whole -> "Each tool puts out one word. Choose a tool."
        e == whole -> if (tool!!.word in out && out.size < 3) "Take another tool, then tap a side." else "Now tap a side."
        name != null && e.sides > 3 -> "${e.sides} corners now: ${article(e.sides)}.$more"
        fails.size == 1 -> "'${cap(fails[0])}' is out, and so is the name.$more"
        else -> (if (fails.size == 3) "All three words" else "'${cap(fails[0])}' and '${fails[1]}'") + " are out.$more" }
    fun view(s: Size) = View(s.let { Offset(it.width / 2, it.height / 2) }, min(s.width, s.height) / 300f)
    Table(task, pad = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (k in Tool.entries) Choice(k.say, Modifier.weight(if (k == Tool.CORNER) 1.75f else 1f), on = tool == k) { tool = k } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (e != whole) QuietButton("Mend it", { e = whole }); MainButton("Next", onEnd, enabled = out.size == 3) } }) {
        Box(Modifier.fillMaxWidth().tall(300).onSizeChanged { size = it }) { val v = view(Size(size.width.toFloat(), size.height.toFloat()))
            Canvas(Modifier.fillMaxSize().testTag("break").semantics { contentDescription = "The shape. " + t.say() }.finger({ true }, onUp = { at, _ -> val p = v.back(at); val i = nearSide(e, p); if (i != null) use(i) })) { wood(Rect(Offset.Zero, this.size)); val w = view(this.size); val p = e.path(w); if (e.open) cord(p, Shop.madderDeep, 8.dp) else patch(p, cloth)
                if (tool != null && !(tool == Tool.OPEN && e.open)) for (i in 0 until e.sides) { val m = w.at(middle(e, i)); drawCircle(Shop.chalk, 11.dp.toPx(), m); drawCircle(Shop.ink, 11.dp.toPx(), m, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))) } }
            if (tool != null) for (i in 0 until e.sides) Ear("side ${i + 1}", v.at(middle(e, i))) { use(i) } }
        Tape(t, most = 4); Words(if (e.open) Lit.OUT else Lit.ON, if (e.straight) Lit.ON else Lit.OUT, if (e.sides == 3) Lit.ON else Lit.OUT, sides = e.sides, joined = name) } }
/** The middle of side [i], on the drawn edge. */
internal fun middle(e: Edge, i: Int): P { val r = e.rail; val from = if (e.open) (if (i == 0) 0.0 else r.stops[i - 1].at) else r.stops[i].at; val to = if (e.open) (if (i < r.stops.size) r.stops[i].at else r.length) else if (i + 1 < r.stops.size) r.stops[i + 1].at else r.length; return r.at((from + to) / 2) }
internal fun nearSide(e: Edge, p: P, within: Double = 34.0): Int? { val s = e.rail.nearest(p); if ((e.rail.at(s) far p) > within) return null; return e.rail.stops.indexOfLast { it.at <= s + 1e-9 }.let { if (e.open) it + 1 else it.coerceAtLeast(0) } }

// ---- Letters: the name is a walk ----

@Composable private fun NameIt(stage: Stage, onEnd: () -> Unit) { val shape = remember { tri(stage.rng.nextDouble(40.0, 60.0), stage.rng.nextDouble(50.0, 74.0)).sit(stage.pose(), stage.rng) }; val abc = listOf('A', 'B', 'C'); val found = remember { mutableStateListOf<String>() }; var picked by remember { mutableStateOf("") }; var again by remember { mutableStateOf("") }; val sound = LocalSounds.current
    LaunchedEffect(picked) { if (picked.length == 3) { if (picked !in found) { again = ""; found += picked; sound.good() } else again = picked; delay(if (stage.still) 1 else 700); picked = "" } }
    Table(when { again.isNotEmpty() && found.size < 3 -> "You have '△$again' already. Start somewhere else, or go the other way."; found.isEmpty() -> "Name it by walking. Touch its corners in the order you meet them."; found.size == 1 -> "That is '△${found[0]}'. Now start somewhere else, or go the other way."; found.size == 2 -> "Another name for the same edge! Find one more."; else -> "All of these walk the same edge, so all of them are right." },
        pad = { MainButton("Keep this", onEnd, enabled = found.size > 2) }) {
        LetterBoard(shape, abc, picked, Modifier.fillMaxWidth().tall(320, 1.6f)) { c -> if (picked.length < 3) picked += c }
        Box(Modifier.fillMaxWidth().heightIn(min = 76.dp), Alignment.Center) { org.navgurukul.geometry.kit.geo.Geo(if (found.isEmpty()) (if (picked.isEmpty()) "△ …" else "△$picked") else found.joinToString(" = ") { "△$it" }, style = org.navgurukul.geometry.kit.display(if (found.size > 3) 20.sp else 25.sp, Ella.ink).copy(textAlign = TextAlign.Center)) } } }

/** A shape with letters at its corners, and a thread that follows them in the order they are touched. */
@Composable internal fun LetterBoard(shape: Edge, letters: List<Char>, picked: String, modifier: Modifier = Modifier, done: Boolean = false, onPick: (Char) -> Unit) { val spots = org.navgurukul.geometry.kit.geo.rememberNames(); val weave = rememberWeave(Shop.mint); val feel = rememberFeel(); var size by remember { mutableStateOf(IntSize(1, 1)) }; val q = shape.ps; var live by remember { mutableStateOf<Offset?>(null) }; val now = org.navgurukul.geometry.kit.latest(picked)
    fun plot(s: Size, dp: Float) = org.navgurukul.geometry.kit.geo.Plot.fit(q, s, 48 * dp)
    val order = picked.map { letters.indexOf(it) }; val dp = androidx.compose.ui.platform.LocalDensity.current.density
    fun touch(at: Offset, wide: Float): Boolean { val p = plot(Size(size.width.toFloat(), size.height.toFloat()), dp); val i = q.indices.minBy { (p.at(q[it]) - at).getDistance() }; if ((p.at(q[i]) - at).getDistance() > wide * dp || letters[i] in now.f) return false; feel(Mark.NOTCH); onPick(letters[i]); return true }
    Box(modifier.onSizeChanged { size = it }) {
        Canvas(Modifier.fillMaxSize().testTag("letters").semantics { contentDescription = "A shape with corners " + letters.joinToString(", ") + if (picked.isEmpty()) "" else ". Your thread: " + picked.toList().joinToString(", ") }.finger(onDown = { at -> touch(at, 40f); live = at; !done }, onMove = { at, _ -> live = at; if (!done) touch(at, 26f) }, onUp = { _, _ -> live = null })) {
            wood(Rect(Offset.Zero, this.size)); val p = plot(this.size, density); val o = q.map { p.at(it) }; patch(pathOf(o, true), weave, wide = 4.dp); for (i in q.indices) p.ink.line(o[i], o[(i + 1) % q.size], 1.5.dp.toPx())
            val thread = order.map { o[it] }; val w = 4.5.dp.toPx(); val whole = if (picked.length == letters.size) thread + thread.first() else thread
            // Marigold on wood is hard to see alone, so the thread has a dark edge.
            for ((c, by) in listOf(Shop.indigoDeep to 3.5.dp.toPx(), Shop.marigold to 0f)) { for ((a, b) in whole.zipWithNext()) drawLine(c, a, b, w + by, StrokeCap.Round); if (picked.length < letters.size && thread.isNotEmpty()) live?.let { drawLine(c, thread.last(), it, w + by, StrokeCap.Round) } }
            thread.forEachIndexed { i, a -> drawCircle(Shop.brassDark, 7.dp.toPx(), a); drawCircle(Shop.brass, 5.5.dp.toPx(), a); if (i == 0) drawCircle(Shop.madder, 12.dp.toPx(), a, style = Stroke(2.6.dp.toPx())); p.ink.dot(a, if (i == 0) 13.dp.toPx() else 7.dp.toPx()) }
            if (picked.length == letters.size) crossing(order.map { q[it] })?.let { x -> val c = p.at(x); drawCircle(Shop.madder.copy(alpha = 0.25f), 20.dp.toPx(), c); drawCircle(Shop.madder, 20.dp.toPx(), c, style = Stroke(3.dp.toPx())) }
            names(p, spots, q.indices.map { org.navgurukul.geometry.kit.geo.name("${letters[it]}", q[it], size = 25f, color = Shop.ink) }, Shop.wood) }
        val p = plot(Size(size.width.toFloat(), size.height.toFloat()), dp); q.indices.forEach { i -> Ear("corner ${letters[i]}", p.at(q[i])) { if (letters[i] !in now.f && !done) { feel(Mark.NOTCH); onPick(letters[i]) } } } } }
/** Where a closed walk runs over itself, if it does. */
internal fun crossing(q: List<P>): P? { val n = q.size; for (i in 0 until n) for (j in i + 2 until n) if (!(i == 0 && j == n - 1)) org.navgurukul.geometry.core.geo.meetPieces(q[i], q[(i + 1) % n], q[j], q[(j + 1) % n])?.let { return it }; return null }
