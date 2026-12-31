package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Stage
import kotlin.math.abs
import kotlin.math.roundToInt

/** How the gold stick lies: never level, more or less as the learner's next pose says. */
internal fun Stage.slope(): Double = (12 + 33 * pose().tilt) * if (rng.nextBoolean()) 1 else -1
internal fun Sticks.look(slope: Double) = Look.of(tips.map { spin(it, P.O, slope) })
internal val KEEP = Keepsake("A name is a promise. Keep one more promise and you gain a name, but never lose one. So a square is a rectangle, a rhombus and a parallelogram.", "AM = MC, BM = MD: parallelogram\nand AC = BD: rectangle\nand AC ⟂ BD: rhombus", "Two equal sticks, tied at their middles, square-on: the thread round their tips is a square, and seven names hang from it.")

/** Equal sticks, both cut in half, square-on. */
internal val SQUARE = Sticks(turn = 90.0, reach = 240.0)
private enum class Go { GUESS, TURN, STRETCH, DOOR, ALL, BROKE, UNTIE, MIDDLE, ORDER, LINES }
/** The next round step above, or below. */
private fun up(x: Double, by: Double) = (kotlin.math.floor(x / by + 0.02) + 1) * by
private fun down(x: Double, by: Double) = (kotlin.math.ceil(x / by - 0.02) - 1) * by
/** The keys that do what a pull does. */
@Composable internal fun StickKeys(hands: Hands, pulls: Set<Pull>, onMove: () -> Unit = {}, onRest: () -> Unit = {}, more: @Composable () -> Unit = {}) { fun step(f: Sticks.() -> Sticks) { hands.stop(); hands.go(hands.now.f().held().caught(3.0, 4.0).held(), 260) { onMove(); onRest() } }
    if (pulls.isNotEmpty()) Side {
        if (Pull.TURN in pulls) { Key("↺ 15°", "turn it 15 degrees left") { step { copy(turn = up(turn, 15.0)) } }; Key("↻ 15°", "turn it 15 degrees right") { step { copy(turn = down(turn, 15.0)) } } }
        if (Pull.STRETCH in pulls) { Key("Shorter", "make the red stick shorter") { step { copy(reach = down(reach, 20.0)) } }; Key("Longer", "make the red stick longer") { step { copy(reach = up(reach, 20.0)) } } }
        if (Pull.GOLD in pulls) { Key("◀", "slide the knot back along the gold stick") { step { copy(gold = down(gold, 0.1)) } }; Key("▶", "slide the knot on along the gold stick") { step { copy(gold = up(gold, 0.1)) } } }
        if (Pull.RED in pulls) { Key("▲", "push the red stick up through the knot") { step { copy(red = down(red, 0.1)) } }; Key("▼", "pull the red stick down through the knot") { step { copy(red = up(red, 0.1)) } } }
        more() } }

/**
 * "Two sticks and a thread": every promise is something the finger does to the sticks, and names join or fall with it. The first time, names are earned one by one. The second time a square
 * hangs there, and what will fall is to be said before it is seen. The third time the names are hidden, and lanterns are made to order.
 */
@Composable internal fun CrossedSticks(stage: Stage) { if (stage.depth >= 3) { ToOrder(stage); return }
    val deep = stage.depth; val slope = remember { stage.slope() }; val hands = rememberHands(if (deep == 1) Sticks(turn = 52.0) else SQUARE); var at by remember { mutableStateOf(if (deep == 1) Go.TURN else Go.GUESS) }; var bet by remember { mutableStateOf(emptySet<Kind>()) }; val stays = remember { SQUARE.copy(turn = 60.0).names }; val prints = remember { mutableStateListOf<List<P>>() }; val sound = LocalSounds.current; val still = LocalStill.current
    var seen by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<String?>(null) }; var gone by remember { mutableFloatStateOf(0f) }; var last by remember { mutableStateOf(hands.now) }; var stuck by remember { mutableStateOf(false) }; var tries by remember { mutableFloatStateOf(0f) }; var low by remember { mutableFloatStateOf(0.5f) }; var high by remember { mutableFloatStateOf(0.5f) }
    val s = hands.now; val past = abs(s.turn - 90) > 8.5; LaunchedEffect(Unit) { stage.asked() }
    fun moved() { val n = hands.now; gone += (abs(n.turn - last.turn) + abs(n.gold - last.gold) * 200 + abs(n.red - last.red) * 200).toFloat(); last = n; low = minOf(low, n.gold.toFloat()); high = maxOf(high, n.gold.toFloat())
        // A pale print of the thread stays behind every 15°, or every bit of a slide.
        val print = if (at == Go.UNTIE) n.copy(gold = (n.gold * 10).roundToInt() / 10.0) else n.copy(turn = (n.turn / 15).roundToInt() * 15.0); if ((abs(print.turn - n.turn) < 4 && abs(print.gold - n.gold) < 0.03) && prints.size < 14) print.tips.let { t -> if (prints.none { p -> p.zip(t).all { (a, b) -> a.near(b, 1.0) } }) prints += t } }
    fun next(g: Go, to: Sticks?) { at = g; seen = false; said = null; gone = 0f; stuck = false; tries = 0f; prints.clear(); if (to != null) hands.go(to, 700); last = to ?: hands.now; stage.asked() }
    /** Only the first word on each question tells what someone thinks: after it the scene has begun to answer, and what is left over is no knowledge. */
    fun tell(p: Told, given: String, depth: Int) { if (said == null) stage.answered(p, given, guess = if (p.answer in setOf("yes", "no")) 0.5 else 0.33, look = hands.now.look(slope), stage = depth); if (given == p.answer) sound.good() else sound.thud(); said = given }
    /** The knot is back in the middle after a trip to both sides. */
    fun rest() { if (at == Go.UNTIE && low < 0.37f && high > 0.63f && hands.now.gold == 0.5) next(Go.MIDDLE, null) }
    LaunchedEffect(s.names, at, past) { when (at) { Go.TURN -> if (s.squareOn) { seen = true; stage.asked() }; Go.STRETCH -> if (s.same) seen = true; Go.ALL -> if (s.names.size == 7) seen = true; /* Not before it is well past the place where the sticks click: let go nearer than that, it springs back, and all seven hang again. */ Go.BROKE -> if (past && !seen) { seen = true; stage.asked() }; else -> Unit } }
    val sides = Told(Fam.NAMES, 0.25, "no", mapOf(Bug.EXCLUDE to "yes")); val broke = Told(Fam.WORD, 0.35, "square-on"); val kite = Told(Fam.NAMES, 0.35, "yes", mapOf(Bug.EXCLUDE to "no")); val order = Told(Fam.STICKS, 0.45, "made it", mapOf(Bug.STICKS to "can't be done"))
    val turnQ = at == Go.TURN && seen; val brokeQ = at == Go.BROKE && seen && !hands.moving
    val pulls = when (at) { Go.TURN -> if (seen) emptySet() else setOf(Pull.TURN); Go.STRETCH -> if (seen) emptySet() else setOf(Pull.STRETCH); Go.DOOR, Go.ALL -> if (at == Go.ALL && seen) emptySet() else setOf(Pull.TURN); Go.BROKE -> if (seen) emptySet() else setOf(Pull.TURN); Go.UNTIE -> setOf(Pull.GOLD); Go.ORDER -> if (said == "made it") emptySet() else setOf(Pull.TURN, Pull.GOLD, Pull.RED); else -> emptySet() }
    val wide = low < 0.37f && high > 0.63f; val hint = stuck || tries > 3
    if (at == Go.LINES) { ThreeSwitches(stage, slope, hands); return }
    val task = when (at) { Go.TURN -> if (!seen) "Pull a 'red tip' round." else if (said == null) "All four sides are equal now, so two names joined. Did an 'old name' fall?" else if (said == "no") "None fell. A 'rhombus' is still a 'parallelogram'." else "Look again: 'parallelogram' still hangs there, and so do the others."
        Go.STRETCH -> if (!seen) "Now pull the red tip 'out', until both sticks match." else "All four corners turned 'square', and nobody touched them."
        Go.DOOR -> if (gone < 60) "Turn it. Can you spoil the 'rectangle'?" else "Thin door, wide door: always a 'rectangle'."
        Go.ALL -> if (!seen) "Stop where 'all seven' names hang." else "A 'square' keeps every promise, so it has every name."
        Go.GUESS -> "All seven names hang here. Which will still 'hang' when a stick turns?"
        Go.BROKE -> if (!seen) (if (deep == 1) "Now turn on, past the square." else "Now pull a 'red tip' round, and watch the names.") else if (said == null) "Three names fell. Which 'promise' broke?" else if (said == "square-on") "Yes: they are not 'square-on' now. That promise held up three names." else if (said == "half") "Both sticks still cross at their middles. Look again." else "Both sticks are still equally long. Look again."
        Go.UNTIE -> if (!wide) "Slide the loose knot along the 'gold stick'." else "On both sides it is a 'kite'. Now bring the knot back to the 'middle'."
        Go.MIDDLE -> if (said == null) "In the middle it is a 'rhombus'. Is it still a 'kite' there?" else "A 'kite' here has two pairs of equal neighbours. This one has them too."
        else -> if (said == null || said == "can't be done" && gone > 6) "An order: two sticks of the 'same length', but 'no rectangle'." else if (said == "made it") "So equal sticks alone do not promise a 'rectangle'." else if (said == "a rectangle") "This is still a 'rectangle': all four corners are square." else "It can be done: one 'promise' still holds the corners square." }
    val under = when (at) { Go.TURN -> if (seen) "" else if (hint) "Turn it until the sticks cross square-on." else "Which names does the paper get?"; Go.STRETCH -> if (seen) "'Rectangle' joins." else if (hint) "Red is still ${if (s.reach < s.long) "shorter" else "longer"} than gold." else ""
        Go.DOOR -> if (gone < 60) "" else "The names stay up."; Go.ALL -> if (!seen && hint) "How must the sticks cross?" else ""; Go.UNTIE -> if (!wide) (if (hint) "Go right through the middle, to the other side." else "The sticks stay 'square-on'.") else ""
        Go.GUESS -> "Tap the names that stay."; Go.BROKE -> if (deep == 1 || !seen || said != null) "" else (stays - bet).firstOrNull()?.let { "You see: '${it.say}' still hangs." } ?: (bet - stays).firstOrNull()?.let { "You see: '${it.say}' fell too." } ?: "Just as you said."; Go.ORDER -> if (said == null || said == "made it") "" else "Slide the knot, or push red through it."; else -> "" }
    Benchtop(task, under, low = 118, pad = {
        StickKeys(hands, pulls, ::moved, ::rest)
        when (at) {
            Go.GUESS -> MainButton("These stay", { stage.answered(Told(Fam.NAMES, 0.45, stays.told(), mapOf(Bug.EXCLUDE to "rectangle", Bug.LEAN to (stays - Kind.PARALLELOGRAM).told())), bet.told(), look = SQUARE.look(slope), stage = 3); at = Go.BROKE; seen = false; gone = 0f; last = hands.now; stuck = false; tries = 0f }, color = Wood.main, enabled = bet.isNotEmpty())
            Go.TURN -> if (turnQ && said == null) Side { Pick("No, none fell") { tell(sides, "no", 2) }; Pick("Yes, one fell") { tell(sides, "yes", 2) } } else if (seen) MainButton("Pull it longer", { next(Go.STRETCH, Sticks(turn = 56.0)) }, color = Wood.main)
            Go.STRETCH -> if (seen) MainButton("Try to spoil it", { next(Go.DOOR, null) }, color = Wood.main)
            Go.DOOR -> if (gone >= 60) MainButton("Find all seven", { next(Go.ALL, if (s.squareOn) s.copy(turn = 60.0) else null) }, color = Wood.main)
            Go.ALL -> if (seen) MainButton("Turn on", { next(Go.BROKE, null) }, color = Wood.main)
            Go.BROKE -> if (brokeQ && said != "square-on") Side { Pick("Cut in half", on = said == "half") { tell(broke, "half", 2) }; Pick("Same length", on = said == "same") { tell(broke, "same", 2) }; Pick("Square-on") { tell(broke, "square-on", 2) } } else if (seen && said != null) MainButton("Loosen the knot", { next(Go.UNTIE, Sticks(turn = 90.0)) }, color = Wood.main)
            Go.UNTIE -> if (wide) MainButton("Bring it back", { next(Go.MIDDLE, Sticks(turn = 90.0)) }, color = Wood.main)
            Go.MIDDLE -> if (said == null) Side { Pick("Yes, still a kite") { tell(kite, "yes", 2) }; Pick("No, not now") { tell(kite, "no", 2) } } else if (deep > 1) MainButton("Take an order", { next(Go.ORDER, Sticks(turn = 66.0, reach = 240.0)) }, color = Wood.main) else MainButton("Keep this", { stage.done(KEEP) }, color = Wood.main)
            else -> if (said == "made it") MainButton("Take the sticks away", { next(Go.LINES, null) }, color = Wood.main) else Side { Pick("It can't be done") { tell(order, "can't be done", 3) }; MainButton("Hand it over", { val q = hands.now.settled(); hands.settle(); tell(order, if (Kind.RECTANGLE in q.names) "a rectangle" else "made it", 3) }, color = Wood.main, enabled = gone > 6) } } }) {
        StickTable(hands, pulls, Modifier.sheet(), slope, prints, onMove = ::moved, onRest = ::rest, onTrail = { t -> tries++; stuck = stage.hand(t).most.let { it == Drag.STUCK || it == Drag.STILL } }, says = "Two crossed sticks. The thread round their tips is ${top(s.names).a}")
        if (at == Go.GUESS) Streamers(bet, Modifier.fillMaxWidth(), onTap = { bet = if (it in bet) bet - it else bet + it }) else if (at == Go.MIDDLE && said == null) Streamers(s.names - Kind.KITE, Modifier.fillMaxWidth(), NAMES - Kind.KITE, note = "One name is covered") else Streamers(s.names, Modifier.fillMaxWidth(), note = "${s.names.size} ${if (s.names.size == 1) "name hangs" else "names hang"}", glow = if (at == Go.MIDDLE && said != null) setOf(Kind.KITE) else if (turnQ && said != null) setOf(Kind.PARALLELOGRAM) else emptySet()) } }

/** The sticks fade to two lines, and three promises are switched on or off before the thread is stretched. */
@Composable internal fun ThreeSwitches(stage: Stage, slope: Double, hands: Hands) { val wantRect = remember { stage.rng.nextBoolean() }; val want = if (wantRect) Kind.RECTANGLE else Kind.RHOMBUS; val fade = remember { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current
    var half by remember { mutableStateOf(false) }; var same by remember { mutableStateOf(false) }; var on by remember { mutableStateOf(false) }; var tied by remember { mutableStateOf(false) }; var touched by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }
    fun to() = Sticks(turn = if (on) 90.0 else 58.0, reach = if (same) 240.0 else 170.0, gold = if (half) 0.5 else 0.32, red = if (half) 0.5 else 0.44)
    LaunchedEffect(Unit) { hands.go(to(), 900); if (still) fade.snapTo(1f) else fade.animateTo(1f, tween(1200)); stage.asked() }
    val thread by animateFloatAsState(if (tied) 1f else 0f, if (still) androidx.compose.animation.core.snap() else tween(if (tied) 900 else 1), label = "thread"); val s = hands.now; val shut = tied && thread >= 1f && !hands.moving
    fun three(h: Boolean, l: Boolean, q: Boolean) = listOfNotNull("half".takeIf { h }, "same length".takeIf { l }, "square-on".takeIf { q }).joinToString(", ").ifEmpty { "none" }
    val p = remember { Told(Fam.STICKS, 0.5, if (wantRect) three(true, true, false) else three(true, false, true), if (wantRect) mapOf(Bug.STICKS to three(false, true, false)) else mapOf(Bug.CROSS to three(false, false, true))) }
    val won = shut && want in s.names && Kind.SQUARE !in s.names; fun flip(f: () -> Unit) { f(); tied = false; touched = true; hands.go(to(), 380) }
    LaunchedEffect(won) { if (won) sound.good() }
    val say = if (!shut) "The sticks were its 'diagonals'. Make a '${want.say}' that is 'no square'." else if (won) "That is what 'diagonals' tell: three promises, and you have its name." else if (Kind.SQUARE in s.names) "One promise too many: this is a 'square'." else "They promise ${top(s.names).a.let { a -> a.replaceBefore(' ', a.substringBefore(' ')).let { "'$it'" } }}, not '${want.a}'."
    Benchtop(say, if (shut && !won) "Switch on only what they must keep." else "", pad = { if (won) MainButton("Keep this", { stage.done(KEEP) }, color = Wood.main) else MainButton("Stretch the thread", { tied = true; val q = to().names; if (!told) { told = true; stage.answered(p, three(half, same, on), correct = want in q && Kind.SQUARE !in q, guess = 0.125, stage = 3) } }, color = Wood.main, enabled = touched && !tied) }) {
        StickTable(hands, emptySet(), Modifier.sheet(), slope, thread = thread, lines = fade.value, says = "Two crossing lines" + if (tied) " with a thread round their ends: ${top(s.names).a}" else "")
        Side { Pick(if (half) "Cut in half ✓" else "Cut in half", on = half) { flip { half = !half } }; Pick(if (same) "Same length ✓" else "Same length", on = same) { flip { same = !same } } }
        if (!won) Side { Pick(if (on) "Square-on ✓" else "Square-on", on = on) { flip { on = !on } } } else Streamers(s.names, Modifier.fillMaxWidth(), offered = NAMES.filter { it in s.names }) } }
