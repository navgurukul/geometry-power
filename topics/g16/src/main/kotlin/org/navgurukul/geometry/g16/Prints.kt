package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.sin

// "Print it twice": a wooden block, a cotton cloth. The first two prints fix one move, and the phone does it over and over.

/** Where the block is and what lies on the cloth. The move from one print to the next is [step]. */
@Stable internal class Cloth(val first: Move) {
    var at by mutableStateOf(first.apply(P.O)); var turned by mutableDoubleStateOf(0.0); var reversed by mutableStateOf(false)
    /** 0: a bare cloth. */ var prints by mutableIntStateOf(0); var step by mutableStateOf<Move?>(null)
    /** The block as it is held: turned from the first print, and cut the other way round when [reversed]. */
    val block get() = (if (reversed) Move.flip(P.O, P(0, 1)) else Move.STAY) then Move.spin(P.O, first.turn + turned) then Move.slide(at)
    val would get() = first.undo() then block
    fun nth(k: Int): Move { var m = first; val s = step?.let { if (k < 0) it.undo() else it } ?: return m; repeat(abs(k)) { m = m then s }; return m }
    /** After how many prints the pattern comes back to its start, or null when it never does. */
    val closes get() = step?.let(::closing); val angle get() = step?.let { Math.rint(abs(it.turn)).toInt() } ?: 0
    /** The learner has moved the block since the first print. */ var touched by mutableStateOf(false)
    /** One print again. [aside]: the block waits beside it, so that the print can be seen before anything is moved. */
    fun fresh(rev: Boolean = reversed, aside: Boolean = false) { prints = 1; step = null; turned = 0.0; reversed = rev; touched = false; at = first.apply(P.O) + if (aside) P(2.0, -1.5) else P.O }
    fun turn(by: Int) { turned = short(turned + by); touched = true }
    fun move(to: P) { at = to; touched = true }
    companion object {
        fun closing(s: Move): Int? = when (s.way) { Move.Way.SPIN -> RoundAgain.turned(Math.rint(abs(s.turn)).toInt()); Move.Way.FLIP -> 2; else -> null }
        fun tell(s: Move) = when (s.way) { Move.Way.STAY -> "same spot"; Move.Way.SPIN -> "turn ${num(abs(s.turn))}°"; Move.Way.SLIDE -> "slide"; Move.Way.FLIP -> "flip"; else -> "flip and slide" } }
}
private enum class Make16 { FREE, EIGHT, STAR, MIRROR, TWO }
private const val NEAR = 4.2

@Composable
internal fun PrintTwice(stage: Stage) { val deep = stage.depth >= 2; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val jobs = if (deep) listOf(Make16.STAR, Make16.MIRROR, Make16.TWO) else listOf(Make16.FREE, Make16.EIGHT)
    val c = remember { stage.asked(); val fine = if (deep) 90.0 else 15.0; val lean = Math.rint(leaning(stage) / fine) * fine; Cloth(Move.spin(P.O, lean) then Move.slide(P(-1.0, 0.5))).also { if (deep) it.fresh(aside = true) } }
    var i by remember { mutableIntStateOf(0) }; val job = jobs[i]; var tries by remember { mutableIntStateOf(0) }; var fifth by remember { mutableStateOf<Boolean?>(null) }; var keep by remember { mutableStateOf("") }; val press = rememberRun(stage.still); val roll = rememberRun(stage.still); var shown by remember { mutableIntStateOf(0) }
    val moved = c.touched && !c.would.same(Move.STAY) && (!c.reversed || (c.at far c.first.apply(P.O)) > 0.9); val ran = c.step != null; val waits = job == Make16.MIRROR && ran && fifth == null; val busy = press.on || roll.on
    val n = c.closes; val total = n ?: 13; val turn = c.angle
    /** Read afresh each time it is asked, for it is also asked when a movement ends. */
    fun fine() = c.step != null && when (job) { Make16.EIGHT -> c.closes == 8; Make16.STAR -> c.closes == 8 && c.angle > 90; Make16.TWO -> c.closes == 2; else -> true }
    val good = fine()
    rememberFrames(on = roll.on) { val k = 2 + (((c.closes ?: 13) - 2) * roll.t).toInt(); if (k != shown) { shown = k; sounds.pop() } }
    fun goOn() { val good = fine(); val n = c.closes; val total = n ?: 13; val turn = c.angle; shown = 2; roll.go(0.5 + 0.17 * total) { shown = total; if (good) sounds.good() else sounds.thud()
        if (c.step!!.way == Move.Way.SPIN) keep = closing(turn, total) }
        if (job == Make16.EIGHT && tries == 0) stage.answered(Told("round-again", 0.25, "8"), n?.toString() ?: "never", good, look = clothLook(c), stage = 1); if (job == Make16.STAR && tries == 0) stage.answered(Told("round-again", 0.45, "8, star"), "${n ?: "never"}${if (turn > 90) ", star" else ""}", good, look = clothLook(c), stage = 2); tries++ }
    fun stamp() { press.go(0.32) { buzz(); sounds.thud(); if (c.prints == 0) { c.prints = 1; stage.asked() } else { c.step = c.would; c.prints = 2; shown = 2; if (job != Make16.MIRROR) goOn() } } }
    fun shift(by: P) { if (c.prints == 1 && !busy) { val q = c.at + by; c.move(P(q.x.coerceIn(-3.4, 3.4), q.y.coerceIn(-4.6, 4.6))) } }
    fun next() { if (i == jobs.size - 1) stage.done(if (deep) Keepsake("Two prints fix one move. A block cut the other way round makes footprints, or, straight across, only two prints.", "flip, flip = back again", keep) else Keepsake("Two prints fix one move. Do it again and again, and you get a border or a ring.", if (turn == 45) "360° ÷ 45° = 8" else "whole turns → the ring closes", keep)) else { i++; tries = 0; c.fresh(jobs[i] == Make16.MIRROR || jobs[i] == Make16.TWO, aside = deep); shown = 1; stage.asked() } }
    val task = when { c.prints == 0 -> "Press the block on the cloth."; press.on -> "Down goes the block."
        waits -> "The 'second' leaf is mirrored. Which way will the 'fifth' leaf curl?"
        roll.on -> "The phone makes the 'same' move again and again."
        ran -> when (job) { Make16.FREE -> if (n == null) "A 'slide', over and over: a border. Two prints fixed it all." else "Each print 'turns' $turn°. After $n prints the ring closes."
            Make16.EIGHT -> if (good) "A ring of '8'! Eight turns of $turn° make ${if (turn == 45) "one full turn" else "whole turns"}." else if (n == null) "Only a 'slide', so it never closes. Turn the block as well." else "That ring has $n: $n × $turn° = ${laps(turn, n)}. For 8, share 'one' full turn by 8."
            Make16.STAR -> if (good) "A star of 8! It goes 'three' times round before it closes." else if (n == null) "Only a 'slide', so it never closes. Turn the block as well." else if (n == 8) "That is 8, but each is beside the last. Turn 'more' than a quarter." else "That one closes after $n. Try other turns 'between' a quarter and a half."
            Make16.MIRROR -> (if (fifth == true) "Yes. " else "") + "Mirrored, back, mirrored, back: the '5th' is like the 1st."
            Make16.TWO -> if (good) "Straight across, the second flip lands on the 'first' print." else "Footprints: each flip also 'slides'. Go 'straight across'." }
        else -> when (job) { Make16.FREE -> if (moved) "Two prints fix one move. Press!" else "Now drag the block or 'turn' it. Then press again."; Make16.EIGHT -> "Make a 'ring' that closes with exactly 8 prints."; Make16.STAR -> "Make a 'star': 8 prints that close, each turned 'more' than a quarter."; Make16.MIRROR -> "This block is cut the 'other way round'. Move it, and press."; Make16.TWO -> "Now place it so that the pattern stops at only 'two' prints." } }
    Place(Hue.table, task, low = 124, pad = {
        if (c.prints == 0) Go(Hue.table, "Press", !busy) { stamp() }
        else if (waits) Line { for (same in listOf(false, true)) Chip(if (same) "Like the 1st" else "Mirrored", on = !busy) { fifth = same; stage.answered(Told("fewest-flips", 0.4, "like the 1st", mapOf(Bug.FLIPS to "mirrored")), if (same) "like the 1st" else "mirrored", same, guess = 0.5, look = clothLook(c), stage = 2); goOn() } }
        else if (ran) { val s = c.step!!; Tape(if (s.way == Move.Way.SPIN) closing(turn, total) else if (n == 2) "flip, flip = back" else "${Cloth.tell(s)}, and again"); if (!busy) Line { if (!good || job == Make16.FREE) Chip("Wash the cloth") { c.fresh(aside = deep); shown = 1; stage.asked() }; if (good) Go(Hue.table, if (i == jobs.size - 1) "Keep this" else "Next") { next() } } }
        else { Tape(Cloth.tell(c.would)); Line(5) { Key("Turn the block left", Icon.ANTI, !busy) { c.turn(15) }; Key("Turn the block right", Icon.CLOCK, !busy) { c.turn(-15) }; for ((k, v) in listOf(Icon.LEFT to P(-1, 0), Icon.UP to P(0, 1), Icon.DOWN to P(0, -1), Icon.RIGHT to P(1, 0))) Key("Block ${k.name.lowercase()}", k, !busy) { shift(v * 0.5) } }; Go(Hue.table, "Press", !busy && moved) { stamp() } }
    }) { size -> val set = rememberGeo(); val art = remember { Leaf() }; val goal = remember(c.step, size) { c.step?.let { fit(c, it, size) } ?: (P.O to NEAR) }; var cam by remember { mutableStateOf(goal) }; var from by remember { mutableStateOf(goal) }; val pan = remember { Run(stage.still) }
        LaunchedEffect(goal) { if (goal != cam) { from = cam; if (stage.still) cam = goal else pan.go(1.0) } }; rememberFrames(on = pan.on) { pan.step(it); cam = mix(from.first, goal.first, pan.ease) to mix(from.second, goal.second, pan.ease) }
        Cotton(); val plot = view(size, cam); var held by remember { mutableStateOf(P.O) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Cotton cloth. ${if (c.prints == 0) "Nothing printed yet." else if (!ran) "One leaf printed. The block is ${where(c)}." else if (n != null) "$n prints, and the pattern closes." else "A row of prints that never closes."}"; shows(Seen("$job ${c.prints}", plot::at, c)) }.fingerFor("$i ${c.prints}", onDown = { held = c.at; c.prints == 1 && !busy },
            onMove = { o, by -> held += plot.back(o) - plot.back(o - by); if (c.prints == 1 && !busy) c.move(P((Math.rint(held.x * 2) / 2).coerceIn(-3.5, 3.5), (Math.rint(held.y * 2) / 2).coerceIn(-4.5, 4.5))) })) {
            val most = if (roll.on) shown else if (ran && !waits) total else c.prints
            if (ran && n == null && !waits) for (k in 1..9) art.print(this, plot, c.nth(-k).frame(), if (roll.on) 0.30f else 1f)
            for (k in 0 until most) art.print(this, plot, c.nth(k).frame(), 1f)
            if (c.prints > 0) badge(set, "1", plot.at(c.first.apply(P.O)), Color.White, Hue.dark, 8.dp.toPx()); if (ran) badge(set, "2", plot.at(c.nth(1).apply(P.O)), Color.White, Hue.dark, 8.dp.toPx())
            if (n == null && (waits || job == Make16.MIRROR && ran && !busy)) for (k in 2..4) badge(set, if (waits && k == 4) "5?" else "${k + 1}", plot.at(c.nth(k).apply(P.O)), if (k == 4) Hue.gold else Color.White, Hue.dark, 9.dp.toPx())
            if (!ran || press.on) { val lift = if (press.on) 1f - press.ease else 1f; art.block(this, plot, c.block.frame(), lift) } } } }
private fun laps(d: Int, n: Int) = "${n * d / 360}".let { if (it == "1") "360°" else "$it × 360°" }
private fun closing(d: Int, n: Int) = "$n × $d° = ${laps(d, n)}"
private fun where(c: Cloth) = c.would.let { w -> if (w.same(Move.STAY)) "on the first print" else "moved ${num(abs((c.at - c.first.apply(P.O)).x))} across and ${num(abs((c.at - c.first.apply(P.O)).y))} up or down${if (abs(c.turned) > 1) ", turned ${num(abs(c.turned))}° ${if (c.turned > 0) "left" else "right"}" else ""}" }
private fun clothLook(c: Cloth) = Look.of(listOf(P(0, -1), P(0, 1), P(0.6, 0.8)).map { c.first.apply(it) })
private fun mix(a: P, b: P, k: Float) = a + (b - a) * k.toDouble()
private fun view(size: Size, cam: Pair<P, Double>) = Plot(Rect(0f, 0f, size.width, size.height), Span(cam.first - P(cam.second, cam.second), cam.first + P(cam.second, cam.second)))
/** Where to look from, so that the whole pattern is seen, or a good piece of an endless one. */
private fun fit(c: Cloth, s: Move, size: Size): Pair<P, Double> { val n = Cloth.closing(s); val ps = (if (n != null) 0 until n else -2..3).map { c.nth(it).apply(P.O) }; val lo = P(ps.minOf { it.x }, ps.minOf { it.y }); val hi = P(ps.maxOf { it.x }, ps.maxOf { it.y }); val wide = size.width / minOf(size.width, size.height); val tall = size.height / minOf(size.width, size.height)
    return (lo + hi) / 2.0 to maxOf(((hi.x - lo.x) / 2 + 1.5) / wide, ((hi.y - lo.y) / 2 + 1.5) / tall, 3.0).coerceAtMost(15.0) }

/** The cotton cloth, drawn once on a layer of its own. */
@Composable internal fun Cotton() = Spacer(Modifier.fillMaxSize().graphicsLayer().drawBehind { cloth() })
private fun DrawScope.cloth() { drawRect(Color(0xFFF9EFD8)); val g = 7.dp.toPx(); var x = 0f; while (x < size.width) { drawLine(Color(0x14A07840), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()); x += g }; var y = 0f; while (y < size.height) { drawLine(Color(0x14A07840), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += g }
    for (e in listOf(0f, size.height)) { val s = if (e == 0f) 1 else -1; drawLine(Color(0xFFB3261E), Offset(0f, e + s * 7.dp.toPx()), Offset(size.width, e + s * 7.dp.toPx()), 3.dp.toPx()); var k = 4.dp.toPx(); while (k < size.width) { drawLine(Color(0xFFE8D6B0), Offset(k, e), Offset(k, e + s * 4.dp.toPx()), 1.5.dp.toPx()); k += 6.dp.toPx() } } }
/** A mango leaf with a curl, which looks different in a mirror; and the block it is cut on. */
internal class Leaf { private val m = Matrix(); private val body = Path().apply { moveTo(-0.10f, -0.95f); cubicTo(-0.95f, -0.75f, -0.85f, 0.35f, -0.20f, 0.62f); cubicTo(0.20f, 0.80f, 0.62f, 0.62f, 0.55f, 0.28f); cubicTo(0.50f, 0.08f, 0.22f, 0.10f, 0.24f, 0.30f); cubicTo(0.05f, 0.05f, 0.62f, -0.15f, 0.55f, -0.45f); cubicTo(0.48f, -0.80f, 0.15f, -1.0f, -0.10f, -0.95f); close() }
    private val vein = Path().apply { moveTo(-0.06f, -0.72f); cubicTo(-0.50f, -0.45f, -0.45f, 0.18f, -0.12f, 0.38f); moveTo(-0.36f, -0.35f); lineTo(0.02f, -0.42f); moveTo(-0.38f, -0.10f); lineTo(0.05f, -0.16f); moveTo(-0.32f, 0.14f); lineTo(0.0f, 0.10f) }
    private val dots = listOf(Offset(0.30f, -0.52f), Offset(0.34f, -0.30f), Offset(0.14f, -0.70f)); private val ink = Color(0xFF243C8F); private val red = Color(0xFFB3261E); private val thin = Stroke(0.07f, cap = StrokeCap.Round)
    fun print(d: DrawScope, plot: Plot, f: Frame, alpha: Float, s: Double = 1.0) = with(d) { placed(plot, f, s, m) { drawPath(body, ink.copy(alpha = alpha)); drawPath(vein, Color(0xFFF9EFD8), style = thin); for (o in dots) drawCircle(Color(0xFFF9EFD8), 0.075f, o); drawCircle(red.copy(alpha = alpha), 0.13f, Offset(0.70f, 0.72f)); drawCircle(red.copy(alpha = alpha), 0.08f, Offset(0.86f, 0.44f)) } }
    fun block(d: DrawScope, plot: Plot, f: Frame, lift: Float) = with(d) { val up = plot.px(0.16 * lift); val g = Frame(plot.back(plot.at(f.o) - Offset(0f, up)), f.x, f.y); val r = CornerRadius(0.16f, 0.16f); placed(plot, f, 1.0 + 0.03 * lift, m) { drawRoundRect(Color.Black.copy(alpha = 0.26f), Offset(-1.12f, -1.12f), Size(2.24f, 2.24f), r) }
        placed(plot, g, 1.0 + 0.03 * lift, m) { drawRoundRect(Color(0xFF8A5526), Offset(-1.10f, -1.10f), Size(2.20f, 2.20f), r); drawRoundRect(Color(0xFFC98B4C), Offset(-1.02f, -1.02f), Size(2.04f, 2.04f), r); for (k in -3..3) drawLine(Color(0x30703F14), Offset(-1f, k * 0.28f), Offset(1f, k * 0.28f + 0.07f * sin(k * 2f)), 0.03f); drawPath(body, Color(0xFF6E3D12)); drawPath(vein, Color(0xFFC98B4C), style = thin); for (o in dots) drawCircle(Color(0xFFC98B4C), 0.075f, o); drawCircle(Color(0xFF6E3D12), 0.13f, Offset(0.70f, 0.72f)); drawCircle(Color(0xFF6E3D12), 0.08f, Offset(0.86f, 0.44f)); drawCircle(Color(0xFFE2B072), 0.10f, Offset(-0.82f, 0.82f)) } }
}
