package org.navgurukul.geometry.g15

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.axes
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.grid
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// "Aim at what isn't there": bet on a bounce, pull the twin out through the glass, swing the room over to check it, aim at it.

@Composable internal fun AimAtNobody(stage: Stage) { var part by remember { mutableIntStateOf(0) }; val said = remember { arrayOf("") }
    val end = { stage.done(Keepsake(if (stage.depth < 3) "Go 'square' to the mirror, then as far again. To bounce a light, aim at the twin." else "In a 'reflection' the 'image' lies square through the 'mirror line', just as far behind.", if (stage.depth == 1) "" else "AA′ ⟂ mirror", said[0])) }
    when (part) { 0 -> InTheDark(stage) { said[0] = it; if (stage.depth == 1) end() else part = 1 }; 1 -> MirrorDoor(stage) { if (stage.depth == 2) end() else part = 2 }; else -> OnTiles(stage) { end() } } }

private enum class Beat { BET, FLY, LIT, PULL, SWING, MEND, SAME, AIM, SHOT, SHONE, SLIDE }

@Composable private fun InTheDark(stage: Stage, onNext: (String) -> Unit) { val t = Hue.night; val deep = stage.depth
    val v = remember { Night.make(DarkRoom.LONG.random(stage.rng), stage) }; val room = v.room; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    var beat by remember { mutableStateOf(Beat.BET) }; var mark by remember { mutableDoubleStateOf(if (room.spot < room.middle) room.l - 1.5 else 1.5) }; var moved by remember { mutableStateOf(false) }; var lit by remember { mutableStateOf<DarkRoom.Lit?>(null) }; var tries by remember { mutableIntStateOf(0) }
    var ghost by remember { mutableStateOf<P?>(null) }; var held by remember { mutableStateOf(false) }; var aim by remember { mutableStateOf<P?>(null) }; var first by remember { mutableStateOf<Said?>(null) }; var way by remember { mutableDoubleStateOf(0.0) }; var slip by remember { mutableStateOf(P.O) }
    val fly = rememberEase(0.0, stage.still); val swing = rememberEase(0.0, stage.still); val roll = rememberEase(0.0, stage.still); val fold = rememberEase(0.0, stage.still); val print = rememberEase(0.0, stage.still)
    remember { stage.asked() }
    val ray = remember(mark) { room.shine(mark) }
    fun slide(to: Double) { val m = to.coerceIn(0.3, room.l - 0.3); way += abs(m - mark); mark = m; moved = true; lit = null; if (beat == Beat.LIT) beat = Beat.BET; fly.set(0.0) }
    fun switchOn() { awake.stir(); beat = Beat.FLY; tries++; val (_, hit) = room.shine(mark); if (tries == 1) { val q = Bounce(room, tiles = deep > 1, turned = true); stage.estimated(Sense.LENGTH, mark, room.spot)
            val given = if (hit == DarkRoom.Lit.KEYS) q.answer else if (abs(mark - room.middle) < 0.3) num(room.middle) else if (abs(mark - room.l) < 0.4) num(room.l) else num(mark); stage.answered(q, given, hit == DarkRoom.Lit.KEYS, guess = 0.1, look = v.look, stage = deep.coerceAtMost(3)) }
        fly.set(0.0); fly.go(1.0, 900, even = true) { lit = hit; beat = Beat.LIT; if (hit == DarkRoom.Lit.KEYS) sounds.good() else sounds.thud() } }
    fun swingOver() { val g = ghost ?: return; val q = FindTwin(v.glass, v.keys, false); val near = stage.slack(Sense.LENGTH, room.q).coerceIn(0.4, 0.9); stage.estimated(Sense.LENGTH, abs(v.glass.off(g)), room.q)
        val s = read(g, v.twin, q.others, near); first = s; stage.answered(q, s.text, s.right, look = v.look, stage = deep.coerceAtMost(3)); beat = Beat.SWING; awake.stir()
        swing.go(1.0, 1500) { print.go(1.0, 300); sounds.pop(); swing.go(0.0, 1100) { if (s.right) { ghost = v.twin; beat = Beat.SAME; roll.go(1.0, 500); sounds.good() } else beat = Beat.MEND } } }
    fun hang(p: P) { ghost = p; if (beat == Beat.MEND && !held && p.near(v.twin, 0.4)) { ghost = v.twin; beat = Beat.SAME; roll.go(1.0, 500); buzz(); sounds.good() } }
    fun shoot(p: P) { val x = crossing(v.glass, v.torch, p) ?: run { aim = null; return }; mark = v.back(x).x.coerceIn(room.left + 0.1, room.right - 0.1); beat = Beat.SHOT; awake.stir(); val (_, hit) = room.shine(mark); fold.set(0.0); fly.set(0.0)
        fly.go(1.0, 800, even = true) { fold.go(1.0, 1100) { lit = hit; if (hit == DarkRoom.Lit.KEYS) { beat = Beat.SHONE; sounds.good() } else { beat = Beat.AIM; sounds.thud() } } } }

    val gone = ghost?.takeIf { v.glass.off(it) * v.front < -0.05 }; val even = gone != null && abs(abs(v.glass.off(gone)) - room.q) < 0.25; val square = gone != null && lean(v.glass, v.keys, gone) > 86
    val (task, under) = when (beat) {
        Beat.BET, Beat.FLY -> when (deep) { 1 -> "Bounce the light off the 'mirror', onto the 'keys'." to "Slide the chalk mark, then switch on."; 2 -> "Which place on the 'mirror' sends the light to the 'keys'?" to "Torch ${num(room.p)} steps off, keys ${num(room.q)}, ${num(room.l)} apart."; else -> "How far along the 'mirror' must the light bounce, to find the 'keys'?" to "The cupboard blocks the straight way." }
        Beat.LIT -> if (lit == DarkRoom.Lit.KEYS) "You found the 'keys'!" to "Next: how to be sure of it every time." else "Your light found ${lit!!.say}." to "There is a way to be 'sure'."
        Beat.PULL -> (if (deep == 1) "Look into the mirror: where do the keys 'seem' to be?" else "Where behind the glass do the 'keys' seem to hang?") to (if (ghost == null) "Pull them through the glass." else if (gone == null) "Right through, to the dark side." else "Move them until it looks right.")
        Beat.SWING -> "The room swings over the mirror, like a page." to "The keys print their true place."
        Beat.MEND -> (if (even && square) "Nearly there." else if (even) "The distance is right, but not 'square' to the mirror." else (if (square) "'Square' to the mirror, but" else "Not 'square' to the mirror, and") + " ${num(room.q)} in front, ${num(abs(v.glass.off(ghost!!)))} behind.") to "Pull the pale keys to the print."
        Beat.SAME -> "As far behind as in front, and 'square' to the mirror." to "See the teeth: 'flipped' over, not slid."
        Beat.AIM, Beat.SHOT -> if (beat == Beat.AIM && lit != null) "The light went 'beside' the keys, as your line went beside the twin." to "Aim again." else (if (deep == 1) "Aim the torch at the 'twin', straight through the glass." else "The 'twin' isn't there. Aim at it all the same.") to if (beat == Beat.AIM) "Drag from the torch." else ""
        Beat.SHONE -> "Part of your line folds back, and the 'keys' shine." to "Straight or bent: ${num(room.steps)} steps."
        Beat.SLIDE -> (if (way > 3) "Every place on the mirror is 'equally far' from both." else "Slide the mark along the mirror: what do its two 'threads' do?") to "" }
    Place(t, task, under, pad = { when (beat) {
        Beat.BET, Beat.FLY -> { AlongKeys(t, v, "Mark", beat == Beat.BET) { slide(mark + it) }; Go(t, "Switch on", moved && beat == Beat.BET) { switchOn() } }
        Beat.LIT -> { AlongKeys(t, v, "Mark") { slide(mark + it) }; Go(t, if (lit == DarkRoom.Lit.KEYS) "Go on" else "A sure way") { beat = Beat.PULL; lit = null; fly.set(0.0); stage.asked() } }
        Beat.PULL, Beat.SWING -> { Nudges(t, "Twin", beat == Beat.PULL) { d -> hang((ghost ?: v.at(P((room.keys.x - 1.5), -1.0))) + d * 0.5) }; Go(t, "Swing the room over", gone != null && beat == Beat.PULL && !held) { swingOver() } }
        Beat.MEND -> Nudges(t, "Twin") { d -> hang(ghost!! + d * 0.5) }
        Beat.SAME -> Go(t, "Next") { beat = Beat.AIM; lit = null }
        Beat.AIM, Beat.SHOT -> {}
        Beat.SHONE -> Go(t, "Next") { beat = Beat.SLIDE; way = 0.0 }
        Beat.SLIDE -> { AlongKeys(t, v, "Mark") { slide(mark + it) }; Go(t, "Next", way > 3) { onNext("Keys ${num(room.q)} steps from the mirror, twin ${num(room.q)} steps behind it: the light touched at ${num(room.spot)}.") } } } }) { s ->
        val art = NightArt.of(v, s); val plot = art.plot; val d = LocalDensity.current.density
        val hands = Modifier.strokes(beat, onDown = { at -> val p = plot.back(at); when (beat) {
                Beat.BET, Beat.LIT, Beat.SLIDE -> (abs(v.glass.off(p)) * plot.scale < 40 * d).also { if (it) { held = true; slide(v.back(p).x) } }
                Beat.PULL, Beat.MEND -> { val from = ghost ?: v.keys; val near = (plot.at(from) - at).getDistance() < 44 * d; if (near) { held = true; slip = from - p } else if (beat == Beat.PULL && (plot.at(v.keys) - at).getDistance() < 40 * d) { held = true; slip = v.keys - p; ghost = v.keys }; held }
                Beat.AIM -> { held = true; lit = null; aim = p; true }
                else -> false } },
            onMove = { at, _ -> val p = plot.back(at); when (beat) { Beat.BET, Beat.LIT, Beat.SLIDE -> slide(v.back(p).x); Beat.PULL, Beat.MEND -> ghost = p + slip; Beat.AIM -> aim = p; else -> {} } },
            onUp = { at, tapped -> held = false; val p = plot.back(at); when (beat) { Beat.PULL -> { if (tapped || ghost?.let { v.glass.off(it) * v.front > -0.1 } == true) ghost = null }; Beat.MEND -> ghost?.let { hang(it) }; Beat.AIM -> shoot(p); else -> {} } }).wakes(awake)
        Scene("A dark room from above, one wall is a mirror", Seen(beat.name, plot::at, v, ghost), hands) { plot.ink.clear(); val tags = ArrayList<Tag>()
            val pulled = beat >= Beat.PULL; val chalk = v.at(P(mark, 0.0))
            if (beat >= Beat.SAME) folded(plot, v.glass, 1.0) { art.draw(this, keys = false, alpha = 0.17f) }
            art.draw(this, lit, if (pulled && beat < Beat.AIM) null else aim?.takeIf { beat == Beat.AIM }?.let { a -> crossing(v.glass, v.torch, a)?.let { v.back(it).x } } ?: mark)
            if (swing.v > 0) folded(plot, v.glass, swing.v) { art.draw(this, alpha = 0.94f) }
            mirror(plot, v.floor[0], v.floor[1], v.glass.n * -v.front.toDouble())
            if (deep > 1 && !pulled) { for (i in 0..room.l.toInt()) { val c = v.at(P(i.toDouble(), 0.0)); side(plot, c, c + v.glass.n * (v.front * 0.22), Color.White.copy(alpha = 0.55f), 1.5.dp) }; val f0 = v.at(P(0, 0)); val f1 = v.at(P(room.l, 0.0)); side(plot, v.torch, f0, t.ink.copy(alpha = 0.5f), 1.5.dp, dash = true); side(plot, v.keys, f1, t.ink.copy(alpha = 0.5f), 1.5.dp, dash = true); tags += onSide(num(room.p), v.torch, f0, color = t.ink); tags += onSide(num(room.q), v.keys, f1, color = t.ink) }
            // The bet, or the slide: a chalk mark on the mirror.
            if (!pulled) { if (fly.v > 0) { val ps = ray.first; beam(plot, ps.map(v::at), fly.v); if (lit != null) art.glow(this, plot.at(v.at(ps.last())), false) }; chalk(plot, v.glass, chalk, held, if (moved) 0f else breath.value); if (deep > 1 && moved) tags += near(num(mark), chalk, (v.glass.n * -v.front.toDouble()).dir, t.glow, 19f) }
            if (beat == Beat.PULL && ghost == null) halo(plot.at(v.keys), 22.dp.toPx(), Hue.warm, breath.value)
            // The twin: first where the finger left it, then where it truly is.
            if (print.v > 0 && beat != Beat.SLIDE) put(Things.key, plot, v.keysLie.twin(v.glass), art.key, Hue.twin, 0.35f * print.f + if (beat > Beat.MEND) 0.6f else 0f)
            ghost?.let { g -> val done = beat >= Beat.SAME; if (beat < Beat.AIM) thread(plot, v.glass, v.keys, g, t, square = beat >= Beat.MEND && (square || done))
                if (!done) put(Things.key, plot, Pose(g, v.keysLie.deg, v.keysLie.over), art.key, Color(0xFFBFD6DC), 0.85f) else if (roll.v < 1) folded(plot, Glass(v.twin, (v.keysLie.twin(v.glass).deg + v.keysLie.deg).let { P.polar(1.0, it / 2) }), 1 - roll.v) { put(Things.key, plot, v.keysLie.twin(v.glass), art.key, Hue.twin) }
                if (beat == Beat.MEND || beat == Beat.SAME) crossing(v.glass, v.keys, g)?.let { x -> val a = lean(v.glass, v.keys, g); tags += onSide(num(room.q), v.keys, v.glass.foot(v.keys).let { if (done) it else x }, color = Hue.warm, size = 21f); tags += onSide(num(abs(v.glass.off(g))), x, g, color = if (even || done) Hue.good else Hue.miss, size = 21f)
                    if (!square && !done) { val arm = x + v.glass.run * if (v.glass.along(v.keys) > v.glass.along(g)) 1.0 else -1.0; corner(plot, v.keys, x, arm, Hue.miss, fill = false); tags += inCorner("${a.roundToInt()}°", v.keys, x, arm, color = Hue.miss, size = 18f) } } }
            // The aim: one straight line through the glass. What lies behind it folds back into the room.
            if (beat >= Beat.AIM && beat != Beat.SLIDE) { if (beat == Beat.AIM) { val a = aim; if (a != null && held) { val x = crossing(v.glass, v.torch, a); beam(plot, listOf(v.torch, x ?: a)); if (x != null) { beam(plot, listOf(x, a), ghost = true); dot(plot, x, Color.White, 5.dp) } } else { halo(plot.at(v.torch), 24.dp.toPx(), Hue.warm, breath.value); if (lit != null) beam(plot, ray.first.map(v::at)) } }
                else { val ps = ray.first.map(v::at); val end = v.glass.twin(ps[2]); if (fold.v < 1) beam(plot, listOf(v.torch, ps[1], end), fly.v, ghost = false); val back = Move.flip(v.glass.at, v.glass.to).part(end, fold.v); if (fold.v > 0) { beam(plot, listOf(v.torch, ps[1])); beam(plot, listOf(ps[1], back)); beam(plot, listOf(ps[1], end), ghost = true, color = Hue.twin) }; dot(plot, ps[1], Color.White, 5.dp); if (beat == Beat.SHONE) tags += near(num(mark), ps[1], (v.glass.n * -v.front.toDouble()).dir - 40, t.glow, 21f) } }
            if (beat == Beat.SLIDE) { put(Things.key, plot, v.keysLie.twin(v.glass), art.key, Hue.twin, 0.95f); side(plot, chalk, v.keys, Hue.warm, 2.5.dp); side(plot, chalk, v.twin, Hue.twin, 2.5.dp, dash = true); val l = num(chalk far v.keys); chalk(plot, v.glass, chalk, held, if (way > 0) 0f else breath.value); tags += onSide(l, chalk, v.keys, color = Hue.warm, size = 21f, key = "real"); tags += onSide(l, chalk, v.twin, color = Hue.twin, size = 21f, key = "twin") }
            names(plot, names, tags, Color(0xFF22343A)) }
        if (beat == Beat.AIM) Box(Modifier.fillMaxSize()) { QuietSpot("Aim at the twin", plot.at(v.twin)) { shoot(v.twin) } } } }

// ------------------------------------------------------------------------------------------------ the mirror door

/** A mirror on a hinge: the door turns, the twin goes round twice as far. Then it stops, and the twin has to be found again. */
@Composable private fun MirrorDoor(stage: Stage, onNext: () -> Unit) { val t = Hue.night; val rng = stage.rng; val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val sounds = LocalSounds.current
    val turn = remember { val l = stage.pose(); l.tilt * 45 * (if (rng.nextBoolean()) 1 else -1) + if (l.upsideDown > 0.5) 180 else 0 }; val face = remember { rng.nextBoolean() }; val lie = remember { rng.nextDouble(360.0) }
    fun at(r: Double, deg: Double): P { return P.polar(r, turn + if (face) deg else 180 - deg) }
    var open by remember { mutableDoubleStateOf(0.0) }; var far by remember { mutableDoubleStateOf(0.0) }; var asked by remember { mutableStateOf(false) }; var ghost by remember { mutableStateOf<P?>(null) }; var held by remember { mutableStateOf(false) }; var slip by remember { mutableStateOf(P.O) }; var said by remember { mutableStateOf<Said?>(null) }; val show = rememberEase(0.0, stage.still)
    val key = if (asked) at(3.6, 78.0) else at(4.4, 62.0); val glass = Glass(P.O, at(1.0, open)); val twin = glass.twin(key); val front = if (glass.off(key) > 0) 1 else -1; val gone = ghost?.takeIf { glass.off(it) * front < -0.05 }; val lay = Pose(key, lie, !face)
    fun turnDoor(to: Double) { open = to.coerceIn(0.0, 45.0); far = max(far, open) }
    fun check() { val q = FindTwin(glass, key, false); val g = ghost!!; val s = read(g, twin, q.others, stage.slack(Sense.LENGTH, abs(glass.off(key))).coerceIn(0.4, 0.9)); stage.estimated(Sense.LENGTH, abs(glass.off(g)), abs(glass.off(key))); stage.answered(q, s.text, s.right, look = Look.of(listOf(P.O, glass.to), closed = false), stage = 2); said = s; if (s.right) sounds.good() else sounds.thud(); show.go(1.0, 700) }
    Place(t, if (!asked) (if (far < 24) "Open the 'mirror door', and watch the key's twin." else "The door turned ${num(round(open))}°, the twin ${num(round(open) * 2)}°: 'twice' as far.") else if (said == null) "The door stops here. Where is the twin of the key 'now'?" else if (said!!.right) "'Square' to the door, and as far behind it." else if (said!!.bug == Bug.PAGE) "You went straight along the 'page', but the glass leans." else if (said!!.bug == Bug.GLASS) "The twin is not 'on' the glass, but as far again behind it." else "The true twin is 'square' through the glass, and as far behind.",
        if (!asked) (if (far < 24) "Pull its edge." else "It never gets nearer to the 'hinge'.") else if (said == null) "Pull the key through the glass." else "", pad = {
        if (!asked) { Line { Key(t, "Close the door", if (face) Icon.CLOCK else Icon.ANTI, open > 0) { turnDoor(round(open / 5) * 5 - 5) }; Plate(t, "door ${num(round(open))}°, twin ${num(round(open) * 2)}°"); Key(t, "Open the door", if (face) Icon.ANTI else Icon.CLOCK, open < 45) { turnDoor(round(open / 5) * 5 + 5) } }; Go(t, "Next", far >= 24) { asked = true; open = 27.0; stage.asked() } }
        else if (said == null) { Nudges(t, "Twin") { d -> ghost = (ghost ?: (glass.foot(key) - glass.n * front.toDouble() + glass.run * 1.4)) + d * 0.5 }; Go(t, "Look", gone != null && !held) { check() } } else Go(t, "Next", !show.busy) { onNext() } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-5.7, -5.7), P(5.7, 5.7)), s, 6 * d) }; val chips = remember(plot) { Chips(plot, s, d, listOf(Color(0xFF3A5157), Color(0xFF4D5450), Color(0xFF223439))) }; val size = 44 * d
        Scene("A cupboard with a mirror door, from above", Seen(if (!asked) "DOOR" else if (said == null) "PULL" else "TOLD", plot::at, glass, key), Modifier.strokes(asked to said, onDown = { o -> val p = plot.back(o); if (!asked) { held = (plot.at(at(5.2, open)) - o).getDistance() < 56 * d; held } else if (said == null) { val from = ghost?.takeIf { (plot.at(it) - o).getDistance() < 44 * d } ?: key.takeIf { (plot.at(it) - o).getDistance() < 44 * d }; if (from != null) { held = true; slip = from - p; ghost = from }; from != null } else false },
            onMove = { o, _ -> val p = plot.back(o); if (!asked) { val a = (p.dir - turn).let { if (face) it else 180 - it }.mod(360.0).let { if (it > 200) it - 360 else it }; turnDoor(a) } else ghost = p + slip }, onUp = { _, tapped -> held = false; if (asked && said == null && (tapped && ghost == key || ghost?.let { glass.off(it) * front > -0.1 } == true)) ghost = null }).wakes(awake)) {
            plot.ink.clear(); drawRect(Color(0xFF2B3F45)); chips.draw(this, 0.9f)
            // The cupboard's body is under the closed door.
            val body = listOf(at(0.0, 0.0), at(5.2, 0.0), at(5.2, 0.0) + at(1.9, -90.0), at(1.9, -90.0)); shape(plot, body, Color(0xFF3E2817), Color(0xFF7A5434), 2.5.dp)
            val tags = ArrayList<Tag>(); val end = at(5.2, open); val blind = glass.n * -front.toDouble(); if (!asked && far > 0) { arc(plot, org.navgurukul.geometry.core.geo.Circle(P.O, 4.4), glass.twin(key).dir, if (face) -2 * open else 2 * open, Hue.twin.copy(alpha = 0.7f), 2.dp, dash = true); side(plot, P.O, twin, Hue.twin.copy(alpha = 0.45f), 1.5.dp, dash = true); side(plot, P.O, key, Hue.warm.copy(alpha = 0.45f), 1.5.dp, dash = true) }
            mirror(plot, P.O, end, blind); dot(plot, P.O, Color(0xFFD9A441), 7.dp)
            if (!asked) { val c = plot.at(end); halo(c, 17.dp.toPx(), Color.White, if (held) 1f else if (far > 0) 0f else breath.value); drawCircle(Color.White, 8.dp.toPx(), c); thread(plot, glass, key, twin, t, square = true); put(Things.key, plot, lay.twin(glass), size, Hue.twin) }
            else { ghost?.let { g -> thread(plot, glass, key, g, t, square = said?.right == true); put(Things.key, plot, Pose(if (said?.right == true) mix(g, twin, show.v) else g, lay.deg, lay.over), size, Color(0xFFBFD6DC), 0.8f * if (said?.right == true) 1 - show.f else 1f) } ?: halo(plot.at(key), 22.dp.toPx(), Hue.warm, breath.value)
                if (said != null) { if (!said!!.right) thread(plot, glass, key, twin, t, square = true, color = Hue.good); put(Things.key, plot, lay.twin(glass), size, Hue.twin, show.f); val x = glass.foot(key); val l = num(abs(glass.off(key))); tags += onSide(l, key, x, color = Hue.warm, size = 20f); tags += onSide(l, x, twin, color = Hue.twin, size = 20f) } }
            put(Things.key, plot, lay, size); names(plot, names, tags, Color(0xFF2B3F45)) } } }

// ------------------------------------------------------------------------------------------------ tiles

/** Tiles fade in under the room. What does a flip do to an address? */
@Composable private fun OnTiles(stage: Stage, onNext: () -> Unit) { val t = Hue.night; val names = rememberNames(); val geo = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    var part by remember { mutableIntStateOf(0) }; var key by remember { mutableStateOf(P(4, 1)) }; val seen = remember { mutableStateListOf(P(4, 1)) }; var wrong by remember { mutableStateOf(false) }; var put by remember { mutableStateOf<P?>(null) }; val told = remember { mutableStateOf<Said?>(null) }
    val quest = remember { val r = stage.rng; Address(Address.Way.RISING, 0, listOf(P(-2, 5), P(-4, 1), P(1, -4), P(-3, 2)).random(r), false) }; val glass = if (part < 2) Glass.up(0) else Glass.rising(0); val twin = glass.twin(key); val busy = part == 0 || part == 2; val enough = seen.size >= 3
    fun walk(to: P) { val p = whole(to).let { P(it.x.coerceIn(-5.0, 5.0), it.y.coerceIn(-5.0, 5.0)) }; if (p != key) { key = p; buzz(); if (p !in seen) seen += p } }
    fun spot(p: P) { put = whole(p).let { P(it.x.coerceIn(-5.0, 5.0), it.y.coerceIn(-5.0, 5.0)) } }
    Place(t, when (part) { 0 -> if (enough && key.near(twin)) "${place(key)} is 'on' the mirror, so it is its own twin." else if (enough) "The key is at ${place(key)}, its twin at ${place(twin)}." else "Walk the 'key' over the tiles, and watch its twin's address."; 1 -> if (wrong) "Look again: that number 'stayed'." else "Which number does an 'upright' mirror change?"; 2 -> if (enough && key.near(twin)) "${place(key)} is 'on' the mirror, so it is its own twin." else if (enough) "The key is at ${place(key)}, its twin at ${place(twin)}." else "Now the mirror 'leans' halfway. Walk the key again."; 3 -> if (told.value == null) "The key hides at ${place(quest.p)}. Tap where its twin must be." else if (told.value!!.right) "${place(quest.p)} → ${quest.answer}: the two numbers 'change places'." else "Its twin is at ${quest.answer}: the two numbers 'change places'."; else -> "The flip is a 'reflection'. The twin is the 'image'." },
        when (part) { 0, 2 -> if (enough && !key.near(twin)) "What happens to the two numbers?" else ""; 1 -> "Tap it on the card."; else -> "" }, pad = {
        if (part < 3) AddressCard(place(key), place(twin), t, part == 1) { i -> if (i == 0) { sounds.good(); part = 2; key = P(4, 1); seen.clear(); seen += P(4, 1); wrong = false } else { wrong = true; sounds.thud() } }
        when (part) { 0 -> Line { Nudges(t, "Key") { walk(key + it) } }; 1 -> {}; 2 -> Nudges(t, "Key") { walk(key + it) }; 3 -> if (told.value == null) Nudges(t, "Spot") { spot((put ?: P.O) + it) } }
        if (part != 1) Go(t, if (part == 3 && told.value == null) "Here" else if (part == 4) "Keep this" else "Next", when (part) { 0, 2 -> enough; 3 -> put != null; else -> true }) { when { part == 3 && told.value == null -> { val s = quest.read(put!!, 0.3); stage.answered(quest, s.text, s.right, stage = 3, turned = 45.0); told.value = s; if (s.right) sounds.good() else sounds.thud() }; part == 4 -> onNext(); part == 2 -> { part = 3; stage.asked() }; part == 0 -> { if (key.near(twin)) key = P(4, 1); part = 1 }; else -> part++ } } }, low = 170) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-5.6, -5.6), P(5.6, 5.6)), s, 6 * d) }
        Scene("Floor tiles with a mirror and a key", Seen("TILES$part", plot::at, key, quest), Modifier.strokes(part, onDown = { true }, onMove = { o, _ -> if (busy) walk(plot.back(o)) else if (part == 3 && told.value == null) spot(plot.back(o)) }, onUp = { o, _ -> if (busy) walk(plot.back(o)) else if (part == 3 && told.value == null) spot(plot.back(o)) }).wakes(awake)) { plot.ink.clear(); drawRect(Color(0xFF2B3F45)); grid(plot, 1.0, Color(0xFFBFE3EA)); axes(plot, geo, 1.0, t.ink.copy(alpha = 0.5f), sans(11.sp, t.ink.copy(alpha = 0.75f))); mirror(plot, glass, 1)
            val k = 40.dp.toPx(); if (part < 3) { thread(plot, glass, key, twin, t, square = true); put(Things.key, plot, Pose(key, 40.0), k); put(Things.key, plot, Pose(key, 40.0).twin(glass), k, Hue.twin); if (seen.size == 1) halo(plot.at(key), 20.dp.toPx(), Hue.warm, breath.value); names(plot, names, name(place(key), key, Hue.warm, 16f, "real"), name(place(twin), twin, Hue.twin, 16f, "twin"), paper = Color(0xFF2B3F45)) }
            else { put?.let { dot(plot, it, Hue.miss.takeIf { told.value?.right == false } ?: Color.White, 8.dp); ghostRing(plot.at(it), 17.dp.toPx(), Color.White) }; if (told.value != null) { thread(plot, glass, quest.p, quest.truth, t, square = true); put(Things.key, plot, Pose(quest.p, 40.0), k); put(Things.key, plot, Pose(quest.p, 40.0).twin(glass), k, Hue.twin); names(plot, names, name(place(quest.p), quest.p, Hue.warm, 16f, "real"), name(quest.answer, quest.truth, Hue.twin, 16f, "twin"), paper = Color(0xFF2B3F45)) } } } } }

/** "(4, 1) → (−4, 1)" in big letters. With [ask] the two numbers of the twin can be tapped. */
@Composable internal fun AddressCard(from: String, to: String, t: Tone, ask: Boolean, onPick: (Int) -> Unit) { val (a, b) = to.trim('(', ')').split(", ")
    Row(Modifier.background(if (t.dark) Color(0x2EFFFFFF) else Color(0xB3FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 2.dp), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) { val big = display(23.sp, t.ink); Geo("$from →", style = big); Geo(" (", style = big)
        for ((i, n) in listOf(a, b).withIndex()) { if (ask) Press({ onPick(i) }, Modifier.heightIn(min = 48.dp).widthIn(min = 52.dp).semantics { contentDescription = if (i == 0) "First number $n" else "Second number $n" }, color = Color(0xFFFFE9B0), shape = RoundedCornerShape(12.dp)) { Geo(n, style = display(23.sp, Color(0xFF2B1B00))) } else Box(Modifier.heightIn(min = 44.dp), Alignment.Center) { Geo(n, style = display(23.sp, t.twin)) }; Geo(if (i == 0) "," else ")", style = big) } } }
