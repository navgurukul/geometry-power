package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietSpot

import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import kotlin.math.abs
import kotlin.math.roundToInt

/** One wrong rule, met by doing the very thing it says cannot happen. Then one new question in which that rule and the truth part ways. */
@Composable internal fun Mend(stage: Stage, bug: String) { var asked by remember { mutableStateOf(false) }; val go = { asked = true }
    if (bug == Bug.TILT) { TurnPhone(stage, short = true); return }
    if (asked) { val (fams, keep) = FRESH.getValue(bug); val p = remember { Makes.reveals(bug, stage.rng, fams) }; Question(stage, p, "Keep this") { stage.done(keep) }; return }
    when (bug) { Bug.EXCLUDE -> NothingBroken(stage, go); Bug.LEAN -> Straighten(stage, go); Bug.LONG -> SawDoor(stage, go); Bug.REVERSE -> OtherWay(stage, go); Bug.EVEN -> PageCorner(stage, go); Bug.STICKS -> OffMiddle(false, go); else -> OffMiddle(true, go) } }
private val FRESH = mapOf(
    Bug.EXCLUDE to (listOf(0, 1) to Keepsake("A shape may have many names at once. A name is false only when you can point to a promise it breaks.", "", "A rhombus has both pairs of sides parallel, so it is a parallelogram too.")),
    Bug.LEAN to (listOf(0, 1) to Keepsake("A parallelogram promises parallel sides. It never promises to lean, so every rectangle is one.", "AB ∥ DC and AD ∥ BC", "Straighten a leaning one to 90°: its sides are parallel all the way.")),
    Bug.LONG to (listOf(0, 1) to Keepsake("A rectangle promises four square corners, and nothing about its sides. So every square is a rectangle.", "", "Saw a 6 by 4 door down to 4 by 4: the corners stay square.")),
    Bug.REVERSE to (listOf(1) to Keepsake("'Every A is a B' does not turn round. To see that it fails, find one B that is no A.", "", "Every rectangle is a parallelogram, but a leaning parallelogram is no rectangle.")),
    Bug.EVEN to (listOf(0, 1) to Keepsake("Four equal sides make a rhombus. For a square you need the square corners too.", "", "Lay the corner of a page in it. If it does not fit, it is no square.")),
    Bug.STICKS to (listOf(2) to Keepsake("Equal diagonals make a rectangle only when they also cut each other in half.", "AC = BD, and AM = MC, BM = MD", "Sticks cut into 10 and 20, and into 10 and 20, are equally long, but their thread is a trapezium.")),
    Bug.CROSS to (listOf(2) to Keepsake("Square-on diagonals make a rhombus only when they also cut each other in half.", "AC ⟂ BD, and AM = MC, BM = MD", "Sticks cut into 4 and 4, and into 2 and 7, cross square-on, but their thread is a kite.")))

/** A number that a finger moves, or that glides to a place and ends exactly there. */
internal class Glide(start: Double, private val still: Boolean, private val scope: CoroutineScope) { var x by mutableDoubleStateOf(start); private var job: Job? = null
    fun stop() { job?.cancel(); job = null }
    fun go(to: Double, ms: Int = 380, then: () -> Unit = {}) { stop(); if (still) { x = to; then(); return }; val from = x; job = scope.launch { Animatable(0f).animateTo(1f, tween(ms, easing = FastOutSlowInEasing)) { x = from + (to - from) * value }; x = to; then() } } }
@Composable internal fun rememberGlide(start: Double): Glide { val still = LocalStill.current; val scope = rememberCoroutineScope(); return remember { Glide(start, still, scope) } }
private fun DrawScope.fitted(half: Double): Plot { val s = minOf(size.width, size.height); return Plot(Rect((size.width - s) / 2, (size.height - s) / 2, (size.width + s) / 2, (size.height + s) / 2), Span(P(-half, -half), P(half, half))) }
/** A strip of wood between two screws. */
private fun DrawScope.strip(a: Offset, b: Offset, top: Color, wide: Float) { drawLine(Color.Black.copy(alpha = 0.13f), a + Offset(1f, 8f), b + Offset(1f, 8f), wide, StrokeCap.Round); drawLine(Color(0xFF7A4A1E), a, b, wide, StrokeCap.Round); drawLine(top, a, b, wide * 0.84f, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.28f), a, b, wide * 0.14f, StrokeCap.Round) }
private fun DrawScope.screw(o: Offset) { drawCircle(Color(0xFF4E5A66), 6.dp.toPx(), o); drawCircle(Color(0xFFDDE4EA), 4.6.dp.toPx(), o); drawLine(Color(0xFF4E5A66), o - Offset(3.dp.toPx(), 2.dp.toPx()), o + Offset(3.dp.toPx(), 2.dp.toPx()), 1.5.dp.toPx()) }

// ---- names-exclude: point to the broken promise ----

/** A ruler slides from one side of a rhombus to the other, for both pairs. It lies flat each time, so no promise is broken. */
@Composable private fun NothingBroken(stage: Stage, next: () -> Unit) { val deg = remember { listOf(58.0, 64.0, 70.0).random(stage.rng) }; val turn = remember { listOf(12.0, 24.0, -16.0, 40.0).random(stage.rng) }; val q = remember { evenSided(deg).map { spin(it, P.O, turn) }.let { sized(it, 2.0) } }; var pair by remember { mutableIntStateOf(0) }; val at = rememberGlide(0.0); val buzz = rememberBuzz(); val sound = LocalSounds.current; val c = remember { P(q.sumOf { it.x } / 4, q.sumOf { it.y } / 4) }
    fun land() { if (pair >= 2) return; buzz(); sound.note(if (pair == 0) 523.3 else 659.3, 220, 0.24f); pair++; if (pair < 2) at.x = 0.0 }
    val task = when (pair) { 0 -> "Are both pairs of sides 'parallel'? Slide the ruler across to look."; 1 -> "It lies on the other side too: 'parallel'. Now the other pair."; else -> "No promise is broken: this 'rhombus' is a 'parallelogram' too." }
    Benchtop(task, if (pair < 2) "A 'parallelogram' promises that." else "Both pairs of sides are parallel.", pad = { if (pair < 2) Side { Key("Slide it across", "slide the ruler across the shape") { val was = pair; at.go(1.0, 700) { if (pair == was) land() } } } else MainButton("One more", next, color = Wood.main) }) {
        BoxWithConstraints(Modifier.sheet()) { val s = minOf(constraints.maxWidth, constraints.maxHeight).toFloat(); val unit = s / 2.7f; val k = minOf(pair, 1); val a = q[k]; val b = q[k + 1]; val along = (b - a).unit; val inward = along.left.let { if ((c - a) dot it > 0) it else it * -1.0 }; val wide = (q[(k + 2) % 4] - a) dot inward
            Canvas(Modifier.fillMaxSize().testTag("ruler").semantics { contentDescription = if (pair < 2) "A ruler on one side of a rhombus" else "A rhombus with both pairs of sides parallel" }.fingerFor(pair, onDown = { pair < 2 }, onMove = { _, by -> at.stop(); val d = P(by.x / unit, -by.y / unit) dot inward; at.x = (at.x + d / wide).coerceIn(0.0, 1.0); if (at.x > 0.985) land() }, onUp = { _, tapped -> if (!tapped && pair < 2 && at.x > 0.9) { val was = pair; at.go(1.0, 120) { if (pair == was) land() } } })) { paper(); clipRect { val plot = Plot(Rect(center.x - s / 2, center.y - s / 2, center.x + s / 2, center.y + s / 2), Span(c - P(1.35, 1.35), c + P(1.35, 1.35))); val o = q.map(plot::at); panel(o, plot.at(c), 1f); drawPath(outline(o), Wood.thread, style = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round)); for (i in 0 until pair) for (j in listOf(i, i + 2)) arrows(plot, q[j], q[(j + 1) % 4], i + 1, Wood.thread)
                if (pair < 2) { val m = (a + b) / 2.0 + inward * (wide * at.x); val l = along * 1.45; val w = inward * -0.34; val r = listOf(m - l, m + l, m + l + w, m - l + w).map(plot::at); drawPath(outline(r.map { it + Offset(2f, 8f) }), Color.Black.copy(alpha = 0.14f)); drawPath(outline(r), Color(0xFFBFE3F5).copy(alpha = 0.82f)); drawPath(outline(r), Color(0xFF2C6A8C), style = Stroke(1.6.dp.toPx())); for (i in -14..14) { val p = m + along * (i * 0.1); drawLine(Color(0xFF2C6A8C), plot.at(p), plot.at(p + inward * (if (i % 5 == 0) -0.12 else -0.07)), 1.4.dp.toPx()) }; drawLine(Wood.red, r[0], r[1], 2.6.dp.toPx()) } } } }
        Streamers(if (pair < 2) setOf(Kind.RHOMBUS) else setOf(Kind.RHOMBUS, Kind.PARALLELOGRAM), Modifier.fillMaxWidth(), listOf(Kind.PARALLELOGRAM, Kind.RHOMBUS), glow = if (pair < 2) emptySet() else setOf(Kind.PARALLELOGRAM)) } }

// ---- must-lean: straighten a leaning one ----

private const val LEAF = 2.6
/** Four strips and four screws. Push the top until it stands, and watch the arrows: they never leave. */
@Composable private fun Straighten(stage: Stage, next: () -> Unit) { val a = rememberGlide(remember { listOf(58.0, 62.0, 66.0).random(stage.rng) }); var up by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val buzz = rememberBuzz(); val sound = LocalSounds.current; val set = rememberGeo(); val whole = a.x.roundToInt()
    fun rest() { if (a.x == 90.0 && !up) { up = true; sound.good(); stage.asked() } }
    fun put(d: Double) { val was = a.x; val n = d.coerceIn(56.0, 100.0).let { if (abs(it - 90) < 1.6) 90.0 else it }; a.x = n; if (n == 90.0 && was != 90.0) buzz() }
    val task = if (said.isNotEmpty()) "${if (said == "never") "They never did." else "Look at the arrows: they never did."} So a 'rectangle' is a 'parallelogram' too." else if (up) "It stands. When did its sides stop being 'parallel'?" else "This one is a 'parallelogram'. Push its top until it stands 'straight up'."
    Bay(task, if (said.isNotEmpty()) "It has four square corners as well." else "", ground = Color(0xFFDCEBC9), ink = Color(0xFF22301A), glow = Color(0xFF9C2A1A), pad = { if (said.isNotEmpty()) MainButton("One more", next, color = Color(0xFF9C2A1A)) else if (up) { val p = Told(Fam.NAMES, 0.25, "never", mapOf(Bug.LEAN to "at 90°")); fun say(x: String) { said = x; if (x == "never") sound.good(); stage.answered(p, x, guess = 0.5, stage = 2) }; Side { Pick("At 90°") { say("at 90°") }; Pick("They never did") { say("never") } } } else Side { Key("10° up", "straighten it by 10 degrees") { a.go(if (a.x >= 80) 90.0 else a.x + 10, 420, ::rest) }; Key("1° up", "straighten it by 1 degree") { a.go(if (a.x >= 89) 90.0 else (whole + 1).toDouble(), 160, ::rest) } } }) {
        BoxWithConstraints(Modifier.tall(215, 1.2f)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val base = P(-1.0, 0.0); val u = minOf(w / 4.2f, h / 3.1f); val foot = Offset(w / 2 - 0.5f * u, h - u * 0.3f)
            val q = listOf(base, P(1.0, 0.0), P(1.0, 0.0) + P.polar(LEAF, a.x), base + P.polar(LEAF, a.x)); val plot = Plot(Rect(foot.x - 2 * u, foot.y - 4 * u, foot.x + 2 * u, foot.y), Span(P(-2, 0), P(2, 4)))
            Canvas(Modifier.fillMaxSize().testTag("frame").semantics { contentDescription = "Four strips of wood, its corner is $whole degrees" }.finger(onDown = { o -> !up && o.y < foot.y - u * 0.5f }, onMove = { _, by -> a.stop(); val d = P.polar(1.0, a.x + 90); put(a.x + Math.toDegrees((P(by.x / u, -by.y / u) dot d) / LEAF)) }, onUp = { _, _ -> if (a.x != 90.0) a.x = a.x.roundToInt().toDouble(); rest() })) {
                val o = q.map(plot::at); drawLine(Color(0xFF7FA05A), Offset(0f, foot.y + 11.dp.toPx()), Offset(w, foot.y + 11.dp.toPx()), 3.dp.toPx(), StrokeCap.Round); val t = 15.dp.toPx(); strip(o[0], o[1], Color(0xFFD79A52), t); strip(o[3], o[2], Color(0xFFD79A52), t); strip(o[0], o[3], Color(0xFFEDC07A), t); strip(o[1], o[2], Color(0xFFEDC07A), t); o.forEach { screw(it) }
                for ((n, i) in listOf(0 to 1, 3 to 2).map { it.first to it.second }) arrows(plot, q[n], q[i], 1, Color(0xFF1C2F6B)); for ((n, i) in listOf(0 to 3, 1 to 2)) arrows(plot, q[n], q[i], 2, Color(0xFF1C2F6B))
                corner(plot, q[1], q[0], q[3], Color(0xFF9C2A1A), size = 30.dp, fill = true, square = a.x == 90.0)
                if (a.x == 90.0) for (i in 1..3) corner(plot, q[(i + 3) % 4], q[i], q[(i + 1) % 4], Color(0xFF9C2A1A), size = 20.dp, fill = false)
                val half = Math.toRadians(a.x / 2); geo(set, "$whole°", o[0] + Offset(kotlin.math.cos(half).toFloat(), -kotlin.math.sin(half).toFloat()) * (58.dp.toPx() * (1 + (fontScale - 1) * 0.5f)), sans(21.sp, Color(0xFF9C2A1A), FontWeight.Bold))
                if (!up) { val g = (o[2] + o[3]) / 2f; drawCircle(Color.White, 15.dp.toPx(), g); drawCircle(Color(0xFF9C2A1A), 12.dp.toPx(), g); drawLine(Color.White, g - Offset(5.dp.toPx(), 0f), g + Offset(5.dp.toPx(), 0f), 2.6.dp.toPx(), StrokeCap.Round); drawPath(outline(listOf(g + Offset(-3.dp.toPx(), -4.dp.toPx()), g + Offset(-7.dp.toPx(), 0f), g + Offset(-3.dp.toPx(), 4.dp.toPx())), false), Color.White, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)) } } }
        if (up && said.isEmpty()) Streamers(setOf(Kind.RECTANGLE), Modifier.fillMaxWidth(), listOf(Kind.RECTANGLE), note = "One name is covered") else Streamers(if (a.x == 90.0) setOf(Kind.PARALLELOGRAM, Kind.RECTANGLE) else setOf(Kind.PARALLELOGRAM), Modifier.fillMaxWidth(), listOf(Kind.PARALLELOGRAM, Kind.RECTANGLE)) } }

// ---- long-and-short: saw a door down ----

@Composable private fun SawDoor(stage: Stage, next: () -> Unit) { var wide by remember { mutableIntStateOf(6) }; val saw = rememberGlide(0.0); var said by remember { mutableStateOf("") }; val buzz = rememberBuzz(); val sound = LocalSounds.current; val set = rememberGeo(); val ink = Color(0xFF3A1F0E); val glow = Color(0xFF1C5C8C)
    fun cut() { if (wide > 4) { wide--; saw.x = 0.0; buzz(); sound.thud(); if (wide == 4) stage.asked() } }
    val task = if (said.isNotEmpty()) "${if (said == "none") "None did: the" else "Look: all four"} corners stayed 'square'. So it is still a 'rectangle'." else when (wide) { 6 -> "This door is a 'rectangle', 6 by 4. Saw a strip off."; 5 -> "5 by 4. Saw off one more."; else -> "4 by 4 now, a 'square'. Which cut spoiled the 'rectangle'?" }
    Bay(task, if (said.isNotEmpty()) "It promises nothing about its sides." else "", ground = Color(0xFFFFE9C7), ink = ink, glow = glow, low = 110, pad = { if (said.isNotEmpty()) MainButton("One more", next, color = glow) else if (wide > 4) Side { Key("Saw a strip off", "saw a strip off") { val was = wide; saw.go(1.0, 650) { if (wide == was) cut() } } } else { val p = Told(Fam.NAMES, 0.25, "none", mapOf(Bug.LONG to "the second")); fun say(x: String) { said = x; if (x == "none") sound.good(); stage.answered(p, x, guess = 0.33, stage = 2) }; Side { Pick("The first") { say("the first") }; Pick("The second") { say("the second") }; Pick("No cut did") { say("none") } } } }) {
        BoxWithConstraints(Modifier.tall(215, 1.2f)) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = minOf(w / 7.4f, h / 5.2f); val x0 = w / 2 - 3.3f * u; val y1 = h - u * 0.75f; val y0 = y1 - 4 * u
            Canvas(Modifier.fillMaxSize().testTag("door").semantics { contentDescription = "A door $wide by 4 with four square corners" }.fingerFor(wide, onDown = { o -> wide > 4 && abs(o.x - (x0 + (wide - 1) * u)) < 1.2f * u }, onMove = { _, by -> saw.stop(); saw.x = (saw.x + abs(by.y) / (4 * u * 1.6)).coerceIn(0.0, 1.0); if (saw.x >= 1.0) cut() }, onUp = { _, _ -> })) {
                drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(x0 + 3, y0 + 9), Size(wide * u, 4 * u), CornerRadius(3f)); for (i in 0 until wide) { val top = Offset(x0 + i * u, y0); drawRect(Color(if (i % 2 == 0) 0xFFD98F4A else 0xFFCB8040), top, Size(u, 4 * u)); drawLine(Color(0xFF8A4E1D).copy(alpha = 0.35f), top + Offset(u * 0.35f, u * 0.4f), top + Offset(u * 0.3f, 3.5f * u), 1.4.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFF8A4E1D).copy(alpha = 0.25f), top + Offset(u * 0.7f, u * 0.9f), top + Offset(u * 0.74f, 3.1f * u), 1.4.dp.toPx(), StrokeCap.Round); if (i > 0) drawLine(Color(0xFF8A4E1D).copy(alpha = 0.55f), top, top + Offset(0f, 4 * u), 1.5.dp.toPx()) }
                for (y in listOf(0.7f, 3.05f)) drawRect(Color(0xFFB56C30), Offset(x0, y0 + y * u), Size(wide * u, u * 0.3f)); drawRect(ink, Offset(x0, y0), Size(wide * u, 4 * u), style = Stroke(3.dp.toPx())); val plot = Plot(Rect(x0, y1 - 8 * u, x0 + 8 * u, y1), Span(P(0, 0), P(8, 8))); val c = listOf(P(0, 0), P(wide, 0), P(wide, 4), P(0, 4)); for (i in 0..3) corner(plot, c[(i + 3) % 4], c[i], c[(i + 1) % 4], ink, size = 17.dp)
                for (gone in wide until 6) drawRect(ink.copy(alpha = 0.18f), Offset(x0 + gone * u, y0), Size(u, 4 * u), style = Stroke(1.5.dp.toPx()))
                fun size(t: String, o: Offset) = geo(set, t, o, sans(22.sp, glow, FontWeight.Bold))
                size("$wide", Offset(x0 + wide * u / 2, y1 + u * 0.38f)); size("4", Offset(x0 - u * 0.33f, (y0 + y1) / 2))
                if (wide > 4) { val x = x0 + (wide - 1) * u; val y = y0 + (4 * u * saw.x).toFloat(); drawLine(Color.White.copy(alpha = 0.85f), Offset(x, y0), Offset(x, y1), 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))); drawLine(ink, Offset(x, y0), Offset(x, y), 3.5.dp.toPx())
                    val s = u * 0.62f; val top = y - s * 1.7f; drawPath(outline(listOf(Offset(x - s * 0.18f, y + s * 0.35f), Offset(x + s * 0.18f, y + s * 0.35f), Offset(x + s * 0.42f, top), Offset(x - s * 0.42f, top))), Brush.horizontalGradient(listOf(Color(0xFFE9EEF2), Color(0xFFB3BEC8)), x - s * 0.4f, x + s * 0.4f)); drawPath(outline(listOf(Offset(x - s * 0.18f, y + s * 0.35f), Offset(x + s * 0.18f, y + s * 0.35f), Offset(x + s * 0.42f, top), Offset(x - s * 0.42f, top))), Color(0xFF55616C), style = Stroke(1.5.dp.toPx())); drawRoundRect(glow, Offset(x - s * 0.5f, top - s * 0.62f), Size(s, s * 0.72f), CornerRadius(s * 0.25f)) } } }
        if (wide == 4 && said.isEmpty()) Streamers(setOf(Kind.SQUARE), Modifier.fillMaxWidth(), listOf(Kind.SQUARE), note = "One name is covered") else Streamers(if (wide == 4) setOf(Kind.RECTANGLE, Kind.SQUARE) else setOf(Kind.RECTANGLE), Modifier.fillMaxWidth(), listOf(Kind.RECTANGLE, Kind.SQUARE)) } }

// ---- reverse-too: find one that is not ----

@Composable private fun OtherWay(stage: Stage, next: () -> Unit) { val start = remember { val w = 2; val h = 1 + stage.rng.nextInt(2); val x = stage.rng.nextInt(2); listOf(Pegs.Peg(x, 1), Pegs.Peg(x + w, 1), Pegs.Peg(x + w, 1 + h), Pegs.Peg(x, 1 + h)) }; var q by remember { mutableStateOf(start) }; var loops by remember { mutableIntStateOf(0) }; val names = Pegs.names(q); val found = Kind.PARALLELOGRAM in names && Kind.RECTANGLE !in names; var won by remember { mutableStateOf(false) }; val sound = LocalSounds.current; var shown by remember { mutableStateOf(false) }
    fun loop(n: List<Pegs.Peg>) { q = n; loops++; if (!won && Pegs.names(n).let { Kind.PARALLELOGRAM in it && Kind.RECTANGLE !in it }) { won = true; sound.good() } }
    val task = if (won && found) (if (shown) "Two corners moved one peg along: a 'parallelogram', but no 'rectangle'." else "One 'parallelogram' that is no 'rectangle' is enough.") else "Pull the band into a 'parallelogram' that is 'no rectangle'."
    Bay(task, if (won && found) "So 'every' does not turn round." else if (loops >= 2) "Move two corners the same way." else "Every rectangle is a parallelogram.", ground = Brass.ground, ink = Brass.ink, glow = Brass.glow, pad = { if (won && found) MainButton("One more", next, color = Brass.main) else if (loops >= 5) Side { Key("Show me one", "show me one") { shown = true; loop(listOf(start[0], start[1], Pegs.Peg(start[2].x + 1, start[2].y), Pegs.Peg(start[3].x + 1, start[3].y))) } } }) {
        PegBoard(q, Modifier.sheet()) { loop(it) }
        Streamers(names, Modifier.fillMaxWidth(), listOf(Kind.PARALLELOGRAM, Kind.RECTANGLE)) } }

// ---- equal-sides-square: lay the corner of a page in it ----

private object Page { val ground = Color(0xFFF7C6B5); val ink = Color(0xFF3B1420); val glow = Color(0xFF8A1238); val sheet = Color(0xFFFFFFFF); val rule = Color(0xFF8FB7DD); val main = Color(0xFF8A1238) }
/** A page's corner is square. Laid in a sharp corner it sticks out; in a blunt one it leaves a gap. */
@Composable private fun PageCorner(stage: Stage, next: () -> Unit) { val deg = remember { listOf(58.0, 62.0, 66.0).random(stage.rng) }; val turn = remember { listOf(-12.0, 8.0, 20.0).random(stage.rng) }; val q = remember { evenSided(deg).map { spin(it, P.O, turn) }.let { sized(it, 2.3) } }; val c = P(q.sumOf { it.x } / 4, q.sumOf { it.y } / 4); var on by remember { mutableIntStateOf(-1) }; var seen by remember { mutableStateOf(setOf<Int>()) }; var x by remember { mutableStateOf<Offset?>(null) }; val buzz = rememberBuzz(); val sound = LocalSounds.current
    val sharp = remember { (0..3).filter { i -> (q[(i + 3) % 4] - q[i]).unit dot (q[(i + 1) % 4] - q[i]).unit > 0 }.toSet() }; val both = seen.any { it in sharp } && seen.any { it !in sharp }
    fun lay(i: Int) { on = i; seen = seen + i; buzz(); sound.pop() }
    val task = if (both) "No corner fits the page: this is a 'rhombus', but no 'square'." else if (on < 0) "Four equal sides: is it a 'square'? Lay the page in a corner." else if (on in sharp) "The page sticks out: this corner is 'sharper' than a square one." else "There is a gap: this corner is 'wider' than a square one."
    Bay(task, if (both) "Four equal sides are not enough." else if (on < 0) "" else "Try the next corner.", ground = Page.ground, ink = Page.ink, glow = Page.glow, pad = { if (both) MainButton("One more", next, color = Page.main) else Side { Key("Next corner", "lay the page in the next corner") { lay((on + 1) % 4) } } }) {
        BoxWithConstraints(Modifier.sheet()) { val s = minOf(constraints.maxWidth, constraints.maxHeight).toFloat(); val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = Plot(Rect((w - s) / 2, (h - s) / 2, (w + s) / 2, (h + s) / 2), Span(c - P(1.6, 1.6), c + P(1.6, 1.6))); val o = q.map(plot::at); val start = Offset(w - s * 0.36f, h - s * 0.03f)
            fun near(p: Offset) = o.indices.minBy { (o[it] - p).getDistance() }.takeIf { (o[it] - p).getDistance() < s * 0.17f }
            Canvas(Modifier.fillMaxSize().testTag("page").semantics { contentDescription = if (on < 0) "A shape with four equal sides, and a page beside it" else if (on in sharp) "The page sticks out of the corner" else "The page leaves a gap in the corner" }.finger(onDown = { x = it; true }, onMove = { at, _ -> x = at }, onUp = { at, _ -> x = null; near(at)?.let { lay(it) } })) { clipRect {
                drawPath(outline(o.map { it + Offset(3f, 9f) }), Color.Black.copy(alpha = 0.10f)); drawPath(outline(o), Color(0xFFFFE08A)); drawPath(outline(o), Page.ink, style = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round)); for (i in 0..3) ticks(plot, q[i], q[(i + 1) % 4], 1, Page.glow)
                val g = x; val i = on; val v: P; val e: P; val f: P; if (g != null) { v = plot.back(g); e = P(1.0, 0.0); f = P(0.0, 1.0) } else if (i >= 0) { val a = (q[(i + 1) % 4] - q[i]).unit; val b = (q[(i + 3) % 4] - q[i]).unit; v = q[i]; e = a; f = a.left.let { if (it dot b > 0) it else it * -1.0 } } else { v = plot.back(start); e = P(1.0, 0.0); f = P(0.0, 1.0) }
                if (g == null && i >= 0) { val b = (q[(i + 3) % 4] - q[i]).unit; val r = 0.95; val wedge = listOf(v, v + f * r, v + (f + b).unit * r, v + b * r).map(plot::at); if (i !in sharp) drawPath(outline(wedge), Page.glow.copy(alpha = 0.55f)) }
                val l = if (g == null && i < 0) 1.0 else 1.45; val r = listOf(v, v + e * l, v + e * l + f * l * 1.2, v + f * l * 1.2).map(plot::at); drawPath(outline(r.map { it + Offset(2f, 7f) }), Color.Black.copy(alpha = 0.10f)); drawPath(outline(r), Page.sheet.copy(alpha = if (g == null && i < 0) 1f else 0.62f)); for (k in 1..6) { val a = v + f * (l * 1.2 * k / 7.0); drawLine(Page.rule, plot.at(a + e * 0.08), plot.at(a + e * (l - 0.08)), 1.3.dp.toPx()) }; drawPath(outline(r), Color(0xFF6E8CA8), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                corner(plot, v + e, v, v + f, Color(0xFF35506B), size = 16.dp, fill = false)
                if (g == null && i >= 0 && i in sharp) { val b = (q[(i + 3) % 4] - q[i]).unit; val z = 0.95; drawPath(outline(listOf(v, v + f * z, v + (f + b).unit * z, v + b * z).map(plot::at)), Page.glow.copy(alpha = 0.45f)) }
                if (g == null && i >= 0) drawLine(Page.ink, o[i], o[(i + 3) % 4], 3.2.dp.toPx(), StrokeCap.Round) } }
            if (!both) for (i in 0..3) QuietSpot("lay the page in corner ${i + 1}", o[i]) { lay(i) } } } }

// ---- equal-sticks-box and square-on-rhombus: slide the knot off the middle ----

/** Two sticks keep the one thing the wrong rule looks at. The knot slides, and the name falls all the same. */
@Composable private fun OffMiddle(square: Boolean, next: () -> Unit) { val hands = rememberHands(if (square) Sticks(long = 240.0, reach = 150.0, turn = 90.0) else Sticks(long = 220.0, reach = 220.0, turn = 62.0)); var slid by remember { mutableStateOf(false) }; val s = hands.now; val off = s.gold != 0.5; val slope = if (square) 90.0 else 14.0; val name = if (square) Kind.RHOMBUS else Kind.RECTANGLE
    val task = if (off && slid) (if (square) "Still 'square-on', but 'rhombus' fell: it is a 'kite' now." else "Still 'equally long', but the name 'rectangle' fell.") else if (slid) "Back in the middle, the name returns. Slide it away once more." else if (square) "Crossed 'square-on': a 'rhombus'. Slide the knot along the gold stick." else "'Equally long' sticks: a 'rectangle'. Slide the knot along the gold stick."
    val under = if (off && slid) "Both must be cut in half as well." else if (!slid) "They are tied at their middles." else ""
    fun rest() { if (hands.now.gold != 0.5) slid = true }
    fun step(by: Double) = hands.go(hands.now.let { it.copy(gold = (it.gold + by).coerceIn(0.2, 0.8).let { g -> if (abs(g - 0.5) < 0.03) 0.5 else g }) }.held(), 380, ::rest)
    Benchtop(task, under, pad = { Side { Key(if (square) "Up" else "◀", "slide the knot one way") { step(if (square) 0.12 else -0.12) }; Key(if (square) "Down" else "▶", "slide the knot the other way") { step(if (square) -0.12 else 0.12) } }; MainButton("One more", next, color = Wood.main, enabled = off && slid) }) {
        StickTable(hands, setOf(Pull.GOLD), Modifier.sheet(), slope, says = "Two crossed sticks and a thread. The knot is ${if (off) "away from the middle" else "in the middle"} of the gold stick", onRest = ::rest)
        Streamers(s.names, Modifier.fillMaxWidth(), if (square) listOf(Kind.QUADRILATERAL, Kind.PARALLELOGRAM, Kind.KITE, Kind.RHOMBUS) else listOf(Kind.QUADRILATERAL, Kind.TRAPEZIUM, Kind.PARALLELOGRAM, Kind.RECTANGLE)) } }
