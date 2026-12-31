package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlinx.coroutines.launch
import kotlin.math.min

/** What someone answered, and how the figure looked. */
internal class Told(val given: String, val right: Boolean, val hints: Int, val guess: Double, val look: Look? = null, val turned: Double? = null)

/** One question. Every family is answered with its own hands. */
@Composable internal fun AskOne(stage: Stage, q: Q, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) = when (val t = q.task) {
    is Task.Cards -> CardsAsk(stage, q, t.cards, help, onTold, onDone)
    is Task.Meets -> SideAsk(stage, q, t.mat, t.side, false, help, onTold, onDone)
    is Task.Facing -> SideAsk(stage, q, t.mat, t.panel, true, help, onTold, onDone)
    is Task.Count -> CountAsk(stage, q, t, help, onTold, onDone)
    is Task.Photos -> if (t.ask == Task.Shot.SIDE) PaintAsk(stage, q, t.pile, help, onTold, onDone) else CrateAsk(stage, q, t, help, onTold, onDone)
    is Task.Walk -> WalkAsk(stage, q, t, help, onTold, onDone) }

/** What a learner has picked but not yet said: violet, and always with a tick on it, so that it is never taken for the marked one. */
internal val PICKED = Color(0xFF7550C8)

/** Up to three nudges, one tap each. */
private class Help(val nudges: List<String>, val on: Boolean) { var open by mutableIntStateOf(0) }
@Composable private fun Nudge(h: Help, hour: Hour) { if (h.open > 0) Tell(h.nudges[h.open - 1], hour, Modifier.fillMaxWidth(), sans(16.sp, hour.ink, FontWeight.SemiBold, androidx.compose.ui.text.style.TextAlign.Center)) }
@Composable private fun Hint(h: Help) { if (h.on) Pick(if (h.open == 0) "Hint" else "Next hint", enabled = h.open < 3) { h.open++ } }

/** Six squares to look at and, later, to watch folding. */
@Composable internal fun BoxWithConstraintsScope.MatView(f: Folder, hour: Hour, card: Card, says: String, marks: Map<Int, Color> = emptyMap(), glow: Set<Int> = emptySet(), tint: (Int) -> Color? = { null }, see: Float = 1f, stones: Boolean = true, drag: Boolean = false, onTap: ((Int) -> Unit)? = null, over: DrawScope.(Scene3) -> Unit = {}) { val size = constraints.box(); val px = dp(1.dp); val path = remember { Path() }
    rememberFrames(on = f.busy) { f.step(it) }
    fun hit(at: Offset): Int? { val v = f.sight(size); val fs = f.faces(); return order(v, fs).asReversed().firstOrNull { holds(fs[it].map(v::at), at) } }
    val m = if (!drag && onTap == null) Modifier else Modifier.finger({ true }, { _, by -> if (drag) { f.eye.turn -= by.x / px * 0.5; f.eye.lift = (f.eye.lift + by.y / px * 0.35).coerceIn(f.below, 88.0) } }, { at, tapped -> if (tapped) hit(at)?.let { onTap?.invoke(it) } })
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }.then(m)) { val v = f.sight(size); val fs = f.faces(); if (stones) floor(v, hour.ink.copy(alpha = 0.10f)); val shut = f.folded.size == 5 && !f.busy; panels(v, f.mat, fs, card, path, if (shut && f.mat.closes) f.mat.outer.toSet() else emptySet(), marks, if (shut) glow else emptySet(), tint = tint, see = see); over(v) } }

/** One mat: does it close? Four: which of them do? They are folded for you afterwards. */
@Composable private fun CardsAsk(stage: Stage, q: Q, cards: List<List<Cell>>, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.BENCH; val h = remember { Help(q.nudges, help) }; var chosen by remember { mutableStateOf(emptySet<Int>()) }; var told by remember { mutableStateOf<String?>(null) }; val one = cards.size == 1
    val mats = remember { cards.map { val p = stage.pose(); Folder(Mat(Lanterns.settled(it)), (p.tilt - 0.5) * 80, 90.0, stage.still) } }; val clash = remember { mats.map { Shapes.clashes(it.mat.cells).flatten().toSet() } }; val sounds = LocalSounds.current
    fun answer(given: String) { told = given; val right = given == q.answer; if (right) sounds.good(); onTold(Told(given, right, h.open, if (one) 0.5 else 1.0 / 15, mats.random(stage.rng).look())); for (f in mats) f.foldAll(gap = 0.1) }
    // A box that closes shows three of its faces; one that does not turns its doubled place to us.
    LaunchedEffect(told) { if (told != null) mats.forEachIndexed { i, f -> val at = Shapes.clashes(f.mat.cells).firstOrNull()?.last()?.let(f::facing) ?: ((if (f.eye.turn < 0) -31.0 else 29.0) to 32.0); launch { f.look(at, 900) }; if (!one) launch { if (stage.still) f.near = 1.25f else androidx.compose.animation.core.animate(1f, 1.25f, animationSpec = androidx.compose.animation.core.tween(900)) { v, _ -> f.near = v } } } }
    val say = if (told == null) q.say else if (one) (if (told == q.answer) "Yes. " else "See it fold. ") + q.why else (if (told == q.answer) "Yes, just ${if ("," in q.answer) "those" else "that one"}. " else "${q.answer.split(",").let { l -> if (l.size == 1) "Mat ${l[0]} closes" else "Mats ${l.dropLast(1).joinToString(", ")} and ${l.last()} close" }}. ") + q.why
    Place(say, hour, high = if (one) 120 else 84, pad = { if (told == null) { Nudge(h, hour); Reach { Hint(h); if (one) { Pick("It closes") { answer("yes") }; Pick("It stays open") { answer("no") } } else Go("These close", enabled = chosen.isNotEmpty()) { answer(Make.which(chosen)) } } } else Go("Go on", onClick = onDone) }) {
        if (one) MatView(mats[0], hour, Card.MANGO, "A mat of six panels", glow = clash[0], drag = told != null)
        else Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(10.dp)) { for (r in 0..1) Row(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { for (i in listOf(2 * r, 2 * r + 1)) { val on = i in chosen; Press({ chosen = if (on) chosen - i else chosen + i }, Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Mat ${i + 1}${if (on) ", chosen" else ""}" }, color = if (on) Color(0xFF3E9A7E) else Color(0xFF1A5B49), shape = CutCornerShape(14.dp), border = null, enabled = told == null) {
            BoxWithConstraints(Modifier.fillMaxSize()) { MatView(mats[i], hour, Card.MANGO, if (told != null) (if (mats[i].mat.closes) "It closes" else "It stays open") else "Six panels", glow = clash[i], stones = false); Canvas(Modifier.fillMaxSize()) { if (on) { drawRect(SPLASH, style = Stroke(4.dp.toPx())); tick(Offset(size.width - 20.dp.toPx(), 20.dp.toPx())) } } } } } } } }
}
internal fun DrawScope.tick(o: Offset, color: Color = SPLASH, on: Color = Color(0xFF3A2000)) { val w = 1.dp.toPx(); drawCircle(color, 11 * w, o); drawLine(on, o + Offset(-5 * w, 0f), o + Offset(-1.4f * w, 4.4f * w), 2.8f * w, StrokeCap.Round); drawLine(on, o + Offset(-1.4f * w, 4.4f * w), o + Offset(5.4f * w, -4.4f * w), 2.8f * w, StrokeCap.Round) }

/** A side that will meet the marked one, or the panel that will lie opposite. Then the mat folds and shows it. */
@Composable private fun SideAsk(stage: Stage, q: Q, mat: Mat, mark: Int, facing: Boolean, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.MORNING; val h = remember { Help(q.nudges, help) }; val truth = if (facing) mat.facing(mark) else mat.meets[mark]; var chosen by remember { mutableStateOf<Int?>(null) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    val pose = remember { stage.pose() }; val f = remember { Folder(mat, (pose.tilt - 0.5) * 90, 88.0, stage.still) }; val p = remember { Pinching(f) }
    fun answer() { val c = chosen ?: return; told = true; val right = c == truth; if (right) sounds.good(); val given = when (val t = q.task) { is Task.Meets -> t.name(c); is Task.Facing -> t.name(c); else -> "" }; onTold(Told(given, right, h.open, if (facing) 0.2 else 1.0 / 13, f.look(), if (facing) null else 90.0 * mat.between(mark / 4, truth / 4).size)); f.foldAll(gap = 0.14) }
    LaunchedEffect(told, f.busy) { if (told && !f.busy) { if (!facing) f.show(mark) else f.look(f.facing(if (f.facing(mark).second > 35 && mark == 0) truth else mark)) } }
    LaunchedEffect(told) { if (told) f.eye.go(f.eye.turn, 48.0, if (stage.still) 1 else 700) }
    val say = if (!told) q.say else if (facing) "${if (chosen == truth) "Yes." else "The 'green' panel lies opposite."} ${q.why}" else "${if (chosen == truth) "Yes, they meet" else "It meets the 'green' side"}, ${q.why}"
    Place(say, hour, high = 96, pad = { if (!told) { Nudge(h, hour); Reach { Hint(h); Go("This one", enabled = chosen != null) { answer() } } } else Go("Go on", onClick = onDone) }) {
        val good = if (chosen == truth) SPLASH else MATE; val line = remember { Path() }
        if (facing) { val gold = Color(0xFFFFC94D); MatView(f, hour, Card.BLUE, "A mat of six panels, one marked", tint = { if (it == mark) gold else if (told && it == truth) Color(0xFF5BD3BD) else if (it == chosen) Color(0xFFC9B6F0) else null }, see = if (told && !f.busy) 0.5f else 1f, drag = told, onTap = if (told) null else { i -> if (i != mark) chosen = i }) { v -> val px = 1.dp.toPx(); val fs = f.faces(); fun mid(p: Int) = fs[p].map(v::at).reduce(Offset::plus) / 4f
                if (!told) chosen?.let { tick(mid(it), PICKED, Color.White) } else if (!f.busy) { for ((p, c) in listOf(truth to Color(0xFF0C8272), mark to Color(0xFFB97800))) { line.shape(fs[p].map(v::at)); drawPath(line, c, style = Stroke(4.5f * px, join = StrokeJoin.Round)) }; line.shape(listOf(mid(mark), mid(truth)), false); drawPath(line, hour.ink, style = Stroke(2.4f * px, pathEffect = DASH)); for (p in listOf(mark, truth)) drawCircle(hour.ink, 4 * px, mid(p)) } }
            if (!told) { val size = constraints.box(); for (i in 0..5) if (i != mark) key(i) { Ghost("Panel ${"ABCDEF"[i]}", { val v = f.sight(size); f.faces()[i].map(v::at).reduce(Offset::plus) / 4f }) { chosen = i } } } }
        else if (!told) PinchBench(p, hour, true, chosen, { if (it != mark && it / 4 != mark / 4) chosen = it }, mapOf(mark to SPLASH), {}, {}, counts = false)
        else MatView(f, hour, Card.BLUE, "The mat folds up", marks = buildMap { chosen?.let { if (it != truth) put(it, Color(0xFFA68BE0)) }; put(truth, good); put(mark, SPLASH) }, drag = true) }
}

/** A solid as it stands, with its hidden edges dashed; [lit] parts glow. */
internal fun DrawScope.body(v: Scene3, b: Body, path: Path, what: What?, lit: Int) { val px = 1.dp.toPx(); val s = b.solid; val ps = b.points; val fs = s.faces.map { f -> f.map { ps[it] } }; shade(v, fs, path); val away = BooleanArray(fs.size) { outward(fs[it]) dot v.toward <= 1e-6 }; val ink = Card.GLASS.line
    for (pass in 0..1) for (f in fs.indices) { if (away[f] != (pass == 0)) continue; val o = fs[f].map(v::at); path.shape(o); val c = shaded(lerp(Card.GLASS.out, Color.White, 0.35f), light(v, outward(fs[f]).let { if (away[f]) -it else it })); val on = what == What.FACES && f < lit; if (pass == 1) drawPath(path, (if (on) lerp(c, SPLASH, 0.6f) else c).copy(alpha = 0.80f)) else if (on) drawPath(path, SPLASH.copy(alpha = 0.45f)); if (on && pass == 1) { path.shape(o); drawPath(path, Color(0xFF8A5200), style = Stroke(2 * px)) } }
    s.edges.forEachIndexed { i, e -> val a = v.at(ps[e.a]); val z = v.at(ps[e.b]); val back = away[e.left] && away[e.right]; val on = what == What.EDGES && i < lit; if (on) drawLine(SPLASH, a, z, 8 * px, StrokeCap.Round); path.shape(listOf(a, z), false); drawPath(path, ink.copy(alpha = if (back) 0.6f else 1f), style = Stroke((if (back) 2 else 3) * px, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (back) DASH else null)) }
    if (what == What.CORNERS) ps.forEachIndexed { i, p -> if (i < lit) { drawCircle(SPLASH, 9 * px, v.at(p)); drawCircle(Color(0xFF8A5200), 9 * px, v.at(p), style = Stroke(2.4f * px)) } } }
internal fun Body.sight(eye: Eye, size: Size): Scene3 { val c = (V3(points.minOf { it.x }, points.minOf { it.y }, points.minOf { it.z }) + V3(points.maxOf { it.x }, points.maxOf { it.y }, points.maxOf { it.z })) / 2.0; return sight(eye.turn, eye.lift, c, Offset(size.width / 2, size.height / 2), min(size.width, size.height) * 0.40f / points.maxOf { it far c }.toFloat()) }

/** Somewhere past a third of a turn from where one stands now, where no two corners hide each other. */
internal fun Body.clear(from: Double, lift: Double): Double { val c = points.reduce(V3::plus) / points.size.toDouble(); return (110..220 step 5).map { from + it }.maxBy { t -> val v = sight(t, lift, c, Offset.Zero, 100f); val o = points.map(v::at); o.indices.minOf { i -> (0 until i).minOfOrNull { (o[i] - o[it]).getDistance() } ?: 1e9f } } }

/** A number for a solid: typed, then counted out loud on the turning solid or on its mat. */
@Composable private fun CountAsk(stage: Stage, q: Q, t: Task.Count, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.GLASS; val h = remember { Help(q.nudges, help) }; var num by remember { mutableStateOf("") }; var told by remember { mutableStateOf<String?>(null) }; val eye = remember { Eye(t.turn, t.lift) }; val deep = t.what >= What.CUTS; val path = remember { Path() }; val sounds = LocalSounds.current
    val run = rememberRun(told, stage.still, 2200); val c = remember { Carton(Shell(t.body.solid), 24.0, 24.0, stage.still) }
    fun answer(v: String) { told = v; val right = v == q.answer; if (right) sounds.good(); onTold(Told(v, right, h.open, 0.0, if (t.drawn) lookOf(t.body.sight(eye, Size(300f, 300f)), t.body.points) else null)); if (deep) { c.put(c.shell.star()); c.go(1f) } }
    LaunchedEffect(told) { if (told != null && !deep) { val to = t.body.clear(eye.turn, 26.0); if (stage.still) { eye.turn = to; eye.lift = 26.0 } else eye.go(to, 26.0, 2200) } }
    val n = q.answer.toInt(); val say = if (told == null) q.say else (if (told == q.answer) "Yes, '$n': " else "'$n', not $told: ") + q.why
    Place(say, hour, high = if (told == null) 190 else 84, lines = 3, pad = { if (told == null) { Nudge(h, hour); Reach { Sum(if (num.isEmpty()) "?" else "'$num' ${t.what.word}", hour); Hint(h) }; Keys(num, { num = it }, t.what.word) { answer(it) } } else { if (deep) Sum(when (t.what) { What.FOLDS -> "f'$n folds'"; What.CUTS -> "c'$n cuts'"; else -> "2 × c'${n / 2} cuts' = $n sides" }, hour) else Sum("${(run.value * n).toInt()} ${t.what.word}", hour); Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); if (told != null && deep) CartonBench(c, Act.LOOK, hour, card = Card.WHITE, prints = false, light = false, turns = false)
        else if (told != null || t.drawn) Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A ${t.body.name} ${t.body.pose}" }) { val v = t.body.sight(eye, size); floor(v, hour.ink.copy(alpha = 0.10f)); body(v, t.body, path, t.what.takeIf { told != null }, (run.value * n).toInt()) }
        else { val set = rememberGeo(); Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Its base, and no picture of the solid" }) { val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) * 0.26f; path.shape(org.navgurukul.geometry.core.geo.regular(t.body.n).map { o + Offset((it.x * r).toFloat(), (-it.y * r).toFloat()) }); drawPath(path, Color(0xCCFFFFFF)); drawPath(path, Card.GLASS.line, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)); geo(set, "base", o, display(19.sp, hour.ink)) } } }
}

/** The side photo, painted column by column. */
@Composable private fun PaintAsk(stage: Stage, q: Q, pile: Pile, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.NOON; val h = remember { Help(q.nudges, help) }; val goods = remember { Goods.of(stage.scene().life) }; val y = remember { Yard(pile, 32.0, 38.0, stage.still) }; var cols by remember { mutableStateOf(List(pile.d) { 0 }) }; var told by remember { mutableStateOf(false) }; val right = cols == pile.side; val sounds = LocalSounds.current
    fun set(c: Int, r: Int) { cols = cols.mapIndexed { i, v -> if (i == c) (if (v == r) r - 1 else r) else v } }
    LaunchedEffect(told) { if (told) { if (stage.still) { y.eye.turn = 90.0; y.eye.lift = 0.0 } else y.eye.go(90.0, 0.0, 1300) } }
    Place(if (!told) q.say else if (right) "Yes, just so: ${q.why}" else if (cols == pile.side.reversed()) "That is the view from the 'left'. From the right, the front of the pile is on your left." else "From the 'right', ${q.why}", hour, high = 150, pad = { if (!told) Nudge(h, hour); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Photo(Shot.FRONT, pile, hour, 92); Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.size((pile.d * 44).dp, 132.dp)) { val k = dp(44.dp); Canvas(Modifier.fillMaxSize().testTag("photo").semantics { contentDescription = "Side photo: columns ${cols.joinToString(", ")} high" }.finger({ !told }, { at, _ -> val c = (at.x / k).toInt().coerceIn(0, pile.d - 1); val r = 3 - (at.y / k).toInt().coerceIn(0, 2); if (cols[c] != r) cols = cols.mapIndexed { i, v -> if (i == c) r else v } }, { at, tapped -> if (tapped) set((at.x / k).toInt().coerceIn(0, pile.d - 1), 3 - (at.y / k).toInt().coerceIn(0, 2)) })) { val w = 1.dp.toPx(); drawRoundRect(Color(0xFFFFFDF6), Offset(-6 * w, -4 * w), Size(size.width + 12 * w, size.height + 10 * w), CornerRadius(4 * w))
                for (c in 0 until pile.d) for (r in 0..2) { val at = Offset(c * k, size.height - (r + 1) * k); if (r < cols[c]) drawRect(Shot.SIDE.paint, at, Size(k, k)); drawRect(Color(0xFF4A2E12).copy(alpha = if (r < cols[c]) 1f else 0.28f), at, Size(k, k), style = Stroke(1.6f * w)) }; drawLine(Color(0xFF4A2E12), Offset(-4 * w, size.height), Offset(size.width + 4 * w, size.height), 3 * w) }
                if (!told) for (c in 0 until pile.d) for (r in 1..3) key(c, r) { Ghost("Side photo, column ${c + 1}, $r high", { Offset((c + 0.5f) * k, (3.5f - r) * k) }, 42.dp) { set(c, r) } } }
            org.navgurukul.geometry.kit.T("from the right", sans(14.sp, hour.ink, FontWeight.SemiBold)) } }
        if (!told) Reach { Hint(h); Go("My photo", enabled = cols.all { it > 0 }) { told = true; if (right) sounds.good(); onTold(Told(cols.joinToString(","), right, h.open, if (pile.d == 2) 1.0 / 9 else 1.0 / 27)) } } else Go("Go on", onClick = onDone) }) {
        PileBench(y, hour, goods, walk = !told, arrows = false, onLook = { y.eye.turn = y.eye.turn.coerceIn(12.0, 78.0); y.eye.lift = y.eye.lift.coerceIn(24.0, 72.0) })
        val set = rememberGeo(); val size = constraints.box(); Canvas(Modifier.fillMaxSize()) { val v = y.sight(size); if (v.toward.z > 0.2) { val st = display(15.sp, hour.ink); geo(set, "front", v.at(V3(pile.w / 2.0, -0.55, 0.0)), st); geo(set, "right", v.at(V3(pile.w + 0.55, pile.d / 2.0, 0.0)), st) } } }
}

/** Fewest or most crates that three photos allow: a number, then the pile itself. */
@Composable private fun CrateAsk(stage: Stage, q: Q, t: Task.Photos, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.NOON; val h = remember { Help(q.nudges, help) }; var num by remember { mutableStateOf("") }; var told by remember { mutableStateOf<String?>(null) }; val goods = remember { Goods.of(stage.scene().life) }; val end = remember { if (t.ask == Task.Shot.MOST) t.pile.fullest() else t.pile.leanest() }; val y = remember { Yard(end, 30.0, 34.0, stage.still) }; val sounds = LocalSounds.current
    Place(if (told == null) q.say else (if (told == q.answer) "Yes, '${q.answer}'. " else "'${q.answer}', not $told. ") + q.why, hour, high = if (told == null) 190 else 84, pad = { if (told == null) { Nudge(h, hour); Reach { Sum(if (num.isEmpty()) "?" else "'$num' crates", hour); Hint(h) }; Keys(num, { num = it }, "crates") { told = it; if (it == q.answer) sounds.good(); onTold(Told(it, it == q.answer, h.open, 0.0)) } } else Go("Go on", onClick = onDone) }) {
        val big = told == null; Column(Modifier.fillMaxSize(), if (big) Arrangement.Center else Arrangement.Top) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) { for (s in Shot.entries) Photo(s, t.pile, hour, right = true, side = if (big) min(100, (this@Place.maxHeight.value - 30).toInt()).coerceAtLeast(64) else 66) }; if (!big) BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { PileBench(y, hour, goods, walk = true) } } }
}

/** The shortest walk: worked out and typed by someone who knows how, found by comparing threads by everyone else. */
@Composable private fun WalkAsk(stage: Stage, q: Q, t: Task.Walk, help: Boolean, onTold: (Told) -> Unit, onDone: () -> Unit) { val hour = Hour.CLAY; val typed = remember { stage.knows("g22") }; val h = remember { Help(if (typed) q.nudges else q.looks, help) }; val ways = remember { t.brick.ways() }; val rough = remember { Block(if (t.brick.to == t.brick.d) Brick(7, 6, 5) else Brick(7, 6, 5, 3), Brick.Over.FRONT_TOP, stage.still) }; val b = remember { Block(t.brick, t.brick.best, stage.still) }; var num by remember { mutableStateOf("") }; var told by remember { mutableStateOf<Boolean?>(null) }; var note by remember { mutableStateOf("") }; var pick by remember { mutableStateOf<Way?>(null) }; val sounds = LocalSounds.current
    fun answer(given: String, right: Boolean, guess: Double) { told = right; if (right) sounds.good(); onTold(Told(given, right, h.open, guess, if (t.drawn || !typed) lookOf(b.sight(Size(300f, 300f)), t.brick.solid.corners) else null)); b.choose(t.brick.best); b.away(1.0) }
    val far = t.brick.shortest; val length = if (far.rational != null) "'${far.show()} cm'" else if (typed) "'${far.show()} cm', about ${cm(far.toDouble())}" else "about '${cm(far.toDouble())} cm'"
    val say = if (told == null) note.ifEmpty { if (typed) q.say else "Which of these three threads over ${t.thing} is the 'shortest'?" } else "${if (told == true) "Yes: " else "It is "}$length${if (told == false) pick?.let { ", and yours is ${cm(it.length(t.brick).toDouble())}" }.orEmpty() else ""}. ${if (told == false && pick?.bent == true) "Pull the corner out of the thread, and it gets shorter." else q.why}"
    Place(say, hour, high = if (told != null) 84 else if (typed) 190 else 96, lines = 3, pad = { if (told != null) Go("Go on", onClick = onDone) else if (typed) { Nudge(h, hour); Reach { Sum(if (num.isEmpty()) "?" else "$num cm", hour); Hint(h) }; Keys(num, { num = it; note = "" }, "centimetres", length = true) { v -> val r = Make.read(q, v); if (r == null) note = "I can't read that as a length. Write it like '7.5' or '√50'." else answer(r.first, r.second, 0.0) } }
        else { Nudge(h, hour); Reach { Hint(h); Go("This thread", enabled = pick != null) { val o = pick!!; answer(o.length(t.brick).show(), !o.bent && t.brick.square(o.over) == t.brick.square(t.brick.best), 1.0 / 3) } } } }) {
        val size = constraints.box(); if (told != null) BrickBench(b, hour, slides = false, opens = false)
        else if (typed) { if (t.drawn) BrickBench(b, hour, slides = false, opens = false, mine = false) else { val set = rememberGeo(); BrickBench(rough, hour, slides = false, opens = false, mine = false, real = t.brick); Canvas(Modifier.fillMaxSize()) { geo(set, "a sketch, not to size", Offset(size.width / 2, size.height - 10.dp.toPx()), display(15.sp, hour.ink)) } } }
        else Column(Modifier.fillMaxSize()) { BoxWithConstraints(Modifier.weight(1.05f).fillMaxWidth()) { BrickBench(b, hour, slides = false, opens = false, mine = false) }; BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), Alignment.Center) { val room = constraints.box(); val sizes = remember { ways.map { laid(t.brick, it.over) } }; val one = dp(1.dp); val pad = 22 * one; val gap = 8 * one
            // All in one row, or one of them on a row of its own: whichever lets them be largest.
            fun scale(rows: List<List<Int>>) = min(rows.minOf { r -> (room.width - r.size * pad - (r.size - 1) * gap) / r.sumOf { sizes[it].first } }, (room.height - rows.size * 2.4f * pad - (rows.size - 1) * gap) / rows.sumOf { r -> r.maxOf { sizes[it].second } })
            val rows = remember(room) { (listOf(listOf(listOf(0, 1, 2))) + (0..2).map { i -> listOf(listOf(i), (0..2) - i) }).maxBy(::scale) }; val k = scale(rows)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { for (r in rows) Row(Modifier.height(((r.maxOf { sizes[it].second } * k + 2.4f * pad) / one).dp), Arrangement.spacedBy(8.dp)) { for (i in r) { val o = ways[i]; val on = pick === o; Press({ pick = o }, Modifier.width(((sizes[i].first * k + pad) / one).dp).fillMaxHeight().semantics { contentDescription = "${pairName(o.over)} laid flat${if (o.bent) ", a thread with a corner" else ""}${if (on) ", chosen" else ""}" }, color = if (on) Color(0xFFFFE394) else Color(0xFFFFF7EC), shape = CutCornerShape(10.dp), border = null) { Flat(t.brick, o, k, hour, on) } } } } } } }
}
/** One thread to judge: straight on a sheet, or [bent]: across one face and then along an edge. */
internal class Way(val over: Brick.Over, val bent: Boolean) { fun length(b: Brick) = if (bent) b.faceThenEdge else b.line(over) }
/** Three threads that three ways of thinking would pick. To a far corner: the best one, the best on another sheet, and the one along an edge. Else the three sheets. */
internal fun Brick.ways(): List<Way> = (if (to != d) Brick.Over.entries.map { Way(it, false) } else listOf(Way(best, false), Way(if (square(Brick.Over.WALLS) > square(best)) Brick.Over.WALLS else (Brick.Over.entries - best).maxBy { square(it) }, false), Way(lazy.first, true))).shuffled(kotlin.random.Random(w * 169 + d * 13 + h))
/** How wide and how high two faces are when they lie flat side by side. */
internal fun laid(b: Brick, o: Brick.Over) = when (o) { Brick.Over.WALLS -> b.w + b.d to b.h; Brick.Over.FRONT_TOP -> b.w to b.h + b.d; else -> b.d to b.h + b.w }
internal fun pairName(o: Brick.Over) = when (o) { Brick.Over.WALLS -> "Front and right wall"; Brick.Over.FRONT_TOP -> "Front and top"; Brick.Over.LEFT_TOP -> "Left wall and top" }
/** How far the walk goes across and up on that sheet. */
internal fun sheet(b: Brick, o: Brick.Over) = when (o) { Brick.Over.WALLS -> b.w + b.to to b.h; Brick.Over.FRONT_TOP -> b.w to b.h + b.to; Brick.Over.LEFT_TOP -> b.to to b.h + b.w }
/** Two faces lying flat side by side, all three sheets to one scale, with the straight thread across them. */
@Composable private fun Flat(b: Brick, way: Way, kk: Float, hour: Hour, on: Boolean) { val o = way.over; val set = rememberGeo(); val path = remember { Path() }; Canvas(Modifier.fillMaxSize()) { val px = 1.dp.toPx(); val st = display(14.sp, hour.ink)
    val (wide, high) = laid(b, o); val l = (size.width - wide * kk) / 2; val bot = (size.height + high * kk) / 2; val flip = o == Brick.Over.LEFT_TOP
    drawRect(lerp(CLAY, Color.White, 0.55f), Offset(l, bot - high * kk), Size(wide * kk, high * kk)); drawRect(Color(0xFF55220F), Offset(l, bot - high * kk), Size(wide * kk, high * kk), style = Stroke(1.6f * px)); if (o == Brick.Over.WALLS) drawLine(Color(0xFF55220F), Offset(l + b.w * kk, bot), Offset(l + b.w * kk, bot - high * kk), 1.2f * px) else drawLine(Color(0xFF55220F), Offset(l, bot - b.h * kk), Offset(l + wide * kk, bot - b.h * kk), 1.2f * px)
    val (x, y) = sheet(b, o); val a = if (flip) Offset(l + wide * kk, bot) else Offset(l, bot); val z = if (flip) Offset(l + (wide - x) * kk, bot - y * kk) else Offset(l + x * kk, bot - y * kk); path.shape(if (way.bent) listOf(a, b.lazy.second.let { (i, j) -> a + Offset((if (flip) -i else i) * kk, -j * kk) }, z) else listOf(a, z), false); drawPath(path, THREAD, style = Stroke((if (on) 4.5f else 3.2f) * px, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawCircle(hour.ink, 3.4f * px, a); drawCircle(hour.ink, 3.4f * px, z); geo(set, "A", a + Offset(0f, 12 * px), st); geo(set, "B", z + if (y < high) Offset(-9 * px, -10 * px) else Offset(0f, -12 * px), st) } }

@Composable internal fun AskScreen(stage: Stage, q: Q) = AskOne(stage, q, true, { stage.answered(q, it.given, it.right, it.hints, it.guess, look = it.look, stage = q.stage, turned = it.turned) }) { stage.done() }
