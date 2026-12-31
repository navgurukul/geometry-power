package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.ray
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.random.Random

// "Will it come back the same?": tighten clamps, shake, send the frame off by bus, and lay what comes back on the cloth.

/** Which steps the frame goes through on its way. */
private enum class Leg { SET, CALL, GONE, BACK, LAID }

/** What the bus brings back: another crew's frame, lying turned (often turned over) beside the cloth. */
internal class Came(val t: Tri, val at: List<P>, val laid: List<P>, val over: Boolean)
internal fun came(rig: Rig, rng: Random): Came { val u = returned(rig.t, rig.tight, rng); val laid = layOn(u, rig.home, keyOf(rig.tight)); val c = centroid(laid); val over = rng.nextInt(5) < 3; val turn = rng.nextInt(4, 21) * 15.0; val h = centroid(rig.home)
    val put = laid.map { it - c }.map { if (over) P(-it.x, it.y) else it }.map { spin(it, P.O, turn) + h + P(0.9, -0.7) }; return Came(u, put, laid, over) }

@Composable internal fun ByBus(stage: Stage) = when { stage.depth <= 1 -> BusOne(stage); stage.depth == 2 -> BusTwo(stage); else -> BusThree(stage) }

@Composable internal fun rememberRig(stage: Stage, tight: Set<Part> = emptySet(), key: Any? = Unit): Rig = remember(key) { val t = Nice.frames.random(stage.rng); Rig(t, stage.pose().pose(t.ps, stage.rng), stage.still, tight) }
private val STALLS = listOf(Kit(Life.SHOP, "a bangle stall", "ft"), Kit(Life.COOKING, "a sweet stall", "ft"), Kit(Life.MUSIC, "a band's stage", "ft"), Kit(Life.GAMES, "a ring-toss stall", "ft"), Kit(Life.ART, "a puppet show", "ft"), Kit(Life.FARM, "a flower stall", "ft"), Kit(Life.SPORT, "a score table", "ft"), Kit(Life.TRAVEL, "a tea tent", "ft"))
/** What this roof is for, from the learner's own world. */
internal fun frameFor(stage: Stage): Kit = stage.world.pick(stage.rng, STALLS.map { it.life }).let { l -> STALLS.first { it.life == l } }

/** One send: the poles go on the rack, the bus leaves and returns, and the frame that comes back can be dragged onto the cloth. Ends with [onLaid]. */
@Composable private fun BoxScope.Trip(size: Size, rig: Rig, plot: Plot, came: Came, leg: Leg, off: P, go: Ease, lay: Ease, live: Boolean, onDrag: (P) -> Unit, onDrop: () -> Unit) { val names = rememberNames(); val cloth = rememberCloth(plot, rig.home); val glide = remember(came, leg == Leg.LAID) { Glide(came.at.moved(off), came.laid) }; val u = with(LocalDensity.current) { 1.dp.toPx() }; val same = came.t.same(rig.t)
    fun now(): List<P> = if (leg == Leg.LAID) glide.at(lay.v) else came.at.moved(off)
    FairGround()
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (leg == Leg.GONE) "The bus is on its way." else "The frame that came back" + (if (leg == Leg.LAID) (if (same) " covers the cloth." else " does not fit the cloth.") else " lies beside the cloth."); shows(Seen(leg.name, plot::at, now(), rig)) }
        .fingerFor(leg, onDown = { live }, onMove = { o, by -> onDrag(plot.back(o) - plot.back(o - by)) }, onUp = { _, tapped -> if (!tapped) onDrop() })) {
        plot.ink.clear(); cloth.draw(this); val k = go.v
        if (leg == Leg.GONE && k < 1) { val stand = Offset(this.size.width * 0.5f, this.size.height - 34 * u); val x = when { k < 0.28 -> stand.x - (1 - smooth(k / 0.28)).toFloat() * this.size.width * 0.8f; k < 0.36 -> stand.x; k < 0.6 -> stand.x + smooth((k - 0.36) / 0.24).toFloat() * this.size.width * 0.8f; k < 0.82 -> stand.x - (1 - smooth((k - 0.6) / 0.22)).toFloat() * this.size.width * 0.8f; else -> stand.x + smooth((k - 0.86) / 0.14).toFloat() * this.size.width * 0.8f }; val b = Offset(x, stand.y)
            val out = smooth((k - 0.14) / 0.2).toFloat(); val back = smooth((k - 0.8) / 0.18).toFloat()
            if (out < 1f) loose(plot, rig.home, rig.tight, b, out, u); if (back > 0f) loose(plot, came.at, rig.tight, b, 1 - back, u)
            bus(b, 1.15f * u, (if (out >= 1f && back <= 0f) 1f else if (back > 0f) 1 - back else out)) }
        else { val ps = now(); frame(plot, ps, rig.tight, alpha = if (leg == Leg.LAID) 0.96f else 1f, grips = false); val odd = if (leg == Leg.LAID && !same) Part.entries.filter { it.pole && abs(came.t[it] - rig.t[it]) > 0.05 } else emptyList()
            names(plot, names, frameTags(plot, ps, rig.letters, Hue.fair.ink, { p -> if (p in rig.tight || leg == Leg.LAID && p.pole) came.t.show(p) else null }, odd = odd), Color(0xFFFFF1DC)) } } }
/** Three poles on their way to the rack: [k] is 1 when they lie on the bus. */
private fun DrawScope.loose(plot: Plot, ps: List<P>, tight: Set<Part>, bus: Offset, k: Float, u: Float) { for (p in Part.entries) if (p.pole) { val a = ps[(p.i + 1) % 3]; val b = ps[(p.i + 2) % 3]; val y = (p.i - 1) * 7 * u; val s = plot.back(bus + Offset(-34 * u, y)); val e = plot.back(bus + Offset(26 * u, y)); pole(plot, mix(a, s, k.toDouble()), mix(b, e, k.toDouble()), p in tight, 8.dp, alpha = 1f) } }

/** What happened when it was laid on the cloth. [bet]: how many frames the learner said there are; it is answered here. */
private fun told(rig: Rig, c: Came, bet: String = ""): Pair<String, String> = if (c.t.same(rig.t)) (if (c.over) "It covers the cloth, though it came back turned over." else "It covers the cloth.") to called(rig, bet)
    else { val p = Part.entries.filter { it.pole && it !in rig.tight }.maxByOrNull { abs(c.t[it] - rig.t[it]) } ?: Part.AB; "${rig.name(p)} is ${c.t.show(p)}, but the cloth needs ${rig.t.show(p)}." to called(rig, bet) }
/** The bet against what is true. */
private fun called(rig: Rig, bet: String): String { val c = builds(rig.t, rig.tight); val right = bet == c.say
    return when { c == Count.ONE -> if (bet.isEmpty()) "Same three poles, same three corners: the triangles are 'congruent'." else if (right) "Only one, as you said: the triangles are 'congruent'." else "You said $bet, but only one frame keeps these parts: the triangles are 'congruent'."
        bet.isEmpty() -> if (rig.stiff) "It was stiff, and yet every tight part is right!" else "Yet every tight part is right."
        c == Count.TWO -> if (right) "You said two, and this is the other one: every tight part is right." else "You said $bet, but two frames keep these parts, and this is the other."
        else -> if (right) "You said endless, and this is one of them: every tight part is right." else "You said $bet, but endless frames keep these parts, and this is one." } }

/** Holds everything one send needs, so that each depth can tell its own story round it. */
@Composable private fun rememberTrip(stage: Stage, rig: Rig): Voyage { val go = rememberEase(0.0, stage.still, rig); val lay = rememberEase(0.0, stage.still, rig); return remember(rig) { Voyage(stage, rig, go, lay) } }
private class Voyage(val stage: Stage, val rig: Rig, val go: Ease, val lay: Ease) { var leg by mutableStateOf(Leg.SET); var came by mutableStateOf<Came?>(null); var off by mutableStateOf(P.O); var sends by mutableIntStateOf(0); var misses by mutableIntStateOf(0); val tried = mutableStateListOf<Pair<Set<Part>, Boolean>>()
    val home get() = came?.t?.same(rig.t) == true
    fun send() { rig.rest(); came = came(rig, stage.rng); off = P(0, 0); lay.set(0.0); go.set(0.0); leg = Leg.GONE; sends++; go.go(1.0, 3600) { leg = Leg.BACK } }
    fun drag(by: P) { off += by }
    fun lay(then: () -> Unit) { leg = Leg.LAID; if (!home) misses++; if (tried.none { it.first == rig.tight }) tried += rig.tight to home; lay.go(1.0, 750, then) }
    fun again() { rig.rest(); leg = Leg.SET; came = null } }

@Composable private fun BoxScope.BusScene(size: Size, v: Voyage, plot: Plot, beat: String, live: Boolean, onLaid: () -> Unit = {}, onPulled: (Int) -> Unit = {}, wall: Boolean = false) { val c = v.came
    if (c != null && v.leg >= Leg.GONE) Trip(size, v.rig, plot, c, v.leg, v.off, v.go, v.lay, v.leg == Leg.BACK, v::drag) { if ((centroid(c.at.moved(v.off)) far centroid(v.rig.home)) < 3.2) v.lay(onLaid) } else RigScene(size, v.rig, plot, beat, live, onPulled = onPulled, more = v.leg.name)
    if (wall && v.tried.isNotEmpty() && v.leg < Leg.GONE) Row(Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 30.dp), Arrangement.spacedBy(5.dp)) { for ((s, ok) in v.tried.takeLast(5)) Three(v.rig.home, s, ok, 42, "${v.rig.list(s)}: ${if (ok) "came back to fit" else "came back different"}") } }

private fun report(stage: Stage, rig: Rig, kit: Kit, given: String, guess: Double) = HowMany(rig.t, rig.tight, false, rig.letters, kit).let { stage.answered(it, given, guess = guess, look = Look.of(rig.home), stage = it.deep) }

// ------------------------------------------------------------------------------------------------ depth 1: what stops it coming back wrong?

@Composable private fun BusOne(stage: Stage) { val rig = rememberRig(stage); val v = rememberTrip(stage, rig); val kit = remember { frameFor(stage) }; val sounds = LocalSounds.current; val t = Hue.fair
    var felt by remember { mutableStateOf(false) }; var bet by remember { mutableIntStateOf(0) }; var first by remember { mutableStateOf<Set<Part>?>(null) }; var round by remember { mutableIntStateOf(0) }; val n = rig.tight.size; var asked by remember { mutableStateOf(emptySet<Part>()) }; var trim by remember { mutableStateOf(false) }
    val beat = when { !felt -> "PULL"; bet == 0 -> "BET"; v.leg != Leg.SET -> v.leg.name; else -> "SET$round" }
    val c = v.came; val fresh = round == 0 || rig.tight != first; val missed = v.tried.any { it.first == rig.tight && !it.second }
    val (say, under) = when (beat) {
        "PULL" -> "This roof frame for ${kit.name} goes to the next town by bus. Pull a corner." to ""
        "BET" -> "It gives everywhere, so it could come back any shape. How many of its six clamps will you need?" to ""
        "CALL" -> "Will it come back to fit the cloth?" to ""
        "GONE" -> "People there will rebuild it from your tight parts alone." to ""
        "BACK" -> "They kept every tight part. Lay it on the cloth." to ""
        "LAID" -> if (v.home && n > 3) "It covers the cloth, with $n clamps. Would fewer do it?" to "" else if (v.home && round == 0) (if (bet == 3) "It covers the cloth. You needed three, just as you said." else "It covers the cloth. You needed three, and your bet was $bet.") to "" else told(rig, c!!)
        else -> if (missed) "Another frame came back with these. " + (if (n < 3) "Tighten one more." else "Loosen one, and try another.") to "" else if (n == 3 && !fresh) "You sent these three already. Loosen one, and try another." to "" else if (rig.pulls > 0 && n > 0) (rig.felt() + (if (!rig.stiff) " Tighten one more." else if (trim && n > 3) " Loosen one more." else if (n < 6) " The loose parts cannot change now." else " Every part is tight.")) to ""
            else if (trim && n > 3) "Loosen one clamp, then pull. Is it still stiff?" to "" else if (n == 0) (if (round == 0) "Tighten a clamp, then pull again." else "Another three? Tighten different clamps.") to (if (round == 0) "Use as few as you can." else "") else (if (v.misses > 0 && round == 0 && !trim) "What could still change? Tighten that too, then pull." else "Now pull a corner. What can still move?") to "" }
    Place(t, say, under, 172, pad = { when (beat) {
        "PULL" -> Card("Shake it") { rig.shake(rig.around()) }
        "BET" -> Line(6) { for (k in 1..6) Card("$k", size = 20) { bet = k } }
        "CALL" -> Line { Card("It will fit") { report(stage, rig, kit, "one", 0.5); v.send() }; Card("It may not") { report(stage, rig, kit, builds(rig.t, rig.tight).let { if (it == Count.ONE) "endless" else it.say }, 0.5); v.send() } }
        "GONE" -> Unit
        "BACK" -> Go(t, "Lay it on the cloth") { v.lay { if (v.home) sounds.good() else sounds.thud() } }
        "LAID" -> Go(t, if (v.home && n == 3 && round == 1) "Keep this" else if (v.home && n > 3) "Try with fewer" else if (v.home) "Can another three do it?" else "Change the clamps", !v.lay.busy) {
            if (v.home && n == 3 && round == 1) stage.done(Keepsake("Three parts in the right places settle the other three.", "△ABC ≅ △PQR", "First ${rig.list(first!!)}, then ${rig.list(rig.tight)}."))
            else if (v.home && n == 3) { first = rig.tight; round = 1; v.again(); rig.set(emptySet()) } else { trim = v.home; v.again() } }
        else -> { Clamps(rig, open = { round == 0 || it in rig.tight || n < 3 }) { sounds.pop(); rig.clamp(it) }
            Line { Card("Shake it") { rig.shake(rig.around()) }; Go(t, "Send it", n > 0 && fresh && !missed && (round == 0 || n == 3)) { if (round == 1 && asked != rig.tight) { asked = rig.tight; rig.rest(); stage.asked(); v.leg = Leg.CALL } else v.send() } } } } }) { size ->
        BusScene(size, v, rememberPlot(size, rig.home, 5.6), beat, beat == "PULL" || beat.startsWith("SET"), { if (v.home) sounds.good() else sounds.thud() }, { if (!felt) felt = true }) } }

// ------------------------------------------------------------------------------------------------ depth 2: one, two or endless?

/** The pole that faces the tight corner, swung from its other end: it meets the line from the corner in one or two places. */
internal class Swing(val home: List<P>, val t: Tri, s: Set<Part>) { val cornerAt = s.first { !it.pole }.i; val facing = s.first { it.pole && it.i == cornerAt }; val tipAt = s.first { it.pole && it.i != cornerAt }.i; /** The end of the other tight pole, where the facing pole hangs. */ val pivotAt = 3 - cornerAt - tipAt
    val corner = home[cornerAt]; val pivot = home[pivotAt]; val r = t[facing]; val dir = (home[tipAt] - corner).unit; val meets: List<P> = listOf(home[tipAt], corner + dir * twin(t, s)[Part.poleOf(cornerAt, tipAt)]).sortedBy { it far corner } }

@Composable internal fun BoxScope.SwingScene(size: Size, plot: Plot, rig: Rig, w: Swing, found: Set<Int>, still: Boolean, auto: Ease, beat: String, ink: Color = Hue.fair.ink, ground: @Composable () -> Unit = { FairGround() }, onFound: (Int) -> Unit) { val names = rememberNames(); val cloth = rememberCloth(plot, rig.home); val sounds = LocalSounds.current
    val a0 = (w.meets[0] - w.pivot).dir; val a1 = (w.meets[1] - w.pivot).dir; val gap = norm(a1 - a0).let { if (it > 180) it - 360 else it }; val start = a0 - gap * 0.55; val end = a1 + gap * 0.45
    var th by remember(w) { mutableStateOf(start) }; val near = 4.0
    fun turnTo(d: Double) { val hit = listOf(a0, a1).indexOfFirst { abs(norm(d - it + 180) - 180) < near }; th = if (hit >= 0) listOf(a0, a1)[hit] else d; if (hit >= 0 && hit !in found) { sounds.pop(); onFound(hit) } }
    rememberFrames(auto.busy) { turnTo(start + (end - start) * auto.v) }
    ground()
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "${rig.name(w.facing)} hangs from ${rig.letters[w.pivotAt]} and swings. It has met the line ${listOf("no times", "once", "twice")[found.size]}."; shows(Seen(beat, plot::at, w)) }
        .fingerFor(beat, onDown = { true }, onMove = { o, _ -> val p = plot.back(o); if ((p far w.pivot) > 0.8) turnTo((p - w.pivot).dir) }, onUp = { _, _ -> })) { plot.ink.clear(); cloth.draw(this, 0.55f); val tip = w.pivot + P.polar(w.r, th)
        ray(plot, w.corner, w.corner + w.dir, Color(0x59512A08), 7.dp); ray(plot, w.corner, w.corner + w.dir, Hue.chalk, 3.5.dp); ring(plot, Circle(w.pivot, w.r), Hue.chalk.copy(alpha = 0.8f), 2.dp, dash = true)
        for (i in found) { val m = w.meets[i]; pole(plot, w.pivot, m, true, 7.dp, alpha = 0.35f, clamp = false) }
        hinge(plot, w.corner + w.dir, w.corner, w.pivot, true, r = 25.dp); pole(plot, w.corner, w.pivot, true); pole(plot, w.pivot, tip, true, steel = if (abs(norm(th - a0 + 180) - 180) < 0.01 || abs(norm(th - a1 + 180) - 180) < 0.01) Hue.good else Hue.steel); knob(plot, w.corner, true); knob(plot, w.pivot, false); knob(plot, tip, false, grip = true)
        for (i in w.meets.indices) { val o = plot.at(w.meets[i]); if (i in found) { drawCircle(Hue.good, 8.dp.toPx(), o); drawCircle(Color.White, 3.5.dp.toPx(), o); plot.ink.dot(o, 9.dp.toPx()) } }
        val tags = ArrayList<org.navgurukul.geometry.kit.geo.Tag>(); tags += org.navgurukul.geometry.kit.geo.name("${rig.letters[w.cornerAt]}", w.corner, ink, 20f, "k"); tags += org.navgurukul.geometry.kit.geo.name("${rig.letters[w.pivotAt]}", w.pivot, ink, 20f, "p"); tags += org.navgurukul.geometry.kit.geo.onSide(rig.t.show(w.facing), w.pivot, tip, w.corner, ink, 18f, "f"); val base = Part.poleOf(w.cornerAt, w.pivotAt)
        tags += org.navgurukul.geometry.kit.geo.onSide(rig.t.show(base), w.corner, w.pivot, w.home[w.tipAt], ink, 18f, "b"); tags += org.navgurukul.geometry.kit.geo.inCorner(rig.t.show(Part.corner(w.cornerAt)), w.corner + w.dir * 4.0, w.corner, w.pivot, false, ink, 15f, "a")
        for (i in found) tags += org.navgurukul.geometry.kit.geo.near(num(w.meets[i] far w.corner), w.meets[i], (w.corner + w.dir * 3.0 - w.pivot).dir, Hue.good, 20f, "m$i"); names(plot, names, tags, Color(0xFFFFF1DC)) }
    for (i in 0..1) QuietSpot("Swing ${rig.name(w.facing)} to place ${i + 1} on the line", plot.at(w.meets[i])) { turnTo(if (i == 0) a0 else a1) } }

@Composable private fun BusTwo(stage: Stage) { val rig = rememberRig(stage); val v = rememberTrip(stage, rig); val kit = remember { frameFor(stage) }; val sounds = LocalSounds.current; val t = Hue.fair; val trap = remember { setOf(Part.AB, Part.BC, Part.A) }
    var round by remember { mutableIntStateOf(0) }; val n = rig.tight.size; var found by remember { mutableStateOf(emptySet<Int>()) }; var swing by remember { mutableStateOf(false) }; var full by remember { mutableStateOf(false) }; var bet by remember { mutableStateOf("") }; val auto = rememberEase(0.0, stage.still)
    val beat = when { swing -> "SWING"; v.leg != Leg.SET -> v.leg.name; else -> "SET$round" }; val all = remember { THREES.count { builds(rig.t, it) == Count.ONE } }
    fun call(c: Count) { bet = c.say; report(stage, rig, kit, c.say, 1 / 3.0); v.send() }
    val used = round == 2 && (rig.tight == trap || v.tried.any { it.first == rig.tight })
    val (say, under) = when (beat) {
        "SWING" -> if (found.size < 2) "${rig.name(Part.BC)} hangs from ${rig.letters[1]}. Swing it: where does it meet the line from ${rig.letters[0]}?" to "" else "It meets the line twice. So two frames keep the same three parts." to ""
        "CALL" -> "How many different frames can be built from these three?" to "A frame turned over counts as the same one."
        "GONE" -> "Off it goes. They know your three tight parts, and nothing else." to ""
        "BACK" -> "Here is what they built. Lay it on the cloth." to ""
        "LAID" -> told(rig, v.came!!, bet)
        else -> if (full) "That is three already. Loosen one first." to "" else if (n == 3 && used) "You tried these three already. Loosen one, and tighten another." to "" else if (rig.pulls > 0) rig.felt() to (if (round == 1) "Now send it, or shake it again." else "") else if (round == 1) "Now ${rig.list(trap)} are tight. Shake it." to "" else if (round == 2) "Find another three that brings it back to fit." to (if (n == 0) "" else "Shake it before you send it.") else if (n == 0) "The roof of ${kit.name} travels with three clamps. Which three bring it back to fit the cloth?" to "" else "Pull a corner. What can still move?" to "" }
    Place(t, say, under, 172, pad = { when (beat) {
        "SWING" -> if (found.size < 2) Card("Swing it for me") { auto.set(0.0); if (stage.still) found = setOf(0, 1) else auto.go(1.0, 3200) } else Go(t, "Find another three") { swing = false; round = 2; v.again(); rig.set(emptySet()) }
        "CALL" -> Line { for (c in Count.entries) Card(c.say) { call(c) } }
        "GONE" -> Unit
        "BACK" -> Go(t, "Lay it on the cloth") { v.lay { if (v.home) sounds.good() else sounds.thud() } }
        "LAID" -> Go(t, when { round == 1 -> "How can that be?"; !v.home -> "Change the clamps"; round == 0 -> "Next"; else -> "Keep this" }, !v.lay.busy) { when { round == 1 -> { swing = true }; !v.home -> v.again(); round == 0 -> { round = 1; v.again(); rig.set(trap) }
            else -> stage.done(Keepsake("Three clamps can settle a frame. Two poles and a corner that is not between them may leave two.", "△ABC ≅ △PQR", "Of all 20 threes, $all bring this frame back. ${rig.list(trap)} do not.")) } }
        else -> { Clamps(rig, open = { round != 1 }) { full = false; if (it !in rig.tight && n == 3) full = true else { sounds.pop(); rig.clamp(it) } }
            Line { Card("Shake it") { rig.shake(rig.around()) }; Go(t, "Send it", n == 3 && (round != 1 || rig.pulls > 0) && !used) { stage.asked(); rig.rest(); v.leg = Leg.CALL } } } } }) { size -> val plot = rememberPlot(size, rig.home, 5.6)
        if (swing) SwingScene(size, plot, rig, remember { Swing(rig.home, rig.t, trap) }, found, stage.still, auto, beat) { found = found + it } else BusScene(size, v, plot, beat, beat.startsWith("SET"), { if (v.home) sounds.good() else sounds.thud() }, wall = true) } }

// ------------------------------------------------------------------------------------------------ depth 3: hunt the ones that fail, then name them all

@Composable private fun BusThree(stage: Stage) { val rig = rememberRig(stage); val v = rememberTrip(stage, rig); val kit = remember { frameFor(stage) }; val sounds = LocalSounds.current; val t = Hue.fair
    var goal by remember { mutableIntStateOf(0) }; val n = rig.tight.size; var full by remember { mutableStateOf(false) }; var hunted by remember { mutableStateOf<Set<Part>?>(null) }; var named by remember { mutableIntStateOf(-1) }; var said by remember { mutableStateOf<String?>(null) }; var bet by remember { mutableStateOf("") }; val used = v.tried.any { it.first == rig.tight }
    val sorts = remember { val l = listOf("SSS", "SAS", "ASA", "SSA"); l.shuffled(stage.rng).map { w -> THREES.filter { nameOf(it) == w && (w != "SSA" || builds(rig.t, it) == Count.TWO) }.random(stage.rng) } }
    val naming = named >= 0; val beat = when { naming -> "NAME$named"; v.leg != Leg.SET -> v.leg.name; else -> "SET$goal" }
    /** Goal 0: stiff, yet another frame comes back. Goal 1: three tight parts that never make it stiff. */
    fun met() = if (goal == 0) !v.home && rig.stiff else !rig.stiff
    fun why(s: Set<Part>, pick: String): String { val real = nameOf(s); val k = s.filter { !it.pole }; return if (pick == real) when (real) { "SSS" -> "Yes: three sides."; "SAS" -> "Yes: ${rig.name(k[0])} lies between the two poles."; "ASA" -> "Yes: the pole joins the two corners."; else -> "Yes, and ${rig.name(k[0])} is not between the poles. That is the one to fear!" }
        else when (real) { "SSS" -> "All three tight parts here are poles, and S stands for a side."; "SAS" -> "Two poles and the corner between them: the A stands in the middle."; "ASA" -> "Two corners and the pole that joins them: the S stands in the middle."; else -> "${rig.name(k[0])} faces a tight pole. It does not lie between them, so the A comes last." } }
    val (say, under) = when (beat.take(4)) { "NAME" -> (if (said == null) "S is a side, A is an angle. Read the tight parts in order round the frame." else why(sorts[named], said!!)) to ""
        "CALL" -> "How many different frames keep these three?" to ""; "GONE" -> "They know the three tight parts, and nothing else." to ""; "BACK" -> "Lay it on the cloth." to ""
        "LAID" -> told(rig, v.came!!, bet).let { if (met()) it else if (v.home) "It fits. We are hunting for one that does not." to "" else if (goal == 0) "Another frame, but this one was never stiff. Hunt for a stiff one." to "" else "This one was stiff. Hunt for three that still let it move." to "" }
        else -> if (full) "That is three already. Loosen one first." to "" else if (n == 3 && used) "You sent these three already. Loosen one, and tighten another." to "" else if (rig.pulls > 0) rig.felt() to "" else if (goal == 0) "Hunt: three clamps that hold it stiff, and still let another frame come back." to (if (v.misses + v.sends > 1) "Does the tight corner lie between the two tight poles?" else "") else "Now hunt three clamps that never make it stiff." to "" }
    Place(t, say, under, 172, pad = { when (beat.take(4)) {
        "NAME" -> if (said != nameOf(sorts[named])) Line { for (w in listOf("SSS", "SAS", "ASA", "SSA")) Card(w, size = 19) { said = w; if (w == nameOf(sorts[named])) sounds.good() else sounds.thud() } } else Go(t, if (named < 3) "Next" else "Keep this") { said = null; if (named < 3) { named++; rig.set(sorts[named]) } else stage.done(Keepsake("SSS, SAS, ASA and AAS always bring the same triangle back. SSA may bring back two.", "△ABC ≅ △PQR", "I hunted down ${rig.list(hunted!!)}: stiff, yet two frames fit.")) }
        "CALL" -> Line { for (c in Count.entries) Card(c.say) { bet = c.say; report(stage, rig, kit, c.say, 1 / 3.0); v.send() } }
        "GONE" -> Unit
        "BACK" -> Go(t, "Lay it on the cloth") { v.lay { if (met()) sounds.good() else sounds.thud() } }
        "LAID" -> Go(t, if (!met()) "Hunt on" else if (goal == 0) "Next hunt" else "Name them", !v.lay.busy) { if (!met()) v.again() else if (goal == 0) { hunted = rig.tight; goal = 1; v.again(); rig.set(emptySet()) } else { v.again(); named = 0; rig.set(sorts[0]) } }
        else -> { Clamps(rig) { full = false; if (it !in rig.tight && n == 3) full = true else { sounds.pop(); rig.clamp(it) } }
            Line { Card("Shake it") { rig.shake(rig.around()) }; Go(t, "Send it", n == 3 && !used) { stage.asked(); rig.rest(); v.leg = Leg.CALL } } } } }) { size ->
        BusScene(size, v, rememberPlot(size, rig.home, 5.6), beat, beat.startsWith("SET"), { if (met()) sounds.good() else sounds.thud() }, wall = !naming) } }
