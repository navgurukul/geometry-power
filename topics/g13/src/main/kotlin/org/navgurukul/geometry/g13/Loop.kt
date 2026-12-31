package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.roundToInt

// Draw any loop. A bead runs along it, an arrow copies the way the bead faces, and winds a ribbon as it turns. However wild the loop, the ribbon is wound a whole number of times.

private val INKY = Color(0xFF3A2413); private val RIBBON = Color(0xFFCB1F4E); private val RIBBON_DARK = Color(0xFF7D0E2E)
private enum class Order { TELL, AGAIN, ANY, TWICE, NONE, HALF, STAR, ASK }
/** Someone who has drawn many loops first says what a loop will do before the bead has run. */
private fun ordersFor(depth: Int) = when { depth >= 4 -> listOf(Order.TELL, Order.AGAIN, Order.TWICE, Order.HALF, Order.STAR, Order.ASK); depth == 3 -> listOf(Order.ANY, Order.TWICE, Order.NONE, Order.HALF, Order.STAR, Order.ASK); else -> listOf(Order.ANY, Order.TWICE, Order.NONE, Order.HALF, Order.ASK) }
private fun turnsSaid(n: Int) = when (n) { 0 -> "not at all"; 1 -> "once"; 2 -> "twice"; else -> "$n times" }

@Composable
internal fun LoopWay(stage: Stage) { val orders = remember { ordersFor(stage.depth) }; var order by remember { mutableStateOf(orders[0]) }
    if (order == Order.ASK) { val q = remember { Make.catching(Bug.GROWS, Fam.TURN, stage.rng, stage.level(), stage.world) }; AskView(stage, q) { stage.done(Keep.home("Any loop winds a ribbon a whole number of times.")) } }
    else androidx.compose.runtime.key(order) { LoopOrder(stage, order) { order = orders[orders.indexOf(order) + 1] } } }

@Composable
private fun LoopOrder(stage: Stage, order: Order, next: () -> Unit) {
    // The star at the end: five tips and two full turns, or deeper eight tips and three.
    val tips = if (stage.depth >= 4) 8 else 5; val skip = if (tips == 8) 3 else 2; val each = 360 * skip / tips
    // To foretell: first curls inside, then a loop that seems wild and is not, or one whose curls lie outside.
    val tell = order == Order.TELL || order == Order.AGAIN; val wild = remember { if (order == Order.TELL) listOf(3, 4).random(stage.rng) else if (order == Order.AGAIN) listOf(1, -2, -3).random(stage.rng) else 0 }; var bet by remember { mutableIntStateOf(-1) }; val goal = if (stage.depth >= 4) 3 else 2; var misses by remember { mutableIntStateOf(0) }
    val raw = remember { mutableStateListOf<P>() }; var track by remember { mutableStateOf(if (order == Order.STAR) Track(star(tips, skip).map { it * 2.3 }) else if (tell) Track(curled(wild).turnedBy(stage.rng.nextDouble() * 360).map { P(it.x, it.y * 0.88) * 2.3 }) else null) }; var gone by remember { mutableFloatStateOf(if (order == Order.STAR && stage.still) 1f else 0f) }; var runs by remember { mutableIntStateOf(0) }; var open by remember { mutableStateOf(false) }; var cant by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var tip by remember { mutableStateOf<Int?>(null) }
    // Ready loops are there from the start only for the first order. Later the learner draws, or asks for them.
    var ready by remember { mutableStateOf(order == Order.ANY || order == Order.HALF) }
    val sounds = LocalSounds.current; val awake = rememberAwake(); var last by remember { mutableIntStateOf(0) }
    val t = track; val over = t != null && gone >= 1f; val whole = t?.let { abs(it.whole) }
    fun run(x: Track) { track = x; open = false; last = 0; awake.stir(); if (stage.still) { gone = 1f; runs++ } else gone = 0f }
    val time = rememberFrames(!stage.still, awake) { dt -> val x = track; if (x != null && gone < 1f && (!tell || bet >= 0)) { awake.stir(); gone = (gone + dt / (if (order == Order.STAR) 6.5f else 3.6f)).coerceAtMost(1f); val w = (abs(x.turned(gone * x.long)) / 360 + 0.02).toInt(); if (w > last) { last = w; sounds.note(440.0 * w, 200, 0.2f) }; if (gone >= 1f) { runs++; if (x.whole == 0) sounds.thud() } } }
    val met = over && when (order) { Order.ANY -> true; Order.TWICE -> whole == goal; Order.NONE -> whole == 0; Order.HALF -> cant; Order.STAR -> tip == each; else -> true }
    fun turnsWell(n: Int) = turnsSaid(n).replaceFirstChar { it.uppercase() }
    val say = when { open -> "Bring your line 'home', to where it began."; tell && bet < 0 -> if (order == Order.TELL) "The bead has not run yet. How often will the ribbon 'wind'?" else "And this one? Say how often, before the bead runs."; t != null && !over -> "The arrow turns as the bead turns, and 'winds' the ribbon."
        order == Order.TELL -> (if (bet == whole) "Yes, '${turnsSaid(whole!!)}'" else "It wound '${turnsSaid(whole!!)}'") + ": one for the big loop, one for each 'curl'."
        order == Order.AGAIN -> if (wild == 1) (if (bet == 1) "Yes, once" else "Only once") + ". Its bends to and fro 'cancel': one turn is left." else "${turnsWell(whole!!)}, the 'other' way. Each curl outside takes one turn back."
        order == Order.STAR -> if (!over) "" else if (tip != each && misses >= 2) "${360 * skip}°, shared by $tips equal turns. How big is 'one'?" else if (tip == null) "${inWords(tips).replaceFirstChar { it.uppercase() }} tips, and the ribbon wound '${turnsSaid(skip)}'. How far is each turn?" else if (tip == each) "Yes. $tips turns of $each° make ${360 * skip}°: '${inWords(skip)}' full turns." else if (tip == 360 / tips) "$tips × $tip° is only 'one' full turn. This ribbon wound ${turnsSaid(skip)}." else "$tips × $tip° = ${tips * tip!!}°. The ribbon says '${360 * skip}°'."
        order == Order.HALF && cant -> "Right. Home, it must face as it 'started': only whole turns."
        !over -> when (order) { Order.ANY -> "Draw any loop, and bring it 'home'. How often will the ribbon wind?"; Order.TWICE -> if (goal == 3) "Now draw a loop yourself that winds the ribbon '3 times'." else "Now draw a loop that winds the ribbon 'twice'."; Order.NONE -> "Now a loop that leaves 'no' ribbon wound at all."; else -> "And 'half' a turn? Draw a loop that does it, or say that nobody can." }
        order == Order.ANY -> if (whole == 1) "It wound 'once': one full turn. Would another loop do more?" else if (whole == 0) "What it wound, it 'unwound' again. Would another loop do more?" else "It wound '${turnsSaid(whole!!)}', and stopped exactly on a full turn."
        met && order == Order.TWICE -> "${turnsWell(goal)}: ${inWords(goal)} full turns, and 'home'."; met -> "Nothing left. It turned as much one way as the 'other'."; order == Order.TWICE -> "That wound it ${turnsSaid(whole!!)}. ${if (runs < 2) "What must the line do 'before' it is home?" else if (goal == 3) "Try 'two' small curls inside the big one." else "Try a small curl 'inside' the big one."}"
        order == Order.NONE -> "That wound it ${turnsSaid(whole!!)}. ${if (runs < 2) "How could it 'unwind'?" else "Try crossing over, like an '8'."}"; else -> (if (whole == 0) "Nothing is wound, and" else "It wound ${turnsSaid(whole!!)}, with") + " no half. Is there a loop that 'can'?" }
    Deck(say, Ground.OIL, pad = {
        if (order == Order.STAR) { if (over && tip != each) Typing(typed, "°", { typed = it }) { tip = it; if (it == each) sounds.good() else { sounds.thud(); misses++; typed = "" } } else if (over) { Sum("$tips × $each° = ${360 * skip}° = $skip × 360°"); Go("Go on", onClick = next) } }
        else if (tell) { if (bet < 0) Bar { for (b in 0..4) Tab("$b", says = turnsWell(b), wide = 56.dp) { bet = b; awake.stir(); if (stage.still) { gone = 1f; runs++ } } } else Go("Go on", over, next) }
        else { if (!cant && !ready) Tab("Show me some loops") { ready = true } else if (!cant) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (r in Ready.entries - Ready.STAR - (if (order == Order.TWICE && goal == 3) Ready.BEAN else Ready.TWIN)) Thumb(r) { raw.clear(); run(Track(r.points().map { it * 2.3 })) } }
            if (order == Order.HALF && !cant) Tab("Nobody can") { cant = true; sounds.good(); if (track == null) { track = Track(Ready.BEAN.points().map { it * 2.3 }); gone = 1f } } else Go("Go on", met, next) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val set = rememberGeo(); val d = androidx.compose.ui.platform.LocalDensity.current.density; val h = constraints.maxHeight.toFloat(); val w = constraints.maxWidth.toFloat(); val low = 128 * d; val k = ((h - low - 26 * d) / 236).coerceIn(0.6f * d, 1.25f * d); val v = remember(h, w) { View(Offset(w / 2, (h - low) / 2 + 4 * d), P.O, k) }; val line = remember(t, v) { t?.let { pathOf(it.ps.map(v::at)) } }; val ghost = remember(v) { Ready.BEAN.points().map { v.at(it * 1.7) } }
            fun lift() { val ps = raw.toList(); if (ps.size < 4) { raw.clear(); return }; val far = reach(ps.filterIndexed { i, _ -> i % (ps.size / 40 + 1) == 0 }); val l = loop(ps); if (far < 40 || l.size < 10) { raw.clear(); return }; if ((ps.first() far ps.last()) > maxOf(34.0, 0.3 * far)) { open = true; sounds.pop(); return }; raw.clear(); run(Track(l)) }
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) { cloth(density) }
            Canvas(Modifier.fillMaxSize().graphicsLayer { }.testTag("loop").wakes(awake).semantics { contentDescription = if (tell && bet < 0) (if (wild == 1) "A loop that waves in and out, and never crosses itself" else if (wild > 1) "A big loop with ${wild - 1} curls inside" else "A big loop with ${1 - wild} curls outside") else if (over) "The ribbon is wound ${turnsSaid(whole!!)}" else "A place to draw a loop" }
                .finger(onDown = { o -> val free = order != Order.STAR && !tell && !cant && o.y < h - low * 0.75f; if (free) { track = null; open = false; raw.clear(); raw += v.back(o) }; free }, onMove = { o, _ -> val p = v.back(o); if (raw.isNotEmpty() && (raw.last() far p) > 3) raw += p }, onUp = { _, _ -> lift() })) { val u = d
                val x = track; if (raw.isNotEmpty()) { drawPath(pathOf(raw.map(v::at), false), INKY.copy(alpha = if (open) 0.45f else 1f), style = Stroke(5 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); val s = v.at(raw[0]); drawCircle(RIBBON, 7 * u, s); if (open) { drawCircle(RIBBON, 15 * u + 2 * u * kotlin.math.sin(time.value * 5), s, style = Stroke(2 * u)); drawLine(RIBBON, v.at(raw.last()), s, 2 * u, StrokeCap.Round, dashes(u)) } }
                else if (x == null) { val e = ghost; drawPath(pathOf(e), INKY.copy(alpha = 0.16f), style = Stroke(4 * u, pathEffect = dashes(u, 9f, 9f), cap = StrokeCap.Round)); val a = (time.value * 0.13f) % 1f; if (!stage.still && order == Order.ANY) drawCircle(INKY.copy(alpha = 0.35f), 11 * u, e[(a * e.size).toInt().coerceIn(0, e.size - 1)]) }
                if (x != null && line != null) { drawPath(line, INKY, style = Stroke(5.5f * u, join = StrokeJoin.Round)); drawPath(line, Color(0xFF8A5B32), style = Stroke(1.6f * u, join = StrokeJoin.Round)); drawCircle(Color.White, 4 * u, v.at(x.ps[0])); val a = gone.toDouble() * x.long; bead(v.at(x.place(a)), x.first + x.turned(a), u) }
                spool(Offset(w / 2, h - low / 2 + 2 * u), x?.first ?: 90.0, x?.turned(gone.toDouble() * x.long) ?: 0.0, u, set, over, x != null) } } } }

/** A patterned oilcloth: small crosses, very faint. */
private fun DrawScope.cloth(u: Float) { val s = 34 * u; var y = s / 2; var row = 0; while (y < size.height) { var x = if (row % 2 == 0) s / 2 else s; while (x < size.width) { for (a in listOf(0.0, 90.0)) drawLine(Color(0xFFE2A72E).copy(alpha = 0.32f), Offset(x, y) - ray(a) * (3.4f * u), Offset(x, y) + ray(a) * (3.4f * u), 1.6f * u, StrokeCap.Round); x += s }; y += s * 0.8f; row++ } }
private fun DrawScope.bead(c: Offset, head: Double, u: Float) { drawCircle(Color(0x44000000), 12 * u, c + Offset(1.5f * u, 3 * u)); arrowTo(c, c + ray(head) * (27 * u), u, RIBBON_DARK, 4f); drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7D9C), RIBBON), c - Offset(3 * u, 4 * u), 13 * u), 11 * u, c); drawCircle(RIBBON_DARK, 11 * u, c, style = Stroke(1.5f * u)) }
/** The pinned arrow and what it has wound so far. Wound the other way, the ribbon is striped. */
private fun DrawScope.spool(c: Offset, first: Double, turned: Double, u: Float, set: GeoSetter, over: Boolean, on: Boolean) { val base = 54 * u; drawCircle(Color(0x33000000), base, c + Offset(0f, 4 * u)); drawCircle(Brush.radialGradient(listOf(Color(0xFFF1CF97), Color(0xFFCB9550)), c, base), base, c); drawCircle(Color(0xFF7A4E1E), base, c, style = Stroke(2.4f * u)); for (r in listOf(0.55f, 0.8f)) drawCircle(Color(0xFFA9712F).copy(alpha = 0.35f), base * r, c, style = Stroke(1.2f * u))
    drawLine(INKY.copy(alpha = 0.55f), c, c + ray(first) * base, 1.6f * u, StrokeCap.Round, dashes(u, 4f, 4f)); val n = (abs(turned) / 6).toInt() + 1; fun at(i: Int): Offset { val a = turned * i / n; return c + ray(first + a) * ((15 + 9.5f * (abs(a) / 360).toFloat().coerceAtMost(3.8f)) * u) }
    if (abs(turned) > 1) { val p = pathOf(List(n + 1) { at(it) }, false); drawPath(p, RIBBON_DARK, style = Stroke(8.6f * u)); drawPath(p, RIBBON, style = Stroke(6.4f * u)); if (turned < 0) drawPath(p, Color.White.copy(alpha = 0.8f), style = Stroke(6.4f * u, pathEffect = dashes(u, 2.5f, 5f))); drawCircle(RIBBON_DARK, 4.6f * u, at(n)) }
    if (on) arrowTo(c - ray(first + turned) * (12 * u), c + ray(first + turned) * (46 * u), u, INKY, 4.6f); drawCircle(INKY, 5.5f * u, c); drawCircle(Color(0xFFF7E3B5), 2.4f * u, c)
    if (on) { val now = abs(turned).roundToInt(); val turns = now / 360; stamp(set, "$now°", c + Offset(-base - 40 * u, 0f), u, size = 17f); if (over) stamp(set, if (turns == 1) "1 turn" else "$turns turns", c + Offset(base + 42 * u, 0f), u, RIBBON_DARK, size = 17f) } }
@Composable private fun Thumb(r: Ready, onClick: () -> Unit) = Press(onClick, Modifier.size(62.dp, 52.dp).semantics { contentDescription = "Try ${r.says}" }, shape = RoundedCornerShape(15.dp), border = Color(0x33000000)) { Canvas(Modifier.size(62.dp, 52.dp)) { val v = View.fit(r.points(), Rect(Offset.Zero, size), 11 * density); drawPath(pathOf(r.points().map(v::at)), INKY, style = Stroke(2.6f * density, join = StrokeJoin.Round)) } }
