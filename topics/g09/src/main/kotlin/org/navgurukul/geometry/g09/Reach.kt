package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// "Why can't it reach?" A two-bar arm on a floury table. Straight, it reaches the sum of its bars; folded, it still can't touch its own shoulder.

/** An arm with bars [a] and [b]. The hand is [r] steps from the shoulder in direction [th]. */
internal class Arm(val a: Int, val b: Int, r: Double, th: Double) { val lo = abs(a - b); val hi = a + b; var r by mutableStateOf(r); var th by mutableStateOf(th); private var side = 1; /** 1 to −1 while the elbow turns over to its other place. */ var bend by mutableFloatStateOf(1f)
    /** Where the hand is going: how far out, and which way. */
    var goal by mutableStateOf<Pair<Double, Double>?>(null); var held by mutableStateOf(false)
    /** 1 when it is being pulled out past its reach, −1 when pushed in past its fold. */
    var strain by mutableIntStateOf(0); var far by mutableStateOf(r); var near by mutableStateOf(r)
    val hand get() = P.polar(r, th)
    val elbow: P get() { val e = elbowOf(r, th, a.toDouble(), b.toDouble(), 1); val f = elbowOf(r, th, a.toDouble(), b.toDouble(), -1); return e * ((1 + bend) / 2.0) + f * ((1 - bend) / 2.0) }
    /** Out from the tape, towards the elbow. */
    val out get() = th + 90.0 * side
    fun aim(p: P, snap: Boolean = false) { val d = p.len; strain = if (d > hi + 0.35) 1 else if (d < lo - 0.35) -1 else 0; var x = d.coerceIn(lo.toDouble(), hi.toDouble()); if (snap && abs(x - Math.rint(x)) < 0.16) x = Math.rint(x); goal = x to if (d < 0.05) th else atan2(p.y, p.x) * 180 / PI }
    fun long(x: Double) { strain = 0; goal = x.coerceIn(lo.toDouble(), hi.toDouble()) to th }
    fun flip() { side = -side }
    fun step(dt: Float, still: Boolean) { bend += (side - bend).coerceIn(if (still) -2f else -5 * dt, if (still) 2f else 5 * dt); val (x, t) = goal ?: return; val quick = if (still) 1e6 else if (held) 1.0 else 0.34; val dr = 60 * dt * quick; val dt2 = 760 * dt * quick; val turn = shortWay(th, t); th = norm(th + turn.coerceIn(-dt2, dt2)); r += (x - r).coerceIn(-dr, dr); if (r > far) far = r; if (r < near) near = r; if (!held && abs(r - x) < 1e-9 && abs(shortWay(th, t)) < 1e-6) goal = null }
    val moving get() = goal != null || abs(bend - side) > 1e-4f }

/** One marble: its place on the table, how far it is from the shoulder, and what became of it. */
internal class Ball(val v: Int, val at: P, val color: Color) { var got by mutableStateOf(false); var missed by mutableStateOf(false); var fly by mutableFloatStateOf(0f) }
/** Marbles in different directions, on the table and clear of each other. */
internal fun strewn(vs: List<Int>, wide: Double, high: Double, from: Double, rng: Random): List<Ball> { var best = emptyList<P>(); var most = -1e9; repeat(160) { val ps = vs.map { P.polar(it.toDouble(), rng.nextDouble() * 360) }; var room = 99.0; for (i in ps.indices) { for (j in 0 until i) room = min(room, ps[i] far ps[j]); room = min(room, min(wide - abs(ps[i].x), high - abs(ps[i].y)) * 3); room = min(room, 2.2 + abs(shortWay(from, atan2(ps[i].y, ps[i].x) * 180 / PI)) / 12) }; if (room > most) { most = room; best = ps } }
    return vs.indices.map { Ball(vs[it], best[it], MARBLES[it % MARBLES.size]) } }

/** What the table is showing besides the arm. */
internal class Show(val tape: Boolean = false, val fill: Boolean = false, val crown: Boolean = false, val open: Boolean = false, val reached: Boolean = false, val snap: Boolean = false, val degrees: Boolean = false, val sizes: Boolean = true)

/** The table seen from above with the arm on it, and a strip that keeps what has been found. [seat]: where the shoulder stands, as parts of the table. [zoom]: above 1 when the whole ring need not fit. */
@Composable internal fun BoxWithConstraintsScope.Table(arm: Arm, stage: Stage, balls: List<Ball>, show: Show, top: Int, guess: Set<Int>? = null, sweep: Boolean = false, onSwept: () -> Unit = {}, auto: Boolean = false, clean: Boolean = false, say: String = "", onGuess: (Int) -> Unit = {}, onBall: (Ball) -> Unit = {}, seat: Offset = Offset(0.5f, 0.5f), zoom: Float = 1f, over: DrawScope.(Offset, Float, Float) -> Unit = { _, _, _ -> }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val table = remember(w, h) { Rect(0f, 0f, w, h - 60 * d) }; val o = Offset(table.width * seat.x, table.height * seat.y); val k = zoom * (min(table.width, table.height) / 2 - 15 * d) / arm.hi; val mid = remember(arm, k) { Offset(o.x, o.y + 100 * d) }; val ring = remember(arm, k) { ringPath(mid, arm.lo * k, arm.hi * k) }; val flour = remember(arm, k) { Flour(w.toInt(), (h + 200 * d).toInt()) }; val cells = remember(arm) { BooleanArray(144) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var clock by remember { mutableFloatStateOf(0f) }; var spiral by remember(auto) { mutableFloatStateOf(0f) }; var hint by remember { mutableStateOf(false) }
    val strip = Strip(Rect(12 * d, h - 50 * d, w - 12 * d, h - 14 * d), top, d); fun px(p: P) = Offset(o.x + (p.x * k).toFloat(), o.y - (p.y * k).toFloat())
    fun back(p: Offset) = P(((p.x - o.x) / k).toDouble(), ((o.y - p.y) / k).toDouble())
    LaunchedEffect(clean, flour) { if (clean) flour.clean(ring) }
    LaunchedEffect(arm.strain) { if (arm.strain != 0) { buzz(); sounds.note(if (arm.strain > 0) 150.0 else 110.0, 90, 0.16f) } }
    fun rub(r0: Double, t0: Double) { val turn = shortWay(t0, arm.th); val n = ceil(max(abs(turn) * PI / 180 * arm.r * k, abs(arm.r - r0) * k) / (7 * d)).toInt().coerceIn(1, 60); var last = px(P.polar(r0, t0)); for (i in 1..n) { val f = i / n.toDouble(); val rr = r0 + (arm.r - r0) * f; val tt = t0 + turn * f; val p = px(P.polar(rr, tt)); flour.wipe(last - o + mid, p - o + mid, 26 * d, ring); last = p; val band = ((rr - arm.lo) / (arm.hi - arm.lo) * 3).toInt().coerceIn(0, 2); val sec = (norm(tt) / 7.5).toInt() % 48; for (j in -1..1) cells[band * 48 + (sec + j + 48) % 48] = true } }
    fun meet() { for (b in balls) if (!b.got && !b.missed) { if ((arm.hand far b.at) < 0.45) { b.got = true; sounds.pop(); onBall(b) } else if (!closes(arm.a, arm.b, b.v) && abs(shortWay(arm.th, atan2(b.at.y, b.at.x) * 180 / PI)) < 6 && arm.strain != 0 && (arm.strain > 0) == (b.v > arm.hi) && arm.goal.let { it == null || abs(it.first - arm.r) < 0.05 }) { b.missed = true; sounds.thud(); onBall(b) } } }
    val flying = balls.any { it.got && it.fly < 1f }
    rememberFrames(arm.moving || arm.held || flying || auto && spiral < 1f) { dt -> clock += dt; val r0 = arm.r; val t0 = arm.th
        if (auto && spiral < 1f) { spiral = if (stage.still) 1f else min(1f, spiral + dt / 3.8f); arm.goal = null; arm.r = arm.lo + (arm.hi - arm.lo) * spiral.toDouble(); arm.th = norm(arm.th + 360 * 6.5 * dt / 3.8); if (spiral >= 1f) { flour.clean(ring); arm.long(arm.lo + (arm.hi - arm.lo) * 0.45); onSwept() } } else arm.step(dt, stage.still)
        if (abs(arm.r - r0) > 1e-9 || abs(shortWay(t0, arm.th)) > 1e-7) { rub(r0, t0); if (sweep && !auto && cells.count { it } >= 108) { flour.clean(ring); onSwept() } }; if (guess == null) meet(); for (b in balls) if (b.got && b.fly < 1f) b.fly = if (stage.still) 1f else min(1f, b.fly + dt / 0.6f) }
    Canvas(Modifier.fillMaxSize().testTag("table").semantics { contentDescription = "A table from above. The robot's bars are ${arm.a} and ${arm.b}. Its hand is ${num(arm.r)} from its shoulder. $say" + if (show.reached) " The strip is marked from ${arm.lo} to ${arm.hi}." else "" }.finger(
        onDown = { p -> trail.clear(); hint = false; if (guess != null || auto || !table.contains(p)) false else { arm.held = true; if ((p - px(arm.hand)).getDistance() > 40 * d) true else { arm.aim(back(p), show.snap); true } } },
        onMove = { p, _ -> arm.aim(back(p), show.snap); trail += Triple(clock * 1000, p.x / d, p.y / d) },
        onUp = { p, tapped -> arm.held = false; if (tapped) { val e = px(arm.elbow); val b = balls.filter { !it.got }.minByOrNull { (px(it.at) - p).getDistance() }?.takeIf { (px(it.at) - p).getDistance() < 24 * d }; if (b != null) arm.aim(b.at) else if ((p - e).getDistance() < 24 * d) { arm.flip(); sounds.pop() } else arm.aim(back(p), show.snap) } else { hint = stage.hand(trail).most == Drag.STUCK } })) { val u = density; flour.tick
        planks(table, u); clipRect(table.left, table.top, table.right, table.bottom) { drawImage(flour.image, o - mid); val s = o; val hp = px(arm.hand); val e = px(arm.elbow)
            if (show.reached) { for (r in listOf(arm.lo, arm.hi)) drawCircle(Hue.brass, r * k, o, style = Stroke(1.8f * u, pathEffect = dots(6 * u, 6 * u))) }
            for (b in balls) if (!b.got) { val p = px(b.at); if (b.missed) { val q = px(P.polar(if (b.v > arm.hi) arm.hi.toDouble() else arm.lo.toDouble(), atan2(b.at.y, b.at.x) * 180 / PI)); drawLine(Hue.tomatoDeep, p, q, 2.6f * u, StrokeCap.Round, dots(1 * u, 5 * u)) }; if (guess != null && b.v in guess) { drawCircle(Hue.tomato.copy(alpha = 0.18f), 19 * u, p); drawCircle(Hue.tomatoDeep, 19 * u, p, style = Stroke(2.6f * u)) }; marble(p, 7.6f * u, b.color, u); if (guess != null && b.v in guess) { val c = p + Offset(14 * u, -14 * u); drawCircle(Hue.tomatoDeep, 7 * u, c); for (z in -1..1 step 2) drawLine(Color.White, c - Offset(3 * u, 3f * z * u), c + Offset(3 * u, 3f * z * u), 2 * u, StrokeCap.Round) } }
            val sp = spare(arm.a.toDouble(), arm.b.toDouble(), arm.r); if (show.fill && sp > 0.02) drawPath(pathOf(listOf(s, e, hp)), Hue.brass.copy(alpha = 0.55f)); val x = arm.r; val tie = abs(x - max(arm.a, arm.b)) < 0.08; val best = if (x > max(arm.a, arm.b)) 1 else if (arm.a > arm.b) 2 else 0; val c3 = listOf(s, e, hp)
            if (show.crown && sp > 0.02) { if (best == 1 || tie) halo(s, hp, u, wide = 26f); if (best != 1 || tie) halo(s, e, u, wide = 36f) }
            arm(s, e, hp, u, if (arm.strain != 0) 1f else 0f, arm.held); val away = ray(arm.out); if (show.tape) tape(s, hp, k, u)
            if (show.sizes) { /* Square to the first bar, on the side the elbow is; with the hand home on the shoulder there is no such side, and either will do. */ val off = upper(s, e).let { n -> if (n.x * away.x + n.y * away.y < -0.02f) -n else n }; stamp(set, "${arm.a}", (s + e) / 2f + off * (25 * u), u); val crowned = show.crown && sp > 0.02 && !tie; val at = mix(e, hp, if (!crowned) 0.5f else if (best == 1) 0.8f else 0.28f); val folded = arm.r < max(arm.a, arm.b); stamp(set, "${arm.b}", at + (unit((e + hp) / 2f - (s + e + hp) / 3f).takeIf { sp > 2 } ?: if (folded) -off else off) * (23 * u), u) }; if (show.tape && arm.r > 1.2) stamp(set, num(arm.r), (s + hp) / 2f - away * (22 * u), u, ground = Color(0xFFFFE08A))
            if (show.crown && sp > 0.02) { val mid = (s + e + hp) / 3f; for (i in if (tie) listOf(1, 2) else listOf(best)) { val v = c3[i]; val out = unit(v - mid); crown(v + out * (13 * u), out, u, if (tie) 0.8f else 1f); thread(v, c3[(i + 1) % 3], c3[(i + 2) % 3], u, Hue.cream); if (show.degrees) stamp(set, "${Math.round(facing(if (i == 1) x else max(arm.a, arm.b).toDouble(), if (i == 1) arm.a.toDouble() else min(arm.a, arm.b).toDouble(), if (i == 1) arm.b.toDouble() else x))}°", v + out * (46 * u), u, size = 14f) } }
            over(o, k, u) }
        if (guess != null) return@Canvas
        strip(strip, set, u); if (show.tape || show.reached) { val a = if (show.reached) arm.lo.toDouble() else arm.near; val b = if (show.reached) arm.hi.toDouble() else arm.far; band(strip, a, b, u, open = show.open); if (show.tape) { val q = strip.at(arm.r); drawPath(pathOf(listOf(q + Offset(0f, 2 * u), q + Offset(-7 * u, -11 * u), q + Offset(7 * u, -11 * u))), Hue.tomatoDeep) } }
        for (b in balls) { val q = strip.at(b.v.toDouble()); if (b.got) { val t = ease(b.fly); val p = mix(px(b.at), q, t) - Offset(0f, sin(t * PI).toFloat() * 50 * u); marble(p, 7.6f * u, b.color, u) } else if (b.missed) { for (z in -1..1 step 2) drawLine(Hue.tomatoDeep, q - Offset(6 * u, 6f * z * u), q + Offset(6 * u, 6f * z * u), 3.4f * u, StrokeCap.Round) } }
        if (hint) stamp(set, "It won't go further that way", Offset(w / 2, 22 * u), u, Color.White, Hue.tomatoDeep, 15f) }
    for (b in balls) if (!b.got) if (guess != null) org.navgurukul.geometry.kit.Spot("Marble ${b.v} away" + if (b.v in guess) ", you say it can't" else "", px(b.at)) { onGuess(b.v) } else QuietSpot("Marble ${b.v} away" + if (b.missed) ", out of reach" else "", px(b.at)) { if (!auto) arm.aim(b.at) }
    if (guess == null && !auto) QuietSpot("The elbow", px(arm.elbow)) { arm.flip() } }

private enum class Beat { BARS, GUESS, REACH, WIPE, TAPE, EASE, CROWN, STICKS, TWINS, LAST }

@Composable internal fun ReachWay(stage: Stage) { val rng = stage.rng; val deep = stage.depth; val sounds = LocalSounds.current; var beat by remember { mutableStateOf(if (deep >= 3) Beat.BARS else Beat.GUESS) }; val (a, b) = remember { if (deep == 1) 9 to 4 else if (deep == 2) listOf(9 to 4, 8 to 4, 9 to 5, 8 to 3).random(rng) else listOf(9 to 4, 7 to 3, 8 to 5, 7 to 4, 8 to 3, 9 to 6).random(rng) }; val from = remember { listOf(35.0, 145.0, 215.0, 325.0).random(rng) + rng.nextInt(-14, 15) }; val arm = remember { Arm(a, b, (abs(a - b) + a + b) / 2.0 + 1.4, from) }; val vs = remember { marbles(a, b) }; val q = remember { Third(a, b, Third.Ask.TAP, vs) }; /** Marbles so near the edge that this eye cannot be sure of them: either answer is honest. */ val unsure = remember { unsure(a, b, vs) { stage.slack(Sense.LENGTH, it.toDouble()) } };
    fun fair(cannot: Set<Int>) = honest(a, b, vs, cannot, unsure)
    var guess by remember { mutableStateOf(emptySet<Int>()) }
    var swept by remember { mutableStateOf(false) }; var auto by remember { mutableStateOf(false) }; var eased by remember { mutableIntStateOf(0) }; /** The end the tape was last at: 1 pulled straight, −1 folded. */ var side by remember { mutableIntStateOf(0) }; var jumped by remember { mutableStateOf(false) }; val last = remember { Make.third(rng, if (deep >= 3) Third.Ask.COUNT else if (deep == 2) Third.Ask.ENDS else Third.Ask.TAP, words = false, world = stage.world) }; LaunchedEffect(Unit) { stage.asked() }
    if (beat == Beat.LAST) { AskView(stage, last, "Done") { stage.done(Keep.reach.copy(example = "$a and $b: ${arm.lo} < x < ${arm.hi}")) }; return }
    if (beat == Beat.BARS) { val gone = remember { Bars(a - b, a + b) }; Gone(stage, gone) { arm.r = arm.hi.toDouble(); arm.th = from; beat = Beat.EASE }; return }
    if (beat == Beat.STICKS) { Rack(stage, a, b) { beat = if (deep >= 3) Beat.TWINS else Beat.LAST }; return }
    if (beat == Beat.TWINS) { Twins(stage) { beat = Beat.LAST }; return }
    BoxWithConstraints(Modifier.fillMaxSize()) { val balls = remember { strewn(vs, 13.0, 14.0, from, rng) }; val all = balls.all { it.got || it.missed }; val told = q.answer == Third.text(vs - guess); val atFar = arm.far > arm.hi - 0.06; val atNear = arm.near < arm.lo + 0.06
        val easing = arm.r; val calm = arm.goal.let { it == null || abs(it.first - easing) < 0.02 }; if (beat == Beat.EASE) LaunchedEffect(easing, calm) { if (easing > arm.hi - 0.05) side = 1 else if (easing < arm.lo + 0.05) side = -1; if (calm && side == 1 && eased and 1 == 0 && easing in arm.hi - 3.0..arm.hi - 0.6) { eased = eased or 1; sounds.good() }; if (calm && side == -1 && eased and 2 == 0 && easing in arm.lo + 0.6..arm.lo + 3.0) { eased = eased or 2; sounds.good() } }; val big = max(a, b)
        if (beat == Beat.CROWN) LaunchedEffect(easing > big + 0.08) { if (easing > big + 0.08) { jumped = true; sounds.pop() } }
        val say = when (beat) { Beat.GUESS -> if (deep == 1) "Tap every marble this robot 'can't' pick up." else "This robot's bars are $a and $b. Tap every marble it 'can't' pick up."
            Beat.REACH -> if (all) (if (told) "Just as you said. " else "") + "One lies too far away, and one too 'near'!" else if (arm.strain > 0) "Pulled 'straight'. This is as far as it goes." else if (arm.strain < 0) "Folded 'shut', and still it can't touch it." else "Now pull its 'hand' to each marble."
            Beat.WIPE -> if (swept) "A clean ring, with a 'hole' around its own shoulder." else "Wipe away 'all' the flour it can reach."
            Beat.TAPE -> if (atFar && atNear) "Straight, the bars 'add up'. Folded, one takes from the other." else if (atFar) "Straight: the bars lie end to end. Now make the tape its 'shortest'." else if (atNear) "Folded: one bar lies along the other. Now make the tape its 'longest'." else "Make the tape as 'long' as it goes, then as 'short' as it goes."
            Beat.EASE -> if (eased == 3) "The tape must stay 'between'. At the two ends there is no inside." else if (eased == 1) "One less, and there is an inside! Now start at ${arm.lo}, and go one 'more'." else if (eased == 2) "One more, and there is an inside! Now start at ${arm.hi}, and go one 'less'." else "At ${arm.hi} all three lie 'flat', with no inside. Ease back by 1."
            Beat.CROWN -> if (jumped) "It jumped! The widest corner is always 'opposite' the longest side." else "The crown marks the 'widest' corner. Pull the tape until it jumps."
            else -> "" }
        Place(say, Hue.kitchen, high = pad(rows = 1), pad = { when (beat) {
            Beat.GUESS -> Bar { if (guess.isEmpty()) Tab("It can reach them all") { stage.answered(q, Third.text(vs), fair(emptySet()), stage = 2); beat = Beat.REACH } else Go("That's my guess") { val g = Third.text(vs - guess); stage.answered(q, g, fair(guess), stage = 2); beat = Beat.REACH } }
            Beat.REACH -> Go("Wipe the table", all) { beat = Beat.WIPE }
            Beat.WIPE -> Bar { if (!swept) Tab("Sweep for me", enabled = !auto) { auto = true } else Go("How big is it?") { auto = false; arm.goal = null; if (arm.r > arm.hi - 0.3 || arm.r < arm.lo + 0.3) arm.r = (arm.lo + arm.hi) / 2.0; arm.near = arm.r; arm.far = arm.r; beat = Beat.TAPE } }
            Beat.TAPE -> { if (atFar || atNear) Bar { if (atFar) Sum("$a + $b = ${arm.hi}"); if (atNear) Sum("${max(a, b)} − ${min(a, b)} = ${arm.lo}") }; Bar { Step("−1", "Tape one shorter", arm.r > arm.lo + 0.01) { arm.long(ceil(arm.r - 1 - 1e-6)) }; if (atFar && atNear) Go("Go on") { arm.long(arm.hi.toDouble()); beat = Beat.EASE }; Step("+1", "Tape one longer", arm.r < arm.hi - 0.01) { arm.long(kotlin.math.floor(arm.r + 1 + 1e-6)) } } }
            Beat.EASE -> { if (eased == 3) Bar { Sum("${arm.lo} < " + (if (deep == 1) "tape" else "x") + " < ${arm.hi}") }; Bar { Step("−1", "Tape one shorter", arm.r > arm.lo + 0.01) { arm.long(ceil(arm.r - 1 - 1e-6)) }; if (eased == 1) Tab("Fold it to ${arm.lo}") { arm.long(arm.lo.toDouble()) } else if (eased == 2) Tab("Pull it to ${arm.hi}") { arm.long(arm.hi.toDouble()) } else if (eased == 3) Go("Go on") { if (deep >= 2) { arm.long(arm.lo + 1.0); beat = Beat.CROWN } else beat = Beat.LAST }; Step("+1", "Tape one longer", arm.r < arm.hi - 0.01) { arm.long(kotlin.math.floor(arm.r + 1 + 1e-6)) } } }
            Beat.CROWN -> Bar { Step("−1", "Tape one shorter", arm.r > arm.lo + 0.01) { arm.long(ceil(arm.r - 1 - 1e-6)) }; if (jumped) Go("Go on") { beat = Beat.STICKS }; Step("+1", "Tape one longer", arm.r < arm.hi - 0.01) { arm.long(kotlin.math.floor(arm.r + 1 + 1e-6)) } }.also { if (jumped) Tab("Enough for now") { beat = Beat.LAST } }
            else -> {} } }) {
            Table(arm, stage, if (beat <= Beat.WIPE) balls else emptyList(), Show(tape = beat >= Beat.TAPE, fill = beat >= Beat.EASE, crown = beat == Beat.CROWN, open = eased == 3, reached = beat >= Beat.EASE || beat == Beat.WIPE && swept, snap = beat >= Beat.TAPE, degrees = beat == Beat.CROWN && deep >= 3, sizes = beat != Beat.GUESS || deep > 1), a + b + 3, guess = guess.takeIf { beat == Beat.GUESS }, sweep = beat == Beat.WIPE && !swept, onSwept = { if (!swept) { swept = true; sounds.good() } }, auto = auto && !swept, clean = beat > Beat.WIPE, onGuess = { guess = if (it in guess) guess - it else guess + it; sounds.note(420.0, 50, 0.1f) }) } } }

/** The robot is gone: two sticks and a rack of thirds. Find one too short, one too long, and one that only lies flat. */
@Composable private fun Rack(stage: Stage, a: Int, b: Int, onDone: () -> Unit) { val lo = abs(a - b); val hi = a + b; val rack = remember { val rng = stage.rng; (listOf(rng.nextInt(1, lo), listOf(lo, hi).random(rng), hi + rng.nextInt(1, 4), (lo + 1 until max(a, b)).random(rng), (max(a, b) + 1 until hi).random(rng))).sorted() }; var at by remember { mutableStateOf<Int?>(null) }; val found = remember { mutableStateListOf<Int>() }; val tilt = remember { stage.pose().tilt * (if (stage.rng.nextBoolean()) 18 else -18) }; val set = rememberGeo(); val g by rememberRun(at, stage.still, 1700, at != null); val sizes = rack.map { listOf(a.toDouble(), b.toDouble(), it.toDouble()) }; val sounds = LocalSounds.current
    fun sort(x: Int) = if (x < lo) 0 else if (x > hi) 1 else if (x == lo || x == hi) 2 else 3
    val x = at; val say = when { found.size == 3 -> "Whichever is 'longest' must be shorter than the other two together."; x == null -> "Find a third stick too short, one too long, and one that falls 'flat'."; sort(x) == 3 -> "$x closes. Now one that 'doesn't'."; sort(x) == 0 -> "Too 'short': now the ${max(a, b)} is the longest, and the others can't reach."; sort(x) == 1 -> "Too 'long': the other two can't reach along it."; else -> "The tips only just touch: 'flat'." }
    Place(say, Hue.kitchen, high = pad(rows = 1), pad = { Bar { for ((i, w) in listOf("too short", "too long", "flat").withIndex()) Mark(w, i in found) }; if (found.size == 3) Bar { Sum(check(listOf(a, b, x!!))); Go("Go on", onClick = onDone) } else Bar { for (v in rack) Tab("$v", on = v == x, wide = 50.dp, says = "Third stick $v") { at = v; val s = sort(v); if (s < 3) { if (s !in found) found += s; sounds.thud() } else sounds.good() } } }) {
        Canvas(Modifier.fillMaxSize().testTag("rack").semantics { contentDescription = if (x == null) "Two sticks, $a and $b." else "Sticks of $a, $b and $x: " + if (closes(a, b, x)) "they close." else "they do not close." }) { val u = density; val whole = Rect(Offset.Zero, Size(size.width, size.height)); val most = sizes.minOf { Seat(it, whole, u, tilt, 40f).k } / u
            if (x == null) { val s = Seat(listOf(a.toDouble(), b.toDouble(), a + b - 1.0), whole, u, tilt, most); val l = scatterTwo(whole, a * s.k, b * s.k, tilt); loose(set, l, listOf(a * s.k, b * s.k), listOf("$a", "$b"), u) } else laying(set, Seat(listOf(a.toDouble(), b.toDouble(), x.toDouble()), whole, u, tilt, most), g, u) } } }
private fun scatterTwo(r: Rect, a: Float, b: Float, tilt: Double) = listOf(Lie(r.center - Offset(0f, 34f + r.height * 0.09f), tilt + 6), Lie(r.center + Offset(0f, 34f + r.height * 0.09f), tilt - 8)).also { check(a > 0 && b > 0) }
/** Something still to find, or found. */
@Composable internal fun Mark(text: String, on: Boolean) = org.navgurukul.geometry.kit.T((if (on) "✓ " else "") + text, org.navgurukul.geometry.kit.sans(androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp), if (on) Hue.tealDeep else Hue.pale, androidx.compose.ui.text.font.FontWeight.SemiBold), Modifier.markOn(on))

/** Two bars alike: folded shut, the hand comes home to its own shoulder, and the hole is gone. */
@Composable private fun Twins(stage: Stage, onDone: () -> Unit) { val n = remember { stage.rng.nextInt(5, 8) }; val arm = remember { Arm(n, n, n * 1.35, 130.0) }; val home = arm.near < 0.5; val sounds = LocalSounds.current; LaunchedEffect(home) { if (home) sounds.good() }
    Place(if (home) "The 'hole' is gone. Equal bars fold away to nothing: $n − $n = 0." else "Now the bars are 'equal'. How near its shoulder can the hand come?", Hue.kitchen, high = pad(1), pad = { if (home) Bar { Sum("0 < x < ${2 * n}"); Sum("a − b < x < a + b") }; Bar { Step("−1", "Tape one shorter", arm.r > 0.01) { arm.long(ceil(arm.r - 1 - 1e-6)) }; if (home) Go("Go on", onClick = onDone); Step("+1", "Tape one longer", arm.r < arm.hi - 0.01) { arm.long(kotlin.math.floor(arm.r + 1 + 1e-6)) } } }) { Table(arm, stage, emptyList(), Show(tape = true, fill = true, open = home, reached = home, snap = true), 2 * n + 2) } }
