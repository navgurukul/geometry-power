package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs

// Far from the dance floor: a clear sheet, a tile, two friends with a stencil. No ribbons, no hints.

@Composable internal fun FarAway(stage: Stage) { val which = remember { stage.asked(); stage.rng.nextInt(3) }; when (which) { 0 -> ClearSheet(stage); 1 -> SomeTile(stage); else -> Stencils(stage) } }

// ------------------------------------------------------------------------------------------------ a clear sheet that says F

/** Two flips of a square sheet: first sideways, then over [line], a direction. */
internal class Sheet16(val says: String, val line: Double) { val turn get() = short(2 * (line - 90)); val moves = listOf(Move.flip(P.O, P(0, 1)), Move.flip(P.O, P.polar(1.0, line)))
    /** Turning by the angle between the lines, not twice it. */ val once get() = short(line - 90).let { if (it > 90) it - 180 else if (it <= -90) it + 180 else it } }
@Composable private fun ClearSheet(stage: Stage) { val sounds = LocalSounds.current; val tasks = remember { listOf(Sheet16("Over from bottom to top", 0.0), if (stage.rng.nextBoolean()) Sheet16("Over the line from its bottom left corner to its top right", 45.0) else Sheet16("Over the line from its top left corner to its bottom right", 135.0)) }; var i by remember { mutableIntStateOf(0) }; val q = tasks[i]
    var deg by remember(i) { mutableDoubleStateOf(0.0) }; var moved by remember(i) { mutableStateOf(false) }; var said by remember(i) { mutableStateOf<String?>(null) }; val run = rememberRun(stage.still, i); var t by remember(i) { mutableFloatStateOf(0f) }; rememberFrames(on = run.on) { t = run.t * 2 }; val truth = one(Move.spin(P.O, q.turn))
    fun say16(d: Double?) { val g = if (d == null) "flip" else if (abs(short(d)) < 0.5) one(Move.STAY) else one(Move.spin(P.O, short(d))); said = g; val ok = g == truth; stage.answered(Told("one-for-two", if (i == 0) 0.6 else 0.7, truth, mapOf(Bug.FLIPS to "flip", Bug.GAP to one(Move.spin(P.O, q.once)))), g, ok, guess = 0.05, stage = 3, turned = abs(q.turn)); run.go(2.8) { t = 2f; if (ok) sounds.good() else sounds.thud() } }
    val g = said; val task = if (g == null) "Do both flips in your head. Show the 'one' flat turn that does the same." else if (run.on) "Over sideways, and over again." else (if (g == truth) "Yes, a " else if (g == "flip") "Two flips, so it is 'not' turned over: a " else "It comes to a ") + "'$truth'."
    Place(Hue.dawn, task, low = 124, pad = {
        if (g == null) { Line { Key("Turn anticlockwise", Icon.ANTI) { moved = true; deg = short(Math.rint(deg / 15) * 15 + 15) }; Key("Turn clockwise", Icon.CLOCK) { moved = true; deg = short(Math.rint(deg / 15) * 15 - 15) }; Chip("No turn can do it", size = 16) { say16(null) } }; Go(Hue.dawn, "Like this", moved) { say16(deg) } }
        else Go(Hue.dawn, if (i == 0) "Next" else "Keep this", !run.on) { if (i == 0) { i = 1; stage.asked() } else stage.done(Keepsake("Turn a sheet over twice, and one flat turn does the same: twice the angle between the two lines.", "angle θ → turn 2θ", "Over sideways, then bottom to top: ${one(Move.spin(P.O, tasks[0].turn))}. ${q.says} instead: $truth.")) }
    }) { size -> val card = remember { Eff() }; val plot = remember(size) { middle(size, 4.3) }; val sheet = remember { Path() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A clear square sheet with a letter F. ${if (g == null) "You have turned it ${num(deg)}°." else if (run.on) "It is being turned over." else "It has been turned over twice."}"; shows(Seen("sheet-$i${g != null}", plot::at, q, deg)) }.fingerFor("s$i${g == null}", onDown = { g == null }, onMove = { o, by -> val p = plot.back(o); val b = plot.back(o - by); if (p.len > 0.3 && b.len > 0.3) { deg = short(deg + short(p.dir - b.dir)); moved = true } }, onUp = { _, _ -> deg = short(Math.rint(deg / 15) * 15) })) {
            val now = if (g == null) Move.spin(P.O, deg).frame() else if (t <= 1f) Move.STAY.partly(q.moves[0], smooth(t)) else q.moves[0].partly(q.moves[1], smooth(t - 1))
            fun paper(f: Frame, a: Float) { sheet.reset(); for ((k, c) in SQUARE.withIndex()) { val o = plot.at(f.on(c, 1.0)); if (k == 0) sheet.moveTo(o.x, o.y) else sheet.lineTo(o.x, o.y) }; sheet.close(); drawPath(sheet, Color(0xFF7FC4E8).copy(alpha = 0.30f * a)); drawPath(sheet, Color(0xFF2F6C93).copy(alpha = a), style = Stroke(2.5.dp.toPx())) }
            if (g != null && t in 0.02f..0.98f || g != null && t in 1.02f..1.98f) { val u = P.polar(1.0, if (t < 1) 90.0 else q.line); drawLine(Color(0xFFA83A00), plot.at(u * -3.5), plot.at(u * 3.5), 2.5.dp.toPx(), StrokeCap.Round, androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx()))) }
            paper(now, 1f); card.ink(this, plot, now, 1.35) }
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 12.dp).background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 7.dp), Arrangement.spacedBy(2.dp)) { for ((k, s) in listOf("Over sideways, like a page", q.says).withIndex()) Geo("${k + 1}. $s", style = sans(17.sp, Hue.dawn.ink, if (run.on && k == t.toInt().coerceAtMost(1)) FontWeight.Bold else FontWeight.Medium)) } } }
private val SQUARE = listOf(P(-2.4, -2.4), P(2.4, -2.4), P(2.4, 2.4), P(-2.4, 2.4))

// ------------------------------------------------------------------------------------------------ a tile, flipped and flipped

@Composable private fun SomeTile(stage: Stage) { val sounds = LocalSounds.current; val picks = remember { mutableStateListOf<Int>() }; var none by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<String?>(null) }; val truth = (1..8).filter { it % 2 == 0 }.joinToString(", "); val run = rememberRun(stage.still); var n by remember { mutableIntStateOf(0) }; val upright = remember { stage.rng.nextBoolean() }; val flip = remember { Move.flip(P.O, if (upright) P(0, 1) else P(1, 0)) }
    fun turn() { run.go(0.45) { n++; if (n < 8) { if (n % 2 == 0) sounds.note(523.0) else sounds.note(392.0); turn() } else if (said == truth) sounds.good() else sounds.thud() } }
    fun check() { val g = if (none) "none" else picks.sorted().joinToString(", "); said = g; stage.answered(Told("fewest-flips", 0.6, truth, mapOf(Bug.FLIPS to "none")), g, g == truth, guess = 0.01, stage = 3); turn() }
    val g = said; val done = g != null && n == 8
    val task = if (g == null) "Tap 'every' number of flips that can leave this tile just as it lies now." else if (!done) "Flip after flip, over one line." else if (g == truth) "Yes. After an 'odd' number its back is up." else if (none) "One line, 'twice', and it is home again. So any 'even' number can do it." else "After an 'odd' number its back is up. Every 'even' number can bring it home."
    Place(Hue.table, task, low = 176, pad = { if (g == null) { Line(7) { for (k in 1..8) Chip("$k", picked = k in picks, size = 20, says = "$k flips") { none = false; if (k in picks) picks -= k else picks += k }; Chip("None can", picked = none, size = 16) { none = !none; picks.clear() } }; Go(Hue.table, "Check", none || picks.isNotEmpty()) { check() } }
        else { Line(7) { for (k in 1..8) Chip("$k", picked = k <= n && k % 2 == 0, on = k <= n, size = 20, says = if (k <= n) "$k flips: ${if (k % 2 == 0) "as it began" else "its back is up"}" else "$k flips") {} }; Go(Hue.table, "Keep this", done) { stage.done(Keepsake("Every flip shows the other side, so only an even number of flips can bring a thing home.", "odd → back up, even → face up", "Eight flips over one line: home after 2, 4, 6 and 8.")) } }
    }) { size -> val plot = remember(size) { middle(size, 3.2) }; val art = remember { TileArt() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A painted tile on a table. ${if (g == null) "Its face is up." else "After $n flips: ${if (n % 2 == 0) "its face is up, as it began" else "its back is up"}."}"; shows(Seen("tile-$done", plot::at, n)) }) { val now = if (n % 2 == 0) Move.STAY else flip; val k = if (run.on && n < 8) run.ease else 0f; val f = if (k > 0f) now.partly(flip, k) else now.frame(); if (g != null && !done) { val u = if (upright) P(0, 3.1) else P(3.1, 0); drawLine(Color(0xFFFFD58C), plot.at(-u), plot.at(u), 3.dp.toPx(), StrokeCap.Round, androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx()))) }; art.draw(this, plot, f) } } }
private class TileArt { private val m = androidx.compose.ui.graphics.Matrix(); private val petal = Path().apply { moveTo(-1.6f, -1.6f); quadraticTo(-1.5f, 0.6f, 0.9f, 1.3f); quadraticTo(1.1f, -1.1f, -1.6f, -1.6f); close() }; private val vein = Stroke(0.09f, cap = StrokeCap.Round); private val stalk = Path().apply { moveTo(-1.6f, -1.6f); quadraticTo(-0.6f, -0.2f, 0.7f, 1.1f) }
    fun draw(d: DrawScope, plot: Plot, f: Frame) = with(d) { val back = (f.x cross f.y) < 0; placed(plot, f, 1.0, m) { drawRect(Color.Black.copy(alpha = 0.22f), Offset(-1.94f, -2.08f), Size(4f, 4f)); drawRect(if (back) Color(0xFFB4714A) else Color(0xFFFDF6E3), Offset(-2f, -2f), Size(4f, 4f)); if (back) { for (i in -3..3) drawLine(Color(0xFF8E5232), Offset(i * 0.55f, -1.8f), Offset(i * 0.55f, 1.8f), 0.12f, StrokeCap.Round) } else { drawPath(petal, Color(0xFF1F7FBF)); drawPath(stalk, Color(0xFFFDF6E3), style = vein); drawCircle(Color(0xFFF2A81D), 0.42f, Offset(-1.05f, 1.15f)); drawCircle(Color(0xFFD94F2A), 0.17f, Offset(-1.05f, 1.15f)); drawLine(Color(0xFF2B8A57), Offset(0.6f, -1.5f), Offset(1.6f, -0.4f), 0.22f, StrokeCap.Round) }; drawRect(Color(0xFF7A4022), Offset(-2f, -2f), Size(4f, 4f), style = Stroke(0.08f)) } } }

// ------------------------------------------------------------------------------------------------ two friends, one stencil

@Composable private fun Stencils(stage: Stage) { val sounds = LocalSounds.current; val d = remember { 3 + stage.rng.nextInt(4) }; val names = remember { listOf("Meena" to "Tara", "Ravi" to "Sana", "Irfan" to "Leela").random(stage.rng) }; var level by remember { mutableStateOf(false) }; var typed by remember(level) { mutableStateOf("") }; var said by remember(level) { mutableStateOf<Int?>(null) }; val run = rememberRun(stage.still, level); val truth = if (level) 0 else 2 * d; val across = "$d cm right" to Icon.RIGHT; val over = "flip over ${if (level) "a level" else "an upright"} line" to Icon.FLIP
    fun check() { val s = typed.toInt(); said = s; stage.answered(Told("same-either-way", if (level) 0.5 else 0.7, "$truth", if (level) emptyMap() else mapOf(Bug.ORDER to "0", Bug.GAP to "$d")), "$s", s == truth, stage = 3); run.go(3.0) { if (s == truth) sounds.good() else sounds.thud() } }
    val s = said; val task = if (s == null) (if (level) "Now the flip line is 'level'. How far apart do they end?" else "The same two steps, in 'opposite' order. How far apart do they end?") else if (run.on) "Both at once." else if (level) (if (s == truth) "Yes, no distance. " else "The 'same' place. ") + "The slide runs 'along' the line, so the flip leaves it alone." else (if (s == truth) "Yes, " else "It is ") + "'${2 * d} cm': the flip turns ${names.first}'s slide round, not ${names.second}'s."
    Place(Hue.desk, task, low = 214, pad = { if (s == null) { MathKeys(typed, { typed = it }, Modifier.padding(horizontal = 4.dp), keys = listOf("1 2 3 4 5", "6 7 8 9 0 del"), max = 3); Line { Tape("${typed.ifEmpty { "?" }} cm"); Go(Hue.desk, "Check", typed.toIntOrNull() != null) { check() } } } else Go(Hue.desk, if (level) "Keep this" else "Next", !run.on) { if (level) stage.done(Keepsake("Slide then flip, or flip then slide: the same only when the slide runs along the line.", "across the line: 2d apart", "A slide of $d cm. Upright line: ${2 * d} cm apart. Level line: the same place.")) else { level = true; stage.asked() } }
    }) { size -> if (s == null) Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 12.dp).testTag("scene").semantics { contentDescription = "Two cards. ${names.first}: first ${across.first}, then ${over.first}. ${names.second}: first ${over.first}, then ${across.first}."; shows(Seen("notes", { Offset.Zero }, d, level)) }, Arrangement.spacedBy(12.dp)) { Note(names.first, listOf(across, over), level, -1.2f, Color(0xFFFFFDF5), Color(0xFF7A1F5C)); Note(names.second, listOf(over, across), level, 1.0f, Color(0xFFE9F6FF), Color(0xFF2448B0)) } else Paths(size, d, level, run.ease, names) } }
/** Someone's two steps, each a small picture with its words, first to second. */
@Composable private fun Note(who: String, steps: List<Pair<String, Icon>>, level: Boolean, tilt: Float, c: Color, ink: Color) = Row(Modifier.fillMaxWidth().rotate(tilt).background(c, RoundedCornerShape(8.dp)).border(1.dp, Color(0x33000000), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Geo(who, style = display(18.sp, ink, FontWeight.Bold))
    steps.forEachIndexed { i, (s, icon) -> Column(Modifier.weight(1f).background(ink.copy(alpha = 0.09f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) { Canvas(Modifier.size(28.dp).rotate(if (icon == Icon.FLIP && level) 90f else 0f)) { icon(icon, ink, 10.dp.toPx()) }; Geo("${i + 1}. $s", style = sans(15.sp, Hue.dark, FontWeight.SemiBold, androidx.compose.ui.text.style.TextAlign.Center)) } } }
/** Both lists carried out: hers drawn whole, the other's pale edged. */
@Composable private fun BoxScope.Paths(size: Size, d: Int, level: Boolean, k: Float, names: Pair<String, String>) { val set = rememberGeo(); val card = remember { Eff() }; val c = 6.0 / (d + 1.2); val plot = remember(size) { middle(size, 8.0) }; val s = d * c; val slide = Move.slide(P(s, 0)); val flip = if (level) Move.flip(P.O, P(1, 0)) else Move.flip(P.O, P(0, 1)); val at = if (level) P(-s / 2, 2.4) else P(1.0, 1.9)
    val from = Move.slide(at); val t = k * 2; fun go(a: Move, b: Move) = if (t < 1) from.partly(a, smooth(t)) else (from then a).partly(b, smooth(t - 1))
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "${names.first} and ${names.second} end ${if (level) "in the same place" else "${2 * d} cm apart"}."; shows(Seen("paths", plot::at, d, level)) }) { val u = if (level) P(9, 0) else P(0, 9); drawLine(Color(0xFF0B7C8A), plot.at(-u), plot.at(u), 3.dp.toPx(), StrokeCap.Round); card.draw(this, plot, from.frame(), 0.25f, 0.85)
        val m = go(slide, flip); val o = go(flip, slide); card.draw(this, plot, m, 1f, 0.85); card.draw(this, plot, o, if (level && k >= 1f) 0.4f else 0.8f, 0.85); val below = P(0, -1.7); if (level && k >= 1f) badge(set, "${names.first}, ${names.second}", plot.at(m.o + below), Color(0xFF7A1F5C), Color.White, 10.dp.toPx()) else { badge(set, names.first, plot.at(m.o + below), Color(0xFF7A1F5C), Color.White, 10.dp.toPx()); badge(set, names.second, plot.at(o.o + (if (level) P(0, -1.7) else below)), Color(0xFF2448B0), Color.White, 10.dp.toPx()) }
        if (k >= 1f && !level) { val y = P(0, -3.0); arrow(plot, m.o + y, o.o + y, Hue.dark, 3.dp); arrow(plot, o.o + y, m.o + y, Hue.dark, 3.dp); badge(set, "${2 * d} cm", plot.at((m.o + o.o) / 2.0 + y), Hue.gold, Hue.dark, 11.dp.toPx()) } } }
