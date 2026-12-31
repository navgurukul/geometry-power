package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames

/** A mat that is being pinched shut: which sides are still open, and what just happened. */
internal class Pinching(val f: Folder) { val mat get() = f.mat
    var rim by mutableStateOf(mat.rim()); private set
    var count by mutableIntStateOf(0); private set
    /** The numbers of panels that came together at the next corner along. */
    var sum by mutableStateOf<Pair<Int, Int>?>(null); private set
    val joined: Set<Int> get() = mat.outer.toSet() - rim.sides.toSet()
    val done get() = rim.sides.isEmpty()
    fun hinges(i: Int) = mat.between(rim.sides[i] / 4, rim.sides[(i + 1) % rim.sides.size] / 4)
    /** Joins the two sides at knot i. Whatever has come together with them joins by itself. */
    fun pinch(i: Int) { val n = rim.sides.size; if (n > 2) sum = rim.knots[(i - 1 + n) % n].panels to rim.knots[(i + 1) % n].panels; f.fold(f.folded + hinges(i)); rim = rim.pinch(i); count++
        while (!done) { val j = rim.ready.firstOrNull { f.folded.containsAll(hinges(it)) } ?: break; rim = rim.pinch(j) }; if (done) f.foldAll() } }

/** Where two fingers can pinch, and where a tap chooses. In [asking] a tap marks a side and nothing folds. */
@Composable
internal fun BoxWithConstraintsScope.PinchBench(p: Pinching, hour: Hour, asking: Boolean, chosen: Int?, onChoose: (Int) -> Unit, marks: Map<Int, Color>, onPinch: () -> Unit, onNo: (String) -> Unit, card: Card = Card.BLUE, counts: Boolean = true, over: DrawScope.(Scene3) -> Unit = {}) {
    val size = constraints.box(); val px = dp(1.dp); val f = p.f; val path = remember { Path() }; val set = rememberGeo(); val buzz = rememberBuzz(); val sounds = LocalSounds.current; val scope = rememberCoroutineScope(); var one by remember(p, p.rim) { mutableStateOf<Int?>(null) }
    rememberFrames(on = f.busy) { f.step(it) }
    fun side(at: Offset, from: List<Int>): Int? { val v = f.sight(size); val fs = f.faces(); return from.map { s -> val (a, b) = seg(v, fs, s); val c = fs[s / 4].map(v::at).reduce(Offset::plus) / 4f; val (x, y) = lip(a, b, c, 9 * px); s to off(at, x, y) }.minByOrNull { it.second }?.takeIf { it.second < 30 * px }?.first }
    fun end(s: Int): Offset = f.sight(size).at(f.faces()[s / 4][(s % 4 + 1) % 4])
    fun knotAt(i: Int): Offset = end(p.rim.sides[i])
    fun join(i: Int) { buzz(); sounds.pop(); one = null; p.pinch(i); onPinch() }
    fun both(s: Int, t: Int) { val i = p.rim.between(s, t); one = null; when { i == null -> onNo("Those two are not next to each other on the rim."); p.rim.knots[i].panels != 3 -> onNo("Only ${p.rim.knots[i].panels.let { if (it == 1) "one panel lies" else "$it panels meet" }} at that corner. It needs 'three'."); else -> join(i) } }
    fun tap(at: Offset) { if (asking) { side(at, p.rim.sides)?.let(onChoose); return }; val k = p.rim.ready.map { it to (knotAt(it) - at).getDistance() }.minByOrNull { it.second }; if (k != null && k.second < 20 * px) { join(k.first); return }; val s = side(at, p.rim.sides) ?: return; val o = one; if (o == null) one = s else if (o == s) one = null else both(o, s) }
    val onTap = latest(::tap); val onJoin = latest(::join); val free = latest { !asking }; val nope = latest(onNo)
    Canvas(Modifier.fillMaxSize().testTag("pinch").semantics { contentDescription = "A mat of six panels. ${p.rim.sides.size} sides are open" }.pointerInput(p) { awaitEachGesture { val down = awaitFirstDown(); down.consume(); var last = down.position; var far = 0f; var two = false; var knot = -1; var base = emptyMap<Int, Double>(); var apart = 1f; var pull = 0f; val id = down.id
        while (true) { val e = awaitPointerEvent(); val on = e.changes.filter { it.pressed }; e.changes.forEach { it.consume() }
            if (on.size >= 2 && free.f()) { val a = on[0].position; val b = on[1].position; if (!two) { two = true; apart = (a - b).getDistance().coerceAtLeast(1f); val r = p.rim; val v = f.sight(size); val fs = f.faces(); fun mid(s: Int) = lipMid(v, fs, s, 9 * px)
                    knot = r.ready.minByOrNull { i -> val s = mid(r.sides[i]); val t = mid(r.sides[(i + 1) % r.sides.size]); minOf((s - a).getDistance() + (t - b).getDistance(), (s - b).getDistance() + (t - a).getDistance()) }?.takeIf { i -> val s = mid(r.sides[i]); val t = mid(r.sides[(i + 1) % r.sides.size]); minOf((s - a).getDistance() + (t - b).getDistance(), (s - b).getDistance() + (t - a).getDistance()) < 150 * px } ?: -1; if (knot >= 0) base = p.hinges(knot).associateWith { f.how(it) } }
                pull = (1 - (a - b).getDistance() / apart).coerceIn(0f, 1f); if (knot >= 0) for ((h, from) in base) f.hold(listOf(h), from + (1 - from) * (pull * 1.25f).coerceAtMost(1f)) }
            else if (on.isEmpty()) { if (two) { if (knot >= 0 && pull > 0.4f) onJoin.f(knot) else { if (knot >= 0) f.fold(f.folded) else if (pull > 0.25f) nope.f("Not ready there. Start at a glowing corner, where 'three' panels meet.") } } else if (far < viewConfiguration.touchSlop) onTap.f(down.position); break }
            else if (!two) on.firstOrNull { it.id == id }?.let { c -> val by = c.position - last; last = c.position; far += by.getDistance(); if (far >= viewConfiguration.touchSlop) { f.eye.turn -= by.x / px * 0.5; f.eye.lift = (f.eye.lift + by.y / px * 0.35).coerceIn(f.below, 88.0) } } } } }) {
        val v = f.sight(size); val fs = f.faces(); floor(v, hour.ink.copy(alpha = 0.10f)); val lit = HashMap(marks); (if (asking) chosen else one)?.let { lit[it] = if (asking) PICKED else SPLASH }; val joined = p.joined
        panels(v, p.mat, fs, card, path, joined, lit)
        if (counts && !asking && !p.done) p.rim.knots.forEachIndexed { i, k -> val s = p.rim.sides[i]; val at = v.at(fs[s / 4][(s % 4 + 1) % 4]); val ready = k.panels == 3; val r = (if (ready) 13 else 9) * px; if (ready) { drawCircle(Color(0x59FFC02E), r * 1.7f, at); drawCircle(Color(0xFFFFC02E), r, at); drawCircle(Color(0xFF5A3200), r, at, style = Stroke(2 * px)) } else drawCircle(Color(0xFF47606E), r, at); geo(set, "${k.panels}", at, if (ready) display(17.sp, Color(0xFF3A2000)) else display(12.sp, Color.White)) }
        if (asking) chosen?.let { tick(lipMid(v, fs, it, 9 * px), PICKED, Color.White) }; over(v) }
    for ((i, s) in p.rim.sides.withIndex()) key(s) { Ghost("Side ${p.mat.outer.indexOf(s) + 1}", { lipMid(f.sight(size), f.faces(), s, 9 * px) }, 36.dp) { if (asking) onChoose(s) else { val o = one; if (o == null) one = s else if (o == s) one = null else both(o, s) } }; if (!asking && p.rim.knots[i].panels == 3) Ghost("Corner of three ${p.mat.outer.indexOf(s) + 1}", { end(s) }, 36.dp) { p.rim.sides.indexOf(s).let { j -> if (j >= 0) join(j) } } }
    fun by(d: Double) { if (f.still) f.eye.turn += d else scope.launch { f.eye.go(f.eye.turn + d, f.eye.lift, 300) } }
    Pick("‹", says = "Turn left", modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) { by(-45.0) }; Pick("›", says = "Turn right", modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)) { by(45.0) }
}

/** Sides of a mat that take some folding to find: at least [from] pinches from an inner corner, with a nearest side that is not the right one if there is such a side. */
internal fun hardSide(m: Mat, from: Int, rng: kotlin.random.Random): Int { val top = m.outer.maxOf { m.step[it] }; val ok = m.outer.filter { m.step[it] >= minOf(from, top) }; return ok.filter { s -> m.nearest(s).let { it != null && it != m.meets[s] } }.ifEmpty { ok }.random(rng) }

private enum class At { TRY, SHUT, ASK, TEST, TOLD }
/** Where three panels meet, two sides are ready to close. Two fingers pinch them together, and the next corner along becomes ready. */
@Composable internal fun PinchWay(stage: Stage) { val rng = stage.rng; val deep = stage.depth >= 3; val pose = remember { stage.pose() }; val hour = Hour.MORNING
    fun fresh(guided: Boolean): Pinching { val cells = if (guided) Shapes.turned(Shapes.CROSS, rng.nextInt(4), rng.nextBoolean()) else Shapes.any(Shapes.mats.filter { if (deep) Shapes.row(it) < 4 else Shapes.key(it) != Shapes.key(Shapes.CROSS) && Shapes.row(it) == 4 }, rng); return Pinching(Folder(Mat(Lanterns.settled(cells)), (pose.tilt - 0.5) * 50 + if (rng.nextBoolean()) 14 else -14, if (guided) 62.0 else 74.0, stage.still)) }
    var p by remember { mutableStateOf(fresh(!deep)) }; var now by remember { mutableStateOf(if (deep) At.ASK else At.TRY) }; var round by remember { mutableIntStateOf(1) }; var note by remember { mutableStateOf("") }
    var mark by remember { mutableIntStateOf(if (deep) hardSide(p.mat, 3, rng) else -1) }; var guess by remember { mutableStateOf<Int?>(null) }; var right by remember { mutableStateOf(false) }
    val mate = if (mark >= 0) p.mat.meets[mark] else -1; val asks = if (deep) 2 else 1
    fun ask() { p = fresh(false); mark = hardSide(p.mat, if (deep) 3 else 2, rng); guess = null; note = ""; now = At.ASK; stage.asked() }
    val say = when (now) { At.TRY -> note.ifEmpty { "At a corner where 'three' panels meet, pinch the two c'red' sides together." }
        At.SHUT -> "'Closed'. And you only ever pinched at corners of 'three'."
        At.ASK -> if (deep && round == 1) "Which side will 'meet' the gold one when this folds up?" else "Now in your mind first. Which side will 'meet' the gold one?"
        At.TEST -> note.ifEmpty { "Now see: pinch from the corners of 'three' and watch the gold sides." }
        At.TOLD -> { val k = p.mat.step[mark]; if (right) "They 'meet', just as you said${if (k > 1) ", at pinch $k from an inner corner" else ""}." else "The gold side met the 'green' one${if (k > 1) ", $k pinches from an inner corner" else ", right at an inner corner"}." } }
    Place(say, hour, high = 84, pad = { when (now) {
        At.TRY, At.TEST -> p.sum.let { s -> if (s != null && !p.done) Sum(if (s.first + s.second == 3) "${s.first} + ${s.second} = '3' panels: ready" else "${s.first} + ${s.second} = ${s.first + s.second} panels: not yet", hour) else Sum("Two fingers, or tap a glowing corner", hour, size = 16) }
        At.SHUT -> Go("Go on") { ask() }
        At.ASK -> Go("This one", enabled = guess != null) { val q = Make.meets(p.mat.cells, mark); val t = q.task as Task.Meets; right = guess == mate; stage.answered(q, t.name(guess!!), correct = right, guess = 1.0 / 13, look = p.f.look(), stage = 2, turned = 90.0 * p.mat.between(mark / 4, mate / 4).size); note = ""; now = At.TEST }
        At.TOLD -> Go(if (round < asks) "One more" else "Go on") { if (round < asks) { round++; ask() } else stage.done(Keep.pinch(deep)) } } }) {
        val marks = HashMap<Int, Color>(); if (now != At.ASK && now != At.TRY && now != At.SHUT) { if (guess != mate && guess != null) marks[guess!!] = Color(0xFFA68BE0); if (now == At.TOLD) marks[mate] = if (right) SPLASH else MATE }; if (mark >= 0) marks[mark] = SPLASH
        LaunchedEffect(now, p.f.busy) { if (now == At.TOLD && !p.f.busy) p.f.show(mark) }
        key(p) { PinchBench(p, hour, now == At.ASK, guess, { if (it != mark && it / 4 != mark / 4) guess = it }, marks, onPinch = { note = ""; if (now == At.TRY) { if (p.done) now = At.SHUT else note = if (p.sum!!.let { it.first + it.second } == 3) "They met. Now the next corner along has 'three' panels too." else "They met. The next corner has only two panels yet, so use another." } else if (now == At.TEST && (mark in p.joined || p.done)) now = At.TOLD }, onNo = { note = it }) } }
}
