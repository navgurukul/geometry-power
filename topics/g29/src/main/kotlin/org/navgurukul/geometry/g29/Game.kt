package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// The game: Wet Them, Not Nani. Friends want a splash; Nani and the postman do not. Every card is one drop and one way round. No previews: what a drop does has to be seen in the mind.

@Composable
internal fun Game(stage: Stage) { var level by remember { mutableIntStateOf(1 + (stage.level() * 4).toInt().coerceIn(0, 3)) }; var day by remember { mutableIntStateOf(0) }
    key(day) { when (level) { 6 -> MeetYard(stage, onNext = { level = 7; day++ }) { won -> stage.done(Keep.game(if (won) 6 else 5)) }; 7 -> OwnYard(stage) { mine -> stage.done(Keep.game(if (mine) 7 else 6)) }
        else -> { val yard = remember { Yard.make(stage.rng, level) }; GameYard(stage, yard, level, onNext = { clean -> if (clean) level++; day++ }) { won -> stage.done(Keep.game(level, yard.guests.firstOrNull { won && !it.friend }?.name)) } } } } }

private const val OUT = 2.30f
/** One spin of the umbrella for each way round that is needed, and then the flights. */
private class Spin(val ways: List<Int>) { var clock by mutableDoubleStateOf(0.0); val over get() = clock >= ways.size * ROUND
    private val nth get() = (clock / ROUND).toInt().coerceAtMost(ways.size - 1); private val part get() = clock - nth * ROUND
    /** How far the umbrella has turned, and how far the drops of [way] have flown (null while they are still held). */
    val turned get() = if (over) 0.0 else ways[nth] * 360 * min(1.0, part / WHIRL)
    fun flown(way: Int): Double? { val i = ways.indexOf(way); return if (i < 0 || i > nth) null else if (i < nth || over) Touch.FLIGHT else if (part < WHIRL) null else (part - WHIRL) / FLY * Touch.FLIGHT }
    fun free(way: Int) = flown(way) != null
    companion object { const val WHIRL = 1.05; const val FLY = 0.85; const val ROUND = WHIRL + FLY } }

private fun people(gs: List<Guest>) = gs.joinToString { "${it.name} at ${nice(it.f)} degrees, ${nice(it.d, 2)} spokes away" }

@Composable
private fun GameYard(stage: Stage, y: Yard, level: Int, own: Boolean = false, onNext: (Boolean) -> Unit, onStop: (won: Boolean) -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still
    var plan by remember { mutableStateOf(y.cards.map { -1 }) }; var card by remember { mutableIntStateOf(0) }; var spin by remember { mutableStateOf<Spin?>(null) }; var last by remember { mutableStateOf<List<Int>?>(null) }; var tries by remember { mutableIntStateOf(0) }; var help by remember { mutableIntStateOf(-1) }; var wet by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(Unit) { stage.asked() }; val over = spin?.over == true; val won = over && y.wins(plan); val full = plan.none { it < 0 }; val busy = spin != null && !over
    fun land(s: Spin) { for (i in plan.indices) if (s.flown(y.cards[i]).let { it != null && it > 0 }) y.hits[plan[i] to y.cards[i]]?.let { g -> val far = (g.p far Throw(y.deg(plan[i]), y.cards[i]).tip) - Yard.BODY; if (s.flown(y.cards[i])!! >= far && g.name !in wet) { wet = wet + g.name; if (g.friend) sound.pop() else sound.thud(); buzz() } } }
    fun end() { last = plan; if (y.wins(plan)) sound.good() }
    val time by rememberFrames(!still, awake) { dt -> spin?.let { s -> if (!s.over) { s.clock += dt; awake.stir(); land(s); if (s.over) end() } } }
    fun put(m: Int) { if (spin != null) return; val i = plan.indexOf(m); if (i >= 0 && i != card) { plan = plan.toMutableList().also { it[i] = -1 }; card = i; sound.pop(); return }; if (card < 0) return; plan = plan.toMutableList().also { it[card] = if (it[card] == m) -1 else m }; sound.pop(); buzz(); if (y.marks == 12) { val n = plan.indices.firstOrNull { plan[it] < 0 }; if (n != null) card = n } }
    fun nudge(by: Int) { if (spin != null || card < 0) return; var m = Math.floorMod((if (plan[card] < 0) 0 else plan[card]) + by, y.marks); while (plan.withIndex().any { (i, v) -> i != card && v == m }) m = Math.floorMod(m + by, y.marks); plan = plan.toMutableList().also { it[card] = m }; sound.pop() }
    fun go() { if (!full || spin != null) return; tries++; help = -1; wet = emptySet(); if (tries == 1 && !own) { val best = y.plans(1).firstOrNull() ?: y.aimed(); if (best != null) { val ok = y.wins(plan); val blame = if (ok) null else y.blame(plan, best); val given = y.write(plan); val answer = if (ok) given else y.write(best)
            val bugs = listOf(Bug.OUT, Bug.OTHER, Bug.BEND).mapNotNull { b -> (if (b == blame) given else if (blame == null) y.by(b, best)?.takeIf { !y.wins(it) }?.let(y::write)?.takeIf { it != given } else null)?.let { b to it } }.toMap()
            stage.answered(Q(Make.WET, 0.30 + 0.05 * level + if (level >= 3) 0.15 else 0.0, answer, bugs, Task.Wet(y, false), "", 2, 0), given, ok, 0, listOf(0.08, 0.008, 0.0015, 0.0003, 0.001)[level.coerceIn(1, 5) - 1], stage = if (level <= 2) 2 else 3) } }
        val s = Spin(listOf(1, -1).filter { it in y.cards }); if (still) s.clock = 99.0 else awake.stir(); spin = s; if (still) { land(s); end() } }
    val elder = y.guests.firstOrNull { !it.friend && it.name in wet }; val dry = y.friends.filter { it.name !in wet }; val names = y.friends.map { it.name }.let { if (it.size == 1) it[0] else it.dropLast(1).joinToString() + " and " + it.last() }
    val old = y.guests.filter { !it.friend }.map { called(it.name) }; val keepDry = old.joinToString(" and ")
    val words = when { busy -> "Round it goes…"; won -> if (old.isEmpty()) "Splash! $names ${if (y.friends.size == 1) "is" else "are"} happy." else "Splash for all who wanted it, and ${if (old.size == 1) old[0] else "both elders"} stayed dry."; over && elder != null -> "${if (elder.name == "Postman") "The postman" else elder.name} is wet, and gives you a 'look'. See which drop it was."; over -> "${dry.joinToString(" and ") { it.name }} ${if (dry.size == 1) "is" else "are"} still dry. Look where the p'wet lines' went."
        help >= 0 -> y.friends[help % y.friends.size].let { "Two lines from ${it.name} just 'touch' the rim: one for ↺, one for ↻." }
        plan.all { it < 0 } && tries == 0 -> if (y.marks > 12) "No ribs now! Wet $names, not $keepDry. Put each drop 'on the rim'." else if (y.friends.size > 2) "Wet everyone but $keepDry. Put each drop on a r'rib'." else "$names want${if (y.friends.size == 1) "s" else ""} a splash" + (if (old.isEmpty()) "" else ", $keepDry ${if (old.size == 1) "does" else "do"} not") + ". Put each drop on a r'rib'."
        !full -> "One drop, one way round. Where must ${if (plan.count { it < 0 } == 1) "the last one" else "the next one"} let go?"; else -> "All set? Then 'spin' it." }
    Place(words, { Stones(dusk = true) }, high = 134, pad = {
        if (won) { Reach { Pick("That's enough") { onStop(true) }; Go(if (own) "Make another" else "Next yard") { onNext(tries == 1) } } }
        else if (over) { Reach { Pick("Show me a line") { spin = null; wet = emptySet(); help = max(0, y.friends.indexOfFirst { it in dry }) }; Go("Change it") { spin = null; wet = emptySet() } }; if (tries >= 2) Pick("That's enough") { onStop(false) } }
        else { Reach { for ((i, w) in y.cards.withIndex()) Pick(if (plan[i] < 0) "" else if (y.marks == 12) "${plan[i]}" else "${nice(y.deg(plan[i]))}°", on = i == card && spin == null, says = "Drop ${i + 1}, ${if (w > 0) "anticlockwise" else "clockwise"}, ${if (plan[i] < 0) "not placed" else "at ${nice(y.deg(plan[i]))} degrees"}", icon = spinIcon(w)) { card = i }
                if (y.marks > 12 && spin == null) { Pick("−5°", says = "Move this drop back by 5 degrees") { nudge(-1) }; Pick("+5°", says = "Move this drop on by 5 degrees") { nudge(1) } } }
            Go("Spin", full && spin == null) { go() } } }) {
        val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / OUT; val v = View(c, u)
        Canvas(Modifier.fillMaxSize().testTag("yard").wakes(awake).semantics { contentDescription = "An umbrella from above. " + people(y.guests) }.fingerFor(spin == null, onDown = { q -> spin == null && (q - c).getDistance().let { it > 0.3f * u && it < 1.42f * u } }, onMove = { q, _ -> if (y.marks > 12 && card >= 0) { val m = Math.floorMod((c.dirTo(q) / y.step).roundToInt(), y.marks); if (m !in plan) plan = plan.toMutableList().also { it[card] = m } } }, onUp = { q, tapped -> if (tapped || y.marks == 12) { val m = Math.floorMod((c.dirTo(q) / y.step).roundToInt(), y.marks); if (y.marks == 12 || m !in plan) put(m) } })) {
            val t = time; val s = spin; val quiet = still || awake.asleep
            // What the last try left on the stones.
            last?.takeIf { s == null }?.let { p -> for (i in p.indices) { val f = Throw(y.deg(p[i]), y.cards[i]); wet(k, v.at(f.tip), v.at(stop(y, p[i], y.cards[i])), 0.22f) } }
            if (help >= 0 && s == null) { val g = y.friends[help % y.friends.size]; for (w in listOf(1, -1)) { val f = Throw(Touch.rib(g.f, g.d, w), w); rod(k, v.at(f.tip), v.at(g.p), Hue.pathDark, 2.6f, true) } }
            if (s != null) for (i in plan.indices) { val f = Throw(y.deg(plan[i]), y.cards[i]); s.flown(y.cards[i])?.let { far -> val end = stop(y, plan[i], y.cards[i]); val full2 = end far f.tip; wet(k, v.at(f.tip), v.at(f.at(min(far, full2))), 1f, if (far >= full2) 0.8f else 0f) } }
            for (g in y.guests) person(k, v.at(g.p), 14.5f / 72 * u, who(g.name), g.f + 180, if (g.name in wet) 1f else 0f)
            umbrella(k, c, u, s?.turned ?: 0.0, if (y.marks == 12) 12 else 9, gold = false)
            if (y.marks > 12) for (m in 0 until y.marks) { val a = y.deg(m); drawLine(Color.White, c.toward(a, u * (if (m % 6 == 0) 0.88f else 0.94f)), c.toward(a, u), 1.4f * d) }
            else if (s == null) for (m in 0 until 12) if (m !in plan) tag(k, "$m", c.toward(m * 30.0, u * 0.80f), Color.White, 13f, Color.Transparent)
            if (s == null && card >= 0 && plan.all { it < 0 } && tries == 0) drawCircle(Color.White.copy(alpha = 0.35f + 0.5f * pulse(t, quiet)), u + 9 * d, c, style = k.flat(3f))
            for (i in plan.indices) if (plan[i] >= 0) { val a = y.deg(plan[i]); val free = s?.flown(y.cards[i]); if (free == null) { val at = c.toward(a + (s?.turned ?: 0.0), u); if (s == null) { rod(k, c.toward(a, 9 * d), at, Hue.rib, 4f); bow(c, u + 13 * d, a - 13, 26.0, Hue.clothDark, k.pen(3f)); arrowHead(k, c.toward(a + y.cards[i] * 13, u + 13 * d), a + y.cards[i] * 103, Hue.clothDark, 8f, 3f) }; drop(k, at, if (i == card && s == null) 9f else 7f) } else if (free < Touch.FLIGHT) { val f = Throw(a, y.cards[i]); val end = stop(y, plan[i], y.cards[i]) far f.tip; if (free < end) drop(k, v.at(f.at(free)), 7f) } }
            if (help >= 0 && s == null) { val g = y.friends[help % y.friends.size]; for (w in listOf(1, -1)) { val f = Throw(Touch.rib(g.f, g.d, w), w); drawCircle(Color.White, 6 * d, v.at(f.tip)); drawCircle(Hue.pathDark, 4 * d, v.at(f.tip)); tag(k, sign(w), mix(v.at(f.tip), v.at(g.p), 0.45f), Hue.clothDark, 17f) } }
            for (g in y.guests) { val p = v.at(g.p); val out = (p - c) / (p - c).getDistance(); tag(k, g.name, p + Offset(out.x * 20 * d, (if (out.y >= -0.1f) 24 else -24) * d), if (g.friend) Hue.pathDark else Hue.clothDark, 13f, Hue.card.copy(alpha = 0.92f)) } }
        if (y.marks == 12 && spin == null) for (m in 0 until 12) QuietSpot("Rib $m, at ${m * 30} degrees", c.toward(m * 30.0, u * 0.9f)) { put(m) } } }
/** Where a drop's way ends: at the first person it meets, or where it lands. */
private fun stop(y: Yard, mark: Int, way: Int): P { val t = Throw(y.deg(mark), way); val g = y.hits[mark to way] ?: return t.at(Touch.FLIGHT); val u = P.polar(1.0, t.dir); return t.at((g.p - t.tip) dot u) }

/** Level 6: the drops already sit on their ribs. Where must a friend stand to get both? */
@Composable
private fun MeetYard(stage: Stage, onNext: () -> Unit, onStop: (won: Boolean) -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val still = stage.still; val m = remember { Yard.meeting(stage.rng) }
    var at by remember { mutableStateOf(P.polar(1.9, m.f + 180)) }; var moved by remember { mutableStateOf(false) }; var spin by remember { mutableStateOf<Spin?>(null) }; var tries by remember { mutableIntStateOf(0) }; val over = spin?.over == true; val got = m.wet(at); val won = over && got == 2
    val time by rememberFrames(!still, awake) { dt -> spin?.let { s -> if (!s.over) { s.clock += dt; awake.stir(); if (s.over) { if (m.wet(at) == 2) sound.good() else sound.thud() } } } }
    fun set(p: P) { val r = p.len.coerceIn(1 + Yard.BODY * 1.4, 2.0); at = P.polar(r, if (p.len < 0.01) 0.0 else p.dir); moved = true }
    val words = when { spin != null && !over -> "Round it goes…"; won -> "'Both' drops! Her two lines to the rim are p'equally long'."; over -> if (got == 1) "Only 'one' drop met Meena. Where do both p'paths' cross?" else "Both ran p'past' her. Where do the p'paths' cross?"; else -> "Meena wants a splash from 'both' drops. Where should she stand?" }
    Place(words, { Stones(dusk = true) }, high = 134, pad = { if (won) Reach { Pick("That's enough") { onStop(true) }; Go("Make a yard") { onNext() } } else if (over) Reach { if (tries >= 2) Pick("That's enough") { onStop(false) }; Go("Move her") { spin = null } } else { Reach { Pick("", says = "Walk her round, anticlockwise", icon = spinIcon(1)) { set(P.polar(at.len, at.dir + 15)) }; Pick("", says = "Walk her round, clockwise", icon = spinIcon(-1)) { set(P.polar(at.len, at.dir - 15)) }; Pick("Nearer") { set(P.polar(at.len - 0.15, at.dir)) }; Pick("Farther") { set(P.polar(at.len + 0.15, at.dir)) } }
        Go("Spin", moved) { tries++; val s = Spin(listOf(1, -1)); if (still) { s.clock = 99.0; if (m.wet(at) == 2) sound.good() else sound.thud() } else awake.stir(); spin = s } } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / OUT; val v = View(c, u); val d = k.d
        Canvas(Modifier.fillMaxSize().testTag("meet").wakes(awake).semantics { contentDescription = "An umbrella from above. One drop sits at ${nice(m.a)} degrees and goes anticlockwise, one at ${nice(m.b)} degrees and goes clockwise. Meena stands at ${nice(at.dir)} degrees, ${nice(at.len, 2)} spokes away" }.fingerFor(spin == null, onDown = { q -> spin == null && (q - c).getDistance() > u }, onMove = { q, _ -> set(v.back(q)) }, onUp = { q, _ -> set(v.back(q)) })) {
            val t = time; val s = spin; if (s == null && tries > 0) for (f in m.throws) wet(k, v.at(f.tip), v.at(f.at(Touch.FLIGHT)), 0.22f); for (f in m.throws) s?.flown(f.way)?.let { far -> wet(k, v.at(f.tip), v.at(f.at(far)), 1f, if (far >= Touch.FLIGHT) 0.8f else 0f) }
            person(k, v.at(at), 14.5f / 72 * u, Who.MEENA, at.dir + 180, if (over) got / 2f else 0f); if (s == null) drawCircle(Hue.pathDark.copy(alpha = 0.35f + 0.4f * pulse(t, still || awake.asleep)), 22 * d, v.at(at), style = k.flat(2.6f)); umbrella(k, c, u, s?.turned ?: 0.0, 12, gold = false)
            for (f in m.throws) { if (s?.free(f.way) != true) { drop(k, c.toward(f.a + (s?.turned ?: 0.0), u), 8f); if (s == null) { rod(k, c.toward(f.a, 9 * d), c.toward(f.a, u), Hue.rib, 4f); drop(k, c.toward(f.a, u), 8f); bow(c, u + 13 * d, f.a - 13, 26.0, Hue.clothDark, k.pen(3f)); arrowHead(k, c.toward(f.a + f.way * 13, u + 13 * d), f.a + f.way * 103, Hue.clothDark, 8f, 3f) } } else if (!over) drop(k, v.at(f.at(s.flown(f.way)!!)), 7f) } } } }

/** Level 7: a yard of one's own. The phone counts how many plans would work. */
@Composable
private fun OwnYard(stage: Stage, onStop: (mine: Boolean) -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val names = listOf("Meena", "Dev", "Nani"); var spots by remember { mutableStateOf(listOf(3, 13, 22)) }; var held by remember { mutableIntStateOf(0) }; var cards by remember { mutableStateOf(listOf(1, -1)) }; var play by remember { mutableStateOf(false) }; var changed by remember { mutableStateOf(false) }
    val yard = remember(spots, cards) { Yard(spots.mapIndexed { i, s -> Guest(names[i], Yard.SPOTS[s].first, Yard.SPOTS[s].second, i < 2) }, cards) }; val n = remember(yard) { yard.plans(99).size }
    if (play) { GameYard(stage, yard, 7, own = true, onNext = { play = false }, onStop = { onStop(true) }); return }
    fun put(s: Int) { val who = spots.indexOf(s); if (who >= 0) { held = who; return }; val next = spots.toMutableList().also { it[held] = s }; val gs = next.map { P.polar(Yard.SPOTS[it].second, Yard.SPOTS[it].first) }; if (gs.indices.any { i -> (0 until i).any { gs[i] far gs[it] < 0.6 } }) { sound.thud(); return }; spots = next; changed = true; sound.pop() }
    Place(if (!changed) "Your yard: 'tap' a place for ${names[held]}. Can you leave only 'one' plan?" else if (n == 0) "'No' plan works here. Nobody could win it." else if (n == 1) "Only 'one' plan works. That is a real puzzle!" else "$n plans work. Can you make it 'harder'?", { Stones(dusk = true) }, high = 194, pad = {
        Reach { for ((i, x) in names.withIndex()) Pick(x, on = held == i) { held = i } }; Reach { for ((i, w) in cards.withIndex()) Pick("", says = "Card ${i + 1}, ${if (w > 0) "anticlockwise" else "clockwise"}. Tap to turn it over", icon = spinIcon(w)) { cards = cards.toMutableList().also { it[i] = -w }; changed = true }; Sum(if (n >= 99) "99+ plans" else "$n plan${if (n == 1) "" else "s"}", 18, n == 1) }; Reach { Pick("That's enough") { onStop(changed) }; Go("Play it", changed && n > 0) { play = true } } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / OUT; val v = View(c, u); val d = k.d
        Canvas(Modifier.fillMaxSize().testTag("own").semantics { contentDescription = "An umbrella from above with 24 places round it. " + people(yard.guests) }.fingerFor(held, onDown = { q -> (q - c).getDistance() > u }, onMove = { _, _ -> }, onUp = { q, _ -> put(Yard.SPOTS.indices.minBy { (v.at(P.polar(Yard.SPOTS[it].second, Yard.SPOTS[it].first)) - q).getDistance() }) })) {
            for ((i, s) in Yard.SPOTS.withIndex()) if (i !in spots) { val p = v.at(P.polar(s.second, s.first)); drawCircle(Color.White.copy(alpha = 0.6f), 7 * d, p); drawCircle(Hue.lead.copy(alpha = 0.6f), 7 * d, p, style = k.flat(1.4f)) }
            for ((i, g) in yard.guests.withIndex()) { val p = v.at(g.p); if (i == held) drawCircle(Hue.pathDark, 21 * d, p, style = k.flat(3f)); person(k, p, 14.5f / 72 * u, who(g.name), g.f + 180) }; umbrella(k, c, u, 0.0, 12, gold = false) } } }
