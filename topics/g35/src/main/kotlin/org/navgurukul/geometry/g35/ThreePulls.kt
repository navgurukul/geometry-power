package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** [box]: a thing with square corners, such as a phone. */
internal fun clayAsk(k: Int, box: Boolean = false) = Plain("how-much-clay", 0.15 + 0.05 * (k - 2), num(Grow.fill(k.r)), listOf(Bug.DOUBLE, Bug.SQUARE, Bug.COUNT, Bug.BOXES).associateWith { b -> Grow.fillBy(b, k.r, box)?.let { num(it) } })
internal fun tileAsk(k: Int, box: Boolean = false) = Plain("how-much-cover", 0.25, num(Grow.cover(k.r)), listOf(Bug.DOUBLE, Bug.COUNT, Bug.BOXES).associateWith { b -> Grow.coverBy(b, k.r, box)?.let { num(it) } })
internal fun loadAsk(k: Int) = Plain("will-it-stand", 0.40, num(Grow.load(k.r)), mapOf(Bug.STRONG to "1"))

private enum class Do { BET, PULL, FITS, WALK, BLOCK, FEET, REPLAY, MISSED, LOAD, SLIDE, WORDS }

/** It looks right. Walk round it: three pulls, and what each of them did to the clay. */
@Composable internal fun PullsWay(stage: Stage) = if (stage.depth >= 3) StandWay(stage) else Pulling(stage, if (stage.depth <= 1) 2 else 3)

@Composable private fun Pulling(stage: Stage, k: Int) { val light = Light.WALL; val potter = rememberPotter(k.toDouble(), stage.still); val bench = rememberBench(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = LocalDensity.current.density
    var step by remember { mutableStateOf(Do.BET) }; var bet by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var feet by remember { mutableIntStateOf(0) }; var said by remember { mutableIntStateOf(0) }; var each by remember { mutableIntStateOf(0) }; var missed by remember { mutableStateOf<Potter.Way?>(null) }; val pop = rememberEase(1.0, stage.still); var hurried by remember { mutableStateOf(false) }; var over by remember { mutableStateOf(false) }
    val quest = remember { if (k == 2) Make.without(Bug.DOUBLE, stage.rng, stage.world, 0.36) else Make.without(Bug.EDGE, stage.rng, stage.world) }
    LaunchedEffect(Unit) { stage.asked() }
    if (step == Do.WORDS) { WordsOnly(stage, quest, light) { stage.done(if (k == 2) Keepsake("Twice as tall, same shape: 'twice' the clay for each of 3 ways, so 8 bags. Its feet grow only 2 ways: 4 tiles.", "2 × 2 × 2 = 8", "The thin one that fitted the chalk") else Keepsake("Three times as tall: 9 times the tiles, 27 times the clay. So 'each tile' carries 3 times as much.", "k³ ÷ k² = k", "27 bags on 9 tiles")) }; return }
    fun onto(s: Do) { step = s; stage.asked() }
    fun placed() { if (!potter.busy) { if (step == Do.PULL && potter.fits && !potter.done) onto(if (potter.seen) Do.WALK else Do.FITS); if (potter.done && step in listOf(Do.PULL, Do.FITS, Do.WALK)) { sounds.good(); onto(Do.BLOCK) } } }
    LaunchedEffect(potter.busy, potter.held, potter.up.v, potter.long.v, potter.wide.v) { if (potter.held == null) placed() }
    fun pull(w: Potter.Way) { val e = potter.of(w); buzz(); e.go(if (e.v >= k) 1.0 else k.toDouble(), 700) }
    val ways = when (step) { Do.PULL -> listOf(Potter.Way.UP, Potter.Way.LONG, Potter.Way.WIDE); Do.WALK -> listOf(Potter.Way.WIDE); else -> emptyList() }
    LaunchedEffect(step) { when (step) {
        Do.FEET -> { potter.under.go(1.0, 1100) }
        Do.REPLAY -> { for (w in listOf(Potter.Way.UP, Potter.Way.LONG, Potter.Way.WIDE)) potter.of(w).go(1.0, 380); snapshotFlow { potter.busy }.first { !it }; kotlinx.coroutines.delay(if (stage.still) 0 else 450)
            for (w in listOf(Potter.Way.UP, Potter.Way.LONG, Potter.Way.WIDE)) { potter.of(w).go(k.toDouble(), 850); snapshotFlow { potter.busy }.first { !it }; if (!stage.still) kotlinx.coroutines.delay(420) }; onto(Do.MISSED) }
        Do.SLIDE -> { potter.under.go(0.0, 800); potter.turn.go(30.0, 800) }
        else -> Unit } }
    val times = if (k == 2) "twice as tall" else "3 times as tall"; val p = potter.pull; val bags = p.clay; val yours = if (k == 2) "$bet" else readBack(typed)
    val say = when (step) {
        Do.BET -> "The small one took '1 bag' of clay. How many for one '$times'?"
        Do.PULL -> if (p.up == 1.0 && p.long == 1.0) "You say '$yours ${if (yours == "1") "bag" else "bags"}'. Let us see: pull its 'back' up to the chalk." else if (p.long < k && p.up >= k) "Tall, but pinched. Now pull its 'tail' out." else if (p.up < k && p.long >= k) "Long, but low. Pull its 'back' up to the chalk." else "Pull until it fills the 'chalk' line."
        Do.FITS -> if (hurried) "Not yet: only this side is right. 'Walk round it' and look." else "It fits the chalk. Is it 'done'?"
        Do.WALK -> if (!potter.seen && p.wide == 1.0) "Drag across the floor to 'walk round' it." else if (p.wide == 1.0) "As thin as a board! Pull its side out: '${asMuch(k.r, "wide")}'." else "Wider: it should look right from 'every' side."
        Do.BLOCK -> if (isRight(yours, (k * k * k).r) == true) "'${big(k * k * k)} bags', just as you said. Each pull copied 'all' the clay there was." else when (bet) { k * k -> "'${k * k * k} bags'. With your $bet it stayed as thin as a board."; k -> "'${k * k * k} bags'. With your $bet it was only pulled one way."; else -> "'${k * k * k} bags', not $yours. Each pull made $k of 'all' the clay there was." }
        Do.FEET -> if (said == 0) "The small one's 4 feet fill '1 tile' together. How many tiles do the big one's fill?" else ""
        Do.REPLAY -> "Once more, from below. Watch its 'feet' at each pull."
        Do.MISSED -> if (missed == null) "'${k * k} tiles'. Which pull did the feet 'not' feel?" else if (missed == Potter.Way.UP) "Right: pulled 'up', the legs only got longer. The feet felt two pulls." else "Pulled ${if (missed == Potter.Way.LONG) "'long'" else "'wide'"}, each foot got $k times bigger. Which one left them alone?"
        Do.LOAD -> if (said < 2) "'${k * k * k} bags' stand on '${k * k} tiles'. How many bags on each tile?" else if (each == k) "Yes, '$k times' as much on each tile: the clay felt three pulls, its feet only two." else "Share them out: ${k * k * k} ÷ ${k * k} = '$k'. The feet missed one pull, so each tile carries $k times as much."
        else -> if (potter.up.v > 3.02) "Over '3 bags' a tile: the legs give way. Back to where it stands." else if (over) "It stands again. For this clay, 3 times as tall is the 'tallest'." else "This wet clay can hold '3 bags' a tile. Make it even taller and see." }
    Place(say, light, high = if (step == Do.BET && k == 3) 224 else 128, pad = { when (step) {
        Do.BET -> if (k == 2) { Reach { Pick("Take one back", light, enabled = bet > 0) { bet--; sounds.pop() }; Pick("Add a bag", light, enabled = bet < 12) { bet++; pop.set(0.0); pop.go(1.0, 220); sounds.pop() } }; Go("That many", light, bet > 0) { stage.answered(clayAsk(2), "$bet", stage = 2); onto(Do.PULL) } }
            else { Line(typed, light, after = "bags"); Keys(typed, { typed = it }, light, 3); Go("That many", light, isRight(typed, 1.r) != null) { val r = org.navgurukul.geometry.core.geo.Exact.parse(typed)?.toDouble() ?: return@Go; bet = r.toInt(); stage.answered(clayAsk(3), asWritten(typed), isRight(typed, Grow.fill(3.r)) == true, stage = 2); onto(Do.PULL) } }
        Do.PULL, Do.WALK -> Reach { for (w in Potter.Way.entries) if (w != Potter.Way.WIDE || step == Do.WALK && potter.seen) { val name = when (w) { Potter.Way.UP -> "Up"; Potter.Way.LONG -> "Long"; else -> "Wide" }; if (step == Do.PULL || w == Potter.Way.WIDE) Pick("$name ×$k", light, on = potter.of(w).v >= k) { pull(w) } }; if (step == Do.WALK && !potter.seen) Pick("Walk round it", light) { potter.turn.go(48.0, 900) } }
        Do.FITS -> Reach { if (!hurried) Pick("Yes, done", light) { hurried = true }; Go("Walk round it", light) { onto(Do.WALK); potter.turn.go(48.0, 1100) } }
        Do.BLOCK -> Go("Look under it", light) { onto(Do.FEET) }
        Do.FEET -> { Steps("$feet ${if (feet == 1) "tile" else "tiles"}", light, "One tile less", "One tile more", feet > 0, feet < 30, { feet-- }) { feet++ }; Go("That many", light, feet > 0 && !potter.busy) { said = 1; stage.answered(tileAsk(k), "$feet", stage = 2); onto(Do.REPLAY) } }
        Do.REPLAY -> Unit
        Do.MISSED -> if (missed != Potter.Way.UP) Reach { for ((w, n) in listOf(Potter.Way.UP to "Up", Potter.Way.LONG to "Long", Potter.Way.WIDE to "Wide")) Pick(n, light, on = missed == w) { missed = w; if (w == Potter.Way.UP) sounds.good() } } else Go(if (k == 2) "Now without a picture" else "What does a tile carry?", light) { onto(if (k == 2) Do.WORDS else Do.LOAD) }
        Do.LOAD -> if (said < 2) { Steps("$each ${if (each == 1) "bag" else "bags"}", light, "One bag less", "One bag more", each > 0, each < 27, { each-- }) { each++ }; Go("On each tile", light, each > 0) { said = 2; stage.answered(loadAsk(k), "$each", stage = 3); if (each == k) sounds.good() } } else Go("Let go of it", light) { onto(Do.SLIDE) }
        Do.SLIDE -> { val v = potter.up.v; fun to(x: Double) { for (w in Potter.Way.entries) potter.of(w).go(x, 420); potter.sag.go(if (x > 3) ((x - 3) * 1.1).coerceAtMost(1.0) else 0.0, 700); if (x > 3) { sounds.thud(); over = true } }; Steps("×${soft(v)}: ${soft(v)} bags a tile", light, "Smaller", "Taller", v > 1.0 && !potter.busy, v < 4 && !potter.busy, { to(v - 0.5) }) { to(v + 0.5) }; Go("Now without a picture", light, over) { onto(Do.WORDS) } }
        else -> Unit } }) { area ->
        val g = remember(area, dp) { Ground(area, if (step == Do.SLIDE) 4.0 else k.toDouble(), dp) }.let { if (step == Do.SLIDE) remember(area, dp, 1) { Ground(area, 4.0, dp, bench = 0.12f) } else it }
        val hands = remember(g) { Hands35(potter, { nowWays(step) }, { step in listOf(Do.PULL, Do.FITS, Do.WALK, Do.BLOCK) }, see = { g.look(g.bigAt, potter) }, dp = dp) { buzz(); sounds.pop() } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A small clay elephant and a big one, ${soft(p.up)} times as tall, ${soft(p.long)} times as long, ${soft(p.wide)} times as wide"; shown = Seen(step.name, p, g.look(g.bigAt, potter)) }
            .fingerFor(step, { o -> hands.down(o) }, { _, by -> hands.move(by) }, { _, _ -> val was = potter.walking; hands.up(); if (was && step == Do.FITS && potter.seen) onto(Do.WALK) })) {
            val see = g.look(g.bigAt, potter); val small = g.look(g.small, potter); val q = potter.pull
            with(bench) { room(g.floor, light, top = g.floor - (g.k * 1.05 * g.u).toFloat()); val side = (1 - abs(potter.turn.v) / 26).coerceIn(0.0, 1.0) * (1 - potter.under.v); if (step != Do.SLIDE) chalk(g.bigAt, g.u, k.toDouble(), side.toFloat())
                stands(small, Pull(), 1.0, dressed = true, tiles = true); stands(see, q, if (step == Do.SLIDE) q.long else k.toDouble(), dressed = step !in listOf(Do.BET, Do.PULL, Do.FITS, Do.WALK), tiles = true) }
            if (step in listOf(Do.PULL, Do.WALK) && !potter.busy) for (w in ways) if (Knobs.shows(w, see) && (step == Do.WALK || w != Potter.Way.WIDE)) knob(Knobs.at(w, see, q, dp), Knobs.way(w, see), potter.held == w)
            // On the bench: what was bet, then all the clay as it grows, or the tiles under the feet.
            val low = size.height - g.floor
            when (step) { Do.BET -> if (k == 2) with(bench) { val row = 6; val b = minOf(low / 3.4f, size.width / 9.6f); shelf(bet, Offset((size.width - 5 * b * 1.42f) / 2, g.floor + low * 0.53f), b, row, pop.v.toFloat()) }
                Do.FEET -> with(bench) { // Four feet make one tile; beside them the tiles laid so far.
                    val s = minOf(low * 0.17f, 25 * dp); val mid = size.width * 0.20f; val at = Offset(mid - s - 11 * dp, g.floor + low * 0.13f); quarters(at, s); geo(set, "4 feet, 1 tile", Offset(mid, at.y + s + 20 * dp), sans(16.sp, light.ink)); for (i in 0 until feet) tile(Offset(size.width * 0.46f + (i % 6) * s * 1.18f, g.floor + low * 0.13f + (i / 6) * s * 1.08f), s) }
                Do.REPLAY, Do.MISSED -> { val s = minOf(low * 0.72f / k, 40 * dp); with(bench) { tiles(Offset(size.width * 0.10f, g.floor + low * 0.18f), s, q, k * k) }; geo(set, "${soft(q.long)} × ${soft(q.wide)} = ${soft(q.tiles)} ${if (q.tiles == 1.0) "tile" else "tiles"}", Offset(size.width * 0.70f, g.floor + low * 0.5f), display(22.sp, light.ink)) }
                Do.LOAD -> with(bench) { val s = minOf(low * 0.76f / k, 44 * dp); val o = Offset(size.width * 0.5f - s * k / 2, g.floor + low * 0.16f); tiles(o, s, Pull.all(k.toDouble()), k * k); if (said > 1) for (j in 0 until k) for (i in 0 until k) for (n in 0 until k) brush.bag(this@Canvas, Look3(0.0, 10.0, o + Offset(s * (i + 0.5f), s * (j + 0.86f) - n * s * 0.27f), s * 0.27f), -0.9f, -0.5f, 0f, 1.8f, 1f, 1f) }
                Do.SLIDE -> Unit
                else -> { bench.brush.bags(this, g.bags, q); val x = g.bags.at.x + g.bag * k * 0.80f; val mid = (x + size.width) / 2; val line = if (step == Do.PULL && q.up == 1.0 && q.long == 1.0) "1 bag" else if (step == Do.BLOCK) "$k × $k × $k = ${k * k * k}" else listOf(q.up, q.long, q.wide).filter { it != 1.0 }.joinToString(" × ") { soft(it) } + if (listOf(q.up, q.long, q.wide).count { it != 1.0 } > 1) " = ${soft(bags)} bags" else " bags"
                    geo(set, line, Offset(mid, g.floor + low * (if (step == Do.BLOCK) 0.36f else 0.5f)), display((if (line.length > 17) 19 else 23).sp, light.ink)); if (step == Do.BLOCK) geo(set, if (k == 2) "2³" else "3³", Offset(mid, g.floor + low * 0.70f), display(27.sp, light.hot)) } } }
        val see = g.look(g.bigAt, potter); for (w in ways) if (Knobs.shows(w, see) && (step == Do.WALK || w != Potter.Way.WIDE)) Knob("knob ${w.name.lowercase()}", when (w) { Potter.Way.UP -> "Pull its back up"; Potter.Way.LONG -> "Pull its tail out"; else -> "Pull its side out" }, Knobs.at(w, see, p, dp)) { pull(w) } } }
private fun nowWays(step: Do) = when (step) { Do.PULL -> listOf(Potter.Way.UP, Potter.Way.LONG); Do.WALK -> listOf(Potter.Way.WIDE); else -> emptyList() }
