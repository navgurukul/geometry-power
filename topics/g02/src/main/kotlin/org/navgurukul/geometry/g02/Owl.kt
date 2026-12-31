package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

/** A pond at night. */
private object Pond { val ground = Brush.verticalGradient(listOf(Color(0xFF123A3A), Color(0xFF071B22))); val water = Color(0xFF0D2E33); val ripple = Color(0xFF1E4C50); val pad = Color(0xFF2F7A4B); val vein = Color(0xFF256340); val moon = Color(0xFFFFF3C9)
    val frog = Color(0xFF9BE15D); val dark = Color(0xFF3F7A22); val owl = Color(0xFF8A5A3B); val wing = Color(0xFF6B432A); val face = Color(0xFFF3DFC1); val eye = Color(0xFFFFB92E); val card = Color(0xFFFCF6E6); val over = Color(0xFFFF7D8E) }

/** Clockwise from straight ahead, as a direction on the screen. */
private fun up(cw: Double) = 90 - cw
private fun up(cw: Int) = 90.0 - cw

private val SHAPE = Path()
/** The owl from above. Its body never moves; its head has turned [neck] degrees clockwise. */
private fun DrawScope.owl(c: Offset, u: Float, neck: Double, shake: Float) {
    drawOval(Color(0x44000000), c + Offset(-27 * u, -14 * u), Size(54 * u, 62 * u)); drawPath(SHAPE.apply { rewind(); moveTo(c.x - 9 * u, c.y + 40 * u); lineTo(c.x, c.y + 58 * u); lineTo(c.x + 9 * u, c.y + 40 * u); close() }, Pond.wing)
    drawOval(Pond.owl, c + Offset(-24 * u, -16 * u), Size(48 * u, 60 * u)); for (x in listOf(-1f, 1f)) drawOval(Pond.wing, c + Offset(x * 19 * u - 8 * u, -6 * u), Size(16 * u, 46 * u)); for (i in 0..2) for (x in listOf(-1f, 0f, 1f)) drawCircle(Pond.face.copy(alpha = 0.35f), 1.6f * u, c + Offset(x * 7 * u, (18 + i * 8) * u))
    rotate(neck.toFloat() + shake, c) { for (x in listOf(-1f, 1f)) drawPath(SHAPE.apply { rewind(); moveTo(c.x + x * 9 * u, c.y - 17 * u); lineTo(c.x + x * 20 * u, c.y - 27 * u); lineTo(c.x + x * 21 * u, c.y - 8 * u); close() }, Pond.wing)
        drawCircle(Pond.owl, 23 * u, c); drawOval(Pond.face, c + Offset(-19 * u, -22 * u), Size(38 * u, 27 * u)); for (x in listOf(-1f, 1f)) { val e = c + Offset(x * 9 * u, -10 * u); drawCircle(Pond.eye, 7.5f * u, e); drawCircle(Color(0xFF1A1210), 4 * u, e + Offset(0f, -1.6f * u)); drawCircle(Color.White, 1.3f * u, e + Offset(-1.4f * u, -3.2f * u)) }
        drawPath(SHAPE.apply { rewind(); moveTo(c.x - 3.6f * u, c.y - 17 * u); lineTo(c.x, c.y - 27 * u); lineTo(c.x + 3.6f * u, c.y - 17 * u); close() }, Color(0xFFE28A2B)) } }
/** A frog on its leaf, looking at the owl. */
private fun DrawScope.frog(at: Offset, dir: Double, u: Float, alpha: Float) { if (alpha < 0.02f) return; rotate((-(dir + 180)).toFloat(), at) { fun Color.a() = copy(alpha = alpha)
    for (y in listOf(-1f, 1f)) { drawLine(Pond.dark.a(), at + Offset(-7 * u, y * 5 * u), at + Offset(-1 * u, y * 12 * u), 4 * u, StrokeCap.Round); drawLine(Pond.dark.a(), at + Offset(5 * u, y * 5 * u), at + Offset(9 * u, y * 10 * u), 3 * u, StrokeCap.Round) }
    drawOval(Pond.frog.a(), at + Offset(-10 * u, -8 * u), Size(20 * u, 16 * u)); for (y in listOf(-1f, 1f)) { drawCircle(Pond.frog.a(), 4 * u, at + Offset(6.5f * u, y * 5 * u)); drawCircle(Color.White.a(), 2.8f * u, at + Offset(7.2f * u, y * 5 * u)); drawCircle(Hue.ink.a(), 1.5f * u, at + Offset(8 * u, y * 5 * u)) } } }

private enum class Hunt { LOOK, LOUD, PLAN, RUN, WON }

/** Quiet Owl: read each frog's turn, then find the quiet way round for a neck that cannot go on for ever. */
@Composable
internal fun QuietOwl(stage: Stage) {
    val start = remember { (1 + stage.level() * 5).roundToInt().coerceIn(1, if (stage.novice > 0.7) 2 else 6) }; var grade by remember { mutableIntStateOf(start) }; var round by remember { mutableIntStateOf(0) }
    val slack = remember(round) { stage.slack(Sense.ANGLE, 90.0) }; val night = remember(round) { Night.make(stage.rng, grade, slack) }
    androidx.compose.runtime.key(round) { OneNight(stage, night, slack, round) { clean -> if (clean) grade = (grade + 1).coerceAtMost(6); round++ } }
}

@Composable
private fun OneNight(stage: Stage, night: Night, slack: Double, round: Int, onNext: (Boolean) -> Unit) {
    val still = stage.still; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current; val n = night.calls.size
    // Every card shows its true turn, but tilted, with arms and arcs that have nothing to do with how big the turn is.
    val cards = remember { night.calls.map { k -> val a = 26 + stage.rng.nextInt(16); Corner(k, a, (a * (0.32 + 0.3 * stage.rng.nextDouble())).roundToInt(), way = -1).sat(stage.pose(), stage.rng).copy(a = a) } }
    var hunt by remember { mutableStateOf(Hunt.LOOK) }; var i by remember { mutableIntStateOf(0) }; val neck = rememberSpin(0.0, still); val necks = remember { mutableStateListOf<Int>() }; val plan = remember { mutableStateListOf<Int>() }
    var laid by remember { mutableStateOf(false) }; var missed by remember { mutableStateOf(false) }; var tried by remember { mutableStateOf(false) }; var helped by remember { mutableIntStateOf(0) }; var stop by remember { mutableStateOf(false) }; var clean by remember { mutableStateOf(true) }; var stuck by remember { mutableIntStateOf(-1) }; val shake = rememberGlide(still); var fled by remember { mutableStateOf(false) }; var flips by remember { mutableIntStateOf(0) }
    val step = if (night.posts) 30 else 5
    val before = if (necks.isEmpty()) 0 else necks.last(); val last = if (i == 0) 0 else night.places[i - 1]
    val spent = Night.cost(necks) ; val used = spent + abs(neck.at - before)
    val lim = Night.STOP.toDouble()
    val hard = stage.gap(Sense.ANGLE, 90.0) > 30 || stage.offersTracing

    fun croak(k: Int) { sounds.note(listOf(146.8, 164.8, 196.0, 220.0, 246.9)[k % 5], 160); sounds.pop() }
    fun won() { hunt = Hunt.WON; sounds.good() }
    fun found(at: Int) { necks += at; neck.set(at.toDouble()); croak(i); buzz(); laid = false; missed = false; tried = false; helped = 0; stop = false
        if (night.ribbon != null && Night.cost(necks) > night.ribbon) { plan.clear(); plan += necks; hunt = Hunt.LOUD; fled = true; clean = false; sounds.thud(); return }
        if (necks.size == n) won() else { i++; stage.asked() } }
    fun look() { val k = night.calls[i]; val p = Call(last, k, night.posts); val at = neck.at; val truth = night.places[i]; val off = stepFrom(at, truth.toDouble())
        val ok = if (night.posts) abs(off) < 1 else if (!tried) stage.estimated(Sense.ANGLE, k + stepFrom(truth.toDouble(), at).let { if (abs(it) > 90) 90.0 else it }, k.toDouble()) else abs(off) <= slack
        val fine = if (night.posts) ok else abs(off) <= slack.coerceAtLeast(3.0) || ok
        if (!tried) stage.tell(p, if (fine) p.answer else p.read(at, slack), look = if (i in night.words) null else cards[i].look(), hints = helped, turned = apart(up(last), cards[i].s), correct = fine)
        tried = true
        if (fine) found((at + off).roundToInt()) else { missed = true; laid = true; clean = false; sounds.thud(); shake.set(0.0); shake.run(700); neck.to(before.toDouble()) } }
    fun nudge(d: Int) { val to = (((neck.at / step).roundToInt() + d) * step).toDouble(); stop = abs(to) > lim; neck.set(to.coerceIn(-lim, lim)); missed = false }
    /** To the post at [p]: the nearer way that the neck allows, and the other way when the owl looks there already. */
    fun face(p: Int) { val ways = Night.necks(p); val now = neck.at.roundToInt(); val to = if (now in ways) ways.firstOrNull { it != now } else ways.minBy { abs(it - now) }; missed = false; if (to == null) stop = true else { stop = false; neck.walk(to.toDouble(), 1200) } }
    /** Only the turns whose cards were read are planned: the others are still to be read. [i] is the turn that the pond shows. */
    fun replan() { hunt = Hunt.PLAN; flips = 0; necks.clear(); i = plan.size - 1; stuck = -1; fled = false; neck.to(0.0) }
    fun flip(k: Int) { val ways = Night.necks(night.places[k]); stuck = -1; i = k; if (ways.size == 2) { plan[k] = ways.first { it != plan[k] }; flips++; buzz() } else { stuck = k; sounds.thud() } }
    fun run(k: Int = 0) { if (k == 0) { hunt = Hunt.RUN; necks.clear(); i = 0; neck.set(0.0) }
        // The quiet beginning is behind them. If cards are left, the hunt goes on from here.
        if (k == plan.size) { if (k == n) won() else { hunt = Hunt.LOOK; i = k; stage.asked() }; return }; i = k; neck.walk(plan[k].toDouble(), 1500) { necks += plan[k]; croak(k); if (Night.cost(necks) > (night.ribbon ?: Int.MAX_VALUE)) { hunt = Hunt.LOUD; fled = true; sounds.thud() } else run(k + 1) } }
    val planned = Night.cost(plan); val fits = planned <= (night.ribbon ?: Int.MAX_VALUE)

    val say = when (hunt) {
        Hunt.LOOK -> if (stop) "An owl's neck stops here. Go the other way." else if (missed) "Nobody there. The card starts at the ${if (i == 0) "white line" else "last frog"}: follow its arc." else if (i == 0 && round == 0) "Each card shows how far 'clockwise' the next frog is. Look at frog 1." else if (i == 0) (if (night.posts) "A new night. Look at frog 1." else "No leaves to help tonight. Look at frog 1.") else if (round == 0 && i == 1 && night.ribbon != null) "Frog 2's turn starts at 'frog 1'. Turning uses up the ribbon." else if (round == 0 && i == 2) "Frog 3's turn starts at frog 2. You may go 'backwards' too." else "Frog ${i + 1} calls. Its turn starts at 'frog $i'."
        Hunt.LOUD -> "The ribbon ran out, and the frogs heard the owl."
        Hunt.PLAN -> if (stuck >= 0) "Turn ${stuck + 1} has no other way. The neck would stop." else if (fits) "This plan fits the ribbon. Try it." else if (flips >= 6) "Try turn ${plan.indices.first { plan[it] != night.best[it] } + 1} the other way." else "The ribbon is too short. Tap a turn to 'change' it."
        Hunt.RUN -> "Quietly now."
        Hunt.WON -> if (night.ribbon == null) (if (clean) "Both frogs found. Next night they listen, so turn 'little'." else "Both frogs found. The next night brings two new ones.") else "All $n frogs, and nobody heard a thing." }
    Place(say, Pond.ground, light = true, pad = {
        when (hunt) {
            Hunt.LOOK -> { if ((hard || missed || !tried && helped > 0) && !laid) Slip("Lay the card on the ring", size = 16f) { laid = true; helped = 1 }
                Bar { TurnButton(true, light = true) { nudge(-1) }; Go("Look here", !neck.busy && abs(neck.at - before) > 2, true) { look() }; TurnButton(false, light = true) { nudge(1) } } }
            Hunt.LOUD -> Go("Change the plan", light = true) { replan() }
            Hunt.PLAN -> { Bar(gap = 7.dp) { for (k in plan.indices) { val by = plan[k] - (if (k == 0) 0 else plan[k - 1]); Press({ flip(k) }, Modifier.size(58.dp, 58.dp).semantics { contentDescription = "Turn ${k + 1} goes ${if (by > 0) "clockwise" else "anticlockwise"}. Change it" }, color = if (stuck == k) Color(0xFFFFD3DA) else Pond.card, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
                    Canvas(Modifier.size(50.dp)) { val c = Offset(size.width / 2, size.height * 0.5f); val from = up(if (k == 0) 0 else plan[k - 1]); wedge(c, 15.dp.toPx(), from, -by.toDouble(), Hue.turn.copy(alpha = 0.4f)); turnArc(c, 15.dp.toPx(), from, -by.toDouble(), Hue.deep, 3.dp); geo(set, "${k + 1}", c, display(13.sp, Hue.ink)) } } } }
                Go("Try this plan", fits, true) { run() } }
            Hunt.RUN -> Go("Try this plan", false, true) {}
            Hunt.WON -> Bar { Slip("Stop for now") { stage.done(Keepsake("The same place can be reached by two turns. Together they make a 'full turn'.", example = "The quiet owl: ${Night.steps(night.places).joinToString(", ") { nameOf(it)!!.word }}.")) }; Go("Next night", light = true) { onNext(clean) } } }
    }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val ch = 92 * d; val rh = if (night.ribbon == null) 6 * d else 34 * d
        val side = min(W - 8 * d, H - ch - rh - 8 * d); val u = side / 324f; val c = Offset(W / 2, ch + 6 * d + side / 2 + ((H - ch - rh - 8 * d - side) / 2).coerceAtLeast(0f)); val R = 134 * u
        val big = 88 * d; val gap = 6 * d; val sm = min(54 * d, (W - 24 * d - big - gap * (n - 1)) / (n - 1).coerceAtLeast(1)); val rowW = big + sm * (n - 1) + gap * (n - 1)
        fun box(k: Int): Pair<Offset, Float> { val x = (W - rowW) / 2 + (if (k <= i) k * (sm + gap) else (k - 1) * (sm + gap) + big + gap); return if (k == i) Offset(x, 2 * d) to big else Offset(x, 2 * d + big - sm) to sm }
        // The cards have a layer of their own: they stay as they are while the owl turns.
        Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(with(dens) { ch.toDp() }).graphicsLayer()) {
            for (k in 0 until n) { val (o, s) = box(k); val past = k < i || hunt == Hunt.WON; drawRoundRect(if (past) Pond.card.copy(alpha = 0.45f) else Pond.card, o, Size(s, s), CornerRadius(12 * d)); if (k == i && hunt == Hunt.LOOK) drawRoundRect(Hue.turn, o, Size(s, s), CornerRadius(12 * d), style = Stroke(3 * d))
                val m = o + Offset(s / 2, s / 2); if (k in night.words) { val t = words(night.calls[k]); val st = sans(if (k == i) 15.sp else 11.sp, Hue.ink, FontWeight.Bold); val lh = (if (k == i) 19 else 13) * d; t.forEachIndexed { j, x -> geo(set, x, m + Offset(0f, (j - (t.size - 1) / 2f) * lh), st) } }
                else { val q = cards[k]; val z = scaleFor(listOf(q), s - (if (k == i) 18 else 12) * d, s - (if (k == i) 18 else 12) * d, d * (if (k == i) 1.6f else 0.9f)); corner(q.centred(m, z), q, z, alpha = if (past) 0.6f else 1f, pen = if (k == i) 1f else 0.62f) }
                geo(set, "${k + 1}", o + Offset(9 * d, 10 * d), sans(12.sp, Hue.soft, FontWeight.Bold)) } }
        val moon = remember(c, R) { Brush.radialGradient(listOf(Pond.moon.copy(alpha = 0.34f), Pond.moon.copy(alpha = 0.04f)), c, R + 20 * u) }
        Canvas(Modifier.fillMaxSize().semantics { shows(night); contentDescription = "An owl in the middle of a pond. " + if (hunt == Hunt.PLAN) (if (fits) "The plan fits the ribbon." else "The plan is too long for the ribbon.") else "Card ${i + 1} says: turn ${nameOf(night.calls[i])!!.word}." }) {
            // The pond.
            drawCircle(Pond.water, R + 22 * u, c); for (r in listOf(0.55f, 0.8f, 1.13f)) drawCircle(Pond.ripple, R * r, c, style = Stroke(1.3f * d)); if (!night.posts) drawCircle(Pond.ripple, R, c, style = Stroke(20 * u))
            if (night.posts) for (k in 0 until 12) { val p = c + ray(up(k * 30)) * R; rotate(k * 30f, p) { drawArc(Pond.pad, -70f, 320f, true, p - Offset(16 * u, 16 * u), Size(32 * u, 32 * u)); drawLine(Pond.vein, p, p + Offset(0f, 12 * u), 1.5f * u) }; drawCircle(Pond.vein, 3f * u, p) }
            val prev = if (hunt == Hunt.PLAN) (if (i == 0) 0 else plan[i - 1]) else before; val from = up(if (hunt == Hunt.PLAN) prev else last); val dir = up(neck.at)
            // Moonlight where the owl looks.
            drawArc(moon, (-dir - 9).toFloat(), 18f, true, c - Offset(R + 20 * u, R + 20 * u), Size(2 * R + 40 * u, 2 * R + 40 * u))
            // While the night is planned, the pond shows the turn that was tapped last.
            if (hunt != Hunt.WON) { val to = if (hunt == Hunt.PLAN) plan[i].toDouble() else neck.at; val turn = -(to - prev); wedge(c, 58 * u, from, turn, Hue.turn.copy(alpha = 0.28f)); drawLine(Hue.chalk, c, c + ray(from) * (R - 18 * u), 2.5f * d, StrokeCap.Round); drawCircle(Hue.chalk, 4 * d, c + ray(from) * (R - 18 * u)); drawLine(ON_DARK.end, c, c + ray(up(to)) * (R - 18 * u), 4.5f * d, StrokeCap.Round); turnArc(c, 58 * u, from, turn, Hue.turn, 3.5.dp)
                if (laid && hunt == Hunt.LOOK) { val k = night.calls[i].toDouble(); turnArc(c, 88 * u, from, -k, Pond.card, 5.dp); dots(c, c + ray(from - k) * (R - 18 * u), Pond.card, 4 * d) } }
            // How far the neck has twisted, and where it stops.
            if (abs(neck.at) > 150) { val stopAt = up(if (neck.at > 0) 270 else -270); val a = c + ray(stopAt) * 34f * u; val b = c + ray(stopAt) * 50f * u; drawLine(Pond.over, a, b, 5 * d, StrokeCap.Round) }
            turnArc(c, 41 * u, 90.0, -neck.at, Pond.owl.copy(alpha = 0.9f), 3.dp, head = false)
            owl(c, u, neck.at, if (shake.busy) kotlin.math.sin(shake.at * 25f) * 12f * (1 - shake.at) else 0f)
            val seen = when (hunt) { Hunt.PLAN, Hunt.RUN -> plan.size; Hunt.WON -> n; else -> necks.size }
            for (k in 0 until seen) { val p = c + ray(up(night.places[k])) * R; val here = k < necks.size || hunt == Hunt.WON; if (!night.posts) drawCircle(Pond.pad, 17 * u, p); frog(p, up(night.places[k]), 1.15f * u, if (fled) 0.12f else if (here) 1f else 0.4f); tag(set, "${k + 1}", c + ray(up(night.places[k])) * (R + 21 * u), if (here && !fled) Pond.frog else Hue.soft, W) }
            // The ribbon: how much turning the night can take.
            if (night.ribbon != null) { val y = H - rh + 12 * d; val full = W - 40 * d; val plans = hunt == Hunt.PLAN; val used = if (plans) planned.toDouble() else used; val wide = plans || hunt == Hunt.LOUD; val most = maxOf(night.ribbon.toDouble(), if (wide) used else 0.0); val px = (full / most).toFloat(); val x0 = 20 * d; val hh = 16 * d; val w0 = night.ribbon * px
                drawRoundRect(Color(0x33FFFFFF), Offset(x0, y), Size(w0, hh), CornerRadius(5 * d)); val gone = min(used, night.ribbon.toDouble()).toFloat() * px; if (gone > 1) drawRoundRect(Hue.turn, Offset(x0, y), Size(gone, hh), CornerRadius(5 * d))
                if (used > night.ribbon + 0.5) { val x = x0 + w0; drawRect(Pond.over, Offset(if (wide) x else x0 + w0 - 10 * d, y - 3 * d), Size(if (wide) ((used - night.ribbon) * px).toFloat() else 10 * d, hh + 6 * d)) }
                if (night.posts) for (k in 1 until night.ribbon / 30) drawLine(Color(0xAA071B22), Offset(x0 + k * 30 * px, y), Offset(x0 + k * 30 * px, y + hh), 1.5f * d)
                // Each planned turn takes its own piece, with its number.
                if (plans) { var a = 0; var at = 0; for (k in plan.indices) { val by = abs(plan[k] - at); at = plan[k]; val x = x0 + a * px; if (k > 0) drawLine(Hue.ink, Offset(x, y - 4 * d), Offset(x, y + hh + 4 * d), 3 * d); if (by * px > 14 * d) geo(set, "${k + 1}", Offset(x + by * px / 2, y + hh / 2), sans(12.sp, Hue.ink, FontWeight.Bold)); a += by } } } }
        if (hunt == Hunt.LOOK) { val hot = with(dens) { (side).toDp() }
            androidx.compose.foundation.layout.Box(Modifier.align(Alignment.TopStart).offset { androidx.compose.ui.unit.IntOffset((c.x - side / 2).roundToInt(), (c.y - side / 2).roundToInt()) }.size(hot).testTag("pond").finger(
                onDown = { p -> if (neck.busy && missed) false else { (p - Offset(side / 2, side / 2)).getDistance().let { it < side * 0.56f }.also { if (it) { neck.hold(); missed = false; stop = false } } } },
                onMove = { p, by -> val was = neck.at; val m = Offset(side / 2, side / 2); val t = -turned(m, p - by, p, 20 * u); neck.by(t, -lim, lim); if (neck.at == was && abs(was) >= lim - 0.01 && abs(t) > 0.5) { if (!stop) buzz(); stop = true } else if (abs(neck.at) < lim - 4) stop = false },
                onUp = { p, tapped -> val o = p - Offset(side / 2, side / 2); if (tapped && o.getDistance() > 60 * u) { val cw = (90 - dirOf(o)).let { ((it % 360) + 360) % 360 }; if (night.posts) face((cw / 30).roundToInt() % 12 * 30) else face(cw.roundToInt() / 5 * 5 % 360) } else neck.settle(step.toDouble(), -lim, lim) }))
            if (night.posts) Here { for (k in 0 until 12) Hush(if (k == 0) "Leaf straight ahead" else "Leaf $k", c + ray(up(k * 30)) * R, 40.dp) { face(k * 30) } } }
    }
}
/** A call in words. */
private fun words(k: Int) = when (k) { 90 -> listOf("a right", "angle"); 180 -> listOf("a straight", "angle"); else -> listOf("three right", "angles") }
