package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.grip
import org.navgurukul.geometry.kit.geo.line
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// "Which spot never moved?": open a photo with two fingers, find the spot that stayed, then pull one lamp and watch how far everything else goes.

/** The lamp is 3 marks from the nail and the horn 5. */
internal const val LAMP = 3.0
internal const val HORN = 5.0

/** The photo on the painted side of the truck. (0, 0) is the first nail; one step is one mark. */
@Composable
internal fun BoxScope.PhotoPanel(area: Size, says: String, seen: (Plot) -> Any, hands: (Plot) -> Modifier = { Modifier }, over: @Composable BoxScope.(Plot) -> Unit = {}, draw: DrawScope.(Plot) -> Unit) { val d = LocalDensity.current; val band = with(d) { min(22.dp.toPx(), area.height * 0.06f) }
    val (size, plot) = remember(area) { panel(Size(area.width, area.height - band), P(-6.5, -9.0), 20.5, 19.5, 28.0, with(d) { 12.dp.toPx() }) }
    Canvas(Modifier.fillMaxSize()) { truckBand(band) }
    Box(Modifier.align(Alignment.Center).offset { androidx.compose.ui.unit.IntOffset(0, (band / 2).roundToInt()) }.background(Color(0xFFFFFDF6), RoundedCornerShape(7.dp)).border(1.dp, Color(0x55000000), RoundedCornerShape(7.dp)).padding(5.dp)) {
        Box(Modifier.size(with(d) { (size.width - 10.dp.toPx()).toDp() }, with(d) { (size.height - 10.dp.toPx()).toDp() }).clip(RoundedCornerShape(3.dp)).background(Color(0xFF14194A))) {
            val inner = remember(plot) { val e = with(d) { 10.dp.toPx() }; Plot(androidx.compose.ui.geometry.Rect(0f, 0f, size.width - e, size.height - e), plot.bounds) }
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(seen(inner)) }.then(hands(inner))) { draw(Plot(inner.rect, inner.bounds)) }
            over(inner) } } }

@Composable
internal fun StillSpot(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val photo = remember { Photo.taken(stage) }; var chalk by remember { mutableStateOf(0) }
    val end = { stage.done(when { stage.depth <= 2 -> Keepsake("One spot stays still. Every other spot goes the same number of times as far from it.", "6 ÷ 3 = 2, 10 ÷ 5 = 2", "The lamp went from 3 marks to 6, and the horn from 5 to 10."); else -> Keepsake("Choose a spot that stays still and a number. Every other spot goes that many times as far from it, along the same line.", "k = new ÷ old", "Two photos, both ×2 but from different nails: one slid exactly on to the other.") }) }
    when (step) {
        0 -> when { stage.depth <= 1 -> OpenIt(stage, photo) { step = 1 }; stage.depth == 2 -> HoldStill(stage, photo) { step = 1 }; else -> TwoTracks(stage, photo) { step = 1 } }
        1 -> PullTheLamp(stage, photo, { chalk = it }) { if (stage.depth <= 1) end() else step = 2 }
        2 -> ComeBack(stage, photo) { if (stage.depth == 2) end() else step = 3 }
        else -> MoveTheNail(stage, photo, end) } }

/** The threads from where things were to where they are, drawn [t] of the way; past the middle they run on, back to the nail. */
private fun DrawScope.trails(plot: Plot, photo: Photo, c: P, k: Double, t: Double) { val out = (t * 2).coerceAtMost(1.0); val back = (t * 2 - 1).coerceAtLeast(0.0)
    for (x in photo.things) { val a = x.at; val b = Rule.truth(c, a, k); if (back > 0) thread(plot, a, mix(a, c, back), Color(0xFFFFF0B0), 1.4f); thread(plot, a, mix(a, b, out)); drawCircle(Hue.pink, 4.dp.toPx(), plot.at(a)); drawCircle(Hue.gold, 5.dp.toPx(), plot.at(mix(a, b, out))) } }

/** What the learner said about the spot that stayed, for the app. */
private fun Stage.toldStill(photo: Photo, said: P, c: P, near: Boolean, middle: P, slack: Double) { val q = Told("find-nail", 0.35, "the still spot", if (middle far c > 2 * slack) mapOf(Bug.MIDDLE to "the middle") else emptyMap())
    answered(q, if (near) q.answer else if (said far middle < slack && middle far c > 2 * slack) "the middle" else place(P(said.x.roundToInt(), said.y.roundToInt())), look = photo.look, stage = if (depth >= 3) 3 else 1) }
/** How far off a tap may be and still mean the very spot, in marks. */
private fun Stage.near() = slack(Sense.LENGTH, 8.0).coerceIn(1.3, 2.4)

// ------------------------------------------------------------------------------------------------ depth 1: open it anywhere

@Composable
private fun OpenIt(stage: Stage, photo: Photo, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val k = rememberEase(1.0, stage.still); val runs = rememberEase(0.0, stage.still); var c by remember { mutableStateOf(P.O) }; var beat by remember { mutableStateOf("OPEN") }; var said by remember { mutableStateOf<P?>(null) }; var was by remember { mutableStateOf(1.0) }; var full by remember { mutableStateOf(2.2) }; val slack = stage.near()
    fun opened() { full = k.v; beat = "WHICH"; stage.asked() }
    fun open() { c = List(40) { P(stage.rng.nextDouble(-3.0, 9.5), stage.rng.nextDouble(-4.0, 7.0)) }.first { p -> p far P(3.75, 2.0) > 3.5 && photo.things.all { it.at far p > 1.2 } }; full = 2.2; k.go(2.2, 1300) { opened() } }
    fun tell(p: P, middle: P) { if (beat != "WHICH") return; said = p; val ok = p far c <= slack; beat = if (ok) "FOUND" else "MISSED"; stage.toldStill(photo, p, c, ok, middle, slack); k.set(full); runs.go(1.0, 1500) { sounds.note(523.0) } }
    val moved = said?.let { ((it far c) * (1 - 1 / full)).roundToInt().coerceAtLeast(1) } ?: 0
    Place(t, when (beat) { "OPEN" -> "'Open' the photo with two fingers."; "WHICH" -> "Everything ran outwards. Tap the one spot that 'never moved'."; "FOUND" -> "Yes, there. Every thread runs back to that 'one' spot."; else -> "That place moved about $moved ${if (moved == 1) "mark" else "marks"}. Follow the threads: they all run back to the 'nail'." },
        when (beat) { "OPEN" -> "Put them anywhere, and pull them apart."; else -> "" }, low = 62, pad = { when (beat) { "OPEN" -> Card("Open it for me") { if (!k.busy) open() }; "WHICH" -> Card("Play it again") { k.set(1.0); k.go(full, 1500) }; else -> Go(t, "Next", !runs.busy, onNext) } }) { area ->
        PhotoPanel(area, if (beat == "OPEN") "A photo of a painted truck" else "The photo of the truck, opened wide", { Seen(beat, it::at, c, photo) }, { plot -> Modifier.grip({ plot }, onEnd = { if (beat == "OPEN") { if (k.v > 1.25) opened() else k.go(1.0, 250) }; was = 1.0 }) { g ->
            if (beat == "OPEN") { if (was <= 1.0) c = plot.bounds.wider(-1.0).keep(g.about); k.set((was * g.grow).coerceIn(1.0, 3.0)) } }.fingerFor(beat, { beat == "WHICH" }, onUp = { o, tap -> if (tap) tell(plot.back(o), plot.bounds.mid) }) },
            over = { plot -> if (beat == "WHICH") { val far = photo.things.map { it to Rule.truth(c, it.at, full) }.filter { (_, p) -> plot.bounds.has(p) && p far c > 3 }.take(3); for ((x, p) in (far + (Thing18("a place with nothing on it", c) to c)).sortedBy { it.second.x }) QuietSpot(x.name, plot.at(p)) { tell(p, plot.bounds.mid) } } }) { plot ->
            photo.draw(this, plot, c, k.v); if (runs.v > 0) { trails(plot, photo, c, k.v, runs.v); said?.takeIf { beat == "MISSED" }?.let { chalkMark(plot.at(it)) }; if (runs.v > 0.85) nail(plot.at(c), ((1 - runs.v) / 0.15).toFloat()) } } } }

// ------------------------------------------------------------------------------------------------ depth 2: make the horn stay

@Composable
private fun HoldStill(stage: Stage, photo: Photo, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val k = rememberEase(1.0, stage.still); val runs = rememberEase(0.0, stage.still); var c by remember { mutableStateOf<P?>(null) }; var beat by remember { mutableStateOf("AIM") }; var first by remember { mutableStateOf(true) }; var was by remember { mutableStateOf(1.0) }; val slack = stage.near() * 0.75
    val goal = remember { listOf(photo.things[2], photo.things[5], photo.things[1]).random(stage.rng) }
    val off = c?.let { (Rule.truth(it, goal.at, 2.0) far goal.at) } ?: 0.0
    fun opened(middle: P) { val p = c ?: return; val ok = p far goal.at <= slack; beat = if (ok) "STAYED" else "LEFT"; if (first) { stage.toldStill(photo, p, goal.at, ok, middle, slack); first = false }; runs.go(1.0, 1500) { if (ok) sounds.good() else sounds.thud() } }
    Place(t, when (beat) { "AIM" -> "Open the photo so that '${goal.name}' stays where it is."; "STAYED" -> "'${goal.name.replaceFirstChar { it.uppercase() }}' " + if (off <= 0.4) "stayed, and everything else ran away from it." else "hardly moved: the spot that stayed is right beside it."; else -> "It moved ${num(Math.round(off * 2) / 2.0)} marks. The threads run back to the spot that did stay: midway between your fingers.".let { s -> if (was < 0) s.replace("midway between your fingers", "the one you held") else s } },
        when (beat) { "AIM" -> "Put a finger on each side of it, or tap a spot and press 'Open'."; else -> "" }, low = 62, pad = { when (beat) { "AIM" -> Card("Open", on = c != null && !k.busy) { was = -1.0; k.go(2.0, 1200) { opened(P(3.75, 2.0)) } }
            "LEFT" -> Line { Card("Try again") { runs.set(0.0); k.go(1.0, 400) { was = 1.0; beat = "AIM"; c = null } }; Go(t, "Next", !runs.busy, onNext) }; else -> Go(t, "Next", !runs.busy, onNext) } }) { area ->
        PhotoPanel(area, "A photo of a painted truck", { Seen(beat, it::at, goal.at, photo) }, { plot -> Modifier.grip({ plot }, onEnd = { if (beat == "AIM" && !k.busy) { if (k.v > 1.25) { was = 1.0; k.go(2.0, 250) { opened(plot.bounds.mid) } } else { k.go(1.0, 250); c = null } } }) { g -> if (beat == "AIM" && !k.busy) { c = plot.bounds.wider(-1.0).keep(g.about); k.set(g.grow.coerceIn(1.0, 3.0)) } }
            .fingerFor(beat, { beat == "AIM" && !k.busy }, onUp = { o, tap -> if (tap) { val p = plot.back(o); c = photo.things.minBy { it.at far p }.at.takeIf { it far p < 1.1 } ?: p; sounds.pop() } }) }, over = { plot -> if (beat == "AIM") for (x in photo.things.take(8)) QuietSpot(x.name, plot.at(x.at)) { c = x.at } }) { plot ->
            val p = c ?: P.O; photo.draw(this, plot, p, k.v); if (beat == "AIM") { ringOn(plot.at(Rule.truth(p, goal.at, k.v)), 19f); if (c != null) { drawCircle(Hue.pink, 6.dp.toPx(), plot.at(p)); drawCircle(Color.White, 2.5f.dp.toPx(), plot.at(p)) } }
            if (runs.v > 0) { trails(plot, photo, p, k.v, runs.v); if (runs.v > 0.85) nail(plot.at(p), ((1 - runs.v) / 0.15).toFloat()); ringOn(plot.at(Rule.truth(p, goal.at, k.v)), 19f) } } } }

// ------------------------------------------------------------------------------------------------ depth 3: somebody else opened it

@Composable
private fun TwoTracks(stage: Stage, photo: Photo, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val c = remember { List(60) { P(stage.rng.nextDouble(-3.0, 9.0), stage.rng.nextDouble(-3.0, 6.0)) }.first { p -> p far P(3.75, 2.0) > 3.0 && photo.things.all { it.at far p > 1.3 } } }; val k = rememberEase(1.6, stage.still); val runs = rememberEase(0.0, stage.still); var beat by remember { mutableStateOf("ASK") }; val tracks = remember { androidx.compose.runtime.mutableStateListOf<Thing18>() }; var said by remember { mutableStateOf<P?>(null) }; val slack = stage.near(); var twin by remember { mutableStateOf("") }
    fun now(x: Thing18) = Rule.truth(c, x.at, 1.6)
    fun tap(p: P, middle: P) { if (beat != "ASK") return
        if (tracks.size < 2) { val x = photo.things.minBy { now(it) far p }; if (now(x) far p > 2.4) return; val fits = tracks.isEmpty() || meet(tracks[0].at, now(tracks[0]), x.at, now(x)) != null && abs((now(x) - x.at).unit cross (now(tracks[0]) - tracks[0].at).unit) > 0.35; if (x !in tracks) { if (fits) { tracks += x; sounds.note(440.0 + 110 * tracks.size) } else { twin = x.name; sounds.thud() } } }
        else { said = p; val ok = p far c <= slack; beat = if (ok) "FOUND" else "MISSED"; stage.toldStill(photo, p, c, ok, middle, slack); runs.go(1.0, 1500) } }
    val n = tracks.size
    Place(t, when { beat == "FOUND" -> "Both lines run through it, so it is the 'only' spot that stayed."; beat == "MISSED" -> "That place moved. The one still spot lies on 'both' lines."; n == 0 -> "Somebody opened this photo, and one spot 'never moved'."; n == 1 -> "'${tracks[0].name.replaceFirstChar { it.uppercase() }}' went along this line, so the still spot is somewhere on it."; else -> "Two lines. Now tap the spot that 'never moved'." },
        when { beat != "ASK" -> ""; n == 0 -> "To find it, tap a thing and see the way it went."; n == 1 -> if (twin == "") "Now tap a thing that went 'another way'." else "${twin.replaceFirstChar { it.uppercase() }} went almost the 'same' way: tap another thing."; else -> "" }, low = 62, pad = { if (beat == "ASK") Card("Before and after") { k.set(1.0); k.go(1.6, 1500) } else Go(t, "Next", !runs.busy, onNext) }) { area ->
        PhotoPanel(area, "The photo of the truck, opened by somebody", { Seen(beat, it::at, c, photo) }, { plot -> Modifier.fingerFor(beat, { beat == "ASK" }, onUp = { o, tap -> if (tap) tap(plot.back(o), plot.bounds.mid) }) },
            over = { plot -> if (beat == "ASK") { if (n < 2) { for (x in photo.things) if (plot.bounds.has(now(x)) && x !in tracks) QuietSpot(x.name, plot.at(now(x))) { tap(now(x), plot.bounds.mid) } } else { QuietSpot("Where the lines cross", plot.at(c)) { tap(c, plot.bounds.mid) }; QuietSpot("The middle of the photo", plot.at(plot.bounds.mid)) { tap(plot.bounds.mid, plot.bounds.mid) } } } }) { plot ->
            photo.draw(this, plot, c, k.v); for (x in tracks) { line(plot, x.at, now(x), Hue.night.copy(alpha = 0.7f), 4.6.dp); line(plot, x.at, now(x), Color(0xFFFFF0B0), 2.dp); thread(plot, x.at, now(x), w = 3f); drawCircle(Hue.pink, 5.dp.toPx(), plot.at(x.at)); drawCircle(Hue.gold, 6.dp.toPx(), plot.at(now(x))) }
            if (runs.v > 0) { trails(plot, photo, c, 1.6, runs.v); said?.takeIf { beat == "MISSED" }?.let { chalkMark(plot.at(it)) }; if (runs.v > 0.85) nail(plot.at(c), ((1 - runs.v) / 0.15).toFloat()) } } } }

// ------------------------------------------------------------------------------------------------ pull the lamp

/** Carries the lamp along its thread, mark by mark, with a click at each. */
@Composable private fun rememberMarks(at: Ease): (Double) -> Unit { val sounds = LocalSounds.current; val buzz = rememberBuzz(); return { d -> val w = Math.round(d).toDouble(); val to = if (abs(d - w) < 0.22) w else d; if (to == w && at.v != w) { sounds.note(262.0 * (1 + w / 8), 130, 0.25f); buzz() }; at.set(to) } }

@Composable
private fun PullTheLamp(stage: Stage, photo: Photo, onChalk: (Int) -> Unit, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val set = rememberGeo(); var beat by remember { mutableStateOf("CHALK") }; var chalk by remember { mutableIntStateOf(0) }; val lamp = rememberEase(LAMP, stage.still); val marks = rememberMarks(lamp); var adds by remember { mutableStateOf(false) }; val by = rememberEase(0.0, stage.still); val who = remember { stage.scene().who }; var off by remember { mutableStateOf(0.0) }
    val toLamp = photo.lamp.unit; val toHorn = photo.horn.unit; val pulling = beat == "PULL" || beat == "FORCE"; val far = lamp.v; val horn = if (adds) HORN + far - LAMP else HORN * far / LAMP
    fun settle() { if (lamp.v != 6.0) return; if (beat == "PULL") { beat = "SAME"; sounds.good() } else if (beat == "FORCE") { beat = "BENT"; sounds.thud() } }
    fun step(n: Int) { if (pulling) { marks((lamp.v + n).coerceIn(1.0, 7.0)); settle() } else if (beat == "CHALK") { chalk = ((if (chalk == 0) 5 else chalk) + n).coerceIn(4, 12); sounds.pop() } }
    val mine = if (chalk == 8) "You chalked 8" else "$who chalked 8"
    Place(t, when (beat) { "CHALK" -> "Pull the lamp from 3 to 6, and where does the 'horn' go?"; "PULL" -> "Now pull the 'lamp' out to 6."; "SAME" -> (if (chalk == 10) "Just where you chalked it: 10." else "You chalked $chalk, but it went to '10'.") + " The horn, too, is 'twice' as far out."; "FORCE" -> "$mine: 'three more'. Pull the lamp to 6 again, and see every spot go 3 marks further."; else -> if (adds) "The horn is at 8 now, but the straight pole is 'bent'." else "Two 'times' as far for every spot: the pole is straight again." },
        when (beat) { "CHALK" -> "It is at 5 now: slide your chalk along its thread."; "PULL" -> "The whole photo comes with it."; "BENT" -> if (adds) "Adding spoils a shape." else ""; else -> "" }, low = 122, pad = {
        when (beat) { "CHALK" -> { Stepper(t, if (chalk == 0) "horn: ?" else "horn: $chalk", "Chalk nearer", "Chalk further", chalk != 4, chalk != 12, ::step); Go(t, "That is my mark", chalk > 0) { onChalk(chalk); stage.answered(Told("other-side", 0.15, "10", mapOf(Bug.ADD to "8", Bug.BACK to "2½", Bug.ONE to "5")), "$chalk", look = photo.look, stage = stage.depth.coerceIn(1, 2)); beat = "PULL" } }
            "PULL", "FORCE" -> Stepper(t, "lamp: ${soft(far)}", "Lamp nearer", "Lamp further", far > 1, far < 7, ::step)
            "SAME" -> { Line { Plate(t, if (stage.depth >= 3) "lamp: 6 ÷ 3 = 2" else "6 ÷ 3 = 2"); Plate(t, if (stage.depth >= 3) "horn: 10 ÷ 5 = 2" else "10 ÷ 5 = 2") }; Go(t, "Next") { lamp.go(LAMP, 500) { adds = true; beat = "FORCE" } } }
            else -> { Line { Card("3 more for all", picked = adds) { if (!adds) { adds = true; by.set(0.0); by.go(3.0, 700) } }; Card("2 times for all", picked = !adds) { if (adds) { adds = false; by.set(0.0) } } }; Go(t, if (stage.depth <= 1) "Keep this" else "Next", !adds, onNext) } } }) { area ->
        PhotoPanel(area, "The photo, with a nail in it. The lamp is at mark ${soft(far)}" + if (beat == "CHALK") "" else ", the horn at mark ${soft(horn)}", { Seen(beat, it::at, photo, listOf(chalk, far, horn)) }, { plot -> Modifier.fingerFor(beat, { o -> val p = plot.back(o); if (beat == "CHALK") true else if (pulling) { off = lamp.v - (p dot toLamp); true } else false }, { o, _ -> val p = plot.back(o); if (beat == "CHALK") { val n = (p dot toHorn).roundToInt().coerceIn(4, 12); if (n != chalk) { chalk = n; sounds.pop() } } else if (pulling) marks(((p dot toLamp) + off).coerceIn(1.0, 7.0)) },
            { o, tap -> if (tap && beat == "CHALK") chalk = (plot.back(o) dot toHorn).roundToInt().coerceIn(4, 12); if (tap && pulling) { val d = (plot.back(o) dot toLamp); if (d > 1 && (plot.back(o) far toLamp * d) < 2) marks(Math.round(d).toDouble().coerceIn(1.0, 7.0)) }; settle() }) }) { plot ->
            if (adds) photo.bend(this, plot, P.O, if (by.busy) by.v else far - LAMP) else photo.draw(this, plot, P.O, far / LAMP)
            thread(plot, P.O, toLamp * maxOf(far, if (beat == "CHALK" || pulling) 6.0 else far)); thread(plot, P.O, toHorn * maxOf(horn, if (chalk > 0) chalk.toDouble() else 0.0, if (beat == "CHALK") 12.0 else 0.0)); knots(plot, P.O, toLamp, maxOf(6, far.toInt())); knots(plot, P.O, toHorn, if (beat == "CHALK") 12 else maxOf(horn.toInt(), chalk))
            if (beat == "CHALK" || beat == "PULL") { val o = plot.at(toLamp * 6.0); ringOn(o, 9f, Color.White, 2.4f) }
            if (chalk > 0) chalkMark(plot.at(toHorn * chalk.toDouble())); nail(plot.at(P.O)); val side = 21.dp.toPx(); val a = plot.at(toLamp * far); val b = plot.at(toHorn * horn); if (pulling) ringOn(a, 17f)
            pill(set, soft(far), a + Offset(-side, side * 0.3f)); pill(set, soft(horn), b + Offset(-side * 0.4f, -side * 1.05f)); if (chalk > 0 && abs(chalk - horn) > 0.7) pill(set, "$chalk", plot.at(toHorn * chalk.toDouble()) + Offset(side * 0.5f, side * 1.1f), Hue.chalk, Hue.night, 15, Hue.night) } } }

// ------------------------------------------------------------------------------------------------ and back in

/** The photo has been opened twice as wide: the lamp is at 6 and the horn at 10. */
@Composable
private fun ComeBack(stage: Stage, photo: Photo, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val set = rememberGeo(); var beat by remember { mutableStateOf("BACK") }; val lamp = rememberEase(6.0, stage.still); val marks = rememberMarks(lamp); var off by remember { mutableStateOf(0.0) }; val says = remember { listOf(rat(1, 3), HALF, rat(2, 3), rat(3, 4), 1.r, rat(3, 2), 2.r) }; var i by remember { mutableIntStateOf(4) }; var sure by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf(1.r) }
    val toLamp = photo.lamp.unit; val toHorn = photo.horn.unit; val far = lamp.v; val horn = far * 5 / 3
    fun settle() { if (beat == "BACK" && lamp.v == 3.0) { beat = "HALF"; sounds.good() } }
    fun step(n: Int) { marks((lamp.v + n).coerceIn(1.0, 7.0)); settle() }
    Place(t, when (beat) { "BACK" -> "Now the other way. Pull the lamp back 'in', from 6 to 3."; "HALF" -> "Every spot is 'half' as far out, so this time the number is '½'."; "SAY" -> "This time the lamp will go from 6 to '4'."; else -> if (pick == rat(2, 3)) "Yes: 6 × ⅔ = 4, and this number is called the 'scale factor'." else (if (pick == 1.r) "×1 left it at 6." else "${times(pick)} took it to ${num(6.r * pick)}.") + " The number is 4 ÷ 6 = '⅔', called the 'scale factor'." },
        when (beat) { "SAY" -> "6 times what number is 4?"; "NAMED" -> if (pick == rat(2, 3)) "Above 1 is bigger, below 1 is smaller." else ""; else -> "" }, low = 122, pad = {
        when (beat) { "BACK" -> Stepper(t, "lamp: ${soft(far)}", "Lamp nearer", "Lamp further", far > 1, far < 7, ::step)
            "HALF" -> { Line { Plate(t, "3 ÷ 6 = ½"); Plate(t, "5 ÷ 10 = ½") }; Go(t, "Next") { lamp.go(6.0, 600) { beat = "SAY"; stage.asked() } } }
            "SAY" -> { Stepper(t, times(says[i]), "A smaller number", "A bigger number", i > 0 && !lamp.busy, i < says.size - 1 && !lamp.busy) { i += it; sure = true }; Go(t, "Try it", sure && !lamp.busy) { val q = Told("name-number", 0.60, "⅔", mapOf(Bug.BACK to "1½")); stage.answered(q, num(says[i]), look = photo.look, stage = 2); pick = says[i]; val to = 6 * pick.toDouble(); lamp.go(to, 800) { if (pick == rat(2, 3)) { sounds.good(); beat = "NAMED" } else { sounds.thud(); lamp.go(4.0, 1400) { beat = "NAMED" } } } } }
            else -> { Line { Plate(t, if (stage.depth >= 3) "k = 4 ÷ 6 = ⅔" else "4 ÷ 6 = ⅔"); Plate(t, "6⅔ ÷ 10 = ⅔") }; Go(t, if (stage.depth == 2) "Keep this" else "Next", onTap = onNext) } } }) { area ->
        PhotoPanel(area, "The photo, with a nail in it. The lamp is at mark ${soft(far)}, the horn at mark ${soft(horn)}", { Seen(beat, it::at, photo, far) }, { plot -> Modifier.fingerFor(beat, { o -> off = lamp.v - (plot.back(o) dot toLamp); beat == "BACK" }, { o, _ -> marks(((plot.back(o) dot toLamp) + off).coerceIn(1.0, 7.0)) }, { o, tap -> if (tap) { val d = plot.back(o) dot toLamp; if (d > 1 && (plot.back(o) far toLamp * d) < 2) marks(Math.round(d).toDouble().coerceIn(1.0, 7.0)) }; settle() }) }) { plot ->
            photo.draw(this, plot, P.O, far / LAMP); thread(plot, P.O, toLamp * 6.0); thread(plot, P.O, toHorn * 10.0); knots(plot, P.O, toLamp, 6); knots(plot, P.O, toHorn, 10); if (beat == "BACK" || beat == "SAY") ringOn(plot.at(toLamp * if (beat == "BACK") 3.0 else 4.0), 9f, Color.White, 2.4f)
            nail(plot.at(P.O)); val side = 21.dp.toPx(); val a = plot.at(toLamp * far); if (beat == "BACK") ringOn(a, 17f); pill(set, soft(far), a + Offset(-side, side * 0.3f)); pill(set, soft(horn), plot.at(toHorn * horn) + Offset(-side * 0.4f, -side * 1.05f)) } } }

// ------------------------------------------------------------------------------------------------ another nail

@Composable
private fun MoveTheNail(stage: Stage, photo: Photo, onNext: () -> Unit) { val t = Hue.truck; val sounds = LocalSounds.current; val set = rememberGeo(); var beat by remember { mutableStateOf("NAIL") }; var c by remember { mutableStateOf(P.O) }; val k = rememberEase(1.0, stage.still); var slide by remember { mutableStateOf(P.O) }; val glide = rememberEase(0.0, stage.still); var from by remember { mutableStateOf(P.O) }; val home = c // with ×2, moving the nail by c moves the copy by −c
    fun open() { beat = "OPENS"; k.go(2.0, 1100) { beat = "SLIDE"; sounds.pop() } }
    fun fit() { from = slide; beat = "FITS"; glide.set(0.0); glide.go(1.0, 450) { sounds.good() } }
    val at = if (beat == "FITS") mix(from, home, glide.v) else slide
    Place(t, when (beat) { "NAIL" -> "The white lines are your ×2 copy. Put the nail 'somewhere else': tap a place, or drag it."; "OPENS" -> "The same number, another nail..."; "SLIDE" -> "It landed elsewhere. Slide it on to the white lines: is it another 'size'?"; else -> "They 'fit': the number says how 'big', the nail says 'where'." },
        when (beat) { "FITS" -> "Even the corners stayed: 90° is still 90°."; else -> "" }, low = 62, pad = {
        when (beat) { "NAIL" -> Go(t, "Open ×2", c far P.O >= 2.5) { open() }; "OPENS" -> Go(t, "Open ×2", false) {}; "SLIDE" -> Card("Slide it for me") { fit() }; else -> Go(t, "Keep this", !glide.busy, onNext) } }) { area ->
        PhotoPanel(area, if (beat == "FITS") "Both copies lie exactly on each other" else "The photo, and the lines of its first copy", { Seen(beat, it::at, c, photo) }, { plot -> Modifier.fingerFor(beat, { beat == "NAIL" || beat == "SLIDE" }, { o, by -> if (beat == "NAIL") c = plot.bounds.wider(-1.5).keep(plot.back(o)) else { slide += P(by.x / plot.scale.toDouble(), -by.y / plot.scale.toDouble()); if (slide far home < 0.7) fit() } }, { o, tap -> if (tap && beat == "NAIL") c = plot.bounds.wider(-1.5).keep(plot.back(o)) }) },
            over = { plot -> if (beat == "NAIL") for (x in listOf(photo.things[3], photo.things[5], photo.things[7])) QuietSpot(x.name, plot.at(x.at)) { c = x.at } }) { plot ->
            photo.draw(this, plot, c, k.v, at); photo.draw(this, plot, P.O, 2.0, sketch = Color.White.copy(alpha = if (beat == "FITS") 0.95f else 0.75f)); if (beat == "FITS" && !glide.busy) { val w = photo.window.map { it * 2.0 }; corner(plot, w[1], w[0], w[3], Hue.pink); corner(plot, w[1], w[2], w[3], Hue.pink); pill(set, "90°", (plot.at(w[0]) + plot.at(w[2])) / 2f) }
            nail(plot.at(c)); if (beat == "NAIL") ringOn(plot.at(c) - Offset(0f, 8.dp.toPx()), 18f) } } }
