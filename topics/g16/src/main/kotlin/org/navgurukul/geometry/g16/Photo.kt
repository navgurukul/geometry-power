package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin

// "Who spoiled this photo?": a photo app, its Turn and Flip buttons, and the list of what was tapped.

/** The photo as it lies now, and the taps still to be shown. */
@Stable internal class Album(still: Boolean, state: Move) { val run = Run(still); var state by mutableStateOf(state); var next by mutableStateOf<Act?>(null); private set; /** The learner's own turning of it, which changes nothing in the photo. */ var held by mutableDoubleStateOf(0.0)
    fun play(acts: List<Act>, each: () -> Unit = {}, end: () -> Unit = {}) { if (acts.isEmpty()) { next = null; end(); return }; next = acts[0]; run.go(if (acts[0] == Act.HALF) 0.9 else 0.65) { state = state then acts[0].move; next = null; each(); play(acts.drop(1), each, end) } }
    val busy get() = next != null; fun frame() = (next?.let { state.partly(it.move, run.ease) } ?: state.frame()).let { f -> if (held == 0.0) f else Frame(turnedBy(f.o, held), turnedBy(f.x, held), turnedBy(f.y, held)) } }
@Composable internal fun rememberAlbum(still: Boolean, vararg key: Any?, state: () -> Move): Album { val a = remember(*key) { Album(still, state()) }; rememberFrames(on = a.run.on) { a.run.step(it) }; return a }

internal val SIGNS = listOf("FRUIT", "MUSIC", "GAMES")
internal fun sign(stage: Stage) = when (stage.scene(Life.SHOP, Life.MUSIC, Life.GAMES).life) { Life.MUSIC -> SIGNS[1]; Life.GAMES -> SIGNS[2]; else -> SIGNS[0] }

/** The photo on a dark screen. [onTurn]: a finger may turn it, as one turns a phone. */
@Composable internal fun BoxScope.PhotoScene(a: Album, word: String, size: Size, step: String, says: String, dim: Boolean = false, onTurn: ((Double) -> Unit)? = null) { val set = rememberGeo(); val art = remember { Snap() }; val m = remember { Matrix() }; val plot = remember(size) { middle(size, 1.38) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(step, plot::at, a)) }.fingerFor(step, onDown = { onTurn != null }, onMove = { o, by -> val p = o - by; onTurn?.invoke(short(aim(o, plot.at(P.O)) - aim(p, plot.at(P.O)))) })) {
        val f = a.frame(); drawCircle(Brush.radialGradient(listOf(Color(0xFF3A4453), Color.Transparent), center, size.minDimension * 0.62f), size.minDimension * 0.62f, center); if (dim) { // The photo lies under a card: nothing of it shows, and the card says so.
            val r = plot.px(1.0); drawRoundRect(Color(0xFF39424F), center - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * 0.08f, r * 0.08f)); drawRoundRect(Hue.app.glow.copy(alpha = 0.7f), center - Offset(r, r) * 0.93f, Size(2 * r, 2 * r) * 0.93f, CornerRadius(r * 0.06f, r * 0.06f), style = Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx())))); geo(set, "?", center, display(64.sp, Hue.app.ink)) }
        else placed(plot, f, 1.0, m) { scale(1f, -1f, Offset.Zero) { with(art) { photo(set, word) } } } } }
private fun aim(q: Offset, c: Offset) = atan2(-(q.y - c.y), q.x - c.x) * 180 / Math.PI
/** A shop front, drawn in a square from −1 to 1. Nothing in it is the same from both sides. */
internal class Snap { private val awning = List(8) { i -> Path().apply { val l = -0.86f + i * 0.215f; moveTo(l, -0.16f); lineTo(l + 0.215f, -0.16f); lineTo(l + 0.215f, 0.06f); quadraticTo(l + 0.1075f, 0.20f, l, 0.06f); close() } }; private val sky = Brush.verticalGradient(listOf(Color(0xFF7CC8F2), Color(0xFFD9F1FB)), -1f, 0f)
    fun DrawScope.photo(set: GeoSetter, word: String) { val r = CornerRadius(0.05f, 0.05f); drawRoundRect(Color.White, Offset(-1.06f, -1.06f), Size(2.12f, 2.12f), r); drawRect(sky, Offset(-1f, -1f), Size(2f, 2f)); drawCircle(Color(0xFFFFD84A), 0.15f, Offset(-0.76f, -0.78f)); drawRect(Color(0xFFB98256), Offset(-1f, 0.72f), Size(2f, 0.28f)); drawRect(Color(0xFFEFD9B4), Offset(-0.86f, -0.58f), Size(1.72f, 1.34f)); drawRect(Color(0xFF5B3A22), Offset(-0.74f, 0.0f), Size(1.48f, 0.76f))
        drawRoundRect(Color(0xFF0E5D52), Offset(-0.80f, -0.70f), Size(1.60f, 0.50f), CornerRadius(0.06f, 0.06f)); drawRoundRect(Color(0xFFFFE08A), Offset(-0.76f, -0.66f), Size(1.52f, 0.42f), CornerRadius(0.05f, 0.05f), style = Stroke(0.018f))
        val b = set.set(word, display(80.sp, Color.White, FontWeight.ExtraBold)); val k = minOf(1.36f / b.w, 0.62f / b.h); scale(k, k, Offset.Zero) { b.draw(this, Offset(-b.w / 2, -0.45f / k - b.h / 2)) }
        for ((i, p) in awning.withIndex()) drawPath(p, if (i % 2 == 0) Color(0xFFE5482D) else Color(0xFFFFF6E8))
        drawRect(Color(0xFF8A5A33), Offset(-0.80f, 0.52f), Size(1.60f, 0.26f)); drawRect(Color(0xFFB57B49), Offset(-0.80f, 0.50f), Size(1.60f, 0.06f))
        when (word) { SIGNS[1] -> { drawCircle(Color(0xFFD98A2B), 0.17f, Offset(-0.45f, 0.36f)); drawCircle(Color(0xFFD98A2B), 0.12f, Offset(-0.45f, 0.16f)); drawCircle(Color(0xFF3A1E0A), 0.05f, Offset(-0.45f, 0.32f)); drawLine(Color(0xFF5B2E10), Offset(-0.45f, 0.10f), Offset(-0.36f, -0.10f + 0.12f), 0.05f); drawRoundRect(Color(0xFFC23B22), Offset(-0.12f, 0.24f), Size(0.36f, 0.27f), r); drawOval(Color(0xFFFFF1D6), Offset(-0.12f, 0.18f), Size(0.36f, 0.12f)); drawRect(Color(0xFF22252B), Offset(0.38f, 0.16f), Size(0.26f, 0.35f)); drawCircle(Color(0xFF8D95A3), 0.09f, Offset(0.51f, 0.38f)); drawCircle(Color(0xFF8D95A3), 0.05f, Offset(0.51f, 0.23f)) }
            SIGNS[2] -> { drawCircle(Color.White, 0.15f, Offset(-0.52f, 0.36f)); for (i in 0..4) drawCircle(Color(0xFF22252B), 0.035f, Offset(-0.52f, 0.36f) + Offset(kotlin.math.cos(i * 1.256f), sin(i * 1.256f)) * 0.09f); for (i in 0..3) for (j in 0..3) drawRect(if ((i + j) % 2 == 0) Color(0xFFF5E6C8) else Color(0xFF7A3B1D), Offset(-0.24f + i * 0.085f, 0.17f + j * 0.085f), Size(0.085f, 0.085f)); drawRoundRect(Color(0xFFE23D6D), Offset(0.24f, 0.28f), Size(0.23f, 0.23f), r); drawCircle(Color.White, 0.03f, Offset(0.30f, 0.34f)); drawCircle(Color.White, 0.03f, Offset(0.41f, 0.45f)); drawCircle(Color.White, 0.03f, Offset(0.355f, 0.395f)) }
            else -> { for (i in 0..3) drawCircle(Color(0xFFFF9F1C), 0.10f, Offset(-0.64f + i * 0.13f, 0.42f)); for (i in 0..2) drawCircle(Color(0xFFFFB84A), 0.10f, Offset(-0.575f + i * 0.13f, 0.28f)); drawOval(Color(0xFF2F8F3A), Offset(0.02f, 0.16f), Size(0.36f, 0.35f)); drawArc(Color(0xFF1B5E24), 20f, 140f, false, Offset(0.08f, 0.14f), Size(0.24f, 0.36f), style = Stroke(0.03f)); for (i in 0..2) drawArc(Color(0xFFF4D33B), 10f, 160f, false, Offset(0.44f + i * 0.05f, 0.16f), Size(0.22f, 0.32f), style = Stroke(0.07f)) } }
        drawLine(Color(0xFF6B4A2F), Offset(0.93f, 0.76f), Offset(0.93f, -0.30f), 0.045f); drawCircle(Color(0xFFFFF2B0), 0.09f, Offset(0.93f, -0.34f)); drawRoundRect(Color(0x33000000), Offset(-1f, -1f), Size(2f, 2f), r, style = Stroke(0.012f)) } }

/** What was tapped, in order, as the app remembers it. Those undone are struck out. */
@Composable internal fun Log(done: List<Act>, left: Int, modifier: Modifier = Modifier) = Row(modifier.padding(top = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { for ((i, a) in done.withIndex()) { val on = i < left; Row(Modifier.background(if (on) Color(0xFF39424F) else Color(0xFF20252C), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 6.dp).semantics(true) { contentDescription = "Tap ${i + 1}: ${a.says}${if (on) "" else ", undone"}" }, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Geo("${i + 1}", style = display(15.sp, Hue.app.glow)); Geo(a.says, style = sans((15 * minOf(1f, 1.12f / LocalDensity.current.fontScale)).sp, if (on) Hue.app.ink else Hue.app.ink.copy(alpha = 0.55f), FontWeight.SemiBold).copy(textDecoration = if (on) null else TextDecoration.LineThrough)) } } }
internal val Act.icon get() = when (this) { Act.FLIP -> Icon.FLIP; Act.LEFT -> Icon.ANTI; Act.RIGHT, Act.HALF -> Icon.CLOCK }
/** A button of the photo app. */
@Composable internal fun Tool(a: Act, on: Boolean = true, picked: Int = 0, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 52.dp), color = if (picked > 0) Color(0xFF1D6F8C) else if (on) Color(0xFF3B4553) else Color(0xFF262C35), shape = RoundedCornerShape(14.dp), border = if (picked > 0) Hue.app.glow else Color(0x33FFFFFF), borderWidth = if (picked > 0) 2.dp else 1.dp, enabled = on) {
    Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (picked > 0) Geo("$picked", style = display(17.sp, Hue.app.glow)); Canvas(Modifier.size(20.dp)) { icon(a.icon, if (on || picked > 0) Color.White else Color(0x80FFFFFF), 7.5.dp.toPx()) }; Geo(a.says, style = sans(16.sp, if (on || picked > 0) Color.White else Color(0x99FFFFFF), FontWeight.SemiBold)) } }
/** The undo cards for a list, always more than are needed, in an order that says nothing. */
internal fun cards(done: List<Act>): List<Act> = (done.map { it.undo } + done).distinct().sortedBy { it.ordinal }
/** What a photo looks like after someone mended it the wrong way round. */
internal fun lies(m: Move): String = if (m.same(Move.STAY)) "It reads!" else (if (m.over) "It is still 'mirrored'" else "It is not mirrored") + when (Math.rint(short((m.apply(P(0, 1)) - m.apply(P.O)).dir - 90)).toInt()) { 0 -> "."; 180, -180 -> if (m.over) ", and 'upside down'." else ", but it is 'upside down'."; else -> if (m.over) ", and lies on its 'side'." else ", but it lies on its 'side'." }

private sealed interface Job { class Look(val acts: List<Act>, val flipped: Boolean) : Job; /** [given]: how many undo taps are made for the learner. */ class Undo(val q: TakeBack, val given: Int) : Job }

@Composable
internal fun FixPhoto(stage: Stage) { val depth = stage.depth.coerceIn(1, 3); val rng = stage.rng; val word = remember { sign(stage) }
    val jobs = remember {
        fun turned() = listOf(listOf(Act.RIGHT), listOf(Act.HALF), listOf(Act.LEFT)).random(rng)
        fun both() = listOf(listOf(Act.RIGHT, Act.FLIP), listOf(Act.FLIP, Act.HALF), listOf(Act.FLIP, Act.LEFT)).random(rng)
        fun two() = Make.back(rng, 2, flip = true, shown = true)
        fun three(): TakeBack { repeat(80) { val q = Make.back(rng, 3, flip = true, shown = true); if (q.bugAnswers.isNotEmpty() && TakeBack(q.done.take(2), true).bugAnswers.isNotEmpty()) return q }; return TakeBack(listOf(Act.RIGHT, Act.FLIP, Act.LEFT), true) }
        when (depth) { 1 -> listOf(Job.Look(both(), true), Job.Undo(two(), 2), Job.Undo(two(), 0)); 2 -> listOf(Job.Look(if (rng.nextBoolean()) turned() else both(), false), Job.Undo(two(), 1), Job.Undo(two(), 0)); else -> listOf(Job.Undo(three(), 1), Job.Undo(three(), 0)) }.map { if (it is Job.Look) Job.Look(it.acts, Act.FLIP in it.acts) else it } }
    var i by remember { mutableIntStateOf(0) }; val keepLog = remember { mutableStateOf("") }
    fun next() { if (i < jobs.size - 1) { i++; stage.asked() } else stage.done(Keepsake("To undo a list of moves, undo the last one first. Turns alone never mend a flip.", if (depth == 3) "1, 2, 3 → undo 3, 2, 1" else "1, 2 → undo 2, 1", keepLog.value)) }
    when (val j = jobs[i]) { is Job.Look -> Looking(stage, i, word, j.acts, j.flipped, ::next); is Job.Undo -> Undoing(stage, i, word, j.q, j.given, i == jobs.size - 1, { keepLog.value = it }, ::next) } }

/** First: can turning the phone alone make the sign read? Then mend it. */
@Composable private fun Looking(stage: Stage, key: Int, word: String, acts: List<Act>, flipped: Boolean, next: () -> Unit) { val sounds = LocalSounds.current; val a = rememberAlbum(stage.still, key) { Act.after(acts) }; var tried by remember(key) { mutableDoubleStateOf(0.0) }; var said by remember(key) { mutableStateOf<Boolean?>(null) }; val taps = remember(key) { mutableStateListOf<Act>() }; val tilt = rememberTilt(); var phone by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { snapshotFlow { (tilt.value?.turn?.let { abs(it) } ?: 0.0) > 50 }.collect { if (it) phone = true } }
    val seen = tried > 170 || phone; val home = a.state.same(Move.STAY) && !a.busy && said != null; val best = remember(key) { Act.fewest(Act.after(acts), listOf(Act.RIGHT, Act.FLIP))!!.size }
    val task = if (said == null) (if (!seen) "Try to make it say '$word': turn your phone, or turn the photo." else "Can a turn 'alone' make the sign read?") else if (home) (if (taps.size <= best) "It reads, with ${if (best == 1) "just one tap" else tapped(best).lowercase()}! 'Fewer' would not do." else "It reads, after ${tapped(taps.size).lowercase()}. '${number(best)}' would do.") else if (taps.isEmpty()) (if (flipped) (if (said == true) "Yes, it was 'flipped'. Now mend it with the fewest taps." else "The letters are 'mirrored', so no turn will do. Now mend it.") else if (said == false) "Yes, a turn is enough. Mend it with the fewest taps." else "A turn does it: the letters are not mirrored. Now mend it.") else "Mend it: make the sign say '$word'."
    Place(Hue.app, task, low = 124, pad = {
        if (said == null) { Line { Key("Turn it left", Icon.ANTI) { a.held += 45; tried += 45 }; Key("Turn it right", Icon.CLOCK) { a.held -= 45; tried += 45 } }; Line { for (f in listOf(false, true)) Chip(if (f) "No, it was flipped" else "Yes, a turn does it", on = seen) { said = f; stage.answered(Told("fewest-flips", 0.3, if (flipped) "flipped" else "turned"), if (f) "flipped" else "turned", f == flipped, guess = 0.5, look = photoLook(a.state), stage = 1); if (f == flipped) sounds.good() else sounds.thud(); a.held = 0.0 } } }
        else { Tape(if (taps.isEmpty()) "no taps yet" else taps.joinToString(" → ") { if (it == Act.FLIP) "flip" else "turn" }); if (home) Line { if (taps.size > best) Chip("Mend it again") { taps.clear(); a.state = Act.after(acts) }; Go(Hue.app, "Next") { next() } } else Line { for (t in listOf(Act.RIGHT, Act.FLIP)) Tool(t, on = !a.busy && taps.size < 9) { taps += t; a.play(listOf(t), end = { if (a.state.same(Move.STAY)) sounds.good() else sounds.pop() }) }; if (taps.size >= 9) Chip("Start again") { taps.clear(); a.state = Act.after(acts) } } }
    }) { size -> PhotoScene(a, word, size, "look$key$said", "A photo of a shop. ${tellPhoto(a.state, a.held)}", onTurn = if (said == null) ({ d -> a.held += d; tried += abs(d) }) else null) } }
private fun number(n: Int) = listOf("No", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine")[n.coerceIn(0, 9)]
private fun tapped(n: Int) = "${number(n)} ${if (n == 1) "tap" else "taps"}"
internal fun tellPhoto(m: Move, held: Double = 0.0): String { val up = short((m.apply(P(0, 1)) - m.apply(P.O)).dir - 90 + held); return "The picture's top points " + (when (Math.rint(up / 45).toInt()) { 0 -> "up"; 1 -> "up and left"; 2 -> "left"; 3 -> "down and left"; -1 -> "up and right"; -2 -> "right"; -3 -> "down and right"; else -> "down" }) + ". The letters are ${if (m.over) "mirrored" else "not mirrored"}." }
internal fun photoLook(m: Move) = Look.of(m.apply(listOf(P(-1, -1), P(1, -1), P(1, 1))))

/** The list of taps is known: undo it. */
@Composable private fun Undoing(stage: Stage, key: Int, word: String, q: TakeBack, given: Int, last: Boolean, keep: (String) -> Unit, next: () -> Unit) { val sounds = LocalSounds.current; val n = q.done.size; val a = rememberAlbum(stage.still, key) { Act.after(q.done) }; var left by remember(key) { mutableIntStateOf(n) }; val picks = remember(key) { mutableStateListOf<Act>() }; var ran by remember(key) { mutableStateOf(false) }; var told by remember(key) { mutableStateOf(false) }; var won by remember(key) { mutableStateOf(false) }; val mine = n - given; val start = remember(key) { Act.after(q.done.take(mine)) }
    val guided = left > mine; val home = won; val rack = remember(key) { cards(q.done) }
    val task = if (guided) (if (left == n) "Here is what someone tapped. Undo starts from the 'last' tap." else "Now the tap before it.") else if (mine == 0) "It reads! 'Last' tap first, then back to the first."
        else if (!ran) (if (given > 0) "The last tap is undone. Now you: choose the 'next' undo taps, in order." else "Choose the undo taps, 'in order'. Then run them.") else if (a.busy) "Running your list." else if (home) "It reads! ${if (mine == 1) "Last tap first, then the one 'before'." else "The 'last' tap had to be undone first."}" else (picks.firstOrNull { p -> q.done.take(mine).none { it.undo == p } }?.let { p -> strange(p, q.done, mine) } ?: (lies(a.state) + " Start from the 'last' tap."))
    Place(Hue.app, task, low = 132, pad = {
        if (guided) Tool(q.done[left - 1].undo, on = !a.busy) { a.play(listOf(q.done[left - 1].undo), end = { left--; if (left == 0) { sounds.good(); keep(done(q.done)) } else sounds.pop() }) }
        else if (mine == 0 || home) Go(Hue.app, if (last) "Keep this" else "Next") { next() }
        else if (ran && !a.busy) Go(Hue.app, "Put it back") { ran = false; picks.clear(); a.state = start }
        else { Line(6) { for (c in rack) { val at = picks.indexOf(c) + 1; Tool(c, on = !ran && (at > 0 || picks.size < mine), picked = at) { if (at > 0) picks.remove(c) else picks += c } } }
            Go(Hue.app, "Run", picks.size == mine && !ran) { ran = true; val ok = Act.mends(q.done.take(mine), picks); if (!told) { told = true; if (mine >= 2) { val own = TakeBack(q.done.take(mine), true); stage.answered(own, if (ok) own.answer else picks.says(), ok, hints = if (given > 0) 1 else 0, look = photoLook(a.state), stage = stage.depth.coerceAtMost(3)) } }; a.play(picks.toList(), end = { if (a.state.same(Move.STAY)) { won = true; left = 0; sounds.good(); keep(done(q.done)) } else sounds.thud() }) } }
    }) { size -> PhotoScene(a, word, size, "undo$key", "A photo of a shop. ${tellPhoto(a.state)}"); Log(q.done, left, Modifier.align(Alignment.TopCenter)) } }
/** What to say about an undo tap [p] that undoes nothing still on the list: of [done], only the first [left] are still there. */
internal fun strange(p: Act, done: List<Act>, left: Int): String { val gone = done.drop(left); return if (p in done.take(left)) "'${p.says}' was tapped. Its undo is '${p.undo.says}'." else "'${(if (p.undo in gone) p.undo else p).says}' is undone already. Look at what is 'still' on the list." }
private fun done(l: List<Act>) = "${l.joinToString(", ") { it.says.lowercase() }}. Undo: ${l.reversed().joinToString(", ") { it.undo.says.lowercase() }}."
