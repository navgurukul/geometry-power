package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Reports one answer, with how deep the question went and how the figure sat. */
internal fun Stage.tell(p: Ask2, given: String, look: Look? = null, hints: Int = 0, turned: Double? = null, correct: Boolean = given == p.answer, guess: Double = p.guess) = answered(p, given, correct, hints, guess, null, look, p.need, turned)

internal const val NEAR = 48f
internal const val EDGE = 120f

/** A merry-go-round from above. Its pole is at [c], [u] is pixels for one dp of the design, and its deck has turned to [deg]. */
internal fun DrawScope.deck(c: Offset, u: Float, deg: Double, alpha: Float = 1f) { if (alpha <= 0.01f) return
    fun Color.a() = copy(alpha = this.alpha * alpha)
    drawCircle(Color(0x55000000).a(), 146 * u, c + Offset(0f, 5 * u)); drawCircle(Color(0xFF14606B).a(), 140 * u, c)
    for (i in 0 until 12 step 2) drawArc(Color(0xFF1B717C).a(), (-deg - i * 30).toFloat(), -30f, true, c - Offset(140 * u, 140 * u), Size(280 * u, 280 * u))
    drawCircle(Color(0xFF0F4E57).a(), 84 * u, c, style = Stroke(1.5f * u))
    drawCircle(Hue.rim.a(), 137 * u, c, style = Stroke(8 * u))
    for (i in 0 until 24) drawCircle((if (i % 2 == 0) Hue.bulb else Color(0xFFFFF4D6)).a(), 2.1f * u, c + ray(deg + 7.5 + i * 15) * (137 * u)) }
internal fun DrawScope.pole(c: Offset, u: Float, deg: Double, alpha: Float = 1f) { if (alpha <= 0.01f) return
    drawCircle(Hue.rim.copy(alpha = alpha), 11 * u, c); for (i in 0 until 8 step 2) drawArc(Hue.bulb.copy(alpha = alpha), (-deg - i * 45).toFloat(), -45f, true, c - Offset(11 * u, 11 * u), Size(22 * u, 22 * u)); drawCircle(Color.White.copy(alpha = alpha), 3 * u, c) }

/** Trees, tents and lamps standing round the ring, so that two riders can be seen to face the same thing. */
private fun DrawScope.fair(c: Offset, u: Float, from: Double, alpha: Float) { if (alpha <= 0.01f) return
    for (i in 0 until 12) { val at = c + ray(from + 15 + i * 30) * (156 * u); val r = 8 * u
        when (i % 3) {
            0 -> { drawCircle(Color(0xFF2E7D4F).copy(alpha = alpha), r, at); drawCircle(Color(0xFF4CA36B).copy(alpha = alpha), r * 0.62f, at + Offset(-r * 0.2f, -r * 0.2f)); drawCircle(Color(0xFF7CC68F).copy(alpha = alpha), r * 0.25f, at + Offset(-r * 0.35f, -r * 0.35f)) }
            1 -> for (k in 0 until 8) drawArc((if (k % 2 == 0) Hue.rani else Hue.chalk).copy(alpha = alpha), k * 45f, 45f, true, at - Offset(r, r), Size(r * 2, r * 2))
            else -> { drawCircle(Hue.bulb.copy(alpha = 0.18f * alpha), r * 1.35f, at); drawCircle(Hue.bulb.copy(alpha = alpha), r * 0.42f, at) } } } }

private val PEEL = Path()
/** A path of [len] pixels that bends [deg] degrees along its way, going from curled round the pole ([flat] 0) to lying straight at [rest] ([flat] 1), [small] times as long. */
internal fun peeled(pole: Offset, r: Float, from: Double, deg: Double, rest: Offset, small: Float, flat: Float): Path {
    val len = (r * abs(deg) * PI / 180).toFloat() * mix(1f, small, flat); val way = if (deg < 0) -1 else 1
    val start = mix(pole + ray(from) * r, rest, flat); val h0 = from + 90 * way; val h1 = h0 + stepFrom(norm(h0), 0.0); val head = h0 + (h1 - h0) * flat; val bend = deg * (1 - flat)
    val p = PEEL; p.rewind(); p.moveTo(start.x, start.y); var at = start; val n = 48; for (i in 0 until n) { at += ray(head + bend * (i + 0.5) / n) * (len / n); p.lineTo(at.x, at.y) }; return p }

private enum class Beat { GUESS, TURN, SAME, SLIDE, TWIST, LAP, GAPS, TRACK, PICK, LAY, FITS }

/**
 * The heart of the topic: two children on one merry-go-round. One goes further; both turn the same. Someone who comes back meets it the other way about: two rides whose paths
 * came out equally long, and the two turns are not the same.
 */
@Composable
internal fun TwoRiders(stage: Stage) {
    val still = stage.still; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current
    val (near, far) = remember { World.NAMES.shuffled(stage.rng).take(2).let { it[0] to it[1] } }
    val from = remember { listOf(-60.0, -35.0, 20.0, 40.0, 70.0, 110.0, 200.0).random(stage.rng) }
    val deep = stage.depth >= 2
    var beat by remember { mutableStateOf(Beat.GUESS) }; var guess by remember { mutableStateOf("") }
    val spin = rememberSpin(0.0, still); val peel = rememberGlide(still); val out = rememberGlide(still); val ghost = rememberGlide(still); val side = rememberGlide(still); val dots = rememberGlide(still)
    // The turn that the two lines keep at the end: the learner's own first turn, or one of the merry-go-round's when it began with equal paths.
    var seat by remember { mutableFloatStateOf(EDGE) }; var kept by remember { mutableStateOf(if (deep) listOf(60.0, 75.0, 105.0, 120.0).random(stage.rng) * (if (stage.rng.nextBoolean()) 1 else -1) else 0.0) }; var moved by remember { mutableStateOf(false) }; var sliding by remember { mutableStateOf(false) }
    val met = remember { mutableStateSetOf<Name>() }; var last by remember { mutableIntStateOf(0) }

    // The two corners that slide in at the end. One made the same turn with short lines; the other has the same long lines and another turn.
    val pair = remember(kept) { val t = abs(kept).roundToInt().let { if (it in 30..120 && it != 90) it else 60 }; val g = maxOf(30.0, stage.gap(Sense.ANGLE, t.toDouble())).let { (it / 15 + 0.999).toInt() * 15 }.coerceAtMost(60)
        val other = if (t - g >= 25) t - g else t + g; val way = if (kept < 0) -1 else 1; val a = Corner(t, 92, 26, from, way)
        // Turned by whole steps of 15°, so the two buttons can make either fit as well. No line of it fits before it is turned.
        fun lean(k: Corner) = k.copy(s = from + 15 * listOf(3, 4, 5, 7, 17, 19, 20).filter { abs(stepFrom(norm(15.0 * it + way * k.t), norm(way * t.toDouble()))) > 8 }.random(stage.rng))
        val b = lean(Corner(t, 38, 14, way = way)); val c = lean(Corner(other, 92, 30, way = way)); val flip = stage.rng.nextBoolean(); Triple(a, if (flip) c else b, if (flip) b else c) }
    val (big, one, two) = pair; val puzzle = remember(pair) { SameTurn(big, listOf(one, two)) }
    var pick by remember { mutableIntStateOf(0) }; var place by remember { mutableStateOf<Offset?>(null) }; var pinned by remember { mutableStateOf(false) }; val lean = rememberSpin(0.0, still, pair); var off by remember { mutableStateOf(false) }; var none by remember { mutableStateOf(false) }; var holding by remember { mutableStateOf(false) }

    val name by remember { derivedStateOf { nameOf((spin.at * 2).roundToInt() / 2.0) } }
    val goal = EqualPaths.near(EDGE.toDouble(), NEAR.toDouble())
    val reached by remember { derivedStateOf { abs(abs(spin.at) - goal) < 4 && !spin.busy && !holding } }
    // Someone further on turns first and sees the path only on letting go, so the length has to be judged.
    val blind by remember { derivedStateOf { beat == Beat.TWIST && deep && (holding || spin.busy) } }

    fun hear(before: Double) { for (q in 1..4) if (abs(before) < q * 90 && abs(spin.at) >= q * 90) { buzz(); sounds.note(listOf(392.0, 440.0, 523.3, 659.3)[q - 1]) }
        if (beat == Beat.LAP) { val t = abs(spin.at); if (t >= 89) met += Name.RIGHT; if (t >= 179) met += Name.STRAIGHT; if (t >= 200) met += Name.REFLEX; if (t >= 359) met += Name.FULL }
    }
    /** In the last lap a name counts only where the line comes to rest. */
    fun rested() { if (beat == Beat.GAPS) nameOf(spin.at)?.let { if (it == Name.ACUTE || it == Name.OBTUSE) { if (met.add(it)) sounds.pop() } }
        if (beat == Beat.TURN && abs(spin.at) >= 44) { kept = spin.at; beat = Beat.SAME; sounds.pop(); peel.run(1300) } }
    val most = when (beat) { Beat.TURN, Beat.TWIST, Beat.LAP, Beat.GAPS -> 360.0; else -> 0.0 }
    val turning = beat == Beat.TURN || beat == Beat.TWIST || beat == Beat.LAP || beat == Beat.GAPS
    fun nudge(d: Double) { val was = spin.at; spin.set((((was + d) / 15).roundToInt() * 15.0).coerceIn(-most, most)); if (spin.at != 0.0) last = if (spin.at < 0) -1 else 1; hear(was); if (beat == Beat.GAPS || beat == Beat.TURN && abs(spin.at) >= 90) rested() }
    fun go(b: Beat) { beat = b; moved = false; holding = false; when (b) { Beat.SLIDE -> ghost.run(500); Beat.TWIST -> { seat = EDGE; spin.walk(0.0) }; Beat.LAP -> { met.clear(); spin.walk(0.0) }; Beat.GAPS -> spin.walk(0.0); Beat.TRACK -> { spin.walk(big.way * big.t.toDouble()) { out.run(1100) } }; Beat.PICK -> { side.run(700); stage.asked() } else -> Unit } }

    /** How far [k], lying on A, must still turn until one of its lines lies on a line of A. */
    fun short(k: Corner) = listOf(stepFrom(norm(k.s + lean.at), norm(big.s)), stepFrom(norm(k.end + lean.at), norm(big.end))).minBy { abs(it) }

    val say = when (beat) {
        Beat.GUESS -> if (deep) "One ride each, and both paths are equally long. Who 'turned' more?" else "$far is at the edge, $near is near the pole. Who will 'turn' more?"
        Beat.TURN -> "Turn the merry-go-round with your finger."
        Beat.SAME -> if (guess == Riders.SAME) "Yes, as you said: the 'same turn'. $far's path is only longer." else "$far's path is longer. But both face the same way: the 'same turn'."
        Beat.SLIDE -> if (!moved) "Slide $far along the line. What changes?" else "The path changed. The turn at the pole did 'not'."
        Beat.TWIST -> if (reached && deep) (if (guess == near) "Yes, $near turned more. Near the pole a path needs more 'turn'." else "The paths are equal. But $near needed much more 'turn'.") else if (reached) "Now both paths are as long. But $near needed much more 'turn'."
            else if (deep) "$far made a 'quarter' turn. Turn $near until the paths are equal." else "Make $near's path as long as the dotted one."
        Beat.LAP -> if (Name.FULL in met) "Back at the start: one 'full turn'." else "Each turn has a name. Go slowly, all the way round."
        Beat.GAPS -> if (met.size == 6) "Now every turn has a name." else if (Name.ACUTE !in met) "Stop somewhere before the 'right angle'." else "Now stop between 'right' and 'straight'."
        Beat.TRACK -> "The children go home. The two lines stay: the turn left a 'corner'."
        Beat.PICK -> "Which one made the same turn as A?"
        Beat.LAY -> if (!pinned) "Lay ${letter(pick + 1)} over A and see." else if (off) "One line fits, the other does not. This is 'another' turn." else if (none) "No line fits yet. Turn ${letter(pick + 1)} until one lies on a line of A." else "Now turn ${letter(pick + 1)} until a line fits."
        Beat.FITS -> "Long lines or short, the turn is the same. That turn is the 'angle'." }
    val more = when (beat) { Beat.TURN -> if (abs(spin.at) in 14.0..88.0 && !holding && !spin.busy) "Go on, a little further." else "The white line stays on the ground."
        Beat.TWIST -> if (reached) null else if (abs(spin.at) < 1) (if (deep) "Will that be more than half a turn?" else null) else if (holding || spin.busy) (if (deep) "You see the path when you let go." else null) else if (abs(spin.at) < goal) "It is still too short." else "Now it is too long."; else -> null }

    Place(say, Hue.duskSky, light = true, more = more, lines = 3, pad = {
        when (beat) {
            Beat.GUESS -> Bar { for (g in listOf(near, far, Riders.SAME)) Slip(if (g == Riders.SAME) "The same" else g) { guess = g; stage.tell(if (deep) EqualPaths(near, far) else Riders(near, far), g); go(if (deep) Beat.TWIST else Beat.TURN) } }
            Beat.LAY -> Bar { TurnButton(true, pinned && !off, true) { none = false; lean.set(((lean.at / 15).roundToInt() + 1) * 15.0) }; if (off) Go("Try the other", light = true) { pick = 1 - pick; place = null; pinned = false; off = false; none = false; lean.set(0.0) } else Go("It fits", pinned && lean.at != 0.0, true) { val c = if (pick == 0) one else two; val d = short(c); if (abs(d) < 6) { lean.to(lean.at + d); if (c.t == big.t) { beat = Beat.FITS; sounds.good(); dots.run(900) } else off = true } else { none = true; sounds.thud() } }; TurnButton(false, pinned && !off, true) { none = false; lean.set(((lean.at / 15).roundToInt() - 1) * 15.0) } }
            Beat.PICK -> Bar { for (i in 0..1) Slip(letter(i + 1)) { pick = i; stage.tell(puzzle, letter(i), look = big.look(), turned = apart(big.s, (if (i == 0) one else two).s)); go(Beat.LAY) } }
            Beat.FITS -> Go("Keep this", light = true) { stage.done(Keepsake("An 'angle' is an amount of turn, from one line to another. Long lines or short: same turn, same angle.", "∠A = ∠${letter(pick + 1)}", if (deep) "$near near the pole turned more than $far at the edge, for a path just as long." else "$near near the pole and $far at the edge turned the same.")) }
            else -> { val ok = when (beat) { Beat.SAME -> !peel.busy; Beat.SLIDE -> moved; Beat.TWIST -> reached; Beat.LAP -> Name.FULL in met; Beat.GAPS -> met.size == 6; Beat.TRACK -> out.at > 0.98f; else -> false }
                Bar { if (turning) TurnButton(true, light = true) { nudge(15.0) }
                    Go(if (beat == Beat.LAP) "Once more" else "Next", ok, true) { go(Beat.entries[beat.ordinal + 1]) }
                    if (turning) TurnButton(false, light = true) { nudge(-15.0) } } } }
    }) { w, h ->
        val u = with(dens) { min((w - 8.dp).toPx() / 336f, (h - 74.dp).toPx() / 330f) }; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }
        val c = Offset(W / 2, 166 * u + (H - 330 * u - with(dens) { 70.dp.toPx() }).coerceAtLeast(0f) * 0.45f); val row = c.y + 164 * u; val left = with(dens) { 74.dp.toPx() }
        val home = big.centred(Offset(W / 2, H * 0.27f), u); val spots = listOf(one, two).mapIndexed { i, k -> k.centred(Offset(W * (if (i == 0) 0.26f else 0.74f), H * 0.74f), u) }
        val small = min(0.4f, (W - left - 16) / (EDGE * u * (abs(if (beat <= Beat.SLIDE && !deep) kept else 0.0).coerceAtLeast(1.0) * PI / 180).toFloat()))
        val said = when { beat == Beat.TWIST -> "A merry-go-round from above. $near is near the pole. Under it lie $far's path and $near's path."; beat <= Beat.TWIST -> "A merry-go-round from above. $near is near the pole, $far is at the edge.${if (deep) " Under it lie their two paths, equally long." else ""}"; beat <= Beat.GAPS -> "The merry-go-round. ${name?.let { "This turn is ${it.one}." } ?: "No turn yet."}"; else -> "Corner A and two more corners." }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = said }) {
            val gone = out.at; val t = spin.at; val dir = from + t; val live = beat <= Beat.TRACK && gone < 1f || beat <= Beat.GAPS; val names = if (beat == Beat.LAP || beat == Beat.GAPS) 1f else 0f
            if (live) { fair(c, u, from, (1 - names) * (1 - gone)); deck(c, u, dir, 1 - gone) }
            if (beat <= Beat.TRACK) { val open = big
                val pc = if (gone > 0) mix(c, home, gone) else c; val rr = mix(140f, 92f, gone) * u
                wedge(pc, 140 * u, from, t, Hue.turn.copy(alpha = 0.16f * (1 - gone))); wedge(pc, mix(29f, open.r.toFloat(), gone) * u, from, t, Hue.turn.copy(alpha = 0.55f))
                // Trails: what each child has travelled.
                val trail = (1 - gone) * (1 - names); if (trail > 0 && beat != Beat.GUESS) { val w4 = 3.5f * u
                    fun path(r: Float, col: Color, al: Float) = drawArc(col.copy(alpha = al * trail), -from.toFloat(), -t.toFloat(), false, c - Offset(r, r) * u, Size(2 * r * u, 2 * r * u), style = Stroke(w4, cap = StrokeCap.Round))
                    if (beat != Beat.SLIDE) path(NEAR, PINK, 0.9f); if (beat != Beat.TWIST) path(seat, SKY, 0.9f) }
                drawLine(Hue.chalk, pc, pc + ray(from) * mix(158f, 92f, gone) * u, 2.5.dp.toPx(), StrokeCap.Round); drawCircle(Hue.chalk, 4.dp.toPx(), pc + ray(from) * mix(158f, 92f, gone) * u)
                drawLine(ON_DARK.end, pc, pc + ray(dir) * rr, 5.dp.toPx(), StrokeCap.Round)
                if (abs(abs(t) - 90) < 0.6 && names > 0) squareMark(pc, from, if (t < 0) -1 else 1, 22 * u, Hue.turn) else turnArc(pc, mix(29f, open.r.toFloat(), gone) * u, from, t, Hue.turn, 3.5.dp)
                if (names > 0) for (n in met) roundWord(set, if (n == Name.ACUTE || n == Name.OBTUSE || n == Name.REFLEX) n.word else if (n == Name.FULL) "full turn" else "${n.word} angle", c, 156 * u, from + (if (last < 0) -1 else 1) * if (n == Name.FULL) -15.0 else MIDDLE.getValue(n), Hue.bulb, 13f)
                val kids = (1 - gone) * (if (names > 0) 0.28f else 1f)
                val a = kids * (if (beat == Beat.SLIDE) 1 - 0.72f * ghost.at else 1f); child(c + ray(dir) * NEAR * u, dir, 14.5f * u, PINK, true, a)
                val offDeck = beat == Beat.TWIST; val p = if (offDeck) c + Offset(150 * u, 150 * u) else c + ray(dir) * seat * u; child(p, if (offDeck) 135.0 else dir, 14.5f * u, SKY, false, kids)
                pole(pc, u, dir, 1 - gone)
                if (names == 0f && gone == 0f) { val s = if (t < -1) 1 else -1; tag(set, near, c + ray(dir) * NEAR * u + ray(dir - 90 * s) * 27f * u, PINK, W, a); tag(set, far, if (offDeck) p + Offset(-4 * u, -24 * u) else p + ray(dir - 90 * s) * 29f * u, SKY, W, 1f) }
                // The paths, lying flat.
                if (beat == Beat.SAME || beat == Beat.SLIDE || beat == Beat.TWIST || beat == Beat.GUESS && deep) { val flat = if (beat == Beat.SAME) peel.at else 1f; val y1 = row + 14.dp.toPx(); val y2 = row + 40.dp.toPx(); val pen = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val dev = if (beat == Beat.TWIST || deep) EqualPaths.FAR else kept
                    if (beat == Beat.TWIST) { val l = (EDGE * u * dev * PI / 180).toFloat() * small; dots(Offset(left, y1), Offset(left + l, y1), SKY, 5.dp.toPx()); drawLine(SKY.copy(alpha = 0.5f), Offset(left + l, y1 - 9.dp.toPx()), Offset(left + l, y2 + 9.dp.toPx()), 1.5.dp.toPx()) }
                    else drawPath(peeled(c, seat * u, from, dev, Offset(left, y1), small, flat), SKY, style = pen)
                    if (beat != Beat.TWIST || abs(t) > 0.5 && !blind) drawPath(peeled(c, NEAR * u, from, if (beat == Beat.TWIST) t else if (deep) goal else kept, Offset(left, y2), small, flat), PINK, style = pen)
                    if (flat > 0.9f) { side(set, far, y1, SKY); side(set, near, y2, PINK) } }
                if (names > 0) { val n = name; val y = row + 30.dp.toPx(); val word = if (n == null) "" else if (n == Name.FULL) "a full turn" else if (n in met) (if (n == Name.RIGHT || n == Name.STRAIGHT) "${n.word} angle" else n.word) else if (n == Name.ACUTE || n == Name.OBTUSE) "…" else ""; if (word.isNotEmpty()) geo(set, word, Offset(W / 2, y), display(26.sp, Hue.bulb)) }
            } else {
                corner(home, big, u, ON_DARK); label(set, "A", home, big, u)
                val inn = side.at; for (i in 0..1) { val k = if (i == 0) one else two; val mine = beat >= Beat.LAY && i == pick; if (beat == Beat.FITS && !mine) continue
                    val at = if (mine && pinned) home else if (mine && place != null) place!! else spots[i] + Offset(0f, (1 - inn) * H * 0.5f); val q = if (mine) k.copy(s = k.s + lean.at) else k
                    if (beat == Beat.FITS && mine) { val e = dots.at; dots(home + ray(q.s) * q.a * u, home + ray(q.s) * mix(q.a.toFloat(), 150f, e) * u, FRONT.end, 4.dp.toPx()); dots(home + ray(q.end) * q.a * u, home + ray(q.end) * mix(q.a.toFloat(), 150f, e) * u, FRONT.end, 4.dp.toPx()) }
                    corner(at, q, u, if (mine) FRONT else ON_DARK, alpha = if (beat >= Beat.LAY && !mine) 0.35f else 1f); if (!(mine && pinned)) label(set, letter(i + 1), at, q, u) else label(set, letter(i + 1), at, q, u, 44f) }
            } }
        // The deck takes the finger.
        fun hop() { seat = if (seat > 100) 80f else if (seat > 60) 44f else EDGE; moved = true }
        if (turning || beat == Beat.SLIDE) Box(Modifier.align(Alignment.TopStart).offset { IntOffset((c.x - 164 * u).roundToInt(), (c.y - 164 * u).roundToInt()) }.size(with(dens) { (328 * u).toDp() }).testTag("deck").finger(
            onDown = { p -> val o = p - Offset(164 * u, 164 * u); if (beat == Beat.SLIDE) { val kid = ray(from + spin.at) * seat * u; sliding = (o - kid).getDistance() < 44 * u; sliding } else if (o.getDistance() < 172 * u) { spin.hold(); holding = true; true } else false },
            onMove = { p, by -> val m = Offset(164 * u, 164 * u); if (beat == Beat.SLIDE) { val r = ray(from + spin.at); val along = ((p - m).x * r.x + (p - m).y * r.y) / u; seat = along.coerceIn(30f, EDGE); if (seat < 92) moved = true }
                else { val was = spin.at; spin.by(turned(m, p - by, p, 24 * u), -most, most); if (spin.at != 0.0) last = if (spin.at < 0) -1 else 1; hear(was) } },
            onUp = { _, tapped -> if (tapped && sliding) hop(); sliding = false; holding = false; if (turning) { val was = spin.at; spin.settle(15.0, -most, most) { hear(was); rested() } } }))
        if (beat == Beat.SLIDE) Here { Hush("Move $far along the line", c + ray(from + spin.at) * seat * u) { hop() } }
        if (beat == Beat.LAY) { val k = if (pick == 0) one else two; val at = place ?: spots[pick]; fun lay() { place = home; pinned = true; buzz(); sounds.pop() }
            Box(Modifier.fillMaxSize().testTag("table").finger(
                onDown = { p -> if (off) false else if (pinned) { lean.hold(); none = false; true } else ((p - at).getDistance() < (k.a + 40) * u).also { if (it) place = at } },
                onMove = { p, by -> if (pinned) lean.by(turned(home, p - by, p, 16 * u)) else place = (place ?: at) + by },
                onUp = { _, tapped -> if (!pinned) { if (tapped || ((place ?: at) - home).getDistance() < 46 * u) lay() } else { val d = short(k); if (abs(d) < 9) { lean.to(lean.at + d); buzz() } } }))
            if (!pinned) Here { Hush("Lay ${letter(pick + 1)} over A", at, 60.dp) { lay() } } }
        if (beat == Beat.FITS) Box(Modifier.align(Alignment.TopCenter).offset(y = h * 0.66f)) { Geo("∠A = ∠${letter(pick + 1)}", style = display(40.sp, Hue.bulb)) }
    }
}
private val PINK = Color(0xFFFF6B9D); private val SKY = Color(0xFF9AD4FF)
private val FRONT = Pens(Color(0xFFFFC2D6), Color(0xFFFF8FB5), Color(0xFFFF8FB5), Color(0x44FF8FB5))
/** Where a name is written on the ring: in the middle of the places it covers. */
internal val MIDDLE = mapOf(Name.ACUTE to 45.0, Name.RIGHT to 90.0, Name.OBTUSE to 135.0, Name.STRAIGHT to 180.0, Name.REFLEX to 270.0, Name.FULL to 0.0)

private fun DrawScope.side(set: GeoSetter, text: String, y: Float, color: Color) = geo(set, text, Offset(38.dp.toPx(), y), sans(14.sp, color, FontWeight.Bold))
/** A name tag, kept inside the picture. */
internal fun DrawScope.tag(set: GeoSetter, text: String, at: Offset, color: Color, w: Float, alpha: Float = 1f) { if (alpha <= 0.05f) return
    val b = set.set(text, sans(13.sp, Hue.ink.copy(alpha = alpha), FontWeight.Bold)); val pw = b.w + 12.dp.toPx(); val ph = 20.dp.toPx(); val x = at.x.coerceIn(pw / 2 + 2, w - pw / 2 - 2)
    drawRoundRect(color.copy(alpha = alpha), Offset(x - pw / 2, at.y - ph / 2), Size(pw, ph), CornerRadius(ph / 2)); b.draw(this, Offset(x - b.w / 2, at.y - b.h / 2)) }
/** The letter of a corner, behind its point, on the side where there is no turn. */
internal fun DrawScope.label(set: GeoSetter, text: String, at: Offset, c: Corner, k: Float, far: Float = 18f, color: Color = Hue.chalk) { val mid = c.s + c.way * c.t / 2.0 + 180; val r = if (c.t > 180) (c.r + 14) * k + 6.dp.toPx() else far.dp.toPx(); geo(set, text, at + ray(if (c.t > 180) mid + 180 else mid) * r, display(20.sp, color)) }
