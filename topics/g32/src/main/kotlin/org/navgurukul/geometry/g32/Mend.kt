package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** What each wrong rule would make of a box, tried out by hand. A question of the same kind follows, where the wrong rule gives another answer. */
@Composable internal fun Mend(stage: Stage, bug: String) { var asked by remember { mutableStateOf<Q?>(null) }; val q = asked
    if (q != null) { AskOne(stage, q, false, { stage.answered(q, it.given, it.right, guess = it.guess, look = it.look, stage = q.stage, turned = it.turned) }) { stage.done(Keep.mend(bug)) }; return }
    val go = { asked = check(bug, stage.rng, stage); stage.asked() }
    when (bug) { Bug.ANY -> MoveOne(stage, go); Bug.FOUR -> StepByStep(stage, go); Bug.NEAR -> NearestOne(stage, go); Bug.SEEN -> Behind(stage, go); Bug.TWICE -> Loose(stage, go); Bug.FRONT -> Round(stage, go); Bug.FACE -> OffTheEdge(stage, go); else -> OtherWay(stage, go) } }
/** A question on which the wrong rule shows itself. */
internal fun check(bug: String, rng: Random, stage: Stage): Q { val family = when (bug) { Bug.ANY, Bug.FOUR -> Make.CLOSES; Bug.NEAR -> Make.MEETS; Bug.SEEN, Bug.TWICE -> Make.COUNT; Bug.FRONT -> Make.PHOTOS; else -> Make.WALK }; return generateSequence { Make.one(family, rng, stage.world) }.first { it.bugAnswers[bug] != null && it.difficulty < 0.7 } }

/** Four in a row with both flaps on one side: one square has to go to the other side. */
@Composable private fun MoveOne(stage: Stage, go: () -> Unit) { val hour = Hour.BENCH; val start = remember { Shapes.turned(Shapes.ONE_SIDED, stage.rng.nextInt(4), stage.rng.nextBoolean()).let { c -> val w = c.maxOf { it.first } + 1; val h = c.maxOf { it.second } + 1; c.map { it.first + (7 - w) / 2 to it.second + maxOf(0, (5 - h) / 2) } } }; var cells by remember { mutableStateOf(start) }; var f by remember { mutableStateOf<Folder?>(null) }; var up by remember { mutableStateOf(false) }; var ever by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    val fair = cells.size == 6 && Shapes.joined(cells); val closes = fair && Shapes.closes(cells); val clash = remember(f) { f?.let { Shapes.clashes(it.mat.cells).flatten().toSet() } ?: emptySet() }; val done = f != null && !f!!.busy && f!!.folded.size == 5
    LaunchedEffect(done) { if (done) { ever = true; if (closes) sounds.good() else sounds.thud() } }
    val say = if (f == null) (if (!ever) "Six joined squares. Will they always 'close'? Fold these up." else if (!fair) "All six must be joined by whole sides." else "Move 'one' square to a place where it is wanted, then fold again.") else if (!done) "Up it goes." else if (closes) "Now it 'closes': every panel has a place of its own." else "The striped panels want the 'same place', so the box stays open."
    Place(say, hour, high = 84, pad = { if (f == null) Go("Fold it", enabled = fair && (!ever || cells.toSet() != start.toSet())) { f = Folder(Mat(Lanterns.settled(cells)), 24.0, 34.0, stage.still).also { if (stage.still) it.foldAll() } } else if (done) { if (closes) Go("One question", onClick = go) else Go("Unfold it") { f = null } } }) { Workbench(cells, { cells = it }, f, hour, clash, edit = f == null && ever, onRise = { f?.foldAll(gap = 0.12) }) } }

/** The staircase, folded one step at a time. */
@Composable private fun StepByStep(stage: Stage, go: () -> Unit) { val hour = Hour.MORNING; val f = remember { Folder(Mat(Shapes.turned(Shapes.STAIRS, stage.rng.nextInt(4), stage.rng.nextBoolean())), if (stage.rng.nextBoolean()) 20.0 else -20.0, 56.0, stage.still) }; val order = remember { f.mat.net.hinges.map { it.face } }; val sounds = LocalSounds.current; val done = f.folded.size == 5; val n = f.folded.size
    fun step() { order.firstOrNull { it !in f.folded }?.let { f.fold(f.folded + it); sounds.pop() } }
    Place(if (n == 0) "No 'four in a row' here. Fold a step at a time: can it still close?" else if (!done || f.busy) "Bottom and ${if (n == 1) "one wall" else "$n more"}. No two panels in one place so far." else "It 'closes': bottom, four walls and a lid. No row of four was needed.", hour, high = 84, pad = { if (done && !f.busy) Go("One question", onClick = go) else Go("Fold a step", enabled = !done && !f.busy) { step() } }) { MatView(f, hour, Card.MANGO, "A staircase of six panels, $n folded", drag = true, tint = { if (it == 0 || it in f.folded) Color(0xFFFFC46B) else null }, onTap = { if (!f.busy) step() }) } }

/** The two sides that look nearest, watched while the mat is pinched shut. */
@Composable private fun NearestOne(stage: Stage, go: () -> Unit) { val hour = Hour.MORNING; val rng = stage.rng; val set = remember { generateSequence { val m = Mat(Lanterns.settled(Shapes.any(Shapes.mats, rng))); m to hardSide(m, 2, rng) }.first { (m, s) -> m.nearest(s).let { it != null && it != m.meets[s] } } }; val (m, s) = set; val near = m.nearest(s)!!; val p = remember { Pinching(Folder(m, if (rng.nextBoolean()) 16.0 else -16.0, 70.0, stage.still)) }; var note by remember { mutableStateOf("") }; val met = s in p.joined
    LaunchedEffect(met, p.f.busy) { if (met && !p.f.busy) p.f.show(s) }
    Place(if (met) "The gold side met the 'green' one. The near one was only near on 'paper'." else note.ifEmpty { "The gold and violet sides lie close. Do they 'meet'? Pinch and see." }, hour, high = 84, pad = { if (met) Go("One question", enabled = !p.f.busy, onClick = go) else Sum("Two fingers, or tap a glowing corner", hour, size = 16) }) { PinchBench(p, hour, false, null, {}, buildMap { put(near, Color(0xFFB59BE8)); if (met) put(m.meets[s], MATE); put(s, SPLASH) }, { note = "" }, { note = it }) } }

/** What a picture leaves out: the dashed parts, found one by one. */
@Composable private fun Behind(stage: Stage, go: () -> Unit) { val hour = Hour.GLASS; val corners = remember { stage.rng.nextBoolean() }; val b = remember { Body(true, 4, false) }; val eye = remember { Eye(if (stage.rng.nextBoolean()) 70.0 else 20.0, 24.0) }; val front = remember { b.front(eye.turn, eye.lift) }; var found by remember { mutableStateOf(emptySet<Int>()) }; val path = remember { Path() }; val sounds = LocalSounds.current
    val back = remember { if (corners) b.solid.corners.indices.filter { c -> b.solid.faces.indices.none { front[it] && c in b.solid.faces[it] } } else b.solid.edges.indices.filter { !front[b.solid.edges[it].left] && !front[b.solid.edges[it].right] } }; val all = if (corners) 8 else 12; val seen = all - back.size; val word = if (corners) "corners" else "edges"; val done = found.size == back.size
    Place(if (done) "'$all' $word: $seen in front and ${back.size} behind. The dashed lines are part of the box." else if (corners) "At a glance the picture shows 7 corners. Tap the 'dashed' one behind." else "At a glance the picture shows 9 edges. Tap each 'dashed' one behind.", hour, high = 84, pad = { if (done) Go("One question", onClick = go) else Sum("$seen + '${found.size}' = ${seen + found.size} $word", hour) }) { val size = constraints.box(); val px = dp(1.dp)
        fun at(i: Int): Offset { val v = b.sight(eye, size); return if (corners) v.at(b.points[i]) else b.solid.edges[i].let { (v.at(b.points[it.a]) + v.at(b.points[it.b])) / 2f } }
        fun tap(i: Int) { if (i !in found) { found = found + i; sounds.pop() } }
        Canvas(Modifier.fillMaxSize().testTag("behind").semantics { contentDescription = "A box with dashed lines behind" }.finger({ true }, { _, by -> eye.turn -= by.x / px * 0.5; eye.lift = (eye.lift + by.y / px * 0.35).coerceIn(8.0, 80.0) }, { p, tapped -> if (tapped) back.map { i -> val v = b.sight(eye, size); i to if (corners) (p - at(i)).getDistance() else b.solid.edges[i].let { off(p, v.at(b.points[it.a]), v.at(b.points[it.b])) } }.minByOrNull { it.second }?.takeIf { it.second < 30 * px }?.let { tap(it.first) } })) { val v = b.sight(eye, size); floor(v, hour.ink.copy(alpha = 0.1f)); body(v, b, path, null, 0); for (i in found) if (corners) { drawCircle(SPLASH, 11 * px, at(i)); drawCircle(Color(0xFF8A5200), 5 * px, at(i)) } else b.solid.edges[i].let { drawLine(SPLASH, v.at(b.points[it.a]), v.at(b.points[it.b]), 7 * px, StrokeCap.Round); drawLine(Color(0xFF17423C), v.at(b.points[it.a]), v.at(b.points[it.b]), 2.4f * px, StrokeCap.Round) } }
        for (i in back) if (i !in found) key(i) { Ghost("Hidden ${if (corners) "corner" else "edge"} ${back.indexOf(i) + 1}", { at(i) }) { tap(i) } } } }

/** Six loose panels with four sides each; pulled together, every two sides become one edge. */
@Composable private fun Loose(stage: Stage, go: () -> Unit) { val hour = Hour.CLAY; val s = remember { Solid.cube(1) }; val eye = remember { Eye(if (stage.rng.nextBoolean()) 30.0 else -28.0, 24.0) }; var gap by remember { mutableFloatStateOf(1f) }; var goal by remember { mutableStateOf<Float?>(null) }; val path = remember { Path() }; val shut = gap == 0f; val sounds = LocalSounds.current; var from by remember { mutableFloatStateOf(0f) }; var y0 by remember { mutableFloatStateOf(0f) }
    rememberFrames(on = goal != null) { dt -> goal?.let { g -> gap = if (g > gap) min(g, gap + dt / 0.8f) else maxOf(g, gap - dt / 0.8f); if (gap == g) goal = null } }; LaunchedEffect(shut) { if (shut) sounds.thud() }
    fun send(to: Float) { if (stage.still) gap = to else goal = to }
    Place(if (shut) "24 sides, but only '12' edges: at each edge 'two' sides have met." else "Six panels with 4 sides each: '24' sides. Slide 'up' to join them.", hour, high = 124, pad = { Sum(if (shut) "24 ÷ 2 = '12 edges'" else "6 × 4 = '24 sides'", hour); if (shut) Go("One question", onClick = go) else Go("Join them", enabled = goal == null) { send(0f) } }) { val size = constraints.box(); val px = dp(1.dp)
        Canvas(Modifier.fillMaxSize().testTag("loose").semantics { contentDescription = "Six square panels, ${if (shut) "joined into a box" else "apart"}"; progressBarRangeInfo = ProgressBarRangeInfo(1 - gap, 0f..1f); setProgress { gap = 1 - it.coerceIn(0f, 1f); true } }.fingerFor(shut, { goal = null; from = gap; y0 = it.y; true }, { at, by -> if (shut) { eye.turn -= by.x / px * 0.5 } else gap = (from - (y0 - at.y) / (size.height * 0.4f)).coerceIn(0f, 1f) }, { _, tapped -> if (!shut && !tapped) send(if (gap < 0.5f) 0f else 1f) })) { val v = sight(eye.turn, eye.lift, s.middle, Offset(size.width / 2, size.height / 2), min(size.width, size.height) * 0.30f); val fs = s.faces.mapIndexed { i, f -> f.map { s.corners[it] + s.normal(i) * (gap * 0.52) } }; floor(v, hour.ink.copy(alpha = 0.08f), z = -0.6)
            for (f in order(v, fs)) { val o = fs[f].map(v::at); val out = outward(fs[f]) dot v.toward > 0; val n = outward(fs[f]).let { if (out) it else -it }; path.shape(o); drawPath(path, shaded(if (out) Color(0xFFF1B36A) else Color(0xFFFFE6C0), light(v, n)).copy(alpha = 0.94f)); val c = o.reduce(Offset::plus) / 4f; for (k in 0..3) { val (a, z) = lip(o[k], o[(k + 1) % 4], c, 2.2f * px); drawLine(Color(0xFFC0302A), a, z, 4 * px, StrokeCap.Round) } } } } }

/** The photo said four. Walk round it. */
@Composable private fun Round(stage: Stage, go: () -> Unit) { val hour = Hour.NOON; val goods = remember { Goods.of(stage.scene().life) }; val pile = remember { generateSequence { Pile.any(2, 2, stage.rng, false) }.first { it.total - it.front.sum() >= 3 } }; val y = remember { Yard(pile, 0.0, 0.0, stage.still) }; var far by remember { mutableFloatStateOf(0f) }; val flat = pile.front.sum(); val seen = far > 35
    LaunchedEffect(y.eye.turn, y.eye.lift) { far = maxOf(far, abs(y.eye.turn).toFloat(), y.eye.lift.toFloat()) }
    Place(if (!seen) "The photo shows '$flat' squares. Drag to walk round: is that every crate?" else "'${pile.total}' crates. Behind each square of the photo there can be more.", hour, high = 124, pad = { Row2(pile, hour, seen); if (seen) Go("One question", onClick = go) }) { PileBench(y, hour, goods, walk = true) } }
@Composable private fun Row2(p: Pile, hour: Hour, seen: Boolean) = Reach { Photo(Shot.FRONT, p, hour, 66); Sum(if (seen) "photo ${p.front.sum()},  pile '${p.total}'" else "photo '${p.front.sum()}',  pile ?", hour) }

/** A walk along a diagonal and an edge, with a bead to pull it off the edge. */
@Composable private fun OffTheEdge(stage: Stage, go: () -> Unit) { val hour = Hour.CLAY; val b = remember { Block(LAID, Brick.Over.FRONT_TOP, stage.still, 1.0) }; val best = b.length() < 26.35; var moved by remember { mutableStateOf(false) }; val flat = b.open == 1.0; val sounds = LocalSounds.current
    LaunchedEffect(best) { if (best) sounds.good() }
    Place(if (flat) "Laid flat it is one 'straight' line. The walk along the edge had a corner." else if (best) "'${tenth(b.length())} cm': cutting across the top saves almost 4 cm. Now lay it flat." else if (!moved) "Along the edge at the end: '$EDGE cm'. Slide the bead off the corner." else if (b.length() > LAID.faceThenEdge.toDouble() - 0.05) "Back at '$EDGE cm'. Slide the bead along the pale edge." else "Shorter! Keep sliding while the number falls.", hour, high = 124, pad = { Sum("thread '${tenth(b.length())} cm'", hour); if (flat) Go("One question", onClick = go) else if (best) Go("Lay it flat", enabled = !b.busy) { b.tighten(); b.away(1.0) } else Reach { Pick("‹", says = "Bead left") { b.bead = (b.bead - 0.05).coerceAtLeast(0.0); moved = true }; Pick("›", says = "Bead right", enabled = b.bead < 1) { b.bead = (b.bead + 0.05).coerceAtMost(1.0) } } }) { BrickBench(b, hour, slides = !best && !b.busy && b.open == 0.0, opens = best && !flat) { moved = true } } }

/** The two walls are only one way to open a box. */
@Composable private fun OtherWay(stage: Stage, go: () -> Unit) { val hour = Hour.CLAY; val b = remember { Block(LAID, Brick.Over.WALLS, stage.still).also { it.open = 1.0 } }; var tried by remember { mutableStateOf(setOf(Brick.Over.WALLS)) }; val all = tried.size == 3
    Place(if (tried.size == 1) "Two walls laid flat, the thread straight: '$WALL cm'. Open 'another' pair." else if (!all) "'${tenth(b.length())} cm' on this sheet. One more opening to try." else "Straight on all three sheets, but only front and top gives '$NEAR cm'.", hour, high = 124, pad = { Reach { for (o in Brick.Over.entries) Pick(when (o) { Brick.Over.WALLS -> "Front + right"; Brick.Over.FRONT_TOP -> "Front + top"; else -> "Left + top" }, on = b.over == o, enabled = !b.busy) { b.choose(o); b.away(1.0); tried = tried + o } }; if (all) Go("One question", enabled = !b.busy, onClick = go) else Sum("thread '${tenth(b.length())} cm'", hour) }) { BrickBench(b, hour, slides = false, opens = false) } }
