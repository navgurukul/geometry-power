package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

/** One question, alone: answer it with the hands, see why, go on. A drawn shape is put into the learner's own pose first. */
@Composable internal fun Question(stage: Stage, given: Problem7, button: String = "Go on", pose: Boolean = true, after: () -> Unit) { val p = remember(given) { if (pose && given is Posed) given.posed(stage.pose(), stage.rng) else given }; LaunchedEffect(p) { stage.asked() }
    when (p) {
        is CountFolds -> FoldAsk(stage, p, button, after)
        is WaysRound -> WaysAsk(stage, p, button, after)
        is LandsOn -> LandsAsk(stage, p, button, after)
        is WhatFollows -> FollowsAsk(stage, p, button, after)
        is OpenUp -> OpenAsk(stage, p, button, after)
        is OtherHalf -> HalfAsk(stage, p, button, after)
        is FewestMore -> CardAsk(stage, p, button, after)
        is Dotted -> ThreadAsk(stage, p, button, after)
        is WordBet -> WordAsk(stage, p, button, after)
        else -> LaunchedEffect(Unit) { after() } } }

// ---- Count the folds: lay every one ----

/** The side of a line that stays on the table when a shape is folded there. */
private fun keep(cut: Cutout, l: Rule) = cut.ps.maxBy { (l.b - l.a) cross (it - l.a) }
internal fun over(cut: Cutout, l: Rule) = Over7(cut.ps, l.a, l.b, keep(cut, l))
/** A shape whose rim can be tapped to lay a line through its middle; afterwards each line is really folded. */
@Composable private fun FoldAsk(stage: Stage, p: CountFolds, button: String, after: () -> Unit) { val laid = remember(p) { mutableStateListOf<Int>() }; var done by remember(p) { mutableStateOf(false) }; var bad by remember(p) { mutableStateOf<Int?>(null) }; val sound = LocalSounds.current
    val truth = p.cut.lines.indices.filter { p.cut.lines[it].folds }
    fun hand() { done = true; val right = laid.toSet() == truth.toSet(); val given = if (right) p.answer else if (laid.size == p.cut.down) "${laid.size}, but not these" else "${laid.size}"; if (right) sound.good()
        stage.answered(p, given, correct = right, guess = 1.0 / (1 shl p.cut.lines.size.coerceAtMost(20)), look = Look.of(p.cut.ps), stage = 2, turned = p.cut.offUpright); bad = laid.firstOrNull { it !in truth } }
    val f = p.cut.down; val missed = truth.count { it !in laid }
    val say = if (!done) "Tap the rim to lay each line that 'folds' it into matching halves." else if (bad != null) "Fold it there: " + remember(p, bad) { over(p.cut, p.cut.lines[bad!!]).say.replaceFirstChar { it.lowercase() } } else if (missed > 0) (if (laid.isEmpty()) "It does fold: " + (if (missed == 1) "here is a line." else "here are $missed lines.") else (if (laid.size == 1) "That one matches, and " else "Those match, and ") + (if (missed == 1) "here is one more." else "here are $missed more.")) else if (f == 0) (if (p.cut.up > 1) "None: it turns onto itself, but no fold will match." else "None: no fold makes its halves match.") else if (f == 1) "Yes, just that one: nothing sticks out." else "Yes, all $f: nothing sticks out."
    val under = if (!done) "Every one you can find." else if (bad != null) (if (f == 0) "It has no 'line of symmetry' at all." else if (f == 1) "It has 1 'line of symmetry', the dashed one." else "It has $f 'lines of symmetry', the dashed ones.") else "Tap the rim to fold it there."
    BenchRoom(say, under, hands = bothHigh(), pad = { if (done) MainButton(button, after) else { if (laid.isEmpty()) QuietButton("No line folds it", { hand() }); MainButton(if (laid.size == 1) "Just this line" else "All ${laid.size} lines".takeIf { laid.isNotEmpty() } ?: "That is all", { hand() }, enabled = laid.isNotEmpty()) } }) {
        RimBench(p.cut, laid, { i -> if (!laid.remove(i)) laid += i }, Modifier.square(), done = done, first = bad ?: truth.firstOrNull { it !in laid } ?: truth.firstOrNull()) } }

/** [laid] lines over a shape. When [done], its true lines are dashed and a tapped line folds the paper: [first] by itself. */
@Composable internal fun RimBench(cut: Cutout, laid: List<Int>, onTap: (Int) -> Unit, modifier: Modifier = Modifier, done: Boolean = false, first: Int? = null, known: Collection<Int>? = null, onFolded: (Int) -> Unit = {}) { val pens = rememberPens(); val buzz = rememberBuzz(); val sound = LocalSounds.current; val still = LocalStill.current; val scope = rememberCoroutineScope(); val dp = LocalDensity.current.density
    var box by remember { mutableStateOf(IntSize.Zero) }; var over by remember(cut) { mutableStateOf<Int?>(null) }; var folded by remember(cut) { mutableStateOf<Int?>(null) }; val t = remember(cut) { Animatable(0f) }
    suspend fun fold(i: Int) { if (folded == i) { if (still) t.snapTo(0f) else t.animateTo(0f, tween(300)); folded = null; return }; if (folded != null) { if (still) t.snapTo(0f) else t.animateTo(0f, tween(200)) }; folded = i; if (still) t.snapTo(1f) else { t.snapTo(0f); t.animateTo(1f, tween(760)) }; sound.pop(); onFolded(i) }
    LaunchedEffect(done, first) { if (done && first != null && folded != first) { if (!still && known == null) delay(350); fold(first) } }
    fun plot(s: Size) = roundPlot(cut, s, 30 * dp)
     fun out(p: Plot, i: Int): Offset { val o = p.at(cut.rim[i]); return o + (o - p.at(cut.middle)).unit() * (11 * dp) }
    fun line(at: Offset): Int? { val p = plot(Size(box.width.toFloat(), box.height.toFloat())); val i = cut.lines.flatMap { it.spots }.minBy { (out(p, it) - at).getDistance() }; return if ((out(p, i) - at).getDistance() > 40 * dp) null else cut.lines.indexOfFirst { i in it.spots }.takeIf { it >= 0 } }
    fun tap(i: Int) { if (done) scope.launch { fold(i) } else { buzz(); onTap(i) } }
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("rim").semantics { contentDescription = "A paper shape with ${cut.n} corners, ${laid.size} lines laid" }.finger(onDown = { over = line(it); over != null }, onMove = { at, _ -> val l = line(at); if (l != null && l != over) { buzz(); over = l } }, onUp = { _, _ -> over?.let { tap(it) }; over = null })) {
            bench(); val p = plot(size); val f = folded; with(pens) {
                if (f == null) paper(p, cut.ps, lift = 1f) else { val l = cut.lines[f]; folded(p, cut.ps, l.a, l.b, keep(cut, l), t.value) }
                if (!done) for (i in laid) cut.lines[i].let { crease(p, cut.ps, it.a, it.b, false); val s = p.at(it.a); val u = (p.at(it.b) - s).unit(); val o = cut.ps.map { q -> val d = p.at(q) - s; d.x * u.x + d.y * u.y }; drawLine(Color.White, s + u * o.min(), s + u * o.max(), 3 * density, StrokeCap.Round) }
                if (done) cut.lines.forEachIndexed { i, l -> if (l.folds && (known == null || i in known)) crease(p, cut.ps, l.a, l.b, true) }
                if (done) for (i in laid) if (!cut.lines[i].folds && i != f) crease(p, cut.ps, cut.lines[i].a, cut.lines[i].b, false)
                over?.let { i -> cut.lines[i].let { val s = p.at(it.a); val u = (p.at(it.b) - s).unit() * (p.px(cut.reach) + 20 * density); drawLine(Cut.line.copy(alpha = 0.8f), s - u, s + u, 2 * density, StrokeCap.Round) } } }
            for (i in cut.rim.indices) if (cut.lines.any { i in it.spots }) { val on = laid.any { i in cut.lines[it].spots }; val o = out(p, i); drawCircle(if (on) Cut.line else Color.White, (if (on) 6.5f else 5f) * density, o); drawCircle(Cut.line, (if (on) 6.5f else 5f) * density, o, style = Stroke(1.8f * density)) } }
        if (box != IntSize.Zero) { val p = plot(Size(box.width.toFloat(), box.height.toFloat())); cut.lines.forEachIndexed { i, l -> QuietSpot((if (l.folds && done && (known == null || i in known)) "fold line " else "line ") + "${i + 1}", out(p, l.spots.first())) { tap(i) } } } } }

// ---- How many ways round ----

@Composable private fun WaysAsk(stage: Stage, p: WaysRound, button: String, after: () -> Unit) { val t = remember(p) { Turning(p.cut) }; val h = rememberHand(t); var said by remember(p) { mutableIntStateOf(0) }; var touched by remember(p) { mutableStateOf(false) }; var done by remember(p) { mutableStateOf(false) }; val ok = p.right(said); val sound = LocalSounds.current; val u = p.cut.up
    val end = done && t.upKnown
    val say = if (!done) "One full turn: how many times does it drop into its hole?" else if (!end) "Count the notches as it goes round." else if (u == 1) "Only the full turn. We count that one, so the order is '1'." else "$u times: 'turn symmetry of order $u'."
    val under = if (!done) p.story else if (!end) "" else if (ok) "" else when ("$said") { p.bugAnswers[START] -> "The last notch is the first one again."; p.bugAnswers[LAST] -> "The way it lies now is one of them too."; p.bugAnswers[TURNS] -> "No fold matches, but it does turn."; else -> "Each notch is one way." }
    BenchRoom(say, under, hands = stripHigh(), pad = { if (done) { if (end) MainButton(button, after) else QuietButton("Turn it", { h.by(360.0, 3400) }) } else { Strip(said, { said = it; touched = true }); MainButton("So many", { done = true; if (ok) sound.good(); stage.answered(p, if (ok) p.answer else "$said", correct = ok, guess = 0.11, look = Look.of(p.cut.ps), stage = 2, turned = 360.0 / u); h.by(360.0, 3400) }, enabled = touched) } }) {
        HoleBench(h, Modifier.square(), ring = done, active = done) } }

// ---- Which corner lands on it ----

@Composable private fun LandsAsk(stage: Stage, p: LandsOn, button: String, after: () -> Unit) { val pens = rememberPens(); val set = rememberGeo(); var said by remember(p) { mutableStateOf<Int?>(null) }; val t = remember(p) { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current; var box by remember { mutableStateOf(IntSize.Zero) }; val dp = LocalDensity.current.density; val cut = p.cut; val (a, b) = p.fold
    fun plot(s: Size) = roundPlot(cut, s, 44 * dp)
     fun tab(q: Plot, i: Int): Offset { val o = q.at(cut.ps[i]); return o + (o - q.at(cut.middle)).unit() * (18 * dp) }
    fun choose(i: Int) { if (said != null || i == p.x) return; said = i; val g = letter(i); if (g == p.answer) sound.good(); stage.answered(p, g, guess = 1.0 / (cut.n - 1), look = Look.of(cut.ps), stage = 2, turned = cut.folds[p.line].let { (s, e) -> kotlin.math.abs((e - s).dir % 180 - 90) }) }
    LaunchedEffect(said) { if (said != null) { if (still) t.snapTo(1f) else { delay(250); t.animateTo(1f, tween(1100)) } } }
    val x = letter(p.x); val over by remember(p) { derivedStateOf { t.value > 0.99f } }; val end = said != null && over
    BenchRoom(if (said == null) "It folds on the dashed line: which corner lands on '$x'?" else if (!end) "Watch it fold." else if (letter(said!!) == p.answer) "'${p.answer}' lands on '$x', as far from the line on the other side." else "'${p.answer}' lands on '$x', and '${letter(said!!)}' ends up somewhere else.", if (said == null) "Tap it." else if (end) "The line runs halfway, square-on." else "", pad = { if (said != null) MainButton(button, after, enabled = end) }) {
        Box(Modifier.square()) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("corners").semantics { contentDescription = "A shape with ${cut.n} corners and one fold line" }.finger(onDown = { at -> val q = plot(Size(box.width.toFloat(), box.height.toFloat())); val i = cut.ps.indices.minBy { minOf((tab(q, it) - at).getDistance(), (q.at(cut.ps[it]) - at).getDistance()) }; if ((tab(q, i) - at).getDistance() < 44 * dp) choose(i); true })) {
                bench(); val q = plot(size); val keep = cut.ps[p.x]; with(pens) { folded(q, cut.ps, a, b, keep, t.value); crease(q, cut.ps, a, b, true) }
                for (i in cut.ps.indices) { val on = i == p.x; val pick = said == i; badge(set, letter(i), tab(q, i), fill = if (on) Cut.line else if (pick) Cut.orange else Color.White, ink = if (on) Color.White else Ella.ink, r = 13.dp) }
                if (end) { val s = q.at(cut.ps[p.lands]); val e = q.at(keep); val m = (s + e) / 2f; val u = (e - s).unit(); val v = Offset(-u.y, u.x) * (6 * density); drawLine(Ella.ink, s, e, 2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 4 * density))); for (o in listOf((s + m) / 2f, (m + e) / 2f)) drawLine(Ella.ink, o - v, o + v, 2.6f * density, StrokeCap.Round) } }
            if (box != IntSize.Zero) { val q = plot(Size(box.width.toFloat(), box.height.toFloat())); for (i in cut.ps.indices) QuietSpot("corner ${letter(i)}", tab(q, i), enabled = said == null && i != p.x) { choose(i) } } } } }

// ---- What follows, without a picture ----

/** A shape in an envelope: only a clue is written on it. Every number that could be true is tapped. */
@Composable private fun FollowsAsk(stage: Stage, p: WhatFollows, button: String, after: () -> Unit) { val on = remember(p) { mutableStateListOf<Int>() }; var done by remember(p) { mutableStateOf(false) }; var none by remember(p) { mutableStateOf(false) }; var nudged by remember(p) { mutableStateOf(false) }; val sound = LocalSounds.current; val m = p.m; val ok = p.right(if (none) null else on.toSet())
    val clue = when (p.clue) { WhatFollows.Clue.FOLDS -> "exactly $m fold lines"; WhatFollows.Clue.TURNS -> "fits its hole $m ways, blue up"; WhatFollows.Clue.SIDES -> "$m sides" }
    val ask = if (p.clue == WhatFollows.Clue.FOLDS) "How many ways can this hidden shape fit its hole, 'blue up'?" else "How many 'fold lines' can this hidden shape have?"
    // With two numbers left it is true that the clue does not tell which one: no answer yet, but not a wrong one.
    fun hand(no: Boolean) { if (no && p.could.size == 2) { nudged = true; return }; none = no; done = true; val said = if (no) null else on.toSet(); val right = p.right(said); if (right) sound.good(); stage.answered(p, if (right) p.answer else p.write(said), correct = right, hints = if (nudged) 1 else 0, guess = 0.05, stage = 3) }
    val say = if (!done) ask else when (p.clue) { WhatFollows.Clue.FOLDS -> "Exactly $m: one fold, then another, makes a turn."; WhatFollows.Clue.TURNS -> "0 or $m: after one 'orange' fit, every turn works again."; WhatFollows.Clue.SIDES -> "The number of sides does not tell." }
    BenchRoom(say, if (!done) (if (nudged) "True, but only two can be: tap both." else "Tap every number that could be true.") else if (p.clue == WhatFollows.Clue.SIDES) "It could be any of ${p.could.sorted().dropLast(1).joinToString(", ")} or $m." else if (!ok) "Down is always 0, or the same as up." else "", hands = bothHigh(), pad = { if (done) MainButton(button, after) else { if (!nudged) QuietButton("The clue can't tell", { hand(true) }); MainButton("Only these", { hand(false) }, enabled = on.isNotEmpty()) } }) {
        Envelope(clue, Modifier.fillMaxWidth().tall(190, 1.3f))
        for (row in listOf(0..4, 5..9)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (k in row) { val sel = k in on; val real = done && k in p.could
            Press({ if (!done && !on.remove(k)) on += k }, Modifier.weight(1f).height(52.dp).semantics { contentDescription = if (sel) "$k, chosen" else "$k" }, color = if (sel) (if (done && !real) Color(0xFFD3D9E6) else Cut.blue) else Color.White, shape = CircleShape, border = if (real) Cut.line else Ella.edge, borderWidth = if (real) 3.5.dp else 1.dp) { T("$k", display(23.sp, if (sel && !(done && !real)) Color.White else Ella.ink)) } } } } }
@Composable private fun Envelope(clue: String, modifier: Modifier) = Box(modifier, androidx.compose.ui.Alignment.Center) { val flap = remember { Path() }; Canvas(Modifier.matchParentSize()) { mat(); val w = size.width - 44 * density; val h = size.height - 40 * density; val o = Offset(22 * density, 20 * density); drawRoundRect(Cut.shade.copy(alpha = 0.4f), o + Offset(2f, 4f) * density, Size(w, h), CornerRadius(6 * density)); drawRoundRect(Color(0xFFF2D9A9), o, Size(w, h), CornerRadius(6 * density))
        drawPath(flap.apply { rewind(); moveTo(o.x, o.y + 3 * density); lineTo(center.x, o.y + h * 0.36f); lineTo(o.x + w, o.y + 3 * density) }, Color(0xFFB78B45), style = Stroke(2 * density, join = StrokeJoin.Round, cap = StrokeCap.Round)) }
    org.navgurukul.geometry.kit.Say(clue, Modifier.fillMaxWidth(0.76f).padding(top = 34.dp), sans(19.sp, Ella.ink, androidx.compose.ui.text.font.FontWeight.SemiBold, androidx.compose.ui.text.style.TextAlign.Center)) }
