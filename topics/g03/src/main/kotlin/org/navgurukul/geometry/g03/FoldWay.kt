package org.navgurukul.geometry.g03

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// "A tool from any scrap". On a green cutting mat: fold a paper corner in two, fold another in three, then find out with the pieces how wide eight corners are.
// Whoever comes back meets a corner that is folded already, and says how wide its layers are before it opens.

private val MAT = Brush.verticalGradient(listOf(Color(0xFF2B6B55), Color(0xFF1B4A3B)))
private val FACE = Color(0xFFFFF4DC); private val BACK = Color(0xFFE9B96E)
/** The colour of each folded piece. */
internal fun piece(deg: Int) = when (deg) { 90 -> Color(0xFFFFF1C9); 45 -> Color(0xFFF7B955); else -> Color(0xFFF08A6B) }

private fun DrawScope.mat(v: View) { val g = 28 * v.u; var x = v.c.x % g; while (x < size.width) { drawLine(Color(0x1FFFFFFF), Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = v.c.y % g; while (y < size.height) { drawLine(Color(0x1FFFFFFF), Offset(0f, y), Offset(size.width, y), 1f); y += g } }
/** The torn outer edge of a scrap: how far it reaches at each angle of the unfolded paper. */
private fun torn(a: Double, r: Double) = r * (1 + 0.035 * sin(a * 0.21) + 0.022 * cos(a * 0.53 + 1))
/** A piece of the scrap between two angles. The angle a of the open paper lies in direction [at] + [way] · a. */
private fun DrawScope.scrap(v: View, pen: Pen, lo: Double, hi: Double, r: Double, color: Color, line: Color = Color(0x55713B00), at: Double, way: Double = 1.0) { if (hi - lo < 0.2) return
    val p = pen.path(listOf(v.c, v.u, lo, hi, r, at, way)) { moveTo(v.c.x, v.c.y); val n = ((hi - lo) / 2).toInt().coerceAtLeast(2); for (i in 0..n) { val a = lo + (hi - lo) * i / n; val o = v.at(at + way * a, torn(a, r)); lineTo(o.x, o.y) }; close() }; drawPath(p, color); drawPath(p, line, style = Stroke(1.2f * v.u)) }

@Composable
internal fun FoldWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val lean = remember { stage.pose().tilt * (if (stage.rng.nextBoolean()) 16 else -16) }
    val sheets = remember { listOf(listOf(45, 30, 90, 60), listOf(75, 120, 135, 105)).map { s -> s.shuffled(stage.rng).map { Corner(it, spin(it, stage), 62, 62) } } }
    val last = remember { val a = listOf(45, 90).random(stage.rng); val b = listOf(30, 60).random(stage.rng); if (stage.depth <= 1) ShareCorner(listOf(a, b)) else ShareCorner(listOf(a, b).shuffled(stage.rng), stage.rng.nextInt(2)) }
    val deep = stage.depth >= 2; val thick = remember { Layers.SIZES.random(stage.rng) }; val beats = if (deep) listOf("layers", "three", "wide", "ask") else listOf("two", "three", "narrow", "wide", "ask")
    key(at) { when (beats[at]) { "layers" -> Unfold(stage, Layers(thick, lean)) { at++ }; "two" -> Crease(1, lean) { at++ }; "three" -> Crease(2, -lean) { at++ }; "narrow", "wide" -> Measure(sheets[if (beats[at] == "narrow") 0 else 1], beats[at] == "narrow", if (deep) 4 else 8) { at++ }
        else -> AskOne(stage, last, "Keep this", ground = MAT, light = true) { stage.done(if (deep) Keepsake("Equal layers 'share' the 90° of a page corner. Pieces laid side by side 'add' up.", "90° ÷ $thick = ${90 / thick}°, 90° ÷ 3 = 30°", sum(last)) else Keepsake("A page corner is 90°. Fold it in half for 45°, or in three for 30°, and put pieces 'side by side' to add.", "90° ÷ 2 = 45°, 90° ÷ 3 = 30°", sum(last))) } } } }
private fun spin(t: Int, stage: Stage) = if (t > 100) 90 - t / 2.0 + stage.rng.nextInt(-25, 26) else norm(stage.rng.nextInt(360).toDouble())

/** The fold backwards: a page corner is folded already. How wide is it now? Then it opens, layer by layer, and the parts fill 90°. */
@Composable
private fun Unfold(stage: Stage, q: Layers, onNext: () -> Unit) { val n = q.n; val part = q.truth; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; val open = rememberGlide(0.0); val s = LocalSounds.current; val g = said; LaunchedEffect(Unit) { stage.asked() }
    val say = if (g == null) words(q, stage.depth) else if (g == part) "Yes: $n layers of $part° open to one page corner." else "Opened out, the $n layers fill 90°. So each one is '$part°' wide."
    Page(say, MAT, light = true, line = if (g != null) "90° ÷ $n = $part°" else null, pad = { if (g != null) Keys { Go("Fold one yourself", !open.busy, light = true, onClick = onNext) } else NumberPad(typed, { typed = it }, light = true) { a -> said = a; stage.answered(q, q.told(a), a == part, look = q.corner.look(), stage = q.need, turned = q.turned); open.to(1.0, 1500) { s.pop() } } }) {
        Scene(if (g == null) "A page corner, folded into $n equal layers" else "The page corner is open again. $n creased parts lie side by side.", fit = reach(q.from, 96.0, 216.0, 18f)) { v, pen -> mat(v); val turn = q.from; val whole = part * (1 + (n - 1) * open.v)
            if (g == null) { arm(v, turn + 90, 226.0, Color(0x66FFFFFF), 1.6f, dash = true); write(pen, "90°", v.at(turn + 84.0, 150.0), 15 * v.u, Hue.chalk.copy(alpha = 0.8f)) }
            // Shut, every layer shows a strip of itself at the rim, so that they can be counted. Open, they lie side by side.
            for (i in 0 until n) { val lo = min(i * part.toDouble(), whole - part); scrap(v, pen, i * part.toDouble(), (i + 1) * part.toDouble(), 208.0 - 7 * i * (1 - open.v), if (i % 2 == 0) FACE else BACK, Color(0xFF8F5A1E), turn + lo - i * part) }
            if (open.v >= 1) { for (i in 0 until n) write(pen, "$part°", v.at(turn + (i + 0.5) * part, 168.0), (if (n > 6) 12 else 15) * v.u, Hue.ink) }
            if (g != null && g != part && g <= 180) guessArm(v, pen, turn + g, 180.0, "you: $g°") } } }

/** Pull one edge of a paper corner over until it is folded into [folds] + 1 equal parts. Where the edge lies says where the crease is: half way. */
@Composable
private fun Crease(folds: Int, lean: Double, onNext: () -> Unit) { val goal = if (folds == 1) 0.0 else 30.0; val part = 90 / (folds + 1); val d = rememberGlide(90.0); val over = rememberGlide(0.0); var raw by remember { mutableDoubleStateOf(90.0) }; var done by remember { mutableStateOf(false) }; var near by remember { mutableStateOf(false) }; var real by remember { mutableStateOf(false) }; val buzz = rememberBuzz(); val s = LocalSounds.current; val (pulse, rest) = rememberPulse(!done)
    val floor = if (folds == 1) 0.0 else 8.0
    fun land() { if (done) return; done = true; near = false; buzz(); s.pop(); if (folds == 2) over.to(1.0, 700) }
    fun drop() { if (done) return; if (abs(raw - goal) <= 4.5) d.to(goal, 180) { land() } else near = true }
    fun by(x: Double) { if (done) return; near = false; raw = (raw + x).coerceIn(floor, 90.0); d.set(if (abs(raw - goal) < 1.6) goal else raw) }
    val say = when { real -> "Lay your folded paper on the glass. Does it fill this corner?"; done && folds == 1 -> "Half a page corner. You made a '45°' tool."; done -> "A third of a page corner. That is a '30°' tool."
        near && folds == 1 -> "The two edges do not meet yet."; near -> if (raw > goal) "The part underneath is still the 'widest'. Pull on." else "Now the part underneath is the 'narrowest'. Go back a little."
        folds == 1 -> "Any page corner is '90°'. Pull its top edge down until the edges meet."; else -> "Now fold a new scrap in 'three'. Pull until all three parts are equal." }
    Page(say, MAT, light = true, line = if (done) "90° ÷ ${folds + 1} = $part°" else "", pad = { Keys {
        if (real) { Go("It fits") { real = false; onNext() }; Slip("Nearly") { real = false; onNext() } }
        else { if (!done) { Step("−5", "Unfold by 5 degrees", raw < 90) { by((raw / 5 + 0.01).toInt() * 5 + 5 - raw) }; Step("+5", "Fold by 5 degrees", raw > floor) { by(ceil(raw / 5 - 0.01) * 5 - 5 - raw); if (abs(raw - goal) < 0.5) drop() } } else Slip("I have real paper") { real = true }; Go(if (folds == 1) "Fold another" else "Use the tools", done, light = true, onClick = onNext) } } }) {
        val turn = lean
        Scene(if (real) "A corner of $part degrees to check your paper with" else "A paper corner. Its top edge is ${d.v.roundToInt()} degrees above the lower one.", rest, fit = reach(lean, 96.0, 216.0, 18f), onDown = { v, at -> if (done || v.far(at) < 20) false else { d.hold(); raw = d.v; true } }, onMove = { v, at, by -> by(stepFrom(v.deg(at - by), v.deg(at))) }, onUp = { _, _, tap -> if (!tap) drop() },
            over = { v -> if (!done) QuietSpot("Fold the top edge all the way", v.at(turn + d.v, 190.0)) { d.to(goal, 900) { raw = goal; land() } } }) { v, pen -> mat(v); val r = 208.0; val e = d.v; val crease = (90 + e) / 2
            if (real) { slice(v, turn, part.toDouble(), 236.0, Color(0x33FFFFFF)); arm(v, turn, 240.0, Hue.chalk, 3f); arm(v, turn + part, 240.0, Hue.chalk, 3f); write(pen, "$part°", v.at(turn + part / 2.0, 120.0), 22 * v.u, Hue.chalk) }
            else { arm(v, turn + 90, 226.0, Color(0x66FFFFFF), 1.6f, dash = true); val k = over.v
                translate2(v, 3f) { scrap(it, pen, k * 30, crease, r, Color(0x33000000), Color.Transparent, turn) }
                // The sheet that stays, then the flap that lies over it with its back up.
                scrap(v, pen, if (k > 0) 30.0 else 0.0, crease, r, FACE, at = turn); scrap(v, pen, crease, 90.0, r, BACK, at = turn + 2 * crease, way = -1.0)
                if (folds == 2 && done) scrap(v, pen, 0.0, 30.0, r, if (k > 0.5) BACK else FACE, at = turn + 60 * k, way = 1 - 2 * k)
                if (e < 89) arm(v, turn + crease, r, Color(0xFF8F5A1E), 2.2f)
                if (folds == 2 && !done) { bow(v, turn, e, 78.0, Hue.you, 5f); bow(v, turn + e, (90 - e) / 2, 90.0, Hue.second, 5f) }
                if (done) { bow(v, turn + if (folds == 2) 30.0 else 0.0, part.toDouble(), 92.0, Hue.second, 2.4f); write(pen, "$part°", v.at(turn + (if (folds == 2) 30 else 0) + part / 2.0, 122.0), 20 * v.u, Hue.ink) } else { write(pen, "90°", v.at(turn + 96.0, 150.0), 15 * v.u, Hue.chalk.copy(alpha = 0.8f)); grip(v, turn + e, 190.0, Hue.you, pulse()) } } } } }
private inline fun DrawScope.translate2(v: View, by: Float, draw: DrawScope.(View) -> Unit) = draw(v.on(v.c + Offset(0f, by * v.u)))

/** Four corners with no number on them. Pieces laid side by side say how wide each is. */
@Composable
private fun Measure(cs: List<Corner>, first: Boolean, all: Int, onNext: () -> Unit) { val laid = remember { mutableStateMapOf<Int, List<Int>>() }; var hand by remember { mutableIntStateOf(0) }; var from by remember { mutableStateOf<Offset?>(null) }; var big by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var last by remember { mutableIntStateOf(-1) }; val s = LocalSounds.current; val buzz = rememberBuzz()
    fun got(i: Int) = laid[i].orEmpty().sum()
    val full = cs.indices.count { got(it) == cs[it].t }; val done = full == cs.size
    /** With no piece in hand, touching a half-filled corner picks that corner, so that it can be emptied. */
    fun put(i: Int) { val p = hand; if (got(i) == cs[i].t) return; if (p == 0) { if (got(i) > 0) { last = i; big = null }; return }; last = i; if (got(i) + p > cs[i].t) { big = i to p; s.thud() } else { big = null; laid[i] = laid[i].orEmpty() + p; buzz(); if (got(i) == cs[i].t) s.good() } }
    val b = big
    val say = when { done -> if (first) "All four are filled. The pieces told you every number." else "${if (all == 8) "Eight" else "Four"} corners, and no 'protractor' at all."; b != null -> if (got(b.first) == 0) "The ${b.second}° piece sticks out. That corner is 'narrower'." else if (cs[b.first].t - got(b.first) < 30) "No piece is that small. 'Empty it', and start with another one." else "Another ${b.second}° sticks out. Try a smaller piece, or empty it."
        last >= 0 && got(last) == cs[last].t -> "That corner is full: ${cs[last].t}°. ${4 - full} to go."; last >= 0 && cs[last].t - got(last) < 30 -> "That gap is smaller than any piece. 'Empty it', and start with another one."; last >= 0 -> "There is still a gap in that corner. Lay another piece beside it."; hand > 0 -> "Now tap a corner to lay it in."; first -> "Fill each corner 'exactly' with your pieces. Pull one in, or tap it first."; else -> "${if (all == 8) "These are wider." else "Four wide corners."} Lay pieces 'side by side' until each is full." }
    val sum = if (last >= 0 && got(last) > 0) laid[last]!!.joinToString(" + ") { "$it°" } + (if (laid[last]!!.size > 1) " = ${got(last)}°" else "") + (if (got(last) < cs[last].t) " …" else "") else ""
    fun View.spot(i: Int) = Offset(w * (if (i % 2 == 0) 0.27f else 0.73f), h * (if (i < 2) 0.2f else 0.56f))
    fun View.tray(i: Int) = Offset(w * (0.2f + 0.3f * i), h * 0.91f)
    val pieces = listOf(90, 45, 30)
    Page(say, MAT, light = true, line = sum, pad = { Keys { Slip("Empty it", on = last >= 0 && !done && got(last) in 1 until cs[last].t) { laid.remove(last); big = null; last = -1 }; Go(if (first) "Four more" else "Next", done, light = true, onClick = onNext) } }) {
        Scene("Four corners without numbers, and three folded pieces: 90, 45 and 30 degrees", tag = "mat", span = 342f, tall = 372f, onDown = { v, at -> val i = pieces.indices.firstOrNull { (at - v.tray(it)).getDistance() < 44 * v.u }; if (i != null) { hand = pieces[i]; big = null; from = at; true } else cs.indices.any { (at - v.spot(it)).getDistance() < 76 * v.u } },
            onMove = { _, at, _ -> if (from != null) from = at }, onUp = { v, at, tap -> val i = cs.indices.minBy { (at - v.spot(it)).getDistance() }; val on = (at - v.spot(i)).getDistance() < 80 * v.u; if (from != null && !tap) { if (on) put(i); hand = 0 } else if (from == null && on) put(i); from = null },
            over = { v -> pieces.forEachIndexed { i, p -> QuietSpot("The $p degree piece", v.tray(i)) { hand = p; big = null } }; cs.forEachIndexed { i, _ -> QuietSpot("Corner ${i + 1}" + if (got(i) > 0) ", filled ${got(i)} degrees" else "", v.spot(i)) { put(i) } } }) { v, pen -> mat(v)
            cs.forEachIndexed { i, c -> val o = v.on(v.spot(i)); val r = 58.0; var d = c.from; drawCircle(Color(0x22FFFFFF), 74 * v.u, o.c)
                for (p in laid[i].orEmpty()) { slice(o, d, p.toDouble(), r, piece(p)); arm(o, d + p, r, Color(0xFF8F5A1E), 1.4f); write(pen, "$p", o.at(d + p / 2.0, 41.0), 12.5f * v.u, Hue.ink); d += p }
                if (b != null && b.first == i) { slice(o, d, b.second.toDouble(), r, piece(b.second).copy(alpha = 0.55f)); slice(o, c.end, d + b.second - c.end, r + 5, Hue.over.copy(alpha = 0.75f)) }
                corner(o, c, Hue.chalk, 3.6f); if (got(i) == c.t) label(pen, "${c.t}°", o.at(c.from + c.t / 2.0 + 180, 30.0), 14 * v.u, Hue.ink, Color(0xFFFFF1C9)) }
            pieces.forEachIndexed { i, p -> val o = v.tray(i); val lift = hand == p && from == null; val w = v.on(o + Offset(-22 * v.u, (if (lift) 12 else 20) * v.u)); if (lift) drawCircle(Color(0x44FFFFFF), 40 * v.u, o); wedge(w, pen, p, if (hand == p && from != null) 0.35f else 1f) }
            val f = from; if (f != null && hand > 0) wedge(v.on(f + Offset(-24 * v.u, 0f)), pen, hand, 0.95f, 58.0) } } }
private fun DrawScope.wedge(v: View, pen: Pen, p: Int, alpha: Float, r: Double = 48.0) { slice(v.on(v.c + Offset(0f, 3 * v.u)), 0.0, p.toDouble(), r, Color(0x33000000)); slice(v, 0.0, p.toDouble(), r, piece(p).copy(alpha = alpha)); arm(v, 0.0, r, Color(0xFF8F5A1E), 1.4f); arm(v, p.toDouble(), r, Color(0xFF8F5A1E), 1.4f); val m = min(p / 2.0, 40.0); write(pen, "$p", v.at(m, r * 0.68), 13 * v.u, Hue.ink) }
