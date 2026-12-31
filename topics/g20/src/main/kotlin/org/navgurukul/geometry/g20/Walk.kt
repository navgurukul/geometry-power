package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin

// Walk it, then rake it: the same loop measured in the two ways that belong to it.

/** Somebody going round an outline. [s] is how many metres they have gone. */
internal class Walker(val ps: List<P>) {
    val legs = ps.indices.map { ps[it] to ps[(it + 1) % ps.size] }; val lens = legs.map { (a, b) -> a far b }; val total = lens.sum(); private val upTo = lens.runningFold(0.0, Double::plus)
    var s by mutableFloatStateOf(0f); var aim = 0f; var held = false; /** How many sides may be walked for now. */ var cap = ps.size; private val end get() = upTo[cap.coerceAtMost(ps.size)]
    fun leg(s: Double) = legs.indices.first { s < upTo[it + 1] - 1e-6 || it == legs.size - 1 }
    fun at(s: Double): P { val i = leg(s); val (a, b) = legs[i]; return a + (b - a) * ((s - upTo[i]) / lens[i]).coerceIn(0.0, 1.0) }
    /** How many sides are behind them. */
    val passed get() = legs.indices.count { s >= upTo[it + 1] - 0.05 }
    val home get() = s >= total - 0.05
    /** Goes along with a finger, but only along the edge, and never leaps across to another side. */
    fun follow(q: P) { var best = s.toDouble(); var least = at(best) far q; var x = s - 0.5; while (x < s + 1.4) { if (x in 0.0..end) { val f = at(x) far q; if (f < least - 1e-6) { least = f; best = x } }; x += 0.04 }; s = (if (best > end - 0.12) end else best).toFloat(); aim = s }
    fun nextCorner() { aim = minOf(end, upTo.first { it > maxOf(s, aim) + 0.06 || it == upTo.last() }).toFloat() }
    fun pass(dt: Float) { if (!held && s < aim) s = minOf(aim, s + dt * 6f) }
}
/** A rake pulled across rows: [r] metres so far, out of [high]. What is raked stays raked. */
internal class Raker(val high: Double) { /** Not further than this for now. */ var cap = high; var r by mutableFloatStateOf(0f); var aim = 0f; var held = false; val rows get() = (r + 0.03f).toInt(); val done get() = r >= high - 0.03
    fun to(y: Double) { r = maxOf(r, y.toFloat().coerceIn(0f, cap.toFloat())); if (r > high - 0.07) r = high.toFloat(); aim = r }
    fun next() { aim = minOf(cap.toFloat(), kotlin.math.floor(maxOf(aim, r) + 1.02f)) }
    fun pass(dt: Float) { if (!held && r < aim) r = minOf(aim, r + dt * 2.6f) } }

/** The rake itself, [l] metres wide, with its teeth on the line y = [y]. */
internal fun DrawScope.rake(v: V, l: Double, y: Double, u: Float) { val a = v.at(0.06, y - 0.12); val b = v.at(l - 0.06, y - 0.12); val down = (v.at(0.0, -1.0) - v.at(0.0, 0.0)) / v.u; val m = (a + b) / 2f; val far = m + down * (v.u * 1.15f)
    drawLine(Color.Black.copy(alpha = 0.18f), m + Offset(2 * u, 4 * u), far + Offset(2 * u, 4 * u), 7 * u, StrokeCap.Round); drawLine(Color(0xFF7A4A1C), m, far, 7 * u, StrokeCap.Round); drawLine(Color(0xFFC98C4B), m, far, 3.6f * u, StrokeCap.Round)
    val n = (l * 5).toInt(); for (i in 0..n) { val p = mix(a, b, i / n.toFloat()); drawLine(Color(0xFF5A3410), p, p - down * (v.u * 0.16f), 2.4f * u, StrokeCap.Round) }
    drawLine(Color.Black.copy(alpha = 0.18f), a + Offset(1.5f * u, 4 * u), b + Offset(1.5f * u, 4 * u), 11 * u, StrokeCap.Round); drawLine(Color(0xFF7A4A1C), a, b, 11 * u, StrokeCap.Round); drawLine(Color(0xFFD79A57), a, b, 6 * u, StrokeCap.Round) }

/** A loop of [l] by [w] on the canal, walked ([mode] 1) and raked ([mode] 2). [known]: sides that carry their number from the start. */
@Composable
internal fun BoxWithConstraintsScope.WalkCanvas(stage: Stage, l: Int, w: Int, walker: Walker, raker: Raker, mode: Int, turn: Double, unit: Boolean, plain: Boolean = false, known: Set<Int> = emptySet(), line: Boolean = true, onRow: (Int) -> Unit = {}) {
    val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = h - SHELF * d; val big = LocalDensity.current.fontScale.coerceAtLeast(1f); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val v = remember(wide, h) { V.fit(V.box(l, w), Rect(46 * big * d, 48 * d, wide - 46 * big * d, low - 48 * d), turn, 54 * d) }; val canal = remember(wide, low) { Canal(Size(wide, h), low, d) }; val weed = remember(v) { Weed(v, l, w) }; val shape = remember { Path() }; val trail = remember { Path() }
    val told = remember { intArrayOf(0, 0) }; val grab = remember { floatArrayOf(0f) }
    fun heard() { if (walker.passed > told[0]) { told[0] = walker.passed; sounds.note(330.0 + 50 * told[0], 140, 0.2f); buzz() }; if (raker.rows > told[1]) { told[1] = raker.rows; sounds.note(260.0 + 45 * told[1], 160, 0.2f); buzz(); onRow(told[1]) } }
    val awake = rememberAwake(); val time by rememberFrames(true, awake) { dt -> walker.pass(if (stage.still) 99f else dt); raker.pass(if (stage.still) 99f else dt); heard() }
    val walked = walker.passed; val says = "A loop ${if (known.isEmpty() && walked == 0) "" else "$l long and $w wide "}on the canal." + (if (walked > 0) " The duck has gone ${if (walker.home) "all the way home" else "$walked sides"}." else "") + if (raker.rows > 0) " ${raker.rows} rows of $l raked." else ""
    Canvas(Modifier.fillMaxSize().testTag("walk").wakes(awake).semantics { contentDescription = says }.fingerFor(mode, onDown = { p -> if (mode == 1) { walker.held = (v.at(walker.at(walker.s.toDouble())) - p).getDistance() < 64 * d } else if (mode == 2) { raker.held = true; grab[0] = (w - v.back(p).y - raker.r).toFloat() }; true },
        onMove = { p, _ -> if (mode == 1 && walker.held) walker.follow(v.back(p)) else if (mode == 2 && raker.held) raker.to(w - v.back(p).y - grab[0]); heard() }, onUp = { _, tapped -> walker.held = false; raker.held = false; if (tapped) { if (mode == 1) walker.nextCorner() else if (mode == 2) raker.next() } })) {
        val u = d; canal(canal, u, time); val thick = (v.u * 0.17f).coerceIn(5 * u, 9.5f * u); val r = raker.r.toDouble()
        shape.trace(V.box(l, w).map { v.at(it) }); weed(shape, weed, u, squares = false)
        if (r > 0) { shape.trace(listOf(P(0.0, w - r), P(l.toDouble(), w - r), P(l.toDouble(), w.toDouble()), P(0.0, w.toDouble())).map { v.at(it) }); drawPath(shape, Hue.weedLight.copy(alpha = 0.62f)); squares(v, l, w, raker.rows, u); for (k in 1..raker.rows) label(set, "${k * l}", v.at(l - 0.5, w - k + 0.5), u, Hue.inside, size = 15f) }
        loopRods(V.box(l, w), 2 * (l + w), v, thick)
        if (walker.s > 0) { val done = walker.s.toDouble(); val pts = ArrayList<Offset>(); var x = 0.0; for (i in walker.legs.indices) { pts += v.at(walker.legs[i].first); x += walker.lens[i]; if (x > done) break }; pts += v.at(walker.at(done)); trail.trace(pts, closed = false); drawPath(trail, Hue.edge.copy(alpha = 0.85f), style = Stroke(3.4f * u, cap = StrokeCap.Round)) }
        if (mode == 2 && !raker.done) rake(v, l.toDouble(), w - r, u)
        val c = P(l / 2.0, w / 2.0); for (i in walker.legs.indices) if (i in known || walked > i) { val (a, b) = walker.legs[i]; val m = mix(a, b, 0.5); val out = (v.at(m) - v.at(c)).let { it / it.getDistance() }; label(set, "${Math.round(walker.lens[i])}" + if (unit) " m" else "", v.at(m) + out * (28 * u), u, Hue.edge, size = 17f) }
        val s = walker.s.toDouble(); val at = walker.at(s); val (a, b) = walker.legs[walker.leg(s)]; val seat = v.at(at) + Offset(0f, 1.2f * u * sin(time * 2f)); if (mode <= 1) { if (s == 0.0 && mode == 1) drawCircle(Color.White.copy(alpha = 0.55f + 0.3f * sin(time * 3f)), 24 * u, seat, style = Stroke(2.4f * u)); duck(seat, heading(v.at(a), v.at(b)), 16 * u) } else duck(v.at(walker.at(0.0)) + ((v.at(P.O) - v.at(c)).let { it / it.getDistance() }) * (22 * u), heading(v.at(a), v.at(b)), 16 * u)
        // What was walked lies straight on the bank; what was raked lies there as squares.
        if (line) shelf(set, Rect(0f, low, wide, h), u, if (walker.home) 2 * (l + w) else walker.s.toInt(), (raker.rows * l).toDouble(), unit = unit, told = false).also { if (walker.home) tag(set, "${2 * (l + w)} ${if (unit) "m" else "rods"}", wide, low + 16 * u, u, Hue.edge); if (raker.done) tag(set, "${l * w} ${if (unit && !plain) "m²" else "squares"}", wide, low + 50 * u, u, Hue.inside) } }
}
/** The lines of the rows that are there: [rows] of them, from the top. */
internal fun DrawScope.squares(v: V, l: Int, w: Int, rows: Int, u: Float, color: Color = Hue.weedLine, from: Double = w.toDouble()) { if (rows <= 0) return; for (i in 0..l) drawLine(color, v.at(i.toDouble(), from), v.at(i.toDouble(), from - rows), 1.6f * u); for (j in 0..rows) drawLine(color, v.at(0.0, from - j), v.at(l.toDouble(), from - j), 1.6f * u) }

internal fun walkSum(walker: Walker): String { val n = walker.passed; val x = walker.lens.take(n).joinToString(" + ") { "${Math.round(it)}" }; return if (walker.home) "$x = '${Math.round(walker.total)} m'" else x }

@Composable
internal fun WalkThenRake(stage: Stage, l: Int, w: Int, onDone: () -> Unit) { val plain = stage.depth <= 1; val turn = remember { upright(stage.sit(V.box(l, w)).turn) }; val walker = remember { Walker(V.box(l, w)) }; val raker = remember { Raker(w.toDouble()) }; var mode by remember { mutableIntStateOf(1) }; val sum = "$w × $l = '${l * w} m²'"
    val say = when { mode == 1 && !walker.home -> if (walker.s < 0.3f) "Each rod is '1 m' long. Pull the duck all the way 'round', back home." else "Go on, all the way 'round' to where she began."; mode == 1 -> "She is home. How far it is 'all round' is called the 'perimeter'."
        !raker.done -> "Now pull the rake down. What fills the 'inside', row by row?"; else -> "$w rows of $l fill it. What fills a shape is its 'area'." }
    Ground(say, Hue.bank, high = 125, pad = { if (mode == 1 && walker.passed > 0) Sum(walkSum(walker)); if (raker.done) Reach { Sum(walkSum(walker), size = 16); Sum(if (plain) "$w × $l = '${l * w} squares'" else sum, size = 16) }
        if (mode == 1) { if (walker.home) Go("Now rake it") { mode = 2 } else Pick("Walk") { walker.nextCorner() } } else if (raker.done) Go("Go on", onClick = onDone) else Pick("Rake") { raker.next() } }) { WalkCanvas(stage, l, w, walker, raker, mode, turn, unit = true, plain = plain) } }

/** Why a fold keeps the edge: every new rod lies straight across from the one it was. */
@Composable
internal fun WhyFold(stage: Stage, onDone: () -> Unit) { val turn = remember { stage.sit(V.box(5, 4)).turn }; val cells = remember { Loop.box(5, 4) - At(4, 3) }; val sounds = LocalSounds.current
    val new = remember { listOf(Rod(At(4, 3), true), Rod(At(4, 3), false)) }; val old = remember { listOf(Rod(At(5, 3), true), Rod(At(4, 4), false)) }; var pick by remember { mutableIntStateOf(-1) }; var pairs by remember { mutableStateOf(emptySet<Int>()) }; var off by remember { mutableStateOf(false) }; val run by rememberRun(pairs.size.takeIf { it > 0 }, stage.still, 700)
    fun tapNew(i: Int) { if (i !in pairs) { pick = i; off = false; sounds.pop() } }
    fun tapOld(i: Int) { if (pick < 0) return; if (i == pick) { pairs = pairs + i; pick = -1; off = false; sounds.good() } else { off = true; sounds.thud() } }
    val say = when { pairs.size == 2 -> "Two sides went, two as long came. A fold 'cannot' change the edge."; off -> "Those two meet at a corner. Look straight 'across' the gap."; pick >= 0 -> "Which dashed line lies straight 'across' from it? Tap it."; pairs.size == 1 -> "Just as long. Now the other 'new' rod."; else -> "Why does a fold keep the edge? Tap an orange rod: it is 'new'." }
    Ground(say, Hue.bank, pad = { Go("Go on", pairs.size == 2, onDone) }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = h - SHELF * d; val set = rememberGeo()
        // Held close: only the corner matters now.
        val v = remember(w, h) { V.fit(listOf(P(2.0, 1.4), P(5.6, 1.4), P(5.6, 4.6), P(2.0, 4.6)), Rect(16 * d, 20 * d, w - 16 * d, low - 20 * d), turn, 110 * d) }; val canal = remember(w, low) { Canal(Size(w, h), low, d) }; val weed = remember(v) { Weed(v, 5, 4) }; val shape = remember(v) { pathOf(Loop.rings(cells).first().map { v.at(it) }) }; val awake = rememberAwake(); val time by rememberFrames(true, awake)
        fun middle(r: Rod) = v.at(mix(r.a.p, r.b.p, 0.5))
        Canvas(Modifier.fillMaxSize().testTag("why").wakes(awake).semantics { contentDescription = "A loop with one corner folded in. Two new rods, and two dashed places where they were." }.fingerFor(Unit, onDown = { true }, onUp = { p, tapped -> if (tapped) { val i = (0..1).minBy { (middle(new[it]) - p).getDistance() }; val j = (0..1).minBy { (middle(old[it]) - p).getDistance() }; val a = (middle(new[i]) - p).getDistance(); val b = (middle(old[j]) - p).getDistance(); if (minOf(a, b) < 46 * d) { if (a <= b) tapNew(i) else tapOld(j) } } })) {
            val u = d; canal(canal, u, time); val thick = (v.u * 0.15f).coerceIn(7 * u, 13 * u); weed(shape, weed, u); for (r in Loop.rods(cells)) if (r !in new) rod(v.at(r.a), v.at(r.b), thick)
            for ((i, r) in old.withIndex()) { drawLine(Color.White.copy(alpha = if (pick >= 0) 0.75f + 0.25f * sin(time * 4f) else 0.8f), v.at(r.a), v.at(r.b), 5 * u, pathEffect = dash(u, 9f, 7f)); if (i in pairs) label(set, "1 m", middle(r) + (middle(r) - v.at(4.5, 3.5)).let { it / it.getDistance() } * (24 * u), u, Hue.edge) }
            for ((i, r) in new.withIndex()) { val by = old[i].a.p - r.a.p; if (i in pairs) { val last = i == pairs.last(); val k = if (last) ease(run) else 1f; for (z in 0..3) { val q = mix(P.O, by, k * z / 3.0); rod(v.at(r.a.p + q), v.at(r.b.p + q), thick, body = Hue.fresh, fade = if (z == 0 || z == 3) 1f else 0.16f) } } else { if (pick == i) drawLine(Color.White.copy(alpha = 0.8f), v.at(r.a), v.at(r.b), thick * 1.9f, StrokeCap.Round); rod(v.at(r.a), v.at(r.b), thick, body = Hue.fresh) } }
            // The loop is held so close that it runs on under the bank.
            bank(canal); drawRect(Color(0xFFF3DFB4), Offset(0f, low + 40 * u), Size(w, h - low)); shelf(set, Rect(0f, low, w, h), u, 18, 19.0) }
        for (i in 0..1) { QuietSpot("New rod ${i + 1}", middle(new[i]), enabled = i !in pairs) { tapNew(i) }; QuietSpot("Old place ${i + 1}", middle(old[i]), enabled = pick >= 0) { tapOld(i) } } } }

/** Why the fatter loop holds more: its top row, stood at the end, is longer than the end is high. Here [l] by [w] becomes one longer and one lower. */
@Composable
internal fun RowStands(stage: Stage, l: Int, w: Int, ask: Boolean, onDone: () -> Unit) { val turn = remember { stage.sit(V.box(l, w)).turn.let { upright(it, 0.4) } }; val over = l - (w - 1); var said by remember { mutableStateOf<String?>(null) }; var typed by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val q = remember { HoldsMore(l to w, l + 1 to w - 1, much = true) }; androidx.compose.runtime.LaunchedEffect(Unit) { if (ask) stage.asked() }
    var k by remember { mutableFloatStateOf(0f) }; var aim by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; val asking = ask && said == null; val done = k >= 1f; val now = "${l + 1} × ${w - 1}"; val rows = if (w == 2) "1 row" else "${w - 1} rows"
    val say = when { asking -> "Stand the top row of $l beside $rows. How many squares will be left 'over'?"; !done -> if (ask) "Stand the top row up at the end, and see." else "Why does $l × $w beat $now? Stand its top 'row' at the end."
        else -> (if (ask && said == q.answer) "Yes. " else "") + "${w - 1} fit and '$over' are left over. So $now holds $over fewer 'squares'." }
    Ground(say, Hue.bank, high = 125, pad = { if (asking) Keys(typed, { typed = it }) { said = it; stage.answered(q, it, stage = 3); if (it == q.answer) sounds.good() else sounds.thud() } else if (done) { Sum("$l × $w = ${l * w}     $now = ${(l + 1) * (w - 1)}"); Go("Go on", onClick = onDone) } else Pick("Stand it up") { aim = 1f } }) {
        val d = LocalDensity.current.density; val wide = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(wide, h) { V.fit(V.box(l + 1.4, l.toDouble()), Rect(20 * d, 20 * d, wide - 20 * d, h - 20 * d), turn, 50 * d) }; val canal = remember(wide, h) { Canal(Size(wide, h + 60 * d), h + 40 * d, d) }; val awake = rememberAwake(); val time by rememberFrames(true, awake) { dt -> if (!held && k != aim) { k = if (stage.still) aim else if (k < aim) minOf(aim, k + dt * 1.1f) else maxOf(aim, k - dt * 1.6f); if (k == 1f) { sounds.good(); buzz() } } }
        val path = remember { Path() }; val from = P(l / 2.0, w - 0.5); val to = P(l + 0.5, l / 2.0); fun middle(k: Double) = mix(from, to, k) + P(0.35, 0.9) * (4 * k * (1 - k))
        Canvas(Modifier.fillMaxSize().testTag("row").wakes(awake).semantics { contentDescription = "$w rows of $l squares." + if (done) " The top row stands at the end: $over squares stick out above." else "" }.fingerFor(asking, onDown = { p -> held = !asking && !done && (v.back(p) far middle(k.toDouble())) < l / 2.0 + 0.4; true }, onMove = { p, _ -> if (held) { val g = v.back(p); val span = to - from; k = (((g - from) dot span) / (span dot span)).toFloat().coerceIn(0f, 1f); aim = k; if (k > 0.93f) { held = false; aim = 1f } } }, onUp = { _, tapped -> if (held) { held = false; aim = if (tapped || k > 0.5f) 1f else 0f } })) {
            val u = d; canal(canal, u, time); fun tile(c: P, deg: Double, fill: Color, line: Color) { val a = P.polar(0.5, deg); val b = P.polar(0.5, deg + 90); path.trace(listOf(c - a - b, c + a - b, c + a + b, c - a + b).map { v.at(it) }); drawPath(path, fill); drawPath(path, line, style = Stroke(1.8f * u)) }
            drawPath(path.trace(V.box(l, w - 1).map { v.at(it) + Offset(3 * u, 5 * u) }), Color.Black.copy(alpha = 0.14f)); for (j in 0 until w - 1) for (i in 0 until l) tile(P(i + 0.5, j + 0.5), 0.0, Hue.weed, Hue.weedLine)
            if (k < 1) drawPath(path.trace(V.box(1, w - 1).map { v.at(it + P(l, 0)) }), Color.White.copy(alpha = 0.7f), style = Stroke(2 * u, pathEffect = dash(u)))
            val e = ease(k).toDouble(); val m = middle(e); val turnBy = 90 * e; val dir = P.polar(1.0, turnBy); for (i in 0 until l) { val out = done && i >= w - 1; tile(m + dir * (i - (l - 1) / 2.0), turnBy, if (out) Hue.fresh else Hue.weedLight, if (out) Hue.edge else Hue.weedLine) } } } }

/** The signature way in. What is asked grows with [Stage.depth]: what happens, then how much, then why. */
@Composable
internal fun FoldWay(stage: Stage) { val deep = stage.depth; var at by remember { mutableIntStateOf(0) }; val next: () -> Unit = { at++ }
    val q = remember { if (deep <= 1) Make.bite(stage.rng, listOf(Bite.Cut.SIDE, Bite.Cut.CORNER).random(stage.rng), false) else if (deep == 2) Make.bite(stage.rng, Bite.Cut.SIDE, true) else Make.more(stage.rng, if (deep == 3) HoldsMore.Kind.SAME else HoldsMore.Kind.LESS, false, true) }
    val end = { stage.done(when (deep) { 1 -> Keep.fold; 2 -> Keep.both(5, 4); else -> Keep.why }) }
    when (deep) { 1 -> when (at) { 0 -> Folding(stage, small = true, onDone = next); 1 -> WalkThenRake(stage, 5, 4, next); else -> AskView(stage, q) { end() } }
        2 -> when (at) { 0 -> Folding(stage, pushFirst = true, onDone = next); 1 -> Folding(stage, only = true, onDone = next); 2 -> Stretching(stage, true, onDone = next); 3 -> WalkThenRake(stage, 5, 4, next); else -> AskView(stage, q) { end() } }
        3 -> when (at) { 0 -> Stretching(stage, true, first = true, onDone = next); 1 -> RowStands(stage, 5, 4, false, next); 2 -> Folding(stage, onDone = next); 3 -> WhyFold(stage, next); else -> AskView(stage, q) { end() } }
        else -> when (at) { 0 -> Folding(stage, goal = true, onDone = next); 1 -> WhyFold(stage, next); 2 -> Stretching(stage, true, onDone = next); 3 -> RowStands(stage, 5, 4, false, next); 4 -> RowStands(stage, 6, 3, true, next); else -> AskView(stage, q) { end() } } } }

/** What goes into the Rule Book. Each example is something that was done on the way. */
internal object Keep { private const val P2 = "P = 2(l + w)"; private const val A2 = "A = l × w"; private const val WORDS = "'Perimeter' is how far it is all round, in metres. 'Area' is how much is inside, in square metres."
    val fold = Keepsake("The 'edge' is a length you walk. The 'inside' is rows you fill. One can grow while the other shrinks.", "", "18 rods round 20 squares. A side pushed in: 20 rods, 19 squares.")
    fun both(l: Int, w: Int) = Keepsake("$WORDS One can grow while the other shrinks.", "$P2,  $A2", "$l by $w: ${2 * (l + w)} m round, ${l * w} m² inside")
    fun home(l: Int, w: Int) = Keepsake("'Perimeter' is the whole way round. Sides with no number on them count too.", P2, "$l by $w: $l + $w + $l + $w = ${2 * (l + w)} m")
    val why = Keepsake("With the same edge, a long thin shape holds 'less' than a fat one.", "$P2,  $A2", "18 rods: 5 × 4 holds 20, and 8 × 1 holds 8")
    fun rows(l: Int, half: Int) = Keepsake("'Area' is rows: how many squares fill one row, times how many rows.", A2, "$l × ${num(half)} = ${num(l * half)}")
    /** [cm]: how wide the tiles were that covered one square metre. */
    fun metre(cm: Int) = (100 / cm).let { n -> Keepsake("One square metre takes 'rows' of small tiles, not just one row of them.", "1 m² = 100 cm × 100 cm = 10,000 cm²", "Tiles $cm cm wide: $n rows of $n make ${n * n} in 1 m²") }
    val joined = Keepsake("When shapes join, the sides that touch go 'inside'. Each touch takes away 2.", "P = 4n − 2t", "12 buns: 14 brown sides when packed close, 48 when all apart")
    val rim = Keepsake("The edge is counted in 'sides', not in squares. A corner square has two sides on it.", "P = 2(l + w)", "A 6 by 5 loaf: 18 squares on the rim, 22 crusts")
    val side = Keepsake("Half of the edge is one side and the side 'next' to it.", "l = P ÷ 2 − w", "20 rods, one side 4: the next side is 10 − 4 = 6")
    val rafts = Keepsake("When shapes join, the sides that touch go 'inside'. They are edge no more.", "", "Rafts of 16 m and 14 m, joined along 3 m: 24 m round")
    fun ink(most: Int, least: Int) = Keepsake("One line can go round much or little. The rounder the loop, the more it holds.", "", "The same ink: $most squares, and $least")
    fun one(round: Int, l: Int, w: Int) = Keepsake("Many frames have the same edge. Edge and inside 'together' leave only one.", "$P2,  $A2", "$round rods and ${l * w} squares: only $l × $w")
    fun bill(l: Int, w: Int) = Keepsake("$WORDS Ask first: is it a walk, or a floor to fill?", "$P2,  $A2", "A roof $l m by $w m: ${2 * (l + w)} m of lights, ${l * w} m² of mats")
    fun ask(q: Q) = when (q) { is Rows -> Keepsake("'Area' is rows: how many fill one row, times how many rows.", A2, q.sum); is Tiles -> Keepsake("One square metre takes 'rows' of small ones, not just one row.", "1 m² = 10,000 cm²", q.sum); is Joined -> Keepsake("When shapes join, the sides that touch go 'inside'.", "", q.sum)
        is Bite -> Keepsake("Cut a piece away and the inside shrinks. The 'edge' may not.", "", q.sum); is HoldsMore -> Keepsake("The edge does not tell you the inside. Count 'rows'.", A2, q.sum); is Walk -> Keepsake("'Perimeter' is the whole way round, every side of it.", P2, q.sum); else -> Keepsake(WORDS, "$P2,  $A2", q.sum) }
    val game = Keepsake("Where a cut meets the rim sets the 'crust'. How it bends inside sets the 'squares'.", "", "A fold away from the rim moves one square and no crust")
    fun proof(example: String) = Keepsake("Edge and inside are two different things. Knowing one does not tell you the other.", "$P2,  $A2", example)
}
