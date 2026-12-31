package org.navgurukul.geometry.g38

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.pow
import kotlin.math.roundToInt

// "Pull the ground under her": the signature. Three walks and three square corners bring her home on a small moon.

@Composable internal fun PullGround(stage: Stage) = when { stage.depth <= 1 -> Home(stage); stage.depth == 2 -> Slices(stage); else -> Shrinking(stage) }

private val THREE = listOf(Tile.ON, Tile.RIGHT, Tile.RIGHT)
/** She starts at a slant the learner has not met: a turned route is the same route. */
@Composable internal fun rememberLean(stage: Stage) = remember { 90.0 + tilted(stage).deg.coerceIn(-32.0, 32.0) }

// ---------------------------------------------------------------- depth 1: home, against all paper sense

private enum class Beat { BET, YARD, SHOWN, BET2, MOON, HOME, SUM }

@Composable private fun Home(stage: Stage) { var ask by remember { mutableStateOf(false) }; var roam by remember { mutableStateOf(false) }; val pal = remember { stage.scene() }; val who = pal.who
    if (ask) { Question(stage, remember { Make.walk(Ground.MOON, listOf(Tile.ON, Tile.LEFT, Tile.LEFT, Tile.ON)) }) { stage.done(Keepsake("On a ball, three straight walks with three square corners can bring you home. The corners pass 180°.", "90° + 90° + 90° = 270°", "$who drove 100 m three times on a moon 400 m round.")) }; return }
    if (roam) { Own(stage, 2, !pal.girl) { roam = false; ask = true }; return }
    val lean = rememberLean(stage); val start = remember { Aim.random(stage.rng) }; val yard = remember { Drive(THREE, lean, start) }; val moon = remember { Drive(THREE, lean, start) }; val orb = remember { Orb(stage.rng.nextInt()) }; var beat by remember { mutableStateOf(Beat.BET) }
    var flag by remember { mutableStateOf<P?>(null) }; var pin by remember { mutableStateOf<V3?>(null) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val seen = remember { mutableStateOf(setOf(0)) }; val look = remember { Looking(moon.aim) }
    val d = if (beat <= Beat.SHOWN) yard else moon; fun legged() { buzz(); if (d.over) { sound.good(); if (d === yard) beat = Beat.SHOWN else { beat = Beat.HOME; look.aim = moon.aim } } }
    rememberDriving(d, stage.still) { legged() }; look.Runs(stage.still) { i -> seen.value += i; sound.pop() }
    val truth = yard.flat(3); val near = flag?.let { (it far truth) < 30 } ?: false; val guessed = pin?.let { Ball.gap(it, moon.end) < 25 } ?: false; val all = seen.value.size == 3
    Place(Airs.night, when (beat) { Beat.BET -> "$who drives these three walks. Where will she stop?"; Beat.BET2 -> "The same walks on a 'moon' 400 m round. Where will she stop?"; Beat.SHOWN -> if (near) "Just where your flag stands: '100 m' from home." else "Three sides of a square: she stops '100 m' from home."
        Beat.HOME -> if (guessed) "'Home', as you said! Now tap each corner to look straight down at it." else "'Home'! Tap each corner to look straight down at it."
        Beat.SUM -> "Three square corners: '270°'. On paper a triangle has 180°."; else -> if (d.lost) "Pull the ground 'back', the way the arrow points." else if (d.leg == 0) "Pull the ground 'back' under her, and she drives on." else if (d.leg == 1) "A square corner to her right. Pull again." else "And right once more." },
        when (beat) { Beat.BET -> "Tap the yard to plant your flag."; Beat.BET2 -> "Tap the moon to plant your flag."; Beat.HOME -> "From above, a corner shows its true size."; Beat.SUM -> "She never turned on a side."; else -> "" }, back = { stars() }, boy = !pal.girl, pad = { when (beat) {
            Beat.BET, Beat.BET2 -> { Keys { Leg(Tile.ON); Leg(Tile.RIGHT); Leg(Tile.RIGHT) }; Keys { if (beat == Beat.BET2) Cap("On the far side", on = pin != null && Ball.gap(pin!!, moon.stop(0)) > 91) { pin = -moon.stop(0) }; Go("That is my bet", if (beat == Beat.BET) flag != null else pin != null) { beat = if (beat == Beat.BET) Beat.YARD else Beat.MOON } } }
            Beat.SHOWN -> Go("On to the moon") { beat = Beat.BET2 }; Beat.YARD, Beat.MOON -> { Keys { Note("${(d.leg * 100 + d.on).roundToInt()} m") }; Steps(d) { legged() } }
            Beat.HOME -> { Note(List(seen.value.size) { "90°" }.joinToString(" + ") + if (all) " = 270°" else "", on = all); if (all) Go("Go on") { beat = Beat.SUM } else Cap("Next corner") { look.to((0..2).first { it !in seen.value }, moon.stop((0..2).first { it !in seen.value })) } }
            Beat.SUM -> Keys { Cap("Pull my own triangle") { roam = true }; Go("Now you") { ask = true } } } }) {
        if (beat <= Beat.SHOWN) YardDrive(yard, 1.45f, flag, if (beat == Beat.BET) { p -> flag = p } else null, "yard") { legged() }
        else MoonDrive(orb, moon, if (beat >= Beat.HOME) look.aim else moon.aim, pin, when (beat) { Beat.BET2 -> { p -> pin = p }; else -> null }, corners = if (beat >= Beat.HOME) seen.value else null, onCorner = { i -> if (beat == Beat.HOME) look.to(i, moon.stop(i)) }) { legged() } } }

/** Rolls the ball until a chosen place lies in the middle. */
internal class Looking(start: Aim) { var aim by mutableStateOf(start); private var goal by mutableStateOf<Pair<Int, V3>?>(null); private var from = start; private var t = 0f
    fun to(i: Int, p: V3) { from = aim; goal = i to p; t = 0f }
    @Composable fun Runs(still: Boolean, onThere: (Int) -> Unit) { rememberFrames(goal != null) { dt -> val g = goal ?: return@rememberFrames; t = if (still) 1f else (t + dt / 0.75f).coerceAtMost(1f); aim = from.to(g.second, part(t, 0f, 1f).toDouble()); if (t >= 1f) { goal = null; onThere(g.first) } } } }

/** The rover in the yard. With [onFlag] a tap plants a flag; without, a finger pulls the ground. */
@Composable internal fun BoxWithConstraintsScope.YardDrive(d: Drive, metre: Float, flag: P?, onFlag: ((P) -> Unit)?, tag: String, modifier: Modifier? = null, color: Color = PAINT, moves: List<Drive> = listOf(d), onLeg: () -> Unit) { val mid = d.flat(d.order.size) * 0.5 + d.flat(1) * 0.25
    val says = "A flat yard with a slab every 50 metres. The rover ${if (d.over) "has done all the walks" else "is on walk ${d.leg + 1}"}."; val m = modifier ?: Modifier.fillMaxSize()
    Box(m) { BoxWithConstraints(Modifier.fillMaxSize()) { Yard(tag, says, metre, { if (onFlag != null) mid else d.place }, step = d.leg to (onFlag != null), onDown = { p -> onFlag?.invoke(p); onFlag != null || !d.over }, onMove = { by, px -> if (onFlag == null) { var hit = false; for (x in moves) hit = x.pull(by, px) || hit; if (hit) onLeg() } },
        spots = { plot -> if (onFlag != null) { val f = d.flat(1); val r = P(f.y, -f.x); for ((n, p) in listOf("The start" to P.O, "100 m ahead of the start" to f, "100 m to the right of the start" to r, "Ahead and to the right" to f + r)) QuietSpot("$n, in the yard", plot.at(p)) { onFlag(p) } } }) { p ->
        painted(p, d.walked(), color); post(p.at(P.O), color); if (flag != null) post(p.at(flag), GOLD); val at = p.at(d.place); if (onFlag == null && !d.over) hint(at, d.way(), GOLD); rover(at, d.way(), color) } } } }

/** The rover in the middle of the moon. [corners]: which corners have been looked at; then the rover is parked. */
@Composable internal fun BoxWithConstraintsScope.MoonDrive(orb: Orb, d: Drive, aim: Aim, pin: V3?, onPin: ((V3) -> Unit)?, corners: Set<Int>? = null, onCorner: (Int) -> Unit = {}, most: Int = 128, color: Color = PAINT, tag: String = "moon", moves: List<Drive> = listOf(d), onLeg: () -> Unit) { val set = rememberGeo()
    Globe(orb, tag, "A small moon, 400 metres round. The rover ${if (d.over) "has done all the walks" else "is on walk ${d.leg + 1}"}.", most, step = Triple(d.leg, onPin != null, corners != null), onDown = { o -> if (onPin != null) { if (orb.has(o, 1.12f)) onPin(orb.under(o)); true } else true },
        onMove = { _, by -> if (onPin == null && corners == null) { var hit = false; for (x in moves) hit = x.pull(by, orb.r * (PI / 2).toFloat() / 100) || hit; if (hit) onLeg() } }, onUp = { o, tapped -> if (corners != null && tapped) (0..2).minByOrNull { (orb.at(d.stop(it)) - o).getDistance() + if (orb.near(d.stop(it)) < -0.1) 9999f else 0f }?.let { if ((orb.at(d.stop(it)) - o).getDistance() < orb.r * 0.4f) onCorner(it) } },
        spots = { if (onPin != null) { val a = d.stop(0); val h = aim.heading(d.lean); val r = aim.heading(d.lean - 90); for ((n, p) in listOf("The start" to a, "The edge ahead" to h, "The edge on the right" to r, "The edge on the left" to -r)) QuietSpot("$n, on the moon", orb.at(p)) { onPin(p) } } }) { o -> o.aim = aim
        with(o) { ball(); val ls = d.legs(); if (corners != null) fill(listOf(d.stop(0), d.stop(1), d.stop(2)), color.copy(alpha = 0.22f))
            for (l in ls) road(l.from, l.ahead, l.deg, color, 5f, wet = true); val home = d.stop(0)
            if (corners != null) for (i in 0..2) { val a = d.stop(i); val p = Ball.ahead(a, d.stop((i + 1) % 3)); val q = Ball.ahead(a, d.stop((i + 2) % 3)); if (p != null && q != null) { bend(a, p, q, if (i in corners) INK else INK.copy(alpha = 0.45f), 13.0, 3f); if (i in corners && near(a) > 0.95) plate(set, "90°", inside(a, p, q, 31.0)) } }
            if (pin != null) flag(pin, GOLD); flag(home, color); if (corners == null) { if (onPin == null && !d.over) hint(c, d.way(), GOLD, 34f, 46f); rover(c, d.way(), color) } } } }

// ---------------------------------------------------------------- anyone's own triangle

/** The shortest walk that counts. With shorter ones the whole number for the total could come out as 180°, and that would be a lie. */ internal const val LEAST = 20.0
/** Two free pulls and the straight way home. [least]: how many triangles before she may go on. */
@Composable internal fun Own(stage: Stage, least: Int, boy: Boolean = false, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; var aim by remember { mutableStateOf(Aim.random(stage.rng)) }; var legs by remember { mutableStateOf(listOf<Leg>()) }; var way by remember { mutableDoubleStateOf(75.0) }; var on by remember { mutableDoubleStateOf(0.0) }; var from by remember { mutableStateOf(aim) }
    var home by remember { mutableStateOf(aim.out) }; val totals = remember { mutableStateOf(listOf<Int>()) }; var back by remember { mutableDoubleStateOf(-1.0) }; var note by remember { mutableStateOf("") }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val slop = with(LocalDensity.current) { 12.dp.toPx() }; var gone by remember { mutableStateOf(Offset.Zero) }; val set = rememberGeo(); val done = legs.size == 3
    fun straightOn() = legs.isNotEmpty() && Ball.ahead(from.out, home)?.let { h -> abs((from.heading(way) cross h).len) < 0.03 } == true
    fun drop() { if (on < LEAST) { if (on > 2) note = "Too short a walk to see. Pull her '20 m' or more."; on = 0.0; aim = from; return }; if (straightOn()) { note = "That is still one straight line. Turn her first."; on = 0.0; aim = from; return }; legs = legs + Leg(from.out, from.heading(way), Ball.deg(on)); from = aim; on = 0.0; note = ""; buzz() }
    fun go(by: Double) { on = (on + by).coerceIn(0.0, 130.0); aim = from.go(way, Ball.deg(on)) }
    val look = remember { Looking(aim) }; look.Runs(stage.still) { }; val trip = if (legs.size == 2) Ball.gap(from.out, home) else 0.0
    rememberFrames(back >= 0) { dt -> if (back < 0 || legs.size != 2) return@rememberFrames; back = if (stage.still) trip else back + dt * 130; if (back >= trip) { val a = from.out; val l = Leg(a, Ball.ahead(a, home)!!, trip); legs = legs + l; back = -1.0; val ps = listOf(home, legs[0].end, a); totals.value += Ball.corners(ps[0], ps[1], ps[2]).sum().roundToInt(); aim = from.to(home); look.aim = aim; look.to(0, (ps[0] + ps[1] + ps[2]).unit); sound.good() } else aim = from.to(home, back / trip) }
    val ps = if (done) listOf(home, legs[0].end, legs[1].end) else emptyList(); val cs = if (done) Ball.corners(ps[0], ps[1], ps[2]) else emptyList(); val whole = if (done) fair(cs) else emptyList()
    fun again() { from = Aim.random(stage.rng); aim = from; home = from.out; legs = emptyList(); on = 0.0; note = "" }
    val enough = totals.value.size >= least; val low = totals.value.minOrNull()
    Place(Airs.night, note.ifEmpty { if (done) if (enough) "More than 180° 'every' time. A smaller one comes closer." else "The corners total '${whole.sum()}°'. Can you pull one that comes nearer to 180°?" else if (back >= 0) "Straight home." else if (legs.isEmpty()) "Pull her 'any' way you like. Let go to turn." else if (legs.size == 1) "Now another way." else "Send her straight home." }, if (!done && legs.size < 2 && note.isEmpty()) "Her heading holds while you pull." else "", back = { stars(9) }, boy = boy, pad = {
        if (totals.value.isNotEmpty()) Keys { for (t in totals.value.takeLast(4)) Note("$t°", on = t == low) }
        if (done) Keys { Cap("Another one") { again() }; if (enough) Go("Go on") { leave() } } else if (legs.size == 2) Go("Straight home", back < 0) { back = 0.0 } else Keys { Cap("Turn 15°", enabled = on == 0.0) { way -= 15 }; Cap("Forward 10") { note = ""; go(10.0) }; Cap("Turn here", enabled = on >= LEAST) { drop() } } }) {
        Globe(orb, "moon", if (done) "A triangle on the moon. Its corners are ${whole.joinToString { "$it°" }}." else "A small moon with a rover in the middle", 128, step = legs.size to (back >= 0), onDown = { gone = Offset.Zero; note = ""; legs.size < 2 },
            onMove = { _, by -> gone += by; val u = gone; if (on == 0.0 && u.getDistance() >= slop) way = (atan2(u.y.toDouble(), -u.x.toDouble()) / RAD / 15).roundToInt() * 15.0; if (u.getDistance() >= slop) { val w = way * RAD; val along = -(u.x * kotlin.math.cos(w) - u.y * kotlin.math.sin(w)); on = 0.01; go(Ball.metres(along / orb.r / RAD) - 0.01) } }, onUp = { _, tapped -> if (!tapped) drop() }) { o -> o.aim = if (done) look.aim else aim
            with(o) { ball(); if (done) fill(ps, PAINT.copy(alpha = 0.22f)); for (l in legs) road(l.from, l.ahead, l.deg, PAINT, 5f, wet = true); if (on > 0) road(from.out, from.heading(way), Ball.deg(on), PAINT, 5f, wet = true); if (back >= 0) between(from.out, aim.out, PAINT, 5f, wet = true)
                if (done) for (i in 0..2) { val a = Ball.ahead(ps[i], ps[(i + 1) % 3])!!; val b = Ball.ahead(ps[i], ps[(i + 2) % 3])!!; bend(ps[i], a, b, INK, 11.0); plate(set, "${whole[i]}°", at(Ball.on(ps[i], -(a + b).unit, 13.0)), 16f) } else { flag(home, PAINT); val facing = if (back >= 0) Ball.ahead(aim.out, home)?.let { atan2(it dot aim.up, it dot aim.right) / RAD } ?: way else way; if (back < 0 && legs.size < 2 && on == 0.0) hint(c, facing, GOLD, 34f, 40f); rover(c, facing, PAINT) } } } } }

// ---------------------------------------------------------------- depth 2: two rovers, and the corner their gap becomes

@Composable private fun Slices(stage: Stage) { var step by remember { mutableIntStateOf(0) }; when (step) { 0 -> Race(stage, remember { stage.scene().who }) { step = 1 }; 1 -> Slide(stage) { step = 2 }; 2 -> Own(stage, 3) { step = 3 }
    else -> Question(stage, remember { Make.of(stage.rng, Make.PEEL, stage.world, stage.level(), Bug.TOTAL) }) { stage.done(Keepsake("Two paths square to one road on a ball meet. The gap between them becomes the top corner, on top of 180°.", "total = 180° + top corner", "50 m apart on a moon 400 m round: 90° + 90° + 45° = 225°.")) } } }

/** Two rovers on one road, 50 m apart, pulled on together over both grounds. Neither turns. */
@Composable internal fun Race(stage: Stage, who: String, leave: () -> Unit) { val gap = 50.0; val orb = remember { Orb(stage.rng.nextInt()) }; val start = remember { Aim.random(stage.rng) }; var bet by remember { mutableStateOf<Int?>(null) }; var going by remember { mutableStateOf(false) }; var on by remember { mutableDoubleStateOf(0.0) }; var auto by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val other = if (who == "Dev") "Sam" else "Dev"
    val over = on >= 100; val now = Ball.apart(gap, on); val said = now.roundToInt()
    fun go(by: Double) { if (over || by == 0.0) return; val was = on; on = (on + by).coerceIn(0.0, 100.0); if (on > 97) on = 100.0; if (was < 50 && on >= 50) buzz(); if (on >= 100) { auto = false; buzz(); sound.thud() } }
    rememberFrames(auto) { dt -> if (auto) go(if (stage.still) 200.0 else dt * 42.0) }
    Place(Airs.night, if (over) if (bet == 0) "They 'bump', as you said! Nobody turned, not even once." else "They 'bump'! Nobody turned, not even once." else if (going) if (on < 5) "Pull the ground 'back' under them both." else if (on < 45) "Watch the gap on the moon." else "Neither turns. Look at the 'gap'." else "$who and $other drive straight on. How far apart after '100 m'?", if (over) "In the flat yard they are still 50 m apart." else if (!going) "Say it for the moon." else "", high = 128, back = { stars(4) }, pad = {
        if (!going) { Strip("Gap on the moon after 100 metres", bet, 0..100, 10, " m", 50) { bet = it }; Go("Drive on", bet != null) { going = true } } else if (over) Go("What became of the gap?") { leave() } else { Keys { Note("${on.roundToInt()} m on") }; Keys { Cap("Forward 10") { go(10.0) }; Cap("Forward 100") { auto = true } } } }) {
        val high = maxHeight; Column(Modifier.fillMaxSize()) { BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { Globe(orb, "moon", "The moon. The two rovers are $said metres apart.", 128, step = going, onDown = { going && !over }, onMove = { _, by -> go(Ball.metres(by.y / orb.r / RAD)) }) { o -> val g = Ball.deg(gap) / 2; val a = start.go(180.0, g).out; val b = start.go(0.0, g).out; val up = start.up; val t = Ball.deg(on); o.aim = start.go(90.0, t)
                with(o) { ball(); road(start.go(180.0, 180.0).out, -start.right, 360.0, Color.White.copy(alpha = 0.75f), 3f); for ((p, k) in listOf(a to PAINT, b to PAINT2)) { road(p, up, t, k, 5f, wet = true); for (s in listOf(-1.0, 1.0)) if (on < 60 && (p === a) == (s < 0)) bend(p, up, (up cross p) * s, INK, 8.0, 2f, fill = false) }
                    val p = Ball.on(a, up, t); val q = Ball.on(b, up, t); if (on < 100) { between(p, q, INK, 2.5f, dashed = true) }
                    for ((v, k, s) in listOf(Triple(p, PAINT, -1f), Triple(q, PAINT2, 1f))) { val h = up * cosd(t) - (if (v === p) a else b) * sind(t); if (on >= 100) rover(at(v) + Offset(s * 13.dp.toPx(), 0f), 90.0 - s * 22.5 + 180 * 0, k, 0.8f) else rover(v, h, k, 0.8f) }
                    if (over) for (i in 0..7) { val w = i * 45.0 + 20; val u = Offset(cosd(w).toFloat(), sind(w).toFloat()); drawLine(GOLD, c + u * 34.dp.toPx(), c + u * 46.dp.toPx(), 3.5.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round) }
                    plate(set, if (over) "0 m" else "$said m", Offset(c.x, c.y - 38.dp.toPx())) } } }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(if (high.value < 400) 0.42f else 0.5f)) { Yard("yard", "The flat yard. The two rovers stay 50 metres apart.", 1.15f, { P(0.0, on) }, step = going, onDown = { going && !over }, onMove = { by, px -> go((by.y / px).toDouble()) }) { p -> painted(p, listOf(P(-200, 0), P(200, 0)), Color.White.copy(alpha = 0.7f)); for ((x, k) in listOf(-25.0 to PAINT, 25.0 to PAINT2)) { painted(p, listOf(P(x, 0.0), P(x, on)), k) }
                val l = p.at(P(-25.0, on)); val r = p.at(P(25.0, on)); drawLine(INK, l, r, 2.5.dp.toPx()); rover(l, 90.0, PAINT, 0.62f); rover(r, 90.0, PAINT2, 0.62f); plate(set, "50 m", Offset(p.at(P(0.0, on)).x, l.y - 24.dp.toPx()), 15f) } } } } }

/** The moon seen from straight above the place where they bumped: the road is its rim, and the gap on the rim is the corner in the middle. */
@Composable internal fun Slide(stage: Stage, goals: List<Int> = remember { listOf(216, listOf(252, 279, 306).random(stage.rng)) }, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()).also { it.aim = Aim.random(stage.rng) } }; var gap by remember { mutableIntStateOf(50) }; var done by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; /* What the last gap that was handed in made, until the rover moves again. */ var told by remember { mutableStateOf<Int?>(null) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val low = remember { 225.0 + stage.rng.nextInt(5) * 10 }
    val deg = gap * 9 / 10; val total = 180 + deg; val goal = goals.getOrNull(done); val hit = goal == null; /* The second time the sum is hers to work out: it is shown when she has said it. */ val dark = !hit && done > 0 && told == null
    fun to(g: Int) { if (hit) return; val n = g.coerceIn(10, 190); if (n != gap) { gap = n; moved = true; told = null; buzz() } }
    fun say() { if (total == goal) { sound.good(); done++; told = null; if (done == goals.size) moved = false } else { told = total; sound.thud() } }
    Place(Airs.night, if (hit) "$gap m of the 400 m round is '$deg°'. That is what goes on top of 180°." else if (done == 0 && !moved) "Now from above: the road is the 'rim', and the gap is the 'top corner'." else if (told != null) "That makes '$told°', not $goal°. $gap m of 400 m is $deg° at the top." else if (done > 0) "Now with the sum 'hidden'. Make the corners total '$goal°'." else "Slide the teal rover. Make the corners total '$goal°'.", if (hit) "" else if (done == 0 && !moved) "Slide the teal rover along the rim." else if (done > 0) "Slide it again." else "", back = { stars(4) }, pad = {
        Keys { Note(if (dark) "90° + 90° + ? = $goal°" else "90° + 90° + $deg° = $total°", on = !dark && total == goal || hit) }; Keys { if (hit) Go("Go on") { leave() } else { Cap("10 m closer") { to(gap - 10) }; Cap("10 m wider") { to(gap + 10) }; Go("This one", if (done == 0) total == goal else told == null && total != goals[done - 1]) { say() } } } }) {
        Globe(orb, "moon", "The moon from above. The rovers are $gap metres apart on the rim" + if (dark) ". The top corner is not told." else ", and the top corner is $deg degrees.", 132, step = done, onDown = { !hit }, onMove = { o, _ -> val w = atan2((orb.c.y - o.y).toDouble(), (o.x - orb.c.x).toDouble()) / RAD; val g = ((w - low) % 360 + 360) % 360; to((g / 9).roundToInt() * 10) }) { o -> with(o) { ball(); val u = aim.heading(low); val v = aim.heading(low + deg); drawArc(GOLD.copy(alpha = 0.42f), -(low + deg).toFloat(), deg.toFloat(), true, c - Offset(r, r), androidx.compose.ui.geometry.Size(r * 2, r * 2)); row(aim.out, 0.0, Color.White.copy(alpha = 0.9f), 4f)
                for ((h, k) in listOf(u to PAINT, v to PAINT2)) road(aim.out, h, 90.0, k, 5f, wet = true); bend(aim.out, u, v, INK, 18.0, 3f); val half = u * cosd(deg / 2.0) + (aim.out cross u) * sind(deg / 2.0); plate(set, if (dark) "?" else "$deg°", at(Ball.on(aim.out, half, if (deg < 40) 44.0 else 33.0)))
                for ((w, k, s) in listOf(Triple(low, PAINT, 1), Triple(low + deg, PAINT2, -1))) { val p = c + Offset(cosd(w).toFloat(), -sind(w).toFloat()) * r; val i = Offset(-cosd(w).toFloat(), sind(w).toFloat()); val n = Offset(-sind(w).toFloat(), -cosd(w).toFloat()) * s.toFloat(); val q = 12.dp.toPx(); val e = p + i * 3.dp.toPx(); drawLine(INK, e + i * q, e + i * q + n * q, 2.5.dp.toPx()); drawLine(INK, e + n * q, e + i * q + n * q, 2.5.dp.toPx()); rover(p, w + 180, k, 0.72f) }
                val m = low + deg / 2.0; plate(set, "$gap m", c + Offset(cosd(m).toFloat(), -sind(m).toFloat()) * (r * 1.14f), 16f) } } } }

// ---------------------------------------------------------------- depth 3: make it small, and count how many cover the ball

@Composable private fun Shrinking(stage: Stage) { var step by remember { mutableIntStateOf(0) }; when (step) { 0 -> Shrink(stage) { step = 1 }; 1 -> Covering(stage) { step = 2 }
    else -> Question(stage, remember { Make.cover(stage.rng.nextBoolean(), listOf(4, 12, 20, 24, 48).random(stage.rng)) }) { stage.done(Keepsake("What a triangle on a ball has over 180° is its share of the ball, times 720°. On a floor that is next to nothing.", "total = 180° + 720° × share", "One eighth of the moon: 180° + 90° = 270°. With sides of 10 m: 180.6°.")) } } }

private val MARKS = listOf(100, 50, 25, 10)
/** A turn that the eye notices, to either side. */ internal fun tilt(stage: Stage) = stage.rng.nextDouble(12.0, 42.0) * if (stage.rng.nextBoolean()) 1 else -1
/** Equal sides, pulled shorter and shorter. The corner follows the finger; when it lets go we go down with the triangle, until the ground looks like a floor. */
@Composable internal fun Shrink(stage: Stage, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; val base = remember { Aim.random(stage.rng) }; /* The triangle lies turned, never level. */ val lies = remember { base.turned(tilt(stage)) }; var side by remember { mutableDoubleStateOf(100.0) }; var bet by remember { mutableStateOf<Int?>(null) }; var going by remember { mutableStateOf(false) }; val got = remember { mutableStateOf(setOf(100)) }; val set = rememberGeo(); val buzz = rememberBuzz(); val sound = LocalSounds.current
    var zoom by remember { mutableDoubleStateOf(1.0) }; var held by remember { mutableStateOf(false) }; var off by remember { mutableDoubleStateOf(0.0) }; val goal = (100 / side).pow(0.82)
    rememberFrames(!held && abs(zoom - goal) > 0.004) { dt -> zoom = if (stage.still) goal else zoom + (goal - zoom) * (1 - kotlin.math.exp(-dt * 6.0)); if (abs(zoom - goal) <= 0.004) zoom = goal }
    val each = Ball.equal(Ball.deg(side)); val total = each * 3; val all = got.value.size == MARKS.size; fun said(s: Int) = Ball.equal(Ball.deg(s.toDouble())) * 3;
        fun show(x: Double) = if (x < 182) num(x) else num(x, 0)
    /** How far a corner is from the middle of the picture, in pixels, and the side that puts it there. */
    fun reach(s: Double) = orb.r * zoom * 2 * sind(Ball.deg(s) / 2) / kotlin.math.sqrt(3.0);
        fun sideAt(px: Double) = Ball.metres(2 * kotlin.math.asin((px / (orb.r * zoom) * kotlin.math.sqrt(3.0) / 2).coerceIn(0.0, 0.7071)) / RAD)
    fun to(s: Double) { var n = s.coerceIn(10.0, 100.0); MARKS.firstOrNull { abs(it - n) < it * 0.045 }?.let { n = it.toDouble(); if (it !in got.value) { got.value += it; buzz(); sound.pop() } }; side = n }
    Place(Airs.night, if (!going) "With sides of 100 m the corners total '270°'. And with '50 m'?" else if (all) "Small triangles hardly notice the ball. So the paper rules work on 'floors'." else if (50 !in got.value) "Pull a corner 'in', until the sides are 50 m." else "'${show(said(got.value.min()))}°' with ${got.value.min()} m. Pull it smaller still.", if (going && !all && bet != null && got.value == setOf(100, 50)) (if (abs(bet!! - said(50)) <= maxOf(5.0, stage.slack(org.navgurukul.geometry.core.learn.Sense.ANGLE, said(50) - 180.0))) "You said $bet°. Very close!" else "You said $bet°.") else "", high = 128, back = { stars(5) }, pad = {
        if (!going) { Strip("Total with sides of 50 metres", bet, 180..300, 5, "°", 30) { bet = it }; Go("Now pull it", bet != null) { going = true } }
        else { Keys { for (m in MARKS) if (m in got.value) Note("$m m: ${show(said(m))}°", on = m.toDouble() == side, size = 16) }; if (all) Go("Why is there extra?") { leave() } else Keys { Note("${num(side, 0)} m"); Cap("Shorter") { to(MARKS.firstOrNull { it < side - 0.5 }?.toDouble() ?: 10.0) } } } }) {
        Globe(orb, "moon", "A triangle with sides of ${num(side, 0)} metres. Its corners total ${show(total)} degrees.", 122, step = going to all, onDown = { o -> held = going && !all; off = reach(side) - (o - orb.c).getDistance(); held }, onMove = { o, _ -> to(sideAt((o - orb.c).getDistance() + off)) }, onUp = { _, _ -> held = false }) { o -> o.aim = base; val home = o.r; o.r = (home * zoom).toFloat()
            with(o) { ball(); val h = OnMoon.even(side).map { v -> lies.right * v.x + lies.up * v.y + lies.out * v.z }; fill(h, PAINT.copy(alpha = 0.24f)); for (i in 0..2) between(h[i], h[(i + 1) % 3], PAINT, 5f, wet = true)
                for (i in 0..2) { val a = Ball.ahead(h[i], h[(i + 1) % 3])!!; val b = Ball.ahead(h[i], h[(i + 2) % 3])!!; val e = at(h[i]); val u = (e - c) / (e - c).getDistance().coerceAtLeast(1f); bend(h[i], a, b, INK, minOf(12.0, 0.24 * Ball.deg(side)), 2.5f); if (going && !all) { drawCircle(CREAM, 11.dp.toPx(), e); drawCircle(PAINT, 8.dp.toPx(), e) }; plate(set, "${num(each)}°", e + u * (27 + 12 * abs(u.x)).dp.toPx(), 16f) } }
            o.r = home } } }

/** Copies of one triangle laid over the ball until nothing is bare. */
@Composable internal fun Covering(stage: Stage, leave: () -> Unit) { val orb = remember { Orb(stage.rng.nextInt()) }; val look = remember { Looking(Aim.HOME.to((tile(0)[0] + tile(0)[1] + tile(0)[2]).unit).go(stage.rng.nextDouble(360.0), 24.0).turned(tilt(stage))) }; var laid by remember { mutableStateOf(listOf(0)) }; val sound = LocalSounds.current; val set = rememberGeo(); look.Runs(stage.still) { }
    fun mid(i: Int) = tile(i).let { (it[0] + it[1] + it[2]).unit };
        val full = laid.size == 8
    fun lay(i: Int) { if (i in laid) return; laid = laid + i; sound.pop(); if (laid.size == 8) sound.good() }
    Place(Airs.night, if (full) "'8' cover the moon. Each is 1/8 of it, and each has 90° extra." else if (laid.size == 1) "This triangle has '90°' extra. How many like it cover the moon?" else "Cover it all. Roll the moon to find bare ground.", if (full) "All the extra there is: 8 × 90° = 720°." else if (laid.size == 1) "Tap a bare place to lay one more." else "", back = { stars(6) }, pad = { Keys { Note("${laid.size} laid"); if (full) Note("90° = 720° × 1/8", on = true) }; if (full) Go("Now you") { leave() } else Cap("Lay one more") { val i = (0..7).first { it !in laid }; lay(i); look.to(i, mid(i)) } }) {
        Globe(orb, "moon", "The moon with ${laid.size} of 8 triangles laid on it", 132, onDown = { true }, onMove = { _, by -> look.aim = look.aim.rolled(by.x, by.y, orb.r) }, onUp = { o, tapped -> if (tapped && orb.has(o)) { val v = orb.under(o); lay((if (v.x < 0) 1 else 0) + (if (v.y < 0) 2 else 0) + if (v.z < 0) 4 else 0) } }) { o -> o.aim = look.aim
            with(o) { ball(); for ((n, i) in laid.withIndex()) { val t = tile(i); if (t.any { near(it) > 0.02 } || near(mid(i)) > 0) { fill(t, (if (Integer.bitCount(i) % 2 == 0) PAINT else PAINT2).copy(alpha = 0.45f)); for (k in 0..2) between(t[k], t[(k + 1) % 3], CREAM, 3f, behind = 0f) }; if (near(mid(i)) > 0.35) plate(set, "${n + 1}", at(mid(i)), 18f) } } } } }
private fun tile(i: Int) = listOf(V3(if (i and 1 != 0) -1 else 1, 0, 0), V3(0, if (i and 2 != 0) -1 else 1, 0), V3(0, 0, if (i and 4 != 0) -1 else 1))
