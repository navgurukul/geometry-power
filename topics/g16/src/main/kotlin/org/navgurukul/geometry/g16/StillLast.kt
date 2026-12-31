package org.navgurukul.geometry.g16

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

// "Make the last one move": pull the ribbons, tie them, let them cross, swap them. The last dancer is never touched.

private enum class Beat { WALK, HAND, HANDS, BET, PULL, PULLED, FREE, TIE, TIED, WHAT, WHICH, LEAN, SWING, TIE2, SPUN, GUESS, SEEN, SWAP, SHARE, THIRD, ONTO, EVER, NEVER }

@Composable
internal fun StillLast(stage: Stage) { val depth = stage.depth.coerceIn(1, 3); val sounds = LocalSounds.current
    val f = remember { val g = listOf(30.0, 40.0, 55.0).random(stage.rng); Floor16(if (depth < 3) rowLeaning(stage) else leaning(stage), xs = if (depth == 1) listOf(-4.0) else listOf(-4.0, 0.0), angs = if (depth == 3) listOf(110.0, 110.0 + g) else listOf(110.0, 150.0), crossed = depth == 3).also { stage.asked()
        if (depth == 1) it.shown = 2 else if (depth == 3) { it.shown = 1; it.hidden = emptySet() }; it.reach = { i -> -7.0..7.0 } } }
    var beat by remember { mutableStateOf(when (depth) { 1 -> Beat.WALK; 2 -> Beat.BET; else -> Beat.GUESS }) }
    val run = rememberRun(stage.still); var goal by remember { mutableStateOf<P?>(null) }; var walked by remember { mutableDoubleStateOf(0.0) }; var ok by remember { mutableStateOf(true) }; val gaps = remember { mutableStateListOf<String>() }; var travel by remember { mutableDoubleStateOf(0.0) }; var before by remember { mutableDoubleStateOf(0.0) }
    val push = if (depth == 1) 1.0 else 1.5; val home = remember { mutableDoubleStateOf(0.0) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var lost by remember { mutableStateOf(false) }; var pick by remember { mutableIntStateOf(-1) }; var note by remember { mutableStateOf("") }
    // Asha walks to where the finger points, and looks where she is going.
    rememberFrames(on = goal != null) { dt -> val g = goal ?: return@rememberFrames; val d = g - f.at; val s = 7.0 * dt; if (d.len > 0.15) f.face += short(d.dir - f.face) * (1 - exp(-9.0 * dt)); if (d.len <= s) { walked += d.len; f.at = g; goal = null } else { walked += s; f.at += d.unit * s } }
    // When the walk is over she turns back, so that her scarf hangs clear of the names.
    rememberFrames(on = goal == null && beat != Beat.WALK && f.face != f.rest) { dt -> val d = short(f.rest - f.face); f.face = if (abs(d) < 1) f.rest else f.face + d * (1 - exp(-7.0 * dt)) }
    /** Her side of ribbon 1, as far as the screen shows it. */
    fun walk(p: P) { val x = p.x.coerceIn(-7.9, -5.2); val c = cos(f.turn * PI / 180) * x; val s = sin(f.turn * PI / 180); val a = (c - 4.7) / s; val b = (c + 4.7) / s; val g = P(x, p.y.coerceIn(maxOf(minOf(a, b), -4.2), minOf(maxOf(a, b), 4.2))); if (stage.still) { walked += g far f.at; if ((g far f.at) > 0.1) f.face = (g - f.at).dir; f.at = g } else goal = g }
    fun note() { val t = f.tape(); if (t !in gaps) gaps += t }
    val gap0 = remember { mutableStateOf("") }
    /** How far each ribbon may go, so that the dancers stay apart and in sight. */
    fun limits() { f.reach = { i -> if (f.crossed) { if (f.tied) -1e9..1e9 else if (i == 1) f.angs[0] + 10.0..f.angs[0] + 100.0 else f.angs[1] - 100.0..f.angs[1] - 10.0 }
        else if (f.tied) { val r1 = if (i == 0) 0.0 else f.gap; val most = ((f.last - 1.7 + f.at.x) / 2).coerceIn(-3.5, -1.5); (-5.0 + r1)..(most + r1) } else if (i == 1) (f.xs[0] + 1.0)..(f.xs[0] + 6.5) else -5.0..(f.xs[1] - 1.0) } }
    fun next(b: Beat) { beat = b; stage.asked(); trail.clear(); lost = false; when (b) {
        Beat.HAND -> { walk(P(-6, 0.4)); if (stage.still) f.face = f.rest; f.xs += 0.0; f.asked = 2; f.shown = 3; f.newest = 0f; run.go(0.8) { f.newest = 1f } }
        Beat.BET -> { f.asked = -1; f.marks = false; home.doubleValue = f.xs[1]; f.aim = f.xs[1] + push; f.chalk = f.last }
        Beat.PULL -> { f.loose = setOf(1); f.reach = { home.doubleValue..(home.doubleValue + push) } }
        Beat.FREE -> { f.chalk = null; f.aim = null; f.marks = true; f.loose = if (depth == 1) setOf(1) else setOf(0, 1); gap0.value = f.tape(); gaps.clear(); note(); limits() }
        Beat.TIED -> { f.tied = true; f.loose = setOf(0, 1); travel = 0.0; before = f.xs[0]; limits(); sounds.pop() }
        Beat.WHAT -> f.loose = emptySet()
        Beat.LEAN -> { f.tied = false; f.glow = false; f.marks = false; f.loose = emptySet(); f.xs[0] = -4.0; f.xs[1] = 0.0 }
        Beat.SWING -> { f.marks = true; f.loose = setOf(1); gaps.clear(); note(); limits() }
        Beat.SPUN -> { f.tied = true; f.loose = setOf(0, 1); travel = 0.0; before = f.angs[0]; limits(); sounds.pop() }
        Beat.GUESS -> f.chalk = null
        Beat.SHARE -> { f.pale = true; f.loose = setOf(1); limits(); sounds.pop() }
        Beat.THIRD -> { f.pale = false; f.marks = false; f.loose = emptySet(); f.angs += third(f); f.shown = 4; f.asked = 3; f.newest = 0f; run.go(0.8) { f.newest = 1f } }
        Beat.ONTO -> f.copy = 0.0
        else -> {} } }
    if (beat == Beat.GUESS && f.chalk == null && f.marks) f.marks = false
    rememberFrames(on = run.on) { if (run.on && (beat == Beat.HAND || beat == Beat.THIRD)) f.newest = run.ease.coerceAtMost(0.999f); if (beat == Beat.LEAN) f.lean = run.ease }
    fun pulled() { trail += Triple(trail.size * 16, f.lines[0] * 20, f.lines.getOrElse(1) { 0.0 } * 20)
        if (beat == Beat.PULL && f.xs[1] > home.doubleValue + push - 1e-6) { val far = (f.chalk ?: 0.0) - Chain.last(true, listOf(f.xs[0], home.doubleValue), f.at.x); val truth = num(2 * push); ok = chalked(far, push); val said = if (ok) truth else num(far); f.marks = true; f.loose = emptySet(); f.held = -1
            stage.answered(Told("last-spot", 0.3, truth, mapOf(Bug.GAP to num(push))), said, ok, look = f.look, stage = if (depth == 1) 1 else 2); if (ok) sounds.good() else sounds.thud(); beat = Beat.PULLED }
        if (beat == Beat.TIED || beat == Beat.SPUN) { travel += abs(f.lines[0] - before); before = f.lines[0] } }
    fun lifted() { pulled(); note(); if (beat == Beat.SHARE && f.gap.near(90.0)) sounds.good(); if (stage.hand(trail).most == Drag.STUCK) lost = true }
    fun key(by: Int) { val i = pick.takeIf { it in f.loose } ?: f.loose.last(); f.pull(i, by * f.step); lifted() }
    fun turnTo(d: Double) { if (beat != Beat.ONTO) return; val dev = f.chain()[3].frame().o; val want = norm(dev.dir - f.turn - f.dir); val now = norm(d); f.copy = now; if (abs(short(now - want)) < 7) { f.copy = want; sounds.thud(); next(Beat.EVER) } }

    val enough = when (beat) { Beat.WALK -> walked > 2.4; Beat.FREE -> gaps.size >= 3; Beat.TIED -> travel > 2.2; Beat.SWING -> gaps.size >= 3; Beat.SPUN -> travel > 50; Beat.SHARE -> f.gap.near(90.0, 0.4); else -> true }
    val task = when (beat) {
        Beat.WALK -> if (enough) "'Bina' does all that Asha does, mirrored. Look at her scarf." else "Tap the floor, and 'Asha' walks there."
        Beat.HAND -> "'Chand' copies Bina over ribbon 2. Which hand will hold her scarf?"
        Beat.HANDS -> if (ok) "Right, left, 'right'. The second flip brought the scarf back." else "See the row: right, left, 'right'. The second flip brings the scarf back."
        Beat.BET -> "'Ribbon 2' will move to the dashed line. Where will 'Chand' stand then?"
        Beat.PULL -> "Now pull 'ribbon 2' to the dashed line."
        Beat.PULLED -> if (ok) "Yes! ${num(push)} for the ribbon, '${num(2 * push)}' for Chand." else "Chand went '${num(2 * push)}': ${num(push)} more in front of the ribbon, and ${num(push)} more behind it."
        Beat.FREE -> if (enough) "The slide is always 'twice' the gap." else "Pull to other gaps, and read the tape."
        Beat.TIE -> "Tie the two ribbons together. Then try to make 'Chand' move."
        Beat.TIED -> if (enough) "Bina runs about. 'Chand' stands still!" else if (lost) "You can only pull ribbons. Does any pull move 'Chand'?" else "Pull the ribbons. Can you make 'Chand' move?"
        Beat.WHAT -> note.ifEmpty { "'Asha' and 'Chand' stood still. Tap something 'else' that stayed the same." }
        Beat.WHICH -> if (ok) "Yes, the 'gap'. Only the gap says how far Chand goes." else "That moved. The thread kept its length: the 'gap'."
        Beat.LEAN -> "Must ribbons lie side by side? Let them 'cross' at a peg."
        Beat.SWING -> if (enough) "Chand is Asha 'turned', by twice the angle." else "Swing 'ribbon 2' round the peg, and read the tape."
        Beat.TIE2 -> "Tie them again, and swing both. Will 'Chand' move now?"
        Beat.SPUN -> if (enough) "Bina runs round the peg. 'Chand' stands still again!" else "Swing the tied ribbons round the peg."
        Beat.GUESS -> "Asha is copied over 1, then over 2. Where will the 'last' copy stand?"
        Beat.SEEN -> if (ok) "Close! The ribbons are ${num(f.gap)}° apart, and she went '${num(2 * f.gap)}°' round." else "She went '${num(2 * f.gap)}°' round: twice the ${num(f.gap)}° between the ribbons."
        Beat.SWAP -> "And over ribbon 2 'first'? Where would the last one stand?"
        Beat.SHARE -> if (enough) "'Square-on' ribbons: now the order makes no difference." else "She goes the 'other' way round. Swing a ribbon until both share one spot."
        Beat.THIRD -> "A third ribbon makes 'Dev'. Which hand will hold his scarf?"
        Beat.ONTO -> "${if (ok) "Yes" else "See"}, 'left'. Now turn the pale Asha round the peg until she stands on Dev."
        Beat.EVER -> "Same spot, other hand. Can any slide or turn make her 'fit' Dev?"
        Beat.NEVER -> "${if (ok) "Never" else "No, never"}: three flips turn her 'over', and no slide or turn can do that." }
    fun keep() = when (depth) { 1 -> Keepsake("Two flips over ribbons side by side make one slide, twice the gap.", "gap g → slide 2g", gaps.lastOrNull() ?: f.tape())
        2 -> Keepsake("Two flips, ribbons side by side: a slide, twice the gap. Ribbons crossing: a turn round the crossing, twice the angle.", "angle θ → turn 2θ", gaps.lastOrNull() ?: f.tape())
        else -> Keepsake("Two flips over crossing lines make one turn, twice the angle. Swap the lines and it goes the other way.", "1 then 2 ≠ 2 then 1", "At 90° both orders land on one spot.") }

    Place(Hue.floor, task, low = 112, pad = {
        when (beat) {
            Beat.WALK -> { Nudges("Asha") { walk((goal ?: f.at) + turnedBy(it * 1.5, -f.turn)) }; Go(Hue.floor, "Next", enough) { next(Beat.HAND) } }
            Beat.HAND -> Line { for (o in listOf(true, false)) Chip(if (o) "Left hand" else "Right hand", on = !run.on) { ok = !o; f.asked = -1; stage.answered(Told("last-spot", 0.2, hand(false), mapOf(Bug.FLIPS to hand(true))), hand(o), ok, guess = 0.5, look = f.look, stage = 1); if (ok) sounds.good() else sounds.thud(); beat = Beat.HANDS } }
            Beat.HANDS -> Go(Hue.floor, "Next") { next(Beat.BET) }
            Beat.BET -> { val now = Chain.last(true, listOf(f.xs[0], home.doubleValue), f.at.x); Line { AlongKeys(f, "Chalk") { f.chalk = ((f.chalk ?: now) + it * 0.5).coerceIn(now - 3, now + 5.5) } }; Go(Hue.floor, "Chalk it", !(f.chalk ?: now).near(now)) { next(Beat.PULL) } }
            Beat.PULL -> Line { AlongKeys(f, "Ribbon", onStep = ::key) }
            Beat.PULLED -> Go(Hue.floor, "Next") { next(Beat.FREE) }
            Beat.FREE, Beat.SWING, Beat.SHARE, Beat.TIED, Beat.SPUN -> { val round = f.crossed
                Tape(if (beat == Beat.SHARE) (if (enough) "1 then 2 = 2 then 1" else "1 then 2 ≠ 2 then 1") else f.tape(), was = if (beat == Beat.TIED || beat == Beat.SPUN || beat == Beat.SHARE) "" else gaps.lastOrNull { it != f.tape() } ?: "")
                Line { if (f.loose.size > 1 && !f.tied) { for (i in 0..1) Chip("${i + 1}", picked = (if (pick in f.loose) pick else 1) == i, says = "Hold ribbon ${i + 1}") { pick = i } }
                    if (round) { Key("Swing clockwise", Icon.CLOCK) { key(-1) }; Key("Swing anticlockwise", Icon.ANTI) { key(1) } } else AlongKeys(f, "Pull", onStep = ::key)
                    val last = depth == 1 && beat == Beat.TIED || beat == Beat.SPUN
                    Go(Hue.floor, if (last) "Keep this" else "Next", enough) { if (last) stage.done(keep()) else next(when (beat) { Beat.FREE -> Beat.TIE; Beat.TIED -> Beat.WHAT; Beat.SWING -> Beat.TIE2; else -> Beat.THIRD }) } } }
            Beat.TIE -> Go(Hue.floor, "Tie them") { next(Beat.TIED) }
            Beat.TIE2 -> Go(Hue.floor, "Tie them") { next(Beat.SPUN) }
            Beat.WHAT -> {}
            Beat.WHICH -> Go(Hue.floor, "Next") { next(Beat.LEAN) }
            Beat.LEAN -> Go(Hue.floor, "Cross them", !run.on) { run.go(1.3) { f.lean = 1f; next(Beat.SWING) } }
            Beat.GUESS -> Line { Key("Chalk clockwise", Icon.CLOCK) { f.chalk = norm((f.chalk ?: f.dir) - 10) }; Key("Chalk anticlockwise", Icon.ANTI) { f.chalk = norm((f.chalk ?: f.dir) + 10) }; Go(Hue.floor, "Show them", f.chalk != null) { val said = short((f.chalk ?: 0.0) - f.dir); val truth = 2 * f.gap; ok = stage.estimated(Sense.ANGLE, said, truth); val half = abs(said - f.gap) < abs(said - truth) && abs(said - f.gap) <= stage.slack(Sense.ANGLE, f.gap)
                stage.answered(Told("last-spot", 0.4, num(truth), mapOf(Bug.GAP to num(f.gap), Bug.ORDER to num(-truth))), if (ok) num(truth) else if (half) num(f.gap) else if (abs(short(said + truth)) < 15) num(-truth) else num(Math.rint(said)), ok, look = f.look, stage = 2, turned = truth); f.shown = 3; f.marks = true; if (ok) sounds.good() else sounds.thud(); beat = Beat.SEEN } }
            Beat.SEEN -> Go(Hue.floor, "Next") { f.chalk = null; next(Beat.SWAP) }
            Beat.SWAP -> Go(Hue.floor, "Swap the order") { next(Beat.SHARE) }
            Beat.THIRD -> Line { for (o in listOf(true, false)) Chip(if (o) "Left hand" else "Right hand", on = !run.on) { ok = o; f.asked = -1; stage.answered(Told("last-spot", 0.45, hand(true)), hand(o), ok, guess = 0.5, look = f.look, stage = 3); if (ok) sounds.good() else sounds.thud(); next(Beat.ONTO) } }
            Beat.ONTO -> Line { Key("Turn Asha clockwise", Icon.CLOCK) { turnTo((f.copy ?: 0.0) - 10) }; Key("Turn Asha anticlockwise", Icon.ANTI) { turnTo((f.copy ?: 0.0) + 10) } }
            Beat.EVER -> Line { Chip("Yes, from another spot") { ok = false; stage.answered(EVER, "yes", false, guess = 0.5, look = f.look, stage = 3); beat = Beat.NEVER }; Chip("No, never") { ok = true; stage.answered(EVER, "never", true, guess = 0.5, look = f.look, stage = 3); sounds.good(); beat = Beat.NEVER } }
            Beat.NEVER -> Go(Hue.floor, "Keep this") { stage.done(keep()) } }
    }) { size ->
        FloorScene(f, size, beat.name, "Dance floor. ${f.count} ribbon${if (f.count == 1) "" else "s"}, ${if (f.crossed) "crossing at a peg" else "side by side"}. Dancers in a chain: ${NAMES.take(f.shown).joinToString()}.", stage.still, wide = if (stage.moving) 2.3 else 1.7,
            onWalk = if (beat == Beat.WALK) ::walk else if (beat == Beat.ONTO) ({ p -> turnTo(short(p.dir - f.dir)) }) else null,
            onChalk = if (beat == Beat.BET) ({ v -> val now = Chain.last(true, listOf(f.xs[0], home.doubleValue), f.at.x); f.chalk = (Math.rint(v * 2) / 2).coerceIn(now - 3, now + 5.5) }) else if (beat == Beat.GUESS) ({ v -> f.chalk = v }) else null, onPulled = ::pulled, onLift = ::lifted)
        if (beat == Beat.WHAT) { val plot = remember(size) { middle(size, HALF_FLOOR, LONG_FLOOR) }
            What(f, plot, size) { k -> when (k) { Kept.STOOD -> { note = "Yes, she stood still. Tap something 'else' that stayed the same."; sounds.pop() }; Kept.SLIDE -> { note = "Yes, that slide stayed the same. What on the floor 'sets' its length?"; sounds.pop() }
                else -> { ok = k == Kept.GAP; f.glow = true; if (ok) sounds.good() else sounds.thud(); beat = Beat.WHICH } } } } } }
/** Whether a chalk mark [far] steps on from where she stood shows that she goes twice as far as a ribbon moved by [push]: to the nearest half step, the right way, and nearer to twice than to once. */
internal fun chalked(far: Double, push: Double) = abs(far - 2 * push) <= 0.5 + 1e-6 && abs(far - 2 * push) < abs(far - push) - 1e-6
/** A third ribbon through the peg that leaves Dev with room round him. */
private fun third(f: Floor16): Double { val on = Chain.all(false, f.angs, f.dir); return (0 until 36).map { norm(f.angs[0] + 5.0 * it) }.maxBy { a -> val d = Chain.next(false, a, on.last()); minOf(on.minOf { abs(short(it - d)) }, (on + d).minOf { between(it, a) } * 2.2, f.angs.minOf { between(it, a) } * 2.0) } }
private val EVER = Told("fewest-flips", 0.45, "never")

/** What one can point at when asked what stayed the same: the gap; what moved; who stood still; the slide, which kept its length because the gap did. */
private enum class Kept { GAP, MOVED, STOOD, SLIDE }
/** The things on the floor one can point at. */
@Composable private fun What(f: Floor16, plot: org.navgurukul.geometry.kit.geo.Plot, size: androidx.compose.ui.geometry.Size, say: (Kept) -> Unit) { val inset = 36f * androidx.compose.ui.platform.LocalDensity.current.density; fun mid(e: Pair<P, P>): androidx.compose.ui.geometry.Offset { return plot.at((e.first + e.second) / 2.0) }; val g = (0..1).map { f.line(it).let { (a, u) -> plot.at(plot.gripAt(a, u, size, inset)) } }; val ms = f.chain()
    Spot("The dashed arrow of the slide", mid(f.slideEnds())) { say(Kept.SLIDE) }
    Spot("The thread between the ribbons", (g[0] + g[1]) / 2f, androidx.compose.ui.unit.Dp(52f)) { say(Kept.GAP) }; for (i in 0..1) Spot("Ribbon ${i + 1}", g[i]) { say(Kept.MOVED) }
    Spot("The gap between the ribbons", mid(f.gapEnds())) { say(Kept.GAP) }; for (i in 0..2) Spot(NAMES[i], plot.at(ms[i].frame().o)) { say(if (i == 1) Kept.MOVED else Kept.STOOD) } }
