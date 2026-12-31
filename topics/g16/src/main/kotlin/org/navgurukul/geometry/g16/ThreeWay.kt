package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.hypot

// "Is there always a way?": two same kerchiefs anywhere on the floor, and ribbons that bring one home corner by corner.

/** One kerchief, its home, and the ribbons laid so far. [live] is the ribbon in the learner's hand: a point and a direction in degrees. */
@Stable internal class Drop(val from: List<P>, to: List<P>) { var to by mutableStateOf(to); val laid = mutableStateListOf<Pair<P, P>>(); var live by mutableStateOf<Pair<P, Double>?>(null); var fade by mutableFloatStateOf(1f)
    fun now(): List<P> = laid.fold(from) { t, (a, u) -> Move.flip(a, a + u).apply(t) }
    fun held(): List<P> = live?.let { (a, d) -> Move.flip(a, a + P.polar(1.0, d)).apply(now()) } ?: now()
    /** Which corners lie on their own places. */ fun home(t: List<P> = held()) = t.indices.filter { (t[it] far to[it]) < 1e-6 }
    fun keep() { live?.let { (a, d) -> laid += a to P.polar(1.0, d) }; live = null }
    /** The direction of the ribbon through [p] that carries [x] on to [y]; both are equally far from [p]. */
    companion object { fun between(p: P, x: P, y: P): Double { val m = (x + y) / 2.0; return if ((m far p) > 1e-6) (m - p).dir else (y - x).left.dir } } }
private enum class Way16 { HALF, SWING, WHERE, SWING2, SIDE, HOME, DROP, COUNT, LAY, TOLD, FOUR, ORDER, END }
private val BIG = "ABC"

@Composable
internal fun AlwaysThree(stage: Stage) { val deep = stage.depth >= 4; val sounds = LocalSounds.current; val rng = stage.rng
    fun drop(way: Move.Way): Drop { val q = Make.flips(rng, way, 1.0); stage.asked(); return Drop(q.shape, q.to) }
    var d by remember { mutableStateOf(if (deep) Make.shape(rng).let { s -> val k = 3.9 / (s.maxOf { a -> s.maxOf { a far it } }); val m = s.mid(); val q = s.map { (it - m) * k }; Drop(q.map { it + P(-2.9, -3.6) }, q.map { it + P(2.7, 3.2) }) } else drop(Move.Way.GLIDE)) }
    var beat by remember { mutableStateOf(if (deep) Way16.DROP else Way16.HALF) }; var share by remember { mutableDoubleStateOf(if (rng.nextBoolean()) 0.24 else 0.76) }; var skew by remember { mutableDoubleStateOf(listOf(-34.0, 34.0).random(rng)) }; var note by remember { mutableStateOf("") }; var ok by remember { mutableStateOf(true) }; var said by remember { mutableIntStateOf(0) }; val picks = remember { mutableStateListOf<Int>() }; val mixed = remember { listOf(listOf(2, 0, 3, 1), listOf(1, 3, 0, 2), listOf(2, 3, 1, 0), listOf(3, 0, 1, 2)).random(rng) }; var ordered by remember { mutableStateOf(false) }
    val run = rememberRun(stage.still); rememberFrames(on = run.on) { d.fade = run.ease }; var turned by remember { mutableDoubleStateOf(0.0) }
    fun first() { val a = d.from[0]; val b = d.to[0]; d.live = a + (b - a) * share to (b - a).left.dir + skew }
    remember { if (!deep) first(); 0 }
    val need = remember(d.to, beat == Way16.DROP) { Three.lay(d.from, d.to).size }
    fun half(by: Double, drop: Boolean) { share = (share + by).coerceIn(0.08, 0.92); if (drop && abs(share - 0.5) < 0.045) { share = 0.5; sounds.pop(); beat = Way16.SWING }; first() }
    fun swing(by: Double, drop: Boolean) { if (beat == Way16.SWING) { skew = short(2 * (skew + by)) / 2; if (drop && abs(skew) < 3.6) { skew = 0.0; first(); d.keep(); sounds.good(); beat = Way16.WHERE; stage.asked() } else first() }
        else { val (a, g) = d.live ?: return; val want = Drop.between(d.to[0], d.now()[1], d.to[1]); val off = short(2 * (g + by - want)) / 2; if (drop && abs(off) < 3.6) { d.live = a to want; d.keep(); sounds.good(); beat = if (d.home(d.now()).size == 3) Way16.HOME else Way16.SIDE; stage.asked() } else d.live = a to g + by } }
    fun where(i: Int) { val right = i == 0; if (note.isEmpty()) stage.answered(Told("name-it", 0.55, "through A′"), "through ${BIG[i]}′", right, guess = 0.33, look = look16(d), stage = 3); if (right) { note = ""; val g = Drop.between(d.to[0], d.now()[1], d.to[1]); d.live = d.to[0] to g + if (rng.nextBoolean()) 48.0 else -48.0; sounds.pop(); beat = Way16.SWING2 } else { sounds.thud(); note = if (i == 1) "B′ would stay put, so B could never land there. Which corner must 'stay'?" else "Then A could leave home. A stays only if the ribbon runs 'through' it." } }
    fun side(i: Int) { if (note.isEmpty()) stage.answered(Told("name-it", 0.55, "along ${SIDES[0]}"), "along ${SIDES[i]}", i == 0, guess = 0.33, look = look16(d), stage = 3); if (i == 0) { note = ""; d.live = d.to[0] to (d.to[1] - d.to[0]).dir; d.keep(); d.fade = 0f; run.go(1.0) { d.fade = 1f; sounds.good() }; beat = Way16.HOME } else { sounds.thud(); note = "That would move ${if (i == 1) "A" else "B"} away from home. A and B must both 'stay'." } }
    fun lay() { val all = Three.lay(d.from, d.to); val k = d.laid.size; if (k < all.size) { d.laid += all[k].let { (a, b) -> a to b - a }; d.fade = 0f; run.go(0.9) { d.fade = 1f; if (d.laid.size == all.size) { sounds.good(); beat = Way16.TOLD } else { sounds.pop(); if (!deep) lay() } } } }
    val task = when (beat) {
        Way16.HALF -> "Pull the ribbon 'halfway' between A and A′."
        Way16.SWING -> "Now swing it, until A's copy lands on 'A′'."
        Way16.WHERE -> note.ifEmpty { "A is home and must stay. Which corner must ribbon 2 run 'through'?" }
        Way16.SWING2 -> "On a ribbon, nothing moves, so A stays. Swing it until 'B' is home."
        Way16.SIDE -> note.ifEmpty { "Now C is 'turned over'. Along which side must ribbon 3 lie?" }
        Way16.HOME -> "All home, with '${d.laid.size}' ribbons. C had only two places to be."
        Way16.DROP -> "Drop the blue outline anywhere: slide it, turn it, flip it."
        Way16.COUNT -> "${if (deep) "Your" else "A new"} drop. How many ribbons will the kerchief need, at least?"
        Way16.LAY -> if (deep) when (d.laid.size) { 0 -> "Lay them, one by one."; 1 -> "A is home. The next one runs through 'A′'."; else -> "A and B are home. The next one lies along 'A′B′'." } else "Corner by corner."
        Way16.TOLD -> "It took '${d.laid.size}'. ${if (d.laid.size == 2) "The same side is up, so an 'even' number." else "The other side is up, so an 'odd' number."}"
        Way16.FOUR -> note.ifEmpty { "Could some drop, anywhere, need 'four' ribbons?" }
        Way16.ORDER -> note.ifEmpty { "Why are three always enough? Tap the reasons 'in order'." }
        Way16.END -> "Three are 'always' enough, for any two same shapes." }
    Place(Hue.dawn, task, low = 100, pad = {
        when (beat) {
            Way16.HALF -> Line { val r = d.to[0] - d.from[0] ; val across = abs(r.x) > abs(r.y); TwoKeys("Ribbon back" to if (across) (if (r.x > 0) Icon.LEFT else Icon.RIGHT) else if (r.y > 0) Icon.DOWN else Icon.UP, "Ribbon on" to if (across) (if (r.x > 0) Icon.RIGHT else Icon.LEFT) else if (r.y > 0) Icon.UP else Icon.DOWN) { half(0.04 * it, true) } }
            Way16.SWING, Way16.SWING2 -> Line { Key("Swing left", Icon.ANTI) { swing(5.0, true) }; Key("Swing right", Icon.CLOCK) { swing(-5.0, true) } }
            Way16.WHERE -> Line { for (i in 0..2) Chip("${BIG[i]}′", size = 20, says = "Through ${BIG[i]}′") { where(i) } }
            Way16.SIDE -> Line { for (i in 0..2) Chip(SIDES[i], size = 20, says = "Along ${SIDES[i]}") { side(i) } }
            Way16.HOME -> Go(Hue.dawn, "Next", !run.on) { d = drop(listOf(Move.Way.SPIN, Move.Way.SLIDE, Move.Way.FLIP).random(rng)); said = 0; beat = Way16.COUNT }
            Way16.DROP -> Line { Key("Turn left", Icon.ANTI) { turned += 15; d.to = d.to.about(15.0) }; Key("Turn right", Icon.CLOCK) { turned -= 15; d.to = d.to.about(-15.0) }; Key("Flip it", Icon.FLIP) { turned += 1; val c = d.to.mid(); d.to = Move.flip(c, c + P(0, 1)).apply(d.to) }; Go(Hue.dawn, "Drop it", turned != 0.0) { stage.asked(); beat = Way16.COUNT } }
            Way16.COUNT -> Line { for (n in 1..4) Chip("$n", size = 21, says = "$n ribbon${if (n == 1) "" else "s"}") { said = n; val m = Told("fewest-flips", 0.6, "$need", if (need == 1) emptyMap() else mapOf(Bug.FLIPS to "1")); stage.answered(m, "$n", n == need, look = look16(d), stage = 3); beat = Way16.LAY; if (!deep) lay() } }
            Way16.LAY -> if (deep) Go(Hue.dawn, "Lay ribbon ${minOf(d.laid.size + 1, need)}", !run.on) { lay() }
            Way16.TOLD -> Go(Hue.dawn, "Next") { stage.asked(); note = ""; beat = Way16.FOUR }
            Way16.FOUR -> if (note.isEmpty()) Line { for (yes in listOf(true, false)) Chip(if (yes) "Yes, some drop" else "No, never") { ok = !yes; stage.answered(Told("fewest-flips", 0.6, "never"), if (yes) "yes" else "never", ok, guess = 0.5, look = look16(d), stage = 3); if (ok) sounds.good() else sounds.thud(); note = (if (ok) "Never. " else "No drop can. ") + "With A and B home, C has only 'two' places to be." } } else Go(Hue.dawn, if (deep) "Why?" else "Keep this") { note = ""; if (deep) { stage.asked(); beat = Way16.ORDER } else stage.done(KEEP) }
            Way16.ORDER -> { for (i in mixed) { val at = picks.indexOf(i) + 1; Chip((if (at > 0) "$at.  " else "") + REASONS[i], Modifier.fillMaxWidth(), picked = at > 0, size = 16) { note = ""; if (at > 0) picks.remove(i) else { picks += i; if (picks.size == REASONS.size) { val right = picks.toList() == REASONS.indices.toList(); if (!ordered) stage.answered(Told("fewest-flips", 0.7, "1 2 3 4"), picks.joinToString(" ") { "${it + 1}" }, right, look = look16(d), stage = 4); ordered = true; if (right) { sounds.good(); beat = Way16.END } else { sounds.thud(); val bad = picks.indices.first { picks[it] != it }; while (picks.size > bad) picks.removeAt(bad); note = if (bad == 0) "Nothing is home yet. Which corner comes home 'first'?" else "Good up to $bad. What do we know 'then'?" } } } } } }
            Way16.END -> Go(Hue.dawn, "Keep this") { stage.done(KEEP) } }
    }) { size -> val plot = remember(size) { middle(size, 6.6) }; val c = d.to.mid()
        Kerchiefs(d, plot, beat.name, drag = when (beat) { Way16.HALF -> { p, q, drop -> val u = d.to[0] - d.from[0]; half(((p - q) dot u) / (u dot u), drop) }; Way16.SWING, Way16.SWING2 -> { p, q, drop -> d.live?.first?.let { a -> swing(if ((p far a) < 0.4 || (q far a) < 0.4) 0.0 else short((p - a).dir - (q - a).dir), drop) } }
            Way16.DROP -> { p, q, _ -> val v = p - q; val t = d.to.map { it + v }; if (t.all { abs(it.x) < 6.2 && abs(it.y) < 6.2 }) { d.to = t; turned += v.len } }; else -> null })
        if (beat == Way16.WHERE) for (i in 0..2) Spot("The corner ${BIG[i]}′", plot.at(d.to[i])) { where(i) }
        if (beat == Way16.SIDE) for (i in 0..2) Spot("The side ${SIDES[i]}", plot.at((d.to[i] + d.to[(i + 1) % 3]) / 2.0), Dp(48f)) { side(i) } } }
private val SIDES = listOf("A′B′", "B′C′", "C′A′")
private val REASONS = listOf("Ribbon 1, halfway from A to A′: A is home.", "Ribbon 2 runs through A′, so A stays. It brings B home.", "C is as far from A′ and B′ as C′ is: only two places fit.", "In the wrong place? Ribbon 3 along A′B′ brings C home.")
private val KEEP = Keepsake("Same shape, same size, anywhere: at most three flips bring one on to the other.", "A, then B, then C", "Even number: same way up. Odd number: turned over.")
private fun List<P>.mid() = fold(P.O) { a, b -> a + b } / size.toDouble()
private fun List<P>.about(d: Double): List<P> { val c = mid(); return Move.spin(c, d).apply(this) }
private fun look16(d: Drop) = Look.of(d.to, others = 1)

/** Both kerchiefs, the ribbons, and the copy the newest ribbon makes. [drag] hears each finger movement, and whether the finger has let go. */
@Composable internal fun BoxScope.Kerchiefs(d: Drop, plot: Plot, step: String, drag: ((P, P, Boolean) -> Unit)? = null, letters: String = BIG) { val set = rememberGeo(); val art = remember { Kerchief() }; val size = Size(plot.rect.width, plot.rect.height)
    Ground(Turf.DAWN, 6.6, flowers = false)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Floor with a kerchief ${letters.toList().joinToString(" ")} and the outline of its home. ${d.laid.size} ribbon${if (d.laid.size == 1) "" else "s"} laid. Home: ${d.home().joinToString { "${letters[it]}" }.ifEmpty { "no corner yet" }}."; shows(Seen(step, plot::at, d)) }.fingerFor(step, onDown = { drag != null }, onMove = { o, by -> drag?.invoke(plot.back(o), plot.back(o - by), false) }, onUp = { o, _ -> drag?.invoke(plot.back(o), plot.back(o), true) })) {
        val gone = d.laid.dropLast(if (d.fade < 1f) 1 else 0); d.laid.forEachIndexed { i, (a, u) -> ribbon(plot, a, u, i, alpha = if (i == d.laid.size - 1) 0.35f + 0.65f * d.fade else 0.75f, wide = 7f); // Its number sits at the end that is clear of the corners and their letters.
            val ends = listOf(u, -u).map { it to plot.gripAt(a, it, size, 26.dp.toPx()) }; fun clear(p: P): Double { return (d.to + d.from).minOf { it far p } }; val (v, p) = if (clear(ends[0].second) > 1.7) ends[0] else ends.maxBy { clear(it.second) }; grip(set, plot, p, v, i) }
        d.live?.let { (a, g) -> val u = P.polar(1.0, g); ribbon(plot, a, u, d.laid.size, bright = true, wide = 7f); grip(set, plot, plot.gripAt(a, u, size, 26.dp.toPx()), u, d.laid.size, loose = true) }
        art.outline(this, plot, d.to); var t = d.from; art.cloth(this, plot, t, over = false, alpha = if (d.laid.isEmpty() && d.live == null) 1f else 0.35f)
        gone.forEachIndexed { i, (a, u) -> t = Move.flip(a, a + u).apply(t); if (i == gone.size - 1 && d.fade >= 1f) art.cloth(this, plot, t, over = i % 2 == 0, alpha = if (d.live == null) 0.92f else 0.5f) }
        if (d.fade < 1f) { val (a, u) = d.laid.last(); val m = Move.flip(a, a + u); val s = t; art.cloth(this, plot, s.map { m.part(it, d.fade.toDouble()) }, over = (d.laid.size - 1 + (if (d.fade > 0.5f) 1 else 0)) % 2 == 1, alpha = 0.92f) }
        d.live?.let { art.cloth(this, plot, d.held(), over = d.laid.size % 2 == 0, alpha = 0.85f) }
        val now = if (d.fade < 1f) t else d.held(); val home = d.home(now); art.names(this, plot, set, d.to, letters.map { "$it′" }, Color(0xFF2448B0), Color.White, home); if (d.laid.isNotEmpty() || d.live != null) art.names(this, plot, set, d.from, letters.map { "$it" }, Color(0x66E07B1A), Hue.dark, emptyList()); art.names(this, plot, set, now, letters.map { "$it" }, Color(0xFFFFB45E), Hue.dark, emptyList(), skip = home) } }
internal class Kerchief { private val p = Path(); private val hem = Stroke(3f, join = StrokeJoin.Round)
    private fun path(plot: Plot, t: List<P>) = p.apply { reset(); t.forEachIndexed { i, q -> val o = plot.at(q); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    /** Its face is orange with dots, its back pale with stripes. */
    fun cloth(d: DrawScope, plot: Plot, t: List<P>, over: Boolean, alpha: Float) = with(d) { path(plot, t); val c = plot.at(t.mid()); drawPath(p, (if (over) Color(0xFFFFE1B8) else Color(0xFFF58A1F)).copy(alpha = alpha)); clipPath(p) { val r = plot.px(4.0); val g = plot.px(0.62); val a = plot.at(t[0]); val b = plot.at(t[1]); val u = (b - a).let { it / hypot(it.x, it.y).coerceAtLeast(0.1f) }; val v = Offset(-u.y, u.x); val ink = (if (over) Color(0xFFE59A45) else Color(0xFFFFE9C9)).copy(alpha = alpha); for (i in -7..7) if (over) drawLine(ink, c + v * (i * g) - u * r, c + v * (i * g) + u * r, 2.dp.toPx()) else for (j in -7..7) drawCircle(ink, 2.4.dp.toPx(), c + v * (i * g) + u * (j * g)) }; drawPath(p, Color(0xFF9A4B00).copy(alpha = alpha), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)) }
    fun outline(d: DrawScope, plot: Plot, t: List<P>) = with(d) { path(plot, t); drawPath(p, Color(0xFF2448B0).copy(alpha = 0.10f)); drawPath(p, Color(0xFF2448B0), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx())))) }
    /** Letters just outside each corner; those at home get a green ring. */
    fun names(d: DrawScope, plot: Plot, set: GeoSetter, t: List<P>, text: List<String>, bg: Color, fg: Color, home: List<Int>, skip: List<Int> = emptyList()) = with(d) { val c = plot.at(t.mid()); t.forEachIndexed { i, q -> if (i !in skip) { val o = plot.at(q); val u = (o - c).let { it / it.getDistance().coerceAtLeast(0.1f) }; if (i in home) { drawCircle(Color.White, 8.dp.toPx(), o); drawCircle(Hue.good, 6.dp.toPx(), o) } else drawCircle(if (bg.alpha < 1f) bg else Hue.dark, 3.dp.toPx(), o); badge(set, text[i], (o + u * 17.dp.toPx()).let { Offset(it.x.coerceIn(12.dp.toPx(), size.width - 12.dp.toPx()), it.y.coerceIn(12.dp.toPx(), size.height - 12.dp.toPx())) }, bg, fg, 10.dp.toPx(), if (i in home) Hue.good else Color(0x33000000)) } } } }
