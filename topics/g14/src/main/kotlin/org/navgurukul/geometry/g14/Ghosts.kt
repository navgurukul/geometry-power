package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// "Say it until one ghost is left": an exact mover in a dark room. Each thing you leave unsaid leaves ghosts of where the furniture could end up.

/** What has been said so far. Null is unsaid. [way]: for a slide 0 right, 1 up, 2 left, 3 down; for a spin 1 anticlockwise, −1 clockwise. */
internal data class Said(val spin: Boolean, val much: Int? = null, val way: Int? = null, val pin: P? = null) {
    val full get() = much != null && (way != null || spin && much == 180) && (!spin || pin != null)
    /** Every place the furniture could end up, as moves; a fair handful of them when there is no end to them. */
    fun ends(pins: List<P>): List<Move> = if (!spin) (when { much != null && way != null -> listOf(Move.slide(Order.STEP[way] * much.toDouble())); much != null -> List(16) { Move.slide(P.polar(much.toDouble(), 22.5 * it)) }; way != null -> List(5) { Move.slide(Order.STEP[way] * (it + 1.0)) }
            else -> List(18) { Move.slide(P.polar(1.6 + 3.2 * ((it * 7) % 18) / 18.0, 137.5 * it)) } })
        else { val ps = if (pin != null) listOf(pin) else pins; val ds = when { much == 180 -> listOf(180.0); much != null -> listOfNotNull(90.0.takeIf { way != -1 }, (-90.0).takeIf { way != 1 }); else -> (1..11).map { 30.0 * it } }
            ps.flatMapIndexed { i, p -> if (pin == null && much == null) listOf(Move.spin(p, ds[(i * 5) % ds.size])) else ds.map { Move.spin(p, it) } } }
}

private val SPAN = Span(P(-5.6, -5.6), P(5.6, 5.6))
/** A cupboard from above, two squares wide and one deep; its doors are on the low side. */
internal fun cupboard(c: P) = listOf(c + P(-1, -0.5), c + P(1, -0.5), c + P(1, 0.5), c + P(-1, 0.5))
internal fun DrawScope.furniture(plot: Plot, c: P, m: Move, body: Color, front: Color, line: Color, alpha: Float = 1f, full: Boolean = true, dash: Boolean = false) = moved(plot, m) { val u = plot.scale; val o = plot.at(c); val r = androidx.compose.ui.geometry.CornerRadius(u * 0.12f); val a = o - Offset(u, u / 2); val e = if (dash) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())) else null
    if (full) { drawRoundRect(body.dim(alpha), a, Size(2 * u, u), r); drawRoundRect(front.dim(alpha), a + Offset(0f, u * 0.72f), Size(2 * u, u * 0.28f), r) }
    drawRoundRect(line.dim(alpha), a, Size(2 * u, u), r, style = Stroke((if (dash) 3f else 1.6f).dp.toPx(), pathEffect = e))
    // An arrow head at the doors: this side is the front.
    val w = (if (dash) 3f else 2f).dp.toPx(); val tip = Offset(o.x, o.y + u * 0.9f); for (s in SIDES) drawLine(line.dim(alpha), Offset(o.x + s * u * 0.26f, o.y + u * 0.62f), tip, w, StrokeCap.Round) }
private val SIDES = floatArrayOf(-1f, 1f)

private enum class Fixed(val word: String) { LAMP("the lamp"), PLANT("the plant"), STOOL("the stool") }
private fun DrawScope.fixed(plot: Plot, c: P, f: Fixed, on: Boolean) { val o = plot.at(c); val r = plot.scale * 0.42f; if (on) { drawCircle(Color(0xFFFFD27A).copy(alpha = 0.30f), r * 2.1f, o); drawCircle(Color(0xFFFFD27A), r * 1.55f, o, style = Stroke(2.5.dp.toPx())) }
    when (f) { Fixed.LAMP -> { drawCircle(Brush.radialGradient(listOf(Color(0xAAFFE9A8), Color(0x00FFE9A8)), o, r * 4), r * 4, o); drawCircle(Color(0xFFFFE08A), r, o); drawCircle(Color(0xFFB98A2C), r, o, style = Stroke(2.dp.toPx())); drawCircle(Color(0xFFB98A2C), r * 0.28f, o) }
        Fixed.PLANT -> { drawCircle(Color(0xFF9A4F34), r * 0.8f, o); for (i in 0..6) { val d = P.polar(1.0, 51.0 * i + 12); drawLine(if (i % 2 == 0) Color(0xFF58B27A) else Color(0xFF3D8F62), o, o + Offset(d.x.toFloat(), -d.y.toFloat()) * r * 1.15f, r * 0.42f, StrokeCap.Round) } }
        Fixed.STOOL -> { drawCircle(Color(0xFFC46A9A), r, o); drawCircle(Color(0xFFE79BC1), r * 0.72f, o); for (i in 0..3) { val d = P.polar(1.0, 90.0 * i + 45); drawLine(Color(0xFF8C3F69), o, o + Offset(d.x.toFloat(), -d.y.toFloat()) * r * 0.72f, 1.5.dp.toPx()) } } } }
private fun DrawScope.nightRoom(plot: Plot) { drawRect(Brush.verticalGradient(listOf(Color(0xFF2B2A63), Color(0xFF232252)))); val s = plot.seen(Rect(Offset.Zero, size)); var x = Math.floor(s.lo.x) - 0.5; while (x < s.hi.x + 1) { val a = plot.at(P(x, 0.0)).x; drawLine(Color(0x1FFFFFFF), Offset(a, 0f), Offset(a, size.height), 1.dp.toPx()); x += 1 }; var y = Math.floor(s.lo.y) - 0.5; while (y < s.hi.y + 1) { val a = plot.at(P(0.0, y)).y; drawLine(Color(0x1FFFFFFF), Offset(0f, a), Offset(size.width, a), 1.dp.toPx()); y += 1 }
    // Moonlight through a window.
    val w = size.width; for (i in 0..1) drawPath(Path().apply { val l = w * (0.56f + 0.2f * i); moveTo(l, 0f); lineTo(l + w * 0.17f, 0f); lineTo(l + w * 0.02f, size.height * 0.62f); lineTo(l - w * 0.17f, size.height * 0.62f); close() }, Brush.verticalGradient(listOf(Color(0x2EDCE4FF), Color(0x05DCE4FF)))) }
private val GHOST = Color(0xFFCFE0FF); private val OAK = Color(0xFFD08A3E); private val OAK2 = Color(0xFFF2B768)

/** One room: where the cupboard stands, three things that could hold the pin, and the place it should go to. */
internal class Room3(val at: P, val pins: List<P>, val goal: Said) { val many: List<P> = pins + List(11) { i -> P.polar(1.2 + (i * 5 % 11) * 0.27, 137.5 * i) + at * 0.4 }; val end: Move get() = goal.ends(pins).single()
    companion object { private fun inside(ps: List<P>) = ps.all { abs(it.x) <= 5.3 && abs(it.y) <= 5.0 }
        fun slide(rng: Random): Room3 { while (true) { val at = P(rng.nextInt(-2, 3), rng.nextInt(-2, 3)); val w = rng.nextInt(4); val d = rng.nextInt(2, 5); if (inside(shift(cupboard(at), Order.STEP[w] * d.toDouble()))) return Room3(at, emptyList(), Said(false, d, w)) } }
        fun spin(rng: Random, half: Boolean): Room3 { repeat(20000) { val at = P(rng.nextInt(-2, 3), rng.nextInt(-2, 3)); val ps = List(3) { at + P(rng.nextInt(-3, 4), rng.nextInt(-3, 4)) }; val box = cupboard(at)
            if (ps.toSet().size < 3 || ps.any { p -> (p far at) < 1.4 || abs(p.y - at.y) < 1 && abs(p.x - at.x) < 2 || ps.any { it != p && (it far p) < 2.2 } } || ps.any { p -> listOf(90.0, -90.0, 180.0).any { d -> !inside(Move.spin(p, d).apply(box)) } }) return@repeat
            val g = Said(true, if (half) 180 else 90, if (half) null else if (rng.nextBoolean()) 1 else -1, ps.random(rng)); val e = g.ends(ps).single().apply(at); if (ps.any { (it far e) < 1.3 } || (e far at) < 2) return@repeat; return Room3(at, ps, g) }
            return Room3(P(0, 0), listOf(P(2, 2), P(-2, 1), P(1, -2)), Said(true, if (half) 180 else 90, if (half) null else 1, P(2, 2))) } } }

@Composable
internal fun LastGhost(stage: Stage) { var n by remember { mutableIntStateOf(0) }; val thing = remember { furniture(stage.world.pick(stage.rng, listOf(Life.BUILD, Life.COOKING, Life.MUSIC, Life.SHOP, Life.SCIENCE, Life.ART, Life.MONEY))) }
    key(n) { when (n) { 0 -> if (stage.depth >= 3) Unsaid(stage, thing) { n++ } else SayIt(stage, thing, remember { Room3.slide(stage.rng) }, 0) { n++ }; 1 -> SayIt(stage, thing, remember { Room3.spin(stage.rng, false) }, 1) { n++ }; 2 -> SayIt(stage, thing, remember { Room3.spin(stage.rng, true) }, 2) { n++ }; else -> Bets(stage, thing) { stage.done(Keepsake("To slide it, say how far and which way. To spin it, say how much, which way round, and round which point.", "", "Every ghost left in the room was something nobody had said.")) } } } }

// ------------------------------------------------------------------------------------------------ what did nobody say?

/** All was said but one thing, and here are the ghosts it left. */
internal enum class Gap(val words: String, val spin: Boolean) { FAR("How far it goes", false), WAY("Which way", false), ROUND("Which way", true), MUCH("How much it turns", true), PIN("Round what", true);
    companion object { /** What can be picked. "Which way" is one thing to say, for a slide and for a spin. */ val ALL = listOf(FAR, WAY, MUCH, PIN).map { it.words } } }
internal class Silent(val gap: Gap, val at: P, val pins: List<P>, val said: Said, many: List<P>) { val ends = said.ends(many)
    companion object { fun make(gap: Gap, rng: Random): Silent { if (!gap.spin) { val w = rng.nextInt(4); return if (gap == Gap.FAR) Silent(gap, Order.STEP[w] * -2.5, emptyList(), Said(false, way = w), emptyList()) else Silent(gap, P.O, emptyList(), Said(false, much = rng.nextInt(2, 5)), emptyList()) }
        val r = Room3.spin(rng, false); val g = r.goal; return Silent(gap, r.at, r.pins, when (gap) { Gap.ROUND -> g.copy(way = null); Gap.MUCH -> g.copy(much = null); else -> g.copy(pin = null) }, r.many) } } }

/** The other way round: the ghosts are there already, and their places tell what the mover never heard. */
@Composable
private fun Unsaid(stage: Stage, thing: String, onNext: () -> Unit) { val t = Hue.room; val sounds = LocalSounds.current; val all = remember { val r = stage.rng; listOf(if (r.nextBoolean()) Gap.FAR else Gap.WAY, Gap.PIN, if (r.nextInt(3) > 0) Gap.ROUND else Gap.MUCH).shuffled(r).map { Silent.make(it, r) }.also { stage.asked() } }; var n by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }
    val q = all[n]; val g = q.gap; val ok = said == g.words; val awake = rememberAwake(); val time = rememberFrames(on = !stage.still && said == null, awake = awake); val pin = q.said.pin; val lamp = pin?.let { Fixed.entries[q.pins.indexOf(it)].word }
    fun say(x: String) { if (said != null) return; said = x; stage.answered(Told("enough-said", 0.6, g.words), x, guess = 0.25, stage = 3); if (x == g.words) sounds.good() else sounds.pop() }
    val yes = if (ok) "Yes: nobody" else "Nobody"
    Place(t, if (said == null) "One thing was 'not said', so each ghost guessed it. What was it?" else when (g) { Gap.FAR -> "$yes said 'how far', so they stand in one row."; Gap.WAY -> "$yes said 'which way', so they stand in a ring."; Gap.ROUND -> "$yes said 'which way' round: one went each way."; Gap.MUCH -> "$yes said 'how much' to turn, so they stand all round $lamp."; Gap.PIN -> "$yes said round 'what'. They all face one way, but stand anywhere." }, "", pad = {
        if (said == null) { Line(8) { for (w in Gap.ALL.take(2)) Card(w) { say(w) } }; Line(8) { for (w in Gap.ALL.drop(2)) Card(w) { say(w) } } } else Go(t, "Next") { if (n < all.size - 1) { n++; said = null; awake.stir(); stage.asked() } else onNext() } }, low = 109) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), SPAN) }
        Backdrop { nightRoom(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A dark room from above, with ${q.ends.size} ghosts of the $thing"; shows(Seen("UNSAID$n", plot::at, q, said)) }.wakes(awake)) { val p = Plot(plot.rect, plot.bounds); val now = time.value; val gold = Color(0xFFFFD27A).copy(alpha = 0.75f)
            for ((i, c) in q.pins.withIndex()) fixed(p, c, Fixed.entries[i], said != null && pin == c)
            if (said != null) when (g) { Gap.FAR -> { val d = Order.STEP[q.said.way!!]; arrow(p, q.at, q.at + d * 5.0, gold, 3.dp) }; Gap.WAY -> arc(p, Circle(q.at, q.said.much!!.toDouble()), 0.0, 360.0, gold, 2.dp, dash = true); Gap.PIN -> {}; else -> { val c = Circle(pin!!, pin far q.at); arc(p, c, (q.at - pin).dir, if (g == Gap.MUCH) 360.0 else 90.0, gold, 2.dp, dash = true); if (g == Gap.ROUND) arc(p, c, (q.at - pin).dir, -90.0, gold, 2.dp, dash = true) } }
            for ((i, e) in q.ends.withIndex()) furniture(p, q.at, e, GHOST, Color.White, Color.White, (if (q.ends.size > 12) 0.32f else 0.46f) + if (said == null) 0.09f * sin(now * 2.2f + i * 1.7f) else 0.06f); furniture(p, q.at, Move.STAY, OAK, OAK2, OAK2) } } }

// ------------------------------------------------------------------------------------------------ say it all

@Composable
private fun SayIt(stage: Stage, thing: String, room: Room3, round: Int, onNext: () -> Unit) { val t = Hue.room; val sounds = LocalSounds.current; val spin = room.goal.spin; var said by remember { mutableStateOf(Said(spin)) }; val k = rememberEase(0.0, stage.still); var act by remember { mutableStateOf<Move?>(null) }; var phase by remember { mutableStateOf("SAY") }; var alone by remember { mutableStateOf(false) }
    val ends = said.ends(room.many); val home = ends.size == 1 && ends[0].same(room.end); val awake = rememberAwake(); val time = rememberFrames(on = !stage.still && ends.size > 1 && phase == "SAY", awake = awake)
    fun tell(s: Said) { if (phase == "MISS") { phase = "SAY"; act = null; k.set(0.0) }; if (phase != "SAY") return; val was = said.ends(room.many).size; said = s; val now = s.ends(room.many).size; awake.stir(); if (now != was) sounds.note(if (now == 1) 784.0 else 523.0 - 8.0 * now, 160) }
    fun go() { val m = if (ends.size == 1) ends[0] else ends.filter { !it.same(room.end) }.random(stage.rng); alone = ends.size == 1; act = m; phase = "GO"; k.set(0.0); k.go(1.0, 1100) { phase = if (alone && m.same(room.end)) "HOME" else "MISS"; if (phase == "HOME") sounds.good() else sounds.thud() } }
    val gap = when { !spin && said.much == null -> "how far"; said.way == null && said.much != 180 -> "which way" + if (spin) " round" else ""; spin && said.much == null -> "how much"; spin && said.pin == null -> "round what"; else -> "" }
    val task = when (phase) { "HOME" -> when (round) { 0 -> "'One' ghost, so one place. How far and which way: that says it all."; 1 -> "The turn says which way it 'faces'. The pin says where it 'stands'."; else -> "A half turn: 'both' ways round end in the same place." }
        "MISS" -> if (alone) "Just as you said, but not the 'dotted' place." else "You never said '$gap', so he chose."; "GO" -> "He does exactly what you said..."
        else -> if (said == Said(spin)) (if (round == 0) "This mover does 'only' what you say." else if (round == 1) (if (stage.depth >= 3) "Now 'you' tell him what to do, with nothing unsaid." else "Now he must 'turn' it. What must you say this time?") else "One more: now it must face the 'other' way.") else if (ends.size == 1) (if (home) "'One' ghost left, on the dotted place." else "'One' ghost left. Is it the right one?") else if (ends.size == 2) "'Two' ghosts, facing opposite ways. What is still unsaid?" else if (spin && said.pin == null && said.much != null) (if (said.way != null || said.much == 180) "Now all 'face' the same way. But they stand everywhere." else "They face 'two' ways, and stand everywhere.") else "It could go to so 'many' places. What is still unsaid?" }
    val under = when (phase) { "SAY" -> if (said == Said(spin) && (round != 1 || stage.depth >= 3)) "Get the $thing to the dotted place." else ""; "HOME" -> if (round == 2) "So nobody has to say which." else ""; else -> "" }
    Place(t, task, under, pad = {
        if (phase != "HOME") { if (!spin) { Line { for (d in 2..4) Card("$d squares", picked = said.much == d, size = 16) { tell(said.copy(much = if (said.much == d) null else d)) } }; Line { for ((w, i) in listOf(2 to Icon.LEFT, 1 to Icon.UP, 3 to Icon.DOWN, 0 to Icon.RIGHT)) Way(Order.WAYS[w], i, said.way == w) { tell(said.copy(way = if (said.way == w) null else w)) } } }
            else { Line(7) { for ((d, w) in listOf(90 to "quarter", 180 to "half")) Card(if (stage.degrees && stage.depth >= 3) "$d°" else w, picked = said.much == d, size = 16) { tell(said.copy(much = if (said.much == d) null else d)) }; Way("Turn anticlockwise", Icon.ANTI, said.way == 1) { tell(said.copy(way = if (said.way == 1) null else 1)) }; Way("Turn clockwise", Icon.CLOCK, said.way == -1) { tell(said.copy(way = if (said.way == -1) null else -1)) } }
                Line(7) { for (f in Fixed.entries) Card(f.word, picked = said.pin == room.pins[f.ordinal], size = 16) { tell(said.copy(pin = if (said.pin == room.pins[f.ordinal]) null else room.pins[f.ordinal])) } } } }
        Go(t, if (phase == "HOME") "Next" else "Do it", phase == "HOME" || phase == "SAY" && said != Said(spin)) { if (phase == "HOME") onNext() else go() } }, low = 170) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), SPAN) }
        Backdrop { nightRoom(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A dark room from above, with ${if (ends.size > 2) "many ghosts" else if (ends.size == 2) "two ghosts" else "one ghost"} of the $thing"; shows(Seen("$phase$round", plot::at, room, ends.size)) }.wakes(awake).finger(onDown = { phase == "SAY" || phase == "MISS" }, onUp = { o, tap -> val p = plot.back(o); val i = room.pins.indexOfFirst { (it far p) < 0.8 }; if (tap && i >= 0) tell(said.copy(pin = if (said.pin == room.pins[i]) null else room.pins[i])) })) { val p = Plot(plot.rect, plot.bounds); val now = time.value
            for ((i, q) in room.pins.withIndex()) fixed(p, q, Fixed.entries[i], said.pin == q)
            furniture(p, room.at, room.end, Color.Transparent, Color.Transparent, Color(0xFFFFD27A), full = false, dash = true)
            val m = act; if (phase == "SAY") { for ((i, e) in ends.withIndex()) furniture(p, room.at, e, GHOST, Color.White, Color.White, if (ends.size == 1) 0.72f else (if (ends.size > 12) 0.30f else 0.42f) + 0.09f * sin(now * 2.2f + i * 1.7f)) }
            val go = m?.let { if (it.centre != null) Move.spin(it.centre!!, short(it.turn) * k.v) else Move.slide(it.step * k.v) } ?: Move.STAY
            if (m != null) { furniture(p, room.at, Move.STAY, Color.Transparent, Color.Transparent, GHOST.copy(alpha = 0.5f), full = false); m.centre?.let { c -> if (k.v > 0.02) arc(p, Circle(c, c far room.at), (room.at - c).dir, short(m.turn) * k.v, Color(0xFFFFD27A).copy(alpha = 0.7f), 2.dp, dash = true) } ?: if (k.v > 0.1) arrow(p, room.at, go.apply(room.at), Color(0xFFFFD27A), 2.5.dp) else Unit }
            furniture(p, room.at, go, OAK, OAK2, OAK2) } } }
/** A way to go or to turn, as a picture. */
@Composable internal fun Way(says: String, icon: Icon, on: Boolean, onTap: () -> Unit) = org.navgurukul.geometry.kit.Press(onTap, Modifier.semantics { contentDescription = says }, color = if (on) Color(0xFFFFE9B0) else Color(0xFFFFFEFA), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), border = if (on) Hue.film else Color(0x22000000), borderWidth = if (on) 2.5.dp else 1.dp) {
    Canvas(Modifier.size(50.dp)) { icon(icon, Color(0xFF241A1C), 10.dp.toPx()) } }

// ------------------------------------------------------------------------------------------------ how many ghosts?

@Composable
private fun Bets(stage: Stage, thing: String, onNext: () -> Unit) { val t = Hue.room; val sounds = LocalSounds.current; val orders = remember { val r = stage.rng; listOf(Order(true, 90, null), Order(true, 180, null), if (r.nextBoolean()) Order(false, r.nextInt(2, 5), null) else Order(true, 90, if (r.nextBoolean()) 1 else -1, pin = false), Order(false, r.nextInt(2, 5), r.nextInt(4))).shuffled(r).take(3) }
    var n by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<String?>(null) }; val room = remember { Room3.spin(stage.rng, false) }; val o = orders[n]; val q = EnoughSaid(o, true, "", thing); val said = Said(o.spin, o.much, o.way, room.pins[0].takeIf { o.spin && o.pin }); val ends = said.ends(room.many); val awake = rememberAwake(); val time = rememberFrames(on = !stage.still && bet != null && ends.size > 1, awake = awake)
    /** It stands in the middle for a slide, so that no ghost of it is out of sight. */
    val at = if (o.spin) room.at else P.O
    fun say(x: String) { if (bet != null) return; bet = x; awake.stir(); stage.answered(q, x, guess = 0.33, stage = 2); if (x == q.answer) sounds.good() else sounds.pop() }
    val order = o.words(thing).replace("the pin", "the lamp"); val why = when { o.places == 2 -> "'Two': once clockwise, once the other way."; o.places == 1 && o.much == 180 && o.way == null -> "'One': a half turn ends there, whichever way round."; o.places == 1 -> "'One', for nothing is left unsaid."; o.spin -> "'Many': all face one way, but nobody said round 'what'."; else -> "'Many': he heard how far, but not 'which way'." }
    Place(t, if (bet == null) "\"$order\"".replace('"', '\u201D').replaceFirst('\u201D', '\u201C') else why, if (bet == null) "In how many places could it end up?" else if (bet == q.answer) "Just as you said." else "Here they are.", pad = {
        if (bet == null) Line(8) { for ((a, w) in listOf("1" to "One", "2" to "Two", EnoughSaid.MANY to "Many")) Card(w, size = 19) { say(a) } } else Go(t, if (n < orders.size - 1) "Next order" else "Keep this") { if (n < orders.size - 1) { n++; bet = null; stage.asked() } else onNext() } }, low = 60) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), SPAN) }
        Backdrop { nightRoom(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A dark room from above"; shows(Seen("BET", plot::at, q, ends.map { it.apply(at) })) }.wakes(awake)) { val p = Plot(plot.rect, plot.bounds); val now = time.value; if (o.spin) fixed(p, room.pins[0], Fixed.LAMP, o.pin)
            if (bet != null) for ((i, e) in ends.withIndex()) furniture(p, at, e, GHOST, Color.White, Color.White, if (ends.size == 1) 0.72f else (if (ends.size > 12) 0.30f else 0.42f) + 0.09f * sin(now * 2.2f + i * 1.7f)); furniture(p, at, Move.STAY, OAK, OAK2, OAK2) } } }
