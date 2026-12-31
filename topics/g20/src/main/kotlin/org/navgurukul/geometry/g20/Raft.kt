package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

// Fold a corner in. A loop of rods on a canal: a corner turns over and the edge keeps its length; a side is pushed in and needs two rods more.

/** The loop, and the one thing that is moving in it. A fold turns two rods over the square they hold; a push drives a rod across its square. */
internal class Raft(start: Set<At>) {
    var cells by mutableStateOf(start); private set
    /** Its outline, crossing by crossing: found once for every change, not in every frame. */
    private var ring = Loop.rings(start).first()
    private fun put(new: Set<At>) { cells = new; ring = Loop.rings(new).first() }
    var fold by mutableStateOf<Fold?>(null); private set
    var push by mutableStateOf<Push?>(null); private set
    /** How far it has gone, 0 to 1: the finger sets it, or time does. */
    var t by mutableFloatStateOf(0f)
    private var aim = 0f; var held = false
    var folds by mutableIntStateOf(0); private set
    var pushes by mutableIntStateOf(0); private set
    private val before = ArrayList<Pair<Set<At>, Boolean>>()
    /** Duckweed that has come loose: its square, the way it drifts, and for how long. */
    class Loose(val cell: At, val way: P, var age: Float = 0f)
    val loose = ArrayList<Loose>(); var fresh by mutableFloatStateOf(0f)
    val busy get() = fold != null || push != null
    val edge get() = Loop.edge(cells); val canUndo get() = before.isNotEmpty() && !busy
    fun take(f: Fold) { if (busy) finish(); fold = f; t = 0f; held = true }
    fun take(p: Push) { if (busy) finish(); push = p; t = 0f; held = true }
    /** By itself: a tap, or the rest of the way after the finger lets go. */
    fun go(on: Boolean) { held = false; aim = if (on) 1f else 0f }
    fun lay(new: Set<At>) { fold = null; push = null; t = 0f; held = false; put(new); before.clear(); folds = 0; pushes = 0; loose.clear(); fresh = 0f }
    fun undo() { if (!canUndo) return; val (was, folded) = before.removeAt(before.size - 1); put(was); if (folded) folds-- else pushes-- }
    /** Puts what is moving where it is going, at once. True when it went over, false when it fell back. */
    fun finish(): Boolean { val c = fold?.cell ?: push?.cell ?: return false; val over = aim > 0.5f || t > 0.5f; if (over) { before += cells to (fold != null); loose += Loose(c, fold?.let { (it.corner.p - it.far.p).unit } ?: (push!!.inward * -1.0)); put(cells - c); if (fold != null) folds++ else { pushes++; fresh = 1f } }; fold = null; push = null; t = 0f; held = false; aim = 0f; return over }
    /** Gives true when something has just gone over. */
    fun pass(dt: Float): Boolean { if (fresh > 0) fresh = (fresh - dt / 2.4f).coerceAtLeast(0f); loose.forEach { it.age += dt }; loose.removeAll { it.age > LOOSE }; if (!busy || held) return false
        t = if (aim > t) minOf(aim, t + dt * 2.6f) else maxOf(aim, t - dt * 3.5f); return t == aim && finish() }
    /** The outline just now, with the part that is moving where it is. */
    fun outline(): List<P> = bent(ring, fold, push, t)
    companion object { const val LOOSE = 1.7f }
}

/** An outline, with the part that is moving [t] of the way. */
internal fun bent(ring: List<At>, f: Fold?, q: Push?, t: Float): List<P> {
    if (f != null) return ring.map { if (it == f.corner) mix(f.corner.p, f.far.p, t.toDouble()) else it.p }
    if (q != null) { val by = q.inward * t.toDouble(); val a = q.rod.a; val b = q.rod.b; val out = ArrayList<P>(); for (i in ring.indices) { val x = ring[i]; val y = ring[(i + 1) % ring.size]; out += x.p; if (setOf(x, y) == setOf(a, b)) { out += x.p + by; out += y.p + by } }; return out }
    return ring.map { it.p } }

internal const val SHELF = 88
/** The loop on its canal, and on the bank what it is made of. [may]: which moves the finger can make now. [step] ends a stroke when it changes. */
@Composable
internal fun RaftScene(stage: Stage, raft: Raft, turn: Double, room: Set<At>, folding: Boolean, pushing: Boolean, step: Any?, says: String, onMiss: (Drag) -> Unit = {}, onRest: () -> Unit = {}, over: DrawScope.(V, Float) -> Unit = { _, _ -> }) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = h - SHELF * d; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo()
    val v = remember(w, h, turn, room) { V.fit(Loop.corners(Loop.rings(room).first()).map { it.p }, Rect(26 * d, 32 * d, w - 26 * d, low - 32 * d), turn, 58 * d) }
    val canal = remember(w, low) { Canal(Size(w, h), low, d) }; val weed = remember(v) { val x = room.minOf { it.x }; val y = room.minOf { it.y }; Weed(v, room.maxOf { it.x } + 1 - x, room.maxOf { it.y } + 1 - y, x, y) }; val shape = remember { Path() }; val flap = remember { Path() }; val rods = remember(raft.cells) { Loop.rods(raft.cells) }; val knots = remember(rods) { rods.flatMapTo(LinkedHashSet()) { listOf(it.a, it.b) }.toList() }
    val awake = rememberAwake(); val time by rememberFrames(true, awake) { dt -> if (raft.pass(if (stage.still) 9f else dt)) { buzz(); sounds.thud(); onRest() } }
    val folds = if (folding && !raft.busy) Loop.folds(raft.cells) else emptyList(); val pushes = if (pushing && !raft.busy) Loop.pushes(raft.cells) else emptyList()
    val from = remember { arrayOf(Offset.Zero) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }
    fun begin(p: Offset): Boolean { if (raft.busy) { if (raft.held) return false; raft.finish(); return false }
        val f = folds.minByOrNull { (v.at(it.corner) - p).getDistance() }?.let { it to (v.at(it.corner) - p).getDistance() / 34 }; val q = pushes.minByOrNull { gapToPiece(v.back(p), it.rod.a.p, it.rod.b.p) }?.let { it to (gapToPiece(v.back(p), it.rod.a.p, it.rod.b.p) * v.u / 26).toFloat() }
        if (f != null && f.second <= d && (q == null || f.second <= q.second)) raft.take(f.first) else if (q != null && q.second <= d) raft.take(q.first) else return false; sounds.pop(); return true }
    Canvas(Modifier.fillMaxSize().testTag("raft").wakes(awake).semantics { contentDescription = "$says ${raft.edge} rods, ${raft.cells.size} squares inside." }.fingerFor(step, onDown = { p -> from[0] = p; trail.clear(); begin(p); true },
        onMove = { p, _ -> trail += Triple(System.currentTimeMillis(), p.x / d, p.y / d); if (raft.held) { val g = v.back(p) - v.back(from[0]); val way = raft.fold?.let { it.far.p - it.corner.p } ?: raft.push?.inward ?: P.O; val was = raft.t; raft.t = ((g dot way) / (way dot way)).toFloat().coerceIn(0f, 1f); if (raft.t >= 0.97f) { raft.go(true); raft.finish(); buzz(); sounds.thud(); onRest() } else if ((was < 0.5f) != (raft.t < 0.5f)) sounds.note(300.0 + 200 * raft.t, 40, 0.08f) } },
        onUp = { _, tapped -> if (raft.held) raft.go(tapped || raft.t > 0.45f) else if (!raft.busy && (folding || pushing)) onMiss(stage.hand(trail, (w / d).toDouble()).most) })) {
        val u = d; canal(canal, u, time); val bob = Offset(1.6f * u * sin(time * 0.7f), 1.3f * u * sin(time * 0.9f + 1)); val thick = (v.u * 0.17f).coerceIn(5 * u, 9.5f * u)
        for (l in raft.loose) { val g = l.age / Raft.LOOSE; val c = l.cell.p; val by = v.at(c + l.way * (0.15 + 1.5 * g)) - v.at(c); shape.trace(listOf(P(0.0, 0.0), P(1.0, 0.0), P(1.0, 1.0), P(0.0, 1.0)).map { v.at(c + it) }); translate(by.x, by.y) { weed(shape, weed, u, 0.9f * (1 - g), squares = false) } }
        translate(bob.x, bob.y) {
            val f = raft.fold; val q = raft.push; val t = raft.t; shape.trace(raft.outline().map { v.at(it) }); weed(shape, weed, u); val moving = when { f != null -> setOf(Rod.between(f.a, f.corner), Rod.between(f.corner, f.b)); q != null -> setOf(q.rod); else -> emptySet() }
            if (f != null) { val c = v.at(mix(f.corner.p, f.far.p, t.toDouble())); drawPath(flap.trace(listOf(v.at(f.a), c, v.at(f.b))), Hue.weedDark.copy(alpha = 0.35f)) }
            val low2 = if (raft.fresh > 0 && !raft.busy) freshOf(raft, rods) else emptySet()
            for (r in rods) if (r !in moving) rod(v.at(r.a), v.at(r.b), thick, body = if (r in low2) Hue.fresh else Hue.bamboo)
            for (k in knots) if (f == null || k != f.corner) knot(v.at(k), thick)
            if (f != null) { val lift = 2 * sqrt((t * (1 - t)).coerceAtLeast(0f)); val c = v.at(mix(f.corner.p, f.far.p, t.toDouble())); rod(v.at(f.a), c, thick * (1 + 0.16f * lift), lift, Hue.fresh); rod(c, v.at(f.b), thick * (1 + 0.16f * lift), lift, Hue.fresh); knot(c, thick) }
            if (q != null) { val by = q.inward * t.toDouble(); val a = q.rod.a.p; val b = q.rod.b.p; rod(v.at(a + by), v.at(b + by), thick); val pile = Offset(w * 0.5f, low + 16 * u)
                // Two rods come from the bank, and arrive just when the gaps are one metre wide.
                val e = ease(t); for ((k, x) in listOf(a, b).withIndex()) { val m = mix(pile + Offset((k * 2 - 1) * 26 * u, 0f), v.at(x + q.inward * 0.5), e); val way = mix(Offset(1f, 0f), (v.at(x + q.inward) - v.at(x)) / v.u, e).let { it / it.getDistance().coerceAtLeast(0.01f) } * (v.u / 2); rod(m - way, m + way, thick, (1 - e) * 1.2f, Hue.fresh) } }
            // Where a finger can take hold.
            val pulse = 0.55f + 0.35f * sin(time * 3f); for (k in folds) drawCircle(androidx.compose.ui.graphics.Color.White.copy(alpha = pulse), 11 * u, v.at(k.corner), style = Stroke(2.6f * u)); if (folds.isEmpty()) for (k in pushes) { val m = v.at(mix(k.rod.a.p, k.rod.b.p, 0.5)); val i = (v.at(k.inward) - v.at(P.O)) / v.u; chevron(m + i * (13 * u), i, u, pulse) }
            over(v, time) }
        shelf(set, Rect(0f, low, w, h), u, raft.edge, raft.cells.size.toDouble(), most = maxOf(24, raft.edge), glow = if (raft.fold != null) setOf(raft.edge - 2, raft.edge - 1) else if (raft.fresh > 0) setOf(raft.edge - 2, raft.edge - 1) else emptySet())
    }
    for ((i, f) in folds.withIndex()) QuietSpot("Fold in corner ${i + 1}", v.at(f.corner)) { raft.take(f); raft.go(true); sounds.pop() }
    for ((i, q) in pushes.withIndex()) QuietSpot("Push in rod ${i + 1}", v.at(mix(q.rod.a.p, q.rod.b.p, 0.5))) { raft.take(q); raft.go(true); sounds.pop() }
}
/** The rods round the last dent that was pushed: they glow for a moment, so the eye finds what is new. */
private fun freshOf(raft: Raft, rods: List<Rod>): Set<Rod> { val l = raft.loose.lastOrNull() ?: return emptySet(); val d = (0..3).firstOrNull { ((l.cell.to(it).p - l.cell.p) far l.way) < 1e-6 } ?: return emptySet(); return setOf(l.cell.rod(d + 1), l.cell.rod(d + 3)).filter { it in rods }.toSet() }
internal fun DrawScope.chevron(c: Offset, way: Offset, u: Float, alpha: Float, color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White) { val n = Offset(-way.y, way.x); val tip = c + way * (5 * u); val p = tip - way * (8 * u); drawLine(color.copy(alpha = alpha), p + n * (8 * u), tip, 3 * u, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(color.copy(alpha = alpha), p - n * (8 * u), tip, 3 * u, androidx.compose.ui.graphics.StrokeCap.Round) }

/** A round grip with an arrow in it: this can be pulled that way. */
internal fun DrawScope.grip(c: Offset, way: Offset, u: Float, color: androidx.compose.ui.graphics.Color) { drawCircle(androidx.compose.ui.graphics.Color.White, 13 * u, c); drawCircle(color, 13 * u, c, style = Stroke(2.6f * u)); drawLine(color, c - way * (6 * u), c + way * (4.5f * u), 2.6f * u, androidx.compose.ui.graphics.StrokeCap.Round); chevron(c + way * (2.4f * u), way, u * 0.68f, 1f, color) }

/** The three ways it can go, before the finger moves. */
@Composable internal fun Bets(onPick: (String) -> Unit) = Reach { for ((id, t) in listOf("shorter" to "Fewer rods", "same" to "Just 18", "longer" to "More rods")) Pick(t) { onPick(id) } }

/** Folding, and then pushing. [small]: first see how small the inside can get. [goal]: open with that, no bet before it. [only]: a fold, and no push after it. */
@Composable
internal fun Folding(stage: Stage, small: Boolean = false, pushFirst: Boolean = false, goal: Boolean = false, only: Boolean = false, onDone: () -> Unit) {
    val turn = remember { stage.sit(V.box(5, 4)).turn }; val raft = remember { Raft(Loop.box(5, 4)) }; var step by remember { mutableIntStateOf(if (pushFirst) 4 else if (goal) 3 else 0) }; var bet by remember { mutableStateOf("") }; var missed by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    val q = remember { Bite(5, 4, 1, 1, Bite.Cut.CORNER, tilt = abs(sin(turn * Math.PI / 90)).coerceIn(0.0, 1.0)) }; val aside = remember { Bite(5, 4, 1, 1, Bite.Cut.SIDE, 0, tilt = q.tilt) }; val look = remember { org.navgurukul.geometry.core.learn.Look.of(V.box(5, 4).map { p -> V(Offset.Zero, 1f, turn).r(p) }) }; LaunchedEffect(step) { if (step == 0 || step == 4) stage.asked() }; val stuck = Loop.folds(raft.cells).isEmpty() && !raft.busy; val least = Loop.least(raft.edge)
    val nudge = missed >= 2
    val say = when (step) { 0 -> if (only) "This time push a 'corner' in. The 'edge' will need…" else "If you push one corner in, the 'edge' will need…"; 1 -> if (nudge) "Put a finger on a white ring, and push it 'across' its square." else "Now push a corner in, across its square."
        2 -> (if (bet == "same") "Yes: '18 rods', " else "Still '18 rods': ") + "two only turned over. But one 'square' is gone."
        3 -> if (goal && raft.folds == 0) (if (nudge) "Put a finger on a white ring, and push it 'across' its square." else "18 rods, 20 squares. Fold corners in: how 'few' squares can be left?") else if (raft.cells.size == least) "'$least squares' is the least: a thin snake. And still '18 rods'." else if (stuck) "No corner can fold now. 'Undo' a few, and fold in another order." else "Keep folding. How 'small' can the inside get?"
        4 -> if (pushFirst) "18 rods hold 20 squares. Push a side in, and the 'edge' will need…" else "Now push the 'middle' of a side in. The 'edge' will need…"; 5 -> if (nudge) "Put a finger on a rod with an arrow. Push it the way it 'points'." else "Push a rod in, the way its arrow points."
        else -> if (raft.pushes == 1) (if (bet == "longer") "Yes, two" else "Two") + " more rods came. Smaller 'inside', and a longer 'edge'!" else "${raft.edge} rods now, for only ${raft.cells.size} 'squares'." }
    Ground(say, Hue.bank, pad = { when (step) {
        0 -> Bets { bet = it; stage.answered(q, it, guess = 1 / 3.0, stage = 2, turned = 0.0, look = look); step = 1 }
        1 -> {}; 2 -> if (only) Go("Go on", onClick = onDone) else Go(if (small) "Keep folding" else "Now a side") { if (small) step = 3 else { raft.lay(Loop.box(5, 4)); step = 4; bet = ""; missed = 0 } }
        3 -> Reach { Pick("Undo", enabled = raft.canUndo) { raft.undo() }; if (raft.cells.size == least || raft.folds >= 6) Go("Go on") { raft.lay(Loop.box(5, 4)); step = 4; missed = 0 } }
        4 -> Bets { bet = it; stage.answered(aside, it, guess = 1 / 3.0, stage = 2, turned = 0.0, look = look); step = 5 }; 5 -> {}; else -> Go("Go on", onClick = onDone) } }) {
        RaftScene(stage, raft, turn, remember { Loop.box(5, 4) }, folding = step == 1 || step == 3, pushing = step == 5 || step == 6, step = step, says = "A loop on the canal.", onMiss = { h -> missed += if (h == Drag.STUCK || h == Drag.STILL) 2 else 1 }, onRest = { if (step == 1) step = 2 else if (step == 5) { step = 6; sounds.good() }; missed = 0 }) } }

/** One loop, 18 rods, pulled longer and thinner. */
@Composable
internal fun Stretching(stage: Stage, asks: Boolean, first: Boolean = false, tall: Int = 4, long: Int = 5, onDone: () -> Unit) { val half = tall + long; val turn = remember { stage.sit(V.box(5, 4)).turn }; var l by remember { mutableFloatStateOf(long.toFloat()) }; var aim by remember { mutableFloatStateOf(long.toFloat()) }; var held by remember { mutableStateOf(false) }; var bet by remember { mutableStateOf(if (asks) "" else "-") }
    var seen by remember { mutableStateOf(listOf(long)) }; val end = half - 1; val q = remember { HoldsMore(long to tall, half - 2 to 2) }; LaunchedEffect(Unit) { stage.asked() }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val now = l.toInt(); val whole = l == now.toFloat()
    fun reach(n: Int) { if (n !in seen) { seen = seen + n; sounds.note(260.0 + 60 * n, 160, 0.2f); buzz() } }
    val done = end in seen
    val say = when { bet.isEmpty() -> if (first) "These '${2 * half} rods' hold ${long * tall} squares. Laid as ${half - 2} by 2, they will hold…" else "The same rods, laid again as ${half - 2} by 2. They will 'hold'…"; done && whole && now == end -> "Still '${2 * half} rods'. The inside fell from ${long * tall} to '$end squares'."; seen.size == 1 -> "Pull an end 'out', and keep your eye on the squares."; else -> "Longer and thinner, with the same '${2 * half} rods'. Pull on." }
    Ground(say, Hue.bank, high = 125, pad = { if (seen.size > 1 || done) Reach { for (n in seen.sorted()) Sum("$n × ${half - n} = ${n * (half - n)}", size = 15) }
        if (bet.isEmpty()) Reach { for ((id, t) in listOf("A" to "Less", "same" to "Just as much", "B" to "More")) Pick(t) { bet = id; stage.answered(q, id, guess = 1 / 3.0, stage = 3, turned = 0.0, look = org.navgurukul.geometry.core.learn.Look.of(V.box(5, 4).map { p -> V(Offset.Zero, 1f, turn).r(p) })) } }
        else Reach { Pick("Shorter", enabled = aim > long) { aim = (aim - 1).coerceAtLeast(long.toFloat()) }; Pick("Stretch", enabled = aim < end) { aim = kotlin.math.floor(aim + 1.001f).coerceAtMost(end.toFloat()) }; if (done) Go("Go on", onClick = onDone) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = h - SHELF * d; val v = remember(w, h) { V.fit(V.box(end, tall), Rect(30 * d, 26 * d, w - 30 * d, low - 26 * d), turn, 54 * d) }; val canal = remember(w, low) { Canal(Size(w, h), low, d) }; val weed = remember(v) { Weed(v, end, tall) }; val set = rememberGeo(); val shape = remember { Path() }; val grab = remember { floatArrayOf(0f) }
        val awake = rememberAwake(); val time by rememberFrames(true, awake) { dt -> if (!held && l != aim) { l = if (stage.still) aim else if (l < aim) minOf(aim, l + dt * 2.2f) else maxOf(aim, l - dt * 2.2f); if (l == aim) reach(l.toInt()) } }
        Canvas(Modifier.fillMaxSize().testTag("raft").wakes(awake).semantics { contentDescription = "A loop of ${2 * half} rods" + if (whole) ", $now long and ${half - now} wide." else "." }.fingerFor(bet.isEmpty(), onDown = { p -> val far = abs(v.back(p).x - end / 2.0); held = bet.isNotEmpty() && far > l / 2 - 1.2; grab[0] = (l / 2 - far).toFloat(); true }, onMove = { p, _ -> if (held) { l = (2 * (abs(v.back(p).x - end / 2.0).toFloat() + grab[0])).coerceIn(long.toFloat(), end.toFloat()); val n = Math.round(l); if (abs(l - n) < 0.06f) reach(n) } }, onUp = { _, _ -> if (held) { held = false; aim = Math.round(l).toFloat(); if (l == aim) reach(l.toInt()) } })) {
            val u = d; canal(canal, u, time); val wide = half - l; val y0 = (tall - wide) / 2.0; val x0 = (end - l) / 2.0; val x1 = x0 + l; val box = listOf(P(x0, y0), P(x1, y0), P(x1, y0 + wide), P(x0, y0 + wide)); val thick = (v.u * 0.17f).coerceIn(5 * u, 9.5f * u)
            shape.trace(box.map { v.at(it) }); weed(shape, weed, u, squares = false); if (whole) for (i in 1 until now) drawLine(Hue.weedLine.copy(alpha = 0.6f), v.at(x0 + i, y0), v.at(x0 + i, y0 + wide), 1.4f * u); if (whole) for (j in 1 until half - now) drawLine(Hue.weedLine.copy(alpha = 0.6f), v.at(x0, y0 + j), v.at(x1, y0 + j), 1.4f * u)
            loopRods(box, 2 * half, v, thick)
            if (bet.isNotEmpty()) for (k in listOf(-1, 1)) { val i = (v.at(1.0, 0.0) - v.at(0.0, 0.0)) / v.u * k.toFloat(); val c = v.at(if (k < 0) x0 else x1, tall / 2.0) + i * (4 * u); grip(c, i, u, Hue.edge) }
            shelf(set, Rect(0f, low, w, h), u, 2 * half, (l * wide).toDouble()) } } }
/** [n] rods laid one after another round a box, starting at its first corner; a rod may bend round a corner while the loop is changing. */
internal fun DrawScope.loopRods(box: List<P>, n: Int, v: V, thick: Float) { val sides = box.indices.map { box[it] to box[(it + 1) % box.size] }; var s = 0; var at = 0.0
    repeat(n) { var left = 1.0; while (left > 1e-4 && s < sides.size) { val (a, b) = sides[s]; val len = a far b; val e = (b - a).unit; val go = minOf(left, len - at); if (go > 1e-3) rod(v.at(a + e * at), v.at(a + e * (at + go)), thick); at += go; left -= go; if (at >= len - 1e-4) { s++; at = 0.0 } }; if (s < sides.size) knot(v.at(sides[s].let { (a, b) -> a + (b - a).unit * at }), thick) }
    knot(v.at(box[0]), thick) }
