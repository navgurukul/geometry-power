package org.navgurukul.geometry.g03

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.roundToInt

// "It lost its zero". A carpenter's brass tool snapped; only the marks from 35 to 120 are left. Lay it down and read it with her, finish one with her, do one alone, and then one that is wider than the piece.
// Whoever comes back draws a corner with the piece first: the reading backwards.

private val BLUEPRINT = Brush.verticalGradient(listOf(Color(0xFF1F4E8C), Color(0xFF143663)))
internal const val PIECE_LO = 35; internal const val PIECE_HI = 120
private val LINE = Color(0xFFEAF3FF); private val ICE = Color(0xFF7FE3F0)

private fun DrawScope.grid(v: View) { val g = 22 * v.u; var x = v.c.x % g; while (x < size.width) { drawLine(Color(0x17FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = v.c.y % g; while (y < size.height) { drawLine(Color(0x17FFFFFF), Offset(0f, y), Offset(size.width, y), 1f); y += g } }
private fun DrawScope.brass(v: View, pen: Pen, turn: Double, alpha: Float = 1f) = tool(v, pen, turn, lo = PIECE_LO, hi = PIECE_HI, skin = Skin.BRASS, alpha = alpha)
private fun piece(q: GapRead) = reach(q.c.from, q.c.t.toDouble(), 150.0, 20f) + reach(q.tool.turn + 28, 100.0, RIM, 6f)
/** Room for the corner and for the piece while it still lies [away] from the point, so that all of it can be seen. */
private fun loose(q: GapRead, away: Offset) = reach(q.c.from, q.c.t.toDouble(), 156.0, 12f) + reach(q.tool.turn + LOOSE + PIECE_LO - 6, PIECE_HI - PIECE_LO + 12.0, RIM, 8f).moved(away)
/** How far the loose piece is turned from how it will lie. */
private const val LOOSE = 14
/** The number an arm crosses, held out past the rim. */
private fun DrawScope.crossing(v: View, pen: Pen, deg: Double, n: Int) = label(pen, "$n", v.keep(v.at(deg, 150.0)), 15 * v.u, Hue.first)

@Composable
internal fun SnapWay(stage: Stage) { val rng = stage.rng; val who = remember { listOf("Asha", "Noor", "Zoya", "Tara").random(rng) }; var at by remember { mutableIntStateOf(0) }
    fun one(fives: Boolean, least: Int = 20) = generateSequence { Make.span(rng, fives, PIECE_LO..75, PIECE_HI) }.first { it.t >= least }.let { s -> GapRead(Corner(s.t, 0.0, 156, 156).sat(stage.pose(), rng).copy(a = 156, b = 156), s) }
    val deep = stage.depth >= 3; val to = remember { Make.piece(rng).let { it.copy(c = it.c.sat(stage.pose(), rng).copy(a = 156, b = 150)) } }; val her = remember { one(true, 35) }; val yours = remember { one(true) }; val alone = remember { one(false) }; val wide = remember { rng.nextInt(20, 29) * 5 }; val big = remember { Corner(wide, 0.0, 156, 156).sat(stage.pose(), rng).copy(a = 156, b = 156) }
    key(at) { when (at) { 0 -> if (deep) DrawWithPiece(stage, who, to) { at = 2 } else Watch(who, her, "Do one with $who") { at++ }; 1 -> Finish(stage, who, yours) { at++ }; 2 -> Alone(stage, alone) { at++ }
        else -> Split(stage, big) { s, right -> stage.done(Keepsake("A tool does not need its zero. Read both arms, take away. If the corner is too wide, split it and 'add' the parts.", if (deep) takeAway(to.r1, to.r1 + to.truth) else takeAway(her.one.r1, her.one.r2), if (right) "You measured $wide° with a piece only 85° long: $s." else "A piece only 85° long can measure $wide°: $s.")) } } } }

/** The reading backwards: one arm lies at a mark, and the corner is still to be drawn. Where does the other arm go? */
@Composable
private fun DrawWithPiece(stage: Stage, who: String, q: PieceDraw, onNext: () -> Unit) { val t = q.truth; val r1 = q.r1; val aim = r1 + t; val turn = q.tool.turn; var mark by remember { mutableStateOf<Int?>(null) }; var said by remember { mutableStateOf<Int?>(null) }; val show = rememberGlide(0.0); val buzz = rememberBuzz(); val m = mark; val wide = abs((m ?: r1) - r1); val n = said; LaunchedEffect(Unit) { stage.asked() }
    fun to(x: Int) { val y = x.coerceIn(PIECE_LO, PIECE_HI); if (n == null && y != mark) { if (mark == null || y % 10 == 0) buzz(); mark = y } }
    val say = if (n == null) "$who's tool lost its 0. Pull the second arm out, to draw a corner of '$t°'." else if (n == t) "Yes: from mark $r1 to mark $aim there are $t°." else if (abs(n - t) <= q.within) "You drew $n°. That is as good as $t°." else if (q.slip(n) == Bug.END) "Your arm is at mark $m, but the first arm is at $r1. That is only $n°." else "You drew $n°. The first arm is at $r1, so $t° ends at mark $aim."
    Page(say, BLUEPRINT, light = true, line = if (n == null) "" else "$r1° + $t° = $aim°", pad = { Keys { if (n == null) { Step("−1", "Move the arm back by 1 mark", m != null && m > PIECE_LO) { to(m!! - 1) }; Step("+1", "Move the arm on by 1 mark", (m ?: r1) < PIECE_HI) { to((m ?: r1) + 1) }; Step("+10", "Move the arm on by 10 marks", (m ?: r1) < PIECE_HI) { to((m ?: r1) + 10) }; Go("Like this", wide >= 3, light = true) { said = wide; stage.answered(q, q.told(wide), abs(wide - t) <= q.within, look = q.c.look(), stage = q.need, turned = q.turned); show.to(1.0, 1000) } } else Go("Now read one", onClick = onNext) } }) {
        Scene("A broken tool with marks from $PIECE_LO to $PIECE_HI. The first arm crosses $r1." + (if (m != null) " The second arm crosses $m." else ""), tag = "draw", fit = reach(turn + PIECE_LO - 6, PIECE_HI - PIECE_LO + 12.0, 156.0, 16f), onDown = { v, at -> n == null && v.far(at) > 18 && run { to(norm(v.deg(at) - turn).let { if (it > 270) 0.0 else it }.roundToInt()); true } }, onMove = { v, at, _ -> if (v.far(at) > 18) to(norm(v.deg(at) - turn).let { if (it > 270) 0.0 else it }.roundToInt()) },
            over = { v -> if (n == null) QuietSpot("The second arm", v.at(if (m == null) q.c.from + 38 else turn + m, if (m == null) 34.0 else 120.0)) { to((m ?: r1) + 10) } }) { v, pen -> grid(v); brass(v, pen, turn)
            if (n != null) { fan(v, pen, q.c.from, t * show.v, r = 80.0, numbers = false); sight(v, q.c.end, 156.0, out = LINE) }
            sight(v, q.c.from, 156.0, out = LINE); if (m != null) { sight(v, turn + m, 150.0, on = if (n == null) Hue.ink else Hue.you, out = ICE); if (n == null || abs(m - aim) > 4) crossing(v, pen, turn + m, m) } else for (k in 0..2) drawCircle(Hue.ink.copy(alpha = 0.75f - 0.2f * k), 3 * v.u, v.at(q.c.from + 38, 22.0 + 12 * k))
            drawCircle(Hue.ink, 3.4f * v.u, v.c); crossing(v, pen, q.c.from, r1); if (n != null) crossing(v, pen, q.c.end, aim) } } }

/** Her way, with the learner's hands: pull the hole onto the point, touch each arm to read it, and the gap is what is left. */
@Composable
private fun Watch(who: String, q: GapRead, go: String, onNext: () -> Unit) { val s = q.one; val back = ray(q.c.from + q.c.t / 2.0 + 180) * 142f; var off by remember { mutableStateOf(back) }; var laid by remember { mutableStateOf(false) }; val lay = rememberGlide(0.0); val read = remember { mutableStateListOf<Int>() }; val gap = rememberGlide(0.0); val buzz = rememberBuzz(); val snd = LocalSounds.current; val (pulse, rest) = rememberPulse(!laid); val done = read.size == 2
    fun put() { if (laid) return; laid = true; buzz(); lay.to(1.0, 420) { snd.pop() } }
    fun look(i: Int) { if (!laid || lay.busy || i in read) return; read += i; buzz(); snd.note(420.0 + 120 * read.size, 110, 0.18f); if (read.size == 2) gap.to(1.0, 900) }
    val say = when { !laid -> "$who's tool snapped: only marks $PIECE_LO to $PIECE_HI are left. Pull its 'hole' onto the point."; read.isEmpty() -> "Touch each arm, to see which mark it 'crosses'."; !done -> "This arm crosses ${if (read[0] == 0) s.r1 else s.r2}. Now touch the 'other' arm."; else -> "$who takes one away from the other. The 'gap' is the corner: ${s.t}°." }
    Page(say, BLUEPRINT, light = true, line = when (read.size) { 0 -> ""; 1 -> "${if (read[0] == 0) s.r1 else s.r2}°"; else -> takeAway(s.r1, s.r2) }, pad = { Keys { if (!laid) Slip("Lay it on the point") { put() } else Go(go, done, light = true, onClick = onNext) } }) {
        fun View.hole() = c + off * ((1 - lay.v) * u)
        Scene("A broken brass tool. It has marks from $PIECE_LO to $PIECE_HI only." + if (laid) " Its hole is on the corner's point." else "", rest, tag = "watch", fit = if (laid) piece(q) else loose(q, back),
            onDown = { v, at -> laid || (at - v.hole()).getDistance() < (RIM + 8) * v.u && (apart(dirOf(at - v.hole()), q.c.from + q.c.t / 2.0) < 75 || (at - v.hole()).getDistance() < 34 * v.u) },
            onMove = { v, _, by -> if (!laid) { off += by / v.u; if (off.getDistance() < 13f) put() } },
            onUp = { v, at, tap -> if (tap && laid && v.far(at) in 24f..190f) { val x = apart(v.deg(at), q.c.from); val y = apart(v.deg(at), q.c.end); if (minOf(x, y) < 20) look(if (x <= y) 0 else 1) } },
            over = { v -> if (!laid) QuietSpot("The piece's hole", v.hole()) { put() } else { if (0 !in read) QuietSpot("The first arm", v.at(q.c.from, 146.0)) { look(0) }; if (1 !in read) QuietSpot("The second arm", v.at(q.c.end, 146.0)) { look(1) } } }) { v, pen -> grid(v); corner(v, q.c, LINE); val h = v.on(v.hole()); brass(h, pen, q.tool.turn + (1 - lay.v) * LOOSE)
            if (gap.v > 0) slice(v, q.c.from, s.t * gap.v, 80.0, Hue.slat); if (laid) arms(v, q.c, q.tool.turn)
            // Where the hole has to go, and what can be touched next.
            if (!laid) { drawCircle(Color(0xFFFFD25E), (13 + 4 * pulse()) * v.u, v.c, style = Stroke(3 * v.u)); drawCircle(Color(0xFFFFD25E), 11 * v.u, h.c, style = Stroke(3 * v.u)) }
            for ((i, d) in listOf(q.c.from, q.c.end).withIndex()) if (i in read) crossing(v, pen, d, if (i == 0) s.r1 else s.r2) else if (laid && !lay.busy) drawCircle(Color(0xFFFFD25E), 13 * v.u, v.at(d, 148.0), style = Stroke(3 * v.u))
            if (gap.v >= 1) label(pen, "${s.t}°", v.at(q.c.from + s.t / 2.0, 54.0), 16 * v.u, Hue.second) } } }
/** The arms of a corner on her drawing, over the piece: ink where they lie on brass, chalk where they lie on the paper. */
private fun DrawScope.arms(v: View, c: Corner, turn: Double) { fun one(d: Double) { if (norm(d - turn) in PIECE_LO - 4.0..PIECE_HI + 4.0) sight(v, d, 156.0, out = LINE) else arm(v, d, 156.0, LINE) }
    one(c.from); one(c.end); drawCircle(Hue.ink, 3.4f * v.u, v.c) }

/** Finish: she has read both arms, the learner takes away. */
@Composable
private fun Finish(stage: Stage, who: String, q: GapRead, onNext: () -> Unit) { var typed by remember { mutableStateOf("") }; var n by remember { mutableStateOf<Int?>(null) }; val show = rememberGlide(0.0); val g = n; LaunchedEffect(Unit) { stage.asked() }
    Page(if (g != null) after(q, g, g == q.truth) else "$who has read both arms: ${q.one.r1} and ${q.one.r2}. How wide is the corner?", BLUEPRINT, light = true, line = if (g != null) sum(q) else null, pad = { if (g != null) Keys { Go("Now one alone", onClick = onNext) } else NumberPad(typed, { typed = it }, light = true) { n = it; stage.answered(q, q.told(it), it == q.truth, hints = 1, look = q.c.look(), stage = 3, turned = q.turned); show.to(1.0, 1000) } }) { Scene("The broken tool on a corner. The arms cross ${q.one.r1} and ${q.one.r2}.", fit = piece(q).let { f -> if (g == null) f else f.and(q.c.from + g, 150.0, 26f) }) { v, pen -> grid(v); shown(v, pen, q, show.v, g); crossing(v, pen, q.c.from, q.one.r1); crossing(v, pen, q.c.end, q.one.r2) } } }
private fun DrawScope.shown(v: View, pen: Pen, q: GapRead, k: Double, said: Int?, turn: Double = q.tool.turn) { corner(v, q.c, LINE); brass(v, pen, turn); if (said != null) fan(v, pen, q.c.from, q.truth * k, r = 80.0, numbers = false); arms(v, q.c, turn); if (said != null && abs(said - q.truth) > 1) guessArm(v, pen, q.c.from + said, 138.0, "you: $said°", ICE) }

/** Alone: turn the piece until both arms cross its marks, and read. */
@Composable
private fun Alone(stage: Stage, q: GapRead, onNext: () -> Unit) { val lo = PIECE_LO; val hi = PIECE_HI - q.truth; val r1 = rememberGlide(if (q.one.r1 - lo > hi - q.one.r1) hi + 16.0 else lo - 18.0); var raw by remember { mutableDoubleStateOf(r1.v) }; var typed by remember { mutableStateOf("") }; var n by remember { mutableStateOf<Int?>(null) }; val show = rememberGlide(0.0); val g = n; var laid by remember { mutableStateOf(false) }; val now = r1.v.roundToInt(); val on = r1.v >= lo - 0.4 && r1.v <= hi + 0.4; val buzz = rememberBuzz(); LaunchedEffect(Unit) { stage.asked() }
    // Once it has been let go with both arms on it, it is laid: the keys to write on come up only then, never under a moving finger, and it can still be turned as far as both arms stay on it.
    val real = remember(now) { GapRead(q.c, Span3(now, now + q.truth)) }; fun turn(x: Double) { val was = raw; raw = if (laid) x.coerceIn(lo.toDouble(), hi.toDouble()) else x.coerceIn(lo - 24.0, hi + 24.0); r1.set(raw); if (raw >= lo && raw <= hi && (was < lo || was > hi)) buzz() }
    /** Let go close to where both arms are on it, it settles there; some corners leave no more than a degree to spare. */
    fun rest() { val near = raw.coerceIn(lo.toDouble(), hi.toDouble()); if (abs(raw - near) <= 4) { raw = near.roundToInt().toDouble(); laid = true } else raw = raw.roundToInt().toDouble(); r1.to(raw, 120) }
    val say = if (g != null) after(real, g, abs(g - q.truth) <= real.within) else if (!on) "Turn the piece until 'both' arms cross its marks." else "Both arms cross it now. How wide is the corner?"
    Page(say, BLUEPRINT, light = true, line = if (g != null) sum(real) else null, pad = { if (g != null) Keys { Go("One more", onClick = onNext) } else if (laid) NumberPad(typed, { typed = it }, light = true) { r1.set(now.toDouble()); n = it; stage.answered(real, real.told(it), abs(it - q.truth) <= real.within, look = q.c.look(), stage = 3, turned = q.turned); show.to(1.0, 1000) } }) {
        Scene("The broken tool on a corner. " + if (on) "The arms cross $now and ${now + q.truth}." else "One arm is not on the piece yet.", tag = "piece", fit = reach(q.c.from - 60, q.c.t + 120.0, 146.0).let { f -> if (g == null) f else f.and(q.c.from + g, 150.0, 26f) }, onDown = { v, at -> g == null && v.far(at) in 20f..170f && run { r1.hold(); raw = r1.v; true } }, onMove = { v, at, by -> turn(raw - stepFrom(v.deg(at - by), v.deg(at))) }, onUp = { _, _, tap -> if (!tap) rest() },
            over = { if (g == null) { Box(Modifier.align(Alignment.TopStart).padding(start = SIDE)) { TurnKey(1, "Turn the piece anticlockwise") { turn(r1.v.roundToInt() - 3.0); rest() } }; Box(Modifier.align(Alignment.TopEnd).padding(end = SIDE)) { TurnKey(-1, "Turn the piece clockwise") { turn(r1.v.roundToInt() + 3.0); rest() } } } }) { v, pen -> grid(v); shown(v, pen, real, show.v, g, q.c.from - r1.v); if (g == null && !on) { val d = if (r1.v < lo) q.c.from else q.c.end; drawCircle(Color(0xFFFFD25E), 13 * v.u, v.at(d, 126.0), style = Stroke(3 * v.u)) } } } }

/** Wider than the piece: draw a chalk line to split it, read each part, add. */
@Composable
private fun Split(stage: Stage, c: Corner, onNext: (String, Boolean) -> Unit) { var cut by remember { mutableStateOf<Int?>(null) }; var beat by remember { mutableIntStateOf(0) }; val part = rememberGlide(0.0); var typed by remember { mutableStateOf("") }; var n by remember { mutableStateOf<Int?>(null) }; val show = rememberGlide(0.0); val g = n; val t = c.t; val longest = PIECE_HI - PIECE_LO; val fits = cut?.let { it in 20..longest && t - it in 20..longest } == true
    val q = remember(cut, beat > 0) { val x = (cut ?: (t / 2)).coerceIn(20, t - 20); fun lay(w: Int) = ((PIECE_LO + PIECE_HI - w) / 2).coerceAtLeast(PIECE_LO).let { Span3(it, it + w) }
    GapRead(c, lay(x), lay(t - x), written = true) }
    val say = when { g != null -> after(q, g, g == t); beat == 2 -> "Second part: from ${q.second!!.r1} to ${q.second!!.r2}. How wide is the 'whole' corner?"; beat == 1 -> "First part: from ${q.one.r1} to ${q.one.r2}. Now move the piece on."; cut == null -> "This corner is wider than the piece. Draw a chalk line to 'split' it."; !fits -> "One part is still wider than the piece. Move the chalk line."; else -> "Both parts fit under the piece now." }
    LaunchedEffect(beat) { if (beat == 2) { stage.asked(); part.to(1.0, 700) } }
    Page(say, BLUEPRINT, light = true, line = if (g != null) sum(q) else if (beat == 2) null else "", pad = { when { g != null -> Keys { Go("Keep this") { onNext(sum(q), g == t) } }; beat == 2 -> NumberPad(typed, { typed = it }, light = true) { n = it; stage.answered(q, q.told(it), it == t, look = c.look(), stage = 3, turned = q.turned); show.to(1.0, 1000) }
        beat == 1 -> Keys { Go("Move it on") { beat = 2 } }; else -> Keys { Step("−5", "Move the chalk line by 5 degrees clockwise", cut != null) { cut = (cut!! - 5).coerceAtLeast(20) }; Step("+5", "Move the chalk line by 5 degrees anticlockwise", cut != null) { cut = (cut!! + 5).coerceAtMost(t - 20) }; Go("Lay it down", fits, light = true) { beat = 1 } } } }) {
        Scene("A corner that is wider than the broken piece", tag = "split", fit = reach(c.from - 14, t + 28.0, 156.0).let { f -> if (g == null) f else f.and(c.from + g, 150.0, 26f) }, onDown = { v, at -> beat == 0 && v.far(at) > 20 && (stepFrom(c.from, v.deg(at)).let { if (it < 0) it + 360 else it }).let { d -> if (d < t) { cut = d.roundToInt().coerceIn(20, t - 20); true } else false } }, onMove = { v, at, _ -> val d = stepFrom(c.from, v.deg(at)).let { if (it < 0) it + 360 else it }; if (v.far(at) > 20 && d < t) cut = d.roundToInt().coerceIn(20, t - 20) },
            over = { v -> if (beat == 0 && cut == null) QuietSpot("Split the corner here", v.at(c.from + t / 2.0, 90.0), 56.dp) { cut = t / 2 } }) { v, pen -> grid(v); val x = cut
            corner(v, c, LINE); if (beat == 0) { slice(v, c.from, t.toDouble(), 60.0, Color(0x22FFFFFF)); if (x == null) { arm(v, c.from + t / 2.0, 120.0, Color(0x99FFE9A8), 2.4f, dash = true, from = 22.0) } else { for ((a, w) in listOf(c.from to x, c.from + x to t - x)) if (w > longest) slice(v, a, w.toDouble(), 60.0, Hue.over.copy(alpha = 0.5f)); arm(v, c.from + x, 150.0, Color(0xFFFFE9A8), 4f, dash = true) } }
            if (beat >= 1) { arm(v, c.from + q.one.t, 156.0, Color(0xFFFFE9A8), 3.4f, dash = true); val a = q.tool.turn; val b = q.tool2!!.turn; val k = part.v; val turn = a + (stepFrom(a, b).let { if (it < 0) it + 360 else it }) * k; brass(v, pen, turn); if (g != null) fan(v, pen, c.from, t * show.v, r = 80.0, numbers = false); arms(v, c, turn); sight(v, c.from + q.one.t, 156.0, on = Color(0xFF8A5A10), out = Color(0xFFFFE9A8), w = 3f)
                if (k <= 0) { crossing(v, pen, c.from, q.one.r1); crossing(v, pen, c.from + q.one.t, q.one.r2) } else if (k >= 1) { crossing(v, pen, c.from + q.one.t, q.second!!.r1); crossing(v, pen, c.end, q.second!!.r2); label(pen, "${q.one.r1} to ${q.one.r2}", v.keep(v.at(c.from + q.one.t / 2.0, 104.0), 34f), 14 * v.u, Hue.second) } }
            if (g != null && abs(g - t) > 1) guessArm(v, pen, c.from + g, 138.0, "you: $g°", ICE) } } }
