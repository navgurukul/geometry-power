package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.GripKeys
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// A tile nobody wants. Swung half round about the middle of a side, copy after copy, it brings all four of its corners to one post, and they fill it. A neat five-sided tile cannot.

/** Copies of a four-sided tile, each a half turn of the one before, so that corner k of copy k lies at the same post. */
internal fun roundPost(q: List<P>): List<List<P>> { val out = ArrayList<List<P>>(); out += q; for (k in 0..2) { val t = out.last(); out += swung(t, mid(t[k], t[k + 1])) }; return out }

/** Corners of tiles nobody wants: no two alike, and no two sides that run side by side. */
internal val ODD = listOf(listOf(75, 95, 80, 110), listOf(65, 110, 85, 100), listOf(80, 115, 70, 95), listOf(70, 95, 80, 115), listOf(105, 65, 100, 90), listOf(85, 105, 60, 110))
/** Tiles with a dent. The dent is their last corner, so that it is the last to come to the post. */
internal val DENTS = listOf(listOf(40, 65, 45, 210), listOf(35, 80, 30, 215), listOf(45, 60, 50, 205), listOf(50, 45, 40, 225), listOf(30, 85, 35, 210), listOf(55, 50, 35, 220))
private enum class Shop { BET, SWING, FLOOR, PULL, FIVE, FAN, FOUR, ASK }
@Composable
internal fun TileWay(stage: Stage) { var beat by remember { mutableStateOf(Shop.BET) }; var bet by remember { mutableStateOf(if (stage.depth >= 4) "dent" else "") }; var mine by remember { mutableStateOf("") }
    when (beat) { Shop.BET, Shop.SWING, Shop.FLOOR -> SwingRound(stage, bet, { bet = it }) { mine = it; beat = if (stage.depth >= 4) Shop.FIVE else Shop.PULL }; Shop.PULL -> PullTheFloor(stage) { beat = Shop.FIVE }; Shop.FIVE, Shop.FAN, Shop.FOUR -> NeatFive(stage) { beat = Shop.ASK }
        Shop.ASK -> { val q = remember { Make.catching(Bug.NEAT, Fam.PAVE, stage.rng, stage.level(), stage.world) }; AskView(stage, q) { stage.done(Keep.post(mine)) } } } }

private fun DrawScope.corner(set: GeoSetter, post: Offset, t: List<P>, k: Int, deg: Int, u: Float, r: Float) { val from = (t[(k + 1) % 4] - t[k]).dir; val by = corners(t)[k]; drawPath(wedge(post, from, by, r), Color.White.copy(alpha = 0.72f)); drawPath(wedge(post, from, by, r), Hue.ink.copy(alpha = 0.7f), style = Stroke(1.3f * u, join = StrokeJoin.Round)); 
    // A narrow corner has its number further out, where it does not touch the numbers beside it.
    stamp(set, "$deg°", post + ray(from + by / 2) * (if (by >= 180) r + 8 * u else (20 * fontScale.coerceAtLeast(1f) * u / kotlin.math.sin(Math.toRadians(by / 2)).toFloat()).coerceIn(r + 8 * u, 64 * u)), u, size = 15f) }

/** Copy after copy comes to the post. Deeper the tile has a dent, and its size is nowhere written: the three corners at the post tell it. */
@Composable
internal fun SwingRound(stage: Stage, bet: String, onBet: (String) -> Unit, next: (String) -> Unit) { val deep = bet == "dent"; val cs = remember { (if (deep) DENTS else ODD).random(stage.rng) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; val q = remember { val t = crooked(cs, stage.rng).turnedBy(stage.rng.nextDouble() * 360); val k = 118.0 / reach(t); t.map { (it - t[0]) * k } }; val all = remember { roundPost(q) }
    var laid by remember { mutableIntStateOf(1) }; var ang by remember { mutableDoubleStateOf(0.0) }; var auto by remember { mutableStateOf(false) }; var nudge by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val full = laid == 4; val ask = deep && laid == 3 && said != cs[3]; val floor by rememberRun("f", stage.still, 2600, full && bet.isNotEmpty())
    fun snap() { laid++; ang = 0.0; auto = false; nudge = false; buzz(); sounds.note(294.0 * Math.pow(2.0, laid / 5.0), 240); if (laid == 4) sounds.good() }
    fun turnTo(a: Double) { if (full || ask) return; ang = a.coerceIn(-180.0, 180.0); if (abs(ang) > 172) snap() }
    val time = rememberFrames(!stage.still, awake) { dt -> if (auto) { awake.stir(); turnTo(ang + (if (ang < 0) -1 else 1) * dt * 330.0) } }
    val say = when { bet.isEmpty() -> "Nobody wants this tile. Could copies 'cover' a floor, with no gap?"; full -> (if (bet == "yes") "You saw it! " else if (deep) "The dent fits. " else "It covers! ") + "All 'four' corners at a post make 360°."
        ask -> if (misses >= 2) "Three corners make ${360 - cs[3]}°. How much is left of '360°'?" else if (said != null) "With $said° the corners would make ${360 - cs[3] + said!!}°. A full turn is '360°'." else "Only the 'dent' is missing at the post. How big is that corner?"
        deep && laid == 1 -> "This tile has a 'dent'. Swing a copy 'half round' about the pin."; deep && laid == 3 -> "Yes, '${cs[3]}°'. Watch it close."; laid == 1 -> "Swing a copy 'half round' about the pin."; laid == 2 -> "Another corner came to the 'post'. Swing the next copy."; else -> "One more. Which corner will come to the 'post'?" }
    Deck(say, Ground.SHOP, pad = { if (bet.isNotEmpty()) Sum(added(cs.take(laid)) + if (full) " = 360°" else if (ask) " + ?" else ""); if (ask) Typing(typed, "°", { typed = it }, max = 3) { said = it; typed = ""; if (it == cs[3]) { sounds.good(); if (stage.still) snap() else { auto = true; awake.stir() } } else { sounds.thud(); misses++ } } else if (bet.isEmpty()) Bar { Tab("Yes, it will", wide = 120.dp) { onBet("yes") }; Tab("No", wide = 90.dp) { onBet("no") } } else if (full) Go("Go on", floor > 0.9f) { next(added(cs) + " = 360°") } else Tab("Half turn", enabled = !auto) { if (stage.still) snap() else { auto = true; awake.stir() } } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val z by rememberRun("z", stage.still, 700, bet.isNotEmpty()); val big = remember(w, h) { View.fit(q, Rect(0f, 0f, w, h), 40 * d, 2.1f * d) }; val far = remember(w, h) { View.fit(all.flatten(), Rect(0f, 0f, w, h), 18 * d, 1.6f * d) }; val v = View(mix(big.at(P.O), far.at(P.O), z), P.O, big.u + (far.u - big.u) * z)
            val pin = all[laid - 1].let { t -> if (laid < 4) mid(t[laid - 1], t[laid]) else P.O }; val was = remember { DoubleArray(1) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; val paving = remember { Paving.byHalfTurns(q).around(P.O, 420.0) }
            Canvas(Modifier.fillMaxSize().testTag("shop").wakes(awake).semantics { contentDescription = if (bet.isEmpty()) "A crooked tile with corners of ${cs.joinToString(", ")} degrees" else "$laid of 4 corners lie at the post" }
                .fingerFor(laid, onDown = { o -> val on = bet.isNotEmpty() && !full && !auto && !ask; if (on) { was[0] = (v.back(o) - pin).dir; trail.clear() }; on }, onMove = { o, _ -> val p = v.back(o); trail += Triple(System.nanoTime() / 1_000_000, p.x, p.y); if (!full && (p - pin).len > 8) { val a = (p - pin).dir; val before = laid; turnTo(ang + half(a - was[0])); was[0] = if (laid != before && laid < 4) (p - all[laid - 1].let { t -> mid(t[laid - 1], t[laid]) }).dir else a } }, onUp = { _, tapped -> if (!tapped) { nudge = stage.hand(trail).most.let { it == Drag.STUCK || it == Drag.STILL }; if (abs(ang) > 120 && !full) { if (stage.still) snap() else auto = true } } })) { val u = density; val t = if (full || bet.isEmpty()) 0f else time.value
                if (bet.isEmpty()) { val b = pathOf(q.map(v::at)).getBounds(); val shelf = b.bottom + 16 * u; drawRoundRect(Color(0xFFB98A55), Offset(24 * u, shelf), Size(size.width - 48 * u, 11 * u), CornerRadius(5 * u)); drawRoundRect(Color(0xFF7A5226), Offset(24 * u, shelf + 11 * u), Size(size.width - 48 * u, 4 * u), CornerRadius(2 * u)) }
                if (full) clipPath(Path().apply { addRect(Rect(Offset.Zero, size)) }) { for ((i, p) in paving.withIndex()) { val g = part(floor, 0.75f * i / paving.size, 0.75f * i / paving.size + 0.2f); if (g > 0 && all.none { a -> (a.reduce(P::plus) / 4.0 far p.ps.reduce(P::plus) / 4.0) < 1 }) glazed(p.ps.map(v::at), if (p.which == 0) 0 else 1, u, alpha = g, floor = true) } }
                for (i in 0 until laid) glazed(all[i].map(v::at), i % 2, u, if (bet.isEmpty()) 3f else 0f)
                if (ask) stamp(set, "?", v.at(P.O) + ray((all[3][0] - all[3][3]).dir + cs[3] / 2.0) * (44 * u), u, Hue.coral, size = 23f, ring = Hue.coral)
                if (!full && !ask && bet.isNotEmpty()) { val now = all[laid - 1]; val end = all[laid]; if (laid == 1 || nudge) drawPath(pathOf(end.map(v::at)), Color(0xFF17285A).copy(alpha = 0.55f), style = Stroke(1.8f * u, pathEffect = dashes(u))); if (abs(ang) > 0.5) glazed(now.map { v.at(spin(it, pin, ang)) }, laid % 2, u, 7f, 0.88f) }
                if (bet.isNotEmpty()) for (i in 0 until laid) corner(set, v.at(P.O), all[i], i, cs[i], u, 24 * u) else { for (i in 0..3) cornerMark(q, i, v, u, set, "${cs[i]}°"); val o = q.map(v::at); val m = o.reduce(Offset::plus) / 4f; val tip = o.minBy { it.y - 0.4f * it.x }; val at = tip + (tip - m) / (tip - m).getDistance() * (34 * u); drawLine(Hue.ink, tip, at, 1.4f * u); stamp(set, "Free", at, u, Color.White, Hue.coral, 16f) }
                if (bet.isNotEmpty()) post(v.at(P.O), u); if (!full && !ask && bet.isNotEmpty()) { val c = v.at(pin); drawCircle(Color.White, 9 * u, c); drawCircle(Hue.coral, 9 * u, c, style = Stroke(2.4f * u)); drawCircle(Hue.coral, 3.4f * u, c)
                    if (abs(ang) < 2) { val r = 34 * u; val a0 = pin.dir - 55 + if (stage.still) 0.0 else 12 * sin(t * 3.0); drawArc(Hue.coral, -a0.toFloat(), -110f, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3 * u, cap = StrokeCap.Round)); val e = c + ray(a0 + 110) * r; arrowTo(e + ray(a0 + 20) * (3 * u), e + ray(a0 + 200) * (9 * u), u, Hue.coral, 3f) } } } } } }

/** The whole floor follows one tile: whatever its four corners are, copies of it leave no gap. */
@Composable
internal fun PullTheFloor(stage: Stage, next: () -> Unit) { var q by remember { mutableStateOf(floorTile(stage.rng)) }; var from by remember { mutableStateOf(P.O) }; var keyed by remember { mutableIntStateOf(0) }; var held by remember { mutableIntStateOf(-1) }; var picked by remember { mutableIntStateOf(-1) }; var tries by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val deep = stage.depth >= 3; val cs = wholeCorners(q); val dent = cs.any { it > 180 }; var dented by remember { mutableStateOf(false) }; LaunchedEffect(dent) { if (dent) { dented = true; sounds.good() } }
    fun move(i: Int, p: P): Boolean { val to = asFarAs(q, i, p, 124.0, 44.0) ?: return false; q = q.toMutableList().also { it[i] = to }; return true }
    val done = if (deep) tries >= 1 && dented || tries >= 6 else tries >= 2
    val say = when { dent -> "Even with a 'dent' it covers. The four corners still make 360°."; deep && tries > 0 -> "Still no gap. Now push one corner 'in', to make a dent."; tries == 0 -> "Pull 'any' corner of the bright tile. The whole floor follows."; tries < 2 -> "No gap anywhere! Try an even 'worse' tile."; else -> "Every four-sided tile covers a floor: its corners 'always' make 360°." }
    Deck(say, Ground.SHOP, pad = { Sum(added(cs) + " = 360°"); if (picked >= 0) GripKeys(P.O, what = "corner", turn = 0.0, slide = 7.0) { m -> if (move(picked, m.apply(q[picked])) && ++keyed % 3 == 0) tries++ }; Go("Go on", done, next) }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = View(Offset(w / 2, h / 2), P.O, 1.0f * d); val set = rememberGeo(); val floor = remember(q, w, h) { Paving.byHalfTurns(q).around(P.O, Offset(w, h).getDistance() / 2.0 / v.u) }
            Canvas(Modifier.fillMaxSize().testTag("floor").semantics { contentDescription = "A floor of one crooked tile. Its corners are ${cs.joinToString(", ")} degrees" }.finger(onDown = { o -> val i = (0..3).minBy { (v.at(q[it]) - o).getDistance() }; held = if (near(v.at(q[i]), o, 40 * d)) i else -1; from = q[i]; true }, onMove = { o, _ -> if (held >= 0) move(held, v.back(o)) }, onUp = { _, tapped -> if (held >= 0) { val moved = from far q[held]; if (tapped && moved < 3) picked = if (picked == held) -1 else held else { if (moved > 5) tries++; picked = -1 } } else if (tapped) picked = -1; held = -1 })) { val u = density
                clipPath(Path().apply { addRect(Rect(Offset.Zero, size)) }) { for (p in floor) glazed(p.ps.map(v::at), if (p.which == 0) 0 else 2, u, alpha = 0.62f, floor = true); glazed(q.map(v::at), 1, u, 4f) }
                val at = q.map(v::at); for (i in 0..3) { if (i == held || i == picked) drawCircle(Hue.gold.copy(alpha = 0.6f), 18 * u, at[i]); drawCircle(Color.White, 9 * u, at[i]); drawCircle(Hue.ink, 6.5f * u, at[i]) }
                // Each number lies in its corner where there is room, or else just outside the tip.
                val seats = seats(u, at); for (i in (0..3).sortedByDescending { cs[it] }) { val from = (q[(i + 1) % 4] - q[i]).dir; val by = corners(q)[i]; val r = 24 * u; val p = wedge(at[i], from, by, r); drawPath(p, Color.White.copy(alpha = 0.75f)); drawPath(p, Hue.ink.copy(alpha = 0.7f), style = Stroke(1.3f * u, join = StrokeJoin.Round))
                    val e = at[i] + ray(from + by / 2) * seat(by, 19 * u, r + 11 * u, 62 * u); stamp(set, "${cs[i]}°", if (seats.free(e)) seats.take(e, 0.0, 0f) else seats.take(at[i], from + by / 2 + 180, 30 * u), u, size = 15f) } }
            for (i in 0..3) QuietSpot("Corner ${i + 1}", v.at(q[i])) { picked = if (picked == i) -1 else i } } } }

/** Honest words for an eye that was [off] degrees too wide (above 0) or too narrow. */
internal fun judged(off: Int) = if (abs(off) <= 3) "A good eye: " else (if (abs(off) > 15) "Much " else "A little ").let { it + if (off > 0) "less: " else "more: " }
/** How wide the fan is before anyone touched it. */
private const val FIRST = 12.0
/** Three neat five-sided tiles leave a gap, or deeper two tiles with more sides. The learner's own fan says how wide it is; then one tile more is tried. */
@Composable
internal fun NeatFive(stage: Stage, next: () -> Unit) { val n = remember { if (stage.depth >= 4) listOf(8, 9, 10).random(stage.rng) else 5 }; val c = wholeCorner(n)!!; val m = 360 / c; val bare = 360 - m * c; val over = c - bare; val more = if (m == 3) "fourth" else "third"; var laid by remember { mutableIntStateOf(0) }; var fan by remember { mutableDoubleStateOf(FIRST) }; var touched by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Int?>(null) }; var four by remember { mutableStateOf(false) }; val turn = remember { stage.rng.nextDouble() * 360 }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val drop by rememberRun("4", stage.still, 700, four); val show by rememberRun("s", stage.still, 900, said != null)
    fun lay() { if (laid < m) { laid++; buzz(); sounds.thud() } }; val fit = laid == m && said == null
    val say = when { four -> "${inWords(m + 1).replaceFirstChar { it.uppercase() }} are '$over°' too wide. This neat tile 'never' covers a floor."; said != null -> judged(said!! - bare) + "the gap is '$bare°'. Could a '$more' tile go in?"; fit -> "How wide is the gap? Open the 'fan' until it looks as wide."; laid == 0 -> "${inWords(n).replaceFirstChar { it.uppercase() }} equal sides, ${inWords(n)} equal corners. Lay it 'round the post'."; else -> "Go on, all 'round' the post." }
    Deck(say, Ground.SHOP, pad = { when { four -> { Sum("${m + 1} × $c° = ${(m + 1) * c}°, and ${(m + 1) * c}° − 360° = $over°"); Go("Go on", onClick = next) }; said != null -> { Sum("360° − $m × $c° = $bare°"); Go("Try a $more") { four = true; sounds.thud() } }; fit -> { Bar { Hold("Narrower", "Make the fan narrower") { touched = true; fan = (fan - 3).coerceAtLeast(4.0) }; Hold("Wider", "Make the fan wider") { touched = true; fan = (fan + 3).coerceAtMost(120.0) } }; Go("That wide", touched) { said = fan.roundToInt(); if (stage.estimated(Sense.ANGLE, fan, bare.toDouble())) sounds.good() else sounds.pop() } }; else -> { Sum(if (laid == 0) "$c° each" else added(List(laid) { c })); Tab("Lay one") { lay() } } } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val far = if (n == 5) 1.72f else 2 * middle(n) + 0.08f; val low = if (laid == m && !four) 92 * d else 0f; val v = View(Offset(w / 2, (h - low) / 2), P.O, min((h - low) / 2 / far, w / 2 / far).coerceAtMost(98 * d)); val base = Offset(w / 2 - 62 * d, h - 14 * d)
            Canvas(Modifier.fillMaxSize().testTag("five").semantics { contentDescription = if (fit) "$m tiles round a post, and a gap. Your fan is ${fan.roundToInt()} degrees wide" else "$laid tiles with $n sides round a post" }.finger(onDown = { o -> if (fit && o.y > h - low - 30 * d) true else laid < m }, onMove = { o, _ -> if (fit) { val a = View(base, P.O, 1f).back(o).dir; val now = (if (a > 200) 4.0 else a).coerceIn(4.0, 120.0); if (abs(now - FIRST) > 1) touched = true; fan = now } }, onUp = { _, tapped -> if (tapped && laid < m) lay() })) { val u = density; val o = v.at(P.O); val seats = seats(u)
                for (i in 0 until laid) glazed(tile(n, 1.0).turnedBy(turn + i * c).map(v::at), 2 + i, u)
                if (laid < m) { val t = tile(n, 1.0).turnedBy(turn + laid * c); drawPath(pathOf(t.map(v::at)), Hue.ink.copy(alpha = 0.5f), style = Stroke(1.8f * u, pathEffect = dashes(u))) }
                val gap = turn + m * c; if (laid == m && !four) { empty(o, gap, bare.toDouble(), v.u * 0.98f, u); stamp(set, if (said != null) "$bare°" else "?", o + ray(gap + bare / 2.0) * (v.u * 1.12f), u, Hue.coral, size = 19f, ring = Hue.coral) }
                if (four) { glazed(tile(n, 1.0).turnedBy(gap).map { v.at(it) + ray(gap + c / 2.0) * (70 * u * (1 - ease(drop))) }, 1, u, 14 * (1 - ease(drop)) + 5, 0.84f); if (drop > 0.9f) { empty(o, gap + bare, over.toDouble(), v.u * 0.7f, u); stamp(set, "$over° too wide", seats.take(o, gap + bare + over / 2.0, v.u * (if (n == 5) 1.1f else 1.5f), 58f), u, Hue.coral, size = 16f) } }
                for (i in 0 until laid) stamp(set, "$c°", seats.take(o, turn + i * c + c / 2.0, v.u * 0.62f), u, size = 15f)
                post(o, u)
                if (laid == m && !four) { val r = 104 * u; foam(base, 0.0, fan, r, u); drawLine(Hue.ink, base, base + ray(0.0) * (r + 6 * u), 3 * u, StrokeCap.Round); val e = base + ray(fan) * r; drawLine(Hue.ink, base, e, 3 * u, StrokeCap.Round); if (said == null) { drawCircle(Color(0x33000000), 13 * u, e + Offset(0f, 2 * u)); drawCircle(Color(0xFF7B3FE4), 12 * u, e); drawCircle(Color.White, 4 * u, e) } else { drawLine(Hue.good, base, base + ray(bare.toDouble()) * (r * show), 3 * u, StrokeCap.Round, dashes(u)); stamp(set, "$said°", base + ray(fan / 2) * (r + 30 * u), u, size = 17f) } } } } } }
