package org.navgurukul.geometry.g11

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Stage
import kotlin.math.abs
import kotlin.random.Random

/**
 * What someone orders from the lantern maker: names it must have, names it must not have, and perhaps something about the sticks. [won] is said when it is made, or when it is said
 * that nobody can. [hint] points at the sticks. [wrong]: what a wrong rule would say to it.
 */
internal class Order(val say: String, val yes: List<Kind>, val no: List<Kind>, val won: String, val hint: String, val wrong: Map<String, String> = emptyMap(), val same: Boolean = false, val on: Boolean = false) {
    fun fits(s: Sticks) = yes.all { it in s.names } && no.none { it in s.names } && (!same || s.same) && (!on || s.squareOn)
    /** What fits, among all that these sticks can make; empty when nobody can make it. */
    val ways: List<Sticks> by lazy { ALL.filter(::fits) }
    /** Why this one is not what was ordered. */
    fun lack(s: Sticks): String { val t = top(s.names); return if (same && !s.same) "These sticks are not 'equally long' yet." else if (on && !s.squareOn) "These sticks do not cross 'square-on' yet." else yes.firstOrNull { it !in s.names }?.let { "This is ${t.quoted}, and no '${it.say}' yet." } ?: "This is ${no.first { it in s.names }.quoted} too." }
    companion object {
        /** One of each sort that the bench can make when red is always cut in half. */
        val ALL = listOf(90.0, 62.0).flatMap { t -> listOf(240.0, 170.0).flatMap { r -> listOf(0.5, 0.3).map { g -> Sticks(turn = t, reach = r, gold = g) } } }
        const val NOBODY = "nobody can make it"
        private val OPEN = listOf(
            Order("a 'kite', but no 'rhombus'", listOf(Kind.KITE), listOf(Kind.RHOMBUS), "A 'kite', and no 'rhombus': only 'one' stick is cut in half.", "Cross them square-on, and slide the knot."),
            Order("a 'parallelogram', but no 'rectangle' and no 'rhombus'", listOf(Kind.PARALLELOGRAM), listOf(Kind.RECTANGLE, Kind.RHOMBUS), "A 'parallelogram', and no more: both sticks are cut in half.", "Cut both sticks in half, and no more."),
            Order("'equal' sticks, 'square-on', but no 'square'", emptyList(), listOf(Kind.SQUARE), "Equal and square-on, and no 'square': not both are cut in half.", "Make them equal and square-on. Then slide the knot.", mapOf(Bug.STICKS to NOBODY, Bug.CROSS to NOBODY), same = true, on = true))
        private val BOTH = listOf(
            Order("a 'rhombus' that is a 'rectangle' too", listOf(Kind.RHOMBUS, Kind.RECTANGLE), emptyList(), "It is a 'square'. A 'square' is a 'rhombus' and a 'rectangle'.", "Keep every promise of both.", mapOf(Bug.EXCLUDE to NOBODY)),
            Order("a 'kite' that is a 'rectangle' too", listOf(Kind.KITE, Kind.RECTANGLE), emptyList(), "It is a 'square'. A 'square' is a 'kite' and a 'rectangle'.", "Keep every promise of both.", mapOf(Bug.EXCLUDE to NOBODY)))
        private val NEVER = listOf(
            Order("a 'rhombus', but no 'parallelogram'", listOf(Kind.RHOMBUS), listOf(Kind.PARALLELOGRAM), "Nobody can: every 'rhombus' is a 'parallelogram' too.", "Make a rhombus. Can that name fall?", mapOf(Bug.EXCLUDE to "a rhombus")),
            Order("a 'rectangle', but no 'parallelogram'", listOf(Kind.RECTANGLE), listOf(Kind.PARALLELOGRAM), "Nobody can: every 'rectangle' is a 'parallelogram' too.", "Make a rectangle. Can that name fall?", mapOf(Bug.EXCLUDE to "a rectangle", Bug.LEAN to "a rectangle")),
            Order("a 'square', but no 'kite'", listOf(Kind.SQUARE), listOf(Kind.KITE), "Nobody can: every 'square' is a 'kite' too.", "Make a square. Can that name fall?", mapOf(Bug.EXCLUDE to "a square")))
        val EVERY = OPEN + BOTH + NEVER
        /** Three orders: one to warm up, then one that only a square fills and one that nobody can fill, either first. */
        fun deal(rng: Random) = listOf(OPEN.random(rng)) + listOf(BOTH.random(rng), NEVER.random(rng)).shuffled(rng)
    }
}

/** Lanterns to order, with the names hidden until one is handed over. Then the sticks go, and only their lines are left. */
@Composable internal fun ToOrder(stage: Stage) { val slope = remember { stage.slope() }; val orders = remember { Order.deal(stage.rng) }; var n by remember { mutableIntStateOf(0) }; val start = remember { Sticks(turn = 62.0, reach = 170.0, gold = 0.32) }; val hands = rememberHands(start); val sound = LocalSounds.current
    /** What was handed over or said last, and whether that ended this order. */ var given by remember { mutableStateOf("") }; var ended by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var word by remember { mutableStateOf("") }
    LaunchedEffect(n) { stage.asked() }; if (n == orders.size) { ThreeSwitches(stage, slope, hands); return }
    val o = orders[n]; val can = o.ways.isNotEmpty(); val s = hands.now
    fun say(x: String, done: Boolean) { given = x; if (!told) { told = true; stage.answered(Told(Fam.STICKS, 0.5 + 0.05 * n, if (can) "made it" else Order.NOBODY, o.wrong), x, guess = if (x == Order.NOBODY) 0.33 else 0.0, look = if (x == Order.NOBODY) null else hands.now.look(slope), stage = 3) }; if (done) { ended = true; word = o.won; sound.good() } else { misses++; sound.thud() } }
    fun give() { val q = hands.now.settled(); hands.settle(); if (o.fits(q)) say("made it", true) else { word = o.lack(q); say(top(q.names).a, false) } }
    fun none() { if (can) { word = "It can be made. Which 'promise' is in the way?"; say(Order.NOBODY, false) } else { say(Order.NOBODY, true); hands.go(Order.ALL.first { k -> o.yes.all { it in k.names } }, 700) } }
    fun touched() { moved = true; if (!ended) given = "" }
    fun on() { n++; given = ""; ended = false; told = false; misses = 0; moved = false; word = ""; if (n < orders.size) hands.go(start, 700) }
    val open = given.isNotEmpty() && (ended || given != Order.NOBODY)
    Benchtop(if (given.isEmpty()) "An order: ${o.say}." else word, if (ended) "" else if (misses >= 2) o.hint else if (given.isEmpty()) "Its names stay hidden until you hand it over." else "", low = 176, pad = {
        if (ended) MainButton(if (n + 1 < orders.size) "Next order" else "Take the sticks away", ::on, color = Wood.main) else { StickKeys(hands, PULLS, ::touched, more = { if (misses >= 3 && can) Key("Show me", "show me one that fits") { hands.go(o.ways.first(), 700) { touched() } } })
            Side { Pick("Nobody can make it") { none() }; MainButton("Hand it over", { give() }, color = Wood.main, enabled = moved && given.isEmpty()) } } }) {
        StickTable(hands, if (ended) emptySet() else PULLS, Modifier.sheet(), slope, marks = open, onMove = ::touched, says = if (open) "Two crossed sticks. The thread round their tips is ${top(s.names).a}" else "Two crossed sticks and a thread. Red is ${if (s.same) "as long as" else if (s.reach < s.long) "shorter than" else "longer than"} gold, they ${if (s.squareOn) "cross square-on" else "do not cross square-on"}, and gold is ${if (abs(s.gold - 0.5) < 1e-9) "" else "not "}cut in half")
        Streamers(if (open) s.names else emptySet(), Modifier.fillMaxWidth(), note = if (open) "${s.names.size} ${if (s.names.size == 1) "name hangs" else "names hang"}" else "Names are hidden", glow = if (!ended) emptySet() else (o.yes + o.no).filter { it in s.names }.toSet()) } }
private val PULLS = setOf(Pull.TURN, Pull.STRETCH, Pull.GOLD)
