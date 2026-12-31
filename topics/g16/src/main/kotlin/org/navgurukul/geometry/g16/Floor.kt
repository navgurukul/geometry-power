package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// The dance floor: Asha, her mirror copies over ribbons, and a finger that holds the ribbons.

/** How far the whole floor is turned, taken from how the learner's next figure should sit. */
internal fun leaning(stage: Stage): Double { val f = stage.pose().posing(listOf(P(0, -5), P(0, 5)), stage.rng, closed = false); return short((f(P(0, 1)) - f(P.O)).dir - 90) }
/** The same, for a row of dancers: it runs up or down the longer side of the phone, more or less. */
internal fun rowLeaning(stage: Stage): Double { val a = leaning(stage); val up = if (stage.rng.nextBoolean()) 90.0 else -90.0; return up + (a.mod(180.0) - 90) * 0.28 }
internal const val HALF_FLOOR = 5.7; internal const val LONG_FLOOR = 8.4

/**
 * Ribbons side by side ([lean] 0: they stand at [xs]) or crossing at a peg ([lean] 1: they run in directions [angs]). Everything here is on a level floor; [turn] turns the whole of it on the screen.
 * The first dancer stands at [at], or [far] steps from the peg in direction [dir]; every other one is the copy of the one before.
 */
@Stable internal class Floor16(val turn: Double, xs: List<Double> = listOf(-4.0, 0.0), angs: List<Double> = listOf(110.0, 150.0), at: P = P(-6, 0.4), val dir: Double = 180.0, crossed: Boolean = false) {
    val xs = mutableStateListOf<Double>().also { it.addAll(xs) }; val angs = mutableStateListOf<Double>().also { it.addAll(angs) }
    /** The ends at which the ribbons are held: at the side where the first dancer has more room. 1 or −1, for the whole life of the floor, so that a bead never jumps. */
    val hand: Double = if (!crossed && at.x * cos(turn * PI / 180) * -sin(turn * PI / 180) > 1e-9) -1.0 else 1.0
    /** How she looks when she waits: side by side, her scarf hangs along the ribbons, on the side of the beads, and leaves the other side for the names. */ val rest = if (crossed) 62.0 else if (hand > 0) 150.0 else 10.0
    var at by mutableStateOf(at); var face by mutableDoubleStateOf(rest); var lean by mutableFloatStateOf(if (crossed) 1f else 0f); val far = 4.1
    /** How many dancers have been made, and which one is still only a question: her chalk ring shows no hands. */
    var shown by mutableIntStateOf(3); var asked by mutableIntStateOf(-1)
    /** Dancers drawn as pale chalk, to leave the middle of the chain to the mind. */ var hidden by mutableStateOf(emptySet<Int>())
    var loose by mutableStateOf(emptySet<Int>()); var held by mutableIntStateOf(-1); var tied by mutableStateOf(false); var glow by mutableStateOf(false)
    /** The learner's chalk: a place along the row, or a direction round the peg; and the hand it holds, once said. */ var chalk by mutableStateOf<Double?>(null); var chalkHand by mutableStateOf<Boolean?>(null)
    /** Also draw where the last one lands when the ribbons are used in the other order. */ var pale by mutableStateOf(false)
    /** A pale Asha turned this far round the peg. */ var copy by mutableStateOf<Double?>(null)
    var marks by mutableStateOf(false); var aim by mutableStateOf<Double?>(null); val crossed get() = lean > 0.5f
    var newest by mutableFloatStateOf(1f); /** A strip with steps lies beside the row: the slide arrow keeps clear of it. */ var ruled by mutableStateOf(false)
    /** The arrows for "back" and "on" along the row, as the row lies on the screen. */
    fun keys(): Pair<Icon, Icon> { val e = turnedBy(P(1, 0), turn); return if (abs(e.x) > abs(e.y)) (if (e.x > 0) Icon.LEFT to Icon.RIGHT else Icon.RIGHT to Icon.LEFT) else if (e.y > 0) Icon.DOWN to Icon.UP else Icon.UP to Icon.DOWN }
    /** Where the arrow of the gap is drawn, from ribbon to ribbon, and the arrow of the slide, from the first dancer to the last. */
    fun gapEnds() = (at.y - 2.2 * hand).let { h -> turnedBy(P(xs[0], h), turn) to turnedBy(P(xs[1], h), turn) }
    fun slideEnds() = (at.y + (if (ruled) 2.8 else 2.1) * hand).let { h -> turnedBy(P(at.x, h), turn) to turnedBy(P(last, h), turn) }

    val lines get() = if (crossed) angs else xs; val count get() = minOf(xs.size, angs.size).let { if (lean == 0f) xs.size else if (lean == 1f) angs.size else it }
    /** Ribbon [i] on the screen's floor: a point of it and its direction. */
    fun line(i: Int): Pair<P, P> = line(xs.getOrElse(i) { 0.0 }, angs.getOrElse(i) { 90.0 })
    fun line(x: Double, a: Double): Pair<P, P> { val d = if (lean == 1f) a else 90 + short(2 * (a - 90)) / 2 * lean; return turnedBy(P(x * (1 - lean), 0), turn) to turnedBy(P.polar(hand, d), turn) }
    fun flip(i: Int) = line(i).let { Move.flip(it.first, it.first + it.second) }
    val start get() = at * (1.0 - lean) + P.polar(far, dir) * lean.toDouble()
    val stand get() = Move.spin(P.O, face - 90 + turn) then Move.slide(turnedBy(start, turn))
    fun chain(): List<Move> { val out = ArrayList<Move>(); var m = stand; out += m; for (i in 0 until count) { m = m then flip(i); out += m }; return out }
    fun swapped() = (count - 1 downTo 0).fold(stand) { m, i -> m then flip(i) }
    /** A point of the screen's floor as a place in the row, or a direction round the peg. */
    fun along(p: P) = turnedBy(p, -turn).let { if (crossed) it.dir else it.x }
    fun spot(v: Double) = turnedBy(if (crossed) P.polar(far, v) else P(v, at.y), turn)
    val gap get() = if (crossed) between(angs[0], angs[1]) else abs(xs[1] - xs[0])
    val last get() = Chain.last(crossed.not(), lines.take(2), if (crossed) dir else at.x)
    val look get() = line(0).let { (a, u) -> Look.of(listOf(a - u * 5.0, a + u * 5.0), others = count - 1, closed = false) }
    fun tape() = if (crossed) "${num(gap)}° → turn ${num(2 * gap)}°" else "gap ${num(gap)} → slide ${num(2 * gap)}"

    // -------------------------------------------------------------------- what a hand may do
    var reach: (Int) -> ClosedFloatingPointRange<Double> = { if (crossed) -1e9..1e9 else -7.0..7.0 }
    /** Which loose ribbon lies under this point, or −1. */
    fun under(p: P, wide: Double): Int { val c = turnedBy(p, -turn); return loose.filter { it < count }.minByOrNull { off(c, it) }?.takeIf { off(c, it) < wide } ?: -1 }
    private fun off(c: P, i: Int) = if (crossed) abs(c cross P.polar(1.0, angs[i])) + (if (c.len < 1.0) 9 else 0) else abs(c.x - xs[i])
    /** Moves ribbon [i], and its friend when they are tied, by [by] steps or degrees, as far as it may go. */
    fun pull(i: Int, by: Double) { val ls = if (crossed) angs else xs; val r = reach(i); val go = (ls[i] + by).coerceIn(r) - ls[i]; if (tied) for (j in ls.indices) ls[j] += go else ls[i] = ls[i] + go }
    val step get() = if (crossed) 5.0 else 0.5
}

/** Two keys that go back and on along the row, drawn the way the row lies on the screen, left before right and up before down. */
@Composable internal fun AlongKeys(f: Floor16, what: String, on: Boolean = true, onStep: (Int) -> Unit) { val (a, b) = f.keys(); TwoKeys("$what back" to a, "$what on" to b, on, onStep) }
/** Two arrow keys, for −1 and for 1, always left before right and up before down, whichever of them is −1. */
@Composable internal fun TwoKeys(less: Pair<String, Icon>, more: Pair<String, Icon>, on: Boolean = true, onStep: (Int) -> Unit) { for ((k, d) in listOf(less to -1, more to 1).sortedBy { (k, _) -> k.second == Icon.RIGHT || k.second == Icon.DOWN }) Key(k.first, k.second, on) { onStep(d) } }
@Composable internal fun rememberIdle(still: Boolean): Pair<State<Float>, Modifier> { val awake = rememberAwake(); val t = rememberFrames(on = !still, awake = awake); return t to Modifier.wakes(awake) }
internal fun sway(t: Float, i: Int) = sin(t * 1.7f + i * 1.3f) * 7f

/** The floor and all that stands on it. [onWalk]: a finger leads Asha. [onChalk]: a finger sets the chalk. Else a finger pulls whatever ribbon is [Floor16.loose]. [ground]: chalk marks that lie under everyone. */
@Composable
internal fun BoxScope.FloorScene(f: Floor16, size: Size, step: String, says: String, still: Boolean, kind: Turf = Turf.COURT, wide: Double = 1.7, more: Any? = null, onWalk: ((P) -> Unit)? = null, onChalk: ((Double) -> Unit)? = null, onPulled: () -> Unit = {}, onLift: () -> Unit = {}, ground: DrawScope.(Plot) -> Unit = {}) {
    val set = rememberGeo(); val names = rememberNames(); val fig = remember { Figure16() }; val plot = remember(size) { middle(size, HALF_FLOOR, LONG_FLOOR) }; val (time, wake) = rememberIdle(still); val settle = remember { Run(still) }; var grab by remember { mutableStateOf(0.0 to 0.0) }
    rememberFrames(on = settle.on) { val k = settle.ease; settle.step(it); val i = f.held; if (i >= 0) f.pull(i, (grab.second - grab.first) * (settle.ease - k)) }
    Ground(kind, HALF_FLOOR, LONG_FLOOR, f.turn)
    fun drop() { val i = f.held; if (i < 0) return; val at = f.lines[i]; val to = (Math.rint(at / f.step) * f.step).coerceIn(f.reach(i)); grab = at to to; settle.go(0.16) { val j = f.held; if (j >= 0) { f.pull(j, to - f.lines[j]); f.held = -1; onLift() } } }
    Canvas(Modifier.fillMaxSize().then(wake).testTag("scene").semantics { contentDescription = says; shows(Seen(step, plot::at, f, more)) }.fingerFor(step, onDown = { o -> val p = plot.back(o)
        if (onWalk != null) { onWalk(turnedBy(p, -f.turn)); true } else if (onChalk != null) { onChalk(f.along(p)); true } else { settle.stop(); f.held = f.under(p, wide); f.held >= 0 } },
        onMove = { o, by -> val p = plot.back(o); if (onWalk != null) onWalk(turnedBy(p, -f.turn)) else if (onChalk != null) onChalk(f.along(p)) else if (f.held >= 0) { val q = plot.back(o - by); f.pull(f.held, if (f.crossed) short(turnedBy(p, -f.turn).dir - turnedBy(q, -f.turn).dir) else f.along(p) - f.along(q)); onPulled() } },
        onUp = { _, _ -> if (onWalk == null && onChalk == null) drop() })) {
        plot.ink.clear(); ground(plot); floor(f, plot, fig, set, names, if (still) 0f else time.value, size) }
}

private fun DrawScope.floor(f: Floor16, plot: Plot, fig: Figure16, set: GeoSetter, names: Names, t: Float, box: Size) { val ms = f.chain(); val n = f.count; val inset = 36.dp.toPx(); val chalky = Hue.chalk
    val grips = (0 until n).map { f.line(it).let { (a, u) -> plot.gripAt(a, u, box, inset) } }
    f.aim?.let { v -> val (a, u) = if (f.crossed) f.line(0.0, v) else f.line(v, 90.0); side(plot, a - u * 20.0, a + u * 20.0, Hue.gold.copy(alpha = 0.8f), 2.dp, dash = true) }
    for (i in 0 until n) { val (a, u) = f.line(i); val new = i == n - 1 && f.newest < 1f; if (new) { val k = f.newest; val g = grips[i]; side(plot, g, g - u * (24.0 * k), SILKS[i % 4].color, 9.dp) } else ribbon(plot, a, u, i, bright = f.held == i || f.tied && f.held >= 0) }
    if (f.tied) { val a = plot.at(grips[0]); val b = plot.at(grips[1]); val m = (a + b) / 2f + Offset(0f, 7.dp.toPx()); val p = Path().apply { moveTo(a.x, a.y); quadraticTo(m.x, m.y, b.x, b.y) }; drawPath(p, Hue.dark, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)); drawPath(p, if (f.glow) Color.White else Hue.gold, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)) }
    if (f.lean > 0.98f) { drawCircle(Hue.dark, 8.dp.toPx(), plot.at(P.O)); drawCircle(Color(0xFFE9B872), 6.dp.toPx(), plot.at(P.O)) }
    for (i in 0 until n) if (f.newest >= 1f || i < n - 1) grip(set, plot, grips[i], f.line(i).second, i, loose = i in f.loose, held = f.held == i, round = f.crossed)
    val tags = ArrayList<org.navgurukul.geometry.kit.geo.Tag>(); val ink = Hue.chalk
    if (f.marks && n >= 2) { if (f.crossed) { val g = short(2 * (f.angs[1] - f.angs[0])) / 2; val side = norm(f.angs[0] + f.turn); val a = if (f.chalk?.let { abs(short(it + f.turn - side - g / 2)) < 40 } == true) norm(side + 180) else side; // the corner across is the same size, and has no chalk in it
            arc(plot, Circle(P.O, 1.7), a, g, Hue.gold, 3.dp); tags += near("${num(abs(g))}°", P.polar(1.7, a + g / 2), a + g / 2, Hue.gold, 18f)
            val s = norm(f.dir + f.turn); arc(plot, Circle(P.O, 2.7), s, (2 * g).let { if (abs(it) < 0.5) 0.0 else it }, ink, 2.5.dp, dash = true); val e = s + 2 * g; tags += near("${num(2 * abs(g))}°", P.polar(2.7, s + g), s + g, ink, 18f); val back = if (g > 0) -5.0 else 5.0; arrow(plot, P.polar(2.7, e + back), P.polar(2.7, e), ink, 2.5.dp) }
        else { val far = turnedBy(P(0, 20), f.turn) * f.hand; val (a, b) = f.gapEnds(); arrow(plot, a, b, Hue.gold); arrow(plot, b, a, Hue.gold); tags += onSide("gap ${num(f.gap)}", a, b, far, Hue.gold, 17f)
            // Its words stand at its tail, beside the first dancer: farther on, the beads and the thread are in the way.
            val (c, d) = f.slideEnds(); arrow(plot, c, d, ink, dash = true); tags += onSide("slide ${num(abs(f.last - f.at.x))}", c, c + (d - c).unit * 0.2, -far, ink, 17f) } }
    f.chalk?.let { v -> val s = f.spot(v); val fr = f.chalkHand?.let { over -> handFrame(ms[0], over, s, if (f.crossed) short(v - f.dir) else 0.0, if (f.crossed) P(0, 1) else turnedBy(P(0, 1), f.turn)) }; // Once she stands there herself, with that hand, the chalk has done its work.
        if (f.shown > n && f.chalkHand == ms[n].over && (s far ms[n].frame().o) < 0.1) {} else if (fr != null) { fig.chalk(this, plot, fr); handTag(set, plot, fr, f.chalkHand!!) } else { drawCircle(chalky.copy(alpha = 0.25f), plot.px(0.95), plot.at(s)); drawCircle(chalky, plot.px(0.95), plot.at(s), style = Stroke(3.dp.toPx())); drawCircle(chalky, 3.dp.toPx(), plot.at(s)) } }
    if (f.pale && n >= 2) { val m = f.swapped(); if (!(m.same(ms[2]))) { fig.chalk(this, plot, m.frame()); handTag(set, plot, m.frame(), m.over); label(set, plot, m.frame().o, "2 then 1", below = plot.under(m.frame())) } }
    for (i in ms.indices) { if (i >= f.shown) break; val fr = ms[i].frame(); if (i == f.asked) { drawCircle(chalky.copy(alpha = 0.25f), plot.px(0.95), plot.at(fr.o)); drawCircle(chalky, plot.px(0.95), plot.at(fr.o), style = Stroke(3.dp.toPx())); geo(set, "?", plot.at(fr.o), display((22 / fontScale).sp, chalky)) }
        else if (i in f.hidden) fig.chalk(this, plot, fr, hand = false, front = false, color = chalky.copy(alpha = 0.6f), dash = true)
        else { fig.draw(this, plot, fr, Wear.row[i], sway = sway(t, i)); handTag(set, plot, fr, ms[i].over) }
        // Side by side, a name stands beside her, along the ribbons, where no ribbon and no neighbour can be. With arrows on the floor there is only room for her letter.
        if (plot.sees(fr.o, -0.4)) { if (f.lean > 0f) label(set, plot, fr.o, NAMES[i], below = plot.under(fr)) else if (f.marks) badge(set, Wear.row[i].letter, plot.at(fr.o), Wear.row[i].dark, Color.White, 8.dp.toPx()) else { val u = f.line(0).second.onScreen(); label(set, plot, fr.o, NAMES[i], to = if (fits(set, plot, fr.o, NAMES[i], -u)) -u else u) } } else edgeArrow(plot, fr.o, Wear.row[i], set); plot.ink.dot(plot.at(fr.o), plot.px(1.1)) }
    f.copy?.let { d -> val m = (ms[0] then Move.spin(P.O, d)).frame(); fig.draw(this, plot, m, Wear.asha, alpha = 0.72f); handTag(set, plot, m, false) }
    names(plot, names, tags, paper = Color(0xFFAE4726)) }
internal val NAMES = listOf("Asha", "Bina", "Chand", "Dev", "Esha")
/** How someone who holds her scarf in this hand would stand at [s]: only a picture of the hand, for the learner's chalk. */
private fun handFrame(first: Move, over: Boolean, s: P, turned: Double, axis: P): Frame { val m = first then Move.slide(-first.apply(P.O)) then Move.spin(P.O, turned) then (if (over) Move.flip(P.O, axis) else Move.STAY) then Move.slide(s); return m.frame() }
private fun DrawScope.nameSize() = (14 / fontScale.coerceAtLeast(1f) * fontScale.coerceIn(1f, 1.15f)).sp
/** Half of what a name card takes up in the direction [u]. */
internal fun DrawScope.nameReach(set: GeoSetter, text: String, u: Offset) = abs(u.x) * (set.set(text, display(nameSize(), Hue.chalk, FontWeight.Bold)).w / 2 + 6.dp.toPx()) + abs(u.y) * 9.5.dp.toPx()
/** A direction of the plane as one on the screen, one pixel long. */
internal fun P.onScreen() = unit.let { Offset(it.x.toFloat(), -it.y.toFloat()) }
/** Whether the scene has room for a name beside someone at [p], on the side [v]. */
internal fun DrawScope.fits(set: GeoSetter, plot: Plot, p: P, text: String, v: Offset, s: Double = 0.86): Boolean { val c = plot.at(p); val room = if (abs(v.x) < 1e-3f) return true else if (v.x > 0) (size.width - c.x) / v.x else c.x / -v.x; return room >= plot.px(s) + nameReach(set, text, v) * 2 + 8.dp.toPx() }
/** Her name, close to her on the screen, always upright: under or over her, or on the side [to]. */
internal fun DrawScope.label(set: GeoSetter, plot: Plot, p: P, text: String, color: Color = Hue.chalk, s: Double = 0.86, below: Boolean = true, paper: Color = Color.Black.copy(alpha = 0.30f), to: Offset? = null) { val c = plot.at(p); val r = 9.5.dp.toPx(); val b = set.set(text, display(nameSize(), color, FontWeight.Bold)); val v = to ?: Offset(0f, if (below) 1f else -1f); val q = c + v * (plot.px(s) * 1.05f + nameReach(set, text, v) + 1.dp.toPx()); val o = Offset(q.x.coerceIn(b.w / 2 + 8.dp.toPx(), size.width - b.w / 2 - 8.dp.toPx()), q.y)
    drawRoundRect(paper, o - Offset(b.w / 2 + 6.dp.toPx(), r), Size(b.w + 12.dp.toPx(), 2 * r), androidx.compose.ui.geometry.CornerRadius(r, r)); b.draw(this, o - Offset(b.w / 2, b.h / 2)) }
/** On the side away from her scarf, so that neither hides the other. */
internal fun Plot.under(f: Frame, s: Double = 0.86) = at(f.on(Figure16.HAND, s)).y < at(f.o).y + px(0.25)
