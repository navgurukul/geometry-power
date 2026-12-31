package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.read
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Way 1. A carpenter's board, two nails, and two sticks screwed together: what line does their tip draw?

private enum class N { BET, SHY, SLIDE, SPOTS, LOOSE, GUESS, FILL, SCREW, STRING, PIECE, BIG }
private const val ARM = 40.0

@Composable
internal fun NailsWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { val th = Make.round(stage.rng, stage.world); when { stage.depth <= 1 -> Make.half(stage.rng, th, askMiddle = false, outside = false, bug = Bug.SAME); stage.depth == 2 -> Make.two(stage.rng, th, across = false, close = true); else -> Make.short(stage.rng, th, back = false) } }
        AskView(stage, q) { stage.done(Keep.nails(stage.depth)) } }
    else Yard(stage) { ask = true } }

/** How far a figure is turned on the board, from the look the app asks for. */
/** What the three guesses look like: a roof, a flat line, a round one. */
private val GUESSES = listOf(listOf(P(-80.0, 0.0), P(0.0, 138.0), P(80.0, 0.0)), listOf(P(-80.0, 0.0), P(80.0, 0.0)), List(31) { P(-80 * cos(it * Math.PI / 30), 126 * sin(it * Math.PI / 30)) })
internal fun Look.lean(rng: Random, ps: List<P> = listOf(P(-80.0, 0.0), P(80.0, 0.0), P(20.0, 130.0))): Double { val f = posing(ps, rng); return (f(P(1.0, 0.0)) - f(P.O)).dir }
/** The two arms of a corner at [at], in the order that [frame] and [corner] want them. */
internal fun arms(at: Offset, a: Offset, b: Offset): Pair<Double, Double> { val x = at.dirTo(a); val y = at.dirTo(b); return if (norm(y - x) <= 180) x to y else y to x }
private fun away(t: P, a: P, b: P) = -((a - t).unit + (b - t).unit).unit

@Composable
private fun Yard(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = remember { stage.pose().lean(stage.rng) }
    val steps = remember { when { stage.depth <= 1 -> listOf(N.BET, N.SLIDE, N.SPOTS, N.LOOSE, N.GUESS, N.FILL); stage.depth == 2 -> listOf(N.SHY, N.SLIDE, N.LOOSE, N.GUESS, N.FILL); else -> listOf(N.SCREW, N.STRING, N.PIECE, N.BIG) } }
    var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]
    var deg by remember { mutableDoubleStateOf(60.0) }; val ring = Ring(deg); var phi by remember { mutableDoubleStateOf(if (stage.depth >= 3) 118.0 else 132.0) }; var lo by remember { mutableDoubleStateOf(132.0) }; var hi by remember { mutableDoubleStateOf(132.0) }
    var spin by remember { mutableDoubleStateOf(0.0) }; var goal by remember { mutableStateOf<Double?>(null) }; var held by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }
    var bet by remember { mutableIntStateOf(-1) }; var ink by remember { mutableStateOf(listOf<P>()) }; var spots by remember { mutableStateOf(listOf<Double>()) }; var free by remember { mutableStateOf<P?>(null) }; var wide by remember { mutableIntStateOf(0) }; var narrow by remember { mutableIntStateOf(0) }
    var said by remember { mutableIntStateOf(0) }; var laid by remember { mutableIntStateOf(0) }; var carry by remember { mutableStateOf<Offset?>(null) }; var least by remember { mutableDoubleStateOf(60.0) }; var most by remember { mutableDoubleStateOf(60.0) }
    var piece by remember { mutableIntStateOf(0) }; var tried by remember { mutableIntStateOf(0) }; var joined by remember { mutableDoubleStateOf(0.0) }; val swing by rememberRun(tried.takeIf { it > 0 }, stage.still, 1100)

    fun put(p: Double) { val was = phi; phi = Ring(deg).keep(p); if (phi != was) moved = true; if (step == N.SLIDE || step == N.SHY) { lo = min(lo, phi); hi = max(hi, phi) }; val end = phi <= ring.from + Ring.SHY || phi >= ring.to - Ring.SHY; if (end && phi != was) { spin = 0.0; sound.thud() } }
    val t by rememberFrames(!stage.still, awake) { dt -> val g = goal; if (g != null) { val n = phi + (g - phi) * (1 - exp(-11.0 * dt)); if (abs(g - n) < 0.3) { goal = null; put(g) } else put(n); awake.stir() } else if (!held && abs(spin) > 4) { put(phi + spin * dt); spin *= exp(-3.2 * dt); awake.stir() }
        // Two frames let go half way slide home by themselves.
        if (step == N.BIG && joined > 0.45 && joined < 1 && !held) { joined = min(1.0, joined + dt * 1.6); awake.stir() } }
    fun nudge(by: Double) { spin = 0.0; val g = ring.keep((goal ?: phi) + by); if (stage.still) put(g) else { goal = g; awake.stir() } }
    /** Up to 90° a wider corner means a smaller ring, and after that a bigger one again: the first look at it stays on this side. */
    fun tight(d: Double, magnet: Boolean) { val was = deg; val n = d.coerceIn(50.0, if (step == N.SCREW) 80.0 else 130.0); deg = if (magnet && abs(n - 90) < 1.5) 90.0 else n; if (deg == 90.0 && was != 90.0) { buzz(); sound.note(392.0) }; phi = Ring(deg).keep(phi); least = min(least, deg); most = max(most, deg); if (deg != was) moved = true }
    /** To the next whole five, so that taps can always reach 90° after the dial was left at 87°. */
    fun click(up: Boolean) = tight(5 * (if (up) floor(deg / 5 + 1e-6) + 1 else ceil(deg / 5 - 1e-6) - 1), true)
    fun loose(f: P) { val s = ring.o - P(0.0, ring.r); var p = f - (f - s).unit * ARM; p = f - away(P(p.x, max(p.y, 12.0)), ring.a, ring.b) * ARM; val far = (p - ring.o).len; if (far > ring.r + 32) p = ring.o + (p - ring.o).unit * (ring.r + 32); p = P(p.x, max(p.y, 16.0)); free = p; moved = true
        val e = seen(ring.a, p, ring.b); if (far < ring.r && e >= 68 && wide == 0) { wide = Math.round(e).toInt(); buzz() }; if (far > ring.r && e <= 54 && narrow == 0 && wide > 0) { narrow = Math.round(e).toInt(); buzz() } }
    fun inOut(by: Double) { val p = free ?: ring.tip(phi); val u = (p - ring.o).unit; loose((p + u * by).let { it + away(it, ring.a, ring.b) * ARM }) }
    fun round(by: Double) { val p = free ?: ring.tip(phi); val q = ring.o + P.polar((p - ring.o).len, ring.keep(ring.phi(p) + by)); loose(q + away(q, ring.a, ring.b) * ARM) }
    fun lay() { if (laid < 2) { laid++; carry = null; if (laid == 2) sound.good() else sound.pop(); buzz() } }
    fun guess(kind: Int) { bet = kind; ink = emptyList(); sound.pop() }

    val swept = hi - lo; val whole = ring.to - ring.from - 2 * Ring.SHY; val ended = when (step) { N.BET -> bet >= 0; N.SHY -> bet >= 0; N.SLIDE -> if (stage.depth == 2) lo <= ring.from + 16 || hi >= ring.to - 16 else swept > whole * 0.86; N.SPOTS -> spots.size == 3; N.LOOSE -> narrow > 0; N.GUESS -> said > 0; N.FILL -> laid == 2; N.SCREW -> most >= 72 && least <= 54 || most - least > 24; N.STRING -> deg == 90.0; N.PIECE -> piece == 120 && swing >= 1f; N.BIG -> joined >= 1.0 }
    fun next() { if (nth == steps.lastIndex) { onDone(); return }; nth++; moved = false; goal = null; spin = 0.0; when (steps[nth]) { N.SPOTS -> phi = phi.coerceIn(ring.from + 34, ring.to - 34); N.LOOSE -> free = null; N.GUESS -> { free = null; phi = 112.0 }; N.PIECE -> { deg = 60.0; phi = 100.0 }; else -> Unit } }
    val words = when (step) {
        N.BET -> if (bet < 0) "Both sticks must keep touching their nails. 'Draw' the line the tip will make." else listOf("Your guess: a 'roof' with a sharp top.", "Your guess: a 'flat' line.", "Your guess: a 'round' line.", "That is your guess.")[bet] + " Let's see."
        N.SHY -> if (bet < 0) "The screw is tight at r'60°'. Close to a nail, what will the corner do?" else "You say it ${listOf("opens", "closes", "stays")[bet]}. Now pull the tip there."
        N.SLIDE -> if (!ended) "Pull the knob. Keep going until the line runs s'from nail to nail'.".let { if (stage.depth == 2) "Pull the tip right up to a nail." else it } else if (stage.depth == 2) "Still r'60°'. The screw is tight, so A and B look just as far apart." else if (bet == 2) "s'Round', as you said! Two straight sticks drew it." else "It is s'round'! Two straight sticks drew a piece of a ring."
        N.SPOTS -> when (spots.size) { 0 -> "Stop anywhere on the line. Mark that place."; 1, 2 -> "r'60°'. Slide on, and mark ${if (spots.size == 1) "another" else "one more"} place."; else -> "From every place on the line, A and B look r'60°' apart." }
        N.LOOSE -> if (wide == 0) "Now the screw is loose. Pull the tip 'inside' the line." else if (narrow == 0) "Inside, the sticks must open: more than r'60°'. Now pull the tip 'outside'." else "Outside they close: less than r'60°'. On this side it is r'60°' only on the line."
        N.GUESS -> "O is the h'middle' of this ring. How wide do A and B look from there?"
        N.FILL -> when (laid) { 0 -> "You say h'$said°'. Fill it with wooden corners of r'60°'."; 1 -> "One corner from the rim leaves half of it h'empty'."; else -> if (stage.depth <= 1) "Two fill it. The h'middle' sees twice as much as the r'rim'." else "The h'angle at the centre' is twice the r'angle at the edge'." }
        N.SCREW -> if (!moved) "The nails stay. 'Turn the screw' and watch the ring." else if (!ended) "Now turn it far the 'other way', too." else "A wider corner, a s'smaller ring'. And its middle comes closer to AB."
        N.STRING -> if (!ended) "Now stop where the h'middle' lies exactly on the string AB." else "r'90°'! The string is h'180°' at the middle: s'half a ring'."
        N.PIECE -> if (piece == 0) "The ring is still s'open'. Which frame draws the rest?" else if (swing < 1f) "Let it swing…" else if (piece == 120) "It closes the ring. r'60°' on one side, r'120°' on the other." else if (piece == 150) "Too flat. The ring would have a corner at each nail." else "It bulges too far. The ring would not be round at the nails."
        N.BIG -> if (joined < 1) "Both corners, r'60°' and r'120°': slide them 'together'." else "A straight edge, r'180°'. Together they look at s'the whole rim'." }

    Place(words, { Birch(turn) }, high = 142, bench = Hue.bench, pad = { when (step) {
        N.BET -> { Reach { for ((i, s) in listOf("A roof", "Flat", "Round").withIndex()) Pick(s, on = bet == i) { guess(i) } }; Go("Pull and see", bet >= 0) { next() } }
        N.SHY -> { Reach { for ((i, s) in listOf("It opens", "It closes", "It stays").withIndex()) Pick(s, on = bet == i) { guess(i) } }; Go("Pull and see", bet >= 0) { next() } }
        N.SLIDE -> { Reach { Pick("‹", says = "Slide the tip left") { nudge(20.0) }; Pick("›", says = "Slide the tip right") { nudge(-20.0) } }; Go("Go on", ended) { next() } }
        N.SPOTS -> { val clear = spots.none { abs(it - phi) < 16 } && phi in ring.from + 22..ring.to - 22; if (spots.size == 3) Reach { Sum("∠APB = ∠AQB = ∠ARB = 60°", 18, Hue.rim, true) } else Reach { Pick("‹", says = "Slide the tip left") { nudge(20.0) }; Pick("Mark here", enabled = clear) { spots = spots + phi; sound.pop(); buzz() }; Pick("›", says = "Slide the tip right") { nudge(-20.0) } }; Go("Go on", ended) { next() } }
        N.LOOSE -> { Reach { Pick("‹", says = "Tip to the left") { round(12.0) }; Pick("Inward") { inOut(-9.0) }; Pick("Outward") { inOut(9.0) }; Pick("›", says = "Tip to the right") { round(-12.0) } }; Go("Go on", ended) { next() } }
        N.GUESS -> { Reach { Pick("−", says = "10 degrees less") { said = if (said == 0) 50 else max(10, said - 10); sound.pop() }; Sum(if (said == 0) "?" else "$said°", 22, Hue.home); Pick("+", says = "10 degrees more") { said = if (said == 0) 70 else min(180, said + 10); sound.pop() } }; Go("Fill it and see", said > 0) { stage.estimated(Sense.ANGLE, said.toDouble(), 120.0); next() } }
        N.FILL -> if (laid < 2) { Pick("Put one in") { lay() } } else { Reach { Sum("∠AOB = 2 × 60° = 120°", 19, Hue.home, true) }; Go("Go on") { next() } }
        N.SCREW, N.STRING -> { Reach { Pick("−5°", says = "Close the screw 5 degrees") { click(false) }; Sum(deg(Math.round(deg).toDouble()), 20, Hue.rim); Pick("+5°", says = "Open the screw 5 degrees") { click(true) } }; Go("Go on", ended) { next() } }
        N.PIECE -> { Reach { for (x in listOf(60, 90, 120, 150)) Pick("$x°", on = piece == x, enabled = piece != 120, says = "The frame of $x degrees") { piece = x; tried++; sound.pop() } }; Go("Go on", ended) { next() } }
        N.BIG -> if (joined < 1) Pick("Slide together") { if (stage.still) joined = 1.0 else { joined = max(joined, 0.46); awake.stir() } } else { Reach { Sum("60° + 120° = 180°", 18, Hue.rim); Sum("120° + 240° = 360°", 18, Hue.home) }; Go("Go on") { next() } } } }) {
        val size = constraints.box(); val d = k.d; val rad = if (step == N.PIECE) 134.0 else if (step == N.BIG) ring.r + 6 else if (step == N.SCREW || step == N.STRING) 158.0 else 148.0; val mid = if (deg <= 90) ring.o else P.O; val under = if (step == N.BIG) 104 * d else 0f; val v = V(Offset(size.width / 2, (size.height - under) / 2), fit(Size(size.width, size.height - under), rad, if (step == N.BIG) 30 * d else 4 * d), turn, if (step == N.PIECE) P(0.0, 27.0) else mid)
        val dial = Offset(size.width - 50 * d, size.height - 50 * d); val tray = Offset(58 * d, size.height - 50 * d); val foot = ring.o - P(0.0, ring.r)
        val grab = remember { IntArray(1) }
        Canvas(Modifier.fillMaxSize().clipToBounds().testTag("board").wakes(awake).semantics { contentDescription = when (step) { N.BET -> "A board with nails A and B, and two sticks screwed at 60 degrees. Draw your guess with a finger"; N.LOOSE -> "The tip sees A and B ${Math.round(seen(ring.a, free ?: ring.tip(phi), ring.b))} degrees apart"; N.FILL -> "The corner at O holds $laid wooden corners"; N.SCREW, N.STRING -> "The screw stands at ${nice(deg)} degrees"; else -> "The frame on its two nails. The screw reads 60 degrees" } }
            .fingerFor(step, onDown = { q -> grab[0] = 0; val tip = v.at(free ?: ring.tip(phi)); val at = (free ?: ring.tip(phi)).let { v.at(it + (if (free == null) (it - foot).unit else away(it, ring.a, ring.b)) * ARM) }
                when (step) { N.BET -> { ink = listOf(v.back(q)); bet = -1; grab[0] = 1; true }; N.SLIDE, N.SPOTS, N.LOOSE -> { if (near(q, at, 62 * d) || near(q, tip, 40 * d)) { grab[0] = 2; held = true; goal = null; spin = 0.0; true } else false }
                    N.FILL -> { if (laid < 2 && near(q, tray, 70 * d)) { grab[0] = 3; carry = q; true } else false }; N.SCREW, N.STRING -> { if (near(q, dial, 56 * d)) { grab[0] = 4; true } else false }; N.BIG -> { grab[0] = 5; held = true; joined < 1 }; else -> false } },
                onMove = { q, by -> when (grab[0]) { 1 -> { val p = v.back(q); if ((p - ink.last()).len > 2) ink = ink + p }
                    2 -> if (step == N.LOOSE) loose(v.back(q)) else { val f = v.back(q); val a = 2 * way(0.0, (f - foot).dir) - 90; val before = phi; put(if (f.y < foot.y + 4) phi else a); spin = spin * 0.6 + (phi - before) * 60 * 0.4 }
                    3 -> carry = q; 4 -> tight(deg + way(dial.dirTo(q - by), dial.dirTo(q)) * -0.30, false); 5 -> joined = (joined + by.getDistance() / (190 * d)).coerceIn(0.0, 1.0).also { if (it >= 1 && joined < 1) sound.good() } } },
                onUp = { q, _ -> held = false; when (grab[0]) { 1 -> if (ink.size < 4 || (ink.last() - ink.first()).len < 30 && ink.maxOf { (it - ink[0]).len } < 40) ink = emptyList() else { val g = read(listOf(ink)); bet = when (g) { is Drawn.Arc, is Drawn.Round -> 2; is Drawn.Line -> 1; is Drawn.Poly -> if (g.ps.size == 3) 0 else 3; else -> 3 }; sound.pop() }
                    3 -> { if (near(q, v.at(ring.o), v.px(95.0))) lay(); carry = null }; 4 -> { if (abs(deg - 90) < 2.5) tight(90.0, true) else { deg = Math.round(deg).toDouble() } } } })) {
            val a = v.at(ring.a); val b = v.at(ring.b); val o = v.at(ring.o); val r = v.px(ring.r); val from = ring.from + turn; val glow = if (step in listOf(N.SLIDE, N.SHY) && moved) 0.6f else 0f; val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat()
            // The guess stays, pale.
            if (stage.depth <= 1 && nth <= 1) { val pale = Hue.go.copy(alpha = if (step == N.BET) 0.85f else 0.40f); if (ink.size > 1) drawPath(k.path.lay(v, ink, close = false), pale, style = k.pen(4f)) else if (bet in 0..2) drawPath(k.path.lay(v, GUESSES[bet], close = false), pale, style = k.dashed(4f)) }
            when (step) {
                N.SCREW, N.STRING -> { bow(o, r, ring.to + turn, 2 * deg, Hue.ink.copy(alpha = 0.25f), k.dashed(2.4f)); pencil(k, o, r, from, 360 - 2 * deg) }
                N.PIECE, N.BIG -> { pencil(k, o, r, from, 240.0); if (step == N.BIG) pencil(k, o, r, from + 240, 120.0) }
                N.BET, N.SHY -> Unit
                N.SLIDE -> pencil(k, o, r, lo + turn, hi - lo)
                else -> pencil(k, o, r, from, 360 - 2 * deg) }
            if (step == N.GUESS || step == N.FILL) { drawLine(Hue.home, o, a, 3.4f * d, StrokeCap.Round); drawLine(Hue.home, o, b, 3.4f * d, StrokeCap.Round); val f = ring.to + turn
                for (i in 0 until laid) wooden(k, o, f + i * 60.0, v.px(58.0)); if (laid < 2) corner(k, o, f + laid * 60, 120.0 - laid * 60, Hue.home, 26f, if (laid == 0) (if (said == 0) "?" else "$said°") else "?") else corner(k, o, f, 120.0, Hue.home, 60f, "120°", 0.12f) }
            if (step == N.STRING || step == N.SCREW) { drawLine(Hue.ink.copy(alpha = 0.55f), a, b, 2f * d, StrokeCap.Round, k.dash); home(k, o, away = turn + 90) }
            if (step == N.STRING && deg == 90.0) corner(k, o, turn + 180, 180.0, Hue.home, 24f, "180°", size = 15f)
            // Places marked so far, with pale frames.
            if (step == N.SPOTS || step == N.LOOSE && free == null) for ((i, s) in spots.withIndex()) { val p = v.at(ring.tip(s)); val (x, y) = arms(p, a, b); if (step == N.SPOTS) { for (n in listOf(a, b)) drawLine(Hue.rim.copy(alpha = 0.42f), p, n, 2.4f * d, StrokeCap.Round); if (spots.size == 3) corner(k, p, x, norm(y - x), Hue.rim, 20f, "60°", size = 14f) }; dot(k, p, if (abs(s - phi) < 18 && (spots.size < 3 || step == N.LOOSE)) null else "PQR"[i].toString(), s + turn, Hue.rim) }
            if (step == N.BIG) together(k, v, ring, joined, turn, Offset(size.width / 2, size.height - 14 * d)) else if (!(step == N.SPOTS && spots.size == 3)) { val p = free ?: ring.tip(phi); val at = v.at(p); val (x, y) = arms(at, a, b); val e = norm(y - x); val pale = step == N.GUESS || step == N.FILL || step == N.PIECE; val u = if (free == null) (p - foot).unit else away(p, ring.a, ring.b)
                if (!pale) knob(k, at, v.at(p + u * ARM), held, if (moved || step in listOf(N.SCREW, N.STRING, N.BET, N.SHY)) 0f else beat); frame(k, at, x, y, v.px(if (step == N.PIECE) 190.0 else 226.0), if (pale) 0.34f else 1f, deg(Math.round(e).toDouble()), loose = step == N.LOOSE || step == N.SCREW || step == N.STRING) }
            if (step == N.PIECE && piece > 0) { val low = Ring(piece.toDouble()); val c = P(0.0, -low.up); val lr = v.px(low.r); val span = 360.0 - 2 * piece; val s = swing.toDouble(); val open = piece - 90.0 + 180; pencil(k, v.at(c), lr, open + turn, span * s, color = if (piece == 120) Color(0xFF3A3A44) else Hue.rim)
                val tip = c + P.polar(low.r, open + Ring.SHY + (span - 2 * Ring.SHY) * if (s >= 1) 0.42 else s); val at = v.at(tip); val (x, y) = arms(at, a, b); frame(k, at, x, y, v.px(150.0), 1f, "$piece°") }
            nail(k, a, "A", turn + if (step == N.PIECE || step == N.BIG) 180 else 215, glow); nail(k, b, "B", turn + if (step == N.PIECE || step == N.BIG) 0 else -35, glow)
            if (step == N.GUESS || step == N.FILL) home(k, o, away = turn + 90)
            if (step == N.BIG && joined >= 1) home(k, o, away = turn + 180, gap = 24f)
            if (step == N.FILL && laid < 2) { val at = carry ?: tray; if (carry == null) drawCircle(Hue.go.copy(alpha = 0.10f + 0.12f * beat), 44 * d, at); val f = if (carry == null) 60.0 else ring.to + turn + laid * 60; wooden(k, at.toward(f + 210, v.px(36.0)), f, v.px(58.0)); tag(k, "60°", at, Hue.rim, 15f) }
            if (step == N.SCREW || step == N.STRING) screwHead(k, dial, deg, if (moved) 0f else beat) } } }

/** A wooden corner, sawn from the end of a lath. */
private fun DrawScope.wooden(k: Kit28, at: Offset, from: Double, r: Float, open: Double = 60.0) { slice(at + Offset(1.5f * k.d, 3 * k.d), r, from, open, Color.Black.copy(alpha = 0.22f)); slice(at, r, from, open, Hue.lath); bow(at, r * 0.80f, from + 3, open - 6, Hue.lathLight, k.pen(1.4f)); bow(at, r * 0.55f, from + 4, open - 8, Hue.lathLight.copy(alpha = 0.6f), k.pen(1.2f))
    val p = k.other; p.rewind(); val a = at.toward(from, r); p.moveTo(at.x, at.y); p.lineTo(a.x, a.y); for (i in 1..12) { val q = at.toward(from + i * open / 12, r); p.lineTo(q.x, q.y) }; p.close(); drawPath(p, Hue.lathDark, style = k.pen(1.8f)) }
/** The head of the screw, big enough to twist. */
private fun DrawScope.screwHead(k: Kit28, at: Offset, deg: Double, hint: Float) { val r = 34 * k.d; if (hint > 0) drawCircle(Hue.go.copy(alpha = 0.24f * hint), r + 12 * k.d, at); drawCircle(Color.Black.copy(alpha = 0.28f), r, at + Offset(0f, 4 * k.d)); drawCircle(Color(0xFF8A6015), r, at); drawCircle(Color(0xFFE2B24C), r * 0.92f, at); drawCircle(Color(0xFFF6D684), r * 0.74f, at); val s = -deg * 3
    drawLine(Color(0xFF6B4A0E), at.toward(s, r * 0.66f), at.toward(s + 180, r * 0.66f), 7 * k.d, StrokeCap.Round); for (i in 0 until 2) { val f = 38.0 + i * 180; bow(at, r * 1.18f, f, 62.0, Hue.go, k.pen(3f)); val e = at.toward(f + 62, r * 1.18f); drawLine(Hue.go, e, e.toward(f + 62 - 50, 9 * k.d), 3 * k.d, StrokeCap.Round); drawLine(Hue.go, e, e.toward(f + 62 - 130, 9 * k.d), 3 * k.d, StrokeCap.Round) } }
/** The two frames stay on their nails. Their corners, sawn from wood, come down to [low] and make one straight edge. */
private fun DrawScope.together(k: Kit28, v: V, ring: Ring, s: Double, turn: Double, low: Offset) { val e = easy(s.toFloat()); val a = v.at(ring.a); val b = v.at(ring.b); val o = v.at(ring.o); val r = v.px(ring.r); val f = ring.to + turn; val up = v.at(ring.tip(96.0)); val down = v.at(ring.o + P.polar(ring.r, 266.0))
    if (s >= 1) { bow(o, r, f, 120.0, Hue.gold, k.pen(7f)); bow(o, r, f + 120, 240.0, Hue.go.copy(alpha = 0.75f), k.pen(7f)); drawLine(Hue.home, o, a, 2.6f * k.d, StrokeCap.Round); drawLine(Hue.home, o, b, 2.6f * k.d, StrokeCap.Round) }
    fun beam(at: Offset, open: Double) { val (x, y) = arms(at, a, b); frame(k, at, x, y, max((a - at).getDistance(), (b - at).getDistance()) + 20 * k.d, 1f, null) }
    beam(up, 60.0); beam(down, 120.0)
    if (s >= 1) { corner(k, o, f, 120.0, Hue.home, 22f, "120°", 0.24f, 15f, 4f); corner(k, o, f + 120, 240.0, Hue.home, 16f, "240°", 0.14f, 15f, 8f) }
    // Straight at the end: 120° takes the right-hand part, 60° the left.
    fun one(at: Offset, open: Double, to: Double) { val (x, _) = arms(at, a, b); val dir = x + way(x, to) * e; val c = mix(at, low, e); wooden(k, c, dir, 54 * k.d, open); tag(k, deg(open), c.toward(dir + open / 2, 33 * k.d), Hue.rim, 16f) }
    one(up, 60.0, 120.0); one(down, 120.0, 0.0)
    if (s >= 1) { drawLine(Hue.rim, low.toward(180.0, 84 * k.d), low.toward(0.0, 84 * k.d), 3.6f * k.d, StrokeCap.Round); tag(k, "180°", low.toward(90.0, 70 * k.d), Hue.rim, 17f) } }

/** Calm and wordless: the frame goes to and fro on its nails, and the round line stays behind. */
@Composable internal fun NailsPoster(modifier: Modifier) { val k = rememberKit(); val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val ring = remember { Ring(62.0) }
    androidx.compose.foundation.layout.Box(modifier.clipToBounds()) { androidx.compose.foundation.layout.Box(Modifier.matchParentSize().graphicsLayer {}) { Birch(-17.0) }; Canvas(Modifier.fillMaxSize().wakes(awake)) { val lean = -17.0; val v = V(Offset(size.width / 2, size.height * 0.53f), fit(size, 164.0, 2 * k.d), lean, ring.o); val lo = ring.from + Ring.SHY; val hi = ring.to - Ring.SHY; val s = if (still) 0.68 else 0.5 - 0.5 * cos(0.9 + t * 0.42); val far = if (still) 1.0 else min(1.0, 0.12 + t * 0.42 / Math.PI); val phi = lo + (hi - lo) * s
        val a = v.at(ring.a); val b = v.at(ring.b); val from = if (far >= 1) ring.from else lo + (hi - lo) * 0.19; pencil(k, v.at(ring.o), v.px(ring.r), from + lean, (if (far >= 1) ring.to else max(phi, from)) - from, 4.5f); val p = ring.tip(phi); val at = v.at(p); val (x, y) = arms(at, a, b); knob(k, at, v.at(p + (p - (ring.o - P(0.0, ring.r))).unit * ARM), false); frame(k, at, x, y, v.px(226.0), 1f); nail(k, a, glow = 0.5f); nail(k, b, glow = 0.5f) } } }
