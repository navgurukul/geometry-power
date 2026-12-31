package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

// Hang it level. One hook, one rope that runs through a brass clip to both ends of a sign bar. What one side gains the other loses, and the finger does one thing: it makes two sides the same.

/** The rope and the bar. The three points make a stiff triangle, so the only free movement is a swing about the hook. */
internal class Rig(val bar: Double, val even: Double, start: Double, val reach: Double = 50.0) {
    var ab by mutableDoubleStateOf(start); private set
    val ac get() = 2 * even - ab
    val hung by derivedStateOf { Hung(ab, 2 * even - ab, bar) }
    val level get() = ab == even
    var swing by mutableFloatStateOf(0f); private set
    /** Counts what sets it swinging, so a scene at rest wakes up. */
    var stirs by mutableIntStateOf(0); private set
    private var speed = 0f; private var raw = start; private var still = false
    fun calm(still: Boolean) { this.still = still }
    private fun set(to: Double): Boolean { if (to == ab) return false; val was = hung.slant; ab = to; stirs++; if (!still) swing = (swing + (hung.slant - was).toFloat()).coerceIn(-24f, 24f); return true }
    fun grab() { raw = ab }
    /** Rope pulled to the left side by [by] cm. Close to a match it clicks in. */
    fun pull(by: Double): Boolean { raw = (raw + by).coerceIn(even - reach, even + reach); return set(if (abs(raw - even) <= 4) even else round(raw)) }
    /** For those who tap: five at a time, and never past the match without stopping there. */
    fun step(by: Int): Boolean { val to = (ab + by).coerceIn(even - reach, even + reach); return set(if ((ab - even) * (to - even) < 0) even else to).also { raw = ab } }
    fun jump(to: Double) { set(to); raw = to }
    /** Lets it swing: the pull of the earth brings the middle back under the hook. */
    fun tick(dt: Float) { if (swing == 0f && speed == 0f) return; speed += (-46f * sin(swing * 0.01745f) * 57.3f - 2.6f * speed) * dt; swing += speed * dt; if (abs(swing) < 0.04f && abs(speed) < 0.3f) { swing = 0f; speed = 0f } }
    fun kick(by: Float) { stirs++; if (!still) speed += by }
    fun ps(at: Float = swing): List<P> = if (at == 0f) hung.ps else hung.ps.map { spin(it, P.O, at.toDouble()) }
    companion object { /** Ropes and the corners they make on a bar of 200. */ val EVENS = listOf(156.0, 166.0, 174.0) }
}

/** A plot whose plane has its zero at [o] on a [w] × [h] screen, [scale] pixels to a step. */
internal fun plotAt(o: Offset, scale: Float, w: Float, h: Float) = Plot(Rect(0f, 0f, w, h), Span(P(-o.x / scale, (o.y - h) / scale), P((w - o.x) / scale, o.y / scale)))

internal enum class Ends { NONE, WEDGES, NUMBERS }
/** What a hanging bar shows. */
internal class Show(val lengths: Boolean = true, val unit: String = " cm", val ends: Ends = Ends.NUMBERS, val top: Boolean = false, val wares: Wares? = null, val letters: Boolean = true)

/** The hanging bar, to pull. [marks]: 0 to 1, the ticks and matching corners landing. [behind] and [over] draw below and above the bar, and give back words to place. [spots] are for taps. */
@Composable
internal fun BoxWithConstraintsScope.HangView(stage: Stage, rig: Rig, show: Show, marks: () -> Float = { 0f }, sleeves: () -> Float = { 0f }, locked: Boolean = false, says: String = "", onPull: () -> Unit = {}, onTap: (Offset, List<Offset>) -> Unit = { _, _ -> },
    behind: DrawScope.(Plot, List<P>) -> Unit = { _, _ -> }, over: DrawScope.(Plot, List<P>) -> List<Tag> = { _, _ -> emptyList() }, spots: @Composable (Plot, List<P>) -> Unit = { _, _ -> }) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val deep = remember(rig) { listOf(Hung(rig.even + rig.reach, rig.even - rig.reach, rig.bar), Hung(rig.even, rig.even, rig.bar)).maxOf { x -> -x.ps.minOf { it.y } } }
    val scale = min((w - 88 * d) / rig.bar.toFloat(), (h - 106 * d) / deep.toFloat()); val hook = 44 * d + 0.34f * (h - 106 * d - scale * deep.toFloat()).coerceAtLeast(0f); val rest = remember(w, h, scale) { plotAt(Offset(w / 2, hook), scale, w, h) }
    val names = rememberNames(); val awake = rememberAwake(); rig.calm(stage.still); LaunchedEffect(rig.stirs) { awake.stir() }; rememberFrames(!stage.still, awake) { rig.tick(it) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val held = remember { intArrayOf(0) }; val h1 = rig.hung; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; var hint by remember { mutableStateOf(false) }; var pulls by remember { mutableIntStateOf(0) }
    // A hand that waits, or drags without getting anywhere, is shown which rope to pull.
    LaunchedEffect(pulls, locked, rig.level) { hint = false; if (!locked && !rig.level && pulls == 0) { kotlinx.coroutines.delay(5000); hint = true } }
    val told = says.ifEmpty { "A bar on two ropes from one hook. " + (if (sleeves() < 0.5f) "The left rope is ${rig.ab.toInt()}, the right one ${rig.ac.toInt()}. " else "Sleeves hide the ropes. ") + (if (show.ends == Ends.NUMBERS) "The corners at the bar are ${h1.deg[1]} and ${h1.deg[2]} degrees. " else "") + if (rig.level) "The bar is level." else if (h1.slant > 0) "The right end is lower." else "The left end is lower." }
    Canvas(Modifier.fillMaxSize().testTag("rig").wakes(awake).semantics { contentDescription = told }.finger(
        onDown = { p -> val o = rig.ps().map(rest::at); held[0] = if (gapTo(p, o[0], o[1]) <= gapTo(p, o[0], o[2])) 1 else 2; rig.grab(); trail.clear(); true },
        onMove = { p, by -> if (!locked) { trail += Triple(System.nanoTime() / 1_000_000, p.x / d, p.y / d); val o = rig.ps(0f).map(rest::at); val along = (o[held[0]] - o[0]).unit(); val was = rig.level; val more = (by.x * along.x + by.y * along.y) / scale; if (rig.pull(if (held[0] == 1) more.toDouble() else -more.toDouble())) { if (rig.level != was) { buzz(); if (rig.level) sounds.good() } else if (rig.ab.toInt() % 5 == 0) sounds.note(240 + 1.2 * (150 - abs(rig.ab - rig.even)), 40, 0.05f); onPull() } } },
        onUp = { p, tapped -> if (tapped) onTap(p, rig.ps(0f).map(rest::at)) else if (!locked) { pulls++; if (!rig.level && stage.hand(trail, (w / d).toDouble()).most.let { it == Drag.STUCK || it == Drag.STILL }) hint = true } })) { val u = d; val plot = plotAt(Offset(w / 2, hook), scale, w, h); val ps = rig.ps(); val (a, b, c) = ps; val o = ps.map(plot::at); val k = marks(); val same = rig.level && k > 0.45f; val hide = sleeves(); val hung = rig.hung
        beam(o[0], u, plot)
        if (show.ends != Ends.NONE) { corner(plot, a, b, c, if (same) Hue.same else Hue.left, if (same) 2 else 1, size = 34.dp); corner(plot, a, c, b, if (same) Hue.same else Hue.right, if (same) 2 else 1, size = 34.dp) }
        if (show.top) corner(plot, b, a, c, Hue.odd, 1, size = 32.dp)
        behind(plot, ps); rope(o[1], o[0], u); rope(o[2], o[0], u); if (hide > 0) { sleeve(o[1], o[0], hide, u); sleeve(o[2], o[0], hide, u) }
        signBar(o[1], o[2], u, lit = if (rig.level) k * (1 - k) * 3 else 0f); show.wares?.let { wares(it, o[1], o[2], u, -rig.swing / 40f) }; clip(o[0], u); if (hint && !rig.level && !locked) up(o[if (rig.ab > rig.ac) 1 else 2], o[0], rig.ab > rig.ac, u); for (i in 1..2) plot.block(a, ps[i], 4 * u); plot.block(b, c, 9 * u); plot.ink.dot(o[0], 11 * u); if (hide > 0.05f) for (i in 1..2) plot.ink.line(mix(o[0], o[i], 0.16f), mix(o[0], o[i], SLEEVE), 10 * u)
        if (rig.level && k > 0) { val t = 0.5 * ease(k * 2.2f); ticks(plot, a, b, 1, Hue.mark, t); ticks(plot, a, c, 1, Hue.mark, t) }
        val more = over(plot, ps); val tags = ArrayList<Tag>(); if (show.letters) { tags += name("A", a, Hue.ink); tags += name("B", b, if (same) Hue.same else Hue.left); tags += name("C", c, if (same) Hue.same else Hue.right) }
        if (show.lengths && hide < 0.5f) { tags += onSide("${rig.ab.toInt()}${show.unit}", a, b, away = c, key = "ab"); tags += onSide("${rig.ac.toInt()}${show.unit}", a, c, away = b, key = "ac") }
        if (show.ends == Ends.NUMBERS) { tags += inCorner("${hung.deg[1]}°", a, b, c, color = if (same) Hue.same else Hue.left, size = 18f, key = "db"); tags += inCorner("${hung.deg[2]}°", a, c, b, color = if (same) Hue.same else Hue.right, size = 18f, key = "dc") }; if (show.top) tags += inCorner("${hung.deg[0]}°", b, a, c, color = Hue.odd, size = 18f, key = "da")
        names(plot, names, tags + more, paper = Hue.peach) }
    spots(rest, h1.ps) }

/** An arrow beside the longer rope: up through the clip. */
private fun DrawScope.up(end: Offset, hook: Offset, left: Boolean, u: Float) { val v = (hook - end).unit(); val n = Offset(v.y, -v.x) * (if (left) 1f else -1f) * (16 * u); val a = mix(end, hook, 0.42f) - n; val b = mix(end, hook, 0.74f) - n; for ((c, w) in listOf(Color.White to 9f, Hue.mark to 4.6f)) { drawLine(c, a, b, w * u, StrokeCap.Round); val s = Offset(-v.y, v.x) * (7 * u); drawLine(c, b, b - v * (10 * u) + s, w * u, StrokeCap.Round); drawLine(c, b, b - v * (10 * u) - s, w * u, StrokeCap.Round) } }

/** How far down the rope a sleeve reaches: the narrow corner at the bar still has room for its number. */
private const val SLEEVE = 0.62f
/** A cloth sleeve over the upper part of a rope: it hides how long the rope is. At [on] below 1 it slips down towards the bar. */
internal fun DrawScope.sleeve(end: Offset, hook: Offset, on: Float, u: Float) { val d = end - hook; val a = hook + d * (0.16f + 0.7f * (1 - on)); val b = hook + d * (SLEEVE + (0.96f - SLEEVE) * (1 - on)); if (on < 0.05f) return; drawLine(Color(0xFF5E4B8B).copy(alpha = on), a, b, 19 * u, StrokeCap.Butt); drawLine(Color(0xFF8E79C4).copy(alpha = on), a, b, 19 * u, StrokeCap.Butt, dash(8 * u, 10 * u)); drawCircle(Color(0xFF45366B).copy(alpha = on), 9.5f * u, a, style = Stroke(2 * u)) }

/** Taps instead of pulling: the rope goes through the clip, five at a time. Left is what is left on the screen, so from [behind] the ropes change over. */
@Composable internal fun RopeKeys(rig: Rig, extra: @Composable () -> Unit = {}, behind: Boolean = false, onPull: () -> Unit = {}) { val sounds = LocalSounds.current; fun go(by: Int) { if (rig.step(by)) { if (rig.level) sounds.good() else sounds.note(300.0, 50, 0.08f); onPull() } }
    Tickets { Ticket("◀ 5", says = "5 more for the left rope") { go(if (behind) -5 else 5) }; Ticket("5 ▶", says = "5 more for the right rope") { go(if (behind) 5 else -5) }; extra() } }

internal enum class Beat { BET, MATCH, BACK, WHICH, FAN, ALL, DOWN }
/** Each depth begins with its own question: make the ropes match, make the hidden ropes match by their corners, or tell three strings apart by eye. */
internal fun beats(depth: Int, novice: Double) = when { depth <= 1 -> listOf(Beat.BET, Beat.MATCH, Beat.DOWN); depth == 2 -> listOf(Beat.BACK, if (novice >= 0.5) Beat.MATCH else Beat.FAN, Beat.DOWN); else -> listOf(Beat.WHICH, Beat.FAN, Beat.BACK, Beat.ALL, Beat.DOWN) }

@Composable
internal fun HangWay(stage: Stage) { val plan = remember { beats(stage.depth, stage.novice) }; var i by remember { mutableIntStateOf(0) }; val even = remember { Rig.EVENS.random(stage.rng) }; val rig = remember { Rig(200.0, even, even + listOf(40.0, 30.0, -30.0, -40.0).random(stage.rng)) }; val wares = remember { Wares.of(stage.scene(*Life.entries.toTypedArray()).life) }
    val fan = remember { Rig(200.0, 174.0, (if (Beat.WHICH in plan) listOf(224.0, 124.0) else listOf(194.0, 154.0)).random(stage.rng)) }
    // Whoever has just made the ropes match finds them apart again, or there would be nothing to do.
    val next = { if (rig.level) rig.jump(even + listOf(35.0, -35.0).random(stage.rng)); i++; Unit }
    when (plan[i.coerceAtMost(plan.lastIndex)]) { Beat.BET -> BetBeat(stage, rig, wares, next); Beat.MATCH -> MatchBeat(stage, rig, wares, next); Beat.BACK -> BackBeat(stage, rig, i == 0, next); Beat.WHICH -> WhichBeat(stage, fan, next); Beat.FAN -> FanBeat(stage, fan, next = next); Beat.ALL -> AllBeat(stage, next)
        Beat.DOWN -> { val q = remember { Make.one(Fam.MATCH, stage.rng).let { var x = it as MatchPair; while (x.arcs) x = Make.one(Fam.MATCH, stage.rng) as MatchPair; x } }
            AskView(stage, q, ask = "On the bench, two sides marked. Tap the two 'corners' that match.", after = "Two sides the same: the name is 'isosceles'.") { stage.done(Keep.bar(even.toInt(), Hung(even, even, 200.0).deg[1])) } } } }

/** A bet: where will a weighted string from the hook cross the bar? */
@Composable
private fun BetBeat(stage: Stage, rig: Rig, wares: Wares, next: () -> Unit) { val d = LocalDensity.current.density; var bet by remember { mutableStateOf<Double?>(null) }; val run = rememberRun(bet != null, stage.still || bet == null, 850); val down by remember { derivedStateOf { bet != null && run.value >= 0.7f } }; val hit by remember { derivedStateOf { bet != null && run.value >= 1f } }; val sounds = LocalSounds.current; val right = bet?.let { abs(it - 100) <= 12 } == true
    fun lay(at: Double) { if (bet != null) return; bet = at.coerceIn(4.0, 196.0); sounds.note(420.0, 90, 0.15f); rig.kick(if (at < 100) 26f else -26f) }
    LaunchedEffect(hit) { if (hit) sounds.thud() }
    Fair(if (bet == null) "A weighted string drops from the hook. Where will it 'cross' the bar?" else if (!down) "Down it goes…" else if (right) "The 'middle', as you said. It always settles under the hook." else "The 'middle', the white dot. It always settles under the hook.",
        pad = { if (bet == null) Cue("Tap the bar to lay a peg") else Go("Now put it right", down, next) }) {
        HangView(stage, rig, Show(lengths = false, ends = Ends.NONE, wares = wares), locked = true, says = "A sign bar hangs from one hook on two ropes. One end is lower. A white dot marks its middle.", onTap = { p, o -> if (gapTo(p, o[1], o[2]) < 40 * d) { val v = o[2] - o[1]; val l = v.getDistanceSquared(); lay(200.0 * (((p - o[1]).x * v.x + (p - o[1]).y * v.y) / l)) } },
            over = { plot, ps -> bet?.let { at -> val p = plot.at(ps[1] + (ps[2] - ps[1]) * (at / 200)); drawCircle(Color.White, 9.5f * density, p); drawCircle(Hue.mark, 7 * density, p); val fall = run.value; if (fall > 0) { val from = plot.at(ps[0]); val end = from + Offset(0f, (plot.at(rig.hung.m).y - from.y + 26 * density) * fall * fall); plumb(from, end, density); clip(from, density) } }; emptyList() },
            spots = { plot, ps -> for ((t, n) in listOf(0.2 to "On the bar, near B", 0.5 to "On the bar, at the white dot", 0.8 to "On the bar, near C")) QuietSpot(n, plot.at(ps[1] + (ps[2] - ps[1]) * t), 44.dp, enabled = bet == null) { lay(200 * t) } }) } }

/** Pull the rope until the ropes match; then find what else came right by itself. */
@Composable
private fun MatchBeat(stage: Stage, rig: Rig, wares: Wares, next: () -> Unit) { val d = LocalDensity.current.density; val run = rememberRun(rig.level, stage.still || !rig.level, 1100); var found by remember { mutableStateOf(emptySet<String>()) }; var last by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val shallow = stage.depth <= 1; val n = rig.even.toInt(); val g = rig.hung.deg
    fun tap(what: String) { if (!rig.level) return; last = what; found = found + what; sounds.note(when (what) { "ends" -> 660.0; "level" -> 590.0; "middle" -> 520.0; else -> 330.0 }, 160, 0.2f) }
    val say = when { !rig.level && "ends" !in found -> "Now put the sign 'right': pull a rope through the brass clip."; !rig.level -> "The ropes part, and so do the two corners. Bring them back."; last == "" -> "Both ropes are '$n cm'. Tap what else 'matches' now."
        last == "ends" -> if (shallow) "The two 'end' corners match. They face the two matching ropes." else "B and C match: '${g[1]}°' and '${g[2]}°'. You only touched the ropes!"; last == "level" -> "The bar is 'level' too. And its two ends?"; last == "middle" -> "The string is 'square-on', at the middle. And the bar's two ends?"; else -> "This is the 'odd' corner, between the two ropes. Which two match?" }
    Fair(say, pad = { if ("ends" in found) Line(if (shallow) "same ropes, same corners" else "AB = AC,  so  ∠B = ∠C", shown = rig.level); RopeKeys(rig, { Go("Go on", "ends" in found, next) }) }) {
        HangView(stage, rig, Show(ends = if (shallow) Ends.WEDGES else Ends.NUMBERS, wares = wares), marks = { if (rig.level) run.value else 0f }, onTap = { p, o -> val r = 42 * d; val (a, b, c) = o; if (near(p, b, r * 1.25f) || near(p, c, r * 1.25f)) tap("ends") else if (near(p, a, r)) tap("odd") else if (near(p, (b + c) / 2f, r * 0.8f)) tap("middle") else if (gapTo(p, b, c) < r * 0.7f) tap("level") else if (gapTo(p, a, (b + c) / 2f) < r * 0.5f) tap("middle") },
            over = { plot, ps -> val m = (ps[1] + ps[2]) / 2.0; val from = plot.at(ps[0]); val end = Offset(from.x, plot.at(rig.hung.m).y + 26 * density); plumb(from, end, density, Hue.soft, w = 1.8f); clip(from, density); if (rig.level && "middle" in found) corner(plot, ps[1], m, ps[0], Hue.mid)
                if (rig.level && "level" in found) { val y = plot.at(ps[1]).y; plot.ink.line(Offset(0f, y), Offset(size.width, y), 3 * density); drawLine(Hue.left, Offset(0f, y), Offset(size.width, y), 1.6f * density, pathEffect = dash(7 * density, 6 * density)) }; plot.ink.line(from, end, 5 * density); emptyList() },
            spots = { plot, ps -> if (rig.level) { QuietSpot("The corner at B", plot.at(ps[1]) + Offset(20 * d, -18 * d), 52.dp) { tap("ends") }; QuietSpot("The corner at C", plot.at(ps[2]) + Offset(-20 * d, -18 * d), 52.dp) { tap("ends") }; QuietSpot("The corner at the hook", plot.at(ps[0]) + Offset(0f, 24 * d), 48.dp) { tap("odd") }; QuietSpot("The string on the bar", plot.at((ps[1] + ps[2]) / 2.0), 44.dp) { tap("middle") }; QuietSpot("The bar", plot.at(ps[1] + (ps[2] - ps[1]) * 0.28), 44.dp) { tap("level") } } }) } }

/** Backwards. Sleeves hide the ropes: match the corners, then look. */
@Composable
private fun BackBeat(stage: Stage, rig: Rig, first: Boolean, next: () -> Unit) { var off by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; val slip by rememberRun(off, stage.still || !off, 700); val run = rememberRun(off && slip >= 1f, stage.still || !off, 900); val n = rig.even.toInt(); val g = rig.hung.deg; val sounds = LocalSounds.current
    val ready = moved && rig.level
    Fair(if (off) "'$n' and '$n': matching 'corners' bring matching 'sides'." else if (ready) "Both corners are ${g[1]}°. What will the ropes be, under the sleeves?" else if (first) "Sleeves hide the ropes. Pull until the two 'corners' at the bar match." else "Now the ropes are hidden. Pull until the two 'corners' match.", pad = { if (off) { Line("∠B = ∠C,  so  AB = AC"); Go("Go on", onClick = next) } else RopeKeys(rig, { Go("Sleeves off", ready) { off = true; sounds.pop() } }) { moved = true } }) {
        HangView(stage, rig, Show(), marks = { if (off) run.value else 0f }, sleeves = { if (off) 1 - slip else 1f }, locked = off, onPull = { moved = true }) } }

/** Three strings that look alike. Which keeps which rule? Nothing is measured until one is picked, and then what is measured says whether it fits. */
@Composable
private fun WhichBeat(stage: Stage, rig: Rig, next: () -> Unit) { val d = LocalDensity.current.density; val h = rig.hung; val sounds = LocalSounds.current; val strings = remember { fanned(h) }; var asked by remember { mutableIntStateOf(2) }; var pick by remember { mutableStateOf<Int?>(null) }; var known by remember { mutableStateOf(emptySet<Int>()) }; val right = pick != null && strings[pick!!].first == asked
    fun choose(i: Int) { if (right) return; pick = i; if (strings[i].first == asked) { known = known + asked; sounds.good() } else sounds.note(300.0, 90, 0.12f) }
    val (one, two) = pick?.let { partsAt(h, strings[it].second) } ?: (0 to 0); val n = (pick ?: 0) + 1; val halves = asked == 2
    Fair(if (halves) (if (pick == null) "Three strings leave the hook. Which one 'halves' the corner at A?" else if (right) "$one° and $two°: string $n 'halves' it. It lies between the other two." else "String $n cuts it into $one° and $two°. Which one 'halves' the corner?")
        else if (pick == null) "Now, which string meets the bar 'square-on'?" else if (right) "90°: string $n is 'square-on'. The one left goes to the 'middle'." else "String $n meets the bar at ${barAt(h, strings[pick!!].second)}°. Which one is 'square-on'?",
        pad = { Tickets { for (i in 0..2) Ticket("${i + 1}", pick == i, says = "String ${i + 1}") { choose(i) }; Go(if (halves) "Next" else "Go on", right) { if (halves) { asked = 1; pick = null } else next() } } }) {
        HangView(stage, rig, Show(lengths = false, ends = Ends.NONE), locked = true, says = "A crooked bar on two ropes. Three strings run from the hook to the bar, numbered 1 to 3 from the left.", onTap = { p, o -> val i = (0..2).minBy { gapTo(p, o[0], mix(o[1], o[2], (strings[it].second / rig.bar).toFloat())) }; if (gapTo(p, o[0], mix(o[1], o[2], (strings[i].second / rig.bar).toFloat())) < 40 * d) choose(i) },
            over = { plot, ps -> val u = density; val tags = ArrayList<Tag>(); fun at(x: Double) = ps[1] + (ps[2] - ps[1]) * (x / rig.bar)
                pick?.let { i -> val e = at(strings[i].second); val hue = if (right) Hue.half else Hue.odd
                    if (halves) { corner(plot, ps[1], ps[0], e, hue, size = 40.dp, square = false); corner(plot, e, ps[0], ps[2], if (right) hue else Hue.left, size = 40.dp, square = false); tags += inCorner("$one°", ps[1], ps[0], e, color = Hue.ink, size = 17f, key = "one"); tags += inCorner("$two°", e, ps[0], ps[2], color = Hue.ink, size = 17f, key = "two") }
                    else { val sharp = if (angle(ps[0], e, ps[1]) <= 90) ps[1] else ps[2]; corner(plot, ps[0], e, sharp, if (right) Hue.square else hue, size = 24.dp); if (!right) tags += inCorner("${barAt(h, strings[i].second)}°", ps[0], e, sharp, color = Hue.ink, size = 17f, key = "bar") } }
                for ((i, s) in strings.withIndex()) { val e = plot.at(at(s.second)); val f = plot.at(ps[0]); if (s.first in known) stringOf(s.first, f, e, u) else { drawLine(Color.White.copy(alpha = 0.8f), f, e, 4.6f * u, StrokeCap.Round); drawLine(Hue.soft, f, e, (if (pick == i) 3.4f else 2.2f) * u, StrokeCap.Round) }; drawCircle(Color.White, 5 * u, e); drawCircle(Hue.ink, 3.6f * u, e); plot.ink.line(f, e, 2 * u); tags += near("${i + 1}", at(s.second), toward = 270.0, color = Hue.ink, size = 18f, key = "n$i") }
                clip(plot.at(ps[0]), u); tags }) } }

/** Three strings from the hook. Only equal ropes close the fan into one line, which then has three names. */
@Composable
internal fun FanBeat(stage: Stage, rig: Rig, unit: String = " cm", goal: String? = null, closed: Boolean = false, onChange: (Rig) -> Unit = {}, pad: (@Composable () -> Unit)? = null, next: () -> Unit) { var done by remember { mutableStateOf(false) }; val run = rememberRun(rig.level, stage.still || !rig.level, 1300); LaunchedEffect(rig.ab) { onChange(rig); if (rig.level && !closed) done = true }; val h = rig.hung; val shut = rig.level
    val say = goal ?: if (shut) "One line with three names. Only 'matching' ropes close the fan." else if (done) "Open again: three lines, three places on the bar." else "Three strings, three rules. Pull the ropes until all three are 'one'."
    fun far(x: Double) = if (abs(x - round(x)) < 0.05) "${round(x).toInt()}" else "${round(x * 10) / 10}"
    Fair(say, pad = { Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(6.dp)) { for ((i, n) in listOf(Triple("to the middle", "median", h.mid), Triple("square-on", "height", h.square), Triple("halves A", "fold line", h.halving)).withIndex()) Column(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFFDF6), RoundedCornerShape(12.dp)).padding(vertical = 7.dp, horizontal = 2.dp).clearAndSetSemantics { contentDescription = "The string ${n.first}${if (shut) ", called ${n.second}," else ""} lands ${far(n.third)}$unit from B" }, verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.width(44.dp).height(7.dp)) { stringOf(i, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), density) }; T(if (shut) n.second else n.first, sans(15.sp, STRINGS[i], FontWeight.Bold, TextAlign.Center)); T("${far(n.third)}$unit from B", display(14.sp).copy(textAlign = TextAlign.Center)) } }
        if (pad != null) pad() else RopeKeys(rig, { Go("Go on", done, next) }) }) {
        HangView(stage, rig, Show(ends = Ends.NONE, unit = unit), marks = { if (rig.level) run.value else 0f }, over = { plot, ps -> val u = density; val hh = rig.hung; fun at(x: Double) = ps[1] + (ps[2] - ps[1]) * (x / rig.bar)
            if (!rig.level) { corner(plot, ps[1], at(hh.square), ps[0], Hue.square, size = 13.dp); val halfDeg = 26.dp; corner(plot, ps[1], ps[0], at(hh.halving), Hue.half, size = halfDeg, fill = false, square = false); corner(plot, at(hh.halving), ps[0], ps[2], Hue.half, size = halfDeg, fill = false, square = false) } else corner(plot, ps[1], at(hh.mid), ps[0], Hue.square, size = 13.dp)
            for ((i, x) in listOf(hh.halving, hh.square, hh.mid).withIndex()) { val j = listOf(2, 1, 0)[i]; val e = plot.at(at(x)); val f = plot.at(ps[0]); stringOf(j, f, e, u); drawCircle(Color.White, 5 * u, e); drawCircle(STRINGS[j], 3.6f * u, e); plot.ink.line(f, e, 2 * u) }
            if (rig.level && run.value > 0.35f && run.value < 1f) { val t = part(run.value, 0.35f, 1f); val m = at(hh.mid); val b = ps[1]; val fold = m + (b - m) * (1 - 2.0 * t); drawPath(pathOf(listOf(plot.at(ps[0]), plot.at(m), plot.at(fold))), Hue.half.copy(alpha = 0.26f)) }
            clip(plot.at(ps[0]), u); emptyList() }) } }
internal val STRINGS = listOf(Hue.mid, Hue.square, Hue.half)
/** The three strings differ in more than colour: plain, dashed, dotted. */
internal fun DrawScope.stringOf(i: Int, a: Offset, b: Offset, u: Float) { drawLine(Color.White.copy(alpha = 0.8f), a, b, 4.6f * u, StrokeCap.Round); drawLine(STRINGS[i], a, b, 2.8f * u, StrokeCap.Round, when (i) { 0 -> null; 1 -> dash(9 * u, 5 * u); else -> dash(0.5f * u, 5.5f * u) }) }

/** Three bars of one length. Hang the frame by any corner: it is level every time. */
@Composable
private fun AllBeat(stage: Stage, next: () -> Unit) { var turns by remember { mutableIntStateOf(0) }; val run by rememberRun(turns, stage.still || turns == 0, 1100); val names = rememberNames(); val sounds = LocalSounds.current; val top = "ACB"[turns % 3]
    Fair(if (turns == 0) "Three bars, each 200 cm. Hang it by another corner: still 'level'?" else "Level again: with three equal sides, 'any' corner can be on top.", if (turns == 0) "" else "The name is 'equilateral'.", room = true, pad = { Tickets { Ticket("Hang it by ${"ACB"[(turns + 1) % 3]}") { turns++; sounds.pop() }; Go("Go on", turns > 0, next) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = min((w - 90 * d) / 200f, (h - 116 * d) / 174f)
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A frame of three equal bars hangs by corner $top. Each corner is 60 degrees." }) { val u = density; val hook = Offset(w / 2, 44 * u + 0.4f * (h - 116 * u - 174 * s).coerceAtLeast(0f)); val plot = plotAt(hook, s, w, h); val base = iso(60.0).let { t -> t.map { it - t[0] } }; val mid = P(0.0, base[1].y * 2 / 3); val t = if (turns == 0) 0.0 else ease(run).toDouble(); val by = 120.0 * (turns - 1 + t).coerceAtLeast(0.0); val lift = 14.0 * sin(t * Math.PI)
            val ps = base.map { spin(it, mid, by) - P(0.0, lift) }; beam(hook, u, plot); for (i in 0..2) corner(plot, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], Hue.same, 1, size = 34.dp)
            for (i in 0..2) { signBar(plot.at(ps[i]), plot.at(ps[(i + 1) % 3]), u, dot = false, w = 11f); plot.block(ps[i], ps[(i + 1) % 3], 7 * u) }; for (i in 0..2) ticks(plot, ps[i], ps[(i + 1) % 3], 1, Color.White); clip(hook, u)
            names(plot, names, (0..2).map { name("ABC"[it].toString(), ps[it]) } + (0..2).map { inCorner("60°", ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3], color = Hue.same, key = "all$it") }, paper = Hue.peach) } } }
